package com.mediahub.android.feature.player

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.composables.icons.lucide.CircleAlert
import com.composables.icons.lucide.Lock
import com.composables.icons.lucide.LockOpen
import com.composables.icons.lucide.Lucide
import com.mediahub.android.core.designsystem.MediaHubCircularProgress
import com.mediahub.android.core.designsystem.MediaHubColors
import com.mediahub.android.core.designsystem.MediaHubIcon
import com.mediahub.android.core.designsystem.MediaHubShapes
import com.mediahub.android.core.designsystem.MediaHubText
import com.mediahub.android.feature.subtitles.RemoteSubtitleUiState
import com.mediahub.android.playback.ensureDefaultAudioTrack
import kotlinx.coroutines.delay

internal sealed interface PlayerUiState {
    data object Loading : PlayerUiState
    data object Ready : PlayerUiState
    data class Error(val message: String, val retryable: Boolean) : PlayerUiState
}

internal data class PlayerSubtitleActions(
    val onSearch: () -> Unit = {},
    val onDownload: (String) -> Unit = {},
    val onClear: () -> Unit = {},
)

internal data class PlayerActions(
    val onRetry: () -> Unit,
    val onBack: () -> Unit,
    val onToggleOrientation: () -> Unit,
    val onEnterPictureInPicture: () -> Unit,
    val onOpenFallback: (() -> Unit)? = null,
)

internal data class SeekGestureState(
    val targetMs: Long,
    val deltaMs: Long,
    val durationMs: Long,
)


@androidx.annotation.OptIn(UnstableApi::class)
internal enum class PlayerAspectRatio(
    val label: String,
    val description: String,
    val resizeMode: Int,
) {
    Fit("自适应", "保持比例，完整显示", AspectRatioFrameLayout.RESIZE_MODE_FIT),
    Zoom("铺满", "裁切边缘，填满屏幕", AspectRatioFrameLayout.RESIZE_MODE_ZOOM),
    FixedWidth("宽度优先", "宽度铺满，高度按比例", AspectRatioFrameLayout.RESIZE_MODE_FIXED_WIDTH),
    FixedHeight("高度优先", "高度铺满，宽度按比例", AspectRatioFrameLayout.RESIZE_MODE_FIXED_HEIGHT),
    Fill("拉伸", "拉伸填满，可能变形", AspectRatioFrameLayout.RESIZE_MODE_FILL),
    ;

    companion object {
        val options: List<PlayerAspectRatio> = entries
    }
}


@androidx.annotation.OptIn(UnstableApi::class)
@Composable
internal fun PlayerScreen(
    state: PlayerUiState,
    title: String,
    controller: MediaController?,
    isPictureInPicture: Boolean,
    actions: PlayerActions,
    embyItemId: String? = null,
    mediaId: String? = null,
    subtitleState: RemoteSubtitleUiState = RemoteSubtitleUiState(),
    subtitleActions: PlayerSubtitleActions = PlayerSubtitleActions(),
    isTvMode: Boolean = false,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var controlsVisible by remember { mutableStateOf(true) }
    var controlsFocused by remember { mutableStateOf(false) }
    var interactionTick by remember { mutableIntStateOf(0) }
    var isLocked by remember { mutableStateOf(false) }
    var lockIndicatorVisible by remember { mutableStateOf(false) }
    var aspectRatio by remember(title, controller?.currentMediaItem?.mediaId) {
        mutableStateOf(PlayerAspectRatio.Fit)
    }
    var speedDialogVisible by remember { mutableStateOf(false) }
    var aspectRatioDialogVisible by remember { mutableStateOf(false) }
    var trackPanelVisible by remember { mutableStateOf(false) }
    val rootFocusRequester = remember { FocusRequester() }
    val centerPlayFocusRequester = remember { FocusRequester() }

    // Edge HUD states (Subtitle-Safe)
    var gestureBrightness by remember { mutableStateOf<Float?>(null) }
    var gestureVolume by remember { mutableStateOf<Float?>(null) }
    var doubleTapFlashSide by remember { mutableStateOf<String?>(null) }
    var gestureSeekState by remember { mutableStateOf<SeekGestureState?>(null) }

    val hasOpenOverlay = trackPanelVisible || speedDialogVisible || aspectRatioDialogVisible

    // 电视模式下 BACK 先关闭抽屉/控制条，再次按 BACK 才退出播放器；手机无弹窗时保持原退出行为
    BackHandler(enabled = hasOpenOverlay || (isTvMode && controlsVisible && state !is PlayerUiState.Error)) {
        when {
            trackPanelVisible -> trackPanelVisible = false
            speedDialogVisible -> speedDialogVisible = false
            aspectRatioDialogVisible -> aspectRatioDialogVisible = false
            isTvMode && controlsVisible -> {
                controlsVisible = false
                controlsFocused = false
            }
        }
    }

    val inputModeManager = LocalInputModeManager.current
    LaunchedEffect(isTvMode, inputModeManager) {
        if (isTvMode) {
            @OptIn(ExperimentalComposeUiApi::class)
            inputModeManager.requestInputMode(InputMode.Keyboard)
        }
    }

    // 电视模式下保持根容器与控制栏焦点一致，确保控制条隐藏时确认键/方向键依然响应
    LaunchedEffect(isTvMode, controlsVisible, hasOpenOverlay, controlsFocused, state) {
        if (!isTvMode || hasOpenOverlay) return@LaunchedEffect
        if (controlsVisible && controlsFocused && state is PlayerUiState.Ready) {
            withFrameNanos { }
            withFrameNanos { }
            runCatching { centerPlayFocusRequester.requestFocus() }
        } else {
            withFrameNanos { }
            runCatching { rootFocusRequester.requestFocus() }
        }
    }

    // Auto-hide controls timer
    LaunchedEffect(controlsVisible, controller?.isPlaying, isLocked, gestureSeekState, trackPanelVisible, speedDialogVisible, aspectRatioDialogVisible, interactionTick) {
        if (controlsVisible && !isLocked && controller?.isPlaying == true &&
            gestureSeekState == null && !trackPanelVisible && !speedDialogVisible && !aspectRatioDialogVisible
        ) {
            delay(5_000)
            controlsVisible = false
            controlsFocused = false
        }
    }

    // Auto-hide lock button when locked
    LaunchedEffect(lockIndicatorVisible) {
        if (lockIndicatorVisible) {
            delay(3_000)
            lockIndicatorVisible = false
        }
    }

    // Auto-hide edge HUDs and flash animations
    LaunchedEffect(gestureBrightness, gestureVolume, doubleTapFlashSide) {
        if (gestureBrightness != null || gestureVolume != null || doubleTapFlashSide != null) {
            delay(1_200)
            gestureBrightness = null
            gestureVolume = null
            doubleTapFlashSide = null
        }
    }

    val showPreparingOverlay = state is PlayerUiState.Loading &&
        (controller == null || controller.currentMediaItem == null)

    LaunchedEffect(controller, state) {
        if (state is PlayerUiState.Ready && controller != null) {
            controller.ensureDefaultAudioTrack()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MediaHubColors.CanvasSunken)
            .focusRequester(rootFocusRequester)
            .onPreviewKeyEvent { keyEvent ->
                val activeController = controller ?: return@onPreviewKeyEvent false
                val action = resolvePlayerRootDpadAction(
                    nativeKeyCode = keyEvent.nativeKeyEvent.keyCode,
                    controlsVisible = controlsVisible,
                    controlsFocused = controlsFocused,
                    hasOpenOverlay = hasOpenOverlay,
                )
                if (action == PlayerDpadAction.None) return@onPreviewKeyEvent false
                if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent true
                val isRepeat = keyEvent.nativeKeyEvent.repeatCount > 0
                when (action) {
                    PlayerDpadAction.TogglePlayPause -> if (!isRepeat) {
                        activeController.playWhenReady = !activeController.playWhenReady
                        doubleTapFlashSide = "center"
                        controlsVisible = true
                        interactionTick += 1
                    }
                    PlayerDpadAction.Play -> if (!isRepeat) {
                        activeController.playWhenReady = true
                        controlsVisible = true
                        interactionTick += 1
                    }
                    PlayerDpadAction.Pause -> if (!isRepeat) {
                        activeController.playWhenReady = false
                        controlsVisible = true
                        interactionTick += 1
                    }
                    PlayerDpadAction.SeekBack -> {
                        activeController.seekBack()
                        doubleTapFlashSide = "left"
                        controlsVisible = true
                        interactionTick += 1
                    }
                    PlayerDpadAction.SeekForward -> {
                        activeController.seekForward()
                        doubleTapFlashSide = "right"
                        controlsVisible = true
                        interactionTick += 1
                    }
                    PlayerDpadAction.ShowControlsAndFocus -> if (!isRepeat) {
                        controlsVisible = true
                        controlsFocused = true
                        interactionTick += 1
                    }
                    PlayerDpadAction.OpenTrackPanel -> if (!isRepeat) {
                        controlsVisible = true
                        controlsFocused = false
                        trackPanelVisible = true
                        interactionTick += 1
                    }
                    PlayerDpadAction.None -> Unit
                }
                true
            }
            .focusable(enabled = isTvMode && !controlsFocused && !hasOpenOverlay),
    ) {
        // 1. Video Surface Layer
        if (controller != null) {
            AndroidView(
                factory = { ctx -> createPlayerView(ctx) },
                update = { playerView ->
                    if (playerView.player != controller) {
                        playerView.player = controller
                        playerView.useController = false
                    }
                    playerView.resizeMode = aspectRatio.resizeMode
                    playerView.setShowBuffering(
                        if (state is PlayerUiState.Ready) {
                            PlayerView.SHOW_BUFFERING_WHEN_PLAYING
                        } else {
                            PlayerView.SHOW_BUFFERING_NEVER
                        },
                    )
                },
                modifier = Modifier.fillMaxSize(),
            )
        }

        // 2. Fullscreen Gesture Layer (Behind Controls)
        if (!isPictureInPicture && state is PlayerUiState.Ready && controller != null) {
            PlayerGestureLayer(
                controller = controller,
                isLocked = isLocked,
                onSingleTap = {
                    if (isLocked) {
                        lockIndicatorVisible = true
                    } else {
                        controlsVisible = !controlsVisible
                    }
                },
                onDoubleTapLeft = {
                    if (!isLocked) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        controller.seekBack()
                        doubleTapFlashSide = "left"
                        controlsVisible = true
                    }
                },
                onDoubleTapRight = {
                    if (!isLocked) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        controller.seekForward()
                        doubleTapFlashSide = "right"
                        controlsVisible = true
                    }
                },
                onDoubleTapCenter = {
                    if (!isLocked) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        controller.playWhenReady = !controller.playWhenReady
                        doubleTapFlashSide = "center"
                        controlsVisible = true
                    }
                },
                onBrightnessChange = { fraction ->
                    if (!isLocked) {
                        setWindowBrightness(context, fraction)
                        gestureBrightness = fraction
                    }
                },
                onVolumeChange = { fraction ->
                    if (!isLocked) {
                        setDeviceVolume(context, fraction)
                        gestureVolume = fraction
                    }
                },
                onSeekPreview = { seekState ->
                    if (!isLocked) {
                        gestureSeekState = seekState
                        controlsVisible = true
                    }
                },
                onSeekCommit = { targetMs ->
                    if (!isLocked) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        controller.seekTo(targetMs)
                        gestureSeekState = null
                        controlsVisible = true
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )
        }

        // 3. Double-Tap Side Arc Ripple Feedback (Left / Right / Center)
        PlayerDoubleTapFlashOverlay(flashSide = doubleTapFlashSide)

        // 4. Edge-Pinned Slim HUDs (Left Brightness & Right Volume, Subtitle-Safe)
        PlayerEdgeHuds(
            brightness = gestureBrightness,
            volume = gestureVolume,
            modifier = Modifier.fillMaxSize(),
        )

        // 5. Center Seek HUD (Horizontal Drag Preview)
        PlayerCenterSeekHud(
            seekState = gestureSeekState,
            modifier = Modifier.align(Alignment.Center),
        )

        // 6. Floating Screen Lock Button (Left Edge)
        if (!isTvMode && !isPictureInPicture && state is PlayerUiState.Ready && controller != null) {
            AnimatedVisibility(
                visible = (controlsVisible && !isLocked) || (isLocked && lockIndicatorVisible),
                enter = slideInHorizontally(initialOffsetX = { -it }) + fadeIn() + scaleIn(),
                exit = slideOutHorizontally(targetOffsetX = { -it }) + fadeOut() + scaleOut(),
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 28.dp),
            ) {
                PlayerIconButton(
                    imageVector = if (isLocked) Lucide.Lock else Lucide.LockOpen,
                    contentDescription = if (isLocked) "解锁屏幕" else "锁定屏幕",
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        isLocked = !isLocked
                        if (isLocked) {
                            controlsVisible = false
                            lockIndicatorVisible = false
                        } else {
                            controlsVisible = true
                            lockIndicatorVisible = false
                        }
                    },
                    modifier = Modifier.size(48.dp),
                    iconSize = 20.dp,
                )
            }
        }

        // 7. Top Control Bar (Clean, Uncluttered)
        AnimatedVisibility(
            visible = !isPictureInPicture && controlsVisible && !isLocked,
            enter = slideInVertically(initialOffsetY = { -it }, animationSpec = tween(220)) + fadeIn(tween(200)),
            exit = slideOutVertically(targetOffsetY = { -it }, animationSpec = tween(220)) + fadeOut(tween(200)),
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter),
        ) {
            PlayerTopBar(
                title = title,
                aspectRatio = aspectRatio,
                isTvMode = isTvMode,
                onOpenAspectRatio = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    aspectRatioDialogVisible = true
                },
                actions = actions,
            )
        }

        // 8. Center Playback Controls
        AnimatedVisibility(
            visible = !isPictureInPicture && controlsVisible && !isLocked && state is PlayerUiState.Ready && controller != null,
            enter = scaleIn(initialScale = 0.85f, animationSpec = tween(200)) + fadeIn(tween(200)),
            exit = scaleOut(targetScale = 0.85f, animationSpec = tween(200)) + fadeOut(tween(200)),
            modifier = Modifier.align(Alignment.Center),
        ) {
            if (controller != null) {
                PlayerCenterControls(
                    controller = controller,
                    playFocusRequester = centerPlayFocusRequester,
                    onUserInteraction = {
                        controlsVisible = true
                        interactionTick += 1
                    },
                )
            }
        }

        // 9. Bottom Control Bar (Sleek Streamlined Single Surface)
        AnimatedVisibility(
            visible = !isPictureInPicture && controlsVisible && !isLocked && state is PlayerUiState.Ready && controller != null,
            enter = slideInVertically(initialOffsetY = { it }, animationSpec = tween(220)) + fadeIn(tween(200)),
            exit = slideOutVertically(targetOffsetY = { it }, animationSpec = tween(220)) + fadeOut(tween(200)),
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter),
        ) {
            if (controller != null) {
                PlayerBottomControls(
                    controller = controller,
                    onOpenSpeedDialog = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        speedDialogVisible = true
                    },
                    onOpenTracks = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        trackPanelVisible = true
                    },
                    onUserInteraction = {
                        controlsVisible = true
                        interactionTick += 1
                    },
                )
            }
        }

        // 10. Loading & Error States
        when {
            showPreparingOverlay -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.55f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .clip(MediaHubShapes.Card)
                            .background(MediaHubColors.Surface.copy(alpha = 0.94f))
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                    ) {
                        MediaHubCircularProgress(
                            color = MediaHubColors.Accent,
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.5.dp,
                        )
                        MediaHubText(
                            text = "正在准备视频…",
                            color = MediaHubColors.TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }

            state is PlayerUiState.Error -> {
                    Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 24.dp)
                        .widthIn(max = 300.dp)
                        .clip(MediaHubShapes.Card)
                        .background(MediaHubColors.Surface.copy(alpha = 0.96f))
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    MediaHubIcon(
                        imageVector = Lucide.CircleAlert,
                        contentDescription = null,
                        tint = MediaHubColors.Error,
                        modifier = Modifier.size(28.dp),
                    )
                    MediaHubText(
                        text = state.message,
                        color = MediaHubColors.TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    if (state.retryable) {
                        PlayerChipButton(
                            label = "重试",
                            onClick = actions.onRetry,
                            modifier = Modifier.height(48.dp),
                            emphasized = true,
                        )
                    }
                    actions.onOpenFallback?.let { openFallback ->
                        PlayerChipButton(
                            label = "用 Emby 打开",
                            onClick = openFallback,
                            modifier = Modifier.height(48.dp),
                        )
                    }
                }
            }

            else -> Unit
        }

        // 11. Audio and subtitle drawer
        if (trackPanelVisible && controller != null) {
            PlayerTrackSelectionDrawer(
                player = controller,
                embyItemId = embyItemId,
                mediaId = mediaId,
                subtitleState = subtitleState,
                subtitleActions = subtitleActions,
                isTvMode = isTvMode,
                onDismiss = { trackPanelVisible = false },
            )
        }

        // 12. Speed Selector Dialog
        if (speedDialogVisible && controller != null) {
            PlayerSpeedDialog(
                currentSpeed = controller.playbackParameters.speed,
                onSelectSpeed = { newSpeed ->
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    controller.setPlaybackSpeed(newSpeed)
                    speedDialogVisible = false
                },
                onDismiss = { speedDialogVisible = false },
            )
        }

        // 13. Aspect Ratio Selector Dialog
        if (aspectRatioDialogVisible) {
            PlayerAspectRatioDialog(
                current = aspectRatio,
                onSelect = { selected ->
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    aspectRatio = selected
                    aspectRatioDialogVisible = false
                },
                onDismiss = { aspectRatioDialogVisible = false },
            )
        }
    }
}

@androidx.annotation.OptIn(UnstableApi::class)
internal fun createPlayerView(context: Context): PlayerView = PlayerView(context).apply {
    setShowBuffering(PlayerView.SHOW_BUFFERING_NEVER)
    useController = false
    controllerAutoShow = false
    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
}
