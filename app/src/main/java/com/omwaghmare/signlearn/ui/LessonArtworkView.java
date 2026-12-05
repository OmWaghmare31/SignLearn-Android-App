package com.omwaghmare.signlearn.ui;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.LinearInterpolator;

/**
 * Gently animated fallback illustration: the quiz clue card, and a drawn hand, letter card or
 * level symbol shown only when a lesson's photo or video file is missing.
 * The subject floats and the background decorations drift; system "remove animations"
 * settings are respected automatically through ValueAnimator's duration scale.
 */
public class LessonArtworkView extends View {
    private static final float TWO_PI = (float) (Math.PI * 2);
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private String key = "", label = "", level = "";
    private final int[] palette = {0xff4f46e5, 0xffe05a47, 0xff0891b2, 0xffd97706, 0xff6366f1};
    private float phase;
    private boolean animate = true;
    private ValueAnimator animator;

    public LessonArtworkView(Context c) { super(c); }
    public LessonArtworkView(Context c, AttributeSet a) { super(c, a); }

    public void setContent(String level, String key, String label) {
        this.level = level == null ? "" : level;
        this.key = key == null ? "" : key;
        this.label = label == null ? "" : label;
        setContentDescription(this.label.isEmpty() ? null : "Illustration for " + this.label);
        invalidate();
    }

    public void setAnimated(boolean value) { animate = value; if (value) startAnimation(); else stopAnimation(); }

    @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); if (animate) startAnimation(); }
    @Override protected void onDetachedFromWindow() { stopAnimation(); super.onDetachedFromWindow(); }

    private void startAnimation() {
        if (animator != null || !isAttachedToWindow()) return;
        animator = ValueAnimator.ofFloat(0f, TWO_PI);
        animator.setDuration(4200);
        animator.setRepeatCount(ValueAnimator.INFINITE);
        animator.setInterpolator(new LinearInterpolator());
        animator.addUpdateListener(a -> { phase = (float) a.getAnimatedValue(); postInvalidateOnAnimation(); });
        animator.start();
    }

    private void stopAnimation() { if (animator != null) { animator.cancel(); animator = null; } }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float sx = getWidth() / 240f, sy = getHeight() / 160f;
        float s = Math.min(sx, sy);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xfff1f5f9);
        rect.set(0, 0, getWidth(), getHeight()); canvas.drawRoundRect(rect, 26 * s, 26 * s, paint);
        canvas.save();
        // Keep proportions; centre the 240×160 artboard.
        canvas.translate((getWidth() - 240 * s) / 2f, (getHeight() - 160 * s) / 2f);
        canvas.scale(s, s);
        int accent = palette[Math.floorMod(key.hashCode(), palette.length)];
        float drift = (float) Math.sin(phase), drift2 = (float) Math.cos(phase);
        paint.setColor(0xffe0e7ff); canvas.drawCircle(202 + drift * 4, 28 + drift2 * 3, 40, paint);
        paint.setColor(0xfffdecea); canvas.drawCircle(36 - drift2 * 3, 136 + drift * 3, 32, paint);
        paint.setColor(0x66a5b4fc); canvas.drawCircle(183, 132 - drift * 5, 6, paint);
        paint.setColor(0x66e05a47); canvas.drawCircle(30 + drift * 4, 34, 4, paint);

        canvas.save();
        float bob = drift * 3.5f, pulse = 1f + 0.018f * drift2;
        canvas.translate(0, bob);
        canvas.scale(pulse, pulse, 120, 82);
        if (key.equals("quiz_clue")) drawQuestion(canvas);
        else if (key.startsWith("level_numbers")) drawTiles(canvas, new String[]{"1", "2", "3"}, new int[]{0xffe05a47, 0xffd97706, 0xff4f46e5});
        else if (key.startsWith("level_letters")) drawTiles(canvas, new String[]{"A", "B", "C"}, new int[]{0xff4f46e5, 0xffe05a47, 0xff0891b2});
        else if (key.startsWith("level_basic")) { drawHeart(canvas, accent); }
        else if (key.startsWith("level_phrases")) { speech(canvas, accent); }
        else if (key.startsWith("number_")) drawNumber(canvas, accent);
        else if (key.startsWith("letter_")) drawLetter(canvas, accent);
        else speech(canvas, accent);
        canvas.restore();

        // Sparkles twinkle on their own beat.
        paint.setColor(0xfffbbf24);
        float tw = 2.5f + 1.5f * (float) Math.sin(phase * 2);
        canvas.drawCircle(52, 30, tw, paint);
        canvas.drawCircle(196, 112, 4.5f - tw / 2, paint);
        canvas.restore();
    }

    private void drawQuestion(Canvas c) {
        paint.setColor(0xffffffff); rect.set(70, 24, 170, 136); c.drawRoundRect(rect, 24, 24, paint);
        paint.setColor(0xff4f46e5); rect.set(80, 34, 160, 126); c.drawRoundRect(rect, 18, 18, paint);
        paint.setColor(0xffffffff); paint.setTextAlign(Paint.Align.CENTER); paint.setTextSize(64); paint.setFakeBoldText(true);
        c.drawText("?", 120, 103, paint); paint.setFakeBoldText(false);
    }

    private void drawTiles(Canvas c, String[] text, int[] colors) {
        for (int i = 0; i < 3; i++) {
            float x = 54 + i * 66, lift = (float) Math.sin(phase + i * 0.9f) * 4;
            paint.setColor(colors[i]); rect.set(x, 42 - lift, x + 56, 116 - lift); c.drawRoundRect(rect, 15, 15, paint);
            paint.setColor(0xffffffff); paint.setTextAlign(Paint.Align.CENTER); paint.setTextSize(40); paint.setFakeBoldText(true);
            c.drawText(text[i], x + 28, 93 - lift, paint);
        }
        paint.setFakeBoldText(false);
    }

    // ── Cartoon hand for numbers 1–10 (right hand, palm facing the viewer, thumb on the viewer's right) ──
    private static final int SKIN = 0xfff4be96, SKIN_SHADE = 0xffe5a57c, SKIN_LINE = 0xffb9785a, NAIL = 0xfffde6d6;

    private void drawNumber(Canvas c, int accent) {
        int n;
        try { n = Integer.parseInt(key.substring("number_".length())); } catch (RuntimeException e) { n = 1; }
        if (n < 1 || n > 10) n = 1;
        boolean[] up = com.omwaghmare.signlearn.data.LessonCatalog.NUMBER_FINGERS[n - 1];
        float twist = n == 10 ? (float) Math.sin(phase * 3) * 14f : 0f;

        // Glow disc behind the hand
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0x33167e83); c.drawCircle(120, 86, 66, paint);
        paint.setColor(0x55ffffff); c.drawCircle(120, 86, 54, paint);

        // Forearm and sleeve
        paint.setColor(SKIN); rect.set(102, 120, 138, 162); c.drawRoundRect(rect, 10, 10, paint);
        paint.setColor(0xff4f46e5); rect.set(94, 140, 146, 170); c.drawRoundRect(rect, 12, 12, paint);
        paint.setColor(0xff1e293b); rect.set(94, 140, 146, 148); c.drawRoundRect(rect, 4, 4, paint);

        // Fingers: little, ring, middle, index (left → right). Extended ones are drawn behind the palm.
        float[] cx = {99, 113, 127, 141}, len = {32, 42, 46, 42}, tilt = {-9, -3, 1, 6};
        boolean[] fingerUp = {up[4], up[3], up[2], up[1]};
        for (int i = 0; i < 4; i++) {
            if (!fingerUp[i]) continue;
            float extra = i == 3 ? twist : 0f;
            drawFinger(c, cx[i], 96, len[i], tilt[i] + extra);
        }
        // Palm
        paint.setColor(SKIN); rect.set(91, 84, 149, 134); c.drawRoundRect(rect, 18, 18, paint);
        outline(c, rect, 18);
        // Folded fingers show as knuckles across the top of the palm
        for (int i = 0; i < 4; i++) {
            if (fingerUp[i]) continue;
            paint.setStyle(Paint.Style.FILL); paint.setColor(SKIN_SHADE);
            rect.set(cx[i] - 6.5f, 82, cx[i] + 6.5f, 100); c.drawRoundRect(rect, 6, 6, paint);
            outline(c, rect, 6);
        }
        // Palm crease
        paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(1.6f); paint.setColor(SKIN_LINE); paint.setStrokeCap(Paint.Cap.ROUND);
        Path crease = new Path(); crease.moveTo(100, 112); crease.quadTo(116, 120, 134, 108); c.drawPath(crease, paint);
        paint.setStyle(Paint.Style.FILL);
        // Thumb
        if (up[0]) {
            boolean thumbOnly = !up[1] && !up[2] && !up[3] && !up[4];
            if (thumbOnly) drawFinger(c, 141, 98, 36, 8);            // thumbs-up for 6
            else drawFinger(c, 148, 118, 32, 58);                    // out to the side
        } else {
            // Folded across the palm (for 3 it reaches over to hold the little finger)
            c.save(); c.rotate(-72, 146, 122);
            paint.setColor(SKIN_SHADE); rect.set(140, 122 - (n == 3 ? 44 : 34), 153, 126); c.drawRoundRect(rect, 6.5f, 6.5f, paint);
            outline(c, rect, 6.5f);
            c.restore();
        }
        if (n == 10) {
            // Motion arcs show the twist
            paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(3); paint.setColor(accent);
            float a = 0.5f + 0.5f * (float) Math.abs(Math.sin(phase * 3));
            paint.setAlpha((int) (255 * a));
            rect.set(127, 22, 163, 54); c.drawArc(rect, 200, 70, false, paint);
            rect.set(119, 16, 171, 60); c.drawArc(rect, 205, 60, false, paint);
            paint.setAlpha(255); paint.setStyle(Paint.Style.FILL);
        }
    }

    /** A finger as a rounded capsule growing upward from (baseX, baseY), rotated by tiltDeg. */
    private void drawFinger(Canvas c, float baseX, float baseY, float length, float tiltDeg) {
        c.save();
        c.rotate(tiltDeg, baseX, baseY);
        paint.setStyle(Paint.Style.FILL); paint.setColor(SKIN);
        rect.set(baseX - 6.5f, baseY - length, baseX + 6.5f, baseY + 6); c.drawRoundRect(rect, 6.5f, 6.5f, paint);
        outline(c, rect, 6.5f);
        paint.setStyle(Paint.Style.FILL); paint.setColor(NAIL);
        rect.set(baseX - 3.6f, baseY - length + 2.5f, baseX + 3.6f, baseY - length + 10); c.drawRoundRect(rect, 3.5f, 3.5f, paint);
        paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(1.3f); paint.setColor(SKIN_LINE);
        c.drawLine(baseX - 3, baseY - length * 0.45f, baseX + 3, baseY - length * 0.45f, paint);
        paint.setStyle(Paint.Style.FILL);
        c.restore();
    }

    private void outline(Canvas c, RectF r, float radius) {
        paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(2.2f); paint.setColor(SKIN_LINE);
        c.drawRoundRect(r, radius, radius, paint);
        paint.setStyle(Paint.Style.FILL);
    }

    private void drawLetter(Canvas c, int accent) {
        paint.setColor(0xffffffff); rect.set(57, 20, 183, 142); c.drawRoundRect(rect, 25, 25, paint);
        paint.setColor(accent); rect.set(69, 31, 171, 131); c.drawRoundRect(rect, 19, 19, paint);
        paint.setColor(0xffffffff); paint.setTextAlign(Paint.Align.CENTER); paint.setTextSize(74); paint.setFakeBoldText(true);
        c.drawText(label, 120, 105, paint); paint.setFakeBoldText(false);
    }

    private void speech(Canvas c, int color) {
        paint.setColor(color); rect.set(57, 43, 172, 113); c.drawRoundRect(rect, 22, 22, paint);
        Path p = new Path(); p.moveTo(84, 104); p.lineTo(75, 132); p.lineTo(111, 108); c.drawPath(p, paint);
        // Typing dots bounce in sequence.
        paint.setColor(0xffffffff);
        for (int i = 0; i < 3; i++) c.drawCircle(88 + i * 24, 77 - 4 * (float) Math.max(0, Math.sin(phase * 2 - i * 0.8f)), 6, paint);
        paint.setColor(0xfffbbf24); rect.set(137, 86, 194, 119); c.drawRoundRect(rect, 13, 13, paint);
        paint.setColor(0xffffffff); c.drawCircle(153, 102, 3, paint); c.drawCircle(166, 102, 3, paint); c.drawCircle(179, 102, 3, paint);
    }

    private void drawHeart(Canvas c, int color) {
        Path p = new Path(); p.moveTo(120, 132); p.cubicTo(103, 116, 62, 87, 70, 62); p.cubicTo(77, 38, 106, 37, 120, 58); p.cubicTo(137, 34, 166, 40, 172, 63); p.cubicTo(180, 88, 138, 119, 120, 132);
        paint.setColor(color); c.drawPath(p, paint);
    }

    @Override protected void onMeasure(int w, int h) {
        int width = MeasureSpec.getSize(w), height = MeasureSpec.getSize(h);
        if (MeasureSpec.getMode(h) != MeasureSpec.EXACTLY) height = (int) (getResources().getDisplayMetrics().density * 150);
        setMeasuredDimension(width, height);
    }
}
