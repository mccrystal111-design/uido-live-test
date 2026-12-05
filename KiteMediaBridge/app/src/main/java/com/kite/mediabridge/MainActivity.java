package com.kite.mediabridge;

import android.Manifest;
import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public class MainActivity extends Activity {
    static final String ACTION_UPDATED = "com.kite.mediabridge.EVENT_UPDATED";
    private TextView log;
    private final BroadcastReceiver receiver = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) { refresh(); }
    };

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 4102);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(24, 28, 24, 20);
        root.setBackgroundColor(0xFFF4F0E6);
        TextView title = new TextView(this);
        title.setText("Kite Media Bridge"); title.setTextSize(26); title.setTextColor(0xFF26352B);
        root.addView(title);
        TextView intro = new TextView(this);
        intro.setText("Hardware-key diagnostic. Enable the accessibility listener first, then start the background listener. It observes key presses without consuming them and does not read screen content.");
        intro.setTextSize(14); intro.setTextColor(0xFF404840); intro.setPadding(0, 8, 0, 10);
        root.addView(intro);
        addButton(root, "1. Enable hardware-key capture", v -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        addButton(root, "2. Start background listener", v -> startListener());
        addButton(root, "Stop background listener", v -> stopService(new Intent(this, MediaBridgeService.class)));
        addButton(root, "Clear log", v -> { EventStore.clear(this); refresh(); });
        addButton(root, "Export / share JSON", v -> share());
        TextView heading = new TextView(this);
        heading.setText("Captured key events (route, device, key and scan code)");
        heading.setTextSize(17); heading.setTextColor(0xFF26352B); heading.setPadding(0, 14, 0, 8);
        root.addView(heading);
        log = new TextView(this); log.setTextSize(12); log.setTextColor(0xFF202820); log.setTextIsSelectable(true);
        ScrollView scroll = new ScrollView(this); scroll.addView(log);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root); refresh();
    }
    private void addButton(LinearLayout root, String label, android.view.View.OnClickListener click) {
        Button button = new Button(this); button.setText(label); button.setOnClickListener(click); root.addView(button);
    }
    private void startListener() {
        Intent intent = new Intent(this, MediaBridgeService.class);
        if (Build.VERSION.SDK_INT >= 26) startForegroundService(intent); else startService(intent);
    }
    private void share() {
        Intent send = new Intent(Intent.ACTION_SEND); send.setType("application/json");
        send.putExtra(Intent.EXTRA_SUBJECT, "Kite Media Bridge event log");
        send.putExtra(Intent.EXTRA_TEXT, EventStore.json(this));
        startActivity(Intent.createChooser(send, "Export event log"));
    }
    private void refresh() { if (log != null) log.setText(EventStore.json(this)); }
    @Override protected void onResume() {
        super.onResume(); IntentFilter filter = new IntentFilter(ACTION_UPDATED);
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED);
        else registerReceiver(receiver, filter);
        refresh();
    }
    @Override protected void onPause() {
        try { unregisterReceiver(receiver); } catch (IllegalArgumentException ignored) {}
        super.onPause();
    }
}