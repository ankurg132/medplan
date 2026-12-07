package com.example.medplan.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.medplan.alarm.DoseActions
import com.example.medplan.data.DoseStatus
import com.example.medplan.data.MedPlanStore
import com.example.medplan.service.DoseWindowService

class DoseAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra(DoseActions.EXTRA_DOSE_ID, -1L)
        if (id < 0L) return
        val store = MedPlanStore(context)
        val dose = store.dose(id) ?: return
        if (dose.status != DoseStatus.PENDING && dose.status != DoseStatus.DUE) return
        val now = System.currentTimeMillis()
        if (dose.windowEnd <= now) {
            store.markMissedIfOpen(id)
            return
        }
        store.markDue(id)
        DoseWindowService.start(context, id)
    }
}
