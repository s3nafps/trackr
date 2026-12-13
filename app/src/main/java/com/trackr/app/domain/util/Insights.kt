package com.trackr.app.domain.util

import com.trackr.app.domain.model.*
import java.time.*

data class MonthLog(
    val days: Map<Int, Int>,
    val titles: Int,
    val minutes: Long,
    val films: Int,
    val episodes: Int,
) {
    fun summary() = "$films movies · $episodes episodes · ≈ ${WatchTime.format(minutes)}"
}

fun monthLog(month: YearMonth, events: List<WatchEvent>, meta: Map<String, TitleMeta>, zone: ZoneId): MonthLog {
    val from = month.atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
    val end = month.plusMonths(1).atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
    val rows = events.filter { it.watchedAt in from until end && it.kind == WatchEvent.Kind.WATCHED }
    val days = rows.groupBy { Instant.ofEpochMilli(it.watchedAt).atZone(zone).dayOfMonth }
        .mapValues { (_, daily) -> daily.sumOf { it.episodes } }
    val films = rows.count { it.mediaType == MediaType.MOVIE }
    return MonthLog(days, rows.distinctBy { it.key }.size, WatchTime.inPeriod(rows, meta, from, end), films, days.values.sum() - films)
}

fun credits(details: List<MediaDetail>): Map<String, List<Pair<String, Int>>> {
    fun rank(rows: List<List<String>>) = rows.flatMap { it.distinct() }.groupingBy { it }.eachCount().toList()
        .sortedWith(compareByDescending<Pair<String, Int>> { it.second }.thenBy { it.first }).take(3)
    val anime = details.filter { it.item.type == MediaType.ANIME }
    return linkedMapOf(
        "Actors" to rank(details.filterNot { it.item.type == MediaType.ANIME }.map { d -> d.cast.map { it.name } }),
        "Directors" to rank(details.map { it.directors }),
        "Anime studios" to rank(anime.map { it.studios }),
        "Characters" to rank(anime.map { d -> d.cast.map { it.name } }),
        "Themes" to rank(details.map { it.themes }),
    ).filterValues { it.isNotEmpty() }
}
