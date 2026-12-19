package com.example.ui.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.ContactsContract
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import com.example.data.local.ClassifiedSmsEntity
import com.example.sms.SmsAddressUtils
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class MessageEntityType {
    OTP,
    LINK,
    PHONE,
    AMOUNT
}

@Immutable
data class DetectedMessageEntity(
    val type: MessageEntityType,
    val label: String,
    val value: String,
    val displayText: String
)

@Immutable
data class JalaliDate(
    val year: Int,
    val month: Int,
    val day: Int
)

object PersianFormatters {

    private const val LRI = "\u2066" // Unicode Left-to-Right Isolate
    private const val PDI = "\u2069" // Unicode Pop Directional Isolate

    private val JALALI_MONTHS_FA = arrayOf(
        "",
        "فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور",
        "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند"
    )

    private val JALALI_MONTHS_EN = arrayOf(
        "",
        "Farvardin", "Ordibehesht", "Khordad", "Tir", "Mordad", "Shahrivar",
        "Mehr", "Aban", "Azar", "Dey", "Bahman", "Esfand"
    )

    private val URL_REGEX = Regex("""(https?://[^\s<>"]+|www\.[^\s<>"]+)""", RegexOption.IGNORE_CASE)
    private val PHONE_REGEX = Regex("""(?<!\d)((?:\+98|0098|0)?9\d{9}|\+?[1-9]\d{9,12}|021\d{8})(?!\d)""")
    private val AMOUNT_REGEX = Regex(
        """(\d{1,3}(?:[,٬]\d{3})+|\d{4,})\s*(تومان|ریال|toman|irr|rial|\$|usd|eur)""",
        RegexOption.IGNORE_CASE
    )
    private val OTP_FALLBACK_REGEX = Regex("""(?<!\d)(\d{4,8})(?!\d)""")

    // ThreadLocal formatters prevent allocating SimpleDateFormat / DecimalFormat on every list row recomposition
    private val AMOUNT_FORMATTER = object : ThreadLocal<DecimalFormat>() {
        override fun initialValue(): DecimalFormat = DecimalFormat("#,###", DecimalFormatSymbols(Locale.US))
    }
    private val TIME_HH_MM_FORMATTER = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat = SimpleDateFormat("HH:mm", Locale.US)
    }
    private val SHORT_DATE_FORMATTER = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat = SimpleDateFormat("MMM d", Locale.US)
    }
    private val SEPARATOR_DATE_FORMATTER = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat = SimpleDateFormat("EEE, MMM d", Locale.US)
    }
    private val RELATIVE_FALLBACK_FORMATTER = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat = SimpleDateFormat("MMM d • HH:mm", Locale.US)
    }

    /**
     * Wraps phone numbers, OTP codes, URLs, or signed amounts in Unicode Left-to-Right Isolate
     * markers (LRI/PDI) so they never scramble or invert signs inside Persian RTL strings.
     */
    fun isolateLtr(text: String): String {
        if (text.isEmpty()) return text
        return "$LRI$text$PDI"
    }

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

    /**
     * Converts Latin digits to Persian digits when [usePersianDigits] is enabled,
     * otherwise normalizes to clean Latin digits.
     */
    fun formatDigits(input: String, usePersianDigits: Boolean): String {
        val normalized = toPersianDigits(input)
        if (!usePersianDigits) return normalized
        val sb = StringBuilder(normalized.length)
        for (c in normalized) {
            if (c in '0'..'9') {
                sb.append(('۰' + (c - '0')))
            } else {
                sb.append(c)
            }
        }
        return sb.toString()
    }

    fun formatIntFa(value: Int, usePersianDigits: Boolean = false): String =
        formatDigits(value.toString(), usePersianDigits)

    fun formatAmountFa(amount: Long, usePersianDigits: Boolean = false): String {
        val formatted = AMOUNT_FORMATTER.get()!!.format(amount)
        return formatDigits(formatted, usePersianDigits)
    }

    /**
     * Formats a signed numeric amount (e.g. "+120,000 تومان" or "-485,000 ریال") with
     * proper LTR isolation around the sign + digits so the +/- sign never jumps in Persian RTL.
     */
    fun formatSignedAmount(
        amount: Long,
        sign: String,
        currencyLabel: String?,
        isRtl: Boolean,
        usePersianDigits: Boolean
    ): String {
        val num = formatAmountFa(amount, usePersianDigits)
        val signedNum = if (sign.isNotBlank()) isolateLtr("$sign$num") else isolateLtr(num)
        val unit = formatCurrencyLabel(currencyLabel, isRtl)
        return "$signedNum $unit"
    }

    fun formatCurrencyLabel(label: String?, isRtl: Boolean = false): String = when (label?.trim()) {
        "ریال" -> if (isRtl) "ریال" else "IRR"
        "تومان" -> if (isRtl) "تومان" else "Toman"
        null, "" -> if (isRtl) "ریال" else "IRR"
        else -> label
    }

    fun formatOtpSpaced(code: String): String {
        val clean = toPersianDigits(code).filter { it.isDigit() || it.isLetter() }
        return when (clean.length) {
            6 -> "${clean.substring(0, 3)} ${clean.substring(3)}"
            8 -> "${clean.substring(0, 4)} ${clean.substring(4)}"
            5 -> "${clean.substring(0, 2)} ${clean.substring(2)}"
            else -> clean
        }
    }

    /**
     * Exact Gregorian to Jalali (Solar Hijri) calendar conversion.
     */
    fun gregorianToJalali(gyInput: Int, gm: Int, gd: Int): JalaliDate {
        val gdm = intArrayOf(0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334)
        var gy = gyInput
        val jy: Int
        if (gy > 1600) {
            jy = 979
            gy -= 1600
        } else {
            jy = 0
            gy -= 621
        }
        val gy2 = if (gm > 2) gy + 1 else gy
        var days = (365 * gy) + ((gy2 + 3) / 4) - ((gy2 + 99) / 100) + ((gy2 + 399) / 400) - 80 + gd + gdm[gm - 1]
        var jalaliYear = jy + 33 * (days / 12053)
        days %= 12053
        jalaliYear += 4 * (days / 1461)
        days %= 1461
        if (days > 365) {
            jalaliYear += (days - 1) / 365
            days = (days - 1) % 365
        }
        val jm = if (days < 186) 1 + (days / 31) else 7 + ((days - 186) / 30)
        val jd = 1 + if (days < 186) (days % 31) else ((days - 186) % 30)
        return JalaliDate(jalaliYear, jm, jd)
    }

    fun isSameDay(ts1: Long, ts2: Long): Boolean {
        val cal = Calendar.getInstance()
        cal.timeInMillis = ts1
        val y1 = cal.get(Calendar.YEAR)
        val d1 = cal.get(Calendar.DAY_OF_YEAR)
        cal.timeInMillis = ts2
        return y1 == cal.get(Calendar.YEAR) && d1 == cal.get(Calendar.DAY_OF_YEAR)
    }

    fun formatClockTime(timestamp: Long, usePersianDigits: Boolean = false): String {
        val formatted = TIME_HH_MM_FORMATTER.get()!!.format(Date(timestamp))
        return isolateLtr(formatDigits(formatted, usePersianDigits))
    }

    /**
     * Compact row timestamp matching the showcase list (e.g. "05:12" today, "Yesterday", or short date).
     */
    fun formatRowTime(
        timestamp: Long,
        isRtl: Boolean = false,
        useJalali: Boolean = false,
        usePersianDigits: Boolean = false,
        now: Long = System.currentTimeMillis()
    ): String {
        val cal = Calendar.getInstance()
        cal.timeInMillis = now
        val nowYear = cal.get(Calendar.YEAR)
        val nowDay = cal.get(Calendar.DAY_OF_YEAR)
        cal.add(Calendar.DAY_OF_YEAR, -1)
        val yestYear = cal.get(Calendar.YEAR)
        val yestDay = cal.get(Calendar.DAY_OF_YEAR)

        cal.timeInMillis = timestamp
        val tsYear = cal.get(Calendar.YEAR)
        val tsDay = cal.get(Calendar.DAY_OF_YEAR)

        val raw = when {
            tsYear == nowYear && tsDay == nowDay ->
                return formatClockTime(timestamp, usePersianDigits = usePersianDigits)
            tsYear == yestYear && tsDay == yestDay ->
                if (isRtl) "دیروز" else "Yesterday"
            useJalali -> {
                val j = gregorianToJalali(
                    tsYear,
                    cal.get(Calendar.MONTH) + 1,
                    cal.get(Calendar.DAY_OF_MONTH)
                )
                val monthName = if (isRtl) JALALI_MONTHS_FA[j.month] else JALALI_MONTHS_EN[j.month]
                "${j.day} $monthName"
            }
            else -> SHORT_DATE_FORMATTER.get()!!.format(Date(timestamp))
        }
        return formatDigits(raw, usePersianDigits)
    }

    /**
     * Date separator pill for the chat timeline ("Today", "Yesterday", Jalali or Gregorian date).
     */
    fun formatDateSeparator(
        timestamp: Long,
        isRtl: Boolean = false,
        useJalali: Boolean = false,
        usePersianDigits: Boolean = false,
        now: Long = System.currentTimeMillis()
    ): String {
        val cal = Calendar.getInstance()
        cal.timeInMillis = now
        val nowYear = cal.get(Calendar.YEAR)
        val nowDay = cal.get(Calendar.DAY_OF_YEAR)
        cal.add(Calendar.DAY_OF_YEAR, -1)
        val yestYear = cal.get(Calendar.YEAR)
        val yestDay = cal.get(Calendar.DAY_OF_YEAR)

        cal.timeInMillis = timestamp
        val tsYear = cal.get(Calendar.YEAR)
        val tsDay = cal.get(Calendar.DAY_OF_YEAR)

        val raw = when {
            tsYear == nowYear && tsDay == nowDay -> if (isRtl) "امروز" else "Today"
            tsYear == yestYear && tsDay == yestDay -> if (isRtl) "دیروز" else "Yesterday"
            useJalali -> {
                val j = gregorianToJalali(
                    tsYear,
                    cal.get(Calendar.MONTH) + 1,
                    cal.get(Calendar.DAY_OF_MONTH)
                )
                val monthName = if (isRtl) JALALI_MONTHS_FA[j.month] else JALALI_MONTHS_EN[j.month]
                "${j.day} $monthName ${j.year}"
            }
            else -> SEPARATOR_DATE_FORMATTER.get()!!.format(Date(timestamp))
        }
        return formatDigits(raw, usePersianDigits)
    }

    fun formatRelativeTimeFa(
        timestamp: Long,
        now: Long = System.currentTimeMillis(),
        isRtl: Boolean = false,
        usePersianDigits: Boolean = false
    ): String {
        val diff = (now - timestamp).coerceAtLeast(0L)
        val minutes = diff / 60_000L
        val hours = minutes / 60L
        val days = hours / 24L

        val raw = if (isRtl) {
            when {
                minutes < 1 -> "هم‌اکنون"
                minutes < 60 -> "$minutes دقیقه پیش"
                hours < 24 -> "$hours ساعت پیش"
                days == 1L -> "دیروز"
                days < 7 -> "$days روز پیش"
                else -> formatRowTime(timestamp, isRtl = true, useJalali = true, usePersianDigits = false, now = now)
            }
        } else {
            when {
                minutes < 1 -> "Just now"
                minutes < 60 -> "${minutes}m ago"
                hours < 24 -> "${hours}h ago"
                days == 1L -> "Yesterday"
                days < 7 -> "${days}d ago"
                else -> RELATIVE_FALLBACK_FORMATTER.get()!!.format(Date(timestamp))
            }
        }
        return formatDigits(raw, usePersianDigits)
    }

    /**
     * Detects tappable OTP codes, links, phone numbers, and amounts inside any SMS message.
     * Should be invoked on Dispatchers.Default for smooth 60/120fps scrolling.
     */
    fun extractMessageEntities(
        sms: ClassifiedSmsEntity,
        isRtl: Boolean = false,
        usePersianDigits: Boolean = false
    ): List<DetectedMessageEntity> {
        val entities = mutableListOf<DetectedMessageEntity>()
        val seenValues = mutableSetOf<String>()
        val scanBody = if (sms.body.length > 1500) sms.body.substring(0, 1500) else sms.body
        val normalizedBody = toPersianDigits(scanBody)

        // 1) OTP / Promo / Tracking code from parser or heuristic
        val parsedOtp = sms.otpCode?.takeIf { it.isNotBlank() }
        if (parsedOtp != null && seenValues.add("otp:$parsedOtp")) {
            entities.add(
                DetectedMessageEntity(
                    type = MessageEntityType.OTP,
                    label = if (isRtl) "کد تایید" else "OTP",
                    value = toPersianDigits(parsedOtp),
                    displayText = formatOtpSpaced(parsedOtp)
                )
            )
        } else {
            val lower = normalizedBody.lowercase()
            if (lower.contains("کد") || lower.contains("code") || lower.contains("otp") || lower.contains("رمز")) {
                val match = OTP_FALLBACK_REGEX.find(normalizedBody)
                val code = match?.groupValues?.getOrNull(1)
                if (code != null && seenValues.add("otp:$code")) {
                    entities.add(
                        DetectedMessageEntity(
                            type = MessageEntityType.OTP,
                            label = if (isRtl) "کد تایید" else "OTP",
                            value = code,
                            displayText = formatOtpSpaced(code)
                        )
                    )
                }
            }
        }

        // 2) Monetary amount (parsed or regex)
        if (sms.amount != null && sms.amount > 0L) {
            val amountStr = "${isolateLtr(formatAmountFa(sms.amount, usePersianDigits))} ${formatCurrencyLabel(sms.currencyLabel, isRtl)}"
            if (seenValues.add("amt:${sms.amount}")) {
                entities.add(
                    DetectedMessageEntity(
                        type = MessageEntityType.AMOUNT,
                        label = if (isRtl) "مبلغ" else "Amount",
                        value = sms.amount.toString(),
                        displayText = amountStr
                    )
                )
            }
        } else {
            AMOUNT_REGEX.find(normalizedBody)?.let { match ->
                val rawNum = match.groupValues[1]
                val rawUnit = match.groupValues[2]
                val display = "${isolateLtr(formatDigits(rawNum, usePersianDigits))} ${formatCurrencyLabel(rawUnit, isRtl)}"
                if (seenValues.add("amt:$rawNum")) {
                    entities.add(
                        DetectedMessageEntity(
                            type = MessageEntityType.AMOUNT,
                            label = if (isRtl) "مبلغ" else "Amount",
                            value = rawNum.replace(",", ""),
                            displayText = display
                        )
                    )
                }
            }
        }

        // 3) Links
        URL_REGEX.findAll(scanBody).take(2).forEach { match ->
            val rawUrl = match.value.trimEnd('.', ',', ')', ']', '،')
            val fullUrl = if (rawUrl.startsWith("http", ignoreCase = true)) rawUrl else "https://$rawUrl"
            if (seenValues.add("url:$fullUrl")) {
                val shortHost = rawUrl.removePrefix("https://").removePrefix("http://").removePrefix("www.")
                    .take(26)
                entities.add(
                    DetectedMessageEntity(
                        type = MessageEntityType.LINK,
                        label = if (isRtl) "لینک" else "Link",
                        value = fullUrl,
                        displayText = isolateLtr(shortHost)
                    )
                )
            }
        }

        // 4) Phone numbers
        PHONE_REGEX.findAll(normalizedBody).take(2).forEach { match ->
            val phone = match.groupValues[1]
            if (seenValues.add("phone:$phone") && phone != parsedOtp) {
                entities.add(
                    DetectedMessageEntity(
                        type = MessageEntityType.PHONE,
                        label = if (isRtl) "تماس" else "Phone",
                        value = phone,
                        displayText = isolateLtr(formatDigits(phone, usePersianDigits))
                    )
                )
            }
        }

        return entities
    }

    fun isOtpFresh(timestamp: Long, now: Long = System.currentTimeMillis()): Boolean {
        return (now - timestamp) in 0L..(10 * 60_000L)
    }

    fun copyToClipboard(context: Context, label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    fun openUrl(context: Context, url: String) {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun openDialer(context: Context, phone: String) {
        runCatching {
            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(phone)}")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun openSystemSmsReply(context: Context, phoneAddress: String) {
        if (phoneAddress.isBlank()) return
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("smsto:${Uri.encode(phoneAddress)}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    /**
     * Opens Android's native Contact creation screen pre-filled with the unknown phone number.
     * Requires zero write-contacts permission.
     */
    fun openAddToContacts(context: Context, phoneNumber: String) {
        if (phoneNumber.isBlank()) return
        val intent = Intent(ContactsContract.Intents.Insert.ACTION).apply {
            type = ContactsContract.RawContacts.CONTENT_TYPE
            putExtra(ContactsContract.Intents.Insert.PHONE, phoneNumber.trim())
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    /**
     * Extracts 1-2 clean initials for saved contact or brand names.
     * Returns empty string for raw phone numbers so avatars can render a Person glyph instead of "+" or "0".
     */
    fun extractAvatarInitials(displayName: String): String {
        val trimmed = displayName.trim()
        if (trimmed.isEmpty() || SmsAddressUtils.isPhoneLike(trimmed)) return ""
        val words = trimmed.split(Regex("[\\s‌\\-_]+")).filter { it.isNotBlank() }
        return when {
            words.size >= 2 -> {
                val first = words[0].firstOrNull()?.uppercaseChar() ?: return ""
                val second = words[1].firstOrNull()?.uppercaseChar() ?: return first.toString()
                val isPersian = first in '\u0600'..'\u06FF' || second in '\u0600'..'\u06FF'
                if (isPersian) "$first $second" else "$first$second"
            }
            words.size == 1 -> words[0].firstOrNull()?.uppercaseChar()?.toString().orEmpty()
            else -> ""
        }
    }

    /**
     * Normalizes Persian/Arabic digits and Arabic ي/ك characters for resilient Persian search matching.
     */
    fun normalizeForSearch(input: String): String {
        if (input.isEmpty()) return ""
        val sb = StringBuilder(input.length)
        for (c in input) {
            when (c) {
                in '۰'..'۹' -> sb.append(('0' + (c - '۰')))
                in '٠'..'٩' -> sb.append(('0' + (c - '٠')))
                'ي', 'ى' -> sb.append('ی')
                'ك' -> sb.append('ک')
                'ۀ', 'ة' -> sb.append('ه')
                else -> sb.append(c.lowercaseChar())
            }
        }
        return sb.toString()
    }

    /**
     * Highlights all occurrences of [query] inside [text] (digit- and Arabic/Persian-normalized).
     */
    fun buildHighlightedText(
        text: String,
        query: String,
        highlightBg: Color,
        highlightColor: Color
    ): AnnotatedString {
        val cleanQuery = normalizeForSearch(query.trim())
        if (cleanQuery.isEmpty() || text.isEmpty()) return AnnotatedString(text)
        val normalizedText = normalizeForSearch(text)
        // Only apply index spans when 1:1 char length matches (true for all our single-char normalizations)
        if (normalizedText.length != text.length) return AnnotatedString(text)

        return buildAnnotatedString {
            append(text)
            var startIndex = 0
            while (startIndex < normalizedText.length) {
                val found = normalizedText.indexOf(cleanQuery, startIndex)
                if (found < 0) break
                val endIndex = (found + cleanQuery.length).coerceAtMost(text.length)
                addStyle(
                    style = SpanStyle(
                        background = highlightBg,
                        color = highlightColor,
                        fontWeight = FontWeight.Bold
                    ),
                    start = found,
                    end = endIndex
                )
                startIndex = endIndex
            }
        }
    }
}
