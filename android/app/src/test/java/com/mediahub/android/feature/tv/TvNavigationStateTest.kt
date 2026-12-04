package com.mediahub.android.feature.tv

import com.mediahub.android.core.network.MediaLibrary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TvNavigationStateTest {
    @Test
    fun openingDetailRemembersHomeFocusAndBackRestoresHomeWithAnchor() {
        val initial = TvNavigationState()
        val opened = TvNavigationReducer.openDetail(
            state = initial,
            rowId = "lib-tv",
            itemId = "series-2",
            title = "漫长季节",
        )
        assertEquals(TvDestination.Detail("series-2", "漫长季节"), opened.destination)
        assertEquals(TvFocusAnchor("lib-tv", "series-2"), opened.lastHomeFocus)

        val (afterBack, effect) = TvNavigationReducer.handleBack(opened)
        assertEquals(TvDestination.Home, afterBack.destination)
        assertEquals(TvFocusAnchor("lib-tv", "series-2"), afterBack.lastHomeFocus)
        assertEquals(TvBackEffect.None, effect)
    }

    @Test
    fun homeBackShowsExitConfirmThenDismissesOrConfirmsExit() {
        val home = TvNavigationState()
        val (confirming, firstEffect) = TvNavigationReducer.handleBack(home)
        assertTrue(confirming.exitConfirmVisible)
        assertEquals(TvBackEffect.None, firstEffect)

        val (dismissed, secondEffect) = TvNavigationReducer.handleBack(confirming)
        assertFalse(dismissed.exitConfirmVisible)
        assertEquals(TvBackEffect.None, secondEffect)

        val (exited, confirmEffect) = TvNavigationReducer.confirmExit(confirming)
        assertFalse(exited.exitConfirmVisible)
        assertEquals(TvBackEffect.ExitApp, confirmEffect)
    }

    @Test
    fun settingsBackReturnsToHome() {
        val settings = TvNavigationReducer.openSettings(
            TvNavigationState(lastHomeFocus = TvFocusAnchor("lib-movies", "movie-3")),
        )
        assertEquals(TvDestination.Settings, settings.destination)

        val (afterBack, effect) = TvNavigationReducer.handleBack(settings)
        assertEquals(TvDestination.Home, afterBack.destination)
        assertEquals(TvFocusAnchor("lib-movies", "movie-3"), afterBack.lastHomeFocus)
        assertEquals(TvBackEffect.None, effect)
    }

    @Test
    fun resolveHomeFocusTargetPrefersRememberedCardElseFallsBackToFirstCard() {
        val rows = listOf(
            TvFocusRowSummary("lib-movies", listOf("m1", "m2")),
            TvFocusRowSummary("lib-tv", listOf("s1", "s2")),
        )

        assertEquals(
            TvFocusAnchor("lib-movies", "m1"),
            TvNavigationReducer.resolveHomeFocusTarget(rows, lastHomeFocus = null),
        )
        assertEquals(
            TvFocusAnchor("lib-tv", "s2"),
            TvNavigationReducer.resolveHomeFocusTarget(rows, lastHomeFocus = TvFocusAnchor("lib-tv", "s2")),
        )
        assertEquals(
            TvFocusAnchor("lib-movies", "m1"),
            TvNavigationReducer.resolveHomeFocusTarget(rows, lastHomeFocus = TvFocusAnchor("lib-tv", "deleted")),
        )
        assertNull(TvNavigationReducer.resolveHomeFocusTarget(emptyList(), lastHomeFocus = null))
    }

    @Test
    fun orderTvLibrariesPlacesMoviesThenTvShowsThenOthers() {
        val ordered = orderTvLibraries(
            listOf(
                MediaLibrary(id = "3", name = "纪录片", collectionType = "mixed"),
                MediaLibrary(id = "2", name = "电视剧", collectionType = "tvshows"),
                MediaLibrary(id = "1", name = "电影", collectionType = "movies"),
            ),
        )
        assertEquals(listOf("1", "2", "3"), ordered.map { it.id })
    }
}
