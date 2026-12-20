package com.sidelinefamily.football;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.media.MediaCodec;
import android.media.MediaCodecInfo;
import android.media.MediaFormat;
import android.media.MediaMuxer;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.view.MotionEvent;
import android.view.Surface;
import android.view.View;
import java.io.File;
import java.io.FileOutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Wave 5 ESPN Broadcast Truck & League Commissioner Suite (v4.0.0):
 * - Pillar 2: Interactive 9-Zone Pass & Rush Heat-Map Spray Chart ("QB & Runner Tendency Radar") + 1200x900 Scouting PNG
 * - Pillar 4: Postgame Animated Vertical 9:16 "Game Story" Auto-Recap MP4 Generator (Scorebug -> Win-Prob Curve -> Foil MVP Card)
 * - Pillar 5: Multi-Week Season Schedule, Halftime Snack & Chain-Gang Family Duty Roster + RFC 5545 Google Calendar (.ics) Export
 */
public final class Wave5BroadcastSuite {

    private static final String PREFS_WAVE5 = "sideline_wave5_suite_v1";
    private static final String KEY_SPRAY_JSON = "spray_chart_events_json";
    private static final String KEY_SCHEDULE_JSON = "season_schedule_duties_json";

    private static final Typeface COND_BOLD = Typeface.create("sans-serif-condensed", Typeface.BOLD);
    private static final Typeface SANS_BOLD = Typeface.create("sans-serif", Typeface.BOLD);
    private static final Typeface SANS_REG = Typeface.create("sans-serif", Typeface.NORMAL);

    public static final String[] ZONE_COLS = {"LEFT", "MIDDLE", "RIGHT"};
    public static final String[] ZONE_DEPTHS = {
        "DEEP (20+ YD)",
        "MEDIUM (10-19 YD)",
        "SHORT / RUN (0-9 YD)"
    };

    private Wave5BroadcastSuite() {}

    // =========================================================================
    // PILLAR 2: INTERACTIVE 9-ZONE PASS & RUSH HEAT-MAP SPRAY CHART RADAR
    // =========================================================================

    public static final class SprayEvent {
        public final String side; // "away" | "home"
        public final int zoneIndex; // 0..8 (row 0=Deep, 1=Med, 2=Short; col 0=Left, 1=Mid, 2=Right)
        public final String kind; // "pass_comp" | "pass_inc" | "pass_td" | "rush" | "rush_td"
        public final int yards;

        public SprayEvent(String side, int zoneIndex, String kind, int yards) {
            this.side = "home".equals(side) ? "home" : "away";
            this.zoneIndex = Math.max(0, Math.min(8, zoneIndex));
            this.kind = kind == null ? "pass_comp" : kind;
            this.yards = yards;
        }

        public JSONObject toJson() {
            JSONObject o = new JSONObject();
            try {
                o.put("side", side);
                o.put("zoneIndex", zoneIndex);
                o.put("kind", kind);
                o.put("yards", yards);
            } catch (Exception ignored) {
            }
            return o;
        }

        public static SprayEvent fromJson(JSONObject o) {
            return new SprayEvent(
                    o.optString("side", "away"),
                    o.optInt("zoneIndex", 4),
                    o.optString("kind", "pass_comp"),
                    o.optInt("yards", 7));
        }
    }

    public static final class ZoneSummary {
        public final int[] counts = new int[9];
        public final int[] tds = new int[9];
        public final int[] completions = new int[9];
        public final int[] passAttempts = new int[9];
        public final int[] rushes = new int[9];
        public final int[] totalYards = new int[9];
        public int totalPlays = 0;
        public int hotZoneIdx = -1;
        public String scoutingInsight = "Tap any of the 9 field zones below to chart live pass & run tendencies!";
    }

    public static List<SprayEvent> loadSavedSprayEvents(Context ctx) {
        List<SprayEvent> out = new ArrayList<>();
        if (ctx == null) return out;
        try {
            SharedPreferences sp = ctx.getSharedPreferences(PREFS_WAVE5, Context.MODE_PRIVATE);
            String raw = sp.getString(KEY_SPRAY_JSON, "");
            if (raw != null && !raw.isEmpty()) {
                JSONArray arr = new JSONArray(raw);
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject o = arr.optJSONObject(i);
                    if (o != null) out.add(SprayEvent.fromJson(o));
                }
            }
        } catch (Exception ignored) {
        }
        return out;
    }

    public static void appendSprayEvent(Context ctx, SprayEvent ev) {
        if (ctx == null || ev == null) return;
        List<SprayEvent> list = loadSavedSprayEvents(ctx);
        list.add(ev);
        while (list.size() > 240) {
            list.remove(0);
        }
        saveSprayEvents(ctx, list);
    }

    public static void clearSprayEventsForSide(Context ctx, String side) {
        if (ctx == null) return;
        List<SprayEvent> list = loadSavedSprayEvents(ctx);
        List<SprayEvent> kept = new ArrayList<>();
        for (SprayEvent e : list) {
            if (!e.side.equals(side)) kept.add(e);
        }
        saveSprayEvents(ctx, kept);
    }

    private static void saveSprayEvents(Context ctx, List<SprayEvent> list) {
        JSONArray arr = new JSONArray();
        for (SprayEvent e : list) arr.put(e.toJson());
        ctx.getSharedPreferences(PREFS_WAVE5, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_SPRAY_JSON, arr.toString())
                .apply();
    }

    public static String zoneTitle(int zoneIdx) {
        int row = Math.max(0, Math.min(2, zoneIdx / 3));
        int col = Math.max(0, Math.min(2, zoneIdx % 3));
        String depthShort = row == 0 ? "Deep" : (row == 1 ? "Medium" : "Short/Run");
        String dir = col == 0 ? "Left" : (col == 1 ? "Middle" : "Right");
        return depthShort + " " + dir;
    }

    public static int defaultYardsForZone(int zoneIdx, String kind) {
        if ("pass_inc".equals(kind)) return 0;
        int row = Math.max(0, Math.min(2, zoneIdx / 3));
        if (row == 0) return 22;
        if (row == 1) return 13;
        return kind != null && kind.startsWith("rush") ? 5 : 6;
    }

    public static ZoneSummary computeSpraySummary(
            Context ctx, GameState g, String targetSide, String filterMode) {
        ZoneSummary sum = new ZoneSummary();
        String side = "home".equals(targetSide) ? "home" : "away";
        List<SprayEvent> explicit = loadSavedSprayEvents(ctx);

        boolean hasExplicitForSide = false;
        for (SprayEvent ev : explicit) {
            if (!side.equals(ev.side)) continue;
            hasExplicitForSide = true;
            if ("pass".equals(filterMode) && ev.kind.startsWith("rush")) continue;
            if ("rush".equals(filterMode) && !ev.kind.startsWith("rush")) continue;
            accumulateZone(sum, ev);
        }

        // Also auto-infer from game.plays when explicit chart hasn't been tapped yet so live games light up immediately
        if (!hasExplicitForSide && g != null && !g.plays.isEmpty()) {
            int seq = 0;
            for (GameState.PlayEntry pe : g.plays) {
                if (!side.equals(pe.side)) continue;
                String low = pe.label == null ? "" : pe.label.toLowerCase(Locale.US);
                if (low.contains("penalty") || low.contains("timeout") || low.contains("punt")
                        || low.contains("safety")) {
                    continue;
                }
                boolean isPass = low.contains("pass") || low.contains("incomplete")
                        || low.contains("reception") || low.contains("air");
                boolean isRush = low.contains("run") || low.contains("rush") || low.contains("sweep")
                        || (!isPass && pe.points == 0 && !low.contains("interception"));
                if ("pass".equals(filterMode) && !isPass && pe.points < 6) continue;
                if ("rush".equals(filterMode) && isPass) continue;

                int col = low.contains("left") ? 0 : (low.contains("right") ? 2 : (seq % 3));
                int row = (pe.points >= 6 || low.contains("deep") || low.contains("25"))
                        ? 0
                        : ((low.contains("15") || low.contains("10") || isPass) ? 1 : 2);
                seq++;
                String kind = pe.points >= 6
                        ? (isPass ? "pass_td" : "rush_td")
                        : (low.contains("incomplete") ? "pass_inc" : (isPass ? "pass_comp" : "rush"));
                int yds = "pass_inc".equals(kind) ? 0 : defaultYardsForZone(row * 3 + col, kind);
                accumulateZone(sum, new SprayEvent(side, row * 3 + col, kind, yds));
            }
        }

        int bestIdx = -1;
        int bestScore = 0;
        for (int i = 0; i < 9; i++) {
            int weight = sum.counts[i] * 2 + sum.tds[i] * 3;
            if (weight > bestScore) {
                bestScore = weight;
                bestIdx = i;
            }
        }
        sum.hotZoneIdx = bestIdx;
        String teamName = g != null ? ("home".equals(side) ? g.homeName : g.awayName) : "Offense";
        if (bestIdx >= 0 && sum.totalPlays > 0) {
            int pct = Math.round((sum.counts[bestIdx] * 100f) / sum.totalPlays);
            String zoneName = zoneTitle(bestIdx);
            String defTip = (bestIdx / 3 == 0)
                    ? "Roll deep safety help over " + zoneName + "!"
                    : ((bestIdx / 3 == 1)
                            ? "Drop linebacker / curl-flat defender into " + zoneName + "!"
                            : "Tighten edge / box contain on " + zoneName + "!");
            sum.scoutingInsight = "🔥 " + teamName + " Hot Zone: " + zoneName + " ("
                    + sum.counts[bestIdx] + " plays, " + pct + "%"
                    + (sum.tds[bestIdx] > 0 ? (", " + sum.tds[bestIdx] + " TD") : "")
                    + ") — " + defTip;
        }
        return sum;
    }

    private static void accumulateZone(ZoneSummary sum, SprayEvent ev) {
        int z = ev.zoneIndex;
        sum.counts[z]++;
        sum.totalPlays++;
        sum.totalYards[z] += ev.yards;
        if (ev.kind.endsWith("_td")) sum.tds[z]++;
        if (ev.kind.startsWith("pass")) {
            sum.passAttempts[z]++;
            if (!"pass_inc".equals(ev.kind)) sum.completions[z]++;
        } else {
            sum.rushes[z]++;
        }
    }

    public static final class SprayRadarTurfView extends View {
        public interface OnZoneTappedListener {
            void onZoneTapped(int zoneIndex);
        }

        private ZoneSummary summary = new ZoneSummary();
        private String teamName = "Offense";
        private int teamColor = 0xFFC44D21;
        private OnZoneTappedListener listener;

        public SprayRadarTurfView(Context context) {
            super(context);
        }

        public void bindSummary(ZoneSummary summary, String teamName, int teamColor) {
            this.summary = summary != null ? summary : new ZoneSummary();
            this.teamName = teamName == null ? "Offense" : teamName;
            this.teamColor = 0xFF000000 | (teamColor & 0x00FFFFFF);
            invalidate();
        }

        public void setOnZoneTappedListener(OnZoneTappedListener l) {
            this.listener = l;
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            if (getWidth() <= 0 || getHeight() <= 0) return super.onTouchEvent(event);
            if (event.getActionMasked() == MotionEvent.ACTION_UP) {
                float pad = getWidth() * 0.045f;
                float top = getHeight() * 0.12f;
                float bot = getHeight() * 0.86f;
                float x = event.getX();
                float y = event.getY();
                if (x >= pad && x <= getWidth() - pad && y >= top && y <= bot) {
                    int col = Math.min(2, Math.max(0, (int) (((x - pad) / (getWidth() - 2f * pad)) * 3f)));
                    int row = Math.min(2, Math.max(0, (int) (((y - top) / (bot - top)) * 3f)));
                    if (listener != null) {
                        listener.onZoneTapped(row * 3 + col);
                    }
                    return true;
                }
            }
            return true;
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            drawSprayRadarToCanvas(canvas, getWidth(), getHeight(), summary, teamName, teamColor);
        }
    }

    public static void drawSprayRadarToCanvas(
            Canvas c, int w, int h, ZoneSummary sum, String teamName, int teamColor) {
        if (c == null || w <= 10 || h <= 10) return;
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        // Stadium turf backdrop
        p.setShader(new LinearGradient(
                0f, 0f, 0f, h,
                new int[] {0xFF0D2818, 0xFF153D25, 0xFF0E2A1A},
                new float[] {0f, 0.5f, 1f},
                Shader.TileMode.CLAMP));
        c.drawRoundRect(new RectF(0f, 0f, w, h), 28f, 28f, p);
        p.setShader(null);

        float padX = w * 0.045f;
        float gridTop = h * 0.12f;
        float gridBot = h * 0.86f;
        float gridW = w - padX * 2f;
        float gridH = gridBot - gridTop;

        // Title bar
        p.setTypeface(COND_BOLD);
        p.setTextSize(Math.max(20f, h * 0.052f));
        p.setColor(0xFFFCC934);
        p.setTextAlign(Paint.Align.LEFT);
        c.drawText(
                teamName.toUpperCase(Locale.US) + " TENDENCY RADAR (" + sum.totalPlays + " PLAYS)",
                padX,
                gridTop - 14f,
                p);

        // Turf yard lines & hash marks
        p.setColor(0x28FFFFFF);
        p.setStrokeWidth(2f);
        for (int i = 0; i <= 6; i++) {
            float y = gridTop + (i / 6f) * gridH;
            c.drawLine(padX, y, w - padX, y, p);
        }

        int maxCount = 1;
        for (int cnt : sum.counts) {
            if (cnt > maxCount) maxCount = cnt;
        }

        float cellW = gridW / 3f;
        float cellH = gridH / 3f;

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                int idx = row * 3 + col;
                RectF cell = new RectF(
                        padX + col * cellW + 5f,
                        gridTop + row * cellH + 5f,
                        padX + (col + 1) * cellW - 5f,
                        gridTop + (row + 1) * cellH - 5f);

                int cnt = sum.counts[idx];
                float intensity = cnt == 0 ? 0f : (cnt / (float) maxCount);
                boolean isHot = (idx == sum.hotZoneIdx && cnt > 0);

                int fillCol;
                if (cnt == 0) {
                    fillCol = 0x240B141D;
                } else if (isHot || intensity >= 0.72f) {
                    fillCol = 0xAAFF4D5E; // Hot Crimson
                } else if (intensity >= 0.38f) {
                    fillCol = 0x99F5B324; // Warm Amber
                } else {
                    fillCol = 0x8834D399; // Cool Emerald
                }

                p.setStyle(Paint.Style.FILL);
                p.setColor(fillCol);
                c.drawRoundRect(cell, 18f, 18f, p);

                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(isHot ? 3.5f : 1.5f);
                p.setColor(isHot ? 0xFFFCC934 : 0x40FFFFFF);
                c.drawRoundRect(cell, 18f, 18f, p);
                p.setStyle(Paint.Style.FILL);

                // Zone Header
                p.setTypeface(SANS_BOLD);
                p.setTextAlign(Paint.Align.CENTER);
                p.setTextSize(Math.max(15f, cellH * 0.13f));
                p.setColor(0xCCFFFFFF);
                String zLbl = (row == 0 ? "DEEP " : (row == 1 ? "MED " : "SHORT "))
                        + ZONE_COLS[col];
                c.drawText(zLbl, cell.centerX(), cell.top + cellH * 0.24f, p);

                // Play Count & Share %
                p.setTypeface(COND_BOLD);
                p.setFontFeatureSettings("tnum");
                p.setTextSize(Math.max(26f, cellH * 0.31f));
                p.setColor(Color.WHITE);
                String mainVal = cnt == 0
                        ? "—"
                        : (cnt + (sum.totalPlays > 0
                                ? (" (" + Math.round((cnt * 100f) / sum.totalPlays) + "%)")
                                : ""));
                c.drawText(mainVal, cell.centerX(), cell.centerY() + cellH * 0.10f, p);

                if (cnt > 0) {
                    p.setTypeface(SANS_BOLD);
                    p.setTextSize(Math.max(14f, cellH * 0.125f));
                    p.setColor(isHot ? 0xFFFFF3C4 : 0xFFD9E6F2);
                    StringBuilder detail = new StringBuilder();
                    if (sum.passAttempts[idx] > 0) {
                        detail.append(sum.completions[idx]).append("/").append(sum.passAttempts[idx]).append(" Pass");
                    }
                    if (sum.rushes[idx] > 0) {
                        if (detail.length() > 0) detail.append(" • ");
                        detail.append(sum.rushes[idx]).append(" Run");
                    }
                    if (sum.tds[idx] > 0) {
                        detail.append(" • ").append(sum.tds[idx]).append(" TD");
                    }
                    c.drawText(detail.toString(), cell.centerX(), cell.bottom - cellH * 0.14f, p);
                }
            }
        }

        // Line of Scrimmage (LOS) & QB Pocket Marker at bottom
        Paint losP = new Paint(Paint.ANTI_ALIAS_FLAG);
        losP.setStyle(Paint.Style.STROKE);
        losP.setStrokeWidth(4f);
        losP.setColor(0xFF56D4FF);
        losP.setPathEffect(new DashPathEffect(new float[] {14f, 8f}, 0f));
        c.drawLine(padX, gridBot + 6f, w - padX, gridBot + 6f, losP);

        p.setTypeface(SANS_BOLD);
        p.setTextAlign(Paint.Align.CENTER);
        p.setTextSize(Math.max(16f, h * 0.036f));
        p.setColor(0xFFBAE6FD);
        c.drawText("▲ LINE OF SCRIMMAGE (QB / RB BACKFIELD) ▲", w * 0.5f, h - 14f, p);
    }

    public static File exportAndShareSprayRadarPng(
            Context ctx, GameState g, ZoneSummary sum, String side) throws Exception {
        int w = 1200;
        int h = 900;
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        String teamName = "home".equals(side) ? g.homeName : g.awayName;
        int teamColor = "home".equals(side) ? g.parseHomeColor() : g.parseAwayColor();
        drawSprayRadarToCanvas(c, w, h, sum, teamName, teamColor);

        File dir = new File(ctx.getCacheDir(), "shares");
        if (!dir.exists()) dir.mkdirs();
        File out = new File(dir, "SidelineFamily-TendencyRadar.png");
        try (FileOutputStream fos = new FileOutputStream(out)) {
            bmp.compress(Bitmap.CompressFormat.PNG, 96, fos);
        }
        bmp.recycle();

        Uri uri = ApkFileProvider.getUriForSharedPng(ctx, out);
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("image/png");
        send.putExtra(Intent.EXTRA_STREAM, uri);
        send.putExtra(Intent.EXTRA_TEXT, "🏈 " + sum.scoutingInsight);
        send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        ctx.startActivity(Intent.createChooser(send, "Share Halftime Tendency Radar PNG"));
        return out;
    }

    // =========================================================================
    // PILLAR 4: VERTICAL 9:16 "GAME STORY" AUTO-RECAP MP4 GENERATOR
    // =========================================================================

    public interface StoryReelCallback {
        void onProgress(int percent);
        void onFinished(File mp4File);
        void onError(String message);
    }

    public static void encodeGameStoryReelMp4Async(
            final Context ctx,
            final GameState gameSnapshot,
            final List<SidelineDatabaseHelper.SavedGameSummary> savedGames,
            final List<GameState.RosterPlayer> familyPlayers,
            final StoryReelCallback callback) {
        final Handler main = new Handler(Looper.getMainLooper());
        new Thread(new Runnable() {
            @Override
            public void run() {
                MediaCodec encoder = null;
                MediaMuxer muxer = null;
                Surface inputSurface = null;
                boolean muxerStarted = false;
                int trackIdx = -1;

                final int vw = 720;
                final int vh = 1280;
                final int fps = 20;
                final int totalFrames = 160; // 8.0-second vertical 9:16 Reels/Shorts recap

                try {
                    File dir = new File(ctx.getCacheDir(), "shares");
                    if (!dir.exists()) dir.mkdirs();
                    final File outFile = new File(dir, "SidelineFamily-GameStory-9x16.mp4");
                    if (outFile.exists()) outFile.delete();

                    // Precompute Win-Prob curve & Game MVP Card Stats once before frame loop
                    List<Wave4ProSuite.WinProbPoint> wpSeries =
                            Wave4ProSuite.computeWinProbabilitySeries(gameSnapshot);
                    GameState.RosterPlayer mvpPlayer = pickGameMvpPlayer(gameSnapshot, familyPlayers);
                    Wave4ProSuite.AthleteCardStats mvpCard =
                            Wave4ProSuite.buildAthleteCardStats(gameSnapshot, savedGames, mvpPlayer);
                    Bitmap mvpPhoto = Wave4ProSuite.loadSavedCardPhotoOrNull(
                            ctx, mvpPlayer.name + "_" + mvpPlayer.jersey);
                    FootballRulesEngine.LevelSpec lvl =
                            FootballRulesEngine.getLevelById(gameSnapshot.levelId);

                    MediaFormat fmt = MediaFormat.createVideoFormat(
                            MediaFormat.MIMETYPE_VIDEO_AVC, vw, vh);
                    fmt.setInteger(
                            MediaFormat.KEY_COLOR_FORMAT,
                            MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface);
                    fmt.setInteger(MediaFormat.KEY_BIT_RATE, 4_000_000);
                    fmt.setInteger(MediaFormat.KEY_FRAME_RATE, fps);
                    fmt.setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1);

                    encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC);
                    encoder.configure(fmt, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE);
                    inputSurface = encoder.createInputSurface();
                    encoder.start();

                    muxer = new MediaMuxer(
                            outFile.getAbsolutePath(), MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
                    MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();

                    long sampleIdx = 0L;
                    int lastPct = -1;

                    for (int f = 0; f < totalFrames; f++) {
                        Canvas canvas = null;
                        try {
                            if (Build.VERSION.SDK_INT >= 23) {
                                canvas = inputSurface.lockHardwareCanvas();
                            } else {
                                canvas = inputSurface.lockCanvas(null);
                            }
                        } catch (Throwable fallback) {
                            canvas = inputSurface.lockCanvas(null);
                        }
                        if (canvas != null) {
                            try {
                                drawStoryReelFrame(
                                        canvas, vw, vh, f, totalFrames,
                                        gameSnapshot, lvl, wpSeries, mvpCard, mvpPhoto);
                            } finally {
                                inputSurface.unlockCanvasAndPost(canvas);
                            }
                        }

                        long[] state = drainStoryEncoder(
                                encoder, muxer, info, trackIdx, muxerStarted, sampleIdx, fps, false);
                        trackIdx = (int) state[0];
                        muxerStarted = state[1] == 1L;
                        sampleIdx = state[2];

                        final int pct = Math.min(99, ((f + 1) * 100) / totalFrames);
                        if (pct / 10 != lastPct / 10) {
                            lastPct = pct;
                            main.post(new Runnable() {
                                @Override
                                public void run() {
                                    if (callback != null) callback.onProgress(pct);
                                }
                            });
                        }
                    }

                    encoder.signalEndOfInputStream();
                    long[] state = drainStoryEncoder(
                            encoder, muxer, info, trackIdx, muxerStarted, sampleIdx, fps, true);
                    muxerStarted = state[1] == 1L;
                    if (muxerStarted) {
                        muxer.stop();
                    }

                    main.post(new Runnable() {
                        @Override
                        public void run() {
                            if (callback != null) {
                                if (outFile.isFile() && outFile.length() > 1024) {
                                    callback.onFinished(outFile);
                                } else {
                                    callback.onError("Unable to finalize Game Story MP4.");
                                }
                            }
                        }
                    });
                } catch (final Throwable t) {
                    main.post(new Runnable() {
                        @Override
                        public void run() {
                            if (callback != null) {
                                callback.onError("Story Reel encoder error: " + t.getMessage());
                            }
                        }
                    });
                } finally {
                    if (inputSurface != null) {
                        try {
                            inputSurface.release();
                        } catch (Throwable ignored) {
                        }
                    }
                    if (encoder != null) {
                        try {
                            encoder.stop();
                        } catch (Throwable ignored) {
                        }
                        try {
                            encoder.release();
                        } catch (Throwable ignored) {
                        }
                    }
                    if (muxer != null) {
                        try {
                            muxer.release();
                        } catch (Throwable ignored) {
                        }
                    }
                }
            }
        }, "SidelineGameStoryReelEncoder").start();
    }

    private static GameState.RosterPlayer pickGameMvpPlayer(
            GameState g, List<GameState.RosterPlayer> roster) {
        String bestTag = "";
        String bestSide = g.awayScore >= g.homeScore ? "away" : "home";
        int bestPts = -1;

        java.util.Map<String, Integer> ptsByPlayer = new java.util.LinkedHashMap<>();
        java.util.Map<String, String> sideByPlayer = new java.util.LinkedHashMap<>();
        for (GameState.PlayEntry pe : g.plays) {
            if (pe.player != null && !pe.player.trim().isEmpty()) {
                String tag = pe.player.trim();
                int cur = ptsByPlayer.containsKey(tag) ? ptsByPlayer.get(tag) : 0;
                int next = cur + Math.max(1, pe.points);
                ptsByPlayer.put(tag, next);
                sideByPlayer.put(tag, pe.side);
                if (next > bestPts) {
                    bestPts = next;
                    bestTag = tag;
                    bestSide = pe.side;
                }
            }
        }

        if (!bestTag.isEmpty()) {
            if (roster != null) {
                for (GameState.RosterPlayer rp : roster) {
                    if (bestTag.toLowerCase(Locale.US).contains(rp.name.toLowerCase(Locale.US))) {
                        return rp;
                    }
                }
            }
            String name = bestTag;
            String num = "1";
            int hashIdx = bestTag.indexOf('#');
            if (hashIdx >= 0) {
                name = bestTag.substring(0, hashIdx).trim();
                num = bestTag.substring(hashIdx + 1).replaceAll("[^0-9]", "");
                if (num.isEmpty()) num = "1";
                if (name.isEmpty()) name = "Game MVP";
            }
            return new GameState.RosterPlayer(-1, name, num, "GAME MVP", "Offense", bestSide, g.levelId);
        }

        if (roster != null && !roster.isEmpty()) {
            return roster.get(0);
        }
        String winTeam = "away".equals(bestSide) ? g.awayName : g.homeName;
        return new GameState.RosterPlayer(-1, winTeam + " MVP", "1", "CAPTAIN", "Offense", bestSide, g.levelId);
    }

    private static void drawStoryReelFrame(
            Canvas c,
            int w,
            int h,
            int frame,
            int totalFrames,
            GameState g,
            FootballRulesEngine.LevelSpec lvl,
            List<Wave4ProSuite.WinProbPoint> wpSeries,
            Wave4ProSuite.AthleteCardStats mvpCard,
            Bitmap mvpPhoto) {
        int awayCol = 0xFF000000 | (g.parseAwayColor() & 0x00FFFFFF);
        int homeCol = 0xFF000000 | (g.parseHomeColor() & 0x00FFFFFF);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        // Obsidian + Dual Team Floodlight Backdrop
        p.setShader(new LinearGradient(
                0f, 0f, w, h,
                new int[] {
                    UiTheme.blendColors(awayCol, 0xFF080D14, 0.55f),
                    0xFF0A121B,
                    UiTheme.blendColors(homeCol, 0xFF080D14, 0.55f)
                },
                new float[] {0f, 0.5f, 1f},
                Shader.TileMode.CLAMP));
        c.drawRect(0f, 0f, w, h, p);
        p.setShader(null);

        // Top Story Progress Segments (Instagram/SportsCenter style 3-bar progress)
        int scene = frame < 52 ? 0 : (frame < 106 ? 1 : 2);
        float sceneFrac = scene == 0
                ? (frame / 52f)
                : (scene == 1 ? ((frame - 52) / 54f) : ((frame - 106) / 54f));
        float barW = (w - 88f) / 3f;
        for (int s = 0; s < 3; s++) {
            float bl = 32f + s * (barW + 12f);
            p.setColor(0x38FFFFFF);
            c.drawRoundRect(new RectF(bl, 28f, bl + barW, 36f), 4f, 4f, p);
            float fillFrac = s < scene ? 1f : (s == scene ? Math.min(1f, sceneFrac) : 0f);
            if (fillFrac > 0f) {
                p.setColor(0xFFFCC934);
                c.drawRoundRect(new RectF(bl, 28f, bl + barW * fillFrac, 36f), 4f, 4f, p);
            }
        }

        // Brand Header
        p.setTypeface(SANS_BOLD);
        p.setTextAlign(Paint.Align.CENTER);
        p.setTextSize(22f);
        p.setColor(0xFFFCC934);
        c.drawText("SIDELINE FAMILY  •  60-SECOND GAME STORY", w * 0.5f, 82f, p);

        if (scene == 0) {
            // SCENE 1: Kinetic Matchup & Animated Score Count-Up
            float ease = Math.min(1f, sceneFrac * 1.45f);
            p.setTypeface(COND_BOLD);
            p.setTextSize(42f);
            p.setColor(Color.WHITE);
            c.drawText(g.title.toUpperCase(Locale.US), w * 0.5f, 154f, p);

            p.setTypeface(SANS_BOLD);
            p.setTextSize(22f);
            p.setColor(0xFFB6C6D6);
            c.drawText(lvl.shortName.toUpperCase(Locale.US) + "  •  " + g.getPeriodFullLabel(), w * 0.5f, 192f, p);

            // Away Slash Card
            RectF awBox = new RectF(46f, 250f, w - 46f, 540f);
            p.setColor(UiTheme.blendColors(awayCol, 0xFF0E1722, 0.25f));
            c.drawRoundRect(awBox, 36f, 36f, p);
            ProStudioUi.drawShieldCrestDirect(
                    c, awBox.left + 28f, awBox.top + 52f, 180f, g.awayName, awayCol, g.awayLogoUrl, true);
            p.setTypeface(COND_BOLD);
            p.setTextAlign(Paint.Align.LEFT);
            p.setTextSize(44f);
            p.setColor(Color.WHITE);
            c.drawText(shortUpper(g.awayName, 12), awBox.left + 228f, awBox.top + 115f, p);
            p.setFontFeatureSettings("tnum");
            p.setTextSize(116f);
            int dispAw = Math.round(g.awayScore * ease);
            c.drawText(String.valueOf(dispAw), awBox.left + 228f, awBox.top + 235f, p);

            // Home Slash Card
            RectF hmBox = new RectF(46f, 590f, w - 46f, 880f);
            p.setColor(UiTheme.blendColors(homeCol, 0xFF0E1722, 0.25f));
            c.drawRoundRect(hmBox, 36f, 36f, p);
            ProStudioUi.drawShieldCrestDirect(
                    c, hmBox.left + 28f, hmBox.top + 52f, 180f, g.homeName, homeCol, g.homeLogoUrl, true);
            p.setTextSize(44f);
            c.drawText(shortUpper(g.homeName, 12), hmBox.left + 228f, hmBox.top + 115f, p);
            p.setTextSize(116f);
            int dispHm = Math.round(g.homeScore * ease);
            c.drawText(String.valueOf(dispHm), hmBox.left + 228f, hmBox.top + 235f, p);
        } else if (scene == 1) {
            // SCENE 2: Animated Win-Probability Curve & Top 3 Plays
            p.setTypeface(COND_BOLD);
            p.setTextAlign(Paint.Align.CENTER);
            p.setTextSize(44f);
            p.setColor(Color.WHITE);
            c.drawText("WIN PROBABILITY & KEY DRIVES", w * 0.5f, 152f, p);

            RectF chartBox = new RectF(44f, 190f, w - 44f, 560f);
            p.setColor(0xE60D1620);
            c.drawRoundRect(chartBox, 30f, 30f, p);

            float midY = chartBox.centerY();
            p.setColor(0x36FFFFFF);
            p.setStrokeWidth(2f);
            c.drawLine(chartBox.left + 24f, midY, chartBox.right - 24f, midY, p);

            int totalPts = wpSeries.size();
            int visiblePts = Math.max(2, Math.min(totalPts, Math.round(totalPts * Math.min(1f, sceneFrac * 1.25f))));
            if (totalPts >= 2) {
                Path wpPath = new Path();
                float plotW = chartBox.width() - 48f;
                float plotH = chartBox.height() - 64f;
                float lastX = chartBox.left + 24f;
                float lastY = midY;
                for (int i = 0; i < visiblePts; i++) {
                    Wave4ProSuite.WinProbPoint pt = wpSeries.get(i);
                    float x = chartBox.left + 24f + (i / (float) (totalPts - 1)) * plotW;
                    float y = chartBox.top + 32f + pt.homeWinProb() * plotH;
                    if (i == 0) wpPath.moveTo(x, y);
                    else wpPath.lineTo(x, y);
                    lastX = x;
                    lastY = y;
                }
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(7f);
                p.setColor(0xFFFCC934);
                c.drawPath(wpPath, p);
                p.setStyle(Paint.Style.FILL);
                c.drawCircle(lastX, lastY, 10f, p);
            }

            // Top 3 Scoring / Big Plays Cards
            float py = 600f;
            int shown = 0;
            for (GameState.PlayEntry pe : g.plays) {
                if (shown >= 3) break;
                if (pe.points <= 0 && g.plays.size() > 3) continue;
                RectF pr = new RectF(44f, py, w - 44f, py + 118f);
                p.setColor(0xDF111C28);
                c.drawRoundRect(pr, 24f, 24f, p);
                p.setColor("home".equals(pe.side) ? homeCol : awayCol);
                c.drawRoundRect(new RectF(pr.left, pr.top, pr.left + 14f, pr.bottom), 12f, 12f, p);

                p.setTypeface(SANS_BOLD);
                p.setTextAlign(Paint.Align.LEFT);
                p.setTextSize(22f);
                p.setColor(0xFFFCC934);
                c.drawText(pe.periodLabel + " " + pe.time + "  •  " + pe.teamName.toUpperCase(Locale.US), pr.left + 32f, pr.top + 42f, p);

                p.setTypeface(COND_BOLD);
                p.setTextSize(32f);
                p.setColor(Color.WHITE);
                String headline = pe.label + (pe.player.isEmpty() ? "" : (" — " + pe.player))
                        + "  (" + pe.awayScore + "–" + pe.homeScore + ")";
                if (headline.length() > 34) headline = headline.substring(0, 34) + "…";
                c.drawText(headline, pr.left + 32f, pr.top + 88f, p);

                py += 134f;
                shown++;
            }
        } else {
            // SCENE 3: Shimmering Holographic Foil MVP Trading Card Spotlight
            p.setTypeface(COND_BOLD);
            p.setTextAlign(Paint.Align.CENTER);
            p.setTextSize(42f);
            p.setColor(0xFFFCC934);
            c.drawText("★  PLAYER OF THE GAME  ★", w * 0.5f, 144f, p);

            int cardW = 540;
            int cardH = 760;
            c.save();
            c.translate((w - cardW) * 0.5f, 174f);
            float animatedTiltX = -0.8f + (sceneFrac * 1.6f);
            Wave4ProSuite.drawCollectorFoilCardToCanvas(
                    c, cardW, cardH, mvpCard, mvpPhoto, false, animatedTiltX, -0.15f);
            c.restore();
        }

        // Persistent Lower-Third Scorebug Footer across all 3 scenes
        BroadcastHighlightRecorder.drawBurnedScorebugOverlay(c, w, h, g, false, false, false);
    }

    private static String shortUpper(String s, int max) {
        if (s == null) return "TEAM";
        String up = s.trim().toUpperCase(Locale.US);
        return up.length() <= max ? up : up.substring(0, max);
    }

    private static long[] drainStoryEncoder(
            MediaCodec encoder,
            MediaMuxer muxer,
            MediaCodec.BufferInfo info,
            int trackIdx,
            boolean started,
            long sampleIdx,
            int fps,
            boolean eos) {
        long frameUs = 1_000_000L / fps;
        int spins = 0;
        while (spins < 50) {
            spins++;
            int outIdx = encoder.dequeueOutputBuffer(info, eos ? 10_000L : 0L);
            if (outIdx == MediaCodec.INFO_TRY_AGAIN_LATER) {
                if (!eos) break;
            } else if (outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                if (!started) {
                    trackIdx = muxer.addTrack(encoder.getOutputFormat());
                    muxer.start();
                    started = true;
                }
            } else if (outIdx >= 0) {
                ByteBuffer buf = encoder.getOutputBuffer(outIdx);
                if (buf != null) {
                    if ((info.flags & MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) {
                        info.size = 0;
                    }
                    if (info.size != 0 && started) {
                        buf.position(info.offset);
                        buf.limit(info.offset + info.size);
                        info.presentationTimeUs = sampleIdx * frameUs;
                        sampleIdx++;
                        muxer.writeSampleData(trackIdx, buf, info);
                    }
                }
                encoder.releaseOutputBuffer(outIdx, false);
                if ((info.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break;
            }
        }
        return new long[] {trackIdx, started ? 1L : 0L, sampleIdx};
    }

    // =========================================================================
    // PILLAR 5: SEASON SCHEDULE, SNACK & CHAIN-GANG ROSTER + .ICS CALENDAR EXPORT
    // =========================================================================

    public static final class ScheduleWeekEntry {
        public int weekNumber;
        public String dateIso; // YYYY-MM-DD
        public String kickoffTime; // HH:mm (24h)
        public String opponentName;
        public String opponentColorHex;
        public boolean isHome;
        public String fieldLocation;
        public String snackFamily;
        public String chainGangCrew;
        public String carpoolNote;

        public ScheduleWeekEntry(
                int weekNumber,
                String dateIso,
                String kickoffTime,
                String opponentName,
                String opponentColorHex,
                boolean isHome,
                String fieldLocation,
                String snackFamily,
                String chainGangCrew,
                String carpoolNote) {
            this.weekNumber = weekNumber;
            this.dateIso = dateIso == null ? "2026-09-05" : dateIso.trim();
            this.kickoffTime = kickoffTime == null ? "10:00" : kickoffTime.trim();
            this.opponentName = opponentName == null ? "Eagles" : opponentName.trim();
            this.opponentColorHex = opponentColorHex == null ? "#1B5E3A" : opponentColorHex.trim();
            this.isHome = isHome;
            this.fieldLocation = fieldLocation == null ? "Community Stadium Turf" : fieldLocation.trim();
            this.snackFamily = snackFamily == null ? "" : snackFamily.trim();
            this.chainGangCrew = chainGangCrew == null ? "" : chainGangCrew.trim();
            this.carpoolNote = carpoolNote == null ? "" : carpoolNote.trim();
        }

        public JSONObject toJson() {
            JSONObject o = new JSONObject();
            try {
                o.put("weekNumber", weekNumber);
                o.put("dateIso", dateIso);
                o.put("kickoffTime", kickoffTime);
                o.put("opponentName", opponentName);
                o.put("opponentColorHex", opponentColorHex);
                o.put("isHome", isHome);
                o.put("fieldLocation", fieldLocation);
                o.put("snackFamily", snackFamily);
                o.put("chainGangCrew", chainGangCrew);
                o.put("carpoolNote", carpoolNote);
            } catch (Exception ignored) {
            }
            return o;
        }

        public static ScheduleWeekEntry fromJson(JSONObject o) {
            return new ScheduleWeekEntry(
                    o.optInt("weekNumber", 1),
                    o.optString("dateIso", "2026-09-05"),
                    o.optString("kickoffTime", "10:00"),
                    o.optString("opponentName", "Hawks"),
                    o.optString("opponentColorHex", "#1B5E3A"),
                    o.optBoolean("isHome", true),
                    o.optString("fieldLocation", "Main Turf Field"),
                    o.optString("snackFamily", ""),
                    o.optString("chainGangCrew", ""),
                    o.optString("carpoolNote", ""));
        }
    }

    private static boolean isLegacyAutoSeededEntry(ScheduleWeekEntry e) {
        if (e == null) return false;
        return "Martinez Family (Oranges & Water)".equals(e.snackFamily)
                || "Cole Family (Gatorade & Pretzels)".equals(e.snackFamily)
                || "Garrett Family (Fruit & Granola)".equals(e.snackFamily)
                || "Open — Tap to Assign".equals(e.snackFamily)
                || "Team Picture Day 9:00 AM".equals(e.carpoolNote);
    }

    public static List<ScheduleWeekEntry> loadSeasonSchedule(Context ctx, GameState currentGame) {
        List<ScheduleWeekEntry> out = new ArrayList<>();
        if (ctx != null) {
            try {
                String raw = ctx.getSharedPreferences(PREFS_WAVE5, Context.MODE_PRIVATE)
                        .getString(KEY_SCHEDULE_JSON, "");
                if (raw != null && !raw.isEmpty()) {
                    JSONArray arr = new JSONArray(raw);
                    boolean hadLegacy = false;
                    for (int i = 0; i < arr.length(); i++) {
                        JSONObject o = arr.optJSONObject(i);
                        if (o != null) {
                            ScheduleWeekEntry entry = ScheduleWeekEntry.fromJson(o);
                            if (isLegacyAutoSeededEntry(entry)) {
                                hadLegacy = true;
                            } else {
                                out.add(entry);
                            }
                        }
                    }
                    if (hadLegacy) {
                        saveSeasonSchedule(ctx, out);
                    }
                }
            } catch (Exception ignored) {
            }
        }
        return out;
    }

    public static void saveSeasonSchedule(Context ctx, List<ScheduleWeekEntry> entries) {
        if (ctx == null || entries == null) return;
        JSONArray arr = new JSONArray();
        for (ScheduleWeekEntry e : entries) arr.put(e.toJson());
        ctx.getSharedPreferences(PREFS_WAVE5, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_SCHEDULE_JSON, arr.toString())
                .apply();
    }

    public static String buildGroupChatDutyRosterText(
            String myTeamName, List<ScheduleWeekEntry> schedule) {
        if (schedule == null || schedule.isEmpty()) {
            return myTeamName + " — No scheduled games added yet.";
        }
        StringBuilder sb = new StringBuilder();
        sb.append("🏈 ").append(myTeamName).append(" — Season Schedule & Family Sideline Duties\n");
        for (ScheduleWeekEntry w : schedule) {
            sb.append("\n• Wk ").append(w.weekNumber).append(" (").append(w.dateIso)
                    .append(" @ ").append(w.kickoffTime).append("): ")
                    .append(w.isHome ? "vs " : "@ ").append(w.opponentName)
                    .append(" — ").append(w.fieldLocation);
            if (!w.snackFamily.isEmpty()) {
                sb.append("\n   🍊 Halftime Snacks: ").append(w.snackFamily);
            }
            if (!w.chainGangCrew.isEmpty()) {
                sb.append("\n   ⛓ Chain Gang: ").append(w.chainGangCrew);
            }
            if (!w.carpoolNote.isEmpty()) {
                sb.append("\n   🚗 Note: ").append(w.carpoolNote);
            }
        }
        return sb.toString();
    }

    public static String buildIcsCalendarContent(
            String myTeamName, String divisionName, List<ScheduleWeekEntry> schedule) {
        StringBuilder ics = new StringBuilder();
        ics.append("BEGIN:VCALENDAR\r\n");
        ics.append("VERSION:2.0\r\n");
        ics.append("PRODID:-//Sideline Family Football//Season Schedule v4.4//EN\r\n");
        ics.append("CALSCALE:GREGORIAN\r\n");
        ics.append("METHOD:PUBLISH\r\n");
        ics.append("X-WR-CALNAME:").append(escapeIcs(myTeamName + " Football")).append("\r\n");

        SimpleDateFormat utcFmt = new SimpleDateFormat("yyyyMMdd'T'HHmmss'Z'", Locale.US);
        utcFmt.setTimeZone(TimeZone.getTimeZone("UTC"));
        String dtStamp = utcFmt.format(Calendar.getInstance().getTime());

        for (ScheduleWeekEntry e : schedule) {
            String[] startEnd = computeLocalIcsTimestamps(e.dateIso, e.kickoffTime);
            String summary = "Wk " + e.weekNumber + ": "
                    + (e.isHome ? (myTeamName + " vs " + e.opponentName) : (myTeamName + " @ " + e.opponentName));
            StringBuilder desc = new StringBuilder();
            desc.append("Division: ").append(divisionName);
            if (!e.snackFamily.isEmpty()) desc.append("\\nHalftime Snacks: ").append(e.snackFamily);
            if (!e.chainGangCrew.isEmpty()) desc.append("\\nChain Gang Crew: ").append(e.chainGangCrew);
            if (!e.carpoolNote.isEmpty()) desc.append("\\nSideline Note: ").append(e.carpoolNote);
            desc.append("\\nScored with Sideline Family Football");

            ics.append("BEGIN:VEVENT\r\n");
            ics.append("UID:sideline-wk").append(e.weekNumber).append("-")
                    .append(e.dateIso.replaceAll("[^0-9]", "")).append("@sidelinefamily.com\r\n");
            ics.append("DTSTAMP:").append(dtStamp).append("\r\n");
            ics.append("DTSTART:").append(startEnd[0]).append("\r\n");
            ics.append("DTEND:").append(startEnd[1]).append("\r\n");
            ics.append("SUMMARY:").append(escapeIcs(summary)).append("\r\n");
            ics.append("LOCATION:").append(escapeIcs(e.fieldLocation)).append("\r\n");
            ics.append("DESCRIPTION:").append(desc).append("\r\n");
            ics.append("BEGIN:VALARM\r\n");
            ics.append("TRIGGER:-PT60M\r\n");
            ics.append("ACTION:DISPLAY\r\n");
            ics.append("DESCRIPTION:Football Kickoff in 60 Minutes!\r\n");
            ics.append("END:VALARM\r\n");
            ics.append("END:VEVENT\r\n");
        }
        ics.append("END:VCALENDAR\r\n");
        return ics.toString();
    }

    public static String buildCancelIcsCalendarContent(
            String myTeamName, List<ScheduleWeekEntry> currentSchedule) {
        StringBuilder ics = new StringBuilder();
        ics.append("BEGIN:VCALENDAR\r\n");
        ics.append("VERSION:2.0\r\n");
        ics.append("PRODID:-//Sideline Family Football//Calendar Cleanup v4.4//EN\r\n");
        ics.append("CALSCALE:GREGORIAN\r\n");
        ics.append("METHOD:CANCEL\r\n");

        SimpleDateFormat utcFmt = new SimpleDateFormat("yyyyMMdd'T'HHmmss'Z'", Locale.US);
        utcFmt.setTimeZone(TimeZone.getTimeZone("UTC"));
        String dtStamp = utcFmt.format(Calendar.getInstance().getTime());

        java.util.Map<String, String> uidToDate = new java.util.LinkedHashMap<>();
        if (currentSchedule != null) {
            for (ScheduleWeekEntry e : currentSchedule) {
                String ymd = e.dateIso == null ? "" : e.dateIso.replaceAll("[^0-9]", "");
                if (ymd.length() == 8) {
                    uidToDate.put("sideline-wk" + e.weekNumber + "-" + ymd + "@sidelinefamily.com", ymd);
                }
            }
        }

        // Cover every Saturday across Dec 2026 - Feb 2027 where legacy starter Weeks 1..4 exported
        Calendar cal = Calendar.getInstance();
        cal.set(2026, Calendar.DECEMBER, 5, 10, 0, 0);
        SimpleDateFormat ymdFmt = new SimpleDateFormat("yyyyMMdd", Locale.US);
        for (int s = 0; s < 12; s++) {
            String ymd = ymdFmt.format(cal.getTime());
            for (int wk = 1; wk <= 4; wk++) {
                String uid = "sideline-wk" + wk + "-" + ymd + "@sidelinefamily.com";
                if (!uidToDate.containsKey(uid)) {
                    uidToDate.put(uid, ymd);
                }
            }
            cal.add(Calendar.DAY_OF_MONTH, 7);
        }

        for (java.util.Map.Entry<String, String> entry : uidToDate.entrySet()) {
            String ymd = entry.getValue();
            ics.append("BEGIN:VEVENT\r\n");
            ics.append("UID:").append(entry.getKey()).append("\r\n");
            ics.append("SEQUENCE:99\r\n");
            ics.append("STATUS:CANCELLED\r\n");
            ics.append("DTSTAMP:").append(dtStamp).append("\r\n");
            ics.append("DTSTART:").append(ymd).append("T100000\r\n");
            ics.append("DTEND:").append(ymd).append("T114500\r\n");
            ics.append("SUMMARY:").append(escapeIcs("CANCELLED: " + myTeamName + " Schedule Event")).append("\r\n");
            ics.append("END:VEVENT\r\n");
        }
        ics.append("END:VCALENDAR\r\n");
        return ics.toString();
    }

    private static String[] computeLocalIcsTimestamps(String dateIso, String timeHm) {
        int yr = 2026;
        int mo = 12;
        int dy = 20;
        int hr = 10;
        int mn = 0;
        try {
            String[] dp = dateIso.split("-");
            if (dp.length == 3) {
                yr = Integer.parseInt(dp[0]);
                mo = Integer.parseInt(dp[1]);
                dy = Integer.parseInt(dp[2]);
            }
            String[] tp = timeHm.split(":");
            if (tp.length >= 2) {
                hr = Integer.parseInt(tp[0]);
                mn = Integer.parseInt(tp[1]);
            }
        } catch (Exception ignored) {
        }
        Calendar cal = Calendar.getInstance();
        cal.set(yr, Math.max(0, mo - 1), dy, hr, mn, 0);
        SimpleDateFormat localFmt = new SimpleDateFormat("yyyyMMdd'T'HHmmss", Locale.US);
        String start = localFmt.format(cal.getTime());
        cal.add(Calendar.MINUTE, 105);
        String end = localFmt.format(cal.getTime());
        return new String[] {start, end};
    }

    private static String escapeIcs(String raw) {
        if (raw == null) return "";
        return raw.replace("\\", "\\\\")
                .replace(";", "\\;")
                .replace(",", "\\,")
                .replace("\n", "\\n");
    }

    public static File exportSeasonScheduleIcsAndShare(
            Context ctx,
            String myTeamName,
            String divisionName,
            List<ScheduleWeekEntry> schedule) throws Exception {
        String icsText = buildIcsCalendarContent(myTeamName, divisionName, schedule);
        File dir = new File(ctx.getCacheDir(), "shares");
        if (!dir.exists()) dir.mkdirs();
        File outFile = new File(dir, "SidelineFamily-SeasonSchedule.ics");
        try (FileOutputStream fos = new FileOutputStream(outFile)) {
            fos.write(icsText.getBytes(StandardCharsets.UTF_8));
        }

        Uri uri = ApkFileProvider.getUriForSharedFile(ctx, outFile);
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/calendar");
        send.putExtra(Intent.EXTRA_STREAM, uri);
        send.putExtra(
                Intent.EXTRA_SUBJECT,
                myTeamName + " Season Football Schedule & Family Duties");
        send.putExtra(Intent.EXTRA_TEXT, buildGroupChatDutyRosterText(myTeamName, schedule));
        send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        ctx.startActivity(Intent.createChooser(send, "Import Season .ics to Google Calendar or Share"));
        return outFile;
    }

    public static File exportCancelCalendarIcsAndShare(
            Context ctx,
            String myTeamName,
            List<ScheduleWeekEntry> currentSchedule) throws Exception {
        String icsText = buildCancelIcsCalendarContent(myTeamName, currentSchedule);
        File dir = new File(ctx.getCacheDir(), "shares");
        if (!dir.exists()) dir.mkdirs();
        File outFile = new File(dir, "SidelineFamily-RemoveCalendarEvents.ics");
        try (FileOutputStream fos = new FileOutputStream(outFile)) {
            fos.write(icsText.getBytes(StandardCharsets.UTF_8));
        }

        Uri uri = ApkFileProvider.getUriForSharedFile(ctx, outFile);
        Intent openIntent = new Intent(Intent.ACTION_VIEW);
        openIntent.setDataAndType(uri, "text/calendar");
        openIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            ctx.startActivity(Intent.createChooser(openIntent, "Open in Google Calendar to Cancel Imported Events"));
        } catch (Exception fallback) {
            Intent send = new Intent(Intent.ACTION_SEND);
            send.setType("text/calendar");
            send.putExtra(Intent.EXTRA_STREAM, uri);
            send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            ctx.startActivity(Intent.createChooser(send, "Open in Google Calendar to Cancel Imported Events"));
        }
        return outFile;
    }
}
