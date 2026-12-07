package com.example.medplan.data

import android.content.ContentProvider
import android.content.ContentUris
import android.content.ContentValues
import android.content.UriMatcher
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.net.Uri

/**
 * Medicines, daily times, and dose rows live here.
 * Every write notifies content://com.example.medplan so the today screen
 * reloads, including when a notification action updates a dose.
 */
class MedPlanProvider : ContentProvider() {
    private lateinit var helper: MedPlanDb

    override fun onCreate(): Boolean {
        helper = MedPlanDb(requireContext())
        return true
    }

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?,
    ): Cursor? {
        val db = helper.readableDatabase
        val cursor = when (matcher.match(uri)) {
            MEDS -> db.query(
                MedPlanContract.Medications.TABLE,
                null,
                selection,
                args(selectionArgs),
                null,
                null,
                sortOrder ?: "${MedPlanContract.Medications.NAME} COLLATE NOCASE",
            )
            MED_ID -> db.query(
                MedPlanContract.Medications.TABLE,
                null,
                "${MedPlanContract.Medications.ID}=?",
                arrayOf(uri.lastPathSegment!!),
                null,
                null,
                null,
            )
            SCHEDULES -> db.query(
                MedPlanContract.Schedules.TABLE,
                null,
                selection,
                args(selectionArgs),
                null,
                null,
                sortOrder ?: MedPlanContract.Schedules.MINUTES,
            )
            DOSES -> doseQuery(db, selection, selectionArgs, sortOrder)
            DOSE_ID -> doseQuery(db, "doses.${MedPlanContract.Doses.ID}=?", arrayOf(uri.lastPathSegment!!), sortOrder)
            else -> throw IllegalArgumentException("Unknown uri $uri")
        }
        cursor.setNotificationUri(requireContext().contentResolver, MedPlanContract.BASE)
        return cursor
    }

    override fun insert(uri: Uri, values: ContentValues?): Uri? {
        val data = values ?: return null
        val db = helper.writableDatabase
        val (table, base) = when (matcher.match(uri)) {
            MEDS -> MedPlanContract.Medications.TABLE to MedPlanContract.Medications.CONTENT_URI
            SCHEDULES -> MedPlanContract.Schedules.TABLE to MedPlanContract.Schedules.CONTENT_URI
            DOSES -> MedPlanContract.Doses.TABLE to MedPlanContract.Doses.CONTENT_URI
            else -> throw IllegalArgumentException("Insert not supported for $uri")
        }
        val id = db.insertWithOnConflict(table, null, data, SQLiteDatabase.CONFLICT_IGNORE)
        if (id < 0) return null
        val result = ContentUris.withAppendedId(base, id)
        requireContext().contentResolver.notifyChange(MedPlanContract.BASE, null)
        return result
    }

    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<out String>?,
    ): Int {
        val data = values ?: return 0
        val db = helper.writableDatabase
        val count = when (matcher.match(uri)) {
            MEDS -> db.update(MedPlanContract.Medications.TABLE, data, selection, args(selectionArgs))
            MED_ID -> db.update(
                MedPlanContract.Medications.TABLE,
                data,
                "${MedPlanContract.Medications.ID}=?",
                arrayOf(uri.lastPathSegment!!),
            )
            DOSES -> db.update(MedPlanContract.Doses.TABLE, data, selection, args(selectionArgs))
            DOSE_ID -> db.update(
                MedPlanContract.Doses.TABLE,
                data,
                "${MedPlanContract.Doses.ID}=?",
                arrayOf(uri.lastPathSegment!!),
            )
            else -> throw IllegalArgumentException("Update not supported for $uri")
        }
        if (count > 0) requireContext().contentResolver.notifyChange(MedPlanContract.BASE, null)
        return count
    }

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int {
        val db = helper.writableDatabase
        val count = when (matcher.match(uri)) {
            MED_ID -> db.delete(
                MedPlanContract.Medications.TABLE,
                "${MedPlanContract.Medications.ID}=?",
                arrayOf(uri.lastPathSegment!!),
            )
            MEDS -> db.delete(MedPlanContract.Medications.TABLE, selection, args(selectionArgs))
            DOSE_ID -> db.delete(
                MedPlanContract.Doses.TABLE,
                "${MedPlanContract.Doses.ID}=?",
                arrayOf(uri.lastPathSegment!!),
            )
            else -> throw IllegalArgumentException("Delete not supported for $uri")
        }
        if (count > 0) requireContext().contentResolver.notifyChange(MedPlanContract.BASE, null)
        return count
    }

    override fun getType(uri: Uri): String? = when (matcher.match(uri)) {
        MEDS -> "vnd.android.cursor.dir/vnd.com.example.medplan.medication"
        MED_ID -> "vnd.android.cursor.item/vnd.com.example.medplan.medication"
        SCHEDULES -> "vnd.android.cursor.dir/vnd.com.example.medplan.schedule"
        DOSES -> "vnd.android.cursor.dir/vnd.com.example.medplan.dose"
        DOSE_ID -> "vnd.android.cursor.item/vnd.com.example.medplan.dose"
        else -> null
    }

    private fun doseQuery(
        db: SQLiteDatabase,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?,
    ): Cursor = db.query(
        "doses JOIN medications ON medications._id = doses.medication_id",
        DOSE_COLUMNS,
        selection,
        args(selectionArgs),
        null,
        null,
        sortOrder ?: "doses.scheduled_at ASC",
    )

    private fun args(selectionArgs: Array<out String>?): Array<String>? {
        if (selectionArgs == null) return null
        return Array(selectionArgs.size) { selectionArgs[it] }
    }

    companion object {
        private const val MEDS = 1
        private const val MED_ID = 2
        private const val SCHEDULES = 3
        private const val DOSES = 4
        private const val DOSE_ID = 5

        private val matcher = UriMatcher(UriMatcher.NO_MATCH).apply {
            addURI(MedPlanContract.AUTHORITY, "medications", MEDS)
            addURI(MedPlanContract.AUTHORITY, "medications/#", MED_ID)
            addURI(MedPlanContract.AUTHORITY, "schedules", SCHEDULES)
            addURI(MedPlanContract.AUTHORITY, "doses", DOSES)
            addURI(MedPlanContract.AUTHORITY, "doses/#", DOSE_ID)
        }

        private val DOSE_COLUMNS = arrayOf(
            "doses._id AS _id",
            "doses.medication_id AS medication_id",
            "doses.scheduled_at AS scheduled_at",
            "doses.next_alarm_at AS next_alarm_at",
            "doses.window_end AS window_end",
            "doses.status AS status",
            "doses.taken_at AS taken_at",
            "medications.name AS name",
            "medications.strength AS strength",
            "medications.instruction AS instruction",
            "medications.quantity_on_hand AS quantity_on_hand",
            "medications.low_supply_at AS low_supply_at",
            "medications.note AS note",
        )
    }
}
