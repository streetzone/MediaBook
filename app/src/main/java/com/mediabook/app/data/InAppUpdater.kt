package com.mediabook.app.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.mediabook.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

data class AppUpdateInfo(
    val tagName: String,
    val title: String,
    val notes: String,
    val apkUrl: String,
    val remoteVersionCode: Int
)

object InAppUpdater {

    private const val REPO_LATEST_API = "https://api.github.com/repos/streetzone/MediaBook/releases/latest"

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    suspend fun checkForUpdate(): AppUpdateInfo? = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url(REPO_LATEST_API)
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "MediaBook-Android-Updater")
                .build()

            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext null
                val body = resp.body?.string() ?: return@withContext null
                val json = JSONObject(body)
                val tag = json.optString("tag_name", "").trim()
                val title = json.optString("name", tag).ifBlank { tag }
                val notes = json.optString("body", "New update available.")

                val assets = json.optJSONArray("assets") ?: return@withContext null
                var apkUrl = ""
                for (i in 0 until assets.length()) {
                    val a = assets.getJSONObject(i)
                    val name = a.optString("name", "")
                    if (name.endsWith(".apk", ignoreCase = true)) {
                        apkUrl = a.optString("browser_download_url", "")
                        break
                    }
                }
                if (apkUrl.isBlank()) return@withContext null

                val remoteBuildNum = extractBuildNumber(tag)
                val localBuildNum = BuildConfig.VERSION_CODE
                if (remoteBuildNum > localBuildNum || (tag.isNotBlank() && tag != "v${BuildConfig.VERSION_NAME}")) {
                    if (remoteBuildNum >= localBuildNum || localBuildNum <= 5) {
                        AppUpdateInfo(
                            tagName = tag,
                            title = title,
                            notes = notes,
                            apkUrl = apkUrl,
                            remoteVersionCode = remoteBuildNum
                        )
                    } else null
                } else null
            }
        }.getOrNull()
    }

    suspend fun downloadApk(
        context: Context,
        url: String,
        onProgress: (Int) -> Unit
    ): File? = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.cacheDir, "updates").apply { mkdirs() }
            val outFile = File(dir, "MediaBook-update.apk")
            if (outFile.exists()) outFile.delete()

            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "MediaBook-Android-Updater")
                .build()

            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext null
                val body = resp.body ?: return@withContext null
                val total = body.contentLength()
                var readTotal = 0L
                val buf = ByteArray(8192)
                body.byteStream().use { input ->
                    outFile.outputStream().use { output ->
                        while (true) {
                            val r = input.read(buf)
                            if (r == -1) break
                            output.write(buf, 0, r)
                            readTotal += r
                            if (total > 0) {
                                val pct = ((readTotal * 100L) / total).toInt().coerceIn(0, 100)
                                withContext(Dispatchers.Main) { onProgress(pct) }
                            }
                        }
                    }
                }
            }
            outFile
        }.getOrNull()
    }

    fun installApk(context: Context, apkFile: File) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
            val settingsIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(settingsIntent)
            return
        }

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    private fun extractBuildNumber(tag: String): Int {
        // Matches tags like v4.1.12 -> 12
        val lastNum = Regex("(\\d+)$").find(tag)?.groupValues?.get(1)
        return lastNum?.toIntOrNull() ?: 0
    }
}
