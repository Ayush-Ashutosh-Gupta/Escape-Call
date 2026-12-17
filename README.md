# Escape Call

Escape Call is a discreet Android app that starts a realistic incoming call on demand. It helps you leave an uncomfortable or unsafe situation without drawing attention. The app listens for a hidden volume-button gesture and shows a full-screen call screen over the lock screen.

All settings and caller profiles stay on your device. No account, network connection or API key is needed.

## Features

- **Stealth triggers** — hold Volume Down for 3 seconds, tap it three times quickly, or enable both.
- **Realistic incoming call screen** — full-screen caller photo or avatar, caller name and number, animated ring state, and accept or decline controls.
- **Connected call screen** — live call timer, mute, speaker, hold, keypad and end call.
- **Caller profiles** — built-in presets such as Mom, Boss, Doctor and Dispatch, plus a custom name, number, location and photo.
- **Ringtones** — classic bell, digital marimba, modern chime, retro bell or vibrate only.
- **Vibration patterns** — pulse, continuous, heartbeat, SOS or off.
- **Voice playback** — male or female voice with the on-device text-to-speech engine, plus a sample button for each voice.
- **Scheduling** — start the call now or after a delay of 3, 5, 10 or 30 seconds.
- **Lock-screen takeover** — shows over the lock screen and wakes the display.
- **Low-profile notification** — one ongoing notification while the listener is active.

## Install

### Download the app

1. Open the [latest release](https://github.com/Ayush-Ashutosh-Gupta/Escape-Call/releases) and download `app-release.apk`.
2. Allow installs from your browser or file manager when Android asks.
3. Open the APK and install it.
4. Open Escape Call and grant the permissions it asks for.

The signed release APK supports Android 7.0 (API 24) and newer.

### Build from source

You need JDK 17 and Android SDK 36.

```bash
./gradlew assembleDebug
```

For a signed release APK, set `KEYSTORE_PATH`, `STORE_PASSWORD` and `KEY_PASSWORD`, then run:

```bash
./gradlew assembleRelease
```

## Usage

1. Open the app and turn on the background listener.
2. Pick a trigger mode: Volume Down hold, Volume Down triple-tap, or both.
3. Choose a caller profile, or enter your own name, number, location and photo.
4. Adjust the ringtone, vibration pattern, voice and timing as needed.
5. Use the volume-button gesture, or the in-app button, when you need an escape call.
6. Accept or decline the call on the incoming call screen.

The app stores all settings locally on the device.

## Screens

- **Home** — service switch, trigger mode, caller identity, quick launch, audio, vibration, voice and timing.
- **Incoming call** — full-screen caller block with animated ring and accept or decline controls.
- **Connected call** — caller name, live timer, mute, speaker, hold, keypad and end call.
- **Call ended** — confirmation screen before returning to the app.

## Tech Stack

- **Language:** Kotlin
- **UI:** Jetpack Compose with Material 3
- **Platform:** Android SDK 36, minimum SDK 24
- **Background work:** foreground service, broadcast receiver and wake lock
- **Audio and feedback:** Android `RingtoneManager`, `Vibrator`, `ToneGenerator` and `TextToSpeech`
- **Storage:** local `SharedPreferences`
- **Build:** Gradle 9.3.1, Android Gradle Plugin 9.1.1, Kotlin 2.2.10

## Privacy

- Caller profiles, settings and preferences are stored only on the device.
- Voice playback uses the device text-to-speech engine. No audio is uploaded.
- The app does not use analytics, tracking or third-party data collection.
- No cloud API key is bundled with the app.

## Credits

AAG Studios - AAG AI Maniac Builder

## Licence

Copyright © 2026 Ayush Ashutosh Gupta. All Rights Reserved.

See the [LICENSE](LICENSE) file for the full terms.
