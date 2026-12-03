package com.aistudio.i2universe.update

import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.pm.PackageInfoCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * In-app update check. Reads a small version file from the public repository and
 * offers the download only when it lists a higher versionCode than the installed app.
 * Nothing is installed automatically: the user confirms and downloads the APK themselves.
 */
const val UPDATE_MANIFEST_URL =
    "https://raw.githubusercontent.com/Driss1929/app-apk/main/update.json"

data class UpdateInfo(
    val versionCode: Long,
    val versionName: String,
    val apkUrl: String,
    val notes: String
)

suspend fun fetchUpdateInfo(): UpdateInfo? = withContext(Dispatchers.IO) {
    try {
        val conn = URL(UPDATE_MANIFEST_URL).openConnection() as HttpURLConnection
        conn.connectTimeout = 8000
        conn.readTimeout = 8000
        conn.requestMethod = "GET"
        try {
            if (conn.responseCode != 200) return@withContext null
            val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
            val apkUrl = json.getString("apkUrl")
            if (!apkUrl.startsWith("https://")) return@withContext null
            UpdateInfo(
                versionCode = json.getLong("versionCode"),
                versionName = json.optString("versionName"),
                apkUrl = apkUrl,
                notes = json.optString("notes")
            )
        } finally {
            conn.disconnect()
        }
    } catch (e: Exception) {
        null
    }
}

fun installedVersionCode(context: Context): Long {
    val info = context.packageManager.getPackageInfo(context.packageName, 0)
    return PackageInfoCompat.getLongVersionCode(info)
}

/** Shows the offer on the UI thread, only if the published version is newer. */
fun showUpdateDialogIfNewer(context: Context, info: UpdateInfo) {
    if (info.versionCode <= installedVersionCode(context)) return
    AlertDialog.Builder(context)
        .setTitle("Update available")
        .setMessage("Version ${info.versionName} is ready.\n\n${info.notes}")
        .setPositiveButton("Download") { _, _ ->
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(info.apkUrl))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
        .setNegativeButton("Later", null)
        .show()
}
