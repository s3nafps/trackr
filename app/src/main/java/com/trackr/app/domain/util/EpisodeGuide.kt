package com.trackr.app.domain.util

import com.trackr.app.domain.model.*
import java.time.*

data class EpisodeRange(val label: String, val season: Int, val offset: Int, val count: Int, val page: Int = 1) {
    fun watched(progress: Int) = (progress - offset).coerceIn(0, count)
}

fun MediaDetail.ranges(): List<EpisodeRange> {
    var offset = 0
    val numbered = seasons.filter { it.number > 0 && it.episodeCount > 0 }.sortedBy { it.number }
    if (numbered.isNotEmpty()) return numbered.map {
        EpisodeRange("S${it.number}", it.number, offset, it.episodeCount).also { _ -> offset += it.episodeCount }
    }
    val count = (item.totalEpisodes ?: airedEpisodes ?: item.airingEpisode ?: 0).coerceIn(0, 100000)
    if (count == 0) return emptyList()
    val size = if (item.type == MediaType.ANIME) 100 else count
    return (0 until count step size).map { first ->
        val end = minOf(first + size, count)
        EpisodeRange("Ep ${first + 1}–$end", 1, first, end - first, first / size + 1)
    }
}

fun MediaItem.countdown(now: Instant, zone: ZoneId): String? {
    val at = airingAtEpoch?.let(Instant::ofEpochSecond) ?: return null
    if (airingDateOnly) {
        val days = at.atZone(zone).toLocalDate().toEpochDay() - now.atZone(zone).toLocalDate().toEpochDay()
        return when {
            days < 0 -> null
            days == 0L -> "Today"
            days == 1L -> "Tomorrow"
            else -> "In $days days"
        }
    }
    if (at <= now) return null
    val minutes = (Duration.between(now, at).seconds + 59) / 60
    return when {
        minutes >= 1440 -> "In ${minutes / 1440}d ${minutes / 60 % 24}h"
        minutes >= 60 -> "In ${minutes / 60}h ${minutes % 60}m"
        else -> "In ${minutes.coerceAtLeast(1)} min"
    }
}

fun MediaDetail.timeline(): List<Pair<MediaItem, String>> {
    fun links(label: String) = related.filter { it.relation.equals(label, true) }.map { it.item to label }
    val before = links("Prequel")
    val after = links("Sequel")
    return if (before.isEmpty() && after.isEmpty()) emptyList()
        else (before + (item to "Here") + after).distinctBy { it.first.key }
}
