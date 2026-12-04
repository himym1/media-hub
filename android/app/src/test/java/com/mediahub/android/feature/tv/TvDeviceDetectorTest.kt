package com.mediahub.android.feature.tv

import android.content.res.Configuration
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TvDeviceDetectorTest {
    @Test
    fun normalPhoneWithTouchscreenUsesPhoneMode() {
        assertFalse(
            isTvDevice(
                TvDeviceCapabilities(
                    uiModeType = Configuration.UI_MODE_TYPE_NORMAL,
                    hasTouchscreen = true,
                    hasLeanback = false,
                ),
            ),
        )
    }

    @Test
    fun televisionUiModeUsesTvMode() {
        assertTrue(
            isTvDevice(
                TvDeviceCapabilities(
                    uiModeType = Configuration.UI_MODE_TYPE_TELEVISION,
                    hasTouchscreen = true,
                    hasLeanback = false,
                ),
            ),
        )
    }

    @Test
    fun leanbackFeatureUsesTvMode() {
        assertTrue(
            isTvDevice(
                TvDeviceCapabilities(
                    uiModeType = Configuration.UI_MODE_TYPE_NORMAL,
                    hasTouchscreen = true,
                    hasLeanback = true,
                ),
            ),
        )
    }

    @Test
    fun projectorWithoutTouchscreenUsesTvMode() {
        assertTrue(
            isTvDevice(
                TvDeviceCapabilities(
                    uiModeType = Configuration.UI_MODE_TYPE_NORMAL,
                    hasTouchscreen = false,
                    hasLeanback = false,
                ),
            ),
        )
    }
}
