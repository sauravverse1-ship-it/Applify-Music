package yos.music.player.code

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.roundToInt

enum class EqualizerMode { Dynamic, Manual }

enum class EqualizerPreset(val label: String, val gainsNormalized: List<Float>) {
    Flat("Flat", listOf(0f, 0f, 0f, 0f, 0f)),
    Warm("Warm", listOf(0.45f, 0.25f, 0.05f, -0.15f, -0.25f)),
    BassBoost("Bass Boost", listOf(0.75f, 0.45f, 0.05f, 0f, 0f)),
    TrebleBoost("Treble Boost", listOf(0f, 0f, 0.10f, 0.45f, 0.70f)),
    Vocal("Vocal", listOf(-0.20f, 0.10f, 0.55f, 0.45f, 0.10f)),
    Pop("Pop", listOf(0.20f, 0.35f, 0.15f, 0.30f, 0.45f)),
    Rock("Rock", listOf(0.50f, 0.25f, -0.15f, 0.30f, 0.55f)),
    Jazz("Jazz", listOf(0.35f, 0.15f, -0.10f, 0.25f, 0.40f)),
    Classical("Classical", listOf(0.40f, 0.20f, -0.05f, 0.25f, 0.45f)),
    Custom("Custom", listOf(0f, 0f, 0f, 0f, 0f)),
}

/**
 * Hardware-backed Android AudioEffect Equalizer + BassBoost controller
 * attached to ExoPlayer's audio session, supporting BitChord's Dynamic Tone Pad
 * (Warm/Bright × Scoop/Mid) as well as Manual band sliders and presets.
 */
object EqualizerController {
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var attachedSessionId: Int = 0

    val enabled = mutableStateOf(false)
    val mode = mutableStateOf(EqualizerMode.Dynamic)
    val toneX = mutableFloatStateOf(0f) // -1 (Warm) .. +1 (Bright)
    val toneY = mutableFloatStateOf(0f) // -1 (Scoop) .. +1 (Mid)
    val focused = mutableStateOf(false)
    val bassBoostStrength = mutableFloatStateOf(0f) // 0f .. 1f
    val activePreset = mutableStateOf(EqualizerPreset.Flat)

    val bandFrequenciesHz = mutableStateListOf<Int>()
    val bandLevelsDb = mutableStateListOf<Float>()
    val minDb = mutableFloatStateOf(-15f)
    val maxDb = mutableFloatStateOf(15f)
    val isAvailable = mutableStateOf(false)

    @Synchronized
    fun attachToSession(audioSessionId: Int) {
        if (audioSessionId <= 0) return
        if (audioSessionId == attachedSessionId && equalizer != null) return

        releaseEffects()
        attachedSessionId = audioSessionId

        runCatching {
            val eq = Equalizer(0, audioSessionId)
            val numBands = eq.numberOfBands.toInt().coerceAtLeast(0)
            val range = eq.bandLevelRange
            val minLevelDb = (range.getOrNull(0)?.toFloat() ?: -1500f) / 100f
            val maxLevelDb = (range.getOrNull(1)?.toFloat() ?: 1500f) / 100f

            minDb.floatValue = minLevelDb
            maxDb.floatValue = maxLevelDb

            val freqs = ArrayList<Int>(numBands)
            val currentLevels = ArrayList<Float>(numBands)
            for (i in 0 until numBands) {
                freqs.add(eq.getCenterFreq(i.toShort()) / 1000)
                val existingDb = if (i < bandLevelsDb.size) bandLevelsDb[i] else 0f
                currentLevels.add(existingDb.coerceIn(minLevelDb, maxLevelDb))
            }

            bandFrequenciesHz.clear()
            bandFrequenciesHz.addAll(freqs)
            if (bandLevelsDb.size != numBands) {
                bandLevelsDb.clear()
                bandLevelsDb.addAll(currentLevels)
            }

            equalizer = eq
            isAvailable.value = numBands > 0

            bassBoost = runCatching {
                BassBoost(0, audioSessionId)
            }.getOrNull()

            applyCurrentSettings()
        }.onFailure {
            isAvailable.value = false
            releaseEffects()
        }
    }

    fun setEnabled(value: Boolean) {
        enabled.value = value
        applyCurrentSettings()
    }

    fun setMode(newMode: EqualizerMode) {
        mode.value = newMode
        applyCurrentSettings()
    }

    fun setTone(x: Float, y: Float) {
        toneX.floatValue = x.coerceIn(-1f, 1f)
        toneY.floatValue = y.coerceIn(-1f, 1f)
        if (mode.value == EqualizerMode.Dynamic) {
            recomputeDynamicBands()
            applyCurrentSettings()
        }
    }

    fun setFocused(value: Boolean) {
        focused.value = value
        if (mode.value == EqualizerMode.Dynamic) {
            recomputeDynamicBands()
            applyCurrentSettings()
        }
    }

    fun setBandLevelDb(bandIndex: Int, db: Float) {
        if (bandIndex !in bandLevelsDb.indices) return
        val clamped = db.coerceIn(minDb.floatValue, maxDb.floatValue)
        bandLevelsDb[bandIndex] = clamped
        activePreset.value = EqualizerPreset.Custom
        mode.value = EqualizerMode.Manual
        applyCurrentSettings()
    }

    fun setBassBoost(strength: Float) {
        bassBoostStrength.floatValue = strength.coerceIn(0f, 1f)
        applyCurrentSettings()
    }

    fun applyPreset(preset: EqualizerPreset) {
        activePreset.value = preset
        mode.value = EqualizerMode.Manual
        val count = bandLevelsDb.size.coerceAtLeast(1)
        val maxSpan = maxOf(abs(minDb.floatValue), abs(maxDb.floatValue)).coerceAtLeast(1f) * 0.65f
        for (i in 0 until bandLevelsDb.size) {
            val pos = if (count == 1) 0.5f else i.toFloat() / (count - 1).toFloat()
            val mappedIdx = (pos * (preset.gainsNormalized.size - 1)).roundToInt()
                .coerceIn(0, preset.gainsNormalized.lastIndex)
            bandLevelsDb[i] = (preset.gainsNormalized[mappedIdx] * maxSpan)
                .coerceIn(minDb.floatValue, maxDb.floatValue)
        }
        applyCurrentSettings()
    }

    private fun recomputeDynamicBands() {
        val count = bandLevelsDb.size
        if (count == 0) return
        val x = toneX.floatValue
        val y = toneY.floatValue
        val sigma = if (focused.value) 0.30f else 0.55f
        val maxSpan = maxOf(abs(minDb.floatValue), abs(maxDb.floatValue)).coerceAtLeast(1f) * 0.65f

        for (i in 0 until count) {
            val pos = if (count == 1) 0.5f else i.toFloat() / (count - 1).toFloat()
            val tilt = (pos * 2f - 1f) * x
            val midBell = exp(-((pos - 0.5f) * (pos - 0.5f)) / (2f * sigma * sigma)).toFloat() * y
            val combined = ((tilt + midBell) * 0.7f).coerceIn(-1f, 1f)
            bandLevelsDb[i] = (combined * maxSpan).coerceIn(minDb.floatValue, maxDb.floatValue)
        }
    }

    @Synchronized
    private fun applyCurrentSettings() {
        val eq = equalizer ?: return
        runCatching {
            eq.enabled = enabled.value
            if (mode.value == EqualizerMode.Dynamic && bandLevelsDb.isNotEmpty()) {
                recomputeDynamicBands()
            }
            val bands = eq.numberOfBands.toInt()
            for (i in 0 until minOf(bands, bandLevelsDb.size)) {
                val millibels = (bandLevelsDb[i] * 100f).roundToInt()
                    .coerceIn((minDb.floatValue * 100f).roundToInt(), (maxDb.floatValue * 100f).roundToInt())
                eq.setBandLevel(i.toShort(), millibels.toShort())
            }
        }
        runCatching {
            bassBoost?.let { bb ->
                val active = enabled.value && bassBoostStrength.floatValue > 0.01f
                bb.enabled = active
                if (bb.strengthSupported) {
                    bb.setStrength((bassBoostStrength.floatValue * 1000f).roundToInt().coerceIn(0, 1000).toShort())
                }
            }
        }
    }

    @Synchronized
    fun release() {
        attachedSessionId = 0
        releaseEffects()
    }

    private fun releaseEffects() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        equalizer = null
        bassBoost = null
    }
}
