import io

# ---------- A) DetailActivity: decode the big photo off the UI thread
p = 'app/src/main/java/com/moffr77/guardcam/DetailActivity.java'
s = io.open(p, encoding='utf-8').read()
old = '''        Bitmap bmp = MainActivity.decode(attempt.photoPath, 1600);
        if (bmp != null) photo.setImageBitmap(bmp);'''
new = '''        final String bigPath = attempt.photoPath;
        final ImageView bigView = photo;
        if (bigPath != null && bigPath.length() > 0) {
            bigView.setTag(bigPath);
            MainActivity.THUMBS.execute(new Runnable() {
                public void run() {
                    final Bitmap bmp = MainActivity.decode(bigPath, 1600);
                    if (bmp == null) return;
                    bigView.post(new Runnable() {
                        public void run() {
                            if (bigPath.equals(bigView.getTag())) bigView.setImageBitmap(bmp);
                        }
                    });
                }
            });
        }'''
assert old in s
s = s.replace(old, new, 1)
io.open(p, 'w', encoding='utf-8').write(s)
print('detail ok')

# ---------- B) CaptureResultActivity: decode off the UI thread
p = 'app/src/main/java/com/moffr77/guardcam/CaptureResultActivity.java'
s = io.open(p, encoding='utf-8').read()
old = '''    private static Bitmap load(String path, int max) {'''
if 'loadAsync' not in s:
    helper = '''    /** بيفك الصورة في الخلفية وبعدين يحطها في الواجهة. */
    static void loadAsync(final ImageView view, final String path, final int max) {
        if (view == null || path == null || path.length() == 0) return;
        view.setTag(path);
        MainActivity.THUMBS.execute(new Runnable() {
            public void run() {
                final Bitmap b = load(path, max);
                if (b == null) return;
                view.post(new Runnable() {
                    public void run() {
                        if (path.equals(view.getTag())) view.setImageBitmap(b);
                    }
                });
            }
        });
    }

    private static Bitmap load(String path, int max) {'''
    s = s.replace('    private static Bitmap load(String path, int max) {', helper, 1)
    io.open(p, 'w', encoding='utf-8').write(s)
    print('capture helper ok')

# ---------- C) LockActivity: decode the intruder photo off the UI thread
p = 'app/src/main/java/com/moffr77/guardcam/LockActivity.java'
s = io.open(p, encoding='utf-8').read()
old = '''                final Bitmap bmp = BitmapFactory.decodeByteArray(jpeg, 0, jpeg.length);
                saveAndSend(jpeg);
                runOnUiThread(new Runnable() {
                    public void run() {
                        capturing = false;
                        if (bmp == null || overlay == null) return;
                        if (shot != null) shot.setImageBitmap(bmp);'''
new = '''                final Bitmap bmp = BitmapFactory.decodeByteArray(jpeg, 0, jpeg.length);
                saveAndSend(jpeg);
                runOnUiThread(new Runnable() {
                    public void run() {
                        capturing = false;
                        if (bmp == null || overlay == null) return;
                        if (shot != null) shot.setImageBitmap(bmp);'''
assert old in s  # already decoded on the worker thread — nothing to change here
print('lock ok (already off main)')
