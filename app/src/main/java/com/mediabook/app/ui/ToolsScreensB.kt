package com.mediabook.app.ui

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.StatFs
import android.os.Environment
import android.util.Base64
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mediabook.app.data.MediaStoreSaver
import com.mediabook.app.ui.theme.AccentBlue
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLDecoder
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.spec.SecretKeySpec
import kotlin.math.pow
import kotlin.random.Random

@Composable
fun SrtShifterTool(onClose: () -> Unit) {
    val context = LocalContext.current
    var input by remember { mutableStateOf("") }
    var shiftSec by remember { mutableStateOf("2") }
    var output by remember { mutableStateOf("") }

    ToolScaffold("SRT Subtitle Time Shifter", onClose) {
        OutlinedTextField(value = input, onValueChange = { input = it }, label = { Text("Paste .srt content") }, minLines = 5, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = shiftSec, onValueChange = { shiftSec = it }, label = { Text("Shift seconds (e.g. 2 or -3)") }, modifier = Modifier.fillMaxWidth())
        Button(
            onClick = {
                val deltaMs = (shiftSec.toDoubleOrNull() ?: 0.0).toLong() * 1000L
                output = Regex("(\\d{2}):(\\d{2}):(\\d{2}),(\\d{3})").replace(input) { m ->
                    val h = m.groupValues[1].toLong()
                    val min = m.groupValues[2].toLong()
                    val s = m.groupValues[3].toLong()
                    val ms = m.groupValues[4].toLong()
                    val total = (h * 3600000 + min * 60000 + s * 1000 + ms + deltaMs).coerceAtLeast(0L)
                    "%02d:%02d:%02d,%03d".format(total / 3600000, (total % 3600000) / 60000, (total % 60000) / 1000, total % 1000)
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = AccentBlue),
            modifier = Modifier.fillMaxWidth()
        ) { Text("Shift Timestamps") }
        if (output.isNotBlank()) {
            OutlinedTextField(value = output, onValueChange = {}, readOnly = true, minLines = 4, modifier = Modifier.fillMaxWidth())
            Button(onClick = { copyText(context, output, "Shifted SRT copied") }, modifier = Modifier.fillMaxWidth()) { Text("Copy Shifted SRT") }
        }
    }
}

@Composable
fun TextCleanerTool(onClose: () -> Unit) {
    val context = LocalContext.current
    var text by remember { mutableStateOf("") }
    ToolScaffold("Text Cleaner & Case Converter", onClose) {
        OutlinedTextField(value = text, onValueChange = { text = it }, label = { Text("Input text") }, minLines = 5, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { text = text.uppercase() }, modifier = Modifier.weight(1f)) { Text("UPPER") }
            Button(onClick = { text = text.lowercase() }, modifier = Modifier.weight(1f)) { Text("lower") }
            Button(onClick = { text = text.split(" ").joinToString(" ") { it.replaceFirstChar { c -> c.uppercase() } } }, modifier = Modifier.weight(1f)) { Text("Title") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { text = text.replace(Regex("\\s+"), " ").trim() }, modifier = Modifier.weight(1f)) { Text("Trim Spaces") }
            Button(onClick = { text = text.lines().map { it.trim() }.filter { it.isNotEmpty() }.distinct().joinToString("\n") }, modifier = Modifier.weight(1f)) { Text("Dedupe Lines") }
        }
        Button(onClick = { copyText(context, text) }, colors = ButtonDefaults.buttonColors(containerColor = AccentBlue), modifier = Modifier.fillMaxWidth()) { Text("Copy Result") }
    }
}

@Composable
fun WordCounterTool(onClose: () -> Unit) {
    var text by remember { mutableStateOf("") }
    val words = text.trim().split(Regex("\\s+")).count { it.isNotBlank() }
    val chars = text.length
    val readMin = (words / 200.0).let { if (it < 1.0 && words > 0) "< 1 min" else "${it.toInt().coerceAtLeast(0)} min" }
    ToolScaffold("Word & Reading Time Counter", onClose) {
        OutlinedTextField(value = text, onValueChange = { text = it }, label = { Text("Paste article or note") }, minLines = 6, modifier = Modifier.fillMaxWidth())
        Text("Words: $words   •   Characters: $chars   •   Lines: ${if (text.isEmpty()) 0 else text.lines().size}", fontWeight = FontWeight.Bold)
        Text("Estimated Reading Time: $readMin", fontSize = 14.sp)
    }
}

@Composable
fun JsonFormatterTool(onClose: () -> Unit) {
    val context = LocalContext.current
    var input by remember { mutableStateOf("") }
    var result by remember { mutableStateOf("") }
    ToolScaffold("JSON Formatter & Validator", onClose) {
        OutlinedTextField(value = input, onValueChange = { input = it }, label = { Text("Paste JSON") }, minLines = 5, modifier = Modifier.fillMaxWidth())
        Button(
            onClick = {
                result = runCatching {
                    val t = input.trim()
                    if (t.startsWith("[")) JSONArray(t).toString(2) else JSONObject(t).toString(2)
                }.getOrElse { "Invalid JSON: ${it.message}" }
            },
            colors = ButtonDefaults.buttonColors(containerColor = AccentBlue),
            modifier = Modifier.fillMaxWidth()
        ) { Text("Format & Validate") }
        if (result.isNotBlank()) {
            OutlinedTextField(value = result, onValueChange = {}, readOnly = true, minLines = 5, modifier = Modifier.fillMaxWidth())
            Button(onClick = { copyText(context, result) }, modifier = Modifier.fillMaxWidth()) { Text("Copy") }
        }
    }
}

@Composable
fun Base64CodecTool(onClose: () -> Unit) {
    val context = LocalContext.current
    var input by remember { mutableStateOf("") }
    var output by remember { mutableStateOf("") }
    ToolScaffold("Base64 & URL Codec", onClose) {
        OutlinedTextField(value = input, onValueChange = { input = it }, label = { Text("Input") }, minLines = 3, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { output = Base64.encodeToString(input.toByteArray(), Base64.NO_WRAP) }, modifier = Modifier.weight(1f)) { Text("B64 Enc") }
            Button(onClick = { output = runCatching { String(Base64.decode(input, Base64.DEFAULT)) }.getOrElse { "Error" } }, modifier = Modifier.weight(1f)) { Text("B64 Dec") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { output = URLEncoder.encode(input, "UTF-8") }, modifier = Modifier.weight(1f)) { Text("URL Enc") }
            Button(onClick = { output = runCatching { URLDecoder.decode(input, "UTF-8") }.getOrElse { "Error" } }, modifier = Modifier.weight(1f)) { Text("URL Dec") }
        }
        if (output.isNotBlank()) {
            OutlinedTextField(value = output, onValueChange = {}, readOnly = true, modifier = Modifier.fillMaxWidth())
            Button(onClick = { copyText(context, output) }, colors = ButtonDefaults.buttonColors(containerColor = AccentBlue), modifier = Modifier.fillMaxWidth()) { Text("Copy") }
        }
    }
}

@Composable
fun HashGeneratorTool(onClose: () -> Unit) {
    val context = LocalContext.current
    var input by remember { mutableStateOf("") }
    fun hash(alg: String): String = MessageDigest.getInstance(alg).digest(input.toByteArray()).joinToString("") { "%02x".format(it) }
    ToolScaffold("Hash Generator", onClose) {
        OutlinedTextField(value = input, onValueChange = { input = it }, label = { Text("Enter text") }, modifier = Modifier.fillMaxWidth())
        if (input.isNotEmpty()) {
            val md5 = hash("MD5")
            val sha = hash("SHA-256")
            Text("MD5: $md5", fontSize = 12.sp)
            Button(onClick = { copyText(context, md5, "MD5 copied") }) { Text("Copy MD5") }
            Text("SHA-256: $sha", fontSize = 12.sp)
            Button(onClick = { copyText(context, sha, "SHA-256 copied") }) { Text("Copy SHA-256") }
        }
    }
}

@Composable
fun DownloadTimeCalcTool(onClose: () -> Unit) {
    var sizeVal by remember { mutableStateOf("2") }
    var isGb by remember { mutableStateOf(true) }
    var speedMbps by remember { mutableStateOf("20") }
    val sizeMb = (sizeVal.toDoubleOrNull() ?: 0.0) * if (isGb) 1024.0 else 1.0
    val mbPerSec = (speedMbps.toDoubleOrNull() ?: 1.0) / 8.0
    val sec = if (mbPerSec > 0) (sizeMb / mbPerSec).toLong() else 0L
    ToolScaffold("Download Time Calculator", onClose) {
        OutlinedTextField(value = sizeVal, onValueChange = { sizeVal = it }, label = { Text("File size") }, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = isGb, onClick = { isGb = true }, label = { Text("GB") })
            FilterChip(selected = !isGb, onClick = { isGb = false }, label = { Text("MB") })
        }
        OutlinedTextField(value = speedMbps, onValueChange = { speedMbps = it }, label = { Text("Internet speed (Mbps)") }, modifier = Modifier.fillMaxWidth())
        Text("Speed: %.2f MB/s".format(mbPerSec), fontSize = 14.sp)
        Text("Estimated Time: ${sec / 3600}h ${(sec % 3600) / 60}m ${sec % 60}s", fontSize = 18.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun GstDiscountCalcTool(onClose: () -> Unit) {
    var price by remember { mutableStateOf("1000") }
    var discount by remember { mutableStateOf("10") }
    var gst by remember { mutableFloatStateOf(18f) }
    val p = price.toDoubleOrNull() ?: 0.0
    val afterDisc = p * (1.0 - (discount.toDoubleOrNull() ?: 0.0) / 100.0)
    val gstAmt = afterDisc * (gst / 100.0)
    val finalTotal = afterDisc + gstAmt
    ToolScaffold("GST & Discount Calculator", onClose) {
        OutlinedTextField(value = price, onValueChange = { price = it }, label = { Text("Base Price") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = discount, onValueChange = { discount = it }, label = { Text("Discount %") }, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(0f, 5f, 12f, 18f, 28f).forEach { g -> FilterChip(selected = gst == g, onClick = { gst = g }, label = { Text("${g.toInt()}%") }) }
        }
        Text("After Discount: %.2f".format(afterDisc))
        Text("GST Amount: %.2f".format(gstAmt))
        Text("Final Price: %.2f".format(finalTotal), fontSize = 20.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun EmiCalcTool(onClose: () -> Unit) {
    var principal by remember { mutableStateOf("100000") }
    var annualRate by remember { mutableStateOf("10") }
    var months by remember { mutableStateOf("12") }
    val p = principal.toDoubleOrNull() ?: 0.0
    val r = (annualRate.toDoubleOrNull() ?: 0.0) / 1200.0
    val n = (months.toDoubleOrNull() ?: 1.0).coerceAtLeast(1.0)
    val emi = if (r == 0.0) p / n else p * r * (1 + r).pow(n) / ((1 + r).pow(n) - 1)
    val total = emi * n
    ToolScaffold("EMI Calculator", onClose) {
        OutlinedTextField(value = principal, onValueChange = { principal = it }, label = { Text("Loan Amount") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = annualRate, onValueChange = { annualRate = it }, label = { Text("Interest Rate (% p.a.)") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = months, onValueChange = { months = it }, label = { Text("Tenure (Months)") }, modifier = Modifier.fillMaxWidth())
        Text("Monthly EMI: %.2f".format(emi), fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text("Total Interest: %.2f".format(total - p))
        Text("Total Payable: %.2f".format(total))
    }
}

@Composable
fun AgeDateCalcTool(onClose: () -> Unit) {
    var birthYear by remember { mutableStateOf("2000") }
    var currentYear by remember { mutableStateOf("2026") }
    val yrs = ((currentYear.toIntOrNull() ?: 2026) - (birthYear.toIntOrNull() ?: 2000)).coerceAtLeast(0)
    ToolScaffold("Age & Year Difference", onClose) {
        OutlinedTextField(value = birthYear, onValueChange = { birthYear = it }, label = { Text("Start / Birth Year") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = currentYear, onValueChange = { currentYear = it }, label = { Text("Target / Current Year") }, modifier = Modifier.fillMaxWidth())
        Text("Difference: $yrs Years (~${yrs * 12} Months / ~${yrs * 365} Days)", fontSize = 18.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun UnitConverterTool(onClose: () -> Unit) {
    var value by remember { mutableStateOf("1") }
    var mode by remember { mutableIntStateOf(0) }
    val v = value.toDoubleOrNull() ?: 0.0
    val out = when (mode) {
        0 -> "%.2f m = %.2f ft = %.4f km".format(v, v * 3.28084, v / 1000.0)
        1 -> "%.2f kg = %.2f lbs = %.0f g".format(v, v * 2.20462, v * 1000.0)
        2 -> "%.1f C = %.1f F = %.1f K".format(v, v * 9 / 5 + 32, v + 273.15)
        else -> "%.2f Katha = %.1f SqFt = %.4f Bigha".format(v, v * 720.0, v / 20.0)
    }
    ToolScaffold("Unit Converter Pro", onClose) {
        OutlinedTextField(value = value, onValueChange = { value = it }, label = { Text("Value") }, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("Length", "Weight", "Temp", "Land").forEachIndexed { i, lbl ->
                FilterChip(selected = mode == i, onClick = { mode = i }, label = { Text(lbl) })
            }
        }
        Text(out, fontSize = 16.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun PomodoroTimerTool(onClose: () -> Unit) {
    var secondsLeft by remember { mutableIntStateOf(25 * 60) }
    var running by remember { mutableStateOf(false) }
    LaunchedEffect(running) {
        while (running && secondsLeft > 0) {
            delay(1000)
            secondsLeft--
        }
        if (secondsLeft == 0) running = false
    }
    ToolScaffold("Pomodoro Focus Timer", onClose) {
        Text("%02d:%02d".format(secondsLeft / 60, secondsLeft % 60), fontSize = 48.sp, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { running = !running }, colors = ButtonDefaults.buttonColors(containerColor = AccentBlue), modifier = Modifier.weight(1f)) {
                Text(if (running) "Pause" else "Start")
            }
            Button(onClick = { running = false; secondsLeft = 25 * 60 }, modifier = Modifier.weight(1f)) { Text("25m") }
            Button(onClick = { running = false; secondsLeft = 5 * 60 }, modifier = Modifier.weight(1f)) { Text("5m") }
        }
    }
}

@Composable
fun PasswordGenTool(onClose: () -> Unit) {
    val context = LocalContext.current
    var len by remember { mutableFloatStateOf(16f) }
    var includeSymbols by remember { mutableStateOf(true) }
    var generated by remember { mutableStateOf("") }
    fun gen() {
        val pool = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789" + if (includeSymbols) "!@#$%&*_-+=" else ""
        generated = (1..len.toInt()).map { pool[Random.nextInt(pool.length)] }.joinToString("")
    }
    LaunchedEffect(Unit) { gen() }
    ToolScaffold("Strong Password Generator", onClose) {
        Text("Length: ${len.toInt()}")
        Slider(value = len, onValueChange = { len = it }, valueRange = 6f..32f)
        FilterChip(selected = includeSymbols, onClick = { includeSymbols = !includeSymbols }, label = { Text("Include Symbols") })
        OutlinedTextField(value = generated, onValueChange = {}, readOnly = true, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { gen() }, modifier = Modifier.weight(1f)) { Text("Regenerate") }
            Button(onClick = { copyText(context, generated, "Password copied") }, colors = ButtonDefaults.buttonColors(containerColor = AccentBlue), modifier = Modifier.weight(1f)) { Text("Copy") }
        }
    }
}

@Composable
fun AesEncryptTool(onClose: () -> Unit) {
    val context = LocalContext.current
    var text by remember { mutableStateOf("") }
    var key by remember { mutableStateOf("") }
    var output by remember { mutableStateOf("") }
    fun buildKey(pass: String): SecretKeySpec {
        val digest = MessageDigest.getInstance("SHA-256").digest(pass.toByteArray())
        return SecretKeySpec(digest.copyOf(16), "AES")
    }
    ToolScaffold("Local Text Encrypt (AES)", onClose) {
        OutlinedTextField(value = key, onValueChange = { key = it }, label = { Text("Secret password") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = text, onValueChange = { text = it }, label = { Text("Message / encrypted text") }, minLines = 3, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = {
                output = runCatching {
                    val c = Cipher.getInstance("AES")
                    c.init(Cipher.ENCRYPT_MODE, buildKey(key))
                    Base64.encodeToString(c.doFinal(text.toByteArray()), Base64.NO_WRAP)
                }.getOrElse { "Error: ${it.message}" }
            }, modifier = Modifier.weight(1f)) { Text("Encrypt") }
            Button(onClick = {
                output = runCatching {
                    val c = Cipher.getInstance("AES")
                    c.init(Cipher.DECRYPT_MODE, buildKey(key))
                    String(c.doFinal(Base64.decode(text, Base64.DEFAULT)))
                }.getOrElse { "Wrong key or text" }
            }, modifier = Modifier.weight(1f)) { Text("Decrypt") }
        }
        if (output.isNotBlank()) {
            OutlinedTextField(value = output, onValueChange = {}, readOnly = true, modifier = Modifier.fillMaxWidth())
            Button(onClick = { copyText(context, output) }, colors = ButtonDefaults.buttonColors(containerColor = AccentBlue), modifier = Modifier.fillMaxWidth()) { Text("Copy") }
        }
    }
}

@Composable
fun DeviceInfoTool(onClose: () -> Unit) {
    val context = LocalContext.current
    val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    val memInfo = ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
    val stat = StatFs(Environment.getDataDirectory().path)
    val freeGb = stat.availableBytes / (1024.0 * 1024.0 * 1024.0)
    val totalGb = stat.totalBytes / (1024.0 * 1024.0 * 1024.0)
    ToolScaffold("Device & Storage Info", onClose) {
        Text("Model: ${Build.MANUFACTURER} ${Build.MODEL}", fontWeight = FontWeight.Bold)
        Text("Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
        Text("RAM Free: %.2f GB / %.2f GB".format(memInfo.availMem / (1024.0 * 1024.0 * 1024.0), memInfo.totalMem / (1024.0 * 1024.0 * 1024.0)))
        Text("Storage Free: %.2f GB / %.2f GB".format(freeGb, totalGb))
        Text("Hardware: ${Build.HARDWARE}")
    }
}

@Composable
fun RandomUuidTool(onClose: () -> Unit) {
    val context = LocalContext.current
    var result by remember { mutableStateOf("Tap any button below") }
    ToolScaffold("Random Picker & UUID", onClose) {
        Text(result, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { result = if (Random.nextBoolean()) "HEADS" else "TAILS" }, modifier = Modifier.weight(1f)) { Text("Coin Flip") }
            Button(onClick = { result = "Dice: ${Random.nextInt(1, 7)}" }, modifier = Modifier.weight(1f)) { Text("Roll Dice") }
        }
        Button(onClick = { result = UUID.randomUUID().toString() }, colors = ButtonDefaults.buttonColors(containerColor = AccentBlue), modifier = Modifier.fillMaxWidth()) { Text("Generate UUID") }
        Button(onClick = { copyText(context, result) }, modifier = Modifier.fillMaxWidth()) { Text("Copy Result") }
    }
}

@Composable
fun HtmlExportTool(viewModel: MediaViewModel, onClose: () -> Unit) {
    val context = LocalContext.current
    val items by viewModel.allItems.collectAsState()
    ToolScaffold("Export HTML Notebook", onClose) {
        Text("Exports all ${items.size} saved links as a clean, searchable HTML file in Downloads/MediaBook.", fontSize = 13.sp)
        Button(
            onClick = {
                val rows = items.joinToString("\n") {
                    "<div style='padding:12px;margin:8px 0;background:#161a23;border-radius:10px;'><b>${it.formatBadge}</b> — <a style='color:#60a5fa' href='${it.url}'>${it.title}</a><br/><small style='color:#9ca3af'>${it.note}</small></div>"
                }
                val html = "<html><body style='background:#0d0f14;color:#fff;font-family:sans-serif;padding:20px'><h2>Media Book Export (${items.size})</h2>$rows</body></html>"
                val ok = MediaStoreSaver.saveBytesToDownloads(context, "MediaBook_${System.currentTimeMillis()}.html", "text/html") {
                    it.write(html.toByteArray(Charsets.UTF_8))
                }
                Toast.makeText(context, if (ok) "Saved HTML in Downloads/MediaBook" else "Export failed", Toast.LENGTH_SHORT).show()
            },
            colors = ButtonDefaults.buttonColors(containerColor = AccentBlue),
            modifier = Modifier.fillMaxWidth()
        ) { Text("Export HTML Notebook") }
    }
}
