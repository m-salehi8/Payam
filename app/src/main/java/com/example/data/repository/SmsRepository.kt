package com.example.data.repository

import android.content.Context
import com.example.data.local.ClassifiedSmsEntity
import com.example.data.local.SmsDao
import com.example.data.model.ClassificationSource
import com.example.data.model.SmsCategory
import com.example.data.parser.LocalPersianSmsParser
import com.example.sms.DefaultSmsRoleHelper
import com.example.sms.DeviceContact
import com.example.sms.SmsContentReader
import com.example.sms.SmsSender
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

data class SyncSummary(
    val totalRead: Int,
    val newlyAdded: Int
)

class SmsRepository(
    private val context: Context,
    private val smsDao: SmsDao,
    private val smsContentReader: SmsContentReader,
    private val smsSender: SmsSender
) {
    val allMessages: Flow<List<ClassifiedSmsEntity>> = smsDao.observeAll()

    fun hasSmsPermission(): Boolean = smsContentReader.hasReadSmsPermission()

    fun hasSendSmsPermission(): Boolean = smsContentReader.hasSendSmsPermission()

    fun hasContactsPermission(): Boolean = smsContentReader.hasContactsPermission()

    fun isDefaultSmsApp(): Boolean = DefaultSmsRoleHelper.isDefaultSmsApp(context)

    suspend fun loadContacts(): List<DeviceContact> = smsContentReader.readDeviceContacts()

    suspend fun syncDeviceInbox(): SyncSummary = withContext(Dispatchers.IO) {
        val rawList = smsContentReader.readAllMessages(limit = 500)
        if (rawList.isEmpty()) return@withContext SyncSummary(0, 0)

        val existingIds = smsDao.getAllIds().toHashSet()
        val newItems = rawList.filter { it.id !in existingIds }.map { raw ->
            if (raw.isOutgoing) {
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
                    isRead = raw.isRead
                )
            }
        }
        if (newItems.isNotEmpty()) {
            smsDao.insertAllIgnore(newItems)
        }
        SyncSummary(totalRead = rawList.size, newlyAdded = newItems.size)
    }

    suspend fun sendSms(
        recipientAddress: String,
        recipientName: String,
        body: String
    ): ClassifiedSmsEntity = withContext(Dispatchers.IO) {
        val resolvedName = recipientName.ifBlank {
            smsContentReader.resolveContactName(recipientAddress) ?: recipientAddress
        }
        val sentEntity = smsSender.sendSms(
            recipientAddress = recipientAddress,
            recipientName = resolvedName,
            body = body
        )
        smsDao.upsert(sentEntity)
        sentEntity
    }

    suspend fun markThreadRead(senderAddress: String) = withContext(Dispatchers.IO) {
        smsDao.markThreadAsRead(senderAddress)
        smsContentReader.markThreadReadInSystem(senderAddress)
    }

    suspend fun markAllRead(): Int = withContext(Dispatchers.IO) {
        val count = smsDao.markAllAsRead()
        smsContentReader.markAllReadInSystem()
        com.example.sms.SmsNotificationHelper.cancelAllNotifications(context)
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

    suspend fun setCouponUsed(id: Long, used: Boolean) = smsDao.setCouponUsed(id, used)

    suspend fun updateCategoryManual(id: Long, category: SmsCategory) =
        smsDao.updateCategoryManual(id, category.name)

    suspend fun updateSenderCategoryManual(senderAddress: String, category: SmsCategory) =
        smsDao.updateSenderCategoryManual(senderAddress, category.name)

    suspend fun deleteMessage(id: Long) = smsDao.deleteById(id)
}
