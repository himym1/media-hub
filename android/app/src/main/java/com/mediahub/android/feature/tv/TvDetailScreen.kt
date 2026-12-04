package com.mediahub.android.feature.tv

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.composables.icons.lucide.ArrowLeft
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Play
import com.composables.icons.lucide.RotateCw
import com.mediahub.android.core.designsystem.MediaHubCircularProgress
import com.mediahub.android.core.designsystem.MediaHubIcon
import com.mediahub.android.core.designsystem.MediaHubText
import com.mediahub.android.core.image.PosterLoader
import com.mediahub.android.core.network.EmbyEpisode
import com.mediahub.android.core.network.EmbyItem
import com.mediahub.android.core.network.EmbyItemDetail
import com.mediahub.android.feature.library.EmbyAmbientBackdrop
import com.mediahub.android.feature.library.EmbyPoster
import com.mediahub.android.feature.library.LibraryDetailState
import com.mediahub.android.feature.library.displayEpisodeNumber
import com.mediahub.android.feature.library.displaySeason
import com.mediahub.android.feature.library.episodeLabel
import com.mediahub.android.feature.library.episodeProgressLabel
import com.mediahub.android.feature.library.playbackActionLabel
import com.mediahub.android.playback.PlaybackFallback
import java.util.Locale

/**
 * 电视端 10-foot 详情页：
 * 展示海报、片名、年份、评分、简介与主「播放」按钮（默认落焦）；
 * 剧集展示季切换标签与剧集卡片列表，选集直接起播。
 */
@Composable
internal fun TvDetailScreen(
    fallbackTitle: String,
    state: LibraryDetailState,
    posterLoader: PosterLoader,
    onPlayItem: (EmbyItem, PlaybackFallback) -> Unit,
    onRetry: () -> Unit,
    onBack: () -> Unit,
) {
    val playFocusRequester = remember { FocusRequester() }
    val firstSeasonFocusRequester = remember { FocusRequester() }
    val retryFocusRequester = remember { FocusRequester() }
    val detail = state.item
    val seasons = remember(state.episodes) {
        state.episodes.map { displaySeason(it.item.season) }.distinct().sorted()
    }
    var selectedSeason by remember(detail?.item?.id, seasons) {
        mutableIntStateOf(seasons.firstOrNull() ?: 1)
    }
    val seasonEpisodes = remember(state.episodes, selectedSeason) {
        state.episodes
            .filter { displaySeason(it.item.season) == selectedSeason }
            .sortedBy { displayEpisodeNumber(it.item) }
    }
    val primaryEpisode = remember(state.episodes, seasonEpisodes) {
        seasonEpisodes.firstOrNull { !it.item.played }
            ?: seasonEpisodes.firstOrNull()
            ?: state.episodes.firstOrNull()
    }

    // 详情加载完成后自动落焦到主播放按钮
    LaunchedEffect(detail?.item?.id, state.episodes.isNotEmpty()) {
        if (detail != null) {
            runCatching { playFocusRequester.requestFocus() }
        }
    }
    LaunchedEffect(state.errorMessage) {
        if (detail == null && state.errorMessage != null) {
            runCatching { retryFocusRequester.requestFocus() }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(TvColors.Canvas),
    ) {
        if (detail != null) {
            EmbyAmbientBackdrop(
                itemId = detail.item.id,
                loader = posterLoader,
                fadeToColor = TvColors.Canvas,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(360.dp),
            )
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                horizontal = TvSpacing.SafeHorizontal,
                vertical = TvSpacing.SafeVertical,
            ),
            verticalArrangement = Arrangement.spacedBy(28.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TvFocusableButton(
                        label = "返回",
                        icon = Lucide.ArrowLeft,
                        variant = TvButtonVariant.Secondary,
                        onClick = onBack,
                    )
                    MediaHubText(
                        text = detail?.item?.name ?: fallbackTitle,
                        color = TvColors.TextMuted,
                        fontSize = TvTypography.Body,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (state.loading && detail == null) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 120.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            MediaHubCircularProgress()
                            MediaHubText(
                                text = "正在读取影片详情…",
                                color = TvColors.TextSecondary,
                                fontSize = TvTypography.Body,
                            )
                        }
                    }
                }
            } else if (state.errorMessage != null && detail == null) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 80.dp),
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
                            label = "重新加载",
                            icon = Lucide.RotateCw,
                            variant = TvButtonVariant.Primary,
                            onClick = onRetry,
                            modifier = Modifier.focusRequester(retryFocusRequester),
                        )
                    }
                }
            } else if (detail != null) {
                item {
                    TvDetailHero(
                        detail = detail,
                        posterLoader = posterLoader,
                        primaryEpisode = primaryEpisode,
                        playFocusRequester = playFocusRequester,
                        downFocusRequester = if (seasons.size > 1) firstSeasonFocusRequester else null,
                        onPlay = {
                            if (detail.item.type == "Series" && primaryEpisode != null) {
                                onPlayItem(
                                    primaryEpisode.item,
                                    PlaybackFallback(primaryEpisode.appUrl, primaryEpisode.externalUrl),
                                )
                            } else {
                                onPlayItem(
                                    detail.item,
                                    PlaybackFallback(detail.appUrl, detail.externalUrl),
                                )
                            }
                        },
                    )
                }

                if (detail.item.type == "Series") {
                    item {
                        TvSeriesEpisodesSection(
                            seriesTitle = detail.item.name,
                            seasons = seasons,
                            selectedSeason = selectedSeason,
                            episodes = seasonEpisodes,
                            loading = state.loadingEpisodes,
                            errorMessage = state.episodesError,
                            firstSeasonFocusRequester = firstSeasonFocusRequester,
                            onSelectSeason = { selectedSeason = it },
                            onPlayEpisode = { episode ->
                                onPlayItem(
                                    episode.item,
                                    PlaybackFallback(episode.appUrl, episode.externalUrl),
                                )
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TvDetailHero(
    detail: EmbyItemDetail,
    posterLoader: PosterLoader,
    primaryEpisode: EmbyEpisode?,
    playFocusRequester: FocusRequester,
    downFocusRequester: FocusRequester?,
    onPlay: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(28.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .width(168.dp)
                .aspectRatio(2f / 3f)
                .clip(TvShapes.Card)
                .background(TvColors.Surface)
                .border(1.dp, TvColors.BorderSubtle, TvShapes.Card),
        ) {
            EmbyPoster(
                itemId = detail.item.id,
                loader = posterLoader,
                contentDescription = detail.item.name,
                modifier = Modifier.fillMaxSize(),
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            MediaHubText(
                text = detail.item.name,
                color = TvColors.TextPrimary,
                fontSize = TvTypography.HeroTitle,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            val metaParts = buildList {
                detail.item.year?.let { add("${it}年") }
                detail.communityRating?.takeIf { it > 0.0 }?.let {
                    add(String.format(Locale.US, "评分 %.1f", it))
                }
                detail.runtimeMinutes?.takeIf { it > 0 }?.let { add("${it} 分钟") }
                if (detail.genres.isNotEmpty()) {
                    add(detail.genres.take(3).joinToString(" / "))
                }
            }
            if (metaParts.isNotEmpty()) {
                MediaHubText(
                    text = metaParts.joinToString("  ·  "),
                    color = TvColors.TextSecondary,
                    fontSize = TvTypography.Meta,
                    fontWeight = FontWeight.Medium,
                )
            }

            val overviewText = detail.overview.orEmpty()
            if (overviewText.isNotBlank()) {
                MediaHubText(
                    text = overviewText,
                    color = TvColors.TextSecondary,
                    fontSize = TvTypography.Body,
                    maxLines = 5,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            val playLabel = when {
                detail.item.type == "Series" && primaryEpisode != null -> {
                    "播放 ${episodeLabel(primaryEpisode, detail.item.name)}"
                }
                detail.item.type == "Series" -> "加载剧集中…"
                else -> playbackActionLabel(detail.item)
            }
            val playEnabled = detail.item.type != "Series" || primaryEpisode != null

            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                TvFocusableButton(
                    label = playLabel,
                    icon = Lucide.Play,
                    variant = TvButtonVariant.Primary,
                    enabled = playEnabled,
                    onClick = onPlay,
                    modifier = Modifier
                        .focusRequester(playFocusRequester)
                        .focusProperties {
                            if (downFocusRequester != null) {
                                down = downFocusRequester
                            }
                        },
                )
            }
        }
    }
}

@Composable
private fun TvSeriesEpisodesSection(
    seriesTitle: String,
    seasons: List<Int>,
    selectedSeason: Int,
    episodes: List<EmbyEpisode>,
    loading: Boolean,
    errorMessage: String?,
    firstSeasonFocusRequester: FocusRequester,
    onSelectSeason: (Int) -> Unit,
    onPlayEpisode: (EmbyEpisode) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        MediaHubText(
            text = "选集播放",
            color = TvColors.TextPrimary,
            fontSize = TvTypography.SectionTitle,
            fontWeight = FontWeight.Bold,
        )

        if (loading && episodes.isEmpty()) {
            MediaHubText(
                text = "正在加载剧集列表…",
                color = TvColors.TextSecondary,
                fontSize = TvTypography.Body,
            )
            return
        }

        if (errorMessage != null && episodes.isEmpty()) {
            MediaHubText(
                text = errorMessage,
                color = TvColors.Danger,
                fontSize = TvTypography.Body,
            )
            return
        }

        if (seasons.size > 1) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(vertical = 6.dp),
            ) {
                items(seasons, key = { it }) { season ->
                    val label = if (season == 0) "特别篇" else "第 $season 季"
                    TvSeasonTab(
                        label = label,
                        selected = season == selectedSeason,
                        onClick = { onSelectSeason(season) },
                        modifier = if (season == selectedSeason) {
                            Modifier.focusRequester(firstSeasonFocusRequester)
                        } else {
                            Modifier
                        },
                    )
                }
            }
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            contentPadding = PaddingValues(vertical = 12.dp),
        ) {
            items(episodes, key = { it.item.id }) { episode ->
                TvEpisodeCard(
                    episode = episode,
                    seriesTitle = seriesTitle,
                    onClick = { onPlayEpisode(episode) },
                )
            }
        }
    }
}

@Composable
private fun TvSeasonTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (focused) TvSpacing.FocusScale else 1f,
        animationSpec = tween(durationMillis = 120),
        label = "tv-season-scale",
    )
    Box(
        modifier = modifier
            .zIndex(if (focused) 1f else 0f)
            .scale(scale)
            .heightIn(min = 48.dp)
            .clip(TvShapes.Pill)
            .background(
                when {
                    focused -> TvColors.SurfaceFocused
                    selected -> TvColors.FocusGlow
                    else -> TvColors.SurfaceElevated
                },
            )
            .border(
                width = if (focused) TvSpacing.FocusBorderWidth else 1.dp,
                color = when {
                    focused -> TvColors.FocusBorder
                    selected -> TvColors.FocusBorder.copy(alpha = 0.6f)
                    else -> TvColors.BorderSubtle
                },
                shape = TvShapes.Pill,
            )
            .semantics { contentDescription = label }
            .onFocusChanged { focused = it.isFocused }
            .clickable(
                role = Role.Tab,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 22.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        MediaHubText(
            text = label,
            color = if (focused || selected) TvColors.TextPrimary else TvColors.TextSecondary,
            fontSize = TvTypography.Button,
            fontWeight = if (selected || focused) FontWeight.SemiBold else FontWeight.Medium,
        )
    }
}

@Composable
private fun TvEpisodeCard(
    episode: EmbyEpisode,
    seriesTitle: String,
    onClick: () -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (focused) TvSpacing.FocusScale else 1f,
        animationSpec = tween(durationMillis = 130),
        label = "tv-episode-scale",
    )
    val epNum = displayEpisodeNumber(episode.item)
    val code = "E${epNum.toString().padStart(2, '0')}"
    val progress = episodeProgressLabel(episode)

    Column(
        modifier = Modifier
            .width(300.dp)
            .heightIn(min = 148.dp)
            .zIndex(if (focused) 2f else 0f)
            .scale(scale)
            .clip(TvShapes.Card)
            .background(if (focused) TvColors.SurfaceFocused else TvColors.Surface)
            .border(
                width = if (focused) TvSpacing.FocusBorderWidth else 1.dp,
                color = if (focused) TvColors.FocusBorder else TvColors.BorderSubtle,
                shape = TvShapes.Card,
            )
            .semantics { contentDescription = "播放 ${episodeLabel(episode, seriesTitle)}" }
            .onFocusChanged { focused = it.isFocused }
            .clickable(
                role = Role.Button,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MediaHubIcon(
                    imageVector = Lucide.Play,
                    contentDescription = null,
                    tint = if (focused) TvColors.FocusBorder else TvColors.Accent,
                    modifier = Modifier.size(18.dp),
                )
                MediaHubText(
                    text = code,
                    color = if (focused) TvColors.FocusBorder else TvColors.Accent,
                    fontSize = TvTypography.Meta,
                    fontWeight = FontWeight.Bold,
                )
            }
            val meta = listOfNotNull(
                episode.runtimeMinutes?.takeIf { it > 0 }?.let { "${it}分钟" },
                progress.takeIf { it.isNotBlank() },
            ).joinToString(" · ")
            if (meta.isNotEmpty()) {
                MediaHubText(
                    text = meta,
                    color = TvColors.TextMuted,
                    fontSize = 16.sp,
                    maxLines = 1,
                )
            }
        }
        MediaHubText(
            text = episode.item.name.ifBlank { "第 $epNum 集" },
            color = TvColors.TextPrimary,
            fontSize = TvTypography.CardTitle,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        val epOverview = episode.overview.orEmpty()
        if (epOverview.isNotBlank()) {
            MediaHubText(
                text = epOverview,
                color = TvColors.TextSecondary,
                fontSize = 16.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
