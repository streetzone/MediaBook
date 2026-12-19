package com.mediabook.app.ui

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.mediabook.app.R
import com.mediabook.app.data.MediaStoreSaver
import com.mediabook.app.ui.theme.AccentBlue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class StampStyle(val label: String) {
    CLASSIC("Classic Card"),
    MINIMAL("Minimal"),
    SURVEY("Survey Pro")
}

@SuppressLint("MissingPermission")
@Composable
fun GeoCameraScreen(onClose: () -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    var hasCameraPerm by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    var hasLocationPerm by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED)
    }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { res ->
        hasCameraPerm = res[Manifest.permission.CAMERA] == true || hasCameraPerm
        hasLocationPerm = res[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            res[Manifest.permission.ACCESS_COARSE_LOCATION] == true || hasLocationPerm
    }

    var lensFacing by remember { mutableIntStateOf(CameraSelector.LENS_FACING_BACK) }
    var flashOn by remember { mutableStateOf(false) }
    var stampStyle by remember { mutableStateOf(StampStyle.CLASSIC) }
    var customNote by remember { mutableStateOf("") }
    var showNoteBox by remember { mutableStateOf(false) }

    var latitude by remember { mutableStateOf(0.0) }
    var longitude by remember { mutableStateOf(0.0) }
    var altitude by remember { mutableStateOf(0.0) }
    var addressText by remember { mutableStateOf("Fetching GPS address...") }
    var timeText by remember { mutableStateOf(currentFormattedTime()) }

    val imageCapture = remember {
        ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .build()
    }

    // Live clock update
    LaunchedEffect(Unit) {
        while (true) {
            timeText = currentFormattedTime()
            delay(1000)
        }
    }

    // Request permissions on launch
    LaunchedEffect(Unit) {
        if (!hasCameraPerm || !hasLocationPerm) {
            permLauncher.launch(
                arrayOf(
                    Manifest.permission.CAMERA,
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    // Live GPS + Free Geocoder
    DisposableEffect(hasLocationPerm) {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val listener = object : LocationListener {
            override fun onLocationChanged(loc: Location) {
                latitude = loc.latitude
                longitude = loc.longitude
                altitude = loc.altitude
                scope.launch(Dispatchers.IO) {
                    val addr = resolveAddress(context, loc.latitude, loc.longitude)
                    withContext(Dispatchers.Main) { addressText = addr }
                }
            }
            override fun onProviderEnabled(provider: String) {}
            override fun onProviderDisabled(provider: String) {}
            @Deprecated("Deprecated")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
        }

        if (hasLocationPerm) {
            runCatching {
                val last = lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                    ?: lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
                last?.let { listener.onLocationChanged(it) }
                if (lm.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                    lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 4000L, 2f, listener)
                }
                if (lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                    lm.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 4000L, 2f, listener)
                }
            }
        } else {
            addressText = "Enable location permission for live GPS"
        }

        onDispose {
            runCatching { lm.removeUpdates(listener) }
        }
    }

    // Gallery photo geo-stamp picker
    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                val bmp = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
                if (bmp != null) {
                    val stamped = drawGeoStampOnBitmap(
                        src = bmp,
                        address = addressText,
                        coords = formatCoords(latitude, longitude, altitude),
                        dateTime = timeText,
                        note = customNote,
                        style = stampStyle
                    )
                    val saved = MediaStoreSaver.saveBitmap(context, stamped, "GeoBook_${System.currentTimeMillis()}.jpg")
                    withContext(Dispatchers.Main) {
                        Toast.makeText(
                            context,
                            if (saved != null) "Stamped photo saved to Pictures/MediaBook" else "Save failed",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        if (hasCameraPerm) {
            AndroidView(
                factory = { ctx -> PreviewView(ctx) },
                update = { previewView ->
                    val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
                    cameraProviderFuture.addListener({
                        val provider = cameraProviderFuture.get()
                        val preview = Preview.Builder().build().also {
                            it.setSurfaceProvider(previewView.surfaceProvider)
                        }
                        imageCapture.flashMode = if (flashOn) ImageCapture.FLASH_MODE_ON else ImageCapture.FLASH_MODE_OFF
                        val selector = CameraSelector.Builder().requireLensFacing(lensFacing).build()
                        runCatching {
                            provider.unbindAll()
                            provider.bindToLifecycle(lifecycleOwner, selector, preview, imageCapture)
                        }
                    }, ContextCompat.getMainExecutor(context))
                },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxSize().padding(24.dp)
            ) {
                Text("Camera permission needed for Geo-Tag Camera", color = Color.White, fontSize = 15.sp)
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        permLauncher.launch(
                            arrayOf(Manifest.permission.CAMERA, Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentBlue)
                ) { Text("Grant Permissions") }
            }
        }

        // Top Bar
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.Black.copy(alpha = 0.45f))
                .padding(horizontal = 8.dp, vertical = 10.dp)
                .align(Alignment.TopCenter)
        ) {
            IconButton(onClick = onClose) {
                Icon(painter = painterResource(R.drawable.ic_back), contentDescription = "Back", tint = Color.White)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Geo-Tag Camera", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text(formatCoords(latitude, longitude, altitude), color = Color(0xFF93C5FD), fontSize = 11.sp)
            }
            IconButton(onClick = { flashOn = !flashOn }) {
                Icon(painter = painterResource(R.drawable.ic_flash), contentDescription = "Flash", tint = if (flashOn) Color(0xFFFACC15) else Color.White)
            }
            IconButton(onClick = { showNoteBox = !showNoteBox }) {
                Icon(painter = painterResource(R.drawable.ic_edit), contentDescription = "Note", tint = if (showNoteBox) AccentBlue else Color.White)
            }
            IconButton(onClick = {
                lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK) CameraSelector.LENS_FACING_FRONT else CameraSelector.LENS_FACING_BACK
            }) {
                Icon(painter = painterResource(R.drawable.ic_flip_cam), contentDescription = "Switch", tint = Color.White)
            }
        }

        // Bottom Controls + Live Stamp Preview
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .background(Color.Black.copy(alpha = 0.45f))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (showNoteBox) {
                OutlinedTextField(
                    value = customNote,
                    onValueChange = { customNote = it },
                    placeholder = { Text("Custom site note / caption", color = Color.LightGray, fontSize = 12.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Stamp Template Selector
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                StampStyle.entries.forEach { st ->
                    FilterChip(
                        selected = stampStyle == st,
                        onClick = { stampStyle = st },
                        label = { Text(st.label, fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AccentBlue,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }

            // Live Geo-Tag Stamp Preview Card
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        when (stampStyle) {
                            StampStyle.CLASSIC -> Color(0xCC0D1321)
                            StampStyle.MINIMAL -> Color(0x70000000)
                            StampStyle.SURVEY -> Color(0xE00B2239)
                        }
                    )
                    .padding(10.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF1D4ED8).copy(alpha = 0.35f))
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_location),
                        contentDescription = null,
                        tint = Color(0xFF38BDF8),
                        modifier = Modifier.size(26.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = addressText,
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = formatCoords(latitude, longitude, altitude),
                        color = Color(0xFF93C5FD),
                        fontSize = 10.sp
                    )
                    Text(
                        text = if (customNote.isNotBlank()) "$timeText • $customNote" else timeText,
                        color = Color(0xFFD1D5DB),
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Capture Row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly,
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
            ) {
                // Stamp Gallery Photo button
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.clickable { galleryLauncher.launch("image/*") }.padding(8.dp)
                ) {
                    Icon(painter = painterResource(R.drawable.ic_image), contentDescription = "Gallery", tint = Color.White, modifier = Modifier.size(26.dp))
                    Text("Gallery", color = Color.White, fontSize = 10.sp)
                }

                // Shutter Button
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .clickable {
                            imageCapture.takePicture(
                                ContextCompat.getMainExecutor(context),
                                object : ImageCapture.OnImageCapturedCallback() {
                                    override fun onCaptureSuccess(image: ImageProxy) {
                                        val bmp = imageProxyToBitmap(image)
                                        image.close()
                                        scope.launch(Dispatchers.IO) {
                                            val stamped = drawGeoStampOnBitmap(
                                                src = bmp,
                                                address = addressText,
                                                coords = formatCoords(latitude, longitude, altitude),
                                                dateTime = timeText,
                                                note = customNote,
                                                style = stampStyle
                                            )
                                            val saved = MediaStoreSaver.saveBitmap(
                                                context,
                                                stamped,
                                                "GeoBook_${System.currentTimeMillis()}.jpg"
                                            )
                                            withContext(Dispatchers.Main) {
                                                Toast.makeText(
                                                    context,
                                                    if (saved != null) "Saved to Pictures/MediaBook" else "Save failed",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        }
                                    }

                                    override fun onError(exception: ImageCaptureException) {
                                        Toast.makeText(context, "Capture failed: ${exception.message}", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            )
                        }
                ) {
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .clip(CircleShape)
                            .background(AccentBlue)
                    )
                }

                Spacer(Modifier.width(42.dp))
            }
        }
    }
}

private fun imageProxyToBitmap(image: ImageProxy): Bitmap {
    val buffer = image.planes[0].buffer
    val bytes = ByteArray(buffer.remaining())
    buffer.get(bytes)
    val raw = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    val rot = image.imageInfo.rotationDegrees
    if (rot == 0) return raw
    val matrix = Matrix().apply { postRotate(rot.toFloat()) }
    return Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
}

private fun drawGeoStampOnBitmap(
    src: Bitmap,
    address: String,
    coords: String,
    dateTime: String,
    note: String,
    style: StampStyle
): Bitmap {
    val out = src.copy(Bitmap.Config.ARGB_8888, true)
    val canvas = Canvas(out)
    val w = out.width.toFloat()
    val h = out.height.toFloat()
    val pad = (w * 0.03f).coerceAtLeast(18f)
    val boxHeight = (h * 0.145f).coerceIn(130f, 340f)
    val top = h - boxHeight - pad

    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = when (style) {
            StampStyle.CLASSIC -> android.graphics.Color.argb(210, 13, 19, 33)
            StampStyle.MINIMAL -> android.graphics.Color.argb(120, 0, 0, 0)
            StampStyle.SURVEY -> android.graphics.Color.argb(228, 11, 34, 57)
        }
    }
    canvas.drawRoundRect(RectF(pad, top, w - pad, h - pad), 22f, 22f, bgPaint)

    val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.rgb(56, 189, 248)
    }
    canvas.drawRoundRect(RectF(pad, top, pad + 10f, h - pad), 6f, 6f, accentPaint)

    val titleSize = (boxHeight * 0.18f).coerceIn(22f, 52f)
    val bodySize = (boxHeight * 0.135f).coerceIn(16f, 38f)

    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        textSize = titleSize
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.rgb(147, 197, 253)
        textSize = bodySize
    }
    val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.rgb(220, 226, 235)
        textSize = bodySize
    }

    val textX = pad + 28f
    val maxChars = ((w - pad * 2 - 48f) / (titleSize * 0.52f)).toInt().coerceAtLeast(24)
    val trimmedAddr = if (address.length > maxChars) address.take(maxChars - 1) + "..." else address
    canvas.drawText(trimmedAddr, textX, top + boxHeight * 0.30f, titlePaint)
    canvas.drawText(coords, textX, top + boxHeight * 0.56f, subPaint)
    val footer = if (note.isNotBlank()) "$dateTime  |  $note" else "$dateTime  |  Media Book GeoCam"
    canvas.drawText(footer, textX, top + boxHeight * 0.82f, metaPaint)

    return out
}

@Suppress("DEPRECATION")
private fun resolveAddress(context: Context, lat: Double, lon: Double): String {
    return runCatching {
        val geocoder = Geocoder(context, Locale.getDefault())
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            geocoder.getFromLocation(lat, lon, 1)?.firstOrNull()?.getAddressLine(0)
        } else {
            geocoder.getFromLocation(lat, lon, 1)?.firstOrNull()?.getAddressLine(0)
        }
    }.getOrNull() ?: "Lat %.5f, Lon %.5f".format(lat, lon)
}

private fun formatCoords(lat: Double, lon: Double, alt: Double): String {
    return if (lat == 0.0 && lon == 0.0) {
        "Waiting for GPS signal..."
    } else {
        "Lat %.5f  Lon %.5f  Alt %.0fm".format(lat, lon, alt)
    }
}

private fun currentFormattedTime(): String {
    return SimpleDateFormat("dd MMM yyyy • EEEE • hh:mm:ss a", Locale.getDefault()).format(Date())
}
