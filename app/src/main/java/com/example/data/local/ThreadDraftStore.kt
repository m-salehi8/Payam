package com.example.data.local

import android.content.Context
import com.example.sms.SmsAddressUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Lightweight, thread-safe local store for auto-saved conversation drafts
 * and per-thread preferred SIM subscription IDs.
 */
class ThreadDraftStore(context: Context) {

    companion object {
        private const val PREFS_DRAFTS = "payamyar_thread_drafts"
        private const val PREFS_THREAD_SIM = "payamyar_thread_sim_prefs"
    }

    private val draftPrefs = context.applicationContext
        .getSharedPreferences(PREFS_DRAFTS, Context.MODE_PRIVATE)
    private val simPrefs = context.applicationContext
        .getSharedPreferences(PREFS_THREAD_SIM, Context.MODE_PRIVATE)

    private val _drafts = MutableStateFlow(loadAllDrafts())
    val drafts: StateFlow<Map<String, String>> = _drafts.asStateFlow()

    private fun canonicalKey(senderAddress: String): String {
        return SmsAddressUtils.canonicalThreadKey(senderAddress).ifBlank { senderAddress.trim() }
    }

    private fun loadAllDrafts(): Map<String, String> {
        val result = LinkedHashMap<String, String>()
        for ((k, v) in draftPrefs.all) {
            val text = (v as? String)?.takeIf { it.isNotBlank() } ?: continue
            result[k] = text
        }
        return result
    }

    fun getDraft(senderAddress: String): String {
        val key = canonicalKey(senderAddress)
        if (key.isEmpty()) return ""
        return _drafts.value[key].orEmpty()
    }

    fun saveDraft(senderAddress: String, text: String) {
        val key = canonicalKey(senderAddress)
        if (key.isEmpty()) return
        val current = _drafts.value
        if (text.isBlank()) {
            if (key in current) {
                _drafts.value = current - key
                draftPrefs.edit().remove(key).apply()
            }
        } else {
            if (current[key] != text) {
                _drafts.value = current + (key to text)
                draftPrefs.edit().putString(key, text).apply()
            }
        }
    }

    fun clearDraft(senderAddress: String) {
        saveDraft(senderAddress, "")
    }

    fun getPreferredSimId(senderAddress: String): Int? {
        val key = canonicalKey(senderAddress)
        if (key.isEmpty() || !simPrefs.contains(key)) return null
        val stored = simPrefs.getInt(key, -1)
        return stored.takeIf { it >= 0 }
    }

    fun setPreferredSimId(senderAddress: String, subscriptionId: Int) {
        val key = canonicalKey(senderAddress)
        if (key.isEmpty() || subscriptionId < 0) return
        simPrefs.edit().putInt(key, subscriptionId).apply()
    }
}
