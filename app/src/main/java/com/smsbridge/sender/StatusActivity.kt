package com.smsbridge.sender

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class StatusActivity : AppCompatActivity() {
    private lateinit var queueText: TextView
    private lateinit var statusText: TextView
    private lateinit var statusDot: android.view.View

    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        if (!Prefs.isPaired(this)) {
            startActivity(Intent(this, PairActivity::class.java)); finish(); return
        }
        setContentView(R.layout.activity_status)
        findViewById<TextView>(R.id.deviceName).text = "باسم: ${Prefs.name(this)}"
        queueText = findViewById(R.id.queueText)
        statusText = findViewById(R.id.statusText)
        statusDot = findViewById(R.id.statusDot)
        findViewById<android.widget.Button>(R.id.unpairBtn).setOnClickListener { confirmUnpair() }
        Sync.ensurePeriodic(this)
    }

    override fun onResume() {
        super.onResume()
        sync()
    }

    private fun sync() {
        updateQueueText()
        Thread {
            val token = Prefs.token(this)
            val ok = token != null && try { Net.call("/api/ping", bearer = token); true } catch (e: Exception) { false }
            Uploader.flush(this)
            runOnUiThread { updateQueueText(); updateStatus(ok) }
        }.start()
    }

    private fun updateStatus(online: Boolean) {
        if (online) {
            statusDot.setBackgroundResource(R.drawable.bg_dot)
            statusText.text = "متصل"
        } else {
            statusDot.setBackgroundResource(R.drawable.bg_dot_offline)
            statusText.text = "غير متصل بالإنترنت"
        }
    }

    private fun updateQueueText() {
        val n = Uploader.pendingCount(this)
        queueText.text = if (n == 0) "كل الرسائل أُرسلت" else "بانتظار الإرسال: $n"
    }

    private fun confirmUnpair() {
        AlertDialog.Builder(this)
            .setTitle("إلغاء الربط")
            .setMessage("سيتوقف التطبيق عن إرسال الرسائل حتى تربطه من جديد برمز آخر. متابعة؟")
            .setPositiveButton("إلغاء الربط") { _, _ ->
                Prefs.clear(this)
                startActivity(Intent(this, PairActivity::class.java)); finish()
            }
            .setNegativeButton("تراجع", null).show()
    }
}
