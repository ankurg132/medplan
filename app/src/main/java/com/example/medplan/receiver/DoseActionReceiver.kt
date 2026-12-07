package com.example.medplan.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.medplan.alarm.DoseActions

class DoseActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra(DoseActions.EXTRA_DOSE_ID, -1L)
        if (id < 0L) return
        when (intent.action) {
            DoseActions.ACTION_TAKEN -> DoseActions.taken(context, id)
            DoseActions.ACTION_SNOOZE -> DoseActions.snooze(context, id)
            DoseActions.ACTION_SKIP -> DoseActions.skip(context, id)
        }
    }
}
