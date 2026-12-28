# RbxBoost

**A minimal Android Roblox FPS utility powered by Android GameManager via Root/Temp Root.**

RbxBoost applies Android GameManager FPS overrides to Roblox (com.roblox.client). The first device target is Android 17 on the Samsung Galaxy S25 Ultra.

> **Experimental:** a successfully saved FPS override does not guarantee that Roblox will render at that frame rate. Actual FPS must be checked in-game.

## Features

- Root access check with explicit UID 0 verification.
- Roblox package detection.
- Android GameManager FPS presets: **60 / 90 / 120**.
- Applies `cmd game set --fps N com.roblox.client`.
- Activates Android's `custom` game mode.
- Reads back the selected mode and custom FPS override using `cmd game list-modes` and `cmd game list-configs`.
- Remembers the previously selected mode and FPS override before the first change.
- Restore action disables the app's FPS override and returns to the previously selected mode and FPS value.
- Bounded root shell execution with timeout and process cleanup.
- Minimal English-first FPS-focused dark interface with no clutter.
- GitHub Actions unit tests and debug APK build.

## How it works

RbxBoost uses Android's GameManager shell interface. It does not edit Roblox's private JSON settings for FPS, patch the Roblox APK, inject code, hook the game, modify process memory, or bypass anti-cheat.

The app first checks whether Android exposes the `custom` game mode for Roblox. When applying a preset, it saves the current mode/FPS state once, writes the selected FPS override, activates `custom`, and verifies the resulting configuration.

The restore action sets the previous FPS override (or 0 to disable it) and restores the mode that was active before RbxBoost first changed it.
# Warning

- App DOESNT work device without root!

## Requirements

- Android 8.0 (API 26) or newer.
- Root access (KernelSU, KernelSU-Next, Magisk, or compatible `su` provider).
- Roblox for Android installed.

## Build from source

Requirements: JDK 17, Android SDK Platform 36, Android Build Tools 36.0.0, and Gradle 8.13.

```bash
gradle :app:testDebugUnitTest --no-daemon
gradle :app:assembleDebug --no-daemon
```

Debug APK: `app/build/outputs/apk/debug/app-debug.apk`.

GitHub Actions runs unit tests and builds the debug APK. Release APKs are published on GitHub Releases.

## FPS limitations

The GameManager FPS override is a request to Android's game intervention system, not a guarantee of rendered FPS. Android, the device vendor, or Roblox may ignore or cap the requested value. Actual frame rate also depends on the Roblox experience, thermal conditions, GPU/CPU load, and display refresh rate. A 120 Hz display cannot show 240 distinct frames per second.

RbxBoost verifies that Android retained the requested override; it cannot certify the in-game FPS. Check the Roblox and device FPS counters after applying a preset.

## Project status

**Version:** 1.0.0  
**Status:** first stable release.

## Disclaimer

RbxBoost is an unofficial community project and is not affiliated with, endorsed by, or sponsored by Roblox Corporation. Use it at your own risk.
