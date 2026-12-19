package com.example.ai

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import com.example.data.local.ClassifiedSmsEntity
import com.example.data.model.ClassificationSource
import com.example.data.model.SmsCategory
import com.example.data.model.TransactionType
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.io.IOException

private const val TAG = "GeminiSmsClassifier"
private const val PRIMARY_TIMEOUT_MS = 10_000L
private const val FALLBACK_TIMEOUT_MS = 12_000L
private const val TOTAL_BATCH_TIMEOUT_MS = 24_000L
private const val MAX_BODY_CHARS_FOR_AI = 600

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class GeminiSmsClassifier {

    private val smsItemSchema = Schema.obj(
        properties = mapOf(
            "id" to Schema.string(description = "Exact SMS id from the input list"),
            "category" to Schema.enumeration(
                values = listOf("DISCOUNT", "BANKING", "OTP", "ORDER", "PERSONAL", "SPAM"),
                description = "Primary category of the SMS"
            ),
            "promoCode" to Schema.string(description = "Exact copyable discount/voucher code if DISCOUNT", nullable = true),
            "brandName" to Schema.string(description = "Store, brand, or app name in Persian if recognizable", nullable = true),
            "discountValue" to Schema.string(description = "Discount percentage or amount, e.g. 30% or 50 هزار تومان", nullable = true),
            "expiryText" to Schema.string(description = "Short expiry hint in Persian, e.g. تا امشب", nullable = true),
            "bankName" to Schema.string(description = "Bank name in Persian if BANKING", nullable = true),
            "transactionType" to Schema.enumeration(
                values = listOf("DEPOSIT", "WITHDRAWAL", "INFO"),
                description = "Banking transaction direction",
                nullable = true
            ),
            "amount" to Schema.integer(description = "Numeric transaction amount without commas if BANKING", nullable = true),
            "currencyLabel" to Schema.string(description = "تومان or ریال", nullable = true),
            "balanceText" to Schema.string(description = "Remaining balance string with currency if present", nullable = true),
            "cardLast4" to Schema.string(description = "Last 4 digits of card or account if present", nullable = true),
            "otpCode" to Schema.string(description = "Exact verification/OTP code digits if OTP", nullable = true),
            "serviceName" to Schema.string(description = "Service or app requesting OTP", nullable = true),
            "trackingCode" to Schema.string(description = "Delivery/tracking/handover code if ORDER", nullable = true),
            "orderStatus" to Schema.string(description = "Short Persian order status like آماده تحویل or ارسال شد", nullable = true),
            "courierName" to Schema.string(description = "Courier or store delivering order", nullable = true),
            "aiSummary" to Schema.string(description = "Concise 4-8 word Persian summary of the SMS", nullable = true)
        ),
        optionalProperties = listOf(
            "promoCode", "brandName", "discountValue", "expiryText",
            "bankName", "transactionType", "amount", "currencyLabel",
            "balanceText", "cardLast4", "otpCode", "serviceName",
            "trackingCode", "orderStatus", "courierName", "aiSummary"
        )
    )

    private val batchResponseSchema = Schema.obj(
        properties = mapOf(
            "results" to Schema.array(
                items = smsItemSchema,
                description = "Classified results for each input SMS"
            )
        )
    )

    private val systemPrompt = content {
        text(
            """
            You are an expert Persian and English SMS classifier and structured data extractor for Iranian mobile users.
            Classify each SMS into exactly one category:
            - DISCOUNT: Promotional messages containing a usable discount code, coupon, voucher, or specific discount offer. Extract exact promoCode cleanly without quotes.
            - BANKING: Bank transaction alerts, deposits (واریز -> DEPOSIT), withdrawals/purchases (برداشت/خرید -> WITHDRAWAL), balance or card notifications (INFO). Extract numeric amount accurately.
            - OTP: One-time passwords, verification codes, login codes, dynamic bank passwords (رمز پویا). Extract exact otpCode digits.
            - ORDER: E-commerce orders, couriers, postal packages, SnappBox, Tipax, Digikala delivery/tracking codes. Extract trackingCode and short Persian orderStatus.
            - PERSONAL: Human-to-human personal chats or normal non-automated messages.
            - SPAM: Generic bulk advertisements, contests, or commercial broadcasts with no usable discount code.
            Return strict JSON matching the schema. Always keep Persian summaries concise and natural.
            """.trimIndent()
        )
    }

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = batchResponseSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW),
            systemInstruction = systemPrompt
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemPrompt
        )
    }

    fun isNetworkAvailable(context: Context): Boolean {
        return runCatching {
            val cm = context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return false
            val activeNetwork = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(activeNetwork) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        }.getOrDefault(false)
    }

    private fun isFirebaseReady(context: Context?): Boolean {
        return runCatching {
            if (context != null) {
                FirebaseApp.getApps(context.applicationContext).isNotEmpty()
            } else {
                FirebaseApp.getInstance()
                true
            }
        }.getOrDefault(false)
    }

    private fun isTransientAiFailure(e: Throwable): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException || e is IOException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    /**
     * Offline-first, fail-safe wrapper around [classifyBatch].
     * Always returns the input [messages] (already classified by LocalPersianSmsParser) unchanged
     * whenever the device is offline, Firebase/AppCheck is unavailable, or a timeout/API failure occurs.
     * Never crashes, freezes, or blocks SMS delivery or UI rendering.
     */
    suspend fun classifyBatchSafe(
        context: Context?,
        messages: List<ClassifiedSmsEntity>
    ): List<ClassifiedSmsEntity> {
        if (messages.isEmpty()) return emptyList()
        if (context != null && !isNetworkAvailable(context)) {
            Log.d(TAG, "Device offline or network unvalidated; keeping local parser classification.")
            return messages
        }
        if (!isFirebaseReady(context)) {
            Log.w(TAG, "FirebaseApp unavailable; keeping local parser classification.")
            return messages
        }
        return try {
            withTimeout(TOTAL_BATCH_TIMEOUT_MS) {
                val refined = classifyBatch(messages)
                if (refined.isEmpty()) {
                    messages
                } else {
                    val refinedById = refined.associateBy { it.id }
                    messages.map { refinedById[it.id] ?: it }
                }
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Gemini batch classification timed out; keeping local parser results.")
            messages
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            Log.e(TAG, "Gemini batch classification failed safely; keeping local parser results", t)
            messages
        }
    }

    suspend fun classifyBatch(messages: List<ClassifiedSmsEntity>): List<ClassifiedSmsEntity> =
        withContext(Dispatchers.IO) {
            if (messages.isEmpty()) return@withContext emptyList()

            val promptBuilder = StringBuilder("Classify and extract structured data for these SMS messages:\n")
            messages.forEach { msg ->
                promptBuilder.append("---\n")
                promptBuilder.append("id: ").append(msg.id).append("\n")
                promptBuilder.append("sender: ").append(msg.senderName.ifBlank { msg.senderAddress }).append("\n")
                promptBuilder.append("body: ").append(msg.body.replace("\n", " ").take(MAX_BODY_CHARS_FOR_AI)).append("\n")
            }

            val jsonString = runWithFallback { model ->
                val buffer = StringBuilder()
                model.generateContentStream(promptBuilder.toString()).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                    }
                }
                buffer.toString()
            }

            if (jsonString.isBlank()) {
                Log.w(TAG, "Empty AI response; returning empty refinement list.")
                return@withContext emptyList()
            }

            val root = runCatching { JSONObject(jsonString) }.getOrElse { e ->
                Log.w(TAG, "Invalid JSON returned from AI", e)
                return@withContext emptyList()
            }
            val resultsArray = root.optJSONArray("results") ?: return@withContext emptyList()
            val byId = messages.associateBy { it.id.toString() }
            val updated = mutableListOf<ClassifiedSmsEntity>()

            for (i in 0 until resultsArray.length()) {
                val item = resultsArray.optJSONObject(i) ?: continue
                val idStr = item.optString("id")
                val original = byId[idStr] ?: continue

                runCatching {
                    val category = SmsCategory.fromString(item.optString("category"))
                    val txType = item.optNullableString("transactionType")?.let { TransactionType.fromString(it).name }
                    val parsedAmount = if (item.has("amount") && !item.isNull("amount")) {
                        item.optLong("amount").takeIf { it > 0L } ?: original.amount
                    } else {
                        original.amount
                    }

                    updated.add(
                        original.copy(
                            category = category.name,
                            classificationSource = ClassificationSource.GEMINI.name,
                            confidence = 0.98f,
                            promoCode = item.optNullableString("promoCode") ?: original.promoCode,
                            brandName = item.optNullableString("brandName") ?: original.brandName,
                            discountValue = item.optNullableString("discountValue") ?: original.discountValue,
                            expiryText = item.optNullableString("expiryText") ?: original.expiryText,
                            bankName = item.optNullableString("bankName") ?: original.bankName,
                            transactionType = txType ?: original.transactionType,
                            amount = parsedAmount,
                            currencyLabel = item.optNullableString("currencyLabel") ?: original.currencyLabel,
                            balanceText = item.optNullableString("balanceText") ?: original.balanceText,
                            cardLast4 = item.optNullableString("cardLast4") ?: original.cardLast4,
                            otpCode = item.optNullableString("otpCode") ?: original.otpCode,
                            serviceName = item.optNullableString("serviceName") ?: original.serviceName,
                            trackingCode = item.optNullableString("trackingCode") ?: original.trackingCode,
                            orderStatus = item.optNullableString("orderStatus") ?: original.orderStatus,
                            courierName = item.optNullableString("courierName") ?: original.courierName,
                            aiSummary = item.optNullableString("aiSummary") ?: original.aiSummary
                        )
                    )
                }.onFailure { err ->
                    Log.w(TAG, "Skipping malformed AI result item for sms id=$idStr", err)
                }
            }
            updated
        }

    private fun JSONObject.optNullableString(key: String): String? {
        if (!has(key) || isNull(key)) return null
        val value = optString(key).trim()
        return value.takeIf { it.isNotEmpty() && !it.equals("null", ignoreCase = true) }
    }
}
