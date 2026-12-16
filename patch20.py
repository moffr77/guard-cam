import io

# ---------- A) MainActivity: decode thumbnails off the main thread
p = 'app/src/main/java/com/moffr77/guardcam/MainActivity.java'
s = io.open(p, encoding='utf-8').read()
old = '''            Bitmap bmp = decode(a.photoPath, 200);
            if (bmp != null) thumb.setImageBitmap(bmp);'''
new = '''            final String thumbPath = a.photoPath;
            thumb.setImageBitmap(null);
            thumb.setTag(thumbPath);
            if (thumbPath != null && thumbPath.length() > 0) {
                THUMBS.execute(new Runnable() {
                    public void run() {
                        final Bitmap bmp = decode(thumbPath, 200);
                        if (bmp == null) return;
                        thumb.post(new Runnable() {
                            public void run() {
                                if (thumbPath.equals(thumb.getTag())) thumb.setImageBitmap(bmp);
                            }
                        });
                    }
                });
            }'''
assert old in s
s = s.replace(old, new, 1)
if 'THUMBS' not in s.split('public class')[0]:
    s = s.replace('public class MainActivity extends Activity {',
                  'public class MainActivity extends Activity {\n\n'
                  '    /** ثريدات قليلة لتحميل الصور المصغرة بعيد عن الواجهة. */\n'
                  '    private static final java.util.concurrent.ExecutorService THUMBS =\n'
                  '            java.util.concurrent.Executors.newFixedThreadPool(2);', 1)
io.open(p, 'w', encoding='utf-8').write(s)
print('main ok')

# ---------- B) GalleryActivity: decode off the main thread
p = 'app/src/main/java/com/moffr77/guardcam/GalleryActivity.java'
s = io.open(p, encoding='utf-8').read()
old = '''                Bitmap bmp = MainActivity.decode(c.file.getAbsolutePath(), 300);'''
new = '''                final String gPath = c.file.getAbsolutePath();
                final ImageView gImg = img;
                gImg.setTag(gPath);
                MainActivity.THUMBS.execute(new Runnable() {
                    public void run() {
                        final Bitmap bmp2 = MainActivity.decode(gPath, 300);
                        if (bmp2 == null) return;
                        gImg.post(new Runnable() {
                            public void run() {
                                if (gPath.equals(gImg.getTag())) gImg.setImageBitmap(bmp2);
                            }
                        });
                    }
                });
                Bitmap bmp = null;'''
assert old in s
s = s.replace(old, new, 1)
io.open(p, 'w', encoding='utf-8').write(s)
print('gallery ok')

# make THUMBS accessible
p = 'app/src/main/java/com/moffr77/guardcam/MainActivity.java'
s = io.open(p, encoding='utf-8').read()
s = s.replace('    private static final java.util.concurrent.ExecutorService THUMBS =',
              '    static final java.util.concurrent.ExecutorService THUMBS =', 1)
io.open(p, 'w', encoding='utf-8').write(s)
print('visibility ok')
