package com.sidelinefamily.football;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Wave 7 (v4.3.0): Flagship "Go-To Football Hub" Suite (Apple Sports + ESPN + Sleeper)
 * - Live NFL & NCAA Top-25 Scoreboard Hub + RedZone Multi-Game Feed + Favorite Teams Ticker
 * - Full Game Center Sheet (Win-Prob Bar, Headshot Stat Leaders, Team Stat Comparison Bars, Scoring Timeline)
 * - NFL AFC / NFC Playoff Standings & NCAA CFP / AP Top 25 Rankings
 * - Ad-Free Photographic NFL & College Breaking News Wire
 * - Sleeper-Style Live Top Performers & Fantasy-Point (FPTS) Stat Strip with Athlete Headshots
 * - Interactive Family "Bleacher Pick'em" Leaderboard Sheet synced with Cloud Run (/api/bleacher-cast/pick)
 */
public final class Wave7LiveHubSuite {

    private static final String PREFS_NAME = "sideline_wave7_hub";
    private static final String KEY_FAVS = "fav_teams_csv";
    private static final String KEY_FAN_NAME = "pickem_fan_name";
    private static final int GOLD_BG = 0xFFFCC934;
    private static final int GOLD_FG = 0xFF10161E;
    private static final int REDZONE_CRIMSON = 0xFFFF3B4E;

    public interface HubCallbacks {
        void onRequestReRender();
        void onSwitchToTab(String tabName);
        void onMirrorLiveGame(EspnRosterClient.LiveScoreboardGame gameItem);
    }

    public static final class StandingsRow {
        public final String conference;
        public final int seed;
        public final String teamId;
        public final String name;
        public final String abbrev;
        public final String logoUrl;
        public final int colorInt;
        public final int wins;
        public final int losses;
        public final int ties;
        public final int diffNum;
        public final double winPctNum;
        public final String clincher;
        public final String record;
        public final String diff;
        public final String streak;

        public StandingsRow(
                String conference,
                int seed,
                String teamId,
                String name,
                String abbrev,
                String logoUrl,
                int colorInt,
                int wins,
                int losses,
                int ties,
                int diffNum,
                double winPctNum,
                String clincher,
                String record,
                String diff,
                String streak) {
            this.conference = conference;
            this.seed = seed;
            this.teamId = teamId;
            this.name = name;
            this.abbrev = abbrev;
            this.logoUrl = logoUrl;
            this.colorInt = colorInt;
            this.wins = wins;
            this.losses = losses;
            this.ties = ties;
            this.diffNum = diffNum;
            this.winPctNum = winPctNum;
            this.clincher = clincher == null ? "" : clincher;
            this.record = record;
            this.diff = diff;
            this.streak = streak;
        }
    }

    public static final class Top25Row {
        public final int rank;
        public final int trend;
        public final int points;
        public final String record;
        public final String name;
        public final String abbrev;
        public final String logoUrl;
        public final int colorInt;

        public Top25Row(
                int rank,
                int trend,
                int points,
                String record,
                String name,
                String abbrev,
                String logoUrl,
                int colorInt) {
            this.rank = rank;
            this.trend = trend;
            this.points = points;
            this.record = record;
            this.name = name;
            this.abbrev = abbrev;
            this.logoUrl = logoUrl;
            this.colorInt = colorInt;
        }
    }

    public static final class NewsItem {
        public final String league;
        public final String headline;
        public final String description;
        public final String published;
        public final String imageUrl;
        public final String articleUrl;

        public NewsItem(
                String league,
                String headline,
                String description,
                String published,
                String imageUrl,
                String articleUrl) {
            this.league = league;
            this.headline = headline;
            this.description = description;
            this.published = published;
            this.imageUrl = imageUrl;
            this.articleUrl = articleUrl;
        }
    }

    public static final class PerformerStat {
        public final String tag;
        public final String side;
        public final int accentColor;
        public final String headshotUrl;
        public final Bitmap customPhoto;
        public final String jerseyBadge;
        public int tds = 0;
        public int fgs = 0;
        public int bigPlays = 0;
        public int yards = 0;
        public int snaps = 0;
        public int pointsScored = 0;
        public float fpts = 0f;

        public PerformerStat(
                String tag,
                String side,
                int accentColor,
                String headshotUrl,
                Bitmap customPhoto,
                String jerseyBadge) {
            this.tag = tag;
            this.side = side;
            this.accentColor = accentColor;
            this.headshotUrl = headshotUrl == null ? "" : headshotUrl;
            this.customPhoto = customPhoto;
            this.jerseyBadge = jerseyBadge == null ? "" : jerseyBadge;
        }

        public String buildStatLine() {
            List<String> parts = new ArrayList<>();
            if (tds > 0) parts.add(tds + " TD");
            if (yards > 0) parts.add(yards + " YDS");
            if (fgs > 0) parts.add(fgs + " FG");
            if (bigPlays > 0) parts.add(bigPlays + " HL");
            if (snaps > 0) parts.add(snaps + " SNAPS");
            if (parts.isEmpty()) parts.add(pointsScored + " PTS");
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < Math.min(3, parts.size()); i++) {
                if (i > 0) sb.append(" • ");
                sb.append(parts.get(i));
            }
            return sb.toString();
        }
    }

    private Wave7LiveHubSuite() {}

    // =========================================================================
    // FAVORITE TEAMS STORE
    // =========================================================================
    public static Set<String> loadFavorites(Context ctx) {
        Set<String> set = new HashSet<>();
        SharedPreferences sp = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String csv = sp.getString(KEY_FAVS, "");
        if (csv != null && !csv.isEmpty()) {
            for (String p : csv.split(",")) {
                String clean = p.trim();
                if (!clean.isEmpty()) set.add(clean);
            }
        }
        return set;
    }

    public static boolean isFavoriteTeam(Context ctx, String league, String abbrev) {
        if (abbrev == null || abbrev.trim().isEmpty()) return false;
        String key = league + ":" + abbrev.trim().toUpperCase(Locale.US);
        return loadFavorites(ctx).contains(key);
    }

    public static boolean toggleFavoriteTeam(Context ctx, String league, String abbrev) {
        if (abbrev == null || abbrev.trim().isEmpty()) return false;
        String key = league + ":" + abbrev.trim().toUpperCase(Locale.US);
        Set<String> set = loadFavorites(ctx);
        boolean added;
        if (set.contains(key)) {
            set.remove(key);
            added = false;
        } else {
            set.add(key);
            added = true;
        }
        StringBuilder sb = new StringBuilder();
        for (String s : set) {
            if (sb.length() > 0) sb.append(',');
            sb.append(s);
        }
        ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_FAVS, sb.toString())
                .apply();
        return added;
    }

    // =========================================================================
    // ATHLETE HEADSHOT & YOUTH CAMERA PORTRAIT RESOLVER + SLEEPER TOP PERFORMERS
    // =========================================================================
    public static String resolveHeadshotUrlForTag(
            String playerTag, Map<String, List<GameState.RosterPlayer>> loadedRosters) {
        if (playerTag == null || playerTag.trim().isEmpty() || loadedRosters == null) return "";
        String target = playerTag.trim().toLowerCase(Locale.US);
        for (List<GameState.RosterPlayer> list : loadedRosters.values()) {
            if (list == null) continue;
            for (GameState.RosterPlayer rp : list) {
                if (rp == null || rp.headshotUrl == null || rp.headshotUrl.isEmpty()) continue;
                String dTag = rp.displayTag().toLowerCase(Locale.US);
                String nameLower = rp.name.toLowerCase(Locale.US);
                if (target.equals(dTag) || target.equals(nameLower) || target.contains(nameLower)) {
                    return rp.headshotUrl;
                }
            }
        }
        return "";
    }

    public static Bitmap loadYouthCustomPortrait(Context ctx, String playerTag) {
        if (playerTag == null || playerTag.trim().isEmpty()) return null;
        Bitmap direct = Wave4ProSuite.loadSavedCardPhotoOrNull(ctx, playerTag);
        if (direct != null) return direct;
        String baseName = playerTag.replaceAll("\\s*#\\d+.*$", "").trim();
        if (!baseName.isEmpty() && !baseName.equals(playerTag)) {
            return Wave4ProSuite.loadSavedCardPhotoOrNull(ctx, baseName);
        }
        return null;
    }

    public static String extractJerseyBadge(String tag) {
        if (tag == null) return "";
        Matcher m = Pattern.compile("#(\\d{1,3})").matcher(tag);
        if (m.find()) return "#" + m.group(1);
        return "";
    }

    public static List<PerformerStat> computeTopPerformers(
            Context ctx,
            GameState game,
            Map<String, List<GameState.RosterPlayer>> loadedRosters) {
        Map<String, PerformerStat> map = new HashMap<>();
        Pattern ydPat = Pattern.compile("([+-]?\\d+)\\s*yd", Pattern.CASE_INSENSITIVE);

        for (GameState.PlayEntry pl : game.plays) {
            if (pl == null || pl.player == null || pl.player.trim().isEmpty()) continue;
            String tag = pl.player.trim();
            PerformerStat st = map.get(tag);
            if (st == null) {
                String side = "home".equals(pl.side) ? "home" : "away";
                int accent = "home".equals(side) ? game.parseHomeColor() : game.parseAwayColor();
                st = new PerformerStat(
                        tag,
                        side,
                        accent,
                        resolveHeadshotUrlForTag(tag, loadedRosters),
                        loadYouthCustomPortrait(ctx, tag),
                        extractJerseyBadge(tag));
                map.put(tag, st);
            }
            st.pointsScored += pl.points;
            String lbl = pl.label == null ? "" : pl.label.toLowerCase(Locale.US);
            if (pl.points >= 6 || lbl.contains("touchdown")) {
                st.tds++;
                st.fpts += 6f;
            } else if (pl.points == 3 || pl.points == 4 || lbl.contains("field goal")) {
                st.fgs++;
                st.fpts += pl.points;
            } else if (pl.points == 1 || pl.points == 2) {
                st.fpts += pl.points;
            } else {
                st.bigPlays++;
                if (lbl.contains("interception") || lbl.contains("fumble") || lbl.contains("sack")) {
                    st.fpts += 2.0f;
                } else {
                    st.fpts += 1.0f;
                }
            }
            Matcher m = ydPat.matcher(pl.label == null ? "" : pl.label);
            if (m.find()) {
                try {
                    int yds = Integer.parseInt(m.group(1));
                    st.yards += yds;
                    if (yds > 0) st.fpts += yds * 0.1f;
                } catch (Exception ignored) {
                }
            }
        }

        for (Map.Entry<String, Integer> e : game.playerSnaps.entrySet()) {
            String tag = e.getKey();
            int snaps = e.getValue() == null ? 0 : e.getValue();
            if (tag == null || tag.trim().isEmpty() || snaps <= 0) continue;
            PerformerStat st = map.get(tag);
            if (st == null) {
                st = new PerformerStat(
                        tag,
                        "home",
                        game.parseHomeColor(),
                        resolveHeadshotUrlForTag(tag, loadedRosters),
                        loadYouthCustomPortrait(ctx, tag),
                        extractJerseyBadge(tag));
                map.put(tag, st);
            }
            st.snaps = snaps;
            st.fpts += snaps * 0.25f;
        }

        List<PerformerStat> list = new ArrayList<>(map.values());
        Collections.sort(list, new Comparator<PerformerStat>() {
            @Override
            public int compare(PerformerStat a, PerformerStat b) {
                int c = Float.compare(b.fpts, a.fpts);
                if (c != 0) return c;
                return b.pointsScored - a.pointsScored;
            }
        });
        return list.size() > 6 ? list.subList(0, 6) : list;
    }

    public static View buildTopPerformersStrip(
            Context ctx,
            UiTheme theme,
            GameState game,
            Map<String, List<GameState.RosterPlayer>> loadedRosters) {
        List<PerformerStat> stars = computeTopPerformers(ctx, game, loadedRosters);
        if (stars.isEmpty()) return null;

        LinearLayout wrap = new LinearLayout(ctx);
        wrap.setOrientation(LinearLayout.VERTICAL);

        TextView kicker = new TextView(ctx);
        kicker.setText("TOP PERFORMERS  •  LIVE IMPACT");
        kicker.setTextSize(10f);
        kicker.setTextColor(GOLD_BG);
        ProStudioUi.applyMicroLabel(kicker);
        wrap.addView(kicker);

        View spTop = new View(ctx);
        wrap.addView(spTop, new LinearLayout.LayoutParams(1, UiTheme.dp(ctx, 6f)));

        HorizontalScrollView scroll = new HorizontalScrollView(ctx);
        scroll.setHorizontalScrollBarEnabled(false);
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);

        for (int i = 0; i < stars.size(); i++) {
            PerformerStat st = stars.get(i);
            boolean isMvp = (i == 0);

            LinearLayout card = new LinearLayout(ctx);
            card.setOrientation(LinearLayout.HORIZONTAL);
            card.setGravity(Gravity.CENTER_VERTICAL);
            card.setPadding(
                    UiTheme.dp(ctx, 10f),
                    UiTheme.dp(ctx, 8f),
                    UiTheme.dp(ctx, 12f),
                    UiTheme.dp(ctx, 8f));
            card.setBackground(UiTheme.roundedShape(
                    ctx,
                    isMvp ? 0x26FCC934 : theme.glassTileBg,
                    16f,
                    isMvp ? 0x88FCC934 : theme.glassRimStroke,
                    1f));

            ProStudioUi.HeadshotAvatarView avatar = new ProStudioUi.HeadshotAvatarView(ctx);
            avatar.bindAvatar(st.tag, st.jerseyBadge, st.headshotUrl, st.customPhoto, st.accentColor);
            LinearLayout.LayoutParams alp =
                    new LinearLayout.LayoutParams(UiTheme.dp(ctx, 38f), UiTheme.dp(ctx, 38f));
            alp.rightMargin = UiTheme.dp(ctx, 9f);
            card.addView(avatar, alp);

            LinearLayout mid = new LinearLayout(ctx);
            mid.setOrientation(LinearLayout.VERTICAL);

            LinearLayout nameLine = new LinearLayout(ctx);
            nameLine.setOrientation(LinearLayout.HORIZONTAL);
            nameLine.setGravity(Gravity.CENTER_VERTICAL);
            if (isMvp) {
                TextView mvp = new TextView(ctx);
                mvp.setText("MVP");
                mvp.setTextSize(8.8f);
                mvp.setTextColor(GOLD_FG);
                ProStudioUi.applyMicroLabel(mvp);
                mvp.setPadding(UiTheme.dp(ctx, 6f), UiTheme.dp(ctx, 1f), UiTheme.dp(ctx, 6f), UiTheme.dp(ctx, 1f));
                mvp.setBackground(UiTheme.roundedShape(ctx, GOLD_BG, 999f, 0, 0f));
                LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                mlp.rightMargin = UiTheme.dp(ctx, 5f);
                nameLine.addView(mvp, mlp);
            }
            TextView tvName = new TextView(ctx);
            tvName.setText(st.tag);
            tvName.setTextSize(12.5f);
            tvName.setTextColor(theme.textPrimary);
            ProStudioUi.applyTabularSans(tvName, 0.01f);
            tvName.setMaxLines(1);
            tvName.setEllipsize(TextUtils.TruncateAt.END);
            nameLine.addView(tvName);
            mid.addView(nameLine);

            TextView tvStats = new TextView(ctx);
            tvStats.setText(st.buildStatLine());
            tvStats.setTextSize(10.5f);
            tvStats.setTextColor(theme.textSecondary);
            ProStudioUi.applyTabularSans(tvStats, 0.02f);
            mid.addView(tvStats);

            LinearLayout.LayoutParams midLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            midLp.rightMargin = UiTheme.dp(ctx, 12f);
            card.addView(mid, midLp);

            LinearLayout fptsCol = new LinearLayout(ctx);
            fptsCol.setOrientation(LinearLayout.VERTICAL);
            fptsCol.setGravity(Gravity.END);
            TextView tvFpts = new TextView(ctx);
            tvFpts.setText(String.format(Locale.US, "%.1f", st.fpts));
            tvFpts.setTextSize(16.5f);
            tvFpts.setTextColor(0xFF50E39A);
            ProStudioUi.applyTabularDisplay(tvFpts, 0f);
            fptsCol.addView(tvFpts);
            TextView tvLbl = new TextView(ctx);
            tvLbl.setText("FPTS");
            tvLbl.setTextSize(8.2f);
            tvLbl.setTextColor(theme.textSecondary);
            ProStudioUi.applyMicroLabel(tvLbl);
            fptsCol.addView(tvLbl);
            card.addView(fptsCol);

            row.addView(card);
            if (i < stars.size() - 1) {
                View gap = new View(ctx);
                row.addView(gap, new LinearLayout.LayoutParams(UiTheme.dp(ctx, 8f), 1));
            }
        }
        scroll.addView(row);
        wrap.addView(scroll);
        return wrap;
    }

    // =========================================================================
    // LIVE GAMEDAY HUB CONTROLLER (SCORES + STANDINGS/TOP 25 + NEWS + GAME CENTER)
    // =========================================================================
    public static final class LiveHubController {
        private final Activity activity;
        private final EspnRosterClient rosterClient;
        private final HubCallbacks callbacks;
        private final ExecutorService pool = Executors.newFixedThreadPool(2);
        private final Handler mainHandler = new Handler(Looper.getMainLooper());

        private List<EspnRosterClient.LiveScoreboardGame> liveGames = new ArrayList<>();
        private final List<StandingsRow> nflStandings = new ArrayList<>();
        private final List<Top25Row> cfbTop25 = new ArrayList<>();
        private String cfbPollTitle = "NCAA Top 25";
        private final List<NewsItem> newsWire = new ArrayList<>();

        private String activeSection = "scores"; // "scores" | "standings" | "news"
        private String activeScoreFilter = "all"; // "all" | "favs" | "redzone" | "nfl" | "top25" | "ncaa"
        private String activeStandingsTab = "AFC"; // "AFC" | "NFC" | "DRAFT" | "TOP25"
        private String slatePreset = "live"; // "live" | "date" | "bowls" | "nfl_reg" | "nfl_post"
        private int dateOffsetDays = 0;
        private int nflWeek = 17;
        private int nflPostWeek = 1;
        private String searchQuery = "";
        private long lastExtrasLoadedAt = 0L;
        private boolean loadingScores = false;

        public LiveHubController(
                Activity activity, EspnRosterClient rosterClient, HubCallbacks callbacks) {
            this.activity = activity;
            this.rosterClient = rosterClient;
            this.callbacks = callbacks;
        }

        public int getInProgressCount() {
            int n = 0;
            for (EspnRosterClient.LiveScoreboardGame g : liveGames) {
                if ("in".equals(g.state)) n++;
            }
            return n;
        }

        public int getRedZoneCount() {
            int n = 0;
            for (EspnRosterClient.LiveScoreboardGame g : liveGames) {
                if (g.isRedZone) n++;
            }
            return n;
        }

        private String formatDateYmd(int offsetDays) {
            java.util.Calendar cal = java.util.Calendar.getInstance();
            cal.add(java.util.Calendar.DAY_OF_YEAR, offsetDays);
            return new java.text.SimpleDateFormat("yyyyMMdd", Locale.US).format(cal.getTime());
        }

        private String formatDateReadable(int offsetDays) {
            java.util.Calendar cal = java.util.Calendar.getInstance();
            cal.add(java.util.Calendar.DAY_OF_YEAR, offsetDays);
            return new java.text.SimpleDateFormat("EEE MMM d", Locale.US).format(cal.getTime());
        }

        public void refreshAllAsync(final boolean forceExtras) {
            if (!loadingScores) {
                loadingScores = true;
                String lg = "all";
                String extraQs = "";
                if ("date".equals(slatePreset)) {
                    extraQs = "&dates=" + formatDateYmd(dateOffsetDays);
                } else if ("bowls".equals(slatePreset)) {
                    lg = "college-football";
                    extraQs = "&seasontype=3&groups=80";
                } else if ("nfl_reg".equals(slatePreset)) {
                    lg = "nfl";
                    extraQs = "&seasontype=2&week=" + Math.max(1, Math.min(18, nflWeek));
                } else if ("nfl_post".equals(slatePreset)) {
                    lg = "nfl";
                    extraQs = "&seasontype=3&week=" + Math.max(1, Math.min(5, nflPostWeek));
                }
                rosterClient.fetchLiveScoreboardWithQuery(
                        lg,
                        extraQs,
                        new EspnRosterClient.LiveScoreboardCallback() {
                            @Override
                            public void onSuccess(List<EspnRosterClient.LiveScoreboardGame> games) {
                                loadingScores = false;
                                liveGames = games != null
                                        ? games
                                        : new ArrayList<EspnRosterClient.LiveScoreboardGame>();
                                Wave8ProEcosystemSuite.evaluateMyTeamsLiveAlerts(activity, liveGames);
                                callbacks.onRequestReRender();
                            }

                            @Override
                            public void onError(String message) {
                                loadingScores = false;
                                callbacks.onRequestReRender();
                            }
                        });
            }

            long now = System.currentTimeMillis();
            if (forceExtras || now - lastExtrasLoadedAt > 120000L) {
                lastExtrasLoadedAt = now;
                pool.execute(new Runnable() {
                    @Override
                    public void run() {
                        final List<StandingsRow> parsedStandings = fetchNflStandingsBlocking();
                        final List<Top25Row> parsedTop25 = new ArrayList<>();
                        final String pollName = fetchCfbTop25Blocking(parsedTop25);
                        final List<NewsItem> parsedNews = fetchNewsWireBlocking();

                        mainHandler.post(new Runnable() {
                            @Override
                            public void run() {
                                if (!parsedStandings.isEmpty()) {
                                    nflStandings.clear();
                                    nflStandings.addAll(parsedStandings);
                                }
                                if (!parsedTop25.isEmpty()) {
                                    cfbTop25.clear();
                                    cfbTop25.addAll(parsedTop25);
                                    cfbPollTitle = pollName;
                                }
                                if (!parsedNews.isEmpty()) {
                                    newsWire.clear();
                                    newsWire.addAll(parsedNews);
                                }
                                callbacks.onRequestReRender();
                            }
                        });
                    }
                });
            }
        }

        public View buildScoreboardRedZoneTicker(final UiTheme theme) {
            if (liveGames.isEmpty()) return null;

            List<EspnRosterClient.LiveScoreboardGame> featured = new ArrayList<>(liveGames);
            Collections.sort(featured, new Comparator<EspnRosterClient.LiveScoreboardGame>() {
                @Override
                public int compare(
                        EspnRosterClient.LiveScoreboardGame a,
                        EspnRosterClient.LiveScoreboardGame b) {
                    boolean aFav = isFavoriteTeam(activity, a.league, a.awayAbbrev)
                            || isFavoriteTeam(activity, a.league, a.homeAbbrev);
                    boolean bFav = isFavoriteTeam(activity, b.league, b.awayAbbrev)
                            || isFavoriteTeam(activity, b.league, b.homeAbbrev);
                    if (aFav != bFav) return aFav ? -1 : 1;
                    if (a.isRedZone != b.isRedZone) return a.isRedZone ? -1 : 1;
                    return stateRank(a.state) - stateRank(b.state);
                }

                private int stateRank(String s) {
                    if ("in".equals(s)) return 0;
                    if ("pre".equals(s)) return 1;
                    return 2;
                }
            });

            LinearLayout bar = new LinearLayout(activity);
            bar.setOrientation(LinearLayout.HORIZONTAL);
            bar.setGravity(Gravity.CENTER_VERTICAL);
            bar.setPadding(dp(10), dp(7), dp(10), dp(7));
            bar.setBackground(UiTheme.roundedShape(
                    activity, 0xD8090F17, 18f, theme.glassRimStroke, 1f));

            TextView hubJump = makeChip(
                    getRedZoneCount() > 0 ? ("LIVE • " + getRedZoneCount() + " RZ") : "LIVE HUB",
                    getRedZoneCount() > 0 ? REDZONE_CRIMSON : 0x33FCC934,
                    getRedZoneCount() > 0 ? Color.WHITE : GOLD_BG);
            hubJump.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    callbacks.onSwitchToTab("live");
                }
            });
            bar.addView(hubJump);
            bar.addView(spaceH(8));

            HorizontalScrollView scroll = new HorizontalScrollView(activity);
            scroll.setHorizontalScrollBarEnabled(false);
            LinearLayout row = new LinearLayout(activity);
            row.setOrientation(LinearLayout.HORIZONTAL);

            int max = Math.min(12, featured.size());
            for (int i = 0; i < max; i++) {
                final EspnRosterClient.LiveScoreboardGame g = featured.get(i);
                boolean fav = isFavoriteTeam(activity, g.league, g.awayAbbrev)
                        || isFavoriteTeam(activity, g.league, g.homeAbbrev);
                boolean rev = Wave23LiveGamedayProSuite.isGameScoreRevealed(activity, g.eventId);
                String scorePart = "pre".equals(g.state)
                        ? "vs"
                        : (rev ? (g.awayScore + "-" + g.homeScore) : "••-••");
                String prefix = g.isRedZone ? "RZ • " : (fav ? "★ " : "");
                String txt = prefix + g.awayAbbrev + " " + scorePart + " " + g.homeAbbrev
                        + (g.statusDetail.isEmpty() ? "" : ("  " + g.statusDetail));

                TextView chip = new TextView(activity);
                chip.setText(txt);
                chip.setTextSize(11.2f);
                chip.setTextColor(Color.WHITE);
                ProStudioUi.applyTabularSans(chip, 0.01f);
                chip.setPadding(dp(11), dp(6), dp(11), dp(6));
                chip.setBackground(UiTheme.roundedShape(
                        activity,
                        g.isRedZone ? 0x44FF3B4E : 0x1AFFFFFF,
                        999f,
                        g.isRedZone ? 0xAAFF3B4E : (fav ? 0x88FCC934 : 0x22FFFFFF),
                        1f));
                chip.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        showGameCenterBottomSheet(g, theme);
                    }
                });
                UiTheme.attachSpringPress(chip);
                row.addView(chip);
                if (i < max - 1) row.addView(spaceH(6));
            }
            scroll.addView(row);
            bar.addView(scroll, new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            return bar;
        }

        public void buildFullLiveHubTab(
                final UiTheme theme, LinearLayout contentColumn, int stadiumHeroResId) {
            if ((liveGames.isEmpty()
                            || (("playoffs".equals(activeSection) || "standings".equals(activeSection))
                                    && (nflStandings.isEmpty() || cfbTop25.isEmpty())))
                    && !loadingScores) {
                refreshAllAsync(true);
            }

            HorizontalScrollView heroScroll = new HorizontalScrollView(activity);
            heroScroll.setHorizontalScrollBarEnabled(false);
            LinearLayout heroPills = new LinearLayout(activity);
            heroPills.setOrientation(LinearLayout.HORIZONTAL);

            TextView btnRef = makeChip("Refresh Scores", GOLD_BG, GOLD_FG);
            btnRef.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    refreshAllAsync(true);
                    Toast.makeText(activity, "Refreshing live NFL & NCAA feeds...", Toast.LENGTH_SHORT).show();
                }
            });
            heroPills.addView(btnRef);
            heroPills.addView(spaceH(6));

            boolean alertsOn = Wave8ProEcosystemSuite.isMyTeamAlertsEnabled(activity);
            TextView btnAlerts = makeChip(
                    alertsOn ? "Alerts: ON" : "Alerts: OFF",
                    alertsOn ? 0x334ADE80 : 0xD8111B27,
                    alertsOn ? 0xFF4ADE80 : Color.WHITE);
            btnAlerts.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    boolean nowOn = Wave8ProEcosystemSuite.toggleMyTeamAlerts(activity);
                    Toast.makeText(
                            activity,
                            nowOn ? "My Teams RedZone & Score Alerts ON" : "My Teams Alerts muted",
                            Toast.LENGTH_SHORT).show();
                    callbacks.onRequestReRender();
                }
            });
            heroPills.addView(btnAlerts);
            heroPills.addView(spaceH(6));

            TextView btnBowls = makeChip("Bowls", 0xD8111B27, Color.WHITE);
            btnBowls.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Wave13V5MajorSuite.showPostseasonBowlCenterSheet(
                            activity, theme, rosterClient);
                }
            });
            heroPills.addView(btnBowls);
            heroPills.addView(spaceH(6));

            TextView btnCarAudio = makeChip("Audio", 0xD8111B27, Color.WHITE);
            btnCarAudio.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (activity instanceof MainActivity) {
                        ((MainActivity) activity).openCarAudioMode();
                    } else {
                        Wave12FlagshipSuite.showCarAudioDriveHomeDialog(
                                activity, theme, rosterClient, new StadiumPaAnnouncer(activity));
                    }
                }
            });
            heroPills.addView(btnCarAudio);
            heroScroll.addView(heroPills);

            contentColumn.addView(ProStudioUi.buildPhotographicHeroCard(
                    activity,
                    stadiumHeroResId,
                    theme.primary,
                    "NFL  •  NCAA D1–D3  •  TOP 25  •  REDZONE",
                    "LIVE SCORES & STANDINGS",
                    heroScroll));
            contentColumn.addView(spaceV(10));

            HorizontalScrollView subnavScroll = new HorizontalScrollView(activity);
            subnavScroll.setHorizontalScrollBarEnabled(false);
            LinearLayout subnavPills = new LinearLayout(activity);
            subnavPills.setOrientation(LinearLayout.HORIZONTAL);

            String[][] secs = {
                {"scores", "Scores"},
                {"standings", "Standings & Top 25"},
                {"quadbox", "Quad-Box"},
                {"playoffs", "Playoff Picture"},
                {"fantasy", "Fantasy"},
                {"news", "News"}
            };
            for (int i = 0; i < secs.length; i++) {
                final String secKey = secs[i][0];
                boolean sel = secKey.equals(activeSection);
                TextView pill = makeChip(
                        secs[i][1],
                        sel ? GOLD_BG : theme.glassCardBg,
                        sel ? GOLD_FG : theme.textSecondary);
                pill.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        activeSection = secKey;
                        callbacks.onRequestReRender();
                    }
                });
                subnavPills.addView(pill);
                subnavPills.addView(spaceH(6));
            }
            subnavScroll.addView(subnavPills);
            contentColumn.addView(subnavScroll);
            contentColumn.addView(spaceV(12));

            if ("quadbox".equals(activeSection)) {
                Wave8ProEcosystemSuite.buildQuadBoxWallSection(
                        activity, theme, contentColumn, liveGames, this, callbacks);
            } else if ("fantasy".equals(activeSection)) {
                Wave8ProEcosystemSuite.buildMyFantasySection(
                        activity, theme, contentColumn, liveGames, callbacks);
            } else if ("playoffs".equals(activeSection)) {
                Wave8ProEcosystemSuite.buildPlayoffSimulatorSection(
                        activity, theme, contentColumn, nflStandings, cfbTop25, callbacks);
            } else if ("standings".equals(activeSection)) {
                buildStandingsSection(theme, contentColumn);
            } else if ("news".equals(activeSection)) {
                buildPhotographicNewsSection(theme, contentColumn, stadiumHeroResId);
            } else {
                buildLiveScoresSection(theme, contentColumn);
            }
        }

        private void buildLiveScoresSection(final UiTheme theme, LinearLayout contentColumn) {
            Set<String> favs = loadFavorites(activity);

            contentColumn.addView(
                    Wave23LiveGamedayProSuite.buildInlineLiveAlertAndDvrBanner(
                            activity,
                            theme,
                            rosterClient,
                            liveGames,
                            new Wave23LiveGamedayProSuite.LoadMatchupCallback() {
                                @Override
                                public void onLoadMatchupIntoScorekeeper(
                                        EspnRosterClient.LiveScoreboardGame match,
                                        boolean mirrorLive) {
                                    if (activity instanceof MainActivity) {
                                        ((MainActivity) activity)
                                                .loadEspnMatchupIntoScorekeeper(match, mirrorLive);
                                    } else {
                                        callbacks.onMirrorLiveGame(match);
                                    }
                                }

                                @Override
                                public void onDvrShieldChanged() {
                                    callbacks.onRequestReRender();
                                }
                            }));
            contentColumn.addView(spaceV(10));

            // Wave 10: Multi-Week, Date, College Bowls & CFP, NFL Playoffs Picker + Injury/Tx Wire Pill
            HorizontalScrollView slateScroll = new HorizontalScrollView(activity);
            slateScroll.setHorizontalScrollBarEnabled(false);
            LinearLayout slateRow = new LinearLayout(activity);
            slateRow.setOrientation(LinearLayout.HORIZONTAL);
            slateRow.setGravity(Gravity.CENTER_VERTICAL);

            TextView wireBtn = makeChip("Injury & Tx Wire", GOLD_BG, GOLD_FG);
            wireBtn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Wave10Season2027Suite.showLiveInjuryAndTransactionsSheet(activity, theme);
                }
            });
            slateRow.addView(wireBtn);
            slateRow.addView(spaceH(6));

            boolean isLivePreset = "live".equals(slatePreset);
            TextView liveBtn = makeChip(
                    "Live / Current",
                    isLivePreset ? theme.primary : theme.glassCardBg,
                    isLivePreset ? theme.onPrimary : theme.textSecondary);
            liveBtn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    slatePreset = "live";
                    dateOffsetDays = 0;
                    refreshAllAsync(false);
                    callbacks.onRequestReRender();
                }
            });
            slateRow.addView(liveBtn);
            slateRow.addView(spaceH(5));

            TextView prevDay = makeChip("◀ -1d", theme.glassCardBg, theme.textSecondary);
            prevDay.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (!"date".equals(slatePreset)) {
                        slatePreset = "date";
                        dateOffsetDays = -1;
                    } else {
                        dateOffsetDays -= 1;
                    }
                    refreshAllAsync(false);
                    callbacks.onRequestReRender();
                }
            });
            slateRow.addView(prevDay);
            slateRow.addView(spaceH(4));

            boolean isDatePreset = "date".equals(slatePreset);
            TextView dateChip = makeChip(
                    isDatePreset ? formatDateReadable(dateOffsetDays) : "Today",
                    isDatePreset ? theme.primary : theme.glassCardBg,
                    isDatePreset ? theme.onPrimary : theme.textSecondary);
            dateChip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    slatePreset = "date";
                    refreshAllAsync(false);
                    callbacks.onRequestReRender();
                }
            });
            slateRow.addView(dateChip);
            slateRow.addView(spaceH(4));

            TextView nextDay = makeChip("+1d ▶", theme.glassCardBg, theme.textSecondary);
            nextDay.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (!"date".equals(slatePreset)) {
                        slatePreset = "date";
                        dateOffsetDays = 1;
                    } else {
                        dateOffsetDays += 1;
                    }
                    refreshAllAsync(false);
                    callbacks.onRequestReRender();
                }
            });
            slateRow.addView(nextDay);
            slateRow.addView(spaceH(6));

            boolean isBowls = "bowls".equals(slatePreset);
            TextView bowlsBtn = makeChip(
                    "Bowls & CFP",
                    isBowls ? theme.primary : theme.glassCardBg,
                    isBowls ? theme.onPrimary : theme.textSecondary);
            bowlsBtn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    slatePreset = "bowls";
                    activeScoreFilter = "all";
                    refreshAllAsync(false);
                    callbacks.onRequestReRender();
                }
            });
            slateRow.addView(bowlsBtn);
            slateRow.addView(spaceH(6));

            for (final int wk : new int[] {15, 16, 17, 18}) {
                boolean selWk = "nfl_reg".equals(slatePreset) && nflWeek == wk;
                TextView wkChip = makeChip(
                        "NFL Wk " + wk,
                        selWk ? theme.primary : theme.glassCardBg,
                        selWk ? theme.onPrimary : theme.textSecondary);
                wkChip.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        slatePreset = "nfl_reg";
                        nflWeek = wk;
                        activeScoreFilter = "all";
                        refreshAllAsync(false);
                        callbacks.onRequestReRender();
                    }
                });
                slateRow.addView(wkChip);
                slateRow.addView(spaceH(5));
            }

            String[][] postRounds = {
                {"1", "Wild Card"},
                {"2", "Divisional"},
                {"3", "Conf Champ"},
                {"5", "Super Bowl"}
            };
            for (final String[] pr : postRounds) {
                final int rNum = Integer.parseInt(pr[0]);
                boolean selPr = "nfl_post".equals(slatePreset) && nflPostWeek == rNum;
                TextView prChip = makeChip(
                        pr[1],
                        selPr ? theme.primary : theme.glassCardBg,
                        selPr ? theme.onPrimary : theme.textSecondary);
                prChip.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        slatePreset = "nfl_post";
                        nflPostWeek = rNum;
                        activeScoreFilter = "all";
                        refreshAllAsync(false);
                        callbacks.onRequestReRender();
                    }
                });
                slateRow.addView(prChip);
                slateRow.addView(spaceH(5));
            }

            slateScroll.addView(slateRow);
            contentColumn.addView(slateScroll);
            contentColumn.addView(spaceV(8));

            HorizontalScrollView fScroll = new HorizontalScrollView(activity);
            fScroll.setHorizontalScrollBarEnabled(false);
            LinearLayout fRow = new LinearLayout(activity);
            fRow.setOrientation(LinearLayout.HORIZONTAL);

            String[][] filters = {
                {"all", "All (" + liveGames.size() + ")"},
                {"favs", "My Teams (" + favs.size() + ")"},
                {"redzone", "Live & RedZone"},
                {"nfl", "NFL"},
                {"top25", "NCAA Top 25"},
                {"ncaa", "All NCAA"}
            };
            for (final String[] f : filters) {
                boolean sel = f[0].equals(activeScoreFilter);
                TextView chip = makeChip(
                        f[1],
                        sel ? theme.primary : theme.glassCardBg,
                        sel ? theme.onPrimary : theme.textSecondary);
                chip.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        activeScoreFilter = f[0];
                        callbacks.onRequestReRender();
                    }
                });
                fRow.addView(chip);
                fRow.addView(spaceH(6));
            }
            fScroll.addView(fRow);
            contentColumn.addView(fScroll);
            contentColumn.addView(spaceV(10));

            // Search input
            final EditText etSearch = new EditText(activity);
            etSearch.setHint("Filter team (e.g. Eagles, Chiefs, Penn State, Ohio State)...");
            etSearch.setHintTextColor(theme.textSecondary);
            etSearch.setTextColor(theme.textPrimary);
            etSearch.setTextSize(13f);
            etSearch.setSingleLine(true);
            etSearch.setText(searchQuery);
            etSearch.setPadding(dp(14), dp(9), dp(14), dp(9));
            etSearch.setBackground(UiTheme.roundedShape(
                    activity, theme.glassCardBg, 999f, theme.glassRimStroke, 1f));
            etSearch.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {}

                @Override
                public void afterTextChanged(Editable s) {
                    String next = s.toString().trim();
                    if (!next.equals(searchQuery)) {
                        searchQuery = next;
                    }
                }
            });
            etSearch.setOnEditorActionListener(new TextView.OnEditorActionListener() {
                @Override
                public boolean onEditorAction(TextView v, int actionId, android.view.KeyEvent event) {
                    callbacks.onRequestReRender();
                    return true;
                }
            });
            contentColumn.addView(etSearch);
            contentColumn.addView(spaceV(12));

            List<EspnRosterClient.LiveScoreboardGame> filtered = new ArrayList<>();
            String qLower = searchQuery.toLowerCase(Locale.US);
            for (EspnRosterClient.LiveScoreboardGame g : liveGames) {
                boolean isFav = isFavoriteTeam(activity, g.league, g.awayAbbrev)
                        || isFavoriteTeam(activity, g.league, g.homeAbbrev);
                if ("favs".equals(activeScoreFilter) && !isFav) continue;
                if ("redzone".equals(activeScoreFilter) && !g.isRedZone && !"in".equals(g.state)) continue;
                if ("nfl".equals(activeScoreFilter) && !"nfl".equals(g.league)) continue;
                if ("top25".equals(activeScoreFilter) && !(g.awayRank > 0 || g.homeRank > 0)) continue;
                if ("ncaa".equals(activeScoreFilter) && !"college-football".equals(g.league)) continue;
                if (!qLower.isEmpty()) {
                    String hay = (g.awayName + " " + g.homeName + " " + g.awayAbbrev + " " + g.homeAbbrev)
                            .toLowerCase(Locale.US);
                    if (!hay.contains(qLower)) continue;
                }
                filtered.add(g);
            }

            if (filtered.isEmpty()) {
                LinearLayout empty = makeCard(theme, theme.glassCardBg);
                TextView tv = makeLabel(
                        loadingScores
                                ? "Loading selected NFL & NCAA slate..."
                                : "No matchups scheduled on this slate/filter. Tap Live / Current, Bowls & CFP, or another week above.",
                        13f, theme.textSecondary, false);
                empty.addView(tv);
                contentColumn.addView(empty);
                return;
            }

            int limit = Math.min(65, filtered.size());
            List<EspnRosterClient.LiveScoreboardGame> capped = filtered.subList(0, limit);

            if ("nfl".equals(activeScoreFilter)
                    || "ncaa".equals(activeScoreFilter)
                    || "top25".equals(activeScoreFilter)
                    || "favs".equals(activeScoreFilter)) {
                String hdrTitle =
                        "nfl".equals(activeScoreFilter)
                                ? "NFL — NATIONAL FOOTBALL LEAGUE"
                                : "favs".equals(activeScoreFilter)
                                        ? "★ MY FAVORITE ORGANIZATIONS"
                                        : "NCAA — COLLEGE FOOTBALL";
                int hdrAccent =
                        "nfl".equals(activeScoreFilter)
                                ? 0xFFC084FC
                                : "favs".equals(activeScoreFilter) ? GOLD_BG : 0xFF60A5FA;
                appendLiveOrgSection(contentColumn, theme, hdrTitle, capped, hdrAccent);
                return;
            }

            List<EspnRosterClient.LiveScoreboardGame> favList = new ArrayList<>();
            List<EspnRosterClient.LiveScoreboardGame> nflList = new ArrayList<>();
            List<EspnRosterClient.LiveScoreboardGame> ncaaList = new ArrayList<>();
            for (int i = 0; i < capped.size(); i++) {
                EspnRosterClient.LiveScoreboardGame g = capped.get(i);
                if (isFavoriteTeam(activity, g.league, g.awayAbbrev)
                        || isFavoriteTeam(activity, g.league, g.homeAbbrev)) {
                    favList.add(g);
                }
                if ("nfl".equals(g.league)) nflList.add(g);
                else ncaaList.add(g);
            }

            if (!favList.isEmpty()) {
                appendLiveOrgSection(
                        contentColumn, theme, "★ MY FAVORITE ORGANIZATIONS", favList, GOLD_BG);
            }
            if (!nflList.isEmpty()) {
                appendLiveOrgSection(
                        contentColumn,
                        theme,
                        "NFL — NATIONAL FOOTBALL LEAGUE",
                        nflList,
                        0xFFC084FC);
            }
            if (!ncaaList.isEmpty()) {
                appendLiveOrgSection(
                        contentColumn, theme, "NCAA — COLLEGE FOOTBALL", ncaaList, 0xFF60A5FA);
            }
        }

        private void appendLiveOrgSection(
                LinearLayout parent,
                UiTheme theme,
                String orgTitle,
                List<EspnRosterClient.LiveScoreboardGame> games,
                int accentColor) {
            LinearLayout sec = new LinearLayout(activity);
            sec.setOrientation(LinearLayout.VERTICAL);
            sec.setPadding(dp(14), dp(12), dp(14), dp(12));
            sec.setBackground(
                    UiTheme.roundedShape(activity, 0xCC0D1520, 22f, accentColor, 1.3f));

            LinearLayout head = new LinearLayout(activity);
            head.setOrientation(LinearLayout.HORIZONTAL);
            head.setGravity(Gravity.CENTER_VERTICAL);
            TextView tvT = makeLabel(orgTitle, 12.5f, accentColor, true);
            ProStudioUi.applyMicroLabel(tvT);
            head.addView(
                    tvT,
                    new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            head.addView(
                    makeMicroPill(
                            games.size() + (games.size() == 1 ? " GAME" : " GAMES"),
                            0x22FFFFFF,
                            accentColor));
            sec.addView(head);
            sec.addView(spaceV(10));

            for (int i = 0; i < games.size(); i++) {
                sec.addView(buildAppleSportsMatchupCard(games.get(i), theme));
                if (i < games.size() - 1) sec.addView(spaceV(10));
            }
            parent.addView(sec);
            parent.addView(spaceV(14));
        }

        private View buildAppleSportsMatchupCard(
                final EspnRosterClient.LiveScoreboardGame g, final UiTheme theme) {
            boolean isLive = "in".equals(g.state);
            LinearLayout card = new LinearLayout(activity);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(dp(16), dp(14), dp(16), dp(14));
            card.setBackground(UiTheme.roundedShape(
                    activity,
                    0xEB0B111A,
                    22f,
                    g.isRedZone ? REDZONE_CRIMSON : theme.glassRimStroke,
                    g.isRedZone ? 1.8f : 1f));

            if (g.eventHeadline != null && !g.eventHeadline.isEmpty()) {
                TextView hl = makeLabel(g.eventHeadline.toUpperCase(Locale.US), 10f, GOLD_BG, true);
                ProStudioUi.applyMicroLabel(hl);
                card.addView(hl);
                card.addView(spaceV(5));
            }

            // Top status & TV network bar
            LinearLayout top = new LinearLayout(activity);
            top.setOrientation(LinearLayout.HORIZONTAL);
            top.setGravity(Gravity.CENTER_VERTICAL);

            TextView lgBadge = makeMicroPill(
                    "nfl".equals(g.league) ? "NFL" : "NCAA", 0x22FFFFFF, Color.WHITE);
            top.addView(lgBadge);
            top.addView(spaceH(6));

            if (g.isRedZone) {
                top.addView(makeMicroPill("RED ZONE", REDZONE_CRIMSON, Color.WHITE));
                top.addView(spaceH(6));
            } else if (isLive) {
                top.addView(makeMicroPill("LIVE", 0x3350E39A, 0xFF50E39A));
                top.addView(spaceH(6));
            }

            TextView stTv = makeLabel(g.statusDetail, 11.5f, GOLD_BG, true);
            ProStudioUi.applyTabularSans(stTv, 0.02f);
            top.addView(stTv, new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            if (!g.broadcast.isEmpty()) {
                TextView tvNet = makeLabel(g.broadcast, 10.5f, 0xAAFFFFFF, true);
                ProStudioUi.applyMicroLabel(tvNet);
                top.addView(tvNet);
                top.addView(spaceH(6));
            }
            boolean qPinned = Wave8ProEcosystemSuite.isQuadPinned(activity, g.league, g.eventId);
            TextView qPin = makeMicroPill("4-UP", qPinned ? GOLD_BG : 0x22FFFFFF, qPinned ? GOLD_FG : Color.WHITE);
            qPin.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    boolean added = Wave8ProEcosystemSuite.toggleQuadPin(activity, g.league, g.eventId);
                    Toast.makeText(
                            activity,
                            added ? "Pinned to Quad-Box 4-Up Wall" : "Unpinned from Quad-Box",
                            Toast.LENGTH_SHORT).show();
                    callbacks.onRequestReRender();
                }
            });
            top.addView(qPin);
            card.addView(top);
            card.addView(spaceV(10));

            // Away & Home Team Rows
            final boolean dvrOn = Wave23LiveGamedayProSuite.isDvrSpoilerShieldEnabled(activity);
            final boolean scoreRevealed =
                    Wave23LiveGamedayProSuite.isGameScoreRevealed(activity, g.eventId);
            card.addView(buildMatchupTeamRow(
                    g.league,
                    g.awayName,
                    g.awayAbbrev,
                    parseHexSafe(g.awayColorHex, 0xFFC44D21),
                    g.awayLogoUrl,
                    g.awayRank,
                    g.awayRecord,
                    "pre".equals(g.state) ? "—" : (scoreRevealed ? String.valueOf(g.awayScore) : "••"),
                    isLive && scoreRevealed && "away".equals(g.possessionSide)));
            card.addView(spaceV(8));
            card.addView(buildMatchupTeamRow(
                    g.league,
                    g.homeName,
                    g.homeAbbrev,
                    parseHexSafe(g.homeColorHex, 0xFF1B5E3A),
                    g.homeLogoUrl,
                    g.homeRank,
                    g.homeRecord,
                    "pre".equals(g.state) ? "—" : (scoreRevealed ? String.valueOf(g.homeScore) : "••"),
                    isLive && scoreRevealed && "home".equals(g.possessionSide)));

            // Live Down & Distance situation pill
            if (isLive && scoreRevealed) {
                card.addView(spaceV(9));
                String ord = g.down == 1 ? "1ST" : g.down == 2 ? "2ND" : g.down == 3 ? "3RD" : "4TH";
                String sitTxt = ord + " & " + g.yardsToGo
                        + (g.possessionText.isEmpty() ? "" : ("  •  " + g.possessionText));
                TextView sitTv = makeLabel(sitTxt, 11.2f, 0xDDFFFFFF, true);
                ProStudioUi.applyTabularSans(sitTv, 0.03f);
                sitTv.setPadding(dp(10), dp(5), dp(10), dp(5));
                sitTv.setBackground(UiTheme.roundedShape(activity, 0x16FFFFFF, 10f, 0, 0f));
                card.addView(sitTv);
            }

            // Top Performer Headshot Strip on Game Card
            if (scoreRevealed && !g.topLeaderName.isEmpty() && !g.topLeaderStat.isEmpty()) {
                card.addView(spaceV(8));
                LinearLayout leadRow = new LinearLayout(activity);
                leadRow.setOrientation(LinearLayout.HORIZONTAL);
                leadRow.setGravity(Gravity.CENTER_VERTICAL);
                leadRow.setPadding(dp(8), dp(6), dp(10), dp(6));
                leadRow.setBackground(UiTheme.roundedShape(activity, 0x12FFFFFF, 12f, 0, 0f));

                ProStudioUi.HeadshotAvatarView hs = new ProStudioUi.HeadshotAvatarView(activity);
                hs.bindAvatar(g.topLeaderName, "", g.topLeaderHeadshot, null, GOLD_BG);
                LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(dp(28), dp(28));
                hlp.rightMargin = dp(8);
                leadRow.addView(hs, hlp);

                TextView leadTxt = makeLabel(
                        g.topLeaderName + "  •  " + g.topLeaderStat, 11.2f, 0xEEFFFFFF, true);
                ProStudioUi.applyTabularSans(leadTxt, 0.01f);
                leadRow.addView(leadTxt);
                card.addView(leadRow);
            }

            card.addView(spaceV(10));

            // Action Buttons: [Reveal/Hide] | Game Center | Load Scorekeeper
            LinearLayout acts = new LinearLayout(activity);
            acts.setOrientation(LinearLayout.HORIZONTAL);

            if (dvrOn && !"pre".equals(g.state)) {
                TextView btnRev = makeChip(
                        scoreRevealed ? "Hide" : "Reveal",
                        0x28FCC934,
                        GOLD_BG);
                btnRev.setGravity(Gravity.CENTER);
                btnRev.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Wave23LiveGamedayProSuite.toggleGameScoreRevealed(g.eventId);
                        callbacks.onRequestReRender();
                    }
                });
                acts.addView(btnRev, new LinearLayout.LayoutParams(
                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.85f));
                acts.addView(spaceH(6));
            }

            TextView btnGc = makeChip("Game Center", 0x22FFFFFF, Color.WHITE);
            btnGc.setGravity(Gravity.CENTER);
            btnGc.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    showGameCenterBottomSheet(g, theme);
                }
            });
            acts.addView(btnGc, new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            acts.addView(spaceH(8));

            TextView btnMirror = makeChip("Load Scorekeeper", GOLD_BG, GOLD_FG);
            btnMirror.setGravity(Gravity.CENTER);
            btnMirror.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    callbacks.onMirrorLiveGame(g);
                }
            });
            acts.addView(btnMirror, new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.15f));

            card.addView(acts);
            card.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    showGameCenterBottomSheet(g, theme);
                }
            });
            return card;
        }

        private View buildMatchupTeamRow(
                final String league,
                final String teamName,
                final String abbrev,
                int teamColor,
                String logoUrl,
                int rank,
                String record,
                String scoreDisplay,
                boolean hasBall) {
            LinearLayout row = new LinearLayout(activity);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);

            boolean fav = isFavoriteTeam(activity, league, abbrev);
            TextView star = makeLabel("★", 16f, fav ? GOLD_BG : 0x44FFFFFF, true);
            star.setPadding(0, dp(2), dp(8), dp(2));
            star.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    boolean added = toggleFavoriteTeam(activity, league, abbrev);
                    Toast.makeText(
                            activity,
                            added ? ("Pinned " + teamName + " to My Teams") : ("Unpinned " + teamName),
                            Toast.LENGTH_SHORT).show();
                    callbacks.onRequestReRender();
                }
            });
            row.addView(star);

            ProStudioUi.TeamCrestView crest = new ProStudioUi.TeamCrestView(activity);
            crest.bindTeam(teamName, teamColor, logoUrl, hasBall);
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(dp(28), dp(28));
            clp.rightMargin = dp(8);
            row.addView(crest, clp);

            if (rank > 0) {
                TextView rk = makeLabel("#" + rank + " ", 12f, GOLD_BG, true);
                ProStudioUi.applyTabularDisplay(rk, 0f);
                row.addView(rk);
            }

            TextView tvName = makeLabel(teamName.toUpperCase(Locale.US), 16.5f, Color.WHITE, true);
            ProStudioUi.applyTabularDisplay(tvName, 0.02f);
            tvName.setMaxLines(1);
            tvName.setEllipsize(TextUtils.TruncateAt.END);
            row.addView(tvName);

            if (!record.isEmpty()) {
                TextView rec = makeLabel("  " + record, 10.5f, 0x99FFFFFF, false);
                ProStudioUi.applyTabularSans(rec, 0.01f);
                row.addView(rec);
            }

            if (hasBall) {
                TextView dot = makeLabel("  ●", 11f, GOLD_BG, true);
                row.addView(dot);
            }

            View flex = new View(activity);
            row.addView(flex, new LinearLayout.LayoutParams(0, 1, 1f));

            TextView sc = makeLabel(scoreDisplay, 24f, Color.WHITE, true);
            ProStudioUi.applyTabularDisplay(sc, -0.01f);
            row.addView(sc);
            return row;
        }

        private void buildStandingsSection(final UiTheme theme, LinearLayout contentColumn) {
            LinearLayout card = makeCard(theme, theme.glassCardBg);

            LinearLayout tabRow = new LinearLayout(activity);
            tabRow.setOrientation(LinearLayout.HORIZONTAL);
            tabRow.setPadding(dp(4), dp(4), dp(4), dp(4));
            tabRow.setBackground(UiTheme.roundedShape(
                    activity, theme.glassTileBg, 999f, theme.glassRimStroke, 1f));

            String[][] tabs = {
                {"AFC", "AFC"},
                {"NFC", "NFC"},
                {"DRAFT", "DRAFT 1-32"},
                {"TOP25", "TOP 25"}
            };
            for (int i = 0; i < tabs.length; i++) {
                final String key = tabs[i][0];
                boolean sel = key.equals(activeStandingsTab);
                TextView btn = makeLabel(
                        tabs[i][1], 11f, sel ? theme.onPrimary : theme.textSecondary, true);
                ProStudioUi.applyMicroLabel(btn);
                btn.setGravity(Gravity.CENTER);
                btn.setMinimumHeight(dp(36));
                if (sel) {
                    btn.setBackground(UiTheme.roundedShape(activity, theme.primary, 999f, 0, 0f));
                }
                btn.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        activeStandingsTab = key;
                        callbacks.onRequestReRender();
                    }
                });
                tabRow.addView(btn, new LinearLayout.LayoutParams(
                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            }
            card.addView(tabRow);
            card.addView(spaceV(12));

            if ("DRAFT".equals(activeStandingsTab)) {
                Wave10Season2027Suite.appendDraftOrderAndBubbleRows(activity, theme, card, nflStandings);
            } else if ("TOP25".equals(activeStandingsTab)) {
                TextView pollHdr = makeLabel(cfbPollTitle.toUpperCase(Locale.US), 10.5f, GOLD_BG, true);
                ProStudioUi.applyMicroLabel(pollHdr);
                card.addView(pollHdr);
                card.addView(spaceV(8));

                if (cfbTop25.isEmpty()) {
                    card.addView(makeLabel("Loading NCAA Top 25 rankings...", 12.5f, theme.textSecondary, false));
                } else {
                    for (final Top25Row r : cfbTop25) {
                        boolean inCfp = r.rank <= 12;
                        LinearLayout row = new LinearLayout(activity);
                        row.setOrientation(LinearLayout.HORIZONTAL);
                        row.setGravity(Gravity.CENTER_VERTICAL);
                        row.setPadding(dp(10), dp(8), dp(10), dp(8));
                        row.setBackground(UiTheme.roundedShape(
                                activity,
                                inCfp ? 0x1AFCC934 : theme.glassTileBg,
                                14f,
                                inCfp ? 0x55FCC934 : theme.glassRimStroke,
                                1f));

                        TextView rk = makeLabel("#" + r.rank, 14f, GOLD_BG, true);
                        ProStudioUi.applyTabularDisplay(rk, 0f);
                        rk.setWidth(dp(34));
                        row.addView(rk);

                        ProStudioUi.TeamCrestView crest = new ProStudioUi.TeamCrestView(activity);
                        crest.bindTeam(r.name, r.colorInt, r.logoUrl, false);
                        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(dp(26), dp(26));
                        clp.rightMargin = dp(8);
                        row.addView(crest, clp);

                        LinearLayout mid = new LinearLayout(activity);
                        mid.setOrientation(LinearLayout.VERTICAL);
                        mid.addView(makeLabel(r.name, 13.5f, theme.textPrimary, true));
                        mid.addView(makeLabel(
                                r.record + (r.points > 0 ? (" • " + r.points + " Poll Pts") : ""),
                                10.5f, theme.textSecondary, false));
                        row.addView(mid, new LinearLayout.LayoutParams(
                                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                        String trTxt = r.trend > 0
                                ? ("▲" + r.trend)
                                : (r.trend < 0 ? ("▼" + Math.abs(r.trend)) : "—");
                        int trCol = r.trend > 0
                                ? 0xFF50E39A
                                : (r.trend < 0 ? 0xFFFF5C6C : theme.textSecondary);
                        TextView trTv = makeLabel(trTxt, 11.5f, trCol, true);
                        ProStudioUi.applyTabularSans(trTv, 0f);
                        row.addView(trTv);

                        row.setOnClickListener(new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                Wave9UtilitySuite.showTeamSeasonScheduleSheet(
                                        activity, theme, "college-football", "", r.abbrev, r.name);
                            }
                        });
                        UiTheme.attachSpringPress(row);

                        card.addView(row);
                        card.addView(spaceV(5));
                    }
                }
            } else {
                List<StandingsRow> confList = new ArrayList<>();
                for (StandingsRow sr : nflStandings) {
                    if (sr.conference.toUpperCase(Locale.US).contains(activeStandingsTab)) {
                        confList.add(sr);
                    }
                }
                if (confList.isEmpty()) confList.addAll(nflStandings);

                if (confList.isEmpty()) {
                    card.addView(makeLabel("Loading NFL Playoff Picture...", 12.5f, theme.textSecondary, false));
                } else {
                    for (int i = 0; i < confList.size(); i++) {
                        final StandingsRow t = confList.get(i);
                        int seed = t.seed > 0 ? t.seed : (i + 1);
                        boolean inPlayoffs = seed <= 7;

                        LinearLayout row = new LinearLayout(activity);
                        row.setOrientation(LinearLayout.HORIZONTAL);
                        row.setGravity(Gravity.CENTER_VERTICAL);
                        row.setPadding(dp(10), dp(8), dp(10), dp(8));
                        row.setBackground(UiTheme.roundedShape(
                                activity,
                                inPlayoffs ? 0x1AFCC934 : theme.glassTileBg,
                                14f,
                                inPlayoffs ? 0x55FCC934 : theme.glassRimStroke,
                                1f));

                        TextView sd = makeLabel(String.valueOf(seed), 14.5f, GOLD_BG, true);
                        ProStudioUi.applyTabularDisplay(sd, 0f);
                        sd.setWidth(dp(26));
                        row.addView(sd);

                        ProStudioUi.TeamCrestView crest = new ProStudioUi.TeamCrestView(activity);
                        crest.bindTeam(t.name, t.colorInt, t.logoUrl, false);
                        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(dp(26), dp(26));
                        clp.rightMargin = dp(8);
                        row.addView(crest, clp);

                        LinearLayout mid = new LinearLayout(activity);
                        mid.setOrientation(LinearLayout.VERTICAL);
                        mid.addView(makeLabel(t.name, 13.5f, theme.textPrimary, true));
                        mid.addView(makeLabel(
                                (inPlayoffs ? "PLAYOFF SEED" : "IN THE HUNT")
                                        + (t.streak.isEmpty() ? "" : (" • " + t.streak))
                                        + " • Schedule & TV",
                                10f, theme.textSecondary, true));
                        row.addView(mid, new LinearLayout.LayoutParams(
                                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                        LinearLayout right = new LinearLayout(activity);
                        right.setOrientation(LinearLayout.VERTICAL);
                        right.setGravity(Gravity.END);
                        TextView recTv = makeLabel(t.record, 13f, theme.textPrimary, true);
                        ProStudioUi.applyTabularSans(recTv, 0.02f);
                        right.addView(recTv);
                        TextView dfTv = makeLabel("DIFF " + t.diff, 10f, theme.textSecondary, true);
                        ProStudioUi.applyTabularSans(dfTv, 0.02f);
                        right.addView(dfTv);
                        row.addView(right);

                        row.setOnClickListener(new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                Wave9UtilitySuite.showTeamSeasonScheduleSheet(
                                        activity, theme, "nfl", t.teamId, t.abbrev, t.name);
                            }
                        });
                        UiTheme.attachSpringPress(row);

                        card.addView(row);
                        card.addView(spaceV(5));
                    }
                }
            }
            contentColumn.addView(card);
        }

        private void buildPhotographicNewsSection(
                UiTheme theme, LinearLayout contentColumn, int fallbackResId) {
            if (newsWire.isEmpty()) {
                LinearLayout empty = makeCard(theme, theme.glassCardBg);
                empty.addView(makeLabel(
                        "Loading live photographic NFL & College headlines...",
                        13f, theme.textSecondary, false));
                contentColumn.addView(empty);
                return;
            }

            for (final NewsItem n : newsWire) {
                LinearLayout card = new LinearLayout(activity);
                card.setOrientation(LinearLayout.VERTICAL);
                card.setGravity(Gravity.BOTTOM);
                card.setMinimumHeight(dp(196));
                card.setPadding(dp(16), dp(22), dp(16), dp(15));
                card.setBackground(ProStudioUi.createRemotePhotoCardDrawable(
                        activity, n.imageUrl, fallbackResId, 22f, card));

                TextView pill = makeMicroPill(n.league, GOLD_BG, GOLD_FG);
                LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                plp.bottomMargin = dp(6);
                card.addView(pill, plp);

                TextView head = makeLabel(n.headline, 18.5f, Color.WHITE, true);
                ProStudioUi.applyTabularDisplay(head, 0.01f);
                card.addView(head);

                if (!n.description.isEmpty()) {
                    card.addView(spaceV(3));
                    TextView desc = makeLabel(n.description, 12f, 0xDDFFFFFF, false);
                    desc.setMaxLines(2);
                    desc.setEllipsize(TextUtils.TruncateAt.END);
                    card.addView(desc);
                }

                if (!n.articleUrl.isEmpty()) {
                    card.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            try {
                                Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(n.articleUrl));
                                activity.startActivity(i);
                            } catch (Exception ignored) {
                            }
                        }
                    });
                    UiTheme.attachSpringPress(card);
                }

                contentColumn.addView(card);
                contentColumn.addView(spaceV(10));
            }
        }

        public void showGameCenterBottomSheet(
                final EspnRosterClient.LiveScoreboardGame g, final UiTheme theme) {
            LinearLayout sheetBody = new LinearLayout(activity);
            sheetBody.setOrientation(LinearLayout.VERTICAL);
            final Dialog dlg = createBottomSheetDialog(activity, theme, sheetBody);

            LinearLayout hdr = new LinearLayout(activity);
            hdr.setOrientation(LinearLayout.HORIZONTAL);
            hdr.setGravity(Gravity.CENTER_VERTICAL);
            TextView title = makeLabel(
                    g.awayAbbrev + " " + g.awayScore + "  —  " + g.homeScore + " " + g.homeAbbrev,
                    20f, theme.textPrimary, true);
            ProStudioUi.applyTabularDisplay(title, 0.02f);
            hdr.addView(title, new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            TextView btnClose = makeChip("Close", theme.glassTileBg, theme.textSecondary);
            btnClose.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    dlg.dismiss();
                }
            });
            hdr.addView(btnClose);
            sheetBody.addView(hdr);
            sheetBody.addView(spaceV(8));

            LinearLayout quickBar = new LinearLayout(activity);
            quickBar.setOrientation(LinearLayout.HORIZONTAL);
            TextView btnAwaySched = makeChip(g.awayAbbrev + " Sched & TV", theme.glassTileBg, Color.WHITE);
            btnAwaySched.setGravity(Gravity.CENTER);
            btnAwaySched.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Wave9UtilitySuite.showTeamSeasonScheduleSheet(
                            activity, theme, g.league, g.awayTeamId, g.awayAbbrev, g.awayName);
                }
            });
            quickBar.addView(btnAwaySched, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            quickBar.addView(spaceH(6));

            TextView btnHomeSched = makeChip(g.homeAbbrev + " Sched & TV", theme.glassTileBg, Color.WHITE);
            btnHomeSched.setGravity(Gravity.CENTER);
            btnHomeSched.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Wave9UtilitySuite.showTeamSeasonScheduleSheet(
                            activity, theme, g.league, g.homeTeamId, g.homeAbbrev, g.homeName);
                }
            });
            quickBar.addView(btnHomeSched, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            quickBar.addView(spaceH(6));

            TextView btnWx = makeChip("Kickoff Wx", theme.glassTileBg, GOLD_BG);
            btnWx.setGravity(Gravity.CENTER);
            btnWx.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    String q = (!g.venueCity.isEmpty() && !g.venueState.isEmpty())
                            ? (g.venueCity + ", " + g.venueState)
                            : (!g.venueName.isEmpty() ? g.venueName : g.homeName);
                    Wave9UtilitySuite.showKickoffWeatherForecastSheet(
                            activity,
                            theme,
                            q,
                            g.venueName,
                            g.kickoffIso,
                            g.venueIndoor,
                            g.awayAbbrev + " @ " + g.homeAbbrev);
                }
            });
            quickBar.addView(btnWx);
            sheetBody.addView(quickBar);
            sheetBody.addView(spaceV(6));

            TextView btnMirror = makeChip(
                    "Mirror Live Drive on Scoreboard & Jumbotron", GOLD_BG, GOLD_FG);
            btnMirror.setGravity(Gravity.CENTER);
            btnMirror.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    dlg.dismiss();
                    callbacks.onMirrorLiveGame(g);
                }
            });
            sheetBody.addView(btnMirror);
            sheetBody.addView(spaceV(8));

            final LinearLayout tabBar = new LinearLayout(activity);
            tabBar.setOrientation(LinearLayout.HORIZONTAL);
            tabBar.setPadding(dp(4), dp(4), dp(4), dp(4));
            tabBar.setBackground(UiTheme.roundedShape(
                    activity, theme.glassTileBg, 999f, theme.glassRimStroke, 1f));
            sheetBody.addView(tabBar);
            sheetBody.addView(spaceV(10));

            final LinearLayout dynamicHost = new LinearLayout(activity);
            dynamicHost.setOrientation(LinearLayout.VERTICAL);
            dynamicHost.addView(makeLabel(
                    "Loading live team stat bars, injuries, 3-deep lineups & fantasy FPTS...",
                    12.5f, theme.textSecondary, false));
            sheetBody.addView(dynamicHost);
            dlg.show();

            pool.execute(new Runnable() {
                @Override
                public void run() {
                    try {
                        final JSONObject sum = EspnRosterClient.getJson(
                                "https://site.api.espn.com/apis/site/v2/sports/football/"
                                        + g.league + "/summary?event=" + g.eventId);
                        mainHandler.post(new Runnable() {
                            @Override
                            public void run() {
                                final String[] activePane = {"overview"};
                                final String[][] panes = {
                                    {"overview", "OVERVIEW"},
                                    {"injuries", "INJURIES & 3-DEEP"},
                                    {"fantasy", "FANTASY FPTS"}
                                };
                                final Runnable rebuildPane = new Runnable() {
                                    @Override
                                    public void run() {
                                        tabBar.removeAllViews();
                                        for (int i = 0; i < panes.length; i++) {
                                            final String pKey = panes[i][0];
                                            boolean sel = pKey.equals(activePane[0]);
                                            TextView tb = makeLabel(
                                                    panes[i][1],
                                                    10.2f,
                                                    sel ? GOLD_FG : theme.textSecondary,
                                                    true);
                                            ProStudioUi.applyMicroLabel(tb);
                                            tb.setGravity(Gravity.CENTER);
                                            tb.setMinimumHeight(dp(34));
                                            if (sel) {
                                                tb.setBackground(UiTheme.roundedShape(activity, GOLD_BG, 999f, 0, 0f));
                                            }
                                            final Runnable selfRef = this;
                                            tb.setOnClickListener(new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    activePane[0] = pKey;
                                                    selfRef.run();
                                                }
                                            });
                                            tabBar.addView(tb, new LinearLayout.LayoutParams(
                                                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                                        }
                                        if ("injuries".equals(activePane[0])) {
                                            Wave8ProEcosystemSuite.renderGameCenterInjuriesAndDepth(
                                                    activity, theme, dynamicHost, sum, g);
                                        } else if ("fantasy".equals(activePane[0])) {
                                            Wave8ProEcosystemSuite.renderGameCenterFantasyPlayers(
                                                    activity, theme, dynamicHost, sum, g);
                                        } else {
                                            renderGameCenterSummaryInto(dynamicHost, sum, g, theme);
                                        }
                                    }
                                };
                                rebuildPane.run();
                            }
                        });
                    } catch (Exception e) {
                        mainHandler.post(new Runnable() {
                            @Override
                            public void run() {
                                dynamicHost.removeAllViews();
                                dynamicHost.addView(makeLabel(
                                        g.lastPlayText.isEmpty()
                                                ? "Detailed box score will populate at kickoff."
                                                : ("Latest Play: " + g.lastPlayText),
                                        12.5f, theme.textSecondary, false));
                            }
                        });
                    }
                }
            });
        }

        private void renderGameCenterSummaryInto(
                LinearLayout host,
                JSONObject sum,
                final EspnRosterClient.LiveScoreboardGame g,
                final UiTheme theme) {
            host.removeAllViews();
            int awayCol = parseHexSafe(g.awayColorHex, 0xFFC44D21);
            int homeCol = parseHexSafe(g.homeColorHex, 0xFF1B5E3A);

            // 1. Headshot Leaders
            JSONArray leadersArr = sum.optJSONArray("leaders");
            if (leadersArr != null && leadersArr.length() > 0) {
                TextView k1 = makeLabel("HEADSHOT STAT LEADERS (TAP FOR SEASON DOSSIER)", 10f, GOLD_BG, true);
                ProStudioUi.applyMicroLabel(k1);
                host.addView(k1);
                host.addView(spaceV(6));

                for (int b = 0; b < leadersArr.length(); b++) {
                    JSONObject block = leadersArr.optJSONObject(b);
                    if (block == null) continue;
                    JSONObject tm = block.optJSONObject("team");
                    final String tAbbr = tm != null ? tm.optString("abbreviation", "") : "";
                    JSONArray cats = block.optJSONArray("leaders");
                    if (cats == null) continue;
                    for (int c = 0; c < Math.min(2, cats.length()); c++) {
                        JSONObject cat = cats.optJSONObject(c);
                        JSONArray inner = cat != null ? cat.optJSONArray("leaders") : null;
                        JSONObject top = (inner != null && inner.length() > 0) ? inner.optJSONObject(0) : null;
                        if (top == null) continue;
                        JSONObject ath = top.optJSONObject("athlete");
                        if (ath == null) continue;
                        final String athId = ath.optString("id", "");
                        final String name = ath.optString("displayName", ath.optString("shortName", ""));
                        String statLine = top.optString("displayValue", "");
                        String hsUrl = EspnRosterClient.extractHeadshotUrl(ath, g.league);

                        LinearLayout row = new LinearLayout(activity);
                        row.setOrientation(LinearLayout.HORIZONTAL);
                        row.setGravity(Gravity.CENTER_VERTICAL);
                        row.setPadding(dp(10), dp(7), dp(10), dp(7));
                        row.setBackground(UiTheme.roundedShape(
                                activity, theme.glassTileBg, 14f, theme.glassRimStroke, 1f));

                        ProStudioUi.HeadshotAvatarView av = new ProStudioUi.HeadshotAvatarView(activity);
                        av.bindAvatar(name, ath.optString("jersey", ""), hsUrl, null,
                                tAbbr.equalsIgnoreCase(g.homeAbbrev) ? homeCol : awayCol);
                        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(dp(34), dp(34));
                        alp.rightMargin = dp(9);
                        row.addView(av, alp);

                        LinearLayout copy = new LinearLayout(activity);
                        copy.setOrientation(LinearLayout.VERTICAL);
                        copy.addView(makeLabel(tAbbr + " • " + name, 12.8f, theme.textPrimary, true));
                        TextView stTv = makeLabel(statLine, 11f, theme.textSecondary, false);
                        ProStudioUi.applyTabularSans(stTv, 0.01f);
                        copy.addView(stTv);
                        row.addView(copy);

                        row.setOnClickListener(new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                Wave9UtilitySuite.showLiveAthleteDossierSheet(
                                        activity, theme, g.league, athId, name, tAbbr);
                            }
                        });
                        UiTheme.attachSpringPress(row);

                        host.addView(row);
                        host.addView(spaceV(5));
                    }
                }
                host.addView(spaceV(8));
            }

            // 2. Side-by-Side Team Stat Comparison Bars
            JSONObject box = sum.optJSONObject("boxscore");
            JSONArray teamsArr = box != null ? box.optJSONArray("teams") : null;
            if (teamsArr != null && teamsArr.length() >= 2) {
                Map<String, String> awayStats = new HashMap<>();
                Map<String, String> homeStats = new HashMap<>();
                for (int t = 0; t < teamsArr.length(); t++) {
                    JSONObject tb = teamsArr.optJSONObject(t);
                    if (tb == null) continue;
                    JSONObject tm = tb.optJSONObject("team");
                    String id = tm != null ? tm.optString("id", "") : "";
                    Map<String, String> target = id.equals(g.homeTeamId) ? homeStats : awayStats;
                    JSONArray stats = tb.optJSONArray("statistics");
                    if (stats == null) continue;
                    for (int s = 0; s < stats.length(); s++) {
                        JSONObject st = stats.optJSONObject(s);
                        if (st != null) {
                            target.put(st.optString("name", ""), st.optString("displayValue", "0"));
                        }
                    }
                }

                String[][] keys = {
                    {"totalYards", "TOTAL YARDS"},
                    {"netPassingYards", "PASS YARDS"},
                    {"rushingYards", "RUSH YARDS"},
                    {"firstDowns", "1ST DOWNS"},
                    {"thirdDownEff", "3RD DOWN"},
                    {"turnovers", "TURNOVERS"},
                    {"possessionTime", "POSSESSION"}
                };
                TextView k2 = makeLabel("TEAM STAT COMPARISON", 10f, GOLD_BG, true);
                ProStudioUi.applyMicroLabel(k2);
                host.addView(k2);
                host.addView(spaceV(6));

                for (String[] pair : keys) {
                    String av = awayStats.get(pair[0]);
                    String hv = homeStats.get(pair[0]);
                    if (av == null && hv == null) continue;
                    if (av == null) av = "0";
                    if (hv == null) hv = "0";

                    LinearLayout line = new LinearLayout(activity);
                    line.setOrientation(LinearLayout.HORIZONTAL);
                    TextView tvA = makeLabel(av, 12f, theme.textPrimary, true);
                    ProStudioUi.applyTabularSans(tvA, 0.01f);
                    line.addView(tvA);

                    TextView tvMid = makeLabel(pair[1], 10f, theme.textSecondary, true);
                    ProStudioUi.applyMicroLabel(tvMid);
                    tvMid.setGravity(Gravity.CENTER);
                    line.addView(tvMid, new LinearLayout.LayoutParams(
                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                    TextView tvH = makeLabel(hv, 12f, theme.textPrimary, true);
                    ProStudioUi.applyTabularSans(tvH, 0.01f);
                    line.addView(tvH);
                    host.addView(line);
                    host.addView(spaceV(3));

                    float aNum = parseLeadingFloat(av);
                    float hNum = parseLeadingFloat(hv);
                    float tot = Math.max(1f, aNum + hNum);
                    float aWeight = Math.max(0.12f, Math.min(0.88f, aNum / tot));

                    LinearLayout barRow = new LinearLayout(activity);
                    barRow.setOrientation(LinearLayout.HORIZONTAL);
                    View leftBar = new View(activity);
                    leftBar.setBackground(UiTheme.roundedShape(activity, awayCol, 99f, 0, 0f));
                    barRow.addView(leftBar, new LinearLayout.LayoutParams(0, dp(6), aWeight));
                    barRow.addView(spaceH(3));
                    View rightBar = new View(activity);
                    rightBar.setBackground(UiTheme.roundedShape(activity, homeCol, 99f, 0, 0f));
                    barRow.addView(rightBar, new LinearLayout.LayoutParams(0, dp(6), 1f - aWeight));
                    host.addView(barRow);
                    host.addView(spaceV(7));
                }
            }

            // 3. Real-Time Scoring Momentum Sparkline + Scoring Plays Timeline
            JSONArray spArr = sum.optJSONArray("scoringPlays");
            host.addView(spaceV(6));
            host.addView(Wave13V5MajorSuite.buildMomentumSparklineView(activity, g, spArr));
            if (spArr != null && spArr.length() > 0) {
                host.addView(spaceV(6));
                TextView k3 = makeLabel("SCORING SUMMARY (" + spArr.length() + ")", 10f, GOLD_BG, true);
                ProStudioUi.applyMicroLabel(k3);
                host.addView(k3);
                host.addView(spaceV(6));

                for (int i = 0; i < spArr.length(); i++) {
                    JSONObject sp = spArr.optJSONObject(i);
                    if (sp == null) continue;
                    JSONObject per = sp.optJSONObject("period");
                    int q = per != null ? per.optInt("number", 1) : 1;
                    JSONObject clk = sp.optJSONObject("clock");
                    String cDisp = clk != null ? clk.optString("displayValue", "") : "";
                    JSONObject tm = sp.optJSONObject("team");
                    String tAbbr = tm != null ? tm.optString("abbreviation", "") : "";
                    String txt = sp.optString("text", "");
                    int as = sp.optInt("awayScore", 0);
                    int hs = sp.optInt("homeScore", 0);

                    LinearLayout row = new LinearLayout(activity);
                    row.setOrientation(LinearLayout.VERTICAL);
                    row.setPadding(dp(10), dp(7), dp(10), dp(7));
                    row.setBackground(UiTheme.roundedShape(
                            activity, theme.glassTileBg, 12f, theme.glassRimStroke, 1f));
                    row.addView(makeLabel(
                            "Q" + q + " " + cDisp + " • " + tAbbr + "  (" + as + "–" + hs + ")",
                            11f, GOLD_BG, true));
                    row.addView(makeLabel(txt, 12f, theme.textPrimary, false));
                    host.addView(row);
                    host.addView(spaceV(5));
                }
            }
        }

        private List<StandingsRow> fetchNflStandingsBlocking() {
            List<StandingsRow> out = new ArrayList<>();
            try {
                JSONObject root = EspnRosterClient.getJson(
                        "https://site.api.espn.com/apis/v2/sports/football/nfl/standings");
                JSONArray children = root.optJSONArray("children");
                if (children == null) return out;
                for (int c = 0; c < children.length(); c++) {
                    JSONObject conf = children.optJSONObject(c);
                    if (conf == null) continue;
                    String confName = conf.optString("abbreviation", conf.optString("name", "NFL"));
                    List<StandingsRow> confRows = new ArrayList<>();
                    JSONArray divs = conf.optJSONArray("children");
                    if (divs != null && divs.length() > 0) {
                        for (int d = 0; d < divs.length(); d++) {
                            JSONObject div = divs.optJSONObject(d);
                            JSONObject st = div != null ? div.optJSONObject("standings") : null;
                            parseStandingsEntries(st != null ? st.optJSONArray("entries") : null, confName, confRows);
                        }
                    } else {
                        JSONObject st = conf.optJSONObject("standings");
                        parseStandingsEntries(st != null ? st.optJSONArray("entries") : null, confName, confRows);
                    }
                    Collections.sort(confRows, new Comparator<StandingsRow>() {
                        @Override
                        public int compare(StandingsRow a, StandingsRow b) {
                            if (a.seed > 0 && b.seed > 0 && a.seed != b.seed) return a.seed - b.seed;
                            if (b.wins != a.wins) return b.wins - a.wins;
                            return a.losses - b.losses;
                        }
                    });
                    out.addAll(confRows);
                }
            } catch (Exception ignored) {
            }
            return out;
        }

        private void parseStandingsEntries(
                JSONArray entries, String confName, List<StandingsRow> out) {
            if (entries == null) return;
            for (int i = 0; i < entries.length(); i++) {
                JSONObject e = entries.optJSONObject(i);
                JSONObject t = e != null ? e.optJSONObject("team") : null;
                if (t == null) continue;
                int wins = 0;
                int losses = 0;
                int ties = 0;
                int seed = 0;
                int pf = 0;
                int pa = 0;
                double rawWinPct = -1.0;
                String clincher = "";
                String streak = "";
                String overall = "";
                JSONArray stats = e.optJSONArray("stats");
                if (stats != null) {
                    for (int s = 0; s < stats.length(); s++) {
                        JSONObject st = stats.optJSONObject(s);
                        if (st == null) continue;
                        String nm = st.optString("name", "");
                        if ("wins".equals(nm)) wins = (int) Math.round(st.optDouble("value", 0));
                        else if ("losses".equals(nm)) losses = (int) Math.round(st.optDouble("value", 0));
                        else if ("ties".equals(nm)) ties = (int) Math.round(st.optDouble("value", 0));
                        else if ("playoffSeed".equals(nm)) seed = (int) Math.round(st.optDouble("value", 0));
                        else if ("pointsFor".equals(nm)) pf = (int) Math.round(st.optDouble("value", 0));
                        else if ("pointsAgainst".equals(nm)) pa = (int) Math.round(st.optDouble("value", 0));
                        else if ("winPercent".equals(nm)) rawWinPct = st.optDouble("value", -1.0);
                        else if ("clincher".equals(nm)) clincher = st.optString("displayValue", st.optString("value", "")).trim();
                        else if ("streak".equals(nm)) streak = st.optString("displayValue", "");
                        else if ("overall".equals(nm)) overall = st.optString("displayValue", "");
                    }
                }
                int diffNum = pf - pa;
                int totalG = wins + losses + ties;
                double winPctNum = (rawWinPct >= 0.0 && totalG > 0)
                        ? rawWinPct
                        : (totalG > 0 ? ((wins + 0.5 * ties) / totalG) : 0.0);
                String diffStr = (diffNum >= 0 ? "+" : "") + diffNum;
                String rec = !overall.isEmpty()
                        ? overall
                        : (ties > 0 ? (wins + "-" + losses + "-" + ties) : (wins + "-" + losses));
                String abbr = t.optString("abbreviation", "");
                String id = t.optString("id", "");
                String logo = extractLogoSimple(t, "nfl", id, abbr);
                int col = parseHexSafe(t.optString("color", ""), 0xFF1E3A5F);
                out.add(new StandingsRow(
                        confName,
                        seed,
                        id,
                        t.optString("displayName", t.optString("shortDisplayName", "NFL Team")),
                        abbr,
                        logo,
                        col,
                        wins,
                        losses,
                        ties,
                        diffNum,
                        winPctNum,
                        clincher,
                        rec,
                        diffStr,
                        streak));
            }
        }

        private String fetchCfbTop25Blocking(List<Top25Row> out) {
            String pollTitle = "College Football Top 25";
            try {
                JSONObject root = EspnRosterClient.getJson(
                        "https://site.api.espn.com/apis/site/v2/sports/football/college-football/rankings");
                JSONArray rankings = root.optJSONArray("rankings");
                if (rankings == null || rankings.length() == 0) return pollTitle;
                JSONObject primary = rankings.optJSONObject(0);
                if (primary == null) return pollTitle;
                pollTitle = primary.optString("name", pollTitle);
                JSONArray ranks = primary.optJSONArray("ranks");
                if (ranks == null) return pollTitle;
                for (int i = 0; i < Math.min(25, ranks.length()); i++) {
                    JSONObject r = ranks.optJSONObject(i);
                    if (r == null) continue;
                    JSONObject t = r.optJSONObject("team");
                    if (t == null) continue;
                    int cur = r.optInt("current", i + 1);
                    int prev = r.optInt("previous", 0);
                    int trend = prev > 0 ? (prev - cur) : 0;
                    int pts = (int) Math.round(r.optDouble("points", 0));
                    String rec = r.optString("recordSummary", "");
                    String loc = t.optString("location", "");
                    String nick = t.optString("name", t.optString("nickname", ""));
                    String full = (loc + " " + nick).trim();
                    if (full.isEmpty()) full = "College";
                    String abbr = t.optString("abbreviation", "");
                    String id = t.optString("id", "");
                    out.add(new Top25Row(
                            cur,
                            trend,
                            pts,
                            rec,
                            full,
                            abbr,
                            extractLogoSimple(t, "college-football", id, abbr),
                            parseHexSafe(t.optString("color", ""), 0xFF1B5E3A)));
                }
            } catch (Exception ignored) {
            }
            return pollTitle;
        }

        private List<NewsItem> fetchNewsWireBlocking() {
            List<NewsItem> out = new ArrayList<>();
            try {
                JSONObject nfl = EspnRosterClient.getJson(
                        "https://site.api.espn.com/apis/site/v2/sports/football/nfl/news?limit=10");
                parseNewsArticles(nfl, "NFL", out);
            } catch (Exception ignored) {
            }
            try {
                JSONObject cfb = EspnRosterClient.getJson(
                        "https://site.api.espn.com/apis/site/v2/sports/football/college-football/news?limit=10");
                parseNewsArticles(cfb, "NCAA", out);
            } catch (Exception ignored) {
            }
            return out;
        }

        private void parseNewsArticles(JSONObject root, String tag, List<NewsItem> out) {
            if (root == null) return;
            JSONArray arts = root.optJSONArray("articles");
            if (arts == null) return;
            for (int i = 0; i < arts.length(); i++) {
                JSONObject a = arts.optJSONObject(i);
                if (a == null) continue;
                String head = a.optString("headline", "").trim();
                if (head.isEmpty()) continue;
                String desc = a.optString("description", "").trim();
                String pub = a.optString("published", "");
                String img = "";
                JSONArray imgs = a.optJSONArray("images");
                if (imgs != null && imgs.length() > 0 && imgs.optJSONObject(0) != null) {
                    img = imgs.optJSONObject(0).optString("url", "");
                }
                String webUrl = "";
                JSONObject links = a.optJSONObject("links");
                JSONObject web = links != null ? links.optJSONObject("web") : null;
                if (web != null) webUrl = web.optString("href", "");
                out.add(new NewsItem(tag, head, desc, pub, img, webUrl));
            }
        }

        private int dp(float v) {
            return UiTheme.dp(activity, v);
        }

        private View spaceV(float v) {
            View s = new View(activity);
            s.setLayoutParams(new LinearLayout.LayoutParams(1, dp(v)));
            return s;
        }

        private View spaceH(float v) {
            View s = new View(activity);
            s.setLayoutParams(new LinearLayout.LayoutParams(dp(v), 1));
            return s;
        }

        private LinearLayout makeCard(UiTheme theme, int bg) {
            LinearLayout c = new LinearLayout(activity);
            c.setOrientation(LinearLayout.VERTICAL);
            c.setPadding(dp(16), dp(14), dp(16), dp(14));
            c.setBackground(UiTheme.roundedShape(activity, bg, 24f, theme.glassRimStroke, 1f));
            return c;
        }

        private TextView makeLabel(String txt, float sp, int col, boolean bold) {
            TextView tv = new TextView(activity);
            tv.setText(txt == null ? "" : txt);
            tv.setTextSize(sp);
            tv.setTextColor(col);
            if (bold) tv.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            return tv;
        }

        private TextView makeMicroPill(String txt, int bg, int fg) {
            TextView tv = makeLabel(txt, 9.2f, fg, true);
            ProStudioUi.applyMicroLabel(tv);
            tv.setPadding(dp(8), dp(2), dp(8), dp(2));
            tv.setBackground(UiTheme.roundedShape(activity, bg, 999f, 0, 0f));
            return tv;
        }

        private TextView makeChip(String txt, int bg, int fg) {
            TextView tv = makeLabel(txt, 12f, fg, true);
            tv.setPadding(dp(13), dp(8), dp(13), dp(8));
            tv.setBackground(UiTheme.roundedShape(activity, bg, 999f, 0x22FFFFFF, 1f));
            UiTheme.attachSpringPress(tv);
            return tv;
        }
    }

    // =========================================================================
    // INTERACTIVE FAMILY "BLEACHER PICK'EM" SHEET (SYNCED WITH /api/bleacher-cast/pick)
    // =========================================================================
    public static void showFamilyBleacherPickemSheet(
            final Activity activity,
            final UiTheme theme,
            final String roomCode,
            final GameState game) {
        if (roomCode == null || roomCode.trim().isEmpty()) {
            Toast.makeText(activity, "Start Live Bleacher Cast first to open Family Pick'em.", Toast.LENGTH_SHORT).show();
            return;
        }
        final LinearLayout body = new LinearLayout(activity);
        body.setOrientation(LinearLayout.VERTICAL);
        final Dialog dlg = createBottomSheetDialog(activity, theme, body);

        final SharedPreferences sp = activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        final String[] selWinner = {"away"};
        final String[] selTotal = {"over"};
        int curSum = game.awayScore + game.homeScore;
        final double smartLine = curSum > 24 ? (Math.floor(curSum + 13) + 0.5) : 34.5;
        final List<JSONObject> picksList = new ArrayList<>();
        final ExecutorService pickPool = Executors.newSingleThreadExecutor();
        final Handler handler = new Handler(Looper.getMainLooper());

        final Runnable[] renderRef = new Runnable[1];
        renderRef[0] = new Runnable() {
            @Override
            public void run() {
                body.removeAllViews();
                LinearLayout top = new LinearLayout(activity);
                top.setOrientation(LinearLayout.HORIZONTAL);
                top.setGravity(Gravity.CENTER_VERTICAL);
                TextView ttl = new TextView(activity);
                ttl.setText("FAMILY BLEACHER PICK'EM  •  " + roomCode);
                ttl.setTextSize(16f);
                ttl.setTextColor(theme.textPrimary);
                ProStudioUi.applyTabularDisplay(ttl, 0.02f);
                top.addView(ttl, new LinearLayout.LayoutParams(
                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                TextView close = new TextView(activity);
                close.setText("Close");
                close.setTextSize(12f);
                close.setTextColor(theme.textSecondary);
                close.setPadding(UiTheme.dp(activity, 12f), UiTheme.dp(activity, 6f),
                        UiTheme.dp(activity, 12f), UiTheme.dp(activity, 6f));
                close.setBackground(UiTheme.roundedShape(activity, theme.glassTileBg, 999f, 0, 0f));
                close.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        dlg.dismiss();
                    }
                });
                top.addView(close);
                body.addView(top);

                View gap1 = new View(activity);
                body.addView(gap1, new LinearLayout.LayoutParams(1, UiTheme.dp(activity, 10f)));

                final EditText etFan = new EditText(activity);
                etFan.setHint("Your Name (e.g. Dad, Mom, Grandpa Joe)");
                etFan.setText(sp.getString(KEY_FAN_NAME, ""));
                etFan.setTextColor(theme.textPrimary);
                etFan.setHintTextColor(theme.textSecondary);
                etFan.setSingleLine(true);
                etFan.setPadding(UiTheme.dp(activity, 12f), UiTheme.dp(activity, 9f),
                        UiTheme.dp(activity, 12f), UiTheme.dp(activity, 9f));
                etFan.setBackground(UiTheme.roundedShape(
                        activity, theme.glassTileBg, 14f, theme.glassRimStroke, 1f));
                body.addView(etFan);

                View gap2 = new View(activity);
                body.addView(gap2, new LinearLayout.LayoutParams(1, UiTheme.dp(activity, 8f)));

                // Winner Row
                LinearLayout winRow = new LinearLayout(activity);
                winRow.setOrientation(LinearLayout.HORIZONTAL);
                winRow.addView(makePickToggle(activity, theme, "Winner: " + game.awayName,
                        "away".equals(selWinner[0]), new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                selWinner[0] = "away";
                                renderRef[0].run();
                            }
                        }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                View gH = new View(activity);
                winRow.addView(gH, new LinearLayout.LayoutParams(UiTheme.dp(activity, 8f), 1));
                winRow.addView(makePickToggle(activity, theme, "Winner: " + game.homeName,
                        "home".equals(selWinner[0]), new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                selWinner[0] = "home";
                                renderRef[0].run();
                            }
                        }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                body.addView(winRow);

                View gap3 = new View(activity);
                body.addView(gap3, new LinearLayout.LayoutParams(1, UiTheme.dp(activity, 8f)));

                // Over/Under Row
                LinearLayout ouRow = new LinearLayout(activity);
                ouRow.setOrientation(LinearLayout.HORIZONTAL);
                ouRow.addView(makePickToggle(activity, theme, "Over " + smartLine + " Pts",
                        "over".equals(selTotal[0]), new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                selTotal[0] = "over";
                                renderRef[0].run();
                            }
                        }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                View gH2 = new View(activity);
                ouRow.addView(gH2, new LinearLayout.LayoutParams(UiTheme.dp(activity, 8f), 1));
                ouRow.addView(makePickToggle(activity, theme, "Under " + smartLine + " Pts",
                        "under".equals(selTotal[0]), new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                selTotal[0] = "under";
                                renderRef[0].run();
                            }
                        }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                body.addView(ouRow);

                View gap4 = new View(activity);
                body.addView(gap4, new LinearLayout.LayoutParams(1, UiTheme.dp(activity, 8f)));

                final EditText etMvp = new EditText(activity);
                etMvp.setHint("MVP Pick (e.g. #12 Leo)");
                etMvp.setTextColor(theme.textPrimary);
                etMvp.setHintTextColor(theme.textSecondary);
                etMvp.setSingleLine(true);
                etMvp.setPadding(UiTheme.dp(activity, 12f), UiTheme.dp(activity, 9f),
                        UiTheme.dp(activity, 12f), UiTheme.dp(activity, 9f));
                etMvp.setBackground(UiTheme.roundedShape(
                        activity, theme.glassTileBg, 14f, theme.glassRimStroke, 1f));
                body.addView(etMvp);

                View gap5 = new View(activity);
                body.addView(gap5, new LinearLayout.LayoutParams(1, UiTheme.dp(activity, 10f)));

                TextView btnLock = makePickToggle(activity, theme, "Lock In Family Picks", true, null);
                btnLock.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        final String fan = etFan.getText().toString().trim();
                        final String mvp = etMvp.getText().toString().trim();
                        if (fan.isEmpty()) {
                            Toast.makeText(activity, "Enter your name first", Toast.LENGTH_SHORT).show();
                            return;
                        }
                        sp.edit().putString(KEY_FAN_NAME, fan).apply();
                        pickPool.execute(new Runnable() {
                            @Override
                            public void run() {
                                try {
                                    JSONObject payload = new JSONObject();
                                    payload.put("roomCode", roomCode);
                                    payload.put("fanName", fan);
                                    payload.put("winnerSide", selWinner[0]);
                                    payload.put("totalChoice", selTotal[0]);
                                    payload.put("totalLine", smartLine);
                                    payload.put("mvpPick", mvp);
                                    JSONObject res = postJson(
                                            "https://sideline-family.cloud.run/api/bleacher-cast/pick",
                                            payload);
                                    final JSONArray arr = res.optJSONArray("picks");
                                    handler.post(new Runnable() {
                                        @Override
                                        public void run() {
                                            if (arr != null) {
                                                picksList.clear();
                                                for (int i = 0; i < arr.length(); i++) {
                                                    JSONObject o = arr.optJSONObject(i);
                                                    if (o != null) picksList.add(o);
                                                }
                                            }
                                            renderRef[0].run();
                                        }
                                    });
                                } catch (Exception e) {
                                    handler.post(new Runnable() {
                                        @Override
                                        public void run() {
                                            Toast.makeText(activity, "Saved locally — waiting for cast connection", Toast.LENGTH_SHORT).show();
                                        }
                                    });
                                }
                            }
                        });
                    }
                });
                body.addView(btnLock);

                View gap6 = new View(activity);
                body.addView(gap6, new LinearLayout.LayoutParams(1, UiTheme.dp(activity, 12f)));

                TextView lbHdr = new TextView(activity);
                lbHdr.setText("FAMILY CROWN LEADERBOARD (" + picksList.size() + ")");
                lbHdr.setTextSize(10.5f);
                lbHdr.setTextColor(GOLD_BG);
                ProStudioUi.applyMicroLabel(lbHdr);
                body.addView(lbHdr);

                int totPts = game.awayScore + game.homeScore;
                String winNow = game.awayScore > game.homeScore
                        ? "away"
                        : (game.homeScore > game.awayScore ? "home" : "");
                for (int i = 0; i < picksList.size(); i++) {
                    JSONObject p = picksList.get(i);
                    int pts = 0;
                    String ws = p.optString("winnerSide", "away");
                    if (!winNow.isEmpty() && winNow.equals(ws)) pts++;
                    double ln = p.optDouble("totalLine", 34.5);
                    String tc = p.optString("totalChoice", "over");
                    if (totPts > 0 && (("over".equals(tc) && totPts > ln) || ("under".equals(tc) && totPts < ln))) {
                        pts++;
                    }
                    LinearLayout row = new LinearLayout(activity);
                    row.setOrientation(LinearLayout.HORIZONTAL);
                    row.setGravity(Gravity.CENTER_VERTICAL);
                    row.setPadding(UiTheme.dp(activity, 10f), UiTheme.dp(activity, 8f),
                            UiTheme.dp(activity, 10f), UiTheme.dp(activity, 8f));
                    row.setBackground(UiTheme.roundedShape(
                            activity, theme.glassTileBg, 12f, theme.glassRimStroke, 1f));
                    LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                    rlp.topMargin = UiTheme.dp(activity, 5f);

                    TextView fanTv = new TextView(activity);
                    String mvpStr = p.optString("mvpPick", "");
                    fanTv.setText("#" + (i + 1) + " " + p.optString("fanName", "Fan")
                            + "  •  " + ("home".equals(ws) ? game.homeName : game.awayName)
                            + " / " + tc.toUpperCase(Locale.US) + " " + ln
                            + (mvpStr.isEmpty() ? "" : (" / " + mvpStr)));
                    fanTv.setTextSize(12f);
                    fanTv.setTextColor(theme.textPrimary);
                    row.addView(fanTv, new LinearLayout.LayoutParams(
                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                    TextView scTv = new TextView(activity);
                    scTv.setText(pts + "/3 PTS");
                    scTv.setTextSize(13f);
                    scTv.setTextColor(GOLD_BG);
                    ProStudioUi.applyTabularDisplay(scTv, 0f);
                    row.addView(scTv);
                    body.addView(row, rlp);
                }
            }
        };

        renderRef[0].run();
        dlg.show();

        pickPool.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    JSONObject res = EspnRosterClient.getJson(
                            "https://sideline-family.cloud.run/api/bleacher-cast?room=" + roomCode);
                    final JSONArray arr = res.optJSONArray("picks");
                    if (arr != null) {
                        handler.post(new Runnable() {
                            @Override
                            public void run() {
                                picksList.clear();
                                for (int i = 0; i < arr.length(); i++) {
                                    JSONObject o = arr.optJSONObject(i);
                                    if (o != null) picksList.add(o);
                                }
                                renderRef[0].run();
                            }
                        });
                    }
                } catch (Exception ignored) {
                }
            }
        });
    }

    private static TextView makePickToggle(
            Context ctx, UiTheme theme, String text, boolean active, View.OnClickListener l) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextSize(12.5f);
        tv.setGravity(Gravity.CENTER);
        tv.setTextColor(active ? GOLD_FG : theme.textPrimary);
        tv.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        tv.setPadding(UiTheme.dp(ctx, 10f), UiTheme.dp(ctx, 10f),
                UiTheme.dp(ctx, 10f), UiTheme.dp(ctx, 10f));
        tv.setBackground(UiTheme.roundedShape(
                ctx, active ? GOLD_BG : theme.glassTileBg, 999f, theme.glassRimStroke, 1f));
        if (l != null) tv.setOnClickListener(l);
        UiTheme.attachSpringPress(tv);
        return tv;
    }

    private static Dialog createBottomSheetDialog(
            Context ctx, UiTheme theme, LinearLayout bodyOut) {
        Dialog dlg = new Dialog(ctx);
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);

        LinearLayout wrapper = new LinearLayout(ctx);
        wrapper.setOrientation(LinearLayout.VERTICAL);
        wrapper.setPadding(UiTheme.dp(ctx, 16f), UiTheme.dp(ctx, 12f),
                UiTheme.dp(ctx, 16f), UiTheme.dp(ctx, 20f));
        wrapper.setBackground(UiTheme.roundedShape(
                ctx, theme.glassSheetBg, 28f, theme.glassRimStroke, 1f));

        ScrollView scroll = new ScrollView(ctx);
        scroll.addView(bodyOut);
        wrapper.addView(scroll);

        FrameLayout host = new FrameLayout(ctx);
        host.setPadding(UiTheme.dp(ctx, 8f), UiTheme.dp(ctx, 28f),
                UiTheme.dp(ctx, 8f), UiTheme.dp(ctx, 10f));
        host.addView(wrapper);

        dlg.setContentView(host);
        Window w = dlg.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            w.setGravity(Gravity.BOTTOM);
        }
        return dlg;
    }

    private static JSONObject postJson(String urlString, JSONObject body) throws Exception {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(urlString);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setDoOutput(true);
            conn.setConnectTimeout(8000);
            conn.setReadTimeout(8000);
            conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            byte[] bytes = body.toString().getBytes(StandardCharsets.UTF_8);
            OutputStream os = conn.getOutputStream();
            os.write(bytes);
            os.close();
            int code = conn.getResponseCode();
            if (code < 200 || code >= 300) throw new Exception("HTTP " + code);
            BufferedReader br = new BufferedReader(
                    new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) sb.append(line);
            br.close();
            return new JSONObject(sb.toString());
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private static int parseHexSafe(String raw, int fallback) {
        if (raw == null) return fallback;
        String clean = raw.replace("#", "").trim();
        if (clean.length() == 6) {
            try {
                return Color.parseColor("#" + clean);
            } catch (Exception ignored) {
            }
        }
        return fallback;
    }

    private static float parseLeadingFloat(String s) {
        if (s == null) return 0f;
        Matcher m = Pattern.compile("(\\d+(?:\\.\\d+)?)").matcher(s);
        if (m.find()) {
            try {
                return Float.parseFloat(m.group(1));
            } catch (Exception ignored) {
            }
        }
        return 0f;
    }

    private static String extractLogoSimple(
            JSONObject t, String league, String id, String abbr) {
        String direct = t.optString("logo", "").trim();
        if (direct.startsWith("https://")) return direct;
        JSONArray logos = t.optJSONArray("logos");
        if (logos != null && logos.length() > 0 && logos.optJSONObject(0) != null) {
            String href = logos.optJSONObject(0).optString("href", "").trim();
            if (href.startsWith("https://")) return href;
        }
        if ("nfl".equals(league) && !abbr.isEmpty()) {
            return "https://a.espncdn.com/i/teamlogos/nfl/500/"
                    + abbr.toLowerCase(Locale.US) + ".png";
        }
        if (!id.isEmpty()) {
            return "https://a.espncdn.com/i/teamlogos/ncaa/500/" + id + ".png";
        }
        return "";
    }
}
