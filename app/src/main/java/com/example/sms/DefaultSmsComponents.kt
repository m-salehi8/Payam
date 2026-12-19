package com.example.sms

import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.IBinder
import android.telephony.TelephonyManager
import android.util.Log
import com.example.data.local.PayamYarDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

private const val TAG = "DefaultSmsComponents"

/**
 * Required BroadcastReceiver for WAP_PUSH_DELIVER so Android recognizes PayamYar
 * as an eligible Default SMS Application.
 */
class MmsDeliverReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Log.d(TAG, "WAP_PUSH_DELIVER received: ${intent.action}")
    }
}

/**
 * Required Service for RESPOND_VIA_MESSAGE (quick-reply from incoming phone call screen)
 * so Android recognizes PayamYar as an eligible Default SMS Application.
 */
class HeadlessSmsSendService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == TelephonyManager.ACTION_RESPOND_VIA_MESSAGE) {
            val message = intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty().trim()
            val recipients = extractRecipients(intent.data)
            if (message.isNotEmpty() && recipients.isNotEmpty()) {
                val appContext = applicationContext
                val sender = SmsSender(appContext)
                val reader = SmsContentReader(appContext)
                val dao = PayamYarDatabase.getInstance(appContext).smsDao()

                serviceScope.launch {
                    try {
                        recipients.forEach { recipient ->
                            runCatching {
                                val contactName = reader.resolveContactName(recipient) ?: recipient
                                val sentEntity = sender.sendSms(recipient, contactName, message)
                                dao.upsert(sentEntity)
                            }.onFailure {
                                Log.e(TAG, "Quick response failed for $recipient", it)
                            }
                        }
                    } finally {
                        stopSelf(startId)
                    }
                }
                return START_NOT_STICKY
            }
        }
        stopSelf(startId)
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun extractRecipients(uri: Uri?): List<String> {
        val raw = Uri.decode(uri?.schemeSpecificPart.orEmpty())
            .substringBefore("?")
        return raw.split(",", ";")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
    }
}
