package com.example.data.remote

import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface RedditWebApi {

  @GET("{sort}.json")
  suspend fun getHomeListing(
    @Header("Cookie") cookie: String?,
    @Path("sort") sort: String,
    @Query("t") timeframe: String? = null,
    @Query("after") after: String? = null,
    @Query("limit") limit: Int = 50,
    @Query("raw_json") rawJson: Int = 1,
  ): Response<ResponseBody>

  @GET(".json")
  suspend fun getDefaultHomeListing(
    @Header("Cookie") cookie: String?,
    @Query("after") after: String? = null,
    @Query("limit") limit: Int = 50,
    @Query("raw_json") rawJson: Int = 1,
  ): Response<ResponseBody>

  @GET("r/{subreddit}/{sort}.json")
  suspend fun getSubredditListing(
    @Header("Cookie") cookie: String?,
    @Path("subreddit") subreddit: String,
    @Path("sort") sort: String,
    @Query("t") timeframe: String? = null,
    @Query("after") after: String? = null,
    @Query("limit") limit: Int = 50,
    @Query("raw_json") rawJson: Int = 1,
  ): Response<ResponseBody>

  @GET("r/{subreddit}/comments/{postId}.json")
  suspend fun getPostComments(
    @Header("Cookie") cookie: String?,
    @Path("subreddit") subreddit: String,
    @Path("postId") postId: String,
    @Query("limit") limit: Int = 100,
    @Query("raw_json") rawJson: Int = 1,
  ): Response<ResponseBody>

  @GET("search.json")
  suspend fun searchPosts(
    @Header("Cookie") cookie: String?,
    @Query("q") query: String,
    @Query("sort") sort: String = "relevance",
    @Query("after") after: String? = null,
    @Query("limit") limit: Int = 50,
    @Query("raw_json") rawJson: Int = 1,
  ): Response<ResponseBody>

  @GET("subreddits/search.json")
  suspend fun searchSubreddits(
    @Header("Cookie") cookie: String?,
    @Query("q") query: String,
    @Query("limit") limit: Int = 25,
    @Query("raw_json") rawJson: Int = 1,
  ): Response<ResponseBody>

  @GET("subreddits/popular.json")
  suspend fun getPopularSubreddits(
    @Header("Cookie") cookie: String?,
    @Query("limit") limit: Int = 25,
    @Query("raw_json") rawJson: Int = 1,
  ): Response<ResponseBody>

  @GET("api/me.json")
  suspend fun getMe(
    @Header("Cookie") cookie: String,
    @Query("raw_json") rawJson: Int = 1,
  ): Response<ResponseBody>

  @GET("subreddits/mine/subscriber.json")
  suspend fun getMySubscriptions(
    @Header("Cookie") cookie: String,
    @Query("limit") limit: Int = 50,
    @Query("raw_json") rawJson: Int = 1,
  ): Response<ResponseBody>

  @GET("user/{username}/saved.json")
  suspend fun getSavedPosts(
    @Header("Cookie") cookie: String,
    @Path("username") username: String,
    @Query("limit") limit: Int = 50,
    @Query("raw_json") rawJson: Int = 1,
  ): Response<ResponseBody>

  @FormUrlEncoded
  @POST("api/vote")
  suspend fun vote(
    @Header("Cookie") cookie: String,
    @Header("X-Modhash") modhash: String,
    @Field("id") fullname: String,
    @Field("dir") direction: Int,
  ): Response<ResponseBody>

  @FormUrlEncoded
  @POST("api/save")
  suspend fun savePost(
    @Header("Cookie") cookie: String,
    @Header("X-Modhash") modhash: String,
    @Field("id") fullname: String,
  ): Response<ResponseBody>

  @FormUrlEncoded
  @POST("api/unsave")
  suspend fun unsavePost(
    @Header("Cookie") cookie: String,
    @Header("X-Modhash") modhash: String,
    @Field("id") fullname: String,
  ): Response<ResponseBody>

  @FormUrlEncoded
  @POST("api/subscribe")
  suspend fun subscribe(
    @Header("Cookie") cookie: String,
    @Header("X-Modhash") modhash: String,
    @Field("action") action: String,
    @Field("sr_name") subredditName: String,
  ): Response<ResponseBody>

  @FormUrlEncoded
  @POST("api/comment")
  suspend fun submitComment(
    @Header("Cookie") cookie: String,
    @Header("X-Modhash") modhash: String,
    @Field("thing_id") parentFullname: String,
    @Field("text") text: String,
    @Field("api_type") apiType: String = "json",
  ): Response<ResponseBody>
}

interface ArchiveMirrorApi {

  @GET("https://arctic-shift.photon-reddit.com/api/posts/search")
  suspend fun getArcticShiftSubredditPosts(
    @Query("subreddit") subreddit: String? = null,
    @Query("title") titleQuery: String? = null,
    @Query("limit") limit: Int = 50,
    @Query("sort") sort: String = "desc",
  ): Response<ResponseBody>

  @GET("https://arctic-shift.photon-reddit.com/api/comments/tree")
  suspend fun getArcticShiftComments(
    @Query("link_id") linkId: String,
    @Query("limit") limit: Int = 100,
  ): Response<ResponseBody>

  @GET("https://api.pullpush.io/reddit/search/submission/")
  suspend fun getPullPushPosts(
    @Query("subreddit") subreddit: String? = null,
    @Query("q") query: String? = null,
    @Query("size") size: Int = 50,
  ): Response<ResponseBody>
}
