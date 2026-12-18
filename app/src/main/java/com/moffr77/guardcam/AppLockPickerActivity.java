package com.moffr77.guardcam;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class AppLockPickerActivity extends Activity {

    private static class AppItem {
        String pkg;
        String label;
        Drawable icon;
        boolean checked;
    }

    private final List<AppItem> items = new ArrayList<AppItem>();
    private AppAdapter adapter;
    private Prefs prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_applock);
        View backAppLock = findViewById(R.id.btnBackAppLock);
        if (backAppLock != null) backAppLock.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { finish(); }
        });
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        prefs = new Prefs(this);

        TextView access = (TextView) findViewById(R.id.txtAccess);
        if (!accessibilityOk()) {
            access.setText("خدمة قفل التطبيقات غير مفعّلة. اضغط هنا وفعّل «كاشف اللصوص» من إعدادات إمكانية الوصول.");
            access.setTextColor(Color.parseColor("#E01B1B"));
            access.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    try { startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)); } catch (Throwable t) { }
                }
            });
        } else {
            access.setText("خدمة قفل التطبيقات مفعّلة.");
            access.setTextColor(Color.parseColor("#3FB950"));
        }

        loadApps();

        ListView list = (ListView) findViewById(R.id.listApps);
        adapter = new AppAdapter();
        list.setAdapter(adapter);

        Button save = (Button) findViewById(R.id.btnSaveApps);
        save.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < items.size(); i++) {
                    AppItem it = items.get(i);
                    if (!it.checked) continue;
                    if (sb.length() > 0) sb.append(",");
                    sb.append(it.pkg);
                }
                prefs.setLockedApps(sb.toString());
                prefs.setAppLock(sb.length() > 0);
                Toast.makeText(AppLockPickerActivity.this, "تم الحفظ: " + Util.ar(countChecked()) + " تطبيق", Toast.LENGTH_SHORT).show();
                finish();
            }
        });
    }

    private int countChecked() {
        int n = 0;
        for (int i = 0; i < items.size(); i++) if (items.get(i).checked) n++;
        return n;
    }

    private boolean accessibilityOk() {
        try {
            String s = Settings.Secure.getString(getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
            return s != null && s.contains(getPackageName() + "/" + AppLockService.class.getName());
        } catch (Throwable t) { return false; }
    }

    private void loadApps() {
        Set<String> locked = new HashSet<String>();
        String cur = prefs.lockedApps();
        if (cur != null && cur.length() > 0) {
            String[] parts = cur.split(",");
            for (int i = 0; i < parts.length; i++) locked.add(parts[i].trim());
        }
        PackageManager pm = getPackageManager();
        Intent main = new Intent(Intent.ACTION_MAIN, null);
        main.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> resolved = pm.queryIntentActivities(main, 0);
        for (int i = 0; i < resolved.size(); i++) {
            ResolveInfo ri = resolved.get(i);
            String pkg = ri.activityInfo.packageName;
            if (pkg.equals(getPackageName())) continue;
            AppItem it = new AppItem();
            it.pkg = pkg;
            it.label = ri.loadLabel(pm).toString();
            it.icon = ri.loadIcon(pm);
            it.checked = locked.contains(pkg);
            items.add(it);
        }
        Collections.sort(items, new Comparator<AppItem>() {
            public int compare(AppItem a, AppItem b) { return a.label.compareToIgnoreCase(b.label); }
        });
    }

    private class AppAdapter extends BaseAdapter {
        public int getCount() { return items.size(); }
        public Object getItem(int i) { return items.get(i); }
        public long getItemId(int i) { return i; }

        public View getView(int position, View convert, ViewGroup parent) {
            View v = convert;
            if (v == null) v = LayoutInflater.from(AppLockPickerActivity.this).inflate(R.layout.item_app, parent, false);
            final AppItem it = items.get(position);
            ImageView icon = (ImageView) v.findViewById(R.id.appIcon);
            TextView name = (TextView) v.findViewById(R.id.appName);
            CheckBox check = (CheckBox) v.findViewById(R.id.appCheck);
            icon.setImageDrawable(it.icon);
            name.setText(it.label);
            check.setChecked(it.checked);
            View.OnClickListener toggle = new View.OnClickListener() {
                public void onClick(View view) {
                    it.checked = !it.checked;
                    notifyDataSetChanged();
                }
            };
            v.setOnClickListener(toggle);
            check.setOnClickListener(new View.OnClickListener() {
                public void onClick(View view) {
                    it.checked = ((CheckBox) view).isChecked();
                }
            });
            return v;
        }
    }
}
