package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import com.example.model.ToolSpec
import com.example.service.BackgroundMediaUiState
import kotlin.math.PI
import kotlin.math.sin

/**
 * Animated waveform bars for live music cards and active status previews.
 */
@Composable
fun AnimatedMiniWaveform(
    active: Boolean,
    color: Color,
    barCount: Int = 7,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "bento_wave")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "bento_wave_phase"
    )
    Canvas(modifier = modifier) {
        val gap = 3.dp.toPx()
        val bw = ((size.width - gap * (barCount - 1)) / barCount).coerceAtLeast(2f)
        for (i in 0 until barCount) {
            val hFrac = if (active) {
                0.24f + 0.72f * ((sin(phase * 1.4f + i * 0.9f) + 1f) / 2f)
            } else {
                val base = listOf(0.32f, 0.56f, 0.82f, 0.48f, 0.90f, 0.42f, 0.65f)
                base[i % base.size]
            }
            val bh = (size.height * hFrac).coerceAtLeast(4f)
            drawRoundRect(
                color = color.copy(alpha = if (active) 0.92f else 0.55f),
                topLeft = Offset(i * (bw + gap), (size.height - bh) / 2f),
                size = Size(bw, bh),
                cornerRadius = CornerRadius(bw / 2f, bw / 2f)
            )
        }
    }
}

/**
 * Full-width expressive "live" Bento card showcasing the Music & Radio player.
 * Adapts its gradient and preview state live to whatever is playing or paused.
 */
@Composable
fun LiveAudioHeroCard(
    mediaState: BackgroundMediaUiState,
    onOpenPlayer: () -> Unit,
    onTogglePlayPause: () -> Unit,
    hapticEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val hasActive = mediaState.hasActiveMedia
    val basePrimary = if (hasActive) Color(mediaState.primaryColorArgb) else Color(0xFF2B3278)
    val baseAccent = if (hasActive) Color(mediaState.accentColorArgb) else Color(0xFF8B5CF6)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .clickable {
                if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onOpenPlayer()
            }
            .testTag("bento_live_audio_hero"),
        shape = RoundedCornerShape(24.dp),
        color = basePrimary,
        shadowElevation = 3.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            basePrimary,
                            baseAccent.copy(alpha = 0.88f),
                            Color(0xFF15192E)
                        )
                    )
                )
        ) {
            // Subtle vinyl-arc background motif
            Canvas(modifier = Modifier.matchParentSize()) {
                val c = Offset(size.width * 0.92f, size.height * 0.5f)
                drawCircle(
                    color = Color.White.copy(alpha = 0.08f),
                    radius = size.height * 0.95f,
                    center = c,
                    style = Stroke(width = 1.5.dp.toPx())
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.06f),
                    radius = size.height * 0.65f,
                    center = c,
                    style = Stroke(width = 1.dp.toPx())
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Music emblem + live wave ring
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    if (hasActive) {
                        EqualizerBarsMini(
                            active = mediaState.isPlaying,
                            color = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (mediaState.isLive && hasActive) {
                                Color(0xFFE53935).copy(alpha = 0.9f)
                            } else {
                                Color.White.copy(alpha = 0.2f)
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (mediaState.isLive && hasActive) Icons.Rounded.Radio else Icons.Rounded.GraphicEq,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = when {
                                        mediaState.isLive && hasActive -> "LIVE 直播"
                                        mediaState.isPlaying -> "正在播放"
                                        mediaState.isPaused -> "已暂停"
                                        else -> "特色精选"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = Color.White
                                )
                            }
                        }

                        AnimatedMiniWaveform(
                            active = mediaState.isPlaying,
                            color = Color.White,
                            barCount = 6,
                            modifier = Modifier
                                .width(34.dp)
                                .height(14.dp)
                        )
                    }

                    Text(
                        text = if (hasActive) mediaState.title else "音乐与全球电台",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (hasActive) {
                            mediaState.subtitle.ifBlank { "轻点进入黑胶播放页" }
                        } else {
                            "黑胶沉浸 · 同步歌词 · 均衡器 · 全球频道"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Right action: quick play/pause when active, else arrow capsule
                if (hasActive) {
                    Surface(
                        shape = CircleShape,
                        color = Color.White,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(44.dp)
                            .clip(CircleShape)
                            .clickable {
                                if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onTogglePlayPause()
                            }
                            .testTag("bento_live_audio_toggle")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (mediaState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (mediaState.isPlaying) "暂停" else "播放",
                                tint = Color(0xFF141726),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                } else {
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.2f),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = "打开音乐播放器",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Compact expressive Bento card for standout tools (e.g., Dictionary, RSS, Calculator+, HN).
 */
@Composable
fun BentoFeatureCard(
    title: String,
    subtitle: String,
    badgeLabel: String,
    accentColor: Color,
    icon: ImageVector,
    onClick: () -> Unit,
    hapticEnabled: Boolean = true,
    testTag: String? = null,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .clickable {
                if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.9.dp, accentColor.copy(alpha = 0.26f)),
        shadowElevation = 1.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(
                            accentColor.copy(alpha = 0.14f),
                            accentColor.copy(alpha = 0.03f),
                            Color.Transparent
                        )
                    )
                )
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                drawCircle(
                    color = accentColor.copy(alpha = 0.11f),
                    radius = 44.dp.toPx(),
                    center = Offset(size.width * 0.92f, size.height * 0.12f)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(accentColor.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = accentColor.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = badgeLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = accentColor,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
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
}

/**
 * Expressive 2-column Bento Category Tile with rich accent aura, decorative geometry,
 * max 2 badges, and concise preview chips.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BentoCategoryTile(
    title: String,
    subtitle: String,
    badges: List<String>,
    previewChips: List<String>,
    accentColor: Color,
    icon: ImageVector,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.9.dp, accentColor.copy(alpha = 0.24f)),
        shadowElevation = 1.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            accentColor.copy(alpha = 0.11f),
                            accentColor.copy(alpha = 0.02f),
                            Color.Transparent
                        )
                    )
                )
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                drawCircle(
                    color = accentColor.copy(alpha = 0.09f),
                    radius = 52.dp.toPx(),
                    center = Offset(size.width * 0.96f, size.height * 0.06f)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(accentColor.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    badges.firstOrNull()?.let { firstBadge ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(accentColor.copy(alpha = 0.15f))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = firstBadge,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = accentColor,
                                maxLines = 1
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        badges.getOrNull(1)?.let { second ->
                            Text(
                                text = second,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    previewChips.take(3).forEach { label ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                                .padding(horizontal = 7.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Unobtrusive horizontal cross-tool discovery strip ("顺手试试 / 关联探索").
 */
@Composable
fun RelatedToolsStrip(
    title: String = "关联探索",
    tools: List<ToolSpec>,
    onOpenTool: (ToolSpec) -> Unit,
    hapticEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    if (tools.isEmpty()) return
    val haptic = LocalHapticFeedback.current

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(tools, key = { "related_${it.id.key}" }) { tool ->
                val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
                val isLowLumTint = tool.tintColor.luminance() < 0.24f
                val accentColor = if (isDark && isLowLumTint) Color(0xFF8FA2C2) else tool.tintColor
                val iconTint = if (isDark && isLowLumTint) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.92f) else tool.tintColor

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(0.8.dp, accentColor.copy(alpha = if (isDark) 0.26f else 0.24f)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onOpenTool(tool)
                        }
                        .testTag("related_tool_${tool.id.key}")
                ) {
                    Row(
                        modifier = Modifier
                            .height(48.dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(accentColor.copy(alpha = if (isDark) 0.14f else 0.08f), Color.Transparent)
                                )
                            )
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(accentColor.copy(alpha = if (isDark) 0.20f else 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = tool.icon,
                                contentDescription = null,
                                tint = iconTint,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Column {
                            Text(
                                text = tool.title,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Data model for each slide in the Home screen Featured Spotlight Carousel.
 */
data class FeaturedSpotlightSlide(
    val tool: ToolSpec,
    val title: String,
    val subtitle: String,
    val badgeLabel: String,
    val icon: ImageVector,
    val primaryColor: Color,
    val accentColor: Color,
    val isLiveAudio: Boolean = false
)

/**
 * Single wide auto-advancing Bento spotlight carousel with smooth lightweight transitions,
 * pause-on-touch/drag, live audio reactivity on the music slide, and minimal dot indicators.
 */
@Composable
fun FeaturedSpotlightCarousel(
    slides: List<FeaturedSpotlightSlide>,
    mediaState: BackgroundMediaUiState,
    onOpenTool: (ToolSpec) -> Unit,
    onToggleAudioPlayPause: () -> Unit,
    hapticEnabled: Boolean = true,
    autoAdvanceMs: Long = 4000L,
    modifier: Modifier = Modifier
) {
    if (slides.isEmpty()) return
    val haptic = LocalHapticFeedback.current
    val pagerState = rememberPagerState(pageCount = { slides.size })
    val isDragged by pagerState.interactionSource.collectIsDraggedAsState()
    var isPressed by remember { mutableStateOf(false) }

    LaunchedEffect(pagerState, slides.size, isDragged, isPressed, pagerState.isScrollInProgress) {
        if (slides.size <= 1 || isDragged || isPressed || pagerState.isScrollInProgress) {
            return@LaunchedEffect
        }
        delay(autoAdvanceMs)
        val next = (pagerState.currentPage + 1) % slides.size
        pagerState.animateScrollToPage(
            page = next,
            animationSpec = tween(durationMillis = 360)
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("featured_spotlight_carousel"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        HorizontalPager(
            state = pagerState,
            pageSpacing = 12.dp,
            beyondViewportPageCount = 1,
            modifier = Modifier
                .fillMaxWidth()
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            isPressed = event.changes.any { it.pressed }
                        }
                    }
                }
        ) { page ->
            val slide = slides[page]
            val liveActive = slide.isLiveAudio && mediaState.hasActiveMedia
            val basePrimary = if (liveActive) Color(mediaState.primaryColorArgb) else slide.primaryColor
            val baseAccent = if (liveActive) Color(mediaState.accentColorArgb) else slide.accentColor

            val badgeText = when {
                slide.isLiveAudio && mediaState.isLive && mediaState.hasActiveMedia -> "LIVE 直播"
                slide.isLiveAudio && mediaState.isPlaying -> "正在播放"
                slide.isLiveAudio && mediaState.isPaused -> "已暂停"
                else -> slide.badgeLabel
            }
            val displayTitle = if (liveActive) mediaState.title else slide.title
            val displaySubtitle = if (liveActive) {
                mediaState.subtitle.ifBlank { slide.subtitle }
            } else {
                slide.subtitle
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .clickable {
                        if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenTool(slide.tool)
                    }
                    .testTag("spotlight_card_${slide.tool.id.key}"),
                shape = RoundedCornerShape(22.dp),
                color = basePrimary,
                shadowElevation = 2.dp
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    basePrimary,
                                    baseAccent.copy(alpha = 0.86f),
                                    Color(0xFF14182B)
                                )
                            )
                        )
                ) {
                    // Subtle concentric arc motif on right side
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val c = Offset(size.width * 0.92f, size.height * 0.5f)
                        drawCircle(
                            color = Color.White.copy(alpha = 0.08f),
                            radius = size.height * 0.95f,
                            center = c,
                            style = Stroke(width = 1.4.dp.toPx())
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.06f),
                            radius = size.height * 0.64f,
                            center = c,
                            style = Stroke(width = 1.dp.toPx())
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(92.dp)
                            .padding(horizontal = 15.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(13.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(15.dp))
                                .background(Color.White.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (liveActive) {
                                EqualizerBarsMini(
                                    active = mediaState.isPlaying,
                                    color = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = slide.icon,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(25.dp)
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (slide.isLiveAudio && mediaState.isLive && mediaState.hasActiveMedia) {
                                        Color(0xFFE53935).copy(alpha = 0.90f)
                                    } else {
                                        Color.White.copy(alpha = 0.20f)
                                    }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (slide.isLiveAudio) {
                                                if (mediaState.isLive && mediaState.hasActiveMedia) Icons.Rounded.Radio else Icons.Rounded.GraphicEq
                                            } else {
                                                Icons.Rounded.AutoAwesome
                                            },
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(11.dp)
                                        )
                                        Text(
                                            text = badgeText,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = Color.White,
                                            maxLines = 1
                                        )
                                    }
                                }
                                if (slide.isLiveAudio) {
                                    AnimatedMiniWaveform(
                                        active = mediaState.isPlaying,
                                        color = Color.White,
                                        barCount = 6,
                                        modifier = Modifier
                                            .width(32.dp)
                                            .height(13.dp)
                                    )
                                }
                            }

                            Text(
                                text = displayTitle,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = displaySubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.78f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (liveActive) {
                            Surface(
                                shape = CircleShape,
                                color = Color.White,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onToggleAudioPlayPause()
                                    }
                                    .testTag("spotlight_audio_toggle")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (mediaState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = if (mediaState.isPlaying) "暂停" else "播放",
                                        tint = Color(0xFF141726),
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                            }
                        } else {
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.20f),
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = "打开${slide.title}",
                                        tint = Color.White,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Minimal animated capsule dot indicator
        if (slides.size > 1) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.testTag("featured_spotlight_indicators")
            ) {
                repeat(slides.size) { idx ->
                    val selected = pagerState.currentPage == idx
                    val dotWidth by animateDpAsState(
                        targetValue = if (selected) 18.dp else 6.dp,
                        animationSpec = tween(durationMillis = 200),
                        label = "spotlight_dot_w_$idx"
                    )
                    Box(
                        modifier = Modifier
                            .height(5.dp)
                            .width(dotWidth)
                            .clip(RoundedCornerShape(999.dp))
                            .background(
                                if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.30f)
                                }
                            )
                    )
                }
            }
        }
    }
}
