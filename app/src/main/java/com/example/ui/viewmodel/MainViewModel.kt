package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AuthSession
import com.example.data.local.LifetimeShieldStats
import com.example.data.local.PreferencesStore
import com.example.data.model.AdBlockRuleConfig
import com.example.data.model.BlockedItemLog
import com.example.data.model.CornerStyle
import com.example.data.model.FeedDensity
import com.example.data.model.FeedSort
import com.example.data.model.FontScalePreset
import com.example.data.model.PaletteStyle
import com.example.data.model.RedditComment
import com.example.data.model.RedditPost
import com.example.data.model.RedditSubreddit
import com.example.data.model.ThemeCustomization
import com.example.data.model.ThemeMode
import com.example.data.model.TopTimeframe
import com.example.data.repository.RateLimitException
import com.example.data.repository.RedditRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FeedUiState(
  val currentSubreddit: String = "popular",
  val currentSort: FeedSort = FeedSort.HOT,
  val timeframe: TopTimeframe = TopTimeframe.DAY,
  val posts: List<RedditPost> = emptyList(),
  val afterCursor: String? = null,
  val isLoading: Boolean = true,
  val isRefreshing: Boolean = false,
  val isLoadingMore: Boolean = false,
  val errorMessage: String? = null,
  val sessionBlockedCount: Int = 0,
  val sessionTrackersStripped: Int = 0,
  val dataSourceLabel: String = "Reddit Public",
  val isFromCache: Boolean = false,
)

data class PostDetailUiState(
  val post: RedditPost? = null,
  val comments: List<RedditComment> = emptyList(),
  val isLoading: Boolean = false,
  val isSubmittingComment: Boolean = false,
  val errorMessage: String? = null,
  val sourceLabel: String = "Reddit",
)

data class ExploreUiState(
  val query: String = "",
  val subredditResults: List<RedditSubreddit> = emptyList(),
  val postResults: List<RedditPost> = emptyList(),
  val popularSubreddits: List<RedditSubreddit> = emptyList(),
  val mySubscriptions: List<RedditSubreddit> = emptyList(),
  val isLoading: Boolean = false,
  val errorMessage: String? = null,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

  private val prefs = PreferencesStore(application.applicationContext)
  private val repository = RedditRepository(application.applicationContext, prefs)

  val themeCustomization: StateFlow<ThemeCustomization> =
    prefs.themeCustomization.stateIn(
      viewModelScope,
      SharingStarted.WhileSubscribed(5_000),
      ThemeCustomization(),
    )

  val adBlockRules: StateFlow<AdBlockRuleConfig> =
    prefs.adBlockRules.stateIn(
      viewModelScope,
      SharingStarted.WhileSubscribed(5_000),
      AdBlockRuleConfig(),
    )

  val lifetimeStats: StateFlow<LifetimeShieldStats> =
    prefs.shieldStats.stateIn(
      viewModelScope,
      SharingStarted.WhileSubscribed(5_000),
      LifetimeShieldStats(),
    )

  val pinnedSubreddits: StateFlow<List<String>> =
    prefs.pinnedSubreddits.stateIn(
      viewModelScope,
      SharingStarted.WhileSubscribed(5_000),
      listOf("popular", "all", "androiddev", "design", "technology"),
    )

  val authSession: StateFlow<AuthSession> =
    prefs.authSession.stateIn(
      viewModelScope,
      SharingStarted.WhileSubscribed(5_000),
      AuthSession(),
    )

  private val _feedState = MutableStateFlow(FeedUiState())
  val feedState: StateFlow<FeedUiState> = _feedState.asStateFlow()

  private val _postDetailState = MutableStateFlow(PostDetailUiState())
  val postDetailState: StateFlow<PostDetailUiState> = _postDetailState.asStateFlow()

  private val _exploreState = MutableStateFlow(ExploreUiState())
  val exploreState: StateFlow<ExploreUiState> = _exploreState.asStateFlow()

  private val _blockedLogs = MutableStateFlow<List<BlockedItemLog>>(emptyList())
  val blockedLogs: StateFlow<List<BlockedItemLog>> = _blockedLogs.asStateFlow()

  private val _localBookmarks = MutableStateFlow<List<RedditPost>>(emptyList())
  val localBookmarks: StateFlow<List<RedditPost>> = _localBookmarks.asStateFlow()

  private val _savedPosts = MutableStateFlow<List<RedditPost>>(emptyList())
  val savedPosts: StateFlow<List<RedditPost>> = _savedPosts.asStateFlow()

  private val _isSavedLoading = MutableStateFlow(false)
  val isSavedLoading: StateFlow<Boolean> = _isSavedLoading.asStateFlow()

  private val _rateLimitSecondsRemaining = MutableStateFlow(0)
  val rateLimitSecondsRemaining: StateFlow<Int> = _rateLimitSecondsRemaining.asStateFlow()

  private val _snackbarMessages = MutableSharedFlow<String>(extraBufferCapacity = 8)
  val snackbarMessages: SharedFlow<String> = _snackbarMessages.asSharedFlow()

  init {
    observeRateLimitCooldown()
    loadLocalBookmarks()
    loadFeed(isRefresh = false, forceRefresh = false)
    loadExploreInitial()
  }

  private fun observeRateLimitCooldown() {
    viewModelScope.launch {
      repository.rateLimitUntilMillis.collect { untilMillis ->
        while (true) {
          val remaining = ((untilMillis - System.currentTimeMillis()) / 1000L).toInt()
          if (remaining <= 0) {
            _rateLimitSecondsRemaining.value = 0
            break
          }
          _rateLimitSecondsRemaining.value = remaining
          delay(1_000L)
        }
      }
    }
  }

  private fun loadLocalBookmarks() {
    viewModelScope.launch {
      _localBookmarks.value = repository.getLocalBookmarks()
    }
  }

  fun selectSubreddit(subreddit: String) {
    val clean = subreddit.removePrefix("r/").trim()
    if (clean.isBlank()) return
    _feedState.update { it.copy(currentSubreddit = clean, posts = emptyList(), afterCursor = null) }
    loadFeed(isRefresh = false, forceRefresh = false)
  }

  fun selectSort(sort: FeedSort) {
    if (_feedState.value.currentSort == sort) return
    _feedState.update { it.copy(currentSort = sort, posts = emptyList(), afterCursor = null) }
    loadFeed(isRefresh = false, forceRefresh = false)
  }

  fun selectTopTimeframe(timeframe: TopTimeframe) {
    _feedState.update { it.copy(timeframe = timeframe, posts = emptyList(), afterCursor = null) }
    loadFeed(isRefresh = false, forceRefresh = false)
  }

  fun forceRefreshFeed() {
    loadFeed(isRefresh = true, forceRefresh = true)
  }

  fun loadFeed(isRefresh: Boolean = false, forceRefresh: Boolean = false) {
    val state = _feedState.value
    viewModelScope.launch {
      _feedState.update {
        it.copy(
          isLoading = !isRefresh && it.posts.isEmpty(),
          isRefreshing = isRefresh,
          errorMessage = null,
        )
      }
      runCatching {
        repository.loadFeed(
          subreddit = state.currentSubreddit,
          sort = state.currentSort,
          timeframe = state.timeframe,
          after = null,
          forceRefresh = forceRefresh,
        )
      }.onSuccess { result ->
        appendBlockedLogs(result.blockedItems)
        _feedState.update {
          it.copy(
            posts = result.posts,
            afterCursor = result.afterCursor,
            isLoading = false,
            isRefreshing = false,
            errorMessage = null,
            sessionBlockedCount = it.sessionBlockedCount + result.blockedItems.size,
            sessionTrackersStripped = it.sessionTrackersStripped + result.trackersStripped,
            dataSourceLabel = result.sourceLabel,
            isFromCache = result.fromCache,
          )
        }
      }.onFailure { err ->
        if (err is RateLimitException) {
          _snackbarMessages.tryEmit("Reddit rate limit (429): pausing for ${err.retryAfterSeconds}s")
        }
        _feedState.update {
          it.copy(
            isLoading = false,
            isRefreshing = false,
            errorMessage = err.message ?: "Could not load Reddit feed.",
          )
        }
      }
    }
  }

  fun loadNextPage() {
    val state = _feedState.value
    val cursor = state.afterCursor ?: return
    if (state.isLoadingMore || state.isLoading) return

    viewModelScope.launch {
      _feedState.update { it.copy(isLoadingMore = true) }
      runCatching {
        repository.loadFeed(
          subreddit = state.currentSubreddit,
          sort = state.currentSort,
          timeframe = state.timeframe,
          after = cursor,
          forceRefresh = false,
        )
      }.onSuccess { result ->
        appendBlockedLogs(result.blockedItems)
        _feedState.update { current ->
          val existingIds = current.posts.mapTo(HashSet()) { it.id }
          val deduped = result.posts.filter { it.id !in existingIds }
          current.copy(
            posts = current.posts + deduped,
            afterCursor = result.afterCursor,
            isLoadingMore = false,
            sessionBlockedCount = current.sessionBlockedCount + result.blockedItems.size,
            sessionTrackersStripped = current.sessionTrackersStripped + result.trackersStripped,
          )
        }
      }.onFailure {
        _feedState.update { it.copy(isLoadingMore = false) }
      }
    }
  }

  fun openPost(post: RedditPost, forceRefresh: Boolean = false) {
    _postDetailState.value = PostDetailUiState(post = post, isLoading = true)
    viewModelScope.launch {
      runCatching {
        repository.loadPostDetail(
          subreddit = post.subreddit,
          postId = post.id,
          fallbackPost = post,
          forceRefresh = forceRefresh,
        )
      }.onSuccess { detail ->
        _postDetailState.update {
          it.copy(
            post = detail.post,
            comments = detail.comments,
            isLoading = false,
            errorMessage = null,
            sourceLabel = detail.sourceLabel,
          )
        }
      }.onFailure { err ->
        _postDetailState.update {
          it.copy(isLoading = false, errorMessage = err.message ?: "Failed to load comments.")
        }
      }
    }
  }

  fun votePost(post: RedditPost, targetDirection: Int) {
    if (!authSession.value.isSignedIn) {
      _snackbarMessages.tryEmit("Log in to Reddit to vote on posts.")
      return
    }
    val nextVote = if (post.userVote == targetDirection) 0 else targetDirection
    val scoreDelta = nextVote - post.userVote

    updatePostInStates(post.id) {
      it.copy(userVote = nextVote, score = it.score + scoreDelta)
    }

    viewModelScope.launch {
      runCatching { repository.vote(post.fullname, nextVote) }
        .onSuccess { ok ->
          if (!ok) {
            updatePostInStates(post.id) { post }
            _snackbarMessages.tryEmit("Could not submit vote (session may need refresh).")
          }
        }
        .onFailure {
          updatePostInStates(post.id) { post }
          _snackbarMessages.tryEmit("Could not submit vote.")
        }
    }
  }

  fun toggleBookmarkOrSave(post: RedditPost) {
    val nextSaved = !post.isSaved
    updatePostInStates(post.id) { it.copy(isSaved = nextSaved) }

    viewModelScope.launch {
      val updatedBookmarks = repository.toggleLocalBookmark(post)
      _localBookmarks.value = updatedBookmarks

      if (authSession.value.isSignedIn) {
        val remoteOk = runCatching { repository.setSaved(post.fullname, nextSaved) }.getOrDefault(false)
        _snackbarMessages.tryEmit(
          if (remoteOk) {
            if (nextSaved) "Saved to Reddit & device bookmarks" else "Removed from saved"
          } else {
            if (nextSaved) "Bookmarked on device" else "Removed from device bookmarks"
          }
        )
      } else {
        _snackbarMessages.tryEmit(
          if (nextSaved) "Bookmarked on device" else "Removed from device bookmarks"
        )
      }
    }
  }

  fun submitComment(text: String) {
    val post = _postDetailState.value.post ?: return
    val trimmed = text.trim()
    if (trimmed.isEmpty()) return
    if (!authSession.value.isSignedIn) {
      _snackbarMessages.tryEmit("Log in to Reddit to reply.")
      return
    }
    viewModelScope.launch {
      _postDetailState.update { it.copy(isSubmittingComment = true) }
      runCatching {
        repository.submitComment(post.fullname, trimmed)
      }.onSuccess { ok ->
        if (ok) {
          _snackbarMessages.tryEmit("Comment posted!")
          openPost(post, forceRefresh = true)
        } else {
          _postDetailState.update { it.copy(isSubmittingComment = false) }
          _snackbarMessages.tryEmit("Could not post comment. Check your login session.")
        }
      }.onFailure { err ->
        _postDetailState.update { it.copy(isSubmittingComment = false) }
        _snackbarMessages.tryEmit(err.message ?: "Failed to submit comment.")
      }
    }
  }

  fun loadExploreInitial() {
    viewModelScope.launch {
      _exploreState.update { it.copy(isLoading = true, errorMessage = null) }
      val popular = runCatching { repository.getPopularSubreddits() }.getOrDefault(emptyList())
      val mine = runCatching { repository.getMySubscriptions() }.getOrDefault(emptyList())
      _exploreState.update {
        it.copy(
          popularSubreddits = popular,
          mySubscriptions = mine,
          isLoading = false,
        )
      }
    }
  }

  fun updateExploreQuery(query: String) {
    _exploreState.update { it.copy(query = query) }
  }

  fun searchReddit(forceRefresh: Boolean = false) {
    val q = _exploreState.value.query.trim()
    if (q.isBlank()) {
      _exploreState.update { it.copy(subredditResults = emptyList(), postResults = emptyList()) }
      return
    }
    viewModelScope.launch {
      _exploreState.update { it.copy(isLoading = true, errorMessage = null) }
      val subs = runCatching { repository.searchSubreddits(q) }.getOrDefault(emptyList())
      val postsResult = runCatching { repository.searchPosts(q, forceRefresh = forceRefresh) }.getOrNull()
      if (postsResult != null) {
        appendBlockedLogs(postsResult.blockedItems)
      }
      _exploreState.update {
        it.copy(
          subredditResults = subs,
          postResults = postsResult?.posts ?: emptyList(),
          isLoading = false,
        )
      }
    }
  }

  fun togglePinSubreddit(name: String) {
    viewModelScope.launch {
      prefs.togglePinnedSubreddit(name)
      _snackbarMessages.tryEmit("Updated quick communities")
    }
  }

  fun toggleSubscribeSubreddit(sub: RedditSubreddit) {
    if (!authSession.value.isSignedIn) {
      togglePinSubreddit(sub.name)
      return
    }
    val next = !sub.isSubscribed
    viewModelScope.launch {
      runCatching { repository.setSubscribed(sub.name, next) }
        .onSuccess {
          loadExploreInitial()
          _snackbarMessages.tryEmit(if (next) "Joined ${sub.prefixedName}" else "Left ${sub.prefixedName}")
        }
    }
  }

  fun loadSavedPosts() {
    val username = authSession.value.account?.username ?: return
    viewModelScope.launch {
      _isSavedLoading.value = true
      runCatching { repository.getSavedPosts(username) }
        .onSuccess { result ->
          _savedPosts.value = result.posts
          _isSavedLoading.value = false
        }
        .onFailure {
          _isSavedLoading.value = false
        }
    }
  }

  // WebView cookie login
  fun completeWebViewLogin(cookieHeader: String, redditSession: String?, tokenV2: String?) {
    viewModelScope.launch {
      runCatching {
        repository.completeWebViewLogin(cookieHeader, redditSession, tokenV2)
      }.onSuccess { username ->
        if (!username.isNullOrBlank()) {
          _snackbarMessages.tryEmit("Logged in as u/$username")
        } else {
          _snackbarMessages.tryEmit("Logged in with Reddit session cookies")
        }
        _feedState.update { it.copy(currentSubreddit = "home", currentSort = FeedSort.BEST) }
        loadFeed(isRefresh = true, forceRefresh = true)
        loadExploreInitial()
      }.onFailure { err ->
        _snackbarMessages.tryEmit(err.message ?: "Saved session cookies, loading feed...")
        loadFeed(isRefresh = true, forceRefresh = true)
      }
    }
  }

  fun enableBrowseWithoutAccount() {
    viewModelScope.launch {
      repository.setBrowseWithoutAccount(true)
      _snackbarMessages.tryEmit("Browsing in clean public reader mode")
    }
  }

  fun signOut() {
    viewModelScope.launch {
      repository.signOut()
      _savedPosts.value = emptyList()
      if (_feedState.value.currentSubreddit.equals("home", ignoreCase = true)) {
        _feedState.update { it.copy(currentSubreddit = "popular", currentSort = FeedSort.HOT) }
      }
      loadFeed(isRefresh = true, forceRefresh = true)
      loadExploreInitial()
      _snackbarMessages.tryEmit("Logged out of Reddit")
    }
  }

  // Ad-blocker settings
  fun setBlockSponsored(enabled: Boolean) {
    viewModelScope.launch {
      prefs.updateAdBlockRules { it.copy(blockSponsoredPosts = enabled) }
      loadFeed(isRefresh = true, forceRefresh = true)
    }
  }

  fun setBlockAdDomains(enabled: Boolean) {
    viewModelScope.launch {
      prefs.updateAdBlockRules { it.copy(blockAdDomains = enabled) }
      loadFeed(isRefresh = true, forceRefresh = true)
    }
  }

  fun setStripTrackers(enabled: Boolean) {
    viewModelScope.launch {
      prefs.updateAdBlockRules { it.copy(stripTrackingParams = enabled) }
    }
  }

  fun setBlockAutoMod(enabled: Boolean) {
    viewModelScope.launch {
      prefs.updateAdBlockRules { it.copy(blockAutoModerator = enabled) }
      loadFeed(isRefresh = true, forceRefresh = true)
    }
  }

  fun addMutedKeyword(keyword: String) {
    val clean = keyword.trim().lowercase()
    if (clean.isBlank()) return
    viewModelScope.launch {
      prefs.updateAdBlockRules {
        if (clean in it.mutedKeywords) it else it.copy(mutedKeywords = it.mutedKeywords + clean)
      }
      loadFeed(isRefresh = true, forceRefresh = true)
    }
  }

  fun removeMutedKeyword(keyword: String) {
    viewModelScope.launch {
      prefs.updateAdBlockRules { it.copy(mutedKeywords = it.mutedKeywords - keyword) }
      loadFeed(isRefresh = true, forceRefresh = true)
    }
  }

  fun addMutedDomain(domain: String) {
    val clean = domain.trim().lowercase().removePrefix("https://").removePrefix("http://").substringBefore("/")
    if (clean.isBlank()) return
    viewModelScope.launch {
      prefs.updateAdBlockRules {
        if (clean in it.mutedDomains) it else it.copy(mutedDomains = it.mutedDomains + clean)
      }
      loadFeed(isRefresh = true, forceRefresh = true)
    }
  }

  fun removeMutedDomain(domain: String) {
    viewModelScope.launch {
      prefs.updateAdBlockRules { it.copy(mutedDomains = it.mutedDomains - domain) }
      loadFeed(isRefresh = true, forceRefresh = true)
    }
  }

  fun clearBlockedLog() {
    _blockedLogs.value = emptyList()
  }

  // Material You Customization
  fun updateThemeMode(mode: ThemeMode) {
    viewModelScope.launch { prefs.updateThemeCustomization { it.copy(themeMode = mode) } }
  }

  fun updatePaletteStyle(style: PaletteStyle) {
    viewModelScope.launch { prefs.updateThemeCustomization { it.copy(paletteStyle = style) } }
  }

  fun updateFeedDensity(density: FeedDensity) {
    viewModelScope.launch { prefs.updateThemeCustomization { it.copy(feedDensity = density) } }
  }

  fun updateCornerStyle(cornerStyle: CornerStyle) {
    viewModelScope.launch { prefs.updateThemeCustomization { it.copy(cornerStyle = cornerStyle) } }
  }

  fun updateFontScale(scale: FontScalePreset) {
    viewModelScope.launch { prefs.updateThemeCustomization { it.copy(fontScale = scale) } }
  }

  private fun appendBlockedLogs(items: List<BlockedItemLog>) {
    if (items.isEmpty()) return
    _blockedLogs.update { current -> (items + current).distinctBy { it.id + it.timestampMillis }.take(80) }
  }

  private fun updatePostInStates(postId: String, transform: (RedditPost) -> RedditPost) {
    _feedState.update { state ->
      state.copy(posts = state.posts.map { if (it.id == postId) transform(it) else it })
    }
    _postDetailState.update { detail ->
      val p = detail.post
      if (p != null && p.id == postId) detail.copy(post = transform(p)) else detail
    }
    _exploreState.update { ex ->
      ex.copy(postResults = ex.postResults.map { if (it.id == postId) transform(it) else it })
    }
  }
}
