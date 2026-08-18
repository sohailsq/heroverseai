package com.example.data.remote

import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/** Retrofit binding for the HeroVerse REST API (see server/README.md). */
interface HeroVerseApi {

    @GET("health")
    suspend fun health(): HealthDto

    /** Full catalog in one call; used to fill or refresh the local cache. */
    @GET("api/v1/bootstrap")
    suspend fun bootstrap(): BootstrapDto

    // --- Discovery ---

    @GET("api/v1/search")
    suspend fun search(@Query("q") query: String): SearchResponse

    @GET("api/v1/trending")
    suspend fun trending(@Query("limit") limit: Int = 10): MediaListResponse

    @GET("api/v1/recommendations")
    suspend fun recommendations(@Query("limit") limit: Int = 6): RecommendationsResponse

    // --- Auth ---

    @POST("api/v1/auth/register")
    suspend fun register(@Body body: RegisterRequest): AuthResponse

    @POST("api/v1/auth/login")
    suspend fun login(@Body body: LoginRequest): AuthResponse

    @GET("api/v1/auth/me")
    suspend fun me(): MeResponse

    // --- Watchlist ---

    @GET("api/v1/watchlist")
    suspend fun watchlist(): WatchlistResponse

    @PUT("api/v1/watchlist/{mediaId}")
    suspend fun putWatchItem(
        @Path("mediaId") mediaId: String,
        @Body body: WatchItemDto
    ): Map<String, WatchItemDto>

    @DELETE("api/v1/watchlist/{mediaId}")
    suspend fun deleteWatchItem(@Path("mediaId") mediaId: String): Map<String, Boolean>

    @POST("api/v1/watchlist/sync")
    suspend fun sync(@Body body: SyncRequest): SyncResponse

    // --- Account-scoped derived data ---

    @GET("api/v1/stats")
    suspend fun stats(): StatsResponse

    @GET("api/v1/achievements")
    suspend fun achievements(): AchievementsResponse
}
