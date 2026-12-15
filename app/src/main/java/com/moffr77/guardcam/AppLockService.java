package com.moffr77.guardcam;

import android.accessibilityservice.AccessibilityService;
import android.content.Intent;
import android.view.accessibility.AccessibilityEvent;

public class AppLockService extends AccessibilityService {

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        try {
            if (event == null || event.getEventType() != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return;
            CharSequence p = event.getPackageName();
            if (p == null) return;
            String pkg = p.toString();
            if (pkg.length() == 0 || pkg.equals(getPackageName())) return;

            Prefs prefs = new Prefs(this);
            if (!prefs.appLock()) return;
            String locked = prefs.lockedApps();
            if (locked == null || locked.length() == 0) return;
            boolean hit = false;
            String[] parts = locked.split(",");
            for (int i = 0; i < parts.length; i++) {
                if (parts[i].trim().equals(pkg)) { hit = true; break; }
            }
            if (!hit) return;
            if (System.currentTimeMillis() - prefs.unlockAt() < 60000L) return;

            Intent i = new Intent(this, LockActivity.class);
            i.putExtra("pkg", pkg);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(i);
        } catch (Throwable t) { }
    }

    @Override
    public void onInterrupt() { }
}
