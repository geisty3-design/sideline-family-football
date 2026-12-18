package com.sidelinefamily.football.watch;

import android.content.Context;
import android.content.SharedPreferences;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;
import android.os.Build;
import android.os.VibrationEffect;
import android.os.Vibrator;

/**
 * Eyes-free Referee Haptic & Built-in Speaker Whistle Engine tuned for the
 * Google Pixel Watch 4 Linear Resonant Actuator (LRA) and watch speaker.
 */
public final class WatchSoundAndHaptics {

    private static final String PREFS = "sideline_watch4_haptics_v1";
    private static final String KEY_SPEAKER = "watch_speaker_whistle_on";
    private static final String KEY_HAPTICS = "watch_haptics_on";

    private final Context context;
    private final SharedPreferences prefs;
    private final Vibrator vibrator;

    public WatchSoundAndHaptics(Context context) {
        this.context = context.getApplicationContext();
        this.prefs = this.context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        this.vibrator = (Vibrator) this.context.getSystemService(Context.VIBRATOR_SERVICE);
    }

    public boolean isSpeakerEnabled() {
        return prefs.getBoolean(KEY_SPEAKER, true);
    }

    public void setSpeakerEnabled(boolean on) {
        prefs.edit().putBoolean(KEY_SPEAKER, on).apply();
    }

    public boolean isHapticsEnabled() {
        return prefs.getBoolean(KEY_HAPTICS, true);
    }

    public void setHapticsEnabled(boolean on) {
        prefs.edit().putBoolean(KEY_HAPTICS, on).apply();
    }

    public void crownTick() {
        if (!isHapticsEnabled() || vibrator == null) return;
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                vibrator.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK));
            } else {
                vibrator.vibrate(VibrationEffect.createOneShot(14L, 110));
            }
        } catch (Throwable ignored) {
        }
    }

    public void buttonClick() {
        if (!isHapticsEnabled() || vibrator == null) return;
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                vibrator.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK));
            } else {
                vibrator.vibrate(VibrationEffect.createOneShot(22L, 150));
            }
        } catch (Throwable ignored) {
        }
    }

    public void countdownSecondPulse(int secondsLeft) {
        if (isHapticsEnabled() && vibrator != null) {
            try {
                if (secondsLeft == 10) {
                    vibrator.vibrate(VibrationEffect.createWaveform(
                            new long[] {0L, 48L, 50L, 48L}, -1));
                } else {
                    vibrator.vibrate(VibrationEffect.createOneShot(58L, 220));
                }
            } catch (Throwable ignored) {
            }
        }
        if (isSpeakerEnabled() && secondsLeft <= 3 && secondsLeft >= 1) {
            playToneAsync(980.0, 65, false);
        }
    }

    public void twoMinuteWarningAlert() {
        if (isHapticsEnabled() && vibrator != null) {
            try {
                vibrator.vibrate(VibrationEffect.createWaveform(
                        new long[] {0L, 95L, 65L, 95L, 65L, 140L}, -1));
            } catch (Throwable ignored) {
            }
        }
        if (isSpeakerEnabled()) {
            playToneAsync(2750.0, 210, true);
        }
    }

    public void refereeWhistle() {
        if (isHapticsEnabled() && vibrator != null) {
            try {
                vibrator.vibrate(VibrationEffect.createWaveform(
                        new long[] {0L, 75L, 45L, 115L}, -1));
            } catch (Throwable ignored) {
            }
        }
        if (isSpeakerEnabled()) {
            playToneAsync(2820.0, 190, true);
        }
    }

    public void expiredHorn() {
        if (isHapticsEnabled() && vibrator != null) {
            try {
                vibrator.vibrate(VibrationEffect.createWaveform(
                        new long[] {0L, 165L, 70L, 165L, 70L, 260L}, -1));
            } catch (Throwable ignored) {
            }
        }
        if (isSpeakerEnabled()) {
            playToneAsync(230.0, 420, false);
        }
    }

    public void touchdownCelebration() {
        if (isHapticsEnabled() && vibrator != null) {
            try {
                vibrator.vibrate(VibrationEffect.createWaveform(
                        new long[] {0L, 85L, 55L, 85L, 55L, 210L}, -1));
            } catch (Throwable ignored) {
            }
        }
        if (isSpeakerEnabled()) {
            new Thread(new Runnable() {
                @Override
                public void run() {
                    playToneSync(523.25, 100, false);
                    playToneSync(659.25, 100, false);
                    playToneSync(783.99, 210, false);
                }
            }, "watch4-td-chime").start();
        }
    }

    private static void playToneAsync(final double freqHz, final int durationMs, final boolean peaTrill) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                playToneSync(freqHz, durationMs, peaTrill);
            }
        }, "watch4-tone").start();
    }

    private static void playToneSync(double freqHz, int durationMs, boolean peaTrill) {
        AudioTrack track = null;
        try {
            int sampleRate = 22050;
            int numSamples = Math.max(256, (sampleRate * durationMs) / 1000);
            short[] pcm = new short[numSamples];
            for (int i = 0; i < numSamples; i++) {
                double t = i / (double) sampleRate;
                double mod = peaTrill ? (0.68 + 0.32 * Math.sin(2.0 * Math.PI * 38.0 * t)) : 1.0;
                double env = 1.0;
                if (i < 220) env = i / 220.0;
                else if (i > numSamples - 320) env = Math.max(0.0, (numSamples - i) / 320.0);
                double wave = Math.sin(2.0 * Math.PI * freqHz * t);
                pcm[i] = (short) Math.round(wave * mod * env * 15500.0);
            }

            int byteLen = numSamples * 2;
            track = new AudioTrack(
                    new AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build(),
                    new AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build(),
                    byteLen,
                    AudioTrack.MODE_STATIC,
                    android.media.AudioManager.AUDIO_SESSION_ID_GENERATE);
            track.write(pcm, 0, numSamples);
            track.play();
            Thread.sleep(durationMs + 40L);
        } catch (Throwable ignored) {
        } finally {
            if (track != null) {
                try {
                    track.stop();
                } catch (Throwable ignored) {
                }
                try {
                    track.release();
                } catch (Throwable ignored) {
                }
            }
        }
    }
}
