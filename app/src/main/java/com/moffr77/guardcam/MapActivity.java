package com.moffr77.guardcam;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** الموقع المباشر: مسار التحرّك + الإحداثيات + فتح المكان في الخرائط. */
public class MapActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_map);
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        PathView pathView = (PathView) findViewById(R.id.pathView);
        TextView coords = (TextView) findViewById(R.id.txtMapCoords);
        TextView place = (TextView) findViewById(R.id.txtMapPlace);
        TextView meta = (TextView) findViewById(R.id.txtMapMeta);
        Button open = (Button) findViewById(R.id.btnMapOpen);

        final List<double[]> pts = new ArrayList<double[]>();
        List<Attempt> all = AttemptStore.load(this);
        long newest = 0;
        double lastLat = 0, lastLon = 0;
        String lastAddr = "";
        for (int i = 0; i < all.size(); i++) {
            Attempt a = all.get(i);
            if (!a.hasLoc) continue;
            pts.add(new double[] { a.lat, a.lon });
            if (a.ts >= newest) {
                newest = a.ts;
                lastLat = a.lat;
                lastLon = a.lon;
                lastAddr = a.address == null ? "" : a.address;
            }
        }
        Prefs prefs = new Prefs(this);
        if (pts.isEmpty() && prefs.lastLocTs() > 0) {
            lastLat = prefs.lastLat();
            lastLon = prefs.lastLon();
            lastAddr = prefs.lastAddr() == null ? "" : prefs.lastAddr();
            pts.add(new double[] { lastLat, lastLon });
        }

        double[][] arr = new double[pts.size()][];
        for (int i = 0; i < pts.size(); i++) arr[i] = pts.get(i);
        pathView.setGeoPoints(arr);

        if (pts.isEmpty()) {
            coords.setText("لا توجد قراءة موقع بعد");
            place.setText("فعّل الحماية واترك التطبيق يسجّل الموقع مع كل حدث.");
            meta.setText("عدد النقاط: صفر");
            open.setEnabled(false);
            open.setText("لا يوجد موقع لفتحه بعد");
            open.setAlpha(0.45f);
        } else {
            coords.setText(Util.ar(String.format(Locale.US, "%.5f, %.5f", lastLat, lastLon)));
            place.setText(lastAddr.length() > 0 ? lastAddr : "مكان غير معروف");
            String when = new SimpleDateFormat("dd/MM HH:mm", Util.AR_LOCALE).format(new Date(newest));
            meta.setText("عدد النقاط: " + Util.ar(pts.size()) + " • آخر قراءة: " + when);
        }

        final double lat = lastLat, lon = lastLon;
        open.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(Device.mapsLink(lat, lon))));
                } catch (Throwable t) { }
            }
        });
        findViewById(R.id.btnMapBack).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { finish(); }
        });
    }
}
