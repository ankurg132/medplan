package com.example.medplan.worker

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

object ReconcileScheduler {
    fun enqueue(context: Context) {
        val request = OneTimeWorkRequestBuilder<ReconcileDosesWorker>()
            .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(ONCE, ExistingWorkPolicy.REPLACE, request)
    }

    fun scheduleDaily(context: Context) {
        val request = PeriodicWorkRequestBuilder<ReconcileDosesWorker>(24, TimeUnit.HOURS).build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            DAILY,
            ExistingPeriodicWorkPolicy.KEEP,
            request,
        )
    }

    private const val ONCE = "reconcile-doses"
    private const val DAILY = "reconcile-doses-daily"
}
