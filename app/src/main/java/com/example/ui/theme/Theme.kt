package com.example.ui.theme

import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/**
 * Presentation-layer display preferences for RTL mirroring, Persian digits,
 * Jalali calendar pills, and reduced-motion accessibility.
 */
@Immutable
data class DisplaySettings(
    val isRtl: Boolean = false,
    val usePersianDigits: Boolean = false,
    val useJalaliCalendar: Boolean = false,
    val reduceMotion: Boolean = false
)

val LocalDisplaySettings = compositionLocalOf { DisplaySettings() }

private val PayamYarDarkColorScheme = darkColorScheme(
    primary = PayamYarTokens.Colors.AccentBlue,
    onPrimary = Color.White,
    primaryContainer = PayamYarTokens.Colors.AccentBlueSoft,
    onPrimaryContainer = PayamYarTokens.Colors.TextPrimary,
    secondary = PayamYarTokens.Colors.AccentAmber,
    onSecondary = PayamYarTokens.Colors.BgTop,
    secondaryContainer = DiscountAmberContainer,
    onSecondaryContainer = PayamYarTokens.Colors.AccentAmber,
    tertiary = PayamYarTokens.Colors.AccentTeal,
    onTertiary = PayamYarTokens.Colors.BgTop,
    tertiaryContainer = OtpCyanContainer,
    onTertiaryContainer = PayamYarTokens.Colors.AccentTeal,
    background = PayamYarTokens.Colors.BgTop,
    onBackground = PayamYarTokens.Colors.TextPrimary,
    surface = PayamYarTokens.Colors.SurfaceCard,
    onSurface = PayamYarTokens.Colors.TextPrimary,
    surfaceVariant = PayamYarTokens.Colors.SurfaceElevated,
    onSurfaceVariant = PayamYarTokens.Colors.TextSecondary,
    surfaceContainerLowest = PayamYarTokens.Colors.BgTop,
    surfaceContainerLow = PayamYarTokens.Colors.SurfaceCard,
    surfaceContainer = PayamYarTokens.Colors.SurfaceCardAlt,
    surfaceContainerHigh = PayamYarTokens.Colors.SurfaceElevated,
    surfaceContainerHighest = PayamYarTokens.Colors.SurfacePill,
    outline = PayamYarTokens.Colors.HairlineBorder,
    outlineVariant = PayamYarTokens.Colors.HairlineDivider,
    error = PayamYarTokens.Colors.AccentRose,
    onError = Color.White,
    errorContainer = BankWithdrawalContainer,
    onErrorContainer = PayamYarTokens.Colors.AccentRose
)

private val PayamYarShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(PayamYarTokens.Radii.Card),
    large = RoundedCornerShape(PayamYarTokens.Radii.CardLarge),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun rememberSystemReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }
}

@Composable
fun PayamYarTheme(
    displaySettings: DisplaySettings = DisplaySettings(),
    content: @Composable () -> Unit
) {
    val systemReduceMotion = rememberSystemReducedMotion()
    val effectiveSettings = remember(displaySettings, systemReduceMotion) {
        displaySettings.copy(reduceMotion = displaySettings.reduceMotion || systemReduceMotion)
    }
    val typography = remember(effectiveSettings.isRtl) {
        buildPayamYarTypography(preferPersianFont = effectiveSettings.isRtl)
    }
    val layoutDirection = if (effectiveSettings.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(
        LocalLayoutDirection provides layoutDirection,
        LocalDisplaySettings provides effectiveSettings
    ) {
        MaterialTheme(
            colorScheme = PayamYarDarkColorScheme,
            typography = typography,
            shapes = PayamYarShapes,
            content = content
        )
    }
}

/**
 * OLED-friendly deep navy-to-black vertical gradient backdrop with an ultra-subtle
 * top-corner ambient aurora highlight matching the dark showcase aesthetic.
 */
@Composable
fun MidnightGradientBackdrop(
    modifier: Modifier = Modifier,
    ambientAccent: Color = PayamYarTokens.Colors.AccentBlue,
    showTopGlow: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to PayamYarTokens.Colors.BgTop,
                        0.45f to PayamYarTokens.Colors.BgMid,
                        1.0f to PayamYarTokens.Colors.BgBottom
                    )
                )
            )
            .drawBehind {
                if (showTopGlow) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                ambientAccent.copy(alpha = 0.11f),
                                PayamYarTokens.Colors.AccentPurple.copy(alpha = 0.04f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.5f, size.height * 0.05f),
                            radius = size.width * 0.95f
                        )
                    )
                }
            },
        content = content
    )
}
