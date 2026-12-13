package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.Comment
import com.example.data.MediaType
import com.example.data.Post
import com.example.data.UiState
import com.example.ui.components.VibeAvatar
import com.example.ui.components.VibeGradientButton
import com.example.ui.components.drawableForMediaKey
import com.example.ui.components.formatRelativeTime
import com.example.ui.theme.LocalVibeUpColors
import kotlinx.coroutines.flow.Flow

@Composable
fun CreateOrEditPostDialog(
  initialPost: Post? = null,
  onDismiss: () -> Unit,
  onSubmit: (content: String, mediaType: MediaType, mediaKey: String?, mediaUri: String?, onDone: (Result<Unit>) -> Unit) -> Unit,
) {
  var content by remember { mutableStateOf(initialPost?.content ?: "") }
  var mediaType by remember {
    mutableStateOf(MediaType.fromRaw(initialPost?.mediaType))
  }
  var mediaKey by remember { mutableStateOf(initialPost?.mediaKey) }
  var mediaUri by remember { mutableStateOf(initialPost?.mediaUri) }
  var errorMsg by remember { mutableStateOf<String?>(null) }
  var isSubmitting by remember { mutableStateOf(false) }

  val photoPicker =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      uri?.let {
        mediaUri = it.toString()
        mediaKey = null
        if (mediaType == MediaType.TEXT) mediaType = MediaType.IMAGE
      }
    }

  val presetVisuals = listOf("sunset" to "Sunset", "creative" to "Studio", "challenge" to "Desk")

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(
        text = if (initialPost == null) "Share a Vibe" else "Edit Post",
        style = MaterialTheme.typography.titleLarge,
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = content,
          onValueChange = { content = it },
          label = { Text("What's your vibe today? Add #hashtags") },
          minLines = 3,
          maxLines = 6,
          modifier = Modifier.fillMaxWidth().testTag("post_content_input"),
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          FilterChip(
            selected = mediaType == MediaType.TEXT,
            onClick = {
              mediaType = MediaType.TEXT
              mediaKey = null
              mediaUri = null
            },
            label = { Text("Text") },
          )
          FilterChip(
            selected = mediaType == MediaType.IMAGE,
            onClick = {
              mediaType = MediaType.IMAGE
              if (mediaKey == null && mediaUri == null) mediaKey = "sunset"
            },
            leadingIcon = { Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp)) },
            label = { Text("Photo") },
          )
          FilterChip(
            selected = mediaType == MediaType.VIDEO,
            onClick = {
              mediaType = MediaType.VIDEO
              if (mediaKey == null && mediaUri == null) mediaKey = "challenge"
            },
            leadingIcon = { Icon(Icons.Rounded.Videocam, contentDescription = null, modifier = Modifier.size(16.dp)) },
            label = { Text("Reel") },
          )
        }

        if (mediaType != MediaType.TEXT) {
          Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            OutlinedButton(
              onClick = {
                photoPicker.launch(
                  PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
              },
              shape = RoundedCornerShape(12.dp),
            ) {
              Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("Device Photo")
            }
            if (mediaUri != null || mediaKey != null) {
              TextButton(
                onClick = {
                  mediaUri = null
                  mediaKey = null
                }
              ) {
                Text("Clear")
              }
            }
          }

          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(presetVisuals) { (key, label) ->
              val selected = mediaKey == key && mediaUri == null
              Surface(
                shape = RoundedCornerShape(12.dp),
                border =
                  BorderStroke(
                    width = if (selected) 2.dp else 1.dp,
                    color =
                      if (selected) MaterialTheme.colorScheme.primary
                      else LocalVibeUpColors.current.cardBorder,
                  ),
                modifier =
                  Modifier.clickable {
                    mediaKey = key
                    mediaUri = null
                  },
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                ) {
                  drawableForMediaKey(key)?.let { resId ->
                    Image(
                      painter = painterResource(resId),
                      contentDescription = label,
                      contentScale = ContentScale.Crop,
                      modifier = Modifier.size(28.dp).clip(RoundedCornerShape(6.dp)),
                    )
                    Spacer(Modifier.width(6.dp))
                  }
                  Text(label, style = MaterialTheme.typography.labelMedium)
                }
              }
            }
          }

          if (!mediaUri.isNullOrBlank()) {
            AsyncImage(
              model = mediaUri,
              contentDescription = "Selected photo",
              contentScale = ContentScale.Crop,
              modifier = Modifier.fillMaxWidth().height(110.dp).clip(RoundedCornerShape(12.dp)),
            )
          }
        }

        if (errorMsg != null) {
          Text(
            text = errorMsg!!,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
          )
        }
      }
    },
    confirmButton = {
      if (isSubmitting) {
        CircularProgressIndicator(modifier = Modifier.size(24.dp))
      } else {
        VibeGradientButton(
          text = if (initialPost == null) "Publish" else "Save",
          onClick = {
            if (content.isBlank()) {
              errorMsg = "Please write something before posting."
              return@VibeGradientButton
            }
            isSubmitting = true
            errorMsg = null
            onSubmit(content, mediaType, mediaKey, mediaUri) { res ->
              isSubmitting = false
              res.onSuccess { onDismiss() }.onFailure { errorMsg = it.message ?: "Failed to save post" }
            }
          },
          testTag = "submit_post_button",
        )
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommentsBottomSheet(
  title: String,
  commentsFlow: Flow<UiState<List<Comment>>>,
  onDismiss: () -> Unit,
  onSubmitComment: (String, (Result<Unit>) -> Unit) -> Unit,
) {
  val commentsState by commentsFlow.collectAsStateWithLifecycle(initialValue = UiState.Loading)
  var commentText by remember { mutableStateOf("") }
  var isSending by remember { mutableStateOf(false) }

  ModalBottomSheet(onDismissRequest = onDismiss) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text(title, style = MaterialTheme.typography.titleLarge)
        IconButton(onClick = onDismiss) {
          Icon(Icons.Rounded.Close, contentDescription = "Close comments")
        }
      }

      HorizontalDivider()

      when (val state = commentsState) {
        UiState.Loading -> {
          Box(Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
          }
        }
        is UiState.Error -> {
          Text(state.message, color = MaterialTheme.colorScheme.error)
        }
        is UiState.Success -> {
          if (state.data.isEmpty()) {
            Box(Modifier.fillMaxWidth().padding(vertical = 24.dp), contentAlignment = Alignment.Center) {
              Text(
                "No comments yet. Be the first to share a reaction!",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          } else {
            LazyColumn(
              modifier = Modifier.fillMaxWidth().height(240.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
              contentPadding = PaddingValues(vertical = 4.dp),
            ) {
              items(state.data, key = { it.id }) { comment ->
                Row(
                  verticalAlignment = Alignment.Top,
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  VibeAvatar(
                    displayName = comment.authorName,
                    avatarKey = comment.authorAvatarKey,
                    size = 34.dp,
                  )
                  Spacer(Modifier.width(10.dp))
                  Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    modifier = Modifier.weight(1f),
                  ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                      Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                      ) {
                        Text(comment.authorName, style = MaterialTheme.typography.labelLarge)
                        Text(
                          formatRelativeTime(comment.createdAt),
                          style = MaterialTheme.typography.labelSmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                      }
                      Spacer(Modifier.height(2.dp))
                      Text(comment.text, style = MaterialTheme.typography.bodyMedium)
                    }
                  }
                }
              }
            }
          }
        }
      }

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        OutlinedTextField(
          value = commentText,
          onValueChange = { commentText = it },
          placeholder = { Text("Write a thoughtful comment...") },
          singleLine = true,
          modifier = Modifier.weight(1f).testTag("comment_input_field"),
        )
        Button(
          onClick = {
            if (commentText.isNotBlank() && !isSending) {
              isSending = true
              onSubmitComment(commentText) { res ->
                isSending = false
                if (res.isSuccess) commentText = ""
              }
            }
          },
          enabled = commentText.isNotBlank() && !isSending,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.height(52.dp).testTag("send_comment_button"),
        ) {
          Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send comment")
        }
      }
    }
  }
}
