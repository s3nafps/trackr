package com.trackr.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.trackr.app.domain.model.ListEntry
import com.trackr.app.domain.model.ListStatus
import com.trackr.app.domain.model.MediaType
import com.trackr.app.domain.util.AiredProgress
import com.trackr.app.domain.util.SeasonProgress

@Composable
internal fun SignalTicket(
    entry: ListEntry,
    seasons: List<Int>,
    aired: Int?,
    onClick: () -> Unit,
    onPlusOne: () -> Unit,
    modifier: Modifier = Modifier,
    airsIn: String? = null,
    menu: @Composable () -> Unit = {},
    hold: (() -> Unit)? = null,
) {
    val compact = com.trackr.app.ui.theme.LocalDesign.current.compact
    val paper = Color(0xFFF6F3E7)
    val ink = Color(0xFF17181B)
    val canvas = MaterialTheme.colorScheme.background
    val limit = AiredProgress.ceiling(entry.totalEpisodes, aired)
    val canLog = entry.status == ListStatus.WATCHING && entry.mediaType != MediaType.MOVIE &&
        (limit == null || entry.progress < limit)
    Row(
        modifier.background(paper).trackrPressClick(onClick, hold = hold).drawWithContent {
            drawContent()
            val radius = 6.dp.toPx()
            drawCircle(canvas, radius, Offset(0f, center.y))
            drawCircle(canvas, radius, Offset(size.width, center.y))
        }.padding(end = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        PosterImage(entry.posterUrl, Modifier.width(if (compact) 60.dp else 76.dp), aspect = 0.78f)
        Column(Modifier.weight(1f).padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                entry.title.uppercase(), color = ink, style = MaterialTheme.typography.titleLarge,
                maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
            val status = when {
                canLog -> "Next " + SeasonProgress.label(entry.progress + 1, entry.totalEpisodes, seasons)
                entry.isCaughtUp(aired) -> "Caught up"
                else -> entry.status.label
            }
            Text(
                listOfNotNull(status, entry.rating?.let { "$it/10" }).joinToString("  /  "),
                style = MaterialTheme.typography.labelMedium, fontFamily = FontFamily.Monospace, color = ink,
            )
            if (entry.totalEpisodes != null && entry.progress > 0) TrackrProgressBar(entry.fraction, color = ink, track = ink.copy(alpha = .18f))
            if (airsIn != null) Text(airsIn, style = MaterialTheme.typography.bodySmall, color = ink)
        }
        Box(Modifier.width(1.dp).height(76.dp).drawWithContent {
            drawLine(
                ink.copy(alpha = 0.45f), Offset.Zero, Offset(0f, size.height), strokeWidth = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 3.dp.toPx())),
            )
        })
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            menu()
            if (canLog) {
                IconButton(onClick = onPlusOne) { Icon(Icons.Filled.Add, "Log one episode of ${entry.title}", tint = ink) }
            } else {
                Text(entry.mediaType.name, style = MaterialTheme.typography.labelSmall, color = ink, modifier = Modifier.padding(4.dp))
            }
        }
    }
}
