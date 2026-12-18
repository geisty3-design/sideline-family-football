package com.sidelinefamily.football;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import java.io.File;
import java.io.FileOutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Pillars 4 & 5 (v3.5.0):
 * - Saturday Multi-Field Jamboree & BAYFL Playoff Bracket / Tiebreaker Engine (4, 6-Team BAYFL
 *   with Top-2 Byes, & 8-Team brackets, head-to-head + Points Allowed tiebreakers, 1-tap load to
 *   Scoreboard, automatic winner advancement on FINAL, and 1400x960 Bracket PNG export).
 * - Postgame "The Sideline Gazette" Hometown Sports-Page Story Generator + 1080x1380 Newspaper
 *   Front-Page PNG + 1400x1000 Gold-Bordered Printable Youth Player Award Certificates.
 */
public final class PlayoffGazetteAndAwards {

    private static final String PREFS_BRACKET = "sideline_playoff_bracket_v1";
    private static final String KEY_BRACKET_JSON = "bracket_json";
    private static final String KEY_ACTIVE_MATCH_ID = "active_match_id";

    public static final String[][] YOUTH_AWARD_PRESETS = {
        {"🏆 Game Ball Offensive MVP", "Dominant offensive execution, leadership & clutch scoring"},
        {"🛡 Lockdown Flag Puller / Defensive MVP", "Relentless pursuit, open-field stops & defensive grit"},
        {"⚡ Ironman Award (6+ Plays & Grit)", "Every-down toughness, nonstop effort & sideline heart"},
        {"🎯 Clutch Playmaker of the Week", "Game-changing momentum plays when the team needed it most"},
        {"🤝 Sportsmanship & Team Captain", "First to help teammates up and set the standard on the field"},
        {"🚀 Trench Warrior / Hustle Award", "Unselfish blocking, pursuit & 100% effort snap after snap"}
    };

    private PlayoffGazetteAndAwards() {}

    // =========================================================================
    // PILLAR 4: BAYFL PLAYOFF BRACKET, JAMBOREE & TIEBREAKER ENGINE
    // =========================================================================
    public static final class SeedTeam {
        public int seed;
        public String name;
        public String colorHex;
        public int wins;
        public int losses;
        public int ties;
        public int pf;
        public int pa;

        public SeedTeam(int seed, String name, String colorHex) {
            this.seed = seed;
            this.name = name;
            this.colorHex = colorHex;
        }

        public int bayflPoints() {
            return wins * 2 + ties;
        }
    }

    public static final class BracketMatch {
        public String id;
        public String roundLabel;
        public String fieldSlot;
        public String awayName;
        public String awayColor;
        public int awayScore = -1;
        public String homeName;
        public String homeColor;
        public int homeScore = -1;
        public String status = "scheduled"; // scheduled | live | final
        public String nextMatchId = "";
        public String nextSlot = ""; // away | home

        public JSONObject toJson() {
            JSONObject o = new JSONObject();
            try {
                o.put("id", id);
                o.put("roundLabel", roundLabel);
                o.put("fieldSlot", fieldSlot);
                o.put("awayName", awayName);
                o.put("awayColor", awayColor);
                o.put("awayScore", awayScore);
                o.put("homeName", homeName);
                o.put("homeColor", homeColor);
                o.put("homeScore", homeScore);
                o.put("status", status);
                o.put("nextMatchId", nextMatchId);
                o.put("nextSlot", nextSlot);
            } catch (Exception ignored) {
            }
            return o;
        }

        public static BracketMatch fromJson(JSONObject o) {
            BracketMatch m = new BracketMatch();
            m.id = o.optString("id", "M1");
            m.roundLabel = o.optString("roundLabel", "Playoffs");
            m.fieldSlot = o.optString("fieldSlot", "Field 1");
            m.awayName = o.optString("awayName", "TBD");
            m.awayColor = o.optString("awayColor", "#C44D21");
            m.awayScore = o.optInt("awayScore", -1);
            m.homeName = o.optString("homeName", "TBD");
            m.homeColor = o.optString("homeColor", "#1B5E3A");
            m.homeScore = o.optInt("homeScore", -1);
            m.status = o.optString("status", "scheduled");
            m.nextMatchId = o.optString("nextMatchId", "");
            m.nextSlot = o.optString("nextSlot", "");
            return m;
        }
    }

    public static final class BracketState {
        public String title = "2026 BAYFL Championship Playoff Bracket";
        public String format = "bayfl_6"; // bracket_4 | bayfl_6 | bracket_8 | jamboree_6
        public List<BracketMatch> matches = new ArrayList<>();

        public JSONObject toJson() {
            JSONObject o = new JSONObject();
            try {
                o.put("title", title);
                o.put("format", format);
                JSONArray arr = new JSONArray();
                for (BracketMatch m : matches) arr.put(m.toJson());
                o.put("matches", arr);
            } catch (Exception ignored) {
            }
            return o;
        }

        public static BracketState fromJson(String raw) {
            try {
                JSONObject o = new JSONObject(raw);
                BracketState b = new BracketState();
                b.title = o.optString("title", "Playoff Bracket");
                b.format = o.optString("format", "bayfl_6");
                JSONArray arr = o.optJSONArray("matches");
                if (arr != null) {
                    for (int i = 0; i < arr.length(); i++) {
                        JSONObject item = arr.optJSONObject(i);
                        if (item != null) b.matches.add(BracketMatch.fromJson(item));
                    }
                }
                if (!b.matches.isEmpty()) return b;
            } catch (Exception ignored) {
            }
            return null;
        }
    }

    /**
     * Ranks teams using Official BAYFL Tiebreakers:
     * 1) BAYFL Points (Win = 2, Tie = 1, Loss = 0)
     * 2) Direct Head-to-Head winner (when two teams are tied on points)
     * 3) Fewest Points Allowed (PA — defensive tiebreaker)
     * 4) Net Point Differential (PF - PA)
     */
    public static List<SeedTeam> computeBayflSeededTeams(
            Context ctx, List<SidelineDatabaseHelper.SavedGameSummary> savedRows, int countNeeded) {
        Map<String, SeedTeam> map = new HashMap<>();
        final Map<String, Integer> h2hNet = new HashMap<>(); // "TeamA::TeamB" -> net wins for A

        if (savedRows != null) {
            for (SidelineDatabaseHelper.SavedGameSummary row : savedRows) {
                GameState g = GameState.fromJsonString(row.stateJson);
                if (g == null) continue;
                SeedTeam aw = getOrCreateSeed(map, g.awayName, g.awayColorHex);
                SeedTeam hm = getOrCreateSeed(map, g.homeName, g.homeColorHex);
                aw.pf += g.awayScore;
                aw.pa += g.homeScore;
                hm.pf += g.homeScore;
                hm.pa += g.awayScore;
                String k1 = aw.name + "::" + hm.name;
                String k2 = hm.name + "::" + aw.name;
                if (g.awayScore > g.homeScore) {
                    aw.wins++;
                    hm.losses++;
                    h2hNet.put(k1, (h2hNet.containsKey(k1) ? h2hNet.get(k1) : 0) + 1);
                    h2hNet.put(k2, (h2hNet.containsKey(k2) ? h2hNet.get(k2) : 0) - 1);
                } else if (g.homeScore > g.awayScore) {
                    hm.wins++;
                    aw.losses++;
                    h2hNet.put(k2, (h2hNet.containsKey(k2) ? h2hNet.get(k2) : 0) + 1);
                    h2hNet.put(k1, (h2hNet.containsKey(k1) ? h2hNet.get(k1) : 0) - 1);
                } else {
                    aw.ties++;
                    hm.ties++;
                }
            }
        }

        List<SeedTeam> list = new ArrayList<>(map.values());
        Collections.sort(list, new Comparator<SeedTeam>() {
            @Override
            public int compare(SeedTeam a, SeedTeam b) {
                int ptsDiff = b.bayflPoints() - a.bayflPoints();
                if (ptsDiff != 0) return ptsDiff;
                Integer h2h = h2hNet.get(a.name + "::" + b.name);
                if (h2h != null && h2h != 0) {
                    return h2h > 0 ? -1 : 1;
                }
                if (a.pa != b.pa) return a.pa - b.pa; // Fewest Points Allowed wins tiebreaker!
                return (b.pf - b.pa) - (a.pf - a.pa);
            }
        });

        // Pad remaining seeds from Official BAYFL Member Organizations
        List<BayflLeagueManager.BayflClub> clubs = BayflLeagueManager.loadClubs(ctx);
        for (BayflLeagueManager.BayflClub c : clubs) {
            if (!c.active) continue;
            if (list.size() >= countNeeded) break;
            String fullName = c.displayName();
            boolean exists = false;
            for (SeedTeam st : list) {
                if (st.name.equalsIgnoreCase(fullName)) {
                    exists = true;
                    break;
                }
            }
            if (!exists) {
                list.add(new SeedTeam(list.size() + 1, fullName, c.primaryHex));
            }
        }

        String[] fallbackNames = {
            "Fleetwood Tigers", "Hamburg Hawks", "Oley Valley Lynx", "Schuylkill Valley Panthers",
            "Blue Mountain Eagles", "Conrad Weiser Scouts", "Kutztown Cougars", "Twin Valley Raiders"
        };
        String[] fallbackColors = {
            "#C8102E", "#8B1E24", "#1D4ED8", "#0F172A", "#1E3A8A", "#1D428A", "#7F1D1D", "#15803D"
        };
        int fIdx = 0;
        while (list.size() < countNeeded) {
            list.add(new SeedTeam(
                    list.size() + 1,
                    fallbackNames[fIdx % fallbackNames.length],
                    fallbackColors[fIdx % fallbackColors.length]));
            fIdx++;
        }

        for (int i = 0; i < list.size(); i++) {
            list.get(i).seed = i + 1;
        }
        return list;
    }

    private static SeedTeam getOrCreateSeed(Map<String, SeedTeam> map, String name, String hex) {
        String clean = (name == null || name.trim().isEmpty()) ? "Team" : name.trim();
        SeedTeam existing = map.get(clean);
        if (existing == null) {
            existing = new SeedTeam(
                    0, clean, (hex != null && hex.startsWith("#")) ? hex : "#1B5E3A");
            map.put(clean, existing);
        }
        return existing;
    }

    public static BracketState generateBracket(
            Context ctx, String format, List<SidelineDatabaseHelper.SavedGameSummary> savedRows) {
        BracketState b = new BracketState();
        b.format = format;
        String yr = BayflLeagueManager.getSeasonYear(ctx);

        if ("bracket_4".equals(format)) {
            List<SeedTeam> s = computeBayflSeededTeams(ctx, savedRows, 4);
            b.title = yr + " 4-Team Championship Playoff Bracket";
            b.matches.add(makeMatch("SF1", "Semifinal 1", "Field 1 • 10:00 AM", s.get(3), s.get(0), "CHAMP", "home"));
            b.matches.add(makeMatch("SF2", "Semifinal 2", "Field 2 • 10:00 AM", s.get(2), s.get(1), "CHAMP", "away"));
            b.matches.add(makePlaceholder("CHAMP", "🏆 Championship Final", "Main Stadium • 1:00 PM", "Winner SF2", "Winner SF1"));
        } else if ("bracket_8".equals(format)) {
            List<SeedTeam> s = computeBayflSeededTeams(ctx, savedRows, 8);
            b.title = yr + " 8-Team Tournament Bracket";
            b.matches.add(makeMatch("QF1", "Quarterfinal 1", "Field 1 • 9:00 AM", s.get(7), s.get(0), "SF1", "home"));
            b.matches.add(makeMatch("QF2", "Quarterfinal 2", "Field 2 • 9:00 AM", s.get(4), s.get(3), "SF1", "away"));
            b.matches.add(makeMatch("QF3", "Quarterfinal 3", "Field 1 • 10:30 AM", s.get(5), s.get(2), "SF2", "away"));
            b.matches.add(makeMatch("QF4", "Quarterfinal 4", "Field 2 • 10:30 AM", s.get(6), s.get(1), "SF2", "home"));
            b.matches.add(makePlaceholder("SF1", "Semifinal 1", "Field 1 • 12:30 PM", "Winner QF2", "Winner QF1", "CHAMP", "home"));
            b.matches.add(makePlaceholder("SF2", "Semifinal 2", "Field 2 • 12:30 PM", "Winner QF3", "Winner QF4", "CHAMP", "away"));
            b.matches.add(makePlaceholder("CHAMP", "🏆 Championship Final", "Main Stadium • 2:30 PM", "Winner SF2", "Winner SF1"));
        } else if ("jamboree_6".equals(format)) {
            List<SeedTeam> s = computeBayflSeededTeams(ctx, savedRows, 6);
            b.title = yr + " Saturday Multi-Field Flag Jamboree";
            b.matches.add(makeMatch("J1", "Wave 1", "Field 1 • 9:00 AM", s.get(1), s.get(0), "", ""));
            b.matches.add(makeMatch("J2", "Wave 1", "Field 2 • 9:00 AM", s.get(3), s.get(2), "", ""));
            b.matches.add(makeMatch("J3", "Wave 1", "Field 3 • 9:00 AM", s.get(5), s.get(4), "", ""));
            b.matches.add(makeMatch("J4", "Wave 2", "Field 1 • 10:15 AM", s.get(2), s.get(0), "", ""));
            b.matches.add(makeMatch("J5", "Wave 2", "Field 2 • 10:15 AM", s.get(4), s.get(1), "", ""));
            b.matches.add(makeMatch("J6", "Wave 2", "Field 3 • 10:15 AM", s.get(5), s.get(3), "", ""));
        } else {
            // Default: Official 6-Team BAYFL Playoff Bracket (#1 & #2 Seeds get 1st-Round Byes!)
            List<SeedTeam> s = computeBayflSeededTeams(ctx, savedRows, 6);
            b.format = "bayfl_6";
            b.title = yr + " BAYFL 6-Team Playoff Bracket (Top 2 Byes)";
            b.matches.add(makeMatch("QF1", "Quarterfinal A (#3 vs #6)", "Field 2 • Sat 10:00 AM", s.get(5), s.get(2), "SF2", "away"));
            b.matches.add(makeMatch("QF2", "Quarterfinal B (#4 vs #5)", "Field 1 • Sat 10:00 AM", s.get(4), s.get(3), "SF1", "away"));

            BracketMatch sf1 = makePlaceholder("SF1", "Semifinal 1 (#1 Bye Host)", "Field 1 • Sun 1:00 PM", "Winner #4/#5", "#" + s.get(0).seed + " " + s.get(0).name, "CHAMP", "home");
            sf1.homeColor = s.get(0).colorHex;
            b.matches.add(sf1);

            BracketMatch sf2 = makePlaceholder("SF2", "Semifinal 2 (#2 Bye Host)", "Field 2 • Sun 1:00 PM", "Winner #3/#6", "#" + s.get(1).seed + " " + s.get(1).name, "CHAMP", "away");
            sf2.homeColor = s.get(1).colorHex;
            b.matches.add(sf2);

            b.matches.add(makePlaceholder("CHAMP", "🏆 BAYFL Championship Final", "Main Stadium • Sun 3:30 PM", "Winner SF2", "Winner SF1"));
        }

        saveBracket(ctx, b);
        return b;
    }

    private static BracketMatch makeMatch(
            String id, String round, String slot, SeedTeam away, SeedTeam home, String nextId, String nextSlot) {
        BracketMatch m = new BracketMatch();
        m.id = id;
        m.roundLabel = round;
        m.fieldSlot = slot;
        m.awayName = "#" + away.seed + " " + away.name;
        m.awayColor = away.colorHex;
        m.homeName = "#" + home.seed + " " + home.name;
        m.homeColor = home.colorHex;
        m.nextMatchId = nextId;
        m.nextSlot = nextSlot;
        return m;
    }

    private static BracketMatch makePlaceholder(
            String id, String round, String slot, String away, String home) {
        return makePlaceholder(id, round, slot, away, home, "", "");
    }

    private static BracketMatch makePlaceholder(
            String id, String round, String slot, String away, String home, String nextId, String nextSlot) {
        BracketMatch m = new BracketMatch();
        m.id = id;
        m.roundLabel = round;
        m.fieldSlot = slot;
        m.awayName = away;
        m.awayColor = "#475569";
        m.homeName = home;
        m.homeColor = "#334155";
        m.nextMatchId = nextId;
        m.nextSlot = nextSlot;
        return m;
    }

    public static BracketState loadOrCreateBracket(
            Context ctx, List<SidelineDatabaseHelper.SavedGameSummary> savedRows) {
        SharedPreferences sp = ctx.getSharedPreferences(PREFS_BRACKET, Context.MODE_PRIVATE);
        String raw = sp.getString(KEY_BRACKET_JSON, "");
        if (raw != null && !raw.isEmpty()) {
            BracketState loaded = BracketState.fromJson(raw);
            if (loaded != null) return loaded;
        }
        return generateBracket(ctx, "bayfl_6", savedRows);
    }

    public static void saveBracket(Context ctx, BracketState b) {
        if (ctx == null || b == null) return;
        ctx.getSharedPreferences(PREFS_BRACKET, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_BRACKET_JSON, b.toJson().toString())
                .apply();
    }

    public static void setActiveBracketMatchId(Context ctx, String matchId) {
        ctx.getSharedPreferences(PREFS_BRACKET, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_ACTIVE_MATCH_ID, matchId == null ? "" : matchId)
                .apply();
    }

    public static String getActiveBracketMatchId(Context ctx) {
        return ctx.getSharedPreferences(PREFS_BRACKET, Context.MODE_PRIVATE)
                .getString(KEY_ACTIVE_MATCH_ID, "");
    }

    /**
     * Automatically records a completed Scoreboard game into the active Playoff Bracket slot
     * and advances the winning team into the next round / Championship!
     */
    public static String onScoreboardGameFinal(
            Context ctx, GameState g, List<SidelineDatabaseHelper.SavedGameSummary> savedRows) {
        if (ctx == null || g == null) return "";
        String activeId = getActiveBracketMatchId(ctx);
        if (activeId == null || activeId.isEmpty()) return "";

        BracketState b = loadOrCreateBracket(ctx, savedRows);
        BracketMatch target = null;
        for (BracketMatch m : b.matches) {
            if (activeId.equals(m.id)) {
                target = m;
                break;
            }
        }
        if (target == null) return "";

        target.awayScore = g.awayScore;
        target.homeScore = g.homeScore;
        target.status = "final";

        boolean awayWon = g.awayScore >= g.homeScore;
        String winName = awayWon ? target.awayName : target.homeName;
        String winColor = awayWon ? target.awayColor : target.homeColor;

        String advanceNote = "🏆 Bracket Updated: " + winName + " won " + target.roundLabel + "!";
        if (target.nextMatchId != null && !target.nextMatchId.isEmpty()) {
            for (BracketMatch next : b.matches) {
                if (target.nextMatchId.equals(next.id)) {
                    if ("away".equals(target.nextSlot)) {
                        next.awayName = winName;
                        next.awayColor = winColor;
                    } else {
                        next.homeName = winName;
                        next.homeColor = winColor;
                    }
                    advanceNote = "🏆 Bracket Auto-Advance: " + winName
                            + " advances to " + next.roundLabel + "!";
                    break;
                }
            }
        }
        setActiveBracketMatchId(ctx, "");
        saveBracket(ctx, b);
        return advanceNote;
    }

    public static File generateBracketPng(Context ctx, BracketState b) throws Exception {
        int W = 1400;
        int H = Math.max(760, 170 + b.matches.size() * 124);
        Bitmap bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        p.setShader(new LinearGradient(0, 0, W, H, 0xFF0A1219, 0xFF12232E, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, W, H, p);
        p.setShader(null);

        p.setColor(0xFFF5B324);
        p.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        p.setTextAlign(Paint.Align.CENTER);
        p.setTextSize(34f);
        c.drawText("🏆 " + b.title.toUpperCase(Locale.US), W * 0.5f, 64f, p);

        p.setColor(0xFF9EB0BE);
        p.setTextSize(20f);
        c.drawText("Official BAYFL Tiebreakers: Standings Pts (2/1/0)  →  Head-to-Head  →  Fewest Points Allowed", W * 0.5f, 102f, p);

        float y = 136f;
        for (BracketMatch m : b.matches) {
            p.setColor(0xFF182634);
            c.drawRoundRect(new RectF(56f, y, W - 56f, y + 104f), 24f, 24f, p);

            p.setTextAlign(Paint.Align.LEFT);
            p.setColor(0xFFF5B324);
            p.setTextSize(20f);
            c.drawText(m.roundLabel + "  •  " + m.fieldSlot, 84f, y + 34f, p);

            p.setColor(GameState.safeParseColor(m.awayColor, 0xFFC44D21));
            c.drawRoundRect(new RectF(84f, y + 48f, 650f, y + 90f), 12f, 12f, p);
            p.setColor(GameState.safeParseColor(m.homeColor, 0xFF1B5E3A));
            c.drawRoundRect(new RectF(710f, y + 48f, W - 84f, y + 90f), 12f, 12f, p);

            p.setColor(Color.WHITE);
            p.setTextSize(22f);
            String awTxt = m.awayName + (m.awayScore >= 0 ? ("   [" + m.awayScore + "]") : "");
            String hmTxt = m.homeName + (m.homeScore >= 0 ? ("   [" + m.homeScore + "]") : "");
            c.drawText(trim(awTxt, 34), 100f, y + 76f, p);
            c.drawText(trim(hmTxt, 34), 726f, y + 76f, p);

            p.setTextAlign(Paint.Align.CENTER);
            p.setColor(0xFF9EB0BE);
            c.drawText("VS", 680f, y + 76f, p);

            y += 120f;
        }

        return writePngToShares(ctx, bmp, "SidelineFamily-Playoff-Bracket.png");
    }

    // =========================================================================
    // PILLAR 5: POSTGAME HOMETOWN SPORTS-PAGE GAZETTE & YOUTH AWARD CERTIFICATES
    // =========================================================================
    public static final class GazetteStory {
        public String headline;
        public String subhead;
        public String dateline;
        public String bodyText;
        public List<String> starsOfGame = new ArrayList<>();
    }

    public static GazetteStory buildGazetteStory(GameState g, String weatherSummary) {
        GazetteStory st = new GazetteStory();
        FootballRulesEngine.LevelSpec lvl = FootballRulesEngine.getLevelById(g.levelId);
        String dateStr = new SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.US).format(new Date());
        st.dateline = "SIDELINE GAZETTE SPORTS DESK • " + dateStr.toUpperCase(Locale.US);

        boolean tied = g.awayScore == g.homeScore;
        boolean awayWon = g.awayScore > g.homeScore;
        String winner = awayWon ? g.awayName : g.homeName;
        String loser = awayWon ? g.homeName : g.awayName;
        int hi = Math.max(g.awayScore, g.homeScore);
        int lo = Math.min(g.awayScore, g.homeScore);
        int margin = hi - lo;

        if (tied) {
            st.headline = g.awayName.toUpperCase(Locale.US) + " AND "
                    + g.homeName.toUpperCase(Locale.US) + " BATTLE TO " + hi + "–" + lo + " THRILLER";
            st.subhead = "Neither sideline flinches in hard-fought " + lvl.shortName + " showdown";
        } else if (margin <= 8) {
            st.headline = winner.toUpperCase(Locale.US) + " EDGES "
                    + loser.toUpperCase(Locale.US) + " " + hi + "–" + lo + " IN DOWN-TO-THE-WIRE CLASSIC";
            st.subhead = "Clutch late-game execution seals one-possession " + lvl.shortName + " victory";
        } else if (lo == 0) {
            st.headline = winner.toUpperCase(Locale.US) + " PITCHES DOMINANT "
                    + hi + "–0 SHUTOUT OVER " + loser.toUpperCase(Locale.US);
            st.subhead = "Lockdown defense and explosive drives power wire-to-wire statement win";
        } else {
            st.headline = winner.toUpperCase(Locale.US) + " ROLLS PAST "
                    + loser.toUpperCase(Locale.US) + ", " + hi + "–" + lo;
            st.subhead = "Balanced scoring attack lights up the scoreboard in " + lvl.shortName + " action";
        }

        // Aggregate standout players
        Map<String, int[]> pStats = new HashMap<>(); // [pts, tds, highlights]
        int scoringPlaysCount = 0;
        for (GameState.PlayEntry pe : g.plays) {
            if (pe.points > 0) scoringPlaysCount++;
            if (pe.player != null && !pe.player.trim().isEmpty()) {
                String k = pe.player.trim();
                int[] arr = pStats.get(k);
                if (arr == null) {
                    arr = new int[3];
                    pStats.put(k, arr);
                }
                arr[0] += pe.points;
                if (pe.points >= 6) arr[1] += 1;
                if (pe.points == 0) arr[2] += 1;
            }
        }

        List<Map.Entry<String, int[]>> sortedStars = new ArrayList<>(pStats.entrySet());
        Collections.sort(sortedStars, new Comparator<Map.Entry<String, int[]>>() {
            @Override
            public int compare(Map.Entry<String, int[]> a, Map.Entry<String, int[]> b) {
                if (b.getValue()[0] != a.getValue()[0]) return b.getValue()[0] - a.getValue()[0];
                return b.getValue()[2] - a.getValue()[2];
            }
        });

        for (int i = 0; i < Math.min(4, sortedStars.size()); i++) {
            Map.Entry<String, int[]> e = sortedStars.get(i);
            int[] v = e.getValue();
            int snaps = g.playerSnaps.containsKey(e.getKey()) ? g.playerSnaps.get(e.getKey()) : 0;
            st.starsOfGame.add(e.getKey() + " — " + v[0] + " pts (" + v[1] + " TD, "
                    + v[2] + " highlights" + (snaps > 0 ? (", " + snaps + " snaps") : "") + ")");
        }

        List<ProSidelineAnalyticsAndCards.DriveSummary> drives =
                ProSidelineAnalyticsAndCards.buildDriveChart(g);

        StringBuilder body = new StringBuilder();
        body.append(tied
                ? ("In a back-and-forth " + lvl.fullName + " battle featuring " + g.title + ", "
                        + g.awayName + " and " + g.homeName + " traded big plays all day before finishing deadlocked at "
                        + hi + "–" + lo + ".")
                : (winner + " delivered a memorable " + lvl.fullName + " performance in " + g.title
                        + ", topping " + loser + " by a final score of " + hi + "–" + lo + "."));

        if (weatherSummary != null && !weatherSummary.trim().isEmpty()) {
            body.append(" Played under ").append(weatherSummary.trim()).append(" conditions, both sidelines brought playoff-caliber energy from the opening whistle.");
        }
        body.append("\n\n");

        if (!sortedStars.isEmpty()) {
            Map.Entry<String, int[]> top = sortedStars.get(0);
            body.append("HEADLINE PLAYMAKERS: ").append(top.getKey())
                    .append(" paced the highlight reel with ")
                    .append(top.getValue()[0]).append(" points (")
                    .append(top.getValue()[1]).append(" touchdowns and ")
                    .append(top.getValue()[2]).append(" key field highlights). ");
            if (sortedStars.size() > 1) {
                Map.Entry<String, int[]> sec = sortedStars.get(1);
                body.append(sec.getKey()).append(" also made a major impact with ")
                        .append(sec.getValue()[0]).append(" points and ")
                        .append(sec.getValue()[2]).append(" hustle plays.");
            }
            body.append("\n\n");
        }

        body.append("BY THE NUMBERS: Across ").append(Math.max(1, g.plays.size()))
                .append(" logged plays and ").append(drives.size())
                .append(" charted offensive possessions, the teams combined for ")
                .append(g.awayScore + g.homeScore).append(" total points across ")
                .append(scoringPlaysCount).append(" scoring strikes. ");
        body.append(g.awayName).append(" posted period totals of ")
                .append(g.awayPeriodScores.toString())
                .append(", while ").append(g.homeName).append(" answered with ")
                .append(g.homePeriodScores.toString()).append(".");

        if (!g.plays.isEmpty()) {
            body.append("\n\nKEY PLAY LOG HIGHLIGHTS:\n");
            int shown = 0;
            for (GameState.PlayEntry pe : g.plays) {
                if (pe.points > 0 || shown < 3) {
                    String who = (pe.player != null && !pe.player.isEmpty()) ? (" (" + pe.player + ")") : "";
                    body.append("• ").append(pe.periodLabel).append(" ").append(pe.time)
                            .append(" — ").append(pe.teamName).append(": ").append(pe.label)
                            .append(who).append(" [").append(pe.awayScore).append("–")
                            .append(pe.homeScore).append("]\n");
                    shown++;
                    if (shown >= 5) break;
                }
            }
        }

        st.bodyText = body.toString().trim();
        return st;
    }

    public static File generateGazetteFrontPagePng(
            Context ctx, GameState g, String weatherSummary) throws Exception {
        GazetteStory st = buildGazetteStory(g, weatherSummary);
        int W = 1080;
        int H = 1380;
        Bitmap bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        // Classic warm newsprint cream card inside sleek dark frame
        c.drawColor(0xFF0E161E);
        p.setColor(0xFFF6F1E3);
        c.drawRoundRect(new RectF(36f, 36f, W - 36f, H - 36f), 24f, 24f, p);

        // Masthead
        p.setColor(0xFF111827);
        p.setTextAlign(Paint.Align.CENTER);
        p.setTypeface(Typeface.create(Typeface.SERIF, Typeface.BOLD));
        p.setTextSize(54f);
        c.drawText("THE SIDELINE GAZETTE", W * 0.5f, 118f, p);

        p.setStrokeWidth(3f);
        c.drawLine(72f, 138f, W - 72f, 138f, p);
        p.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        p.setTextSize(18f);
        p.setColor(0xFF374151);
        c.drawText(st.dateline, W * 0.5f, 166f, p);
        p.setColor(0xFF111827);
        c.drawLine(72f, 180f, W - 72f, 180f, p);

        // Headline (wrapped up to 2 lines)
        p.setTypeface(Typeface.create(Typeface.SERIF, Typeface.BOLD));
        p.setTextSize(36f);
        float y = drawWrappedText(c, st.headline, W * 0.5f, 232f, W - 150f, 42f, p, true);

        p.setTypeface(Typeface.create(Typeface.SERIF, Typeface.ITALIC));
        p.setColor(0xFF4B5563);
        p.setTextSize(23f);
        y = drawWrappedText(c, st.subhead, W * 0.5f, y + 10f, W - 160f, 30f, p, true);

        // Score Banner Box
        y += 16f;
        p.setColor(0xFF111827);
        c.drawRoundRect(new RectF(72f, y, W - 72f, y + 116f), 18f, 18f, p);
        p.setColor(g.parseAwayColor());
        c.drawRoundRect(new RectF(86f, y + 14f, 520f, y + 102f), 14f, 14f, p);
        p.setColor(g.parseHomeColor());
        c.drawRoundRect(new RectF(560f, y + 14f, W - 86f, y + 102f), 14f, 14f, p);

        p.setColor(Color.WHITE);
        p.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        p.setTextAlign(Paint.Align.LEFT);
        p.setTextSize(26f);
        c.drawText(trim(g.awayName.toUpperCase(Locale.US), 15), 104f, y + 68f, p);
        c.drawText(trim(g.homeName.toUpperCase(Locale.US), 15), 578f, y + 68f, p);
        p.setTextAlign(Paint.Align.RIGHT);
        p.setTextSize(46f);
        c.drawText(String.valueOf(g.awayScore), 502f, y + 74f, p);
        c.drawText(String.valueOf(g.homeScore), W - 104f, y + 74f, p);

        y += 156f;
        p.setTextAlign(Paint.Align.LEFT);
        p.setColor(0xFF1F2937);
        p.setTypeface(Typeface.create(Typeface.SERIF, Typeface.NORMAL));
        p.setTextSize(22.5f);

        String[] paragraphs = st.bodyText.split("\n");
        for (String para : paragraphs) {
            if (para.trim().isEmpty()) {
                y += 12f;
                continue;
            }
            if (y > H - 220f) break;
            y = drawWrappedText(c, para.trim(), 76f, y, W - 152f, 30f, p, false);
            y += 10f;
        }

        if (!st.starsOfGame.isEmpty() && y < H - 150f) {
            p.setColor(0xFF111827);
            p.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
            p.setTextSize(21f);
            c.drawText("★ GAZETTE STARS OF THE GAME:", 76f, H - 134f, p);
            p.setTextSize(19f);
            p.setColor(0xFF374151);
            String starsJoined = "";
            for (int i = 0; i < Math.min(2, st.starsOfGame.size()); i++) {
                if (i > 0) starsJoined += "   |   ";
                starsJoined += st.starsOfGame.get(i);
            }
            c.drawText(trim(starsJoined, 82), 76f, H - 102f, p);
        }

        p.setTextAlign(Paint.Align.CENTER);
        p.setColor(0xFF6B7280);
        p.setTextSize(18f);
        c.drawText("Published by Sideline Family  •  sideline-family.cloud.run", W * 0.5f, H - 56f, p);

        return writePngToShares(ctx, bmp, "SidelineFamily-Gazette.png");
    }

    public static File generateYouthAwardCertificatePng(
            Context ctx,
            GameState g,
            String playerName,
            String teamSide,
            String awardTitle,
            String awardSubtitle) throws Exception {
        int W = 1400;
        int H = 1000;
        Bitmap bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        int teamColor = "home".equals(teamSide) ? g.parseHomeColor() : g.parseAwayColor();
        String teamName = "home".equals(teamSide) ? g.homeName : g.awayName;

        // Deep championship navy-emerald backdrop + gold double foil border
        p.setShader(new LinearGradient(0, 0, W, H, 0xFF0A131C, 0xFF152736, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, W, H, p);
        p.setShader(null);

        p.setStyle(Paint.Style.STROKE);
        p.setColor(0xFFF5B324);
        p.setStrokeWidth(10f);
        c.drawRoundRect(new RectF(36f, 36f, W - 36f, H - 36f), 32f, 32f, p);

        p.setStrokeWidth(3f);
        p.setColor(0x99FDE68A);
        c.drawRoundRect(new RectF(56f, 56f, W - 56f, H - 56f), 24f, 24f, p);
        p.setStyle(Paint.Style.FILL);

        // Team Color Ribbon Header
        p.setColor(teamColor);
        c.drawRoundRect(new RectF(180f, 96f, W - 180f, 178f), 41f, 41f, p);

        p.setColor(Color.WHITE);
        p.setTextAlign(Paint.Align.CENTER);
        p.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        p.setTextSize(30f);
        FootballRulesEngine.LevelSpec lvl = FootballRulesEngine.getLevelById(g.levelId);
        c.drawText(
                (teamName + "  •  " + lvl.shortName + " OFFICIAL GAME AWARD").toUpperCase(Locale.US),
                W * 0.5f,
                148f,
                p);

        p.setColor(0xFFF5B324);
        p.setTypeface(Typeface.create(Typeface.SERIF, Typeface.BOLD));
        p.setTextSize(54f);
        String cleanAward = awardTitle.replaceAll("^[^A-Za-z0-9]+", "").trim();
        c.drawText(cleanAward.toUpperCase(Locale.US), W * 0.5f, 276f, p);

        p.setColor(0xFFB9CAD8);
        p.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL));
        p.setTextSize(26f);
        c.drawText("PROUDLY PRESENTED TO", W * 0.5f, 356f, p);

        // Athlete Name Hero Display
        String cleanAthlete = (playerName == null || playerName.trim().isEmpty())
                ? "STAR ATHLETE"
                : playerName.trim();
        p.setColor(Color.WHITE);
        p.setTypeface(Typeface.create(Typeface.SERIF, Typeface.BOLD));
        p.setTextSize(78f);
        c.drawText(trim(cleanAthlete, 26), W * 0.5f, 458f, p);

        p.setColor(0xFFF5B324);
        p.setStrokeWidth(4f);
        c.drawLine(310f, 486f, W - 310f, 486f, p);

        // Compute live athlete game stats
        int pts = 0;
        int tds = 0;
        int hl = 0;
        for (GameState.PlayEntry pe : g.plays) {
            if (pe.player != null && pe.player.equalsIgnoreCase(cleanAthlete)) {
                pts += pe.points;
                if (pe.points >= 6) tds++;
                if (pe.points == 0) hl++;
            }
        }
        int snaps = g.playerSnaps.containsKey(cleanAthlete) ? g.playerSnaps.get(cleanAthlete) : 0;

        p.setColor(0xFFE2ECF5);
        p.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.ITALIC));
        p.setTextSize(28f);
        c.drawText(awardSubtitle, W * 0.5f, 554f, p);

        // Stat Box Pill
        p.setColor(0xFF1A2D3D);
        c.drawRoundRect(new RectF(220f, 602f, W - 220f, 706f), 26f, 26f, p);
        p.setColor(0xFFF5B324);
        p.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        p.setTextSize(30f);
        String statLine = "GAME PERFORMANCE:  " + pts + " PTS   •   " + tds + " TD   •   "
                + hl + " HIGHLIGHTS" + (snaps > 0 ? ("   •   " + snaps + " SNAPS") : "");
        c.drawText(statLine, W * 0.5f, 665f, p);

        // Matchup & Date Footer
        String dateStr = new SimpleDateFormat("MMMM d, yyyy", Locale.US).format(new Date());
        p.setColor(0xFFD0DCE6);
        p.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        p.setTextSize(26f);
        c.drawText(
                g.awayName + " " + g.awayScore + "  —  " + g.homeScore + " " + g.homeName
                        + "   •   " + dateStr,
                W * 0.5f,
                792f,
                p);

        p.setColor(0xFF8FA4B5);
        p.setTextSize(21f);
        c.drawText("HEAD COACH / FAMILY SCOREKEEPER  •  SIDELINE FAMILY OFFICIAL AWARD", W * 0.5f, 892f, p);

        return writePngToShares(ctx, bmp, "SidelineFamily-Player-Award.png");
    }

    private static float drawWrappedText(
            Canvas c,
            String text,
            float x,
            float startY,
            float maxWidth,
            float lineHeight,
            Paint p,
            boolean centered) {
        p.setTextAlign(centered ? Paint.Align.CENTER : Paint.Align.LEFT);
        String[] words = text.split("\\s+");
        StringBuilder line = new StringBuilder();
        float y = startY;
        for (String w : words) {
            String test = line.length() == 0 ? w : (line + " " + w);
            if (p.measureText(test) > maxWidth && line.length() > 0) {
                c.drawText(line.toString(), x, y, p);
                line = new StringBuilder(w);
                y += lineHeight;
            } else {
                line = new StringBuilder(test);
            }
        }
        if (line.length() > 0) {
            c.drawText(line.toString(), x, y, p);
            y += lineHeight;
        }
        return y;
    }

    private static String trim(String s, int max) {
        if (s == null) return "";
        return s.length() <= max ? s : (s.substring(0, max - 1) + "…");
    }

    private static File writePngToShares(Context ctx, Bitmap bmp, String fileName) throws Exception {
        File dir = new File(ctx.getCacheDir(), "shares");
        if (!dir.exists()) dir.mkdirs();
        File out = new File(dir, fileName);
        try (FileOutputStream fos = new FileOutputStream(out)) {
            bmp.compress(Bitmap.CompressFormat.PNG, 94, fos);
            fos.flush();
        } finally {
            bmp.recycle();
        }
        return out;
    }
}
