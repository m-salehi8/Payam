package com.example.sms

import android.content.BroadcastReceiver
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Telephony
import android.telephony.SubscriptionManager
import android.util.Log
import com.example.data.local.PayamYarDatabase
import com.example.data.parser.LocalPersianSmsParser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import kotlin.math.abs

private const val TAG = "SmsDeliverReceiver"
private const val RECEIVER_TIMEOUT_MS = 8_000L

/**
 * Receives incoming SMS when PayamYar is the system Default SMS App.
 * Persists the SMS into Android's Telephony Inbox provider (with thread_id, date, date_sent,
 * read, seen, type, and subscription_id), classifies it deterministically offline into Room,
 * and posts a grouped smart notification (muting spam, muted senders, and active open chats).
 */
class SmsDeliverReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_DELIVER_ACTION) return
        // Defensive guard: only process SMS_DELIVER when we actually hold the Default SMS role.
        if (!DefaultSmsRoleHelper.isDefaultSmsApp(context)) return

        val smsMessages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        if (smsMessages.isNullOrEmpty()) return

        val subscriptionId = extractSubscriptionId(intent)
        val pendingResult = goAsync()
        val appContext = context.applicationContext

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                withTimeout(RECEIVER_TIMEOUT_MS) {
                    val grouped = smsMessages.groupBy { it.originatingAddress.orEmpty().trim() }
                    val reader = SmsContentReader(appContext)
                    val dao = PayamYarDatabase.getInstance(appContext).smsDao()

                    grouped.forEach { (sender, parts) ->
                        val fullBody = parts.joinToString(separator = "") { it.messageBody.orEmpty() }
                        if (fullBody.isBlank() || sender.isBlank()) return@forEach

                        val receivedAt = System.currentTimeMillis()
                        val smscTimestamp = parts.firstOrNull()?.timestampMillis
                            ?.takeIf { it > 0L }
                            ?: receivedAt

                        // Prevent duplicate processing / duplicate notifications across receivers
                        if (!SmsDeduplicator.tryAcquire(sender, fullBody, receivedAt)) {
                            Log.d(TAG, "Skipping duplicate delivered SMS from $sender")
                            return@forEach
                        }

                        val isActiveChat = ActiveThreadTracker.isThreadActive(sender)
                        val readFlag = if (isActiveChat) 1 else 0

                        // Persist into Android's system Telephony Inbox provider with complete metadata
                        val systemId = insertIntoTelephonyInbox(
                            context = appContext,
                            sender = sender,
                            body = fullBody,
                            receivedAt = receivedAt,
                            smscTimestamp = smscTimestamp,
                            readFlag = readFlag,
                            subscriptionId = subscriptionId,
                            protocol = parts.firstOrNull()?.protocolIdentifier ?: 0,
                            replyPathPresent = if (parts.firstOrNull()?.isReplyPathPresent == true) 1 else 0,
                            serviceCenter = parts.firstOrNull()?.serviceCenterAddress
                        )

                        // Remove any duplicate synthetic-ID row if a race previously inserted one
                        val canonicalSender = SmsAddressUtils.canonicalThreadKey(sender)
                        val existingMatches = dao.findByBodyAndTimeWindow(
                            body = fullBody,
                            minTs = receivedAt - 15_000L,
                            maxTs = receivedAt + 15_000L
                        ).filter { SmsAddressUtils.canonicalThreadKey(it.senderAddress) == canonicalSender }

                        val syntheticDuplicates = existingMatches.filter { it.id < 0L }.map { it.id }
                        if (syntheticDuplicates.isNotEmpty() && systemId != null) {
                            dao.deleteByIds(syntheticDuplicates)
                        } else if (existingMatches.any { it.id > 0L && it.id == systemId }) {
                            return@forEach
                        }

                        val resolvedName = reader.resolveContactName(sender) ?: sender
                        val entityId = systemId ?: -abs((receivedAt shl 4) xor sender.hashCode().toLong()).coerceAtLeast(1L)

                        val parsed = LocalPersianSmsParser.parse(
                            id = entityId,
                            senderAddress = sender,
                            senderName = resolvedName,
                            body = fullBody,
                            timestamp = receivedAt
                        ).copy(
                            isOutgoing = false,
                            isRead = isActiveChat
                        )

                        dao.upsert(parsed)

                        // Notify only if the conversation isn't actively open and sender isn't muted
                        if (!isActiveChat && !MutedSendersStore.isSenderMuted(appContext, sender)) {
                            val unreadInThread = dao.getUnreadForAddresses(
                                SmsAddressUtils.addressVariants(sender)
                            )
                            val allUnread = dao.getRecentUnreadNonSpam(limit = 20)
                            SmsNotificationHelper.showIncomingSmsNotification(
                                context = appContext,
                                sms = parsed,
                                threadUnreadMessages = unreadInThread,
                                allUnreadMessages = allUnread
                            )
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error processing delivered SMS", e)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun extractSubscriptionId(intent: Intent): Int {
        val candidates = listOf(
            "subscription",
            "android.telephony.extra.SUBSCRIPTION_INDEX",
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) SubscriptionManager.EXTRA_SUBSCRIPTION_INDEX else "subscription"
        )
        for (key in candidates) {
            val subId = intent.getIntExtra(key, SubscriptionManager.INVALID_SUBSCRIPTION_ID)
            if (subId != SubscriptionManager.INVALID_SUBSCRIPTION_ID && subId >= 0) {
                return subId
            }
        }
        return SubscriptionManager.INVALID_SUBSCRIPTION_ID
    }

    private fun insertIntoTelephonyInbox(
        context: Context,
        sender: String,
        body: String,
        receivedAt: Long,
        smscTimestamp: Long,
        readFlag: Int,
        subscriptionId: Int,
        protocol: Int,
        replyPathPresent: Int,
        serviceCenter: String?
    ): Long? {
        return runCatching {
            val threadId = SmsAddressUtils.resolveThreadId(context, sender)
            val values = ContentValues().apply {
                put(Telephony.Sms.ADDRESS, sender)
                put(Telephony.Sms.BODY, body)
                put(Telephony.Sms.DATE, receivedAt)
                put(Telephony.Sms.DATE_SENT, smscTimestamp)
                put(Telephony.Sms.READ, readFlag)
                put(Telephony.Sms.SEEN, readFlag)
                put(Telephony.Sms.TYPE, Telephony.Sms.MESSAGE_TYPE_INBOX)
                put(Telephony.Sms.PROTOCOL, protocol)
                put(Telephony.Sms.REPLY_PATH_PRESENT, replyPathPresent)
                if (!serviceCenter.isNullOrBlank()) {
                    put(Telephony.Sms.SERVICE_CENTER, serviceCenter)
                }
                if (threadId != null && threadId > 0L) {
                    put(Telephony.Sms.THREAD_ID, threadId)
                }
                if (subscriptionId != SubscriptionManager.INVALID_SUBSCRIPTION_ID && subscriptionId >= 0) {
                    put(Telephony.Sms.SUBSCRIPTION_ID, subscriptionId)
                }
            }
            val uri = context.contentResolver.insert(Telephony.Sms.Inbox.CONTENT_URI, values)
            uri?.lastPathSegment?.toLongOrNull()
        }.onFailure { e ->
            Log.e(TAG, "Failed writing incoming SMS to Telephony Inbox", e)
        }.getOrNull()
    }
}
