package com.sidelinefamily.football;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Official Berks Area Youth Football League (BAYFL) Bylaws (Rev. 7/10/2026, Approved Aug 18, 2026)
 * & Rules Handbook Manager — with built-in 2026 -> 2027 Season Switcher & Member Club Editor so
 * new season updates can be edited directly on-device as soon as 2027 bylaws are released.
 */
public final class BayflLeagueManager {

    private static final String PREFS_BAYFL = "sideline_bayfl_season_prefs";
    private static final String KEY_SEASON_YEAR = "bayfl_season_year";
    private static final String KEY_SEASON_NOTES = "bayfl_season_notes";
    private static final String KEY_CUSTOM_CLUBS_JSON = "bayfl_clubs_json_v1";
    private static final String KEY_PLAYOFF_MODE = "bayfl_playoff_ot_mode";

    public static final class BayflClub {
        public final String id;
        public final String organization;
        public final String mascot;
        public final String territory;
        public final String uniformSpec;
        public final String primaryHex;
        public final boolean charterMember;
        public final boolean active;

        public BayflClub(
                String id,
                String organization,
                String mascot,
                String territory,
                String uniformSpec,
                String primaryHex,
                boolean charterMember,
                boolean active) {
            this.id = id;
            this.organization = organization;
            this.mascot = mascot;
            this.territory = territory;
            this.uniformSpec = uniformSpec;
            this.primaryHex = primaryHex;
            this.charterMember = charterMember;
            this.active = active;
        }

        public String displayName() {
            return mascot.isEmpty() ? organization : (organization + " " + mascot);
        }

        public JSONObject toJson() {
            JSONObject o = new JSONObject();
            try {
                o.put("id", id);
                o.put("organization", organization);
                o.put("mascot", mascot);
                o.put("territory", territory);
                o.put("uniformSpec", uniformSpec);
                o.put("primaryHex", primaryHex);
                o.put("charterMember", charterMember);
                o.put("active", active);
            } catch (Exception ignored) {
            }
            return o;
        }

        public static BayflClub fromJson(JSONObject o) {
            return new BayflClub(
                    o.optString("id", "club_" + System.currentTimeMillis()),
                    o.optString("organization", "BAYFL Club"),
                    o.optString("mascot", ""),
                    o.optString("territory", "Berks Area SD"),
                    o.optString("uniformSpec", "Team Colors"),
                    o.optString("primaryHex", "#1B5E3A"),
                    o.optBoolean("charterMember", false),
                    o.optBoolean("active", true));
        }
    }

    public static final class BayflDivisionMeta {
        public final String levelId;
        public final String badge;
        public final String title;
        public final String ageCutoff;
        public final String scheduleSlot;
        public final String coachesAndBlitz;
        public final String ballAndPunt;

        public BayflDivisionMeta(
                String levelId,
                String badge,
                String title,
                String ageCutoff,
                String scheduleSlot,
                String coachesAndBlitz,
                String ballAndPunt) {
            this.levelId = levelId;
            this.badge = badge;
            this.title = title;
            this.ageCutoff = ageCutoff;
            this.scheduleSlot = scheduleSlot;
            this.coachesAndBlitz = coachesAndBlitz;
            this.ballAndPunt = ballAndPunt;
        }
    }

    public static final List<BayflDivisionMeta> DIVISIONS = Collections.unmodifiableList(Arrays.asList(
            new BayflDivisionMeta(
                    "bayfl_flag",
                    "FLAG (8v8)",
                    "BAYFL Flag Football",
                    "May not turn 7 prior to July 1st • Soft-shell headgear & 14\"+ popper flags required",
                    "Saturdays @ 9:30 AM • 2×25-min running halves (10-min halftime)",
                    "Up to 3 coaches on field (10 yds back) • Def 5 yds off LOS • No blitzing • Max 2 TDs/player per half!",
                    "Offense picks ball • 80×30 yd field (start own 10, cross midfield 40) • 30-yd / half-dist coach punt"),
            new BayflDivisionMeta(
                    "bayfl_mighty_jv",
                    "MIGHTY MITES • JV",
                    "BAYFL Mighty Mites JV",
                    "May not turn 9 prior to July 1st • Min 6 plays per JV player",
                    "Saturdays @ 10:30 AM (1st game) • 4×8-min quarters • 45s play clock",
                    "2 coaches on field (5 yds behind deepest player) • Max 6 on LOS • NO blitzing (15-yd foul)",
                    "Wilson K-2 / GST K-2 • No kickoffs (all drives start own 40) • 20-yd Walk-Off Punt option"),
            new BayflDivisionMeta(
                    "bayfl_mighty_varsity",
                    "MIGHTY MITES • VARSITY",
                    "BAYFL Mighty Mites Varsity",
                    "May not turn 9 prior to July 1st • Official standings & Championship eligible",
                    "Sundays (3rd game after Midgets & Mites) • 4×8-min quarters • 45s play clock",
                    "2 coaches on field (5 yds back) • Max 6 on LOS (9-2 inside 10) • NO blitzing (15-yd foul)",
                    "Wilson K-2 / GST K-2 • Kickoff starts halves; drives after scores start on own 40-yd line"),
            new BayflDivisionMeta(
                    "bayfl_mites_jv",
                    "MITES • JV",
                    "BAYFL Mites JV",
                    "May not turn 11 prior to July 1st • Min 6 plays per JV player",
                    "Saturdays (2nd game after Mighty Mites JV) • 4×8-min quarters • 45s play clock",
                    "1 coach on field (5 yds back) • Max 6 on LOS (9-2 inside 10) • NO blitzing at JV Mites",
                    "Wilson K-2 / GST K-2 • Standard kickoffs • 20-yd Walk-Off Punt option (outside opp 40)"),
            new BayflDivisionMeta(
                    "bayfl_mites_varsity",
                    "MITES • VARSITY",
                    "BAYFL Mites Varsity",
                    "May not turn 11 prior to July 1st • Official standings & Championship eligible",
                    "Sundays (2nd game after Midgets) • 4×8-min quarters • 45s play clock",
                    "0 coaches on field • Blitzing ALLOWED • Max 6 on LOS (9-2 inside 10-yd line)",
                    "Wilson K-2 / GST K-2 • Full kickoffs & punts • Home team reports score within 12 hrs"),
            new BayflDivisionMeta(
                    "bayfl_midgets_jv",
                    "MIDGETS • JV",
                    "BAYFL Midgets JV",
                    "May not turn 13 prior to July 1st • 8th graders strictly INELIGIBLE • Min 6 JV plays",
                    "Saturdays (3rd game after Mites JV) • 4×8-min quarters • 45s play clock",
                    "0 coaches on field • Blitzing ALLOWED • Tweener >50% Varsity play ineligible next JV week",
                    "Wilson GST TDJ (Leather or Composite) • Standard kickoffs & PIAA punts"),
            new BayflDivisionMeta(
                    "bayfl_midgets_varsity",
                    "MIDGETS • VARSITY",
                    "BAYFL Midgets Varsity",
                    "May not turn 13 prior to July 1st • 8th graders strictly INELIGIBLE",
                    "Sundays @ 12:30 PM (Opening Varsity game) • 4×8-min quarters • 45s play clock",
                    "0 coaches on field • Blitzing ALLOWED • Max 6 on LOS (9-2 inside 10-yd line)",
                    "Wilson GST TDJ (Leather or Composite) • PIAA Overtime in Playoffs & Championship ONLY")
    ));

    public static final List<String> BYLAWS_2026_SUMMARY = Collections.unmodifiableList(Arrays.asList(
            "2026 Bylaws Revision (7/10/2026, Approved Aug 18, 2026) • Board: Pres. Ryan Horvath, VP Tony Garipoli, Sec/Treas. Jennifer Lawhorne, Sgt. at Arms Lester Kissinger.",
            "Article VII Age Cutoffs (July 1st): Flag <7 • Mighty Mites <9 • Mites <11 • Midgets <13 (8th grade students are strictly ineligible regardless of age; dual-participation in Jr. High forfeits games).",
            "Article VII Rosters: Final digital roster + government-seal birth certificates due prior to Week 1 (forfeit each week until submitted). Last day to add players is Sept 30th.",
            "Article IX Game Schedule: Saturday Flag @ 9:30 AM; Saturday JV @ 10:30 AM (Mighty Mites → Mites → Midgets); Sunday Varsity @ 12:30 PM (Midgets → Mites → Mighty Mites). No game starts after 9:00 PM.",
            "Scoring & Mercy Rule: TD = 6, Run/Pass PAT = 1, Run/Pass PAT from 5-yd = 2, Kicked PAT = 2, FG = 3. Continuous Mercy Clock at 22+ pts after Halftime (losing coach may decline until mandatory 35+ PIAA mercy).",
            "Playoffs & Standings: Win = 2 pts, Tie = 1 pt, Loss = 0 pts (points scored/allowed NEVER used in tiebreakers, except common-opponent loss differential). PIAA Overtime in Playoffs & Championship ONLY.",
            "Article X Coach Certifications & Clearances: 1st-year coaches must complete USA Football (Tackle or Non-Contact Flag). Returning coaches: USA Football, NFHS (Concussion/Heat/Cardiac), or Sports Safety Intl + PA State Police, Child Abuse & FBI clearances by July Board Meeting.",
            "Articles XIV & XV Protests & Ejections: Protests due electronically within 24 hrs ($100 fee within 3 days); Appeals within 24 hrs ($250 refundable fee). Ejected coach/player suspended 1 week (Tweener ejected Sat JV suspended 7 full days through following Sunday); 2nd ejection = season suspension."
    ));

    private BayflLeagueManager() {}

    public static boolean isBayflLevel(String levelId) {
        return levelId != null && levelId.startsWith("bayfl_");
    }

    public static boolean isBayflWalkOff20PuntLevel(String levelId) {
        return "bayfl_mighty_jv".equals(levelId) || "bayfl_mites_jv".equals(levelId);
    }

    public static List<BayflClub> default2026Clubs() {
        return Arrays.asList(
                new BayflClub("fleetwood", "Fleetwood", "Tigers",
                        "Fleetwood School District", "Red Jersey • White Pants • White Helmet",
                        "#C8102E", true, true),
                new BayflClub("hamburg", "Hamburg", "Hawks",
                        "Hamburg School District", "White Jersey • Black Pants • Red Helmet",
                        "#B31B1B", true, true),
                new BayflClub("oley_valley", "Oley Valley", "Lynx",
                        "Antietam, Exeter & Oley Valley SD", "Blue/White Jersey • Grey Pants • White Helmet",
                        "#1D4ED8", true, true),
                new BayflClub("schuylkill_valley", "Schuylkill Valley", "Panthers",
                        "Schuylkill Valley School District", "Black/Red Jersey • Black Pants • Black Helmet",
                        "#DC2626", true, true),
                new BayflClub("blue_mountain", "Blue Mountain", "Eagles",
                        "Blue Mountain SD (Reinstated 5/2025)", "Blue Jersey • Blue Pants • Blue Helmet",
                        "#0E4D92", false, true),
                new BayflClub("conrad_weiser", "Conrad Weiser", "Little Scouts",
                        "Conrad Weiser School District", "Blue Jersey • Grey Pants • White Helmet",
                        "#1E40AF", false, true),
                new BayflClub("kutztown", "Kutztown Brandywine", "Cougars",
                        "Kutztown & Brandywine SD", "Navy/Maroon Jersey • Navy Pants • White Helmet",
                        "#7A1C33", false, true),
                new BayflClub("lebanon_cedar", "Lebanon Cedar", "Lions",
                        "Lebanon School District (Joined 5/2025)", "Blue/Red Jersey • White Pants • Blue Helmet",
                        "#0B4F9E", false, true),
                new BayflClub("muhlenberg", "Muhlenberg", "Muhls",
                        "Muhlenberg School District", "Navy/White Jersey • Navy/White Pants • Gold Helmet",
                        "#162E5C", false, true),
                new BayflClub("myerstown", "Myerstown", "Panthers",
                        "ELCO School District", "Black/Red Jersey • Black Pants • Red Helmet",
                        "#991B1B", false, true),
                new BayflClub("reading_nightmare", "Reading", "Nightmare",
                        "Reading School District", "Purple/Green Jersey • Black Pants • Black Helmet",
                        "#5B21B6", false, true),
                new BayflClub("twin_valley", "Twin Valley", "Raiders",
                        "Twin Valley School District", "White/Green Jersey • Green Pants • White Helmet",
                        "#166534", false, true)
        );
    }

    private static SharedPreferences prefs(Context ctx) {
        return ctx.getSharedPreferences(PREFS_BAYFL, Context.MODE_PRIVATE);
    }

    public static String getSeasonYear(Context ctx) {
        return prefs(ctx).getString(KEY_SEASON_YEAR, "2026");
    }

    public static void setSeasonYear(Context ctx, String year) {
        String clean = (year == null || year.trim().isEmpty()) ? "2026" : year.trim();
        prefs(ctx).edit().putString(KEY_SEASON_YEAR, clean).apply();
    }

    public static String getCustomSeasonNotes(Context ctx) {
        return prefs(ctx).getString(KEY_SEASON_NOTES, "");
    }

    public static void setCustomSeasonNotes(Context ctx, String notes) {
        prefs(ctx).edit().putString(KEY_SEASON_NOTES, notes == null ? "" : notes.trim()).apply();
    }

    public static boolean isPlayoffOvertimeEnabled(Context ctx) {
        return prefs(ctx).getBoolean(KEY_PLAYOFF_MODE, false);
    }

    public static void setPlayoffOvertimeEnabled(Context ctx, boolean enabled) {
        prefs(ctx).edit().putBoolean(KEY_PLAYOFF_MODE, enabled).apply();
    }

    public static List<BayflClub> loadClubs(Context ctx) {
        String raw = prefs(ctx).getString(KEY_CUSTOM_CLUBS_JSON, "");
        if (raw == null || raw.trim().isEmpty()) {
            return new ArrayList<>(default2026Clubs());
        }
        try {
            JSONArray arr = new JSONArray(raw);
            List<BayflClub> out = new ArrayList<>();
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o != null) out.add(BayflClub.fromJson(o));
            }
            if (!out.isEmpty()) return out;
        } catch (Exception ignored) {
        }
        return new ArrayList<>(default2026Clubs());
    }

    public static void saveClubs(Context ctx, List<BayflClub> clubs) {
        JSONArray arr = new JSONArray();
        for (BayflClub c : clubs) {
            arr.put(c.toJson());
        }
        prefs(ctx).edit().putString(KEY_CUSTOM_CLUBS_JSON, arr.toString()).apply();
    }

    public static void resetTo2026Defaults(Context ctx) {
        prefs(ctx).edit()
                .putString(KEY_SEASON_YEAR, "2026")
                .putString(KEY_SEASON_NOTES, "")
                .remove(KEY_CUSTOM_CLUBS_JSON)
                .apply();
    }

    public static boolean hasTwentyYardWalkOffPunt(String levelId) {
        return "bayfl_mighty_mites".equals(levelId)
                || "bayfl_mites".equals(levelId)
                || "bayfl_midgets".equals(levelId);
    }
}
