# BT1818 remote-input prototype

## Scope

This prototype tests the existing BT1818 camera shutter remote as a foreground input device in a separate Android test app. It is deliberately limited to Volume Up and Volume Down key events.

## Separate APK identity

- App label: **Kite Remote Test**
- Android application ID: `com.uido.kiteremotetest`
- This is intentionally different from the existing UiDo package ID `com.uido.live`, so both apps can be installed side by side.
- The dedicated build workflow is `.github/workflows/build-kite-remote-test-apk.yml`. It is manual-dispatch only.

## Yardage screen

The APK now packages the actual Overstone live course page supplied at:

`https://mccrystal111-design.github.io/uido-live-test/overstone/`

The page is `overstone/index.html` and its required local dependencies are bundled beside it:

- `overstone/course-layer.js`
- `overstone/course-source-model.js`

This is materially different from the standalone `hawk.html` test page. The Overstone page contains the course geometry, live GPS control, and calculated green front/middle/back yardages. Its green yardages are calculated from the player's current GPS position to the stored front, middle and back green coordinates. The build verifies that the screen and its data dependencies are present in the APK.

## Expected remote behaviour

- While the Android activity is active, Volume Up/Down events are consumed by `MainActivity`; they should no longer change the phone's media/system volume.
- Each event is written to Android Logcat under the tag `KiteRemoteInput`.
- The event is also dispatched into the WebView as `kiteRemoteInput`, with `deviceName`, `deviceId`, `keyCode`, `keyName`, `scanCode`, `action`, `repeatCount`, `source` and `eventTime`.
- A short toast appears on the initial key-down to make a physical press visible during the test.

## Test procedure

1. Install **Kite Remote Test** alongside the existing UiDo app and pair the BT1818.
2. Open Kite Remote Test. It should load the Overstone hole view, not the root UiDo start screen or the manual yardage form.
3. Allow location permission and press **GPS**. Wait for a live GPS fix and confirm the F/M/B values update.
4. Press each remote button once.
5. Confirm that phone volume does not change and that a toast identifies the input device and key.
6. If available, inspect Logcat using the tag `KiteRemoteInput` and confirm down/up events, scan code and device ID.
7. Repeat with the phone locked and with Kite in the background. Record the result separately; this prototype does not claim to support either state.

## Known limits

- Android only delivers keys to an activity when it is eligible to receive foreground input. This implementation does not provide locked-screen or background input.
- The current BT1818 reports both physical buttons as Volume Up, so the app cannot distinguish them yet.
- Some Android builds/devices may route volume keys outside the activity. If so, the real-device test will show that foreground interception is not sufficient for this remote.
- No Bluetooth permission, pairing flow, service, accessibility service, or media-session behaviour is added.
