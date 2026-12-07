package dev.hectorolisan.aiusage.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import app_ai_usage.shared.generated.resources.Res
import app_ai_usage.shared.generated.resources.geist_medium
import app_ai_usage.shared.generated.resources.geist_mono_medium
import app_ai_usage.shared.generated.resources.geist_mono_regular
import app_ai_usage.shared.generated.resources.geist_pixel
import app_ai_usage.shared.generated.resources.geist_regular
import app_ai_usage.shared.generated.resources.geist_semibold
import org.jetbrains.compose.resources.Font

/** Tokens with shadcn names, same values as clock-web. */
@Immutable
data class AppColors(
    val background: Color,
    val foreground: Color,
    val card: Color,
    val muted: Color,
    val mutedForeground: Color,
    val border: Color,
    val primary: Color,
    val primaryForeground: Color,
    val brand: Color,
    val destructive: Color,
    val success: Color,
    val warning: Color,
)

fun appColors(
    accent: Accent,
    dark: Boolean,
): AppColors =
    if (dark) {
        AppColors(
            background = Color(0xFF000000),
            foreground = Color(0xFFEDEDEF),
            card = Color(0xFF0A0A0A),
            muted = Color(0xFF111111),
            mutedForeground = Color(0xFF8A8A97),
            border = Color(0xFF222222),
            primary = accent.primary,
            primaryForeground = Color.White,
            // primary is too dark on black: text uses the light tone
            brand = accent.brandDark,
            destructive = Color(0xFFFF6467),
            success = Color(0xFF05DF72),
            warning = Color(0xFFFFB900),
        )
    } else {
        AppColors(
            background = Color.White,
            foreground = Color(0xFF18181B),
            card = Color.White,
            muted = Color(0xFFF4F4F5),
            mutedForeground = Color(0xFF6B6B74),
            border = Color(0xFFE4E4E7),
            primary = accent.primary,
            primaryForeground = Color.White,
            brand = accent.primary,
            destructive = Color(0xFFE7000B),
            success = Color(0xFF00A63E),
            warning = Color(0xFFE17100),
        )
    }

val LocalAppColors = staticCompositionLocalOf { appColors(Accent.Default, dark = false) }
val LocalMonoFamily = staticCompositionLocalOf<FontFamily> { FontFamily.Monospace }
val LocalPixelFamily = staticCompositionLocalOf<FontFamily> { FontFamily.Monospace }

object AppTheme {
    val colors: AppColors @Composable get() = LocalAppColors.current
    val mono: FontFamily @Composable get() = LocalMonoFamily.current
    val pixel: FontFamily @Composable get() = LocalPixelFamily.current
}

@Composable
fun AiUsageTheme(
    accent: Accent,
    dark: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colors = appColors(accent, dark)
    val sans =
        FontFamily(
            Font(Res.font.geist_regular, FontWeight.Normal),
            Font(Res.font.geist_medium, FontWeight.Medium),
            Font(Res.font.geist_semibold, FontWeight.SemiBold),
        )
    val mono =
        FontFamily(
            Font(Res.font.geist_mono_regular, FontWeight.Normal),
            Font(Res.font.geist_mono_medium, FontWeight.Medium),
        )
    val pixel = FontFamily(Font(Res.font.geist_pixel))
    val base = TextStyle(fontFamily = sans)
    val typography =
        Typography(
            headlineLarge = base.copy(fontFamily = pixel, fontSize = 32.sp),
            headlineMedium = base.copy(fontFamily = pixel, fontSize = 24.sp),
            titleLarge = base.copy(fontFamily = pixel, fontSize = 20.sp),
            titleMedium = base.copy(fontWeight = FontWeight.SemiBold, fontSize = 16.sp),
            titleSmall = base.copy(fontWeight = FontWeight.Medium, fontSize = 14.sp),
            bodyLarge = base.copy(fontSize = 16.sp),
            bodyMedium = base.copy(fontSize = 14.sp),
            bodySmall = base.copy(fontSize = 12.sp),
            labelLarge = base.copy(fontWeight = FontWeight.Medium, fontSize = 14.sp),
            labelMedium = base.copy(fontFamily = mono, fontSize = 12.sp),
            labelSmall = base.copy(fontFamily = mono, fontSize = 11.sp),
        )
    val scheme =
        (if (dark) darkColorScheme() else lightColorScheme()).copy(
            primary = colors.primary,
            onPrimary = colors.primaryForeground,
            background = colors.background,
            onBackground = colors.foreground,
            surface = colors.background,
            onSurface = colors.foreground,
            surfaceVariant = colors.muted,
            onSurfaceVariant = colors.mutedForeground,
            surfaceContainer = colors.card,
            surfaceContainerHigh = colors.muted,
            outline = colors.border,
            outlineVariant = colors.border,
            error = colors.destructive,
        )
    CompositionLocalProvider(
        LocalAppColors provides colors,
        LocalMonoFamily provides mono,
        LocalPixelFamily provides pixel,
    ) {
        MaterialTheme(colorScheme = scheme, typography = typography, content = content)
    }
}
