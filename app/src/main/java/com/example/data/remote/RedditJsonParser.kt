package com.example.data.remote

import com.example.data.filter.RawRedditPost
import com.example.data.model.RedditAccount
import com.example.data.model.RedditComment
import com.example.data.model.RedditSubreddit
import org.json.JSONArray
import org.json.JSONObject

data class ParsedListing(
  val rawPosts: List<RawRedditPost>,
  val afterCursor: String?,
)

data class ParsedMeResponse(
  val account: RedditAccount?,
  val modhash: String?,
)

object RedditJsonParser {

  fun parseListing(jsonString: String): ParsedListing {
    val root = JSONObject(jsonString)
    val data = root.optJSONObject("data") ?: return ParsedListing(emptyList(), null)
    val after = data.optString("after").takeIf { it.isNotBlank() && it != "null" }
    val children = data.optJSONArray("children") ?: return ParsedListing(emptyList(), after)

    val posts = buildList {
      for (i in 0 until children.length()) {
        val child = children.optJSONObject(i) ?: continue
        if (child.optString("kind") != "t3") continue
        val item = child.optJSONObject("data") ?: continue
        add(parsePostObject(item))
      }
    }
    return ParsedListing(posts, after)
  }

  fun parseArchivePosts(jsonString: String): ParsedListing {
    val root = JSONObject(jsonString)
    val dataArray = root.optJSONArray("data") ?: return ParsedListing(emptyList(), null)
    val posts = buildList {
      for (i in 0 until dataArray.length()) {
        val item = dataArray.optJSONObject(i) ?: continue
        add(parsePostObject(item))
      }
    }
    return ParsedListing(posts, afterCursor = null)
  }

  fun parsePostAndComments(jsonString: String): Pair<RawRedditPost?, List<RedditComment>> {
    val array = JSONArray(jsonString)
    val postListing = array.optJSONObject(0)
    val postData =
      postListing
        ?.optJSONObject("data")
        ?.optJSONArray("children")
        ?.optJSONObject(0)
        ?.optJSONObject("data")
    val post = postData?.let { parsePostObject(it) }

    val commentListing = array.optJSONObject(1)
    val commentChildren =
      commentListing?.optJSONObject("data")?.optJSONArray("children") ?: JSONArray()
    val comments = parseCommentArray(commentChildren, depth = 0)
    return post to comments
  }

  fun parseArcticShiftComments(jsonString: String): List<RedditComment> {
    val root = JSONObject(jsonString)
    val dataArray = root.optJSONArray("data") ?: return emptyList()
    return parseCommentArray(dataArray, depth = 0)
  }

  fun parseSubreddits(jsonString: String): List<RedditSubreddit> {
    val root = JSONObject(jsonString)
    val children =
      root.optJSONObject("data")?.optJSONArray("children") ?: return emptyList()
    return buildList {
      for (i in 0 until children.length()) {
        val child = children.optJSONObject(i) ?: continue
        val item = child.optJSONObject("data") ?: continue
        val name = item.optString("display_name")
        if (name.isBlank()) continue
        val icon =
          unescapeUrl(item.optString("community_icon"))
            .ifBlank { unescapeUrl(item.optString("icon_img")) }
            .takeIf { it.startsWith("http") }
        add(
          RedditSubreddit(
            name = name,
            prefixedName = item.optString("display_name_prefixed").ifBlank { "r/$name" },
            title = cleanText(item.optString("title")),
            description = cleanText(item.optString("public_description")),
            subscribers = item.optLong("subscribers", 0L),
            iconUrl = icon,
            isSubscribed = item.optBoolean("user_is_subscriber", false),
          )
        )
      }
    }
  }

  fun parseMeResponse(jsonString: String): ParsedMeResponse {
    val root = JSONObject(jsonString)
    val data = root.optJSONObject("data") ?: return ParsedMeResponse(null, null)
    val username = data.optString("name")
    val modhash = data.optString("modhash").takeIf { it.isNotBlank() && it != "null" }
    if (username.isBlank()) {
      return ParsedMeResponse(null, modhash)
    }
    val icon =
      unescapeUrl(data.optString("snoovatar_img"))
        .ifBlank { unescapeUrl(data.optString("icon_img")) }
        .takeIf { it.startsWith("http") }
    val linkKarma = data.optInt("link_karma", 0)
    val commentKarma = data.optInt("comment_karma", 0)
    val totalKarma = data.optInt("total_karma", linkKarma + commentKarma)

    return ParsedMeResponse(
      account =
        RedditAccount(
          username = username,
          totalKarma = totalKarma,
          linkKarma = linkKarma,
          commentKarma = commentKarma,
          iconUrl = icon,
          createdUtc = data.optLong("created_utc", 0L),
        ),
      modhash = modhash,
    )
  }

  private fun parsePostObject(item: JSONObject): RawRedditPost {
    val id = item.optString("id")
    val likesRaw = if (item.isNull("likes")) null else item.optBoolean("likes")
    val userVote =
      when (likesRaw) {
        true -> 1
        false -> -1
        null -> 0
      }

    val rawThumb = item.optString("thumbnail")
    val thumbnail = if (rawThumb.startsWith("http")) unescapeUrl(rawThumb) else null

    val previewUrl = extractPreviewImage(item)
    val flair =
      item.optString("link_flair_text").takeIf { it.isNotBlank() && it != "null" }?.let(::cleanText)

    val permalinkPath = item.optString("permalink")
    val fullPermalink =
      when {
        permalinkPath.startsWith("http") -> permalinkPath
        permalinkPath.isNotBlank() -> "https://www.reddit.com$permalinkPath"
        else -> "https://www.reddit.com/r/${item.optString("subreddit")}/comments/$id/"
      }

    val subredditName = item.optString("subreddit")
    val domain =
      item.optString("domain").ifBlank { "self.$subredditName" }

    return RawRedditPost(
      id = id,
      fullname = item.optString("name").ifBlank { "t3_$id" },
      title = cleanText(item.optString("title")),
      author = item.optString("author").ifBlank { "[deleted]" },
      subreddit = subredditName,
      subredditPrefixed =
        item.optString("subreddit_name_prefixed").ifBlank { "r/$subredditName" },
      subredditType = item.optString("subreddit_type").takeIf { it.isNotBlank() && it != "null" },
      score = item.optInt("score", 0),
      numComments = item.optInt("num_comments", 0),
      createdUtc = item.optLong("created_utc", 0L),
      selftext = cleanText(item.optString("selftext")),
      url = unescapeUrl(item.optString("url").ifBlank { fullPermalink }),
      domain = domain,
      permalink = fullPermalink,
      thumbnailUrl = thumbnail,
      previewImageUrl = previewUrl,
      flairText = flair,
      isSelf = item.optBoolean("is_self", false),
      isVideo = item.optBoolean("is_video", false),
      isNsfw = item.optBoolean("over_18", false),
      isStickied = item.optBoolean("stickied", false),
      isSaved = item.optBoolean("saved", false),
      userVote = userVote,
      isSponsored = item.optBoolean("is_sponsored", false),
      promoted = item.optBoolean("promoted", false),
      isCreatedFromAdsUi = item.optBoolean("is_created_from_ads_ui", false),
      promotedBy = item.optString("promoted_by").takeIf { it.isNotBlank() && it != "null" },
      promotedUrl = item.optString("promoted_url").takeIf { it.isNotBlank() && it != "null" },
      adDistance = if (item.has("ad_distance") && !item.isNull("ad_distance")) item.optInt("ad_distance") else null,
      hasAdPromotedUsers = item.has("ad_promoted_user_posts") && !item.isNull("ad_promoted_user_posts"),
      distinguished = item.optString("distinguished").takeIf { it.isNotBlank() && it != "null" },
      postHint = item.optString("post_hint").takeIf { it.isNotBlank() && it != "null" },
    )
  }

  private fun extractPreviewImage(item: JSONObject): String? {
    val images = item.optJSONObject("preview")?.optJSONArray("images")
    if (images != null && images.length() > 0) {
      val firstImage = images.optJSONObject(0)
      val resolutions = firstImage?.optJSONArray("resolutions")
      if (resolutions != null && resolutions.length() > 0) {
        val idx = (resolutions.length() - 1).coerceAtMost(3)
        val resUrl = resolutions.optJSONObject(idx)?.optString("url").orEmpty()
        if (resUrl.startsWith("http")) return unescapeUrl(resUrl)
      }
      val sourceUrl = firstImage?.optJSONObject("source")?.optString("url").orEmpty()
      if (sourceUrl.startsWith("http")) return unescapeUrl(sourceUrl)
    }

    val mediaMeta = item.optJSONObject("media_metadata")
    if (mediaMeta != null) {
      val keys = mediaMeta.keys()
      while (keys.hasNext()) {
        val key = keys.next()
        val entry = mediaMeta.optJSONObject(key) ?: continue
        val u = entry.optJSONObject("s")?.optString("u").orEmpty()
        if (u.startsWith("http")) return unescapeUrl(u)
      }
    }

    val directUrl = item.optString("url")
    val lower = directUrl.lowercase()
    if (lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".png") || lower.endsWith(".webp")) {
      return unescapeUrl(directUrl)
    }
    return null
  }

  private fun parseCommentArray(children: JSONArray, depth: Int): List<RedditComment> {
    return buildList {
      for (i in 0 until children.length()) {
        val child = children.optJSONObject(i) ?: continue
        // Handles both Reddit listing envelopes {kind: t1, data: {...}} and flat Arctic Shift nodes
        val data =
          if (child.has("kind")) {
            if (child.optString("kind") != "t1") continue
            child.optJSONObject("data") ?: continue
          } else {
            child
          }
        val id = data.optString("id")
        if (id.isBlank()) continue
        val likesRaw = if (data.isNull("likes")) null else data.optBoolean("likes")
        val userVote =
          when (likesRaw) {
            true -> 1
            false -> -1
            null -> 0
          }
        val repliesObj = data.optJSONObject("replies")
        val replyChildren =
          repliesObj?.optJSONObject("data")?.optJSONArray("children")
            ?: data.optJSONArray("replies")
            ?: JSONArray()
        val parsedReplies = parseCommentArray(replyChildren, depth + 1)

        add(
          RedditComment(
            id = id,
            fullname = data.optString("name").ifBlank { "t1_$id" },
            author = data.optString("author").ifBlank { "[deleted]" },
            body = cleanText(data.optString("body")),
            score = data.optInt("score", 0),
            createdUtc = data.optLong("created_utc", 0L),
            depth = depth,
            isSubmitter = data.optBoolean("is_submitter", false),
            distinguished =
              data.optString("distinguished").takeIf { it.isNotBlank() && it != "null" },
            userVote = userVote,
            replies = parsedReplies,
          )
        )
      }
    }
  }

  private fun unescapeUrl(raw: String): String =
    raw.replace("&amp;", "&").trim()

  private fun cleanText(raw: String): String =
    raw
      .replace("&amp;", "&")
      .replace("&lt;", "<")
      .replace("&gt;", ">")
      .replace("&quot;", "\"")
      .replace("&#39;", "'")
      .trim()
}
