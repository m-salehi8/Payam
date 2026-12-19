package com.example.sms

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.Person
import androidx.core.app.RemoteInput
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.ClassifiedSmsEntity
import com.example.data.local.PayamYarDatabase
import com.example.data.local.ThreadDraftStore
import com.example.data.model.SmsCategory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import kotlin.math.abs

private const val TAG = "SmsNotificationHelper"

object SmsNotificationHelper {

    private const val LEGACY_CHANNEL_MESSAGES = "payamyar_messages"
    private const val CHANNEL_MESSAGES = "payamyar_messages_mellow_v2"
    private const val CHANNEL_SILENT = "payamyar_silent_categories"
    private const val NOTIFICATION_GROUP_KEY = "com.example.payamyar.SMS_GROUP"
    private const val SUMMARY_NOTIFICATION_ID = 900_001
    private const val THREAD_ID_OFFSET = 10_000

    const val EXTRA_OPEN_SENDER = "extra_open_sender"
    const val EXTRA_COPY_CODE = "extra_copy_code"
    const val EXTRA_MARK_READ_SENDER = "extra_mark_read_sender"
    const val EXTRA_REPLY_SENDER = "extra_reply_sender"
    const val EXTRA_REPLY_NAME = "extra_reply_name"
    const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
    const val KEY_DIRECT_REPLY_TEXT = "key_direct_reply_text"

    private const val UI_PREFS_NAME = "payamyar_ui_prefs"
    private const val KEY_RTL = "ui_rtl"

    @Volatile
    private var previewPlayer: MediaPlayer? = null

    private fun mellowSoundUri(context: Context): Uri {
        return Uri.parse("android.resource://${context.packageName}/${R.raw.mellow_chime}")
    }

    private fun isRtlPreferred(context: Context): Boolean {
        return runCatching {
            context.applicationContext
                .getSharedPreferences(UI_PREFS_NAME, Context.MODE_PRIVATE)
                .getBoolean(KEY_RTL, true)
        }.getOrDefault(true)
    }

    fun canPostNotifications(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return false
        }
        return runCatching {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }.getOrDefault(true)
    }

    fun threadNotificationId(senderAddress: String): Int {
        val canonical = SmsAddressUtils.canonicalThreadKey(senderAddress).ifBlank { senderAddress }
        val hash = abs(canonical.hashCode() % 700_000)
        return THREAD_ID_OFFSET + hash
    }

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return

        // Remove legacy default-sound channel so the mellow chime channel takes over cleanly
        runCatching { manager.deleteNotificationChannel(LEGACY_CHANNEL_MESSAGES) }

        val audioAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val mainChannel = NotificationChannel(
            CHANNEL_MESSAGES,
            "پیام‌ها (زنگ ملایم)",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "اعلان پیام‌های شخصی، کدهای تایید، بانکی و سفارش‌ها"
            setSound(mellowSoundUri(context), audioAttrs)
            enableVibration(true)
            vibrationPattern = longArrayOf(0L, 65L)
        }

        val silentChannel = NotificationChannel(
            CHANNEL_SILENT,
            "تخفیف‌ها و تبلیغات (بی‌صدا)",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "تحویل بی‌صدا برای کدهای تخفیف و پیام‌های تبلیغاتی"
            setSound(null, null)
            enableVibration(false)
        }

        manager.createNotificationChannel(mainChannel)
        manager.createNotificationChannel(silentChannel)
    }

    fun playMellowPreview(context: Context) {
        runCatching {
            previewPlayer?.let { existing ->
                runCatching {
                    if (existing.isPlaying) existing.stop()
                    existing.release()
                }
            }
            val player = MediaPlayer.create(context.applicationContext, R.raw.mellow_chime) ?: return
            previewPlayer = player
            player.setOnCompletionListener { mp ->
                if (previewPlayer === mp) previewPlayer = null
                runCatching { mp.release() }
            }
            player.setOnErrorListener { mp, _, _ ->
                if (previewPlayer === mp) previewPlayer = null
                runCatching { mp.release() }
                true
            }
            player.start()
        }
    }

    fun cancelThreadNotification(context: Context, senderAddress: String) {
        if (senderAddress.isBlank()) return
        runCatching {
            val manager = NotificationManagerCompat.from(context)
            manager.cancel(threadNotificationId(senderAddress))
            // Also dismiss the summary notification if no other active thread notifications remain
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                val nm = context.getSystemService(NotificationManager::class.java)
                val remaining = nm?.activeNotifications
                    ?.count { it.id != SUMMARY_NOTIFICATION_ID && it.notification.group == NOTIFICATION_GROUP_KEY }
                    ?: 0
                if (remaining <= 0) {
                    manager.cancel(SUMMARY_NOTIFICATION_ID)
                }
            }
        }
    }

    fun cancelAllNotifications(context: Context) {
        runCatching { NotificationManagerCompat.from(context).cancelAll() }
    }

    fun showIncomingSmsNotification(
        context: Context,
        sms: ClassifiedSmsEntity,
        threadUnreadMessages: List<ClassifiedSmsEntity> = listOf(sms),
        allUnreadMessages: List<ClassifiedSmsEntity> = emptyList()
    ) {
        if (!canPostNotifications(context)) return

        ensureChannels(context)

        val category = sms.categoryEnum
        // Never disturb the user with spam notifications
        if (category == SmsCategory.SPAM) return

        val isRtl = isRtlPreferred(context)
        val channelId = if (category == SmsCategory.DISCOUNT) CHANNEL_SILENT else CHANNEL_MESSAGES
        val notificationId = threadNotificationId(sms.senderAddress)
        val canonicalKey = SmsAddressUtils.canonicalThreadKey(sms.senderAddress).ifBlank { sms.senderAddress }

        // Deep-link directly into the exact ConversationScreen
        val openIntent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            data = Uri.parse("payamyar://thread/${Uri.encode(canonicalKey)}")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_OPEN_SENDER, sms.senderAddress)
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val displayTitle = when (category) {
            SmsCategory.OTP -> if (isRtl) {
                "کد تایید • ${sms.serviceName ?: sms.senderName}"
            } else {
                "OTP • ${sms.serviceName ?: sms.senderName}"
            }
            SmsCategory.BANKING -> sms.bankName ?: sms.senderName
            SmsCategory.DISCOUNT -> if (isRtl) {
                "کد تخفیف • ${sms.brandName ?: sms.senderName}"
            } else {
                "Coupon • ${sms.brandName ?: sms.senderName}"
            }
            SmsCategory.ORDER -> if (isRtl) {
                "سفارش • ${sms.courierName ?: sms.senderName}"
            } else {
                "Order • ${sms.courierName ?: sms.senderName}"
            }
            else -> sms.senderName.ifBlank { sms.senderAddress }
        }

        // Stack unread messages from the same sender inside a single grouped thread notification
        val messagesForThread = threadUnreadMessages
            .ifEmpty { listOf(sms) }
            .distinctBy { it.id }
            .sortedBy { it.timestamp }
            .takeLast(6)

        val selfPerson = Person.Builder()
            .setName(if (isRtl) "شما" else "You")
            .build()
        val senderPerson = Person.Builder()
            .setName(displayTitle)
            .setKey(canonicalKey)
            .build()

        val messagingStyle = NotificationCompat.MessagingStyle(selfPerson)
            .setConversationTitle(if (messagesForThread.size > 1) displayTitle else null)
        messagesForThread.forEach { msg ->
            messagingStyle.addMessage(msg.body, msg.timestamp, senderPerson)
        }

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notification_sms)
            .setContentTitle(displayTitle)
            .setContentText(sms.body)
            .setStyle(messagingStyle)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setWhen(sms.timestamp)
            .setShowWhen(true)
            .setAutoCancel(true)
            .setOnlyAlertOnce(false)
            .setGroup(NOTIFICATION_GROUP_KEY)
            .setContentIntent(contentPendingIntent)
            .setNumber(messagesForThread.size)
            .setPriority(
                if (channelId == CHANNEL_MESSAGES) NotificationCompat.PRIORITY_HIGH
                else NotificationCompat.PRIORITY_LOW
            )

        if (channelId == CHANNEL_MESSAGES) {
            builder.setSound(mellowSoundUri(context))
            builder.setVibrate(longArrayOf(0L, 65L))
        }

        // Quick Action 1: Copy OTP / Promo / Tracking code if detected
        val copyableCode = sms.otpCode ?: sms.promoCode ?: sms.trackingCode
        if (!copyableCode.isNullOrBlank()) {
            val copyIntent = Intent(context, CopyCodeActionReceiver::class.java).apply {
                putExtra(EXTRA_COPY_CODE, copyableCode)
                putExtra(EXTRA_MARK_READ_SENDER, sms.senderAddress)
                putExtra(EXTRA_NOTIFICATION_ID, notificationId)
            }
            val copyPendingIntent = PendingIntent.getBroadcast(
                context,
                notificationId + 100_000,
                copyIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val copyLabel = if (isRtl) "کپی $copyableCode" else "Copy $copyableCode"
            builder.addAction(0, copyLabel, copyPendingIntent)
        }

        // Quick Action 2: Inline Direct Reply (RemoteInput) for replyable conversations
        val isReplyable = SmsAddressUtils.isPhoneLike(sms.senderAddress) || category == SmsCategory.PERSONAL
        val canSendDirect = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.SEND_SMS
        ) == PackageManager.PERMISSION_GRANTED
        if (isReplyable && canSendDirect) {
            val replyHint = if (isRtl) "پاسخ سریع..." else "Reply..."
            val replyLabel = if (isRtl) "پاسخ" else "Reply"
            val remoteInput = RemoteInput.Builder(KEY_DIRECT_REPLY_TEXT)
                .setLabel(replyHint)
                .build()
            val replyIntent = Intent(context, DirectReplyActionReceiver::class.java).apply {
                putExtra(EXTRA_REPLY_SENDER, sms.senderAddress)
                putExtra(EXTRA_REPLY_NAME, sms.senderName.ifBlank { sms.senderAddress })
                putExtra(EXTRA_NOTIFICATION_ID, notificationId)
            }
            // RemoteInput requires FLAG_MUTABLE on Android 12+ with an explicit component Intent (Android 14+ safe)
            val replyFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
            } else {
                PendingIntent.FLAG_UPDATE_CURRENT
            }
            val replyPendingIntent = PendingIntent.getBroadcast(
                context,
                notificationId + 300_000,
                replyIntent,
                replyFlags
            )
            val replyAction = NotificationCompat.Action.Builder(
                R.drawable.ic_notification_sms,
                replyLabel,
                replyPendingIntent
            )
                .addRemoteInput(remoteInput)
                .setAllowGeneratedReplies(true)
                .setSemanticAction(NotificationCompat.Action.SEMANTIC_ACTION_REPLY)
                .setShowsUserInterface(false)
                .build()
            builder.addAction(replyAction)
        }

        // Quick Action 3: Mark as Read (syncs both Room and system Telephony.Sms provider)
        val markReadIntent = Intent(context, MarkAsReadActionReceiver::class.java).apply {
            putExtra(EXTRA_MARK_READ_SENDER, sms.senderAddress)
            putExtra(EXTRA_NOTIFICATION_ID, notificationId)
        }
        val markReadPendingIntent = PendingIntent.getBroadcast(
            context,
            notificationId + 200_000,
            markReadIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val markReadLabel = if (isRtl) "خوانده شد" else "Mark as read"
        val markReadAction = NotificationCompat.Action.Builder(
            0,
            markReadLabel,
            markReadPendingIntent
        )
            .setSemanticAction(NotificationCompat.Action.SEMANTIC_ACTION_MARK_AS_READ)
            .setShowsUserInterface(false)
            .build()
        builder.addAction(markReadAction)

        val nmCompat = NotificationManagerCompat.from(context)
        runCatching {
            nmCompat.notify(notificationId, builder.build())

            // Build or refresh the grouped summary notification when 2+ distinct threads are unread
            val distinctSenders = allUnreadMessages
                .groupBy { SmsAddressUtils.canonicalThreadKey(it.senderAddress) }
            if (distinctSenders.size >= 2) {
                val summaryInboxStyle = NotificationCompat.InboxStyle()
                allUnreadMessages.take(5).forEach { msg ->
                    val name = msg.senderName.ifBlank { msg.senderAddress }
                    summaryInboxStyle.addLine("$name: ${msg.body.replace("\n", " ").take(80)}")
                }
                val summaryTitle = if (isRtl) {
                    "${allUnreadMessages.size} پیام خوانده‌نشده از ${distinctSenders.size} گفتگو"
                } else {
                    "${allUnreadMessages.size} unread messages from ${distinctSenders.size} chats"
                }
                summaryInboxStyle.setSummaryText(summaryTitle)

                val summaryOpenIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
                }
                val summaryPendingIntent = PendingIntent.getActivity(
                    context,
                    SUMMARY_NOTIFICATION_ID,
                    summaryOpenIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                val summaryNotification = NotificationCompat.Builder(context, CHANNEL_SILENT)
                    .setSmallIcon(R.drawable.ic_notification_sms)
                    .setContentTitle(if (isRtl) "پیام‌یار" else "PayamYar")
                    .setContentText(summaryTitle)
                    .setStyle(summaryInboxStyle)
                    .setGroup(NOTIFICATION_GROUP_KEY)
                    .setGroupSummary(true)
                    .setAutoCancel(true)
                    .setContentIntent(summaryPendingIntent)
                    .setPriority(NotificationCompat.PRIORITY_LOW)
                    .build()

                nmCompat.notify(SUMMARY_NOTIFICATION_ID, summaryNotification)
            }
        }.onFailure { e ->
            Log.e(TAG, "Failed posting SMS notification", e)
        }
    }
}

class CopyCodeActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val code = intent.getStringExtra(SmsNotificationHelper.EXTRA_COPY_CODE) ?: return
        val sender = intent.getStringExtra(SmsNotificationHelper.EXTRA_MARK_READ_SENDER)
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("SMS Code", code))
        Toast.makeText(context, "کپی شد: $code", Toast.LENGTH_SHORT).show()

        if (!sender.isNullOrBlank()) {
            val pendingResult = goAsync()
            val appContext = context.applicationContext
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                try {
                    withTimeout(4_000L) {
                        val dao = PayamYarDatabase.getInstance(appContext).smsDao()
                        val variants = SmsAddressUtils.addressVariants(sender)
                        if (variants.isNotEmpty()) {
                            dao.markThreadAsReadByAddresses(variants)
                        }
                        SmsContentReader(appContext).markThreadReadInSystem(sender)
                        SmsNotificationHelper.cancelThreadNotification(appContext, sender)
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "Failed marking OTP thread read after copy", e)
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}

class MarkAsReadActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val sender = intent.getStringExtra(SmsNotificationHelper.EXTRA_MARK_READ_SENDER) ?: return
        val pendingResult = goAsync()
        val appContext = context.applicationContext

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                withTimeout(5_000L) {
                    val dao = PayamYarDatabase.getInstance(appContext).smsDao()
                    val variants = SmsAddressUtils.addressVariants(sender)
                    if (variants.isNotEmpty()) {
                        dao.markThreadAsReadByAddresses(variants)
                    }
                    SmsContentReader(appContext).markThreadReadInSystem(sender)
                    SmsNotificationHelper.cancelThreadNotification(appContext, sender)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed marking thread as read from notification action", e)
            } finally {
                pendingResult.finish()
            }
        }
    }
}

class DirectReplyActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val remoteResults = RemoteInput.getResultsFromIntent(intent) ?: return
        val replyText = remoteResults
            .getCharSequence(SmsNotificationHelper.KEY_DIRECT_REPLY_TEXT)
            ?.toString()
            ?.trim()
            .orEmpty()
        val sender = intent.getStringExtra(SmsNotificationHelper.EXTRA_REPLY_SENDER)?.trim().orEmpty()
        val senderName = intent.getStringExtra(SmsNotificationHelper.EXTRA_REPLY_NAME)?.trim().orEmpty()
        if (replyText.isEmpty() || sender.isEmpty()) return

        val pendingResult = goAsync()
        val appContext = context.applicationContext

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                withTimeout(10_000L) {
                    val draftStore = ThreadDraftStore(appContext)
                    val preferredSim = draftStore.getPreferredSimId(sender)
                    val sentEntity = SmsSender(appContext).sendSms(
                        recipientAddress = sender,
                        recipientName = senderName.ifBlank { sender },
                        body = replyText,
                        preferredSubscriptionId = preferredSim
                    )
                    val dao = PayamYarDatabase.getInstance(appContext).smsDao()
                    dao.upsert(sentEntity)
                    val variants = SmsAddressUtils.addressVariants(sender)
                    if (variants.isNotEmpty()) {
                        dao.markThreadAsReadByAddresses(variants)
                    }
                    SmsContentReader(appContext).markThreadReadInSystem(sender)
                    draftStore.clearDraft(sender)
                    SmsNotificationHelper.cancelThreadNotification(appContext, sender)
                }
            } catch (e: SecurityException) {
                Log.e(TAG, "Direct reply failed: SEND_SMS permission missing", e)
                Handler(Looper.getMainLooper()).post {
                    Toast.makeText(
                        appContext,
                        "دسترسی ارسال پیامک برای پاسخ سریع فعال نیست",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            } catch (e: Exception) {
                Log.e(TAG, "Direct reply failed", e)
                Handler(Looper.getMainLooper()).post {
                    Toast.makeText(
                        appContext,
                        "ارسال پاسخ ناموفق بود",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
