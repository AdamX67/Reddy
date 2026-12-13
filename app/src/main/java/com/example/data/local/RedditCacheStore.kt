package com.example.data.local

import android.content.Context
import com.example.data.model.RedditPost
import java.io.File
import java.security.MessageDigest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class CacheEntry(
  val payload: String,
  val cachedAtMillis: Long,
  val sourceLabel: String,
)

class RedditCacheStore(private val context: Context) {

  companion object {
    const val TTL_MILLIS = 5L * 60L * 1000L // 5 minutes (300 seconds)
  }

  private val cacheDir: File by lazy {
    File(context.filesDir, "reddit_cache").apply { mkdirs() }
  }

  private val bookmarksFile: File by lazy {
    File(context.filesDir, "local_bookmarks.json")
  }

  suspend fun getFresh(key: String, nowMillis: Long = System.currentTimeMillis()): CacheEntry? =
    withContext(Dispatchers.IO) {
      val entry = readEntry(key) ?: return@withContext null
      if (nowMillis - entry.cachedAtMillis < TTL_MILLIS) entry else null
    }

  suspend fun getStaleFallback(key: String): CacheEntry? =
    withContext(Dispatchers.IO) { readEntry(key) }

  suspend fun put(
    key: String,
    payload: String,
    sourceLabel: String = "reddit",
    nowMillis: Long = System.currentTimeMillis(),
  ) =
    withContext(Dispatchers.IO) {
      runCatching {
        val file = fileForKey(key)
        val obj =
          JSONObject().apply {
            put("cachedAtMillis", nowMillis)
            put("sourceLabel", sourceLabel)
            put("payload", payload)
          }
        file.writeText(obj.toString())
      }
    }

  suspend fun clearAllCache() =
    withContext(Dispatchers.IO) {
      cacheDir.listFiles()?.forEach { it.delete() }
    }

  suspend fun getLocalBookmarks(): List<RedditPost> =
    withContext(Dispatchers.IO) {
      if (!bookmarksFile.exists()) return@withContext emptyList()
      runCatching {
        val array = JSONArray(bookmarksFile.readText())
        buildList {
          for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            add(postFromJson(obj))
          }
        }
      }.getOrDefault(emptyList())
    }

  suspend fun toggleLocalBookmark(post: RedditPost): List<RedditPost> =
    withContext(Dispatchers.IO) {
      val current = getLocalBookmarks().toMutableList()
      val index = current.indexOfFirst { it.id == post.id }
      if (index >= 0) {
        current.removeAt(index)
      } else {
        current.add(0, post.copy(isSaved = true))
      }
      saveBookmarks(current)
      current
    }

  private fun saveBookmarks(posts: List<RedditPost>) {
    runCatching {
      val array = JSONArray()
      posts.forEach { array.put(postToJson(it)) }
      bookmarksFile.writeText(array.toString())
    }
  }

  private fun readEntry(key: String): CacheEntry? {
    val file = fileForKey(key)
    if (!file.exists()) return null
    return runCatching {
      val obj = JSONObject(file.readText())
      CacheEntry(
        payload = obj.getString("payload"),
        cachedAtMillis = obj.getLong("cachedAtMillis"),
        sourceLabel = obj.optString("sourceLabel", "reddit"),
      )
    }.getOrNull()
  }

  private fun fileForKey(key: String): File {
    val digest = MessageDigest.getInstance("SHA-256").digest(key.toByteArray(Charsets.UTF_8))
    val hex = digest.joinToString("") { "%02x".format(it) }
    return File(cacheDir, "$hex.json")
  }

  private fun postToJson(post: RedditPost): JSONObject =
    JSONObject().apply {
      put("id", post.id)
      put("fullname", post.fullname)
      put("title", post.title)
      put("author", post.author)
      put("subreddit", post.subreddit)
      put("subredditPrefixed", post.subredditPrefixed)
      put("score", post.score)
      put("numComments", post.numComments)
      put("createdUtc", post.createdUtc)
      put("selftext", post.selftext)
      put("url", post.url)
      put("cleanUrl", post.cleanUrl)
      put("strippedTrackerCount", post.strippedTrackerCount)
      put("domain", post.domain)
      put("permalink", post.permalink)
      put("thumbnailUrl", post.thumbnailUrl ?: "")
      put("previewImageUrl", post.previewImageUrl ?: "")
      put("flairText", post.flairText ?: "")
      put("isSelf", post.isSelf)
      put("isVideo", post.isVideo)
      put("isNsfw", post.isNsfw)
      put("isStickied", post.isStickied)
      put("isSaved", true)
      put("userVote", post.userVote)
    }

  private fun postFromJson(obj: JSONObject): RedditPost =
    RedditPost(
      id = obj.optString("id"),
      fullname = obj.optString("fullname"),
      title = obj.optString("title"),
      author = obj.optString("author"),
      subreddit = obj.optString("subreddit"),
      subredditPrefixed = obj.optString("subredditPrefixed"),
      score = obj.optInt("score", 0),
      numComments = obj.optInt("numComments", 0),
      createdUtc = obj.optLong("createdUtc", 0L),
      selftext = obj.optString("selftext"),
      url = obj.optString("url"),
      cleanUrl = obj.optString("cleanUrl"),
      strippedTrackerCount = obj.optInt("strippedTrackerCount", 0),
      domain = obj.optString("domain"),
      permalink = obj.optString("permalink"),
      thumbnailUrl = obj.optString("thumbnailUrl").takeIf { it.isNotBlank() },
      previewImageUrl = obj.optString("previewImageUrl").takeIf { it.isNotBlank() },
      flairText = obj.optString("flairText").takeIf { it.isNotBlank() },
      isSelf = obj.optBoolean("isSelf", false),
      isVideo = obj.optBoolean("isVideo", false),
      isNsfw = obj.optBoolean("isNsfw", false),
      isStickied = obj.optBoolean("isStickied", false),
      isSaved = true,
      userVote = obj.optInt("userVote", 0),
    )
}
