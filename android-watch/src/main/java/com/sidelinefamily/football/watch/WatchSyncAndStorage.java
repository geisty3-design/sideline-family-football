package com.sidelinefamily.football.watch;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import com.sidelinefamily.football.GameState;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.json.JSONObject;

/**
 * Offline On-Watch Persistence + Two-Way Live Sync Client (Pixel Watch 4 <-> Pixel Phone <-> Web)
 * via 6-digit numeric PIN on /api/watch-sync, with automatic offline queueing when away from Wi-Fi/LTE.
 */
public final class WatchSyncAndStorage {

    private static final String PREFS = "sideline_pixel_watch4_store_v1";
    private static final String KEY_ACTIVE_GAME_JSON = "active_watch_game_json";
    private static final String KEY_SYNC_PIN = "watch_sync_pin_6";
    private static final String KEY_SYNC_ENABLED = "watch_sync_enabled";
    private static final String KEY_KEEP_AWAKE = "watch_keep_awake";
    private static final String KEY_CROWN_YARD_MODE = "watch_crown_yard_mode";
    private static final String KEY_AUTO_AOD = "watch_auto_wireframe_aod";
    private static final String KEY_WATCH_FACE_ONGOING = "watch_face_ongoing_pill";

    public static final String CLOUD_BASE_URL = "https://sideline-family.cloud.run";
    public static final String GITHUB_REPO = "geisty3-design/sideline-family-football";

    public interface RemoteSyncListener {
        void onRemoteGameArrived(GameState remoteGame, boolean remoteClockRunning, String source, int seq);
        void onSyncStatusChanged(boolean online, String badgeText);
    }

    public interface ReleaseCheckListener {
        void onReleaseResult(String latestTag, boolean isNewer, String message);
    }

    private final SharedPreferences prefs;
    private final ExecutorService ioPool = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private volatile int lastSeenSeq = 0;
    private volatile boolean pushInFlight = false;
    private volatile boolean pollInFlight = false;
    private volatile String queuedPushJson = null;
    private volatile boolean queuedClockRunning = false;
    private volatile boolean lastPushOnline = true;
    private RemoteSyncListener listener;

    public WatchSyncAndStorage(Context context) {
        this.prefs = context.getApplicationContext()
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public void setRemoteSyncListener(RemoteSyncListener l) {
        this.listener = l;
    }

    // --- Offline On-Watch Game Draft Storage ---
    public GameState loadSavedGameOrFresh() {
        String raw = prefs.getString(KEY_ACTIVE_GAME_JSON, "");
        if (raw != null && !raw.isEmpty()) {
            return GameState.fromJsonString(raw);
        }
        return GameState.createFresh("youth_flag");
    }

    public void saveGameLocally(GameState game) {
        if (game == null) return;
        prefs.edit().putString(KEY_ACTIVE_GAME_JSON, game.toJsonString()).apply();
    }

    public boolean isKeepAwakeEnabled() {
        return prefs.getBoolean(KEY_KEEP_AWAKE, true);
    }

    public void setKeepAwakeEnabled(boolean on) {
        prefs.edit().putBoolean(KEY_KEEP_AWAKE, on).apply();
    }

    public int getCrownFieldMode() {
        if (!prefs.contains("crown_field_mode_v91")) {
            return prefs.getBoolean(KEY_CROWN_YARD_MODE, true) ? 0 : 2;
        }
        return prefs.getInt("crown_field_mode_v91", 0);
    }

    public int cycleCrownFieldMode() {
        int next = (getCrownFieldMode() + 1) % 3;
        prefs.edit()
                .putInt("crown_field_mode_v91", next)
                .putBoolean(KEY_CROWN_YARD_MODE, next != 2)
                .apply();
        return next;
    }

    public boolean isCrownYardageMode() {
        return getCrownFieldMode() != 2;
    }

    public void setCrownYardageMode(boolean on) {
        prefs.edit()
                .putBoolean(KEY_CROWN_YARD_MODE, on)
                .putInt("crown_field_mode_v91", on ? 0 : 2)
                .apply();
    }

    public boolean isAutoAodEnabled() {
        return prefs.getBoolean(KEY_AUTO_AOD, true);
    }

    public void setAutoAodEnabled(boolean on) {
        prefs.edit().putBoolean(KEY_AUTO_AOD, on).apply();
    }

    public boolean isWatchFaceOngoingEnabled() {
        return prefs.getBoolean(KEY_WATCH_FACE_ONGOING, false);
    }

    public void setWatchFaceOngoingEnabled(boolean on) {
        prefs.edit().putBoolean(KEY_WATCH_FACE_ONGOING, on).apply();
    }

    // --- Two-Way 6-Digit PIN Sync ---
    public String getSyncPin() {
        String pin = prefs.getString(KEY_SYNC_PIN, "");
        if (pin == null || !pin.matches("[0-9]{6}")) {
            return generateNewPin();
        }
        return pin;
    }

    public String formatPin() {
        String p = getSyncPin();
        return p.substring(0, 3) + "-" + p.substring(3);
    }

    public String generateNewPin() {
        int val = 100000 + new Random().nextInt(900000);
        String pin = String.valueOf(val);
        prefs.edit().putString(KEY_SYNC_PIN, pin).apply();
        lastSeenSeq = 0;
        return pin;
    }

    public boolean setSyncPin(String rawDigits) {
        if (rawDigits == null) return false;
        String clean = rawDigits.replaceAll("[^0-9]", "");
        if (clean.length() != 6) return false;
        prefs.edit().putString(KEY_SYNC_PIN, clean).apply();
        lastSeenSeq = 0;
        return true;
    }

    public boolean isSyncEnabled() {
        return prefs.getBoolean(KEY_SYNC_ENABLED, false);
    }

    public void setSyncEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_SYNC_ENABLED, enabled).apply();
        if (!enabled) {
            lastSeenSeq = 0;
        }
    }

    public boolean isLastPushOnline() {
        return lastPushOnline;
    }

    private String ensureWatchPeerId() {
        String id = prefs.getString("v10_watch_peer_id", "");
        if (id == null || id.isEmpty()) {
            id = "pw4_" + Integer.toHexString(new Random().nextInt(0x7fffffff));
            prefs.edit().putString("v10_watch_peer_id", id).apply();
        }
        return id;
    }

    public synchronized int getV10DeadZoneQueueCount() {
        try {
            org.json.JSONArray arr =
                    new org.json.JSONArray(prefs.getString("v10_deadzone_queue_json", "[]"));
            return arr.length();
        } catch (Exception e) {
            return 0;
        }
    }

    public synchronized void clearV10DeadZoneQueue() {
        prefs.edit().putString("v10_deadzone_queue_json", "[]").apply();
    }

    public synchronized void enqueueV10DeadZoneItem(JSONObject item) {
        if (item == null) return;
        try {
            org.json.JSONArray arr =
                    new org.json.JSONArray(prefs.getString("v10_deadzone_queue_json", "[]"));
            arr.put(item);
            org.json.JSONArray trimmed = new org.json.JSONArray();
            int start = Math.max(0, arr.length() - 60);
            for (int i = start; i < arr.length(); i++) {
                trimmed.put(arr.get(i));
            }
            prefs.edit().putString("v10_deadzone_queue_json", trimmed.toString()).apply();
        } catch (Exception ignored) {
        }
    }

    public void enqueueV10MprDelta(String playerTag, int delta, GameState currentGame, boolean running) {
        try {
            JSONObject item = new JSONObject();
            item.put("id", ensureWatchPeerId() + "_mpr_" + System.currentTimeMillis());
            item.put("kind", "mpr");
            item.put("playerTag", playerTag);
            item.put("delta", delta);
            enqueueV10DeadZoneItem(item);
            if (isSyncEnabled() && currentGame != null) {
                pushStateFromWatchAsync(currentGame, running);
            }
        } catch (Exception ignored) {
        }
    }

    public void forceFlushV10DualSyncNow(
            GameState currentGame, boolean clockRunning, final Runnable onDone) {
        if (currentGame != null) {
            queuedPushJson = currentGame.toJsonString();
            queuedClockRunning = clockRunning;
        }
        flushQueuedWatchPushWithCallback(onDone);
    }

    public void pushStateFromWatchAsync(GameState game, boolean clockRunning) {
        if (!isSyncEnabled() || game == null) return;
        queuedPushJson = game.toJsonString();
        queuedClockRunning = clockRunning;
        flushQueuedWatchPush();
    }

    private void flushQueuedWatchPush() {
        flushQueuedWatchPushWithCallback(null);
    }

    private void flushQueuedWatchPushWithCallback(final Runnable onDone) {
        if ((!isSyncEnabled() && onDone == null) || pushInFlight) return;
        String candidateJson = queuedPushJson;
        if ((candidateJson == null || candidateJson.isEmpty()) && onDone != null) {
            candidateJson = prefs.getString(KEY_ACTIVE_GAME_JSON, null);
        }
        final String payloadJson = candidateJson;
        if (payloadJson == null || payloadJson.isEmpty()) {
            if (onDone != null) mainHandler.post(onDone);
            return;
        }
        final boolean running = queuedClockRunning;
        queuedPushJson = null;
        pushInFlight = true;
        final String pin = getSyncPin();
        final String peerId = ensureWatchPeerId();

        ioPool.execute(new Runnable() {
            @Override
            public void run() {
                boolean ok = false;
                try {
                    // Path 1: Classic /api/watch-sync 1-to-1 sync
                    JSONObject req = new JSONObject();
                    req.put("pin", pin);
                    req.put("source", "watch4");
                    req.put("clockRunning", running);
                    req.put("gameState", new JSONObject(payloadJson));

                    URL url = new URL(CLOUD_BASE_URL + "/api/watch-sync");
                    HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                    conn.setRequestMethod("POST");
                    conn.setConnectTimeout(4500);
                    conn.setReadTimeout(4500);
                    conn.setDoOutput(true);
                    conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
                    byte[] bytes = req.toString().getBytes(StandardCharsets.UTF_8);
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
                        if (seq > lastSeenSeq) lastSeenSeq = seq;
                        ok = true;
                    }
                    conn.disconnect();

                    // Path 2: V10 Multi-Device Sideline Mesh heartbeat + deduplicated queue flush
                    org.json.JSONArray pendingArr;
                    synchronized (WatchSyncAndStorage.this) {
                        pendingArr =
                                new org.json.JSONArray(
                                        prefs.getString("v10_deadzone_queue_json", "[]"));
                    }
                    JSONObject meshReq = new JSONObject();
                    meshReq.put("pin", pin);
                    meshReq.put("peerId", peerId);
                    meshReq.put("role", "Pixel Watch 4");
                    meshReq.put("platform", "Pixel Watch 4");
                    if (pendingArr.length() > 0) {
                        meshReq.put("action", "flush_watch_queue");
                        meshReq.put("queue", pendingArr);
                    } else {
                        meshReq.put("action", "flush_watch_queue");
                        org.json.JSONArray snapWrap = new org.json.JSONArray();
                        JSONObject snapItem = new JSONObject();
                        snapItem.put("id", peerId + "_snap_" + System.currentTimeMillis());
                        snapItem.put("kind", "snapshot");
                        snapItem.put("gameState", new JSONObject(payloadJson));
                        snapWrap.put(snapItem);
                        meshReq.put("queue", snapWrap);
                    }
                    URL meshUrl = new URL(CLOUD_BASE_URL + "/api/v10-mesh");
                    HttpURLConnection mConn = (HttpURLConnection) meshUrl.openConnection();
                    mConn.setRequestMethod("POST");
                    mConn.setConnectTimeout(4500);
                    mConn.setReadTimeout(4500);
                    mConn.setDoOutput(true);
                    mConn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
                    byte[] mBytes = meshReq.toString().getBytes(StandardCharsets.UTF_8);
                    try (OutputStream os = mConn.getOutputStream()) {
                        os.write(mBytes);
                    }
                    int mCode = mConn.getResponseCode();
                    if (mCode >= 200 && mCode < 300) {
                        ok = true;
                        clearV10DeadZoneQueue();
                    }
                    mConn.disconnect();
                } catch (Exception ignored) {
                    ok = false;
                } finally {
                    lastPushOnline = ok;
                    if (!ok) {
                        if (queuedPushJson == null) {
                            queuedPushJson = payloadJson;
                            queuedClockRunning = running;
                        }
                        try {
                            JSONObject snapItem = new JSONObject();
                            snapItem.put("id", peerId + "_dz_" + System.currentTimeMillis());
                            snapItem.put("kind", "snapshot");
                            snapItem.put("gameState", new JSONObject(payloadJson));
                            enqueueV10DeadZoneItem(snapItem);
                        } catch (Exception ignored2) {
                        }
                    }
                    pushInFlight = false;
                    final boolean finalOk = ok;
                    mainHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            if (listener != null) {
                                int qCnt = getV10DeadZoneQueueCount();
                                listener.onSyncStatusChanged(
                                        finalOk,
                                        finalOk
                                                ? ("● V10 SYNC " + formatPin())
                                                : ("◌ QUEUED (" + qCnt + ") " + formatPin()));
                            }
                            if (onDone != null) onDone.run();
                            if (finalOk && queuedPushJson != null) {
                                flushQueuedWatchPush();
                            }
                        }
                    });
                }
            }
        });
    }

    public void pollFromPhoneOrWebAsync() {
        if (!isSyncEnabled() || pollInFlight || pushInFlight) return;
        if (queuedPushJson != null && !lastPushOnline) {
            flushQueuedWatchPush();
            return;
        }
        pollInFlight = true;
        final String pin = getSyncPin();

        ioPool.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    URL url = new URL(CLOUD_BASE_URL + "/api/watch-sync?pin=" + pin);
                    HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                    conn.setRequestMethod("GET");
                    conn.setConnectTimeout(4500);
                    conn.setReadTimeout(4500);
                    conn.setRequestProperty("Accept", "application/json");
                    int code = conn.getResponseCode();
                    if (code >= 200 && code < 300) {
                        StringBuilder sb = new StringBuilder();
                        try (BufferedReader br = new BufferedReader(
                                new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                            String line;
                            while ((line = br.readLine()) != null) sb.append(line);
                        }
                        conn.disconnect();
                        JSONObject resp = new JSONObject(sb.toString());
                        final int seq = resp.optInt("seq", 0);
                        final String source = resp.optString("source", "");
                        final boolean remoteClock = resp.optBoolean("clockRunning", false);
                        JSONObject gs = resp.optJSONObject("gameState");
                        lastPushOnline = true;
                        if (gs != null && seq > lastSeenSeq) {
                            lastSeenSeq = seq;
                            if (!"watch4".equals(source)) {
                                final GameState parsed = GameState.fromJsonString(gs.toString());
                                mainHandler.post(new Runnable() {
                                    @Override
                                    public void run() {
                                        if (listener != null) {
                                            listener.onRemoteGameArrived(parsed, remoteClock, source, seq);
                                            listener.onSyncStatusChanged(true, "● SYNC " + formatPin());
                                        }
                                    }
                                });
                            }
                        }
                    } else {
                        conn.disconnect();
                    }
                } catch (Exception ignored) {
                } finally {
                    pollInFlight = false;
                }
            }
        });
    }

    private volatile String latestWatchApkUrl = "";
    private volatile String latestRemoteTag = "";

    public interface WatchOtaDownloadListener {
        void onProgress(int percent);
        void onDownloaded(java.io.File apkFile);
        void onError(String message);
    }

    public String getLatestWatchApkUrl() {
        return latestWatchApkUrl;
    }

    public String getLatestRemoteTag() {
        return latestRemoteTag;
    }

    public void checkLatestWatchReleaseAsync(
            final String installedVer, final ReleaseCheckListener cb) {
        ioPool.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    URL url = new URL("https://api.github.com/repos/" + GITHUB_REPO + "/releases/latest");
                    HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                    conn.setRequestMethod("GET");
                    conn.setConnectTimeout(6500);
                    conn.setReadTimeout(6500);
                    conn.setRequestProperty("Accept", "application/vnd.github+json");
                    conn.setRequestProperty("User-Agent", "SidelineWatch4/" + installedVer);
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
                    }
                    conn.disconnect();
                    JSONObject obj = new JSONObject(sb.toString());
                    final String tag = obj.optString("tag_name", "v4.6.0").trim();
                    String cleanRemote = tag.startsWith("v") || tag.startsWith("V") ? tag.substring(1) : tag;
                    final boolean newer = compareSemver(cleanRemote, installedVer) > 0;

                    String watchAssetUrl = "";
                    org.json.JSONArray assets = obj.optJSONArray("assets");
                    if (assets != null) {
                        for (int i = 0; i < assets.length(); i++) {
                            JSONObject a = assets.optJSONObject(i);
                            if (a == null) continue;
                            String nm = a.optString("name", "").toLowerCase(java.util.Locale.US);
                            if (nm.endsWith(".apk") && nm.contains("watch")) {
                                watchAssetUrl = a.optString("browser_download_url", "");
                                break;
                            }
                        }
                    }
                    if (watchAssetUrl.isEmpty()) {
                        watchAssetUrl = "https://github.com/" + GITHUB_REPO
                                + "/releases/download/" + tag + "/SidelineFamily-PixelWatch4.apk";
                    }
                    latestRemoteTag = tag;
                    latestWatchApkUrl = newer ? watchAssetUrl : "";

                    mainHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            if (cb != null) {
                                cb.onReleaseResult(
                                        tag,
                                        newer,
                                        newer
                                                ? ("⬇ Update " + tag + " Ready • Tap to Install on Wrist")
                                                : ("✓ Up to date (" + tag + ")"));
                            }
                        }
                    });
                } catch (final Exception e) {
                    mainHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            if (cb != null) {
                                cb.onReleaseResult("", false, "Offline — installed v" + installedVer);
                            }
                        }
                    });
                }
            }
        });
    }

    public void downloadWatchApkAsync(
            final Context context,
            final String downloadUrl,
            final WatchOtaDownloadListener cb) {
        if (downloadUrl == null || downloadUrl.trim().isEmpty()) {
            if (cb != null) cb.onError("No Watch APK URL found");
            return;
        }
        ioPool.execute(new Runnable() {
            @Override
            public void run() {
                HttpURLConnection conn = null;
                try {
                    String currentUrl = downloadUrl.trim();
                    for (int hop = 0; hop < 6; hop++) {
                        conn = (HttpURLConnection) new URL(currentUrl).openConnection();
                        conn.setInstanceFollowRedirects(true);
                        conn.setConnectTimeout(10000);
                        conn.setReadTimeout(15000);
                        conn.setRequestProperty("User-Agent", "SidelineWatch4-OTA");
                        int code = conn.getResponseCode();
                        if (code == HttpURLConnection.HTTP_MOVED_PERM
                                || code == HttpURLConnection.HTTP_MOVED_TEMP
                                || code == HttpURLConnection.HTTP_SEE_OTHER
                                || code == 307 || code == 308) {
                            String nextLoc = conn.getHeaderField("Location");
                            conn.disconnect();
                            if (nextLoc == null || nextLoc.isEmpty()) {
                                throw new Exception("Empty redirect");
                            }
                            currentUrl = nextLoc;
                            continue;
                        }
                        if (code < 200 || code >= 300) {
                            conn.disconnect();
                            throw new Exception("HTTP " + code);
                        }
                        break;
                    }

                    java.io.File dir = new java.io.File(context.getCacheDir(), "updates");
                    if (!dir.exists()) dir.mkdirs();
                    final java.io.File outFile = new java.io.File(dir, "SidelineFamily-PixelWatch4-ota.apk");
                    int totalBytes = conn.getContentLength();
                    long downloaded = 0L;
                    int lastPct = -1;

                    try (java.io.InputStream in = conn.getInputStream();
                            java.io.FileOutputStream fos = new java.io.FileOutputStream(outFile)) {
                        byte[] buf = new byte[8192];
                        int n;
                        while ((n = in.read(buf)) != -1) {
                            fos.write(buf, 0, n);
                            downloaded += n;
                            if (totalBytes > 0) {
                                final int pct = (int) Math.min(99L, (downloaded * 100L) / totalBytes);
                                if (pct != lastPct) {
                                    lastPct = pct;
                                    mainHandler.post(new Runnable() {
                                        @Override
                                        public void run() {
                                            if (cb != null) cb.onProgress(pct);
                                        }
                                    });
                                }
                            }
                        }
                    }
                    conn.disconnect();

                    if (outFile.length() < 16384L) {
                        throw new Exception("Incomplete APK download");
                    }
                    mainHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            if (cb != null) cb.onDownloaded(outFile);
                        }
                    });
                } catch (final Exception e) {
                    if (conn != null) conn.disconnect();
                    mainHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            if (cb != null) cb.onError("OTA failed: " + e.getMessage());
                        }
                    });
                }
            }
        });
    }

    public static boolean promptInstallWatchApk(android.app.Activity activity, java.io.File apkFile) {
        if (activity == null || apkFile == null || !apkFile.isFile()) return false;
        try {
            if (android.os.Build.VERSION.SDK_INT >= 26
                    && !activity.getPackageManager().canRequestPackageInstalls()) {
                android.content.Intent perm = new android.content.Intent(
                        android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        android.net.Uri.parse("package:" + activity.getPackageName()));
                activity.startActivity(perm);
                return false;
            }
            android.net.Uri apkUri = WatchApkFileProvider.getUriForApk(activity, apkFile);
            android.content.Intent install = new android.content.Intent(android.content.Intent.ACTION_VIEW);
            install.setDataAndType(apkUri, "application/vnd.android.package-archive");
            install.addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION);
            install.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK);
            activity.startActivity(install);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private static int compareSemver(String a, String b) {
        String[] pa = a.split("\\.");
        String[] pb = b.split("\\.");
        int len = Math.max(pa.length, pb.length);
        for (int i = 0; i < len; i++) {
            int va = i < pa.length ? parsePart(pa[i]) : 0;
            int vb = i < pb.length ? parsePart(pb[i]) : 0;
            if (va != vb) return va - vb;
        }
        return 0;
    }

    private static int parsePart(String s) {
        try {
            return Integer.parseInt(s.replaceAll("[^0-9]", ""));
        } catch (Exception e) {
            return 0;
        }
    }
}
