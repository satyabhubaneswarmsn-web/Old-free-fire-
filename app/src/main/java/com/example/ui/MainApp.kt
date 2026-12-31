package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.DynamicFeed
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Collections
import androidx.compose.material.icons.outlined.DynamicFeed
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.data.ArchiveCategory
import com.example.data.ArchiveRepository
import com.example.data.CommunityRepository
import com.example.data.UiState
import com.example.data.performSignOut
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.ArchiveScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.FeedScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.PlayersScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ProfileSetupDialog
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.CrimsonTint
import com.example.ui.theme.MutedSteel
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PulseRed
import com.example.ui.theme.PureWhite
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

object Routes {
    const val HOME = "home"
    const val VAULT = "vault"
    const val FEED = "feed"
    const val CHAT = "chat"
    const val PROFILE = "profile"
    const val PLAYERS = "players"
    const val NOTIFICATIONS = "notifications"
    const val ADMIN = "admin"
}

private data class NavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val MAIN_TABS = listOf(
    NavTab(Routes.HOME, "Home", Icons.Filled.Home, Icons.Outlined.Home),
    NavTab(Routes.VAULT, "Vault", Icons.Filled.Collections, Icons.Outlined.Collections),
    NavTab(Routes.FEED, "Feed", Icons.Filled.DynamicFeed, Icons.Outlined.DynamicFeed),
    NavTab(Routes.CHAT, "Chat", Icons.Filled.Forum, Icons.Outlined.Forum),
    NavTab(Routes.PROFILE, "Profile", Icons.Filled.Person, Icons.Outlined.Person)
)

@Composable
fun AppContent() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            AuthenticatedShell(
                currentUserId = user.uid,
                userEmail = user.email.orEmpty(),
                displayName = user.displayName.orEmpty(),
                emailVerified = user.isEmailVerified
            )
        }
    }
}

@Composable
private fun AuthenticatedShell(
    currentUserId: String,
    userEmail: String,
    displayName: String,
    emailVerified: Boolean
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: AppViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                AppViewModel(
                    archiveRepo = ArchiveRepository(db),
                    communityRepo = CommunityRepository(db),
                    currentUserId = currentUserId,
                    userEmail = userEmail,
                    userDisplayName = displayName,
                    emailVerified = emailVerified
                )
            }
        }
    )

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: Routes.HOME

    val snackbarHostState = remember { SnackbarHostState() }
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val myProfileState by viewModel.myProfile.collectAsStateWithLifecycle()
    val privateInfoState by viewModel.privateInfo.collectAsStateWithLifecycle()
    val archiveState by viewModel.archiveItems.collectAsStateWithLifecycle()
    val announcementsState by viewModel.announcements.collectAsStateWithLifecycle()
    val memoriesState by viewModel.memories.collectAsStateWithLifecycle()
    val playersState by viewModel.players.collectAsStateWithLifecycle()
    val chatState by viewModel.chatMessages.collectAsStateWithLifecycle()
    val notificationsState by viewModel.notifications.collectAsStateWithLifecycle()
    val unreadCount by viewModel.unreadNotificationCount.collectAsStateWithLifecycle()
    val reportsState by viewModel.reports.collectAsStateWithLifecycle()
    val activeCommentsState by viewModel.activeComments.collectAsStateWithLifecycle()
    val likedMemoryIds by viewModel.likedMemoryIds.collectAsStateWithLifecycle()
    val likedArchiveIds by viewModel.likedArchiveIds.collectAsStateWithLifecycle()
    val selectedChatRoom by viewModel.selectedChatRoom.collectAsStateWithLifecycle()
    val dashboardCounts by viewModel.dashboardCounts.collectAsStateWithLifecycle()

    val myProfile = (myProfileState as? UiState.Success)?.data
    val privateInfo = (privateInfoState as? UiState.Success)?.data

    var selectedArchiveCategory by remember { mutableStateOf(ArchiveCategory.BUNDLE) }
    var showProfileDialog by remember { mutableStateOf(false) }

    val needsOnboarding = myProfileState is UiState.Success && myProfile == null
    val showBottomOrRail = currentRoute in MAIN_TABS.map { it.route }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = ObsidianBlack,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (showBottomOrRail && !useRail) {
                    NavigationBar(
                        containerColor = CarbonSurface,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        MAIN_TABS.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(Routes.HOME) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = PulseRed,
                                    selectedTextColor = PureWhite,
                                    unselectedIconColor = MutedSteel,
                                    unselectedTextColor = MutedSteel,
                                    indicatorColor = CrimsonTint
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showBottomOrRail && useRail) {
                    NavigationRail(containerColor = CarbonSurface) {
                        MAIN_TABS.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(Routes.HOME) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = PulseRed,
                                    selectedTextColor = PureWhite,
                                    unselectedIconColor = MutedSteel,
                                    unselectedTextColor = MutedSteel,
                                    indicatorColor = CrimsonTint
                                )
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    NavHost(
                        navController = navController,
                        startDestination = Routes.HOME
                    ) {
                        composable(Routes.HOME) {
                            HomeScreen(
                                myProfile = myProfile,
                                isAdmin = isAdmin,
                                unreadCount = unreadCount,
                                archiveState = archiveState,
                                announcementsState = announcementsState,
                                memoriesState = memoriesState,
                                onOpenCategory = { cat ->
                                    selectedArchiveCategory = cat
                                    navController.navigate(Routes.VAULT) {
                                        popUpTo(Routes.HOME) { saveState = true }
                                        launchSingleTop = true
                                    }
                                },
                                onOpenFeed = {
                                    navController.navigate(Routes.FEED) {
                                        popUpTo(Routes.HOME) { saveState = true }
                                        launchSingleTop = true
                                    }
                                },
                                onOpenSearchPlayers = { navController.navigate(Routes.PLAYERS) },
                                onOpenNotifications = { navController.navigate(Routes.NOTIFICATIONS) },
                                onOpenAdmin = { navController.navigate(Routes.ADMIN) },
                                onOpenProfile = {
                                    navController.navigate(Routes.PROFILE) {
                                        popUpTo(Routes.HOME) { saveState = true }
                                        launchSingleTop = true
                                    }
                                }
                            )
                        }
                        composable(Routes.VAULT) {
                            ArchiveScreen(
                                selectedCategory = selectedArchiveCategory,
                                onSelectCategory = { selectedArchiveCategory = it },
                                archiveState = archiveState,
                                likedArchiveIds = likedArchiveIds,
                                onToggleLike = { viewModel.toggleArchiveLike(it) }
                            )
                        }
                        composable(Routes.FEED) {
                            FeedScreen(
                                currentUserId = currentUserId,
                                isAdmin = isAdmin,
                                isBusy = isBusy,
                                memoriesState = memoriesState,
                                likedMemoryIds = likedMemoryIds,
                                activeCommentsState = activeCommentsState,
                                onRefreshLike = { viewModel.refreshLikedMemoryState(it) },
                                onToggleLike = { viewModel.toggleMemoryLike(it) },
                                onOpenComments = { viewModel.setActiveCommentMemory(it) },
                                onAddComment = { mem, text, done -> viewModel.addComment(mem, text, done) },
                                onDeleteComment = { mid, cid -> viewModel.deleteComment(mid, cid) },
                                onDeleteMemory = { viewModel.deleteMemory(it) },
                                onCreateMemory = { title, caption, era, kind, data, vUrl, localUri, dur, tags, done ->
                                    viewModel.createMemory(title, caption, era, kind, data, vUrl, localUri, dur, tags, done)
                                },
                                onSubmitReport = { type, id, reason -> viewModel.submitReport(type, id, reason) }
                            )
                        }
                        composable(Routes.CHAT) {
                            ChatScreen(
                                currentUserId = currentUserId,
                                isAdmin = isAdmin,
                                selectedRoom = selectedChatRoom,
                                messagesState = chatState,
                                onSelectRoom = { viewModel.selectChatRoom(it) },
                                onSendMessage = { room, text, done -> viewModel.sendChatMessage(room, text, done) },
                                onDeleteMessage = { viewModel.deleteChatMessage(it) },
                                onSubmitReport = { type, id, reason -> viewModel.submitReport(type, id, reason) }
                            )
                        }
                        composable(Routes.PROFILE) {
                            ProfileScreen(
                                currentUserId = currentUserId,
                                userEmail = userEmail,
                                isAdmin = isAdmin,
                                profile = myProfile,
                                privateInfo = privateInfo,
                                memoriesState = memoriesState,
                                onEditProfile = { showProfileDialog = true },
                                onUpdatePrefs = { c, a -> viewModel.updateNotificationPrefs(c, a) },
                                onOpenPlayers = { navController.navigate(Routes.PLAYERS) },
                                onOpenNotifications = { navController.navigate(Routes.NOTIFICATIONS) },
                                onOpenAdmin = { navController.navigate(Routes.ADMIN) },
                                onDeleteMemory = { viewModel.deleteMemory(it) },
                                onSignOut = {
                                    performSignOut(credentialManager = credentialManager, scope = scope)
                                }
                            )
                        }
                        composable(Routes.PLAYERS) {
                            PlayersScreen(
                                currentUserId = currentUserId,
                                playersState = playersState,
                                onBack = { navController.popBackStack() },
                                onSubmitReport = { type, id, reason -> viewModel.submitReport(type, id, reason) }
                            )
                        }
                        composable(Routes.NOTIFICATIONS) {
                            NotificationsScreen(
                                notificationsState = notificationsState,
                                announcementsState = announcementsState,
                                onMarkRead = { viewModel.markNotificationRead(it) },
                                onMarkAllRead = { viewModel.markAllNotificationsRead() },
                                onDelete = { viewModel.deleteNotification(it) },
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(Routes.ADMIN) {
                            AdminPanelScreen(
                                isAdmin = isAdmin,
                                userEmail = userEmail,
                                isBusy = isBusy,
                                dashboardCounts = dashboardCounts,
                                archiveState = archiveState,
                                memoriesState = memoriesState,
                                playersState = playersState,
                                reportsState = reportsState,
                                announcementsState = announcementsState,
                                onSeedCatalog = { viewModel.seedCatalogToCloud() },
                                onSaveArchiveItem = { id, cat, title, sub, desc, era, rar, s1, s2, url, imgKey, media, feat, st, done ->
                                    viewModel.saveArchiveItem(id, cat, title, sub, desc, era, rar, s1, s2, url, imgKey, media, feat, st, done)
                                },
                                onDeleteArchiveItem = { viewModel.deleteArchiveItem(it) },
                                onUpdateMemory = { id, feat, st -> viewModel.adminUpdateMemory(id, feat, st) },
                                onDeleteMemory = { viewModel.deleteMemory(it) },
                                onSetPlayerFlags = { uid, ver, ban -> viewModel.adminSetPlayerFlags(uid, ver, ban) },
                                onResolveReport = { id, st -> viewModel.resolveReport(id, st) },
                                onCreateAnnouncement = { t, b, tag, pin, done -> viewModel.createAnnouncement(t, b, tag, pin, done) },
                                onTogglePinAnnouncement = { id, pin -> viewModel.toggleAnnouncementPin(id, pin) },
                                onDeleteAnnouncement = { viewModel.deleteAnnouncement(it) },
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }

    if (needsOnboarding || showProfileDialog) {
        ProfileSetupDialog(
            existing = myProfile,
            defaultName = displayName,
            isBusy = isBusy,
            dismissible = !needsOnboarding,
            onDismiss = { showProfileDialog = false },
            onSave = { ign, ffUid, bio, era, srv, map, weapon, rank, photo ->
                viewModel.saveProfile(ign, ffUid, bio, era, srv, map, weapon, rank, photo) { ok ->
                    if (ok) showProfileDialog = false
                }
            }
        )
    }
}
