package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.Chat
import com.example.data.ReportTargetType
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.ReportDialog
import com.example.ui.components.VibeAvatar
import com.example.ui.components.formatRelativeTime
import com.example.ui.theme.LocalVibeUpColors
import com.example.viewmodel.VibeUpViewModel

@Composable
fun MessagesScreen(
  viewModel: VibeUpViewModel,
  currentUser: UserProfile,
  chatsState: UiState<List<Chat>>,
  usersState: UiState<List<UserProfile>>,
  initialRecipientUser: UserProfile? = null,
  onClearInitialRecipient: () -> Unit = {},
) {
  var activeRecipient by remember(initialRecipientUser) { mutableStateOf(initialRecipientUser) }
  var showNewChatDialog by remember { mutableStateOf(false) }

  val allUsers = (usersState as? UiState.Success)?.data ?: emptyList()
  val blockedIds = currentUser.blockedIds.toSet()

  if (activeRecipient != null) {
    val recipient = activeRecipient!!
    BackHandler {
      activeRecipient = null
      onClearInitialRecipient()
    }
    ChatDetailView(
      viewModel = viewModel,
      currentUser = currentUser,
      recipient = recipient,
      chats = (chatsState as? UiState.Success)?.data ?: emptyList(),
      onBack = {
        activeRecipient = null
        onClearInitialRecipient()
      },
    )
    return
  }

  Box(modifier = Modifier.fillMaxSize()) {
    when (chatsState) {
      UiState.Loading -> {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          CircularProgressIndicator()
        }
      }
      is UiState.Error -> {
        Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
          Text(chatsState.message, color = MaterialTheme.colorScheme.error)
        }
      }
      is UiState.Success -> {
        val visibleChats =
          chatsState.data.filter { chat ->
            val otherId = chat.participantIds.firstOrNull { it != currentUser.userId }
            otherId != null && !blockedIds.contains(otherId)
          }

        if (visibleChats.isEmpty()) {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxSize().padding(24.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.AddComment,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(44.dp),
            )
            Spacer(Modifier.height(10.dp))
            Text("No conversations yet", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(
              "Start a private chat with any creator on VibeUp.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        } else {
          LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize(),
          ) {
            items(visibleChats, key = { it.id }) { chat ->
              val otherId = chat.participantIds.firstOrNull { it != currentUser.userId } ?: ""
              val otherProfile =
                allUsers.firstOrNull { it.userId == otherId }
                  ?: UserProfile(
                    userId = otherId,
                    username = otherId.take(12),
                    displayName = chat.participantNames[otherId] ?: "Creator",
                    avatarKey = chat.participantAvatars[otherId] ?: "purple_spark",
                  )
              val isUnread = chat.unreadBy.contains(currentUser.userId)

              Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, LocalVibeUpColors.current.cardBorder),
                modifier =
                  Modifier.fillMaxWidth().clickable {
                    viewModel.markChatRead(chat)
                    activeRecipient = otherProfile
                  },
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier.padding(14.dp),
                ) {
                  VibeAvatar(
                    displayName = otherProfile.displayName,
                    avatarKey = otherProfile.avatarKey,
                    avatarUri = otherProfile.avatarUri,
                    size = 46.dp,
                  )
                  Spacer(Modifier.width(12.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    Row(
                      horizontalArrangement = Arrangement.SpaceBetween,
                      modifier = Modifier.fillMaxWidth(),
                    ) {
                      Text(
                        text = otherProfile.displayName,
                        style =
                          MaterialTheme.typography.titleSmall.copy(
                            fontWeight = if (isUnread) FontWeight.Bold else FontWeight.SemiBold
                          ),
                      )
                      Text(
                        text = formatRelativeTime(chat.updatedAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                      text = chat.lastMessage,
                      style = MaterialTheme.typography.bodySmall,
                      color =
                        if (isUnread) MaterialTheme.colorScheme.onSurface
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                  if (isUnread) {
                    Spacer(Modifier.width(8.dp))
                    Box(
                      modifier =
                        Modifier.size(10.dp)
                          .clip(CircleShape)
                          .background(MaterialTheme.colorScheme.secondary)
                    )
                  }
                }
              }
            }
          }
        }
      }
    }

    FloatingActionButton(
      onClick = { showNewChatDialog = true },
      containerColor = MaterialTheme.colorScheme.primary,
      contentColor = MaterialTheme.colorScheme.onPrimary,
      modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp).testTag("new_chat_fab"),
    ) {
      Icon(Icons.Rounded.AddComment, contentDescription = "Start new message")
    }
  }

  if (showNewChatDialog) {
    val candidates =
      allUsers.filter {
        it.userId != currentUser.userId && !blockedIds.contains(it.userId) && it.allowMessages
      }
    AlertDialog(
      onDismissRequest = { showNewChatDialog = false },
      title = { Text("New Message") },
      text = {
        if (candidates.isEmpty()) {
          Text("No available creators to message right now.")
        } else {
          LazyColumn(
            modifier = Modifier.height(260.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            items(candidates, key = { it.userId }) { user ->
              Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                modifier =
                  Modifier.fillMaxWidth().clickable {
                    showNewChatDialog = false
                    activeRecipient = user
                  },
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier.padding(10.dp),
                ) {
                  VibeAvatar(
                    displayName = user.displayName,
                    avatarKey = user.avatarKey,
                    size = 38.dp,
                  )
                  Spacer(Modifier.width(10.dp))
                  Column {
                    Text(user.displayName, style = MaterialTheme.typography.titleSmall)
                    Text(
                      "@${user.username}",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { showNewChatDialog = false }) { Text("Close") }
      },
    )
  }
}

@Composable
private fun ChatDetailView(
  viewModel: VibeUpViewModel,
  currentUser: UserProfile,
  recipient: UserProfile,
  chats: List<Chat>,
  onBack: () -> Unit,
) {
  val chatId = remember(recipient.userId) { viewModel.deterministicChatId(recipient.userId) }
  val messagesFlow = remember(chatId) { viewModel.observeChatMessages(chatId) }
  val messagesState by messagesFlow.collectAsStateWithLifecycle(initialValue = UiState.Loading)
  var messageText by remember { mutableStateOf("") }
  var isSending by remember { mutableStateOf(false) }
  var menuOpen by remember { mutableStateOf(false) }
  var showReport by remember { mutableStateOf(false) }
  val extra = LocalVibeUpColors.current
  val listState = rememberLazyListState()

  LaunchedEffect(chats) {
    chats.firstOrNull { it.id == chatId }?.let { chat ->
      if (chat.unreadBy.contains(currentUser.userId)) {
        viewModel.markChatRead(chat)
      }
    }
  }

  Column(modifier = Modifier.fillMaxSize()) {
    Surface(
      color = MaterialTheme.colorScheme.surface,
      tonalElevation = 1.dp,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
      ) {
        IconButton(onClick = onBack) {
          Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to chats")
        }
        VibeAvatar(
          displayName = recipient.displayName,
          avatarKey = recipient.avatarKey,
          avatarUri = recipient.avatarUri,
          size = 38.dp,
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(recipient.displayName, style = MaterialTheme.typography.titleSmall)
          Text(
            "@${recipient.username}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Box {
          IconButton(onClick = { menuOpen = true }) {
            Icon(Icons.Rounded.MoreVert, contentDescription = "Chat options")
          }
          DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            DropdownMenuItem(
              text = { Text("Block User", color = MaterialTheme.colorScheme.error) },
              leadingIcon = {
                Icon(Icons.Rounded.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.error)
              },
              onClick = {
                menuOpen = false
                viewModel.toggleBlockUser(recipient.userId, recipient.displayName)
                onBack()
              },
            )
            DropdownMenuItem(
              text = { Text("Report Account") },
              onClick = {
                menuOpen = false
                showReport = true
              },
            )
          }
        }
      }
    }
    HorizontalDivider()

    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
      when (val state = messagesState) {
        UiState.Loading -> {
          Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
          }
        }
        is UiState.Error -> {
          Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
            Text(state.message, color = MaterialTheme.colorScheme.error)
          }
        }
        is UiState.Success -> {
          LaunchedEffect(state.data.size) {
            if (state.data.isNotEmpty()) {
              listState.animateScrollToItem(state.data.lastIndex)
            }
          }
          if (state.data.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
              Text(
                "Say hi to ${recipient.displayName}!",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          } else {
            LazyColumn(
              state = listState,
              contentPadding = PaddingValues(16.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier.fillMaxSize(),
            ) {
              items(state.data, key = { it.id }) { msg ->
                val isMine = msg.senderId == currentUser.userId
                Row(
                  horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start,
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Box(
                    modifier =
                      Modifier.widthIn(max = 280.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .then(
                          if (isMine) Modifier.background(extra.primaryGradient)
                          else Modifier.background(MaterialTheme.colorScheme.surfaceVariant)
                        )
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                  ) {
                    Text(
                      text = msg.text,
                      style = MaterialTheme.typography.bodyMedium,
                      color = if (isMine) Color.White else MaterialTheme.colorScheme.onSurface,
                    )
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
      modifier = Modifier.fillMaxWidth().padding(12.dp),
    ) {
      OutlinedTextField(
        value = messageText,
        onValueChange = { messageText = it },
        placeholder = { Text("Send a vibe...") },
        singleLine = true,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.weight(1f).testTag("chat_message_input"),
      )
      Button(
        onClick = {
          if (messageText.isNotBlank() && !isSending) {
            isSending = true
            viewModel.sendMessage(recipient, messageText) { res ->
              isSending = false
              if (res.isSuccess) messageText = ""
            }
          }
        },
        enabled = messageText.isNotBlank() && !isSending,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.height(52.dp).testTag("send_message_button"),
      ) {
        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send message")
      }
    }
  }

  if (showReport) {
    ReportDialog(
      title = "Report @${recipient.username}",
      onDismiss = { showReport = false },
      onSubmit = { reason ->
        viewModel.submitReport(recipient.userId, ReportTargetType.USER, reason) { res ->
          if (res.isSuccess) showReport = false
        }
      },
    )
  }
}
