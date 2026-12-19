package com.mediabook.app.ui

import android.app.ActivityManager
import android.app.DatePickerDialog
import android.content.Context
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.util.Base64
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit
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

    ToolScaffold("SRT Subtitle Time Shifter", onClose, "Sync delayed movie subtitles") {
        ToolSectionCard {
            OutlinedTextField(value = input, onValueChange = { input = it }, label = { Text("Paste .srt content") }, minLines = 5, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = shiftSec, onValueChange = { shiftSec = it }, label = { Text("Shift seconds (e.g. 2 or -3)") }, modifier = Modifier.fillMaxWidth())
            Button(
                onClick = {
                    val deltaMs = (shiftSec.toDoubleOrNull() ?: 0.0).toLong() * 1000L
                    output = Regex("(\\d{2}):(\\d{2}):(\\d{2}),(\\d{3})").replace(input) { m ->
                        val total = (m.groupValues[1].toLong() * 3600000 + m.groupValues[2].toLong() * 60000 + m.groupValues[3].toLong() * 1000 + m.groupValues[4].toLong() + deltaMs).coerceAtLeast(0L)
                        "%02d:%02d:%02d,%03d".format(total / 3600000, (total % 3600000) / 60000, (total % 60000) / 1000, total % 1000)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = AccentBlue),
                modifier = Modifier.fillMaxWidth()
            ) { Text("Shift Timestamps") }
        }
        if (output.isNotBlank()) {
            ToolSectionCard(title = "RESULT") {
                OutlinedTextField(value = output, onValueChange = {}, readOnly = true, minLines = 4, modifier = Modifier.fillMaxWidth())
                Button(onClick = { copyText(context, output, "Shifted SRT copied") }, modifier = Modifier.fillMaxWidth()) { Text("Copy Shifted SRT") }
            }
        }
    }
}

@Composable
fun TextCleanerTool(onClose: () -> Unit) {
    val context = LocalContext.current
    var text by remember { mutableStateOf("") }
    ToolScaffold("Text Cleaner & Case Converter", onClose, "Format, trim & dedupe instantly") {
        ToolSectionCard {
            OutlinedTextField(value = text, onValueChange = { text = it }, label = { Text("Input text") }, minLines = 5, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { text = text.uppercase() }, modifier = Modifier.weight(1f)) { Text("UPPER") }
                OutlinedButton(onClick = { text = text.lowercase() }, modifier = Modifier.weight(1f)) { Text("lower") }
                OutlinedButton(onClick = { text = text.split(" ").joinToString(" ") { it.replaceFirstChar { c -> c.uppercase() } } }, modifier = Modifier.weight(1f)) { Text("Title") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { text = text.replace(Regex("\\s+"), " ").trim() }, modifier = Modifier.weight(1f)) { Text("Trim Spaces") }
                OutlinedButton(onClick = { text = text.lines().map { it.trim() }.filter { it.isNotEmpty() }.distinct().joinToString("\n") }, modifier = Modifier.weight(1f)) { Text("Dedupe Lines") }
            }
            Button(onClick = { copyText(context, text) }, colors = ButtonDefaults.buttonColors(containerColor = AccentBlue), modifier = Modifier.fillMaxWidth()) { Text("Copy Result") }
        }
    }
}

@Composable
fun WordCounterTool(onClose: () -> Unit) {
    var text by remember { mutableStateOf("") }
    val words = text.trim().split(Regex("\\s+")).count { it.isNotBlank() }
    val chars = text.length
    val charsNoSpace = text.count { !it.isWhitespace() }
    val readMin = (words / 200.0).let { if (it < 1.0 && words > 0) "< 1 min" else "${it.toInt().coerceAtLeast(0)} min" }
    ToolScaffold("Word & Reading Time Counter", onClose, "Live writing stats") {
        ToolSectionCard {
            OutlinedTextField(value = text, onValueChange = { text = it }, label = { Text("Paste article or note") }, minLines = 6, modifier = Modifier.fillMaxWidth())
        }
        ToolResultCard("Total Words", "$words Words", AccentBlue, "Estimated reading time: $readMin")
        ToolSectionCard(title = "BREAKDOWN") {
            ToolKvRow("Characters (with spaces)", "$chars")
            ToolKvRow("Characters (no spaces)", "$charsNoSpace")
            ToolKvRow("Lines", "${if (text.isEmpty()) 0 else text.lines().size}")
            ToolKvRow("Reading Time (~200 wpm)", readMin)
        }
    }
}

@Composable
fun JsonFormatterTool(onClose: () -> Unit) {
    val context = LocalContext.current
    var input by remember { mutableStateOf("") }
    var result by remember { mutableStateOf("") }
    ToolScaffold("JSON Formatter & Validator", onClose, "Pretty-print & syntax check") {
        ToolSectionCard {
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
        }
        if (result.isNotBlank()) {
            ToolSectionCard(title = "FORMATTED OUTPUT") {
                OutlinedTextField(value = result, onValueChange = {}, readOnly = true, minLines = 5, modifier = Modifier.fillMaxWidth())
                Button(onClick = { copyText(context, result) }, modifier = Modifier.fillMaxWidth()) { Text("Copy JSON") }
            }
        }
    }
}

@Composable
fun Base64CodecTool(onClose: () -> Unit) {
    val context = LocalContext.current
    var input by remember { mutableStateOf("") }
    var output by remember { mutableStateOf("") }
    ToolScaffold("Base64 & URL Codec", onClose, "Instant encode & decode") {
        ToolSectionCard {
            OutlinedTextField(value = input, onValueChange = { input = it }, label = { Text("Input") }, minLines = 3, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { output = Base64.encodeToString(input.toByteArray(), Base64.NO_WRAP) }, modifier = Modifier.weight(1f)) { Text("B64 Enc") }
                OutlinedButton(onClick = { output = runCatching { String(Base64.decode(input, Base64.DEFAULT)) }.getOrElse { "Error" } }, modifier = Modifier.weight(1f)) { Text("B64 Dec") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { output = URLEncoder.encode(input, "UTF-8") }, modifier = Modifier.weight(1f)) { Text("URL Enc") }
                OutlinedButton(onClick = { output = runCatching { URLDecoder.decode(input, "UTF-8") }.getOrElse { "Error" } }, modifier = Modifier.weight(1f)) { Text("URL Dec") }
            }
        }
        if (output.isNotBlank()) {
            ToolResultCard("Output", output)
            Button(onClick = { copyText(context, output) }, colors = ButtonDefaults.buttonColors(containerColor = AccentBlue), modifier = Modifier.fillMaxWidth()) { Text("Copy") }
        }
    }
}

@Composable
fun HashGeneratorTool(onClose: () -> Unit) {
    val context = LocalContext.current
    var input by remember { mutableStateOf("") }
    fun hash(alg: String): String = MessageDigest.getInstance(alg).digest(input.toByteArray()).joinToString("") { "%02x".format(it) }
    ToolScaffold("Hash Generator", onClose, "MD5 & SHA-256 checksums") {
        ToolSectionCard {
            OutlinedTextField(value = input, onValueChange = { input = it }, label = { Text("Enter text") }, modifier = Modifier.fillMaxWidth())
        }
        if (input.isNotEmpty()) {
            val md5 = hash("MD5")
            val sha = hash("SHA-256")
            ToolResultCard("MD5", md5, Color(0xFF8B5CF6))
            OutlinedButton(onClick = { copyText(context, md5, "MD5 copied") }, modifier = Modifier.fillMaxWidth()) { Text("Copy MD5") }
            ToolResultCard("SHA-256", sha, AccentBlue)
            OutlinedButton(onClick = { copyText(context, sha, "SHA-256 copied") }, modifier = Modifier.fillMaxWidth()) { Text("Copy SHA-256") }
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
    ToolScaffold("Download Time Calculator", onClose, "ETA by file size & Mbps speed") {
        ToolSectionCard {
            OutlinedTextField(value = sizeVal, onValueChange = { sizeVal = it }, label = { Text("File size") }, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = isGb, onClick = { isGb = true }, label = { Text("GB") })
                FilterChip(selected = !isGb, onClick = { isGb = false }, label = { Text("MB") })
            }
            OutlinedTextField(value = speedMbps, onValueChange = { speedMbps = it }, label = { Text("Internet speed (Mbps)") }, modifier = Modifier.fillMaxWidth())
        }
        ToolResultCard("Estimated Time", "${sec / 3600}h ${(sec % 3600) / 60}m ${sec % 60}s", Color(0xFF10B981), "Effective speed: %.2f MB/s".format(mbPerSec))
        ToolSectionCard(title = "SIZE CONVERSION") {
            ToolKvRow("Megabytes (MB)", "%.1f MB".format(sizeMb))
            ToolKvRow("Gigabytes (GB)", "%.3f GB".format(sizeMb / 1024.0))
        }
    }
}

@Composable
fun GstDiscountCalcTool(onClose: () -> Unit) {
    val context = LocalContext.current
    var price by remember { mutableStateOf("1000") }
    var qty by remember { mutableStateOf("1") }
    var discount by remember { mutableStateOf("10") }
    var gst by remember { mutableFloatStateOf(18f) }
    var isInclusive by remember { mutableStateOf(false) }

    val base = (price.toDoubleOrNull() ?: 0.0) * (qty.toDoubleOrNull() ?: 1.0).coerceAtLeast(1.0)
    val discAmt = base * ((discount.toDoubleOrNull() ?: 0.0) / 100.0)
    val afterDisc = base - discAmt
    val gstAmt = if (isInclusive) afterDisc - (afterDisc / (1.0 + gst / 100.0)) else afterDisc * (gst / 100.0)
    val netBeforeTax = if (isInclusive) afterDisc - gstAmt else afterDisc
    val finalTotal = if (isInclusive) afterDisc else afterDisc + gstAmt
    val halfGst = gstAmt / 2.0

    ToolScaffold("GST & Discount Pro", onClose, "Inclusive/Exclusive • CGST + SGST • Bill Copy") {
        ToolSectionCard(title = "INPUTS") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = price, onValueChange = { price = it }, label = { Text("Unit Price (Rs)") }, modifier = Modifier.weight(1f))
                OutlinedTextField(value = qty, onValueChange = { qty = it }, label = { Text("Qty") }, modifier = Modifier.weight(0.6f))
            }
            OutlinedTextField(value = discount, onValueChange = { discount = it }, label = { Text("Discount (%)") }, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = !isInclusive, onClick = { isInclusive = false }, label = { Text("Exclusive GST") })
                FilterChip(selected = isInclusive, onClick = { isInclusive = true }, label = { Text("Inclusive GST") })
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(0f, 5f, 12f, 18f, 28f).forEach { g ->
                    FilterChip(selected = gst == g, onClick = { gst = g }, label = { Text("${g.toInt()}%") })
                }
            }
        }
        ToolResultCard("Final Payable Total", "Rs %.2f".format(finalTotal), Color(0xFFF97316), "Tax Mode: ${if (isInclusive) "Inclusive" else "Exclusive"} ${gst.toInt()}% GST")
        ToolSectionCard(title = "TAX BREAKDOWN") {
            ToolKvRow("Base Subtotal", "Rs %.2f".format(base))
            ToolKvRow("Discount Saved", "- Rs %.2f".format(discAmt), Color(0xFF22C55E))
            ToolKvRow("Taxable Value", "Rs %.2f".format(netBeforeTax))
            ToolKvRow("CGST (${gst / 2f}%)", "Rs %.2f".format(halfGst))
            ToolKvRow("SGST (${gst / 2f}%)", "Rs %.2f".format(halfGst))
            ToolKvRow("Total IGST (${gst.toInt()}%)", "Rs %.2f".format(gstAmt))
        }
        Button(
            onClick = {
                val summary = "Subtotal: Rs %.2f\nDiscount: -Rs %.2f\nTaxable: Rs %.2f\nGST (${gst.toInt()}%%): Rs %.2f (CGST %.2f + SGST %.2f)\nFinal Total: Rs %.2f"
                    .format(base, discAmt, netBeforeTax, gstAmt, halfGst, halfGst, finalTotal)
                copyText(context, summary, "Bill summary copied")
            },
            colors = ButtonDefaults.buttonColors(containerColor = AccentBlue),
            modifier = Modifier.fillMaxWidth()
        ) { Text("Copy Bill Summary") }
    }
}

@Composable
fun EmiCalcTool(onClose: () -> Unit) {
    val context = LocalContext.current
    var principal by remember { mutableStateOf("100000") }
    var annualRate by remember { mutableStateOf("10") }
    var months by remember { mutableStateOf("24") }
    val p = principal.toDoubleOrNull() ?: 0.0
    val r = (annualRate.toDoubleOrNull() ?: 0.0) / 1200.0
    val n = (months.toDoubleOrNull() ?: 1.0).coerceAtLeast(1.0)
    val emi = if (r == 0.0) p / n else p * r * (1 + r).pow(n) / ((1 + r).pow(n) - 1)
    val total = emi * n
    val interest = (total - p).coerceAtLeast(0.0)
    val pRatio = if (total > 0) (p / total).toFloat().coerceIn(0.05f, 0.95f) else 0.5f

    ToolScaffold("EMI & Loan Pro", onClose, "Monthly EMI • Ratio Bar • Summary") {
        ToolSectionCard(title = "LOAN DETAILS") {
            OutlinedTextField(value = principal, onValueChange = { principal = it }, label = { Text("Loan Amount (Rs)") }, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = annualRate, onValueChange = { annualRate = it }, label = { Text("Rate (% p.a.)") }, modifier = Modifier.weight(1f))
                OutlinedTextField(value = months, onValueChange = { months = it }, label = { Text("Months") }, modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("12" to "1Y", "24" to "2Y", "36" to "3Y", "60" to "5Y", "120" to "10Y").forEach { (m, lbl) ->
                    FilterChip(selected = months == m, onClick = { months = m }, label = { Text(lbl) })
                }
            }
        }
        ToolResultCard("Monthly EMI", "Rs %.2f".format(emi), AccentBlue, "Payable over ${n.toInt()} months")
        ToolSectionCard(title = "PRINCIPAL VS INTEREST") {
            Row(modifier = Modifier.fillMaxWidth().height(12.dp).clip(CircleShape).background(Color(0xFFEF4444))) {
                Box(modifier = Modifier.fillMaxWidth(pRatio).fillMaxHeight().background(AccentBlue))
            }
            ToolKvRow("Principal (${(pRatio * 100).toInt()}%)", "Rs %.2f".format(p), AccentBlue)
            ToolKvRow("Total Interest (${((1f - pRatio) * 100).toInt()}%)", "Rs %.2f".format(interest), Color(0xFFEF4444))
            ToolKvRow("Total Repayment", "Rs %.2f".format(total))
        }
        Button(
            onClick = {
                copyText(context, "Loan: Rs %.0f @ ${annualRate}%% for ${n.toInt()}m\nEMI: Rs %.2f\nInterest: Rs %.2f\nTotal: Rs %.2f".format(p, emi, interest, total), "EMI summary copied")
            },
            colors = ButtonDefaults.buttonColors(containerColor = AccentBlue),
            modifier = Modifier.fillMaxWidth()
        ) { Text("Copy Loan Summary") }
    }
}

@Composable
fun AgeDateCalcTool(onClose: () -> Unit) {
    val context = LocalContext.current
    val fmt = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }
    var startCal by remember { mutableStateOf(Calendar.getInstance().apply { set(2000, Calendar.JANUARY, 1) }) }
    var endCal by remember { mutableStateOf(Calendar.getInstance()) }

    fun pickDate(current: Calendar, onPicked: (Calendar) -> Unit) {
        DatePickerDialog(
            context,
            { _, y, m, d ->
                val nc = Calendar.getInstance().apply { set(y, m, d, 0, 0, 0) }
                onPicked(nc)
            },
            current.get(Calendar.YEAR),
            current.get(Calendar.MONTH),
            current.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    val diffMs = (endCal.timeInMillis - startCal.timeInMillis).coerceAtLeast(0L)
    val totalDays = TimeUnit.MILLISECONDS.toDays(diffMs)
    val totalWeeks = totalDays / 7L
    val totalHours = totalDays * 24L
    var years = endCal.get(Calendar.YEAR) - startCal.get(Calendar.YEAR)
    var months = endCal.get(Calendar.MONTH) - startCal.get(Calendar.MONTH)
    var days = endCal.get(Calendar.DAY_OF_MONTH) - startCal.get(Calendar.DAY_OF_MONTH)
    if (days < 0) { months--; days += 30 }
    if (months < 0) { years--; months += 12 }
    val weekday = SimpleDateFormat("EEEE", Locale.getDefault()).format(startCal.time)

    val nextBday = Calendar.getInstance().apply {
        set(endCal.get(Calendar.YEAR), startCal.get(Calendar.MONTH), startCal.get(Calendar.DAY_OF_MONTH), 0, 0, 0)
        if (before(endCal)) add(Calendar.YEAR, 1)
    }
    val daysToNextBday = TimeUnit.MILLISECONDS.toDays((nextBday.timeInMillis - endCal.timeInMillis).coerceAtLeast(0L))

    ToolScaffold("Age & Date Calculator Pro", onClose, "Exact DD/MM/YYYY • Next Birthday Countdown") {
        ToolSectionCard(title = "SELECT DATES") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = { pickDate(startCal) { startCal = it } }, modifier = Modifier.weight(1f)) {
                    Text("Birth: ${fmt.format(startCal.time)}", fontSize = 12.sp)
                }
                OutlinedButton(onClick = { pickDate(endCal) { endCal = it } }, modifier = Modifier.weight(1f)) {
                    Text("Target: ${fmt.format(endCal.time)}", fontSize = 12.sp)
                }
            }
        }
        ToolResultCard(
            label = "Exact Age / Difference",
            value = "${years.coerceAtLeast(0)} Years, ${months.coerceAtLeast(0)} Months, ${days.coerceAtLeast(0)} Days",
            accent = Color(0xFFEC4899),
            subtext = "Born on a $weekday"
        )
        ToolSectionCard(title = "DETAILED BREAKDOWN") {
            ToolKvRow("Total Months", "${(years * 12 + months).coerceAtLeast(0)} months")
            ToolKvRow("Total Weeks", "$totalWeeks weeks")
            ToolKvRow("Total Days", "$totalDays days")
            ToolKvRow("Total Hours", "$totalHours hours")
            ToolKvRow("Next Birthday In", "$daysToNextBday days", AccentBlue)
        }
    }
}

@Composable
fun UnitConverterTool(onClose: () -> Unit) {
    var value by remember { mutableStateOf("1") }
    var mode by remember { mutableIntStateOf(0) }
    val v = value.toDoubleOrNull() ?: 0.0
    ToolScaffold("Unit Converter Pro", onClose, "Length • Weight • Temp • Data • Land") {
        ToolSectionCard {
            OutlinedTextField(value = value, onValueChange = { value = it }, label = { Text("Enter Value") }, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                listOf("Length", "Weight", "Temp", "Data", "Land").forEachIndexed { i, lbl ->
                    FilterChip(selected = mode == i, onClick = { mode = i }, label = { Text(lbl) })
                }
            }
        }
        ToolSectionCard(title = "CONVERSION RESULTS") {
            when (mode) {
                0 -> {
                    ToolKvRow("Meters (m)", "%.3f m".format(v))
                    ToolKvRow("Feet (ft)", "%.3f ft".format(v * 3.28084))
                    ToolKvRow("Inches (in)", "%.2f in".format(v * 39.3701))
                    ToolKvRow("Kilometers (km)", "%.4f km".format(v / 1000.0))
                }
                1 -> {
                    ToolKvRow("Kilograms (kg)", "%.3f kg".format(v))
                    ToolKvRow("Grams (g)", "%.1f g".format(v * 1000.0))
                    ToolKvRow("Pounds (lbs)", "%.3f lbs".format(v * 2.20462))
                }
                2 -> {
                    ToolKvRow("Celsius (C)", "%.2f C".format(v))
                    ToolKvRow("Fahrenheit (F)", "%.2f F".format(v * 9 / 5 + 32))
                    ToolKvRow("Kelvin (K)", "%.2f K".format(v + 273.15))
                }
                3 -> {
                    ToolKvRow("Gigabytes (GB)", "%.3f GB".format(v))
                    ToolKvRow("Megabytes (MB)", "%.1f MB".format(v * 1024.0))
                    ToolKvRow("Kilobytes (KB)", "%.0f KB".format(v * 1024.0 * 1024.0))
                }
                else -> {
                    ToolKvRow("Katha", "%.3f Katha".format(v))
                    ToolKvRow("Square Feet (SqFt)", "%.1f SqFt".format(v * 720.0))
                    ToolKvRow("Bigha (WB)", "%.4f Bigha".format(v / 20.0))
                    ToolKvRow("Satak / Decimal", "%.3f Satak".format(v * 1.6529))
                    ToolKvRow("Acre", "%.4f Acre".format(v * 0.01653))
                }
            }
        }
    }
}

@Composable
fun PomodoroTimerTool(onClose: () -> Unit) {
    var secondsLeft by remember { mutableIntStateOf(25 * 60) }
    var running by remember { mutableStateOf(false) }
    LaunchedEffect(running) {
        while (running && secondsLeft > 0) { delay(1000); secondsLeft-- }
        if (secondsLeft == 0) running = false
    }
    ToolScaffold("Pomodoro Focus Timer", onClose, "Deep study & coding sprints") {
        ToolResultCard(
            label = if (running) "Focus Running" else "Ready",
            value = "%02d:%02d".format(secondsLeft / 60, secondsLeft % 60),
            accent = if (running) Color(0xFFEF4444) else AccentBlue
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { running = !running }, colors = ButtonDefaults.buttonColors(containerColor = AccentBlue), modifier = Modifier.weight(1f)) { Text(if (running) "Pause" else "Start") }
            OutlinedButton(onClick = { running = false; secondsLeft = 25 * 60 }, modifier = Modifier.weight(1f)) { Text("25m") }
            OutlinedButton(onClick = { running = false; secondsLeft = 5 * 60 }, modifier = Modifier.weight(1f)) { Text("5m") }
            OutlinedButton(onClick = { running = false; secondsLeft = 50 * 60 }, modifier = Modifier.weight(1f)) { Text("50m") }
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
    val strength = when { len >= 16 && includeSymbols -> "Very Strong"; len >= 12 -> "Strong"; else -> "Medium" }
    ToolScaffold("Strong Password Generator", onClose, "Offline CSPRNG-ready password maker") {
        ToolResultCard("Strength: $strength", generated, Color(0xFF22C55E))
        ToolSectionCard {
            Text("Length: ${len.toInt()}", color = MaterialTheme.colorScheme.onSurface)
            Slider(value = len, onValueChange = { len = it }, valueRange = 6f..32f)
            FilterChip(selected = includeSymbols, onClick = { includeSymbols = !includeSymbols }, label = { Text("Include Symbols (!@#$)") })
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { gen() }, modifier = Modifier.weight(1f)) { Text("Regenerate") }
                Button(onClick = { copyText(context, generated, "Password copied") }, colors = ButtonDefaults.buttonColors(containerColor = AccentBlue), modifier = Modifier.weight(1f)) { Text("Copy") }
            }
        }
    }
}

@Composable
fun AesEncryptTool(onClose: () -> Unit) {
    val context = LocalContext.current
    var text by remember { mutableStateOf("") }
    var key by remember { mutableStateOf("") }
    var output by remember { mutableStateOf("") }
    fun buildKey(pass: String) = SecretKeySpec(MessageDigest.getInstance("SHA-256").digest(pass.toByteArray()).copyOf(16), "AES")
    ToolScaffold("Local Text Encrypt (AES)", onClose, "Lock private notes with a password") {
        ToolSectionCard {
            OutlinedTextField(value = key, onValueChange = { key = it }, label = { Text("Secret Password") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = text, onValueChange = { text = it }, label = { Text("Message / Encrypted Text") }, minLines = 3, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    output = runCatching {
                        val c = Cipher.getInstance("AES"); c.init(Cipher.ENCRYPT_MODE, buildKey(key))
                        Base64.encodeToString(c.doFinal(text.toByteArray()), Base64.NO_WRAP)
                    }.getOrElse { "Error: ${it.message}" }
                }, modifier = Modifier.weight(1f)) { Text("Encrypt") }
                OutlinedButton(onClick = {
                    output = runCatching {
                        val c = Cipher.getInstance("AES"); c.init(Cipher.DECRYPT_MODE, buildKey(key))
                        String(c.doFinal(Base64.decode(text, Base64.DEFAULT)))
                    }.getOrElse { "Wrong password or text" }
                }, modifier = Modifier.weight(1f)) { Text("Decrypt") }
            }
        }
        if (output.isNotBlank()) {
            ToolResultCard("Result", output)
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
    ToolScaffold("Device & Storage Info", onClose, "Live system metrics") {
        ToolResultCard("Device Model", "${Build.MANUFACTURER} ${Build.MODEL}", AccentBlue, "Android ${Build.VERSION.RELEASE} • API ${Build.VERSION.SDK_INT}")
        ToolSectionCard(title = "HARDWARE SPECS") {
            ToolKvRow("RAM Free", "%.2f GB / %.2f GB".format(memInfo.availMem / (1024.0 * 1024.0 * 1024.0), memInfo.totalMem / (1024.0 * 1024.0 * 1024.0)))
            ToolKvRow("Internal Storage Free", "%.2f GB / %.2f GB".format(freeGb, totalGb))
            ToolKvRow("Board / Hardware", Build.HARDWARE)
            ToolKvRow("Brand", Build.BRAND)
        }
    }
}

@Composable
fun RandomUuidTool(onClose: () -> Unit) {
    val context = LocalContext.current
    var result by remember { mutableStateOf("Tap any generator below") }
    ToolScaffold("Random Picker & UUID", onClose, "Coin • Dice • UUID v4") {
        ToolResultCard("Result", result, Color(0xFF8B5CF6))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { result = if (Random.nextBoolean()) "HEADS" else "TAILS" }, modifier = Modifier.weight(1f)) { Text("Coin Flip") }
            OutlinedButton(onClick = { result = "Dice: ${Random.nextInt(1, 7)}" }, modifier = Modifier.weight(1f)) { Text("Roll Dice") }
        }
        Button(onClick = { result = UUID.randomUUID().toString() }, colors = ButtonDefaults.buttonColors(containerColor = AccentBlue), modifier = Modifier.fillMaxWidth()) { Text("Generate UUID v4") }
        OutlinedButton(onClick = { copyText(context, result) }, modifier = Modifier.fillMaxWidth()) { Text("Copy Result") }
    }
}

@Composable
fun HtmlExportTool(viewModel: MediaViewModel, onClose: () -> Unit) {
    val context = LocalContext.current
    val items by viewModel.allItems.collectAsState()
    ToolScaffold("Export HTML Notebook", onClose, "Offline clickable browser report") {
        ToolResultCard("Ready to Export", "${items.size} saved links")
        Button(
            onClick = {
                val rows = items.joinToString("\n") {
                    "<div style='padding:12px;margin:8px 0;background:#161a23;border-radius:10px;'><b>${it.formatBadge}</b> - <a style='color:#60a5fa' href='${it.url}'>${it.title}</a><br/><small style='color:#9ca3af'>${it.note}</small></div>"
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
