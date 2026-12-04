package com.mediahub.android.feature.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composables.icons.lucide.BellPlus
import com.composables.icons.lucide.Film
import com.composables.icons.lucide.Flame
import com.composables.icons.lucide.LayoutGrid
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.RefreshCw
import com.composables.icons.lucide.Search
import com.composables.icons.lucide.Sparkles
import com.composables.icons.lucide.Star
import com.composables.icons.lucide.Tv
import com.mediahub.android.app.LocalTwoPane
import com.mediahub.android.core.designsystem.MediaHubButton
import com.mediahub.android.core.designsystem.MediaHubCard
import com.mediahub.android.core.designsystem.MediaHubColors
import com.mediahub.android.core.designsystem.MediaHubEmptyState
import com.mediahub.android.core.designsystem.MediaHubListDetail
import com.mediahub.android.core.designsystem.MediaHubListDivider
import com.mediahub.android.core.designsystem.MediaHubSearchBar
import com.mediahub.android.core.designsystem.MediaHubSearchField
import com.mediahub.android.core.designsystem.MediaHubSecondaryButton
import com.mediahub.android.core.designsystem.MediaHubSmallTitle
import com.mediahub.android.core.designsystem.MediaHubText
import com.mediahub.android.core.designsystem.MediaHubTextButton
import com.mediahub.android.core.network.DiscoveryGenre
import com.mediahub.android.core.network.DiscoveryItem
import com.mediahub.android.core.network.SearchCandidate

@Composable
internal fun SearchRoute(
    viewModel: SearchViewModel,
    onTransferCreated: () -> Unit,
    onSubscriptionRequested: (SearchCandidate) -> Unit,
    onOpenServices: () -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsState()

    // Single-time initial load, avoiding repeated flickering on tab navigation
    LaunchedEffect(Unit) {
        viewModel.loadInitialData()
    }

    LaunchedEffect(viewModel, onTransferCreated) {
        viewModel.events.collect { event ->
            when (event) {
                SearchEvent.TransferCreated -> onTransferCreated()
                is SearchEvent.SubscriptionRequested -> onSubscriptionRequested(event.candidate)
            }
        }
    }

    SearchScreen(
        uiState = uiState,
        onQueryChanged = viewModel::onQueryChanged,
        onSearch = viewModel::submitSearch,
        onRefreshOverview = viewModel::refreshAll,
        onTrendingSelected = viewModel::searchTrending,
        onCandidateSelected = viewModel::onCandidateSelected,
        onRecommendationSelected = viewModel::searchRecommendation,
        onShuffleRecommendations = viewModel::shuffleRecommendations,
        onCategorySelected = viewModel::onCategorySelected,
        onPipelineFilterSelected = viewModel::onPipelineFilterSelected,
        onGenreSelected = viewModel::selectGenre,
        onOpenServices = onOpenServices,
        onTransfer = viewModel::createTransfer,
        onSubscribe = viewModel::requestSubscription,
        onImportShare = viewModel::importShare,
    )
}

@Composable
internal fun SearchScreen(
    uiState: SearchUiState,
    onQueryChanged: (String) -> Unit,
    onSearch: () -> Unit,
    onRefreshOverview: () -> Unit,
    onTrendingSelected: (DiscoveryItem) -> Unit,
    onCandidateSelected: (String) -> Unit,
    onRecommendationSelected: (DiscoveryItem) -> Unit,
    onShuffleRecommendations: () -> Unit = {},
    onCategorySelected: (String) -> Unit = {},
    onPipelineFilterSelected: (String) -> Unit = {},
    onGenreSelected: (DiscoveryGenre?) -> Unit = {},
    onOpenServices: () -> Unit = {},
    onTransfer: (String) -> Unit = {},
    onSubscribe: (String) -> Unit = {},
    onImportShare: (String, String, String) -> Unit = { _, _, _ -> },
) {
    var showHealthDialog by remember { mutableStateOf(false) }

    if (showHealthDialog) {
        SystemHealthDetailDialog(
            integrations = uiState.integrations,
            refreshing = uiState.refreshing,
            onRefresh = onRefreshOverview,
            onOpenServices = {
                showHealthDialog = false
                onOpenServices()
            },
            onDismiss = { showHealthDialog = false },
        )
    }

    if (LocalTwoPane.current) {
        SearchTwoPane(
            uiState = uiState,
            onQueryChanged = onQueryChanged,
            onSearch = onSearch,
            onRefreshOverview = onRefreshOverview,
            onTrendingSelected = onTrendingSelected,
            onCandidateSelected = onCandidateSelected,
            onRecommendationSelected = onRecommendationSelected,
            onShuffleRecommendations = onShuffleRecommendations,
            onGenreSelected = onGenreSelected,
            onCategorySelected = onCategorySelected,
            onPipelineFilterSelected = onPipelineFilterSelected,
            onOpenServices = onOpenServices,
            onOpenHealthDetail = { showHealthDialog = true },
            onTransfer = onTransfer,
            onSubscribe = onSubscribe,
            onImportShare = onImportShare,
        )
        return
    }

    val selectedCandidate = uiState.selectedCandidate
    var expanded by remember {
        mutableStateOf(uiState.submittedQuery.isNotBlank() || uiState.results.isNotEmpty())
    }

    LaunchedEffect(uiState.submittedQuery, uiState.searching, uiState.results.size) {
        if (uiState.submittedQuery.isNotBlank() || uiState.searching || uiState.results.isNotEmpty()) {
            expanded = true
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        MediaHubSearchBar(
            query = uiState.query,
            onQueryChange = onQueryChanged,
            onSearch = onSearch,
            expanded = expanded,
            onExpandedChange = { expanded = it },
            enabled = !uiState.searching,
            modifier = if (expanded) {
                Modifier.weight(1f).fillMaxWidth().padding(top = 4.dp)
            } else {
                Modifier.fillMaxWidth().padding(top = 4.dp)
            },
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
                if (uiState.submittedQuery.isNotBlank() || uiState.searching) {
                    MediaHubSmallTitle(text = uiState.resultsHeading)
                    if (uiState.focusSubtitle.isNotBlank() && !uiState.searching) {
                        MediaHubText(
                            text = uiState.focusSubtitle,
                            color = MediaHubColors.TextMuted,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(top = 2.dp, bottom = 4.dp),
                        )
                    }
                }
                uiState.errorMessage?.let { message ->
                    StatusMessage(message, MediaHubColors.Error)
                }
                uiState.sourceMessage?.let { message ->
                    StatusMessage(message, MediaHubColors.Warning)
                }
                uiState.transferMessage?.let { message ->
                    StatusMessage(message, transferMessageColor(message))
                }
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (uiState.titleIdentity != null) {
                        item(key = "identity") {
                            SearchIdentityCard(identity = uiState.titleIdentity)
                        }
                    }
                    if (uiState.results.isNotEmpty()) {
                        item(key = "pipeline-filter") {
                            PipelineFilterChips(
                                selected = uiState.pipelineFilter,
                                transferCount = uiState.results.count { !isDownloadable(it) },
                                downloadCount = uiState.results.count { isDownloadable(it) },
                                total = uiState.results.size,
                                onSelected = onPipelineFilterSelected,
                            )
                        }
                    }
                    if (uiState.visibleResults.isNotEmpty()) {
                        item(key = "results") {
                            MediaHubCard {
                                uiState.visibleResults.forEachIndexed { index, candidate ->
                                    if (index > 0) MediaHubListDivider()
                                    ReleaseRow(
                                        candidate = candidate,
                                        fallbackPoster = uiState.identities.singleOrNull()?.posterUrl,
                                        selected = selectedCandidate?.id == candidate.id,
                                        onClick = { onCandidateSelected(candidate.id) },
                                    )
                                }
                            }
                        }
                    }
                    if (uiState.recommendations.isNotEmpty()) {
                        item(key = "recommendations-heading") {
                            MediaHubSmallTitle(text = "相似内容")
                        }
                        item(key = "recommendations") {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                contentPadding = PaddingValues(horizontal = 4.dp),
                            ) {
                                items(uiState.recommendations, key = { "${it.mediaType}-${it.tmdbId}" }) { item ->
                                    DiscoveryItemCard(item = item, onClick = { onRecommendationSelected(item) })
                                }
                            }
                        }
                    }
                    if (!uiState.searching && uiState.submittedQuery.isNotBlank() && uiState.results.isEmpty() && uiState.errorMessage == null) {
                        item {
                            MediaHubText(
                                text = if (uiState.focusTitle.isNotBlank()) {
                                    "没有找到《${uiState.focusTitle}》的可获取版本"
                                } else {
                                    "没有找到匹配资源"
                                },
                                modifier = Modifier.padding(vertical = 28.dp),
                                color = MediaHubColors.TextMuted,
                                fontSize = 13.sp,
                            )
                        }
                    }
                }
                if (selectedCandidate != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        MediaHubSecondaryButton(
                            label = "订阅",
                            icon = Lucide.BellPlus,
                            enabled = selectedCandidate.tmdbId != null && selectedCandidate.transferState != "identity_required",
                            modifier = Modifier.weight(0.35f),
                            onClick = { onSubscribe(selectedCandidate.id) },
                        )
                        MediaHubButton(
                            label = transferActionLabel(selectedCandidate, uiState.transferringCandidateId == selectedCandidate.id),
                            enabled = selectedCandidate.transferToken != null && uiState.transferringCandidateId == null,
                            modifier = Modifier.weight(0.65f),
                            onClick = { onTransfer(selectedCandidate.id) },
                        )
                    }
                }
            }
        }

        if (!expanded) {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // 1. Compact Sleek System Health Bar (Click opens detail dialog)
                item(key = "health-bar") {
                    SystemHealthPillBar(
                        integrations = uiState.integrations,
                        refreshing = uiState.refreshing,
                        onRefresh = onRefreshOverview,
                        onOpenDetail = { showHealthDialog = true },
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp),
                    )
                }

                if (uiState.initialLoading) {
                    item(key = "skeleton") {
                        DiscoverySkeletonScreen(modifier = Modifier.padding(horizontal = 16.dp))
                    }
                } else {
                    // 2. Cinematic Hero Gallery Carousel
                    if (uiState.heroItems.isNotEmpty()) {
                        item(key = "hero-carousel") {
                            HeroGalleryCarousel(
                                items = uiState.heroItems,
                                onSelect = onTrendingSelected,
                                modifier = Modifier.padding(horizontal = 16.dp),
                            )
                        }
                    }

                    // 3. Category Filter Chips
                    item(key = "category-tabs") {
                        CategoryTabs(
                            selectedCategory = uiState.selectedCategory,
                            onCategorySelected = onCategorySelected,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }

                    if (uiState.movieGenres.isNotEmpty() &&
                        (uiState.selectedCategory == "all" || uiState.selectedCategory == "movie")
                    ) {
                        item(key = "genre-chips") {
                            GenreFilterChips(
                                genres = uiState.movieGenres,
                                selectedGenreId = uiState.selectedGenreId,
                                onGenreSelected = onGenreSelected,
                                modifier = Modifier.padding(horizontal = 16.dp),
                            )
                        }
                    }

                    if (uiState.selectedGenreId != null &&
                        (uiState.genreItems.isNotEmpty() || uiState.loadingGenre)
                    ) {
                        item(key = "genre-browse") {
                            DiscoveryGallerySection(
                                title = uiState.selectedGenreName?.let { "${it}片" } ?: "类型精选",
                                subtitle = if (uiState.loadingGenre) "正在加载…" else "",
                                icon = Lucide.LayoutGrid,
                                items = uiState.genreItems,
                                onSelect = onTrendingSelected,
                            )
                        }
                    }

                    if ((uiState.selectedCategory == "all" || uiState.selectedCategory == "movie") &&
                        uiState.topRatedMovies.isNotEmpty()
                    ) {
                        item(key = "top-rated-movies") {
                            DiscoveryGallerySection(
                                title = "高分电影",
                                subtitle = "TMDB 高分",
                                icon = Lucide.Star,
                                items = uiState.topRatedMovies,
                                onSelect = onTrendingSelected,
                            )
                        }
                    }

                    if ((uiState.selectedCategory == "all" || uiState.selectedCategory == "series") &&
                        uiState.popularSeries.isNotEmpty()
                    ) {
                        item(key = "popular-series") {
                            DiscoveryGallerySection(
                                title = "热门剧集",
                                subtitle = "TMDB 热度",
                                icon = Lucide.Tv,
                                items = uiState.popularSeries,
                                onSelect = onTrendingSelected,
                            )
                        }
                    }

                    // 4. Personalized / Library-based Recommendations (猜你喜欢)
                    if (uiState.selectedCategory == "all" || uiState.selectedCategory == "recommended") {
                        if (uiState.libraryRecommendations.isNotEmpty()) {
                            item(key = "library-recs") {
                                DiscoveryGallerySection(
                                    title = "猜你喜欢",
                                    subtitle = uiState.libraryRecommendationSeed?.let { "基于《$it》" } ?: "",
                                    icon = Lucide.Sparkles,
                                    items = uiState.libraryRecommendations,
                                    onSelect = onRecommendationSelected,
                                    actionLabel = if (uiState.shufflingRecommendations) "换一批…" else "换一批",
                                    onAction = onShuffleRecommendations,
                                    actionEnabled = !uiState.shufflingRecommendations,
                                )
                            }
                        } else if (uiState.selectedCategory == "recommended") {
                            item(key = "empty-recs") {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    MediaHubEmptyState(
                                        title = "还没有推荐",
                                        message = "在片库播放几部影片，或点刷新后会出现",
                                        icon = Lucide.Sparkles,
                                    )
                                    MediaHubTextButton(
                                        label = "刷新推荐",
                                        icon = Lucide.RefreshCw,
                                        onClick = onRefreshOverview,
                                    )
                                }
                            }
                        }
                    }

                    // 5. Trending Movies (热门电影)
                    if ((uiState.selectedCategory == "all" || uiState.selectedCategory == "movie") &&
                        uiState.trendingMovies.isNotEmpty()
                    ) {
                        item(key = "trending-movies") {
                            DiscoveryGallerySection(
                                title = "热门电影",
                                subtitle = "",
                                icon = Lucide.Film,
                                items = uiState.trendingMovies,
                                onSelect = onTrendingSelected,
                            )
                        }
                    }

                    // 6. Trending Series (热门剧集)
                    if ((uiState.selectedCategory == "all" || uiState.selectedCategory == "series") &&
                        uiState.trendingSeries.isNotEmpty()
                    ) {
                        item(key = "trending-series") {
                            DiscoveryGallerySection(
                                title = "连载热播",
                                subtitle = "",
                                icon = Lucide.Tv,
                                items = uiState.trendingSeries,
                                onSelect = onTrendingSelected,
                            )
                        }
                    }

                    // 7. All Top Popular / Discovery feed
                    if (uiState.selectedCategory == "all" && uiState.trending.size > 5) {
                        item(key = "more-trending") {
                            DiscoveryGallerySection(
                                title = "本周热门",
                                subtitle = "",
                                icon = Lucide.Flame,
                                items = uiState.trending.drop(5),
                                onSelect = onTrendingSelected,
                            )
                        }
                    }

                    item(key = "share-import") {
                        ShareImportCard(
                            importing = uiState.shareImporting,
                            message = uiState.shareImportMessage,
                            onImport = onImportShare,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchTwoPane(
    uiState: SearchUiState,
    onQueryChanged: (String) -> Unit,
    onSearch: () -> Unit,
    onRefreshOverview: () -> Unit,
    onTrendingSelected: (DiscoveryItem) -> Unit,
    onCandidateSelected: (String) -> Unit,
    onRecommendationSelected: (DiscoveryItem) -> Unit,
    onShuffleRecommendations: () -> Unit = {},
    onGenreSelected: (DiscoveryGenre?) -> Unit = {},
    onCategorySelected: (String) -> Unit = {},
    onPipelineFilterSelected: (String) -> Unit = {},
    onOpenServices: () -> Unit = {},
    onOpenHealthDetail: () -> Unit = {},
    onTransfer: (String) -> Unit = {},
    onSubscribe: (String) -> Unit = {},
    onImportShare: (String, String, String) -> Unit = { _, _, _ -> },
) {
    val selectedCandidate = uiState.selectedCandidate
    val showingResults = uiState.submittedQuery.isNotBlank() || uiState.searching || uiState.results.isNotEmpty()

    MediaHubListDetail(
        detailOpen = selectedCandidate != null,
        emptyTitle = "选择一个资源",
        emptyMessage = "从左侧打开详情后转存或订阅",
        emptyIcon = Lucide.Search,
        list = {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp)
                    .testTag("search-list-pane"),
            ) {
                MediaHubSearchField(
                    value = uiState.query,
                    onValueChange = onQueryChanged,
                    onSearch = onSearch,
                    enabled = !uiState.searching,
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 8.dp),
                )
                if (showingResults) {
                    if (uiState.submittedQuery.isNotBlank() || uiState.searching) {
                        MediaHubSmallTitle(text = uiState.resultsHeading)
                        if (uiState.focusSubtitle.isNotBlank() && !uiState.searching) {
                            MediaHubText(
                                text = uiState.focusSubtitle,
                                color = MediaHubColors.TextMuted,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(top = 2.dp, bottom = 4.dp),
                            )
                        }
                    }
                    uiState.errorMessage?.let { StatusMessage(it, MediaHubColors.Error) }
                    uiState.sourceMessage?.let { StatusMessage(it, MediaHubColors.Warning) }
                    uiState.transferMessage?.let { StatusMessage(it, transferMessageColor(it)) }
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (uiState.titleIdentity != null) {
                            item(key = "identity") {
                                SearchIdentityCard(identity = uiState.titleIdentity)
                            }
                        }
                        if (uiState.results.isNotEmpty()) {
                            item(key = "pipeline-filter") {
                                PipelineFilterChips(
                                    selected = uiState.pipelineFilter,
                                    transferCount = uiState.results.count { !isDownloadable(it) },
                                    downloadCount = uiState.results.count { isDownloadable(it) },
                                    total = uiState.results.size,
                                    onSelected = onPipelineFilterSelected,
                                )
                            }
                        }
                        if (uiState.visibleResults.isNotEmpty()) {
                            item(key = "results") {
                                MediaHubCard {
                                    uiState.visibleResults.forEachIndexed { index, candidate ->
                                        if (index > 0) MediaHubListDivider()
                                        ReleaseRow(
                                            candidate = candidate,
                                            fallbackPoster = uiState.identities.singleOrNull()?.posterUrl,
                                            selected = selectedCandidate?.id == candidate.id,
                                            onClick = { onCandidateSelected(candidate.id) },
                                        )
                                    }
                                }
                            }
                        }
                        if (!uiState.searching && uiState.submittedQuery.isNotBlank() && uiState.results.isEmpty() && uiState.errorMessage == null) {
                            item {
                                MediaHubText(
                                    text = if (uiState.focusTitle.isNotBlank()) {
                                        "没有找到《${uiState.focusTitle}》的可获取版本"
                                    } else {
                                        "没有找到匹配资源"
                                    },
                                    modifier = Modifier.padding(vertical = 28.dp),
                                    color = MediaHubColors.TextMuted,
                                    fontSize = 13.sp,
                                )
                            }
                        }
                    }
                } else {
                    SearchIdleOverview(
                        uiState = uiState,
                        onRefresh = onRefreshOverview,
                        onOpenDetail = onOpenHealthDetail,
                        onSelect = onTrendingSelected,
                        onShuffleRecommendations = onShuffleRecommendations,
                        onGenreSelected = onGenreSelected,
                        onCategorySelected = onCategorySelected,
                        onImportShare = onImportShare,
                    )
                }
            }
        },
        detail = {
            if (selectedCandidate != null) {
                SearchCandidateDetail(
                    uiState = uiState,
                    candidate = selectedCandidate,
                    onTransfer = onTransfer,
                    onSubscribe = onSubscribe,
                    onRecommendationSelected = onRecommendationSelected,
                )
            }
        },
    )
}

@Composable
private fun SearchIdleOverview(
    uiState: SearchUiState,
    onRefresh: () -> Unit,
    onOpenDetail: () -> Unit,
    onSelect: (DiscoveryItem) -> Unit,
    onShuffleRecommendations: () -> Unit,
    onGenreSelected: (DiscoveryGenre?) -> Unit = {},
    onCategorySelected: (String) -> Unit = {},
    onImportShare: (String, String, String) -> Unit = { _, _, _ -> },
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            SystemHealthPillBar(
                integrations = uiState.integrations,
                refreshing = uiState.refreshing,
                onRefresh = onRefresh,
                onOpenDetail = onOpenDetail,
            )
        }
        if (uiState.heroItems.isNotEmpty()) {
            item {
                HeroGalleryCarousel(
                    items = uiState.heroItems,
                    onSelect = onSelect,
                )
            }
        }
        item {
            CategoryTabs(
                selectedCategory = uiState.selectedCategory,
                onCategorySelected = onCategorySelected,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
        if (uiState.movieGenres.isNotEmpty() &&
            (uiState.selectedCategory == "all" || uiState.selectedCategory == "movie")
        ) {
            item {
                GenreFilterChips(
                    genres = uiState.movieGenres,
                    selectedGenreId = uiState.selectedGenreId,
                    onGenreSelected = onGenreSelected,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
        }
        if (uiState.selectedGenreId != null &&
            (uiState.genreItems.isNotEmpty() || uiState.loadingGenre)
        ) {
            item {
                DiscoveryGallerySection(
                    title = uiState.selectedGenreName?.let { "${it}片" } ?: "类型精选",
                    subtitle = if (uiState.loadingGenre) "正在加载…" else "",
                    icon = Lucide.LayoutGrid,
                    items = uiState.genreItems,
                    onSelect = onSelect,
                )
            }
        }
        if ((uiState.selectedCategory == "all" || uiState.selectedCategory == "movie") &&
            uiState.topRatedMovies.isNotEmpty()
        ) {
            item {
                DiscoveryGallerySection(
                    title = "高分电影",
                    subtitle = "TMDB 高分",
                    icon = Lucide.Star,
                    items = uiState.topRatedMovies,
                    onSelect = onSelect,
                )
            }
        }
        if ((uiState.selectedCategory == "all" || uiState.selectedCategory == "series") &&
            uiState.popularSeries.isNotEmpty()
        ) {
            item {
                DiscoveryGallerySection(
                    title = "热门剧集",
                    subtitle = "TMDB 热度",
                    icon = Lucide.Tv,
                    items = uiState.popularSeries,
                    onSelect = onSelect,
                )
            }
        }
        if ((uiState.selectedCategory == "all" || uiState.selectedCategory == "recommended") &&
            uiState.libraryRecommendations.isNotEmpty()
        ) {
            item {
                DiscoveryGallerySection(
                    title = "猜你喜欢",
                    subtitle = uiState.libraryRecommendationSeed?.let { "基于《$it》" } ?: "",
                    icon = Lucide.Sparkles,
                    items = uiState.libraryRecommendations,
                    onSelect = onSelect,
                    actionLabel = if (uiState.shufflingRecommendations) "换一批…" else "换一批",
                    onAction = onShuffleRecommendations,
                    actionEnabled = !uiState.shufflingRecommendations,
                )
            }
        }
        if (uiState.selectedCategory == "all" && uiState.trending.isNotEmpty()) {
            item {
                DiscoveryGallerySection(
                    title = "热门精选",
                    subtitle = "",
                    icon = Lucide.Flame,
                    items = uiState.trending,
                    onSelect = onSelect,
                )
            }
        }
        item {
            ShareImportCard(
                importing = uiState.shareImporting,
                message = uiState.shareImportMessage,
                onImport = onImportShare,
            )
        }
    }
}
