package com.mediabook.app.ui

import android.content.ClipboardManager
import android.content.Context
import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import com.mediabook.app.ui.theme.AccentBlue
import com.mediabook.app.ui.theme.BgDark
import com.mediabook.app.ui.theme.SurfaceDark
import com.mediabook.app.ui.theme.SurfaceElevated
import com.mediabook.app.ui.theme.TextPrimary
import com.mediabook.app.ui.theme.TextSecondary

@Composable
fun HomeScreen(
    viewModel: MediaViewModel,
    onOpenVideo: (List<MediaLinkEntity>, Int) -> Unit,
    onOpenImage: (MediaLinkEntity) -> Unit,
    onOpenPdf: (MediaLinkEntity) -> Unit,
    onOpenWeb: (MediaLinkEntity) -> Unit,
    onExportClick: () -> Unit,
    onImportClick: () -> Unit
) {
    val context = LocalContext.current
    val config = LocalConfiguration.current
    val items by viewModel.filteredItems.collectAsState()
    val selectedCategory by viewModel.selectedCategory.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val isCompactGrid by viewModel.isCompactGrid.collectAsState()
    val activeAudio by viewModel.activeAudioItem.collectAsState()

    var showAddDialog by remember { mutableStateOf(false) }
    var prefillUrl by remember { mutableStateOf("") }
    var itemToDelete by remember { mutableStateOf<MediaLinkEntity?>(null) }

    // 2 columns in portrait (default), 5 columns in landscape OR when compact toggle is ON
    val columns = if (config.orientation == Configuration.ORIENTATION_LANDSCAPE || isCompactGrid) 5 else 2

    val clipboardUrl = remember(showAddDialog) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val txt = cm.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()?.trim()
        if (txt != null && (txt.contains("http://") || txt.contains("https://"))) txt else null
    }

    Scaffold(
        containerColor = BgDark,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    prefillUrl = ""
                    showAddDialog = true
                },
                containerColor = AccentBlue,
                contentColor = Color.White,
                shape = CircleShape
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_plus),
                    contentDescription = "Add link"
                )
            }
        },
        bottomBar = {
            activeAudio?.let { audioItem ->
                MiniAudioPlayer(
                    item = audioItem,
                    onClose = { viewModel.activeAudioItem.value = null }
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Top Bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "MediaBook",
                        color = TextPrimary,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${items.size} saved • ${if (columns == 5) "5-col grid" else "2-col grid"}",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                }

                // Grid 2 <-> 5 Toggle
                IconButton(onClick = { viewModel.isCompactGrid.value = !isCompactGrid }) {
                    Icon(
                        painter = painterResource(if (isCompactGrid) R.drawable.ic_grid_2 else R.drawable.ic_grid_5),
                        contentDescription = "Toggle 2/5 Grid",
                        tint = TextPrimary
                    )
                }

                IconButton(onClick = onExportClick) {
                    Icon(
                        painter = painterResource(R.drawable.ic_backup),
                        contentDescription = "Backup JSON",
                        tint = TextPrimary
                    )
                }

                IconButton(onClick = onImportClick) {
                    Icon(
                        painter = painterResource(R.drawable.ic_restore),
                        contentDescription = "Restore JSON",
                        tint = TextPrimary
                    )
                }
            }

            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { viewModel.searchQuery.value = it },
                placeholder = { Text("Search title, note, format...", color = TextSecondary, fontSize = 14.sp) },
                leadingIcon = {
                    Icon(
                        painter = painterResource(R.drawable.ic_search),
                        contentDescription = null,
                        tint = TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            )

            Spacer(Modifier.height(10.dp))

            // Quick Clipboard Banner
            if (clipboardUrl != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(SurfaceElevated)
                        .clickable {
                            viewModel.addLink(clipboardUrl)
                        }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_link),
                        contentDescription = null,
                        tint = AccentBlue,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Tap to save copied link",
                        color = TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = clipboardUrl,
                        color = TextSecondary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Auto-Sort Category Tabs
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                FilterChip(
                    selected = selectedCategory == null,
                    onClick = { viewModel.selectedCategory.value = null },
                    label = { Text("All") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = AccentBlue,
                        selectedLabelColor = Color.White
                    )
                )
                MediaType.entries.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { viewModel.selectedCategory.value = cat },
                        label = { Text(cat.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AccentBlue,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }

            // Thumbnail Grid (2-col default / 5-col compact & landscape)
            if (items.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            painter = painterResource(R.drawable.ic_link),
                            contentDescription = null,
                            tint = TextSecondary,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "No links yet",
                            color = TextPrimary,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Share any link from Chrome or tap + to add MP4, MP3, JPG, PNG, PDF links.",
                            color = TextSecondary,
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
                        MediaGridCard(
                            item = item,
                            compact = columns == 5,
                            onTap = {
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
                            },
                            onTogglePin = { viewModel.togglePin(item) },
                            onDelete = { itemToDelete = item }
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddLinkDialog(
            initialUrl = prefillUrl,
            onDismiss = { showAddDialog = false },
            onSave = { url, title, note ->
                viewModel.addLink(url, title, note)
                showAddDialog = false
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
                }) {
                    Text("Delete", color = Color(0xFFEF4444))
                }
            },
            dismissButton = {
                TextButton(onClick = { itemToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun MediaGridCard(
    item: MediaLinkEntity,
    compact: Boolean,
    onTap: () -> Unit,
    onTogglePin: () -> Unit,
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

    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(if (compact) 8.dp else 14.dp))
            .background(SurfaceDark)
            .clickable(onClick = onTap)
    ) {
        // Thumbnail Area (direct tap to play/view)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(if (compact) 0.85f else 1.25f)
                .background(SurfaceElevated)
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
                    modifier = Modifier
                        .size(if (compact) 24.dp else 38.dp)
                        .align(Alignment.Center)
                )
            }

            // Subtle dark overlay for badge readability
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.45f))
                        )
                    )
            )

            // Center Play button for Video/Audio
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

            // Format Badge
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(if (compact) 3.dp else 6.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.Black.copy(alpha = 0.72f))
                    .padding(horizontal = if (compact) 4.dp else 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = item.formatBadge,
                    color = Color.White,
                    fontSize = if (compact) 8.sp else 10.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            if (item.isPinned && !compact) {
                Icon(
                    painter = painterResource(R.drawable.ic_pin),
                    contentDescription = "Pinned",
                    tint = AccentBlue,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(16.dp)
                )
            }
        }

        // Title & Actions
        if (compact) {
            Text(
                text = item.title,
                color = TextPrimary,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
            )
        } else {
            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                Text(
                    text = item.title,
                    color = TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 17.sp
                )
                if (item.note.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = item.note,
                        color = TextSecondary,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.End,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    IconButton(onClick = onTogglePin, modifier = Modifier.size(28.dp)) {
                        Icon(
                            painter = painterResource(R.drawable.ic_pin),
                            contentDescription = "Pin",
                            tint = if (item.isPinned) AccentBlue else TextSecondary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                        Icon(
                            painter = painterResource(R.drawable.ic_delete),
                            contentDescription = "Delete",
                            tint = TextSecondary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniAudioPlayer(
    item: MediaLinkEntity,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    var isPlaying by remember { mutableStateOf(true) }

    val player = remember(item.url) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(item.url))
            prepare()
            playWhenReady = true
        }
    }

    DisposableEffect(item.url) {
        onDispose { player.release() }
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .background(SurfaceElevated)
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_audio),
            contentDescription = null,
            tint = AccentBlue,
            modifier = Modifier.size(24.dp)
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.title,
                color = TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = item.formatBadge,
                color = TextSecondary,
                fontSize = 11.sp
            )
        }
        IconButton(onClick = {
            if (player.isPlaying) {
                player.pause()
                isPlaying = false
            } else {
                player.play()
                isPlaying = true
            }
        }) {
            Icon(
                painter = painterResource(if (isPlaying) R.drawable.ic_pause else R.drawable.ic_play),
                contentDescription = "Play/Pause",
                tint = Color.White
            )
        }
        IconButton(onClick = onClose) {
            Icon(
                painter = painterResource(R.drawable.ic_close),
                contentDescription = "Close audio",
                tint = TextSecondary
            )
        }
    }
}

@Composable
private fun AddLinkDialog(
    initialUrl: String,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit
) {
    var url by remember { mutableStateOf(initialUrl) }
    var title by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Link to MediaBook") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("Paste Link (MP4, MP3, JPG, PDF, Web)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Custom Title (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note / Tag (optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (url.isNotBlank()) onSave(url, title, note)
                },
                colors = ButtonDefaults.buttonColors(containerColor = AccentBlue)
            ) {
                Text("Save & Sort")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
