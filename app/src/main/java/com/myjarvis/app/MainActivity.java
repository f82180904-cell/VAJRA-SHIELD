package com.myjarvis.app;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.KeyguardManager;
import android.app.NotificationManager;
import android.app.TimePickerDialog;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.os.SystemClock;
import android.provider.Settings;
import android.speech.tts.TextToSpeech;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/** Ek hi screen, paanch hisse: Home, Chat, Tasks, Control, Settings. */
public class MainActivity extends Activity implements Bus.Listener {
    static boolean visible;
    static boolean talkRequested;     // sirf app ke andar se set hota hai

    private static final String[] TABS = {"⌂\nHome", "💬\nChat", "⏱\nTasks", "🎛\nControl", "⚙\nSettings"};
    private static final int REQUEST_PERMISSIONS = 1;
    private static final int REQUEST_UNLOCK = 2;

    private LinearLayout root;
    private FrameLayout content;
    private LinearLayout nav;
    private TextView header;
    private TextView pill;
    private TextView caption;
    private LinearLayout chatList;
    private ScrollView chatScroll;
    private ScrollView scroll;
    private int tab;
    private boolean unlocked;
    private boolean unlocking;
    private long leftAt;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        root = Ui.column(this);
        root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{Ui.BG_TOP, Ui.BG, Ui.BG}));
        root.setFitsSystemWindows(true);

        LinearLayout bar = Ui.row(this);
        bar.setPadding(dp(18), dp(14), dp(18), dp(8));
        header = Ui.text(this, "", 21, Ui.TEXT);
        header.setTypeface(Typeface.DEFAULT_BOLD);
        header.setLetterSpacing(0.08f);
        bar.addView(header, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        pill = Ui.text(this, "", 12, Ui.CYAN);
        pill.setPadding(dp(12), dp(5), dp(12), dp(5));
        pill.setBackground(Ui.shape(this, Ui.PANEL, Ui.EDGE, 20));
        bar.addView(pill);
        root.addView(bar);

        content = new FrameLayout(this);
        root.addView(content, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));

        nav = Ui.row(this);
        nav.setBackgroundColor(Color.parseColor("#E6081020"));
        for (int i = 0; i < TABS.length; i++) {
            final int index = i;
            TextView item = Ui.text(this, TABS[i], 11, Ui.MUTED);
            item.setGravity(Gravity.CENTER);
            item.setPadding(0, dp(8), 0, dp(10));
            item.setOnClickListener(v -> show(index));
            nav.addView(item, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        }
        root.addView(nav);
        setContentView(root);
        getWindow().setStatusBarColor(Ui.BG_TOP);
        getWindow().setNavigationBarColor(Color.parseColor("#081020"));

        Speaker.init(this);
        show(0);
        if (!Prefs.flag(this, "welcomed", false)) welcome();
        handleIntent(getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleIntent(intent);
    }

    private void handleIntent(Intent intent) {
        String token = intent.getStringExtra("run");
        if (token == null) return;
        intent.removeExtra("run");
        String command = Prefs.text(this, "run:" + token, "");
        if (command.isEmpty()) return;
        Prefs.get(this).edit().remove("run:" + token).apply();
        Bus.MAIN.postDelayed(() -> Assistant.get(this).runScheduled(command), 800);
    }

    @Override
    protected void onResume() {
        super.onResume();
        visible = true;
        Hud.hide();
        Bus.add(this);
        if (Prefs.flag(this, "lock", false) && (!unlocked || SystemClock.elapsedRealtime() - leftAt > 30_000)) lock();
        else root.setVisibility(View.VISIBLE);
        if (Prefs.flag(this, "wake", false) && !WakeService.running && granted(Manifest.permission.RECORD_AUDIO)) {
            WakeService.start(this);
        }
        if (talkRequested) {
            talkRequested = false;
            Bus.MAIN.postDelayed(() -> Voice.get(this).start(), 400);
        }
        show(tab);
    }

    @Override
    protected void onPause() {
        super.onPause();
        visible = false;
        leftAt = SystemClock.elapsedRealtime();
        Bus.remove(this);
    }

    private void lock() {
        KeyguardManager keyguard = (KeyguardManager) getSystemService(KEYGUARD_SERVICE);
        if (!keyguard.isDeviceSecure()) {
            root.setVisibility(View.VISIBLE);
            return;
        }
        root.setVisibility(View.INVISIBLE);
        if (unlocking) return;
        unlocking = true;
        @SuppressWarnings("deprecation")
        Intent ask = keyguard.createConfirmDeviceCredentialIntent(Prefs.name(this), "App kholne ke liye phone ka lock kholiye");
        startActivityForResult(ask, REQUEST_UNLOCK);
    }

    @Override
    protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request != REQUEST_UNLOCK) return;
        unlocking = false;
        if (result == RESULT_OK) {
            unlocked = true;
            leftAt = SystemClock.elapsedRealtime();
            root.setVisibility(View.VISIBLE);
        } else {
            finish();
        }
    }

    // ------------------------------------------------------------ events

    @Override
    public void onState(Bus.State state, String text) {
        pill.setText(label(state));
        if (caption != null && !text.isEmpty()) caption.setText(text);
    }

    @Override
    public void onMessage(boolean user, String text) {
        if (chatList != null && tab == 1) bubble(user, text);
        if (caption != null && !user) caption.setText(text);
    }

    private static String label(Bus.State state) {
        switch (state) {
            case STANDBY: return "● Standby";
            case LISTENING: return "● Sun rahi hoon";
            case THINKING: return "● Soch rahi hoon";
            case SPEAKING: return "● Bol rahi hoon";
            case EXECUTING: return "● Kaam chal raha";
            case CONFIRM: return "● Haan ya na?";
            case DONE: return "● Ho gaya";
            case ERROR: return "● Dikkat";
            default: return "● Ready";
        }
    }

    // ------------------------------------------------------------ helpers

    private int dp(float v) {
        return Ui.dp(this, v);
    }

    private boolean granted(String permission) {
        return checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED;
    }

    private void toast(String text) {
        Toast.makeText(this, text, Toast.LENGTH_LONG).show();
    }

    private AlertDialog.Builder dialog() {
        return new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert);
    }

    private void open(Intent intent) {
        try {
            startActivity(intent);
        } catch (Exception e) {
            toast("Ye page is phone mein seedha nahi khulta. Phone Settings mein dhoondhiye.");
        }
    }

    private Intent details() {
        return new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName()));
    }

    /** Button wala command: seedha chalao aur jawab sunao. */
    private void direct(Cmd.Type type) {
        Actions.run(getApplicationContext(), new Cmd(type, type.name()), r -> Voice.get(this).deliver(r));
    }

    private void say(String command) {
        Voice.get(this).answer(command);
    }

    private void show(int index) {
        tab = index;
        for (int i = 0; i < nav.getChildCount(); i++) {
            TextView item = (TextView) nav.getChildAt(i);
            item.setTextColor(i == index ? Ui.CYAN : Ui.MUTED);
            item.setBackground(i == index ? Ui.shape(this, 0x1F22D3EE, 0, 14) : null);
        }
        header.setText(Prefs.name(this).toUpperCase(Locale.ROOT));
        pill.setText(label(Bus.state));
        int y = scroll != null && content.indexOfChild(scroll) >= 0 && Integer.valueOf(index).equals(scroll.getTag())
                ? scroll.getScrollY() : 0;
        content.removeAllViews();
        caption = null;
        chatList = null;
        if (index == 1) {
            content.addView(chat());
            return;
        }
        LinearLayout page = Ui.column(this);
        page.setPadding(dp(14), dp(4), dp(14), dp(24));
        if (index == 0) home(page);
        else if (index == 2) tasks(page);
        else if (index == 3) control(page);
        else settings(page);
        scroll = new ScrollView(this);
        scroll.setTag(index);
        scroll.addView(page);
        content.addView(scroll);
        final ScrollView current = scroll;
        current.post(() -> current.scrollTo(0, y));
    }

    private void grid(LinearLayout parent, int columns, List<Button> buttons) {
        LinearLayout row = null;
        for (int i = 0; i < buttons.size(); i++) {
            if (i % columns == 0) {
                row = Ui.row(this);
                parent.addView(row, Ui.wide(this, 0, 0));
            }
            row.addView(buttons.get(i), Ui.share(this));
        }
        for (int i = buttons.size(); row != null && i % columns != 0; i++) row.addView(new View(this), Ui.share(this));
    }

    private Button chip(String label, View.OnClickListener click) {
        return Ui.button(this, label, Ui.CYAN, click);
    }

    private TextView line(LinearLayout parent, String text, int color) {
        TextView t = Ui.text(this, text, 14, color);
        t.setPadding(0, dp(3), 0, dp(3));
        parent.addView(t);
        return t;
    }

    // ------------------------------------------------------------ home

    private void home(LinearLayout page) {
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        String greeting = hour < 4 ? "Raat ho gayi" : hour < 12 ? "Suprabhat" : hour < 17 ? "Namaste" : "Shubh sandhya";
        TextView hello = Ui.text(this, greeting + "!  Main " + Prefs.name(this) + " hoon.", 18, Ui.ICE);
        hello.setGravity(Gravity.CENTER);
        page.addView(hello, Ui.wide(this, 6, 0));

        OrbView orb = new OrbView(this);
        orb.setContentDescription("Bolne ke liye dabaiye");
        orb.setOnClickListener(v -> talk());
        LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(dp(230), dp(230));
        size.gravity = Gravity.CENTER_HORIZONTAL;
        page.addView(orb, size);

        caption = Ui.text(this, Bus.caption.isEmpty() ? "Gola dabaiye aur boliye" : Bus.caption, 16, Ui.TEXT);
        caption.setGravity(Gravity.CENTER);
        page.addView(caption, Ui.wide(this, 0, 10));

        LinearLayout answers = Ui.row(this);
        answers.addView(Ui.button(this, "🎤 Bolein", Ui.CYAN, v -> talk()), Ui.share(this));
        if (Assistant.get(this).waiting()) {
            answers.addView(Ui.button(this, "हाँ", Ui.GREEN, v -> say("haan")), Ui.share(this));
            answers.addView(Ui.button(this, "ना", Ui.AMBER, v -> say("nahi")), Ui.share(this));
        }
        answers.addView(Ui.button(this, "■ Roko", Ui.RED, v -> Voice.get(this).cancel()), Ui.share(this));
        page.addView(answers);

        LinearLayout wake = Ui.panel(this);
        Switch background = Ui.toggle(this, "Background mein \"" + Prefs.name(this) + "\" sunna", WakeService.running);
        background.setOnCheckedChangeListener((v, on) -> setWake(on));
        wake.addView(background);
        line(wake, WakeService.running
                ? (WakeService.problem.isEmpty() ? "Chalu hai. Naam boliye, chup rahenge to main poochhungi." : WakeService.problem)
                : "Band hai. Chalu karne par notification dikhta rahega.", Ui.MUTED);
        page.addView(wake);

        page.addView(Ui.title(this, "JHATPAT"));
        List<Button> quick = new ArrayList<>();
        quick.add(chip("Torch", v -> direct(Cmd.Type.TORCH_ON)));
        quick.add(chip("Torch band", v -> direct(Cmd.Type.TORCH_OFF)));
        quick.add(chip("YouTube", v -> say("youtube kholo")));
        quick.add(chip("Mausam", v -> say("aaj ka mausam batao")));
        quick.add(chip("Time", v -> direct(Cmd.Type.TIME)));
        quick.add(chip("Joke", v -> direct(Cmd.Type.JOKE)));
        grid(page, 3, quick);

        page.addView(Ui.title(this, "HAALAT"));
        LinearLayout status = Ui.panel(this);
        line(status, "Battery: " + Actions.battery(this) + "%     Internet: " + (Actions.online(this) ? "haan" : "nahi"), Ui.TEXT);
        line(status, "Screen control: " + (JarvisAccessibilityService.instance != null ? "chalu ✅" : "band ⚠️"), Ui.TEXT);
        line(status, "Background se app kholna: " + (JarvisAccessibilityService.instance != null
                || Settings.canDrawOverlays(this) ? "ho sakta hai ✅" : "anumati chahiye ⚠️"), Ui.TEXT);
        line(status, "AI dimaag (Gemini): " + (Gemini.ready(this) ? "juda hua ✅" : "key nahi, sirf commands"), Ui.TEXT);
        page.addView(status);

        page.addView(Ui.title(this, "AANE WALE TASKS"));
        LinearLayout upcoming = Ui.panel(this);
        line(upcoming, Scheduler.describe(this), Ui.TEXT);
        page.addView(upcoming);

        page.addView(Ui.title(this, "HAAL KI GATIVIDHI"));
        LinearLayout recent = Ui.panel(this);
        JSONArray log = Store.list(this, Store.LOG);
        for (int i = log.length() - 1; i >= Math.max(0, log.length() - 4); i--) {
            JSONObject entry = log.optJSONObject(i);
            line(recent, "• " + entry.optString("what") + "  →  " + entry.optString("result"), Ui.MUTED);
        }
        if (log.length() == 0) line(recent, "Abhi kuch nahi.", Ui.MUTED);
        page.addView(recent);
    }

    private void talk() {
        if (!granted(Manifest.permission.RECORD_AUDIO)) {
            requestBasics();
            return;
        }
        Voice.get(this).start();
    }

    private void setWake(boolean on) {
        Prefs.set(this, "wake", on);
        if (!on) {
            WakeService.stop(this);
        } else if (!granted(Manifest.permission.RECORD_AUDIO)) {
            requestBasics();
        } else if (!WakeService.start(this)) {
            toast("Service shuru nahi hui: " + WakeService.problem);
        }
        Bus.MAIN.postDelayed(() -> {
            if (visible && (tab == 0 || tab == 4)) show(tab);
        }, 800);
    }

    // ------------------------------------------------------------ chat

    private View chat() {
        LinearLayout page = Ui.column(this);
        page.setPadding(dp(12), 0, dp(12), dp(8));
        chatList = Ui.column(this);
        chatScroll = new ScrollView(this);
        chatScroll.addView(chatList);
        page.addView(chatScroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        JSONArray messages = Store.list(this, Store.CHAT);
        for (int i = Math.max(0, messages.length() - 40); i < messages.length(); i++) {
            JSONObject m = messages.optJSONObject(i);
            bubble(m.optBoolean("user"), m.optString("text"));
        }
        if (messages.length() == 0) bubble(false, "नमस्ते! कुछ भी पूछिए या काम बताइए। लिखकर या बोलकर, दोनों चलेगा।");

        LinearLayout row = Ui.row(this);
        EditText input = Ui.input(this, "Yahan likhiye…", "");
        input.setMaxLines(4);
        row.addView(input, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        Button send = chip("➤", v -> {
            String text = input.getText().toString().trim();
            if (text.isEmpty()) return;
            input.setText("");
            say(text);
        });
        Button mic = chip("🎤", v -> talk());
        row.addView(send, new LinearLayout.LayoutParams(dp(54), ViewGroup.LayoutParams.WRAP_CONTENT));
        row.addView(mic, new LinearLayout.LayoutParams(dp(54), ViewGroup.LayoutParams.WRAP_CONTENT));
        page.addView(row);
        return page;
    }

    private void bubble(boolean user, String text) {
        TextView t = Ui.text(this, text, 15, Ui.TEXT);
        t.setTextIsSelectable(true);
        t.setPadding(dp(14), dp(10), dp(14), dp(10));
        t.setBackground(Ui.shape(this, user ? 0x3322D3EE : 0x338B5CF6, user ? 0x6622D3EE : 0x668B5CF6, 18));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        p.gravity = user ? Gravity.END : Gravity.START;
        p.setMargins(user ? dp(50) : 0, dp(4), user ? 0 : dp(50), dp(4));
        chatList.addView(t, p);
        final ScrollView s = chatScroll;
        s.post(() -> s.fullScroll(View.FOCUS_DOWN));
    }

    // ------------------------------------------------------------ tasks

    private void tasks(LinearLayout page) {
        page.addView(Ui.button(this, "＋ Naya task (samay par)", Ui.CYAN, v -> editTask(null)));
        page.addView(Ui.button(this, "＋ Naya trigger (battery / headphone / charger)", Ui.VIOLET, v -> editTrigger()));
        page.addView(Ui.title(this, "TASK CENTER"));
        JSONArray tasks = Store.list(this, Store.TASKS);
        if (tasks.length() == 0) line(page, "Koi task nahi. Boliye: \"4 baje Gemini kholna\".", Ui.MUTED);
        SimpleDateFormat format = new SimpleDateFormat("EEE d MMM, h:mm a", Locale.ENGLISH);
        for (int i = tasks.length() - 1; i >= 0; i--) {
            JSONObject t = tasks.optJSONObject(i);
            int id = t.optInt("id");
            boolean trigger = t.optString("type").equals("trigger");
            boolean on = t.optBoolean("enabled");
            LinearLayout card = Ui.panel(this);
            String when = trigger ? "Jab " + t.optString("trigger")
                    + (t.optString("trigger").equals("battery") ? " ≤ " + t.optInt("level") + "%" : " jude")
                    : format.format(new Date(t.optLong("at")))
                    + (t.optString("repeat").equals("NONE") ? "" : "  •  " + t.optString("repeat").toLowerCase(Locale.ROOT));
            line(card, when, Ui.CYAN);
            line(card, (t.optString("type").equals("reminder") ? "Yaad dilana: " : "") + t.optString("command"), Ui.TEXT);
            line(card, on ? "Chalu" : t.optBoolean("done") ? "Pura ho chuka" : "Ruka hua", on ? Ui.GREEN : Ui.MUTED);
            LinearLayout row = Ui.row(this);
            row.addView(chip(on ? "Roko" : "Chalu karo", v -> {
                Scheduler.setEnabled(this, id, !on);
                show(2);
            }), Ui.share(this));
            if (!trigger) row.addView(chip("Badlo", v -> editTask(t)), Ui.share(this));
            row.addView(Ui.button(this, "Hatao", Ui.RED, v -> {
                Scheduler.delete(this, id);
                show(2);
            }), Ui.share(this));
            card.addView(row);
            page.addView(card);
        }
        line(page, "Phone locked ho to app kholne wale task notification dete hain; tap karte hi chalte hain.", Ui.MUTED);
    }

    private void editTask(JSONObject old) {
        LinearLayout box = Ui.column(this);
        box.setPadding(dp(18), dp(8), dp(18), 0);
        EditText command = Ui.input(this, "Kya karna hai? jaise: gemini mein likho …",
                old == null ? "" : old.optString("command"));
        command.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        command.setMaxLines(6);
        box.addView(command);
        Calendar at = Calendar.getInstance();
        if (old != null) at.setTimeInMillis(old.optLong("at"));
        else at.add(Calendar.HOUR_OF_DAY, 1);
        Button date = chip("", null);
        Button time = chip("", null);
        Runnable labels = () -> {
            date.setText("Tareekh: " + new SimpleDateFormat("EEE d MMM", Locale.ENGLISH).format(at.getTime()));
            time.setText("Samay: " + new SimpleDateFormat("h:mm a", Locale.ENGLISH).format(at.getTime()));
        };
        labels.run();
        date.setOnClickListener(v -> new DatePickerDialog(this, (picker, y, m, d) -> {
            at.set(y, m, d);
            labels.run();
        }, at.get(Calendar.YEAR), at.get(Calendar.MONTH), at.get(Calendar.DAY_OF_MONTH)).show());
        time.setOnClickListener(v -> new TimePickerDialog(this, (picker, h, m) -> {
            at.set(Calendar.HOUR_OF_DAY, h);
            at.set(Calendar.MINUTE, m);
            labels.run();
        }, at.get(Calendar.HOUR_OF_DAY), at.get(Calendar.MINUTE), false).show());
        box.addView(date);
        box.addView(time);
        RadioGroup repeat = new RadioGroup(this);
        repeat.setOrientation(RadioGroup.HORIZONTAL);
        String[] names = {"Ek baar", "Roz", "Hafte", "Mahine"};
        When.Repeat current = old == null ? When.Repeat.NONE : When.Repeat.valueOf(old.optString("repeat", "NONE"));
        for (int i = 0; i < names.length; i++) {
            RadioButton r = new RadioButton(this);
            r.setText(names[i]);
            r.setTextColor(Ui.TEXT);
            r.setId(100 + i);
            repeat.addView(r);
        }
        repeat.check(100 + current.ordinal());
        box.addView(repeat);
        dialog().setTitle(old == null ? "Naya task" : "Task badlein").setView(box)
                .setPositiveButton("Save", (d, w) -> {
                    String text = command.getText().toString().trim();
                    if (text.isEmpty()) {
                        toast("Pehle likhiye ki kya karna hai.");
                        return;
                    }
                    at.set(Calendar.SECOND, 0);
                    long when = at.getTimeInMillis();
                    When.Repeat chosen = When.Repeat.values()[Math.max(0, repeat.getCheckedRadioButtonId() - 100)];
                    long now = System.currentTimeMillis();
                    if (when <= now) {
                        when = When.following(when, chosen == When.Repeat.NONE ? When.Repeat.DAILY : chosen, now);
                    }
                    String type = old == null ? "command" : old.optString("type", "command");
                    if (old != null) Scheduler.delete(this, old.optInt("id"));
                    Scheduler.add(this, type, text, when, chosen);
                    show(2);
                })
                .setNegativeButton("Cancel", null).show();
    }

    private void editTrigger() {
        LinearLayout box = Ui.column(this);
        box.setPadding(dp(18), dp(8), dp(18), 0);
        RadioGroup kind = new RadioGroup(this);
        String[] labels = {"Battery kam ho", "Headphone jude", "Charger lage"};
        for (int i = 0; i < labels.length; i++) {
            RadioButton r = new RadioButton(this);
            r.setText(labels[i]);
            r.setTextColor(Ui.TEXT);
            r.setId(200 + i);
            kind.addView(r);
        }
        kind.check(200);
        EditText level = Ui.input(this, "Battery % (jaise 20)", "20");
        level.setInputType(InputType.TYPE_CLASS_NUMBER);
        EditText command = Ui.input(this, "Kya karna hai? jaise: music chalao", "batao");
        box.addView(kind);
        box.addView(level);
        box.addView(command);
        dialog().setTitle("Naya trigger").setView(box).setPositiveButton("Save", (d, w) -> {
            String[] types = {"battery", "headphone", "charger"};
            int percent = 20;
            try {
                percent = Integer.parseInt(level.getText().toString().trim());
            } catch (NumberFormatException ignored) {
                // khali ho to 20
            }
            Scheduler.addTrigger(this, types[Math.max(0, kind.getCheckedRadioButtonId() - 200)], percent,
                    command.getText().toString().trim());
            if (!WakeService.running) toast("Triggers tabhi chalenge jab background sunna chalu ho.");
            show(2);
        }).setNegativeButton("Cancel", null).show();
    }

    // ------------------------------------------------------------ control

    private void control(LinearLayout page) {
        control(page, "ROSHNI AUR AWAAZ", new Object[][]{
                {"Torch on", Cmd.Type.TORCH_ON}, {"Torch off", Cmd.Type.TORCH_OFF},
                {"Volume +", Cmd.Type.VOLUME_UP}, {"Volume −", Cmd.Type.VOLUME_DOWN},
                {"Mute", Cmd.Type.MUTE}, {"Unmute", Cmd.Type.UNMUTE},
                {"Brightness +", Cmd.Type.BRIGHTNESS_UP}, {"Brightness −", Cmd.Type.BRIGHTNESS_DOWN},
                {"Silent", Cmd.Type.SILENT}, {"Vibrate", Cmd.Type.VIBRATE},
                {"Ringer normal", Cmd.Type.NORMAL_SOUND}, {"DND on", Cmd.Type.DND_ON}, {"DND off", Cmd.Type.DND_OFF}});
        control(page, "CONNECTIVITY", new Object[][]{
                {"WiFi on", Cmd.Type.WIFI_ON}, {"WiFi off", Cmd.Type.WIFI_OFF},
                {"Bluetooth on", Cmd.Type.BLUETOOTH_ON}, {"Bluetooth off", Cmd.Type.BLUETOOTH_OFF}});
        control(page, "SCREEN", new Object[][]{
                {"Home", Cmd.Type.HOME}, {"Recent apps", Cmd.Type.RECENTS},
                {"Notifications", Cmd.Type.NOTIF_PANEL}, {"Quick settings", Cmd.Type.QUICK_SETTINGS},
                {"Screenshot", Cmd.Type.SCREENSHOT}, {"Lock", Cmd.Type.LOCK},
                {"Notification padho", Cmd.Type.NOTIF_READ}, {"Camera", Cmd.Type.CAMERA}});
        control(page, "MEDIA", new Object[][]{
                {"⏮ Pichla", Cmd.Type.MEDIA_PREVIOUS}, {"▶ Play", Cmd.Type.MEDIA_PLAY},
                {"⏸ Pause", Cmd.Type.MEDIA_PAUSE}, {"⏭ Agla", Cmd.Type.MEDIA_NEXT}});

        page.addView(Ui.title(this, "APPS"));
        EditText filter = Ui.input(this, "App ka naam likhiye…", "");
        page.addView(filter);
        LinearLayout results = Ui.column(this);
        page.addView(results);
        List<Apps.App> apps = Apps.all(this);
        apps.sort((a, b) -> a.label.compareToIgnoreCase(b.label));
        Consumer<String> fill = query -> {
            results.removeAllViews();
            List<Button> buttons = new ArrayList<>();
            for (Apps.App app : apps) {
                if (!query.isEmpty() && !app.label.toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT))
                        && Text.match(query, app.label) < 40) continue;
                buttons.add(chip(app.label, v -> {
                    Intent intent = getPackageManager().getLaunchIntentForPackage(app.pkg);
                    if (intent != null) open(intent);
                }));
                if (buttons.size() == 12) break;
            }
            grid(results, 2, buttons);
        };
        fill.accept("");
        filter.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                fill.accept(s.toString().trim());
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    private void control(LinearLayout page, String title, Object[][] items) {
        page.addView(Ui.title(this, title));
        List<Button> buttons = new ArrayList<>();
        for (Object[] item : items) {
            Cmd.Type type = (Cmd.Type) item[1];
            buttons.add(chip((String) item[0], v -> direct(type)));
        }
        grid(page, 2, buttons);
    }

    // ------------------------------------------------------------ settings

    private void settings(LinearLayout page) {
        page.addView(Ui.title(this, "ASSISTANT KA NAAM"));
        LinearLayout naming = Ui.panel(this);
        EditText name = Ui.input(this, "Jaise: Jarvis, Priya, Maya", Prefs.name(this));
        naming.addView(name);
        naming.addView(chip("Naam save karein", v -> {
            String value = name.getText().toString().trim();
            if (value.length() < 2) {
                toast("Kam se kam 2 akshar ka naam rakhiye.");
                return;
            }
            Prefs.set(this, "name", value);
            if (WakeService.running) {
                WakeService.stop(this);
                Bus.MAIN.postDelayed(() -> WakeService.start(this), 800);
            }
            Speaker.say(this, "अब से मेरा नाम " + value + " है।", null);
            show(4);
        }));
        boolean known = WakeService.knownName(this, Prefs.name(this));
        line(naming, known ? "✅ Ye naam background mein bhi pehchana ja sakta hai."
                : "⚠️ Ye naam offline model ki shabd-list mein nahi hai, isliye background mein shayad na sune. "
                + "Tab tak \"Jarvis\" bolna bhi chalega. Baatcheet aur screen par naam wahi rahega.", known ? Ui.GREEN : Ui.AMBER);
        line(naming, "App ke icon ke neeche ka naam nahi badalta.", Ui.MUTED);
        page.addView(naming);

        page.addView(Ui.title(this, "AWAAZ AUR BHASHA"));
        LinearLayout voice = Ui.panel(this);
        boolean hindi = Prefs.language(this).equals("hi-IN");
        voice.addView(chip("Sunne ki bhasha: " + (hindi ? "हिन्दी (hi-IN)" : "English (en-IN)") + "  ⇄", v -> {
            Prefs.set(this, "language", hindi ? "en-IN" : "hi-IN");
            show(4);
        }));
        voice.addView(chip("Awaaz chuniye", v -> chooseVoice()));
        slider(voice, "Pitch (pyari/patli awaaz)", "pitch", 0.8f, 1.6f, 1.15f);
        slider(voice, "Bolne ki raftaar", "rate", 0.7f, 1.4f, 1.0f);
        voice.addView(chip("▶ Sunkar dekhiye", v -> {
            Speaker.apply(this);
            Speaker.say(this, "नमस्ते! मैं " + Prefs.name(this) + " हूँ। बताइए, आज आपके लिए क्या करूँ?", null);
        }));
        voice.addView(chip("Hindi voice data install / update", v -> open(new Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA))));
        Switch speak = Ui.toggle(this, "Jawab bolkar dena", Prefs.flag(this, "speak", true));
        speak.setOnCheckedChangeListener((v, on) -> Prefs.set(this, "speak", on));
        voice.addView(speak);
        if (Speaker.hindiMissing) line(voice, "⚠️ Is phone mein Hindi voice data nahi hai. Upar wale button se install kijiye.", Ui.AMBER);
        page.addView(voice);

        page.addView(Ui.title(this, "DIKHAWAT"));
        LinearLayout look = Ui.panel(this);
        Switch animation = Ui.toggle(this, "Animation", Prefs.flag(this, "animation", true));
        animation.setOnCheckedChangeListener((v, on) -> Prefs.set(this, "animation", on));
        look.addView(animation);
        Switch floating = Ui.toggle(this, "Floating button (screen control ke saath)", Prefs.flag(this, "bubble", true));
        floating.setOnCheckedChangeListener((v, on) -> {
            Prefs.set(this, "bubble", on);
            if (JarvisAccessibilityService.instance != null) JarvisAccessibilityService.instance.updateBubble();
        });
        look.addView(floating);
        page.addView(look);

        ai(page);
        permissions(page);

        page.addView(Ui.title(this, "AAPKI JANKARI"));
        LinearLayout extra = Ui.panel(this);
        field(extra, "Mausam ke liye aapka sheher", "city");
        field(extra, "Aapki website (\"meri website kholo\")", "website");
        page.addView(extra);

        memory(page);
        security(page);
        about(page);
    }

    private void field(LinearLayout parent, String hint, String key) {
        EditText input = Ui.input(this, hint, Prefs.text(this, key, ""));
        input.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                Prefs.set(MainActivity.this, key, s.toString().trim());
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
        parent.addView(input);
    }

    private void slider(LinearLayout parent, String label, String key, float min, float max, float fallback) {
        float value = Prefs.get(this).getFloat(key, fallback);
        TextView title = line(parent, label + ": " + String.format(Locale.ENGLISH, "%.2f", value), Ui.TEXT);
        SeekBar bar = new SeekBar(this);
        bar.setMax(100);
        bar.setProgress(Math.round((value - min) / (max - min) * 100));
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar s, int progress, boolean fromUser) {
                if (!fromUser) return;
                float v = min + (max - min) * progress / 100f;
                Prefs.set(MainActivity.this, key, v);
                title.setText(label + ": " + String.format(Locale.ENGLISH, "%.2f", v));
            }

            @Override
            public void onStartTrackingTouch(SeekBar s) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar s) {
                Speaker.apply(MainActivity.this);
            }
        });
        parent.addView(bar, Ui.wide(this, 0, 6));
    }

    private void chooseVoice() {
        List<android.speech.tts.Voice> voices = Speaker.voices();
        if (voices.isEmpty()) {
            toast("Hindi ki alag awaazein nahi mili. 'Speech Services by Google' install/update kijiye.");
            return;
        }
        String[] names = new String[voices.size()];
        for (int i = 0; i < names.length; i++) {
            names[i] = "Awaaz " + (i + 1) + (voices.get(i).isNetworkConnectionRequired() ? " (internet)" : "")
                    + "\n" + voices.get(i).getName();
        }
        dialog().setTitle("Awaaz chuniye (tap karke sunein)")
                .setSingleChoiceItems(names, -1, (d, which) -> {
                    Prefs.set(this, "voice", voices.get(which).getName());
                    Speaker.apply(this);
                    Speaker.say(this, "नमस्ते, क्या आपको मेरी ये आवाज़ पसंद आई?", null);
                })
                .setPositiveButton("Theek hai", null).show();
    }

    private void ai(LinearLayout page) {
        page.addView(Ui.title(this, "AI DIMAAG (GOOGLE GEMINI)"));
        LinearLayout ai = Ui.panel(this);
        line(ai, Gemini.ready(this) ? "✅ Key save hai (phone mein encrypted)." : "Key ke bina fixed commands chalte hain. "
                + "Key daalne par khulkar baatein aur koi bhi kaam samajhti hai.", Ui.TEXT);
        line(ai, "Dhyan dein: Google ki shart hai ki API istemal karne wala 18+ ho. Muft tier mein bheji gayi baatein "
                + "Google apne product sudharne mein use kar sakta hai aur insaan padh sakte hain. Niji ya gupt baat mat bhejiye.", Ui.AMBER);
        EditText key = Ui.input(this, "API key yahan paste karein", "");
        key.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        ai.addView(key);
        ai.addView(chip("Key save karein", v -> {
            if (key.getText().toString().trim().isEmpty()) {
                toast("Pehle key paste kijiye.");
                return;
            }
            toast(Prefs.setApiKey(this, key.getText().toString()) ? "Save ho gayi." : "Save nahi ho payi.");
            show(4);
        }));
        ai.addView(chip("Free key banane ka page kholein", v ->
                open(new Intent(Intent.ACTION_VIEW, Uri.parse("https://aistudio.google.com/apikey")))));
        if (Gemini.ready(this)) {
            ai.addView(chip("Jaanch karein", v -> say("ek chhoti si pyari baat bolo")));
            ai.addView(Ui.button(this, "Key hatayein", Ui.RED, v -> {
                Prefs.setApiKey(this, "");
                show(4);
            }));
        }
        line(ai, "Model:", Ui.MUTED);
        field(ai, Gemini.DEFAULT_MODEL, "model");
        Switch screen = Ui.toggle(this, "AI screen control (khud dekh kar tap/type)", Prefs.flag(this, "aiScreen", false));
        screen.setOnCheckedChangeListener((v, on) -> {
            if (!on) {
                Prefs.set(this, "aiScreen", false);
                return;
            }
            dialog().setTitle("AI screen control")
                    .setMessage("Ye chalu karne par, aapke bole hue kaam ke dauran screen par dikh raha text Google Gemini ko "
                            + "bheja jayega (messages bhi). Password box kabhi nahi bheje jate aur lambe number chhupa diye jate hain. "
                            + "Bank/payment apps mein ye ruk jata hai. Bhejne ya mitane se pehle aapse poochha jayega, par AI galti kar sakta hai.")
                    .setPositiveButton("Chalu karein", (d, w) -> Prefs.set(this, "aiScreen", true))
                    .setNegativeButton("Nahi", (d, w) -> screen.setChecked(false))
                    .setOnCancelListener(d -> screen.setChecked(false))
                    .show();
        });
        ai.addView(screen);
        Switch memories = Ui.toggle(this, "Meri yaadein AI ko bhi batayein", Prefs.flag(this, "aiMemory", false));
        memories.setOnCheckedChangeListener((v, on) -> Prefs.set(this, "aiMemory", on));
        ai.addView(memories);
        page.addView(ai);
    }

    private boolean fullVersion() {
        try {
            ServiceInfo info = getPackageManager().getServiceInfo(
                    new ComponentName(this, JarvisAccessibilityService.class), 0);
            return info != null;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    private void permission(LinearLayout parent, String label, boolean ok, View.OnClickListener ask) {
        LinearLayout row = Ui.row(this);
        TextView t = Ui.text(this, (ok ? "✅ " : "⚠️ ") + label, 14, ok ? Ui.TEXT : Ui.AMBER);
        row.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        Button b = chip(ok ? "Dekhein" : "Dein", ask);
        row.addView(b, new LinearLayout.LayoutParams(dp(92), ViewGroup.LayoutParams.WRAP_CONTENT));
        parent.addView(row);
    }

    private void permissions(LinearLayout page) {
        page.addView(Ui.title(this, "PERMISSIONS"));
        LinearLayout p = Ui.panel(this);
        permission(p, "Mic (sunne ke liye)", granted(Manifest.permission.RECORD_AUDIO), v -> requestBasics());
        permission(p, "Contacts (naam se call/message)", granted(Manifest.permission.READ_CONTACTS), v -> requestBasics());
        permission(p, "Phone call", granted(Manifest.permission.CALL_PHONE), v -> requestBasics());
        if (Build.VERSION.SDK_INT >= 33) {
            permission(p, "Notification dikhana", granted(Manifest.permission.POST_NOTIFICATIONS), v -> requestBasics());
        }
        if (fullVersion()) {
            permission(p, "Screen control (tap, type, scroll)", JarvisAccessibilityService.instance != null, v ->
                    dialog().setTitle("Screen control")
                            .setMessage("Accessibility on karne se app screen padh aur daba sakta hai.\n\n"
                                    + "Agli screen par \"Installed apps\" mein is app ko chunkar On kijiye.\n\n"
                                    + "Agar \"Restricted setting\" likha aaye: App info → upar ⋮ → Allow restricted settings.")
                            .setPositiveButton("Accessibility kholein", (d, w) -> open(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)))
                            .setNeutralButton("App info", (d, w) -> open(details()))
                            .setNegativeButton("Cancel", null).show());
        }
        permission(p, "Doosre apps ke upar dikhana", Settings.canDrawOverlays(this), v ->
                open(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName()))));
        if (fullVersion()) {
            String listeners = Settings.Secure.getString(getContentResolver(), "enabled_notification_listeners");
            permission(p, "Notification padhna", listeners != null && listeners.contains(getPackageName() + "/"), v ->
                    open(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)));
        }
        permission(p, "Silent / Do not disturb",
                ((NotificationManager) getSystemService(NOTIFICATION_SERVICE)).isNotificationPolicyAccessGranted(),
                v -> open(new Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)));
        permission(p, "Brightness (system settings)", Settings.System.canWrite(this), v ->
                open(new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:" + getPackageName()))));
        PowerManager power = (PowerManager) getSystemService(POWER_SERVICE);
        permission(p, "Battery bachat se chhoot (background ke liye)", power.isIgnoringBatteryOptimizations(getPackageName()), v ->
                open(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)));
        p.addView(chip("App info (Autostart, Restricted settings)", v -> open(details())));
        line(p, "Xiaomi, Vivo, Oppo, Realme phones mein App info se \"Autostart\" on aur Battery \"No restrictions\" karein, "
                + "warna phone background mein app band kar deta hai.", Ui.MUTED);
        page.addView(p);
    }

    private void memory(LinearLayout page) {
        page.addView(Ui.title(this, "YAADEIN (sirf jo aapne kaha)"));
        LinearLayout box = Ui.panel(this);
        JSONArray memories = Store.list(this, Store.MEMORIES);
        if (memories.length() == 0) line(box, "Khali. Boliye: \"yaad rakho ki …\"", Ui.MUTED);
        for (int i = 0; i < memories.length(); i++) {
            final int index = i;
            LinearLayout row = Ui.row(this);
            row.addView(Ui.text(this, memories.optJSONObject(i).optString("text"), 14, Ui.TEXT),
                    new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
            row.addView(Ui.button(this, "✕", Ui.RED, v -> {
                Store.removeAt(this, Store.MEMORIES, index);
                show(4);
            }), new LinearLayout.LayoutParams(dp(52), ViewGroup.LayoutParams.WRAP_CONTENT));
            box.addView(row);
        }
        page.addView(box);
    }

    private void security(LinearLayout page) {
        page.addView(Ui.title(this, "SURAKSHA AUR DATA"));
        LinearLayout box = Ui.panel(this);
        KeyguardManager keyguard = (KeyguardManager) getSystemService(KEYGUARD_SERVICE);
        Switch lock = Ui.toggle(this, "App lock (phone ke PIN / fingerprint se)", Prefs.flag(this, "lock", false));
        lock.setOnCheckedChangeListener((v, on) -> {
            if (on && !keyguard.isDeviceSecure()) {
                toast("Pehle phone mein screen lock lagaiye.");
                lock.setChecked(false);
                return;
            }
            Prefs.set(this, "lock", on);
            unlocked = true;
            leftAt = SystemClock.elapsedRealtime();
        });
        box.addView(lock);
        box.addView(chip("Activity log dekhein", v -> {
            JSONArray log = Store.list(this, Store.LOG);
            StringBuilder text = new StringBuilder();
            SimpleDateFormat format = new SimpleDateFormat("d MMM h:mm a", Locale.ENGLISH);
            for (int i = log.length() - 1; i >= 0; i--) {
                JSONObject e = log.optJSONObject(i);
                text.append(format.format(new Date(e.optLong("time")))).append("  ").append(e.optString("what"))
                        .append("\n→ ").append(e.optString("result")).append("\n\n");
            }
            dialog().setTitle("Activity log").setMessage(text.length() == 0 ? "Khali." : text.toString())
                    .setPositiveButton("Band karein", null)
                    .setNegativeButton("Log mitayein", (d, w) -> Store.clear(this, Store.LOG)).show();
        }));
        box.addView(chip("Chat history mitayein", v -> {
            Store.clear(this, Store.CHAT);
            toast("Chat mita di.");
        }));
        box.addView(chip("Mera data export karein", v -> open(Intent.createChooser(new Intent(Intent.ACTION_SEND)
                .setType("text/plain").putExtra(Intent.EXTRA_TEXT, Store.export(this)), "Export"))));
        box.addView(Ui.button(this, "Saara data mitayein", Ui.RED, v -> dialog().setTitle("Pakka?")
                .setMessage("Tasks, yaadein, chat, log, settings aur AI key sab mit jayenge.")
                .setPositiveButton("Mitayein", (d, w) -> {
                    WakeService.stop(this);
                    Assistant.get(this).stopAll();
                    Scheduler.cancelAll(this);
                    Store.wipe(this);
                    Prefs.get(this).edit().clear().putBoolean("welcomed", true).apply();
                    show(0);
                })
                .setNegativeButton("Rehne dein", null).show()));
        box.addView(Ui.button(this, "🛑 EMERGENCY STOP", Ui.RED, v -> {
            setWake(false);
            Voice.get(this).cancel();
            JSONArray tasks = Store.list(this, Store.TASKS);
            for (int i = 0; i < tasks.length(); i++) {
                Scheduler.setEnabled(this, tasks.optJSONObject(i).optInt("id"), false);
            }
            Prefs.set(this, "aiScreen", false);
            toast("Sab rok diya: sunna, kaam, tasks aur AI screen control.");
            show(4);
        }));
        page.addView(box);
    }

    private void about(LinearLayout page) {
        page.addView(Ui.title(this, "KYA CHALTA HAI, KYA NAHI"));
        LinearLayout box = Ui.panel(this);
        line(box, "✅ Chalta hai: commands, background mein naam sunna, Hindi awaaz, schedule, reminders, triggers, device control, yaadein.", Ui.TEXT);
        line(box, "🔑 Permission chahiye: screen par tap/type, notification padhna, silent, brightness, background se app kholna.", Ui.TEXT);
        line(box, "🌐 Internet / AI key chahiye: khuli baatcheet, mushkil kaam, AI screen control, mausam.", Ui.TEXT);
        line(box, "⛔ Android ki rok: phone ka lock kholna, WiFi/Bluetooth seedha badalna, doosre app ko force band karna, "
                + "restart ke baad bina tap mic chalu karna.", Ui.TEXT);
        line(box, "🕓 Abhi nahi bana: location wale triggers, email apne aap bhejna, doosri app ki call uthana.", Ui.TEXT);
        line(box, "Privacy: wake word phone ke andar hi suna jata hai. Baat sunne ke liye phone ki speech service (aam taur par Google) "
                + "audio use karti hai. AI key ho to aapke sawal Google Gemini ko jate hain. Hamara koi server nahi hai.", Ui.MUTED);
        page.addView(box);
    }

    // ------------------------------------------------------------ permissions

    private void welcome() {
        Prefs.set(this, "welcomed", true);
        dialog().setTitle("Namaste! 👋")
                .setMessage("Pehle mic, contacts, phone aur notification ki anumati maangi jayegi. "
                        + "Screen control jaisi badi anumati aap Settings → Permissions se khud denge.")
                .setPositiveButton("Aage", (d, w) -> requestBasics())
                .show();
    }

    private void requestBasics() {
        List<String> wanted = new ArrayList<>();
        wanted.add(Manifest.permission.RECORD_AUDIO);
        wanted.add(Manifest.permission.READ_CONTACTS);
        wanted.add(Manifest.permission.CALL_PHONE);
        if (Build.VERSION.SDK_INT >= 33) wanted.add(Manifest.permission.POST_NOTIFICATIONS);
        boolean missing = false;
        for (String permission : wanted) missing |= !granted(permission);
        if (!missing) {
            toast("Ye anumatiyan pehle se di hui hain.");
            return;
        }
        // Android do baar mana karne ke baad popup nahi dikhata
        if (Prefs.flag(this, "asked", false) && !granted(Manifest.permission.RECORD_AUDIO)
                && !shouldShowRequestPermissionRationale(Manifest.permission.RECORD_AUDIO)) {
            open(details());
            return;
        }
        Prefs.set(this, "asked", true);
        requestPermissions(wanted.toArray(new String[0]), REQUEST_PERMISSIONS);
    }

    @Override
    public void onRequestPermissionsResult(int request, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(request, permissions, results);
        show(tab);
    }
}
