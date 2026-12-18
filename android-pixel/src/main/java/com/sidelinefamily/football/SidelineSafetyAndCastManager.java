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

    public void pushCastSnapshotAsync(GameState g) {
        if (!isBleacherCastEnabled() || g == null) return;
        queuedOfflineGameJson = g.toJsonString();
        flushQueuedCastIfNeeded();
    }

    public void flushQueuedCastIfNeeded() {
        if (!isBleacherCastEnabled() || castSyncInFlight) return;
        final String stateJson = queuedOfflineGameJson;
        if (stateJson == null || stateJson.isEmpty()) return;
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
