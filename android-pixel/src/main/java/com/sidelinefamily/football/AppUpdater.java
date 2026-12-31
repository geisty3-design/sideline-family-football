package com.sidelinefamily.football;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * GitHub Releases In-App OTA Auto-Updater modeled after Geist Command Center (AppUpdater.kt).
 * Automatically checks GitHub Releases on launch, downloads the signed Pixel APK with live
 * percentage progress into getCacheDir()/updates, verifies ZIP/APK magic bytes, and triggers
 * an in-place Android PackageInstaller upgrade preserving offline SQLite games & rosters.
 */
public final class AppUpdater {

    public static final String DEFAULT_REPO = "geisty3-design/sideline-family-football";

    public static final class ReleaseUpdateInfo {
        public final String tagName;
        public final String versionClean;
        public final String releaseNotes;
        public final String apkDownloadUrl;
        public final String htmlUrl;
        public final boolean isNewer;

        public ReleaseUpdateInfo(
                String tagName,
                String versionClean,
                String releaseNotes,
                String apkDownloadUrl,
                String htmlUrl,
                boolean isNewer) {
            this.tagName = tagName;
            this.versionClean = versionClean;
            this.releaseNotes = releaseNotes;
            this.apkDownloadUrl = apkDownloadUrl;
            this.htmlUrl = htmlUrl;
            this.isNewer = isNewer;
        }
    }

    public interface CheckCallback {
        void onSuccess(ReleaseUpdateInfo info);
        void onError(String message);
    }

    public interface DownloadCallback {
        void onProgress(int percent);
        void onSuccess(File apkFile);
        void onError(String message);
    }

    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    public void checkLatestRelease(
            final String repoSlugInput,
            final String currentVersion,
            final CheckCallback callback) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    final ReleaseUpdateInfo info = checkLatestReleaseSync(repoSlugInput, currentVersion);
                    mainHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            callback.onSuccess(info);
                        }
                    });
                } catch (final Exception e) {
                    mainHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            String msg = e.getMessage();
                            callback.onError((msg == null || msg.isEmpty())
                                    ? "Unable to check GitHub Releases."
                                    : msg);
                        }
                    });
                }
            }
        }, "sideline-ota-check").start();
    }

    public static ReleaseUpdateInfo checkLatestReleaseSync(String repoSlugInput, String currentVersion)
            throws Exception {
        String cleanedRepo = normalizeRepoSlug(repoSlugInput);
        String[] parts = cleanedRepo.split("/");
        if (parts.length != 2 || parts[0].isEmpty() || parts[1].isEmpty()) {
            throw new IllegalArgumentException(
                    "Set your GitHub repo in 'owner/repo' format (e.g. " + DEFAULT_REPO + ").");
        }

        String apiUrl = "https://api.github.com/repos/" + cleanedRepo + "/releases/latest";
        HttpURLConnection conn = (HttpURLConnection) new URL(apiUrl).openConnection();
        conn.setRequestMethod("GET");
        conn.setConnectTimeout(8000);
        conn.setReadTimeout(8000);
        conn.setRequestProperty("Accept", "application/vnd.github+json");
        conn.setRequestProperty("User-Agent", "SidelineFamily-Android/" + currentVersion);

        String body;
        try {
            int code = conn.getResponseCode();
            if (code == 404) {
                throw new IllegalStateException(
                        "No published GitHub Release found yet for " + cleanedRepo + ".");
            }
            if (code < 200 || code >= 300) {
                throw new IllegalStateException("GitHub API returned HTTP " + code + ".");
            }
            StringBuilder sb = new StringBuilder();
            try (BufferedReader br = new BufferedReader(
                    new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = br.readLine()) != null) {
                    sb.append(line).append('\n');
                }
            }
            body = sb.toString();
        } finally {
            conn.disconnect();
        }

        JSONObject json = new JSONObject(body);
        String tagName = json.optString("tag_name", "v3.0.0").trim();
        String remoteVer = stripLeadingV(tagName);
        String rawNotes = json.optString("body", "").trim();
        String notes = rawNotes.length() > 420 ? rawNotes.substring(0, 420) + "…" : rawNotes;
        String htmlUrl = json.optString(
                "html_url", "https://github.com/" + cleanedRepo + "/releases");

        String apkUrl = "";
        JSONArray assets = json.optJSONArray("assets");
        if (assets != null) {
            for (int i = 0; i < assets.length(); i++) {
                JSONObject asset = assets.optJSONObject(i);
                if (asset == null) continue;
                String name = asset.optString("name", "");
                String lower = name.toLowerCase(Locale.US);
                if (lower.endsWith(".apk") && !lower.contains("watch")) {
                    apkUrl = asset.optString("browser_download_url", "");
                    if (!apkUrl.isEmpty()) break;
                }
            }
        }

        // Fallback to the signed APK committed at this exact GitHub release tag if no binary asset was attached
        if (apkUrl.isEmpty() && !tagName.isEmpty()) {
            apkUrl = "https://raw.githubusercontent.com/" + cleanedRepo + "/" + tagName
                    + "/public/downloads/SidelineFamily-Pixel.apk";
        }

        boolean newer = isRemoteVersionNewer(remoteVer, currentVersion);
        return new ReleaseUpdateInfo(tagName, remoteVer, notes, apkUrl, htmlUrl, newer);
    }

    public void downloadApkToCache(
            final Context context,
            final String downloadUrl,
            final DownloadCallback callback) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    if (downloadUrl == null || downloadUrl.trim().isEmpty()) {
                        throw new IllegalArgumentException("Release does not contain an .apk download URL.");
                    }
                    File updatesDir = new File(context.getCacheDir(), "updates");
                    if (!updatesDir.exists() && !updatesDir.mkdirs()) {
                        throw new IllegalStateException("Unable to create cache/updates directory.");
                    }
                    File partFile = new File(updatesDir, "SidelineFamily-latest.apk.part");
                    final File targetFile = new File(updatesDir, "SidelineFamily-latest.apk");

                    HttpURLConnection conn = openFollowingRedirects(downloadUrl.trim(), 5);
                    try {
                        int code = conn.getResponseCode();
                        if (code < 200 || code >= 300) {
                            throw new IllegalStateException("APK download failed with HTTP " + code + ".");
                        }
                        long total = conn.getContentLengthLong();
                        long downloaded = 0L;
                        int lastReportedPct = -1;

                        try (InputStream input = conn.getInputStream();
                             FileOutputStream output = new FileOutputStream(partFile)) {
                            byte[] buf = new byte[8 * 1024];
                            int read;
                            while ((read = input.read(buf)) > 0) {
                                output.write(buf, 0, read);
                                downloaded += read;
                                if (total > 0) {
                                    final int pct = Math.max(0, Math.min(100,
                                            (int) ((downloaded * 100L) / total)));
                                    if (pct != lastReportedPct) {
                                        lastReportedPct = pct;
                                        mainHandler.post(new Runnable() {
                                            @Override
                                            public void run() {
                                                callback.onProgress(pct);
                                            }
                                        });
                                    }
                                }
                            }
                            output.getFD().sync();
                        }
                    } finally {
                        conn.disconnect();
                    }

                    verifyValidApkArchive(context, partFile);
                    if (targetFile.exists()) {
                        //noinspection ResultOfMethodCallIgnored
                        targetFile.delete();
                    }
                    if (!partFile.renameTo(targetFile)) {
                        throw new IllegalStateException("Failed to finalize downloaded APK in cache.");
                    }

                    mainHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            callback.onProgress(100);
                            callback.onSuccess(targetFile);
                        }
                    });
                } catch (final Exception e) {
                    mainHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            String msg = e.getMessage();
                            callback.onError((msg == null || msg.isEmpty())
                                    ? "APK download failed."
                                    : msg);
                        }
                    });
                }
            }
        }, "sideline-ota-download").start();
    }

    private static HttpURLConnection openFollowingRedirects(String urlStr, int maxHops) throws Exception {
        String current = urlStr;
        for (int hop = 0; hop <= maxHops; hop++) {
            HttpURLConnection conn = (HttpURLConnection) new URL(current).openConnection();
            conn.setInstanceFollowRedirects(false);
            conn.setUseCaches(false);
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(20000);
            conn.setRequestProperty("User-Agent", "SidelineFamily-Updater");
            conn.setRequestProperty("Cache-Control", "no-cache");
            int code = conn.getResponseCode();
            if (code == HttpURLConnection.HTTP_MOVED_PERM
                    || code == HttpURLConnection.HTTP_MOVED_TEMP
                    || code == HttpURLConnection.HTTP_SEE_OTHER
                    || code == 307
                    || code == 308) {
                String location = conn.getHeaderField("Location");
                conn.disconnect();
                if (location == null || location.isEmpty()) {
                    throw new IllegalStateException("Redirect missing Location header.");
                }
                current = new URL(new URL(current), location).toString();
                continue;
            }
            return conn;
        }
        throw new IllegalStateException("Too many redirects while downloading APK.");
    }

    @SuppressWarnings("deprecation")
    private static void verifyValidApkArchive(Context context, File file) throws Exception {
        if (file == null || !file.isFile() || file.length() < 16384L) {
            throw new IllegalStateException("Downloaded file is incomplete or not a valid APK.");
        }
        byte[] magic = new byte[4];
        try (FileInputStream fis = new FileInputStream(file)) {
            if (fis.read(magic) != 4
                    || magic[0] != 0x50
                    || magic[1] != 0x4B
                    || magic[2] != 0x03
                    || magic[3] != 0x04) {
                throw new IllegalStateException("Downloaded file is not a valid signed APK package.");
            }
        }
        if (context != null) {
            android.content.pm.PackageManager pm = context.getPackageManager();
            android.content.pm.PackageInfo archiveInfo =
                    pm.getPackageArchiveInfo(file.getAbsolutePath(), 0);
            android.content.pm.PackageInfo installedInfo =
                    pm.getPackageInfo(context.getPackageName(), 0);
            if (archiveInfo != null && installedInfo != null) {
                long archiveCode = Build.VERSION.SDK_INT >= 28
                        ? archiveInfo.getLongVersionCode()
                        : archiveInfo.versionCode;
                long installedCode = Build.VERSION.SDK_INT >= 28
                        ? installedInfo.getLongVersionCode()
                        : installedInfo.versionCode;
                if (archiveCode <= installedCode) {
                    throw new IllegalStateException(
                            "Release binary is v"
                                    + archiveInfo.versionName
                                    + " (build "
                                    + archiveCode
                                    + "), not newer than installed build "
                                    + installedCode
                                    + ". Wait 30s for GitHub Actions and retry.");
                }
            }
        }
    }

    /**
     * Launches the Android system PackageInstaller (or Unknown App Sources settings screen on first
     * run if permission hasn't been toggled yet). Returns true if the installer intent was launched,
     * or false if the user was sent to Settings to toggle "Allow from this source" first.
     */
    public static boolean promptInstallApk(Context context, File apkFile) {
        if (Build.VERSION.SDK_INT >= 26
                && !context.getPackageManager().canRequestPackageInstalls()) {
            Intent permIntent = new Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:" + context.getPackageName()));
            permIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(permIntent);
            return false;
        }

        Uri apkUri = ApkFileProvider.getUriForApk(context, apkFile);
        Intent installIntent = new Intent(Intent.ACTION_VIEW);
        installIntent.setDataAndType(apkUri, "application/vnd.android.package-archive");
        installIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        installIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        context.startActivity(installIntent);
        return true;
    }

    public static boolean isRemoteVersionNewer(String remote, String current) {
        List<Integer> rParts = parseVersionParts(stripLeadingV(remote));
        List<Integer> cParts = parseVersionParts(stripLeadingV(current));
        int maxLen = Math.max(rParts.size(), cParts.size());
        for (int i = 0; i < maxLen; i++) {
            int r = (i < rParts.size()) ? rParts.get(i).intValue() : 0;
            int c = (i < cParts.size()) ? cParts.get(i).intValue() : 0;
            if (r > c) return true;
            if (r < c) return false;
        }
        return false;
    }

    private static List<Integer> parseVersionParts(String ver) {
        List<Integer> out = new ArrayList<>();
        if (ver == null) return out;
        String[] tokens = ver.split("[.\\-]");
        for (String tok : tokens) {
            try {
                out.add(Integer.valueOf(Integer.parseInt(tok.trim())));
            } catch (NumberFormatException ignored) {
            }
        }
        return out;
    }

    public static String normalizeRepoSlug(String raw) {
        if (raw == null) return "";
        String s = raw.trim();
        if (s.startsWith("https://github.com/")) {
            s = s.substring("https://github.com/".length());
        } else if (s.startsWith("http://github.com/")) {
            s = s.substring("http://github.com/".length());
        }
        while (s.startsWith("/")) s = s.substring(1);
        while (s.endsWith("/")) s = s.substring(0, s.length() - 1);
        if (s.endsWith(".git")) s = s.substring(0, s.length() - 4);
        return s.trim();
    }

    private static String stripLeadingV(String s) {
        if (s == null) return "";
        String t = s.trim();
        if (t.startsWith("v") || t.startsWith("V")) {
            return t.substring(1).trim();
        }
        return t;
    }
}
