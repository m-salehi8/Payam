package com.example.data.parser

import com.example.data.local.ClassifiedSmsEntity
import com.example.data.model.ClassificationSource
import com.example.data.model.SmsCategory
import com.example.data.model.TransactionType

object LocalPersianSmsParser {

    private val PERSIAN_DIGITS = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')
    private val ARABIC_DIGITS = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')

    private val KNOWN_BANKS = listOf(
        "بانک ملت" to "بانک ملت",
        "bankmellat" to "بانک ملت",
        "mellat" to "بانک ملت",
        "ملت" to "بانک ملت",
        "بانک ملی" to "بانک ملی",
        "bankmelli" to "بانک ملی",
        "melli" to "بانک ملی",
        "بام" to "بانک ملی",
        "بانک سامان" to "بانک سامان",
        "saman" to "بانک سامان",
        "بلوبانک" to "بلوبانک",
        "blubank" to "بلوبانک",
        "بلو" to "بلوبانک",
        "پاسارگاد" to "بانک پاسارگاد",
        "pasargad" to "بانک پاسارگاد",
        "تجارت" to "بانک تجارت",
        "tejarat" to "بانک تجارت",
        "صادرات" to "بانک صادرات",
        "saderat" to "بانک صادرات",
        "سپه" to "بانک سپه",
        "sepah" to "بانک سپه",
        "کشاورزی" to "بانک کشاورزی",
        "keshavarzi" to "بانک کشاورزی",
        "مسکن" to "بانک مسکن",
        "maskan" to "بانک مسکن",
        "رفاه" to "بانک رفاه",
        "بانک شهر" to "بانک شهر",
        "آینده" to "بانک آینده",
        "ayandeh" to "بانک آینده",
        "بانک سینا" to "بانک سینا",
        "اقتصاد نوین" to "اقتصاد نوین",
        "پارسیان" to "بانک پارسیان",
        "parsian" to "بانک پارسیان",
        "گردشگری" to "بانک گردشگری",
        "مهر ایران" to "قرض‌الحسنه مهر",
        "رسالت" to "بانک رسالت",
        "ویپاد" to "ویپاد",
        "wepod" to "ویپاد",
        "بانک دی" to "بانک دی",
        "کارآفرین" to "بانک کارآفرین",
        "ایران زمین" to "بانک ایران‌زمین",
        "خاورمیانه" to "بانک خاورمیانه",
        "پست بانک" to "پست‌بانک",
        "شاپرک" to "شاپرک",
        "اسنپ‌پی" to "اسنپ‌پی",
        "اسنپ پی" to "اسنپ‌پی",
        "تارا" to "تارا",
        "دیجی‌پی" to "دیجی‌پی"
    )

    private val KNOWN_BRANDS = listOf(
        "اسنپ‌فود" to "اسنپ‌فود",
        "اسنپ فود" to "اسنپ‌فود",
        "snappfood" to "اسنپ‌فود",
        "اسنپ‌مارکت" to "اسنپ‌مارکت",
        "اسنپ مارکت" to "اسنپ‌مارکت",
        "اسنپ‌باکس" to "اسنپ‌باکس",
        "اسنپ اکسپرس" to "اسنپ‌اکسپرس",
        "اسنپ‌تریپ" to "اسنپ‌تریپ",
        "اسنپ" to "اسنپ",
        "snapp" to "اسنپ",
        "دیجی‌کالا" to "دیجی‌کالا",
        "دیجی کالا" to "دیجی‌کالا",
        "digikala" to "دیجی‌کالا",
        "دیجی‌جت" to "دیجی‌جت",
        "دیجی‌کلاب" to "دیجی‌کلاب",
        "دیجی‌پی" to "دیجی‌پی",
        "تپسی" to "تپسی",
        "tapsi" to "تپسی",
        "علی‌بابا" to "علی‌بابا",
        "علی بابا" to "علی‌بابا",
        "ازکی" to "ازکی",
        "تخفیفان" to "تخفیفان",
        "اکالا" to "اکالا",
        "okala" to "اکالا",
        "خانومی" to "خانومی",
        "باسلام" to "باسلام",
        "ترب" to "ترب",
        "فیلیمو" to "فیلیمو",
        "نماوا" to "نماوا",
        "فلایتیو" to "فلایتیو",
        "تیپاکس" to "تیپاکس",
        "tipax" to "تیپاکس",
        "چاپار" to "چاپار",
        "ماهکس" to "ماهکس",
        "پست پیشتاز" to "شرکت پست",
        "شرکت پست" to "شرکت پست",
        "پست" to "شرکت پست",
        "ماکسیم" to "ماکسیم",
        "دیوار" to "دیوار",
        "شیپور" to "شیپور",
        "ایرانسل" to "ایرانسل",
        "irancell" to "ایرانسل",
        "همراه اول" to "همراه اول",
        "mci" to "همراه اول",
        "رایتل" to "رایتل",
        "طاقچه" to "طاقچه",
        "فیدیبو" to "فیدیبو",
        "بانی‌مد" to "بانی‌مد",
        "بانی مد" to "بانی‌مد",
        "تکنولایف" to "تکنولایف",
        "مقداد" to "مقداد آی‌تی"
    )

    private val OTP_KEYWORDS = listOf(
        "کد تایید", "کد تأیید", "کد ورود", "رمز یکبار مصرف", "رمز یکبارمصرف",
        "رمز پویا", "رمز دوم", "کد امنیتی", "کد فعالسازی", "کد فعال‌سازی",
        "کد احراز", "پین کد", "کد اعتبارسنجی", "کد تاییدیه",
        "verification code", "verify code", "otp", "security code", "passcode", "login code", "code:"
    )

    private val DISCOUNT_KEYWORDS = listOf(
        "کد تخفیف", "کدتخفیف", "کوپن", "کد هدیه", "هدیه خرید", "کد جایزه",
        "درصد تخفیف", "تومان تخفیف", "هزار تومان تخفیف", "بن خرید", "کد اعتبار",
        "تخفیف سفارش", "تخفیف اولین", "تخفیف اختصاصی", "ارسال رایگان با کد",
        "promo code", "discount code", "coupon", "voucher"
    )

    private val BANK_KEYWORDS = listOf(
        "برداشت", "واریز", "مانده", "موجودی", "حساب", "انتقال وجه", "کارت به کارت",
        "تراکنش", "پایا", "ساتنا", "شبا", "خرید از", "مبلغ:", "حساب:", "مانده:",
        "موجودی:", "بانک", "قسط", "چک صیادی", "پرداخت قبض", "کارمزد",
        "withdraw", "deposit", "balance", "pos"
    )

    private val ORDER_KEYWORDS = listOf(
        "کد تحویل", "کد رهگیری", "کد پیگیری مرسوله", "بارکد پستی", "مرسوله",
        "بسته پستی", "بسته شما", "سفارش شما", "تحویل پیک", "تحویل مامور",
        "مامور پخش", "ارسال شد", "در حال ارسال", "تیپاکس", "اسنپ‌باکس",
        "پست پیشتاز", "پیک موتوری", "سفیر", "تحویل داده شد", "tracking"
    )

    private val SPAM_KEYWORDS = listOf(
        "لغو11", "لغو ۱۱", "لغو 11", "لغو:11", "لغو=11", "لغو=۱۱",
        "ارسال عدد", "پاسخ با عدد", "قرعه‌کشی", "قرعه کشی", "جشنواره فروش",
        "ثبت نام رایگان", "ثبت‌نام رایگان", "پیشنهاد شگفت", "تبلیغ",
        "تور لحظه آخری", "خرید اقساطی", "فروش اقساطی", "مشاوره رایگان",
        "حراج ویژه", "فروش ویژه", "پیش‌فروش", "کلینیک زیبایی", "مهاجرت",
        "فقط تا پایان", "همین حالا", "تخفیف تا"
    )

    fun normalizeDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (c in input) {
            val pIdx = PERSIAN_DIGITS.indexOf(c)
            if (pIdx >= 0) {
                sb.append(('0'.code + pIdx).toChar())
                continue
            }
            val aIdx = ARABIC_DIGITS.indexOf(c)
            if (aIdx >= 0) {
                sb.append(('0'.code + aIdx).toChar())
                continue
            }
            sb.append(c)
        }
        return sb.toString()
    }

    fun parse(
        id: Long,
        senderAddress: String,
        senderName: String,
        body: String,
        timestamp: Long
    ): ClassifiedSmsEntity {
        val normalizedBody = normalizeDigits(body)
        val lower = normalizedBody.lowercase()
        val combinedLower = "${normalizeDigits(senderAddress).lowercase()} ${normalizeDigits(senderName).lowercase()} $lower"

        // 1. Check OTP first (high urgency, distinct pattern)
        val hasOtpKeyword = OTP_KEYWORDS.any { lower.contains(it) }
        val otpCode = if (hasOtpKeyword) extractOtpCode(normalizedBody) else null
        if (hasOtpKeyword && otpCode != null) {
            val service = detectBank(combinedLower) ?: detectBrand(combinedLower) ?: cleanSenderName(senderName, senderAddress)
            return ClassifiedSmsEntity(
                id = id,
                senderAddress = senderAddress,
                senderName = senderName,
                body = body,
                timestamp = timestamp,
                category = SmsCategory.OTP.name,
                classificationSource = ClassificationSource.LOCAL.name,
                confidence = 0.96f,
                otpCode = otpCode,
                serviceName = service,
                aiSummary = "کد تایید $service"
            )
        }

        // 2. Check Discount / Promo codes (must have explicit promo code or strong discount offer)
        val hasDiscountKeyword = DISCOUNT_KEYWORDS.any { lower.contains(it) }
        val promoCode = extractPromoCode(normalizedBody, hasDiscountKeyword || lower.contains("تخفیف"))
        val discountVal = extractDiscountValue(normalizedBody)
        if ((hasDiscountKeyword && (promoCode != null || discountVal != null)) ||
            (promoCode != null && (lower.contains("تخفیف") || lower.contains("هدیه") || lower.contains("off")))
        ) {
            val brand = detectBrand(combinedLower) ?: cleanSenderName(senderName, senderAddress)
            val expiry = extractExpiry(body)
            return ClassifiedSmsEntity(
                id = id,
                senderAddress = senderAddress,
                senderName = senderName,
                body = body,
                timestamp = timestamp,
                category = SmsCategory.DISCOUNT.name,
                classificationSource = ClassificationSource.LOCAL.name,
                confidence = if (promoCode != null) 0.94f else 0.78f,
                promoCode = promoCode,
                brandName = brand,
                discountValue = discountVal,
                expiryText = expiry,
                aiSummary = listOfNotNull(brand, discountVal).joinToString(" • ").ifBlank { "کد تخفیف" }
            )
        }

        // 3. Check Banking transactions
        val detectedBank = detectBank(combinedLower)
        val bankSignalCount = BANK_KEYWORDS.count { lower.contains(it) }
        val hasSignedMoneyLine = Regex("(?m)^[+-]\\s*[0-9]{1,3}(?:[,٬][0-9]{3})+").containsMatchIn(normalizedBody)
        val isBanking = (detectedBank != null && (bankSignalCount >= 1 || hasSignedMoneyLine)) ||
            bankSignalCount >= 2 ||
            (hasSignedMoneyLine && (lower.contains("مانده") || lower.contains("حساب") || lower.contains("ریال") || lower.contains("تومان")))

        if (isBanking) {
            val txType = detectTransactionType(lower, normalizedBody)
            val (amount, currency) = extractAmountAndCurrency(normalizedBody)
            val balance = extractBalance(normalizedBody)
            val card4 = extractCardLast4(normalizedBody)
            val bankLabel = detectedBank ?: cleanSenderName(senderName, senderAddress)
            return ClassifiedSmsEntity(
                id = id,
                senderAddress = senderAddress,
                senderName = senderName,
                body = body,
                timestamp = timestamp,
                category = SmsCategory.BANKING.name,
                classificationSource = ClassificationSource.LOCAL.name,
                confidence = if (amount != null) 0.95f else 0.80f,
                bankName = bankLabel,
                transactionType = txType.name,
                amount = amount,
                currencyLabel = currency,
                balanceText = balance,
                cardLast4 = card4,
                aiSummary = "${txType.labelFa} • $bankLabel"
            )
        }

        // 4. Check Orders & Deliveries
        val hasOrderKeyword = ORDER_KEYWORDS.any { lower.contains(it) }
        if (hasOrderKeyword) {
            val courier = detectBrand(combinedLower) ?: cleanSenderName(senderName, senderAddress)
            val tracking = extractTrackingCode(normalizedBody)
            val status = detectOrderStatus(lower)
            return ClassifiedSmsEntity(
                id = id,
                senderAddress = senderAddress,
                senderName = senderName,
                body = body,
                timestamp = timestamp,
                category = SmsCategory.ORDER.name,
                classificationSource = ClassificationSource.LOCAL.name,
                confidence = if (tracking != null) 0.92f else 0.78f,
                trackingCode = tracking,
                courierName = courier,
                orderStatus = status,
                aiSummary = "$courier • $status"
            )
        }

        // 5. Check Ads / Spam (strictly filter promotional noise out of primary inbox)
        val isAutomated = isAutomatedSender(senderAddress)
        val hasSpamKeyword = SPAM_KEYWORDS.any { lower.contains(it) }
        val hasUrlOrUssd = lower.contains("http://") || lower.contains("https://") ||
            lower.contains("www.") || Regex("\\*[0-9*]+#").containsMatchIn(normalizedBody)
        val hasPromoBuzzword = lower.contains("تخفیف") || lower.contains("فروش") ||
            lower.contains("خرید") || lower.contains("عضویت") || lower.contains("جایزه") ||
            lower.contains("رایگان") || lower.contains("بسته اینترنت")

        if (hasSpamKeyword || (isAutomated && (hasUrlOrUssd || hasPromoBuzzword))) {
            return ClassifiedSmsEntity(
                id = id,
                senderAddress = senderAddress,
                senderName = senderName,
                body = body,
                timestamp = timestamp,
                category = SmsCategory.SPAM.name,
                classificationSource = ClassificationSource.LOCAL.name,
                confidence = if (hasSpamKeyword) 0.90f else 0.72f,
                brandName = detectBrand(combinedLower),
                aiSummary = "تبلیغات • ${cleanSenderName(senderName, senderAddress)}"
            )
        }

        // 6. Clean Personal / Important message
        val isLikelyPersonalPhone = isPersonalMobileNumber(senderAddress) || senderName != senderAddress
        return ClassifiedSmsEntity(
            id = id,
            senderAddress = senderAddress,
            senderName = senderName,
            body = body,
            timestamp = timestamp,
            category = SmsCategory.PERSONAL.name,
            classificationSource = ClassificationSource.LOCAL.name,
            confidence = if (isLikelyPersonalPhone) 0.88f else 0.65f,
            aiSummary = body.lineSequence().firstOrNull()?.take(60)
        )
    }

    private fun extractOtpCode(normalized: String): String? {
        val labeled = Regex(
            "(?:کد(?:\\s+تایید|\\s+تأیید|\\s+ورود|\\s+امنیتی|\\s+فعالسازی|\\s+فعال‌سازی|\\s+احراز)?|رمز(?:\\s+پویا|\\s+دوم|\\s+یکبار\\s*مصرف)?|code|otp|pin)\\s*[:：\\-]?\\s*([0-9]{4,8})",
            RegexOption.IGNORE_CASE
        )
        labeled.find(normalized)?.groupValues?.getOrNull(1)?.let { return it }

        val gPrefix = Regex("G-([0-9]{4,8})").find(normalized)
        if (gPrefix != null) return gPrefix.groupValues[1]

        val standalone = Regex("(?<!\\d)([0-9]{4,7})(?!\\d)")
        return standalone.findAll(normalized)
            .map { it.groupValues[1] }
            .firstOrNull { !it.startsWith("140") && !it.startsWith("139") && !it.startsWith("202") }
    }

    private fun extractPromoCode(normalized: String, hasKeyword: Boolean): String? {
        val labeled = Regex(
            "(?:کد\\s*تخفیف|کد\\s*هدیه|کوپن|بن\\s*تخفیف|کد\\s*اعتبار|کد|code|promo|voucher)\\s*[:：\\-]?\\s*([A-Za-z0-9_\\-]{3,22})",
            RegexOption.IGNORE_CASE
        )
        labeled.find(normalized)?.groupValues?.getOrNull(1)?.let { candidate ->
            val low = candidate.lowercase()
            if (low !in setOf("http", "https", "www", "11", "0", "1") &&
                candidate.any { it.isLetter() }
            ) {
                return candidate.uppercase()
            }
        }
        if (hasKeyword) {
            val tokenRegex = Regex("\\b([A-Za-z]{2,12}[0-9]{1,6}|[A-Za-z]{4,14})\\b")
            val ignored = setOf(
                "http", "https", "www", "com", "ir", "sms", "off", "app", "link",
                "code", "promo", "snapp", "tapsi", "digikala", "snappfood", "okala"
            )
            tokenRegex.findAll(normalized)
                .map { it.groupValues[1] }
                .firstOrNull { tok ->
                    tok.lowercase() !in ignored &&
                        !normalized.contains("http://$tok", true) &&
                        !normalized.contains("https://$tok", true) &&
                        !normalized.contains("/$tok", true) &&
                        (tok.any { it.isDigit() } || tok == tok.uppercase())
                }
                ?.let { return it.uppercase() }
        }
        return null
    }

    private fun extractDiscountValue(normalized: String): String? {
        val percent = Regex("(\\d{1,2})\\s*(?:%|٪|درصد)").find(normalized)
        if (percent != null) {
            return "${percent.groupValues[1]}٪ تخفیف"
        }
        val toman = Regex("(\\d{1,3}(?:[,٬]\\d{3})*|\\d+)\\s*(هزار\\s*تومان|تومان|ریال)").find(normalized)
        if (toman != null) {
            return "${toman.groupValues[1]} ${toman.groupValues[2]}"
        }
        return null
    }

    private fun extractExpiry(original: String): String? {
        val patterns = listOf(
            Regex("(تا\\s+پایان\\s+[^،.\\n]{2,22})"),
            Regex("(تا\\s+تاریخ\\s+[^،.\\n]{2,20})"),
            Regex("(تا\\s+امشب|تا\\s+فردا|فقط\\s+امروز|تا\\s+\\d+\\s+ساعت)"),
            Regex("(اعتبار\\s*[:：]?\\s*[^،.\\n]{2,22})")
        )
        for (regex in patterns) {
            regex.find(original)?.groupValues?.getOrNull(1)?.let { return it.trim() }
        }
        return null
    }

    private fun detectBank(combinedLower: String): String? {
        for ((needle, label) in KNOWN_BANKS) {
            if (combinedLower.contains(needle)) {
                return label
            }
        }
        return null
    }

    private fun detectBrand(combinedLower: String): String? {
        for ((needle, label) in KNOWN_BRANDS) {
            if (combinedLower.contains(needle)) {
                return label
            }
        }
        return null
    }

    private fun detectTransactionType(lower: String, normalized: String): TransactionType {
        val withdrawalSignals = listOf("برداشت", "خرید", "پرداخت", "انتقال از", "کسر", "withdraw", "debit")
        val depositSignals = listOf("واریز", "افزایش", "دریافت", "برگشت وجه", "deposit", "credit")

        val hasDeposit = depositSignals.any { lower.contains(it) }
        val hasWithdrawal = withdrawalSignals.any { lower.contains(it) }
        val hasPlusAmount = Regex("(?m)^\\+\\s*[0-9]{1,3}(?:[,٬][0-9]{3})+").containsMatchIn(normalized)
        val hasMinusAmount = Regex("(?m)^-\\s*[0-9]{1,3}(?:[,٬][0-9]{3})+").containsMatchIn(normalized)

        return when {
            lower.contains("واریز") || hasPlusAmount -> TransactionType.DEPOSIT
            lower.contains("برداشت") || lower.contains("خرید") || lower.contains("پرداخت") || hasMinusAmount -> TransactionType.WITHDRAWAL
            hasDeposit && !hasWithdrawal -> TransactionType.DEPOSIT
            hasWithdrawal -> TransactionType.WITHDRAWAL
            else -> TransactionType.INFO
        }
    }

    private fun extractAmountAndCurrency(normalized: String): Pair<Long?, String?> {
        val currency = when {
            normalized.contains("تومان") -> "تومان"
            normalized.contains("ریال") || normalized.contains("ريال") -> "ریال"
            else -> "ریال"
        }

        val labeled = Regex("(?:مبلغ|برداشت|واریز|خرید|انتقال|پرداخت)\\s*[:：\\-+\\s]*([0-9][0-9,٬.]{2,16})")
        val signedLine = Regex("(?m)^[+-]\\s*([0-9]{1,3}(?:[,٬][0-9]{3})+)")
        val match = labeled.find(normalized)
            ?: signedLine.find(normalized)
            ?: Regex("([0-9]{1,3}(?:[,٬][0-9]{3})+)\\s*(?:ریال|ريال|تومان)?").find(normalized)

        val raw = match?.groupValues?.getOrNull(1)?.replace(",", "")?.replace("٬", "")?.replace(".", "")
        val amount = raw?.toLongOrNull()
        return amount to if (amount != null) currency else null
    }

    private fun extractBalance(normalized: String): String? {
        val regex = Regex("(?:مانده|موجودی)\\s*[:：]?\\s*([0-9][0-9,٬]{2,18})\\s*(ریال|ريال|تومان)?")
        val match = regex.find(normalized) ?: return null
        val number = match.groupValues[1]
        val unit = match.groupValues[2].ifBlank {
            if (normalized.contains("تومان")) "تومان" else "ریال"
        }
        return "$number $unit"
    }

    private fun extractCardLast4(normalized: String): String? {
        val star = Regex("\\*{2,}(\\d{4})").find(normalized)
        if (star != null) return star.groupValues[1]
        val labeled = Regex("(?:کارت|حساب)\\s*[:：]?\\s*\\d*[-*]*(\\d{4})").find(normalized)
        return labeled?.groupValues?.getOrNull(1)
    }

    private fun extractTrackingCode(normalized: String): String? {
        val labeled = Regex(
            "(?:کد\\s*تحویل|کد\\s*رهگیری|کد\\s*پیگیری|بارکد|شماره\\s*سفارش|tracking)\\s*[:：#\\-]?\\s*([A-Za-z0-9\\-]{4,26})",
            RegexOption.IGNORE_CASE
        )
        return labeled.find(normalized)?.groupValues?.getOrNull(1)
    }

    private fun detectOrderStatus(lower: String): String {
        return when {
            lower.contains("تحویل شد") || lower.contains("تحویل گردید") || lower.contains("تحویل داده شد") -> "تحویل شده"
            lower.contains("کد تحویل") || lower.contains("مامور") || lower.contains("پیک") || lower.contains("سفیر") -> "آماده تحویل"
            lower.contains("ارسال شد") || lower.contains("در حال ارسال") || lower.contains("پست") -> "در مسیر ارسال"
            lower.contains("ثبت شد") || lower.contains("تایید شد") -> "ثبت شده"
            else -> "در حال پیگیری"
        }
    }

    private fun isPersonalMobileNumber(address: String): Boolean {
        val clean = normalizeDigits(address).replace(" ", "").replace("-", "")
        return clean.matches(Regex("^(\\+98|0098|0)9\\d{9}$"))
    }

    private fun isAutomatedSender(address: String): Boolean {
        val clean = normalizeDigits(address).replace(" ", "").replace("+", "")
        return (clean.startsWith("98") && clean.length > 10 && !clean.startsWith("989")) ||
            clean.startsWith("1000") || clean.startsWith("2000") ||
            clean.startsWith("3000") || clean.startsWith("5000") ||
            clean.startsWith("9000") || clean.startsWith("999") ||
            clean.startsWith("981000") || clean.startsWith("982000") ||
            clean.startsWith("983000") || clean.startsWith("985000") ||
            clean.startsWith("989000") || clean.any { it.isLetter() }
    }

    private fun cleanSenderName(senderName: String, senderAddress: String): String {
        return senderName.ifBlank { senderAddress }.ifBlank { "ناشناس" }
    }
}
