package com.example.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.HowToVote
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.HowToVote
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.data.MessagingSafetyRepository
import com.example.data.SocialRepository
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.VibeHubRepository
import com.example.data.attemptAutoSignIn
import com.example.data.authStateFlow
import com.example.data.signOut
import com.example.theme.ThemePreferencesRepository
import com.example.ui.components.DarkModeToggleSwitch
import com.example.ui.components.VibeUpLogo
import com.example.ui.screens.AuthWelcomeScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MessagesScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ProfileSetupScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.VibeHubScreen
import com.example.ui.theme.VibeUpTheme
import com.example.viewmodel.ThemeViewModel
import com.example.viewmodel.VibeUpViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private object Routes {
  const val HOME = "home"
  const val EXPLORE = "explore"
  const val VIBE_HUB = "vibehub"
  const val POLLS = "polls"
  const val CHALLENGES = "challenges"
  const val MESSAGES = "messages"
  const val NOTIFICATIONS = "notifications"
  const val PROFILE = "profile"
  const val SETTINGS = "settings"
}

private data class NavItemSpec(
  val route: String,
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
)

@Composable
fun VibeUpRoot() {
  val themeViewModel: ThemeViewModel =
    viewModel(
      factory =
        viewModelFactory {
          initializer {
            val app = checkNotNull(this[APPLICATION_KEY])
            ThemeViewModel(ThemePreferencesRepository(app.applicationContext))
          }
        }
    )
  val isDarkMode by themeViewModel.isDarkMode.collectAsStateWithLifecycle()

  VibeUpTheme(darkTheme = isDarkMode) {
    val auth = Firebase.auth
    val currentUser by
      auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    LaunchedEffect(Unit) {
      if (auth.currentUser == null) {
        attemptAutoSignIn(
          context = context,
          credentialManager = credentialManager,
          onAuthSuccess = {},
          onUnauthenticated = {},
          scope = scope,
        )
      }
    }

    val user = currentUser
    if (user == null) {
      AuthWelcomeScreen(
        isDarkMode = isDarkMode,
        onToggleDarkMode = { themeViewModel.setDarkMode(it) },
        onAuthSuccess = {},
      )
    } else {
      key(user.uid) {
        val vibeUpViewModel: VibeUpViewModel =
          viewModel(
            key = user.uid,
            factory =
              viewModelFactory {
                initializer {
                  val app = checkNotNull(this[APPLICATION_KEY])
                  val dbId = app.getString(R.string.firestore_database_id)
                  val db = FirebaseFirestore.getInstance(dbId)
                  val socialRepo = SocialRepository(db)
                  val hubRepo = VibeHubRepository(db)
                  val msgRepo = MessagingSafetyRepository(db, socialRepository = socialRepo)
                  VibeUpViewModel(socialRepo, hubRepo, msgRepo, user.uid)
                }
              },
          )
        AuthenticatedApp(
          viewModel = vibeUpViewModel,
          isDarkMode = isDarkMode,
          onToggleDarkMode = { themeViewModel.setDarkMode(it) },
          onSignOut = {
            signOut(credentialManager = credentialManager, scope = scope)
          },
        )
      }
    }
  }
}

@Composable
private fun AuthenticatedApp(
  viewModel: VibeUpViewModel,
  isDarkMode: Boolean,
  onToggleDarkMode: (Boolean) -> Unit,
  onSignOut: () -> Unit,
) {
  val profileState by viewModel.currentUserProfile.collectAsStateWithLifecycle()

  when (val state = profileState) {
    UiState.Loading -> {
      Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
      }
    }
    is UiState.Error -> {
      Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Text(state.message, color = MaterialTheme.colorScheme.error)
          OutlinedButton(onClick = onSignOut) { Text("Sign Out") }
        }
      }
    }
    is UiState.Success -> {
      val profile = state.data
      if (profile == null) {
        ProfileSetupScreen(
          onSaveProfile = { username, displayName, bio, avatarKey, avatarUri, interests, onDone ->
            viewModel.saveProfile(
              username = username,
              displayName = displayName,
              bio = bio,
              avatarKey = avatarKey,
              avatarUri = avatarUri,
              interests = interests,
              onResult = onDone,
            )
          }
        )
      } else {
        VibeUpAppShell(
          viewModel = viewModel,
          currentUser = profile,
          isDarkMode = isDarkMode,
          onToggleDarkMode = onToggleDarkMode,
          onSignOut = onSignOut,
        )
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VibeUpAppShell(
  viewModel: VibeUpViewModel,
  currentUser: UserProfile,
  isDarkMode: Boolean,
  onToggleDarkMode: (Boolean) -> Unit,
  onSignOut: () -> Unit,
) {
  val navController = rememberNavController()
  val backStackEntry by navController.currentBackStackEntryAsState()
  val currentRoute = backStackEntry?.destination?.route ?: Routes.HOME

  val postsState by viewModel.posts.collectAsStateWithLifecycle()
  val usersState by viewModel.publicUsers.collectAsStateWithLifecycle()
  val pollsState by viewModel.polls.collectAsStateWithLifecycle()
  val challengesState by viewModel.challenges.collectAsStateWithLifecycle()
  val communitiesState by viewModel.communities.collectAsStateWithLifecycle()
  val chatsState by viewModel.chats.collectAsStateWithLifecycle()
  val notificationsState by viewModel.notifications.collectAsStateWithLifecycle()

  val unreadNotifCount =
    ((notificationsState as? UiState.Success)?.data ?: emptyList()).count { !it.readFlag }
  val unreadMsgCount =
    ((chatsState as? UiState.Success)?.data ?: emptyList()).count {
      it.unreadBy.contains(currentUser.userId)
    }

  val snackbarHostState = remember { SnackbarHostState() }
  LaunchedEffect(viewModel) {
    viewModel.toastEvents.collect { msg -> snackbarHostState.showSnackbar(msg) }
  }

  var viewedUserId by remember { mutableStateOf<String?>(null) }
  var exploreHashtag by remember { mutableStateOf("") }
  var messageRecipient by remember { mutableStateOf<UserProfile?>(null) }

  fun navigateTab(route: String) {
    viewedUserId = null
    navController.navigate(route) {
      popUpTo(navController.graph.findStartDestination().id) { saveState = true }
      launchSingleTop = true
      restoreState = true
    }
  }

  val mobileTabs =
    listOf(
      NavItemSpec(Routes.HOME, "Home", Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
      NavItemSpec(Routes.EXPLORE, "Explore", Icons.Rounded.Explore, Icons.Outlined.Explore, "nav_explore"),
      NavItemSpec(Routes.VIBE_HUB, "Vibes", Icons.Rounded.HowToVote, Icons.Outlined.HowToVote, "nav_vibehub"),
      NavItemSpec(Routes.MESSAGES, "Chat", Icons.Rounded.Forum, Icons.Outlined.Forum, "nav_messages"),
      NavItemSpec(Routes.PROFILE, "Profile", Icons.Rounded.Person, Icons.Outlined.Person, "nav_profile"),
    )

  val railItems =
    listOf(
      NavItemSpec(Routes.HOME, "Home", Icons.Rounded.Home, Icons.Outlined.Home, "rail_home"),
      NavItemSpec(Routes.EXPLORE, "Explore", Icons.Rounded.Explore, Icons.Outlined.Explore, "rail_explore"),
      NavItemSpec(Routes.POLLS, "Polls", Icons.Rounded.HowToVote, Icons.Outlined.HowToVote, "rail_polls"),
      NavItemSpec(Routes.CHALLENGES, "Challenges", Icons.Rounded.Bolt, Icons.Outlined.Bolt, "rail_challenges"),
      NavItemSpec(Routes.MESSAGES, "Messages", Icons.Rounded.Forum, Icons.Outlined.Forum, "rail_messages"),
      NavItemSpec(Routes.NOTIFICATIONS, "Alerts", Icons.Rounded.Notifications, Icons.Outlined.Notifications, "rail_notifications"),
      NavItemSpec(Routes.PROFILE, "Profile", Icons.Rounded.Person, Icons.Outlined.Person, "rail_profile"),
      NavItemSpec(Routes.SETTINGS, "Settings", Icons.Rounded.Settings, Icons.Outlined.Settings, "rail_settings"),
    )

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val isExpanded = maxWidth >= 600.dp

    Row(modifier = Modifier.fillMaxSize()) {
      if (isExpanded) {
        NavigationRail(
          containerColor = MaterialTheme.colorScheme.surface,
          header = {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              modifier = Modifier.padding(vertical = 8.dp),
            ) {
              VibeUpLogo()
            }
          },
        ) {
          Column(
            modifier = Modifier.fillMaxHeight().verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            railItems.forEach { item ->
              val selected = currentRoute == item.route
              val badgeCount =
                when (item.route) {
                  Routes.NOTIFICATIONS -> unreadNotifCount
                  Routes.MESSAGES -> unreadMsgCount
                  else -> 0
                }
              NavigationRailItem(
                selected = selected,
                onClick = { navigateTab(item.route) },
                icon = {
                  BadgedBox(
                    badge = {
                      if (badgeCount > 0) Badge { Text(badgeCount.toString()) }
                    }
                  ) {
                    Icon(
                      imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                      contentDescription = item.label,
                    )
                  }
                },
                label = { Text(item.label) },
                modifier = Modifier.testTag(item.testTag),
              )
            }
            Spacer(Modifier.weight(1f, fill = false))
            DarkModeToggleSwitch(
              isDarkMode = isDarkMode,
              onToggle = onToggleDarkMode,
              modifier = Modifier.padding(vertical = 12.dp),
              testTag = "rail_dark_mode_switch",
            )
          }
        }
      }

      Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
          TopAppBar(
            colors =
              TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surface,
                titleContentColor = MaterialTheme.colorScheme.onSurface,
              ),
            title = { VibeUpLogo() },
            actions = {
              DarkModeToggleSwitch(
                isDarkMode = isDarkMode,
                onToggle = onToggleDarkMode,
                testTag = "nav_dark_mode_switch",
              )
              Spacer(Modifier.width(4.dp))
              IconButton(
                onClick = { navigateTab(Routes.NOTIFICATIONS) },
                modifier = Modifier.testTag("top_notifications_button"),
              ) {
                BadgedBox(
                  badge = {
                    if (unreadNotifCount > 0) Badge { Text(unreadNotifCount.toString()) }
                  }
                ) {
                  Icon(
                    imageVector =
                      if (currentRoute == Routes.NOTIFICATIONS) Icons.Rounded.Notifications
                      else Icons.Outlined.Notifications,
                    contentDescription = "Notifications",
                  )
                }
              }
              IconButton(
                onClick = { navigateTab(Routes.SETTINGS) },
                modifier = Modifier.testTag("top_settings_button"),
              ) {
                Icon(
                  imageVector =
                    if (currentRoute == Routes.SETTINGS) Icons.Rounded.Settings
                    else Icons.Outlined.Settings,
                  contentDescription = "Settings",
                )
              }
            },
          )
        },
        bottomBar = {
          if (!isExpanded) {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
              mobileTabs.forEach { tab ->
                val selected = currentRoute == tab.route && viewedUserId == null
                NavigationBarItem(
                  selected = selected,
                  onClick = { navigateTab(tab.route) },
                  icon = {
                    BadgedBox(
                      badge = {
                        if (tab.route == Routes.MESSAGES && unreadMsgCount > 0) {
                          Badge { Text(unreadMsgCount.toString()) }
                        }
                      }
                    ) {
                      Icon(
                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                        contentDescription = tab.label,
                      )
                    }
                  },
                  label = { Text(tab.label) },
                  modifier = Modifier.testTag(tab.testTag),
                )
              }
            }
          }
        },
      ) { innerPadding ->
        Box(
          modifier = Modifier.fillMaxSize().padding(innerPadding),
          contentAlignment = Alignment.TopCenter,
        ) {
          Box(modifier = Modifier.widthIn(max = 760.dp).fillMaxSize()) {
            if (viewedUserId != null) {
              ProfileScreen(
                viewModel = viewModel,
                currentUser = currentUser,
                viewedUserId = viewedUserId!!,
                usersState = usersState,
                postsState = postsState,
                onBack = { viewedUserId = null },
                onMessageUser = { recipient ->
                  viewedUserId = null
                  messageRecipient = recipient
                  navigateTab(Routes.MESSAGES)
                },
                onNavigateToHashtag = { tag ->
                  viewedUserId = null
                  exploreHashtag = tag
                  navigateTab(Routes.EXPLORE)
                },
              )
            } else {
              NavHost(navController = navController, startDestination = Routes.HOME) {
                composable(Routes.HOME) {
                  HomeScreen(
                    viewModel = viewModel,
                    currentUser = currentUser,
                    postsState = postsState,
                    usersState = usersState,
                    onOpenUserProfile = { uid -> viewedUserId = uid },
                    onNavigateToHashtag = { tag ->
                      exploreHashtag = tag
                      navigateTab(Routes.EXPLORE)
                    },
                  )
                }
                composable(Routes.EXPLORE) {
                  ExploreScreen(
                    viewModel = viewModel,
                    currentUser = currentUser,
                    postsState = postsState,
                    usersState = usersState,
                    communitiesState = communitiesState,
                    initialHashtag = exploreHashtag,
                    onOpenUserProfile = { uid -> viewedUserId = uid },
                  )
                }
                composable(Routes.VIBE_HUB) {
                  VibeHubScreen(
                    viewModel = viewModel,
                    currentUser = currentUser,
                    pollsState = pollsState,
                    challengesState = challengesState,
                    initialTab = 0,
                  )
                }
                composable(Routes.POLLS) {
                  VibeHubScreen(
                    viewModel = viewModel,
                    currentUser = currentUser,
                    pollsState = pollsState,
                    challengesState = challengesState,
                    initialTab = 0,
                  )
                }
                composable(Routes.CHALLENGES) {
                  VibeHubScreen(
                    viewModel = viewModel,
                    currentUser = currentUser,
                    pollsState = pollsState,
                    challengesState = challengesState,
                    initialTab = 1,
                  )
                }
                composable(Routes.MESSAGES) {
                  MessagesScreen(
                    viewModel = viewModel,
                    currentUser = currentUser,
                    chatsState = chatsState,
                    usersState = usersState,
                    initialRecipientUser = messageRecipient,
                    onClearInitialRecipient = { messageRecipient = null },
                  )
                }
                composable(Routes.NOTIFICATIONS) {
                  NotificationsScreen(
                    viewModel = viewModel,
                    notificationsState = notificationsState,
                    onBack = if (!isExpanded) ({ navigateTab(Routes.HOME) }) else null,
                  )
                }
                composable(Routes.PROFILE) {
                  ProfileScreen(
                    viewModel = viewModel,
                    currentUser = currentUser,
                    viewedUserId = currentUser.userId,
                    usersState = usersState,
                    postsState = postsState,
                    onMessageUser = {},
                    onNavigateToHashtag = { tag ->
                      exploreHashtag = tag
                      navigateTab(Routes.EXPLORE)
                    },
                  )
                }
                composable(Routes.SETTINGS) {
                  SettingsScreen(
                    viewModel = viewModel,
                    currentUser = currentUser,
                    allUsers = (usersState as? UiState.Success)?.data ?: emptyList(),
                    isDarkMode = isDarkMode,
                    onToggleDarkMode = onToggleDarkMode,
                    onSignOut = onSignOut,
                    onBack = if (!isExpanded) ({ navigateTab(Routes.HOME) }) else null,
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
