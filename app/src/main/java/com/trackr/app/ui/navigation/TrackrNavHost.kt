package com.trackr.app.ui.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.trackr.app.data.repository.SearchFilter
import com.trackr.app.domain.model.MediaItem
import com.trackr.app.domain.model.MediaType
import com.trackr.app.ui.screens.detail.DetailScreen
import com.trackr.app.ui.screens.home.HomeScreen
import com.trackr.app.ui.screens.friends.FriendProfileScreen
import com.trackr.app.ui.screens.friends.FriendsScreen
import com.trackr.app.ui.screens.mylist.MyListScreen
import com.trackr.app.ui.screens.profile.AboutScreen
import com.trackr.app.ui.screens.profile.AccountDeletion
import com.trackr.app.ui.screens.profile.ImportExportScreen
import com.trackr.app.ui.screens.profile.WrappedScreen
import com.trackr.app.ui.screens.social.SharedListScreen
import com.trackr.app.ui.screens.social.SharedListsScreen
import com.trackr.app.ui.screens.profile.ProfileScreen
import com.trackr.app.ui.screens.profile.SettingsScreen
import com.trackr.app.ui.screens.search.SearchScreen
import com.trackr.app.ui.screens.calendar.CalendarScreen
import com.trackr.app.ui.theme.AppStyle
import com.trackr.app.ui.theme.LocalAppStyle

/** Switch top-level tab. [restore] = false when the destination must honour fresh arguments (Explore / See all). */
private fun NavHostController.goTop(route: String, restore: Boolean = true) = navigate(route) {
    popUpTo(graph.findStartDestination().id) { saveState = true }
    launchSingleTop = true
    restoreState = restore
}

@Composable
fun TrackrNavHost(
    onStyle: (AppStyle) -> Unit,
    onSignOut: () -> Unit = {},
    deletion: AccountDeletion = AccountDeletion(),
    openTarget: DetailTarget? = null,
    onTargetOpened: () -> Unit = {},
    openFriends: Boolean = false,
    onFriendsOpened: () -> Unit = {},
) {
    val nav = rememberNavController()
    LaunchedEffect(openTarget) {
        openTarget?.let { nav.navigate(Routes.detail(it.source, it.type, it.id)); onTargetOpened() }
    }
    LaunchedEffect(openFriends) {
        if (openFriends) { nav.goTop(Routes.FRIENDS); onFriendsOpened() }
    }
    val entry by nav.currentBackStackEntryAsState()
    val dest = entry?.destination
    val activeTab = TopLevel.entries.firstOrNull { tab ->
        dest?.hierarchy?.any { it.route == tab.pattern } == true
    }

    fun openDetail(item: MediaItem) = nav.navigate(Routes.detail(item.source.key, item.type.key, item.externalId))

    val immersive = dest?.route == Routes.DETAIL && LocalAppStyle.current == AppStyle.CINEMA
    Scaffold(
        contentWindowInsets = if (immersive) ScaffoldDefaults.contentWindowInsets.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
            else ScaffoldDefaults.contentWindowInsets,
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (activeTab != null) {
                TrackrBottomBar(activeTab) { nav.goTop(it.route) }
            }
        },
    ) { padding ->
        val fade = tween<Float>(180)
        NavHost(
            nav,
            startDestination = Routes.HOME,
            // Screens also handle system bars when rendered outside this scaffold.
            modifier = Modifier.padding(padding).consumeWindowInsets(padding),
            enterTransition = { fadeIn(fade) },
            exitTransition = { fadeOut(fade) },
            popEnterTransition = { fadeIn(fade) },
            popExitTransition = { fadeOut(fade) },
        ) {
            composable(Routes.HOME) {
                HomeScreen(
                    onOpenDetail = ::openDetail,
                    onOpenEntry = { s, t, id -> nav.navigate(Routes.detail(s, t, id)) },
                    onCalendar = { nav.navigate(Routes.CALENDAR) },
                    onSeeAllWatching = { nav.goTop(Routes.myList("watching"), restore = false) },
                    onExplore = { type ->
                        nav.goTop(Routes.search(when (type) { MediaType.MOVIE -> SearchFilter.MOVIES; MediaType.TV -> SearchFilter.TV; MediaType.ANIME -> SearchFilter.ANIME; null -> SearchFilter.ALL }.name), restore = false)
                    },
                    onOpenProfile = { nav.goTop(Routes.PROFILE) },
                )
            }
            composable(
                Routes.SEARCH_PATTERN,
                arguments = listOf(navArgument("filter") { type = NavType.StringType; nullable = true; defaultValue = null }),
            ) { be ->
                val f = be.arguments?.getString("filter")?.let { runCatching { SearchFilter.valueOf(it) }.getOrNull() }
                SearchScreen(initialFilter = f, onOpenDetail = ::openDetail, onOpenProfile = { nav.goTop(Routes.PROFILE) })
            }
            composable(
                Routes.DETAIL,
                enterTransition = { fadeIn(tween(200)) + scaleIn(tween(260), initialScale = .94f) },
                popExitTransition = { fadeOut(tween(160)) + scaleOut(tween(180), targetScale = .96f) },
                arguments = listOf(
                    navArgument("source") { type = NavType.StringType },
                    navArgument("type") { type = NavType.StringType },
                    navArgument("id") { type = NavType.StringType },
                ),
            ) {
                DetailScreen(onBack = { nav.popBackStack() }, onOpenItem = { openDetail(it) }, onOpenSharedLists = { nav.navigate(Routes.SHARED_LISTS) })
            }
            composable(
                Routes.MY_LIST,
                arguments = listOf(navArgument("status") { type = NavType.StringType; nullable = true; defaultValue = null }),
            ) {
                MyListScreen(
                    onOpenEntry = { e -> nav.navigate(Routes.detail(e.source.key, e.mediaType.key, e.externalId)) },
                    onOpenProfile = { nav.goTop(Routes.PROFILE) },
                    onDiscover = { nav.goTop(Routes.SEARCH) },
                    onOpenCalendar = { nav.navigate(Routes.CALENDAR) },
                )
            }
            composable(Routes.CALENDAR) {
                CalendarScreen(onBack = { nav.popBackStack() }, onOpen = { s, t, id -> nav.navigate(Routes.detail(s, t, id)) })
            }
            composable(Routes.FRIENDS) {
                FriendsScreen(
                    onOpenFriend = { nav.navigate(Routes.friend(it)) },
                    onOpenDetail = { a -> nav.navigate(Routes.detail(a.source.key, a.mediaType.key, a.externalId)) },
                    onOpenProfile = { nav.goTop(Routes.PROFILE) },
                    onOpenTitle = { openDetail(it) },
                    onOpenSharedLists = { nav.navigate(Routes.SHARED_LISTS) },
                )
            }
            composable(
                Routes.FRIEND_PROFILE,
                arguments = listOf(navArgument("userId") { type = NavType.StringType }),
            ) {
                FriendProfileScreen(
                    onBack = { nav.popBackStack() },
                    onOpenEntry = { e -> nav.navigate(Routes.detail(e.source.key, e.mediaType.key, e.externalId)) },
                )
            }
            composable(Routes.PROFILE) {
                ProfileScreen(
                    onOpenSettings = { nav.navigate(Routes.SETTINGS) },
                    onOpenAbout = { nav.navigate(Routes.ABOUT) },
                    onSignOut = onSignOut,
                    onOpenWrapped = { nav.navigate(Routes.WRAPPED) },
                )
            }
            composable(Routes.SETTINGS) {
                SettingsScreen(
                    onStyle = onStyle,
                    onBack = { nav.popBackStack() }, onOpenAbout = { nav.navigate(Routes.ABOUT) }, onSignOut = onSignOut, deletion = deletion,
                    onOpenImportExport = { nav.navigate(Routes.IMPORT_EXPORT) },
                )
            }
            composable(Routes.IMPORT_EXPORT) { ImportExportScreen(onBack = { nav.popBackStack() }) }
            composable(Routes.WRAPPED) { WrappedScreen(onBack = { nav.popBackStack() }) }
            composable(Routes.SHARED_LISTS) {
                SharedListsScreen(onBack = { nav.popBackStack() }, onOpenList = { nav.navigate(Routes.sharedList(it)) })
            }
            composable(Routes.SHARED_LIST, arguments = listOf(navArgument("id") { type = NavType.StringType })) {
                SharedListScreen(onBack = { nav.popBackStack() }, onOpenTitle = { openDetail(it) })
            }
            composable(Routes.ABOUT) { AboutScreen(onBack = { nav.popBackStack() }) }
        }
    }
}

@Composable
internal fun TrackrBottomBar(activeTab: TopLevel, onSelect: (TopLevel) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val signal = LocalAppStyle.current == AppStyle.SIGNAL
    Column(Modifier.background(colors.background).windowInsetsPadding(NavigationBarDefaults.windowInsets)) {
        HorizontalDivider(color = if (signal) colors.primary else colors.outline)
        Row(Modifier.fillMaxWidth().selectableGroup()) {
            TopLevel.entries.forEach { tab ->
                val selected = tab == activeTab
                val tint = when {
                    !selected -> colors.onSurfaceVariant
                    signal -> colors.onPrimary
                    else -> colors.primary
                }
                Column(
                    Modifier.weight(1f).heightIn(min = 56.dp)
                        .background(if (selected && signal) colors.primary else colors.background)
                        .selectable(selected, role = Role.Tab) { onSelect(tab) }
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
                ) {
                    Icon(tab.icon, null, Modifier.size(20.dp), tint = tint)
                    Text(
                        tab.label, style = MaterialTheme.typography.labelSmall, color = tint,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
