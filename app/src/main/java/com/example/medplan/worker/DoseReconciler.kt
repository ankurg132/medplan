package com.example.medplan.worker

import android.content.Context
import com.example.medplan.alarm.DoseAlarmScheduler
import com.example.medplan.data.DayClock
import com.example.medplan.data.DoseStatus
import com.example.medplan.data.MedPlanSettings
import com.example.medplan.data.MedPlanStore
import com.example.medplan.data.WeekMask
import com.example.medplan.service.DoseWindowService
import java.time.LocalDate
import java.time.ZoneId

object DoseReconciler {
    fun run(context: Context) {
        val store = MedPlanStore(context)
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val now = System.currentTimeMillis()
        val windowMs = MedPlanSettings.windowMillis(context)
        val daysAhead = java.time.temporal.ChronoUnit.DAYS.between(today, DayClock.planEnd(today)).toInt()
        for (offset in 0..daysAhead) {
            val day = today.plusDays(offset.toLong())
            for (medicine in store.medicines()) {
                if (!WeekMask.allows(medicine.daysMask, day)) continue
                for (minute in medicine.times) {
                    val at = DayClock.atMinutes(day, minute, zone)
                    if (at + windowMs <= now) continue
                    store.insertDoseIfAbsent(
                        medicationId = medicine.id,
                        scheduledAt = at,
                        nextAlarmAt = at,
                        windowEnd = at + windowMs,
                    )
                }
            }
        }
        store.openDoses().forEach { dose ->
            if (dose.status == DoseStatus.PENDING && dose.scheduledAt > now) {
                val end = dose.scheduledAt + windowMs
                if (end != dose.windowEnd) store.setWindowEnd(dose.id, end)
            }
        }
        for (dose in store.openDoses()) {
            when {
                dose.windowEnd <= now -> {
                    store.markMissedIfOpen(dose.id)
                    DoseAlarmScheduler.cancel(context, dose.id)
                }
                dose.nextAlarmAt > now -> DoseAlarmScheduler.schedule(context, dose.id, dose.nextAlarmAt)
                DoseWindowService.isShowing(dose.id) -> Unit
                else -> DoseAlarmScheduler.schedule(context, dose.id, now + 1_000L)
            }
        }
    }
}
