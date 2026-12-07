package com.example.medplan.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import com.example.medplan.receiver.DoseAlarmReceiver

/**
 * Dose times use AlarmManager because WorkManager can slip under Doze.
 * An exact alarm is also what lets the receiver start the foreground service
 * while the app is in the background.
 */
object DoseAlarmScheduler {
    fun canScheduleExact(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        return alarm(context).canScheduleExactAlarms()
    }

    fun schedule(context: Context, doseId: Long, triggerAt: Long) {
        val pending = pending(context, doseId)
        val manager = alarm(context)
        val exact = canScheduleExact(context)
        try {
            if (exact) {
                manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
            } else {
                manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
            }
        } catch (_: SecurityException) {
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
        }
    }

    fun cancel(context: Context, doseId: Long) {
        alarm(context).cancel(pending(context, doseId))
    }

    private fun pending(context: Context, doseId: Long): PendingIntent {
        val intent = Intent(context, DoseAlarmReceiver::class.java)
            .setAction(ACTION_ALARM)
            .setData(Uri.parse("content://com.example.medplan/doses/$doseId"))
            .putExtra(DoseActions.EXTRA_DOSE_ID, doseId)
        return PendingIntent.getBroadcast(
            context,
            doseId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun alarm(context: Context) = context.getSystemService(AlarmManager::class.java)

    private const val ACTION_ALARM = "com.example.medplan.action.ALARM"
}
