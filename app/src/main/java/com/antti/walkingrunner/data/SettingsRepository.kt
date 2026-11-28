package com.antti.walkingrunner.data

import android.content.Context
import android.content.SharedPreferences

/** User-configurable intervals, persisted between sessions. */
data class IntervalSettings(
    val runMs: Long = 5 * 60_000L,
    val walkMs: Long = 2 * 60_000L,
    /** Number of run+walk cycles; 0 means unlimited. */
    val cycles: Int = 5,
    val voiceEnabled: Boolean = true,
    val beepsEnabled: Boolean = true
) {
    val runSeconds: Int get() = (runMs / 1000L).toInt()
    val walkSeconds: Int get() = (walkMs / 1000L).toInt()
}

/** Simple persistent storage for the interval settings. */
class SettingsRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("walkingrunner_settings", Context.MODE_PRIVATE)

    fun load(): IntervalSettings = IntervalSettings(
        runMs = prefs.getLong(KEY_RUN_MS, 5 * 60_000L),
        walkMs = prefs.getLong(KEY_WALK_MS, 2 * 60_000L),
        cycles = prefs.getInt(KEY_CYCLES, 5),
        voiceEnabled = prefs.getBoolean(KEY_VOICE, true),
        beepsEnabled = prefs.getBoolean(KEY_BEEPS, true)
    )

    fun save(settings: IntervalSettings) {
        prefs.edit()
            .putLong(KEY_RUN_MS, settings.runMs)
            .putLong(KEY_WALK_MS, settings.walkMs)
            .putInt(KEY_CYCLES, settings.cycles)
            .putBoolean(KEY_VOICE, settings.voiceEnabled)
            .putBoolean(KEY_BEEPS, settings.beepsEnabled)
            .apply()
    }

    private companion object {
        const val KEY_RUN_MS = "run_ms"
        const val KEY_WALK_MS = "walk_ms"
        const val KEY_CYCLES = "cycles"
        const val KEY_VOICE = "voice"
        const val KEY_BEEPS = "beeps"
    }
}
