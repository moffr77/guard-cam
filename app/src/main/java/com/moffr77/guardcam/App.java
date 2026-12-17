package com.moffr77.guardcam;

import android.app.Activity;
import android.app.Application;
import android.os.Bundle;
import android.view.View;
import android.view.ViewTreeObserver;

/** نقطة تشغيل التطبيق: بتثبّت خط التطبيق على كل شاشة أول ما تترسم. */
public class App extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        try { Queue.schedule(this); } catch (Throwable t) { }
        registerActivityLifecycleCallbacks(new ActivityLifecycleCallbacks() {
            public void onActivityCreated(Activity a, Bundle b) {
                hook(a);
            }
            public void onActivityStarted(Activity a) { }
            public void onActivityResumed(Activity a) { Fonts.apply(decor(a)); }
            public void onActivityPaused(Activity a) { }
            public void onActivityStopped(Activity a) { }
            public void onActivitySaveInstanceState(Activity a, Bundle b) { }
            public void onActivityDestroyed(Activity a) { }
        });
    }

    private static View decor(Activity a) {
        try { return a.getWindow().getDecorView(); } catch (Throwable t) { return null; }
    }

    /** كل ما الشاشة تترسم من جديد (بما فيها الصفوف اللي بتتضاف بعدين) الخط بيتظبط. */
    private static void hook(final Activity a) {
        final View root = decor(a);
        if (root == null) return;
        try {
            root.getViewTreeObserver().addOnGlobalLayoutListener(new ViewTreeObserver.OnGlobalLayoutListener() {
                public void onGlobalLayout() { Fonts.apply(root); }
            });
        } catch (Throwable t) { }
        Fonts.apply(root);
    }
}
