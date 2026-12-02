# BT1818 remote-input prototype

## Scope

This prototype tests the existing BT1818 camera shutter remote as a foreground input device in a separate Android test app. It is deliberately limited to Volume Up and Volume Down key events.

## Separate APK identity

- App label: **Kite Remote Test**
- Android application ID: `com.uido.kiteremotetest`
- This is intentionally different from the existing UiDo package ID `com.uido.live`, so both apps can be installed side by side.
- The dedicated build workflow is `.github/workflows/build-kite-remote-test-apk.yml`. It is manual-dispatch only and packages `hawk.html` as the WebView entry point, not the root `index.html`.

## Yardage screen status — important limitation

The test APK uses the Kite-branded yardage/GPS prototype in `hawk.html`. It contains a visible distance-to-flag display, front/middle/back values, hole navigation, GPS start/stop, and editable course/yardage fields.

**It is not yet a live course-yardage implementation.** The page explicitly labels its values as manual yardages and does not calculate green front/middle/back distances from Overstone course geometry. GPS tracking is independent and records the device position. This APK is suitable for checking that the remote input is intercepted while a useful yardage-style screen is open, but it must not be treated as proof that live F/M/B yardages work.

## Expected remote behaviour

- While the Android activity is active, Volume Up/Down events are consumed by `MainActivity`; they should no longer change the phone's media/system volume.
- Each event is written to Android Logcat under the tag `KiteRemoteInput`.
- The event is also dispatched into the WebView as `kiteRemoteInput`, with `deviceName`, `deviceId`, `keyCode`, `keyName`, `scanCode`, `action`, `repeatCount`, `source` and `eventTime`.
- A short toast appears on the initial key-down to make a physical press visible during the test.

## Test procedure

1. Install **Kite Remote Test** alongside the existing UiDo app and pair the BT1818.
2. Open Kite Remote Test and leave it in the foreground.
3. Optionally enter sample front/middle/back values using Edit yardages, so the yardage display is populated during the remote test.
4. Press each remote button once.
5. Confirm that phone volume does not change and that a toast identifies the input device and key.
6. If available, inspect Logcat using the tag `KiteRemoteInput` and confirm down/up events, scan code and device ID.
7. Repeat with the phone locked and with Kite in the background. Record the result separately; this prototype does not claim to support either state.

## Known limits

- Android only delivers keys to an activity when it is eligible to receive foreground input. This implementation does not provide locked-screen or background input.
- The current BT1818 reports both physical buttons as Volume Up, so the app cannot distinguish them yet.
- Some Android builds/devices may route volume keys outside the activity. If so, the real-device test will show that foreground interception is not sufficient for this remote.
- No Bluetooth permission, pairing flow, service, accessibility service, or media-session behaviour is added.
