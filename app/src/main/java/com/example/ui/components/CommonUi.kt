package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Password
import androidx.compose.material.icons.filled.Report
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ClassificationSource
import com.example.data.model.SmsCategory
import com.example.ui.theme.BankDepositEmerald
import com.example.ui.theme.BankIndigo
import com.example.ui.theme.BrandPrimary
import com.example.ui.theme.BrandPrimaryContainer
import com.example.ui.theme.DiscountAmber
import com.example.ui.theme.DiscountAmberContainer
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.OrderViolet
import com.example.ui.theme.OrderVioletContainer
import com.example.ui.theme.OtpCyan
import com.example.ui.theme.OtpCyanContainer
import com.example.ui.theme.PersonalSky
import com.example.ui.theme.PersonalSkyContainer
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
    SmsCategory.BANKING -> BrandPrimaryContainer
    SmsCategory.OTP -> OtpCyanContainer
    SmsCategory.ORDER -> OrderVioletContainer
    SmsCategory.PERSONAL -> PersonalSkyContainer
    SmsCategory.SPAM -> SpamSlateContainer
}

fun categoryIcon(category: SmsCategory): ImageVector = when (category) {
    SmsCategory.DISCOUNT -> Icons.Filled.LocalOffer
    SmsCategory.BANKING -> Icons.Filled.AccountBalance
    SmsCategory.OTP -> Icons.Filled.Password
    SmsCategory.ORDER -> Icons.Filled.LocalShipping
    SmsCategory.PERSONAL -> Icons.AutoMirrored.Filled.Chat
    SmsCategory.SPAM -> Icons.Filled.Report
}

@Composable
fun SourcePill(source: ClassificationSource, modifier: Modifier = Modifier) {
    val (label, tint, bg) = when (source) {
        ClassificationSource.GEMINI -> Triple("AI", BrandPrimary, BrandPrimaryContainer)
        ClassificationSource.MANUAL -> Triple("Manual", DiscountAmber, DiscountAmberContainer)
        ClassificationSource.LOCAL -> Triple("Local", TextSecondary, ObsidianSurfaceElevated)
    }
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .padding(horizontal = 7.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        if (source == ClassificationSource.GEMINI) {
            Icon(
                imageVector = Icons.Filled.AutoAwesome,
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
    var copied by remember { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(1800L)
            copied = false
        }
    }

    val containerColor by animateColorAsState(
        targetValue = if (copied) BankDepositEmerald else accentColor.copy(alpha = 0.16f),
        animationSpec = spring(),
        label = "copyBtnBg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (copied) ObsidianSurface else accentColor,
        animationSpec = spring(),
        label = "copyBtnFg"
    )

    Surface(
        onClick = {
            PersianFormatters.copyToClipboard(context, copyLabel, textToCopy)
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            copied = true
            onCopiedFeedback("Copied \"$textToCopy\"")
        },
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        border = BorderStroke(1.dp, if (copied) BankDepositEmerald else accentColor.copy(alpha = 0.45f)),
        modifier = modifier
            .heightIn(min = 48.dp)
            .testTag(testTagName)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            AnimatedContent(targetState = copied, label = "copyIcon") { isCopied ->
                Icon(
                    imageVector = if (isCopied) Icons.Filled.Check else Icons.Filled.ContentCopy,
                    contentDescription = if (isCopied) "Copied" else "Copy code",
                    tint = contentColor,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (copied) "Copied" else buttonText,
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
            .background(ObsidianSurface)
            .border(1.dp, ObsidianBorder, RoundedCornerShape(16.dp))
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
    val bg by animateColorAsState(
        targetValue = if (selected) ObsidianSurfaceElevated else Color.Transparent,
        animationSpec = spring(),
        label = "segBg"
    )
    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .border(
                width = 1.dp,
                color = if (selected) accent.copy(alpha = 0.45f) else Color.Transparent,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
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
                .background(if (selected) accent.copy(alpha = 0.2f) else ObsidianSurfaceElevated)
                .padding(horizontal = 7.dp, vertical = 2.dp)
        ) {
            Text(
                text = PersianFormatters.formatIntFa(count),
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) accent else TextMuted
            )
        }
    }
}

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
        shape = RoundedCornerShape(22.dp),
        color = ObsidianSurface,
        border = BorderStroke(1.dp, ObsidianBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.14f))
                    .border(1.dp, accent.copy(alpha = 0.35f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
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
                Button(
                    onClick = onAction,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent.copy(alpha = 0.18f),
                        contentColor = accent
                    ),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("empty_state_action_button")
                ) {
                    Text(text = actionLabel, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
