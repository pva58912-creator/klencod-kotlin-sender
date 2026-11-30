package com.smsbridge.sender

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import org.json.JSONObject

class PairActivity : AppCompatActivity() {
    private val PERM_CODE = 101
    private lateinit var code: EditText
    private lateinit var err: TextView
    private lateinit var loading: ProgressBar
    private lateinit var btn: Button

    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        if (Prefs.isPaired(this)) {
            startActivity(Intent(this, StatusActivity::class.java)); finish(); return
        }
        setContentView(R.layout.activity_pair)
        code = findViewById(R.id.code)
        err = findViewById(R.id.err)
        loading = findViewById(R.id.loading)
        btn = findViewById(R.id.pairBtn)
        btn.setOnClickListener { onPairClicked() }
    }

    private fun onPairClicked() {
        err.text = ""
        val c = code.text.toString().trim().uppercase()
        if (c.length < 4) { err.text = "أدخل رمز الربط الظاهر في لوحة الأدمن"; return }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECEIVE_SMS) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECEIVE_SMS), PERM_CODE)
            return
        }
        doPair(c)
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, results: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, results)
        if (requestCode == PERM_CODE) {
            if (results.isNotEmpty() && results[0] == PackageManager.PERMISSION_GRANTED) {
                doPair(code.text.toString().trim().uppercase())
            } else {
                err.text = "إذن الرسائل مطلوب حتى يستقبل التطبيق الرسائل القادمة"
            }
        }
    }

    private fun doPair(c: String) {
        loading.visibility = View.VISIBLE
        btn.isEnabled = false
        err.text = ""
        Thread {
            try {
                val res = JSONObject(Net.call("/api/pair", JSONObject().put("code", c)))
                Prefs.savePairing(this, res.getString("token"), res.optString("name", ""))
                Sync.ensurePeriodic(this)
                runOnUiThread {
                    startActivity(Intent(this, StatusActivity::class.java)); finish()
                }
            } catch (e: ApiError) {
                runOnUiThread { loading.visibility = View.GONE; btn.isEnabled = true; err.text = e.message }
            } catch (e: Exception) {
                runOnUiThread { loading.visibility = View.GONE; btn.isEnabled = true; err.text = "تعذر الوصول إلى الخادم" }
            }
        }.start()
    }
}
