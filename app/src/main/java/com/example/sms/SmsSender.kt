package com.example.sms

import android.app.Activity
import android.app.PendingIntent
import android.app.role.RoleManager
import android.content.BroadcastReceiver
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Telephony
import android.telephony.SmsManager
import android.telephony.SubscriptionManager
import android.util.Log
import com.example.data.local.ClassifiedSmsEntity
import com.example.data.model.ClassificationSource
import com.example.data.model.SmsCategory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.util.concurrent.atomic.AtomicInteger

private const val TAG = "SmsSender"
private const val ACTION_SMS_SENT = "com.example.sms.ACTION_SMS_SENT"
private const val EXTRA_SYSTEM_URI = "extra_system_uri"
private const val EXTRA_PART_INDEX = "extra_part_index"
private const val EXTRA_TOTAL_PARTS = "extra_total_parts"

object DefaultSmsRoleHelper {

    fun isDefaultSmsApp(context: Context): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val roleManager = context.getSystemService(RoleManager::class.java)
                roleManager?.isRoleHeld(RoleManager.ROLE_SMS) == true
            } else {
                Telephony.Sms.getDefaultSmsPackage(context) == context.packageName
            }
        } catch (_: Exception) {
            false
        }
    }

    fun createSetDefaultSmsIntent(context: Context): Intent? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val roleManager = context.getSystemService(RoleManager::class.java)
                if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_SMS)) {
                    roleManager.createRequestRoleIntent(RoleManager.ROLE_SMS)
                } else {
                    null
                }
            } else {
                Intent(Telephony.Sms.Intents.ACTION_CHANGE_DEFAULT).apply {
                    putExtra(Telephony.Sms.Intents.EXTRA_PACKAGE_NAME, context.packageName)
                }
            }
        } catch (_: Exception) {
            null
        }
    }
}

class SmsSender(context: Context) {

    private val appContext = context.applicationContext

    companion object {
        private val requestCodeSeed = AtomicInteger(10_000)
    }

    private fun resolveDefaultSubscriptionId(): Int {
        return runCatching {
            val defaultSub = SubscriptionManager.getDefaultSmsSubscriptionId()
            if (defaultSub != SubscriptionManager.INVALID_SUBSCRIPTION_ID && defaultSub >= 0) {
                defaultSub
            } else {
                val fallbackDefault = SubscriptionManager.getDefaultSubscriptionId()
                if (fallbackDefault != SubscriptionManager.INVALID_SUBSCRIPTION_ID && fallbackDefault >= 0) {
                    fallbackDefault
                } else {
                    SubscriptionManager.INVALID_SUBSCRIPTION_ID
                }
            }
        }.getOrDefault(SubscriptionManager.INVALID_SUBSCRIPTION_ID)
    }

    @Suppress("DEPRECATION")
    private fun getSmsManager(subscriptionId: Int): SmsManager {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val baseManager = appContext.getSystemService(SmsManager::class.java)
            if (baseManager != null) {
                if (subscriptionId != SubscriptionManager.INVALID_SUBSCRIPTION_ID && subscriptionId >= 0) {
                    return runCatching { baseManager.createForSubscriptionId(subscriptionId) }
                        .getOrElse { baseManager }
                }
                return baseManager
            }
        }
        if (subscriptionId != SubscriptionManager.INVALID_SUBSCRIPTION_ID && subscriptionId >= 0) {
            runCatching { SmsManager.getSmsManagerForSubscriptionId(subscriptionId) }
                .getOrNull()
                ?.let { return it }
        }
        return SmsManager.getDefault()
    }

    private fun createSentPendingIntent(
        systemUri: Uri?,
        partIndex: Int,
        totalParts: Int
    ): PendingIntent {
        val intent = Intent(appContext, SmsSentStatusReceiver::class.java).apply {
            action = ACTION_SMS_SENT
            putExtra(EXTRA_SYSTEM_URI, systemUri?.toString())
            putExtra(EXTRA_PART_INDEX, partIndex)
            putExtra(EXTRA_TOTAL_PARTS, totalParts)
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        return PendingIntent.getBroadcast(
            appContext,
            requestCodeSeed.incrementAndGet(),
            intent,
            flags
        )
    }

    suspend fun sendSms(
        recipientAddress: String,
        recipientName: String,
        body: String,
        preferredSubscriptionId: Int? = null
    ): ClassifiedSmsEntity = withContext(Dispatchers.IO) {
        val cleanAddress = recipientAddress.trim()
        val cleanBody = body.trim()
        require(cleanAddress.isNotEmpty()) { "Invalid recipient number." }
        require(cleanBody.isNotEmpty()) { "Message cannot be empty." }

        val now = System.currentTimeMillis()
        val subscriptionId = if (
            preferredSubscriptionId != null &&
            preferredSubscriptionId != SubscriptionManager.INVALID_SUBSCRIPTION_ID &&
            preferredSubscriptionId >= 0
        ) {
            preferredSubscriptionId
        } else {
            resolveDefaultSubscriptionId()
        }
        val smsManager = getSmsManager(subscriptionId)
        val isDefault = DefaultSmsRoleHelper.isDefaultSmsApp(appContext)

        // When PayamYar is Default SMS App, insert into Telephony Outbox first with full metadata
        // so the message is durably tracked even if the process terminates mid-send.
        var insertedUri: Uri? = null
        var insertedSystemId: Long? = null
        if (isDefault) {
            val inserted = insertIntoTelephonyOutbox(
                address = cleanAddress,
                body = cleanBody,
                timestamp = now,
                subscriptionId = subscriptionId
            )
            insertedUri = inserted?.first
            insertedSystemId = inserted?.second
        }

        // Properly divide Persian/Unicode (UCS-2, 70/67 chars) and ASCII (160/153 chars) messages
        val divided = runCatching { smsManager.divideMessage(cleanBody) }.getOrNull()
        val parts = if (divided.isNullOrEmpty()) arrayListOf(cleanBody) else ArrayList(divided)

        try {
            if (parts.size > 1) {
                val sentIntents = ArrayList<PendingIntent>(parts.size)
                for (index in parts.indices) {
                    sentIntents.add(
                        createSentPendingIntent(
                            systemUri = insertedUri,
                            partIndex = index,
                            totalParts = parts.size
                        )
                    )
                }
                smsManager.sendMultipartTextMessage(
                    cleanAddress,
                    null,
                    parts,
                    sentIntents,
                    null
                )
            } else {
                val sentIntent = createSentPendingIntent(
                    systemUri = insertedUri,
                    partIndex = 0,
                    totalParts = 1
                )
                smsManager.sendTextMessage(
                    cleanAddress,
                    null,
                    parts.first(),
                    sentIntent,
                    null
                )
            }
        } catch (e: Exception) {
            // Mark the Outbox row as FAILED so it never gets stuck in Outbox
            if (insertedUri != null) {
                updateTelephonyMessageType(appContext, insertedUri, Telephony.Sms.MESSAGE_TYPE_FAILED)
            }
            throw e
        }

        val entityId = insertedSystemId ?: -now
        ClassifiedSmsEntity(
            id = entityId,
            senderAddress = cleanAddress,
            senderName = recipientName.ifBlank { cleanAddress },
            body = cleanBody,
            timestamp = now,
            category = SmsCategory.PERSONAL.name,
            classificationSource = ClassificationSource.LOCAL.name,
            confidence = 1.0f,
            isOutgoing = true,
            isRead = true
        )
    }

    private fun insertIntoTelephonyOutbox(
        address: String,
        body: String,
        timestamp: Long,
        subscriptionId: Int
    ): Pair<Uri, Long?>? {
        return runCatching {
            val threadId = SmsAddressUtils.resolveThreadId(appContext, address)
            val values = ContentValues().apply {
                put(Telephony.Sms.ADDRESS, address)
                put(Telephony.Sms.BODY, body)
                put(Telephony.Sms.DATE, timestamp)
                put(Telephony.Sms.DATE_SENT, timestamp)
                put(Telephony.Sms.READ, 1)
                put(Telephony.Sms.SEEN, 1)
                put(Telephony.Sms.TYPE, Telephony.Sms.MESSAGE_TYPE_OUTBOX)
                if (threadId != null && threadId > 0L) {
                    put(Telephony.Sms.THREAD_ID, threadId)
                }
                if (subscriptionId != SubscriptionManager.INVALID_SUBSCRIPTION_ID && subscriptionId >= 0) {
                    put(Telephony.Sms.SUBSCRIPTION_ID, subscriptionId)
                }
            }
            val uri = appContext.contentResolver.insert(Telephony.Sms.Outbox.CONTENT_URI, values)
                ?: appContext.contentResolver.insert(Telephony.Sms.Sent.CONTENT_URI, values.apply {
                    put(Telephony.Sms.TYPE, Telephony.Sms.MESSAGE_TYPE_SENT)
                })
            uri?.let { it to it.lastPathSegment?.toLongOrNull() }
        }.onFailure { e ->
            Log.w(TAG, "Could not insert outgoing SMS into Telephony provider", e)
        }.getOrNull()
    }
}

private fun updateTelephonyMessageType(
    context: Context,
    uri: Uri,
    messageType: Int,
    errorCode: Int? = null
) {
    if (!DefaultSmsRoleHelper.isDefaultSmsApp(context)) return
    runCatching {
        val values = ContentValues().apply {
            put(Telephony.Sms.TYPE, messageType)
            if (messageType == Telephony.Sms.MESSAGE_TYPE_SENT) {
                put(Telephony.Sms.DATE_SENT, System.currentTimeMillis())
            }
            if (errorCode != null) {
                put(Telephony.Sms.ERROR_CODE, errorCode)
            }
        }
        context.contentResolver.update(uri, values, null, null)
    }.onFailure { e ->
        Log.w(TAG, "Failed updating Telephony SMS status for $uri", e)
    }
}

/**
 * Transitions outgoing Telephony.Sms rows from OUTBOX to SENT (or FAILED)
 * once the cellular modem reports transmission completion for multipart/single SMS.
 */
class SmsSentStatusReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_SMS_SENT) return
        val uriStr = intent.getStringExtra(EXTRA_SYSTEM_URI) ?: return
        val partIndex = intent.getIntExtra(EXTRA_PART_INDEX, 0)
        val totalParts = intent.getIntExtra(EXTRA_TOTAL_PARTS, 1)
        val code = resultCode

        val pendingResult = goAsync()
        val appContext = context.applicationContext

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                withTimeout(5_000L) {
                    val uri = Uri.parse(uriStr)
                    if (code == Activity.RESULT_OK) {
                        if (partIndex >= totalParts - 1) {
                            updateTelephonyMessageType(appContext, uri, Telephony.Sms.MESSAGE_TYPE_SENT)
                        }
                    } else {
                        Log.e(TAG, "SMS part ${partIndex + 1}/$totalParts failed with resultCode=$code")
                        updateTelephonyMessageType(
                            context = appContext,
                            uri = uri,
                            messageType = Telephony.Sms.MESSAGE_TYPE_FAILED,
                            errorCode = code
                        )
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error handling SMS sent status callback", e)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
