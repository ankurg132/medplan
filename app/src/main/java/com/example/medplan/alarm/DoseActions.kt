package com.example.medplan.alarm

import android.content.Context
import android.content.Intent
import com.example.medplan.data.DoseItem
import com.example.medplan.data.DoseStatus
import com.example.medplan.data.DoseTiming
import com.example.medplan.data.MedPlanStore
import com.example.medplan.notify.DoseNotifications
import com.example.medplan.service.DoseWindowService
import com.example.medplan.worker.ReconcileScheduler

object DoseActions {
    const val EXTRA_DOSE_ID = "dose_id"
    const val ACTION_TAKEN = "com.example.medplan.action.TAKEN"
    const val ACTION_SNOOZE = "com.example.medplan.action.SNOOZE"
    const val ACTION_SKIP = "com.example.medplan.action.SKIP"

    fun taken(context: Context, id: Long) {
        val app = context.applicationContext
        val store = MedPlanStore(app)
        val before = store.dose(id) ?: return
        if (before.status == DoseStatus.TAKEN) return
        store.markTaken(id)
        val after = store.dose(id)
        if (before.quantityOnHand != null && after?.quantityOnHand != null) {
            val crossed = before.quantityOnHand > before.lowSupplyAt &&
                after.quantityOnHand <= before.lowSupplyAt
            val empty = after.quantityOnHand == 0 && before.quantityOnHand > 0
            if (crossed || empty) DoseNotifications.showLowSupply(app, after)
        }
        finish(app, id)
    }

    fun snooze(context: Context, id: Long) {
        val app = context.applicationContext
        val store = MedPlanStore(app)
        val dose = store.dose(id) ?: return
        if (dose.status == DoseStatus.TAKEN || dose.status == DoseStatus.SKIPPED || dose.status == DoseStatus.MISSED) {
            return
        }
        val now = System.currentTimeMillis()
        val next = now + DoseTiming.SNOOZE_MS
        val windowEnd = maxOf(dose.windowEnd, next + DoseTiming.AFTER_SNOOZE_MS)
        store.reschedule(id, DoseStatus.PENDING, next, windowEnd)
        DoseAlarmScheduler.schedule(app, id, next)
        app.stopService(Intent(app, DoseWindowService::class.java))
        ReconcileScheduler.enqueue(app)
    }

    fun skip(context: Context, id: Long) {
        val app = context.applicationContext
        val store = MedPlanStore(app)
        val dose = store.dose(id) ?: return
        if (dose.status == DoseStatus.TAKEN || dose.status == DoseStatus.SKIPPED) return
        store.markSkipped(id)
        finish(app, id)
    }

    fun unskip(context: Context, id: Long) {
        val app = context.applicationContext
        val store = MedPlanStore(app)
        val dose = store.dose(id) ?: return
        if (dose.status != DoseStatus.SKIPPED) return
        val now = System.currentTimeMillis()
        val nextAlarm = if (dose.scheduledAt > now) dose.scheduledAt else 0L
        store.reschedule(id, DoseStatus.PENDING, nextAlarm, dose.windowEnd)
        ReconcileScheduler.enqueue(app)
    }

    fun removeMedicine(context: Context, id: Long) {
        val app = context.applicationContext
        val store = MedPlanStore(app)
        store.doseIdsFor(id).forEach { DoseAlarmScheduler.cancel(app, it) }
        store.deleteMedication(id)
        app.stopService(Intent(app, DoseWindowService::class.java))
        ReconcileScheduler.enqueue(app)
    }

    private fun finish(context: Context, id: Long) {
        DoseAlarmScheduler.cancel(context, id)
        context.stopService(Intent(context, DoseWindowService::class.java))
        ReconcileScheduler.enqueue(context)
    }
}

fun DoseItem.isOpen(): Boolean = status == DoseStatus.PENDING || status == DoseStatus.DUE
