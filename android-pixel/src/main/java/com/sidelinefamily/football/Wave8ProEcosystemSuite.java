package com.sidelinefamily.football;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.Dialog;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.animation.LinearInterpolator;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Wave 8 (v4.4.0): Ultimate Pro & Family Football Ecosystem Suite for Android 18 Google Pixel.
 * 1. Quad-Box "RedZone Command Wall" (2x2 Live 4-Game Split-Screen + Custom Mini-Turf Ball Lasers)
 * 2. My Fantasy Roster Live FPTS Tracker (PPR / Half-PPR / Standard across active NFL & NCAA slate)
 * 3. Interactive NFL 14-Team & College 12-Team CFP Playoff Bracket Simulator + 1400x960 Poster PNG
 * 4. Game Center Live Injury Wire (OUT / DOUBT / QUEST / IR), 3-Deep Depth Charts & Player FPTS
 * 5. Animated 2D "Next-Gen Playbook Motion Player" (60fps ValueAnimator + QB Read 1/2/3 Timer)
 * 6. Android 18 "My Teams ★" Live RedZone & Scoring Notification Watcher
 * 7. Athlete Recruiting & Season Highlight Scout Poster (1080x1520 Photographic Dossier + ISO QR)
 */
public final class Wave8ProEcosystemSuite {

    private static final String PREFS_NAME = "sideline_wave8_pro";
    private static final String KEY_QUAD_CSV = "quad_pinned_csv";
    private static final String KEY_FANTASY_JSON = "fantasy_starters_json";
    private static final String KEY_FANTASY_MODE = "fantasy_scoring_mode"; // ppr | half | std
    private static final String KEY_ALERTS_ON = "my_teams_alerts_on";
    private static final String KEY_BRACKET_JSON = "playoff_bracket_choices";
    private static final String KEY_BRACKET_MODE = "playoff_bracket_mode"; // NFL | CFP
    private static final String CHANNEL_MY_TEAMS = "sideline_my_teams_live_v44";

    private static final int GOLD_BG = 0xFFFCC934;
    private static final int GOLD_FG = 0xFF10161E;
    private static final int EMERALD = 0xFF50E39A;
    private static final int REDZONE_CRIMSON = 0xFFFF3B4E;

    private static final ExecutorService IO_POOL = Executors.newCachedThreadPool();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final Map<String, AlertSnap> ALERT_CACHE = new HashMap<>();
    private static final List<FantasyPlayerStat> SLATE_CACHE = new ArrayList<>();
    private static long lastSlateFetchMs = 0L;

    private static final class AlertSnap {
        final int awayScore;
        final int homeScore;
        final boolean redZone;

        AlertSnap(int a, int h, boolean rz) {
            this.awayScore = a;
            this.homeScore = h;
            this.redZone = rz;
        }
    }

    public static final class FantasyPlayerStat {
        public String athleteId = "";
        public String name = "";
        public String jersey = "";
        public String position = "FLEX";
        public String teamAbbrev = "";
        public String league = "nfl";
        public String headshotUrl = "";
        public String statSummary = "";
        public String matchup = "";
        public boolean isRedZone = false;
        public boolean isLive = false;
        public float fptsStd = 0f;
        public float fptsHalf = 0f;
        public float fptsPpr = 0f;

        public float pointsForMode(String mode) {
            if ("std".equals(mode)) return fptsStd;
            if ("half".equals(mode)) return fptsHalf;
            return fptsPpr;
        }
    }

    public static final class BracketSeed {
        public final int seed;
        public final String abbrev;
        public final String name;
        public final String record;
        public final String logoUrl;
        public final int colorInt;

        public BracketSeed(int seed, String abbrev, String name, String record, String logoUrl, int colorInt) {
            this.seed = seed;
            this.abbrev = abbrev;
            this.name = name;
            this.record = record;
            this.logoUrl = logoUrl == null ? "" : logoUrl;
            this.colorInt = colorInt;
        }
    }

    public static final class BracketMatch {
        public final String slotKey;
        public final BracketSeed teamA;
        public final BracketSeed teamB;
        public final BracketSeed winner;

        public BracketMatch(String slotKey, BracketSeed teamA, BracketSeed teamB, BracketSeed winner) {
            this.slotKey = slotKey;
            this.teamA = teamA;
            this.teamB = teamB;
            this.winner = winner;
        }
    }

    private Wave8ProEcosystemSuite() {}

    // =========================================================================
    // 1. QUAD-BOX "REDZONE COMMAND WALL" (2x2 LIVE 4-GAME MULTIVIEW)
    // =========================================================================
    public static List<String> loadQuadPinnedKeys(Context ctx) {
        List<String> list = new ArrayList<>();
        String csv = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_QUAD_CSV, "");
        if (csv != null && !csv.isEmpty()) {
            for (String p : csv.split(",")) {
                String c = p.trim();
                if (!c.isEmpty() && !list.contains(c)) list.add(c);
            }
        }
        return list;
    }

    public static boolean isQuadPinned(Context ctx, String league, String eventId) {
        return loadQuadPinnedKeys(ctx).contains(league + ":" + eventId);
    }

    public static boolean toggleQuadPin(Context ctx, String league, String eventId) {
        String key = league + ":" + eventId;
        List<String> list = loadQuadPinnedKeys(ctx);
        boolean added;
        if (list.contains(key)) {
            list.remove(key);
            added = false;
        } else {
            if (list.size() >= 4) list.remove(list.size() - 1);
            list.add(0, key);
            added = true;
        }
        StringBuilder sb = new StringBuilder();
        for (String item : list) {
            if (sb.length() > 0) sb.append(",");
            sb.append(item);
        }
        ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_QUAD_CSV, sb.toString())
                .apply();
        return added;
    }

    public static void buildQuadBoxWallSection(
            final Activity activity,
            final UiTheme theme,
            LinearLayout contentColumn,
            final List<EspnRosterClient.LiveScoreboardGame> allGames,
            final Wave7LiveHubSuite.LiveHubController hubCtrl,
            final Wave7LiveHubSuite.HubCallbacks callbacks) {

        LinearLayout header = new LinearLayout(activity);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setPadding(dp(activity, 14), dp(activity, 11), dp(activity, 14), dp(activity, 11));
        header.setBackground(UiTheme.roundedShape(activity, 0xE60B131E, 18f, 0x55FCC934, 1f));
        TextView k = makeText(activity, "2×2 MULTIVIEW  •  AUTO REDZONE STROBE", 10f, GOLD_BG, true);
        ProStudioUi.applyMicroLabel(k);
        header.addView(k);
        TextView sub = makeText(
                activity,
                "Tap 4-Up on any Live Score card to pin custom games into Cameras 1–4",
                11.5f,
                theme.textSecondary,
                false);
        header.addView(sub);
        contentColumn.addView(header);
        contentColumn.addView(spaceV(activity, 10));

        List<EspnRosterClient.LiveScoreboardGame> quad = selectQuadGames(activity, allGames);
        if (quad.isEmpty()) {
            LinearLayout empty = new LinearLayout(activity);
            empty.setPadding(dp(activity, 16), dp(activity, 16), dp(activity, 16), dp(activity, 16));
            empty.setBackground(UiTheme.roundedShape(activity, theme.glassCardBg, 20f, theme.glassRimStroke, 1f));
            empty.addView(makeText(activity, "Loading 4-game Quad-Box RedZone feeds...", 13f, theme.textSecondary, false));
            contentColumn.addView(empty);
            return;
        }

        // 2x2 Grid (2 rows of 2 columns)
        for (int r = 0; r < quad.size(); r += 2) {
            LinearLayout row = new LinearLayout(activity);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.addView(
                    buildQuadCameraCard(activity, theme, quad.get(r), r + 1, hubCtrl, callbacks),
                    new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            if (r + 1 < quad.size()) {
                row.addView(spaceH(activity, 8));
                row.addView(
                        buildQuadCameraCard(activity, theme, quad.get(r + 1), r + 2, hubCtrl, callbacks),
                        new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            }
            contentColumn.addView(row);
            contentColumn.addView(spaceV(activity, 8));
        }
    }

    private static List<EspnRosterClient.LiveScoreboardGame> selectQuadGames(
            Context ctx, List<EspnRosterClient.LiveScoreboardGame> allGames) {
        List<EspnRosterClient.LiveScoreboardGame> out = new ArrayList<>();
        Set<String> used = new HashSet<>();
        List<String> pinned = loadQuadPinnedKeys(ctx);

        for (String pk : pinned) {
            for (EspnRosterClient.LiveScoreboardGame g : allGames) {
                String k = g.league + ":" + g.eventId;
                if (pk.equals(k) && !used.contains(k)) {
                    out.add(g);
                    used.add(k);
                    break;
                }
            }
        }

        List<EspnRosterClient.LiveScoreboardGame> sorted = new ArrayList<>(allGames);
        Collections.sort(sorted, new Comparator<EspnRosterClient.LiveScoreboardGame>() {
            @Override
            public int compare(EspnRosterClient.LiveScoreboardGame a, EspnRosterClient.LiveScoreboardGame b) {
                boolean af = Wave7LiveHubSuite.isFavoriteTeam(ctx, a.league, a.awayAbbrev)
                        || Wave7LiveHubSuite.isFavoriteTeam(ctx, a.league, a.homeAbbrev);
                boolean bf = Wave7LiveHubSuite.isFavoriteTeam(ctx, b.league, b.awayAbbrev)
                        || Wave7LiveHubSuite.isFavoriteTeam(ctx, b.league, b.homeAbbrev);
                if (a.isRedZone != b.isRedZone) return a.isRedZone ? -1 : 1;
                boolean al = "in".equals(a.state);
                boolean bl = "in".equals(b.state);
                if (al != bl) return al ? -1 : 1;
                if (af != bf) return af ? -1 : 1;
                return 0;
            }
        });

        for (EspnRosterClient.LiveScoreboardGame g : sorted) {
            if (out.size() >= 4) break;
            String k = g.league + ":" + g.eventId;
            if (!used.contains(k)) {
                out.add(g);
                used.add(k);
            }
        }
        return out;
    }

    private static View buildQuadCameraCard(
            final Activity activity,
            final UiTheme theme,
            final EspnRosterClient.LiveScoreboardGame g,
            int camNum,
            final Wave7LiveHubSuite.LiveHubController hubCtrl,
            final Wave7LiveHubSuite.HubCallbacks callbacks) {
        boolean isLive = "in".equals(g.state);
        LinearLayout card = new LinearLayout(activity);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(activity, 11), dp(activity, 10), dp(activity, 11), dp(activity, 10));
        card.setBackground(UiTheme.roundedShape(
                activity,
                0xF0091019,
                18f,
                g.isRedZone ? REDZONE_CRIMSON : theme.glassRimStroke,
                g.isRedZone ? 1.8f : 1f));

        LinearLayout top = new LinearLayout(activity);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView camPill = makePill(activity, "CAM " + camNum, 0x33FCC934, GOLD_BG, 9.2f);
        top.addView(camPill);
        top.addView(spaceH(activity, 4));
        if (g.isRedZone) {
            top.addView(makePill(activity, "RZ", REDZONE_CRIMSON, Color.WHITE, 9.2f));
        } else if (isLive) {
            top.addView(makePill(activity, "LIVE", 0x3350E39A, EMERALD, 9.2f));
        }
        View flex = new View(activity);
        top.addView(flex, new LinearLayout.LayoutParams(0, 1, 1f));
        TextView st = makeText(activity, g.statusDetail, 9.5f, GOLD_BG, true);
        st.setMaxLines(1);
        st.setEllipsize(TextUtils.TruncateAt.END);
        top.addView(st);
        card.addView(top);
        card.addView(spaceV(activity, 7));

        int awayCol = parseHex(g.awayColorHex, 0xFFC44D21);
        int homeCol = parseHex(g.homeColorHex, 0xFF1B5E3A);
        card.addView(buildCompactTeamLine(
                activity, g.awayAbbrev, awayCol, g.awayLogoUrl,
                "pre".equals(g.state) ? "—" : String.valueOf(g.awayScore),
                isLive && "away".equals(g.possessionSide)));
        card.addView(spaceV(activity, 5));
        card.addView(buildCompactTeamLine(
                activity, g.homeAbbrev, homeCol, g.homeLogoUrl,
                "pre".equals(g.state) ? "—" : String.valueOf(g.homeScore),
                isLive && "home".equals(g.possessionSide)));
        card.addView(spaceV(activity, 7));

        // Custom Mini-Turf Ball Laser Bar
        MiniTurfLaserView miniTurf = new MiniTurfLaserView(
                activity,
                Math.max(4, Math.min(96, g.ballOn100)),
                "home".equals(g.possessionSide) ? homeCol : awayCol,
                g.isRedZone);
        card.addView(miniTurf, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(activity, 13)));

        String sit = isLive
                ? (g.down + " & " + g.yardsToGo + (g.possessionText.isEmpty() ? "" : (" • " + g.possessionText)))
                : (g.broadcast.isEmpty() ? g.league.toUpperCase(Locale.US) : g.broadcast);
        TextView sitTv = makeText(activity, sit, 9.5f, 0xCCFFFFFF, true);
        sitTv.setMaxLines(1);
        sitTv.setEllipsize(TextUtils.TruncateAt.END);
        card.addView(spaceV(activity, 4));
        card.addView(sitTv);
        card.addView(spaceV(activity, 7));

        LinearLayout acts = new LinearLayout(activity);
        acts.setOrientation(LinearLayout.HORIZONTAL);
        TextView bGc = makePill(activity, "Center", 0x22FFFFFF, Color.WHITE, 10f);
        bGc.setGravity(Gravity.CENTER);
        bGc.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                hubCtrl.showGameCenterBottomSheet(g, theme);
            }
        });
        acts.addView(bGc, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        acts.addView(spaceH(activity, 5));

        TextView bMir = makePill(activity, "Mirror", GOLD_BG, GOLD_FG, 10f);
        bMir.setGravity(Gravity.CENTER);
        bMir.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                callbacks.onMirrorLiveGame(g);
            }
        });
        acts.addView(bMir, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        card.addView(acts);

        card.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                hubCtrl.showGameCenterBottomSheet(g, theme);
            }
        });
        return card;
    }

    private static View buildCompactTeamLine(
            Context ctx, String abbr, int col, String logo, String score, boolean hasBall) {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        ProStudioUi.TeamCrestView crest = new ProStudioUi.TeamCrestView(ctx);
        crest.bindTeam(abbr, col, logo, hasBall);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(ctx, 21), dp(ctx, 21));
        lp.rightMargin = dp(ctx, 6);
        row.addView(crest, lp);

        TextView nm = makeText(ctx, abbr + (hasBall ? " ●" : ""), 13.5f, Color.WHITE, true);
        ProStudioUi.applyTabularDisplay(nm, 0.02f);
        row.addView(nm, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView sc = makeText(ctx, score, 18f, Color.WHITE, true);
        ProStudioUi.applyTabularDisplay(sc, -0.01f);
        row.addView(sc);
        return row;
    }

    private static final class MiniTurfLaserView extends View {
        private final int ballPct;
        private final int puckColor;
        private final boolean redZone;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();

        MiniTurfLaserView(Context ctx, int ballPct, int puckColor, boolean redZone) {
            super(ctx);
            this.ballPct = ballPct;
            this.puckColor = puckColor;
            this.redZone = redZone;
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float w = getWidth();
            float h = getHeight();
            rect.set(0, 1, w, h - 1);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xFF15452C);
            canvas.drawRoundRect(rect, h / 2f, h / 2f, paint);

            // Red zone shading inside 20s
            paint.setColor(redZone ? 0x66FF3B4E : 0x38FF3B4E);
            canvas.drawRect(0, 1, w * 0.2f, h - 1, paint);
            canvas.drawRect(w * 0.8f, 1, w, h - 1, paint);

            // Midfield 50-yd marker
            paint.setColor(0x66FFFFFF);
            canvas.drawRect(w * 0.5f - 1f, 1, w * 0.5f + 1f, h - 1, paint);

            // Ball puck
            float cx = Math.max(h * 0.5f, Math.min(w - h * 0.5f, (ballPct / 100f) * w));
            float cy = h * 0.5f;
            paint.setColor(Color.WHITE);
            canvas.drawCircle(cx, cy, h * 0.44f, paint);
            paint.setColor(puckColor);
            canvas.drawCircle(cx, cy, h * 0.30f, paint);
        }
    }

    // =========================================================================
    // 2. MY FANTASY ROSTER LIVE FPTS TRACKER (PPR / HALF-PPR / STANDARD)
    // =========================================================================
    public static String getFantasyMode(Context ctx) {
        return ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_FANTASY_MODE, "ppr");
    }

    public static void setFantasyMode(Context ctx, String mode) {
        ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_FANTASY_MODE, mode)
                .apply();
    }

    public static List<FantasyPlayerStat> loadSavedFantasyStarters(Context ctx) {
        List<FantasyPlayerStat> out = new ArrayList<>();
        String raw = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_FANTASY_JSON, "[]");
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                FantasyPlayerStat p = new FantasyPlayerStat();
                p.athleteId = o.optString("athleteId", "");
                p.name = o.optString("name", "");
                p.jersey = o.optString("jersey", "");
                p.position = o.optString("position", "FLEX");
                p.teamAbbrev = o.optString("teamAbbrev", "");
                p.league = o.optString("league", "nfl");
                p.headshotUrl = o.optString("headshotUrl", "");
                if (!p.name.isEmpty()) out.add(p);
            }
        } catch (Exception ignored) {
        }
        return out;
    }

    public static boolean isFantasyStarter(Context ctx, String teamAbbrev, String name) {
        String target = (teamAbbrev + ":" + name).toLowerCase(Locale.US);
        for (FantasyPlayerStat s : loadSavedFantasyStarters(ctx)) {
            if ((s.teamAbbrev + ":" + s.name).toLowerCase(Locale.US).equals(target)) return true;
        }
        return false;
    }

    public static boolean toggleFantasyStarter(Context ctx, FantasyPlayerStat item) {
        List<FantasyPlayerStat> list = loadSavedFantasyStarters(ctx);
        String target = (item.teamAbbrev + ":" + item.name).toLowerCase(Locale.US);
        int found = -1;
        for (int i = 0; i < list.size(); i++) {
            if ((list.get(i).teamAbbrev + ":" + list.get(i).name)
                    .toLowerCase(Locale.US).equals(target)) {
                found = i;
                break;
            }
        }
        boolean added;
        if (found >= 0) {
            list.remove(found);
            added = false;
        } else {
            if (list.size() >= 16) list.remove(list.size() - 1);
            list.add(item);
            added = true;
        }
        JSONArray arr = new JSONArray();
        for (FantasyPlayerStat s : list) {
            try {
                JSONObject o = new JSONObject();
                o.put("athleteId", s.athleteId);
                o.put("name", s.name);
                o.put("jersey", s.jersey);
                o.put("position", s.position);
                o.put("teamAbbrev", s.teamAbbrev);
                o.put("league", s.league);
                o.put("headshotUrl", s.headshotUrl);
                arr.put(o);
            } catch (Exception ignored) {
            }
        }
        ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_FANTASY_JSON, arr.toString())
                .apply();
        return added;
    }

    public static void refreshFantasySlateAsync(
            final List<EspnRosterClient.LiveScoreboardGame> liveGames,
            final Runnable onDone) {
        if (System.currentTimeMillis() - lastSlateFetchMs < 24000L && !SLATE_CACHE.isEmpty()) {
            if (onDone != null) onDone.run();
            return;
        }
        IO_POOL.execute(new Runnable() {
            @Override
            public void run() {
                List<FantasyPlayerStat> parsed = new ArrayList<>();
                try {
                    JSONObject cloud = EspnRosterClient.getJson(
                            "https://sideline-family.cloud.run/api/football-hub/fantasy-slate");
                    JSONArray arr = cloud.optJSONArray("players");
                    if (arr != null) {
                        for (int i = 0; i < arr.length(); i++) {
                            JSONObject o = arr.optJSONObject(i);
                            if (o == null) continue;
                            FantasyPlayerStat fp = new FantasyPlayerStat();
                            fp.athleteId = o.optString("athleteId", "");
                            fp.name = o.optString("name", "");
                            fp.jersey = o.optString("jersey", "");
                            fp.position = o.optString("position", "FLEX");
                            fp.teamAbbrev = o.optString("teamAbbrev", "");
                            fp.league = o.optString("league", "nfl");
                            fp.headshotUrl = o.optString("headshot", "");
                            fp.statSummary = o.optString("statSummary", "");
                            fp.matchup = o.optString("matchup", "");
                            fp.isRedZone = o.optBoolean("isRedZone", false);
                            fp.isLive = o.optBoolean("isLive", false);
                            fp.fptsStd = (float) o.optDouble("fptsStd", 0);
                            fp.fptsHalf = (float) o.optDouble("fptsHalf", 0);
                            fp.fptsPpr = (float) o.optDouble("fptsPpr", 0);
                            if (!fp.name.isEmpty()) parsed.add(fp);
                        }
                    }
                } catch (Exception ignored) {
                }

                // Direct ESPN fallback if Cloud Run slate empty
                if (parsed.isEmpty() && liveGames != null) {
                    int checked = 0;
                    for (EspnRosterClient.LiveScoreboardGame g : liveGames) {
                        if ("pre".equals(g.state)) continue;
                        if (checked >= 6) break;
                        checked++;
                        try {
                            JSONObject sum = EspnRosterClient.getJson(
                                    "https://site.api.espn.com/apis/site/v2/sports/football/"
                                            + g.league + "/summary?event=" + g.eventId);
                            parsed.addAll(extractBoxFantasyPlayersFromEspnSummary(sum, g));
                        } catch (Exception ignored) {
                        }
                    }
                }

                synchronized (SLATE_CACHE) {
                    SLATE_CACHE.clear();
                    SLATE_CACHE.addAll(parsed);
                    lastSlateFetchMs = System.currentTimeMillis();
                }
                if (onDone != null) {
                    MAIN.post(onDone);
                }
            }
        });
    }

    public static List<FantasyPlayerStat> extractBoxFantasyPlayersFromEspnSummary(
            JSONObject sum, EspnRosterClient.LiveScoreboardGame g) {
        Map<String, float[]> numsMap = new LinkedHashMap<>();
        Map<String, FantasyPlayerStat> metaMap = new LinkedHashMap<>();
        JSONObject box = sum != null ? sum.optJSONObject("boxscore") : null;
        JSONArray playersBlocks = box != null ? box.optJSONArray("players") : null;
        if (playersBlocks == null) return new ArrayList<>();

        for (int b = 0; b < playersBlocks.length(); b++) {
            JSONObject tb = playersBlocks.optJSONObject(b);
            if (tb == null) continue;
            JSONObject tm = tb.optJSONObject("team");
            String tAbbr = tm != null ? tm.optString("abbreviation", "") : "";
            JSONArray statGroups = tb.optJSONArray("statistics");
            if (statGroups == null) continue;

            for (int s = 0; s < statGroups.length(); s++) {
                JSONObject grp = statGroups.optJSONObject(s);
                if (grp == null) continue;
                String cat = grp.optString("name", "").toLowerCase(Locale.US);
                JSONArray aths = grp.optJSONArray("athletes");
                if (aths == null) continue;

                for (int a = 0; a < aths.length(); a++) {
                    JSONObject entry = aths.optJSONObject(a);
                    JSONObject ath = entry != null ? entry.optJSONObject("athlete") : null;
                    if (ath == null) continue;
                    String name = ath.optString("displayName", ath.optString("shortName", "")).trim();
                    if (name.isEmpty()) continue;
                    String key = tAbbr + ":" + ath.optString("id", name);
                    if (!metaMap.containsKey(key)) {
                        FantasyPlayerStat fp = new FantasyPlayerStat();
                        fp.athleteId = ath.optString("id", "");
                        fp.name = name;
                        fp.jersey = ath.optString("jersey", "");
                        JSONObject posObj = ath.optJSONObject("position");
                        fp.position = posObj != null ? posObj.optString("abbreviation", "ATH") : "ATH";
                        fp.teamAbbrev = tAbbr;
                        fp.league = g.league;
                        fp.headshotUrl = EspnRosterClient.extractHeadshotUrl(ath, g.league);
                        fp.matchup = g.awayAbbrev + " " + g.awayScore + "-" + g.homeScore + " " + g.homeAbbrev;
                        fp.isRedZone = g.isRedZone;
                        fp.isLive = "in".equals(g.state);
                        metaMap.put(key, fp);
                        // [0]=passYds,[1]=passTD,[2]=int,[3]=rushYds,[4]=rushTD,[5]=rec,[6]=recYds,[7]=recTD,[8]=tkl,[9]=sack,[10]=fg
                        numsMap.put(key, new float[11]);
                    }
                    float[] st = numsMap.get(key);
                    JSONArray vals = entry.optJSONArray("stats");
                    if (vals == null) continue;
                    if (cat.contains("pass")) {
                        st[0] += parseStatCell(vals, 1);
                        st[1] += parseStatCell(vals, 3);
                        st[2] += parseStatCell(vals, 4);
                    } else if (cat.contains("rush")) {
                        st[3] += parseStatCell(vals, 1);
                        st[4] += parseStatCell(vals, 3);
                    } else if (cat.contains("rec")) {
                        st[5] += parseStatCell(vals, 0);
                        st[6] += parseStatCell(vals, 1);
                        st[7] += parseStatCell(vals, 3);
                    } else if (cat.contains("def")) {
                        st[8] += parseStatCell(vals, 0);
                        st[9] += parseStatCell(vals, 2);
                    } else if (cat.contains("kick")) {
                        st[10] += parseStatCell(vals, 0);
                    }
                }
            }
        }

        List<FantasyPlayerStat> out = new ArrayList<>();
        for (Map.Entry<String, FantasyPlayerStat> e : metaMap.entrySet()) {
            FantasyPlayerStat fp = e.getValue();
            float[] n = numsMap.get(e.getKey());
            float base = n[0] * 0.04f + n[1] * 4f - n[2] * 2f
                    + n[3] * 0.1f + n[4] * 6f
                    + n[6] * 0.1f + n[7] * 6f
                    + n[8] * 0.4f + n[9] * 2f + n[10] * 3f;
            fp.fptsStd = Math.round(base * 10f) / 10f;
            fp.fptsHalf = Math.round((base + n[5] * 0.5f) * 10f) / 10f;
            fp.fptsPpr = Math.round((base + n[5] * 1.0f) * 10f) / 10f;

            List<String> parts = new ArrayList<>();
            if (n[0] > 0 || n[1] > 0) parts.add(((int) n[0]) + " PYD • " + ((int) n[1]) + " PTD");
            if (n[3] > 0 || n[4] > 0) parts.add(((int) n[3]) + " RYD • " + ((int) n[4]) + " RTD");
            if (n[5] > 0 || n[6] > 0 || n[7] > 0) {
                parts.add(((int) n[5]) + " REC • " + ((int) n[6]) + " YDS • " + ((int) n[7]) + " TD");
            }
            if (parts.isEmpty() && (n[8] > 0 || n[9] > 0)) {
                parts.add(((int) n[8]) + " TKL" + (n[9] > 0 ? (" • " + n[9] + " SCK") : ""));
            }
            if (parts.isEmpty() && n[10] > 0) parts.add(((int) n[10]) + " FG");
            fp.statSummary = parts.isEmpty() ? fp.position : TextUtils.join("  |  ", parts);

            if (fp.fptsPpr != 0f || n[0] > 0 || n[3] > 0 || n[5] > 0) {
                out.add(fp);
            }
        }
        Collections.sort(out, new Comparator<FantasyPlayerStat>() {
            @Override
            public int compare(FantasyPlayerStat a, FantasyPlayerStat b) {
                return Float.compare(b.fptsPpr, a.fptsPpr);
            }
        });
        return out;
    }

    private static float parseStatCell(JSONArray arr, int idx) {
        if (arr == null || idx < 0 || idx >= arr.length()) return 0f;
        String raw = arr.optString(idx, "0");
        if (raw.contains("/")) raw = raw.split("/")[0];
        raw = raw.replaceAll("[^0-9.-]", "");
        if (raw.isEmpty()) return 0f;
        try {
            return Float.parseFloat(raw);
        } catch (Exception e) {
            return 0f;
        }
    }

    public static void buildMyFantasySection(
            final Activity activity,
            final UiTheme theme,
            LinearLayout contentColumn,
            final List<EspnRosterClient.LiveScoreboardGame> liveGames,
            final Wave7LiveHubSuite.HubCallbacks callbacks) {

        final String mode = getFantasyMode(activity);
        List<FantasyPlayerStat> starters = loadSavedFantasyStarters(activity);
        List<FantasyPlayerStat> slateSnapshot;
        synchronized (SLATE_CACHE) {
            slateSnapshot = new ArrayList<>(SLATE_CACHE);
        }
        if (slateSnapshot.isEmpty()) {
            refreshFantasySlateAsync(liveGames, new Runnable() {
                @Override
                public void run() {
                    callbacks.onRequestReRender();
                }
            });
        }

        float totalPts = 0f;
        for (FantasyPlayerStat st : starters) {
            for (FantasyPlayerStat lp : slateSnapshot) {
                if ((!st.athleteId.isEmpty() && st.athleteId.equals(lp.athleteId))
                        || (st.name.equalsIgnoreCase(lp.name)
                                && (st.teamAbbrev.isEmpty() || st.teamAbbrev.equalsIgnoreCase(lp.teamAbbrev)))) {
                    st.fptsStd = lp.fptsStd;
                    st.fptsHalf = lp.fptsHalf;
                    st.fptsPpr = lp.fptsPpr;
                    st.statSummary = lp.statSummary;
                    st.matchup = lp.matchup;
                    st.isRedZone = lp.isRedZone;
                    if (st.headshotUrl.isEmpty()) st.headshotUrl = lp.headshotUrl;
                    break;
                }
            }
            totalPts += st.pointsForMode(mode);
        }

        // Hero Fantasy Scoreboard Banner
        LinearLayout hero = new LinearLayout(activity);
        hero.setOrientation(LinearLayout.VERTICAL);
        hero.setPadding(dp(activity, 16), dp(activity, 14), dp(activity, 16), dp(activity, 14));
        hero.setBackground(UiTheme.roundedShape(activity, 0xEE0B1E18, 22f, 0x6650E39A, 1.3f));

        TextView k = makeText(
                activity,
                "MY FANTASY STARTERS  •  " + starters.size() + " ROSTERED",
                10f,
                GOLD_BG,
                true);
        ProStudioUi.applyMicroLabel(k);
        hero.addView(k);

        TextView totTv = makeText(
                activity,
                String.format(Locale.US, "%.1f FPTS", totalPts),
                30f,
                EMERALD,
                true);
        ProStudioUi.applyTabularDisplay(totTv, 0f);
        hero.addView(totTv);
        hero.addView(spaceV(activity, 8));

        LinearLayout modeRow = new LinearLayout(activity);
        modeRow.setOrientation(LinearLayout.HORIZONTAL);
        String[][] modes = {{"ppr", "FULL PPR"}, {"half", "HALF-PPR"}, {"std", "STANDARD"}};
        for (int i = 0; i < modes.length; i++) {
            final String mKey = modes[i][0];
            boolean sel = mKey.equals(mode);
            if (i > 0) modeRow.addView(spaceH(activity, 6));
            TextView mp = makePill(
                    activity,
                    modes[i][1],
                    sel ? GOLD_BG : 0x33FFFFFF,
                    sel ? GOLD_FG : Color.WHITE,
                    10.5f);
            mp.setGravity(Gravity.CENTER);
            mp.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    setFantasyMode(activity, mKey);
                    callbacks.onRequestReRender();
                }
            });
            modeRow.addView(mp, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        }
        hero.addView(modeRow);
        contentColumn.addView(hero);
        contentColumn.addView(spaceV(activity, 12));

        // My Rostered Starters Card
        LinearLayout myCard = new LinearLayout(activity);
        myCard.setOrientation(LinearLayout.VERTICAL);
        myCard.setPadding(dp(activity, 14), dp(activity, 12), dp(activity, 14), dp(activity, 12));
        myCard.setBackground(UiTheme.roundedShape(activity, theme.glassCardBg, 22f, theme.glassRimStroke, 1f));
        TextView kMy = makeText(activity, "ACTIVE FANTASY LINEUP (" + starters.size() + ")", 10.5f, GOLD_BG, true);
        ProStudioUi.applyMicroLabel(kMy);
        myCard.addView(kMy);
        myCard.addView(spaceV(activity, 8));

        if (starters.isEmpty()) {
            myCard.addView(makeText(
                    activity,
                    "Tap + Add on any live top scorer below (or inside any Game Center's Fantasy FPTS tab) to track your whole lineup here.",
                    12.5f,
                    theme.textSecondary,
                    false));
        } else {
            for (final FantasyPlayerStat st : starters) {
                myCard.addView(buildFantasyPlayerRow(activity, theme, st, mode, true, callbacks));
                myCard.addView(spaceV(activity, 6));
            }
        }
        contentColumn.addView(myCard);
        contentColumn.addView(spaceV(activity, 12));

        // Live Slate Top Fantasy Scorers Pool
        LinearLayout poolCard = new LinearLayout(activity);
        poolCard.setOrientation(LinearLayout.VERTICAL);
        poolCard.setPadding(dp(activity, 14), dp(activity, 12), dp(activity, 14), dp(activity, 12));
        poolCard.setBackground(UiTheme.roundedShape(activity, theme.glassCardBg, 22f, theme.glassRimStroke, 1f));
        TextView kPool = makeText(
                activity,
                "LIVE SLATE TOP FANTASY LEADERS (" + slateSnapshot.size() + ")",
                10.5f,
                GOLD_BG,
                true);
        ProStudioUi.applyMicroLabel(kPool);
        poolCard.addView(kPool);
        poolCard.addView(spaceV(activity, 8));

        if (slateSnapshot.isEmpty()) {
            poolCard.addView(makeText(
                    activity,
                    "Loading live NFL & NCAA boxscore leaders...",
                    12.5f,
                    theme.textSecondary,
                    false));
        } else {
            int max = Math.min(26, slateSnapshot.size());
            for (int i = 0; i < max; i++) {
                poolCard.addView(buildFantasyPlayerRow(activity, theme, slateSnapshot.get(i), mode, false, callbacks));
                poolCard.addView(spaceV(activity, 6));
            }
        }
        contentColumn.addView(poolCard);
    }

    private static View buildFantasyPlayerRow(
            final Activity activity,
            final UiTheme theme,
            final FantasyPlayerStat p,
            String mode,
            boolean isRosterList,
            final Wave7LiveHubSuite.HubCallbacks callbacks) {
        LinearLayout row = new LinearLayout(activity);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(activity, 10), dp(activity, 8), dp(activity, 10), dp(activity, 8));
        row.setBackground(UiTheme.roundedShape(
                activity,
                p.isRedZone ? 0x26FF3B4E : theme.glassTileBg,
                15f,
                p.isRedZone ? REDZONE_CRIMSON : theme.glassRimStroke,
                1f));

        View.OnClickListener openDossier = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Wave9UtilitySuite.showLiveAthleteDossierSheet(
                        activity,
                        theme,
                        p.league == null || p.league.isEmpty() ? "nfl" : p.league,
                        p.athleteId,
                        p.name,
                        p.teamAbbrev);
            }
        };

        ProStudioUi.HeadshotAvatarView hs = new ProStudioUi.HeadshotAvatarView(activity);
        hs.bindAvatar(p.name, p.jersey, p.headshotUrl, null, p.isRedZone ? REDZONE_CRIMSON : EMERALD);
        hs.setOnClickListener(openDossier);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(dp(activity, 38), dp(activity, 38));
        hlp.rightMargin = dp(activity, 9);
        row.addView(hs, hlp);

        LinearLayout mid = new LinearLayout(activity);
        mid.setOrientation(LinearLayout.VERTICAL);
        String topLine = (p.teamAbbrev.isEmpty() ? "" : (p.teamAbbrev + " • "))
                + p.position + " • " + p.name
                + (p.isRedZone ? "  [RED ZONE]" : "");
        mid.addView(makeText(activity, topLine, 12.8f, Color.WHITE, true));
        String subLine = (p.statSummary.isEmpty() ? "Active Roster" : p.statSummary)
                + (p.matchup.isEmpty() ? "" : ("  •  " + p.matchup));
        mid.addView(makeText(activity, subLine, 10.5f, theme.textSecondary, false));
        mid.setOnClickListener(openDossier);
        row.addView(mid, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        LinearLayout right = new LinearLayout(activity);
        right.setOrientation(LinearLayout.VERTICAL);
        right.setGravity(Gravity.END);
        TextView ptsTv = makeText(
                activity,
                String.format(Locale.US, "%.1f", p.pointsForMode(mode)),
                16.5f,
                EMERALD,
                true);
        ProStudioUi.applyTabularDisplay(ptsTv, 0f);
        right.addView(ptsTv);

        boolean rostered = isFantasyStarter(activity, p.teamAbbrev, p.name);
        String btnTxt = isRosterList ? "Remove" : (rostered ? "Saved ★" : "+ Add");
        TextView act = makePill(
                activity,
                btnTxt,
                (!isRosterList && !rostered) ? GOLD_BG : 0x26FFFFFF,
                (!isRosterList && !rostered) ? GOLD_FG : Color.WHITE,
                9.5f);
        act.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                toggleFantasyStarter(activity, p);
                callbacks.onRequestReRender();
            }
        });
        right.addView(act);
        row.addView(right);
        return row;
    }

    // =========================================================================
    // 3. INTERACTIVE NFL 14-TEAM & COLLEGE 12-TEAM CFP PLAYOFF BRACKET SIMULATOR
    // =========================================================================
    public static void buildPlayoffSimulatorSection(
            final Activity activity,
            final UiTheme theme,
            LinearLayout contentColumn,
            final List<Wave7LiveHubSuite.StandingsRow> nflStandings,
            final List<Wave7LiveHubSuite.Top25Row> cfbTop25,
            final Wave7LiveHubSuite.HubCallbacks callbacks) {

        final SharedPreferences sp = activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        final String mode = sp.getString(KEY_BRACKET_MODE, "NFL");

        LinearLayout card = new LinearLayout(activity);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(activity, 14), dp(activity, 12), dp(activity, 14), dp(activity, 12));
        card.setBackground(UiTheme.roundedShape(activity, theme.glassCardBg, 22f, theme.glassRimStroke, 1f));

        // League Mode Switcher: NFL 14-Team vs NCAA 12-Team CFP
        LinearLayout modeRow = new LinearLayout(activity);
        modeRow.setOrientation(LinearLayout.HORIZONTAL);
        String[][] tabs = {{"NFL", "NFL 14-Team → Super Bowl"}, {"CFP", "NCAA 12-Team CFP"}};
        for (int i = 0; i < tabs.length; i++) {
            final String mKey = tabs[i][0];
            boolean sel = mKey.equals(mode);
            if (i > 0) modeRow.addView(spaceH(activity, 6));
            TextView b = makePill(
                    activity,
                    tabs[i][1],
                    sel ? GOLD_BG : theme.glassTileBg,
                    sel ? GOLD_FG : Color.WHITE,
                    11f);
            b.setGravity(Gravity.CENTER);
            b.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    sp.edit().putString(KEY_BRACKET_MODE, mKey).apply();
                    callbacks.onRequestReRender();
                }
            });
            modeRow.addView(b, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        }
        card.addView(modeRow);
        card.addView(spaceV(activity, 8));

        final List<String> roundTitles = new ArrayList<>();
        final List<List<BracketMatch>> roundMatches = new ArrayList<>();
        final BracketSeed champ = computePlayoffSimulation(activity, mode, nflStandings, cfbTop25, roundTitles, roundMatches);

        // Action Bar: Simulate What-If | Reset Seeds | Share PNG
        final boolean hasLiveBracket = !roundMatches.isEmpty();
        LinearLayout tools = new LinearLayout(activity);
        tools.setOrientation(LinearLayout.HORIZONTAL);
        TextView btnSim = makePill(activity, "Simulate What-If", theme.glassTileBg, hasLiveBracket ? Color.WHITE : 0x77FFFFFF, 10.5f);
        btnSim.setGravity(Gravity.CENTER);
        btnSim.setEnabled(hasLiveBracket);
        btnSim.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!hasLiveBracket) return;
                randomizePlayoffChoices(activity, roundMatches);
                callbacks.onRequestReRender();
            }
        });
        tools.addView(btnSim, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        tools.addView(spaceH(activity, 6));

        TextView btnReset = makePill(activity, "Reset", theme.glassTileBg, Color.WHITE, 10.5f);
        btnReset.setGravity(Gravity.CENTER);
        btnReset.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                sp.edit().putString(KEY_BRACKET_JSON, "{}").apply();
                callbacks.onRequestReRender();
            }
        });
        tools.addView(btnReset);
        tools.addView(spaceH(activity, 6));

        TextView btnPng = makePill(activity, "Share Poster PNG", hasLiveBracket ? GOLD_BG : theme.glassTileBg, hasLiveBracket ? GOLD_FG : 0x77FFFFFF, 10.5f);
        btnPng.setGravity(Gravity.CENTER);
        btnPng.setEnabled(hasLiveBracket);
        btnPng.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!hasLiveBracket) return;
                sharePlayoffBracketPosterPng(activity, mode, roundTitles, roundMatches, champ);
            }
        });
        tools.addView(btnPng);
        card.addView(tools);
        card.addView(spaceV(activity, 10));

        if (!hasLiveBracket) {
            TextView loadingTv = makeText(
                    activity,
                    "Loading live current ESPN " + ("CFP".equals(mode) ? "NCAA Top-25 Rankings" : "NFL Standings")
                            + "… Tap Refresh above if offline.",
                    12.5f,
                    0xCCFFFFFF,
                    false);
            loadingTv.setPadding(dp(activity, 12), dp(activity, 14), dp(activity, 12), dp(activity, 14));
            loadingTv.setBackground(UiTheme.roundedShape(activity, 0xCC0D1520, 14f, theme.glassRimStroke, 1f));
            card.addView(loadingTv);
            contentColumn.addView(card);
            return;
        }

        if (champ != null) {
            LinearLayout champBox = new LinearLayout(activity);
            champBox.setOrientation(LinearLayout.HORIZONTAL);
            champBox.setGravity(Gravity.CENTER_VERTICAL);
            champBox.setPadding(dp(activity, 12), dp(activity, 10), dp(activity, 12), dp(activity, 10));
            champBox.setBackground(UiTheme.roundedShape(activity, 0x29FCC934, 16f, GOLD_BG, 1.4f));

            ProStudioUi.TeamCrestView crest = new ProStudioUi.TeamCrestView(activity);
            crest.bindTeam(champ.abbrev, champ.colorInt, champ.logoUrl, true);
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(dp(activity, 38), dp(activity, 38));
            clp.rightMargin = dp(activity, 10);
            champBox.addView(crest, clp);

            LinearLayout copy = new LinearLayout(activity);
            copy.setOrientation(LinearLayout.VERTICAL);
            TextView ck = makeText(
                    activity,
                    "NFL".equals(mode) ? "PROJECTED SUPER BOWL CHAMPION" : "PROJECTED CFP NATIONAL CHAMPION",
                    9.5f,
                    GOLD_BG,
                    true);
            ProStudioUi.applyMicroLabel(ck);
            copy.addView(ck);
            TextView cn = makeText(
                    activity,
                    "#" + champ.seed + " " + champ.name + " (" + champ.record + ")",
                    16.5f,
                    Color.WHITE,
                    true);
            ProStudioUi.applyTabularDisplay(cn, 0.02f);
            copy.addView(cn);
            champBox.addView(copy);
            card.addView(champBox);
            card.addView(spaceV(activity, 12));
        }

        // Horizontally scrollable 4-Round Visual Tree
        HorizontalScrollView hScroll = new HorizontalScrollView(activity);
        hScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout cols = new LinearLayout(activity);
        cols.setOrientation(LinearLayout.HORIZONTAL);

        for (int r = 0; r < roundTitles.size(); r++) {
            LinearLayout col = new LinearLayout(activity);
            col.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams colLp = new LinearLayout.LayoutParams(
                    dp(activity, 212), ViewGroup.LayoutParams.WRAP_CONTENT);
            if (r < roundTitles.size() - 1) colLp.rightMargin = dp(activity, 10);

            TextView rt = makeText(activity, roundTitles.get(r), 10f, GOLD_BG, true);
            ProStudioUi.applyMicroLabel(rt);
            col.addView(rt);
            col.addView(spaceV(activity, 6));

            for (final BracketMatch m : roundMatches.get(r)) {
                LinearLayout mBox = new LinearLayout(activity);
                mBox.setOrientation(LinearLayout.VERTICAL);
                mBox.setPadding(dp(activity, 7), dp(activity, 7), dp(activity, 7), dp(activity, 7));
                mBox.setBackground(UiTheme.roundedShape(activity, 0xCC0D1520, 14f, theme.glassRimStroke, 1f));
                mBox.addView(buildBracketSlotRow(activity, m.slotKey, m.teamA, m.winner == m.teamA, callbacks));
                mBox.addView(spaceV(activity, 4));
                mBox.addView(buildBracketSlotRow(activity, m.slotKey, m.teamB, m.winner == m.teamB, callbacks));
                col.addView(mBox);
                col.addView(spaceV(activity, 8));
            }
            cols.addView(col, colLp);
        }
        hScroll.addView(cols);
        card.addView(hScroll);
        contentColumn.addView(card);
    }

    private static View buildBracketSlotRow(
            final Context ctx,
            final String slotKey,
            final BracketSeed team,
            boolean isWinner,
            final Wave7LiveHubSuite.HubCallbacks callbacks) {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(ctx, 8), dp(ctx, 6), dp(ctx, 8), dp(ctx, 6));
        row.setBackground(UiTheme.roundedShape(
                ctx,
                isWinner ? (0xCC000000 | (team.colorInt & 0x00FFFFFF)) : 0x22FFFFFF,
                10f,
                isWinner ? GOLD_BG : 0x22FFFFFF,
                isWinner ? 1.3f : 1f));

        TextView sd = makeText(ctx, "#" + team.seed, 11f, GOLD_BG, true);
        sd.setWidth(dp(ctx, 24));
        row.addView(sd);

        ProStudioUi.TeamCrestView crest = new ProStudioUi.TeamCrestView(ctx);
        crest.bindTeam(team.abbrev, team.colorInt, team.logoUrl, false);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(ctx, 20), dp(ctx, 20));
        lp.rightMargin = dp(ctx, 6);
        row.addView(crest, lp);

        TextView ab = makeText(ctx, team.abbrev, 13f, Color.WHITE, true);
        ProStudioUi.applyTabularDisplay(ab, 0.02f);
        row.addView(ab, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView rc = makeText(ctx, team.record + (isWinner ? " ✓" : ""), 10.5f, isWinner ? EMERALD : 0xAAFFFFFF, true);
        row.addView(rc);

        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                setBracketChoice(ctx, slotKey, team.abbrev);
                callbacks.onRequestReRender();
            }
        });
        return row;
    }

    private static JSONObject loadBracketChoices(Context ctx) {
        String raw = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_BRACKET_JSON, "{}");
        try {
            return new JSONObject(raw);
        } catch (Exception e) {
            return new JSONObject();
        }
    }

    private static void setBracketChoice(Context ctx, String slotKey, String abbrev) {
        JSONObject o = loadBracketChoices(ctx);
        try {
            o.put(slotKey, abbrev);
        } catch (Exception ignored) {
        }
        ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_BRACKET_JSON, o.toString())
                .apply();
    }

    private static void randomizePlayoffChoices(Context ctx, List<List<BracketMatch>> rounds) {
        JSONObject o = new JSONObject();
        Random rng = new Random();
        for (List<BracketMatch> list : rounds) {
            for (BracketMatch m : list) {
                double probA = Math.max(0.28, Math.min(0.78, 0.5 + (m.teamB.seed - m.teamA.seed) * 0.045));
                try {
                    o.put(m.slotKey, rng.nextDouble() < probA ? m.teamA.abbrev : m.teamB.abbrev);
                } catch (Exception ignored) {
                }
            }
        }
        ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_BRACKET_JSON, o.toString())
                .apply();
    }

    private static BracketSeed pickSimWinner(String key, BracketSeed a, BracketSeed b, JSONObject choices) {
        String pick = choices.optString(key, "");
        if (pick.equalsIgnoreCase(b.abbrev)) return b;
        if (pick.equalsIgnoreCase(a.abbrev)) return a;
        return a.seed <= b.seed ? a : b;
    }

    private static BracketSeed computePlayoffSimulation(
            Context ctx,
            String mode,
            List<Wave7LiveHubSuite.StandingsRow> nflStandings,
            List<Wave7LiveHubSuite.Top25Row> cfbTop25,
            List<String> outTitles,
            List<List<BracketMatch>> outRounds) {
        JSONObject choices = loadBracketChoices(ctx);

        if ("CFP".equals(mode)) {
            List<BracketSeed> s = new ArrayList<>();
            for (int i = 0; i < Math.min(12, cfbTop25.size()); i++) {
                Wave7LiveHubSuite.Top25Row r = cfbTop25.get(i);
                s.add(new BracketSeed(i + 1, r.abbrev.isEmpty() ? ("T" + (i + 1)) : r.abbrev, r.name, r.record, r.logoUrl, r.colorInt));
            }
            if (s.size() < 12) {
                return null;
            }

            List<BracketMatch> r1 = new ArrayList<>();
            r1.add(makeMatch("cfp_r1_1", s.get(7), s.get(8), choices));
            r1.add(makeMatch("cfp_r1_2", s.get(4), s.get(11), choices));
            r1.add(makeMatch("cfp_r1_3", s.get(5), s.get(10), choices));
            r1.add(makeMatch("cfp_r1_4", s.get(6), s.get(9), choices));

            List<BracketMatch> qf = new ArrayList<>();
            qf.add(makeMatch("cfp_qf_1", s.get(0), r1.get(0).winner, choices));
            qf.add(makeMatch("cfp_qf_2", s.get(3), r1.get(1).winner, choices));
            qf.add(makeMatch("cfp_qf_3", s.get(2), r1.get(2).winner, choices));
            qf.add(makeMatch("cfp_qf_4", s.get(1), r1.get(3).winner, choices));

            List<BracketMatch> sf = new ArrayList<>();
            sf.add(makeMatch("cfp_sf_1", qf.get(0).winner, qf.get(1).winner, choices));
            sf.add(makeMatch("cfp_sf_2", qf.get(2).winner, qf.get(3).winner, choices));

            List<BracketMatch> ch = new ArrayList<>();
            BracketMatch title = makeMatch("cfp_champ", sf.get(0).winner, sf.get(1).winner, choices);
            ch.add(title);

            outTitles.add("CFP 1ST ROUND");
            outTitles.add("QUARTERFINALS");
            outTitles.add("SEMIFINALS");
            outTitles.add("CHAMPIONSHIP");
            outRounds.add(r1);
            outRounds.add(qf);
            outRounds.add(sf);
            outRounds.add(ch);
            return title.winner;
        }

        // NFL 14-Team AFC & NFC -> Super Bowl (Live ESPN Standings Only)
        List<BracketSeed> afc = extractNflConfSeeds("AFC", nflStandings);
        List<BracketSeed> nfc = extractNflConfSeeds("NFC", nflStandings);
        if (afc.size() < 7 || nfc.size() < 7) {
            return null;
        }

        List<BracketMatch> wc = new ArrayList<>();
        BracketMatch aw1 = makeMatch("afc_wc1", afc.get(1), afc.get(6), choices);
        BracketMatch aw2 = makeMatch("afc_wc2", afc.get(2), afc.get(5), choices);
        BracketMatch aw3 = makeMatch("afc_wc3", afc.get(3), afc.get(4), choices);
        BracketMatch nw1 = makeMatch("nfc_wc1", nfc.get(1), nfc.get(6), choices);
        BracketMatch nw2 = makeMatch("nfc_wc2", nfc.get(2), nfc.get(5), choices);
        BracketMatch nw3 = makeMatch("nfc_wc3", nfc.get(3), nfc.get(4), choices);
        Collections.addAll(wc, aw1, aw2, aw3, nw1, nw2, nw3);

        List<BracketSeed> afcRem = new ArrayList<>();
        Collections.addAll(afcRem, afc.get(0), aw1.winner, aw2.winner, aw3.winner);
        sortSeeds(afcRem);
        List<BracketSeed> nfcRem = new ArrayList<>();
        Collections.addAll(nfcRem, nfc.get(0), nw1.winner, nw2.winner, nw3.winner);
        sortSeeds(nfcRem);

        List<BracketMatch> div = new ArrayList<>();
        BracketMatch ad1 = makeMatch("afc_div1", afcRem.get(0), afcRem.get(3), choices);
        BracketMatch ad2 = makeMatch("afc_div2", afcRem.get(1), afcRem.get(2), choices);
        BracketMatch nd1 = makeMatch("nfc_div1", nfcRem.get(0), nfcRem.get(3), choices);
        BracketMatch nd2 = makeMatch("nfc_div2", nfcRem.get(1), nfcRem.get(2), choices);
        Collections.addAll(div, ad1, ad2, nd1, nd2);

        List<BracketMatch> conf = new ArrayList<>();
        BracketMatch ac = makeMatch("afc_champ", ad1.winner, ad2.winner, choices);
        BracketMatch nc = makeMatch("nfc_champ", nd1.winner, nd2.winner, choices);
        Collections.addAll(conf, ac, nc);

        List<BracketMatch> sbList = new ArrayList<>();
        BracketMatch sb = makeMatch("nfl_superbowl", ac.winner, nc.winner, choices);
        sbList.add(sb);

        outTitles.add("WILD CARD");
        outTitles.add("DIVISIONAL");
        outTitles.add("CONF. TITLE");
        outTitles.add("SUPER BOWL");
        outRounds.add(wc);
        outRounds.add(div);
        outRounds.add(conf);
        outRounds.add(sbList);
        return sb.winner;
    }

    private static void sortSeeds(List<BracketSeed> list) {
        Collections.sort(list, new Comparator<BracketSeed>() {
            @Override
            public int compare(BracketSeed a, BracketSeed b) {
                return a.seed - b.seed;
            }
        });
    }

    private static BracketMatch makeMatch(String key, BracketSeed a, BracketSeed b, JSONObject choices) {
        return new BracketMatch(key, a, b, pickSimWinner(key, a, b, choices));
    }

    private static List<BracketSeed> extractNflConfSeeds(
            String confCode, List<Wave7LiveHubSuite.StandingsRow> nflStandings) {
        List<BracketSeed> list = new ArrayList<>();
        for (Wave7LiveHubSuite.StandingsRow sr : nflStandings) {
            if (sr.conference.toUpperCase(Locale.US).contains(confCode)) {
                int sd = list.size() + 1;
                list.add(new BracketSeed(sd, sr.abbrev, sr.name, sr.record, sr.logoUrl, sr.colorInt));
                if (list.size() >= 7) break;
            }
        }
        return list;
    }

    private static void sharePlayoffBracketPosterPng(
            Activity activity,
            String mode,
            List<String> titles,
            List<List<BracketMatch>> rounds,
            BracketSeed champ) {
        try {
            Bitmap bmp = Bitmap.createBitmap(1400, 960, Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(bmp);
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

            p.setShader(new LinearGradient(0, 0, 1400, 960, 0xFF050A12, 0xFF0A1D15, Shader.TileMode.CLAMP));
            c.drawRect(0, 0, 1400, 960, p);
            p.setShader(null);

            p.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
            p.setColor(GOLD_BG);
            p.setTextSize(20f);
            c.drawText("SIDELINE FAMILY  •  LIVE PLAYOFF BRACKET SIMULATOR", 52f, 54f, p);

            p.setColor(Color.WHITE);
            p.setTextSize(42f);
            c.drawText("NFL".equals(mode)
                    ? "NFL 14-TEAM PLAYOFFS → SUPER BOWL"
                    : "NCAA 12-TEAM COLLEGE FOOTBALL PLAYOFF", 52f, 102f, p);

            for (int r = 0; r < rounds.size(); r++) {
                float x = 52f + r * 332f;
                p.setColor(GOLD_BG);
                p.setTextSize(17f);
                c.drawText(titles.get(r), x, 148f, p);

                List<BracketMatch> matches = rounds.get(r);
                float stepY = Math.min(122f, 710f / Math.max(1, matches.size()));
                for (int mIdx = 0; mIdx < matches.size(); mIdx++) {
                    BracketMatch m = matches.get(mIdx);
                    float y = 168f + mIdx * stepY;
                    RectF cardR = new RectF(x, y, x + 308f, y + 84f);
                    p.setColor(0xEE0F1926);
                    c.drawRoundRect(cardR, 14f, 14f, p);

                    BracketSeed[] pair = {m.teamA, m.teamB};
                    for (int t = 0; t < 2; t++) {
                        BracketSeed tm = pair[t];
                        boolean won = (m.winner == tm);
                        RectF sr = new RectF(x + 8f, y + 7f + t * 36f, x + 300f, y + 38f + t * 36f);
                        p.setColor(won ? (0xFF000000 | (tm.colorInt & 0x00FFFFFF)) : 0x22FFFFFF);
                        c.drawRoundRect(sr, 8f, 8f, p);
                        p.setColor(GOLD_BG);
                        p.setTextSize(15f);
                        c.drawText("#" + tm.seed, x + 16f, sr.top + 22f, p);
                        p.setColor(Color.WHITE);
                        c.drawText(tm.abbrev + "  " + tm.record, x + 56f, sr.top + 22f, p);
                    }
                }
            }

            if (champ != null) {
                RectF cr = new RectF(850f, 776f, 1348f, 904f);
                p.setColor(0x33FCC934);
                c.drawRoundRect(cr, 18f, 18f, p);
                p.setColor(GOLD_BG);
                p.setTextSize(16f);
                c.drawText("PROJECTED CHAMPION", 876f, 812f, p);
                p.setColor(Color.WHITE);
                p.setTextSize(32f);
                c.drawText("#" + champ.seed + " " + champ.name, 876f, 856f, p);
            }

            sharePngBitmap(activity, bmp, "sideline_playoff_bracket.png", "Share Playoff Bracket");
        } catch (Exception e) {
            Toast.makeText(activity, "Unable to export bracket PNG", Toast.LENGTH_SHORT).show();
        }
    }

    // =========================================================================
    // 4. GAME CENTER: LIVE INJURIES, 3-DEEP DEPTH CHARTS & PLAYER FPTS
    // =========================================================================
    public static void renderGameCenterInjuriesAndDepth(
            Activity activity,
            UiTheme theme,
            LinearLayout host,
            JSONObject sum,
            EspnRosterClient.LiveScoreboardGame g) {
        host.removeAllViews();

        TextView kInj = makeText(activity, "OFFICIAL INJURY WIRE & AVAILABILITY", 10f, GOLD_BG, true);
        ProStudioUi.applyMicroLabel(kInj);
        host.addView(kInj);
        host.addView(spaceV(activity, 6));

        JSONArray injBlocks = sum != null ? sum.optJSONArray("injuries") : null;
        int totalInj = 0;
        if (injBlocks != null) {
            for (int b = 0; b < injBlocks.length(); b++) {
                JSONObject blk = injBlocks.optJSONObject(b);
                if (blk == null) continue;
                JSONObject tm = blk.optJSONObject("team");
                String tAbbr = tm != null ? tm.optString("abbreviation", "") : "";
                JSONArray list = blk.optJSONArray("injuries");
                if (list == null || list.length() == 0) continue;

                host.addView(makeText(activity, tAbbr + " INJURY REPORT (" + list.length() + ")", 11.5f, Color.WHITE, true));
                host.addView(spaceV(activity, 4));

                for (int i = 0; i < Math.min(12, list.length()); i++) {
                    JSONObject inj = list.optJSONObject(i);
                    JSONObject ath = inj != null ? inj.optJSONObject("athlete") : null;
                    if (ath == null) continue;
                    totalInj++;
                    String nm = ath.optString("displayName", ath.optString("shortName", ""));
                    JSONObject posObj = ath.optJSONObject("position");
                    String pos = posObj != null ? posObj.optString("abbreviation", "") : "";
                    String rawSt = inj.optString("status", "Questionable");
                    String tag = normalizeInjStatus(rawSt);
                    String detail = inj.optString("shortComment", rawSt);

                    LinearLayout row = new LinearLayout(activity);
                    row.setOrientation(LinearLayout.HORIZONTAL);
                    row.setGravity(Gravity.CENTER_VERTICAL);
                    row.setPadding(dp(activity, 9), dp(activity, 6), dp(activity, 9), dp(activity, 6));
                    row.setBackground(UiTheme.roundedShape(activity, theme.glassTileBg, 12f, theme.glassRimStroke, 1f));

                    ProStudioUi.HeadshotAvatarView hs = new ProStudioUi.HeadshotAvatarView(activity);
                    hs.bindAvatar(nm, ath.optString("jersey", ""), EspnRosterClient.extractHeadshotUrl(ath, g.league), null, REDZONE_CRIMSON);
                    LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(dp(activity, 32), dp(activity, 32));
                    hlp.rightMargin = dp(activity, 8);
                    row.addView(hs, hlp);

                    int badgeBg = ("OUT".equals(tag) || "IR".equals(tag))
                            ? REDZONE_CRIMSON
                            : ("DOUBT".equals(tag) ? 0xFFFF8A34 : GOLD_BG);
                    int badgeFg = ("OUT".equals(tag) || "IR".equals(tag)) ? Color.WHITE : GOLD_FG;
                    row.addView(makePill(activity, tag, badgeBg, badgeFg, 9f));
                    row.addView(spaceH(activity, 7));

                    LinearLayout copy = new LinearLayout(activity);
                    copy.setOrientation(LinearLayout.VERTICAL);
                    copy.addView(makeText(activity, nm + (pos.isEmpty() ? "" : (" (" + pos + ")")), 12.2f, Color.WHITE, true));
                    TextView dt = makeText(activity, detail, 10.5f, theme.textSecondary, false);
                    dt.setMaxLines(2);
                    dt.setEllipsize(TextUtils.TruncateAt.END);
                    copy.addView(dt);
                    row.addView(copy);

                    host.addView(row);
                    host.addView(spaceV(activity, 4));
                }
                host.addView(spaceV(activity, 6));
            }
        }
        if (totalInj == 0) {
            host.addView(makeText(activity, "No active injury designations reported for this matchup.", 12f, theme.textSecondary, false));
            host.addView(spaceV(activity, 10));
        }

        // 3-Deep Active Positional Depth Charts derived from boxscore players
        List<FantasyPlayerStat> boxPlayers = extractBoxFantasyPlayersFromEspnSummary(sum, g);
        renderThreeDeepForTeam(activity, theme, host, g.awayAbbrev, parseHex(g.awayColorHex, 0xFFC44D21), boxPlayers);
        host.addView(spaceV(activity, 8));
        renderThreeDeepForTeam(activity, theme, host, g.homeAbbrev, parseHex(g.homeColorHex, 0xFF1B5E3A), boxPlayers);
    }

    private static void renderThreeDeepForTeam(
            final Activity activity,
            final UiTheme theme,
            LinearLayout host,
            final String teamAbbrev,
            int teamCol,
            List<FantasyPlayerStat> allBoxPlayers) {
        TextView hdr = makeText(activity, teamAbbrev + " • ACTIVE 3-DEEP POSITIONAL LINEUP", 10f, GOLD_BG, true);
        ProStudioUi.applyMicroLabel(hdr);
        host.addView(hdr);
        host.addView(spaceV(activity, 5));

        String[] units = {"QB", "RB", "WR/TE", "DEF", "SPEC"};
        Map<String, List<FantasyPlayerStat>> buckets = new LinkedHashMap<>();
        for (String u : units) buckets.put(u, new ArrayList<FantasyPlayerStat>());

        for (FantasyPlayerStat p : allBoxPlayers) {
            if (!p.teamAbbrev.equalsIgnoreCase(teamAbbrev)) continue;
            String pos = p.position.toUpperCase(Locale.US);
            String u = "WR/TE";
            if ("QB".equals(pos)) u = "QB";
            else if ("RB".equals(pos) || "FB".equals(pos)) u = "RB";
            else if ("WR".equals(pos) || "TE".equals(pos)) u = "WR/TE";
            else if ("K".equals(pos) || "PK".equals(pos) || "P".equals(pos)) u = "SPEC";
            else u = "DEF";
            List<FantasyPlayerStat> list = buckets.get(u);
            if (list != null && list.size() < 3) list.add(p);
        }

        int shown = 0;
        for (Map.Entry<String, List<FantasyPlayerStat>> e : buckets.entrySet()) {
            if (e.getValue().isEmpty()) continue;
            shown++;
            LinearLayout uRow = new LinearLayout(activity);
            uRow.setOrientation(LinearLayout.VERTICAL);
            uRow.setPadding(dp(activity, 9), dp(activity, 7), dp(activity, 9), dp(activity, 7));
            uRow.setBackground(UiTheme.roundedShape(activity, theme.glassTileBg, 12f, teamCol, 1f));
            uRow.addView(makeText(activity, e.getKey(), 10.5f, GOLD_BG, true));

            for (int i = 0; i < e.getValue().size(); i++) {
                final FantasyPlayerStat sl = e.getValue().get(i);
                String ord = i == 0 ? "1ST" : (i == 1 ? "2ND" : "3RD");
                TextView pLine = makeText(
                        activity,
                        ord + "  " + sl.name + (sl.jersey.isEmpty() ? "" : (" #" + sl.jersey)) + "  •  " + sl.statSummary,
                        11.5f,
                        Color.WHITE,
                        false);
                pLine.setPadding(0, dp(activity, 3), 0, dp(activity, 3));
                pLine.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Wave9UtilitySuite.showLiveAthleteDossierSheet(
                                activity,
                                theme,
                                sl.league == null || sl.league.isEmpty() ? "nfl" : sl.league,
                                sl.athleteId,
                                sl.name,
                                teamAbbrev);
                    }
                });
                uRow.addView(pLine);
            }
            host.addView(uRow);
            host.addView(spaceV(activity, 4));
        }
        if (shown == 0) {
            host.addView(makeText(activity, "Active positional snaps populate at kickoff.", 11.5f, theme.textSecondary, false));
        }
    }

    public static void renderGameCenterFantasyPlayers(
            final Activity activity,
            final UiTheme theme,
            final LinearLayout host,
            final JSONObject sum,
            final EspnRosterClient.LiveScoreboardGame g) {
        host.removeAllViews();
        final String mode = getFantasyMode(activity);
        List<FantasyPlayerStat> players = extractBoxFantasyPlayersFromEspnSummary(sum, g);

        TextView k = makeText(
                activity,
                "MATCHUP FANTASY LEADERS (" + mode.toUpperCase(Locale.US) + ")",
                10f,
                GOLD_BG,
                true);
        ProStudioUi.applyMicroLabel(k);
        host.addView(k);
        host.addView(spaceV(activity, 6));

        if (players.isEmpty()) {
            host.addView(makeText(activity, "Fantasy points populate live as soon as plays snap.", 12f, theme.textSecondary, false));
            return;
        }

        for (int i = 0; i < Math.min(20, players.size()); i++) {
            final FantasyPlayerStat p = players.get(i);
            host.addView(buildFantasyPlayerRow(activity, theme, p, mode, false, new Wave7LiveHubSuite.HubCallbacks() {
                @Override
                public void onRequestReRender() {
                    renderGameCenterFantasyPlayers(activity, theme, host, sum, g);
                }

                @Override
                public void onSwitchToTab(String tabName) {}

                @Override
                public void onMirrorLiveGame(EspnRosterClient.LiveScoreboardGame gameItem) {}
            }));
            host.addView(spaceV(activity, 5));
        }
    }

    private static String normalizeInjStatus(String raw) {
        String s = raw == null ? "" : raw.toUpperCase(Locale.US);
        if (s.contains("IR") || s.contains("RESERVE")) return "IR";
        if (s.contains("OUT")) return "OUT";
        if (s.contains("DOUBT")) return "DOUBT";
        if (s.contains("QUEST")) return "QUEST";
        return "NOTE";
    }

    // =========================================================================
    // 5. ANIMATED 2D "NEXT-GEN PLAYBOOK MOTION PLAYER" (60FPS + QB READ 1/2/3)
    // =========================================================================
    public static void showAnimatedPlaybookSheet(final Activity activity, final UiTheme theme) {
        LinearLayout body = new LinearLayout(activity);
        body.setOrientation(LinearLayout.VERTICAL);
        final Dialog dlg = createSheetDialog(activity, theme, body);

        LinearLayout hdr = new LinearLayout(activity);
        hdr.setOrientation(LinearLayout.HORIZONTAL);
        hdr.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = makeText(activity, "NEXT-GEN 2D PLAYBOOK MOTION", 18.5f, Color.WHITE, true);
        ProStudioUi.applyTabularDisplay(title, 0.02f);
        hdr.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView close = makePill(activity, "Close", theme.glassTileBg, theme.textSecondary, 11f);
        close.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dlg.dismiss();
            }
        });
        hdr.addView(close);
        body.addView(hdr);
        body.addView(spaceV(activity, 8));

        final TextView hudRead = makeText(activity, "PRE-SNAP  •  TAP ▶ RUN PLAY", 12f, EMERALD, true);
        final TextView hudTimer = makeText(activity, "0.00s", 14f, GOLD_BG, true);
        ProStudioUi.applyTabularDisplay(hudTimer, 0.02f);

        LinearLayout hudBar = new LinearLayout(activity);
        hudBar.setOrientation(LinearLayout.HORIZONTAL);
        hudBar.setGravity(Gravity.CENTER_VERTICAL);
        hudBar.setPadding(dp(activity, 12), dp(activity, 8), dp(activity, 12), dp(activity, 8));
        hudBar.setBackground(UiTheme.roundedShape(activity, 0xEE091522, 14f, 0x5550E39A, 1f));
        hudBar.addView(hudRead, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        hudBar.addView(hudTimer);

        final PlaybookMotionCanvasView canvasView = new PlaybookMotionCanvasView(activity, hudRead, hudTimer);

        // Concept selector chips
        HorizontalScrollView cScroll = new HorizontalScrollView(activity);
        cScroll.setHorizontalScrollBarEnabled(false);
        final LinearLayout cRow = new LinearLayout(activity);
        cRow.setOrientation(LinearLayout.HORIZONTAL);
        final String[] names = {"Mesh Rail", "Slant-Flat RPO", "Jet Boot Flood", "Four Verts Seam"};
        for (int i = 0; i < names.length; i++) {
            final int idx = i;
            if (i > 0) cRow.addView(spaceH(activity, 6));
            TextView chip = makePill(activity, names[i], i == 0 ? GOLD_BG : theme.glassTileBg, i == 0 ? GOLD_FG : Color.WHITE, 10.5f);
            chip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    canvasView.selectConcept(idx);
                    for (int k = 0; k < cRow.getChildCount(); k++) {
                        View ch = cRow.getChildAt(k);
                        if (ch instanceof TextView) {
                            boolean on = ((TextView) ch).getText().toString().equals(names[idx]);
                            ch.setBackground(UiTheme.roundedShape(activity, on ? GOLD_BG : theme.glassTileBg, 999f, 0, 0f));
                            ((TextView) ch).setTextColor(on ? GOLD_FG : Color.WHITE);
                        }
                    }
                }
            });
            cRow.addView(chip);
        }
        cScroll.addView(cRow);
        body.addView(cScroll);
        body.addView(spaceV(activity, 8));
        body.addView(hudBar);
        body.addView(spaceV(activity, 8));
        body.addView(canvasView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(activity, 250)));
        body.addView(spaceV(activity, 10));

        // Controls Row 1: ▶ Run Play | 0.5x/1.0x | Reset
        LinearLayout ctrl1 = new LinearLayout(activity);
        ctrl1.setOrientation(LinearLayout.HORIZONTAL);
        TextView btnRun = makePill(activity, "▶ Run Play", GOLD_BG, GOLD_FG, 12f);
        btnRun.setGravity(Gravity.CENTER);
        btnRun.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                canvasView.startPlay();
            }
        });
        ctrl1.addView(btnRun, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.3f));
        ctrl1.addView(spaceH(activity, 6));

        final TextView btnSpd = makePill(activity, "1.0× Speed", theme.glassTileBg, Color.WHITE, 11f);
        btnSpd.setGravity(Gravity.CENTER);
        btnSpd.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                boolean slow = canvasView.toggleSlowTeachSpeed();
                btnSpd.setText(slow ? "0.5× Teach" : "1.0× Speed");
            }
        });
        ctrl1.addView(btnSpd, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        ctrl1.addView(spaceH(activity, 6));

        TextView btnRst = makePill(activity, "Reset", theme.glassTileBg, Color.WHITE, 11f);
        btnRst.setGravity(Gravity.CENTER);
        btnRst.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                canvasView.resetPlay();
            }
        });
        ctrl1.addView(btnRst);
        body.addView(ctrl1);
        body.addView(spaceV(activity, 6));

        // Controls Row 2: Throw 1st Read | Throw 2nd Read | Checkdown
        LinearLayout ctrl2 = new LinearLayout(activity);
        ctrl2.setOrientation(LinearLayout.HORIZONTAL);
        String[][] throwsArr = {{"1", "Throw 1st Read"}, {"2", "Throw 2nd Read"}, {"3", "Checkdown"}};
        for (int i = 0; i < throwsArr.length; i++) {
            final int rd = i + 1;
            if (i > 0) ctrl2.addView(spaceH(activity, 6));
            TextView tb = makePill(activity, throwsArr[i][1], 0x2650E39A, EMERALD, 10.5f);
            tb.setGravity(Gravity.CENTER);
            tb.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    canvasView.throwToRead(rd);
                }
            });
            ctrl2.addView(tb, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        }
        body.addView(ctrl2);

        dlg.show();
    }

    private static final class PlaybookMotionCanvasView extends View {
        private final TextView hudRead;
        private final TextView hudTimer;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path routePath = new Path();
        private ValueAnimator animator;
        private ValueAnimator passAnimator;
        private int conceptIdx = 0;
        private float progress = 0f;
        private boolean slowMode = false;
        private int activeThrowRead = 0;
        private float ballFlight = 0f;

        private static final String[][] READ_LABELS = {
            {"1ST READ: RB Wheel Left", "2ND READ: Shallow Cross", "CHECKDOWN: Dig Over Top"},
            {"1ST READ: Quick Slant Inside", "2ND READ: Slot Flat Arrow", "CHECKDOWN: RB Dive / Keep"},
            {"1ST READ: TE Corner Flood", "2ND READ: Jet Flat Right", "CHECKDOWN: QB Bootleg"},
            {"1ST READ: Right Seam Bender", "2ND READ: Left Outside Go", "CHECKDOWN: RB Hook"}
        };

        // Each player: [role (0=QB,1=Read1,2=Read2,3=Read3,4=Other), x0,y0, x1,y1, x2,y2]
        private static final float[][][] OFFENSE_PATHS = {
            {
                {0, 0.50f, 0.78f, 0.50f, 0.85f, 0.50f, 0.85f},
                {1, 0.40f, 0.83f, 0.16f, 0.75f, 0.14f, 0.30f},
                {2, 0.32f, 0.70f, 0.50f, 0.61f, 0.84f, 0.60f},
                {3, 0.14f, 0.68f, 0.14f, 0.42f, 0.48f, 0.42f},
                {4, 0.68f, 0.70f, 0.50f, 0.63f, 0.18f, 0.62f},
                {4, 0.86f, 0.68f, 0.86f, 0.44f, 0.86f, 0.22f}
            },
            {
                {0, 0.50f, 0.78f, 0.52f, 0.82f, 0.52f, 0.82f},
                {1, 0.16f, 0.68f, 0.16f, 0.57f, 0.39f, 0.43f},
                {2, 0.30f, 0.70f, 0.20f, 0.63f, 0.11f, 0.57f},
                {3, 0.44f, 0.82f, 0.48f, 0.64f, 0.48f, 0.49f},
                {4, 0.70f, 0.70f, 0.70f, 0.44f, 0.55f, 0.35f},
                {4, 0.86f, 0.68f, 0.86f, 0.56f, 0.68f, 0.45f}
            },
            {
                {0, 0.50f, 0.78f, 0.65f, 0.84f, 0.78f, 0.76f},
                {1, 0.67f, 0.69f, 0.67f, 0.50f, 0.88f, 0.33f},
                {2, 0.24f, 0.73f, 0.56f, 0.74f, 0.88f, 0.62f},
                {3, 0.43f, 0.82f, 0.34f, 0.73f, 0.28f, 0.66f},
                {4, 0.86f, 0.68f, 0.86f, 0.45f, 0.48f, 0.29f},
                {4, 0.16f, 0.68f, 0.16f, 0.52f, 0.62f, 0.48f}
            },
            {
                {0, 0.50f, 0.78f, 0.50f, 0.86f, 0.50f, 0.86f},
                {1, 0.66f, 0.70f, 0.66f, 0.44f, 0.54f, 0.22f},
                {2, 0.14f, 0.68f, 0.14f, 0.44f, 0.14f, 0.20f},
                {3, 0.43f, 0.83f, 0.48f, 0.64f, 0.44f, 0.57f},
                {4, 0.33f, 0.70f, 0.33f, 0.46f, 0.33f, 0.22f},
                {4, 0.86f, 0.68f, 0.86f, 0.44f, 0.86f, 0.20f}
            }
        };

        private static final String[] PUCK_NAMES = {"QB", "R1", "R2", "R3", "WR", "Z"};
        private static final int[] PUCK_COLORS = {GOLD_BG, EMERALD, 0xFFFF6E7F, 0xFF63B3FF, 0xFFC084FC, 0xFFFDBA74};

        PlaybookMotionCanvasView(Context ctx, TextView hudRead, TextView hudTimer) {
            super(ctx);
            this.hudRead = hudRead;
            this.hudTimer = hudTimer;
        }

        void selectConcept(int idx) {
            conceptIdx = Math.max(0, Math.min(OFFENSE_PATHS.length - 1, idx));
            resetPlay();
        }

        boolean toggleSlowTeachSpeed() {
            slowMode = !slowMode;
            return slowMode;
        }

        void startPlay() {
            if (animator != null) animator.cancel();
            float startFrom = progress >= 0.98f ? 0f : progress;
            if (startFrom == 0f) activeThrowRead = 0;
            animator = ValueAnimator.ofFloat(startFrom, 1f);
            long dur = (long) ((slowMode ? 6800 : 3400) * (1f - startFrom));
            animator.setDuration(Math.max(300L, dur));
            animator.setInterpolator(new LinearInterpolator());
            animator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                @Override
                public void onAnimationUpdate(ValueAnimator animation) {
                    progress = (Float) animation.getAnimatedValue();
                    updateHud();
                    invalidate();
                }
            });
            animator.start();
        }

        void throwToRead(int readNum) {
            activeThrowRead = readNum;
            if (progress < 0.22f) progress = 0.28f;
            if (animator == null || !animator.isRunning()) startPlay();
            if (passAnimator != null) passAnimator.cancel();
            passAnimator = ValueAnimator.ofFloat(0f, 1f);
            passAnimator.setDuration(slowMode ? 1150L : 620L);
            passAnimator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                @Override
                public void onAnimationUpdate(ValueAnimator animation) {
                    ballFlight = (Float) animation.getAnimatedValue();
                    invalidate();
                }
            });
            passAnimator.start();
        }

        void resetPlay() {
            if (animator != null) animator.cancel();
            if (passAnimator != null) passAnimator.cancel();
            progress = 0f;
            activeThrowRead = 0;
            ballFlight = 0f;
            updateHud();
            invalidate();
        }

        private void updateHud() {
            float sec = progress * 3.4f;
            hudTimer.setText(String.format(Locale.US, "%.2fs", sec));
            if (progress <= 0.01f) {
                hudRead.setText("PRE-SNAP  •  TAP ▶ RUN PLAY");
            } else if (sec < 1.35f) {
                hudRead.setText(READ_LABELS[conceptIdx][0]);
            } else if (sec < 2.45f) {
                hudRead.setText(READ_LABELS[conceptIdx][1]);
            } else {
                hudRead.setText(READ_LABELS[conceptIdx][2]);
            }
        }

        private float[] sample(float[] row, float t) {
            if (t <= 0f) return new float[] {row[1], row[2]};
            if (t < 0.5f) {
                float f = t * 2f;
                return new float[] {
                    row[1] + (row[3] - row[1]) * f,
                    row[2] + (row[4] - row[2]) * f
                };
            }
            float f = (t - 0.5f) * 2f;
            return new float[] {
                row[3] + (row[5] - row[3]) * f,
                row[4] + (row[6] - row[4]) * f
            };
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float w = getWidth();
            float h = getHeight();
            RectF bg = new RectF(0, 0, w, h);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xFF0E3321);
            canvas.drawRoundRect(bg, dp(getContext(), 16), dp(getContext(), 16), paint);

            // Yard lines
            paint.setColor(0x28FFFFFF);
            paint.setStrokeWidth(2f);
            for (int i = 1; i <= 4; i++) {
                float y = (h / 5f) * i;
                canvas.drawLine(dp(getContext(), 14), y, w - dp(getContext(), 14), y, paint);
            }

            // Blue LOS + Gold 1st Down line
            paint.setColor(0xFF38BDF8);
            paint.setStrokeWidth(4f);
            canvas.drawLine(dp(getContext(), 12), h * 0.68f, w - dp(getContext(), 12), h * 0.68f, paint);
            paint.setColor(GOLD_BG);
            canvas.drawLine(dp(getContext(), 12), h * 0.42f, w - dp(getContext(), 12), h * 0.42f, paint);

            float[][] paths = OFFENSE_PATHS[conceptIdx];
            float sec = progress * 3.4f;
            int activeStage = progress <= 0.01f ? 0 : (sec < 1.35f ? 1 : (sec < 2.45f ? 2 : 3));

            // Dashed route previews + live neon trails
            for (int i = 0; i < paths.length; i++) {
                float[] r = paths[i];
                paint.setStyle(Paint.Style.STROKE);
                paint.setPathEffect(new DashPathEffect(new float[] {10f, 8f}, 0f));
                paint.setColor(0x44FFFFFF);
                paint.setStrokeWidth(3f);
                routePath.reset();
                routePath.moveTo(r[1] * w, r[2] * h);
                routePath.lineTo(r[3] * w, r[4] * h);
                routePath.lineTo(r[5] * w, r[6] * h);
                canvas.drawPath(routePath, paint);
                paint.setPathEffect(null);

                if (progress > 0.01f) {
                    paint.setColor(PUCK_COLORS[i]);
                    paint.setStrokeWidth(5.5f);
                    routePath.reset();
                    routePath.moveTo(r[1] * w, r[2] * h);
                    int segs = 16;
                    for (int s = 1; s <= segs; s++) {
                        float[] pt = sample(r, (s / (float) segs) * progress);
                        routePath.lineTo(pt[0] * w, pt[1] * h);
                    }
                    canvas.drawPath(routePath, paint);
                }
            }

            float qbX = w * 0.5f;
            float qbY = h * 0.8f;
            float targetX = w * 0.5f;
            float targetY = h * 0.4f;
            float rad = dp(getContext(), 12);

            paint.setTextAlign(Paint.Align.CENTER);
            paint.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
            paint.setTextSize(dp(getContext(), 9.5f));

            for (int i = 0; i < paths.length; i++) {
                float[] pt = sample(paths[i], progress);
                float cx = pt[0] * w;
                float cy = pt[1] * h;
                int role = (int) paths[i][0];
                if (role == 0) {
                    qbX = cx;
                    qbY = cy;
                }
                if (role == activeThrowRead) {
                    targetX = cx;
                    targetY = cy;
                }

                if (role >= 1 && role <= 3 && role == activeStage) {
                    paint.setStyle(Paint.Style.STROKE);
                    paint.setColor(EMERALD);
                    paint.setStrokeWidth(4f);
                    canvas.drawCircle(cx, cy, rad + dp(getContext(), 5), paint);
                }

                paint.setStyle(Paint.Style.FILL);
                paint.setColor(PUCK_COLORS[i]);
                canvas.drawCircle(cx, cy, rad, paint);
                paint.setColor(0xFF09131C);
                canvas.drawText(PUCK_NAMES[i], cx, cy + dp(getContext(), 3.3f), paint);
            }
            paint.setTextAlign(Paint.Align.LEFT);

            // Thrown spiral pass flight arc
            if (activeThrowRead > 0) {
                float bx = qbX + (targetX - qbX) * ballFlight;
                float lift = (float) Math.sin(ballFlight * Math.PI) * dp(getContext(), 22);
                float by = qbY + (targetY - qbY) * ballFlight - lift;
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(0xFFC45322);
                canvas.drawCircle(bx, by, dp(getContext(), 6.5f), paint);
                paint.setStyle(Paint.Style.STROKE);
                paint.setColor(Color.WHITE);
                paint.setStrokeWidth(2f);
                canvas.drawCircle(bx, by, dp(getContext(), 6.5f), paint);
            }
        }
    }

    // =========================================================================
    // 6. ANDROID 18 "MY TEAMS ★" LIVE REDZONE & SCORING NOTIFICATIONS
    // =========================================================================
    public static boolean isMyTeamAlertsEnabled(Context ctx) {
        return ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getBoolean(KEY_ALERTS_ON, true);
    }

    public static boolean toggleMyTeamAlerts(Context ctx) {
        boolean next = !isMyTeamAlertsEnabled(ctx);
        ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_ALERTS_ON, next)
                .apply();
        return next;
    }

    public static void evaluateMyTeamsLiveAlerts(
            Context ctx, List<EspnRosterClient.LiveScoreboardGame> games) {
        if (ctx == null || games == null || !isMyTeamAlertsEnabled(ctx)) return;
        List<String> quadKeys = loadQuadPinnedKeys(ctx);

        for (EspnRosterClient.LiveScoreboardGame g : games) {
            String key = g.league + ":" + g.eventId;
            boolean watched = Wave7LiveHubSuite.isFavoriteTeam(ctx, g.league, g.awayAbbrev)
                    || Wave7LiveHubSuite.isFavoriteTeam(ctx, g.league, g.homeAbbrev)
                    || quadKeys.contains(key);

            AlertSnap prev = ALERT_CACHE.get(key);
            ALERT_CACHE.put(key, new AlertSnap(g.awayScore, g.homeScore, g.isRedZone));

            if (!watched || prev == null) continue;

            int aDiff = g.awayScore - prev.awayScore;
            int hDiff = g.homeScore - prev.homeScore;
            if (aDiff > 0 || hDiff > 0) {
                String scorer = aDiff > 0 ? g.awayName : g.homeName;
                int pts = Math.max(aDiff, hDiff);
                String tag = pts >= 6 ? "TOUCHDOWN!" : (pts == 3 ? "FIELD GOAL!" : "SCORE UPDATE!");
                int col = parseHex(aDiff > 0 ? g.awayColorHex : g.homeColorHex, GOLD_BG);
                postAndroid18GamedayAlert(
                        ctx,
                        key.hashCode(),
                        tag + " " + scorer,
                        g.awayAbbrev + " " + g.awayScore + " – " + g.homeScore + " " + g.homeAbbrev
                                + " • " + g.statusDetail,
                        col);
            } else if (g.isRedZone && !prev.redZone) {
                String offense = "home".equals(g.possessionSide) ? g.homeName : g.awayName;
                postAndroid18GamedayAlert(
                        ctx,
                        key.hashCode(),
                        "RED ZONE ALERT • " + offense,
                        g.awayAbbrev + " " + g.awayScore + " – " + g.homeScore + " " + g.homeAbbrev
                                + (g.possessionText.isEmpty() ? "" : (" • " + g.possessionText)),
                        REDZONE_CRIMSON);
            }
        }
    }

    private static void postAndroid18GamedayAlert(
            Context ctx, int notifId, String title, String body, int accentColor) {
        try {
            NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return;
            if (Build.VERSION.SDK_INT >= 26) {
                NotificationChannel ch = new NotificationChannel(
                        CHANNEL_MY_TEAMS,
                        "My Teams RedZone & Score Alerts",
                        NotificationManager.IMPORTANCE_HIGH);
                ch.setDescription("Live RedZone & Scoring notifications for starred NFL & NCAA teams");
                nm.createNotificationChannel(ch);
            }
            Intent tap = new Intent(ctx, MainActivity.class);
            tap.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            PendingIntent pi = PendingIntent.getActivity(
                    ctx,
                    notifId,
                    tap,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

            Notification.Builder nb = Build.VERSION.SDK_INT >= 26
                    ? new Notification.Builder(ctx, CHANNEL_MY_TEAMS)
                    : new Notification.Builder(ctx);
            nb.setSmallIcon(android.R.drawable.ic_media_play)
                    .setContentTitle(title)
                    .setContentText(body)
                    .setColor(accentColor)
                    .setAutoCancel(true)
                    .setContentIntent(pi);
            nm.notify(Math.abs(notifId % 50000) + 9100, nb.build());
        } catch (Exception ignored) {
        }
    }

    // =========================================================================
    // 7. ATHLETE RECRUITING & SEASON HIGHLIGHT SCOUT POSTER (1080x1520 + QR)
    // =========================================================================
    public static void showRecruitingScoutSheet(
            final Activity activity,
            final UiTheme theme,
            final GameState.RosterPlayer player,
            final GameState game,
            final int heroDrawableResId) {
        if (player == null) return;
        final String tag = player.displayTag();
        final SharedPreferences sp = activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        final Wave6ProSuite.CombineRecord cr = Wave6ProSuite.loadCombineRecord(activity, tag);

        LinearLayout body = new LinearLayout(activity);
        body.setOrientation(LinearLayout.VERTICAL);
        final Dialog dlg = createSheetDialog(activity, theme, body);

        LinearLayout hdr = new LinearLayout(activity);
        hdr.setOrientation(LinearLayout.HORIZONTAL);
        hdr.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = makeText(activity, player.name.toUpperCase(Locale.US) + " • SCOUT POSTER", 18f, Color.WHITE, true);
        ProStudioUi.applyTabularDisplay(title, 0.02f);
        hdr.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView close = makePill(activity, "Close", theme.glassTileBg, theme.textSecondary, 11f);
        close.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dlg.dismiss();
            }
        });
        hdr.addView(close);
        body.addView(hdr);
        body.addView(spaceV(activity, 8));

        final EditText etClass = makeInput(activity, theme, sp.getString("sc_cls_" + tag, ""), "Class Year (optional)");
        final EditText etHtWt = makeInput(activity, theme, sp.getString("sc_hw_" + tag, ""), "Height / Weight (optional)");
        final EditText etGpa = makeInput(activity, theme, sp.getString("sc_gpa_" + tag, ""), "GPA (optional)");
        String defSchool = "away".equals(player.side) ? game.awayName : game.homeName;
        final EditText etSchool = makeInput(activity, theme, sp.getString("sc_sch_" + tag, defSchool), "Team / School");

        LinearLayout r1 = new LinearLayout(activity);
        r1.setOrientation(LinearLayout.HORIZONTAL);
        r1.addView(etClass, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        r1.addView(spaceH(activity, 6));
        r1.addView(etHtWt, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        body.addView(r1);
        body.addView(spaceV(activity, 6));

        LinearLayout r2 = new LinearLayout(activity);
        r2.setOrientation(LinearLayout.HORIZONTAL);
        r2.addView(etGpa, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.75f));
        r2.addView(spaceH(activity, 6));
        r2.addView(etSchool, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.25f));
        body.addView(r2);
        body.addView(spaceV(activity, 10));

        final ImageView previewIv = new ImageView(activity);
        previewIv.setAdjustViewBounds(true);
        previewIv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        LinearLayout.LayoutParams ivLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(activity, 340));
        body.addView(previewIv, ivLp);
        body.addView(spaceV(activity, 10));

        final Runnable updatePoster = new Runnable() {
            @Override
            public void run() {
                String cls = etClass.getText().toString().trim();
                String hw = etHtWt.getText().toString().trim();
                String gpa = etGpa.getText().toString().trim();
                String sch = etSchool.getText().toString().trim();
                sp.edit()
                        .putString("sc_cls_" + tag, cls)
                        .putString("sc_hw_" + tag, hw)
                        .putString("sc_gpa_" + tag, gpa)
                        .putString("sc_sch_" + tag, sch)
                        .apply();
                Bitmap bmp = renderRecruitingScoutBitmap(
                        activity, player, game, cr, cls, hw, gpa, sch, heroDrawableResId);
                previewIv.setImageBitmap(bmp);
            }
        };
        updatePoster.run();

        LinearLayout btns = new LinearLayout(activity);
        btns.setOrientation(LinearLayout.HORIZONTAL);
        TextView btnRef = makePill(activity, "Refresh Preview", theme.glassTileBg, Color.WHITE, 11.5f);
        btnRef.setGravity(Gravity.CENTER);
        btnRef.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                updatePoster.run();
            }
        });
        btns.addView(btnRef, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        btns.addView(spaceH(activity, 8));

        TextView btnShare = makePill(activity, "Share 1080×1520 Poster", GOLD_BG, GOLD_FG, 11.5f);
        btnShare.setGravity(Gravity.CENTER);
        btnShare.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                updatePoster.run();
                Bitmap bmp = renderRecruitingScoutBitmap(
                        activity,
                        player,
                        game,
                        cr,
                        etClass.getText().toString().trim(),
                        etHtWt.getText().toString().trim(),
                        etGpa.getText().toString().trim(),
                        etSchool.getText().toString().trim(),
                        heroDrawableResId);
                sharePngBitmap(activity, bmp, "sideline_scout_poster.png", "Share Recruiting Scout Poster");
            }
        });
        btns.addView(btnShare, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.3f));
        body.addView(btns);

        dlg.show();
    }

    private static Bitmap renderRecruitingScoutBitmap(
            Context ctx,
            GameState.RosterPlayer player,
            GameState game,
            Wave6ProSuite.CombineRecord cr,
            String classYr,
            String htWt,
            String gpa,
            String school,
            int heroResId) {
        Bitmap bmp = Bitmap.createBitmap(1080, 1520, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        int accent = "away".equals(player.side) ? game.parseAwayColor() : game.parseHomeColor();

        p.setColor(0xFF060B12);
        c.drawRect(0, 0, 1080, 1520, p);

        if (heroResId != 0) {
            try {
                Bitmap bgPhoto = BitmapFactory.decodeResource(ctx.getResources(), heroResId);
                if (bgPhoto != null) {
                    p.setAlpha(105);
                    c.drawBitmap(bgPhoto, null, new RectF(0, 0, 1080, 740), p);
                    p.setAlpha(255);
                }
            } catch (Exception ignored) {
            }
        }

        p.setShader(new LinearGradient(0, 0, 0, 1520, 0x55060B12, 0xFF050910, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, 1080, 1520, p);
        p.setShader(null);

        // Top team accent bar
        p.setColor(accent);
        c.drawRect(0, 0, 1080, 22, p);

        p.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        p.setColor(GOLD_BG);
        p.setTextSize(25f);
        String topBanner = classYr.isEmpty()
                ? "OFFICIAL ATHLETE RECRUITING DOSSIER"
                : ("OFFICIAL ATHLETE RECRUITING DOSSIER  •  " + classYr.toUpperCase(Locale.US));
        c.drawText(topBanner, 64f, 94f, p);

        // Circular Athlete Portrait
        Bitmap customPhoto = Wave7LiveHubSuite.loadYouthCustomPortrait(ctx, player.displayTag());
        if (customPhoto == null) {
            customPhoto = Wave4ProSuite.loadSavedCardPhotoOrNull(ctx, player.displayTag());
        }
        float cx = 204f;
        float cy = 286f;
        float rad = 122f;
        if (customPhoto != null) {
            BitmapShader shader = new BitmapShader(customPhoto, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
            Matrix m = new Matrix();
            float scale = (rad * 2f) / Math.min(customPhoto.getWidth(), customPhoto.getHeight());
            m.setScale(scale, scale);
            m.postTranslate(cx - (customPhoto.getWidth() * scale) * 0.5f, cy - (customPhoto.getHeight() * scale) * 0.5f);
            shader.setLocalMatrix(m);
            p.setShader(shader);
            c.drawCircle(cx, cy, rad, p);
            p.setShader(null);
        } else {
            p.setColor(accent);
            c.drawCircle(cx, cy, rad, p);
            p.setColor(Color.WHITE);
            p.setTextAlign(Paint.Align.CENTER);
            p.setTextSize(78f);
            String badge = (player.jersey != null && !player.jersey.isEmpty()) ? ("#" + player.jersey) : player.position;
            c.drawText(badge, cx, cy + 26f, p);
            p.setTextAlign(Paint.Align.LEFT);
        }
        p.setStyle(Paint.Style.STROKE);
        p.setColor(GOLD_BG);
        p.setStrokeWidth(6f);
        c.drawCircle(cx, cy, rad, p);
        p.setStyle(Paint.Style.FILL);

        // Athlete Headline
        p.setColor(Color.WHITE);
        p.setTextSize(62f);
        c.drawText(player.name.toUpperCase(Locale.US), 366f, 248f, p);

        p.setColor(GOLD_BG);
        p.setTextSize(32f);
        String jPart = (player.jersey != null && !player.jersey.isEmpty()) ? ("#" + player.jersey + "  •  ") : "";
        String schPart = school.isEmpty() ? "" : ("  •  " + school.toUpperCase(Locale.US));
        c.drawText(jPart + player.position.toUpperCase(Locale.US) + schPart, 366f, 302f, p);

        String subMeta = (!htWt.isEmpty() && !gpa.isEmpty())
                ? (htWt + "   |   " + gpa)
                : (!htWt.isEmpty() ? htWt : gpa);
        if (!subMeta.isEmpty()) {
            p.setColor(0xDDFFFFFF);
            p.setTextSize(26f);
            c.drawText(subMeta, 366f, 352f, p);
        }

        // 4 Verified Combine Metric Boxes (no artificial numbers when untested)
        String fortyVal = cr.fortyYdSec > 0f ? String.format(Locale.US, "%.2fs", cr.fortyYdSec) : "—";
        String shutVal = cr.shuttleSec > 0f ? String.format(Locale.US, "%.2fs", cr.shuttleSec) : "—";
        String brdVal = cr.broadJumpIn > 0 ? (cr.broadJumpIn + "\"") : "—";
        int ovr = cr.overallRating();
        String ovrVal = ovr > 0 ? (ovr + " OVR") : "—";
        String[][] metrics = {
            {"40-YD LASER", fortyVal},
            {"5-10-5 SHUTTLE", shutVal},
            {"BROAD JUMP", brdVal},
            {"COMBINE GRADE", ovrVal}
        };
        for (int i = 0; i < 4; i++) {
            float bx = 64f + i * 242f;
            RectF br = new RectF(bx, 462f, bx + 224f, 610f);
            p.setColor(0xEE101B29);
            c.drawRoundRect(br, 22f, 22f, p);
            p.setStyle(Paint.Style.STROKE);
            p.setColor(0x55FCC934);
            p.setStrokeWidth(2f);
            c.drawRoundRect(br, 22f, 22f, p);
            p.setStyle(Paint.Style.FILL);

            p.setColor(GOLD_BG);
            p.setTextSize(18f);
            c.drawText(metrics[i][0], bx + 20f, 508f, p);
            p.setColor("—".equals(metrics[i][1]) ? 0x77FFFFFF : Color.WHITE);
            p.setTextSize(44f);
            c.drawText(metrics[i][1], bx + 20f, 578f, p);
        }

        // Verified Combine Drill Trait Bars (0 / — when not yet recorded in Combine Lab)
        RectF gradeCard = new RectF(64f, 654f, 1016f, 1028f);
        p.setColor(0xEE0D1622);
        c.drawRoundRect(gradeCard, 26f, 26f, p);
        p.setColor(GOLD_BG);
        p.setTextSize(22f);
        c.drawText("RECORDED COMBINE LAB DRILL RATINGS", 100f, 710f, p);

        int spd = cr.speedRating();
        int agi = cr.agilityRating();
        int exp = cr.powerRating();
        int arm = cr.armRating();
        String[] traitNames = {
            "TOP-END SPEED (40-YD DASH)",
            "SHORT-AREA AGILITY (5-10-5 SHUTTLE)",
            "EXPLOSIVENESS (BROAD JUMP)",
            "ARM / THROW DISTANCE"
        };
        int[] traitScores = {spd, agi, exp, arm};

        for (int i = 0; i < 4; i++) {
            float ty = 762f + i * 66f;
            p.setColor(Color.WHITE);
            p.setTextSize(21f);
            c.drawText(traitNames[i], 100f, ty, p);
            p.setColor(traitScores[i] > 0 ? EMERALD : 0x77FFFFFF);
            c.drawText(traitScores[i] > 0 ? String.valueOf(traitScores[i]) : "—", 932f, ty, p);

            RectF track = new RectF(100f, ty + 12f, 972f, ty + 28f);
            p.setColor(0x22FFFFFF);
            c.drawRoundRect(track, 8f, 8f, p);

            if (traitScores[i] > 0) {
                RectF fill = new RectF(100f, ty + 12f, 100f + 8.72f * traitScores[i], ty + 28f);
                p.setShader(new LinearGradient(100f, 0, 972f, 0, accent, EMERALD, Shader.TileMode.CLAMP));
                c.drawRoundRect(fill, 8f, 8f, p);
                p.setShader(null);
            }
        }

        // Season Production + Scannable ISO Version 4-L QR Code
        int tds = 0;
        int playsCount = 0;
        for (GameState.PlayEntry pl : game.plays) {
            if (pl.player != null && pl.player.toLowerCase(Locale.US).contains(player.name.toLowerCase(Locale.US))) {
                playsCount++;
                if (pl.points >= 6) tds++;
            }
        }
        Integer sn = game.playerSnaps.get(player.displayTag());
        int snaps = sn != null ? sn : 0;

        RectF foot = new RectF(64f, 1070f, 1016f, 1442f);
        p.setColor(0xF00D1622);
        c.drawRoundRect(foot, 26f, 26f, p);
        p.setColor(GOLD_BG);
        p.setTextSize(22f);
        c.drawText("LIVE SEASON PRODUCTION & DIGITAL SCOUT QR", 100f, 1126f, p);

        p.setColor(Color.WHITE);
        p.setTextSize(50f);
        c.drawText(tds + " TD   •   " + playsCount + " PLAYS   •   " + snaps + " SNAPS", 100f, 1210f, p);

        p.setColor(0xBBFFFFFF);
        p.setTextSize(24f);
        c.drawText("Scan QR to open Sideline Family Digital Scout Profile", 100f, 1280f, p);
        p.setColor(GOLD_BG);
        c.drawText("https://sideline-family.cloud.run", 100f, 1326f, p);

        String qrPayload = "https://sideline-family.cloud.run/?scout="
                + Uri.encode(player.name.length() > 24 ? player.name.substring(0, 24) : player.name);
        Bitmap qrBmp = QrCodeGenerator.renderQrBitmap(qrPayload, 224, 0xFF09111B, Color.WHITE);
        c.drawBitmap(qrBmp, 760f, 1142f, null);

        return bmp;
    }

    // =========================================================================
    // SHARED ANDROID UI & SHARE SHEET HELPERS
    // =========================================================================
    private static void sharePngBitmap(Activity activity, Bitmap bmp, String fileName, String chooserTitle) {
        try {
            File dir = new File(activity.getCacheDir(), "shares");
            if (!dir.exists()) dir.mkdirs();
            File out = new File(dir, fileName);
            FileOutputStream fos = new FileOutputStream(out);
            bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
            fos.flush();
            fos.close();

            Uri uri = ApkFileProvider.getUriForSharedPng(activity, out);
            Intent send = new Intent(Intent.ACTION_SEND);
            send.setType("image/png");
            send.putExtra(Intent.EXTRA_STREAM, uri);
            send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            activity.startActivity(Intent.createChooser(send, chooserTitle));
        } catch (Exception e) {
            Toast.makeText(activity, "Share failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private static Dialog createSheetDialog(Activity activity, UiTheme theme, LinearLayout body) {
        Dialog dlg = new Dialog(activity);
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);
        ScrollView scroll = new ScrollView(activity);
        scroll.setFillViewport(true);
        body.setPadding(dp(activity, 18), dp(activity, 16), dp(activity, 18), dp(activity, 24));
        body.setBackground(UiTheme.roundedShape(activity, 0xFA090E15, 28f, theme.glassRimStroke, 1f));
        scroll.addView(body);
        dlg.setContentView(scroll);
        if (dlg.getWindow() != null) {
            dlg.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            dlg.getWindow().setLayout(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            dlg.getWindow().setGravity(Gravity.BOTTOM);
        }
        return dlg;
    }

    private static EditText makeInput(Context ctx, UiTheme theme, String val, String hint) {
        EditText et = new EditText(ctx);
        et.setText(val);
        et.setHint(hint);
        et.setSingleLine(true);
        et.setTextSize(12.5f);
        et.setTextColor(Color.WHITE);
        et.setHintTextColor(0x88FFFFFF);
        et.setPadding(dp(ctx, 12), dp(ctx, 8), dp(ctx, 12), dp(ctx, 8));
        et.setBackground(UiTheme.roundedShape(ctx, theme.glassTileBg, 12f, theme.glassRimStroke, 1f));
        return et;
    }

    private static TextView makeText(Context ctx, String txt, float sp, int col, boolean bold) {
        TextView tv = new TextView(ctx);
        tv.setText(txt == null ? "" : txt);
        tv.setTextSize(sp);
        tv.setTextColor(col);
        if (bold) tv.setTypeface(Typeface.DEFAULT_BOLD);
        return tv;
    }

    private static TextView makePill(Context ctx, String txt, int bg, int fg, float sp) {
        TextView tv = makeText(ctx, txt, sp, fg, true);
        ProStudioUi.applyTabularSans(tv, 0.02f);
        tv.setPadding(dp(ctx, 11), dp(ctx, 6), dp(ctx, 11), dp(ctx, 6));
        tv.setBackground(UiTheme.roundedShape(ctx, bg, 999f, 0, 0f));
        UiTheme.attachSpringPress(tv);
        return tv;
    }

    private static int parseHex(String hex, int fallback) {
        if (hex == null) return fallback;
        String c = hex.replace("#", "").trim();
        if (c.length() == 6) {
            try {
                return Color.parseColor("#" + c);
            } catch (Exception ignored) {
            }
        }
        return fallback;
    }

    private static int dp(Context ctx, float v) {
        return UiTheme.dp(ctx, v);
    }

    private static View spaceV(Context ctx, float v) {
        View s = new View(ctx);
        s.setLayoutParams(new LinearLayout.LayoutParams(1, dp(ctx, v)));
        return s;
    }

    private static View spaceH(Context ctx, float v) {
        View s = new View(ctx);
        s.setLayoutParams(new LinearLayout.LayoutParams(dp(ctx, v), 1));
        return s;
    }
}
