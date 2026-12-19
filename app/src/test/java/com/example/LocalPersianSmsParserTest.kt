package com.example

import com.example.data.model.SmsCategory
import com.example.data.model.TransactionType
import com.example.data.parser.LocalPersianSmsParser
import com.example.sms.SmsAddressUtils
import com.example.sms.SmsDeduplicator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalPersianSmsParserTest {

    @Test
    fun parsesDiscountPromoCodeAndValue() {
        val parsed = LocalPersianSmsParser.parse(
            id = 1L,
            senderAddress = "SnappFood",
            senderName = "SnappFood",
            body = "مشتری عزیز، ۴۰٪ تخفیف ویژه سفارش بعدی تا امشب! کد تخفیف: FOOD40N",
            timestamp = 1_700_000_000_000L
        )
        assertEquals(SmsCategory.DISCOUNT, parsed.categoryEnum)
        assertEquals("FOOD40N", parsed.promoCode)
        assertEquals("اسنپ‌فود", parsed.brandName)
        assertEquals("40٪ تخفیف", parsed.discountValue)
        assertEquals("تا امشب", parsed.expiryText)
    }

    @Test
    fun parsesBankWithdrawalAmountBalanceAndCard() {
        val parsed = LocalPersianSmsParser.parse(
            id = 2L,
            senderAddress = "BluBank",
            senderName = "BluBank",
            body = "بلوبانک\nبرداشت از حساب: 485,000 تومان\nکارت: ****7291\nمانده: 12,450,000 تومان",
            timestamp = 1_700_000_000_000L
        )
        assertEquals(SmsCategory.BANKING, parsed.categoryEnum)
        assertEquals("بلوبانک", parsed.bankName)
        assertEquals(TransactionType.WITHDRAWAL, parsed.transactionTypeEnum)
        assertEquals(485000L, parsed.amount)
        assertEquals("تومان", parsed.currencyLabel)
        assertEquals("7291", parsed.cardLast4)
        assertEquals("12,450,000 تومان", parsed.balanceText)
    }

    @Test
    fun parsesOtpCode() {
        val parsed = LocalPersianSmsParser.parse(
            id = 3L,
            senderAddress = "Digikala",
            senderName = "Digikala",
            body = "دیجی‌کالا: کد تایید ورود شما ۶۴۹۲۸۱ می‌باشد.",
            timestamp = 1_700_000_000_000L
        )
        assertEquals(SmsCategory.OTP, parsed.categoryEnum)
        assertEquals("649281", parsed.otpCode)
        assertEquals("دیجی‌کالا", parsed.serviceName)
    }

    @Test
    fun parsesOrderTrackingCode() {
        val parsed = LocalPersianSmsParser.parse(
            id = 4L,
            senderAddress = "Tipax",
            senderName = "Tipax",
            body = "مرسوله شما تحویل مامور پخش تیپاکس شد. کد تحویل: TPX-84920",
            timestamp = 1_700_000_000_000L
        )
        assertEquals(SmsCategory.ORDER, parsed.categoryEnum)
        assertEquals("TPX-84920", parsed.trackingCode)
        assertEquals("تیپاکس", parsed.courierName)
        assertEquals("آماده تحویل", parsed.orderStatus)
    }

    @Test
    fun normalizesArabicYehAndKafInPersianSms() {
        val parsed = LocalPersianSmsParser.parse(
            id = 5L,
            senderAddress = "Digikala",
            senderName = "Digikala",
            body = "ديجي‌كالا: كد تاييد ورود شما ١٢٣٤٥٦ است.",
            timestamp = 1_700_000_000_000L
        )
        assertEquals(SmsCategory.OTP, parsed.categoryEnum)
        assertEquals("123456", parsed.otpCode)
    }

    @Test
    fun canonicalizesIranianPhoneAddressVariantsConsistently() {
        val k1 = SmsAddressUtils.canonicalThreadKey("+989121234567")
        val k2 = SmsAddressUtils.canonicalThreadKey("00989121234567")
        val k3 = SmsAddressUtils.canonicalThreadKey("0912-123-4567")
        val k4 = SmsAddressUtils.canonicalThreadKey("۰۹۱۲۱۲۳۴۵۶۷")
        assertEquals("09121234567", k1)
        assertEquals(k1, k2)
        assertEquals(k1, k3)
        assertEquals(k1, k4)
        assertEquals("SnappFood", SmsAddressUtils.canonicalThreadKey(" SnappFood "))
        val variants = SmsAddressUtils.addressVariants("+989121234567")
        assertTrue(variants.contains("09121234567"))
        assertTrue(variants.contains("+989121234567"))
        assertTrue(variants.contains("00989121234567"))
    }

    @Test
    fun deduplicatorBlocksDuplicateWithinWindowAndAllowsLaterOrDistinctMessages() {
        val baseTime = 2_000_000_000L
        assertTrue(SmsDeduplicator.tryAcquire("+989121112233", "سلام دنیا", baseTime))
        assertFalse(SmsDeduplicator.tryAcquire("09121112233", "سلام دنیا", baseTime + 2_000L))
        assertTrue(SmsDeduplicator.tryAcquire("09121112233", "پیام دوم", baseTime + 2_500L))
        assertTrue(SmsDeduplicator.tryAcquire("09121112233", "سلام دنیا", baseTime + 20_000L))
    }

    @Test
    fun extractsCleanAvatarInitialsAndSkipsPhoneNumbers() {
        assertEquals("ع ر", com.example.ui.util.PersianFormatters.extractAvatarInitials("علی رضایی"))
        assertEquals("SA", com.example.ui.util.PersianFormatters.extractAvatarInitials("Sara Ahmadi"))
        assertEquals("S", com.example.ui.util.PersianFormatters.extractAvatarInitials("SnappFood"))
        assertEquals("", com.example.ui.util.PersianFormatters.extractAvatarInitials("+989121234567"))
        assertEquals("", com.example.ui.util.PersianFormatters.extractAvatarInitials("09121234567"))
    }

    @Test
    fun highlightsNormalizedPersianAndDigitSearchMatches() {
        val annotated = com.example.ui.util.PersianFormatters.buildHighlightedText(
            text = "کد تایید دیجی‌کالا ۴۸۵۰ است",
            query = "ديجي 4850".substringAfter(" "),
            highlightBg = androidx.compose.ui.graphics.Color.Blue,
            highlightColor = androidx.compose.ui.graphics.Color.White
        )
        assertEquals(1, annotated.spanStyles.size)
        assertEquals("۴۸۵۰", annotated.text.substring(annotated.spanStyles[0].start, annotated.spanStyles[0].end))
    }
}
