package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppNotification
import com.example.data.ChallengeResponse
import com.example.data.Chat
import com.example.data.ChatMessage
import com.example.data.Comment
import com.example.data.Community
import com.example.data.DailyChallenge
import com.example.data.MediaType
import com.example.data.MessagingSafetyRepository
import com.example.data.Post
import com.example.data.ReportTargetType
import com.example.data.SocialRepository
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.VibeHubRepository
import com.example.data.VibePoll
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class VibeUpViewModel(
  private val socialRepo: SocialRepository,
  private val vibeHubRepo: VibeHubRepository,
  private val messagingRepo: MessagingSafetyRepository,
  val currentUserId: String,
) : ViewModel() {

  private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
  val toastEvents = _toastEvents.asSharedFlow()

  init {
    viewModelScope.launch { socialRepo.seedInitialCommunityDataIfEmpty() }
  }

  val currentUserProfile: StateFlow<UiState<UserProfile?>> =
    socialRepo
      .observeUserProfile(currentUserId)
      .toUiState("Failed to load profile")
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

  val publicUsers: StateFlow<UiState<List<UserProfile>>> =
    socialRepo
      .observePublicUsers()
      .toUiState("Failed to load creators")
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

  val posts: StateFlow<UiState<List<Post>>> =
    socialRepo
      .observePublicPosts()
      .toUiState("Failed to load feed")
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

  val polls: StateFlow<UiState<List<VibePoll>>> =
    vibeHubRepo
      .observePolls()
      .toUiState("Failed to load polls")
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

  val challenges: StateFlow<UiState<List<DailyChallenge>>> =
    vibeHubRepo
      .observeChallenges()
      .toUiState("Failed to load daily challenges")
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

  val communities: StateFlow<UiState<List<Community>>> =
    messagingRepo
      .observeCommunities()
      .toUiState("Failed to load communities")
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

  val chats: StateFlow<UiState<List<Chat>>> =
    messagingRepo
      .observeChats(currentUserId)
      .toUiState("Failed to load conversations")
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

  val notifications: StateFlow<UiState<List<AppNotification>>> =
    messagingRepo
      .observeNotifications(currentUserId)
      .toUiState("Failed to load notifications")
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

  fun observePostComments(postId: String): Flow<UiState<List<Comment>>> =
    socialRepo.observePostComments(postId).toUiState("Failed to load comments")

  fun observeChallengeResponses(challengeId: String): Flow<UiState<List<ChallengeResponse>>> =
    vibeHubRepo.observeChallengeResponses(challengeId).toUiState("Failed to load responses")

  fun observeResponseComments(challengeId: String, responseId: String): Flow<UiState<List<Comment>>> =
    vibeHubRepo
      .observeResponseComments(challengeId, responseId)
      .toUiState("Failed to load comments")

  fun observeChatMessages(chatId: String): Flow<UiState<List<ChatMessage>>> =
    messagingRepo.observeMessages(chatId, currentUserId).toUiState("Failed to load messages")

  fun deterministicChatId(otherUserId: String): String =
    messagingRepo.deterministicChatId(currentUserId, otherUserId)

  private fun currentActorOrFallback(): UserProfile =
    (currentUserProfile.value as? UiState.Success)?.data
      ?: UserProfile(
        userId = currentUserId,
        username = "vibeuser",
        displayName = "Vibe Creator",
        avatarKey = "purple_spark",
      )

  fun saveProfile(
    username: String,
    displayName: String,
    bio: String,
    avatarKey: String,
    avatarUri: String?,
    interests: List<String>,
    onResult: (Result<Unit>) -> Unit = {},
  ) {
    viewModelScope.launch {
      val result =
        socialRepo.createOrUpdateProfile(
          username = username,
          displayName = displayName,
          bio = bio,
          avatarKey = avatarKey,
          avatarUri = avatarUri,
          interests = interests,
        )
      result
        .onSuccess { _toastEvents.tryEmit("Profile saved!") }
        .onFailure { _toastEvents.tryEmit(it.message ?: "Could not save profile") }
      onResult(result)
    }
  }

  fun createPost(
    content: String,
    mediaType: MediaType,
    mediaKey: String?,
    mediaUri: String?,
    onResult: (Result<Unit>) -> Unit = {},
  ) {
    viewModelScope.launch {
      val result =
        socialRepo.createPost(
          author = currentActorOrFallback(),
          content = content,
          mediaType = mediaType,
          mediaKey = mediaKey,
          mediaUri = mediaUri,
        )
      result
        .onSuccess { _toastEvents.tryEmit("Vibe shared!") }
        .onFailure { _toastEvents.tryEmit(it.message ?: "Could not publish post") }
      onResult(result)
    }
  }

  fun updatePost(
    postId: String,
    content: String,
    mediaType: MediaType,
    mediaKey: String?,
    mediaUri: String?,
    onResult: (Result<Unit>) -> Unit = {},
  ) {
    viewModelScope.launch {
      val result = socialRepo.updatePost(postId, content, mediaType, mediaKey, mediaUri)
      result
        .onSuccess { _toastEvents.tryEmit("Post updated") }
        .onFailure { _toastEvents.tryEmit(it.message ?: "Could not update post") }
      onResult(result)
    }
  }

  fun deletePost(postId: String) {
    viewModelScope.launch {
      socialRepo
        .deletePost(postId)
        .onSuccess { _toastEvents.tryEmit("Post deleted") }
        .onFailure { _toastEvents.tryEmit(it.message ?: "Could not delete post") }
    }
  }

  fun toggleLikePost(post: Post) {
    viewModelScope.launch {
      socialRepo.toggleLikePost(post, currentActorOrFallback()).onFailure {
        _toastEvents.tryEmit(it.message ?: "Unable to update like")
      }
    }
  }

  fun toggleSavePost(post: Post) {
    viewModelScope.launch {
      socialRepo
        .toggleSavePost(post)
        .onSuccess {
          val msg = if (post.savedBy.contains(currentUserId)) "Removed from saved" else "Saved to favorites"
          _toastEvents.tryEmit(msg)
        }
        .onFailure { _toastEvents.tryEmit(it.message ?: "Unable to save post") }
    }
  }

  fun addComment(post: Post, text: String, onResult: (Result<Unit>) -> Unit = {}) {
    viewModelScope.launch {
      val result = socialRepo.addComment(post, currentActorOrFallback(), text)
      result.onFailure { _toastEvents.tryEmit(it.message ?: "Could not post comment") }
      onResult(result)
    }
  }

  fun toggleFollow(targetUser: UserProfile) {
    viewModelScope.launch {
      socialRepo
        .toggleFollowUser(targetUser, currentActorOrFallback())
        .onFailure { _toastEvents.tryEmit(it.message ?: "Could not update follow") }
    }
  }

  fun createPoll(
    question: String,
    category: String,
    options: List<String>,
    onResult: (Result<Unit>) -> Unit = {},
  ) {
    viewModelScope.launch {
      val result = vibeHubRepo.createPoll(currentActorOrFallback(), question, category, options)
      result
        .onSuccess { _toastEvents.tryEmit("Vibe Poll launched!") }
        .onFailure { _toastEvents.tryEmit(it.message ?: "Could not create poll") }
      onResult(result)
    }
  }

  fun votePoll(pollId: String, optionIndex: Int) {
    viewModelScope.launch {
      vibeHubRepo
        .votePoll(pollId, optionIndex)
        .onSuccess { _toastEvents.tryEmit("Vote recorded!") }
        .onFailure { _toastEvents.tryEmit(it.message ?: "Unable to vote") }
    }
  }

  fun deletePoll(pollId: String) {
    viewModelScope.launch {
      vibeHubRepo
        .deletePoll(pollId)
        .onSuccess { _toastEvents.tryEmit("Poll deleted") }
        .onFailure { _toastEvents.tryEmit(it.message ?: "Could not delete poll") }
    }
  }

  fun submitChallengeResponse(
    challengeId: String,
    content: String,
    mediaUri: String?,
    onResult: (Result<Unit>) -> Unit = {},
  ) {
    viewModelScope.launch {
      val result =
        vibeHubRepo.submitChallengeResponse(
          challengeId = challengeId,
          author = currentActorOrFallback(),
          content = content,
          mediaUri = mediaUri,
        )
      result
        .onSuccess { _toastEvents.tryEmit("Challenge entry shared!") }
        .onFailure { _toastEvents.tryEmit(it.message ?: "Could not submit entry") }
      onResult(result)
    }
  }

  fun toggleLikeResponse(response: ChallengeResponse) {
    viewModelScope.launch {
      vibeHubRepo.toggleLikeChallengeResponse(response).onFailure {
        _toastEvents.tryEmit(it.message ?: "Unable to like response")
      }
    }
  }

  fun addResponseComment(
    challengeId: String,
    responseId: String,
    text: String,
    onResult: (Result<Unit>) -> Unit = {},
  ) {
    viewModelScope.launch {
      val result =
        vibeHubRepo.addChallengeResponseComment(
          challengeId = challengeId,
          responseId = responseId,
          actor = currentActorOrFallback(),
          text = text,
        )
      result.onFailure { _toastEvents.tryEmit(it.message ?: "Could not post comment") }
      onResult(result)
    }
  }

  fun toggleJoinCommunity(community: Community) {
    viewModelScope.launch {
      messagingRepo
        .toggleJoinCommunity(community, currentActorOrFallback())
        .onSuccess {
          val joined = community.memberIds.contains(currentUserId)
          _toastEvents.tryEmit(if (joined) "Left ${community.name}" else "Joined ${community.name}")
        }
        .onFailure { _toastEvents.tryEmit(it.message ?: "Could not update membership") }
    }
  }

  fun sendMessage(
    recipient: UserProfile,
    text: String,
    onResult: (Result<String>) -> Unit = {},
  ) {
    viewModelScope.launch {
      val result = messagingRepo.sendMessage(currentActorOrFallback(), recipient, text)
      result.onFailure { _toastEvents.tryEmit(it.message ?: "Could not send message") }
      onResult(result)
    }
  }

  fun markChatRead(chat: Chat) {
    viewModelScope.launch { messagingRepo.markChatRead(chat) }
  }

  fun markNotificationRead(notificationId: String) {
    viewModelScope.launch { messagingRepo.markNotificationRead(notificationId) }
  }

  fun markAllNotificationsRead(list: List<AppNotification>) {
    viewModelScope.launch {
      messagingRepo
        .markAllNotificationsRead(list)
        .onSuccess { _toastEvents.tryEmit("All caught up!") }
    }
  }

  fun toggleBlockUser(targetUserId: String, displayName: String) {
    viewModelScope.launch {
      val actor = currentActorOrFallback()
      val wasBlocked = actor.blockedIds.contains(targetUserId)
      messagingRepo
        .toggleBlockUser(actor, targetUserId)
        .onSuccess {
          _toastEvents.tryEmit(if (wasBlocked) "Unblocked $displayName" else "Blocked $displayName")
        }
        .onFailure { _toastEvents.tryEmit(it.message ?: "Could not update block list") }
    }
  }

  fun updatePrivacySettings(isPrivate: Boolean, allowMessages: Boolean) {
    viewModelScope.launch {
      messagingRepo
        .updatePrivacySettings(if (isPrivate) "private" else "public", allowMessages)
        .onSuccess { _toastEvents.tryEmit("Privacy settings updated") }
        .onFailure { _toastEvents.tryEmit(it.message ?: "Could not update privacy") }
    }
  }

  fun submitReport(
    targetId: String,
    targetType: ReportTargetType,
    reason: String,
    onResult: (Result<Unit>) -> Unit = {},
  ) {
    viewModelScope.launch {
      val result = messagingRepo.submitReport(targetId, targetType, reason)
      result
        .onSuccess { _toastEvents.tryEmit("Report submitted. Thank you for keeping VibeUp safe.") }
        .onFailure { _toastEvents.tryEmit(it.message ?: "Could not submit report") }
      onResult(result)
    }
  }

  private fun <T> Flow<T>.toUiState(fallbackError: String): Flow<UiState<T>> =
    map<T, UiState<T>> { UiState.Success(it) }.catch { error ->
      val firestoreError =
        generateSequence(error) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
      if (firestoreError == null && error is CancellationException) throw error
      val rootError = firestoreError ?: error
      Log.w("VibeUpVM", fallbackError, rootError)
      emit(UiState.Error(rootError.message ?: fallbackError))
    }
}
