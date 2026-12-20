package com.example.audio

import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color as AndroidColor
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.charset.Charset
import kotlin.math.abs

data class ArtworkVisual(
    val bitmap: Bitmap?,
    val primaryArgb: Int,
    val accentArgb: Int
)

/**
 * Loads embedded album artwork from local audio URIs on IO threads, extracts a lush
 * Apple Music-style ambient color palette, and caches results in memory with zero external deps.
 */
object LocalArtworkCache {
    private val bitmapCache = object : LruCache<String, Bitmap>(16 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int =
            (value.byteCount / 1024).coerceAtLeast(1)
    }
    private val paletteCache = LruCache<String, Pair<Int, Int>>(80)

    private val fallbackPalettes = listOf(
        0xFF3A4F9A.toInt() to 0xFF7B61FF.toInt(),
        0xFF1F6E7A.toInt() to 0xFF32C5B8.toInt(),
        0xFF7A2F5E.toInt() to 0xFFFF6B9D.toInt(),
        0xFF8C4A27.toInt() to 0xFFFF9F43.toInt(),
        0xFF2B5876.toInt() to 0xFF4E4376.toInt(),
        0xFF1A6B4F.toInt() to 0xFF38C98F.toInt(),
        0xFF5C3A8C.toInt() to 0xFFB06AB3.toInt()
    )

    fun paletteForSeed(seed: String): Pair<Int, Int> {
        paletteCache.get(seed)?.let { return it }
        val idx = abs(seed.hashCode()) % fallbackPalettes.size
        return fallbackPalettes[idx]
    }

    fun getCachedBitmap(uriString: String): Bitmap? = bitmapCache.get(uriString)

    suspend fun loadVisual(context: Context, uriString: String, fallbackSeed: String): ArtworkVisual =
        withContext(Dispatchers.IO) {
            val isLocal = uriString.startsWith("content://", true) || uriString.startsWith("file://", true)
            if (!isLocal) {
                val (p, a) = paletteForSeed(fallbackSeed)
                return@withContext ArtworkVisual(null, p, a)
            }
            bitmapCache.get(uriString)?.let { cached ->
                val (p, a) = paletteCache.get(uriString) ?: extractAmbientColors(cached, fallbackSeed)
                    .also { paletteCache.put(uriString, it) }
                return@withContext ArtworkVisual(cached, p, a)
            }
            val loaded = runCatching {
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(context.applicationContext, Uri.parse(uriString))
                    val raw = retriever.embeddedPicture ?: return@runCatching null
                    decodeScaled(raw, 480)
                } finally {
                    runCatching { retriever.release() }
                }
            }.getOrNull()

            if (loaded != null) {
                bitmapCache.put(uriString, loaded)
                val colors = extractAmbientColors(loaded, fallbackSeed)
                paletteCache.put(uriString, colors)
                ArtworkVisual(loaded, colors.first, colors.second)
            } else {
                val (p, a) = paletteForSeed(fallbackSeed)
                ArtworkVisual(null, p, a)
            }
        }

    suspend fun loadEmbeddedLyrics(
        context: Context,
        uriString: String,
        trackTitle: String = "",
        trackSubtitle: String = ""
    ): String? = withContext(Dispatchers.IO) {
        if (!uriString.startsWith("content://", true) && !uriString.startsWith("file://", true)) {
            return@withContext null
        }
        val parsedUri = runCatching { Uri.parse(uriString) }.getOrNull() ?: return@withContext null
        val candidateStems = linkedSetOf<String>()
        var dataPath: String? = null
        var displayName: String? = null
        var relativePath: String? = null

        if (uriString.startsWith("file://", true)) {
            dataPath = parsedUri.path
            displayName = dataPath?.substringAfterLast('/')
        } else {
            val proj = buildList {
                add(MediaStore.MediaColumns.DISPLAY_NAME)
                add(MediaStore.Audio.Media.DATA)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    add(MediaStore.MediaColumns.RELATIVE_PATH)
                }
            }.toTypedArray()
            runCatching {
                context.contentResolver.query(parsedUri, proj, null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIdx = cursor.getColumnIndex(MediaStore.MediaColumns.DISPLAY_NAME)
                        if (nameIdx >= 0) displayName = cursor.getString(nameIdx)
                        val dataIdx = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
                        if (dataIdx >= 0) dataPath = cursor.getString(dataIdx)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            val relIdx = cursor.getColumnIndex(MediaStore.MediaColumns.RELATIVE_PATH)
                            if (relIdx >= 0) relativePath = cursor.getString(relIdx)
                        }
                    }
                }
            }
            if (displayName.isNullOrBlank()) {
                runCatching {
                    context.contentResolver.query(
                        parsedUri,
                        arrayOf(OpenableColumns.DISPLAY_NAME),
                        null,
                        null,
                        null
                    )?.use { cursor ->
                        if (cursor.moveToFirst()) {
                            displayName = cursor.getString(0)
                        }
                    }
                }
            }
        }

        val fileStem = displayName
            ?.substringBeforeLast('.')
            ?.trim()
            ?.takeIf { it.isNotBlank() }
        val dataStem = dataPath
            ?.substringAfterLast('/')
            ?.substringBeforeLast('.')
            ?.trim()
            ?.takeIf { it.isNotBlank() }
        if (fileStem != null) candidateStems.add(fileStem)
        if (dataStem != null) candidateStems.add(dataStem)

        val cleanTitle = trackTitle.trim().takeIf { it.isNotBlank() }
        val cleanArtist = trackSubtitle.substringBefore(" · ").trim().takeIf {
            it.isNotBlank() && it != "未知歌手" && it != "本地导入"
        }
        if (cleanTitle != null && cleanArtist != null) {
            candidateStems.add("$cleanTitle - $cleanArtist")
            candidateStems.add("$cleanArtist - $cleanTitle")
            candidateStems.add("$cleanTitle-$cleanArtist")
            candidateStems.add("$cleanArtist-$cleanTitle")
        }
        if (cleanTitle != null) {
            candidateStems.add(cleanTitle)
        }

        // 1. Direct sibling file check from MediaStore DATA path or file:// URI
        val parentDir = dataPath?.let { File(it).parentFile }
        if (parentDir != null) {
            findValidSidecarLrcInDir(parentDir, candidateStems)?.let { return@withContext it }
        }

        // 2. Relative path on primary external storage (Android 10+ fallback)
        if (!relativePath.isNullOrBlank()) {
            val dir = File(Environment.getExternalStorageDirectory(), relativePath!!)
            findValidSidecarLrcInDir(dir, candidateStems)?.let { return@withContext it }
        }

        // 3. Scoped-storage MediaStore.Files lookup (exact folder first, then anywhere)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            findValidLrcViaMediaStore(context, candidateStems, relativePath)?.let { return@withContext it }
        }
        findValidLrcViaMediaStore(context, candidateStems, null)?.let { return@withContext it }

        // 4. Embedded ID3v2 USLT lyrics tag fallback inside the audio file itself
        readEmbeddedId3Lyrics(context, parsedUri)?.let { return@withContext it }

        null
    }

    private fun findValidSidecarLrcInDir(dir: File, candidateStems: Set<String>): String? {
        if (!dir.exists() || !dir.isDirectory) return null
        val exts = listOf("lrc", "LRC", "txt")
        for (stem in candidateStems) {
            for (ext in exts) {
                val f = File(dir, "$stem.$ext")
                if (f.exists() && f.isFile && f.canRead() && f.length() in 1..256_000L) {
                    val decoded = runCatching { AudioParsers.decodeLyricsBytes(f.readBytes()) }.getOrNull()
                    if (!decoded.isNullOrBlank() && AudioParsers.parseLrcLyrics(decoded).isNotEmpty()) {
                        return decoded
                    }
                }
            }
        }
        // Case-insensitive directory scan fallback
        val normalizedTargets = candidateStems.map { normalizeLyricStem(it) }.filter { it.isNotEmpty() }.toSet()
        val files = runCatching { dir.listFiles() }.getOrNull().orEmpty()
        for (f in files) {
            if (!f.isFile || !f.canRead() || f.length() !in 1..256_000L) continue
            if (!f.extension.equals("lrc", ignoreCase = true)) continue
            val normName = normalizeLyricStem(f.nameWithoutExtension)
            if (normName in normalizedTargets) {
                val decoded = runCatching { AudioParsers.decodeLyricsBytes(f.readBytes()) }.getOrNull()
                if (!decoded.isNullOrBlank() && AudioParsers.parseLrcLyrics(decoded).isNotEmpty()) {
                    return decoded
                }
            }
        }
        return null
    }

    private fun findValidLrcViaMediaStore(
        context: Context,
        candidateStems: Set<String>,
        relativePath: String?
    ): String? {
        val filesUri = MediaStore.Files.getContentUri("external")
        val projection = arrayOf(MediaStore.Files.FileColumns._ID, MediaStore.MediaColumns.DISPLAY_NAME)
        val hasRel = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && !relativePath.isNullOrBlank()

        for (stem in candidateStems) {
            val lrcName = "$stem.lrc"
            val selection = if (hasRel) {
                "${MediaStore.MediaColumns.DISPLAY_NAME} = ? AND ${MediaStore.MediaColumns.RELATIVE_PATH} = ?"
            } else {
                "${MediaStore.MediaColumns.DISPLAY_NAME} = ?"
            }
            val args = if (hasRel) arrayOf(lrcName, relativePath!!) else arrayOf(lrcName)
            val found = queryAndDecodeFirstValidLrc(context, filesUri, projection, selection, args)
            if (found != null) return found
        }

        // Relaxed LIKE lookup for the primary stem when filename casing/suffix differs slightly
        val primaryStem = candidateStems.firstOrNull()?.takeIf { it.length >= 3 } ?: return null
        val escaped = primaryStem.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_")
        val selection = if (hasRel) {
            "${MediaStore.MediaColumns.DISPLAY_NAME} LIKE ? ESCAPE '\\' AND ${MediaStore.MediaColumns.RELATIVE_PATH} = ?"
        } else {
            "${MediaStore.MediaColumns.DISPLAY_NAME} LIKE ? ESCAPE '\\'"
        }
        val args = if (hasRel) arrayOf("%$escaped%.lrc", relativePath!!) else arrayOf("%$escaped%.lrc")
        return queryAndDecodeFirstValidLrc(context, filesUri, projection, selection, args)
    }

    private fun queryAndDecodeFirstValidLrc(
        context: Context,
        filesUri: Uri,
        projection: Array<String>,
        selection: String,
        selectionArgs: Array<String>
    ): String? {
        return runCatching {
            context.contentResolver.query(filesUri, projection, selection, selectionArgs, null)?.use { cursor ->
                val idIdx = cursor.getColumnIndex(MediaStore.Files.FileColumns._ID)
                if (idIdx < 0) return@use null
                var checked = 0
                while (cursor.moveToNext() && checked < 6) {
                    checked++
                    val id = cursor.getLong(idIdx)
                    val uri = ContentUris.withAppendedId(filesUri, id)
                    val text = readTextFromUriBlocking(context, uri)
                    if (!text.isNullOrBlank() && AudioParsers.parseLrcLyrics(text).isNotEmpty()) {
                        return@use text
                    }
                }
                null
            }
        }.getOrNull()
    }

    private fun normalizeLyricStem(raw: String): String =
        raw.lowercase()
            .replace(Regex("""[\s_\-·.,，。'"()（）\[\]【】]+"""), "")

    /**
     * Minimal zero-dep ID3v2.3/v2.4 USLT frame reader for MP3 files with embedded LRC lyrics.
     */
    private fun readEmbeddedId3Lyrics(context: Context, uri: Uri): String? {
        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val header = ByteArray(10)
                if (stream.read(header) < 10) return@use null
                if (header[0] != 'I'.code.toByte() || header[1] != 'D'.code.toByte() || header[2] != '3'.code.toByte()) {
                    return@use null
                }
                val version = header[3].toInt() and 0xFF
                if (version != 3 && version != 4) return@use null
                val tagSize = ((header[6].toInt() and 0x7F) shl 21) or
                    ((header[7].toInt() and 0x7F) shl 14) or
                    ((header[8].toInt() and 0x7F) shl 7) or
                    (header[9].toInt() and 0x7F)
                val toRead = tagSize.coerceAtMost(512 * 1024)
                if (toRead <= 10) return@use null
                val buf = ByteArray(toRead)
                var offset = 0
                while (offset < toRead) {
                    val n = stream.read(buf, offset, toRead - offset)
                    if (n <= 0) break
                    offset += n
                }
                var pos = 0
                while (pos + 10 <= offset) {
                    val id = String(buf, pos, 4, Charsets.ISO_8859_1)
                    if (buf[pos] == 0.toByte()) break
                    val frameSize = if (version == 4) {
                        ((buf[pos + 4].toInt() and 0x7F) shl 21) or
                            ((buf[pos + 5].toInt() and 0x7F) shl 14) or
                            ((buf[pos + 6].toInt() and 0x7F) shl 7) or
                            (buf[pos + 7].toInt() and 0x7F)
                    } else {
                        ((buf[pos + 4].toInt() and 0xFF) shl 24) or
                            ((buf[pos + 5].toInt() and 0xFF) shl 16) or
                            ((buf[pos + 6].toInt() and 0xFF) shl 8) or
                            (buf[pos + 7].toInt() and 0xFF)
                    }
                    if (frameSize <= 0 || pos + 10 + frameSize > offset) break
                    if (id == "USLT" && frameSize > 5) {
                        val fStart = pos + 10
                        val fEnd = fStart + frameSize
                        val enc = buf[fStart].toInt() and 0xFF
                        var textStart = fStart + 4 // encoding(1) + lang(3)
                        when (enc) {
                            1, 2 -> {
                                // UTF-16 null-terminated description (2 zero bytes)
                                while (textStart + 1 < fEnd && !(buf[textStart] == 0.toByte() && buf[textStart + 1] == 0.toByte())) {
                                    textStart += 2
                                }
                                textStart += 2
                            }
                            else -> {
                                while (textStart < fEnd && buf[textStart] != 0.toByte()) textStart++
                                textStart += 1
                            }
                        }
                        if (textStart < fEnd) {
                            val payload = buf.copyOfRange(textStart, fEnd)
                            val decoded = when (enc) {
                                1 -> String(payload, Charsets.UTF_16)
                                2 -> String(payload, Charsets.UTF_16BE)
                                3 -> String(payload, Charsets.UTF_8)
                                else -> runCatching { String(payload, Charset.forName("GB18030")) }
                                    .getOrElse { AudioParsers.decodeLyricsBytes(payload) }
                            }
                            if (AudioParsers.parseLrcLyrics(decoded).isNotEmpty()) {
                                return@use decoded
                            }
                        }
                    }
                    pos += 10 + frameSize
                }
                null
            }
        }.getOrNull()
    }

    suspend fun readTextFromUri(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        readTextFromUriBlocking(context, uri)
    }

    private fun readTextFromUriBlocking(context: Context, uri: Uri): String? = runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            val maxBytes = 256 * 1024
            val bytes = stream.readBytes()
            val clipped = if (bytes.size > maxBytes) bytes.copyOf(maxBytes) else bytes
            AudioParsers.decodeLyricsBytes(clipped)
        }
    }.getOrNull()

    private fun decodeScaled(bytes: ByteArray, targetPx: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        var sample = 1
        val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
        while (maxDim / (sample * 2) >= targetPx) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
    }

    private fun extractAmbientColors(bitmap: Bitmap, fallbackSeed: String): Pair<Int, Int> {
        return runCatching {
            val scaled = Bitmap.createScaledBitmap(bitmap, 16, 16, true)
            val hsv = FloatArray(3)
            var bestPrimary = 0
            var bestPrimaryScore = -1f
            var bestAccent = 0
            var bestAccentScore = -1f
            var tr = 0L
            var tg = 0L
            var tb = 0L
            var count = 0

            for (y in 0 until scaled.height) {
                for (x in 0 until scaled.width) {
                    val px = scaled.getPixel(x, y)
                    tr += AndroidColor.red(px)
                    tg += AndroidColor.green(px)
                    tb += AndroidColor.blue(px)
                    count++
                    AndroidColor.colorToHSV(px, hsv)
                    val sat = hsv[1]
                    val valB = hsv[2]
                    if (valB > 0.18f && valB < 0.96f) {
                        val primaryScore = sat * 1.6f + (1f - abs(valB - 0.52f))
                        if (primaryScore > bestPrimaryScore) {
                            bestPrimaryScore = primaryScore
                            bestPrimary = px
                        }
                        val accentScore = sat * 1.8f + valB * 0.9f
                        if (accentScore > bestAccentScore && abs(hsv[0] - hueOf(bestPrimary)) > 18f) {
                            bestAccentScore = accentScore
                            bestAccent = px
                        }
                    }
                }
            }
            if (scaled != bitmap) scaled.recycle()

            val avgColor = if (count > 0) {
                AndroidColor.rgb((tr / count).toInt(), (tg / count).toInt(), (tb / count).toInt())
            } else {
                paletteForSeed(fallbackSeed).first
            }
            val primary = darkenForAmbient(if (bestPrimary != 0) bestPrimary else avgColor, 0.72f)
            val accent = brightenForAccent(if (bestAccent != 0) bestAccent else primary)
            primary to accent
        }.getOrElse { paletteForSeed(fallbackSeed) }
    }

    private fun hueOf(color: Int): Float {
        val hsv = FloatArray(3)
        AndroidColor.colorToHSV(color, hsv)
        return hsv[0]
    }

    private fun darkenForAmbient(color: Int, factor: Float): Int {
        val hsv = FloatArray(3)
        AndroidColor.colorToHSV(color, hsv)
        hsv[1] = (hsv[1] * 1.15f).coerceIn(0.28f, 0.85f)
        hsv[2] = (hsv[2] * factor).coerceIn(0.18f, 0.58f)
        return AndroidColor.HSVToColor(hsv)
    }

    private fun brightenForAccent(color: Int): Int {
        val hsv = FloatArray(3)
        AndroidColor.colorToHSV(color, hsv)
        hsv[1] = (hsv[1] * 1.1f).coerceIn(0.35f, 0.9f)
        hsv[2] = hsv[2].coerceIn(0.55f, 0.92f)
        return AndroidColor.HSVToColor(hsv)
    }
}
