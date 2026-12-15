package com.moffr77.guardcam;

import android.content.Context;
import android.media.MediaRecorder;

import java.io.File;

/** Records the microphone into a small m4a file while someone keeps guessing the password. */
public class AudioRecorder {
    private MediaRecorder recorder;
    private File file;
    private boolean recording;

    public synchronized File start(Context ctx) throws Exception {
        File dir = Store.attemptsDir(ctx);
        file = new File(dir, "audio-" + System.currentTimeMillis() + ".m4a");
        recorder = new MediaRecorder();
        recorder.setAudioSource(MediaRecorder.AudioSource.MIC);
        recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
        recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
        recorder.setAudioChannels(1);
        recorder.setAudioSamplingRate(22050);
        recorder.setAudioEncodingBitRate(32000);
        recorder.setOutputFile(file.getAbsolutePath());
        recorder.prepare();
        recorder.start();
        recording = true;
        return file;
    }

    public synchronized boolean isRecording() { return recording; }

    /** تسجيل مقطع لمدة ثوانٍ محددة وترجّع الملف (أو null لو فشل). */
    public static File recordFor(Context ctx, int seconds) {
        AudioRecorder r = new AudioRecorder();
        try {
            r.start(ctx);
            Thread.sleep(Math.max(1, seconds) * 1000L);
        } catch (Throwable t) {
            r.cancel();
            return null;
        }
        File f = r.stop();
        return f != null && f.exists() && f.length() > 1000 ? f : null;
    }

    public synchronized File stop() {
        if (!recording) return null;
        recording = false;
        try { recorder.stop(); } catch (Throwable t) { }
        try { recorder.reset(); } catch (Throwable t) { }
        try { recorder.release(); } catch (Throwable t) { }
        recorder = null;
        return file;
    }

    public synchronized void cancel() {
        File f = stop();
        try { if (f != null) f.delete(); } catch (Throwable t) { }
    }
}
