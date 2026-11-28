# walkingrunner

A minimal Android run/walk interval timer for training. You set how long you run and
how long you walk, press Start, and the phone tells you when to switch - by voice,
sound, and vibration - so you never have to look at the screen while running.

Works on any Android 8.0+ (API 26) phone, including Pixel.

## What it does

- Configurable run and walk intervals (minutes + seconds), saved on the device.
- Cycle count (e.g. 5 x run/walk) or unlimited until you stop.
- Audible cues at every interval change: spoken "Run" / "Walk", a clear chime
  (bright for run, warm for walk), and vibration. Countdown ticks during the
  last 3 seconds of each interval.
- Big circular progress ring (green = run, blue = walk) with a live m:ss countdown
  for the current interval, plus an overall progress bar and cycle counter.
- Start / Pause / Resume / Stop, both in the app and from the notification.
- Keeps running with the screen off or the app in the background.

## Build and install

The app is signed with a fixed key kept in the gitignored `keystore/` folder.
Keep that folder safe: any APK signed with it installs over earlier ones,
but an APK signed with a different key forces an uninstall first.

1. Open this folder in [Android Studio](https://developer.android.com/studio)
   and let Gradle sync finish.
2. Connect the phone with USB debugging on, press Run.
   - or command line: `gradlew.bat assembleDebug`
     (output: `app/build/outputs/apk/debug/app-debug.apk`)

## Using the app

**Set your intervals.** Tap the chips at the top or the gear icon:

| Setting | Meaning |
|---|---|
| Run minutes / seconds | Length of each running interval |
| Walk minutes / seconds | Length of each walking interval |
| Cycles | How many run+walk repeats; 0 = until you press Stop |
| Sound cues | Interval chimes and countdown ticks on/off |
| Voice announcements | Spoken "Run" / "Walk" on/off |

Settings are saved automatically and restored the next time you open the app.
Changes apply the next time you start a workout.

**During a workout.** The ring shows how far into the current interval you are,
the number counts down in m:ss, and the phone speaks and beeps at each switch.
Pause if you hit a red light; Stop ends the session. Everything is also available
on the notification, so you can control it from the lock screen.

## Practical notes

- Voice and tones use the **media volume** - turn it up before you start.
- Allow the **notification permission** (asked on first launch) or you lose the
  lock-screen timer and controls.
- The spoken cues use the phone's text-to-speech engine
  (Settings > Accessibility > Text-to-speech output).
- If cues are delayed during long screen-off sessions, set
  Settings > Apps > RunWalk Timer > Battery to Unrestricted.

## Project layout

- `app/src/main/java/.../service/IntervalService.kt` - timer engine, sounds,
  notification, background running
- `app/src/main/java/.../ui/TimerScreen.kt` - progress ring, countdown, controls
- `app/src/main/java/.../ui/SettingsDialog.kt` - interval configuration
- `app/src/main/java/.../data/SettingsRepository.kt` - saved settings

The interval colors are defined in `ui/theme/Theme.kt` (`RunColor`, `WalkColor`).
The cue sounds are the four files in `app/src/main/res/raw/` (`cue_run`,
`cue_walk`, `cue_tick`, `cue_finish`); swap in any WAV with the same name to
change them.

## Credits

Interval sounds: [Kenney Interface Sounds](https://kenney.nl/assets/interface-sounds),
licensed CC0 1.0 (public domain, no attribution required).
