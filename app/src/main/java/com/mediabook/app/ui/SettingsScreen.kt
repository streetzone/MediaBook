package com.mediabook.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mediabook.app.R
import com.mediabook.app.data.LockMode
import com.mediabook.app.data.ThemeMode
import com.mediabook.app.ui.theme.AccentBlue
import java.io.File

@Composable
fun SettingsScreen(
    viewModel: MediaViewModel,
    onClose: () -> Unit,
    onSetupLock: (LockMode) -> Unit,
    onExportClick: () -> Unit,
    onImportClick: () -> Unit,
    onCheckUpdate: () -> Unit
) {
    val context = LocalContext.current
    val themeMode by viewModel.themeMode.collectAsState()
    val defaultCompact by viewModel.isCompactGrid.collectAsState()
    val lockMode by viewModel.lockMode.collectAsState()
    val biometricEnabled by viewModel.biometricEnabled.collectAsState()
    val autoLockSec by viewModel.autoLockSeconds.collectAsState()
    val secureScreen by viewModel.secureScreenEnabled.collectAsState()
    val defaultSpeed by viewModel.defaultSpeed.collectAsState()
    val doubleTapSec by viewModel.doubleTapSeekSec.collectAsState()
    val autoPlayNext by viewModel.autoPlayNext.collectAsState()

    var cacheSizeLabel by remember { mutableStateOf(formatCacheSize(context.cacheDir)) }
    var showClearAllDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 8.dp, vertical = 12.dp)
        ) {
            IconButton(onClick = onClose) {
                Icon(
                    painter = painterResource(R.drawable.ic_back),
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = "Settings",
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            // 1. Appearance
            SectionCard(title = "Appearance") {
                Text("Theme", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = themeMode == mode,
                            onClick = { viewModel.setThemeMode(mode) },
                            label = { Text(mode.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AccentBlue,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                ToggleRow(
                    title = "Default 5-column compact grid",
                    subtitle = "Portrait starts in 5-col instead of 2-col",
                    checked = defaultCompact,
                    onCheckedChange = { viewModel.setDefaultGrid(it) }
                )
            }

            // 2. Privacy & App Lock
            SectionCard(title = "Privacy & App Lock") {
                Text("Lock Type", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LockMode.entries.forEach { mode ->
                        FilterChip(
                            selected = lockMode == mode,
                            onClick = {
                                if (mode == LockMode.NONE) {
                                    viewModel.configureLock(LockMode.NONE, null)
                                } else {
                                    onSetupLock(mode)
                                }
                            },
                            label = { Text(mode.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AccentBlue,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
                if (lockMode != LockMode.NONE) {
                    Spacer(Modifier.height(4.dp))
                    ToggleRow(
                        title = "Biometric Unlock",
                        subtitle = "Fingerprint / Face unlock fallback",
                        checked = biometricEnabled,
                        onCheckedChange = { viewModel.setBiometric(it) }
                    )
                    Text("Auto-lock Timeout", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(0 to "Instant", 30 to "30s", 60 to "1m", 300 to "5m").forEach { (sec, label) ->
                            FilterChip(
                                selected = autoLockSec == sec,
                                onClick = { viewModel.setAutoLockSeconds(sec) },
                                label = { Text(label, fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AccentBlue,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                ToggleRow(
                    title = "Hide App Preview & Screenshots",
                    subtitle = "Protects links in Recents (FLAG_SECURE)",
                    checked = secureScreen,
                    onCheckedChange = { viewModel.setSecureScreen(it) }
                )
            }

            // 3. Player Defaults
            SectionCard(title = "Player Defaults") {
                Text("Default Playback Speed", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { spd ->
                        FilterChip(
                            selected = defaultSpeed == spd,
                            onClick = { viewModel.setPlayerDefaults(speed = spd) },
                            label = { Text("${spd}x", fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AccentBlue,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text("Double-Tap Seek Duration", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(5, 10, 15).forEach { sec ->
                        FilterChip(
                            selected = doubleTapSec == sec,
                            onClick = { viewModel.setPlayerDefaults(seekSec = sec) },
                            label = { Text("${sec}s") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AccentBlue,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                ToggleRow(
                    title = "Auto-play next video",
                    subtitle = "Automatically play next saved video when finished",
                    checked = autoPlayNext,
                    onCheckedChange = { viewModel.setPlayerDefaults(autoNext = it) }
                )
            }

            // 4. Backup & Storage
            SectionCard(title = "Library & Backup") {
                ActionRow(
                    icon = R.drawable.ic_backup,
                    title = "Check for App Updates",
                    subtitle = "Download & install latest GitHub Release",
                    onClick = onCheckUpdate
                )
                ActionRow(
                    icon = R.drawable.ic_backup,
                    title = "Export JSON Backup",
                    subtitle = "Save all links & notes locally (100% free)",
                    onClick = onExportClick
                )
                ActionRow(
                    icon = R.drawable.ic_restore,
                    title = "Import JSON Backup",
                    subtitle = "Restore links from a backup file",
                    onClick = onImportClick
                )
                ActionRow(
                    icon = R.drawable.ic_refresh,
                    title = "Clear Thumbnail & PDF Cache",
                    subtitle = "Currently using $cacheSizeLabel",
                    onClick = {
                        context.cacheDir.deleteRecursively()
                        context.cacheDir.mkdirs()
                        cacheSizeLabel = formatCacheSize(context.cacheDir)
                        viewModel.toastMessage.value = "Cache cleared"
                    }
                )
                ActionRow(
                    icon = R.drawable.ic_delete,
                    title = "Clear All Saved Links",
                    subtitle = "Remove every link from Media Book",
                    tint = Color(0xFFEF4444),
                    onClick = { showClearAllDialog = true }
                )
            }

            // 5. About
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(16.dp)
            ) {
                Image(
                    painter = painterResource(R.drawable.app_logo),
                    contentDescription = "Media Book",
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Media Book",
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                    Text(
                        text = "Version ${com.mediabook.app.BuildConfig.VERSION_NAME} • In-App Updater",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }

    if (showClearAllDialog) {
        AlertDialog(
            onDismissRequest = { showClearAllDialog = false },
            title = { Text("Clear all links?") },
            text = { Text("This will permanently remove all saved links from Media Book.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.clearAllLinks()
                    showClearAllDialog = false
                }) { Text("Clear All", color = Color(0xFFEF4444)) }
            },
            dismissButton = {
                TextButton(onClick = { showClearAllDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable () -> Unit) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(16.dp)
    ) {
        Text(
            text = title,
            color = AccentBlue,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold
        )
        content()
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun ActionRow(
    icon: Int,
    title: String,
    subtitle: String,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp)
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.width(12.dp))
        Column {
            Text(title, color = tint, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
        }
    }
}

private fun formatCacheSize(dir: File): String {
    var total = 0L
    dir.walkTopDown().forEach { if (it.isFile) total += it.length() }
    val mb = total / (1024.0 * 1024.0)
    return if (mb >= 1.0) "%.1f MB".format(mb) else "${(total / 1024).coerceAtLeast(0)} KB"
}
