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
    public static final String ACTION_STOP = "com.kite.mediabridge.STOP";
    private static final String TAG = "KiteMediaBridge";
    private static final String CHANNEL_ID = "kite_media_bridge";
    private static final int NOTIFICATION_ID = 4101;
    private MediaSession mediaSession;

    @Override public void onCreate() {
        super.onCreate(); createNotificationChannel();
        mediaSession = new MediaSession(this, "KiteMediaBridge");
        mediaSession.setFlags(MediaSession.FLAG_HANDLES_MEDIA_BUTTONS | MediaSession.FLAG_HANDLES_TRANSPORT_CONTROLS);
        mediaSession.setCallback(new MediaSession.Callback() {
            @Override public boolean onMediaButtonEvent(Intent intent) {
                KeyEvent event = intent == null ? null : intent.getParcelableExtra(Intent.EXTRA_KEY_EVENT);
                if (event != null) {
                    EventStore.add(MediaBridgeService.this, event, "media_session");
                    Log.i(TAG, "MediaSession key " + KeyEvent.keyCodeToString(event.getKeyCode()));
                    sendBroadcast(new Intent(MainActivity.ACTION_UPDATED).setPackage(getPackageName()));
                    return true;
                }
                return super.onMediaButtonEvent(intent);
            }
            @Override public void onPlay() { updatePlaybackState(PlaybackState.STATE_PAUSED); }
            @Override public void onPause() { updatePlaybackState(PlaybackState.STATE_PAUSED); }
            @Override public void onSkipToNext() { updatePlaybackState(PlaybackState.STATE_PAUSED); }
            @Override public void onSkipToPrevious() { updatePlaybackState(PlaybackState.STATE_PAUSED); }
        });
        mediaSession.setPlaybackToLocal(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build());
        updatePlaybackState(PlaybackState.STATE_PAUSED); mediaSession.setActive(true);
    }
    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACTION_STOP.equals(intent.getAction())) { stopSelf(); return START_NOT_STICKY; }
        Notification notification = buildNotification();
        if (Build.VERSION.SDK_INT >= 29)
            startForeground(NOTIFICATION_ID, notification, android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
        else startForeground(NOTIFICATION_ID, notification);
        if (mediaSession != null) mediaSession.setActive(true);
        return START_STICKY;
    }
    private void updatePlaybackState(int state) {
        if (mediaSession == null) return;
        PlaybackState playback = new PlaybackState.Builder().setActions(PlaybackState.ACTION_PLAY | PlaybackState.ACTION_PAUSE
                | PlaybackState.ACTION_PLAY_PAUSE | PlaybackState.ACTION_SKIP_TO_NEXT | PlaybackState.ACTION_SKIP_TO_PREVIOUS)
                .setState(state, PlaybackState.PLAYBACK_POSITION_UNKNOWN, 1.0f).build();
        mediaSession.setPlaybackState(playback);
    }
    private Notification buildNotification() {
        Intent open = new Intent(this, MainActivity.class);
        PendingIntent content = PendingIntent.getActivity(this, 1, open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Intent stop = new Intent(this, MediaBridgeService.class).setAction(ACTION_STOP);
        PendingIntent stopPending = PendingIntent.getService(this, 2, stop, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder builder = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(this, CHANNEL_ID) : new Notification.Builder(this);
        return builder.setContentTitle("Kite Media Bridge").setContentText("Background hardware-key diagnostic is active")
                .setSmallIcon(android.R.drawable.ic_media_play).setContentIntent(content).setOngoing(true)
                .addAction(new Notification.Action.Builder(android.R.drawable.ic_menu_close_clear_cancel, "Stop", stopPending).build()).build();
    }
    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel = new NotificationChannel(CHANNEL_ID, "Kite Media Bridge", NotificationManager.IMPORTANCE_LOW);
            channel.setDescription("Shows when the diagnostic listener is active");
            getSystemService(NotificationManager.class).createNotificationChannel(channel);
        }
    }
    @Override public void onDestroy() {
        if (mediaSession != null) { mediaSession.setActive(false); mediaSession.release(); mediaSession = null; }
        stopForeground(true); super.onDestroy();
    }
    @Override public IBinder onBind(Intent intent) { return null; }
}