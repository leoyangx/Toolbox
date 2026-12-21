package com.example.ui.components

import android.graphics.Bitmap
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SurroundSound
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.audio.AudioEffectsController
import com.example.audio.AudioParsers
import com.example.audio.EqPreset
import com.example.audio.LocalArtworkCache
import com.example.audio.LrcLine
import com.example.service.BackgroundMediaController
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Multi-layered dynamic ambient backdrop shared across the full-screen player and
 * full-screen immersive lyrics mode. Uses hardware-accelerated artwork blur on API 31+
 * and gentle animated aurora orbs on every Android version while keeping text contrast high.
 */
@Composable
internal fun AmbientPlayerBackdrop(
    artworkBitmap: Bitmap?,
    primaryColor: Color,
    accentColor: Color,
    isPlaying: Boolean,
    dimmed: Boolean = false,
    modifier: Modifier = Modifier
) {
    val imageBitmap = remember(artworkBitmap) { artworkBitmap?.asImageBitmap() }
    val transition = rememberInfiniteTransition(label = "ambient_aurora")
    val drift by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ambient_drift"
    )
    val glowAlpha by animateFloatAsState(
        targetValue = when {
            dimmed && isPlaying -> 0.42f
            dimmed -> 0.28f
            isPlaying -> 0.56f
            else -> 0.34f
        },
        animationSpec = tween(900),
        label = "ambient_glow_alpha"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF07080D))
    ) {
        // Blurred album artwork wash on Android 12+ (API 31+)
        if (imageBitmap != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Image(
                bitmap = imageBitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = 1.18f
                        scaleY = 1.18f
                    }
                    .blur(84.dp)
                    .alpha(if (dimmed) 0.28f else 0.38f)
            )
        }

        // Animated dual-orb radial aurora gradient
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val dx = sin(drift) * w * 0.08f
            val dy = cos(drift) * h * 0.05f

            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        primaryColor.copy(alpha = if (dimmed) 0.55f else 0.72f),
                        primaryColor.copy(alpha = if (dimmed) 0.34f else 0.40f),
                        Color(0xFF08090F).copy(alpha = 0.94f)
                    )
                )
            )

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accentColor.copy(alpha = glowAlpha),
                        primaryColor.copy(alpha = glowAlpha * 0.35f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.22f + dx, h * 0.24f + dy),
                    radius = w * 0.92f
                ),
                radius = w * 0.92f,
                center = Offset(w * 0.22f + dx, h * 0.24f + dy)
            )

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryColor.copy(alpha = glowAlpha * 0.85f),
                        accentColor.copy(alpha = glowAlpha * 0.22f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.82f - dx, h * 0.62f - dy),
                    radius = w * 0.85f
                ),
                radius = w * 0.85f,
                center = Offset(w * 0.82f - dx, h * 0.62f - dy)
            )

            // Deep scrim for reliable contrast across lower controls
            drawRect(
                brush = Brush.verticalGradient(
                    0.0f to Color.Black.copy(alpha = if (dimmed) 0.34f else 0.18f),
                    0.5f to Color.Black.copy(alpha = if (dimmed) 0.28f else 0.16f),
                    1.0f to Color(0xFF06070B).copy(alpha = if (dimmed) 0.78f else 0.72f)
                )
            )
        }
    }
}

/**
 * Flagship spinning vinyl record turntable with embedded album art label, ambient halo,
 * pivoting tonearm, crisp swipe-to-skip crossfade, and an optional live single-line lyric preview.
 */
@Composable
internal fun VinylArtworkStage(
    trackKey: String,
    bitmap: Bitmap?,
    primaryColor: Color,
    accentColor: Color,
    isPlaying: Boolean,
    isLive: Boolean,
    canSwipeSkip: Boolean = false,
    currentLyricText: String? = null,
    onTapLyricPreview: (() -> Unit)? = null,
    onSwipeNext: () -> Unit = {},
    onSwipePrevious: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    var rotationDeg by remember { mutableFloatStateOf(0f) }
    val dragOffsetX = remember { Animatable(0f) }
    var thresholdCrossed by remember { mutableStateOf(false) }

    LaunchedEffect(isPlaying) {
        if (!isPlaying) return@LaunchedEffect
        var lastNanos = 0L
        while (true) {
            withFrameNanos { nanos ->
                if (lastNanos != 0L) {
                    val deltaSec = (nanos - lastNanos) / 1_000_000_000f
                    rotationDeg = (rotationDeg + deltaSec * 20f) % 360f
                }
                lastNanos = nanos
            }
        }
    }

    val tonearmAngle by animateFloatAsState(
        targetValue = if (isPlaying) 24f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "tonearm_angle"
    )

    val discScale by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0.94f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "disc_play_scale"
    )

    val imageBitmap = remember(bitmap) { bitmap?.asImageBitmap() }
    val swipeThresholdPx = 120f

    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .pointerInput(canSwipeSkip) {
                    if (!canSwipeSkip) return@pointerInput
                    detectHorizontalDragGestures(
                        onDragStart = { thresholdCrossed = false },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            val nextOffset = (dragOffsetX.value + dragAmount).coerceIn(-220f, 220f)
                            val crossedNow = abs(nextOffset) >= swipeThresholdPx
                            if (crossedNow && !thresholdCrossed) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                thresholdCrossed = true
                            } else if (!crossedNow && thresholdCrossed) {
                                thresholdCrossed = false
                            }
                            scope.launch { dragOffsetX.snapTo(nextOffset) }
                        },
                        onDragCancel = {
                            thresholdCrossed = false
                            scope.launch { dragOffsetX.animateTo(0f, tween(130)) }
                        },
                        onDragEnd = {
                            val finalOffset = dragOffsetX.value
                            thresholdCrossed = false
                            if (finalOffset <= -swipeThresholdPx) {
                                onSwipeNext()
                                scope.launch { dragOffsetX.animateTo(0f, tween(140)) }
                            } else if (finalOffset >= swipeThresholdPx) {
                                onSwipePrevious()
                                scope.launch { dragOffsetX.animateTo(0f, tween(140)) }
                            } else {
                                scope.launch { dragOffsetX.animateTo(0f, tween(130)) }
                            }
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            val stageSize = min(maxWidth * 0.94f, maxHeight * 0.94f)
                .coerceAtLeast(200.dp)
                .coerceAtMost(360.dp)

            Box(
                modifier = Modifier.size(stageSize),
                contentAlignment = Alignment.Center
            ) {
                // Soft ambient glow halo behind vinyl
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val discRadius = size.minDimension * 0.44f
                    val center = Offset(size.width * 0.46f, size.height * 0.53f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                accentColor.copy(alpha = if (isPlaying) 0.38f else 0.18f),
                                primaryColor.copy(alpha = 0.14f),
                                Color.Transparent
                            ),
                            center = center,
                            radius = discRadius * 1.28f
                        ),
                        radius = discRadius * 1.28f,
                        center = center
                    )
                }

                // Rotating Vinyl Disc with lightweight, seamless crossfade on track change
                AnimatedContent(
                    targetState = trackKey to imageBitmap,
                    transitionSpec = {
                        fadeIn(animationSpec = tween(150)) togetherWith fadeOut(animationSpec = tween(110))
                    },
                    label = "vinyl_track_transition",
                    modifier = Modifier
                        .fillMaxSize(0.86f)
                        .padding(end = 20.dp, top = 12.dp)
                        .aspectRatio(1f)
                        .align(Alignment.Center)
                        .graphicsLayer {
                            translationX = dragOffsetX.value * 0.28f
                            scaleX = discScale
                            scaleY = discScale
                        }
                ) { (_, curBitmap) ->
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .rotate(rotationDeg)
                        ) {
                            val r = size.minDimension / 2f
                            val c = Offset(size.width / 2f, size.height / 2f)

                            // Outer translucent rim
                            drawCircle(
                                color = Color.White.copy(alpha = 0.10f),
                                radius = r,
                                center = c
                            )
                            // Main vinyl body
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(Color(0xFF202028), Color(0xFF0B0B10), Color(0xFF181820)),
                                    center = c,
                                    radius = r * 0.96f
                                ),
                                radius = r * 0.96f,
                                center = c
                            )
                            // Vinyl micro-grooves
                            val grooveRatios = listOf(0.91f, 0.86f, 0.81f, 0.76f, 0.71f, 0.66f, 0.61f)
                            grooveRatios.forEachIndexed { idx, ratio ->
                                drawCircle(
                                    color = Color.White.copy(alpha = if (idx % 2 == 0) 0.055f else 0.025f),
                                    radius = r * ratio,
                                    center = c,
                                    style = Stroke(width = 0.9.dp.toPx())
                                )
                            }
                            // Subtle diagonal specular reflection wedges
                            drawArc(
                                color = Color.White.copy(alpha = 0.075f),
                                startAngle = -52f,
                                sweepAngle = 30f,
                                useCenter = true,
                                topLeft = Offset(c.x - r * 0.95f, c.y - r * 0.95f),
                                size = Size(r * 1.9f, r * 1.9f)
                            )
                            drawArc(
                                color = Color.White.copy(alpha = 0.06f),
                                startAngle = 128f,
                                sweepAngle = 30f,
                                useCenter = true,
                                topLeft = Offset(c.x - r * 0.95f, c.y - r * 0.95f),
                                size = Size(r * 1.9f, r * 1.9f)
                            )
                        }

                        // Center album art label (rotates with vinyl)
                        Box(
                            modifier = Modifier
                                .fillMaxSize(0.56f)
                                .rotate(rotationDeg)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(listOf(primaryColor, accentColor))
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (curBitmap != null) {
                                Image(
                                    bitmap = curBitmap,
                                    contentDescription = "专辑封面",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(
                                    imageVector = if (isLive) Icons.Rounded.Radio else Icons.Rounded.MusicNote,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.92f),
                                    modifier = Modifier.size(52.dp)
                                )
                            }
                            // Inner rim & vinyl spindle hole
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF0E0F14).copy(alpha = 0.9f))
                                    .padding(3.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.25f))
                                )
                            }
                        }
                    }
                }

                // Animated Tonearm overlay
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val pivot = Offset(size.width * 0.84f, size.height * 0.14f)
                    val armLength = size.minDimension * 0.44f
                    val baseAngleRad = Math.toRadians((110f + tonearmAngle).toDouble())
                    val elbow = Offset(
                        x = pivot.x + (cos(baseAngleRad) * armLength * 0.62f).toFloat(),
                        y = pivot.y + (sin(baseAngleRad) * armLength * 0.62f).toFloat()
                    )
                    val tipAngleRad = Math.toRadians((132f + tonearmAngle).toDouble())
                    val stylus = Offset(
                        x = elbow.x + (cos(tipAngleRad) * armLength * 0.36f).toFloat(),
                        y = elbow.y + (sin(tipAngleRad) * armLength * 0.36f).toFloat()
                    )

                    drawCircle(color = Color.White.copy(alpha = 0.18f), radius = 15.dp.toPx(), center = pivot)
                    drawCircle(color = Color(0xFF282834), radius = 11.dp.toPx(), center = pivot)
                    drawCircle(color = Color.White.copy(alpha = 0.7f), radius = 4.5.dp.toPx(), center = pivot)

                    drawLine(
                        color = Color(0xFFECECF4).copy(alpha = 0.92f),
                        start = pivot,
                        end = elbow,
                        strokeWidth = 4.2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = Color(0xFFD0D0DC),
                        start = elbow,
                        end = stylus,
                        strokeWidth = 3.2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawCircle(color = accentColor, radius = 5.5.dp.toPx(), center = stylus)
                    drawCircle(color = Color.White, radius = 2.dp.toPx(), center = stylus)
                }
            }
        }

        // Subtle live synced lyric preview line directly below the turntable
        if (!currentLyricText.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(enabled = onTapLyricPreview != null) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onTapLyricPreview?.invoke()
                    }
                    .padding(horizontal = 8.dp)
                    .testTag("cover_live_lyric_preview"),
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = currentLyricText,
                    transitionSpec = {
                        (fadeIn(tween(240)) + slideInVertically(tween(240)) { it / 3 }) togetherWith
                            (fadeOut(tween(180)) + slideOutVertically(tween(180)) { -it / 3 })
                    },
                    label = "cover_lyric_line"
                ) { line ->
                    Text(
                        text = line,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = Color.White.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

/**
 * Editorial synced lyrics viewer supporting:
 * - True DstIn top/bottom alpha edge fade masks over dynamic aurora backdrops
 * - Inline stage mode: tap lyrics area or expand button to enter Full-Screen Immersive Lyrics
 * - Full-screen mode: tap inactive line to seek, tap active line or empty space to exit
 * - Manual `.lrc` import and one-tap same-directory rescan
 */
@Composable
internal fun SyncedLyricsView(
    lines: List<LrcLine>,
    positionMs: Long,
    accentColor: Color,
    hasActiveTrack: Boolean,
    onNotice: (String) -> Unit,
    isFullscreen: Boolean = false,
    onRequestFullscreen: (() -> Unit)? = null,
    onExitFullscreen: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    val lrcPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val text = LocalArtworkCache.readTextFromUri(context, uri)
                if (!text.isNullOrBlank()) {
                    val parsed = AudioParsers.parseLrcLyrics(text)
                    if (parsed.isNotEmpty()) {
                        BackgroundMediaController.setLyricsForCurrent(context, text)
                        onNotice("已导入 ${parsed.size} 行同步歌词")
                    } else {
                        onNotice("未识别到有效的时间轴歌词（支持标准 .lrc 格式）")
                    }
                } else {
                    onNotice("无法读取歌词文件")
                }
            }
        }
    }

    val activeIdx = remember(lines, positionMs) {
        AudioParsers.findActiveLyricIndex(lines, positionMs)
    }

    var userBrowsingLyrics by remember { mutableStateOf(false) }
    var isProgrammaticScroll by remember { mutableStateOf(false) }

    val centerOffset = if (isFullscreen) 4 else 2

    LaunchedEffect(listState.isScrollInProgress) {
        if (listState.isScrollInProgress) {
            if (!isProgrammaticScroll) {
                userBrowsingLyrics = true
            }
        } else {
            if (isProgrammaticScroll) {
                isProgrammaticScroll = false
            } else if (userBrowsingLyrics) {
                delay(3800L)
                userBrowsingLyrics = false
                if (activeIdx >= 0 && lines.isNotEmpty()) {
                    isProgrammaticScroll = true
                    listState.animateScrollToItem(index = (activeIdx - centerOffset).coerceAtLeast(0))
                }
            }
        }
    }

    LaunchedEffect(activeIdx, userBrowsingLyrics, isFullscreen) {
        if (!userBrowsingLyrics && activeIdx >= 0 && lines.isNotEmpty()) {
            isProgrammaticScroll = true
            listState.animateScrollToItem(index = (activeIdx - centerOffset).coerceAtLeast(0))
        }
    }

    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (lines.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color.White.copy(alpha = 0.08f),
                    border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.14f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lyrics,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.72f),
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = "暂无同步歌词",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        Text(
                            text = "自动检索同目录同名 .lrc（UTF-8 / GBK）及内嵌歌词",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.65f),
                            textAlign = TextAlign.Center
                        )
                        if (hasActiveTrack) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        BackgroundMediaController.rescanLyricsForCurrent(context) { count ->
                                            if (count > 0) {
                                                onNotice("已自动匹配并加载 $count 行同步歌词")
                                            } else {
                                                onNotice("未找到可读的同目录 .lrc，可点击右侧手动导入")
                                            }
                                        }
                                    },
                                    border = BorderStroke(0.9.dp, Color.White.copy(alpha = 0.28f)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                    modifier = Modifier.testTag("rescan_lrc_button")
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("重新匹配")
                                }
                                OutlinedButton(
                                    onClick = { lrcPicker.launch(arrayOf("text/*", "application/octet-stream", "*/*")) },
                                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.78f)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                    modifier = Modifier.testTag("import_lrc_button")
                                ) {
                                    Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("导入 .lrc")
                                }
                            }
                        }
                    }
                }
            }
        } else {
            if (!isFullscreen) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = { lrcPicker.launch(arrayOf("text/*", "application/octet-stream", "*/*")) },
                        colors = ButtonDefaults.textButtonColors(contentColor = Color.White.copy(alpha = 0.72f)),
                        modifier = Modifier.testTag("replace_lrc_button")
                    ) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("更换", style = MaterialTheme.typography.labelSmall)
                    }
                    if (onRequestFullscreen != null) {
                        IconButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onRequestFullscreen()
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("fullscreen_lyrics_expand_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.OpenInFull,
                                contentDescription = "全屏歌词",
                                tint = Color.White.copy(alpha = 0.78f),
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }

            val interactionSource = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null
                    ) {
                        if (isFullscreen) {
                            onExitFullscreen?.invoke()
                        } else if (onRequestFullscreen != null) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onRequestFullscreen()
                        }
                    }
                    .testTag(if (isFullscreen) "fullscreen_lyrics_list_area" else "inline_lyrics_list_area")
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                        .drawWithContent {
                            drawContent()
                            drawRect(
                                brush = Brush.verticalGradient(
                                    0.0f to Color.Transparent,
                                    0.12f to Color.Black,
                                    0.86f to Color.Black,
                                    1.0f to Color.Transparent
                                ),
                                blendMode = BlendMode.DstIn
                            )
                        },
                    contentPadding = PaddingValues(
                        top = if (isFullscreen) 72.dp else 44.dp,
                        bottom = if (isFullscreen) 120.dp else 64.dp,
                        start = if (isFullscreen) 10.dp else 4.dp,
                        end = if (isFullscreen) 10.dp else 4.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(if (isFullscreen) 20.dp else 15.dp)
                ) {
                    itemsIndexed(lines) { idx, line ->
                        val isActive = idx == activeIdx
                        val dist = if (activeIdx >= 0) abs(idx - activeIdx) else 1
                        val targetAlpha = when {
                            isActive -> 1f
                            userBrowsingLyrics -> 0.68f
                            dist == 1 -> if (isFullscreen) 0.56f else 0.52f
                            dist == 2 -> if (isFullscreen) 0.36f else 0.30f
                            else -> if (isFullscreen) 0.22f else 0.18f
                        }
                        val lineAlpha by animateFloatAsState(
                            targetValue = targetAlpha,
                            animationSpec = tween(280),
                            label = "lyric_alpha_$idx"
                        )
                        val lineScale by animateFloatAsState(
                            targetValue = if (isActive) 1.0f else 0.96f,
                            animationSpec = tween(260),
                            label = "lyric_scale_$idx"
                        )
                        Text(
                            text = line.text,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontSize = when {
                                    isFullscreen && isActive -> 28.sp
                                    isFullscreen -> 20.sp
                                    isActive -> 22.sp
                                    else -> 17.sp
                                },
                                fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.SemiBold,
                                lineHeight = when {
                                    isFullscreen && isActive -> 38.sp
                                    isFullscreen -> 30.sp
                                    isActive -> 31.sp
                                    else -> 25.sp
                                }
                            ),
                            color = Color.White.copy(alpha = lineAlpha),
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer {
                                    scaleX = lineScale
                                    scaleY = lineScale
                                    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0.5f)
                                }
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    if (!isFullscreen) {
                                        if (onRequestFullscreen != null) {
                                            onRequestFullscreen()
                                        } else {
                                            userBrowsingLyrics = false
                                            BackgroundMediaController.seekTo(line.timeMs)
                                        }
                                    } else if (isActive) {
                                        onExitFullscreen?.invoke()
                                    } else {
                                        userBrowsingLyrics = false
                                        BackgroundMediaController.seekTo(line.timeMs)
                                    }
                                }
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                        )
                    }
                }

                // Floating resume-follow pill when user manually scrolls lyrics
                androidx.compose.animation.AnimatedVisibility(
                    visible = userBrowsingLyrics && activeIdx >= 0,
                    enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.9f),
                    exit = fadeOut(tween(180)) + scaleOut(targetScale = 0.9f),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 6.dp, bottom = 12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = accentColor.copy(alpha = 0.90f),
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                userBrowsingLyrics = false
                                scope.launch {
                                    isProgrammaticScroll = true
                                    listState.animateScrollToItem((activeIdx - centerOffset).coerceAtLeast(0))
                                }
                            }
                            .testTag("lyrics_resume_follow_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MyLocation,
                                contentDescription = "恢复歌词跟随",
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "恢复跟随",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Hardware 5-band Equalizer + BassBoost + Virtualizer studio tuning console.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun StudioEqualizerPanel(
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val eqState by AudioEffectsController.state.collectAsStateWithLifecycle()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header + Master switch
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color.White.copy(alpha = 0.08f),
            border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.14f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Equalizer,
                        contentDescription = null,
                        tint = if (eqState.enabled) accentColor else Color.White.copy(alpha = 0.6f)
                    )
                    Column {
                        Text(
                            text = "录音室音效引擎 · ${eqState.preset.label}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        Text(
                            text = if (eqState.available) {
                                "32-bit 浮点输出 · 硬件音效引擎已连接"
                            } else {
                                "32-bit 浮点输出 · 播放后自动绑定音效"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.62f)
                        )
                    }
                }
                Switch(
                    checked = eqState.enabled,
                    onCheckedChange = { AudioEffectsController.setEnabled(context, it) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = accentColor
                    ),
                    modifier = Modifier.testTag("eq_master_switch")
                )
            }
        }

        // Studio EQ Curve preview
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color.White.copy(alpha = 0.06f))
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            val midY = size.height / 2f
            drawLine(
                color = Color.White.copy(alpha = 0.16f),
                start = Offset(0f, midY),
                end = Offset(size.width, midY),
                strokeWidth = 1.dp.toPx()
            )
            val levels = eqState.bandLevels
            if (levels.size >= 2) {
                val stepX = size.width / (levels.size - 1)
                val path = Path()
                levels.forEachIndexed { i, v ->
                    val x = i * stepX
                    val y = midY - (v.coerceIn(-1f, 1f) * midY * 0.85f)
                    if (i == 0) path.moveTo(x, y) else {
                        val prevX = (i - 1) * stepX
                        val prevY = midY - (levels[i - 1].coerceIn(-1f, 1f) * midY * 0.85f)
                        val cx = (prevX + x) / 2f
                        path.cubicTo(cx, prevY, cx, y, x, y)
                    }
                }
                drawPath(
                    path = path,
                    color = if (eqState.enabled) accentColor else Color.White.copy(alpha = 0.35f),
                    style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
                )
                levels.forEachIndexed { i, v ->
                    val x = i * stepX
                    val y = midY - (v.coerceIn(-1f, 1f) * midY * 0.85f)
                    drawCircle(
                        color = if (eqState.enabled) Color.White else Color.White.copy(alpha = 0.45f),
                        radius = 3.8.dp.toPx(),
                        center = Offset(x, y)
                    )
                }
            }
        }

        // Preset chips
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            EqPreset.selectablePresets.forEach { preset ->
                val selected = eqState.preset == preset && eqState.enabled
                FilterChip(
                    selected = selected,
                    onClick = { AudioEffectsController.applyPreset(context, preset) },
                    label = {
                        Text(
                            text = preset.label,
                            style = MaterialTheme.typography.labelMedium
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = Color.White.copy(alpha = 0.08f),
                        labelColor = Color.White.copy(alpha = 0.84f),
                        selectedContainerColor = accentColor.copy(alpha = 0.88f),
                        selectedLabelColor = Color.White
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = Color.White.copy(alpha = 0.16f),
                        selectedBorderColor = Color.Transparent
                    )
                )
            }
        }

        // Frequency band sliders
        eqState.bandLevels.forEachIndexed { idx, value ->
            val label = eqState.bandLabels.getOrElse(idx) { "${idx + 1}" }
            val dbDisplay = ((value * 12f).roundToInt()).let { if (it > 0) "+${it}dB" else "${it}dB" }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = Color.White.copy(alpha = 0.72f),
                    modifier = Modifier.width(48.dp)
                )
                Slider(
                    value = value,
                    onValueChange = { AudioEffectsController.setBandLevel(context, idx, it) },
                    valueRange = -1f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = accentColor,
                        inactiveTrackColor = Color.White.copy(alpha = 0.18f)
                    ),
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = dbDisplay,
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = Color.White.copy(alpha = 0.82f),
                    textAlign = TextAlign.End,
                    modifier = Modifier.width(42.dp)
                )
            }
        }

        // Bass Boost & Virtualizer
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color.White.copy(alpha = 0.06f),
            border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.10f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                EffectStrengthRow(
                    title = "响度增强",
                    value = eqState.loudnessBoost,
                    accentColor = accentColor,
                    icon = Icons.Rounded.GraphicEq,
                    onChange = { AudioEffectsController.setLoudnessBoost(context, it) }
                )
                EffectStrengthRow(
                    title = "低音增强",
                    value = eqState.bassBoost,
                    accentColor = accentColor,
                    icon = Icons.Rounded.Equalizer,
                    onChange = { AudioEffectsController.setBassBoost(context, it) }
                )
                EffectStrengthRow(
                    title = "环绕声场",
                    value = eqState.virtualizer,
                    accentColor = accentColor,
                    icon = Icons.Rounded.SurroundSound,
                    onChange = { AudioEffectsController.setVirtualizer(context, it) }
                )
            }
        }
    }
}

@Composable
private fun EffectStrengthRow(
    title: String,
    value: Float,
    accentColor: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector = Icons.Rounded.SurroundSound,
    onChange: (Float) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accentColor,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = Color.White.copy(alpha = 0.86f),
            modifier = Modifier.width(58.dp)
        )
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = 0f..1f,
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = accentColor,
                inactiveTrackColor = Color.White.copy(alpha = 0.18f)
            ),
            modifier = Modifier.weight(1f)
        )
        Text(
            text = "${(value * 100).roundToInt()}%",
            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
            color = Color.White.copy(alpha = 0.78f),
            textAlign = TextAlign.End,
            modifier = Modifier.width(38.dp)
        )
    }
}
