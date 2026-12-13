package com.example.ui.components

import android.content.Intent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Comment
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayCircleFilled
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.MediaType
import com.example.data.Post
import com.example.data.VibePoll
import com.example.ui.theme.LocalVibeUpColors
import com.example.ui.theme.VibeBlue
import com.example.ui.theme.VibeCyan
import com.example.ui.theme.VibePink
import com.example.ui.theme.VibePurple
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun VibeUpLogo(modifier: Modifier = Modifier) {
  val extra = LocalVibeUpColors.current
  Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
    Box(
      modifier =
        Modifier.size(32.dp).clip(RoundedCornerShape(10.dp)).background(extra.primaryGradient),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = Icons.Rounded.AutoAwesome,
        contentDescription = "VibeUp logo",
        tint = Color.White,
        modifier = Modifier.size(18.dp),
      )
    }
    Spacer(Modifier.width(8.dp))
    Text(
      text = "VibeUp",
      style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
      color = MaterialTheme.colorScheme.onBackground,
    )
  }
}

@Composable
fun DarkModeToggleSwitch(
  isDarkMode: Boolean,
  onToggle: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
  compact: Boolean = true,
  testTag: String = "nav_dark_mode_switch",
) {
  val icon = if (isDarkMode) Icons.Rounded.DarkMode else Icons.Rounded.LightMode
  if (compact) {
    Surface(
      shape = RoundedCornerShape(999.dp),
      color = MaterialTheme.colorScheme.surfaceVariant,
      border = BorderStroke(1.dp, LocalVibeUpColors.current.cardBorder),
      modifier = modifier,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
      ) {
        Icon(
          imageVector = icon,
          contentDescription = if (isDarkMode) "Dark mode active" else "Light mode active",
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(4.dp))
        Switch(
          checked = isDarkMode,
          onCheckedChange = onToggle,
          modifier =
            Modifier.scale(0.78f).testTag(testTag).semantics {
              contentDescription = "Toggle dark mode"
            },
          colors =
            SwitchDefaults.colors(
              checkedThumbColor = Color.White,
              checkedTrackColor = VibePurple,
              uncheckedThumbColor = VibePurple,
              uncheckedTrackColor = MaterialTheme.colorScheme.surface,
            ),
        )
      }
    }
  } else {
    Switch(
      checked = isDarkMode,
      onCheckedChange = onToggle,
      modifier = modifier.testTag(testTag),
      thumbContent = {
        Icon(
          imageVector = icon,
          contentDescription = null,
          modifier = Modifier.size(SwitchDefaults.IconSize),
        )
      },
    )
  }
}

@Composable
fun VibeGradientButton(
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  testTag: String = "gradient_button",
) {
  val extra = LocalVibeUpColors.current
  Button(
    onClick = onClick,
    enabled = enabled,
    colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent, contentColor = Color.White),
    contentPadding = PaddingValues(0.dp),
    shape = RoundedCornerShape(16.dp),
    modifier = modifier.height(48.dp).testTag(testTag),
  ) {
    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(
            brush =
              if (enabled) extra.primaryGradient
              else Brush.linearGradient(listOf(Color.Gray.copy(alpha = 0.4f), Color.Gray.copy(alpha = 0.4f))),
            shape = RoundedCornerShape(16.dp),
          ),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = Color.White,
        modifier = Modifier.padding(horizontal = 20.dp),
      )
    }
  }
}

@Composable
fun VibeAvatar(
  displayName: String,
  avatarKey: String,
  avatarUri: String? = null,
  size: Dp = 42.dp,
  modifier: Modifier = Modifier,
) {
  val brush =
    when (avatarKey) {
      "pink_wave" -> Brush.linearGradient(listOf(VibePink, VibePurple))
      "blue_nova" -> Brush.linearGradient(listOf(VibeBlue, VibeCyan))
      "sunset_gold" -> Brush.linearGradient(listOf(Color(0xFFF59E0B), VibePink))
      else -> Brush.linearGradient(listOf(VibePurple, VibeBlue))
    }
  val initials =
    displayName
      .trim()
      .split(" ")
      .filter { it.isNotBlank() }
      .take(2)
      .joinToString("") { it.first().uppercaseChar().toString() }
      .ifBlank { "V" }

  Box(
    modifier =
      modifier
        .size(size)
        .clip(CircleShape)
        .background(brush)
        .border(1.5.dp, Color.White.copy(alpha = 0.35f), CircleShape),
    contentAlignment = Alignment.Center,
  ) {
    if (!avatarUri.isNullOrBlank()) {
      AsyncImage(
        model = avatarUri,
        contentDescription = "$displayName avatar",
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
    } else {
      Text(
        text = initials,
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
        color = Color.White,
      )
    }
  }
}

fun drawableForMediaKey(mediaKey: String?): Int? =
  when (mediaKey) {
    "sunset" -> R.drawable.img_post_sunset_1797168838746
    "creative" -> R.drawable.img_post_creative_1797168839012
    "challenge" -> R.drawable.img_challenge_banner_1797168838192
    "welcome" -> R.drawable.img_welcome_hero_1797168838831
    else -> null
  }

fun formatRelativeTime(ts: Timestamp?): String {
  val date = ts?.toDate() ?: return "Just now"
  val diffSec = ((Date().time - date.time) / 1000L).coerceAtLeast(0L)
  return when {
    diffSec < 60 -> "Just now"
    diffSec < 3600 -> "${diffSec / 60}m ago"
    diffSec < 86400 -> "${diffSec / 3600}h ago"
    else -> SimpleDateFormat("MMM d", Locale.getDefault()).format(date)
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PostCard(
  post: Post,
  currentUserId: String,
  isFollowingAuthor: Boolean,
  onAuthorClick: () -> Unit,
  onLikeClick: () -> Unit,
  onCommentClick: () -> Unit,
  onSaveClick: () -> Unit,
  onFollowClick: () -> Unit,
  onEditClick: () -> Unit,
  onDeleteClick: () -> Unit,
  onReportClick: () -> Unit,
  onBlockClick: () -> Unit,
  onHashtagClick: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val extra = LocalVibeUpColors.current
  val isOwnPost = post.authorId == currentUserId
  val isLiked = post.likedBy.contains(currentUserId)
  val isSaved = post.savedBy.contains(currentUserId)
  var menuExpanded by remember { mutableStateOf(false) }

  val likeScale by
    animateFloatAsState(
      targetValue = if (isLiked) 1.15f else 1f,
      animationSpec = spring(dampingRatio = 0.45f, stiffness = 400f),
      label = "likeScale",
    )
  val likeColor by
    animateColorAsState(
      targetValue = if (isLiked) VibePink else MaterialTheme.colorScheme.onSurfaceVariant,
      label = "likeColor",
    )

  Surface(
    shape = RoundedCornerShape(22.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, extra.cardBorder),
    tonalElevation = 2.dp,
    modifier = modifier.fillMaxWidth().testTag("post_card_${post.id}"),
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.weight(1f).clickable(onClick = onAuthorClick),
        ) {
          VibeAvatar(
            displayName = post.authorName,
            avatarKey = post.authorAvatarKey,
            avatarUri = post.authorAvatarUri,
            size = 42.dp,
          )
          Spacer(Modifier.width(12.dp))
          Column {
            Text(
              text = post.authorName,
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = "@${post.authorUsername} • ${formatRelativeTime(post.createdAt)}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        if (!isOwnPost) {
          OutlinedButton(
            onClick = onFollowClick,
            shape = RoundedCornerShape(999.dp),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
            border =
              BorderStroke(
                1.dp,
                if (isFollowingAuthor) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.primary,
              ),
            modifier = Modifier.height(34.dp).testTag("follow_post_author_${post.authorId}"),
          ) {
            Text(
              text = if (isFollowingAuthor) "Following" else "Follow",
              style = MaterialTheme.typography.labelMedium,
              color =
                if (isFollowingAuthor) MaterialTheme.colorScheme.onSurfaceVariant
                else MaterialTheme.colorScheme.primary,
            )
          }
        }

        Box {
          IconButton(
            onClick = { menuExpanded = true },
            modifier = Modifier.testTag("post_menu_${post.id}"),
          ) {
            Icon(
              imageVector = Icons.Rounded.MoreVert,
              contentDescription = "Post options",
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
            if (isOwnPost) {
              DropdownMenuItem(
                text = { Text("Edit Post") },
                leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                onClick = {
                  menuExpanded = false
                  onEditClick()
                },
              )
              DropdownMenuItem(
                text = { Text("Delete Post", color = MaterialTheme.colorScheme.error) },
                leadingIcon = {
                  Icon(Icons.Rounded.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                },
                onClick = {
                  menuExpanded = false
                  onDeleteClick()
                },
              )
            } else {
              DropdownMenuItem(
                text = { Text("Report Post") },
                leadingIcon = { Icon(Icons.Rounded.Flag, contentDescription = null) },
                onClick = {
                  menuExpanded = false
                  onReportClick()
                },
              )
              DropdownMenuItem(
                text = { Text("Block @${post.authorUsername}", color = MaterialTheme.colorScheme.error) },
                leadingIcon = {
                  Icon(Icons.Rounded.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                },
                onClick = {
                  menuExpanded = false
                  onBlockClick()
                },
              )
            }
          }
        }
      }

      Spacer(Modifier.height(12.dp))
      Text(
        text = post.content,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurface,
      )

      if (post.hashtags.isNotEmpty()) {
        Spacer(Modifier.height(10.dp))
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          post.hashtags.forEach { tag ->
            Surface(
              shape = RoundedCornerShape(999.dp),
              color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
              modifier = Modifier.clickable { onHashtagClick(tag) },
            ) {
              Text(
                text = "#$tag",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              )
            }
          }
        }
      }

      val mediaType = MediaType.fromRaw(post.mediaType)
      val resId = drawableForMediaKey(post.mediaKey)
      if (mediaType != MediaType.TEXT && (resId != null || !post.mediaUri.isNullOrBlank())) {
        Spacer(Modifier.height(12.dp))
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .height(210.dp)
              .clip(RoundedCornerShape(18.dp))
              .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
          if (!post.mediaUri.isNullOrBlank()) {
            AsyncImage(
              model = post.mediaUri,
              contentDescription = "Post attachment",
              contentScale = ContentScale.Crop,
              modifier = Modifier.fillMaxSize(),
            )
          } else if (resId != null) {
            Image(
              painter = painterResource(id = resId),
              contentDescription = "Post visual",
              contentScale = ContentScale.Crop,
              modifier = Modifier.fillMaxSize(),
            )
          }
          if (mediaType == MediaType.VIDEO) {
            Box(
              modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.25f)),
              contentAlignment = Alignment.Center,
            ) {
              Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color.Black.copy(alpha = 0.65f),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.PlayCircleFilled,
                    contentDescription = "Video reel",
                    tint = Color.White,
                    modifier = Modifier.size(22.dp),
                  )
                  Spacer(Modifier.width(6.dp))
                  Text("Vibe Reel", style = MaterialTheme.typography.labelMedium, color = Color.White)
                }
              }
            }
          }
        }
      }

      Spacer(Modifier.height(12.dp))
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(
            onClick = onLikeClick,
            modifier = Modifier.testTag("like_button_${post.id}"),
          ) {
            Icon(
              imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
              contentDescription = "Like post",
              tint = likeColor,
              modifier = Modifier.scale(likeScale),
            )
          }
          Text(
            text = post.likedBy.size.toString(),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(Modifier.width(10.dp))
          IconButton(
            onClick = onCommentClick,
            modifier = Modifier.testTag("comment_button_${post.id}"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.Comment,
              contentDescription = "Comments",
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Text(
            text = post.commentsCount.toString(),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(Modifier.width(10.dp))
          IconButton(
            onClick = {
              val shareIntent =
                Intent(Intent.ACTION_SEND).apply {
                  type = "text/plain"
                  putExtra(Intent.EXTRA_TEXT, "${post.authorName} on VibeUp: ${post.content}")
                }
              context.startActivity(Intent.createChooser(shareIntent, "Share Vibe"))
            },
            modifier = Modifier.testTag("share_button_${post.id}"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Share,
              contentDescription = "Share post",
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        IconButton(
          onClick = onSaveClick,
          modifier = Modifier.testTag("save_button_${post.id}"),
        ) {
          Icon(
            imageVector = if (isSaved) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
            contentDescription = if (isSaved) "Remove bookmark" else "Save post",
            tint = if (isSaved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}

@Composable
fun PollCard(
  poll: VibePoll,
  currentUserId: String,
  onVote: (Int) -> Unit,
  onDelete: () -> Unit,
  onReport: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val extra = LocalVibeUpColors.current
  val userVoteIndex = poll.votedBy[currentUserId]?.toInt()
  val hasVoted = userVoteIndex != null
  val total = poll.totalVotes.coerceAtLeast(0L)
  var menuOpen by remember { mutableStateOf(false) }

  Surface(
    shape = RoundedCornerShape(22.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, extra.cardBorder),
    tonalElevation = 2.dp,
    modifier = modifier.fillMaxWidth().testTag("poll_card_${poll.id}"),
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
          VibeAvatar(displayName = poll.authorName, avatarKey = poll.authorAvatarKey, size = 36.dp)
          Spacer(Modifier.width(10.dp))
          Column {
            Text(poll.authorName, style = MaterialTheme.typography.titleSmall)
            Text(
              text = "${poll.category} • ${formatRelativeTime(poll.createdAt)}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        Box {
          IconButton(onClick = { menuOpen = true }) {
            Icon(Icons.Rounded.MoreVert, contentDescription = "Poll options")
          }
          DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            if (poll.authorId == currentUserId) {
              DropdownMenuItem(
                text = { Text("Delete Poll", color = MaterialTheme.colorScheme.error) },
                onClick = {
                  menuOpen = false
                  onDelete()
                },
              )
            } else {
              DropdownMenuItem(
                text = { Text("Report Poll") },
                onClick = {
                  menuOpen = false
                  onReport()
                },
              )
            }
          }
        }
      }

      Spacer(Modifier.height(12.dp))
      Text(
        text = poll.question,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Spacer(Modifier.height(12.dp))

      poll.optionLabels.forEachIndexed { idx, label ->
        val votes = poll.optionVotes.getOrElse(idx) { 0L }
        val fraction = if (total > 0L) votes.toFloat() / total.toFloat() else 0f
        val animatedFraction by animateFloatAsState(targetValue = fraction, label = "pollFraction")
        val isSelected = userVoteIndex == idx

        Box(
          modifier =
            Modifier.fillMaxWidth()
              .padding(vertical = 4.dp)
              .height(48.dp)
              .clip(RoundedCornerShape(14.dp))
              .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
              .border(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) MaterialTheme.colorScheme.primary else extra.cardBorder,
                shape = RoundedCornerShape(14.dp),
              )
              .clickable(enabled = !hasVoted) { onVote(idx) }
              .testTag("poll_option_${poll.id}_$idx"),
        ) {
          if (hasVoted) {
            Box(
              modifier =
                Modifier.fillMaxHeight()
                  .fillMaxWidth(animatedFraction.coerceIn(0f, 1f))
                  .background(
                    if (isSelected) extra.primaryGradient
                    else Brush.linearGradient(
                      listOf(
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                        MaterialTheme.colorScheme.secondary.copy(alpha = 0.20f),
                      )
                    )
                  )
            )
          }
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
              if (isSelected) {
                Icon(
                  imageVector = Icons.Rounded.CheckCircle,
                  contentDescription = "Selected option",
                  tint = if (animatedFraction > 0.45f) Color.White else MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
              }
              Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color =
                  if (isSelected && animatedFraction > 0.55f) Color.White
                  else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            if (hasVoted) {
              val pct = (fraction * 100f).toInt()
              Text(
                text = "$pct%",
                style = MaterialTheme.typography.labelLarge,
                color =
                  if (isSelected && animatedFraction > 0.85f) Color.White
                  else MaterialTheme.colorScheme.onSurface,
              )
            }
          }
        }
      }

      Spacer(Modifier.height(8.dp))
      Text(
        text =
          if (hasVoted) "$total votes • Vote locked"
          else "$total votes • Tap an option to vote",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
fun ReportDialog(
  title: String,
  onDismiss: () -> Unit,
  onSubmit: (String) -> Unit,
) {
  var selectedReason by remember { mutableStateOf("Spam or misleading content") }
  var customReason by remember { mutableStateOf("") }
  val presets =
    listOf(
      "Spam or misleading content",
      "Harassment or unkind behavior",
      "Inappropriate or unsafe media",
      "Impersonation",
    )

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(title, style = MaterialTheme.typography.titleLarge) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          "Help keep VibeUp welcoming and age-appropriate. Choose a reason:",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        presets.forEach { reason ->
          Surface(
            shape = RoundedCornerShape(12.dp),
            color =
              if (selectedReason == reason) MaterialTheme.colorScheme.primaryContainer
              else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.fillMaxWidth().clickable { selectedReason = reason },
          ) {
            Text(
              text = reason,
              style = MaterialTheme.typography.bodyMedium,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            )
          }
        }
        OutlinedTextField(
          value = customReason,
          onValueChange = { customReason = it },
          label = { Text("Additional details (optional)") },
          maxLines = 3,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val finalReason =
            if (customReason.isBlank()) selectedReason else "$selectedReason: ${customReason.trim()}"
          onSubmit(finalReason)
        },
        modifier = Modifier.testTag("submit_report_button"),
      ) {
        Text("Submit Report")
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
  )
}
