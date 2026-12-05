package com.kite.mediabridge;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.speech.tts.TextToSpeech;
import android.view.KeyEvent;
import java.util.Locale;

/**
 * Screenless controller state machine for the Kite media-button prototype.
 * Course yardage and bunker data are deliberately stubbed until connected to the golf engine.
 */
public final class KiteController {
    private static final long DOUBLE_TAP_MS = 700L;
    private static final long LONG_PRESS_MS = 600L;
    private static final int MODE_NORMAL = 0;
    private static final int MODE_SCORE = 1;
    private static final int MODE_HOLE = 2;
    private static KiteController instance;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final SharedPreferences prefs;
    private TextToSpeech tts;
    private int mode;
    private int hole;
    private int par;
    private int score;
    private int leftBunkerIndex;
    private int rightBunkerIndex;
    private long lastEventTime = -1L;
    private int lastEventKey = -1;
    private int lastEventAction = -1;
    private boolean playDown;
    private boolean longPressFired;
    private long playDownAt;
    private int pendingPlayClicks;
    private Runnable longPressRunnable;
    private Runnable clickRunnable;

    private KiteController(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences("kite_controller", Context.MODE_PRIVATE);
        mode = prefs.getInt("mode", MODE_NORMAL);
        hole = prefs.getInt("hole", 1);
        par = prefs.getInt("par", 4);
        score = prefs.getInt("score", par);
        tts = new TextToSpeech(context.getApplicationContext(), status -> {
            if (status == TextToSpeech.SUCCESS) tts.setLanguage(Locale.UK);
        });
    }

    public static synchronized KiteController get(Context context) {
        if (instance == null) instance = new KiteController(context);
        return instance;
    }

    public void handle(Context context, KeyEvent event, String route) {
        if (event == null) return;
        int key = event.getKeyCode();
        int action = event.getAction();

        // The same physical event can arrive through Accessibility and MediaSession.
        if (event.getEventTime() == lastEventTime && key == lastEventKey && action == lastEventAction) return;
        lastEventTime = event.getEventTime();
        lastEventKey = key;
        lastEventAction = action;

        if (key == KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE || key == KeyEvent.KEYCODE_MEDIA_PLAY) {
            handlePlay(event);
        } else if (action == KeyEvent.ACTION_DOWN && event.getRepeatCount() == 0) {
            if (key == KeyEvent.KEYCODE_MEDIA_PREVIOUS) handlePrevious();
            else if (key == KeyEvent.KEYCODE_MEDIA_NEXT) handleNext();
        }
    }

    private void handlePlay(KeyEvent event) {
        if (event.getAction() == KeyEvent.ACTION_DOWN && event.getRepeatCount() == 0) {
            playDown = true;
            longPressFired = false;
            playDownAt = event.getEventTime();
            longPressRunnable = () -> {
                if (playDown) {
                    longPressFired = true;
                    onPlayLongPress();
                }
            };
            handler.postDelayed(longPressRunnable, LONG_PRESS_MS);
        } else if (event.getAction() == KeyEvent.ACTION_UP && playDown) {
            playDown = false;
            if (longPressRunnable != null) handler.removeCallbacks(longPressRunnable);
            if (!longPressFired) registerPlayClick();
        }
    }

    private void registerPlayClick() {
        pendingPlayClicks++;
        if (clickRunnable != null) handler.removeCallbacks(clickRunnable);
        clickRunnable = () -> {
            int clicks = pendingPlayClicks;
            pendingPlayClicks = 0;
            if (clicks >= 2) onPlayDoubleClick();
            else onPlaySingleClick();
        };
        handler.postDelayed(clickRunnable, DOUBLE_TAP_MS);
    }

    private void onPlaySingleClick() {
        if (mode == MODE_NORMAL) speak("Green yardages are not connected yet.");
        else if (mode == MODE_SCORE) speak("Score " + score + ". Double press play to save.");
        else speak("Hole " + hole + ". Press left or right to change. Hold play to confirm.");
    }

    private void onPlayDoubleClick() {
        if (mode == MODE_NORMAL) {
            mode = MODE_SCORE;
            score = par;
            persist();
            speak("Score entry. Hole " + hole + ". Par " + par + ". Starting at " + score);
        } else if (mode == MODE_SCORE) {
            persist();
            mode = MODE_NORMAL;
            persist();
            speak("Score " + score + " saved for hole " + hole);
        } else {
            speak("You're selecting a hole. Hold play to confirm.");
        }
    }

    private void onPlayLongPress() {
        if (mode == MODE_NORMAL) {
            mode = MODE_HOLE;
            persist();
            speak("Hole selection. Hole " + hole);
        } else if (mode == MODE_HOLE) {
            mode = MODE_NORMAL;
            persist();
            speak("Hole " + hole + " selected");
        } else if (mode == MODE_SCORE) {
            mode = MODE_NORMAL;
            score = par;
            persist();
            speak("Score entry cancelled");
        }
    }

    private void handlePrevious() {
        if (mode == MODE_SCORE) {
            score = Math.max(1, score - 1);
            persist();
            speak("Score " + score);
        } else if (mode == MODE_HOLE) {
            hole = hole <= 1 ? 18 : hole - 1;
            persist();
            speak("Hole " + hole);
        } else {
            leftBunkerIndex++;
            speak("Left bunker " + leftBunkerIndex + ". Bunker distances are not connected yet.");
        }
    }

    private void handleNext() {
        if (mode == MODE_SCORE) {
            score = Math.min(20, score + 1);
            persist();
            speak("Score " + score);
        } else if (mode == MODE_HOLE) {
            hole = hole >= 18 ? 1 : hole + 1;
            persist();
            speak("Hole " + hole);
        } else {
            rightBunkerIndex++;
            speak("Right bunker " + rightBunkerIndex + ". Bunker distances are not connected yet.");
        }
    }

    private void persist() {
        prefs.edit().putInt("mode", mode).putInt("hole", hole)
                .putInt("par", par).putInt("score", score)
                .putInt("leftBunkerIndex", leftBunkerIndex)
                .putInt("rightBunkerIndex", rightBunkerIndex).apply();
    }

    private void speak(String message) {
        if (tts != null) tts.speak(message, TextToSpeech.QUEUE_FLUSH, null, "kite-controller");
    }

    public String status() {
        String state = mode == MODE_SCORE ? "SCORE" : mode == MODE_HOLE ? "HOLE SELECTION" : "PLAYING";
        return state + " · Hole " + hole + " · Par " + par + " · Score " + score;
    }
}
