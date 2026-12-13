package com.example.ui.screens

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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.components.VibeAvatar
import com.example.ui.components.VibeGradientButton
import com.example.ui.theme.LocalVibeUpColors
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileSetupScreen(
  onSaveProfile: (
    username: String,
    displayName: String,
    bio: String,
    avatarKey: String,
    avatarUri: String?,
    interests: List<String>,
    onDone: (Result<Unit>) -> Unit,
  ) -> Unit,
) {
  val firebaseUser = Firebase.auth.currentUser
  val defaultName = firebaseUser?.displayName?.takeIf { it.isNotBlank() } ?: "Vibe Creator"
  val defaultHandle =
    (firebaseUser?.email?.substringBefore("@") ?: defaultName)
      .lowercase()
      .replace(Regex("[^a-z0-9_]"), "")
      .take(20)
      .ifBlank { "vibe_${firebaseUser?.uid?.take(5) ?: "user"}" }

  var displayName by remember { mutableStateOf(defaultName) }
  var username by remember { mutableStateOf(defaultHandle) }
  var bio by remember { mutableStateOf("Here to share good vibes and connect!") }
  var selectedAvatarKey by remember { mutableStateOf("purple_spark") }
  var pickedAvatarUri by remember { mutableStateOf<String?>(null) }
  val selectedInterests = remember { mutableStateListOf("Music", "Design") }
  var isSaving by remember { mutableStateOf(false) }
  var validationError by remember { mutableStateOf<String?>(null) }

  val photoPicker =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      uri?.let { pickedAvatarUri = it.toString() }
    }

  val avatarPresets = listOf("purple_spark", "pink_wave", "blue_nova", "sunset_gold")
  val topicOptions = listOf("Music", "Design", "Photography", "Gaming", "Wellness", "Travel", "Fashion")

  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
        .systemBarsPadding(),
    contentAlignment = Alignment.TopCenter,
  ) {
    Column(
      modifier =
        Modifier.widthIn(max = 560.dp)
          .fillMaxSize()
          .verticalScroll(rememberScrollState())
          .padding(20.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Text("Set up your VibeUp profile", style = MaterialTheme.typography.headlineMedium)
      Text(
        "Choose your handle, vibe avatar, and favorite topics to personalize your feed.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, LocalVibeUpColors.current.cardBorder),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(18.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            VibeAvatar(
              displayName = displayName,
              avatarKey = selectedAvatarKey,
              avatarUri = pickedAvatarUri,
              size = 64.dp,
            )
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                avatarPresets.forEach { preset ->
                  Box(
                    modifier =
                      Modifier.clickable {
                        selectedAvatarKey = preset
                        pickedAvatarUri = null
                      }
                  ) {
                    VibeAvatar(displayName = displayName, avatarKey = preset, size = 34.dp)
                  }
                }
              }
              OutlinedButton(
                onClick = {
                  photoPicker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                  )
                },
                shape = RoundedCornerShape(12.dp),
              ) {
                Text("Pick Photo")
              }
            }
          }

          OutlinedTextField(
            value = displayName,
            onValueChange = { displayName = it },
            label = { Text("Display Name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("setup_display_name_input"),
          )
          OutlinedTextField(
            value = username,
            onValueChange = { username = it },
            label = { Text("Username") },
            prefix = { Text("@") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("setup_username_input"),
          )
          OutlinedTextField(
            value = bio,
            onValueChange = { bio = it },
            label = { Text("Bio") },
            maxLines = 3,
            modifier = Modifier.fillMaxWidth().testTag("setup_bio_input"),
          )

          Text("Pick your vibes", style = MaterialTheme.typography.titleSmall)
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            topicOptions.forEach { topic ->
              val selected = selectedInterests.contains(topic)
              FilterChip(
                selected = selected,
                onClick = {
                  if (selected) selectedInterests.remove(topic)
                  else if (selectedInterests.size < 10) selectedInterests.add(topic)
                },
                label = { Text(topic) },
              )
            }
          }

          if (validationError != null) {
            Text(
              text = validationError!!,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.error,
            )
          }

          if (isSaving) {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
              CircularProgressIndicator(modifier = Modifier.size(32.dp))
            }
          } else {
            VibeGradientButton(
              text = "Start Sharing Vibes",
              onClick = {
                if (username.trim().length < 3 || displayName.isBlank()) {
                  validationError = "Please enter a display name and a 3+ character username."
                } else {
                  isSaving = true
                  validationError = null
                  onSaveProfile(
                    username,
                    displayName,
                    bio,
                    selectedAvatarKey,
                    pickedAvatarUri,
                    selectedInterests.toList(),
                  ) { res ->
                    isSaving = false
                    res.onFailure { validationError = it.message ?: "Failed to save profile" }
                  }
                }
              },
              modifier = Modifier.fillMaxWidth(),
              testTag = "complete_profile_setup_button",
            )
          }
        }
      }
      Spacer(Modifier.height(16.dp))
    }
  }
}
