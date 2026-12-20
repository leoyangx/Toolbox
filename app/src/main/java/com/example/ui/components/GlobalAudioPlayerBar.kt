package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Forward30
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.animation.togetherWith
import com.example.audio.AudioParsers
import com.example.service.AudioRepeatMode
import com.example.service.BackgroundMediaController
import com.example.service.BackgroundMediaUiState
import com.example.service.MediaPlaybackMode
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun MiniAudioPlayerBar(
    state: BackgroundMediaUiState,
    onExpand: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val primaryAmbient by animateColorAsState(
        targetValue = Color(state.primaryColorArgb),
        animationSpec = tween(550),
        label = "mini_primary"
    )
    val accentAmbient by animateColorAsState(
        targetValue = Color(state.accentColorArgb),
        animationSpec = tween(550),
        label = "mini_accent"
    )
    val artBitmap = remember(state.artworkBitmap) { state.artworkBitmap?.asImageBitmap() }
    var dragAccumulator by remember { mutableFloatStateOf(0f) }

    AnimatedVisibility(
        visible = state.hasActiveMedia,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
        modifier = modifier
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp)
                .clip(RoundedCornerShape(20.dp))
                .pointerInput(state.queue.size) {
                    detectHorizontalDragGestures(
                        onDragStart = { dragAccumulator = 0f },
                        onHorizontalDrag = { _, dragAmount -> dragAccumulator += dragAmount },
                        onDragEnd = {
                            if (state.queue.size > 1) {
                                if (dragAccumulator < -110f) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    BackgroundMediaController.skipToNext(context)
                                } else if (dragAccumulator > 110f) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    BackgroundMediaController.skipToPrevious(context)
                                }
                            }
                            dragAccumulator = 0f
                        }
                    )
                }
                .clickable { onExpand() }
                .testTag("mini_audio_player_bar"),
            shape = RoundedCornerShape(20.dp),
            color = primaryAmbient.copy(alpha = 0.94f),
            tonalElevation = 6.dp,
            shadowElevation = 8.dp,
            border = BorderStroke(0.9.dp, accentAmbient.copy(alpha = 0.5f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                primaryAmbient.copy(alpha = 0.96f),
                                Color(0xFF15161F).copy(alpha = 0.92f)
                            )
                        )
                    )
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 10.dp, end = 2.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(
                                    Brush.linearGradient(listOf(primaryAmbient, accentAmbient))
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (artBitmap != null) {
                                Image(
                                    bitmap = artBitmap,
                                    contentDescription = "封面",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                if (state.isBuffering) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(Color.Black.copy(alpha = 0.45f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = Color.White
                                        )
                                    }
                                }
                            } else if (state.isBuffering) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = Color.White
                                )
                            } else {
                                EqualizerBarsMini(
                                    active = state.isPlaying,
                                    color = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (state.isLive) {
                                    LivePulsePill(compact = true)
                                } else if (state.sourceLabel.isNotBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(5.dp),
                                        color = accentAmbient.copy(alpha = 0.35f)
                                    ) {
                                        Text(
                                            text = state.sourceLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = Color.White,
                                            maxLines = 1,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = state.title,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                            }
                            Text(
                                text = when {
                                    state.isBuffering -> "正在缓冲音频流…"
                                    state.sleepTimerRemainingSec != null ->
                                        "${state.subtitle.ifBlank { "后台播放中" }} · 定时 ${BackgroundMediaController.formatDurationMs(state.sleepTimerRemainingSec * 1000L)}"
                                    state.isPaused -> "已暂停"
                                    else -> state.subtitle.ifBlank { "正在播放" }
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.72f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        IconButton(
                            onClick = { BackgroundMediaController.togglePlayPause(context) },
                            modifier = Modifier.testTag("mini_player_toggle_button")
                        ) {
                            Icon(
                                imageVector = when {
                                    state.mode == MediaPlaybackMode.TTS -> Icons.Rounded.Stop
                                    state.isPlaying || state.isBuffering -> Icons.Rounded.Pause
                                    else -> Icons.Rounded.PlayArrow
                                },
                                contentDescription = if (state.isPlaying) "暂停" else "播放",
                                tint = Color.White
                            )
                        }

                        if (state.queue.size > 1) {
                            IconButton(
                                onClick = { BackgroundMediaController.skipToNext(context) },
                                modifier = Modifier.testTag("mini_player_next_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SkipNext,
                                    contentDescription = "下一首",
                                    tint = Color.White.copy(alpha = 0.9f)
                                )
                            }
                        }

                        IconButton(
                            onClick = { BackgroundMediaController.stopAll() },
                            modifier = Modifier.testTag("mini_player_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "停止并关闭播放器",
                                tint = Color.White.copy(alpha = 0.65f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    if (state.canSeek) {
                        val progress = (state.positionMs.toFloat() / state.durationMs.coerceAtLeast(1L).toFloat())
                            .coerceIn(0f, 1f)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.5.dp)
                                .background(Color.White.copy(alpha = 0.14f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(progress)
                                    .height(2.5.dp)
                                    .background(
                                        Brush.horizontalGradient(listOf(accentAmbient, Color.White))
                                    )
                            )
                        }
                    }
                }
            }
        }
    }
}

private enum class UtilityDrawer {
    NONE, SPEED, SLEEP
}

/**
 * Flagship full-screen edge-to-edge audio player overlay with:
 * - Animated aurora + blurred artwork ambient backdrop (no half-sheet popup chrome)
 * - Clean swipe-down to dismiss gesture & proper BackHandler hierarchy
 * - Locked proportional stage layout (Vinyl with live lyric preview / Synced Lyrics / Studio EQ)
 * - Tap-to-expand Full-Screen Immersive Lyrics mode
 * - Floating glass Speed & Sleep Timer popover
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NowPlayingBottomSheet(
    state: BackgroundMediaUiState,
    onDismiss: () -> Unit,
    visible: Boolean = true
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    // 0 = 封面(黑胶), 1 = 歌词, 2 = 音效
    var stageMode by remember { mutableIntStateOf(0) }
    var showFullscreenLyrics by remember { mutableStateOf(false) }
    var openUtility by remember { mutableStateOf(UtilityDrawer.NONE) }
    var showQueueSheet by remember { mutableStateOf(false) }
    var showRemainingTime by remember { mutableStateOf(false) }
    var transientNotice by remember { mutableStateOf<String?>(null) }
    var dismissDragY by remember { mutableFloatStateOf(0f) }

    var dragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }

    // Reset transient sub-overlays when closing the full-screen player
    LaunchedEffect(visible) {
        if (!visible) {
            showFullscreenLyrics = false
            openUtility = UtilityDrawer.NONE
            showQueueSheet = false
            dismissDragY = 0f
        }
    }

    LaunchedEffect(transientNotice) {
        if (!transientNotice.isNullOrBlank()) {
            kotlinx.coroutines.delay(2800L)
            transientNotice = null
        }
    }

    val primaryAmbient by animateColorAsState(
        targetValue = Color(state.primaryColorArgb),
        animationSpec = tween(750),
        label = "player_primary"
    )
    val accentAmbient by animateColorAsState(
        targetValue = Color(state.accentColorArgb),
        animationSpec = tween(750),
        label = "player_accent"
    )

    val activeLyricText = remember(state.lrcLines, state.positionMs) {
        val idx = AudioParsers.findActiveLyricIndex(state.lrcLines, state.positionMs)
        state.lrcLines.getOrNull(idx)?.text
    }

    val dragCornerRadius by animateDpAsState(
        targetValue = if (dismissDragY > 12f) 28.dp else 0.dp,
        animationSpec = tween(140),
        label = "dismiss_corner"
    )

    val likeScale by animateFloatAsState(
        targetValue = if (state.isCurrentLiked) 1.15f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "like_pop"
    )

    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(tween(340, easing = FastOutSlowInEasing)) { it } + fadeIn(tween(240)),
        exit = slideOutVertically(tween(280, easing = FastOutSlowInEasing)) { it } + fadeOut(tween(200))
    ) {
        BackHandler(enabled = true) {
            when {
                openUtility != UtilityDrawer.NONE -> openUtility = UtilityDrawer.NONE
                showFullscreenLyrics -> showFullscreenLyrics = false
                else -> onDismiss()
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationY = dismissDragY.coerceAtLeast(0f) * 0.65f
                }
                .clip(RoundedCornerShape(topStart = dragCornerRadius, topEnd = dragCornerRadius))
                .pointerInput(Unit) {
                    // Consume background touches so nothing beneath receives clicks
                    awaitPointerEventScope {
                        while (true) {
                            awaitPointerEvent()
                        }
                    }
                }
                .testTag("fullscreen_music_player")
        ) {
            // Dynamic Multi-Layer Ambient Backdrop
            AmbientPlayerBackdrop(
                artworkBitmap = state.artworkBitmap,
                primaryColor = primaryAmbient,
                accentColor = accentAmbient,
                isPlaying = state.isPlaying
            )

            // Main Locked Full-Screen Player Layout
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp)
                    .padding(top = 6.dp, bottom = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Swipe-down dismissable top header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(Unit) {
                            detectVerticalDragGestures(
                                onDragStart = { dismissDragY = 0f },
                                onDragCancel = { dismissDragY = 0f },
                                onVerticalDrag = { _, dragAmount ->
                                    if (dragAmount > 0f || dismissDragY > 0f) {
                                        dismissDragY = (dismissDragY + dragAmount).coerceAtLeast(0f)
                                    }
                                },
                                onDragEnd = {
                                    if (dismissDragY > 150f) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        dismissDragY = 0f
                                        onDismiss()
                                    } else {
                                        dismissDragY = 0f
                                    }
                                }
                            )
                        },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onDismiss()
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("player_collapse_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "收起播放器",
                            tint = Color.White.copy(alpha = 0.92f),
                            modifier = Modifier.size(30.dp)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (state.isLive) {
                            LivePulsePill(compact = false)
                        } else {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color.White.copy(alpha = 0.10f),
                                border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.12f))
                            ) {
                                Text(
                                    text = state.sourceLabel.ifBlank {
                                        if (state.mode == MediaPlaybackMode.TTS) "TTS 朗读" else "本地曲库"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = 0.3.sp
                                    ),
                                    color = Color.White.copy(alpha = 0.9f),
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 4.dp)
                                )
                            }
                        }
                        if (state.audioFormatLabel.isNotBlank() && state.audioFormatLabel != "LIVE") {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = accentAmbient.copy(alpha = 0.22f),
                                border = BorderStroke(0.7.dp, accentAmbient.copy(alpha = 0.55f))
                            ) {
                                Text(
                                    text = state.audioFormatLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    if (state.queue.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                showQueueSheet = true
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("player_top_queue_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                                contentDescription = "播放队列",
                                tint = Color.White.copy(alpha = 0.88f),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.size(48.dp))
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Segmented Mode Switcher: 封面 / 歌词 / 音效
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.White.copy(alpha = 0.08f),
                    border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.12f))
                ) {
                    Row(
                        modifier = Modifier.padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        listOf("封面", "歌词", "音效").forEachIndexed { idx, label ->
                            val selected = stageMode == idx
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (selected) Color.White.copy(alpha = 0.20f) else Color.Transparent)
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        stageMode = idx
                                    }
                                    .padding(horizontal = 20.dp, vertical = 6.dp)
                                    .testTag("player_stage_tab_$idx"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (selected) Color.White else Color.White.copy(alpha = 0.62f)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Main Center Stage occupying all remaining vertical breathing room
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    AnimatedContent(
                        targetState = stageMode,
                        transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                        label = "stage_content",
                        modifier = Modifier.fillMaxSize()
                    ) { mode ->
                        when (mode) {
                            0 -> VinylArtworkStage(
                                trackKey = state.activeUtteranceId ?: state.title,
                                bitmap = state.artworkBitmap,
                                primaryColor = primaryAmbient,
                                accentColor = accentAmbient,
                                isPlaying = state.isPlaying,
                                isLive = state.isLive,
                                canSwipeSkip = state.queue.size > 1,
                                currentLyricText = activeLyricText,
                                onTapLyricPreview = { showFullscreenLyrics = true },
                                onSwipeNext = { BackgroundMediaController.skipToNext(context) },
                                onSwipePrevious = { BackgroundMediaController.skipToPrevious(context) }
                            )
                            1 -> SyncedLyricsView(
                                lines = state.lrcLines,
                                positionMs = state.positionMs,
                                accentColor = accentAmbient,
                                hasActiveTrack = state.activeUtteranceId != null,
                                onNotice = { transientNotice = it },
                                isFullscreen = false,
                                onRequestFullscreen = { showFullscreenLyrics = true }
                            )
                            else -> StudioEqualizerPanel(accentColor = accentAmbient)
                        }
                    }

                    // Transient pill notice (lyrics imported / matched)
                    this@Column.AnimatedVisibility(
                        visible = !transientNotice.isNullOrBlank(),
                        enter = fadeIn(tween(180)) + slideInVertically { -it / 2 },
                        exit = fadeOut(tween(180)) + slideOutVertically { -it / 2 },
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color(0xFF141622).copy(alpha = 0.88f),
                            border = BorderStroke(0.7.dp, accentAmbient.copy(alpha = 0.6f)),
                            shadowElevation = 6.dp
                        ) {
                            Text(
                                text = transientNotice.orEmpty(),
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Lower Control Deck: Track Meta + Progress + Transport + Utility Dock
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Track Title + Subtitle + Animated Heart Button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = state.title,
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontSize = 23.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = (-0.3).sp
                                ),
                                color = Color.White,
                                maxLines = 1,
                                modifier = Modifier.basicMarquee()
                            )
                            Text(
                                text = state.subtitle.ifBlank { state.sourceLabel },
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
                                color = Color.White.copy(alpha = 0.68f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (state.activeUtteranceId != null && state.mode != MediaPlaybackMode.TTS) {
                            IconButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    BackgroundMediaController.toggleLikeTrack(context, state.activeUtteranceId)
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("player_like_button")
                            ) {
                                Icon(
                                    imageVector = if (state.isCurrentLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                    contentDescription = if (state.isCurrentLiked) "取消喜欢" else "喜欢此曲目",
                                    tint = if (state.isCurrentLiked) Color(0xFFFF5E84) else Color.White.copy(alpha = 0.80f),
                                    modifier = Modifier
                                        .size(27.dp)
                                        .graphicsLayer {
                                            scaleX = likeScale
                                            scaleY = likeScale
                                        }
                                )
                            }
                        }
                    }

                    if (!state.errorMessage.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFB3261E).copy(alpha = 0.45f),
                            border = BorderStroke(0.6.dp, Color(0xFFFF8A80).copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = state.errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                            )
                        }
                    }

                    // Slim Precision Progress Slider / Live Status
                    if (state.canSeek) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            val liveFraction = (state.positionMs.toFloat() / state.durationMs.coerceAtLeast(1L).toFloat())
                                .coerceIn(0f, 1f)
                            val shownMs = if (dragging) (dragFraction * state.durationMs).toLong() else state.positionMs

                            Slider(
                                value = if (dragging) dragFraction else liveFraction,
                                onValueChange = {
                                    dragging = true
                                    dragFraction = it
                                },
                                onValueChangeFinished = {
                                    val targetMs = (dragFraction * state.durationMs).toLong()
                                    BackgroundMediaController.seekTo(targetMs)
                                    dragging = false
                                },
                                colors = SliderDefaults.colors(
                                    thumbColor = Color.White,
                                    activeTrackColor = Color.White,
                                    inactiveTrackColor = Color.White.copy(alpha = 0.22f)
                                ),
                                thumb = {
                                    val thumbSize by animateDpAsState(
                                        targetValue = if (dragging) 16.dp else 11.dp,
                                        animationSpec = tween(120),
                                        label = "progress_thumb"
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(thumbSize)
                                            .shadow(4.dp, CircleShape)
                                            .clip(CircleShape)
                                            .background(Color.White)
                                    )
                                },
                                track = { sliderState ->
                                    val frac = sliderState.value.coerceIn(0f, 1f)
                                    val barHeight by animateDpAsState(
                                        targetValue = if (dragging) 6.dp else 3.5.dp,
                                        animationSpec = tween(120),
                                        label = "progress_track"
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(barHeight)
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.20f))
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(frac)
                                                .height(barHeight)
                                                .clip(CircleShape)
                                                .background(
                                                    Brush.horizontalGradient(
                                                        listOf(Color.White.copy(alpha = 0.88f), Color.White)
                                                    )
                                                )
                                        )
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(26.dp)
                                    .testTag("player_progress_slider")
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = BackgroundMediaController.formatDurationMs(shownMs),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFeatureSettings = "tnum",
                                        fontSize = 11.5.sp
                                    ),
                                    color = Color.White.copy(alpha = 0.66f)
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { showRemainingTime = !showRemainingTime }
                                        .padding(horizontal = 6.dp, vertical = 4.dp),
                                    contentAlignment = Alignment.CenterEnd
                                ) {
                                    Text(
                                        text = if (showRemainingTime) {
                                            "-" + BackgroundMediaController.formatDurationMs((state.durationMs - shownMs).coerceAtLeast(0L))
                                        } else {
                                            BackgroundMediaController.formatDurationMs(state.durationMs)
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFeatureSettings = "tnum",
                                            fontSize = 11.5.sp
                                        ),
                                        color = Color.White.copy(alpha = 0.66f)
                                    )
                                }
                            }
                        }
                    } else if (state.isLive) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White.copy(alpha = 0.08f),
                            border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.12f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Radio,
                                    contentDescription = null,
                                    tint = accentAmbient,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (state.isBuffering) "正在连接全球直播流…" else "实时广播中",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White.copy(alpha = 0.9f)
                                )
                            }
                        }
                    }

                    // Flagship Transport Controls
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TransportToggleIcon(
                            active = state.isShuffle,
                            accentColor = accentAmbient,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                BackgroundMediaController.toggleShuffle()
                            },
                            testTag = "player_shuffle_button"
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shuffle,
                                contentDescription = if (state.isShuffle) "已开启随机播放" else "开启随机播放",
                                tint = if (state.isShuffle) Color.White else Color.White.copy(alpha = 0.56f),
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        IconButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                BackgroundMediaController.skipToPrevious(context)
                            },
                            enabled = state.queue.isNotEmpty(),
                            modifier = Modifier
                                .size(54.dp)
                                .testTag("player_prev_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SkipPrevious,
                                contentDescription = "上一首",
                                tint = if (state.queue.isNotEmpty()) Color.White else Color.White.copy(alpha = 0.28f),
                                modifier = Modifier.size(38.dp)
                            )
                        }

                        FilledIconButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                BackgroundMediaController.togglePlayPause(context)
                            },
                            shape = CircleShape,
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = Color.White,
                                contentColor = Color(0xFF0E1018)
                            ),
                            modifier = Modifier
                                .size(72.dp)
                                .shadow(
                                    elevation = if (state.isPlaying) 18.dp else 8.dp,
                                    shape = CircleShape,
                                    ambientColor = accentAmbient,
                                    spotColor = accentAmbient
                                )
                                .testTag("player_play_pause_button")
                        ) {
                            if (state.isBuffering) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(28.dp),
                                    strokeWidth = 2.6.dp,
                                    color = Color(0xFF0E1018)
                                )
                            } else {
                                Icon(
                                    imageVector = when {
                                        state.mode == MediaPlaybackMode.TTS -> Icons.Rounded.Stop
                                        state.isPlaying -> Icons.Rounded.Pause
                                        else -> Icons.Rounded.PlayArrow
                                    },
                                    contentDescription = if (state.isPlaying) "暂停" else "播放",
                                    modifier = Modifier.size(38.dp)
                                )
                            }
                        }

                        IconButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                BackgroundMediaController.skipToNext(context)
                            },
                            enabled = state.queue.isNotEmpty(),
                            modifier = Modifier
                                .size(54.dp)
                                .testTag("player_next_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SkipNext,
                                contentDescription = "下一首",
                                tint = if (state.queue.isNotEmpty()) Color.White else Color.White.copy(alpha = 0.28f),
                                modifier = Modifier.size(38.dp)
                            )
                        }

                        TransportToggleIcon(
                            active = state.repeatMode != AudioRepeatMode.OFF,
                            accentColor = accentAmbient,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                BackgroundMediaController.cycleRepeatMode()
                            },
                            testTag = "player_repeat_button"
                        ) {
                            Icon(
                                imageVector = if (state.repeatMode == AudioRepeatMode.ONE) {
                                    Icons.Rounded.RepeatOne
                                } else {
                                    Icons.Rounded.Repeat
                                },
                                contentDescription = "循环模式：${state.repeatMode.label}",
                                tint = if (state.repeatMode == AudioRepeatMode.OFF) {
                                    Color.White.copy(alpha = 0.56f)
                                } else {
                                    Color.White
                                },
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    // Bottom Utility Dock
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (state.canSeek) {
                            IconButton(
                                onClick = { BackgroundMediaController.skipByMs(-15_000L) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("player_rewind_15s_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Replay10,
                                    contentDescription = "快退 15 秒",
                                    tint = Color.White.copy(alpha = 0.72f),
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        if (!state.isLive) {
                            UtilityDockChip(
                                icon = Icons.Rounded.Speed,
                                label = "${state.speechRate}×",
                                active = openUtility == UtilityDrawer.SPEED || abs(state.speechRate - 1f) > 0.05f,
                                accentColor = accentAmbient,
                                onClick = {
                                    openUtility = if (openUtility == UtilityDrawer.SPEED) UtilityDrawer.NONE else UtilityDrawer.SPEED
                                }
                            )
                        }

                        UtilityDockChip(
                            icon = Icons.Rounded.Bedtime,
                            label = state.sleepTimerRemainingSec?.let {
                                BackgroundMediaController.formatDurationMs(it * 1000L)
                            } ?: "定时",
                            active = openUtility == UtilityDrawer.SLEEP || state.sleepTimerRemainingSec != null,
                            accentColor = accentAmbient,
                            onClick = {
                                openUtility = if (openUtility == UtilityDrawer.SLEEP) UtilityDrawer.NONE else UtilityDrawer.SLEEP
                            }
                        )

                        UtilityDockChip(
                            icon = Icons.Rounded.Lyrics,
                            label = "歌词",
                            active = stageMode == 1,
                            accentColor = accentAmbient,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (state.lrcLines.isNotEmpty() && stageMode == 1) {
                                    showFullscreenLyrics = true
                                } else if (state.lrcLines.isNotEmpty()) {
                                    showFullscreenLyrics = true
                                } else {
                                    stageMode = 1
                                }
                            },
                            testTag = "player_lyrics_dock_button"
                        )

                        if (state.canSeek) {
                            IconButton(
                                onClick = { BackgroundMediaController.skipByMs(30_000L) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("player_forward_30s_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Forward30,
                                    contentDescription = "快进 30 秒",
                                    tint = Color.White.copy(alpha = 0.72f),
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Floating Glass Popover for Speed & Sleep Timer (doesn't push the player stage)
            AnimatedVisibility(
                visible = openUtility != UtilityDrawer.NONE,
                enter = fadeIn(tween(160)) + slideInVertically(tween(200)) { it / 2 },
                exit = fadeOut(tween(140)) + slideOutVertically(tween(160)) { it / 2 },
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.36f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { openUtility = UtilityDrawer.NONE },
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = Color(0xFF171926).copy(alpha = 0.96f),
                        border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.14f)),
                        shadowElevation = 12.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 20.dp)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {}
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = when (openUtility) {
                                        UtilityDrawer.SPEED -> "播放倍速"
                                        UtilityDrawer.SLEEP -> state.sleepTimerRemainingSec?.let {
                                            "睡眠定时 · 剩余 ${BackgroundMediaController.formatDurationMs(it * 1000L)}"
                                        } ?: "睡眠定时关闭"
                                        UtilityDrawer.NONE -> ""
                                    },
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                                IconButton(
                                    onClick = { openUtility = UtilityDrawer.NONE },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "关闭",
                                        tint = Color.White.copy(alpha = 0.72f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                when (openUtility) {
                                    UtilityDrawer.SPEED -> {
                                        listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { spd ->
                                            val selected = abs(state.speechRate - spd) < 0.05f
                                            FilterChip(
                                                selected = selected,
                                                onClick = { BackgroundMediaController.setSpeechRate(spd) },
                                                label = { Text("${spd}×") },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    containerColor = Color.White.copy(alpha = 0.08f),
                                                    labelColor = Color.White,
                                                    selectedContainerColor = accentAmbient,
                                                    selectedLabelColor = Color.White
                                                )
                                            )
                                        }
                                    }
                                    UtilityDrawer.SLEEP -> {
                                        listOf(null to "关闭", 15 to "15分", 30 to "30分", 45 to "45分", 60 to "60分").forEach { (mins, label) ->
                                            val active = if (mins == null) {
                                                state.sleepTimerRemainingSec == null
                                            } else {
                                                state.sleepTimerRemainingSec != null &&
                                                    state.sleepTimerRemainingSec in ((mins - 1) * 60 + 1)..(mins * 60)
                                            }
                                            FilterChip(
                                                selected = active,
                                                onClick = { BackgroundMediaController.setSleepTimerMinutes(mins) },
                                                label = { Text(label) },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    containerColor = Color.White.copy(alpha = 0.08f),
                                                    labelColor = Color.White,
                                                    selectedContainerColor = accentAmbient,
                                                    selectedLabelColor = Color.White
                                                )
                                            )
                                        }
                                    }
                                    UtilityDrawer.NONE -> Unit
                                }
                            }
                        }
                    }
                }
            }

            // Dedicated Full-Screen Immersive Lyrics Overlay
            AnimatedVisibility(
                visible = showFullscreenLyrics,
                enter = fadeIn(tween(240)) + scaleIn(tween(260, easing = FastOutSlowInEasing), initialScale = 0.94f),
                exit = fadeOut(tween(180)) + scaleOut(tween(200), targetScale = 0.95f)
            ) {
                FullScreenLyricsOverlay(
                    state = state,
                    primaryAmbient = primaryAmbient,
                    accentAmbient = accentAmbient,
                    onNotice = { transientNotice = it },
                    onExit = { showFullscreenLyrics = false }
                )
            }
        }
    }

    if (visible && showQueueSheet && state.queue.isNotEmpty()) {
        QueueBottomSheet(
            state = state,
            primaryAmbient = primaryAmbient,
            accentColor = accentAmbient,
            onDismiss = { showQueueSheet = false }
        )
    }
}

@Composable
private fun TransportToggleIcon(
    active: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    testTag: String,
    icon: @Composable () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .clickable { onClick() }
            .padding(6.dp)
            .testTag(testTag)
    ) {
        icon()
        Spacer(modifier = Modifier.height(3.dp))
        Box(
            modifier = Modifier
                .size(4.dp)
                .clip(CircleShape)
                .background(if (active) accentColor else Color.Transparent)
        )
    }
}

@Composable
private fun UtilityDockChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    testTag: String? = null
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (active) accentColor.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.08f),
        border = BorderStroke(0.6.dp, if (active) accentColor.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.12f)),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(999.dp))
            .clickable { onClick() }
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (active) Color.White else Color.White.copy(alpha = 0.78f),
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                color = if (active) Color.White else Color.White.copy(alpha = 0.85f)
            )
        }
    }
}

@Composable
private fun LivePulsePill(compact: Boolean) {
    val transition = rememberInfiniteTransition(label = "live_pulse")
    val pulse by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "live_pulse_alpha"
    )
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = Color(0xFFE53935).copy(alpha = if (compact) 0.88f else 0.32f),
        border = if (compact) null else BorderStroke(0.8.dp, Color(0xFFFF6E6A).copy(alpha = 0.7f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = if (compact) 6.dp else 10.dp, vertical = if (compact) 1.5.dp else 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(if (compact) 5.dp else 7.dp)
                    .alpha(pulse)
                    .clip(CircleShape)
                    .background(if (compact) Color.White else Color(0xFFFF5252))
            )
            Text(
                text = "LIVE",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = if (compact) 9.sp else 11.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = Color.White
            )
        }
    }
}

@Composable
internal fun EqualizerBarsMini(
    active: Boolean,
    color: Color,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "mini_eq")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "mini_eq_phase"
    )
    Canvas(modifier = modifier) {
        val count = 4
        val step = size.width / count
        val bw = step * 0.55f
        for (i in 0 until count) {
            val hFrac = if (active) {
                0.28f + 0.65f * ((sin(phase * 1.6f + i * 1.2f) + 1f) / 2f)
            } else {
                0.35f + (i % 2) * 0.25f
            }
            val h = size.height * hFrac
            drawRoundRect(
                color = color,
                topLeft = Offset(i * step + (step - bw) / 2f, size.height - h),
                size = Size(bw, h),
                cornerRadius = CornerRadius(bw / 2f, bw / 2f)
            )
        }
    }
}
