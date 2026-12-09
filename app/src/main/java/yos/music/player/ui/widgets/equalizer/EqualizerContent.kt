package yos.music.player.ui.widgets.equalizer

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import yos.music.player.R
import yos.music.player.code.EqualizerController
import yos.music.player.code.EqualizerMode
import yos.music.player.code.EqualizerPreset
import yos.music.player.ui.theme.withNight
import java.util.Locale
import kotlin.math.roundToInt

/**
 * BitChord-inspired Equalizer sheet content:
 * - Dynamic Tone Pad (Warm ↔ Bright, Scoop ↔ Mid + Broad/Focused)
 * - Manual Graphic EQ sliders + Presets + Bass Boost
 */
@Composable
fun EqualizerContent(
    onBack: () -> Unit,
) {
    val enabled = EqualizerController.enabled.value
    val mode = EqualizerController.mode.value
    val available = EqualizerController.isAvailable.value
    val accent = MaterialTheme.colorScheme.primary
    val textColor = Color.Black withNight Color.White
    val subtleBg = Color.Black.copy(alpha = 0.06f) withNight Color.White.copy(alpha = 0.08f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(subtleBg)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_action_close),
                    contentDescription = "Back",
                    tint = textColor,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Equalizer",
                    color = textColor,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = if (available) "10-stage spatial tone & bands" else "Start playback to attach audio session",
                    color = textColor.copy(alpha = 0.6f),
                    fontSize = 12.sp,
                )
            }
            Switch(
                checked = enabled,
                onCheckedChange = { EqualizerController.setEnabled(it) },
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Mode selector pill (Dynamic / Manual)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(subtleBg)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            EqualizerMode.entries.forEach { entry ->
                val selected = mode == entry
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (selected) accent.copy(alpha = 0.18f) else Color.Transparent,
                        )
                        .clickable { EqualizerController.setMode(entry) }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = entry.name,
                        color = if (selected) accent else textColor.copy(alpha = 0.7f),
                        fontSize = 14.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        AnimatedContent(targetState = mode, label = "eqModeContent") { currentMode ->
            when (currentMode) {
                EqualizerMode.Dynamic -> DynamicTonePadSection(
                    accent = accent,
                    textColor = textColor,
                    subtleBg = subtleBg,
                )

                EqualizerMode.Manual -> ManualBandsSection(
                    accent = accent,
                    textColor = textColor,
                    subtleBg = subtleBg,
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Bass Boost slider
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(subtleBg)
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Bass Boost",
                    color = textColor,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    text = "${(EqualizerController.bassBoostStrength.floatValue * 100).roundToInt()}%",
                    color = accent,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Slider(
                value = EqualizerController.bassBoostStrength.floatValue,
                onValueChange = { EqualizerController.setBassBoost(it) },
                colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent),
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun DynamicTonePadSection(
    accent: Color,
    textColor: Color,
    subtleBg: Color,
) {
    val x by animateFloatAsState(
        targetValue = EqualizerController.toneX.floatValue,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 460f),
        label = "eqToneX",
    )
    val y by animateFloatAsState(
        targetValue = EqualizerController.toneY.floatValue,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 460f),
        label = "eqToneY",
    )
    val focused = EqualizerController.focused.value

    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(subtleBg)
                .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(20.dp))
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val nx = ((offset.x / size.width) * 2f - 1f).coerceIn(-1f, 1f)
                        val ny = (1f - (offset.y / size.height) * 2f).coerceIn(-1f, 1f)
                        EqualizerController.setTone(nx, ny)
                    }
                }
                .pointerInput(Unit) {
                    detectDragGestures { change, _ ->
                        change.consume()
                        val nx = ((change.position.x / size.width) * 2f - 1f).coerceIn(-1f, 1f)
                        val ny = (1f - (change.position.y / size.height) * 2f).coerceIn(-1f, 1f)
                        EqualizerController.setTone(nx, ny)
                    }
                },
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val cols = 9
                val rows = 7
                val pad = 22.dp.toPx()
                val usableW = (size.width - pad * 2).coerceAtLeast(1f)
                val usableH = (size.height - pad * 2).coerceAtLeast(1f)
                for (c in 0 until cols) {
                    for (r in 0 until rows) {
                        val dx = pad + usableW * (c.toFloat() / (cols - 1))
                        val dy = pad + usableH * (r.toFloat() / (rows - 1))
                        drawCircle(
                            color = textColor.copy(alpha = 0.14f),
                            radius = 2.dp.toPx(),
                            center = Offset(dx, dy),
                        )
                    }
                }
                val puckX = pad + usableW * ((x + 1f) * 0.5f)
                val puckY = pad + usableH * ((1f - y) * 0.5f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(accent.copy(alpha = 0.35f), Color.Transparent),
                        center = Offset(puckX, puckY),
                        radius = 44.dp.toPx(),
                    ),
                    radius = 44.dp.toPx(),
                    center = Offset(puckX, puckY),
                )
                drawCircle(
                    color = accent,
                    radius = 12.dp.toPx(),
                    center = Offset(puckX, puckY),
                )
                drawCircle(
                    color = Color.White,
                    radius = 5.dp.toPx(),
                    center = Offset(puckX, puckY),
                )
            }

            Text(
                text = "Mid +",
                color = textColor.copy(alpha = 0.45f),
                fontSize = 11.sp,
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 6.dp),
            )
            Text(
                text = "Scoop",
                color = textColor.copy(alpha = 0.45f),
                fontSize = 11.sp,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 6.dp),
            )
            Text(
                text = "Warm",
                color = textColor.copy(alpha = 0.45f),
                fontSize = 11.sp,
                modifier = Modifier.align(Alignment.CenterStart).padding(start = 10.dp),
            )
            Text(
                text = "Bright",
                color = textColor.copy(alpha = 0.45f),
                fontSize = 11.sp,
                modifier = Modifier.align(Alignment.CenterEnd).padding(end = 10.dp),
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(false to "Broad", true to "Focused").forEach { (isFocused, label) ->
                val selected = focused == isFocused
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected) accent.copy(alpha = 0.16f) else subtleBg)
                        .clickable { EqualizerController.setFocused(isFocused) }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        color = if (selected) accent else textColor.copy(alpha = 0.7f),
                        fontSize = 13.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    )
                }
            }
        }
    }
}

@Composable
private fun ManualBandsSection(
    accent: Color,
    textColor: Color,
    subtleBg: Color,
) {
    val activePreset = EqualizerController.activePreset.value
    val freqs = EqualizerController.bandFrequenciesHz
    val levels = EqualizerController.bandLevelsDb
    val minDb = EqualizerController.minDb.floatValue
    val maxDb = EqualizerController.maxDb.floatValue

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            EqualizerPreset.entries.filter { it != EqualizerPreset.Custom }.forEach { preset ->
                val selected = activePreset == preset
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (selected) accent else subtleBg)
                        .clickable { EqualizerController.applyPreset(preset) }
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                ) {
                    Text(
                        text = preset.label,
                        color = if (selected) Color.White else textColor,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (freqs.isEmpty()) {
            Text(
                text = "Play any track to initialize hardware equalizer bands.",
                color = textColor.copy(alpha = 0.6f),
                fontSize = 13.sp,
                modifier = Modifier.padding(vertical = 12.dp),
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(subtleBg)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                for (i in freqs.indices) {
                    val freqHz = freqs[i]
                    val freqLabel = if (freqHz >= 1000) {
                        String.format(Locale.US, "%.1fkHz", freqHz / 1000f)
                    } else {
                        "${freqHz}Hz"
                    }
                    val db = levels.getOrElse(i) { 0f }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = freqLabel,
                            color = textColor.copy(alpha = 0.8f),
                            fontSize = 12.sp,
                            modifier = Modifier.width(56.dp),
                        )
                        Slider(
                            value = db,
                            valueRange = minDb..maxDb,
                            onValueChange = { EqualizerController.setBandLevelDb(i, it) },
                            modifier = Modifier.weight(1f),
                            colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent),
                        )
                        Text(
                            text = String.format(Locale.US, "%+.1f dB", db),
                            color = accent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.width(58.dp),
                        )
                    }
                }
            }
        }
    }
}
