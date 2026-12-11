package com.example.cupid.call;

import android.content.Context;
import android.media.AudioManager;
import android.media.Ringtone;
import android.media.RingtoneManager;
import android.media.ToneGenerator;
import android.os.Build;
import android.os.VibrationEffect;
import android.os.Vibrator;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/** Nhạc chuông + rung khi có cuộc gọi đến, tiếng chờ khi đang gọi đi. */
final class Ringer {

    private static final long[] VIBRATE_PATTERN = {0, 800, 1200};

    private final Context context;
    @Nullable
    private Ringtone ringtone;
    @Nullable
    private ToneGenerator ringback;
    private boolean vibrating;

    Ringer(@NonNull Context context) {
        this.context = context.getApplicationContext();
    }

    /** Cuộc gọi đến: nhạc chuông mặc định của máy (theo âm lượng chuông) và rung, trừ khi máy để im lặng. */
    void startRinging() {
        stop();
        ringtone = RingtoneManager.getRingtone(context,
                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE));
        if (ringtone != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                ringtone.setLooping(true);
            }
            ringtone.play();
        }
        AudioManager audio = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
        Vibrator vibrator = (Vibrator) context.getSystemService(Context.VIBRATOR_SERVICE);
        if (vibrator != null && vibrator.hasVibrator()
                && (audio == null || audio.getRingerMode() != AudioManager.RINGER_MODE_SILENT)) {
            vibrator.vibrate(VibrationEffect.createWaveform(VIBRATE_PATTERN, 0));
            vibrating = true;
        }
    }

    /** Đang gọi đi: tiếng "tút... tút..." chờ người kia nghe máy. */
    void startRingback() {
        stop();
        try {
            ringback = new ToneGenerator(AudioManager.STREAM_VOICE_CALL, 70);
            ringback.startTone(ToneGenerator.TONE_SUP_RINGTONE);
        } catch (RuntimeException noAudio) {
            ringback = null; // Máy không tạo được tiếng chờ: vẫn gọi bình thường.
        }
    }

    void stop() {
        if (ringtone != null) {
            ringtone.stop();
            ringtone = null;
        }
        if (ringback != null) {
            ringback.stopTone();
            ringback.release();
            ringback = null;
        }
        if (vibrating) {
            Vibrator vibrator = (Vibrator) context.getSystemService(Context.VIBRATOR_SERVICE);
            if (vibrator != null) {
                vibrator.cancel();
            }
            vibrating = false;
        }
    }
}
