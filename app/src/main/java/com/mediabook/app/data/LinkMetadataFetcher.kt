package com.mediabook.app.data

import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.jsoup.Jsoup
import java.net.URLDecoder
import java.util.concurrent.TimeUnit

data class FetchedLinkMetadata(
    val title: String,
    val thumbnailUrl: String?,
    val type: MediaType,
    val formatBadge: String
)

object LinkMetadataFetcher {

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private const val USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0 Mobile Safari/537.36"

    suspend fun fetch(rawUrl: String): FetchedLinkMetadata = withContext(Dispatchers.IO) {
        val url = normalizeUrl(rawUrl)
        var detectedType = MediaType.fromUrlExtension(url)
        var badge = extractBadge(url, detectedType)

        // If extension is missing, probe Content-Type with a lightweight HEAD request
        if (detectedType == null) {
            val contentType = probeContentType(url)
            detectedType = when {
                contentType?.startsWith("video/") == true -> MediaType.VIDEO
                contentType?.startsWith("audio/") == true -> MediaType.AUDIO
                contentType?.startsWith("image/") == true -> MediaType.IMAGE
                contentType?.contains("application/pdf") == true -> MediaType.PDF
                contentType?.contains("mpegurl") == true -> MediaType.VIDEO
                else -> MediaType.LINK
            }
            badge = extractBadgeFromContentType(contentType, detectedType)
        }

        // Direct media types: image uses itself as thumbnail; video uses Coil VideoFrameDecoder
        if (detectedType == MediaType.VIDEO) {
            return@withContext FetchedLinkMetadata(
                title = cleanTitleFromUrl(url),
                thumbnailUrl = url,
                type = MediaType.VIDEO,
                formatBadge = badge
            )
        }

        if (detectedType == MediaType.IMAGE) {
            return@withContext FetchedLinkMetadata(
                title = cleanTitleFromUrl(url),
                thumbnailUrl = url,
                type = MediaType.IMAGE,
                formatBadge = badge
            )
        }

        if (detectedType == MediaType.AUDIO || detectedType == MediaType.PDF) {
            return@withContext FetchedLinkMetadata(
                title = cleanTitleFromUrl(url),
                thumbnailUrl = null,
                type = detectedType,
                formatBadge = badge
            )
        }

        // Web / Video page: scrape OpenGraph headline & thumbnail with Jsoup
        runCatching {
            val doc = Jsoup.connect(url)
                .userAgent(USER_AGENT)
                .timeout(10000)
                .followRedirects(true)
                .get()

            val ogTitle = doc.select("meta[property=og:title]").attr("content").trim()
            val twitterTitle = doc.select("meta[name=twitter:title]").attr("content").trim()
            val pageTitle = doc.title().trim()
            val title = listOf(ogTitle, twitterTitle, pageTitle).firstOrNull { it.isNotBlank() }
                ?: cleanTitleFromUrl(url)

            val ogImage = doc.select("meta[property=og:image]").firstOrNull()?.absUrl("content").orEmpty()
            val twitterImage = doc.select("meta[name=twitter:image]").firstOrNull()?.absUrl("content").orEmpty()
            val ogVideo = doc.select("meta[property=og:video:url], meta[property=og:video]").attr("content").trim()

            val thumb = listOf(ogImage, twitterImage).firstOrNull { it.isNotBlank() }
            val resolvedType = if (ogVideo.endsWith(".mp4", ignoreCase = true) || ogVideo.endsWith(".m3u8", ignoreCase = true)) {
                MediaType.VIDEO
            } else {
                MediaType.LINK
            }

            FetchedLinkMetadata(
                title = title,
                thumbnailUrl = thumb,
                type = resolvedType,
                formatBadge = if (resolvedType == MediaType.VIDEO) "VIDEO" else "WEB"
            )
        }.getOrElse {
            FetchedLinkMetadata(
                title = cleanTitleFromUrl(url),
                thumbnailUrl = null,
                type = MediaType.LINK,
                formatBadge = "WEB"
            )
        }
    }

    fun normalizeUrl(input: String): String {
        val trimmed = input.trim()
        val match = Regex("https?://\\S+").find(trimmed)?.value
        if (match != null) return match
        return if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) trimmed else "https://$trimmed"
    }

    private fun probeContentType(url: String): String? {
        return runCatching {
            val req = Request.Builder()
                .url(url)
                .head()
                .header("User-Agent", USER_AGENT)
                .build()
            client.newCall(req).execute().use { resp ->
                resp.header("Content-Type")?.lowercase()
            }
        }.getOrNull()
    }

    private fun extractBadge(url: String, type: MediaType?): String {
        val ext = url.substringBefore("?").substringBefore("#").substringAfterLast(".", "").uppercase()
        if (ext.length in 2..4 && ext.all { it.isLetterOrDigit() }) {
            return ext
        }
        return type?.badge ?: "WEB"
    }

    private fun extractBadgeFromContentType(ct: String?, type: MediaType): String {
        if (ct == null) return type.badge
        return when {
            ct.contains("mp4") -> "MP4"
            ct.contains("webm") -> "WEBM"
            ct.contains("mkv") || ct.contains("matroska") -> "MKV"
            ct.contains("mpegurl") -> "HLS"
            ct.contains("mpeg") -> "MP3"
            ct.contains("png") -> "PNG"
            ct.contains("jpeg") || ct.contains("jpg") -> "JPG"
            ct.contains("webp") -> "WEBP"
            ct.contains("gif") -> "GIF"
            ct.contains("pdf") -> "PDF"
            else -> type.badge
        }
    }

    private fun cleanTitleFromUrl(url: String): String {
        return runCatching {
            val uri = Uri.parse(url)
            val seg = uri.lastPathSegment
            if (!seg.isNullOrBlank()) {
                val decoded = URLDecoder.decode(seg, "UTF-8")
                decoded.substringBeforeLast(".")
                    .replace("_", " ")
                    .replace("-", " ")
                    .replace(Regex("\\s+"), " ")
                    .trim()
                    .ifBlank { uri.host ?: url }
            } else {
                uri.host ?: url
            }
        }.getOrDefault(url)
    }
}
