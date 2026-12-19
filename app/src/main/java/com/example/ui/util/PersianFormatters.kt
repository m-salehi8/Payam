package com.example.ui.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PersianFormatters {

    fun toPersianDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (c in input) {
            when (c) {
                in '۰'..'۹' -> sb.append(('0' + (c - '۰')))
                in '٠'..'٩' -> sb.append(('0' + (c - '٠')))
                '٬' -> sb.append(',')
                else -> sb.append(c)
            }
        }
        return sb.toString()
    }

    fun formatIntFa(value: Int): String = value.toString()

    fun formatAmountFa(amount: Long): String {
        val symbols = DecimalFormatSymbols(Locale.US)
        return DecimalFormat("#,###", symbols).format(amount)
    }

    fun formatCurrencyLabel(label: String?): String = when (label?.trim()) {
        "ریال" -> "IRR"
        "تومان" -> "Toman"
        null, "" -> "IRR"
        else -> label
    }

    fun formatOtpSpaced(code: String): String {
        val clean = code.filter { it.isDigit() || it.isLetter() }
        return when (clean.length) {
            6 -> "${clean.substring(0, 3)} ${clean.substring(3)}"
            8 -> "${clean.substring(0, 4)} ${clean.substring(4)}"
            5 -> "${clean.substring(0, 2)} ${clean.substring(2)}"
            else -> clean
        }
    }

    fun formatRelativeTimeFa(timestamp: Long, now: Long = System.currentTimeMillis()): String {
        val diff = (now - timestamp).coerceAtLeast(0L)
        val minutes = diff / 60_000L
        val hours = minutes / 60L
        val days = hours / 24L

        return when {
            minutes < 1 -> "Just now"
            minutes < 60 -> "${minutes}m ago"
            hours < 24 -> "${hours}h ago"
            days == 1L -> "Yesterday"
            days < 7 -> "${days}d ago"
            else -> {
                val sdf = SimpleDateFormat("MMM d • HH:mm", Locale.US)
                sdf.format(Date(timestamp))
            }
        }
    }

    fun isOtpFresh(timestamp: Long, now: Long = System.currentTimeMillis()): Boolean {
        return (now - timestamp) in 0L..(10 * 60_000L)
    }

    fun copyToClipboard(context: Context, label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    fun openSystemSmsReply(context: Context, phoneAddress: String) {
        if (phoneAddress.isBlank()) return
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("smsto:${Uri.encode(phoneAddress)}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }
}
