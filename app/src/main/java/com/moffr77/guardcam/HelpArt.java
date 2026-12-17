package com.moffr77.guardcam;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

/** رسم صغير بسيط بيشرح الميزة بشكل مرئي، من غير صور خارجية. */
public class HelpArt extends View {

    public static final int CAMERA = 0;
    public static final int VIDEO = 1;
    public static final int LOCATION = 2;
    public static final int MODES = 3;
    public static final int SCHEDULE = 4;
    public static final int REPORT = 5;
    public static final int TRUSTED = 6;
    public static final int BACKUP = 7;
    public static final int LOCK = 8;
    public static final int MAIL = 9;

    private static final int GOLD = 0xFFD4AF37;
    private static final int LINE = 0xFF6A5E2E;
    private static final int SOFT = 0xFFB3A3A7;

    private int kind = CAMERA;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

    public HelpArt(Context c) { super(c); }
    public HelpArt(Context c, AttributeSet a) { super(c, a); }

    public void setKind(int k) { kind = k; invalidate(); }

    @Override
    protected void onDraw(Canvas c) {
        super.onDraw(c);
        float w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        float pad = Math.min(w, h) * 0.10f;
        RectF box = new RectF(pad, pad, w - pad, h - pad);
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFF12100A);
        c.drawRoundRect(box, pad, pad, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(2f, pad * 0.28f));
        p.setColor(LINE);
        c.drawRoundRect(box, pad, pad, p);

        float cx = w / 2f, cy = h / 2f;
        float r = Math.min(w, h) * 0.22f;
        p.setStrokeWidth(Math.max(3f, pad * 0.42f));
        p.setColor(GOLD);
        p.setStyle(Paint.Style.STROKE);

        if (kind == CAMERA) {
            p.setStyle(Paint.Style.STROKE);
            c.drawRoundRect(new RectF(cx - r * 1.5f, cy - r * 0.7f, cx + r * 1.5f, cy + r), r * 0.35f, r * 0.35f, p);
            p.setStyle(Paint.Style.FILL);
            c.drawCircle(cx, cy + r * 0.15f, r * 0.55f, p);
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFF12100A);
            c.drawCircle(cx, cy + r * 0.15f, r * 0.26f, p);
            p.setColor(GOLD);
            c.drawRect(cx + r * 0.85f, cy - r * 0.55f, cx + r * 1.15f, cy - r * 0.3f, p);
        } else if (kind == VIDEO) {
            p.setStyle(Paint.Style.STROKE);
            c.drawRoundRect(new RectF(cx - r * 1.4f, cy - r, cx + r * 1.4f, cy + r), r * 0.3f, r * 0.3f, p);
            p.setStyle(Paint.Style.FILL);
            Path t = new Path();
            t.moveTo(cx - r * 0.35f, cy - r * 0.5f);
            t.lineTo(cx + r * 0.55f, cy);
            t.lineTo(cx - r * 0.35f, cy + r * 0.5f);
            t.close();
            c.drawPath(t, p);
        } else if (kind == LOCATION) {
            p.setStyle(Paint.Style.STROKE);
            c.drawCircle(cx, cy - r * 0.3f, r * 0.62f, p);
            Path t = new Path();
            t.moveTo(cx - r * 0.5f, cy + r * 0.1f);
            t.lineTo(cx + r * 0.5f, cy + r * 0.1f);
            t.lineTo(cx, cy + r * 0.95f);
            t.close();
            c.drawPath(t, p);
            p.setStyle(Paint.Style.FILL);
            c.drawCircle(cx, cy - r * 0.3f, r * 0.2f, p);
        } else if (kind == MODES) {
            p.setStyle(Paint.Style.FILL);
            for (int i = 0; i < 3; i++) {
                RectF row = new RectF(cx - r * 1.05f, cy - r * 0.85f + i * r * 0.7f,
                        cx + r * 1.05f, cy - r * 0.85f + i * r * 0.7f + r * 0.42f);
                p.setColor(i == 1 ? GOLD : 0xFF3A3423);
                c.drawRoundRect(row, r * 0.22f, r * 0.22f, p);
            }
        } else if (kind == SCHEDULE) {
            p.setStyle(Paint.Style.FILL);
            float cell = r * 0.34f;
            float gap = r * 0.13f;
            for (int i = 0; i < 7; i++) {
                float x = cx - (7 * cell + 6 * gap) / 2f + i * (cell + gap);
                p.setColor(i == 0 || i == 1 ? GOLD : 0xFF3A3423);
                c.drawRoundRect(new RectF(x, cy - cell, x + cell, cy + cell), cell * 0.3f, cell * 0.3f, p);
            }
        } else if (kind == REPORT) {
            p.setStyle(Paint.Style.STROKE);
            c.drawRoundRect(new RectF(cx - r * 1.2f, cy - r * 1.1f, cx + r * 1.2f, cy + r * 1.1f), r * 0.2f, r * 0.2f, p);
            p.setStyle(Paint.Style.FILL);
            for (int i = 0; i < 4; i++) {
                p.setColor(i == 0 ? GOLD : SOFT);
                float y = cy - r * 0.65f + i * r * 0.42f;
                c.drawRect(cx - r * 0.85f, y, cx + (i == 0 ? r * 0.2f : r * 0.85f), y + r * 0.12f, p);
            }
        } else if (kind == TRUSTED) {
            p.setStyle(Paint.Style.STROKE);
            c.drawRoundRect(new RectF(cx - r * 1.5f, cy - r * 0.95f, cx - r * 0.25f, cy + r * 0.95f), r * 0.2f, r * 0.2f, p);
            c.drawRoundRect(new RectF(cx + r * 0.25f, cy - r * 0.95f, cx + r * 1.5f, cy + r * 0.95f), r * 0.2f, r * 0.2f, p);
            p.setStyle(Paint.Style.FILL);
            c.drawCircle(cx, cy, r * 0.16f, p);
        } else if (kind == MAIL) {
            p.setStyle(Paint.Style.STROKE);
            c.drawRoundRect(new RectF(cx - r * 1.3f, cy - r * 0.8f, cx + r * 1.3f, cy + r * 0.8f), r * 0.18f, r * 0.18f, p);
            Path t = new Path();
            t.moveTo(cx - r * 1.2f, cy - r * 0.7f);
            t.lineTo(cx, cy + r * 0.15f);
            t.lineTo(cx + r * 1.2f, cy - r * 0.7f);
            c.drawPath(t, p);
        } else if (kind == LOCK) {
            p.setStyle(Paint.Style.STROKE);
            c.drawRoundRect(new RectF(cx - r * 0.95f, cy - r * 0.15f, cx + r * 0.95f, cy + r * 1.0f), r * 0.25f, r * 0.25f, p);
            c.drawArc(new RectF(cx - r * 0.6f, cy - r * 1.15f, cx + r * 0.6f, cy + r * 0.25f), 180, 180, false, p);
            p.setStyle(Paint.Style.FILL);
            c.drawCircle(cx, cy + r * 0.4f, r * 0.18f, p);
        } else {
            p.setStyle(Paint.Style.STROKE);
            c.drawRoundRect(new RectF(cx - r * 1.1f, cy - r * 0.4f, cx + r * 1.1f, cy + r * 1.05f), r * 0.2f, r * 0.2f, p);
            Path t = new Path();
            t.moveTo(cx, cy - r * 1.1f);
            t.lineTo(cx, cy + r * 0.1f);
            t.moveTo(cx - r * 0.45f, cy - r * 0.25f);
            t.lineTo(cx, cy + r * 0.2f);
            t.lineTo(cx + r * 0.45f, cy - r * 0.25f);
            c.drawPath(t, p);
        }
    }
}
