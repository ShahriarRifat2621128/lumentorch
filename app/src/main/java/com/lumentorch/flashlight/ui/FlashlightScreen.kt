package com.lumentorch.flashlight.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lumentorch.flashlight.FlashlightUiState
import com.lumentorch.flashlight.LightMode
import com.lumentorch.flashlight.R
import com.lumentorch.flashlight.ScreenColorPreset
import com.lumentorch.flashlight.ui.theme.AccentCyan
import com.lumentorch.flashlight.ui.theme.AccentGold
import com.lumentorch.flashlight.ui.theme.AccentRed
import com.lumentorch.flashlight.ui.theme.BorderSubtle
import com.lumentorch.flashlight.ui.theme.SurfaceDark
import com.lumentorch.flashlight.ui.theme.SurfaceElevated
import com.lumentorch.flashlight.ui.theme.TextPrimary
import com.lumentorch.flashlight.ui.theme.TextSecondary
import com.lumentorch.flashlight.ui.theme.VoidBlack
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun FlashlightScreen(
    state: FlashlightUiState,
    onTogglePower: () -> Unit,
    onSelectMode: (LightMode) -> Unit,
    onBrightnessChange: (Int) -> Unit,
    onStrobeHzChange: (Int) -> Unit,
    onSelectScreenColor: (ScreenColorPreset) -> Unit,
    onScreenBrightnessChange: (Float) -> Unit,
    onToggleScreenControls: () -> Unit,
    onSelectAutoOffMinutes: (Int) -> Unit,
    onStopScreenLight: () -> Unit
) {
    if (state.mode == LightMode.SCREEN && state.isActive) {
        ScreenLightOverlay(
            state = state,
            onToggleControls = onToggleScreenControls,
            onSelectColor = onSelectScreenColor,
            onBrightnessChange = onScreenBrightnessChange,
            onClose = onStopScreenLight
        )
        return
    }

    val haptic = LocalHapticFeedback.current
    val modeAccent = remember(state.mode, state.screenColor) {
        when (state.mode) {
            LightMode.TORCH -> AccentGold
            LightMode.STROBE -> AccentCyan
            LightMode.SOS -> AccentRed
            LightMode.SCREEN -> state.screenColor.color
        }
    }

    val isLitVisually = when (state.mode) {
        LightMode.TORCH -> state.isActive
        LightMode.STROBE, LightMode.SOS -> state.isActive && state.isTorchLit
        LightMode.SCREEN -> state.isActive
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            TopHeader(state = state, accent = modeAccent)

            Spacer(modifier = Modifier.height(28.dp))

            PowerButtonHero(
                isActive = state.isActive,
                isLitVisually = isLitVisually,
                accent = modeAccent,
                mode = state.mode,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onTogglePower()
                }
            )

            Spacer(modifier = Modifier.height(20.dp))

            StatusLabel(state = state, accent = modeAccent)

            AnimatedVisibility(
                visible = state.errorMessage != null,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                state.errorMessage?.let { message ->
                    Surface(
                        modifier = Modifier
                            .padding(top = 14.dp)
                            .fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = AccentRed.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, AccentRed.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = message,
                            color = Color(0xFFFFB4B4),
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            ModeSelector(
                selectedMode = state.mode,
                accent = modeAccent,
                onSelect = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelectMode(it)
                }
            )

            Spacer(modifier = Modifier.height(16.dp))

            ModeControlCard(
                state = state,
                accent = modeAccent,
                onBrightnessChange = onBrightnessChange,
                onStrobeHzChange = onStrobeHzChange,
                onSelectScreenColor = onSelectScreenColor,
                onScreenBrightnessChange = onScreenBrightnessChange
            )

            Spacer(modifier = Modifier.height(14.dp))

            AutoOffTimerCard(
                selectedMinutes = state.autoOffMinutes,
                remainingSeconds = state.remainingSeconds,
                accent = modeAccent,
                onSelectMinutes = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelectAutoOffMinutes(it)
                }
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun TopHeader(state: FlashlightUiState, accent: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = "LumenTorch",
                color = TextPrimary,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp
            )
            Text(
                text = when {
                    !state.hasFlashHardware -> "Screen light ready"
                    !state.isTorchAvailable -> "Flash busy"
                    else -> "Pocket light utility"
                },
                color = TextSecondary,
                fontSize = 12.sp
            )
        }

        val badgeColor = when {
            state.remainingSeconds > 0 -> accent
            state.isActive -> accent
            !state.hasFlashHardware || !state.isTorchAvailable -> AccentRed
            else -> TextSecondary
        }

        val badgeText = when {
            state.remainingSeconds > 0 -> formatCountdown(state.remainingSeconds)
            state.isActive -> "ON"
            !state.hasFlashHardware -> "NO FLASH"
            !state.isTorchAvailable -> "BUSY"
            else -> "OFF"
        }

        Surface(
            shape = RoundedCornerShape(50),
            color = badgeColor.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.4f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(badgeColor)
                )
                Text(
                    text = badgeText,
                    color = badgeColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = if (state.remainingSeconds > 0) FontFamily.Monospace else FontFamily.Default
                )
            }
        }
    }
}

@Composable
private fun PowerButtonHero(
    isActive: Boolean,
    isLitVisually: Boolean,
    accent: Color,
    mode: LightMode,
    onClick: () -> Unit
) {
    val glowAlpha by animateFloatAsState(
        targetValue = if (isLitVisually) 0.52f else if (isActive) 0.22f else 0.06f,
        animationSpec = tween(durationMillis = if (mode == LightMode.STROBE) 90 else 280),
        label = "glowAlpha"
    )
    val buttonScale by animateFloatAsState(
        targetValue = if (isActive) 1.03f else 1f,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "buttonScale"
    )
    val ringColor by animateColorAsState(
        targetValue = if (isActive) accent else BorderSubtle,
        animationSpec = tween(durationMillis = 220),
        label = "ringColor"
    )
    val innerColor by animateColorAsState(
        targetValue = if (isLitVisually) accent else if (isActive) accent.copy(alpha = 0.28f) else SurfaceDark,
        animationSpec = tween(durationMillis = if (mode == LightMode.STROBE) 80 else 220),
        label = "innerColor"
    )
    val iconTint by animateColorAsState(
        targetValue = if (isLitVisually) {
            if (accent.luminance() > 0.45f) Color(0xFF0E1117) else Color.White
        } else {
            TextPrimary
        },
        animationSpec = tween(durationMillis = 180),
        label = "iconTint"
    )

    Box(
        modifier = Modifier.size(250.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accent.copy(alpha = glowAlpha),
                        accent.copy(alpha = glowAlpha * 0.28f),
                        Color.Transparent
                    ),
                    radius = size.minDimension * 0.5f
                )
            )
        }

        Box(
            modifier = Modifier
                .size(182.dp)
                .scale(buttonScale)
                .clip(CircleShape)
                .background(SurfaceElevated.copy(alpha = 0.65f))
                .border(1.5.dp, ringColor.copy(alpha = if (isActive) 0.85f else 0.7f), CircleShape)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(146.dp)
                    .clip(CircleShape)
                    .background(innerColor)
                    .border(
                        width = 1.dp,
                        color = Color.White.copy(alpha = if (isLitVisually) 0.28f else 0.08f),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(
                        id = when {
                            isActive -> R.drawable.ic_power
                            mode == LightMode.STROBE -> R.drawable.ic_bolt
                            mode == LightMode.SOS -> R.drawable.ic_sos
                            mode == LightMode.SCREEN -> R.drawable.ic_screen_light
                            else -> R.drawable.ic_power
                        }
                    ),
                    contentDescription = if (isActive) "Turn off" else "Turn on",
                    tint = iconTint,
                    modifier = Modifier.size(56.dp)
                )
            }
        }
    }
}

@Composable
private fun StatusLabel(state: FlashlightUiState, accent: Color) {
    val primaryText = when (state.mode) {
        LightMode.TORCH -> if (state.isActive) {
            if (state.supportsVariableBrightness) {
                val pct = ((state.brightnessLevel.toFloat() / state.maxBrightnessLevel) * 100f).roundToInt()
                "Torch On · $pct%"
            } else {
                "Torch On"
            }
        } else {
            "Tap to Illuminate"
        }

        LightMode.STROBE -> if (state.isActive) "Strobing · ${state.strobeHz} Hz" else "Strobe Ready"
        LightMode.SOS -> if (state.isActive) "Transmitting SOS" else "SOS Signal Ready"
        LightMode.SCREEN -> if (state.isActive) "Screen Light On" else "Tap for Full-Screen Light"
    }

    val secondaryText = when (state.mode) {
        LightMode.TORCH -> if (state.isActive) "Stays on even when your screen locks" else "Instant rear LED flashlight"
        LightMode.STROBE -> "Adjust flash speed from 1 to 15 Hz below"
        LightMode.SOS -> "International Morse code · ... --- ..."
        LightMode.SCREEN -> "${state.screenColor.label} soft light at maximum brightness"
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = primaryText,
            color = if (state.isActive) accent else TextPrimary,
            fontSize = 19.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = secondaryText,
            color = TextSecondary,
            fontSize = 13.sp,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun ModeSelector(
    selectedMode: LightMode,
    accent: Color,
    onSelect: (LightMode) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = SurfaceDark,
        border = BorderStroke(1.dp, BorderSubtle)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(5.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            LightMode.entries.forEach { mode ->
                val selected = mode == selectedMode
                val iconRes = when (mode) {
                    LightMode.TORCH -> R.drawable.ic_power
                    LightMode.STROBE -> R.drawable.ic_bolt
                    LightMode.SOS -> R.drawable.ic_sos
                    LightMode.SCREEN -> R.drawable.ic_screen_light
                }
                val bgColor by animateColorAsState(
                    targetValue = if (selected) accent.copy(alpha = 0.16f) else Color.Transparent,
                    animationSpec = tween(180),
                    label = "tabBg"
                )
                val fgColor by animateColorAsState(
                    targetValue = if (selected) accent else TextSecondary,
                    animationSpec = tween(180),
                    label = "tabFg"
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(bgColor)
                        .clickable { onSelect(mode) }
                        .padding(vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        painter = painterResource(id = iconRes),
                        contentDescription = mode.label,
                        tint = fgColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = mode.label,
                        color = fgColor,
                        fontSize = 12.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
private fun ModeControlCard(
    state: FlashlightUiState,
    accent: Color,
    onBrightnessChange: (Int) -> Unit,
    onStrobeHzChange: (Int) -> Unit,
    onSelectScreenColor: (ScreenColorPreset) -> Unit,
    onScreenBrightnessChange: (Float) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = SurfaceDark,
        border = BorderStroke(1.dp, BorderSubtle)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            when (state.mode) {
                LightMode.TORCH -> TorchControls(
                    state = state,
                    accent = accent,
                    onBrightnessChange = onBrightnessChange
                )

                LightMode.STROBE -> StrobeControls(
                    strobeHz = state.strobeHz,
                    accent = accent,
                    onStrobeHzChange = onStrobeHzChange
                )

                LightMode.SOS -> SosControls(
                    isActive = state.isActive,
                    activePhase = state.sosPhaseIndex,
                    accent = accent
                )

                LightMode.SCREEN -> ScreenLightControls(
                    selectedColor = state.screenColor,
                    brightness = state.screenBrightness,
                    onSelectColor = onSelectScreenColor,
                    onBrightnessChange = onScreenBrightnessChange
                )
            }
        }
    }
}

@Composable
private fun TorchControls(
    state: FlashlightUiState,
    accent: Color,
    onBrightnessChange: (Int) -> Unit
) {
    if (state.supportsVariableBrightness) {
        val pct = ((state.brightnessLevel.toFloat() / state.maxBrightnessLevel) * 100f).roundToInt()
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Brightness",
                color = TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = "$pct% (Level ${state.brightnessLevel}/${state.maxBrightnessLevel})",
                color = accent,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
        Slider(
            value = state.brightnessLevel.toFloat(),
            onValueChange = { onBrightnessChange(it.roundToInt()) },
            valueRange = 1f..state.maxBrightnessLevel.toFloat(),
            steps = (state.maxBrightnessLevel - 2).coerceAtLeast(0),
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = SurfaceElevated
            )
        )
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Flash Intensity",
                color = TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = if (state.hasFlashHardware) {
                    "This device uses fixed full-power LED output. Variable dimming is supported on Android 13+ phones with multi-level flash hardware."
                } else {
                    "No rear camera flash detected. Switch to the Screen tab for an adjustable bright lamp."
                },
                color = TextSecondary,
                fontSize = 12.sp,
                lineHeight = 17.sp
            )
        }
    }
}

@Composable
private fun StrobeControls(
    strobeHz: Int,
    accent: Color,
    onStrobeHzChange: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Blink Frequency",
            color = TextPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium
        )
        Text(
            text = "$strobeHz Hz",
            color = accent,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = FontFamily.Monospace
        )
    }
    Slider(
        value = strobeHz.toFloat(),
        onValueChange = { onStrobeHzChange(it.roundToInt()) },
        valueRange = 1f..15f,
        steps = 13,
        colors = SliderDefaults.colors(
            thumbColor = accent,
            activeTrackColor = accent,
            inactiveTrackColor = SurfaceElevated
        )
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        listOf("Slow" to 2, "Medium" to 6, "Fast" to 12).forEach { (label, hz) ->
            QuickChip(
                text = label,
                selected = strobeHz == hz,
                accent = accent,
                modifier = Modifier.weight(1f),
                onClick = { onStrobeHzChange(hz) }
            )
        }
    }
}

@Composable
private fun SosControls(
    isActive: Boolean,
    activePhase: Int,
    accent: Color
) {
    Text(
        text = "Emergency Pattern",
        color = TextPrimary,
        fontSize = 14.sp,
        fontWeight = FontWeight.Medium
    )
    Spacer(modifier = Modifier.height(12.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        listOf(
            Triple("S", "• • •", 0),
            Triple("O", "— — —", 1),
            Triple("S", "• • •", 2)
        ).forEach { (letter, morse, phase) ->
            val highlighted = isActive && activePhase == phase
            Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
                color = if (highlighted) accent.copy(alpha = 0.2f) else SurfaceElevated,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (highlighted) accent else BorderSubtle
                )
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = letter,
                        color = if (highlighted) accent else TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = morse,
                        color = if (highlighted) accent else TextSecondary,
                        fontSize = 11.sp,
                        letterSpacing = 1.sp
                    )
                }
            }
        }
    }
    Spacer(modifier = Modifier.height(10.dp))
    Text(
        text = "Loops continuously until stopped or the auto-off timer ends.",
        color = TextSecondary,
        fontSize = 12.sp
    )
}

@Composable
private fun ScreenLightControls(
    selectedColor: ScreenColorPreset,
    brightness: Float,
    onSelectColor: (ScreenColorPreset) -> Unit,
    onBrightnessChange: (Float) -> Unit
) {
    Text(
        text = "Color Preset",
        color = TextPrimary,
        fontSize = 14.sp,
        fontWeight = FontWeight.Medium
    )
    Spacer(modifier = Modifier.height(12.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        ScreenColorPreset.entries.forEach { preset ->
            val selected = preset == selectedColor
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.clickable { onSelectColor(preset) }
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(preset.color)
                        .border(
                            width = if (selected) 3.dp else 1.dp,
                            color = if (selected) Color.White else Color.White.copy(alpha = 0.25f),
                            shape = CircleShape
                        )
                )
                Text(
                    text = preset.label,
                    color = if (selected) TextPrimary else TextSecondary,
                    fontSize = 10.sp
                )
            }
        }
    }
    Spacer(modifier = Modifier.height(14.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = "Screen Brightness",
            color = TextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium
        )
        Text(
            text = "${(brightness * 100f).roundToInt()}%",
            color = selectedColor.color,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
    Slider(
        value = brightness,
        onValueChange = onBrightnessChange,
        valueRange = 0.15f..1f,
        colors = SliderDefaults.colors(
            thumbColor = selectedColor.color,
            activeTrackColor = selectedColor.color,
            inactiveTrackColor = SurfaceElevated
        )
    )
}

@Composable
private fun AutoOffTimerCard(
    selectedMinutes: Int,
    remainingSeconds: Int,
    accent: Color,
    onSelectMinutes: (Int) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = SurfaceDark,
        border = BorderStroke(1.dp, BorderSubtle)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_timer),
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Auto-Off Timer",
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                if (remainingSeconds > 0) {
                    Text(
                        text = formatCountdown(remainingSeconds),
                        color = accent,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Off" to 0, "5m" to 5, "15m" to 15, "30m" to 30).forEach { (label, mins) ->
                    QuickChip(
                        text = label,
                        selected = selectedMinutes == mins,
                        accent = accent,
                        modifier = Modifier.weight(1f),
                        onClick = { onSelectMinutes(mins) }
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickChip(
    text: String,
    selected: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = if (selected) accent.copy(alpha = 0.18f) else SurfaceElevated,
        border = BorderStroke(1.dp, if (selected) accent.copy(alpha = 0.7f) else BorderSubtle)
    ) {
        Text(
            text = text,
            color = if (selected) accent else TextSecondary,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(vertical = 8.dp)
        )
    }
}

@Composable
private fun ScreenLightOverlay(
    state: FlashlightUiState,
    onToggleControls: () -> Unit,
    onSelectColor: (ScreenColorPreset) -> Unit,
    onBrightnessChange: (Float) -> Unit,
    onClose: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val bgColor = state.screenColor.color
    val onBgHint = if (bgColor.luminance() > 0.45f) Color(0x99000000) else Color(0xCCFFFFFF)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onToggleControls
            )
    ) {
        AnimatedVisibility(
            visible = !state.screenControlsHidden,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 18.dp)
        ) {
            Text(
                text = "Tap screen to hide controls",
                color = onBgHint,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
        }

        AnimatedVisibility(
            visible = !state.screenControlsHidden,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(16.dp)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    ),
                shape = RoundedCornerShape(22.dp),
                color = Color(0xD90E121B),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            ScreenColorPreset.entries.forEach { preset ->
                                val selected = preset == state.screenColor
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(preset.color)
                                        .border(
                                            width = if (selected) 2.5.dp else 1.dp,
                                            color = if (selected) Color.White else Color.White.copy(alpha = 0.25f),
                                            shape = CircleShape
                                        )
                                        .clickable { onSelectColor(preset) }
                                )
                            }
                        }

                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable(onClick = onClose),
                            shape = RoundedCornerShape(50),
                            color = AccentRed.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, AccentRed.copy(alpha = 0.6f))
                        ) {
                            Text(
                                text = "Off",
                                color = Color(0xFFFFD6D6),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${(state.screenBrightness * 100f).roundToInt()}%",
                            color = TextPrimary,
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.width(42.dp)
                        )
                        Slider(
                            value = state.screenBrightness,
                            onValueChange = onBrightnessChange,
                            valueRange = 0.15f..1f,
                            modifier = Modifier.weight(1f),
                            colors = SliderDefaults.colors(
                                thumbColor = state.screenColor.color,
                                activeTrackColor = state.screenColor.color,
                                inactiveTrackColor = Color.White.copy(alpha = 0.2f)
                            )
                        )
                    }
                }
            }
        }
    }
}

private fun formatCountdown(totalSeconds: Int): String {
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return String.format(Locale.US, "%02d:%02d", minutes, seconds)
}
