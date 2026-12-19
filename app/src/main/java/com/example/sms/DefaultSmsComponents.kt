package com.example.sms

import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.IBinder
import android.telephony.TelephonyManager
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

private const val TAG = "DefaultSmsComponents"

/**
 * Required BroadcastReceiver for WAP_PUSH_DELIVER so Android recognizes PayamYar
 * as an eligible Default SMS Application.
 */
class MmsDeliverReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Log.d(TAG, "WAP_PUSH_DELIVER received")
    }
}

/**
 * Required Service for RESPOND_VIA_MESSAGE (quick-reply from incoming phone call screen)
 * so Android recognizes PayamYar as an eligible Default SMS Application.
 */
class HeadlessSmsSendService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == TelephonyManager.ACTION_RESPOND_VIA_MESSAGE) {
            val message = intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
            val recipients = extractRecipients(intent.data)
            if (message.isNotBlank() && recipients.isNotEmpty()) {
                val sender = SmsSender(applicationContext)
                CoroutineScope(Dispatchers.IO).launch {
                    recipients.forEach { recipient ->
                        runCatching { sender.sendSms(recipient, recipient, message) }
                            .onFailure { Log.e(TAG, "Quick response failed", it) }
                    }
                    stopSelf(startId)
                }
                return START_NOT_STICKY
            }
        }
        stopSelf(startId)
        return START_NOT_STICKY
    }

    private fun extractRecipients(uri: Uri?): List<String> {
        val raw = uri?.schemeSpecificPart?.substringBefore("?").orEmpty()
        return raw.split(",", ";").map { it.trim() }.filter { it.isNotEmpty() }
    }
}
