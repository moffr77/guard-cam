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

/** Records a short silent video clip from the front camera, best effort. */
public final class VideoCapture {

    public static void recordFront(Context ctx, File outFile, int seconds, long timeoutMs) throws Exception {
        CameraManager cm = (CameraManager) ctx.getSystemService(Context.CAMERA_SERVICE);
        String camId = null;
        String[] ids = cm.getCameraIdList();
        for (int i = 0; i < ids.length; i++) {
            CameraCharacteristics ch = cm.getCameraCharacteristics(ids[i]);
            Integer facing = ch.get(CameraCharacteristics.LENS_FACING);
            if (facing != null && facing.intValue() == CameraCharacteristics.LENS_FACING_FRONT) { camId = ids[i]; break; }
        }
        if (camId == null) throw new Exception("مفيش كاميرا أمامية");

        HandlerThread thread = new HandlerThread("guardcam-video");
        thread.start();
        final Handler handler = new Handler(thread.getLooper());
        final SurfaceTexture texture = new SurfaceTexture(10);
        texture.setDefaultBufferSize(640, 480);
        final Surface dummy = new Surface(texture);
        final MediaRecorder rec = new MediaRecorder();

        rec.setAudioSource(MediaRecorder.AudioSource.CAMCORDER);
        rec.setVideoSource(MediaRecorder.VideoSource.SURFACE);
        rec.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
        rec.setVideoEncodingBitRate(2000000);
        rec.setVideoFrameRate(30);
        rec.setVideoSize(640, 480);
        rec.setVideoEncoder(MediaRecorder.VideoEncoder.H264);
        rec.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
        rec.setOutputFile(outFile.getAbsolutePath());
        rec.prepare();

        final CameraDevice[] deviceRef = new CameraDevice[1];
        final CameraCaptureSession[] sessionRef = new CameraCaptureSession[1];
        final CountDownLatch openLatch = new CountDownLatch(1);
        final CountDownLatch sessionLatch = new CountDownLatch(1);

        CameraDevice.StateCallback deviceCb = new CameraDevice.StateCallback() {
            public void onOpened(CameraDevice d) { deviceRef[0] = d; openLatch.countDown(); }
            public void onDisconnected(CameraDevice d) { try { d.close(); } catch (Throwable t) { } openLatch.countDown(); }
            public void onError(CameraDevice d, int error) { try { d.close(); } catch (Throwable t) { } openLatch.countDown(); }
        };

        try {
            cm.openCamera(camId, deviceCb, handler);
            if (!openLatch.await(timeoutMs, TimeUnit.MILLISECONDS) || deviceRef[0] == null) throw new Exception("مقدرتش أفتح الكاميرا");
            final CameraDevice device = deviceRef[0];
            List<Surface> targets = new ArrayList<Surface>();
            targets.add(rec.getSurface());
            targets.add(dummy);
            device.createCaptureSession(targets, new CameraCaptureSession.StateCallback() {
                public void onConfigured(CameraCaptureSession s) { sessionRef[0] = s; sessionLatch.countDown(); }
                public void onConfigureFailed(CameraCaptureSession s) { sessionLatch.countDown(); }
            }, handler);
            if (!sessionLatch.await(timeoutMs, TimeUnit.MILLISECONDS) || sessionRef[0] == null) throw new Exception("مقدرتش أجهّز التسجيل");

            CaptureRequest.Builder req = device.createCaptureRequest(CameraDevice.TEMPLATE_RECORD);
            req.addTarget(rec.getSurface());
            req.addTarget(dummy);
            sessionRef[0].setRepeatingRequest(req.build(), null, handler);
            rec.start();
            Thread.sleep(seconds * 1000L);
            rec.stop();
        } finally {
            try { rec.reset(); } catch (Throwable t) { }
            try { rec.release(); } catch (Throwable t) { }
            try { if (sessionRef[0] != null) sessionRef[0].close(); } catch (Throwable t) { }
            try { if (deviceRef[0] != null) deviceRef[0].close(); } catch (Throwable t) { }
            try { dummy.release(); } catch (Throwable t) { }
            try { texture.release(); } catch (Throwable t) { }
            try { thread.quitSafely(); } catch (Throwable t) { }
        }
    }
}
