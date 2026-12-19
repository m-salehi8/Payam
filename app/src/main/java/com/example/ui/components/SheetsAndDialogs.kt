package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.FormatTextdirectionRToL
import androidx.compose.material.icons.rounded.MotionPhotosOff
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.local.ClassifiedSmsEntity
import com.example.data.model.SmsCategory
import com.example.sms.SmsAddressUtils
import com.example.sms.SmsNotificationHelper
import com.example.ui.theme.BankDepositEmerald
import com.example.ui.theme.BankWithdrawalRose
import com.example.ui.theme.BrandPrimary
import com.example.ui.theme.DisplaySettings
import com.example.ui.theme.LocalDisplaySettings
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.PayamYarTokens
import com.example.ui.theme.PersonalSky
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.util.PersianFormatters

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SmsDetailBottomSheet(
    sms: ClassifiedSmsEntity,
    onDismiss: () -> Unit,
    onChangeCategory: (SmsCategory) -> Unit,
    onChangeSenderCategory: (SmsCategory) -> Unit,
    onDelete: () -> Unit,
    onCopiedFeedback: (String) -> Unit
) {
    val display = LocalDisplaySettings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = PayamYarTokens.Colors.SurfaceCard,
        contentColor = TextPrimary,
        shape = RoundedCornerShape(topStart = PayamYarTokens.Radii.Sheet, topEnd = PayamYarTokens.Radii.Sheet)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            val rawSenderTitle = sms.senderName.ifBlank { sms.senderAddress }
            val formattedSenderTitle = remember(rawSenderTitle, display.usePersianDigits) {
                if (SmsAddressUtils.isPhoneLike(rawSenderTitle)) {
                    PersianFormatters.isolateLtr(
                        PersianFormatters.formatDigits(rawSenderTitle, display.usePersianDigits)
                    )
                } else {
                    rawSenderTitle
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = formattedSenderTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = PersianFormatters.formatDigits(sms.senderAddress, display.usePersianDigits),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }
                    Text(
                        text = "•",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                    Text(
                        text = PersianFormatters.formatRelativeTimeFa(
                            timestamp = sms.timestamp,
                            isRtl = display.isRtl,
                            usePersianDigits = display.usePersianDigits
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
            }

            // Full SMS Body
            Surface(
                shape = RoundedCornerShape(PayamYarTokens.Radii.Card),
                color = PayamYarTokens.Colors.SurfaceElevated,
                border = BorderStroke(1.dp, PayamYarTokens.Colors.HairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = sms.body,
                    style = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Content),
                    color = TextPrimary,
                    modifier = Modifier.padding(16.dp)
                )
            }

            // Extracted Actionable Code Copy if present
            val copyableCode = sms.promoCode ?: sms.otpCode ?: sms.trackingCode
            if (!copyableCode.isNullOrBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(PayamYarTokens.Colors.SurfaceElevated)
                        .border(1.dp, PayamYarTokens.Colors.HairlineBorder, RoundedCornerShape(14.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    LtrMonoCodeText(
                        code = copyableCode,
                        color = categoryAccentColor(sms.categoryEnum),
                        fontSizeSp = 18
                    )
                    QuickCopyButton(
                        textToCopy = copyableCode,
                        copyLabel = "Extracted Code",
                        accentColor = categoryAccentColor(sms.categoryEnum),
                        onCopiedFeedback = onCopiedFeedback,
                        buttonText = "Copy",
                        testTagName = "detail_copy_code_button"
                    )
                }
            }

            HorizontalDivider(color = PayamYarTokens.Colors.HairlineDivider)

            // Manual Category Reassignment for this message
            SectionLabelHeader(
                title = if (display.isRtl) "انتقال پیام به" else "Move this message to"
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SmsCategory.entries.forEach { cat ->
                    val selected = sms.categoryEnum == cat
                    val accent = categoryAccentColor(cat)
                    FilterChip(
                        selected = selected,
                        onClick = { onChangeCategory(cat) },
                        label = { Text(cat.displayShortLabel(display.isRtl)) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = PayamYarTokens.Colors.SurfaceElevated,
                            selectedContainerColor = accent.copy(alpha = 0.2f),
                            labelColor = TextSecondary,
                            selectedLabelColor = accent
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = PayamYarTokens.Colors.HairlineBorder,
                            selectedBorderColor = accent.copy(alpha = 0.55f)
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("detail_category_${cat.name.lowercase()}")
                    )
                }
            }

            // Quick sender-level filing shortcut
            if (sms.categoryEnum == SmsCategory.SPAM) {
                Button(
                    onClick = { onChangeSenderCategory(SmsCategory.PERSONAL) },
                    shape = RoundedCornerShape(PayamYarTokens.Radii.Pill),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PayamYarTokens.Colors.AccentBlue,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("detail_unspam_sender_button")
                ) {
                    Text(
                        text = if (display.isRtl) "هرزنامه نیست — انتقال به پیام‌ها" else "Not spam — move sender to Messages",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            } else if (sms.categoryEnum == SmsCategory.PERSONAL) {
                OutlinedButton(
                    onClick = { onChangeSenderCategory(SmsCategory.SPAM) },
                    shape = RoundedCornerShape(PayamYarTokens.Radii.Pill),
                    border = BorderStroke(1.dp, PayamYarTokens.Colors.HairlineBorderStrong),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("detail_spam_sender_button")
                ) {
                    Text(
                        text = if (display.isRtl) "انتقال فرستنده به هرزنامه" else "Move all from this sender to Spam",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextSecondary
                    )
                }
            }

            OutlinedButton(
                onClick = onDelete,
                shape = RoundedCornerShape(PayamYarTokens.Radii.Pill),
                border = BorderStroke(1.dp, BankWithdrawalRose.copy(alpha = 0.42f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = BankWithdrawalRose),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("detail_delete_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (display.isRtl) "حذف از پیام‌یار" else "Remove from PayamYar",
                    style = MaterialTheme.typography.labelLarge
                )
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsBottomSheet(
    categoryCounts: Map<SmsCategory, Int>,
    totalUnreadCount: Int,
    hasSmsPermission: Boolean,
    hasSendSmsPermission: Boolean,
    hasContactsPermission: Boolean,
    isDefaultSmsApp: Boolean,
    displaySettings: DisplaySettings = DisplaySettings(),
    onUpdateDisplaySettings: (DisplaySettings) -> Unit = {},
    onDismiss: () -> Unit,
    onRequestDefaultSmsApp: () -> Unit,
    onMarkAllRead: () -> Unit,
    onReclassifyAll: () -> Unit,
    onOpenTestSms: () -> Unit,
    onRequestPermissions: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val totalCount = categoryCounts.values.sum()
    val isRtl = displaySettings.isRtl

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = PayamYarTokens.Colors.SurfaceCard,
        contentColor = TextPrimary,
        shape = RoundedCornerShape(topStart = PayamYarTokens.Radii.Sheet, topEnd = PayamYarTokens.Radii.Sheet)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(PayamYarTokens.Colors.AccentBlueSoft)
                        .border(1.dp, PayamYarTokens.Colors.AccentBlue.copy(alpha = 0.45f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = PayamYarTokens.Colors.AccentBlueBright,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column {
                    Text(
                        text = if (isRtl) "تنظیمات" else "Settings",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    Text(
                        text = if (isRtl) {
                            "${PersianFormatters.formatIntFa(totalCount, displaySettings.usePersianDigits)} پیام دسته‌بندی‌شده"
                        } else {
                            "${PersianFormatters.formatIntFa(totalCount, displaySettings.usePersianDigits)} messages sorted offline"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            // Display, RTL & Accessibility Preferences Card
            SectionLabelHeader(title = if (isRtl) "نمایش و زبان" else "Display & Motion")
            HairlineCard(containerColor = PayamYarTokens.Colors.SurfaceCardAlt) {
                DisplayToggleRow(
                    icon = Icons.Rounded.FormatTextdirectionRToL,
                    accent = PayamYarTokens.Colors.AccentBlueBright,
                    title = if (isRtl) "چیدمان راست‌به‌چپ (فارسی)" else "Persian RTL Layout",
                    subtitle = if (isRtl) "آینه‌ای شدن پیام‌ها، آیکون‌ها و سوایپ" else "Mirror UI & labels for Persian (dir=rtl)",
                    checked = displaySettings.isRtl,
                    onCheckedChange = { enabled ->
                        onUpdateDisplaySettings(
                            displaySettings.copy(
                                isRtl = enabled,
                                usePersianDigits = if (enabled) true else displaySettings.usePersianDigits,
                                useJalaliCalendar = if (enabled) true else displaySettings.useJalaliCalendar
                            )
                        )
                    },
                    testTagName = "settings_rtl_switch"
                )
                HorizontalDivider(color = PayamYarTokens.Colors.HairlineDivider, thickness = 0.7.dp)
                DisplayToggleRow(
                    icon = Icons.Rounded.Pin,
                    accent = PayamYarTokens.Colors.AccentTeal,
                    title = if (isRtl) "اعداد فارسی (۰-۹)" else "Persian Digits",
                    subtitle = if (isRtl) "نمایش زمان‌ها و مبالغ با ارقام فارسی" else "Render times, counts & amounts in ۰-۹",
                    checked = displaySettings.usePersianDigits,
                    onCheckedChange = { onUpdateDisplaySettings(displaySettings.copy(usePersianDigits = it)) },
                    testTagName = "settings_persian_digits_switch"
                )
                HorizontalDivider(color = PayamYarTokens.Colors.HairlineDivider, thickness = 0.7.dp)
                DisplayToggleRow(
                    icon = Icons.Rounded.CalendarMonth,
                    accent = PayamYarTokens.Colors.AccentViolet,
                    title = if (isRtl) "تقویم شمسی (جلالی)" else "Jalali Calendar",
                    subtitle = if (isRtl) "نمایش جداکننده تاریخ گفتگو به شمسی" else "Show Jalali dates in chat separators",
                    checked = displaySettings.useJalaliCalendar,
                    onCheckedChange = { onUpdateDisplaySettings(displaySettings.copy(useJalaliCalendar = it)) },
                    testTagName = "settings_jalali_switch"
                )
                HorizontalDivider(color = PayamYarTokens.Colors.HairlineDivider, thickness = 0.7.dp)
                DisplayToggleRow(
                    icon = Icons.Rounded.MotionPhotosOff,
                    accent = PayamYarTokens.Colors.AccentAmber,
                    title = if (isRtl) "کاهش انیمیشن‌ها" else "Reduce Motion",
                    subtitle = if (isRtl) "غیرفعال کردن افکت‌های حرکتی و فنری" else "Minimize spring & ambient animations",
                    checked = displaySettings.reduceMotion,
                    onCheckedChange = { onUpdateDisplaySettings(displaySettings.copy(reduceMotion = it)) },
                    testTagName = "settings_reduce_motion_switch"
                )
            }

            // Default SMS App Status Card
            Surface(
                shape = RoundedCornerShape(PayamYarTokens.Radii.Card),
                color = PayamYarTokens.Colors.SurfaceCardAlt,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isDefaultSmsApp) BankDepositEmerald.copy(alpha = 0.42f) else PayamYarTokens.Colors.AccentBlue.copy(alpha = 0.42f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = if (isRtl) {
                            if (isDefaultSmsApp) "فعال به‌عنوان برنامه پیش‌فرض پیامک" else "برنامه پیش‌فرض پیامک"
                        } else {
                            if (isDefaultSmsApp) "Active as Default SMS App" else "Default SMS App"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        color = if (isDefaultSmsApp) BankDepositEmerald else TextPrimary
                    )
                    Text(
                        text = if (isRtl) {
                            if (isDefaultSmsApp) {
                                "پیامک‌های ورودی و خروجی مستقیماً توسط پیام‌یار با اعلان آرام و فیلتر بی‌صدای تبلیغات مدیریت می‌شوند."
                            } else {
                                "پیام‌یار را به‌عنوان برنامه پیش‌فرض پیامک انتخاب کنید تا جایگزین کامل پیام‌رسان گوشی شود."
                            }
                        } else {
                            if (isDefaultSmsApp) {
                                "Incoming and outgoing texts are managed directly by PayamYar with calm chimes and silent spam."
                            } else {
                                "Set PayamYar as your phone's default SMS app to replace your stock messenger completely."
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    if (!isDefaultSmsApp) {
                        Button(
                            onClick = {
                                onDismiss()
                                onRequestDefaultSmsApp()
                            },
                            shape = RoundedCornerShape(PayamYarTokens.Radii.Pill),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PayamYarTokens.Colors.AccentBlue,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("settings_set_default_sms_button")
                        ) {
                            Text(
                                text = if (isRtl) "انتخاب به‌عنوان برنامه پیش‌فرض پیامک" else "Set as Default SMS App",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }

            // Mellow Notification Chime Preview Card
            Surface(
                shape = RoundedCornerShape(PayamYarTokens.Radii.Card),
                color = PayamYarTokens.Colors.SurfaceCardAlt,
                border = BorderStroke(1.dp, PayamYarTokens.Colors.HairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = if (isRtl) "صدای اعلان" else "Notification tone",
                            tint = PayamYarTokens.Colors.AccentBlueBright,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = if (isRtl) "صدای اعلان پیامک" else "Notification Sound",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary
                            )
                            Text(
                                text = if (isRtl) "آوای ملایم • آرام و دلنشین" else "Mellow Chime • Soft & calm",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                    val previewInteraction = remember { MutableInteractionSource() }
                    Surface(
                        onClick = { SmsNotificationHelper.playMellowPreview(context) },
                        interactionSource = previewInteraction,
                        shape = RoundedCornerShape(PayamYarTokens.Radii.Pill),
                        color = PayamYarTokens.Colors.AccentBlueSoft,
                        border = BorderStroke(1.dp, PayamYarTokens.Colors.AccentBlue.copy(alpha = 0.42f)),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .pressScale(previewInteraction)
                            .testTag("settings_preview_chime_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = if (isRtl) "پخش نمونه" else "Preview sound",
                                tint = PayamYarTokens.Colors.AccentBlueBright,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (isRtl) "پخش" else "Preview",
                                style = MaterialTheme.typography.labelMedium,
                                color = PayamYarTokens.Colors.AccentBlueBright
                            )
                        }
                    }
                }
            }

            // Compact Category Overview Pills
            Surface(
                shape = RoundedCornerShape(PayamYarTokens.Radii.Card),
                color = PayamYarTokens.Colors.SurfaceCardAlt,
                border = BorderStroke(1.dp, PayamYarTokens.Colors.HairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                FlowRow(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SmsCategory.entries.forEach { cat ->
                        val accent = categoryAccentColor(cat)
                        val count = categoryCounts[cat] ?: 0
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(accent.copy(alpha = 0.14f))
                                .border(1.dp, accent.copy(alpha = 0.24f), RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "${cat.displayShortLabel(isRtl)}: ${PersianFormatters.formatIntFa(count, displaySettings.usePersianDigits)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = accent
                            )
                        }
                    }
                }
            }

            // Mark All as Read Button
            OutlinedButton(
                onClick = {
                    onDismiss()
                    onMarkAllRead()
                },
                shape = RoundedCornerShape(PayamYarTokens.Radii.Pill),
                border = BorderStroke(1.dp, PersonalSky.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("settings_read_all_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.DoneAll,
                    contentDescription = null,
                    tint = PersonalSky,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                val unreadStr = PersianFormatters.formatIntFa(totalUnreadCount, displaySettings.usePersianDigits)
                Text(
                    text = if (isRtl) {
                        if (totalUnreadCount > 0) "خوانده‌شده کردن همه ($unreadStr)" else "خوانده‌شده کردن همه"
                    } else {
                        if (totalUnreadCount > 0) "Mark all as read ($unreadStr)" else "Mark all as read"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = PersonalSky
                )
            }

            Button(
                onClick = {
                    onDismiss()
                    onReclassifyAll()
                },
                shape = RoundedCornerShape(PayamYarTokens.Radii.Pill),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PayamYarTokens.Colors.AccentBlue,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("settings_reclassify_button")
            ) {
                Icon(imageVector = Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isRtl) "دسته‌بندی مجدد همه پیام‌ها" else "Reclassify all messages",
                    style = MaterialTheme.typography.labelLarge
                )
            }

            OutlinedButton(
                onClick = {
                    onDismiss()
                    onOpenTestSms()
                },
                shape = RoundedCornerShape(PayamYarTokens.Radii.Pill),
                border = BorderStroke(1.dp, PayamYarTokens.Colors.HairlineBorderStrong),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("settings_open_test_sms_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.AddComment,
                    contentDescription = null,
                    tint = TextPrimary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isRtl) "تست دسته‌بندی با پیامک نمونه" else "Test parser with sample SMS",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary
                )
            }

            if (!hasSmsPermission || !hasSendSmsPermission || !hasContactsPermission) {
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onRequestPermissions()
                    },
                    shape = RoundedCornerShape(PayamYarTokens.Radii.Pill),
                    border = BorderStroke(1.dp, PayamYarTokens.Colors.AccentBlue.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("settings_request_permissions_button")
                ) {
                    Text(
                        text = if (isRtl) {
                            if (!hasSmsPermission || !hasSendSmsPermission) {
                                "اعطای دسترسی پیامک (خواندن و ارسال) و مخاطبین"
                            } else {
                                "اعطای دسترسی مخاطبین برای نمایش نام فرستنده"
                            }
                        } else {
                            if (!hasSmsPermission || !hasSendSmsPermission) {
                                "Grant SMS (Read & Send) & Contacts access"
                            } else {
                                "Grant Contacts access for sender names"
                            }
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = PayamYarTokens.Colors.AccentBlueBright
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun DisplayToggleRow(
    icon: ImageVector,
    accent: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTagName: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(accent.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(19.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = PayamYarTokens.Colors.AccentBlue,
                uncheckedThumbColor = TextSecondary,
                uncheckedTrackColor = PayamYarTokens.Colors.SurfacePill,
                uncheckedBorderColor = PayamYarTokens.Colors.HairlineBorderStrong
            ),
            modifier = Modifier.testTag(testTagName)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TestSmsDialog(
    onDismiss: () -> Unit,
    onSubmit: (sender: String, body: String) -> Unit
) {
    val isRtl = LocalDisplaySettings.current.isRtl
    var sender by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PayamYarTokens.Colors.SurfaceCard,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        shape = RoundedCornerShape(PayamYarTokens.Radii.CardLarge),
        title = {
            Text(
                text = if (isRtl) "تست دسته‌بندی پیامک" else "Test SMS Classifier",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (isRtl) {
                        "متن هر پیامکی را وارد کنید یا یکی از نمونه‌های زیر را انتخاب کنید:"
                    } else {
                        "Paste any SMS text or pick a quick preset to test automatic sorting:"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    QuickPresetChip(if (isRtl) "تخفیف اسنپ‌فود" else "SnappFood Promo") {
                        sender = "SnappFood"
                        body = "مشتری عزیز، ۴۰٪ تخفیف ویژه سفارش بعدی تا امشب! کد تخفیف: FOOD40N"
                    }
                    QuickPresetChip(if (isRtl) "تراکنش بلوبانک" else "BluBank Alert") {
                        sender = "BluBank"
                        body = "بلوبانک\nبرداشت از حساب: 485,000 تومان\nکارت: ****7291\nمانده: 12,450,000 تومان"
                    }
                    QuickPresetChip(if (isRtl) "کد تایید دیجی‌کالا" else "Digikala OTP") {
                        sender = "Digikala"
                        body = "دیجی‌کالا: کد تایید ورود شما 649281 می‌باشد."
                    }
                    QuickPresetChip(if (isRtl) "مرسوله تیپاکس" else "Tipax Courier") {
                        sender = "Tipax"
                        body = "مرسوله شما تحویل مامور پخش تیپاکس شد. کد تحویل: TPX-84920"
                    }
                }

                OutlinedTextField(
                    value = sender,
                    onValueChange = { sender = it },
                    label = { Text(if (isRtl) "فرستنده (شماره یا نام)" else "Sender (number or name)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PayamYarTokens.Colors.AccentBlue,
                        unfocusedBorderColor = PayamYarTokens.Colors.HairlineBorderStrong,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("test_sms_sender_input")
                )

                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = { Text(if (isRtl) "متن پیامک" else "SMS text") },
                    minLines = 3,
                    maxLines = 5,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PayamYarTokens.Colors.AccentBlue,
                        unfocusedBorderColor = PayamYarTokens.Colors.HairlineBorderStrong,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("test_sms_body_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(sender, body) },
                enabled = body.isNotBlank(),
                shape = RoundedCornerShape(PayamYarTokens.Radii.Pill),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PayamYarTokens.Colors.AccentBlue,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("test_sms_submit_button")
            ) {
                Text(if (isRtl) "دسته‌بندی و افزودن" else "Classify & Add")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(if (isRtl) "لغو" else "Cancel", color = TextSecondary)
            }
        }
    )
}

@Composable
private fun QuickPresetChip(label: String, onClick: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(12.dp),
        color = PayamYarTokens.Colors.SurfaceElevated,
        border = BorderStroke(1.dp, PayamYarTokens.Colors.HairlineBorder),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .pressScale(interactionSource)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = PayamYarTokens.Colors.AccentBlueBright)
        }
    }
}
