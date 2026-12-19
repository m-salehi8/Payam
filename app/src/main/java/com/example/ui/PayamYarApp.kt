package com.example.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Password
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Report
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material.icons.outlined.Password
import androidx.compose.material.icons.outlined.Report
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.SmsCategory
import com.example.sms.DefaultSmsRoleHelper
import com.example.ui.components.SettingsBottomSheet
import com.example.ui.components.SmsDetailBottomSheet
import com.example.ui.components.TestSmsDialog
import com.example.ui.screens.BankingScreen
import com.example.ui.screens.DiscountsScreen
import com.example.ui.screens.FullScreenConversationView
import com.example.ui.screens.InboxScreen
import com.example.ui.screens.NewMessageScreen
import com.example.ui.screens.OtpAndOrdersScreen
import com.example.ui.screens.SpamScreen
import com.example.ui.theme.BankDepositEmerald
import com.example.ui.theme.BrandPrimary
import com.example.ui.theme.DiscountAmber
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.OtpCyan
import com.example.ui.theme.PersonalSky
import com.example.ui.theme.SpamSlate
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PayamYarApp(viewModel: SmsViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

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

    val unreadInboxCount = remember(uiState.inboxThreads) {
        uiState.inboxThreads.sumOf { it.unreadCount }
    }

    // 1) Full-screen New Message Composer
    if (uiState.showNewMessageScreen) {
        Box(modifier = Modifier.fillMaxSize()) {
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
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 84.dp)
            ) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = ObsidianSurfaceElevated,
                    contentColor = TextPrimary,
                    shape = RoundedCornerShape(14.dp)
                )
            }
        }
        return
    }

    // 2) Full-screen native conversation view when a thread is opened
    val activeThread = uiState.selectedThreadSender?.let { addr ->
        uiState.allThreadsBySender[addr]
    }
    if (activeThread != null) {
        Box(modifier = Modifier.fillMaxSize()) {
            FullScreenConversationView(
                thread = activeThread,
                draftText = uiState.selectedThreadDraftText,
                isSending = uiState.isSending,
                onDraftChange = viewModel::updateThreadDraft,
                onSendClick = {
                    val body = uiState.selectedThreadDraftText
                    ensureSendPermissionThen {
                        viewModel.sendInActiveThread(
                            recipientAddress = activeThread.senderAddress,
                            recipientName = activeThread.senderName,
                            body = body
                        )
                    }
                },
                onBack = viewModel::closeThread,
                onOpenMessageDetail = viewModel::openSmsDetail,
                onMoveSenderToCategory = { cat ->
                    viewModel.changeSenderCategoryManual(activeThread.senderAddress, cat)
                },
                onCopiedFeedback = showToast
            )
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 84.dp)
            ) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = ObsidianSurfaceElevated,
                    contentColor = TextPrimary,
                    shape = RoundedCornerShape(14.dp)
                )
            }
        }
    } else {
        // 3) Main 5-Tab Messenger Workspace
        BackHandler(enabled = uiState.isSearchActive || uiState.selectedTab != AppTab.INBOX) {
            if (uiState.isSearchActive) {
                viewModel.toggleSearch(false)
            } else {
                viewModel.selectTab(AppTab.INBOX)
            }
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBackground)
        ) {
            val isExpanded = maxWidth >= 600.dp

            Row(modifier = Modifier.fillMaxSize()) {
                if (isExpanded) {
                    PayamYarNavigationRail(
                        selectedTab = uiState.selectedTab,
                        unreadInboxCount = unreadInboxCount,
                        onSelectTab = viewModel::selectTab
                    )
                }

                Scaffold(
                    containerColor = ObsidianBackground,
                    snackbarHost = {
                        SnackbarHost(hostState = snackbarHostState) { data ->
                            Snackbar(
                                snackbarData = data,
                                containerColor = ObsidianSurfaceElevated,
                                contentColor = TextPrimary,
                                shape = RoundedCornerShape(14.dp)
                            )
                        }
                    },
                    topBar = {
                        TopAppBar(
                            title = {
                                if (uiState.isSearchActive) {
                                    OutlinedTextField(
                                        value = uiState.searchQuery,
                                        onValueChange = viewModel::updateSearchQuery,
                                        placeholder = {
                                            Text(
                                                "Search messages...",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = TextMuted
                                            )
                                        },
                                        singleLine = true,
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedContainerColor = Color.Transparent,
                                            unfocusedContainerColor = Color.Transparent,
                                            focusedBorderColor = Color.Transparent,
                                            unfocusedBorderColor = Color.Transparent,
                                            focusedTextColor = TextPrimary,
                                            unfocusedTextColor = TextPrimary
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("topbar_search_input")
                                    )
                                } else {
                                    Text(
                                        text = when (uiState.selectedTab) {
                                            AppTab.INBOX -> "Messages"
                                            AppTab.DISCOUNTS -> "Coupons"
                                            AppTab.BANKING -> "Banking"
                                            AppTab.OTP_ORDERS -> "OTP & Orders"
                                            AppTab.SPAM -> "Spam"
                                        },
                                        style = MaterialTheme.typography.headlineMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary
                                    )
                                }
                            },
                            actions = {
                                if (uiState.isSearchActive) {
                                    IconButton(
                                        onClick = { viewModel.toggleSearch(false) },
                                        modifier = Modifier.testTag("topbar_close_search_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = "Close search",
                                            tint = TextPrimary
                                        )
                                    }
                                } else {
                                    if (uiState.totalUnreadCount > 0) {
                                        IconButton(
                                            onClick = viewModel::markAllAsRead,
                                            modifier = Modifier.testTag("topbar_read_all_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.DoneAll,
                                                contentDescription = "Mark all as read",
                                                tint = PersonalSky
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { viewModel.toggleSearch(true) },
                                        modifier = Modifier.testTag("topbar_search_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Search,
                                            contentDescription = "Search messages",
                                            tint = TextPrimary
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            if (uiState.hasSmsPermission) {
                                                viewModel.syncInbox()
                                            } else {
                                                requestAllPermissions()
                                            }
                                        },
                                        modifier = Modifier.testTag("topbar_sync_button")
                                    ) {
                                        if (uiState.isSyncing) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(20.dp),
                                                color = BrandPrimary,
                                                strokeWidth = 2.dp
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Filled.Refresh,
                                                contentDescription = "Sync messages",
                                                tint = TextPrimary
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { viewModel.setSettingsSheetVisible(true) },
                                        modifier = Modifier.testTag("topbar_settings_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Tune,
                                            contentDescription = "Settings",
                                            tint = TextPrimary
                                        )
                                    }
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = ObsidianBackground,
                                scrolledContainerColor = ObsidianSurface
                            )
                        )
                    },
                    floatingActionButton = {
                        if (uiState.selectedTab == AppTab.INBOX && !uiState.isSearchActive) {
                            FloatingActionButton(
                                onClick = viewModel::openNewMessageScreen,
                                containerColor = BrandPrimary,
                                contentColor = ObsidianBackground,
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier.testTag("compose_sms_fab")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Edit,
                                    contentDescription = "New message"
                                )
                            }
                        }
                    },
                    bottomBar = {
                        if (!isExpanded) {
                            PayamYarBottomBar(
                                selectedTab = uiState.selectedTab,
                                unreadInboxCount = unreadInboxCount,
                                onSelectTab = viewModel::selectTab
                            )
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        AnimatedContent(
                            targetState = uiState.selectedTab,
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 720.dp),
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
                                    onCopiedFeedback = showToast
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
            }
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

private fun tabIcons(tab: AppTab): Pair<ImageVector, ImageVector> = when (tab) {
    AppTab.INBOX -> Icons.AutoMirrored.Filled.Chat to Icons.AutoMirrored.Outlined.Chat
    AppTab.DISCOUNTS -> Icons.Filled.LocalOffer to Icons.Outlined.LocalOffer
    AppTab.BANKING -> Icons.Filled.AccountBalance to Icons.Outlined.AccountBalance
    AppTab.OTP_ORDERS -> Icons.Filled.Password to Icons.Outlined.Password
    AppTab.SPAM -> Icons.Filled.Report to Icons.Outlined.Report
}

private fun tabAccent(tab: AppTab) = when (tab) {
    AppTab.INBOX -> PersonalSky
    AppTab.DISCOUNTS -> DiscountAmber
    AppTab.BANKING -> BankDepositEmerald
    AppTab.OTP_ORDERS -> OtpCyan
    AppTab.SPAM -> SpamSlate
}

@Composable
private fun PayamYarBottomBar(
    selectedTab: AppTab,
    unreadInboxCount: Int,
    onSelectTab: (AppTab) -> Unit
) {
    NavigationBar(
        containerColor = ObsidianSurface,
        tonalElevation = 0.dp,
        windowInsets = WindowInsets.navigationBars
    ) {
        AppTab.entries.forEach { tab ->
            val selected = selectedTab == tab
            val (filledIcon, outlinedIcon) = tabIcons(tab)
            val accent = tabAccent(tab)
            NavigationBarItem(
                selected = selected,
                onClick = { onSelectTab(tab) },
                icon = {
                    if (tab == AppTab.INBOX && unreadInboxCount > 0) {
                        BadgedBox(
                            badge = {
                                Badge(containerColor = PersonalSky)
                            }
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
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = accent,
                    selectedTextColor = accent,
                    indicatorColor = accent.copy(alpha = 0.14f),
                    unselectedIconColor = TextMuted,
                    unselectedTextColor = TextMuted
                ),
                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
            )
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
        containerColor = ObsidianSurface,
        modifier = Modifier.fillMaxHeight()
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(vertical = 12.dp),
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
                                badge = { Badge(containerColor = PersonalSky) }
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
