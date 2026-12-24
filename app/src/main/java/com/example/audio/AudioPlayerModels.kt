package com.example.audio

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlin.math.roundToInt

data class LrcLine(
    val timeMs: Long,
    val text: String
)

enum class EqPreset(
    val key: String,
    val label: String,
    val description: String,
    /** 5-band target offsets in [-1.0f..1.0f] mapped to device equalizer range. */
    val bandGains: List<Float>,
    val bassBoost: Float,
    val virtualizer: Float,
    /** Gentle loudness/headroom lift in 0.0f..1.0f mapped to 0..300 mB on LoudnessEnhancer. */
    val loudnessBoost: Float = 0f
) {
    FLAT(
        key = "flat",
        label = "原声",
        description = "均衡无染",
        bandGains = listOf(0f, 0f, 0f, 0f, 0f),
        bassBoost = 0f,
        virtualizer = 0f,
        loudnessBoost = 0f
    ),
    HIFI(
        key = "hifi",
        label = "Hi-Fi 润色",
        description = "通透饱满·低失真",
        bandGains = listOf(0.22f, 0.06f, 0.0f, 0.18f, 0.28f),
        bassBoost = 0.22f,
        virtualizer = 0.24f,
        loudnessBoost = 0.30f
    ),
    BASS_BOOST(
        key = "bass",
        label = "重低音",
        description = "紧实澎湃不破音",
        bandGains = listOf(0.48f, 0.30f, 0.0f, 0.10f, 0.18f),
        bassBoost = 0.45f,
        virtualizer = 0.18f,
        loudnessBoost = 0.15f
    ),
    VOCAL(
        key = "vocal",
        label = "人声增强",
        description = "播客/流行清晰",
        bandGains = listOf(-0.18f, 0.08f, 0.48f, 0.38f, 0.15f),
        bassBoost = 0.05f,
        virtualizer = 0.14f,
        loudnessBoost = 0.20f
    ),
    POP(
        key = "pop",
        label = "流行",
        description = "明亮动感",
        bandGains = listOf(0.28f, 0.14f, 0.0f, 0.26f, 0.34f),
        bassBoost = 0.25f,
        virtualizer = 0.28f,
        loudnessBoost = 0.22f
    ),
    CLASSICAL(
        key = "classical",
        label = "古典",
        description = "宽广声场",
        bandGains = listOf(0.20f, 0.04f, -0.08f, 0.20f, 0.38f),
        bassBoost = 0.10f,
        virtualizer = 0.50f,
        loudnessBoost = 0.12f
    ),
    LATE_NIGHT(
        key = "night",
        label = "深夜柔和",
        description = "温润不刺耳",
        bandGains = listOf(0.18f, 0.08f, -0.04f, -0.22f, -0.38f),
        bassBoost = 0.18f,
        virtualizer = 0.22f,
        loudnessBoost = 0.18f
    ),
    CUSTOM(
        key = "custom",
        label = "自定义",
        description = "手动调音",
        bandGains = listOf(0f, 0f, 0f, 0f, 0f),
        bassBoost = 0f,
        virtualizer = 0f,
        loudnessBoost = 0f
    );

    companion object {
        val selectablePresets: List<EqPreset> = listOf(
            FLAT, HIFI, BASS_BOOST, VOCAL, POP, CLASSICAL, LATE_NIGHT
        )

        fun fromKey(key: String?): EqPreset =
            entries.firstOrNull { it.key == key } ?: FLAT
    }
}

data class AudioEffectState(
    val enabled: Boolean = false,
    val available: Boolean = false,
    val preset: EqPreset = EqPreset.FLAT,
    /** Normalized gains in -1.0f..1.0f for each displayed band. */
    val bandLevels: List<Float> = listOf(0f, 0f, 0f, 0f, 0f),
    val bandLabels: List<String> = listOf("60Hz", "230Hz", "910Hz", "3.6kHz", "14kHz"),
    val bassBoost: Float = 0f,
    val virtualizer: Float = 0f,
    val loudnessBoost: Float = 0f
)

@Serializable
data class SavedImportedTrack(
    val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val folderName: String,
    val uriString: String,
    val durationMs: Long = 0L
)

object AudioParsers {
    private val lrcTimeTagRegex = Regex("""\[(\d{1,2}):(\d{2})(?:[.:](\d{1,3}))?]""")
    private val lrcOffsetRegex = Regex("""^\[offset:\s*([+-]?\d+)\s*]$""", RegexOption.IGNORE_CASE)

    /**
     * Decodes raw lyric file bytes handling UTF-8 BOM, UTF-16 LE/BE BOM, strict UTF-8,
     * and GB18030/GBK fallback for Chinese `.lrc` files downloaded from desktop/local players.
     */
    fun decodeLyricsBytes(bytes: ByteArray): String {
        if (bytes.isEmpty()) return ""
        return when {
            bytes.size >= 3 &&
                bytes[0] == 0xEF.toByte() &&
                bytes[1] == 0xBB.toByte() &&
                bytes[2] == 0xBF.toByte() ->
                String(bytes, 3, bytes.size - 3, Charsets.UTF_8)

            bytes.size >= 2 &&
                bytes[0] == 0xFF.toByte() &&
                bytes[1] == 0xFE.toByte() ->
                String(bytes, 2, bytes.size - 2, Charsets.UTF_16LE)

            bytes.size >= 2 &&
                bytes[0] == 0xFE.toByte() &&
                bytes[1] == 0xFF.toByte() ->
                String(bytes, 2, bytes.size - 2, Charsets.UTF_16BE)

            else -> {
                try {
                    Charsets.UTF_8.newDecoder()
                        .onMalformedInput(java.nio.charset.CodingErrorAction.REPORT)
                        .onUnmappableCharacter(java.nio.charset.CodingErrorAction.REPORT)
                        .decode(java.nio.ByteBuffer.wrap(bytes))
                        .toString()
                } catch (_: Exception) {
                    runCatching {
                        String(bytes, java.nio.charset.Charset.forName("GB18030"))
                    }.getOrElse {
                        String(bytes, Charsets.UTF_8)
                    }
                }
            }
        }
    }

    /**
     * Parses standard LRC lyrics (including multi-timestamp lines like `[00:12.30][01:05.00]Hello`,
     * UTF-8 BOM, and `[offset:+/-ms]` metadata tags).
     */
    fun parseLrcLyrics(raw: String): List<LrcLine> {
        val cleaned = raw.removePrefix("\uFEFF")
        if (cleaned.isBlank()) return emptyList()
        var offsetMs = 0L
        val temp = mutableListOf<LrcLine>()
        cleaned.lineSequence().forEach { line ->
            val trimmed = line.trim().removePrefix("\uFEFF")
            if (trimmed.isEmpty()) return@forEach
            lrcOffsetRegex.matchEntire(trimmed)?.let { m ->
                offsetMs = m.groupValues[1].toLongOrNull() ?: 0L
                return@forEach
            }
            val matches = lrcTimeTagRegex.findAll(trimmed).toList()
            if (matches.isEmpty()) {
                return@forEach
            }
            val lyricText = trimmed.replace(lrcTimeTagRegex, "").trim()
            if (lyricText.isBlank()) return@forEach
            matches.forEach { m ->
                val min = m.groupValues[1].toLongOrNull() ?: return@forEach
                val sec = m.groupValues[2].toLongOrNull() ?: return@forEach
                val fracRaw = m.groupValues[3]
                val fracMs = when (fracRaw.length) {
                    0 -> 0L
                    1 -> (fracRaw.toLongOrNull() ?: 0L) * 100L
                    2 -> (fracRaw.toLongOrNull() ?: 0L) * 10L
                    else -> fracRaw.take(3).toLongOrNull() ?: 0L
                }
                temp.add(LrcLine(timeMs = min * 60_000L + sec * 1_000L + fracMs, text = lyricText))
            }
        }
        val adjusted = if (offsetMs != 0L) {
            temp.map { it.copy(timeMs = (it.timeMs - offsetMs).coerceAtLeast(0L)) }
        } else {
            temp
        }
        return adjusted.sortedBy { it.timeMs }
    }

    /**
     * Returns index of the active LRC lyric line for the given playback position, or -1 if before first line.
     */
    fun findActiveLyricIndex(lines: List<LrcLine>, positionMs: Long): Int {
        if (lines.isEmpty()) return -1
        var low = 0
        var high = lines.lastIndex
        var ans = -1
        while (low <= high) {
            val mid = (low + high) ushr 1
            if (lines[mid].timeMs <= positionMs + 120L) {
                ans = mid
                low = mid + 1
            } else {
                high = mid - 1
            }
        }
        return ans
    }

    fun formatAudioFormatLabel(
        mimeType: String?,
        bitrateBps: Int,
        sampleRateHz: Int,
        channelCount: Int,
        isLive: Boolean
    ): String {
        val codec = when {
            mimeType == null -> ""
            mimeType.contains("flac", true) -> "FLAC"
            mimeType.contains("opus", true) -> "OPUS"
            mimeType.contains("vorbis", true) -> "OGG"
            mimeType.contains("mpeg", true) || mimeType.contains("mp3", true) -> "MP3"
            mimeType.contains("mp4a", true) || mimeType.contains("aac", true) -> "AAC"
            mimeType.contains("alac", true) -> "ALAC"
            mimeType.contains("wav", true) || mimeType.contains("raw", true) -> "PCM"
            else -> mimeType.substringAfter('/').uppercase().take(6)
        }
        val parts = mutableListOf<String>()
        if (codec.isNotBlank()) parts.add(codec)
        if (bitrateBps > 0) {
            val kbps = (bitrateBps / 1000f).roundToInt()
            if (kbps in 16..5000) parts.add("${kbps}k")
        }
        if (sampleRateHz >= 8000) {
            val khz = if (sampleRateHz % 1000 == 0) {
                "${sampleRateHz / 1000}kHz"
            } else {
                String.format("%.1fkHz", sampleRateHz / 1000f)
            }
            parts.add(khz)
        }
        if (channelCount > 2) {
            parts.add("${channelCount}ch")
        }
        if (isLive) parts.add("LIVE")
        return parts.joinToString(" · ")
    }
}

object AudioLibraryPrefs {
    private const val PREF_NAME = "lighttoolbox_audio_library"
    private const val KEY_LIKED_IDS = "liked_track_ids"
    private const val KEY_RECENT_IDS = "recent_track_ids"
    private const val KEY_IMPORTED_TRACKS = "imported_tracks_json"
    private const val KEY_EQ_ENABLED = "eq_enabled"
    private const val KEY_EQ_PRESET = "eq_preset"
    private const val KEY_EQ_BANDS = "eq_bands"
    private const val KEY_BASS_BOOST = "eq_bass_boost"
    private const val KEY_VIRTUALIZER = "eq_virtualizer"
    private const val KEY_LOUDNESS_BOOST = "eq_loudness_boost"
    private const val KEY_LYRICS_PREFIX = "lrc_"

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    fun loadLikedIds(context: Context): Set<String> =
        prefs(context).getStringSet(KEY_LIKED_IDS, emptySet())?.toSet().orEmpty()

    fun toggleLiked(context: Context, trackId: String): Set<String> {
        val current = loadLikedIds(context).toMutableSet()
        if (!current.add(trackId)) current.remove(trackId)
        prefs(context).edit().putStringSet(KEY_LIKED_IDS, current).apply()
        return current
    }

    fun loadRecentIds(context: Context): List<String> {
        val raw = prefs(context).getString(KEY_RECENT_IDS, "").orEmpty()
        if (raw.isBlank()) return emptyList()
        return raw.split('\n').filter { it.isNotBlank() }
    }

    fun recordRecent(context: Context, trackId: String): List<String> {
        val updated = (listOf(trackId) + loadRecentIds(context).filterNot { it == trackId }).take(30)
        prefs(context).edit().putString(KEY_RECENT_IDS, updated.joinToString("\n")).apply()
        return updated
    }

    fun loadImportedTracks(context: Context): List<SavedImportedTrack> {
        val raw = prefs(context).getString(KEY_IMPORTED_TRACKS, null) ?: return emptyList()
        return runCatching {
            json.decodeFromString(ListSerializer(SavedImportedTrack.serializer()), raw)
        }.getOrDefault(emptyList())
    }

    fun saveImportedTracks(context: Context, tracks: List<SavedImportedTrack>) {
        val encoded = runCatching {
            json.encodeToString(ListSerializer(SavedImportedTrack.serializer()), tracks.take(200))
        }.getOrNull() ?: return
        prefs(context).edit().putString(KEY_IMPORTED_TRACKS, encoded).apply()
    }

    fun saveCustomLyrics(context: Context, trackId: String, rawLrc: String) {
        prefs(context).edit().putString(KEY_LYRICS_PREFIX + trackId.hashCode(), rawLrc.take(64_000)).apply()
    }

    fun loadCustomLyrics(context: Context, trackId: String): String? =
        prefs(context).getString(KEY_LYRICS_PREFIX + trackId.hashCode(), null)?.takeIf { it.isNotBlank() }

    fun saveEqState(context: Context, state: AudioEffectState) {
        prefs(context).edit()
            .putBoolean(KEY_EQ_ENABLED, state.enabled)
            .putString(KEY_EQ_PRESET, state.preset.key)
            .putString(KEY_EQ_BANDS, state.bandLevels.joinToString(","))
            .putFloat(KEY_BASS_BOOST, state.bassBoost)
            .putFloat(KEY_VIRTUALIZER, state.virtualizer)
            .putFloat(KEY_LOUDNESS_BOOST, state.loudnessBoost)
            .apply()
    }

    fun loadEqState(context: Context): AudioEffectState {
        val p = prefs(context)
        val preset = EqPreset.fromKey(p.getString(KEY_EQ_PRESET, EqPreset.FLAT.key))
        val bandsRaw = p.getString(KEY_EQ_BANDS, null)
        val bands = bandsRaw?.split(',')?.mapNotNull { it.toFloatOrNull() }
            ?.takeIf { it.isNotEmpty() } ?: preset.bandGains
        return AudioEffectState(
            enabled = p.getBoolean(KEY_EQ_ENABLED, false),
            preset = preset,
            bandLevels = bands,
            bassBoost = p.getFloat(KEY_BASS_BOOST, preset.bassBoost),
            virtualizer = p.getFloat(KEY_VIRTUALIZER, preset.virtualizer),
            loudnessBoost = p.getFloat(KEY_LOUDNESS_BOOST, preset.loudnessBoost)
        )
    }
}
