package com.mediabook.app.ui

import android.app.DownloadManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Environment
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import com.mediabook.app.data.MediaStoreSaver
import com.mediabook.app.ui.theme.AccentBlue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit

@Composable
fun QrStudioTool(onClose: () -> Unit) {
    val context = LocalContext.current
    var mode by remember { mutableIntStateOf(0) } // 0=URL, 1=WiFi, 2=Phone, 3=Text
    var mainInput by remember { mutableStateOf("https://github.com/streetzone/MediaBook") }
    var extraInput by remember { mutableStateOf("") }
    var darkColor by remember { mutableIntStateOf(android.graphics.Color.BLACK) }

    val payload = when (mode) {
        1 -> "WIFI:T:WPA;S:$mainInput;P:$extraInput;;"
        2 -> "tel:$mainInput"
        else -> mainInput
    }
    val qrBitmap = remember(payload, darkColor) {
        if (payload.isBlank()) null else runCatching {
            val matrix = QRCodeWriter().encode(payload, BarcodeFormat.QR_CODE, 512, 512)
            Bitmap.createBitmap(512, 512, Bitmap.Config.ARGB_8888).also { bmp ->
                for (x in 0 until 512) for (y in 0 until 512) {
                    bmp.setPixel(x, y, if (matrix[x, y]) darkColor else android.graphics.Color.WHITE)
                }
            }
        }.getOrNull()
    }

    ToolScaffold("QR Code Studio Pro", onClose, "URL • Wi-Fi • Phone • Custom Color") {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
            listOf("URL", "Wi-Fi", "Phone", "Text").forEachIndexed { i, lbl ->
                FilterChip(selected = mode == i, onClick = { mode = i; mainInput = ""; extraInput = "" }, label = { Text(lbl) })
            }
        }
        ToolSectionCard(title = "CONTENT") {
            OutlinedTextField(
                value = mainInput,
                onValueChange = { mainInput = it },
                label = { Text(when (mode) { 1 -> "Wi-Fi Name (SSID)"; 2 -> "Phone Number"; else -> "Link or Text" }) },
                modifier = Modifier.fillMaxWidth()
            )
            if (mode == 1) {
                OutlinedTextField(value = extraInput, onValueChange = { extraInput = it }, label = { Text("Wi-Fi Password") }, modifier = Modifier.fillMaxWidth())
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                listOf(
                    "Black" to android.graphics.Color.BLACK,
                    "Royal Blue" to android.graphics.Color.rgb(29, 78, 216),
                    "Cyan" to android.graphics.Color.rgb(8, 145, 178),
                    "Emerald" to android.graphics.Color.rgb(5, 150, 105),
                    "Indigo" to android.graphics.Color.rgb(67, 56, 202)
                ).forEach { (label, col) ->
                    FilterChip(selected = darkColor == col, onClick = { darkColor = col }, label = { Text(label, fontSize = 12.sp) })
                }
            }
        }
        qrBitmap?.let { bmp ->
            ToolSectionCard(title = "LIVE PREVIEW") {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth()) {
                    Image(bitmap = bmp.asImageBitmap(), contentDescription = "QR", modifier = Modifier.size(230.dp).clip(RoundedCornerShape(14.dp)))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            val saved = MediaStoreSaver.saveBitmap(context, bmp, "QR_${System.currentTimeMillis()}.png", Bitmap.CompressFormat.PNG)
                            Toast.makeText(context, if (saved != null) "Saved to Pictures/MediaBook" else "Failed", Toast.LENGTH_SHORT).show()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AccentBlue),
                        modifier = Modifier.weight(1f)
                    ) { Text("Save PNG") }
                    OutlinedButton(onClick = { copyText(context, payload, "QR data copied") }, modifier = Modifier.weight(1f)) { Text("Copy Data") }
                }
            }
        }
    }
}

@Composable
fun UrlCleanerTool(viewModel: MediaViewModel, onClose: () -> Unit) {
    val context = LocalContext.current
    var input by remember { mutableStateOf("") }
    var cleaned by remember { mutableStateOf("") }
    val trackingParams = setOf("utm_source", "utm_medium", "utm_campaign", "utm_term", "utm_content", "fbclid", "gclid", "igsh", "igshid", "si", "ref")

    ToolScaffold("URL Cleaner", onClose, "Strip tracking tags safely") {
        ToolSectionCard(title = "INPUT URL") {
            OutlinedTextField(value = input, onValueChange = { input = it }, label = { Text("Paste link with tracking params") }, modifier = Modifier.fillMaxWidth())
            Button(
                onClick = {
                    cleaned = runCatching {
                        val uri = Uri.parse(input.trim())
                        val builder = uri.buildUpon().clearQuery()
                        uri.queryParameterNames.forEach { name ->
                            if (name.lowercase() !in trackingParams && !name.lowercase().startsWith("utm_")) {
                                uri.getQueryParameters(name).forEach { v -> builder.appendQueryParameter(name, v) }
                            }
                        }
                        builder.build().toString()
                    }.getOrDefault(input.trim())
                },
                colors = ButtonDefaults.buttonColors(containerColor = AccentBlue),
                modifier = Modifier.fillMaxWidth()
            ) { Text("Clean Tracking Codes") }
        }
        if (cleaned.isNotBlank()) {
            ToolResultCard("Cleaned URL", cleaned)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { copyText(context, cleaned, "Cleaned URL copied") }, modifier = Modifier.weight(1f)) { Text("Copy") }
                Button(onClick = { viewModel.addLink(cleaned) }, colors = ButtonDefaults.buttonColors(containerColor = AccentBlue), modifier = Modifier.weight(1f)) { Text("Save to Book") }
            }
        }
    }
}

@Composable
fun BulkExtractorTool(viewModel: MediaViewModel, onClose: () -> Unit) {
    var input by remember { mutableStateOf("") }
    var found by remember { mutableStateOf<List<String>>(emptyList()) }

    ToolScaffold("Bulk Link Extractor", onClose, "Pull every URL out of messy text") {
        ToolSectionCard {
            OutlinedTextField(value = input, onValueChange = { input = it }, label = { Text("Paste chat / notes containing links") }, minLines = 5, modifier = Modifier.fillMaxWidth())
            Button(
                onClick = { found = Regex("https?://\\S+").findAll(input).map { it.value.trimEnd('.', ',', ')', ']') }.distinct().toList() },
                colors = ButtonDefaults.buttonColors(containerColor = AccentBlue),
                modifier = Modifier.fillMaxWidth()
            ) { Text("Extract All Links") }
        }
        if (found.isNotEmpty()) {
            ToolResultCard("Links Found", "${found.size} unique URLs ready to import")
            ToolSectionCard {
                found.forEach { link -> Text(link, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary) }
                Button(
                    onClick = { found.forEach { viewModel.addLink(it) }; onClose() },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentBlue),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Import All ${found.size} to Media Book") }
            }
        }
    }
}

@Composable
fun DeadLinkScannerTool(viewModel: MediaViewModel, onClose: () -> Unit) {
    val allItems by viewModel.allItems.collectAsState()
    val scope = rememberCoroutineScope()
    var scanning by remember { mutableStateOf(false) }
    var report by remember { mutableStateOf<List<Pair<String, Int>>>(emptyList()) }

    ToolScaffold("Dead Link Scanner", onClose, "HTTP HEAD health check") {
        ToolSectionCard {
            Text("Scans your ${allItems.size} saved links for broken/404 responses.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
            Button(
                onClick = {
                    scanning = true
                    report = emptyList()
                    scope.launch(Dispatchers.IO) {
                        val client = OkHttpClient.Builder().connectTimeout(6, TimeUnit.SECONDS).readTimeout(6, TimeUnit.SECONDS).build()
                        val results = allItems.map { item ->
                            val code = runCatching {
                                client.newCall(Request.Builder().url(item.url).head().build()).execute().use { it.code }
                            }.getOrDefault(0)
                            item.title to code
                        }
                        withContext(Dispatchers.Main) { report = results; scanning = false }
                    }
                },
                enabled = !scanning && allItems.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = AccentBlue),
                modifier = Modifier.fillMaxWidth()
            ) { Text(if (scanning) "Scanning..." else "Start Scan") }
        }
        if (scanning) Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        if (report.isNotEmpty()) {
            val okCount = report.count { it.second in 200..399 }
            ToolResultCard("Scan Summary", "$okCount OK • ${report.size - okCount} Issues")
            ToolSectionCard {
                report.forEach { (title, code) ->
                    val ok = code in 200..399
                    ToolKvRow(title.take(28), if (code == 0) "ERR" else "HTTP $code", if (ok) Color(0xFF22C55E) else Color(0xFFEF4444))
                }
            }
        }
    }
}

@Composable
fun ImagesToPdfTool(onClose: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var uris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var busy by remember { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris = it }

    ToolScaffold("Images to PDF Maker", onClose, "Offline multi-page PDF builder") {
        ToolSectionCard {
            Button(onClick = { picker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) { Text("Select Photos (${uris.size} chosen)") }
            if (uris.isNotEmpty()) {
                Button(
                    onClick = {
                        busy = true
                        scope.launch(Dispatchers.IO) {
                            val doc = PdfDocument()
                            uris.forEachIndexed { idx, uri ->
                                val bmp = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) } ?: return@forEachIndexed
                                val pageInfo = PdfDocument.PageInfo.Builder(bmp.width.coerceAtLeast(100), bmp.height.coerceAtLeast(100), idx + 1).create()
                                val page = doc.startPage(pageInfo)
                                page.canvas.drawBitmap(bmp, 0f, 0f, null)
                                doc.finishPage(page)
                            }
                            val ok = MediaStoreSaver.saveBytesToDownloads(context, "MediaBook_${System.currentTimeMillis()}.pdf", "application/pdf") { doc.writeTo(it) }
                            doc.close()
                            withContext(Dispatchers.Main) {
                                busy = false
                                Toast.makeText(context, if (ok) "PDF saved in Downloads/MediaBook" else "PDF failed", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    enabled = !busy,
                    colors = ButtonDefaults.buttonColors(containerColor = AccentBlue),
                    modifier = Modifier.fillMaxWidth()
                ) { Text(if (busy) "Creating PDF..." else "Create & Save PDF") }
            }
        }
    }
}

@Composable
fun ImageCompressTool(onClose: () -> Unit) {
    val context = LocalContext.current
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var origKb by remember { mutableIntStateOf(0) }
    var quality by remember { mutableFloatStateOf(70f) }
    var format by remember { mutableStateOf(Bitmap.CompressFormat.JPEG) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let {
            val bytes = context.contentResolver.openInputStream(it)?.readBytes()
            if (bytes != null) {
                origKb = bytes.size / 1024
                bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            }
        }
    }

    val estimatedKb = remember(bitmap, quality, format) {
        val bmp = bitmap ?: return@remember 0
        val out = ByteArrayOutputStream()
        bmp.compress(format, quality.toInt(), out)
        out.size() / 1024
    }

    ToolScaffold("Image Compress Pro", onClose, "Live Before/After size estimate") {
        ToolSectionCard {
            Button(onClick = { picker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) { Text("Pick Image") }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("JPG" to Bitmap.CompressFormat.JPEG, "PNG" to Bitmap.CompressFormat.PNG, "WEBP" to Bitmap.CompressFormat.WEBP).forEach { (lbl, fmt) ->
                    FilterChip(selected = format == fmt, onClick = { format = fmt }, label = { Text(lbl) })
                }
            }
            Text("Quality: ${quality.toInt()}%", color = MaterialTheme.colorScheme.onSurface)
            Slider(value = quality, onValueChange = { quality = it }, valueRange = 15f..100f)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(30f to "Low", 60f to "Balanced", 85f to "High").forEach { (q, lbl) ->
                    FilterChip(selected = quality.toInt() == q.toInt(), onClick = { quality = q }, label = { Text(lbl) })
                }
            }
        }
        bitmap?.let { bmp ->
            val savedPct = if (origKb > 0) ((origKb - estimatedKb) * 100 / origKb).coerceAtLeast(0) else 0
            ToolResultCard("Before vs After", "$origKb KB -> $estimatedKb KB", Color(0xFF10B981), "Estimated savings: ~$savedPct%")
            Button(
                onClick = {
                    val ext = when (format) { Bitmap.CompressFormat.PNG -> "png"; Bitmap.CompressFormat.WEBP -> "webp"; else -> "jpg" }
                    val saved = MediaStoreSaver.saveBitmap(context, bmp, "Compressed_${System.currentTimeMillis()}.$ext", format, quality.toInt())
                    Toast.makeText(context, if (saved != null) "Saved to Pictures/MediaBook" else "Failed", Toast.LENGTH_SHORT).show()
                },
                colors = ButtonDefaults.buttonColors(containerColor = AccentBlue),
                modifier = Modifier.fillMaxWidth()
            ) { Text("Compress & Save") }
        }
    }
}

@Composable
fun DirectDownloaderTool(onClose: () -> Unit) {
    val context = LocalContext.current
    var url by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }

    ToolScaffold("Direct Media Downloader", onClose, "Android DownloadManager queue") {
        ToolSectionCard {
            OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("Direct URL (MP4, MP3, JPG, PDF)") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("File name (optional)") }, modifier = Modifier.fillMaxWidth())
            Button(
                onClick = {
                    runCatching {
                        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
                        val req = DownloadManager.Request(Uri.parse(url.trim()))
                            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                            .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, name.ifBlank { "MediaBook_${System.currentTimeMillis()}" })
                        dm.enqueue(req)
                        Toast.makeText(context, "Download started", Toast.LENGTH_SHORT).show()
                    }.onFailure { Toast.makeText(context, "Invalid URL: ${it.message}", Toast.LENGTH_SHORT).show() }
                },
                colors = ButtonDefaults.buttonColors(containerColor = AccentBlue),
                modifier = Modifier.fillMaxWidth()
            ) { Text("Download to Phone") }
        }
    }
}

@Composable
fun ColorPaletteTool(onClose: () -> Unit) {
    val context = LocalContext.current
    var swatches by remember { mutableStateOf<List<Int>>(emptyList()) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let {
            val bmp = context.contentResolver.openInputStream(it)?.use { s -> BitmapFactory.decodeStream(s) } ?: return@let
            val small = Bitmap.createScaledBitmap(bmp, 24, 24, true)
            val cols = mutableSetOf<Int>()
            for (x in 0 until 24 step 4) for (y in 0 until 24 step 4) cols.add(small.getPixel(x, y))
            swatches = cols.take(8)
        }
    }

    ToolScaffold("Color Palette Picker", onClose, "Extract HEX codes from any photo") {
        Button(onClick = { picker.launch("image/*") }, colors = ButtonDefaults.buttonColors(containerColor = AccentBlue), modifier = Modifier.fillMaxWidth()) { Text("Pick Image / Thumbnail") }
        swatches.forEach { argb ->
            val hex = String.format("#%06X", 0xFFFFFF and argb)
            ToolSectionCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().clickable { copyText(context, hex, "Copied $hex") }
                ) {
                    Box(modifier = Modifier.size(38.dp).clip(RoundedCornerShape(10.dp)).background(Color(argb)))
                    Spacer(Modifier.width(12.dp))
                    Text(hex, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Spacer(Modifier.weight(1f))
                    Text("Tap to copy", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
fun WatermarkMakerTool(onClose: () -> Unit) {
    val context = LocalContext.current
    var sourceBmp by remember { mutableStateOf<Bitmap?>(null) }
    var text by remember { mutableStateOf("Media Book") }
    var alpha by remember { mutableFloatStateOf(0.75f) }
    var sizeFactor by remember { mutableFloatStateOf(0.06f) }
    var colorIdx by remember { mutableIntStateOf(0) }
    var positionIdx by remember { mutableIntStateOf(8) } // 0..8 (3x3 grid), 9 = Tiled Diagonal
    val colorsList = listOf(
        "White" to android.graphics.Color.WHITE,
        "Cyan" to android.graphics.Color.rgb(56, 189, 248),
        "Gold" to android.graphics.Color.rgb(250, 204, 21),
        "Black" to android.graphics.Color.BLACK
    )

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let {
            sourceBmp = context.contentResolver.openInputStream(it)?.use { s -> BitmapFactory.decodeStream(s) }
        }
    }

    fun renderWatermarked(src: Bitmap): Bitmap {
        val out = src.copy(Bitmap.Config.ARGB_8888, true)
        val c = Canvas(out)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorsList[colorIdx].second
            this.alpha = (alpha * 255).toInt()
            textSize = (out.width * sizeFactor).coerceAtLeast(22f)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            setShadowLayer(6f, 2f, 2f, android.graphics.Color.argb(140, 0, 0, 0))
        }
        val tw = p.measureText(text)
        if (positionIdx == 9) {
            c.save()
            c.rotate(-30f, out.width / 2f, out.height / 2f)
            var y = -out.height.toFloat()
            while (y < out.height * 2f) {
                var x = -out.width.toFloat()
                while (x < out.width * 2f) {
                    c.drawText(text, x, y, p)
                    x += tw + p.textSize * 2.5f
                }
                y += p.textSize * 4f
            }
            c.restore()
        } else {
            val col = positionIdx % 3
            val row = positionIdx / 3
            val pad = out.width * 0.04f
            val x = when (col) { 0 -> pad; 1 -> (out.width - tw) / 2f; else -> out.width - tw - pad }
            val y = when (row) { 0 -> pad + p.textSize; 1 -> out.height / 2f; else -> out.height - pad }
            c.drawText(text, x, y, p)
        }
        return out
    }

    val previewBmp = remember(sourceBmp, text, alpha, sizeFactor, colorIdx, positionIdx) {
        sourceBmp?.let { src ->
            val scaled = Bitmap.createScaledBitmap(src, 720, (720f * src.height / src.width).toInt().coerceAtLeast(100), true)
            renderWatermarked(scaled)
        }
    }

    ToolScaffold("Watermark Maker Pro", onClose, "Live Preview • 9-Point Grid • Diagonal Tile") {
        Button(onClick = { picker.launch("image/*") }, colors = ButtonDefaults.buttonColors(containerColor = AccentBlue), modifier = Modifier.fillMaxWidth()) { Text("Pick Photo") }
        previewBmp?.let { bmp ->
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = "Preview",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxWidth().aspectRatio(bmp.width.toFloat() / bmp.height.toFloat()).clip(RoundedCornerShape(14.dp))
            )
        }
        ToolSectionCard(title = "STYLE & POSITION") {
            OutlinedTextField(value = text, onValueChange = { text = it }, label = { Text("Watermark Text") }, modifier = Modifier.fillMaxWidth())
            Text("Opacity: ${(alpha * 100).toInt()}%", color = MaterialTheme.colorScheme.onSurface)
            Slider(value = alpha, onValueChange = { alpha = it }, valueRange = 0.1f..1f)
            Text("Font Size", color = MaterialTheme.colorScheme.onSurface)
            Slider(value = sizeFactor, onValueChange = { sizeFactor = it }, valueRange = 0.03f..0.14f)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                colorsList.forEachIndexed { idx, (lbl, _) ->
                    FilterChip(selected = colorIdx == idx, onClick = { colorIdx = idx }, label = { Text(lbl, fontSize = 11.sp) })
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                listOf(0 to "TL", 1 to "TC", 2 to "TR", 4 to "Center", 6 to "BL", 7 to "BC", 8 to "BR", 9 to "Tiled").forEach { (pos, lbl) ->
                    FilterChip(selected = positionIdx == pos, onClick = { positionIdx = pos }, label = { Text(lbl, fontSize = 11.sp) })
                }
            }
        }
        sourceBmp?.let { src ->
            Button(
                onClick = {
                    val saved = MediaStoreSaver.saveBitmap(context, renderWatermarked(src), "Watermark_${System.currentTimeMillis()}.jpg")
                    Toast.makeText(context, if (saved != null) "Saved to Pictures/MediaBook" else "Failed", Toast.LENGTH_SHORT).show()
                },
                colors = ButtonDefaults.buttonColors(containerColor = AccentBlue),
                modifier = Modifier.fillMaxWidth()
            ) { Text("Save High-Res Watermarked Photo") }
        }
    }
}

@Composable
fun QuoteCardTool(onClose: () -> Unit) {
    val context = LocalContext.current
    var quote by remember { mutableStateOf("Stay curious. Keep building.") }
    var author by remember { mutableStateOf("Media Book") }
    var themeIdx by remember { mutableIntStateOf(0) }
    var isStory by remember { mutableStateOf(false) }

    val themes = listOf(
        "Midnight" to (android.graphics.Color.rgb(15, 23, 42) to android.graphics.Color.rgb(37, 99, 235)),
        "Ocean" to (android.graphics.Color.rgb(12, 74, 110) to android.graphics.Color.rgb(6, 182, 212)),
        "Sunset" to (android.graphics.Color.rgb(124, 45, 18) to android.graphics.Color.rgb(249, 115, 22)),
        "Forest" to (android.graphics.Color.rgb(6, 78, 59) to android.graphics.Color.rgb(16, 185, 129)),
        "Royal" to (android.graphics.Color.rgb(49, 46, 129) to android.graphics.Color.rgb(168, 85, 247))
    )

    fun renderCard(w: Int, h: Int): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val (c1, c2) = themes[themeIdx].second
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), Paint().apply {
            shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), c1, c2, Shader.TileMode.CLAMP)
        })
        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.WHITE; textSize = w * 0.06f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD) }
        val ap = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.argb(220, 226, 232, 240); textSize = w * 0.036f }
        val lines = quote.chunked(24)
        var y = (h / 2f) - (lines.size * tp.textSize * 0.55f)
        lines.forEach { ln -> c.drawText(ln, w * 0.09f, y, tp); y += tp.textSize * 1.3f }
        c.drawText("- $author", w * 0.09f, y + tp.textSize * 0.7f, ap)
        return bmp
    }

    val preview = remember(quote, author, themeIdx, isStory) {
        renderCard(540, if (isStory) 960 else 540)
    }

    ToolScaffold("Quote Card Studio", onClose, "Live Preview • 1:1 & 9:16 Story") {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth()) {
            Image(bitmap = preview.asImageBitmap(), contentDescription = "Quote", modifier = Modifier.height(if (isStory) 300.dp else 220.dp).clip(RoundedCornerShape(16.dp)))
        }
        ToolSectionCard(title = "CUSTOMIZE") {
            OutlinedTextField(value = quote, onValueChange = { quote = it }, label = { Text("Quote / Status Text") }, minLines = 3, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = author, onValueChange = { author = it }, label = { Text("Author / Handle") }, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = !isStory, onClick = { isStory = false }, label = { Text("Square 1:1") })
                FilterChip(selected = isStory, onClick = { isStory = true }, label = { Text("Story 9:16") })
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                themes.forEachIndexed { idx, (lbl, _) ->
                    FilterChip(selected = themeIdx == idx, onClick = { themeIdx = idx }, label = { Text(lbl, fontSize = 11.sp) })
                }
            }
        }
        Button(
            onClick = {
                val bmp = renderCard(1080, if (isStory) 1920 else 1080)
                val saved = MediaStoreSaver.saveBitmap(context, bmp, "Quote_${System.currentTimeMillis()}.png", Bitmap.CompressFormat.PNG)
                Toast.makeText(context, if (saved != null) "Saved PNG to Pictures/MediaBook" else "Failed", Toast.LENGTH_SHORT).show()
            },
            colors = ButtonDefaults.buttonColors(containerColor = AccentBlue),
            modifier = Modifier.fillMaxWidth()
        ) { Text("Save High-Res PNG") }
    }
}

@Composable
fun ScreenTesterTool(onClose: () -> Unit) {
    val colors = listOf(Color.Red, Color.Green, Color.Blue, Color.White, Color.Black)
    var idx by remember { mutableIntStateOf(0) }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.fillMaxSize().background(colors[idx]).clickable {
            if (idx < colors.lastIndex) idx++ else onClose()
        }
    ) {
        if (idx == 0) Text("Tap to cycle colors (${idx + 1}/${colors.size})", color = Color.White, fontWeight = FontWeight.Bold)
    }
}
