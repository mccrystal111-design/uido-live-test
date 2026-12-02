package com.uido.live;

import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.media.AudioAttributes;
import android.location.Criteria;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.util.Log;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.View;
import android.webkit.GeolocationPermissions;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.Locale;

public class MainActivity extends Activity {
    private static final String TAG = "KiteRemoteInput";
    private static final int LOCATION_REQUEST = 1001;

    private WebView webView;
    private LocationManager lm;
    private LocationListener listener;
    private TextToSpeech textToSpeech;
    private boolean speechReady = false;
    private String pendingSpeech;

    @Override
    public void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(Color.TRANSPARENT);
        getWindow().setNavigationBarColor(Color.TRANSPARENT);
        getWindow().getDecorView().setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
        );

        textToSpeech = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) {
                int languageResult = textToSpeech.setLanguage(Locale.UK);
                speechReady = languageResult != TextToSpeech.LANG_MISSING_DATA
                    && languageResult != TextToSpeech.LANG_NOT_SUPPORTED;
                if (speechReady) {
                    textToSpeech.setSpeechRate(1.0f);
                    textToSpeech.setAudioAttributes(
                        new AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    );
                    if (pendingSpeech != null) {
                        speak(pendingSpeech);
                        pendingSpeech = null;
                    }
                    Log.i(TAG, "Text-to-speech ready");
                } else {
                    Log.e(TAG, "UK English text-to-speech language unavailable");
                }
            } else {
                Log.e(TAG, "Text-to-speech initialisation failed: " + status);
            }
        });

        webView = new WebView(this);
        WebSettings s = webView.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setGeolocationEnabled(true);
        s.setDatabaseEnabled(true);
        s.setCacheMode(WebSettings.LOAD_NO_CACHE);
        webView.addJavascriptInterface(new KiteBridge(), "KiteAndroid");
        webView.setWebViewClient(new WebViewClient());
        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onGeolocationPermissionsShowPrompt(
                String o,
                GeolocationPermissions.Callback c
            ) {
                c.invoke(o, true, false);
            }
        });
        setContentView(webView);

        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)
            != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(
                new String[] {
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                },
                LOCATION_REQUEST
            );
        } else {
            startGps();
        }

        webView.loadUrl("file:///android_asset/index.html");
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        int keyCode = event.getKeyCode();
        if (keyCode == KeyEvent.KEYCODE_VOLUME_UP
            || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) {
            InputDevice device = InputDevice.getDevice(event.getDeviceId());
            String deviceName = device != null ? device.getName() : "";
            // Consume only the paired BT1818 remote. The phone's own volume
            // buttons and other volume-key devices must retain normal behaviour.
            if (deviceName.toUpperCase(Locale.ROOT).contains("BT1818")) {
                logRemoteKeyEvent(event, deviceName);
                return true;
            }
        }
        return super.dispatchKeyEvent(event);
    }

    private void logRemoteKeyEvent(KeyEvent event, String deviceName) {
        String action = event.getAction() == KeyEvent.ACTION_DOWN ? "down" : "up";
        String keyName = KeyEvent.keyCodeToString(event.getKeyCode());

        Log.i(
            TAG,
            "device=" + deviceName
                + " deviceId=" + event.getDeviceId()
                + " key=" + keyName
                + " scanCode=" + event.getScanCode()
                + " action=" + action
                + " repeat=" + event.getRepeatCount()
                + " source=" + event.getSource()
        );

        if (event.getAction() == KeyEvent.ACTION_DOWN && event.getRepeatCount() == 0) {
            Toast.makeText(
                this,
                "Kite remote: " + deviceName + " · " + keyName,
                Toast.LENGTH_SHORT
            ).show();
        }

        if (webView == null) {
            return;
        }

        try {
            JSONObject detail = new JSONObject();
            detail.put("deviceName", deviceName);
            detail.put("deviceId", event.getDeviceId());
            detail.put("keyCode", event.getKeyCode());
            detail.put("keyName", keyName);
            detail.put("scanCode", event.getScanCode());
            detail.put("action", action);
            detail.put("repeatCount", event.getRepeatCount());
            detail.put("source", event.getSource());
            detail.put("eventTime", event.getEventTime());

            String javascript =
                "window.dispatchEvent(new CustomEvent('kiteRemoteInput',{detail:"
                    + detail.toString()
                    + "}));";
            webView.post(() -> webView.evaluateJavascript(javascript, null));
        } catch (JSONException e) {
            Log.e(TAG, "Could not create remote input event payload", e);
        }
    }

    private class KiteBridge {
        @JavascriptInterface
        public void speakYardages(int holeNumber, int front, int middle, int back) {
            String phrase = "Hole " + holeNumber + ". Back " + back
                + ". Middle " + middle + ". Front " + front + ".";
            runOnUiThread(() -> {
                if (speechReady) {
                    speak(phrase);
                } else {
                    pendingSpeech = phrase;
                    Toast.makeText(
                        MainActivity.this,
                        "Kite speech is still starting",
                        Toast.LENGTH_SHORT
                    ).show();
                }
            });
        }
    }

    private void speak(String phrase) {
        if (textToSpeech == null || !speechReady) {
            pendingSpeech = phrase;
            return;
        }
        textToSpeech.speak(
            phrase,
            TextToSpeech.QUEUE_FLUSH,
            null,
            "kite-yardages-" + System.currentTimeMillis()
        );
        Log.i(TAG, "Speaking yardages: " + phrase);
    }

    @Override
    public void onRequestPermissionsResult(int r, String[] p, int[] g) {
        super.onRequestPermissionsResult(r, p, g);
        if (r == LOCATION_REQUEST
            && checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED) {
            startGps();
        }
    }

    private void startGps() {
        lm = (LocationManager) getSystemService(LOCATION_SERVICE);
        listener = location -> {
            double lat = location.getLatitude();
            double lon = location.getLongitude();
            float acc = location.hasAccuracy() ? location.getAccuracy() : 999f;
            float heading = location.hasBearing() ? location.getBearing() : -1f;
            String js = "window.dispatchEvent(new CustomEvent('uidoNativeGps',{detail:{lat:"
                + lat + ",lon:" + lon + ",accuracy:" + acc + ",heading:" + heading + "}}));";
            webView.post(() -> webView.evaluateJavascript(js, null));
        };

        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)
            != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        Criteria c = new Criteria();
        c.setAccuracy(Criteria.ACCURACY_FINE);
        c.setPowerRequirement(Criteria.POWER_HIGH);
        String provider = lm.getBestProvider(c, true);
        if (provider != null) {
            lm.requestLocationUpdates(provider, 1000L, 0.5f, listener);
        }
    }

    @Override
    protected void onDestroy() {
        if (lm != null && listener != null
            && checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED) {
            lm.removeUpdates(listener);
        }
        if (textToSpeech != null) {
            textToSpeech.stop();
            textToSpeech.shutdown();
            textToSpeech = null;
        }
        super.onDestroy();
    }
}
