package com.sidelinefamily.football;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.net.Uri;
import android.view.MotionEvent;
import android.view.View;
import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Overachiever v3.4.0 Analytics, Compliance & Visual Graphics Engine:
 * - Youth / BAYFL 6-Play Minimum-Play (MPR), Tweener (>50% Varsity), and Flag 2-TD/Half Badges
 * - Chronological Drive Chart Analyzer & Native Canvas Drive Map
 * - Season Standings (W-L-T + BAYFL 2/1/0 Standings Points) & Career Athlete Stat Leaders
 * - Broadcast Final-Score PNG Graphic Card Generator + Android Native Share Sheet
 * - Color-Coded QB Wristband Play Designer (5v5, 8v8 BAYFL Flag, 11v11 Tackle) + 6-Play PNG Sheet
 */
public final class ProSidelineAnalyticsAndCards {

    private static final String PREFS_WRISTBAND = "sideline_wristband_plays_v1";
    private static final String KEY_PLAYBOOK_JSON = "wristband_6plays_json";

    private ProSidelineAnalyticsAndCards() {}

    // =========================================================================
    // 1. BAYFL / YOUTH MINIMUM-PLAY (6-PLAY MPR), TWEENER & HALF-TD CAP HELPERS
    // =========================================================================
    public static int getPlayerHalfTdCount(GameState g, String side, String playerTag) {
        if (g == null || playerTag == null || playerTag.trim().isEmpty()) return 0;
        String halfLabel = g.getPeriodShortLabel(g.period);
        int count = 0;
        for (GameState.PlayEntry pe : g.plays) {
            if (pe != null
                    && halfLabel.equals(pe.periodLabel)
                    && (side == null || side.equals(pe.side))
                    && pe.points >= 6
                    && playerTag.equalsIgnoreCase(pe.player)) {
                count++;
            }
        }
        return count;
    }

    public static List<String> findPlayersBelowMinimumPlays(
            GameState g, List<GameState.RosterPlayer> roster, int minPlays) {
        List<String> missing = new ArrayList<>();
        if (g == null || roster == null) return missing;
        for (GameState.RosterPlayer p : roster) {
            String tag = p.displayTag();
            int snaps = g.playerSnaps.containsKey(tag) ? g.playerSnaps.get(tag) : 0;
            if (snaps < minPlays) {
                missing.add(tag + " (" + snaps + "/" + minPlays + ")");
            }
        }
        return missing;
    }

    // =========================================================================
    // 2. VISUAL DRIVE CHART ANALYZER & CANVAS VIEW
    // =========================================================================
    public static final class DriveSummary {
        public final int driveNumber;
        public final String side;
        public final String teamName;
        public final int teamColor;
        public final String startPeriod;
        public final String startClock;
        public final int playCount;
        public final int netYards;
        public final int pointsScored;
        public final String outcomeBadge;
        public final int approxStartYard;
        public final int approxEndYard;

        public DriveSummary(
                int driveNumber,
                String side,
                String teamName,
                int teamColor,
                String startPeriod,
                String startClock,
                int playCount,
                int netYards,
                int pointsScored,
                String outcomeBadge,
                int approxStartYard,
                int approxEndYard) {
            this.driveNumber = driveNumber;
            this.side = side;
            this.teamName = teamName;
            this.teamColor = teamColor;
            this.startPeriod = startPeriod;
            this.startClock = startClock;
            this.playCount = playCount;
            this.netYards = netYards;
            this.pointsScored = pointsScored;
            this.outcomeBadge = outcomeBadge;
            this.approxStartYard = approxStartYard;
            this.approxEndYard = approxEndYard;
        }
    }

    public static List<DriveSummary> buildDriveChart(GameState g) {
        List<DriveSummary> drives = new ArrayList<>();
        if (g == null || g.plays.isEmpty()) return drives;

        FootballRulesEngine.LevelSpec lvl = FootballRulesEngine.getLevelById(g.levelId);
        int defaultStart = Math.min(g.fieldLength / 2 - 1, lvl.defaultStartYard);

        // Plays are stored newest-first; walk oldest-first
        List<GameState.PlayEntry> chrono = new ArrayList<>(g.plays);
        Collections.reverse(chrono);

        String curSide = null;
        String startPer = "Q1";
        String startTime = "";
        int plays = 0;
        int yards = 0;
        int pts = 0;
        String outcome = "▶ ACTIVE";
        int driveNum = 1;

        for (GameState.PlayEntry pe : chrono) {
            if (pe == null || pe.label == null) continue;
            String lbl = pe.label.toLowerCase(Locale.US);
            // Skip pure system clock banners
            if (lbl.startsWith("⏱") || lbl.startsWith("🏆") || lbl.startsWith("⚠")) {
                continue;
            }
            // Skip PAT conversion line (fold into prior TD drive if same side)
            boolean isPat = (pe.points == 1 || pe.points == 2)
                    && (lbl.contains("pat") || lbl.contains("try") || lbl.contains("conversion"));
            if (isPat && !drives.isEmpty()) {
                DriveSummary last = drives.get(drives.size() - 1);
                if (last.side.equals(pe.side) && last.outcomeBadge.contains("TD")) {
                    drives.set(drives.size() - 1, new DriveSummary(
                            last.driveNumber, last.side, last.teamName, last.teamColor,
                            last.startPeriod, last.startClock, last.playCount, last.netYards,
                            last.pointsScored + pe.points, "🏈 TD (+" + (last.pointsScored + pe.points) + ")",
                            last.approxStartYard, last.approxEndYard));
                    continue;
                }
            }

            if (curSide == null) {
                curSide = pe.side;
                startPer = pe.periodLabel;
                startTime = pe.time;
            } else if (!curSide.equals(pe.side)) {
                drives.add(finalizeDrive(g, driveNum++, curSide, startPer, startTime,
                        plays, yards, pts, outcome, defaultStart));
                curSide = pe.side;
                startPer = pe.periodLabel;
                startTime = pe.time;
                plays = 0;
                yards = 0;
                pts = 0;
                outcome = "▶ ACTIVE";
            }

            plays++;
            yards += extractSignedYardsFromLabel(pe.label);
            pts += pe.points;

            if (pe.points >= 6 || lbl.contains("touchdown")) {
                outcome = "🏈 TD (+" + pts + ")";
                drives.add(finalizeDrive(g, driveNum++, curSide, startPer, startTime,
                        plays, yards, pts, outcome, defaultStart));
                curSide = null;
                plays = 0;
                yards = 0;
                pts = 0;
                outcome = "▶ ACTIVE";
            } else if (lbl.contains("field goal")) {
                outcome = "🥅 FG (+" + pe.points + ")";
                drives.add(finalizeDrive(g, driveNum++, curSide, startPer, startTime,
                        plays, yards, pts, outcome, defaultStart));
                curSide = null;
                plays = 0;
                yards = 0;
                pts = 0;
                outcome = "▶ ACTIVE";
            } else if (lbl.contains("safety")) {
                outcome = "⚡ SAFETY (+2)";
                drives.add(finalizeDrive(g, driveNum++, curSide, startPer, startTime,
                        plays, yards, pts, outcome, defaultStart));
                curSide = null;
                plays = 0;
                yards = 0;
                pts = 0;
                outcome = "▶ ACTIVE";
            } else if (lbl.contains("punt")) {
                outcome = "🦵 PUNT";
                drives.add(finalizeDrive(g, driveNum++, curSide, startPer, startTime,
                        plays, yards, pts, outcome, defaultStart));
                curSide = null;
                plays = 0;
                yards = 0;
                pts = 0;
                outcome = "▶ ACTIVE";
            } else if (lbl.contains("turnover") || lbl.contains("interception") || lbl.contains("4th down stop")) {
                outcome = lbl.contains("downs") ? "🛑 DOWNS" : "⇄ TURNOVER";
                drives.add(finalizeDrive(g, driveNum++, curSide, startPer, startTime,
                        plays, yards, pts, outcome, defaultStart));
                curSide = null;
                plays = 0;
                yards = 0;
                pts = 0;
                outcome = "▶ ACTIVE";
            }
        }

        if (curSide != null && plays > 0) {
            String endTag = "final".equals(g.status) ? "⏱ END GAME" : "▶ CURRENT DRIVE";
            drives.add(finalizeDrive(g, driveNum, curSide, startPer, startTime,
                    plays, yards, pts, endTag, defaultStart));
        }
        return drives;
    }

    private static DriveSummary finalizeDrive(
            GameState g,
            int num,
            String side,
            String per,
            String clk,
            int plays,
            int netYards,
            int pts,
            String outcome,
            int defaultStart) {
        String team = "away".equals(side) ? g.awayName : g.homeName;
        int col = "away".equals(side) ? g.parseAwayColor() : g.parseHomeColor();
        int startYd = "away".equals(side) ? defaultStart : (g.fieldLength - defaultStart);
        int endYd;
        if (outcome.contains("TD")) {
            endYd = "away".equals(side) ? g.fieldLength : 0;
            netYards = Math.max(netYards, Math.abs(endYd - startYd));
        } else {
            int raw = "away".equals(side) ? (startYd + netYards) : (startYd - netYards);
            endYd = Math.min(g.fieldLength - 2, Math.max(2, raw));
        }
        return new DriveSummary(
                num, side, team, col, per, clk, plays, netYards, pts, outcome, startYd, endYd);
    }

    private static int extractSignedYardsFromLabel(String label) {
        if (label == null || label.toLowerCase(Locale.US).contains("punt")) return 0;
        java.util.regex.Matcher m =
                java.util.regex.Pattern.compile("([+-]?\\d{1,2})\\s*yd").matcher(label.toLowerCase(Locale.US));
        if (m.find()) {
            try {
                return Integer.parseInt(m.group(1));
            } catch (Exception ignored) {
            }
        }
        return 0;
    }

    public static final class DriveChartCanvasView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();
        private final GameState game;
        private final List<DriveSummary> drives;

        public DriveChartCanvasView(Context context, GameState game, List<DriveSummary> drives) {
            super(context);
            this.game = game;
            this.drives = drives;
            textPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            int w = MeasureSpec.getSize(widthMeasureSpec);
            if (w <= 0) w = UiTheme.dp(getContext(), 320f);
            int rows = Math.max(2, Math.min(12, drives.size()));
            int h = UiTheme.dp(getContext(), 30f + rows * 24f);
            setMeasuredDimension(w, resolveSize(h, heightMeasureSpec));
        }

        @Override
        protected void onDraw(Canvas canvas) {
            int w = getWidth();
            int h = getHeight();
            if (w <= 0 || h <= 0) return;

            float ezW = w * 0.08f;
            float playW = w - ezW * 2f;
            float r = UiTheme.dp(getContext(), 14f);

            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xFF194B2A);
            rect.set(0, 0, w, h);
            canvas.drawRoundRect(rect, r, r, paint);

            paint.setColor(game.parseAwayColor() & 0xAAFFFFFF);
            canvas.drawRect(0, 0, ezW, h, paint);
            paint.setColor(game.parseHomeColor() & 0xAAFFFFFF);
            canvas.drawRect(w - ezW, 0, w, h, paint);

            paint.setColor(0x44FFFFFF);
            paint.setStrokeWidth(UiTheme.dp(getContext(), 1f));
            for (int i = 1; i <= 3; i++) {
                float lx = ezW + (i * 0.25f) * playW;
                canvas.drawLine(lx, 0, lx, h, paint);
            }

            int limit = Math.min(12, drives.size());
            int startIdx = Math.max(0, drives.size() - limit);
            float rowH = UiTheme.dp(getContext(), 23f);
            float topY = UiTheme.dp(getContext(), 18f);

            for (int i = 0; i < limit; i++) {
                DriveSummary d = drives.get(startIdx + i);
                float y = topY + i * rowH;
                float x1 = ezW + (d.approxStartYard / (float) game.fieldLength) * playW;
                float x2 = ezW + (d.approxEndYard / (float) game.fieldLength) * playW;
                if (Math.abs(x2 - x1) < UiTheme.dp(getContext(), 14f)) {
                    x2 = "away".equals(d.side) ? (x1 + UiTheme.dp(getContext(), 14f)) : (x1 - UiTheme.dp(getContext(), 14f));
                }

                paint.setStyle(Paint.Style.STROKE);
                paint.setColor(d.teamColor | 0xFF000000);
                paint.setStrokeWidth(UiTheme.dp(getContext(), 4.5f));
                canvas.drawLine(x1, y, x2, y, paint);

                // Arrowhead
                float dir = x2 >= x1 ? 1f : -1f;
                float ah = UiTheme.dp(getContext(), 5.5f);
                canvas.drawLine(x2, y, x2 - dir * ah, y - ah * 0.7f, paint);
                canvas.drawLine(x2, y, x2 - dir * ah, y + ah * 0.7f, paint);

                textPaint.setColor(0xFFF6F9F4);
                textPaint.setTextSize(UiTheme.dp(getContext(), 9.2f));
                textPaint.setTextAlign(Paint.Align.LEFT);
                String tag = "#" + d.driveNumber + " " + d.outcomeBadge;
                float tx = Math.min(w - ezW - UiTheme.dp(getContext(), 76f), Math.max(ezW + 4f, Math.min(x1, x2)));
                canvas.drawText(tag, tx, y - UiTheme.dp(getContext(), 4f), textPaint);
            }
        }
    }

    // =========================================================================
    // 3. SEASON STANDINGS & CAREER PLAYER STAT AGGREGATOR
    // =========================================================================
    public static final class TeamSeasonRecord {
        public final String teamName;
        public int wins;
        public int losses;
        public int ties;
        public int pointsFor;
        public int pointsAgainst;

        public TeamSeasonRecord(String teamName) {
            this.teamName = teamName;
        }

        public int bayflStandingsPoints() {
            return wins * 2 + ties; // BAYFL Bylaws: Win=2, Tie=1, Loss=0
        }
    }

    public static final class AthleteCareerStats {
        public final String playerTag;
        public int gamesAppeared;
        public int touchdowns;
        public int totalPoints;
        public int highlights;
        public int totalSnaps;

        public AthleteCareerStats(String playerTag) {
            this.playerTag = playerTag;
        }
    }

    public static final class SeasonRollup {
        public final int totalSavedGames;
        public final List<TeamSeasonRecord> teamStandings;
        public final List<AthleteCareerStats> athleteLeaders;

        public SeasonRollup(
                int totalSavedGames,
                List<TeamSeasonRecord> teamStandings,
                List<AthleteCareerStats> athleteLeaders) {
            this.totalSavedGames = totalSavedGames;
            this.teamStandings = teamStandings;
            this.athleteLeaders = athleteLeaders;
        }
    }

    public static SeasonRollup computeSeasonRollup(
            List<SidelineDatabaseHelper.SavedGameSummary> savedGames,
            GameState activeDraft) {
        Map<String, TeamSeasonRecord> teams = new LinkedHashMap<>();
        Map<String, AthleteCareerStats> athletes = new LinkedHashMap<>();

        List<GameState> states = new ArrayList<>();
        if (savedGames != null) {
            for (SidelineDatabaseHelper.SavedGameSummary s : savedGames) {
                if (s != null && s.stateJson != null && !s.stateJson.isEmpty()) {
                    states.add(GameState.fromJsonString(s.stateJson));
                }
            }
        }
        if (states.isEmpty() && activeDraft != null && !activeDraft.plays.isEmpty()) {
            states.add(activeDraft);
        }

        for (GameState gs : states) {
            if (gs == null) continue;
            TeamSeasonRecord awayRec = getOrCreateTeam(teams, gs.awayName);
            TeamSeasonRecord homeRec = getOrCreateTeam(teams, gs.homeName);
            awayRec.pointsFor += gs.awayScore;
            awayRec.pointsAgainst += gs.homeScore;
            homeRec.pointsFor += gs.homeScore;
            homeRec.pointsAgainst += gs.awayScore;

            if (gs.awayScore > gs.homeScore) {
                awayRec.wins++;
                homeRec.losses++;
            } else if (gs.homeScore > gs.awayScore) {
                homeRec.wins++;
                awayRec.losses++;
            } else if (gs.awayScore > 0 || "final".equals(gs.status) || !gs.plays.isEmpty()) {
                awayRec.ties++;
                homeRec.ties++;
            }

            List<String> seenInGame = new ArrayList<>();
            for (Map.Entry<String, Integer> sn : gs.playerSnaps.entrySet()) {
                if (sn.getKey() == null || sn.getKey().trim().isEmpty()) continue;
                AthleteCareerStats st = getOrCreateAthlete(athletes, sn.getKey());
                st.totalSnaps += sn.getValue();
                if (!seenInGame.contains(sn.getKey())) seenInGame.add(sn.getKey());
            }
            for (GameState.PlayEntry pe : gs.plays) {
                if (pe == null || pe.player == null || pe.player.trim().isEmpty()) continue;
                String tag = pe.player.trim();
                AthleteCareerStats st = getOrCreateAthlete(athletes, tag);
                st.totalPoints += pe.points;
                if (pe.points >= 6) st.touchdowns++;
                if (pe.points == 0) st.highlights++;
                if (!seenInGame.contains(tag)) seenInGame.add(tag);
            }
            for (String tag : seenInGame) {
                getOrCreateAthlete(athletes, tag).gamesAppeared++;
            }
        }

        List<TeamSeasonRecord> teamList = new ArrayList<>(teams.values());
        Collections.sort(teamList, new Comparator<TeamSeasonRecord>() {
            @Override
            public int compare(TeamSeasonRecord a, TeamSeasonRecord b) {
                int ptsCmp = Integer.compare(b.bayflStandingsPoints(), a.bayflStandingsPoints());
                if (ptsCmp != 0) return ptsCmp;
                return Integer.compare(b.pointsFor - b.pointsAgainst, a.pointsFor - a.pointsAgainst);
            }
        });

        List<AthleteCareerStats> athList = new ArrayList<>(athletes.values());
        Collections.sort(athList, new Comparator<AthleteCareerStats>() {
            @Override
            public int compare(AthleteCareerStats a, AthleteCareerStats b) {
                int ptsCmp = Integer.compare(b.totalPoints, a.totalPoints);
                if (ptsCmp != 0) return ptsCmp;
                int hlCmp = Integer.compare(b.highlights, a.highlights);
                if (hlCmp != 0) return hlCmp;
                return Integer.compare(b.totalSnaps, a.totalSnaps);
            }
        });

        return new SeasonRollup(states.size(), teamList, athList);
    }

    private static TeamSeasonRecord getOrCreateTeam(Map<String, TeamSeasonRecord> map, String name) {
        String key = (name == null || name.trim().isEmpty()) ? "Team" : name.trim();
        TeamSeasonRecord r = map.get(key);
        if (r == null) {
            r = new TeamSeasonRecord(key);
            map.put(key, r);
        }
        return r;
    }

    private static AthleteCareerStats getOrCreateAthlete(
            Map<String, AthleteCareerStats> map, String tag) {
        AthleteCareerStats s = map.get(tag);
        if (s == null) {
            s = new AthleteCareerStats(tag);
            map.put(tag, s);
        }
        return s;
    }

    // =========================================================================
    // 4. BROADCAST FINAL-SCORE PNG CARD GENERATOR + NATIVE SHARE SHEET
    // =========================================================================
    public static void renderAndShareScoreCardPng(Activity activity, GameState g) throws Exception {
        int W = 1080;
        int H = 1320;
        Bitmap bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG);
        RectF r = new RectF();

        FootballRulesEngine.LevelSpec lvl = FootballRulesEngine.getLevelById(g.levelId);
        int awayCol = g.parseAwayColor();
        int homeCol = g.parseHomeColor();

        // Stadium deep gradient background
        p.setShader(new LinearGradient(0, 0, W, H,
                new int[] {0xFF0A1219, 0xFF13222E, 0xFF0E1B16},
                null, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, W, H, p);
        p.setShader(null);

        // Top dual-team accent bar
        p.setColor(awayCol);
        c.drawRect(0, 0, W * 0.5f, 22f, p);
        p.setColor(homeCol);
        c.drawRect(W * 0.5f, 0, W, 22f, p);

        // Header Pill
        tp.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        tp.setColor(0xFFF5B324);
        tp.setTextSize(28f);
        tp.setTextAlign(Paint.Align.CENTER);
        c.drawText("SIDELINE FAMILY  •  " + lvl.shortName.toUpperCase(Locale.US), W * 0.5f, 84f, tp);

        tp.setColor(0xFFD6E2EA);
        tp.setTextSize(34f);
        c.drawText(trimStr(g.title, 42), W * 0.5f, 134f, tp);

        // Main Broadcast Scoreboard Chassis
        p.setColor(0xE618232E);
        r.set(56f, 174f, W - 56f, 550f);
        c.drawRoundRect(r, 42f, 42f, p);

        // Status pill
        p.setColor(0x33F5B324);
        r.set(W * 0.5f - 170f, 196f, W * 0.5f + 170f, 246f);
        c.drawRoundRect(r, 25f, 25f, p);
        tp.setColor(0xFFF5B324);
        tp.setTextSize(26f);
        c.drawText(g.getPeriodFullLabel() + "  •  " + GameState.formatClock(g.clockSeconds),
                W * 0.5f, 230f, tp);

        // Away Team Block
        p.setColor(awayCol);
        r.set(92f, 274f, 496f, 514f);
        c.drawRoundRect(r, 32f, 32f, p);
        tp.setColor(0xCCFFFFFF);
        tp.setTextSize(22f);
        c.drawText("AWAY", 294f, 314f, tp);
        tp.setColor(0xFFFFFFFF);
        tp.setTextSize(34f);
        c.drawText(trimStr(g.awayName.toUpperCase(Locale.US), 15), 294f, 358f, tp);
        tp.setTextSize(112f);
        c.drawText(String.valueOf(g.awayScore), 294f, 478f, tp);

        // Home Team Block
        p.setColor(homeCol);
        r.set(584f, 274f, 988f, 514f);
        c.drawRoundRect(r, 32f, 32f, p);
        tp.setColor(0xCCFFFFFF);
        tp.setTextSize(22f);
        c.drawText("HOME", 786f, 314f, tp);
        tp.setColor(0xFFFFFFFF);
        tp.setTextSize(34f);
        c.drawText(trimStr(g.homeName.toUpperCase(Locale.US), 15), 786f, 358f, tp);
        tp.setTextSize(112f);
        c.drawText(String.valueOf(g.homeScore), 786f, 478f, tp);

        // Box Score Card
        p.setColor(0xE618232E);
        r.set(56f, 580f, W - 56f, 790f);
        c.drawRoundRect(r, 34f, 34f, p);

        int cols = Math.max(g.totalPeriods,
                Math.max(g.period, Math.max(g.awayPeriodScores.size(), g.homePeriodScores.size())));
        tp.setTextAlign(Paint.Align.LEFT);
        tp.setColor(0xFF9EB0BE);
        tp.setTextSize(24f);
        c.drawText("TEAM", 96f, 632f, tp);
        float colStart = 460f;
        float colStep = Math.min(105f, 420f / Math.max(1, cols));
        tp.setTextAlign(Paint.Align.CENTER);
        for (int i = 0; i < cols; i++) {
            c.drawText(g.getPeriodShortLabel(i + 1), colStart + i * colStep, 632f, tp);
        }
        c.drawText("TOT", 950f, 632f, tp);

        drawBoxRow(c, tp, g.awayName, g.awayPeriodScores, g.awayScore, cols, colStart, colStep, 692f);
        drawBoxRow(c, tp, g.homeName, g.homePeriodScores, g.homeScore, cols, colStart, colStep, 750f);

        // Top Performer / Player of the Game + Key Highlights Card
        p.setColor(0xE618232E);
        r.set(56f, 820f, W - 56f, 1226f);
        c.drawRoundRect(r, 34f, 34f, p);

        String mvpLine = computePlayerOfTheGameLine(g);
        tp.setTextAlign(Paint.Align.LEFT);
        tp.setColor(0xFFF5B324);
        tp.setTextSize(27f);
        c.drawText("★ PLAYER OF THE GAME & SCORING SUMMARY", 94f, 874f, tp);

        tp.setColor(0xFFFFFFFF);
        tp.setTextSize(28f);
        c.drawText(mvpLine, 94f, 922f, tp);

        tp.setColor(0xFFC5D3DE);
        tp.setTextSize(23f);
        int shown = 0;
        for (GameState.PlayEntry pe : g.plays) {
            if (pe == null) continue;
            if (pe.points > 0 || shown < 5) {
                String who = pe.player.isEmpty() ? "" : (" (" + pe.player + ")");
                String pts = pe.points > 0 ? (" +" + pe.points) : "";
                String line = "• " + pe.periodLabel + " " + pe.time + " — " + pe.teamName + ": "
                        + pe.label + pts + who + "  [" + pe.awayScore + "-" + pe.homeScore + "]";
                c.drawText(trimStr(line, 56), 94f, 976f + shown * 46f, tp);
                shown++;
                if (shown >= 5) break;
            }
        }
        if (shown == 0) {
            c.drawText("• Ready for kickoff on Sideline Family!", 94f, 976f, tp);
        }

        tp.setTextAlign(Paint.Align.CENTER);
        tp.setColor(0xFF7D92A1);
        tp.setTextSize(22f);
        c.drawText("Generated on Google Pixel  •  sideline-family.cloud.run", W * 0.5f, 1278f, tp);

        sharePngBitmap(activity, bmp, "SidelineFamily-ScoreCard.png",
                "🏈 " + g.awayName + " " + g.awayScore + " – " + g.homeScore + " " + g.homeName);
    }

    private static void drawBoxRow(
            Canvas c,
            Paint tp,
            String team,
            List<Integer> scores,
            int total,
            int cols,
            float colStart,
            float colStep,
            float y) {
        tp.setTextAlign(Paint.Align.LEFT);
        tp.setColor(0xFFFFFFFF);
        tp.setTextSize(28f);
        c.drawText(trimStr(team, 17), 96f, y, tp);
        tp.setTextAlign(Paint.Align.CENTER);
        tp.setColor(0xFFD7E2EC);
        for (int i = 0; i < cols; i++) {
            int val = i < scores.size() ? scores.get(i) : 0;
            c.drawText(String.valueOf(val), colStart + i * colStep, y, tp);
        }
        tp.setColor(0xFFF5B324);
        c.drawText(String.valueOf(total), 950f, y, tp);
    }

    private static String computePlayerOfTheGameLine(GameState g) {
        Map<String, Integer> ptsByPlayer = new LinkedHashMap<>();
        Map<String, Integer> hlByPlayer = new LinkedHashMap<>();
        for (GameState.PlayEntry pe : g.plays) {
            if (pe == null || pe.player == null || pe.player.trim().isEmpty()) continue;
            String k = pe.player.trim();
            ptsByPlayer.put(k, (ptsByPlayer.containsKey(k) ? ptsByPlayer.get(k) : 0) + pe.points);
            hlByPlayer.put(k, (hlByPlayer.containsKey(k) ? hlByPlayer.get(k) : 0) + 1);
        }
        String best = null;
        int bestScore = -1;
        for (String k : hlByPlayer.keySet()) {
            int metric = ptsByPlayer.get(k) * 10 + hlByPlayer.get(k);
            if (metric > bestScore) {
                bestScore = metric;
                best = k;
            }
        }
        if (best == null) {
            return g.awayScore == g.homeScore
                    ? ("Hard-Fought Matchup: " + g.awayName + " vs " + g.homeName)
                    : ((g.awayScore > g.homeScore ? g.awayName : g.homeName) + " Team Victory!");
        }
        return best + "  —  " + ptsByPlayer.get(best) + " Pts • "
                + hlByPlayer.get(best) + " Tagged Plays";
    }

    // =========================================================================
    // 5. COLOR-CODED QB WRISTBAND PLAY DESIGNER & 6-PANEL PNG EXPORTER
    // =========================================================================
    public static final int[] ROUTE_COLORS = {
        0xFFF5B324, // Gold (X / Split End)
        0xFF38BDF8, // Sky Blue (Slot / Y)
        0xFFFF7A59, // Coral (RB / H-Back)
        0xFF4ADE80, // Lime (Z / Flanker)
        0xFFF8FAFC  // White (Center / TE)
    };
    public static final String[] ROUTE_LABELS = {"Gold X", "Blue Y", "Coral RB", "Lime Z", "White C"};

    public static final class WristbandPlay {
        public String name;
        public String formation; // "5v5 Flag" | "8v8 BAYFL Flag" | "11v11 Tackle"
        // Up to 5 color-coded routes, each route is a list of [xNorm, yNorm] in [0..1]
        public final List<List<float[]>> routes = new ArrayList<>();

        public WristbandPlay(String name, String formation) {
            this.name = name;
            this.formation = formation;
            for (int i = 0; i < 5; i++) {
                routes.add(new ArrayList<float[]>());
            }
        }

        public JSONObject toJson() {
            JSONObject o = new JSONObject();
            try {
                o.put("name", name);
                o.put("formation", formation);
                JSONArray rArr = new JSONArray();
                for (List<float[]> rt : routes) {
                    JSONArray pts = new JSONArray();
                    for (float[] xy : rt) {
                        JSONArray pair = new JSONArray();
                        pair.put(Math.round(xy[0] * 1000f) / 1000.0);
                        pair.put(Math.round(xy[1] * 1000f) / 1000.0);
                        pts.put(pair);
                    }
                    rArr.put(pts);
                }
                o.put("routes", rArr);
            } catch (Exception ignored) {
            }
            return o;
        }

        public static WristbandPlay fromJson(JSONObject o) {
            WristbandPlay wp = new WristbandPlay(
                    o.optString("name", "Play 1"),
                    o.optString("formation", "8v8 BAYFL Flag"));
            JSONArray rArr = o.optJSONArray("routes");
            if (rArr != null) {
                for (int i = 0; i < Math.min(5, rArr.length()); i++) {
                    JSONArray pts = rArr.optJSONArray(i);
                    if (pts != null) {
                        for (int j = 0; j < pts.length(); j++) {
                            JSONArray pair = pts.optJSONArray(j);
                            if (pair != null && pair.length() >= 2) {
                                wp.routes.get(i).add(new float[] {
                                    (float) pair.optDouble(0, 0.5),
                                    (float) pair.optDouble(1, 0.75)
                                });
                            }
                        }
                    }
                }
            }
            return wp;
        }
    }

    public static List<WristbandPlay> loadWristbandPlaybook(Context ctx) {
        SharedPreferences sp = ctx.getSharedPreferences(PREFS_WRISTBAND, Context.MODE_PRIVATE);
        String raw = sp.getString(KEY_PLAYBOOK_JSON, "");
        if (raw != null && !raw.isEmpty()) {
            try {
                JSONArray arr = new JSONArray(raw);
                List<WristbandPlay> list = new ArrayList<>();
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject o = arr.optJSONObject(i);
                    if (o != null) list.add(WristbandPlay.fromJson(o));
                }
                if (list.size() == 6) return list;
            } catch (Exception ignored) {
            }
        }
        return createDefault6PlayWristband();
    }

    public static void saveWristbandPlaybook(Context ctx, List<WristbandPlay> plays) {
        JSONArray arr = new JSONArray();
        for (WristbandPlay wp : plays) {
            arr.put(wp.toJson());
        }
        ctx.getSharedPreferences(PREFS_WRISTBAND, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_PLAYBOOK_JSON, arr.toString())
                .apply();
    }

    public static List<WristbandPlay> createDefault6PlayWristband() {
        List<WristbandPlay> list = new ArrayList<>();

        WristbandPlay p1 = new WristbandPlay("1. Mesh Cross", "8v8 BAYFL Flag");
        addRoute(p1, 0, 0.14f, 0.75f, 0.14f, 0.55f, 0.72f, 0.48f);
        addRoute(p1, 1, 0.86f, 0.75f, 0.86f, 0.58f, 0.28f, 0.52f);
        addRoute(p1, 2, 0.50f, 0.88f, 0.78f, 0.72f, 0.90f, 0.58f);
        addRoute(p1, 3, 0.30f, 0.75f, 0.30f, 0.26f, 0.14f, 0.18f);
        addRoute(p1, 4, 0.50f, 0.75f, 0.50f, 0.42f);
        list.add(p1);

        WristbandPlay p2 = new WristbandPlay("2. Flood Right", "8v8 BAYFL Flag");
        addRoute(p2, 0, 0.15f, 0.75f, 0.15f, 0.38f, 0.45f, 0.25f);
        addRoute(p2, 1, 0.72f, 0.75f, 0.72f, 0.42f, 0.93f, 0.38f);
        addRoute(p2, 2, 0.50f, 0.88f, 0.85f, 0.74f, 0.94f, 0.68f);
        addRoute(p2, 3, 0.88f, 0.75f, 0.88f, 0.16f);
        addRoute(p2, 4, 0.50f, 0.75f, 0.64f, 0.55f);
        list.add(p2);

        WristbandPlay p3 = new WristbandPlay("3. Jet Sweep Left", "8v8 BAYFL Flag");
        addRoute(p3, 2, 0.80f, 0.80f, 0.48f, 0.83f, 0.16f, 0.65f, 0.12f, 0.24f);
        addRoute(p3, 0, 0.15f, 0.75f, 0.26f, 0.55f);
        addRoute(p3, 3, 0.32f, 0.75f, 0.38f, 0.55f);
        addRoute(p3, 1, 0.88f, 0.75f, 0.88f, 0.30f);
        list.add(p3);

        WristbandPlay p4 = new WristbandPlay("4. Double Slants", "5v5 Flag");
        addRoute(p4, 0, 0.14f, 0.75f, 0.14f, 0.58f, 0.42f, 0.42f);
        addRoute(p4, 1, 0.30f, 0.75f, 0.30f, 0.60f, 0.56f, 0.44f);
        addRoute(p4, 3, 0.86f, 0.75f, 0.86f, 0.58f, 0.58f, 0.42f);
        addRoute(p4, 4, 0.50f, 0.75f, 0.50f, 0.24f);
        list.add(p4);

        WristbandPlay p5 = new WristbandPlay("5. Endzone Corner", "8v8 BAYFL Flag");
        addRoute(p5, 0, 0.18f, 0.75f, 0.18f, 0.42f, 0.06f, 0.18f);
        addRoute(p5, 1, 0.82f, 0.75f, 0.82f, 0.42f, 0.94f, 0.18f);
        addRoute(p5, 4, 0.50f, 0.75f, 0.50f, 0.52f, 0.32f, 0.52f);
        addRoute(p5, 2, 0.50f, 0.88f, 0.68f, 0.68f);
        list.add(p5);

        WristbandPlay p6 = new WristbandPlay("6. Power Off-Tackle", "11v11 Tackle");
        addRoute(p6, 2, 0.50f, 0.90f, 0.64f, 0.72f, 0.68f, 0.26f);
        addRoute(p6, 0, 0.12f, 0.75f, 0.12f, 0.25f);
        addRoute(p6, 3, 0.88f, 0.75f, 0.82f, 0.52f);
        addRoute(p6, 4, 0.58f, 0.75f, 0.54f, 0.56f);
        list.add(p6);

        return list;
    }

    private static void addRoute(WristbandPlay wp, int colorIdx, float... coords) {
        List<float[]> r = wp.routes.get(colorIdx);
        r.clear();
        for (int i = 0; i + 1 < coords.length; i += 2) {
            r.add(new float[] {coords[i], coords[i + 1]});
        }
    }

    public static final class WristbandDesignerCanvasView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private final RectF rect = new RectF();

        private WristbandPlay activePlay;
        private int activeColorIndex = 0;

        public WristbandDesignerCanvasView(Context context, WristbandPlay play) {
            super(context);
            this.activePlay = play;
            textPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        }

        public void setPlay(WristbandPlay play) {
            this.activePlay = play;
            invalidate();
        }

        public void setActiveColorIndex(int idx) {
            this.activeColorIndex = Math.max(0, Math.min(4, idx));
        }

        public void clearActiveRoute() {
            if (activePlay != null) {
                activePlay.routes.get(activeColorIndex).clear();
                invalidate();
            }
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            int w = MeasureSpec.getSize(widthMeasureSpec);
            if (w <= 0) w = UiTheme.dp(getContext(), 320f);
            int h = Math.round(w * 0.68f);
            setMeasuredDimension(w, resolveSize(h, heightMeasureSpec));
        }

        @Override
        protected void onDraw(Canvas canvas) {
            drawWristbandPlayPanel(canvas, paint, textPaint, path, rect,
                    activePlay, 0, 0, getWidth(), getHeight(), true);
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            if (activePlay == null) return false;
            int action = event.getActionMasked();
            float w = Math.max(1, getWidth());
            float h = Math.max(1, getHeight());
            float nx = Math.min(0.96f, Math.max(0.04f, event.getX() / w));
            float ny = Math.min(0.95f, Math.max(0.06f, event.getY() / h));

            if (action == MotionEvent.ACTION_DOWN) {
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                List<float[]> r = activePlay.routes.get(activeColorIndex);
                r.clear();
                r.add(new float[] {nx, ny});
                invalidate();
                return true;
            } else if (action == MotionEvent.ACTION_MOVE || action == MotionEvent.ACTION_UP) {
                List<float[]> r = activePlay.routes.get(activeColorIndex);
                if (r.isEmpty()) {
                    r.add(new float[] {nx, ny});
                } else {
                    float[] last = r.get(r.size() - 1);
                    float dist = (float) Math.hypot(nx - last[0], ny - last[1]);
                    if (dist >= 0.045f || action == MotionEvent.ACTION_UP) {
                        if (r.size() < 24) r.add(new float[] {nx, ny});
                    }
                }
                invalidate();
                return true;
            }
            return super.onTouchEvent(event);
        }
    }

    private static void drawWristbandPlayPanel(
            Canvas c,
            Paint p,
            Paint tp,
            Path path,
            RectF rect,
            WristbandPlay wp,
            float left,
            float top,
            float w,
            float h,
            boolean showHint) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFF1F5D34);
        rect.set(left, top, left + w, top + h);
        c.drawRoundRect(rect, 22f, 22f, p);

        // Top Endzone band
        p.setColor(0x44FCC934);
        c.drawRect(left, top, left + w, top + h * 0.14f, p);

        // Yard lines + Line of Scrimmage (y = 0.75)
        p.setStyle(Paint.Style.STROKE);
        for (int i = 1; i <= 4; i++) {
            float y = top + h * (i * 0.20f);
            p.setColor(0x44FFFFFF);
            p.setStrokeWidth(1.6f);
            c.drawLine(left + 8f, y, left + w - 8f, y, p);
        }
        float losY = top + h * 0.75f;
        p.setColor(0xFF38BDF8);
        p.setStrokeWidth(3.0f);
        c.drawLine(left + 6f, losY, left + w - 6f, losY, p);

        // QB Marker
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFF0E171F);
        c.drawCircle(left + w * 0.5f, top + h * 0.86f, Math.max(8f, w * 0.026f), p);
        p.setStyle(Paint.Style.STROKE);
        p.setColor(0xFFFFFFFF);
        p.setStrokeWidth(2f);
        c.drawCircle(left + w * 0.5f, top + h * 0.86f, Math.max(8f, w * 0.026f), p);

        if (wp != null) {
            for (int idx = 0; idx < Math.min(5, wp.routes.size()); idx++) {
                List<float[]> pts = wp.routes.get(idx);
                if (pts == null || pts.isEmpty()) continue;
                int col = ROUTE_COLORS[idx];
                float sx = left + pts.get(0)[0] * w;
                float sy = top + pts.get(0)[1] * h;

                // Player origin dot
                p.setStyle(Paint.Style.FILL);
                p.setColor(col);
                c.drawCircle(sx, sy, Math.max(7f, w * 0.024f), p);

                if (pts.size() >= 2) {
                    path.reset();
                    path.moveTo(sx, sy);
                    for (int k = 1; k < pts.size(); k++) {
                        path.lineTo(left + pts.get(k)[0] * w, top + pts.get(k)[1] * h);
                    }
                    p.setStyle(Paint.Style.STROKE);
                    p.setStrokeWidth(Math.max(4f, w * 0.013f));
                    p.setStrokeCap(Paint.Cap.ROUND);
                    p.setStrokeJoin(Paint.Join.ROUND);
                    c.drawPath(path, p);

                    // Arrowhead at end of route
                    float[] prev = pts.get(pts.size() - 2);
                    float[] end = pts.get(pts.size() - 1);
                    float ex = left + end[0] * w;
                    float ey = top + end[1] * h;
                    double ang = Math.atan2((end[1] - prev[1]) * h, (end[0] - prev[0]) * w);
                    float aLen = Math.max(10f, w * 0.032f);
                    c.drawLine(ex, ey,
                            (float) (ex - aLen * Math.cos(ang - 0.55)),
                            (float) (ey - aLen * Math.sin(ang - 0.55)), p);
                    c.drawLine(ex, ey,
                            (float) (ex - aLen * Math.cos(ang + 0.55)),
                            (float) (ey - aLen * Math.sin(ang + 0.55)), p);
                }
            }
        }

        if (showHint) {
            tp.setColor(0xCCFFFFFF);
            tp.setTextSize(Math.max(18f, w * 0.032f));
            tp.setTextAlign(Paint.Align.CENTER);
            c.drawText("ENDZONE  (Drag finger from LOS blue line to draw route)",
                    left + w * 0.5f, top + h * 0.095f, tp);
        }
    }

    public static void renderAndShareWristbandSheetPng(
            Activity activity, List<WristbandPlay> plays, String teamTitle) throws Exception {
        int W = 1400;
        int H = 980;
        Bitmap bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG);
        Path path = new Path();
        RectF rect = new RectF();

        p.setColor(0xFF0E161E);
        c.drawRect(0, 0, W, H, p);

        tp.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        tp.setColor(0xFFF5B324);
        tp.setTextSize(32f);
        tp.setTextAlign(Paint.Align.CENTER);
        c.drawText("QB WRISTBAND PLAY CARD  •  " + trimStr(teamTitle, 36).toUpperCase(Locale.US),
                W * 0.5f, 54f, tp);

        float padX = 34f;
        float gap = 24f;
        float cardW = (W - padX * 2f - gap * 2f) / 3f;
        float cardH = 408f;

        for (int i = 0; i < Math.min(6, plays.size()); i++) {
            int col = i % 3;
            int row = i / 3;
            float x = padX + col * (cardW + gap);
            float y = 84f + row * (cardH + gap);

            WristbandPlay wp = plays.get(i);
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFF192430);
            rect.set(x, y, x + cardW, y + cardH);
            c.drawRoundRect(rect, 24f, 24f, p);

            tp.setColor(0xFFFFFFFF);
            tp.setTextSize(24f);
            tp.setTextAlign(Paint.Align.LEFT);
            c.drawText(trimStr(wp.name, 22), x + 16f, y + 34f, tp);

            tp.setColor(0xFF9EB0BE);
            tp.setTextSize(17f);
            tp.setTextAlign(Paint.Align.RIGHT);
            c.drawText(wp.formation, x + cardW - 16f, y + 33f, tp);

            drawWristbandPlayPanel(c, p, tp, path, rect,
                    wp, x + 12f, y + 48f, cardW - 24f, cardH - 60f, false);
        }

        sharePngBitmap(activity, bmp, "SidelineFamily-QB-Wristband.png",
                "🏈 " + teamTitle + " — 6-Play Color-Coded QB Wristband Card");
    }

    private static void sharePngBitmap(
            Activity activity, Bitmap bmp, String fileName, String shareCaption) throws Exception {
        File dir = new File(activity.getCacheDir(), "shares");
        if (!dir.exists()) dir.mkdirs();
        File outFile = new File(dir, fileName);
        try (FileOutputStream fos = new FileOutputStream(outFile)) {
            bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
            fos.flush();
        }
        Uri uri = ApkFileProvider.getUriForSharedPng(activity, outFile);
        Intent share = new Intent(Intent.ACTION_SEND);
        share.setType("image/png");
        share.putExtra(Intent.EXTRA_STREAM, uri);
        share.putExtra(Intent.EXTRA_TEXT, shareCaption);
        share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        activity.startActivity(Intent.createChooser(share, "Share Broadcast Graphic"));
    }

    private static String trimStr(String s, int max) {
        if (s == null) return "";
        return s.length() <= max ? s : (s.substring(0, max - 1) + "…");
    }
}
