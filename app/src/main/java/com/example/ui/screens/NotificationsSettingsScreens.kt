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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MarkChatUnread
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.AppNotification
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.DarkModeToggleSwitch
import com.example.ui.components.VibeAvatar
import com.example.ui.components.formatRelativeTime
import com.example.ui.theme.LocalVibeUpColors
import com.example.viewmodel.VibeUpViewModel

@Composable
fun NotificationsScreen(
  viewModel: VibeUpViewModel,
  notificationsState: UiState<List<AppNotification>>,
  onBack: (() -> Unit)? = null,
) {
  if (onBack != null) BackHandler(onBack = onBack)

  when (notificationsState) {
    UiState.Loading -> {
      Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
      }
    }
    is UiState.Error -> {
      Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Text(notificationsState.message, color = MaterialTheme.colorScheme.error)
      }
    }
    is UiState.Success -> {
      val list = notificationsState.data
      LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize(),
      ) {
        item {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text("Notifications", style = MaterialTheme.typography.headlineSmall)
            if (list.any { !it.readFlag }) {
              TextButton(onClick = { viewModel.markAllNotificationsRead(list) }) {
                Icon(Icons.Rounded.DoneAll, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Mark all read")
              }
            }
          }
        }

        if (list.isEmpty()) {
          item {
            Surface(
              shape = RoundedCornerShape(20.dp),
              color = MaterialTheme.colorScheme.surface,
              border = BorderStroke(1.dp, LocalVibeUpColors.current.cardBorder),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(28.dp),
              ) {
                Icon(
                  Icons.Rounded.Notifications,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(34.dp),
                )
                Text("All caught up!", style = MaterialTheme.typography.titleMedium)
                Text(
                  "Likes, comments, new followers, and messages will show up here.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        } else {
          items(list, key = { it.id }) { notif ->
            Surface(
              shape = RoundedCornerShape(18.dp),
              color =
                if (notif.readFlag) MaterialTheme.colorScheme.surface
                else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
              border = BorderStroke(1.dp, LocalVibeUpColors.current.cardBorder),
              modifier =
                Modifier.fillMaxWidth().clickable {
                  if (!notif.readFlag) viewModel.markNotificationRead(notif.id)
                },
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(14.dp),
              ) {
                VibeAvatar(
                  displayName = notif.actorName,
                  avatarKey = notif.actorAvatarKey,
                  size = 40.dp,
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(notif.message, style = MaterialTheme.typography.bodyMedium)
                  Text(
                    formatRelativeTime(notif.createdAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                if (!notif.readFlag) {
                  Box(
                    modifier =
                      Modifier.size(9.dp)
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
}

@Composable
fun SettingsScreen(
  viewModel: VibeUpViewModel,
  currentUser: UserProfile,
  allUsers: List<UserProfile>,
  isDarkMode: Boolean,
  onToggleDarkMode: (Boolean) -> Unit,
  onSignOut: () -> Unit,
  onBack: (() -> Unit)? = null,
) {
  if (onBack != null) BackHandler(onBack = onBack)

  var showGuidelines by remember { mutableStateOf(false) }
  val isPrivate = currentUser.visibility == "private"
  val blockedProfiles = allUsers.filter { currentUser.blockedIds.contains(it.userId) }
  val extra = LocalVibeUpColors.current

  Column(
    verticalArrangement = Arrangement.spacedBy(16.dp),
    modifier =
      Modifier.fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(16.dp),
  ) {
    Text("Settings & Privacy", style = MaterialTheme.typography.headlineSmall)

    // Appearance Card (Persistent Dark Mode Switch)
    Surface(
      shape = RoundedCornerShape(22.dp),
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.dp, extra.cardBorder),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Appearance", style = MaterialTheme.typography.titleMedium)
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(
              imageVector = if (isDarkMode) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.width(12.dp))
            Column {
              Text("Dark Mode", style = MaterialTheme.typography.titleSmall)
              Text(
                if (isDarkMode) "Obsidian dark theme saved to device"
                else "Airy lavender light theme saved to device",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          DarkModeToggleSwitch(
            isDarkMode = isDarkMode,
            onToggle = onToggleDarkMode,
            compact = false,
            testTag = "settings_dark_mode_switch",
          )
        }
      }
    }

    // Privacy & Safety Controls
    Surface(
      shape = RoundedCornerShape(22.dp),
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.dp, extra.cardBorder),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Privacy & Safety", style = MaterialTheme.typography.titleMedium)

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(12.dp))
            Column {
              Text("Private Account", style = MaterialTheme.typography.titleSmall)
              Text(
                "Hide your profile from public discovery",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          Switch(
            checked = isPrivate,
            onCheckedChange = { checked ->
              viewModel.updatePrivacySettings(checked, currentUser.allowMessages)
            },
            modifier = Modifier.testTag("private_account_switch"),
          )
        }

        HorizontalDivider()

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(Icons.Rounded.MarkChatUnread, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(12.dp))
            Column {
              Text("Allow Direct Messages", style = MaterialTheme.typography.titleSmall)
              Text(
                "Let other VibeUp members message you",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          Switch(
            checked = currentUser.allowMessages,
            onCheckedChange = { checked ->
              viewModel.updatePrivacySettings(isPrivate, checked)
            },
            modifier = Modifier.testTag("allow_messages_switch"),
          )
        }

        HorizontalDivider()

        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.fillMaxWidth().clickable { showGuidelines = true }.padding(vertical = 4.dp),
        ) {
          Icon(Icons.Rounded.Gavel, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
          Spacer(Modifier.width(12.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text("Community Guidelines", style = MaterialTheme.typography.titleSmall)
            Text(
              "Kindness, age-appropriate sharing & moderation standards",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }

    // Blocked Users
    Surface(
      shape = RoundedCornerShape(22.dp),
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.dp, extra.cardBorder),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Rounded.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
          Spacer(Modifier.width(8.dp))
          Text("Blocked Accounts (${currentUser.blockedIds.size})", style = MaterialTheme.typography.titleMedium)
        }
        if (currentUser.blockedIds.isEmpty()) {
          Text(
            "You haven't blocked anyone.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        } else {
          currentUser.blockedIds.forEach { blockedId ->
            val user = blockedProfiles.firstOrNull { it.userId == blockedId }
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = user?.let { "${it.displayName} (@${it.username})" } ?: blockedId,
                style = MaterialTheme.typography.bodyMedium,
              )
              TextButton(
                onClick = { viewModel.toggleBlockUser(blockedId, user?.displayName ?: "User") }
              ) {
                Text("Unblock")
              }
            }
          }
        }
      }
    }

    // Sign Out
    OutlinedButton(
      onClick = onSignOut,
      colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
      shape = RoundedCornerShape(16.dp),
      modifier = Modifier.fillMaxWidth().height(50.dp).testTag("sign_out_button"),
    ) {
      Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
      Spacer(Modifier.width(8.dp))
      Text("Log Out Securely")
    }
    Spacer(Modifier.height(16.dp))
  }

  if (showGuidelines) {
    AlertDialog(
      onDismissRequest = { showGuidelines = false },
      title = { Text("VibeUp Community Guidelines") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("1. Be Kind & Welcoming: Respect creators across all feeds, polls, and challenges.")
          Text("2. Keep It Age-Appropriate: No harassment, hate speech, violence, or spam.")
          Text("3. Protect Your Privacy: Use Private Account, DM toggles, Block, and Report tools anytime.")
        }
      },
      confirmButton = {
        TextButton(onClick = { showGuidelines = false }) { Text("Got It") }
      },
    )
  }
}
