package com.example.sms

import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import android.provider.Telephony
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class RawSmsMessage(
    val id: Long,
    val senderAddress: String,
    val senderName: String,
    val body: String,
    val timestamp: Long,
    val isOutgoing: Boolean,
    val isRead: Boolean
)

data class DeviceContact(
    val name: String,
    val phoneNumber: String
)

class SmsContentReader(private val context: Context) {

    fun hasReadSmsPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_SMS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun hasSendSmsPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.SEND_SMS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun hasContactsPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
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

        context.contentResolver.query(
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
                    contactCache.getOrPut(address) { resolveContactName(address) ?: address }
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
        messages
    }

    suspend fun readDeviceContacts(limit: Int = 250): List<DeviceContact> = withContext(Dispatchers.IO) {
        if (!hasContactsPermission()) return@withContext emptyList()
        val seen = LinkedHashMap<String, DeviceContact>()
        runCatching {
            context.contentResolver.query(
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
                    val normalizedKey = rawNum.replace(Regex("[\\s\\-()]"), "")
                    if (name.isNotBlank() && normalizedKey.length >= 4 && normalizedKey !in seen) {
                        seen[normalizedKey] = DeviceContact(name = name, phoneNumber = rawNum)
                    }
                }
            }
        }
        seen.values.toList()
    }

    fun markThreadReadInSystem(senderAddress: String) {
        if (!DefaultSmsRoleHelper.isDefaultSmsApp(context)) return
        runCatching {
            val values = ContentValues().apply {
                put(Telephony.Sms.READ, 1)
                put(Telephony.Sms.SEEN, 1)
            }
            context.contentResolver.update(
                Telephony.Sms.Inbox.CONTENT_URI,
                values,
                "${Telephony.Sms.ADDRESS} = ? AND ${Telephony.Sms.READ} = 0",
                arrayOf(senderAddress)
            )
        }
    }

    fun markAllReadInSystem() {
        if (!DefaultSmsRoleHelper.isDefaultSmsApp(context)) return
        runCatching {
            val values = ContentValues().apply {
                put(Telephony.Sms.READ, 1)
                put(Telephony.Sms.SEEN, 1)
            }
            context.contentResolver.update(
                Telephony.Sms.Inbox.CONTENT_URI,
                values,
                "${Telephony.Sms.READ} = 0",
                null
            )
        }
    }

    fun resolveContactName(phoneNumber: String): String? {
        if (!hasContactsPermission() || phoneNumber.isBlank()) return null
        return try {
            val lookupUri = Uri.withAppendedPath(
                ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
                Uri.encode(phoneNumber)
            )
            context.contentResolver.query(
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
