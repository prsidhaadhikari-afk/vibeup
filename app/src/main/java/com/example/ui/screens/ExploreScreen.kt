package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.Community
import com.example.data.Post
import com.example.data.ReportTargetType
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.PostCard
import com.example.ui.components.ReportDialog
import com.example.ui.components.VibeAvatar
import com.example.ui.components.drawableForMediaKey
import com.example.ui.theme.LocalVibeUpColors
import com.example.viewmodel.VibeUpViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExploreScreen(
  viewModel: VibeUpViewModel,
  currentUser: UserProfile,
  postsState: UiState<List<Post>>,
  usersState: UiState<List<UserProfile>>,
  communitiesState: UiState<List<Community>>,
  initialHashtag: String = "",
  onOpenUserProfile: (String) -> Unit,
) {
  var searchQuery by remember(initialHashtag) {
    mutableStateOf(if (initialHashtag.isNotBlank()) "#$initialHashtag" else "")
  }
  var selectedTopic by remember { mutableStateOf("All") }
  var commentPost by remember { mutableStateOf<Post?>(null) }
  var reportPost by remember { mutableStateOf<Post?>(null) }
  var editingPost by remember { mutableStateOf<Post?>(null) }
  val extra = LocalVibeUpColors.current

  val blockedIds = currentUser.blockedIds.toSet()
  val topics = listOf("All", "Music", "Photography", "Design", "Lifestyle", "Creative")
  val trendingTags = listOf("goldenhour", "lofi", "dailyvibe", "cityvibes", "music", "studio")

  val q = searchQuery.trim().lowercase().removePrefix("#")
  val users =
    ((usersState as? UiState.Success)?.data ?: emptyList())
      .filter { it.userId != currentUser.userId && !blockedIds.contains(it.userId) }
      .filter {
        q.isBlank() ||
          it.displayName.lowercase().contains(q) ||
          it.username.lowercase().contains(q) ||
          it.interests.any { interest -> interest.lowercase().contains(q) }
      }
      .sortedByDescending { it.followersCount }

  val posts =
    ((postsState as? UiState.Success)?.data ?: emptyList())
      .filterNot { blockedIds.contains(it.authorId) }
      .filter { post ->
        val matchesQuery =
          q.isBlank() ||
            post.content.lowercase().contains(q) ||
            post.authorUsername.lowercase().contains(q) ||
            post.hashtags.any { it.lowercase().contains(q) }
        val matchesTopic =
          selectedTopic == "All" ||
            post.content.lowercase().contains(selectedTopic.lowercase()) ||
            post.hashtags.any { it.lowercase().contains(selectedTopic.lowercase()) }
        matchesQuery && matchesTopic
      }
      .sortedByDescending { it.trendingScore + it.likedBy.size }

  val communities =
    ((communitiesState as? UiState.Success)?.data ?: emptyList()).filter { comm ->
      (q.isBlank() ||
        comm.name.lowercase().contains(q) ||
        comm.topic.lowercase().contains(q) ||
        comm.description.lowercase().contains(q)) &&
        (selectedTopic == "All" || comm.topic.equals(selectedTopic, ignoreCase = true))
    }

  LazyColumn(
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
    modifier = Modifier.fillMaxSize(),
  ) {
    item {
      OutlinedTextField(
        value = searchQuery,
        onValueChange = { searchQuery = it },
        placeholder = { Text("Search users, #hashtags, posts, communities...") },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
        trailingIcon = {
          if (searchQuery.isNotBlank()) {
            IconButton(onClick = { searchQuery = "" }) {
              Icon(Icons.Rounded.Close, contentDescription = "Clear search")
            }
          }
        },
        singleLine = true,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth().testTag("explore_search_input"),
      )
    }

    // Popular Topics
    item {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Popular Topics", style = MaterialTheme.typography.titleMedium)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(topics) { topic ->
            FilterChip(
              selected = selectedTopic == topic,
              onClick = { selectedTopic = topic },
              label = { Text(topic) },
            )
          }
        }
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          trendingTags.forEach { tag ->
            Surface(
              shape = RoundedCornerShape(999.dp),
              color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
              modifier = Modifier.clickable { searchQuery = "#$tag" },
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
              ) {
                Icon(
                  Icons.Rounded.Tag,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.secondary,
                  modifier = Modifier.size(14.dp),
                )
                Spacer(Modifier.width(2.dp))
                Text(
                  text = tag,
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
              }
            }
          }
        }
      }
    }

    // Popular Creators
    item {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Popular Creators", style = MaterialTheme.typography.titleMedium)
        if (usersState is UiState.Loading) {
          CircularProgressIndicator(modifier = Modifier.size(28.dp))
        } else if (users.isEmpty()) {
          Text(
            "No matching creators found.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        } else {
          LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(users, key = { it.userId }) { creator ->
              val isFollowing = currentUser.followingIds.contains(creator.userId)
              Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, extra.cardBorder),
                modifier = Modifier.width(172.dp).clickable { onOpenUserProfile(creator.userId) },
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
                  Text(creator.displayName, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                  Text(
                    "@${creator.username}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                  )
                  Text(
                    "${creator.followersCount} followers",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                  )
                  OutlinedButton(
                    onClick = { viewModel.toggleFollow(creator) },
                    shape = RoundedCornerShape(999.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                    modifier = Modifier.height(32.dp),
                  ) {
                    Text(
                      if (isFollowing) "Following" else "Follow",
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

    // Communities
    item {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            Icons.Rounded.Groups,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
          )
          Spacer(Modifier.width(6.dp))
          Text("Communities", style = MaterialTheme.typography.titleMedium)
        }
        if (communitiesState is UiState.Loading) {
          CircularProgressIndicator(modifier = Modifier.size(28.dp))
        } else if (communities.isEmpty()) {
          Text(
            "No communities match your filter.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        } else {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            communities.forEach { community ->
              val isMember = community.memberIds.contains(currentUser.userId)
              Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, extra.cardBorder),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier.padding(12.dp),
                ) {
                  drawableForMediaKey(community.bannerKey)?.let { resId ->
                    Image(
                      painter = painterResource(resId),
                      contentDescription = community.name,
                      contentScale = ContentScale.Crop,
                      modifier = Modifier.size(56.dp).clip(RoundedCornerShape(14.dp)),
                    )
                    Spacer(Modifier.width(12.dp))
                  }
                  Column(modifier = Modifier.weight(1f)) {
                    Text(community.name, style = MaterialTheme.typography.titleSmall)
                    Text(
                      community.description,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 2,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                      "${community.topic} • ${community.membersCount} members",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.primary,
                    )
                  }
                  Spacer(Modifier.width(8.dp))
                  if (isMember) {
                    OutlinedButton(
                      onClick = { viewModel.toggleJoinCommunity(community) },
                      shape = RoundedCornerShape(999.dp),
                    ) {
                      Text("Joined")
                    }
                  } else {
                    Button(
                      onClick = { viewModel.toggleJoinCommunity(community) },
                      shape = RoundedCornerShape(999.dp),
                    ) {
                      Text("Join")
                    }
                  }
                }
              }
            }
          }
        }
      }
    }

    // Trending Posts
    item {
      Text("Discover Trending Posts", style = MaterialTheme.typography.titleMedium)
    }

    if (posts.isEmpty()) {
      item {
        Text(
          "No trending posts match \"$searchQuery\".",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    } else {
      items(posts, key = { "exp_${it.id}" }) { post ->
        val authorProfile =
          users.firstOrNull { it.userId == post.authorId }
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
          onHashtagClick = { tag -> searchQuery = "#$tag" },
        )
      }
    }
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
