package com.mediabook.app.ui

import android.content.ClipboardManager
import android.content.Context
import android.content.res.Configuration
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import coil.compose.AsyncImage
import com.mediabook.app.R
import com.mediabook.app.data.MediaLinkEntity
import com.mediabook.app.data.MediaType
import com.mediabook.app.data.SortMode
import com.mediabook.app.ui.theme.AccentBlue

@Composable
fun HomeScreen(
    viewModel: MediaViewModel,
    onOpenVideo: (List<MediaLinkEntity>, Int) -> Unit,
    onOpenImage: (MediaLinkEntity) -> Unit,
    onOpenPdf: (MediaLinkEntity) -> Unit,
    onOpenWeb: (MediaLinkEntity) -> Unit,
    onOpenSettings: () -> Unit,
    onRequestVaultOpen: () -> Unit
) {
    val context = LocalContext.current
    val config = LocalConfiguration.current
    val items by viewModel.filteredItems.collectAsState()
    val selectedCategory by viewModel.selectedCategory.collectAsState()
    val showVaultOnly by viewModel.showVaultOnly.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val isCompactGrid by viewModel.isCompactGrid.collectAsState()
    val sortMode by viewModel.sortMode.collectAsState()
    val activeAudio by viewModel.activeAudioItem.collectAsState()
    val duplicate by viewModel.duplicateCandidate.collectAsState()

    var showAddDialog by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<MediaLinkEntity?>(null) }
    var itemToDelete by remember { mutableStateOf<MediaLinkEntity?>(null) }
    val selectedIds = remember { mutableStateListOf<Long>() }
    val selectionActive = selectedIds.isNotEmpty()

    val columns = if (config.orientation == Configuration.ORIENTATION_LANDSCAPE || isCompactGrid) 5 else 2

    val clipboardUrl = remember(showAddDialog, items.size) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val txt = cm.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()?.trim()
        if (txt != null && (txt.contains("http://") || txt.contains("https://"))) txt else null
    }

    fun openItem(item: MediaLinkEntity) {
        when (item.mediaType()) {
            MediaType.VIDEO -> {
                val videos = items.filter { it.mediaType() == MediaType.VIDEO }
                val idx = videos.indexOfFirst { it.id == item.id }.coerceAtLeast(0)
                onOpenVideo(videos, idx)
            }
            MediaType.AUDIO -> viewModel.activeAudioItem.value = item
            MediaType.IMAGE -> onOpenImage(item)
            MediaType.PDF -> onOpenPdf(item)
            MediaType.LINK -> onOpenWeb(item)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (!selectionActive) {
                FloatingActionButton(
                    onClick = { showAddDialog = true },
                    containerColor = AccentBlue,
                    contentColor = Color.White,
                    shape = CircleShape
                ) {
                    Icon(painter = painterResource(R.drawable.ic_plus), contentDescription = "Add link")
                }
            }
        },
        bottomBar = {
            activeAudio?.let { audioItem ->
                MiniAudioPlayer(item = audioItem, onClose = { viewModel.activeAudioItem.value = null })
            }
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            if (selectionActive) {
                // Multi-select Bulk Action Bar
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    IconButton(onClick = { selectedIds.clear() }) {
                        Icon(painter = painterResource(R.drawable.ic_close), contentDescription = "Cancel", tint = MaterialTheme.colorScheme.onSurface)
                    }
                    Text(
                        text = "${selectedIds.size} selected",
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = {
                        viewModel.pinBulk(selectedIds.toList(), true)
                        selectedIds.clear()
                    }) {
                        Icon(painter = painterResource(R.drawable.ic_pin), contentDescription = "Pin", tint = AccentBlue)
                    }
                    IconButton(onClick = {
                        viewModel.moveVaultBulk(selectedIds.toList(), !showVaultOnly)
                        selectedIds.clear()
                    }) {
                        Icon(painter = painterResource(R.drawable.ic_vault), contentDescription = "Vault", tint = MaterialTheme.colorScheme.onSurface)
                    }
                    IconButton(onClick = {
                        val urls = items.filter { selectedIds.contains(it.id) }.joinToString("\n") { "${it.title}: ${it.url}" }
                        sharePlainText(context, urls, "Share Selected Links")
                        selectedIds.clear()
                    }) {
                        Icon(painter = painterResource(R.drawable.ic_share), contentDescription = "Share Selected", tint = MaterialTheme.colorScheme.onSurface)
                    }
                    IconButton(onClick = {
                        viewModel.deleteBulk(selectedIds.toList())
                        selectedIds.clear()
                    }) {
                        Icon(painter = painterResource(R.drawable.ic_delete), contentDescription = "Delete", tint = Color(0xFFEF4444))
                    }
                }
            } else {
                // Clean Professional Top Bar
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (showVaultOnly) "Media Book Vault" else "Media Book",
                            color = MaterialTheme.colorScheme.onBackground,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${items.size} saved • ${if (columns == 5) "5-col" else "2-col"} • ${sortMode.label}",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp
                        )
                    }

                    // Vault Toggle
                    IconButton(onClick = {
                        if (showVaultOnly) viewModel.showVaultOnly.value = false else onRequestVaultOpen()
                    }) {
                        Icon(
                            painter = painterResource(R.drawable.ic_vault),
                            contentDescription = "Vault",
                            tint = if (showVaultOnly) AccentBlue else MaterialTheme.colorScheme.onBackground
                        )
                    }

                    // Sort Menu
                    Box {
                        IconButton(onClick = { showSortMenu = true }) {
                            Icon(
                                painter = painterResource(R.drawable.ic_sort),
                                contentDescription = "Sort",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
                            SortMode.entries.forEach { mode ->
                                DropdownMenuItem(
                                    text = { Text(mode.label, fontWeight = if (sortMode == mode) FontWeight.Bold else FontWeight.Normal) },
                                    onClick = {
                                        viewModel.setSortMode(mode)
                                        showSortMenu = false
                                    }
                                )
                            }
                        }
                    }

                    // 2 <-> 5 Grid Toggle
                    IconButton(onClick = { viewModel.isCompactGrid.value = !isCompactGrid }) {
                        Icon(
                            painter = painterResource(if (isCompactGrid) R.drawable.ic_grid_2 else R.drawable.ic_grid_5),
                            contentDescription = "Toggle 2/5 Grid",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }

                    // Settings Icon
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            painter = painterResource(R.drawable.ic_settings),
                            contentDescription = "Settings",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            }

            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { viewModel.searchQuery.value = it },
                placeholder = { Text("Search title, domain, note...", fontSize = 14.sp) },
                leadingIcon = {
                    Icon(painter = painterResource(R.drawable.ic_search), contentDescription = null, modifier = Modifier.size(20.dp))
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
            )

            Spacer(Modifier.height(8.dp))

            // Quick Clipboard Banner
            if (clipboardUrl != null && !selectionActive) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .clickable { viewModel.addLink(clipboardUrl) }
                        .padding(horizontal = 12.dp, vertical = 9.dp)
                ) {
                    Icon(painter = painterResource(R.drawable.ic_link), contentDescription = null, tint = AccentBlue, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Save copied link:", color = MaterialTheme.colorScheme.onSurface, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.width(6.dp))
                    Text(clipboardUrl, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                }
            }

            // Auto-Sort Category Tabs
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                FilterChip(
                    selected = selectedCategory == null,
                    onClick = { viewModel.selectedCategory.value = null },
                    label = { Text("All") },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = AccentBlue, selectedLabelColor = Color.White)
                )
                MediaType.entries.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { viewModel.selectedCategory.value = cat },
                        label = { Text(cat.label) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = AccentBlue, selectedLabelColor = Color.White)
                    )
                }
            }

            // Grid
            if (items.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            painter = painterResource(if (showVaultOnly) R.drawable.ic_vault else R.drawable.ic_link),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = if (showVaultOnly) "Vault is empty" else "No links yet",
                            color = MaterialTheme.colorScheme.onBackground,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (showVaultOnly) "Long-press any card to move it into Vault." else "Share any link from Chrome or tap + to add MP4, MP3, JPG, PNG, PDF links.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 13.sp
                        )
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(columns),
                    contentPadding = PaddingValues(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(if (columns == 5) 6.dp else 10.dp),
                    verticalArrangement = Arrangement.spacedBy(if (columns == 5) 6.dp else 12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    itemsIndexed(items, key = { _, it -> it.id }) { _, item ->
                        val isSelected = selectedIds.contains(item.id)
                        MediaGridCard(
                            item = item,
                            compact = columns == 5,
                            selected = isSelected,
                            onTap = {
                                if (selectionActive) {
                                    if (isSelected) selectedIds.remove(item.id) else selectedIds.add(item.id)
                                } else {
                                    openItem(item)
                                }
                            },
                            onLongPress = {
                                if (!isSelected) selectedIds.add(item.id)
                            },
                            onTogglePin = { viewModel.togglePin(item) },
                            onEdit = { editingItem = item },
                            onRefresh = { viewModel.refreshMetadata(item) },
                            onDelete = { itemToDelete = item }
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddLinkDialog(
            onDismiss = { showAddDialog = false },
            onSave = { url, title, note, toVault ->
                viewModel.addLink(url, title, note, toVault)
                showAddDialog = false
            }
        )
    }

    editingItem?.let { item ->
        EditLinkDialog(
            item = item,
            onDismiss = { editingItem = null },
            onSave = { updated ->
                viewModel.updateItem(updated)
                editingItem = null
            }
        )
    }

    duplicate?.let { existing ->
        AlertDialog(
            onDismissRequest = { viewModel.clearDuplicate() },
            title = { Text("Already saved") },
            text = { Text("This link is already in Media Book as:\n${existing.title}") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.clearDuplicate()
                    openItem(existing)
                }) { Text("Open") }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.clearDuplicate() }) { Text("Close") }
            }
        )
    }

    itemToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { itemToDelete = null },
            title = { Text("Delete link?") },
            text = { Text(target.title, maxLines = 2, overflow = TextOverflow.Ellipsis) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteItem(target)
                    itemToDelete = null
                }) { Text("Delete", color = Color(0xFFEF4444)) }
            },
            dismissButton = {
                TextButton(onClick = { itemToDelete = null }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MediaGridCard(
    item: MediaLinkEntity,
    compact: Boolean,
    selected: Boolean,
    onTap: () -> Unit,
    onLongPress: () -> Unit,
    onTogglePin: () -> Unit,
    onEdit: () -> Unit,
    onRefresh: () -> Unit,
    onDelete: () -> Unit
) {
    val type = item.mediaType()
    val iconRes = when (type) {
        MediaType.VIDEO -> R.drawable.ic_video
        MediaType.AUDIO -> R.drawable.ic_audio
        MediaType.IMAGE -> R.drawable.ic_image
        MediaType.PDF -> R.drawable.ic_pdf
        MediaType.LINK -> R.drawable.ic_link
    }
    val progress = if (item.durationMs > 0L && item.lastPositionMs > 0L) {
        (item.lastPositionMs.toFloat() / item.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(if (compact) 8.dp else 14.dp))
            .background(MaterialTheme.colorScheme.surface)
            .then(
                if (selected) Modifier.border(2.dp, AccentBlue, RoundedCornerShape(if (compact) 8.dp else 14.dp))
                else Modifier
            )
            .combinedClickable(onClick = onTap, onLongClick = onLongPress)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(if (compact) 0.85f else 1.25f)
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            if (!item.thumbnailUrl.isNullOrBlank()) {
                AsyncImage(
                    model = item.thumbnailUrl,
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = AccentBlue.copy(alpha = 0.85f),
                    modifier = Modifier.size(if (compact) 24.dp else 38.dp).align(Alignment.Center)
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.45f))))
            )

            if (type == MediaType.VIDEO || type == MediaType.AUDIO) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(if (compact) 26.dp else 40.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.6f))
                        .align(Alignment.Center)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_play),
                        contentDescription = "Play",
                        tint = Color.White,
                        modifier = Modifier.size(if (compact) 14.dp else 22.dp)
                    )
                }
            }

            // Format badge
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(if (compact) 3.dp else 6.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.Black.copy(alpha = 0.72f))
                    .padding(horizontal = if (compact) 4.dp else 6.dp, vertical = 2.dp)
            ) {
                Text(item.formatBadge, color = Color.White, fontSize = if (compact) 8.sp else 10.sp, fontWeight = FontWeight.SemiBold)
            }

            if (selected) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(5.dp)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(AccentBlue)
                ) {
                    Icon(painter = painterResource(R.drawable.ic_check), contentDescription = "Selected", tint = Color.White, modifier = Modifier.size(13.dp))
                }
            } else if (item.isPinned && !compact) {
                Icon(
                    painter = painterResource(R.drawable.ic_pin),
                    contentDescription = "Pinned",
                    tint = AccentBlue,
                    modifier = Modifier.align(Alignment.TopEnd).padding(6.dp).size(16.dp)
                )
            }

            // Resume playback progress bar
            if (progress > 0f) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(Color.White.copy(alpha = 0.3f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress)
                            .height(3.dp)
                            .background(AccentBlue)
                    )
                }
            }
        }

        if (compact) {
            Text(
                text = item.title,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
            )
        } else {
            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                Text(
                    text = item.title,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 17.sp
                )
                if (item.domain.isNotBlank() || item.note.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = item.note.ifBlank { item.domain },
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                val cardCtx = LocalContext.current
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Row {
                        IconButton(onClick = { copyText(cardCtx, item.url, "Link copied") }, modifier = Modifier.size(26.dp)) {
                            Icon(painter = painterResource(R.drawable.ic_copy), contentDescription = "Copy", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
                        }
                        IconButton(onClick = { sharePlainText(cardCtx, item.url, "Share Link") }, modifier = Modifier.size(26.dp)) {
                            Icon(painter = painterResource(R.drawable.ic_share), contentDescription = "Share", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
                        }
                        IconButton(onClick = { openExternally(cardCtx, item.url) }, modifier = Modifier.size(26.dp)) {
                            Icon(painter = painterResource(R.drawable.ic_open_external), contentDescription = "Open Externally", tint = AccentBlue, modifier = Modifier.size(14.dp))
                        }
                    }
                    Row {
                        IconButton(onClick = onEdit, modifier = Modifier.size(26.dp)) {
                            Icon(painter = painterResource(R.drawable.ic_edit), contentDescription = "Edit", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
                        }
                        IconButton(onClick = onTogglePin, modifier = Modifier.size(26.dp)) {
                            Icon(painter = painterResource(R.drawable.ic_pin), contentDescription = "Pin", tint = if (item.isPinned) AccentBlue else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
                        }
                        IconButton(onClick = onDelete, modifier = Modifier.size(26.dp)) {
                            Icon(painter = painterResource(R.drawable.ic_delete), contentDescription = "Delete", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniAudioPlayer(item: MediaLinkEntity, onClose: () -> Unit) {
    val context = LocalContext.current
    var isPlaying by remember { mutableStateOf(true) }
    val player = remember(item.url) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(item.url))
            prepare()
            playWhenReady = true
        }
    }
    DisposableEffect(item.url) { onDispose { player.release() } }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant).padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Icon(painter = painterResource(R.drawable.ic_audio), contentDescription = null, tint = AccentBlue, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(item.title, color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(item.formatBadge, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
        }
        IconButton(onClick = {
            if (player.isPlaying) { player.pause(); isPlaying = false } else { player.play(); isPlaying = true }
        }) {
            Icon(painter = painterResource(if (isPlaying) R.drawable.ic_pause else R.drawable.ic_play), contentDescription = "Play/Pause", tint = MaterialTheme.colorScheme.onSurface)
        }
        IconButton(onClick = onClose) {
            Icon(painter = painterResource(R.drawable.ic_close), contentDescription = "Close", tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun AddLinkDialog(onDismiss: () -> Unit, onSave: (String, String, String, Boolean) -> Unit) {
    var url by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var toVault by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Link to Media Book") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("Paste Link (MP4, MP3, JPG, PDF, Web)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Custom Title (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Note / Tag (optional)") }, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Save in private Vault", modifier = Modifier.weight(1f), fontSize = 13.sp)
                    Switch(checked = toVault, onCheckedChange = { toVault = it })
                }
            }
        },
        confirmButton = {
            Button(onClick = { if (url.isNotBlank()) onSave(url, title, note, toVault) }, colors = ButtonDefaults.buttonColors(containerColor = AccentBlue)) {
                Text("Save & Sort")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun EditLinkDialog(item: MediaLinkEntity, onDismiss: () -> Unit, onSave: (MediaLinkEntity) -> Unit) {
    var title by remember { mutableStateOf(item.title) }
    var note by remember { mutableStateOf(item.note) }
    var selectedType by remember { mutableStateOf(item.mediaType()) }
    var isVault by remember { mutableStateOf(item.isVault) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Link") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val dlgCtx = LocalContext.current
                OutlinedTextField(value = item.url, onValueChange = {}, readOnly = true, singleLine = true, label = { Text("Saved Link") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    TextButton(onClick = { copyText(dlgCtx, item.url, "Link copied") }, modifier = Modifier.weight(1f)) { Text("Copy URL") }
                    TextButton(onClick = { sharePlainText(dlgCtx, item.url, "Share Link") }, modifier = Modifier.weight(1f)) { Text("Share") }
                    TextButton(onClick = { openExternally(dlgCtx, item.url) }, modifier = Modifier.weight(1f)) { Text("Open App") }
                }
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Note / Tag") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    MediaType.entries.forEach { type ->
                        FilterChip(
                            selected = selectedType == type,
                            onClick = { selectedType = type },
                            label = { Text(type.label, fontSize = 12.sp) }
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Keep in private Vault", modifier = Modifier.weight(1f), fontSize = 13.sp)
                    Switch(checked = isVault, onCheckedChange = { isVault = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(item.copy(title = title.ifBlank { item.title }, note = note.trim(), type = selectedType.name, isVault = isVault))
                },
                colors = ButtonDefaults.buttonColors(containerColor = AccentBlue)
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
