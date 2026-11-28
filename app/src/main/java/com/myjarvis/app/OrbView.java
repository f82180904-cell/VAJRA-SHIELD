package com.myjarvis.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.SystemClock;
import android.view.View;

/** Zinda AI core: har haalat ka alag rang aur chaal. */
class OrbView extends View implements Bus.Listener {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF box = new RectF();
    private Bus.State state = Bus.State.IDLE;
    private float level;
    private float smooth;
    private RadialGradient glow;
    private int glowColor;
    private float glowRadius;
    boolean quiet;      // chhota floating button: khaali baithe animation nahi

    OrbView(Context context) {
        super(context);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        state = Bus.state;
        Bus.add(this);
    }

    @Override
    protected void onDetachedFromWindow() {
        Bus.remove(this);
        super.onDetachedFromWindow();
    }

    @Override
    public void onState(Bus.State s, String caption) {
        state = s;
        invalidate();
    }

    @Override
    public void onLevel(float value) {
        level = value;
    }

    private int color() {
        switch (state) {
            case THINKING:
                return Ui.VIOLET;
            case SPEAKING:
                return Ui.ICE;
            case CONFIRM:
                return Ui.AMBER;
            case DONE:
                return Ui.GREEN;
            case ERROR:
                return Ui.RED;
            default:
                return Ui.CYAN;
        }
    }

    private static int alpha(int color, int a) {
        return Color.argb(a, Color.red(color), Color.green(color), Color.blue(color));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float cx = getWidth() / 2f;
        float cy = getHeight() / 2f;
        float r = Math.min(cx, cy);
        if (r <= 0) return;
        float t = SystemClock.uptimeMillis() / 1000f;
        int color = color();
        boolean animate = Prefs.flag(getContext(), "animation", true);

        smooth += (level - smooth) * 0.25f;
        level *= 0.92f;
        float speed = state == Bus.State.THINKING || state == Bus.State.EXECUTING ? 3f
                : state == Bus.State.LISTENING ? 1.6f : 0.6f;
        float breathe = animate ? (float) Math.sin(t * (state == Bus.State.SPEAKING ? 7 : 2)) : 0;
        float pulse = state == Bus.State.LISTENING ? smooth * 0.18f
                : state == Bus.State.SPEAKING ? 0.05f + 0.05f * breathe : 0.025f * breathe;

        if (glow == null || glowColor != color || glowRadius != r) {
            glow = new RadialGradient(cx, cy, r, new int[]{alpha(color, 150), alpha(color, 45), alpha(color, 0)},
                    new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP);
            glowColor = color;
            glowRadius = r;
        }
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(glow);
        canvas.drawCircle(cx, cy, r, paint);
        paint.setShader(null);

        float core = r * (0.34f + pulse);
        paint.setColor(alpha(color, 230));
        canvas.drawCircle(cx, cy, core, paint);
        paint.setColor(alpha(Ui.VIOLET, 120));
        canvas.drawCircle(cx + core * 0.22f * (float) Math.cos(t * speed), cy + core * 0.22f * (float) Math.sin(t * speed),
                core * 0.62f, paint);
        paint.setColor(alpha(Color.WHITE, 190));
        canvas.drawCircle(cx - core * 0.25f, cy - core * 0.28f, core * 0.2f, paint);

        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        for (int ring = 0; ring < 3; ring++) {
            float radius = r * (0.50f + ring * 0.14f + pulse * (1 - ring * 0.25f));
            box.set(cx - radius, cy - radius, cx + radius, cy + radius);
            paint.setStrokeWidth(r * (0.028f - ring * 0.006f));
            paint.setColor(alpha(ring == 1 ? Ui.VIOLET : color, 210 - ring * 55));
            float start = (animate ? t * speed * 60 * (ring % 2 == 0 ? 1 : -1) : 0) + ring * 70;
            canvas.drawArc(box, start, 100 - ring * 10, false, paint);
            canvas.drawArc(box, start + 180, 60 + ring * 15, false, paint);
        }
        boolean resting = state == Bus.State.IDLE || state == Bus.State.STANDBY
                || state == Bus.State.DONE || state == Bus.State.ERROR;
        if (animate && isShown() && !(quiet && resting)) postInvalidateDelayed(resting ? 50 : 16);
    }

    @Override
    protected void onVisibilityChanged(View changed, int visibility) {
        super.onVisibilityChanged(changed, visibility);
        if (visibility == VISIBLE) invalidate();
    }
}
