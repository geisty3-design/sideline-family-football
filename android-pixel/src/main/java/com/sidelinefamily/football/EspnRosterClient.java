package com.sidelinefamily.football;

import android.os.Handler;
import android.os.Looper;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Pure native Android HTTPS client for pulling live Pro (NFL) and NCAA D1 (FBS & FCS),
 * D2, and D3 team directories and active player rosters, plus a pasted school roster parser.
 */
public final class EspnRosterClient {

    public static final class DirectoryTeam {
        public final String id;
        public final String league; // "nfl" | "college-football"
        public final String division; // "nfl" | "d1_fbs" | "d1_fcs" | "d2" | "d3"
        public final String divisionLabel;
        public final String ruleLevelId;
        public final String displayName;
        public final String shortName;
        public final String abbreviation;
        public final String colorHex;

        public DirectoryTeam(
                String id,
                String league,
                String division,
                String divisionLabel,
                String ruleLevelId,
                String displayName,
                String shortName,
                String abbreviation,
                String colorHex) {
            this.id = id;
            this.league = league;
            this.division = division;
            this.divisionLabel = divisionLabel;
            this.ruleLevelId = ruleLevelId;
            this.displayName = displayName;
            this.shortName = shortName;
            this.abbreviation = abbreviation;
            this.colorHex = colorHex;
        }
    }

    public interface DirectoryCallback {
        void onSuccess(List<DirectoryTeam> teams);
        void onError(String message);
    }

    public interface RosterCallback {
        void onSuccess(List<GameState.RosterPlayer> players, String sourceNote);
        void onError(String message);
    }

    public static final Set<String> SKILL_POSITIONS = new HashSet<>(
            Arrays.asList("QB", "RB", "FB", "WR", "TE", "K", "PK"));

    private static final Set<String> KNOWN_POSITIONS = new HashSet<>(Arrays.asList(
            "QB", "RB", "FB", "WR", "TE", "OL", "OT", "OG", "C", "G", "T", "LS",
            "DL", "DE", "DT", "NT", "EDGE", "LB", "ILB", "OLB", "MLB",
            "DB", "CB", "S", "FS", "SS", "SAF", "K", "PK", "P", "KR", "PR", "ATH"));

    // Representative NCAA Division II football school keywords so D2 vs D3 filter tabs classify cleanly
    private static final String[] D2_KEYWORDS = {
        "ferris state", "grand valley", "valdosta", "west florida", "northwest missouri",
        "pittsburg state", "harding", "colorado school of mines", "angelo state",
        "minnesota state", "slippery rock", "kutztown", "iup", "indiana (pa)",
        "shepherd", "california (pa)", "west chester", "east stroudsburg", "bloomsburg",
        "shippensburg", "millersville", "clarion", "edinboro", "gannon", "mercyhurst",
        "lenoir-rhyne", "wingate", "carson-newman", "catawba", "mars hill", "tusculum",
        "newberry", "limestone", "barton", "unc pembroke", "fayetteville state",
        "virginia union", "virginia state", "bowie state", "winston-salem", "shaw",
        "johnson c. smith", "livingstone", "elizabeth city", "chowan", "albany state",
        "fort valley", "miles", "tuskegee", "benedict", "savannah state", "morehouse",
        "clark atlanta", "kentucky state", "lane", "allen", "edward waters", "central state",
        "delta state", "west alabama", "west georgia", "shorter", "mississippi college",
        "north greenville", "central missouri", "emporia state", "fort hays", "missouri western",
        "missouri southern", "nebraska-kearney", "washburn", "central oklahoma", "northeastern state",
        "ouachita", "henderson state", "southern arkansas", "arkansas tech", "arkansas-monticello",
        "east central", "southeastern oklahoma", "southwestern oklahoma", "southern nazarene",
        "oklahoma baptist", "augustana (sd)", "bemidji", "concordia-st. paul", "mary",
        "minnesota duluth", "minot state", "northern state", "sioux falls", "southwest minnesota",
        "wayne state (ne)", "wayne state (mi)", "winona state", "saginaw valley", "michigan tech",
        "northern michigan", "davenport", "findlay", "ashland", "tiff", "tiffin", "ohio dominican",
        "hillsdale", "walsh", "lake erie", "thomas more", "northwood", "indianapolis", "uindy",
        "truman", "mckendree", "quincy", "southwest baptist", "upper iowa", "william jewell",
        "charleston (wv)", "fairmont", "frostburg", "glenview", "glenville", "concord",
        "west liberty", "west virginia state", "west virginia wesleyan", "wheeling",
        "texas a&m-kingsville", "ut permian basin", "central washington", "western oregon",
        "eastern new mexico", "western new mexico", "midwestern state", "sul ross",
        "colorado mesa", "western colorado", "chadron", "black hills", "south dakota mines",
        "csupueblo", "csu pueblo", "adams state", "fort lewis", "new mexico highlands",
        "assumption", "bentley", "new haven", "pace", "saint anselm", "southern connecticut",
        "american international", "franklin pierce", "post"
    };

    private final ExecutorService networkPool = Executors.newFixedThreadPool(3);
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private List<DirectoryTeam> cachedTeams = null;

    public void fetchDirectory(final DirectoryCallback cb) {
        if (cachedTeams != null && !cachedTeams.isEmpty()) {
            cb.onSuccess(cachedTeams);
            return;
        }
        networkPool.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    JSONObject nfl = getJson("https://site.api.espn.com/apis/site/v2/sports/football/nfl/teams?limit=100");
                    JSONObject fbs = getJson("https://site.api.espn.com/apis/site/v2/sports/football/college-football/teams?groups=80&limit=300");
                    JSONObject fcs = getJson("https://site.api.espn.com/apis/site/v2/sports/football/college-football/teams?groups=81&limit=300");
                    JSONObject allCfb = getJson("https://site.api.espn.com/apis/site/v2/sports/football/college-football/teams?limit=1000");

                    Set<String> fbsIds = extractTeamIdSet(fbs);
                    Set<String> fcsIds = extractTeamIdSet(fcs);

                    final List<DirectoryTeam> out = new ArrayList<>();

                    for (JSONObject t : extractTeamObjects(nfl)) {
                        String id = t.optString("id", "");
                        if (id.isEmpty()) continue;
                        String display = t.optString("displayName", "NFL Team");
                        String shortN = t.optString("shortDisplayName", t.optString("name", display));
                        out.add(new DirectoryTeam(
                                id, "nfl", "nfl", "Pro (NFL)", "pro_nfl",
                                display, shortN, t.optString("abbreviation", ""),
                                normalizeHex(t.optString("color", ""), "#1E3A5F")));
                    }

                    for (JSONObject t : extractTeamObjects(allCfb)) {
                        String id = t.optString("id", "");
                        if (id.isEmpty()) continue;
                        String display = t.optString("displayName", "College Team");
                        String shortN = t.optString("shortDisplayName", t.optString("location", display));
                        String div;
                        String divLabel;
                        if (fbsIds.contains(id)) {
                            div = "d1_fbs";
                            divLabel = "NCAA D1 (FBS)";
                        } else if (fcsIds.contains(id)) {
                            div = "d1_fcs";
                            divLabel = "NCAA D1 (FCS)";
                        } else if (isD2School(display, shortN)) {
                            div = "d2";
                            divLabel = "NCAA Division II";
                        } else {
                            div = "d3";
                            divLabel = "NCAA Division III";
                        }
                        out.add(new DirectoryTeam(
                                id, "college-football", div, divLabel, "college",
                                display, shortN, t.optString("abbreviation", ""),
                                normalizeHex(t.optString("color", ""), "#8B2635")));
                    }

                    Collections.sort(out, new Comparator<DirectoryTeam>() {
                        @Override
                        public int compare(DirectoryTeam a, DirectoryTeam b) {
                            return a.displayName.compareToIgnoreCase(b.displayName);
                        }
                    });

                    cachedTeams = out;
                    mainHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            cb.onSuccess(out);
                        }
                    });
                } catch (final Exception e) {
                    mainHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            cb.onError("Could not reach live sports directory. Check your Pixel's internet connection.");
                        }
                    });
                }
            }
        });
    }

    public void fetchTeamRoster(final DirectoryTeam team, final String targetSide, final RosterCallback cb) {
        networkPool.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    String url = "https://site.api.espn.com/apis/site/v2/sports/football/"
                            + team.league + "/teams/" + team.id + "/roster";
                    JSONObject json = getJson(url);
                    final List<GameState.RosterPlayer> players = parseEspnRoster(json, targetSide, team.ruleLevelId);
                    mainHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            cb.onSuccess(players, "Live Active Roster");
                        }
                    });
                } catch (Exception e) {
                    mainHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            cb.onError("Live roster feed unavailable for this program—use Paste Roster to import from school page.");
                        }
                    });
                }
            }
        });
    }

    public static List<GameState.RosterPlayer> parsePastedRoster(
            String rawText, String side, String levelId) {
        List<GameState.RosterPlayer> out = new ArrayList<>();
        if (rawText == null) return out;
        Pattern numFirst = Pattern.compile("^#?(\\d{1,3})\\s+([A-Za-z][A-Za-z.'\\- ]{1,36})");
        String[] lines = rawText.split("\\r?\\n");
        for (String rawLine : lines) {
            String line = rawLine.replace('\t', ' ').trim().replaceAll("\\s+", " ");
            if (line.length() < 3) continue;
            String upperCheck = line.toUpperCase(Locale.US);
            if (upperCheck.startsWith("NO.") || upperCheck.startsWith("NAME ")) continue;

            String jersey = "";
            String name = "";
            String pos = "ATH";

            String[] tokens = line.split(" ");
            for (String tok : tokens) {
                String clean = tok.replaceAll("[^A-Za-z]", "").toUpperCase(Locale.US);
                if (KNOWN_POSITIONS.contains(clean)) {
                    pos = clean;
                    break;
                }
            }

            Matcher m = numFirst.matcher(line);
            if (m.find()) {
                jersey = m.group(1);
                name = cleanCandidateName(m.group(2), pos);
            } else if (tokens.length >= 2) {
                StringBuilder nb = new StringBuilder();
                int words = 0;
                for (String tok : tokens) {
                    String clean = tok.replaceAll("[^A-Za-z]", "").toUpperCase(Locale.US);
                    if (tok.matches("^#?\\d{1,3}$")) {
                        if (jersey.isEmpty()) jersey = tok.replace("#", "");
                        continue;
                    }
                    if (KNOWN_POSITIONS.contains(clean)) break;
                    if (words < 3) {
                        if (nb.length() > 0) nb.append(' ');
                        nb.append(tok);
                        words++;
                    }
                }
                name = nb.toString().trim();
            }

            if (name.length() >= 2) {
                out.add(new GameState.RosterPlayer(
                        -1, name, jersey, pos, classifyUnit(pos), side, levelId));
            }
        }
        return out;
    }

    private static String cleanCandidateName(String candidate, String pos) {
        String[] parts = candidate.trim().split(" ");
        StringBuilder sb = new StringBuilder();
        int count = 0;
        for (String p : parts) {
            String clean = p.replaceAll("[^A-Za-z]", "").toUpperCase(Locale.US);
            if (clean.equals(pos) || KNOWN_POSITIONS.contains(clean)
                    || "FR".equals(clean) || "SO".equals(clean)
                    || "JR".equals(clean) || "SR".equals(clean) || "GR".equals(clean)) {
                break;
            }
            if (count < 3) {
                if (sb.length() > 0) sb.append(' ');
                sb.append(p);
                count++;
            }
        }
        return sb.toString().trim();
    }

    private static List<GameState.RosterPlayer> parseEspnRoster(
            JSONObject json, String side, String levelId) {
        List<GameState.RosterPlayer> out = new ArrayList<>();
        JSONArray groups = json.optJSONArray("athletes");
        if (groups == null) return out;

        for (int i = 0; i < groups.length(); i++) {
            JSONObject g = groups.optJSONObject(i);
            if (g == null) continue;
            JSONArray items = g.optJSONArray("items");
            if (items != null) {
                String groupPos = g.optString("position", "");
                for (int j = 0; j < items.length(); j++) {
                    JSONObject ath = items.optJSONObject(j);
                    if (ath != null) addAthlete(out, ath, groupPos, side, levelId);
                }
            } else if (g.has("fullName") || g.has("displayName")) {
                addAthlete(out, g, "", side, levelId);
            }
        }
        return out;
    }

    private static void addAthlete(
            List<GameState.RosterPlayer> out,
            JSONObject ath,
            String groupHint,
            String side,
            String levelId) {
        String name = ath.optString("fullName", ath.optString("displayName", "")).trim();
        if (name.isEmpty()) return;
        String jersey = ath.optString("jersey", "").trim();
        JSONObject posObj = ath.optJSONObject("position");
        String pos = posObj != null ? posObj.optString("abbreviation", "ATH") : "ATH";
        if (pos.isEmpty()) pos = "ATH";

        String unit = classifyUnit(pos);
        String hintLower = groupHint.toLowerCase(Locale.US);
        if (hintLower.contains("defens")) unit = "Defense";
        else if (hintLower.contains("special")) unit = "Special Teams";
        else if (hintLower.contains("offens")) unit = "Offense";

        out.add(new GameState.RosterPlayer(-1, name, jersey, pos, unit, side, levelId));
    }

    public static String classifyUnit(String pos) {
        String p = pos == null ? "" : pos.toUpperCase(Locale.US);
        if (p.equals("K") || p.equals("PK") || p.equals("P") || p.equals("LS")
                || p.equals("KR") || p.equals("PR")) {
            return "Special Teams";
        }
        if (p.equals("DL") || p.equals("DE") || p.equals("DT") || p.equals("NT")
                || p.equals("EDGE") || p.contains("LB") || p.equals("DB")
                || p.equals("CB") || p.equals("S") || p.equals("FS") || p.equals("SS") || p.equals("SAF")) {
            return "Defense";
        }
        return "Offense";
    }

    private static boolean isD2School(String display, String shortName) {
        String hay = (display + " " + shortName).toLowerCase(Locale.US);
        for (String kw : D2_KEYWORDS) {
            if (hay.contains(kw)) return true;
        }
        return false;
    }

    private static String normalizeHex(String raw, String fallback) {
        String clean = raw == null ? "" : raw.replace("#", "").trim();
        if (clean.matches("^[0-9a-fA-F]{6}$")) {
            return "#" + clean.toUpperCase(Locale.US);
        }
        return fallback;
    }

    private static Set<String> extractTeamIdSet(JSONObject espnJson) {
        Set<String> set = new HashSet<>();
        for (JSONObject t : extractTeamObjects(espnJson)) {
            String id = t.optString("id", "");
            if (!id.isEmpty()) set.add(id);
        }
        return set;
    }

    private static List<JSONObject> extractTeamObjects(JSONObject espnJson) {
        List<JSONObject> out = new ArrayList<>();
        try {
            JSONArray sports = espnJson.optJSONArray("sports");
            if (sports == null || sports.length() == 0) return out;
            JSONArray leagues = sports.getJSONObject(0).optJSONArray("leagues");
            if (leagues == null || leagues.length() == 0) return out;
            JSONArray teams = leagues.getJSONObject(0).optJSONArray("teams");
            if (teams == null) return out;
            for (int i = 0; i < teams.length(); i++) {
                JSONObject entry = teams.optJSONObject(i);
                if (entry == null) continue;
                JSONObject team = entry.optJSONObject("team");
                out.add(team != null ? team : entry);
            }
        } catch (Exception ignored) {
        }
        return out;
    }

    private static JSONObject getJson(String urlString) throws Exception {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(urlString);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(9000);
            conn.setReadTimeout(9000);
            conn.setRequestProperty("Accept", "application/json");
            conn.setRequestProperty("User-Agent", "SidelineFamilyPixel/3.0");
            int code = conn.getResponseCode();
            if (code < 200 || code >= 300) {
                throw new Exception("HTTP " + code);
            }
            BufferedReader br = new BufferedReader(
                    new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) {
                sb.append(line);
            }
            br.close();
            return new JSONObject(sb.toString());
        } finally {
            if (conn != null) conn.disconnect();
        }
    }
}
