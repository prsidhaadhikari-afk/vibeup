package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Message
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.Post
import com.example.data.ReportTargetType
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.PostCard
import com.example.ui.components.ReportDialog
import com.example.ui.components.VibeAvatar
import com.example.ui.components.VibeGradientButton
import com.example.ui.theme.LocalVibeUpColors
import com.example.viewmodel.VibeUpViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
  viewModel: VibeUpViewModel,
  currentUser: UserProfile,
  viewedUserId: String,
  usersState: UiState<List<UserProfile>>,
  postsState: UiState<List<Post>>,
  onBack: (() -> Unit)? = null,
  onMessageUser: (UserProfile) -> Unit,
  onNavigateToHashtag: (String) -> Unit,
) {
  if (onBack != null) {
    BackHandler(onBack = onBack)
  }

  val isOwnProfile = viewedUserId == currentUser.userId
  val allUsers = (usersState as? UiState.Success)?.data ?: emptyList()
  val profile =
    if (isOwnProfile) currentUser
    else allUsers.firstOrNull { it.userId == viewedUserId }
      ?: UserProfile(userId = viewedUserId, username = "creator", displayName = "Vibe Creator")

  val isFollowing = currentUser.followingIds.contains(profile.userId)
  val isBlocked = currentUser.blockedIds.contains(profile.userId)

  var selectedTab by remember { mutableIntStateOf(0) }
  var showEditDialog by remember { mutableStateOf(false) }
  var showReportAccount by remember { mutableStateOf(false) }
  var editingPost by remember { mutableStateOf<Post?>(null) }
  var commentPost by remember { mutableStateOf<Post?>(null) }
  var reportPost by remember { mutableStateOf<Post?>(null) }

  val extra = LocalVibeUpColors.current
  val allPosts = (postsState as? UiState.Success)?.data ?: emptyList()
  val userPosts = allPosts.filter { it.authorId == profile.userId }
  val savedPosts = allPosts.filter { it.savedBy.contains(currentUser.userId) }
  val displayedPosts = if (selectedTab == 0 || !isOwnProfile) userPosts else savedPosts

  LazyColumn(
    contentPadding = PaddingValues(bottom = 32.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
    modifier = Modifier.fillMaxSize(),
  ) {
    item {
      Column(modifier = Modifier.fillMaxWidth()) {
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .height(100.dp)
              .background(extra.primaryGradient),
        ) {
          if (onBack != null) {
            IconButton(
              onClick = onBack,
              modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
            ) {
              Icon(
                Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back",
                tint = Color.White,
              )
            }
          }
        }

        Column(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
          ) {
            VibeAvatar(
              displayName = profile.displayName,
              avatarKey = profile.avatarKey,
              avatarUri = profile.avatarUri,
              size = 72.dp,
            )

            Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
              StatMetric(value = userPosts.size.toString(), label = "Posts")
              StatMetric(value = profile.followersCount.toString(), label = "Followers")
              StatMetric(value = profile.followingCount.toString(), label = "Following")
            }
          }

          Column {
            Text(profile.displayName, style = MaterialTheme.typography.headlineSmall)
            Text(
              "@${profile.username}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }

          if (profile.bio.isNotBlank()) {
            Text(profile.bio, style = MaterialTheme.typography.bodyMedium)
          }

          if (profile.interests.isNotEmpty()) {
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              profile.interests.forEach { tag ->
                Surface(
                  shape = RoundedCornerShape(999.dp),
                  color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                ) {
                  Text(
                    text = tag,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                  )
                }
              }
            }
          }

          if (isOwnProfile) {
            OutlinedButton(
              onClick = { showEditDialog = true },
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.fillMaxWidth().testTag("edit_profile_button"),
            ) {
              Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("Edit Profile")
            }
          } else {
            Row(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Button(
                onClick = { viewModel.toggleFollow(profile) },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).testTag("profile_follow_button"),
              ) {
                Text(if (isFollowing) "Following" else "Follow")
              }
              if (profile.allowMessages && !isBlocked) {
                OutlinedButton(
                  onClick = { onMessageUser(profile) },
                  shape = RoundedCornerShape(14.dp),
                  modifier = Modifier.weight(1f),
                ) {
                  Icon(
                    Icons.AutoMirrored.Rounded.Message,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(Modifier.width(6.dp))
                  Text("Message")
                }
              }
              IconButton(
                onClick = { viewModel.toggleBlockUser(profile.userId, profile.displayName) },
                modifier = Modifier.testTag("block_user_button"),
              ) {
                Icon(
                  Icons.Rounded.Shield,
                  contentDescription = if (isBlocked) "Unblock user" else "Block user",
                  tint = MaterialTheme.colorScheme.error,
                )
              }
              IconButton(
                onClick = { showReportAccount = true },
                modifier = Modifier.testTag("report_user_button"),
              ) {
                Icon(Icons.Rounded.Flag, contentDescription = "Report account")
              }
            }
          }
        }
      }
    }

    if (isOwnProfile) {
      item {
        TabRow(selectedTabIndex = selectedTab) {
          Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("My Posts") })
          Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Saved") })
        }
      }
    }

    if (displayedPosts.isEmpty()) {
      item {
        Box(
          modifier = Modifier.fillMaxWidth().padding(32.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = if (selectedTab == 1 && isOwnProfile) "No saved posts yet." else "No posts yet.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    } else {
      items(displayedPosts, key = { "prof_${it.id}" }) { post ->
        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
          PostCard(
            post = post,
            currentUserId = currentUser.userId,
            isFollowingAuthor = currentUser.followingIds.contains(post.authorId),
            onAuthorClick = {},
            onLikeClick = { viewModel.toggleLikePost(post) },
            onCommentClick = { commentPost = post },
            onSaveClick = { viewModel.toggleSavePost(post) },
            onFollowClick = { viewModel.toggleFollow(profile) },
            onEditClick = { editingPost = post },
            onDeleteClick = { viewModel.deletePost(post.id) },
            onReportClick = { reportPost = post },
            onBlockClick = { viewModel.toggleBlockUser(post.authorId, post.authorName) },
            onHashtagClick = onNavigateToHashtag,
          )
        }
      }
    }
  }

  if (showEditDialog) {
    EditProfileDialog(
      user = currentUser,
      onDismiss = { showEditDialog = false },
      onSave = { username, displayName, bio, avatarKey, avatarUri, onDone ->
        viewModel.saveProfile(
          username = username,
          displayName = displayName,
          bio = bio,
          avatarKey = avatarKey,
          avatarUri = avatarUri,
          interests = currentUser.interests,
          onResult = onDone,
        )
      },
    )
  }

  if (showReportAccount) {
    ReportDialog(
      title = "Report @${profile.username}",
      onDismiss = { showReportAccount = false },
      onSubmit = { reason ->
        viewModel.submitReport(profile.userId, ReportTargetType.USER, reason) { res ->
          if (res.isSuccess) showReportAccount = false
        }
      },
    )
  }

  editingPost?.let { post ->
    CreateOrEditPostDialog(
      initialPost = post,
      onDismiss = { editingPost = null },
      onSubmit = { content, mediaType, mediaKey, mediaUri, onDone ->
        viewModel.updatePost(post.id, content, mediaType, mediaKey, mediaUri, onDone)
      },
    )
  }

  commentPost?.let { post ->
    CommentsBottomSheet(
      title = "Comments on @${post.authorUsername}",
      commentsFlow = viewModel.observePostComments(post.id),
      onDismiss = { commentPost = null },
      onSubmitComment = { text, onDone -> viewModel.addComment(post, text, onDone) },
    )
  }

  reportPost?.let { post ->
    ReportDialog(
      title = "Report Post",
      onDismiss = { reportPost = null },
      onSubmit = { reason ->
        viewModel.submitReport(post.id, ReportTargetType.POST, reason) { res ->
          if (res.isSuccess) reportPost = null
        }
      },
    )
  }
}

@Composable
private fun StatMetric(value: String, label: String) {
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Text(value, style = MaterialTheme.typography.titleLarge)
    Text(
      label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

@Composable
private fun EditProfileDialog(
  user: UserProfile,
  onDismiss: () -> Unit,
  onSave: (
    username: String,
    displayName: String,
    bio: String,
    avatarKey: String,
    avatarUri: String?,
    onDone: (Result<Unit>) -> Unit,
  ) -> Unit,
) {
  var displayName by remember { mutableStateOf(user.displayName) }
  var username by remember { mutableStateOf(user.username) }
  var bio by remember { mutableStateOf(user.bio) }
  var avatarKey by remember { mutableStateOf(user.avatarKey) }
  var avatarUri by remember { mutableStateOf(user.avatarUri) }
  var errorMsg by remember { mutableStateOf<String?>(null) }
  var isSaving by remember { mutableStateOf(false) }

  val picker =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      uri?.let { avatarUri = it.toString() }
    }
  val presets = listOf("purple_spark", "pink_wave", "blue_nova", "sunset_gold")

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Edit Profile", style = MaterialTheme.typography.titleLarge) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          VibeAvatar(displayName = displayName, avatarKey = avatarKey, avatarUri = avatarUri, size = 50.dp)
          presets.forEach { preset ->
            Box(
              modifier =
                Modifier.clickable {
                  avatarKey = preset
                  avatarUri = null
                }
            ) {
              VibeAvatar(displayName = displayName, avatarKey = preset, size = 30.dp)
            }
          }
        }
        OutlinedButton(
          onClick = {
            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
          },
          shape = RoundedCornerShape(12.dp),
        ) {
          Text("Choose Profile Photo")
        }
        OutlinedTextField(
          value = displayName,
          onValueChange = { displayName = it },
          label = { Text("Display Name") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = username,
          onValueChange = { username = it },
          label = { Text("Username") },
          prefix = { Text("@") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = bio,
          onValueChange = { bio = it },
          label = { Text("Bio") },
          maxLines = 3,
          modifier = Modifier.fillMaxWidth(),
        )
        if (errorMsg != null) {
          Text(errorMsg!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }
      }
    },
    confirmButton = {
      if (isSaving) {
        CircularProgressIndicator(modifier = Modifier.size(24.dp))
      } else {
        VibeGradientButton(
          text = "Save",
          onClick = {
            isSaving = true
            errorMsg = null
            onSave(username, displayName, bio, avatarKey, avatarUri) { res ->
              isSaving = false
              res.onSuccess { onDismiss() }.onFailure { errorMsg = it.message ?: "Save failed" }
            }
          },
          testTag = "save_profile_button",
        )
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
  )
}
