package com.kite.mediabridge;

import android.accessibilityservice.AccessibilityService;
import android.util.Log;
import android.view.KeyEvent;
import android.view.accessibility.AccessibilityEvent;

public class HardwareKeyAccessibilityService extends AccessibilityService {
    private static final String TAG = "KiteHardwareKeys";

    @Override public void onAccessibilityEvent(AccessibilityEvent event) {
        // Screen content is not inspected.
    }

    @Override public void onInterrupt() {}

    @Override public boolean onKeyEvent(KeyEvent event) {
        if (event != null) {
            EventStore.add(this, event, "accessibility_key_filter");
            KiteController.get(this).handle(this, event, "accessibility_key_filter");
            Log.i(TAG, "Kite control key " + KeyEvent.keyCodeToString(event.getKeyCode())
                    + " scan=" + event.getScanCode() + " action=" + event.getAction()
                    + " device=" + event.getDeviceId());
            sendBroadcast(new android.content.Intent(MainActivity.ACTION_UPDATED).setPackage(getPackageName()));
        }
        // Observe only; do not consume or alter the key event.
        return false;
    }
}
