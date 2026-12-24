# LumenTorch — Android Flashlight App (Kotlin)

A modern, OLED-dark Android flashlight app built with **Kotlin**, **Jetpack Compose**, **Material 3**, and the **Camera2 Torch API**.

## Features
- **Torch Mode**: Instant rear LED control via `CameraManager` (no `CAMERA` runtime permission required on Android 6+).
- **Variable Brightness**: Supports multi-level flash strength (`turnOnTorchWithStrengthLevel`) on Android 13+ devices with variable flash hardware, with automatic fallback on older devices.
- **Strobe Mode**: Adjustable blink speed from `1 Hz` to `15 Hz` with quick presets (Slow / Medium / Fast).
- **SOS Mode**: Transmits international Morse code (`... --- ...`) with a live phase indicator.
- **Screen Light Mode**: Full-screen lamp with 6 color presets (Warm, White, Red, Amber, Cyan, Green), brightness slider, tap-to-hide controls, and automatic screen brightness override.
- **Auto-Off Timer**: Built-in `Off` / `5m` / `15m` / `30m` countdown timer.
- **Quick Settings Tile**: Toggle the flashlight directly from Android's notification shade (`FlashlightTileService`).
- **Live State Sync**: Uses `CameraManager.TorchCallback` to stay in sync if another app or Quick Settings toggles the flash.

## Project Structure
```
FlashlightApp/
├── build.gradle.kts
├── settings.gradle.kts
├── gradle/libs.versions.toml
├── gradle/wrapper/gradle-wrapper.properties
└── app/
    ├── build.gradle.kts
    └── src/main/
        ├── AndroidManifest.xml
        ├── res/
        └── java/com/lumentorch/flashlight/
            ├── MainActivity.kt
            ├── TorchController.kt
            ├── FlashlightViewModel.kt
            ├── FlashlightTileService.kt
            └── ui/
                ├── theme/Theme.kt
                └── FlashlightScreen.kt
```

## How to Build & Run
1. Install **Android Studio** (Ladybug or newer, which bundles JDK 17 and Android SDK 35).
2. Open the folder `FlashlightApp` in Android Studio (**File → Open**).
3. Wait for Gradle sync to finish (it will automatically download dependencies and configure the wrapper).
4. Connect an Android phone (API 24 / Android 7.0+) with USB Debugging enabled, or start an emulator, and press **Run ▶**.
   - Note: Android emulators do not have a physical LED flash, so use **Screen** mode to test on an emulator and a real phone to test **Torch**, **Strobe**, **SOS**, and the **Quick Settings tile**.

## Build an APK
In Android Studio: **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
The generated APK will appear at `app/build/outputs/apk/debug/app-debug.apk`.
