package com.example.medplan.data

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.database.Cursor

class MedPlanStore(context: Context) {
    private val resolver = context.applicationContext.contentResolver

    fun addMedication(
        name: String,
        strength: String,
        instruction: Instruction,
        quantityOnHand: Int?,
        times: List<Int>,
        daysMask: Int = WeekMask.ALL,
        windowMinutes: Int = 30,
        lowSupplyAt: Int = 3,
        note: String? = null,
    ): Long {
        val cleanName = name.trim()
        val cleanStrength = strength.trim()
        val cleanNote = note?.trim()?.ifBlank { null }
        require(cleanName.isNotEmpty()) { "Name is required" }
        require(times.isNotEmpty()) { "At least one time is required" }
        require((daysMask and WeekMask.ALL) != 0) { "Pick at least one day" }
        val med = ContentValues().apply {
            put(MedPlanContract.Medications.NAME, cleanName)
            put(MedPlanContract.Medications.STRENGTH, cleanStrength.ifEmpty { "As directed" })
            put(MedPlanContract.Medications.INSTRUCTION, instruction.stored)
            if (quantityOnHand == null) {
                putNull(MedPlanContract.Medications.QUANTITY)
            } else {
                put(MedPlanContract.Medications.QUANTITY, quantityOnHand)
            }
            put(MedPlanContract.Medications.LOW_SUPPLY_AT, lowSupplyAt.coerceIn(1, 99))
            put(MedPlanContract.Medications.ACTIVE, 1)
            put(MedPlanContract.Medications.DAYS_MASK, daysMask and WeekMask.ALL)
            put(MedPlanContract.Medications.WINDOW_MINUTES, windowMinutes.coerceIn(15, 180))
            if (cleanNote == null) putNull(MedPlanContract.Medications.NOTE) else put(MedPlanContract.Medications.NOTE, cleanNote)
        }
        val uri = resolver.insert(MedPlanContract.Medications.CONTENT_URI, med)
            ?: error("Could not save medication")
        val id = ContentUris.parseId(uri)
        times.distinct().sorted().forEach { minute ->
            resolver.insert(
                MedPlanContract.Schedules.CONTENT_URI,
                ContentValues().apply {
                    put(MedPlanContract.Schedules.MEDICATION_ID, id)
                    put(MedPlanContract.Schedules.MINUTES, minute)
                },
            )
        }
        return id
    }

    fun medicines(): List<Medicine> {
        val meds = mutableListOf<Medicine>()
        resolver.query(
            MedPlanContract.Medications.CONTENT_URI,
            null,
            "${MedPlanContract.Medications.ACTIVE}=?",
            arrayOf("1"),
            "${MedPlanContract.Medications.NAME} COLLATE NOCASE",
        )?.use { cursor ->
            while (cursor.moveToNext()) {
                meds += Medicine(
                    id = cursor.long(MedPlanContract.Medications.ID),
                    name = cursor.string(MedPlanContract.Medications.NAME),
                    strength = cursor.string(MedPlanContract.Medications.STRENGTH),
                    instruction = Instruction.from(cursor.string(MedPlanContract.Medications.INSTRUCTION)),
                    quantityOnHand = cursor.intOrNull(MedPlanContract.Medications.QUANTITY),
                    lowSupplyAt = cursor.int(MedPlanContract.Medications.LOW_SUPPLY_AT),
                    times = emptyList(),
                    daysMask = cursor.int(MedPlanContract.Medications.DAYS_MASK),
                    windowMinutes = cursor.int(MedPlanContract.Medications.WINDOW_MINUTES),
                    note = cursor.stringOrNull(MedPlanContract.Medications.NOTE),
                )
            }
        }
        val times = mutableMapOf<Long, MutableList<Int>>()
        resolver.query(MedPlanContract.Schedules.CONTENT_URI, null, null, null, MedPlanContract.Schedules.MINUTES)
            ?.use { cursor ->
                while (cursor.moveToNext()) {
                    val medId = cursor.long(MedPlanContract.Schedules.MEDICATION_ID)
                    times.getOrPut(medId) { mutableListOf() }
                        .add(cursor.int(MedPlanContract.Schedules.MINUTES))
                }
            }
        return meds.map { medicine -> medicine.copy(times = times[medicine.id].orEmpty().sorted()) }
    }

    fun dosesBetween(from: Long, to: Long): List<DoseItem> = queryDoses(
        "doses.scheduled_at>=? AND doses.scheduled_at<?",
        arrayOf(from.toString(), to.toString()),
    )

    fun openDoses(): List<DoseItem> = queryDoses(
        "doses.status=? OR doses.status=?",
        arrayOf(DoseStatus.PENDING.stored, DoseStatus.DUE.stored),
    )

    fun dose(id: Long): DoseItem? = queryDoses(
        "doses._id=?",
        arrayOf(id.toString()),
    ).firstOrNull()

    fun doseIdsFor(medicationId: Long): List<Long> = queryDoses(
        "doses.medication_id=?",
        arrayOf(medicationId.toString()),
    ).map { it.id }

    fun insertDoseIfAbsent(medicationId: Long, scheduledAt: Long, nextAlarmAt: Long, windowEnd: Long) {
        resolver.insert(
            MedPlanContract.Doses.CONTENT_URI,
            ContentValues().apply {
                put(MedPlanContract.Doses.MEDICATION_ID, medicationId)
                put(MedPlanContract.Doses.SCHEDULED_AT, scheduledAt)
                put(MedPlanContract.Doses.NEXT_ALARM_AT, nextAlarmAt)
                put(MedPlanContract.Doses.WINDOW_END, windowEnd)
                put(MedPlanContract.Doses.STATUS, DoseStatus.PENDING.stored)
                putNull(MedPlanContract.Doses.TAKEN_AT)
            },
        )
    }

    fun markDue(id: Long) {
        updateDose(id) {
            put(MedPlanContract.Doses.STATUS, DoseStatus.DUE.stored)
            put(MedPlanContract.Doses.NEXT_ALARM_AT, 0)
        }
    }

    fun markTaken(id: Long) {
        val current = dose(id) ?: return
        if (current.status == DoseStatus.TAKEN) return
        updateDose(id) {
            put(MedPlanContract.Doses.STATUS, DoseStatus.TAKEN.stored)
            put(MedPlanContract.Doses.TAKEN_AT, System.currentTimeMillis())
        }
        val quantity = current.quantityOnHand ?: return
        updateMedicine(current.medicationId) {
            put(MedPlanContract.Medications.QUANTITY, (quantity - 1).coerceAtLeast(0))
        }
    }

    fun markSkipped(id: Long) {
        updateDose(id) {
            put(MedPlanContract.Doses.STATUS, DoseStatus.SKIPPED.stored)
        }
    }

    fun markMissedIfOpen(id: Long) {
        val current = dose(id) ?: return
        if (current.status != DoseStatus.PENDING && current.status != DoseStatus.DUE) return
        updateDose(id) {
            put(MedPlanContract.Doses.STATUS, DoseStatus.MISSED.stored)
            put(MedPlanContract.Doses.NEXT_ALARM_AT, 0)
        }
    }

    fun reschedule(id: Long, status: DoseStatus, nextAlarmAt: Long, windowEnd: Long) {
        updateDose(id) {
            put(MedPlanContract.Doses.STATUS, status.stored)
            put(MedPlanContract.Doses.NEXT_ALARM_AT, nextAlarmAt)
            put(MedPlanContract.Doses.WINDOW_END, windowEnd)
        }
    }

    fun restore(snapshot: DoseSnapshot) {
        updateDose(snapshot.id) {
            put(MedPlanContract.Doses.STATUS, snapshot.status.stored)
            if (snapshot.takenAt == null) {
                putNull(MedPlanContract.Doses.TAKEN_AT)
            } else {
                put(MedPlanContract.Doses.TAKEN_AT, snapshot.takenAt)
            }
        }
        if (snapshot.quantityOnHand != null) {
            updateMedicine(snapshot.medicationId) {
                put(MedPlanContract.Medications.QUANTITY, snapshot.quantityOnHand)
            }
        }
    }

    fun setWindowEnd(id: Long, windowEnd: Long) {
        updateDose(id) {
            put(MedPlanContract.Doses.WINDOW_END, windowEnd)
        }
    }

    fun deleteMedication(id: Long) {
        resolver.delete(ContentUris.withAppendedId(MedPlanContract.Medications.CONTENT_URI, id), null, null)
    }

    private fun queryDoses(selection: String, args: Array<String>): List<DoseItem> {
        val doses = mutableListOf<DoseItem>()
        resolver.query(MedPlanContract.Doses.CONTENT_URI, null, selection, args, "doses.scheduled_at ASC")
            ?.use { cursor ->
                while (cursor.moveToNext()) doses += cursor.toDose()
            }
        return doses
    }

    private fun updateDose(id: Long, fill: ContentValues.() -> Unit) {
        val values = ContentValues().apply(fill)
        resolver.update(ContentUris.withAppendedId(MedPlanContract.Doses.CONTENT_URI, id), values, null, null)
    }

    private fun updateMedicine(id: Long, fill: ContentValues.() -> Unit) {
        val values = ContentValues().apply(fill)
        resolver.update(ContentUris.withAppendedId(MedPlanContract.Medications.CONTENT_URI, id), values, null, null)
    }

    private fun Cursor.toDose(): DoseItem = DoseItem(
        id = long(MedPlanContract.Doses.ID),
        medicationId = long(MedPlanContract.Doses.MEDICATION_ID),
        name = string(MedPlanContract.Doses.NAME),
        strength = string(MedPlanContract.Doses.STRENGTH),
        instruction = Instruction.from(string(MedPlanContract.Doses.INSTRUCTION)),
        scheduledAt = long(MedPlanContract.Doses.SCHEDULED_AT),
        nextAlarmAt = long(MedPlanContract.Doses.NEXT_ALARM_AT),
        windowEnd = long(MedPlanContract.Doses.WINDOW_END),
        status = DoseStatus.from(string(MedPlanContract.Doses.STATUS)),
        takenAt = longOrNull(MedPlanContract.Doses.TAKEN_AT),
        quantityOnHand = intOrNull(MedPlanContract.Doses.QUANTITY),
        lowSupplyAt = int(MedPlanContract.Doses.LOW_SUPPLY_AT),
        note = stringOrNull(MedPlanContract.Doses.NOTE),
    )
}

private fun Cursor.long(name: String) = getLong(getColumnIndexOrThrow(name))
private fun Cursor.int(name: String) = getInt(getColumnIndexOrThrow(name))
private fun Cursor.string(name: String) = getString(getColumnIndexOrThrow(name))

private fun Cursor.stringOrNull(name: String): String? {
    val index = getColumnIndexOrThrow(name)
    return if (isNull(index)) null else getString(index)
}

private fun Cursor.intOrNull(name: String): Int? {
    val index = getColumnIndexOrThrow(name)
    return if (isNull(index)) null else getInt(index)
}

private fun Cursor.longOrNull(name: String): Long? {
    val index = getColumnIndexOrThrow(name)
    return if (isNull(index)) null else getLong(index)
}

private fun error(message: String): Nothing = throw IllegalStateException(message)
