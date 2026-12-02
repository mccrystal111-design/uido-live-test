# BT1818 remote-input prototype

## Scope

This prototype tests the existing BT1818 camera shutter remote as a foreground input device in the native Android app. It is deliberately limited to Volume Up and Volume Down key events. The existing GPS implementation and golf UI are unchanged.

## Expected behaviour

- While the Android activity is active, Volume Up/Down events are consumed by `MainActivity`; they should no longer change the phone's media/system volume.
- Each event is written to Android Logcat under the tag `KiteRemoteInput`.
- The event is also dispatched into the WebView as `kiteRemoteInput`, with `deviceName`, `deviceId`, `keyCode`, `keyName`, `scanCode`, `action`, `repeatCount`, `source` and `eventTime`.
- A short toast appears on the initial key-down to make a physical press visible during the test.

## Test procedure

1. Install the prototype APK on the Android phone and pair the BT1818.
2. Open Kite and leave the app in the foreground.
3. Press each remote button once.
4. Confirm that the phone volume does not change and that a toast identifies the input device and key.
5. If available, inspect Logcat using the tag `KiteRemoteInput` and confirm down/up events, scan code and device ID.
6. Repeat with the phone locked and with Kite in the background. Record the result separately; this prototype does not claim to support either state.

## Known limits

- Android only delivers keys to an activity when it is eligible to receive foreground input. This implementation does not provide locked-screen or background input.
- The current BT1818 reports both physical buttons as Volume Up, so the app cannot distinguish them yet.
- Some Android builds/devices may route volume keys outside the activity. If so, the real-device test will show that foreground interception is not sufficient for this remote.
- No Bluetooth permission, pairing flow, service, accessibility service, or media-session behaviour is added.
