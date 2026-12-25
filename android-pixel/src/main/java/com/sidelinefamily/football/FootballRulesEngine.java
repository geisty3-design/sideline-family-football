package com.sidelinefamily.football;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Complete native rulebook, scoring, play/pass clock, overtime, and penalty enforcement catalog
 * across all 12 levels of American Football (Youth Flag to Pro NFL).
 */
public final class FootballRulesEngine {

    public static final class ScorePlay {
        public final String id;
        public final String label;
        public final int points;
        public final boolean isTD;
        public final String note;

        public ScorePlay(String id, String label, int points, boolean isTD, String note) {
            this.id = id;
            this.label = label;
            this.points = points;
            this.isTD = isTD;
            this.note = note;
        }
    }

    public static final class PatChoice {
        public final String id;
        public final String label;
        public final int points;
        public final boolean disallowFrom2OT;

        public PatChoice(String id, String label, int points, boolean disallowFrom2OT) {
            this.id = id;
            this.label = label;
            this.points = points;
            this.disallowFrom2OT = disallowFrom2OT;
        }
    }

    public static final class ClockPreset {
        public final String label;
        public final int seconds;
        public final boolean tenths;

        public ClockPreset(String label, int seconds, boolean tenths) {
            this.label = label;
            this.seconds = seconds;
            this.tenths = tenths;
        }
    }

    public static final class PenaltyRule {
        public final String id;
        public final String name;
        public final String against; // "offense" | "defense"
        public final int yards;
        public final boolean lossOfDown;
        public final boolean autoFirstDown;
        public final boolean isSpotFoul;
        public final boolean canBeEndzoneSafety;
        public final String ruleNote;

        public PenaltyRule(
                String id,
                String name,
                String against,
                int yards,
                boolean lossOfDown,
                boolean autoFirstDown,
                boolean isSpotFoul,
                boolean canBeEndzoneSafety,
                String ruleNote) {
            this.id = id;
            this.name = name;
            this.against = against;
            this.yards = yards;
            this.lossOfDown = lossOfDown;
            this.autoFirstDown = autoFirstDown;
            this.isSpotFoul = isSpotFoul;
            this.canBeEndzoneSafety = canBeEndzoneSafety;
            this.ruleNote = ruleNote;
        }
    }

    public static final class LevelSpec {
        public final String id;
        public final String shortName;
        public final String subLabel;
        public final String fullName;
        public final String periodType; // "Half" | "Quarter"
        public final int totalPeriods;
        public final int periodMinutes;
        public final int fieldLength;
        public final int defaultStartYard;
        public final boolean noRunZones;
        public final int rushLineYards;
        public final String firstDownMode; // "midfield" | "yards_10" | "yards_15"
        public final int timeoutsPerHalf;
        public final int mercyDiff;
        public final String otMode; // "flag_shootout" | "olympic_flag" | "kansas_10" | "ncaa" | "nfl" | "sudden_death"
        public final int otSpotFromGoal;
        public final String otTitle;
        public final String otSummary;
        public final List<ClockPreset> clockPresets;
        public final List<ScorePlay> scoringPlays;
        public final List<PatChoice> patChoices;
        public final List<String> highlights;
        public final List<PenaltyRule> penalties;
        public final List<String> familyNotes;

        public LevelSpec(
                String id,
                String shortName,
                String subLabel,
                String fullName,
                String periodType,
                int totalPeriods,
                int periodMinutes,
                int fieldLength,
                int defaultStartYard,
                boolean noRunZones,
                int rushLineYards,
                String firstDownMode,
                int timeoutsPerHalf,
                int mercyDiff,
                String otMode,
                int otSpotFromGoal,
                String otTitle,
                String otSummary,
                List<ClockPreset> clockPresets,
                List<ScorePlay> scoringPlays,
                List<PatChoice> patChoices,
                List<String> highlights,
                List<PenaltyRule> penalties,
                List<String> familyNotes) {
            this.id = id;
            this.shortName = shortName;
            this.subLabel = subLabel;
            this.fullName = fullName;
            this.periodType = periodType;
            this.totalPeriods = totalPeriods;
            this.periodMinutes = periodMinutes;
            this.fieldLength = fieldLength;
            this.defaultStartYard = defaultStartYard;
            this.noRunZones = noRunZones;
            this.rushLineYards = rushLineYards;
            this.firstDownMode = firstDownMode;
            this.timeoutsPerHalf = timeoutsPerHalf;
            this.mercyDiff = mercyDiff;
            this.otMode = otMode;
            this.otSpotFromGoal = otSpotFromGoal;
            this.otTitle = otTitle;
            this.otSummary = otSummary;
            this.clockPresets = Collections.unmodifiableList(clockPresets);
            this.scoringPlays = Collections.unmodifiableList(scoringPlays);
            this.patChoices = Collections.unmodifiableList(patChoices);
            this.highlights = Collections.unmodifiableList(highlights);
            this.penalties = Collections.unmodifiableList(penalties);
            this.familyNotes = Collections.unmodifiableList(familyNotes);
        }
    }

    private static final List<LevelSpec> LEVELS = buildAllLevels();
    private static final java.util.Map<String, LevelSpec> OVERRIDDEN_SPECS =
            new java.util.concurrent.ConcurrentHashMap<>();

    public static List<LevelSpec> getAllLevels() {
        return LEVELS;
    }

    public static LevelSpec getBaseLevelById(String id) {
        if (id != null) {
            for (LevelSpec spec : LEVELS) {
                if (spec.id.equals(id)) {
                    return spec;
                }
            }
        }
        return LEVELS.get(0);
    }

    public static void setOverriddenSpec(String id, LevelSpec customSpec) {
        if (id == null) return;
        if (customSpec == null) {
            OVERRIDDEN_SPECS.remove(id);
        } else {
            OVERRIDDEN_SPECS.put(id, customSpec);
        }
    }

    public static void clearAllOverriddenSpecs() {
        OVERRIDDEN_SPECS.clear();
    }

    public static boolean hasOverride(String id) {
        return id != null && OVERRIDDEN_SPECS.containsKey(id);
    }

    public static LevelSpec getLevelById(String id) {
        if (id != null) {
            LevelSpec ov = OVERRIDDEN_SPECS.get(id);
            if (ov != null) return ov;
            for (LevelSpec spec : LEVELS) {
                if (spec.id.equals(id)) {
                    return spec;
                }
            }
        }
        return LEVELS.get(0);
    }

    private static List<PenaltyRule> flagPenalties() {
        return Arrays.asList(
                new PenaltyRule("flag_guard", "Flag Guarding", "offense", 5, true, false, false, false,
                        "Runner shields flags with hand, arm, or ball (-5 yds & Loss of Down)."),
                new PenaltyRule("illegal_pass", "Illegal Forward Pass / 7s Expired", "offense", 5, true, false, false, false,
                        "QB crosses LOS before throw or 7-sec pass timer expires (-5 yds & Loss of Down)."),
                new PenaltyRule("no_run_rush", "Run Play Inside No-Run Zone", "offense", 5, true, false, false, false,
                        "Handoff/run inside 5 yds of midfield or goal line (-5 yds & Loss of Down)."),
                new PenaltyRule("flag_block", "Blocking / Screening / Charging", "offense", 10, true, false, false, false,
                        "Moving screen, stiff-arm, or physical block in non-contact flag (-10 yds & Loss of Down)."),
                new PenaltyRule("flag_false_start", "False Start / Offside (Offense)", "offense", 5, false, false, false, false,
                        "Dead-ball movement before snap (-5 yds, replay down)."),
                new PenaltyRule("illegal_blitz", "Illegal Rush (Inside 7-Yd Marker)", "defense", 5, false, true, false, false,
                        "Defender rushes QB from closer than 7 yards at snap (+5 yds & Auto 1st Down)."),
                new PenaltyRule("def_holding", "Defensive Holding / Tackling Runner", "defense", 10, false, true, false, false,
                        "Pulling jersey/shorts or tackling instead of pulling flag (+10 yds & Auto 1st Down)."),
                new PenaltyRule("def_pi", "Defensive Pass Interference", "defense", 10, false, true, false, false,
                        "Contacting receiver before ball arrives (+10 yds & Auto 1st Down)."),
                new PenaltyRule("early_pull", "Illegal Early Flag Pull", "defense", 5, false, true, false, false,
                        "Pulling receiver's flag before they catch the football (+5 yds & Auto 1st Down).")
        );
    }

    private static List<PenaltyRule> nfhsTacklePenalties() {
        return Arrays.asList(
                new PenaltyRule("false_start", "False Start / Illegal Formation", "offense", 5, false, false, false, false,
                        "Dead-ball movement or <7 players on line (-5 yds, replay down)."),
                new PenaltyRule("delay_game", "Delay of Game", "offense", 5, false, false, false, false,
                        "Play clock expired before snap (-5 yds, replay down)."),
                new PenaltyRule("off_holding", "Offensive Holding", "offense", 10, false, false, false, true,
                        "Grabbing/restraining defender (-10 yds; Safety +2 if in own endzone)."),
                new PenaltyRule("block_back", "Illegal Block in the Back", "offense", 10, false, false, false, false,
                        "Contacting opponent from behind above waist (-10 yds)."),
                new PenaltyRule("grounding", "Intentional Grounding", "offense", 5, true, false, false, true,
                        "Throwing ball away under pressure with no receiver (-5 yds & Loss of Down, or Safety in endzone)."),
                new PenaltyRule("off_pi", "Offensive Pass Interference", "offense", 15, false, false, false, false,
                        "NFHS/College OPI push-off or pick downfield (-15 yds)."),
                new PenaltyRule("encroach", "Encroachment / Offside (Defense)", "defense", 5, false, false, false, false,
                        "Crossing neutral zone before snap (+5 yds, repeat down unless >= yards to go)."),
                new PenaltyRule("def_hold", "Defensive Holding", "defense", 10, false, false, false, false,
                        "NFHS Defensive Holding (+10 yds; 1st down if >= yards to go)."),
                new PenaltyRule("hs_dpi", "Defensive Pass Interference", "defense", 15, false, false, false, false,
                        "NFHS DPI (+15 yds; College adds Auto 1st Down)."),
                new PenaltyRule("facemask", "Face Mask / Horse-Collar / Roughing", "defense", 15, false, true, false, false,
                        "Personal foul grabbing facemask/collar or roughing QB (+15 yds & Auto 1st Down)."),
                new PenaltyRule("unsportsmanlike", "Unsportsmanlike Conduct", "defense", 15, false, true, false, false,
                        "Taunting or sideline misconduct (+15 yds & Auto 1st Down).")
        );
    }

    private static List<PenaltyRule> ncaaPenalties() {
        return Arrays.asList(
                new PenaltyRule("false_start", "False Start / Delay of Game", "offense", 5, false, false, false, false,
                        "Pre-snap movement or 40s/25s play clock violation (-5 yds)."),
                new PenaltyRule("off_holding", "Offensive Holding", "offense", 10, false, false, false, true,
                        "Restraining defender (-10 yds; Safety +2 if committed in own endzone)."),
                new PenaltyRule("grounding", "Intentional Grounding", "offense", 10, true, false, false, true,
                        "Throwing ball away inside tackle box (-10 yds & Loss of Down, or Safety in endzone)."),
                new PenaltyRule("ncaa_opi", "Offensive Pass Interference", "offense", 15, false, false, false, false,
                        "Downfield pick or push-off (-15 yds, replay down)."),
                new PenaltyRule("def_offside", "Offside / Neutral Zone Infraction", "defense", 5, false, false, false, false,
                        "Defender in neutral zone at snap (+5 yds)."),
                new PenaltyRule("ncaa_def_hold", "Defensive Holding", "defense", 10, false, true, false, false,
                        "NCAA Defensive Holding (+10 yds & Auto 1st Down)."),
                new PenaltyRule("ncaa_dpi", "Defensive Pass Interference (15-Yd Cap)", "defense", 15, false, true, false, false,
                        "NCAA DPI (+15 yds max, or spot if <15 yds, & Auto 1st Down)."),
                new PenaltyRule("targeting", "Targeting / Roughing the Passer", "defense", 15, false, true, false, false,
                        "Forcible crown/head-neck contact or late QB hit (+15 yds & Auto 1st Down).")
        );
    }

    private static List<PenaltyRule> nflPenalties() {
        return Arrays.asList(
                new PenaltyRule("nfl_false_start", "False Start / Delay / Illegal Shift", "offense", 5, false, false, false, false,
                        "Pre-snap movement or 40s play clock expiration (-5 yds)."),
                new PenaltyRule("nfl_off_hold", "Offensive Holding", "offense", 10, false, false, false, true,
                        "Grabbing defender (-10 yds; Safety +2 if in own endzone)."),
                new PenaltyRule("nfl_opi", "Offensive Pass Interference", "offense", 10, false, false, false, false,
                        "NFL OPI is 10 yards (vs 15 in HS/College), replay down."),
                new PenaltyRule("nfl_grounding", "Intentional Grounding", "offense", 10, true, false, false, true,
                        "Inside pocket with no receiver (-10 yds/spot & Loss of Down, or Safety in endzone)."),
                new PenaltyRule("nfl_offside", "Offside / Neutral Zone / Encroachment", "defense", 5, false, false, false, false,
                        "Crossing neutral zone prior to snap (+5 yds)."),
                new PenaltyRule("nfl_illegal_contact", "Illegal Contact / Defensive Holding", "defense", 5, false, true, false, false,
                        "Contacting receiver >5 yds downfield or holding (+5 yds & Auto 1st Down)."),
                new PenaltyRule("nfl_dpi_spot", "Defensive Pass Interference (Spot Foul)", "defense", 18, false, true, true, false,
                        "NFL DPI places ball at exact Spot of Foul (1-yd line if in endzone) & Auto 1st Down!"),
                new PenaltyRule("nfl_roughing", "Roughing Passer / Hip-Drop / Facemask", "defense", 15, false, true, false, false,
                        "Personal foul tackle or QB hit (+15 yds & Auto 1st Down).")
        );
    }

    private static List<PenaltyRule> bayflFlagPenalties() {
        return Arrays.asList(
                new PenaltyRule("bayfl_flag_offside", "Blatant / Repeated Offside (BAYFL Flag)", "defense", 5, false, false, false, false,
                        "BAYFL Flag Rule M/N: Blatant or repeated offsides (defenders must stay 5 yds off LOS) = +5 yds."),
                new PenaltyRule("bayfl_flag_roughness", "Tackling / Stiff-Arm / Leaving Feet / Block Below Waist", "defense", 10, false, true, false, false,
                        "BAYFL Flag Rule M/N: Physical tackle, tripping, leaving feet, or roughing passer = +10 yds (2nd warning -> player removal)."),
                new PenaltyRule("bayfl_flag_off_rough", "Offensive Stiff-Arm / Forearm / Diving / Tackle Block", "offense", 10, true, false, false, false,
                        "BAYFL Flag Rule M/N/W: Ball carrier leaving feet, stiff-arming, or traditional tackle-style block = -10 yds & Loss of Down."),
                new PenaltyRule("bayfl_flag_2td_cap", "2-TD-Per-Half Player Violation (BAYFL Rule BB)", "offense", 0, true, false, false, false,
                        "BAYFL Flag Rule BB: Player with 2 TDs in current half carried/caught past LOS — yardage wiped & Loss of Down!"),
                new PenaltyRule("bayfl_flag_screen_off", "Illegal Screen Block / Hand-Slap (2nd Offense - Off)", "offense", 0, true, false, false, false,
                        "BAYFL Flag Rules O & R: Outstretched arms/shoving on block or slapping defender hands after warning = Loss of Down."),
                new PenaltyRule("bayfl_flag_screen_def", "Running Through Blocker / Push OOB (2nd Offense - Def)", "defense", 5, false, true, false, false,
                        "BAYFL Flag Rules O & R: Pushing runner out of bounds instead of grabbing flag after warning = Automatic 1st Down."),
                new PenaltyRule("bayfl_flag_delay", "Continuous Play Delay (>35–45s After Warning)", "offense", 0, true, false, false, false,
                        "BAYFL Flag Rule U: Offense has 30s once spotted; continual >35–45s delay after coach discussion = Loss of Down."),
                new PenaltyRule("bayfl_flag_dpi", "Defensive Pass Interference (Spot Foul)", "defense", 10, false, true, true, false,
                        "BAYFL Flag Rule W.g: Contact deterring receiver catch = Possession & Auto 1st Down at Spot of Foul.")
        );
    }

    private static List<PenaltyRule> bayflTacklePenalties(boolean blitzAllowed) {
        List<PenaltyRule> list = new ArrayList<>();
        if (!blitzAllowed) {
            list.add(new PenaltyRule("bayfl_illegal_blitz", "Illegal Blitz + Coach Unsportsmanlike Warning", "defense", 15, false, true, false, false,
                    "BAYFL Mighty Mites & JV Mites Rule: Moving forward toward LOS prior to snap = +15 yds, Auto 1st Down & Head Coach Warning!"));
        }
        list.add(new PenaltyRule("bayfl_def_scheme", "Illegal Defensive Formation (>6 on LOS / LBs <3 Yds)", "defense", 5, false, false, false, false,
                "BAYFL Sec. 10: Max 6 on LOS & LBs 3+ yds back outside 10-yd line (9-2 allowed inside 10) = +5 yds Illegal Procedure."));
        list.add(new PenaltyRule("bayfl_delay_lod", "45s Play Clock Delay (2nd+ Violation = Loss of Down!)", "offense", 0, true, false, false, false,
                "BAYFL Sec. 9: 45s play clock with 5s ref warning — 1st violation is a warning; subsequent violations = Loss of Down!"));
        list.add(new PenaltyRule("piaa_false_start", "False Start / Illegal Motion / Shift", "offense", 5, false, false, false, false,
                "PIAA / NFHS pre-snap movement (-5 yds, replay down)."));
        list.add(new PenaltyRule("piaa_off_hold", "Offensive Holding / Illegal Block in Back", "offense", 10, false, false, false, true,
                "PIAA / NFHS 10-yard offensive holding penalty (Safety if committed in own endzone)."));
        list.add(new PenaltyRule("piaa_offside", "Encroachment / Offside", "defense", 5, false, false, false, false,
                "PIAA / NFHS dead-ball encroachment across neutral zone (+5 yds)."));
        list.add(new PenaltyRule("piaa_dpi", "Pass Interference (PIAA 15-Yard)", "defense", 15, false, true, false, false,
                "PIAA / NFHS Defensive Pass Interference (+15 yds, replay/1st down if beyond chains)."));
        list.add(new PenaltyRule("piaa_personal", "Facemask / Horse-Collar / Roughing / Unsportsmanlike", "defense", 15, false, true, false, false,
                "PIAA / NFHS major personal foul (+15 yds; 1st ejection = 1-week suspension, 2nd = season per BAYFL Art. XV)."));
        return list;
    }

    private static List<ScorePlay> bayflTackleScoringPlays() {
        return Arrays.asList(
                new ScorePlay("td", "Touchdown", 6, true, "BAYFL Sec. 3: +1 Run/Pass, +2 from 5-Yd, or +2 Kick!"),
                new ScorePlay("kick2", "Kicked PAT (+2)", 2, false, "BAYFL Sec. 3: Kicking PAT = 2 points"),
                new ScorePlay("try2_5yd", "5-Yd Run/Pass PAT (+2)", 2, false, "BAYFL Sec. 3: Run/Pass PAT from 5-yd line = 2 pts"),
                new ScorePlay("try1", "Run / Pass PAT (+1)", 1, false, "BAYFL Sec. 3: Standard Run/Pass PAT = 1 pt"),
                new ScorePlay("fg", "Field Goal", 3, false, "BAYFL Sec. 3: 3 points through uprights"),
                new ScorePlay("safety", "Safety", 2, false, "2 points to defense + free kick")
        );
    }

    private static List<PatChoice> bayflTacklePatChoices() {
        return Arrays.asList(
                new PatChoice("try1", "+1 Run/Pass PAT", 1, false),
                new PatChoice("try2_5yd", "+2 Run/Pass (5-Yd Line)", 2, false),
                new PatChoice("kick2", "+2 Kicked PAT", 2, false),
                new PatChoice("no_good", "No Good (0)", 0, false)
        );
    }

    private static List<LevelSpec> buildAllLevels() {
        List<LevelSpec> list = new ArrayList<>();

        // --- OFFICIAL BERKS AREA YOUTH FOOTBALL LEAGUE (BAYFL) DIVISIONS ---
        // BAYFL 1: Flag Football (8v8 • Under 7 prior to July 1)
        list.add(new LevelSpec(
                "bayfl_flag", "BAYFL Flag (8v8)", "U7 Jul 1 • Sat 9:30a",
                "BAYFL Flag Football (8v8 • 2026 Bylaws & Rules Handbook)",
                "Half", 2, 25, 80, 10, true, 5, "midfield", 2, 0,
                "flag_shootout", 5,
                "BAYFL Flag Friendly (No Playoffs/Trophies)",
                "BAYFL Flag emphasizes participation & fun (Rule HH). Optional untimed 5-yd (+1) or 12-yd (+2) shootout if desired.",
                Arrays.asList(new ClockPreset("30s Play", 30, false), new ClockPreset("40s TO", 40, false)),
                Arrays.asList(
                        new ScorePlay("td", "Touchdown", 6, true, "Max 2 TDs per player/half (Rule BB)!"),
                        new ScorePlay("pat1", "1-Pt Try (5-Yd)", 1, false, "BAYFL Rule H: 1-pt try from 5-yd line"),
                        new ScorePlay("pat2", "2-Pt Try (12-Yd)", 2, false, "BAYFL Rule H: 2-pt try from 12-yd line"),
                        new ScorePlay("safety", "Safety (+2)", 2, false, "BAYFL Rule V: +2 pts & ball on own 10")
                ),
                Arrays.asList(
                        new PatChoice("pat1", "+1 Pt (5-Yd Line)", 1, false),
                        new PatChoice("pat2", "+2 Pts (12-Yd Line)", 2, false),
                        new PatChoice("no_good", "No Good (0)", 0, false)
                ),
                Arrays.asList("Popper Flag Pull", "Interception", "Pass Breakup", "Screen Block"),
                bayflFlagPenalties(),
                Arrays.asList(
                        "Eligibility (2026 Art. VII): May not turn 7 prior to July 1st • Saturdays @ 9:30 AM • Mandatory soft-shell headgear & 14\"+ popper flags.",
                        "8v8 on an 80×30 yd field with 5-yd No-Run Zones at both endzones (5-yd line to goal). 5 on LOS (C & 2 Guards ineligible, 2 eligible TEs).",
                        "No Kickoffs & No Fumbles: Drives start on own 10-yd line (4 plays to cross Midfield 40, 4 plays to score). Fumbles stay with offense (loss of down); INTs are live!",
                        "Rule BB Player Cap: No player may score more than 2 Touchdowns per HALF (after 2 TDs in a half, cannot carry/catch past LOS — violation wipes gain & loses down).",
                        "Rule S Coach Punt: Automatic 30-yd punt (or half-distance to goal at/inside opponent's 40). Up to 3 coaches on field (10 yds away); defense aligns 5 yds off LOS (no blitzing)."
                )
        ));

        // BAYFL 2: Mighty Mites JV
        list.add(new LevelSpec(
                "bayfl_mighty_jv", "BAYFL Mighty Mites JV", "U9 Jul 1 • Sat 10:30a",
                "BAYFL Mighty Mites Junior Varsity (2026 Bylaws & Rules)",
                "Quarter", 4, 8, 100, 40, false, 0, "yards_10", 3, 22,
                "kansas_10", 10,
                "BAYFL JV Developmental (No Official Standings)",
                "JV games focus on development (min 6 plays per player, scores not reported to Secretary).",
                Arrays.asList(new ClockPreset("45s Play", 45, false), new ClockPreset("5s Warn", 5, false)),
                bayflTackleScoringPlays(),
                bayflTacklePatChoices(),
                Arrays.asList("Big Tackle", "1st Down Run", "Pass Completion", "Fumble Rec", "Interception"),
                bayflTacklePenalties(false),
                Arrays.asList(
                        "Eligibility (2026 Art. VII): May not turn 9 prior to July 1st • Saturdays @ 10:30 AM • Wilson K-2 or GST K-2 football.",
                        "Four 8-minute quarters (8-min halftime), 3 timeouts/half, 45-second play clock (5s ref warning; 1st delay = warning, 2nd+ = Loss of Down).",
                        "No Kickoffs in JV Mighty Mites: Game, 2nd Half, and all post-score drives start on the offense's own 40-yard line! 20-yd Walk-Off Punt option (outside opp 40) or no-rush punt.",
                        "2 Coaches permitted on field (5+ yds behind deepest player) • Minimum 6 plays per JV player (excluding special teams) • Varsity starters may not play JV skill positions.",
                        "Defense: Max 6 on LOS, LBs 3+ yds back (9-2 Goal Line inside 10). NO BLITZING (+15 yds & Coach Unsportsmanlike Warning). 22+ pt 2nd-half Mercy Clock (mandatory at 35+)."
                )
        ));

        // BAYFL 3: Mighty Mites Varsity
        list.add(new LevelSpec(
                "bayfl_mighty_varsity", "BAYFL Mighty Mites V", "U9 Jul 1 • Sun Varsity",
                "BAYFL Mighty Mites Varsity (2026 Bylaws & Rules)",
                "Quarter", 4, 8, 100, 40, false, 0, "yards_10", 3, 22,
                "kansas_10", 10,
                "PIAA 10-Yard Overtime (Playoffs & Championship ONLY)",
                "Regular season games may end in a Tie (1 standings pt). Playoffs & Championship use PIAA 10-yard overtime!",
                Arrays.asList(new ClockPreset("45s Play", 45, false), new ClockPreset("5s Warn", 5, false)),
                bayflTackleScoringPlays(),
                bayflTacklePatChoices(),
                Arrays.asList("Big Tackle", "1st Down Run", "Pass Completion", "Fumble Rec", "Interception"),
                bayflTacklePenalties(false),
                Arrays.asList(
                        "Eligibility (2026 Art. VII): May not turn 9 prior to July 1st • Sunday afternoon Varsity slate (follows Midgets & Mites) • Wilson K-2 / GST K-2 ball.",
                        "Kickoff starts 1st Half & 2nd Half, while ALL possessions after a score start automatically on the own 40-yard line (Art. III Sec. 4)!",
                        "2 Coaches permitted on field (5+ yds behind deepest player). Max 6 defenders on LOS, LBs 3+ yds back (9-2 Goal Line inside 10). NO BLITZING (15-yd foul + Coach Warning).",
                        "Scoring: TD = 6, Run/Pass PAT = +1, Run/Pass PAT from 5-yd line = +2, Kicked PAT = +2, FG = 3. Home team reports Varsity score within 12 hrs (Win=2, Tie=1, Loss=0)."
                )
        ));

        // BAYFL 4: Mites JV
        list.add(new LevelSpec(
                "bayfl_mites_jv", "BAYFL Mites JV", "U11 Jul 1 • Sat JV",
                "BAYFL Mites Junior Varsity (2026 Bylaws & Rules)",
                "Quarter", 4, 8, 100, 30, false, 0, "yards_10", 3, 22,
                "kansas_10", 10,
                "BAYFL JV Developmental (Min 6 Plays/Player)",
                "JV developmental division (scores not reported to BAYFL Secretary).",
                Arrays.asList(new ClockPreset("45s Play", 45, false), new ClockPreset("5s Warn", 5, false)),
                bayflTackleScoringPlays(),
                bayflTacklePatChoices(),
                Arrays.asList("Big Tackle / TFL", "1st Down", "Pass Breakup", "Fumble Rec", "Interception"),
                bayflTacklePenalties(false),
                Arrays.asList(
                        "Eligibility (2026 Art. VII): May not turn 11 prior to July 1st • Saturday JV game #2 (follows Mighty Mites JV) • Wilson K-2 / GST K-2 ball.",
                        "1 Coach permitted on field (5+ yds behind deepest player) • Minimum 6 plays per JV player (excluding special teams).",
                        "Kickoffs start each half and follow each score. Punting options: standard punt (NO defensive rush!), go for 1st down, or 20-yd Walk-Off Punt (outside opp 40).",
                        "Defense: Max 6 on LOS, LBs 3+ yds back (9-2 Goal Line inside 10). NO BLITZING at JV Mite level (15-yd penalty + Coach Warning)."
                )
        ));

        // BAYFL 5: Mites Varsity
        list.add(new LevelSpec(
                "bayfl_mites_varsity", "BAYFL Mites Varsity", "U11 Jul 1 • Sun Varsity",
                "BAYFL Mites Varsity (2026 Bylaws & Rules)",
                "Quarter", 4, 8, 100, 30, false, 0, "yards_10", 3, 22,
                "kansas_10", 10,
                "PIAA 10-Yard Overtime (Playoffs & Championship ONLY)",
                "Regular season games may end in a Tie (1 standings pt). Playoffs & Championship use PIAA 10-yard overtime!",
                Arrays.asList(new ClockPreset("45s Play", 45, false), new ClockPreset("5s Warn", 5, false)),
                bayflTackleScoringPlays(),
                bayflTacklePatChoices(),
                Arrays.asList("QB Sack / Blitz", "Big Tackle", "Pass TD / Grab", "Fumble Rec", "Interception"),
                bayflTacklePenalties(true),
                Arrays.asList(
                        "Eligibility (2026 Art. VII): May not turn 11 prior to July 1st • Sunday Varsity game #2 (follows Midgets) • Wilson K-2 / GST K-2 ball.",
                        "NO Coaches permitted on the field for Varsity Mites. BLITZING IS ALLOWED at Varsity Mites! (Max 6 on LOS outside 10-yd line; 9-2 Goal Line inside 10).",
                        "Full kickoffs to start halves & after scores. Four 8-min quarters, 45s play clock (1st delay = warning, 2nd+ = Loss of Down), 22-pt / 35-pt 2nd-half Mercy Clock."
                )
        ));

        // BAYFL 6: Midgets JV
        list.add(new LevelSpec(
                "bayfl_midgets_jv", "BAYFL Midgets JV", "U13 Jul 1 • No 8th Gr",
                "BAYFL Midgets Junior Varsity (2026 Bylaws & Rules)",
                "Quarter", 4, 8, 100, 30, false, 0, "yards_10", 3, 22,
                "kansas_10", 10,
                "BAYFL Midgets JV Developmental",
                "Min 6 non-special-teams plays per JV player; JV players with >50% Sunday Varsity snaps cannot play JV the next week.",
                Arrays.asList(new ClockPreset("45s Play", 45, false), new ClockPreset("5s Warn", 5, false)),
                bayflTackleScoringPlays(),
                bayflTacklePatChoices(),
                Arrays.asList("QB Sack", "Big Tackle / TFL", "Clutch Catch", "Fumble Rec", "Interception"),
                bayflTacklePenalties(true),
                Arrays.asList(
                        "Eligibility (2026 Art. VII): May not turn 13 prior to July 1st — 8th grade students are strictly INELIGIBLE regardless of age (and no dual Jr. High participation).",
                        "Football: Wilson GST TDJ (Leather or Composite) • NO Coaches on field • Blitzing ALLOWED • Max 6 on LOS (9-2 Goal Line inside 10).",
                        "Tweener Ejection Rule (2026 Art. XV Sec. 2): A 'Tweener' ejected from a Saturday JV game is suspended 7 consecutive days (ineligible until the following Sunday)."
                )
        ));

        // BAYFL 7: Midgets Varsity
        list.add(new LevelSpec(
                "bayfl_midgets_varsity", "BAYFL Midgets Varsity", "U13 • Sun 12:30p",
                "BAYFL Midgets Varsity (2026 Bylaws & Rules)",
                "Quarter", 4, 8, 100, 30, false, 0, "yards_10", 3, 22,
                "kansas_10", 10,
                "PIAA 10-Yard Overtime (Playoffs & Championship ONLY)",
                "Regular season ties earn 1 standings pt. Playoffs & Championship use PIAA 10-yard overtime!",
                Arrays.asList(new ClockPreset("45s Play", 45, false), new ClockPreset("5s Warn", 5, false)),
                bayflTackleScoringPlays(),
                bayflTacklePatChoices(),
                Arrays.asList("QB Sack", "Big Tackle / TFL", "Deep Pass", "Fumble Rec", "Interception"),
                bayflTacklePenalties(true),
                Arrays.asList(
                        "Eligibility (2026 Art. VII): May not turn 13 prior to July 1st — 8th grade students are strictly INELIGIBLE regardless of age • Opens Sunday Varsity triple-header @ 12:30 PM!",
                        "Football: Wilson GST TDJ (Leather or Composite) • NO Coaches on field • Blitzing ALLOWED • Max 6 on LOS outside 10-yd line (9-2 Goal Line inside 10).",
                        "Four 8-min quarters, 3 TO/half, 45s play clock (1st delay = warning, 2nd+ = Loss of Down), +2 Kicked PAT / +2 5-yd PAT / +1 Run-Pass PAT, 22-pt (35-pt mandatory) 2nd-half Mercy Clock."
                )
        ));

        // 1. Youth Flag (5v5)
        list.add(new LevelSpec(
                "youth_flag", "Youth Flag (5v5)", "Ages 5–14",
                "Youth Flag Football (NFL FLAG / USA Football 5v5)",
                "Half", 2, 20, 50, 5, true, 7, "midfield", 2, 28,
                "flag_shootout", 5,
                "NFL FLAG Overtime Conversion Shootout",
                "Alternating 1-play conversions from 5-yd (+1) or 10-yd (+2) line until broken (2-pt required from 3OT+).",
                Arrays.asList(new ClockPreset("7s Pass", 7, true), new ClockPreset("30s Play", 30, false)),
                Arrays.asList(
                        new ScorePlay("td", "Touchdown", 6, true, "Prompts 1pt (5-yd) or 2pt (10-yd) try"),
                        new ScorePlay("pat1", "1-Pt Try (5-Yd)", 1, false, "Pass-only inside No-Run Zone"),
                        new ScorePlay("pat2", "2-Pt Try (10-Yd)", 2, false, "Run or pass from 10-yd line"),
                        new ScorePlay("safety", "Safety / Def Return", 2, false, "Flag pull in own endzone / INT return")
                ),
                Arrays.asList(
                        new PatChoice("pat1", "+1 Pt (5-Yd Pass)", 1, false),
                        new PatChoice("pat2", "+2 Pts (10-Yd Try)", 2, false),
                        new PatChoice("def2", "Def INT Return (+2)", -2, false),
                        new PatChoice("no_good", "No Good (0)", 0, false)
                ),
                Arrays.asList("Flag Pull Stop", "7-Yd Blitz Sack", "Interception", "Big Catch"),
                flagPenalties(),
                Arrays.asList(
                        "Two 20-min running halves on a 50-yard field; starts at own 5, cross Midfield (25) for 1st down.",
                        "No-Run Zones within 5 yds of Midfield and each Goal Line (pass-only plays required).",
                        "QB has 7.0s to throw; defenders must rush from at least 7 yards behind LOS.",
                        "No kickoffs, punts, or field goals; conversions are +1 (5-yd pass) or +2 (10-yd run/pass)."
                )
        ));

        // 2. Olympic / Adult Flag
        list.add(new LevelSpec(
                "olympic_flag", "Olympic / Adult Flag", "IFAF / LA28",
                "Olympic & Adult Competitive 5v5 Flag (IFAF / LA28)",
                "Half", 2, 20, 50, 5, true, 7, "midfield", 2, 0,
                "olympic_flag", 5,
                "IFAF / LA28 Olympic Flag Overtime",
                "1OT: Alternating drives from Midfield or conversion shootouts; 2OT+: Mandatory 2-pt sudden death from 10-yd line.",
                Arrays.asList(new ClockPreset("7s Pass", 7, true), new ClockPreset("25s Play", 25, false)),
                Arrays.asList(
                        new ScorePlay("td", "Touchdown", 6, true, "Prompts IFAF 1pt or 2pt conversion"),
                        new ScorePlay("pat1", "1-Pt Try (5-Yd)", 1, false, "5-yard pass play"),
                        new ScorePlay("pat2", "2-Pt Try (10-Yd)", 2, false, "10-yard conversion"),
                        new ScorePlay("safety", "Safety / Def PAT", 2, false, "2 pts to defense")
                ),
                Arrays.asList(
                        new PatChoice("pat1", "+1 Pt (5-Yd)", 1, true),
                        new PatChoice("pat2", "+2 Pts (10-Yd)", 2, false),
                        new PatChoice("def2", "Def Return (+2)", -2, false),
                        new PatChoice("no_good", "No Good (0)", 0, false)
                ),
                Arrays.asList("Diving Flag Pull", "Blitz Sack", "Interception", "Toe-Tap Catch"),
                flagPenalties(),
                Arrays.asList(
                        "Official LA28 Olympic 5v5 format: 50-yd field + two 10-yd endzones, two 20-min halves.",
                        "Clock stops inside final 2:00 of each half on incompletions, out-of-bounds, and scores.",
                        "7.0s QB pass clock & 25s play clock; rusher starts 7 yards back."
                )
        ));

        // 3. Youth Tackle / Pee Wee
        list.add(new LevelSpec(
                "youth_tackle", "Youth Tackle / Pee Wee", "Ages 7–12",
                "Youth Tackle / Pee Wee (Pop Warner & AYF)",
                "Quarter", 4, 10, 100, 25, false, 0, "yards_10", 3, 28,
                "kansas_10", 10,
                "Youth 10-Yard Overtime Procedure",
                "Each team gets 4 downs from the opponent 10-yard line (+2 kicked PAT, +1 run/pass try).",
                Arrays.asList(new ClockPreset("35s Play", 35, false), new ClockPreset("25s Ref", 25, false)),
                Arrays.asList(
                        new ScorePlay("td", "Touchdown", 6, true, "Kicked PAT = +2 pts in Pee Wee!"),
                        new ScorePlay("kick2", "Kicked PAT (+2!)", 2, false, "Youth rule rewards kicking (+2)"),
                        new ScorePlay("try1", "Run / Pass Try (+1)", 1, false, "Run or pass conversion = +1"),
                        new ScorePlay("fg", "Field Goal", 3, false, "3 points through uprights"),
                        new ScorePlay("safety", "Safety", 2, false, "Tackled in own endzone")
                ),
                Arrays.asList(
                        new PatChoice("kick2", "Kicked PAT (+2 Youth Rule!)", 2, false),
                        new PatChoice("try1", "Run / Pass Try (+1)", 1, false),
                        new PatChoice("no_good", "No Good (0)", 0, false)
                ),
                Arrays.asList("Big Tackle / TFL", "QB Sack", "Fumble Recovery", "Interception", "Pancake Block"),
                nfhsTacklePenalties(),
                Arrays.asList(
                        "Pop Warner / AYF flip Extra Points: Kicked PAT = 2 points, Run/Pass Try = 1 point!",
                        "Four 10-minute quarters on a 100-yard field; 10 yards for a 1st down.",
                        "28+ point lead triggers automatic Running Clock / Lopsided Score sportsmanships alert."
                )
        ));

        // 4. 7v7 Passing League
        list.add(new LevelSpec(
                "passing_7v7", "7v7 Passing", "10U – HS",
                "7-on-7 Touch & Passing Tournament Football",
                "Half", 2, 15, 40, 1, false, 0, "yards_15", 1, 0,
                "flag_shootout", 10,
                "7v7 Sudden-Death Conversion Shootout",
                "Alternating 1-play conversions from 5-yd (+1) or 10-yd (+2) line; defensive stops earn points in standard regulation.",
                Arrays.asList(new ClockPreset("4.0s Sack", 4, true), new ClockPreset("25s Play", 25, false)),
                Arrays.asList(
                        new ScorePlay("td", "Touchdown", 6, true, "Prompts +1 (5-yd) or +2 (10-yd) try"),
                        new ScorePlay("pat1", "1-Pt Try (5-Yd)", 1, false, "5-yard pass conversion"),
                        new ScorePlay("pat2", "2-Pt Try (10-Yd)", 2, false, "10-yard pass conversion"),
                        new ScorePlay("int3", "Defense INT (+3)", 3, false, "Tournament points for interception"),
                        new ScorePlay("stop2", "4th-Down Stop (+2)", 2, false, "Defense earns +2 on turnover on downs")
                ),
                Arrays.asList(
                        new PatChoice("pat1", "+1 Pt (5-Yd)", 1, false),
                        new PatChoice("pat2", "+2 Pts (10-Yd)", 2, false),
                        new PatChoice("no_good", "Incomplete (0)", 0, false)
                ),
                Arrays.asList("4.0s Coverage Sack", "Pass Breakup", "One-Handed Catch"),
                flagPenalties(),
                Arrays.asList(
                        "One-way 40-yard passing field starting at the 40 going in; 15 yards per 1st down.",
                        "4.0-second QB release timer—holding ball at 4.0s is a coverage sack / loss of down.",
                        "Defense scores directly on 4th-down stops (+2) and Interceptions (+3)."
                )
        ));

        // 5. Middle School (11v11)
        list.add(new LevelSpec(
                "middle_school", "Middle School", "7th–8th Gr",
                "Middle School / Junior High Tackle (NFHS 11v11)",
                "Quarter", 4, 8, 100, 20, false, 0, "yards_10", 3, 30,
                "kansas_10", 10,
                "NFHS 10-Yard Line Overtime",
                "Each team gets 4 downs from the 10-yard line (line to gain is goal line) until a round ends untied.",
                Arrays.asList(new ClockPreset("40s Play", 40, false), new ClockPreset("25s Ready", 25, false)),
                Arrays.asList(
                        new ScorePlay("td", "Touchdown", 6, true, "Prompts +1 Kick or +2 Conversion"),
                        new ScorePlay("pat1", "PAT Kick (+1)", 1, false, "1-point placekick"),
                        new ScorePlay("pat2", "2-Pt Conversion", 2, false, "Run or pass from 3-yd line"),
                        new ScorePlay("fg", "Field Goal", 3, false, "3 points"),
                        new ScorePlay("safety", "Safety", 2, false, "2 points to defense")
                ),
                Arrays.asList(
                        new PatChoice("pat1", "PAT Kick (+1)", 1, false),
                        new PatChoice("pat2", "2-Pt Conversion (+2)", 2, false),
                        new PatChoice("no_good", "No Good / Blocked (0)", 0, false)
                ),
                Arrays.asList("QB Sack", "Interception", "Fumble Recovery", "4th-Down Stop"),
                nfhsTacklePenalties(),
                Arrays.asList(
                        "Four 8-minute quarters under NFHS Junior High rules; touchbacks start at the 20.",
                        "PAT tries are dead immediately if blocked or intercepted (no defensive 2-pt PAT returns in NFHS).",
                        "30+ point differential triggers running-clock mercy rule."
                )
        ));

        // 6. 6-Man High School
        list.add(new LevelSpec(
                "six_man", "6-Man Football", "80-Yd Field",
                "6-Man High School Football (UIL / State 6-Man)",
                "Quarter", 4, 10, 80, 20, false, 0, "yards_15", 3, 45,
                "kansas_10", 15,
                "6-Man 15-Yard Overtime Procedure",
                "Alternating 4-down possessions from the 15-yard line; 4-pt Field Goals and 2-pt Kicked PATs apply.",
                Arrays.asList(new ClockPreset("40s Play", 40, false), new ClockPreset("25s Ready", 25, false)),
                Arrays.asList(
                        new ScorePlay("td", "Touchdown", 6, true, "Prompts +2 Kick or +1 Run/Pass"),
                        new ScorePlay("fg4", "Field Goal (+4!)", 4, false, "6-Man Field Goals are worth 4 points!"),
                        new ScorePlay("kick2", "Kicked PAT (+2!)", 2, false, "Kicked PAT is worth 2 points"),
                        new ScorePlay("try1", "Run/Pass PAT (+1)", 1, false, "Run/pass try is worth 1 point"),
                        new ScorePlay("safety", "Safety", 2, false, "2 points")
                ),
                Arrays.asList(
                        new PatChoice("kick2", "Kicked PAT (+2 6-Man Rule!)", 2, false),
                        new PatChoice("try1", "Run / Pass Try (+1)", 1, false),
                        new PatChoice("no_good", "No Good (0)", 0, false)
                ),
                Arrays.asList("Open-Field Tackle", "Pitch & Pass", "QB Sack", "Interception"),
                nfhsTacklePenalties(),
                Arrays.asList(
                        "80×40-yard field, 15 yards required for a 1st down, and every player is an eligible receiver!",
                        "Ball must be pitched/exchanged behind LOS before crossing on a run; Field Goals = 4 pts, Kicked PAT = 2 pts.",
                        "45-point lead at halftime or anytime after ends the game immediately by 6-Man Mercy Rule."
                )
        ));

        // 7. 8-Man High School
        list.add(new LevelSpec(
                "eight_man", "8-Man Football", "80-Yd Field",
                "8-Man High School Football (NFHS 80-Yard Field)",
                "Quarter", 4, 12, 80, 20, false, 0, "yards_10", 3, 35,
                "kansas_10", 10,
                "NFHS 8-Man 10-Yard Overtime",
                "Alternating 4-down series from the 10-yard line until untied.",
                Arrays.asList(new ClockPreset("40s Play", 40, false), new ClockPreset("25s Ready", 25, false)),
                Arrays.asList(
                        new ScorePlay("td", "Touchdown", 6, true, "Prompts +1 Kick or +2 Try"),
                        new ScorePlay("pat1", "PAT Kick (+1)", 1, false, "1-point kick"),
                        new ScorePlay("pat2", "2-Pt Conversion", 2, false, "2-point run/pass"),
                        new ScorePlay("fg", "Field Goal", 3, false, "3 points"),
                        new ScorePlay("safety", "Safety", 2, false, "2 points")
                ),
                Arrays.asList(
                        new PatChoice("pat1", "PAT Kick (+1)", 1, false),
                        new PatChoice("pat2", "2-Pt Conversion (+2)", 2, false),
                        new PatChoice("no_good", "No Good (0)", 0, false)
                ),
                Arrays.asList("QB Sack", "Interception", "Fumble Recovery", "Goal-Line Stand"),
                nfhsTacklePenalties(),
                Arrays.asList(
                        "80×40-yard field with four 12-minute quarters and 10 yards for a 1st down.",
                        "At least 5 offensive players must be on the line of scrimmage at the snap.",
                        "35+ point second-half lead activates running clock."
                )
        ));

        // 8. High School Varsity (11v11)
        list.add(new LevelSpec(
                "high_school", "High School Varsity", "NFHS 11v11",
                "High School Varsity Tackle (NFHS 11v11)",
                "Quarter", 4, 12, 100, 20, false, 0, "yards_10", 3, 35,
                "kansas_10", 10,
                "NFHS Kansas Plan 10-Yard Overtime",
                "Each team gets 4 downs from the 10-yard line (no 1st downs possible; goal-to-go) until broken.",
                Arrays.asList(new ClockPreset("40s Play", 40, false), new ClockPreset("25s Ready", 25, false)),
                Arrays.asList(
                        new ScorePlay("td", "Touchdown", 6, true, "Prompts +1 Kick or +2 Try"),
                        new ScorePlay("pat1", "PAT Kick (+1)", 1, false, "Kick from 3-yd spot"),
                        new ScorePlay("pat2", "2-Pt Conversion", 2, false, "Run/pass from 3-yd line"),
                        new ScorePlay("fg", "Field Goal", 3, false, "3 points"),
                        new ScorePlay("safety", "Safety", 2, false, "2 points")
                ),
                Arrays.asList(
                        new PatChoice("pat1", "PAT Kick (+1)", 1, false),
                        new PatChoice("pat2", "2-Pt Conversion (+2)", 2, false),
                        new PatChoice("no_good", "No Good / Blocked (0)", 0, false)
                ),
                Arrays.asList("QB Sack", "Interception", "Forced Fumble", "Blocked Kick", "40+ Yd Bomb"),
                nfhsTacklePenalties(),
                Arrays.asList(
                        "Friday Night Lights NFHS Varsity: Four 12-min quarters, 100-yd field, 3 timeouts per half.",
                        "Clock pauses briefly on 1st downs until chains set; touchbacks come out to the 20.",
                        "Blocked PATs are blown dead immediately under NFHS rules (cannot be returned by defense)."
                )
        ));

        // 9. Arena / Indoor (8v8)
        list.add(new LevelSpec(
                "arena_indoor", "Arena / Indoor (8v8)", "50-Yd Turf",
                "Arena & Indoor Football (AFL / IFL 50-Yard Field)",
                "Quarter", 4, 15, 50, 5, false, 0, "yards_10", 3, 0,
                "kansas_10", 10,
                "Arena Guaranteed-Possession Overtime",
                "Each team gets a 4-down possession on the 50-yd indoor field; Drop-Kick +2/+4 scoring active.",
                Arrays.asList(new ClockPreset("25s Play", 25, false)),
                Arrays.asList(
                        new ScorePlay("td", "Touchdown", 6, true, "Prompts +1 Kick or +2 Run/Drop-Kick"),
                        new ScorePlay("fg4", "Drop-Kick FG (+4!)", 4, false, "Arena drop-kick FG = 4 points"),
                        new ScorePlay("fg3", "Placekick FG (+3)", 3, false, "Standard FG = 3 points"),
                        new ScorePlay("uno1", "Deuce / Uno Kickoff (+1/+2)", 2, false, "Kickoff through uprights"),
                        new ScorePlay("safety", "Safety / PAT Return", 2, false, "2 points")
                ),
                Arrays.asList(
                        new PatChoice("pat1", "Placekick PAT (+1)", 1, false),
                        new PatChoice("pat2", "2-Pt Try / Drop-Kick (+2)", 2, false),
                        new PatChoice("def2", "Def Net/PAT Return (+2)", -2, false),
                        new PatChoice("no_good", "No Good (0)", 0, false)
                ),
                Arrays.asList("Wall Tackle", "Rebound Net Catch", "QB Sack", "Interception"),
                nfhsTacklePenalties(),
                Arrays.asList(
                        "50-yard padded-wall indoor field, 8v8, four 15-min quarters, one receiver allowed in forward motion.",
                        "Drop-kick Field Goals earn 4 points and Drop-kick PATs earn 2 points; no punting allowed!"
                )
        ));

        // 10. College (NCAA)
        list.add(new LevelSpec(
                "college", "College (NCAA)", "FBS / FCS / D2 / D3",
                "College Football (NCAA D1 FBS/FCS, D2 & D3)",
                "Quarter", 4, 15, 100, 25, false, 0, "yards_10", 3, 0,
                "ncaa", 25,
                "Official NCAA Multi-Stage Overtime",
                "1OT: 25-yd line (+1 or +2). 2OT: 25-yd line (2-Pt Try REQUIRED!). 3OT+: Alternating 2-Pt shootout from 3-yd line!",
                Arrays.asList(new ClockPreset("40s Play", 40, false), new ClockPreset("25s Admin", 25, false)),
                Arrays.asList(
                        new ScorePlay("td", "Touchdown", 6, true, "Enforces 2OT+ mandatory 2-pt rule"),
                        new ScorePlay("pat1", "PAT Kick (+1)", 1, false, "1-point kick"),
                        new ScorePlay("pat2", "2-Pt Conversion", 2, false, "From 3-yd line (used in 3OT+ shootout)"),
                        new ScorePlay("fg", "Field Goal", 3, false, "3 points"),
                        new ScorePlay("safety", "Safety / Def 2-Pt PAT", 2, false, "Blocked kick / INT PAT return = +2")
                ),
                Arrays.asList(
                        new PatChoice("pat1", "PAT Kick (+1)", 1, true),
                        new PatChoice("pat2", "2-Pt Conversion (+2)", 2, false),
                        new PatChoice("def2", "Def PAT Return (+2)", -2, false),
                        new PatChoice("no_good", "No Good (0)", 0, false)
                ),
                Arrays.asList("QB Sack", "Interception", "4th-Down Stop", "1-Foot Inbounds Catch"),
                ncaaPenalties(),
                Arrays.asList(
                        "Four 15-min quarters with Two-Minute Timeout; clock runs on 1st downs outside final 2:00 of a half.",
                        "One foot inbounds completes a catch; DPI is capped at 15 yards (not a spot foul).",
                        "NCAA OT: 25-yd drives in 1OT & 2OT (2-pt required in 2OT), then alternating 2-pt plays from the 3 in 3OT+."
                )
        ));

        // 11. Backyard / Turkey Bowl
        list.add(new LevelSpec(
                "backyard", "Backyard / Park", "5-Mississippi",
                "Backyard / Family Park / Turkey Bowl Football",
                "Half", 2, 20, 50, 5, false, 0, "midfield", 2, 0,
                "sudden_death", 10,
                "Backyard Next-Score-Wins Overtime",
                "Sudden-death park overtime from the 10-yard line—first Touchdown or conversion wins!",
                Arrays.asList(new ClockPreset("5-Miss Rush", 5, true), new ClockPreset("7s All-Time QB", 7, true)),
                Arrays.asList(
                        new ScorePlay("td", "Touchdown", 6, true, "Prompts +1 (5 paces) or +2 (10 paces)"),
                        new ScorePlay("pat1", "1-Pt Try (Short)", 1, false, "5-pace conversion"),
                        new ScorePlay("pat2", "2-Pt Try (Long)", 2, false, "10-pace conversion"),
                        new ScorePlay("safety", "Safety / Pick-Six Bonus", 2, false, "2 points")
                ),
                Arrays.asList(
                        new PatChoice("pat1", "+1 Pt (5 Paces)", 1, false),
                        new PatChoice("pat2", "+2 Pts (10 Paces)", 2, false),
                        new PatChoice("no_good", "Incomplete (0)", 0, false)
                ),
                Arrays.asList("5-Mississippi Sack!", "Two-Hand Touch", "One-Handed Moss", "Interception"),
                flagPenalties(),
                Arrays.asList(
                        "Classic family Turkey Bowl rules: 5.0-second '5-Mississippi' pass-rush countdown built right into the clock!",
                        "Cross Midfield for a new set of 4 downs; two-hand touch above waist downs the runner."
                )
        ));

        // 12. Pro (NFL)
        list.add(new LevelSpec(
                "pro_nfl", "Pro (NFL)", "Sunday Rules",
                "Professional Gridiron (Official NFL Rules)",
                "Quarter", 4, 15, 100, 30, false, 0, "yards_10", 3, 0,
                "nfl", 70,
                "Official NFL Guaranteed-Possession Overtime",
                "10:00 OT clock: BOTH teams are guaranteed an offensive possession (even if first team scores a TD!), then sudden death.",
                Arrays.asList(new ClockPreset("40s Play", 40, false), new ClockPreset("25s Admin", 25, false)),
                Arrays.asList(
                        new ScorePlay("td", "Touchdown", 6, true, "Prompts 33-yd PAT Kick or 2-yd 2-Pt Try"),
                        new ScorePlay("pat1", "PAT Kick (33-Yd)", 1, false, "Snapped from 15-yard line"),
                        new ScorePlay("pat2", "2-Pt Conversion (2-Yd)", 2, false, "Run or pass from 2-yard line"),
                        new ScorePlay("fg", "Field Goal", 3, false, "3 points"),
                        new ScorePlay("safety", "Safety / Def PAT", 2, false, "2 points")
                ),
                Arrays.asList(
                        new PatChoice("pat1", "PAT Kick (+1 • 33-Yd)", 1, false),
                        new PatChoice("pat2", "2-Pt Try (+2 • 2-Yd)", 2, false),
                        new PatChoice("def2", "Def PAT Return (+2)", -2, false),
                        new PatChoice("no_good", "Missed / Blocked (0)", 0, false)
                ),
                Arrays.asList("QB Sack", "Interception", "Forced Fumble", "Two-Foot Toe-Tap", "50+ Yd FG"),
                nflPenalties(),
                Arrays.asList(
                        "Four 15-min quarters, Two-Minute Warning, Dynamic Kickoff touchback at the 30-yard line.",
                        "Two feet inbounds required for a catch; runner must be touched down by contact; DPI is a Spot Foul!",
                        "PAT kick is snapped from the 15 (33-yd kick) while 2-pt try is from the 2; both teams get an OT possession."
                )
        ));

        return Collections.unmodifiableList(list);
    }

    // =========================================================================
    // Wave 12 (v4.8.0): Shared 19-Division 4th-Down Decision Bot & Win-Prob Math
    // Shared across Native Android 18 Pixel Phone AND Standalone Pixel Watch 4!
    // =========================================================================
    public static final class FourthDownDecision {
        public final String tierLabel;
        public final String recommendedAction;
        public final double recommendedWp;
        public final String recommendedDetail;
        public final double goWp;
        public final int convProbPct;
        public final Double fgWp; // null when out of range or no-kicking division
        public final int fgDistance;
        public final int fgMakeProbPct;
        public final Double puntWp; // null when no-punt flag division
        public final String puntLabel;
        public final int avgNetPuntYds;
        public final Integer breakEvenPct; // null if no kicking/punting alternative

        public FourthDownDecision(
                String tierLabel,
                String recommendedAction,
                double recommendedWp,
                String recommendedDetail,
                double goWp,
                int convProbPct,
                Double fgWp,
                int fgDistance,
                int fgMakeProbPct,
                Double puntWp,
                String puntLabel,
                int avgNetPuntYds,
                Integer breakEvenPct) {
            this.tierLabel = tierLabel;
            this.recommendedAction = recommendedAction;
            this.recommendedWp = recommendedWp;
            this.recommendedDetail = recommendedDetail;
            this.goWp = goWp;
            this.convProbPct = convProbPct;
            this.fgWp = fgWp;
            this.fgDistance = fgDistance;
            this.fgMakeProbPct = fgMakeProbPct;
            this.puntWp = puntWp;
            this.puntLabel = puntLabel;
            this.avgNetPuntYds = avgNetPuntYds;
            this.breakEvenPct = breakEvenPct;
        }
    }

    private static double clampDouble(double v, double lo, double hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    private static int clampInt(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    public static double estimateWinProbability(
            int scoreDiff, int secondsRemaining, boolean hasBall, int yardsFromOppGoal) {
        double timeFrac = clampDouble(secondsRemaining / 2880.0, 0.02, 1.0);
        int clampedYfog = clampInt(yardsFromOppGoal, 1, 99);
        double fieldEp = hasBall
                ? (4.4 - (clampedYfog / 100.0) * 5.6)
                : -(4.4 - (clampInt(100 - clampedYfog, 1, 99) / 100.0) * 5.6);
        double effectiveLead = scoreDiff + fieldEp * 0.65;
        double stdDev = Math.max(2.1, 13.4 * Math.sqrt(timeFrac));
        double z = effectiveLead / stdDev;
        double wp = 1.0 / (1.0 + Math.exp(-1.68 * z));
        return clampDouble(wp, 0.01, 0.99);
    }

    public static FourthDownDecision evaluateFourthDownDecision(
            String levelId,
            int scoreDiff,
            int secondsRemaining,
            int yardsToGo,
            int yardsFromOppGoal,
            int windFgDeltaYds) {
        String id = levelId == null ? "pro_nfl" : levelId.toLowerCase(java.util.Locale.US);
        String tierLabel;
        boolean canKickFg;
        int walkOffPuntYds = 0;
        int maxRealisticFgDist;
        int avgNetPuntYds;

        if (id.contains("flag") || id.contains("backyard") || id.contains("touch")) {
            tierLabel = "Flag / Touch (No Kicking or Live Punt)";
            canKickFg = false;
            maxRealisticFgDist = 0;
            avgNetPuntYds = 0;
        } else if (BayflLeagueManager.hasTwentyYardWalkOffPunt(id)
                || id.contains("8u")
                || id.contains("9u")
                || id.contains("10u")
                || id.contains("peewee")) {
            tierLabel = "BAYFL / Youth 8U-10U (20-Yd Walk-Off Punt)";
            canKickFg = false;
            walkOffPuntYds = 20;
            maxRealisticFgDist = 0;
            avgNetPuntYds = 20;
        } else if (id.startsWith("bayfl_") || id.contains("youth") || id.contains("middle") || id.contains("ms")) {
            tierLabel = "Youth Varsity / Middle School (~36y FG, ~27y Punt)";
            canKickFg = true;
            maxRealisticFgDist = 36;
            avgNetPuntYds = 27;
        } else if (id.contains("hs") || id.contains("nfhs") || id.contains("high") || id.contains("8man") || id.contains("6man")) {
            tierLabel = "NFHS High School (~47y FG, ~33y Net Punt)";
            canKickFg = true;
            maxRealisticFgDist = 47;
            avgNetPuntYds = 33;
        } else if (id.contains("college") || id.contains("ncaa") || id.contains("juco") || id.contains("naia")) {
            tierLabel = "NCAA College (~53y FG, ~40y Net Punt)";
            canKickFg = true;
            maxRealisticFgDist = 53;
            avgNetPuntYds = 40;
        } else {
            tierLabel = "Pro NFL / UFL (~60y FG, ~43y Net Punt)";
            canKickFg = true;
            maxRealisticFgDist = 60;
            avgNetPuntYds = 43;
        }

        int ytg = clampInt(yardsToGo, 1, 40);
        int yfog = clampInt(yardsFromOppGoal, 1, 99);
        int remSec = Math.max(15, secondsRemaining);

        double convProb;
        if (ytg <= 1) convProb = 0.71;
        else if (ytg == 2) convProb = 0.62;
        else if (ytg == 3) convProb = 0.55;
        else if (ytg == 4) convProb = 0.49;
        else if (ytg <= 6) convProb = 0.41;
        else if (ytg <= 9) convProb = 0.31;
        else if (ytg <= 14) convProb = 0.20;
        else convProb = 0.11;

        boolean tdOnConvert = yfog <= ytg;
        int spotIfConvert = Math.max(1, yfog - ytg);
        double wpConvert = tdOnConvert
                ? estimateWinProbability(scoreDiff + 7, Math.max(0, remSec - 6), false, 75)
                : estimateWinProbability(scoreDiff, Math.max(0, remSec - 6), true, spotIfConvert);
        double wpFail = estimateWinProbability(scoreDiff, Math.max(0, remSec - 6), false, 100 - yfog);
        double goWp = convProb * wpConvert + (1.0 - convProb) * wpFail;

        Double puntWp = null;
        String puntLabel = walkOffPuntYds > 0 ? ("WALK-OFF PUNT (+" + walkOffPuntYds + "Y)") : "PUNT";
        if (avgNetPuntYds > 0) {
            int oppYfogAfterPunt = clampInt(100 - Math.max(20, yfog - avgNetPuntYds), 20, 95);
            puntWp = estimateWinProbability(scoreDiff, Math.max(0, remSec - 8), false, oppYfogAfterPunt);
        }

        int fgDistance = yfog + 17;
        int effectiveMaxFg = Math.max(0, maxRealisticFgDist + windFgDeltaYds);
        Double fgWp = null;
        double fgMakeProb = 0.0;
        if (canKickFg && fgDistance <= effectiveMaxFg + 5) {
            double margin = effectiveMaxFg - fgDistance;
            fgMakeProb = clampDouble(0.58 + margin * 0.022, 0.08, 0.97);
            double wpMake = estimateWinProbability(scoreDiff + 3, Math.max(0, remSec - 5), false, 75);
            int missSpotOpp = Math.max(20, 100 - Math.min(99, yfog + 7));
            double wpMiss = estimateWinProbability(scoreDiff, Math.max(0, remSec - 5), false, 100 - missSpotOpp);
            fgWp = fgMakeProb * wpMake + (1.0 - fgMakeProb) * wpMiss;
        }

        String recAction = "GO FOR IT";
        double recWp = goWp;
        String recDetail = Math.round(convProb * 100) + "% est. conversion";

        if (fgWp != null && fgWp > recWp) {
            recAction = "FIELD GOAL";
            recWp = fgWp;
            recDetail = fgDistance + "-yd FG (" + Math.round(fgMakeProb * 100) + "% est. make)";
        }
        if (puntWp != null && puntWp > recWp) {
            recAction = puntLabel;
            recWp = puntWp;
            recDetail = "~" + avgNetPuntYds + "-yd net field flip";
        }

        double bestAlt = -1.0;
        if (fgWp != null && fgWp > bestAlt) bestAlt = fgWp;
        if (puntWp != null && puntWp > bestAlt) bestAlt = puntWp;
        Integer breakEven = null;
        if (bestAlt >= 0.0 && wpConvert > wpFail + 0.005) {
            int be = (int) Math.round(clampDouble(((bestAlt - wpFail) / (wpConvert - wpFail)) * 100.0, 1.0, 99.0));
            breakEven = be;
        }

        return new FourthDownDecision(
                tierLabel,
                recAction,
                recWp,
                recDetail,
                goWp,
                (int) Math.round(convProb * 100),
                fgWp,
                fgDistance,
                (int) Math.round(fgMakeProb * 100),
                puntWp,
                puntLabel,
                avgNetPuntYds,
                breakEven);
    }

    // =========================================================================
    // V5.0 Major (Wave 13): Shared 19-Division 2-Minute & Victory Kneel-Down Math
    // Shared across Native Android 18 Pixel Phone AND Standalone Pixel Watch 4!
    // =========================================================================
    public static final class VictoryKneelEvaluation {
        public final String levelName;
        public final int playClockSec;
        public final boolean hasTwoMinWarning;
        public final boolean canKneelOut;
        public final int clockAfterSeriesSec;
        public final List<String> snapSteps;
        public final int estHurrySnaps;
        public final String ydsPerSnapForFg;
        public final String ydsPerSnapForTd;
        public final String defensiveTriggerNote;

        public VictoryKneelEvaluation(
                String levelName,
                int playClockSec,
                boolean hasTwoMinWarning,
                boolean canKneelOut,
                int clockAfterSeriesSec,
                List<String> snapSteps,
                int estHurrySnaps,
                String ydsPerSnapForFg,
                String ydsPerSnapForTd,
                String defensiveTriggerNote) {
            this.levelName = levelName;
            this.playClockSec = playClockSec;
            this.hasTwoMinWarning = hasTwoMinWarning;
            this.canKneelOut = canKneelOut;
            this.clockAfterSeriesSec = clockAfterSeriesSec;
            this.snapSteps = snapSteps;
            this.estHurrySnaps = estHurrySnaps;
            this.ydsPerSnapForFg = ydsPerSnapForFg;
            this.ydsPerSnapForTd = ydsPerSnapForTd;
            this.defensiveTriggerNote = defensiveTriggerNote;
        }
    }

    private static String fmtClockMmSs(int sec) {
        int safe = Math.max(0, sec);
        return String.format(java.util.Locale.US, "%d:%02d", safe / 60, safe % 60);
    }

    public static VictoryKneelEvaluation evaluateVictoryKneelAndTwoMin(
            String levelId,
            int clockSeconds,
            int currentDown,
            int oppTimeouts,
            int ownTimeouts,
            int scoreDiff,
            int yardsFromOppGoal) {
        LevelSpec lvl = getLevelById(levelId);
        String id = levelId == null ? "pro_nfl" : levelId.toLowerCase(java.util.Locale.US);
        int playClockSec = 40;
        if (lvl.clockPresets != null) {
            for (ClockPreset cp : lvl.clockPresets) {
                if (!cp.tenths && cp.seconds >= 20) {
                    playClockSec = cp.seconds;
                    break;
                }
            }
        }
        boolean hasTwoMin = "pro_nfl".equals(id)
                || id.contains("ncaa")
                || id.contains("college")
                || "olympic_flag".equals(id);
        int snapBurn = 4;

        int down = clampInt(currentDown, 1, 4);
        int defTo = clampInt(oppTimeouts, 0, 3);
        int offTo = clampInt(ownTimeouts, 0, 3);
        int secLeft = Math.max(0, clockSeconds);

        int downsToUse = Math.max(1, 4 - down + 1);
        int simClock = secLeft;
        int remDefTo = defTo;
        List<String> steps = new ArrayList<>();

        for (int i = 0; i < downsToUse; i++) {
            if (simClock <= 0) break;
            int dNum = down + i;
            int prev = simClock;
            int afterSnap = Math.max(0, simClock - snapBurn);
            boolean hitTwoMin = false;
            if (hasTwoMin && prev > 120 && afterSnap <= 120) {
                afterSnap = 120;
                hitTwoMin = true;
            }
            if (afterSnap <= 0) {
                steps.add("Down " + dNum + ": Kneel burns final " + prev + "s -> 0:00!");
                simClock = 0;
                break;
            }
            if (hitTwoMin) {
                steps.add("Down " + dNum + ": Reaches 2:00 automatic clock stop (2:00 left).");
                simClock = afterSnap;
            } else if (remDefTo > 0 && dNum < 4) {
                remDefTo--;
                steps.add("Down " + dNum + ": Kneel (-4s) -> Defense Timeout (" + remDefTo
                        + " TO left, " + fmtClockMmSs(afterSnap) + ").");
                simClock = afterSnap;
            } else if (dNum < 4) {
                int nextClk = Math.max(0, afterSnap - playClockSec);
                steps.add("Down " + dNum + ": Kneel + " + playClockSec + "s runoff -> "
                        + fmtClockMmSs(nextClk) + " left.");
                simClock = nextClk;
            } else {
                int nextClk = Math.max(0, simClock - 5);
                steps.add("4th Down: Final 5s throwaway/punt burn -> " + fmtClockMmSs(nextClk) + " left.");
                simClock = nextClk;
            }
        }

        boolean canKneelOut = (scoreDiff > 0) && (simClock == 0);
        int avgHurrySec = offTo >= 2 ? 14 : (offTo == 1 ? 18 : 22);
        int estSnaps = Math.max(1, (secLeft + offTo * 20) / avgHurrySec);
        int yfog = clampInt(yardsFromOppGoal, 1, 99);
        int ydsFg = Math.max(0, yfog - 28);

        String defNote = (remDefTo < defTo)
                ? ("Defense MUST call timeout immediately on tackle to save " + fmtClockMmSs(simClock) + ".")
                : (defTo == 0
                        ? "Defense has 0 timeouts left — keep runner inbounds!"
                        : "Defense holds timeouts until runoff would expire clock.");

        return new VictoryKneelEvaluation(
                lvl.shortName,
                playClockSec,
                hasTwoMin,
                canKneelOut,
                simClock,
                steps,
                estSnaps,
                String.format(java.util.Locale.US, "%.1f", ydsFg / (double) estSnaps),
                String.format(java.util.Locale.US, "%.1f", yfog / (double) estSnaps),
                defNote);
    }

    public static final class OrganizationGroup {
        public final String id;
        public final String shortLabel;
        public final String title;
        public final String subtitle;
        public final int accentColor;
        public final List<LevelSpec> levels;

        public OrganizationGroup(
                String id,
                String shortLabel,
                String title,
                String subtitle,
                int accentColor,
                List<LevelSpec> levels) {
            this.id = id;
            this.shortLabel = shortLabel;
            this.title = title;
            this.subtitle = subtitle;
            this.accentColor = accentColor;
            this.levels = levels;
        }
    }

    public static List<OrganizationGroup> getOrganizationGroups() {
        String[][] defs = {
            {
                "bayfl",
                "BAYFL Youth",
                "BAYFL — Berks Area Youth Football League",
                "7 Official Youth Divisions (8v8 Flag, Mighty Mites, Mites & Midgets JV/Varsity)",
                "#FCC934",
                "bayfl_flag,bayfl_mighty_jv,bayfl_mighty_varsity,bayfl_mites_jv,bayfl_mites_varsity,bayfl_midgets_jv,bayfl_midgets_varsity"
            },
            {
                "flag_rec",
                "Flag & 7v7",
                "Flag, 7v7 Passing & Recreation Organizations",
                "NFL FLAG Youth 5v5, Olympic / Adult Flag, 7v7 Passing & Backyard Bowl",
                "#38BDF8",
                "youth_flag,olympic_flag,passing_7v7,backyard"
            },
            {
                "youth_ms_tackle",
                "Youth & MS Tackle",
                "Youth & Middle School Tackle Organizations",
                "National Youth Tackle (Pop Warner / AYF) & Junior High / Middle School",
                "#50E39A",
                "youth_tackle,middle_school"
            },
            {
                "nfhs_hs",
                "High School (NFHS)",
                "High School / NFHS & Small-Sided Varsity",
                "NFHS 11-Man Varsity, 8-Man / 9-Man & 6-Man State High School Associations",
                "#FB923C",
                "high_school,eight_man,six_man"
            },
            {
                "ncaa_college",
                "College (NCAA)",
                "College Football — NCAA (D1 FBS, D1 FCS, D2 & D3)",
                "Official NCAA Collegiate Rulebook & 750+ D1–D3 School Rosters",
                "#60A5FA",
                "college"
            },
            {
                "pro_leagues",
                "Pro (NFL & Arena)",
                "Professional Football — NFL & Indoor / Arena",
                "National Football League (32 Franchises) & 50-Yard Indoor / Arena Football",
                "#C084FC",
                "pro_nfl,arena_indoor"
            }
        };

        List<LevelSpec> all = getAllLevels();
        List<OrganizationGroup> out = new ArrayList<>();
        for (int i = 0; i < defs.length; i++) {
            String[] d = defs[i];
            String[] ids = d[5].split(",");
            List<LevelSpec> bucket = new ArrayList<>();
            for (int j = 0; j < ids.length; j++) {
                String target = ids[j].trim();
                for (int k = 0; k < all.size(); k++) {
                    if (all.get(k).id.equals(target)) {
                        bucket.add(getLevelById(target));
                        break;
                    }
                }
            }
            if (!bucket.isEmpty()) {
                out.add(
                        new OrganizationGroup(
                                d[0],
                                d[1],
                                d[2],
                                d[3],
                                GameState.safeParseColor(d[4], 0xFFFCC934),
                                bucket));
            }
        }
        return out;
    }
}
