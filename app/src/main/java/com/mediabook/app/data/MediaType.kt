package com.mediabook.app.data

enum class MediaType(val label: String, val badge: String) {
    VIDEO("Video", "MP4"),
    AUDIO("Audio", "MP3"),
    IMAGE("Images", "IMG"),
    PDF("PDF", "PDF"),
    LINK("Links", "WEB");

    companion object {
        fun fromUrlExtension(url: String): MediaType? {
            val clean = url.substringBefore("?").substringBefore("#").lowercase()
            return when {
                clean.endsWith(".mp4") || clean.endsWith(".mkv") || clean.endsWith(".webm") ||
                    clean.endsWith(".mov") || clean.endsWith(".m3u8") || clean.endsWith(".avi") ||
                    clean.endsWith(".3gp") -> VIDEO
                clean.endsWith(".mp3") || clean.endsWith(".wav") || clean.endsWith(".m4a") ||
                    clean.endsWith(".aac") || clean.endsWith(".ogg") || clean.endsWith(".flac") -> AUDIO
                clean.endsWith(".png") || clean.endsWith(".jpg") || clean.endsWith(".jpeg") ||
                    clean.endsWith(".webp") || clean.endsWith(".gif") || clean.endsWith(".bmp") -> IMAGE
                clean.endsWith(".pdf") -> PDF
                else -> null
            }
        }
    }
}
