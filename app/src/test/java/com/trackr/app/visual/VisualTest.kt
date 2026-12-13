package com.trackr.app.visual

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.trackr.app.R
import com.trackr.app.ui.components.ListRowSkeleton
import com.trackr.app.ui.components.PosterCarouselSkeleton
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.swipeRight
import com.trackr.app.domain.util.ranges
import com.trackr.app.data.repository.Episode
import com.trackr.app.ui.screens.detail.Guide
import com.trackr.app.ui.theme.Personalization
import com.trackr.app.ui.theme.Shelf
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performScrollToIndex
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.trackr.app.data.importer.ImportSummary
import com.trackr.app.data.repository.SearchFilter
import com.trackr.app.domain.model.CastMember
import com.trackr.app.domain.model.ListEntry
import com.trackr.app.domain.model.ListStatus
import com.trackr.app.domain.model.Load
import com.trackr.app.domain.model.MediaDetail
import com.trackr.app.domain.model.MediaItem
import com.trackr.app.domain.model.MediaSource
import com.trackr.app.domain.model.MediaType
import com.trackr.app.domain.model.RelatedItem
import com.trackr.app.domain.model.SeasonInfo
import com.trackr.app.domain.model.Trailer
import com.trackr.app.domain.model.WatchOptions
import com.trackr.app.domain.model.WatchProvider
import com.trackr.app.ui.screens.auth.AuthUiState
import com.trackr.app.ui.screens.auth.LoginScreen
import com.trackr.app.ui.screens.detail.DetailContent
import com.trackr.app.ui.screens.detail.DetailUiState
import com.trackr.app.domain.util.GenreBreakdown
import com.trackr.app.domain.util.GenreShare
import com.trackr.app.domain.util.PageState
import com.trackr.app.ui.screens.home.ForYouRow
import com.trackr.app.ui.screens.home.HomeContent
import com.trackr.app.ui.screens.home.HomeSection
import com.trackr.app.ui.screens.home.HomeUiState
import com.trackr.app.domain.model.ActivityEntry
import com.trackr.app.domain.model.Friend
import com.trackr.app.domain.model.FriendRequest
import com.trackr.app.domain.model.Profile
import com.trackr.app.domain.model.StatsCalculator
import com.trackr.app.domain.model.EntrySocial
import com.trackr.app.domain.model.Recommendation
import com.trackr.app.domain.model.SharedList
import com.trackr.app.domain.model.SharedListItem
import com.trackr.app.ui.screens.social.SharedListActions
import com.trackr.app.ui.screens.social.SharedListContent
import com.trackr.app.ui.screens.social.SharedListUiState
import com.trackr.app.ui.screens.social.SharedListsContent
import com.trackr.app.ui.screens.social.SharedListsUiState
import com.trackr.app.domain.util.YearInReview
import com.trackr.app.ui.screens.friends.FriendData
import com.trackr.app.ui.screens.friends.FriendProfileContent
import com.trackr.app.ui.screens.friends.FriendProfileUiState
import com.trackr.app.ui.screens.friends.FriendsActions
import com.trackr.app.ui.screens.friends.FriendsContent
import com.trackr.app.ui.screens.friends.FriendsUiState
import com.trackr.app.ui.screens.profile.ImportExportContent
import com.trackr.app.ui.screens.profile.ImportExportUiState
import com.trackr.app.ui.screens.profile.ImportOutcome
import com.trackr.app.ui.screens.profile.ProfileContent
import com.trackr.app.ui.screens.profile.WrappedContent
import com.trackr.app.ui.screens.profile.WrappedUiState
import com.trackr.app.ui.screens.profile.ProfileUiState
import com.trackr.app.ui.screens.mylist.ListSort
import com.trackr.app.ui.screens.mylist.MyListContent
import com.trackr.app.ui.screens.mylist.MyListUiState
import com.trackr.app.ui.screens.search.SearchActions
import com.trackr.app.ui.screens.search.SearchContent
import com.trackr.app.ui.screens.search.SearchUiState
import com.trackr.app.ui.theme.ThemeMode
import com.trackr.app.ui.theme.AppStyle
import com.trackr.app.ui.components.StylePicker
import com.trackr.app.ui.components.EpisodeBoard
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertHeightIsAtLeast
import com.trackr.app.ui.navigation.TopLevel
import com.trackr.app.ui.navigation.TrackrBottomBar
import androidx.compose.ui.test.onNodeWithContentDescription
import com.trackr.app.ui.theme.TrackrTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Renders screens headlessly to PNG (app/build/outputs/roborazzi) to compare against the Stitch screenshots. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
class VisualTest {
    @get:Rule val rule = createComposeRule()

    private fun shot(name: String, scrollTo: Int? = null, content: @Composable () -> Unit) {
        val mode = mutableStateOf(ThemeMode.DARK)
        val style = mutableStateOf(AppStyle.CINEMA)
        rule.setContent {
            TrackrTheme(mode.value, style.value) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) { content() }
            }
        }
        if (scrollTo != null) scrollToIndex(scrollTo)
        rule.onRoot().captureRoboImage("build/outputs/roborazzi/${name}_dark.png")
        mode.value = ThemeMode.LIGHT
        rule.waitForIdle()
        if (scrollTo != null) scrollToIndex(scrollTo)
        rule.onRoot().captureRoboImage("build/outputs/roborazzi/${name}_light.png")
        if (name in setOf("home", "search", "mylist", "detail", "login")) {
            style.value = AppStyle.SIGNAL
            rule.waitForIdle()
            rule.onRoot().captureRoboImage("build/outputs/roborazzi/${name}_signal_light.png")
            mode.value = ThemeMode.DARK
            rule.waitForIdle()
            rule.onRoot().captureRoboImage("build/outputs/roborazzi/${name}_signal_dark.png")
        }
    }

    /** Scrolls the tallest list, which is the page, not a chip row. */
    private fun scrollToIndex(index: Int) {
        rule.waitForIdle()
        val nodes = rule.onAllNodes(hasScrollToIndexAction(), useUnmergedTree = true)
        val count = nodes.fetchSemanticsNodes().size
        if (count == 0) return
        val target = (0 until count).maxBy { nodes[it].fetchSemanticsNode().boundsInRoot.height }
        nodes[target].performScrollToIndex(index)
        rule.waitForIdle()
    }

    private fun item(id: String, title: String, type: MediaType, year: Int, score: Double, genre: String, eps: Int? = null, sub: String? = null) =
        MediaItem(if (type == MediaType.ANIME) MediaSource.ANILIST else MediaSource.TMDB, id, type, title, null, year = year, score = score,
            genres = listOf(genre), totalEpisodes = eps, runtimeMinutes = if (type == MediaType.MOVIE) 166 else null, subtitle = sub,
            overview = "Set in a world where consciousness is transferable, a former soldier is revived.")

    private val movies = listOf(item("1", "Oppenheimer", MediaType.MOVIE, 2023, 8.6, "Biopic"), item("2", "Dune: Part Two", MediaType.MOVIE, 2024, 8.4, "Sci-Fi"), item("3", "Across the Spider-Verse", MediaType.MOVIE, 2023, 8.8, "Animation"))
    private val tv = listOf(item("4", "The Last of Us", MediaType.TV, 2023, 8.8, "Drama", 9), item("5", "Shōgun", MediaType.TV, 2024, 8.7, "Drama", 10))
    private val anime = listOf(item("6", "Chainsaw Man", MediaType.ANIME, 2022, 8.5, "Action", 12, "MAPPA · TV"), item("7", "Solo Leveling", MediaType.ANIME, 2024, 8.3, "Fantasy", 12))
    private val airing = anime.map { it.copy(airingEpisode = 11, airingAtEpoch = System.currentTimeMillis() / 1000 + 7200) }

    private fun entry(id: String, title: String, type: MediaType, status: ListStatus, progress: Int, total: Int?) =
        ListEntry(MediaSource.TMDB, id, type, title, null, null, status, 9, progress, total, System.currentTimeMillis())

    @Test fun caughtUpSheet() {
        var saved: Pair<ListStatus, Int>? = null
        rule.setContent {
            TrackrTheme(ThemeMode.DARK) {
                com.trackr.app.ui.components.TrackSheet(
                    title = "Severance", initial = null, totalEpisodes = 16, showProgress = true,
                    isTv = true, aired = 8, seasons = listOf(8, 8), onDismiss = {},
                    onSave = { status, _, progress -> saved = status to progress },
                )
            }
        }
        rule.onNodeWithText("Mark as caught up · 8 episodes").performScrollTo().performClick()
        rule.onNodeWithText("Caught up. This show stays in Watching for future episodes.").assertIsDisplayed()
        rule.onNode(isDialog()).captureRoboImage("build/outputs/roborazzi/caught_up_sheet.png")
        rule.onNodeWithText("Save Changes").performScrollTo().performClick()
        org.junit.Assert.assertEquals(ListStatus.WATCHING to 8, saved)
    }

    @Test fun updateDialog() {
        val info = com.trackr.app.data.update.UpdateInfo("2.0.0", "https://github.com/s3nafps/trackr/releases",
            "https://github.com/s3nafps/trackr/releases/download/v2.0.0/trackr.apk",
            listOf("See upcoming episodes from your library on Home."), "a".repeat(64))
        rule.setContent { TrackrTheme(ThemeMode.DARK) {
            com.trackr.app.ui.components.UpdateDialog(info, onLater = {})
        } }
        rule.onNodeWithText("Download update").assertIsDisplayed()
        rule.onNodeWithText("What's new").assertIsDisplayed()
        rule.onNode(isDialog()).captureRoboImage("build/outputs/roborazzi/update_dialog.png")
    }

    @Test fun login() = shot("login") { LoginScreen(AuthUiState(), onGoogle = {}, onStyle = {}) }

    @Test fun styleChoice() {
        val style = mutableStateOf(AppStyle.CINEMA)
        rule.setContent {
            TrackrTheme(style = style.value) {
                Surface {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("App style", style = MaterialTheme.typography.headlineSmall)
                        StylePicker { style.value = it }
                    }
                }
            }
        }
        rule.onNodeWithText("Cinema").assertIsSelected()
        rule.onNodeWithText("Signal").performClick()
        rule.onNodeWithText("Signal").assertIsSelected()
        rule.onRoot().captureRoboImage("build/outputs/roborazzi/style_picker.png")
        rule.onNodeWithText("Cinema").performClick()
        rule.onNodeWithText("Cinema").assertIsSelected()
    }

    @Test fun episodeBoardUsesAbsoluteProgress() {
        val progress = mutableStateOf(0)
        rule.setContent {
            TrackrTheme(style = AppStyle.SIGNAL) {
                EpisodeBoard(progress.value, 8, listOf(5, 5)) { progress.value = it }
            }
        }
        rule.onNodeWithContentDescription("Episode S2 E2").performClick()
        org.junit.Assert.assertEquals(7, progress.value)
        rule.onNodeWithContentDescription("Episode S2 E4").assertDoesNotExist()
        rule.onNodeWithContentDescription("Episode S2 E2").performClick()
        org.junit.Assert.assertEquals(6, progress.value)
    }

    @Config(qualifiers = "w384dp-h824dp-xxhdpi")
    @Test fun compactBottomTabs() {
        val selected = mutableStateOf(TopLevel.Home)
        rule.setContent {
            TrackrTheme(style = AppStyle.SIGNAL) {
                TrackrBottomBar(selected.value) { selected.value = it }
            }
        }
        rule.onNodeWithText("Home").assertIsSelected().assertHeightIsEqualTo(56.dp)
        TopLevel.entries.forEach { tab ->
            rule.onNodeWithText(tab.label).assertHeightIsAtLeast(48.dp).performClick()
            rule.onNodeWithText(tab.label).assertIsSelected()
        }
    }

    @Test fun signalPreferencesAndHeatmap() {
        val design = mutableStateOf(Personalization())
        rule.setContent {
            TrackrTheme(style = AppStyle.SIGNAL, design = design.value, update = { design.value = it }) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        com.trackr.app.ui.components.DisplayControls()
                        Text("December 2026", style = MaterialTheme.typography.titleLarge)
                        com.trackr.app.ui.screens.profile.MonthGrid(
                            java.time.YearMonth.of(2026, 12),
                            com.trackr.app.domain.util.MonthLog(mapOf(1 to 1, 2 to 3, 4 to 2, 5 to 1), 3, 175, 1, 6),
                        )
                    }
                }
            }
        }
        rule.onNodeWithText("Mint").performClick()
        org.junit.Assert.assertEquals(com.trackr.app.ui.theme.Accent.Mint, design.value.accent)
        rule.onNodeWithContentDescription("2026-12-02, 3 watched").assertIsDisplayed()
        rule.onRoot().captureRoboImage("build/outputs/roborazzi/signal_preferences.png")
    }

    @Test fun guideProtectsSpoilersAndHonorsAiredLimit() {
        val d = MediaDetail(tv.first().copy(totalEpisodes = 3), airedEpisodes = 2)
        var saved = -1
        rule.setContent {
            TrackrTheme {
                Guide(d, d.ranges(), 0, {}, { saved = it }) { _, _, _ -> mapOf(1 to Episode(1, "Hidden name")) }
            }
        }
        rule.onNodeWithText("Hidden name").assertDoesNotExist()
        rule.onNodeWithContentDescription("Watch through episode 3").assertIsNotEnabled()
        rule.onNodeWithContentDescription("Watch through episode 1").performClick()
        rule.onNodeWithText("Hidden name").assertIsDisplayed()
        rule.onNodeWithText("Undo").performClick()
        rule.onNodeWithText("Hidden name").assertDoesNotExist()
        rule.onNodeWithText("Ep 2").performTouchInput { swipeRight() }
        rule.onNodeWithText("Save").performClick()
        org.junit.Assert.assertEquals(2, saved)
    }

    @Test fun customizeShelvesOnSmallPhone() {
        val design = mutableStateOf(Personalization())
        rule.setContent {
            TrackrTheme(style = AppStyle.SIGNAL, design = design.value, update = { design.value = it }) {
                HomeSample()
            }
        }
        rule.onNodeWithContentDescription("Customize Home").performClick()
        rule.onNodeWithContentDescription("Move Featured down").performClick()
        org.junit.Assert.assertEquals(Shelf.Queue, design.value.shelves.first())
        rule.onNodeWithText("Done").performClick()
        rule.onNodeWithText("ON DECK", ignoreCase = true).assertIsDisplayed()
    }

    @Test fun longPressFeatureOpensQuickActions() {
        rule.setContent { TrackrTheme { HomeSample() } }
        rule.onNodeWithTag("feature-0").performTouchInput { longClick() }
        rule.onNodeWithText("Watch State").assertIsDisplayed()
    }

    @Test fun home() = shot("home") { HomeSample() }

    @Test fun topbarHomeRest() = shot("topbar_home_rest") { HomeSample() }

    @Test fun topbarHomeScrolled() = shot("topbar_home_scrolled", scrollTo = 4) { HomeSample() }

    /** Tall layout for the lower Home shelves. */
    @Config(qualifiers = "w411dp-h2000dp-xxhdpi")
    @Test fun homeShelves() = shot("home_shelves") { HomeSample() }

    @Composable private fun HomeSample() {
        HomeContent(
            HomeUiState(
                releases = com.trackr.app.domain.model.Load.Success(tv.take(2).mapIndexed { i, show -> show.copy(airingAtEpoch = 1800000000L + i * 86400L, airingSeason = 2, airingEpisode = i + 1, airingDateOnly = true) }),
                sections = mapOf(HomeSection.MOVIES to PageState.of(movies, hasMore = true), HomeSection.TV to PageState.of(tv, hasMore = true), HomeSection.ANIME to PageState.of(anime, hasMore = true), HomeSection.AIRING to PageState.of(airing)),
                forYou = ForYouRow(items = tv + movies, because = listOf("Arcane", "Frieren")),
                aired = mapOf("tmdb:4" to 5),
                continueWatching = listOf(entry("4", "Severance", MediaType.TV, ListStatus.WATCHING, 4, 10), entry("5", "Frieren", MediaType.ANIME, ListStatus.WATCHING, 22, 28)),
                listKeys = setOf("tmdb:1"),
            ),
            avatarUrl = null, onRefresh = {}, onRetry = {}, onLoadMore = {}, onTrack = { _, _, _, _ -> }, onPlusOne = {},
            onOpenDetail = {},
            onOpenEntry = { _, _, _ -> }, onSeeAllWatching = {}, onExplore = {}, onOpenProfile = {},
        )
    }

    @Test fun search() = shot("search") {
        val results = listOf(item("1", "Arcane: League of Legends", MediaType.TV, 2021, 9.0, "Animation", 9), item("2", "Cyberpunk: Edgerunners", MediaType.ANIME, 2022, 8.6, "Sci-Fi", 10, "Studio Trigger"), item("3", "Blade Runner 2049", MediaType.MOVIE, 2017, 8.0, "Sci-Fi"))
        SearchContent(
            SearchUiState(query = "Arcane", filter = SearchFilter.ALL, results = PageState.of(results), entries = mapOf("tmdb:1" to entry("1", "Arcane", MediaType.TV, ListStatus.WATCHING, 4, 9))),
            SearchActions({}, {}, {}, {}, {}, {}, { _, _, _, _ -> }, { _, _ -> }, {}, {}, {}), onOpenDetail = {}, onOpenProfile = {}, avatarUrl = null,
        )
    }

    @Test fun searchBlank() = shot("search_blank") {
        SearchContent(
            SearchUiState(query = "", suggestions = PageState.of(movies + tv, hasMore = true), recents = listOf("Interstellar", "Arcane", "Attack on Titan", "Hayao Miyazaki")),
            SearchActions({}, {}, {}, {}, {}, {}, { _, _, _, _ -> }, { _, _ -> }, {}, {}, {}), onOpenDetail = {}, onOpenProfile = {}, avatarUrl = null,
        )
    }

    @Test fun detail() = shot("detail") {
        val d = MediaDetail(
            item("2", "Dune: Part Two", MediaType.MOVIE, 2024, 8.6, "Sci-Fi").copy(genres = listOf("Sci-Fi", "Adventure", "Drama", "Action"),
                overview = "Paul Atreides unites with Chani and the Fremen while seeking revenge against the conspirators who destroyed his family. Facing a choice between the love of his life and the fate of the known universe, he endeavors to prevent a terrible future only he can foresee."),
            tagline = "Long live the fighters.", status = "Released", voteCount = 420000, certification = "PG-13",
            cast = listOf(CastMember("Timothée Chalamet", "Paul Atreides", null), CastMember("Zendaya", "Chani", null), CastMember("Rebecca Ferguson", "Jessica", null)),
            seasons = listOf(SeasonInfo(1, "Season 1", 10, 2019, null)),
            watch = WatchOptions(
                region = "US",
                stream = listOf(WatchProvider("Max", null, null), WatchProvider("Netflix", null, null)),
                rent = listOf(WatchProvider("Apple TV", null, null), WatchProvider("Amazon Video", null, null), WatchProvider("Google Play Movies", null, null)),
            ),
            trailer = Trailer.youtube("Way9Dexny3w"),
            recommendations = listOf(
                item("10", "Arrival", MediaType.MOVIE, 2016, 7.6, "Sci-Fi"), item("11", "Blade Runner 2049", MediaType.MOVIE, 2017, 7.6, "Sci-Fi"),
                item("12", "Interstellar", MediaType.MOVIE, 2014, 8.4, "Adventure"),
            ),
        )
        DetailContent(d, DetailUiState(Load.Success(d), entry("2", "Dune", MediaType.MOVIE, ListStatus.PLAN_TO_WATCH, 0, 1), emptyList()), {}, {})
    }

    @Test fun wrapped() = shot("wrapped") {
        val top = listOf(
            entry("1", "Dune: Part Two", MediaType.MOVIE, ListStatus.COMPLETED, 1, 1).copy(rating = 10),
            entry("2", "Frieren", MediaType.ANIME, ListStatus.COMPLETED, 28, 28).copy(rating = 10),
            entry("3", "Shōgun", MediaType.TV, ListStatus.COMPLETED, 10, 10).copy(rating = 9),
        )
        val review = YearInReview(
            year = 2026, completed = 42, movies = 18, shows = 9, anime = 15, episodes = 412, hours = 310, averageRating = 8.1,
            topRated = top, perMonth = listOf(2, 3, 5, 1, 4, 6, 2, 3, 8, 4, 2, 2), usesEstimatedDates = false,
        )
        WrappedContent(WrappedUiState(years = listOf(2026, 2025), review = review), username = "mo", onSelectYear = {}, onShare = {})
    }

    @Test fun importExport() = shot("import_export") {
        val summary = ImportSummary(added = 212, skipped = 4, notFound = listOf("La Jetée (1962)", "Sátántangó (1994)"))
        ImportExportContent(ImportExportUiState(outcome = ImportOutcome("Letterboxd", summary)), {}, {}, {})
    }

    @Test fun detailAiring() = shot("detail_airing") {
        val now = 1_792_000_000_000L
        val d = MediaDetail(
            item("3", "Frieren: Beyond Journey's End", MediaType.ANIME, 2023, 9.1, "Fantasy").copy(
                genres = listOf("Fantasy", "Adventure"), airingEpisode = 12, airingAtEpoch = now / 1000 + 2 * 86_400 + 4 * 3_600,
                overview = "The adventure is over but life goes on for an elf mage."),
            status = "Releasing",
            related = listOf(
                RelatedItem("Prequel", item("30", "Frieren: Special", MediaType.ANIME, 2023, 8.2, "Fantasy")),
                RelatedItem("Sequel", item("31", "Frieren Season 2", MediaType.ANIME, 2026, 0.0, "Fantasy")),
            ),
        )
        DetailContent(
            d, DetailUiState(Load.Success(d), entry("3", "Frieren", MediaType.ANIME, ListStatus.WATCHING, 11, 28), emptyList()), {}, {},
            bell = com.trackr.app.ui.screens.detail.BellState.On, nowMillis = now,
        )
    }

    private fun myList(grid: Boolean, status: ListStatus = ListStatus.WATCHING, name: String? = null, scrollTo: Int? = null) {
        val base = listOf(
            entry("1", "Arcane", MediaType.TV, ListStatus.WATCHING, 4, 9), entry("2", "Severance", MediaType.TV, ListStatus.WATCHING, 4, 10),
            entry("3", "Frieren: Beyond Journey's End", MediaType.ANIME, ListStatus.WATCHING, 22, 28), entry("4", "Dune: Prophecy", MediaType.TV, ListStatus.WATCHING, 5, 6),
        )
        // The scrolled shot needs the page to actually overflow, or the list never moves.
        val items = if (scrollTo == null) base else base + base.map { it.copy(externalId = it.externalId + "b") }
        shot(name ?: if (grid) "mylist_grid" else "mylist", scrollTo = scrollTo) {
            MyListContent(
                MyListUiState(status = status, grid = grid, items = items, total = 142, sort = ListSort.RECENT,
                    airsIn = mapOf("tmdb:2" to "Airs in 5h", "tmdb:3" to "Airs in 2d"),
                    statusCounts = mapOf(ListStatus.WATCHING to 8, ListStatus.COMPLETED to 84, ListStatus.PLAN_TO_WATCH to 30, ListStatus.DROPPED to 20),
                    typeCounts = mapOf(null to 8, MediaType.MOVIE to 2, MediaType.TV to 3, MediaType.ANIME to 3)),
                null, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, { _, _, _, _ -> },
            )
        }
    }

    @Test fun myListList() = myList(false)
    @Test fun topbarMyListRest() = myList(false, name = "topbar_mylist_rest")
    @Test fun topbarMyListScrolled() = myList(false, name = "topbar_mylist_scrolled", scrollTo = 3)
    @Test fun myListGrid() = myList(true)
    @Test fun myListEmpty() = shot("mylist_empty") {
        MyListContent(MyListUiState(status = ListStatus.DROPPED, total = 0), null, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, { _, _, _, _ -> })
    }

    private fun act(id: String, user: String, title: String, type: MediaType, status: ListStatus, rating: Int?, p: Int = 0, total: Int? = null, minutesAgo: Int = 15) =
        ActivityEntry(id, "u$user", user, null, MediaSource.TMDB, id, type, title, null, status, rating, p, total, System.currentTimeMillis() - minutesAgo * 60_000L)

    private val noActions = FriendsActions({}, { _, _ -> }, {}, {}, {}, {}, {}, {}, {})

    @Test fun friends() = shot("friends") {
        val sara = Profile("us", "sara"); val julian = Profile("uj", "julian_films")
        FriendsContent(
            FriendsUiState(
                activity = Load.Success(listOf(
                    act("1", "sara", "Attack on Titan: The Final Chapters", MediaType.ANIME, ListStatus.COMPLETED, 10),
                    act("2", "marcus", "Severance", MediaType.TV, ListStatus.WATCHING, null, 1, 10, 240),
                )),
                friends = Load.Success(listOf(Friend("f1", sara, listOf(act("2", "sara", "Shōgun", MediaType.TV, ListStatus.WATCHING, null, 3, 10))))),
                pending = listOf(FriendRequest("r1", julian), FriendRequest("r2", Profile("um", "minht"))),
            ),
            null, {}, {}, {}, noActions,
        )
    }

    @Test fun friendsSocial() = shot("friends_social") {
        val ben = Profile("ub", "ben")
        FriendsContent(
            FriendsUiState(
                activity = Load.Success(listOf(act("1", "sara", "Attack on Titan: The Final Chapters", MediaType.ANIME, ListStatus.COMPLETED, 10))),
                friends = Load.Success(emptyList()),
                social = mapOf("1" to EntrySocial(mapOf("🔥" to 3, "❤️" to 1), setOf("🔥"), commentCount = 2)),
                inbox = listOf(
                    Recommendation("r1", ben, item("7", "Perfect Blue", MediaType.ANIME, 1997, 8.3, "Thriller"), "Trust me on this one", seen = false, createdAt = 0),
                    Recommendation("r2", Profile("us", "sara"), item("8", "Heat", MediaType.MOVIE, 1995, 8.3, "Crime"), null, seen = true, createdAt = 0),
                ),
            ),
            null, {}, {}, {}, noActions,
        )
    }

    private val movieNight = SharedList(
        "l1", "Friday movie night", ownerId = "me", members = listOf(Profile("me", "mo"), Profile("us", "sara"), Profile("ub", "ben")), itemCount = 3,
    )

    @Test fun sharedLists() = shot("shared_lists") {
        SharedListsContent(
            SharedListsUiState(lists = Load.Success(listOf(movieNight, SharedList("l2", "Anime club", "us", listOf(Profile("us", "sara"), Profile("me", "mo")), 12)))),
            {}, {}, {}, {}, {}, { _, _ -> }, {},
        )
    }

    @Test fun sharedList() = shot("shared_list") {
        val items = listOf(
            SharedListItem(item("1", "Heat", MediaType.MOVIE, 1995, 8.3, "Crime"), Profile("us", "sara"), 0),
            SharedListItem(item("2", "Perfect Blue", MediaType.ANIME, 1997, 8.3, "Thriller"), Profile("ub", "ben"), 0),
            SharedListItem(item("3", "Severance", MediaType.TV, 2022, 8.7, "Drama"), null, 0),
        )
        SharedListContent(SharedListUiState(Load.Success(movieNight), Load.Success(items), me = "me"), {}, {}, SharedListActions())
    }

    @Test fun friendProfile() = shot("friend_profile") {
        val theirs = listOf(
            entry("1", "Interstellar", MediaType.MOVIE, ListStatus.WATCHING, 0, 1), entry("2", "Spirited Away", MediaType.MOVIE, ListStatus.COMPLETED, 1, 1),
            entry("3", "Pluto", MediaType.ANIME, ListStatus.PLAN_TO_WATCH, 0, 8),
        )
        val mine = listOf(entry("3", "Pluto", MediaType.ANIME, ListStatus.PLAN_TO_WATCH, 0, 8))
        FriendProfileContent(
            FriendProfileUiState(Load.Success(FriendData(Profile("us", "sara"), theirs, "f1")), StatsCalculator.compute(theirs), StatsCalculator.overlap(mine, theirs)),
            {}, {}, {}, {},
        )
    }

    @Test fun profile() = shot("profile") {
        val entries = listOf(
            entry("1", "A", MediaType.MOVIE, ListStatus.COMPLETED, 1, 1), entry("2", "B", MediaType.TV, ListStatus.WATCHING, 8, 10),
            entry("3", "C", MediaType.ANIME, ListStatus.COMPLETED, 12, 12), entry("4", "D", MediaType.ANIME, ListStatus.PLAN_TO_WATCH, 0, 12),
        ).mapIndexed { i, e -> e.copy(rating = listOf(8, 9, 9, 10)[i]) }
        ProfileContent(
            ProfileUiState(
                streak = 14,
                me = Profile("me", "alexrivera", true, null, "TRACKR-ALEX"), stats = StatsCalculator.compute(entries),
                genres = GenreBreakdown(listOf(GenreShare("Drama", 9), GenreShare("Sci-Fi", 6), GenreShare("Action", 5), GenreShare("Comedy", 3)), counted = 14, watched = 16),
            ),
            {}, {}, {}, {}, {},
        )
    }

    @Test fun loading() = shot("loading") {
        Column(Modifier.fillMaxSize().padding(top = 24.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            PosterCarouselSkeleton()
            ListRowSkeleton()
            ListRowSkeleton()
            ListRowSkeleton()
        }
    }

    @Test fun icon() = shot("icon") {
        Column(
            Modifier.fillMaxSize().padding(48.dp),
            verticalArrangement = Arrangement.spacedBy(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("Adaptive", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Box(
                Modifier.size(108.dp).clip(RoundedCornerShape(24.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(24.dp)),
            ) {
                Image(painterResource(R.drawable.ic_launcher_background), null, Modifier.matchParentSize(), contentScale = ContentScale.FillBounds)
                Image(painterResource(R.drawable.ic_launcher_foreground), null, Modifier.matchParentSize(), contentScale = ContentScale.FillBounds)
            }
            Text("Monochrome", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Box(
                Modifier.size(108.dp).clip(RoundedCornerShape(24.dp)).background(Color(0xFF0A0A0A))
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(24.dp)),
            ) {
                Image(painterResource(R.drawable.ic_launcher_monochrome), null, Modifier.matchParentSize(), contentScale = ContentScale.Fit)
            }
        }
    }
}
