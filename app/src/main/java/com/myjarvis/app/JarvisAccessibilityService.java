package com.myjarvis.app;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.TextView;

import java.util.ArrayDeque;
import java.util.Locale;

/** Screen control aur floating "J" button. Sirf "full" version mein chalu hota hai. */
public class JarvisAccessibilityService extends AccessibilityService {

    static JarvisAccessibilityService instance;
    private View bubble;

    @Override
    protected void onServiceConnected() {
        instance = this;
        updateBubble();
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        // Hum events record nahi karte.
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

    void updateBubble() {
        boolean wanted = getSharedPreferences("jarvis", MODE_PRIVATE).getBoolean("bubble", true);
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
        int size = (int) (54 * density);

        TextView view = new TextView(this);
        view.setText("J");
        view.setTextSize(22);
        view.setTextColor(Color.WHITE);
        view.setGravity(Gravity.CENTER);
        GradientDrawable circle = new GradientDrawable();
        circle.setShape(GradientDrawable.OVAL);
        circle.setColor(Color.parseColor("#CC0284C7"));
        view.setBackground(circle);
        view.setContentDescription("Jarvis se bolein");

        WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                size, size,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT);
        params.gravity = Gravity.TOP | Gravity.START;
        params.x = 0;
        params.y = (int) (220 * density);

        view.setOnClickListener(v -> startActivity(new Intent(this, ListenActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)));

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
                        if (Math.abs(dx) > 12 || Math.abs(dy) > 12) moved = true;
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

    private boolean gesture(Path path, long duration) {
        GestureDescription.Builder builder = new GestureDescription.Builder();
        builder.addStroke(new GestureDescription.StrokeDescription(path, 0, duration));
        return dispatchGesture(builder.build(), null, null);
    }

    /** Screen par diye gaye naam wala button dhoondh kar dabata hai. */
    boolean click(String label) {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return false;
        String wanted = label.toLowerCase(Locale.ROOT).trim();
        AccessibilityNodeInfo best = null;
        int bestScore = 0;
        ArrayDeque<AccessibilityNodeInfo> queue = new ArrayDeque<>();
        queue.add(root);
        int visited = 0;
        while (!queue.isEmpty() && visited++ < 3000) {
            AccessibilityNodeInfo node = queue.poll();
            if (node.isVisibleToUser()) {
                int score = Math.max(score(node.getText(), wanted), score(node.getContentDescription(), wanted));
                if (score > bestScore) {
                    best = node;
                    bestScore = score;
                }
            }
            for (int i = 0; i < node.getChildCount(); i++) {
                AccessibilityNodeInfo child = node.getChild(i);
                if (child != null) queue.add(child);
            }
        }
        if (best == null) return false;
        AccessibilityNodeInfo target = best;
        while (target != null && !target.isClickable()) target = target.getParent();
        if (target != null && target.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return true;
        Rect bounds = new Rect();
        best.getBoundsInScreen(bounds);
        Path tap = new Path();
        tap.moveTo(bounds.centerX(), bounds.centerY());
        return gesture(tap, 60);
    }

    private static int score(CharSequence text, String wanted) {
        if (text == null || wanted.isEmpty()) return 0;
        String t = text.toString().toLowerCase(Locale.ROOT).trim();
        if (t.equals(wanted)) return 3;
        if (t.startsWith(wanted)) return 2;
        if (wanted.length() >= 3 && t.contains(wanted)) return 1;
        return 0;
    }

    /** Jis box par cursor hai, usme text likhta hai. */
    boolean type(String text) {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return false;
        AccessibilityNodeInfo field = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT);
        if (field == null || !field.isEditable() || field.isPassword()) return false;
        String old = field.getText() == null || field.isShowingHintText() ? "" : field.getText().toString();
        String combined = old.isEmpty() ? text : old + " " + text;
        Bundle args = new Bundle();
        args.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, combined);
        return field.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args);
    }
}
