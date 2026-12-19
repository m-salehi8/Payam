package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MarkChatUnread
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SimCard
import androidx.compose.material.icons.rounded.Unarchive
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
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.local.ClassifiedSmsEntity
import com.example.data.model.SmsCategory
import com.example.sms.SimSlotInfo
import com.example.sms.SmsAddressUtils
import com.example.ui.ConversationThread
import com.example.ui.components.LtrMonoCodeText
import com.example.ui.components.MotionTokens
import com.example.ui.components.TypingWaveIndicator
import com.example.ui.components.pressScale
import com.example.ui.theme.BankDepositEmerald
import com.example.ui.theme.BankWithdrawalRose
import com.example.ui.theme.DiscountAmber
import com.example.ui.theme.LocalDisplaySettings
import com.example.ui.theme.MidnightGradientBackdrop
import com.example.ui.theme.OtpCyan
import com.example.ui.theme.PayamYarTokens
import com.example.ui.theme.SelectionGreen
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.util.DetectedMessageEntity
import com.example.ui.util.MessageEntityType
import com.example.ui.util.PersianFormatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class DeliveryStatus {
    SENDING,
    SENT,
    FAILED
}

@Immutable
private data class ChatRowUiModel(
    val msg: ClassifiedSmsEntity,
    val showDatePill: Boolean,
    val datePillLabel: String,
    val isGroupedWithPrev: Boolean,
    val isLastInGroup: Boolean,
    val clockTime: String
)

private const val GROUP_WINDOW_MS = 5L * 60L * 1000L

@OptIn(ExperimentalSharedTransitionApi::class)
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
    modifier: Modifier = Modifier,
    isPinned: Boolean = false,
    isMuted: Boolean = false,
    isArchived: Boolean = false,
    failedDraftBody: String? = null,
    onRetrySend: ((String) -> Unit)? = null,
    onTogglePin: (() -> Unit)? = null,
    onToggleMute: (() -> Unit)? = null,
    onToggleArchive: (() -> Unit)? = null,
    onMarkUnread: (() -> Unit)? = null,
    availableSims: List<SimSlotInfo> = emptyList(),
    selectedSimSubscriptionId: Int? = null,
    onSelectSim: (Int) -> Unit = {},
    showEnableDualSimPrompt: Boolean = false,
    onRequestPhoneStatePermission: () -> Unit = {},
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val display = LocalDisplaySettings.current
    val isRtl = display.isRtl
    var showMenu by remember { mutableStateOf(false) }
    var showQuickAttach by remember { mutableStateOf(false) }
    var dismissedAddContactBar by remember(thread.canonicalKey) { mutableStateOf(false) }

    val avatarAccent = senderAvatarColor(thread.senderAddress)
    val avatarInitials = remember(thread.senderName) {
        PersianFormatters.extractAvatarInitials(thread.senderName)
    }
    val canAddToContacts = !thread.isSavedContact && SmsAddressUtils.isPhoneLike(thread.senderAddress)
    val listState = rememberLazyListState()
    val density = LocalDensity.current
    val imeBottomPx = WindowInsets.ime.getBottom(density)

    // Precompute date separators, consecutive grouping & clock strings once when messages change
    // so LazyColumn scrolling performs zero Calendar/SimpleDateFormat allocations.
    val chatRows = remember(
        thread.messages,
        display.isRtl,
        display.useJalaliCalendar,
        display.usePersianDigits
    ) {
        val nowMs = System.currentTimeMillis()
        thread.messages.mapIndexed { index, msg ->
            val prev = thread.messages.getOrNull(index - 1)
            val next = thread.messages.getOrNull(index + 1)
            val showDatePill = prev == null || !PersianFormatters.isSameDay(prev.timestamp, msg.timestamp)
            val isGroupedWithPrev = !showDatePill &&
                prev != null &&
                prev.isOutgoing == msg.isOutgoing &&
                (msg.timestamp - prev.timestamp) in 0L..GROUP_WINDOW_MS
            val isLastInGroup = next == null ||
                !PersianFormatters.isSameDay(msg.timestamp, next.timestamp) ||
                next.isOutgoing != msg.isOutgoing ||
                (next.timestamp - msg.timestamp) !in 0L..GROUP_WINDOW_MS
            ChatRowUiModel(
                msg = msg,
                showDatePill = showDatePill,
                datePillLabel = if (showDatePill) {
                    PersianFormatters.formatDateSeparator(
                        timestamp = msg.timestamp,
                        isRtl = display.isRtl,
                        useJalali = display.useJalaliCalendar,
                        usePersianDigits = display.usePersianDigits,
                        now = nowMs
                    )
                } else {
                    ""
                },
                isGroupedWithPrev = isGroupedWithPrev,
                isLastInGroup = isLastInGroup,
                clockTime = if (isLastInGroup) {
                    PersianFormatters.formatClockTime(msg.timestamp, display.usePersianDigits)
                } else {
                    ""
                }
            )
        }
    }

    val totalItemsCount = chatRows.size +
        (if (isSending) 1 else 0) +
        (if (!failedDraftBody.isNullOrBlank() && onRetrySend != null && !isSending) 1 else 0)
    val lastMessageId = thread.messages.lastOrNull()?.id

    // Snap immediately to bottom on first open; smoothly animate on new messages / sending / retry
    var hasInitiallyScrolled by remember(thread.senderAddress) { mutableStateOf(false) }
    LaunchedEffect(thread.senderAddress, totalItemsCount, lastMessageId) {
        if (totalItemsCount > 0) {
            val targetIdx = (totalItemsCount - 1).coerceAtLeast(0)
            if (!hasInitiallyScrolled || display.reduceMotion) {
                listState.scrollToItem(targetIdx)
                hasInitiallyScrolled = true
            } else {
                listState.animateScrollToItem(targetIdx)
            }
        }
    }

    // Keep newest message visible when the soft keyboard opens while user is near the bottom
    LaunchedEffect(imeBottomPx) {
        if (imeBottomPx > 0 && totalItemsCount > 0) {
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            if (lastVisible >= (totalItemsCount - 4).coerceAtLeast(0)) {
                val targetIdx = (totalItemsCount - 1).coerceAtLeast(0)
                if (display.reduceMotion) {
                    listState.scrollToItem(targetIdx)
                } else {
                    listState.animateScrollToItem(targetIdx)
                }
            }
        }
    }

    val avatarSharedModifier = if (sharedTransitionScope != null && animatedVisibilityScope != null) {
        with(sharedTransitionScope) {
            Modifier.sharedElement(
                sharedContentState = rememberSharedContentState(key = "avatar_${thread.senderAddress}"),
                animatedVisibilityScope = animatedVisibilityScope
            )
        }
    } else {
        Modifier
    }

    val titleSharedModifier = if (sharedTransitionScope != null && animatedVisibilityScope != null) {
        with(sharedTransitionScope) {
            Modifier.sharedBounds(
                sharedContentState = rememberSharedContentState(key = "title_${thread.senderAddress}"),
                animatedVisibilityScope = animatedVisibilityScope
            )
        }
    } else {
        Modifier
    }

    val displayHeaderName = remember(thread.senderName, display.usePersianDigits) {
        if (SmsAddressUtils.isPhoneLike(thread.senderName)) {
            PersianFormatters.isolateLtr(
                PersianFormatters.formatDigits(thread.senderName, display.usePersianDigits)
            )
        } else {
            thread.senderName
        }
    }

    MidnightGradientBackdrop(
        ambientAccent = avatarAccent,
        showTopGlow = true,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.ime.only(WindowInsetsSides.Bottom))
        ) {
            // Minimal translucent dark chat header extending cleanly behind status bar
            Surface(
                color = PayamYarTokens.Colors.SurfaceCard.copy(alpha = 0.88f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.statusBarsPadding()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("chat_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = if (isRtl) "بازگشت" else "Back",
                                tint = TextPrimary
                            )
                        }

                        Box(
                            modifier = avatarSharedModifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(avatarAccent.copy(alpha = 0.18f))
                                .border(1.dp, avatarAccent.copy(alpha = 0.42f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            if (avatarInitials.isNotEmpty()) {
                                Text(
                                    text = avatarInitials,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = avatarAccent,
                                    maxLines = 1
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Person,
                                    contentDescription = null,
                                    tint = avatarAccent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 2.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = displayHeaderName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = titleSharedModifier.weight(1f, fill = false)
                                )
                                if (isPinned) {
                                    Icon(
                                        imageVector = Icons.Rounded.PushPin,
                                        contentDescription = "Pinned",
                                        tint = PayamYarTokens.Colors.AccentBlueBright,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                                if (isMuted) {
                                    Icon(
                                        imageVector = Icons.Rounded.NotificationsOff,
                                        contentDescription = "Muted",
                                        tint = TextMuted,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                            if (thread.senderAddress != thread.senderName) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(
                                        text = PersianFormatters.formatDigits(
                                            thread.senderAddress,
                                            display.usePersianDigits
                                        ),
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
                                    imageVector = Icons.Rounded.MoreVert,
                                    contentDescription = "Conversation options",
                                    tint = TextSecondary
                                )
                            }
                            DropdownMenu(
                                expanded = showMenu,
                                onDismissRequest = { showMenu = false },
                                containerColor = PayamYarTokens.Colors.SurfaceElevated
                            ) {
                                if (onTogglePin != null) {
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = if (isRtl) {
                                                    if (isPinned) "برداشتن سنجاق" else "سنجاق کردن گفتگو"
                                                } else {
                                                    if (isPinned) "Unpin conversation" else "Pin conversation"
                                                },
                                                color = TextPrimary
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Rounded.PushPin,
                                                contentDescription = null,
                                                tint = PayamYarTokens.Colors.AccentBlueBright
                                            )
                                        },
                                        onClick = {
                                            showMenu = false
                                            onTogglePin()
                                        }
                                    )
                                }
                                if (onToggleMute != null) {
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = if (isRtl) {
                                                    if (isMuted) "فعال‌سازی اعلان" else "بی‌صدا کردن اعلان"
                                                } else {
                                                    if (isMuted) "Unmute notifications" else "Mute notifications"
                                                },
                                                color = TextPrimary
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Rounded.NotificationsOff,
                                                contentDescription = null,
                                                tint = TextSecondary
                                            )
                                        },
                                        onClick = {
                                            showMenu = false
                                            onToggleMute()
                                        }
                                    )
                                }
                                if (canAddToContacts) {
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = if (isRtl) "افزودن به مخاطبین" else "Add to contacts",
                                                color = TextPrimary
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Rounded.PersonAdd,
                                                contentDescription = null,
                                                tint = PayamYarTokens.Colors.AccentBlueBright
                                            )
                                        },
                                        onClick = {
                                            showMenu = false
                                            PersianFormatters.openAddToContacts(context, thread.senderAddress)
                                        }
                                    )
                                }
                                if (onMarkUnread != null && thread.messages.any { !it.isOutgoing }) {
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = if (isRtl) "علامت‌گذاری خوانده‌نشده" else "Mark as unread",
                                                color = TextPrimary
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Rounded.MarkChatUnread,
                                                contentDescription = null,
                                                tint = PayamYarTokens.Colors.AccentBlueBright
                                            )
                                        },
                                        onClick = {
                                            showMenu = false
                                            onMarkUnread()
                                        }
                                    )
                                }
                                if (onToggleArchive != null) {
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = if (isRtl) {
                                                    if (isArchived) "خروج از بایگانی" else "بایگانی گفتگو"
                                                } else {
                                                    if (isArchived) "Unarchive conversation" else "Archive conversation"
                                                },
                                                color = TextPrimary
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = if (isArchived) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
                                                contentDescription = null,
                                                tint = DiscountAmber
                                            )
                                        },
                                        onClick = {
                                            showMenu = false
                                            onToggleArchive()
                                        }
                                    )
                                }
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            if (isRtl) "انتقال فرستنده به هرزنامه" else "Move sender to Spam",
                                            color = TextPrimary
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.Block, contentDescription = null, tint = TextSecondary)
                                    },
                                    onClick = {
                                        showMenu = false
                                        onMoveSenderToCategory(SmsCategory.SPAM)
                                    }
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            if (isRtl) "انتقال فرستنده به تخفیف‌ها" else "Move sender to Coupons",
                                            color = DiscountAmber
                                        )
                                    },
                                    onClick = {
                                        showMenu = false
                                        onMoveSenderToCategory(SmsCategory.DISCOUNT)
                                    }
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            if (isRtl) "انتقال فرستنده به بانکی" else "Move sender to Banking",
                                            color = BankDepositEmerald
                                        )
                                    },
                                    onClick = {
                                        showMenu = false
                                        onMoveSenderToCategory(SmsCategory.BANKING)
                                    }
                                )
                            }
                        }
                    }
                    // Sleek quick "Add to Contacts" strip for unknown real phone numbers
                    AnimatedVisibility(visible = canAddToContacts && !dismissedAddContactBar) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(PayamYarTokens.Colors.AccentBlue.copy(alpha = 0.08f))
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PersonAdd,
                                    contentDescription = null,
                                    tint = PayamYarTokens.Colors.AccentBlueBright,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (isRtl) "شماره ناشناس است" else "Unknown number",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Surface(
                                    onClick = {
                                        PersianFormatters.openAddToContacts(context, thread.senderAddress)
                                    },
                                    shape = RoundedCornerShape(PayamYarTokens.Radii.Pill),
                                    color = PayamYarTokens.Colors.AccentBlue.copy(alpha = 0.18f),
                                    border = BorderStroke(1.dp, PayamYarTokens.Colors.AccentBlue.copy(alpha = 0.42f)),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("chat_add_to_contacts_button")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = if (isRtl) "افزودن به مخاطبین" else "Add to Contacts",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = PayamYarTokens.Colors.AccentBlueBright
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { dismissedAddContactBar = true },
                                    modifier = Modifier.testTag("chat_dismiss_add_contact_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Done,
                                        contentDescription = if (isRtl) "بستن" else "Dismiss",
                                        tint = TextMuted,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = PayamYarTokens.Colors.HairlineDivider, thickness = 0.8.dp)
                }
            }

            // Chronological Two-Way Chat Bubbles with Date Separator Pills & Grouped Consecutive Tails
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp)
            ) {
                itemsIndexed(
                    items = chatRows,
                    key = { _, row -> "chat_msg_${row.msg.id}" },
                    contentType = { _, _ -> "chat_bubble" }
                ) { index, row ->
                    if (row.showDatePill) {
                        DateSeparatorPill(
                            label = row.datePillLabel,
                            modifier = Modifier.padding(top = if (index == 0) 2.dp else 14.dp, bottom = 10.dp)
                        )
                    } else if (!row.isGroupedWithPrev) {
                        Spacer(modifier = Modifier.height(10.dp))
                    } else {
                        Spacer(modifier = Modifier.height(3.dp))
                    }

                    ChatMessageBubble(
                        msg = row.msg,
                        isLastInGroup = row.isLastInGroup,
                        clockTime = row.clockTime,
                        deliveryStatus = DeliveryStatus.SENT,
                        animateEntrance = index >= (chatRows.size - 2).coerceAtLeast(0),
                        onClick = { onOpenMessageDetail(row.msg.id) },
                        onCopiedFeedback = onCopiedFeedback
                    )
                }

                // Live optimistic sending indicator bubble (shows wave + sending status)
                if (isSending) {
                    item(key = "chat_sending_indicator") {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TypingWaveIndicator(
                                dotColor = Color.White.copy(alpha = 0.85f),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(PayamYarTokens.Radii.Pill))
                                    .background(PayamYarTokens.Colors.SentBubble.copy(alpha = 0.85f))
                            )
                        }
                    }
                }

                // Failed delivery bubble with one-tap Retry button if the last send attempt failed
                if (!failedDraftBody.isNullOrBlank() && onRetrySend != null && !isSending) {
                    item(key = "chat_failed_bubble") {
                        Spacer(modifier = Modifier.height(10.dp))
                        FailedOutgoingBubble(
                            body = failedDraftBody,
                            onRetry = { onRetrySend(failedDraftBody) }
                        )
                    }
                }
            }

            // Optional Quick Reply / Snippet bar toggled from Attach icon
            AnimatedVisibility(
                visible = showQuickAttach,
                enter = fadeIn(MotionTokens.microTween(display.reduceMotion)),
                exit = fadeOut(MotionTokens.microTween(display.reduceMotion))
            ) {
                val quickReplies = if (isRtl) {
                    listOf("باشه، ممنون!", "الان تماس می‌گیرم", "رسیدم")
                } else {
                    listOf("Sounds good!", "I'll call you shortly", "On my way")
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    quickReplies.forEach { reply ->
                        val chipInt = remember { MutableInteractionSource() }
                        Surface(
                            onClick = {
                                onDraftChange(if (draftText.isBlank()) reply else "$draftText $reply")
                                showQuickAttach = false
                            },
                            interactionSource = chipInt,
                            shape = RoundedCornerShape(PayamYarTokens.Radii.Pill),
                            color = PayamYarTokens.Colors.SurfaceElevated,
                            border = BorderStroke(1.dp, PayamYarTokens.Colors.HairlineBorder),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .pressScale(chipInt)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = reply,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextPrimary
                                )
                            }
                        }
                    }
                }
            }

            // Bottom Rounded Pill Composer with Dual-SIM Selector & Morphing Send Button
            ChatComposerBar(
                text = draftText,
                onTextChange = onDraftChange,
                isSending = isSending,
                canSend = draftText.isNotBlank() && !isSending,
                onSendClick = onSendClick,
                onAttachClick = { showQuickAttach = !showQuickAttach },
                availableSims = availableSims,
                selectedSimSubscriptionId = selectedSimSubscriptionId,
                onSelectSim = onSelectSim,
                showEnableDualSimPrompt = showEnableDualSimPrompt,
                onRequestPhoneStatePermission = onRequestPhoneStatePermission,
                inputTestTag = "chat_message_input",
                sendTestTag = "chat_send_button"
            )
        }
    }
}

@Composable
private fun DateSeparatorPill(
    label: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(PayamYarTokens.Radii.Pill),
            color = PayamYarTokens.Colors.SurfaceCard.copy(alpha = 0.90f),
            border = BorderStroke(1.dp, PayamYarTokens.Colors.HairlineBorder)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChatMessageBubble(
    msg: ClassifiedSmsEntity,
    isLastInGroup: Boolean,
    clockTime: String,
    deliveryStatus: DeliveryStatus,
    animateEntrance: Boolean,
    onClick: () -> Unit,
    onCopiedFeedback: (String) -> Unit
) {
    val display = LocalDisplaySettings.current
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val isOutgoing = msg.isOutgoing

    // Spring-in animation from bottom (scale 0.9 -> 1, fade in) for newly arrived/sent bubbles
    val initialShiftPx = remember(density) { with(density) { 18.dp.toPx() } }
    val animScale = remember { Animatable(if (animateEntrance && !display.reduceMotion) 0.90f else 1f) }
    val animAlpha = remember { Animatable(if (animateEntrance && !display.reduceMotion) 0f else 1f) }
    val animOffsetY = remember { Animatable(if (animateEntrance && !display.reduceMotion) initialShiftPx else 0f) }

    LaunchedEffect(msg.id) {
        if (animateEntrance && !display.reduceMotion) {
            launch {
                animScale.animateTo(1f, MotionTokens.standardSpring(false))
            }
            launch {
                animOffsetY.animateTo(0f, MotionTokens.standardSpring(false))
            }
            launch {
                animAlpha.animateTo(1f, tween(220, easing = FastOutSlowInEasing))
            }
        }
    }

    // Offload regex entity extraction off the main UI thread so scrolling stays jank-free
    val detectedEntities by produceState<List<DetectedMessageEntity>>(
        initialValue = emptyList(),
        key1 = msg.id,
        key2 = msg.body,
        key3 = display.isRtl to display.usePersianDigits
    ) {
        value = if (isOutgoing) {
            emptyList()
        } else {
            withContext(Dispatchers.Default) {
                PersianFormatters.extractMessageEntities(
                    sms = msg,
                    isRtl = display.isRtl,
                    usePersianDigits = display.usePersianDigits
                )
            }
        }
    }

    // Tail (6dp corner) ONLY on the last bubble of a consecutive group!
    // Uses start/end corners so Compose automatically mirrors tails in RTL mode.
    val bubbleShape = RoundedCornerShape(
        topStart = PayamYarTokens.Radii.Bubble,
        topEnd = PayamYarTokens.Radii.Bubble,
        bottomStart = if (!isOutgoing && isLastInGroup) PayamYarTokens.Radii.BubbleTail else PayamYarTokens.Radii.Bubble,
        bottomEnd = if (isOutgoing && isLastInGroup) PayamYarTokens.Radii.BubbleTail else PayamYarTokens.Radii.Bubble
    )

    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = animScale.value
                scaleY = animScale.value
                alpha = animAlpha.value
                translationY = animOffsetY.value
            },
        contentAlignment = if (isOutgoing) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Column(
            horizontalAlignment = if (isOutgoing) Alignment.End else Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.widthIn(max = 310.dp)
        ) {
            Surface(
                shape = bubbleShape,
                color = if (isOutgoing) {
                    PayamYarTokens.Colors.SentBubble
                } else {
                    PayamYarTokens.Colors.ReceivedBubble
                },
                border = if (isOutgoing) {
                    null
                } else {
                    BorderStroke(1.dp, PayamYarTokens.Colors.HairlineBorder)
                },
                modifier = Modifier
                    .pressScale(interactionSource, pressedScale = 0.98f)
                    .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = msg.body,
                        style = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Content),
                        color = if (isOutgoing) {
                            PayamYarTokens.Colors.SentBubbleText
                        } else {
                            PayamYarTokens.Colors.ReceivedBubbleText
                        }
                    )

                    if (isLastInGroup && clockTime.isNotEmpty()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Text(
                                text = clockTime,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isOutgoing) {
                                    Color.White.copy(alpha = 0.78f)
                                } else {
                                    TextMuted
                                }
                            )
                            if (isOutgoing) {
                                DeliveryStatusIcon(
                                    status = deliveryStatus,
                                    tint = Color.White.copy(alpha = 0.90f)
                                )
                            }
                        }
                    }
                }
            }

            // Tappable highlighted entity chips (OTP one-tap copy, links, phones, amounts)
            if (detectedEntities.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    detectedEntities.forEach { entity ->
                        SmartEntityChip(
                            entity = entity,
                            onTap = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                when (entity.type) {
                                    MessageEntityType.OTP -> {
                                        PersianFormatters.copyToClipboard(context, "OTP", entity.value)
                                        onCopiedFeedback(
                                            if (display.isRtl) {
                                                "کپی شد: ${PersianFormatters.isolateLtr(entity.value)}"
                                            } else {
                                                "Copied ${entity.value}"
                                            }
                                        )
                                    }
                                    MessageEntityType.AMOUNT -> {
                                        PersianFormatters.copyToClipboard(context, "Amount", entity.value)
                                        onCopiedFeedback(
                                            if (display.isRtl) "مبلغ کپی شد" else "Copied ${entity.displayText}"
                                        )
                                    }
                                    MessageEntityType.LINK -> {
                                        PersianFormatters.openUrl(context, entity.value)
                                    }
                                    MessageEntityType.PHONE -> {
                                        PersianFormatters.openDialer(context, entity.value)
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SmartEntityChip(
    entity: DetectedMessageEntity,
    onTap: () -> Unit
) {
    val display = LocalDisplaySettings.current
    var justCopied by remember { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }

    LaunchedEffect(justCopied) {
        if (justCopied) {
            delay(1500L)
            justCopied = false
        }
    }

    val (accent, icon) = when (entity.type) {
        MessageEntityType.OTP -> OtpCyan to Icons.Rounded.ContentCopy
        MessageEntityType.LINK -> PayamYarTokens.Colors.AccentBlueBright to Icons.Rounded.Link
        MessageEntityType.PHONE -> SelectionGreen to Icons.Rounded.Call
        MessageEntityType.AMOUNT -> DiscountAmber to Icons.Rounded.Payments
    }

    val activeAccent by animateColorAsState(
        targetValue = if (justCopied) SelectionGreen else accent,
        animationSpec = MotionTokens.microTween(display.reduceMotion),
        label = "entityChipAccent"
    )

    Surface(
        onClick = {
            if (entity.type == MessageEntityType.OTP || entity.type == MessageEntityType.AMOUNT) {
                justCopied = true
            }
            onTap()
        },
        interactionSource = interactionSource,
        shape = RoundedCornerShape(12.dp),
        color = activeAccent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, activeAccent.copy(alpha = 0.36f)),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .pressScale(interactionSource)
            .testTag("entity_chip_${entity.type.name.lowercase()}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = if (justCopied) Icons.Rounded.Check else icon,
                contentDescription = entity.label,
                tint = activeAccent,
                modifier = Modifier.size(15.dp)
            )
            if (entity.type == MessageEntityType.OTP) {
                LtrMonoCodeText(
                    code = if (justCopied) {
                        if (display.isRtl) "کپی شد" else "Copied"
                    } else {
                        entity.displayText
                    },
                    color = TextPrimary,
                    fontSizeSp = 13,
                    letterSpacingSp = 1.2f
                )
            } else {
                Text(
                    text = if (justCopied) {
                        if (display.isRtl) "کپی شد" else "Copied"
                    } else {
                        entity.displayText
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun DeliveryStatusIcon(
    status: DeliveryStatus,
    tint: Color
) {
    when (status) {
        DeliveryStatus.SENDING -> Icon(
            imageVector = Icons.Rounded.Schedule,
            contentDescription = "Sending",
            tint = tint.copy(alpha = 0.7f),
            modifier = Modifier.size(13.dp)
        )
        DeliveryStatus.SENT -> Icon(
            imageVector = Icons.Rounded.DoneAll,
            contentDescription = "Sent",
            tint = tint,
            modifier = Modifier.size(14.dp)
        )
        DeliveryStatus.FAILED -> Icon(
            imageVector = Icons.Rounded.ErrorOutline,
            contentDescription = "Failed",
            tint = BankWithdrawalRose,
            modifier = Modifier.size(14.dp)
        )
    }
}

@Composable
private fun FailedOutgoingBubble(
    body: String,
    onRetry: () -> Unit
) {
    val display = LocalDisplaySettings.current
    val retryInteraction = remember { MutableInteractionSource() }
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = PayamYarTokens.Radii.Bubble,
                topEnd = PayamYarTokens.Radii.Bubble,
                bottomStart = PayamYarTokens.Radii.Bubble,
                bottomEnd = PayamYarTokens.Radii.BubbleTail
            ),
            color = BankWithdrawalRose.copy(alpha = 0.16f),
            border = BorderStroke(1.dp, BankWithdrawalRose.copy(alpha = 0.48f)),
            modifier = Modifier.widthIn(max = 300.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Content),
                    color = TextPrimary
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DeliveryStatusIcon(status = DeliveryStatus.FAILED, tint = BankWithdrawalRose)
                    Text(
                        text = if (display.isRtl) "ارسال ناموفق" else "Failed to send",
                        style = MaterialTheme.typography.labelSmall,
                        color = BankWithdrawalRose
                    )
                }
            }
        }
        Surface(
            onClick = onRetry,
            interactionSource = retryInteraction,
            shape = RoundedCornerShape(PayamYarTokens.Radii.Pill),
            color = BankWithdrawalRose.copy(alpha = 0.20f),
            border = BorderStroke(1.dp, BankWithdrawalRose.copy(alpha = 0.48f)),
            modifier = Modifier
                .heightIn(min = 48.dp)
                .pressScale(retryInteraction)
                .testTag("chat_retry_send_button")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "Retry",
                    tint = BankWithdrawalRose,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = if (display.isRtl) "تلاش مجدد" else "Retry",
                    style = MaterialTheme.typography.labelMedium,
                    color = BankWithdrawalRose
                )
            }
        }
    }
}

/**
 * Showcase bottom composer pill:
 * - Attach / quick-snippet icon
 * - Rounded dark input pill with 1px white@8% hairline border
 * - Send button that smoothly morphs from mic/plus icon into vivid electric blue send arrow when text is entered
 */
@Composable
internal fun ChatComposerBar(
    text: String,
    onTextChange: (String) -> Unit,
    isSending: Boolean,
    canSend: Boolean,
    onSendClick: () -> Unit,
    inputTestTag: String,
    sendTestTag: String,
    modifier: Modifier = Modifier,
    onAttachClick: (() -> Unit)? = null,
    availableSims: List<SimSlotInfo> = emptyList(),
    selectedSimSubscriptionId: Int? = null,
    onSelectSim: (Int) -> Unit = {},
    showEnableDualSimPrompt: Boolean = false,
    onRequestPhoneStatePermission: () -> Unit = {}
) {
    val display = LocalDisplaySettings.current
    val isRtl = display.isRtl
    val smsPartHint = remember(text, isRtl) { smsPartSummaryEn(text, isRtl) }
    val hasText = text.isNotBlank()
    var showSimMenu by remember { mutableStateOf(false) }

    val activeSim = remember(availableSims, selectedSimSubscriptionId) {
        availableSims.firstOrNull { it.subscriptionId == selectedSimSubscriptionId }
            ?: availableSims.firstOrNull { it.isDefaultSms }
            ?: availableSims.firstOrNull()
    }
    val showSimStrip = availableSims.size >= 2 || (availableSims.isEmpty() && showEnableDualSimPrompt)

    val sendBg by animateColorAsState(
        targetValue = if (canSend) {
            PayamYarTokens.Colors.AccentBlue
        } else {
            PayamYarTokens.Colors.SurfaceElevated
        },
        animationSpec = MotionTokens.standardSpring(display.reduceMotion),
        label = "sendBtnBg"
    )
    val sendInteraction = remember { MutableInteractionSource() }

    Surface(
        color = PayamYarTokens.Colors.SurfaceCard.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, PayamYarTokens.Colors.HairlineDivider),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars.exclude(WindowInsets.ime))
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (showSimStrip || smsPartHint != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (availableSims.size >= 2 && activeSim != null) {
                        Box {
                            val simAccent = if (activeSim.slotIndex == 0) {
                                PayamYarTokens.Colors.AccentBlueBright
                            } else {
                                BankDepositEmerald
                            }
                            Surface(
                                onClick = { showSimMenu = true },
                                shape = RoundedCornerShape(PayamYarTokens.Radii.Pill),
                                color = simAccent.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, simAccent.copy(alpha = 0.36f)),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("composer_sim_selector")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SimCard,
                                        contentDescription = if (isRtl) "انتخاب سیم‌کارت" else "Select SIM",
                                        tint = simAccent,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = PersianFormatters.formatDigits(
                                            activeSim.compactLabel(isRtl),
                                            display.usePersianDigits
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = null,
                                        tint = TextSecondary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                            DropdownMenu(
                                expanded = showSimMenu,
                                onDismissRequest = { showSimMenu = false },
                                containerColor = PayamYarTokens.Colors.SurfaceElevated
                            ) {
                                availableSims.forEach { sim ->
                                    val isCurrent = sim.subscriptionId == activeSim.subscriptionId
                                    val tint = if (sim.slotIndex == 0) {
                                        PayamYarTokens.Colors.AccentBlueBright
                                    } else {
                                        BankDepositEmerald
                                    }
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = PersianFormatters.formatDigits(
                                                    sim.compactLabel(isRtl),
                                                    display.usePersianDigits
                                                ),
                                                color = TextPrimary,
                                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.SimCard,
                                                contentDescription = null,
                                                tint = tint
                                            )
                                        },
                                        trailingIcon = if (isCurrent) {
                                            {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = null,
                                                    tint = SelectionGreen,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        } else {
                                            null
                                        },
                                        onClick = {
                                            showSimMenu = false
                                            onSelectSim(sim.subscriptionId)
                                        }
                                    )
                                }
                            }
                        }
                    } else if (availableSims.isEmpty() && showEnableDualSimPrompt) {
                        Surface(
                            onClick = onRequestPhoneStatePermission,
                            shape = RoundedCornerShape(PayamYarTokens.Radii.Pill),
                            color = PayamYarTokens.Colors.SurfaceElevated,
                            border = BorderStroke(1.dp, PayamYarTokens.Colors.HairlineBorder),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("composer_enable_sim_selector")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SimCard,
                                    contentDescription = null,
                                    tint = TextSecondary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = if (isRtl) "انتخاب سیم‌کارت" else "Select SIM",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.width(1.dp))
                    }

                    if (smsPartHint != null) {
                        Text(
                            text = PersianFormatters.formatDigits(smsPartHint, display.usePersianDigits),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted,
                            modifier = Modifier.padding(horizontal = 6.dp)
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (onAttachClick != null) {
                    val attachInteraction = remember { MutableInteractionSource() }
                    Surface(
                        onClick = onAttachClick,
                        interactionSource = attachInteraction,
                        shape = CircleShape,
                        color = PayamYarTokens.Colors.SurfaceElevated,
                        border = BorderStroke(1.dp, PayamYarTokens.Colors.HairlineBorder),
                        modifier = Modifier
                            .size(48.dp)
                            .pressScale(attachInteraction)
                            .testTag("chat_attach_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.AttachFile,
                                contentDescription = if (display.isRtl) "پاسخ سریع" else "Quick replies",
                                tint = TextSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                TextField(
                    value = text,
                    onValueChange = onTextChange,
                    placeholder = {
                        Text(
                            text = if (display.isRtl) "پیامی بنویسید..." else "Message...",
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
                        focusedContainerColor = PayamYarTokens.Colors.SurfaceElevated,
                        unfocusedContainerColor = PayamYarTokens.Colors.SurfaceElevated,
                        disabledContainerColor = PayamYarTokens.Colors.SurfaceElevated,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        disabledIndicatorColor = Color.Transparent,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        cursorColor = PayamYarTokens.Colors.AccentBlueBright
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .border(
                            width = 1.dp,
                            color = if (hasText) {
                                PayamYarTokens.Colors.AccentBlue.copy(alpha = 0.42f)
                            } else {
                                PayamYarTokens.Colors.HairlineBorder
                            },
                            shape = RoundedCornerShape(24.dp)
                        )
                        .testTag(inputTestTag)
                )

                // Morphing Send / Mic-Plus Action Button
                Surface(
                    onClick = {
                        if (canSend) {
                            onSendClick()
                        } else {
                            onAttachClick?.invoke()
                        }
                    },
                    interactionSource = sendInteraction,
                    shape = CircleShape,
                    color = sendBg,
                    border = if (canSend) null else BorderStroke(1.dp, PayamYarTokens.Colors.HairlineBorder),
                    modifier = Modifier
                        .size(48.dp)
                        .pressScale(sendInteraction)
                        .testTag(sendTestTag)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (isSending) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                        } else {
                            AnimatedContent(
                                targetState = hasText,
                                transitionSpec = {
                                    (scaleIn(
                                        initialScale = 0.65f,
                                        animationSpec = MotionTokens.standardSpring(display.reduceMotion)
                                    ) + fadeIn(MotionTokens.microTween(display.reduceMotion)))
                                        .togetherWith(
                                            scaleOut(
                                                targetScale = 0.65f,
                                                animationSpec = MotionTokens.microTween(display.reduceMotion)
                                            ) + fadeOut(MotionTokens.microTween(display.reduceMotion))
                                        )
                                },
                                label = "composerSendMorph"
                            ) { readyToSend ->
                                if (readyToSend) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Send,
                                        contentDescription = if (display.isRtl) "ارسال پیام" else "Send SMS",
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = if (onAttachClick != null) Icons.Rounded.Mic else Icons.Rounded.Add,
                                        contentDescription = if (display.isRtl) "گزینه‌ها" else "More",
                                        tint = TextSecondary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
