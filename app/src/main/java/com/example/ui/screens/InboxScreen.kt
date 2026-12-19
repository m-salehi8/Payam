package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MarkChatRead
import androidx.compose.material.icons.rounded.MarkChatUnread
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Password
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.data.local.ClassifiedSmsEntity
import com.example.data.model.SmsCategory
import com.example.sms.SmsAddressUtils
import com.example.ui.ConversationThread
import com.example.ui.PayamYarUiState
import com.example.ui.components.AnimatedSelectionCheck
import com.example.ui.components.EmptyCategoryCard
import com.example.ui.components.GroupedListRowContainer
import com.example.ui.components.LtrMonoCodeText
import com.example.ui.components.MotionTokens
import com.example.ui.components.QuickCopyButton
import com.example.ui.components.SectionLabelHeader
import com.example.ui.components.SkeletonConversationList
import com.example.ui.components.StaggeredEntrance
import com.example.ui.components.SwipeableConversationRow
import com.example.ui.components.categoryAccentColor
import com.example.ui.components.pressScale
import com.example.ui.theme.BankDepositEmerald
import com.example.ui.theme.BrandPrimary
import com.example.ui.theme.DiscountAmber
import com.example.ui.theme.LocalDisplaySettings
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.OrderViolet
import com.example.ui.theme.OtpCyan
import com.example.ui.theme.PayamYarTokens
import com.example.ui.theme.PersonalSky
import com.example.ui.theme.SelectionGreen
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.util.PersianFormatters
import kotlin.math.abs

enum class InboxSmartFilter(
    val labelEn: String,
    val labelFa: String,
    val accent: Color
) {
    ALL("All", "همه", PayamYarTokens.Colors.AccentBlue),
    PERSONAL("Personal", "شخصی", PersonalSky),
    BANKS("Banks", "بانک‌ها", BankDepositEmerald),
    OTP("OTP", "کد تایید", OtpCyan),
    PROMOTIONS("Promotions", "تخفیف و تبلیغ", DiscountAmber),
    ARCHIVED("Archived", "بایگانی", OrderViolet)
}

private val AVATAR_ACCENTS = listOf(
    PayamYarTokens.Colors.AccentBlueBright,
    PayamYarTokens.Colors.AccentPurple,
    PayamYarTokens.Colors.AccentTeal,
    PayamYarTokens.Colors.AccentAmber,
    PayamYarTokens.Colors.AccentEmerald,
    PayamYarTokens.Colors.AccentRose
)

internal fun senderAvatarColor(key: String): Color {
    val idx = abs(key.hashCode()) % AVATAR_ACCENTS.size
    return AVATAR_ACCENTS[idx]
}

internal fun smsPartSummaryEn(text: String, isRtl: Boolean = false): String? {
    if (text.length < 45) return null
    val isAsciiOnly = text.all { it.code in 0..127 }
    val singleLimit = if (isAsciiOnly) 160 else 70
    val multiLimit = if (isAsciiOnly) 153 else 67
    val parts = if (text.length <= singleLimit) 1 else ((text.length - 1) / multiLimit) + 1
    val remaining = if (parts == 1) singleLimit - text.length else (parts * multiLimit) - text.length
    return if (isRtl) {
        "$remaining کاراکتر باقی‌مانده • $parts پیامک"
    } else {
        "$remaining left • $parts SMS"
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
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
    modifier: Modifier = Modifier,
    // Presentation-layer redesign actions (optional defaults preserve full backwards compatibility)
    activeSmartFilter: InboxSmartFilter = InboxSmartFilter.ALL,
    onSelectSmartFilter: (InboxSmartFilter) -> Unit = {},
    pinnedSenders: Set<String> = emptySet(),
    archivedSenders: Set<String> = emptySet(),
    mutedSenders: Set<String> = emptySet(),
    selectedSenders: Set<String> = emptySet(),
    pendingDeletedSenders: Set<String> = emptySet(),
    onSelectSearchCategory: (SmsCategory?) -> Unit = {},
    onToggleSelectSender: (String) -> Unit = {},
    onTogglePinSender: (String) -> Unit = {},
    onToggleArchiveSender: (String) -> Unit = {},
    onDeleteSenderThread: (ConversationThread) -> Unit = {},
    onNewMessageClick: () -> Unit = {},
    onSearchClick: () -> Unit = {},
    onSelectAllVisible: (List<String>) -> Unit = {},
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null
) {
    val display = LocalDisplaySettings.current
    val isRtl = display.isRtl
    val isSelectionMode = selectedSenders.isNotEmpty()

    // 1) Active Full-Text Search Results View (debounced, category-filtered, highlighted)
    if (uiState.searchQuery.isNotBlank()) {
        val activeQuery = uiState.debouncedSearchQuery.ifBlank { uiState.searchQuery.trim() }
        val results = uiState.searchResults
        val totalMatchedCount = uiState.searchCategoryCounts.values.sum()
        val categoriesWithHits = remember(uiState.searchCategoryCounts) {
            SmsCategory.entries.filter { (uiState.searchCategoryCounts[it] ?: 0) > 0 }
        }

        LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 4.dp, bottom = 112.dp)
        ) {
            // Search Category Filter Chips
            if (categoriesWithHits.isNotEmpty()) {
                item(key = "search_category_chips", contentType = "filter_chips") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(bottom = 12.dp)
                    ) {
                        item(key = "search_cat_all") {
                            SearchCategoryFilterChip(
                                label = if (isRtl) "همه" else "All",
                                count = totalMatchedCount,
                                accent = PayamYarTokens.Colors.AccentBlue,
                                selected = uiState.searchCategoryFilter == null,
                                onClick = { onSelectSearchCategory(null) },
                                testTagName = "search_cat_all"
                            )
                        }
                        items(categoriesWithHits, key = { "search_cat_${it.name}" }) { cat ->
                            SearchCategoryFilterChip(
                                label = cat.displayShortLabel(isRtl),
                                count = uiState.searchCategoryCounts[cat] ?: 0,
                                accent = categoryAccentColor(cat),
                                selected = uiState.searchCategoryFilter == cat,
                                onClick = {
                                    onSelectSearchCategory(if (uiState.searchCategoryFilter == cat) null else cat)
                                },
                                testTagName = "search_cat_${cat.name.lowercase()}"
                            )
                        }
                    }
                }
            }

            item(key = "search_count", contentType = "section_header") {
                SectionLabelHeader(
                    title = if (isRtl) {
                        "${PersianFormatters.formatIntFa(results.size, display.usePersianDigits)} نتیجه یافت شد"
                    } else {
                        "${PersianFormatters.formatIntFa(results.size, display.usePersianDigits)} results found"
                    },
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 10.dp)
                )
            }
            if (results.isEmpty()) {
                item(key = "search_empty", contentType = "empty_card") {
                    EmptyCategoryCard(
                        icon = Icons.Rounded.Search,
                        accent = PayamYarTokens.Colors.AccentBlue,
                        title = if (isRtl) "پیامی یافت نشد" else "No messages found",
                        subtitle = if (isRtl) {
                            "کلمه کلیدی، شماره، کد یا نام فرستنده دیگری را امتحان کنید."
                        } else {
                            "Try searching with a different keyword, phone number, code, or sender."
                        },
                        actionLabel = if (uiState.searchCategoryFilter != null) {
                            if (isRtl) "نمایش همه دسته‌ها" else "Show all categories"
                        } else {
                            null
                        },
                        onAction = if (uiState.searchCategoryFilter != null) {
                            { onSelectSearchCategory(null) }
                        } else {
                            null
                        },
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            } else {
                itemsIndexed(
                    items = results,
                    key = { _, sms -> "search_msg_${sms.id}" },
                    contentType = { _, _ -> "search_row" }
                ) { idx, sms ->
                    val resolvedName = uiState.allThreadsBySender[sms.senderAddress]?.senderName
                        ?: uiState.allThreadsBySender[SmsAddressUtils.canonicalThreadKey(sms.senderAddress)]?.senderName
                        ?: sms.senderName.ifBlank { sms.senderAddress }
                    GroupedListRowContainer(
                        isFirst = idx == 0,
                        isLast = idx == results.lastIndex,
                        dividerStartPadding = 14.dp,
                        dividerEndPadding = 14.dp,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    ) {
                        SearchMatchRow(
                            sms = sms,
                            resolvedSenderName = resolvedName,
                            highlightQuery = activeQuery,
                            onClick = { onOpenThread(sms.senderAddress) },
                            onInspectDetail = { onOpenDetail(sms.id) }
                        )
                    }
                }
            }
        }
        return
    }

    // Deduplicate allThreadsBySender (indexed by both raw address and canonicalKey)
    val allThreadsSorted = remember(uiState.allThreadsBySender) {
        uiState.allThreadsBySender.values
            .distinctBy { it.canonicalKey.ifBlank { it.senderAddress } }
            .sortedByDescending { it.latestMessage.timestamp }
    }

    val filteredThreads = remember(
        uiState.inboxThreads,
        allThreadsSorted,
        activeSmartFilter,
        archivedSenders,
        pendingDeletedSenders
    ) {
        val base = when (activeSmartFilter) {
            InboxSmartFilter.ALL -> uiState.inboxThreads.filterNot { isThreadInSet(it, archivedSenders) }
            InboxSmartFilter.PERSONAL -> uiState.inboxThreads.filter {
                !isThreadInSet(it, archivedSenders) &&
                    (it.latestMessage.categoryEnum == SmsCategory.PERSONAL || it.latestMessage.isOutgoing)
            }
            InboxSmartFilter.BANKS -> allThreadsSorted.filter {
                !isThreadInSet(it, archivedSenders) &&
                    it.messages.any { m -> m.categoryEnum == SmsCategory.BANKING }
            }
            InboxSmartFilter.OTP -> allThreadsSorted.filter {
                !isThreadInSet(it, archivedSenders) &&
                    it.messages.any { m -> m.categoryEnum == SmsCategory.OTP || !m.otpCode.isNullOrBlank() }
            }
            InboxSmartFilter.PROMOTIONS -> allThreadsSorted.filter {
                !isThreadInSet(it, archivedSenders) &&
                    it.messages.any { m -> m.categoryEnum == SmsCategory.DISCOUNT || m.categoryEnum == SmsCategory.SPAM }
            }
            InboxSmartFilter.ARCHIVED -> allThreadsSorted.filter { isThreadInSet(it, archivedSenders) }
        }
        if (pendingDeletedSenders.isEmpty()) base
        else base.filterNot { isThreadInSet(it, pendingDeletedSenders) }
    }

    // Group conversations into PINNED, RECENT (last 24h), and ALL — matching the reference showcase
    val nowMs = remember(filteredThreads) { System.currentTimeMillis() }
    val recentCutoffMs = nowMs - 24L * 60L * 60L * 1000L

    val pinnedList = remember(filteredThreads, pinnedSenders) {
        filteredThreads.filter { isThreadInSet(it, pinnedSenders) || it.latestMessage.isPinned }
    }
    val pinnedKeys = remember(pinnedList) { pinnedList.map { it.canonicalKey }.toHashSet() }
    val recentList = remember(filteredThreads, pinnedKeys, recentCutoffMs) {
        filteredThreads.filter {
            it.canonicalKey !in pinnedKeys && it.latestMessage.timestamp >= recentCutoffMs
        }
    }
    val recentKeys = remember(recentList) { recentList.map { it.canonicalKey }.toHashSet() }
    val allOtherList = remember(filteredThreads, pinnedKeys, recentKeys) {
        filteredThreads.filter {
            it.canonicalKey !in pinnedKeys && it.canonicalKey !in recentKeys
        }
    }
    val visibleSenderIds = remember(filteredThreads) { filteredThreads.map { it.canonicalKey.ifBlank { it.senderAddress } } }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 4.dp, bottom = 120.dp)
    ) {
        // Showcase Primary Action Row: "+ New message" pill + Search icon button (or "Select all" chip in selection mode)
        item(key = "inbox_action_bar", contentType = "action_bar") {
            AnimatedContent(
                targetState = isSelectionMode,
                transitionSpec = {
                    (fadeIn(MotionTokens.microTween(display.reduceMotion)))
                        .togetherWith(fadeOut(MotionTokens.microTween(display.reduceMotion)))
                },
                label = "inboxActionRow",
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
            ) { selecting ->
                if (selecting) {
                    val allSelected = visibleSenderIds.isNotEmpty() &&
                        visibleSenderIds.all { it in selectedSenders }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val selectAllInteraction = remember { MutableInteractionSource() }
                        Surface(
                            onClick = { onSelectAllVisible(visibleSenderIds) },
                            interactionSource = selectAllInteraction,
                            shape = RoundedCornerShape(PayamYarTokens.Radii.Pill),
                            color = if (allSelected) SelectionGreen.copy(alpha = 0.16f) else PayamYarTokens.Colors.SurfaceElevated,
                            border = BorderStroke(
                                1.dp,
                                if (allSelected) SelectionGreen.copy(alpha = 0.50f) else PayamYarTokens.Colors.HairlineBorderStrong
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .pressScale(selectAllInteraction)
                                .testTag("selection_select_all_chip")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (allSelected) SelectionGreen else PayamYarTokens.Colors.SurfacePill
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = if (allSelected) Color(0xFF041309) else TextSecondary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                                Text(
                                    text = if (isRtl) "انتخاب همه" else "Select all",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextPrimary
                                )
                            }
                        }

                        CircularIconButton(
                            icon = Icons.Rounded.Search,
                            contentDescription = if (isRtl) "جستجو" else "Search",
                            onClick = onSearchClick,
                            testTagName = "selection_search_button"
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val newMsgInteraction = remember { MutableInteractionSource() }
                        Surface(
                            onClick = onNewMessageClick,
                            interactionSource = newMsgInteraction,
                            shape = RoundedCornerShape(PayamYarTokens.Radii.Pill),
                            color = PayamYarTokens.Colors.AccentBlue,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .pressScale(newMsgInteraction)
                                .testTag("compose_sms_pill_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 10.dp, end = 18.dp, top = 10.dp, bottom = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.22f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                                Text(
                                    text = if (isRtl) "پیام جدید" else "New message",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White
                                )
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (uiState.totalUnreadCount > 0) {
                                val readAllInteraction = remember { MutableInteractionSource() }
                                Surface(
                                    onClick = onMarkAllRead,
                                    interactionSource = readAllInteraction,
                                    shape = RoundedCornerShape(PayamYarTokens.Radii.Pill),
                                    color = PayamYarTokens.Colors.SurfaceCard,
                                    border = BorderStroke(1.dp, PayamYarTokens.Colors.HairlineBorder),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .pressScale(readAllInteraction)
                                        .testTag("inbox_read_all_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DoneAll,
                                            contentDescription = "Mark all as read",
                                            tint = PayamYarTokens.Colors.AccentBlueBright,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = PersianFormatters.formatIntFa(
                                                uiState.totalUnreadCount,
                                                display.usePersianDigits
                                            ),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = PayamYarTokens.Colors.AccentBlueBright
                                        )
                                    }
                                }
                            }
                            CircularIconButton(
                                icon = Icons.Rounded.Search,
                                contentDescription = if (isRtl) "جستجوی پیام‌ها" else "Search messages",
                                onClick = onSearchClick,
                                testTagName = "inbox_search_circle_button"
                            )
                        }
                    }
                }
            }
        }

        // Horizontally scrollable Smart Category Chips
        if (!isSelectionMode) {
            item(key = "smart_category_chips", contentType = "filter_chips") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(bottom = 16.dp)
                ) {
                    val chips = if (archivedSenders.isNotEmpty()) {
                        InboxSmartFilter.entries
                    } else {
                        InboxSmartFilter.entries.filter { it != InboxSmartFilter.ARCHIVED }
                    }
                    items(chips, key = { "chip_${it.name}" }) { chip ->
                        SmartCategoryChip(
                            filter = chip,
                            selected = activeSmartFilter == chip,
                            onClick = { onSelectSmartFilter(chip) }
                        )
                    }
                }
            }
        }

        // Permission banner when SMS permission is not yet granted
        if (!uiState.hasSmsPermission) {
            item(key = "sms_permission_card", contentType = "banner") {
                PermissionOnboardingCard(
                    onGrantClick = onRequestSmsPermission,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
                )
            }
        }

        // Sleek dismissible Default SMS App prompt when permissions are granted
        if (uiState.hasSmsPermission && !uiState.isDefaultSmsApp && !uiState.dismissedDefaultBanner) {
            item(key = "default_sms_banner", contentType = "banner") {
                DefaultSmsPromptBanner(
                    onSetDefaultClick = onRequestDefaultSmsApp,
                    onDismiss = onDismissDefaultBanner,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
                )
            }
        }

        // Fresh OTP Quick-Copy Strip (shown when a real OTP arrived within the last 10 minutes)
        val freshOtp = uiState.latestFreshOtp?.takeIf { PersianFormatters.isOtpFresh(it.timestamp, nowMs) }
        if (freshOtp != null && !isSelectionMode) {
            item(key = "fresh_otp_strip", contentType = "otp_strip") {
                FreshOtpQuickStrip(
                    sms = freshOtp,
                    onCopiedFeedback = onCopiedFeedback,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
                )
            }
        }

        // Skeleton Shimmer Loader when syncing with empty data
        if (uiState.isSyncing && filteredThreads.isEmpty()) {
            item(key = "inbox_skeleton") {
                SkeletonConversationList()
            }
        } else if (filteredThreads.isEmpty()) {
            item(key = "inbox_empty") {
                EmptyCategoryCard(
                    icon = Icons.AutoMirrored.Rounded.Chat,
                    accent = PayamYarTokens.Colors.AccentBlue,
                    title = when {
                        activeSmartFilter == InboxSmartFilter.ARCHIVED ->
                            if (isRtl) "بایگانی خالی است" else "No archived chats"
                        activeSmartFilter != InboxSmartFilter.ALL ->
                            if (isRtl) "پیامی در این دسته نیست" else "Nothing in ${activeSmartFilter.labelEn}"
                        else ->
                            if (isRtl) "صندوق پیام شما مرتب است" else "Your inbox is spotless"
                    },
                    subtitle = if (isRtl) {
                        "گفتگوهای شخصی، کدهای تایید و پیام‌های مهم اینجا بدون شلوغی نمایش داده می‌شوند."
                    } else {
                        "Personal chats, deliveries, and verification codes appear here—calm, quiet, and clutter-free."
                    },
                    actionLabel = if (activeSmartFilter != InboxSmartFilter.ALL) {
                        if (isRtl) "نمایش همه پیام‌ها" else "Show all messages"
                    } else {
                        null
                    },
                    onAction = if (activeSmartFilter != InboxSmartFilter.ALL) {
                        { onSelectSmartFilter(InboxSmartFilter.ALL) }
                    } else {
                        null
                    },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        } else {
            // Truly virtualized Grouped Section 1: PINNED
            if (pinnedList.isNotEmpty()) {
                conversationSectionItems(
                    sectionKey = "pinned",
                    sectionTitle = if (isRtl) "سنجاق‌شده" else "PINNED",
                    threads = pinnedList,
                    staggerOffset = 0,
                    nowMs = nowMs,
                    isSelectionMode = isSelectionMode,
                    selectedSenders = selectedSenders,
                    pinnedSenders = pinnedSenders,
                    mutedSenders = mutedSenders,
                    onOpenThread = onOpenThread,
                    onToggleSelect = onToggleSelectSender,
                    onTogglePin = onTogglePinSender,
                    onToggleArchive = onToggleArchiveSender,
                    onDeleteThread = onDeleteSenderThread,
                    onCopiedFeedback = onCopiedFeedback,
                    sharedTransitionScope = sharedTransitionScope,
                    animatedVisibilityScope = animatedVisibilityScope
                )
            }

            // Truly virtualized Grouped Section 2: RECENT (Last 24 hours)
            if (recentList.isNotEmpty()) {
                conversationSectionItems(
                    sectionKey = "recent",
                    sectionTitle = if (isRtl) "اخیر" else "RECENT",
                    threads = recentList,
                    staggerOffset = pinnedList.size,
                    nowMs = nowMs,
                    isSelectionMode = isSelectionMode,
                    selectedSenders = selectedSenders,
                    pinnedSenders = pinnedSenders,
                    mutedSenders = mutedSenders,
                    onOpenThread = onOpenThread,
                    onToggleSelect = onToggleSelectSender,
                    onTogglePin = onTogglePinSender,
                    onToggleArchive = onToggleArchiveSender,
                    onDeleteThread = onDeleteSenderThread,
                    onCopiedFeedback = onCopiedFeedback,
                    sharedTransitionScope = sharedTransitionScope,
                    animatedVisibilityScope = animatedVisibilityScope
                )
            }

            // Truly virtualized Grouped Section 3: ALL
            if (allOtherList.isNotEmpty()) {
                conversationSectionItems(
                    sectionKey = "all",
                    sectionTitle = if (isRtl) "همه پیام‌ها" else "ALL",
                    threads = allOtherList,
                    staggerOffset = pinnedList.size + recentList.size,
                    nowMs = nowMs,
                    isSelectionMode = isSelectionMode,
                    selectedSenders = selectedSenders,
                    pinnedSenders = pinnedSenders,
                    mutedSenders = mutedSenders,
                    onOpenThread = onOpenThread,
                    onToggleSelect = onToggleSelectSender,
                    onTogglePin = onTogglePinSender,
                    onToggleArchive = onToggleArchiveSender,
                    onDeleteThread = onDeleteSenderThread,
                    onCopiedFeedback = onCopiedFeedback,
                    sharedTransitionScope = sharedTransitionScope,
                    animatedVisibilityScope = animatedVisibilityScope
                )
            }
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
private fun LazyListScope.conversationSectionItems(
    sectionKey: String,
    sectionTitle: String,
    threads: List<ConversationThread>,
    staggerOffset: Int,
    nowMs: Long,
    isSelectionMode: Boolean,
    selectedSenders: Set<String>,
    pinnedSenders: Set<String>,
    mutedSenders: Set<String>,
    onOpenThread: (String) -> Unit,
    onToggleSelect: (String) -> Unit,
    onTogglePin: (String) -> Unit,
    onToggleArchive: (String) -> Unit,
    onDeleteThread: (ConversationThread) -> Unit,
    onCopiedFeedback: (String) -> Unit,
    sharedTransitionScope: SharedTransitionScope?,
    animatedVisibilityScope: AnimatedVisibilityScope?
) {
    item(key = "section_header_$sectionKey", contentType = "section_header") {
        SectionLabelHeader(
            title = sectionTitle,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 10.dp)
        )
    }
    itemsIndexed(
        items = threads,
        key = { _, thread -> "${sectionKey}_${thread.canonicalKey.ifBlank { thread.senderAddress }}" },
        contentType = { _, _ -> "conversation_row" }
    ) { idx, thread ->
        val isFirst = idx == 0
        val isLast = idx == threads.lastIndex
        val threadKey = thread.canonicalKey.ifBlank { thread.senderAddress }
        val isSelected = isThreadInSet(thread, selectedSenders)
        val isPinned = isThreadInSet(thread, pinnedSenders) || thread.latestMessage.isPinned
        val isMuted = isThreadInSet(thread, mutedSenders)

        GroupedListRowContainer(
            isFirst = isFirst,
            isLast = isLast,
            modifier = Modifier.padding(
                start = 16.dp,
                end = 16.dp,
                bottom = if (isLast) 16.dp else 0.dp
            )
        ) {
            StaggeredEntrance(index = staggerOffset + idx) {
                SwipeableConversationRow(
                    enabled = !isSelectionMode,
                    isPinned = isPinned,
                    onSwipePin = { onTogglePin(threadKey) },
                    onSwipeArchive = { onToggleArchive(threadKey) },
                    onSwipeDelete = { onDeleteThread(thread) }
                ) {
                    NativeConversationRow(
                        thread = thread,
                        nowMs = nowMs,
                        isSelectionMode = isSelectionMode,
                        isSelected = isSelected,
                        isPinned = isPinned,
                        isMuted = isMuted,
                        onClick = {
                            if (isSelectionMode) {
                                onToggleSelect(threadKey)
                            } else {
                                onOpenThread(thread.senderAddress)
                            }
                        },
                        onLongClick = { onToggleSelect(threadKey) },
                        onCopiedFeedback = onCopiedFeedback,
                        sharedTransitionScope = sharedTransitionScope,
                        animatedVisibilityScope = animatedVisibilityScope
                    )
                }
            }
        }
    }
}

private fun isThreadInSet(thread: ConversationThread, set: Set<String>): Boolean {
    if (set.isEmpty()) return false
    return thread.canonicalKey in set || thread.senderAddress in set
}

@Composable
private fun SearchCategoryFilterChip(
    label: String,
    count: Int,
    accent: Color,
    selected: Boolean,
    onClick: () -> Unit,
    testTagName: String
) {
    val display = LocalDisplaySettings.current
    val interactionSource = remember { MutableInteractionSource() }
    val bgColor by animateColorAsState(
        targetValue = if (selected) accent.copy(alpha = 0.22f) else PayamYarTokens.Colors.SurfaceCard,
        animationSpec = MotionTokens.microTween(display.reduceMotion),
        label = "searchCatBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) accent.copy(alpha = 0.58f) else PayamYarTokens.Colors.HairlineBorder,
        animationSpec = MotionTokens.microTween(display.reduceMotion),
        label = "searchCatBorder"
    )
    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(PayamYarTokens.Radii.Pill),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .pressScale(interactionSource)
            .testTag(testTagName)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) TextPrimary else TextSecondary
            )
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (selected) accent.copy(alpha = 0.28f) else PayamYarTokens.Colors.SurfaceElevated)
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = PersianFormatters.formatIntFa(count, display.usePersianDigits),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) accent else TextMuted
                )
            }
        }
    }
}

@Composable
private fun SmartCategoryChip(
    filter: InboxSmartFilter,
    selected: Boolean,
    onClick: () -> Unit
) {
    val display = LocalDisplaySettings.current
    val interactionSource = remember { MutableInteractionSource() }
    val bgColor by animateColorAsState(
        targetValue = if (selected) {
            filter.accent.copy(alpha = 0.20f)
        } else {
            PayamYarTokens.Colors.SurfaceCard
        },
        animationSpec = MotionTokens.microTween(display.reduceMotion),
        label = "chipBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) {
            filter.accent.copy(alpha = 0.55f)
        } else {
            PayamYarTokens.Colors.HairlineBorder
        },
        animationSpec = MotionTokens.microTween(display.reduceMotion),
        label = "chipBorder"
    )
    val chipIcon: ImageVector? = when (filter) {
        InboxSmartFilter.ALL -> null
        InboxSmartFilter.PERSONAL -> Icons.Rounded.Person
        InboxSmartFilter.BANKS -> Icons.Rounded.AccountBalance
        InboxSmartFilter.OTP -> Icons.Rounded.Password
        InboxSmartFilter.PROMOTIONS -> Icons.Rounded.LocalOffer
        InboxSmartFilter.ARCHIVED -> Icons.Rounded.Archive
    }

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(PayamYarTokens.Radii.Pill),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .pressScale(interactionSource)
            .testTag("smart_filter_${filter.name.lowercase()}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (chipIcon != null) {
                Icon(
                    imageVector = chipIcon,
                    contentDescription = null,
                    tint = if (selected) filter.accent else TextMuted,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = if (display.isRtl) filter.labelFa else filter.labelEn,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) TextPrimary else TextSecondary
            )
        }
    }
}

@Composable
internal fun CircularIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    testTagName: String,
    tint: Color = TextPrimary,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = CircleShape,
        color = PayamYarTokens.Colors.SurfaceCard,
        border = BorderStroke(1.dp, PayamYarTokens.Colors.HairlineBorder),
        modifier = modifier
            .size(48.dp)
            .pressScale(interactionSource)
            .testTag(testTagName)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(21.dp)
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalSharedTransitionApi::class)
@Composable
private fun NativeConversationRow(
    thread: ConversationThread,
    nowMs: Long,
    isSelectionMode: Boolean,
    isSelected: Boolean,
    isPinned: Boolean,
    isMuted: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onCopiedFeedback: (String) -> Unit,
    sharedTransitionScope: SharedTransitionScope?,
    animatedVisibilityScope: AnimatedVisibilityScope?
) {
    val display = LocalDisplaySettings.current
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }

    val latest = thread.latestMessage
    val latestCat = latest.categoryEnum
    val hasUnread = thread.unreadCount > 0
    val avatarAccent = when (latestCat) {
        SmsCategory.OTP -> OtpCyan
        SmsCategory.ORDER -> OrderViolet
        SmsCategory.BANKING -> BankDepositEmerald
        SmsCategory.DISCOUNT -> DiscountAmber
        else -> senderAvatarColor(thread.senderAddress)
    }
    val avatarInitials = remember(thread.senderName) {
        PersianFormatters.extractAvatarInitials(thread.senderName)
    }
    val inlineCode = if (!latest.isOutgoing && !isSelectionMode) {
        latest.otpCode ?: latest.trackingCode
    } else {
        null
    }
    val hasDraft = !thread.draftText.isNullOrBlank()
    val previewPrefix = if (latest.isOutgoing) {
        if (display.isRtl) "شما: " else "You: "
    } else {
        ""
    }
    val rowBg by animateColorAsState(
        targetValue = if (isSelected) {
            PayamYarTokens.Colors.AccentBlue.copy(alpha = 0.12f)
        } else {
            PayamYarTokens.Colors.SurfaceCard
        },
        animationSpec = MotionTokens.microTween(display.reduceMotion),
        label = "rowSelectBg"
    )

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

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pressScale(interactionSource, pressedScale = 0.985f)
            .background(rowBg)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongClick()
                }
            )
            .padding(horizontal = 14.dp, vertical = 13.dp)
            .testTag("inbox_thread_${thread.senderAddress}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Animated selection check circle pops in on selection mode
        AnimatedVisibility(
            visible = isSelectionMode,
            enter = fadeIn(MotionTokens.microTween(display.reduceMotion)),
            exit = fadeOut(MotionTokens.microTween(display.reduceMotion))
        ) {
            AnimatedSelectionCheck(selected = isSelected)
        }

        // Round contact avatar or category icon
        Box(
            modifier = avatarSharedModifier
                .size(44.dp)
                .clip(CircleShape)
                .background(avatarAccent.copy(alpha = if (hasUnread) 0.22f else 0.14f))
                .border(
                    width = if (hasUnread) 1.5.dp else 1.dp,
                    color = avatarAccent.copy(alpha = if (hasUnread) 0.60f else 0.26f),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            when (latestCat) {
                SmsCategory.OTP -> Icon(
                    imageVector = Icons.Rounded.Password,
                    contentDescription = "OTP",
                    tint = OtpCyan,
                    modifier = Modifier.size(20.dp)
                )
                SmsCategory.ORDER -> Icon(
                    imageVector = Icons.Rounded.LocalShipping,
                    contentDescription = "Order",
                    tint = OrderViolet,
                    modifier = Modifier.size(20.dp)
                )
                SmsCategory.BANKING -> Icon(
                    imageVector = Icons.Rounded.AccountBalance,
                    contentDescription = "Bank",
                    tint = BankDepositEmerald,
                    modifier = Modifier.size(20.dp)
                )
                SmsCategory.DISCOUNT -> Icon(
                    imageVector = Icons.Rounded.LocalOffer,
                    contentDescription = "Promo",
                    tint = DiscountAmber,
                    modifier = Modifier.size(20.dp)
                )
                else -> if (avatarInitials.isNotEmpty()) {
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
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            // Top Line: Contact Name + status icons + time
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val displaySenderName = remember(thread.senderName, display.usePersianDigits) {
                    if (SmsAddressUtils.isPhoneLike(thread.senderName)) {
                        PersianFormatters.isolateLtr(
                            PersianFormatters.formatDigits(thread.senderName, display.usePersianDigits)
                        )
                    } else {
                        thread.senderName
                    }
                }
                val formattedRowTime = remember(
                    latest.timestamp,
                    display.isRtl,
                    display.useJalaliCalendar,
                    display.usePersianDigits,
                    nowMs / 60_000L
                ) {
                    PersianFormatters.formatRowTime(
                        timestamp = latest.timestamp,
                        isRtl = display.isRtl,
                        useJalali = display.useJalaliCalendar,
                        usePersianDigits = display.usePersianDigits,
                        now = nowMs
                    )
                }
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = displaySenderName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = if (hasUnread) FontWeight.Bold else FontWeight.SemiBold,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = titleSharedModifier.weight(1f, fill = false)
                    )
                    if (isPinned) {
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = if (display.isRtl) "سنجاق‌شده" else "Pinned",
                            tint = PayamYarTokens.Colors.AccentBlueBright,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    if (isMuted) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsOff,
                            contentDescription = if (display.isRtl) "بی‌صدا" else "Muted",
                            tint = TextMuted,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = formattedRowTime,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (hasUnread) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (hasUnread) PayamYarTokens.Colors.AccentBlueBright else TextMuted
                )
            }

            // Bottom Line: Draft indicator OR One-line muted preview + unread badge/dot
            val previewAnnotated = remember(hasDraft, thread.draftText, previewPrefix, latest.body, display.isRtl) {
                if (hasDraft) {
                    buildAnnotatedString {
                        withStyle(SpanStyle(color = DiscountAmber, fontWeight = FontWeight.SemiBold)) {
                            append(if (display.isRtl) "پیش‌نویس: " else "Draft: ")
                        }
                        append(thread.draftText.orEmpty().replace("\n", " "))
                    }
                } else {
                    buildAnnotatedString {
                        append(previewPrefix + latest.body.replace("\n", " "))
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = previewAnnotated,
                    style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Content),
                    fontWeight = if (hasUnread) FontWeight.Medium else FontWeight.Normal,
                    color = if (hasUnread || hasDraft) TextPrimary.copy(alpha = 0.88f) else TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (hasUnread) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(PayamYarTokens.Colors.AccentBlue)
                            .padding(horizontal = 7.dp, vertical = 2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = PersianFormatters.formatIntFa(
                                thread.unreadCount,
                                display.usePersianDigits
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }

            // Inline Smart Quick-Copy Chip when latest message has an OTP or Order delivery code
            if (!inlineCode.isNullOrBlank()) {
                val chipAccent = if (latest.otpCode != null) OtpCyan else OrderViolet
                val chipLabel = if (latest.otpCode != null) {
                    if (display.isRtl) "کد تایید" else "OTP"
                } else {
                    if (display.isRtl) "کد رهگیری" else "Code"
                }
                Row(
                    modifier = Modifier
                        .padding(top = 5.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(chipAccent.copy(alpha = 0.10f))
                        .border(1.dp, chipAccent.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                        .padding(start = 10.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = chipLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = chipAccent
                    )
                    LtrMonoCodeText(
                        code = if (latest.otpCode != null) {
                            PersianFormatters.formatOtpSpaced(inlineCode)
                        } else {
                            inlineCode
                        },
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

/**
 * Floating bottom action bar that slides up smoothly during Selection Mode
 * (Pin, Mute, Archive, Delete).
 */
@Composable
fun SelectionActionBottomBar(
    visible: Boolean,
    allPinned: Boolean,
    allMuted: Boolean,
    allArchived: Boolean,
    onPin: () -> Unit,
    onMute: () -> Unit,
    onArchive: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    anyUnread: Boolean = true,
    onToggleReadStatus: (() -> Unit)? = null
) {
    val display = LocalDisplaySettings.current
    val isRtl = display.isRtl
    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(
            animationSpec = MotionTokens.standardSpring(display.reduceMotion),
            initialOffsetY = { it }
        ) + fadeIn(MotionTokens.microTween(display.reduceMotion)),
        exit = slideOutVertically(
            animationSpec = MotionTokens.standardSpring(display.reduceMotion),
            targetOffsetY = { it }
        ) + fadeOut(MotionTokens.microTween(display.reduceMotion)),
        modifier = modifier
    ) {
        Surface(
            shape = RoundedCornerShape(PayamYarTokens.Radii.FloatingBar),
            color = PayamYarTokens.Colors.SurfaceFloatingBar,
            border = BorderStroke(1.dp, PayamYarTokens.Colors.HairlineBorderStrong),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onToggleReadStatus != null) {
                    SelectionBarAction(
                        icon = if (anyUnread) Icons.Rounded.MarkChatRead else Icons.Rounded.MarkChatUnread,
                        label = if (isRtl) {
                            if (anyUnread) "خوانده" else "نخوانده"
                        } else {
                            if (anyUnread) "Read" else "Unread"
                        },
                        tint = SelectionGreen,
                        onClick = onToggleReadStatus,
                        testTagName = "selection_action_read_toggle"
                    )
                }
                SelectionBarAction(
                    icon = Icons.Rounded.PushPin,
                    label = if (isRtl) (if (allPinned) "برداشتن" else "سنجاق") else (if (allPinned) "Unpin" else "Pin"),
                    tint = PayamYarTokens.Colors.AccentBlueBright,
                    onClick = onPin,
                    testTagName = "selection_action_pin"
                )
                SelectionBarAction(
                    icon = Icons.Rounded.NotificationsOff,
                    label = if (isRtl) (if (allMuted) "باصدا" else "بی‌صدا") else (if (allMuted) "Unmute" else "Mute"),
                    tint = PayamYarTokens.Colors.AccentViolet,
                    onClick = onMute,
                    testTagName = "selection_action_mute"
                )
                SelectionBarAction(
                    icon = if (allArchived) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
                    label = if (isRtl) (if (allArchived) "بازیابی" else "بایگانی") else (if (allArchived) "Unarchive" else "Archive"),
                    tint = PayamYarTokens.Colors.AccentAmber,
                    onClick = onArchive,
                    testTagName = "selection_action_archive"
                )
                SelectionBarAction(
                    icon = Icons.Rounded.DeleteOutline,
                    label = if (isRtl) "حذف" else "Delete",
                    tint = PayamYarTokens.Colors.AccentRose,
                    onClick = onDelete,
                    testTagName = "selection_action_delete"
                )
            }
        }
    }
}

@Composable
private fun SelectionBarAction(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
    testTagName: String
) {
    val interactionSource = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        color = Color.Transparent,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .pressScale(interactionSource)
            .testTag(testTagName)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(21.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextPrimary
            )
        }
    }
}

@Composable
private fun DefaultSmsPromptBanner(
    onSetDefaultClick: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isRtl = LocalDisplaySettings.current.isRtl
    val interactionSource = remember { MutableInteractionSource() }
    Surface(
        shape = RoundedCornerShape(PayamYarTokens.Radii.Card),
        color = PayamYarTokens.Colors.SurfaceCard,
        border = BorderStroke(1.dp, PayamYarTokens.Colors.AccentBlue.copy(alpha = 0.35f)),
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
                        .clip(CircleShape)
                        .background(PayamYarTokens.Colors.AccentBlueSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MarkChatRead,
                        contentDescription = null,
                        tint = PayamYarTokens.Colors.AccentBlueBright,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isRtl) "تنظیم پیام‌یار به‌عنوان پیامک پیش‌فرض" else "Set PayamYar as default SMS",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary
                    )
                    Text(
                        text = if (isRtl) {
                            "اعلان آرام، فیلتر بی‌صدای تبلیغات و ارسال و دریافت کامل پیامک"
                        } else {
                            "Calm chimes, silent spam filtering, and full two-way messaging"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("inbox_dismiss_default_banner")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = if (isRtl) "بستن" else "Dismiss banner",
                        tint = TextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Button(
                onClick = onSetDefaultClick,
                interactionSource = interactionSource,
                shape = RoundedCornerShape(PayamYarTokens.Radii.Pill),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PayamYarTokens.Colors.AccentBlue,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 8.dp)
                    .heightIn(min = 48.dp)
                    .pressScale(interactionSource)
                    .testTag("inbox_set_default_sms_button")
            ) {
                Text(
                    text = if (isRtl) "انتخاب به‌عنوان برنامه پیش‌فرض پیامک" else "Set as Default SMS App",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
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
    val display = LocalDisplaySettings.current
    Surface(
        shape = RoundedCornerShape(PayamYarTokens.Radii.Card),
        color = PayamYarTokens.Colors.SurfaceCard,
        border = BorderStroke(1.dp, OtpCyan.copy(alpha = 0.42f)),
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
                    text = (if (display.isRtl) "کد تایید جدید • " else "New OTP • ") + (sms.serviceName ?: sms.senderName),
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
    val isRtl = LocalDisplaySettings.current.isRtl
    val interactionSource = remember { MutableInteractionSource() }
    Surface(
        shape = RoundedCornerShape(PayamYarTokens.Radii.CardLarge),
        color = PayamYarTokens.Colors.SurfaceCard,
        border = BorderStroke(1.dp, PayamYarTokens.Colors.AccentBlue.copy(alpha = 0.42f)),
        modifier = modifier
            .fillMaxWidth()
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(PayamYarTokens.Colors.AccentBlue.copy(alpha = 0.16f), Color.Transparent),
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
                        .clip(CircleShape)
                        .background(PayamYarTokens.Colors.AccentBlueSoft)
                        .border(1.dp, PayamYarTokens.Colors.AccentBlue.copy(alpha = 0.45f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LockOpen,
                        contentDescription = if (isRtl) "مجوز پیامک" else "SMS permission",
                        tint = PayamYarTokens.Colors.AccentBlueBright,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column {
                    Text(
                        text = if (isRtl) "دسترسی به صندوق پیامک" else "Access your SMS inbox",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = if (isRtl) {
                            "پیام‌ها کاملاً آفلاین و امن روی گوشی شما دسته‌بندی می‌شوند"
                        } else {
                            "Messages are organized 100% offline directly on your phone"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
            Button(
                onClick = onGrantClick,
                interactionSource = interactionSource,
                shape = RoundedCornerShape(PayamYarTokens.Radii.Pill),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PayamYarTokens.Colors.AccentBlue,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .pressScale(interactionSource)
                    .testTag("grant_sms_permission_button")
            ) {
                Text(
                    text = if (isRtl) "اعطای دسترسی پیامک و مخاطبین" else "Grant SMS & Contacts Access",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun SearchMatchRow(
    sms: ClassifiedSmsEntity,
    resolvedSenderName: String,
    highlightQuery: String,
    onClick: () -> Unit,
    onInspectDetail: () -> Unit
) {
    val display = LocalDisplaySettings.current
    val cat = sms.categoryEnum
    val accent = categoryAccentColor(cat)
    val interactionSource = remember { MutableInteractionSource() }
    val rawSender = resolvedSenderName.ifBlank { sms.senderAddress }
    val displaySender = remember(rawSender, display.usePersianDigits) {
        if (SmsAddressUtils.isPhoneLike(rawSender)) {
            PersianFormatters.isolateLtr(PersianFormatters.formatDigits(rawSender, display.usePersianDigits))
        } else {
            rawSender
        }
    }
    val highlightBg = PayamYarTokens.Colors.AccentBlue.copy(alpha = 0.28f)
    val highlightedSender = remember(displaySender, highlightQuery) {
        PersianFormatters.buildHighlightedText(
            text = displaySender,
            query = highlightQuery,
            highlightBg = highlightBg,
            highlightColor = TextPrimary
        )
    }
    val highlightedBody = remember(sms.body, highlightQuery) {
        PersianFormatters.buildHighlightedText(
            text = sms.body.replace("\n", " "),
            query = highlightQuery,
            highlightBg = highlightBg,
            highlightColor = TextPrimary
        )
    }
    val rowTime = remember(sms.timestamp, display.isRtl, display.useJalaliCalendar, display.usePersianDigits) {
        PersianFormatters.formatRowTime(
            timestamp = sms.timestamp,
            isRtl = display.isRtl,
            useJalali = display.useJalaliCalendar,
            usePersianDigits = display.usePersianDigits
        )
    }
    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        color = Color.Transparent,
        modifier = Modifier
            .fillMaxWidth()
            .pressScale(interactionSource, pressedScale = 0.985f)
            .testTag("search_result_${sms.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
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
                            Text(
                                cat.displayShortLabel(display.isRtl),
                                style = MaterialTheme.typography.labelSmall,
                                color = accent
                            )
                        }
                        Text(
                            text = highlightedSender,
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = rowTime,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
                Text(
                    text = highlightedBody,
                    style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Content),
                    color = TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onInspectDetail,
                modifier = Modifier.testTag("search_result_info_${sms.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = if (display.isRtl) "جزئیات پیام" else "Message details",
                    tint = TextMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
