package com.example.sms

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.telephony.SubscriptionManager
import android.telephony.TelephonyManager
import android.util.Log
import androidx.compose.runtime.Immutable
import androidx.core.content.ContextCompat

private const val TAG = "SimCardManager"

@Immutable
data class SimSlotInfo(
    val subscriptionId: Int,
    val slotIndex: Int,
    val displayName: String,
    val carrierName: String,
    val iconTint: Int,
    val isDefaultSms: Boolean
) {
    val slotNumber: Int get() = slotIndex + 1

    fun compactLabel(isRtl: Boolean): String {
        val label = displayName.ifBlank { carrierName }
        return if (label.isNotBlank()) {
            if (isRtl) "سیم $slotNumber • $label" else "SIM $slotNumber • $label"
        } else {
            if (isRtl) "سیم‌کارت $slotNumber" else "SIM $slotNumber"
        }
    }
}

class SimCardManager(context: Context) {

    private val appContext = context.applicationContext

    fun hasPhoneStatePermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.READ_PHONE_STATE
        ) == PackageManager.PERMISSION_GRANTED
    }

    @Suppress("DEPRECATION")
    fun isMultiSimCapable(): Boolean {
        return runCatching {
            val tm = appContext.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
                ?: return false
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                tm.activeModemCount > 1
            } else {
                tm.phoneCount > 1
            }
        }.getOrDefault(false)
    }

    fun getDefaultSmsSubscriptionId(): Int {
        return runCatching {
            val sub = SubscriptionManager.getDefaultSmsSubscriptionId()
            if (sub != SubscriptionManager.INVALID_SUBSCRIPTION_ID && sub >= 0) {
                sub
            } else {
                val fallback = SubscriptionManager.getDefaultSubscriptionId()
                if (fallback != SubscriptionManager.INVALID_SUBSCRIPTION_ID && fallback >= 0) {
                    fallback
                } else {
                    SubscriptionManager.INVALID_SUBSCRIPTION_ID
                }
            }
        }.getOrDefault(SubscriptionManager.INVALID_SUBSCRIPTION_ID)
    }

    @SuppressLint("MissingPermission")
    fun getActiveSims(): List<SimSlotInfo> {
        if (!hasPhoneStatePermission()) return emptyList()
        return runCatching {
            val subManager = appContext.getSystemService(Context.TELEPHONY_SUBSCRIPTION_SERVICE)
                as? SubscriptionManager ?: return emptyList()
            val defaultSmsSubId = getDefaultSmsSubscriptionId()
            val list = subManager.activeSubscriptionInfoList.orEmpty()
            list.sortedBy { it.simSlotIndex }.map { info ->
                val rawDisplay = info.displayName?.toString()?.trim().orEmpty()
                val rawCarrier = info.carrierName?.toString()?.trim().orEmpty()
                SimSlotInfo(
                    subscriptionId = info.subscriptionId,
                    slotIndex = info.simSlotIndex.coerceAtLeast(0),
                    displayName = rawDisplay.ifBlank { rawCarrier },
                    carrierName = rawCarrier,
                    iconTint = info.iconTint,
                    isDefaultSms = info.subscriptionId == defaultSmsSubId
                )
            }
        }.onFailure { e ->
            Log.w(TAG, "Failed reading active SIM subscriptions", e)
        }.getOrDefault(emptyList())
    }
}
