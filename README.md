# 1-ST PP

**Gaming Space & Performance Tools for Android 10–16**

1-ST PP is an Android-native gaming companion project built with Kotlin. The visual direction is Dark Neon Blue, with a Game Space-inspired home screen and a movable floating tools panel.

## Project goals

- Game Space: discover and organize installed games, add/remove favorites, and launch games.
- Floating panel: compact, movable, collapsible overlay with saved position, left/center/right start presets, reset-position control, adjustable transparency, and selected-game session monitoring. Usage Access is required for automatic hide behavior.
- Mapping editor: draggable MOVE/FIRE/AIM/JUMP visual markers, FPS/MOBA presets, show/hide controls, size/opacity settings, reset, and automatic per-device layout saving. This editor is a visual guide only; it does not inject game touches.
- Sensitivity helpers: device-side guidance; no claim of changing a game's internal sensitivity.
- FPS tools: show measurable performance information where available; a target label is not an FPS unlock.
- Graphics profiles: Android 11+ interface for supported display settings and safe, reversible profiles.
- Device tools: battery information, storage/cache guidance, and performance monitoring.
- Crosshair overlay: optional visual reticle with user-granted overlay permission.
- Floating apps: app picker/launcher; full app windows depend on Android multi-window/PiP support.

## Compatibility

- Minimum Android: Android 10 (API 29)
- Graphics profile interface: Android 11+ (API 30), capability-checked at runtime
- Initial target SDK: 35
- Language: Kotlin
- Theme: Dark Neon Blue

## Current build status

- Version: **0.1.7** (debug / early access).
- The GitHub Actions build confirms that the project compiles and the debug APK is packaged. It does not replace installation and runtime testing on a physical Android device.
- Do not treat the graphics controls as a game renderer modification: Free Fire, Free Fire MAX, and Minecraft settings must be applied inside each game. Mapping markers are visual guides and the display monitor reports screen refresh rate, not game FPS.

## Build

Open in Android Studio with JDK 17 and Android SDK 36, sync Gradle, then build the `app` module. GitHub Actions also builds a debug APK on each push; download `1-ST-PP-debug` from the successful workflow run's Artifacts section. This is an early-access build and needs real-device testing before release. The foreground monitor displays an ongoing notification while it watches for selected games; Android may still restrict background behavior on some device manufacturers. Follow the [device test checklist](TESTING.md) before wider distribution.

## First-run setup and troubleshooting

1. Install the debug APK and open 1-ST PP.
2. Add Free Fire / Free Fire MAX (or another supported game) to Game Space.
3. To use the floating panel, grant **Display over other apps** when Android asks.
4. Grant **Usage Access** so 1-ST PP can recognize when a selected game enters or leaves the foreground. Without this permission, automatic panel show/hide cannot work.
5. Start Floating Tools, then launch the selected game from Game Space. The panel should appear during the game session and close after leaving the game.
6. If the panel does not appear or closes unexpectedly, confirm both permissions remain enabled. Some Android manufacturers also require allowing background activity / disabling battery restrictions for 1-ST PP. Menu names differ by device.
7. To stop the panel manually, use its close control or stop the foreground service from Android's notification controls.

**Privacy note:** Usage Access is used locally by the app to inspect recent foreground app events for game-session detection. The project does not need game account credentials. The ongoing notification indicates that the session monitor is active.

## Important limitations

Android apps cannot universally force a game's FPS, change its internal sensitivity, unlock unsupported refresh rates, alter private game graphics files, clear other apps' private caches, or show every app in a floating window. Features use documented Android APIs, explicit user permissions, and runtime compatibility checks.
