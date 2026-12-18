package com.mediabook.app.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mediabook.app.MediaBookApp
import com.mediabook.app.data.BackupHelper
import com.mediabook.app.data.LinkMetadataFetcher
import com.mediabook.app.data.LockMode
import com.mediabook.app.data.MediaLinkEntity
import com.mediabook.app.data.MediaType
import com.mediabook.app.data.SortMode
import com.mediabook.app.data.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MediaViewModel(app: Application) : AndroidViewModel(app) {

    private val appInstance = app as MediaBookApp
    private val dao = appInstance.database.mediaLinkDao()
    val prefs = appInstance.prefs

    val selectedCategory = MutableStateFlow<MediaType?>(null)
    val showVaultOnly = MutableStateFlow(false)
    val searchQuery = MutableStateFlow("")
    val isCompactGrid = MutableStateFlow(prefs.defaultCompactGrid)
    val sortMode = MutableStateFlow(prefs.sortMode)
    val themeMode = MutableStateFlow(prefs.themeMode)
    val lockMode = MutableStateFlow(prefs.lockMode)
    val biometricEnabled = MutableStateFlow(prefs.biometricEnabled)
    val autoLockSeconds = MutableStateFlow(prefs.autoLockSeconds)
    val secureScreenEnabled = MutableStateFlow(prefs.secureScreenEnabled)
    val defaultSpeed = MutableStateFlow(prefs.defaultSpeed)
    val doubleTapSeekSec = MutableStateFlow(prefs.doubleTapSeekSec)
    val autoPlayNext = MutableStateFlow(prefs.autoPlayNext)

    val activeAudioItem = MutableStateFlow<MediaLinkEntity?>(null)
    val duplicateCandidate = MutableStateFlow<MediaLinkEntity?>(null)
    val toastMessage = MutableStateFlow<String?>(null)

    val allItems: StateFlow<List<MediaLinkEntity>> = dao.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredItems: StateFlow<List<MediaLinkEntity>> = combine(
        allItems,
        selectedCategory,
        searchQuery,
        sortMode,
        showVaultOnly
    ) { items, category, query, sort, vaultOnly ->
        val filtered = items.filter { item ->
            val matchVault = if (vaultOnly) item.isVault else !item.isVault
            val matchCat = category == null || item.mediaType() == category
            val q = query.trim().lowercase()
            val matchQuery = q.isBlank() ||
                item.title.lowercase().contains(q) ||
                item.note.lowercase().contains(q) ||
                item.url.lowercase().contains(q) ||
                item.domain.lowercase().contains(q) ||
                item.formatBadge.lowercase().contains(q)
            matchVault && matchCat && matchQuery
        }
        when (sort) {
            SortMode.NEWEST -> filtered.sortedWith(compareByDescending<MediaLinkEntity> { it.isPinned }.thenByDescending { it.createdAt })
            SortMode.OLDEST -> filtered.sortedWith(compareByDescending<MediaLinkEntity> { it.isPinned }.thenBy { it.createdAt })
            SortMode.TITLE_AZ -> filtered.sortedWith(compareByDescending<MediaLinkEntity> { it.isPinned }.thenBy { it.title.lowercase() })
            SortMode.PINNED -> filtered.sortedWith(compareByDescending<MediaLinkEntity> { it.isPinned }.thenByDescending { it.createdAt })
            SortMode.RECENT_PLAYED -> filtered.sortedWith(compareByDescending<MediaLinkEntity> { it.lastPlayedAt }.thenByDescending { it.createdAt })
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun addLink(rawUrl: String, customTitle: String = "", note: String = "", forceVault: Boolean = false) {
        val url = LinkMetadataFetcher.normalizeUrl(rawUrl)
        if (url.isBlank()) return

        viewModelScope.launch {
            val existing = dao.findByUrl(url)
            if (existing != null) {
                duplicateCandidate.value = existing
                toastMessage.value = "Link already saved"
                return@launch
            }

            val initialType = MediaType.fromUrlExtension(url) ?: MediaType.LINK
            val domain = LinkMetadataFetcher.extractDomain(url)
            val initialItem = MediaLinkEntity(
                url = url,
                title = customTitle.ifBlank { "Fetching title..." },
                thumbnailUrl = if (initialType == MediaType.IMAGE || initialType == MediaType.VIDEO) url else null,
                note = note.trim(),
                type = initialType.name,
                formatBadge = initialType.badge,
                domain = domain,
                isVault = forceVault || showVaultOnly.value
            )
            val id = dao.insert(initialItem)
            toastMessage.value = "Saved to Media Book"

            val meta = LinkMetadataFetcher.fetch(url)
            dao.update(
                initialItem.copy(
                    id = id,
                    title = customTitle.ifBlank { meta.title },
                    thumbnailUrl = meta.thumbnailUrl,
                    type = meta.type.name,
                    formatBadge = meta.formatBadge,
                    domain = meta.domain.ifBlank { domain }
                )
            )
        }
    }

    fun refreshMetadata(item: MediaLinkEntity) {
        viewModelScope.launch {
            toastMessage.value = "Refreshing..."
            val meta = LinkMetadataFetcher.fetch(item.url)
            dao.update(
                item.copy(
                    title = meta.title,
                    thumbnailUrl = meta.thumbnailUrl,
                    type = meta.type.name,
                    formatBadge = meta.formatBadge,
                    domain = meta.domain.ifBlank { item.domain }
                )
            )
            toastMessage.value = "Metadata updated"
        }
    }

    fun updateItem(item: MediaLinkEntity) {
        viewModelScope.launch {
            dao.update(item)
            toastMessage.value = "Updated"
        }
    }

    fun savePlaybackProgress(id: Long, positionMs: Long, durationMs: Long) {
        viewModelScope.launch {
            dao.updateProgress(id, positionMs.coerceAtLeast(0L), durationMs.coerceAtLeast(0L), System.currentTimeMillis())
        }
    }

    fun togglePin(item: MediaLinkEntity) {
        viewModelScope.launch { dao.setPinned(item.id, !item.isPinned) }
    }

    fun pinBulk(ids: List<Long>, pinned: Boolean) {
        viewModelScope.launch {
            dao.setPinnedBulk(ids, pinned)
            toastMessage.value = if (pinned) "Pinned ${ids.size} items" else "Unpinned ${ids.size} items"
        }
    }

    fun moveVaultBulk(ids: List<Long>, toVault: Boolean) {
        viewModelScope.launch {
            dao.setVaultBulk(ids, toVault)
            toastMessage.value = if (toVault) "Moved ${ids.size} to Vault" else "Restored ${ids.size} from Vault"
        }
    }

    fun deleteBulk(ids: List<Long>) {
        viewModelScope.launch {
            dao.deleteByIds(ids)
            toastMessage.value = "Deleted ${ids.size} items"
        }
    }

    fun deleteItem(item: MediaLinkEntity) {
        viewModelScope.launch {
            if (activeAudioItem.value?.id == item.id) activeAudioItem.value = null
            dao.delete(item)
            toastMessage.value = "Deleted"
        }
    }

    fun clearAllLinks() {
        viewModelScope.launch {
            activeAudioItem.value = null
            dao.deleteAll()
            toastMessage.value = "All links cleared"
        }
    }

    fun setSortMode(mode: SortMode) {
        prefs.sortMode = mode
        sortMode.value = mode
    }

    fun setThemeMode(mode: ThemeMode) {
        prefs.themeMode = mode
        themeMode.value = mode
    }

    fun setDefaultGrid(compact: Boolean) {
        prefs.defaultCompactGrid = compact
        isCompactGrid.value = compact
    }

    fun setPlayerDefaults(speed: Float = defaultSpeed.value, seekSec: Int = doubleTapSeekSec.value, autoNext: Boolean = autoPlayNext.value) {
        prefs.defaultSpeed = speed
        prefs.doubleTapSeekSec = seekSec
        prefs.autoPlayNext = autoNext
        defaultSpeed.value = speed
        doubleTapSeekSec.value = seekSec
        autoPlayNext.value = autoNext
    }

    fun configureLock(mode: LockMode, secret: String?) {
        prefs.lockMode = mode
        if (mode == LockMode.NONE) {
            prefs.clearLock()
            biometricEnabled.value = false
        } else if (!secret.isNullOrBlank()) {
            prefs.setSecret(secret)
        }
        lockMode.value = mode
    }

    fun setBiometric(enabled: Boolean) {
        prefs.biometricEnabled = enabled
        biometricEnabled.value = enabled
    }

    fun setAutoLockSeconds(sec: Int) {
        prefs.autoLockSeconds = sec
        autoLockSeconds.value = sec
    }

    fun setSecureScreen(enabled: Boolean) {
        prefs.secureScreenEnabled = enabled
        secureScreenEnabled.value = enabled
    }

    fun exportBackup(uri: Uri) {
        viewModelScope.launch {
            val ok = BackupHelper.exportToUri(getApplication(), uri, dao.getAllOnce())
            toastMessage.value = if (ok) "Backup exported" else "Backup failed"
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

    fun clearDuplicate() {
        duplicateCandidate.value = null
    }

    fun clearToast() {
        toastMessage.value = null
    }
}
