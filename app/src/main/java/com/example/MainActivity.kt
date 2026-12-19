package com.example

import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import com.example.ai.configureAppCheck
import com.example.data.local.PayamYarDatabase
import com.example.data.repository.SmsRepository
import com.example.sms.SmsContentReader
import com.example.sms.SmsNotificationHelper
import com.example.sms.SmsSender
import com.example.ui.PayamYarApp
import com.example.ui.SmsViewModel
import com.example.ui.theme.PayamYarTheme

class MainActivity : ComponentActivity() {

    private lateinit var viewModel: SmsViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        configureAppCheck(this, intent)
        SmsNotificationHelper.ensureChannels(this)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        val database = PayamYarDatabase.getInstance(applicationContext)
        val smsReader = SmsContentReader(applicationContext)
        val smsSender = SmsSender(applicationContext)
        val repository = SmsRepository(
            context = applicationContext,
            smsDao = database.smsDao(),
            smsContentReader = smsReader,
            smsSender = smsSender
        )

        viewModel = ViewModelProvider(
            this,
            SmsViewModel.Factory(repository)
        )[SmsViewModel::class.java]

        handleIncomingIntent(intent)

        setContent {
            PayamYarTheme {
                PayamYarApp(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (::viewModel.isInitialized) {
            handleIncomingIntent(intent)
        }
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return

        val senderFromNotification = intent.getStringExtra(SmsNotificationHelper.EXTRA_OPEN_SENDER)
            ?: intent.data?.takeIf { it.scheme.equals("payamyar", ignoreCase = true) && it.host == "thread" }
                ?.lastPathSegment
                ?.let { Uri.decode(it) }

        if (!senderFromNotification.isNullOrBlank()) {
            viewModel.openThread(senderFromNotification)
            return
        }

        val action = intent.action
        if (action == Intent.ACTION_SENDTO || action == Intent.ACTION_SEND || action == Intent.ACTION_VIEW) {
            val uri = intent.data
            val recipient = when (uri?.scheme?.lowercase()) {
                "sms", "smsto", "mms", "mmsto" -> {
                    Uri.decode(uri.schemeSpecificPart.orEmpty())
                        .substringBefore("?")
                        .trim()
                }
                else -> null
            }
            val body = intent.getStringExtra("sms_body")
                ?: intent.getStringExtra(Intent.EXTRA_TEXT)
            if (!recipient.isNullOrBlank() || !body.isNullOrBlank()) {
                viewModel.handleIncomingComposeIntent(recipient, body)
            }
        }
    }
}
