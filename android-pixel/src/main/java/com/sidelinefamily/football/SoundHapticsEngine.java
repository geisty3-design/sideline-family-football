package com.sidelinefamily.football;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;
import android.os.Build;
import android.os.VibrationEffect;
import android.os.Vibrator;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Native PCM AudioTrack sound synthesizer (Referee Whistle, Double Penalty Whistle,
 * Touchdown Fanfare, Period Horn) + Google Pixel VibrationEffect haptics.
 */
public final class SoundHapticsEngine {

    private static final int SAMPLE_RATE = 22050;
    private final Context appContext;
    private final ExecutorService audioPool = Executors.newSingleThreadExecutor();
    private boolean enabled = true;

    public SoundHapticsEngine(Context context) {
        this.appContext = context.getApplicationContext();
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public void triggerTick() {
        if (!enabled) return;
        vibrateOneShot(18, 90);
    }

    public void playEvent(final String type) {
        if (!enabled) return;
        if ("td".equals(type)) {
            vibrateWaveform(new long[] {0, 35, 45, 75}, new int[] {0, 180, 0, 255});
        } else if ("flag".equals(type)) {
            vibrateWaveform(new long[] {0, 28, 35, 32}, new int[] {0, 210, 0, 220});
        } else if ("horn".equals(type)) {
            vibrateOneShot(95, 230);
        } else {
            vibrateOneShot(24, 150);
        }

        audioPool.execute(new Runnable() {
            @Override
            public void run() {
                synthesizeAndPlay(type);
            }
        });
    }

    @SuppressWarnings("deprecation")
    private void vibrateOneShot(long ms, int amplitude) {
        try {
            Vibrator vib = (Vibrator) appContext.getSystemService(Context.VIBRATOR_SERVICE);
            if (vib == null || !vib.hasVibrator()) return;
            if (Build.VERSION.SDK_INT >= 26) {
                vib.vibrate(VibrationEffect.createOneShot(ms, amplitude));
            } else {
                vib.vibrate(ms);
            }
        } catch (Throwable ignored) {
        }
    }

    @SuppressWarnings("deprecation")
    private void vibrateWaveform(long[] timings, int[] amplitudes) {
        try {
            Vibrator vib = (Vibrator) appContext.getSystemService(Context.VIBRATOR_SERVICE);
            if (vib == null || !vib.hasVibrator()) return;
            if (Build.VERSION.SDK_INT >= 26) {
                vib.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1));
            } else {
                vib.vibrate(50);
            }
        } catch (Throwable ignored) {
        }
    }

    private void synthesizeAndPlay(String type) {
        try {
            short[] pcm;
            if ("td".equals(type)) {
                double[] notes = {261.63, 329.63, 392.00, 523.25};
                int noteSamples = (int) (SAMPLE_RATE * 0.11);
                int tailSamples = (int) (SAMPLE_RATE * 0.24);
                pcm = new short[noteSamples * 3 + tailSamples];
                int offset = 0;
                for (int n = 0; n < notes.length; n++) {
                    int len = (n == notes.length - 1) ? tailSamples : noteSamples;
                    fillTone(pcm, offset, len, notes[n], 0.24, true);
                    offset += len;
                }
            } else if ("flag".equals(type)) {
                int burst = (int) (SAMPLE_RATE * 0.13);
                int gap = (int) (SAMPLE_RATE * 0.05);
                pcm = new short[burst * 2 + gap];
                fillWhistle(pcm, 0, burst, 2860.0);
                fillWhistle(pcm, burst + gap, burst, 2820.0);
            } else if ("horn".equals(type)) {
                int len = (int) (SAMPLE_RATE * 0.48);
                pcm = new short[len];
                for (int i = 0; i < len; i++) {
                    double t = (double) i / SAMPLE_RATE;
                    double env = Math.max(0.0, 1.0 - (t / 0.48));
                    // Rich stadium horn harmonics
                    double wave = 0.55 * Math.sin(2.0 * Math.PI * 146.8 * t)
                            + 0.30 * Math.sin(2.0 * Math.PI * 293.6 * t)
                            + 0.15 * Math.sin(2.0 * Math.PI * 220.0 * t);
                    pcm[i] = (short) (wave * env * 0.32 * Short.MAX_VALUE);
                }
            } else {
                int len = (int) (SAMPLE_RATE * 0.17);
                pcm = new short[len];
                fillWhistle(pcm, 0, len, 2740.0);
            }

            AudioTrack track = new AudioTrack.Builder()
                    .setAudioAttributes(new AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build())
                    .setAudioFormat(new AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build())
                    .setBufferSizeInBytes(pcm.length * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build();

            track.write(pcm, 0, pcm.length);
            track.play();
            Thread.sleep(Math.max(180L, (pcm.length * 1000L) / SAMPLE_RATE + 60L));
            track.stop();
            track.release();
        } catch (Throwable ignored) {
        }
    }

    private static void fillWhistle(short[] buf, int start, int len, double baseFreq) {
        for (int i = 0; i < len && (start + i) < buf.length; i++) {
            double t = (double) i / SAMPLE_RATE;
            double pea = 1.0 + 0.18 * Math.sin(2.0 * Math.PI * 46.0 * t);
            double env = Math.min(1.0, i / 140.0) * Math.max(0.0, 1.0 - ((double) i / len) * 0.55);
            double s = Math.sin(2.0 * Math.PI * baseFreq * t) * pea * env * 0.22;
            buf[start + i] = (short) (s * Short.MAX_VALUE);
        }
    }

    private static void fillTone(
            short[] buf, int start, int len, double freq, double amp, boolean triangle) {
        for (int i = 0; i < len && (start + i) < buf.length; i++) {
            double t = (double) i / SAMPLE_RATE;
            double env = Math.min(1.0, i / 120.0) * Math.max(0.05, 1.0 - ((double) i / len) * 0.7);
            double phase = (t * freq) % 1.0;
            double wave = triangle
                    ? (4.0 * Math.abs(phase - 0.5) - 1.0)
                    : Math.sin(2.0 * Math.PI * freq * t);
            buf[start + i] = (short) (wave * env * amp * Short.MAX_VALUE);
        }
    }
}
