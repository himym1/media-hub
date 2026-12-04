package com.mediahub.android.feature.tv

/**
 * 电视端首页海报墙聚焦锚点，用于从详情页返回时恢复到原卡片焦点。
 */
internal data class TvFocusAnchor(
    val rowId: String,
    val itemId: String,
)

/**
 * 用于焦点解析的行摘要，脱离 UI 与网络实体以方便纯单元测试。
 */
internal data class TvFocusRowSummary(
    val rowId: String,
    val itemIds: List<String>,
)

/**
 * 电视端页面路由（只包含观看相关页面）。
 */
internal sealed interface TvDestination {
    data object Home : TvDestination
    data class Detail(val itemId: String, val fallbackTitle: String) : TvDestination
    data object Settings : TvDestination
}

/**
 * 电视端导航与焦点状态。
 */
internal data class TvNavigationState(
    val destination: TvDestination = TvDestination.Home,
    val lastHomeFocus: TvFocusAnchor? = null,
    val exitConfirmVisible: Boolean = false,
)

/**
 * 返回键产生的外部副作用。
 */
internal enum class TvBackEffect {
    None,
    ExitApp,
}

/**
 * 电视端导航状态机，处理页面切换、焦点记忆与返回键策略：
 * - 详情页返回 -> 回到首页并保留 lastHomeFocus；
 * - 设置页返回 -> 回到首页并保留 lastHomeFocus；
 * - 首页按返回 -> 弹出退出确认弹窗，防止误按遥控器直接退出；确认后退出应用。
 */
internal object TvNavigationReducer {
    fun recordHomeFocus(state: TvNavigationState, anchor: TvFocusAnchor): TvNavigationState =
        state.copy(lastHomeFocus = anchor)

    fun openDetail(
        state: TvNavigationState,
        rowId: String,
        itemId: String,
        title: String,
    ): TvNavigationState = state.copy(
        destination = TvDestination.Detail(itemId = itemId, fallbackTitle = title),
        lastHomeFocus = TvFocusAnchor(rowId = rowId, itemId = itemId),
        exitConfirmVisible = false,
    )

    fun openSettings(state: TvNavigationState): TvNavigationState = state.copy(
        destination = TvDestination.Settings,
        exitConfirmVisible = false,
    )

    fun openHome(state: TvNavigationState): TvNavigationState = state.copy(
        destination = TvDestination.Home,
        exitConfirmVisible = false,
    )

    fun dismissExitConfirm(state: TvNavigationState): TvNavigationState = state.copy(
        exitConfirmVisible = false,
    )

    fun confirmExit(state: TvNavigationState): Pair<TvNavigationState, TvBackEffect> =
        state.copy(exitConfirmVisible = false) to TvBackEffect.ExitApp

    fun handleBack(state: TvNavigationState): Pair<TvNavigationState, TvBackEffect> = when (state.destination) {
        is TvDestination.Detail -> state.copy(
            destination = TvDestination.Home,
            exitConfirmVisible = false,
        ) to TvBackEffect.None

        TvDestination.Settings -> state.copy(
            destination = TvDestination.Home,
            exitConfirmVisible = false,
        ) to TvBackEffect.None

        TvDestination.Home -> if (state.exitConfirmVisible) {
            state.copy(exitConfirmVisible = false) to TvBackEffect.None
        } else {
            state.copy(exitConfirmVisible = true) to TvBackEffect.None
        }
    }

    /**
     * 解析首页应落焦的卡片：
     * 优先恢复上次离开前记住的卡片；若该卡片已不存在或为首次进入，则落到第一行第一张。
     */
    fun resolveHomeFocusTarget(
        rows: List<TvFocusRowSummary>,
        lastHomeFocus: TvFocusAnchor?,
    ): TvFocusAnchor? {
        if (lastHomeFocus != null) {
            val stillExists = rows.any { row ->
                row.rowId == lastHomeFocus.rowId && lastHomeFocus.itemId in row.itemIds
            }
            if (stillExists) return lastHomeFocus
        }
        val firstNonEmpty = rows.firstOrNull { it.itemIds.isNotEmpty() } ?: return null
        return TvFocusAnchor(rowId = firstNonEmpty.rowId, itemId = firstNonEmpty.itemIds.first())
    }
}
