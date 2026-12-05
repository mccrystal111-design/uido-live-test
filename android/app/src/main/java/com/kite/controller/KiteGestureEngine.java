package com.kite.controller;

import java.util.EnumMap;
import java.util.Map;

/**
 * Platform-independent press gesture recogniser.
 * Feed DOWN/UP events from any hardware-key adapter and call tick()
 * regularly (normally from an Android main-thread Handler).
 */
public final class KiteGestureEngine {
    public enum Button { PLAY, PREVIOUS, NEXT, AUXILIARY }
    public enum Action { DOWN, UP }
    public enum Gesture { SINGLE, DOUBLE, LONG }

    public interface Listener {
        void onGesture(Button button, Gesture gesture);
    }

    private static final long DEFAULT_DOUBLE_MS = 700L;
    private static final long DEFAULT_LONG_MS = 600L;

    private static final class State {
        boolean down;
        boolean longFired;
        long downAt;
        long lastUpAt;
        boolean pendingSingle;
    }

    private final Map<Button, State> states = new EnumMap<>(Button.class);
    private final Listener listener;
    private final long doubleMs;
    private final long longMs;

    public KiteGestureEngine(Listener listener) {
        this(listener, DEFAULT_DOUBLE_MS, DEFAULT_LONG_MS);
    }

    public KiteGestureEngine(Listener listener, long doubleMs, long longMs) {
        if (listener == null) throw new IllegalArgumentException("listener required");
        if (doubleMs < 1 || longMs < 1) throw new IllegalArgumentException("timings must be positive");
        this.listener = listener;
        this.doubleMs = doubleMs;
        this.longMs = longMs;
        for (Button button : Button.values()) states.put(button, new State());
    }

    /** Feed a physical key transition. repeatCount > 0 is always ignored. */
    public void onKey(Button button, Action action, int repeatCount, long eventTimeMs) {
        if (button == null || action == null || repeatCount > 0) return;
        State s = states.get(button);

        if (action == Action.DOWN) {
            if (s.down) return;
            s.down = true;
            s.downAt = eventTimeMs;
            s.longFired = false;
            return;
        }

        if (!s.down) return;
        s.down = false;

        long held = Math.max(0L, eventTimeMs - s.downAt);
        if (held >= longMs) {
            s.pendingSingle = false;
            s.longFired = true;
            listener.onGesture(button, Gesture.LONG);
            return;
        }

        if (s.longFired) {
            s.longFired = false;
            return;
        }

        if (s.pendingSingle && eventTimeMs - s.lastUpAt <= doubleMs) {
            s.pendingSingle = false;
            listener.onGesture(button, Gesture.DOUBLE);
        } else {
            s.pendingSingle = true;
            s.lastUpAt = eventTimeMs;
        }
    }

    /** Resolve pending singles and held long presses. Call regularly. */
    public void tick(long nowMs) {
        for (Map.Entry<Button, State> entry : states.entrySet()) {
            Button button = entry.getKey();
            State s = entry.getValue();

            if (s.down && !s.longFired && nowMs - s.downAt >= longMs) {
                s.longFired = true;
                s.pendingSingle = false;
                listener.onGesture(button, Gesture.LONG);
            }

            if (s.pendingSingle && !s.down && nowMs - s.lastUpAt > doubleMs) {
                s.pendingSingle = false;
                listener.onGesture(button, Gesture.SINGLE);
            }
        }
    }

    public void reset() {
        for (State s : states.values()) {
            s.down = false;
            s.longFired = false;
            s.pendingSingle = false;
            s.downAt = 0L;
            s.lastUpAt = 0L;
        }
    }
}
