package com.example

import com.example.data.filter.AdBlockerEngine
import com.example.data.filter.FilterDecision
import com.example.data.filter.RawRedditPost
import com.example.data.model.AdBlockRuleConfig
import com.example.data.model.BlockReason
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AdBlockerEngineTest {

  private fun baseRawPost(
    id: String = "abc123",
    title: String = "Clean discussion post",
    domain: String = "self.androiddev",
    url: String = "https://www.reddit.com/r/androiddev/comments/abc123/",
    isSponsored: Boolean = false,
    promoted: Boolean = false,
    promotedBy: String? = null,
    adDistance: Int? = null,
    flairText: String? = null,
  ) =
    RawRedditPost(
      id = id,
      fullname = "t3_$id",
      title = title,
      author = "developer_user",
      subreddit = "androiddev",
      subredditPrefixed = "r/androiddev",
      subredditType = "public",
      score = 42,
      numComments = 7,
      createdUtc = 1700000000L,
      selftext = "Body text",
      url = url,
      domain = domain,
      permalink = "https://www.reddit.com/r/androiddev/comments/abc123/",
      thumbnailUrl = null,
      previewImageUrl = null,
      flairText = flairText,
      isSelf = true,
      isVideo = false,
      isNsfw = false,
      isStickied = false,
      isSaved = false,
      userVote = 0,
      isSponsored = isSponsored,
      promoted = promoted,
      promotedBy = promotedBy,
      promotedUrl = null,
      adDistance = adDistance,
      hasAdPromotedUsers = false,
      distinguished = null,
      postHint = null,
    )

  @Test
  fun blocksSponsoredAndPromotedPosts() {
    val rules = AdBlockRuleConfig()
    val sponsored = AdBlockerEngine.evaluatePost(baseRawPost(isSponsored = true), rules)
    assertTrue(sponsored is FilterDecision.Block)
    assertEquals(BlockReason.SPONSORED_FLAG, (sponsored as FilterDecision.Block).log.reason)

    val adsUi = AdBlockerEngine.evaluatePost(baseRawPost().copy(isCreatedFromAdsUi = true), rules)
    assertTrue(adsUi is FilterDecision.Block)
    assertEquals(BlockReason.SPONSORED_FLAG, (adsUi as FilterDecision.Block).log.reason)

    val promoted = AdBlockerEngine.evaluatePost(baseRawPost(promoted = true, adDistance = 4), rules)
    assertTrue(promoted is FilterDecision.Block)
    assertEquals(BlockReason.PROMOTED_TAG, (promoted as FilterDecision.Block).log.reason)
  }

  @Test
  fun blocksAdNetworkDomainsAndMutedKeywords() {
    val rules = AdBlockRuleConfig(mutedKeywords = listOf("crypto"))
    val adDomain = AdBlockerEngine.evaluatePost(baseRawPost(domain = "doubleclick.net"), rules)
    assertTrue(adDomain is FilterDecision.Block)
    assertEquals(BlockReason.AD_NETWORK_DOMAIN, (adDomain as FilterDecision.Block).log.reason)

    val muted = AdBlockerEngine.evaluatePost(baseRawPost(title = "Best Crypto Giveaway"), rules)
    assertTrue(muted is FilterDecision.Block)
    assertEquals(BlockReason.MUTED_KEYWORD, (muted as FilterDecision.Block).log.reason)
  }

  @Test
  fun stripsTrackingQueryParameters() {
    val dirty = "https://example.com/article?id=42&utm_source=reddit&rdt=999&share_id=xyz"
    val decision = AdBlockerEngine.evaluatePost(baseRawPost(url = dirty), AdBlockRuleConfig())
    assertTrue(decision is FilterDecision.Allow)
    val allowed = decision as FilterDecision.Allow
    assertEquals("https://example.com/article?id=42", allowed.post.cleanUrl)
    assertEquals(3, allowed.post.strippedTrackerCount)
  }
}
