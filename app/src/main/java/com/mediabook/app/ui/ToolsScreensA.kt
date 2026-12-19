package com.mediabook.app.ui

import android.app.DownloadManager
import android.content.ClipData
import android.content.ClipboardManager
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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import com.mediabook.app.R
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
fun ToolScaffold(title: String, onClose: () -> Unit, content: @Composable () -> Unit) {
    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 8.dp, vertical = 12.dp)
        ) {
            IconButton(onClick = onClose) {
                Icon(painter = painterResource(R.drawable.ic_back), contentDescription = "Back", tint = MaterialTheme.colorScheme.onSurface)
            }
            Text(title, color = MaterialTheme.colorScheme.onSurface, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)
        ) {
            content()
        }
    }
}

fun copyText(context: Context, text: String, label: String = "Copied") {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
    Toast.makeText(context, label, Toast.LENGTH_SHORT).show()
}

@Composable
fun QrStudioTool(onClose: () -> Unit) {
    val context = LocalContext.current
    var text by remember { mutableStateOf("https://github.com/streetzone/MediaBook") }
    var darkColor by remember { mutableIntStateOf(android.graphics.Color.BLACK) }
    val qrBitmap = remember(text, darkColor) {
        if (text.isBlank()) null else runCatching {
            val matrix = QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, 512, 512)
            val bmp = Bitmap.createBitmap(512, 512, Bitmap.Config.ARGB_8888)
            for (x in 0 until 512) {
                for (y in 0 until 512) {
                    bmp.setPixel(x, y, if (matrix[x, y]) darkColor else android.graphics.Color.WHITE)
                }
            }
            bmp
        }.getOrNull()
    }

    ToolScaffold("QR Code Studio", onClose) {
        OutlinedTextField(value = text, onValueChange = { text = it }, label = { Text("Link or text") }, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                "Black" to android.graphics.Color.BLACK,
                "Blue" to android.graphics.Color.rgb(29, 78, 216),
                "Cyan" to android.graphics.Color.rgb(8, 145, 178),
                "Emerald" to android.graphics.Color.rgb(5, 150, 105)
            ).forEach { (label, col) ->
                FilterChip(selected = darkColor == col, onClick = { darkColor = col }, label = { Text(label) })
            }
        }
        qrBitmap?.let { bmp ->
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                Image(bitmap = bmp.asImageBitmap(), contentDescription = "QR", modifier = Modifier.size(240.dp).clip(RoundedCornerShape(16.dp)))
            }
            Button(
                onClick = {
                    val saved = MediaStoreSaver.saveBitmap(context, bmp, "QR_${System.currentTimeMillis()}.png", Bitmap.CompressFormat.PNG)
                    Toast.makeText(context, if (saved != null) "Saved to Pictures/MediaBook" else "Failed", Toast.LENGTH_SHORT).show()
                },
                colors = ButtonDefaults.buttonColors(containerColor = AccentBlue),
                modifier = Modifier.fillMaxWidth()
            ) { Text("Save QR to Gallery") }
        }
    }
}

@Composable
fun UrlCleanerTool(viewModel: MediaViewModel, onClose: () -> Unit) {
    val context = LocalContext.current
    var input by remember { mutableStateOf("") }
    var cleaned by remember { mutableStateOf("") }
    val trackingParams = setOf("utm_source", "utm_medium", "utm_campaign", "utm_term", "utm_content", "fbclid", "gclid", "igsh", "igshid", "si", "ref")

    ToolScaffold("URL Cleaner", onClose) {
        OutlinedTextField(value = input, onValueChange = { input = it }, label = { Text("Paste dirty link with tracking params") }, modifier = Modifier.fillMaxWidth())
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
        if (cleaned.isNotBlank()) {
            OutlinedTextField(value = cleaned, onValueChange = {}, readOnly = true, label = { Text("Cleaned URL") }, modifier = Modifier.fillMaxWidth())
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

    ToolScaffold("Bulk Link Extractor", onClose) {
        OutlinedTextField(
            value = input,
            onValueChange = { input = it },
            label = { Text("Paste chat / notes containing links") },
            minLines = 5,
            modifier = Modifier.fillMaxWidth()
        )
        Button(
            onClick = {
                found = Regex("https?://\\S+").findAll(input).map { it.value.trimEnd('.', ',', ')', ']') }.distinct().toList()
            },
            colors = ButtonDefaults.buttonColors(containerColor = AccentBlue),
            modifier = Modifier.fillMaxWidth()
        ) { Text("Extract All Links") }
        if (found.isNotEmpty()) {
            Text("Found ${found.size} unique links:", fontWeight = FontWeight.SemiBold)
            found.forEach { link ->
                Text(link, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
            }
            Button(
                onClick = {
                    found.forEach { viewModel.addLink(it) }
                    onClose()
                },
                colors = ButtonDefaults.buttonColors(containerColor = AccentBlue),
                modifier = Modifier.fillMaxWidth()
            ) { Text("Import All ${found.size} to Media Book") }
        }
    }
}

@Composable
fun DeadLinkScannerTool(viewModel: MediaViewModel, onClose: () -> Unit) {
    val allItems by viewModel.allItems.collectAsState()
    val scope = rememberCoroutineScope()
    var scanning by remember { mutableStateOf(false) }
    var report by remember { mutableStateOf<List<Pair<String, Int>>>(emptyList()) }

    ToolScaffold("Dead Link Scanner", onClose) {
        Text("Scans your ${allItems.size} saved links using HTTP HEAD requests.", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                    withContext(Dispatchers.Main) {
                        report = results
                        scanning = false
                    }
                }
            },
            enabled = !scanning && allItems.isNotEmpty(),
            colors = ButtonDefaults.buttonColors(containerColor = AccentBlue),
            modifier = Modifier.fillMaxWidth()
        ) { Text(if (scanning) "Scanning..." else "Start Scan") }
        if (scanning) CircularProgressIndicator()
        report.forEach { (title, code) ->
            val ok = code in 200..399
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.surface).padding(12.dp)
            ) {
                Text(title, maxLines = 1, modifier = Modifier.weight(1f), fontSize = 13.sp)
                Text(if (code == 0) "ERR" else "HTTP $code", color = if (ok) Color(0xFF22C55E) else Color(0xFFEF4444), fontWeight = FontWeight.Bold, fontSize = 12.sp)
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

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { list ->
        uris = list
    }

    ToolScaffold("Images to PDF Maker", onClose) {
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
                        val ok = MediaStoreSaver.saveBytesToDownloads(context, "MediaBook_${System.currentTimeMillis()}.pdf", "application/pdf") {
                            doc.writeTo(it)
                        }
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

@Composable
fun ImageCompressTool(onClose: () -> Unit) {
    val context = LocalContext.current
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var quality by remember { mutableFloatStateOf(70f) }
    var format by remember { mutableStateOf(Bitmap.CompressFormat.JPEG) }
    var resultInfo by remember { mutableStateOf("") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let {
            bitmap = context.contentResolver.openInputStream(it)?.use { s -> BitmapFactory.decodeStream(s) }
            resultInfo = ""
        }
    }

    ToolScaffold("Image Compress & Convert", onClose) {
        Button(onClick = { picker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) { Text("Pick Image") }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("JPG" to Bitmap.CompressFormat.JPEG, "PNG" to Bitmap.CompressFormat.PNG, "WEBP" to Bitmap.CompressFormat.WEBP).forEach { (lbl, fmt) ->
                FilterChip(selected = format == fmt, onClick = { format = fmt }, label = { Text(lbl) })
            }
        }
        Text("Quality: ${quality.toInt()}%")
        Slider(value = quality, onValueChange = { quality = it }, valueRange = 15f..100f)
        bitmap?.let { bmp ->
            Button(
                onClick = {
                    val out = ByteArrayOutputStream()
                    bmp.compress(format, quality.toInt(), out)
                    val kb = out.size() / 1024
                    val ext = when (format) { Bitmap.CompressFormat.PNG -> "png"; Bitmap.CompressFormat.WEBP -> "webp"; else -> "jpg" }
                    val saved = MediaStoreSaver.saveBitmap(context, bmp, "Compressed_${System.currentTimeMillis()}.$ext", format, quality.toInt())
                    resultInfo = if (saved != null) "Saved (~${kb} KB) to Pictures/MediaBook" else "Failed"
                },
                colors = ButtonDefaults.buttonColors(containerColor = AccentBlue),
                modifier = Modifier.fillMaxWidth()
            ) { Text("Compress & Save") }
        }
        if (resultInfo.isNotBlank()) Text(resultInfo, color = Color(0xFF22C55E), fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun DirectDownloaderTool(onClose: () -> Unit) {
    val context = LocalContext.current
    var url by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }

    ToolScaffold("Direct Media Downloader", onClose) {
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

@Composable
fun ColorPaletteTool(onClose: () -> Unit) {
    val context = LocalContext.current
    var swatches by remember { mutableStateOf<List<Int>>(emptyList()) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let {
            val bmp = context.contentResolver.openInputStream(it)?.use { s -> BitmapFactory.decodeStream(s) } ?: return@let
            val small = Bitmap.createScaledBitmap(bmp, 24, 24, true)
            val cols = mutableSetOf<Int>()
            for (x in 0 until 24 step 4) {
                for (y in 0 until 24 step 4) {
                    cols.add(small.getPixel(x, y))
                }
            }
            swatches = cols.take(8)
        }
    }

    ToolScaffold("Color Palette Picker", onClose) {
        Button(onClick = { picker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) { Text("Pick Image / Thumbnail") }
        swatches.forEach { argb ->
            val hex = String.format("#%06X", 0xFFFFFF and argb)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .clickable { copyText(context, hex, "Copied $hex") }
                    .padding(10.dp)
            ) {
                Box(modifier = Modifier.size(36.dp).clip(RoundedCornerShape(8.dp)).background(Color(argb)))
                Spacer(Modifier.width(12.dp))
                Text(hex, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Spacer(Modifier.weight(1f))
                Text("Tap to copy", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun WatermarkMakerTool(onClose: () -> Unit) {
    val context = LocalContext.current
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var text by remember { mutableStateOf("Media Book") }
    var alpha by remember { mutableFloatStateOf(0.75f) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let { bitmap = context.contentResolver.openInputStream(it)?.use { s -> BitmapFactory.decodeStream(s) } }
    }

    ToolScaffold("Image Watermark Maker", onClose) {
        Button(onClick = { picker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) { Text("Pick Image") }
        OutlinedTextField(value = text, onValueChange = { text = it }, label = { Text("Watermark text") }, modifier = Modifier.fillMaxWidth())
        Text("Opacity: ${(alpha * 100).toInt()}%")
        Slider(value = alpha, onValueChange = { alpha = it }, valueRange = 0.1f..1f)
        bitmap?.let { src ->
            Button(
                onClick = {
                    val out = src.copy(Bitmap.Config.ARGB_8888, true)
                    val c = Canvas(out)
                    val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = android.graphics.Color.WHITE
                        this.alpha = (alpha * 255).toInt()
                        textSize = (out.width * 0.06f).coerceAtLeast(28f)
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                        setShadowLayer(6f, 2f, 2f, android.graphics.Color.BLACK)
                    }
                    c.drawText(text, 32f, out.height - 40f, p)
                    val saved = MediaStoreSaver.saveBitmap(context, out, "Watermark_${System.currentTimeMillis()}.jpg")
                    Toast.makeText(context, if (saved != null) "Saved to Pictures/MediaBook" else "Failed", Toast.LENGTH_SHORT).show()
                },
                colors = ButtonDefaults.buttonColors(containerColor = AccentBlue),
                modifier = Modifier.fillMaxWidth()
            ) { Text("Apply & Save") }
        }
    }
}

@Composable
fun QuoteCardTool(onClose: () -> Unit) {
    val context = LocalContext.current
    var quote by remember { mutableStateOf("Stay curious. Keep building.") }
    var author by remember { mutableStateOf("Media Book") }

    ToolScaffold("Quote Card Maker", onClose) {
        OutlinedTextField(value = quote, onValueChange = { quote = it }, label = { Text("Quote / Status text") }, minLines = 3, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = author, onValueChange = { author = it }, label = { Text("Author / Tag") }, modifier = Modifier.fillMaxWidth())
        Button(
            onClick = {
                val bmp = Bitmap.createBitmap(1080, 1080, Bitmap.Config.ARGB_8888)
                val c = Canvas(bmp)
                val bg = Paint().apply {
                    shader = LinearGradient(0f, 0f, 1080f, 1080f, android.graphics.Color.rgb(15, 23, 42), android.graphics.Color.rgb(37, 99, 235), Shader.TileMode.CLAMP)
                }
                c.drawRect(0f, 0f, 1080f, 1080f, bg)
                val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.WHITE; textSize = 64f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD) }
                val ap = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.rgb(147, 197, 253); textSize = 36f }
                val lines = quote.chunked(26)
                var y = 460f - (lines.size * 38f)
                lines.forEach { ln -> c.drawText(ln, 90f, y, tp); y += 84f }
                c.drawText("- $author", 90f, y + 40f, ap)
                val saved = MediaStoreSaver.saveBitmap(context, bmp, "Quote_${System.currentTimeMillis()}.png", Bitmap.CompressFormat.PNG)
                Toast.makeText(context, if (saved != null) "Quote card saved!" else "Failed", Toast.LENGTH_SHORT).show()
            },
            colors = ButtonDefaults.buttonColors(containerColor = AccentBlue),
            modifier = Modifier.fillMaxWidth()
        ) { Text("Generate & Save PNG") }
    }
}

@Composable
fun ScreenTesterTool(onClose: () -> Unit) {
    val colors = listOf(Color.Red, Color.Green, Color.Blue, Color.White, Color.Black)
    var idx by remember { mutableIntStateOf(0) }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(colors[idx])
            .clickable {
                if (idx < colors.lastIndex) idx++ else onClose()
            }
    ) {
        if (idx == 0) {
            Text("Tap to cycle colors (${idx + 1}/${colors.size})", color = Color.White, fontWeight = FontWeight.Bold)
        }
    }
}
