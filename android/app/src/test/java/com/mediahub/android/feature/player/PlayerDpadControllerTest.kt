package com.mediahub.android.feature.player

import android.view.KeyEvent
import org.junit.Assert.assertEquals
import org.junit.Test

class PlayerDpadControllerTest {
    @Test
    fun playbackSurfaceHandlesCenterLeftRightUpDownWhenControlsHidden() {
        assertEquals(
            PlayerDpadAction.TogglePlayPause,
            resolvePlayerRootDpadAction(
                nativeKeyCode = KeyEvent.KEYCODE_DPAD_CENTER,
                controlsVisible = false,
                controlsFocused = false,
                hasOpenOverlay = false,
            ),
        )
        assertEquals(
            PlayerDpadAction.SeekBack,
            resolvePlayerRootDpadAction(
                nativeKeyCode = KeyEvent.KEYCODE_DPAD_LEFT,
                controlsVisible = false,
                controlsFocused = false,
                hasOpenOverlay = false,
            ),
        )
        assertEquals(
            PlayerDpadAction.SeekForward,
            resolvePlayerRootDpadAction(
                nativeKeyCode = KeyEvent.KEYCODE_DPAD_RIGHT,
                controlsVisible = false,
                controlsFocused = false,
                hasOpenOverlay = false,
            ),
        )
        assertEquals(
            PlayerDpadAction.ShowControlsAndFocus,
            resolvePlayerRootDpadAction(
                nativeKeyCode = KeyEvent.KEYCODE_DPAD_UP,
                controlsVisible = false,
                controlsFocused = false,
                hasOpenOverlay = false,
            ),
        )
        assertEquals(
            PlayerDpadAction.OpenTrackPanel,
            resolvePlayerRootDpadAction(
                nativeKeyCode = KeyEvent.KEYCODE_DPAD_DOWN,
                controlsVisible = false,
                controlsFocused = false,
                hasOpenOverlay = false,
            ),
        )
    }

    @Test
    fun openOverlayDelegatesDpadNavigationToDrawerWhileKeepingMediaPlayPause() {
        assertEquals(
            PlayerDpadAction.None,
            resolvePlayerRootDpadAction(
                nativeKeyCode = KeyEvent.KEYCODE_DPAD_DOWN,
                controlsVisible = true,
                controlsFocused = false,
                hasOpenOverlay = true,
            ),
        )
        assertEquals(
            PlayerDpadAction.None,
            resolvePlayerRootDpadAction(
                nativeKeyCode = KeyEvent.KEYCODE_DPAD_CENTER,
                controlsVisible = true,
                controlsFocused = false,
                hasOpenOverlay = true,
            ),
        )
        assertEquals(
            PlayerDpadAction.TogglePlayPause,
            resolvePlayerRootDpadAction(
                nativeKeyCode = KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
                controlsVisible = true,
                controlsFocused = false,
                hasOpenOverlay = true,
            ),
        )
    }

    @Test
    fun focusedControlBarYieldsDpadKeysToButtons() {
        assertEquals(
            PlayerDpadAction.None,
            resolvePlayerRootDpadAction(
                nativeKeyCode = KeyEvent.KEYCODE_DPAD_RIGHT,
                controlsVisible = true,
                controlsFocused = true,
                hasOpenOverlay = false,
            ),
        )
        assertEquals(
            PlayerDpadAction.None,
            resolvePlayerRootDpadAction(
                nativeKeyCode = KeyEvent.KEYCODE_DPAD_CENTER,
                controlsVisible = true,
                controlsFocused = true,
                hasOpenOverlay = false,
            ),
        )
    }
}
