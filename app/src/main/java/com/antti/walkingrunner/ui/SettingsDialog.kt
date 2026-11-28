package com.antti.walkingrunner.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.antti.walkingrunner.data.IntervalSettings

private const val SECONDS_STEP = 5
private const val MIN_SECONDS = 5
private const val MAX_SECONDS = 55
private const val MAX_MINUTES = 120
private const val MAX_CYCLES = 50

@Composable
fun SettingsDialog(
    settings: IntervalSettings,
    onDismiss: () -> Unit,
    onSave: (IntervalSettings) -> Unit
) {
    val runMinutes = remember { mutableIntStateOf((settings.runMs / 60_000L).toInt()) }
    val runSeconds = remember { mutableIntStateOf(((settings.runMs % 60_000L) / 1000L).toInt()) }
    val walkMinutes = remember { mutableIntStateOf((settings.walkMs / 60_000L).toInt()) }
    val walkSeconds = remember { mutableIntStateOf(((settings.walkMs % 60_000L) / 1000L).toInt()) }
    val cycles = remember { mutableIntStateOf(settings.cycles) }
    val voice = remember { mutableStateOf(settings.voiceEnabled) }
    val beeps = remember { mutableStateOf(settings.beepsEnabled) }

    val runMs = (runMinutes.intValue * 60L + runSeconds.intValue) * 1000L
    val walkMs = (walkMinutes.intValue * 60L + walkSeconds.intValue) * 1000L
    val valid = runMs >= MIN_SECONDS * 1000L && walkMs >= MIN_SECONDS * 1000L

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    onSave(
                        IntervalSettings(
                            runMs = runMs,
                            walkMs = walkMs,
                            cycles = cycles.intValue,
                            voiceEnabled = voice.value,
                            beepsEnabled = beeps.value
                        )
                    )
                },
                enabled = valid
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
        title = { Text("Intervals") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                SectionLabel("Run interval")
                StepperRow(
                    label = "Minutes",
                    valueText = "${runMinutes.intValue}",
                    onMinus = { if (runMinutes.intValue > 0) runMinutes.intValue-- },
                    onPlus = { if (runMinutes.intValue < MAX_MINUTES) runMinutes.intValue++ },
                    minusEnabled = runMinutes.intValue > 0,
                    plusEnabled = runMinutes.intValue < MAX_MINUTES
                )
                StepperRow(
                    label = "Seconds",
                    valueText = "${runSeconds.intValue}",
                    onMinus = { if (runSeconds.intValue > MIN_SECONDS) runSeconds.intValue -= SECONDS_STEP },
                    onPlus = { if (runSeconds.intValue < MAX_SECONDS) runSeconds.intValue += SECONDS_STEP },
                    minusEnabled = runSeconds.intValue > MIN_SECONDS,
                    plusEnabled = runSeconds.intValue < MAX_SECONDS
                )

                SectionLabel("Walk interval")
                StepperRow(
                    label = "Minutes",
                    valueText = "${walkMinutes.intValue}",
                    onMinus = { if (walkMinutes.intValue > 0) walkMinutes.intValue-- },
                    onPlus = { if (walkMinutes.intValue < MAX_MINUTES) walkMinutes.intValue++ },
                    minusEnabled = walkMinutes.intValue > 0,
                    plusEnabled = walkMinutes.intValue < MAX_MINUTES
                )
                StepperRow(
                    label = "Seconds",
                    valueText = "${walkSeconds.intValue}",
                    onMinus = { if (walkSeconds.intValue > MIN_SECONDS) walkSeconds.intValue -= SECONDS_STEP },
                    onPlus = { if (walkSeconds.intValue < MAX_SECONDS) walkSeconds.intValue += SECONDS_STEP },
                    minusEnabled = walkSeconds.intValue > MIN_SECONDS,
                    plusEnabled = walkSeconds.intValue < MAX_SECONDS
                )

                SectionLabel("Cycles")
                StepperRow(
                    label = "Run + walk repeats",
                    valueText = if (cycles.intValue == 0) "Unlimited" else "${cycles.intValue}",
                    onMinus = { if (cycles.intValue > 0) cycles.intValue-- },
                    onPlus = { if (cycles.intValue < MAX_CYCLES) cycles.intValue++ },
                    minusEnabled = cycles.intValue > 0,
                    plusEnabled = cycles.intValue < MAX_CYCLES
                )
                Text(
                    text = "0 means unlimited, stop manually when done.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                HorizontalDivider(Modifier.padding(vertical = 8.dp))
                SwitchRow("Voice announcements", voice.value) { voice.value = it }
                SwitchRow("Sound cues (chimes and ticks)", beeps.value) { beeps.value = it }
            }
        }
    )
}

@Composable
private fun SectionLabel(text: String) {
    Spacer(Modifier.height(8.dp))
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold
    )
}

@Composable
private fun StepperRow(
    label: String,
    valueText: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    minusEnabled: Boolean,
    plusEnabled: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f)
        )
        IconButton(onClick = onMinus, enabled = minusEnabled) {
            Icon(MinusIcon, contentDescription = "Decrease")
        }
        Text(
            text = valueText,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(88.dp)
        )
        IconButton(onClick = onPlus, enabled = plusEnabled) {
            Icon(Icons.Filled.Add, contentDescription = "Increase")
        }
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f)
        )
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
