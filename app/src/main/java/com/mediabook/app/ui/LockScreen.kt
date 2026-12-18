package com.mediabook.app.ui

import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.mediabook.app.R
import com.mediabook.app.data.LockMode
import com.mediabook.app.ui.theme.AccentBlue
import kotlin.math.hypot

@Composable
fun LockScreen(
    mode: LockMode,
    biometricEnabled: Boolean,
    isSetupMode: Boolean = false,
    titleOverride: String? = null,
    onVerify: (String) -> Boolean,
    onSuccess: (String) -> Unit,
    onCancelSetup: (() -> Unit)? = null
) {
    val context = LocalContext.current
    var errorText by remember { mutableStateOf<String?>(null) }
    var firstSetupSecret by remember { mutableStateOf<String?>(null) }
    var promptLabel by remember(mode, isSetupMode, firstSetupSecret) {
        mutableStateOf(
            titleOverride ?: when {
                isSetupMode && firstSetupSecret != null -> "Confirm your ${mode.label}"
                isSetupMode -> "Create a new ${mode.label}"
                else -> "Unlock Media Book"
            }
        )
    }

    val triggerBiometric = {
        val activity = context as? FragmentActivity
        if (activity != null) {
            val bm = BiometricManager.from(context)
            val canAuth = bm.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK)
            if (canAuth == BiometricManager.BIOMETRIC_SUCCESS) {
                val executor = ContextCompat.getMainExecutor(context)
                val prompt = BiometricPrompt(
                    activity,
                    executor,
                    object : BiometricPrompt.AuthenticationCallback() {
                        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                            onSuccess("BIOMETRIC")
                        }
                    }
                )
                val info = BiometricPrompt.PromptInfo.Builder()
                    .setTitle("Media Book")
                    .setSubtitle("Use fingerprint or face to unlock")
                    .setNegativeButtonText("Use ${mode.label}")
                    .build()
                prompt.authenticate(info)
            }
        }
    }

    LaunchedEffect(Unit) {
        if (!isSetupMode && biometricEnabled) {
            triggerBiometric()
        }
    }

    fun handleComplete(secret: String) {
        errorText = null
        if (isSetupMode) {
            if (firstSetupSecret == null) {
                firstSetupSecret = secret
                promptLabel = "Confirm your ${mode.label}"
            } else if (firstSetupSecret == secret) {
                onSuccess(secret)
            } else {
                errorText = "${mode.label} didn't match. Try again."
                firstSetupSecret = null
                promptLabel = "Create a new ${mode.label}"
            }
        } else {
            if (onVerify(secret)) {
                onSuccess(secret)
            } else {
                errorText = "Wrong ${mode.label}. Try again."
            }
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp)
    ) {
        Image(
            painter = painterResource(R.drawable.app_logo),
            contentDescription = "Media Book Logo",
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(16.dp))
        )
        Spacer(Modifier.height(14.dp))
        Text(
            text = promptLabel,
            color = MaterialTheme.colorScheme.onBackground,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = errorText ?: if (mode == LockMode.PIN) "Enter 4-digit PIN" else "Draw pattern (min 4 dots)",
            color = if (errorText != null) Color(0xFFEF4444) else MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 13.sp
        )
        Spacer(Modifier.height(28.dp))

        if (mode == LockMode.PIN) {
            PinPad(
                onComplete = { handleComplete(it) },
                showBiometric = !isSetupMode && biometricEnabled,
                onBiometricClick = triggerBiometric
            )
        } else if (mode == LockMode.PATTERN) {
            PatternPad(
                isError = errorText != null,
                onComplete = { pattern ->
                    if (pattern.length < 4) {
                        errorText = "Connect at least 4 dots"
                    } else {
                        handleComplete(pattern)
                    }
                }
            )
            if (!isSetupMode && biometricEnabled) {
                Spacer(Modifier.height(20.dp))
                IconButton(
                    onClick = triggerBiometric,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_fingerprint),
                        contentDescription = "Use Fingerprint",
                        tint = AccentBlue,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
        }

        if (onCancelSetup != null) {
            Spacer(Modifier.height(20.dp))
            TextButton(onClick = onCancelSetup) {
                Text("Cancel")
            }
        }
    }
}

@Composable
private fun PinPad(
    onComplete: (String) -> Unit,
    showBiometric: Boolean,
    onBiometricClick: () -> Unit
) {
    var pin by remember { mutableStateOf("") }

    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        repeat(4) { idx ->
            val filled = idx < pin.length
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(
                        if (filled) AccentBlue else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                    )
            )
        }
    }

    Spacer(Modifier.height(30.dp))

    val rows = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9"),
        listOf("BIO", "0", "DEL")
    )

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                row.forEach { key ->
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(
                                when (key) {
                                    "BIO", "DEL" -> Color.Transparent
                                    else -> MaterialTheme.colorScheme.surfaceVariant
                                }
                            )
                            .clickable(enabled = key != "BIO" || showBiometric) {
                                when (key) {
                                    "DEL" -> if (pin.isNotEmpty()) pin = pin.dropLast(1)
                                    "BIO" -> if (showBiometric) onBiometricClick()
                                    else -> {
                                        if (pin.length < 4) {
                                            pin += key
                                            if (pin.length == 4) {
                                                val done = pin
                                                pin = ""
                                                onComplete(done)
                                            }
                                        }
                                    }
                                }
                            }
                    ) {
                        when (key) {
                            "DEL" -> Icon(
                                painter = painterResource(R.drawable.ic_backspace),
                                contentDescription = "Backspace",
                                tint = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.size(26.dp)
                            )
                            "BIO" -> if (showBiometric) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_fingerprint),
                                    contentDescription = "Biometric",
                                    tint = AccentBlue,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                            else -> Text(
                                text = key,
                                color = MaterialTheme.colorScheme.onBackground,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PatternPad(
    isError: Boolean,
    onComplete: (String) -> Unit
) {
    val selectedDots = remember { mutableStateListOf<Int>() }
    var dragPos by remember { mutableStateOf<Offset?>(null) }

    val lineColor = if (isError) Color(0xFFEF4444) else AccentBlue
    val idleColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)

    Box(
        modifier = Modifier
            .size(270.dp)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { start ->
                        selectedDots.clear()
                        dragPos = start
                        hitTestDot(start, size.width.toFloat(), size.height.toFloat())?.let {
                            selectedDots.add(it)
                        }
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        dragPos = change.position
                        hitTestDot(change.position, size.width.toFloat(), size.height.toFloat())?.let {
                            if (!selectedDots.contains(it)) selectedDots.add(it)
                        }
                    },
                    onDragEnd = {
                        dragPos = null
                        if (selectedDots.isNotEmpty()) {
                            onComplete(selectedDots.joinToString("-"))
                            selectedDots.clear()
                        }
                    },
                    onDragCancel = {
                        dragPos = null
                        selectedDots.clear()
                    }
                )
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val centers = (0 until 9).map { idx ->
                val col = idx % 3
                val row = idx / 3
                Offset(
                    x = size.width * (col + 0.5f) / 3f,
                    y = size.height * (row + 0.5f) / 3f
                )
            }

            // Lines between selected dots
            for (i in 0 until selectedDots.size - 1) {
                drawLine(
                    color = lineColor,
                    start = centers[selectedDots[i]],
                    end = centers[selectedDots[i + 1]],
                    strokeWidth = 10f,
                    cap = StrokeCap.Round
                )
            }

            // Active trailing line
            val tail = dragPos
            if (tail != null && selectedDots.isNotEmpty()) {
                drawLine(
                    color = lineColor.copy(alpha = 0.6f),
                    start = centers[selectedDots.last()],
                    end = tail,
                    strokeWidth = 8f,
                    cap = StrokeCap.Round
                )
            }

            // Draw dots
            centers.forEachIndexed { idx, center ->
                val active = selectedDots.contains(idx)
                if (active) {
                    drawCircle(
                        color = lineColor.copy(alpha = 0.25f),
                        radius = 34f,
                        center = center
                    )
                }
                drawCircle(
                    color = if (active) lineColor else idleColor,
                    radius = if (active) 14f else 11f,
                    center = center
                )
            }
        }
    }
}

private fun hitTestDot(pos: Offset, width: Float, height: Float): Int? {
    val hitRadius = width / 7f
    for (idx in 0 until 9) {
        val col = idx % 3
        val row = idx / 3
        val cx = width * (col + 0.5f) / 3f
        val cy = height * (row + 0.5f) / 3f
        if (hypot(pos.x - cx, pos.y - cy) <= hitRadius) return idx
    }
    return null
}
