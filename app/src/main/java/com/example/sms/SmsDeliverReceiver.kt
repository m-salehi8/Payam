package com.example.sms

import android.content.BroadcastReceiver
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import android.util.Log
import com.example.data.local.PayamYarDatabase
import com.example.data.parser.LocalPersianSmsParser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

private const val TAG = "SmsDeliverReceiver"

/**
 * Receives incoming SMS when PayamYar is the system Default SMS App.
 * Persists the SMS into Android's Telephony Inbox provider, classifies it into Room,
 * and posts a smart notification (muting spam automatically).
 */
class SmsDeliverReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_DELIVER_ACTION) return
        val smsMessages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        if (smsMessages.isNullOrEmpty()) return

        val pendingResult = goAsync()
        val appContext = context.applicationContext

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val grouped = smsMessages.groupBy { it.originatingAddress.orEmpty() }
                val reader = SmsContentReader(appContext)
                val dao = PayamYarDatabase.getInstance(appContext).smsDao()

                grouped.forEach { (sender, parts) ->
                    val fullBody = parts.joinToString(separator = "") { it.messageBody.orEmpty() }
                    val timestamp = parts.firstOrNull()?.timestampMillis ?: System.currentTimeMillis()
                    if (fullBody.isBlank()) return@forEach

                    val systemId = runCatching {
                        val values = ContentValues().apply {
                            put(Telephony.Sms.ADDRESS, sender)
                            put(Telephony.Sms.BODY, fullBody)
                            put(Telephony.Sms.DATE, timestamp)
                            put(Telephony.Sms.READ, 0)
                            put(Telephony.Sms.SEEN, 0)
                            put(Telephony.Sms.TYPE, Telephony.Sms.MESSAGE_TYPE_INBOX)
                        }
                        val uri = appContext.contentResolver.insert(Telephony.Sms.Inbox.CONTENT_URI, values)
                        uri?.lastPathSegment?.toLongOrNull()
                    }.onFailure { e ->
                        Log.e(TAG, "Failed writing incoming SMS to Telephony Inbox", e)
                    }.getOrNull()

                    val resolvedName = reader.resolveContactName(sender) ?: sender
                    val entityId = systemId ?: ((timestamp shl 4) xor sender.hashCode().toLong())
                    val parsed = LocalPersianSmsParser.parse(
                        id = entityId,
                        senderAddress = sender,
                        senderName = resolvedName,
                        body = fullBody,
                        timestamp = timestamp
                    ).copy(isOutgoing = false, isRead = false)

                    dao.upsert(parsed)
                    SmsNotificationHelper.showIncomingSmsNotification(appContext, parsed)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error processing delivered SMS", e)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
