package com.trackr.app.domain

import com.trackr.app.data.mapper.TmdbMapper
import com.trackr.app.data.remote.tmdb.TmdbDetail
import com.trackr.app.data.repository.*
import com.trackr.app.domain.model.*
import com.trackr.app.domain.util.*
import com.trackr.app.ui.theme.*
import java.time.*
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class CompanionTest {
    private val tv = MediaItem(MediaSource.TMDB, "9", MediaType.TV, "Example", null, totalEpisodes = 12)
    private val entry = ListEntry(tv.source, "9", tv.type, tv.title, null, null, ListStatus.PLAN_TO_WATCH, null, 0, 12, 0)
    private val anime = tv.copy(source = MediaSource.ANILIST, type = MediaType.ANIME, totalEpisodes = 213)
    private val now = Instant.parse("2026-12-31T23:45:00Z")

    @Test fun tonightUsesDurationAndGenres() {
        val info = mapOf(entry.key to TitleMeta(listOf("Sci-Fi & Fantasy"), listOf(), 0, runtimeMinutes = 25))
        val pool = tonightPool(listOf(entry), info, listOf(tv, anime), Mood.Curious, 30)
        assertEquals(25, pool.single().runtimeMinutes)
        assertTrue(tonightPool(listOf(entry), info, emptyList(), Mood.Any, 20).isEmpty())
        assertTrue(tonightPool(listOf(entry), info, emptyList(), Mood.Light, 30).isEmpty())
    }

    @Test fun excludesAlreadyWatchedAndDeduplicates() {
        val pool = tonightPool(listOf(entry.copy(status = ListStatus.WATCHING)), emptyMap(), listOf(tv, anime, anime), Mood.Any, 30)
        assertEquals(listOf(anime), pool)
    }

    @Test fun compatibilityOnlyForCommonRatings() {
        assertNull(compatibility(listOf(entry), listOf(entry)))
        val one = entry.copy(rating = 1)
        assertEquals(Compatibility(100, 1), compatibility(listOf(one), listOf(one)))
        assertEquals(Compatibility(0, 1), compatibility(listOf(one), listOf(one.copy(rating = 10))))
        assertNull(compatibility(listOf(one), listOf(one.copy(source = MediaSource.ANILIST))))
    }

    @Test fun excludesSpecialsAndRetainsRealSeasonNumbers() {
        val ranges = MediaDetail(tv, seasons = listOf(SeasonInfo(0,"Specials",2,null,null),
            SeasonInfo(1,"First",5,null,null), SeasonInfo(3,"Third",7,null,null))).ranges()
        assertEquals(2, ranges.size)
        assertEquals(3, ranges.last().season)
        assertEquals(5, ranges.first().watched(7))
        assertEquals(2, ranges.last().watched(7))
        assertEquals(0, ranges.last().watched(2))
    }

    @Test fun longAnimeUsesHundredEpisodePages() {
        val ranges = MediaDetail(anime).ranges()
        assertEquals(listOf(100,100,13), ranges.map { it.count })
        assertEquals(3, ranges.last().page)
        assertEquals(1, ranges.last().watched(201))
        assertEquals(201, StreamEpisode("Episode 201 - A tale", null, null).number())
        assertNull(StreamEpisode("Series 2", null, null).number())
    }

    @Test fun onlyLabelsExplicitAudioVersions() {
        assertEquals("Service · Dub", StreamEpisode("Episode 1 (English Dub)", null, "Service").releaseLabel())
        assertEquals("Service", StreamEpisode("Episode 2", null, "Service").releaseLabel())
        assertNull(StreamEpisode("Episode 3: The Submarine", null, null).releaseLabel())
    }

    @Test fun dateOnlyDoesNotInventAnHour() {
        val next = tv.copy(airingAtEpoch = now.epochSecond + 1800)
        assertEquals("In 30 min", next.countdown(now, ZoneOffset.UTC))
        assertEquals("Tomorrow", next.copy(airingDateOnly = true).countdown(now, ZoneOffset.UTC))
        assertEquals("Today", next.copy(airingDateOnly = true).countdown(now, ZoneOffset.ofHours(2)))
        assertNull(next.countdown(now.plusSeconds(1800), ZoneOffset.UTC))
    }

    @Test fun timelineHasNoDuplicatesOrSideStories() {
        val d = MediaDetail(anime, related = listOf(RelatedItem("Sequel", anime.copy(externalId = "3")),
            RelatedItem("Prequel", anime.copy(externalId = "1")), RelatedItem("Side story", tv)))
        assertEquals(listOf("1","9","3"), d.timeline().map { it.first.externalId })
    }

    @Test fun heatmapCountsHistoryWithinLocalMonthOnly() {
        val e = WatchEvent("1", tv.source, "9", tv.type, "T", WatchEvent.Kind.WATCHED, 1, 3, now.toEpochMilli())
        val log = monthLog(YearMonth.of(2027,1), listOf(e, e.copy(kind = WatchEvent.Kind.REWATCH),
            e.copy(watchedAt = now.minusSeconds(7200).toEpochMilli())), emptyMap(), ZoneOffset.ofHours(1))
        assertEquals(mapOf(1 to 3), log.days)
        assertEquals(135L, log.minutes)
        assertEquals(3, log.episodes)
    }

    @Test fun charactersAndActorsAreSeparate() {
        val member = CastMember("Example", null, null)
        val counts = credits(listOf(MediaDetail(tv, cast = listOf(member, member)),
            MediaDetail(anime, cast = listOf(member), studios = listOf("A"))))
        assertEquals(listOf("Example" to 1), counts["Actors"])
        assertEquals(listOf("Example" to 1), counts["Characters"])
        assertEquals(listOf("A" to 1), counts["Anime studios"])
    }

    @Test fun matchRequiresAllCurrentMembers() {
        val first = Ballot("room","tmdb","9","a",true)
        val night = Night(listOf(first,first.copy(userId = "b"),first.copy(userId = "c", picked = false)), null)
        assertFalse(night.matched(tv.key, setOf("a")))
        assertTrue(night.matched(tv.key, setOf("a","b")))
        assertFalse(night.matched(tv.key, setOf("a","b","c")))
        assertFalse(night.matched(anime.key, setOf("a","b")))
    }

    @Test fun datesReplaceOneServiceOnly() {
        val d = ReleaseDate(tv, ReleaseKind.Leaving, "A", 4)
        val dates = listOf(d, d.copy(note = "B")).change(d.copy(note = "a", day = 12), false)
        assertEquals(2, dates.size)
        assertEquals("B", dates.change(d, true).single().note)
    }

    @Test fun missingShelvesAddedOnce() {
        val design = Personalization(order = listOf(Shelf.Anime, Shelf.Anime))
        assertEquals(Shelf.Anime, design.shelves.first())
        assertEquals(Shelf.entries.size, design.shelves.size)
    }

    @Test fun mapsMovieLogoAndCredits() {
        val dto = Json.decodeFromString<TmdbDetail>("""{"id":1,"title":"Film","images":{"logos":[{"file_path":"/test.png","iso_639_1":"en"}]},"credits":{"crew":[{"job":"Director","name":"Alex"}]},"keywords":{"keywords":[{"id":7,"name":"travel"}]}}""")
        val d = TmdbMapper.toDetail(dto, MediaType.MOVIE)
        assertTrue(d.logoUrl!!.endsWith("/test.png"))
        assertEquals(listOf("Alex"), d.directors)
        assertEquals(listOf("travel"), d.themes)
    }
}
