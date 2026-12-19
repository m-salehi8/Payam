package com.example.ui

import android.util.Log
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.ClassifiedSmsEntity
import com.example.data.model.SmsCategory
import com.example.data.model.TransactionType
import com.example.data.repository.SmsRepository
import com.example.sms.ActiveThreadTracker
import com.example.sms.DeviceContact
import com.example.sms.SimSlotInfo
import com.example.sms.SmsAddressUtils
import com.example.ui.util.PersianFormatters
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "SmsViewModel"

enum class AppTab(val labelFa: String, val labelPersian: String) {
    INBOX("Messages", "پیام‌ها"),
    DISCOUNTS("Coupons", "تخفیف‌ها"),
    BANKING("Banking", "بانکی"),
    OTP_ORDERS("OTP & Orders", "کد و سفارش"),
    SPAM("Spam", "هرزنامه");

    fun displayLabel(isRtl: Boolean): String = if (isRtl) labelPersian else labelFa
}

enum class OtpOrderSegment(val labelFa: String, val labelPersian: String) {
    OTP("OTP Codes", "کدهای تایید"),
    ORDER("Orders & Delivery", "سفارش و مرسوله");

    fun displayLabel(isRtl: Boolean): String = if (isRtl) labelPersian else labelFa
}

@Immutable
data class ConversationThread(
    val senderAddress: String,
    val senderName: String,
    val latestMessage: ClassifiedSmsEntity,
    val messageCount: Int,
    val unreadCount: Int,
    val messages: List<ClassifiedSmsEntity>,
    val canonicalKey: String = SmsAddressUtils.canonicalThreadKey(senderAddress),
    val isSavedContact: Boolean = false,
    val draftText: String? = null
)

@Immutable
data class BankingTotals(
    val totalDeposits: Long,
    val totalWithdrawals: Long,
    val currencyLabel: String,
    val banks: List<String>
)

@Immutable
data class PayamYarUiState(
    val allMessages: List<ClassifiedSmsEntity> = emptyList(),
    val searchResults: List<ClassifiedSmsEntity> = emptyList(),
    val searchCategoryCounts: Map<SmsCategory, Int> = emptyMap(),
    val inboxThreads: List<ConversationThread> = emptyList(),
    val allThreadsBySender: Map<String, ConversationThread> = emptyMap(),
    val latestFreshOtp: ClassifiedSmsEntity? = null,
    val discounts: List<ClassifiedSmsEntity> = emptyList(),
    val banking: List<ClassifiedSmsEntity> = emptyList(),
    val otps: List<ClassifiedSmsEntity> = emptyList(),
    val orders: List<ClassifiedSmsEntity> = emptyList(),
    val spams: List<ClassifiedSmsEntity> = emptyList(),
    val totalUnreadCount: Int = 0,
    val bankingTotals: BankingTotals = BankingTotals(0L, 0L, "تومان", emptyList()),
    val selectedTab: AppTab = AppTab.INBOX,
    val otpOrderSegment: OtpOrderSegment = OtpOrderSegment.OTP,
    val isSearchActive: Boolean = false,
    val searchQuery: String = "",
    val debouncedSearchQuery: String = "",
    val searchCategoryFilter: SmsCategory? = null,
    val selectedBankFilter: String? = null,
    val showUsedCoupons: Boolean = false,
    val hasSmsPermission: Boolean = false,
    val hasSendSmsPermission: Boolean = false,
    val hasContactsPermission: Boolean = false,
    val hasPhoneStatePermission: Boolean = false,
    val isMultiSimCapable: Boolean = false,
    val availableSims: List<SimSlotInfo> = emptyList(),
    val selectedSimSubscriptionId: Int? = null,
    val isDefaultSmsApp: Boolean = false,
    val dismissedDefaultBanner: Boolean = false,
    val isSyncing: Boolean = false,
    val isSending: Boolean = false,
    val statusToast: String? = null,
    val selectedSmsForDetail: ClassifiedSmsEntity? = null,
    val selectedThreadSender: String? = null,
    val selectedThreadDraftText: String = "",
    val showNewMessageScreen: Boolean = false,
    val newMessageRecipient: String = "",
    val newMessageBody: String = "",
    val contacts: List<DeviceContact> = emptyList(),
    val showTestSmsDialog: Boolean = false,
    val showSettingsSheet: Boolean = false
)

private data class DerivedMessageData(
    val rawAllMessages: List<ClassifiedSmsEntity> = emptyList(),
    val filteredMessages: List<ClassifiedSmsEntity> = emptyList(),
    val searchResults: List<ClassifiedSmsEntity> = emptyList(),
    val searchCategoryCounts: Map<SmsCategory, Int> = emptyMap(),
    val debouncedSearchQuery: String = "",
    val inboxThreads: List<ConversationThread> = emptyList(),
    val allThreadsBySender: Map<String, ConversationThread> = emptyMap(),
    val latestFreshOtp: ClassifiedSmsEntity? = null,
    val discounts: List<ClassifiedSmsEntity> = emptyList(),
    val banking: List<ClassifiedSmsEntity> = emptyList(),
    val otps: List<ClassifiedSmsEntity> = emptyList(),
    val orders: List<ClassifiedSmsEntity> = emptyList(),
    val spams: List<ClassifiedSmsEntity> = emptyList(),
    val totalUnreadCount: Int = 0,
    val bankingTotals: BankingTotals = BankingTotals(0L, 0L, "تومان", emptyList())
)

private data class FilterCriteria(
    val searchQuery: String = "",
    val searchCategoryFilter: SmsCategory? = null,
    val selectedBankFilter: String? = null
)

private data class NavAndFilterState(
    val selectedTab: AppTab = AppTab.INBOX,
    val otpOrderSegment: OtpOrderSegment = OtpOrderSegment.OTP,
    val isSearchActive: Boolean = false,
    val searchQuery: String = "",
    val searchCategoryFilter: SmsCategory? = null,
    val selectedBankFilter: String? = null,
    val showUsedCoupons: Boolean = false,
    val selectedSmsId: Long? = null,
    val selectedThreadSender: String? = null,
    val selectedThreadDraftText: String = "",
    val showNewMessageScreen: Boolean = false,
    val newMessageRecipient: String = "",
    val newMessageBody: String = "",
    val dismissedDefaultBanner: Boolean = false,
    val showTestSmsDialog: Boolean = false,
    val showSettingsSheet: Boolean = false
)

private data class SystemStatusState(
    val hasSmsPermission: Boolean = false,
    val hasSendSmsPermission: Boolean = false,
    val hasContactsPermission: Boolean = false,
    val hasPhoneStatePermission: Boolean = false,
    val isMultiSimCapable: Boolean = false,
    val availableSims: List<SimSlotInfo> = emptyList(),
    val selectedSimSubscriptionId: Int? = null,
    val isDefaultSmsApp: Boolean = false,
    val isSyncing: Boolean = false,
    val isSending: Boolean = false,
    val statusToast: String? = null,
    val contacts: List<DeviceContact> = emptyList()
)

@OptIn(FlowPreview::class)
class SmsViewModel(
    private val repository: SmsRepository
) : ViewModel() {

    private val navState = MutableStateFlow(NavAndFilterState())
    private val initialSims = repository.getActiveSims()
    private val systemState = MutableStateFlow(
        SystemStatusState(
            hasSmsPermission = repository.hasSmsPermission(),
            hasSendSmsPermission = repository.hasSendSmsPermission(),
            hasContactsPermission = repository.hasContactsPermission(),
            hasPhoneStatePermission = repository.hasPhoneStatePermission(),
            isMultiSimCapable = repository.isMultiSimCapable(),
            availableSims = initialSims,
            selectedSimSubscriptionId = initialSims.firstOrNull { it.isDefaultSms }?.subscriptionId
                ?: initialSims.firstOrNull()?.subscriptionId,
            isDefaultSmsApp = repository.isDefaultSmsApp()
        )
    )

    private var syncJob: Job? = null
    private var contactsJob: Job? = null

    // Debounce search typing by 180ms while clearing is instantaneous (0ms)
    private val debouncedSearchQueryFlow = navState
        .map { it.searchQuery.trim() }
        .distinctUntilChanged()
        .debounce { query -> if (query.isEmpty()) 0L else 180L }

    private val filterCriteriaFlow = combine(
        debouncedSearchQueryFlow,
        navState.map { it.searchCategoryFilter }.distinctUntilChanged(),
        navState.map { it.selectedBankFilter }.distinctUntilChanged()
    ) { query, searchCat, bankFilter ->
        FilterCriteria(
            searchQuery = query,
            searchCategoryFilter = searchCat,
            selectedBankFilter = bankFilter
        )
    }.distinctUntilChanged()

    private val contactsFlow = systemState
        .map { it.contacts }
        .distinctUntilChanged()

    // Heavy filtering, contact name resolution, draft binding, banking math, and thread grouping
    // run strictly off the Main thread and NEVER re-run when typing in the chat composer.
    private val derivedMessagesFlow = combine(
        repository.allMessages,
        filterCriteriaFlow,
        contactsFlow,
        repository.drafts
    ) { allMessages, criteria, contacts, drafts ->
        val contactsByCanonical = HashMap<String, DeviceContact>(contacts.size * 2)
        for (c in contacts) {
            val key = SmsAddressUtils.canonicalThreadKey(c.phoneNumber)
            if (key.isNotEmpty() && key !in contactsByCanonical) {
                contactsByCanonical[key] = c
            }
        }

        val query = criteria.searchQuery
        val normalizedQuery = PersianFormatters.normalizeForSearch(query)
        val canonicalQuery = SmsAddressUtils.canonicalThreadKey(query)

        val queryMatchedMessages = if (normalizedQuery.isEmpty()) {
            allMessages
        } else {
            allMessages.filter { msg ->
                val canonicalAddr = SmsAddressUtils.canonicalThreadKey(msg.senderAddress)
                val resolvedContactName = contactsByCanonical[canonicalAddr]?.name
                matchesSearch(msg.body, normalizedQuery) ||
                    matchesSearch(msg.senderName, normalizedQuery) ||
                    matchesSearch(msg.senderAddress, normalizedQuery) ||
                    (resolvedContactName != null && matchesSearch(resolvedContactName, normalizedQuery)) ||
                    (canonicalQuery.length >= 3 && canonicalAddr.contains(canonicalQuery, ignoreCase = true)) ||
                    (msg.promoCode != null && matchesSearch(msg.promoCode, normalizedQuery)) ||
                    (msg.brandName != null && matchesSearch(msg.brandName, normalizedQuery)) ||
                    (msg.bankName != null && matchesSearch(msg.bankName, normalizedQuery)) ||
                    (msg.otpCode != null && matchesSearch(msg.otpCode, normalizedQuery)) ||
                    (msg.trackingCode != null && matchesSearch(msg.trackingCode, normalizedQuery))
            }
        }

        val searchCategoryCounts = if (normalizedQuery.isEmpty()) {
            emptyMap()
        } else {
            queryMatchedMessages.groupingBy { it.categoryEnum }.eachCount()
        }

        val searchResults = if (normalizedQuery.isEmpty()) {
            emptyList()
        } else if (criteria.searchCategoryFilter == null) {
            queryMatchedMessages
        } else {
            queryMatchedMessages.filter { it.categoryEnum == criteria.searchCategoryFilter }
        }

        val filteredMessages = queryMatchedMessages

        val discounts = filteredMessages
            .filter { it.categoryEnum == SmsCategory.DISCOUNT && !it.isOutgoing }
            .sortedWith(compareBy<ClassifiedSmsEntity> { it.isCouponUsed }.thenByDescending { it.timestamp })

        val allBanking = filteredMessages.filter { it.categoryEnum == SmsCategory.BANKING && !it.isOutgoing }
        val availableBanks = allBanking.mapNotNull { it.bankName?.takeIf { b -> b.isNotBlank() } }.distinct().sorted()
        val filteredBanking = if (criteria.selectedBankFilter == null) {
            allBanking
        } else {
            allBanking.filter { it.bankName == criteria.selectedBankFilter }
        }

        val deposits = filteredBanking
            .filter { it.transactionTypeEnum == TransactionType.DEPOSIT }
            .sumOf { normalizeToToman(it.amount ?: 0L, it.currencyLabel) }
        val withdrawals = filteredBanking
            .filter { it.transactionTypeEnum == TransactionType.WITHDRAWAL }
            .sumOf { normalizeToToman(it.amount ?: 0L, it.currencyLabel) }

        val otps = filteredMessages.filter { it.categoryEnum == SmsCategory.OTP && !it.isOutgoing }
        val orders = filteredMessages.filter { it.categoryEnum == SmsCategory.ORDER && !it.isOutgoing }
        val spams = filteredMessages.filter { it.categoryEnum == SmsCategory.SPAM && !it.isOutgoing }

        // Main SMS Inbox: clean non-promotional, non-discount, non-bank conversations
        val cleanInboxMessages = filteredMessages.filter { msg ->
            msg.isOutgoing ||
                msg.categoryEnum == SmsCategory.PERSONAL ||
                msg.categoryEnum == SmsCategory.ORDER ||
                msg.categoryEnum == SmsCategory.OTP
        }

        val inboxThreads = buildThreads(cleanInboxMessages, contactsByCanonical, drafts)
        val allThreadsList = buildThreads(allMessages, contactsByCanonical, drafts)
        // Index threads by canonicalKey AND raw senderAddress so deep-links & drafts always match
        val allThreadsMap = LinkedHashMap<String, ConversationThread>(allThreadsList.size * 2)
        for (thread in allThreadsList) {
            allThreadsMap[thread.senderAddress] = thread
            if (thread.canonicalKey.isNotEmpty()) {
                allThreadsMap[thread.canonicalKey] = thread
            }
        }

        val latestOtp = allMessages
            .filter { it.categoryEnum == SmsCategory.OTP && !it.otpCode.isNullOrBlank() && !it.isOutgoing }
            .maxByOrNull { it.timestamp }

        val totalUnread = allMessages.count { !it.isRead && !it.isOutgoing }

        DerivedMessageData(
            rawAllMessages = allMessages,
            filteredMessages = filteredMessages,
            searchResults = searchResults,
            searchCategoryCounts = searchCategoryCounts,
            debouncedSearchQuery = query,
            inboxThreads = inboxThreads,
            allThreadsBySender = allThreadsMap,
            latestFreshOtp = latestOtp,
            discounts = discounts,
            banking = filteredBanking,
            otps = otps,
            orders = orders,
            spams = spams,
            totalUnreadCount = totalUnread,
            bankingTotals = BankingTotals(
                totalDeposits = deposits,
                totalWithdrawals = withdrawals,
                currencyLabel = "تومان",
                banks = availableBanks
            )
        )
    }.flowOn(Dispatchers.Default)

    val uiState: StateFlow<PayamYarUiState> = combine(
        derivedMessagesFlow,
        navState,
        systemState
    ) { derived, nav, sys ->
        val selectedDetail = nav.selectedSmsId?.let { id ->
            derived.rawAllMessages.firstOrNull { it.id == id }
        }
        val resolvedThreadSender = nav.selectedThreadSender?.let { requested ->
            val thread = derived.allThreadsBySender[requested]
                ?: derived.allThreadsBySender[SmsAddressUtils.canonicalThreadKey(requested)]
            thread?.senderAddress ?: requested
        }

        PayamYarUiState(
            allMessages = derived.filteredMessages,
            searchResults = derived.searchResults,
            searchCategoryCounts = derived.searchCategoryCounts,
            inboxThreads = derived.inboxThreads,
            allThreadsBySender = derived.allThreadsBySender,
            latestFreshOtp = derived.latestFreshOtp,
            discounts = derived.discounts,
            banking = derived.banking,
            otps = derived.otps,
            orders = derived.orders,
            spams = derived.spams,
            totalUnreadCount = derived.totalUnreadCount,
            bankingTotals = derived.bankingTotals,
            selectedTab = nav.selectedTab,
            otpOrderSegment = nav.otpOrderSegment,
            isSearchActive = nav.isSearchActive,
            searchQuery = nav.searchQuery,
            debouncedSearchQuery = derived.debouncedSearchQuery,
            searchCategoryFilter = nav.searchCategoryFilter,
            selectedBankFilter = nav.selectedBankFilter,
            showUsedCoupons = nav.showUsedCoupons,
            hasSmsPermission = sys.hasSmsPermission,
            hasSendSmsPermission = sys.hasSendSmsPermission,
            hasContactsPermission = sys.hasContactsPermission,
            hasPhoneStatePermission = sys.hasPhoneStatePermission,
            isMultiSimCapable = sys.isMultiSimCapable,
            availableSims = sys.availableSims,
            selectedSimSubscriptionId = sys.selectedSimSubscriptionId,
            isDefaultSmsApp = sys.isDefaultSmsApp,
            dismissedDefaultBanner = nav.dismissedDefaultBanner,
            isSyncing = sys.isSyncing,
            isSending = sys.isSending,
            statusToast = sys.statusToast,
            selectedSmsForDetail = selectedDetail,
            selectedThreadSender = resolvedThreadSender,
            selectedThreadDraftText = nav.selectedThreadDraftText,
            showNewMessageScreen = nav.showNewMessageScreen,
            newMessageRecipient = nav.newMessageRecipient,
            newMessageBody = nav.newMessageBody,
            contacts = sys.contacts,
            showTestSmsDialog = nav.showTestSmsDialog,
            showSettingsSheet = nav.showSettingsSheet
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = PayamYarUiState(
            hasSmsPermission = repository.hasSmsPermission(),
            hasSendSmsPermission = repository.hasSendSmsPermission(),
            hasContactsPermission = repository.hasContactsPermission(),
            hasPhoneStatePermission = repository.hasPhoneStatePermission(),
            isMultiSimCapable = repository.isMultiSimCapable(),
            availableSims = initialSims,
            selectedSimSubscriptionId = initialSims.firstOrNull { it.isDefaultSms }?.subscriptionId
                ?: initialSims.firstOrNull()?.subscriptionId,
            isDefaultSmsApp = repository.isDefaultSmsApp()
        )
    )

    init {
        if (repository.hasSmsPermission()) {
            syncInbox()
        }
        if (repository.hasContactsPermission()) {
            loadContacts()
        }
    }

    override fun onCleared() {
        ActiveThreadTracker.setActiveThread(null)
        super.onCleared()
    }

    private fun matchesSearch(source: String, normalizedQuery: String): Boolean {
        if (source.isEmpty()) return false
        return PersianFormatters.normalizeForSearch(source).contains(normalizedQuery)
    }

    private fun buildThreads(
        messages: List<ClassifiedSmsEntity>,
        contactsByCanonical: Map<String, DeviceContact>,
        drafts: Map<String, String>
    ): List<ConversationThread> {
        return messages
            .groupBy { msg ->
                val key = SmsAddressUtils.canonicalThreadKey(msg.senderAddress)
                key.ifBlank { msg.senderAddress.ifBlank { msg.senderName } }
            }
            .map { (canonicalKey, msgs) ->
                val sortedDesc = msgs.sortedByDescending { it.timestamp }
                val latest = sortedDesc.first()
                val preferredAddr = latest.senderAddress.ifBlank { canonicalKey }
                val matchedContact = contactsByCanonical[canonicalKey]
                val bestName = matchedContact?.name?.takeIf { it.isNotBlank() }
                    ?: sortedDesc.firstOrNull {
                        it.senderName.isNotBlank() &&
                            it.senderName != it.senderAddress &&
                            SmsAddressUtils.canonicalThreadKey(it.senderName) != canonicalKey
                    }?.senderName
                    ?: latest.senderName.ifBlank { preferredAddr }
                val draft = drafts[canonicalKey]?.takeIf { it.isNotBlank() }

                ConversationThread(
                    senderAddress = preferredAddr,
                    senderName = bestName,
                    latestMessage = latest,
                    messageCount = sortedDesc.size,
                    unreadCount = sortedDesc.count { !it.isRead && !it.isOutgoing },
                    messages = sortedDesc.reversed(),
                    canonicalKey = canonicalKey,
                    isSavedContact = matchedContact != null,
                    draftText = draft
                )
            }
            .sortedByDescending { it.latestMessage.timestamp }
    }

    private fun normalizeToToman(amount: Long, currencyLabel: String?): Long {
        if (amount <= 0L) return 0L
        return if (currencyLabel == "ریال" && amount >= 10L) amount / 10L else amount
    }

    fun refreshSystemStatus() {
        val smsGranted = repository.hasSmsPermission()
        val sendGranted = repository.hasSendSmsPermission()
        val contactsGranted = repository.hasContactsPermission()
        val phoneStateGranted = repository.hasPhoneStatePermission()
        val isMultiSim = repository.isMultiSimCapable()
        val sims = repository.getActiveSims()
        val isDefault = repository.isDefaultSmsApp()

        val currentSelectedSim = systemState.value.selectedSimSubscriptionId
        val validSelectedSim = when {
            sims.any { it.subscriptionId == currentSelectedSim } -> currentSelectedSim
            else -> sims.firstOrNull { it.isDefaultSms }?.subscriptionId
                ?: sims.firstOrNull()?.subscriptionId
        }

        systemState.value = systemState.value.copy(
            hasSmsPermission = smsGranted,
            hasSendSmsPermission = sendGranted,
            hasContactsPermission = contactsGranted,
            hasPhoneStatePermission = phoneStateGranted,
            isMultiSimCapable = isMultiSim,
            availableSims = sims,
            selectedSimSubscriptionId = validSelectedSim,
            isDefaultSmsApp = isDefault
        )
        if (smsGranted) {
            syncInbox()
        }
        if (contactsGranted) {
            loadContacts()
        }
    }

    fun onPermissionsResult() {
        refreshSystemStatus()
    }

    fun selectSimSubscription(subscriptionId: Int) {
        systemState.value = systemState.value.copy(selectedSimSubscriptionId = subscriptionId)
        val activeSender = navState.value.selectedThreadSender
        if (!activeSender.isNullOrBlank()) {
            repository.setPreferredSimId(activeSender, subscriptionId)
        }
    }

    fun loadContacts() {
        if (contactsJob?.isActive == true) return
        contactsJob = viewModelScope.launch {
            try {
                val loaded = repository.loadContacts()
                systemState.value = systemState.value.copy(contacts = loaded)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed loading contacts", e)
            }
        }
    }

    fun syncInbox() {
        if (syncJob?.isActive == true) return
        syncJob = viewModelScope.launch {
            systemState.value = systemState.value.copy(isSyncing = true)
            try {
                val summary = repository.syncDeviceInbox()
                if (summary.newlyAdded > 0) {
                    systemState.value = systemState.value.copy(
                        statusToast = "${summary.newlyAdded} پیام جدید همگام‌سازی شد"
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Inbox sync failed", e)
                systemState.value = systemState.value.copy(
                    statusToast = "خطا در خواندن صندوق پیامک"
                )
            } finally {
                systemState.value = systemState.value.copy(isSyncing = false)
            }
        }
    }

    fun markAllAsRead() {
        viewModelScope.launch {
            try {
                val updated = repository.markAllRead()
                systemState.value = systemState.value.copy(
                    statusToast = if (updated > 0) {
                        "$updated پیام خوانده‌شده علامت‌گذاری شد"
                    } else {
                        "همه پیام‌ها خوانده شده‌اند"
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Mark all read failed", e)
            }
        }
    }

    fun markThreadsRead(senders: Collection<String>) {
        if (senders.isEmpty()) return
        viewModelScope.launch {
            try {
                repository.markThreadsRead(senders)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Bulk mark threads read failed", e)
            }
        }
    }

    fun markThreadUnread(senderAddress: String, closeIfOpen: Boolean = true) {
        val clean = senderAddress.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            try {
                val marked = repository.markThreadUnread(clean)
                if (closeIfOpen && navState.value.selectedThreadSender != null &&
                    SmsAddressUtils.canonicalThreadKey(navState.value.selectedThreadSender!!) ==
                    SmsAddressUtils.canonicalThreadKey(clean)
                ) {
                    ActiveThreadTracker.setActiveThread(null)
                    navState.value = navState.value.copy(selectedThreadSender = null)
                }
                if (marked) {
                    systemState.value = systemState.value.copy(
                        statusToast = "گفتگو به‌عنوان خوانده‌نشده علامت‌گذاری شد"
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed marking thread unread", e)
            }
        }
    }

    fun markThreadsUnread(senders: Collection<String>) {
        if (senders.isEmpty()) return
        viewModelScope.launch {
            try {
                for (sender in senders) {
                    repository.markThreadUnread(sender)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Bulk mark threads unread failed", e)
            }
        }
    }

    fun sendInActiveThread(recipientAddress: String, recipientName: String, body: String) {
        val trimmed = body.trim()
        if (trimmed.isEmpty() || systemState.value.isSending) return
        val selectedSubId = systemState.value.selectedSimSubscriptionId
        viewModelScope.launch {
            systemState.value = systemState.value.copy(isSending = true)
            try {
                repository.sendSms(
                    recipientAddress = recipientAddress,
                    recipientName = recipientName,
                    body = trimmed,
                    preferredSubscriptionId = selectedSubId
                )
                navState.value = navState.value.copy(selectedThreadDraftText = "")
            } catch (e: SecurityException) {
                Log.e(TAG, "Missing SEND_SMS permission", e)
                systemState.value = systemState.value.copy(
                    statusToast = "برای ارسال پیامک، دسترسی ارسال پیامک را فعال کنید"
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "SMS send failed", e)
                systemState.value = systemState.value.copy(
                    statusToast = "ارسال پیامک ناموفق بود: ${e.localizedMessage ?: "خطای شبکه"}"
                )
            } finally {
                systemState.value = systemState.value.copy(isSending = false)
            }
        }
    }

    fun sendNewMessage(recipientAddress: String, recipientName: String, body: String) {
        val cleanAddr = recipientAddress.trim()
        val cleanBody = body.trim()
        if (cleanAddr.isEmpty() || cleanBody.isEmpty() || systemState.value.isSending) return
        val selectedSubId = systemState.value.selectedSimSubscriptionId
        viewModelScope.launch {
            systemState.value = systemState.value.copy(isSending = true)
            try {
                val sent = repository.sendSms(
                    recipientAddress = cleanAddr,
                    recipientName = recipientName,
                    body = cleanBody,
                    preferredSubscriptionId = selectedSubId
                )
                navState.value = navState.value.copy(
                    showNewMessageScreen = false,
                    newMessageRecipient = "",
                    newMessageBody = "",
                    selectedTab = AppTab.INBOX,
                    selectedThreadSender = sent.senderAddress,
                    selectedThreadDraftText = ""
                )
                ActiveThreadTracker.setActiveThread(sent.senderAddress)
            } catch (e: SecurityException) {
                Log.e(TAG, "Missing SEND_SMS permission", e)
                systemState.value = systemState.value.copy(
                    statusToast = "برای ارسال پیامک، دسترسی ارسال پیامک را فعال کنید"
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "New SMS send failed", e)
                systemState.value = systemState.value.copy(
                    statusToast = "ارسال پیامک ناموفق بود: ${e.localizedMessage ?: "خطای شبکه"}"
                )
            } finally {
                systemState.value = systemState.value.copy(isSending = false)
            }
        }
    }

    fun handleIncomingComposeIntent(recipient: String?, initialBody: String?) {
        val cleanAddr = recipient?.trim().orEmpty()
        val cleanBody = initialBody?.trim().orEmpty()
        if (cleanAddr.isNotEmpty()) {
            val existing = uiState.value.allThreadsBySender[cleanAddr]
                ?: uiState.value.allThreadsBySender[SmsAddressUtils.canonicalThreadKey(cleanAddr)]
            if (existing != null) {
                openThread(existing.senderAddress)
                if (cleanBody.isNotEmpty()) {
                    updateThreadDraft(cleanBody)
                }
            } else {
                navState.value = navState.value.copy(
                    showNewMessageScreen = true,
                    newMessageRecipient = cleanAddr,
                    newMessageBody = cleanBody
                )
            }
        } else if (cleanBody.isNotEmpty()) {
            navState.value = navState.value.copy(
                showNewMessageScreen = true,
                newMessageBody = cleanBody
            )
        }
    }

    fun reclassifyAllMessages() {
        viewModelScope.launch {
            systemState.value = systemState.value.copy(isSyncing = true)
            try {
                val count = repository.reclassifyAllLocal()
                systemState.value = systemState.value.copy(
                    statusToast = "$count پیام مجدداً دسته‌بندی شد"
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Reclassification failed", e)
            } finally {
                systemState.value = systemState.value.copy(isSyncing = false)
            }
        }
    }

    fun submitManualTestSms(sender: String, body: String) {
        if (body.isBlank()) return
        navState.value = navState.value.copy(showTestSmsDialog = false)
        viewModelScope.launch {
            try {
                val result = repository.addAndClassifyManualTestSms(sender, body)
                systemState.value = systemState.value.copy(
                    statusToast = "ذخیره شد در ${result.categoryEnum.labelPersian}"
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Manual SMS insert error", e)
            }
        }
    }

    fun consumeStatusToast() {
        systemState.value = systemState.value.copy(statusToast = null)
    }

    fun selectTab(tab: AppTab) {
        ActiveThreadTracker.setActiveThread(null)
        navState.value = navState.value.copy(
            selectedTab = tab,
            selectedThreadSender = null,
            showNewMessageScreen = false,
            isSearchActive = false,
            searchQuery = "",
            searchCategoryFilter = null
        )
    }

    fun selectOtpOrderSegment(segment: OtpOrderSegment) {
        navState.value = navState.value.copy(otpOrderSegment = segment)
    }

    fun toggleSearch(active: Boolean) {
        navState.value = navState.value.copy(
            isSearchActive = active,
            searchQuery = if (active) navState.value.searchQuery else "",
            searchCategoryFilter = if (active) navState.value.searchCategoryFilter else null
        )
    }

    fun updateSearchQuery(query: String) {
        navState.value = navState.value.copy(searchQuery = query)
    }

    fun selectSearchCategoryFilter(category: SmsCategory?) {
        navState.value = navState.value.copy(searchCategoryFilter = category)
    }

    fun selectBankFilter(bank: String?) {
        navState.value = navState.value.copy(selectedBankFilter = bank)
    }

    fun toggleShowUsedCoupons() {
        navState.value = navState.value.copy(showUsedCoupons = !navState.value.showUsedCoupons)
    }

    fun openSmsDetail(id: Long) {
        navState.value = navState.value.copy(selectedSmsId = id)
    }

    fun closeSmsDetail() {
        navState.value = navState.value.copy(selectedSmsId = null)
    }

    fun openThread(senderAddress: String) {
        val clean = senderAddress.trim()
        if (clean.isEmpty()) return
        ActiveThreadTracker.setActiveThread(clean)
        val savedDraft = repository.getDraft(clean)
        val preferredSim = repository.getPreferredSimId(clean)
        if (preferredSim != null && systemState.value.availableSims.any { it.subscriptionId == preferredSim }) {
            systemState.value = systemState.value.copy(selectedSimSubscriptionId = preferredSim)
        }
        navState.value = navState.value.copy(
            selectedThreadSender = clean,
            selectedThreadDraftText = savedDraft,
            showNewMessageScreen = false,
            selectedSmsId = null,
            showSettingsSheet = false
        )
        viewModelScope.launch {
            try {
                repository.markThreadRead(clean)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed marking thread read", e)
            }
        }
    }

    fun closeThread() {
        val currentSender = navState.value.selectedThreadSender
        val currentDraft = navState.value.selectedThreadDraftText
        if (!currentSender.isNullOrBlank()) {
            repository.saveDraft(currentSender, currentDraft)
        }
        ActiveThreadTracker.setActiveThread(null)
        navState.value = navState.value.copy(
            selectedThreadSender = null,
            selectedThreadDraftText = ""
        )
    }

    fun updateThreadDraft(text: String) {
        navState.value = navState.value.copy(selectedThreadDraftText = text)
        val currentSender = navState.value.selectedThreadSender
        if (!currentSender.isNullOrBlank()) {
            repository.saveDraft(currentSender, text)
        }
    }

    fun openNewMessageScreen() {
        ActiveThreadTracker.setActiveThread(null)
        navState.value = navState.value.copy(
            showNewMessageScreen = true,
            newMessageRecipient = "",
            newMessageBody = ""
        )
        if (repository.hasContactsPermission() && systemState.value.contacts.isEmpty()) {
            loadContacts()
        }
    }

    fun closeNewMessageScreen() {
        navState.value = navState.value.copy(
            showNewMessageScreen = false,
            newMessageRecipient = "",
            newMessageBody = ""
        )
    }

    fun updateNewMessageRecipient(recipient: String) {
        navState.value = navState.value.copy(newMessageRecipient = recipient)
    }

    fun updateNewMessageBody(body: String) {
        navState.value = navState.value.copy(newMessageBody = body)
    }

    fun dismissDefaultSmsBanner() {
        navState.value = navState.value.copy(dismissedDefaultBanner = true)
    }

    fun setTestSmsDialogVisible(visible: Boolean) {
        navState.value = navState.value.copy(showTestSmsDialog = visible)
    }

    fun setSettingsSheetVisible(visible: Boolean) {
        navState.value = navState.value.copy(showSettingsSheet = visible)
    }

    fun toggleCouponUsed(id: Long, used: Boolean) {
        viewModelScope.launch {
            try {
                repository.setCouponUsed(id, used)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed toggling coupon used state", e)
            }
        }
    }

    fun changeCategoryManual(id: Long, category: SmsCategory) {
        viewModelScope.launch {
            try {
                repository.updateCategoryManual(id, category)
                systemState.value = systemState.value.copy(
                    statusToast = "انتقال به ${category.labelPersian}"
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed changing message category", e)
            }
        }
    }

    fun changeSenderCategoryManual(senderAddress: String, category: SmsCategory) {
        viewModelScope.launch {
            try {
                repository.updateSenderCategoryManual(senderAddress, category)
                ActiveThreadTracker.setActiveThread(null)
                navState.value = navState.value.copy(selectedThreadSender = null)
                systemState.value = systemState.value.copy(
                    statusToast = "همه پیام‌های این فرستنده به ${category.labelPersian} منتقل شد"
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed changing sender category", e)
            }
        }
    }

    fun deleteMessage(id: Long) {
        viewModelScope.launch {
            try {
                repository.deleteMessage(id)
                if (navState.value.selectedSmsId == id) {
                    navState.value = navState.value.copy(selectedSmsId = null)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed deleting message", e)
            }
        }
    }

    fun deleteMessagesByIds(ids: Collection<Long>, senderAddressesToClearDrafts: Collection<String> = emptyList()) {
        if (ids.isEmpty()) return
        viewModelScope.launch {
            try {
                for (id in ids) {
                    repository.deleteMessage(id)
                }
                for (sender in senderAddressesToClearDrafts) {
                    repository.clearDraft(sender)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed deleting messages", e)
            }
        }
    }

    class Factory(
        private val repository: SmsRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SmsViewModel(repository) as T
        }
    }
}
