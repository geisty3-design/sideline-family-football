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

    public static List<LevelSpec> getAllLevels() {
        return LEVELS;
    }

    public static LevelSpec getLevelById(String id) {
        if (id != null) {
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

    private static List<LevelSpec> buildAllLevels() {
        List<LevelSpec> list = new ArrayList<>();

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
}
