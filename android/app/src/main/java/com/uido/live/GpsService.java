package com.uido.live;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.media.AudioAttributes;
import android.media.session.MediaSession;
import android.media.session.PlaybackState;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.util.Log;
import android.view.KeyEvent;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;

public class GpsService extends Service {
    public static final String ACTION_START = "com.uido.kite.action.START_TRACKING";
    public static final String ACTION_UPDATE_YARDAGES = "com.uido.kite.action.UPDATE_YARDAGES";
    public static final String ACTION_SPEAK = "com.uido.kite.action.SPEAK_YARDAGES";
    private static final String TAG = "KiteBackground";
    private static final String CHANNEL = "kite_round_tracking";
    private static final String PREFS = "kite_round_state";
    private static final int NOTIFICATION_ID = 2001;
    private LocationManager manager;
    private MediaSession mediaSession;
    private android.speech.tts.TextToSpeech tts;
    private boolean ttsReady;
    private boolean locationUpdatesStarted;
    private String pendingSpeech;
    private JSONObject coursePackage;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final LocationListener listener = new LocationListener() {
        @Override public void onLocationChanged(Location location) {
            android.content.SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
            prefs.edit().putLong("last_location_time", location.getTime())
                .putString("last_lat", Double.toString(location.getLatitude()))
                .putString("last_lon", Double.toString(location.getLongitude()))
                .putFloat("last_accuracy", location.hasAccuracy() ? location.getAccuracy() : -1f).apply();
            if (location.hasAccuracy() && location.getAccuracy() <= 20f) {
                refreshYardagesFromBackgroundGps(location, prefs);
            }
            Log.d(TAG, "Background GPS fix accuracy=" + (location.hasAccuracy() ? location.getAccuracy() : -1));
        }
    };

    @Override public void onCreate() {
        super.onCreate();
        createNotificationChannel();
        loadCoursePackage();
        initialiseSpeech();
        initialiseMediaSession();
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        startForeground(NOTIFICATION_ID, buildNotification());
        String action = intent == null ? ACTION_START : intent.getAction();
        if (ACTION_UPDATE_YARDAGES.equals(action)) {
            Bundle extras = intent.getExtras();
            if (extras != null) {
                getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                    .putInt("hole", extras.getInt("hole", -1))
                    .putInt("front", extras.getInt("front", -1))
                    .putInt("middle", extras.getInt("middle", -1))
                    .putInt("back", extras.getInt("back", -1))
                    .putLong("yardages_time", System.currentTimeMillis()).apply();
                updatePlaybackState();
            }
        } else if (ACTION_SPEAK.equals(action)) speakLatestYardages();
        startLocationUpdates();
        return START_STICKY;
    }


    private void loadCoursePackage() {
        try (InputStream input = getAssets().open("course-package.json");
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[8192];
            int count;
            while ((count = input.read(buffer)) != -1) output.write(buffer, 0, count);
            coursePackage = new JSONObject(output.toString("UTF-8"));
            Log.i(TAG, "Loaded course package " + coursePackage.optString("courseName"));
        } catch (Exception e) {
            Log.e(TAG, "Could not load course package for background yardages", e);
        }
    }

    private void refreshYardagesFromBackgroundGps(Location location, android.content.SharedPreferences prefs) {
        if (coursePackage == null) return;
        int currentHole = prefs.getInt("hole", -1);
        try {
            JSONArray holes = coursePackage.getJSONArray("holes");
            for (int i = 0; i < holes.length(); i++) {
                JSONObject hole = holes.getJSONObject(i);
                if (hole.optInt("holeNumber", -1) != currentHole) continue;
                JSONObject green = hole.getJSONObject("green");
                int front = distanceYards(location, green.getJSONArray("front"));
                int middle = distanceYards(location, green.getJSONArray("middle"));
                int back = distanceYards(location, green.getJSONArray("back"));
                prefs.edit().putInt("front", front).putInt("middle", middle).putInt("back", back)
                    .putLong("yardages_time", System.currentTimeMillis()).apply();
                updatePlaybackState();
                return;
            }
        } catch (Exception e) {
            Log.w(TAG, "Could not calculate background green distances", e);
        }
    }

    private int distanceYards(Location from, JSONArray target) throws Exception {
        double lat1 = Math.toRadians(from.getLatitude());
        double lat2 = Math.toRadians(target.getDouble(0));
        double dLat = lat2 - lat1;
        double dLon = Math.toRadians(target.getDouble(1) - from.getLongitude());
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
            + Math.cos(lat1) * Math.cos(lat2) * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        double metres = 6371000.0 * 2.0 * Math.atan2(Math.sqrt(a), Math.sqrt(1.0 - a));
        return (int) Math.round(metres * 1.0936133);
    }

    private void initialiseSpeech() {
        tts = new android.speech.tts.TextToSpeech(this, status -> {
            if (status == android.speech.tts.TextToSpeech.SUCCESS) {
                int result = tts.setLanguage(java.util.Locale.UK);
                ttsReady = result != android.speech.tts.TextToSpeech.LANG_MISSING_DATA
                    && result != android.speech.tts.TextToSpeech.LANG_NOT_SUPPORTED;
                if (ttsReady) {
                    tts.setSpeechRate(1.0f);
                    tts.setAudioAttributes(new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build());
                    if (pendingSpeech != null) { tts.speak(pendingSpeech, android.speech.tts.TextToSpeech.QUEUE_FLUSH, null, "kite-background-ready"); pendingSpeech = null; }
                }
            }
        });
    }

    private void initialiseMediaSession() {
        mediaSession = new MediaSession(this, "KiteRoundControls");
        mediaSession.setFlags(MediaSession.FLAG_HANDLES_MEDIA_BUTTONS
            | MediaSession.FLAG_HANDLES_TRANSPORT_CONTROLS);
        mediaSession.setCallback(new MediaSession.Callback() {
            @Override public boolean onMediaButtonEvent(Intent intent) {
                KeyEvent event = intent == null ? null : intent.getParcelableExtra(Intent.EXTRA_KEY_EVENT);
                if (event == null || event.getAction() != KeyEvent.ACTION_DOWN || event.getRepeatCount() != 0) return true;
                int code = event.getKeyCode();
                android.view.InputDevice device = android.view.InputDevice.getDevice(event.getDeviceId());
                String deviceName = device == null ? "unknown" : device.getName();
                Log.i(TAG, "Media input device=" + deviceName
                    + " deviceId=" + event.getDeviceId()
                    + " key=" + KeyEvent.keyCodeToString(code)
                    + " scanCode=" + event.getScanCode()
                    + " repeat=" + event.getRepeatCount()
                    + " source=" + event.getSource());
                if (code == KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE || code == KeyEvent.KEYCODE_MEDIA_PLAY
                    || code == KeyEvent.KEYCODE_HEADSETHOOK) {
                    speakLatestYardages();
                    return true;
                }
                if (code == KeyEvent.KEYCODE_MEDIA_NEXT) {
                    changeHole(1);
                    return true;
                }
                if (code == KeyEvent.KEYCODE_MEDIA_PREVIOUS) {
                    changeHole(-1);
                    return true;
                }
                if (code == KeyEvent.KEYCODE_MEDIA_STOP) {
                    speakLatestYardages();
                    return true;
                }
                return super.onMediaButtonEvent(intent);
            }
        }, main);
        mediaSession.setActive(true);
        updatePlaybackState();
    }

    private void updatePlaybackState() {
        if (mediaSession == null) return;
        mediaSession.setPlaybackState(new PlaybackState.Builder()
            .setActions(PlaybackState.ACTION_PLAY | PlaybackState.ACTION_PAUSE
                | PlaybackState.ACTION_PLAY_PAUSE | PlaybackState.ACTION_SKIP_TO_NEXT
                | PlaybackState.ACTION_SKIP_TO_PREVIOUS | PlaybackState.ACTION_STOP)
            .setState(PlaybackState.STATE_PAUSED, 0, 0f).build());
    }

    private void changeHole(int delta) {
        android.content.SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        if (coursePackage == null) {
            Log.w(TAG, "Cannot change hole: course package unavailable");
            return;
        }
        try {
            JSONArray holes = coursePackage.getJSONArray("holes");
            int current = prefs.getInt("hole", 1);
            int index = -1;
            for (int i = 0; i < holes.length(); i++) {
                if (holes.getJSONObject(i).optInt("holeNumber", -1) == current) {
                    index = i;
                    break;
                }
            }
            if (index < 0) index = 0;
            int next = Math.max(0, Math.min(holes.length() - 1, index + delta));
            int nextHole = holes.getJSONObject(next).getInt("holeNumber");
            prefs.edit().putInt("hole", nextHole).apply();

            String latText = prefs.getString("last_lat", null);
            String lonText = prefs.getString("last_lon", null);
            if (latText != null && lonText != null) {
                Location last = new Location("kite-cached");
                last.setLatitude(Double.parseDouble(latText));
                last.setLongitude(Double.parseDouble(lonText));
                refreshYardagesFromBackgroundGps(last, prefs);
            } else {
                Log.w(TAG, "Hole changed to " + nextHole + " but no GPS fix is cached");
            }
            Log.i(TAG, "Remote selected Hole " + nextHole);
        } catch (Exception e) {
            Log.e(TAG, "Could not change hole from remote input", e);
        }
    }

    private void speakLatestYardages() {
        android.content.SharedPreferences p = getSharedPreferences(PREFS, MODE_PRIVATE);
        int hole=p.getInt("hole",-1), front=p.getInt("front",-1), middle=p.getInt("middle",-1), back=p.getInt("back",-1);
        long age=System.currentTimeMillis()-p.getLong("yardages_time",0L);
        if (hole<1 || front<0 || middle<0 || back<0 || age>15000L) {
            Log.w(TAG,"No sufficiently fresh yardage snapshot; not speaking"); return;
        }
        String phrase="Hole "+hole+". Back "+back+". Middle "+middle+". Front "+front+".";
        main.post(() -> {
            if (tts!=null && ttsReady) {
                tts.speak(phrase,android.speech.tts.TextToSpeech.QUEUE_FLUSH,null,"kite-background-"+System.currentTimeMillis());
                Log.i(TAG,"Background speech: "+phrase);
            } else { pendingSpeech=phrase; Log.w(TAG,"Speech engine is not ready; phrase queued"); }
        });
    }

    private void createNotificationChannel() {
        NotificationChannel channel=new NotificationChannel(CHANNEL,"Kite round tracking",NotificationManager.IMPORTANCE_LOW);
        channel.setDescription("GPS tracking while Kite is in use");
        ((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(channel);
    }

    private Notification buildNotification() {
        Intent open=new Intent(this,MainActivity.class);
        PendingIntent pending=PendingIntent.getActivity(this,0,open,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        return new Notification.Builder(this,CHANNEL).setContentTitle("Kite is tracking your round")
            .setContentText("GPS active · Bluetooth media controls ready where supported")
            .setSmallIcon(com.uido.live.R.drawable.uido_icon).setContentIntent(pending).setOngoing(true).build();
    }

    private void startLocationUpdates() {
        if(locationUpdatesStarted) return;
        if(manager==null) manager=(LocationManager)getSystemService(LOCATION_SERVICE);
        if(checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED)return;
        try { manager.requestLocationUpdates(LocationManager.GPS_PROVIDER,1000L,0.5f,listener); locationUpdatesStarted=true; }
        catch(SecurityException e){Log.e(TAG,"Location permission was revoked",e);}
    }

    @Override public void onDestroy() {
        if(manager!=null && checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED)manager.removeUpdates(listener);
        if(mediaSession!=null){mediaSession.setActive(false);mediaSession.release();}
        if(tts!=null){tts.stop();tts.shutdown();}
        super.onDestroy();
    }
    @Override public IBinder onBind(Intent intent){return null;}
}
