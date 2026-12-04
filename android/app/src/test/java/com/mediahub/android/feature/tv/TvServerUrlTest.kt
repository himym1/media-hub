package com.mediahub.android.feature.tv

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TvServerUrlTest {
    @Test
    fun releaseModeRequiresHttps() {
        assertEquals(
            "https://media.example.com",
            normalizeTvServerUrl("https://media.example.com/", allowCleartext = false),
        )
        assertNull(normalizeTvServerUrl("http://10.0.2.2:18080", allowCleartext = false))
    }

    @Test
    fun debugModeAllowsHttpForLocalEmulator() {
        assertEquals(
            "http://10.0.2.2:18080",
            normalizeTvServerUrl("  http://10.0.2.2:18080/ ", allowCleartext = true),
        )
        assertEquals(
            "https://10.0.2.2:18443",
            normalizeTvServerUrl("https://10.0.2.2:18443/", allowCleartext = true),
        )
    }

    @Test
    fun rejectsInvalidOrCredentialedUrls() {
        assertNull(normalizeTvServerUrl("", allowCleartext = true))
        assertNull(normalizeTvServerUrl("ftp://10.0.2.2:21", allowCleartext = true))
        assertNull(normalizeTvServerUrl("https://user:pass@example.com", allowCleartext = true))
        assertNull(normalizeTvServerUrl("https://example.com?foo=bar", allowCleartext = true))
    }
}
