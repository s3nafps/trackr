package com.trackr.app.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.material3.LinearProgressIndicator
import com.trackr.app.data.update.ApkInstaller.Transfer
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.trackr.app.BuildConfig
import com.trackr.app.data.update.ApkInstaller
import com.trackr.app.data.update.UpdateInfo

/** "Trackr 1.4.0 is available": Download fetches the APK with the system downloader and opens the installer; the release page is the fallback. */
@Composable
fun UpdateDialog(info: UpdateInfo, onLater: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var transfer by remember(info) { mutableStateOf<Transfer?>(null) }
    var message by remember(info) { mutableStateOf<String?>(null) }
    var busy by remember(info) { mutableStateOf(false) }
    var refresh by remember(info) { mutableIntStateOf(0) }
    LaunchedEffect(info, refresh, busy) {
        if (!busy) do {
            transfer = withContext(Dispatchers.IO) {
                runCatching { ApkInstaller.status(context, info.apkSha256) }.getOrDefault(Transfer.Failed)
            }
            if (transfer is Transfer.Downloading) delay(500)
        } while (transfer is Transfer.Downloading)
    }
    AlertDialog(
        onDismissRequest = onLater,
        icon = { Icon(Icons.Outlined.SystemUpdate, null) },
        title = { Text("Trackr ${info.version} is available") },
        text = {
            // Every release since the installed one, newest first; scrolls when there's a lot.
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("You have version ${BuildConfig.VERSION_NAME}. The new version installs over it and keeps your list.")
                val changes = info.changes.filter { it.items.isNotEmpty() }
                if (changes.isEmpty()) Text("No release notes were provided.")
                when (val current = transfer) {
                    is Transfer.Downloading -> {
                        Text(current.percent?.let { "Downloading · $it%" } ?: "Downloading…")
                        current.percent?.let { LinearProgressIndicator(progress = { it / 100f }) } ?: LinearProgressIndicator()
                    }
                    Transfer.Failed -> Text("Download failed. You can try again.")
                    Transfer.Ready -> Text("Download complete.")
                    else -> Unit
                }
                message?.let { Text(it) }
                changes.forEach { release ->
                    Text(
                        if (changes.size == 1) "What's new" else "What's new in ${release.version}",
                        style = MaterialTheme.typography.titleSmall,
                    )
                    release.items.forEach { Text("• $it", style = MaterialTheme.typography.bodyMedium) }
                }
            }
        },
        confirmButton = {
            val hasAsset = info.apkUrl != null && info.apkSha256 != null
            TextButton(enabled = transfer != null && transfer !is Transfer.Downloading && !busy, onClick = {
                busy = true
                scope.launch {
                    try {
                        message = when {
                            !hasAsset -> {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(info.pageUrl)))
                                null
                            }
                            transfer == Transfer.Ready -> ApkInstaller.install(context, requireNotNull(info.apkSha256))
                            ApkInstaller.download(context, requireNotNull(info.apkUrl), info.version, requireNotNull(info.apkSha256)) -> null
                            else -> "The download couldn't start. Try again."
                        }
                    } catch (e: kotlinx.coroutines.CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        message = "Couldn't open the update. Try again."
                    } finally { busy = false; refresh++ }
                }
            }) { Text(when {
                !hasAsset -> "View release"
                busy -> "Please wait…"
                transfer == Transfer.Ready -> "Install"
                transfer == Transfer.Failed -> "Retry download"
                transfer is Transfer.Downloading -> "Downloading…"
                else -> "Download update"
            }) }
        },
        dismissButton = { TextButton(onClick = onLater) { Text("Later") } },
    )
}
