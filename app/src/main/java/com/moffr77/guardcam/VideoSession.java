package com.moffr77.guardcam;

import android.content.Context;
import android.graphics.SurfaceTexture;
import android.hardware.camera2.CameraCaptureSession;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraDevice;
import android.hardware.camera2.CameraManager;
import android.hardware.camera2.CaptureRequest;
import android.media.MediaRecorder;
import android.os.Handler;
import android.os.HandlerThread;
import android.view.Surface;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * Records the front camera (480p, with microphone audio) with no preview on screen.
 * Used for the whole session between the first failed unlock and the successful one.
 */
public class VideoSession {
    private MediaRecorder recorder;
    private CameraDevice device;
    private CameraCaptureSession session;
    private Surface dummySurface;
    private SurfaceTexture texture;
    private HandlerThread thread;
    private File file;
    private boolean running;

    public synchronized boolean isRunning() { return running; }

    public synchronized File start(Context ctx, File out) throws Exception {
        return start(ctx, out, true);
    }

    /** مقاس وبِترِيت الفيديو حسب الجودة: ٠ عالية ٧٢٠p، ١ متوسطة ٤٨٠p، ٢ موفّرة ٣٦٠p. */
    public static int[] profileFor(int level) {
        if (level <= 0) return new int[] { 1280, 720, 900000 };
        if (level >= 2) return new int[] { 480, 360, 220000 };
        return new int[] { 640, 480, 320000 };
    }

    public static String label(int level) {
        if (level <= 0) return "عالية";
        if (level >= 2) return "موفّرة";
        return "متوسطة";
    }

    /** withAudio=false = فيديو صامت (من غير مسار صوت). */
    public synchronized File start(Context ctx, File out, boolean withAudio) throws Exception {
        CameraManager cm = (CameraManager) ctx.getSystemService(Context.CAMERA_SERVICE);
        String camId = null;
        String[] ids = cm.getCameraIdList();
        for (int i = 0; i < ids.length; i++) {
            CameraCharacteristics ch = cm.getCameraCharacteristics(ids[i]);
            Integer facing = ch.get(CameraCharacteristics.LENS_FACING);
            if (facing != null && facing.intValue() == CameraCharacteristics.LENS_FACING_FRONT) { camId = ids[i]; break; }
        }
        if (camId == null) throw new Exception("لا توجد كاميرا أمامية");

        file = out;
        thread = new HandlerThread("kashef-video");
        thread.start();
        final Handler handler = new Handler(thread.getLooper());

        int[] prof = profileFor(new Prefs(ctx).videoQuality());
        final int vw = prof[0], vh = prof[1], vBitrate = prof[2];
        texture = new SurfaceTexture(10);
        texture.setDefaultBufferSize(vw, vh);
        dummySurface = new Surface(texture);

        recorder = new MediaRecorder();
        if (withAudio) recorder.setAudioSource(MediaRecorder.AudioSource.CAMCORDER);
        recorder.setVideoSource(MediaRecorder.VideoSource.SURFACE);
        recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
        recorder.setVideoEncodingBitRate(vBitrate);
        recorder.setVideoFrameRate(20);
        recorder.setVideoSize(vw, vh);
        recorder.setVideoEncoder(MediaRecorder.VideoEncoder.H264);
        if (withAudio) {
            recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
            recorder.setAudioChannels(1);
            recorder.setAudioSamplingRate(22050);
            recorder.setAudioEncodingBitRate(32000);
        }
        recorder.setAudioChannels(1);
        recorder.setAudioSamplingRate(22050);
        recorder.setAudioEncodingBitRate(32000);
        recorder.setOutputFile(out.getAbsolutePath());
        recorder.prepare();

        final CameraDevice[] deviceRef = new CameraDevice[1];
        final CameraCaptureSession[] sessionRef = new CameraCaptureSession[1];
        final CountDownLatch openLatch = new CountDownLatch(1);
        final CountDownLatch sessionLatch = new CountDownLatch(1);

        CameraDevice.StateCallback cb = new CameraDevice.StateCallback() {
            public void onOpened(CameraDevice d) { deviceRef[0] = d; openLatch.countDown(); }
            public void onDisconnected(CameraDevice d) { try { d.close(); } catch (Throwable t) { } openLatch.countDown(); }
            public void onError(CameraDevice d, int e) { try { d.close(); } catch (Throwable t) { } openLatch.countDown(); }
        };

        cm.openCamera(camId, cb, handler);
        if (!openLatch.await(8000, TimeUnit.MILLISECONDS) || deviceRef[0] == null) throw new Exception("تعذّر فتح الكاميرا");
        device = deviceRef[0];

        List<Surface> targets = new ArrayList<Surface>();
        targets.add(recorder.getSurface());
        targets.add(dummySurface);
        device.createCaptureSession(targets, new CameraCaptureSession.StateCallback() {
            public void onConfigured(CameraCaptureSession s) { sessionRef[0] = s; sessionLatch.countDown(); }
            public void onConfigureFailed(CameraCaptureSession s) { sessionLatch.countDown(); }
        }, handler);
        if (!sessionLatch.await(8000, TimeUnit.MILLISECONDS) || sessionRef[0] == null) throw new Exception("مقدرتش أجهّز التسجيل");
        session = sessionRef[0];

        CaptureRequest.Builder req = device.createCaptureRequest(CameraDevice.TEMPLATE_RECORD);
        req.addTarget(recorder.getSurface());
        req.addTarget(dummySurface);
        session.setRepeatingRequest(req.build(), null, handler);
        recorder.start();
        running = true;
        return out;
    }

    public synchronized File stop() {
        if (!running) return null;
        running = false;
        try { recorder.stop(); } catch (Throwable t) { }
        try { recorder.reset(); } catch (Throwable t) { }
        try { recorder.release(); } catch (Throwable t) { }
        recorder = null;
        try { if (session != null) session.close(); } catch (Throwable t) { }
        try { if (device != null) device.close(); } catch (Throwable t) { }
        try { if (dummySurface != null) dummySurface.release(); } catch (Throwable t) { }
        try { if (texture != null) texture.release(); } catch (Throwable t) { }
        try { if (thread != null) thread.quitSafely(); } catch (Throwable t) { }
        session = null;
        device = null;
        return file;
    }
}
