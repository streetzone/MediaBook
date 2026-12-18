package com.mediabook.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "media_links")
data class MediaLinkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val url: String,
    val title: String,
    val thumbnailUrl: String? = null,
    val note: String = "",
    val type: String = MediaType.LINK.name,
    val formatBadge: String = MediaType.LINK.badge,
    val isPinned: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun mediaType(): MediaType = runCatching { MediaType.valueOf(type) }.getOrDefault(MediaType.LINK)
}
