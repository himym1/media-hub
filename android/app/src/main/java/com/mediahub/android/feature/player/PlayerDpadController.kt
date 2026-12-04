package com.mediahub.android.feature.player

import android.view.KeyEvent

/**
 * 播放器遥控器/硬件按键动作。
 */
internal enum class PlayerDpadAction {
    None,
    TogglePlayPause,
    Play,
    Pause,
    SeekBack,
    SeekForward,
    ShowControlsAndFocus,
    OpenTrackPanel,
}

/**
 * 纯函数解析播放器根容器收到的遥控器按键：
 * - 媒体专用键（播放/暂停/快退/快进）随时生效；
 * - 有弹窗/轨道抽屉打开时，方向键与确认键交由抽屉内部控件处理；
 * - 未进入控制栏焦点模式时，确认键直接播放/暂停（即使控制条隐藏），左右键直接快退/快进 10 秒，
 *   上键唤出并聚焦控制条，下键直接唤出音轨/字幕选择抽屉。
 */
internal fun resolvePlayerRootDpadAction(
    nativeKeyCode: Int,
    controlsVisible: Boolean,
    controlsFocused: Boolean,
    hasOpenOverlay: Boolean,
): PlayerDpadAction {
    when (nativeKeyCode) {
        KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> return PlayerDpadAction.TogglePlayPause
        KeyEvent.KEYCODE_MEDIA_PLAY -> return PlayerDpadAction.Play
        KeyEvent.KEYCODE_MEDIA_PAUSE -> return PlayerDpadAction.Pause
        KeyEvent.KEYCODE_MEDIA_REWIND -> if (!hasOpenOverlay) return PlayerDpadAction.SeekBack
        KeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> if (!hasOpenOverlay) return PlayerDpadAction.SeekForward
    }

    if (hasOpenOverlay) return PlayerDpadAction.None
    if (controlsVisible && controlsFocused) return PlayerDpadAction.None

    return when (nativeKeyCode) {
        KeyEvent.KEYCODE_DPAD_CENTER,
        KeyEvent.KEYCODE_ENTER,
        KeyEvent.KEYCODE_NUMPAD_ENTER,
        KeyEvent.KEYCODE_SPACE,
        -> PlayerDpadAction.TogglePlayPause

        KeyEvent.KEYCODE_DPAD_LEFT -> PlayerDpadAction.SeekBack
        KeyEvent.KEYCODE_DPAD_RIGHT -> PlayerDpadAction.SeekForward
        KeyEvent.KEYCODE_DPAD_UP -> PlayerDpadAction.ShowControlsAndFocus
        KeyEvent.KEYCODE_DPAD_DOWN -> PlayerDpadAction.OpenTrackPanel
        else -> PlayerDpadAction.None
    }
}
