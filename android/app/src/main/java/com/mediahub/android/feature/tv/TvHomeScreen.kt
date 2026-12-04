package com.mediahub.android.feature.tv

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.RotateCw
import com.mediahub.android.core.designsystem.MediaHubCircularProgress
import com.mediahub.android.core.designsystem.MediaHubText
import com.mediahub.android.core.image.PosterLoader
import com.mediahub.android.core.network.EmbyItem

/**
 * 电视端 10-foot 首页海报墙：
 * - 顶部仅保留「首页」与「设置」导航；
 * - 纵向展示各媒体库横向海报行（电影、电视剧等）；
 * - 首次进入自动落焦第一行第一张，从详情页返回时恢复到离开前的原卡片焦点。
 */
@Composable
internal fun TvHomeScreen(
    state: TvHomeUiState,
    posterLoader: PosterLoader,
    restoreFocusAnchor: TvFocusAnchor?,
    focusRestoreSignal: Int,
    onCardFocused: (TvFocusAnchor) -> Unit,
    onSelectItem: (rowId: String, item: EmbyItem) -> Unit,
    onLoadMore: (libraryId: String) -> Unit,
    onRetry: () -> Unit,
    onSelectSettings: () -> Unit,
) {
    val columnState = rememberLazyListState()
    val rowStates = remember { mutableMapOf<String, LazyListState>() }
    val cardFocusRequesters = remember { mutableMapOf<TvFocusAnchor, FocusRequester>() }
    val retryFocusRequester = remember { FocusRequester() }

    val hasRows = state.rows.isNotEmpty()
    // 仅在首次拿到行数据或从详情/设置返回时（focusRestoreSignal 递增）执行一次落焦恢复
    LaunchedEffect(hasRows, focusRestoreSignal) {
        if (!hasRows) return@LaunchedEffect
        val summaries = state.rows.map { TvFocusRowSummary(it.libraryId, it.items.map(EmbyItem::id)) }
        val target = TvNavigationReducer.resolveHomeFocusTarget(summaries, restoreFocusAnchor) ?: return@LaunchedEffect
        val rowIndex = state.rows.indexOfFirst { it.libraryId == target.rowId }
        val itemIndex = if (rowIndex >= 0) {
            state.rows[rowIndex].items.indexOfFirst { it.id == target.itemId }
        } else {
            -1
        }
        if (rowIndex >= 0) {
            runCatching { columnState.scrollToItem(rowIndex) }
        }
        if (rowIndex >= 0 && itemIndex >= 0) {
            val rowState = rowStates.getOrPut(target.rowId) { LazyListState() }
            runCatching { rowState.scrollToItem(itemIndex) }
        }
        withFrameNanos { }
        withFrameNanos { }
        runCatching {
            cardFocusRequesters.getOrPut(target) { FocusRequester() }.requestFocus()
        }
    }

    LaunchedEffect(state.errorMessage, state.loading, hasRows) {
        if (!state.loading && !hasRows && state.errorMessage != null) {
            runCatching { retryFocusRequester.requestFocus() }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(TvColors.Canvas),
    ) {
        TvTopBar(
            activeDestination = TvDestination.Home,
            onSelectHome = {},
            onSelectSettings = onSelectSettings,
        )

        when {
            state.loading && !hasRows -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        MediaHubCircularProgress()
                        MediaHubText(
                            text = "正在加载媒体库…",
                            color = TvColors.TextSecondary,
                            fontSize = TvTypography.Body,
                        )
                    }
                }
            }

            state.errorMessage != null && !hasRows -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = TvSpacing.SafeHorizontal),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(20.dp),
                    ) {
                        MediaHubText(
                            text = state.errorMessage,
                            color = TvColors.Danger,
                            fontSize = TvTypography.SectionTitle,
                            fontWeight = FontWeight.SemiBold,
                        )
                        TvFocusableButton(
                            label = "重试加载",
                            icon = Lucide.RotateCw,
                            variant = TvButtonVariant.Primary,
                            onClick = onRetry,
                            modifier = Modifier.focusRequester(retryFocusRequester),
                        )
                    }
                }
            }

            !hasRows -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = TvSpacing.SafeHorizontal),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                    ) {
                        MediaHubText(
                            text = "暂无可播放内容",
                            color = TvColors.TextPrimary,
                            fontSize = TvTypography.SectionTitle,
                            fontWeight = FontWeight.SemiBold,
                        )
                        MediaHubText(
                            text = "请先在 Emby 媒体库同步影片，然后按确认键刷新。",
                            color = TvColors.TextSecondary,
                            fontSize = TvTypography.Body,
                        )
                        TvFocusableButton(
                            label = "刷新媒体库",
                            icon = Lucide.RotateCw,
                            variant = TvButtonVariant.Primary,
                            onClick = onRetry,
                            modifier = Modifier.focusRequester(retryFocusRequester),
                        )
                    }
                }
            }

            else -> {
                LazyColumn(
                    state = columnState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        top = 8.dp,
                        bottom = TvSpacing.SafeVertical + 16.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(TvSpacing.RowGap),
                ) {
                    itemsIndexed(
                        items = state.rows,
                        key = { _, row -> row.libraryId },
                    ) { _, row ->
                        val rowState = remember(row.libraryId) {
                            rowStates.getOrPut(row.libraryId) { LazyListState() }
                        }
                        TvPosterRowSection(
                            row = row,
                            rowState = rowState,
                            posterLoader = posterLoader,
                            focusRequesterFor = { anchor ->
                                cardFocusRequesters.getOrPut(anchor) { FocusRequester() }
                            },
                            onCardFocused = { index, item ->
                                onCardFocused(TvFocusAnchor(row.libraryId, item.id))
                                if (row.hasMore && index >= row.items.size - 3) {
                                    onLoadMore(row.libraryId)
                                }
                            },
                            onSelectItem = { item -> onSelectItem(row.libraryId, item) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TvPosterRowSection(
    row: TvPosterRow,
    rowState: LazyListState,
    posterLoader: PosterLoader,
    focusRequesterFor: (TvFocusAnchor) -> FocusRequester,
    onCardFocused: (index: Int, item: EmbyItem) -> Unit,
    onSelectItem: (EmbyItem) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        MediaHubText(
            text = row.title,
            color = TvColors.TextPrimary,
            fontSize = TvTypography.SectionTitle,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = TvSpacing.SafeHorizontal),
        )

        LazyRow(
            state = rowState,
            contentPadding = PaddingValues(
                horizontal = TvSpacing.SafeHorizontal,
                vertical = 14.dp,
            ),
            horizontalArrangement = Arrangement.spacedBy(TvSpacing.CardGap),
        ) {
            itemsIndexed(
                items = row.items,
                key = { _, item -> "${row.libraryId}:${item.id}" },
            ) { index, item ->
                val anchor = TvFocusAnchor(rowId = row.libraryId, itemId = item.id)
                TvPosterCard(
                    item = item,
                    posterLoader = posterLoader,
                    onClick = { onSelectItem(item) },
                    onFocused = { onCardFocused(index, item) },
                    modifier = Modifier.focusRequester(focusRequesterFor(anchor)),
                )
            }
        }
    }
}
