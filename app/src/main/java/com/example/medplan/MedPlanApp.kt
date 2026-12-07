package com.example.medplan

import android.app.Application
import com.example.medplan.notify.DoseNotifications
import com.example.medplan.worker.ReconcileScheduler

class MedPlanApp : Application() {
    override fun onCreate() {
        super.onCreate()
        DoseNotifications.ensureChannels(this)
        ReconcileScheduler.scheduleDaily(this)
        ReconcileScheduler.enqueue(this)
    }
}
