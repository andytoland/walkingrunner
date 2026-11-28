package com.antti.walkingrunner.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.antti.walkingrunner.MainActivity
import com.antti.walkingrunner.R
import com.antti.walkingrunner.data.SettingsRepository
import com.antti.walkingrunner.model.Phase
import com.antti.walkingrunner.model.TimerState
import com.antti.walkingrunner.model.formatMmSs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * Foreground service that drives the run/walk interval engine.
 *
 * It keeps running (and speaking/beeping) while the screen is off or the app
 * is in the background, and shows an ongoing notification with the remaining
 * time, plus Pause and Stop actions.
 *
 * Audible cues are short CC0 sample sounds (Kenney Interface Sounds) played
 * through a SoundPool; voice announcements use the device text-to-speech engine.
 */
class IntervalService : Service() {

    private lateinit var repo: SettingsRepository
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private var engineJob: Job? = null
    private var finishJob: Job? = null

    private var engineActive = false
    private var paused = false
    private var currentPhase = Phase.IDLE
    private var cycle = 0
    private var remainingMs = 0L
    private var phaseTotalMs = 0L
    private var phaseEndElapsed = 0L
    private var lastBeepSecond = -1
    private var lastNotifiedSecond = -1

    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var soundPool: SoundPool? = null
    private var soundRun = 0
    private var soundWalk = 0
    private var soundTick = 0
    private var soundFinish = 0
    private var vibrator: Vibrator? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var notificationBuilder: NotificationCompat.Builder? = null
    private var notificationManager: NotificationManager? = null

    override fun onCreate() {
        super.onCreate()
        repo = SettingsRepository(this)
        notificationManager = getSystemService(NotificationManager::class.java)
        createChannel()
        initAudioAndVibration()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> startEngine()
            ACTION_PAUSE -> if (engineActive && !paused) {
                paused = true
                publishState()
                updateNotification()
            }
            ACTION_RESUME -> if (engineActive && paused) {
                phaseEndElapsed = SystemClock.elapsedRealtime() + remainingMs
                paused = false
                publishState()
                updateNotification()
            }
            ACTION_STOP -> if (engineActive) stopEngine()
        }
        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        engineJob?.cancel()
        finishJob?.cancel()
        scope.cancel()
        releaseWakeLock()
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) {
        }
        try {
            soundPool?.release()
        } catch (_: Exception) {
        }
        engineActive = false
        super.onDestroy()
    }

    // ---------------------------------------------------------------------
    // Engine
    // ---------------------------------------------------------------------

    private fun startEngine() {
        if (engineActive) return

        val settings = repo.load()
        if (settings.runMs < MIN_PHASE_MS || settings.walkMs < MIN_PHASE_MS) return
        runSettings = settings

        finishJob?.cancel()
        engineActive = true
        paused = false
        cycle = 1

        acquireWakeLock()
        startForegroundNotification()
        startPhase(Phase.RUN)

        engineJob?.cancel()
        engineJob = scope.launch { tickerLoop() }
    }

    private fun startPhase(phase: Phase) {
        currentPhase = phase
        phaseTotalMs = if (phase == Phase.RUN) runSettings.runMs else runSettings.walkMs
        remainingMs = phaseTotalMs
        phaseEndElapsed = SystemClock.elapsedRealtime() + phaseTotalMs
        lastBeepSecond = -1
        publishState()
        announcePhaseStart(phase)
        updateNotification()
    }

    private suspend fun tickerLoop() {
        while (engineActive) {
            delay(TICK_MS)
            if (paused) continue

            val remaining = phaseEndElapsed - SystemClock.elapsedRealtime()
            if (remaining <= 0L) {
                remainingMs = 0L
                publishState()
                advancePhase()
                continue
            }

            remainingMs = remaining
            val secondRemaining = ((remaining + 999L) / 1000L).toInt()

            if (runSettings.beepsEnabled && secondRemaining in 1..3 && secondRemaining != lastBeepSecond) {
                lastBeepSecond = secondRemaining
                playCue(soundTick)
            }

            publishState()

            if (secondRemaining != lastNotifiedSecond) {
                lastNotifiedSecond = secondRemaining
                updateNotification()
            }
        }
    }

    private fun advancePhase() {
        if (currentPhase == Phase.RUN) {
            startPhase(Phase.WALK)
        } else {
            val finished = runSettings.cycles > 0 && cycle >= runSettings.cycles
            if (finished) {
                finishWorkout()
            } else {
                cycle++
                startPhase(Phase.RUN)
            }
        }
    }

    private fun finishWorkout() {
        engineActive = false
        paused = false
        currentPhase = Phase.FINISHED
        remainingMs = 0L
        phaseTotalMs = 0L
        engineJob?.cancel()
        engineJob = null
        releaseWakeLock()

        vibrate(400L)
        playCue(soundFinish)
        speak("Workout complete")

        publishState()
        updateNotification()

        // Stay alive a few seconds so the announcement can finish playing,
        // then remove the notification and stop.
        finishJob = scope.launch {
            delay(5000L)
            stopSelfAndRemoveNotification()
        }
    }

    private fun stopEngine() {
        engineJob?.cancel()
        engineJob = null
        finishJob?.cancel()
        finishJob = null
        engineActive = false
        paused = false
        currentPhase = Phase.IDLE
        remainingMs = 0L
        phaseTotalMs = 0L
        cycle = 0
        publishState()
        releaseWakeLock()
        stopSelfAndRemoveNotification()
    }

    private fun stopSelfAndRemoveNotification() {
        notificationManager?.cancel(NOTIFICATION_ID)
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun publishState() {
        _state.value = TimerState(
            running = engineActive,
            paused = paused,
            phase = currentPhase,
            remainingMs = remainingMs,
            phaseTotalMs = phaseTotalMs,
            cycle = cycle,
            totalCycles = runSettings.cycles
        )
    }

    // ---------------------------------------------------------------------
    // Sound and vibration
    // ---------------------------------------------------------------------

    private fun initAudioAndVibration() {
        soundPool = SoundPool.Builder()
            .setMaxStreams(2)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .build()
        soundPool?.let { pool ->
            soundRun = pool.load(this, R.raw.cue_run, 1)
            soundWalk = pool.load(this, R.raw.cue_walk, 1)
            soundTick = pool.load(this, R.raw.cue_tick, 1)
            soundFinish = pool.load(this, R.raw.cue_finish, 1)
        }
        vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (getSystemService(VibratorManager::class.java) as VibratorManager).defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(VIBRATOR_SERVICE) as Vibrator
        }
        tts = TextToSpeech(this) { status ->
            ttsReady = status == TextToSpeech.SUCCESS
            if (ttsReady) {
                val result = tts?.setLanguage(Locale.getDefault())
                if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                    // Fall back to English if the device language is unavailable.
                    val fallback = tts?.setLanguage(Locale.US)
                    ttsReady = fallback != TextToSpeech.LANG_MISSING_DATA &&
                        fallback != TextToSpeech.LANG_NOT_SUPPORTED
                }
            }
        }
    }

    /** Plays one of the bundled cue samples if sound cues are enabled. */
    private fun playCue(soundId: Int) {
        if (runSettings.beepsEnabled && soundId != 0) {
            try {
                soundPool?.play(soundId, 1f, 1f, 1, 0, 1f)
            } catch (_: Exception) {
            }
        }
    }

    private fun announcePhaseStart(phase: Phase) {
        when (phase) {
            Phase.RUN -> {
                vibrate(300L)
                playCue(soundRun)
                speak("Start running")
            }
            Phase.WALK -> {
                vibrate(150L)
                playCue(soundWalk)
                speak("Start walking")
            }
            else -> Unit
        }
    }

    private fun speak(text: String) {
        if (runSettings.voiceEnabled && ttsReady) {
            try {
                tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, text)
            } catch (_: Exception) {
            }
        }
    }

    private fun vibrate(durationMs: Long) {
        try {
            vibrator?.vibrate(
                VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE)
            )
        } catch (_: Exception) {
        }
    }

    // ---------------------------------------------------------------------
    // Notification
    // ---------------------------------------------------------------------

    private fun createChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.channel_description)
            setShowBadge(false)
        }
        notificationManager?.createNotificationChannel(channel)
    }

    private fun contentPendingIntent(): PendingIntent =
        PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

    private fun actionPendingIntent(action: String): PendingIntent =
        PendingIntent.getService(
            this,
            action.hashCode(),
            Intent(this, IntervalService::class.java).setAction(action),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

    private fun startForegroundNotification() {
        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_timer)
            .setOnlyAlertOnce(true)
            .setOngoing(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setContentIntent(contentPendingIntent())
            .setContentTitle(getString(R.string.app_name))
            .setContentText("")
        notificationBuilder = builder
        val notification = builder.build()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun updateNotification() {
        val builder = notificationBuilder ?: return
        val cycleText = if (runSettings.cycles > 0) {
            "Cycle $cycle of ${runSettings.cycles}"
        } else {
            "Cycle $cycle"
        }
        when {
            currentPhase == Phase.FINISHED -> {
                builder.setContentTitle("Workout complete!")
                builder.setContentText("Great job, see you next time.")
                builder.clearActions()
            }
            currentPhase == Phase.RUN || currentPhase == Phase.WALK -> {
                val phaseName = if (currentPhase == Phase.RUN) "Run" else "Walk"
                val title = if (paused) {
                    "$phaseName paused at ${formatMmSs(remainingMs)}"
                } else {
                    "$phaseName - ${formatMmSs(remainingMs)} left"
                }
                builder.setContentTitle(title)
                builder.setContentText(cycleText)
                builder.clearActions()
                builder.addAction(0, "Stop", actionPendingIntent(ACTION_STOP))
                if (paused) {
                    builder.addAction(0, "Resume", actionPendingIntent(ACTION_RESUME))
                } else {
                    builder.addAction(0, "Pause", actionPendingIntent(ACTION_PAUSE))
                }
            }
            else -> return
        }
        notificationManager?.notify(NOTIFICATION_ID, builder.build())
    }

    // ---------------------------------------------------------------------
    // Wake lock
    // ---------------------------------------------------------------------

    private fun acquireWakeLock() {
        if (wakeLock?.isHeld == true) return
        val powerManager = getSystemService(PowerManager::class.java)
        wakeLock = powerManager.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "walkingrunner:interval_timer"
        ).apply {
            setReferenceCounted(false)
            acquire(MAX_WAKE_MS)
        }
    }

    private fun releaseWakeLock() {
        if (wakeLock?.isHeld == true) {
            try {
                wakeLock?.release()
            } catch (_: Exception) {
            }
        }
    }

    companion object {

        const val ACTION_START = "com.antti.walkingrunner.action.START"
        const val ACTION_PAUSE = "com.antti.walkingrunner.action.PAUSE"
        const val ACTION_RESUME = "com.antti.walkingrunner.action.RESUME"
        const val ACTION_STOP = "com.antti.walkingrunner.action.STOP"

        private const val CHANNEL_ID = "interval_timer"
        private const val NOTIFICATION_ID = 42
        private const val TICK_MS = 100L
        private const val MIN_PHASE_MS = 1000L
        private const val MAX_WAKE_MS = 4L * 60L * 60L * 1000L // 4 hours

        // Loaded when a workout starts, kept for the whole session.
        private var runSettings = com.antti.walkingrunner.data.IntervalSettings()

        private val _state = MutableStateFlow(TimerState())

        /** Live state of the interval engine, observed by the UI. */
        val state: StateFlow<TimerState> = _state.asStateFlow()
    }
}
