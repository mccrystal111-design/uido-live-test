package com.kite.mediabridge;

import android.content.Context;
import android.content.SharedPreferences;
import android.view.InputDevice;
import android.view.KeyEvent;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

public final class EventStore {
    private static final String PREFS = "kite_media_bridge";
    private static final String KEY = "events";
    private EventStore() {}

    public static synchronized void add(Context context, KeyEvent event, String captureRoute) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        JSONArray old;
        try { old = new JSONArray(prefs.getString(KEY, "[]")); }
        catch (JSONException e) { old = new JSONArray(); }
        InputDevice device = InputDevice.getDevice(event.getDeviceId());
        JSONObject item = new JSONObject();
        try {
            item.put("timestamp", System.currentTimeMillis());
            item.put("eventType", "key");
            item.put("captureRoute", captureRoute);
            item.put("keyCode", event.getKeyCode());
            item.put("keyName", KeyEvent.keyCodeToString(event.getKeyCode()));
            item.put("scanCode", event.getScanCode());
            item.put("action", event.getAction() == KeyEvent.ACTION_DOWN ? "down" : "up");
            item.put("repeatCount", event.getRepeatCount());
            item.put("deviceId", event.getDeviceId());
            item.put("deviceName", device == null ? "unknown" : device.getName());
            item.put("deviceDescriptor", device == null ? "" : device.getDescriptor());
            item.put("source", event.getSource());
            item.put("flags", event.getFlags());
            item.put("metaState", event.getMetaState());
            item.put("isLongPress", event.isLongPress());
        } catch (JSONException ignored) {}
        JSONArray next = new JSONArray();
        int start = Math.max(0, old.length() - 499);
        for (int i = start; i < old.length(); i++) next.put(old.opt(i));
        next.put(item);
        prefs.edit().putString(KEY, next.toString()).apply();
    }

    public static synchronized String json(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "[]");
    }

    public static synchronized void clear(Context context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(KEY).apply();
    }
}
