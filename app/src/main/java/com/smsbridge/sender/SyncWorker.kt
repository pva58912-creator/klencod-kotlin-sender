package com.smsbridge.sender

import android.content.Context
import androidx.work.*
import java.util.concurrent.TimeUnit

/** يرسل أي رسائل متراكمة ويحدّث "آخر ظهور" للجهاز في لوحة الأدمن. يعمل حتى لو كان التطبيق مغلقاً. */
class SyncWorker(context: Context, params: WorkerParameters) : Worker(context, params) {
    override fun doWork(): Result {
        val token = Prefs.token(applicationContext) ?: return Result.success()
        try { Net.call("/api/ping", bearer = token) } catch (e: Exception) { /* لا يهم فشل النبض وحده */ }
        Uploader.flush(applicationContext)
        return if (Uploader.pendingCount(applicationContext) > 0) Result.retry() else Result.success()
    }
}

object Sync {
    private const val PERIODIC_NAME = "sms-bridge-periodic-sync"

    private fun networkConstraint() = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .build()

    /** يُستدعى مرة واحدة بعد نجاح الربط، ويُعاد استدعاؤه بأمان من StatusActivity في كل مرة بلا ضرر. */
    fun ensurePeriodic(context: Context) {
        val request = PeriodicWorkRequestBuilder<SyncWorker>(15, TimeUnit.MINUTES)
            .setConstraints(networkConstraint())
            .build()
        WorkManager.getInstance(context)
            .enqueueUniquePeriodicWork(PERIODIC_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    /** يُستدعى فور وصول رسالة جديدة: محاولة فورية، وإن تعذّرت يتولاها WorkManager أول ما تعود الشبكة. */
    fun flushSoon(context: Context) {
        val request = OneTimeWorkRequestBuilder<SyncWorker>()
            .setConstraints(networkConstraint())
            .setBackoffCriteria(BackoffPolicy.LINEAR, 30, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(context).enqueue(request)
    }
}
