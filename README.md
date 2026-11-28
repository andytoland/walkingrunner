# walkingrunner

Android mobile app for interval running: a run/walk interval timer.

Built with Kotlin and Jetpack Compose. Works on any Android 8.0+ (API 26) device,
including Pixel 10a.

## Features

- Set run and walk intervals (minutes + seconds); settings are saved on the device.
- Optional cycle count (or unlimited), voice announcements ("Run" / "Walk"),
  and countdown beeps for the last 3 seconds of each interval.
- Audible cues and vibration when each interval starts, so you don't need to
  look at the screen.
- Circular progress ring plus a downward m:ss countdown for the current interval,
  and a bar for the overall workout progress.
- Start / Pause / Resume / Stop both in the app and from the notification.
- A foreground service keeps the timer running with the screen off or app in
  the background; a persistent notification shows the remaining time.

## Build and install

1. Install [Android Studio](https://developer.android.com/studio) (Ladybug or newer recommended).
2. File > Open, select this `walkingrunner` folder, and let Gradle sync finish.
3. On your Pixel: enable Settings > Developer options > USB debugging, connect
   the phone, and press Run in Android Studio.
   Or use Build > Build App Bundle(s) / APK(s) > Build APK(s) and sideload the APK.

Or on the command line:

    gradlew.bat assembleDebug

which produces `app/build/outputs/apk/debug/app-debug.apk`.

## Notes

- Voice and beeps play through the **media volume**, so turn that up before a workout.
- When first started, the app asks for notification permission; allow it so the
  interval notification works from the lock screen.
- Speech uses the device text-to-speech engine (Settings > Accessibility >
  Text-to-speech output on the phone).

## Project layout

- `app/src/main/java/.../service/IntervalService.kt` - interval engine, sounds,
  notification, wake lock.
- `app/src/main/java/.../ui/TimerScreen.kt` - progress ring, countdown, controls.
- `app/src/main/java/.../ui/SettingsDialog.kt` - interval editor.
- `app/src/main/java/.../data/SettingsRepository.kt` - persisted settings.
