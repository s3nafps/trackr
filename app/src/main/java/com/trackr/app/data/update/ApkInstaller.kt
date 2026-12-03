package com.trackr.app.data.update

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.provider.Settings
import java.io.File
import java.security.MessageDigest

/**
 * Downloads a release APK with the system downloader (its progress shows in the notifications) and opens the installer
 * once it's done. The first time, Android asks the user to allow installs from Trackr.
 *
 * Only the download this started is installed, and only when the file matches the SHA-256 GitHub publishes for it.
 */
object ApkInstaller {
    private const val TITLE = "Trackr update"
    private const val APK_TYPE = "application/vnd.android.package-archive"
    private const val PREFS = "apk-update"
    private const val KEY_ID = "download_id"
    private const val KEY_SHA256 = "sha256"

    sealed interface Transfer {
        data object Idle : Transfer
        data class Downloading(val percent: Int?) : Transfer
        data object Ready : Transfer
        data object Failed : Transfer
    }

    fun status(context: Context, digest: String?): Transfer {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (digest == null || digest.lowercase() != prefs.getString(KEY_SHA256, null)) return Transfer.Idle
        val id = prefs.getLong(KEY_ID, -1L)
        val dm = context.getSystemService(DownloadManager::class.java)
        return dm.query(DownloadManager.Query().setFilterById(id))?.use { cursor ->
            if (!cursor.moveToFirst()) return@use Transfer.Failed
            fun number(column: String) = cursor.getLong(cursor.getColumnIndexOrThrow(column))
            when (number(DownloadManager.COLUMN_STATUS).toInt()) {
                DownloadManager.STATUS_SUCCESSFUL -> Transfer.Ready
                DownloadManager.STATUS_FAILED -> Transfer.Failed
                else -> {
                    val total = number(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)
                    val bytes = number(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)
                    Transfer.Downloading(if (total > 0) (100 * bytes / total).toInt().coerceIn(0, 100) else null)
                }
            }
        } ?: Transfer.Failed
    }

    /** False when the download couldn't start, so the caller can fall back to the browser. */
    fun download(context: Context, url: String, version: String, sha256: String): Boolean = runCatching {
        val name = "trackr-$version.apk"
        // A finished download from an earlier try would otherwise block this one.
        File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), name).delete()
        val request = DownloadManager.Request(Uri.parse(url))
            .setTitle(TITLE)
            .setDescription("Trackr $version")
            .setMimeType(APK_TYPE)
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setDestinationInExternalFilesDir(context, Environment.DIRECTORY_DOWNLOADS, name)
        val id = context.getSystemService(DownloadManager::class.java).enqueue(request)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putLong(KEY_ID, id)
            .putString(KEY_SHA256, sha256.lowercase())
            .apply()
        true
    }.getOrDefault(false)

    /** Called by the foreground dialog after the user taps Install. Hash off the UI thread. */
    suspend fun install(context: Context, digest: String): String? {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (prefs.getString(KEY_SHA256, null) != digest.lowercase()) return "Download the update again."
        val id = prefs.getLong(KEY_ID, -1L)
        val dm = context.getSystemService(DownloadManager::class.java)
        val uri = dm.getUriForDownloadedFile(id) ?: return "The download is unavailable."
        val verified = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { sha256Of(context, uri) == digest.lowercase() }
        if (!verified) {
            dm.remove(id)
            return "The file could not be verified. Download it again."
        }
        if (!context.packageManager.canRequestPackageInstalls()) {
            context.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}")))
            return "Allow installs from Trackr, then return and tap Install."
        }
        context.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri, APK_TYPE)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
        return null
    }

    /** The file's SHA-256 in lowercase hex, or null when it can't be read. */
    private fun sha256Of(context: Context, uri: Uri): String? = runCatching {
        val input = context.contentResolver.openInputStream(uri) ?: return@runCatching null
        val digest = MessageDigest.getInstance("SHA-256")
        input.use { stream ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val read = stream.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
            }
        }
        digest.digest().joinToString("") { "%02x".format(it) }
    }.getOrNull()
}
