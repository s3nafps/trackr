package com.trackr.app.ui.screens.home

import androidx.compose.foundation.background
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
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.trackr.app.domain.model.MediaItem
import com.trackr.app.ui.components.UserAvatar
import com.trackr.app.ui.components.metaLine
import com.trackr.app.ui.theme.AppStyle
import com.trackr.app.ui.theme.LocalAppStyle
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
internal fun Spotlight(
    item: MediaItem?,
    inList: Boolean,
    avatarUrl: String?,
    onProfile: () -> Unit,
    onCalendar: () -> Unit,
    onOpen: (MediaItem) -> Unit,
    onAdd: (MediaItem) -> Unit,
) {
    val signal = LocalAppStyle.current == AppStyle.SIGNAL
    val colors = MaterialTheme.colorScheme
    val headerColor = if (signal) colors.onPrimary else colors.onBackground
    Row(
        Modifier.fillMaxWidth().background(if (signal) colors.primary else colors.background)
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            if (signal) "TRACKR" else "Trackr", Modifier.weight(1f),
            style = MaterialTheme.typography.headlineLarge, color = headerColor,
        )
        if (signal) {
            Text(
                LocalDate.now().format(DateTimeFormatter.ofPattern("EEE / d MMM")).uppercase(),
                style = MaterialTheme.typography.labelMedium, color = headerColor,
            )
        }
        IconButton(onClick = onCalendar) {
            Icon(Icons.Outlined.CalendarMonth, "Release calendar", tint = headerColor)
        }
        UserAvatar(avatarUrl, size = 34.dp, onClick = onProfile)
    }
    if (item == null) return
    val ink = if (signal) Color.White else colors.onBackground
    val base = if (signal) Color(0xFF101016) else colors.background
    Box(
        Modifier.fillMaxWidth().heightIn(min = if (signal) 288.dp else 324.dp)
            .background(colors.primaryContainer).clickable(onClickLabel = "View details") { onOpen(item) },
        contentAlignment = Alignment.BottomStart,
    ) {
        AsyncImage(item.backdropUrl ?: item.posterUrl, null, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(
            0f to Color.Transparent, 0.34f to base.copy(alpha = 0.1f),
            0.68f to base.copy(alpha = 0.89f), 1f to base,
        )))
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = if (signal) Alignment.Start else Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Spacer(Modifier.height(106.dp))
            if (signal) {
                Text(
                    "01  /  " + item.type.name, Modifier.background(colors.primary).padding(6.dp, 3.dp),
                    color = colors.onPrimary, style = MaterialTheme.typography.labelSmall,
                )
            }
            Text(
                if (signal) item.title.uppercase() else item.title, color = ink,
                style = if (signal) MaterialTheme.typography.displayLarge else MaterialTheme.typography.displayMedium,
                textAlign = if (signal) TextAlign.Start else TextAlign.Center,
                maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
            Text(
                listOfNotNull(item.metaLine().ifBlank { null }, item.genres.firstOrNull(), item.score?.let { "★ $it" })
                    .joinToString("  ·  "),
                style = MaterialTheme.typography.bodyMedium, color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Button(onClick = { onOpen(item) }, shape = MaterialTheme.shapes.small) {
                    Text(if (inList) "In library" else "View details")
                    Spacer(Modifier.size(6.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, null, Modifier.size(18.dp))
                }
                if (!inList) {
                    IconButton(
                        onClick = { onAdd(item) },
                        modifier = Modifier.background(ink.copy(alpha = 0.16f), MaterialTheme.shapes.small),
                    ) { Icon(Icons.Filled.Add, "Add to library", tint = ink) }
                }
            }
        }
    }
}
