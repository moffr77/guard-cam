import io

# ---------- Prefs: app gate + last filter/query
p = 'app/src/main/java/com/moffr77/guardcam/Prefs.java'
s = io.open(p, encoding='utf-8').read()
if 'appGate' not in s:
    s = s.replace('''    /** إيقاف مؤقت للحماية''', '''    /** قفل التطبيق نفسه بكلمة المرور عند فتحه. */
    public boolean appGate() { return sp.getBoolean("appGate", false); }
    public void setAppGate(boolean v) { sp.edit().putBoolean("appGate", v).apply(); }

    /** آخر فلتر وبحث استخدمهم المستخدم. */
    public String lastFilter() { return sp.getString("lastFilter", "all"); }
    public void setLastFilter(String v) { sp.edit().putString("lastFilter", v == null ? "all" : v).apply(); }

    /** إيقاف مؤقت للحماية''', 1)
    io.open(p, 'w', encoding='utf-8').write(s)
    print('prefs ok')

# ---------- MainActivity: gate + restore filter/query
p = 'app/src/main/java/com/moffr77/guardcam/MainActivity.java'
s = io.open(p, encoding='utf-8').read()
old = '''        // الأيقونة ظاهرة دايمًا (نسخ قديمة كانت بتخفيها).
        Launcher.ensureVisible(this);'''
new = '''        // الأيقونة ظاهرة دايمًا (نسخ قديمة كانت بتخفيها).
        Launcher.ensureVisible(this);

        // قفل التطبيق نفسه (اختياري): كلمة المرور قبل ما حد يشوف السجل
        if (prefs.appGate() && prefs.pass() != null && prefs.pass().indexOf(':') > 0
                && System.currentTimeMillis() - prefs.unlockAt() > 120000L) {
            Intent gate = new Intent(this, LockActivity.class);
            gate.putExtra("pkg", getPackageName());
            gate.putExtra("gate", true);
            startActivity(gate);
            finish();
            return;
        }

        filter = prefs.lastFilter();'''
assert old in s
s = s.replace(old, new, 1)

# remember filter when a chip is pressed
old2 = '''                public void onClick(View v) {
                    filter = key;
                    buildFilters();
                    buildTimeline();
                }'''
new2 = '''                public void onClick(View v) {
                    filter = key;
                    new Prefs(MainActivity.this).setLastFilter(key);
                    buildFilters();
                    buildTimeline();
                }'''
assert old2 in s
s = s.replace(old2, new2, 1)
io.open(p, 'w', encoding='utf-8').write(s)
print('main ok')

# ---------- LockNowReceiver: قفل الجهاز فورًا من الإشعار
open('app/src/main/java/com/moffr77/guardcam/LockNowReceiver.java', 'w', encoding='utf-8').write('''package com.moffr77.guardcam;

import android.app.admin.DevicePolicyManager;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;

/** «اقفل الجهاز الآن» من إشعار التطبيق (محتاج صلاحية مدير الجهاز). */
public class LockNowReceiver extends BroadcastReceiver {
    public static final String ACTION = "com.moffr77.guardcam.LOCK_NOW";

    @Override
    public void onReceive(Context context, Intent intent) {
        try {
            DevicePolicyManager dpm = (DevicePolicyManager) context.getSystemService(Context.DEVICE_POLICY_SERVICE);
            ComponentName cn = new ComponentName(context, AdminReceiver.class);
            if (dpm != null && dpm.isAdminActive(cn)) dpm.lockNow();
        } catch (Throwable t) { }
    }
}
''')
print('receiver ok')

# ---------- manifest entry
p = 'app/src/main/AndroidManifest.xml'
s = io.open(p, encoding='utf-8').read()
if 'LockNowReceiver' not in s:
    s = s.replace('''        <receiver
            android:name=".PauseReceiver"''', '''        <receiver
            android:name=".LockNowReceiver"
            android:exported="false" />

        <receiver
            android:name=".PauseReceiver"''', 1)
    io.open(p, 'w', encoding='utf-8').write(s)
    print('manifest ok')

# ---------- notification: add lock-now action
p = 'app/src/main/java/com/moffr77/guardcam/GuardService.java'
s = io.open(p, encoding='utf-8').read()
old = '''            b.addAction(0, p.paused() ? "تشغيل الآن" : "إيقاف مؤقت ساعة", pp);'''
new = '''            b.addAction(0, p.paused() ? "تشغيل الآن" : "إيقاف مؤقت ساعة", pp);
            Intent lock = new Intent(this, LockNowReceiver.class);
            lock.setAction(LockNowReceiver.ACTION);
            PendingIntent lp = PendingIntent.getBroadcast(this, 3, lock, pendingFlags());
            b.addAction(0, "اقفل الجهاز", lp);'''
assert old in s
s = s.replace(old, new, 1)
io.open(p, 'w', encoding='utf-8').write(s)
print('notification ok')

# ---------- settings switch for app gate: add to the protection card
p = 'app/src/main/res/layout/activity_settings.xml'
s = io.open(p, encoding='utf-8').read()
if 'swAppGate' not in s:
    anchor = '''        <LinearLayout
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:layout_marginTop="22dp"
            android:gravity="center_vertical"
            android:orientation="horizontal">

            <View
                android:layout_width="3dp"
                android:layout_height="16dp"
                android:background="@drawable/rule_gold" />

            <TextView
                style="@style/SectionTitle"
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:layout_marginStart="8dp"
                android:text="إيقاف مؤقت" />'''
    block = '''        <LinearLayout
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:layout_marginTop="22dp"
            android:gravity="center_vertical"
            android:orientation="horizontal">

            <View
                android:layout_width="3dp"
                android:layout_height="16dp"
                android:background="@drawable/rule_gold" />

            <TextView
                style="@style/SectionTitle"
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:layout_marginStart="8dp"
                android:text="قفل التطبيق" />
        </LinearLayout>
        <LinearLayout
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:layout_marginTop="10dp"
            android:background="@drawable/card"
            android:orientation="vertical"
            android:padding="16dp">

            <LinearLayout
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:gravity="center_vertical"
                android:orientation="horizontal">

                <LinearLayout
                    android:layout_width="0dp"
                    android:layout_height="wrap_content"
                    android:layout_weight="1"
                    android:orientation="vertical">

                    <TextView
                        android:layout_width="match_parent"
                        android:layout_height="wrap_content"
                        android:gravity="right"
                        android:text="كلمة المرور عند فتح التطبيق"
                        android:textColor="@color/text_primary"
                        android:textSize="15sp" />

                    <TextView
                        android:layout_width="match_parent"
                        android:layout_height="wrap_content"
                        android:layout_marginTop="3dp"
                        android:gravity="right"
                        android:lineSpacingExtra="2dp"
                        android:text="لو حد فتح التطبيق، مش هيشوف السجل والصور غير بكلمة المرور"
                        android:textColor="@color/text_secondary"
                        android:textSize="12sp" />
                </LinearLayout>

                <Switch
                    android:id="@+id/swAppGate"
                    android:layout_width="wrap_content"
                    android:layout_height="wrap_content"
                    android:layout_marginStart="10dp"
                    android:thumbTint="@color/switch_thumb"
                    android:trackTint="@color/switch_track" />
            </LinearLayout>
        </LinearLayout>
''' + anchor
    assert anchor in s
    s = s.replace(anchor, block, 1)
    io.open(p, 'w', encoding='utf-8').write(s)
    print('settings layout ok')
