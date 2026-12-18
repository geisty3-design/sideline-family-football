package com.sidelinefamily.football;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Natural-language sideline voice command parser for Hands-Free Play Calling.
 * Turns a single spoken phrase ("Gain of 8", "Incomplete pass", "Touchdown Leo",
 * "Touchdown number 12", "Pick six", "Holding on defense", "Out of bounds for 6",
 * "Two point good", "Punt", "Timeout Home") into chained scoreboard, clock, down,
 * yardage, and player-attribution actions.
 */
public final class VoicePlayParser {

    public enum ActionType {
        TOUCHDOWN,
        FIELD_GOAL,
        SAFETY,
        PAT_CHOICE,
        YARDAGE_PLAY,
        INCOMPLETE_PASS,
        TURNOVER,
        FIRST_DOWN,
        PENALTY,
        TIMEOUT,
        CLOCK_CONTROL,
        NEXT_PERIOD,
        UNDO,
        UNKNOWN
    }

    public static final class ParsedCommand {
        public final ActionType type;
        public final String rawTranscript;
        public final String targetSide; // "away" | "home" | "" (default to current offense/target)
        public final String playerTag;
        public final int yardsDelta;
        public final boolean outOfBounds;
        public final boolean patTwoPoint;
        public final boolean patGood;
        public final boolean patDefReturn;
        public final boolean turnoverInterception;
        public final boolean turnoverPickSix;
        public final boolean turnoverPunt;
        public final boolean clockStart;
        public final FootballRulesEngine.PenaltyRule penaltyRule;

        public ParsedCommand(
                ActionType type,
                String rawTranscript,
                String targetSide,
                String playerTag,
                int yardsDelta,
                boolean outOfBounds,
                boolean patTwoPoint,
                boolean patGood,
                boolean patDefReturn,
                boolean turnoverInterception,
                boolean turnoverPickSix,
                boolean turnoverPunt,
                boolean clockStart,
                FootballRulesEngine.PenaltyRule penaltyRule) {
            this.type = type;
            this.rawTranscript = rawTranscript;
            this.targetSide = targetSide;
            this.playerTag = playerTag;
            this.yardsDelta = yardsDelta;
            this.outOfBounds = outOfBounds;
            this.patTwoPoint = patTwoPoint;
            this.patGood = patGood;
            this.patDefReturn = patDefReturn;
            this.turnoverInterception = turnoverInterception;
            this.turnoverPickSix = turnoverPickSix;
            this.turnoverPunt = turnoverPunt;
            this.clockStart = clockStart;
            this.penaltyRule = penaltyRule;
        }
    }

    private static final Pattern DIGIT_PATTERN = Pattern.compile("(-?\\d{1,2})");
    private static final Pattern JERSEY_PATTERN =
            Pattern.compile("(?:number|#|jersey)\\s*(\\d{1,2})\\b");

    private VoicePlayParser() {}

    public static ParsedCommand parse(
            String transcript,
            GameState game,
            FootballRulesEngine.LevelSpec lvl,
            List<GameState.RosterPlayer> familyPlayers,
            Map<String, List<GameState.RosterPlayer>> loadedMatchupRosters) {
        if (transcript == null || transcript.trim().isEmpty()) {
            return simple(ActionType.UNKNOWN, "");
        }
        String raw = transcript.trim();
        String norm = normalizeWordsAndNumbers(raw.toLowerCase(Locale.US));

        // 1. Undo / Clock / Period commands
        if (norm.equals("undo") || norm.contains("undo last") || norm.contains("take back")) {
            return simple(ActionType.UNDO, raw);
        }
        if (norm.contains("start clock") || norm.contains("resume clock") || norm.equals("clock on")) {
            return new ParsedCommand(
                    ActionType.CLOCK_CONTROL, raw, "", "", 0, false,
                    false, false, false, false, false, false, true, null);
        }
        if (norm.contains("stop clock") || norm.contains("pause clock") || norm.equals("kill clock")) {
            return new ParsedCommand(
                    ActionType.CLOCK_CONTROL, raw, "", "", 0, false,
                    false, false, false, false, false, false, false, null);
        }
        if (norm.contains("next quarter") || norm.contains("next period") || norm.contains("end quarter")) {
            return simple(ActionType.NEXT_PERIOD, raw);
        }

        // Resolve optional side ("away" / "home" / team name) & player tag (#jersey or athlete name)
        String matchedSide = matchSpokenTeamSide(norm, game);
        PlayerMatch playerMatch = matchSpokenPlayer(
                norm, matchedSide, game.possession, familyPlayers, loadedMatchupRosters);
        if (matchedSide.isEmpty() && !playerMatch.inferredSide.isEmpty()) {
            matchedSide = playerMatch.inferredSide;
        }
        String pTag = playerMatch.tag;

        // 2. Timeout
        if (norm.contains("timeout") || norm.contains("time out")) {
            String toSide = matchedSide.isEmpty() ? game.possession : matchedSide;
            return new ParsedCommand(
                    ActionType.TIMEOUT, raw, toSide, "", 0, false,
                    false, false, false, false, false, false, false, null);
        }

        // 3. Pending PAT or explicit Extra Point / 2-Pt Conversion call
        if (norm.contains("extra point") || norm.contains("two point") || norm.contains("2 point")
                || norm.contains("conversion") || norm.contains("pat ")
                || (game.pendingPatSide != null
                        && (norm.contains("kick good") || norm.contains("no good")
                                || norm.contains("missed") || norm.equals("good")))) {
            boolean defRet = norm.contains("defensive") || norm.contains("return");
            boolean noGood = norm.contains("no good") || norm.contains("miss")
                    || norm.contains("fail") || norm.contains("blocked") || norm.contains("stopped");
            boolean twoPt = norm.contains("two") || norm.contains("2");
            return new ParsedCommand(
                    ActionType.PAT_CHOICE, raw, matchedSide, pTag, 0, false,
                    twoPt, !noGood, defRet, false, false, false, false, null);
        }

        // 4. Pick-Six / Interception / Fumble / Punt turnovers
        if (norm.contains("pick six") || norm.contains("pick 6")
                || (norm.contains("interception") && norm.contains("touchdown"))) {
            String defSide = "away".equals(game.possession) ? "home" : "away";
            String side = matchedSide.isEmpty() ? defSide : matchedSide;
            return new ParsedCommand(
                    ActionType.TURNOVER, raw, side, pTag, 0, false,
                    false, false, false, true, true, false, false, null);
        }
        if (norm.contains("interception") || norm.contains("intercepted") || norm.equals("pick")) {
            return new ParsedCommand(
                    ActionType.TURNOVER, raw, matchedSide, pTag, 0, false,
                    false, false, false, true, false, false, false, null);
        }
        if (norm.contains("fumble")) {
            return new ParsedCommand(
                    ActionType.TURNOVER, raw, matchedSide, pTag, 0, false,
                    false, false, false, false, false, false, false, null);
        }
        if (norm.contains("punt")) {
            int puntYds = extractPrimaryYards(norm, pTag, 35);
            return new ParsedCommand(
                    ActionType.TURNOVER, raw, matchedSide, pTag, Math.max(10, puntYds), false,
                    false, false, false, false, false, true, false, null);
        }

        // 5. Touchdown / Field Goal / Safety
        if (norm.contains("touchdown") || norm.equals("td") || norm.startsWith("td ") || norm.endsWith(" td")) {
            String side = matchedSide.isEmpty() ? game.possession : matchedSide;
            return new ParsedCommand(
                    ActionType.TOUCHDOWN, raw, side, pTag, 0, false,
                    false, false, false, false, false, false, false, null);
        }
        if (norm.contains("field goal")) {
            if (norm.contains("no good") || norm.contains("miss") || norm.contains("blocked")) {
                // Missed FG turns ball over on downs / spot!
                return new ParsedCommand(
                        ActionType.TURNOVER, raw, matchedSide, pTag, 0, false,
                        false, false, false, false, false, false, false, null);
            }
            String side = matchedSide.isEmpty() ? game.possession : matchedSide;
            return new ParsedCommand(
                    ActionType.FIELD_GOAL, raw, side, pTag, 0, false,
                    false, false, false, false, false, false, false, null);
        }
        if (norm.contains("safety")) {
            String defSide = "away".equals(game.possession) ? "home" : "away";
            String side = matchedSide.isEmpty() ? defSide : matchedSide;
            return new ParsedCommand(
                    ActionType.SAFETY, raw, side, pTag, 0, false,
                    false, false, false, false, false, false, false, null);
        }

        // 6. Official Penalty Flag voice matching
        FootballRulesEngine.PenaltyRule matchedPenalty = matchSpokenPenalty(norm, lvl);
        if (matchedPenalty != null) {
            return new ParsedCommand(
                    ActionType.PENALTY, raw, matchedSide, pTag, 0, false,
                    false, false, false, false, false, false, false, matchedPenalty);
        }

        // 7. Incomplete Pass / Spike
        if (norm.contains("incomplete") || norm.contains("dropped pass") || norm.contains("spike")) {
            return new ParsedCommand(
                    ActionType.INCOMPLETE_PASS, raw, matchedSide, pTag, 0, true,
                    false, false, false, false, false, false, false, null);
        }

        // 8. Explicit First Down without yardage
        boolean oob = norm.contains("out of bounds") || norm.contains("sideline");
        Integer extractedYards = extractOptionalYards(norm, pTag);
        if ((norm.contains("first down") || norm.contains("1st down")) && extractedYards == null) {
            return new ParsedCommand(
                    ActionType.FIRST_DOWN, raw, matchedSide, pTag, 0, oob,
                    false, false, false, false, false, false, false, null);
        }

        // 9. Yardage gains, losses, sacks, runs, completions & out-of-bounds plays
        boolean isNegative = norm.contains("loss") || norm.contains("minus")
                || norm.contains("sack") || norm.contains("tackle for loss")
                || norm.contains("backed up");
        if (extractedYards != null || isNegative || oob
                || norm.contains("gain") || norm.contains("yard")
                || norm.contains("run") || norm.contains("pass") || norm.contains("catch")) {
            int yds = (extractedYards != null) ? Math.abs(extractedYards.intValue()) : (isNegative ? 5 : 0);
            int signed = isNegative ? -yds : yds;
            return new ParsedCommand(
                    ActionType.YARDAGE_PLAY, raw, matchedSide, pTag, signed, oob,
                    false, false, false, false, false, false, false, null);
        }

        return simple(ActionType.UNKNOWN, raw);
    }

    private static ParsedCommand simple(ActionType type, String raw) {
        return new ParsedCommand(
                type, raw, "", "", 0, false,
                false, false, false, false, false, false, false, null);
    }

    private static String matchSpokenTeamSide(String norm, GameState game) {
        String awayLower = game.awayName.toLowerCase(Locale.US).trim();
        String homeLower = game.homeName.toLowerCase(Locale.US).trim();
        if (!awayLower.isEmpty() && norm.contains(awayLower)) return "away";
        if (!homeLower.isEmpty() && norm.contains(homeLower)) return "home";
        for (String tok : awayLower.split("\\s+")) {
            if (tok.length() >= 3 && norm.contains(tok)) return "away";
        }
        for (String tok : homeLower.split("\\s+")) {
            if (tok.length() >= 3 && norm.contains(tok)) return "home";
        }
        if (norm.contains("away team") || norm.endsWith(" away")) return "away";
        if (norm.contains("home team") || norm.endsWith(" home")) return "home";
        return "";
    }

    private static final class PlayerMatch {
        final String tag;
        final String inferredSide;
        PlayerMatch(String tag, String inferredSide) {
            this.tag = tag;
            this.inferredSide = inferredSide;
        }
    }

    private static PlayerMatch matchSpokenPlayer(
            String norm,
            String preferredSide,
            String currentPossession,
            List<GameState.RosterPlayer> familyPlayers,
            Map<String, List<GameState.RosterPlayer>> loadedRosters) {
        String jerseySpoken = "";
        Matcher jm = JERSEY_PATTERN.matcher(norm);
        if (jm.find()) {
            jerseySpoken = jm.group(1);
        }

        // Check family athletes first
        if (familyPlayers != null) {
            for (GameState.RosterPlayer fp : familyPlayers) {
                if (!jerseySpoken.isEmpty() && jerseySpoken.equals(fp.jersey)) {
                    return new PlayerMatch(fp.displayTag(), "");
                }
                if (matchesAthleteName(norm, fp.name)) {
                    return new PlayerMatch(fp.displayTag(), "");
                }
            }
        }

        // Check loaded NFL / College rosters (preferred side / possession first, then other side)
        if (loadedRosters != null) {
            String firstSide = !preferredSide.isEmpty() ? preferredSide : currentPossession;
            String secondSide = "away".equals(firstSide) ? "home" : "away";
            String[] order = {firstSide, secondSide};
            for (String side : order) {
                List<GameState.RosterPlayer> roster = loadedRosters.get(side);
                if (roster == null) continue;
                for (GameState.RosterPlayer rp : roster) {
                    if (!jerseySpoken.isEmpty() && jerseySpoken.equals(rp.jersey)) {
                        return new PlayerMatch(rp.displayTag(), side);
                    }
                    if (matchesAthleteName(norm, rp.name)) {
                        return new PlayerMatch(rp.displayTag(), side);
                    }
                }
            }
        }

        if (!jerseySpoken.isEmpty()) {
            return new PlayerMatch("#" + jerseySpoken, "");
        }
        return new PlayerMatch("", "");
    }

    private static boolean matchesAthleteName(String norm, String fullName) {
        if (fullName == null || fullName.trim().isEmpty()) return false;
        String clean = fullName.toLowerCase(Locale.US).trim();
        if (clean.length() >= 3 && norm.contains(clean)) return true;
        String[] parts = clean.split("\\s+");
        for (String p : parts) {
            if (p.length() >= 4 && !p.equals("pass") && !p.equals("rush")
                    && !p.equals("kick") && !p.equals("down") && norm.contains(p)) {
                return true;
            }
        }
        return false;
    }

    private static FootballRulesEngine.PenaltyRule matchSpokenPenalty(
            String norm, FootballRulesEngine.LevelSpec lvl) {
        if (lvl == null || lvl.penalties == null) return null;
        boolean mentionsFlagWord = norm.contains("flag") || norm.contains("penalty")
                || norm.contains("foul");
        boolean forceDefense = norm.contains("on defense") || norm.contains("defensive");
        boolean forceOffense = norm.contains("on offense") || norm.contains("offensive");

        String keyword = "";
        if (norm.contains("false start")) keyword = "false start";
        else if (norm.contains("offside") || norm.contains("encroachment") || norm.contains("neutral zone")) keyword = "offside";
        else if (norm.contains("delay of game")) keyword = "delay";
        else if (norm.contains("pass interference") || norm.contains("dpi") || norm.contains("opi")) keyword = "interference";
        else if (norm.contains("flag guarding")) keyword = "flag guarding";
        else if (norm.contains("illegal rush")) keyword = "rush";
        else if (norm.contains("holding")) keyword = "holding";
        else if (norm.contains("facemask") || norm.contains("face mask")) keyword = "face";
        else if (norm.contains("roughing") || norm.contains("unnecessary") || norm.contains("personal foul") || norm.contains("horse collar")) keyword = "rough";
        else if (norm.contains("unsportsmanlike") || norm.contains("taunting")) keyword = "unsportsmanlike";
        else if (norm.contains("intentional grounding")) keyword = "grounding";
        else if (norm.contains("illegal contact")) keyword = "contact";
        else if (norm.contains("illegal shift") || norm.contains("illegal motion") || norm.contains("illegal formation")) keyword = "illegal";

        if (keyword.isEmpty() && !mentionsFlagWord) return null;

        FootballRulesEngine.PenaltyRule fallback = null;
        for (FootballRulesEngine.PenaltyRule r : lvl.penalties) {
            String rn = r.name.toLowerCase(Locale.US);
            if (!keyword.isEmpty() && rn.contains(keyword)) {
                if (forceDefense && "defense".equals(r.against)) return r;
                if (forceOffense && "offense".equals(r.against)) return r;
                if (fallback == null) fallback = r;
            }
        }
        return fallback;
    }

    private static int extractPrimaryYards(String norm, String playerTag, int defaultVal) {
        Integer opt = extractOptionalYards(norm, playerTag);
        return (opt != null) ? opt.intValue() : defaultVal;
    }

    private static Integer extractOptionalYards(String norm, String playerTag) {
        // Strip spoken jersey phrase ("number 12") first so jersey # isn't confused with yards
        String cleaned = JERSEY_PATTERN.matcher(norm).replaceAll(" ");
        if (playerTag != null && playerTag.startsWith("#")) {
            Matcher pm = Pattern.compile("^#(\\d+)").matcher(playerTag);
            if (pm.find()) {
                cleaned = cleaned.replaceFirst("\\b" + pm.group(1) + "\\b", " ");
            }
        }
        Matcher m = DIGIT_PATTERN.matcher(cleaned);
        if (m.find()) {
            try {
                return Integer.valueOf(Integer.parseInt(m.group(1)));
            } catch (NumberFormatException ignored) {
            }
        }
        return null;
    }

    private static String normalizeWordsAndNumbers(String s) {
        String[][] map = {
            {"zero", "0"}, {"one", "1"}, {"two", "2"}, {"three", "3"}, {"four", "4"},
            {"five", "5"}, {"six", "6"}, {"seven", "7"}, {"eight", "8"}, {"nine", "9"},
            {"ten", "10"}, {"eleven", "11"}, {"twelve", "12"}, {"thirteen", "13"},
            {"fourteen", "14"}, {"fifteen", "15"}, {"sixteen", "16"}, {"seventeen", "17"},
            {"eighteen", "18"}, {"nineteen", "19"}, {"twenty five", "25"},
            {"thirty five", "35"}, {"forty five", "45"}, {"twenty", "20"},
            {"thirty", "30"}, {"forty", "40"}, {"fifty", "50"}
        };
        String out = " " + s + " ";
        for (String[] pair : map) {
            out = out.replaceAll("\\b" + pair[0] + "\\b", pair[1]);
        }
        return out.trim();
    }
}
