package com.tosssms.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.tosssms.app.data.model.ThemeMode

/**
 * Design 4: Bento Grid Pro Utility Dashboard 컬러 시스템.
 */
object BentoColors {
    val SandBackground = Color(0xFFF7F5F0)
    val CardWhite = Color(0xFFFFFFFF)
    val WarmStone = Color(0xFFEDE9DF)
    val HairlineBorder = Color(0xFFE5E0D5)
    val Charcoal = Color(0xFF1C1917)
    val CharcoalSecondary = Color(0xFF2B2724)
    val CharcoalBorder = Color(0xFF3D3733)
    val MutedText = Color(0xFF6B655E)

    val ActiveEmerald = Color(0xFF22C55E)
    val ActivePillBg = Color(0xFF143524)
    val ActivePillText = Color(0xFF4ADE80)
    val PausedPillBg = Color(0xFF3A2D18)
    val PausedPillText = Color(0xFFFBBF24)

    val SuccessTileBg = Color(0xFFE3F2E7)
    val SuccessTileBorder = Color(0xFFC5E3CD)
    val SuccessAccent = Color(0xFF146C3B)

    val FailedTileBg = Color(0xFFFBE6E0)
    val FailedTileBorder = Color(0xFFF2C8BC)
    val FailedAccent = Color(0xFFC93B1E)

    val RulesTileBg = Color(0xFFFDF2C5)
    val RulesTileBorder = Color(0xFFEDE0A0)
    val RulesAccent = Color(0xFF1C1917)
}

private val BentoLightColors = lightColorScheme(
    primary = BentoColors.Charcoal,
    onPrimary = Color.White,
    primaryContainer = BentoColors.WarmStone,
    onPrimaryContainer = BentoColors.Charcoal,
    secondary = BentoColors.SuccessAccent,
    onSecondary = Color.White,
    secondaryContainer = BentoColors.SuccessTileBg,
    onSecondaryContainer = BentoColors.SuccessAccent,
    tertiary = Color(0xFFB45309),
    tertiaryContainer = BentoColors.RulesTileBg,
    onTertiaryContainer = BentoColors.Charcoal,
    error = BentoColors.FailedAccent,
    onError = Color.White,
    errorContainer = BentoColors.FailedTileBg,
    onErrorContainer = Color(0xFF5F1A1A),
    background = BentoColors.SandBackground,
    onBackground = BentoColors.Charcoal,
    surface = BentoColors.CardWhite,
    onSurface = BentoColors.Charcoal,
    surfaceVariant = BentoColors.WarmStone,
    onSurfaceVariant = BentoColors.MutedText,
    outline = BentoColors.HairlineBorder,
    outlineVariant = BentoColors.HairlineBorder
)

private val BentoDarkColors = darkColorScheme(
    primary = Color(0xFFF5F2EB),
    onPrimary = Color(0xFF1C1917),
    primaryContainer = Color(0xFF2B2724),
    onPrimaryContainer = Color(0xFFF5F2EB),
    secondary = Color(0xFF4ADE80),
    onSecondary = Color(0xFF062E17),
    secondaryContainer = Color(0xFF143524),
    onSecondaryContainer = Color(0xFFA7F3D0),
    tertiary = Color(0xFFFBBF24),
    tertiaryContainer = Color(0xFF3B3016),
    onTertiaryContainer = Color(0xFFFDE68A),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF4C1D18),
    onErrorContainer = Color(0xFFFECACA),
    background = Color(0xFF12110F),
    onBackground = Color(0xFFF5F2EB),
    surface = Color(0xFF1C1917),
    onSurface = Color(0xFFF5F2EB),
    surfaceVariant = Color(0xFF292522),
    onSurfaceVariant = Color(0xFFA8A29E),
    outline = Color(0xFF38332E),
    outlineVariant = Color(0xFF2E2A26)
)

object StatusColors {
    val Success = BentoColors.SuccessAccent
    val SuccessContainer = BentoColors.SuccessTileBg
    val Failed = BentoColors.FailedAccent
    val FailedContainer = BentoColors.FailedTileBg
    val Pending = Color(0xFFB45309)
    val PendingContainer = BentoColors.RulesTileBg
}

@Composable
fun resolveIsDarkTheme(themeMode: ThemeMode): Boolean {
    return when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
}

@Composable
fun TossSmsTheme(
    themeMode: ThemeMode = ThemeMode.LIGHT,
    content: @Composable () -> Unit
) {
    val darkTheme = resolveIsDarkTheme(themeMode)
    val colorScheme = if (darkTheme) BentoDarkColors else BentoLightColors

    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}
