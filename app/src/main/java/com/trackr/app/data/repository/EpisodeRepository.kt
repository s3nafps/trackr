package com.trackr.app.data.repository

import android.content.Context
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import com.trackr.app.data.cache.JsonFileCache
import com.trackr.app.data.mapper.TmdbMapper
import com.trackr.app.data.remote.tmdb.TmdbApi
import com.trackr.app.domain.model.*
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import retrofit2.Retrofit
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class Episode(
    val number: Int, val name: String?, val synopsis: String? = null, val still: String? = null,
    val filler: Boolean = false, val date: String? = null,
)

@Serializable private data class EpisodePage(val episodes: List<Episode>, val fetched: Long)
@Serializable private data class MalPage(val data: List<MalEpisode>)
@Serializable private data class MalEpisode(@SerialName("mal_id") val number: Int, val title: String?, val filler: Boolean = false)
private interface Jikan {
    @GET("anime/{id}/episodes")
    suspend fun page(@Path("id") id: Int, @Query("page") page: Int): MalPage
}

@Singleton
class EpisodeRepository @Inject constructor(
    private val tmdb: TmdbApi, json: Json, @ApplicationContext context: Context,
) {
    // Jikan has no credentials. Keep it separate from the authenticated TMDB client.
    private val jikan by lazy {
        Retrofit.Builder().baseUrl("https://api.jikan.moe/v4/")
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build().create(Jikan::class.java)
    }
    private val cache = JsonFileCache(context, "episode-pages", EpisodePage.serializer(), json, 80)

    suspend fun page(d: MediaDetail, season: Int, page: Int): Map<Int, Episode> {
        val key = "${d.item.key}:$season:$page"
        val old = cache.get(key)
        val now = System.currentTimeMillis()
        if (old != null && now - old.fetched < 6 * 3600_000) return old.episodes.associateBy { it.number }
        val results = try {
            if (d.item.type == MediaType.TV) {
                tmdb.season(d.item.externalId.toInt(), season).episodes.map {
                    Episode(it.number, it.name, it.overview, TmdbMapper.poster(it.image), date = it.date)
                }
            } else {
                val streams = d.animeStreams.mapNotNull { stream -> stream.number()?.let { it to stream } }.toMap()
                val rows = d.malId?.let { jikan.page(it, page).data }.orEmpty()
                rows.map { Episode(it.number, it.title, still = streams[it.number]?.image, filler = it.filler) }
            }
        } catch (e: CancellationException) { throw e }
        catch (e: Exception) { return old?.episodes?.associateBy { it.number } ?: throw e }
        if (results.isNotEmpty()) cache.put(key, EpisodePage(results, now))
        return results.associateBy { it.number }
    }
}

private val episodeLabel = Regex("""(?i)\b(?:episode|ep\.?)\s*#?(\d+)\b""")
fun StreamEpisode.releaseLabel(): String? {
    val version = when {
        Regex("""(?i)\bdub(?:bed)?\b""").containsMatchIn(title) -> "Dub"
        Regex("""(?i)\bsub(?:bed|titled)?\b""").containsMatchIn(title) -> "Sub"
        else -> null
    }
    return listOfNotNull(site, version).joinToString(" · ").ifBlank { null }
}

fun StreamEpisode.number() = episodeLabel.find(title)?.groupValues?.get(1)?.toIntOrNull()
