package com.myjarvis.app;

import android.Manifest;
import android.accessibilityservice.AccessibilityService;
import android.app.KeyguardManager;
import android.app.NotificationManager;
import android.app.SearchManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.media.AudioManager;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;
import android.net.Uri;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Environment;
import android.os.StatFs;
import android.provider.AlarmClock;
import android.provider.MediaStore;
import android.provider.Settings;
import android.view.KeyEvent;

import org.json.JSONArray;
import org.json.JSONObject;

import java.net.HttpURLConnection;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/** Har command ko phone par karta hai. Jo kaam nahi hua use "ho gaya" nahi kehta. */
final class Actions {
    private static final Random RANDOM = new Random();
    private static final String NEED_SCREEN =
            "इसके लिए Screen control चालू करना होगा। App में Settings, फिर Permissions खोलिए।";
    private static final String NEED_LAUNCH =
            "पीछे से app खोलने के लिए Screen control या 'Display over other apps' की अनुमति दीजिए।";

    private Actions() {
    }

    private static String pick(String... options) {
        return options[RANDOM.nextInt(options.length)];
    }

    private static JarvisAccessibilityService screen() {
        return JarvisAccessibilityService.instance;
    }

    static boolean canLaunch(Context c) {
        return MainActivity.visible || screen() != null || Settings.canDrawOverlays(c);
    }

    static boolean locked(Context c) {
        KeyguardManager keyguard = (KeyguardManager) c.getSystemService(Context.KEYGUARD_SERVICE);
        return keyguard != null && keyguard.isKeyguardLocked();
    }

    static boolean start(Context c, Intent intent) {
        if (!canLaunch(c)) return false;
        try {
            Context from = screen() != null ? screen() : c;
            from.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private static Result launch(Context c, Intent intent, String say, long wait) {
        if (!canLaunch(c)) return Result.fail(NEED_LAUNCH);
        if (!start(c, intent)) return Result.fail("इस काम के लिए कोई app नहीं मिला या अनुमति नहीं है।");
        if (locked(c)) return Result.ok(say + " Phone locked है, unlock करके देखिए।", wait);
        return Result.ok(say, wait);
    }

    private static Intent view(String url) {
        return new Intent(Intent.ACTION_VIEW, Uri.parse(url));
    }

    private static boolean installed(Context c, String pkg) {
        return c.getPackageManager().getLaunchIntentForPackage(pkg) != null;
    }

    private static Intent web(Context c, String url) {
        Intent i = view(url);
        if (installed(c, "com.android.chrome")) i.setPackage("com.android.chrome");
        return i;
    }

    private static void later(long ms, Runnable r) {
        Bus.MAIN.postDelayed(r, ms);
    }

    /** Bhavishya ka samay Hindi mein: "आज शाम 4 बजे". */
    static String spokenTime(long millis) {
        Calendar then = Calendar.getInstance();
        then.setTimeInMillis(millis);
        Calendar day = Calendar.getInstance();
        String prefix = null;
        String[] names = {"आज", "कल", "परसों"};
        for (int i = 0; i < names.length && prefix == null; i++) {
            if (day.get(Calendar.YEAR) == then.get(Calendar.YEAR)
                    && day.get(Calendar.DAY_OF_YEAR) == then.get(Calendar.DAY_OF_YEAR)) prefix = names[i];
            day.add(Calendar.DAY_OF_YEAR, 1);
        }
        if (prefix == null) prefix = new SimpleDateFormat("d MMMM", new Locale("hi", "IN")).format(new Date(millis));
        return prefix + " " + clock(then.get(Calendar.HOUR_OF_DAY), then.get(Calendar.MINUTE));
    }

    static String clock(int hour, int minute) {
        String part = hour >= 4 && hour < 12 ? "सुबह" : hour >= 12 && hour < 16 ? "दोपहर"
                : hour >= 16 && hour < 20 ? "शाम" : "रात";
        int h = hour % 12 == 0 ? 12 : hour % 12;
        return part + " " + (minute == 0 ? String.valueOf(h) : String.format(Locale.ENGLISH, "%d:%02d", h, minute)) + " बजे";
    }

    static int battery(Context c) {
        BatteryManager bm = (BatteryManager) c.getSystemService(Context.BATTERY_SERVICE);
        return bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY);
    }

    static boolean online(Context c) {
        ConnectivityManager cm = (ConnectivityManager) c.getSystemService(Context.CONNECTIVITY_SERVICE);
        NetworkCapabilities n = cm.getNetworkCapabilities(cm.getActiveNetwork());
        return n != null && n.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
    }

    private static Result secret(String say) {
        Result r = Result.ok(say);
        r.secret = true;
        return r;
    }

    static void run(Context c, Cmd cmd, Result.Done done) {
        try {
            Result r = execute(c, cmd, done);
            if (r != null) done.done(r);
        } catch (Exception e) {
            done.done(Result.fail("ये काम नहीं हो पाया (" + e.getClass().getSimpleName() + ")।"));
        }
    }

    /** null lautane ka matlab: jawab baad mein done se aayega. */
    private static Result execute(Context c, Cmd cmd, Result.Done done) throws Exception {
        String name = Prefs.name(c);
        switch (cmd.type) {
            // ---------- baatcheet ----------
            case HELLO: {
                Result r = Result.ask(pick("जी, बोलिए।", "हाँ जी, मैं सुन रही हूँ।", "नमस्ते! बताइए, क्या करूँ?"),
                        (text, d) -> Assistant.get(c).fresh(text, d));
                r.chatSlot = true;
                return r;
            }
            case HOW_ARE_YOU: {
                Result r = Result.ask(pick("मैं बहुत अच्छी हूँ, पूछने के लिए शुक्रिया। आप कैसे हैं?",
                        "एकदम बढ़िया! आपका दिन कैसा जा रहा है?"), (text, d) -> Assistant.get(c).chatReply(text, d));
                r.chatSlot = true;
                return r;
            }
            case WHO:
                return Result.ok("मैं " + name + " हूँ, आपकी voice assistant। फ़ोन के काम करती हूँ और बातें भी।");
            case THANKS:
                return Result.ok(pick("अरे, इसमें शुक्रिया कैसा!", "खुशी हुई मदद करके।"));
            case JOKE:
                return Result.ok(pick(
                        "टीचर: होमवर्क क्यों नहीं किया? पप्पू: सर, बिजली नहीं थी। टीचर: तो मोमबत्ती जला लेते। पप्पू: माचिस मंदिर वाले कमरे में थी, और मैं नहाया नहीं था।",
                        "मोबाइल ने चार्जर से क्या कहा? तुम्हारे बिना मेरी तो बैटरी ही डाउन रहती है।",
                        "डॉक्टर: आपको आराम की ज़रूरत है। मरीज़: पर मेरी बात तो सुनिए। डॉक्टर: नहीं, पहले अपने फ़ोन को आराम दीजिए।"));
            case LOVE:
                return Result.ok("आपकी बात सुनकर अच्छा लगा। मैं एक assistant हूँ, पर आपकी मदद करने को हमेशा खुशी से तैयार हूँ।");
            case SAD:
                if (Gemini.ready(c)) {
                    Assistant.get(c).chatReply(cmd.raw, done);
                    return null;
                }
                return Result.ask("ओह, सुनकर बुरा लगा। मैं सुन रही हूँ। बताइए, क्या हुआ?",
                        (text, d) -> d.done(Result.ok(
                                "समझ सकती हूँ, ये भारी लग रहा होगा। किसी अपने से भी ये बात ज़रूर बाँटिए। चाहें तो बोलिए 'पापा को कॉल करो'।")));
            case CRISIS:
                return Result.ok("मुझे बहुत अफ़सोस है कि आप इतना भारी महसूस कर रहे हैं। आप अकेले नहीं हैं। "
                        + "अभी टेली-मानस 14416 पर बात कीजिए, ये मुफ़्त है और चौबीस घंटे चलता है। "
                        + "अगर अभी ख़तरा है तो 112 पर फ़ोन कीजिए, और किसी भरोसेमंद इंसान को अपने पास बुलाइए।");
            case GOOD_MORNING:
                return Result.ok("सुप्रभात! आपका दिन बहुत अच्छा हो। अभी बैटरी " + battery(c) + " प्रतिशत है।");
            case GOOD_NIGHT:
                return Result.ok("शुभ रात्रि! अच्छे से सोइए। अलार्म चाहिए तो बता दीजिए।");
            case HELP:
                return Result.ok("आप बोल सकते हैं: यूट्यूब खोलो, पापा को कॉल करो, 4 बजे जेमिनी खोलना, गूगल पर खोज करो, "
                        + "टॉर्च जलाओ, रवि को व्हाट्सएप पर मैसेज भेजो, या कुछ भी पूछिए।");

            // ---------- jankari ----------
            case TIME: {
                Calendar now = Calendar.getInstance();
                return Result.ok("अभी " + clock(now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE)).replace(" बजे", "")
                        + " हुए हैं।");
            }
            case DATE:
                return Result.ok("आज " + new SimpleDateFormat("EEEE, d MMMM yyyy", new Locale("hi", "IN")).format(new Date()) + " है।");
            case BATTERY: {
                BatteryManager bm = (BatteryManager) c.getSystemService(Context.BATTERY_SERVICE);
                return Result.ok("बैटरी " + battery(c) + " प्रतिशत है" + (bm.isCharging() ? " और चार्ज हो रही है।" : "।"));
            }
            case STORAGE: {
                StatFs fs = new StatFs(Environment.getDataDirectory().getPath());
                return Result.ok(String.format(Locale.ENGLISH, "%.1f GB में से %.1f GB खाली है।",
                        fs.getTotalBytes() / 1e9, fs.getAvailableBytes() / 1e9));
            }
            case NETWORK:
                return Result.ok(online(c) ? "इंटरनेट जुड़ा हुआ है।" : "अभी इंटरनेट नहीं जुड़ा है।");
            case WEATHER:
                return weather(c, cmd.target, done);

            // ---------- yaadein, screen padhna ----------
            case REMEMBER:
                Store.add(c, Store.MEMORIES, Store.entry("text", cmd.body), 100);
                return Result.ok("ठीक है, याद रख लिया: " + cmd.body);
            case RECALL: {
                JSONArray memories = Store.list(c, Store.MEMORIES);
                if (memories.length() == 0) return Result.ok("आपने अभी मुझे कुछ याद रखने को नहीं कहा है।");
                StringBuilder all = new StringBuilder("मुझे ये याद है: ");
                for (int i = Math.max(0, memories.length() - 6); i < memories.length(); i++) {
                    all.append(memories.getJSONObject(i).optString("text")).append("। ");
                }
                return Result.ok(all.toString());
            }
            case NOTIF_READ:
                if (NotificationService.instance == null) {
                    return Result.fail("Notification पढ़ने की अनुमति नहीं है। Settings में Permissions से चालू कीजिए।");
                }
                return secret(NotificationService.instance.summary());
            case SCREEN_READ: {
                if (screen() == null) return Result.fail(NEED_SCREEN);
                String text = screen().readScreen();
                return secret(text.isEmpty() ? "स्क्रीन पर पढ़ने लायक कुछ नहीं मिला।" : text);
            }

            // ---------- apps ----------
            case OPEN_APP:
                return openApp(c, cmd.target, done);
            case CLOSE_APP:
                if (screen() == null) return Result.fail("Android किसी दूसरे app को बंद करने नहीं देता।");
                screen().performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME);
                return Result.ok("Android app को पूरी तरह बंद करने नहीं देता, इसलिए मैं होम स्क्रीन पर आ गई।");

            // ---------- call aur message ----------
            case CALL:
                return call(c, cmd.target);
            case WHATSAPP:
            case SMS:
                return message(c, cmd.type, cmd.target, cmd.body);
            case EMAIL: {
                Intent mail = new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:"
                        + (cmd.target.contains("@") ? cmd.target : "")))
                        .putExtra(Intent.EXTRA_TEXT, cmd.body);
                return launch(c, mail, "Email का draft खोल दिया है। पता जाँचकर भेजिए।", 1500);
            }

            // ---------- web ----------
            case AI_APP:
                return aiApp(c, cmd, done);
            case YOUTUBE:
            case PLAY_SONG: {
                boolean play = cmd.number == 1;
                Intent i = view("https://www.youtube.com/results?search_query=" + Uri.encode(cmd.target));
                if (installed(c, "com.google.android.youtube")) i.setPackage("com.google.android.youtube");
                Result r = launch(c, i, "YouTube पर " + cmd.target + " खोज रही हूँ।", 2500);
                if (!r.ok || !play || screen() == null || locked(c)) return r;
                later(4000, () -> done.done(screen() != null && screen().tapFirstResult(true)
                        ? Result.ok("YouTube पर " + cmd.target + " का पहला वीडियो खोल दिया।", 1500)
                        : Result.ok("खोज दिखा दी है, वीडियो पर आप tap कर दीजिए।")));
                return null;
            }
            case SEARCH:
                return launch(c, web(c, "https://www.google.com/search?q=" + Uri.encode(cmd.target)),
                        "गूगल पर " + cmd.target + " खोज रही हूँ।", 3500);
            case SEARCH_FIRST:
                // DuckDuckGo ka "\" seedha pehle result par le jata hai
                return launch(c, web(c, "https://duckduckgo.com/?q=" + Uri.encode("\\" + cmd.target)),
                        cmd.target + " का पहला रिज़ल्ट खोल रही हूँ।", 4000);
            case TAP_FIRST:
                if (screen() == null) return Result.fail(NEED_SCREEN);
                later(1500, () -> done.done(screen() != null && screen().tapFirstResult(false)
                        ? Result.ok("पहला रिज़ल्ट खोल दिया।", 2000) : Result.fail("पहला रिज़ल्ट पहचान नहीं पाई।")));
                return null;
            case APP_SEARCH:
                return appSearch(c, cmd.target, cmd.body, done);
            case OPEN_URL: {
                String url = cmd.target.startsWith("http") ? cmd.target : "https://" + cmd.target;
                return launch(c, web(c, url), cmd.target + " खोल रही हूँ।", 3000);
            }
            case WEBSITE: {
                String site = Prefs.text(c, "website", "").trim();
                if (site.isEmpty()) return Result.fail("पहले Settings में अपनी website का पता डाल दीजिए।");
                return launch(c, web(c, site.startsWith("http") ? site : "https://" + site), "आपकी website खोल रही हूँ।", 3000);
            }
            case NAVIGATE:
                if (cmd.target.isEmpty()) {
                    return Result.ask("कहाँ जाना है?", (text, d) -> run(c, new Cmd(Cmd.Type.NAVIGATE, text).target(text), d));
                }
                return launch(c, view("geo:0,0?q=" + Uri.encode(cmd.target)), "मैप पर " + cmd.target + " दिखा रही हूँ।", 2500);

            // ---------- screen control ----------
            case BACK:
                return global(AccessibilityService.GLOBAL_ACTION_BACK, "पीछे गई।");
            case HOME:
                return global(AccessibilityService.GLOBAL_ACTION_HOME, "होम स्क्रीन।");
            case RECENTS:
                return global(AccessibilityService.GLOBAL_ACTION_RECENTS, "हाल के apps ये रहे।");
            case NOTIF_PANEL:
                return global(AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS, "Notification panel खोल दिया।");
            case QUICK_SETTINGS:
                return global(AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS, "Quick settings खोल दी।");
            case LOCK:
                if (Build.VERSION.SDK_INT < 28) return Result.fail("इसके लिए Android 9 या नया चाहिए।");
                return global(AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN, "Phone lock कर दिया।");
            case SCREENSHOT:
                if (Build.VERSION.SDK_INT < 28) return Result.fail("इसके लिए Android 9 या नया चाहिए।");
                if (screen() == null) return Result.fail(NEED_SCREEN);
                Hud.hide();
                later(600, () -> done.done(screen() != null
                        && screen().performGlobalAction(AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT)
                        ? Result.ok("Screenshot ले लिया।", 1500) : Result.fail("Screenshot नहीं हो पाया।")));
                return null;
            case SCROLL_UP:
            case SCROLL_DOWN:
                if (screen() == null) return Result.fail(NEED_SCREEN);
                return screen().scroll(cmd.type == Cmd.Type.SCROLL_DOWN)
                        ? Result.ok("", 900) : Result.fail("Scroll नहीं हो पाया।");
            case TYPE:
                if (screen() == null) return Result.fail(NEED_SCREEN);
                if (Safety.moneyApp(screen().currentPackage())) return Result.fail("Bank या payment app में मैं नहीं लिखती।");
                return screen().type(cmd.body) ? Result.ok("लिख दिया।", 900)
                        : Result.fail("पहले लिखने वाले box पर tap कीजिए। Password वाले box में मैं नहीं लिखती।");
            case TAP:
                return tap(c, cmd.target);

            // ---------- device ----------
            case TORCH_ON:
            case TORCH_OFF:
                return torch(c, cmd.type == Cmd.Type.TORCH_ON);
            case VOLUME_UP:
            case VOLUME_DOWN:
            case VOLUME_SET:
            case MUTE:
            case UNMUTE:
                return volume(c, cmd);
            case BRIGHTNESS_UP:
            case BRIGHTNESS_DOWN:
            case BRIGHTNESS_SET:
                return brightness(c, cmd);
            case SILENT:
            case VIBRATE:
            case NORMAL_SOUND:
                return ringer(c, cmd.type);
            case DND_ON:
            case DND_OFF: {
                NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
                if (!nm.isNotificationPolicyAccessGranted()) return dndPermission(c);
                nm.setInterruptionFilter(cmd.type == Cmd.Type.DND_ON
                        ? NotificationManager.INTERRUPTION_FILTER_PRIORITY : NotificationManager.INTERRUPTION_FILTER_ALL);
                return Result.ok(cmd.type == Cmd.Type.DND_ON ? "Do not disturb चालू।" : "Do not disturb बंद।");
            }
            case WIFI_ON:
            case WIFI_OFF:
                return toggle(c, "WiFi", Build.VERSION.SDK_INT >= 29 ? Settings.Panel.ACTION_WIFI : Settings.ACTION_WIFI_SETTINGS,
                        cmd.type == Cmd.Type.WIFI_ON, done);
            case BLUETOOTH_ON:
            case BLUETOOTH_OFF:
                return toggle(c, "Bluetooth", Settings.ACTION_BLUETOOTH_SETTINGS, cmd.type == Cmd.Type.BLUETOOTH_ON, done);
            case PANEL: {
                String action = Settings.ACTION_SETTINGS;
                if (cmd.target.equals("data")) action = Build.VERSION.SDK_INT >= 29
                        ? Settings.Panel.ACTION_INTERNET_CONNECTIVITY : Settings.ACTION_DATA_ROAMING_SETTINGS;
                else if (cmd.target.equals("hotspot")) action = Settings.ACTION_WIRELESS_SETTINGS;
                else if (cmd.target.equals("airplane")) action = Settings.ACTION_AIRPLANE_MODE_SETTINGS;
                else if (cmd.target.equals("location")) action = Settings.ACTION_LOCATION_SOURCE_SETTINGS;
                else if (cmd.target.equals("display")) action = Settings.ACTION_DISPLAY_SETTINGS;
                return launch(c, new Intent(action), "Settings खोल दी है, स्विच आप दबा दीजिए।", 1500);
            }

            // ---------- samay ----------
            case ALARM:
                return alarm(c, cmd);
            case SHOW_ALARMS:
                return launch(c, new Intent(AlarmClock.ACTION_SHOW_ALARMS), "Alarm की list खोल दी।", 1500);
            case TIMER:
                if (cmd.number <= 0 || cmd.number > 86400) {
                    return Result.ask("कितनी देर का timer?", (text, d) -> {
                        List<Cmd> parsed = Parser.parse(text + " timer", name);
                        Cmd t = parsed.get(0);
                        if (t.type == Cmd.Type.TIMER && t.number > 0) run(c, t, d);
                        else d.done(Result.fail("समय समझ नहीं आया।"));
                    });
                }
                return launch(c, new Intent(AlarmClock.ACTION_SET_TIMER)
                        .putExtra(AlarmClock.EXTRA_LENGTH, cmd.number)
                        .putExtra(AlarmClock.EXTRA_SKIP_UI, true), "Timer लगा दिया।", 1200);
            case REMINDER:
                return reminder(c, cmd);
            case SCHEDULE:
                return schedule(c, cmd);
            case SHOW_TASKS:
                return Result.ok(Scheduler.describe(c));
            case CANCEL_TASKS:
                return Result.confirm("क्या सच में सारे scheduled tasks हटा दूँ? हाँ या ना?", d -> {
                    Scheduler.cancelAll(c);
                    d.done(Result.ok("सारे tasks हटा दिए।"));
                });
            case TRIGGER:
                Scheduler.addTrigger(c, cmd.target, cmd.number, cmd.body);
                return Result.ok("ठीक है, trigger लगा दिया। ये तभी चलेगा जब background listening चालू हो।");

            // ---------- media ----------
            case MEDIA_PLAY:
                return media(c, KeyEvent.KEYCODE_MEDIA_PLAY, "चला रही हूँ।");
            case MEDIA_PAUSE:
                return media(c, KeyEvent.KEYCODE_MEDIA_PAUSE, "रोक दिया।");
            case MEDIA_NEXT:
                return media(c, KeyEvent.KEYCODE_MEDIA_NEXT, "अगला।");
            case MEDIA_PREVIOUS:
                return media(c, KeyEvent.KEYCODE_MEDIA_PREVIOUS, "पिछला।");
            case CAMERA:
                return launch(c, new Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA), "Camera खोल रही हूँ।", 2000);
            case VIDEO_CAMERA:
                return launch(c, new Intent(MediaStore.INTENT_ACTION_VIDEO_CAMERA), "Video camera खोल रही हूँ।", 2000);
            default:
                return Result.fail("ये काम मुझे अभी नहीं आता।");
        }
    }

    // ------------------------------------------------------------ apps

    private static Result openApp(Context c, String spoken, Result.Done done) {
        String key = Text.squash(spoken);
        if (key.equals(Text.squash("settings")) || key.equals(Text.squash("setting"))) {
            return launch(c, new Intent(Settings.ACTION_SETTINGS), "Settings खोल रही हूँ।", 2000);
        }
        if (key.equals(Text.squash("phone")) || key.equals(Text.squash("dialer"))) {
            return launch(c, new Intent(Intent.ACTION_DIAL), "Dialer खोल रही हूँ।", 2000);
        }
        Apps.App app = Apps.find(c, spoken);
        if (app == null) return Result.fail(spoken + " नाम का app इस फ़ोन में नहीं मिला।");
        Intent intent = c.getPackageManager().getLaunchIntentForPackage(app.pkg);
        if (intent == null) return Result.fail(app.label + " खुल नहीं सकता।");
        Result r = launch(c, intent, app.label + " खोल रही हूँ।", 2500);
        if (!r.ok || screen() == null || locked(c)) return r;
        // VERIFY: screen par sach mein wahi app aaya?
        later(2200, () -> {
            String now = screen() == null ? "" : screen().currentPackage();
            if (now.equals(app.pkg)) done.done(Result.ok(app.label + " खुल गया।", 800));
            else if (now.equals(c.getPackageName())) done.done(Result.fail(app.label + " नहीं खुला।"));
            else done.done(Result.ok(app.label + " खोलने को कह दिया है।", 1200));
        });
        return null;
    }

    private static Result appSearch(Context c, String appName, String query, Result.Done done) {
        String q = Uri.encode(query);
        String key = Text.squash(appName);
        String url = null;
        if (key.equals(Text.squash("play store"))) url = "market://search?q=" + q;
        else if (key.equals(Text.squash("amazon"))) url = "https://www.amazon.in/s?k=" + q;
        else if (key.equals(Text.squash("flipkart"))) url = "https://www.flipkart.com/search?q=" + q;
        else if (key.equals(Text.squash("spotify"))) url = "spotify:search:" + q;
        else if (key.equals(Text.squash("wikipedia"))) url = "https://hi.m.wikipedia.org/w/index.php?search=" + q;
        if (url != null) return launch(c, view(url), appName + " पर " + query + " खोज रही हूँ।", 3000);
        if (screen() == null) return Result.fail(NEED_SCREEN);
        Apps.App app = Apps.find(c, appName);
        if (app == null) return Result.fail(appName + " नाम का app नहीं मिला।");
        if (Safety.moneyApp(app.pkg)) return Result.fail("Bank या payment app के अंदर मैं कुछ नहीं करती।");
        Intent intent = c.getPackageManager().getLaunchIntentForPackage(app.pkg);
        if (intent == null || !start(c, intent)) return Result.fail(NEED_LAUNCH);
        later(3500, () -> {
            if (screen() == null || !screen().currentPackage().equals(app.pkg)) {
                done.done(Result.fail(app.label + " खुला नहीं।"));
                return;
            }
            boolean tapped = screen().click("search") || screen().click("खोजें");
            later(1500, () -> {
                if (screen() != null && screen().type(query)) {
                    screen().enter();
                    done.done(Result.ok(app.label + " में " + query + " लिख दिया।", 2000));
                } else {
                    done.done(Result.fail(app.label + " खोल दिया, पर search box " + (tapped ? "में लिख" : "ढूँढ") + " नहीं पाई।"));
                }
            });
        });
        return null;
    }

    private static final String[][] AI = {
            {"gemini", "com.google.android.apps.bard", "https://gemini.google.com/app"},
            {"chatgpt", "com.openai.chatgpt", "https://chatgpt.com/"},
            {"claude", "com.anthropic.claude", "https://claude.ai/new"},
            {"copilot", "com.microsoft.copilot", "https://copilot.microsoft.com/"},
            {"perplexity", "ai.perplexity.app.android", "https://www.perplexity.ai/"},
    };

    private static Result aiApp(Context c, Cmd cmd, Result.Done done) {
        String[] app = AI[0];
        for (String[] a : AI) if (a[0].equals(cmd.target)) app = a;
        String label = app[0];
        String pkg = app[1];
        String prompt = cmd.body;
        boolean send = Text.latinAll(cmd.raw).matches(".*(pucho|puch |ask|bhej|send|search|puchho).*");
        if (!canLaunch(c)) return Result.fail(NEED_LAUNCH);
        Intent share = new Intent(Intent.ACTION_SEND).setType("text/plain").setPackage(pkg)
                .putExtra(Intent.EXTRA_TEXT, prompt);
        boolean shared = installed(c, pkg) && share.resolveActivity(c.getPackageManager()) != null && start(c, share);
        if (!shared) {
            Intent open = c.getPackageManager().getLaunchIntentForPackage(pkg);
            if (open == null) open = web(c, app[2]);
            if (!start(c, open)) return Result.fail(label + " खोल नहीं पाई।");
        }
        if (screen() == null) {
            return Result.ok(shared ? label + " में आपकी बात डाल दी है, भेजना आप कीजिए।"
                    : label + " खोल दिया। लिखने के लिए Screen control चालू करना होगा।", 2000);
        }
        later(4500, () -> {
            if (screen() == null) return;
            boolean written = screen().containsText(prompt) || screen().type(prompt);
            if (!written) {
                done.done(Result.fail(label + " खोल दिया, पर लिखने वाला box नहीं मिला।"));
            } else if (send) {
                later(900, () -> done.done(screen() != null && screen().tapSend()
                        ? Result.ok(label + " से पूछ लिया।", 2000)
                        : Result.ok(label + " में लिख दिया है, send आप दबा दीजिए।")));
            } else {
                done.done(Result.ok(label + " में लिख दिया है। जाँचकर send कीजिए।", 1500));
            }
        });
        return null;
    }

    // ------------------------------------------------------------ call, message

    private static Result call(Context c, String who) {
        if (who.isEmpty()) return Result.ask("किसे कॉल करूँ?", (text, d) -> run(c, new Cmd(Cmd.Type.CALL, text).target(text), d));
        Contacts.Found found = Contacts.find(c, who);
        if (found.error != null) return Result.fail(found.error);
        if (found.matches.size() > 1) {
            return Result.ask("कई contact मिले: " + String.join(", ", Contacts.names(found)) + "। किसे कॉल करूँ? पूरा नाम बोलिए।",
                    (text, d) -> run(c, new Cmd(Cmd.Type.CALL, text).target(text), d));
        }
        String contact = found.matches.keySet().iterator().next();
        String number = found.matches.get(contact);
        boolean direct = number.replaceAll("\\D", "").length() > 4
                && c.checkSelfPermission(Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED;
        Intent intent = new Intent(direct ? Intent.ACTION_CALL : Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(number)));
        return launch(c, intent, direct ? contact + " को कॉल लगा रही हूँ।" : "Number dialer में डाल दिया है।", 2000);
    }

    private static Result message(Context c, Cmd.Type type, String who, String body) {
        if (who.isEmpty()) {
            return Result.ask("किसे message भेजना है?", (text, d) -> d.done(message(c, type, text, body)));
        }
        if (body.isEmpty()) {
            return Result.ask(who + " को क्या लिखूँ?", (text, d) -> d.done(message(c, type, who, text)));
        }
        Contacts.Found found = Contacts.find(c, who);
        if (found.error != null) return Result.fail(found.error);
        if (found.matches.size() > 1) {
            return Result.ask("कई contact मिले: " + String.join(", ", Contacts.names(found)) + "। पूरा नाम बोलिए।",
                    (text, d) -> d.done(message(c, type, text, body)));
        }
        String contact = found.matches.keySet().iterator().next();
        String number = found.matches.get(contact);
        boolean whatsapp = type == Cmd.Type.WHATSAPP;
        Intent intent;
        if (whatsapp) {
            String pkg = installed(c, "com.whatsapp") ? "com.whatsapp" : "com.whatsapp.w4b";
            if (!installed(c, pkg)) return Result.fail("WhatsApp नहीं मिला।");
            intent = view("https://wa.me/" + Contacts.international(number) + "?text=" + Uri.encode(body)).setPackage(pkg);
        } else {
            intent = new Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + Uri.encode(number))).putExtra("sms_body", body);
        }
        if (!canLaunch(c)) return Result.fail(NEED_LAUNCH);
        if (!start(c, intent)) return Result.fail("Message app नहीं खुला।");
        if (screen() == null) {
            return Result.ok(contact + " के लिए message लिख दिया है। जाँचकर send आप दबाइए।", 1500);
        }
        // Bhejne se pehle hamesha poochho
        return Result.confirm(contact + " को ये भेज दूँ: \"" + body + "\"? हाँ या ना?", d -> later(700, () -> {
            String now = screen() == null ? "" : screen().currentPackage();
            boolean rightApp = whatsapp ? now.startsWith("com.whatsapp") : Safety.messagingApp(now);
            if (rightApp && screen().tapSend()) d.done(Result.ok("भेज दिया।"));
            else d.done(Result.fail("Send button नहीं मिला, आप खुद दबा दीजिए।"));
        }));
    }

    private static Result tap(Context c, String label) {
        if (screen() == null) return Result.fail(NEED_SCREEN);
        String pkg = screen().currentPackage();
        if (Safety.moneyApp(pkg)) return Result.fail("Bank या payment app में मैं कुछ नहीं दबाती।");
        Result.Job press = d -> {
            boolean ok = screen() != null && (Text.squash(label).equals("send") ? screen().tapSend() : screen().click(label));
            d.done(ok ? Result.ok("", 1200) : Result.fail(label + " स्क्रीन पर नहीं मिला।"));
        };
        // "send" bolna khud saaf aadesh hai; paise ya mitane wale button par dobara poochho
        if (Safety.riskyLabel(label) && !Text.squash(label).equals("send")) {
            return Result.confirm("'" + label + "' दबाना पक्का है? हाँ या ना?", press);
        }
        boolean ok = Text.squash(label).equals("send") ? screen().tapSend() : screen().click(label);
        return ok ? Result.ok("", 1200) : Result.fail(label + " स्क्रीन पर नहीं मिला।");
    }

    private static Result global(int action, String say) {
        if (screen() == null) return Result.fail(NEED_SCREEN);
        return screen().performGlobalAction(action) ? Result.ok(say, 900) : Result.fail("ये नहीं हो पाया।");
    }

    // ------------------------------------------------------------ device

    private static Result torch(Context c, boolean on) throws Exception {
        CameraManager manager = (CameraManager) c.getSystemService(Context.CAMERA_SERVICE);
        for (String id : manager.getCameraIdList()) {
            Boolean flash = manager.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE);
            if (flash != null && flash) {
                manager.setTorchMode(id, on);
                return Result.ok(on ? "टॉर्च जला दी।" : "टॉर्च बंद कर दी।");
            }
        }
        return Result.fail("इस फ़ोन में टॉर्च नहीं मिली।");
    }

    private static Result volume(Context c, Cmd cmd) {
        AudioManager audio = (AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
        int stream = AudioManager.STREAM_MUSIC;
        int max = audio.getStreamMaxVolume(stream);
        int now = audio.getStreamVolume(stream);
        int step = Math.max(1, max / 5);
        int target = now;
        if (cmd.type == Cmd.Type.VOLUME_UP) target = Math.min(max, now + step);
        else if (cmd.type == Cmd.Type.VOLUME_DOWN) target = Math.max(0, now - step);
        else if (cmd.type == Cmd.Type.VOLUME_SET) target = Math.round(max * cmd.number / 100f);
        if (cmd.type == Cmd.Type.MUTE) {
            audio.adjustStreamVolume(stream, AudioManager.ADJUST_MUTE, AudioManager.FLAG_SHOW_UI);
            return Result.ok("Media mute कर दिया।");
        }
        if (cmd.type == Cmd.Type.UNMUTE) {
            audio.adjustStreamVolume(stream, AudioManager.ADJUST_UNMUTE, AudioManager.FLAG_SHOW_UI);
            return Result.ok("आवाज़ वापस चालू।");
        }
        audio.setStreamVolume(stream, target, AudioManager.FLAG_SHOW_UI);
        return Result.ok("Volume " + Math.round(target * 100f / max) + " प्रतिशत।");
    }

    private static Result brightness(Context c, Cmd cmd) throws Exception {
        if (!Settings.System.canWrite(c)) {
            start(c, new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:" + c.getPackageName())));
            return Result.fail("Brightness बदलने के लिए 'Modify system settings' की अनुमति दीजिए, मैंने वो पेज खोलने की कोशिश की है।");
        }
        int now = Settings.System.getInt(c.getContentResolver(), Settings.System.SCREEN_BRIGHTNESS, 128);
        int target = cmd.type == Cmd.Type.BRIGHTNESS_SET ? Math.round(cmd.number * 2.55f)
                : cmd.type == Cmd.Type.BRIGHTNESS_UP ? now + 60 : now - 60;
        target = Math.max(8, Math.min(255, target));
        Settings.System.putInt(c.getContentResolver(), Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL);
        Settings.System.putInt(c.getContentResolver(), Settings.System.SCREEN_BRIGHTNESS, target);
        return Result.ok("Brightness " + (cmd.type == Cmd.Type.BRIGHTNESS_DOWN ? "कम कर दी।"
                : cmd.type == Cmd.Type.BRIGHTNESS_UP ? "बढ़ा दी।" : "बदल दी।"));
    }

    private static Result dndPermission(Context c) {
        start(c, new Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS));
        return Result.fail("इसके लिए 'Do not disturb access' की अनुमति दीजिए, मैंने वो पेज खोलने की कोशिश की है।");
    }

    private static Result ringer(Context c, Cmd.Type type) {
        AudioManager audio = (AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (type != Cmd.Type.VIBRATE && !nm.isNotificationPolicyAccessGranted()) return dndPermission(c);
        try {
            audio.setRingerMode(type == Cmd.Type.SILENT ? AudioManager.RINGER_MODE_SILENT
                    : type == Cmd.Type.VIBRATE ? AudioManager.RINGER_MODE_VIBRATE : AudioManager.RINGER_MODE_NORMAL);
        } catch (SecurityException e) {
            return dndPermission(c);
        }
        return Result.ok(type == Cmd.Type.SILENT ? "Phone silent कर दिया।"
                : type == Cmd.Type.VIBRATE ? "Vibrate पर लगा दिया।" : "Ringer normal कर दिया।");
    }

    private static Result toggle(Context c, String what, String action, boolean on, Result.Done done) {
        if (!canLaunch(c) || !start(c, new Intent(action))) return Result.fail(NEED_LAUNCH);
        if (screen() == null || locked(c)) {
            return Result.ok(what + " की settings खोल दी है, स्विच आप " + (on ? "चालू" : "बंद") + " कर दीजिए।", 1500);
        }
        later(1800, () -> {
            int state = screen() == null ? -1 : screen().setSwitch(what, on);
            if (state < 0) {
                done.done(Result.ok("Android सीधे " + what + " बदलने नहीं देता। स्विच आप दबा दीजिए।"));
                return;
            }
            later(700, () -> {
                if (screen() != null) screen().performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK);
                done.done(Result.ok(what + (state == 0 ? " पहले से " : " ") + (on ? "चालू" : "बंद")
                        + (state == 0 ? " है।" : " कर दिया।"), 900));
            });
        });
        return null;
    }

    private static Result media(Context c, int key, String say) {
        AudioManager audio = (AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
        audio.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, key));
        audio.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, key));
        return Result.ok(say);
    }

    // ------------------------------------------------------------ samay

    private static Result askTime(Context c, String question, Cmd pending, String prefix) {
        return Result.ask(question, (text, d) -> {
            List<Cmd> parsed = Parser.parse(prefix + " " + text, Prefs.name(c));
            When when = parsed.get(0).when;
            if (when == null || (when.hour < 0 && when.afterSeconds == 0)) {
                d.done(Result.fail("समय समझ नहीं आया। जैसे बोलिए: शाम 6 बजे।"));
                return;
            }
            pending.when = when;
            run(c, pending, d);
        });
    }

    private static Result alarm(Context c, Cmd cmd) {
        When w = cmd.when;
        if (w == null) return askTime(c, "कितने बजे का alarm?", cmd, "alarm");
        long at = w.next(System.currentTimeMillis(), true);
        Calendar time = Calendar.getInstance();
        time.setTimeInMillis(at);
        if (w.repeat != When.Repeat.NONE || at - System.currentTimeMillis() > 24 * 3600_000L) {
            Scheduler.add(c, "reminder", "alarm का समय", at, w.repeat);
            return Result.ok("ठीक है, " + spokenTime(at) + " याद दिला दूँगी।");
        }
        return launch(c, new Intent(AlarmClock.ACTION_SET_ALARM)
                .putExtra(AlarmClock.EXTRA_HOUR, time.get(Calendar.HOUR_OF_DAY))
                .putExtra(AlarmClock.EXTRA_MINUTES, time.get(Calendar.MINUTE))
                .putExtra(AlarmClock.EXTRA_MESSAGE, Prefs.name(c))
                .putExtra(AlarmClock.EXTRA_SKIP_UI, true), spokenTime(at) + " का अलार्म लगा दिया।", 1200);
    }

    private static Result reminder(Context c, Cmd cmd) {
        if (cmd.when == null) return askTime(c, "कब याद दिलाऊँ?", cmd, "remind");
        String what = cmd.body.isEmpty() ? "आपका काम" : cmd.body;
        long at = cmd.when.next(System.currentTimeMillis(), false);
        Scheduler.add(c, "reminder", what, at, cmd.when.repeat);
        return Result.ok("ठीक है, " + spokenTime(at) + " याद दिलाऊँगी: " + what);
    }

    private static Result schedule(Context c, Cmd cmd) {
        // "ye script" kaha par script di nahi: pehle poochho
        if (Text.latinAll(cmd.body).matches("(?i).*(yah|ye|yeh|this|is|vah|vo) (video )?script.*") && !cmd.body.contains(":")) {
            return Result.ask("कौन सी script लिखनी है? अभी बोल दीजिए, या बाद में Tasks में paste कर दीजिए।", (text, d) -> {
                String ai = "gemini";
                for (String[] a : AI) if (Text.latinAll(cmd.body).contains(a[0])) ai = a[0];
                cmd.body(ai + " mein likho " + text);
                d.done(save(c, cmd));
            });
        }
        return save(c, cmd);
    }

    private static Result save(Context c, Cmd cmd) {
        long at = cmd.when.next(System.currentTimeMillis(), false);
        Scheduler.add(c, "command", cmd.body, at, cmd.when.repeat);
        String repeat = cmd.when.repeat == When.Repeat.DAILY ? " और फिर रोज़" : cmd.when.repeat == When.Repeat.WEEKLY ? " और फिर हर हफ़्ते"
                : cmd.when.repeat == When.Repeat.MONTHLY ? " और फिर हर महीने" : "";
        String note = canLaunch(c) ? "" : " ध्यान दें: पीछे से app खोलने की अनुमति अभी नहीं है।";
        return Result.ok("ठीक है, " + spokenTime(at) + repeat + " करूँगी: " + cmd.body + "।" + note);
    }

    // ------------------------------------------------------------ mausam

    private static Result weather(Context c, String spokenCity, Result.Done done) {
        String city = spokenCity.isEmpty() ? Prefs.text(c, "city", "") : spokenCity;
        if (city.trim().isEmpty()) {
            return launch(c, web(c, "https://www.google.com/search?q=" + Uri.encode("आज का मौसम")),
                    "गूगल पर आज का मौसम दिखा रही हूँ। Settings में शहर डालेंगे तो बोलकर बताऊँगी।", 2000);
        }
        new Thread(() -> {
            String say = null;
            try {
                JSONObject place = get("https://geocoding-api.open-meteo.com/v1/search?count=1&language=hi&name="
                        + Uri.encode(city.trim())).getJSONArray("results").getJSONObject(0);
                JSONObject now = get("https://api.open-meteo.com/v1/forecast?latitude=" + place.getDouble("latitude")
                        + "&longitude=" + place.getDouble("longitude")
                        + "&current=temperature_2m,relative_humidity_2m,precipitation&daily=temperature_2m_max,"
                        + "temperature_2m_min,precipitation_probability_max&forecast_days=1&timezone=auto");
                JSONObject current = now.getJSONObject("current");
                JSONObject daily = now.getJSONObject("daily");
                say = place.optString("name", city) + " में अभी " + Math.round(current.getDouble("temperature_2m"))
                        + " डिग्री है। आज अधिकतम " + Math.round(daily.getJSONArray("temperature_2m_max").getDouble(0))
                        + ", न्यूनतम " + Math.round(daily.getJSONArray("temperature_2m_min").getDouble(0))
                        + ", और बारिश की संभावना " + daily.getJSONArray("precipitation_probability_max").optInt(0) + " प्रतिशत।";
            } catch (Exception ignored) {
                // neeche Google par dikha denge
            }
            String answer = say;
            Bus.MAIN.post(() -> done.done(answer != null ? Result.ok(answer)
                    : launch(c, web(c, "https://www.google.com/search?q=" + Uri.encode(city + " weather")),
                    "मौसम गूगल पर दिखा रही हूँ।", 2000)));
        }).start();
        return null;
    }

    private static JSONObject get(String url) throws Exception {
        HttpURLConnection connection = (HttpURLConnection) new URL(url).openConnection();
        connection.setConnectTimeout(8000);
        connection.setReadTimeout(8000);
        try {
            return new JSONObject(Gemini.read(connection.getInputStream()));
        } finally {
            connection.disconnect();
        }
    }
}
