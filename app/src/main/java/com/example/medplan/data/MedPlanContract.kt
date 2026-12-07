package com.example.medplan.data

import android.net.Uri

object MedPlanContract {
    const val AUTHORITY = "com.example.medplan"
    val BASE: Uri = Uri.parse("content://$AUTHORITY")

    object Medications {
        val CONTENT_URI: Uri = BASE.buildUpon().appendPath("medications").build()
        const val TABLE = "medications"
        const val ID = "_id"
        const val NAME = "name"
        const val STRENGTH = "strength"
        const val INSTRUCTION = "instruction"
        const val QUANTITY = "quantity_on_hand"
        const val LOW_SUPPLY_AT = "low_supply_at"
        const val ACTIVE = "active"
        const val DAYS_MASK = "days_mask"
        const val WINDOW_MINUTES = "window_minutes"
        const val NOTE = "note"
    }

    object Schedules {
        val CONTENT_URI: Uri = BASE.buildUpon().appendPath("schedules").build()
        const val TABLE = "schedules"
        const val ID = "_id"
        const val MEDICATION_ID = "medication_id"
        const val MINUTES = "minutes_of_day"
    }

    object Doses {
        val CONTENT_URI: Uri = BASE.buildUpon().appendPath("doses").build()
        const val TABLE = "doses"
        const val ID = "_id"
        const val MEDICATION_ID = "medication_id"
        const val SCHEDULED_AT = "scheduled_at"
        const val NEXT_ALARM_AT = "next_alarm_at"
        const val WINDOW_END = "window_end"
        const val STATUS = "status"
        const val TAKEN_AT = "taken_at"
        const val NAME = "name"
        const val STRENGTH = "strength"
        const val INSTRUCTION = "instruction"
        const val QUANTITY = "quantity_on_hand"
        const val LOW_SUPPLY_AT = "low_supply_at"
        const val NOTE = "note"
    }
}
