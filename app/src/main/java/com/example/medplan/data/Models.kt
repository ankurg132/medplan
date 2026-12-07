package com.example.medplan.data

import java.time.DayOfWeek
import java.time.LocalDate

object WeekMask {
    const val ALL = 0b1111111
    const val WEEKDAYS = 0b0011111
    const val WEEKENDS = 0b1100000

    fun bit(day: DayOfWeek): Int = 1 shl (day.value - 1)

    fun allows(mask: Int, date: LocalDate): Boolean = mask and bit(date.dayOfWeek) != 0

    fun label(mask: Int): String = when (mask and ALL) {
        ALL -> "Every day"
        WEEKDAYS -> "Weekdays"
        WEEKENDS -> "Weekends"
        0 -> "No days"
        else -> DayOfWeek.entries
            .filter { mask and bit(it) != 0 }
            .joinToString(" ") { narrow(it) }
    }

    fun narrow(day: DayOfWeek): String = when (day) {
        DayOfWeek.MONDAY -> "M"
        DayOfWeek.TUESDAY -> "T"
        DayOfWeek.WEDNESDAY -> "W"
        DayOfWeek.THURSDAY -> "Th"
        DayOfWeek.FRIDAY -> "F"
        DayOfWeek.SATURDAY -> "Sa"
        DayOfWeek.SUNDAY -> "Su"
    }

    fun name(day: DayOfWeek): String = when (day) {
        DayOfWeek.MONDAY -> "Monday"
        DayOfWeek.TUESDAY -> "Tuesday"
        DayOfWeek.WEDNESDAY -> "Wednesday"
        DayOfWeek.THURSDAY -> "Thursday"
        DayOfWeek.FRIDAY -> "Friday"
        DayOfWeek.SATURDAY -> "Saturday"
        DayOfWeek.SUNDAY -> "Sunday"
    }
}

enum class Instruction(val stored: String, val label: String?) {
    NONE("none", null),
    WITH_FOOD("with_food", "With food"),
    EMPTY_STOMACH("empty_stomach", "Empty stomach"),
    BEFORE_BED("before_bed", "Before bed"),
    ;

    companion object {
        fun from(raw: String): Instruction = entries.firstOrNull { it.stored == raw } ?: NONE
    }
}

enum class DoseStatus(val stored: String) {
    PENDING("pending"),
    DUE("due"),
    TAKEN("taken"),
    MISSED("missed"),
    SKIPPED("skipped"),
    ;

    companion object {
        fun from(raw: String): DoseStatus = entries.firstOrNull { it.stored == raw } ?: PENDING
    }
}

enum class DayPart(val title: String) {
    MORNING("Morning"),
    AFTERNOON("Afternoon"),
    EVENING("Evening"),
    NIGHT("Night"),
    ;

    companion object {
        fun fromMinutes(minutes: Int): DayPart = when (minutes) {
            in 5 * 60 until 12 * 60 -> MORNING
            in 12 * 60 until 17 * 60 -> AFTERNOON
            in 17 * 60 until 21 * 60 -> EVENING
            else -> NIGHT
        }
    }
}

enum class DotTone { NONE, PARTIAL, DONE, MISSED }

data class Medicine(
    val id: Long,
    val name: String,
    val strength: String,
    val instruction: Instruction,
    val quantityOnHand: Int?,
    val lowSupplyAt: Int,
    val times: List<Int>,
    val daysMask: Int = WeekMask.ALL,
    val windowMinutes: Int = 30,
    val note: String? = null,
)

data class DoseItem(
    val id: Long,
    val medicationId: Long,
    val name: String,
    val strength: String,
    val instruction: Instruction,
    val scheduledAt: Long,
    val nextAlarmAt: Long,
    val windowEnd: Long,
    val status: DoseStatus,
    val takenAt: Long?,
    val quantityOnHand: Int?,
    val lowSupplyAt: Int,
    val note: String? = null,
) {
    fun detail(): String = listOfNotNull(strength.ifBlank { null }, instruction.label)
        .joinToString(" · ")
}

data class DoseSnapshot(
    val id: Long,
    val status: DoseStatus,
    val takenAt: Long?,
    val medicationId: Long,
    val quantityOnHand: Int?,
)

data class DayDot(
    val dayNumber: String,
    val weekday: String,
    val tone: DotTone,
)

fun DoseItem.snapshot(): DoseSnapshot = DoseSnapshot(
    id = id,
    status = status,
    takenAt = takenAt,
    medicationId = medicationId,
    quantityOnHand = quantityOnHand,
)
