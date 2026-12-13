package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>
  data class Success<T>(val data: T) : UiState<T>
  data class Error(val message: String) : UiState<Nothing>
}

enum class MediaType {
  TEXT,
  IMAGE,
  VIDEO;

  companion object {
    fun fromRaw(raw: String?): MediaType =
      entries.firstOrNull { it.name == raw } ?: TEXT
  }
}

enum class NotificationType {
  LIKE,
  COMMENT,
  FOLLOW,
  MESSAGE,
  CHALLENGE;

  companion object {
    fun fromRaw(raw: String?): NotificationType =
      entries.firstOrNull { it.name == raw } ?: LIKE
  }
}

enum class ReportTargetType {
  POST,
  USER,
  COMMENT,
  POLL,
  CHALLENGE_RESPONSE
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
  @DocumentId val id: String = "",
  val userId: String = "",
  val username: String = "",
  val displayName: String = "",
  val bio: String = "",
  val avatarKey: String = "purple_spark",
  val avatarUri: String? = null,
  val visibility: String = "public",
  val allowMessages: Boolean = true,
  val followersCount: Long = 0L,
  val followingCount: Long = 0L,
  val followerIds: List<String> = emptyList(),
  val followingIds: List<String> = emptyList(),
  val blockedIds: List<String> = emptyList(),
  val joinedCommunityIds: List<String> = emptyList(),
  val interests: List<String> = emptyList(),
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Post(
  @DocumentId val id: String = "",
  val authorId: String = "",
  val authorName: String = "",
  val authorUsername: String = "",
  val authorAvatarKey: String = "purple_spark",
  val authorAvatarUri: String? = null,
  val content: String = "",
  val mediaType: String = "TEXT",
  val mediaKey: String? = null,
  val mediaUri: String? = null,
  val hashtags: List<String> = emptyList(),
  val likedBy: List<String> = emptyList(),
  val savedBy: List<String> = emptyList(),
  val commentsCount: Long = 0L,
  val trendingScore: Long = 0L,
  val visibility: String = "public",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Comment(
  @DocumentId val id: String = "",
  val parentId: String = "",
  val authorId: String = "",
  val authorName: String = "",
  val authorAvatarKey: String = "purple_spark",
  val text: String = "",
  val visibility: String = "public",
  @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class VibePoll(
  @DocumentId val id: String = "",
  val authorId: String = "",
  val authorName: String = "",
  val authorUsername: String = "",
  val authorAvatarKey: String = "purple_spark",
  val question: String = "",
  val category: String = "Lifestyle",
  val optionLabels: List<String> = emptyList(),
  val optionVotes: List<Long> = emptyList(),
  val votedBy: Map<String, Long> = emptyMap(),
  val totalVotes: Long = 0L,
  val trendingScore: Long = 0L,
  val visibility: String = "public",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class DailyChallenge(
  @DocumentId val id: String = "",
  val authorId: String = "",
  val title: String = "",
  val prompt: String = "",
  val hashtag: String = "#DailyVibe",
  val bannerKey: String = "challenge",
  val featuredDay: Boolean = false,
  val participantsCount: Long = 0L,
  val popularityScore: Long = 0L,
  val visibility: String = "public",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ChallengeResponse(
  @DocumentId val id: String = "",
  val challengeId: String = "",
  val authorId: String = "",
  val authorName: String = "",
  val authorUsername: String = "",
  val authorAvatarKey: String = "purple_spark",
  val content: String = "",
  val mediaUri: String? = null,
  val likedBy: List<String> = emptyList(),
  val commentsCount: Long = 0L,
  val visibility: String = "public",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Community(
  @DocumentId val id: String = "",
  val creatorId: String = "",
  val name: String = "",
  val description: String = "",
  val topic: String = "Creative",
  val bannerKey: String = "welcome",
  val memberIds: List<String> = emptyList(),
  val membersCount: Long = 0L,
  val visibility: String = "public",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Chat(
  @DocumentId val id: String = "",
  val participantIds: List<String> = emptyList(),
  val participantNames: Map<String, String> = emptyMap(),
  val participantAvatars: Map<String, String> = emptyMap(),
  val lastMessage: String = "",
  val lastSenderId: String = "",
  val unreadBy: List<String> = emptyList(),
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
  @DocumentId val id: String = "",
  val chatId: String = "",
  val senderId: String = "",
  val participantIds: List<String> = emptyList(),
  val text: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
  @DocumentId val id: String = "",
  val recipientId: String = "",
  val actorId: String = "",
  val actorName: String = "",
  val actorAvatarKey: String = "purple_spark",
  val type: String = "LIKE",
  val message: String = "",
  val targetId: String? = null,
  val readFlag: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
)

object SafetyModerator {
  private val blockedTerms =
    listOf("hate", "violence", "harass", "scam", "spamlink", "abusive", "slur")

  fun checkContent(text: String): String? {
    val normalized = text.lowercase()
    val hit = blockedTerms.firstOrNull { normalized.contains(it) }
    return if (hit != null) {
      "Your post was flagged by VibeUp Community Safety for containing restricted language."
    } else {
      null
    }
  }

  fun extractHashtags(text: String): List<String> {
    return Regex("#([A-Za-z0-9_]{2,24})")
      .findAll(text)
      .map { it.groupValues[1].lowercase() }
      .distinct()
      .take(10)
      .toList()
  }
}
