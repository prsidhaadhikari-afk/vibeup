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
import androidx.compose.material.icons.automirrored.rounded.Comment
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.HowToVote
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.ChallengeResponse
import com.example.data.DailyChallenge
import com.example.data.ReportTargetType
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.VibePoll
import com.example.ui.components.PollCard
import com.example.ui.components.ReportDialog
import com.example.ui.components.VibeAvatar
import com.example.ui.components.VibeGradientButton
import com.example.ui.components.drawableForMediaKey
import com.example.ui.components.formatRelativeTime
import com.example.ui.theme.LocalVibeUpColors
import com.example.ui.theme.VibePink
import com.example.viewmodel.VibeUpViewModel

@Composable
fun VibeHubScreen(
  viewModel: VibeUpViewModel,
  currentUser: UserProfile,
  pollsState: UiState<List<VibePoll>>,
  challengesState: UiState<List<DailyChallenge>>,
  initialTab: Int = 0,
) {
  var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) }

  Column(modifier = Modifier.fillMaxSize()) {
    TabRow(selectedTabIndex = selectedTab) {
      Tab(
        selected = selectedTab == 0,
        onClick = { selectedTab = 0 },
        text = { Text("Vibe Polls") },
        icon = { Icon(Icons.Rounded.HowToVote, contentDescription = null) },
        modifier = Modifier.testTag("tab_vibe_polls"),
      )
      Tab(
        selected = selectedTab == 1,
        onClick = { selectedTab = 1 },
        text = { Text("Daily Challenges") },
        icon = { Icon(Icons.Rounded.Bolt, contentDescription = null) },
        modifier = Modifier.testTag("tab_daily_challenges"),
      )
    }

    if (selectedTab == 0) {
      PollsTabContent(viewModel, currentUser, pollsState)
    } else {
      ChallengesTabContent(viewModel, currentUser, challengesState)
    }
  }
}

@Composable
private fun PollsTabContent(
  viewModel: VibeUpViewModel,
  currentUser: UserProfile,
  pollsState: UiState<List<VibePoll>>,
) {
  var showTrendingOnly by remember { mutableStateOf(false) }
  var showCreatePoll by remember { mutableStateOf(false) }
  var reportPoll by remember { mutableStateOf<VibePoll?>(null) }
  val blockedIds = currentUser.blockedIds.toSet()

  Box(modifier = Modifier.fillMaxSize()) {
    when (pollsState) {
      UiState.Loading -> {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          CircularProgressIndicator()
        }
      }
      is UiState.Error -> {
        Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
          Text(pollsState.message, color = MaterialTheme.colorScheme.error)
        }
      }
      is UiState.Success -> {
        val visiblePolls =
          pollsState.data
            .filterNot { blockedIds.contains(it.authorId) }
            .let { list ->
              if (showTrendingOnly) list.sortedByDescending { it.totalVotes + it.trendingScore }
              else list
            }

        LazyColumn(
          contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
          modifier = Modifier.fillMaxSize(),
        ) {
          item {
            Row(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              FilterChip(
                selected = !showTrendingOnly,
                onClick = { showTrendingOnly = false },
                label = { Text("Latest Polls") },
              )
              FilterChip(
                selected = showTrendingOnly,
                onClick = { showTrendingOnly = true },
                leadingIcon = {
                  Icon(
                    Icons.Rounded.LocalFireDepartment,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                  )
                },
                label = { Text("Trending Polls") },
              )
            }
          }

          if (visiblePolls.isEmpty()) {
            item {
              Text(
                "No polls yet. Launch the first Vibe Poll!",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          } else {
            items(visiblePolls, key = { it.id }) { poll ->
              PollCard(
                poll = poll,
                currentUserId = currentUser.userId,
                onVote = { optionIdx -> viewModel.votePoll(poll.id, optionIdx) },
                onDelete = { viewModel.deletePoll(poll.id) },
                onReport = { reportPoll = poll },
              )
            }
          }
        }
      }
    }

    FloatingActionButton(
      onClick = { showCreatePoll = true },
      containerColor = MaterialTheme.colorScheme.secondary,
      contentColor = Color.White,
      modifier =
        Modifier.align(Alignment.BottomEnd)
          .padding(16.dp)
          .testTag("create_poll_fab"),
    ) {
      Icon(Icons.Rounded.Add, contentDescription = "Create Vibe Poll")
    }
  }

  if (showCreatePoll) {
    CreatePollDialog(
      onDismiss = { showCreatePoll = false },
      onSubmit = { question, category, options, onDone ->
        viewModel.createPoll(question, category, options, onDone)
      },
    )
  }

  reportPoll?.let { poll ->
    ReportDialog(
      title = "Report Poll",
      onDismiss = { reportPoll = null },
      onSubmit = { reason ->
        viewModel.submitReport(poll.id, ReportTargetType.POLL, reason) { res ->
          if (res.isSuccess) reportPoll = null
        }
      },
    )
  }
}

@Composable
private fun CreatePollDialog(
  onDismiss: () -> Unit,
  onSubmit: (question: String, category: String, options: List<String>, onDone: (Result<Unit>) -> Unit) -> Unit,
) {
  var question by remember { mutableStateOf("") }
  var category by remember { mutableStateOf("Lifestyle") }
  val options = remember { mutableStateListOf("", "") }
  var errorMsg by remember { mutableStateOf<String?>(null) }
  var isSubmitting by remember { mutableStateOf(false) }
  val categories = listOf("Lifestyle", "Music", "Design", "Tech", "Food")

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Create a Vibe Poll", style = MaterialTheme.typography.titleLarge) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = question,
          onValueChange = { question = it },
          label = { Text("Ask the community...") },
          maxLines = 2,
          modifier = Modifier.fillMaxWidth().testTag("poll_question_input"),
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(categories) { cat ->
            FilterChip(
              selected = category == cat,
              onClick = { category = cat },
              label = { Text(cat) },
            )
          }
        }
        options.forEachIndexed { idx, value ->
          OutlinedTextField(
            value = value,
            onValueChange = { options[idx] = it },
            label = { Text("Option ${idx + 1}") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("poll_option_input_$idx"),
          )
        }
        if (options.size < 5) {
          TextButton(onClick = { options.add("") }) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Add Option")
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
          text = "Launch Poll",
          onClick = {
            isSubmitting = true
            errorMsg = null
            onSubmit(question, category, options.toList()) { res ->
              isSubmitting = false
              res.onSuccess { onDismiss() }.onFailure { errorMsg = it.message ?: "Failed to create poll" }
            }
          },
          testTag = "launch_poll_button",
        )
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
  )
}

@Composable
private fun ChallengesTabContent(
  viewModel: VibeUpViewModel,
  currentUser: UserProfile,
  challengesState: UiState<List<DailyChallenge>>,
) {
  val extra = LocalVibeUpColors.current
  var selectedChallengeId by remember { mutableStateOf<String?>(null) }
  var showParticipateDialog by remember { mutableStateOf<DailyChallenge?>(null) }
  var commentTarget by remember { mutableStateOf<ChallengeResponse?>(null) }
  var reportTarget by remember { mutableStateOf<ChallengeResponse?>(null) }
  val blockedIds = currentUser.blockedIds.toSet()

  when (challengesState) {
    UiState.Loading -> {
      Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
      }
    }
    is UiState.Error -> {
      Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Text(challengesState.message, color = MaterialTheme.colorScheme.error)
      }
    }
    is UiState.Success -> {
      val list = challengesState.data
      val activeChallenge =
        list.firstOrNull { it.id == selectedChallengeId } ?: list.firstOrNull()

      LaunchedEffect(list) {
        if (selectedChallengeId == null && list.isNotEmpty()) {
          selectedChallengeId = list.first().id
        }
      }

      if (activeChallenge == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          Text("New Daily Challenges dropping soon!")
        }
        return
      }

      val responsesFlow =
        remember(activeChallenge.id) { viewModel.observeChallengeResponses(activeChallenge.id) }
      val responsesState by
        responsesFlow.collectAsStateWithLifecycle(initialValue = UiState.Loading)

      LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize(),
      ) {
        // Featured Today's Challenge Banner
        item {
          val bannerRes = drawableForMediaKey(activeChallenge.bannerKey)
          Surface(
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, extra.cardBorder),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Box(modifier = Modifier.fillMaxWidth().height(230.dp)) {
              if (bannerRes != null) {
                Image(
                  painter = painterResource(bannerRes),
                  contentDescription = activeChallenge.title,
                  contentScale = ContentScale.Crop,
                  modifier = Modifier.fillMaxSize(),
                )
              }
              Box(
                modifier =
                  Modifier.fillMaxSize()
                    .background(
                      Brush.verticalGradient(listOf(Color(0x3318122B), Color(0xE618122B)))
                    )
              )
              Column(
                verticalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxSize().padding(18.dp),
              ) {
                Surface(
                  shape = RoundedCornerShape(999.dp),
                  color = MaterialTheme.colorScheme.secondary,
                ) {
                  Text(
                    text =
                      if (activeChallenge.featuredDay) "TODAY'S CHALLENGE"
                      else "POPULAR CHALLENGE",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                  )
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                  Text(
                    text = activeChallenge.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                  )
                  Text(
                    text = activeChallenge.prompt,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.9f),
                  )
                  Spacer(Modifier.height(4.dp))
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                  ) {
                    Text(
                      text = "${activeChallenge.hashtag} • ${activeChallenge.participantsCount} entries",
                      style = MaterialTheme.typography.labelMedium,
                      color = Color.White.copy(alpha = 0.85f),
                    )
                    VibeGradientButton(
                      text = "Participate",
                      onClick = { showParticipateDialog = activeChallenge },
                      testTag = "participate_challenge_button",
                    )
                  }
                }
              }
            }
          }
        }

        // Popular Challenges Selector
        if (list.size > 1) {
          item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Text("Popular Challenges", style = MaterialTheme.typography.titleMedium)
              LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(list, key = { it.id }) { challenge ->
                  val isSelected = challenge.id == activeChallenge.id
                  Surface(
                    shape = RoundedCornerShape(16.dp),
                    color =
                      if (isSelected) MaterialTheme.colorScheme.primaryContainer
                      else MaterialTheme.colorScheme.surface,
                    border =
                      BorderStroke(
                        1.dp,
                        if (isSelected) MaterialTheme.colorScheme.primary else extra.cardBorder,
                      ),
                    modifier = Modifier.clickable { selectedChallengeId = challenge.id },
                  ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                      Text(challenge.title, style = MaterialTheme.typography.titleSmall)
                      Text(
                        "${challenge.participantsCount} responses",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                  }
                }
              }
            }
          }
        }

        item {
          Text("Community Responses", style = MaterialTheme.typography.titleMedium)
        }

        when (val respState = responsesState) {
          UiState.Loading -> {
            item {
              Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
              }
            }
          }
          is UiState.Error -> {
            item { Text(respState.message, color = MaterialTheme.colorScheme.error) }
          }
          is UiState.Success -> {
            val filtered = respState.data.filterNot { blockedIds.contains(it.authorId) }
            if (filtered.isEmpty()) {
              item {
                Text(
                  "No responses yet—tap Participate to set the vibe!",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            } else {
              items(filtered, key = { it.id }) { response ->
                val isLiked = response.likedBy.contains(currentUser.userId)
                Surface(
                  shape = RoundedCornerShape(20.dp),
                  color = MaterialTheme.colorScheme.surface,
                  border = BorderStroke(1.dp, extra.cardBorder),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                      VibeAvatar(
                        displayName = response.authorName,
                        avatarKey = response.authorAvatarKey,
                        size = 36.dp,
                      )
                      Spacer(Modifier.width(10.dp))
                      Column(modifier = Modifier.weight(1f)) {
                        Text(response.authorName, style = MaterialTheme.typography.titleSmall)
                        Text(
                          "@${response.authorUsername} • ${formatRelativeTime(response.createdAt)}",
                          style = MaterialTheme.typography.labelSmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                      }
                      if (response.authorId != currentUser.userId) {
                        TextButton(onClick = { reportTarget = response }) {
                          Text("Report", style = MaterialTheme.typography.labelSmall)
                        }
                      }
                    }

                    Text(response.content, style = MaterialTheme.typography.bodyMedium)

                    if (!response.mediaUri.isNullOrBlank()) {
                      AsyncImage(
                        model = response.mediaUri,
                        contentDescription = "Challenge photo",
                        contentScale = ContentScale.Crop,
                        modifier =
                          Modifier.fillMaxWidth()
                            .height(170.dp)
                            .clip(RoundedCornerShape(14.dp)),
                      )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                      IconButton(onClick = { viewModel.toggleLikeResponse(response) }) {
                        Icon(
                          imageVector =
                            if (isLiked) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                          contentDescription = "Like response",
                          tint =
                            if (isLiked) VibePink else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                      }
                      Text(
                        text = response.likedBy.size.toString(),
                        style = MaterialTheme.typography.labelMedium,
                      )
                      Spacer(Modifier.width(12.dp))
                      IconButton(onClick = { commentTarget = response }) {
                        Icon(
                          imageVector = Icons.AutoMirrored.Rounded.Comment,
                          contentDescription = "Comment on response",
                          tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                      }
                      Text(
                        text = response.commentsCount.toString(),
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
    }
  }

  showParticipateDialog?.let { challenge ->
    ParticipateChallengeDialog(
      challenge = challenge,
      onDismiss = { showParticipateDialog = null },
      onSubmit = { content, mediaUri, onDone ->
        viewModel.submitChallengeResponse(challenge.id, content, mediaUri, onDone)
      },
    )
  }

  commentTarget?.let { response ->
    CommentsBottomSheet(
      title = "Replies to @${response.authorUsername}",
      commentsFlow = viewModel.observeResponseComments(response.challengeId, response.id),
      onDismiss = { commentTarget = null },
      onSubmitComment = { text, onDone ->
        viewModel.addResponseComment(response.challengeId, response.id, text, onDone)
      },
    )
  }

  reportTarget?.let { response ->
    ReportDialog(
      title = "Report Challenge Entry",
      onDismiss = { reportTarget = null },
      onSubmit = { reason ->
        viewModel.submitReport(response.id, ReportTargetType.CHALLENGE_RESPONSE, reason) { res ->
          if (res.isSuccess) reportTarget = null
        }
      },
    )
  }
}

@Composable
private fun ParticipateChallengeDialog(
  challenge: DailyChallenge,
  onDismiss: () -> Unit,
  onSubmit: (content: String, mediaUri: String?, onDone: (Result<Unit>) -> Unit) -> Unit,
) {
  var content by remember { mutableStateOf("") }
  var mediaUri by remember { mutableStateOf<String?>(null) }
  var errorMsg by remember { mutableStateOf<String?>(null) }
  var isSubmitting by remember { mutableStateOf(false) }

  val picker =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      uri?.let { mediaUri = it.toString() }
    }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Join ${challenge.title}", style = MaterialTheme.typography.titleLarge) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          challenge.prompt,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
          value = content,
          onValueChange = { content = it },
          label = { Text("Share your response...") },
          minLines = 3,
          maxLines = 5,
          modifier = Modifier.fillMaxWidth().testTag("challenge_response_input"),
        )
        OutlinedButton(
          onClick = {
            picker.launch(
              PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
          },
          shape = RoundedCornerShape(12.dp),
        ) {
          Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text(if (mediaUri == null) "Attach Photo (Optional)" else "Change Photo")
        }
        if (!mediaUri.isNullOrBlank()) {
          AsyncImage(
            model = mediaUri,
            contentDescription = "Selected challenge photo",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxWidth().height(100.dp).clip(RoundedCornerShape(12.dp)),
          )
        }
        if (errorMsg != null) {
          Text(errorMsg!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }
      }
    },
    confirmButton = {
      if (isSubmitting) {
        CircularProgressIndicator(modifier = Modifier.size(24.dp))
      } else {
        VibeGradientButton(
          text = "Share Entry",
          onClick = {
            isSubmitting = true
            errorMsg = null
            onSubmit(content, mediaUri) { res ->
              isSubmitting = false
              res.onSuccess { onDismiss() }.onFailure { errorMsg = it.message ?: "Failed to submit" }
            }
          },
          testTag = "submit_challenge_entry_button",
        )
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
  )
}
