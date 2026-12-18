package com.mediabook.app

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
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
import com.mediabook.app.data.MediaLinkEntity
import com.mediabook.app.ui.HomeScreen
import com.mediabook.app.ui.ImageViewerScreen
import com.mediabook.app.ui.MediaViewModel
import com.mediabook.app.ui.PdfViewerScreen
import com.mediabook.app.ui.VideoPlayerScreen
import com.mediabook.app.ui.WebViewerScreen
import com.mediabook.app.ui.theme.MediaBookTheme

class MainActivity : ComponentActivity() {

    private val viewModel: MediaViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleShareIntent(intent)

        setContent {
            MediaBookTheme {
                val toastMsg by viewModel.toastMessage.collectAsState()
                LaunchedEffect(toastMsg) {
                    toastMsg?.let {
                        Toast.makeText(this@MainActivity, it, Toast.LENGTH_SHORT).show()
                        viewModel.clearToast()
                    }
                }

                var activeVideoList by remember { mutableStateOf<List<MediaLinkEntity>?>(null) }
                var activeVideoIndex by remember { mutableIntStateOf(0) }
                var activeImage by remember { mutableStateOf<MediaLinkEntity?>(null) }
                var activePdf by remember { mutableStateOf<MediaLinkEntity?>(null) }
                var activeWeb by remember { mutableStateOf<MediaLinkEntity?>(null) }

                val exportLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.CreateDocument("application/json")
                ) { uri ->
                    uri?.let { viewModel.exportBackup(it) }
                }

                val importLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.OpenDocument()
                ) { uri ->
                    uri?.let { viewModel.importBackup(it) }
                }

                when {
                    activeVideoList != null -> {
                        VideoPlayerScreen(
                            playlist = activeVideoList.orEmpty(),
                            startIndex = activeVideoIndex,
                            onClose = { activeVideoList = null }
                        )
                    }
                    activeImage != null -> {
                        ImageViewerScreen(
                            item = activeImage!!,
                            onClose = { activeImage = null }
                        )
                    }
                    activePdf != null -> {
                        PdfViewerScreen(
                            item = activePdf!!,
                            onClose = { activePdf = null }
                        )
                    }
                    activeWeb != null -> {
                        WebViewerScreen(
                            item = activeWeb!!,
                            onClose = { activeWeb = null }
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
                            onExportClick = { exportLauncher.launch("mediabook_backup.json") },
                            onImportClick = { importLauncher.launch(arrayOf("application/json")) }
                        )
                    }
                }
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
