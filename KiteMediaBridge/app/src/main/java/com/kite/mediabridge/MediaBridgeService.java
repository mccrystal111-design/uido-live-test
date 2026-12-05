package com.kite.mediabridge;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.media.AudioAttributes;
import android.media.session.MediaSession;
import android.media.session.PlaybackState;
import android.os.Build;
import android.os.IBinder;
import android.util.Log;
import android.view.KeyEvent;

public class MediaBridgeService extends Service {
    static final String ACTION_STOP = "com.kite.mediabridge.STOP";
    private static final String TAG = "KiteMediaBridge";
    private static final String CHANNEL = "kite_media_bridge";
    private static final int NOTIFICATION_ID = 4101;
    private MediaSession session;

    @Override public void onCreate() {
        super.onCreate();
        createChannel();
        session = new MediaSession(this, "KiteMediaBridge");
        session.setFlags(MediaSession.FLAG_HANDLES_MEDIA_BUTTONS
                | MediaSession.FLAG_HANDLES_TRANSPORT_CONTROLS);
        session.setCallback(new MediaSession.Callback() {
            @Override public boolean onMediaButtonEvent(Intent intent) {
                KeyEvent event = intent == null ? null
                        : intent.getParcelableExtra(Intent.EXTRA_KEY_EVENT);
                if (event == null) return super.onMediaButtonEvent(intent);
                EventStore.add(MediaBridgeService.this, event);
                Log.i(TAG, KeyEvent.keyCodeToString(event.getKeyCode())
                        + " action=" + event.getAction() + " device=" + event.getDeviceId());
                sendBroadcast(new Intent(MainActivity.ACTION_UPDATED));
                return true;
            }
            @Override public void onPlay() { setPaused(); }
            @Override public void onPause() { setPaused(); }
            @Override public void onSkipToNext() { setPaused(); }
            @Override public void onSkipToPrevious() { setPaused(); }
        });
        session.setPlaybackToLocal(new AudioAttributes.Builder()\n                .setUsage(AudioAttributes.USAGE_MEDIA)\n                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)\n                .build());
        setPaused();
        session.setActive(true);
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACTION_STOP.equals(intent.getAction())) {
            stopSelf();
            return START_NOT_STICKY;
        }
        Notification notification = buildNotification();
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(NOTIFICATION_ID, notification,
                    android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
        } else {
            startForeground(NOTIFICATION_ID, notification);
        }
        if (session != null) session.setActive(true);
        return START_STICKY;
    }

    private void setPaused() {
        if (session == null) return;
        PlaybackState state = new PlaybackState.Builder()
                .setActions(PlaybackState.ACTION_PLAY | PlaybackState.ACTION_PAUSE
                        | PlaybackState.ACTION_PLAY_PAUSE | PlaybackState.ACTION_SKIP_TO_NEXT
                        | PlaybackState.ACTION_SKIP_TO_PREVIOUS)
                .setState(PlaybackState.STATE_PAUSED,
                        PlaybackState.PLAYBACK_POSITION_UNKNOWN, 1.0f)
                .build();
        session.setPlaybackState(state);
    }

    private Notification buildNotification() {
        PendingIntent open = PendingIntent.getActivity(this, 1,
                new Intent(this, MainActivity.class),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        PendingIntent stop = PendingIntent.getService(this, 2,
                new Intent(this, MediaBridgeService.class).setAction(ACTION_STOP),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder builder = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(this, CHANNEL) : new Notification.Builder(this);
        return builder.setContentTitle("Kite Media Bridge")
                .setContentText("Background media-button listener is active")
                .setSmallIcon(android.R.drawable.ic_media_play)
                .setContentIntent(open).setOngoing(true)
                .addAction(new Notification.Action.Builder(
                        android.R.drawable.ic_menu_close_clear_cancel, "Stop", stop).build())
                .build();
    }

    private void createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL, "Kite Media Bridge", NotificationManager.IMPORTANCE_LOW);
            channel.setDescription("Background Bluetooth media-button diagnostic");
            getSystemService(NotificationManager.class).createNotificationChannel(channel);
        }
    }

    @Override public void onDestroy() {
        if (session != null) {
            session.setActive(false);
            session.release();
            session = null;
        }
        stopForeground(true);
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent intent) { return null; }
}
