package com.trackr.app.data.remote.tmdb

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class TmdbPage<T>(
    val page: Int = 1,
    val results: List<T> = emptyList(),
    @SerialName("total_pages") val totalPages: Int = 1,
) {
    /** TMDB never serves pages past 500, whatever total_pages says. */
    val hasMore: Boolean get() = page < totalPages && page < 500
}

@Serializable
data class TmdbResult(
    val id: Int,
    @SerialName("media_type") val mediaType: String? = null,
    val title: String? = null,
    val name: String? = null,
    @SerialName("poster_path") val posterPath: String? = null,
    @SerialName("backdrop_path") val backdropPath: String? = null,
    @SerialName("release_date") val releaseDate: String? = null,
    @SerialName("first_air_date") val firstAirDate: String? = null,
    @SerialName("vote_average") val voteAverage: Double? = null,
    @SerialName("vote_count") val voteCount: Int? = null,
    val overview: String? = null,
    @SerialName("genre_ids") val genreIds: List<Int> = emptyList(),
    @SerialName("origin_country") val originCountry: List<String> = emptyList(),
    @SerialName("original_language") val originalLanguage: String? = null,
)

@Serializable
data class TmdbGenre(val id: Int, val name: String)

@Serializable
data class TmdbCastDto(
    val name: String,
    val character: String? = null,
    @SerialName("profile_path") val profilePath: String? = null,
    val order: Int = 0,
)

@Serializable
data class TmdbCredits(val cast: List<TmdbCastDto> = emptyList(), val crew: List<Crew> = emptyList())

@Serializable data class Crew(val name: String, val job: String = "")
@Serializable data class Images(val logos: List<Logo> = emptyList())
@Serializable data class Logo(@SerialName("file_path") val path: String, @SerialName("iso_639_1") val language: String? = null)
@Serializable data class Keywords(val keywords: List<TmdbGenre> = emptyList(), val results: List<TmdbGenre> = emptyList())
@Serializable data class SeasonEpisodes(val episodes: List<EpisodeInfo> = emptyList())
@Serializable data class EpisodeInfo(
    @SerialName("episode_number") val number: Int,
    val name: String? = null,
    val overview: String? = null,
    @SerialName("still_path") val image: String? = null,
    @SerialName("air_date") val date: String? = null,
)

@Serializable
data class TmdbSeasonDto(
    @SerialName("season_number") val seasonNumber: Int,
    val name: String = "",
    @SerialName("episode_count") val episodeCount: Int = 0,
    @SerialName("air_date") val airDate: String? = null,
    @SerialName("poster_path") val posterPath: String? = null,
)

@Serializable
data class TmdbNetwork(val name: String)

@Serializable
data class TmdbReleaseDates(val results: List<TmdbReleaseCountry> = emptyList())

@Serializable
data class TmdbReleaseCountry(
    @SerialName("iso_3166_1") val country: String,
    @SerialName("release_dates") val releaseDates: List<TmdbRelease> = emptyList(),
)

@Serializable
data class TmdbRelease(val certification: String = "")

@Serializable
data class TmdbContentRatings(val results: List<TmdbContentRating> = emptyList())

@Serializable
data class TmdbContentRating(@SerialName("iso_3166_1") val country: String, val rating: String = "")

@Serializable
data class TmdbDetail(
    val id: Int,
    val title: String? = null,
    val name: String? = null,
    val tagline: String? = null,
    val overview: String? = null,
    val status: String? = null,
    @SerialName("poster_path") val posterPath: String? = null,
    @SerialName("backdrop_path") val backdropPath: String? = null,
    @SerialName("release_date") val releaseDate: String? = null,
    @SerialName("first_air_date") val firstAirDate: String? = null,
    @SerialName("vote_average") val voteAverage: Double? = null,
    @SerialName("vote_count") val voteCount: Int? = null,
    val runtime: Int? = null,
    @SerialName("episode_run_time") val episodeRunTime: List<Int> = emptyList(),
    @SerialName("number_of_episodes") val numberOfEpisodes: Int? = null,
    @SerialName("number_of_seasons") val numberOfSeasons: Int? = null,
    val genres: List<TmdbGenre> = emptyList(),
    val seasons: List<TmdbSeasonDto> = emptyList(),
    val networks: List<TmdbNetwork> = emptyList(),
    val credits: TmdbCredits? = null,
    @SerialName("release_dates") val releaseDates: TmdbReleaseDates? = null,
    @SerialName("content_ratings") val contentRatings: TmdbContentRatings? = null,
    @SerialName("next_episode_to_air") val nextEpisodeToAir: TmdbEpisodeStub? = null,
    @SerialName("last_episode_to_air") val lastEpisodeToAir: TmdbEpisodeStub? = null,
    @SerialName("watch/providers") val watchProviders: TmdbWatchProviders? = null,
    val videos: TmdbVideos? = null,
    val recommendations: TmdbPage<TmdbResult>? = null,
    val similar: TmdbPage<TmdbResult>? = null,
    val images: Images? = null,
    val keywords: Keywords? = null,
)

@Serializable
data class TmdbVideos(val results: List<TmdbVideo> = emptyList())

@Serializable
data class TmdbVideo(val key: String = "", val site: String = "", val type: String = "", val official: Boolean = false)

/** `watch/providers` (JustWatch data), keyed by ISO 3166-1 country. */
@Serializable
data class TmdbWatchProviders(val results: Map<String, TmdbRegionProviders> = emptyMap())

@Serializable
data class TmdbRegionProviders(
    /** TMDB's watch page for the title in this region; links out to each provider. */
    val link: String? = null,
    val flatrate: List<TmdbProvider> = emptyList(),
    val free: List<TmdbProvider> = emptyList(),
    val ads: List<TmdbProvider> = emptyList(),
    val rent: List<TmdbProvider> = emptyList(),
    val buy: List<TmdbProvider> = emptyList(),
)

@Serializable
data class TmdbProvider(
    @SerialName("provider_name") val name: String,
    @SerialName("logo_path") val logoPath: String? = null,
    @SerialName("display_priority") val displayPriority: Int = Int.MAX_VALUE,
)

@Serializable
data class TmdbEpisodeStub(
    @SerialName("air_date") val airDate: String? = null,
    @SerialName("episode_number") val episodeNumber: Int? = null,
    @SerialName("season_number") val seasonNumber: Int? = null,
    val runtime: Int? = null,
)
