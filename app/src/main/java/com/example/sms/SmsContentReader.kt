package com.example.sms

import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import android.provider.Telephony
import android.util.Log
import androidx.compose.runtime.Immutable
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val TAG = "SmsContentReader"

data class RawSmsMessage(
    val id: Long,
    val senderAddress: String,
    val senderName: String,
    val body: String,
    val timestamp: Long,
    val isOutgoing: Boolean,
    val isRead: Boolean
)

@Immutable
data class DeviceContact(
    val name: String,
    val phoneNumber: String
)

class SmsContentReader(context: Context) {

    private val appContext = context.applicationContext

    fun hasReadSmsPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.READ_SMS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun hasSendSmsPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.SEND_SMS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun hasContactsPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED
    }

    suspend fun readAllMessages(limit: Int = 500): List<RawSmsMessage> = withContext(Dispatchers.IO) {
        if (!hasReadSmsPermission()) return@withContext emptyList()

        val canReadContacts = hasContactsPermission()
        val contactCache = mutableMapOf<String, String>()
        val messages = mutableListOf<RawSmsMessage>()

        val projection = arrayOf(
            Telephony.Sms._ID,
            Telephony.Sms.ADDRESS,
            Telephony.Sms.BODY,
            Telephony.Sms.DATE,
            Telephony.Sms.TYPE,
            Telephony.Sms.READ
        )

        runCatching {
            appContext.contentResolver.query(
                Telephony.Sms.CONTENT_URI,
                projection,
                null,
                null,
                "${Telephony.Sms.DATE} DESC"
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndex(Telephony.Sms._ID)
                val addrIdx = cursor.getColumnIndex(Telephony.Sms.ADDRESS)
                val bodyIdx = cursor.getColumnIndex(Telephony.Sms.BODY)
                val dateIdx = cursor.getColumnIndex(Telephony.Sms.DATE)
                val typeIdx = cursor.getColumnIndex(Telephony.Sms.TYPE)
                val readIdx = cursor.getColumnIndex(Telephony.Sms.READ)

                var count = 0
                while (cursor.moveToNext() && count < limit) {
                    val id = if (idIdx >= 0) cursor.getLong(idIdx) else continue
                    val address = if (addrIdx >= 0) cursor.getString(addrIdx).orEmpty().trim() else ""
                    val body = if (bodyIdx >= 0) cursor.getString(bodyIdx).orEmpty() else ""
                    val date = if (dateIdx >= 0) cursor.getLong(dateIdx) else System.currentTimeMillis()
                    val type = if (typeIdx >= 0) cursor.getInt(typeIdx) else Telephony.Sms.MESSAGE_TYPE_INBOX
                    val readInt = if (readIdx >= 0) cursor.getInt(readIdx) else 1

                    if (body.isBlank() || address.isBlank()) continue
                    if (type == Telephony.Sms.MESSAGE_TYPE_DRAFT) continue

                    val isOutgoing = type != Telephony.Sms.MESSAGE_TYPE_INBOX
                    val isRead = isOutgoing || readInt == 1

                    val displayName = if (canReadContacts) {
                        val cacheKey = SmsAddressUtils.canonicalThreadKey(address)
                        contactCache.getOrPut(cacheKey) { resolveContactName(address) ?: address }
                    } else {
                        address
                    }

                    messages.add(
                        RawSmsMessage(
                            id = id,
                            senderAddress = address,
                            senderName = displayName,
                            body = body,
                            timestamp = date,
                            isOutgoing = isOutgoing,
                            isRead = isRead
                        )
                    )
                    count++
                }
            }
        }.onFailure { e ->
            Log.e(TAG, "Error querying Telephony.Sms content provider", e)
        }

        messages
    }

    suspend fun readDeviceContacts(limit: Int = 2000): List<DeviceContact> = withContext(Dispatchers.IO) {
        if (!hasContactsPermission()) return@withContext emptyList()
        val seen = LinkedHashMap<String, DeviceContact>()
        runCatching {
            appContext.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                    ContactsContract.CommonDataKinds.Phone.NUMBER
                ),
                null,
                null,
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC"
            )?.use { cursor ->
                val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val numIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                while (cursor.moveToNext() && seen.size < limit) {
                    val name = if (nameIdx >= 0) cursor.getString(nameIdx).orEmpty().trim() else ""
                    val rawNum = if (numIdx >= 0) cursor.getString(numIdx).orEmpty().trim() else ""
                    val normalizedKey = SmsAddressUtils.canonicalThreadKey(rawNum)
                    if (name.isNotBlank() && normalizedKey.length >= 4 && normalizedKey !in seen) {
                        seen[normalizedKey] = DeviceContact(name = name, phoneNumber = rawNum)
                    }
                }
            }
        }.onFailure { e ->
            Log.e(TAG, "Error querying device contacts", e)
        }
        seen.values.toList()
    }

    /**
     * Marks all unread incoming SMS for a conversation as read & seen in Android's Telephony.Sms provider,
     * matching both by resolved thread_id and all address formatting variants (+989..., 09...).
     */
    fun markThreadReadInSystem(senderAddress: String) {
        if (!DefaultSmsRoleHelper.isDefaultSmsApp(appContext) || senderAddress.isBlank()) return
        runCatching {
            val values = ContentValues().apply {
                put(Telephony.Sms.READ, 1)
                put(Telephony.Sms.SEEN, 1)
            }

            // 1. Update by Telephony thread_id (most reliable across carrier formatting differences)
            val threadId = SmsAddressUtils.resolveThreadId(appContext, senderAddress)
            if (threadId != null && threadId > 0L) {
                appContext.contentResolver.update(
                    Telephony.Sms.Inbox.CONTENT_URI,
                    values,
                    "${Telephony.Sms.THREAD_ID} = ? AND (${Telephony.Sms.READ} = 0 OR ${Telephony.Sms.SEEN} = 0)",
                    arrayOf(threadId.toString())
                )
            }

            // 2. Also update by all normalized address variants for belt-and-suspenders reliability
            val variants = SmsAddressUtils.addressVariants(senderAddress)
            if (variants.isNotEmpty()) {
                val placeholders = variants.joinToString(",") { "?" }
                appContext.contentResolver.update(
                    Telephony.Sms.Inbox.CONTENT_URI,
                    values,
                    "${Telephony.Sms.ADDRESS} IN ($placeholders) AND (${Telephony.Sms.READ} = 0 OR ${Telephony.Sms.SEEN} = 0)",
                    variants.toTypedArray()
                )
            }
        }.onFailure { e ->
            Log.w(TAG, "Failed marking thread as read in Telephony provider", e)
        }
    }

    /**
     * Marks the most recent incoming SMS of a thread as unread in Android's Telephony.Sms provider
     * when PayamYar is Default SMS App.
     */
    fun markThreadUnreadInSystem(senderAddress: String) {
        if (!DefaultSmsRoleHelper.isDefaultSmsApp(appContext) || senderAddress.isBlank()) return
        runCatching {
            val variants = SmsAddressUtils.addressVariants(senderAddress)
            if (variants.isEmpty()) return
            val placeholders = variants.joinToString(",") { "?" }
            var latestId: Long? = null
            appContext.contentResolver.query(
                Telephony.Sms.Inbox.CONTENT_URI,
                arrayOf(Telephony.Sms._ID),
                "${Telephony.Sms.ADDRESS} IN ($placeholders)",
                variants.toTypedArray(),
                "${Telephony.Sms.DATE} DESC"
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    latestId = cursor.getLong(0)
                }
            }
            val targetId = latestId ?: return
            val values = ContentValues().apply {
                put(Telephony.Sms.READ, 0)
            }
            appContext.contentResolver.update(
                Telephony.Sms.Inbox.CONTENT_URI,
                values,
                "${Telephony.Sms._ID} = ?",
                arrayOf(targetId.toString())
            )
        }.onFailure { e ->
            Log.w(TAG, "Failed marking thread as unread in Telephony provider", e)
        }
    }

    fun markAllReadInSystem() {
        if (!DefaultSmsRoleHelper.isDefaultSmsApp(appContext)) return
        runCatching {
            val values = ContentValues().apply {
                put(Telephony.Sms.READ, 1)
                put(Telephony.Sms.SEEN, 1)
            }
            appContext.contentResolver.update(
                Telephony.Sms.Inbox.CONTENT_URI,
                values,
                "${Telephony.Sms.READ} = 0 OR ${Telephony.Sms.SEEN} = 0",
                null
            )
        }.onFailure { e ->
            Log.w(TAG, "Failed marking all SMS as read in Telephony provider", e)
        }
    }

    /**
     * Deletes an SMS from Android's Telephony provider when PayamYar is Default SMS App
     * so deleted messages do not reappear on the next inbox sync.
     */
    fun deleteMessageInSystem(messageId: Long) {
        if (!DefaultSmsRoleHelper.isDefaultSmsApp(appContext) || messageId <= 0L) return
        runCatching {
            appContext.contentResolver.delete(
                Telephony.Sms.CONTENT_URI,
                "${Telephony.Sms._ID} = ?",
                arrayOf(messageId.toString())
            )
        }.onFailure { e ->
            Log.w(TAG, "Failed deleting SMS $messageId from Telephony provider", e)
        }
    }

    fun resolveContactName(phoneNumber: String): String? {
        if (!hasContactsPermission() || phoneNumber.isBlank()) return null
        return try {
            val lookupUri = Uri.withAppendedPath(
                ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
                Uri.encode(phoneNumber)
            )
            appContext.contentResolver.query(
                lookupUri,
                arrayOf(ContactsContract.PhoneLookup.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    cursor.getString(0)
                } else {
                    null
                }
            }
        } catch (_: Exception) {
            null
        }
    }
}
