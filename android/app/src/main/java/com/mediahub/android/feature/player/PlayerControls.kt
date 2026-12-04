package com.mediahub.android.feature.player

import android.app.Activity
import android.content.Context
import android.media.AudioManager
import android.os.SystemClock
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import com.composables.icons.lucide.ArrowLeft
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Maximize
import com.composables.icons.lucide.Pause
import com.composables.icons.lucide.PictureInPicture2
import com.composables.icons.lucide.Play
import com.composables.icons.lucide.RotateCcw
import com.composables.icons.lucide.RotateCw
import com.composables.icons.lucide.Settings2
import com.composables.icons.lucide.Sun
import com.composables.icons.lucide.Volume2
import com.composables.icons.lucide.VolumeX
import com.mediahub.android.core.designsystem.MediaHubColors
import com.mediahub.android.core.designsystem.MediaHubIcon
import com.mediahub.android.core.designsystem.MediaHubPlaybackSlider
import com.mediahub.android.core.designsystem.MediaHubShapes
import com.mediahub.android.core.designsystem.MediaHubText
import com.mediahub.android.feature.library.formatPlaybackPosition
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class DragGestureMode {
    NONE,
    HORIZONTAL_SEEK,
    VERTICAL_BRIGHTNESS,
    VERTICAL_VOLUME,
}


/**
 * Top control bar with title, subtle stream tag, aspect ratio toggle, orientation toggle and PiP.
 */
@androidx.annotation.OptIn(UnstableApi::class)
@Composable
internal fun PlayerTopBar(
    title: String,
    aspectRatio: PlayerAspectRatio,
    isTvMode: Boolean,
    onOpenAspectRatio: () -> Unit,
    actions: PlayerActions,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = 0.85f),
                        Color.Black.copy(alpha = 0.40f),
                        Color.Transparent,
                    ),
                ),
            )
            .statusBarsPadding()
            .padding(horizontal = 18.dp, vertical = 10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PlayerIconButton(
                imageVector = Lucide.ArrowLeft,
                contentDescription = "返回",
                onClick = actions.onBack,
                modifier = Modifier.size(48.dp),
                iconSize = 20.dp,
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 4.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                MediaHubText(
                    text = title,
                    color = MediaHubColors.TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            PlayerChipButton(
                label = aspectRatio.label,
                onClick = onOpenAspectRatio,
            )

            if (!isTvMode) {
                PlayerIconButton(
                    imageVector = Lucide.Maximize,
                    contentDescription = "旋转屏幕",
                    onClick = actions.onToggleOrientation,
                    modifier = Modifier.size(48.dp),
                    iconSize = 18.dp,
                )

                PlayerIconButton(
                    imageVector = Lucide.PictureInPicture2,
                    contentDescription = "进入画中画",
                    onClick = actions.onEnterPictureInPicture,
                    modifier = Modifier.size(48.dp),
                    iconSize = 18.dp,
                )
            }
        }
    }
}

/**
 * Center playback controls.
 */
@Composable
internal fun PlayerCenterControls(
    controller: MediaController,
    modifier: Modifier = Modifier,
    playFocusRequester: FocusRequester = remember { FocusRequester() },
    onUserInteraction: () -> Unit,
) {
    var isPlaying by remember { mutableStateOf(controller.isPlaying) }
    var playFocused by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current

    DisposableEffect(controller) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }
        }
        controller.addListener(listener)
        onDispose { controller.removeListener(listener) }
    }

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(28.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PlayerIconButton(
            imageVector = Lucide.RotateCcw,
            contentDescription = "后退 10 秒",
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onUserInteraction()
                controller.seekBack()
            },
            modifier = Modifier.size(48.dp),
            iconSize = 22.dp,
        )

        Box(
            modifier = Modifier
                .size(58.dp)
                .focusRequester(playFocusRequester)
                .onFocusChanged { playFocused = it.isFocused }
                .clip(CircleShape)
                .background(MediaHubColors.Accent)
                .then(
                    if (playFocused) {
                        Modifier.border(3.dp, PlayerFocusBorderColor, CircleShape)
                    } else {
                        Modifier
                    },
                )
                .clickable(
                    role = Role.Button,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onUserInteraction()
                        controller.playWhenReady = !controller.playWhenReady
                    },
                )
                .semantics { contentDescription = if (isPlaying) "暂停" else "播放" },
            contentAlignment = Alignment.Center,
        ) {
            MediaHubIcon(
                imageVector = if (isPlaying) Lucide.Pause else Lucide.Play,
                contentDescription = if (isPlaying) "暂停" else "播放",
                tint = MediaHubColors.OnAccent,
                modifier = Modifier.size(28.dp),
            )
        }

        PlayerIconButton(
            imageVector = Lucide.RotateCw,
            contentDescription = "前进 10 秒",
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onUserInteraction()
                controller.seekForward()
            },
            modifier = Modifier.size(48.dp),
            iconSize = 22.dp,
        )
    }
}

/**
 * Bottom controls bar with sleek full-width scrubber and clean right-aligned utility pills.
 */
@androidx.annotation.OptIn(UnstableApi::class)
@Composable
internal fun PlayerBottomControls(
    controller: MediaController,
    onOpenSpeedDialog: () -> Unit,
    onOpenTracks: () -> Unit,
    modifier: Modifier = Modifier,
    onUserInteraction: () -> Unit,
) {
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var bufferedPositionMs by remember { mutableLongStateOf(0L) }
    var isPlaying by remember { mutableStateOf(controller.isPlaying) }
    var currentSpeed by remember { mutableFloatStateOf(controller.playbackParameters.speed) }

    // Anti-bounce seek synchronization state
    var pendingSeekTargetMs by remember { mutableStateOf<Long?>(null) }
    var pendingSeekTimestamp by remember { mutableLongStateOf(0L) }
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubFraction by remember { mutableFloatStateOf(0f) }
    val haptic = LocalHapticFeedback.current

    DisposableEffect(controller) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlaybackParametersChanged(playbackParameters: androidx.media3.common.PlaybackParameters) {
                currentSpeed = playbackParameters.speed
            }
        }
        controller.addListener(listener)
        onDispose { controller.removeListener(listener) }
    }

    // Periodic state updater with seek-lock guard
    LaunchedEffect(controller) {
        while (isActive) {
            if (!isScrubbing) {
                val realPosition = controller.currentPosition.coerceAtLeast(0L)
                val duration = controller.duration
                durationMs = if (duration == C.TIME_UNSET || duration < 0L) 0L else duration
                bufferedPositionMs = controller.bufferedPosition.coerceAtLeast(0L)
                isPlaying = controller.isPlaying

                val pending = pendingSeekTargetMs
                if (pending != null) {
                    val elapsed = SystemClock.uptimeMillis() - pendingSeekTimestamp
                    if (abs(realPosition - pending) < 1_500L || elapsed > 2_000L) {
                        pendingSeekTargetMs = null
                        positionMs = realPosition
                    } else {
                        positionMs = pending
                    }
                } else {
                    positionMs = realPosition
                }
            }
            delay(200)
        }
    }

    val displayPositionMs = when {
        isScrubbing && durationMs > 0L -> (scrubFraction * durationMs).toLong().coerceIn(0L, durationMs)
        pendingSeekTargetMs != null -> pendingSeekTargetMs!!
        else -> positionMs
    }

    val playbackFraction = if (durationMs > 0L) {
        (displayPositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    val bufferedFraction = if (durationMs > 0L) {
        (bufferedPositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Column(
        modifier = modifier
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.Black.copy(alpha = 0.50f),
                        Color.Black.copy(alpha = 0.90f),
                    ),
                ),
            )
            .navigationBarsPadding()
            .padding(horizontal = 22.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Floating Time Preview Bubble (When dragging scrubber)
        if (isScrubbing && durationMs > 0L) {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .clip(MediaHubShapes.Control)
                        .background(MediaHubColors.Surface.copy(alpha = 0.94f))
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        MediaHubText(
                            text = formatPlaybackPosition(displayPositionMs),
                            color = MediaHubColors.Accent,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        MediaHubText(
                            text = "/",
                            color = MediaHubColors.TextMuted,
                            fontSize = 13.sp,
                        )
                        MediaHubText(
                            text = formatPlaybackPosition(durationMs),
                            color = MediaHubColors.TextSecondary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }
        }

        // Row 1: Time Readouts & Scrubber Track
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            MediaHubText(
                text = formatPlaybackPosition(displayPositionMs),
                color = MediaHubColors.TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.widthIn(min = 45.dp),
            )

            MediaHubPlaybackSlider(
                value = playbackFraction,
                onValueChange = { fraction ->
                    onUserInteraction()
                    isScrubbing = true
                    scrubFraction = fraction
                },
                onValueChangeFinished = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onUserInteraction()
                    if (durationMs > 0L) {
                        val targetMs = (scrubFraction * durationMs).toLong().coerceIn(0L, durationMs)
                        pendingSeekTargetMs = targetMs
                        pendingSeekTimestamp = SystemClock.uptimeMillis()
                        positionMs = targetMs
                        controller.seekTo(targetMs)
                    }
                    isScrubbing = false
                },
                enabled = durationMs > 0L,
                bufferedFraction = bufferedFraction,
                isScrubbing = isScrubbing,
                modifier = Modifier.weight(1f),
            )

            MediaHubText(
                text = if (durationMs > 0L) formatPlaybackPosition(durationMs) else "--:--",
                color = MediaHubColors.TextSecondary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Normal,
                modifier = Modifier.widthIn(min = 45.dp),
            )
        }

        // Row 2: Secondary Quick Actions Row (Streamlined, No duplicate buttons)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PlayerChipButton(
                    label = if (currentSpeed == 1.0f) "倍速" else "${currentSpeed}x",
                    onClick = {
                        onUserInteraction()
                        onOpenSpeedDialog()
                    },
                )

                PlayerChipButton(
                    label = "音轨/字幕",
                    icon = Lucide.Settings2,
                    onClick = {
                        onUserInteraction()
                        onOpenTracks()
                    },
                )
            }
        }
    }
}

/**
 * Fullscreen Gesture Handling Layer:
 * - Horizontal drag anywhere: Fast forward / fast rewind video seeking
 * - Left vertical drag: Screen brightness
 * - Right vertical drag: Device volume
 * - Double tap left/right/center: Jump 10s back / Jump 10s forward / Play-Pause
 * - Single tap: Toggle controls
 */
@Composable
internal fun PlayerGestureLayer(
    controller: MediaController,
    isLocked: Boolean,
    onSingleTap: () -> Unit,
    onDoubleTapLeft: () -> Unit,
    onDoubleTapRight: () -> Unit,
    onDoubleTapCenter: () -> Unit,
    onBrightnessChange: (Float) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onSeekPreview: (SeekGestureState) -> Unit,
    onSeekCommit: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current

    Box(
        modifier = modifier
            .pointerInput(isLocked) {
                detectTapGestures(
                    onTap = { onSingleTap() },
                    onDoubleTap = { offset ->
                        if (isLocked) {
                            onSingleTap()
                            return@detectTapGestures
                        }
                        val width = size.width
                        when {
                            offset.x < width * 0.35f -> onDoubleTapLeft()
                            offset.x > width * 0.65f -> onDoubleTapRight()
                            else -> onDoubleTapCenter()
                        }
                    },
                )
            }
            .pointerInput(isLocked, controller) {
                if (isLocked) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val downX = down.position.x
                    val downY = down.position.y
                    val screenWidth = size.width.toFloat()
                    val screenHeight = size.height.toFloat()
                    val isLeftSide = downX < screenWidth * 0.5f
                    val touchSlop = viewConfiguration.touchSlop

                    var dragMode = DragGestureMode.NONE
                    val durationMs = if (controller.duration == C.TIME_UNSET || controller.duration < 0L) 0L else controller.duration
                    var initialSeekMs = controller.currentPosition.coerceAtLeast(0L)
                    var targetSeekMs = initialSeekMs
                    var initialBrightness = getWindowBrightness(context)
                    var initialVolume = getDeviceVolumeFraction(context)

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull() ?: break
                        if (!change.pressed) {
                            if (dragMode == DragGestureMode.HORIZONTAL_SEEK) {
                                onSeekCommit(targetSeekMs)
                            }
                            break
                        }

                        val currentX = change.position.x
                        val currentY = change.position.y
                        val totalDx = currentX - downX
                        val totalDy = currentY - downY

                        if (dragMode == DragGestureMode.NONE) {
                            if (abs(totalDx) > touchSlop || abs(totalDy) > touchSlop) {
                                if (abs(totalDx) > abs(totalDy)) {
                                    dragMode = DragGestureMode.HORIZONTAL_SEEK
                                    initialSeekMs = controller.currentPosition.coerceAtLeast(0L)
                                    targetSeekMs = initialSeekMs
                                } else {
                                    if (isLeftSide) {
                                        dragMode = DragGestureMode.VERTICAL_BRIGHTNESS
                                        initialBrightness = getWindowBrightness(context)
                                    } else {
                                        dragMode = DragGestureMode.VERTICAL_VOLUME
                                        initialVolume = getDeviceVolumeFraction(context)
                                    }
                                }
                            }
                        }

                        if (dragMode != DragGestureMode.NONE) {
                            change.consume()
                            when (dragMode) {
                                DragGestureMode.HORIZONTAL_SEEK -> {
                                    if (durationMs > 0L) {
                                        val seekRangeMs = (durationMs.toFloat() * 0.20f).coerceIn(90_000f, 300_000f)
                                        val deltaFraction = totalDx / screenWidth
                                        val deltaMs = (deltaFraction * seekRangeMs).toLong()
                                        targetSeekMs = (initialSeekMs + deltaMs).coerceIn(0L, durationMs)
                                        onSeekPreview(
                                            SeekGestureState(
                                                targetMs = targetSeekMs,
                                                deltaMs = deltaMs,
                                                durationMs = durationMs,
                                            ),
                                        )
                                    }
                                }
                                DragGestureMode.VERTICAL_BRIGHTNESS -> {
                                    val deltaFraction = -totalDy / screenHeight
                                    val newBrightness = (initialBrightness + deltaFraction).coerceIn(0.01f, 1.0f)
                                    onBrightnessChange(newBrightness)
                                }
                                DragGestureMode.VERTICAL_VOLUME -> {
                                    val deltaFraction = -totalDy / screenHeight
                                    val newVolume = (initialVolume + deltaFraction).coerceIn(0.0f, 1.0f)
                                    onVolumeChange(newVolume)
                                }
                                DragGestureMode.NONE -> Unit
                            }
                        }
                    }
                }
            },
    )
}

/**
 * Double Tap Visual Arc Flash Overlay (YouTube / Bilibili style side ripple arcs).
 */
@Composable
internal fun PlayerDoubleTapFlashOverlay(flashSide: String?) {
    AnimatedVisibility(
        visible = flashSide != null,
        enter = fadeIn(tween(100)) + scaleIn(initialScale = 0.9f),
        exit = fadeOut(tween(400)) + scaleOut(targetScale = 1.1f),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            when (flashSide) {
                "left" -> {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(0.32f)
                            .align(Alignment.CenterStart)
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        MediaHubColors.Accent.copy(alpha = 0.28f),
                                        Color.Transparent,
                                    ),
                                ),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            MediaHubIcon(
                                imageVector = Lucide.RotateCcw,
                                contentDescription = null,
                                tint = MediaHubColors.TextPrimary,
                                modifier = Modifier.size(34.dp),
                            )
                            MediaHubText(
                                text = "-10 秒",
                                color = MediaHubColors.TextPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }

                "right" -> {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(0.32f)
                            .align(Alignment.CenterEnd)
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        MediaHubColors.Accent.copy(alpha = 0.28f),
                                    ),
                                ),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            MediaHubIcon(
                                imageVector = Lucide.RotateCw,
                                contentDescription = null,
                                tint = MediaHubColors.TextPrimary,
                                modifier = Modifier.size(34.dp),
                            )
                            MediaHubText(
                                text = "+10 秒",
                                color = MediaHubColors.TextPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }

                "center" -> {
                    Box(
                        modifier = Modifier
                            .size(86.dp)
                            .align(Alignment.Center)
                            .clip(CircleShape)
                            .background(MediaHubColors.Accent.copy(alpha = 0.92f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        MediaHubIcon(
                            imageVector = Lucide.Play,
                            contentDescription = null,
                            tint = MediaHubColors.OnAccent,
                            modifier = Modifier.size(38.dp),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Edge-Pinned Slim Vertical Pill HUDs for Brightness (Left) and Volume (Right).
 * Completely safe from blocking movie subtitles.
 */
@Composable
internal fun PlayerEdgeHuds(
    brightness: Float?,
    volume: Float?,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier) {
        // Left Edge: Slim Brightness Vertical Pill
        AnimatedVisibility(
            visible = brightness != null,
            enter = fadeIn() + slideInHorizontally(initialOffsetX = { -it }),
            exit = fadeOut() + slideOutHorizontally(targetOffsetX = { -it }),
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 24.dp),
        ) {
            if (brightness != null) {
                Column(
                    modifier = Modifier
                        .width(48.dp)
                        .height(150.dp)
                        .clip(MediaHubShapes.Nav)
                        .background(MediaHubColors.Surface.copy(alpha = 0.92f))
                        .padding(vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    MediaHubIcon(
                        imageVector = Lucide.Sun,
                        contentDescription = null,
                        tint = MediaHubColors.Warning,
                        modifier = Modifier.size(18.dp),
                    )

                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .height(72.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(MediaHubColors.NeutralContainer),
                        contentAlignment = Alignment.BottomCenter,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(brightness.coerceIn(0f, 1f))
                                .background(MediaHubColors.Warning),
                        )
                    }

                    MediaHubText(
                        text = "${(brightness * 100).roundToInt()}%",
                        color = MediaHubColors.TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }

        // Right Edge: Slim Volume Vertical Pill
        AnimatedVisibility(
            visible = volume != null,
            enter = fadeIn() + slideInHorizontally(initialOffsetX = { it }),
            exit = fadeOut() + slideOutHorizontally(targetOffsetX = { it }),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 24.dp),
        ) {
            if (volume != null) {
                Column(
                    modifier = Modifier
                        .width(48.dp)
                        .height(150.dp)
                        .clip(MediaHubShapes.Nav)
                        .background(MediaHubColors.Surface.copy(alpha = 0.92f))
                        .padding(vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    MediaHubIcon(
                        imageVector = if (volume <= 0.01f) Lucide.VolumeX else Lucide.Volume2,
                        contentDescription = null,
                        tint = MediaHubColors.Accent,
                        modifier = Modifier.size(18.dp),
                    )

                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .height(72.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(MediaHubColors.NeutralContainer),
                        contentAlignment = Alignment.BottomCenter,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(volume.coerceIn(0f, 1f))
                                .background(MediaHubColors.Accent),
                        )
                    }

                    MediaHubText(
                        text = "${(volume * 100).roundToInt()}%",
                        color = MediaHubColors.TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

/**
 * Center HUD overlay for Horizontal Swipe Seek Gesture.
 */
@Composable
internal fun PlayerCenterSeekHud(
    seekState: SeekGestureState?,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = seekState != null,
        enter = fadeIn() + scaleIn(initialScale = 0.9f),
        exit = fadeOut() + scaleOut(targetScale = 0.9f),
        modifier = modifier,
    ) {
        if (seekState != null) {
            Box(
                modifier = Modifier
                    .clip(MediaHubShapes.Card)
                    .background(MediaHubColors.Surface.copy(alpha = 0.94f))
                    .padding(horizontal = 26.dp, vertical = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.widthIn(min = 200.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        MediaHubIcon(
                            imageVector = if (seekState.deltaMs >= 0) Lucide.RotateCw else Lucide.RotateCcw,
                            contentDescription = null,
                            tint = MediaHubColors.Accent,
                            modifier = Modifier.size(20.dp),
                        )
                        MediaHubText(
                            text = formatDeltaTime(seekState.deltaMs),
                            color = MediaHubColors.Accent,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        MediaHubText(
                            text = formatPlaybackPosition(seekState.targetMs),
                            color = MediaHubColors.TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        MediaHubText(
                            text = "/",
                            color = MediaHubColors.TextMuted,
                            fontSize = 13.sp,
                        )
                        MediaHubText(
                            text = formatPlaybackPosition(seekState.durationMs),
                            color = MediaHubColors.TextSecondary,
                            fontSize = 13.sp,
                        )
                    }

                    val progressFraction = if (seekState.durationMs > 0L) {
                        (seekState.targetMs.toFloat() / seekState.durationMs.toFloat()).coerceIn(0f, 1f)
                    } else 0f
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(MediaHubColors.NeutralContainer),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progressFraction)
                                .fillMaxHeight()
                                .background(MediaHubColors.Accent),
                        )
                    }
                }
            }
        }
    }
}


// 播放器遥控器/键盘焦点描边与全端统一薄荷绿高亮色保持一致
internal val PlayerFocusBorderColor = MediaHubColors.FocusRing

@Composable
internal fun PlayerIconButton(
    imageVector: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconSize: androidx.compose.ui.unit.Dp = 20.dp,
) {
    var focused by remember { mutableStateOf(false) }
    Box(
        modifier = modifier
            .onFocusChanged { focused = it.isFocused }
            .clip(CircleShape)
            .background(MediaHubColors.SurfaceHigh.copy(alpha = 0.92f))
            .then(
                if (focused) {
                    Modifier.border(2.5.dp, PlayerFocusBorderColor, CircleShape)
                } else {
                    Modifier
                },
            )
            .semantics { this.contentDescription = contentDescription }
            .clickable(
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        MediaHubIcon(
            imageVector = imageVector,
            contentDescription = contentDescription,
            tint = MediaHubColors.TextPrimary,
            modifier = Modifier.size(iconSize),
        )
    }
}

@Composable
internal fun PlayerChipButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    emphasized: Boolean = false,
) {
    var focused by remember { mutableStateOf(false) }
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .onFocusChanged { focused = it.isFocused }
            .clip(MediaHubShapes.Chip)
            .background(if (emphasized) MediaHubColors.Accent else MediaHubColors.SurfaceHigh.copy(alpha = 0.92f))
            .then(
                if (focused) {
                    Modifier.border(2.5.dp, PlayerFocusBorderColor, MediaHubShapes.Chip)
                } else {
                    Modifier
                },
            )
            .clickable(
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 14.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (icon != null) {
                MediaHubIcon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (emphasized) MediaHubColors.OnAccent else MediaHubColors.TextPrimary,
                    modifier = Modifier.size(15.dp),
                )
            }
            MediaHubText(
                text = label,
                color = if (emphasized) MediaHubColors.OnAccent else MediaHubColors.TextPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

// Helpers for volume and brightness gestures
private fun getWindowBrightness(context: Context): Float {
    val activity = context as? Activity ?: return 0.5f
    val current = activity.window.attributes.screenBrightness
    return if (current in 0.0f..1.0f) current else 0.5f
}

internal fun setWindowBrightness(context: Context, brightness: Float) {
    val activity = context as? Activity ?: return
    val layout = activity.window.attributes
    layout.screenBrightness = brightness.coerceIn(0.01f, 1.0f)
    activity.window.attributes = layout
}

private fun getDeviceVolumeFraction(context: Context): Float {
    val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return 0.5f
    val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
    val current = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
    return (current.toFloat() / max.toFloat()).coerceIn(0f, 1f)
}

internal fun setDeviceVolume(context: Context, fraction: Float) {
    val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
    val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
    val target = (fraction * max).roundToInt().coerceIn(0, max)
    audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
}

private fun formatDeltaTime(deltaMs: Long): String {
    val sign = if (deltaMs >= 0) "+" else "-"
    val absMs = abs(deltaMs)
    val totalSeconds = absMs / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return if (minutes > 0) {
        String.format(java.util.Locale.US, "%s%02d:%02d", sign, minutes, seconds)
    } else {
        String.format(java.util.Locale.US, "%s%d 秒", sign, seconds)
    }
}
