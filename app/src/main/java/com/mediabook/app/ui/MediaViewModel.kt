package com.mediabook.app.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mediabook.app.MediaBookApp
import com.mediabook.app.data.BackupHelper
import com.mediabook.app.data.LinkMetadataFetcher
import com.mediabook.app.data.MediaLinkEntity
import com.mediabook.app.data.MediaType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MediaViewModel(app: Application) : AndroidViewModel(app) {

    private val dao = (app as MediaBookApp).database.mediaLinkDao()

    val selectedCategory = MutableStateFlow<MediaType?>(null) // null = All
    val searchQuery = MutableStateFlow("")
    val isCompactGrid = MutableStateFlow(false) // false = 2-col, true = 5-col
    val activeAudioItem = MutableStateFlow<MediaLinkEntity?>(null)
    val toastMessage = MutableStateFlow<String?>(null)

    val allItems: StateFlow<List<MediaLinkEntity>> = dao.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredItems: StateFlow<List<MediaLinkEntity>> = combine(
        allItems,
        selectedCategory,
        searchQuery
    ) { items, category, query ->
        items.filter { item ->
            val matchCat = category == null || item.mediaType() == category
            val q = query.trim().lowercase()
            val matchQuery = q.isBlank() ||
                item.title.lowercase().contains(q) ||
                item.note.lowercase().contains(q) ||
                item.url.lowercase().contains(q) ||
                item.formatBadge.lowercase().contains(q)
            matchCat && matchQuery
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun addLink(rawUrl: String, customTitle: String = "", note: String = "") {
        val url = LinkMetadataFetcher.normalizeUrl(rawUrl)
        if (url.isBlank()) return

        viewModelScope.launch {
            val initialType = MediaType.fromUrlExtension(url) ?: MediaType.LINK
            val initialItem = MediaLinkEntity(
                url = url,
                title = customTitle.ifBlank { "Fetching title..." },
                thumbnailUrl = if (initialType == MediaType.IMAGE || initialType == MediaType.VIDEO) url else null,
                note = note.trim(),
                type = initialType.name,
                formatBadge = initialType.badge
            )
            val id = dao.insert(initialItem)
            toastMessage.value = "Link saved"

            // Auto-fetch headline, thumbnail & Content-Type in background
            val meta = LinkMetadataFetcher.fetch(url)
            dao.update(
                initialItem.copy(
                    id = id,
                    title = customTitle.ifBlank { meta.title },
                    thumbnailUrl = meta.thumbnailUrl,
                    type = meta.type.name,
                    formatBadge = meta.formatBadge
                )
            )
        }
    }

    fun togglePin(item: MediaLinkEntity) {
        viewModelScope.launch {
            dao.setPinned(item.id, !item.isPinned)
        }
    }

    fun deleteItem(item: MediaLinkEntity) {
        viewModelScope.launch {
            if (activeAudioItem.value?.id == item.id) activeAudioItem.value = null
            dao.delete(item)
            toastMessage.value = "Deleted"
        }
    }

    fun exportBackup(uri: Uri) {
        viewModelScope.launch {
            val ok = BackupHelper.exportToUri(getApplication(), uri, dao.getAllOnce())
            toastMessage.value = if (ok) "Backup saved" else "Backup failed"
        }
    }

    fun importBackup(uri: Uri) {
        viewModelScope.launch {
            val items = BackupHelper.importFromUri(getApplication(), uri)
            if (items.isNotEmpty()) {
                dao.insertAll(items)
                toastMessage.value = "Imported ${items.size} links"
            } else {
                toastMessage.value = "No valid links found"
            }
        }
    }

    fun clearToast() {
        toastMessage.value = null
    }
}
