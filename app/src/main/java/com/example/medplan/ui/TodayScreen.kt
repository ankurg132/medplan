package com.example.medplan.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.medplan.alarm.isOpen
import com.example.medplan.data.DayClock
import com.example.medplan.data.DayPart
import com.example.medplan.data.DoseItem
import com.example.medplan.data.DoseStatus
import com.example.medplan.data.Medicine
import com.example.medplan.data.WeekMask
import com.example.medplan.ui.theme.missedColor
import com.example.medplan.ui.theme.takenColor
import java.time.LocalDate

@Composable
fun TodayScreen(
    controller: BoardController,
    focusId: Long,
    onTaken: (DoseItem) -> Unit,
    onSnooze: (DoseItem) -> Unit,
    onSkip: (DoseItem) -> Unit,
    onUnskip: (DoseItem) -> Unit,
    onDelete: (Medicine) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val doses = controller.doses
    val taken = doses.count { it.status == DoseStatus.TAKEN }
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(scheme.primary.copy(alpha = 0.16f), scheme.primary.copy(alpha = 0.02f)),
                    ),
                )
                .padding(20.dp),
        ) {
            Row(verticalAlignment = Alignment.Top) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        DayClock.greeting(controller.now),
                        style = MaterialTheme.typography.labelLarge,
                        color = scheme.onSurfaceVariant,
                    )
                    Text(DayClock.formatDate(LocalDate.now()), style = MaterialTheme.typography.headlineMedium)
                    Text(
                        if (doses.isEmpty()) "No doses today" else "$taken of ${doses.size} taken",
                        style = MaterialTheme.typography.bodyLarge,
                        color = scheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Outlined.Settings, contentDescription = "Settings")
                    }
                    DayRing(taken = taken, total = doses.size)
                }
            }
        }
        PlanCalendar(controller, onSkip, onUnskip)
        val low = controller.medicines.filter { medicine ->
            val left = medicine.quantityOnHand
            left != null && left <= medicine.lowSupplyAt
        }
        if (low.isNotEmpty()) {
            Surface(
                color = missedColor().copy(alpha = 0.16f),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    low.joinToString { "${it.name} · ${it.quantityOnHand} left" },
                    modifier = Modifier.padding(16.dp),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        HeroCard(
            doses = doses,
            now = controller.now,
            focusId = focusId,
            onTaken = onTaken,
            onSnooze = onSnooze,
            onSkip = onSkip,
        )
        if (doses.isEmpty() && controller.medicines.isEmpty()) {
            EmptyState()
        } else {
            sections(doses).forEach { (part, items) ->
                Text(
                    part.title,
                    style = MaterialTheme.typography.labelLarge,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp, start = 4.dp),
                )
                items.forEach { dose ->
                    DoseCard(dose, controller.now, onTaken, onSnooze, onSkip)
                }
            }
        }
        if (controller.medicines.isNotEmpty()) {
            Text(
                "Your medicines",
                style = MaterialTheme.typography.labelLarge,
                color = scheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp, start = 4.dp),
            )
            controller.medicines.forEach { medicine ->
                MedicineRow(medicine, onDelete)
            }
        }
        Text(
            "A personal reminder. Not medical advice.",
            style = MaterialTheme.typography.bodySmall,
            color = scheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, bottom = 8.dp),
        )
    }
}

@Composable
private fun DayRing(taken: Int, total: Int) {
    val fraction = if (total == 0) 0f else taken / total.toFloat()
    val animated by animateFloatAsState(targetValue = fraction, label = "dayRing")
    val track = MaterialTheme.colorScheme.surfaceVariant
    val color = MaterialTheme.colorScheme.primary
    Canvas(
        modifier = Modifier
            .size(84.dp)
            .semantics { contentDescription = "$taken of $total taken" },
    ) {
        val stroke = 8.dp.toPx()
        val inset = stroke / 2f
        val arcSize = Size(size.width - stroke, size.height - stroke)
        val topLeft = Offset(inset, inset)
        drawArc(track, 0f, 360f, false, topLeft, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
        if (animated > 0f) {
            drawArc(color, -90f, 360f * animated, false, topLeft, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
        }
    }
}

@Composable
private fun HeroCard(
    doses: List<DoseItem>,
    now: Long,
    focusId: Long,
    onTaken: (DoseItem) -> Unit,
    onSnooze: (DoseItem) -> Unit,
    onSkip: (DoseItem) -> Unit,
) {
    val hero = heroDose(doses, now, focusId)
    val allDone = doses.isNotEmpty() && doses.all { it.status == DoseStatus.TAKEN || it.status == DoseStatus.SKIPPED }
    when {
        hero != null -> {
            val due = hero.status == DoseStatus.DUE || (hero.status == DoseStatus.PENDING && hero.scheduledAt <= now)
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = if (due) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        if (due) "Due now" else "Next up",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(hero.name, style = MaterialTheme.typography.headlineMedium)
                    if (hero.detail().isNotBlank()) {
                        Text(hero.detail(), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(
                        if (due) DayClock.formatTime(hero.scheduledAt) else DayClock.countdown(now, hero.scheduledAt),
                        style = MaterialTheme.typography.headlineLarge,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                        Button(onClick = { onTaken(hero) }) { Text("Taken") }
                        if (due) {
                            FilledTonalButton(onClick = { onSnooze(hero) }) { Text("Snooze 10m") }
                        }
                        TextButton(onClick = { onSkip(hero) }) { Text("Skip") }
                    }
                }
            }
        }
        allDone -> {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = takenColor().copy(alpha = 0.14f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(20.dp)) {
                    Text("All set for today", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "Every dose is checked off.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun DoseCard(
    dose: DoseItem,
    now: Long,
    onTaken: (DoseItem) -> Unit,
    onSnooze: (DoseItem) -> Unit,
    onSkip: (DoseItem) -> Unit,
) {
    val due = dose.status == DoseStatus.DUE || (dose.status == DoseStatus.PENDING && dose.scheduledAt <= now && now < dose.windowEnd)
    val color = when (dose.status) {
        DoseStatus.DUE -> MaterialTheme.colorScheme.primaryContainer
        DoseStatus.TAKEN -> takenColor().copy(alpha = 0.12f)
        DoseStatus.MISSED -> missedColor().copy(alpha = 0.14f)
        else -> MaterialTheme.colorScheme.surface
    }
    Surface(shape = RoundedCornerShape(20.dp), color = color, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    DayClock.formatTime(dose.scheduledAt),
                    style = MaterialTheme.typography.titleLarge,
                    fontFamily = FontFamily.Serif,
                )
                Text(dose.name, style = MaterialTheme.typography.titleMedium)
                if (dose.detail().isNotBlank()) {
                    Text(dose.detail(), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(
                    dose.statusLabel(now),
                    style = MaterialTheme.typography.labelLarge,
                    color = when (dose.status) {
                        DoseStatus.TAKEN -> takenColor()
                        DoseStatus.MISSED -> missedColor()
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            if (dose.status == DoseStatus.TAKEN) {
                Icon(Icons.Outlined.Check, contentDescription = "Taken", tint = takenColor())
            } else if (dose.isOpen()) {
                Column(horizontalAlignment = Alignment.End) {
                    TextButton(onClick = { onTaken(dose) }) { Text("Taken") }
                    if (due) TextButton(onClick = { onSnooze(dose) }) { Text("Snooze") }
                    TextButton(onClick = { onSkip(dose) }) { Text("Skip") }
                }
            }
        }
    }
}

@Composable
private fun MedicineRow(medicine: Medicine, onDelete: (Medicine) -> Unit) {
    Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(medicine.name, style = MaterialTheme.typography.titleMedium)
                val times = medicine.times.joinToString(" · ") { DayClock.formatMinutes(it) }
                val headline = listOf(medicine.strength, times)
                    .filter { it.isNotBlank() }
                    .joinToString(" · ")
                if (headline.isNotBlank()) {
                    Text(headline, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                val details = listOfNotNull(
                    medicine.daysMask
                        .takeIf { (it and WeekMask.ALL) != WeekMask.ALL }
                        ?.let { WeekMask.label(it) },
                    medicine.quantityOnHand?.let { "$it left" },
                )
                if (details.isNotEmpty()) {
                    Text(
                        details.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            IconButton(onClick = { onDelete(medicine) }) {
                Icon(Icons.Outlined.Delete, contentDescription = "Remove ${medicine.name}")
            }
        }
    }
}

@Composable
private fun EmptyState() {
    Surface(shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(24.dp)) {
            Text("Nothing scheduled", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Add a medicine and pick when you take it.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}

private fun heroDose(doses: List<DoseItem>, now: Long, focusId: Long): DoseItem? {
    if (focusId > 0) {
        doses.firstOrNull { it.id == focusId && it.isOpen() }?.let { return it }
    }
    doses.filter { it.status == DoseStatus.DUE || (it.status == DoseStatus.PENDING && it.scheduledAt <= now && now < it.windowEnd) }
        .minByOrNull { it.scheduledAt }
        ?.let { return it }
    return doses.filter { it.status == DoseStatus.PENDING && it.scheduledAt > now }.minByOrNull { it.scheduledAt }
}

private fun sections(doses: List<DoseItem>): List<Pair<DayPart, List<DoseItem>>> {
    val groups = mutableListOf<Pair<DayPart, MutableList<DoseItem>>>()
    doses.sortedBy { it.scheduledAt }.forEach { dose ->
        val part = DayPart.fromMinutes(DayClock.minutesOf(dose.scheduledAt))
        val last = groups.lastOrNull()
        if (last == null || last.first != part) {
            groups += part to mutableListOf(dose)
        } else {
            last.second += dose
        }
    }
    return groups
}

private fun DoseItem.statusLabel(now: Long): String = when (status) {
    DoseStatus.TAKEN -> "Taken"
    DoseStatus.MISSED -> "Missed"
    DoseStatus.SKIPPED -> "Skipped"
    DoseStatus.DUE -> "Due now"
    DoseStatus.PENDING -> if (scheduledAt <= now) "Due now" else DayClock.countdown(now, scheduledAt)
}
