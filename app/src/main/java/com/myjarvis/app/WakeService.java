package com.myjarvis.app;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.media.AudioDeviceCallback;
import android.media.AudioDeviceInfo;
import android.media.AudioManager;
import android.os.BatteryManager;
import android.os.Build;
import android.os.IBinder;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;
import org.vosk.Model;
import org.vosk.Recognizer;
import org.vosk.android.RecognitionListener;
import org.vosk.android.SpeechService;
import org.vosk.android.StorageService;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * Background mein naam sunta rehta hai (phone ke andar, offline: Vosk).
 * Hamesha notification dikhata hai, taaki chhupkar sunna kabhi na ho.
 */
public class WakeService extends Service implements RecognitionListener, Voice.MicOwner {
    static final String STOP = "com.myjarvis.app.STOP";
    static final String TALK = "com.myjarvis.app.TALK";
    private static final String TAG = "JarvisWake";
    private static final String CHANNEL = "jarvis_wake";
    static boolean running;
    static String problem = "";

    private Model model;
    private Recognizer recognizer;
    private SpeechService speech;
    private boolean loading;
    private boolean paused;
    private BroadcastReceiver events;
    private AudioDeviceCallback devices;
    private final Runnable restart = this::listen;

    static boolean start(Context c) {
        try {
            c.startForegroundService(new Intent(c, WakeService.class));
            return true;
        } catch (Exception e) {
            problem = e.getClass().getSimpleName();
            return false;
        }
    }

    static void stop(Context c) {
        c.stopService(new Intent(c, WakeService.class));
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent == null ? null : intent.getAction();
        if (STOP.equals(action)) {
            Prefs.set(this, "wake", false);
            Voice.get(this).cancel();
            stopSelf();
            return START_NOT_STICKY;
        }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            stopSelf();
            return START_NOT_STICKY;
        }
        try {
            if (Build.VERSION.SDK_INT >= 30) {
                startForeground(1, notification("सुन रही हूँ…"), ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE);
            } else {
                startForeground(1, notification("सुन रही हूँ…"));
            }
        } catch (Exception e) {
            // Android ne background se mic service shuru nahi karne di
            problem = e.getClass().getSimpleName();
            Log.w(TAG, "foreground start failed", e);
            Scheduler.notify(this, 1, Prefs.name(this) + " को जगाइए",
                    "Background सुनना चालू करने के लिए tap करें।", null);
            stopSelf();
            return START_NOT_STICKY;
        }
        if (!running) {
            running = true;
            problem = "";
            Voice.wake = this;
            watch();
            Speaker.init(this);
        }
        if (TALK.equals(action)) Voice.get(this).start();
        else load();
        return START_STICKY;
    }

    private Notification notification(String text) {
        NotificationManager manager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        NotificationChannel channel = new NotificationChannel(CHANNEL, "Background सुनना", NotificationManager.IMPORTANCE_LOW);
        manager.createNotificationChannel(channel);
        PendingIntent open = PendingIntent.getActivity(this, 0, new Intent(this, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
        PendingIntent talk = PendingIntent.getService(this, 1, new Intent(this, WakeService.class).setAction(TALK),
                PendingIntent.FLAG_IMMUTABLE);
        PendingIntent off = PendingIntent.getService(this, 2, new Intent(this, WakeService.class).setAction(STOP),
                PendingIntent.FLAG_IMMUTABLE);
        return new Notification.Builder(this, CHANNEL)
                .setSmallIcon(R.drawable.ic_stat)
                .setContentTitle(Prefs.name(this) + " चालू है")
                .setContentText(text)
                .setContentIntent(open)
                .setOngoing(true)
                .addAction(new Notification.Action.Builder(null, "बोलें", talk).build())
                .addAction(new Notification.Action.Builder(null, "बंद करें", off).build())
                .build();
    }

    private void status(String text) {
        ((NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE)).notify(1, notification(text));
    }

    private void load() {
        if (model != null) {
            listen();
            return;
        }
        if (loading) return;
        loading = true;
        StorageService.unpack(this, "model-en-in", "model", loaded -> {
            loading = false;
            if (!running) {
                loaded.close();
                return;
            }
            model = loaded;
            Log.i(TAG, "model ready");
            listen();
        }, error -> {
            loading = false;
            problem = "Wake word model load नहीं हुआ";
            Log.e(TAG, "model failed", error);
            status(problem);
        });
    }

    private static String checkedName = "";
    private static boolean checkedKnown;

    /** Kya naam offline model ki shabd-list mein hai? Nahi to background mein pehchanna mushkil hai. */
    static boolean knownName(Context c, String name) {
        String lower = Text.latinAll(name).toLowerCase(Locale.ROOT).trim();
        if (lower.equals(checkedName)) return checkedKnown;
        Set<String> missing = new HashSet<>();
        for (String w : lower.split("\\s+")) missing.add(w);
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(c.getAssets().open("vosk-words.txt"), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null && !missing.isEmpty()) missing.remove(line.trim());
        } catch (IOException e) {
            return false;
        }
        checkedName = lower;
        checkedKnown = missing.isEmpty();
        return checkedKnown;
    }

    /** Naam model mein ho to sirf wahi suno (kam galtiyan). */
    private String grammar(String name) {
        if (!knownName(this, name)) return null;
        String lower = Text.latinAll(name).toLowerCase(Locale.ROOT).trim();
        return new JSONArray().put(lower).put("hey " + lower).put("[unk]").toString();
    }

    private void listen() {
        Bus.MAIN.removeCallbacks(restart);
        if (!running || paused || model == null || speech != null) return;
        try {
            String grammar = grammar(Prefs.name(this));
            recognizer = grammar == null ? new Recognizer(model, 16000f) : new Recognizer(model, 16000f, grammar);
            speech = new SpeechService(recognizer, 16000f);
            speech.startListening(this);
            problem = "";
            status("'" + Prefs.name(this) + "' बोलिए");
            if (Bus.state == Bus.State.IDLE || Bus.state == Bus.State.DONE || Bus.state == Bus.State.ERROR) {
                Bus.state(Bus.State.STANDBY, "'" + Prefs.name(this) + "' बोलिए");
            }
        } catch (Exception e) {
            Log.w(TAG, "mic busy", e);
            release();
            problem = "Mic अभी किसी और के पास है";
            Bus.MAIN.postDelayed(restart, 5000);
        }
    }

    private void release() {
        if (speech != null) {
            speech.stop();
            speech.shutdown();
            speech = null;
        }
        if (recognizer != null) {
            recognizer.close();
            recognizer = null;
        }
    }

    @Override
    public void pause() {
        paused = true;
        Bus.MAIN.removeCallbacks(restart);
        release();
    }

    @Override
    public void resume() {
        paused = false;
        Bus.MAIN.removeCallbacks(restart);
        Bus.MAIN.postDelayed(restart, 600);
    }

    private void check(String hypothesis, String key) {
        // apni hi awaaz se na jaage
        if (paused || hypothesis == null || Speaker.speaking()) return;
        try {
            String heard = new JSONObject(hypothesis).optString(key);
            String name = Prefs.name(this);
            boolean woke = Safety.wakes(heard, name)
                    || (!knownName(this, name) && Safety.wakes(heard, "Jarvis"));
            if (!heard.isEmpty() && woke) {
                pause();
                Voice.get(this).start();
            }
        } catch (Exception e) {
            Log.w(TAG, "bad hypothesis", e);
        }
    }

    @Override
    public void onPartialResult(String hypothesis) {
        check(hypothesis, "partial");
    }

    @Override
    public void onResult(String hypothesis) {
        check(hypothesis, "text");
    }

    @Override
    public void onFinalResult(String hypothesis) {
    }

    @Override
    public void onError(Exception e) {
        Log.w(TAG, "recognizer error", e);
        release();
        Bus.MAIN.postDelayed(restart, 5000);
    }

    @Override
    public void onTimeout() {
    }

    /** Battery, charger aur headphone ke triggers. */
    private void watch() {
        events = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                if (Intent.ACTION_POWER_CONNECTED.equals(intent.getAction())) {
                    Scheduler.event(context.getApplicationContext(), "charger", 0);
                    return;
                }
                int level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
                int scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
                if (level >= 0 && scale > 0) Scheduler.event(context.getApplicationContext(), "battery", level * 100 / scale);
            }
        };
        IntentFilter filter = new IntentFilter(Intent.ACTION_BATTERY_CHANGED);
        filter.addAction(Intent.ACTION_POWER_CONNECTED);
        registerReceiver(events, filter);
        long started = android.os.SystemClock.elapsedRealtime();
        devices = new AudioDeviceCallback() {
            @Override
            public void onAudioDevicesAdded(AudioDeviceInfo[] added) {
                // register karte hi purane devices bhi aate hain: unhe chhod do
                if (android.os.SystemClock.elapsedRealtime() - started < 2000) return;
                for (AudioDeviceInfo d : added) {
                    int type = d.getType();
                    if (d.isSink() && (type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES || type == AudioDeviceInfo.TYPE_WIRED_HEADSET
                            || type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP || type == AudioDeviceInfo.TYPE_USB_HEADSET)) {
                        Scheduler.event(getApplicationContext(), "headphone", 0);
                        return;
                    }
                }
            }
        };
        ((AudioManager) getSystemService(Context.AUDIO_SERVICE)).registerAudioDeviceCallback(devices, Bus.MAIN);
    }

    @Override
    public void onDestroy() {
        running = false;
        paused = false;
        Bus.MAIN.removeCallbacks(restart);
        release();
        if (model != null) {
            model.close();
            model = null;
        }
        if (events != null) unregisterReceiver(events);
        if (devices != null) ((AudioManager) getSystemService(Context.AUDIO_SERVICE)).unregisterAudioDeviceCallback(devices);
        if (Voice.wake == this) Voice.wake = null;
        Bus.state(Bus.State.IDLE, "");
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
