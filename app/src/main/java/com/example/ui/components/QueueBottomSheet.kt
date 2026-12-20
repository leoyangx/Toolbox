package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Podcasts
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.audio.LocalArtworkCache
import com.example.service.AudioQueueItem
import com.example.service.AudioRepeatMode
import com.example.service.BackgroundMediaController
import com.example.service.BackgroundMediaUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Full-height (~82%) draggable playback queue bottom sheet supporting:
 * - Viewing many queued tracks at once
 * - Long-press drag-and-drop reordering with live offset & haptic feedback
 * - Swipe-left removal with undo notice
 * - Shuffle/repeat quick toggles and scroll-to-current shortcut
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun QueueBottomSheet(
    state: BackgroundMediaUiState,
    primaryAmbient: Color,
    accentColor: Color,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val listState = rememberLazyListState()

    val queue = state.queue
    val currentQueueState by rememberUpdatedState(queue)
    val itemHeightPx = with(density) { 68.dp.toPx() }

    // Drag-reorder state
    var draggedIndex by remember { mutableIntStateOf(-1) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }

    // Undo removed track state
    var lastRemoved by remember { mutableStateOf<Pair<Int, AudioQueueItem>?>(null) }

    LaunchedEffect(lastRemoved) {
        if (lastRemoved != null) {
            delay(3500L)
            lastRemoved = null
        }
    }

    // Center the active item when opening the queue sheet
    LaunchedEffect(Unit) {
        if (state.queueIndex in queue.indices) {
            listState.scrollToItem((state.queueIndex - 2).coerceAtLeast(0))
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = null,
        containerColor = Color(0xFF10121B),
        modifier = Modifier.testTag("queue_bottom_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.82f)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            primaryAmbient.copy(alpha = 0.42f),
                            Color(0xFF10121B),
                            Color(0xFF0C0D14)
                        )
                    )
                )
        ) {
            // Sheet Grab Handle
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(42.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.32f))
                )
            }

            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 6.dp, top = 4.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "播放队列",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color.White
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = accentColor.copy(alpha = 0.25f),
                        border = BorderStroke(0.6.dp, accentColor.copy(alpha = 0.55f))
                    ) {
                        Text(
                            text = "${queue.size} 首",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                if (queue.size > 6 && state.queueIndex in queue.indices) {
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            scope.launch {
                                listState.animateScrollToItem((state.queueIndex - 2).coerceAtLeast(0))
                            }
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("queue_locate_current_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MyLocation,
                            contentDescription = "定位当前播放",
                            tint = Color.White.copy(alpha = 0.85f)
                        )
                    }
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("queue_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "关闭队列",
                        tint = Color.White.copy(alpha = 0.85f)
                    )
                }
            }

            // Playback Mode Quick Bar + Gesture Hint
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QueueModePill(
                        icon = Icons.Rounded.Shuffle,
                        label = if (state.isShuffle) "随机开" else "随机",
                        active = state.isShuffle,
                        accentColor = accentColor,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            BackgroundMediaController.toggleShuffle()
                        }
                    )
                    QueueModePill(
                        icon = if (state.repeatMode == AudioRepeatMode.ONE) {
                            Icons.Rounded.RepeatOne
                        } else {
                            Icons.Rounded.Repeat
                        },
                        label = state.repeatMode.label,
                        active = state.repeatMode != AudioRepeatMode.OFF,
                        accentColor = accentColor,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            BackgroundMediaController.cycleRepeatMode()
                        }
                    )
                }

                Text(
                    text = "长按拖拽 · 左滑移除",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.48f)
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Undo Removal Banner
            AnimatedVisibility(
                visible = lastRemoved != null,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                lastRemoved?.let { (removedIdx, removedItem) ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White.copy(alpha = 0.14f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "已移除《${removedItem.title}》",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = {
                                    val cur = BackgroundMediaController.state.value.queue.toMutableList()
                                    val insertAt = removedIdx.coerceIn(0, cur.size)
                                    cur.add(insertAt, removedItem)
                                    val newPlayingIdx = cur.indexOfFirst {
                                        it.id == BackgroundMediaController.state.value.activeUtteranceId
                                    }.coerceAtLeast(0)
                                    BackgroundMediaController.replaceQueuePreservingPlayback(cur, newPlayingIdx)
                                    lastRemoved = null
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Undo,
                                    contentDescription = null,
                                    tint = accentColor,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("撤销", color = accentColor, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Track List
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                itemsIndexed(
                    items = queue,
                    key = { _, item -> item.id }
                ) { idx, item ->
                    val isCurrent = idx == state.queueIndex
                    val isDragging = idx == draggedIndex
                    val elevation by animateDpAsState(if (isDragging) 12.dp else 0.dp, label = "queue_drag_elev")
                    val scale by animateFloatAsState(if (isDragging) 1.03f else 1f, label = "queue_drag_scale")
                    val (seedP, seedA) = remember(item.id) {
                        LocalArtworkCache.paletteForSeed(item.id + item.title)
                    }

                    val canRemove = queue.size > 1 && draggedIndex == -1
                    val dismissState = rememberSwipeToDismissBoxState(
                        confirmValueChange = { target ->
                            if (target == SwipeToDismissBoxValue.EndToStart && canRemove) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                lastRemoved = idx to item
                                BackgroundMediaController.removeFromQueue(idx)
                                true
                            } else {
                                false
                            }
                        },
                        positionalThreshold = { totalDistance -> totalDistance * 0.35f }
                    )

                    val rowModifier = Modifier
                        .fillMaxWidth()
                        .zIndex(if (isDragging) 1f else 0f)
                        .graphicsLayer {
                            if (isDragging) {
                                translationY = dragOffsetY
                                scaleX = scale
                                scaleY = scale
                                shadowElevation = elevation.toPx()
                            }
                        }
                        .testTag("queue_item_$idx")

                    SwipeToDismissBox(
                        state = dismissState,
                        enableDismissFromStartToEnd = false,
                        enableDismissFromEndToStart = canRemove,
                        backgroundContent = {
                            val bgColor by animateColorAsState(
                                targetValue = if (dismissState.targetValue == SwipeToDismissBoxValue.EndToStart) {
                                    Color(0xFFD32F2F).copy(alpha = 0.85f)
                                } else {
                                    Color(0xFF9C2525).copy(alpha = 0.45f)
                                },
                                label = "swipe_delete_bg"
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(bgColor)
                                    .padding(end = 20.dp),
                                contentAlignment = Alignment.CenterEnd
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "移除曲目",
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "移除",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                }
                            }
                        },
                        modifier = rowModifier
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = when {
                                isDragging -> Color(0xFF282C42)
                                isCurrent -> accentColor.copy(alpha = 0.24f)
                                else -> Color.White.copy(alpha = 0.06f)
                            },
                            border = when {
                                isDragging -> BorderStroke(1.2.dp, accentColor)
                                isCurrent -> BorderStroke(0.9.dp, accentColor.copy(alpha = 0.65f))
                                else -> BorderStroke(0.5.dp, Color.White.copy(alpha = 0.08f))
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable(enabled = !isDragging) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    BackgroundMediaController.playQueue(context, queue, idx)
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(62.dp)
                                    .padding(start = 10.dp, end = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Artwork Seed Tile / Active Equalizer
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(
                                            Brush.linearGradient(listOf(Color(seedP), Color(seedA)))
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isCurrent) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(Color.Black.copy(alpha = 0.35f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            EqualizerBarsMini(
                                                active = state.isPlaying,
                                                color = Color.White,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    } else {
                                        Icon(
                                            imageVector = when {
                                                item.isLive -> Icons.Rounded.Radio
                                                item.sourceLabel.contains("播客") -> Icons.Rounded.Podcasts
                                                else -> Icons.Rounded.MusicNote
                                            },
                                            contentDescription = null,
                                            tint = Color.White.copy(alpha = 0.9f),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = if (isCurrent) FontWeight.ExtraBold else FontWeight.SemiBold
                                        ),
                                        color = if (isCurrent) Color.White else Color.White.copy(alpha = 0.92f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    val durText = if (item.isLive) {
                                        "直播中"
                                    } else if (item.durationHintMs > 0L) {
                                        BackgroundMediaController.formatDurationMs(item.durationHintMs)
                                    } else {
                                        ""
                                    }
                                    val meta = listOfNotNull(
                                        item.subtitle.takeIf { it.isNotBlank() },
                                        durText.takeIf { it.isNotBlank() }
                                    ).joinToString(" · ")
                                    Text(
                                        text = meta,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                        color = if (isCurrent) Color.White.copy(alpha = 0.78f) else Color.White.copy(alpha = 0.56f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                // Drag handle for long-press reordering (full 48.dp touch target)
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .pointerInput(item.id) {
                                            detectDragGesturesAfterLongPress(
                                                onDragStart = {
                                                    val realIdx = currentQueueState.indexOfFirst { it.id == item.id }
                                                    if (realIdx >= 0) {
                                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                        draggedIndex = realIdx
                                                        dragOffsetY = 0f
                                                    }
                                                },
                                                onDragEnd = {
                                                    draggedIndex = -1
                                                    dragOffsetY = 0f
                                                },
                                                onDragCancel = {
                                                    draggedIndex = -1
                                                    dragOffsetY = 0f
                                                },
                                                onDrag = { change, dragAmount ->
                                                    change.consume()
                                                    if (draggedIndex < 0) return@detectDragGesturesAfterLongPress
                                                    dragOffsetY += dragAmount.y
                                                    val threshold = itemHeightPx * 0.65f
                                                    val sizeNow = currentQueueState.size
                                                    if (dragOffsetY > threshold && draggedIndex < sizeNow - 1) {
                                                        val to = draggedIndex + 1
                                                        BackgroundMediaController.moveInQueue(draggedIndex, to)
                                                        draggedIndex = to
                                                        dragOffsetY -= itemHeightPx
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    } else if (dragOffsetY < -threshold && draggedIndex > 0) {
                                                        val to = draggedIndex - 1
                                                        BackgroundMediaController.moveInQueue(draggedIndex, to)
                                                        draggedIndex = to
                                                        dragOffsetY += itemHeightPx
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    }
                                                }
                                            )
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DragHandle,
                                        contentDescription = "长按拖拽排序",
                                        tint = if (isDragging) accentColor else Color.White.copy(alpha = 0.45f),
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QueueModePill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    accentColor: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (active) accentColor.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.08f),
        border = BorderStroke(
            0.7.dp,
            if (active) accentColor.copy(alpha = 0.68f) else Color.White.copy(alpha = 0.14f)
        ),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (active) Color.White else Color.White.copy(alpha = 0.72f),
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = if (active) Color.White else Color.White.copy(alpha = 0.8f)
            )
        }
    }
}
