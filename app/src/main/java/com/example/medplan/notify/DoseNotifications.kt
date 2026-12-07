package com.example.medplan.notify

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.medplan.MainActivity
import com.example.medplan.R
import com.example.medplan.alarm.DoseActions
import com.example.medplan.data.DoseItem
import com.example.medplan.receiver.DoseActionReceiver

object DoseNotifications {
    const val FOREGROUND_ID = 1001

    fun ensureChannels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        val doses = NotificationChannel(
            CHANNEL_DOSES,
            context.getString(R.string.channel_doses),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = context.getString(R.string.channel_doses_desc)
        }
        val supply = NotificationChannel(
            CHANNEL_SUPPLY,
            context.getString(R.string.channel_supply),
            NotificationManager.IMPORTANCE_DEFAULT,
        )
        manager.createNotificationChannel(doses)
        manager.createNotificationChannel(supply)
    }

    fun reminder(context: Context, dose: DoseItem): Notification {
        ensureChannels(context)
        return NotificationCompat.Builder(context, CHANNEL_DOSES)
            .setSmallIcon(R.drawable.ic_stat_dose)
            .setContentTitle(dose.name)
            .setContentText(dose.detail().ifBlank { "Time to take this" })
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setColor(0xFF0F6E6B.toInt())
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setContentIntent(openApp(context, dose.id))
            .addAction(
                R.drawable.ic_action_taken,
                context.getString(R.string.action_taken),
                action(context, dose.id, DoseActions.ACTION_TAKEN),
            )
            .addAction(
                R.drawable.ic_action_snooze,
                context.getString(R.string.action_snooze),
                action(context, dose.id, DoseActions.ACTION_SNOOZE),
            )
            .build()
    }

    fun placeholder(context: Context): Notification {
        ensureChannels(context)
        return NotificationCompat.Builder(context, CHANNEL_DOSES)
            .setSmallIcon(R.drawable.ic_stat_dose)
            .setContentTitle(context.getString(R.string.app_name))
            .setContentText(context.getString(R.string.channel_doses))
            .setOngoing(true)
            .build()
    }

    fun showReminder(context: Context, dose: DoseItem) {
        ensureChannels(context)
        val notification = NotificationCompat.Builder(context, CHANNEL_DOSES)
            .setSmallIcon(R.drawable.ic_stat_dose)
            .setContentTitle(dose.name)
            .setContentText(dose.detail().ifBlank { "Time to take this" })
            .setContentIntent(openApp(context, dose.id))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .addAction(
                R.drawable.ic_action_taken,
                context.getString(R.string.action_taken),
                action(context, dose.id, DoseActions.ACTION_TAKEN),
            )
            .addAction(
                R.drawable.ic_action_snooze,
                context.getString(R.string.action_snooze),
                action(context, dose.id, DoseActions.ACTION_SNOOZE),
            )
            .build()
        post(context, FOREGROUND_ID, notification)
    }

    fun showLowSupply(context: Context, dose: DoseItem) {
        val left = dose.quantityOnHand ?: return
        ensureChannels(context)
        val notification = NotificationCompat.Builder(context, CHANNEL_SUPPLY)
            .setSmallIcon(R.drawable.ic_stat_dose)
            .setContentTitle(context.getString(R.string.supply_title))
            .setContentText(context.getString(R.string.supply_body, dose.name, left))
            .setContentIntent(openApp(context, dose.id))
            .setAutoCancel(true)
            .build()
        post(context, SUPPLY_BASE + dose.medicationId.toInt(), notification)
    }

    private fun post(context: Context, id: Int, notification: Notification) {
        try {
            NotificationManagerCompat.from(context).notify(id, notification)
        } catch (_: SecurityException) {
            // The in-app banner asks for notification permission.
        }
    }

    private fun openApp(context: Context, doseId: Long): PendingIntent {
        val intent = Intent(context, MainActivity::class.java)
            .setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            .putExtra(MainActivity.EXTRA_DOSE_ID, doseId)
        return PendingIntent.getActivity(
            context,
            doseId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun action(context: Context, doseId: Long, action: String): PendingIntent {
        val intent = Intent(context, DoseActionReceiver::class.java)
            .setAction(action)
            .setData(Uri.parse("medplan://dose/$doseId/$action"))
            .putExtra(DoseActions.EXTRA_DOSE_ID, doseId)
        val code = (doseId xor action.hashCode().toLong()).toInt()
        return PendingIntent.getBroadcast(
            context,
            code,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private const val CHANNEL_DOSES = "doses"
    private const val CHANNEL_SUPPLY = "supply"
    private const val SUPPLY_BASE = 10_000
}
