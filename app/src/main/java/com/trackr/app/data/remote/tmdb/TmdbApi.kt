package com.trackr.app.data.remote.tmdb

import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

// Applied by TMDB before pagination so every Home page uses the same ranking.
private const val HOME_RELEASE_FILTERS =
    "sort_by=popularity.desc&with_original_language=en&vote_average.gte=6&include_adult=false"

interface TmdbApi {
    @GET("tv/{id}/season/{season}")
    suspend fun season(@Path("id") id: Int, @Path("season") season: Int): SeasonEpisodes

    // Vote count is a bounded proxy for popularity. The rating filter is applied before pagination.
    @GET("discover/movie?sort_by=vote_average.desc&vote_count.gte=100&vote_count.lte=1500&vote_average.gte=7.5&include_adult=false")
    suspend fun gems(): TmdbPage<TmdbResult>

    @GET("trending/movie/week")
    suspend fun trendingMovies(@Query("page") page: Int = 1): TmdbPage<TmdbResult>

    @GET("trending/tv/week")
    suspend fun trendingTv(@Query("page") page: Int = 1): TmdbPage<TmdbResult>

    /** Popular titles with enough votes to be worth suggesting. */
    @GET("discover/movie")
    suspend fun discoverMovies(
        @Query("page") page: Int = 1,
        @Query("sort_by") sortBy: String = "popularity.desc",
        @Query("vote_count.gte") minVotes: Int = 200,
        @Query("include_adult") includeAdult: Boolean = false,
        /** A TMDB movie genre id; null leaves the parameter out. */
        @Query("with_genres") withGenres: String? = null,
    ): TmdbPage<TmdbResult>

    /** Like [discoverMovies]; news (10763) and talk shows (10767) are left out. */
    @GET("discover/tv")
    suspend fun discoverTv(
        @Query("page") page: Int = 1,
        @Query("sort_by") sortBy: String = "popularity.desc",
        @Query("vote_count.gte") minVotes: Int = 200,
        @Query("without_genres") withoutGenres: String = "10763,10767",
        @Query("include_adult") includeAdult: Boolean = false,
        /** A TMDB TV genre id; null leaves the parameter out. */
        @Query("with_genres") withGenres: String? = null,
    ): TmdbPage<TmdbResult>

    @GET("discover/movie?$HOME_RELEASE_FILTERS&vote_count.gte=25")
    suspend fun newMovies(
        @Query("page") page: Int,
        @Query("primary_release_date.gte") since: String,
        @Query("primary_release_date.lte") today: String,
    ): TmdbPage<TmdbResult>

    @GET("discover/tv?$HOME_RELEASE_FILTERS&vote_count.gte=10&without_genres=10763,10767")
    suspend fun newShows(
        @Query("page") page: Int,
        @Query("first_air_date.gte") since: String,
        @Query("first_air_date.lte") today: String,
    ): TmdbPage<TmdbResult>

    @GET("search/multi")
    suspend fun searchMulti(
        @Query("query") query: String,
        @Query("page") page: Int = 1,
        @Query("include_adult") includeAdult: Boolean = false,
    ): TmdbPage<TmdbResult>

    @GET("search/movie")
    suspend fun searchMovies(
        @Query("query") query: String,
        @Query("include_adult") includeAdult: Boolean = false,
        @Query("year") year: Int? = null,
        @Query("page") page: Int = 1,
    ): TmdbPage<TmdbResult>

    @GET("search/tv")
    suspend fun searchTv(
        @Query("query") query: String,
        @Query("include_adult") includeAdult: Boolean = false,
        @Query("page") page: Int = 1,
    ): TmdbPage<TmdbResult>

    @GET("movie/{id}?append_to_response=credits,release_dates,watch/providers,videos,recommendations,similar,images,keywords&include_image_language=en,null")
    suspend fun movieDetail(@Path("id") id: Int): TmdbDetail

    @GET("tv/{id}?append_to_response=credits,content_ratings,watch/providers,videos,recommendations,similar,images,keywords&include_image_language=en,null")
    suspend fun tvDetail(@Path("id") id: Int): TmdbDetail
}
