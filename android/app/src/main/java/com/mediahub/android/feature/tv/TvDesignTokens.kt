package com.mediahub.android.feature.tv

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * 10-foot 电视/投影仪模式视觉令牌：
 * - 深石墨暗色画布，适配客厅低光环境与投影仪对比度；
 * - 获焦描边主色采用 #8AB4FF，缩放比例 1.08x；
 * - 标题字号 >= 28sp，正文/按钮 >= 18sp，安全边距 48dp。
 */
internal object TvColors {
    val Canvas = Color(0xFF0A0D12)
    val Surface = Color(0xFF151C24)
    val SurfaceElevated = Color(0xFF1E2733)
    val SurfaceFocused = Color(0xFF233042)
    val InputBackground = Color(0xFF1A222C)

    val FocusBorder = Color(0xFF8AB4FF)
    val FocusGlow = Color(0x388AB4FF)
    val PrimaryAction = Color(0xFF8AB4FF)
    val OnPrimaryAction = Color(0xFF071526)

    val Accent = Color(0xFF34D399)
    val Danger = Color(0xFFF87171)
    val DangerContainer = Color(0x33F87171)

    val TextPrimary = Color(0xFFF8FAFC)
    val TextSecondary = Color(0xFFCBD5E1)
    val TextMuted = Color(0xFF94A3B8)

    val BorderSubtle = Color(0x26FFFFFF)
    val BorderMuted = Color(0x40FFFFFF)
    val Scrim = Color(0xCC06080C)
}

internal object TvSpacing {
    val SafeHorizontal = 48.dp
    val SafeVertical = 24.dp
    val RowGap = 22.dp
    val CardGap = 18.dp
    val CardWidth = 140.dp
    val FocusBorderWidth = 3.dp
    const val FocusScale = 1.08f
}

internal object TvTypography {
    val HeroTitle = 32.sp
    val PageTitle = 28.sp
    val SectionTitle = 28.sp
    val Body = 18.sp
    val Button = 18.sp
    val CardTitle = 18.sp
    val Meta = 18.sp
}

internal object TvShapes {
    val Card = RoundedCornerShape(14.dp)
    val Button = RoundedCornerShape(12.dp)
    val Pill = RoundedCornerShape(50)
    val Input = RoundedCornerShape(12.dp)
    val Dialog = RoundedCornerShape(18.dp)
}
