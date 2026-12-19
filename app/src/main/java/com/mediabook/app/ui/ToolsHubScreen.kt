package com.mediabook.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mediabook.app.R
import com.mediabook.app.ui.theme.AccentBlue

enum class ToolCategory(val label: String) {
    ALL("All"),
    GEO("Geo"),
    MEDIA("Media"),
    LINK("Links"),
    TEXT("Text & Dev"),
    CALC("Calculators"),
    SECURITY("Privacy")
}

enum class ToolId(
    val title: String,
    val subtitle: String,
    val category: ToolCategory,
    val iconRes: Int,
    val accent: Color,
    val badge: String = "FREE"
) {
    WHATSAPP_STUDIO("WhatsApp Studio", "Direct chat link, 12+ templates, styler & QR", ToolCategory.LINK, R.drawable.ic_whatsapp, Color(0xFF16A34A), "HOT"),
    GEO_CAMERA("Geo-Tag Camera", "GPS address, time & map stamp photo", ToolCategory.GEO, R.drawable.ic_camera, Color(0xFF0EA5E9), "PRO"),
    QR_STUDIO("QR Code Studio", "Custom QR generator & gallery save", ToolCategory.LINK, R.drawable.ic_qr, Color(0xFF3B82F6), "OFFLINE"),
    URL_CLEANER("URL Cleaner", "Remove utm, fbclid & tracking tags", ToolCategory.LINK, R.drawable.ic_link, Color(0xFF06B6D4), "FAST"),
    BULK_EXTRACTOR("Bulk Extractor", "Extract & save all links from text", ToolCategory.LINK, R.drawable.ic_plus, Color(0xFF6366F1), "SMART"),
    DEAD_SCANNER("Dead Link Scan", "Check broken links in Media Book", ToolCategory.LINK, R.drawable.ic_refresh, Color(0xFFEF4444), "NET"),
    IMG_TO_PDF("Images to PDF", "Merge gallery photos into one PDF", ToolCategory.MEDIA, R.drawable.ic_pdf, Color(0xFFEC4899), "OFFLINE"),
    IMG_COMPRESS("Image Compress", "Resize & convert JPG / PNG / WEBP", ToolCategory.MEDIA, R.drawable.ic_image, Color(0xFFF59E0B), "OFFLINE"),
    DIRECT_DL("Direct Downloader", "Download MP4, MP3, JPG, PDF URL", ToolCategory.MEDIA, R.drawable.ic_download, Color(0xFF10B981), "FAST"),
    COLOR_PICKER("Color Palette", "Extract HEX & RGB from any image", ToolCategory.MEDIA, R.drawable.ic_palette, Color(0xFF8B5CF6), "UI"),
    WATERMARK("Watermark Maker", "Stamp custom text on any photo", ToolCategory.MEDIA, R.drawable.ic_edit, Color(0xFF14B8A6), "NEW"),
    QUOTE_MAKER("Quote Card", "Make stylish gradient status PNG", ToolCategory.MEDIA, R.drawable.ic_text, Color(0xFFF97316), "NEW"),
    PIXEL_TEST("Screen Tester", "Dead-pixel full-screen color check", ToolCategory.MEDIA, R.drawable.ic_phone, Color(0xFF64748B), "HW"),
    SRT_SHIFTER("SRT Sync Shifter", "Shift video subtitle timing + / -", ToolCategory.MEDIA, R.drawable.ic_timer, Color(0xFF38BDF8), "PRO"),
    TEXT_CLEANER("Text Cleaner", "Case convert, trim & dedupe lines", ToolCategory.TEXT, R.drawable.ic_text, Color(0xFF22C55E), "OFFLINE"),
    WORD_COUNTER("Word Counter", "Words, chars & reading time", ToolCategory.TEXT, R.drawable.ic_edit, Color(0xFF0EA5E9), "FAST"),
    JSON_FORMAT("JSON Formatter", "Pretty-print & validate JSON", ToolCategory.TEXT, R.drawable.ic_code, Color(0xFFF59E0B), "DEV"),
    BASE64_CODEC("Base64 & URL", "Encode / decode strings instantly", ToolCategory.TEXT, R.drawable.ic_code, Color(0xFF6366F1), "DEV"),
    HASH_GEN("Hash Generator", "MD5 & SHA-256 checksum tool", ToolCategory.TEXT, R.drawable.ic_shield, Color(0xFF8B5CF6), "DEV"),
    DL_TIME("Download Calc", "ETA by file size & Mbps speed", ToolCategory.CALC, R.drawable.ic_speed, Color(0xFF10B981), "CALC"),
    GST_CALC("GST & Discount", "% off + GST final price math", ToolCategory.CALC, R.drawable.ic_calc, Color(0xFFF97316), "IN"),
    EMI_CALC("EMI Calculator", "Monthly loan EMI & total interest", ToolCategory.CALC, R.drawable.ic_calc, Color(0xFF3B82F6), "FIN"),
    AGE_CALC("Age Calculator", "Exact age & days difference", ToolCategory.CALC, R.drawable.ic_timer, Color(0xFFEC4899), "CALC"),
    UNIT_CONV("Unit Converter", "Length, weight, temp, Bigha/Katha", ToolCategory.CALC, R.drawable.ic_aspect, Color(0xFF06B6D4), "PRO"),
    POMODORO("Focus Timer", "25/5 Pomodoro study & code timer", ToolCategory.CALC, R.drawable.ic_timer, Color(0xFFEF4444), "STUDY"),
    PASSWORD_GEN("Password Gen", "Strong password & PIN maker", ToolCategory.SECURITY, R.drawable.ic_lock, Color(0xFF22C55E), "SEC"),
    AES_LOCK("Text Encrypt", "AES password lock for private notes", ToolCategory.SECURITY, R.drawable.ic_vault, Color(0xFF3B82F6), "AES"),
    DEVICE_INFO("Device Info", "RAM, storage bar & Android spec", ToolCategory.SECURITY, R.drawable.ic_phone, Color(0xFF64748B), "SYS"),
    RANDOM_UUID("Random & UUID", "Coin flip, dice, range & UUID", ToolCategory.SECURITY, R.drawable.ic_refresh, Color(0xFF8B5CF6), "UTIL"),
    HTML_EXPORT("HTML Notebook", "Export links as searchable HTML", ToolCategory.LINK, R.drawable.ic_backup, Color(0xFF0EA5E9), "EXPORT")
}

@Composable
fun ToolsHubScreen(onSelectTool: (ToolId) -> Unit) {
    var query by remember { mutableStateOf("") }
    var selectedCat by remember { mutableStateOf(ToolCategory.ALL) }

    val visibleTools = remember(query, selectedCat) {
        ToolId.entries.filter { tool ->
            val catOk = selectedCat == ToolCategory.ALL || tool.category == selectedCat
            val q = query.trim().lowercase()
            val qOk = q.isBlank() || tool.title.lowercase().contains(q) || tool.subtitle.lowercase().contains(q)
            catOk && qOk
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Text(
                text = "Tools Hub",
                color = MaterialTheme.colorScheme.onBackground,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "${ToolId.entries.size} pro offline utilities inside Media Book",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp
            )
        }

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Search tools (Geo, PDF, QR, GST...)", fontSize = 14.sp) },
            leadingIcon = { Icon(painter = painterResource(R.drawable.ic_search), contentDescription = null, modifier = Modifier.size(20.dp)) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
        )

        Spacer(Modifier.height(8.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            ToolCategory.entries.forEach { cat ->
                FilterChip(
                    selected = selectedCat == cat,
                    onClick = { selectedCat = cat },
                    label = { Text(cat.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = AccentBlue,
                        selectedLabelColor = Color.White
                    )
                )
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(visibleTools, key = { it.name }) { tool ->
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .clickable { onSelectTool(tool) }
                        .padding(14.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(tool.accent.copy(alpha = 0.18f))
                        ) {
                            Icon(
                                painter = painterResource(tool.iconRes),
                                contentDescription = null,
                                tint = tool.accent,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(tool.accent.copy(alpha = 0.16f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(tool.badge, color = tool.accent, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = tool.title,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = tool.subtitle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = 15.sp
                    )
                }
            }
        }
    }
}
