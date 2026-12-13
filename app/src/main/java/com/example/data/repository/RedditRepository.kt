package com.example.data.repository

import android.content.Context
import android.webkit.CookieManager
import com.example.data.filter.AdBlockerEngine
import com.example.data.filter.FilterDecision
import com.example.data.filter.RawRedditPost
import com.example.data.local.PreferencesStore
import com.example.data.local.RedditCacheStore
import com.example.data.model.BlockedItemLog
import com.example.data.model.FeedLoadResult
import com.example.data.model.FeedSort
import com.example.data.model.PostDetailResult
import com.example.data.model.RedditPost
import com.example.data.model.RedditSubreddit
import com.example.data.model.TopTimeframe
import com.example.data.remote.ArchiveMirrorApi
import com.example.data.remote.ParsedListing
import com.example.data.remote.RedditJsonParser
import com.example.data.remote.RedditWebApi
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.ResponseBody
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Response
import retrofit2.Retrofit

class RateLimitException(val retryAfterSeconds: Int) :
  IllegalStateException("Reddit rate limit active. Pausing requests for ${retryAfterSeconds}s.")

class RedditRepository(
  context: Context,
  private val prefs: PreferencesStore,
) {

  private val cacheStore = RedditCacheStore(context)

  private val _rateLimitUntilMillis = MutableStateFlow(0L)
  val rateLimitUntilMillis: StateFlow<Long> = _rateLimitUntilMillis.asStateFlow()

  private val okHttpClient: OkHttpClient by lazy {
    val logging =
      HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BASIC
      }
    OkHttpClient.Builder()
      .connectTimeout(15, TimeUnit.SECONDS)
      .readTimeout(20, TimeUnit.SECONDS)
      .addInterceptor { chain ->
        val request =
          chain
            .request()
            .newBuilder()
            .header("User-Agent", "android:com.aistudio.readpure:v1.0 (by /u/anonymous_reader)")
            .header("Accept", "application/json")
            .build()
        chain.proceed(request)
      }
      .addInterceptor(logging)
      .build()
  }

  private val redditApi: RedditWebApi by lazy {
    Retrofit.Builder()
      .baseUrl("https://www.reddit.com/")
      .client(okHttpClient)
      .build()
      .create(RedditWebApi::class.java)
  }

  private val archiveApi: ArchiveMirrorApi by lazy {
    Retrofit.Builder()
      .baseUrl("https://arctic-shift.photon-reddit.com/")
      .client(okHttpClient)
      .build()
      .create(ArchiveMirrorApi::class.java)
  }

  suspend fun completeWebViewLogin(
    cookieHeader: String,
    redditSession: String?,
    tokenV2: String?,
  ): String? =
    withContext(Dispatchers.IO) {
      prefs.saveSessionCookies(cookieHeader, redditSession, tokenV2)
      cacheStore.clearAllCache()
      val response = redditApi.getMe(cookie = cookieHeader)
      if (response.isSuccessful) {
        val body = response.body()?.string().orEmpty()
        val parsed = RedditJsonParser.parseMeResponse(body)
        if (parsed.account != null) {
          prefs.saveAccountAndModhash(parsed.account, parsed.modhash)
          return@withContext parsed.account.username
        }
      }
      null
    }

  suspend fun refreshAccountProfile(): Boolean =
    withContext(Dispatchers.IO) {
      val cookie = prefs.getCurrentAuthSession().cookieHeader ?: return@withContext false
      val response = redditApi.getMe(cookie = cookie)
      if (response.isSuccessful) {
        val parsed = RedditJsonParser.parseMeResponse(response.body()?.string().orEmpty())
        if (parsed.account != null) {
          prefs.saveAccountAndModhash(parsed.account, parsed.modhash)
          return@withContext true
        }
      }
      false
    }

  suspend fun setBrowseWithoutAccount(enabled: Boolean) {
    prefs.setBrowseWithoutAccount(enabled)
  }

  suspend fun signOut() {
    prefs.clearAuthSession()
    cacheStore.clearAllCache()
    withContext(Dispatchers.Main) {
      runCatching {
        CookieManager.getInstance().removeAllCookies(null)
        CookieManager.getInstance().flush()
      }
    }
  }

  suspend fun loadFeed(
    subreddit: String,
    sort: FeedSort,
    timeframe: TopTimeframe,
    after: String? = null,
    forceRefresh: Boolean = false,
  ): FeedLoadResult =
    withContext(Dispatchers.IO) {
      val normalizedSub = subreddit.removePrefix("r/").trim()
      val tParam = if (sort == FeedSort.TOP) timeframe.apiValue else null
      val session = prefs.getCurrentAuthSession()
      val cookie = session.cookieHeader.takeIf { session.isSignedIn }
      val cacheKey = "feed:$normalizedSub:${sort.apiPath}:${tParam.orEmpty()}:${after.orEmpty()}:${cookie != null}"

      if (!forceRefresh) {
        val fresh = cacheStore.getFresh(cacheKey)
        if (fresh != null) {
          val parsed =
            if (fresh.sourceLabel == "Archive Mirror") RedditJsonParser.parseArchivePosts(fresh.payload)
            else RedditJsonParser.parseListing(fresh.payload)
          return@withContext filterParsedListing(parsed, fromCache = true, sourceLabel = "${fresh.sourceLabel} (Cached)")
        }
      }

      if (isRateLimited()) {
        val stale = cacheStore.getStaleFallback(cacheKey)
        if (stale != null) {
          val parsed =
            if (stale.sourceLabel == "Archive Mirror") RedditJsonParser.parseArchivePosts(stale.payload)
            else RedditJsonParser.parseListing(stale.payload)
          return@withContext filterParsedListing(parsed, fromCache = true, sourceLabel = "Cached (Rate-Limit Pause)")
        }
        return@withContext fetchFeedFromArchiveFallback(normalizedSub, cacheKey)
      }

      val responseResult =
        runCatching {
          if (normalizedSub.equals("home", ignoreCase = true)) {
            if (cookie != null && sort == FeedSort.BEST) {
              redditApi.getDefaultHomeListing(cookie = cookie, after = after)
            } else if (cookie != null) {
              redditApi.getHomeListing(cookie = cookie, sort = sort.apiPath, timeframe = tParam, after = after)
            } else {
              val publicSort = if (sort == FeedSort.BEST) FeedSort.HOT.apiPath else sort.apiPath
              redditApi.getSubredditListing(cookie = null, subreddit = "popular", sort = publicSort, timeframe = tParam, after = after)
            }
          } else {
            val publicSort = if (cookie == null && sort == FeedSort.BEST) FeedSort.HOT.apiPath else sort.apiPath
            redditApi.getSubredditListing(
              cookie = cookie,
              subreddit = normalizedSub,
              sort = publicSort,
              timeframe = tParam,
              after = after,
            )
          }
        }

      val response = responseResult.getOrNull()
      if (response != null && response.isSuccessful) {
        val body = response.body()?.string().orEmpty()
        if (body.isNotBlank()) {
          cacheStore.put(cacheKey, body, sourceLabel = "Reddit")
          return@withContext filterParsedListing(
            RedditJsonParser.parseListing(body),
            fromCache = false,
            sourceLabel = if (cookie != null) "Reddit (Logged In)" else "Reddit Public",
          )
        }
      }

      handlePotentialRateLimit(response)

      // 403 / 429 / network fallback: try archive mirrors first, then stale cache
      val archiveResult = runCatching { fetchFeedFromArchiveFallback(normalizedSub, cacheKey) }.getOrNull()
      if (archiveResult != null && archiveResult.posts.isNotEmpty()) {
        return@withContext archiveResult
      }

      val stale = cacheStore.getStaleFallback(cacheKey)
      if (stale != null) {
        val parsed =
          if (stale.sourceLabel == "Archive Mirror") RedditJsonParser.parseArchivePosts(stale.payload)
          else RedditJsonParser.parseListing(stale.payload)
        return@withContext filterParsedListing(parsed, fromCache = true, sourceLabel = "Cached Fallback")
      }

      if (response?.code() == 429) {
        throw RateLimitException(remainingCooldownSeconds())
      }
      throw responseResult.exceptionOrNull()
        ?: IllegalStateException("Reddit returned HTTP ${response?.code() ?: "error"}")
    }

  suspend fun loadPostDetail(
    subreddit: String,
    postId: String,
    fallbackPost: RedditPost?,
    forceRefresh: Boolean = false,
  ): PostDetailResult =
    withContext(Dispatchers.IO) {
      val cleanSub = subreddit.removePrefix("r/").trim()
      val session = prefs.getCurrentAuthSession()
      val cookie = session.cookieHeader.takeIf { session.isSignedIn }
      val cacheKey = "comments:$cleanSub:$postId"

      if (!forceRefresh) {
        val fresh = cacheStore.getFresh(cacheKey)
        if (fresh != null) {
          if (fresh.sourceLabel == "Archive Mirror" && fallbackPost != null) {
            val comments = RedditJsonParser.parseArcticShiftComments(fresh.payload)
            return@withContext PostDetailResult(
              post = fallbackPost,
              comments = comments,
              fromCache = true,
              sourceLabel = "Archive Mirror (Cached)",
            )
          }
          val (rawPost, comments) = RedditJsonParser.parsePostAndComments(fresh.payload)
          val post = rawPost?.let { sanitizePostForDetail(it) } ?: fallbackPost
          if (post != null) {
            return@withContext PostDetailResult(
              post = post,
              comments = comments,
              fromCache = true,
              sourceLabel = "Reddit (Cached)",
            )
          }
        }
      }

      if (!isRateLimited()) {
        val resp =
          runCatching { redditApi.getPostComments(cookie = cookie, subreddit = cleanSub, postId = postId) }
            .getOrNull()
        if (resp != null && resp.isSuccessful) {
          val body = resp.body()?.string().orEmpty()
          if (body.isNotBlank()) {
            cacheStore.put(cacheKey, body, sourceLabel = "Reddit")
            val (rawPost, comments) = RedditJsonParser.parsePostAndComments(body)
            val post = rawPost?.let { sanitizePostForDetail(it) } ?: fallbackPost
              ?: throw IllegalStateException("Post not found")
            return@withContext PostDetailResult(
              post = post,
              comments = comments,
              fromCache = false,
              sourceLabel = "Reddit",
            )
          }
        }
        handlePotentialRateLimit(resp)
      }

      // Fallback to Arctic Shift comment tree
      val mirrorResp = runCatching { archiveApi.getArcticShiftComments(linkId = postId) }.getOrNull()
      if (mirrorResp != null && mirrorResp.isSuccessful && fallbackPost != null) {
        val body = mirrorResp.body()?.string().orEmpty()
        if (body.isNotBlank()) {
          cacheStore.put(cacheKey, body, sourceLabel = "Archive Mirror")
          val comments = RedditJsonParser.parseArcticShiftComments(body)
          return@withContext PostDetailResult(
            post = fallbackPost,
            comments = comments,
            fromCache = false,
            sourceLabel = "Archive Mirror",
          )
        }
      }

      val stale = cacheStore.getStaleFallback(cacheKey)
      if (stale != null) {
        val (rawPost, comments) = RedditJsonParser.parsePostAndComments(stale.payload)
        val post = rawPost?.let { sanitizePostForDetail(it) } ?: fallbackPost
        if (post != null) {
          return@withContext PostDetailResult(post = post, comments = comments, fromCache = true, sourceLabel = "Cached Fallback")
        }
      }

      if (fallbackPost != null) {
        return@withContext PostDetailResult(post = fallbackPost, comments = emptyList(), fromCache = false, sourceLabel = "Offline")
      }
      throw IllegalStateException("Could not load thread.")
    }

  suspend fun searchPosts(query: String, forceRefresh: Boolean = false): FeedLoadResult =
    withContext(Dispatchers.IO) {
      val cleanQuery = query.trim()
      val session = prefs.getCurrentAuthSession()
      val cookie = session.cookieHeader.takeIf { session.isSignedIn }
      val cacheKey = "search_posts:$cleanQuery"

      if (!forceRefresh) {
        val fresh = cacheStore.getFresh(cacheKey)
        if (fresh != null) {
          val parsed =
            if (fresh.sourceLabel == "Archive Mirror") RedditJsonParser.parseArchivePosts(fresh.payload)
            else RedditJsonParser.parseListing(fresh.payload)
          return@withContext filterParsedListing(parsed, fromCache = true, sourceLabel = "${fresh.sourceLabel} (Cached)")
        }
      }

      if (!isRateLimited()) {
        val resp = runCatching { redditApi.searchPosts(cookie = cookie, query = cleanQuery) }.getOrNull()
        if (resp != null && resp.isSuccessful) {
          val body = resp.body()?.string().orEmpty()
          if (body.isNotBlank()) {
            cacheStore.put(cacheKey, body, sourceLabel = "Reddit")
            return@withContext filterParsedListing(RedditJsonParser.parseListing(body), fromCache = false, sourceLabel = "Reddit")
          }
        }
        handlePotentialRateLimit(resp)
      }

      // Mirror fallback for search
      val mirrorResp =
        runCatching { archiveApi.getArcticShiftSubredditPosts(titleQuery = cleanQuery) }.getOrNull()
          ?: runCatching { archiveApi.getPullPushPosts(query = cleanQuery) }.getOrNull()
      if (mirrorResp != null && mirrorResp.isSuccessful) {
        val body = mirrorResp.body()?.string().orEmpty()
        if (body.isNotBlank()) {
          cacheStore.put(cacheKey, body, sourceLabel = "Archive Mirror")
          return@withContext filterParsedListing(RedditJsonParser.parseArchivePosts(body), fromCache = false, sourceLabel = "Archive Mirror")
        }
      }

      FeedLoadResult(emptyList(), null, emptyList(), 0)
    }

  suspend fun searchSubreddits(query: String): List<RedditSubreddit> =
    withContext(Dispatchers.IO) {
      val cacheKey = "search_subs:${query.trim().lowercase()}"
      cacheStore.getFresh(cacheKey)?.let {
        return@withContext RedditJsonParser.parseSubreddits(it.payload)
      }
      if (isRateLimited()) return@withContext emptyList()
      val cookie = prefs.getCurrentAuthSession().let { if (it.isSignedIn) it.cookieHeader else null }
      val resp = runCatching { redditApi.searchSubreddits(cookie, query) }.getOrNull()
      if (resp != null && resp.isSuccessful) {
        val body = resp.body()?.string().orEmpty()
        if (body.isNotBlank()) {
          cacheStore.put(cacheKey, body, "Reddit")
          return@withContext RedditJsonParser.parseSubreddits(body)
        }
      }
      handlePotentialRateLimit(resp)
      emptyList()
    }

  suspend fun getPopularSubreddits(): List<RedditSubreddit> =
    withContext(Dispatchers.IO) {
      val cacheKey = "popular_subs"
      cacheStore.getFresh(cacheKey)?.let {
        return@withContext RedditJsonParser.parseSubreddits(it.payload)
      }
      if (isRateLimited()) return@withContext emptyList()
      val cookie = prefs.getCurrentAuthSession().let { if (it.isSignedIn) it.cookieHeader else null }
      val resp = runCatching { redditApi.getPopularSubreddits(cookie) }.getOrNull()
      if (resp != null && resp.isSuccessful) {
        val body = resp.body()?.string().orEmpty()
        if (body.isNotBlank()) {
          cacheStore.put(cacheKey, body, "Reddit")
          return@withContext RedditJsonParser.parseSubreddits(body)
        }
      }
      handlePotentialRateLimit(resp)
      emptyList()
    }

  suspend fun getMySubscriptions(): List<RedditSubreddit> =
    withContext(Dispatchers.IO) {
      val session = prefs.getCurrentAuthSession()
      val cookie = session.cookieHeader.takeIf { session.isSignedIn } ?: return@withContext emptyList()
      val resp = runCatching { redditApi.getMySubscriptions(cookie) }.getOrNull()
      if (resp != null && resp.isSuccessful) {
        return@withContext RedditJsonParser.parseSubreddits(resp.body()?.string().orEmpty())
      }
      emptyList()
    }

  suspend fun getSavedPosts(username: String): FeedLoadResult =
    withContext(Dispatchers.IO) {
      val session = prefs.getCurrentAuthSession()
      val cookie = session.cookieHeader.takeIf { session.isSignedIn }
        ?: throw IllegalStateException("Log in to Reddit to view account saved posts.")
      val resp = redditApi.getSavedPosts(cookie, username)
      if (!resp.isSuccessful) {
        handlePotentialRateLimit(resp)
        throw IllegalStateException("Could not load account saved posts (${resp.code()}).")
      }
      val body = resp.body()?.string().orEmpty()
      filterParsedListing(RedditJsonParser.parseListing(body), fromCache = false, sourceLabel = "Reddit Account")
    }

  suspend fun getLocalBookmarks(): List<RedditPost> = cacheStore.getLocalBookmarks()

  suspend fun toggleLocalBookmark(post: RedditPost): List<RedditPost> =
    cacheStore.toggleLocalBookmark(post)

  suspend fun vote(fullname: String, direction: Int): Boolean =
    withContext(Dispatchers.IO) {
      val session = prefs.getCurrentAuthSession()
      val cookie = session.cookieHeader.takeIf { session.isSignedIn } ?: return@withContext false
      val modhash = ensureModhash(cookie, session.modhash) ?: return@withContext false
      val resp = redditApi.vote(cookie, modhash, fullname, direction)
      resp.isSuccessful
    }

  suspend fun setSaved(fullname: String, save: Boolean): Boolean =
    withContext(Dispatchers.IO) {
      val session = prefs.getCurrentAuthSession()
      val cookie = session.cookieHeader.takeIf { session.isSignedIn } ?: return@withContext false
      val modhash = ensureModhash(cookie, session.modhash) ?: return@withContext false
      val resp = if (save) redditApi.savePost(cookie, modhash, fullname) else redditApi.unsavePost(cookie, modhash, fullname)
      resp.isSuccessful
    }

  suspend fun setSubscribed(subredditName: String, subscribe: Boolean): Boolean =
    withContext(Dispatchers.IO) {
      val session = prefs.getCurrentAuthSession()
      val cookie = session.cookieHeader.takeIf { session.isSignedIn } ?: return@withContext false
      val modhash = ensureModhash(cookie, session.modhash) ?: return@withContext false
      val resp = redditApi.subscribe(cookie, modhash, if (subscribe) "sub" else "unsub", subredditName)
      resp.isSuccessful
    }

  suspend fun submitComment(parentFullname: String, text: String): Boolean =
    withContext(Dispatchers.IO) {
      val session = prefs.getCurrentAuthSession()
      val cookie = session.cookieHeader.takeIf { session.isSignedIn } ?: return@withContext false
      val modhash = ensureModhash(cookie, session.modhash) ?: return@withContext false
      val resp = redditApi.submitComment(cookie, modhash, parentFullname, text)
      resp.isSuccessful
    }

  private suspend fun ensureModhash(cookie: String, existing: String?): String? {
    if (!existing.isNullOrBlank()) return existing
    val resp = runCatching { redditApi.getMe(cookie) }.getOrNull() ?: return null
    if (!resp.isSuccessful) return null
    val parsed = RedditJsonParser.parseMeResponse(resp.body()?.string().orEmpty())
    if (parsed.account != null) {
      prefs.saveAccountAndModhash(parsed.account, parsed.modhash)
    }
    return parsed.modhash
  }

  private suspend fun fetchFeedFromArchiveFallback(
    subreddit: String,
    cacheKey: String,
  ): FeedLoadResult {
    val targetSub =
      if (subreddit.equals("home", ignoreCase = true) || subreddit.equals("popular", ignoreCase = true) || subreddit.equals("all", ignoreCase = true)) {
        null
      } else {
        subreddit
      }
    val arcticResp = runCatching { archiveApi.getArcticShiftSubredditPosts(subreddit = targetSub) }.getOrNull()
    if (arcticResp != null && arcticResp.isSuccessful) {
      val body = arcticResp.body()?.string().orEmpty()
      if (body.isNotBlank()) {
        cacheStore.put(cacheKey, body, sourceLabel = "Archive Mirror")
        return filterParsedListing(
          RedditJsonParser.parseArchivePosts(body),
          fromCache = false,
          sourceLabel = "Archive Mirror",
        )
      }
    }

    val pullPushResp = runCatching { archiveApi.getPullPushPosts(subreddit = targetSub) }.getOrNull()
    if (pullPushResp != null && pullPushResp.isSuccessful) {
      val body = pullPushResp.body()?.string().orEmpty()
      if (body.isNotBlank()) {
        cacheStore.put(cacheKey, body, sourceLabel = "Archive Mirror")
        return filterParsedListing(
          RedditJsonParser.parseArchivePosts(body),
          fromCache = false,
          sourceLabel = "Archive Mirror",
        )
      }
    }

    return FeedLoadResult(emptyList(), null, emptyList(), 0, sourceLabel = "Archive Mirror")
  }

  private suspend fun filterParsedListing(
    parsed: ParsedListing,
    fromCache: Boolean,
    sourceLabel: String,
  ): FeedLoadResult {
    val rules = prefs.getCurrentAdBlockRules()
    val localBookmarks = cacheStore.getLocalBookmarks().mapTo(HashSet()) { it.id }
    val allowedPosts = mutableListOf<RedditPost>()
    val blockedLogs = mutableListOf<BlockedItemLog>()
    var trackersStripped = 0

    for (raw in parsed.rawPosts) {
      when (val decision = AdBlockerEngine.evaluatePost(raw, rules)) {
        is FilterDecision.Allow -> {
          val p =
            if (decision.post.id in localBookmarks) decision.post.copy(isSaved = true)
            else decision.post
          allowedPosts.add(p)
          trackersStripped += p.strippedTrackerCount
        }
        is FilterDecision.Block -> {
          blockedLogs.add(decision.log)
        }
      }
    }

    if (!fromCache) {
      prefs.recordBlockedStats(blockedLogs.size, trackersStripped)
    }

    return FeedLoadResult(
      posts = allowedPosts,
      afterCursor = parsed.afterCursor,
      blockedItems = blockedLogs,
      trackersStripped = trackersStripped,
      fromCache = fromCache,
      sourceLabel = sourceLabel,
    )
  }

  private suspend fun sanitizePostForDetail(raw: RawRedditPost): RedditPost {
    val rules = prefs.getCurrentAdBlockRules()
    val localBookmarks = cacheStore.getLocalBookmarks().mapTo(HashSet()) { it.id }
    val base =
      when (val decision = AdBlockerEngine.evaluatePost(raw, rules)) {
        is FilterDecision.Allow -> decision.post
        is FilterDecision.Block -> {
          val clean = AdBlockerEngine.sanitizeUrl(raw.url)
          RedditPost(
            id = raw.id,
            fullname = raw.fullname,
            title = raw.title,
            author = raw.author,
            subreddit = raw.subreddit,
            subredditPrefixed = raw.subredditPrefixed,
            score = raw.score,
            numComments = raw.numComments,
            createdUtc = raw.createdUtc,
            selftext = raw.selftext,
            url = raw.url,
            cleanUrl = clean.cleanUrl,
            strippedTrackerCount = clean.strippedCount,
            domain = raw.domain,
            permalink = raw.permalink,
            thumbnailUrl = raw.thumbnailUrl,
            previewImageUrl = raw.previewImageUrl,
            flairText = raw.flairText,
            isSelf = raw.isSelf,
            isVideo = raw.isVideo,
            isNsfw = raw.isNsfw,
            isStickied = raw.isStickied,
            isSaved = raw.isSaved,
            userVote = raw.userVote,
          )
        }
      }
    return if (base.id in localBookmarks) base.copy(isSaved = true) else base
  }

  private fun isRateLimited(): Boolean = System.currentTimeMillis() < _rateLimitUntilMillis.value

  private fun remainingCooldownSeconds(): Int =
    ((_rateLimitUntilMillis.value - System.currentTimeMillis()) / 1000L)
      .coerceAtLeast(1L)
      .toInt()

  private fun handlePotentialRateLimit(response: Response<ResponseBody>?) {
    if (response?.code() == 429) {
      val retryAfterHeader = response.headers()["Retry-After"]?.toLongOrNull()
      val waitSec = (retryAfterHeader ?: 60L).coerceIn(15L, 300L)
      _rateLimitUntilMillis.value = System.currentTimeMillis() + waitSec * 1000L
    }
  }
}
