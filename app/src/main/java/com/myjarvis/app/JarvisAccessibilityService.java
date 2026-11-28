package com.myjarvis.app;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.content.Context;
import android.content.Intent;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.os.Build;
import android.os.Bundle;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Screen control aur floating button. Sirf "full" version ke manifest mein hai. */
public class JarvisAccessibilityService extends AccessibilityService {

    static JarvisAccessibilityService instance;
    private View bubble;
    private String lastPackage = "";

    /** Screen ki ek cheez. password wale box ka text kabhi nahi padha jata. */
    static final class Item {
        AccessibilityNodeInfo node;
        String label = "";
        String role = "";
        boolean clickable;
        boolean editable;
        boolean password;
        boolean scrollable;
    }

    @Override
    protected void onServiceConnected() {
        instance = this;
        updateBubble();
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        // Sirf ye yaad rakhte hain ki saamne kaunsa app hai. Events record nahi hote.
        if (event.getEventType() == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED && event.getPackageName() != null) {
            lastPackage = event.getPackageName().toString();
        }
    }

    @Override
    public void onInterrupt() {
    }

    @Override
    public boolean onUnbind(Intent intent) {
        removeBubble();
        instance = null;
        return super.onUnbind(intent);
    }

    // ------------------------------------------------------------ floating button

    void updateBubble() {
        boolean wanted = Prefs.flag(this, "bubble", true);
        if (wanted && bubble == null) addBubble();
        else if (!wanted) removeBubble();
    }

    private void removeBubble() {
        if (bubble != null) {
            ((WindowManager) getSystemService(Context.WINDOW_SERVICE)).removeView(bubble);
            bubble = null;
        }
    }

    private void addBubble() {
        WindowManager wm = (WindowManager) getSystemService(Context.WINDOW_SERVICE);
        float density = getResources().getDisplayMetrics().density;
        int size = (int) (56 * density);
        OrbView view = new OrbView(this);
        view.quiet = true;
        view.setContentDescription("assistant bubble");

        WindowManager.LayoutParams params = new WindowManager.LayoutParams(size, size,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT);
        params.gravity = Gravity.TOP | Gravity.START;
        params.y = (int) (220 * density);

        view.setOnClickListener(v -> {
            if (WakeService.running || MainActivity.visible) Voice.get(this).start();
            else {
                MainActivity.talkRequested = true;
                startActivity(new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            }
        });
        view.setOnTouchListener(new View.OnTouchListener() {
            private float downX;
            private float downY;
            private int startX;
            private int startY;
            private boolean moved;

            @Override
            public boolean onTouch(View v, MotionEvent e) {
                switch (e.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        downX = e.getRawX();
                        downY = e.getRawY();
                        startX = params.x;
                        startY = params.y;
                        moved = false;
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        float dx = e.getRawX() - downX;
                        float dy = e.getRawY() - downY;
                        if (Math.abs(dx) > 14 || Math.abs(dy) > 14) moved = true;
                        if (moved) {
                            params.x = startX + (int) dx;
                            params.y = startY + (int) dy;
                            wm.updateViewLayout(v, params);
                        }
                        return true;
                    case MotionEvent.ACTION_UP:
                        if (!moved) v.performClick();
                        return true;
                    default:
                        return false;
                }
            }
        });
        wm.addView(view, params);
        bubble = view;
    }

    // ------------------------------------------------------------ padhna

    String currentPackage() {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root != null && root.getPackageName() != null) return root.getPackageName().toString();
        return lastPackage;
    }

    private List<AccessibilityNodeInfo> nodes() {
        List<AccessibilityNodeInfo> list = new ArrayList<>();
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return list;
        ArrayDeque<AccessibilityNodeInfo> queue = new ArrayDeque<>();
        queue.add(root);
        int visited = 0;
        while (!queue.isEmpty() && visited++ < 3000) {
            AccessibilityNodeInfo node = queue.poll();
            if (node.isVisibleToUser()) list.add(node);
            for (int i = 0; i < node.getChildCount(); i++) {
                AccessibilityNodeInfo child = node.getChild(i);
                if (child != null) queue.add(child);
            }
        }
        return list;
    }

    private static String labelOf(AccessibilityNodeInfo node) {
        if (node.isPassword()) return "";
        CharSequence text = node.getText();
        if (text == null || text.length() == 0) text = node.getContentDescription();
        if ((text == null || text.length() == 0) && Build.VERSION.SDK_INT >= 26) text = node.getHintText();
        return text == null ? "" : text.toString().replace('\n', ' ').trim();
    }

    /** Button ke andar wale shabd (jab button par khud koi naam na ho). */
    private static String innerText(AccessibilityNodeInfo node, int depth) {
        String own = labelOf(node);
        if (!own.isEmpty() || depth > 3) return own;
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < node.getChildCount() && text.length() < 80; i++) {
            AccessibilityNodeInfo child = node.getChild(i);
            if (child != null) text.append(innerText(child, depth + 1)).append(' ');
        }
        return text.toString().trim();
    }

    List<Item> snapshot() {
        List<Item> items = new ArrayList<>();
        for (AccessibilityNodeInfo node : nodes()) {
            boolean useful = node.isClickable() || node.isEditable() || node.isScrollable() || !labelOf(node).isEmpty();
            if (!useful) continue;
            Item item = new Item();
            item.node = node;
            item.clickable = node.isClickable();
            item.editable = node.isEditable();
            item.password = node.isPassword();
            item.scrollable = node.isScrollable();
            String label = node.isClickable() ? innerText(node, 0) : labelOf(node);
            item.label = label.length() > 80 ? label.substring(0, 80) : label;
            String kind = node.getClassName() == null ? "View" : node.getClassName().toString();
            item.role = kind.substring(kind.lastIndexOf('.') + 1);
            items.add(item);
            if (items.size() >= 90) break;
        }
        return items;
    }

    String readScreen() {
        StringBuilder text = new StringBuilder();
        for (AccessibilityNodeInfo node : nodes()) {
            if (node.isPassword() || node.getText() == null) continue;
            String line = node.getText().toString().trim();
            if (line.length() < 2 || text.indexOf(line) >= 0) continue;
            text.append(line).append("। ");
            if (text.length() > 600) break;
        }
        return text.toString().trim();
    }

    boolean containsText(String wanted) {
        String start = wanted.substring(0, Math.min(20, wanted.length()));
        for (AccessibilityNodeInfo node : nodes()) {
            if (node.isEditable() && node.getText() != null && node.getText().toString().contains(start)) return true;
        }
        return false;
    }

    // ------------------------------------------------------------ dabana, likhna

    private boolean gesture(Path path, long duration) {
        GestureDescription.Builder builder = new GestureDescription.Builder();
        builder.addStroke(new GestureDescription.StrokeDescription(path, 0, duration));
        return dispatchGesture(builder.build(), null, null);
    }

    private boolean press(AccessibilityNodeInfo node) {
        AccessibilityNodeInfo target = node;
        for (int up = 0; target != null && !target.isClickable() && up < 6; up++) target = target.getParent();
        if (target != null && target.isClickable() && target.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return true;
        Rect bounds = new Rect();
        node.getBoundsInScreen(bounds);
        if (bounds.isEmpty()) return false;
        Path tap = new Path();
        tap.moveTo(bounds.centerX(), bounds.centerY());
        return gesture(tap, 60);
    }

    boolean tap(Item item) {
        return item.node.refresh() && press(item.node);
    }

    /** Screen par diye gaye naam wali cheez dhoondh kar dabata hai (Hindi/English dono). */
    boolean click(String label) {
        AccessibilityNodeInfo best = null;
        int bestScore = 39;
        for (AccessibilityNodeInfo node : nodes()) {
            String text = labelOf(node);
            if (text.isEmpty() || text.length() > 120) continue;
            int score = Text.match(label, text);
            if (node.isClickable()) score += 2;
            if (score > bestScore) {
                best = node;
                bestScore = score;
            }
        }
        return best != null && press(best);
    }

    /** Sirf bhejne wala button. Naam bilkul milna chahiye. */
    boolean tapSend() {
        for (AccessibilityNodeInfo node : nodes()) {
            CharSequence description = node.getContentDescription();
            CharSequence text = description != null ? description : node.getText();
            if (text == null || node.isEditable()) continue;
            String t = text.toString().trim().toLowerCase(Locale.ROOT);
            if (t.equals("send") || t.equals("send message") || t.equals("send sms") || t.equals("send prompt message")
                    || t.equals("submit") || t.equals("भेजें") || t.equals("भेजें बटन") || t.equals("send button")) {
                return press(node);
            }
        }
        return false;
    }

    boolean tapFirstResult(boolean video) {
        DisplayMetrics screen = getResources().getDisplayMetrics();
        for (AccessibilityNodeInfo node : nodes()) {
            Rect b = new Rect();
            node.getBoundsInScreen(b);
            if (b.top < screen.heightPixels * 0.12 || b.width() < screen.widthPixels * 0.5) continue;
            String text = labelOf(node);
            if (video) {
                String t = text.toLowerCase(Locale.ROOT);
                if (t.contains("sponsored") || t.contains("ad -")) continue;
                if (t.contains("play video") || t.contains("वीडियो चलाएं") || t.contains("views") || t.contains("व्यू")) {
                    return press(node);
                }
            } else if (node.isClickable() && innerText(node, 0).length() >= 18) {
                return press(node);
            }
        }
        return false;
    }

    private AccessibilityNodeInfo field() {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return null;
        AccessibilityNodeInfo focused = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT);
        if (focused != null && focused.isEditable()) return focused;
        for (AccessibilityNodeInfo node : nodes()) {
            if (node.isEditable()) return node;
        }
        return null;
    }

    private static boolean write(AccessibilityNodeInfo field, String text) {
        Bundle args = new Bundle();
        args.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text);
        return field.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args);
    }

    /** Jis box par cursor hai (ya pehla box), usme likhta hai. Password box kabhi nahi. */
    boolean type(String text) {
        AccessibilityNodeInfo field = field();
        if (field == null || field.isPassword() || Safety.secretField(labelOf(field))) return false;
        boolean hint = Build.VERSION.SDK_INT >= 26 && field.isShowingHintText();
        String old = field.getText() == null || hint ? "" : field.getText().toString();
        return write(field, old.isEmpty() ? text : old + " " + text);
    }

    boolean setText(Item item, String text) {
        if (!item.node.refresh() || item.node.isPassword()) return false;
        item.node.performAction(AccessibilityNodeInfo.ACTION_FOCUS);
        return write(item.node, text);
    }

    boolean enter() {
        if (Build.VERSION.SDK_INT < 30) return false;
        AccessibilityNodeInfo field = field();
        return field != null && field.performAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_IME_ENTER.getId());
    }

    boolean scroll(boolean down) {
        DisplayMetrics screen = getResources().getDisplayMetrics();
        float x = screen.widthPixels / 2f;
        float low = screen.heightPixels * 0.72f;
        float high = screen.heightPixels * 0.30f;
        Path path = new Path();
        path.moveTo(x, down ? low : high);
        path.lineTo(x, down ? high : low);
        return gesture(path, 350);
    }

    /** WiFi/Bluetooth ka switch: -1 nahi mila, 0 pehle se sahi, 1 badal diya. */
    int setSwitch(String near, boolean on) {
        for (AccessibilityNodeInfo node : nodes()) {
            String kind = String.valueOf(node.getClassName());
            if (!node.isCheckable() || !(kind.contains("Switch") || kind.contains("Toggle"))) continue;
            if (node.isChecked() == on) return 0;
            return press(node) ? 1 : -1;
        }
        return -1;
    }
}
