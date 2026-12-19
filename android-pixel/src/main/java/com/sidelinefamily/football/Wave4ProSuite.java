package com.sidelinefamily.football;

import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.net.Uri;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewParent;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Wave 4 Pro Flagship Suite (v3.9.0):
 * - Pillar 3: Live Win-Probability Engine, Dual-Team Next-Gen Stats Curve & Division-Aware 4th-Down Analytics Coach
 * - Pillar 4: Interactive 3D-Tiltable Holographic Foil Athlete Trading Cards (Front/Back Flip, Custom Photo or Varsity Jersey Art, 1080x1520 PNG Export)
 */
public final class Wave4ProSuite {

    private static final Typeface COND_BOLD = Typeface.create("sans-serif-condensed", Typeface.BOLD);
    private static final Typeface SANS_BOLD = Typeface.create("sans-serif", Typeface.BOLD);
    private static final Typeface SANS_REG = Typeface.create("sans-serif", Typeface.NORMAL);

    private Wave4ProSuite() {}

    // =========================================================================
    // PILLAR 3A: LIVE WIN-PROBABILITY ENGINE & DUAL-TEAM CURVE
    // =========================================================================

    public static final class WinProbPoint {
        public final int index;
        public final float homeWinProb; // 0.005 .. 0.995
        public final String label;
        public final boolean scoringPlay;

        public WinProbPoint(int index, float homeWinProb, String label, boolean scoringPlay) {
            this.index = index;
            this.homeWinProb = homeWinProb;
            this.label = label;
            this.scoringPlay = scoringPlay;
        }

        public float homeWinProb() {
            return homeWinProb;
        }

        public float awayWinProb() {
            return 1f - homeWinProb;
        }
    }

    public static float computeSituationalHomeWinProb(
            int awayScore,
            int homeScore,
            int period,
            int totalPeriods,
            int periodMinutes,
            int clockSeconds,
            String possession,
            int down,
            int yardsToGo,
            int ballOn,
            int fieldLength,
            String status) {
        int scoreDiff = homeScore - awayScore;
        if ("final".equals(status)) {
            if (scoreDiff > 0) return 0.995f;
            if (scoreDiff < 0) return 0.005f;
            return 0.50f;
        }

        int totalRegSec = Math.max(120, totalPeriods * Math.max(1, periodMinutes) * 60);
        float remRatio;
        if (period > totalPeriods) {
            remRatio = 0.06f;
        } else {
            int periodsLeftAfterCurrent = Math.max(0, totalPeriods - period);
            int remSec = Math.max(0, clockSeconds)
                    + periodsLeftAfterCurrent * Math.max(1, periodMinutes) * 60;
            remRatio = Math.max(0.03f, Math.min(1f, remSec / (float) totalRegSec));
        }

        // Expected points advantage of current possession & field position
        int safeLen = Math.max(40, fieldLength);
        int offenseDistFromOwnGoal = "home".equals(possession) ? (safeLen - ballOn) : ballOn;
        float fieldFrac = Math.max(0f, Math.min(1f, offenseDistFromOwnGoal / (float) safeLen));
        float downFactor = down == 1 ? 1.0f : (down == 2 ? 0.78f : (down == 3 ? 0.48f : 0.18f));
        float distPenalty = Math.min(0.45f, Math.max(0f, (yardsToGo - 5) * 0.03f));
        float expectedPossPts = (0.75f + fieldFrac * 3.1f) * Math.max(0.1f, downFactor - distPenalty);
        float signedPossEdge = "home".equals(possession) ? expectedPossPts : -expectedPossPts;

        float effectivePointDiff = scoreDiff + (signedPossEdge * (0.45f + 0.55f * (1f - remRatio)));
        double timeLeverage = 0.21 / Math.sqrt(Math.max(0.045, remRatio));
        double z = effectivePointDiff * timeLeverage;
        double p = 1.0 / (1.0 + Math.exp(-z));
        return (float) Math.max(0.005, Math.min(0.995, p));
    }

    public static List<WinProbPoint> computeWinProbabilitySeries(GameState g) {
        List<WinProbPoint> series = new ArrayList<>();
        if (g == null) {
            series.add(new WinProbPoint(0, 0.5f, "Kickoff", false));
            return series;
        }
        series.add(new WinProbPoint(0, 0.50f, "Kickoff • 50%", false));

        int n = g.plays.size();
        int stepIdx = 1;
        // Plays are stored newest-first (index 0 is latest)
        for (int i = n - 1; i >= 0; i--) {
            GameState.PlayEntry pe = g.plays.get(i);
            int pNum = parsePeriodNum(pe.periodLabel, g.totalPeriods);
            int clkSec = parseClockStr(pe.time, g.periodMinutes * 60 / 2);
            String nextPoss = pe.points >= 6
                    ? ("away".equals(pe.side) ? "home" : "away")
                    : pe.side;
            float wp = computeSituationalHomeWinProb(
                    pe.awayScore,
                    pe.homeScore,
                    pNum,
                    g.totalPeriods,
                    g.periodMinutes,
                    clkSec,
                    nextPoss,
                    1,
                    10,
                    g.fieldLength / 2,
                    g.fieldLength,
                    "live");
            series.add(new WinProbPoint(
                    stepIdx++,
                    wp,
                    pe.periodLabel + " " + pe.time + " • " + pe.teamName + " " + pe.label,
                    pe.points > 0));
        }

        // Live current down/spot point
        float liveHomeWp = computeSituationalHomeWinProb(
                g.awayScore,
                g.homeScore,
                g.period,
                g.totalPeriods,
                g.periodMinutes,
                g.clockSeconds,
                g.possession,
                g.down,
                g.yardsToGo,
                g.ballOn,
                g.fieldLength,
                g.status);
        series.add(new WinProbPoint(
                stepIdx,
                liveHomeWp,
                "Now • " + g.formatDownAndDistance(),
                false));
        return series;
    }

    private static int parsePeriodNum(String lbl, int totalPeriods) {
        if (lbl == null) return 1;
        String up = lbl.trim().toUpperCase(Locale.US);
        if (up.contains("OT")) return totalPeriods + 1;
        String digits = up.replaceAll("[^0-9]", "");
        if (!digits.isEmpty()) {
            try {
                return Math.max(1, Integer.parseInt(digits));
            } catch (Exception ignored) {
            }
        }
        return 1;
    }

    private static int parseClockStr(String clock, int fallback) {
        if (clock == null || !clock.contains(":")) return fallback;
        try {
            String[] parts = clock.trim().split(":");
            return Integer.parseInt(parts[0]) * 60 + Integer.parseInt(parts[1]);
        } catch (Exception ignored) {
            return fallback;
        }
    }

    /**
     * Custom Canvas Next-Gen Stats Dual-Team Win-Probability Curve View.
     */
    public static final class WinProbabilityChartView extends View {
        private GameState game;
        private List<WinProbPoint> points = new ArrayList<>();
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint dashPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        public WinProbabilityChartView(Context context) {
            super(context);
            dashPaint.setStyle(Paint.Style.STROKE);
            dashPaint.setStrokeWidth(2f);
            dashPaint.setColor(0x38FFFFFF);
            dashPaint.setPathEffect(new DashPathEffect(new float[] {10f, 8f}, 0f));
        }

        public void bindGame(GameState g) {
            this.game = g;
            this.points = computeWinProbabilitySeries(g);
            invalidate();
        }

        @Override
        protected void onDraw(Canvas c) {
            super.onDraw(c);
            int w = getWidth();
            int h = getHeight();
            if (w <= 10 || h <= 10 || game == null) return;

            int awayColor = 0xFF000000 | (game.parseAwayColor() & 0x00FFFFFF);
            int homeColor = 0xFF000000 | (game.parseHomeColor() & 0x00FFFFFF);
            int awayBright = UiTheme.blendColors(awayColor, Color.WHITE, 0.25f);
            int homeBright = UiTheme.blendColors(homeColor, Color.WHITE, 0.25f);

            // Background rounded dark broadcast panel
            paint.setStyle(Paint.Style.FILL);
            paint.setShader(new LinearGradient(
                    0f, 0f, 0f, h,
                    new int[] {
                        UiTheme.withAlpha(awayColor, 58),
                        0xEC0C141D,
                        UiTheme.withAlpha(homeColor, 58)
                    },
                    new float[] {0f, 0.5f, 1f},
                    Shader.TileMode.CLAMP));
            c.drawRoundRect(new RectF(0f, 0f, w, h), 28f, 28f, paint);
            paint.setShader(null);

            float padL = 22f;
            float padR = 22f;
            float padT = 36f;
            float padB = 30f;
            float plotW = Math.max(10f, w - padL - padR);
            float plotH = Math.max(10f, h - padT - padB);
            float midY = padT + plotH * 0.5f;

            // 50% Midline
            c.drawLine(padL, midY, w - padR, midY, dashPaint);

            // Team labels top (Away 100%) and bottom (Home 100%)
            WinProbPoint latest = points.isEmpty()
                    ? new WinProbPoint(0, 0.5f, "", false)
                    : points.get(points.size() - 1);
            float awayPct = latest.awayWinProb() * 100f;
            float homePct = latest.homeWinProb() * 100f;

            paint.setTypeface(COND_BOLD);
            paint.setFontFeatureSettings("tnum");
            paint.setTextSize(Math.max(22f, h * 0.105f));
            paint.setTextAlign(Paint.Align.LEFT);
            paint.setColor(awayBright);
            c.drawText(
                    game.awayName.toUpperCase(Locale.US)
                            + String.format(Locale.US, "  %.1f%%", awayPct),
                    padL,
                    padT - 10f,
                    paint);

            paint.setTextAlign(Paint.Align.RIGHT);
            paint.setColor(homeBright);
            c.drawText(
                    game.homeName.toUpperCase(Locale.US)
                            + String.format(Locale.US, "  %.1f%%", homePct),
                    w - padR,
                    h - 8f,
                    paint);

            // Plot curve: top = 100% Away (homeWp = 0), bottom = 100% Home (homeWp = 1)
            int count = points.size();
            if (count >= 2) {
                Path curve = new Path();
                Path fillArea = new Path();
                for (int i = 0; i < count; i++) {
                    WinProbPoint pt = points.get(i);
                    float x = padL + (i / (float) (count - 1)) * plotW;
                    float y = padT + pt.homeWinProb * plotH;
                    if (i == 0) {
                        curve.moveTo(x, y);
                        fillArea.moveTo(x, midY);
                        fillArea.lineTo(x, y);
                    } else {
                        curve.lineTo(x, y);
                        fillArea.lineTo(x, y);
                    }
                }
                float lastX = padL + plotW;
                float lastY = padT + latest.homeWinProb * plotH;
                fillArea.lineTo(lastX, midY);
                fillArea.close();

                boolean awayFavored = latest.awayWinProb() >= 0.5f;
                int leadColor = awayFavored ? awayBright : homeBright;

                paint.setStyle(Paint.Style.FILL);
                paint.setColor(UiTheme.withAlpha(leadColor, 54));
                c.drawPath(fillArea, paint);

                // Glow & primary stroke
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeCap(Paint.Cap.ROUND);
                paint.setStrokeJoin(Paint.Join.ROUND);
                paint.setStrokeWidth(8.5f);
                paint.setColor(UiTheme.withAlpha(leadColor, 72));
                c.drawPath(curve, paint);

                paint.setStrokeWidth(4.2f);
                paint.setColor(leadColor);
                c.drawPath(curve, paint);

                // Scoring milestone markers + live pulse dot
                paint.setStyle(Paint.Style.FILL);
                for (int i = 0; i < count; i++) {
                    WinProbPoint pt = points.get(i);
                    if (!pt.scoringPlay && i < count - 1) continue;
                    float x = padL + (i / (float) (count - 1)) * plotW;
                    float y = padT + pt.homeWinProb * plotH;
                    paint.setColor(i == count - 1 ? 0xFFFCC934 : Color.WHITE);
                    c.drawCircle(x, y, i == count - 1 ? 7.5f : 4.5f, paint);
                }
            }
        }
    }

    // =========================================================================
    // PILLAR 3B: DIVISION-AWARE 4TH-DOWN & SITUATIONAL ANALYTICS COACH
    // =========================================================================

    public static final class FourthDownAdvice {
        public final String recommendedAction;
        public final float recommendedWpPct;
        public final float edgePct;
        public final float goWinProbPct;
        public final float goConversionPct;
        public final float puntWinProbPct;
        public final String puntLabel;
        public final boolean fgAllowed;
        public final float fgWinProbPct;
        public final float fgMakePct;
        public final String fgLabel;
        public final String rationale;

        public FourthDownAdvice(
                String recommendedAction,
                float recommendedWpPct,
                float edgePct,
                float goWinProbPct,
                float goConversionPct,
                float puntWinProbPct,
                String puntLabel,
                boolean fgAllowed,
                float fgWinProbPct,
                float fgMakePct,
                String fgLabel,
                String rationale) {
            this.recommendedAction = recommendedAction;
            this.recommendedWpPct = recommendedWpPct;
            this.edgePct = edgePct;
            this.goWinProbPct = goWinProbPct;
            this.goConversionPct = goConversionPct;
            this.puntWinProbPct = puntWinProbPct;
            this.puntLabel = puntLabel;
            this.fgAllowed = fgAllowed;
            this.fgWinProbPct = fgWinProbPct;
            this.fgMakePct = fgMakePct;
            this.fgLabel = fgLabel;
            this.rationale = rationale;
        }
    }

    public static FourthDownAdvice evaluateFourthDownCoach(
            GameState g, FootballRulesEngine.LevelSpec lvl, int windMph) {
        if (g == null) g = GameState.createFresh("youth_flag");
        if (lvl == null) lvl = FootballRulesEngine.getLevelById(g.levelId);

        boolean offenseIsHome = "home".equals(g.possession);
        String oppSide = offenseIsHome ? "away" : "home";
        int fieldLen = Math.max(40, g.fieldLength);
        int distToGoal = offenseIsHome ? g.ballOn : (fieldLen - g.ballOn);
        int ytg = Math.max(1, g.yardsToGo);
        boolean inNoRunZone = g.isInFlagNoRunZone();

        // 1. GO FOR IT conversion & expected Win Probability
        float baseConv;
        if (ytg <= 1) baseConv = 0.73f;
        else if (ytg <= 2) baseConv = 0.63f;
        else if (ytg <= 4) baseConv = 0.52f;
        else if (ytg <= 7) baseConv = 0.41f;
        else if (ytg <= 10) baseConv = 0.31f;
        else if (ytg <= 15) baseConv = 0.21f;
        else baseConv = 0.14f;
        if (inNoRunZone) {
            baseConv *= 0.88f; // Pass-only restriction inside 5-yd Flag No-Run Zone
        }

        int tdPts = 6;
        int fgPts = 0;
        for (FootballRulesEngine.ScorePlay sp : lvl.scoringPlays) {
            if (sp.isTD) tdPts = sp.points;
            if (!sp.isTD && sp.id != null && sp.id.toLowerCase(Locale.US).contains("fg")) {
                fgPts = Math.max(fgPts, sp.points);
            }
            if (!sp.isTD && sp.label != null
                    && sp.label.toLowerCase(Locale.US).contains("field goal")) {
                fgPts = Math.max(fgPts, sp.points);
            }
        }

        // Outcome if Go For It succeeds
        float wpConvert;
        if (ytg >= distToGoal) {
            int nextAw = offenseIsHome ? g.awayScore : (g.awayScore + tdPts + 1);
            int nextHm = offenseIsHome ? (g.homeScore + tdPts + 1) : g.homeScore;
            float homeWp = computeSituationalHomeWinProb(
                    nextAw, nextHm, g.period, g.totalPeriods, g.periodMinutes,
                    Math.max(0, g.clockSeconds - 8), oppSide, 1, 10, fieldLen / 2, fieldLen, g.status);
            wpConvert = offenseIsHome ? homeWp : (1f - homeWp);
        } else {
            int newSpot = offenseIsHome
                    ? Math.max(1, g.ballOn - ytg)
                    : Math.min(fieldLen - 1, g.ballOn + ytg);
            int nextYtg = GameState.computeDefaultYardsToGo(lvl, newSpot, g.possession);
            float homeWp = computeSituationalHomeWinProb(
                    g.awayScore, g.homeScore, g.period, g.totalPeriods, g.periodMinutes,
                    Math.max(0, g.clockSeconds - 8), g.possession, 1, nextYtg, newSpot, fieldLen, g.status);
            wpConvert = offenseIsHome ? homeWp : (1f - homeWp);
        }

        // Outcome if Go For It fails (turnover on downs; BAYFL Flag spots at own 20 unless inside)
        int failSpot = g.ballOn;
        if ("bayfl_flag".equals(lvl.id)) {
            failSpot = "away".equals(oppSide) ? 10 : (fieldLen - 10);
        }
        float homeWpFail = computeSituationalHomeWinProb(
                g.awayScore, g.homeScore, g.period, g.totalPeriods, g.periodMinutes,
                Math.max(0, g.clockSeconds - 8), oppSide, 1, 10, failSpot, fieldLen, g.status);
        float wpFail = offenseIsHome ? homeWpFail : (1f - homeWpFail);
        float goWp = baseConv * wpConvert + (1f - baseConv) * wpFail;

        // 2. PUNT / BAYFL WALK-OFF PUNT (+20) / FLAG COACH PUNT
        boolean isBayflWalkOffDiv = BayflLeagueManager.hasTwentyYardWalkOffPunt(lvl.id);
        String puntLbl;
        int puntNet;
        if (isBayflWalkOffDiv) {
            if (distToGoal <= 40) {
                puntLbl = "PUNT (Walk-Off Blocked ≤Opp 40)";
                puntNet = Math.min(20, Math.max(8, distToGoal - 12));
            } else {
                puntLbl = "WALK-OFF PUNT (+20 YD)";
                puntNet = 20;
            }
        } else if ("bayfl_flag".equals(lvl.id) || lvl.noRunZones || fieldLen <= 50) {
            puntLbl = "COACH / FLAG PUNT";
            puntNet = Math.max(10, Math.min(25, distToGoal / 2));
        } else {
            puntLbl = "PUNT";
            int windDrag = Math.max(0, (windMph - 10) / 3);
            puntNet = Math.max(15, Math.min(37 - windDrag, distToGoal - 15));
        }
        int puntSpot = offenseIsHome
                ? Math.max(5, g.ballOn - puntNet)
                : Math.min(fieldLen - 5, g.ballOn + puntNet);
        float homeWpPunt = computeSituationalHomeWinProb(
                g.awayScore, g.homeScore, g.period, g.totalPeriods, g.periodMinutes,
                Math.max(0, g.clockSeconds - 10), oppSide, 1, 10, puntSpot, fieldLen, g.status);
        float puntWp = offenseIsHome ? homeWpPunt : (1f - homeWpPunt);

        // 3. FIELD GOAL (only if division rulebook includes FG scoring play)
        boolean fgAllowed = fgPts > 0;
        float fgMake = 0f;
        float fgWp = 0f;
        int kickDistYds = distToGoal + (fieldLen >= 80 ? 17 : 10);
        String fgLbl = fgAllowed ? ("FIELD GOAL (" + kickDistYds + " YD • +" + fgPts + ")") : "FG N/A (No Kick Rule)";
        if (fgAllowed) {
            if (kickDistYds <= 27) fgMake = 0.88f;
            else if (kickDistYds <= 35) fgMake = 0.76f;
            else if (kickDistYds <= 43) fgMake = 0.61f;
            else if (kickDistYds <= 51) fgMake = 0.44f;
            else if (kickDistYds <= 57) fgMake = 0.24f;
            else fgMake = 0.07f;

            // Youth / HS kicker range realism + live wind penalty
            if (lvl.id.contains("youth") || lvl.id.contains("peewee") || BayflLeagueManager.isBayflLevel(lvl.id)) {
                fgMake *= (kickDistYds > 34 ? 0.35f : 0.72f);
            } else if (lvl.id.contains("hs")) {
                fgMake *= (kickDistYds > 45 ? 0.58f : 0.86f);
            }
            if (windMph >= 12) {
                fgMake *= Math.max(0.55f, 1f - ((windMph - 10) * 0.022f));
            }
            fgMake = Math.max(0.02f, Math.min(0.95f, fgMake));

            int fgAw = offenseIsHome ? g.awayScore : (g.awayScore + fgPts);
            int fgHm = offenseIsHome ? (g.homeScore + fgPts) : g.homeScore;
            float homeWpMake = computeSituationalHomeWinProb(
                    fgAw, fgHm, g.period, g.totalPeriods, g.periodMinutes,
                    Math.max(0, g.clockSeconds - 6), oppSide, 1, 10, fieldLen / 2, fieldLen, g.status);
            float wpMake = offenseIsHome ? homeWpMake : (1f - homeWpMake);
            fgWp = fgMake * wpMake + (1f - fgMake) * wpFail;
        }

        // Pick best option and compute WP% edge over 2nd-best option
        String best = "GO FOR IT";
        float bestWp = goWp;
        float secondWp = puntWp;

        if (puntWp > bestWp) {
            secondWp = bestWp;
            bestWp = puntWp;
            best = puntLbl;
        } else {
            secondWp = puntWp;
        }

        if (fgAllowed) {
            if (fgWp > bestWp) {
                secondWp = bestWp;
                bestWp = fgWp;
                best = "FIELD GOAL (" + kickDistYds + " YD)";
            } else if (fgWp > secondWp) {
                secondWp = fgWp;
            }
        }

        float edgePct = Math.max(0.1f, (bestWp - secondWp) * 100f);
        String offName = offenseIsHome ? g.homeName : g.awayName;
        StringBuilder why = new StringBuilder();
        why.append(offName).append(" at ").append(g.formatDownAndDistance());
        if (inNoRunZone) {
            why.append(" [Flag 5-Yd No-Run Zone: Pass Only]");
        }
        if (windMph >= 12 && fgAllowed) {
            why.append(" • ").append(windMph).append(" mph wind factored");
        }
        why.append(" — ").append(best).append(String.format(Locale.US, " adds +%.1f%% Win Prob.", edgePct));

        return new FourthDownAdvice(
                best,
                bestWp * 100f,
                edgePct,
                goWp * 100f,
                baseConv * 100f,
                puntWp * 100f,
                puntLbl,
                fgAllowed,
                fgWp * 100f,
                fgMake * 100f,
                fgLbl,
                why.toString());
    }

    // =========================================================================
    // PILLAR 4: HOLOGRAPHIC FOIL ATHLETE DIGITAL TRADING CARDS
    // =========================================================================

    public static final class AthleteCardStats {
        public final String playerName;
        public final String jersey;
        public final String position;
        public final String side;
        public final String teamName;
        public final int teamColor;
        public final String teamLogoUrl;
        public final String divisionLabel;
        public final int touchdowns;
        public final int totalPoints;
        public final int highlightPlays;
        public final int snapsPlayed;
        public final String archetype;
        public final String scoutingNote;

        public AthleteCardStats(
                String playerName,
                String jersey,
                String position,
                String side,
                String teamName,
                int teamColor,
                String teamLogoUrl,
                String divisionLabel,
                int touchdowns,
                int totalPoints,
                int highlightPlays,
                int snapsPlayed,
                String archetype,
                String scoutingNote) {
            this.playerName = playerName;
            this.jersey = jersey;
            this.position = position;
            this.side = side;
            this.teamName = teamName;
            this.teamColor = teamColor;
            this.teamLogoUrl = teamLogoUrl;
            this.divisionLabel = divisionLabel;
            this.touchdowns = touchdowns;
            this.totalPoints = totalPoints;
            this.highlightPlays = highlightPlays;
            this.snapsPlayed = snapsPlayed;
            this.archetype = archetype;
            this.scoutingNote = scoutingNote;
        }
    }

    public static AthleteCardStats buildAthleteCardStats(
            GameState g,
            List<SidelineDatabaseHelper.SavedGameSummary> savedGames,
            GameState.RosterPlayer player) {
        String name = (player != null && !player.name.isEmpty()) ? player.name : "Family MVP";
        String jersey = (player != null && !player.jersey.isEmpty()) ? player.jersey : "1";
        String pos = (player != null && !player.position.isEmpty()) ? player.position : "ATH";
        String side = (player != null) ? player.side : "home";

        String teamName = "away".equals(side) ? g.awayName : g.homeName;
        int teamColor = "away".equals(side) ? g.parseAwayColor() : g.parseHomeColor();
        String logoUrl = "away".equals(side) ? g.awayLogoUrl : g.homeLogoUrl;
        FootballRulesEngine.LevelSpec lvl = FootballRulesEngine.getLevelById(g.levelId);

        int tds = 0;
        int pts = 0;
        int bigPlays = 0;
        String nameLower = name.toLowerCase(Locale.US);
        String tagLower = (player != null ? player.displayTag() : name).toLowerCase(Locale.US);

        List<GameState> gamesToScan = new ArrayList<>();
        gamesToScan.add(g);
        if (savedGames != null) {
            for (SidelineDatabaseHelper.SavedGameSummary sum : savedGames) {
                if (g.sqliteId > 0 && sum.id == g.sqliteId) continue;
                try {
                    GameState parsed = GameState.fromJsonString(sum.stateJson);
                    if (parsed != null) gamesToScan.add(parsed);
                } catch (Exception ignored) {
                }
            }
        }

        String latestHighlight = "";
        for (GameState scan : gamesToScan) {
            for (GameState.PlayEntry pe : scan.plays) {
                String pTag = pe.player == null ? "" : pe.player.toLowerCase(Locale.US);
                if (!pTag.isEmpty() && (pTag.contains(nameLower) || pTag.equals(tagLower))) {
                    pts += Math.max(0, pe.points);
                    if (pe.points >= 6) tds++;
                    bigPlays++;
                    if (latestHighlight.isEmpty()) {
                        latestHighlight = pe.label + " (" + pe.periodLabel + " " + pe.time + ")";
                    }
                }
            }
        }

        int snaps = 0;
        for (String key : g.playerSnaps.keySet()) {
            if (key != null && key.toLowerCase(Locale.US).contains(nameLower)) {
                Integer val = g.playerSnaps.get(key);
                if (val != null) snaps = Math.max(snaps, val);
            }
        }
        snaps = Math.max(snaps, bigPlays);

        String archetype;
        if (tds >= 2) archetype = "ENDZONE BREAKER";
        else if (pos.toUpperCase(Locale.US).contains("QB")) archetype = "FIELD GENERAL";
        else if (snaps >= 6) archetype = "IRONMAN SNAP LEADER";
        else if (bigPlays >= 1) archetype = "CLUTCH PLAYMAKER";
        else archetype = "ALL-PURPOSE VARSITY STAR";

        String note = latestHighlight.isEmpty()
                ? ("Official " + teamName + " roster standout in " + lvl.shortName
                        + ". Ready to light up the scoreboard on every snap!")
                : ("Signature Moment: " + latestHighlight + " for " + teamName
                        + " in " + lvl.shortName + " action.");

        return new AthleteCardStats(
                name,
                jersey,
                pos.toUpperCase(Locale.US),
                side,
                teamName,
                teamColor,
                logoUrl,
                lvl.shortName,
                tds,
                pts,
                bigPlays,
                snaps,
                archetype,
                note);
    }

    public static File saveCustomCardPhotoFromUri(Context context, String playerKey, Uri uri) {
        if (context == null || uri == null) return null;
        try {
            InputStream is = context.getContentResolver().openInputStream(uri);
            if (is == null) return null;
            Bitmap raw = BitmapFactory.decodeStream(is);
            is.close();
            if (raw == null) return null;

            int maxDim = 900;
            Bitmap scaled = raw;
            if (raw.getWidth() > maxDim || raw.getHeight() > maxDim) {
                float r = Math.min((float) maxDim / raw.getWidth(), (float) maxDim / raw.getHeight());
                scaled = Bitmap.createScaledBitmap(
                        raw,
                        Math.max(1, Math.round(raw.getWidth() * r)),
                        Math.max(1, Math.round(raw.getHeight() * r)),
                        true);
            }
            File dir = new File(context.getFilesDir(), "card_photos");
            if (!dir.exists()) dir.mkdirs();
            String safeKey = sanitizePhotoKey(playerKey);
            File out = new File(dir, safeKey + ".png");
            try (FileOutputStream fos = new FileOutputStream(out)) {
                scaled.compress(Bitmap.CompressFormat.PNG, 94, fos);
            }
            return out;
        } catch (Throwable ignored) {
            return null;
        }
    }

    public static Bitmap loadSavedCardPhotoOrNull(Context context, String playerKey) {
        if (context == null) return null;
        try {
            File dir = new File(context.getFilesDir(), "card_photos");
            File f = new File(dir, sanitizePhotoKey(playerKey) + ".png");
            if (f.isFile()) {
                return BitmapFactory.decodeFile(f.getAbsolutePath());
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static String sanitizePhotoKey(String raw) {
        if (raw == null || raw.trim().isEmpty()) return "default_mvp";
        return raw.trim().toLowerCase(Locale.US).replaceAll("[^a-z0-9_]", "_");
    }

    /**
     * Interactive 3D Touch-Tiltable Holographic Foil Trading Card Preview View.
     */
    public static final class HolographicTradingCardView extends View {
        private AthleteCardStats stats;
        private Bitmap customPhoto;
        private boolean backSide = false;
        private float tiltX = 0.18f; // -1 .. +1
        private float tiltY = -0.12f;

        public HolographicTradingCardView(Context context) {
            super(context);
        }

        public void bindCard(AthleteCardStats stats, Bitmap photo) {
            this.stats = stats;
            this.customPhoto = photo;
            invalidate();
        }

        public boolean isBackSide() {
            return backSide;
        }

        public void flipCardAnimated() {
            animate()
                    .scaleX(0.06f)
                    .setDuration(130L)
                    .withEndAction(new Runnable() {
                        @Override
                        public void run() {
                            backSide = !backSide;
                            invalidate();
                            animate().scaleX(1f).setDuration(150L).start();
                        }
                    })
                    .start();
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            if (getWidth() <= 0 || getHeight() <= 0) return super.onTouchEvent(event);
            int action = event.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_MOVE) {
                ViewParent p = getParent();
                if (p != null) p.requestDisallowInterceptTouchEvent(true);
                tiltX = Math.max(-1f, Math.min(1f, ((event.getX() / getWidth()) - 0.5f) * 2f));
                tiltY = Math.max(-1f, Math.min(1f, ((event.getY() / getHeight()) - 0.5f) * 2f));
                setRotationY(tiltX * 9f);
                setRotationX(-tiltY * 7f);
                invalidate();
                return true;
            } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                animate().rotationX(0f).rotationY(0f).setDuration(220L).start();
                return true;
            }
            return super.onTouchEvent(event);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            if (stats == null || getWidth() <= 10 || getHeight() <= 10) return;
            drawCollectorFoilCardToCanvas(
                    canvas, getWidth(), getHeight(), stats, customPhoto, backSide, tiltX, tiltY);
        }
    }

    public static File exportAndShareTradingCardPng(
            Context context, AthleteCardStats stats, Bitmap customPhoto, boolean exportBack)
            throws Exception {
        int w = 1080;
        int h = 1520;
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        drawCollectorFoilCardToCanvas(c, w, h, stats, customPhoto, exportBack, 0.24f, -0.18f);

        File dir = new File(context.getCacheDir(), "shares");
        if (!dir.exists()) dir.mkdirs();
        String safeName = sanitizePhotoKey(stats.playerName);
        File outFile = new File(dir, "SidelineChrome-Card-" + safeName + ".png");
        try (FileOutputStream fos = new FileOutputStream(outFile)) {
            bmp.compress(Bitmap.CompressFormat.PNG, 98, fos);
        }
        bmp.recycle();

        Uri uri = ApkFileProvider.getUriForSharedPng(context, outFile);
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("image/png");
        send.putExtra(Intent.EXTRA_STREAM, uri);
        send.putExtra(
                Intent.EXTRA_TEXT,
                "🏈 " + stats.playerName + " #" + stats.jersey + " (" + stats.teamName
                        + ") — Official Sideline Family Collector Foil Card!");
        send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        context.startActivity(Intent.createChooser(send, "Share Collector Foil Trading Card"));
        return outFile;
    }

    public static void drawCollectorFoilCardToCanvas(
            Canvas c,
            int w,
            int h,
            AthleteCardStats st,
            Bitmap photo,
            boolean isBack,
            float tiltX,
            float tiltY) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        float scale = w / 1080f;
        int teamCol = 0xFF000000 | (st.teamColor & 0x00FFFFFF);
        int teamLight = UiTheme.blendColors(teamCol, Color.WHITE, 0.34f);
        int teamDark = UiTheme.blendColors(teamCol, 0xFF060A10, 0.58f);

        // 1. Outer Metallic Chrome Foil Border with Holographic Prism Gradient
        float shift = (tiltX + 1f) * 0.22f;
        p.setShader(new LinearGradient(
                w * shift, 0f, w * (0.75f + shift), h,
                new int[] {
                    0xFFE2E8F0,
                    0xFFFCC934,
                    0xFF56D4FF,
                    0xFFE879F9,
                    0xFF5CE085,
                    0xFFF8FAFC
                },
                new float[] {0f, 0.20f, 0.42f, 0.62f, 0.82f, 1f},
                Shader.TileMode.CLAMP));
        RectF outer = new RectF(6f * scale, 6f * scale, w - 6f * scale, h - 6f * scale);
        c.drawRoundRect(outer, 58f * scale, 58f * scale, p);
        p.setShader(null);

        // 2. Inner Dark Obsidian Card Body
        float framePad = 34f * scale;
        RectF inner = new RectF(framePad, framePad, w - framePad, h - framePad);
        p.setShader(new LinearGradient(
                0f, framePad, 0f, h - framePad,
                new int[] {teamDark, 0xFF0B121B, 0xFF090E15},
                new float[] {0f, 0.52f, 1f},
                Shader.TileMode.CLAMP));
        c.drawRoundRect(inner, 44f * scale, 44f * scale, p);
        p.setShader(null);

        if (!isBack) {
            drawCardFront(c, w, h, scale, inner, st, photo, teamCol, teamLight, tiltX, tiltY);
        } else {
            drawCardBack(c, w, h, scale, inner, st, teamCol, teamLight);
        }

        // 3. Holographic Diagonal Foil Light Sweep Overlay across entire card
        float beamCenter = w * (0.5f + tiltX * 0.42f);
        Paint holo = new Paint(Paint.ANTI_ALIAS_FLAG);
        holo.setShader(new LinearGradient(
                beamCenter - 260f * scale,
                h * (0.2f + tiltY * 0.15f),
                beamCenter + 260f * scale,
                h * (0.8f + tiltY * 0.15f),
                new int[] {
                    0x00FFFFFF,
                    0x1E56D4FF,
                    0x2EFCC934,
                    0x22E879F9,
                    0x00FFFFFF
                },
                new float[] {0f, 0.34f, 0.5f, 0.66f, 1f},
                Shader.TileMode.CLAMP));
        c.drawRoundRect(outer, 58f * scale, 58f * scale, holo);
    }

    private static void drawCardFront(
            Canvas c,
            int w,
            int h,
            float s,
            RectF inner,
            AthleteCardStats st,
            Bitmap photo,
            int teamCol,
            int teamLight,
            float tiltX,
            float tiltY) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        // Top Series Header Bar
        p.setTypeface(SANS_BOLD);
        p.setTextSize(25f * s);
        p.setLetterSpacing(0.14f);
        p.setColor(0xFFFCC934);
        p.setTextAlign(Paint.Align.CENTER);
        c.drawText("SIDELINE CHROME • COLLECTOR EDITION", w * 0.5f, 92f * s, p);
        p.setLetterSpacing(0f);

        // Portrait Window
        RectF artBox = new RectF(74f * s, 120f * s, w - 74f * s, h - 410f * s);
        p.setShader(new LinearGradient(
                artBox.left, artBox.top, artBox.right, artBox.bottom,
                new int[] {
                    UiTheme.blendColors(teamCol, 0xFF0A131E, 0.35f),
                    0xFF101C28,
                    UiTheme.blendColors(teamCol, 0xFF05080D, 0.65f)
                },
                new float[] {0f, 0.55f, 1f},
                Shader.TileMode.CLAMP));
        c.drawRoundRect(artBox, 34f * s, 34f * s, p);
        p.setShader(null);

        // Stadium floodlight rays inside portrait window
        int save = c.save();
        Path clip = new Path();
        clip.addRoundRect(artBox, 34f * s, 34f * s, Path.Direction.CW);
        c.clipPath(clip);

        Paint ray = new Paint(Paint.ANTI_ALIAS_FLAG);
        ray.setColor(UiTheme.withAlpha(teamLight, 40));
        for (int i = -2; i <= 2; i++) {
            Path beam = new Path();
            float bx = artBox.centerX() + i * 190f * s + tiltX * 40f * s;
            beam.moveTo(bx - 35f * s, artBox.top);
            beam.lineTo(bx + 35f * s, artBox.top);
            beam.lineTo(artBox.centerX() + i * 95f * s, artBox.bottom);
            beam.lineTo(artBox.centerX() + i * 45f * s, artBox.bottom);
            beam.close();
            c.drawPath(beam, ray);
        }

        if (photo != null && !photo.isRecycled()) {
            float sc = Math.max(
                    artBox.width() / photo.getWidth(),
                    artBox.height() / photo.getHeight());
            float dw = photo.getWidth() * sc;
            float dh = photo.getHeight() * sc;
            float dx = artBox.centerX() - dw * 0.5f;
            float dy = artBox.centerY() - dh * 0.5f;
            c.drawBitmap(
                    photo,
                    null,
                    new RectF(dx, dy, dx + dw, dy + dh),
                    new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG));
        } else {
            // Illustrated Varsity Football Player Silhouette in Team Jersey + #Number
            drawVarsityJerseyIllustration(c, artBox, s, teamCol, teamLight, st.jersey);
        }
        c.restoreToCount(save);

        // Metallic Gold Rim around Portrait Window
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(4.5f * s);
        p.setColor(0xCCFCD34D);
        c.drawRoundRect(artBox, 34f * s, 34f * s, p);
        p.setStyle(Paint.Style.FILL);

        // Top-left Beveled Team Shield Crest
        ProStudioUi.drawShieldCrestDirect(
                c, 92f * s, 140f * s, 138f * s, st.teamName, teamCol, st.teamLogoUrl, true);

        // Top-right Die-Cut Jersey Number Medallion
        RectF numBadge = new RectF(w - 238f * s, 142f * s, w - 94f * s, 256f * s);
        p.setColor(0xE60B1118);
        c.drawRoundRect(numBadge, 26f * s, 26f * s, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(3.5f * s);
        p.setColor(0xFFFCC934);
        c.drawRoundRect(numBadge, 26f * s, 26f * s, p);
        p.setStyle(Paint.Style.FILL);

        p.setTypeface(COND_BOLD);
        p.setFontFeatureSettings("tnum");
        p.setTextAlign(Paint.Align.CENTER);
        p.setTextSize(62f * s);
        p.setColor(Color.WHITE);
        c.drawText("#" + st.jersey, numBadge.centerX(), numBadge.centerY() + 22f * s, p);

        // Archetype Ribbon Pill
        float archY = artBox.bottom - 30f * s;
        RectF archPill = new RectF(w * 0.5f - 245f * s, archY - 30f * s, w * 0.5f + 245f * s, archY + 30f * s);
        p.setColor(0xF2121B26);
        c.drawRoundRect(archPill, 999f, 999f, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(3f * s);
        p.setColor(0xFFFCC934);
        c.drawRoundRect(archPill, 999f, 999f, p);
        p.setStyle(Paint.Style.FILL);

        p.setTypeface(SANS_BOLD);
        p.setTextSize(24f * s);
        p.setColor(0xFFFCC934);
        c.drawText("★  " + st.archetype + "  ★", w * 0.5f, archY + 9f * s, p);

        // Diagonal Team-Color Foil Nameplate
        float plateTop = artBox.bottom + 50f * s;
        RectF plate = new RectF(74f * s, plateTop, w - 74f * s, plateTop + 150f * s);
        p.setShader(new LinearGradient(
                plate.left, plate.top, plate.right, plate.bottom,
                new int[] {teamCol, UiTheme.blendColors(teamCol, 0xFF0A1018, 0.45f)},
                null,
                Shader.TileMode.CLAMP));
        c.drawRoundRect(plate, 28f * s, 28f * s, p);
        p.setShader(null);

        p.setTypeface(COND_BOLD);
        p.setTextAlign(Paint.Align.LEFT);
        p.setTextSize(64f * s);
        p.setColor(Color.WHITE);
        String dispName = st.playerName.toUpperCase(Locale.US);
        if (dispName.length() > 18) dispName = dispName.substring(0, 18);
        c.drawText(dispName, plate.left + 32f * s, plate.top + 76f * s, p);

        p.setTypeface(SANS_BOLD);
        p.setTextSize(27f * s);
        p.setColor(0xFFE2ECF5);
        String subLine = st.position + "  •  " + st.teamName.toUpperCase(Locale.US)
                + "  •  " + st.divisionLabel.toUpperCase(Locale.US);
        if (subLine.length() > 40) subLine = subLine.substring(0, 40);
        c.drawText(subLine, plate.left + 32f * s, plate.top + 122f * s, p);

        // Bottom 3 Quick-Stat Foil Mini Tiles
        float statTop = plate.bottom + 26f * s;
        float tileW = (plate.width() - 32f * s) / 3f;
        String[] statLabels = {"TOUCHDOWNS", "TOTAL PTS", "SNAPS / PLAYS"};
        String[] statVals = {
            String.valueOf(st.touchdowns),
            String.valueOf(st.totalPoints),
            String.valueOf(st.snapsPlayed)
        };
        for (int i = 0; i < 3; i++) {
            float tl = plate.left + i * (tileW + 16f * s);
            RectF tr = new RectF(tl, statTop, tl + tileW, statTop + 122f * s);
            p.setColor(0xD8111B26);
            c.drawRoundRect(tr, 22f * s, 22f * s, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(2f * s);
            p.setColor(0x44FFFFFF);
            c.drawRoundRect(tr, 22f * s, 22f * s, p);
            p.setStyle(Paint.Style.FILL);

            p.setTypeface(COND_BOLD);
            p.setFontFeatureSettings("tnum");
            p.setTextAlign(Paint.Align.CENTER);
            p.setTextSize(50f * s);
            p.setColor(0xFFFCC934);
            c.drawText(statVals[i], tr.centerX(), tr.top + 64f * s, p);

            p.setTypeface(SANS_BOLD);
            p.setTextSize(19f * s);
            p.setColor(0xFFB8C7D6);
            c.drawText(statLabels[i], tr.centerX(), tr.top + 100f * s, p);
        }
    }

    private static void drawVarsityJerseyIllustration(
            Canvas c, RectF box, float s, int teamCol, int teamLight, String jerseyNum) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        float cx = box.centerX();
        float baseB = box.bottom;

        // Helmet & Facemask Silhouette
        float headCy = box.top + box.height() * 0.30f;
        float headR = 118f * s;
        p.setShader(new LinearGradient(
                cx - headR, headCy - headR, cx + headR, headCy + headR,
                new int[] {teamLight, teamCol, 0xFF0A1018},
                new float[] {0f, 0.55f, 1f},
                Shader.TileMode.CLAMP));
        c.drawCircle(cx, headCy, headR, p);
        p.setShader(null);

        // Helmet center stripe & visor
        p.setColor(0xFFFCC934);
        c.drawRoundRect(
                new RectF(cx - 14f * s, headCy - headR, cx + 14f * s, headCy - 18f * s),
                10f * s, 10f * s, p);
        p.setColor(0xDD0B1118);
        c.drawRoundRect(
                new RectF(cx - 76f * s, headCy - 14f * s, cx + 76f * s, headCy + 52f * s),
                24f * s, 24f * s, p);
        // Facemask bars
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(6f * s);
        p.setColor(0xFFD8E2EC);
        c.drawLine(cx - 68f * s, headCy + 18f * s, cx + 68f * s, headCy + 18f * s, p);
        c.drawLine(cx - 60f * s, headCy + 38f * s, cx + 60f * s, headCy + 38f * s, p);
        p.setStyle(Paint.Style.FILL);

        // Broad Shoulder Pads & Varsity Jersey Torso
        Path jersey = new Path();
        float shTop = headCy + headR * 0.78f;
        jersey.moveTo(cx - 275f * s, shTop + 70f * s);
        jersey.quadTo(cx - 250f * s, shTop - 10f * s, cx - 95f * s, shTop);
        jersey.lineTo(cx, shTop + 36f * s);
        jersey.lineTo(cx + 95f * s, shTop);
        jersey.quadTo(cx + 250f * s, shTop - 10f * s, cx + 275f * s, shTop + 70f * s);
        jersey.lineTo(cx + 310f * s, baseB);
        jersey.lineTo(cx - 310f * s, baseB);
        jersey.close();

        p.setShader(new LinearGradient(
                cx, shTop, cx, baseB,
                new int[] {teamLight, teamCol, UiTheme.blendColors(teamCol, Color.BLACK, 0.45f)},
                new float[] {0f, 0.45f, 1f},
                Shader.TileMode.CLAMP));
        c.drawPath(jersey, p);
        p.setShader(null);

        // Sleeve stripes
        p.setColor(0xE6FFFFFF);
        c.drawRect(cx - 275f * s, shTop + 115f * s, cx - 185f * s, shTop + 138f * s, p);
        c.drawRect(cx + 185f * s, shTop + 115f * s, cx + 275f * s, shTop + 138f * s, p);

        // Big Varsity Chest Jersey Number
        p.setTypeface(COND_BOLD);
        p.setFontFeatureSettings("tnum");
        p.setTextAlign(Paint.Align.CENTER);
        p.setTextSize(230f * s);
        p.setColor(Color.WHITE);
        p.setShadowLayer(16f * s, 0f, 8f * s, 0x99000000);
        c.drawText(jerseyNum, cx, shTop + 305f * s, p);
        p.clearShadowLayer();
    }

    private static void drawCardBack(
            Canvas c,
            int w,
            int h,
            float s,
            RectF inner,
            AthleteCardStats st,
            int teamCol,
            int teamLight) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        // Header Banner
        RectF hdr = new RectF(74f * s, 86f * s, w - 74f * s, 276f * s);
        p.setColor(teamCol);
        c.drawRoundRect(hdr, 30f * s, 30f * s, p);

        ProStudioUi.drawShieldCrestDirect(
                c, hdr.left + 24f * s, hdr.top + 24f * s, 142f * s, st.teamName, teamCol, st.teamLogoUrl, true);

        p.setTypeface(COND_BOLD);
        p.setTextAlign(Paint.Align.LEFT);
        p.setTextSize(58f * s);
        p.setColor(Color.WHITE);
        c.drawText(
                ("#" + st.jersey + " " + st.playerName).toUpperCase(Locale.US),
                hdr.left + 190f * s,
                hdr.top + 88f * s,
                p);

        p.setTypeface(SANS_BOLD);
        p.setTextSize(26f * s);
        p.setColor(0xFFFCC934);
        c.drawText(
                st.position + " • " + st.teamName.toUpperCase(Locale.US) + " • SCOUTING DOSSIER",
                hdr.left + 190f * s,
                hdr.top + 142f * s,
                p);

        // Official Stat Box Matrix (2x2)
        String[] titles = {"TOUCHDOWNS", "TOTAL POINTS", "SNAPS PLAYED", "6-PLAY MPR BADGE"};
        String[] values = {
            String.valueOf(st.touchdowns),
            String.valueOf(st.totalPoints),
            String.valueOf(st.snapsPlayed),
            st.snapsPlayed >= 6 ? "✓ CLEARED" : (st.snapsPlayed + " / 6")
        };

        float gridTop = 326f * s;
        float colW = (hdr.width() - 28f * s) * 0.5f;
        float rowH = 195f * s;
        for (int idx = 0; idx < 4; idx++) {
            int col = idx % 2;
            int row = idx / 2;
            float l = hdr.left + col * (colW + 28f * s);
            float t = gridTop + row * (rowH + 24f * s);
            RectF cell = new RectF(l, t, l + colW, t + rowH);
            p.setColor(0xE0121C27);
            c.drawRoundRect(cell, 28f * s, 28f * s, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(2.5f * s);
            p.setColor(0x44FCC934);
            c.drawRoundRect(cell, 28f * s, 28f * s, p);
            p.setStyle(Paint.Style.FILL);

            p.setTypeface(COND_BOLD);
            p.setFontFeatureSettings("tnum");
            p.setTextAlign(Paint.Align.CENTER);
            p.setTextSize(idx == 3 ? 52f * s : 72f * s);
            p.setColor(idx == 3 && st.snapsPlayed >= 6 ? 0xFF5CE085 : Color.WHITE);
            c.drawText(values[idx], cell.centerX(), cell.top + 104f * s, p);

            p.setTypeface(SANS_BOLD);
            p.setTextSize(23f * s);
            p.setColor(teamLight);
            c.drawText(titles[idx], cell.centerX(), cell.top + 156f * s, p);
        }

        // Scouting Report Box
        RectF bio = new RectF(hdr.left, 790f * s, hdr.right, h - 190f * s);
        p.setColor(0xDF101822);
        c.drawRoundRect(bio, 30f * s, 30f * s, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2.5f * s);
        p.setColor(0x38FFFFFF);
        c.drawRoundRect(bio, 30f * s, 30f * s, p);
        p.setStyle(Paint.Style.FILL);

        p.setTypeface(SANS_BOLD);
        p.setTextAlign(Paint.Align.LEFT);
        p.setTextSize(28f * s);
        p.setColor(0xFFFCC934);
        c.drawText("SIDELINE SCOUTING REPORT  •  " + st.archetype, bio.left + 34f * s, bio.top + 62f * s, p);

        p.setTypeface(SANS_REG);
        p.setTextSize(32f * s);
        p.setColor(0xFFE5EDF5);
        drawWrappedText(c, st.scoutingNote, bio.left + 34f * s, bio.top + 125f * s, bio.width() - 68f * s, 46f * s, p);

        p.setTypeface(SANS_BOLD);
        p.setTextSize(24f * s);
        p.setColor(0xFF9DB0C2);
        c.drawText("DIVISION: " + st.divisionLabel.toUpperCase(Locale.US), bio.left + 34f * s, bio.bottom - 92f * s, p);
        c.drawText("BIG PLAY HIGHLIGHTS LOGGED: " + st.highlightPlays, bio.left + 34f * s, bio.bottom - 48f * s, p);

        // Collector First-Print Serial Footer
        p.setTextAlign(Paint.Align.CENTER);
        p.setTextSize(23f * s);
        p.setColor(0xFFFCC934);
        c.drawText("SIDELINE FAMILY OFFICIAL CHROME  •  SERIAL #01/01 FAMILY FIRST-PRINT", w * 0.5f, h - 92f * s, p);
    }

    private static void drawWrappedText(
            Canvas c, String text, float x, float startY, float maxWidth, float lineHeight, Paint p) {
        if (text == null || text.isEmpty()) return;
        String[] words = text.split("\\s+");
        StringBuilder line = new StringBuilder();
        float y = startY;
        for (String word : words) {
            String test = line.length() == 0 ? word : (line + " " + word);
            if (p.measureText(test) > maxWidth && line.length() > 0) {
                c.drawText(line.toString(), x, y, p);
                line.setLength(0);
                line.append(word);
                y += lineHeight;
            } else {
                line.setLength(0);
                line.append(test);
            }
        }
        if (line.length() > 0) {
            c.drawText(line.toString(), x, y, p);
        }
    }
}
