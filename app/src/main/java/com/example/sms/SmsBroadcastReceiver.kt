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
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import kotlin.math.abs

private const val TAG = "SmsBroadcastReceiver"
private const val RECEIVER_TIMEOUT_MS = 8_000L

/**
 * Receives SMS_RECEIVED only when PayamYar is NOT the system Default SMS App.
 * Does NOT write to Telephony provider or fire notifications (the stock Default SMS App owns both),
 * and guards with SmsDeduplicator + negative synthetic IDs so subsequent inbox syncs never duplicate rows.
 */
class SmsBroadcastReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        // When PayamYar IS the Default SMS App, SmsDeliverReceiver handles everything exclusively.
        if (DefaultSmsRoleHelper.isDefaultSmsApp(context)) return

        val smsMessages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        if (smsMessages.isNullOrEmpty()) return

        val pendingResult = goAsync()
        val appContext = context.applicationContext

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                withTimeout(RECEIVER_TIMEOUT_MS) {
                    // Re-check inside coroutine in case role changed concurrently
                    if (DefaultSmsRoleHelper.isDefaultSmsApp(appContext)) return@withTimeout

                    val grouped = smsMessages.groupBy { it.originatingAddress.orEmpty().trim() }
                    val reader = SmsContentReader(appContext)
                    val dao = PayamYarDatabase.getInstance(appContext).smsDao()

                    grouped.forEach { (sender, parts) ->
                        val fullBody = parts.joinToString(separator = "") { it.messageBody.orEmpty() }
                        if (fullBody.isBlank() || sender.isBlank()) return@forEach

                        val receivedAt = System.currentTimeMillis()
                        if (!SmsDeduplicator.tryAcquire(sender, fullBody, receivedAt)) {
                            Log.d(TAG, "Skipping duplicate received SMS from $sender")
                            return@forEach
                        }

                        val canonicalSender = SmsAddressUtils.canonicalThreadKey(sender)
                        val alreadyExists = dao.findByBodyAndTimeWindow(
                            body = fullBody,
                            minTs = receivedAt - 15_000L,
                            maxTs = receivedAt + 15_000L
                        ).any { SmsAddressUtils.canonicalThreadKey(it.senderAddress) == canonicalSender }
                        if (alreadyExists) return@forEach

                        val resolvedName = reader.resolveContactName(sender) ?: sender
                        // Negative synthetic ID lets SmsRepository.syncDeviceInbox() cleanly swap in the real system _ID later
                        val syntheticId = -abs((receivedAt shl 4) xor sender.hashCode().toLong()).coerceAtLeast(1L)
                        val parsed = LocalPersianSmsParser.parse(
                            id = syntheticId,
                            senderAddress = sender,
                            senderName = resolvedName,
                            body = fullBody,
                            timestamp = receivedAt
                        ).copy(isOutgoing = false, isRead = false)

                        dao.upsert(parsed)
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to process incoming SMS", e)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
