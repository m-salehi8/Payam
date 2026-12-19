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
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.ClassifiedSmsEntity
import com.example.data.model.SmsCategory

object SmsNotificationHelper {

    private const val LEGACY_CHANNEL_MESSAGES = "payamyar_messages"
    private const val CHANNEL_MESSAGES = "payamyar_messages_mellow_v2"
    private const val CHANNEL_SILENT = "payamyar_silent_categories"
    const val EXTRA_OPEN_SENDER = "extra_open_sender"
    const val EXTRA_COPY_CODE = "extra_copy_code"

    private fun mellowSoundUri(context: Context): Uri {
        return Uri.parse("android.resource://${context.packageName}/${R.raw.mellow_chime}")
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
            "Messages (Mellow Chime)",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Soft, calm chime for personal messages, OTPs, banking, and orders"
            setSound(mellowSoundUri(context), audioAttrs)
            enableVibration(true)
            vibrationPattern = longArrayOf(0L, 65L)
        }

        val silentChannel = NotificationChannel(
            CHANNEL_SILENT,
            "Discounts & Promos (Silent)",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Silent delivery for coupons and promotional messages"
            setSound(null, null)
            enableVibration(false)
        }

        manager.createNotificationChannel(mainChannel)
        manager.createNotificationChannel(silentChannel)
    }

    fun playMellowPreview(context: Context) {
        runCatching {
            val player = MediaPlayer.create(context.applicationContext, R.raw.mellow_chime) ?: return
            player.setOnCompletionListener { it.release() }
            player.setOnErrorListener { mp, _, _ ->
                mp.release()
                true
            }
            player.start()
        }
    }

    fun cancelAllNotifications(context: Context) {
        runCatching { NotificationManagerCompat.from(context).cancelAll() }
    }

    fun showIncomingSmsNotification(context: Context, sms: ClassifiedSmsEntity) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        ensureChannels(context)

        val category = sms.categoryEnum
        // Never disturb the user with spam notifications
        if (category == SmsCategory.SPAM) return

        val channelId = if (category == SmsCategory.DISCOUNT) CHANNEL_SILENT else CHANNEL_MESSAGES
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_SENDER, sms.senderAddress)
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            sms.senderAddress.hashCode(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = when (category) {
            SmsCategory.OTP -> "OTP • ${sms.serviceName ?: sms.senderName}"
            SmsCategory.BANKING -> sms.bankName ?: sms.senderName
            SmsCategory.DISCOUNT -> "Coupon • ${sms.brandName ?: sms.senderName}"
            SmsCategory.ORDER -> "Order • ${sms.courierName ?: sms.senderName}"
            else -> sms.senderName.ifBlank { sms.senderAddress }
        }

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(sms.body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(sms.body))
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .setPriority(
                if (channelId == CHANNEL_MESSAGES) NotificationCompat.PRIORITY_HIGH
                else NotificationCompat.PRIORITY_LOW
            )

        if (channelId == CHANNEL_MESSAGES) {
            builder.setSound(mellowSoundUri(context))
            builder.setVibrate(longArrayOf(0L, 65L))
        }

        val copyableCode = sms.otpCode ?: sms.promoCode ?: sms.trackingCode
        if (!copyableCode.isNullOrBlank()) {
            val copyIntent = Intent(context, CopyCodeActionReceiver::class.java).apply {
                putExtra(EXTRA_COPY_CODE, copyableCode)
            }
            val copyPendingIntent = PendingIntent.getBroadcast(
                context,
                copyableCode.hashCode(),
                copyIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(0, "Copy $copyableCode", copyPendingIntent)
        }

        runCatching {
            NotificationManagerCompat.from(context).notify(sms.id.toInt(), builder.build())
        }
    }
}

class CopyCodeActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val code = intent.getStringExtra(SmsNotificationHelper.EXTRA_COPY_CODE) ?: return
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("SMS Code", code))
        Toast.makeText(context, "Copied $code", Toast.LENGTH_SHORT).show()
    }
}
