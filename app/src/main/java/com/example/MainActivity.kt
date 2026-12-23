package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddBox
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.AddBox
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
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
import com.example.data.AppPreferences
import com.example.data.LocalStrings
import com.example.data.MessagingAndAdminRepository
import com.example.data.PreferencesManager
import com.example.data.SocialRepository
import com.example.data.UiState
import com.example.data.authStateFlow
import com.example.data.signOutUser
import com.example.ui.screens.AboutNexoraScreen
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CallsScreen
import com.example.ui.screens.CreateContentScreen
import com.example.ui.screens.CreateMode
import com.example.ui.screens.ExploreAndReelsScreen
import com.example.ui.screens.HomeFeedScreen
import com.example.ui.screens.MessagesScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.WhatsappOtpScreen
import com.example.ui.theme.NexoraTheme
import com.example.viewmodel.NexoraViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private enum class MainTab(
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String,
) {
    HOME(Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    EXPLORE(Icons.Rounded.Explore, Icons.Outlined.Explore, "nav_explore"),
    CREATE(Icons.Rounded.AddBox, Icons.Outlined.AddBox, "nav_create"),
    MESSAGES(Icons.Rounded.ChatBubble, Icons.Outlined.ChatBubbleOutline, "nav_messages"),
    PROFILE(Icons.Rounded.Person, Icons.Outlined.Person, "nav_profile"),
}

private enum class SecondaryRoute {
    SETTINGS, NOTIFICATIONS, CALLS, WHATSAPP_OTP, ABOUT, ADMIN
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val prefsManager = remember { PreferencesManager(applicationContext) }
            val prefs by prefsManager.preferences.collectAsStateWithLifecycle(initialValue = AppPreferences())
            val scope = rememberCoroutineScope()

            NexoraTheme(darkTheme = prefs.darkMode, isArabic = prefs.isArabic) {
                NexoraAppRoot(
                    prefs = prefs,
                    onToggleLanguage = { scope.launch { prefsManager.setArabic(!prefs.isArabic) } },
                    onToggleTheme = { scope.launch { prefsManager.setDarkMode(!prefs.darkMode) } },
                    onCompleteOnboarding = { scope.launch { prefsManager.setOnboardingDone(true) } },
                )
            }
        }
    }
}

@Composable
private fun NexoraAppRoot(
    prefs: AppPreferences,
    onToggleLanguage: () -> Unit,
    onToggleTheme: () -> Unit,
    onCompleteOnboarding: () -> Unit,
) {
    val auth = remember { Firebase.auth }
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    var showSplash by remember { mutableStateOf(true) }

    when {
        showSplash -> SplashScreen(onFinished = { showSplash = false })
        currentUser == null && !prefs.onboardingDone -> OnboardingScreen(
            isArabic = prefs.isArabic,
            darkMode = prefs.darkMode,
            onToggleLanguage = onToggleLanguage,
            onToggleTheme = onToggleTheme,
            onComplete = onCompleteOnboarding,
        )
        currentUser == null -> AuthScreen(
            isArabic = prefs.isArabic,
            darkMode = prefs.darkMode,
            onToggleLanguage = onToggleLanguage,
            onToggleTheme = onToggleTheme,
            onAuthSuccess = {},
        )
        else -> {
            val uid = currentUser!!.uid
            key(uid) {
                NexoraAuthenticatedShell(
                    currentUserId = uid,
                    isArabic = prefs.isArabic,
                    darkMode = prefs.darkMode,
                    onToggleLanguage = onToggleLanguage,
                    onToggleTheme = onToggleTheme,
                )
            }
        }
    }
}

@Composable
private fun NexoraAuthenticatedShell(
    currentUserId: String,
    isArabic: Boolean,
    darkMode: Boolean,
    onToggleLanguage: () -> Unit,
    onToggleTheme: () -> Unit,
) {
    val viewModel: NexoraViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                NexoraViewModel(
                    socialRepo = SocialRepository(db),
                    msgAdminRepo = MessagingAndAdminRepository(db),
                    currentUserId = currentUserId,
                )
            }
        },
    )

    val s = LocalStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val toastMessage by viewModel.toastMessage.collectAsState()
    LaunchedEffect(toastMessage) {
        toastMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearToast()
        }
    }

    val myProfileState by viewModel.myProfile.collectAsState()
    val myProfile = (myProfileState as? UiState.Success)?.data
    val notifState by viewModel.notifications.collectAsState()
    val unreadNotifs = (notifState as? UiState.Success)?.data?.count { !it.read } ?: 0

    var activeTab by remember { mutableStateOf(MainTab.HOME) }
    var secondaryRoute by remember { mutableStateOf<SecondaryRoute?>(null) }
    var createMode by remember { mutableStateOf(CreateMode.POST) }
    var pendingChatId by remember { mutableStateOf<String?>(null) }

    if (secondaryRoute == null && activeTab != MainTab.HOME) {
        BackHandler { activeTab = MainTab.HOME }
    }

    val tabLabels = mapOf(
        MainTab.HOME to s.navHome,
        MainTab.EXPLORE to s.navExplore,
        MainTab.CREATE to s.navCreate,
        MainTab.MESSAGES to s.navMessages,
        MainTab.PROFILE to s.navProfile,
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail && secondaryRoute == null) {
                    NavigationBar(
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
                        containerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        MainTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                modifier = Modifier.testTag(tab.tag),
                                icon = {
                                    if (tab == MainTab.HOME && unreadNotifs > 0) {
                                        BadgedBox(badge = { Badge { Text("$unreadNotifs") } }) {
                                            Icon(if (selected) tab.selectedIcon else tab.unselectedIcon, contentDescription = tabLabels[tab])
                                        }
                                    } else {
                                        Icon(if (selected) tab.selectedIcon else tab.unselectedIcon, contentDescription = tabLabels[tab])
                                    }
                                },
                                label = { Text(tabLabels[tab] ?: "") },
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail && secondaryRoute == null) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        MainTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                modifier = Modifier.testTag(tab.tag),
                                icon = { Icon(if (selected) tab.selectedIcon else tab.unselectedIcon, contentDescription = tabLabels[tab]) },
                                label = { Text(tabLabels[tab] ?: "") },
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    when (secondaryRoute) {
                        SecondaryRoute.SETTINGS -> SettingsScreen(
                            viewModel = viewModel,
                            isArabic = isArabic,
                            darkMode = darkMode,
                            onToggleLanguage = onToggleLanguage,
                            onToggleTheme = onToggleTheme,
                            onBack = { secondaryRoute = null },
                        )
                        SecondaryRoute.NOTIFICATIONS -> NotificationsScreen(
                            viewModel = viewModel,
                            onBack = { secondaryRoute = null },
                        )
                        SecondaryRoute.CALLS -> CallsScreen(
                            onBack = { secondaryRoute = null },
                        )
                        SecondaryRoute.WHATSAPP_OTP -> WhatsappOtpScreen(
                            viewModel = viewModel,
                            onBack = { secondaryRoute = null },
                        )
                        SecondaryRoute.ABOUT -> AboutNexoraScreen(
                            viewModel = viewModel,
                            onBack = { secondaryRoute = null },
                        )
                        SecondaryRoute.ADMIN -> AdminDashboardScreen(
                            viewModel = viewModel,
                            onBack = { secondaryRoute = null },
                        )
                        null -> when (activeTab) {
                            MainTab.HOME -> HomeFeedScreen(
                                viewModel = viewModel,
                                myProfile = myProfile,
                                unreadNotifications = unreadNotifs,
                                onOpenNotifications = { secondaryRoute = SecondaryRoute.NOTIFICATIONS },
                                onOpenCalls = { secondaryRoute = SecondaryRoute.CALLS },
                                onOpenCreatePost = { createMode = CreateMode.POST; activeTab = MainTab.CREATE },
                                onOpenCreateStory = { createMode = CreateMode.STORY; activeTab = MainTab.CREATE },
                                onOpenProfile = { activeTab = MainTab.EXPLORE },
                            )
                            MainTab.EXPLORE -> ExploreAndReelsScreen(
                                viewModel = viewModel,
                                myProfile = myProfile,
                                onOpenCreateChannel = { createMode = CreateMode.CHANNEL; activeTab = MainTab.CREATE },
                                onOpenCreateReel = { createMode = CreateMode.REEL; activeTab = MainTab.CREATE },
                                onStartChatWithUser = { target ->
                                    viewModel.openDirectChat(target, myProfile?.displayName ?: "Member") { convId ->
                                        pendingChatId = convId
                                        activeTab = MainTab.MESSAGES
                                    }
                                },
                                onOpenProfile = { target ->
                                    viewModel.openDirectChat(target, myProfile?.displayName ?: "Member") { convId ->
                                        pendingChatId = convId
                                        activeTab = MainTab.MESSAGES
                                    }
                                },
                            )
                            MainTab.CREATE -> CreateContentScreen(
                                initialMode = createMode,
                                viewModel = viewModel,
                                myProfile = myProfile,
                                onPublished = { activeTab = MainTab.HOME },
                            )
                            MainTab.MESSAGES -> MessagesScreen(
                                viewModel = viewModel,
                                myProfile = myProfile,
                                initialConversationId = pendingChatId,
                                onConsumeInitialId = { pendingChatId = null },
                                onOpenCalls = { secondaryRoute = SecondaryRoute.CALLS },
                            )
                            MainTab.PROFILE -> ProfileScreen(
                                viewModel = viewModel,
                                myProfile = myProfile,
                                isArabic = isArabic,
                                darkMode = darkMode,
                                onToggleLanguage = onToggleLanguage,
                                onToggleTheme = onToggleTheme,
                                onOpenSettings = { secondaryRoute = SecondaryRoute.SETTINGS },
                                onOpenNotifications = { secondaryRoute = SecondaryRoute.NOTIFICATIONS },
                                onOpenCalls = { secondaryRoute = SecondaryRoute.CALLS },
                                onOpenWhatsappOtp = { secondaryRoute = SecondaryRoute.WHATSAPP_OTP },
                                onOpenAbout = { secondaryRoute = SecondaryRoute.ABOUT },
                                onOpenAdmin = { secondaryRoute = SecondaryRoute.ADMIN },
                                onSignOut = {
                                    signOutUser(credentialManager, scope)
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}
