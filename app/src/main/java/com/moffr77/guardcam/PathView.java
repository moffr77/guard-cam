package com.moffr77.guardcam;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PointF;
import android.util.AttributeSet;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

/**
 * خريطة مسار مبسّطة: بترسم نقاط التحرّك على شبكة داكنة بخط أحمر متوهج
 * من غير أي خدمة خارجية (بتشتغل بدون إنترنت).
 */
public class PathView extends View {

    private final List<PointF> points = new ArrayList<PointF>();
    private final Paint grid = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pin = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pinCore = new Paint(Paint.ANTI_ALIAS_FLAG);

    public PathView(Context c) { super(c); init(); }
    public PathView(Context c, AttributeSet a) { super(c, a); init(); }

    private void init() {
        grid.setColor(Color.parseColor("#1E1114"));
        grid.setStrokeWidth(1f);
        line.setColor(Color.parseColor("#FF2E3F"));
        line.setStrokeWidth(6f);
        line.setStyle(Paint.Style.STROKE);
        line.setStrokeCap(Paint.Cap.ROUND);
        line.setStrokeJoin(Paint.Join.ROUND);
        glow.setColor(Color.parseColor("#66FF2E3F"));
        glow.setStrokeWidth(18f);
        glow.setStyle(Paint.Style.STROKE);
        glow.setStrokeCap(Paint.Cap.ROUND);
        pin.setColor(Color.parseColor("#FF2E3F"));
        pinCore.setColor(Color.parseColor("#FFF7F2F3"));
    }

    /** نقاط بإحداثيات حقيقية (lat/lon) — بنعملها تطبيع للمساحة. */
    public void setGeoPoints(double[][] pts) {
        points.clear();
        if (pts == null || pts.length == 0) { invalidate(); return; }
        double minLat = pts[0][0], maxLat = pts[0][0], minLon = pts[0][1], maxLon = pts[0][1];
        for (double[] p : pts) {
            minLat = Math.min(minLat, p[0]);
            maxLat = Math.max(maxLat, p[0]);
            minLon = Math.min(minLon, p[1]);
            maxLon = Math.max(maxLon, p[1]);
        }
        double spanLat = Math.max(1e-5, maxLat - minLat);
        double spanLon = Math.max(1e-5, maxLon - minLon);
        for (double[] p : pts) {
            float x = (float) ((p[1] - minLon) / spanLon);
            float y = (float) ((maxLat - p[0]) / spanLat);
            points.add(new PointF(x, y));
        }
        invalidate();
    }

    public int pointCount() { return points.size(); }

    @Override
    protected void onDraw(Canvas c) {
        super.onDraw(c);
        float w = getWidth(), h = getHeight();
        float pad = 34f;
        // شبكة
        for (int i = 1; i < 6; i++) {
            float x = pad + (w - 2 * pad) * i / 6f;
            float y = pad + (h - 2 * pad) * i / 6f;
            c.drawLine(x, pad, x, h - pad, grid);
            c.drawLine(pad, y, w - pad, y, grid);
        }
        if (points.size() < 2) {
            pin.setAlpha(120);
            c.drawCircle(w / 2f, h / 2f, 14f, pin);
            pin.setAlpha(255);
            c.drawCircle(w / 2f, h / 2f, 6f, pinCore);
            return;
        }
        Path p = new Path();
        Path pg = new Path();
        for (int i = 0; i < points.size(); i++) {
            float x = pad + points.get(i).x * (w - 2 * pad);
            float y = pad + points.get(i).y * (h - 2 * pad);
            if (i == 0) { p.moveTo(x, y); pg.moveTo(x, y); }
            else { p.lineTo(x, y); pg.lineTo(x, y); }
        }
        c.drawPath(pg, glow);
        c.drawPath(p, line);
        PointF last = points.get(points.size() - 1);
        float lx = pad + last.x * (w - 2 * pad);
        float ly = pad + last.y * (h - 2 * pad);
        c.drawCircle(lx, ly, 16f, pin);
        c.drawCircle(lx, ly, 7f, pinCore);
    }
}
