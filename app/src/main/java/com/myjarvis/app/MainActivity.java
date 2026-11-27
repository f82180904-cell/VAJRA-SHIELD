package com.myjarvis.app;

import android.Manifest;
import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Bundle;
import android.os.SystemClock;
import android.provider.Settings;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Setup screen aur bada "Bolo" button. */
public class MainActivity extends Activity {

    private static final String COMMANDS =
            "BOL KAR DEKHEIN\n\n"
            + "• YouTube kholo / Camera kholo\n"
            + "• Mummy ko call karo\n"
            + "• Rahul ko WhatsApp message bhejo main aa raha hoon\n"
            + "• Rahul ko SMS bhejo kal milte hain\n"
            + "• YouTube par Arijit Singh chalao\n"
            + "• Google karo aaj ka mausam\n"
            + "• Delhi ka rasta batao\n"
            + "• Torch on karo / Torch band karo\n"
            + "• Volume badhao / kam karo\n"
            + "• Subah 7 baje ka alarm lagao\n"
            + "• 5 minute ka timer lagao\n"
            + "• Time kya hua / Battery kitni hai\n"
            + "• Agla gaana / Gaana roko\n"
            + "• WiFi settings kholo\n\n"
            + "SCREEN CONTROL (full version)\n"
            + "• Back / Home / Recent apps\n"
            + "• Neeche scroll karo / Upar scroll karo\n"
            + "• Search par click karo / Send dabao\n"
            + "• Type karo namaste\n"
            + "• Notification dikhao / Screenshot lo / Phone lock karo";

    private TextView status;
    private SharedPreferences prefs;
    private boolean hasScreenControl;
    private boolean skipAutoListen;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("jarvis", MODE_PRIVATE);
        hasScreenControl = serviceDeclared();

        float density = getResources().getDisplayMetrics().density;
        int pad = (int) (20 * density);
        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setPadding(pad, pad, pad, pad);

        TextView title = text("JARVIS", 34);
        title.setTextColor(Color.parseColor("#38BDF8"));
        column.addView(title);
        status = text("", 14);
        column.addView(status);

        Button speak = button("🎤  BOLO");
        speak.setTextSize(24);
        speak.setMinHeight((int) (90 * density));
        speak.setOnClickListener(v -> listen());
        column.addView(speak);

        Button permissions = button("1. Mic, Contacts, Call permission");
        permissions.setOnClickListener(v -> requestPermissions(new String[]{
                Manifest.permission.RECORD_AUDIO,
                Manifest.permission.READ_CONTACTS,
                Manifest.permission.CALL_PHONE}, 1));
        column.addView(permissions);

        if (hasScreenControl) {
            Button accessibility = button("2. Screen control ON karein (Accessibility)");
            accessibility.setOnClickListener(v -> {
                skipAutoListen = true;
                startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
            });
            column.addView(accessibility);
            column.addView(toggle("Floating J button dikhao", "bubble", true));
        }
        column.addView(toggle("App khulte hi sunna shuru karo", "auto", true));
        column.addView(toggle("Hindi (देवनागरी) mein sunna", "hindi", false));

        TextView commands = text(COMMANDS, 15);
        commands.setPadding(0, pad, 0, pad);
        column.addView(commands);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.parseColor("#0B1622"));
        scroll.addView(column);
        setContentView(scroll);

        skipAutoListen = state != null;
    }

    @Override
    protected void onStart() {
        super.onStart();
        boolean justListened = SystemClock.elapsedRealtime() - ListenActivity.lastClosedAt < 3000;
        if (!skipAutoListen && !justListened && prefs.getBoolean("auto", true) && micGranted()) listen();
        skipAutoListen = false;
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshStatus();
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] permissions, int[] results) {
        refreshStatus();
    }

    private void refreshStatus() {
        String s = "Mic: " + (micGranted() ? "✅" : "❌");
        if (hasScreenControl) {
            s += "    Screen control: " + (JarvisAccessibilityService.instance != null ? "✅" : "❌");
        }
        status.setText(s);
    }

    private boolean micGranted() {
        return checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED;
    }

    private boolean serviceDeclared() {
        try {
            getPackageManager().getServiceInfo(new ComponentName(this, JarvisAccessibilityService.class), 0);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    private void listen() {
        startActivity(new Intent(this, ListenActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
    }

    private TextView text(String value, int size) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(Color.WHITE);
        return view;
    }

    private Button button(String label) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        return b;
    }

    private CheckBox toggle(String label, String key, boolean fallback) {
        CheckBox box = new CheckBox(this);
        box.setText(label);
        box.setTextColor(Color.WHITE);
        box.setChecked(prefs.getBoolean(key, fallback));
        box.setOnCheckedChangeListener((view, checked) -> {
            prefs.edit().putBoolean(key, checked).apply();
            if (key.equals("bubble") && JarvisAccessibilityService.instance != null) {
                JarvisAccessibilityService.instance.updateBubble();
            }
        });
        return box;
    }
}
