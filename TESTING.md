# 1-ST PP device test checklist

This is an early-access debug build. Test on a real device before calling it release-ready.

## Install and launch
- [ ] Install the APK on Android 10 or newer.
- [ ] Confirm the app opens and the launcher icon appears correctly.
- [ ] Add an installed game from **+ ADD GAME** and launch it.
- [ ] Grant draw-over-other-apps permission only when you choose to use the floating panel.

## Floating panel
- [ ] Open the floating tools panel.
- [ ] Drag it and confirm it remembers its last position after closing/reopening.
- [ ] Try LEFT, CENTER, RIGHT, and RESET PANEL POSITION.
- [ ] Cycle panel opacity through 100%, 85%, and 70%.
- [ ] Collapse and expand the panel.
- [ ] Confirm CLOSE PANEL removes the overlay.

## Crosshair and display
- [ ] Enable and disable the crosshair overlay.
- [ ] Move it, change color, size, and thickness.
- [ ] Enable and disable the SCREEN Hz overlay and move its chip.
- [ ] Use CENTER SCREEN Hz OVERLAY and confirm the chip returns to the center.
- [ ] Close/reopen the panel and confirm the chip's saved position is restored.
- [ ] Confirm the displayed Hz is the screen refresh rate, not the game's rendered FPS.

## Mapping visual editor
- [ ] Drag MOVE, FIRE, AIM, and JUMP markers.
- [ ] Close and reopen the editor; confirm positions persist.
- [ ] Try FPS and MOBA visual presets.
- [ ] Try SHOW ALL and HIDE ALL.
- [ ] Change marker size and opacity.
- [ ] Confirm long-press hide works and persists after reopening.

## Device helpers
- [ ] Change sensitivity reference sliders and reopen the page to confirm values persist.
- [ ] Open graphics profiles on Android 11+ and save each profile.
- [ ] Confirm battery, RAM, and storage information is displayed.
- [ ] Open the Android battery and app settings shortcuts.

## Game-specific checks
- [ ] Free Fire: open Settings > Graphics and manually apply a supported quality / FPS combination; return to the game and check stability.
- [ ] Free Fire MAX: repeat the graphics check independently; do not assume the same preset behaves identically.
- [ ] Minecraft Bedrock: open Settings > Video and manually apply a supported render-distance / graphics combination; confirm the game remains stable.
- [ ] Reopen 1-ST PP and confirm the saved recommendation profiles remain available for the selected game.

## Known limitations
- Mapping markers are visual guides; they do not inject taps or control another game.
- Sensitivity values are personal references; they do not change game-private settings.
- The display monitor reports refresh rate and supported display modes, not actual in-game FPS.
- Graphics presets are recommendations saved by 1-ST PP; they do not edit protected game files.
- Automatic game detection requires Usage Access and depends on Android usage events; some OEM background restrictions may affect reliability.
- Multi-window behavior depends on Android and the target app.
