package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MarkChatRead
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Password
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.local.ClassifiedSmsEntity
import com.example.data.model.SmsCategory
import com.example.ui.ConversationThread
import com.example.ui.PayamYarUiState
import com.example.ui.components.EmptyCategoryCard
import com.example.ui.components.LtrMonoCodeText
import com.example.ui.components.QuickCopyButton
import com.example.ui.components.categoryAccentColor
import com.example.ui.theme.BankDepositEmerald
import com.example.ui.theme.BrandPrimary
import com.example.ui.theme.BrandPrimaryContainer
import com.example.ui.theme.DiscountAmber
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianBorderSubtle
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.OrderViolet
import com.example.ui.theme.OtpCyan
import com.example.ui.theme.PersonalSky
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.util.PersianFormatters
import kotlin.math.abs

private val AVATAR_ACCENTS = listOf(
    PersonalSky,
    BrandPrimary,
    BankDepositEmerald,
    OrderViolet,
    OtpCyan,
    DiscountAmber
)

internal fun senderAvatarColor(key: String): Color {
    val idx = abs(key.hashCode()) % AVATAR_ACCENTS.size
    return AVATAR_ACCENTS[idx]
}

internal fun smsPartSummaryEn(text: String): String? {
    if (text.length < 45) return null
    val isAsciiOnly = text.all { it.code in 0..127 }
    val singleLimit = if (isAsciiOnly) 160 else 70
    val multiLimit = if (isAsciiOnly) 153 else 67
    val parts = if (text.length <= singleLimit) 1 else ((text.length - 1) / multiLimit) + 1
    val remaining = if (parts == 1) singleLimit - text.length else (parts * multiLimit) - text.length
    return "$remaining left • $parts SMS"
}

@Composable
fun InboxScreen(
    uiState: PayamYarUiState,
    onRequestSmsPermission: () -> Unit,
    onRequestDefaultSmsApp: () -> Unit,
    onDismissDefaultBanner: () -> Unit,
    onMarkAllRead: () -> Unit,
    onOpenThread: (String) -> Unit,
    onOpenDetail: (Long) -> Unit,
    onCopiedFeedback: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    // When actively searching, show unified search results across all categories
    if (uiState.searchQuery.isNotBlank()) {
        LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "search_count") {
                Text(
                    text = "${uiState.allMessages.size} results found",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondary,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }
            if (uiState.allMessages.isEmpty()) {
                item(key = "search_empty") {
                    EmptyCategoryCard(
                        icon = Icons.Filled.Search,
                        accent = BrandPrimary,
                        title = "No messages found",
                        subtitle = "Try searching with a different keyword, code, or sender."
                    )
                }
            } else {
                items(uiState.allMessages, key = { "search_${it.id}" }) { sms ->
                    SearchMatchCard(sms = sms, onClick = { onOpenDetail(sms.id) })
                }
            }
            item { Spacer(modifier = Modifier.height(72.dp)) }
        }
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 88.dp)
    ) {
        // Permission banner when SMS permission is not yet granted
        if (!uiState.hasSmsPermission) {
            item(key = "sms_permission_card") {
                PermissionOnboardingCard(
                    onGrantClick = onRequestSmsPermission,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                )
            }
        }

        // Sleek dismissible Default SMS App prompt when permissions are granted
        if (uiState.hasSmsPermission && !uiState.isDefaultSmsApp && !uiState.dismissedDefaultBanner) {
            item(key = "default_sms_banner") {
                DefaultSmsPromptBanner(
                    onSetDefaultClick = onRequestDefaultSmsApp,
                    onDismiss = onDismissDefaultBanner,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }

        // Fresh OTP Quick-Copy Strip (only shown if a real OTP arrived within the last 10 minutes)
        val freshOtp = uiState.latestFreshOtp?.takeIf { PersianFormatters.isOtpFresh(it.timestamp) }
        if (freshOtp != null) {
            item(key = "fresh_otp_strip") {
                FreshOtpQuickStrip(
                    sms = freshOtp,
                    onCopiedFeedback = onCopiedFeedback,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }

        // Inbox status & 1-tap Read All row
        val filteredNoiseCount = uiState.spams.size + uiState.discounts.size
        if (uiState.hasSmsPermission && (uiState.inboxThreads.isNotEmpty() || uiState.totalUnreadCount > 0)) {
            item(key = "inbox_status_row") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (filteredNoiseCount > 0) {
                            "${uiState.inboxThreads.size} chats • $filteredNoiseCount promos filtered"
                        } else {
                            "${uiState.inboxThreads.size} conversations"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (uiState.totalUnreadCount > 0) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            onClick = onMarkAllRead,
                            shape = RoundedCornerShape(12.dp),
                            color = PersonalSky.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, PersonalSky.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("inbox_read_all_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DoneAll,
                                    contentDescription = "Mark all as read",
                                    tint = PersonalSky,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Read all (${uiState.totalUnreadCount})",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = PersonalSky
                                )
                            }
                        }
                    }
                }
            }
        }

        if (uiState.inboxThreads.isEmpty()) {
            if (uiState.hasSmsPermission && !uiState.isSyncing) {
                item(key = "inbox_empty") {
                    EmptyCategoryCard(
                        icon = Icons.AutoMirrored.Filled.Chat,
                        accent = PersonalSky,
                        title = "Your inbox is spotless",
                        subtitle = "Personal chats, deliveries, and verification codes appear here—free from spam and promos.",
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 20.dp)
                    )
                }
            }
        } else {
            items(uiState.inboxThreads, key = { "inbox_${it.senderAddress}" }) { thread ->
                NativeConversationRow(
                    thread = thread,
                    onClick = { onOpenThread(thread.senderAddress) },
                    onCopiedFeedback = onCopiedFeedback
                )
                HorizontalDivider(
                    color = ObsidianBorderSubtle,
                    thickness = 0.7.dp,
                    modifier = Modifier.padding(start = 78.dp, end = 16.dp)
                )
            }
        }
    }
}

@Composable
private fun DefaultSmsPromptBanner(
    onSetDefaultClick: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ObsidianSurface,
        border = BorderStroke(1.dp, PersonalSky.copy(alpha = 0.35f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(PersonalSky.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.MarkChatRead,
                        contentDescription = null,
                        tint = PersonalSky,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Set PayamYar as default SMS",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary
                    )
                    Text(
                        text = "Get calm chimes, silent spam filtering, and full two-way messaging",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("inbox_dismiss_default_banner")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Dismiss banner",
                        tint = TextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Button(
                onClick = onSetDefaultClick,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PersonalSky,
                    contentColor = ObsidianBackground
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 8.dp)
                    .heightIn(min = 48.dp)
                    .testTag("inbox_set_default_sms_button")
            ) {
                Text(
                    text = "Set as Default SMS App",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun NativeConversationRow(
    thread: ConversationThread,
    onClick: () -> Unit,
    onCopiedFeedback: (String) -> Unit
) {
    val latest = thread.latestMessage
    val latestCat = latest.categoryEnum
    val hasUnread = thread.unreadCount > 0
    val avatarAccent = when (latestCat) {
        SmsCategory.OTP -> OtpCyan
        SmsCategory.ORDER -> OrderViolet
        else -> senderAvatarColor(thread.senderAddress)
    }
    val initial = thread.senderName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?"
    val inlineCode = if (!latest.isOutgoing) (latest.otpCode ?: latest.trackingCode) else null
    val previewPrefix = if (latest.isOutgoing) "You: " else ""

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp)
            .testTag("inbox_thread_${thread.senderAddress}"),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Native Messenger Avatar
        Box(
            modifier = Modifier
                .size(50.dp)
                .clip(CircleShape)
                .background(avatarAccent.copy(alpha = if (hasUnread) 0.22f else 0.16f))
                .border(
                    width = if (hasUnread) 1.5.dp else 1.dp,
                    color = avatarAccent.copy(alpha = if (hasUnread) 0.65f else 0.35f),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            when (latestCat) {
                SmsCategory.OTP -> Icon(
                    imageVector = Icons.Filled.Password,
                    contentDescription = "OTP",
                    tint = OtpCyan,
                    modifier = Modifier.size(22.dp)
                )
                SmsCategory.ORDER -> Icon(
                    imageVector = Icons.Filled.LocalShipping,
                    contentDescription = "Order",
                    tint = OrderViolet,
                    modifier = Modifier.size(22.dp)
                )
                else -> Text(
                    text = initial,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = avatarAccent
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Top Line: Sender Name + Timestamp
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = thread.senderName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (hasUnread) FontWeight.Bold else FontWeight.SemiBold,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = PersianFormatters.formatRelativeTimeFa(latest.timestamp),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (hasUnread) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (hasUnread) PersonalSky else TextMuted
                )
            }

            // Preview + Unread / Message count badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = previewPrefix + latest.body.replace("\n", " "),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (hasUnread) FontWeight.Medium else FontWeight.Normal,
                    color = if (hasUnread) TextPrimary else TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (hasUnread) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .clip(CircleShape)
                            .background(PersonalSky)
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = thread.unreadCount.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = ObsidianBackground
                        )
                    }
                } else if (thread.messageCount > 1) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .clip(CircleShape)
                            .background(ObsidianSurfaceElevated)
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = thread.messageCount.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }
            }

            // Inline Smart Quick-Copy Chip when latest message has an OTP or Order delivery code
            if (!inlineCode.isNullOrBlank()) {
                val chipAccent = if (latest.otpCode != null) OtpCyan else OrderViolet
                val chipLabel = if (latest.otpCode != null) "OTP" else "Code"
                Row(
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(chipAccent.copy(alpha = 0.1f))
                        .border(1.dp, chipAccent.copy(alpha = 0.28f), RoundedCornerShape(12.dp))
                        .padding(start = 10.dp, end = 4.dp, top = 3.dp, bottom = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = chipLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = chipAccent
                    )
                    LtrMonoCodeText(
                        code = if (latest.otpCode != null) PersianFormatters.formatOtpSpaced(inlineCode) else inlineCode,
                        color = TextPrimary,
                        fontSizeSp = 13,
                        letterSpacingSp = 1f
                    )
                    QuickCopyButton(
                        textToCopy = inlineCode,
                        copyLabel = chipLabel,
                        accentColor = chipAccent,
                        onCopiedFeedback = onCopiedFeedback,
                        buttonText = "Copy",
                        testTagName = "inline_copy_${latest.id}"
                    )
                }
            }
        }
    }
}

@Composable
fun FullScreenConversationView(
    thread: ConversationThread,
    draftText: String,
    isSending: Boolean,
    onDraftChange: (String) -> Unit,
    onSendClick: () -> Unit,
    onBack: () -> Unit,
    onOpenMessageDetail: (Long) -> Unit,
    onMoveSenderToCategory: (SmsCategory) -> Unit,
    onCopiedFeedback: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    var showMenu by remember { mutableStateOf(false) }
    val avatarAccent = senderAvatarColor(thread.senderAddress)
    val initial = thread.senderName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?"
    val listState = rememberLazyListState()

    // Always scroll cleanly to the newest message when opening or sending
    LaunchedEffect(thread.senderAddress, thread.messages.size) {
        if (thread.messages.isNotEmpty()) {
            listState.scrollToItem(thread.messages.lastIndex)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBackground)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        // Native Chat Top Bar
        Surface(
            color = ObsidianSurface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("chat_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = TextPrimary
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(avatarAccent.copy(alpha = 0.16f))
                            .border(1.dp, avatarAccent.copy(alpha = 0.35f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = initial,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = avatarAccent
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 4.dp)
                    ) {
                        Text(
                            text = thread.senderName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (thread.senderAddress != thread.senderName) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = thread.senderAddress,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Box {
                        IconButton(
                            onClick = { showMenu = true },
                            modifier = Modifier.testTag("chat_more_menu_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MoreVert,
                                contentDescription = "Conversation options",
                                tint = TextSecondary
                            )
                        }
                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false },
                            containerColor = ObsidianSurfaceElevated
                        ) {
                            DropdownMenuItem(
                                text = { Text("Move sender to Spam", color = TextPrimary) },
                                leadingIcon = {
                                    Icon(Icons.Filled.Block, contentDescription = null, tint = TextSecondary)
                                },
                                onClick = {
                                    showMenu = false
                                    onMoveSenderToCategory(SmsCategory.SPAM)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Move sender to Coupons", color = DiscountAmber) },
                                onClick = {
                                    showMenu = false
                                    onMoveSenderToCategory(SmsCategory.DISCOUNT)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Move sender to Banking", color = BankDepositEmerald) },
                                onClick = {
                                    showMenu = false
                                    onMoveSenderToCategory(SmsCategory.BANKING)
                                }
                            )
                        }
                    }
                }
                HorizontalDivider(color = ObsidianBorderSubtle)
            }
        }

        // Chronological Two-Way Chat Bubbles
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(thread.messages, key = { "chat_msg_${it.id}" }) { msg ->
                ChatMessageBubble(
                    msg = msg,
                    onClick = { onOpenMessageDetail(msg.id) },
                    onCopiedFeedback = onCopiedFeedback
                )
            }
        }

        // Native Keyboard Composer Bar
        ChatComposerBar(
            text = draftText,
            onTextChange = onDraftChange,
            isSending = isSending,
            canSend = draftText.isNotBlank() && !isSending,
            onSendClick = onSendClick,
            inputTestTag = "chat_message_input",
            sendTestTag = "chat_send_button"
        )
    }
}

@Composable
private fun ChatMessageBubble(
    msg: ClassifiedSmsEntity,
    onClick: () -> Unit,
    onCopiedFeedback: (String) -> Unit
) {
    val isOutgoing = msg.isOutgoing
    val bubbleCode = if (!isOutgoing) (msg.otpCode ?: msg.promoCode ?: msg.trackingCode) else null

    // Standard LTR chat tails: outgoing on right (bottomEnd=6dp), incoming on left (bottomStart=6dp)
    val bubbleShape = if (isOutgoing) {
        RoundedCornerShape(
            topStart = 20.dp,
            topEnd = 20.dp,
            bottomStart = 20.dp,
            bottomEnd = 6.dp
        )
    } else {
        RoundedCornerShape(
            topStart = 20.dp,
            topEnd = 20.dp,
            bottomStart = 6.dp,
            bottomEnd = 20.dp
        )
    }

    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = if (isOutgoing) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Surface(
            shape = bubbleShape,
            color = if (isOutgoing) BrandPrimaryContainer else ObsidianSurfaceElevated,
            border = BorderStroke(
                width = 1.dp,
                color = if (isOutgoing) BrandPrimary.copy(alpha = 0.42f) else ObsidianBorder
            ),
            modifier = Modifier
                .fillMaxWidth(0.84f)
                .clickable(onClick = onClick)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = msg.body,
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextPrimary
                )
                if (!bubbleCode.isNullOrBlank()) {
                    val accent = categoryAccentColor(msg.categoryEnum)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(ObsidianSurface)
                            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        LtrMonoCodeText(
                            code = bubbleCode,
                            color = accent,
                            fontSizeSp = 15
                        )
                        QuickCopyButton(
                            textToCopy = bubbleCode,
                            copyLabel = "SMS Code",
                            accentColor = accent,
                            onCopiedFeedback = onCopiedFeedback,
                            buttonText = "Copy",
                            testTagName = "bubble_copy_${msg.id}"
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = PersianFormatters.formatRelativeTimeFa(msg.timestamp),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isOutgoing) BrandPrimary.copy(alpha = 0.8f) else TextMuted
                    )
                    if (isOutgoing) {
                        Icon(
                            imageVector = Icons.Filled.Done,
                            contentDescription = "Sent",
                            tint = BrandPrimary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun ChatComposerBar(
    text: String,
    onTextChange: (String) -> Unit,
    isSending: Boolean,
    canSend: Boolean,
    onSendClick: () -> Unit,
    inputTestTag: String,
    sendTestTag: String,
    modifier: Modifier = Modifier
) {
    val smsPartHint = smsPartSummaryEn(text)

    Surface(
        color = ObsidianSurface,
        border = BorderStroke(1.dp, ObsidianBorderSubtle),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (smsPartHint != null) {
                Text(
                    text = smsPartHint,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TextField(
                    value = text,
                    onValueChange = onTextChange,
                    placeholder = {
                        Text(
                            text = "Type a message...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMuted
                        )
                    },
                    maxLines = 4,
                    shape = RoundedCornerShape(24.dp),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences
                    ),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = ObsidianSurfaceElevated,
                        unfocusedContainerColor = ObsidianSurfaceElevated,
                        disabledContainerColor = ObsidianSurfaceElevated,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        disabledIndicatorColor = Color.Transparent,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        cursorColor = BrandPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .border(1.dp, ObsidianBorder, RoundedCornerShape(24.dp))
                        .testTag(inputTestTag)
                )

                Surface(
                    onClick = { if (canSend) onSendClick() },
                    enabled = canSend,
                    shape = CircleShape,
                    color = if (canSend) BrandPrimary else ObsidianSurfaceElevated,
                    border = if (canSend) null else BorderStroke(1.dp, ObsidianBorder),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag(sendTestTag)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (isSending) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = BrandPrimary,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Send SMS",
                                tint = if (canSend) ObsidianBackground else TextMuted,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FreshOtpQuickStrip(
    sms: ClassifiedSmsEntity,
    onCopiedFeedback: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ObsidianSurface,
        border = BorderStroke(1.dp, OtpCyan.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("inbox_fresh_otp_strip")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "New OTP • ${sms.serviceName ?: sms.senderName}",
                    style = MaterialTheme.typography.labelMedium,
                    color = OtpCyan,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                LtrMonoCodeText(
                    code = PersianFormatters.formatOtpSpaced(sms.otpCode.orEmpty()),
                    color = TextPrimary,
                    fontSizeSp = 21,
                    letterSpacingSp = 2.5f
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            QuickCopyButton(
                textToCopy = sms.otpCode.orEmpty(),
                copyLabel = "OTP Code",
                accentColor = OtpCyan,
                onCopiedFeedback = onCopiedFeedback,
                buttonText = "Copy",
                testTagName = "inbox_fresh_otp_copy"
            )
        }
    }
}

@Composable
private fun PermissionOnboardingCard(
    onGrantClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = ObsidianSurface,
        border = BorderStroke(1.dp, BrandPrimary.copy(alpha = 0.4f)),
        modifier = modifier
            .fillMaxWidth()
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(BrandPrimary.copy(alpha = 0.16f), Color.Transparent),
                        center = Offset(size.width * 0.15f, size.height * 0.15f),
                        radius = size.width * 0.7f
                    )
                )
            }
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(BrandPrimaryContainer)
                        .border(1.dp, BrandPrimary.copy(alpha = 0.45f), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.LockOpen,
                        contentDescription = "SMS permission",
                        tint = BrandPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column {
                    Text(
                        text = "Access your SMS inbox",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "Messages are organized 100% offline directly on your phone",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
            Button(
                onClick = onGrantClick,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = BrandPrimary,
                    contentColor = ObsidianBackground
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("grant_sms_permission_button")
            ) {
                Text(text = "Grant SMS & Contacts Access", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun SearchMatchCard(
    sms: ClassifiedSmsEntity,
    onClick: () -> Unit
) {
    val cat = sms.categoryEnum
    val accent = categoryAccentColor(cat)
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = ObsidianSurface,
        border = BorderStroke(1.dp, ObsidianBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(accent.copy(alpha = 0.16f))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(cat.shortLabelFa, style = MaterialTheme.typography.labelSmall, color = accent)
                    }
                    Text(
                        text = sms.senderName.ifBlank { sms.senderAddress },
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = PersianFormatters.formatRelativeTimeFa(sms.timestamp),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }
            Text(
                text = sms.body,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
