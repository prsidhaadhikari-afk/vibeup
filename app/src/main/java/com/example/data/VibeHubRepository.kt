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

class VibeHubRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  private fun requireUserId(): String =
    auth.currentUser?.uid
      ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

  fun observePolls(): Flow<List<VibePoll>> = flow {
    val uid = requireUserId()
    val path = "polls"
    emitAll(
      db.collection("polls")
        .whereEqualTo("visibility", "public")
        .snapshots()
        .map { snapshot ->
          snapshot
            .toObjects(VibePoll::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
        .catch { error -> handleStreamError(error, OperationType.LIST, path, uid) }
    )
  }

  fun observeChallenges(): Flow<List<DailyChallenge>> = flow {
    val uid = requireUserId()
    val path = "challenges"
    emitAll(
      db.collection("challenges")
        .whereEqualTo("visibility", "public")
        .snapshots()
        .map { snapshot ->
          snapshot
            .toObjects(DailyChallenge::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { if (it.featuredDay) Long.MAX_VALUE else it.popularityScore }
        }
        .catch { error -> handleStreamError(error, OperationType.LIST, path, uid) }
    )
  }

  fun observeChallengeResponses(challengeId: String): Flow<List<ChallengeResponse>> = flow {
    val uid = requireUserId()
    val path = "challenges/$challengeId/responses"
    emitAll(
      db.collection("challenges")
        .document(challengeId)
        .collection("responses")
        .whereEqualTo("visibility", "public")
        .snapshots()
        .map { snapshot ->
          snapshot
            .toObjects(
              ChallengeResponse::class.java,
              DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            )
            .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
        .catch { error -> handleStreamError(error, OperationType.LIST, path, uid) }
    )
  }

  fun observeResponseComments(challengeId: String, responseId: String): Flow<List<Comment>> = flow {
    val uid = requireUserId()
    val path = "challenges/$challengeId/responses/$responseId/comments"
    emitAll(
      db.collection("challenges")
        .document(challengeId)
        .collection("responses")
        .document(responseId)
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

  suspend fun createPoll(
    author: UserProfile,
    question: String,
    category: String,
    options: List<String>,
  ): Result<Unit> {
    val cleanQ = question.trim()
    val cleanOptions = options.map { it.trim() }.filter { it.isNotBlank() }.distinct().take(5)
    if (cleanQ.length !in 3..200) {
      return Result.failure(IllegalArgumentException("Poll question must be 3–200 characters."))
    }
    if (cleanOptions.size < 2) {
      return Result.failure(IllegalArgumentException("Please add at least 2 distinct poll options."))
    }
    SafetyModerator.checkContent("$cleanQ ${cleanOptions.joinToString(" ")}")?.let {
      return Result.failure(IllegalArgumentException(it))
    }

    var docPath = "polls"
    return try {
      val uid = requireUserId()
      val docRef = db.collection("polls").document()
      docPath = docRef.path
      val payload =
        mapOf(
          "authorId" to uid,
          "authorName" to author.displayName.ifBlank { "Vibe Creator" }.take(50),
          "authorUsername" to author.username.ifBlank { "vibeuser" }.take(30),
          "authorAvatarKey" to author.avatarKey.take(40),
          "question" to cleanQ,
          "category" to category.trim().ifBlank { "Lifestyle" }.take(40),
          "optionLabels" to cleanOptions,
          "optionVotes" to List(cleanOptions.size) { 0L },
          "votedBy" to emptyMap<String, Long>(),
          "totalVotes" to 0L,
          "trendingScore" to 5L,
          "visibility" to "public",
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      docRef.set(payload).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun votePoll(pollId: String, optionIndex: Int): Result<Unit> {
    val docPath = "polls/$pollId"
    return try {
      val uid = requireUserId()
      val pollRef = db.collection("polls").document(pollId)
      db.runTransaction { tx ->
          val snapshot = tx.get(pollRef)
          val poll =
            snapshot.toObject(
              VibePoll::class.java,
              DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            ) ?: throw IllegalStateException("Poll not found.")
          if (poll.votedBy.containsKey(uid)) {
            throw IllegalStateException("You have already voted on this poll.")
          }
          if (optionIndex !in poll.optionVotes.indices) {
            throw IllegalArgumentException("Invalid poll option.")
          }
          val nextVotes = poll.optionVotes.toMutableList()
          nextVotes[optionIndex] = nextVotes[optionIndex] + 1L
          val nextVotedBy = poll.votedBy.toMutableMap()
          nextVotedBy[uid] = optionIndex.toLong()
          tx.update(
            pollRef,
            mapOf(
              "optionVotes" to nextVotes,
              "votedBy" to nextVotedBy,
              "totalVotes" to poll.totalVotes + 1L,
              "trendingScore" to poll.trendingScore + 2L,
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
        }
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun deletePoll(pollId: String): Result<Unit> {
    val docPath = "polls/$pollId"
    return try {
      requireUserId()
      db.collection("polls").document(pollId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }

  suspend fun submitChallengeResponse(
    challengeId: String,
    author: UserProfile,
    content: String,
    mediaUri: String?,
  ): Result<Unit> {
    val trimmed = content.trim()
    if (trimmed.isBlank() || trimmed.length > 500) {
      return Result.failure(IllegalArgumentException("Response must be 1–500 characters."))
    }
    SafetyModerator.checkContent(trimmed)?.let {
      return Result.failure(IllegalArgumentException(it))
    }

    var docPath = "challenges/$challengeId/responses"
    return try {
      val uid = requireUserId()
      val respRef =
        db.collection("challenges").document(challengeId).collection("responses").document()
      docPath = respRef.path
      val payload =
        mapOf(
            "challengeId" to challengeId,
            "authorId" to uid,
            "authorName" to author.displayName.ifBlank { "Vibe Creator" }.take(50),
            "authorUsername" to author.username.ifBlank { "vibeuser" }.take(30),
            "authorAvatarKey" to author.avatarKey.take(40),
            "content" to trimmed,
            "mediaUri" to mediaUri?.take(500),
            "likedBy" to emptyList<String>(),
            "commentsCount" to 0L,
            "visibility" to "public",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
          .filterValues { it != null }
      respRef.set(payload).await()
      db.collection("challenges")
        .document(challengeId)
        .update(
          mapOf(
            "participantsCount" to FieldValue.increment(1L),
            "popularityScore" to FieldValue.increment(3L),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun toggleLikeChallengeResponse(response: ChallengeResponse): Result<Unit> {
    val docPath = "challenges/${response.challengeId}/responses/${response.id}"
    return try {
      val uid = requireUserId()
      val liked = response.likedBy.contains(uid)
      val nextLikes =
        if (liked) response.likedBy.filterNot { it == uid } else (response.likedBy + uid).distinct()
      db.collection("challenges")
        .document(response.challengeId)
        .collection("responses")
        .document(response.id)
        .update(
          mapOf(
            "likedBy" to nextLikes.take(500),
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

  suspend fun addChallengeResponseComment(
    challengeId: String,
    responseId: String,
    actor: UserProfile,
    text: String,
  ): Result<Unit> {
    val trimmed = text.trim()
    if (trimmed.isBlank() || trimmed.length > 400) {
      return Result.failure(IllegalArgumentException("Comment must be 1–400 characters."))
    }
    SafetyModerator.checkContent(trimmed)?.let {
      return Result.failure(IllegalArgumentException(it))
    }

    val docPath = "challenges/$challengeId/responses/$responseId/comments"
    return try {
      val uid = requireUserId()
      val commentRef =
        db.collection("challenges")
          .document(challengeId)
          .collection("responses")
          .document(responseId)
          .collection("comments")
          .document()
      commentRef
        .set(
          mapOf(
            "parentId" to responseId,
            "authorId" to uid,
            "authorName" to actor.displayName.ifBlank { "Vibe Creator" }.take(50),
            "authorAvatarKey" to actor.avatarKey.take(40),
            "text" to trimmed,
            "visibility" to "public",
            "createdAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      db.collection("challenges")
        .document(challengeId)
        .collection("responses")
        .document(responseId)
        .update(
          mapOf(
            "commentsCount" to FieldValue.increment(1L),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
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
