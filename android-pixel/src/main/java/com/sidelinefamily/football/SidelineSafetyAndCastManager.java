package com.sidelinefamily.football;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Manages:
 * 1) 30-Minute PIAA / NFHS Lightning & Thunder Safety Countdown (auto-resets to 30:00 on new strike)
 * 2) Live Sideline Weather, Wind Vector & PIAA Heat-Index Advisory (Cloud Run + Open-Meteo fallback)
 * 3) Native Pixel -> Live Family Bleacher Cast with offline retry queue & live bleacher reactions
 */
public final class SidelineSafetyAndCastManager {

    private static final String PREFS = "sideline_safety_cast_v1";
    private static final String KEY_LIGHTNING_END_MS = "lightning_end_epoch_ms";
    private static final String KEY_LIGHTNING_COUNT = "lightning_strike_count";
    private static final String KEY_WEATHER_QUERY = "weather_location_query";
    private static final String KEY_WEATHER_CACHE_JSON = "weather_cached_json";
    private static final String KEY_CAST_ROOM = "bleacher_cast_room_code";
    private static final String KEY_CAST_TOKEN = "bleacher_cast_write_token";
    private static final String KEY_CAST_ENABLED = "bleacher_cast_enabled";
    private static final String KEY_LOCKBUG_ENABLED = "lockscreen_scorebug_enabled";

    public static final long LIGHTNING_DELAY_MS = 30L * 60L * 1000L; // 30 minutes per PIAA/NFHS
    public static final String CLOUD_BASE_URL = "https://sideline-family.cloud.run";

    public static final class WeatherSnapshot {
        public final String locationLabel;
        public final int tempF;
        public final int feelsLikeF;
        public final int humidity;
        public final int windMph;
        public final int windDeg;
        public final String windCardinal;
        public final String weatherText;
        public final String heatTier;
        public final String heatBadge;

        public WeatherSnapshot(
                String locationLabel,
                int tempF,
                int feelsLikeF,
                int humidity,
                int windMph,
                int windDeg,
                String windCardinal,
                String weatherText,
                String heatTier,
                String heatBadge) {
            this.locationLabel = locationLabel;
            this.tempF = tempF;
            this.feelsLikeF = feelsLikeF;
            this.humidity = humidity;
            this.windMph = windMph;
            this.windDeg = windDeg;
            this.windCardinal = windCardinal;
            this.weatherText = weatherText;
            this.heatTier = heatTier;
            this.heatBadge = heatBadge;
        }

        public static WeatherSnapshot fromJson(JSONObject o) {
            return new WeatherSnapshot(
                    o.optString("locationLabel", "Reading / Berks County, PA"),
                    o.optInt("tempF", 68),
                    o.optInt("feelsLikeF", 68),
                    o.optInt("humidity", 50),
                    o.optInt("windMph", 0),
                    o.optInt("windDeg", 0),
                    o.optString("windCardinal", "NW"),
                    o.optString("weatherText", "Clear Turf"),
                    o.optString("heatTier", "normal"),
                    o.optString("heatBadge", "✓ Ideal Football Weather"));
        }
    }

    public interface WeatherCallback {
        void onWeatherLoaded(WeatherSnapshot snapshot, String error);
    }

    public interface CastSyncListener {
        void onCastStatusChanged(boolean queuedOffline, int totalReactions, String latestReactionSummary);
    }

    private final Context context;
    private final SharedPreferences prefs;
    private final ExecutorService ioPool = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private volatile String queuedOfflineGameJson = null;
    private volatile boolean castSyncInFlight = false;
    private volatile int totalReactions = 0;
    private volatile String latestReactionSummary = "";
    private volatile boolean offlineQueued = false;
    private CastSyncListener castListener;

    public SidelineSafetyAndCastManager(Context context) {
        this.context = context.getApplicationContext();
        this.prefs = this.context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        ensureRoomCredentials();
    }

    public void setCastSyncListener(CastSyncListener listener) {
        this.castListener = listener;
    }

    // --- Lock-Screen Scorebug Toggle ---
    public boolean isLockScreenScorebugEnabled() {
        return prefs.getBoolean(KEY_LOCKBUG_ENABLED, false);
    }

    public void setLockScreenScorebugEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_LOCKBUG_ENABLED, enabled).apply();
    }

    // --- 30-Minute PIAA / NFHS Lightning Delay Countdown ---
    public void recordLightningOrThunderStrike() {
        long endMs = System.currentTimeMillis() + LIGHTNING_DELAY_MS;
        int strikes = prefs.getInt(KEY_LIGHTNING_COUNT, 0) + 1;
        prefs.edit()
                .putLong(KEY_LIGHTNING_END_MS, endMs)
                .putInt(KEY_LIGHTNING_COUNT, strikes)
                .apply();
    }

    public void clearLightningDelay() {
        prefs.edit()
                .putLong(KEY_LIGHTNING_END_MS, 0L)
                .putInt(KEY_LIGHTNING_COUNT, 0)
                .apply();
    }

    public boolean isLightningDelayActive() {
        return getLightningRemainingSeconds() > 0;
    }

    public int getLightningRemainingSeconds() {
        long end = prefs.getLong(KEY_LIGHTNING_END_MS, 0L);
        long diff = end - System.currentTimeMillis();
        if (diff <= 0L) return 0;
        return (int) ((diff + 999L) / 1000L);
    }

    public int getLightningStrikeCount() {
        return prefs.getInt(KEY_LIGHTNING_COUNT, 0);
    }

    public String formatEarliestSafeResumeTime() {
        long end = prefs.getLong(KEY_LIGHTNING_END_MS, 0L);
        if (end <= System.currentTimeMillis()) return "All Clear";
        return new SimpleDateFormat("h:mm a", Locale.US).format(new Date(end));
    }

    // --- Live Sideline Weather & Wind Vector ---
    public String getWeatherQuery() {
        return prefs.getString(KEY_WEATHER_QUERY, "Reading, PA");
    }

    public void setWeatherQuery(String q) {
        String clean = (q == null || q.trim().isEmpty()) ? "Reading, PA" : q.trim();
        prefs.edit().putString(KEY_WEATHER_QUERY, clean).apply();
    }

    public WeatherSnapshot getCachedWeather() {
        String raw = prefs.getString(KEY_WEATHER_CACHE_JSON, "");
        if (raw == null || raw.isEmpty()) return null;
        try {
            return WeatherSnapshot.fromJson(new JSONObject(raw));
        } catch (Exception ignored) {
            return null;
        }
    }

    public void fetchWeatherAsync(final String locationQuery, final WeatherCallback cb) {
        if (locationQuery != null && !locationQuery.trim().isEmpty()) {
            setWeatherQuery(locationQuery);
        }
        final String q = getWeatherQuery();
        ioPool.execute(new Runnable() {
            @Override
            public void run() {
                WeatherSnapshot snap = null;
                String err = null;
                try {
                    String url = CLOUD_BASE_URL + "/api/sideline-weather?q="
                            + URLEncoder.encode(q, "UTF-8");
                    JSONObject obj = httpGetJson(url, 6500);
                    snap = WeatherSnapshot.fromJson(obj);
                    prefs.edit().putString(KEY_WEATHER_CACHE_JSON, obj.toString()).apply();
                } catch (Exception primaryErr) {
                    // Direct Open-Meteo fallback so Pixel still gets weather without Cloud Run
                    try {
                        JSONObject direct = fetchOpenMeteoDirect(q);
                        snap = WeatherSnapshot.fromJson(direct);
                        prefs.edit().putString(KEY_WEATHER_CACHE_JSON, direct.toString()).apply();
                    } catch (Exception fallbackErr) {
                        err = fallbackErr.getMessage();
                        snap = getCachedWeather();
                    }
                }
                final WeatherSnapshot finalSnap = snap;
                final String finalErr = err;
                mainHandler.post(new Runnable() {
                    @Override
                    public void run() {
                        if (cb != null) cb.onWeatherLoaded(finalSnap, finalErr);
                    }
                });
            }
        });
    }

    private static JSONObject fetchOpenMeteoDirect(String q) throws Exception {
        double lat = 40.3356;
        double lon = -75.9269;
        String label = "Reading / Berks County, PA";
        if (q != null && !q.trim().isEmpty()) {
            String geoUrl = "https://geocoding-api.open-meteo.com/v1/search?name="
                    + URLEncoder.encode(q.trim(), "UTF-8") + "&count=1&language=en&format=json";
            JSONObject geo = httpGetJson(geoUrl, 5500);
            JSONArray res = geo.optJSONArray("results");
            if (res != null && res.length() > 0) {
                JSONObject hit = res.getJSONObject(0);
                lat = hit.optDouble("latitude", lat);
                lon = hit.optDouble("longitude", lon);
                String admin = hit.optString("admin1", "");
                label = hit.optString("name", q) + (admin.isEmpty() ? "" : (", " + admin));
            }
        }
        String wxUrl = "https://api.open-meteo.com/v1/forecast?latitude=" + lat
                + "&longitude=" + lon
                + "&current=temperature_2m,apparent_temperature,relative_humidity_2m,weather_code,wind_speed_10m,wind_direction_10m"
                + "&temperature_unit=fahrenheit&wind_speed_unit=mph";
        JSONObject wx = httpGetJson(wxUrl, 6000);
        JSONObject cur = wx.optJSONObject("current");
        if (cur == null) cur = new JSONObject();

        int tempF = (int) Math.round(cur.optDouble("temperature_2m", 68));
        int feelsF = (int) Math.round(cur.optDouble("apparent_temperature", tempF));
        int hum = (int) Math.round(cur.optDouble("relative_humidity_2m", 50));
        int windMph = (int) Math.round(cur.optDouble("wind_speed_10m", 0));
        int windDeg = (int) Math.round(cur.optDouble("wind_direction_10m", 0));
        int code = cur.optInt("weather_code", 0);

        String[] dirs = {"N", "NE", "E", "SE", "S", "SW", "W", "NW"};
        String card = dirs[Math.round(((windDeg % 360 + 360) % 360) / 45f) % 8];
        String badge = code >= 95
                ? "⚡ THUNDERSTORM ALERT — Enforce 30-Min PIAA Delay"
                : feelsF >= 95
                        ? "🚨 PIAA HEAT DANGER (95°F+) — Mandatory Water/Gear Rules"
                        : feelsF >= 88
                                ? "⚠ PIAA HEAT CAUTION (88°F+) — Mandatory Hydration Breaks"
                                : feelsF <= 36
                                        ? "❄ Cold Sideline (≤36°F) — Lock-Screen Scorebug Ready"
                                        : "✓ Ideal Football Weather";

        JSONObject out = new JSONObject();
        out.put("locationLabel", label);
        out.put("tempF", tempF);
        out.put("feelsLikeF", feelsF);
        out.put("humidity", hum);
        out.put("windMph", windMph);
        out.put("windDeg", windDeg);
        out.put("windCardinal", card);
        out.put("weatherText", code >= 95 ? "Thunderstorm" : (code >= 51 ? "Wet Turf / Rain" : "Clear / Cloudy"));
        out.put("heatTier", feelsF >= 88 || code >= 95 ? "warning" : "normal");
        out.put("heatBadge", badge);
        return out;
    }

    // --- Native Pixel -> Live Family Bleacher Web Cast (with Offline Queueing) ---
    private void ensureRoomCredentials() {
        String room = prefs.getString(KEY_CAST_ROOM, "");
        String token = prefs.getString(KEY_CAST_TOKEN, "");
        if (room == null || room.length() < 4 || token == null || token.length() < 8) {
            regenerateRoomCode();
        }
    }

    public String regenerateRoomCode() {
        String alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
        Random rng = new Random();
        StringBuilder code = new StringBuilder();
        for (int i = 0; i < 6; i++) {
            code.append(alphabet.charAt(rng.nextInt(alphabet.length())));
        }
        StringBuilder tok = new StringBuilder();
        for (int i = 0; i < 16; i++) {
            tok.append(alphabet.charAt(rng.nextInt(alphabet.length())));
        }
        prefs.edit()
                .putString(KEY_CAST_ROOM, code.toString())
                .putString(KEY_CAST_TOKEN, tok.toString())
                .apply();
        totalReactions = 0;
        latestReactionSummary = "";
        return code.toString();
    }

    public String getCastRoomCode() {
        ensureRoomCredentials();
        return prefs.getString(KEY_CAST_ROOM, "SIDELN");
    }

    public String getCastShareUrl() {
        return CLOUD_BASE_URL + "/?cast=" + getCastRoomCode();
    }

    public boolean isBleacherCastEnabled() {
        return prefs.getBoolean(KEY_CAST_ENABLED, false);
    }

    public void setBleacherCastEnabled(boolean enabled, GameState currentState) {
        prefs.edit().putBoolean(KEY_CAST_ENABLED, enabled).apply();
        if (enabled && currentState != null) {
            pushCastSnapshotAsync(currentState);
        }
    }

    public boolean isOfflineQueued() {
        return offlineQueued;
    }

    public int getTotalReactions() {
        return totalReactions;
    }

    public String getLatestReactionSummary() {
        return latestReactionSummary;
    }

    private volatile String pendingCastCommentaryText = "";
    private volatile String pendingCastStingerType = "";

    public void pushCastSnapshotAsync(GameState g) {
        if (!isBleacherCastEnabled() || g == null) return;
        queuedOfflineGameJson = g.toJsonString();
        flushQueuedCastIfNeeded();
    }

    public void pushCastCommentaryCalloutAsync(
            GameState g, String commentaryText, String stingerType) {
        if (!isBleacherCastEnabled() || g == null) return;
        if (commentaryText != null && !commentaryText.trim().isEmpty()) {
            pendingCastCommentaryText = commentaryText.trim();
        }
        if (stingerType != null && !stingerType.trim().isEmpty()) {
            pendingCastStingerType = stingerType.trim();
        }
        queuedOfflineGameJson = g.toJsonString();
        flushQueuedCastIfNeeded();
    }

    public void flushQueuedCastIfNeeded() {
        if (!isBleacherCastEnabled() || castSyncInFlight) return;
        final String stateJson = queuedOfflineGameJson;
        if (stateJson == null || stateJson.isEmpty()) return;
        final String commText = pendingCastCommentaryText;
        final String stinger = pendingCastStingerType;
        pendingCastCommentaryText = "";
        pendingCastStingerType = "";
        queuedOfflineGameJson = null;
        castSyncInFlight = true;

        final String room = getCastRoomCode();
        final String token = prefs.getString(KEY_CAST_TOKEN, "");

        ioPool.execute(new Runnable() {
            @Override
            public void run() {
                boolean failed = false;
                try {
                    JSONObject reqBody = new JSONObject();
                    reqBody.put("roomCode", room);
                    reqBody.put("writeToken", token);
                    reqBody.put("gameState", new JSONObject(stateJson));
                    if (commText != null && !commText.isEmpty()) {
                        reqBody.put("commentaryText", commText);
                    }
                    if (stinger != null && !stinger.isEmpty()) {
                        reqBody.put("stingerType", stinger);
                    }

                    URL url = new URL(CLOUD_BASE_URL + "/api/bleacher-cast");
                    HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                    conn.setRequestMethod("POST");
                    conn.setConnectTimeout(5000);
                    conn.setReadTimeout(5000);
                    conn.setDoOutput(true);
                    conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
                    byte[] bytes = reqBody.toString().getBytes(StandardCharsets.UTF_8);
                    try (OutputStream os = conn.getOutputStream()) {
                        os.write(bytes);
                    }

                    int status = conn.getResponseCode();
                    if (status >= 200 && status < 300) {
                        StringBuilder sb = new StringBuilder();
                        try (BufferedReader br = new BufferedReader(
                                new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                            String line;
                            while ((line = br.readLine()) != null) sb.append(line);
                        }
                        JSONObject resp = new JSONObject(sb.toString());
                        JSONObject rx = resp.optJSONObject("reactions");
                        if (rx != null) {
                            totalReactions = rx.optInt("total", 0);
                            JSONArray rec = rx.optJSONArray("recent");
                            if (rec != null && rec.length() > 0) {
                                JSONObject top = rec.getJSONObject(0);
                                latestReactionSummary = top.optString("emoji", "🏈") + " from "
                                        + top.optString("sender", "Bleachers");
                            }
                        }
                        offlineQueued = false;
                    } else {
                        failed = true;
                    }
                    conn.disconnect();
                } catch (Exception e) {
                    failed = true;
                } finally {
                    if (failed && queuedOfflineGameJson == null) {
                        // Keep latest state queued so next tick/play auto-resyncs when cell signal returns
                        queuedOfflineGameJson = stateJson;
                        if (commText != null && !commText.isEmpty() && pendingCastCommentaryText.isEmpty()) {
                            pendingCastCommentaryText = commText;
                        }
                        if (stinger != null && !stinger.isEmpty() && pendingCastStingerType.isEmpty()) {
                            pendingCastStingerType = stinger;
                        }
                        offlineQueued = true;
                    }
                    castSyncInFlight = false;
                    mainHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            if (castListener != null) {
                                castListener.onCastStatusChanged(
                                        offlineQueued, totalReactions, latestReactionSummary);
                            }
                            if (!offlineQueued && queuedOfflineGameJson != null) {
                                flushQueuedCastIfNeeded();
                            }
                        }
                    });
                }
            }
        });
    }

    // --- Two-Way Standalone Pixel Watch 4 Live Sync (6-Digit PIN) ---
    private static final String KEY_WATCH_PIN = "pixel_watch4_sync_pin";
    private static final String KEY_WATCH_SYNC_ENABLED = "pixel_watch4_sync_enabled";

    public interface WatchRemoteUpdateListener {
        void onRemoteWatchState(GameState remoteGame, boolean remoteClockRunning, String remoteSource, int seq);
    }

    private volatile int lastAppliedWatchSeq = 0;
    private volatile boolean watchPushInFlight = false;
    private volatile boolean watchPollInFlight = false;
    private volatile String pendingWatchPushJson = null;
    private volatile boolean pendingWatchClockRunning = false;

    public String getWatchSyncPin() {
        String pin = prefs.getString(KEY_WATCH_PIN, "");
        if (pin == null || !pin.matches("[0-9]{6}")) {
            return regenerateWatchSyncPin();
        }
        return pin;
    }

    public String formatWatchSyncPinDisplay() {
        String pin = getWatchSyncPin();
        return pin.substring(0, 3) + "-" + pin.substring(3);
    }

    public String regenerateWatchSyncPin() {
        Random rng = new Random();
        int val = 100000 + rng.nextInt(900000);
        String pin = String.valueOf(val);
        prefs.edit().putString(KEY_WATCH_PIN, pin).apply();
        lastAppliedWatchSeq = 0;
        return pin;
    }

    public boolean setWatchSyncPin(String rawInput) {
        if (rawInput == null) return false;
        String digits = rawInput.replaceAll("[^0-9]", "");
        if (digits.length() != 6) return false;
        prefs.edit().putString(KEY_WATCH_PIN, digits).apply();
        lastAppliedWatchSeq = 0;
        return true;
    }

    public boolean isWatchSyncEnabled() {
        return prefs.getBoolean(KEY_WATCH_SYNC_ENABLED, false);
    }

    public void setWatchSyncEnabled(boolean enabled, GameState currentState, boolean clockRunning) {
        prefs.edit().putBoolean(KEY_WATCH_SYNC_ENABLED, enabled).apply();
        if (enabled && currentState != null) {
            pushWatchSyncStateAsync(currentState, clockRunning);
        }
    }

    public void pushWatchSyncStateAsync(GameState g, boolean clockRunning) {
        if (!isWatchSyncEnabled() || g == null) return;
        pendingWatchPushJson = g.toJsonString();
        pendingWatchClockRunning = clockRunning;
        flushPendingWatchPush();
    }

    private void flushPendingWatchPush() {
        if (!isWatchSyncEnabled() || watchPushInFlight) return;
        final String jsonStr = pendingWatchPushJson;
        if (jsonStr == null || jsonStr.isEmpty()) return;
        final boolean running = pendingWatchClockRunning;
        pendingWatchPushJson = null;
        watchPushInFlight = true;
        final String pin = getWatchSyncPin();

        ioPool.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    JSONObject body = new JSONObject();
                    body.put("pin", pin);
                    body.put("source", "phone");
                    body.put("clockRunning", running);
                    body.put("gameState", new JSONObject(jsonStr));

                    URL url = new URL(CLOUD_BASE_URL + "/api/watch-sync");
                    HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                    conn.setRequestMethod("POST");
                    conn.setConnectTimeout(4500);
                    conn.setReadTimeout(4500);
                    conn.setDoOutput(true);
                    conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
                    byte[] bytes = body.toString().getBytes(StandardCharsets.UTF_8);
                    try (OutputStream os = conn.getOutputStream()) {
                        os.write(bytes);
                    }
                    int code = conn.getResponseCode();
                    if (code >= 200 && code < 300) {
                        StringBuilder sb = new StringBuilder();
                        try (BufferedReader br = new BufferedReader(
                                new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                            String line;
                            while ((line = br.readLine()) != null) sb.append(line);
                        }
                        JSONObject resp = new JSONObject(sb.toString());
                        int seq = resp.optInt("seq", 0);
                        if (seq > lastAppliedWatchSeq) {
                            lastAppliedWatchSeq = seq;
                        }
                    }
                    conn.disconnect();
                } catch (Exception ignored) {
                } finally {
                    watchPushInFlight = false;
                    if (pendingWatchPushJson != null) {
                        mainHandler.post(new Runnable() {
                            @Override
                            public void run() {
                                flushPendingWatchPush();
                            }
                        });
                    }
                }
            }
        });
    }

    public void pollWatchSyncOnceAsync(final WatchRemoteUpdateListener listener) {
        if (!isWatchSyncEnabled() || watchPollInFlight || watchPushInFlight) return;
        watchPollInFlight = true;
        final String pin = getWatchSyncPin();
        ioPool.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    JSONObject resp = httpGetJson(CLOUD_BASE_URL + "/api/watch-sync?pin=" + pin, 4500);
                    final int seq = resp.optInt("seq", 0);
                    final String source = resp.optString("source", "");
                    final boolean remoteClock = resp.optBoolean("clockRunning", false);
                    JSONObject gsObj = resp.optJSONObject("gameState");
                    if (gsObj != null && seq > lastAppliedWatchSeq) {
                        lastAppliedWatchSeq = seq;
                        if (!"phone".equals(source)) {
                            final GameState parsed = GameState.fromJsonString(gsObj.toString());
                            mainHandler.post(new Runnable() {
                                @Override
                                public void run() {
                                    if (listener != null) {
                                        listener.onRemoteWatchState(parsed, remoteClock, source, seq);
                                    }
                                }
                            });
                        }
                    }
                } catch (Exception ignored) {
                } finally {
                    watchPollInFlight = false;
                }
            }
        });
    }

    // --- Wave 5 Pillar 1: Multi-Phone "2-Parent Sideline Crew" Co-Op Sync ---
    private static final String KEY_CREW_CODE = "sideline_crew_coop_code";
    private static final String KEY_CREW_ENABLED = "sideline_crew_coop_enabled";
    private static final String KEY_CREW_ROLE = "sideline_crew_coop_role"; // "spotter" | "clock" | "all"
    private static final String KEY_CREW_NAME = "sideline_crew_coop_name";
    private static final String KEY_CREW_CLIENT_ID = "sideline_crew_client_id";

    public interface CrewRemoteUpdateListener {
        void onRemoteCrewState(
                GameState mergedGame,
                boolean remoteClockRunning,
                String lastRole,
                String crewRosterLabel);
    }

    private volatile int lastAppliedCrewSeq = 0;
    private volatile boolean crewPushInFlight = false;
    private volatile boolean crewPollInFlight = false;
    private volatile String pendingCrewPushJson = null;
    private volatile boolean pendingCrewClockRunning = false;
    private volatile String latestCrewRosterSummary = "";

    public String getCrewClientId() {
        String cid = prefs.getString(KEY_CREW_CLIENT_ID, "");
        if (cid == null || cid.length() < 8) {
            cid = "px_" + (100000 + new Random().nextInt(900000));
            prefs.edit().putString(KEY_CREW_CLIENT_ID, cid).apply();
        }
        return cid;
    }

    public String getCrewCode() {
        String code = prefs.getString(KEY_CREW_CODE, "");
        if (code == null || !code.matches("[A-Z0-9]{4,10}")) {
            return regenerateCrewCode();
        }
        return code;
    }

    public String regenerateCrewCode() {
        String alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
        Random rng = new Random();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 6; i++) {
            sb.append(alphabet.charAt(rng.nextInt(alphabet.length())));
        }
        String code = sb.toString();
        prefs.edit().putString(KEY_CREW_CODE, code).apply();
        lastAppliedCrewSeq = 0;
        latestCrewRosterSummary = "";
        return code;
    }

    public boolean setCrewCode(String raw) {
        if (raw == null) return false;
        String clean = raw.trim().toUpperCase(Locale.US).replaceAll("[^A-Z0-9]", "");
        if (clean.length() < 4 || clean.length() > 10) return false;
        prefs.edit().putString(KEY_CREW_CODE, clean).apply();
        lastAppliedCrewSeq = 0;
        return true;
    }

    public String getCrewRole() {
        String r = prefs.getString(KEY_CREW_ROLE, "spotter");
        if (!"spotter".equals(r) && !"clock".equals(r) && !"all".equals(r)) {
            return "spotter";
        }
        return r;
    }

    public void setCrewRole(String role) {
        String clean = ("clock".equals(role) || "all".equals(role)) ? role : "spotter";
        prefs.edit().putString(KEY_CREW_ROLE, clean).apply();
    }

    public String getCrewMemberName() {
        String n = prefs.getString(KEY_CREW_NAME, "");
        return (n == null || n.trim().isEmpty()) ? "Parent 1" : n.trim();
    }

    public void setCrewMemberName(String name) {
        String clean = (name == null || name.trim().isEmpty()) ? "Parent 1" : name.trim();
        if (clean.length() > 22) clean = clean.substring(0, 22);
        prefs.edit().putString(KEY_CREW_NAME, clean).apply();
    }

    public boolean isCrewCoOpEnabled() {
        return prefs.getBoolean(KEY_CREW_ENABLED, false);
    }

    public void setCrewCoOpEnabled(boolean enabled, GameState currentState, boolean clockRunning) {
        prefs.edit().putBoolean(KEY_CREW_ENABLED, enabled).apply();
        if (enabled && currentState != null) {
            pushCrewCoOpStateAsync(currentState, clockRunning);
        }
    }

    public String getLatestCrewRosterSummary() {
        return latestCrewRosterSummary;
    }

    public void pushCrewCoOpStateAsync(GameState g, boolean clockRunning) {
        if (!isCrewCoOpEnabled() || g == null) return;
        pendingCrewPushJson = g.toJsonString();
        pendingCrewClockRunning = clockRunning;
        flushPendingCrewPush();
    }

    private void flushPendingCrewPush() {
        if (!isCrewCoOpEnabled() || crewPushInFlight) return;
        final String jsonStr = pendingCrewPushJson;
        if (jsonStr == null || jsonStr.isEmpty()) return;
        final boolean running = pendingCrewClockRunning;
        pendingCrewPushJson = null;
        crewPushInFlight = true;

        final String code = getCrewCode();
        final String cid = getCrewClientId();
        final String memberName = getCrewMemberName();
        final String role = getCrewRole();

        ioPool.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    JSONObject body = new JSONObject();
                    body.put("code", code);
                    body.put("clientId", cid);
                    body.put("memberName", memberName);
                    body.put("role", role);
                    body.put("clockRunning", running);
                    body.put("gameState", new JSONObject(jsonStr));

                    URL url = new URL(CLOUD_BASE_URL + "/api/crew-sync");
                    HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                    conn.setRequestMethod("POST");
                    conn.setConnectTimeout(4500);
                    conn.setReadTimeout(4500);
                    conn.setDoOutput(true);
                    conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
                    byte[] bytes = body.toString().getBytes(StandardCharsets.UTF_8);
                    try (OutputStream os = conn.getOutputStream()) {
                        os.write(bytes);
                    }
                    int status = conn.getResponseCode();
                    if (status >= 200 && status < 300) {
                        StringBuilder sb = new StringBuilder();
                        try (BufferedReader br = new BufferedReader(
                                new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                            String line;
                            while ((line = br.readLine()) != null) sb.append(line);
                        }
                        JSONObject resp = new JSONObject(sb.toString());
                        int seq = resp.optInt("seq", 0);
                        if (seq > lastAppliedCrewSeq) lastAppliedCrewSeq = seq;
                        latestCrewRosterSummary = parseCrewMembersSummary(resp.optJSONArray("members"));
                    }
                    conn.disconnect();
                } catch (Exception ignored) {
                } finally {
                    crewPushInFlight = false;
                    if (pendingCrewPushJson != null) {
                        mainHandler.post(new Runnable() {
                            @Override
                            public void run() {
                                flushPendingCrewPush();
                            }
                        });
                    }
                }
            }
        });
    }

    public interface CrewPttListener {
        void onIncomingCrewPtt(String senderName, String audioBase64, String audioMime, String quickCall);
    }

    private volatile int lastAppliedCrewPttSeq = 0;
    private volatile CrewPttListener crewPttListener;

    public void setCrewPttListener(CrewPttListener l) {
        this.crewPttListener = l;
    }

    public void sendCrewPttBurstAsync(
            final String audioBase64,
            final String audioMime,
            final String quickCall,
            final Runnable onDone) {
        final String code = getCrewCode();
        final String cid = getCrewClientId();
        final String memberName = getCrewMemberName();
        ioPool.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    JSONObject body = new JSONObject();
                    body.put("code", code);
                    body.put("clientId", cid);
                    body.put("memberName", memberName);
                    if (audioBase64 != null && !audioBase64.isEmpty()) {
                        body.put("audioBase64", audioBase64);
                        body.put("audioMime", audioMime != null ? audioMime : "audio/wav");
                    }
                    if (quickCall != null && !quickCall.isEmpty()) {
                        body.put("quickCall", quickCall);
                    }
                    URL url = new URL(CLOUD_BASE_URL + "/api/crew-sync/ptt");
                    HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                    conn.setRequestMethod("POST");
                    conn.setConnectTimeout(5000);
                    conn.setReadTimeout(5000);
                    conn.setDoOutput(true);
                    conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
                    byte[] bytes = body.toString().getBytes(StandardCharsets.UTF_8);
                    try (OutputStream os = conn.getOutputStream()) {
                        os.write(bytes);
                    }
                    int st = conn.getResponseCode();
                    if (st >= 200 && st < 300) {
                        StringBuilder sb = new StringBuilder();
                        try (BufferedReader br = new BufferedReader(
                                new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                            String line;
                            while ((line = br.readLine()) != null) sb.append(line);
                        }
                        JSONObject resp = new JSONObject(sb.toString());
                        int pSeq = resp.optInt("pttSeq", 0);
                        if (pSeq > lastAppliedCrewPttSeq) lastAppliedCrewPttSeq = pSeq;
                    }
                    conn.disconnect();
                } catch (Exception ignored) {
                } finally {
                    if (onDone != null) mainHandler.post(onDone);
                }
            }
        });
    }

    public void pollCrewCoOpOnceAsync(final CrewRemoteUpdateListener listener) {
        if (!isCrewCoOpEnabled() || crewPollInFlight || crewPushInFlight) return;
        crewPollInFlight = true;
        final String code = getCrewCode();
        final String cid = getCrewClientId();
        final String name = getCrewMemberName();
        final String myRole = getCrewRole();

        ioPool.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    String q = CLOUD_BASE_URL + "/api/crew-sync?code="
                            + URLEncoder.encode(code, "UTF-8")
                            + "&clientId=" + URLEncoder.encode(cid, "UTF-8")
                            + "&memberName=" + URLEncoder.encode(name, "UTF-8")
                            + "&role=" + URLEncoder.encode(myRole, "UTF-8");
                    JSONObject resp = httpGetJson(q, 4500);
                    final int seq = resp.optInt("seq", 0);
                    final String lastCid = resp.optString("lastClientId", "");
                    final String lastRole = resp.optString("lastRole", "all");
                    final boolean remoteClock = resp.optBoolean("clockRunning", false);
                    final String summary = parseCrewMembersSummary(resp.optJSONArray("members"));
                    latestCrewRosterSummary = summary;

                    JSONObject pttObj = resp.optJSONObject("ptt");
                    if (pttObj != null) {
                        int pSeq = pttObj.optInt("seq", 0);
                        String pSenderId = pttObj.optString("senderId", "");
                        if (pSeq > lastAppliedCrewPttSeq) {
                            lastAppliedCrewPttSeq = pSeq;
                            if (!cid.equals(pSenderId)) {
                                final String pSenderName = pttObj.optString("senderName", "Coach");
                                final String pAudioB64 = pttObj.optString("audioBase64", "");
                                final String pMime = pttObj.optString("audioMime", "audio/wav");
                                final String pQuick = pttObj.optString("quickCall", "");
                                mainHandler.post(new Runnable() {
                                    @Override
                                    public void run() {
                                        if (crewPttListener != null) {
                                            crewPttListener.onIncomingCrewPtt(
                                                    pSenderName, pAudioB64, pMime, pQuick);
                                        }
                                    }
                                });
                            }
                        }
                    }

                    JSONObject gsObj = resp.optJSONObject("gameState");
                    if (gsObj != null && seq > lastAppliedCrewSeq) {
                        lastAppliedCrewSeq = seq;
                        if (!cid.equals(lastCid)) {
                            final GameState parsed = GameState.fromJsonString(gsObj.toString());
                            mainHandler.post(new Runnable() {
                                @Override
                                public void run() {
                                    if (listener != null) {
                                        listener.onRemoteCrewState(parsed, remoteClock, lastRole, summary);
                                    }
                                }
                            });
                        }
                    }
                } catch (Exception ignored) {
                } finally {
                    crewPollInFlight = false;
                }
            }
        });
    }

    private static String parseCrewMembersSummary(JSONArray arr) {
        if (arr == null || arr.length() == 0) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < arr.length(); i++) {
            JSONObject m = arr.optJSONObject(i);
            if (m == null) continue;
            if (sb.length() > 0) sb.append("  •  ");
            String r = m.optString("role", "all");
            String roleShort = "clock".equals(r) ? "Clocks" : ("spotter".equals(r) ? "Spotter" : "Co-Op");
            sb.append(m.optString("name", "Parent")).append(" (").append(roleShort).append(")");
        }
        return sb.toString();
    }

    private static JSONObject httpGetJson(String urlStr, int timeoutMs) throws Exception {
        URL url = new URL(urlStr);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("GET");
        conn.setConnectTimeout(timeoutMs);
        conn.setReadTimeout(timeoutMs);
        conn.setRequestProperty("Accept", "application/json");
        int code = conn.getResponseCode();
        if (code < 200 || code >= 300) {
            conn.disconnect();
            throw new Exception("HTTP " + code);
        }
        StringBuilder sb = new StringBuilder();
        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) sb.append(line);
        } finally {
            conn.disconnect();
        }
        return new JSONObject(sb.toString());
    }
}
