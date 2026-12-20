package com.sidelinefamily.football;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.AudioTrack;
import android.media.MediaPlayer;
import android.media.MediaRecorder;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.util.Base64;
import android.view.MotionEvent;
import android.view.View;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Wave 6 Flagship Pro-Sports Suite (v4.1.0 — Native Android 18 Pixel):
 * 1. Landscape / Tailgate Jumbotron Fireworks Canvas & Arena Display Helpers
 * 2. Youth Athlete Combine & 40-Yd Reaction Stopwatch Lab + Visual Gradient Gauge Views
 * 3. Sideline Push-to-Talk "Coach Headset" Walkie-Talkie 8kHz WAV Recorder & Chirp Player
 * 4. Interactive Visual Offensive & Defensive Depth Chart / Formation Turf Board + 1200x900 PNG
 * 5. Full Season Backup Vault (.sideline.json Export & Restore across SQLite + Preferences)
 */
public final class Wave6ProSuite {

    private static final String PREFS_WAVE6 = "sideline_wave6_suite_v1";
    private static final String KEY_COMBINE_JSON = "combine_records_json";
    private static final String KEY_FORMATIONS_JSON = "formations_board_json";

    private static final Typeface COND_BOLD = Typeface.create("sans-serif-condensed", Typeface.BOLD);
    private static final Typeface SANS_BOLD = Typeface.create("sans-serif", Typeface.BOLD);

    private Wave6ProSuite() {}

    // =========================================================================
    // PILLAR 1: JUMBOTRON ARENA TOUCHDOWN FIREWORKS PARTICLE VIEW
    // =========================================================================
    public static final class JumbotronFireworksView extends View {
        private static final class Spark {
            float x, y, vx, vy, alpha, radius;
            int color;
        }

        private final List<Spark> sparks = new ArrayList<>();
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Random rng = new Random();
        private boolean animating = false;

        private final Runnable frameTick = new Runnable() {
            @Override
            public void run() {
                if (!animating) return;
                int alive = 0;
                float d = UiTheme.dp(getContext(), 1f);
                for (Spark s : sparks) {
                    if (s.alpha <= 0.02f) continue;
                    alive++;
                    s.x += s.vx;
                    s.y += s.vy;
                    s.vy += 0.14f * d;
                    s.vx *= 0.985f;
                    s.alpha *= 0.962f;
                }
                invalidate();
                if (alive > 0) {
                    postDelayed(this, 16L);
                } else {
                    animating = false;
                    sparks.clear();
                    invalidate();
                }
            }
        };

        public JumbotronFireworksView(Context context) {
            super(context);
        }

        public void triggerBurst(int teamColorA, int teamColorB) {
            int w = Math.max(400, getWidth());
            int h = Math.max(300, getHeight());
            float d = UiTheme.dp(getContext(), 1f);
            int[] palette = {
                0xFF000000 | (teamColorA & 0x00FFFFFF),
                0xFF000000 | (teamColorB & 0x00FFFFFF),
                0xFFFCC934,
                0xFFFFFFFF
            };
            sparks.clear();
            for (int b = 0; b < 4; b++) {
                float cx = w * (0.18f + b * 0.21f);
                float cy = h * (0.20f + (b % 2) * 0.15f);
                int col = palette[b % palette.length];
                for (int i = 0; i < 34; i++) {
                    double ang = (Math.PI * 2.0 * i) / 34.0 + (rng.nextDouble() * 0.2);
                    float spd = (2.6f + rng.nextFloat() * 5.6f) * d;
                    Spark sp = new Spark();
                    sp.x = cx;
                    sp.y = cy;
                    sp.vx = (float) Math.cos(ang) * spd;
                    sp.vy = (float) Math.sin(ang) * spd - 1.1f * d;
                    sp.alpha = 1f;
                    sp.radius = (2.2f + rng.nextFloat() * 2.6f) * d;
                    sp.color = col;
                    sparks.add(sp);
                }
            }
            removeCallbacks(frameTick);
            animating = true;
            post(frameTick);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            if (!animating || sparks.isEmpty()) return;
            for (Spark s : sparks) {
                if (s.alpha <= 0.02f) continue;
                int a = Math.max(0, Math.min(255, Math.round(s.alpha * 255f)));
                paint.setColor((a << 24) | (s.color & 0x00FFFFFF));
                canvas.drawCircle(s.x, s.y, s.radius, paint);
            }
        }
    }

    // =========================================================================
    // PILLAR 2: YOUTH ATHLETE COMBINE & SPEED/AGILITY LAB
    // =========================================================================
    public static final class CombineRecord {
        public float fortyYdSec;
        public float shuttleSec;
        public int broadJumpIn;
        public int throwDistYd;
        public int reactionMs;

        public CombineRecord(float fortyYdSec, float shuttleSec, int broadJumpIn, int throwDistYd, int reactionMs) {
            this.fortyYdSec = fortyYdSec;
            this.shuttleSec = shuttleSec;
            this.broadJumpIn = broadJumpIn;
            this.throwDistYd = throwDistYd;
            this.reactionMs = reactionMs;
        }

        public int speedRating() {
            if (fortyYdSec <= 0f) return 0;
            return Math.max(65, Math.min(99, Math.round(99f - (fortyYdSec - 4.35f) * 11.5f)));
        }

        public int agilityRating() {
            if (shuttleSec <= 0f) return 0;
            return Math.max(65, Math.min(99, Math.round(99f - (shuttleSec - 4.10f) * 11f)));
        }

        public int powerRating() {
            if (broadJumpIn <= 0) return 0;
            return Math.max(65, Math.min(99, Math.round(62f + (broadJumpIn - 48f) * 0.52f)));
        }

        public int armRating() {
            if (throwDistYd <= 0) return 0;
            return Math.max(65, Math.min(99, Math.round(60f + throwDistYd * 0.72f)));
        }

        public int overallRating() {
            int sum = 0;
            int cnt = 0;
            int[] vals = {speedRating(), agilityRating(), powerRating(), armRating()};
            for (int v : vals) {
                if (v > 0) {
                    sum += v;
                    cnt++;
                }
            }
            return cnt > 0 ? Math.round(sum / (float) cnt) : 0;
        }

        public JSONObject toJson() {
            JSONObject o = new JSONObject();
            try {
                o.put("fortyYdSec", fortyYdSec);
                o.put("shuttleSec", shuttleSec);
                o.put("broadJumpIn", broadJumpIn);
                o.put("throwDistYd", throwDistYd);
                o.put("reactionMs", reactionMs);
            } catch (Exception ignored) {
            }
            return o;
        }

        public static CombineRecord fromJson(JSONObject o) {
            if (o == null) return new CombineRecord(0f, 0f, 0, 0, 0);
            return new CombineRecord(
                    (float) o.optDouble("fortyYdSec", 0.0),
                    (float) o.optDouble("shuttleSec", 0.0),
                    o.optInt("broadJumpIn", 0),
                    o.optInt("throwDistYd", 0),
                    o.optInt("reactionMs", 0));
        }
    }

    public static CombineRecord loadCombineRecord(Context ctx, String athleteKey) {
        if (ctx == null || athleteKey == null) return new CombineRecord(0f, 0f, 0, 0, 0);
        try {
            String raw = ctx.getSharedPreferences(PREFS_WAVE6, Context.MODE_PRIVATE)
                    .getString(KEY_COMBINE_JSON, "");
            if (raw != null && !raw.isEmpty()) {
                JSONObject root = new JSONObject(raw);
                if (root.has(athleteKey)) {
                    return CombineRecord.fromJson(root.optJSONObject(athleteKey));
                }
            }
        } catch (Exception ignored) {
        }
        return new CombineRecord(0f, 0f, 0, 0, 0);
    }

    public static void saveCombineRecord(Context ctx, String athleteKey, CombineRecord rec) {
        if (ctx == null || athleteKey == null || rec == null) return;
        try {
            SharedPreferences sp = ctx.getSharedPreferences(PREFS_WAVE6, Context.MODE_PRIVATE);
            String raw = sp.getString(KEY_COMBINE_JSON, "");
            JSONObject root = (raw == null || raw.isEmpty()) ? new JSONObject() : new JSONObject(raw);
            root.put(athleteKey, rec.toJson());
            sp.edit().putString(KEY_COMBINE_JSON, root.toString()).apply();
        } catch (Exception ignored) {
        }
    }

    public static int countCombineRecords(Context ctx) {
        if (ctx == null) return 0;
        try {
            String raw = ctx.getSharedPreferences(PREFS_WAVE6, Context.MODE_PRIVATE)
                    .getString(KEY_COMBINE_JSON, "");
            if (raw != null && !raw.isEmpty()) {
                return new JSONObject(raw).length();
            }
        } catch (Exception ignored) {
        }
        return 0;
    }

    public static final class CombineGaugeBarView extends View {
        private final String label;
        private final int rating;
        private final String metricValue;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF trackRect = new RectF();
        private final RectF fillRect = new RectF();

        public CombineGaugeBarView(Context ctx, String label, int rating, String metricValue) {
            super(ctx);
            this.label = label;
            this.rating = Math.max(0, Math.min(99, rating));
            this.metricValue = metricValue;
        }

        @Override
        protected void onDraw(Canvas c) {
            super.onDraw(c);
            int w = getWidth();
            int h = getHeight();
            if (w <= 4 || h <= 4) return;
            float dp = UiTheme.dp(getContext(), 1f);

            paint.setColor(0x280D1722);
            trackRect.set(0f, 0f, w, h);
            c.drawRoundRect(trackRect, 14f * dp, 14f * dp, paint);

            paint.setTypeface(SANS_BOLD);
            paint.setTextSize(11.5f * dp);
            paint.setColor(0xFFE2ECF5);
            paint.setTextAlign(Paint.Align.LEFT);
            c.drawText(label, 12f * dp, 19f * dp, paint);

            paint.setColor(rating > 0 ? 0xFFFCC934 : 0x88FFFFFF);
            paint.setTextAlign(Paint.Align.RIGHT);
            c.drawText(
                    rating > 0 ? (rating + " OVR  •  " + metricValue) : "Not Recorded",
                    w - 12f * dp,
                    19f * dp,
                    paint);

            float barTop = h - 15f * dp;
            float barBot = h - 8f * dp;
            float barLeft = 12f * dp;
            float barRight = w - 12f * dp;
            paint.setColor(0x26FFFFFF);
            trackRect.set(barLeft, barTop, barRight, barBot);
            c.drawRoundRect(trackRect, 99f, 99f, paint);

            if (rating > 0) {
                float fillW = Math.max(10f * dp, (barRight - barLeft) * (rating / 99f));
                paint.setShader(new LinearGradient(
                        barLeft, barTop, barLeft + fillW, barBot,
                        new int[] {0xFF38BDF8, 0xFFFCC934},
                        null,
                        Shader.TileMode.CLAMP));
                fillRect.set(barLeft, barTop, barLeft + fillW, barBot);
                c.drawRoundRect(fillRect, 99f, 99f, paint);
                paint.setShader(null);
            }
        }
    }

    // =========================================================================
    // PILLAR 3: SIDELINE PUSH-TO-TALK "COACH HEADSET" WALKIE-TALKIE AUDIO
    // =========================================================================
    public interface PttRecordCallback {
        void onRecorded(String wavBase64);
        void onError(String message);
    }

    public static void playWalkieTalkieChirp() {
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    int sr = 16000;
                    int samples = (int) (sr * 0.11f);
                    short[] pcm = new short[samples];
                    for (int i = 0; i < samples; i++) {
                        double freq = (i < samples / 2) ? 1560.0 : 1980.0;
                        double env = 1.0 - ((i % (samples / 2)) / (double) (samples / 2));
                        pcm[i] = (short) (Math.sin(2.0 * Math.PI * freq * i / sr) * 7500 * env);
                    }
                    AudioTrack track = new AudioTrack.Builder()
                            .setAudioAttributes(new AudioAttributes.Builder()
                                    .setUsage(AudioAttributes.USAGE_MEDIA)
                                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                                    .build())
                            .setAudioFormat(new AudioFormat.Builder()
                                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                                    .setSampleRate(sr)
                                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                                    .build())
                            .setBufferSizeInBytes(pcm.length * 2)
                            .setTransferMode(AudioTrack.MODE_STATIC)
                            .build();
                    track.write(pcm, 0, pcm.length);
                    track.play();
                    Thread.sleep(160L);
                    track.stop();
                    track.release();
                } catch (Throwable ignored) {
                }
            }
        }).start();
    }

    @SuppressLint("MissingPermission")
    public static void recordThreeSecondWavBase64Async(final PttRecordCallback callback) {
        final Handler main = new Handler(Looper.getMainLooper());
        new Thread(new Runnable() {
            @Override
            public void run() {
                AudioRecord rec = null;
                try {
                    final int sampleRate = 8000;
                    int minBuf = AudioRecord.getMinBufferSize(
                            sampleRate,
                            AudioFormat.CHANNEL_IN_MONO,
                            AudioFormat.ENCODING_PCM_16BIT);
                    int bufSize = Math.max(minBuf, 4096);
                    rec = new AudioRecord(
                            MediaRecorder.AudioSource.MIC,
                            sampleRate,
                            AudioFormat.CHANNEL_IN_MONO,
                            AudioFormat.ENCODING_PCM_16BIT,
                            bufSize);
                    if (rec.getState() != AudioRecord.STATE_INITIALIZED) {
                        throw new Exception("Microphone unavailable");
                    }
                    playWalkieTalkieChirp();
                    rec.startRecording();
                    int targetBytes = sampleRate * 2 * 3; // ~3.0s = 48 KB PCM
                    ByteArrayOutputStream pcmOut = new ByteArrayOutputStream(targetBytes);
                    byte[] chunk = new byte[1024];
                    long stopAt = System.currentTimeMillis() + 2750L;
                    while (System.currentTimeMillis() < stopAt && pcmOut.size() < targetBytes) {
                        int n = rec.read(chunk, 0, chunk.length);
                        if (n > 0) pcmOut.write(chunk, 0, n);
                    }
                    rec.stop();
                    byte[] pcmBytes = pcmOut.toByteArray();
                    byte[] wavBytes = wrapPcmAsWav(pcmBytes, sampleRate, 1, 16);
                    final String b64 = Base64.encodeToString(wavBytes, Base64.NO_WRAP);
                    playWalkieTalkieChirp();
                    main.post(new Runnable() {
                        @Override
                        public void run() {
                            if (callback != null) callback.onRecorded(b64);
                        }
                    });
                } catch (final Throwable t) {
                    main.post(new Runnable() {
                        @Override
                        public void run() {
                            if (callback != null) callback.onError(t.getMessage());
                        }
                    });
                } finally {
                    if (rec != null) {
                        try {
                            rec.release();
                        } catch (Throwable ignored) {
                        }
                    }
                }
            }
        }, "SidelinePttRecorder").start();
    }

    public static void playIncomingPttAudioClip(Context ctx, String audioBase64, String audioMime) {
        if (ctx == null || audioBase64 == null || audioBase64.isEmpty()) return;
        playWalkieTalkieChirp();
        try {
            byte[] raw = Base64.decode(audioBase64, Base64.DEFAULT);
            String ext = (audioMime != null && audioMime.contains("webm")) ? ".webm" : ".wav";
            File tmp = new File(ctx.getCacheDir(), "incoming_ptt_clip" + ext);
            try (FileOutputStream fos = new FileOutputStream(tmp)) {
                fos.write(raw);
            }
            final MediaPlayer mp = new MediaPlayer();
            mp.setDataSource(tmp.getAbsolutePath());
            mp.setOnCompletionListener(new MediaPlayer.OnCompletionListener() {
                @Override
                public void onCompletion(MediaPlayer player) {
                    try {
                        player.release();
                    } catch (Throwable ignored) {
                    }
                }
            });
            mp.prepare();
            mp.start();
        } catch (Throwable ignored) {
        }
    }

    private static byte[] wrapPcmAsWav(byte[] pcm, int sampleRate, int channels, int bitsPerSample) {
        int byteRate = sampleRate * channels * bitsPerSample / 8;
        int totalDataLen = pcm.length + 36;
        byte[] out = new byte[pcm.length + 44];
        out[0] = 'R'; out[1] = 'I'; out[2] = 'F'; out[3] = 'F';
        writeLeInt(out, 4, totalDataLen);
        out[8] = 'W'; out[9] = 'A'; out[10] = 'V'; out[11] = 'E';
        out[12] = 'f'; out[13] = 'm'; out[14] = 't'; out[15] = ' ';
        writeLeInt(out, 16, 16);
        writeLeShort(out, 20, (short) 1);
        writeLeShort(out, 22, (short) channels);
        writeLeInt(out, 24, sampleRate);
        writeLeInt(out, 28, byteRate);
        writeLeShort(out, 32, (short) (channels * bitsPerSample / 8));
        writeLeShort(out, 34, (short) bitsPerSample);
        out[36] = 'd'; out[37] = 'a'; out[38] = 't'; out[39] = 'a';
        writeLeInt(out, 40, pcm.length);
        System.arraycopy(pcm, 0, out, 44, pcm.length);
        return out;
    }

    private static void writeLeInt(byte[] b, int off, int val) {
        b[off] = (byte) (val & 0xFF);
        b[off + 1] = (byte) ((val >> 8) & 0xFF);
        b[off + 2] = (byte) ((val >> 16) & 0xFF);
        b[off + 3] = (byte) ((val >> 24) & 0xFF);
    }

    private static void writeLeShort(byte[] b, int off, short val) {
        b[off] = (byte) (val & 0xFF);
        b[off + 1] = (byte) ((val >> 8) & 0xFF);
    }

    // =========================================================================
    // PILLAR 4: INTERACTIVE VISUAL DEPTH CHART / FORMATION TURF BOARD
    // =========================================================================
    public static final class FormationSlot {
        public final String id;
        public final String role;
        public final float xFrac;
        public final float yFrac;

        public FormationSlot(String id, String role, float xFrac, float yFrac) {
            this.id = id;
            this.role = role;
            this.xFrac = xFrac;
            this.yFrac = yFrac;
        }
    }

    public static final String[][] FORMATION_KEYS = {
        {"bayfl_8v8", "8v8 BAYFL Flag"},
        {"flag_5v5", "5v5 Youth Flag"},
        {"tackle_11_off", "11v11 Offense"},
        {"tackle_11_def", "11v11 Defense"}
    };

    public static List<FormationSlot> getFormationSlots(String tplKey) {
        List<FormationSlot> s = new ArrayList<>();
        if ("flag_5v5".equals(tplKey)) {
            s.add(new FormationSlot("X", "WR", 0.16f, 0.56f));
            s.add(new FormationSlot("C", "C", 0.50f, 0.56f));
            s.add(new FormationSlot("Z", "WR", 0.84f, 0.56f));
            s.add(new FormationSlot("QB", "QB", 0.50f, 0.73f));
            s.add(new FormationSlot("RB", "RB", 0.64f, 0.82f));
        } else if ("tackle_11_off".equals(tplKey)) {
            s.add(new FormationSlot("X", "WR", 0.10f, 0.56f));
            s.add(new FormationSlot("LT", "LT", 0.32f, 0.56f));
            s.add(new FormationSlot("LG", "LG", 0.41f, 0.56f));
            s.add(new FormationSlot("C", "C", 0.50f, 0.56f));
            s.add(new FormationSlot("RG", "RG", 0.59f, 0.56f));
            s.add(new FormationSlot("RT", "RT", 0.68f, 0.56f));
            s.add(new FormationSlot("TE", "TE", 0.77f, 0.56f));
            s.add(new FormationSlot("Z", "WR", 0.90f, 0.61f));
            s.add(new FormationSlot("H", "SL", 0.21f, 0.64f));
            s.add(new FormationSlot("QB", "QB", 0.50f, 0.73f));
            s.add(new FormationSlot("RB", "RB", 0.50f, 0.86f));
        } else if ("tackle_11_def".equals(tplKey)) {
            s.add(new FormationSlot("CB1", "CB", 0.12f, 0.40f));
            s.add(new FormationSlot("DE1", "DE", 0.33f, 0.48f));
            s.add(new FormationSlot("DT1", "DT", 0.44f, 0.48f));
            s.add(new FormationSlot("DT2", "DT", 0.56f, 0.48f));
            s.add(new FormationSlot("DE2", "DE", 0.67f, 0.48f));
            s.add(new FormationSlot("CB2", "CB", 0.88f, 0.40f));
            s.add(new FormationSlot("WLB", "LB", 0.34f, 0.33f));
            s.add(new FormationSlot("MLB", "LB", 0.50f, 0.33f));
            s.add(new FormationSlot("SLB", "LB", 0.66f, 0.33f));
            s.add(new FormationSlot("FS", "FS", 0.35f, 0.18f));
            s.add(new FormationSlot("SS", "SS", 0.65f, 0.18f));
        } else {
            s.add(new FormationSlot("WR1", "WR", 0.14f, 0.56f));
            s.add(new FormationSlot("LT", "OL", 0.38f, 0.56f));
            s.add(new FormationSlot("C", "C", 0.50f, 0.56f));
            s.add(new FormationSlot("RT", "OL", 0.62f, 0.56f));
            s.add(new FormationSlot("WR2", "WR", 0.86f, 0.56f));
            s.add(new FormationSlot("SLOT", "SL", 0.74f, 0.65f));
            s.add(new FormationSlot("QB", "QB", 0.50f, 0.73f));
            s.add(new FormationSlot("RB", "RB", 0.37f, 0.83f));
        }
        return s;
    }

    public static Map<String, String> loadFormationAssignments(Context ctx, String tplKey) {
        Map<String, String> map = new LinkedHashMap<>();
        if (ctx == null || tplKey == null) return map;
        try {
            String raw = ctx.getSharedPreferences(PREFS_WAVE6, Context.MODE_PRIVATE)
                    .getString(KEY_FORMATIONS_JSON, "");
            if (raw != null && !raw.isEmpty()) {
                JSONObject root = new JSONObject(raw);
                JSONObject sub = root.optJSONObject(tplKey);
                if (sub != null) {
                    JSONArray names = sub.names();
                    if (names != null) {
                        for (int i = 0; i < names.length(); i++) {
                            String k = names.optString(i);
                            map.put(k, sub.optString(k, ""));
                        }
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return map;
    }

    public static void saveFormationAssignments(Context ctx, String tplKey, Map<String, String> map) {
        if (ctx == null || tplKey == null || map == null) return;
        try {
            SharedPreferences sp = ctx.getSharedPreferences(PREFS_WAVE6, Context.MODE_PRIVATE);
            String raw = sp.getString(KEY_FORMATIONS_JSON, "");
            JSONObject root = (raw == null || raw.isEmpty()) ? new JSONObject() : new JSONObject(raw);
            JSONObject sub = new JSONObject();
            for (Map.Entry<String, String> e : map.entrySet()) {
                if (e.getValue() != null && !e.getValue().isEmpty()) {
                    sub.put(e.getKey(), e.getValue());
                }
            }
            root.put(tplKey, sub);
            sp.edit().putString(KEY_FORMATIONS_JSON, root.toString()).apply();
        } catch (Exception ignored) {
        }
    }

    public static void drawFormationBoardToCanvas(
            Canvas c,
            int w,
            int h,
            String tplKey,
            String tplLabel,
            Map<String, String> assign,
            GameState game,
            String selectedSlotId) {
        if (c == null || w <= 10 || h <= 10) return;
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setShader(new LinearGradient(
                0f, 0f, 0f, h,
                new int[] {0xFF091E12, 0xFF133824, 0xFF0B2416},
                new float[] {0f, 0.5f, 1f},
                Shader.TileMode.CLAMP));
        c.drawRoundRect(new RectF(0f, 0f, w, h), 28f, 28f, p);
        p.setShader(null);

        p.setColor(0x24FFFFFF);
        p.setStrokeWidth(2f);
        for (int i = 1; i <= 7; i++) {
            float y = (i / 8f) * h;
            c.drawLine(24f, y, w - 24f, y, p);
        }

        Paint los = new Paint(Paint.ANTI_ALIAS_FLAG);
        los.setStyle(Paint.Style.STROKE);
        los.setStrokeWidth(3.5f);
        los.setColor(0xFF38BDF8);
        los.setPathEffect(new DashPathEffect(new float[] {14f, 8f}, 0f));
        float losY = h * 0.525f;
        c.drawLine(24f, losY, w - 24f, losY, los);

        String teamName = game != null
                ? ("away".equals(game.possession) ? game.awayName : game.homeName)
                : "LINEUP";
        int teamCol = game != null
                ? ("away".equals(game.possession) ? game.parseAwayColor() : game.parseHomeColor())
                : 0xFF1B5E3A;
        teamCol = 0xFF000000 | (teamCol & 0x00FFFFFF);

        p.setTypeface(COND_BOLD);
        p.setTextAlign(Paint.Align.LEFT);
        p.setTextSize(Math.max(20f, h * 0.048f));
        p.setColor(0xFFFCC934);
        c.drawText(teamName.toUpperCase(Locale.US) + "  •  " + tplLabel.toUpperCase(Locale.US), 26f, h * 0.075f, p);

        List<FormationSlot> slots = getFormationSlots(tplKey);
        float puckR = Math.max(22f, Math.min(w, h) * 0.058f);

        for (FormationSlot s : slots) {
            float px = s.xFrac * w;
            float py = s.yFrac * h;
            String tag = assign != null ? assign.get(s.id) : null;
            boolean hasTag = tag != null && !tag.isEmpty();
            int snaps = (hasTag && game != null && game.playerSnaps.containsKey(tag))
                    ? game.playerSnaps.get(tag)
                    : 0;
            boolean isSel = s.id.equals(selectedSlotId);

            // Outer 6-Play MPR compliance ring
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(isSel ? 4f : 2.5f);
            p.setColor(isSel ? 0xFFFCC934 : (hasTag ? (snaps >= 6 ? 0xFF4ADE80 : 0xFFF59E0B) : 0x38FFFFFF));
            c.drawCircle(px, py, puckR + 5f, p);

            p.setStyle(Paint.Style.FILL);
            p.setColor(hasTag ? teamCol : 0xD80D1620);
            c.drawCircle(px, py, puckR, p);

            String topTxt = s.role;
            String subName = "OPEN";
            if (hasTag) {
                int hash = tag.indexOf('#');
                if (hash >= 0) {
                    topTxt = "#" + tag.substring(hash + 1).trim();
                    subName = tag.substring(0, hash).trim().toUpperCase(Locale.US);
                } else {
                    subName = tag.toUpperCase(Locale.US);
                }
                if (subName.length() > 8) subName = subName.substring(0, 8);
            }

            p.setTypeface(COND_BOLD);
            p.setTextAlign(Paint.Align.CENTER);
            p.setTextSize(puckR * 0.68f);
            p.setColor(Color.WHITE);
            c.drawText(topTxt, px, py + puckR * 0.24f, p);

            RectF pill = new RectF(px - puckR * 1.28f, py + puckR + 6f, px + puckR * 1.28f, py + puckR + 27f);
            p.setColor(0xD8070C12);
            c.drawRoundRect(pill, 8f, 8f, p);

            p.setTypeface(SANS_BOLD);
            p.setTextSize(Math.max(11f, puckR * 0.36f));
            p.setColor(hasTag ? 0xFFF8FAFC : 0xFF94A3B8);
            String cap = hasTag ? (subName + " " + snaps + "/6") : subName;
            c.drawText(cap, px, pill.bottom - 5.5f, p);
        }
    }

    public static final class FormationTurfBoardView extends View {
        public interface OnSlotSelectedListener {
            void onSlotSelected(String slotId);
        }

        private String tplKey = "bayfl_8v8";
        private String tplLabel = "8v8 BAYFL Flag";
        private Map<String, String> assignments = new LinkedHashMap<>();
        private GameState game;
        private String selectedSlotId = "QB";
        private OnSlotSelectedListener listener;

        public FormationTurfBoardView(Context ctx) {
            super(ctx);
        }

        public void bindBoard(
                String tplKey,
                String tplLabel,
                Map<String, String> assignments,
                GameState game,
                String selectedSlotId) {
            this.tplKey = tplKey;
            this.tplLabel = tplLabel;
            this.assignments = assignments;
            this.game = game;
            this.selectedSlotId = selectedSlotId;
            invalidate();
        }

        public void setOnSlotSelectedListener(OnSlotSelectedListener l) {
            this.listener = l;
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            if (event.getActionMasked() == MotionEvent.ACTION_UP && getWidth() > 0 && getHeight() > 0) {
                float x = event.getX();
                float y = event.getY();
                String best = null;
                float bestD = 999999f;
                float hitR = UiTheme.dp(getContext(), 42f);
                for (FormationSlot s : getFormationSlots(tplKey)) {
                    float dx = s.xFrac * getWidth() - x;
                    float dy = s.yFrac * getHeight() - y;
                    float d = (float) Math.hypot(dx, dy);
                    if (d < bestD && d <= hitR) {
                        bestD = d;
                        best = s.id;
                    }
                }
                if (best != null && listener != null) {
                    listener.onSlotSelected(best);
                    return true;
                }
            }
            return true;
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            drawFormationBoardToCanvas(
                    canvas, getWidth(), getHeight(), tplKey, tplLabel, assignments, game, selectedSlotId);
        }
    }

    public static File exportAndShareFormationPng(
            Context ctx,
            String tplKey,
            String tplLabel,
            Map<String, String> assign,
            GameState game) throws Exception {
        Bitmap bmp = Bitmap.createBitmap(1200, 900, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        drawFormationBoardToCanvas(c, 1200, 900, tplKey, tplLabel, assign, game, "");

        File dir = new File(ctx.getCacheDir(), "shares");
        if (!dir.exists()) dir.mkdirs();
        File out = new File(dir, "SidelineFamily-DepthChart.png");
        try (FileOutputStream fos = new FileOutputStream(out)) {
            bmp.compress(Bitmap.CompressFormat.PNG, 96, fos);
        }
        bmp.recycle();

        Uri uri = ApkFileProvider.getUriForSharedFile(ctx, out);
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("image/png");
        send.putExtra(Intent.EXTRA_STREAM, uri);
        send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        ctx.startActivity(Intent.createChooser(send, "Share Depth Chart Lineup PNG"));
        return out;
    }

    // =========================================================================
    // PILLAR 5: FULL SEASON BACKUP VAULT (.SIDELINE.JSON EXPORT & RESTORE)
    // =========================================================================
    public static File exportAndShareSeasonVaultJson(
            Context ctx,
            SidelineDatabaseHelper db,
            GameState activeGame) throws Exception {
        JSONObject root = new JSONObject();
        root.put("schema", "sideline-family-vault-v4.1");
        root.put("exportedAt", new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).format(new Date()));
        if (activeGame != null) {
            root.put("activeGame", new JSONObject(activeGame.toJsonString()));
        }

        JSONArray gamesArr = new JSONArray();
        if (db != null) {
            for (SidelineDatabaseHelper.SavedGameSummary sg : db.listSavedGames()) {
                try {
                    gamesArr.put(new JSONObject(sg.stateJson));
                } catch (Exception ignored) {
                }
            }
        }
        root.put("savedGames", gamesArr);

        JSONArray playersArr = new JSONArray();
        if (db != null) {
            for (GameState.RosterPlayer pl : db.listFamilyPlayers()) {
                JSONObject po = new JSONObject();
                po.put("name", pl.name);
                po.put("jersey", pl.jersey);
                po.put("position", pl.position);
                po.put("unit", pl.unit);
                po.put("side", pl.side);
                po.put("levelId", pl.levelId);
                playersArr.put(po);
            }
        }
        root.put("familyRoster", playersArr);

        SharedPreferences sp5 = ctx.getSharedPreferences("sideline_wave5_suite_v1", Context.MODE_PRIVATE);
        SharedPreferences sp6 = ctx.getSharedPreferences(PREFS_WAVE6, Context.MODE_PRIVATE);
        JSONObject prefsObj = new JSONObject();
        prefsObj.put("spray", sp5.getString("spray_chart_events_json", ""));
        prefsObj.put("schedule", sp5.getString("season_schedule_duties_json", ""));
        prefsObj.put("combine", sp6.getString(KEY_COMBINE_JSON, ""));
        prefsObj.put("formations", sp6.getString(KEY_FORMATIONS_JSON, ""));
        root.put("nativeModules", prefsObj);

        File dir = new File(ctx.getCacheDir(), "shares");
        if (!dir.exists()) dir.mkdirs();
        File out = new File(dir, "SidelineFamily-SeasonVault.sideline.json");
        try (FileOutputStream fos = new FileOutputStream(out)) {
            fos.write(root.toString(2).getBytes(StandardCharsets.UTF_8));
        }

        Uri uri = ApkFileProvider.getUriForSharedFile(ctx, out);
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("application/json");
        send.putExtra(Intent.EXTRA_STREAM, uri);
        send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        ctx.startActivity(Intent.createChooser(send, "Export Season Vault (.sideline.json)"));
        return out;
    }

    public static GameState restoreSeasonVaultFromUri(
            Context ctx,
            SidelineDatabaseHelper db,
            Uri uri) throws Exception {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        try (InputStream is = ctx.getContentResolver().openInputStream(uri)) {
            if (is == null) throw new Exception("Unable to open selected file");
            byte[] buf = new byte[4096];
            int n;
            while ((n = is.read(buf)) > 0) bos.write(buf, 0, n);
        }
        String jsonText = new String(bos.toByteArray(), StandardCharsets.UTF_8);
        JSONObject root = new JSONObject(jsonText);
        String schema = root.optString("schema", "");
        if (!schema.startsWith("sideline-family-vault")) {
            throw new Exception("Invalid .sideline.json Vault file");
        }

        if (db != null) {
            JSONArray savedArr = root.optJSONArray("savedGames");
            if (savedArr != null) {
                for (int i = 0; i < savedArr.length(); i++) {
                    JSONObject go = savedArr.optJSONObject(i);
                    if (go != null) {
                        GameState g = GameState.fromJsonString(go.toString());
                        g.sqliteId = -1;
                        db.upsertSavedGame(g);
                    }
                }
            }
            JSONArray playersArr = root.optJSONArray("familyRoster");
            if (playersArr != null && db.listFamilyPlayers().isEmpty()) {
                for (int i = 0; i < playersArr.length(); i++) {
                    JSONObject po = playersArr.optJSONObject(i);
                    if (po != null) {
                        String name = po.optString("name", "").trim();
                        if (!name.isEmpty()) {
                            db.insertFamilyPlayer(new GameState.RosterPlayer(
                                    -1,
                                    name,
                                    po.optString("jersey", ""),
                                    po.optString("position", "ATH"),
                                    po.optString("unit", "Offense"),
                                    po.optString("side", "home"),
                                    po.optString("levelId", "youth_flag")));
                        }
                    }
                }
            }
        }

        JSONObject mods = root.optJSONObject("nativeModules");
        if (mods != null) {
            SharedPreferences.Editor e5 =
                    ctx.getSharedPreferences("sideline_wave5_suite_v1", Context.MODE_PRIVATE).edit();
            if (!mods.optString("spray", "").isEmpty()) {
                e5.putString("spray_chart_events_json", mods.optString("spray", ""));
            }
            if (!mods.optString("schedule", "").isEmpty()) {
                e5.putString("season_schedule_duties_json", mods.optString("schedule", ""));
            }
            e5.apply();

            SharedPreferences.Editor e6 =
                    ctx.getSharedPreferences(PREFS_WAVE6, Context.MODE_PRIVATE).edit();
            if (!mods.optString("combine", "").isEmpty()) {
                e6.putString(KEY_COMBINE_JSON, mods.optString("combine", ""));
            }
            if (!mods.optString("formations", "").isEmpty()) {
                e6.putString(KEY_FORMATIONS_JSON, mods.optString("formations", ""));
            }
            e6.apply();
        }

        JSONObject activeObj = root.optJSONObject("activeGame");
        if (activeObj != null) {
            GameState restored = GameState.fromJsonString(activeObj.toString());
            if (db != null) db.saveActiveDraft(restored);
            return restored;
        }
        return null;
    }
}
