package com.example.medplan.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.medplan.data.DayClock
import com.example.medplan.data.Instruction
import com.example.medplan.data.MedPlanStore
import com.example.medplan.data.WeekMask
import com.example.medplan.worker.ReconcileScheduler
import java.time.DayOfWeek

private data class TimePreset(val label: String, val minutes: Int)

private val timePresets = listOf(
    TimePreset("Morning", 8 * 60),
    TimePreset("Noon", 12 * 60),
    TimePreset("Evening", 18 * 60),
    TimePreset("Bedtime", 22 * 60),
)

private val strengthPresets = listOf("5 mg", "10 mg", "20 mg", "1 tablet")

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddMedicationSheet(onSaved: () -> Unit) {
    val context = LocalContext.current
    var name by remember { mutableStateOf("") }
    var strength by remember { mutableStateOf("") }
    var addStrength by remember { mutableStateOf(false) }
    var instruction by remember { mutableStateOf(Instruction.NONE) }
    var days by remember { mutableIntStateOf(WeekMask.ALL) }
    var trackSupply by remember { mutableStateOf(false) }
    var quantity by remember { mutableStateOf("30") }
    var warnAt by remember { mutableIntStateOf(3) }
    val times = remember { listOf(8 * 60).toMutableStateList() }
    var addingTime by remember { mutableStateOf(false) }
    var editingMinute by remember { mutableStateOf<Int?>(null) }
    val everyDay = (days and WeekMask.ALL) == WeekMask.ALL
    val canSave = name.isNotBlank() && times.isNotEmpty() && (days and WeekMask.ALL) != 0

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("Add a medicine", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Name it and pick when. Morning is already selected.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        OutlinedTextField(
            value = name,
            onValueChange = { name = it.take(48) },
            label = { Text("Name") },
            placeholder = { Text("Vitamin D") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Text("When", style = MaterialTheme.typography.titleMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            timePresets.forEach { preset ->
                val selected = preset.minutes in times
                FilterChip(
                    selected = selected,
                    onClick = { times.toggle(preset.minutes) },
                    label = { Text(preset.label) },
                    colors = choiceColors(),
                    border = choiceBorder(selected),
                )
            }
        }
        if (times.isEmpty()) {
            Text("Pick at least one time.", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        } else {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                times.sorted().forEach { minute ->
                    TimeChip(
                        label = DayClock.formatMinutes(minute),
                        onEdit = { editingMinute = minute },
                        onRemove = { times.remove(minute) },
                    )
                }
            }
        }
        TextButton(onClick = { addingTime = true }, modifier = Modifier.height(36.dp)) { Text("Different time") }
        OptionSwitch(
            label = "Strength",
            checked = addStrength,
            onCheckedChange = { on ->
                addStrength = on
                if (!on) strength = ""
            },
        )
        if (addStrength) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                strengthPresets.forEach { preset ->
                    val selected = strength.equals(preset, ignoreCase = true)
                    OptionSwitch(
                        label = preset,
                        checked = selected,
                        onCheckedChange = { on -> strength = if (on) preset else "" },
                    )
                }
            }
            OutlinedTextField(
                value = strength,
                onValueChange = { strength = it.take(24) },
                label = { Text("Or type a strength") },
                placeholder = { Text("20 mg") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        OptionSwitch(
            label = "Every day",
            detail = if (everyDay) null else WeekMask.label(days),
            checked = everyDay,
            onCheckedChange = { on ->
                days = if (on) WeekMask.ALL else WeekMask.WEEKDAYS
            },
        )
        if (!everyDay) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                DayOfWeek.entries.forEach { day ->
                    val bit = WeekMask.bit(day)
                    val selected = (days and bit) != 0
                    OptionSwitch(
                        label = WeekMask.name(day),
                        checked = selected,
                        onCheckedChange = { on ->
                            val next = if (on) days or bit else days and bit.inv()
                            if ((next and WeekMask.ALL) != 0) days = next and WeekMask.ALL
                        },
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = { days = WeekMask.WEEKDAYS }) { Text("Weekdays") }
                TextButton(onClick = { days = WeekMask.WEEKENDS }) { Text("Weekends") }
            }
        }
        OptionSwitch(
            label = "Track pills",
            detail = "Warns you when you're running low",
            checked = trackSupply,
            onCheckedChange = { on ->
                trackSupply = on
                if (on && quantity.isBlank()) quantity = "30"
            },
        )
        if (trackSupply) {
            OutlinedTextField(
                value = quantity,
                onValueChange = { quantity = it.filter(Char::isDigit).take(3) },
                label = { Text("How many you have") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Warn me at", modifier = Modifier.weight(1f))
                TextButton(onClick = { warnAt = (warnAt - 1).coerceAtLeast(1) }, enabled = warnAt > 1) { Text("−") }
                Text(warnAt.toString(), style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = { warnAt = (warnAt + 1).coerceAtMost(30) }, enabled = warnAt < 30) { Text("+") }
            }
        }
        Text("With food", style = MaterialTheme.typography.titleMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Instruction.entries.forEach { item ->
                val selected = instruction == item
                FilterChip(
                    selected = selected,
                    onClick = { instruction = item },
                    label = { Text(item.label ?: "No preference") },
                    colors = choiceColors(),
                    border = choiceBorder(selected),
                )
            }
        }
        if (canSave) {
            Text(
                times.sorted().joinToString { DayClock.formatMinutes(it) } + " · " + WeekMask.label(days),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Button(
            onClick = {
                MedPlanStore(context).addMedication(
                    name = name,
                    strength = if (addStrength) strength else "",
                    instruction = instruction,
                    quantityOnHand = if (trackSupply) quantity.toIntOrNull() else null,
                    times = times.toList(),
                    daysMask = days,
                    lowSupplyAt = warnAt,
                )
                ReconcileScheduler.enqueue(context)
                onSaved()
            },
            enabled = canSave,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
        ) {
            Text("Save medicine")
        }
    }

    val editing = editingMinute
    if (addingTime || editing != null) {
        TimePickerDialog(
            title = if (editing != null) "Change time" else "Add a time",
            confirmLabel = if (editing != null) "Save" else "Add",
            initialHour = (editing ?: 9 * 60) / 60,
            initialMinute = (editing ?: 0) % 60,
            onDismiss = {
                addingTime = false
                editingMinute = null
            },
            onConfirm = { hour, minute ->
                val total = hour * 60 + minute
                if (editing != null) times.remove(editing)
                if (total !in times) times.add(total)
                times.sortInPlace()
                addingTime = false
                editingMinute = null
            },
        )
    }
}

@Composable
private fun OptionSwitch(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    detail: String? = null,
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (checked) scheme.primaryContainer else Color.Transparent)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(horizontal = 12.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                label,
                style = MaterialTheme.typography.bodyLarge,
                color = if (checked) scheme.onPrimaryContainer else scheme.onSurface,
            )
            if (detail != null) {
                Text(
                    detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (checked) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                )
            }
        }
        Switch(checked = checked, onCheckedChange = null)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun choiceColors() = FilterChipDefaults.filterChipColors(
    containerColor = MaterialTheme.colorScheme.surface,
    labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
    selectedContainerColor = MaterialTheme.colorScheme.primary,
    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun choiceBorder(selected: Boolean) = FilterChipDefaults.filterChipBorder(
    enabled = true,
    selected = selected,
    borderColor = MaterialTheme.colorScheme.outline,
    selectedBorderColor = MaterialTheme.colorScheme.primary,
    borderWidth = 1.dp,
    selectedBorderWidth = 0.dp,
)

@Composable
private fun TimeChip(label: String, onEdit: () -> Unit, onRemove: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.primary)
            .clickable(onClick = onEdit)
            .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.titleMedium,
            fontFamily = FontFamily.Serif,
            color = MaterialTheme.colorScheme.onPrimary,
        )
        Icon(
            Icons.Filled.Close,
            contentDescription = "Remove $label",
            tint = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .padding(start = 4.dp)
                .size(28.dp)
                .clip(RoundedCornerShape(50))
                .clickable(onClick = onRemove)
                .padding(4.dp),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimePickerDialog(
    title: String,
    confirmLabel: String,
    initialHour: Int,
    initialMinute: Int,
    onDismiss: () -> Unit,
    onConfirm: (hour: Int, minute: Int) -> Unit,
) {
    val state = rememberTimePickerState(initialHour = initialHour, initialMinute = initialMinute, is24Hour = false)
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = { onConfirm(state.hour, state.minute) }) { Text(confirmLabel) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        title = { Text(title) },
        text = { TimePicker(state = state) },
    )
}

private fun SnapshotStateList<Int>.toggle(minute: Int) {
    if (minute in this) remove(minute) else add(minute)
    sortInPlace()
}

private fun SnapshotStateList<Int>.sortInPlace() {
    val sorted = toList().sorted()
    clear()
    addAll(sorted)
}
