package com.mediabook.app.ui

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.material3.Slider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import java.net.URLEncoder

private val WaGreen = Color(0xFF16A34A)

private data class WaTemplate(val category: String, val title: String, val body: String)

private val WA_TEMPLATES = listOf(
    WaTemplate("Business", "Service Inquiry", "Hello! I saw your service details and would like to know more about pricing and availability."),
    WaTemplate("Business", "Price Quote", "Hi, thank you for reaching out! Here is the requested quote:\nItem: \nPrice: \nDelivery: \nLet me know if you'd like to confirm."),
    WaTemplate("Business", "Order Confirmed", "Your order has been confirmed! We will share tracking details shortly. Thank you for choosing us."),
    WaTemplate("Business", "Payment Reminder", "Hello! This is a friendly reminder regarding your pending payment of Rs. ____. Please share the screenshot once paid."),
    WaTemplate("Support", "Quick Help", "Hello Support Team, I need help with my account/order. Details below:\nName: \nIssue: "),
    WaTemplate("Support", "Callback Request", "Hi! Please call me back whenever you are free regarding our earlier discussion."),
    WaTemplate("Delivery", "On The Way", "Hello! I am on the way to your location and should arrive in approximately ____ minutes."),
    WaTemplate("Delivery", "Location Share", "Hi, please send your current Google Maps location pin here so I can reach easily."),
    WaTemplate("Personal", "Meeting Reminder", "Hi! Just reminding you about our meeting today at ____. See you there!"),
    WaTemplate("Personal", "Follow Up", "Hello! Just following up on our last conversation. Let me know what you think."),
    WaTemplate("Personal", "Warm Greeting", "Good morning! Hope you're having a wonderful day ahead."),
    WaTemplate("Personal", "Delay Notice", "Sorry for the slight delay! I am running about ____ minutes late and will update you shortly.")
)

@Composable
fun WhatsAppStudioTool(viewModel: MediaViewModel, onClose: () -> Unit) {
    val context = LocalContext.current
    var tab by remember { mutableIntStateOf(0) }
    var countryCode by remember { mutableStateOf("91") }
    var phone by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var showQr by remember { mutableStateOf(false) }

    val digitsOnly = (countryCode.filter { it.isDigit() } + phone.filter { it.isDigit() })
    val waLink = remember(digitsOnly, message) {
        if (digitsOnly.isBlank()) ""
        else if (message.isBlank()) "https://wa.me/$digitsOnly"
        else "https://wa.me/$digitsOnly?text=${URLEncoder.encode(message, "UTF-8")}"
    }

    fun openWhatsApp(url: String) {
        if (url.isBlank()) {
            Toast.makeText(context, "Enter a phone number first", Toast.LENGTH_SHORT).show()
            return
        }
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            context.startActivity(intent)
        }.onFailure {
            Toast.makeText(context, "Could not open WhatsApp", Toast.LENGTH_SHORT).show()
        }
    }

    ToolScaffold(
        title = "WhatsApp Studio",
        subtitle = "Direct Link • Templates • Text Styler • Pyramid",
        onClose = onClose
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
        ) {
            listOf("Direct Link", "Templates", "Text Styler", "Repeater", "Pyramid").forEachIndexed { idx, lbl ->
                FilterChip(
                    selected = tab == idx,
                    onClick = { tab = idx },
                    label = { Text(lbl) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = WaGreen,
                        selectedLabelColor = Color.White
                    )
                )
            }
        }

        when (tab) {
            0 -> {
                ToolSectionCard(title = "RECIPIENT NUMBER") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf("91" to "+91", "880" to "+880", "1" to "+1", "44" to "+44", "971" to "+971").forEach { (cc, lbl) ->
                            FilterChip(
                                selected = countryCode == cc,
                                onClick = { countryCode = cc },
                                label = { Text(lbl, fontSize = 12.sp) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = countryCode,
                            onValueChange = { countryCode = it.filter { c -> c.isDigit() }.take(4) },
                            label = { Text("Code") },
                            singleLine = true,
                            modifier = Modifier.width(86.dp)
                        )
                        OutlinedTextField(
                            value = phone,
                            onValueChange = { phone = it.filter { c -> c.isDigit() }.take(14) },
                            label = { Text("WhatsApp Number") },
                            placeholder = { Text("9876543210") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                ToolSectionCard(title = "PRE-FILLED MESSAGE (OPTIONAL)") {
                    OutlinedTextField(
                        value = message,
                        onValueChange = { message = it },
                        label = { Text("Write message that opens ready to send") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { tab = 1 }, modifier = Modifier.weight(1f)) {
                            Text("Pick Template")
                        }
                        OutlinedButton(onClick = { message = "" }, modifier = Modifier.weight(1f)) {
                            Text("Clear")
                        }
                    }
                }

                if (waLink.isNotBlank()) {
                    ToolResultCard(
                        label = "Generated WhatsApp Link",
                        value = if (waLink.length > 46) waLink.take(46) + "..." else waLink,
                        accent = WaGreen,
                        subtext = "Tapping this link opens chat directly with your message pre-filled."
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { openWhatsApp(waLink) },
                            colors = ButtonDefaults.buttonColors(containerColor = WaGreen),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(painter = painterResource(R.drawable.ic_whatsapp), contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Open Chat")
                        }
                        Button(
                            onClick = { copyText(context, waLink, "WhatsApp link copied") },
                            colors = ButtonDefaults.buttonColors(containerColor = AccentBlue),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Copy Link")
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { sharePlainText(context, waLink, "Share WhatsApp Link") },
                            modifier = Modifier.weight(1f)
                        ) { Text("Share") }
                        OutlinedButton(
                            onClick = {
                                viewModel.addLink(waLink, customTitle = "WA +$digitsOnly", note = message.take(60))
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Save to Book") }
                        OutlinedButton(
                            onClick = { showQr = !showQr },
                            modifier = Modifier.weight(1f)
                        ) { Text(if (showQr) "Hide QR" else "QR Code") }
                    }

                    if (showQr) {
                        val qrBmp = remember(waLink) {
                            runCatching {
                                val mat = QRCodeWriter().encode(waLink, BarcodeFormat.QR_CODE, 480, 480)
                                Bitmap.createBitmap(480, 480, Bitmap.Config.ARGB_8888).also { bmp ->
                                    for (x in 0 until 480) for (y in 0 until 480) {
                                        bmp.setPixel(x, y, if (mat[x, y]) android.graphics.Color.rgb(22, 101, 52) else android.graphics.Color.WHITE)
                                    }
                                }
                            }.getOrNull()
                        }
                        qrBmp?.let { bmp ->
                            ToolSectionCard(title = "WHATSAPP CHAT QR CODE") {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth()) {
                                    Image(bitmap = bmp.asImageBitmap(), contentDescription = "WhatsApp QR", modifier = Modifier.size(200.dp).clip(RoundedCornerShape(14.dp)))
                                }
                                Button(
                                    onClick = {
                                        val saved = MediaStoreSaver.saveBitmap(context, bmp, "WA_QR_${System.currentTimeMillis()}.png", Bitmap.CompressFormat.PNG)
                                        Toast.makeText(context, if (saved != null) "QR saved to Pictures/MediaBook" else "Failed", Toast.LENGTH_SHORT).show()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = WaGreen),
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text("Save QR to Gallery") }
                            }
                        }
                    }
                }
            }

            1 -> {
                Text(
                    "Tap any template to load it into your WhatsApp Link Generator.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp
                )
                WA_TEMPLATES.forEach { tpl ->
                    ToolSectionCard(title = "${tpl.category.uppercase()} • ${tpl.title}") {
                        Text(tpl.body, color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp, lineHeight = 18.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    message = tpl.body
                                    tab = 0
                                    Toast.makeText(context, "Loaded: ${tpl.title}", Toast.LENGTH_SHORT).show()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = WaGreen),
                                modifier = Modifier.weight(1f)
                            ) { Text("Use in Link") }
                            OutlinedButton(
                                onClick = { copyText(context, tpl.body, "Template copied") },
                                modifier = Modifier.weight(1f)
                            ) { Text("Copy") }
                        }
                    }
                }
            }

            2 -> {
                var raw by remember { mutableStateOf("") }
                var formatted by remember { mutableStateOf("") }
                ToolSectionCard(title = "WHATSAPP TEXT FORMATTER") {
                    OutlinedTextField(
                        value = raw,
                        onValueChange = { raw = it },
                        label = { Text("Type message") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = { formatted = "*$raw*" }, modifier = Modifier.weight(1f)) { Text("Bold") }
                        OutlinedButton(onClick = { formatted = "_${raw}_" }, modifier = Modifier.weight(1f)) { Text("Italic") }
                        OutlinedButton(onClick = { formatted = "~$raw~" }, modifier = Modifier.weight(1f)) { Text("Strike") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = { formatted = "```$raw```" }, modifier = Modifier.weight(1f)) { Text("Mono") }
                        OutlinedButton(onClick = { formatted = "> $raw" }, modifier = Modifier.weight(1f)) { Text("Quote") }
                        OutlinedButton(onClick = { formatted = raw.lines().joinToString("\n") { "- $it" } }, modifier = Modifier.weight(1f)) { Text("Bullets") }
                    }
                }
                if (formatted.isNotBlank()) {
                    ToolResultCard(label = "Formatted Output", value = formatted, accent = WaGreen)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { copyText(context, formatted) }, modifier = Modifier.weight(1f)) { Text("Copy") }
                        Button(
                            onClick = {
                                message = formatted
                                tab = 0
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = WaGreen),
                            modifier = Modifier.weight(1f)
                        ) { Text("Use in Link") }
                    }
                }
            }

            3 -> {
                var repText by remember { mutableStateOf("Good Morning!") }
                var count by remember { mutableFloatStateOf(5f) }
                var newLine by remember { mutableStateOf(true) }
                val repeated = (1..count.toInt()).joinToString(if (newLine) "\n" else " ") { repText }

                ToolSectionCard(title = "MESSAGE REPEATER") {
                    OutlinedTextField(value = repText, onValueChange = { repText = it }, label = { Text("Text to repeat") }, modifier = Modifier.fillMaxWidth())
                    Text("Repeat count: ${count.toInt()}", color = MaterialTheme.colorScheme.onSurface)
                    Slider(value = count, onValueChange = { count = it }, valueRange = 2f..50f)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = newLine, onClick = { newLine = true }, label = { Text("New Line") })
                        FilterChip(selected = !newLine, onClick = { newLine = false }, label = { Text("Space") })
                    }
                }
                ToolResultCard(label = "Preview (${count.toInt()}x)", value = if (repeated.length > 120) repeated.take(120) + "..." else repeated, accent = WaGreen)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { copyText(context, repeated, "Copied!") }, modifier = Modifier.weight(1f)) { Text("Copy") }
                    Button(
                        onClick = { sharePlainText(context, repeated, "Share to WhatsApp") },
                        colors = ButtonDefaults.buttonColors(containerColor = WaGreen),
                        modifier = Modifier.weight(1f)
                    ) { Text("Share") }
                }
            }

            4 -> {
                var baseText by remember { mutableStateOf("I love you so much") }
                var endingLine by remember { mutableStateOf("") }
                var mode by remember { mutableIntStateOf(0) } // 0 = Letter, 1 = Word, 2 = Diamond
                var skipSpaces by remember { mutableStateOf(true) }
                var reverse by remember { mutableStateOf(false) }

                val pyramidText = remember(baseText, endingLine, mode, skipSpaces, reverse) {
                    val clean = baseText.trim()
                    if (clean.isEmpty()) ""
                    else {
                        val lines = mutableListOf<String>()
                        when (mode) {
                            1 -> {
                                val words = clean.split(Regex("\\s+")).filter { it.isNotEmpty() }
                                for (i in 1..words.size) {
                                    lines.add(words.take(i).joinToString(" "))
                                }
                            }
                            2 -> {
                                val up = mutableListOf<String>()
                                for (i in 1..clean.length) {
                                    if (skipSpaces && clean[i - 1].isWhitespace()) continue
                                    up.add(clean.substring(0, i))
                                }
                                lines.addAll(up)
                                if (up.size > 1) {
                                    lines.addAll(up.dropLast(1).reversed())
                                }
                            }
                            else -> {
                                for (i in 1..clean.length) {
                                    if (skipSpaces && clean[i - 1].isWhitespace()) continue
                                    lines.add(clean.substring(0, i))
                                }
                            }
                        }
                        val ordered = if (reverse) lines.reversed() else lines
                        val body = ordered.joinToString("\n")
                        val end = endingLine.trim()
                        if (end.isNotEmpty()) "$body\n$end" else body
                    }
                }

                val lineCount = if (pyramidText.isBlank()) 0 else pyramidText.lines().size

                ToolSectionCard(title = "PYRAMID / TYPING TEXT GENERATOR") {
                    OutlinedTextField(
                        value = baseText,
                        onValueChange = { baseText = it.take(60) },
                        label = { Text("Main Text (e.g. Name + Message)") },
                        placeholder = { Text("I love you so much") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = endingLine,
                        onValueChange = { endingLine = it.take(100) },
                        label = { Text("Bottom Line (Optional)") },
                        placeholder = { Text("Always yours!") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                    ) {
                        listOf("Letter", "Word", "Diamond").forEachIndexed { idx, lbl ->
                            FilterChip(
                                selected = mode == idx,
                                onClick = { mode = idx },
                                label = { Text(lbl) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = WaGreen,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (mode != 1) {
                            FilterChip(
                                selected = skipSpaces,
                                onClick = { skipSpaces = !skipSpaces },
                                label = { Text("Skip Spaces") }
                            )
                        }
                        FilterChip(
                            selected = reverse,
                            onClick = { reverse = !reverse },
                            label = { Text("Reverse") }
                        )
                    }
                }

                if (pyramidText.isNotBlank()) {
                    ToolSectionCard(title = "LIVE PREVIEW ($lineCount LINES)") {
                        Text(
                            text = pyramidText,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 13.sp,
                            lineHeight = 18.sp
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { copyText(context, pyramidText, "Pyramid text copied") },
                            colors = ButtonDefaults.buttonColors(containerColor = AccentBlue),
                            modifier = Modifier.weight(1f)
                        ) { Text("Copy") }
                        Button(
                            onClick = { sharePlainText(context, pyramidText, "Share to WhatsApp") },
                            colors = ButtonDefaults.buttonColors(containerColor = WaGreen),
                            modifier = Modifier.weight(1f)
                        ) { Text("Share") }
                    }
                    OutlinedButton(
                        onClick = {
                            message = pyramidText
                            tab = 0
                            Toast.makeText(context, "Loaded into Direct Link", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Use in Direct Link") }
                }
            }
        }
    }
}
