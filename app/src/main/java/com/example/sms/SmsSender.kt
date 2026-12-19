package com.example.sms

import android.app.role.RoleManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Telephony
import android.telephony.SmsManager
import android.util.Log
import com.example.data.local.ClassifiedSmsEntity
import com.example.data.model.ClassificationSource
import com.example.data.model.SmsCategory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val TAG = "SmsSender"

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

class SmsSender(private val context: Context) {

    @Suppress("DEPRECATION")
    private fun getSmsManager(): SmsManager {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(SmsManager::class.java) ?: SmsManager.getDefault()
        } else {
            SmsManager.getDefault()
        }
    }

    suspend fun sendSms(
        recipientAddress: String,
        recipientName: String,
        body: String
    ): ClassifiedSmsEntity = withContext(Dispatchers.IO) {
        val cleanAddress = recipientAddress.trim()
        val cleanBody = body.trim()
        require(cleanAddress.isNotEmpty()) { "Invalid recipient number." }
        require(cleanBody.isNotEmpty()) { "Message cannot be empty." }

        val smsManager = getSmsManager()
        val parts = smsManager.divideMessage(cleanBody)
        if (parts.size > 1) {
            smsManager.sendMultipartTextMessage(cleanAddress, null, parts, null, null)
        } else {
            smsManager.sendTextMessage(cleanAddress, null, cleanBody, null, null)
        }

        val now = System.currentTimeMillis()
        var insertedSystemId: Long? = null

        // When PayamYar is the Default SMS App, persist the sent SMS in Android's Telephony provider too
        if (DefaultSmsRoleHelper.isDefaultSmsApp(context)) {
            insertedSystemId = runCatching {
                val values = ContentValues().apply {
                    put(Telephony.Sms.ADDRESS, cleanAddress)
                    put(Telephony.Sms.BODY, cleanBody)
                    put(Telephony.Sms.DATE, now)
                    put(Telephony.Sms.READ, 1)
                    put(Telephony.Sms.TYPE, Telephony.Sms.MESSAGE_TYPE_SENT)
                }
                val uri = context.contentResolver.insert(Telephony.Sms.Sent.CONTENT_URI, values)
                uri?.lastPathSegment?.toLongOrNull()
            }.onFailure { e ->
                Log.w(TAG, "Could not insert sent SMS into Telephony provider", e)
            }.getOrNull()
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
}
