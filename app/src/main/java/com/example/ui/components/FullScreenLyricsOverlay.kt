package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.service.BackgroundMediaController
import com.example.service.BackgroundMediaUiState
import com.example.service.MediaPlaybackMode

/**
 * Dedicated full-screen immersive lyrics experience taking over the entire viewport
 * with lush ambient artwork backdrop, giant editorial lyrics, DstIn edge fade masks,
 * and minimal floating transport controls.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FullScreenLyricsOverlay(
    state: BackgroundMediaUiState,
    primaryAmbient: Color,
    accentAmbient: Color,
    onNotice: (String) -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var dragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("fullscreen_lyrics_overlay")
    ) {
        AmbientPlayerBackdrop(
            artworkBitmap = state.artworkBitmap,
            primaryColor = primaryAmbient,
            accentColor = accentAmbient,
            isPlaying = state.isPlaying,
            dimmed = true
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp)
        ) {
            // Minimal Header: Title / Artist + Like + Exit Fullscreen
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onExit() }
                        .padding(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = state.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 1,
                        modifier = Modifier.basicMarquee()
                    )
                    Text(
                        text = state.subtitle.ifBlank { state.sourceLabel },
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.65f),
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
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = if (state.isCurrentLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = if (state.isCurrentLiked) "取消喜欢" else "喜欢此曲目",
                            tint = if (state.isCurrentLiked) Color(0xFFFF5E84) else Color.White.copy(alpha = 0.78f),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onExit()
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("fullscreen_lyrics_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CloseFullscreen,
                        contentDescription = "退出全屏歌词",
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            // Giant Editorial Synced Lyrics
            SyncedLyricsView(
                lines = state.lrcLines,
                positionMs = state.positionMs,
                accentColor = accentAmbient,
                hasActiveTrack = state.activeUtteranceId != null,
                onNotice = onNotice,
                isFullscreen = true,
                onExitFullscreen = onExit,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )

            // Minimal Floating Progress + Compact Transport Controls
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (state.canSeek) {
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
                            BackgroundMediaController.seekTo((dragFraction * state.durationMs).toLong())
                            dragging = false
                        },
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = Color.White,
                            inactiveTrackColor = Color.White.copy(alpha = 0.22f)
                        ),
                        thumb = {
                            Box(
                                modifier = Modifier
                                    .size(if (dragging) 14.dp else 10.dp)
                                    .clip(CircleShape)
                                    .background(Color.White)
                            )
                        },
                        track = { sliderState ->
                            val frac = sliderState.value.coerceIn(0f, 1f)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.20f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(frac)
                                        .height(3.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.92f))
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(24.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = BackgroundMediaController.formatDurationMs(shownMs),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFeatureSettings = "tnum",
                                fontSize = 11.sp
                            ),
                            color = Color.White.copy(alpha = 0.58f)
                        )
                        Text(
                            text = BackgroundMediaController.formatDurationMs(state.durationMs),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFeatureSettings = "tnum",
                                fontSize = 11.sp
                            ),
                            color = Color.White.copy(alpha = 0.58f)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            BackgroundMediaController.skipToPrevious(context)
                        },
                        enabled = state.queue.isNotEmpty(),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipPrevious,
                            contentDescription = "上一首",
                            tint = if (state.queue.isNotEmpty()) Color.White.copy(alpha = 0.88f) else Color.White.copy(alpha = 0.3f),
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(20.dp))
                    FilledIconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            BackgroundMediaController.togglePlayPause(context)
                        },
                        shape = CircleShape,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = Color.White.copy(alpha = 0.94f),
                            contentColor = Color(0xFF0E1018)
                        ),
                        modifier = Modifier.size(56.dp)
                    ) {
                        if (state.isBuffering) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.2.dp,
                                color = Color(0xFF0E1018)
                            )
                        } else {
                            Icon(
                                imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (state.isPlaying) "暂停" else "播放",
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(20.dp))
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            BackgroundMediaController.skipToNext(context)
                        },
                        enabled = state.queue.isNotEmpty(),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = "下一首",
                            tint = if (state.queue.isNotEmpty()) Color.White.copy(alpha = 0.88f) else Color.White.copy(alpha = 0.3f),
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
            }
        }
    }
}
