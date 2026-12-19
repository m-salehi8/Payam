package com.example.data.model

enum class SmsCategory(val labelFa: String, val shortLabelFa: String) {
    DISCOUNT("Discount Codes", "Coupons"),
    BANKING("Banking", "Banking"),
    OTP("OTP Codes", "OTP"),
    ORDER("Orders & Delivery", "Orders"),
    PERSONAL("Personal", "Personal"),
    SPAM("Promotions & Spam", "Spam");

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

enum class TransactionType(val labelFa: String) {
    DEPOSIT("Deposit"),
    WITHDRAWAL("Withdrawal"),
    INFO("Notice");

    companion object {
        fun fromString(value: String?): TransactionType {
            return entries.firstOrNull { it.name.equals(value?.trim(), ignoreCase = true) }
                ?: INFO
        }
    }
}
