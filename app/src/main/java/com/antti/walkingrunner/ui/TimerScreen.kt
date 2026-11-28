package com.antti.walkingrunner.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.antti.walkingrunner.data.IntervalSettings
import com.antti.walkingrunner.model.Phase
import com.antti.walkingrunner.model.TimerState
import com.antti.walkingrunner.model.formatMmSs
import com.antti.walkingrunner.ui.theme.RunColor
import com.antti.walkingrunner.ui.theme.WalkColor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimerScreen(
    timerState: TimerState,
    settings: IntervalSettings,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("RunWalk Timer") },
                actions = {
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Filled.Settings, contentDescription = "Settings")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            IntervalChips(settings, onOpenSettings)

            Spacer(Modifier.weight(0.6f))

            IntervalRing(timerState, settings, modifier = Modifier.size(280.dp))

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                val cycleText = when {
                    timerState.phase == Phase.FINISHED -> "Workout complete"
                    timerState.totalCycles > 0 -> "Cycle ${timerState.cycle} of ${timerState.totalCycles}"
                    timerState.cycle > 0 -> "Cycle ${timerState.cycle}"
                    else -> "Run ${formatMmSs(settings.runMs)}, then walk ${formatMmSs(settings.walkMs)}"
                }
                Text(
                    text = cycleText,
                    style = MaterialTheme.typography.bodyLarge
                )
                if (timerState.totalCycles > 0 &&
                    (timerState.phase == Phase.RUN || timerState.phase == Phase.WALK)
                ) {
                    LinearProgressIndicator(
                        progress = { overallProgress(timerState, settings) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp)
                    )
                }
            }

            Spacer(Modifier.weight(1f))

            Controls(timerState, onStart, onPause, onResume, onStop)

            Text(
                text = "Voice and sounds use the media volume",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun IntervalChips(settings: IntervalSettings, onOpenSettings: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        AssistChip(
            onClick = onOpenSettings,
            label = { Text("Run ${formatMmSs(settings.runMs)}") },
            leadingIcon = {
                Box(
                    Modifier
                        .size(10.dp)
                        .background(RunColor, CircleShape)
                )
            }
        )
        AssistChip(
            onClick = onOpenSettings,
            label = { Text("Walk ${formatMmSs(settings.walkMs)}") },
            leadingIcon = {
                Box(
                    Modifier
                        .size(10.dp)
                        .background(WalkColor, CircleShape)
                )
            }
        )
        AssistChip(
            onClick = onOpenSettings,
            label = {
                Text(if (settings.cycles > 0) "Cycles ${settings.cycles}" else "Unlimited")
            }
        )
    }
}

@Composable
private fun IntervalRing(
    state: TimerState,
    settings: IntervalSettings,
    modifier: Modifier = Modifier
) {
    val phaseColor = when (state.phase) {
        Phase.RUN -> RunColor
        Phase.WALK -> WalkColor
        else -> MaterialTheme.colorScheme.outline
    }
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val progress = if (state.phaseTotalMs > 0) {
        (1f - state.remainingMs.toFloat() / state.phaseTotalMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = Stroke(width = 20.dp.toPx(), cap = StrokeCap.Round)
            val inset = stroke.width / 2f
            val arcSize = Size(size.width - stroke.width, size.height - stroke.width)
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = stroke
            )
            if (state.phase == Phase.RUN || state.phase == Phase.WALK) {
                drawArc(
                    color = phaseColor,
                    startAngle = -90f,
                    sweepAngle = 360f * progress,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = stroke
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            val phaseLabel = when (state.phase) {
                Phase.RUN -> "RUN"
                Phase.WALK -> "WALK"
                Phase.FINISHED -> "DONE"
                Phase.IDLE -> "READY"
            }
            Text(
                text = phaseLabel,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = phaseColor
            )
            val timeText = when (state.phase) {
                Phase.RUN, Phase.WALK -> formatMmSs(state.remainingMs)
                Phase.FINISHED -> "0:00"
                Phase.IDLE -> formatMmSs(settings.runMs)
            }
            Text(
                text = timeText,
                style = MaterialTheme.typography.displayLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = nextUpText(state, settings),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

private fun nextUpText(state: TimerState, settings: IntervalSettings): String {
    return when (state.phase) {
        Phase.RUN -> {
            val lastRun = settings.cycles > 0 && state.cycle >= settings.totalCycles
            if (lastRun) "Last interval, great job!" else "Next: walk ${formatMmSs(settings.walkMs)}"
        }
        Phase.WALK -> "Next: run ${formatMmSs(settings.runMs)}"
        Phase.FINISHED -> "Great job! Tap start to go again."
        Phase.IDLE -> "Tap start to begin"
    }
}

private fun overallProgress(state: TimerState, settings: IntervalSettings): Float {
    if (settings.cycles <= 0) return 0f
    val perCycleMs = (settings.runMs + settings.walkMs).toFloat()
    val totalMs = perCycleMs * settings.cycles
    val completedCyclesMs = (state.cycle - 1) * perCycleMs
    val inCycleMs = when (state.phase) {
        Phase.RUN -> settings.runMs - state.remainingMs
        Phase.WALK -> settings.runMs + (settings.walkMs - state.remainingMs)
        else -> 0L
    }
    val elapsed = completedCyclesMs + inCycleMs
    return (elapsed / totalMs).coerceIn(0f, 1f)
}

@Composable
private fun Controls(
    state: TimerState,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        when {
            state.running && state.paused -> {
                Button(onClick = onResume, modifier = Modifier.weight(1.5f)) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(Modifier.size(8.dp))
                    Text("Resume")
                }
                OutlinedButton(onClick = onStop, modifier = Modifier.weight(1f)) {
                    Icon(StopIcon, contentDescription = null)
                    Spacer(Modifier.size(8.dp))
                    Text("Stop")
                }
            }
            state.running -> {
                Button(onClick = onPause, modifier = Modifier.weight(1.5f)) {
                    Icon(PauseIcon, contentDescription = null)
                    Spacer(Modifier.size(8.dp))
                    Text("Pause")
                }
                OutlinedButton(onClick = onStop, modifier = Modifier.weight(1f)) {
                    Icon(StopIcon, contentDescription = null)
                    Spacer(Modifier.size(8.dp))
                    Text("Stop")
                }
            }
            else -> {
                val label = if (state.phase == Phase.FINISHED) "Start again" else "Start"
                Button(onClick = onStart, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(Modifier.size(8.dp))
                    Text(label)
                }
            }
        }
    }
}
