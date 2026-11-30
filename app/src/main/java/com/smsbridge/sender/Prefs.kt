package com.smsbridge.sender

import android.content.Context

const val SERVER = "https://smsbridge.pva58912.workers.dev"

object Prefs {
    private fun p(c: Context) = c.getSharedPreferences("sender", Context.MODE_PRIVATE)
    fun token(c: Context): String? = p(c).getString("token", null)
    fun name(c: Context): String = p(c).getString("name", "") ?: ""
    fun isPaired(c: Context): Boolean = !token(c).isNullOrBlank()
    fun savePairing(c: Context, token: String, name: String) {
        p(c).edit().putString("token", token).putString("name", name).apply()
    }
    fun clear(c: Context) { p(c).edit().remove("token").remove("name").apply() }

    // قائمة انتظار الرسائل التي لم تُرسل بعد، كنص JSON
    fun queue(c: Context): String = p(c).getString("queue", "[]") ?: "[]"
    fun saveQueue(c: Context, json: String) { p(c).edit().putString("queue", json).apply() }
}
