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

class MessagingSafetyRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
  private val socialRepository: SocialRepository,
) {
  private fun requireUserId(): String =
    auth.currentUser?.uid
      ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

  fun observeCommunities(): Flow<List<Community>> = flow {
    val uid = requireUserId()
    val path = "communities"
    emitAll(
      db.collection("communities")
        .whereEqualTo("visibility", "public")
        .snapshots()
        .map { snapshot ->
          snapshot
            .toObjects(Community::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.membersCount }
        }
        .catch { error -> handleStreamError(error, OperationType.LIST, path, uid) }
    )
  }

  suspend fun toggleJoinCommunity(community: Community, currentUser: UserProfile): Result<Unit> {
    val docPath = "communities/${community.id}"
    return try {
      val uid = requireUserId()
      val joined = community.memberIds.contains(uid)
      val nextMembers =
        if (joined) community.memberIds.filterNot { it == uid } else (community.memberIds + uid).distinct()
      val nextUserComms =
        if (joined) currentUser.joinedCommunityIds.filterNot { it == community.id }
        else (currentUser.joinedCommunityIds + community.id).distinct()

      val batch = db.batch()
      batch.update(
        db.collection("communities").document(community.id),
        mapOf(
          "memberIds" to nextMembers.take(500),
          "membersCount" to nextMembers.size.toLong(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.update(
        db.collection("users").document(uid),
        mapOf(
          "joinedCommunityIds" to nextUserComms.take(50),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  fun observeChats(uid: String): Flow<List<Chat>> = flow {
    val path = "chats"
    emitAll(
      db.collection("chats")
        .whereArrayContains("participantIds", uid)
        .snapshots()
        .map { snapshot ->
          snapshot
            .toObjects(Chat::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.updatedAt?.seconds ?: 0L }
        }
        .catch { error -> handleStreamError(error, OperationType.LIST, path, uid) }
    )
  }

  fun observeMessages(chatId: String, uid: String): Flow<List<ChatMessage>> = flow {
    val path = "chats/$chatId/messages"
    emitAll(
      db.collection("chats")
        .document(chatId)
        .collection("messages")
        .whereArrayContains("participantIds", uid)
        .snapshots()
        .map { snapshot ->
          snapshot
            .toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
        }
        .catch { error -> handleStreamError(error, OperationType.LIST, path, uid) }
    )
  }

  fun deterministicChatId(uidA: String, uidB: String): String =
    listOf(uidA, uidB).sorted().joinToString("_")

  suspend fun sendMessage(
    currentUser: UserProfile,
    recipient: UserProfile,
    text: String,
  ): Result<String> {
    val trimmed = text.trim()
    if (trimmed.isBlank() || trimmed.length > 1000) {
      return Result.failure(IllegalArgumentException("Message must be 1–1000 characters."))
    }
    if (!recipient.allowMessages) {
      return Result.failure(IllegalStateException("This user has disabled direct messages."))
    }
    if (currentUser.blockedIds.contains(recipient.userId)) {
      return Result.failure(IllegalStateException("Unblock this user before sending messages."))
    }

    val uid = requireUserId()
    val chatId = deterministicChatId(uid, recipient.userId)
    val chatPath = "chats/$chatId"
    return try {
      val chatRef = db.collection("chats").document(chatId)
      val existing = chatRef.get().await()
      val participants = listOf(uid, recipient.userId).sorted()
      val names =
        mapOf(
          uid to currentUser.displayName.ifBlank { "You" },
          recipient.userId to recipient.displayName.ifBlank { "Creator" },
        )
      val avatars =
        mapOf(
          uid to currentUser.avatarKey,
          recipient.userId to recipient.avatarKey,
        )

      if (!existing.exists()) {
        chatRef
          .set(
            mapOf(
              "participantIds" to participants,
              "participantNames" to names,
              "participantAvatars" to avatars,
              "lastMessage" to trimmed.take(500),
              "lastSenderId" to uid,
              "unreadBy" to listOf(recipient.userId),
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      } else {
        chatRef
          .update(
            mapOf(
              "participantNames" to names,
              "participantAvatars" to avatars,
              "lastMessage" to trimmed.take(500),
              "lastSenderId" to uid,
              "unreadBy" to listOf(recipient.userId),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      }

      chatRef
        .collection("messages")
        .document()
        .set(
          mapOf(
            "chatId" to chatId,
            "senderId" to uid,
            "participantIds" to participants,
            "text" to trimmed,
            "createdAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()

      socialRepository.sendNotification(
        recipientId = recipient.userId,
        actor = currentUser,
        type = NotificationType.MESSAGE,
        message = "${currentUser.displayName}: ${trimmed.take(60)}",
        targetId = chatId,
      )
      Result.success(chatId)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, chatPath)
      Result.failure(e)
    }
  }

  suspend fun markChatRead(chat: Chat): Result<Unit> {
    val docPath = "chats/${chat.id}"
    return try {
      val uid = requireUserId()
      if (!chat.unreadBy.contains(uid)) return Result.success(Unit)
      val nextUnread = chat.unreadBy.filterNot { it == uid }
      db.collection("chats")
        .document(chat.id)
        .update(
          mapOf(
            "unreadBy" to nextUnread,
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

  fun observeNotifications(uid: String): Flow<List<AppNotification>> = flow {
    val path = "users/$uid/notifications"
    emitAll(
      db.collection("users")
        .document(uid)
        .collection("notifications")
        .snapshots()
        .map { snapshot ->
          snapshot
            .toObjects(
              AppNotification::class.java,
              DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            )
            .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
        .catch { error -> handleStreamError(error, OperationType.LIST, path, uid) }
    )
  }

  suspend fun markNotificationRead(notificationId: String): Result<Unit> {
    val uid = requireUserId()
    val docPath = "users/$uid/notifications/$notificationId"
    return try {
      db.collection("users")
        .document(uid)
        .collection("notifications")
        .document(notificationId)
        .update(mapOf("readFlag" to true))
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun markAllNotificationsRead(notifications: List<AppNotification>): Result<Unit> {
    val uid = requireUserId()
    return try {
      val unread = notifications.filter { !it.readFlag && it.id.isNotBlank() }
      if (unread.isEmpty()) return Result.success(Unit)
      val batch = db.batch()
      unread.forEach { n ->
        batch.update(
          db.collection("users").document(uid).collection("notifications").document(n.id),
          mapOf("readFlag" to true),
        )
      }
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "users/$uid/notifications")
      Result.failure(e)
    }
  }

  suspend fun toggleBlockUser(currentUser: UserProfile, targetUserId: String): Result<Unit> {
    val uid = requireUserId()
    if (targetUserId == uid) return Result.success(Unit)
    val docPath = "users/$uid"
    return try {
      val isBlocked = currentUser.blockedIds.contains(targetUserId)
      val nextBlocked =
        if (isBlocked) currentUser.blockedIds.filterNot { it == targetUserId }
        else (currentUser.blockedIds + targetUserId).distinct()
      db.collection("users")
        .document(uid)
        .update(
          mapOf(
            "blockedIds" to nextBlocked.take(200),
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

  suspend fun updatePrivacySettings(visibility: String, allowMessages: Boolean): Result<Unit> {
    val uid = requireUserId()
    val docPath = "users/$uid"
    return try {
      db.collection("users")
        .document(uid)
        .update(
          mapOf(
            "visibility" to if (visibility == "private") "private" else "public",
            "allowMessages" to allowMessages,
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

  suspend fun submitReport(
    targetId: String,
    targetType: ReportTargetType,
    reason: String,
  ): Result<Unit> {
    val cleanReason = reason.trim()
    if (cleanReason.length !in 3..300) {
      return Result.failure(IllegalArgumentException("Please enter a reason (3–300 characters)."))
    }
    var docPath = "reports"
    return try {
      val uid = requireUserId()
      val docRef = db.collection("reports").document()
      docPath = docRef.path
      docRef
        .set(
          mapOf(
            "reporterId" to uid,
            "targetId" to targetId.take(128),
            "targetType" to targetType.name,
            "reason" to cleanReason,
            "status" to "OPEN",
            "createdAt" to FieldValue.serverTimestamp(),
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
