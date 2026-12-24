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
        public final String logoUrl;

        public DirectoryTeam(
                String id,
                String league,
                String division,
                String divisionLabel,
                String ruleLevelId,
                String displayName,
                String shortName,
                String abbreviation,
                String colorHex,
                String logoUrl) {
            this.id = id;
            this.league = league;
            this.division = division;
            this.divisionLabel = divisionLabel;
            this.ruleLevelId = ruleLevelId;
            this.displayName = displayName;
            this.shortName = shortName;
            this.abbreviation = abbreviation;
            this.colorHex = colorHex;
            this.logoUrl = logoUrl == null ? "" : logoUrl;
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
                        String abbr = t.optString("abbreviation", "");
                        out.add(new DirectoryTeam(
                                id, "nfl", "nfl", "Pro (NFL)", "pro_nfl",
                                display, shortN, abbr,
                                normalizeHex(t.optString("color", ""), "#1E3A5F"),
                                extractTeamLogoUrl(t, "nfl", id, abbr)));
                    }

                    for (JSONObject t : extractTeamObjects(allCfb)) {
                        String id = t.optString("id", "");
                        if (id.isEmpty()) continue;
                        String display = t.optString("displayName", "College Team");
                        String shortN = t.optString("shortDisplayName", t.optString("location", display));
                        String abbr = t.optString("abbreviation", "");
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
                                display, shortN, abbr,
                                normalizeHex(t.optString("color", ""), "#8B2635"),
                                extractTeamLogoUrl(t, "college-football", id, abbr)));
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
        fetchTeamRosterById(team.league, team.id, targetSide, team.ruleLevelId, cb);
    }

    public void fetchTeamRosterById(
            final String league,
            final String teamId,
            final String targetSide,
            final String ruleLevelId,
            final RosterCallback cb) {
        networkPool.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    String url = "https://site.api.espn.com/apis/site/v2/sports/football/"
                            + league + "/teams/" + teamId + "/roster";
                    JSONObject json = getJson(url);
                    final List<GameState.RosterPlayer> players =
                            parseEspnRoster(json, targetSide, ruleLevelId, league);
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

    private static String normalizeColorHex(String raw, String fallback) {
        if (raw == null) return fallback;
        String clean = raw.replace("#", "").trim();
        if (clean.matches("^[0-9a-fA-F]{6}$")) {
            return "#" + clean.toUpperCase(Locale.US);
        }
        return fallback;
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
            JSONObject json, String side, String levelId, String league) {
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
                    if (ath != null) addAthlete(out, ath, groupPos, side, levelId, league);
                }
            } else if (g.has("fullName") || g.has("displayName")) {
                addAthlete(out, g, "", side, levelId, league);
            }
        }
        return out;
    }

    private static void addAthlete(
            List<GameState.RosterPlayer> out,
            JSONObject ath,
            String groupHint,
            String side,
            String levelId,
            String league) {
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

        String hsUrl = extractHeadshotUrl(ath, league);
        GameState.RosterPlayer rp = new GameState.RosterPlayer(-1, name, jersey, pos, unit, side, levelId, hsUrl);
        rp.espnAthleteId = ath.optString("id", "").trim();
        rp.espnLeague = league == null ? "" : league;
        out.add(rp);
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

    private static String extractTeamLogoUrl(
            JSONObject teamObj, String league, String id, String abbrev) {
        if (teamObj != null) {
            String direct = teamObj.optString("logo", "").trim();
            if (direct.startsWith("https://")) return direct;
            JSONArray logos = teamObj.optJSONArray("logos");
            if (logos != null && logos.length() > 0) {
                JSONObject first = logos.optJSONObject(0);
                if (first != null) {
                    String href = first.optString("href", "").trim();
                    if (href.startsWith("https://")) return href;
                }
            }
        }
        if ("nfl".equals(league) && abbrev != null && !abbrev.trim().isEmpty()) {
            return "https://a.espncdn.com/i/teamlogos/nfl/500/"
                    + abbrev.trim().toLowerCase(Locale.US) + ".png";
        }
        if (id != null && !id.trim().isEmpty()) {
            return "https://a.espncdn.com/i/teamlogos/ncaa/500/" + id.trim() + ".png";
        }
        return "";
    }

    public static final class LiveScoreboardGame {
        public final String eventId;
        public final String league; // "nfl" | "college-football"
        public final String ruleLevelId; // "pro_nfl" | "college"
        public final String shortTitle;
        public final String state; // "pre" | "in" | "post"
        public final String statusDetail;
        public final boolean isHalftime;

        public final String awayTeamId;
        public final String awayName;
        public final String awayAbbrev;
        public final String awayColorHex;
        public final String awayLogoUrl;
        public final int awayScore;
        public final List<Integer> awayLinescores;

        public final String homeTeamId;
        public final String homeName;
        public final String homeAbbrev;
        public final String homeColorHex;
        public final String homeLogoUrl;
        public final int homeScore;
        public final List<Integer> homeLinescores;

        public final int period;
        public final int clockSeconds;
        public final String possessionSide; // "away" | "home"
        public final int down;
        public final int yardsToGo;
        public final int ballOn100; // 1..99 on 100-yd field (Away 0 -> Home 100)
        public final int awayTimeouts;
        public final int homeTimeouts;
        public final String lastPlayId;
        public final String lastPlayText;

        // v4.3.0 Go-To Football Hub metadata
        public boolean isRedZone = false;
        public String awayRecord = "";
        public String homeRecord = "";
        public int awayRank = 0;
        public int homeRank = 0;
        public String broadcast = "";
        public String possessionText = "";
        public String topLeaderName = "";
        public String topLeaderStat = "";
        public String topLeaderHeadshot = "";
        public String topLeaderId = "";
        public String kickoffIso = "";
        public String venueName = "";
        public String venueCity = "";
        public String venueState = "";
        public boolean venueIndoor = false;
        public String eventHeadline = "";

        public LiveScoreboardGame(
                String eventId,
                String league,
                String ruleLevelId,
                String shortTitle,
                String state,
                String statusDetail,
                boolean isHalftime,
                String awayTeamId,
                String awayName,
                String awayAbbrev,
                String awayColorHex,
                String awayLogoUrl,
                int awayScore,
                List<Integer> awayLinescores,
                String homeTeamId,
                String homeName,
                String homeAbbrev,
                String homeColorHex,
                String homeLogoUrl,
                int homeScore,
                List<Integer> homeLinescores,
                int period,
                int clockSeconds,
                String possessionSide,
                int down,
                int yardsToGo,
                int ballOn100,
                int awayTimeouts,
                int homeTimeouts,
                String lastPlayId,
                String lastPlayText) {
            this.eventId = eventId;
            this.league = league;
            this.ruleLevelId = ruleLevelId;
            this.shortTitle = shortTitle;
            this.state = state;
            this.statusDetail = statusDetail;
            this.isHalftime = isHalftime;
            this.awayTeamId = awayTeamId;
            this.awayName = awayName;
            this.awayAbbrev = awayAbbrev;
            this.awayColorHex = awayColorHex;
            this.awayLogoUrl = awayLogoUrl == null ? "" : awayLogoUrl;
            this.awayScore = awayScore;
            this.awayLinescores = awayLinescores;
            this.homeTeamId = homeTeamId;
            this.homeName = homeName;
            this.homeAbbrev = homeAbbrev;
            this.homeColorHex = homeColorHex;
            this.homeLogoUrl = homeLogoUrl == null ? "" : homeLogoUrl;
            this.homeScore = homeScore;
            this.homeLinescores = homeLinescores;
            this.period = period;
            this.clockSeconds = clockSeconds;
            this.possessionSide = possessionSide;
            this.down = down;
            this.yardsToGo = yardsToGo;
            this.ballOn100 = ballOn100;
            this.awayTimeouts = awayTimeouts;
            this.homeTimeouts = homeTimeouts;
            this.lastPlayId = lastPlayId;
            this.lastPlayText = lastPlayText;
        }
    }

    public interface LiveScoreboardCallback {
        void onSuccess(List<LiveScoreboardGame> games);
        void onError(String message);
    }

    public void fetchLiveScoreboard(final String leagueFilter, final LiveScoreboardCallback cb) {
        fetchLiveScoreboardWithQuery(leagueFilter, "", cb);
    }

    public void fetchLiveScoreboardWithQuery(
            final String leagueFilter, final String extraQuery, final LiveScoreboardCallback cb) {
        final String safeExtra = (extraQuery != null && !extraQuery.trim().isEmpty())
                ? (extraQuery.startsWith("&") ? extraQuery.trim() : ("&" + extraQuery.trim()))
                : "";
        networkPool.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    final List<LiveScoreboardGame> all = new ArrayList<>();
                    if (!"college-football".equals(leagueFilter)) {
                        try {
                            JSONObject nfl = getJson(
                                    "https://site.api.espn.com/apis/site/v2/sports/football/nfl/scoreboard?limit=60"
                                            + safeExtra);
                            all.addAll(parseScoreboardEvents(nfl, "nfl", "pro_nfl"));
                        } catch (Exception ignored) {
                        }
                    }
                    if (!"nfl".equals(leagueFilter)) {
                        try {
                            JSONObject cfb = getJson(
                                    "https://site.api.espn.com/apis/site/v2/sports/football/college-football/scoreboard?limit=150"
                                            + safeExtra);
                            all.addAll(parseScoreboardEvents(cfb, "college-football", "college"));
                        } catch (Exception ignored) {
                        }
                    }

                    Collections.sort(all, new Comparator<LiveScoreboardGame>() {
                        @Override
                        public int compare(LiveScoreboardGame a, LiveScoreboardGame b) {
                            int rDiff = stateRank(a.state) - stateRank(b.state);
                            if (rDiff != 0) return rDiff;
                            if (a.isRedZone != b.isRedZone) return a.isRedZone ? -1 : 1;
                            return a.kickoffIso.compareTo(b.kickoffIso);
                        }

                        private int stateRank(String st) {
                            if ("in".equals(st)) return 0;
                            if ("pre".equals(st)) return 1;
                            return 2;
                        }
                    });

                    mainHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            cb.onSuccess(all);
                        }
                    });
                } catch (final Exception e) {
                    mainHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            cb.onError("Unable to reach ESPN live scoreboard: " + e.getMessage());
                        }
                    });
                }
            }
        });
    }

    public static List<LiveScoreboardGame> parseScoreboardEvents(
            JSONObject root, String league, String ruleLevelId) {
        List<LiveScoreboardGame> list = new ArrayList<>();
        if (root == null) return list;
        JSONArray events = root.optJSONArray("events");
        if (events == null) return list;

        for (int i = 0; i < events.length(); i++) {
            JSONObject ev = events.optJSONObject(i);
            if (ev == null) continue;
            String eventId = ev.optString("id", "");
            if (eventId.isEmpty()) continue;

            JSONArray comps = ev.optJSONArray("competitions");
            if (comps == null || comps.length() == 0) continue;
            JSONObject comp = comps.optJSONObject(0);
            if (comp == null) continue;

            JSONArray competitors = comp.optJSONArray("competitors");
            if (competitors == null || competitors.length() < 2) continue;

            JSONObject awayObj = null;
            JSONObject homeObj = null;
            for (int c = 0; c < competitors.length(); c++) {
                JSONObject item = competitors.optJSONObject(c);
                if (item == null) continue;
                if ("away".equalsIgnoreCase(item.optString("homeAway", ""))) {
                    awayObj = item;
                } else if ("home".equalsIgnoreCase(item.optString("homeAway", ""))) {
                    homeObj = item;
                }
            }
            if (awayObj == null) awayObj = competitors.optJSONObject(0);
            if (homeObj == null) homeObj = competitors.optJSONObject(1);
            if (awayObj == null || homeObj == null) continue;

            JSONObject awayTeam = awayObj.optJSONObject("team");
            JSONObject homeTeam = homeObj.optJSONObject("team");
            if (awayTeam == null || homeTeam == null) continue;

            String awayId = awayTeam.optString("id", "");
            String homeId = homeTeam.optString("id", "");
            String awayName = awayTeam.optString("shortDisplayName",
                    awayTeam.optString("name", awayTeam.optString("displayName", "Away")));
            String homeName = homeTeam.optString("shortDisplayName",
                    homeTeam.optString("name", homeTeam.optString("displayName", "Home")));
            String awayAbbr = awayTeam.optString("abbreviation", "AWY");
            String homeAbbr = homeTeam.optString("abbreviation", "HOM");
            String awayColor = normalizeColorHex(awayTeam.optString("color", ""), "#C44D21");
            String homeColor = normalizeColorHex(homeTeam.optString("color", ""), "#1B5E3A");
            String awayLogo = extractTeamLogoUrl(awayTeam, league, awayId, awayAbbr);
            String homeLogo = extractTeamLogoUrl(homeTeam, league, homeId, homeAbbr);

            int awayScore = parseIntOrZero(awayObj.optString("score", "0"));
            int homeScore = parseIntOrZero(homeObj.optString("score", "0"));
            List<Integer> awayLines = parseLinescores(awayObj.optJSONArray("linescores"));
            List<Integer> homeLines = parseLinescores(homeObj.optJSONArray("linescores"));

            JSONObject status = ev.optJSONObject("status");
            if (status == null) status = comp.optJSONObject("status");
            int period = (status != null) ? Math.max(1, status.optInt("period", 1)) : 1;
            String dispClock = (status != null) ? status.optString("displayClock", "15:00") : "15:00";
            int clockSecs = parseDisplayClockSeconds(dispClock);

            JSONObject stType = (status != null) ? status.optJSONObject("type") : null;
            String state = (stType != null) ? stType.optString("state", "pre") : "pre";
            String detail = (stType != null)
                    ? stType.optString("shortDetail", stType.optString("detail", ""))
                    : "";
            String stName = (stType != null) ? stType.optString("name", "") : "";
            boolean isHalftime = stName.toUpperCase(Locale.US).contains("HALFTIME")
                    || detail.toLowerCase(Locale.US).contains("halftime");

            JSONObject sit = comp.optJSONObject("situation");
            String possSide = "away";
            int down = 1;
            int distance = 10;
            int ballOn100 = 25;
            int awayTO = 3;
            int homeTO = 3;
            String lastPlayId = "";
            String lastPlayText = "";
            String possText = "";
            boolean redZone = false;

            if (sit != null) {
                String possTeamId = sit.optString("possession", "");
                if (!possTeamId.isEmpty() && possTeamId.equals(homeId)) {
                    possSide = "home";
                } else if (!possTeamId.isEmpty() && possTeamId.equals(awayId)) {
                    possSide = "away";
                }
                int d = sit.optInt("down", 1);
                down = (d >= 1 && d <= 4) ? d : 1;
                int ytg = sit.optInt("distance", 10);
                distance = (ytg >= 1 && ytg <= 99) ? ytg : 10;
                awayTO = Math.max(0, Math.min(3, sit.optInt("awayTimeouts", 3)));
                homeTO = Math.max(0, Math.min(3, sit.optInt("homeTimeouts", 3)));

                possText = sit.optString("possessionText", "").trim();
                int rawYardLine = sit.optInt("yardLine", 25);
                ballOn100 = resolveFieldBallOn100(possText, awayAbbr, homeAbbr, rawYardLine, possSide);

                JSONObject lp = sit.optJSONObject("lastPlay");
                if (lp != null) {
                    lastPlayId = lp.optString("id", "");
                    lastPlayText = lp.optString("text", "").trim();
                }
                redZone = sit.optBoolean("isRedZone", false)
                        || ("in".equals(state)
                                && (("away".equals(possSide) && ballOn100 >= 80)
                                        || ("home".equals(possSide) && ballOn100 <= 20)));
            }

            String shortTitle = ev.optString("shortName", awayAbbr + " @ " + homeAbbr);
            LiveScoreboardGame item = new LiveScoreboardGame(
                    eventId, league, ruleLevelId, shortTitle, state, detail, isHalftime,
                    awayId, awayName, awayAbbr, awayColor, awayLogo, awayScore, awayLines,
                    homeId, homeName, homeAbbr, homeColor, homeLogo, homeScore, homeLines,
                    period, clockSecs, possSide, down, distance, ballOn100,
                    awayTO, homeTO, lastPlayId, lastPlayText);

            item.isRedZone = redZone;
            item.possessionText = possText;
            item.kickoffIso = ev.optString("date", "");
            JSONArray notesArr = comp.optJSONArray("notes");
            if (notesArr == null || notesArr.length() == 0) notesArr = ev.optJSONArray("notes");
            if (notesArr != null && notesArr.length() > 0 && notesArr.optJSONObject(0) != null) {
                item.eventHeadline = notesArr.optJSONObject(0).optString("headline", "").trim();
            }
            JSONObject ven = comp.optJSONObject("venue");
            if (ven != null) {
                item.venueName = ven.optString("fullName", "").trim();
                item.venueIndoor = ven.optBoolean("indoor", false);
                JSONObject addr = ven.optJSONObject("address");
                if (addr != null) {
                    item.venueCity = addr.optString("city", "").trim();
                    item.venueState = addr.optString("state", "").trim();
                }
            }

            JSONArray awayRecs = awayObj.optJSONArray("records");
            if (awayRecs != null && awayRecs.length() > 0 && awayRecs.optJSONObject(0) != null) {
                item.awayRecord = awayRecs.optJSONObject(0).optString("summary", "");
            }
            JSONArray homeRecs = homeObj.optJSONArray("records");
            if (homeRecs != null && homeRecs.length() > 0 && homeRecs.optJSONObject(0) != null) {
                item.homeRecord = homeRecs.optJSONObject(0).optString("summary", "");
            }
            JSONObject aRankObj = awayObj.optJSONObject("curatedRank");
            if (aRankObj != null) {
                int r = aRankObj.optInt("current", 99);
                if (r >= 1 && r <= 25) item.awayRank = r;
            }
            JSONObject hRankObj = homeObj.optJSONObject("curatedRank");
            if (hRankObj != null) {
                int r = hRankObj.optInt("current", 99);
                if (r >= 1 && r <= 25) item.homeRank = r;
            }
            JSONArray bcasts = comp.optJSONArray("broadcasts");
            if (bcasts != null && bcasts.length() > 0 && bcasts.optJSONObject(0) != null) {
                JSONArray names = bcasts.optJSONObject(0).optJSONArray("names");
                if (names != null && names.length() > 0) {
                    item.broadcast = names.optString(0, "");
                }
            }

            JSONArray leadArr = comp.optJSONArray("leaders");
            if (leadArr == null || leadArr.length() == 0) leadArr = awayObj.optJSONArray("leaders");
            if (leadArr != null && leadArr.length() > 0) {
                JSONObject cat0 = leadArr.optJSONObject(0);
                JSONArray inner = cat0 != null ? cat0.optJSONArray("leaders") : null;
                JSONObject top0 = (inner != null && inner.length() > 0) ? inner.optJSONObject(0) : null;
                if (top0 != null) {
                    item.topLeaderStat = top0.optString("displayValue", "");
                    JSONObject ath = top0.optJSONObject("athlete");
                    if (ath != null) {
                        item.topLeaderId = ath.optString("id", "");
                        item.topLeaderName = ath.optString("shortName", ath.optString("displayName", ""));
                        item.topLeaderHeadshot = extractHeadshotUrl(ath, league);
                    }
                }
            }

            list.add(item);
        }
        return list;
    }

    private static int resolveFieldBallOn100(
            String possText, String awayAbbr, String homeAbbr, int fallbackYard, String possSide) {
        if ("50".equals(possText)) return 50;
        if (!possText.isEmpty()) {
            String[] parts = possText.split("\\s+");
            if (parts.length == 2) {
                int yd = parseIntOrZero(parts[1]);
                if (yd >= 1 && yd <= 50) {
                    if (parts[0].equalsIgnoreCase(awayAbbr)) {
                        return yd;
                    }
                    if (parts[0].equalsIgnoreCase(homeAbbr)) {
                        return 100 - yd;
                    }
                }
            }
        }
        if (fallbackYard >= 1 && fallbackYard <= 99) {
            return fallbackYard;
        }
        return "away".equals(possSide) ? 25 : 75;
    }

    private static List<Integer> parseLinescores(JSONArray arr) {
        List<Integer> out = new ArrayList<>();
        if (arr == null) return out;
        for (int i = 0; i < arr.length(); i++) {
            JSONObject item = arr.optJSONObject(i);
            if (item == null) continue;
            out.add(Integer.valueOf((int) Math.round(item.optDouble("value", 0.0))));
        }
        return out;
    }

    private static int parseDisplayClockSeconds(String disp) {
        if (disp == null || disp.trim().isEmpty()) return 0;
        String clean = disp.trim();
        String[] parts = clean.split(":");
        if (parts.length == 2) {
            int mins = parseIntOrZero(parts[0]);
            int secs = parseIntOrZero(parts[1].split("\\.")[0]);
            return Math.max(0, mins * 60 + secs);
        }
        return Math.max(0, parseIntOrZero(clean.split("\\.")[0]));
    }

    private static int parseIntOrZero(String s) {
        try {
            return Integer.parseInt(s.trim());
        } catch (Exception e) {
            return 0;
        }
    }

    public static String extractHeadshotUrl(JSONObject ath, String league) {
        if (ath == null) return "";
        JSONObject hsObj = ath.optJSONObject("headshot");
        if (hsObj != null) {
            String href = hsObj.optString("href", "").trim();
            if (href.startsWith("https://")) return href;
        }
        String direct = ath.optString("headshot", "").trim();
        if (direct.startsWith("https://")) return direct;
        String id = ath.optString("id", "").trim();
        if (id.matches("^[0-9]+$")) {
            String sport = "college-football".equals(league) ? "college-football" : "nfl";
            return "https://a.espncdn.com/i/headshots/" + sport + "/players/full/" + id + ".png";
        }
        return "";
    }

    public static JSONObject getJson(String urlString) throws Exception {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(urlString);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(9000);
            conn.setReadTimeout(9000);
            conn.setRequestProperty("Accept", "application/json");
            conn.setRequestProperty("User-Agent", "SidelineFamilyPixel/4.3");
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
