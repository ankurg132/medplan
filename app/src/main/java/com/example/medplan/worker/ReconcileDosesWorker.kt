package com.example.medplan.worker

import android.content.Context
import androidx.work.Worker
import androidx.work.WorkerParameters

class ReconcileDosesWorker(
    context: Context,
    params: WorkerParameters,
) : Worker(context, params) {
    override fun doWork(): Result {
        DoseReconciler.run(applicationContext)
        return Result.success()
    }
}
