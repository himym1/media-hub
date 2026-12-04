package com.mediahub.android.feature.tv

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * 10-foot 电视/投影仪模式视觉令牌（与 docs/design/tokens.json 中性石墨 + 全端薄荷绿体系保持一致）：
 * - 中性纯石墨暗色画布，适配客厅低光环境与投影仪对比度，不抢海报色彩；
 * - 获焦描边采用高亮度薄荷绿 #6EE7B7，主操作采用品牌薄荷绿 #34D399，缩放比例 1.08x；
 * - 标题字号 >= 28sp，正文/按钮 >= 18sp，安全边距 48dp。
 */
internal object TvColors {
    val Canvas = Color(0xFF0B0D10)
    val Surface = Color(0xFF12151A)
    val SurfaceElevated = Color(0xFF181C22)
    val SurfaceFocused = Color(0xFF152E25)
    val InputBackground = Color(0xFF20252D)

    val FocusBorder = Color(0xFF6EE7B7)
    val FocusGlow = Color(0x476EE7B7)
    val PrimaryAction = Color(0xFF34D399)
    val OnPrimaryAction = Color(0xFF042F21)

    val Accent = Color(0xFF34D399)
    val Danger = Color(0xFFF87171)
    val DangerContainer = Color(0x29F87171)

    val TextPrimary = Color(0xFFF4F6F8)
    val TextSecondary = Color(0xFFC5CCD6)
    val TextMuted = Color(0xFF96A0AE)

    val BorderSubtle = Color(0x12FFFFFF)
    val BorderMuted = Color(0xFF262C36)
    val Scrim = Color(0xCC07080A)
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
    val Card = RoundedCornerShape(10.dp)
    val Button = RoundedCornerShape(10.dp)
    val Pill = RoundedCornerShape(50)
    val Input = RoundedCornerShape(10.dp)
    val Dialog = RoundedCornerShape(18.dp)
}
