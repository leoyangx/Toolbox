package com.example.ui.screens.tools.online

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Podcasts
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.audio.AudioLibraryPrefs
import com.example.audio.LocalArtworkCache
import com.example.audio.SavedImportedTrack
import com.example.network.OnlineAudioParsers
import com.example.network.RadioStationItem
import com.example.service.AudioQueueItem
import com.example.service.BackgroundMediaController
import com.example.service.BackgroundMediaUiState
import com.example.ui.components.EqualizerBarsMini
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class LocalAudioTrack(
    val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val folderName: String,
    val uriString: String,
    val durationMs: Long,
    val isManualImport: Boolean = false
)

private enum class LocalTrackSort(val label: String) {
    TITLE("按歌名"),
    ARTIST("按歌手"),
    DURATION("按时长")
}

private fun requiredAudioPermission(): String =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

private suspend fun scanDeviceAudio(context: Context): List<LocalAudioTrack> =
    withContext(Dispatchers.IO) {
        val result = mutableListOf<LocalAudioTrack>()
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }
        val projection = buildList {
            add(MediaStore.Audio.Media._ID)
            add(MediaStore.Audio.Media.TITLE)
            add(MediaStore.Audio.Media.ARTIST)
            add(MediaStore.Audio.Media.ALBUM)
            add(MediaStore.Audio.Media.DURATION)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.Audio.Media.RELATIVE_PATH)
            } else {
                add(MediaStore.Audio.Media.DATA)
            }
        }.toTypedArray()

        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} >= 10000"
        val sortOrder = "${MediaStore.Audio.Media.TITLE} ASC"

        runCatching {
            context.contentResolver.query(collection, projection, selection, null, sortOrder)?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val durCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val pathCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    cursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)
                } else {
                    cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
                }

                while (cursor.moveToNext()) {
                    val mediaId = cursor.getLong(idCol)
                    val title = cursor.getString(titleCol).orEmpty().ifBlank { "未知曲目" }
                    val rawArtist = cursor.getString(artistCol).orEmpty()
                    val artist = if (rawArtist.isBlank() || rawArtist == "<unknown>") "未知歌手" else rawArtist
                    val rawAlbum = cursor.getString(albumCol).orEmpty()
                    val album = if (rawAlbum.isBlank() || rawAlbum == "<unknown>") "我的专辑" else rawAlbum
                    val durMs = cursor.getLong(durCol).coerceAtLeast(0L)
                    val rawPath = if (pathCol >= 0) cursor.getString(pathCol).orEmpty() else ""
                    val folder = rawPath
                        .trim('/')
                        .substringBeforeLast('/', missingDelimiterValue = rawPath.trim('/'))
                        .substringAfterLast('/')
                        .ifBlank { "Music" }
                    val contentUri = ContentUris.withAppendedId(collection, mediaId)
                    result.add(
                        LocalAudioTrack(
                            id = "local_$mediaId",
                            title = title,
                            artist = artist,
                            album = album,
                            folderName = folder,
                            uriString = contentUri.toString(),
                            durationMs = durMs
                        )
                    )
                    if (result.size >= 500) break
                }
            }
        }
        result
    }

private fun resolveDisplayName(context: Context, uri: Uri): String {
    return runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    }.getOrNull()?.substringBeforeLast('.')?.takeIf { it.isNotBlank() } ?: "已选音频文件"
}

private fun LocalAudioTrack.toQueueItem(): AudioQueueItem = AudioQueueItem(
    id = id,
    title = title,
    subtitle = "$artist · $album",
    streamUrl = uriString,
    sourceLabel = "曲库播放",
    isLive = false,
    durationHintMs = durationMs
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun LocalMusicTab(
    mediaState: BackgroundMediaUiState,
    favoriteStations: List<RadioStationItem> = emptyList(),
    podcastCount: Int = 0,
    onOpenTab: (Int) -> Unit = {},
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val perm = remember { requiredAudioPermission() }

    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED
        )
    }
    var tracks by remember { mutableStateOf<List<LocalAudioTrack>>(emptyList()) }
    var pickedTracks by remember {
        mutableStateOf(
            AudioLibraryPrefs.loadImportedTracks(context).map { saved ->
                LocalAudioTrack(
                    id = saved.id,
                    title = saved.title,
                    artist = saved.artist,
                    album = saved.album,
                    folderName = saved.folderName,
                    uriString = saved.uriString,
                    durationMs = saved.durationMs,
                    isManualImport = true
                )
            }
        )
    }
    var isScanning by remember { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedFilter by rememberSaveable { mutableStateOf("全部") }
    var sortMode by rememberSaveable { mutableStateOf(LocalTrackSort.TITLE) }

    fun persistPicked(list: List<LocalAudioTrack>) {
        pickedTracks = list
        AudioLibraryPrefs.saveImportedTracks(
            context,
            list.map {
                SavedImportedTrack(
                    id = it.id,
                    title = it.title,
                    artist = it.artist,
                    album = it.album,
                    folderName = it.folderName,
                    uriString = it.uriString,
                    durationMs = it.durationMs
                )
            }
        )
    }

    fun scanNow() {
        scope.launch {
            isScanning = true
            tracks = scanDeviceAudio(context)
            isScanning = false
            if (tracks.isEmpty()) {
                onShowMessage("未扫描到本地音乐文件，可点击「导入音频」手动添加")
            }
        }
    }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
        if (granted) {
            scanNow()
        } else {
            onShowMessage("未授予音频权限，仍可通过「导入音频」免权限永久播放")
        }
    }

    val docPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            val imported = uris.mapIndexed { idx, uri ->
                runCatching {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                }
                LocalAudioTrack(
                    id = "picked_${uri.toString().hashCode()}_$idx",
                    title = resolveDisplayName(context, uri),
                    artist = "已导入曲目",
                    album = "个人收藏",
                    folderName = "导入曲目",
                    uriString = uri.toString(),
                    durationMs = 0L,
                    isManualImport = true
                )
            }
            persistPicked((imported + pickedTracks).distinctBy { it.uriString })
            BackgroundMediaController.playQueue(context, imported.map { it.toQueueItem() }, 0, onShowMessage)
            onShowMessage("已添加 ${imported.size} 首至我的曲库")
        }
    }

    LaunchedEffect(hasPermission) {
        if (hasPermission && tracks.isEmpty()) {
            scanNow()
        }
    }

    val allTracks by remember(tracks, pickedTracks) {
        derivedStateOf { (pickedTracks + tracks).distinctBy { it.uriString } }
    }
    val likedCount by remember(allTracks, mediaState.likedIds) {
        derivedStateOf { allTracks.count { it.id in mediaState.likedIds } }
    }
    val folders by remember(allTracks) {
        derivedStateOf { allTracks.map { it.folderName }.distinct().take(10) }
    }
    val filteredTracks by remember(allTracks, searchQuery, selectedFilter, sortMode, mediaState.likedIds, mediaState.recentIds) {
        derivedStateOf {
            val q = searchQuery.trim().lowercase()
            val base = when (selectedFilter) {
                "我喜欢" -> allTracks.filter { it.id in mediaState.likedIds }
                "最近播放" -> {
                    val map = allTracks.associateBy { it.id }
                    mediaState.recentIds.mapNotNull { map[it] }
                }
                "全部" -> allTracks
                else -> allTracks.filter { it.folderName == selectedFilter }
            }
            val searched = if (q.isEmpty()) base else base.filter { tr ->
                tr.title.lowercase().contains(q) ||
                    tr.artist.lowercase().contains(q) ||
                    tr.album.lowercase().contains(q)
            }
            when {
                selectedFilter == "最近播放" -> searched
                sortMode == LocalTrackSort.TITLE -> searched.sortedBy { it.title.lowercase() }
                sortMode == LocalTrackSort.ARTIST -> searched.sortedBy { it.artist.lowercase() }
                else -> searched.sortedByDescending { it.durationMs }
            }
        }
    }

    fun playList(list: List<LocalAudioTrack>, startIndex: Int, shuffleFirst: Boolean = false) {
        if (list.isEmpty()) return
        val queue = list.map { it.toQueueItem() }
        if (shuffleFirst) {
            if (!BackgroundMediaController.state.value.isShuffle) {
                BackgroundMediaController.toggleShuffle()
            }
            BackgroundMediaController.playQueue(context, queue, list.indices.random(), onShowMessage)
        } else {
            BackgroundMediaController.playQueue(context, queue, startIndex, onShowMessage)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 720.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Unified Now-Playing / Ambient Mood Hero
        if (mediaState.hasActiveMedia) {
            item {
                val pColor = Color(mediaState.primaryColorArgb)
                val aColor = Color(mediaState.accentColorArgb)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            BackgroundMediaController.togglePlayPause(context)
                        },
                    shape = RoundedCornerShape(24.dp),
                    color = pColor
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(pColor, aColor.copy(alpha = 0.85f), Color(0xFF191C2B))
                                )
                            )
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            EqualizerBarsMini(
                                active = mediaState.isPlaying,
                                color = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (mediaState.isLive) "正在收听 · 直播氛围" else "正在播放",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.78f)
                            )
                            Text(
                                text = mediaState.title,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = mediaState.subtitle.ifBlank { "轻点暂停或继续" },
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.72f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color.White,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (mediaState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (mediaState.isPlaying) "暂停" else "播放",
                                    tint = Color(0xFF121520)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Source-Agnostic 2x2 Quick Discovery Bento Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MusicQuickBentoTile(
                        title = "我喜欢",
                        subtitle = if (likedCount > 0) "$likedCount 首心选" else "点亮红心收藏",
                        icon = Icons.Rounded.Favorite,
                        accent = Color(0xFFE94D77),
                        selected = selectedFilter == "我喜欢",
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            selectedFilter = if (selectedFilter == "我喜欢") "全部" else "我喜欢"
                        },
                        modifier = Modifier.weight(1f)
                    )
                    MusicQuickBentoTile(
                        title = "最近听过",
                        subtitle = if (mediaState.recentIds.isNotEmpty()) "${mediaState.recentIds.size} 条足迹" else "探索好声音",
                        icon = Icons.Rounded.History,
                        accent = Color(0xFF5A67D8),
                        selected = selectedFilter == "最近播放",
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            selectedFilter = if (selectedFilter == "最近播放") "全部" else "最近播放"
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MusicQuickBentoTile(
                        title = "全球电台",
                        subtitle = if (favoriteStations.isNotEmpty()) "${favoriteStations.size} 个常听频道" else "免干扰随心听",
                        icon = Icons.Rounded.Radio,
                        accent = Color(0xFF0F9D8A),
                        selected = false,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onOpenTab(1)
                        },
                        modifier = Modifier.weight(1f)
                    )
                    MusicQuickBentoTile(
                        title = "精选播客",
                        subtitle = if (podcastCount > 0) "已订阅 $podcastCount 档" else "深度故事电波",
                        icon = Icons.Rounded.Podcasts,
                        accent = Color(0xFF8E5AE8),
                        selected = false,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onOpenTab(2)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Quick-Play Favorite Radio Carousel when available
        if (favoriteStations.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "常听频道",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.padding(horizontal = 2.dp)
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        itemsIndexed(favoriteStations, key = { _, st -> "fav_st_${st.id}" }) { idx, st ->
                            val (sp, sa) = remember(st.id) { LocalArtworkCache.paletteForSeed(st.id + st.name) }
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = Color(sp),
                                modifier = Modifier
                                    .width(156.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        val queue = favoriteStations.map { s ->
                                            AudioQueueItem(
                                                id = "radio_${s.id}",
                                                title = s.name,
                                                subtitle = listOfNotNull(s.country.takeIf { it.isNotBlank() }, s.tags.takeIf { it.isNotBlank() }).joinToString(" · ").ifBlank { "全球电台" },
                                                streamUrl = s.streamUrl,
                                                sourceLabel = "电台直播",
                                                isLive = true
                                            )
                                        }
                                        BackgroundMediaController.playQueue(context, queue, idx, onShowMessage)
                                    }
                            ) {
                                Column(
                                    modifier = Modifier
                                        .background(Brush.linearGradient(listOf(Color(sp), Color(sa))))
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Radio,
                                        contentDescription = null,
                                        tint = Color.White.copy(alpha = 0.9f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = st.name,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = st.country.ifBlank { "LIVE" },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.78f),
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Compact, Airy Library Header + Slim Search/Sort Bar
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "我的曲库",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                        ) {
                            Text(
                                text = "${allTracks.size} 首",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(0.dp)
                    ) {
                        if (filteredTracks.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        playList(filteredTracks, 0)
                                    }
                                    .testTag("local_music_play_all")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "播放",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        maxLines = 1
                                    )
                                }
                            }
                            IconButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    playList(filteredTracks, 0, shuffleFirst = true)
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("local_music_shuffle_all")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Shuffle,
                                    contentDescription = "随机播放",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        } else if (!hasPermission) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable { permLauncher.launch(perm) }
                                    .testTag("local_music_scan_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.LibraryMusic,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "扫描",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        IconButton(
                            onClick = { docPicker.launch(arrayOf("audio/*")) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("local_music_pick_files")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FolderOpen,
                                contentDescription = "导入音频",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        if (hasPermission) {
                            IconButton(
                                onClick = { scanNow() },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "刷新曲库",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                if (allTracks.isNotEmpty()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                        border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.30f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .padding(start = 12.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = "搜索歌名、歌手或专辑",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                BasicTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                                        color = MaterialTheme.colorScheme.onSurface
                                    ),
                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("local_music_search_input")
                                )
                            }
                            if (searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { searchQuery = "" },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "清除搜索",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(18.dp)
                                    .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                            )
                            Row(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        val next = when (sortMode) {
                                            LocalTrackSort.TITLE -> LocalTrackSort.ARTIST
                                            LocalTrackSort.ARTIST -> LocalTrackSort.DURATION
                                            LocalTrackSort.DURATION -> LocalTrackSort.TITLE
                                        }
                                        sortMode = next
                                        onShowMessage("已切换为${next.label}排序")
                                    }
                                    .padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Sort,
                                    contentDescription = "切换排序",
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = sortMode.label.removePrefix("按"),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        // Quick Collection & Folder Filter Carousel
        if (allTracks.isNotEmpty()) {
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val quickFilters = listOf("全部", "我喜欢", "最近播放") + folders.filterNot { it in setOf("全部", "我喜欢", "最近播放") }
                    items(quickFilters) { filter ->
                        FilterChip(
                            selected = selectedFilter == filter,
                            onClick = { selectedFilter = filter },
                            leadingIcon = when (filter) {
                                "我喜欢" -> {
                                    { Icon(Icons.Rounded.Favorite, contentDescription = null, modifier = Modifier.size(15.dp)) }
                                }
                                "最近播放" -> {
                                    { Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(15.dp)) }
                                }
                                else -> null
                            },
                            label = { Text(filter) }
                        )
                    }
                }
            }
        }

        if (isScanning) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("正在扫描设备音频文件…", style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        if (!isScanning && filteredTracks.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = when {
                                selectedFilter == "我喜欢" -> "还没有心选曲目，点亮右侧红心即可收藏"
                                selectedFilter == "最近播放" -> "播放过的曲目会自动出现在这里"
                                !hasPermission -> "扫描或添加音频文件，随时离线无损畅听"
                                else -> "未找到匹配的曲目"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (!hasPermission && selectedFilter == "全部") {
                            OutlinedButton(onClick = { docPicker.launch(arrayOf("audio/*")) }) {
                                Text("从文件添加曲目")
                            }
                        }
                    }
                }
            }
        }

        itemsIndexed(filteredTracks, key = { _, it -> it.id }) { idx, tr ->
            val isCurrent = mediaState.activeUtteranceId == tr.id
            val isPlayingThis = isCurrent && (mediaState.isPlaying || mediaState.isBuffering)
            val isLiked = tr.id in mediaState.likedIds
            val durText = OnlineAudioParsers.formatDurationMs(tr.durationMs)
            var menuOpen by remember { mutableStateOf(false) }

            LocalTrackRowCard(
                track = tr,
                isCurrent = isCurrent,
                isPlaying = isPlayingThis,
                isLiked = isLiked,
                durationText = durText,
                onClick = { playList(filteredTracks, idx) },
                onToggleLike = {
                    val nowLiked = BackgroundMediaController.toggleLikeTrack(context, tr.id)
                    onShowMessage(if (nowLiked) "已加入我喜欢" else "已取消喜欢")
                },
                menuOpen = menuOpen,
                onMenuOpenChange = { menuOpen = it },
                onPlayNext = {
                    BackgroundMediaController.playNextInQueue(tr.toQueueItem())
                    onShowMessage("已设为下一首播放：${tr.title}")
                },
                onRemoveImported = if (tr.isManualImport) {
                    {
                        persistPicked(pickedTracks.filterNot { it.id == tr.id })
                        onShowMessage("已从导入列表移除")
                    }
                } else null
            )
        }

        item { Spacer(modifier = Modifier.height(84.dp)) }
    }
}

@Composable
private fun LocalTrackRowCard(
    track: LocalAudioTrack,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isLiked: Boolean,
    durationText: String,
    onClick: () -> Unit,
    onToggleLike: () -> Unit,
    menuOpen: Boolean,
    onMenuOpenChange: (Boolean) -> Unit,
    onPlayNext: () -> Unit,
    onRemoveImported: (() -> Unit)?
) {
    val context = LocalContext.current
    var artBitmap by remember(track.uriString) {
        mutableStateOf<Bitmap?>(LocalArtworkCache.getCachedBitmap(track.uriString))
    }
    val (seedP, seedA) = remember(track.id) { LocalArtworkCache.paletteForSeed(track.id + track.title) }

    LaunchedEffect(track.uriString) {
        if (artBitmap == null) {
            val visual = LocalArtworkCache.loadVisual(context, track.uriString, track.id + track.title)
            artBitmap = visual.bitmap
        }
    }

    val imageBitmap = remember(artBitmap) { artBitmap?.asImageBitmap() }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        color = if (isCurrent) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            width = if (isCurrent) 1.2.dp else 0.6.dp,
            color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 2.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Album Art Thumbnail
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Brush.linearGradient(listOf(Color(seedP), Color(seedA)))),
                contentAlignment = Alignment.Center
            ) {
                if (imageBitmap != null) {
                    Image(
                        bitmap = imageBitmap,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.9f),
                        modifier = Modifier.size(22.dp)
                    )
                }
                if (isCurrent) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.42f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.GraphicEq else Icons.Rounded.Pause,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = if (isCurrent) FontWeight.ExtraBold else FontWeight.SemiBold
                    ),
                    color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                val meta = listOfNotNull(
                    track.artist,
                    track.folderName.takeIf { it.isNotBlank() && it != track.artist },
                    durationText.takeIf { track.durationMs > 0L }
                ).joinToString(" · ")
                Text(
                    text = meta,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(onClick = onToggleLike) {
                Icon(
                    imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = if (isLiked) "取消喜欢" else "喜欢歌曲",
                    tint = if (isLiked) Color(0xFFE94D77) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.size(20.dp)
                )
            }

            Box {
                IconButton(onClick = { onMenuOpenChange(true) }) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "更多操作",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                DropdownMenu(
                    expanded = menuOpen,
                    onDismissRequest = { onMenuOpenChange(false) }
                ) {
                    DropdownMenuItem(
                        text = { Text("下一首播放") },
                        leadingIcon = { Icon(Icons.Rounded.PlaylistPlay, contentDescription = null) },
                        onClick = {
                            onMenuOpenChange(false)
                            onPlayNext()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(if (isLiked) "取消喜欢" else "加入我喜欢") },
                        leadingIcon = {
                            Icon(
                                if (isLiked) Icons.Rounded.FavoriteBorder else Icons.Rounded.Favorite,
                                contentDescription = null
                            )
                        },
                        onClick = {
                            onMenuOpenChange(false)
                            onToggleLike()
                        }
                    )
                    if (onRemoveImported != null) {
                        DropdownMenuItem(
                            text = { Text("移出导入列表") },
                            onClick = {
                                onMenuOpenChange(false)
                                onRemoveImported()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MusicQuickBentoTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = if (selected) accent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (selected) 1.2.dp else 0.8.dp,
            color = if (selected) accent.copy(alpha = 0.7f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(accent.copy(alpha = if (selected) 0.14f else 0.08f), Color.Transparent)
                    )
                )
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
