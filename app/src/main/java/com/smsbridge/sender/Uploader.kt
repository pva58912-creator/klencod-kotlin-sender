package com.smsbridge.sender

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

const val QUEUE_MAX = 200

object Uploader {
    @Synchronized
    fun enqueue(c: Context, sender: String, body: String, receivedAt: Long) {
        val arr = JSONArray(Prefs.queue(c))
        val key = "$sender|$receivedAt|${body.hashCode()}"
        // تجنّب التكرار إن استُدعيت الدالة أكثر من مرة لنفس الرسالة
        for (i in 0 until arr.length()) if (arr.getJSONObject(i).optString("key") == key) return
        arr.put(JSONObject().put("key", key).put("sender", sender).put("body", body).put("receivedAt", receivedAt))
        // حافظ على حجم معقول للقائمة
        var trimmed = arr
        if (trimmed.length() > QUEUE_MAX) {
            val kept = JSONArray()
            for (i in (trimmed.length() - QUEUE_MAX) until trimmed.length()) kept.put(trimmed.getJSONObject(i))
            trimmed = kept
        }
        Prefs.saveQueue(c, trimmed.toString())
    }

    @Synchronized
    fun pendingCount(c: Context): Int = JSONArray(Prefs.queue(c)).length()

    /** يحاول إرسال كل الرسائل المحفوظة؛ يُشغَّل دوماً خارج الخيط الرئيسي. */
    @Synchronized
    fun flush(c: Context) {
        val token = Prefs.token(c) ?: return
        val arr = JSONArray(Prefs.queue(c))
        if (arr.length() == 0) return
        try {
            val body = JSONObject().put("messages", arr)
            Net.call("/api/sms/batch", body, token)
            // نجح الإرسال: أفرغ القائمة (الخادم يرفض المكرر أصلاً عبر dedup_key)
            Prefs.saveQueue(c, "[]")
        } catch (e: Exception) {
            // فشل الاتصال: تبقى الرسائل محفوظة وتُعاد المحاولة لاحقاً
        }
    }
}
