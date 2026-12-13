package com.example.data.filter

import com.example.data.model.AdBlockRuleConfig
import com.example.data.model.BlockReason
import com.example.data.model.BlockedItemLog
import com.example.data.model.RedditPost
import java.net.URI

data class RawRedditPost(
  val id: String,
  val fullname: String,
  val title: String,
  val author: String,
  val subreddit: String,
  val subredditPrefixed: String,
  val subredditType: String?,
  val score: Int,
  val numComments: Int,
  val createdUtc: Long,
  val selftext: String,
  val url: String,
  val domain: String,
  val permalink: String,
  val thumbnailUrl: String?,
  val previewImageUrl: String?,
  val flairText: String?,
  val isSelf: Boolean,
  val isVideo: Boolean,
  val isNsfw: Boolean,
  val isStickied: Boolean,
  val isSaved: Boolean,
  val userVote: Int,
  val isSponsored: Boolean,
  val promoted: Boolean,
  val isCreatedFromAdsUi: Boolean = false,
  val promotedBy: String?,
  val promotedUrl: String?,
  val adDistance: Int?,
  val hasAdPromotedUsers: Boolean,
  val distinguished: String?,
  val postHint: String?,
)

sealed interface FilterDecision {
  data class Allow(val post: RedditPost) : FilterDecision
  data class Block(val log: BlockedItemLog) : FilterDecision
}

data class CleanUrlResult(
  val cleanUrl: String,
  val strippedCount: Int,
)

object AdBlockerEngine {

  private val knownAdDomains =
    setOf(
      "doubleclick.net",
      "googlesyndication.com",
      "googleadservices.com",
      "adservice.google.com",
      "alb.reddit.com",
      "events.reddit.com",
      "out.reddit.com",
      "redditad.com",
      "taboola.com",
      "outbrain.com",
      "ads-twitter.com",
      "adnxs.com",
      "criteo.com",
      "amazon-adsystem.com",
    )

  private val trackingQueryKeys =
    setOf(
      "utm_source",
      "utm_medium",
      "utm_campaign",
      "utm_term",
      "utm_content",
      "utm_id",
      "rdt",
      "share_id",
      "ref",
      "ref_source",
      "fbclid",
      "gclid",
      "dclid",
      "msclkid",
      "mc_cid",
      "mc_eid",
      "igsh",
      "si",
    )

  fun evaluatePost(
    raw: RawRedditPost,
    rules: AdBlockRuleConfig,
    nowMillis: Long = System.currentTimeMillis(),
  ): FilterDecision {
    val blockReason = detectBlockReason(raw, rules)
    if (blockReason != null) {
      return FilterDecision.Block(
        BlockedItemLog(
          id = raw.id,
          titlePreview = raw.title.take(72),
          subreddit = raw.subredditPrefixed,
          domain = raw.domain.ifBlank { "reddit.com" },
          reason = blockReason,
          timestampMillis = nowMillis,
        )
      )
    }

    val urlResult =
      if (rules.stripTrackingParams) sanitizeUrl(raw.url)
      else CleanUrlResult(raw.url, 0)

    return FilterDecision.Allow(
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
        cleanUrl = urlResult.cleanUrl,
        strippedTrackerCount = urlResult.strippedCount,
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
    )
  }

  private fun detectBlockReason(raw: RawRedditPost, rules: AdBlockRuleConfig): BlockReason? {
    if (rules.blockSponsoredPosts) {
      if (raw.isSponsored || raw.isCreatedFromAdsUi) return BlockReason.SPONSORED_FLAG
      if (
        raw.promoted ||
          !raw.promotedBy.isNullOrBlank() ||
          !raw.promotedUrl.isNullOrBlank() ||
          raw.adDistance != null ||
          raw.hasAdPromotedUsers ||
          raw.postHint.equals("ad", ignoreCase = true) ||
          raw.subredditType.equals("promoted", ignoreCase = true)
      ) {
        return BlockReason.PROMOTED_TAG
      }
      if (
        raw.distinguished.equals("promoted", ignoreCase = true) ||
          raw.author.equals("u_promoted", ignoreCase = true)
      ) {
        return BlockReason.PROMOTED_DISTINGUISHED
      }
      val flair = raw.flairText?.lowercase().orEmpty()
      if (flair == "promoted" || flair == "sponsored" || flair.startsWith("promoted ")) {
        return BlockReason.PROMOTED_TAG
      }
    }

    val normalizedDomain = raw.domain.lowercase()
    if (rules.blockAdDomains && knownAdDomains.any { normalizedDomain == it || normalizedDomain.endsWith(".$it") }) {
      return BlockReason.AD_NETWORK_DOMAIN
    }

    if (rules.blockAutoModerator && raw.author.equals("AutoModerator", ignoreCase = true)) {
      return BlockReason.AUTOMODERATOR
    }

    if (rules.mutedDomains.any { muted ->
        val clean = muted.trim().lowercase()
        clean.isNotEmpty() && (normalizedDomain == clean || normalizedDomain.endsWith(".$clean"))
      }) {
      return BlockReason.MUTED_DOMAIN
    }

    val haystack = "${raw.title} ${raw.selftext}".lowercase()
    if (rules.mutedKeywords.any { kw ->
        val clean = kw.trim().lowercase()
        clean.isNotEmpty() && haystack.contains(clean)
      }) {
      return BlockReason.MUTED_KEYWORD
    }

    return null
  }

  fun sanitizeUrl(rawUrl: String): CleanUrlResult {
    if (rawUrl.isBlank() || !rawUrl.contains("?")) {
      return CleanUrlResult(rawUrl, 0)
    }
    return try {
      val uri = URI(rawUrl)
      val query = uri.rawQuery ?: return CleanUrlResult(rawUrl, 0)
      val pairs = query.split("&").filter { it.isNotBlank() }
      var stripped = 0
      val kept =
        pairs.filter { pair ->
          val key = pair.substringBefore("=").lowercase()
          val isTracker = key in trackingQueryKeys || key.startsWith("utm_")
          if (isTracker) stripped++
          !isTracker
        }
      if (stripped == 0) {
        CleanUrlResult(rawUrl, 0)
      } else {
        val newQuery = if (kept.isEmpty()) null else kept.joinToString("&")
        val rebuilt =
          URI(uri.scheme, uri.authority, uri.path, newQuery, uri.fragment).toASCIIString()
        CleanUrlResult(rebuilt, stripped)
      }
    } catch (_: Exception) {
      CleanUrlResult(rawUrl, 0)
    }
  }
}
