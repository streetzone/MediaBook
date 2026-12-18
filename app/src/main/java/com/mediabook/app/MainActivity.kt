package com.mediabook.app

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.fragment.app.FragmentActivity
import com.mediabook.app.data.LockMode
import com.mediabook.app.data.MediaLinkEntity
import com.mediabook.app.ui.HomeScreen
import com.mediabook.app.ui.ImageViewerScreen
import com.mediabook.app.ui.LockScreen
import com.mediabook.app.ui.MediaViewModel
import com.mediabook.app.ui.PdfViewerScreen
import com.mediabook.app.ui.SettingsScreen
import com.mediabook.app.ui.VideoPlayerScreen
import com.mediabook.app.ui.WebViewerScreen
import com.mediabook.app.ui.theme.MediaBookTheme

class MainActivity : FragmentActivity() {

    private val viewModel: MediaViewModel by viewModels()
    private var backgroundTimestampMs: Long = 0L
    private var isAppUnlockedState = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        isAppUnlockedState.value = viewModel.prefs.lockMode == LockMode.NONE
        handleShareIntent(intent)

        setContent {
            val themeMode by viewModel.themeMode.collectAsState()
            val secureScreen by viewModel.secureScreenEnabled.collectAsState()
            val lockMode by viewModel.lockMode.collectAsState()
            val biometricEnabled by viewModel.biometricEnabled.collectAsState()
            val defaultSpeed by viewModel.defaultSpeed.collectAsState()
            val doubleTapSec by viewModel.doubleTapSeekSec.collectAsState()
            val autoPlayNext by viewModel.autoPlayNext.collectAsState()
            val toastMsg by viewModel.toastMessage.collectAsState()

            LaunchedEffect(secureScreen) {
                if (secureScreen) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            LaunchedEffect(toastMsg) {
                toastMsg?.let {
                    Toast.makeText(this@MainActivity, it, Toast.LENGTH_SHORT).show()
                    viewModel.clearToast()
                }
            }

            var isAppUnlocked by isAppUnlockedState
            var showSettings by remember { mutableStateOf(false) }
            var setupLockMode by remember { mutableStateOf<LockMode?>(null) }
            var unlockForVault by remember { mutableStateOf(false) }

            var activeVideoList by remember { mutableStateOf<List<MediaLinkEntity>?>(null) }
            var activeVideoIndex by remember { mutableIntStateOf(0) }
            var activeImage by remember { mutableStateOf<MediaLinkEntity?>(null) }
            var activePdf by remember { mutableStateOf<MediaLinkEntity?>(null) }
            var activeWeb by remember { mutableStateOf<MediaLinkEntity?>(null) }

            val exportLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.CreateDocument("application/json")
            ) { uri -> uri?.let { viewModel.exportBackup(it) } }

            val importLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.OpenDocument()
            ) { uri -> uri?.let { viewModel.importBackup(it) } }

            MediaBookTheme(mode = themeMode) {
                when {
                    setupLockMode != null -> {
                        LockScreen(
                            mode = setupLockMode!!,
                            biometricEnabled = false,
                            isSetupMode = true,
                            onVerify = { true },
                            onSuccess = { secret ->
                                viewModel.configureLock(setupLockMode!!, secret)
                                setupLockMode = null
                                isAppUnlocked = true
                                viewModel.toastMessage.value = "App lock enabled"
                            },
                            onCancelSetup = { setupLockMode = null }
                        )
                    }
                    unlockForVault && lockMode != LockMode.NONE -> {
                        LockScreen(
                            mode = lockMode,
                            biometricEnabled = biometricEnabled,
                            titleOverride = "Unlock Vault",
                            onVerify = { viewModel.prefs.verifySecret(it) },
                            onSuccess = {
                                unlockForVault = false
                                viewModel.showVaultOnly.value = true
                            },
                            onCancelSetup = { unlockForVault = false }
                        )
                    }
                    !isAppUnlocked && lockMode != LockMode.NONE -> {
                        LockScreen(
                            mode = lockMode,
                            biometricEnabled = biometricEnabled,
                            onVerify = { viewModel.prefs.verifySecret(it) },
                            onSuccess = { isAppUnlocked = true }
                        )
                    }
                    activeVideoList != null -> {
                        VideoPlayerScreen(
                            playlist = activeVideoList.orEmpty(),
                            startIndex = activeVideoIndex,
                            defaultSpeed = defaultSpeed,
                            doubleTapSeekSec = doubleTapSec,
                            autoPlayNext = autoPlayNext,
                            onProgressSave = { id, pos, dur -> viewModel.savePlaybackProgress(id, pos, dur) },
                            onClose = { activeVideoList = null }
                        )
                    }
                    activeImage != null -> {
                        ImageViewerScreen(item = activeImage!!, onClose = { activeImage = null })
                    }
                    activePdf != null -> {
                        PdfViewerScreen(item = activePdf!!, onClose = { activePdf = null })
                    }
                    activeWeb != null -> {
                        WebViewerScreen(item = activeWeb!!, onClose = { activeWeb = null })
                    }
                    showSettings -> {
                        SettingsScreen(
                            viewModel = viewModel,
                            onClose = { showSettings = false },
                            onSetupLock = { mode -> setupLockMode = mode },
                            onExportClick = { exportLauncher.launch("mediabook_backup.json") },
                            onImportClick = { importLauncher.launch(arrayOf("application/json")) }
                        )
                    }
                    else -> {
                        HomeScreen(
                            viewModel = viewModel,
                            onOpenVideo = { list, idx ->
                                activeVideoList = list
                                activeVideoIndex = idx
                            },
                            onOpenImage = { activeImage = it },
                            onOpenPdf = { activePdf = it },
                            onOpenWeb = { activeWeb = it },
                            onOpenSettings = { showSettings = true },
                            onRequestVaultOpen = {
                                if (lockMode == LockMode.NONE) {
                                    viewModel.showVaultOnly.value = true
                                } else {
                                    unlockForVault = true
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        backgroundTimestampMs = System.currentTimeMillis()
    }

    override fun onStart() {
        super.onStart()
        val mode = viewModel.prefs.lockMode
        if (mode != LockMode.NONE && backgroundTimestampMs > 0L) {
            val elapsedSec = (System.currentTimeMillis() - backgroundTimestampMs) / 1000L
            if (elapsedSec >= viewModel.prefs.autoLockSeconds) {
                isAppUnlockedState.value = false
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleShareIntent(intent)
    }

    private fun handleShareIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT) ?: return
            val subject = intent.getStringExtra(Intent.EXTRA_SUBJECT).orEmpty()
            viewModel.addLink(rawUrl = sharedText, customTitle = subject)
        }
    }
}
