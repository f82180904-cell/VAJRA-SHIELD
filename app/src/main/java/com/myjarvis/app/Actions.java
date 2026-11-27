package com.myjarvis.app;

import android.Manifest;
import android.accessibilityservice.AccessibilityService;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.database.Cursor;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.media.AudioManager;
import android.net.Uri;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.AlarmClock;
import android.provider.ContactsContract;
import android.provider.MediaStore;
import android.provider.Settings;
import android.view.KeyEvent;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Command ko phone par poora karta hai aur bolne wala jawab lautata hai. */
final class Actions {

    private static final long SCREEN_DELAY_MS = 800;

    private Actions() {
    }

    static String run(Activity activity, CommandParser.Command c) {
        try {
            return execute(activity, c);
        } catch (Exception e) {
            return "Ye kaam nahi ho paya: " + e.getClass().getSimpleName();
        }
    }

    private static String execute(Activity a, CommandParser.Command c) throws Exception {
        switch (c.type) {
            case HELLO:
                return "Haan boliye, main sun raha hoon.";
            case HELP:
                return "Boliye jaise: YouTube kholo, Mummy ko call karo, torch on karo, 7 baje ka alarm lagao.";
            case STOP:
                Speaker.stop();
                return "Theek hai.";
            case TIME:
                return "Abhi " + new SimpleDateFormat("h:mm a", Locale.ENGLISH).format(new Date()) + " hua hai.";
            case DATE:
                return "Aaj " + new SimpleDateFormat("EEEE, d MMMM yyyy", Locale.ENGLISH).format(new Date()) + " hai.";
            case BATTERY: {
                BatteryManager bm = (BatteryManager) a.getSystemService(Context.BATTERY_SERVICE);
                return "Battery " + bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) + " percent hai.";
            }
            case OPEN_APP:
                return openApp(a, c.target);
            case CAMERA:
                return start(a, new Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA), "Camera khol raha hoon.");
            case SETTINGS:
                return start(a, new Intent(Settings.ACTION_SETTINGS), "Settings khol raha hoon.");
            case WIFI_SETTINGS:
                return start(a, new Intent(Settings.ACTION_WIFI_SETTINGS), "WiFi settings khol di hai.");
            case BLUETOOTH_SETTINGS:
                return start(a, new Intent(Settings.ACTION_BLUETOOTH_SETTINGS), "Bluetooth settings khol di hai.");
            case CALL:
                return call(a, c.target);
            case WHATSAPP:
                return whatsapp(a, c.target, c.message);
            case SMS:
                return sms(a, c.target, c.message);
            case SEARCH:
                return view(a, "https://www.google.com/search?q=" + Uri.encode(c.target), "Google par dhoondh raha hoon.");
            case YOUTUBE:
                return view(a, "https://www.youtube.com/results?search_query=" + Uri.encode(c.target),
                        "YouTube par dhoondh raha hoon.");
            case NAVIGATE:
                return view(a, "geo:0,0?q=" + Uri.encode(c.target), "Map par dikha raha hoon.");
            case TORCH_ON:
                return torch(a, true);
            case TORCH_OFF:
                return torch(a, false);
            case VOLUME_UP:
                return volume(a, AudioManager.ADJUST_RAISE, 2, "Volume badha diya.");
            case VOLUME_DOWN:
                return volume(a, AudioManager.ADJUST_LOWER, 2, "Volume kam kar diya.");
            case MUTE:
                return volume(a, AudioManager.ADJUST_MUTE, 1, "Media mute kar diya.");
            case UNMUTE:
                return volume(a, AudioManager.ADJUST_UNMUTE, 1, "Media unmute kar diya.");
            case ALARM:
                return alarm(a, c.hour, c.minute);
            case SHOW_ALARMS:
                return start(a, new Intent(AlarmClock.ACTION_SHOW_ALARMS), "Alarm list khol di hai.");
            case TIMER:
                if (c.seconds <= 0 || c.seconds > 86400) return "Kitni der ka timer? Jaise, 5 minute ka timer.";
                return start(a, new Intent(AlarmClock.ACTION_SET_TIMER)
                        .putExtra(AlarmClock.EXTRA_LENGTH, c.seconds)
                        .putExtra(AlarmClock.EXTRA_SKIP_UI, false), "Timer laga raha hoon.");
            case MEDIA_PLAY:
                return media(a, KeyEvent.KEYCODE_MEDIA_PLAY, "Chala raha hoon.");
            case MEDIA_PAUSE:
                return media(a, KeyEvent.KEYCODE_MEDIA_PAUSE, "Rok diya.");
            case MEDIA_NEXT:
                return media(a, KeyEvent.KEYCODE_MEDIA_NEXT, "Agla.");
            case MEDIA_PREVIOUS:
                return media(a, KeyEvent.KEYCODE_MEDIA_PREVIOUS, "Pichla.");
            case BACK:
            case HOME:
            case RECENTS:
            case NOTIFICATIONS:
            case QUICK_SETTINGS:
            case LOCK:
            case SCREENSHOT:
            case SCROLL_DOWN:
            case SCROLL_UP:
            case CLICK:
            case TYPE:
                return screen(a, c);
            default:
                return "Ye command abhi mujhe nahi aati.";
        }
    }

    /** Screen control wale commands tabhi chalte hain jab Jarvis ka panel hat jaye. */
    static boolean needsScreen(CommandParser.Type type) {
        switch (type) {
            case BACK:
            case HOME:
            case RECENTS:
            case NOTIFICATIONS:
            case QUICK_SETTINGS:
            case LOCK:
            case SCREENSHOT:
            case SCROLL_DOWN:
            case SCROLL_UP:
            case CLICK:
            case TYPE:
                return true;
            default:
                return false;
        }
    }

    private static String screen(Activity a, CommandParser.Command c) {
        JarvisAccessibilityService service = JarvisAccessibilityService.instance;
        if (service == null) {
            return "Iske liye screen control chahiye. Jarvis app kholkar Accessibility on kijiye.";
        }
        if ((c.type == CommandParser.Type.LOCK || c.type == CommandParser.Type.SCREENSHOT)
                && Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            return "Iske liye Android 9 ya naya chahiye.";
        }
        Context app = a.getApplicationContext();
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            boolean ok = true;
            switch (c.type) {
                case BACK:
                    ok = service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK);
                    break;
                case HOME:
                    ok = service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME);
                    break;
                case RECENTS:
                    ok = service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_RECENTS);
                    break;
                case NOTIFICATIONS:
                    ok = service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS);
                    break;
                case QUICK_SETTINGS:
                    ok = service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS);
                    break;
                case LOCK:
                    ok = service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN);
                    break;
                case SCREENSHOT:
                    ok = service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT);
                    break;
                case SCROLL_DOWN:
                    ok = service.scroll(true);
                    break;
                case SCROLL_UP:
                    ok = service.scroll(false);
                    break;
                case CLICK:
                    ok = service.click(c.target);
                    if (!ok) Speaker.say(app, c.target + " screen par nahi mila.");
                    return;
                case TYPE:
                    ok = service.type(c.message);
                    if (!ok) Speaker.say(app, "Pehle likhne wale box par tap kijiye.");
                    return;
                default:
                    break;
            }
            if (!ok) Speaker.say(app, "Ye nahi ho paya.");
        }, SCREEN_DELAY_MS);
        return "";
    }

    private static String start(Activity a, Intent intent, String reply) {
        try {
            a.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            return reply;
        } catch (ActivityNotFoundException | SecurityException e) {
            return "Is kaam ke liye phone mein koi app nahi mila ya permission nahi hai.";
        }
    }

    private static String view(Activity a, String url, String reply) {
        return start(a, new Intent(Intent.ACTION_VIEW, Uri.parse(url)), reply);
    }

    private static String openApp(Activity a, String name) {
        if (name.equals("phone") || name.equals("dialer")) {
            return start(a, new Intent(Intent.ACTION_DIAL), "Dialer khol raha hoon.");
        }
        PackageManager pm = a.getPackageManager();
        Intent launcher = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        int best = 0;
        String bestPackage = null;
        String bestLabel = null;
        int bestLength = Integer.MAX_VALUE;
        for (ResolveInfo info : pm.queryIntentActivities(launcher, 0)) {
            String label = info.loadLabel(pm).toString();
            int score = CommandParser.matchScore(name, label);
            if (score > best || (score == best && score > 0 && label.length() < bestLength)) {
                best = score;
                bestPackage = info.activityInfo.packageName;
                bestLabel = label;
                bestLength = label.length();
            }
        }
        if (bestPackage == null) return name + " naam ka app nahi mila.";
        Intent intent = pm.getLaunchIntentForPackage(bestPackage);
        if (intent == null) return bestLabel + " khul nahi sakta.";
        return start(a, intent, bestLabel + " khol raha hoon.");
    }

    // ---------- contacts, call, message ----------

    private static final class Contact {
        String name;
        String number;
        String error;
    }

    private static Contact findContact(Activity a, String spoken) {
        Contact result = new Contact();
        String digits = spoken.replaceAll("[\\s\\-()]", "");
        if (digits.matches("\\+?\\d{3,15}")) {
            result.name = digits;
            result.number = digits;
            return result;
        }
        if (a.checkSelfPermission(Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            result.error = "Contacts permission dijiye. Jarvis app kholkar Permissions button dabaiye.";
            return result;
        }
        String wanted = spoken.toLowerCase(Locale.ROOT).trim();
        int best = 0;
        Map<String, String> matches = new LinkedHashMap<>();
        String[] columns = {
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER
        };
        try (Cursor cursor = a.getContentResolver().query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI, columns, null, null,
                ContactsContract.CommonDataKinds.Phone.IS_SUPER_PRIMARY + " DESC")) {
            while (cursor != null && cursor.moveToNext()) {
                String name = cursor.getString(0);
                String number = cursor.getString(1);
                if (name == null || number == null) continue;
                String lower = name.toLowerCase(Locale.ROOT).trim();
                int score = 0;
                if (lower.equals(wanted)) score = 3;
                else if (lower.startsWith(wanted + " ")) score = 2;
                else if ((" " + lower + " ").contains(" " + wanted + " ")) score = 1;
                if (score == 0 || score < best) continue;
                if (score > best) {
                    matches.clear();
                    best = score;
                }
                if (!matches.containsKey(name)) matches.put(name, number);
            }
        }
        if (matches.isEmpty()) {
            result.error = spoken + " contacts mein nahi mila.";
        } else if (matches.size() > 1) {
            List<String> names = new ArrayList<>(matches.keySet());
            result.error = "Kai contact mile: " + String.join(", ", names.subList(0, Math.min(4, names.size())))
                    + ". Poora naam boliye.";
        } else {
            Map.Entry<String, String> only = matches.entrySet().iterator().next();
            result.name = only.getKey();
            result.number = only.getValue();
        }
        return result;
    }

    private static String call(Activity a, String who) {
        Contact contact = findContact(a, who);
        if (contact.error != null) return contact.error;
        Uri uri = Uri.parse("tel:" + Uri.encode(contact.number));
        boolean direct = contact.number.replaceAll("\\D", "").length() > 4
                && a.checkSelfPermission(Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED;
        return start(a, new Intent(direct ? Intent.ACTION_CALL : Intent.ACTION_DIAL, uri),
                direct ? contact.name + " ko call laga raha hoon." : "Number dialer mein daal diya hai.");
    }

    private static String whatsapp(Activity a, String who, String text) {
        Contact contact = findContact(a, who);
        if (contact.error != null) return contact.error;
        Uri uri = Uri.parse("https://wa.me/" + CommandParser.whatsappNumber(contact.number)
                + "?text=" + Uri.encode(text));
        String reply = contact.name + " ke liye message likh diya hai. Check karke send dabaiye.";
        for (String pkg : new String[]{"com.whatsapp", "com.whatsapp.w4b"}) {
            try {
                a.startActivity(new Intent(Intent.ACTION_VIEW, uri).setPackage(pkg)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                return reply;
            } catch (ActivityNotFoundException ignored) {
                // agla package try karein
            }
        }
        return "WhatsApp nahi mila.";
    }

    private static String sms(Activity a, String who, String text) {
        Contact contact = findContact(a, who);
        if (contact.error != null) return contact.error;
        Intent intent = new Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + Uri.encode(contact.number)))
                .putExtra("sms_body", text);
        return start(a, intent, contact.name + " ke liye SMS likh diya hai. Check karke send dabaiye.");
    }

    // ---------- device ----------

    private static String torch(Activity a, boolean on) throws Exception {
        CameraManager manager = (CameraManager) a.getSystemService(Context.CAMERA_SERVICE);
        for (String id : manager.getCameraIdList()) {
            Boolean flash = manager.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE);
            if (flash != null && flash) {
                manager.setTorchMode(id, on);
                return on ? "Torch on." : "Torch band.";
            }
        }
        return "Is phone mein torch nahi mili.";
    }

    private static String volume(Activity a, int direction, int steps, String reply) {
        AudioManager audio = (AudioManager) a.getSystemService(Context.AUDIO_SERVICE);
        for (int i = 0; i < steps; i++) {
            audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, AudioManager.FLAG_SHOW_UI);
        }
        return reply;
    }

    private static String media(Activity a, int key, String reply) {
        AudioManager audio = (AudioManager) a.getSystemService(Context.AUDIO_SERVICE);
        audio.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, key));
        audio.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, key));
        return reply;
    }

    private static String alarm(Activity a, int hour, int minute) {
        if (hour < 0) return "Kitne baje ka alarm? Jaise, subah 7 baje ka alarm lagao.";
        String spokenTime = String.format(Locale.ENGLISH, "%d:%02d %s",
                hour % 12 == 0 ? 12 : hour % 12, minute, hour < 12 ? "AM" : "PM");
        Intent intent = new Intent(AlarmClock.ACTION_SET_ALARM)
                .putExtra(AlarmClock.EXTRA_HOUR, hour)
                .putExtra(AlarmClock.EXTRA_MINUTES, minute)
                .putExtra(AlarmClock.EXTRA_SKIP_UI, false);
        return start(a, intent, spokenTime + " ka alarm laga raha hoon.");
    }
}
