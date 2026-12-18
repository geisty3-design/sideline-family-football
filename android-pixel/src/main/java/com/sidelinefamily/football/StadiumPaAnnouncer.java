package com.sidelinefamily.football;

import android.content.Context;
import android.content.SharedPreferences;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;
import android.os.Build;
import android.os.Bundle;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.speech.tts.TextToSpeech;
import java.util.Locale;
import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Pillars 2 & 3 (v3.5.0):
 * - Bluetooth Speaker / Tailgate PA Stadium Announcer Mode (Android native TextToSpeech +
 *   16-bit PCM Stadium Organ "CHARGE!", Crowd Touchdown Roar & 3rd-Down Hype Bell routed via
 *   USAGE_MEDIA to any paired Bluetooth speaker).
 * - Pixel Watch / Wear OS Wrist Haptic Referee Timer (10s Play Clock, 3s Flag Pass Clock,
 *   2:00 Warning & 0:00 Horn wrist buzzes).
 */
public final class StadiumPaAnnouncer {

    public static final int MODE_OFF = 0;
    public static final int MODE_BIG_PLAYS = 1;
    public static final int MODE_FULL_PA = 2;

    private static final String PREFS_NAME = "sideline_pa_and_watch_v1";
    private static final String KEY_PA_MODE = "pa_mode";
    private static final String KEY_WATCH_HAPTICS = "watch_ref_haptics";
    private static final int SAMPLE_RATE = 22050;

    private final Context appContext;
    private final SharedPreferences prefs;
    private final ExecutorService stingerPool = Executors.newSingleThreadExecutor();

    private TextToSpeech tts;
    private volatile boolean ttsReady = false;
    private String lastWristAlertKey = "";

    public StadiumPaAnnouncer(Context context) {
        this.appContext = context.getApplicationContext();
        this.prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        initTtsIfNeeded();
    }

    private void initTtsIfNeeded() {
        try {
            if (tts != null) return;
            tts = new TextToSpeech(appContext, new TextToSpeech.OnInitListener() {
                @Override
                public void onInit(int status) {
                    if (status == TextToSpeech.SUCCESS && tts != null) {
                        try {
                            tts.setLanguage(Locale.US);
                            tts.setPitch(0.95f);
                            tts.setSpeechRate(1.04f);
                            if (Build.VERSION.SDK_INT >= 21) {
                                tts.setAudioAttributes(new AudioAttributes.Builder()
                                        .setUsage(AudioAttributes.USAGE_MEDIA)
                                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                                        .build());
                            }
                            ttsReady = true;
                        } catch (Throwable ignored) {
                        }
                    }
                }
            });
        } catch (Throwable ignored) {
        }
    }

    public int getPaMode() {
        return prefs.getInt(KEY_PA_MODE, MODE_OFF);
    }

    public void setPaMode(int mode) {
        int clamped = Math.max(MODE_OFF, Math.min(MODE_FULL_PA, mode));
        prefs.edit().putInt(KEY_PA_MODE, clamped).apply();
        if (clamped != MODE_OFF) {
            initTtsIfNeeded();
        }
    }

    public String getPaModeLabel() {
        int m = getPaMode();
        if (m == MODE_FULL_PA) return "📢 PA: Full";
        if (m == MODE_BIG_PLAYS) return "📢 PA: TDs";
        return "📢 PA";
    }

    public boolean isWatchHapticsEnabled() {
        return prefs.getBoolean(KEY_WATCH_HAPTICS, true);
    }

    public void setWatchHapticsEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_WATCH_HAPTICS, enabled).apply();
    }

    public void speakDirect(final String announcement) {
        if (announcement == null || announcement.trim().isEmpty()) return;
        initTtsIfNeeded();
        stingerPool.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    if (!ttsReady || tts == null) return;
                    Bundle params = new Bundle();
                    tts.speak(
                            announcement,
                            TextToSpeech.QUEUE_FLUSH,
                            params,
                            "pa_" + System.currentTimeMillis());
                } catch (Throwable ignored) {
                }
            }
        });
    }

    public void announcePlayEvent(
            GameState g,
            String side,
            int points,
            String playLabel,
            String playerTag,
            boolean isTd) {
        int mode = getPaMode();
        if (mode == MODE_OFF || g == null) return;

        String lower = playLabel == null ? "" : playLabel.toLowerCase(Locale.US);
        boolean isBigPlay = isTd
                || points > 0
                || lower.contains("interception")
                || lower.contains("turnover")
                || lower.contains("fumble")
                || lower.contains("sack");
        if (mode == MODE_BIG_PLAYS && !isBigPlay) return;

        String teamName = "away".equals(side) ? g.awayName : g.homeName;
        String cleanPlayer = cleanPlayerForSpeech(playerTag);

        StringBuilder speech = new StringBuilder();
        if (isTd) {
            playCrowdTouchdownRoar();
            speech.append("Touchdown, ").append(teamName).append("! ");
            if (!cleanPlayer.isEmpty()) {
                speech.append(cleanPlayer).append("! ");
            }
            speech.append(formatScoreCallout(g));
        } else if (points == 3 || points == 4 || lower.contains("field goal")) {
            speech.append("Field goal is GOOD for ").append(teamName).append("! ")
                    .append(formatScoreCallout(g));
        } else if (lower.contains("safety")) {
            playCrowdTouchdownRoar();
            speech.append("Safety on the play! Two points for ").append(teamName).append("! ")
                    .append(formatScoreCallout(g));
        } else if (points == 1 || points == 2) {
            speech.append("Conversion is good! ").append(formatScoreCallout(g));
        } else if (lower.contains("interception") || lower.contains("turnover")) {
            speech.append("Turnover on the field! ").append(teamName).append(" takes over, first down!");
        } else if (mode == MODE_FULL_PA) {
            speech.append(teamName).append(", ").append(playLabel);
            if (!cleanPlayer.isEmpty()) {
                speech.append(", ").append(cleanPlayer);
            }
            speech.append(". ").append(formatSituationSpeech(g));
        }

        final String finalSpeech = speech.toString().trim();
        if (!finalSpeech.isEmpty()) {
            final long delayMs = isTd ? 650L : 120L;
            stingerPool.execute(new Runnable() {
                @Override
                public void run() {
                    try {
                        Thread.sleep(delayMs);
                    } catch (InterruptedException ignored) {
                    }
                    speakDirect(finalSpeech);
                }
            });
        }
    }

    public void announceCurrentSituationNow(GameState g) {
        if (g == null) return;
        String msg = "Welcome to " + g.title + "! "
                + formatScoreCallout(g) + " "
                + g.getPeriodFullLabel() + ", "
                + formatSituationSpeech(g);
        speakDirect(msg);
    }

    public void announceMilestone(GameState g, String milestoneText) {
        if (getPaMode() == MODE_OFF || g == null) return;
        speakDirect(milestoneText + " " + formatScoreCallout(g));
    }

    private static String cleanPlayerForSpeech(String raw) {
        if (raw == null || raw.trim().isEmpty()) return "";
        return raw.trim().replace("#", "Number ");
    }

    private static String formatScoreCallout(GameState g) {
        if (g.awayScore == g.homeScore) {
            return "We are tied at " + g.awayScore + " apiece!";
        }
        String leader = g.awayScore > g.homeScore ? g.awayName : g.homeName;
        int hi = Math.max(g.awayScore, g.homeScore);
        int lo = Math.min(g.awayScore, g.homeScore);
        return leader + " leads, " + hi + " to " + lo + "!";
    }

    private static String formatSituationSpeech(GameState g) {
        String offTeam = "away".equals(g.possession) ? g.awayName : g.homeName;
        String ord = g.down == 1 ? "First" : g.down == 2 ? "Second" : g.down == 3 ? "Third" : "Fourth";
        return ord + " down and " + g.yardsToGo + " for " + offTeam + ".";
    }

    // --- Bluetooth Tailgate Stadium Soundboard Stingers (16-bit PCM USAGE_MEDIA) ---
    public void playStadiumOrganCharge() {
        stingerPool.execute(new Runnable() {
            @Override
            public void run() {
                // Classic 6-note ballpark/stadium organ fanfare: G4, C5, E5, G5 (dotted), E5, G5 (long)!
                double[] freqs = {392.00, 523.25, 659.25, 783.99, 659.25, 783.99};
                double[] durs = {0.13, 0.13, 0.13, 0.24, 0.12, 0.44};
                int totalSamples = 0;
                for (double d : durs) totalSamples += (int) (SAMPLE_RATE * d);
                short[] pcm = new short[totalSamples];
                int pos = 0;
                for (int n = 0; n < freqs.length; n++) {
                    int len = (int) (SAMPLE_RATE * durs[n]);
                    double f = freqs[n];
                    for (int i = 0; i < len && (pos + i) < pcm.length; i++) {
                        double t = (double) i / SAMPLE_RATE;
                        double env = Math.min(1.0, i / 140.0)
                                * (i > len - 220 ? Math.max(0.0, (len - i) / 220.0) : 1.0);
                        // Hammond stadium organ drawbar harmonics (fundamental + octave + 5th + 2nd oct)
                        double organ = 0.50 * Math.sin(2.0 * Math.PI * f * t)
                                + 0.26 * Math.sin(2.0 * Math.PI * (f * 2.0) * t)
                                + 0.14 * Math.sin(2.0 * Math.PI * (f * 1.498) * t)
                                + 0.10 * Math.sin(2.0 * Math.PI * (f * 4.0) * t);
                        pcm[pos + i] = (short) (organ * env * 0.34 * Short.MAX_VALUE);
                    }
                    pos += len;
                }
                playMediaPcmBlocking(pcm);
            }
        });
    }

    public void playCrowdTouchdownRoar() {
        stingerPool.execute(new Runnable() {
            @Override
            public void run() {
                int len = (int) (SAMPLE_RATE * 1.05);
                short[] pcm = new short[len];
                Random rng = new Random(1804L);
                double lp1 = 0.0;
                double lp2 = 0.0;
                for (int i = 0; i < len; i++) {
                    double t = (double) i / SAMPLE_RATE;
                    double attack = Math.min(1.0, t / 0.14);
                    double decay = Math.max(0.0, 1.0 - Math.max(0.0, (t - 0.35) / 0.72));
                    double env = attack * decay;

                    // Filtered pink-band stadium crowd roar + triumphant C-major brass swell
                    double white = rng.nextDouble() * 2.0 - 1.0;
                    lp1 = 0.86 * lp1 + 0.14 * white;
                    lp2 = 0.94 * lp2 + 0.06 * white;
                    double crowd = (lp1 - lp2) * 2.2;
                    double brass = 0.30 * Math.sin(2.0 * Math.PI * 261.63 * t)
                            + 0.24 * Math.sin(2.0 * Math.PI * 329.63 * t)
                            + 0.24 * Math.sin(2.0 * Math.PI * 392.00 * t)
                            + 0.22 * Math.sin(2.0 * Math.PI * 523.25 * t);
                    double mix = Math.max(-0.95, Math.min(0.95, (0.58 * crowd + 0.42 * brass) * env * 0.38));
                    pcm[i] = (short) (mix * Short.MAX_VALUE);
                }
                playMediaPcmBlocking(pcm);
            }
        });
    }

    public void playThirdDownBell() {
        stingerPool.execute(new Runnable() {
            @Override
            public void run() {
                int len = (int) (SAMPLE_RATE * 0.92);
                short[] pcm = new short[len];
                for (int i = 0; i < len; i++) {
                    double t = (double) i / SAMPLE_RATE;
                    double env1 = Math.exp(-3.2 * t);
                    double env2 = Math.exp(-5.8 * t);
                    // Metallic stadium bell inharmonic partials (E3 + E4 + B4 + G5#)
                    double bell = 0.42 * Math.sin(2.0 * Math.PI * 164.81 * t) * env1
                            + 0.30 * Math.sin(2.0 * Math.PI * 329.63 * t) * env1
                            + 0.18 * Math.sin(2.0 * Math.PI * 493.88 * t) * env2
                            + 0.14 * Math.sin(2.0 * Math.PI * 830.61 * t) * env2;
                    pcm[i] = (short) (bell * 0.38 * Short.MAX_VALUE);
                }
                playMediaPcmBlocking(pcm);
            }
        });
    }

    private static void playMediaPcmBlocking(short[] pcm) {
        AudioTrack track = null;
        try {
            track = new AudioTrack.Builder()
                    .setAudioAttributes(new AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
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
            Thread.sleep(Math.max(150L, (pcm.length * 1000L) / SAMPLE_RATE + 50L));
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

    // --- Pillar 3: Pixel Watch / Wear OS Haptic Referee Timer Hooks ---
    @SuppressWarnings("deprecation")
    public void checkPlayClockWristHaptics(
            GameState g, int playClockTenths, boolean showTenths, String playClockLabel) {
        if (!isWatchHapticsEnabled() || g == null) return;

        // 1) 10.0s Play Clock Warning (for 25s/40s clocks)
        if (!showTenths && playClockTenths == 100) {
            String key = "pc10_" + g.period + "_" + g.clockSeconds;
            if (!key.equals(lastWristAlertKey)) {
                lastWristAlertKey = key;
                buzzPhoneAndWatch(
                        g,
                        new long[] {0, 85, 65, 85},
                        "⌚ 10s Play Clock Warning",
                        g.formatDownAndDistance());
            }
        }
        // 2) 3.0s Flag 7-Second Pass / 5-Mississippi Rush Warning
        if (playClockTenths == 30 && showTenths) {
            String key = "pc3_" + g.period + "_" + g.clockSeconds;
            if (!key.equals(lastWristAlertKey)) {
                lastWristAlertKey = key;
                buzzPhoneAndWatch(
                        g,
                        new long[] {0, 55, 45, 55, 45, 55},
                        "⌚ 3.0s " + playClockLabel + " Clock!",
                        "Release pass / rush incoming • " + g.formatDownAndDistance());
            }
        }
    }

    @SuppressWarnings("deprecation")
    public void triggerWristMilestoneBuzz(GameState g, String title, String detail) {
        if (!isWatchHapticsEnabled()) return;
        buzzPhoneAndWatch(g, new long[] {0, 220, 90, 220}, title, detail);
    }

    @SuppressWarnings("deprecation")
    private void buzzPhoneAndWatch(GameState g, long[] pattern, String title, String detail) {
        try {
            Vibrator vib = (Vibrator) appContext.getSystemService(Context.VIBRATOR_SERVICE);
            if (vib != null && vib.hasVibrator()) {
                if (Build.VERSION.SDK_INT >= 26) {
                    vib.vibrate(VibrationEffect.createWaveform(pattern, -1));
                } else {
                    vib.vibrate(120);
                }
            }
        } catch (Throwable ignored) {
        }
        LockScreenScorebugReceiver.publishWristTimerHapticAlert(appContext, g, title, detail);
    }

    public void shutdown() {
        try {
            if (tts != null) {
                tts.stop();
                tts.shutdown();
                tts = null;
            }
        } catch (Throwable ignored) {
        }
    }
}
