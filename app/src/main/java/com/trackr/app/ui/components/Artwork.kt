package com.trackr.app.ui.components

import android.graphics.drawable.BitmapDrawable
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import coil.request.ImageRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Sample a small grid off the UI thread. The text gradient is drawn independently above this tint. */
@Composable
fun BoxScope.Artwork(url: String?, parallax: () -> Float = { 0f }) {
    val context = LocalContext.current
    var image by remember(url) { mutableStateOf<BitmapDrawable?>(null) }
    var tint by remember(url) { mutableStateOf(Color.Transparent) }
    val model = remember(context, url) { ImageRequest.Builder(context).data(url).allowHardware(false).crossfade(true).build() }
    AsyncImage(model, null, Modifier.matchParentSize().graphicsLayer { translationY = parallax() },
        contentScale = ContentScale.Crop, onSuccess = { image = it.result.drawable as? BitmapDrawable })
    LaunchedEffect(image) {
        val bitmap = image?.bitmap ?: return@LaunchedEffect
        tint = withContext(Dispatchers.Default) {
            var r = 0
            var g = 0
            var b = 0
            for (x in 0..7) for (y in 0..7) {
                val pixel = bitmap.getPixel(bitmap.width * (2*x+1) / 16, bitmap.height * (2*y+1) / 16)
                r += android.graphics.Color.red(pixel)
                g += android.graphics.Color.green(pixel)
                b += android.graphics.Color.blue(pixel)
            }
            Color(r/64, g/64, b/64, 52)
        }
    }
    val wash by animateColorAsState(tint, tween(400), label = "artwork")
    Box(Modifier.matchParentSize().background(wash))
}
