package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.ClassifiedSmsEntity
import com.example.data.model.SmsCategory
import com.example.data.model.TransactionType
import com.example.data.repository.SmsRepository
import com.example.sms.DeviceContact
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "SmsViewModel"

enum class AppTab(val labelFa: String) {
    INBOX("Messages"),
    DISCOUNTS("Coupons"),
    BANKING("Banking"),
    OTP_ORDERS("OTP & Orders"),
    SPAM("Spam")
}

enum class OtpOrderSegment(val labelFa: String) {
    OTP("OTP Codes"),
    ORDER("Orders & Delivery")
}

data class ConversationThread(
    val senderAddress: String,
    val senderName: String,
    val latestMessage: ClassifiedSmsEntity,
    val messageCount: Int,
    val unreadCount: Int,
    val messages: List<ClassifiedSmsEntity>
)

data class BankingTotals(
    val totalDeposits: Long,
    val totalWithdrawals: Long,
    val currencyLabel: String,
    val banks: List<String>
)

data class PayamYarUiState(
    val allMessages: List<ClassifiedSmsEntity> = emptyList(),
    val inboxThreads: List<ConversationThread> = emptyList(),
    val allThreadsBySender: Map<String, ConversationThread> = emptyMap(),
    val latestFreshOtp: ClassifiedSmsEntity? = null,
    val discounts: List<ClassifiedSmsEntity> = emptyList(),
    val banking: List<ClassifiedSmsEntity> = emptyList(),
    val otps: List<ClassifiedSmsEntity> = emptyList(),
    val orders: List<ClassifiedSmsEntity> = emptyList(),
    val spams: List<ClassifiedSmsEntity> = emptyList(),
    val totalUnreadCount: Int = 0,
    val bankingTotals: BankingTotals = BankingTotals(0L, 0L, "Toman", emptyList()),
    val selectedTab: AppTab = AppTab.INBOX,
    val otpOrderSegment: OtpOrderSegment = OtpOrderSegment.OTP,
    val isSearchActive: Boolean = false,
    val searchQuery: String = "",
    val selectedBankFilter: String? = null,
    val showUsedCoupons: Boolean = false,
    val hasSmsPermission: Boolean = false,
    val hasSendSmsPermission: Boolean = false,
    val hasContactsPermission: Boolean = false,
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

private data class NavAndFilterState(
    val selectedTab: AppTab = AppTab.INBOX,
    val otpOrderSegment: OtpOrderSegment = OtpOrderSegment.OTP,
    val isSearchActive: Boolean = false,
    val searchQuery: String = "",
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
    val isDefaultSmsApp: Boolean = false,
    val isSyncing: Boolean = false,
    val isSending: Boolean = false,
    val statusToast: String? = null,
    val contacts: List<DeviceContact> = emptyList()
)

class SmsViewModel(
    private val repository: SmsRepository
) : ViewModel() {

    private val navState = MutableStateFlow(NavAndFilterState())
    private val systemState = MutableStateFlow(
        SystemStatusState(
            hasSmsPermission = repository.hasSmsPermission(),
            hasSendSmsPermission = repository.hasSendSmsPermission(),
            hasContactsPermission = repository.hasContactsPermission(),
            isDefaultSmsApp = repository.isDefaultSmsApp()
        )
    )

    val uiState: StateFlow<PayamYarUiState> = combine(
        repository.allMessages,
        navState,
        systemState
    ) { allMessages, nav, sys ->
        val query = nav.searchQuery.trim()
        val filteredMessages = if (query.isBlank()) {
            allMessages
        } else {
            allMessages.filter { msg ->
                msg.body.contains(query, ignoreCase = true) ||
                    msg.senderName.contains(query, ignoreCase = true) ||
                    msg.senderAddress.contains(query, ignoreCase = true) ||
                    msg.promoCode?.contains(query, ignoreCase = true) == true ||
                    msg.brandName?.contains(query, ignoreCase = true) == true ||
                    msg.bankName?.contains(query, ignoreCase = true) == true ||
                    msg.otpCode?.contains(query, ignoreCase = true) == true ||
                    msg.trackingCode?.contains(query, ignoreCase = true) == true
            }
        }

        val discounts = filteredMessages
            .filter { it.categoryEnum == SmsCategory.DISCOUNT && !it.isOutgoing }
            .sortedWith(compareBy<ClassifiedSmsEntity> { it.isCouponUsed }.thenByDescending { it.timestamp })

        val allBanking = filteredMessages.filter { it.categoryEnum == SmsCategory.BANKING && !it.isOutgoing }
        val availableBanks = allBanking.mapNotNull { it.bankName?.takeIf { b -> b.isNotBlank() } }.distinct().sorted()
        val filteredBanking = if (nav.selectedBankFilter == null) {
            allBanking
        } else {
            allBanking.filter { it.bankName == nav.selectedBankFilter }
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

        // Main SMS Inbox: clean non-promotional, non-discount, non-bank conversations (Personal + Outgoing + Orders + OTPs)
        val cleanInboxMessages = filteredMessages.filter { msg ->
            msg.isOutgoing ||
                msg.categoryEnum == SmsCategory.PERSONAL ||
                msg.categoryEnum == SmsCategory.ORDER ||
                msg.categoryEnum == SmsCategory.OTP
        }

        val inboxThreads = buildThreads(cleanInboxMessages)
        val allThreadsMap = buildThreads(allMessages).associateBy { it.senderAddress }

        val selectedDetail = nav.selectedSmsId?.let { id -> allMessages.firstOrNull { it.id == id } }

        val latestOtp = allMessages
            .filter { it.categoryEnum == SmsCategory.OTP && !it.otpCode.isNullOrBlank() && !it.isOutgoing }
            .maxByOrNull { it.timestamp }

        val totalUnread = allMessages.count { !it.isRead && !it.isOutgoing }

        PayamYarUiState(
            allMessages = filteredMessages,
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
                currencyLabel = "Toman",
                banks = availableBanks
            ),
            selectedTab = nav.selectedTab,
            otpOrderSegment = nav.otpOrderSegment,
            isSearchActive = nav.isSearchActive,
            searchQuery = nav.searchQuery,
            selectedBankFilter = nav.selectedBankFilter,
            showUsedCoupons = nav.showUsedCoupons,
            hasSmsPermission = sys.hasSmsPermission,
            hasSendSmsPermission = sys.hasSendSmsPermission,
            hasContactsPermission = sys.hasContactsPermission,
            isDefaultSmsApp = sys.isDefaultSmsApp,
            dismissedDefaultBanner = nav.dismissedDefaultBanner,
            isSyncing = sys.isSyncing,
            isSending = sys.isSending,
            statusToast = sys.statusToast,
            selectedSmsForDetail = selectedDetail,
            selectedThreadSender = nav.selectedThreadSender,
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

    private fun buildThreads(messages: List<ClassifiedSmsEntity>): List<ConversationThread> {
        return messages
            .groupBy { it.senderAddress.ifBlank { it.senderName } }
            .map { (addr, msgs) ->
                val sortedDesc = msgs.sortedByDescending { it.timestamp }
                val bestName = sortedDesc.firstOrNull { it.senderName.isNotBlank() && it.senderName != addr }?.senderName
                    ?: sortedDesc.first().senderName.ifBlank { addr }
                ConversationThread(
                    senderAddress = addr,
                    senderName = bestName,
                    latestMessage = sortedDesc.first(),
                    messageCount = sortedDesc.size,
                    unreadCount = sortedDesc.count { !it.isRead && !it.isOutgoing },
                    messages = sortedDesc.reversed()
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
        val isDefault = repository.isDefaultSmsApp()
        systemState.value = systemState.value.copy(
            hasSmsPermission = smsGranted,
            hasSendSmsPermission = sendGranted,
            hasContactsPermission = contactsGranted,
            isDefaultSmsApp = isDefault
        )
        if (smsGranted) {
            syncInbox()
        }
        if (contactsGranted && systemState.value.contacts.isEmpty()) {
            loadContacts()
        }
    }

    fun onPermissionsResult() {
        refreshSystemStatus()
    }

    fun loadContacts() {
        viewModelScope.launch {
            val loaded = repository.loadContacts()
            systemState.value = systemState.value.copy(contacts = loaded)
        }
    }

    fun syncInbox() {
        viewModelScope.launch {
            systemState.value = systemState.value.copy(isSyncing = true)
            try {
                val summary = repository.syncDeviceInbox()
                if (summary.newlyAdded > 0) {
                    systemState.value = systemState.value.copy(
                        statusToast = "${summary.newlyAdded} new messages synced"
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Inbox sync failed", e)
                systemState.value = systemState.value.copy(
                    statusToast = "Could not read SMS inbox"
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
                        "Marked $updated messages as read"
                    } else {
                        "All messages are already read"
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Mark all read failed", e)
            }
        }
    }

    fun sendInActiveThread(recipientAddress: String, recipientName: String, body: String) {
        val trimmed = body.trim()
        if (trimmed.isEmpty() || systemState.value.isSending) return
        viewModelScope.launch {
            systemState.value = systemState.value.copy(isSending = true)
            try {
                repository.sendSms(recipientAddress, recipientName, trimmed)
                navState.value = navState.value.copy(selectedThreadDraftText = "")
            } catch (e: SecurityException) {
                Log.e(TAG, "Missing SEND_SMS permission", e)
                systemState.value = systemState.value.copy(
                    statusToast = "Please grant Send SMS permission to send messages"
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "SMS send failed", e)
                systemState.value = systemState.value.copy(
                    statusToast = e.localizedMessage ?: "Failed to send SMS"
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
        viewModelScope.launch {
            systemState.value = systemState.value.copy(isSending = true)
            try {
                val sent = repository.sendSms(cleanAddr, recipientName, cleanBody)
                navState.value = navState.value.copy(
                    showNewMessageScreen = false,
                    newMessageRecipient = "",
                    newMessageBody = "",
                    selectedTab = AppTab.INBOX,
                    selectedThreadSender = sent.senderAddress,
                    selectedThreadDraftText = ""
                )
            } catch (e: SecurityException) {
                Log.e(TAG, "Missing SEND_SMS permission", e)
                systemState.value = systemState.value.copy(
                    statusToast = "Please grant Send SMS permission to send messages"
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "New SMS send failed", e)
                systemState.value = systemState.value.copy(
                    statusToast = e.localizedMessage ?: "Failed to send SMS"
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
            if (existing != null) {
                openThread(cleanAddr)
                if (cleanBody.isNotEmpty()) {
                    navState.value = navState.value.copy(selectedThreadDraftText = cleanBody)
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
                    statusToast = "Reclassified $count messages"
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
                    statusToast = "Saved to ${result.categoryEnum.labelFa}"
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
        navState.value = navState.value.copy(
            selectedTab = tab,
            selectedThreadSender = null,
            showNewMessageScreen = false,
            isSearchActive = false,
            searchQuery = ""
        )
    }

    fun selectOtpOrderSegment(segment: OtpOrderSegment) {
        navState.value = navState.value.copy(otpOrderSegment = segment)
    }

    fun toggleSearch(active: Boolean) {
        navState.value = navState.value.copy(
            isSearchActive = active,
            searchQuery = if (active) navState.value.searchQuery else ""
        )
    }

    fun updateSearchQuery(query: String) {
        navState.value = navState.value.copy(searchQuery = query)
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
        navState.value = navState.value.copy(
            selectedThreadSender = senderAddress,
            showNewMessageScreen = false
        )
        viewModelScope.launch {
            repository.markThreadRead(senderAddress)
        }
    }

    fun closeThread() {
        navState.value = navState.value.copy(
            selectedThreadSender = null,
            selectedThreadDraftText = ""
        )
    }

    fun updateThreadDraft(text: String) {
        navState.value = navState.value.copy(selectedThreadDraftText = text)
    }

    fun openNewMessageScreen() {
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
        viewModelScope.launch { repository.setCouponUsed(id, used) }
    }

    fun changeCategoryManual(id: Long, category: SmsCategory) {
        viewModelScope.launch {
            repository.updateCategoryManual(id, category)
            systemState.value = systemState.value.copy(
                statusToast = "Moved to ${category.labelFa}"
            )
        }
    }

    fun changeSenderCategoryManual(senderAddress: String, category: SmsCategory) {
        viewModelScope.launch {
            repository.updateSenderCategoryManual(senderAddress, category)
            navState.value = navState.value.copy(selectedThreadSender = null)
            systemState.value = systemState.value.copy(
                statusToast = "Moved all messages from this sender to ${category.labelFa}"
            )
        }
    }

    fun deleteMessage(id: Long) {
        viewModelScope.launch {
            repository.deleteMessage(id)
            if (navState.value.selectedSmsId == id) {
                navState.value = navState.value.copy(selectedSmsId = null)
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
