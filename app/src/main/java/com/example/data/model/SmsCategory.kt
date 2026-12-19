package com.example.data.model

enum class SmsCategory(
    val labelFa: String,
    val shortLabelFa: String,
    val labelPersian: String,
    val shortLabelPersian: String
) {
    DISCOUNT("Discount Codes", "Coupons", "کدهای تخفیف", "تخفیف"),
    BANKING("Banking", "Banking", "بانکی", "بانکی"),
    OTP("OTP Codes", "OTP", "کدهای تایید", "کد تایید"),
    ORDER("Orders & Delivery", "Orders", "سفارش و مرسوله", "سفارش"),
    PERSONAL("Personal", "Personal", "شخصی", "شخصی"),
    SPAM("Promotions & Spam", "Spam", "تبلیغات و هرزنامه", "هرزنامه");

    fun displayLabel(isRtl: Boolean): String = if (isRtl) labelPersian else labelFa
    fun displayShortLabel(isRtl: Boolean): String = if (isRtl) shortLabelPersian else shortLabelFa

    companion object {
        fun fromString(value: String?): SmsCategory {
            return entries.firstOrNull { it.name.equals(value?.trim(), ignoreCase = true) }
                ?: PERSONAL
        }
    }
}

enum class ClassificationSource {
    LOCAL,
    GEMINI,
    MANUAL;

    companion object {
        fun fromString(value: String?): ClassificationSource {
            return entries.firstOrNull { it.name.equals(value?.trim(), ignoreCase = true) }
                ?: LOCAL
        }
    }
}

enum class TransactionType(val labelFa: String, val labelPersian: String) {
    DEPOSIT("Deposit", "واریز"),
    WITHDRAWAL("Withdrawal", "برداشت"),
    INFO("Notice", "اطلاع‌رسانی");

    fun displayLabel(isRtl: Boolean): String = if (isRtl) labelPersian else labelFa

    companion object {
        fun fromString(value: String?): TransactionType {
            return entries.firstOrNull { it.name.equals(value?.trim(), ignoreCase = true) }
                ?: INFO
        }
    }
}
