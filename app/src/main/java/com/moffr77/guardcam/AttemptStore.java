package com.moffr77.guardcam;

import android.content.Context;
import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.util.ArrayList;
import java.util.List;

public final class AttemptStore {
    private static final String FILE = Store.ATTEMPTS_JSON;
    private static final Object LOCK = new Object();

    private AttemptStore() { }

    public static List<Attempt> load(Context c) {
        List<Attempt> out = new ArrayList<Attempt>();
        synchronized (LOCK) {
            Store.migrate(c);
            File f = new File(Store.filesDir(c), FILE);
            if (!f.exists()) return out;
            try {
                byte[] buf = new byte[(int) f.length()];
                FileInputStream in = new FileInputStream(f);
                int n = in.read(buf);
                in.close();
                String s = new String(buf, 0, Math.max(n, 0), "UTF-8");
                JSONArray arr = new JSONArray(s);
                for (int i = 0; i < arr.length(); i++) out.add(Attempt.fromJson(arr.getJSONObject(i)));
            } catch (Throwable t) { }
        }
        return out;
    }

    private static void save(Context c, List<Attempt> list) {
        synchronized (LOCK) {
            try {
                JSONArray arr = new JSONArray();
                for (Attempt a : list) arr.put(a.toJson());
                FileOutputStream fos = new FileOutputStream(new File(Store.filesDir(c), FILE));
                OutputStreamWriter w = new OutputStreamWriter(fos, "UTF-8");
                w.write(arr.toString());
                w.close();
                fos.close();
            } catch (Throwable t) { }
        }
    }

    /** استبدال القائمة كلها (التنظيف التلقائي). */
    public static void replace(Context c, List<Attempt> list) { save(c, list); }

    public static void add(Context c, Attempt a) {
        List<Attempt> list = load(c);
        list.add(0, a);
        if (list.size() > Cleanup.MAX_EVENTS) {
            // بنقصّر العدد من الأقدم، وبنسيب أي حدث لسه مااتبعتش عشان مفيش بيانات تتبعت تضيع
            List<Attempt> keep = new ArrayList<Attempt>();
            int dropped = 0;
            for (Attempt x : list) {
                boolean unsent = "pending".equals(x.status) || "failed".equals(x.status);
                if (dropped < list.size() - Cleanup.MAX_EVENTS && !unsent) {
                    deleteFiles(x);
                    dropped++;
                    continue;
                }
                keep.add(x);
            }
            list = keep;
        }
        save(c, list);
    }

    public static void update(Context c, Attempt a) {
        List<Attempt> list = load(c);
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).id.equals(a.id)) { list.set(i, a); break; }
        }
        save(c, list);
    }

    public static void remove(Context c, Attempt a) {
        List<Attempt> list = load(c);
        List<Attempt> keep = new ArrayList<Attempt>();
        for (Attempt x : list) if (!x.id.equals(a.id)) keep.add(x);
        deleteFiles(a);
        save(c, keep);
    }

    public static void clear(Context c) {
        List<Attempt> list = load(c);
        for (Attempt a : list) deleteFiles(a);
        save(c, new ArrayList<Attempt>());
    }

    public static void deleteFiles(Attempt a) {
        try { if (a.photoPath != null && a.photoPath.length() > 0) new File(a.photoPath).delete(); } catch (Throwable t) { }
        try { if (a.photoBackPath != null && a.photoBackPath.length() > 0) new File(a.photoBackPath).delete(); } catch (Throwable t) { }
        try { if (a.photoPath2 != null && a.photoPath2.length() > 0) new File(a.photoPath2).delete(); } catch (Throwable t) { }
        try { if (a.photoPath3 != null && a.photoPath3.length() > 0) new File(a.photoPath3).delete(); } catch (Throwable t) { }
        try { if (a.videoPath != null && a.videoPath.length() > 0) new File(a.videoPath).delete(); } catch (Throwable t) { }
        try { if (a.audioPath != null && a.audioPath.length() > 0) new File(a.audioPath).delete(); } catch (Throwable t) { }
    }

    public static Attempt byId(Context c, String id) {
        for (Attempt a : load(c)) if (a.id.equals(id)) return a;
        return null;
    }

    /** وقت آخر إرسال نجح فعلًا (بريد أو SMS)، أو 0 لو مفيش. */
    public static long lastSentAt(Context c) {
        long best = 0L;
        List<Attempt> list = load(c);
        for (int i = 0; i < list.size(); i++) {
            Attempt a = list.get(i);
            if (a == null) continue;
            boolean ok = "sent".equals(a.status) || "sms".equals(a.status);
            if (ok && a.ts > best) best = a.ts;
        }
        return best;
    }

    public static int pendingCount(Context c) {
        int n = 0;
        for (Attempt a : load(c)) if (!"sent".equals(a.status)) n++;
        return n;
    }
}
