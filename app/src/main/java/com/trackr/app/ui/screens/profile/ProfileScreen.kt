package com.trackr.app.ui.screens.profile

import com.trackr.app.domain.util.Usernames
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Dataset
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.trackr.app.domain.model.ProfileStats
import com.trackr.app.domain.util.WatchTime
import com.trackr.app.ui.components.GenreChart
import com.trackr.app.ui.components.RatingDistributionChart
import com.trackr.app.ui.components.StatusBreakdown
import com.trackr.app.ui.components.CollapsedTitleBar
import com.trackr.app.ui.components.PageHeader
import com.trackr.app.ui.components.UserAvatar
import com.trackr.app.ui.components.barCollapse
import java.util.Locale

fun copyToClipboard(context: Context, label: String, text: String) {
    (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText(label, text))
}

fun shareInvite(context: Context, username: String, code: String) {
    val text = "Join me on Trackr! Add me with username \"$username\" or invite code $code."
    context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, text) }, "Share invite"))
}

@Composable
fun ProfileScreen(
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit,
    onSignOut: () -> Unit,
    onOpenWrapped: () -> Unit = {},
    vm: ProfileViewModel = hiltViewModel(),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    ProfileContent(state, onOpenSettings, onOpenAbout, onSignOut, vm::editUsername, vm::resetEdit, onOpenWrapped, insights = { Insights(state.me, state) })
}

@Composable
fun ProfileContent(
    state: ProfileUiState,
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit,
    onSignOut: () -> Unit,
    onEditUsername: (String) -> Unit,
    onResetEdit: () -> Unit,
    onOpenWrapped: () -> Unit = {},
    collapsed: Boolean = false,
    insights: @Composable () -> Unit = {},
) {
    val context = LocalContext.current
    var editing by rememberSaveable { mutableStateOf(false) }
    var confirmSignOut by rememberSaveable { mutableStateOf(false) }
    val me = state.me
    val scroll = rememberScrollState(if (collapsed) 800 else 0)
    val collapse = scroll.barCollapse()
    LaunchedEffect(state.editDone) { if (state.editDone) { editing = false; onResetEdit() } }

    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().verticalScroll(scroll).padding(horizontal = 16.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            PageHeader(
                me?.username ?: "Your profile",
                Modifier.graphicsLayer { alpha = 1f - collapse },
                avatarUrl = me?.avatarUrl,
                onAvatarClick = {},
                horizontalPadding = 0.dp,
                actions = {
                    RoundIcon(Icons.Filled.Share, "Share invite") { me?.let { shareInvite(context, it.username, it.inviteCode) } }
                    RoundIcon(Icons.Filled.Settings, "Settings", onClick = onOpenSettings)
                },
            )

            Column(
                Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.small).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    UserAvatar(me?.avatarUrl, size = 80.dp)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("@${me?.username.orEmpty()}", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${state.stats.total} titles tracked", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Row(
                    Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.extraSmall).padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    MiniStat(state.stats.total.toString(), "Logs")
                    MiniStat(state.stats.ratedCount.toString(), "Ratings")
                    MiniStat((state.stats.statusCounts.values.sum() - (state.stats.statusCounts.entries.firstOrNull { it.key.key == "plan_to_watch" }?.value ?: 0)).toString(), "Started")
                }
            }

            insights()
            WrappedBanner(onOpenWrapped)

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Media Vault", style = MaterialTheme.typography.headlineSmall)
                    Text("Lifetime", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                VaultGrid(state.stats, state.watchTime)
                if (state.streak > 0) Text("${state.streak}-day tracking streak", style = MaterialTheme.typography.bodyMedium)
            }

            Text("Analytics & Trends", style = MaterialTheme.typography.headlineSmall)
            Card("Status Breakdown", "${state.stats.total} cataloged titles") { StatusBreakdown(state.stats.statusCounts) }
            val genres = state.genres
            if (genres.top.isNotEmpty()) {
                Card(
                    "Top Genres",
                    if (genres.counted < genres.watched) "From ${genres.counted} of ${genres.watched} watched titles so far"
                    else "Across ${genres.watched} watched titles",
                ) { GenreChart(genres) }
            }
            Card(
                "Rating Distribution",
                state.stats.averageRating?.let { "Mean score: ${String.format(Locale.US, "%.1f", it)} ★" } ?: "No ratings yet",
            ) { RatingDistributionChart(state.stats.ratingDistribution) }

            Text("Account & Preferences", style = MaterialTheme.typography.headlineSmall)
            Column(
                Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.small),
            ) {
                PrefRow(Icons.Outlined.Edit, "Edit Username", me?.username ?: "", onClick = { editing = true })
                PrefRow(Icons.Outlined.DarkMode, "Theme & Appearance", state.theme.name.lowercase().replaceFirstChar { it.uppercase() }, onClick = onOpenSettings)
                Row(
                    Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    IconBadge(Icons.Outlined.QrCode2)
                    Column(Modifier.weight(1f)) {
                        Text("My Invite Code", style = MaterialTheme.typography.titleSmall)
                        Text("Friends add you with this code or your username", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Row(
                        Modifier.border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.extraSmall)
                            .clickable { me?.let { copyToClipboard(context, "Invite code", it.inviteCode) } }.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(me?.inviteCode ?: "–", style = MaterialTheme.typography.labelLarge)
                        Icon(Icons.Filled.ContentCopy, "Copy invite code", Modifier.size(16.dp))
                    }
                }
                PrefRow(Icons.Outlined.Dataset, "Data Sources & Attribution", "TMDB · AniList", onClick = onOpenAbout)
                PrefRow(Icons.AutoMirrored.Filled.Logout, "Sign Out", "Your list stays safe in the cloud", tint = MaterialTheme.colorScheme.error, onClick = { confirmSignOut = true })
            }
        }
        CollapsedTitleBar(collapse, me?.username ?: "Profile", me?.avatarUrl, {}) {
            RoundIcon(Icons.Filled.Settings, "Settings", onClick = onOpenSettings)
        }
    }

    if (editing) {
        var name by rememberSaveable { mutableStateOf(me?.username.orEmpty()) }
        AlertDialog(
            onDismissRequest = { editing = false; onResetEdit() },
            title = { Text("Edit username") },
            text = {
                OutlinedTextField(
                    name, { name = Usernames.clean(it) }, singleLine = true,
                    isError = state.editError != null, supportingText = { Text(state.editError ?: Usernames.HINT) },
                    shape = MaterialTheme.shapes.medium,
                )
            },
            confirmButton = { Button(onClick = { onEditUsername(name) }, enabled = !state.editBusy && Usernames.isValid(name)) { Text("Save") } },
            dismissButton = { TextButton(onClick = { editing = false; onResetEdit() }) { Text("Cancel") } },
        )
    }
    if (confirmSignOut) AlertDialog(
        onDismissRequest = { confirmSignOut = false },
        title = { Text("Sign out?") },
        text = { Text("Unsynced changes are pushed first when you're online. You can sign back in anytime.") },
        confirmButton = { TextButton(onClick = { confirmSignOut = false; onSignOut() }) { Text("Sign out", color = MaterialTheme.colorScheme.error) } },
        dismissButton = { TextButton(onClick = { confirmSignOut = false }) { Text("Cancel") } },
    )
}

@Composable
private fun RoundIcon(icon: ImageVector, desc: String, onClick: () -> Unit) {
    Box(Modifier.size(36.dp).border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.extraSmall).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(icon, desc, Modifier.size(20.dp))
    }
}

@Composable
private fun MiniStat(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.headlineMedium)
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun VaultGrid(s: ProfileStats, watch: WatchTime.Total) {
    @Composable
    fun Tile(value: String, label: String, tag: String, tagColor: Color, modifier: Modifier) {
        Column(
            modifier.border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.small).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(tag, style = MaterialTheme.typography.labelSmall, color = tagColor)
            Text(value, style = MaterialTheme.typography.headlineMedium)
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Tile(s.moviesWatched.toString(), "Movies Watched", "COMPLETED", MaterialTheme.colorScheme.onSurfaceVariant, Modifier.weight(1f))
            Tile(s.tvShows.toString(), "TV Shows (${s.tvEpisodes} eps)", "TRACKED", MaterialTheme.colorScheme.onSurfaceVariant, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Tile(s.animeTitles.toString(), "Anime (${s.animeEpisodes} eps)", "TRACKED", MaterialTheme.colorScheme.onSurfaceVariant, Modifier.weight(1f))
            // Real runtimes; "ESTIMATE" while some watched titles still use a typical length.
            Tile(
                WatchTime.format(watch.minutes), WatchTime.days(watch.minutes)?.let { "Watch time · $it" } ?: "Watch time",
                if (watch.estimated > 0) "ESTIMATE" else "WATCH TIME", MaterialTheme.colorScheme.onSurfaceVariant, Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun Card(title: String, subtitle: String, content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.small).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        content()
    }
}

@Composable
private fun IconBadge(icon: ImageVector, tint: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    Box(Modifier.size(28.dp), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = tint)
    }
}

@Composable
private fun PrefRow(icon: ImageVector, title: String, subtitle: String, tint: Color = MaterialTheme.colorScheme.onSurface, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        IconBadge(icon, if (tint == MaterialTheme.colorScheme.onSurface) MaterialTheme.colorScheme.onSurfaceVariant else tint)
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = tint)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun WrappedBanner(onClick: () -> Unit) {
    val on = MaterialTheme.colorScheme.onSurface
    Row(
        Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.small)
            .clickable(onClick = onClick).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Column(Modifier.weight(1f)) {
            Text("Your ${java.time.Year.now().value} in review", style = MaterialTheme.typography.titleMedium, color = on)
            Text("What you finished, your top rated and more, ready to share.", style = MaterialTheme.typography.bodySmall, color = on)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = on)
    }
}
