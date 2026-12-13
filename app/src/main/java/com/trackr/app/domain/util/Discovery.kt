package com.trackr.app.domain.util

import com.trackr.app.domain.model.*
import kotlin.math.abs
import kotlin.math.roundToInt

enum class Mood(vararg val genres: String) {
    Any, Light("Comedy", "Romance", "Family", "Slice of Life"),
    Intense("Action", "Thriller", "Horror", "Crime"), Curious("Mystery", "Documentary", "Sci-Fi"),
    Epic("Adventure", "Fantasy", "War"), Moving("Drama", "Romance")
}

fun ListEntry.summary(meta: TitleMeta? = null) =
    MediaItem(source, externalId, mediaType, title, posterUrl, backdropUrl,
        genres = meta?.genres.orEmpty(), totalEpisodes = totalEpisodes, runtimeMinutes = meta?.runtimeMinutes)

fun tonightPool(
    entries: Collection<ListEntry>, meta: Map<String, TitleMeta>, suggestions: List<MediaItem>,
    mood: Mood, minutes: Int?,
): List<MediaItem> {
    val listed = entries.mapTo(mutableSetOf()) { it.key }
    val planned = entries.filter { it.status == ListStatus.PLAN_TO_WATCH }.map { it.summary(meta[it.key]) }
    return (planned + suggestions.filterNot { it.key in listed }).distinctBy { it.key }.filter { item ->
        (mood == Mood.Any || mood.genres.any { genre -> item.genres.any { it.contains(genre, true) } }) &&
            (minutes == null || (item.runtimeMinutes ?: WatchTime.typicalRuntime(item.type)) in 1..minutes)
    }
}

data class Compatibility(val percent: Int, val count: Int)

fun compatibility(mine: List<ListEntry>, theirs: List<ListEntry>): Compatibility? {
    val ratings = mine.associate { it.key to it.rating }
    val differences = theirs.mapNotNull { other ->
        val a = ratings[other.key] ?: return@mapNotNull null
        val b = other.rating ?: return@mapNotNull null
        abs(a - b)
    }
    if (differences.isEmpty()) return null
    return Compatibility((100 * (1 - differences.average() / 9)).roundToInt().coerceIn(0, 100), differences.size)
}
