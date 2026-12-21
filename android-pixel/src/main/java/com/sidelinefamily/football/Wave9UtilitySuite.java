package com.sidelinefamily.football;

import android.app.Activity;
import android.app.Dialog;
import android.content.ClipData;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;
import java.io.FileOutputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TimeZone;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Wave 9 (v4.5.0): Practical Sideline & Pro Gameday Utility Suite for Native Android 18 Pixel:
 * 1. Full NFL & NCAA (D1-D3) Team Season Schedules & "Where to Watch" TV Guide + Single-Game .ics
 * 2. Tap-Any-Player Live ESPN Season Stat Dossier + Game-by-Game Log
 * 3. Official .CSV Spreadsheet Exporter (Single Game & Cumulative Season for Sheets/Excel/MaxPreps)
 * 4. Opponent Scouting Notebook & Auto-Appearing Scoreboard Counter Banner
 * 5. Youth Sideline Hard-Hit / Injury Observation Log & Parent Emergency Contact Vault
 * 6. Team Manager Equipment, Jersey & Paperwork Checkoff Vault
 * 7. Real Hourly Kickoff Weather Forecast, Wet-Ball Risk & Wind-Adjusted FG Range Sheet
 *
 * Strictly zero artificial/pre-filled fallback numbers: 100% live ESPN/Open-Meteo or user-entered.
 */
public final class Wave9UtilitySuite {

    private static final String PREFS_NAME = "sideline_wave9_utility";
    private static final String KEY_SCOUT_JSON = "opponent_scout_notes_v1";
    private static final String KEY_INJURY_LOG_JSON = "youth_injury_log_v1";
    private static final String KEY_EMERGENCY_JSON = "parent_emergency_cards_v1";
    private static final String KEY_GEAR_VAULT_JSON = "team_gear_vault_v1";
    private static final String KEY_LAST_WX_QUERY = "last_wx_query_v1";

    private static final String CLOUD_API_BASE = "https://sideline-family.cloud.run";

    private static final int GOLD_BG = 0xFFFCC934;
    private static final int GOLD_FG = 0xFF10161E;
    private static final int EMERALD = 0xFF50E39A;
    private static final int CRIMSON = 0xFFFF5C6C;

    private static final String[] CDC_SYMPTOMS = {
        "Headache / Head Pressure",
        "Dizziness or Balance Trouble",
        "Nausea",
        "Light / Noise Sensitivity",
        "Confusion / Slowed Recall",
        "Lower-Body / Joint Sprain"
    };

    private static final ExecutorService IO_POOL = Executors.newFixedThreadPool(3);
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private Wave9UtilitySuite() {}

    // ========================================================================
    // 1. FULL TEAM SEASON SCHEDULE & "WHERE TO WATCH" TV GUIDE + SINGLE .ICS
    // ========================================================================

    public static void showTeamSeasonScheduleSheet(
            final Activity activity,
            final UiTheme theme,
            final String league,
            final String teamId,
            final String abbrev,
            final String teamName) {
        final String safeLeague = "college-football".equals(league) ? "college-football" : "nfl";
        final String displayTitle = (teamName != null && !teamName.trim().isEmpty())
                ? teamName.trim()
                : (abbrev != null && !abbrev.trim().isEmpty() ? abbrev.trim() : "Team");

        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        final Dialog dlg = createBottomSheet(activity, theme, root);

        root.addView(buildHeaderRow(activity, theme, displayTitle + " • Schedule & TV", dlg));
        root.addView(spaceV(activity, 8));

        final LinearLayout contentHost = new LinearLayout(activity);
        contentHost.setOrientation(LinearLayout.VERTICAL);
        contentHost.addView(makeText(
                activity,
                "Loading live " + displayTitle + " season schedule & TV networks...",
                12.5f,
                theme.textSecondary,
                false));
        root.addView(contentHost);
        dlg.show();

        IO_POOL.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    String slug = (teamId != null && teamId.trim().matches("^[0-9]+$"))
                            ? teamId.trim()
                            : (abbrev != null ? abbrev.trim().toLowerCase(Locale.US) : "");
                    JSONObject schedData = null;
                    try {
                        String cloudUrl = CLOUD_API_BASE + "/api/football-hub/team-schedule?league="
                                + URLEncoder.encode(safeLeague, "UTF-8")
                                + "&teamId=" + URLEncoder.encode(teamId == null ? "" : teamId, "UTF-8")
                                + "&abbrev=" + URLEncoder.encode(abbrev == null ? "" : abbrev, "UTF-8");
                        schedData = EspnRosterClient.getJson(cloudUrl);
                    } catch (Exception ignored) {
                    }

                    final List<JSONObject> parsedGames = new ArrayList<>();
                    String resolvedTeamName = displayTitle;
                    String resolvedAbbrev = abbrev == null ? "" : abbrev.toUpperCase(Locale.US);
                    String resolvedLogo = "";
                    String recordLine = "";

                    if (schedData != null && schedData.optBoolean("ok", false)) {
                        resolvedTeamName = schedData.optString("teamName", displayTitle);
                        resolvedAbbrev = schedData.optString("teamAbbrev", resolvedAbbrev);
                        resolvedLogo = schedData.optString("teamLogo", "");
                        String rec = schedData.optString("recordSummary", "");
                        String st = schedData.optString("standingSummary", "");
                        recordLine = joinNonEmpty(" • ", rec, st, schedData.optString("seasonLabel", ""));
                        JSONArray arr = schedData.optJSONArray("games");
                        if (arr != null) {
                            for (int i = 0; i < arr.length(); i++) {
                                JSONObject g = arr.optJSONObject(i);
                                if (g != null) parsedGames.add(g);
                            }
                        }
                    } else if (!slug.isEmpty()) {
                        JSONObject raw = EspnRosterClient.getJson(
                                "https://site.api.espn.com/apis/site/v2/sports/football/"
                                        + safeLeague + "/teams/" + slug + "/schedule");
                        JSONObject tm = raw.optJSONObject("team");
                        String myId = tm != null ? tm.optString("id", slug) : slug;
                        if (tm != null) {
                            resolvedTeamName = tm.optString("displayName", displayTitle);
                            resolvedAbbrev = tm.optString("abbreviation", resolvedAbbrev);
                            recordLine = joinNonEmpty(" • ",
                                    tm.optString("recordSummary", ""),
                                    tm.optString("standingSummary", ""));
                            JSONArray logos = tm.optJSONArray("logos");
                            if (logos != null && logos.length() > 0 && logos.optJSONObject(0) != null) {
                                resolvedLogo = logos.optJSONObject(0).optString("href", "");
                            }
                        }
                        JSONArray events = raw.optJSONArray("events");
                        if (events != null) {
                            for (int i = 0; i < events.length(); i++) {
                                JSONObject ev = events.optJSONObject(i);
                                if (ev != null) {
                                    parsedGames.add(convertRawEspnScheduleEvent(ev, myId, resolvedAbbrev));
                                }
                            }
                        }
                    }

                    final String fTeamName = resolvedTeamName;
                    final String fAbbrev = resolvedAbbrev;
                    final String fLogo = resolvedLogo;
                    final String fRecordLine = recordLine;

                    MAIN.post(new Runnable() {
                        @Override
                        public void run() {
                            contentHost.removeAllViews();

                            LinearLayout summaryCard = makeCard(activity, theme);
                            LinearLayout topRow = new LinearLayout(activity);
                            topRow.setOrientation(LinearLayout.HORIZONTAL);
                            topRow.setGravity(Gravity.CENTER_VERTICAL);
                            ProStudioUi.TeamCrestView crest = new ProStudioUi.TeamCrestView(activity);
                            crest.bindTeam(fTeamName, theme.primary, fLogo, false);
                            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(dp(activity, 36), dp(activity, 36));
                            clp.rightMargin = dp(activity, 10);
                            topRow.addView(crest, clp);

                            LinearLayout metaCol = new LinearLayout(activity);
                            metaCol.setOrientation(LinearLayout.VERTICAL);
                            metaCol.addView(makeText(activity, fTeamName, 16f, Color.WHITE, true));
                            if (!fRecordLine.isEmpty()) {
                                metaCol.addView(makeText(activity, fRecordLine, 11f, GOLD_BG, true));
                            }
                            topRow.addView(metaCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                            topRow.addView(makePill(activity, parsedGames.size() + " GAMES", theme.glassTileBg, GOLD_BG, 10f));
                            summaryCard.addView(topRow);
                            contentHost.addView(summaryCard);
                            contentHost.addView(spaceV(activity, 8));

                            if (parsedGames.isEmpty()) {
                                contentHost.addView(makeText(
                                        activity,
                                        "No published schedule rows returned by ESPN for this program yet.",
                                        12.5f,
                                        theme.textSecondary,
                                        false));
                                return;
                            }

                            for (int i = 0; i < parsedGames.size(); i++) {
                                final JSONObject g = parsedGames.get(i);
                                LinearLayout row = makeCard(activity, theme);
                                String wk = g.optString("weekText", "G" + (i + 1));
                                String atVs = g.optString("atVs", "vs");
                                int oppRank = g.optInt("opponentRank", 0);
                                String oppName = g.optString("opponentName", "Opponent");
                                String bc = g.optString("broadcast", "");
                                boolean completed = g.optBoolean("completed", false);
                                String state = g.optString("state", "pre");
                                String res = g.optString("result", "");
                                String mySc = g.optString("myScore", "");
                                String opSc = g.optString("oppScore", "");
                                String venue = joinNonEmpty(" • ",
                                        g.optString("venueName", ""),
                                        g.optString("venueCity", ""),
                                        g.optString("venueState", ""));
                                if (g.optBoolean("venueIndoor", false) && !venue.isEmpty()) {
                                    venue += " • DOME";
                                }

                                LinearLayout line1 = new LinearLayout(activity);
                                line1.setOrientation(LinearLayout.HORIZONTAL);
                                line1.setGravity(Gravity.CENTER_VERTICAL);
                                TextView tvWk = makeText(activity, wk.toUpperCase(Locale.US), 10f, GOLD_BG, true);
                                ProStudioUi.applyMicroLabel(tvWk);
                                line1.addView(tvWk, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                                if (!bc.isEmpty()) {
                                    line1.addView(makePill(activity, bc, 0x33FCC934, GOLD_BG, 9.5f));
                                    line1.addView(spaceH(activity, 6));
                                }
                                if (completed) {
                                    int col = "W".equals(res) ? EMERALD : ("L".equals(res) ? CRIMSON : GOLD_BG);
                                    TextView scTv = makeText(
                                            activity,
                                            (res.isEmpty() ? "" : (res + " ")) + mySc + "-" + opSc,
                                            13f,
                                            col,
                                            true);
                                    ProStudioUi.applyTabularDisplay(scTv, 0.02f);
                                    line1.addView(scTv);
                                } else if ("in".equals(state)) {
                                    line1.addView(makePill(activity, "LIVE " + mySc + "-" + opSc, CRIMSON, Color.WHITE, 10f));
                                } else {
                                    line1.addView(makeText(
                                            activity,
                                            formatIsoShort(g.optString("dateIso", "")),
                                            11f,
                                            GOLD_BG,
                                            true));
                                }
                                row.addView(line1);
                                row.addView(spaceV(activity, 4));

                                LinearLayout line2 = new LinearLayout(activity);
                                line2.setOrientation(LinearLayout.HORIZONTAL);
                                line2.setGravity(Gravity.CENTER_VERTICAL);
                                ProStudioUi.TeamCrestView oppCrest = new ProStudioUi.TeamCrestView(activity);
                                oppCrest.bindTeam(oppName, 0xFF1E3A5F, g.optString("opponentLogo", ""), false);
                                LinearLayout.LayoutParams olp = new LinearLayout.LayoutParams(dp(activity, 24), dp(activity, 24));
                                olp.rightMargin = dp(activity, 8);
                                line2.addView(oppCrest, olp);

                                String oppTitle = atVs + " " + (oppRank > 0 ? ("#" + oppRank + " ") : "") + oppName;
                                line2.addView(
                                        makeText(activity, oppTitle, 14f, Color.WHITE, true),
                                        new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                                if (!completed) {
                                    TextView btnWx = makePill(activity, "Wx", theme.glassTileBg, Color.WHITE, 10f);
                                    btnWx.setOnClickListener(new View.OnClickListener() {
                                        @Override
                                        public void onClick(View v) {
                                            String q = joinNonEmpty(", ",
                                                    g.optString("venueCity", ""),
                                                    g.optString("venueState", ""));
                                            if (q.isEmpty()) q = g.optString("venueName", "");
                                            showKickoffWeatherForecastSheet(
                                                    activity,
                                                    theme,
                                                    q,
                                                    g.optString("venueName", ""),
                                                    g.optString("dateIso", ""),
                                                    g.optBoolean("venueIndoor", false),
                                                    fAbbrev + " " + g.optString("atVs", "vs") + " "
                                                            + g.optString("opponentAbbrev", g.optString("opponentName", "")));
                                        }
                                    });
                                    line2.addView(btnWx);
                                    line2.addView(spaceH(activity, 5));

                                    TextView btnIcs = makePill(activity, "+ .ics", GOLD_BG, GOLD_FG, 10f);
                                    btnIcs.setOnClickListener(new View.OnClickListener() {
                                        @Override
                                        public void onClick(View v) {
                                            shareSingleGameIcs(activity, fTeamName, g);
                                        }
                                    });
                                    line2.addView(btnIcs);
                                }
                                row.addView(line2);

                                if (!venue.isEmpty()) {
                                    row.addView(spaceV(activity, 3));
                                    row.addView(makeText(activity, venue, 10.5f, theme.textSecondary, false));
                                }

                                contentHost.addView(row);
                                contentHost.addView(spaceV(activity, 6));
                            }
                        }
                    });
                } catch (final Exception e) {
                    MAIN.post(new Runnable() {
                        @Override
                        public void run() {
                            contentHost.removeAllViews();
                            contentHost.addView(makeText(
                                    activity,
                                    "Unable to load live team schedule (" + e.getMessage() + ").",
                                    12.5f,
                                    theme.textSecondary,
                                    false));
                        }
                    });
                }
            }
        });
    }

    private static JSONObject convertRawEspnScheduleEvent(JSONObject ev, String myId, String myAbbr) {
        JSONObject out = new JSONObject();
        try {
            JSONArray compsArr = ev.optJSONArray("competitions");
            JSONObject comp = (compsArr != null && compsArr.length() > 0) ? compsArr.optJSONObject(0) : new JSONObject();
            JSONArray comps = comp != null ? comp.optJSONArray("competitors") : null;
            JSONObject me = null;
            JSONObject opp = null;
            if (comps != null) {
                for (int i = 0; i < comps.length(); i++) {
                    JSONObject c = comps.optJSONObject(i);
                    if (c == null) continue;
                    JSONObject ct = c.optJSONObject("team");
                    String cid = ct != null ? ct.optString("id", "") : "";
                    String cab = ct != null ? ct.optString("abbreviation", "") : "";
                    if (me == null && ((!myId.isEmpty() && myId.equals(cid))
                            || (!myAbbr.isEmpty() && myAbbr.equalsIgnoreCase(cab)))) {
                        me = c;
                    } else {
                        opp = c;
                    }
                }
                if (me == null && comps.length() > 0) me = comps.optJSONObject(0);
                if (opp == null && comps.length() > 1) opp = comps.optJSONObject(1);
            }
            JSONObject oppTeam = opp != null ? opp.optJSONObject("team") : null;
            boolean isHome = me != null && "home".equalsIgnoreCase(me.optString("homeAway", ""));
            JSONObject stObj = comp != null ? comp.optJSONObject("status") : null;
            JSONObject stType = stObj != null ? stObj.optJSONObject("type") : null;
            String state = stType != null ? stType.optString("state", "pre") : "pre";
            boolean completed = (stType != null && stType.optBoolean("completed", false)) || "post".equals(state);

            String myScore = extractScoreString(me != null ? me.opt("score") : null);
            String oppScore = extractScoreString(opp != null ? opp.opt("score") : null);
            String result = "";
            if (completed) {
                if (me != null && me.optBoolean("winner", false)) result = "W";
                else if (opp != null && opp.optBoolean("winner", false)) result = "L";
            }

            String bc = "";
            JSONArray bcs = comp != null ? comp.optJSONArray("broadcasts") : null;
            if (bcs != null && bcs.length() > 0 && bcs.optJSONObject(0) != null) {
                JSONArray names = bcs.optJSONObject(0).optJSONArray("names");
                if (names != null && names.length() > 0) bc = names.optString(0, "");
            }

            JSONObject wk = ev.optJSONObject("week");
            JSONObject ven = comp != null ? comp.optJSONObject("venue") : null;
            JSONObject addr = ven != null ? ven.optJSONObject("address") : null;
            JSONObject rk = opp != null ? opp.optJSONObject("curatedRank") : null;
            int rankVal = rk != null ? rk.optInt("current", 99) : 99;
            String oppLogo = "";
            if (oppTeam != null) {
                JSONArray logos = oppTeam.optJSONArray("logos");
                if (logos != null && logos.length() > 0 && logos.optJSONObject(0) != null) {
                    oppLogo = logos.optJSONObject(0).optString("href", "");
                }
            }

            out.put("eventId", ev.optString("id", ""));
            out.put("dateIso", ev.optString("date", ""));
            out.put("weekText", wk != null ? wk.optString("text", "") : "");
            out.put("isHome", isHome);
            out.put("atVs", isHome ? "vs" : "@");
            out.put("opponentName", oppTeam != null ? oppTeam.optString("displayName", "Opponent") : "Opponent");
            out.put("opponentAbbrev", oppTeam != null ? oppTeam.optString("abbreviation", "") : "");
            out.put("opponentLogo", oppLogo);
            out.put("opponentRank", (rankVal >= 1 && rankVal <= 25) ? rankVal : 0);
            out.put("venueName", ven != null ? ven.optString("fullName", "") : "");
            out.put("venueCity", addr != null ? addr.optString("city", "") : "");
            out.put("venueState", addr != null ? addr.optString("state", "") : "");
            out.put("venueIndoor", ven != null && ven.optBoolean("indoor", false));
            out.put("broadcast", bc);
            out.put("state", state);
            out.put("completed", completed);
            out.put("myScore", myScore);
            out.put("oppScore", oppScore);
            out.put("result", result);
        } catch (Exception ignored) {
        }
        return out;
    }

    private static String extractScoreString(Object raw) {
        if (raw == null) return "";
        if (raw instanceof JSONObject) {
            JSONObject o = (JSONObject) raw;
            if (o.has("displayValue")) return o.optString("displayValue", "");
            if (o.has("value")) return String.valueOf(Math.round(o.optDouble("value", 0)));
            return "";
        }
        return String.valueOf(raw);
    }

    private static void shareSingleGameIcs(Activity activity, String teamName, JSONObject gameRow) {
        String iso = gameRow.optString("dateIso", "");
        Date start = parseIsoUtc(iso);
        if (start == null) {
            Toast.makeText(activity, "Kickoff time is still TBD for this matchup.", Toast.LENGTH_SHORT).show();
            return;
        }
        Date end = new Date(start.getTime() + 3L * 3600L * 1000L);
        SimpleDateFormat fmt = new SimpleDateFormat("yyyyMMdd'T'HHmmss'Z'", Locale.US);
        fmt.setTimeZone(TimeZone.getTimeZone("UTC"));

        String bc = gameRow.optString("broadcast", "");
        String summary = teamName + " " + gameRow.optString("atVs", "vs") + " "
                + gameRow.optString("opponentName", "Opponent")
                + (bc.isEmpty() ? "" : (" (" + bc + ")"));
        String loc = joinNonEmpty(", ",
                gameRow.optString("venueName", ""),
                gameRow.optString("venueCity", ""),
                gameRow.optString("venueState", ""));
        String uid = "sideline-single-" + gameRow.optString("eventId", String.valueOf(start.getTime()))
                + "@sidelinefamily.com";

        StringBuilder sb = new StringBuilder();
        sb.append("BEGIN:VCALENDAR\r\n");
        sb.append("VERSION:2.0\r\n");
        sb.append("PRODID:-//Sideline Family Football//Single Game Manual Export//EN\r\n");
        sb.append("CALSCALE:GREGORIAN\r\n");
        sb.append("METHOD:PUBLISH\r\n");
        sb.append("BEGIN:VEVENT\r\n");
        sb.append("UID:").append(uid).append("\r\n");
        sb.append("DTSTAMP:").append(fmt.format(new Date())).append("\r\n");
        sb.append("DTSTART:").append(fmt.format(start)).append("\r\n");
        sb.append("DTEND:").append(fmt.format(end)).append("\r\n");
        sb.append("SUMMARY:").append(escIcs(summary)).append("\r\n");
        if (!loc.isEmpty()) sb.append("LOCATION:").append(escIcs(loc)).append("\r\n");
        sb.append("DESCRIPTION:").append(escIcs("TV/Stream: " + (bc.isEmpty() ? "TBD" : bc))).append("\r\n");
        sb.append("END:VEVENT\r\n");
        sb.append("END:VCALENDAR\r\n");

        shareCacheTextFile(activity, "sideline_single_matchup.ics", sb.toString(), "text/calendar", "Add Single Game to Calendar");
    }

    // ========================================================================
    // 2. LIVE NFL & NCAA ATHLETE SEASON STAT DOSSIER + GAME LOG
    // ========================================================================

    public static void showLiveAthleteDossierSheet(
            final Activity activity,
            final UiTheme theme,
            final String league,
            final String athleteId,
            final String playerName,
            final String teamAbbrev) {
        final String safeLeague = "college-football".equals(league) ? "college-football" : "nfl";
        final String cleanName = (playerName == null || playerName.trim().isEmpty()) ? "Athlete" : playerName.trim();
        final String cleanId = athleteId == null ? "" : athleteId.replaceAll("[^0-9]", "");

        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        final Dialog dlg = createBottomSheet(activity, theme, root);

        root.addView(buildHeaderRow(activity, theme, cleanName + " • Season Dossier", dlg));
        root.addView(spaceV(activity, 8));

        final LinearLayout host = new LinearLayout(activity);
        host.setOrientation(LinearLayout.VERTICAL);
        host.addView(makeText(
                activity,
                "Loading live ESPN season totals & game-by-game log...",
                12.5f,
                theme.textSecondary,
                false));
        root.addView(host);
        dlg.show();

        IO_POOL.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    JSONObject cloudDossier = null;
                    try {
                        String url = CLOUD_API_BASE + "/api/football-hub/athlete-dossier?league="
                                + URLEncoder.encode(safeLeague, "UTF-8")
                                + "&athleteId=" + URLEncoder.encode(cleanId, "UTF-8")
                                + "&name=" + URLEncoder.encode(cleanName, "UTF-8")
                                + "&teamAbbrev=" + URLEncoder.encode(teamAbbrev == null ? "" : teamAbbrev, "UTF-8");
                        cloudDossier = EspnRosterClient.getJson(url);
                    } catch (Exception ignored) {
                    }

                    if (cloudDossier == null && !cleanId.isEmpty()) {
                        // Direct ESPN common v3 fallback when athleteId is numeric
                        JSONObject bioRoot = EspnRosterClient.getJson(
                                "https://site.web.api.espn.com/apis/common/v3/sports/football/"
                                        + safeLeague + "/athletes/" + cleanId);
                        JSONObject ovRoot = null;
                        try {
                            ovRoot = EspnRosterClient.getJson(
                                    "https://site.web.api.espn.com/apis/common/v3/sports/football/"
                                            + safeLeague + "/athletes/" + cleanId + "/overview");
                        } catch (Exception ignored) {
                        }
                        cloudDossier = buildDossierFromRawEspn(safeLeague, cleanId, bioRoot, ovRoot);
                    }

                    final JSONObject d = cloudDossier;
                    MAIN.post(new Runnable() {
                        @Override
                        public void run() {
                            host.removeAllViews();
                            if (d == null || !d.optBoolean("ok", false)) {
                                host.addView(makeText(
                                        activity,
                                        "Live ESPN profile unavailable for " + cleanName + ".",
                                        12.5f,
                                        theme.textSecondary,
                                        false));
                                return;
                            }

                            LinearLayout bioCard = makeCard(activity, theme);
                            LinearLayout top = new LinearLayout(activity);
                            top.setOrientation(LinearLayout.HORIZONTAL);
                            top.setGravity(Gravity.CENTER_VERTICAL);

                            ProStudioUi.HeadshotAvatarView avatar = new ProStudioUi.HeadshotAvatarView(activity);
                            String jrs = d.optString("jersey", "");
                            avatar.bindAvatar(
                                    d.optString("name", cleanName),
                                    jrs.isEmpty() ? d.optString("position", "") : ("#" + jrs),
                                    d.optString("headshot", ""),
                                    null,
                                    GOLD_BG);
                            LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(dp(activity, 54), dp(activity, 54));
                            alp.rightMargin = dp(activity, 12);
                            top.addView(avatar, alp);

                            LinearLayout meta = new LinearLayout(activity);
                            meta.setOrientation(LinearLayout.VERTICAL);
                            meta.addView(makeText(activity, d.optString("name", cleanName), 18f, Color.WHITE, true));
                            String lineA = joinNonEmpty(" • ",
                                    jrs.isEmpty() ? "" : ("#" + jrs),
                                    d.optString("position", ""),
                                    d.optString("teamName", d.optString("teamAbbrev", "")));
                            if (!lineA.isEmpty()) {
                                meta.addView(makeText(activity, lineA, 12f, GOLD_BG, true));
                            }
                            String lineB = joinNonEmpty(" • ",
                                    d.optString("displayHeight", ""),
                                    d.optString("displayWeight", ""),
                                    d.optString("experience", ""),
                                    d.optString("college", ""));
                            if (!lineB.isEmpty()) {
                                meta.addView(makeText(activity, lineB, 11f, theme.textSecondary, false));
                            }
                            top.addView(meta, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                            bioCard.addView(top);

                            final String tAbbr = d.optString("teamAbbrev", "");
                            final String tId = d.optString("teamId", "");
                            final String tName = d.optString("teamName", tAbbr);
                            if (!tAbbr.isEmpty()) {
                                bioCard.addView(spaceV(activity, 8));
                                TextView btnTeamSched = makePill(
                                        activity,
                                        "Open " + tAbbr + " Full Season Schedule & TV",
                                        theme.glassTileBg,
                                        GOLD_BG,
                                        11f);
                                btnTeamSched.setGravity(Gravity.CENTER);
                                btnTeamSched.setOnClickListener(new View.OnClickListener() {
                                    @Override
                                    public void onClick(View v) {
                                        showTeamSeasonScheduleSheet(activity, theme, safeLeague, tId, tAbbr, tName);
                                    }
                                });
                                bioCard.addView(btnTeamSched);
                            }
                            host.addView(bioCard);
                            host.addView(spaceV(activity, 8));

                            String injStatus = d.optString("injuryStatus", "");
                            if (!injStatus.isEmpty()) {
                                LinearLayout injCard = makeCard(activity, theme);
                                injCard.addView(makeText(
                                        activity,
                                        "INJURY REPORT • " + injStatus.toUpperCase(Locale.US),
                                        11f,
                                        CRIMSON,
                                        true));
                                String det = d.optString("injuryDetail", "");
                                if (!det.isEmpty()) {
                                    injCard.addView(spaceV(activity, 3));
                                    injCard.addView(makeText(activity, det, 12f, Color.WHITE, false));
                                }
                                host.addView(injCard);
                                host.addView(spaceV(activity, 8));
                            }

                            JSONObject nxt = d.optJSONObject("nextGame");
                            if (nxt != null) {
                                LinearLayout nxtCard = makeCard(activity, theme);
                                nxtCard.addView(makeText(activity, "NEXT SCHEDULED MATCHUP", 10f, GOLD_BG, true));
                                nxtCard.addView(spaceV(activity, 3));
                                String nxtLine = joinNonEmpty(" • ",
                                        nxt.optString("shortName", ""),
                                        formatIsoShort(nxt.optString("dateIso", "")),
                                        nxt.optString("broadcast", ""));
                                nxtCard.addView(makeText(activity, nxtLine, 13f, Color.WHITE, true));
                                host.addView(nxtCard);
                                host.addView(spaceV(activity, 8));
                            }

                            // Season Totals
                            LinearLayout statsCard = makeCard(activity, theme);
                            statsCard.addView(makeText(
                                    activity,
                                    d.optString("seasonCategoryTitle", "CURRENT SEASON TOTALS").toUpperCase(Locale.US),
                                    10.5f,
                                    GOLD_BG,
                                    true));
                            statsCard.addView(spaceV(activity, 6));
                            JSONArray sArr = d.optJSONArray("seasonStats");
                            if (sArr == null || sArr.length() == 0) {
                                statsCard.addView(makeText(
                                        activity,
                                        "No recorded on-field season statistics published by ESPN yet.",
                                        12f,
                                        theme.textSecondary,
                                        false));
                            } else {
                                HorizontalScrollView hsv = new HorizontalScrollView(activity);
                                hsv.setHorizontalScrollBarEnabled(false);
                                LinearLayout strip = new LinearLayout(activity);
                                strip.setOrientation(LinearLayout.HORIZONTAL);
                                for (int i = 0; i < sArr.length(); i++) {
                                    JSONObject st = sArr.optJSONObject(i);
                                    if (st == null) continue;
                                    LinearLayout tile = new LinearLayout(activity);
                                    tile.setOrientation(LinearLayout.VERTICAL);
                                    tile.setGravity(Gravity.CENTER);
                                    tile.setPadding(dp(activity, 12), dp(activity, 8), dp(activity, 12), dp(activity, 8));
                                    tile.setBackground(UiTheme.roundedShape(activity, 0x22FFFFFF, 12f, theme.glassRimStroke, 1f));
                                    tile.addView(makeText(activity, st.optString("label", ""), 10f, GOLD_BG, true));
                                    TextView valTv = makeText(activity, st.optString("value", "0"), 17f, Color.WHITE, true);
                                    ProStudioUi.applyTabularDisplay(valTv, 0.02f);
                                    tile.addView(valTv);
                                    strip.addView(tile);
                                    if (i < sArr.length() - 1) strip.addView(spaceH(activity, 6));
                                }
                                hsv.addView(strip);
                                statsCard.addView(hsv);
                            }
                            host.addView(statsCard);
                            host.addView(spaceV(activity, 8));

                            // Recent Game Log
                            LinearLayout logCard = makeCard(activity, theme);
                            logCard.addView(makeText(activity, "RECENT GAME-BY-GAME LOG", 10.5f, GOLD_BG, true));
                            logCard.addView(spaceV(activity, 6));
                            JSONArray gArr = d.optJSONArray("recentGames");
                            if (gArr == null || gArr.length() == 0) {
                                logCard.addView(makeText(
                                        activity,
                                        "No recent game-log splits published for this athlete yet.",
                                        12f,
                                        theme.textSecondary,
                                        false));
                            } else {
                                for (int i = 0; i < gArr.length(); i++) {
                                    JSONObject gr = gArr.optJSONObject(i);
                                    if (gr == null) continue;
                                    LinearLayout rRow = new LinearLayout(activity);
                                    rRow.setOrientation(LinearLayout.VERTICAL);
                                    rRow.setPadding(dp(activity, 10), dp(activity, 7), dp(activity, 10), dp(activity, 7));
                                    rRow.setBackground(UiTheme.roundedShape(activity, 0x16FFFFFF, 10f, 0, 0f));

                                    String head = joinNonEmpty(" ",
                                            gr.optString("atVs", "vs"),
                                            gr.optString("opponentAbbrev", ""),
                                            gr.optString("gameResult", ""),
                                            gr.optString("score", ""));
                                    rRow.addView(makeText(activity, head, 12.5f, Color.WHITE, true));
                                    String sl = gr.optString("statLine", "");
                                    if (!sl.isEmpty()) {
                                        rRow.addView(makeText(activity, sl, 11f, GOLD_BG, false));
                                    }
                                    logCard.addView(rRow);
                                    if (i < gArr.length() - 1) logCard.addView(spaceV(activity, 5));
                                }
                            }
                            host.addView(logCard);
                        }
                    });
                } catch (final Exception e) {
                    MAIN.post(new Runnable() {
                        @Override
                        public void run() {
                            host.removeAllViews();
                            host.addView(makeText(
                                    activity,
                                    "Unable to fetch live ESPN dossier (" + e.getMessage() + ").",
                                    12.5f,
                                    theme.textSecondary,
                                    false));
                        }
                    });
                }
            }
        });
    }

    private static JSONObject buildDossierFromRawEspn(
            String league, String athleteId, JSONObject bioRoot, JSONObject ovRoot) {
        JSONObject out = new JSONObject();
        try {
            JSONObject ath = bioRoot.has("athlete") ? bioRoot.optJSONObject("athlete") : bioRoot;
            if (ath == null) ath = new JSONObject();
            JSONObject tm = ath.optJSONObject("team");
            JSONObject pos = ath.optJSONObject("position");
            JSONObject col = ath.optJSONObject("college");

            out.put("ok", true);
            out.put("league", league);
            out.put("athleteId", athleteId);
            out.put("name", ath.optString("displayName", "Athlete"));
            out.put("jersey", ath.optString("jersey", ""));
            out.put("position", pos != null ? pos.optString("abbreviation", "") : "");
            out.put("teamId", tm != null ? tm.optString("id", "") : "");
            out.put("teamName", tm != null ? tm.optString("displayName", "") : "");
            out.put("teamAbbrev", tm != null ? tm.optString("abbreviation", "") : "");
            out.put("headshot", EspnRosterClient.extractHeadshotUrl(ath, league));
            out.put("displayHeight", ath.optString("displayHeight", ""));
            out.put("displayWeight", ath.optString("displayWeight", ""));
            out.put("experience", ath.optString("displayExperience", ""));
            out.put("college", col != null ? col.optString("name", "") : "");

            JSONArray sArr = new JSONArray();
            JSONObject ovStats = ovRoot != null ? ovRoot.optJSONObject("statistics") : null;
            if (ovStats != null) {
                out.put("seasonCategoryTitle", ovStats.optString("displayName", "CURRENT SEASON"));
                JSONArray labels = ovStats.optJSONArray("labels");
                JSONArray splits = ovStats.optJSONArray("splits");
                JSONObject sp0 = (splits != null && splits.length() > 0) ? splits.optJSONObject(0) : null;
                JSONArray vals = sp0 != null ? sp0.optJSONArray("stats") : null;
                if (labels != null && vals != null) {
                    int lim = Math.min(10, Math.min(labels.length(), vals.length()));
                    for (int i = 0; i < lim; i++) {
                        JSONObject item = new JSONObject();
                        item.put("label", labels.optString(i, ""));
                        item.put("value", vals.optString(i, "0"));
                        sArr.put(item);
                    }
                }
            }
            out.put("seasonStats", sArr);

            JSONArray gArr = new JSONArray();
            JSONObject gl = ovRoot != null ? ovRoot.optJSONObject("gameLog") : null;
            JSONArray glStats = gl != null ? gl.optJSONArray("statistics") : null;
            JSONObject gl0 = (glStats != null && glStats.length() > 0) ? glStats.optJSONObject(0) : null;
            JSONObject evMap = gl != null ? gl.optJSONObject("events") : null;
            if (gl0 != null) {
                JSONArray labels = gl0.optJSONArray("labels");
                JSONArray evs = gl0.optJSONArray("events");
                if (evs != null) {
                    for (int i = 0; i < Math.min(6, evs.length()); i++) {
                        JSONObject row = evs.optJSONObject(i);
                        if (row == null) continue;
                        String eid = row.optString("eventId", "");
                        JSONObject meta = evMap != null ? evMap.optJSONObject(eid) : null;
                        JSONObject opp = meta != null ? meta.optJSONObject("opponent") : null;
                        JSONArray vals = row.optJSONArray("stats");
                        StringBuilder sb = new StringBuilder();
                        if (labels != null && vals != null) {
                            for (int k = 0; k < Math.min(6, Math.min(labels.length(), vals.length())); k++) {
                                if (sb.length() > 0) sb.append(" • ");
                                sb.append(labels.optString(k)).append(" ").append(vals.optString(k));
                            }
                        }
                        JSONObject gr = new JSONObject();
                        gr.put("atVs", meta != null ? meta.optString("atVs", "vs") : "vs");
                        gr.put("opponentAbbrev", opp != null ? opp.optString("abbreviation", "") : "");
                        gr.put("gameResult", meta != null ? meta.optString("gameResult", "") : "");
                        gr.put("score", meta != null ? meta.optString("score", "") : "");
                        gr.put("statLine", sb.toString());
                        gArr.put(gr);
                    }
                }
            }
            out.put("recentGames", gArr);
        } catch (Exception ignored) {
        }
        return out;
    }

    // ========================================================================
    // 3. OFFICIAL .CSV SPREADSHEET EXPORTER (SINGLE GAME & FULL SEASON)
    // ========================================================================

    private static final class CsvAthleteAgg {
        final String athlete;
        final String team;
        final Set<String> games = new HashSet<>();
        int points;
        int tds;
        int conversions;
        int fieldGoals;
        int scoringPlays;
        int defensivePlays;
        int turnovers;
        int penalties;
        int snaps;

        CsvAthleteAgg(String athlete, String team) {
            this.athlete = athlete;
            this.team = team;
        }
    }

    public static void showCsvExporterSheet(
            final Activity activity,
            final UiTheme theme,
            final GameState currentGame,
            final List<SidelineDatabaseHelper.SavedGameSummary> savedSummaries) {
        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        final Dialog dlg = createBottomSheet(activity, theme, root);

        root.addView(buildHeaderRow(activity, theme, "Official .CSV Stat Sheet Exporter", dlg));
        root.addView(spaceV(activity, 8));

        LinearLayout card = makeCard(activity, theme);
        card.addView(makeText(
                activity,
                "GOOGLE SHEETS • EXCEL • MAXPREPS • LEAGUE PORTALS",
                10f,
                GOLD_BG,
                true));
        card.addView(spaceV(activity, 5));
        card.addView(makeText(
                activity,
                "Exports clean UTF-8 .csv spreadsheets containing 100% real logged plays, scores, and BAYFL snaps—zero synthetic numbers.",
                12f,
                theme.textSecondary,
                false));
        card.addView(spaceV(activity, 10));

        TextView btnSingle = makePill(
                activity,
                "Export Current Game (.CSV) — " + currentGame.awayName + " vs " + currentGame.homeName,
                GOLD_BG,
                GOLD_FG,
                11.5f);
        btnSingle.setGravity(Gravity.CENTER);
        btnSingle.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                exportCurrentGameCsv(activity, currentGame);
            }
        });
        card.addView(btnSingle);
        card.addView(spaceV(activity, 8));

        final int savedCount = savedSummaries == null ? 0 : savedSummaries.size();
        TextView btnSeason = makePill(
                activity,
                "Export Full Saved Season (.CSV) (" + savedCount + " archived games)",
                theme.glassTileBg,
                Color.WHITE,
                11.5f);
        btnSeason.setGravity(Gravity.CENTER);
        btnSeason.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                exportFullSeasonCsv(activity, currentGame, savedSummaries);
            }
        });
        card.addView(btnSeason);
        root.addView(card);
        root.addView(spaceV(activity, 10));

        List<GameState> oneList = new ArrayList<>();
        oneList.add(currentGame);
        List<CsvAthleteAgg> preview = aggregateCsvAthletes(oneList);
        LinearLayout prevCard = makeCard(activity, theme);
        prevCard.addView(makeText(
                activity,
                "CURRENT GAME LOGGED ATHLETES (" + preview.size() + ")",
                10.5f,
                GOLD_BG,
                true));
        prevCard.addView(spaceV(activity, 6));
        if (preview.isEmpty()) {
            prevCard.addView(makeText(
                    activity,
                    "No individual athlete plays or snaps logged in this matchup yet.",
                    12f,
                    theme.textSecondary,
                    false));
        } else {
            for (int i = 0; i < Math.min(10, preview.size()); i++) {
                CsvAthleteAgg a = preview.get(i);
                prevCard.addView(makeText(
                        activity,
                        a.athlete + " (" + a.team + ")  •  " + a.points + " PTS • " + a.tds + " TD • " + a.snaps + " SNAPS",
                        12f,
                        Color.WHITE,
                        true));
                prevCard.addView(spaceV(activity, 4));
            }
        }
        root.addView(prevCard);
        dlg.show();
    }

    private static List<CsvAthleteAgg> aggregateCsvAthletes(List<GameState> games) {
        Map<String, CsvAthleteAgg> map = new LinkedHashMap<>();
        for (int idx = 0; idx < games.size(); idx++) {
            GameState g = games.get(idx);
            if (g == null) continue;
            String gKey = g.sqliteId > 0 ? String.valueOf(g.sqliteId) : ("g" + idx);
            for (Map.Entry<String, Integer> e : g.playerSnaps.entrySet()) {
                String tag = e.getKey();
                int sn = e.getValue() == null ? 0 : e.getValue();
                if (tag == null || tag.trim().isEmpty() || sn <= 0) continue;
                String k = g.homeName + "::" + tag.trim();
                CsvAthleteAgg agg = map.get(k);
                if (agg == null) {
                    agg = new CsvAthleteAgg(tag.trim(), g.homeName);
                    map.put(k, agg);
                }
                agg.snaps += sn;
                agg.games.add(gKey);
            }
            for (GameState.PlayEntry pl : g.plays) {
                if (pl.player == null || pl.player.trim().isEmpty()) continue;
                String tag = pl.player.trim();
                String tm = (pl.teamName != null && !pl.teamName.isEmpty())
                        ? pl.teamName
                        : ("home".equals(pl.side) ? g.homeName : g.awayName);
                String k = tm + "::" + tag;
                CsvAthleteAgg agg = map.get(k);
                if (agg == null) {
                    agg = new CsvAthleteAgg(tag, tm);
                    map.put(k, agg);
                }
                agg.games.add(gKey);
                agg.points += pl.points;
                String lbl = pl.label == null ? "" : pl.label.toLowerCase(Locale.US);
                if (pl.points >= 6 || lbl.contains("touchdown")) agg.tds++;
                if ((pl.points == 1 || pl.points == 2) && !lbl.contains("safety")) agg.conversions++;
                if (pl.points == 3 || pl.points == 4 || lbl.contains("field goal")) agg.fieldGoals++;
                if (pl.points > 0) agg.scoringPlays++;
                if (lbl.contains("sack") || lbl.contains("tackle") || lbl.contains("flag") || lbl.contains("stop")) {
                    agg.defensivePlays++;
                }
                if (lbl.contains("interception") || lbl.contains("fumble") || lbl.contains("pick")) {
                    agg.turnovers++;
                }
                if (lbl.contains("penalty") || lbl.contains("holding") || lbl.contains("offside") || lbl.contains("foul")) {
                    agg.penalties++;
                }
            }
        }
        List<CsvAthleteAgg> out = new ArrayList<>(map.values());
        Collections.sort(out, new Comparator<CsvAthleteAgg>() {
            @Override
            public int compare(CsvAthleteAgg a, CsvAthleteAgg b) {
                if (b.points != a.points) return b.points - a.points;
                return b.snaps - a.snaps;
            }
        });
        return out;
    }

    private static void exportCurrentGameCsv(Activity activity, GameState g) {
        StringBuilder sb = new StringBuilder("\uFEFF");
        appendCsvRow(sb, "SIDELINE FAMILY OFFICIAL GAME STAT SHEET (.CSV)");
        appendCsvRow(sb, "Matchup", g.awayName + " vs " + g.homeName, "Division", g.levelId);
        appendCsvRow(sb, "Away Team", g.awayName, "Away Score", String.valueOf(g.awayScore));
        appendCsvRow(sb, "Home Team", g.homeName, "Home Score", String.valueOf(g.homeScore));
        sb.append("\r\n");
        appendCsvRow(sb, "Athlete", "Team", "Points", "TDs", "PAT/2PT", "Field Goals", "Def Stops/Sacks", "Turnovers", "Penalties", "Logged Snaps");

        List<GameState> one = new ArrayList<>();
        one.add(g);
        for (CsvAthleteAgg a : aggregateCsvAthletes(one)) {
            appendCsvRow(sb,
                    a.athlete, a.team,
                    String.valueOf(a.points), String.valueOf(a.tds),
                    String.valueOf(a.conversions), String.valueOf(a.fieldGoals),
                    String.valueOf(a.defensivePlays), String.valueOf(a.turnovers),
                    String.valueOf(a.penalties), String.valueOf(a.snaps));
        }
        sb.append("\r\n");
        appendCsvRow(sb, "PLAY-BY-PLAY LOG");
        appendCsvRow(sb, "Period", "Clock", "Team", "Athlete", "Play", "Points", "Away Score", "Home Score");
        for (GameState.PlayEntry pl : g.plays) {
            appendCsvRow(sb,
                    pl.periodLabel, pl.time, pl.teamName, pl.player, pl.label,
                    String.valueOf(pl.points), String.valueOf(pl.awayScore), String.valueOf(pl.homeScore));
        }
        shareCacheTextFile(activity, "sideline_game_boxscore.csv", sb.toString(), "text/csv", "Export Game Stat Sheet (.CSV)");
    }

    private static void exportFullSeasonCsv(
            Activity activity,
            GameState currentGame,
            List<SidelineDatabaseHelper.SavedGameSummary> savedSummaries) {
        List<GameState> games = new ArrayList<>();
        if (savedSummaries != null && !savedSummaries.isEmpty()) {
            for (SidelineDatabaseHelper.SavedGameSummary s : savedSummaries) {
                GameState parsed = GameState.fromJsonString(s.stateJson);
                if (parsed != null) {
                    parsed.sqliteId = s.id;
                    games.add(parsed);
                }
            }
        } else if (currentGame != null) {
            games.add(currentGame);
        }

        StringBuilder sb = new StringBuilder("\uFEFF");
        appendCsvRow(sb, "SIDELINE FAMILY CUMULATIVE SEASON STATS (.CSV)");
        appendCsvRow(sb, "Games Included", String.valueOf(games.size()));
        sb.append("\r\n");
        appendCsvRow(sb, "GAME ARCHIVE");
        appendCsvRow(sb, "Title", "Division", "Away Team", "Away Score", "Home Team", "Home Score", "Status");
        for (GameState g : games) {
            appendCsvRow(sb, g.title, g.levelId, g.awayName, String.valueOf(g.awayScore), g.homeName, String.valueOf(g.homeScore), g.status);
        }
        sb.append("\r\n");
        appendCsvRow(sb, "CUMULATIVE ATHLETE TOTALS");
        appendCsvRow(sb, "Athlete", "Team", "Games", "Points", "TDs", "PAT/2PT", "Field Goals", "Def Stops/Sacks", "Turnovers", "Penalties", "Total Snaps");
        for (CsvAthleteAgg a : aggregateCsvAthletes(games)) {
            appendCsvRow(sb,
                    a.athlete, a.team, String.valueOf(a.games.size()),
                    String.valueOf(a.points), String.valueOf(a.tds),
                    String.valueOf(a.conversions), String.valueOf(a.fieldGoals),
                    String.valueOf(a.defensivePlays), String.valueOf(a.turnovers),
                    String.valueOf(a.penalties), String.valueOf(a.snaps));
        }
        shareCacheTextFile(activity, "sideline_season_stats.csv", sb.toString(), "text/csv", "Export Season Stat Sheet (.CSV)");
    }

    private static void appendCsvRow(StringBuilder sb, String... cells) {
        for (int i = 0; i < cells.length; i++) {
            if (i > 0) sb.append(',');
            String s = cells[i] == null ? "" : cells[i];
            if (s.contains(",") || s.contains("\"") || s.contains("\n") || s.contains("\r")) {
                sb.append('"').append(s.replace("\"", "\"\"")).append('"');
            } else {
                sb.append(s);
            }
        }
        sb.append("\r\n");
    }

    // ========================================================================
    // 4. OPPONENT SCOUTING NOTEBOOK & GAMEDAY SCOREBOARD COUNTER BANNER
    // ========================================================================

    public static List<JSONObject> getMatchingScoutNotes(Context ctx, String awayName, String homeName) {
        List<JSONObject> all = loadJsonArrayPref(ctx, KEY_SCOUT_JSON);
        List<JSONObject> hits = new ArrayList<>();
        String a = awayName == null ? "" : awayName.trim().toLowerCase(Locale.US);
        String h = homeName == null ? "" : homeName.trim().toLowerCase(Locale.US);
        if (a.isEmpty() && h.isEmpty()) return hits;
        for (JSONObject o : all) {
            String opp = o.optString("opponent", "").trim().toLowerCase(Locale.US);
            if (opp.isEmpty()) continue;
            if ((!a.isEmpty() && (opp.contains(a) || a.contains(opp)))
                    || (!h.isEmpty() && (opp.contains(h) || h.contains(opp)))) {
                hits.add(o);
            }
        }
        return hits;
    }

    public static View buildScoreboardScoutBannerOrNull(
            final Activity activity,
            final UiTheme theme,
            final GameState currentGame,
            final Runnable onUpdated) {
        List<JSONObject> hits = getMatchingScoutNotes(activity, currentGame.awayName, currentGame.homeName);
        if (hits.isEmpty()) return null;

        JSONObject first = hits.get(0);
        LinearLayout bar = new LinearLayout(activity);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(activity, 12), dp(activity, 8), dp(activity, 12), dp(activity, 8));
        bar.setBackground(UiTheme.roundedShape(activity, 0x26FCC934, 16f, GOLD_BG, 1.2f));

        LinearLayout copy = new LinearLayout(activity);
        copy.setOrientation(LinearLayout.VERTICAL);
        copy.addView(makeText(
                activity,
                "SCOUTING COUNTER SHEET (" + hits.size() + (hits.size() == 1 ? " NOTE)" : " NOTES)"),
                10f,
                GOLD_BG,
                true));
        String sit = first.optString("situation", "");
        String preview = first.optString("opponent", "")
                + (sit.isEmpty() ? "" : (" [" + sit + "]"))
                + " — " + first.optString("note", "");
        TextView sub = makeText(activity, preview, 11.5f, Color.WHITE, false);
        sub.setMaxLines(2);
        sub.setEllipsize(TextUtils.TruncateAt.END);
        copy.addView(sub);
        bar.addView(copy, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        bar.addView(spaceH(activity, 8));

        TextView btn = makePill(activity, "Open Scout", GOLD_BG, GOLD_FG, 10.5f);
        btn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showOpponentScoutNotebookSheet(activity, theme, currentGame, onUpdated);
            }
        });
        bar.addView(btn);
        return bar;
    }

    public static void showOpponentScoutNotebookSheet(
            final Activity activity,
            final UiTheme theme,
            final GameState currentGame,
            final Runnable onUpdated) {
        final LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        final Dialog dlg = createBottomSheet(activity, theme, root);

        final Runnable[] renderRef = new Runnable[1];
        renderRef[0] = new Runnable() {
            @Override
            public void run() {
                root.removeAllViews();
                root.addView(buildHeaderRow(activity, theme, "Opponent Scouting Notebook", dlg));
                root.addView(spaceV(activity, 8));

                LinearLayout form = makeCard(activity, theme);
                form.addView(makeText(activity, "LOG REAL OPPONENT TENDENCY & COUNTER CALL", 10f, GOLD_BG, true));
                form.addView(spaceV(activity, 6));
                final EditText etOpp = makeInput(activity, theme, currentGame.awayName, "Opponent Team Name");
                final EditText etSit = makeInput(activity, theme, "", "Down / Situation (e.g. 3rd & Short, Red Zone)");
                final EditText etForm = makeInput(activity, theme, "", "Formation / Key Jersey # (e.g. Trips Rt • #7)");
                final EditText etNote = makeInput(activity, theme, "", "Tendency & Counter Call");
                form.addView(etOpp);
                form.addView(spaceV(activity, 6));
                form.addView(etSit);
                form.addView(spaceV(activity, 6));
                form.addView(etForm);
                form.addView(spaceV(activity, 6));
                form.addView(etNote);
                form.addView(spaceV(activity, 8));

                TextView btnSave = makePill(activity, "Save Scouting Note", GOLD_BG, GOLD_FG, 11.5f);
                btnSave.setGravity(Gravity.CENTER);
                btnSave.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        String opp = etOpp.getText().toString().trim();
                        String note = etNote.getText().toString().trim();
                        if (opp.isEmpty() || note.isEmpty()) {
                            Toast.makeText(activity, "Enter opponent team and scouting note.", Toast.LENGTH_SHORT).show();
                            return;
                        }
                        try {
                            JSONObject o = new JSONObject();
                            o.put("id", "sc_" + System.currentTimeMillis());
                            o.put("opponent", opp);
                            o.put("situation", etSit.getText().toString().trim());
                            o.put("formation", etForm.getText().toString().trim());
                            o.put("note", note);
                            List<JSONObject> list = loadJsonArrayPref(activity, KEY_SCOUT_JSON);
                            list.add(0, o);
                            saveJsonArrayPref(activity, KEY_SCOUT_JSON, list);
                            if (onUpdated != null) onUpdated.run();
                            renderRef[0].run();
                        } catch (Exception ignored) {
                        }
                    }
                });
                form.addView(btnSave);
                root.addView(form);
                root.addView(spaceV(activity, 8));

                final List<JSONObject> all = loadJsonArrayPref(activity, KEY_SCOUT_JSON);
                if (all.isEmpty()) {
                    root.addView(makeText(
                            activity,
                            "No scouting notes logged yet. Starts 100% blank—notes pop up automatically above the Scoreboard when you face that team.",
                            12f,
                            theme.textSecondary,
                            false));
                } else {
                    for (int i = 0; i < all.size(); i++) {
                        final JSONObject n = all.get(i);
                        final String nid = n.optString("id", "");
                        LinearLayout item = makeCard(activity, theme);
                        LinearLayout top = new LinearLayout(activity);
                        top.setOrientation(LinearLayout.HORIZONTAL);
                        top.setGravity(Gravity.CENTER_VERTICAL);
                        String head = joinNonEmpty(" • ",
                                n.optString("opponent", ""),
                                n.optString("situation", ""),
                                n.optString("formation", ""));
                        top.addView(makeText(activity, head, 12f, GOLD_BG, true),
                                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        TextView del = makePill(activity, "Delete", theme.glassTileBg, CRIMSON, 10f);
                        del.setOnClickListener(new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                List<JSONObject> next = new ArrayList<>();
                                for (JSONObject x : all) {
                                    if (!nid.equals(x.optString("id", ""))) next.add(x);
                                }
                                saveJsonArrayPref(activity, KEY_SCOUT_JSON, next);
                                if (onUpdated != null) onUpdated.run();
                                renderRef[0].run();
                            }
                        });
                        top.addView(del);
                        item.addView(top);
                        item.addView(spaceV(activity, 4));
                        item.addView(makeText(activity, n.optString("note", ""), 13f, Color.WHITE, false));
                        root.addView(item);
                        root.addView(spaceV(activity, 6));
                    }
                }
            }
        };
        renderRef[0].run();
        dlg.show();
    }

    // ========================================================================
    // 5. YOUTH SIDELINE HARD-HIT / INJURY LOG & PARENT EMERGENCY CONTACT VAULT
    // ========================================================================

    public static void showSidelineInjuryAndEmergencySheet(
            final Activity activity,
            final UiTheme theme,
            final GameState currentGame,
            final List<GameState.RosterPlayer> rosterPlayers) {
        final LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        final Dialog dlg = createBottomSheet(activity, theme, root);

        final String[] tab = {"incidents"};
        final Runnable[] renderRef = new Runnable[1];
        renderRef[0] = new Runnable() {
            @Override
            public void run() {
                root.removeAllViews();
                root.addView(buildHeaderRow(activity, theme, "Sideline Safety & Emergency Vault", dlg));
                root.addView(spaceV(activity, 6));

                LinearLayout notice = new LinearLayout(activity);
                notice.setOrientation(LinearLayout.VERTICAL);
                notice.setPadding(dp(activity, 10), dp(activity, 8), dp(activity, 10), dp(activity, 8));
                notice.setBackground(UiTheme.roundedShape(activity, 0x22FCC934, 14f, GOLD_BG, 1f));
                notice.addView(makeText(
                        activity,
                        "CDC HEADS UP SIDELINE NOTE: Observational timestamp log only (not medical advice). When in doubt after any head impact, sit the athlete out until cleared by a licensed healthcare professional.",
                        11f,
                        Color.WHITE,
                        false));
                root.addView(notice);
                root.addView(spaceV(activity, 8));

                final List<JSONObject> incidents = loadJsonArrayPref(activity, KEY_INJURY_LOG_JSON);
                final JSONObject contacts = loadJsonObjPref(activity, KEY_EMERGENCY_JSON);

                LinearLayout tabs = new LinearLayout(activity);
                tabs.setOrientation(LinearLayout.HORIZONTAL);
                TextView t1 = makePill(
                        activity,
                        "Incident Log (" + incidents.size() + ")",
                        "incidents".equals(tab[0]) ? GOLD_BG : theme.glassTileBg,
                        "incidents".equals(tab[0]) ? GOLD_FG : Color.WHITE,
                        11f);
                t1.setGravity(Gravity.CENTER);
                t1.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        tab[0] = "incidents";
                        renderRef[0].run();
                    }
                });
                tabs.addView(t1, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                tabs.addView(spaceH(activity, 6));

                TextView t2 = makePill(
                        activity,
                        "Emergency Cards (" + contacts.length() + ")",
                        "contacts".equals(tab[0]) ? GOLD_BG : theme.glassTileBg,
                        "contacts".equals(tab[0]) ? GOLD_FG : Color.WHITE,
                        11f);
                t2.setGravity(Gravity.CENTER);
                t2.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        tab[0] = "contacts";
                        renderRef[0].run();
                    }
                });
                tabs.addView(t2, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                root.addView(tabs);
                root.addView(spaceV(activity, 8));

                if ("incidents".equals(tab[0])) {
                    LinearLayout form = makeCard(activity, theme);
                    form.addView(makeText(activity, "TIMESTAMP SIDELINE OBSERVATION", 10f, GOLD_BG, true));
                    form.addView(spaceV(activity, 6));
                    final EditText etAth = makeInput(activity, theme, "", "Athlete Name & #");
                    String curClock = "P" + currentGame.period + " • " + GameState.formatClock(currentGame.clockSeconds);
                    final EditText etClk = makeInput(activity, theme, curClock, "Period & Game Clock");
                    final EditText etNotes = makeInput(activity, theme, "", "Play / Action Taken (e.g. Held out, parent notified)");
                    form.addView(etAth);
                    form.addView(spaceV(activity, 6));
                    form.addView(etClk);
                    form.addView(spaceV(activity, 6));

                    final List<CheckBox> boxes = new ArrayList<>();
                    for (String sym : CDC_SYMPTOMS) {
                        CheckBox cb = new CheckBox(activity);
                        cb.setText(sym);
                        cb.setTextColor(Color.WHITE);
                        cb.setTextSize(12f);
                        boxes.add(cb);
                        form.addView(cb);
                    }
                    form.addView(spaceV(activity, 6));
                    form.addView(etNotes);
                    form.addView(spaceV(activity, 8));

                    TextView btnLog = makePill(activity, "Log Timestamped Observation", GOLD_BG, GOLD_FG, 11.5f);
                    btnLog.setGravity(Gravity.CENTER);
                    btnLog.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            String ath = etAth.getText().toString().trim();
                            if (ath.isEmpty()) {
                                Toast.makeText(activity, "Enter athlete name.", Toast.LENGTH_SHORT).show();
                                return;
                            }
                            try {
                                JSONArray syms = new JSONArray();
                                for (CheckBox cb : boxes) {
                                    if (cb.isChecked()) syms.put(cb.getText().toString());
                                }
                                JSONObject rec = new JSONObject();
                                rec.put("id", "inj_" + System.currentTimeMillis());
                                rec.put("athlete", ath);
                                rec.put("matchup", currentGame.awayName + " vs " + currentGame.homeName);
                                rec.put("clock", etClk.getText().toString().trim());
                                rec.put("date", new SimpleDateFormat("MMM d, h:mm a", Locale.US).format(new Date()));
                                rec.put("symptoms", syms);
                                rec.put("notes", etNotes.getText().toString().trim());
                                incidents.add(0, rec);
                                saveJsonArrayPref(activity, KEY_INJURY_LOG_JSON, incidents);
                                renderRef[0].run();
                            } catch (Exception ignored) {
                            }
                        }
                    });
                    form.addView(btnLog);
                    root.addView(form);
                    root.addView(spaceV(activity, 8));

                    if (incidents.isEmpty()) {
                        root.addView(makeText(
                                activity,
                                "No sideline incidents logged. Stored strictly on-device.",
                                12f,
                                theme.textSecondary,
                                false));
                    } else {
                        for (final JSONObject it : incidents) {
                            final String id = it.optString("id", "");
                            LinearLayout ic = makeCard(activity, theme);
                            ic.addView(makeText(
                                    activity,
                                    it.optString("athlete", "") + "  •  " + it.optString("clock", "") + " (" + it.optString("date", "") + ")",
                                    13f,
                                    GOLD_BG,
                                    true));
                            JSONArray sy = it.optJSONArray("symptoms");
                            if (sy != null && sy.length() > 0) {
                                StringBuilder sb = new StringBuilder("Observed: ");
                                for (int k = 0; k < sy.length(); k++) {
                                    if (k > 0) sb.append(", ");
                                    sb.append(sy.optString(k));
                                }
                                ic.addView(spaceV(activity, 3));
                                ic.addView(makeText(activity, sb.toString(), 11.5f, CRIMSON, true));
                            }
                            String nt = it.optString("notes", "");
                            if (!nt.isEmpty()) {
                                ic.addView(spaceV(activity, 3));
                                ic.addView(makeText(activity, nt, 12f, Color.WHITE, false));
                            }
                            ic.addView(spaceV(activity, 6));
                            LinearLayout acts = new LinearLayout(activity);
                            acts.setOrientation(LinearLayout.HORIZONTAL);
                            TextView sh = makePill(activity, "Share Note", GOLD_BG, GOLD_FG, 10.5f);
                            sh.setOnClickListener(new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    String msg = "SIDELINE OBSERVATION — " + it.optString("athlete", "")
                                            + "\nMatchup: " + it.optString("matchup", "") + " (" + it.optString("clock", "") + ")"
                                            + "\nLogged: " + it.optString("date", "")
                                            + (it.optString("notes", "").isEmpty() ? "" : ("\nNotes: " + it.optString("notes", "")));
                                    sharePlainText(activity, msg, "Share Sideline Incident Note");
                                }
                            });
                            acts.addView(sh);
                            acts.addView(spaceH(activity, 8));
                            TextView dl = makePill(activity, "Delete", theme.glassTileBg, CRIMSON, 10.5f);
                            dl.setOnClickListener(new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    List<JSONObject> next = new ArrayList<>();
                                    for (JSONObject x : incidents) {
                                        if (!id.equals(x.optString("id", ""))) next.add(x);
                                    }
                                    saveJsonArrayPref(activity, KEY_INJURY_LOG_JSON, next);
                                    renderRef[0].run();
                                }
                            });
                            acts.addView(dl);
                            ic.addView(acts);
                            root.addView(ic);
                            root.addView(spaceV(activity, 6));
                        }
                    }
                } else {
                    LinearLayout form = makeCard(activity, theme);
                    form.addView(makeText(activity, "ADD PARENT EMERGENCY CONTACT & ALLERGY CARD", 10f, GOLD_BG, true));
                    form.addView(spaceV(activity, 6));
                    final EditText etAth = makeInput(activity, theme, "", "Athlete Name & #");
                    final EditText etParent = makeInput(activity, theme, "", "Parent / Guardian Name");
                    final EditText etPhone = makeInput(activity, theme, "", "Emergency Phone #");
                    final EditText etMed = makeInput(activity, theme, "", "Allergies / Inhaler / Medical Note");
                    form.addView(etAth);
                    form.addView(spaceV(activity, 6));
                    form.addView(etParent);
                    form.addView(spaceV(activity, 6));
                    form.addView(etPhone);
                    form.addView(spaceV(activity, 6));
                    form.addView(etMed);
                    form.addView(spaceV(activity, 8));

                    TextView btnSave = makePill(activity, "Save Emergency Card", GOLD_BG, GOLD_FG, 11.5f);
                    btnSave.setGravity(Gravity.CENTER);
                    btnSave.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            String ath = etAth.getText().toString().trim();
                            if (ath.isEmpty()) return;
                            try {
                                JSONObject c = new JSONObject();
                                c.put("guardian", etParent.getText().toString().trim());
                                c.put("phone", etPhone.getText().toString().trim());
                                c.put("medical", etMed.getText().toString().trim());
                                contacts.put(ath, c);
                                saveJsonObjPref(activity, KEY_EMERGENCY_JSON, contacts);
                                renderRef[0].run();
                            } catch (Exception ignored) {
                            }
                        }
                    });
                    form.addView(btnSave);
                    root.addView(form);
                    root.addView(spaceV(activity, 8));

                    Iterator<String> keys = contacts.keys();
                    if (!keys.hasNext()) {
                        root.addView(makeText(
                                activity,
                                "No emergency contact cards saved yet.",
                                12f,
                                theme.textSecondary,
                                false));
                    } else {
                        while (keys.hasNext()) {
                            final String athKey = keys.next();
                            final JSONObject c = contacts.optJSONObject(athKey);
                            if (c == null) continue;
                            LinearLayout card = makeCard(activity, theme);
                            card.addView(makeText(activity, athKey, 14f, Color.WHITE, true));
                            String pLine = joinNonEmpty(" • ", c.optString("guardian", ""), c.optString("phone", ""));
                            if (!pLine.isEmpty()) {
                                card.addView(makeText(activity, pLine, 12f, GOLD_BG, true));
                            }
                            String med = c.optString("medical", "");
                            if (!med.isEmpty()) {
                                card.addView(makeText(activity, "Medical/Allergy: " + med, 11.5f, theme.textSecondary, false));
                            }
                            card.addView(spaceV(activity, 6));
                            LinearLayout row = new LinearLayout(activity);
                            row.setOrientation(LinearLayout.HORIZONTAL);
                            final String ph = c.optString("phone", "");
                            if (!ph.isEmpty()) {
                                TextView dial = makePill(activity, "Dial Parent", EMERALD, GOLD_FG, 10.5f);
                                dial.setOnClickListener(new View.OnClickListener() {
                                    @Override
                                    public void onClick(View v) {
                                        try {
                                            activity.startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + ph)));
                                        } catch (Exception ignored) {
                                        }
                                    }
                                });
                                row.addView(dial);
                                row.addView(spaceH(activity, 8));
                            }
                            TextView rm = makePill(activity, "Remove", theme.glassTileBg, CRIMSON, 10.5f);
                            rm.setOnClickListener(new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    contacts.remove(athKey);
                                    saveJsonObjPref(activity, KEY_EMERGENCY_JSON, contacts);
                                    renderRef[0].run();
                                }
                            });
                            row.addView(rm);
                            card.addView(row);
                            root.addView(card);
                            root.addView(spaceV(activity, 6));
                        }
                    }
                }
            }
        };
        renderRef[0].run();
        dlg.show();
    }

    // ========================================================================
    // 6. TEAM MANAGER EQUIPMENT, JERSEY & PAPERWORK CHECKOFF VAULT
    // ========================================================================

    public static void showEquipmentAndPaperworkVaultSheet(
            final Activity activity,
            final UiTheme theme,
            final List<GameState.RosterPlayer> rosterPlayers) {
        final LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        final Dialog dlg = createBottomSheet(activity, theme, root);

        // Sync real saved roster players into gear vault without inventing fake names
        final JSONObject vault = loadJsonObjPref(activity, KEY_GEAR_VAULT_JSON);
        if (rosterPlayers != null) {
            for (GameState.RosterPlayer p : rosterPlayers) {
                if (p == null || p.name.isEmpty()) continue;
                if (!vault.has(p.name)) {
                    try {
                        JSONObject item = new JSONObject();
                        item.put("jersey", p.jersey);
                        item.put("gearSize", "");
                        item.put("physical", false);
                        item.put("ageId", false);
                        item.put("waiver", false);
                        item.put("returned", false);
                        vault.put(p.name, item);
                    } catch (Exception ignored) {
                    }
                }
            }
            saveJsonObjPref(activity, KEY_GEAR_VAULT_JSON, vault);
        }

        final Runnable[] renderRef = new Runnable[1];
        renderRef[0] = new Runnable() {
            @Override
            public void run() {
                root.removeAllViews();
                root.addView(buildHeaderRow(activity, theme, "Gear, Jerseys & Paperwork Vault", dlg));
                root.addView(spaceV(activity, 8));

                final JSONObject curVault = loadJsonObjPref(activity, KEY_GEAR_VAULT_JSON);
                final List<String> names = new ArrayList<>();
                Iterator<String> it = curVault.keys();
                while (it.hasNext()) names.add(it.next());
                Collections.sort(names);

                int cleared = 0;
                for (String nm : names) {
                    JSONObject o = curVault.optJSONObject(nm);
                    if (o != null && o.optBoolean("physical") && o.optBoolean("ageId") && o.optBoolean("waiver")) {
                        cleared++;
                    }
                }

                LinearLayout summary = makeCard(activity, theme);
                summary.addView(makeText(
                        activity,
                        cleared + " / " + names.size() + " ATHLETES CLEARED (PHYSICAL + AGE ID + WAIVER)",
                        11f,
                        GOLD_BG,
                        true));
                summary.addView(spaceV(activity, 6));
                TextView btnRemind = makePill(activity, "Share Missing Forms / Gear Reminder", GOLD_BG, GOLD_FG, 11f);
                btnRemind.setGravity(Gravity.CENTER);
                btnRemind.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        StringBuilder sb = new StringBuilder("TEAM PAPERWORK & GEAR CHECKLIST:\n");
                        int missingCount = 0;
                        for (String nm : names) {
                            JSONObject o = curVault.optJSONObject(nm);
                            if (o == null) continue;
                            List<String> miss = new ArrayList<>();
                            if (!o.optBoolean("physical")) miss.add("Physical");
                            if (!o.optBoolean("ageId")) miss.add("Age/Birth ID");
                            if (!o.optBoolean("waiver")) miss.add("Waiver");
                            if (!miss.isEmpty()) {
                                missingCount++;
                                String j = o.optString("jersey", "");
                                sb.append("- ").append(nm).append(j.isEmpty() ? "" : (" (#" + j + ")"))
                                        .append(": Needs ").append(TextUtils.join(", ", miss)).append("\n");
                            }
                        }
                        if (missingCount == 0) sb.append("All athletes 100% cleared on paperwork!");
                        sharePlainText(activity, sb.toString(), "Share Team Checklist Reminder");
                    }
                });
                summary.addView(btnRemind);
                root.addView(summary);
                root.addView(spaceV(activity, 8));

                LinearLayout addCard = makeCard(activity, theme);
                final EditText etName = makeInput(activity, theme, "", "Add Athlete Name");
                final EditText etJrs = makeInput(activity, theme, "", "Jersey #");
                final EditText etSize = makeInput(activity, theme, "", "Helmet / Shoulder Pad Size or ID");
                addCard.addView(etName);
                addCard.addView(spaceV(activity, 5));
                LinearLayout rowIn = new LinearLayout(activity);
                rowIn.setOrientation(LinearLayout.HORIZONTAL);
                rowIn.addView(etJrs, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.4f));
                rowIn.addView(spaceH(activity, 6));
                rowIn.addView(etSize, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.6f));
                addCard.addView(rowIn);
                addCard.addView(spaceV(activity, 6));
                TextView btnAdd = makePill(activity, "+ Add Athlete to Checklist", theme.glassTileBg, GOLD_BG, 11f);
                btnAdd.setGravity(Gravity.CENTER);
                btnAdd.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        String nm = etName.getText().toString().trim();
                        if (nm.isEmpty()) return;
                        try {
                            JSONObject o = new JSONObject();
                            o.put("jersey", etJrs.getText().toString().trim());
                            o.put("gearSize", etSize.getText().toString().trim());
                            o.put("physical", false);
                            o.put("ageId", false);
                            o.put("waiver", false);
                            o.put("returned", false);
                            curVault.put(nm, o);
                            saveJsonObjPref(activity, KEY_GEAR_VAULT_JSON, curVault);
                            renderRef[0].run();
                        } catch (Exception ignored) {
                        }
                    }
                });
                addCard.addView(btnAdd);
                root.addView(addCard);
                root.addView(spaceV(activity, 8));

                if (names.isEmpty()) {
                    root.addView(makeText(
                            activity,
                            "No athletes in checklist yet. Add players above or in Athletes—zero pre-filled rows.",
                            12f,
                            theme.textSecondary,
                            false));
                } else {
                    for (final String nm : names) {
                        final JSONObject o = curVault.optJSONObject(nm);
                        if (o == null) continue;
                        LinearLayout card = makeCard(activity, theme);
                        LinearLayout hdr = new LinearLayout(activity);
                        hdr.setOrientation(LinearLayout.HORIZONTAL);
                        hdr.setGravity(Gravity.CENTER_VERTICAL);
                        String j = o.optString("jersey", "");
                        String sz = o.optString("gearSize", "");
                        String label = nm + (j.isEmpty() ? "" : (" #" + j)) + (sz.isEmpty() ? "" : (" • " + sz));
                        hdr.addView(makeText(activity, label, 13.5f, Color.WHITE, true),
                                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        TextView rm = makePill(activity, "Remove", theme.glassTileBg, CRIMSON, 9.5f);
                        rm.setOnClickListener(new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                curVault.remove(nm);
                                saveJsonObjPref(activity, KEY_GEAR_VAULT_JSON, curVault);
                                renderRef[0].run();
                            }
                        });
                        hdr.addView(rm);
                        card.addView(hdr);
                        card.addView(spaceV(activity, 4));

                        String[][] flags = {
                            {"physical", "Physical Form"},
                            {"ageId", "Birth Cert / BAYFL Age ID"},
                            {"waiver", "Parent Waiver"},
                            {"returned", "End-of-Season Gear Returned"}
                        };
                        for (final String[] fl : flags) {
                            CheckBox cb = new CheckBox(activity);
                            cb.setText(fl[1]);
                            cb.setTextColor(Color.WHITE);
                            cb.setTextSize(12f);
                            cb.setChecked(o.optBoolean(fl[0], false));
                            cb.setOnClickListener(new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    try {
                                        o.put(fl[0], ((CheckBox) v).isChecked());
                                        curVault.put(nm, o);
                                        saveJsonObjPref(activity, KEY_GEAR_VAULT_JSON, curVault);
                                        renderRef[0].run();
                                    } catch (Exception ignored) {
                                    }
                                }
                            });
                            card.addView(cb);
                        }
                        root.addView(card);
                        root.addView(spaceV(activity, 6));
                    }
                }
            }
        };
        renderRef[0].run();
        dlg.show();
    }

    // ========================================================================
    // 7. REAL KICKOFF FORECAST & WIND / RAIN FG IMPACT SHEET
    // ========================================================================

    public static void showKickoffWeatherForecastSheet(
            final Activity activity,
            final UiTheme theme,
            final String initialQuery,
            final String venueName,
            final String kickoffIso,
            final boolean indoorDome,
            final String matchupLabel) {
        final SharedPreferences sp = activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String startQ = (initialQuery != null && !initialQuery.trim().isEmpty())
                ? initialQuery.trim()
                : sp.getString(KEY_LAST_WX_QUERY, "");

        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        final Dialog dlg = createBottomSheet(activity, theme, root);

        root.addView(buildHeaderRow(
                activity,
                theme,
                (matchupLabel != null && !matchupLabel.isEmpty())
                        ? ("Kickoff Weather • " + matchupLabel)
                        : "Stadium & Field Kickoff Forecast",
                dlg));
        root.addView(spaceV(activity, 8));

        LinearLayout searchRow = new LinearLayout(activity);
        searchRow.setOrientation(LinearLayout.HORIZONTAL);
        searchRow.setGravity(Gravity.CENTER_VERTICAL);
        final EditText etLoc = makeInput(activity, theme, startQ, "Enter 5-digit ZIP or City, State");
        searchRow.addView(etLoc, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        searchRow.addView(spaceH(activity, 6));
        TextView btnCheck = makePill(activity, "Check Forecast", GOLD_BG, GOLD_FG, 11f);
        searchRow.addView(btnCheck);
        root.addView(searchRow);
        root.addView(spaceV(activity, 10));

        final LinearLayout wxHost = new LinearLayout(activity);
        wxHost.setOrientation(LinearLayout.VERTICAL);
        root.addView(wxHost);

        final Runnable fetchWx = new Runnable() {
            @Override
            public void run() {
                final String q = etLoc.getText().toString().trim();
                wxHost.removeAllViews();
                if (q.isEmpty()) {
                    wxHost.addView(makeText(
                            activity,
                            "Enter your field's 5-digit ZIP code or City, State above for real hourly kickoff temperature, rain %, and wind-adjusted FG range.",
                            12.5f,
                            theme.textSecondary,
                            false));
                    return;
                }
                sp.edit().putString(KEY_LAST_WX_QUERY, q).apply();
                wxHost.addView(makeText(
                        activity,
                        "Fetching live meteorological telemetry for " + q + "...",
                        12.5f,
                        theme.textSecondary,
                        false));

                IO_POOL.execute(new Runnable() {
                    @Override
                    public void run() {
                        try {
                            String url = CLOUD_API_BASE + "/api/sideline-weather?q="
                                    + URLEncoder.encode(q, "UTF-8")
                                    + (venueName != null && !venueName.isEmpty()
                                            ? ("&venue=" + URLEncoder.encode(venueName, "UTF-8")) : "")
                                    + (kickoffIso != null && !kickoffIso.isEmpty()
                                            ? ("&kickoffIso=" + URLEncoder.encode(kickoffIso, "UTF-8")) : "")
                                    + (indoorDome ? "&indoor=1" : "");
                            final JSONObject wx = EspnRosterClient.getJson(url);
                            MAIN.post(new Runnable() {
                                @Override
                                public void run() {
                                    renderWeatherPayload(activity, theme, wxHost, wx);
                                }
                            });
                        } catch (final Exception e) {
                            MAIN.post(new Runnable() {
                                @Override
                                public void run() {
                                    wxHost.removeAllViews();
                                    wxHost.addView(makeText(
                                            activity,
                                            "Weather lookup unavailable (" + e.getMessage() + "). Check ZIP or City, State.",
                                            12.5f,
                                            theme.textSecondary,
                                            false));
                                }
                            });
                        }
                    }
                });
            }
        };

        btnCheck.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                fetchWx.run();
            }
        });

        dlg.show();
        fetchWx.run();
    }

    private static void renderWeatherPayload(
            Context ctx, UiTheme theme, LinearLayout wxHost, JSONObject wx) {
        wxHost.removeAllViews();
        JSONObject kf = wx.optJSONObject("kickoffForecast");
        JSONObject ref = kf != null ? kf : wx;

        LinearLayout hero = makeCard(ctx, theme);
        hero.addView(makeText(
                ctx,
                wx.optString("locationLabel", "STADIUM")
                        + (kf != null ? "  •  KICKOFF FORECAST" : "  •  LIVE FIELD CONDITIONS"),
                10.5f,
                GOLD_BG,
                true));
        hero.addView(spaceV(ctx, 4));
        TextView bigTemp = makeText(
                ctx,
                ref.optInt("tempF", 0) + "°F  (Feels " + ref.optInt("feelsLikeF", 0) + "°F • "
                        + ref.optString("weatherText", "") + ")",
                19f,
                Color.WHITE,
                true);
        ProStudioUi.applyTabularDisplay(bigTemp, 0.02f);
        hero.addView(bigTemp);
        hero.addView(spaceV(ctx, 6));

        String risk = wx.optString("wetBallRisk", "LOW");
        int fgDelta = wx.optInt("fgRangeDeltaYds", 0);
        boolean dome = wx.optBoolean("indoorDome", false);
        String metrics = "Wind " + ref.optInt("windMph", 0) + " mph (Gusts " + ref.optInt("windGustMph", 0) + " mph)"
                + "  •  Precip " + ref.optInt("precipProbPct", wx.optInt("precipProbPct", 0)) + "%"
                + "  •  Wet-Ball: " + risk
                + "  •  FG Range: " + (dome ? "DOME (0 yd)" : ((fgDelta >= 0 ? "+" : "") + fgDelta + " yds"));
        hero.addView(makeText(ctx, metrics, 12f, EMERALD, true));

        String adv = wx.optString("kickingAdvisory", "");
        if (!adv.isEmpty()) {
            hero.addView(spaceV(ctx, 6));
            hero.addView(makeText(ctx, adv, 12f, Color.WHITE, false));
        }
        wxHost.addView(hero);

        JSONArray hrs = wx.optJSONArray("hourlyWindow");
        if (hrs != null && hrs.length() > 0) {
            wxHost.addView(spaceV(ctx, 8));
            LinearLayout stripCard = makeCard(ctx, theme);
            stripCard.addView(makeText(ctx, "6-HOUR GAMEDAY TIMELINE", 10f, GOLD_BG, true));
            stripCard.addView(spaceV(ctx, 6));
            HorizontalScrollView hsv = new HorizontalScrollView(ctx);
            hsv.setHorizontalScrollBarEnabled(false);
            LinearLayout row = new LinearLayout(ctx);
            row.setOrientation(LinearLayout.HORIZONTAL);
            for (int i = 0; i < hrs.length(); i++) {
                JSONObject h = hrs.optJSONObject(i);
                if (h == null) continue;
                LinearLayout box = new LinearLayout(ctx);
                box.setOrientation(LinearLayout.VERTICAL);
                box.setGravity(Gravity.CENTER);
                box.setPadding(dp(ctx, 10), dp(ctx, 8), dp(ctx, 10), dp(ctx, 8));
                box.setBackground(UiTheme.roundedShape(ctx, 0x1EFFFFFF, 10f, 0, 0f));
                String tRaw = h.optString("timeIso", "");
                String hh = tRaw.length() >= 16 ? tRaw.substring(11, 16) : tRaw;
                box.addView(makeText(ctx, hh, 10f, GOLD_BG, true));
                box.addView(makeText(ctx, h.optInt("tempF", 0) + "°", 15f, Color.WHITE, true));
                box.addView(makeText(ctx, "Rain " + h.optInt("precipProbPct", 0) + "%", 9.5f, theme.textSecondary, false));
                box.addView(makeText(ctx, h.optInt("windMph", 0) + "/" + h.optInt("windGustMph", 0) + " mph", 9.5f, theme.textSecondary, false));
                row.addView(box);
                if (i < hrs.length() - 1) row.addView(spaceH(ctx, 6));
            }
            hsv.addView(row);
            stripCard.addView(hsv);
            wxHost.addView(stripCard);
        }
    }

    // ========================================================================
    // SHARED UI & FILE / PREFS HELPERS
    // ========================================================================

    private static Dialog createBottomSheet(Activity activity, UiTheme theme, LinearLayout content) {
        Dialog dlg = new Dialog(activity);
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);
        ScrollView sv = new ScrollView(activity);
        sv.setFillViewport(true);
        content.setPadding(dp(activity, 16), dp(activity, 14), dp(activity, 16), dp(activity, 24));
        sv.addView(content);
        sv.setBackground(UiTheme.roundedShape(activity, 0xF50B111A, 26f, theme.glassRimStroke, 1.2f));
        dlg.setContentView(sv);
        Window w = dlg.getWindow();
        if (w != null) {
            w.setBackgroundDrawableResource(android.R.color.transparent);
            w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            WindowManager.LayoutParams lp = w.getAttributes();
            lp.gravity = Gravity.BOTTOM;
            w.setAttributes(lp);
        }
        return dlg;
    }

    private static View buildHeaderRow(Context ctx, UiTheme theme, String titleText, final Dialog dlg) {
        LinearLayout hdr = new LinearLayout(ctx);
        hdr.setOrientation(LinearLayout.HORIZONTAL);
        hdr.setGravity(Gravity.CENTER_VERTICAL);
        TextView tv = makeText(ctx, titleText, 18f, Color.WHITE, true);
        ProStudioUi.applyTabularDisplay(tv, 0.02f);
        hdr.addView(tv, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView close = makePill(ctx, "Close", theme.glassTileBg, Color.WHITE, 11f);
        close.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dlg.dismiss();
            }
        });
        hdr.addView(close);
        return hdr;
    }

    private static LinearLayout makeCard(Context ctx, UiTheme theme) {
        LinearLayout c = new LinearLayout(ctx);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(dp(ctx, 12), dp(ctx, 10), dp(ctx, 12), dp(ctx, 10));
        c.setBackground(UiTheme.roundedShape(ctx, theme.glassCardBg, 18f, theme.glassRimStroke, 1f));
        return c;
    }

    private static EditText makeInput(Context ctx, UiTheme theme, String initial, String hint) {
        EditText et = new EditText(ctx);
        et.setText(initial == null ? "" : initial);
        et.setHint(hint);
        et.setHintTextColor(0x88FFFFFF);
        et.setTextColor(Color.WHITE);
        et.setTextSize(13f);
        et.setSingleLine(true);
        et.setPadding(dp(ctx, 12), dp(ctx, 9), dp(ctx, 12), dp(ctx, 9));
        et.setBackground(UiTheme.roundedShape(ctx, 0x22FFFFFF, 12f, theme.glassRimStroke, 1f));
        return et;
    }

    private static TextView makePill(Context ctx, String txt, int bg, int fg, float spSize) {
        TextView tv = new TextView(ctx);
        tv.setText(txt);
        tv.setTextSize(spSize);
        tv.setTextColor(fg);
        tv.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        tv.setPadding(dp(ctx, 11), dp(ctx, 6), dp(ctx, 11), dp(ctx, 6));
        tv.setBackground(UiTheme.roundedShape(ctx, bg, 999f, 0, 0f));
        return tv;
    }

    private static TextView makeText(Context ctx, String txt, float spSize, int color, boolean bold) {
        TextView tv = new TextView(ctx);
        tv.setText(txt);
        tv.setTextSize(spSize);
        tv.setTextColor(color);
        tv.setTypeface(Typeface.create("sans-serif", bold ? Typeface.BOLD : Typeface.NORMAL));
        return tv;
    }

    private static View spaceV(Context ctx, int dpVal) {
        View v = new View(ctx);
        v.setLayoutParams(new LinearLayout.LayoutParams(1, dp(ctx, dpVal)));
        return v;
    }

    private static View spaceH(Context ctx, int dpVal) {
        View v = new View(ctx);
        v.setLayoutParams(new LinearLayout.LayoutParams(dp(ctx, dpVal), 1));
        return v;
    }

    private static int dp(Context ctx, float val) {
        return UiTheme.dp(ctx, val);
    }

    private static List<JSONObject> loadJsonArrayPref(Context ctx, String key) {
        List<JSONObject> out = new ArrayList<>();
        String raw = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(key, "[]");
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o != null) out.add(o);
            }
        } catch (Exception ignored) {
        }
        return out;
    }

    private static void saveJsonArrayPref(Context ctx, String key, List<JSONObject> list) {
        JSONArray arr = new JSONArray();
        for (JSONObject o : list) arr.put(o);
        ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(key, arr.toString())
                .apply();
    }

    private static JSONObject loadJsonObjPref(Context ctx, String key) {
        String raw = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(key, "{}");
        try {
            return new JSONObject(raw);
        } catch (Exception e) {
            return new JSONObject();
        }
    }

    private static void saveJsonObjPref(Context ctx, String key, JSONObject obj) {
        ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(key, obj.toString())
                .apply();
    }

    private static void sharePlainText(Activity activity, String text, String chooserTitle) {
        Intent i = new Intent(Intent.ACTION_SEND);
        i.setType("text/plain");
        i.putExtra(Intent.EXTRA_TEXT, text);
        activity.startActivity(Intent.createChooser(i, chooserTitle));
    }

    private static void shareCacheTextFile(
            Activity activity, String fileName, String content, String mimeType, String chooserTitle) {
        try {
            File dir = new File(activity.getCacheDir(), "shares");
            if (!dir.exists()) dir.mkdirs();
            File f = new File(dir, fileName);
            FileOutputStream fos = new FileOutputStream(f);
            fos.write(content.getBytes(StandardCharsets.UTF_8));
            fos.close();

            Uri uri = ApkFileProvider.getUriForSharedFile(activity, f);
            Intent send = new Intent(Intent.ACTION_SEND);
            send.setType(mimeType);
            send.putExtra(Intent.EXTRA_STREAM, uri);
            send.setClipData(ClipData.newRawUri(fileName, uri));
            send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            activity.startActivity(Intent.createChooser(send, chooserTitle));
        } catch (Exception e) {
            Toast.makeText(activity, "Export failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private static String joinNonEmpty(String sep, String... parts) {
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (p != null && !p.trim().isEmpty()) {
                if (sb.length() > 0) sb.append(sep);
                sb.append(p.trim());
            }
        }
        return sb.toString();
    }

    private static Date parseIsoUtc(String iso) {
        if (iso == null || iso.isEmpty()) return null;
        String[] patterns = {"yyyy-MM-dd'T'HH:mm'Z'", "yyyy-MM-dd'T'HH:mm:ss'Z'"};
        for (String pat : patterns) {
            try {
                SimpleDateFormat sdf = new SimpleDateFormat(pat, Locale.US);
                sdf.setTimeZone(TimeZone.getTimeZone("UTC"));
                return sdf.parse(iso);
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    private static String formatIsoShort(String iso) {
        Date d = parseIsoUtc(iso);
        if (d == null) return iso == null ? "" : iso;
        return new SimpleDateFormat("EEE MMM d • h:mm a", Locale.US).format(d);
    }

    private static String escIcs(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\")
                .replace(";", "\\;")
                .replace(",", "\\,")
                .replace("\n", "\\n");
    }
}
