package com.trackr.app.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.outlined.Tune
import com.trackr.app.ui.components.Artwork
import com.trackr.app.ui.components.trackrPressClick
import com.trackr.app.ui.theme.LocalDesign
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.trackr.app.domain.model.MediaItem
import com.trackr.app.ui.components.UserAvatar
import com.trackr.app.ui.components.metaLine
import com.trackr.app.ui.theme.AppStyle
import com.trackr.app.ui.theme.LocalAppStyle
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
internal fun HomeHeader(
    customize: () -> Unit,
    avatarUrl: String?,
    onProfile: () -> Unit,
    onCalendar: () -> Unit,

) {
    val signal = LocalAppStyle.current == AppStyle.SIGNAL
    val colors = MaterialTheme.colorScheme
    val headerColor = if (signal) colors.onPrimary else colors.onBackground
    Row(
        Modifier.fillMaxWidth().background(if (signal) colors.primary else colors.background)
            .padding(start = 16.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            if (signal) "TRACKR" else "Trackr", Modifier.weight(1f),
            style = if (signal) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.headlineLarge,
            color = headerColor,
        )
        if (signal) {
            Text(
                LocalDate.now().format(DateTimeFormatter.ofPattern("EEE / d MMM")).uppercase(),
                style = MaterialTheme.typography.labelMedium, color = headerColor,
            )
        }
        IconButton(onClick = customize) {
            Icon(Icons.Outlined.Tune, "Customize Home", Modifier.size(20.dp), tint = headerColor)
        }
        IconButton(onClick = onCalendar) {
            Icon(Icons.Outlined.CalendarMonth, "Release calendar", Modifier.size(20.dp), tint = headerColor)
        }
        IconButton(onClick = onProfile, modifier = Modifier.semantics { contentDescription = "Profile" }) {
            UserAvatar(avatarUrl, size = 30.dp)
        }
    }
}

@Composable
internal fun Spotlight(
    titles: List<MediaItem>, keys: Set<String>, onOpen: (MediaItem) -> Unit, onAdd: (MediaItem) -> Unit,
) {
    if (titles.isEmpty()) return
    key(LocalAppStyle.current) {
        val pager = rememberPagerState { titles.size }
        Box {
            HorizontalPager(pager, key = { titles[it].key }) { index ->
                val item = titles[index]
                Feature(item, index, item.key in keys, onOpen, onAdd)
            }
            if (titles.size > 1) {
                Row(Modifier.align(Alignment.TopEnd).padding(12.dp)
                    .background(Color.Black.copy(alpha = .55f), MaterialTheme.shapes.small).padding(8.dp, 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    repeat(titles.size) { i ->
                        Box(Modifier.size(if (pager.currentPage == i) 14.dp else 5.dp, 4.dp)
                            .background(Color.White.copy(alpha = if (pager.currentPage == i) 1f else .45f)))
                    }
                }
            }
        }
    }
}

@Composable
private fun Feature(item: MediaItem, index: Int, inList: Boolean, onOpen: (MediaItem) -> Unit, onAdd: (MediaItem) -> Unit) {
    val signal = LocalAppStyle.current == AppStyle.SIGNAL
    val colors = MaterialTheme.colorScheme
    val compact = LocalDesign.current.compact
    val ink = if (signal) Color.White else colors.onBackground
    val base = if (signal && colors.background != Color.Black) Color(0xFF101016) else colors.background
    Box(
        Modifier.testTag("feature-$index").fillMaxWidth().heightIn(min = if (compact) 212.dp else if (signal) 244.dp else 272.dp)
            .background(colors.primaryContainer).trackrPressClick({ onOpen(item) }, "View details", { onAdd(item) }),
        contentAlignment = Alignment.BottomStart,
    ) {
        Artwork(item.backdropUrl ?: item.posterUrl)
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(
            0f to Color.Transparent, 0.25f to base.copy(alpha = 0.1f),
            0.46f to base.copy(alpha = 0.64f),
            0.68f to base.copy(alpha = 0.89f), 1f to base,
        )))
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalAlignment = if (signal) Alignment.Start else Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Spacer(Modifier.height(if (compact) 44.dp else 72.dp))
            if (signal) {
                Text(
                    "0${index + 1}  /  " + item.type.name, Modifier.background(colors.primary).padding(6.dp, 3.dp),
                    color = colors.onPrimary, style = MaterialTheme.typography.labelSmall,
                )
            }
            Text(
                if (signal) item.title.uppercase() else item.title, color = ink,
                style = if (compact) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.displayMedium,
                textAlign = if (signal) TextAlign.Start else TextAlign.Center,
                maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
            Text(
                listOfNotNull(item.metaLine().ifBlank { null }, item.genres.firstOrNull(), item.score?.let { "★ $it" })
                    .joinToString("  ·  "),
                style = MaterialTheme.typography.bodyMedium, color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Keep the touch targets larger than the visible buttons.
                Box(
                    Modifier.heightIn(min = 48.dp).clickable(role = Role.Button) { onOpen(item) },
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        Modifier.clip(MaterialTheme.shapes.small).background(colors.primary)
                            .heightIn(min = 34.dp).padding(horizontal = 14.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            if (inList) "In library" else "View details",
                            style = MaterialTheme.typography.labelMedium, color = colors.onPrimary,
                        )
                        Spacer(Modifier.size(6.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, null, Modifier.size(16.dp), tint = colors.onPrimary)
                    }
                }
                if (!inList) {
                    Box(
                        Modifier.size(48.dp).clickable(role = Role.Button) { onAdd(item) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            Modifier.size(34.dp).background(ink.copy(alpha = 0.18f), MaterialTheme.shapes.small),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Filled.Add, "Add to library", Modifier.size(20.dp), tint = ink)
                        }
                    }
                }
            }
        }
    }
}
