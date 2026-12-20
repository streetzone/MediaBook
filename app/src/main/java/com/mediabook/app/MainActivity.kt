package com.mediabook.app

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.fragment.app.FragmentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.TextButton
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.unit.dp
import com.mediabook.app.data.AppUpdateInfo
import com.mediabook.app.data.InAppUpdater
import com.mediabook.app.data.LockMode
import kotlinx.coroutines.launch
import com.mediabook.app.data.MediaLinkEntity
import com.mediabook.app.ui.*
import com.mediabook.app.ui.theme.MediaBookTheme

private enum class MainTab(val label: String, val icon: Int) {
    HOME("Home", R.drawable.ic_home),
    TOOLS("Tools", R.drawable.ic_tools),
    VAULT("Vault", R.drawable.ic_vault),
    SETTINGS("Settings", R.drawable.ic_settings)
}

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
                if (secureScreen) window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                else window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }

            LaunchedEffect(toastMsg) {
                toastMsg?.let {
                    Toast.makeText(this@MainActivity, it, Toast.LENGTH_SHORT).show()
                    viewModel.clearToast()
                }
            }

            var isAppUnlocked by isAppUnlockedState
            var activeTab by remember { mutableStateOf(MainTab.HOME) }
            var activeTool by remember { mutableStateOf<ToolId?>(null) }
            var setupLockMode by remember { mutableStateOf<LockMode?>(null) }
            var unlockForVault by remember { mutableStateOf(false) }

            var activeVideoList by remember { mutableStateOf<List<MediaLinkEntity>?>(null) }
            var activeVideoIndex by remember { mutableIntStateOf(0) }
            var activeImage by remember { mutableStateOf<MediaLinkEntity?>(null) }
            var activePdf by remember { mutableStateOf<MediaLinkEntity?>(null) }
            var activeWeb by remember { mutableStateOf<MediaLinkEntity?>(null) }
            var availableUpdate by remember { mutableStateOf<AppUpdateInfo?>(null) }
            var isDownloadingUpdate by remember { mutableStateOf(false) }
            var downloadProgress by remember { mutableIntStateOf(0) }
            val updateScope = rememberCoroutineScope()

            LaunchedEffect(Unit) {
                availableUpdate = InAppUpdater.checkForUpdate()
            }

            val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
                uri?.let { viewModel.exportBackup(it) }
            }
            val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
                uri?.let { viewModel.importBackup(it) }
            }

            MediaBookTheme(mode = themeMode) {
                when {
                    setupLockMode != null -> LockScreen(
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
                    unlockForVault && lockMode != LockMode.NONE -> LockScreen(
                        mode = lockMode,
                        biometricEnabled = biometricEnabled,
                        titleOverride = "Unlock Vault",
                        onVerify = { viewModel.prefs.verifySecret(it) },
                        onSuccess = {
                            unlockForVault = false
                            viewModel.showVaultOnly.value = true
                            activeTab = MainTab.VAULT
                        },
                        onCancelSetup = { unlockForVault = false }
                    )
                    !isAppUnlocked && lockMode != LockMode.NONE -> LockScreen(
                        mode = lockMode,
                        biometricEnabled = biometricEnabled,
                        onVerify = { viewModel.prefs.verifySecret(it) },
                        onSuccess = { isAppUnlocked = true }
                    )
                    activeVideoList != null -> VideoPlayerScreen(
                        playlist = activeVideoList.orEmpty(),
                        startIndex = activeVideoIndex,
                        defaultSpeed = defaultSpeed,
                        doubleTapSeekSec = doubleTapSec,
                        autoPlayNext = autoPlayNext,
                        onProgressSave = { id, pos, dur -> viewModel.savePlaybackProgress(id, pos, dur) },
                        onClose = { activeVideoList = null }
                    )
                    activeImage != null -> ImageViewerScreen(item = activeImage!!, onClose = { activeImage = null })
                    activePdf != null -> PdfViewerScreen(item = activePdf!!, onClose = { activePdf = null })
                    activeWeb != null -> WebViewerScreen(item = activeWeb!!, onClose = { activeWeb = null })
                    activeTool != null -> {
                        val close = { activeTool = null }
                        when (activeTool!!) {
                            ToolId.WHATSAPP_STUDIO -> WhatsAppStudioTool(viewModel, close)
                            ToolId.GEO_CAMERA -> GeoCameraScreen(close)
                            ToolId.QR_STUDIO -> QrStudioTool(close)
                            ToolId.URL_CLEANER -> UrlCleanerTool(viewModel, close)
                            ToolId.BULK_EXTRACTOR -> BulkExtractorTool(viewModel, close)
                            ToolId.DEAD_SCANNER -> DeadLinkScannerTool(viewModel, close)
                            ToolId.IMG_TO_PDF -> ImagesToPdfTool(close)
                            ToolId.IMG_COMPRESS -> ImageCompressTool(close)
                            ToolId.DIRECT_DL -> DirectDownloaderTool(close)
                            ToolId.COLOR_PICKER -> ColorPaletteTool(close)
                            ToolId.WATERMARK -> WatermarkMakerTool(close)
                            ToolId.QUOTE_MAKER -> QuoteCardTool(close)
                            ToolId.PIXEL_TEST -> ScreenTesterTool(close)
                            ToolId.SRT_SHIFTER -> SrtShifterTool(close)
                            ToolId.TEXT_CLEANER -> TextCleanerTool(close)
                            ToolId.WORD_COUNTER -> WordCounterTool(close)
                            ToolId.JSON_FORMAT -> JsonFormatterTool(close)
                            ToolId.BASE64_CODEC -> Base64CodecTool(close)
                            ToolId.HASH_GEN -> HashGeneratorTool(close)
                            ToolId.DL_TIME -> DownloadTimeCalcTool(close)
                            ToolId.GST_CALC -> GstDiscountCalcTool(close)
                            ToolId.EMI_CALC -> EmiCalcTool(close)
                            ToolId.AGE_CALC -> AgeDateCalcTool(close)
                            ToolId.UNIT_CONV -> UnitConverterTool(close)
                            ToolId.POMODORO -> PomodoroTimerTool(close)
                            ToolId.PASSWORD_GEN -> PasswordGenTool(close)
                            ToolId.AES_LOCK -> AesEncryptTool(close)
                            ToolId.DEVICE_INFO -> DeviceInfoTool(close)
                            ToolId.RANDOM_UUID -> RandomUuidTool(close)
                            ToolId.HTML_EXPORT -> HtmlExportTool(viewModel, close)
                        }
                    }
                    else -> {
                        Scaffold(
                            bottomBar = {
                                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                                    MainTab.entries.forEach { tab ->
                                        NavigationBarItem(
                                            selected = activeTab == tab,
                                            onClick = {
                                                if (tab == MainTab.VAULT) {
                                                    if (lockMode == LockMode.NONE) {
                                                        viewModel.showVaultOnly.value = true
                                                        activeTab = tab
                                                    } else {
                                                        unlockForVault = true
                                                    }
                                                } else {
                                                    if (tab == MainTab.HOME) viewModel.showVaultOnly.value = false
                                                    activeTab = tab
                                                }
                                            },
                                            icon = { Icon(painter = painterResource(tab.icon), contentDescription = tab.label) },
                                            label = { Text(tab.label) }
                                        )
                                    }
                                }
                            }
                        ) { pad ->
                            Box(modifier = Modifier.fillMaxSize().padding(pad)) {
                                when (activeTab) {
                                    MainTab.HOME, MainTab.VAULT -> HomeScreen(
                                        viewModel = viewModel,
                                        onOpenVideo = { list, idx -> activeVideoList = list; activeVideoIndex = idx },
                                        onOpenImage = { activeImage = it },
                                        onOpenPdf = { activePdf = it },
                                        onOpenWeb = { activeWeb = it },
                                        onOpenSettings = { activeTab = MainTab.SETTINGS },
                                        onRequestVaultOpen = {
                                            if (lockMode == LockMode.NONE) {
                                                viewModel.showVaultOnly.value = true
                                                activeTab = MainTab.VAULT
                                            } else {
                                                unlockForVault = true
                                            }
                                        }
                                    )
                                    MainTab.TOOLS -> ToolsHubScreen(onSelectTool = { activeTool = it })
                                    MainTab.SETTINGS -> SettingsScreen(
                                        viewModel = viewModel,
                                        onClose = { activeTab = MainTab.HOME },
                                        onSetupLock = { mode -> setupLockMode = mode },
                                        onExportClick = { exportLauncher.launch("mediabook_backup.json") },
                                        onImportClick = { importLauncher.launch(arrayOf("application/json")) },
                                        onCheckUpdate = {
                                            updateScope.launch {
                                                viewModel.toastMessage.value = "Checking GitHub Releases..."
                                                val info = InAppUpdater.checkForUpdate()
                                                if (info != null) {
                                                    availableUpdate = info
                                                } else {
                                                    viewModel.toastMessage.value = "You're on the latest version!"
                                                }
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                availableUpdate?.let { info ->
                    AlertDialog(
                        onDismissRequest = { if (!isDownloadingUpdate) availableUpdate = null },
                        title = { Text("Update Available: ${info.tagName}") },
                        text = {
                            Column {
                                Text(info.notes.take(260))
                                if (isDownloadingUpdate) {
                                    Spacer(Modifier.height(12.dp))
                                    LinearProgressIndicator(
                                        progress = { downloadProgress / 100f },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text("Downloading... $downloadProgress%")
                                }
                            }
                        },
                        confirmButton = {
                            Button(
                                enabled = !isDownloadingUpdate,
                                onClick = {
                                    isDownloadingUpdate = true
                                    downloadProgress = 0
                                    updateScope.launch {
                                        val file = InAppUpdater.downloadApk(this@MainActivity, info.apkUrl) { pct ->
                                            downloadProgress = pct
                                        }
                                        isDownloadingUpdate = false
                                        if (file != null) {
                                            availableUpdate = null
                                            InAppUpdater.installApk(this@MainActivity, file)
                                        } else {
                                            viewModel.toastMessage.value = "Update download failed"
                                        }
                                    }
                                }
                            ) { Text(if (isDownloadingUpdate) "Downloading..." else "Download & Install") }
                        },
                        dismissButton = {
                            if (!isDownloadingUpdate) {
                                TextButton(onClick = { availableUpdate = null }) { Text("Later") }
                            }
                        }
                    )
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
