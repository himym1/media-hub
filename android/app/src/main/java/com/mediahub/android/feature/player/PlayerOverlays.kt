package com.mediahub.android.feature.player

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionParameters
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import com.composables.icons.lucide.Captions
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Minus
import com.composables.icons.lucide.Plus
import com.composables.icons.lucide.X
import com.mediahub.android.core.designsystem.MediaHubColors
import com.mediahub.android.core.designsystem.MediaHubIcon
import com.mediahub.android.core.designsystem.MediaHubSegmentedControl
import com.mediahub.android.core.designsystem.MediaHubShapes
import com.mediahub.android.core.designsystem.MediaHubText
import com.mediahub.android.core.network.EmbyRemoteSubtitle
import com.mediahub.android.feature.subtitles.RemoteSubtitleUiState
import com.mediahub.android.playback.SubtitleRuntime
import com.mediahub.android.playback.SubtitleTiming
import com.mediahub.android.playback.ensureDefaultAudioTrack
import com.mediahub.android.playback.formatSubtitleOffset
import com.mediahub.android.playback.subtitleOffsetStore
import com.mediahub.android.playback.subtitleRuntimeWarning
import kotlin.math.abs

private val PlaybackSpeeds = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)


@Composable
private fun rememberPlayerTracks(player: Player): Tracks {
    var tracks by remember(player) { mutableStateOf(player.currentTracks) }
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onTracksChanged(current: Tracks) {
                tracks = current
            }

            override fun onTrackSelectionParametersChanged(parameters: TrackSelectionParameters) {
                tracks = player.currentTracks
            }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }
    return tracks
}

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
internal fun PlayerTrackSelectionDrawer(
    player: Player,
    embyItemId: String?,
    mediaId: String?,
    subtitleState: RemoteSubtitleUiState,
    subtitleActions: PlayerSubtitleActions,
    isTvMode: Boolean = false,
    onDismiss: () -> Unit,
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val haptic = LocalHapticFeedback.current
    val initialTabFocusRequester = remember { FocusRequester() }
    LaunchedEffect(isTvMode) {
        if (isTvMode) {
            withFrameNanos { }
            runCatching { initialTabFocusRequester.requestFocus() }
        }
    }
    val canSearchRemoteSubtitles = !embyItemId.isNullOrBlank()
    val currentTracks = rememberPlayerTracks(player)
    val subtitleOptions = playerTrackOptions(currentTracks, C.TRACK_TYPE_TEXT)
    val audioOptions = playerTrackOptions(currentTracks, C.TRACK_TYPE_AUDIO)
    LaunchedEffect(currentTracks) {
        if (audioOptions.isNotEmpty() && audioOptions.none { it.selected }) {
            player.ensureDefaultAudioTrack()
        }
    }
    val canSelectTracks = player.isCommandAvailable(Player.COMMAND_SET_TRACK_SELECTION_PARAMETERS)
    val isSubtitlesDisabled = player.trackSelectionParameters.disabledTrackTypes.contains(C.TRACK_TYPE_TEXT) ||
        subtitleOptions.none { it.selected }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.35f))
            .pointerInput(onDismiss) {
                detectTapGestures { onDismiss() }
            },
        contentAlignment = Alignment.CenterEnd,
    ) {
        Column(
            modifier = Modifier
                .padding(end = 12.dp, top = 16.dp, bottom = 16.dp)
                .width(if (isTvMode) 340.dp else 280.dp)
                .heightIn(max = if (isTvMode) 450.dp else 380.dp)
                .pointerInput(Unit) {
                    detectTapGestures { }
                }
                .clip(MediaHubShapes.Card)
                .background(MediaHubColors.Surface)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MediaHubText(
                    text = "音轨与字幕",
                    color = MediaHubColors.TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                PlayerIconButton(
                    imageVector = Lucide.X,
                    contentDescription = "关闭",
                    onClick = onDismiss,
                    modifier = Modifier.size(48.dp),
                    iconSize = 16.dp,
                )
            }

            if (isTvMode) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PlayerChipButton(
                        label = "字幕 (${subtitleOptions.size})",
                        onClick = { selectedTab = 0 },
                        emphasized = selectedTab == 0,
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(initialTabFocusRequester),
                    )
                    PlayerChipButton(
                        label = "音轨 (${audioOptions.size})",
                        onClick = { selectedTab = 1 },
                        emphasized = selectedTab == 1,
                        modifier = Modifier.weight(1f),
                    )
                }
            } else {
                MediaHubSegmentedControl(
                    options = listOf(
                        "subtitles" to "字幕 (${subtitleOptions.size})",
                        "audio" to "音轨 (${audioOptions.size})",
                    ),
                    selected = if (selectedTab == 0) "subtitles" else "audio",
                    onSelected = { value ->
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        selectedTab = if (value == "audio") 1 else 0
                    },
                )
            }

            if (!canSelectTracks) {
                MediaHubText(
                    text = "当前无法切换音轨或字幕",
                    color = MediaHubColors.TextMuted,
                    fontSize = 12.sp,
                )
            }

            if (selectedTab == 0) {
                val lastCueMs by SubtitleRuntime.lastCueMs.collectAsState()
                var durationMs by remember(player) { mutableLongStateOf(player.duration) }
                LaunchedEffect(player.playbackState, lastCueMs) {
                    durationMs = player.duration
                }
                PlayerSubtitleOffsetRow(
                    mediaId = mediaId,
                    runtimeWarning = subtitleRuntimeWarning(durationMs, lastCueMs),
                )
            }

            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (selectedTab == 0) {
                    if (canSearchRemoteSubtitles) {
                        item {
                            PlayerRemoteSubtitleSection(
                                subtitleState = subtitleState,
                                onSearch = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    subtitleActions.onSearch()
                                },
                                onDownload = subtitleActions.onDownload,
                                onClear = subtitleActions.onClear,
                            )
                        }
                    }

                    item {
                        PlayerTrackItem(
                            title = "关闭字幕",
                            subtitle = "不显示字幕",
                            isSelected = isSubtitlesDisabled,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                player.disableTrackType(C.TRACK_TYPE_TEXT)
                            },
                        )
                    }

                    items(subtitleOptions) { option ->
                        PlayerTrackItem(
                            title = option.title,
                            subtitle = option.detail,
                            isSelected = option.selected && !isSubtitlesDisabled,
                            enabled = option.supported && canSelectTracks,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                player.applyTrackOption(option)
                            },
                        )
                    }
                } else if (audioOptions.isEmpty()) {
                    item {
                        MediaHubText(
                            text = "当前片源没有可识别的音轨",
                            color = MediaHubColors.TextMuted,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                } else {
                    if (audioOptions.size == 1) {
                        item {
                            MediaHubText(
                                text = "当前片源只有 1 条音轨",
                                color = MediaHubColors.TextMuted,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                            )
                        }
                    }
                    items(audioOptions) { option ->
                        PlayerTrackItem(
                            title = option.title,
                            subtitle = option.detail,
                            isSelected = option.selected,
                            enabled = canSelectTracks,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                player.applyTrackOption(option)
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerSubtitleOffsetRow(
    mediaId: String?,
    runtimeWarning: String?,
) {
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val store = remember(context) { subtitleOffsetStore(context) }
    var offsetMs by remember { mutableLongStateOf(SubtitleTiming.offsetMs) }
    fun persist() {
        mediaId?.let { store.put(it, SubtitleTiming.offsetMs) }
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MediaHubShapes.Control)
            .background(MediaHubColors.SurfaceHigh)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clickable {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    SubtitleTiming.shift(-SubtitleTiming.StepMs)
                    persist()
                    offsetMs = SubtitleTiming.offsetMs
                }
                .semantics { contentDescription = "字幕提前 0.1 秒" },
            contentAlignment = Alignment.Center,
        ) {
            MediaHubIcon(
                imageVector = Lucide.Minus,
                contentDescription = null,
                tint = MediaHubColors.TextPrimary,
                modifier = Modifier.size(16.dp),
            )
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .clickable {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    SubtitleTiming.reset()
                    persist()
                    offsetMs = 0L
                }
                .semantics { contentDescription = "重置字幕轴" },
            contentAlignment = Alignment.Center,
        ) {
            MediaHubText(
                text = formatSubtitleOffset(offsetMs),
                color = MediaHubColors.TextPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
            )
        }
        Box(
            modifier = Modifier
                .size(48.dp)
                .clickable {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    SubtitleTiming.shift(SubtitleTiming.StepMs)
                    persist()
                    offsetMs = SubtitleTiming.offsetMs
                }
                .semantics { contentDescription = "字幕延后 0.1 秒" },
            contentAlignment = Alignment.Center,
        ) {
            MediaHubIcon(
                imageVector = Lucide.Plus,
                contentDescription = null,
                tint = MediaHubColors.TextPrimary,
                modifier = Modifier.size(16.dp),
            )
        }
    }
    if (!runtimeWarning.isNullOrBlank()) {
        MediaHubText(
            text = runtimeWarning,
            color = MediaHubColors.TextMuted,
            fontSize = 12.sp,
        )
    }
    }
}

@Composable
private fun PlayerRemoteSubtitleSection(
    subtitleState: RemoteSubtitleUiState,
    onSearch: () -> Unit,
    onDownload: (String) -> Unit,
    onClear: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MediaHubShapes.Control)
            .background(MediaHubColors.SurfaceHigh)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MediaHubText(
                text = "远程字幕",
                color = MediaHubColors.TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
            )
            if (subtitleState.targetId != null || subtitleState.remoteSubtitles.isNotEmpty()) {
                PlayerIconButton(
                    imageVector = Lucide.X,
                    contentDescription = "关闭字幕结果",
                    onClick = onClear,
                    modifier = Modifier.size(48.dp),
                    iconSize = 16.dp,
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(MediaHubShapes.Control)
                .background(MediaHubColors.AccentLight)
                .clickable(enabled = !subtitleState.searching, onClick = onSearch)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MediaHubIcon(
                    imageVector = Lucide.Captions,
                    contentDescription = null,
                    tint = MediaHubColors.Accent,
                    modifier = Modifier.size(16.dp),
                )
                MediaHubText(
                    text = if (subtitleState.searching) "正在搜索中文字幕…" else "搜中文字幕",
                    color = MediaHubColors.Accent,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
        subtitleState.message?.let { message ->
            MediaHubText(
                text = message,
                color = MediaHubColors.TextMuted,
                fontSize = 12.sp,
            )
        }
        subtitleState.remoteSubtitles.forEach { subtitle ->
            PlayerRemoteSubtitleRow(
                subtitle = subtitle,
                downloading = subtitleState.downloadingId == subtitle.id,
                enabled = subtitleState.downloadingId == null,
                onDownload = { onDownload(subtitle.id) },
            )
        }
    }
}

@Composable
private fun PlayerRemoteSubtitleRow(
    subtitle: EmbyRemoteSubtitle,
    downloading: Boolean,
    enabled: Boolean,
    onDownload: () -> Unit,
) {
    val meta = listOfNotNull(
        subtitle.format.takeIf { it.isNotBlank() }?.uppercase(),
        subtitle.providerName.takeIf { it.isNotBlank() },
        if (subtitle.isHashMatch) "精确匹配" else null,
    ).joinToString(" · ")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MediaHubShapes.Control)
            .background(MediaHubColors.Canvas)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            MediaHubText(
                text = subtitle.name,
                color = MediaHubColors.TextPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (meta.isNotBlank()) {
                MediaHubText(
                    text = meta,
                    color = MediaHubColors.TextMuted,
                    fontSize = 12.sp,
                )
            }
        }
        Box(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(MediaHubShapes.Control)
                .background(if (enabled) MediaHubColors.Accent else MediaHubColors.NeutralContainer)
                .clickable(enabled = enabled, onClick = onDownload)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            MediaHubText(
                text = if (downloading) "下载中…" else "下载",
                color = if (enabled) MediaHubColors.OnAccent else MediaHubColors.TextMuted,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

@Composable
private fun PlayerTrackItem(
    title: String,
    subtitle: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    var focused by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .onFocusChanged { focused = it.isFocused }
            .clip(MediaHubShapes.Control)
            .background(
                when {
                    focused -> MediaHubColors.SurfaceHigh
                    isSelected -> MediaHubColors.SurfaceSelected
                    else -> Color.Transparent
                },
            )
            .then(
                if (focused) {
                    Modifier.border(2.5.dp, PlayerFocusBorderColor, MediaHubShapes.Control)
                } else {
                    Modifier
                },
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                MediaHubText(
                    text = title,
                    color = if (enabled) MediaHubColors.TextPrimary else MediaHubColors.TextMuted,
                    fontSize = 13.sp,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                )
                MediaHubText(
                    text = subtitle,
                    color = MediaHubColors.TextMuted,
                    fontSize = 12.sp,
                )
            }
            if (isSelected) {
                MediaHubIcon(
                    imageVector = Lucide.Check,
                    contentDescription = "已选择",
                    tint = MediaHubColors.Accent,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
internal fun PlayerAspectRatioDialog(
    current: PlayerAspectRatio,
    onSelect: (PlayerAspectRatio) -> Unit,
    onDismiss: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.28f))
            .pointerInput(onDismiss) {
                detectTapGestures { onDismiss() }
            },
        contentAlignment = Alignment.TopEnd,
    ) {
        Column(
            modifier = Modifier
                .padding(top = 64.dp, end = 16.dp)
                .width(168.dp)
                .clip(MediaHubShapes.Card)
                .background(MediaHubColors.Surface)
                .pointerInput(Unit) {
                    detectTapGestures { }
                }
                .padding(6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            MediaHubText(
                text = "画面比例",
                color = MediaHubColors.TextMuted,
                fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
            PlayerAspectRatio.options.forEach { mode ->
                val isSelected = mode == current
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(MediaHubShapes.Control)
                        .background(if (isSelected) MediaHubColors.SurfaceSelected else Color.Transparent)
                        .clickable { onSelect(mode) }
                        .semantics { contentDescription = mode.description }
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    MediaHubText(
                        text = mode.label,
                        color = if (isSelected) MediaHubColors.Accent else MediaHubColors.TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                    )
                }
            }
        }
    }
}

@Composable
internal fun PlayerSpeedDialog(
    currentSpeed: Float,
    onSelectSpeed: (Float) -> Unit,
    onDismiss: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.28f))
            .pointerInput(onDismiss) {
                detectTapGestures { onDismiss() }
            },
        contentAlignment = Alignment.BottomEnd,
    ) {
        Row(
            modifier = Modifier
                .padding(end = 16.dp, bottom = 72.dp)
                .clip(MediaHubShapes.Card)
                .background(MediaHubColors.Surface)
                .padding(6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PlaybackSpeeds.forEach { speed ->
                val isSelected = abs(speed - currentSpeed) < 0.05f
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .widthIn(min = 48.dp)
                        .clip(MediaHubShapes.Control)
                        .background(if (isSelected) MediaHubColors.SurfaceSelected else Color.Transparent)
                        .clickable { onSelectSpeed(speed) }
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    MediaHubText(
                        text = "${speed}x",
                        color = if (isSelected) MediaHubColors.Accent else MediaHubColors.TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                    )
                }
            }
        }
    }
}
