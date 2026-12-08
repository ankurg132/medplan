package com.example.medplan.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.medplan.alarm.isOpen
import com.example.medplan.data.DayClock
import com.example.medplan.data.DoseItem
import com.example.medplan.data.DoseStatus
import com.example.medplan.ui.theme.missedColor
import com.example.medplan.ui.theme.takenColor
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun PlanCalendar(
    controller: BoardController,
    onSkip: (DoseItem) -> Unit,
    onUnskip: (DoseItem) -> Unit,
) {
    val today = LocalDate.now()
    val month = controller.month
    val selected = controller.selectedDate
    val earliest = YearMonth.from(today)
    val latest = earliest.plusMonths(1)
    val firstDay = earliest.atDay(1)
    val lastDay = DayClock.planEnd(today)
    var expanded by remember { mutableStateOf(false) }
    val scheme = MaterialTheme.colorScheme
    val title = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()).format(
        if (expanded) month else YearMonth.from(selected),
    )

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = scheme.surface,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = {
                        if (expanded) {
                            controller.month = month.minusMonths(1)
                        } else {
                            val target = selected.minusDays(7).coerceAtLeast(firstDay)
                            controller.selectedDate = target
                            controller.month = YearMonth.from(target)
                        }
                    },
                    enabled = if (expanded) month > earliest else selected > firstDay,
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = if (expanded) "Previous month" else "Previous week",
                    )
                }
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = { expanded = !expanded }) {
                    Icon(
                        if (expanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                        contentDescription = if (expanded) "Show this week" else "Show the month",
                    )
                }
                IconButton(
                    onClick = {
                        if (expanded) {
                            controller.month = month.plusMonths(1)
                        } else {
                            val target = selected.plusDays(7).coerceAtMost(lastDay)
                            controller.selectedDate = target
                            controller.month = YearMonth.from(target)
                        }
                    },
                    enabled = if (expanded) month < latest else selected < lastDay,
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = if (expanded) "Next month" else "Next week",
                    )
                }
            }
            Row(Modifier.fillMaxWidth().padding(bottom = 2.dp)) {
                orderedDays.forEach { day ->
                    Text(
                        day.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            if (expanded) {
                val first = month.atDay(1)
                val lead = first.dayOfWeek.value - 1
                val count = month.lengthOfMonth()
                val rows = (lead + count + 6) / 7
                for (row in 0 until rows) {
                    Row(Modifier.fillMaxWidth()) {
                        for (column in 0 until 7) {
                            val dayNumber = row * 7 + column - lead + 1
                            if (dayNumber !in 1..count) {
                                Box(Modifier.weight(1f).height(44.dp))
                            } else {
                                val date = month.atDay(dayNumber)
                                DayCell(
                                    date = date,
                                    today = today,
                                    selected = date == selected,
                                    doses = dosesOn(controller, date),
                                    onClick = { controller.selectedDate = date },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
                Text(
                    "Tap a day to skip doses.",
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 12.dp, top = 4.dp, bottom = 6.dp),
                )
            } else {
                val weekStart = selected.with(java.time.temporal.TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY))
                Row(Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
                    for (offset in 0..6) {
                        val date = weekStart.plusDays(offset.toLong())
                        val inRange = !date.isBefore(firstDay) && !date.isAfter(lastDay)
                        DayCell(
                            date = date,
                            today = today,
                            selected = date == selected,
                            doses = dosesOn(controller, date),
                            enabled = inRange,
                            onClick = {
                                controller.selectedDate = date
                                controller.month = YearMonth.from(date)
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }

    if (selected != today) {
        DayPlan(
            date = selected,
            doses = dosesOn(controller, selected),
            onSkip = onSkip,
            onUnskip = onUnskip,
        )
    }
}

private val orderedDays = java.time.DayOfWeek.entries

@Composable
private fun DayCell(
    date: LocalDate,
    today: LocalDate,
    selected: Boolean,
    doses: List<DoseItem>,
    enabled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val labelColor = when {
        selected -> scheme.onPrimary
        enabled -> scheme.onSurface
        else -> scheme.onSurface.copy(alpha = 0.38f)
    }
    Column(
        modifier = modifier
            .height(44.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick)
            .semantics { contentDescription = "$date, ${doses.size} doses" },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(
                    when {
                        selected -> scheme.primary
                        date == today -> scheme.primary.copy(alpha = 0.16f)
                        else -> androidx.compose.ui.graphics.Color.Transparent
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                date.dayOfMonth.toString(),
                style = MaterialTheme.typography.labelLarge,
                color = labelColor,
            )
        }
        DoseDot(doses)
    }
}

@Composable
private fun DoseDot(doses: List<DoseItem>) {
    if (doses.isEmpty()) return
    val color = when {
        doses.any { it.status == DoseStatus.MISSED } -> missedColor()
        doses.all { it.status == DoseStatus.TAKEN || it.status == DoseStatus.SKIPPED } -> takenColor()
        else -> MaterialTheme.colorScheme.primary
    }
    Box(
        Modifier
            .padding(top = 2.dp)
            .size(4.dp)
            .clip(CircleShape)
            .background(color),
    )
}

@Composable
private fun DayPlan(
    date: LocalDate,
    doses: List<DoseItem>,
    onSkip: (DoseItem) -> Unit,
    onUnskip: (DoseItem) -> Unit,
) {
    val open = doses.filter { it.isOpen() }
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(DayClock.formatDate(date), style = MaterialTheme.typography.titleMedium)
            if (doses.isEmpty()) {
                Text(
                    "Nothing scheduled.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                doses.sortedBy { it.scheduledAt }.forEach { dose ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(dose.name, style = MaterialTheme.typography.titleSmall)
                            Text(
                                DayClock.formatTime(dose.scheduledAt) + statusSuffix(dose),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        when (dose.status) {
                            DoseStatus.SKIPPED -> TextButton(onClick = { onUnskip(dose) }) { Text("Undo") }
                            DoseStatus.TAKEN -> Text("Taken", style = MaterialTheme.typography.labelLarge, color = takenColor())
                            DoseStatus.MISSED -> Text("Missed", style = MaterialTheme.typography.labelLarge, color = missedColor())
                            else -> TextButton(onClick = { onSkip(dose) }) { Text("Skip") }
                        }
                    }
                }
                if (open.isNotEmpty()) {
                    Button(
                        onClick = { open.forEach(onSkip) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(if (open.size == 1) "Skip this day" else "Skip all this day")
                    }
                }
            }
        }
    }
}

private fun dosesOn(controller: BoardController, date: LocalDate): List<DoseItem> =
    controller.span.filter { DayClock.dateOf(it.scheduledAt) == date }

private fun statusSuffix(dose: DoseItem): String = when (dose.status) {
    DoseStatus.SKIPPED -> " · Skipped"
    DoseStatus.TAKEN -> " · Taken"
    DoseStatus.MISSED -> " · Missed"
    else -> ""
}
