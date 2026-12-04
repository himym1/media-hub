package com.mediahub.android.core.designsystem

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * 全端统一视觉令牌（中性石墨暗色 + 薄荷绿主色体系），与 docs/design/tokens.json 保持一致。
 */
object MediaHubColors {
    val CanvasSunken = Color(0xFF07080A)
    val Canvas = Color(0xFF0B0D10)
    val SurfacePanel = Color(0xFF12151A)
    val Surface = Color(0xFF181C22)
    val SurfaceHigh = Color(0xFF20252D)
    val SurfaceHighest = Color(0xFF282E38)
    val SurfaceInput = Color(0xFF20252D)
    val SurfaceSelected = Color(0xFF152E25)
    val CardBackground = Color(0xFF181C22)

    val Accent = Color(0xFF34D399)
    val AccentGlow = Color(0xFF6EE7B7)
    val AccentLight = Color(0x2434D399)
    val AccentBorder = Color(0x5234D399)
    val FocusRing = Color(0xFF6EE7B7)
    val FocusGlow = Color(0x476EE7B7)
    val OnAccent = Color(0xFF042F21)

    val TextStrong = Color(0xFFF4F6F8)
    val TextPrimary = Color(0xFFF4F6F8)
    val TextSecondary = Color(0xFFC5CCD6)
    val TextMuted = Color(0xFF96A0AE)
    val TextFaint = Color(0xFF67707D)

    val Source = Color(0xFF60A5FA)
    val SourceContainer = Color(0x2960A5FA)
    val Success = Color(0xFF34D399)
    val SuccessContainer = Color(0x2934D399)
    val Error = Color(0xFFF87171)
    val ErrorContainer = Color(0x29F87171)
    val Warning = Color(0xFFFBBF24)
    val WarningContainer = Color(0x29FBBF24)
    val NeutralContainer = Color(0x14FFFFFF)

    val Border = Color(0xFF262C36)
    val BorderSubtle = Color(0x12FFFFFF)
    val BorderStrong = Color(0xFF3A4250)
    val GlassBackground = Color(0xCC181C22)
    val GlassBorder = Color(0x24FFFFFF)
    val GlassDark = Color(0xCC0B0D10)
    val PosterOverlay = Color(0x9907080A)
}

object MediaHubShapes {
    val Poster = RoundedCornerShape(10.dp)
    val Card = RoundedCornerShape(14.dp)
    val Control = RoundedCornerShape(8.dp)
    val Nav = RoundedCornerShape(14.dp)
    val Chip = RoundedCornerShape(50)
}

internal val MediaHubDarkColorScheme: ColorScheme = darkColorScheme(
    primary = MediaHubColors.Accent,
    onPrimary = MediaHubColors.OnAccent,
    primaryContainer = MediaHubColors.SurfaceSelected,
    onPrimaryContainer = MediaHubColors.AccentGlow,
    secondary = MediaHubColors.Source,
    onSecondary = Color(0xFF0B2545),
    secondaryContainer = MediaHubColors.SurfaceSelected,
    onSecondaryContainer = MediaHubColors.AccentGlow,
    tertiary = MediaHubColors.Success,
    onTertiary = MediaHubColors.OnAccent,
    tertiaryContainer = MediaHubColors.SurfaceSelected,
    onTertiaryContainer = MediaHubColors.AccentGlow,
    error = MediaHubColors.Error,
    onError = Color(0xFF4A0B08),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFEE2E2),
    background = MediaHubColors.Canvas,
    onBackground = MediaHubColors.TextPrimary,
    surface = MediaHubColors.Surface,
    onSurface = MediaHubColors.TextPrimary,
    surfaceVariant = MediaHubColors.SurfaceHigh,
    onSurfaceVariant = MediaHubColors.TextSecondary,
    outline = MediaHubColors.BorderStrong,
    outlineVariant = MediaHubColors.Border,
    surfaceContainerLowest = MediaHubColors.CanvasSunken,
    surfaceContainerLow = MediaHubColors.SurfacePanel,
    surfaceContainer = MediaHubColors.SurfacePanel,
    surfaceContainerHigh = MediaHubColors.SurfaceHigh,
    surfaceContainerHighest = MediaHubColors.SurfaceHighest,
    inverseSurface = MediaHubColors.TextPrimary,
    inverseOnSurface = MediaHubColors.Surface,
    inversePrimary = Color(0xFF059669),
)

internal val MediaHubMaterialShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(14.dp),
    extraLarge = RoundedCornerShape(18.dp),
)

internal val MediaHubTypography = Typography().let { base ->
    base.copy(
        displaySmall = base.displaySmall.copy(fontWeight = FontWeight.SemiBold),
        headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.SemiBold),
        titleLarge = base.titleLarge.copy(fontWeight = FontWeight.SemiBold),
        titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        bodySmall = TextStyle(
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Normal,
            color = MediaHubColors.TextMuted,
        ),
        labelLarge = base.labelLarge.copy(fontWeight = FontWeight.SemiBold),
        labelSmall = TextStyle(
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Medium,
        ),
    )
}

@Composable
fun MediaHubTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MediaHubDarkColorScheme,
        shapes = MediaHubMaterialShapes,
        typography = MediaHubTypography,
        content = content,
    )
}
