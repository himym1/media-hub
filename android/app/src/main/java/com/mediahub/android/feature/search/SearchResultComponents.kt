package com.mediahub.android.feature.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composables.icons.lucide.BellPlus
import com.composables.icons.lucide.Lucide
import com.mediahub.android.core.designsystem.BadgeVariant
import com.mediahub.android.core.designsystem.MediaHubBadge
import com.mediahub.android.core.designsystem.MediaHubButton
import com.mediahub.android.core.designsystem.MediaHubCard
import com.mediahub.android.core.designsystem.MediaHubColors
import com.mediahub.android.core.designsystem.MediaHubFilterChip
import com.mediahub.android.core.designsystem.MediaHubPreferenceRow
import com.mediahub.android.core.designsystem.MediaHubSecondaryButton
import com.mediahub.android.core.designsystem.MediaHubSmallTitle
import com.mediahub.android.core.designsystem.MediaHubText
import com.mediahub.android.core.image.RemotePoster
import com.mediahub.android.core.network.DiscoveryItem
import com.mediahub.android.core.network.SearchCandidate
import com.mediahub.android.core.network.SearchIdentity
import java.util.Locale

@Composable
internal fun SearchCandidateDetail(
    uiState: SearchUiState,
    candidate: SearchCandidate,
    onTransfer: (String) -> Unit,
    onSubscribe: (String) -> Unit,
    onRecommendationSelected: (DiscoveryItem) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .testTag("search-detail-pane"),
    ) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(top = 8.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                MediaHubText(text = candidateDisplayTitle(candidate), fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                MediaHubText(
                    text = buildString {
                        append(pipelineLabel(candidate))
                        append(" · ")
                        append(if (candidate.mediaType == "movie") "电影" else "剧集")
                        if (candidate.year > 0) append(" · ").append(candidate.year)
                        append(" · ").append(candidate.provider ?: candidate.source)
                    },
                    modifier = Modifier.padding(top = 4.dp),
                    color = MediaHubColors.TextMuted,
                    fontSize = 13.sp,
                )
                val identity = uiState.titleIdentity
                val rating = candidate.rating ?: identity?.rating
                val overview = candidate.overview ?: identity?.overview
                if (rating != null) {
                    MediaHubText(
                        text = "TMDB ${String.format(Locale.ROOT, "%.1f", rating)}",
                        modifier = Modifier.padding(top = 8.dp),
                        color = MediaHubColors.Accent,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                if (!overview.isNullOrBlank()) {
                    MediaHubText(
                        text = overview,
                        modifier = Modifier.padding(top = 8.dp),
                        color = MediaHubColors.TextSecondary,
                        fontSize = 13.sp,
                    )
                }
                MediaHubText(
                    text = buildString {
                        append(candidate.release.resolution)
                        append(" · ")
                        append(candidate.release.videoCodec)
                        candidate.release.dynamicRange?.let { append(" · ").append(it) }
                        candidate.release.audio?.let { append(" · ").append(it) }
                        append(" · ")
                        append(formatBytes(candidate.release.sizeBytes))
                    },
                    modifier = Modifier.padding(top = 8.dp),
                    color = MediaHubColors.TextSecondary,
                    fontSize = 13.sp,
                )
                if (candidate.transferState.isNotEmpty() && candidate.transferState != "unknown") {
                    val (label, variant) = transferBadge(candidate.transferState)
                    MediaHubBadge(text = label, variant = variant, modifier = Modifier.padding(top = 8.dp))
                }
            }
            uiState.transferMessage?.let { message ->
                item { StatusMessage(message, transferMessageColor(message)) }
            }
            if (uiState.recommendations.isNotEmpty()) {
                item { MediaHubSmallTitle(text = "相似内容") }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(uiState.recommendations, key = { "${it.mediaType}-${it.tmdbId}" }) { item ->
                            DiscoveryItemCard(item = item, onClick = { onRecommendationSelected(item) })
                        }
                    }
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            MediaHubSecondaryButton(
                label = "订阅",
                icon = Lucide.BellPlus,
                enabled = candidate.tmdbId != null && candidate.transferState != "identity_required",
                modifier = Modifier.weight(0.35f),
                onClick = { onSubscribe(candidate.id) },
            )
            MediaHubButton(
                label = transferActionLabel(candidate, uiState.transferringCandidateId == candidate.id),
                enabled = candidate.transferToken != null && uiState.transferringCandidateId == null,
                modifier = Modifier.weight(0.65f),
                onClick = { onTransfer(candidate.id) },
            )
        }
    }
}

@Composable
internal fun StatusMessage(message: String, color: Color) {
    MediaHubText(
        text = message,
        modifier = Modifier
            .padding(top = 10.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        color = color,
        fontSize = 12.sp,
    )
}

@Composable
internal fun SearchIdentityCard(identity: SearchIdentity?) {
    if (identity == null) return
    MediaHubCard {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            RemotePoster(
                url = identity.posterUrl,
                contentDescription = "${identity.title} 海报",
                modifier = Modifier
                    .width(72.dp)
                    .aspectRatio(2f / 3f)
                    .clip(RoundedCornerShape(8.dp)),
            )
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                MediaHubText(text = identity.title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                MediaHubText(
                    text = buildString {
                        if (identity.year > 0) append(identity.year).append(" · ")
                        append(if (identity.mediaType == "series") "剧集" else "电影")
                        identity.rating?.let { append(" · ").append(String.format(Locale.ROOT, "%.1f", it)) }
                    },
                    color = MediaHubColors.TextMuted,
                    fontSize = 12.sp,
                )
                identity.overview?.takeIf { it.isNotBlank() }?.let {
                    MediaHubText(text = it, color = MediaHubColors.TextSecondary, fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
internal fun PipelineFilterChips(
    selected: String,
    transferCount: Int,
    downloadCount: Int,
    total: Int,
    onSelected: (String) -> Unit,
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            MediaHubFilterChip(label = "全部 $total", selected = selected == "all", onClick = { onSelected("all") })
        }
        item {
            MediaHubFilterChip(label = "115 转存 $transferCount", selected = selected == "transfer", onClick = { onSelected("transfer") })
        }
        item {
            MediaHubFilterChip(label = "PT 下载 $downloadCount", selected = selected == "download", onClick = { onSelected("download") })
        }
    }
}

@Composable
internal fun ReleaseRow(
    candidate: SearchCandidate,
    selected: Boolean,
    onClick: () -> Unit,
    fallbackPoster: String? = null,
) {
    val facts = buildString {
        append(candidate.release.resolution)
        append(" · ")
        append(candidate.release.videoCodec)
        candidate.release.dynamicRange?.let { append(" · ").append(it) }
        candidate.release.audio?.let { append(" · ").append(it) }
        append(" · ")
        append(formatBytes(candidate.release.sizeBytes))
    }
    val transferBadge = if (candidate.transferState.isNotEmpty() && candidate.transferState != "unknown") {
        transferBadge(candidate.transferState)
    } else {
        null
    }
    val poster = candidate.posterUrl ?: fallbackPoster
    MediaHubPreferenceRow(
        title = candidateDisplayTitle(candidate),
        summary = facts,
        selected = selected,
        role = Role.RadioButton,
        onClick = onClick,
        start = {
            RemotePoster(
                url = poster,
                contentDescription = "${candidate.title} 海报",
                modifier = Modifier
                    .width(40.dp)
                    .aspectRatio(2f / 3f)
                    .clip(RoundedCornerShape(6.dp)),
            )
        },
        end = {
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                MediaHubBadge(
                    text = pipelineLabel(candidate),
                    variant = if (isDownloadable(candidate)) BadgeVariant.Warning else BadgeVariant.Primary,
                )
                MediaHubBadge(
                    text = candidate.provider ?: candidate.source,
                    variant = BadgeVariant.Source,
                )
                transferBadge?.let { (label, variant) ->
                    MediaHubBadge(text = label, variant = variant)
                }
            }
        },
    )
}

internal fun integrationDescription(key: String): String = when (key.lowercase()) {
    "115" -> "云盘授权与直链"
    "emby" -> "媒体库与播放"
    "strm" -> "STRM 写入"
    "tmdb" -> "影视信息与推荐"
    "wecom" -> "任务通知"
    else -> "外部服务"
}

internal fun statusLabel(status: String): String = when (status) {
    "healthy" -> "正常"
    "unconfigured" -> "未配置"
    "unauthorized" -> "鉴权失效"
    "degraded" -> "异常"
    else -> "不可用"
}

internal fun formatBytes(size: Long): String {
    if (size <= 0) return "大小未知"
    val units = listOf("B", "KB", "MB", "GB", "TB")
    var value = size.toDouble()
    var unit = 0
    while (value >= 1024 && unit < units.lastIndex) {
        value /= 1024
        unit += 1
    }
    return String.format(Locale.ROOT, if (unit == 0) "%.0f %s" else "%.1f %s", value, units[unit])
}

internal fun candidateDisplayTitle(candidate: SearchCandidate): String {
    if (candidate.season <= 0) return candidate.title
    if (candidate.episodeStart <= 0) return "${candidate.title} · S${candidate.season}"
    val episodes = if (candidate.episodeStart == candidate.episodeEnd) {
        candidate.episodeStart.toString()
    } else {
        "${candidate.episodeStart}-${candidate.episodeEnd}"
    }
    return "${candidate.title} · S${candidate.season}E$episodes"
}

internal fun transferActionLabel(candidate: SearchCandidate, creating: Boolean): String = when {
    creating -> "正在创建…"
    candidate.transferState == "identity_required" -> "身份待确认"
    candidate.transferToken == null -> "工作流不可用"
    isDownloadable(candidate) -> "开始下载"
    else -> "开始转存"
}

internal fun transferBadge(state: String): Pair<String, BadgeVariant> = when (state) {
    "available" -> "可转存" to BadgeVariant.Success
    "downloadable" -> "可下载" to BadgeVariant.Success
    "transferring" -> "转存中" to BadgeVariant.Primary
    "downloading" -> "下载中" to BadgeVariant.Primary
    "transferred" -> "已转存" to BadgeVariant.Success
    "identity_required" -> "身份待确认" to BadgeVariant.Warning
    else -> state to BadgeVariant.Neutral
}



internal fun transferMessageColor(message: String) =
    if (message.contains("失败") || message.contains("不能") || message.contains("无法")) {
        MediaHubColors.Error
    } else {
        MediaHubColors.Success
    }
