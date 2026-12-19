package com.example.sms

import android.content.Context
import android.provider.Telephony
import android.util.Log
import com.example.data.parser.LocalPersianSmsParser

private const val TAG = "SmsReliabilityUtils"

/**
 * Shared utilities for phone-address normalization, Telephony thread resolution,
 * incoming broadcast deduplication, and active-screen notification suppression.
 */
object SmsAddressUtils {

    private val WHITESPACE_AND_PUNCT = Regex("[\\s\\-()]+")

    /**
     * Produces a canonical thread key so format variants like "+989121234567",
     * "00989121234567", and "09121234567" map to the exact same conversation.
     * Alphanumeric sender IDs (e.g. "SnappFood", "BluBank") are preserved (trimmed).
     */
    fun canonicalThreadKey(address: String): String {
        val trimmed = LocalPersianSmsParser.normalizeDigits(address).trim()
        if (trimmed.isEmpty()) return ""
        if (trimmed.any { it.isLetter() }) return trimmed

        val compact = trimmed.replace(WHITESPACE_AND_PUNCT, "")
        return when {
            compact.startsWith("+989") && compact.length == 13 -> "0" + compact.substring(3)
            compact.startsWith("00989") && compact.length == 14 -> "0" + compact.substring(4)
            compact.startsWith("989") && compact.length == 12 -> "0" + compact.substring(2)
            else -> compact
        }
    }

    /**
     * Generates common address formatting variants (e.g. 09..., +989..., 00989...)
     * so Telephony provider queries match messages saved under any carrier format.
     */
    fun addressVariants(address: String): List<String> {
        val trimmed = address.trim()
        if (trimmed.isEmpty()) return emptyList()
        val canonical = canonicalThreadKey(trimmed)
        val result = LinkedHashSet<String>()
        result.add(trimmed)
        result.add(canonical)
        if (canonical.startsWith("09") && canonical.length == 11) {
            val core = canonical.substring(1) // 9xxxxxxxxx
            result.add("+98$core")
            result.add("0098$core")
            result.add("98$core")
        }
        return result.toList()
    }

    /**
     * Checks whether a display string looks like a phone number or numeric shortcode
     * so RTL UI can wrap it in an LTR isolate and avoid flipping the leading '+'.
     */
    fun isPhoneLike(value: String): Boolean {
        val trimmed = value.trim()
        if (trimmed.isEmpty()) return false
        val digitCount = trimmed.count { it.isDigit() || it in '۰'..'۹' || it in '٠'..'٩' }
        val letterCount = trimmed.count { it.isLetter() }
        return digitCount >= 3 && letterCount == 0
    }

    /**
     * Safely resolves or creates the Android Telephony thread_id for an address.
     */
    fun resolveThreadId(context: Context, address: String): Long? {
        if (address.isBlank()) return null
        return runCatching {
            val tid = Telephony.Threads.getOrCreateThreadId(context, address.trim())
            tid.takeIf { it > 0L }
        }.onFailure { e ->
            Log.w(TAG, "Could not resolve Telephony thread_id for $address", e)
        }.getOrNull()
    }
}

/**
 * Thread-safe in-memory sliding-window deduplicator to guarantee that an incoming SMS
 * is never processed twice or notified twice across SmsDeliverReceiver and SmsBroadcastReceiver.
 */
object SmsDeduplicator {
    private const val WINDOW_MS = 15_000L
    private const val MAX_ENTRIES = 128

    private val recentMessages = LinkedHashMap<String, Long>(64, 0.75f, true)

    @Synchronized
    fun tryAcquire(senderAddress: String, body: String, nowMs: Long = System.currentTimeMillis()): Boolean {
        val key = "${SmsAddressUtils.canonicalThreadKey(senderAddress)}|${body.trim()}"
        val iterator = recentMessages.entries.iterator()
        while (iterator.hasNext()) {
            val entry = iterator.next()
            if (nowMs - entry.value > WINDOW_MS) {
                iterator.remove()
            }
        }
        val previous = recentMessages[key]
        if (previous != null && (nowMs - previous) <= WINDOW_MS) {
            return false
        }
        recentMessages[key] = nowMs
        while (recentMessages.size > MAX_ENTRIES) {
            val eldest = recentMessages.entries.firstOrNull()?.key ?: break
            recentMessages.remove(eldest)
        }
        return true
    }
}

/**
 * Tracks the conversation currently open in foreground so incoming notifications
 * don't chime over the user while they are actively viewing that exact chat.
 */
object ActiveThreadTracker {
    @Volatile
    private var activeCanonicalKey: String? = null

    fun setActiveThread(senderAddress: String?) {
        activeCanonicalKey = senderAddress?.let { SmsAddressUtils.canonicalThreadKey(it) }
    }

    fun isThreadActive(senderAddress: String): Boolean {
        val current = activeCanonicalKey ?: return false
        return current.isNotEmpty() && current == SmsAddressUtils.canonicalThreadKey(senderAddress)
    }
}

/**
 * Helper to check user-muted senders stored in UI preferences from background receivers.
 */
object MutedSendersStore {
    private const val UI_PREFS_NAME = "payamyar_ui_prefs"
    private const val KEY_MUTED_SENDERS = "ui_muted_senders"

    fun isSenderMuted(context: Context, senderAddress: String): Boolean {
        return runCatching {
            val prefs = context.applicationContext.getSharedPreferences(UI_PREFS_NAME, Context.MODE_PRIVATE)
            val muted = prefs.getStringSet(KEY_MUTED_SENDERS, emptySet()).orEmpty()
            if (muted.isEmpty()) return false
            val targetKey = SmsAddressUtils.canonicalThreadKey(senderAddress)
            muted.any { it == senderAddress || SmsAddressUtils.canonicalThreadKey(it) == targetKey }
        }.getOrDefault(false)
    }
}
