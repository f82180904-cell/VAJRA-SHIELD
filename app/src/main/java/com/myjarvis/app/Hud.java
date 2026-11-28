package com.myjarvis.app;

import android.content.Context;
import android.graphics.PixelFormat;
import android.os.Build;
import android.provider.Settings;
import android.view.Gravity;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Doosre apps ke upar dikhne wala chhota panel: kya suna, kya kar rahi hai, haan/na, roko. */
final class Hud {
    private static LinearLayout view;
    private static WindowManager manager;
    private static Bus.Listener listener;
    private static final Runnable HIDE = Hud::hide;

    private Hud() {
    }

    static void show(Context context) {
        Bus.MAIN.removeCallbacks(HIDE);
        if (view != null || MainActivity.visible) return;
        JarvisAccessibilityService service = JarvisAccessibilityService.instance;
        Context c = service != null ? service : context.getApplicationContext();
        int type;
        if (service != null) type = WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY;
        else if (Build.VERSION.SDK_INT >= 26 && Settings.canDrawOverlays(c)) type = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY;
        else return;

        LinearLayout panel = Ui.column(c);
        panel.setBackground(Ui.shape(c, 0xF20B1424, Ui.CYAN, 22));
        panel.setPadding(Ui.dp(c, 14), Ui.dp(c, 12), Ui.dp(c, 14), Ui.dp(c, 12));
        LinearLayout top = Ui.row(c);
        OrbView orb = new OrbView(c);
        top.addView(orb, new LinearLayout.LayoutParams(Ui.dp(c, 64), Ui.dp(c, 64)));
        TextView caption = Ui.text(c, Bus.caption, 15, Ui.TEXT);
        caption.setMaxLines(5);
        caption.setPadding(Ui.dp(c, 12), 0, 0, 0);
        top.addView(caption, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        panel.addView(top);

        LinearLayout actions = Ui.row(c);
        Button yes = Ui.button(c, "हाँ", Ui.GREEN, v -> Voice.get(c).answer("haan"));
        Button no = Ui.button(c, "ना", Ui.AMBER, v -> Voice.get(c).answer("nahi"));
        Button stop = Ui.button(c, "■ रोकें", Ui.RED, v -> {
            Voice.get(c).cancel();
            hide();
        });
        actions.addView(yes, Ui.share(c));
        actions.addView(no, Ui.share(c));
        actions.addView(stop, Ui.share(c));
        panel.addView(actions);

        listener = new Bus.Listener() {
            @Override
            public void onState(Bus.State state, String text) {
                if (!text.isEmpty()) caption.setText(text);
                boolean asking = Assistant.get(c).waiting();
                yes.setVisibility(asking ? Button.VISIBLE : Button.GONE);
                no.setVisibility(asking ? Button.VISIBLE : Button.GONE);
                if (state == Bus.State.EXECUTING || state == Bus.State.THINKING) Bus.MAIN.removeCallbacks(HIDE);
            }
        };
        Bus.add(listener);
        listener.onState(Bus.state, Bus.caption);

        WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
                PixelFormat.TRANSLUCENT);
        params.gravity = Gravity.TOP;
        params.y = Ui.dp(c, 36);
        try {
            manager = (WindowManager) c.getSystemService(Context.WINDOW_SERVICE);
            manager.addView(panel, params);
            view = panel;
        } catch (Exception e) {
            Bus.remove(listener);
        }
    }

    static void hide() {
        if (view == null) return;
        try {
            manager.removeView(view);
        } catch (Exception ignored) {
            // window pehle hi hat chuki
        }
        Bus.remove(listener);
        view = null;
    }

    static void hideLater(long ms) {
        Bus.MAIN.removeCallbacks(HIDE);
        Bus.MAIN.postDelayed(HIDE, ms);
    }
}
