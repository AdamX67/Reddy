package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AdBlockRuleConfig
import com.example.data.model.CornerStyle
import com.example.data.model.FeedDensity
import com.example.data.model.FontScalePreset
import com.example.data.model.PaletteStyle
import com.example.data.model.RedditAccount
import com.example.data.model.ThemeCustomization
import com.example.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "readpure_prefs")

data class AuthSession(
  val cookieHeader: String? = null,
  val redditSession: String? = null,
  val tokenV2: String? = null,
  val modhash: String? = null,
  val browseWithoutAccount: Boolean = false,
  val account: RedditAccount? = null,
) {
  val isSignedIn: Boolean
    get() = !cookieHeader.isNullOrBlank() && (!redditSession.isNullOrBlank() || !tokenV2.isNullOrBlank())
}

data class LifetimeShieldStats(
  val totalAdsBlocked: Long = 0L,
  val totalTrackersStripped: Long = 0L,
)

class PreferencesStore(private val context: Context) {

  private object Keys {
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val PALETTE_STYLE = stringPreferencesKey("palette_style")
    val FEED_DENSITY = stringPreferencesKey("feed_density")
    val CORNER_STYLE = stringPreferencesKey("corner_style")
    val FONT_SCALE = stringPreferencesKey("font_scale")

    val BLOCK_SPONSORED = booleanPreferencesKey("block_sponsored")
    val BLOCK_AD_DOMAINS = booleanPreferencesKey("block_ad_domains")
    val STRIP_TRACKERS = booleanPreferencesKey("strip_trackers")
    val BLOCK_AUTOMOD = booleanPreferencesKey("block_automod")
    val MUTED_KEYWORDS = stringSetPreferencesKey("muted_keywords")
    val MUTED_DOMAINS = stringSetPreferencesKey("muted_domains")

    val TOTAL_ADS_BLOCKED = longPreferencesKey("total_ads_blocked")
    val TOTAL_TRACKERS_STRIPPED = longPreferencesKey("total_trackers_stripped")

    val PINNED_SUBREDDITS = stringSetPreferencesKey("pinned_subreddits")

    val SESSION_COOKIE_HEADER = stringPreferencesKey("session_cookie_header")
    val REDDIT_SESSION = stringPreferencesKey("reddit_session_cookie")
    val TOKEN_V2 = stringPreferencesKey("token_v2_cookie")
    val MODHASH = stringPreferencesKey("reddit_modhash")
    val BROWSE_WITHOUT_ACCOUNT = booleanPreferencesKey("browse_without_account")
    val ACCOUNT_USERNAME = stringPreferencesKey("account_username")
    val ACCOUNT_TOTAL_KARMA = intPreferencesKey("account_total_karma")
    val ACCOUNT_LINK_KARMA = intPreferencesKey("account_link_karma")
    val ACCOUNT_COMMENT_KARMA = intPreferencesKey("account_comment_karma")
    val ACCOUNT_ICON_URL = stringPreferencesKey("account_icon_url")
  }

  val themeCustomization: Flow<ThemeCustomization> =
    context.dataStore.data.map { prefs ->
      ThemeCustomization(
        themeMode =
          prefs[Keys.THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
            ?: ThemeMode.SYSTEM,
        paletteStyle =
          prefs[Keys.PALETTE_STYLE]?.let { runCatching { PaletteStyle.valueOf(it) }.getOrNull() }
            ?: PaletteStyle.TERRACOTTA,
        feedDensity =
          prefs[Keys.FEED_DENSITY]?.let { runCatching { FeedDensity.valueOf(it) }.getOrNull() }
            ?: FeedDensity.COZY,
        cornerStyle =
          prefs[Keys.CORNER_STYLE]?.let { runCatching { CornerStyle.valueOf(it) }.getOrNull() }
            ?: CornerStyle.BALANCED,
        fontScale =
          prefs[Keys.FONT_SCALE]?.let { runCatching { FontScalePreset.valueOf(it) }.getOrNull() }
            ?: FontScalePreset.DEFAULT,
      )
    }

  val adBlockRules: Flow<AdBlockRuleConfig> =
    context.dataStore.data.map { prefs ->
      AdBlockRuleConfig(
        blockSponsoredPosts = prefs[Keys.BLOCK_SPONSORED] ?: true,
        blockAdDomains = prefs[Keys.BLOCK_AD_DOMAINS] ?: true,
        stripTrackingParams = prefs[Keys.STRIP_TRACKERS] ?: true,
        blockAutoModerator = prefs[Keys.BLOCK_AUTOMOD] ?: false,
        mutedKeywords = prefs[Keys.MUTED_KEYWORDS]?.sorted() ?: emptyList(),
        mutedDomains = prefs[Keys.MUTED_DOMAINS]?.sorted() ?: emptyList(),
      )
    }

  val shieldStats: Flow<LifetimeShieldStats> =
    context.dataStore.data.map { prefs ->
      LifetimeShieldStats(
        totalAdsBlocked = prefs[Keys.TOTAL_ADS_BLOCKED] ?: 0L,
        totalTrackersStripped = prefs[Keys.TOTAL_TRACKERS_STRIPPED] ?: 0L,
      )
    }

  val pinnedSubreddits: Flow<List<String>> =
    context.dataStore.data.map { prefs ->
      val saved = prefs[Keys.PINNED_SUBREDDITS]
      if (saved.isNullOrEmpty()) {
        listOf("popular", "all", "androiddev", "design", "technology", "science", "askreddit")
      } else {
        saved.sorted()
      }
    }

  val authSession: Flow<AuthSession> =
    context.dataStore.data.map { prefs ->
      val username = prefs[Keys.ACCOUNT_USERNAME]
      val account =
        if (!username.isNullOrBlank()) {
          RedditAccount(
            username = username,
            totalKarma = prefs[Keys.ACCOUNT_TOTAL_KARMA] ?: 0,
            linkKarma = prefs[Keys.ACCOUNT_LINK_KARMA] ?: 0,
            commentKarma = prefs[Keys.ACCOUNT_COMMENT_KARMA] ?: 0,
            iconUrl = prefs[Keys.ACCOUNT_ICON_URL]?.takeIf { it.isNotBlank() },
            createdUtc = 0L,
          )
        } else null

      AuthSession(
        cookieHeader = prefs[Keys.SESSION_COOKIE_HEADER],
        redditSession = prefs[Keys.REDDIT_SESSION],
        tokenV2 = prefs[Keys.TOKEN_V2],
        modhash = prefs[Keys.MODHASH],
        browseWithoutAccount = prefs[Keys.BROWSE_WITHOUT_ACCOUNT] ?: false,
        account = account,
      )
    }

  suspend fun getCurrentAuthSession(): AuthSession = authSession.first()

  suspend fun getCurrentAdBlockRules(): AdBlockRuleConfig = adBlockRules.first()

  suspend fun updateThemeCustomization(update: (ThemeCustomization) -> ThemeCustomization) {
    val current = themeCustomization.first()
    val next = update(current)
    context.dataStore.edit { prefs ->
      prefs[Keys.THEME_MODE] = next.themeMode.name
      prefs[Keys.PALETTE_STYLE] = next.paletteStyle.name
      prefs[Keys.FEED_DENSITY] = next.feedDensity.name
      prefs[Keys.CORNER_STYLE] = next.cornerStyle.name
      prefs[Keys.FONT_SCALE] = next.fontScale.name
    }
  }

  suspend fun updateAdBlockRules(update: (AdBlockRuleConfig) -> AdBlockRuleConfig) {
    val current = adBlockRules.first()
    val next = update(current)
    context.dataStore.edit { prefs ->
      prefs[Keys.BLOCK_SPONSORED] = next.blockSponsoredPosts
      prefs[Keys.BLOCK_AD_DOMAINS] = next.blockAdDomains
      prefs[Keys.STRIP_TRACKERS] = next.stripTrackingParams
      prefs[Keys.BLOCK_AUTOMOD] = next.blockAutoModerator
      prefs[Keys.MUTED_KEYWORDS] = next.mutedKeywords.toSet()
      prefs[Keys.MUTED_DOMAINS] = next.mutedDomains.toSet()
    }
  }

  suspend fun recordBlockedStats(adsBlockedDelta: Int, trackersStrippedDelta: Int) {
    if (adsBlockedDelta <= 0 && trackersStrippedDelta <= 0) return
    context.dataStore.edit { prefs ->
      prefs[Keys.TOTAL_ADS_BLOCKED] = (prefs[Keys.TOTAL_ADS_BLOCKED] ?: 0L) + adsBlockedDelta
      prefs[Keys.TOTAL_TRACKERS_STRIPPED] =
        (prefs[Keys.TOTAL_TRACKERS_STRIPPED] ?: 0L) + trackersStrippedDelta
    }
  }

  suspend fun togglePinnedSubreddit(subreddit: String) {
    val clean = subreddit.removePrefix("r/").trim().lowercase()
    if (clean.isBlank()) return
    context.dataStore.edit { prefs ->
      val current =
        prefs[Keys.PINNED_SUBREDDITS]
          ?: setOf("popular", "all", "androiddev", "design", "technology", "science", "askreddit")
      prefs[Keys.PINNED_SUBREDDITS] =
        if (clean in current) current - clean else current + clean
    }
  }

  suspend fun saveSessionCookies(
    cookieHeader: String,
    redditSession: String?,
    tokenV2: String?,
  ) {
    context.dataStore.edit { prefs ->
      prefs[Keys.SESSION_COOKIE_HEADER] = cookieHeader
      if (!redditSession.isNullOrBlank()) prefs[Keys.REDDIT_SESSION] = redditSession
      if (!tokenV2.isNullOrBlank()) prefs[Keys.TOKEN_V2] = tokenV2
      prefs[Keys.BROWSE_WITHOUT_ACCOUNT] = false
    }
  }

  suspend fun saveAccountAndModhash(account: RedditAccount, modhash: String?) {
    context.dataStore.edit { prefs ->
      prefs[Keys.ACCOUNT_USERNAME] = account.username
      prefs[Keys.ACCOUNT_TOTAL_KARMA] = account.totalKarma
      prefs[Keys.ACCOUNT_LINK_KARMA] = account.linkKarma
      prefs[Keys.ACCOUNT_COMMENT_KARMA] = account.commentKarma
      prefs[Keys.ACCOUNT_ICON_URL] = account.iconUrl.orEmpty()
      if (!modhash.isNullOrBlank()) {
        prefs[Keys.MODHASH] = modhash
      }
    }
  }

  suspend fun setBrowseWithoutAccount(enabled: Boolean) {
    context.dataStore.edit { prefs ->
      prefs[Keys.BROWSE_WITHOUT_ACCOUNT] = enabled
    }
  }

  suspend fun clearAuthSession() {
    context.dataStore.edit { prefs ->
      prefs.remove(Keys.SESSION_COOKIE_HEADER)
      prefs.remove(Keys.REDDIT_SESSION)
      prefs.remove(Keys.TOKEN_V2)
      prefs.remove(Keys.MODHASH)
      prefs.remove(Keys.ACCOUNT_USERNAME)
      prefs.remove(Keys.ACCOUNT_TOTAL_KARMA)
      prefs.remove(Keys.ACCOUNT_LINK_KARMA)
      prefs.remove(Keys.ACCOUNT_COMMENT_KARMA)
      prefs.remove(Keys.ACCOUNT_ICON_URL)
    }
  }
}
