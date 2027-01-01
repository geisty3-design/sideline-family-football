package com.sidelinefamily.football;

import android.app.Activity;
import android.app.Dialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Sideline Family — Wave 5 of 100 (v10.0.0 MAJOR UPGRADE #1):
 * V10 Multi-Device Sideline Mesh, Read-Only Family Play-by-Play Ticker Link,
 * Cross-Device Profile & Top-8 Sync, Full-Game Visual Play Timeline Scrubber (Undo/Redo),
 * and V10 Portable Full-Season Archive Bundle (.JSON + .CSV Backup & Restore).
 *
 * Built exclusively on the Android 18 Beta • Google Pixel 10 Pro XL Super Actua design standard
 * (ProStudioUi.createPixel10Android18Sheet: 36dp concentric squircles, GPU behind-window blur,
 * 120Hz Material 3 Expressive spring touch physics, and zero pre-filled fake stats).
 */
public final class Wave31V10MultiDeviceMeshSuite {

    private static final String PREFS_V10 = "sideline_v10_major_mesh_suite_v1";
    private static final String KEY_PEER_ID = "v10_peer_id";
    private static final String KEY_MESH_PIN = "v10_mesh_pin";
    private static final String KEY_TICKER_ID = "v10_ticker_id";
    private static final String KEY_MESH_ROLE = "v10_mesh_role";
    private static final String KEY_AUTO_SYNC = "v10_auto_sync";
    private static final String KEY_TIMELINE_JSON = "v10_play_timeline_json";

    private static final String PREFS_FAVS = "sideline_v90_offseason_7v7_favs_v1";
    private static final String KEY_TOP8_PINS_JSON = "top8_favorites_json";

    private static final int GOLD = 0xFFFCC934;
    private static final int GOLD_DARK_FG = 0xFF0E151E;
    private static final int EMERALD = 0xFF50E39A;
    private static final int SKY = 0xFF38BDF8;

    private static final ExecutorService IO_POOL = Executors.newFixedThreadPool(2);
    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());
    private static final List<String> REDO_STACK = new ArrayList<>();

    public interface MeshCallbacks {
        void onPullRemoteGameState(GameState remoteState);

        void onMergeMprSnaps(JSONObject mprSnaps);
    }

    public interface TimelineRestoreCallback {
        void onRestoreTimelineState(GameState restoredState);
    }

    private Wave31V10MultiDeviceMeshSuite() {}

    private static int dp(Context ctx, float val) {
        return UiTheme.dp(ctx, val);
    }

    private static GradientDrawable roundedBg(
            int fill, int strokeColor, int strokePx, int radiusPx) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(fill);
        gd.setCornerRadius(radiusPx);
        if (strokePx > 0) {
            gd.setStroke(strokePx, strokeColor);
        }
        return gd;
    }

    private static TextView makePillBtn(
            Context ctx, String label, int bg, int fg, float sp, View.OnClickListener listener) {
        TextView tv = new TextView(ctx);
        tv.setText(label);
        tv.setTextColor(fg);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        tv.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        tv.setGravity(Gravity.CENTER);
        tv.setMinimumHeight(dp(ctx, 38));
        tv.setPadding(dp(ctx, 13), dp(ctx, 8), dp(ctx, 13), dp(ctx, 8));
        tv.setBackground(roundedBg(bg, 0x30FFFFFF, dp(ctx, 1), dp(ctx, 999)));
        if (listener != null) {
            tv.setOnClickListener(listener);
            UiTheme.attachSpringPress(tv);
        }
        return tv;
    }

    private static EditText makeInput(Context ctx, String hint, String initial, int inputType) {
        EditText et = new EditText(ctx);
        et.setHint(hint);
        et.setHintTextColor(0x77CBD5E1);
        et.setText(initial == null ? "" : initial);
        et.setTextColor(Color.WHITE);
        et.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        et.setInputType(inputType);
        et.setPadding(dp(ctx, 13), dp(ctx, 10), dp(ctx, 13), dp(ctx, 10));
        et.setBackground(roundedBg(0xFF0E1722, 0x38FFFFFF, dp(ctx, 1), dp(ctx, 16)));
        return et;
    }

    private static TextView makeLabel(Context ctx, String text, float sp, int color, boolean bold) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextColor(color);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        tv.setTypeface(
                Typeface.create(
                        bold ? "sans-serif-medium" : "sans-serif",
                        bold ? Typeface.BOLD : Typeface.NORMAL));
        return tv;
    }

    private static LinearLayout makeCard(Context ctx, int bg, int stroke) {
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(ctx, 15), dp(ctx, 13), dp(ctx, 15), dp(ctx, 13));
        card.setBackground(roundedBg(bg, stroke, dp(ctx, 1), dp(ctx, 22)));
        return card;
    }

    private static View spaceV(Context ctx, float dpVal) {
        View v = new View(ctx);
        v.setLayoutParams(new LinearLayout.LayoutParams(1, dp(ctx, dpVal)));
        return v;
    }

    private static View spaceH(Context ctx, float dpVal) {
        View v = new View(ctx);
        v.setLayoutParams(new LinearLayout.LayoutParams(dp(ctx, dpVal), 1));
        return v;
    }

    private static String ensurePeerId(SharedPreferences sp) {
        String id = sp.getString(KEY_PEER_ID, "");
        if (id == null || id.isEmpty()) {
            id = "px10xl_" + Integer.toHexString(new Random().nextInt(0x7fffffff));
            sp.edit().putString(KEY_PEER_ID, id).apply();
        }
        return id;
    }

    private static JSONObject httpJson(String method, String urlStr, JSONObject payload)
            throws Exception {
        URL url = new URL(urlStr);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod(method);
        conn.setConnectTimeout(5000);
        conn.setReadTimeout(5500);
        conn.setRequestProperty("Accept", "application/json");
        if ("POST".equals(method) && payload != null) {
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            byte[] bytes = payload.toString().getBytes(StandardCharsets.UTF_8);
            try (OutputStream os = conn.getOutputStream()) {
                os.write(bytes);
            }
        }
        int code = conn.getResponseCode();
        BufferedReader br =
                new BufferedReader(
                        new InputStreamReader(
                                code >= 200 && code < 300
                                        ? conn.getInputStream()
                                        : conn.getErrorStream(),
                                StandardCharsets.UTF_8));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = br.readLine()) != null) {
            sb.append(line);
        }
        br.close();
        conn.disconnect();
        JSONObject parsed = sb.length() > 0 ? new JSONObject(sb.toString()) : new JSONObject();
        parsed.put("_httpCode", code);
        return parsed;
    }

    public static boolean isAutoMeshActive(Context ctx) {
        SharedPreferences sp = ctx.getSharedPreferences(PREFS_V10, Context.MODE_PRIVATE);
        String pin = sp.getString(KEY_MESH_PIN, "");
        return sp.getBoolean(KEY_AUTO_SYNC, false) && pin != null && pin.matches("^[0-9]{6}$");
    }

    public static void pushPrimaryStateAsyncIfActive(
            final Context ctx,
            final GameState game,
            final boolean clockRunning,
            final MeshCallbacks cb) {
        final SharedPreferences sp = ctx.getSharedPreferences(PREFS_V10, Context.MODE_PRIVATE);
        final String pin = sp.getString(KEY_MESH_PIN, "");
        final String role = sp.getString(KEY_MESH_ROLE, "Primary Scorekeeper");
        if (!sp.getBoolean(KEY_AUTO_SYNC, false)
                || pin == null
                || !pin.matches("^[0-9]{6}$")
                || !"Primary Scorekeeper".equals(role)
                || game == null) {
            return;
        }
        final String peerId = ensurePeerId(sp);
        final String gameJson = game.toJsonString();
        IO_POOL.execute(
                new Runnable() {
                    @Override
                    public void run() {
                        try {
                            JSONObject body = new JSONObject();
                            body.put("pin", pin);
                            body.put("peerId", peerId);
                            body.put("role", role);
                            body.put("platform", "Pixel 10 Pro XL");
                            body.put("action", "sync_primary");
                            body.put("clockRunning", clockRunning);
                            body.put("gameState", new JSONObject(gameJson));
                            final JSONObject resp =
                                    httpJson(
                                            "POST",
                                            SidelineSafetyAndCastManager.CLOUD_BASE_URL
                                                    + "/api/v10-mesh",
                                            body);
                            if (resp.optBoolean("ok")) {
                                String tk = resp.optString("tickerId", "");
                                if (!tk.isEmpty()) {
                                    sp.edit().putString(KEY_TICKER_ID, tk).apply();
                                }
                                final JSONObject mpr = resp.optJSONObject("mprSnaps");
                                if (mpr != null && cb != null) {
                                    MAIN_HANDLER.post(
                                            new Runnable() {
                                                @Override
                                                public void run() {
                                                    cb.onMergeMprSnaps(mpr);
                                                }
                                            });
                                }
                            }
                        } catch (Exception ignored) {
                        }
                    }
                });
    }

    // =========================================================================
    // 1 & 2. V10 MULTI-DEVICE SIDELINE MESH + READ-ONLY FAMILY TICKER LINK
    // =========================================================================
    public static void showV10MultiDeviceMeshSheet(
            final Activity activity,
            final UiTheme theme,
            final GameState game,
            final SidelineDatabaseHelper dbHelper,
            final boolean isClockRunning,
            final MeshCallbacks cb) {
        final SharedPreferences sp =
                activity.getSharedPreferences(PREFS_V10, Context.MODE_PRIVATE);
        final String peerId = ensurePeerId(sp);

        final LinearLayout body = new LinearLayout(activity);
        body.setOrientation(LinearLayout.VERTICAL);
        final Dialog dlg =
                ProStudioUi.createPixel10Android18Sheet(
                        activity,
                        theme,
                        "6. BROADCAST MEDIA, CARDS & WATCH 4",
                        "V10 Multi-Device Sideline Mesh",
                        body);

        final String[] roles = {"Primary Scorekeeper", "Stat Spotter", "MPR Sub Tracker"};
        final String[] statusMsg = {"Ready — enter or generate a 6-digit Coach Mesh PIN."};
        final JSONObject[] lastRoom = {null};
        final Runnable[] rebuild = new Runnable[1];

        final Runnable syncFromCloud =
                new Runnable() {
                    @Override
                    public void run() {
                        final String pin = sp.getString(KEY_MESH_PIN, "");
                        final String role = sp.getString(KEY_MESH_ROLE, "Primary Scorekeeper");
                        if (pin == null || !pin.matches("^[0-9]{6}$")) {
                            statusMsg[0] = "Enter or tap New PIN for a 6-digit Coach PIN.";
                            rebuild[0].run();
                            return;
                        }
                        statusMsg[0] = "Syncing V10 Mesh PIN " + pin + "...";
                        rebuild[0].run();
                        final String snapJson = game.toJsonString();
                        IO_POOL.execute(
                                new Runnable() {
                                    @Override
                                    public void run() {
                                        try {
                                            if ("Primary Scorekeeper".equals(role)) {
                                                JSONObject postBody = new JSONObject();
                                                postBody.put("pin", pin);
                                                postBody.put("peerId", peerId);
                                                postBody.put("role", role);
                                                postBody.put("platform", "Pixel 10 Pro XL");
                                                postBody.put("action", "sync_primary");
                                                postBody.put("clockRunning", isClockRunning);
                                                postBody.put(
                                                        "gameState", new JSONObject(snapJson));
                                                httpJson(
                                                        "POST",
                                                        SidelineSafetyAndCastManager.CLOUD_BASE_URL
                                                                + "/api/v10-mesh",
                                                        postBody);
                                            }
                                            final JSONObject getResp =
                                                    httpJson(
                                                            "GET",
                                                            SidelineSafetyAndCastManager
                                                                            .CLOUD_BASE_URL
                                                                    + "/api/v10-mesh?pin="
                                                                    + pin
                                                                    + "&peerId="
                                                                    + peerId
                                                                    + "&role="
                                                                    + java.net.URLEncoder.encode(
                                                                            role, "UTF-8")
                                                                    + "&platform=Pixel10ProXL",
                                                            null);
                                            MAIN_HANDLER.post(
                                                    new Runnable() {
                                                        @Override
                                                        public void run() {
                                                            if (getResp.optBoolean("ok")) {
                                                                lastRoom[0] = getResp;
                                                                String tk =
                                                                        getResp.optString(
                                                                                "tickerId", "");
                                                                if (!tk.isEmpty()) {
                                                                    sp.edit()
                                                                            .putString(
                                                                                    KEY_TICKER_ID,
                                                                                    tk)
                                                                            .apply();
                                                                }
                                                                JSONArray peers =
                                                                        getResp.optJSONArray(
                                                                                "peers");
                                                                int pCount =
                                                                        peers != null
                                                                                ? peers.length()
                                                                                : 0;
                                                                statusMsg[0] =
                                                                        "Synced seq #"
                                                                                + getResp.optInt(
                                                                                        "seq", 1)
                                                                                + " • "
                                                                                + pCount
                                                                                + " device(s)";
                                                                if (!"Primary Scorekeeper"
                                                                        .equals(role)) {
                                                                    JSONObject gs =
                                                                            getResp.optJSONObject(
                                                                                    "gameState");
                                                                    if (gs != null && cb != null) {
                                                                        GameState parsed =
                                                                                GameState
                                                                                        .fromJsonString(
                                                                                                gs
                                                                                                        .toString());
                                                                        if (parsed != null) {
                                                                            cb
                                                                                    .onPullRemoteGameState(
                                                                                            parsed);
                                                                        }
                                                                    }
                                                                } else {
                                                                    JSONObject mpr =
                                                                            getResp.optJSONObject(
                                                                                    "mprSnaps");
                                                                    if (mpr != null && cb != null) {
                                                                        cb.onMergeMprSnaps(mpr);
                                                                    }
                                                                }
                                                            } else {
                                                                statusMsg[0] =
                                                                        getResp.optString(
                                                                                "error",
                                                                                "Room not initialized yet — connect Primary Scorekeeper first.");
                                                            }
                                                            rebuild[0].run();
                                                        }
                                                    });
                                        } catch (Exception e) {
                                            MAIN_HANDLER.post(
                                                    new Runnable() {
                                                        @Override
                                                        public void run() {
                                                            statusMsg[0] =
                                                                    "Offline — mesh ready locally.";
                                                            rebuild[0].run();
                                                        }
                                                    });
                                        }
                                    }
                                });
                    }
                };

        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        final String curPin = sp.getString(KEY_MESH_PIN, "");
                        final String curTicker = sp.getString(KEY_TICKER_ID, "");
                        final String curRole = sp.getString(KEY_MESH_ROLE, "Primary Scorekeeper");
                        final boolean autoSync = sp.getBoolean(KEY_AUTO_SYNC, false);

                        LinearLayout pinCard = makeCard(activity, 0xFF101926, 0x33FFFFFF);
                        pinCard.addView(
                                makeLabel(
                                        activity,
                                        "6-DIGIT COACH MESH PIN",
                                        10.5f,
                                        GOLD,
                                        true));
                        pinCard.addView(spaceV(activity, 3));
                        pinCard.addView(
                                makeLabel(activity, statusMsg[0], 11.8f, EMERALD, true));
                        pinCard.addView(spaceV(activity, 8));

                        LinearLayout pinRow = new LinearLayout(activity);
                        pinRow.setOrientation(LinearLayout.HORIZONTAL);
                        pinRow.setGravity(Gravity.CENTER_VERTICAL);
                        final EditText etPin =
                                makeInput(
                                        activity,
                                        "6-Digit PIN",
                                        curPin,
                                        InputType.TYPE_CLASS_NUMBER);
                        pinRow.addView(
                                etPin,
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        pinRow.addView(spaceH(activity, 6));
                        pinRow.addView(
                                makePillBtn(
                                        activity,
                                        "New PIN",
                                        0xFF1B2838,
                                        Color.WHITE,
                                        11.5f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                String gen =
                                                        String.valueOf(
                                                                100000
                                                                        + new Random()
                                                                                .nextInt(900000));
                                                sp.edit()
                                                        .putString(KEY_MESH_PIN, gen)
                                                        .putString(KEY_TICKER_ID, "")
                                                        .apply();
                                                syncFromCloud.run();
                                            }
                                        }));
                        pinRow.addView(spaceH(activity, 6));
                        pinRow.addView(
                                makePillBtn(
                                        activity,
                                        "Sync",
                                        GOLD,
                                        GOLD_DARK_FG,
                                        11.8f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                String clean =
                                                        etPin.getText()
                                                                .toString()
                                                                .replaceAll("[^0-9]", "");
                                                if (clean.length() > 6) {
                                                    clean = clean.substring(0, 6);
                                                }
                                                sp.edit().putString(KEY_MESH_PIN, clean).apply();
                                                syncFromCloud.run();
                                            }
                                        }));
                        pinCard.addView(pinRow);
                        pinCard.addView(spaceV(activity, 8));

                        HorizontalScrollView roleHsv = new HorizontalScrollView(activity);
                        roleHsv.setHorizontalScrollBarEnabled(false);
                        LinearLayout roleRow = new LinearLayout(activity);
                        roleRow.setOrientation(LinearLayout.HORIZONTAL);
                        for (int i = 0; i < roles.length; i++) {
                            final String rName = roles[i];
                            boolean sel = rName.equals(curRole);
                            roleRow.addView(
                                    makePillBtn(
                                            activity,
                                            rName,
                                            sel ? GOLD : 0xFF172332,
                                            sel ? GOLD_DARK_FG : Color.WHITE,
                                            11f,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    sp.edit()
                                                            .putString(KEY_MESH_ROLE, rName)
                                                            .apply();
                                                    rebuild[0].run();
                                                }
                                            }));
                            roleRow.addView(spaceH(activity, 6));
                        }
                        roleRow.addView(
                                makePillBtn(
                                        activity,
                                        "Auto-Mesh: " + (autoSync ? "ON" : "OFF"),
                                        autoSync ? 0xFF14432B : 0xFF172332,
                                        autoSync ? EMERALD : Color.WHITE,
                                        11f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                sp.edit()
                                                        .putBoolean(KEY_AUTO_SYNC, !autoSync)
                                                        .apply();
                                                rebuild[0].run();
                                            }
                                        }));
                        roleHsv.addView(roleRow);
                        pinCard.addView(roleHsv);
                        body.addView(pinCard);
                        body.addView(spaceV(activity, 10));

                        // Pillar 2: Read-Only Family Play-by-Play Web Ticker Card
                        LinearLayout tkCard = makeCard(activity, 0xFF0D1B26, 0x4438BDF8);
                        tkCard.addView(
                                makeLabel(
                                        activity,
                                        "READ-ONLY FAMILY PLAY-BY-PLAY TICKER LINK",
                                        10.5f,
                                        SKY,
                                        true));
                        tkCard.addView(spaceV(activity, 3));
                        if (curTicker != null && !curTicker.isEmpty()) {
                            final String tickerUrl =
                                    SidelineSafetyAndCastManager.CLOUD_BASE_URL
                                            + "/?v10ticker="
                                            + curTicker;
                            tkCard.addView(
                                    makeLabel(activity, tickerUrl, 11.8f, Color.WHITE, true));
                            tkCard.addView(spaceV(activity, 7));
                            LinearLayout tkBtns = new LinearLayout(activity);
                            tkBtns.setOrientation(LinearLayout.HORIZONTAL);
                            tkBtns.addView(
                                    makePillBtn(
                                            activity,
                                            "Copy Family Link",
                                            0xFF16324A,
                                            SKY,
                                            11.2f,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    ClipboardManager cm =
                                                            (ClipboardManager)
                                                                    activity.getSystemService(
                                                                            Context
                                                                                    .CLIPBOARD_SERVICE);
                                                    if (cm != null) {
                                                        cm.setPrimaryClip(
                                                                ClipData.newPlainText(
                                                                        "Family Live Ticker",
                                                                        tickerUrl));
                                                    }
                                                    Toast.makeText(
                                                                    activity,
                                                                    "Copied Read-Only Family Ticker URL!",
                                                                    Toast.LENGTH_SHORT)
                                                            .show();
                                                }
                                            }));
                            tkBtns.addView(spaceH(activity, 6));
                            tkBtns.addView(
                                    makePillBtn(
                                            activity,
                                            "Share to Parents",
                                            GOLD,
                                            GOLD_DARK_FG,
                                            11.2f,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    Intent send = new Intent(Intent.ACTION_SEND);
                                                    send.setType("text/plain");
                                                    send.putExtra(
                                                            Intent.EXTRA_TEXT,
                                                            "Watch "
                                                                    + game.awayName
                                                                    + " @ "
                                                                    + game.homeName
                                                                    + " live play-by-play (read-only): "
                                                                    + tickerUrl);
                                                    activity.startActivity(
                                                            Intent.createChooser(
                                                                    send,
                                                                    "Share Family Live Ticker"));
                                                }
                                            }));
                            tkCard.addView(tkBtns);
                        } else {
                            tkCard.addView(
                                    makeLabel(
                                            activity,
                                            "Tap New PIN + Sync above to mint a read-only spectator URL for grandparents & parents (zero write PIN exposed).",
                                            11.5f,
                                            0xFFB0BDCA,
                                            false));
                        }
                        body.addView(tkCard);
                        body.addView(spaceV(activity, 10));

                        // Role-specific console
                        if ("Stat Spotter".equals(curRole)) {
                            LinearLayout spCard = makeCard(activity, 0xFF131D2B, 0x44FCC934);
                            spCard.addView(
                                    makeLabel(
                                            activity,
                                            "STAT SPOTTER RAPID PAD (BEAMS TO SCOREKEEPER)",
                                            10.5f,
                                            GOLD,
                                            true));
                            spCard.addView(spaceV(activity, 6));
                            final EditText etJersey =
                                    makeInput(
                                            activity,
                                            "#Jersey (e.g. #12)",
                                            "",
                                            InputType.TYPE_CLASS_TEXT);
                            final EditText etYds =
                                    makeInput(
                                            activity,
                                            "Yds",
                                            "0",
                                            InputType.TYPE_CLASS_NUMBER
                                                    | InputType.TYPE_NUMBER_FLAG_SIGNED);
                            LinearLayout inpRow = new LinearLayout(activity);
                            inpRow.setOrientation(LinearLayout.HORIZONTAL);
                            inpRow.addView(
                                    etJersey,
                                    new LinearLayout.LayoutParams(
                                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                            inpRow.addView(spaceH(activity, 6));
                            inpRow.addView(
                                    etYds,
                                    new LinearLayout.LayoutParams(
                                            dp(activity, 78),
                                            ViewGroup.LayoutParams.WRAP_CONTENT));
                            spCard.addView(inpRow);
                            spCard.addView(spaceV(activity, 7));

                            String[][] stats = {
                                {"rush", "+Rush"},
                                {"rec", "+Catch"},
                                {"tackle", "+Tkl"},
                                {"sack", "+Sack"},
                                {"int", "+INT"}
                            };
                            HorizontalScrollView stHsv = new HorizontalScrollView(activity);
                            LinearLayout stBtns = new LinearLayout(activity);
                            stBtns.setOrientation(LinearLayout.HORIZONTAL);
                            for (int i = 0; i < stats.length; i++) {
                                final String sKey = stats[i][0];
                                stBtns.addView(
                                        makePillBtn(
                                                activity,
                                                stats[i][1],
                                                0xFF1A293C,
                                                Color.WHITE,
                                                11.2f,
                                                new View.OnClickListener() {
                                                    @Override
                                                    public void onClick(View v) {
                                                        final String j =
                                                                etJersey.getText()
                                                                        .toString()
                                                                        .trim();
                                                        int y = 0;
                                                        try {
                                                            y =
                                                                    Integer.parseInt(
                                                                            etYds.getText()
                                                                                    .toString()
                                                                                    .trim());
                                                        } catch (Exception ignored) {
                                                        }
                                                        final int fy = y;
                                                        IO_POOL.execute(
                                                                new Runnable() {
                                                                    @Override
                                                                    public void run() {
                                                                        try {
                                                                            JSONObject p =
                                                                                    new JSONObject();
                                                                            p.put("pin", curPin);
                                                                            p.put("peerId", peerId);
                                                                            p.put("role", curRole);
                                                                            p.put(
                                                                                    "platform",
                                                                                    "Pixel 10 Pro XL");
                                                                            p.put(
                                                                                    "action",
                                                                                    "push_spotter_stat");
                                                                            p.put(
                                                                                    "side",
                                                                                    game
                                                                                            .possession);
                                                                            p.put(
                                                                                    "jersey",
                                                                                    j.isEmpty()
                                                                                            ? "#0"
                                                                                            : j);
                                                                            p.put(
                                                                                    "statType",
                                                                                    sKey);
                                                                            p.put("yards", fy);
                                                                            httpJson(
                                                                                    "POST",
                                                                                    SidelineSafetyAndCastManager
                                                                                                    .CLOUD_BASE_URL
                                                                                            + "/api/v10-mesh",
                                                                                    p);
                                                                            MAIN_HANDLER.post(
                                                                                    syncFromCloud);
                                                                        } catch (Exception ignored) {
                                                                        }
                                                                    }
                                                                });
                                                    }
                                                }));
                                stBtns.addView(spaceH(activity, 5));
                            }
                            stHsv.addView(stBtns);
                            spCard.addView(stHsv);
                            body.addView(spCard);
                            body.addView(spaceV(activity, 10));
                        } else if ("MPR Sub Tracker".equals(curRole)) {
                            LinearLayout mprCard = makeCard(activity, 0xFF0E2019, 0x4450E39A);
                            mprCard.addView(
                                    makeLabel(
                                            activity,
                                            "MPR SUB TRACKER (+1 SNAP BEAMS TO MESH)",
                                            10.5f,
                                            EMERALD,
                                            true));
                            mprCard.addView(spaceV(activity, 6));
                            List<GameState.RosterPlayer> players =
                                    dbHelper != null
                                            ? dbHelper.listFamilyPlayers()
                                            : new ArrayList<GameState.RosterPlayer>();
                            if (players.isEmpty()) {
                                mprCard.addView(
                                        makeLabel(
                                                activity,
                                                "Add youth athletes in the Players tab to tap +1 MPR Snap here.",
                                                11.5f,
                                                0xFFB0BDCA,
                                                false));
                            } else {
                                HorizontalScrollView pHsv = new HorizontalScrollView(activity);
                                LinearLayout pRow = new LinearLayout(activity);
                                pRow.setOrientation(LinearLayout.HORIZONTAL);
                                for (int i = 0; i < Math.min(20, players.size()); i++) {
                                    final String tag = players.get(i).displayTag();
                                    int curSnaps =
                                            game.playerSnaps.containsKey(tag)
                                                    ? game.playerSnaps.get(tag)
                                                    : 0;
                                    pRow.addView(
                                            makePillBtn(
                                                    activity,
                                                    tag + " (" + curSnaps + ")",
                                                    curSnaps >= 6 ? 0xFF15462E : 0xFF182635,
                                                    curSnaps >= 6 ? EMERALD : Color.WHITE,
                                                    11f,
                                                    new View.OnClickListener() {
                                                        @Override
                                                        public void onClick(View v) {
                                                            int next =
                                                                    (game.playerSnaps.containsKey(
                                                                                            tag)
                                                                                    ? game
                                                                                            .playerSnaps
                                                                                            .get(
                                                                                                    tag)
                                                                                    : 0)
                                                                            + 1;
                                                            game.playerSnaps.put(tag, next);
                                                            IO_POOL.execute(
                                                                    new Runnable() {
                                                                        @Override
                                                                        public void run() {
                                                                            try {
                                                                                JSONObject p =
                                                                                        new JSONObject();
                                                                                p.put(
                                                                                        "pin",
                                                                                        curPin);
                                                                                p.put(
                                                                                        "peerId",
                                                                                        peerId);
                                                                                p.put(
                                                                                        "role",
                                                                                        curRole);
                                                                                p.put(
                                                                                        "platform",
                                                                                        "Pixel 10 Pro XL");
                                                                                p.put(
                                                                                        "action",
                                                                                        "push_mpr_snap");
                                                                                p.put(
                                                                                        "playerTag",
                                                                                        tag);
                                                                                p.put("delta", 1);
                                                                                httpJson(
                                                                                        "POST",
                                                                                        SidelineSafetyAndCastManager
                                                                                                        .CLOUD_BASE_URL
                                                                                                + "/api/v10-mesh",
                                                                                        p);
                                                                            } catch (
                                                                                    Exception
                                                                                            ignored) {
                                                                            }
                                                                        }
                                                                    });
                                                            rebuild[0].run();
                                                        }
                                                    }));
                                    pRow.addView(spaceH(activity, 5));
                                }
                                pHsv.addView(pRow);
                                mprCard.addView(pHsv);
                            }
                            body.addView(mprCard);
                            body.addView(spaceV(activity, 10));
                        }

                        // Connected Devices card (starts cleanly at 0)
                        LinearLayout peerCard = makeCard(activity, 0xFF0E1621, 0x28FFFFFF);
                        JSONArray peers =
                                lastRoom[0] != null ? lastRoom[0].optJSONArray("peers") : null;
                        int peerCount = peers != null ? peers.length() : 0;
                        peerCard.addView(
                                makeLabel(
                                        activity,
                                        "CONNECTED MESH DEVICES (" + peerCount + ")",
                                        10.5f,
                                        GOLD,
                                        true));
                        peerCard.addView(spaceV(activity, 4));
                        if (peerCount == 0) {
                            peerCard.addView(
                                    makeLabel(
                                            activity,
                                            "0 devices connected yet.",
                                            11.8f,
                                            0xFF94A3B8,
                                            false));
                        } else {
                            for (int i = 0; i < peerCount; i++) {
                                JSONObject po = peers.optJSONObject(i);
                                if (po == null) continue;
                                peerCard.addView(
                                        makeLabel(
                                                activity,
                                                "• "
                                                        + po.optString("role", "Coach")
                                                        + "  —  "
                                                        + po.optString("platform", "Device"),
                                                12f,
                                                Color.WHITE,
                                                false));
                            }
                        }
                        body.addView(peerCard);
                    }
                };

        rebuild[0].run();
        dlg.show();
    }

    // =========================================================================
    // 3. UNIFIED CROSS-DEVICE PROFILE & TOP-8 FAVORITES SYNC
    // =========================================================================
    public static void showV10ProfileAndFavoritesSyncSheet(
            final Activity activity,
            final UiTheme theme,
            final GameState game,
            final Runnable onProfileApplied) {
        final SharedPreferences sp =
                activity.getSharedPreferences(PREFS_V10, Context.MODE_PRIVATE);
        final SharedPreferences favSp =
                activity.getSharedPreferences(PREFS_FAVS, Context.MODE_PRIVATE);
        final String peerId = ensurePeerId(sp);

        final LinearLayout body = new LinearLayout(activity);
        body.setOrientation(LinearLayout.VERTICAL);
        final Dialog dlg =
                ProStudioUi.createPixel10Android18Sheet(
                        activity,
                        theme,
                        "5. TEAM OPERATIONS, PARENTS & EQUIPMENT",
                        "V10 Cross-Device Profile & Top-8 Sync",
                        body);

        final String[] status = {
            "Push or pull ★ Top-8 Pinned Tools & team colors across Phone, Tablet & Web."
        };
        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        String curPin = sp.getString(KEY_MESH_PIN, "");
                        LinearLayout card = makeCard(activity, 0xFF101926, 0x33FFFFFF);
                        card.addView(makeLabel(activity, status[0], 12f, EMERALD, true));
                        card.addView(spaceV(activity, 8));

                        final EditText etPin =
                                makeInput(
                                        activity,
                                        "6-Digit PIN",
                                        curPin,
                                        InputType.TYPE_CLASS_NUMBER);
                        card.addView(etPin);
                        card.addView(spaceV(activity, 8));

                        LinearLayout row = new LinearLayout(activity);
                        row.setOrientation(LinearLayout.HORIZONTAL);
                        row.addView(
                                makePillBtn(
                                        activity,
                                        "Push Profile to PIN",
                                        GOLD,
                                        GOLD_DARK_FG,
                                        11.5f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                final String pin =
                                                        etPin.getText()
                                                                .toString()
                                                                .replaceAll("[^0-9]", "");
                                                if (!pin.matches("^[0-9]{6}$")) {
                                                    status[0] = "Enter a valid 6-digit PIN first.";
                                                    rebuild[0].run();
                                                    return;
                                                }
                                                sp.edit().putString(KEY_MESH_PIN, pin).apply();
                                                final String rawFavs =
                                                        favSp.getString(KEY_TOP8_PINS_JSON, "[]");
                                                IO_POOL.execute(
                                                        new Runnable() {
                                                            @Override
                                                            public void run() {
                                                                try {
                                                                    JSONObject prof =
                                                                            new JSONObject();
                                                                    prof.put(
                                                                            "top8Pins",
                                                                            new JSONArray(rawFavs));
                                                                    prof.put(
                                                                            "levelId",
                                                                            game.levelId);
                                                                    prof.put(
                                                                            "awayName",
                                                                            game.awayName);
                                                                    prof.put(
                                                                            "homeName",
                                                                            game.homeName);
                                                                    prof.put(
                                                                            "awayColor",
                                                                            game.awayColorHex);
                                                                    prof.put(
                                                                            "homeColor",
                                                                            game.homeColorHex);
                                                                    JSONObject req =
                                                                            new JSONObject();
                                                                    req.put("pin", pin);
                                                                    req.put("peerId", peerId);
                                                                    req.put(
                                                                            "platform",
                                                                            "Pixel 10 Pro XL");
                                                                    req.put(
                                                                            "action",
                                                                            "sync_profile");
                                                                    req.put("profile", prof);
                                                                    final JSONObject resp =
                                                                            httpJson(
                                                                                    "POST",
                                                                                    SidelineSafetyAndCastManager
                                                                                                    .CLOUD_BASE_URL
                                                                                            + "/api/v10-mesh",
                                                                                    req);
                                                                    MAIN_HANDLER.post(
                                                                            new Runnable() {
                                                                                @Override
                                                                                public void run() {
                                                                                    status[0] =
                                                                                            resp.optBoolean(
                                                                                                            "ok")
                                                                                                    ? "Pushed Pixel 10 Pro XL profile & Top-8 pins to PIN "
                                                                                                            + pin
                                                                                                            + "!"
                                                                                                    : resp.optString(
                                                                                                            "error",
                                                                                                            "Push failed.");
                                                                                    rebuild[0]
                                                                                            .run();
                                                                                }
                                                                            });
                                                                } catch (Exception e) {
                                                                    MAIN_HANDLER.post(
                                                                            new Runnable() {
                                                                                @Override
                                                                                public void run() {
                                                                                    status[0] =
                                                                                            "Offline — could not push profile.";
                                                                                    rebuild[0]
                                                                                            .run();
                                                                                }
                                                                            });
                                                                }
                                                            }
                                                        });
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        row.addView(spaceH(activity, 6));
                        row.addView(
                                makePillBtn(
                                        activity,
                                        "Pull from PIN",
                                        0xFF1A293B,
                                        Color.WHITE,
                                        11.5f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                final String pin =
                                                        etPin.getText()
                                                                .toString()
                                                                .replaceAll("[^0-9]", "");
                                                if (!pin.matches("^[0-9]{6}$")) {
                                                    status[0] = "Enter a valid 6-digit PIN first.";
                                                    rebuild[0].run();
                                                    return;
                                                }
                                                IO_POOL.execute(
                                                        new Runnable() {
                                                            @Override
                                                            public void run() {
                                                                try {
                                                                    final JSONObject resp =
                                                                            httpJson(
                                                                                    "GET",
                                                                                    SidelineSafetyAndCastManager
                                                                                                    .CLOUD_BASE_URL
                                                                                            + "/api/v10-mesh?pin="
                                                                                            + pin,
                                                                                    null);
                                                                    MAIN_HANDLER.post(
                                                                            new Runnable() {
                                                                                @Override
                                                                                public void run() {
                                                                                    JSONObject p =
                                                                                            resp
                                                                                                    .optJSONObject(
                                                                                                            "syncedProfile");
                                                                                    if (p == null) {
                                                                                        status[0] =
                                                                                                "No synced profile on PIN "
                                                                                                        + pin
                                                                                                        + " yet.";
                                                                                    } else {
                                                                                        JSONArray
                                                                                                pins =
                                                                                                        p
                                                                                                                .optJSONArray(
                                                                                                                        "top8Pins");
                                                                                        if (pins
                                                                                                        != null
                                                                                                && pins.length()
                                                                                                        > 0) {
                                                                                            favSp.edit()
                                                                                                    .putString(
                                                                                                            KEY_TOP8_PINS_JSON,
                                                                                                            pins
                                                                                                                    .toString())
                                                                                                    .apply();
                                                                                        }
                                                                                        String an =
                                                                                                p
                                                                                                        .optString(
                                                                                                                "awayName",
                                                                                                                "");
                                                                                        String hn =
                                                                                                p
                                                                                                        .optString(
                                                                                                                "homeName",
                                                                                                                "");
                                                                                        if (!an
                                                                                                .isEmpty())
                                                                                            game
                                                                                                    .awayName =
                                                                                                    an;
                                                                                        if (!hn
                                                                                                .isEmpty())
                                                                                            game
                                                                                                    .homeName =
                                                                                                    hn;
                                                                                        String ac =
                                                                                                p
                                                                                                        .optString(
                                                                                                                "awayColor",
                                                                                                                "");
                                                                                        String hc =
                                                                                                p
                                                                                                        .optString(
                                                                                                                "homeColor",
                                                                                                                "");
                                                                                        if (!ac
                                                                                                .isEmpty())
                                                                                            game
                                                                                                    .awayColorHex =
                                                                                                    ac;
                                                                                        if (!hc
                                                                                                .isEmpty())
                                                                                            game
                                                                                                    .homeColorHex =
                                                                                                    hc;
                                                                                        if (onProfileApplied
                                                                                                != null) {
                                                                                            onProfileApplied
                                                                                                    .run();
                                                                                        }
                                                                                        status[0] =
                                                                                                "Pulled profile & Top-8 tools from PIN "
                                                                                                        + pin
                                                                                                        + "!";
                                                                                    }
                                                                                    rebuild[0]
                                                                                            .run();
                                                                                }
                                                                            });
                                                                } catch (Exception e) {
                                                                    MAIN_HANDLER.post(
                                                                            new Runnable() {
                                                                                @Override
                                                                                public void run() {
                                                                                    status[0] =
                                                                                            "Offline — could not pull profile.";
                                                                                    rebuild[0]
                                                                                            .run();
                                                                                }
                                                                            });
                                                                }
                                                            }
                                                        });
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        card.addView(row);
                        body.addView(card);
                    }
                };
        rebuild[0].run();
        dlg.show();
    }

    // =========================================================================
    // 5. FULL-GAME VISUAL PLAY TIMELINE SCRUBBER (NON-DESTRUCTIVE UNDO / REDO)
    // =========================================================================
    public static void recordTimelineCheckpoint(Context ctx, GameState game, String explicitLabel) {
        if (ctx == null || game == null) return;
        try {
            SharedPreferences sp = ctx.getSharedPreferences(PREFS_V10, Context.MODE_PRIVATE);
            JSONArray arr = new JSONArray(sp.getString(KEY_TIMELINE_JSON, "[]"));
            String label = explicitLabel;
            if (label == null || label.trim().isEmpty()) {
                if (!game.plays.isEmpty() && game.plays.get(0) != null) {
                    label = game.plays.get(0).label;
                } else {
                    label =
                            "Q"
                                    + game.period
                                    + " "
                                    + GameState.formatClock(game.clockSeconds)
                                    + " • "
                                    + game.awayScore
                                    + "-"
                                    + game.homeScore;
                }
            }
            JSONObject cp = new JSONObject();
            cp.put("ts", System.currentTimeMillis());
            cp.put("label", label);
            cp.put("score", game.awayScore + " – " + game.homeScore);
            cp.put(
                    "clock",
                    "Q" + game.period + " " + GameState.formatClock(game.clockSeconds));
            cp.put("downDist", game.formatDownAndDistance());
            cp.put("stateJson", game.toJsonString());
            arr.put(cp);

            JSONArray trimmed = new JSONArray();
            int start = Math.max(0, arr.length() - 65);
            for (int i = start; i < arr.length(); i++) {
                trimmed.put(arr.get(i));
            }
            sp.edit().putString(KEY_TIMELINE_JSON, trimmed.toString()).apply();
        } catch (Exception ignored) {
        }
    }

    public static void showV10TimelineScrubberSheet(
            final Activity activity,
            final UiTheme theme,
            final GameState game,
            final TimelineRestoreCallback cb) {
        final SharedPreferences sp =
                activity.getSharedPreferences(PREFS_V10, Context.MODE_PRIVATE);
        final LinearLayout body = new LinearLayout(activity);
        body.setOrientation(LinearLayout.VERTICAL);
        final Dialog dlg =
                ProStudioUi.createPixel10Android18Sheet(
                        activity,
                        theme,
                        "1. GAME CONTROL, CLOCKS & OFFICIATING",
                        "V10 Full-Game Play Timeline Scrubber",
                        body);

        final JSONArray[] arrRef = {new JSONArray()};
        try {
            arrRef[0] = new JSONArray(sp.getString(KEY_TIMELINE_JSON, "[]"));
        } catch (Exception ignored) {
        }
        if (arrRef[0].length() == 0) {
            recordTimelineCheckpoint(activity, game, "Current Live State");
            try {
                arrRef[0] = new JSONArray(sp.getString(KEY_TIMELINE_JSON, "[]"));
            } catch (Exception ignored) {
            }
        }
        final int[] scrubIdx = {Math.max(0, arrRef[0].length() - 1)};
        final Runnable[] rebuild = new Runnable[1];

        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        final JSONArray list = arrRef[0];
                        final int total = Math.max(1, list.length());
                        scrubIdx[0] = Math.max(0, Math.min(total - 1, scrubIdx[0]));
                        final JSONObject cur = list.optJSONObject(scrubIdx[0]);

                        LinearLayout card = makeCard(activity, 0xFF101926, 0x44FCC934);
                        card.addView(
                                makeLabel(
                                        activity,
                                        "CHECKPOINT #"
                                                + (scrubIdx[0] + 1)
                                                + " OF "
                                                + total
                                                + "  •  "
                                                + (cur != null
                                                        ? cur.optString("clock", "")
                                                        : ""),
                                        10.8f,
                                        GOLD,
                                        true));
                        card.addView(spaceV(activity, 6));

                        SeekBar sb = new SeekBar(activity);
                        sb.setMax(Math.max(0, total - 1));
                        sb.setProgress(scrubIdx[0]);
                        sb.setOnSeekBarChangeListener(
                                new SeekBar.OnSeekBarChangeListener() {
                                    @Override
                                    public void onProgressChanged(
                                            SeekBar seekBar, int progress, boolean fromUser) {
                                        if (fromUser) {
                                            scrubIdx[0] = progress;
                                            rebuild[0].run();
                                        }
                                    }

                                    @Override
                                    public void onStartTrackingTouch(SeekBar seekBar) {}

                                    @Override
                                    public void onStopTrackingTouch(SeekBar seekBar) {}
                                });
                        card.addView(sb);
                        card.addView(spaceV(activity, 6));

                        if (cur != null) {
                            card.addView(
                                    makeLabel(
                                            activity,
                                            game.awayName
                                                    + "  "
                                                    + cur.optString("score", "0 – 0")
                                                    + "  "
                                                    + game.homeName,
                                            16.5f,
                                            Color.WHITE,
                                            true));
                            card.addView(
                                    makeLabel(
                                            activity,
                                            cur.optString("downDist", "")
                                                    + "  •  "
                                                    + cur.optString("label", "Checkpoint"),
                                            12f,
                                            0xFFCBD5E1,
                                            false));
                        }
                        card.addView(spaceV(activity, 9));

                        LinearLayout btns = new LinearLayout(activity);
                        btns.setOrientation(LinearLayout.HORIZONTAL);
                        btns.addView(
                                makePillBtn(
                                        activity,
                                        "+ Bookmark",
                                        0xFF1A2838,
                                        Color.WHITE,
                                        11.2f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                recordTimelineCheckpoint(
                                                        activity, game, "Manual Bookmark");
                                                try {
                                                    arrRef[0] =
                                                            new JSONArray(
                                                                    sp.getString(
                                                                            KEY_TIMELINE_JSON,
                                                                            "[]"));
                                                } catch (Exception ignored) {
                                                }
                                                scrubIdx[0] = Math.max(0, arrRef[0].length() - 1);
                                                rebuild[0].run();
                                            }
                                        }));
                        btns.addView(spaceH(activity, 6));
                        btns.addView(
                                makePillBtn(
                                        activity,
                                        "Revert Scoreboard Here",
                                        GOLD,
                                        GOLD_DARK_FG,
                                        11.4f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                if (cur == null || cb == null) return;
                                                GameState restored =
                                                        GameState.fromJsonString(
                                                                cur.optString("stateJson", ""));
                                                if (restored != null) {
                                                    REDO_STACK.add(game.toJsonString());
                                                    cb.onRestoreTimelineState(restored);
                                                    Toast.makeText(
                                                                    activity,
                                                                    "Reverted to Checkpoint #"
                                                                            + (scrubIdx[0] + 1)
                                                                            + " (Redo available)",
                                                                    Toast.LENGTH_SHORT)
                                                            .show();
                                                }
                                            }
                                        }));
                        if (!REDO_STACK.isEmpty()) {
                            btns.addView(spaceH(activity, 6));
                            btns.addView(
                                    makePillBtn(
                                            activity,
                                            "Redo (" + REDO_STACK.size() + ")",
                                            0xFF14432B,
                                            EMERALD,
                                            11.2f,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    if (REDO_STACK.isEmpty() || cb == null) return;
                                                    String raw =
                                                            REDO_STACK.remove(
                                                                    REDO_STACK.size() - 1);
                                                    GameState fwd = GameState.fromJsonString(raw);
                                                    if (fwd != null) {
                                                        cb.onRestoreTimelineState(fwd);
                                                        rebuild[0].run();
                                                    }
                                                }
                                            }));
                        }
                        card.addView(btns);
                        body.addView(card);
                    }
                };
        rebuild[0].run();
        dlg.show();
    }

    // =========================================================================
    // 7. V10 PORTABLE FULL-SEASON ARCHIVE BUNDLE (.JSON + .CSV BACKUP & RESTORE)
    // =========================================================================
    private static String csvEscape(String raw) {
        if (raw == null) return "";
        String s = raw.replace("\"", "\"\"");
        if (s.contains(",") || s.contains("\"") || s.contains("\n")) {
            return "\"" + s + "\"";
        }
        return s;
    }

    public static void showV10PortableArchiveSheet(
            final Activity activity,
            final UiTheme theme,
            final GameState game,
            final SidelineDatabaseHelper dbHelper,
            final TimelineRestoreCallback onRestoreActiveGame) {
        final SharedPreferences sp =
                activity.getSharedPreferences(PREFS_V10, Context.MODE_PRIVATE);
        final SharedPreferences favSp =
                activity.getSharedPreferences(PREFS_FAVS, Context.MODE_PRIVATE);

        final LinearLayout body = new LinearLayout(activity);
        body.setOrientation(LinearLayout.VERTICAL);
        final Dialog dlg =
                ProStudioUi.createPixel10Android18Sheet(
                        activity,
                        theme,
                        "5. TEAM OPERATIONS, PARENTS & EQUIPMENT",
                        "V10 Portable Full-Season Archive",
                        body);

        final List<SidelineDatabaseHelper.SavedGameSummary> savedGames =
                dbHelper != null
                        ? dbHelper.listSavedGames()
                        : new ArrayList<SidelineDatabaseHelper.SavedGameSummary>();
        final List<GameState.RosterPlayer> familyPlayers =
                dbHelper != null
                        ? dbHelper.listFamilyPlayers()
                        : new ArrayList<GameState.RosterPlayer>();

        LinearLayout expCard = makeCard(activity, 0xFF101926, 0x33FFFFFF);
        expCard.addView(
                makeLabel(
                        activity,
                        "PORTABLE V10 ARCHIVE BUNDLE (.JSON & .CSV)",
                        10.5f,
                        GOLD,
                        true));
        expCard.addView(spaceV(activity, 4));
        expCard.addView(
                makeLabel(
                        activity,
                        "Active Matchup ("
                                + game.plays.size()
                                + " plays)  •  "
                                + savedGames.size()
                                + " Saved Games  •  "
                                + familyPlayers.size()
                                + " Roster Athletes",
                        12f,
                        Color.WHITE,
                        false));
        expCard.addView(spaceV(activity, 9));

        LinearLayout expRow = new LinearLayout(activity);
        expRow.setOrientation(LinearLayout.HORIZONTAL);
        expRow.addView(
                makePillBtn(
                        activity,
                        "Export V10 .JSON Bundle",
                        GOLD,
                        GOLD_DARK_FG,
                        11.4f,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                try {
                                    JSONObject bundle = new JSONObject();
                                    bundle.put("schema", "sideline-family-v10-archive");
                                    bundle.put("version", "10.0.0");
                                    bundle.put(
                                            "exportedAt",
                                            new SimpleDateFormat(
                                                            "yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
                                                    .format(new Date()));
                                    bundle.put("activeGame", new JSONObject(game.toJsonString()));

                                    JSONArray sgArr = new JSONArray();
                                    for (SidelineDatabaseHelper.SavedGameSummary sg : savedGames) {
                                        if (sg.stateJson != null && !sg.stateJson.isEmpty()) {
                                            sgArr.put(new JSONObject(sg.stateJson));
                                        }
                                    }
                                    bundle.put("savedGames", sgArr);

                                    JSONArray fpArr = new JSONArray();
                                    for (GameState.RosterPlayer rp : familyPlayers) {
                                        JSONObject po = new JSONObject();
                                        po.put("name", rp.name);
                                        po.put("jersey", rp.jersey);
                                        po.put("position", rp.position);
                                        po.put("unit", rp.unit);
                                        po.put("side", rp.side);
                                        po.put("levelId", rp.levelId);
                                        fpArr.put(po);
                                    }
                                    bundle.put("familyRoster", fpArr);
                                    bundle.put(
                                            "top8Favorites",
                                            new JSONArray(
                                                    favSp.getString(KEY_TOP8_PINS_JSON, "[]")));

                                    String out = bundle.toString(2);
                                    ClipboardManager cm =
                                            (ClipboardManager)
                                                    activity.getSystemService(
                                                            Context.CLIPBOARD_SERVICE);
                                    if (cm != null) {
                                        cm.setPrimaryClip(
                                                ClipData.newPlainText(
                                                        "SidelineFamily V10 Archive", out));
                                    }
                                    Intent send = new Intent(Intent.ACTION_SEND);
                                    send.setType("application/json");
                                    send.putExtra(
                                            Intent.EXTRA_SUBJECT,
                                            "Sideline Family V10 Full-Season Archive");
                                    send.putExtra(Intent.EXTRA_TEXT, out);
                                    activity.startActivity(
                                            Intent.createChooser(
                                                    send, "Export V10 .JSON Archive Bundle"));
                                } catch (Exception e) {
                                    Toast.makeText(
                                                    activity,
                                                    "Export error: " + e.getMessage(),
                                                    Toast.LENGTH_SHORT)
                                            .show();
                                }
                            }
                        }),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        expRow.addView(spaceH(activity, 6));
        expRow.addView(
                makePillBtn(
                        activity,
                        "Season .CSV",
                        0xFF1A293B,
                        Color.WHITE,
                        11.4f,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                StringBuilder csv = new StringBuilder();
                                csv.append(
                                        "Title,Level,Status,Away Team,Away Score,Home Team,Home Score\n");
                                csv.append(csvEscape(game.title))
                                        .append(",")
                                        .append(csvEscape(game.levelId))
                                        .append(",")
                                        .append(csvEscape(game.status))
                                        .append(",")
                                        .append(csvEscape(game.awayName))
                                        .append(",")
                                        .append(game.awayScore)
                                        .append(",")
                                        .append(csvEscape(game.homeName))
                                        .append(",")
                                        .append(game.homeScore)
                                        .append("\n");
                                for (SidelineDatabaseHelper.SavedGameSummary sg : savedGames) {
                                    csv.append(csvEscape(sg.title))
                                            .append(",")
                                            .append(csvEscape(sg.levelId))
                                            .append(",")
                                            .append(csvEscape(sg.status))
                                            .append(",")
                                            .append(csvEscape(sg.awayName))
                                            .append(",")
                                            .append(sg.awayScore)
                                            .append(",")
                                            .append(csvEscape(sg.homeName))
                                            .append(",")
                                            .append(sg.homeScore)
                                            .append("\n");
                                }
                                Intent send = new Intent(Intent.ACTION_SEND);
                                send.setType("text/csv");
                                send.putExtra(
                                        Intent.EXTRA_SUBJECT, "Sideline Family V10 Season .CSV");
                                send.putExtra(Intent.EXTRA_TEXT, csv.toString());
                                activity.startActivity(
                                        Intent.createChooser(send, "Export V10 Season .CSV"));
                            }
                        }));
        expCard.addView(expRow);
        body.addView(expCard);
        body.addView(spaceV(activity, 10));

        // Restore Card
        LinearLayout resCard = makeCard(activity, 0xFF0D1B26, 0x4438BDF8);
        resCard.addView(
                makeLabel(
                        activity,
                        "RESTORE / MERGE V10 .JSON ARCHIVE",
                        10.5f,
                        SKY,
                        true));
        resCard.addView(spaceV(activity, 5));
        final EditText etJson =
                makeInput(
                        activity,
                        "Paste V10 .JSON Archive Bundle here (or tap Paste Clipboard below)...",
                        "",
                        InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        etJson.setMinLines(3);
        etJson.setMaxLines(5);
        resCard.addView(etJson);
        resCard.addView(spaceV(activity, 8));

        LinearLayout resBtns = new LinearLayout(activity);
        resBtns.setOrientation(LinearLayout.HORIZONTAL);
        resBtns.addView(
                makePillBtn(
                        activity,
                        "Paste Clipboard",
                        0xFF172738,
                        Color.WHITE,
                        11.2f,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                ClipboardManager cm =
                                        (ClipboardManager)
                                                activity.getSystemService(
                                                        Context.CLIPBOARD_SERVICE);
                                if (cm != null
                                        && cm.hasPrimaryClip()
                                        && cm.getPrimaryClip().getItemCount() > 0) {
                                    CharSequence txt =
                                            cm.getPrimaryClip()
                                                    .getItemAt(0)
                                                    .coerceToText(activity);
                                    if (txt != null) {
                                        etJson.setText(txt.toString());
                                    }
                                }
                            }
                        }));
        resBtns.addView(spaceH(activity, 6));
        resBtns.addView(
                makePillBtn(
                        activity,
                        "Validate & Restore",
                        EMERALD,
                        GOLD_DARK_FG,
                        11.4f,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                try {
                                    String raw = etJson.getText().toString().trim();
                                    JSONObject parsed = new JSONObject(raw);
                                    int importedGames = 0;
                                    int importedPlayers = 0;
                                    JSONArray sgArr = parsed.optJSONArray("savedGames");
                                    if (sgArr != null && dbHelper != null) {
                                        for (int i = 0; i < sgArr.length(); i++) {
                                            JSONObject go = sgArr.optJSONObject(i);
                                            if (go == null) continue;
                                            GameState gs =
                                                    GameState.fromJsonString(go.toString());
                                            if (gs != null) {
                                                gs.sqliteId = 0;
                                                dbHelper.upsertSavedGame(gs);
                                                importedGames++;
                                            }
                                        }
                                    }
                                    JSONArray fpArr = parsed.optJSONArray("familyRoster");
                                    if (fpArr != null && dbHelper != null) {
                                        for (int i = 0; i < fpArr.length(); i++) {
                                            JSONObject po = fpArr.optJSONObject(i);
                                            if (po == null) continue;
                                            GameState.RosterPlayer rp =
                                                    new GameState.RosterPlayer(
                                                            0L,
                                                            po.optString("name", "Player"),
                                                            po.optString("jersey", "0"),
                                                            po.optString("position", "ATH"),
                                                            po.optString("unit", "Offense"),
                                                            po.optString("side", "home"),
                                                            po.optString(
                                                                    "levelId", game.levelId));
                                            dbHelper.insertFamilyPlayer(rp);
                                            importedPlayers++;
                                        }
                                    }
                                    JSONArray top8 = parsed.optJSONArray("top8Favorites");
                                    if (top8 != null && top8.length() > 0) {
                                        favSp.edit()
                                                .putString(KEY_TOP8_PINS_JSON, top8.toString())
                                                .apply();
                                    }
                                    JSONObject actObj = parsed.optJSONObject("activeGame");
                                    if (actObj != null && onRestoreActiveGame != null) {
                                        GameState restored =
                                                GameState.fromJsonString(actObj.toString());
                                        if (restored != null) {
                                            onRestoreActiveGame.onRestoreTimelineState(restored);
                                        }
                                    }
                                    Toast.makeText(
                                                    activity,
                                                    "Restored V10 Archive ("
                                                            + importedGames
                                                            + " games, "
                                                            + importedPlayers
                                                            + " athletes)!",
                                                    Toast.LENGTH_LONG)
                                            .show();
                                    dlg.dismiss();
                                } catch (Exception e) {
                                    Toast.makeText(
                                                    activity,
                                                    "Invalid V10 .JSON Bundle: " + e.getMessage(),
                                                    Toast.LENGTH_SHORT)
                                            .show();
                                }
                            }
                        }),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        resCard.addView(resBtns);
        body.addView(resCard);

        dlg.show();
    }
}
