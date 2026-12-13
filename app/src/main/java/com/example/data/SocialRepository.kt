package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class SocialRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  private fun requireUserId(): String =
    auth.currentUser?.uid
      ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

  fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
    val uid = requireUserId()
    val path = "users/$userId"
    emitAll(
      db.collection("users")
        .document(userId)
        .snapshots()
        .map { snapshot ->
          if (snapshot.exists()) {
            snapshot.toObject(
              UserProfile::class.java,
              DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            )
          } else {
            null
          }
        }
        .catch { error -> handleStreamError(error, OperationType.GET, path, uid) }
    )
  }

  fun observePublicUsers(): Flow<List<UserProfile>> = flow {
    val uid = requireUserId()
    val path = "users"
    emitAll(
      db.collection("users")
        .whereEqualTo("visibility", "public")
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(
            UserProfile::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
          )
        }
        .catch { error -> handleStreamError(error, OperationType.LIST, path, uid) }
    )
  }

  fun observePublicPosts(): Flow<List<Post>> = flow {
    val uid = requireUserId()
    val path = "posts"
    emitAll(
      db.collection("posts")
        .whereEqualTo("visibility", "public")
        .snapshots()
        .map { snapshot ->
          snapshot
            .toObjects(Post::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
        .catch { error -> handleStreamError(error, OperationType.LIST, path, uid) }
    )
  }

  fun observePostComments(postId: String): Flow<List<Comment>> = flow {
    val uid = requireUserId()
    val path = "posts/$postId/comments"
    emitAll(
      db.collection("posts")
        .document(postId)
        .collection("comments")
        .whereEqualTo("visibility", "public")
        .snapshots()
        .map { snapshot ->
          snapshot
            .toObjects(Comment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
        }
        .catch { error -> handleStreamError(error, OperationType.LIST, path, uid) }
    )
  }

  suspend fun createOrUpdateProfile(
    username: String,
    displayName: String,
    bio: String,
    avatarKey: String,
    avatarUri: String?,
    interests: List<String>,
  ): Result<Unit> {
    val cleanUsername = username.trim().lowercase().replace(Regex("[^a-z0-9_.]"), "")
    val cleanDisplay = displayName.trim()
    val cleanBio = bio.trim()
    if (cleanUsername.length !in 3..30) {
      return Result.failure(IllegalArgumentException("Username must be 3–30 characters."))
    }
    if (cleanDisplay.isBlank() || cleanDisplay.length > 50) {
      return Result.failure(IllegalArgumentException("Display name must be 1–50 characters."))
    }
    if (cleanBio.length > 200) {
      return Result.failure(IllegalArgumentException("Bio cannot exceed 200 characters."))
    }
    SafetyModerator.checkContent("$cleanDisplay $cleanBio")?.let {
      return Result.failure(IllegalArgumentException(it))
    }

    var docPath = "users"
    return try {
      val uid = requireUserId()
      val docRef = db.collection("users").document(uid)
      docPath = docRef.path
      val existing = docRef.get().await()
      if (!existing.exists()) {
        val payload =
          mapOf(
              "userId" to uid,
              "username" to cleanUsername,
              "displayName" to cleanDisplay,
              "bio" to cleanBio,
              "avatarKey" to avatarKey.take(40),
              "avatarUri" to avatarUri?.take(500),
              "visibility" to "public",
              "allowMessages" to true,
              "followersCount" to 0L,
              "followingCount" to 0L,
              "followerIds" to emptyList<String>(),
              "followingIds" to emptyList<String>(),
              "blockedIds" to emptyList<String>(),
              "joinedCommunityIds" to emptyList<String>(),
              "interests" to interests.take(15),
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
            .filterValues { it != null }
        docRef.set(payload).await()
      } else {
        val updates = mutableMapOf<String, Any>(
          "username" to cleanUsername,
          "displayName" to cleanDisplay,
          "bio" to cleanBio,
          "avatarKey" to avatarKey.take(40),
          "interests" to interests.take(15),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
        if (!avatarUri.isNullOrBlank()) {
          updates["avatarUri"] = avatarUri.take(500)
        }
        docRef.update(updates).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun createPost(
    author: UserProfile,
    content: String,
    mediaType: MediaType,
    mediaKey: String?,
    mediaUri: String?,
  ): Result<Unit> {
    val trimmed = content.trim()
    if (trimmed.isBlank() || trimmed.length > 1000) {
      return Result.failure(IllegalArgumentException("Post text must be 1–1000 characters."))
    }
    SafetyModerator.checkContent(trimmed)?.let {
      return Result.failure(IllegalArgumentException(it))
    }

    var docPath = "posts"
    return try {
      val uid = requireUserId()
      val docRef = db.collection("posts").document()
      docPath = docRef.path
      val payload =
        mapOf(
            "authorId" to uid,
            "authorName" to author.displayName.ifBlank { "Vibe Creator" }.take(50),
            "authorUsername" to author.username.ifBlank { "vibeuser" }.take(30),
            "authorAvatarKey" to author.avatarKey.take(40),
            "authorAvatarUri" to author.avatarUri?.take(500),
            "content" to trimmed,
            "mediaType" to mediaType.name,
            "mediaKey" to mediaKey?.take(60),
            "mediaUri" to mediaUri?.take(500),
            "hashtags" to SafetyModerator.extractHashtags(trimmed),
            "likedBy" to emptyList<String>(),
            "savedBy" to emptyList<String>(),
            "commentsCount" to 0L,
            "trendingScore" to 1L,
            "visibility" to "public",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
          .filterValues { it != null }
      docRef.set(payload).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun updatePost(
    postId: String,
    content: String,
    mediaType: MediaType,
    mediaKey: String?,
    mediaUri: String?,
  ): Result<Unit> {
    val trimmed = content.trim()
    if (trimmed.isBlank() || trimmed.length > 1000) {
      return Result.failure(IllegalArgumentException("Post text must be 1–1000 characters."))
    }
    SafetyModerator.checkContent(trimmed)?.let {
      return Result.failure(IllegalArgumentException(it))
    }

    val docPath = "posts/$postId"
    return try {
      requireUserId()
      val updates = mutableMapOf<String, Any>(
        "content" to trimmed,
        "mediaType" to mediaType.name,
        "hashtags" to SafetyModerator.extractHashtags(trimmed),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      if (!mediaKey.isNullOrBlank()) updates["mediaKey"] = mediaKey.take(60)
      if (!mediaUri.isNullOrBlank()) updates["mediaUri"] = mediaUri.take(500)
      db.collection("posts").document(postId).update(updates).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun deletePost(postId: String): Result<Unit> {
    val docPath = "posts/$postId"
    return try {
      requireUserId()
      db.collection("posts").document(postId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }

  suspend fun toggleLikePost(post: Post, actor: UserProfile): Result<Unit> {
    val docPath = "posts/${post.id}"
    return try {
      val uid = requireUserId()
      val alreadyLiked = post.likedBy.contains(uid)
      val updatedLikes =
        if (alreadyLiked) post.likedBy.filterNot { it == uid } else (post.likedBy + uid).distinct()
      val scoreDelta = if (alreadyLiked) -1L else 1L
      val nextScore = (post.trendingScore + scoreDelta).coerceAtLeast(0L)
      db.collection("posts")
        .document(post.id)
        .update(
          mapOf(
            "likedBy" to updatedLikes.take(500),
            "trendingScore" to nextScore,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()

      if (!alreadyLiked && post.authorId != uid) {
        sendNotification(
          recipientId = post.authorId,
          actor = actor,
          type = NotificationType.LIKE,
          message = "${actor.displayName} liked your post",
          targetId = post.id,
        )
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun toggleSavePost(post: Post): Result<Unit> {
    val docPath = "posts/${post.id}"
    return try {
      val uid = requireUserId()
      val alreadySaved = post.savedBy.contains(uid)
      val updatedSaves =
        if (alreadySaved) post.savedBy.filterNot { it == uid } else (post.savedBy + uid).distinct()
      db.collection("posts")
        .document(post.id)
        .update(
          mapOf(
            "savedBy" to updatedSaves.take(500),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun addComment(post: Post, actor: UserProfile, text: String): Result<Unit> {
    val trimmed = text.trim()
    if (trimmed.isBlank() || trimmed.length > 400) {
      return Result.failure(IllegalArgumentException("Comment must be 1–400 characters."))
    }
    SafetyModerator.checkContent(trimmed)?.let {
      return Result.failure(IllegalArgumentException(it))
    }

    val docPath = "posts/${post.id}/comments"
    return try {
      val uid = requireUserId()
      val commentRef = db.collection("posts").document(post.id).collection("comments").document()
      val commentPayload =
        mapOf(
          "parentId" to post.id,
          "authorId" to uid,
          "authorName" to actor.displayName.ifBlank { "Vibe Creator" }.take(50),
          "authorAvatarKey" to actor.avatarKey.take(40),
          "text" to trimmed,
          "visibility" to "public",
          "createdAt" to FieldValue.serverTimestamp(),
        )
      commentRef.set(commentPayload).await()
      db.collection("posts")
        .document(post.id)
        .update(
          mapOf(
            "commentsCount" to FieldValue.increment(1L),
            "trendingScore" to FieldValue.increment(2L),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()

      if (post.authorId != uid) {
        sendNotification(
          recipientId = post.authorId,
          actor = actor,
          type = NotificationType.COMMENT,
          message = "${actor.displayName} commented: \"${trimmed.take(50)}\"",
          targetId = post.id,
        )
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun toggleFollowUser(targetUser: UserProfile, actor: UserProfile): Result<Unit> {
    val docPath = "users/${targetUser.userId}"
    return try {
      val uid = requireUserId()
      if (targetUser.userId == uid) return Result.success(Unit)
      val currentlyFollowing = actor.followingIds.contains(targetUser.userId)
      val nextFollowingIds =
        if (currentlyFollowing) actor.followingIds.filterNot { it == targetUser.userId }
        else (actor.followingIds + targetUser.userId).distinct()

      val nextFollowerIds =
        if (currentlyFollowing) targetUser.followerIds.filterNot { it == uid }
        else (targetUser.followerIds + uid).distinct()

      val batch = db.batch()
      batch.update(
        db.collection("users").document(uid),
        mapOf(
          "followingIds" to nextFollowingIds.take(500),
          "followingCount" to nextFollowingIds.size.toLong(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.update(
        db.collection("users").document(targetUser.userId),
        mapOf(
          "followerIds" to nextFollowerIds.take(500),
          "followersCount" to nextFollowerIds.size.toLong(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.commit().await()

      if (!currentlyFollowing) {
        sendNotification(
          recipientId = targetUser.userId,
          actor = actor,
          type = NotificationType.FOLLOW,
          message = "${actor.displayName} started following you",
          targetId = uid,
        )
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun sendNotification(
    recipientId: String,
    actor: UserProfile,
    type: NotificationType,
    message: String,
    targetId: String?,
  ) {
    try {
      val uid = auth.currentUser?.uid ?: return
      val notifRef =
        db.collection("users").document(recipientId).collection("notifications").document()
      val payload =
        mapOf(
            "recipientId" to recipientId,
            "actorId" to uid,
            "actorName" to actor.displayName.ifBlank { "Someone" }.take(50),
            "actorAvatarKey" to actor.avatarKey.take(40),
            "type" to type.name,
            "message" to message.take(240),
            "targetId" to targetId?.take(128),
            "readFlag" to false,
            "createdAt" to FieldValue.serverTimestamp(),
          )
          .filterValues { it != null }
      notifRef.set(payload).await()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, "users/$recipientId/notifications")
    }
  }

  suspend fun seedInitialCommunityDataIfEmpty() {
    try {
      requireUserId()
      val existingPosts =
        db.collection("posts").whereEqualTo("visibility", "public").limit(1).get().await()
      if (!existingPosts.isEmpty) return

      val batch = db.batch()
      val ts = FieldValue.serverTimestamp()

      val creators =
        listOf(
          mapOf(
            "userId" to "seed_creator_maya",
            "username" to "maya_creates",
            "displayName" to "Maya Lin",
            "bio" to "Visual storyteller, neon sunsets & lofi beats.",
            "avatarKey" to "pink_wave",
            "visibility" to "public",
            "allowMessages" to true,
            "followersCount" to 1240L,
            "followingCount" to 310L,
            "followerIds" to emptyList<String>(),
            "followingIds" to emptyList<String>(),
            "blockedIds" to emptyList<String>(),
            "joinedCommunityIds" to listOf("seed_comm_photo"),
            "interests" to listOf("Photography", "Design", "Music"),
            "createdAt" to ts,
            "updatedAt" to ts,
          ),
          mapOf(
            "userId" to "seed_creator_leo",
            "username" to "leo_beats",
            "displayName" to "Leo Vance",
            "bio" to "Bedroom producer & vinyl collector. Daily polls!",
            "avatarKey" to "purple_spark",
            "visibility" to "public",
            "allowMessages" to true,
            "followersCount" to 890L,
            "followingCount" to 195L,
            "followerIds" to emptyList<String>(),
            "followingIds" to emptyList<String>(),
            "blockedIds" to emptyList<String>(),
            "joinedCommunityIds" to listOf("seed_comm_music"),
            "interests" to listOf("Music", "Indie", "Gaming"),
            "createdAt" to ts,
            "updatedAt" to ts,
          ),
          mapOf(
            "userId" to "seed_creator_zoe",
            "username" to "zoe_moves",
            "displayName" to "Zoe Park",
            "bio" to "Rooftop coffee, streetwear & 30-day creative challenges.",
            "avatarKey" to "blue_nova",
            "visibility" to "public",
            "allowMessages" to true,
            "followersCount" to 2150L,
            "followingCount" to 420L,
            "followerIds" to emptyList<String>(),
            "followingIds" to emptyList<String>(),
            "blockedIds" to emptyList<String>(),
            "joinedCommunityIds" to listOf("seed_comm_design", "seed_comm_wellness"),
            "interests" to listOf("Fashion", "Wellness", "Travel"),
            "createdAt" to ts,
            "updatedAt" to ts,
          ),
        )
      creators.forEach { creator ->
        batch.set(db.collection("users").document(creator["userId"] as String), creator)
      }

      val posts =
        listOf(
          "seed_post_1" to
            mapOf(
              "authorId" to "seed_creator_maya",
              "authorName" to "Maya Lin",
              "authorUsername" to "maya_creates",
              "authorAvatarKey" to "pink_wave",
              "content" to
                "Caught the wildest electric-purple sky from the rooftop tonight. Who else is chasing golden hour this week? #goldenhour #cityvibes #photography",
              "mediaType" to "IMAGE",
              "mediaKey" to "sunset",
              "hashtags" to listOf("goldenhour", "cityvibes", "photography"),
              "likedBy" to listOf("seed_creator_leo", "seed_creator_zoe"),
              "savedBy" to listOf("seed_creator_zoe"),
              "commentsCount" to 2L,
              "trendingScore" to 96L,
              "visibility" to "public",
              "createdAt" to ts,
              "updatedAt" to ts,
            ),
          "seed_post_2" to
            mapOf(
              "authorId" to "seed_creator_leo",
              "authorName" to "Leo Vance",
              "authorUsername" to "leo_beats",
              "authorAvatarKey" to "purple_spark",
              "content" to
                "New neon wave corner finally set up for late-night synth sessions! Drop your top study/chill track below #lofi #studio #music",
              "mediaType" to "IMAGE",
              "mediaKey" to "creative",
              "hashtags" to listOf("lofi", "studio", "music"),
              "likedBy" to listOf("seed_creator_maya"),
              "savedBy" to emptyList<String>(),
              "commentsCount" to 1L,
              "trendingScore" to 84L,
              "visibility" to "public",
              "createdAt" to ts,
              "updatedAt" to ts,
            ),
          "seed_post_3" to
            mapOf(
              "authorId" to "seed_creator_zoe",
              "authorName" to "Zoe Park",
              "authorUsername" to "zoe_moves",
              "authorAvatarKey" to "blue_nova",
              "content" to
                "Quick 15-second reel recap from today's VibeUp sketchbook sprint — pastel palettes + iced oat lattes hit different #dailyvibe #creativity #reel",
              "mediaType" to "VIDEO",
              "mediaKey" to "challenge",
              "hashtags" to listOf("dailyvibe", "creativity", "reel"),
              "likedBy" to listOf("seed_creator_maya", "seed_creator_leo"),
              "savedBy" to listOf("seed_creator_maya"),
              "commentsCount" to 0L,
              "trendingScore" to 78L,
              "visibility" to "public",
              "createdAt" to ts,
              "updatedAt" to ts,
            ),
        )
      posts.forEach { (id, payload) -> batch.set(db.collection("posts").document(id), payload) }

      val polls =
        listOf(
          "seed_poll_1" to
            mapOf(
              "authorId" to "seed_creator_leo",
              "authorName" to "Leo Vance",
              "authorUsername" to "leo_beats",
              "authorAvatarKey" to "purple_spark",
              "question" to "What's the ultimate Friday night aesthetic?",
              "category" to "Lifestyle",
              "optionLabels" to listOf("Rooftop Sunset Hangout", "Cozy Lo-fi Gaming", "Late Night Cafe Hopping", "Live Indie Concert"),
              "optionVotes" to listOf(42L, 38L, 27L, 31L),
              "votedBy" to mapOf("seed_creator_maya" to 0L, "seed_creator_zoe" to 2L),
              "totalVotes" to 138L,
              "trendingScore" to 92L,
              "visibility" to "public",
              "createdAt" to ts,
              "updatedAt" to ts,
            ),
          "seed_poll_2" to
            mapOf(
              "authorId" to "seed_creator_maya",
              "authorName" to "Maya Lin",
              "authorUsername" to "maya_creates",
              "authorAvatarKey" to "pink_wave",
              "question" to "Which theme looks best for late-night scrolling?",
              "category" to "Design",
              "optionLabels" to listOf("Obsidian Dark + Neon", "Airy Lavender Light", "Auto Switch Both"),
              "optionVotes" to listOf(64L, 29L, 45L),
              "votedBy" to mapOf("seed_creator_leo" to 0L),
              "totalVotes" to 138L,
              "trendingScore" to 88L,
              "visibility" to "public",
              "createdAt" to ts,
              "updatedAt" to ts,
            ),
        )
      polls.forEach { (id, payload) -> batch.set(db.collection("polls").document(id), payload) }

      batch.set(
        db.collection("challenges").document("seed_challenge_today"),
        mapOf(
          "authorId" to "seed_creator_zoe",
          "title" to "Workspace Glow-Up",
          "prompt" to "Share one detail of your creative desk, favorite playlist, or cozy corner that sparks joy today.",
          "hashtag" to "#WorkspaceGlowUp",
          "bannerKey" to "challenge",
          "featuredDay" to true,
          "participantsCount" to 2L,
          "popularityScore" to 95L,
          "visibility" to "public",
          "createdAt" to ts,
          "updatedAt" to ts,
        ),
      )
      batch.set(
        db.collection("challenges").document("seed_challenge_sunset"),
        mapOf(
          "authorId" to "seed_creator_maya",
          "title" to "Golden Hour Frame",
          "prompt" to "Capture or describe the coolest light & color combo you spotted outside today.",
          "hashtag" to "#GoldenHourFrame",
          "bannerKey" to "sunset",
          "featuredDay" to false,
          "participantsCount" to 1L,
          "popularityScore" to 81L,
          "visibility" to "public",
          "createdAt" to ts,
          "updatedAt" to ts,
        ),
      )

      batch.set(
        db.collection("challenges")
          .document("seed_challenge_today")
          .collection("responses")
          .document("seed_resp_1"),
        mapOf(
          "challengeId" to "seed_challenge_today",
          "authorId" to "seed_creator_leo",
          "authorName" to "Leo Vance",
          "authorUsername" to "leo_beats",
          "authorAvatarKey" to "purple_spark",
          "content" to "Added a violet wave lamp + fresh espresso mug next to my MIDI pad—instant focus mode!",
          "likedBy" to listOf("seed_creator_maya", "seed_creator_zoe"),
          "commentsCount" to 0L,
          "visibility" to "public",
          "createdAt" to ts,
          "updatedAt" to ts,
        ),
      )

      val communities =
        listOf(
          "seed_comm_music" to
            mapOf(
              "creatorId" to "seed_creator_leo",
              "name" to "Lo-fi & Synth Club",
              "description" to "Swap playlists, beat snippets, and late-night listening recs.",
              "topic" to "Music",
              "bannerKey" to "creative",
              "memberIds" to listOf("seed_creator_leo", "seed_creator_maya"),
              "membersCount" to 420L,
              "visibility" to "public",
              "createdAt" to ts,
              "updatedAt" to ts,
            ),
          "seed_comm_photo" to
            mapOf(
              "creatorId" to "seed_creator_maya",
              "name" to "Golden Hour Creators",
              "description" to "Street photography, sunset palettes, and mobile editing tips.",
              "topic" to "Photography",
              "bannerKey" to "sunset",
              "memberIds" to listOf("seed_creator_maya", "seed_creator_zoe"),
              "membersCount" to 685L,
              "visibility" to "public",
              "createdAt" to ts,
              "updatedAt" to ts,
            ),
          "seed_comm_design" to
            mapOf(
              "creatorId" to "seed_creator_zoe",
              "name" to "Pastel & Neon Studio",
              "description" to "Daily sketches, UI moodboards, and aesthetic workspace setups.",
              "topic" to "Design",
              "bannerKey" to "challenge",
              "memberIds" to listOf("seed_creator_zoe"),
              "membersCount" to 512L,
              "visibility" to "public",
              "createdAt" to ts,
              "updatedAt" to ts,
            ),
        )
      communities.forEach { (id, payload) ->
        batch.set(db.collection("communities").document(id), payload)
      }

      batch.commit().await()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, "seedInitialCommunityData")
    }
  }

  private fun handleStreamError(
    error: Throwable,
    operationType: OperationType,
    path: String,
    uid: String,
  ) {
    val firestoreError =
      generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
    if (firestoreError == null && error is CancellationException) throw error
    val exceptionToLog = firestoreError ?: (error as? Exception)
    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
      handleFirestoreError(exceptionToLog, operationType, path)
    }
    throw error
  }
}
