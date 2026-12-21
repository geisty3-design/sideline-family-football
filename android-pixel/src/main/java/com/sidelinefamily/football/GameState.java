package com.sidelinefamily.football;

import android.graphics.Color;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Pure native Java game state, undo snapshots, overtime tracker, penalty math,
 * and JSON serialization for on-device SQLite storage.
 */
public final class GameState {

    public static final class PlayEntry {
        public final String periodLabel;
        public final String time;
        public final String side; // "away" | "home"
        public final String teamName;
        public final int points;
        public final String label;
        public final String player;
        public final int awayScore;
        public final int homeScore;

        public PlayEntry(
                String periodLabel,
                String time,
                String side,
                String teamName,
                int points,
                String label,
                String player,
                int awayScore,
                int homeScore) {
            this.periodLabel = periodLabel;
            this.time = time;
            this.side = side;
            this.teamName = teamName;
            this.points = points;
            this.label = label;
            this.player = player == null ? "" : player;
            this.awayScore = awayScore;
            this.homeScore = homeScore;
        }

        public JSONObject toJson() {
            JSONObject o = new JSONObject();
            try {
                o.put("periodLabel", periodLabel);
                o.put("time", time);
                o.put("side", side);
                o.put("teamName", teamName);
                o.put("points", points);
                o.put("label", label);
                o.put("player", player);
                o.put("awayScore", awayScore);
                o.put("homeScore", homeScore);
            } catch (Exception ignored) {
            }
            return o;
        }

        public static PlayEntry fromJson(JSONObject o) {
            return new PlayEntry(
                    o.optString("periodLabel", "P1"),
                    o.optString("time", "00:00"),
                    o.optString("side", "away"),
                    o.optString("teamName", "Team"),
                    o.optInt("points", 0),
                    o.optString("label", "Play"),
                    o.optString("player", ""),
                    o.optInt("awayScore", 0),
                    o.optInt("homeScore", 0));
        }
    }

    public static final class RosterPlayer {
        public long dbId = -1;
        public final String name;
        public final String jersey;
        public final String position;
        public final String unit;
        public final String side; // "away" | "home"
        public final String levelId;
        public String headshotUrl = "";
        public String espnAthleteId = "";
        public String espnLeague = "";

        public RosterPlayer(
                long dbId,
                String name,
                String jersey,
                String position,
                String unit,
                String side,
                String levelId) {
            this(dbId, name, jersey, position, unit, side, levelId, "");
        }

        public RosterPlayer(
                long dbId,
                String name,
                String jersey,
                String position,
                String unit,
                String side,
                String levelId,
                String headshotUrl) {
            this.dbId = dbId;
            this.name = name == null ? "" : name.trim();
            this.jersey = jersey == null ? "" : jersey.trim();
            this.position = position == null ? "ATH" : position.trim();
            this.unit = unit == null ? "Offense" : unit;
            this.side = "away".equals(side) ? "away" : "home";
            this.levelId = levelId == null ? "youth_flag" : levelId;
            this.headshotUrl = headshotUrl == null ? "" : headshotUrl.trim();
        }

        public String displayTag() {
            return jersey.isEmpty() ? name : (name + " #" + jersey);
        }

        public String chipLabel() {
            return jersey.isEmpty()
                    ? (name + " (" + position + ")")
                    : ("#" + jersey + " " + name + " (" + position + ")");
        }
    }

    public long sqliteId = -1;
    public String title = "Saturday Family Game";
    public String levelId = "youth_flag";
    public String status = "live"; // "live" | "halftime" | "final"

    public String awayName = "Tigers";
    public String awayColorHex = "#C44D21";
    public String awayLogoUrl = "";
    public int awayScore = 0;
    public int awayTimeouts = 2;
    public final List<Integer> awayPeriodScores = new ArrayList<>();

    public String homeName = "Eagles";
    public String homeColorHex = "#1B5E3A";
    public String homeLogoUrl = "";
    public int homeScore = 0;
    public int homeTimeouts = 2;
    public final List<Integer> homePeriodScores = new ArrayList<>();

    public int period = 1;
    public int totalPeriods = 2;
    public int periodMinutes = 20;
    public int clockSeconds = 1200;

    public String possession = "away";
    public int down = 1;
    public int yardsToGo = 20;
    public int ballOn = 5;
    public int prevBallOn = -1;
    public boolean lastPlayWasPass = false;
    public int fieldLength = 50;

    public boolean otAwayPossessed = false;
    public boolean otHomePossessed = false;
    public String pendingPatSide = null; // null | "away" | "home"

    // Coin Toss & 2nd-Half Defer Memory
    public String coinTossWinner = ""; // "" | "away" | "home"
    public boolean coinTossDeferred = false;
    public String openingReceiver = "away"; // "away" | "home"

    // Youth / BAYFL Minimum-Play (6-Play JV MPR) & Tweener (>50% Varsity) Snap Counters
    public final java.util.Map<String, Integer> playerSnaps = new java.util.LinkedHashMap<>();
    public final java.util.Map<String, Integer> playerVarsitySnaps = new java.util.LinkedHashMap<>();

    public final List<PlayEntry> plays = new ArrayList<>();

    public String getSecondHalfReceiver() {
        return "away".equals(openingReceiver) ? "home" : "away";
    }

    public static GameState createFresh(String levelId) {
        FootballRulesEngine.LevelSpec lvl = FootballRulesEngine.getLevelById(levelId);
        GameState g = new GameState();
        g.levelId = lvl.id;
        g.totalPeriods = lvl.totalPeriods;
        g.periodMinutes = lvl.periodMinutes;
        g.clockSeconds = lvl.periodMinutes * 60;
        g.awayTimeouts = lvl.timeoutsPerHalf;
        g.homeTimeouts = lvl.timeoutsPerHalf;
        g.fieldLength = lvl.fieldLength;
        g.possession = "away";
        g.openingReceiver = "away";
        g.down = 1;
        g.ballOn = lvl.defaultStartYard;
        g.yardsToGo = computeDefaultYardsToGo(lvl, g.ballOn, g.possession);
        for (int i = 0; i < lvl.totalPeriods; i++) {
            g.awayPeriodScores.add(0);
            g.homePeriodScores.add(0);
        }
        return g;
    }

    public static int computeDefaultYardsToGo(
            FootballRulesEngine.LevelSpec lvl, int ballOn, String possession) {
        int distToGoal = "away".equals(possession) ? (lvl.fieldLength - ballOn) : ballOn;
        if ("midfield".equals(lvl.firstDownMode)) {
            int mid = lvl.fieldLength / 2;
            if ("away".equals(possession) && ballOn < mid) return mid - ballOn;
            if ("home".equals(possession) && ballOn > mid) return ballOn - mid;
            return Math.max(1, distToGoal);
        }
        int step = "yards_15".equals(lvl.firstDownMode) ? 15 : 10;
        return Math.max(1, Math.min(step, distToGoal));
    }

    public void ensurePeriodIndex(int idx) {
        while (awayPeriodScores.size() <= idx) awayPeriodScores.add(0);
        while (homePeriodScores.size() <= idx) homePeriodScores.add(0);
    }

    public int getOtNumber() {
        return Math.max(0, period - totalPeriods);
    }

    public int parseAwayColor() {
        return safeParseColor(awayColorHex, 0xFFC44D21);
    }

    public int parseHomeColor() {
        return safeParseColor(homeColorHex, 0xFF1B5E3A);
    }

    public static int safeParseColor(String hex, int fallback) {
        try {
            if (hex != null && hex.startsWith("#") && (hex.length() == 7 || hex.length() == 9)) {
                return Color.parseColor(hex);
            }
        } catch (Exception ignored) {
        }
        return fallback;
    }

    public static String formatClock(int totalSeconds) {
        int clamped = Math.max(0, totalSeconds);
        int mins = clamped / 60;
        int secs = clamped % 60;
        return String.format("%02d:%02d", mins, secs);
    }

    public String getPeriodShortLabel(int p) {
        if (p > totalPeriods) {
            int ot = p - totalPeriods;
            return ot == 1 ? "OT" : (ot + "OT");
        }
        return (totalPeriods == 2 ? "H" : "Q") + p;
    }

    public String getPeriodFullLabel() {
        if ("final".equals(status)) return "FINAL";
        if ("halftime".equals(status)) return "HALFTIME";
        if (period > totalPeriods) {
            int ot = period - totalPeriods;
            return ot == 1 ? "OVERTIME" : (ot + "OT");
        }
        String ord = period == 1 ? "1ST" : period == 2 ? "2ND" : period == 3 ? "3RD" : (period + "TH");
        return ord + " " + (totalPeriods == 2 ? "HALF" : "QUARTER");
    }

    public boolean isInFlagNoRunZone() {
        FootballRulesEngine.LevelSpec lvl = FootballRulesEngine.getLevelById(levelId);
        if (!lvl.noRunZones) return false;
        int mid = fieldLength / 2;
        if ("away".equals(possession)) {
            boolean beforeMid = fieldLength <= 50 && ballOn >= mid - 5 && ballOn < mid;
            boolean beforeGoal = ballOn >= fieldLength - 5 && ballOn < fieldLength;
            return beforeMid || beforeGoal;
        } else {
            boolean beforeMid = fieldLength <= 50 && ballOn <= mid + 5 && ballOn > mid;
            boolean beforeGoal = ballOn <= 5 && ballOn > 0;
            return beforeMid || beforeGoal;
        }
    }

    public String formatDownAndDistance() {
        FootballRulesEngine.LevelSpec lvl = FootballRulesEngine.getLevelById(levelId);
        String ord = down == 1 ? "1st" : down == 2 ? "2nd" : down == 3 ? "3rd" : "4th";
        int distToGoal = "away".equals(possession) ? (fieldLength - ballOn) : ballOn;
        int mid = fieldLength / 2;

        String toGoStr;
        if (yardsToGo >= distToGoal) {
            toGoStr = "Goal";
        } else if ("midfield".equals(lvl.firstDownMode)
                && (("away".equals(possession) && ballOn < mid && ballOn + yardsToGo == mid)
                        || ("home".equals(possession) && ballOn > mid && ballOn - yardsToGo == mid))) {
            toGoStr = "Midfield";
        } else {
            toGoStr = String.valueOf(yardsToGo);
        }

        String spotStr;
        if (ballOn == mid) {
            spotStr = "Midfield (" + mid + ")";
        } else {
            boolean inAwaySide = ballOn < mid;
            int displayYd = inAwaySide ? ballOn : (fieldLength - ballOn);
            boolean isOwn = ("away".equals(possession) && inAwaySide)
                    || ("home".equals(possession) && !inAwaySide);
            spotStr = (isOwn ? "Own " : "Opp ") + displayYd;
        }
        return ord + " & " + toGoStr + " • " + spotStr;
    }

    public void spotNewDrive(String receiverSide) {
        FootballRulesEngine.LevelSpec lvl = FootballRulesEngine.getLevelById(levelId);
        possession = receiverSide;
        down = 1;
        prevBallOn = -1;
        lastPlayWasPass = false;
        if ("passing_7v7".equals(lvl.id)) {
            ballOn = "away".equals(receiverSide) ? 1 : (fieldLength - 1);
        } else {
            int start = Math.min(fieldLength / 2 - 1, lvl.defaultStartYard);
            ballOn = "away".equals(receiverSide) ? start : (fieldLength - start);
        }
        yardsToGo = computeDefaultYardsToGo(lvl, ballOn, receiverSide);
    }

    public String toJsonString() {
        JSONObject o = new JSONObject();
        try {
            o.put("sqliteId", sqliteId);
            o.put("title", title);
            o.put("levelId", levelId);
            o.put("status", status);
            o.put("awayName", awayName);
            o.put("awayColorHex", awayColorHex);
            o.put("awayLogoUrl", awayLogoUrl == null ? "" : awayLogoUrl);
            o.put("awayScore", awayScore);
            o.put("awayTimeouts", awayTimeouts);
            o.put("awayPeriods", new JSONArray(awayPeriodScores));
            o.put("homeName", homeName);
            o.put("homeColorHex", homeColorHex);
            o.put("homeLogoUrl", homeLogoUrl == null ? "" : homeLogoUrl);
            o.put("homeScore", homeScore);
            o.put("homeTimeouts", homeTimeouts);
            o.put("homePeriods", new JSONArray(homePeriodScores));
            o.put("period", period);
            o.put("totalPeriods", totalPeriods);
            o.put("periodMinutes", periodMinutes);
            o.put("clockSeconds", clockSeconds);
            o.put("possession", possession);
            o.put("down", down);
            o.put("yardsToGo", yardsToGo);
            o.put("ballOn", ballOn);
            o.put("prevBallOn", prevBallOn);
            o.put("lastPlayWasPass", lastPlayWasPass);
            o.put("fieldLength", fieldLength);
            o.put("otAwayPossessed", otAwayPossessed);
            o.put("otHomePossessed", otHomePossessed);
            o.put("pendingPatSide", pendingPatSide == null ? "" : pendingPatSide);
            o.put("coinTossWinner", coinTossWinner == null ? "" : coinTossWinner);
            o.put("coinTossDeferred", coinTossDeferred);
            o.put("openingReceiver", openingReceiver == null ? "away" : openingReceiver);

            JSONObject snapsObj = new JSONObject();
            for (java.util.Map.Entry<String, Integer> e : playerSnaps.entrySet()) {
                snapsObj.put(e.getKey(), e.getValue());
            }
            o.put("playerSnaps", snapsObj);

            JSONObject vSnapsObj = new JSONObject();
            for (java.util.Map.Entry<String, Integer> e : playerVarsitySnaps.entrySet()) {
                vSnapsObj.put(e.getKey(), e.getValue());
            }
            o.put("playerVarsitySnaps", vSnapsObj);

            JSONArray arr = new JSONArray();
            int limit = Math.min(plays.size(), 100);
            for (int i = 0; i < limit; i++) {
                arr.put(plays.get(i).toJson());
            }
            o.put("plays", arr);
        } catch (Exception ignored) {
        }
        return o.toString();
    }

    public static GameState fromJsonString(String raw) {
        try {
            JSONObject o = new JSONObject(raw);
            GameState g = new GameState();
            g.sqliteId = o.optLong("sqliteId", -1);
            g.title = o.optString("title", "Saturday Family Game");
            g.levelId = FootballRulesEngine.getLevelById(o.optString("levelId", "youth_flag")).id;
            g.status = o.optString("status", "live");
            g.awayName = o.optString("awayName", "Tigers");
            g.awayColorHex = o.optString("awayColorHex", "#C44D21");
            g.awayLogoUrl = o.optString("awayLogoUrl", "");
            g.awayScore = o.optInt("awayScore", 0);
            g.awayTimeouts = o.optInt("awayTimeouts", 2);
            g.homeName = o.optString("homeName", "Eagles");
            g.homeColorHex = o.optString("homeColorHex", "#1B5E3A");
            g.homeLogoUrl = o.optString("homeLogoUrl", "");
            g.homeScore = o.optInt("homeScore", 0);
            g.homeTimeouts = o.optInt("homeTimeouts", 2);
            g.period = Math.max(1, o.optInt("period", 1));
            g.totalPeriods = o.optInt("totalPeriods", 2) == 4 ? 4 : 2;
            g.periodMinutes = Math.max(1, o.optInt("periodMinutes", 20));
            g.clockSeconds = Math.max(0, o.optInt("clockSeconds", 1200));
            g.possession = "home".equals(o.optString("possession")) ? "home" : "away";
            g.down = Math.min(4, Math.max(1, o.optInt("down", 1)));
            g.fieldLength = o.optInt("fieldLength", 50);
            g.ballOn = Math.min(g.fieldLength - 1, Math.max(1, o.optInt("ballOn", 5)));
            g.prevBallOn = o.optInt("prevBallOn", -1);
            g.lastPlayWasPass = o.optBoolean("lastPlayWasPass", false);
            g.yardsToGo = Math.max(1, o.optInt("yardsToGo", 10));
            g.otAwayPossessed = o.optBoolean("otAwayPossessed", false);
            g.otHomePossessed = o.optBoolean("otHomePossessed", false);
            String pat = o.optString("pendingPatSide", "");
            g.pendingPatSide = pat.isEmpty() ? null : pat;
            g.coinTossWinner = o.optString("coinTossWinner", "");
            g.coinTossDeferred = o.optBoolean("coinTossDeferred", false);
            g.openingReceiver = "home".equals(o.optString("openingReceiver")) ? "home" : "away";

            JSONObject snapsObj = o.optJSONObject("playerSnaps");
            if (snapsObj != null) {
                java.util.Iterator<String> it = snapsObj.keys();
                while (it.hasNext()) {
                    String k = it.next();
                    g.playerSnaps.put(k, Math.max(0, snapsObj.optInt(k, 0)));
                }
            }
            JSONObject vSnapsObj = o.optJSONObject("playerVarsitySnaps");
            if (vSnapsObj != null) {
                java.util.Iterator<String> it = vSnapsObj.keys();
                while (it.hasNext()) {
                    String k = it.next();
                    g.playerVarsitySnaps.put(k, Math.max(0, vSnapsObj.optInt(k, 0)));
                }
            }

            JSONArray ap = o.optJSONArray("awayPeriods");
            if (ap != null) {
                for (int i = 0; i < ap.length(); i++) g.awayPeriodScores.add(ap.optInt(i, 0));
            }
            JSONArray hp = o.optJSONArray("homePeriods");
            if (hp != null) {
                for (int i = 0; i < hp.length(); i++) g.homePeriodScores.add(hp.optInt(i, 0));
            }
            g.ensurePeriodIndex(Math.max(g.totalPeriods, g.period) - 1);

            JSONArray pl = o.optJSONArray("plays");
            if (pl != null) {
                for (int i = 0; i < pl.length(); i++) {
                    JSONObject po = pl.optJSONObject(i);
                    if (po != null) g.plays.add(PlayEntry.fromJson(po));
                }
            }
            return g;
        } catch (Exception e) {
            return createFresh("youth_flag");
        }
    }

    public String buildRecapText() {
        FootballRulesEngine.LevelSpec lvl = FootballRulesEngine.getLevelById(levelId);
        StringBuilder sb = new StringBuilder();
        sb.append("🏈 ").append(title).append(" (").append(lvl.shortName)
                .append(" — ").append(getPeriodFullLabel()).append(")\n");
        sb.append(awayName).append(": ").append(awayScore)
                .append("  |  ").append(homeName).append(": ").append(homeScore).append("\n");
        sb.append(awayName).append(" by Period: ").append(joinScores(awayPeriodScores)).append("\n");
        sb.append(homeName).append(" by Period: ").append(joinScores(homePeriodScores));
        int count = Math.min(plays.size(), 8);
        for (int i = 0; i < count; i++) {
            PlayEntry p = plays.get(i);
            sb.append("\n• ").append(p.periodLabel).append(" ").append(p.time)
                    .append(" — ").append(p.teamName).append(": ").append(p.label);
            if (p.points > 0) sb.append(" +").append(p.points);
            if (!p.player.isEmpty()) sb.append(" (").append(p.player).append(")");
            sb.append(" [").append(p.awayScore).append("-").append(p.homeScore).append("]");
        }
        return sb.toString();
    }

    private static String joinScores(List<Integer> list) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) sb.append("-");
            sb.append(list.get(i));
        }
        return sb.toString();
    }
}
