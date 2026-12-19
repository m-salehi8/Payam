package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.ClassificationSource
import com.example.data.model.SmsCategory
import com.example.data.model.TransactionType

@Entity(tableName = "classified_sms")
data class ClassifiedSmsEntity(
    @PrimaryKey val id: Long,
    val senderAddress: String,
    val senderName: String,
    val body: String,
    val timestamp: Long,
    val category: String,
    val classificationSource: String = ClassificationSource.LOCAL.name,
    val confidence: Float = 0.6f,
    val isOutgoing: Boolean = false,
    val isRead: Boolean = true,
    // Discount fields
    val promoCode: String? = null,
    val brandName: String? = null,
    val discountValue: String? = null,
    val expiryText: String? = null,
    val isCouponUsed: Boolean = false,
    // Banking fields
    val bankName: String? = null,
    val transactionType: String? = null,
    val amount: Long? = null,
    val currencyLabel: String? = null,
    val balanceText: String? = null,
    val cardLast4: String? = null,
    // OTP fields
    val otpCode: String? = null,
    val serviceName: String? = null,
    // Order fields
    val trackingCode: String? = null,
    val orderStatus: String? = null,
    val courierName: String? = null,
    // General metadata
    val aiSummary: String? = null,
    val isPinned: Boolean = false
) {
    val categoryEnum: SmsCategory
        get() = SmsCategory.fromString(category)

    val sourceEnum: ClassificationSource
        get() = ClassificationSource.fromString(classificationSource)

    val transactionTypeEnum: TransactionType
        get() = TransactionType.fromString(transactionType)
}
