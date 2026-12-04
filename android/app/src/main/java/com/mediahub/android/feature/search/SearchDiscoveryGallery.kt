package com.mediahub.android.feature.search

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composables.icons.lucide.ChevronDown
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.ChevronUp
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.RefreshCw
import com.mediahub.android.core.designsystem.BadgeVariant
import com.mediahub.android.core.designsystem.MediaHubBadge
import com.mediahub.android.core.designsystem.MediaHubButton
import com.mediahub.android.core.designsystem.MediaHubCard
import com.mediahub.android.core.designsystem.MediaHubColors
import com.mediahub.android.core.designsystem.MediaHubDialog
import com.mediahub.android.core.designsystem.MediaHubFilterChip
import com.mediahub.android.core.designsystem.MediaHubIcon
import com.mediahub.android.core.designsystem.MediaHubIconButton
import com.mediahub.android.core.designsystem.MediaHubListDivider
import com.mediahub.android.core.designsystem.MediaHubPreferenceRow
import com.mediahub.android.core.designsystem.MediaHubShimmerBox
import com.mediahub.android.core.designsystem.MediaHubSmallTitle
import com.mediahub.android.core.designsystem.MediaHubTabRow
import com.mediahub.android.core.designsystem.MediaHubText
import com.mediahub.android.core.designsystem.MediaHubTextButton
import com.mediahub.android.core.designsystem.MediaHubTextField
import com.mediahub.android.core.image.RemotePoster
import com.mediahub.android.core.network.DiscoveryGenre
import com.mediahub.android.core.network.DiscoveryItem
import com.mediahub.android.core.network.IntegrationHealth
import androidx.compose.foundation.border
import com.mediahub.android.core.designsystem.MediaHubShapes

@Composable
internal fun SystemHealthDetailDialog(
    integrations: List<IntegrationHealth>,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    onOpenServices: () -> Unit,
    onDismiss: () -> Unit,
) {
    MediaHubDialog(
        title = "服务状态",
        onDismiss = onDismiss,
        confirmLabel = "服务设置",
        onConfirm = onOpenServices,
    ) {
        if (integrations.isEmpty()) {
            MediaHubText(
                text = "正在读取服务状态…",
                fontSize = 13.sp,
                color = MediaHubColors.TextMuted,
                modifier = Modifier.padding(vertical = 12.dp),
            )
        } else {
            integrations.forEachIndexed { index, item ->
                if (index > 0) MediaHubListDivider()
                val (badgeLabel, badgeVariant) = when (item.status) {
                    "healthy" -> "正常" to BadgeVariant.Success
                    "unconfigured" -> "未配置" to BadgeVariant.Warning
                    "unauthorized" -> "鉴权失效" to BadgeVariant.Error
                    "degraded" -> "异常" to BadgeVariant.Error
                    else -> item.status to BadgeVariant.Neutral
                }
                MediaHubPreferenceRow(
                    title = item.label,
                    summary = item.detail.ifBlank { integrationDescription(item.id) },
                    onClick = onOpenServices,
                    end = { MediaHubBadge(text = badgeLabel, variant = badgeVariant) },
                )
            }
        }
        MediaHubTextButton(
            label = if (refreshing) "检测中…" else "重新检测",
            icon = Lucide.RefreshCw,
            enabled = !refreshing,
            onClick = onRefresh,
        )
    }
}

/**
 * Compact, modern floating status capsule for external integrations
 */
@Composable
internal fun SystemHealthPillBar(
    integrations: List<IntegrationHealth>,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    onOpenDetail: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val healthyCount = integrations.count { it.status == "healthy" }
    val totalCount = integrations.size
    val allHealthy = totalCount > 0 && healthyCount == totalCount

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(MediaHubColors.SurfaceHigh)
            .clickable(onClick = onOpenDetail)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f),
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(if (allHealthy) MediaHubColors.Success else MediaHubColors.Warning),
            )
            MediaHubText(
                text = if (integrations.isEmpty()) {
                    "服务状态正在读取…"
                } else {
                    integrations.joinToString(" · ") { "${it.label} ${statusLabel(it.status)}" }
                },
                fontSize = 12.sp,
                color = MediaHubColors.TextSecondary,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            MediaHubIcon(
                imageVector = Lucide.ChevronRight,
                contentDescription = "查看服务详情",
                tint = MediaHubColors.TextMuted,
                modifier = Modifier.size(14.dp),
            )
        }

        MediaHubIconButton(
            imageVector = Lucide.RefreshCw,
            contentDescription = "刷新服务状态与发现",
            enabled = !refreshing,
            onClick = onRefresh,
        )
    }
}

/**
 * High-impact cinematic hero card with backdrop art & quick action
 */
@Composable
internal fun HeroGalleryCarousel(
    items: List<DiscoveryItem>,
    onSelect: (DiscoveryItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    var currentIndex by remember { mutableIntStateOf(0) }
    val safeIndex = currentIndex.coerceIn(0, (items.size - 1).coerceAtLeast(0))
    val currentItem = items.getOrNull(safeIndex) ?: return

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 200.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(MediaHubColors.CardBackground)
                .clickable { onSelect(currentItem) },
        ) {
            RemotePoster(
                url = currentItem.posterUrl,
                contentDescription = currentItem.title,
                modifier = Modifier.matchParentSize(),
            )

            // Deep cinematic dark gradient overlay
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                MediaHubColors.Canvas.copy(alpha = 0.85f),
                                MediaHubColors.Canvas.copy(alpha = 0.96f),
                            ),
                            startY = 40f,
                        ),
                    ),
            )

            // Content Overlay
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 200.dp)
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                MediaHubBadge(
                    text = if (currentItem.mediaType == "movie") "电影" else "剧集",
                    variant = BadgeVariant.Neutral,
                )

                Column(modifier = Modifier.fillMaxWidth()) {
                    MediaHubText(
                        text = currentItem.title,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MediaHubColors.TextStrong,
                        maxLines = 2,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    )
                    MediaHubText(
                        text = listOfNotNull(
                            currentItem.year.takeIf { it > 0 }?.toString(),
                            if (currentItem.mediaType == "movie") "电影" else "剧集",
                        ).joinToString(" · "),
                        fontSize = 12.sp,
                        color = MediaHubColors.TextSecondary,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
        }

        // Carousel Paging Indicator Dots
        if (items.size > 1) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items.indices.forEach { index ->
                    val isSelected = index == safeIndex
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clickable { currentIndex = index },
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .height(4.dp)
                                .width(if (isSelected) 18.dp else 6.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(if (isSelected) MediaHubColors.Accent else MediaHubColors.BorderStrong),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Filter pills for discovering specific media types
 */
@Composable
internal fun GenreFilterChips(
    genres: List<DiscoveryGenre>,
    selectedGenreId: Int?,
    onGenreSelected: (DiscoveryGenre?) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "genre-all") {
            MediaHubFilterChip(
                label = "全部类型",
                selected = selectedGenreId == null,
                onClick = { onGenreSelected(null) },
            )
        }
        items(genres.take(16), key = { it.id }) { genre ->
            MediaHubFilterChip(
                label = genre.name,
                selected = selectedGenreId == genre.id,
                onClick = {
                    if (selectedGenreId == genre.id) onGenreSelected(null)
                    else onGenreSelected(genre)
                },
            )
        }
    }
}

@Composable
internal fun CategoryTabs(
    selectedCategory: String,
    onCategorySelected: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    MediaHubTabRow(
        options = listOf(
            "all" to "全部",
            "recommended" to "推荐",
            "movie" to "电影",
            "series" to "剧集",
        ),
        selected = selectedCategory,
        onSelected = onCategorySelected,
        modifier = modifier,
    )
}

/**
 * Horizontal gallery section with squircle poster cards
 */
@Composable
internal fun DiscoveryGallerySection(
    title: String,
    subtitle: String = "",
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    items: List<DiscoveryItem>,
    onSelect: (DiscoveryItem) -> Unit,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    actionEnabled: Boolean = true,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    MediaHubIcon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MediaHubColors.Accent,
                        modifier = Modifier.size(16.dp),
                    )
                    MediaHubText(
                        text = title,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MediaHubColors.TextStrong,
                    )
                }
                if (subtitle.isNotBlank()) {
                    MediaHubText(
                        text = subtitle,
                        modifier = Modifier.padding(top = 2.dp),
                        fontSize = 12.sp,
                        color = MediaHubColors.TextMuted,
                    )
                }
            }
            if (actionLabel != null && onAction != null) {
                Row(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clickable(enabled = actionEnabled, onClick = onAction)
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    MediaHubIcon(
                        imageVector = Lucide.RefreshCw,
                        contentDescription = null,
                        tint = if (actionEnabled) MediaHubColors.Accent else MediaHubColors.TextMuted,
                        modifier = Modifier.size(15.dp),
                    )
                    MediaHubText(
                        text = actionLabel,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (actionEnabled) MediaHubColors.Accent else MediaHubColors.TextMuted,
                    )
                }
            }
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(horizontal = 16.dp),
        ) {
            items(items, key = { "${it.mediaType}-${it.tmdbId}" }) { item ->
                DiscoveryItemCard(item = item, onClick = { onSelect(item) })
            }
        }
    }
}

/**
 * Poster card with 2:3 aspect ratio, elevation, and overlay tags
 */
@Composable
internal fun DiscoveryItemCard(
    item: DiscoveryItem,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .width(136.dp)
            .clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(MediaHubShapes.Poster)
                .background(MediaHubColors.CardBackground)
                .border(1.dp, MediaHubColors.BorderSubtle, MediaHubShapes.Poster),
        ) {
            RemotePoster(
                url = item.posterUrl,
                contentDescription = item.title,
                modifier = Modifier.fillMaxSize(),
            )
        }

        MediaHubText(
            text = item.title,
            modifier = Modifier.padding(top = 7.dp, start = 2.dp, end = 2.dp),
            color = MediaHubColors.TextStrong,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
        )

        MediaHubText(
            text = listOfNotNull(
                item.year.takeIf { it > 0 }?.toString(),
                if (item.mediaType == "movie") "电影" else "剧集",
            ).joinToString(" · "),
            modifier = Modifier.padding(top = 2.dp, start = 2.dp, end = 2.dp),
            color = MediaHubColors.TextMuted,
            fontSize = 12.sp,
            maxLines = 1,
        )
    }
}

/**
 * Sleek pulsing shimmer skeleton while discovery data loads
 */
@Composable
internal fun DiscoverySkeletonScreen(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Hero Skeleton
        MediaHubShimmerBox(
            modifier = Modifier
                .fillMaxWidth()
                .height(185.dp),
            shape = RoundedCornerShape(14.dp),
        )

        // Chips Skeleton
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            repeat(4) {
                MediaHubShimmerBox(
                    modifier = Modifier
                        .width(78.dp)
                        .height(32.dp),
                    shape = RoundedCornerShape(16.dp),
                )
            }
        }

        // Section Posters Skeleton
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            MediaHubShimmerBox(
                modifier = Modifier
                    .width(120.dp)
                    .height(18.dp),
                shape = RoundedCornerShape(4.dp),
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                repeat(3) {
                    MediaHubShimmerBox(
                        modifier = Modifier
                            .width(136.dp)
                            .aspectRatio(2f / 3f),
                        shape = RoundedCornerShape(10.dp),
                    )
                }
            }
        }
    }
}


@Composable
internal fun ShareImportCard(
    importing: Boolean,
    message: String?,
    onImport: (String, String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    var url by remember { mutableStateOf("") }
    var receiveCode by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }

    val isExpanded = expanded || importing || !message.isNullOrBlank()

    MediaHubCard(modifier = modifier, insideMargin = PaddingValues(0.dp), elevated = false) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    MediaHubSmallTitle(text = "导入视频")
                    MediaHubText(
                        text = "贴 115 分享、磁力或视频直链",
                        color = MediaHubColors.TextMuted,
                        fontSize = 12.sp,
                    )
                }
                MediaHubIcon(
                    imageVector = if (isExpanded) Lucide.ChevronUp else Lucide.ChevronDown,
                    contentDescription = if (isExpanded) "收起" else "展开",
                    tint = MediaHubColors.TextMuted,
                    modifier = Modifier.size(18.dp),
                )
            }
            if (isExpanded) {
                MediaHubListDivider()
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    MediaHubText(
                        text = "115 离线拉到成人库，文件不经过 Media Hub。",
                        color = MediaHubColors.TextMuted,
                        fontSize = 12.sp,
                    )
                    MediaHubTextField(value = url, onValueChange = { url = it }, placeholder = "115 分享、磁力或视频直链")
                    MediaHubTextField(value = receiveCode, onValueChange = { receiveCode = it.take(8) }, placeholder = "提取码，可选")
                    MediaHubTextField(value = title, onValueChange = { title = it }, placeholder = "番号或标题，可选")
                    MediaHubButton(
                        label = if (importing) "正在导入" else "导入成人库",
                        enabled = !importing && canSubmitShareImport(url, receiveCode),
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { onImport(url, receiveCode, title) },
                    )
                    if (!message.isNullOrBlank()) {
                        MediaHubText(text = message, color = MediaHubColors.TextMuted, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}
