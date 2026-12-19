package com.example

import com.example.data.model.SmsCategory
import com.example.data.model.TransactionType
import com.example.data.parser.LocalPersianSmsParser
import org.junit.Assert.assertEquals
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
}
