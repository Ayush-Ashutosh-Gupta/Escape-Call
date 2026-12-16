# EscapeCall

EscapeCall is a discreet Android utility that generates a realistic incoming phone call on demand. It is built to help users exit uncomfortable or unsafe situations without drawing attention, using the device's own volume keys as a hidden trigger.

## What it does

- Runs quietly as a foreground service and listens for a configured volume-button gesture.
- Launches a full-screen, system-style incoming call screen that works over the lock screen.
- Plays a selectable ringtone and vibration pattern while the call is ringing.
- On accept, starts a connected-call screen with a live call timer, mute, speaker, hold and keypad controls.
- Optionally plays a male or female voice through the device text-to-speech engine.

## Features

- **Stealth triggers** — hold Volume Down for 3 seconds, tap it three times quickly, or enable both.
- **Realistic incoming call UI** — full-screen caller photo or avatar, name, number, ring state, accept and decline controls.
- **Connected call UI** — live timer, mute, speaker, hold, keypad, end call.
- **Caller profiles** — built-in presets (Mom, Boss, Doctor, Dispatch, and more) plus custom name, number, location and photo.
- **Ringtones** — classic bell, digital marimba, modern chime, retro bell, or vibrate only.
- **Vibration patterns** — pulse, continuous, heartbeat, SOS, or off.
- **Voice playback** — male or female voice via the on-device text-to-speech engine, with a preview button for each.
- **Scheduling** — instant trigger or a countdown delay of 3, 5, 10 or 30 seconds.
- **Lock-screen takeover** — shows over the lock screen and wakes the display.
- **Low-profile notification** — a single ongoing notification while the listener is active.

## Screens

- **Home / Dashboard** — service toggle, trigger mode, caller identity, quick launch, audio and vibration settings, voice choice, timing.
- **Incoming call** — full-screen caller block with animated ring and accept / decline controls.
- **Connected call** — caller name, live timer, mute, speaker, hold, keypad, end call.
- **Call ended** — confirmation screen before returning to the app.

## How it works

1. Open the app and enable the background listener.
2. Choose a trigger mode and a caller profile.
3. Optionally customise ringtone, vibration, voice and timing.
4. When you need an exit, use the volume-key gesture (or the in-app trigger).
5. A realistic incoming call appears. Accept or decline as needed.

The app stores all settings locally on the device. It does not require an account or a network connection to function.

## Build

Requirements: Android Studio (or Gradle) with JDK 17, Android SDK 36.

```bash
./gradlew assembleDebug
```

For a signed release build, provide a keystore and run:

```bash
./gradlew assembleRelease
```

## Privacy

- All caller profiles, settings and preferences are stored locally on the device.
- Voice playback uses the device's own text-to-speech engine. No audio is uploaded.
- No analytics, tracking or third-party data collection is performed by the app.
- No cloud API key is bundled with the app.

## Credits

AAG Studios - AAG AI Maniac Builder

## Licence

Copyright © 2026 Ayush Ashutosh Gupta. All Rights Reserved.

See the `LICENSE` file for the full terms.