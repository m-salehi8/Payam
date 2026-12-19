package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Password
import androidx.compose.material.icons.rounded.Report
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ClassificationSource
import com.example.data.model.SmsCategory
import com.example.ui.theme.BankDepositEmerald
import com.example.ui.theme.BrandPrimary
import com.example.ui.theme.BrandPrimaryContainer
import com.example.ui.theme.DiscountAmber
import com.example.ui.theme.DiscountAmberContainer
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalDisplaySettings
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.OrderViolet
import com.example.ui.theme.OrderVioletContainer
import com.example.ui.theme.OtpCyan
import com.example.ui.theme.OtpCyanContainer
import com.example.ui.theme.PayamYarTokens
import com.example.ui.theme.PersonalSky
import com.example.ui.theme.PersonalSkyContainer
import com.example.ui.theme.SelectionGreen
import com.example.ui.theme.SpamSlate
import com.example.ui.theme.SpamSlateContainer
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.util.PersianFormatters
import kotlinx.coroutines.delay

fun categoryAccentColor(category: SmsCategory): Color = when (category) {
    SmsCategory.DISCOUNT -> DiscountAmber
    SmsCategory.BANKING -> BankDepositEmerald
    SmsCategory.OTP -> OtpCyan
    SmsCategory.ORDER -> OrderViolet
    SmsCategory.PERSONAL -> PersonalSky
    SmsCategory.SPAM -> SpamSlate
}

fun categoryContainerColor(category: SmsCategory): Color = when (category) {
    SmsCategory.DISCOUNT -> DiscountAmberContainer
    SmsCategory.BANKING -> Color(0x2210B981)
    SmsCategory.OTP -> OtpCyanContainer
    SmsCategory.ORDER -> OrderVioletContainer
    SmsCategory.PERSONAL -> PersonalSkyContainer
    SmsCategory.SPAM -> SpamSlateContainer
}

fun categoryIcon(category: SmsCategory): ImageVector = when (category) {
    SmsCategory.DISCOUNT -> Icons.Rounded.LocalOffer
    SmsCategory.BANKING -> Icons.Rounded.AccountBalance
    SmsCategory.OTP -> Icons.Rounded.Password
    SmsCategory.ORDER -> Icons.Rounded.LocalShipping
    SmsCategory.PERSONAL -> Icons.AutoMirrored.Rounded.Chat
    SmsCategory.SPAM -> Icons.Rounded.Report
}

/**
 * Signature near-black card with 18dp radius and 1px hairline border at ~8% white opacity.
 */
@Composable
fun HairlineCard(
    modifier: Modifier = Modifier,
    shapeRadius: Dp = PayamYarTokens.Radii.Card,
    containerColor: Color = PayamYarTokens.Colors.SurfaceCard,
    borderColor: Color = PayamYarTokens.Colors.HairlineBorder,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        shape = RoundedCornerShape(shapeRadius),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(content = content)
    }
}

/**
 * Virtualization-friendly grouped card row container for LazyColumn items.
 * Renders pixel-identical rounded outer edges & seamless hairline side borders
 * without putting all list rows inside a single non-virtualized LazyColumn item.
 */
@Composable
fun GroupedListRowContainer(
    isFirst: Boolean,
    isLast: Boolean,
    modifier: Modifier = Modifier,
    shapeRadius: Dp = PayamYarTokens.Radii.Card,
    containerColor: Color = PayamYarTokens.Colors.SurfaceCard,
    borderColor: Color = PayamYarTokens.Colors.HairlineBorder,
    dividerStartPadding: Dp = 70.dp,
    dividerEndPadding: Dp = 14.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val topRadius = if (isFirst) shapeRadius else 0.dp
    val bottomRadius = if (isLast) shapeRadius else 0.dp
    val shape = RoundedCornerShape(
        topStart = topRadius,
        topEnd = topRadius,
        bottomStart = bottomRadius,
        bottomEnd = bottomRadius
    )
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(containerColor)
            .drawWithContent {
                drawContent()
                val strokePx = 1.dp.toPx()
                val half = strokePx / 2f
                val radiusPx = shapeRadius.toPx()
                val rectTop = if (isFirst) half else -radiusPx
                val rectBottom = if (isLast) size.height - half else size.height + radiusPx
                drawRoundRect(
                    color = borderColor,
                    topLeft = Offset(half, rectTop),
                    size = Size(size.width - strokePx, (rectBottom - rectTop).coerceAtLeast(0f)),
                    cornerRadius = CornerRadius(radiusPx, radiusPx),
                    style = Stroke(width = strokePx)
                )
            }
    ) {
        content()
        if (!isLast) {
            HorizontalDivider(
                color = PayamYarTokens.Colors.HairlineDivider,
                thickness = 0.7.dp,
                modifier = Modifier.padding(start = dividerStartPadding, end = dividerEndPadding)
            )
        }
    }
}

/**
 * Small uppercase muted section header with generous letter spacing ("PINNED", "RECENT", "ALL").
 */
@Composable
fun SectionLabelHeader(
    title: String,
    modifier: Modifier = Modifier,
    trailingText: String? = null
) {
    val isRtl = LocalDisplaySettings.current.isRtl
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = if (isRtl) title else title.uppercase(),
            style = MaterialTheme.typography.labelMedium.copy(
                letterSpacing = if (isRtl) 0.sp else 1.4.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = PayamYarTokens.Colors.TextSectionHeader,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (!trailingText.isNullOrBlank()) {
            Text(
                text = trailingText,
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
        }
    }
}

/**
 * Animated bouncy green selection check circle matching the showcase "1 Selected" screen.
 */
@Composable
fun AnimatedSelectionCheck(
    selected: Boolean,
    modifier: Modifier = Modifier
) {
    val reduceMotion = LocalDisplaySettings.current.reduceMotion
    val scale by animateFloatAsState(
        targetValue = if (selected) 1f else 0.88f,
        animationSpec = MotionTokens.bouncySpring(reduceMotion),
        label = "checkScale"
    )
    val bgColor by animateColorAsState(
        targetValue = if (selected) SelectionGreen else Color.Transparent,
        animationSpec = MotionTokens.microTween(reduceMotion),
        label = "checkBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) SelectionGreen else PayamYarTokens.Colors.HairlineBorderStrong,
        animationSpec = MotionTokens.microTween(reduceMotion),
        label = "checkBorder"
    )

    Box(
        modifier = modifier
            .size(24.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(bgColor)
            .border(1.5.dp, borderColor, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (selected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = "Selected",
                tint = Color(0xFF041309),
                modifier = Modifier.size(15.dp)
            )
        }
    }
}

@Composable
fun SourcePill(source: ClassificationSource, modifier: Modifier = Modifier) {
    val isRtl = LocalDisplaySettings.current.isRtl
    val (label, tint, bg) = when (source) {
        ClassificationSource.GEMINI -> Triple(if (isRtl) "هوش مصنوعی" else "AI", BrandPrimary, BrandPrimaryContainer)
        ClassificationSource.MANUAL -> Triple(if (isRtl) "دستی" else "Manual", DiscountAmber, DiscountAmberContainer)
        ClassificationSource.LOCAL -> Triple(if (isRtl) "آفلاین" else "Local", TextSecondary, ObsidianSurfaceElevated)
    }
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .border(1.dp, tint.copy(alpha = 0.22f), RoundedCornerShape(8.dp))
            .padding(horizontal = 7.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        if (source == ClassificationSource.GEMINI) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = "AI classified",
                tint = tint,
                modifier = Modifier.size(11.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tint
        )
    }
}

@Composable
fun LtrMonoCodeText(
    code: String,
    color: Color,
    fontSizeSp: Int = 16,
    letterSpacingSp: Float = 1.5f,
    modifier: Modifier = Modifier
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Text(
            text = code,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = fontSizeSp.sp,
            letterSpacing = letterSpacingSp.sp,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = modifier
        )
    }
}

@Composable
fun QuickCopyButton(
    textToCopy: String,
    copyLabel: String,
    accentColor: Color,
    onCopiedFeedback: (String) -> Unit,
    modifier: Modifier = Modifier,
    buttonText: String = "Copy",
    testTagName: String = "copy_code_button"
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val display = LocalDisplaySettings.current
    var copied by remember { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }

    LaunchedEffect(copied) {
        if (copied) {
            delay(1800L)
            copied = false
        }
    }

    val containerColor by animateColorAsState(
        targetValue = if (copied) SelectionGreen else accentColor.copy(alpha = 0.16f),
        animationSpec = MotionTokens.standardSpring(display.reduceMotion),
        label = "copyBtnBg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (copied) Color(0xFF041309) else accentColor,
        animationSpec = MotionTokens.standardSpring(display.reduceMotion),
        label = "copyBtnFg"
    )

    val effectiveLabel = if (display.isRtl && buttonText == "Copy") "کپی" else buttonText
    val copiedLabel = if (display.isRtl) "کپی شد" else "Copied"

    Surface(
        onClick = {
            PersianFormatters.copyToClipboard(context, copyLabel, textToCopy)
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            copied = true
            onCopiedFeedback(
                if (display.isRtl) {
                    "کپی شد: ${PersianFormatters.isolateLtr(textToCopy)}"
                } else {
                    "Copied \"$textToCopy\""
                }
            )
        },
        interactionSource = interactionSource,
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        border = BorderStroke(1.dp, if (copied) SelectionGreen else accentColor.copy(alpha = 0.38f)),
        modifier = modifier
            .heightIn(min = 48.dp)
            .pressScale(interactionSource)
            .testTag(testTagName)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            AnimatedContent(targetState = copied, label = "copyIcon") { isCopied ->
                Icon(
                    imageVector = if (isCopied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                    contentDescription = if (isCopied) copiedLabel else effectiveLabel,
                    tint = contentColor,
                    modifier = Modifier.size(17.dp)
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (copied) copiedLabel else effectiveLabel,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor
            )
        }
    }
}

@Composable
fun SegmentedDarkSwitcher(
    firstLabel: String,
    firstCount: Int,
    secondLabel: String,
    secondCount: Int,
    isFirstSelected: Boolean,
    firstAccent: Color,
    secondAccent: Color,
    onSelectFirst: () -> Unit,
    onSelectSecond: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(PayamYarTokens.Colors.SurfaceCard)
            .border(1.dp, PayamYarTokens.Colors.HairlineBorder, RoundedCornerShape(16.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        SegmentItem(
            label = firstLabel,
            count = firstCount,
            selected = isFirstSelected,
            accent = firstAccent,
            onClick = onSelectFirst,
            testTagName = "segment_first",
            modifier = Modifier.weight(1f)
        )
        SegmentItem(
            label = secondLabel,
            count = secondCount,
            selected = !isFirstSelected,
            accent = secondAccent,
            onClick = onSelectSecond,
            testTagName = "segment_second",
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun SegmentItem(
    label: String,
    count: Int,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    testTagName: String,
    modifier: Modifier = Modifier
) {
    val display = LocalDisplaySettings.current
    val interactionSource = remember { MutableInteractionSource() }
    val bg by animateColorAsState(
        targetValue = if (selected) PayamYarTokens.Colors.SurfaceElevated else Color.Transparent,
        animationSpec = MotionTokens.standardSpring(display.reduceMotion),
        label = "segBg"
    )
    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .pressScale(interactionSource)
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .border(
                width = 1.dp,
                color = if (selected) accent.copy(alpha = 0.40f) else Color.Transparent,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 12.dp)
            .testTag(testTagName),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) TextPrimary else TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.width(6.dp))
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(if (selected) accent.copy(alpha = 0.20f) else PayamYarTokens.Colors.SurfacePill)
                .padding(horizontal = 7.dp, vertical = 2.dp)
        ) {
            Text(
                text = PersianFormatters.formatIntFa(count, display.usePersianDigits),
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) accent else TextMuted
            )
        }
    }
}

/**
 * Friendly empty state featuring the slow ambient glowing aurora orb instead of a flat blank box.
 */
@Composable
fun EmptyCategoryCard(
    icon: ImageVector,
    accent: Color,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(PayamYarTokens.Radii.CardLarge),
        color = PayamYarTokens.Colors.SurfaceCard,
        border = BorderStroke(1.dp, PayamYarTokens.Colors.HairlineBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 34.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(contentAlignment = Alignment.Center) {
                AmbientAuroraOrb(
                    primaryAccent = accent,
                    secondaryAccent = PayamYarTokens.Colors.AccentPurple,
                    tertiaryAccent = PayamYarTokens.Colors.AccentTeal,
                    orbSize = 112.dp
                )
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(PayamYarTokens.Colors.SurfaceCard.copy(alpha = 0.82f))
                        .border(1.dp, accent.copy(alpha = 0.40f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = accent,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(18.dp))
                val interactionSource = remember { MutableInteractionSource() }
                Button(
                    onClick = onAction,
                    interactionSource = interactionSource,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PayamYarTokens.Colors.AccentBlue,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(PayamYarTokens.Radii.Pill),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .pressScale(interactionSource)
                        .testTag("empty_state_action_button")
                ) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                }
            }
        }
    }
}
