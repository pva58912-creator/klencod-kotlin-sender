package com.smsbridge.sender

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony

class SmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        if (!Prefs.isPaired(context)) return

        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent) ?: return
        if (messages.isEmpty()) return

        val sender = messages[0].originatingAddress ?: "unknown"
        val body = messages.joinToString("") { it.messageBody ?: "" }
        val receivedAt = messages[0].timestampMillis.takeIf { it > 0 } ?: System.currentTimeMillis()
        Uploader.enqueue(context, sender, body, receivedAt)

        // محاولة فورية إن توفرت الشبكة الآن...
        val pending = goAsync()
        Thread {
            try { Uploader.flush(context) } finally { pending.finish() }
        }.start()
        // ...وضمان إضافي عبر WorkManager يتكفل بالإرسال حتى لو كان الجهاز بدون إنترنت الآن
        Sync.flushSoon(context)
    }
}
