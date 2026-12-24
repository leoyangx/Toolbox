package com.example.audio

import android.content.Context
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.Virtualizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.roundToInt

/**
 * Safely manages hardware audio effects (5-band Equalizer, BassBoost, Virtualizer)
 * bound to ExoPlayer's audio session ID, gracefully falling back if unsupported by the device.
 */
object AudioEffectsController {
    private val _state = MutableStateFlow(AudioEffectState())
    val state: StateFlow<AudioEffectState> = _state.asStateFlow()

    private var attachedSessionId: Int = 0
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var loadedPrefs = false

    private fun ensureLoaded(context: Context?) {
        if (!loadedPrefs && context != null) {
            loadedPrefs = true
            _state.value = AudioLibraryPrefs.loadEqState(context)
        }
    }

    fun attachToSession(context: Context, sessionId: Int) {
        ensureLoaded(context)
        if (sessionId <= 0 || sessionId == attachedSessionId) return
        release()
        attachedSessionId = sessionId

        var eqAvailable = false
        var labels = _state.value.bandLabels
        var bandCount = 5

        runCatching {
            val eq = Equalizer(0, sessionId)
            equalizer = eq
            eqAvailable = true
            bandCount = eq.numberOfBands.toInt().coerceIn(3, 10)
            labels = (0 until bandCount).map { idx ->
                val hz = eq.getCenterFreq(idx.toShort()) / 1000
                if (hz >= 1000) {
                    if (hz % 1000 == 0) "${hz / 1000}kHz" else String.format("%.1fk", hz / 1000f)
                } else {
                    "${hz}Hz"
                }
            }
        }
        runCatching {
            bassBoost = BassBoost(0, sessionId)
        }
        runCatching {
            virtualizer = Virtualizer(0, sessionId)
        }
        runCatching {
            loudnessEnhancer = LoudnessEnhancer(sessionId)
        }

        _state.update { cur ->
            val resizedBands = if (cur.bandLevels.size == bandCount) {
                cur.bandLevels
            } else {
                List(bandCount) { i ->
                    cur.bandLevels.getOrElse(
                        ((i.toFloat() / bandCount) * cur.bandLevels.size).toInt().coerceIn(0, cur.bandLevels.lastIndex)
                    ) { 0f }
                }
            }
            cur.copy(
                available = eqAvailable || bassBoost != null || virtualizer != null || loudnessEnhancer != null,
                bandLabels = labels,
                bandLevels = resizedBands
            )
        }
        applyAllEffects()
    }

    fun setEnabled(context: Context, enabled: Boolean) {
        ensureLoaded(context)
        _state.update { it.copy(enabled = enabled) }
        applyAllEffects()
        AudioLibraryPrefs.saveEqState(context, _state.value)
    }

    fun applyPreset(context: Context, preset: EqPreset) {
        ensureLoaded(context)
        val targetCount = _state.value.bandLevels.size.coerceAtLeast(1)
        val mappedGains = List(targetCount) { i ->
            val srcIdx = ((i.toFloat() / targetCount) * preset.bandGains.size).toInt()
                .coerceIn(0, preset.bandGains.lastIndex)
            preset.bandGains[srcIdx]
        }
        _state.update {
            it.copy(
                enabled = true,
                preset = preset,
                bandLevels = mappedGains,
                bassBoost = preset.bassBoost,
                virtualizer = preset.virtualizer,
                loudnessBoost = preset.loudnessBoost
            )
        }
        applyAllEffects()
        AudioLibraryPrefs.saveEqState(context, _state.value)
    }

    fun setBandLevel(context: Context, bandIndex: Int, normalizedGain: Float) {
        ensureLoaded(context)
        val clamped = normalizedGain.coerceIn(-1f, 1f)
        _state.update { cur ->
            if (bandIndex !in cur.bandLevels.indices) cur
            else {
                val updated = cur.bandLevels.toMutableList().also { it[bandIndex] = clamped }
                cur.copy(enabled = true, preset = EqPreset.CUSTOM, bandLevels = updated)
            }
        }
        applyAllEffects()
        AudioLibraryPrefs.saveEqState(context, _state.value)
    }

    fun setBassBoost(context: Context, amount: Float) {
        ensureLoaded(context)
        _state.update {
            it.copy(enabled = true, preset = EqPreset.CUSTOM, bassBoost = amount.coerceIn(0f, 1f))
        }
        applyAllEffects()
        AudioLibraryPrefs.saveEqState(context, _state.value)
    }

    fun setVirtualizer(context: Context, amount: Float) {
        ensureLoaded(context)
        _state.update {
            it.copy(enabled = true, preset = EqPreset.CUSTOM, virtualizer = amount.coerceIn(0f, 1f))
        }
        applyAllEffects()
        AudioLibraryPrefs.saveEqState(context, _state.value)
    }

    fun setLoudnessBoost(context: Context, amount: Float) {
        ensureLoaded(context)
        _state.update {
            it.copy(enabled = true, preset = EqPreset.CUSTOM, loudnessBoost = amount.coerceIn(0f, 1f))
        }
        applyAllEffects()
        AudioLibraryPrefs.saveEqState(context, _state.value)
    }

    private fun applyAllEffects() {
        val cur = _state.value
        runCatching {
            equalizer?.let { eq ->
                eq.enabled = cur.enabled
                val range = eq.bandLevelRange
                if (range.size >= 2) {
                    val deviceMinMb = range[0].toInt()
                    val deviceMaxMb = range[1].toInt()
                    // Cap effective swing to ±6 dB (±600 mB) so OEMs reporting ±15 dB never clip 0 dBFS FLACs.
                    val safeMaxMb = minOf(deviceMaxMb, 600).coerceAtLeast(0)
                    val safeMinMb = maxOf(deviceMinMb, -600).coerceAtMost(0)
                    val bands = eq.numberOfBands.toInt()
                    val rawLevels = (0 until bands).map { i ->
                        val norm = cur.bandLevels.getOrElse(i) { 0f }.coerceIn(-1f, 1f)
                        if (norm >= 0f) (norm * safeMaxMb).roundToInt()
                        else (-norm * safeMinMb).roundToInt()
                    }
                    // Automatic headroom preamp: shift down slightly when bands boost positively to prevent clipping.
                    val positivePeak = rawLevels.maxOrNull()?.coerceAtLeast(0) ?: 0
                    val headroomShift = (positivePeak * 0.55f).roundToInt()
                    for (i in 0 until bands) {
                        val compensated = (rawLevels[i] - headroomShift).coerceIn(deviceMinMb, deviceMaxMb)
                        eq.setBandLevel(i.toShort(), compensated.toShort())
                    }
                }
            }
        }
        runCatching {
            bassBoost?.let { bb ->
                bb.enabled = cur.enabled && cur.bassBoost > 0.01f
                if (bb.strengthSupported) {
                    bb.setStrength((cur.bassBoost * 650f).roundToInt().coerceIn(0, 650).toShort())
                }
            }
        }
        runCatching {
            virtualizer?.let { v ->
                v.enabled = cur.enabled && cur.virtualizer > 0.01f
                if (v.strengthSupported) {
                    v.setStrength((cur.virtualizer * 800f).roundToInt().coerceIn(0, 800).toShort())
                }
            }
        }
        runCatching {
            loudnessEnhancer?.let { le ->
                // Keep loudness lift gentle (max +3.0 dB) and reduce it automatically if heavy bass/EQ is already active.
                val eqPeakNorm = cur.bandLevels.maxOrNull()?.coerceIn(0f, 1f) ?: 0f
                val headroomScale = (1f - (cur.bassBoost * 0.35f + eqPeakNorm * 0.35f)).coerceIn(0.35f, 1f)
                val targetMb = (cur.loudnessBoost.coerceIn(0f, 1f) * 300f * headroomScale).roundToInt()
                le.setTargetGain(if (cur.enabled) targetMb else 0)
                le.enabled = cur.enabled && targetMb > 10
            }
        }
    }

    fun release() {
        attachedSessionId = 0
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { virtualizer?.release() }
        runCatching { loudnessEnhancer?.release() }
        equalizer = null
        bassBoost = null
        virtualizer = null
        loudnessEnhancer = null
    }
}
