package com.example.ui

import android.Manifest
import android.content.Context
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material.icons.outlined.Password
import androidx.compose.material.icons.outlined.Report
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.Password
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Report
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.SmsCategory
import com.example.sms.DefaultSmsRoleHelper
import com.example.ui.components.MotionTokens
import com.example.ui.components.SettingsBottomSheet
import com.example.ui.components.SmsDetailBottomSheet
import com.example.ui.components.TestSmsDialog
import com.example.ui.components.pressScale
import com.example.ui.screens.BankingScreen
import com.example.ui.screens.CircularIconButton
import com.example.ui.screens.DiscountsScreen
import com.example.ui.screens.FullScreenConversationView
import com.example.ui.screens.InboxScreen
import com.example.ui.screens.InboxSmartFilter
import com.example.ui.screens.NewMessageScreen
import com.example.ui.screens.OtpAndOrdersScreen
import com.example.ui.screens.SelectionActionBottomBar
import com.example.ui.screens.SpamScreen
import com.example.ui.theme.BankDepositEmerald
import com.example.ui.theme.DiscountAmber
import com.example.ui.theme.DisplaySettings
import com.example.ui.theme.LocalDisplaySettings
import com.example.ui.theme.MidnightGradientBackdrop
import com.example.ui.theme.OtpCyan
import com.example.ui.theme.PayamYarTheme
import com.example.ui.theme.PayamYarTokens
import com.example.ui.theme.PersonalSky
import com.example.ui.theme.SpamSlate
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.util.PersianFormatters
import kotlinx.coroutines.launch

private const val UI_PREFS_NAME = "payamyar_ui_prefs"
private const val KEY_RTL = "ui_rtl"
private const val KEY_PERSIAN_DIGITS = "ui_persian_digits"
private const val KEY_JALALI = "ui_jalali"
private const val KEY_REDUCE_MOTION = "ui_reduce_motion"
private const val KEY_PINNED_SENDERS = "ui_pinned_senders"
private const val KEY_ARCHIVED_SENDERS = "ui_archived_senders"
private const val KEY_MUTED_SENDERS = "ui_muted_senders"

private sealed interface ActiveScreen {
    data object Workspace : ActiveScreen
    data object NewMessage : ActiveScreen
    data class Thread(val senderAddress: String) : ActiveScreen
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalSharedTransitionApi::class)
@Composable
fun PayamYarApp(viewModel: SmsViewModel) {
    val context = LocalContext.current
    val uiPrefs = remember(context) {
        context.getSharedPreferences(UI_PREFS_NAME, Context.MODE_PRIVATE)
    }

    // Presentation-layer display & thread organization preferences (does not alter domain data flow)
    var displaySettings by remember {
        mutableStateOf(
            DisplaySettings(
                isRtl = uiPrefs.getBoolean(KEY_RTL, false),
                usePersianDigits = uiPrefs.getBoolean(KEY_PERSIAN_DIGITS, false),
                useJalaliCalendar = uiPrefs.getBoolean(KEY_JALALI, false),
                reduceMotion = uiPrefs.getBoolean(KEY_REDUCE_MOTION, false)
            )
        )
    }
    var pinnedSenders by remember {
        mutableStateOf(uiPrefs.getStringSet(KEY_PINNED_SENDERS, emptySet())?.toSet() ?: emptySet())
    }
    var archivedSenders by remember {
        mutableStateOf(uiPrefs.getStringSet(KEY_ARCHIVED_SENDERS, emptySet())?.toSet() ?: emptySet())
    }
    var mutedSenders by remember {
        mutableStateOf(uiPrefs.getStringSet(KEY_MUTED_SENDERS, emptySet())?.toSet() ?: emptySet())
    }
    var selectedSenders by remember { mutableStateOf<Set<String>>(emptySet()) }
    var activeSmartFilter by remember { mutableStateOf(InboxSmartFilter.ALL) }
    var lastFailedDraftBySender by remember { mutableStateOf<Map<String, String>>(emptyMap()) }

    val updateDisplaySettings: (DisplaySettings) -> Unit = { updated ->
        displaySettings = updated
        uiPrefs.edit()
            .putBoolean(KEY_RTL, updated.isRtl)
            .putBoolean(KEY_PERSIAN_DIGITS, updated.usePersianDigits)
            .putBoolean(KEY_JALALI, updated.useJalaliCalendar)
            .putBoolean(KEY_REDUCE_MOTION, updated.reduceMotion)
            .apply()
    }

    val saveSenderSets: (Set<String>, Set<String>, Set<String>) -> Unit = { pinned, archived, muted ->
        pinnedSenders = pinned
        archivedSenders = archived
        mutedSenders = muted
        uiPrefs.edit()
            .putStringSet(KEY_PINNED_SENDERS, pinned)
            .putStringSet(KEY_ARCHIVED_SENDERS, archived)
            .putStringSet(KEY_MUTED_SENDERS, muted)
            .apply()
    }

    PayamYarTheme(displaySettings = displaySettings) {
        PayamYarAppContent(
            viewModel = viewModel,
            displaySettings = displaySettings,
            onUpdateDisplaySettings = updateDisplaySettings,
            pinnedSenders = pinnedSenders,
            archivedSenders = archivedSenders,
            mutedSenders = mutedSenders,
            selectedSenders = selectedSenders,
            activeSmartFilter = activeSmartFilter,
            lastFailedDraftBySender = lastFailedDraftBySender,
            onUpdateSenderSets = saveSenderSets,
            onUpdateSelectedSenders = { selectedSenders = it },
            onSelectSmartFilter = { activeSmartFilter = it },
            onUpdateFailedDraft = { sender, body ->
                lastFailedDraftBySender = if (body == null) {
                    lastFailedDraftBySender - sender
                } else {
                    lastFailedDraftBySender + (sender to body)
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalSharedTransitionApi::class)
@Composable
private fun PayamYarAppContent(
    viewModel: SmsViewModel,
    displaySettings: DisplaySettings,
    onUpdateDisplaySettings: (DisplaySettings) -> Unit,
    pinnedSenders: Set<String>,
    archivedSenders: Set<String>,
    mutedSenders: Set<String>,
    selectedSenders: Set<String>,
    activeSmartFilter: InboxSmartFilter,
    lastFailedDraftBySender: Map<String, String>,
    onUpdateSenderSets: (Set<String>, Set<String>, Set<String>) -> Unit,
    onUpdateSelectedSenders: (Set<String>) -> Unit,
    onSelectSmartFilter: (InboxSmartFilter) -> Unit,
    onUpdateFailedDraft: (String, String?) -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val effectiveDisplay = LocalDisplaySettings.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val isRtl = effectiveDisplay.isRtl

    var pendingSendAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val showToast: (String) -> Unit = remember {
        { message ->
            scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(message)
            }
        }
    }

    // Refresh permissions, default SMS role & inbox whenever returning to the app
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshSystemStatus()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(uiState.statusToast) {
        val msg = uiState.statusToast
        if (!msg.isNullOrBlank()) {
            // Track failed sends for the in-chat retry bubble
            val activeAddr = uiState.selectedThreadSender
            if (activeAddr != null && msg.contains("Failed", ignoreCase = true) && uiState.selectedThreadDraftText.isNotBlank()) {
                onUpdateFailedDraft(activeAddr, uiState.selectedThreadDraftText)
            }
            showToast(msg)
            viewModel.consumeStatusToast()
        }
    }

    val permissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        viewModel.onPermissionsResult()
    }

    val sendSmsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.onPermissionsResult()
        if (granted) {
            pendingSendAction?.invoke()
        } else {
            showToast("Send SMS permission is required to send messages directly")
        }
        pendingSendAction = null
    }

    val defaultSmsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.refreshSystemStatus()
    }

    val requestAllPermissions: () -> Unit = {
        val perms = buildList {
            add(Manifest.permission.READ_SMS)
            add(Manifest.permission.RECEIVE_SMS)
            add(Manifest.permission.SEND_SMS)
            add(Manifest.permission.READ_CONTACTS)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        permissionsLauncher.launch(perms.toTypedArray())
    }

    val requestDefaultSmsApp: () -> Unit = {
        val intent = DefaultSmsRoleHelper.createSetDefaultSmsIntent(context)
        if (intent != null) {
            runCatching { defaultSmsLauncher.launch(intent) }
                .onFailure {
                    showToast("Open Phone Settings > Default Apps and select PayamYar")
                }
        } else {
            showToast("Open Phone Settings > Default Apps and select PayamYar")
        }
    }

    val ensureSendPermissionThen: (() -> Unit) -> Unit = { action ->
        if (uiState.hasSendSmsPermission) {
            action()
        } else {
            pendingSendAction = action
            sendSmsPermissionLauncher.launch(Manifest.permission.SEND_SMS)
        }
    }

    val togglePinSingle: (String) -> Unit = { sender ->
        val nextPinned = if (sender in pinnedSenders) pinnedSenders - sender else pinnedSenders + sender
        onUpdateSenderSets(nextPinned, archivedSenders, mutedSenders)
        showToast(
            if (sender in nextPinned) {
                if (isRtl) "گفتگو سنجاق شد" else "Conversation pinned"
            } else {
                if (isRtl) "سنجاق برداشته شد" else "Conversation unpinned"
            }
        )
    }

    val toggleArchiveSingle: (String) -> Unit = { sender ->
        val nextArchived = if (sender in archivedSenders) archivedSenders - sender else archivedSenders + sender
        onUpdateSenderSets(pinnedSenders, nextArchived, mutedSenders)
        showToast(
            if (sender in nextArchived) {
                if (isRtl) "بایگانی شد" else "Conversation archived"
            } else {
                if (isRtl) "از بایگانی خارج شد" else "Moved back to Inbox"
            }
        )
    }

    val toggleMuteSingle: (String) -> Unit = { sender ->
        val nextMuted = if (sender in mutedSenders) mutedSenders - sender else mutedSenders + sender
        onUpdateSenderSets(pinnedSenders, archivedSenders, nextMuted)
        showToast(
            if (sender in nextMuted) {
                if (isRtl) "اعلان‌ها بی‌صدا شد" else "Conversation muted"
            } else {
                if (isRtl) "اعلان‌ها فعال شد" else "Conversation unmuted"
            }
        )
    }

    val deleteThreadMessages: (ConversationThread) -> Unit = { thread ->
        thread.messages.forEach { msg -> viewModel.deleteMessage(msg.id) }
        onUpdateSenderSets(
            pinnedSenders - thread.senderAddress,
            archivedSenders - thread.senderAddress,
            mutedSenders - thread.senderAddress
        )
        showToast(if (isRtl) "گفتگو حذف شد" else "Conversation deleted")
    }

    val unreadInboxCount = remember(uiState.inboxThreads) {
        uiState.inboxThreads.sumOf { it.unreadCount }
    }

    val activeThread = uiState.selectedThreadSender?.let { addr ->
        uiState.allThreadsBySender[addr]
    }
    val activeScreen: ActiveScreen = when {
        uiState.showNewMessageScreen -> ActiveScreen.NewMessage
        activeThread != null -> ActiveScreen.Thread(activeThread.senderAddress)
        else -> ActiveScreen.Workspace
    }

    val isSelectionMode = selectedSenders.isNotEmpty() && activeScreen == ActiveScreen.Workspace

    // Clear selection when switching away from Inbox
    LaunchedEffect(uiState.selectedTab) {
        if (uiState.selectedTab != AppTab.INBOX && selectedSenders.isNotEmpty()) {
            onUpdateSelectedSenders(emptySet())
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        SharedTransitionLayout {
            AnimatedContent(
                targetState = activeScreen,
                transitionSpec = {
                    val isOpeningSubscreen = targetState != ActiveScreen.Workspace && initialState == ActiveScreen.Workspace
                    val dirMultiplier = if (isRtl) -1 else 1
                    if (effectiveDisplay.reduceMotion) {
                        fadeIn(MotionTokens.microTween(true)) togetherWith fadeOut(MotionTokens.microTween(true))
                    } else if (isOpeningSubscreen) {
                        // Chat slides in with subtle parallax while list scales back slightly
                        (slideInHorizontally(
                            animationSpec = MotionTokens.transitionTween(false),
                            initialOffsetX = { (it * 0.28f * dirMultiplier).toInt() }
                        ) + fadeIn(MotionTokens.transitionTween(false)))
                            .togetherWith(
                                slideOutHorizontally(
                                    animationSpec = MotionTokens.transitionTween(false),
                                    targetOffsetX = { (-it * 0.12f * dirMultiplier).toInt() }
                                ) + scaleOut(
                                    targetScale = 0.96f,
                                    animationSpec = MotionTokens.transitionTween(false)
                                ) + fadeOut(MotionTokens.transitionTween(false))
                            )
                    } else {
                        (slideInHorizontally(
                            animationSpec = MotionTokens.transitionTween(false),
                            initialOffsetX = { (-it * 0.12f * dirMultiplier).toInt() }
                        ) + scaleIn(
                            initialScale = 0.96f,
                            animationSpec = MotionTokens.transitionTween(false)
                        ) + fadeIn(MotionTokens.transitionTween(false)))
                            .togetherWith(
                                slideOutHorizontally(
                                    animationSpec = MotionTokens.transitionTween(false),
                                    targetOffsetX = { (it * 0.28f * dirMultiplier).toInt() }
                                ) + fadeOut(MotionTokens.transitionTween(false))
                            )
                    }
                },
                label = "rootScreenTransition"
            ) { screen ->
                when (screen) {
                    is ActiveScreen.NewMessage -> {
                        NewMessageScreen(
                            recipientInput = uiState.newMessageRecipient,
                            bodyText = uiState.newMessageBody,
                            contacts = uiState.contacts,
                            hasContactsPermission = uiState.hasContactsPermission,
                            isSending = uiState.isSending,
                            onRecipientChange = viewModel::updateNewMessageRecipient,
                            onBodyChange = viewModel::updateNewMessageBody,
                            onRequestContactsPermission = requestAllPermissions,
                            onSendClick = { number, name, body ->
                                ensureSendPermissionThen {
                                    viewModel.sendNewMessage(number, name, body)
                                }
                            },
                            onBack = viewModel::closeNewMessageScreen
                        )
                    }

                    is ActiveScreen.Thread -> {
                        val thread = uiState.allThreadsBySender[screen.senderAddress]
                        if (thread != null) {
                            FullScreenConversationView(
                                thread = thread,
                                draftText = uiState.selectedThreadDraftText,
                                isSending = uiState.isSending,
                                onDraftChange = viewModel::updateThreadDraft,
                                onSendClick = {
                                    val body = uiState.selectedThreadDraftText
                                    onUpdateFailedDraft(thread.senderAddress, null)
                                    ensureSendPermissionThen {
                                        viewModel.sendInActiveThread(
                                            recipientAddress = thread.senderAddress,
                                            recipientName = thread.senderName,
                                            body = body
                                        )
                                    }
                                },
                                onBack = viewModel::closeThread,
                                onOpenMessageDetail = viewModel::openSmsDetail,
                                onMoveSenderToCategory = { cat ->
                                    viewModel.changeSenderCategoryManual(thread.senderAddress, cat)
                                },
                                onCopiedFeedback = showToast,
                                isPinned = thread.senderAddress in pinnedSenders || thread.latestMessage.isPinned,
                                isMuted = thread.senderAddress in mutedSenders,
                                failedDraftBody = lastFailedDraftBySender[thread.senderAddress],
                                onRetrySend = { retryBody ->
                                    onUpdateFailedDraft(thread.senderAddress, null)
                                    ensureSendPermissionThen {
                                        viewModel.sendInActiveThread(
                                            recipientAddress = thread.senderAddress,
                                            recipientName = thread.senderName,
                                            body = retryBody
                                        )
                                    }
                                },
                                onTogglePin = { togglePinSingle(thread.senderAddress) },
                                onToggleMute = { toggleMuteSingle(thread.senderAddress) },
                                sharedTransitionScope = this@SharedTransitionLayout,
                                animatedVisibilityScope = this@AnimatedContent
                            )
                        }
                    }

                    is ActiveScreen.Workspace -> {
                        BackHandler(
                            enabled = isSelectionMode || uiState.isSearchActive || uiState.selectedTab != AppTab.INBOX
                        ) {
                            when {
                                isSelectionMode -> onUpdateSelectedSenders(emptySet())
                                uiState.isSearchActive -> viewModel.toggleSearch(false)
                                else -> viewModel.selectTab(AppTab.INBOX)
                            }
                        }

                        MidnightGradientBackdrop(
                            ambientAccent = tabAccent(uiState.selectedTab),
                            showTopGlow = true
                        ) {
                            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                                val isExpanded = maxWidth >= 600.dp

                                Row(modifier = Modifier.fillMaxSize()) {
                                    if (isExpanded) {
                                        PayamYarNavigationRail(
                                            selectedTab = uiState.selectedTab,
                                            unreadInboxCount = unreadInboxCount,
                                            onSelectTab = viewModel::selectTab
                                        )
                                    }

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight(),
                                        contentAlignment = Alignment.TopCenter
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .widthIn(max = 720.dp)
                                                .statusBarsPadding()
                                        ) {
                                            // Showcase Large Header / Selection Mode Header / Search Bar
                                            ShowcaseTopHeader(
                                                selectedTab = uiState.selectedTab,
                                                isSelectionMode = isSelectionMode,
                                                selectedCount = selectedSenders.size,
                                                isSearchActive = uiState.isSearchActive,
                                                searchQuery = uiState.searchQuery,
                                                isSyncing = uiState.isSyncing,
                                                onCancelSelection = { onUpdateSelectedSenders(emptySet()) },
                                                onSearchQueryChange = viewModel::updateSearchQuery,
                                                onCloseSearch = { viewModel.toggleSearch(false) },
                                                onSyncClick = {
                                                    if (uiState.hasSmsPermission) {
                                                        viewModel.syncInbox()
                                                    } else {
                                                        requestAllPermissions()
                                                    }
                                                },
                                                onOpenSettings = { viewModel.setSettingsSheetVisible(true) },
                                                onOpenSearch = { viewModel.toggleSearch(true) }
                                            )

                                            // Active Tab Content
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxWidth()
                                            ) {
                                                AnimatedContent(
                                                    targetState = uiState.selectedTab,
                                                    transitionSpec = {
                                                        fadeIn(MotionTokens.microTween(effectiveDisplay.reduceMotion)) togetherWith
                                                            fadeOut(MotionTokens.microTween(effectiveDisplay.reduceMotion))
                                                    },
                                                    label = "tabContent"
                                                ) { tab ->
                                                    when (tab) {
                                                        AppTab.INBOX -> InboxScreen(
                                                            uiState = uiState,
                                                            onRequestSmsPermission = requestAllPermissions,
                                                            onRequestDefaultSmsApp = requestDefaultSmsApp,
                                                            onDismissDefaultBanner = viewModel::dismissDefaultSmsBanner,
                                                            onMarkAllRead = viewModel::markAllAsRead,
                                                            onOpenThread = viewModel::openThread,
                                                            onOpenDetail = viewModel::openSmsDetail,
                                                            onCopiedFeedback = showToast,
                                                            activeSmartFilter = activeSmartFilter,
                                                            onSelectSmartFilter = onSelectSmartFilter,
                                                            pinnedSenders = pinnedSenders,
                                                            archivedSenders = archivedSenders,
                                                            mutedSenders = mutedSenders,
                                                            selectedSenders = selectedSenders,
                                                            onToggleSelectSender = { addr ->
                                                                onUpdateSelectedSenders(
                                                                    if (addr in selectedSenders) {
                                                                        selectedSenders - addr
                                                                    } else {
                                                                        selectedSenders + addr
                                                                    }
                                                                )
                                                            },
                                                            onTogglePinSender = togglePinSingle,
                                                            onToggleArchiveSender = toggleArchiveSingle,
                                                            onDeleteSenderThread = deleteThreadMessages,
                                                            onNewMessageClick = viewModel::openNewMessageScreen,
                                                            onSearchClick = { viewModel.toggleSearch(true) },
                                                            onSelectAllVisible = { visible ->
                                                                val allSelected = visible.isNotEmpty() && visible.all { it in selectedSenders }
                                                                onUpdateSelectedSenders(if (allSelected) emptySet() else visible.toSet())
                                                            },
                                                            sharedTransitionScope = this@SharedTransitionLayout,
                                                            animatedVisibilityScope = this@AnimatedContent
                                                        )

                                                        AppTab.DISCOUNTS -> DiscountsScreen(
                                                            discounts = uiState.discounts,
                                                            showUsedCoupons = uiState.showUsedCoupons,
                                                            onToggleShowUsed = viewModel::toggleShowUsedCoupons,
                                                            onToggleUsed = viewModel::toggleCouponUsed,
                                                            onOpenDetail = viewModel::openSmsDetail,
                                                            onCopiedFeedback = showToast
                                                        )

                                                        AppTab.BANKING -> BankingScreen(
                                                            transactions = uiState.banking,
                                                            totals = uiState.bankingTotals,
                                                            selectedBank = uiState.selectedBankFilter,
                                                            onSelectBank = viewModel::selectBankFilter,
                                                            onOpenDetail = viewModel::openSmsDetail
                                                        )

                                                        AppTab.OTP_ORDERS -> OtpAndOrdersScreen(
                                                            otps = uiState.otps,
                                                            orders = uiState.orders,
                                                            selectedSegment = uiState.otpOrderSegment,
                                                            onSelectSegment = viewModel::selectOtpOrderSegment,
                                                            onOpenDetail = viewModel::openSmsDetail,
                                                            onCopiedFeedback = showToast
                                                        )

                                                        AppTab.SPAM -> SpamScreen(
                                                            spams = uiState.spams,
                                                            onOpenDetail = viewModel::openSmsDetail
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        // Bottom Floating Tab Bar OR Selection Action Bar
                                        if (!isExpanded) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.BottomCenter)
                                                    .widthIn(max = 520.dp)
                                                    .navigationBarsPadding()
                                            ) {
                                                if (isSelectionMode) {
                                                    val allPinned = selectedSenders.all { it in pinnedSenders }
                                                    val allMuted = selectedSenders.all { it in mutedSenders }
                                                    val allArchived = selectedSenders.all { it in archivedSenders }
                                                    SelectionActionBottomBar(
                                                        visible = true,
                                                        allPinned = allPinned,
                                                        allMuted = allMuted,
                                                        allArchived = allArchived,
                                                        onPin = {
                                                            val nextPinned = if (allPinned) {
                                                                pinnedSenders - selectedSenders
                                                            } else {
                                                                pinnedSenders + selectedSenders
                                                            }
                                                            onUpdateSenderSets(nextPinned, archivedSenders, mutedSenders)
                                                            onUpdateSelectedSenders(emptySet())
                                                            showToast(if (allPinned) "Unpinned selected" else "Pinned selected")
                                                        },
                                                        onMute = {
                                                            val nextMuted = if (allMuted) {
                                                                mutedSenders - selectedSenders
                                                            } else {
                                                                mutedSenders + selectedSenders
                                                            }
                                                            onUpdateSenderSets(pinnedSenders, archivedSenders, nextMuted)
                                                            onUpdateSelectedSenders(emptySet())
                                                            showToast(if (allMuted) "Unmuted selected" else "Muted selected")
                                                        },
                                                        onArchive = {
                                                            val nextArchived = if (allArchived) {
                                                                archivedSenders - selectedSenders
                                                            } else {
                                                                archivedSenders + selectedSenders
                                                            }
                                                            onUpdateSenderSets(pinnedSenders, nextArchived, mutedSenders)
                                                            onUpdateSelectedSenders(emptySet())
                                                            showToast(if (allArchived) "Restored selected" else "Archived selected")
                                                        },
                                                        onDelete = {
                                                            val count = selectedSenders.size
                                                            selectedSenders.forEach { addr ->
                                                                uiState.allThreadsBySender[addr]?.messages?.forEach { m ->
                                                                    viewModel.deleteMessage(m.id)
                                                                }
                                                            }
                                                            onUpdateSenderSets(
                                                                pinnedSenders - selectedSenders,
                                                                archivedSenders - selectedSenders,
                                                                mutedSenders - selectedSenders
                                                            )
                                                            onUpdateSelectedSenders(emptySet())
                                                            showToast("Deleted $count conversations")
                                                        }
                                                    )
                                                } else {
                                                    FloatingShowcaseBottomBar(
                                                        selectedTab = uiState.selectedTab,
                                                        unreadInboxCount = unreadInboxCount,
                                                        onSelectTab = viewModel::selectTab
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
            }
        }

        // Global Floating Toast / Snackbar
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 92.dp, start = 16.dp, end = 16.dp)
        ) { data ->
            Snackbar(
                snackbarData = data,
                containerColor = PayamYarTokens.Colors.SurfaceElevated,
                contentColor = TextPrimary,
                shape = RoundedCornerShape(PayamYarTokens.Radii.Pill)
            )
        }
    }

    // Detail & Re-categorize Bottom Sheet
    uiState.selectedSmsForDetail?.let { detailSms ->
        SmsDetailBottomSheet(
            sms = detailSms,
            onDismiss = viewModel::closeSmsDetail,
            onChangeCategory = { newCat ->
                viewModel.changeCategoryManual(detailSms.id, newCat)
                viewModel.closeSmsDetail()
            },
            onChangeSenderCategory = { newCat ->
                viewModel.changeSenderCategoryManual(detailSms.senderAddress, newCat)
                viewModel.closeSmsDetail()
            },
            onDelete = { viewModel.deleteMessage(detailSms.id) },
            onCopiedFeedback = showToast
        )
    }

    // Settings Sheet
    if (uiState.showSettingsSheet) {
        val counts = mapOf(
            SmsCategory.PERSONAL to uiState.allMessages.count { it.categoryEnum == SmsCategory.PERSONAL },
            SmsCategory.DISCOUNT to uiState.discounts.size,
            SmsCategory.BANKING to uiState.banking.size,
            SmsCategory.OTP to uiState.otps.size,
            SmsCategory.ORDER to uiState.orders.size,
            SmsCategory.SPAM to uiState.spams.size
        )
        SettingsBottomSheet(
            categoryCounts = counts,
            totalUnreadCount = uiState.totalUnreadCount,
            hasSmsPermission = uiState.hasSmsPermission,
            hasSendSmsPermission = uiState.hasSendSmsPermission,
            hasContactsPermission = uiState.hasContactsPermission,
            isDefaultSmsApp = uiState.isDefaultSmsApp,
            displaySettings = displaySettings,
            onUpdateDisplaySettings = onUpdateDisplaySettings,
            onDismiss = { viewModel.setSettingsSheetVisible(false) },
            onRequestDefaultSmsApp = requestDefaultSmsApp,
            onMarkAllRead = viewModel::markAllAsRead,
            onReclassifyAll = viewModel::reclassifyAllMessages,
            onOpenTestSms = { viewModel.setTestSmsDialogVisible(true) },
            onRequestPermissions = requestAllPermissions
        )
    }

    // Manual / Test SMS Dialog (accessible from Settings)
    if (uiState.showTestSmsDialog) {
        TestSmsDialog(
            onDismiss = { viewModel.setTestSmsDialogVisible(false) },
            onSubmit = viewModel::submitManualTestSms
        )
    }
}

private enum class HeaderState { NORMAL, SELECTION, SEARCH }

@Composable
private fun ShowcaseTopHeader(
    selectedTab: AppTab,
    isSelectionMode: Boolean,
    selectedCount: Int,
    isSearchActive: Boolean,
    searchQuery: String,
    isSyncing: Boolean,
    onCancelSelection: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onCloseSearch: () -> Unit,
    onSyncClick: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSearch: () -> Unit
) {
    val display = LocalDisplaySettings.current
    val isRtl = display.isRtl
    val state = when {
        isSearchActive -> HeaderState.SEARCH
        isSelectionMode -> HeaderState.SELECTION
        else -> HeaderState.NORMAL
    }

    val titleText = when (selectedTab) {
        AppTab.INBOX -> if (isRtl) "پیام‌ها" else "Messages"
        AppTab.DISCOUNTS -> if (isRtl) "کدهای تخفیف" else "Coupons"
        AppTab.BANKING -> if (isRtl) "بانکی" else "Banking"
        AppTab.OTP_ORDERS -> if (isRtl) "کد و سفارش" else "OTP & Orders"
        AppTab.SPAM -> if (isRtl) "هرزنامه" else "Spam"
    }

    AnimatedContent(
        targetState = state,
        transitionSpec = {
            fadeIn(MotionTokens.microTween(display.reduceMotion)) togetherWith
                fadeOut(MotionTokens.microTween(display.reduceMotion))
        },
        label = "topHeaderTransition",
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) { mode ->
        when (mode) {
            HeaderState.SEARCH -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        placeholder = {
                            Text(
                                text = if (isRtl) "جستجو در پیام‌ها..." else "Search messages...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextMuted
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = TextMuted,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(PayamYarTokens.Radii.Pill),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = PayamYarTokens.Colors.SurfaceCard,
                            unfocusedContainerColor = PayamYarTokens.Colors.SurfaceCard,
                            focusedBorderColor = PayamYarTokens.Colors.AccentBlue.copy(alpha = 0.55f),
                            unfocusedBorderColor = PayamYarTokens.Colors.HairlineBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            cursorColor = PayamYarTokens.Colors.AccentBlueBright
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("topbar_search_input")
                    )
                    CircularIconButton(
                        icon = Icons.Rounded.Close,
                        contentDescription = if (isRtl) "بستن جستجو" else "Close search",
                        onClick = onCloseSearch,
                        testTagName = "topbar_close_search_button"
                    )
                }
            }

            HeaderState.SELECTION -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isRtl) {
                            "${PersianFormatters.formatIntFa(selectedCount, display.usePersianDigits)} انتخاب‌شده"
                        } else {
                            "${PersianFormatters.formatIntFa(selectedCount, display.usePersianDigits)} Selected"
                        },
                        style = MaterialTheme.typography.displaySmall,
                        color = TextPrimary
                    )
                    TextButton(
                        onClick = onCancelSelection,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("selection_cancel_button")
                    ) {
                        Text(
                            text = if (isRtl) "لغو" else "Cancel",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextSecondary
                        )
                    }
                }
            }

            HeaderState.NORMAL -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = titleText,
                        style = MaterialTheme.typography.displaySmall,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // On non-Inbox tabs, keep search button handy in header
                        if (selectedTab != AppTab.INBOX) {
                            CircularIconButton(
                                icon = Icons.Rounded.Search,
                                contentDescription = "Search messages",
                                onClick = onOpenSearch,
                                testTagName = "topbar_search_button"
                            )
                        }

                        // Subtle Sync button
                        val syncInteraction = remember { MutableInteractionSource() }
                        Surface(
                            onClick = onSyncClick,
                            interactionSource = syncInteraction,
                            shape = CircleShape,
                            color = PayamYarTokens.Colors.SurfaceCard,
                            border = BorderStroke(1.dp, PayamYarTokens.Colors.HairlineBorder),
                            modifier = Modifier
                                .size(48.dp)
                                .pressScale(syncInteraction)
                                .testTag("topbar_sync_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (isSyncing) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = PayamYarTokens.Colors.AccentBlueBright,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = "Sync messages",
                                        tint = TextSecondary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        // Showcase circular profile / settings avatar
                        val avatarInteraction = remember { MutableInteractionSource() }
                        Surface(
                            onClick = onOpenSettings,
                            interactionSource = avatarInteraction,
                            shape = CircleShape,
                            color = Color.Transparent,
                            border = BorderStroke(1.5.dp, PayamYarTokens.Colors.AccentBlue.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .size(48.dp)
                                .pressScale(avatarInteraction)
                                .testTag("topbar_settings_button")
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.linearGradient(
                                            listOf(
                                                PayamYarTokens.Colors.AccentBlue.copy(alpha = 0.36f),
                                                PayamYarTokens.Colors.AccentPurple.copy(alpha = 0.36f)
                                            )
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Person,
                                    contentDescription = if (isRtl) "تنظیمات" else "Profile & Settings",
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun tabIcons(tab: AppTab): Pair<ImageVector, ImageVector> = when (tab) {
    AppTab.INBOX -> Icons.AutoMirrored.Rounded.Chat to Icons.AutoMirrored.Outlined.Chat
    AppTab.DISCOUNTS -> Icons.Rounded.LocalOffer to Icons.Outlined.LocalOffer
    AppTab.BANKING -> Icons.Rounded.AccountBalance to Icons.Outlined.AccountBalance
    AppTab.OTP_ORDERS -> Icons.Rounded.Password to Icons.Outlined.Password
    AppTab.SPAM -> Icons.Rounded.Report to Icons.Outlined.Report
}

private fun tabAccent(tab: AppTab) = when (tab) {
    AppTab.INBOX -> PayamYarTokens.Colors.AccentBlue
    AppTab.DISCOUNTS -> DiscountAmber
    AppTab.BANKING -> BankDepositEmerald
    AppTab.OTP_ORDERS -> OtpCyan
    AppTab.SPAM -> SpamSlate
}

/**
 * Floating translucent dark tab bar with an animated sliding active indicator pill
 * and icon spring-scale feedback on selection.
 */
@Composable
private fun FloatingShowcaseBottomBar(
    selectedTab: AppTab,
    unreadInboxCount: Int,
    onSelectTab: (AppTab) -> Unit
) {
    val display = LocalDisplaySettings.current
    val haptic = LocalHapticFeedback.current
    val tabs = AppTab.entries
    val selectedIndex = tabs.indexOf(selectedTab).coerceAtLeast(0)

    Surface(
        shape = RoundedCornerShape(PayamYarTokens.Radii.FloatingBar),
        color = PayamYarTokens.Colors.SurfaceFloatingBar,
        border = BorderStroke(1.dp, PayamYarTokens.Colors.HairlineBorderStrong),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp)
        ) {
            val slotWidth = maxWidth / tabs.size
            val indicatorOffset by animateDpAsState(
                targetValue = slotWidth * selectedIndex,
                animationSpec = MotionTokens.standardSpring(display.reduceMotion),
                label = "floatingTabPillOffset"
            )
            val activeAccent by animateColorAsState(
                targetValue = tabAccent(selectedTab),
                animationSpec = MotionTokens.microTween(display.reduceMotion),
                label = "floatingTabAccent"
            )

            // Sliding active pill background (RTL-safe: offset uses start-relative X)
            Box(
                modifier = Modifier
                    .offset(x = indicatorOffset)
                    .width(slotWidth)
                    .height(50.dp)
                    .padding(horizontal = 4.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(activeAccent.copy(alpha = 0.16f))
                    .border(1.dp, activeAccent.copy(alpha = 0.34f), RoundedCornerShape(20.dp))
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabs.forEach { tab ->
                    val selected = tab == selectedTab
                    val (filledIcon, outlinedIcon) = tabIcons(tab)
                    val accent = tabAccent(tab)
                    val interactionSource = remember { MutableInteractionSource() }
                    val iconScale by animateFloatAsState(
                        targetValue = if (selected && !display.reduceMotion) 1.12f else 1f,
                        animationSpec = MotionTokens.bouncySpring(display.reduceMotion),
                        label = "tabIconScale"
                    )
                    val iconColor by animateColorAsState(
                        targetValue = if (selected) accent else TextMuted,
                        animationSpec = MotionTokens.microTween(display.reduceMotion),
                        label = "tabIconTint"
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .minimumInteractiveComponentSize()
                            .pressScale(interactionSource)
                            .clip(RoundedCornerShape(20.dp))
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null,
                                onClick = {
                                    if (!selected) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    onSelectTab(tab)
                                }
                            )
                            .testTag("nav_tab_${tab.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Box(
                                modifier = Modifier.graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                }
                            ) {
                                if (tab == AppTab.INBOX && unreadInboxCount > 0) {
                                    BadgedBox(
                                        badge = {
                                            Badge(
                                                containerColor = PayamYarTokens.Colors.AccentBlue,
                                                modifier = Modifier.size(8.dp)
                                            )
                                        }
                                    ) {
                                        Icon(
                                            imageVector = if (selected) filledIcon else outlinedIcon,
                                            contentDescription = tab.labelFa,
                                            tint = iconColor,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                } else {
                                    Icon(
                                        imageVector = if (selected) filledIcon else outlinedIcon,
                                        contentDescription = tab.labelFa,
                                        tint = iconColor,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            // Subtle active dot underline
                            Box(
                                modifier = Modifier
                                    .size(width = if (selected) 14.dp else 0.dp, height = 2.5.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) accent else Color.Transparent)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PayamYarNavigationRail(
    selectedTab: AppTab,
    unreadInboxCount: Int,
    onSelectTab: (AppTab) -> Unit
) {
    NavigationRail(
        containerColor = PayamYarTokens.Colors.SurfaceCard,
        modifier = Modifier.fillMaxHeight()
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .statusBarsPadding()
                .padding(vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AppTab.entries.forEach { tab ->
                val selected = selectedTab == tab
                val (filledIcon, outlinedIcon) = tabIcons(tab)
                val accent = tabAccent(tab)
                NavigationRailItem(
                    selected = selected,
                    onClick = { onSelectTab(tab) },
                    icon = {
                        if (tab == AppTab.INBOX && unreadInboxCount > 0) {
                            BadgedBox(
                                badge = { Badge(containerColor = PayamYarTokens.Colors.AccentBlue) }
                            ) {
                                Icon(
                                    imageVector = if (selected) filledIcon else outlinedIcon,
                                    contentDescription = tab.labelFa
                                )
                            }
                        } else {
                            Icon(
                                imageVector = if (selected) filledIcon else outlinedIcon,
                                contentDescription = tab.labelFa
                            )
                        }
                    },
                    label = {
                        Text(
                            text = tab.labelFa,
                            style = MaterialTheme.typography.labelSmall
                        )
                    },
                    colors = NavigationRailItemDefaults.colors(
                        selectedIconColor = accent,
                        selectedTextColor = accent,
                        indicatorColor = accent.copy(alpha = 0.16f),
                        unselectedIconColor = TextMuted,
                        unselectedTextColor = TextMuted
                    ),
                    modifier = Modifier.testTag("rail_tab_${tab.name.lowercase()}")
                )
            }
        }
    }
}
