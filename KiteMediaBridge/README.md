# Kite Media Bridge 0.1.0

Standalone native Android diagnostic app for testing Bluetooth media-button delivery to an active background MediaSession.

## Build
- Android Gradle Plugin 8.7.3
- Gradle 8.13
- JDK 17
- Android SDK 35

Build the `app` debug variant with `assembleDebug`.

## Test
1. Install and open Kite Media Bridge.
2. Allow notifications if requested.
3. Tap **Start background listener** and confirm its persistent notification appears.
4. Test Satechi play/pause, next and previous while the app is visible.
5. Leave the listener running, open ChatGPT, repeat the same buttons, then return and inspect the log.
6. Repeat with the phone locked, unlock it, and inspect the log.
7. Repeat with the D18.

Volume up/down are not a pass/fail criterion: Android normally handles volume keys through its audio system. This prototype only expects standard media transport buttons to reach its MediaSession. Zoom and directional HID controls may need a different route.

A successful capture is recorded as `eventType: media_button` with key code, scan code, action, repeat count, device ID and device name. The last 500 events are stored locally and can be exported as JSON.
