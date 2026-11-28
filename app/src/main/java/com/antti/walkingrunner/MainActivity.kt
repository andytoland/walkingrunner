package com.antti.walkingrunner

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.antti.walkingrunner.data.SettingsRepository
import com.antti.walkingrunner.service.IntervalService
import com.antti.walkingrunner.ui.TimerScreen
import com.antti.walkingrunner.ui.SettingsDialog
import com.antti.walkingrunner.ui.theme.WalkingRunnerTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestNotificationPermissionIfNeeded()
        val repository = SettingsRepository(this)
        setContent {
            WalkingRunnerTheme {
                WalkRunApp(repository)
            }
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                REQUEST_NOTIFICATIONS
            )
        }
    }

    private companion object {
        const val REQUEST_NOTIFICATIONS = 100
    }
}

@Composable
fun WalkRunApp(repository: SettingsRepository) {
    val context = LocalContext.current
    val timerState by IntervalService.state.collectAsState()
    var settings by remember { mutableStateOf(repository.load()) }
    var showSettings by remember { mutableStateOf(false) }

    fun serviceIntent(action: String): Intent =
        Intent(context, IntervalService::class.java).setAction(action)

    TimerScreen(
        timerState = timerState,
        settings = settings,
        onStart = {
            ContextCompat.startForegroundService(context, serviceIntent(IntervalService.ACTION_START))
        },
        onPause = { context.startService(serviceIntent(IntervalService.ACTION_PAUSE)) },
        onResume = { context.startService(serviceIntent(IntervalService.ACTION_RESUME)) },
        onStop = { context.startService(serviceIntent(IntervalService.ACTION_STOP)) },
        onOpenSettings = { showSettings = true }
    )

    if (showSettings) {
        SettingsDialog(
            settings = settings,
            onDismiss = { showSettings = false },
            onSave = {
                settings = it
                repository.save(it)
                showSettings = false
            }
        )
    }
}
