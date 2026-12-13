package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DynamicFeed
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.outlined.DynamicFeed
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.components.RedditLoginWebViewDialog
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.FeedScreen
import com.example.ui.screens.PostDetailScreen
import com.example.ui.screens.ProfileStudioScreen
import com.example.ui.screens.ShieldScreen
import com.example.ui.theme.ReadPureTheme
import com.example.ui.viewmodel.MainViewModel

private object AppRoutes {
  const val FEED = "feed"
  const val EXPLORE = "explore"
  const val SHIELD = "shield"
  const val STUDIO = "studio"
}

private data class NavTab(
  val route: String,
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
)

private val appTabs =
  listOf(
    NavTab(
      route = AppRoutes.FEED,
      label = "Feed",
      selectedIcon = Icons.Filled.DynamicFeed,
      unselectedIcon = Icons.Outlined.DynamicFeed,
      testTag = "nav_tab_feed",
    ),
    NavTab(
      route = AppRoutes.EXPLORE,
      label = "Explore",
      selectedIcon = Icons.Filled.Explore,
      unselectedIcon = Icons.Outlined.Explore,
      testTag = "nav_tab_explore",
    ),
    NavTab(
      route = AppRoutes.SHIELD,
      label = "Shield",
      selectedIcon = Icons.Filled.Shield,
      unselectedIcon = Icons.Outlined.Shield,
      testTag = "nav_tab_shield",
    ),
    NavTab(
      route = AppRoutes.STUDIO,
      label = "Profile",
      selectedIcon = Icons.Filled.Person,
      unselectedIcon = Icons.Outlined.Person,
      testTag = "nav_tab_studio",
    ),
  )

class MainActivity : ComponentActivity() {

  private val viewModel: MainViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    setContent {
      ReadPureApp(viewModel = viewModel)
    }
  }
}

@Composable
fun ReadPureApp(viewModel: MainViewModel) {
  val customization by viewModel.themeCustomization.collectAsStateWithLifecycle()
  val feedState by viewModel.feedState.collectAsStateWithLifecycle()
  val postDetailState by viewModel.postDetailState.collectAsStateWithLifecycle()
  val exploreState by viewModel.exploreState.collectAsStateWithLifecycle()
  val adBlockRules by viewModel.adBlockRules.collectAsStateWithLifecycle()
  val lifetimeStats by viewModel.lifetimeStats.collectAsStateWithLifecycle()
  val blockedLogs by viewModel.blockedLogs.collectAsStateWithLifecycle()
  val pinnedSubreddits by viewModel.pinnedSubreddits.collectAsStateWithLifecycle()
  val authSession by viewModel.authSession.collectAsStateWithLifecycle()
  val localBookmarks by viewModel.localBookmarks.collectAsStateWithLifecycle()
  val savedPosts by viewModel.savedPosts.collectAsStateWithLifecycle()
  val isSavedLoading by viewModel.isSavedLoading.collectAsStateWithLifecycle()
  val rateLimitSecondsRemaining by viewModel.rateLimitSecondsRemaining.collectAsStateWithLifecycle()

  val snackbarHostState = remember { SnackbarHostState() }
  val navController = rememberNavController()
  var isViewingPostDetail by remember { mutableStateOf(false) }
  var showLoginWebView by remember { mutableStateOf(false) }

  LaunchedEffect(Unit) {
    viewModel.snackbarMessages.collect { msg ->
      snackbarHostState.showSnackbar(msg)
    }
  }

  ReadPureTheme(customization = customization) {
    if (showLoginWebView) {
      RedditLoginWebViewDialog(
        onDismiss = { showLoginWebView = false },
        onBrowseWithoutAccount = { viewModel.enableBrowseWithoutAccount() },
        onCookiesCaptured = { cookieHeader, redditSession, tokenV2 ->
          showLoginWebView = false
          viewModel.completeWebViewLogin(cookieHeader, redditSession, tokenV2)
        },
      )
    }

    if (isViewingPostDetail) {
      BackHandler { isViewingPostDetail = false }
      PostDetailScreen(
        state = postDetailState,
        isSignedIn = authSession.isSignedIn,
        onBack = { isViewingPostDetail = false },
        onForceRefresh = { viewModel.openPost(it, forceRefresh = true) },
        onUpvote = { viewModel.votePost(it, 1) },
        onDownvote = { viewModel.votePost(it, -1) },
        onBookmark = { viewModel.toggleBookmarkOrSave(it) },
        onSubmitComment = { viewModel.submitComment(it) },
      )
      return@ReadPureTheme
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: AppRoutes.FEED

    fun navigateToTab(route: String) {
      navController.navigate(route) {
        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
      }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
      val useNavRail = maxWidth >= 600.dp

      Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
          if (!useNavRail) {
            NavigationBar {
              appTabs.forEach { tab ->
                val selected = currentRoute == tab.route
                NavigationBarItem(
                  selected = selected,
                  onClick = { navigateToTab(tab.route) },
                  modifier = Modifier.testTag(tab.testTag),
                  icon = {
                    if (tab.route == AppRoutes.SHIELD && feedState.sessionBlockedCount > 0) {
                      BadgedBox(
                        badge = {
                          Badge { Text("${feedState.sessionBlockedCount}") }
                        }
                      ) {
                        Icon(
                          imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                          contentDescription = tab.label,
                        )
                      }
                    } else {
                      Icon(
                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                        contentDescription = tab.label,
                      )
                    }
                  },
                  label = { Text(tab.label) },
                )
              }
            }
          }
        },
      ) { innerPadding ->
        Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
          if (useNavRail) {
            NavigationRail {
              appTabs.forEach { tab ->
                val selected = currentRoute == tab.route
                NavigationRailItem(
                  selected = selected,
                  onClick = { navigateToTab(tab.route) },
                  modifier = Modifier.testTag(tab.testTag),
                  icon = {
                    Icon(
                      imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                      contentDescription = tab.label,
                    )
                  },
                  label = { Text(tab.label) },
                )
              }
            }
          }

          NavHost(
            navController = navController,
            startDestination = AppRoutes.FEED,
            modifier = Modifier.weight(1f).fillMaxSize(),
          ) {
            composable(AppRoutes.FEED) {
              FeedScreen(
                feedState = feedState,
                density = customization.feedDensity,
                pinnedSubreddits = pinnedSubreddits,
                isSignedIn = authSession.isSignedIn,
                rateLimitSecondsRemaining = rateLimitSecondsRemaining,
                onSelectSubreddit = { viewModel.selectSubreddit(it) },
                onSelectSort = { viewModel.selectSort(it) },
                onSelectTimeframe = { viewModel.selectTopTimeframe(it) },
                onForceRefresh = { viewModel.forceRefreshFeed() },
                onLoadMore = { viewModel.loadNextPage() },
                onOpenPost = { post ->
                  viewModel.openPost(post)
                  isViewingPostDetail = true
                },
                onUpvote = { viewModel.votePost(it, 1) },
                onDownvote = { viewModel.votePost(it, -1) },
                onBookmark = { viewModel.toggleBookmarkOrSave(it) },
                onOpenShield = { navigateToTab(AppRoutes.SHIELD) },
                onOpenCustomize = { navigateToTab(AppRoutes.STUDIO) },
              )
            }

            composable(AppRoutes.EXPLORE) {
              ExploreScreen(
                state = exploreState,
                pinnedSubreddits = pinnedSubreddits,
                density = customization.feedDensity,
                isSignedIn = authSession.isSignedIn,
                onQueryChange = { viewModel.updateExploreQuery(it) },
                onSearch = { viewModel.searchReddit() },
                onOpenSubreddit = { sub ->
                  viewModel.selectSubreddit(sub)
                  navigateToTab(AppRoutes.FEED)
                },
                onTogglePinOrSubscribe = { sub -> viewModel.toggleSubscribeSubreddit(sub) },
                onOpenPost = { post ->
                  viewModel.openPost(post)
                  isViewingPostDetail = true
                },
                onUpvote = { viewModel.votePost(it, 1) },
                onDownvote = { viewModel.votePost(it, -1) },
                onSave = { viewModel.toggleBookmarkOrSave(it) },
              )
            }

            composable(AppRoutes.SHIELD) {
              ShieldScreen(
                rules = adBlockRules,
                lifetimeStats = lifetimeStats,
                sessionBlockedCount = feedState.sessionBlockedCount,
                sessionTrackersStripped = feedState.sessionTrackersStripped,
                blockedLogs = blockedLogs,
                onToggleSponsored = { viewModel.setBlockSponsored(it) },
                onToggleAdDomains = { viewModel.setBlockAdDomains(it) },
                onToggleStripTrackers = { viewModel.setStripTrackers(it) },
                onToggleAutoMod = { viewModel.setBlockAutoMod(it) },
                onAddKeyword = { viewModel.addMutedKeyword(it) },
                onRemoveKeyword = { viewModel.removeMutedKeyword(it) },
                onAddDomain = { viewModel.addMutedDomain(it) },
                onRemoveDomain = { viewModel.removeMutedDomain(it) },
                onClearLog = { viewModel.clearBlockedLog() },
              )
            }

            composable(AppRoutes.STUDIO) {
              ProfileStudioScreen(
                authSession = authSession,
                customization = customization,
                localBookmarks = localBookmarks,
                savedPosts = savedPosts,
                isSavedLoading = isSavedLoading,
                onLoginClick = { showLoginWebView = true },
                onBrowseWithoutAccountClick = { viewModel.enableBrowseWithoutAccount() },
                onSignOutClick = { viewModel.signOut() },
                onLoadSavedPosts = { viewModel.loadSavedPosts() },
                onOpenPost = { post ->
                  viewModel.openPost(post)
                  isViewingPostDetail = true
                },
                onSelectSubreddit = { sub ->
                  viewModel.selectSubreddit(sub)
                  navigateToTab(AppRoutes.FEED)
                },
                onUpvote = { viewModel.votePost(it, 1) },
                onDownvote = { viewModel.votePost(it, -1) },
                onBookmark = { viewModel.toggleBookmarkOrSave(it) },
                onUpdateThemeMode = { viewModel.updateThemeMode(it) },
                onUpdatePalette = { viewModel.updatePaletteStyle(it) },
                onUpdateDensity = { viewModel.updateFeedDensity(it) },
                onUpdateCornerStyle = { viewModel.updateCornerStyle(it) },
                onUpdateFontScale = { viewModel.updateFontScale(it) },
              )
            }
          }
        }
      }
    }
  }
}
