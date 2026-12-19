package com.example.sms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import android.util.Log
import com.example.data.local.PayamYarDatabase
import com.example.data.parser.LocalPersianSmsParser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

private const val TAG = "SmsBroadcastReceiver"

class SmsBroadcastReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        // When PayamYar IS the default SMS app, SmsDeliverReceiver handles everything cleanly
        if (DefaultSmsRoleHelper.isDefaultSmsApp(context)) return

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

                    val resolvedName = reader.resolveContactName(sender) ?: sender
                    val uniqueId = (timestamp shl 4) xor sender.hashCode().toLong()
                    val parsed = LocalPersianSmsParser.parse(
                        id = uniqueId,
                        senderAddress = sender,
                        senderName = resolvedName,
                        body = fullBody,
                        timestamp = timestamp
                    ).copy(isOutgoing = false, isRead = false)
                    dao.upsert(parsed)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to process incoming SMS", e)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
