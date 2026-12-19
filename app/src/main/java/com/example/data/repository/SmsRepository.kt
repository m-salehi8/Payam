package com.example.data.repository

import android.content.Context
import com.example.data.local.ClassifiedSmsEntity
import com.example.data.local.SmsDao
import com.example.data.local.ThreadDraftStore
import com.example.data.model.ClassificationSource
import com.example.data.model.SmsCategory
import com.example.data.parser.LocalPersianSmsParser
import com.example.sms.DefaultSmsRoleHelper
import com.example.sms.DeviceContact
import com.example.sms.SimCardManager
import com.example.sms.SimSlotInfo
import com.example.sms.SmsAddressUtils
import com.example.sms.SmsContentReader
import com.example.sms.SmsNotificationHelper
import com.example.sms.SmsSender
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.math.abs

data class SyncSummary(
    val totalRead: Int,
    val newlyAdded: Int
)

class SmsRepository(
    context: Context,
    private val smsDao: SmsDao,
    private val smsContentReader: SmsContentReader,
    private val smsSender: SmsSender
) {
    private val appContext = context.applicationContext
    private val syncMutex = Mutex()
    private val simCardManager = SimCardManager(appContext)
    private val draftStore = ThreadDraftStore(appContext)

    val allMessages: Flow<List<ClassifiedSmsEntity>> = smsDao.observeAll()
    val drafts: StateFlow<Map<String, String>> = draftStore.drafts

    fun hasSmsPermission(): Boolean = smsContentReader.hasReadSmsPermission()

    fun hasSendSmsPermission(): Boolean = smsContentReader.hasSendSmsPermission()

    fun hasContactsPermission(): Boolean = smsContentReader.hasContactsPermission()

    fun hasPhoneStatePermission(): Boolean = simCardManager.hasPhoneStatePermission()

    fun isMultiSimCapable(): Boolean = simCardManager.isMultiSimCapable()

    fun getActiveSims(): List<SimSlotInfo> = simCardManager.getActiveSims()

    fun getDraft(senderAddress: String): String = draftStore.getDraft(senderAddress)

    fun saveDraft(senderAddress: String, text: String) = draftStore.saveDraft(senderAddress, text)

    fun clearDraft(senderAddress: String) = draftStore.clearDraft(senderAddress)

    fun getPreferredSimId(senderAddress: String): Int? = draftStore.getPreferredSimId(senderAddress)

    fun setPreferredSimId(senderAddress: String, subscriptionId: Int) =
        draftStore.setPreferredSimId(senderAddress, subscriptionId)

    fun isDefaultSmsApp(): Boolean = DefaultSmsRoleHelper.isDefaultSmsApp(appContext)

    suspend fun loadContacts(): List<DeviceContact> = smsContentReader.readDeviceContacts()

    /**
     * Thread-safe, deduplicated sync from Android's Telephony.Sms provider into Room.
     * Serialized with [syncMutex] so overlapping launch/resume/incoming syncs never race or duplicate rows.
     */
    suspend fun syncDeviceInbox(): SyncSummary = syncMutex.withLock {
        withContext(Dispatchers.IO) {
            val rawList = smsContentReader.readAllMessages(limit = 500)
            if (rawList.isEmpty()) return@withContext SyncSummary(0, 0)

            val existingAll = smsDao.getAllOnce()
            val existingById = existingAll.associateBy { it.id }

            // Track negative synthetic-ID entries (e.g., from SmsBroadcastReceiver when non-default)
            // so we can seamlessly replace them with real positive Telephony _ID rows without duplication.
            val syntheticRows = existingAll.filter { it.id < 0L }
            val syntheticIdsToDelete = mutableListOf<Long>()
            val itemsToInsert = mutableListOf<ClassifiedSmsEntity>()
            val itemsToUpdate = mutableListOf<ClassifiedSmsEntity>()

            for (raw in rawList) {
                val existing = existingById[raw.id]
                if (existing != null) {
                    // Keep Room read status in sync if system marked it read
                    if (!existing.isRead && raw.isRead) {
                        itemsToUpdate.add(existing.copy(isRead = true))
                    }
                    continue
                }

                val rawCanonical = SmsAddressUtils.canonicalThreadKey(raw.senderAddress)
                val matchedSynthetic = syntheticRows.firstOrNull { syn ->
                    syn.id !in syntheticIdsToDelete &&
                        syn.body == raw.body &&
                        SmsAddressUtils.canonicalThreadKey(syn.senderAddress) == rawCanonical &&
                        abs(syn.timestamp - raw.timestamp) <= 60_000L
                }

                val entity = if (raw.isOutgoing) {
                    ClassifiedSmsEntity(
                        id = raw.id,
                        senderAddress = raw.senderAddress,
                        senderName = raw.senderName,
                        body = raw.body,
                        timestamp = raw.timestamp,
                        category = SmsCategory.PERSONAL.name,
                        classificationSource = ClassificationSource.LOCAL.name,
                        confidence = 1.0f,
                        isOutgoing = true,
                        isRead = true
                    )
                } else {
                    LocalPersianSmsParser.parse(
                        id = raw.id,
                        senderAddress = raw.senderAddress,
                        senderName = raw.senderName,
                        body = raw.body,
                        timestamp = raw.timestamp
                    ).copy(
                        isOutgoing = false,
                        isRead = raw.isRead || (matchedSynthetic?.isRead == true)
                    )
                }

                val finalEntity = if (matchedSynthetic != null) {
                    syntheticIdsToDelete.add(matchedSynthetic.id)
                    entity.copy(
                        category = if (matchedSynthetic.sourceEnum == ClassificationSource.MANUAL) {
                            matchedSynthetic.category
                        } else {
                            entity.category
                        },
                        classificationSource = if (matchedSynthetic.sourceEnum == ClassificationSource.MANUAL) {
                            matchedSynthetic.classificationSource
                        } else {
                            entity.classificationSource
                        },
                        isCouponUsed = matchedSynthetic.isCouponUsed,
                        isPinned = matchedSynthetic.isPinned
                    )
                } else {
                    entity
                }

                itemsToInsert.add(finalEntity)
            }

            if (syntheticIdsToDelete.isNotEmpty()) {
                smsDao.deleteByIds(syntheticIdsToDelete)
            }
            if (itemsToInsert.isNotEmpty()) {
                smsDao.insertAllIgnore(itemsToInsert)
            }
            if (itemsToUpdate.isNotEmpty()) {
                smsDao.upsertAll(itemsToUpdate)
            }

            val trulyNew = (itemsToInsert.size - syntheticIdsToDelete.size).coerceAtLeast(0)
            SyncSummary(totalRead = rawList.size, newlyAdded = trulyNew)
        }
    }

    suspend fun sendSms(
        recipientAddress: String,
        recipientName: String,
        body: String,
        preferredSubscriptionId: Int? = null
    ): ClassifiedSmsEntity = withContext(Dispatchers.IO) {
        val resolvedName = recipientName.ifBlank {
            smsContentReader.resolveContactName(recipientAddress) ?: recipientAddress
        }
        val sentEntity = smsSender.sendSms(
            recipientAddress = recipientAddress,
            recipientName = resolvedName,
            body = body,
            preferredSubscriptionId = preferredSubscriptionId
        )
        smsDao.upsert(sentEntity)
        draftStore.clearDraft(recipientAddress)
        if (preferredSubscriptionId != null && preferredSubscriptionId >= 0) {
            draftStore.setPreferredSimId(recipientAddress, preferredSubscriptionId)
        }
        sentEntity
    }

    suspend fun markThreadRead(senderAddress: String) = withContext(Dispatchers.IO) {
        val variants = SmsAddressUtils.addressVariants(senderAddress)
        if (variants.isNotEmpty()) {
            smsDao.markThreadAsReadByAddresses(variants)
        } else {
            smsDao.markThreadAsRead(senderAddress)
        }
        smsContentReader.markThreadReadInSystem(senderAddress)
        SmsNotificationHelper.cancelThreadNotification(appContext, senderAddress)
    }

    suspend fun markThreadsRead(senders: Collection<String>) = withContext(Dispatchers.IO) {
        for (sender in senders) {
            val variants = SmsAddressUtils.addressVariants(sender)
            if (variants.isNotEmpty()) {
                smsDao.markThreadAsReadByAddresses(variants)
            } else {
                smsDao.markThreadAsRead(sender)
            }
            smsContentReader.markThreadReadInSystem(sender)
            SmsNotificationHelper.cancelThreadNotification(appContext, sender)
        }
    }

    suspend fun markThreadUnread(senderAddress: String): Boolean = withContext(Dispatchers.IO) {
        val variants = SmsAddressUtils.addressVariants(senderAddress)
        val updated = if (variants.isNotEmpty()) {
            smsDao.markLatestIncomingUnreadByAddresses(variants)
        } else {
            0
        }
        smsContentReader.markThreadUnreadInSystem(senderAddress)
        updated > 0
    }

    suspend fun markAllRead(): Int = withContext(Dispatchers.IO) {
        val count = smsDao.markAllAsRead()
        smsContentReader.markAllReadInSystem()
        SmsNotificationHelper.cancelAllNotifications(appContext)
        count
    }

    suspend fun reclassifyAllLocal(): Int = withContext(Dispatchers.IO) {
        val all = smsDao.getAllOnce()
        val updated = all.mapNotNull { existing ->
            if (existing.sourceEnum == ClassificationSource.MANUAL || existing.isOutgoing) return@mapNotNull null
            val reparsed = LocalPersianSmsParser.parse(
                id = existing.id,
                senderAddress = existing.senderAddress,
                senderName = existing.senderName,
                body = existing.body,
                timestamp = existing.timestamp
            )
            reparsed.copy(
                isCouponUsed = existing.isCouponUsed,
                isPinned = existing.isPinned,
                isOutgoing = false,
                isRead = existing.isRead
            )
        }
        if (updated.isNotEmpty()) {
            smsDao.upsertAll(updated)
        }
        updated.size
    }

    suspend fun addAndClassifyManualTestSms(
        sender: String,
        body: String
    ): ClassifiedSmsEntity = withContext(Dispatchers.IO) {
        val id = -System.currentTimeMillis()
        val cleanSender = sender.trim().ifBlank { "Test Sender" }
        val localParsed = LocalPersianSmsParser.parse(
            id = id,
            senderAddress = cleanSender,
            senderName = cleanSender,
            body = body.trim(),
            timestamp = System.currentTimeMillis()
        )
        smsDao.upsert(localParsed)
        localParsed
    }

    suspend fun setCouponUsed(id: Long, used: Boolean) = withContext(Dispatchers.IO) {
        smsDao.setCouponUsed(id, used)
    }

    suspend fun updateCategoryManual(id: Long, category: SmsCategory) = withContext(Dispatchers.IO) {
        smsDao.updateCategoryManual(id, category.name)
    }

    suspend fun updateSenderCategoryManual(senderAddress: String, category: SmsCategory) = withContext(Dispatchers.IO) {
        val variants = SmsAddressUtils.addressVariants(senderAddress)
        if (variants.isNotEmpty()) {
            smsDao.updateSenderCategoryManualByAddresses(variants, category.name)
        } else {
            smsDao.updateSenderCategoryManual(senderAddress, category.name)
        }
    }

    suspend fun deleteMessage(id: Long) = withContext(Dispatchers.IO) {
        smsDao.deleteById(id)
        smsContentReader.deleteMessageInSystem(id)
    }
}
