package com.example.medplan.service

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.content.ContextCompat
import com.example.medplan.alarm.DoseActions
import com.example.medplan.data.MedPlanStore
import com.example.medplan.notify.DoseNotifications

class DoseWindowService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private val stopRunnable = Runnable {
        val id = activeDoseId
        if (id > 0) MedPlanStore(this).markMissedIfOpen(id)
        stopSelf()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val id = intent?.getLongExtra(DoseActions.EXTRA_DOSE_ID, -1L) ?: -1L
        if (intent?.action == ACTION_STOP || id < 0L) {
            startInForeground(DoseNotifications.placeholder(this))
            stopSelf()
            return START_NOT_STICKY
        }
        val dose = MedPlanStore(this).dose(id)
        if (dose == null) {
            startInForeground(DoseNotifications.placeholder(this))
            stopSelf()
            return START_NOT_STICKY
        }
        activeDoseId = id
        startInForeground(DoseNotifications.reminder(this, dose))
        handler.removeCallbacks(stopRunnable)
        val delay = (dose.windowEnd - System.currentTimeMillis()).coerceAtLeast(5_000L)
        handler.postDelayed(stopRunnable, delay)
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        handler.removeCallbacks(stopRunnable)
        activeDoseId = -1L
        super.onDestroy()
    }

    private fun startInForeground(notification: android.app.Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(DoseNotifications.FOREGROUND_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(DoseNotifications.FOREGROUND_ID, notification)
        }
    }

    companion object {
        @Volatile
        private var activeDoseId: Long = -1L

        fun isShowing(id: Long): Boolean = activeDoseId == id

        fun start(context: Context, doseId: Long) {
            val intent = Intent(context, DoseWindowService::class.java)
                .setAction(ACTION_SHOW)
                .putExtra(DoseActions.EXTRA_DOSE_ID, doseId)
            try {
                ContextCompat.startForegroundService(context, intent)
            } catch (_: IllegalStateException) {
                val dose = MedPlanStore(context).dose(doseId) ?: return
                DoseNotifications.showReminder(context, dose)
            }
        }

        private const val ACTION_SHOW = "com.example.medplan.service.SHOW"
        private const val ACTION_STOP = "com.example.medplan.service.STOP"
    }
}
