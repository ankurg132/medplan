package com.example.medplan.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class MedPlanDb(context: Context) : SQLiteOpenHelper(context.applicationContext, "medplan.db", null, 2) {
    override fun onConfigure(db: SQLiteDatabase) {
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE ${MedPlanContract.Medications.TABLE} (
                ${MedPlanContract.Medications.ID} INTEGER PRIMARY KEY AUTOINCREMENT,
                ${MedPlanContract.Medications.NAME} TEXT NOT NULL,
                ${MedPlanContract.Medications.STRENGTH} TEXT NOT NULL,
                ${MedPlanContract.Medications.INSTRUCTION} TEXT NOT NULL,
                ${MedPlanContract.Medications.QUANTITY} INTEGER,
                ${MedPlanContract.Medications.LOW_SUPPLY_AT} INTEGER NOT NULL,
                ${MedPlanContract.Medications.ACTIVE} INTEGER NOT NULL,
                ${MedPlanContract.Medications.DAYS_MASK} INTEGER NOT NULL,
                ${MedPlanContract.Medications.WINDOW_MINUTES} INTEGER NOT NULL,
                ${MedPlanContract.Medications.NOTE} TEXT
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE ${MedPlanContract.Schedules.TABLE} (
                ${MedPlanContract.Schedules.ID} INTEGER PRIMARY KEY AUTOINCREMENT,
                ${MedPlanContract.Schedules.MEDICATION_ID} INTEGER NOT NULL,
                ${MedPlanContract.Schedules.MINUTES} INTEGER NOT NULL,
                FOREIGN KEY(${MedPlanContract.Schedules.MEDICATION_ID})
                    REFERENCES ${MedPlanContract.Medications.TABLE}(${MedPlanContract.Medications.ID})
                    ON DELETE CASCADE
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE ${MedPlanContract.Doses.TABLE} (
                ${MedPlanContract.Doses.ID} INTEGER PRIMARY KEY AUTOINCREMENT,
                ${MedPlanContract.Doses.MEDICATION_ID} INTEGER NOT NULL,
                ${MedPlanContract.Doses.SCHEDULED_AT} INTEGER NOT NULL,
                ${MedPlanContract.Doses.NEXT_ALARM_AT} INTEGER NOT NULL,
                ${MedPlanContract.Doses.WINDOW_END} INTEGER NOT NULL,
                ${MedPlanContract.Doses.STATUS} TEXT NOT NULL,
                ${MedPlanContract.Doses.TAKEN_AT} INTEGER,
                UNIQUE(${MedPlanContract.Doses.MEDICATION_ID}, ${MedPlanContract.Doses.SCHEDULED_AT}),
                FOREIGN KEY(${MedPlanContract.Doses.MEDICATION_ID})
                    REFERENCES ${MedPlanContract.Medications.TABLE}(${MedPlanContract.Medications.ID})
                    ON DELETE CASCADE
            )
            """.trimIndent(),
        )
        db.execSQL("CREATE INDEX idx_doses_status ON ${MedPlanContract.Doses.TABLE}(${MedPlanContract.Doses.STATUS})")
        db.execSQL("CREATE INDEX idx_doses_scheduled ON ${MedPlanContract.Doses.TABLE}(${MedPlanContract.Doses.SCHEDULED_AT})")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            db.execSQL(
                "ALTER TABLE ${MedPlanContract.Medications.TABLE} " +
                    "ADD COLUMN ${MedPlanContract.Medications.DAYS_MASK} INTEGER NOT NULL DEFAULT ${WeekMask.ALL}",
            )
            db.execSQL(
                "ALTER TABLE ${MedPlanContract.Medications.TABLE} " +
                    "ADD COLUMN ${MedPlanContract.Medications.WINDOW_MINUTES} INTEGER NOT NULL DEFAULT 30",
            )
            db.execSQL(
                "ALTER TABLE ${MedPlanContract.Medications.TABLE} ADD COLUMN ${MedPlanContract.Medications.NOTE} TEXT",
            )
        }
    }
}
