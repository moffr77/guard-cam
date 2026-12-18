package com.moffr77.guardcam;

import android.content.Context;
import android.graphics.ImageFormat;
import android.graphics.SurfaceTexture;
import android.hardware.camera2.CameraCaptureSession;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraDevice;
import android.hardware.camera2.CameraMetadata;
import android.hardware.camera2.CameraManager;
import android.hardware.camera2.CaptureRequest;
import android.hardware.camera2.params.StreamConfigurationMap;
import android.media.Image;
import android.media.ImageReader;
import android.os.Handler;
import android.os.HandlerThread;
import android.util.Size;
import android.view.Surface;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * Captures one JPEG from the front camera without showing any preview on screen.
 * A throwaway SurfaceTexture is used as the preview target so the device believes a
 * preview exists, and the still frame comes out of an ImageReader.
 */
public final class CameraCapture {

    public static byte[] captureFront(Context ctx, long timeoutMs) throws Exception {
        return capture(ctx, timeoutMs, true);
    }

    /** صورة بالكاميرا الخلفية (المكان المحيط). */
    public static byte[] captureBack(Context ctx, long timeoutMs) throws Exception {
        return capture(ctx, timeoutMs, false);
    }

    private static byte[] capture(Context ctx, long timeoutMs, boolean front) throws Exception {
        CameraManager cm = (CameraManager) ctx.getSystemService(Context.CAMERA_SERVICE);
        String camId = null;
        String[] ids = cm.getCameraIdList();
        for (int i = 0; i < ids.length; i++) {
            CameraCharacteristics ch = cm.getCameraCharacteristics(ids[i]);
            Integer facing = ch.get(CameraCharacteristics.LENS_FACING);
            int want = front ? CameraCharacteristics.LENS_FACING_FRONT : CameraCharacteristics.LENS_FACING_BACK;
            if (facing != null && facing.intValue() == want) {
                camId = ids[i];
                break;
            }
        }
        if (camId == null) throw new Exception(front ? "لا توجد كاميرا أمامية" : "لا توجد كاميرا خلفية");
        CameraCharacteristics ch = cm.getCameraCharacteristics(camId);
        StreamConfigurationMap map = ch.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP);
        Size best = null;
        if (map != null) {
            Size[] sizes = map.getOutputSizes(ImageFormat.JPEG);
            if (sizes != null) {
                for (int i = 0; i < sizes.length; i++) {
                    Size s = sizes[i];
                    // سقف ١٩٢٠ عشان ملامح الوش تبان أوضح من غير ما الصورة تتخن
                    if (s.getWidth() <= 1920 && (best == null || s.getWidth() > best.getWidth())) best = s;
                }
                if (best == null && sizes.length > 0) best = sizes[0];
            }
        }
        if (best == null) best = new Size(640, 480);

        HandlerThread thread = new HandlerThread("guardcam-camera");
        thread.start();
        final Handler handler = new Handler(thread.getLooper());
        final ImageReader reader = ImageReader.newInstance(best.getWidth(), best.getHeight(), ImageFormat.JPEG, 3);
        final SurfaceTexture texture = new SurfaceTexture(10);
        texture.setDefaultBufferSize(640, 480);
        final Surface dummy = new Surface(texture);

        final CameraDevice[] deviceRef = new CameraDevice[1];
        final CameraCaptureSession[] sessionRef = new CameraCaptureSession[1];
        final CountDownLatch openLatch = new CountDownLatch(1);
        final CountDownLatch sessionLatch = new CountDownLatch(1);
        final List<byte[]> frames = new ArrayList<byte[]>();
        final CountDownLatch[] latch = new CountDownLatch[] { new CountDownLatch(1) };

        CameraDevice.StateCallback deviceCb = new CameraDevice.StateCallback() {
            public void onOpened(CameraDevice d) { deviceRef[0] = d; openLatch.countDown(); }
            public void onDisconnected(CameraDevice d) { try { d.close(); } catch (Throwable t) { } openLatch.countDown(); }
            public void onError(CameraDevice d, int error) { try { d.close(); } catch (Throwable t) { } openLatch.countDown(); }
        };

        reader.setOnImageAvailableListener(new ImageReader.OnImageAvailableListener() {
            public void onImageAvailable(ImageReader r) {
                try {
                    Image img = r.acquireNextImage();
                    if (img != null) {
                        ByteBuffer buf = img.getPlanes()[0].getBuffer();
                        byte[] b = new byte[buf.remaining()];
                        buf.get(b);
                        frames.add(b);
                        img.close();
                    }
                } catch (Throwable t) {
                } finally {
                    latch[0].countDown();
                }
            }
        }, handler);

        try {
            cm.openCamera(camId, deviceCb, handler);
            if (!openLatch.await(timeoutMs, TimeUnit.MILLISECONDS) || deviceRef[0] == null) {
                throw new Exception("تعذّر فتح الكاميرا");
            }
            final CameraDevice device = deviceRef[0];

            List<Surface> targets = new ArrayList<Surface>();
            targets.add(reader.getSurface());
            targets.add(dummy);
            device.createCaptureSession(targets, new CameraCaptureSession.StateCallback() {
                public void onConfigured(CameraCaptureSession s) { sessionRef[0] = s; sessionLatch.countDown(); }
                public void onConfigureFailed(CameraCaptureSession s) { sessionLatch.countDown(); }
            }, handler);
            if (!sessionLatch.await(timeoutMs, TimeUnit.MILLISECONDS) || sessionRef[0] == null) {
                throw new Exception("تعذّر تجهيز الكاميرا");
            }
            final CameraCaptureSession session = sessionRef[0];

            CaptureRequest.Builder preview = device.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW);
            preview.addTarget(dummy);
            session.setRepeatingRequest(preview.build(), null, handler);
            // ٦٠٠ مللي بدل ثانية كاملة: الكاميرا بتبقى جاهزة، والقفل مايتأخرش
            Thread.sleep(600);

            int maxComp = 0;
            try {
                android.util.Range<Integer> rng = ch.get(CameraCharacteristics.CONTROL_AE_COMPENSATION_RANGE);
                if (rng != null && rng.getUpper() != null) maxComp = Math.max(0, rng.getUpper().intValue());
            } catch (Throwable t) { }
            Boolean flashObj = ch.get(CameraCharacteristics.FLASH_INFO_AVAILABLE);
            boolean hasFlash = flashObj != null && flashObj.booleanValue();

            List<byte[]> shots = new ArrayList<byte[]>();
            int[] lumas = new int[3];
            int taken = 0;
            for (int k = 0; k < 3; k++) {
                // لقطة زيادة بس لو اللي معانا ضلمة — الفتحة العادية تفضل سريعة
                if (k > 0 && (lumas[k - 1] < 0 || lumas[k - 1] >= 95)) break;
                CaptureRequest.Builder still = device.createCaptureRequest(CameraDevice.TEMPLATE_STILL_CAPTURE);
                still.addTarget(reader.getSurface());
                if (k > 0) {
                    // تعريض أعلى + فلاش لو الكاميرا فيها، عشان الوش يبان في الضلمة
                    still.set(CaptureRequest.CONTROL_AE_EXPOSURE_COMPENSATION, Integer.valueOf(Math.min(k * 2, maxComp)));
                    if (hasFlash) {
                        still.set(CaptureRequest.CONTROL_AE_MODE, Integer.valueOf(CameraMetadata.CONTROL_AE_MODE_ON_ALWAYS_FLASH));
                        still.set(CaptureRequest.FLASH_MODE, Integer.valueOf(CameraMetadata.FLASH_MODE_SINGLE));
                    }
                }
                latch[0] = new CountDownLatch(1);
                session.capture(still.build(), null, handler);
                latch[0].await(timeoutMs, TimeUnit.MILLISECONDS);
                if (frames.isEmpty()) break;
                byte[] f = frames.remove(frames.size() - 1);
                shots.add(f);
                lumas[k] = Light.luma(f);
                taken = k + 1;
            }
            if (shots.isEmpty()) throw new Exception("الصورة موصلتش من الكاميرا");
            int pick = Light.bestIndex(java.util.Arrays.copyOf(lumas, taken));
            final byte[] bestShot = shots.get(pick);
            if (bestShot == null || bestShot.length == 0) throw new Exception("الصورة موصلتش من الكاميرا");
            Integer sensor = ch.get(CameraCharacteristics.SENSOR_ORIENTATION);
            int rot = Rotation.degrees(sensor == null ? 0 : sensor.intValue(),
                    Rotation.deviceDegrees(ctx), front);
            return Rotation.fixJpeg(bestShot, rot);
        } finally {
            try { if (sessionRef[0] != null) sessionRef[0].close(); } catch (Throwable t) { }
            try { if (deviceRef[0] != null) deviceRef[0].close(); } catch (Throwable t) { }
            try { reader.close(); } catch (Throwable t) { }
            try { dummy.release(); } catch (Throwable t) { }
            try { texture.release(); } catch (Throwable t) { }
            try { thread.quitSafely(); } catch (Throwable t) { }
        }
    }
}
