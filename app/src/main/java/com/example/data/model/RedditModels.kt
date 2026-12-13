package com.example.data.model

enum class FeedSort(val apiPath: String, val label: String) {
  HOT("hot", "Hot"),
  BEST("best", "Best"),
  NEW("new", "New"),
  TOP("top", "Top"),
  RISING("rising", "Rising"),
}

enum class TopTimeframe(val apiValue: String, val label: String) {
  DAY("day", "Today"),
  WEEK("week", "This Week"),
  MONTH("month", "This Month"),
  YEAR("year", "This Year"),
  ALL("all", "All Time"),
}

enum class BlockReason(val label: String) {
  SPONSORED_FLAG("Sponsored Listing"),
  PROMOTED_TAG("Promoted Post"),
  AD_NETWORK_DOMAIN("Ad Network Domain"),
  PROMOTED_DISTINGUISHED("Promoted Author"),
  MUTED_KEYWORD("Muted Keyword"),
  MUTED_DOMAIN("Muted Domain"),
  MUTED_SUBREDDIT("Muted Subreddit"),
  AUTOMODERATOR("AutoModerator"),
}

data class RedditPost(
  val id: String,
  val fullname: String,
  val title: String,
  val author: String,
  val subreddit: String,
  val subredditPrefixed: String,
  val score: Int,
  val numComments: Int,
  val createdUtc: Long,
  val selftext: String,
  val url: String,
  val cleanUrl: String,
  val strippedTrackerCount: Int,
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
  val userVote: Int, // 1 = upvoted, -1 = downvoted, 0 = none
)

data class RedditComment(
  val id: String,
  val fullname: String,
  val author: String,
  val body: String,
  val score: Int,
  val createdUtc: Long,
  val depth: Int,
  val isSubmitter: Boolean,
  val distinguished: String?,
  val userVote: Int,
  val replies: List<RedditComment>,
)

data class RedditSubreddit(
  val name: String,
  val prefixedName: String,
  val title: String,
  val description: String,
  val subscribers: Long,
  val iconUrl: String?,
  val isSubscribed: Boolean,
)

data class RedditAccount(
  val username: String,
  val totalKarma: Int,
  val linkKarma: Int,
  val commentKarma: Int,
  val iconUrl: String?,
  val createdUtc: Long,
)

data class AdBlockRuleConfig(
  val blockSponsoredPosts: Boolean = true,
  val blockAdDomains: Boolean = true,
  val stripTrackingParams: Boolean = true,
  val blockAutoModerator: Boolean = false,
  val mutedKeywords: List<String> = emptyList(),
  val mutedDomains: List<String> = emptyList(),
)

data class BlockedItemLog(
  val id: String,
  val titlePreview: String,
  val subreddit: String,
  val domain: String,
  val reason: BlockReason,
  val timestampMillis: Long,
)

data class FeedLoadResult(
  val posts: List<RedditPost>,
  val afterCursor: String?,
  val blockedItems: List<BlockedItemLog>,
  val trackersStripped: Int,
  val fromCache: Boolean = false,
  val sourceLabel: String = "Reddit",
)

data class PostDetailResult(
  val post: RedditPost,
  val comments: List<RedditComment>,
  val fromCache: Boolean = false,
  val sourceLabel: String = "Reddit",
)
