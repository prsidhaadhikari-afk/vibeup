package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.Post
import com.example.data.ReportTargetType
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.PostCard
import com.example.ui.components.ReportDialog
import com.example.ui.components.VibeAvatar
import com.example.ui.theme.LocalVibeUpColors
import com.example.viewmodel.VibeUpViewModel

private enum class FeedFilter(val label: String) {
  ALL("All Vibes"),
  FOLLOWING("Following"),
  TRENDING("Trending"),
  SAVED("Saved"),
}

@Composable
fun HomeScreen(
  viewModel: VibeUpViewModel,
  currentUser: UserProfile,
  postsState: UiState<List<Post>>,
  usersState: UiState<List<UserProfile>>,
  onOpenUserProfile: (String) -> Unit,
  onNavigateToHashtag: (String) -> Unit,
) {
  var activeFilter by remember { mutableStateOf(FeedFilter.ALL) }
  var showCreateDialog by remember { mutableStateOf(false) }
  var editingPost by remember { mutableStateOf<Post?>(null) }
  var commentPost by remember { mutableStateOf<Post?>(null) }
  var reportPost by remember { mutableStateOf<Post?>(null) }
  val extra = LocalVibeUpColors.current

  val blockedIds = currentUser.blockedIds.toSet()
  val allCreators =
    ((usersState as? UiState.Success)?.data ?: emptyList()).filter {
      it.userId != currentUser.userId && !blockedIds.contains(it.userId)
    }

  Box(modifier = Modifier.fillMaxSize()) {
    when (postsState) {
      UiState.Loading -> {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          CircularProgressIndicator()
        }
      }
      is UiState.Error -> {
        Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
          Text(postsState.message, color = MaterialTheme.colorScheme.error)
        }
      }
      is UiState.Success -> {
        val visiblePosts = postsState.data.filterNot { blockedIds.contains(it.authorId) }
        val trendingPosts = visiblePosts.sortedByDescending { it.trendingScore + it.likedBy.size }.take(5)
        val filteredPosts =
          when (activeFilter) {
            FeedFilter.ALL -> visiblePosts
            FeedFilter.FOLLOWING ->
              visiblePosts.filter {
                currentUser.followingIds.contains(it.authorId) || it.authorId == currentUser.userId
              }
            FeedFilter.TRENDING -> visiblePosts.sortedByDescending { it.trendingScore + it.likedBy.size }
            FeedFilter.SAVED -> visiblePosts.filter { it.savedBy.contains(currentUser.userId) }
          }

        LazyColumn(
          contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
          modifier = Modifier.fillMaxSize(),
        ) {
          // Hero Vibe Banner
          item {
            Surface(
              shape = RoundedCornerShape(24.dp),
              color = Color.Transparent,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Box(
                modifier =
                  Modifier.fillMaxWidth()
                    .background(extra.primaryGradient, RoundedCornerShape(24.dp))
                    .padding(18.dp),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = "Hey ${currentUser.displayName.substringBefore(" ")} ✨",
                      style = MaterialTheme.typography.titleLarge,
                      color = Color.White,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                      text = "Share Your Vibe. Find Your People.",
                      style = MaterialTheme.typography.bodyMedium,
                      color = Color.White.copy(alpha = 0.9f),
                    )
                  }
                  OutlinedButton(
                    onClick = { showCreateDialog = true },
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.7f)),
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.testTag("hero_create_post_button"),
                  ) {
                    Icon(
                      Icons.Rounded.Add,
                      contentDescription = null,
                      tint = Color.White,
                      modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Post", color = Color.White)
                  }
                }
              }
            }
          }

          // Trending Vibes Carousel
          if (trendingPosts.isNotEmpty()) {
            item {
              Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(
                    imageVector = Icons.Rounded.LocalFireDepartment,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(20.dp),
                  )
                  Spacer(Modifier.width(6.dp))
                  Text("Trending Posts", style = MaterialTheme.typography.titleMedium)
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                  items(trendingPosts, key = { "trend_${it.id}" }) { post ->
                    Surface(
                      shape = RoundedCornerShape(18.dp),
                      color = MaterialTheme.colorScheme.surface,
                      border = BorderStroke(1.dp, extra.cardBorder),
                      modifier =
                        Modifier.width(230.dp).clickable { commentPost = post },
                    ) {
                      Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                          VibeAvatar(
                            displayName = post.authorName,
                            avatarKey = post.authorAvatarKey,
                            size = 28.dp,
                          )
                          Spacer(Modifier.width(8.dp))
                          Text(
                            text = "@${post.authorUsername}",
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                          )
                        }
                        Text(
                          text = post.content,
                          style = MaterialTheme.typography.bodySmall,
                          maxLines = 2,
                          overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                          text = "${post.likedBy.size} likes • ${post.commentsCount} comments",
                          style = MaterialTheme.typography.labelSmall,
                          color = MaterialTheme.colorScheme.primary,
                        )
                      }
                    }
                  }
                }
              }
            }
          }

          // Recommended Creators
          if (allCreators.isNotEmpty()) {
            item {
              Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Recommended Creators", style = MaterialTheme.typography.titleMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                  items(allCreators, key = { "rec_${it.userId}" }) { creator ->
                    val isFollowing = currentUser.followingIds.contains(creator.userId)
                    Surface(
                      shape = RoundedCornerShape(20.dp),
                      color = MaterialTheme.colorScheme.surface,
                      border = BorderStroke(1.dp, extra.cardBorder),
                      modifier =
                        Modifier.width(164.dp).clickable { onOpenUserProfile(creator.userId) },
                    ) {
                      Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(14.dp),
                      ) {
                        VibeAvatar(
                          displayName = creator.displayName,
                          avatarKey = creator.avatarKey,
                          avatarUri = creator.avatarUri,
                          size = 48.dp,
                        )
                        Text(
                          text = creator.displayName,
                          style = MaterialTheme.typography.titleSmall,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                          text = "@${creator.username}",
                          style = MaterialTheme.typography.labelSmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                        )
                        OutlinedButton(
                          onClick = { viewModel.toggleFollow(creator) },
                          shape = RoundedCornerShape(999.dp),
                          contentPadding = PaddingValues(horizontal = 14.dp, vertical = 2.dp),
                          modifier = Modifier.height(32.dp),
                        ) {
                          Text(
                            text = if (isFollowing) "Following" else "Follow",
                            style = MaterialTheme.typography.labelMedium,
                          )
                        }
                      }
                    }
                  }
                }
              }
            }
          }

          // Feed Filter Chips
          item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              items(FeedFilter.entries) { filter ->
                FilterChip(
                  selected = activeFilter == filter,
                  onClick = { activeFilter = filter },
                  label = { Text(filter.label) },
                  modifier = Modifier.testTag("feed_filter_${filter.name.lowercase()}"),
                )
              }
            }
          }

          if (filteredPosts.isEmpty()) {
            item {
              Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, extra.cardBorder),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Column(
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                  modifier = Modifier.padding(28.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(32.dp),
                  )
                  Text(
                    text = "No posts in ${activeFilter.label} yet",
                    style = MaterialTheme.typography.titleMedium,
                  )
                  Text(
                    text = "Follow creators or tap + to share your own vibe.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          } else {
            items(filteredPosts, key = { it.id }) { post ->
              val authorProfile =
                allCreators.firstOrNull { it.userId == post.authorId }
                  ?: UserProfile(
                    userId = post.authorId,
                    username = post.authorUsername,
                    displayName = post.authorName,
                    avatarKey = post.authorAvatarKey,
                  )
              PostCard(
                post = post,
                currentUserId = currentUser.userId,
                isFollowingAuthor = currentUser.followingIds.contains(post.authorId),
                onAuthorClick = { onOpenUserProfile(post.authorId) },
                onLikeClick = { viewModel.toggleLikePost(post) },
                onCommentClick = { commentPost = post },
                onSaveClick = { viewModel.toggleSavePost(post) },
                onFollowClick = { viewModel.toggleFollow(authorProfile) },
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
    }

    FloatingActionButton(
      onClick = { showCreateDialog = true },
      containerColor = MaterialTheme.colorScheme.primary,
      contentColor = MaterialTheme.colorScheme.onPrimary,
      modifier =
        Modifier.align(Alignment.BottomEnd)
          .padding(16.dp)
          .testTag("create_post_fab"),
    ) {
      Icon(Icons.Rounded.Add, contentDescription = "Create post")
    }
  }

  if (showCreateDialog) {
    CreateOrEditPostDialog(
      onDismiss = { showCreateDialog = false },
      onSubmit = { content, mediaType, mediaKey, mediaUri, onDone ->
        viewModel.createPost(content, mediaType, mediaKey, mediaUri, onDone)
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
