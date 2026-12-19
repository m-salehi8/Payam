package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Extracted design tokens matching the Dark Mode Showcase visual language.
 * All theme values live here so colors, radii, spacing, and borders can be
 * tuned from a single source of truth.
 */
object PayamYarTokens {

    object Colors {
        // Deep OLED navy-to-black vertical backdrop
        val BgTop = Color(0xFF050814)
        val BgMid = Color(0xFF070F24)
        val BgBottom = Color(0xFF0B1A3A)

        // Near-black surfaces & cards (no heavy shadows, crisp hairline borders)
        val SurfaceCard = Color(0xFF0B0E14)
        val SurfaceCardAlt = Color(0xFF0E1220)
        val SurfaceElevated = Color(0xFF131826)
        val SurfacePill = Color(0xFF171D2E)
        val SurfaceFloatingBar = Color(0xEE0B0F1A)

        // 1px hairline borders (~6-8% white opacity)
        val HairlineBorder = Color(0x14FFFFFF) // ~8% white
        val HairlineDivider = Color(0x10FFFFFF) // ~6% white
        val HairlineBorderStrong = Color(0x24FFFFFF) // ~14% white

        // Primary vivid electric blue accent
        val AccentBlue = Color(0xFF3D5AFE)
        val AccentBlueBright = Color(0xFF5C76FF)
        val AccentBlueSoft = Color(0x263D5AFE)

        // Secondary accents used sparingly for category icons, chips & status dots
        val AccentPurple = Color(0xFF9333EA)
        val AccentViolet = Color(0xFFA855F7)
        val AccentTeal = Color(0xFF14B8A6)
        val AccentCyan = Color(0xFF06B6D4)
        val AccentAmber = Color(0xFFF59E0B)
        val AccentGreen = Color(0xFF22C55E)
        val AccentEmerald = Color(0xFF10B981)
        val AccentRose = Color(0xFFF43F5E)

        // Typography hierarchy
        val TextPrimary = Color(0xFFF8FAFC)
        val TextSecondary = Color(0xFF94A3B8)
        val TextMuted = Color(0xFF64748B)
        val TextSectionHeader = Color(0xFF7B8BA6)

        // Chat bubbles
        val SentBubble = Color(0xFF3D5AFE)
        val SentBubbleText = Color(0xFFFFFFFF)
        val ReceivedBubble = Color(0xFF101522)
        val ReceivedBubbleText = Color(0xFFF1F5F9)
    }

    object Radii {
        val Card: Dp = 18.dp
        val CardLarge: Dp = 20.dp
        val Bubble: Dp = 20.dp
        val BubbleTail: Dp = 6.dp
        val Chip: Dp = 14.dp
        val Pill: Dp = 999.dp
        val FloatingBar: Dp = 26.dp
        val Sheet: Dp = 24.dp
    }

    object Spacing {
        val Xxs: Dp = 4.dp
        val Xs: Dp = 8.dp
        val Sm: Dp = 12.dp
        val Md: Dp = 16.dp
        val Lg: Dp = 20.dp
        val Xl: Dp = 24.dp
        val SectionGap: Dp = 20.dp
        val TouchTargetMin: Dp = 48.dp
    }
}

// Preserved semantic aliases for seamless compatibility across all screens
val ObsidianBackground = PayamYarTokens.Colors.BgTop
val ObsidianSurface = PayamYarTokens.Colors.SurfaceCard
val ObsidianSurfaceElevated = PayamYarTokens.Colors.SurfaceElevated
val ObsidianSurfaceHighest = PayamYarTokens.Colors.SurfacePill
val ObsidianBorder = PayamYarTokens.Colors.HairlineBorder
val ObsidianBorderSubtle = PayamYarTokens.Colors.HairlineDivider

// Typography Hierarchy
val TextPrimary = PayamYarTokens.Colors.TextPrimary
val TextSecondary = PayamYarTokens.Colors.TextSecondary
val TextMuted = PayamYarTokens.Colors.TextMuted

// Primary Brand Accent (Vivid Electric Blue)
val BrandPrimary = PayamYarTokens.Colors.AccentBlue
val BrandPrimaryContainer = PayamYarTokens.Colors.AccentBlueSoft
val BrandOnPrimary = Color(0xFFFFFFFF)

// Purposeful Category Accents
val DiscountAmber = PayamYarTokens.Colors.AccentAmber
val DiscountAmberContainer = Color(0x24F59E0B)

val BankIndigo = PayamYarTokens.Colors.AccentBlueBright
val BankDepositEmerald = PayamYarTokens.Colors.AccentEmerald
val BankDepositContainer = Color(0x2210B981)
val BankWithdrawalRose = PayamYarTokens.Colors.AccentRose
val BankWithdrawalContainer = Color(0x22F43F5E)

val OtpCyan = PayamYarTokens.Colors.AccentTeal
val OtpCyanContainer = Color(0x2214B8A6)

val OrderViolet = PayamYarTokens.Colors.AccentViolet
val OrderVioletContainer = Color(0x22A855F7)

val PersonalSky = PayamYarTokens.Colors.AccentBlueBright
val PersonalSkyContainer = Color(0x225C76FF)

val SpamSlate = Color(0xFF64748B)
val SpamSlateContainer = Color(0x2264748B)

val SelectionGreen = PayamYarTokens.Colors.AccentGreen
