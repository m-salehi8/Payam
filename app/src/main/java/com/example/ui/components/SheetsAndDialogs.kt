package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Tune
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.ClassifiedSmsEntity
import com.example.data.model.SmsCategory
import com.example.sms.SmsNotificationHelper
import com.example.ui.theme.BankDepositEmerald
import com.example.ui.theme.BankWithdrawalRose
import com.example.ui.theme.BrandPrimary
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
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
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianSurface,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column {
                Text(
                    text = sms.senderName.ifBlank { sms.senderAddress },
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                Text(
                    text = "${sms.senderAddress} • ${PersianFormatters.formatRelativeTimeFa(sms.timestamp)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }

            // Full SMS Body
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ObsidianSurfaceElevated,
                border = BorderStroke(1.dp, ObsidianBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = sms.body,
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextPrimary,
                    modifier = Modifier.padding(14.dp)
                )
            }

            // Extracted Actionable Code Copy if present
            val copyableCode = sms.promoCode ?: sms.otpCode ?: sms.trackingCode
            if (!copyableCode.isNullOrBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(ObsidianSurfaceElevated)
                        .border(1.dp, ObsidianBorder, RoundedCornerShape(14.dp))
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

            HorizontalDivider(color = ObsidianBorder)

            // Manual Category Reassignment for this message
            Text(
                text = "Move this message to",
                style = MaterialTheme.typography.titleSmall,
                color = TextSecondary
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
                        label = { Text(cat.shortLabelFa) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = ObsidianSurfaceElevated,
                            selectedContainerColor = accent.copy(alpha = 0.2f),
                            labelColor = TextSecondary,
                            selectedLabelColor = accent
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = ObsidianBorder,
                            selectedBorderColor = accent.copy(alpha = 0.6f)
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
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BrandPrimary.copy(alpha = 0.16f),
                        contentColor = BrandPrimary
                    ),
                    border = BorderStroke(1.dp, BrandPrimary.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("detail_unspam_sender_button")
                ) {
                    Text("Not spam — move sender to Messages", style = MaterialTheme.typography.labelLarge)
                }
            } else if (sms.categoryEnum == SmsCategory.PERSONAL) {
                OutlinedButton(
                    onClick = { onChangeSenderCategory(SmsCategory.SPAM) },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, ObsidianBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("detail_spam_sender_button")
                ) {
                    Text("Move all from this sender to Spam", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                }
            }

            OutlinedButton(
                onClick = onDelete,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, BankWithdrawalRose.copy(alpha = 0.4f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = BankWithdrawalRose),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("detail_delete_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.DeleteOutline,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Remove from PayamYar", style = MaterialTheme.typography.labelLarge)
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

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianSurface,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Tune,
                    contentDescription = null,
                    tint = BrandPrimary,
                    modifier = Modifier.size(24.dp)
                )
                Column {
                    Text("Settings", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    Text(
                        text = "$totalCount messages sorted offline",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            // Default SMS App Status Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ObsidianSurfaceElevated,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isDefaultSmsApp) BankDepositEmerald.copy(alpha = 0.45f) else PersonalSky.copy(alpha = 0.45f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = if (isDefaultSmsApp) "Active as Default SMS App" else "Default SMS App",
                        style = MaterialTheme.typography.titleSmall,
                        color = if (isDefaultSmsApp) BankDepositEmerald else TextPrimary
                    )
                    Text(
                        text = if (isDefaultSmsApp) {
                            "Incoming and outgoing texts are managed directly by PayamYar with calm chimes and silent spam."
                        } else {
                            "Set PayamYar as your phone's default SMS app to replace your stock messenger completely."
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
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PersonalSky,
                                contentColor = ObsidianBackground
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("settings_set_default_sms_button")
                        ) {
                            Text("Set as Default SMS App", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            // Mellow Notification Chime Preview Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ObsidianSurfaceElevated,
                border = BorderStroke(1.dp, ObsidianBorder),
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
                            imageVector = Icons.Filled.MusicNote,
                            contentDescription = "Notification tone",
                            tint = BrandPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = "Notification Sound",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary
                            )
                            Text(
                                text = "Mellow Chime • Soft & calm",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                    Surface(
                        onClick = { SmsNotificationHelper.playMellowPreview(context) },
                        shape = RoundedCornerShape(12.dp),
                        color = BrandPrimary.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, BrandPrimary.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("settings_preview_chime_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = "Preview sound",
                                tint = BrandPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text("Preview", style = MaterialTheme.typography.labelMedium, color = BrandPrimary)
                        }
                    }
                }
            }

            // Compact Category Overview Pills
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ObsidianSurfaceElevated,
                border = BorderStroke(1.dp, ObsidianBorder),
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
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "${cat.shortLabelFa}: $count",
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
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, PersonalSky.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("settings_read_all_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.DoneAll,
                    contentDescription = null,
                    tint = PersonalSky,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (totalUnreadCount > 0) "Mark all as read ($totalUnreadCount)" else "Mark all as read",
                    style = MaterialTheme.typography.labelLarge,
                    color = PersonalSky
                )
            }

            Button(
                onClick = {
                    onDismiss()
                    onReclassifyAll()
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = BrandPrimary,
                    contentColor = ObsidianBackground
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("settings_reclassify_button")
            ) {
                Icon(imageVector = Icons.Filled.AutoFixHigh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Reclassify all messages", style = MaterialTheme.typography.labelLarge)
            }

            OutlinedButton(
                onClick = {
                    onDismiss()
                    onOpenTestSms()
                },
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, ObsidianBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("settings_open_test_sms_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.AddComment,
                    contentDescription = null,
                    tint = TextPrimary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Test parser with sample SMS", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
            }

            if (!hasSmsPermission || !hasSendSmsPermission || !hasContactsPermission) {
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onRequestPermissions()
                    },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, BrandPrimary.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("settings_request_permissions_button")
                ) {
                    Text(
                        text = if (!hasSmsPermission || !hasSendSmsPermission) {
                            "Grant SMS (Read & Send) & Contacts access"
                        } else {
                            "Grant Contacts access for sender names"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = BrandPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TestSmsDialog(
    onDismiss: () -> Unit,
    onSubmit: (sender: String, body: String) -> Unit
) {
    var sender by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = {
            Text("Test SMS Classifier", style = MaterialTheme.typography.titleLarge)
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Paste any SMS text or pick a quick preset to test automatic sorting:",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    QuickPresetChip("SnappFood Promo") {
                        sender = "SnappFood"
                        body = "مشتری عزیز، ۴۰٪ تخفیف ویژه سفارش بعدی تا امشب! کد تخفیف: FOOD40N"
                    }
                    QuickPresetChip("BluBank Alert") {
                        sender = "BluBank"
                        body = "بلوبانک\nبرداشت از حساب: 485,000 تومان\nکارت: ****7291\nمانده: 12,450,000 تومان"
                    }
                    QuickPresetChip("Digikala OTP") {
                        sender = "Digikala"
                        body = "دیجی‌کالا: کد تایید ورود شما 649281 می‌باشد."
                    }
                    QuickPresetChip("Tipax Courier") {
                        sender = "Tipax"
                        body = "مرسوله شما تحویل مامور پخش تیپاکس شد. کد تحویل: TPX-84920"
                    }
                }

                OutlinedTextField(
                    value = sender,
                    onValueChange = { sender = it },
                    label = { Text("Sender (number or name)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BrandPrimary,
                        unfocusedBorderColor = ObsidianBorder,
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
                    label = { Text("SMS text") },
                    minLines = 3,
                    maxLines = 5,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BrandPrimary,
                        unfocusedBorderColor = ObsidianBorder,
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
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = BrandPrimary,
                    contentColor = ObsidianBackground
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("test_sms_submit_button")
            ) {
                Text("Classify & Add")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}

@Composable
private fun QuickPresetChip(label: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = ObsidianSurfaceElevated,
        border = BorderStroke(1.dp, ObsidianBorder),
        modifier = Modifier.heightIn(min = 48.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = BrandPrimary)
        }
    }
}
