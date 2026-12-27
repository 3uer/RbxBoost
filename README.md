# RbxBoost

**An Android utility for safely managing experimental Roblox client configuration.**

RbxBoost is an independent Android app focused on safely editing the Roblox client's `files/exe/ClientSettings/ClientAppSettings.json` configuration. The first development target is Android 17 on the Samsung Galaxy S25 Ultra.

> **Alpha software:** this project is experimental. A configured FPS value is not a guarantee that Roblox will render at that frame rate or honor the corresponding flags.

## Current features

- Root access check with an explicit `uid=0` verification.
- Roblox package detection (`com.roblox.client`).
- Android client config path targeting `files/exe/ClientSettings/ClientAppSettings.json`, resolved from the installed package's `dataDir` reported by Android Package Manager (not a hard-coded `/data/user/0` assumption).
- Experimental FPS configuration presets: 60, 90, 120, 144, 165 and 240.
- JSON merge that preserves unrelated existing keys.
- One-time backup of the original configuration before the first edit.
- Restore the original file, or remove the file created by RbxBoost.
- Force-stop Roblox after applying or restoring settings so it can read the file on its next launch.
- Bounded shell command execution with process cleanup on timeout.
- Minimal, iOS-inspired dark Compose interface with restrained system colors, clear hierarchy, and compact status rows.
- GitHub Actions workflow for unit tests and debug APK builds.

## Safety model

- Root is used only to manage the Roblox client configuration file.
- The app does **not** inject code, hook the game, modify process memory, patch the APK, or bypass anti-cheat.
- Existing JSON keys are preserved when applying an FPS preset.
- Malformed JSON is rejected; the app does not silently overwrite it.
- The original configuration is backed up once and can be restored from the app.
- Shizuku is not currently offered as a write backend. Standard Shizuku shell access does not automatically grant access to Roblox's private app data. We will only add it after verifying a safe, supported implementation.

## Requirements

- Android 8.0 (API 26) or newer.
- Root access (KernelSU, KernelSU-Next, Magisk, or another compatible `su` provider).
- Roblox for Android installed from a trusted source.

## Build from source

Requirements:

- JDK 17
- Android SDK Platform 36
- Android Build Tools 36.0.0
- Gradle 8.13 (the CI workflow installs this version)

Run:

```bash
gradle :app:testDebugUnitTest --no-daemon
gradle :app:assembleDebug --no-daemon
```

Debug APK:

```
app/build/outputs/apk/debug/app-debug.apk
```

GitHub Actions builds the debug APK and uploads it as the `RbxBoost-debug-apk` artifact.

## Project status

**Version:** 0.1.0-alpha01  
**Status:** early development — not ready for a stable release.

Not yet validated on a real device:

- Whether the Android client still reads the documented `files/exe/ClientSettings` path.
- Whether current Roblox releases honor any locally supplied FPS configuration.
- Whether Android's `dumpsys package` exposes the expected `dataDir` on every supported ROM and multi-user profile.
- Whether every supported Android/ROM combination has the expected SELinux and file ownership behavior.
- Actual in-game FPS on different experiences, refresh rates, and thermal conditions.

## Important FPS note

The selected value is an experimental client configuration request, not an FPS unlock. Roblox introduced a Fast Flag Allowlist in September 2025. `DFIntTaskSchedulerTargetFps` is not included in the published allowlist, so current clients may ignore it entirely. Roblox may change the allowlist at any time. Actual frame rate is constrained by Roblox, the experience, device performance, thermal throttling, and display refresh rate. Do not expect 240 FPS on a 120 Hz display.

## Contributing

Bug reports and reproducible test results are welcome. Please include:

- Android version and device model.
- Root solution and version.
- Roblox app version.
- Relevant RbxBoost log output (remove personal information first).

Do not post account credentials, device identifiers, or private Roblox data.

## Disclaimer

RbxBoost is an unofficial community project and is not affiliated with, endorsed by, or sponsored by Roblox Corporation. Use it at your own risk.
