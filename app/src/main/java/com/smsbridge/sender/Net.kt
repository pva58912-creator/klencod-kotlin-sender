package com.smsbridge.sender

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class ApiError(val code: Int, message: String) : Exception(message)

object Net {
    /** ينفَّذ خارج الخيط الرئيسي دائماً. يرمي IOException عند انقطاع الشبكة، وApiError عند رفض الخادم. */
    fun call(path: String, body: JSONObject? = null, bearer: String? = null, method: String? = null): String {
        val conn = URL(SERVER + path).openConnection() as HttpURLConnection
        try {
            conn.requestMethod = method ?: if (body != null) "POST" else "GET"
            conn.connectTimeout = 15000
            conn.readTimeout = 20000
            if (bearer != null) conn.setRequestProperty("Authorization", "Bearer $bearer")
            if (body != null) {
                conn.doOutput = true
                conn.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.readText() ?: ""
            if (code !in 200..299) {
                val msg = try { JSONObject(text).optString("error", "خطأ") } catch (e: Exception) { "خطأ" }
                throw ApiError(code, msg)
            }
            return text
        } finally {
            conn.disconnect()
        }
    }
}
