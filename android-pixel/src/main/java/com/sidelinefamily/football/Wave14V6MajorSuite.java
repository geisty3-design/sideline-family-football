package com.sidelinefamily.football;

import android.app.Activity;
import android.app.Dialog;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Sideline Family V6.0 Major Release (Wave 14) — Native Android 18 Suite for Google Pixel:
 * 1. Role-Adaptive Persona Workspace Modes (V6 All-Pro, Family Fan, Head Coach, Referee)
 * 2. Multi-Season Athlete Career & Recruiting Portfolio Vault (/api/athlete-vault + ?athlete=XXXXXX QR + 1080x1350 PNG)
 * 3. Live Sideline Video Scorebug Broadcast Studio (Native Camera MP4 Recorder + 1280x720 Burned-In ESPN Scorebug PNG)
 * 4. Dual-Wrist Pixel Watch 4 & Phone Referee Officiating Crew Sync (/api/ref-crew-sync 6-digit PIN + Crew Haptics)
 * 5. Club / League Commissioner Portal (/api/league-commissioner + ?league_hub=XXXXXX QR + Real Verified Standings)
 * 6. Smart Halftime Locker-Room Adjustment Assistant (1st-Half Self-Scout, 2D Lanes, 2nd-Half Possession, 6-Play MPR)
 * 7. Full-Screen Sideline Signal Flash-Card & No-Huddle Wristband Code-Word Encoder + QB Legend PNG
 * 8. "Tale of the Tape" Head-to-Head Player Comparison Lab (Real Family Vault Stats + Live ESPN NFL/NCAA Search)
 * 9. CDC HEADS UP Concussion Screener & Live NOAA Heat-Index Hydration Break Advisor
 * 10. Individual Athlete Postgame "Ride-Home" Stat & Lineman Recognition Slip (1080x1350 PNG + Parent Share)
 * 11. Stadium Dead-Zone Offline Sync Queue & Auto-Replay Engine
 * Strictly zero artificial/pre-populated numbers or automatic Google Calendar writes.
 */
public final class Wave14V6MajorSuite {

    public interface PersonaCallbacks {
        void onOpenLiveScorebugCam();

        void onRefreshUi();
    }

    private static final String PREFS_NAME = "sideline_v6_major_suite_v1";
    private static final String KEY_PERSONA = "active_persona_mode";
    private static final String KEY_DEADZONE_QUEUE = "deadzone_queue_json";
    private static final String KEY_VAULT_BIOS = "athlete_vault_bios_json";
    private static final String KEY_REF_PIN = "ref_crew_pin_6";
    private static final String KEY_REF_ROLE = "ref_crew_role";
    private static final String KEY_LEAGUE_ID = "league_hub_code";
    private static final String KEY_LEAGUE_PIN = "league_commish_pin";
    private static final String KEY_SIGNAL_CARDS = "signal_flash_cards_json";

    private static final String CLOUD_ORIGIN = "https://sideline-family.cloud.run";
    private static final String API_ATHLETE_VAULT = CLOUD_ORIGIN + "/api/athlete-vault";
    private static final String API_LEAGUE_PORTAL = CLOUD_ORIGIN + "/api/league-commissioner";
    private static final String API_REF_CREW = CLOUD_ORIGIN + "/api/ref-crew-sync";
    private static final String API_WEATHER = CLOUD_ORIGIN + "/api/sideline-weather";

    private static final int GOLD = 0xFFFCC934;
    private static final int GOLD_DARK_FG = 0xFF10161E;
    private static final int EMERALD = 0xFF50E39A;
    private static final int CRIMSON = 0xFFFF5C6C;
    private static final int SKY = 0xFF38BDF8;
    private static final int DEEP_SURFACE = 0xFF070B10;
    private static final int CARD_SURFACE = 0xFF0F1722;

    private static final ExecutorService IO_POOL = Executors.newSingleThreadExecutor();
    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());

    private Wave14V6MajorSuite() {}

    private static int dp(Context ctx, float val) {
        return Math.round(
                TypedValue.applyDimension(
                        TypedValue.COMPLEX_UNIT_DIP, val, ctx.getResources().getDisplayMetrics()));
    }

    private static GradientDrawable roundedBg(int fill, int strokeColor, int strokePx, int radiusPx) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(fill);
        gd.setCornerRadius(radiusPx);
        if (strokePx > 0) {
            gd.setStroke(strokePx, strokeColor);
        }
        return gd;
    }

    private static TextView makePillBtn(
            Context ctx, String label, int bg, int fg, View.OnClickListener listener) {
        TextView tv = new TextView(ctx);
        tv.setText(label);
        tv.setTextColor(fg);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        tv.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(dp(ctx, 13), dp(ctx, 9), dp(ctx, 13), dp(ctx, 9));
        tv.setBackground(roundedBg(bg, 0x33FFFFFF, dp(ctx, 1), dp(ctx, 18)));
        tv.setOnClickListener(listener);
        return tv;
    }

    private static EditText makeInput(Context ctx, String hint, String initial, int inputType) {
        EditText et = new EditText(ctx);
        et.setHint(hint);
        et.setHintTextColor(0x77CBD5E1);
        et.setText(initial == null ? "" : initial);
        et.setTextColor(Color.WHITE);
        et.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        et.setInputType(inputType);
        et.setPadding(dp(ctx, 12), dp(ctx, 10), dp(ctx, 12), dp(ctx, 10));
        et.setBackground(roundedBg(0xFF131D2B, 0x38FFFFFF, dp(ctx, 1), dp(ctx, 12)));
        return et;
    }

    private static Dialog createV6BottomSheet(
            Activity activity, UiTheme theme, String title, String subtitle) {
        final Dialog dlg = new Dialog(activity);
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);

        LinearLayout outer = new LinearLayout(activity);
        outer.setOrientation(LinearLayout.VERTICAL);
        outer.setPadding(dp(activity, 18), dp(activity, 16), dp(activity, 18), dp(activity, 20));
        outer.setBackground(roundedBg(DEEP_SURFACE, 0x30FCC934, dp(activity, 1), dp(activity, 24)));

        LinearLayout hdr = new LinearLayout(activity);
        hdr.setOrientation(LinearLayout.HORIZONTAL);
        hdr.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout titleCol = new LinearLayout(activity);
        titleCol.setOrientation(LinearLayout.VERTICAL);
        titleCol.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView tvTitle = new TextView(activity);
        tvTitle.setText(title);
        tvTitle.setTextColor(Color.WHITE);
        tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17.5f);
        tvTitle.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        titleCol.addView(tvTitle);

        if (subtitle != null && !subtitle.isEmpty()) {
            TextView tvSub = new TextView(activity);
            tvSub.setText(subtitle);
            tvSub.setTextColor(0xFFB8C7D9);
            tvSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
            titleCol.addView(tvSub);
        }
        hdr.addView(titleCol);

        hdr.addView(
                makePillBtn(
                        activity,
                        "Done",
                        0xFF1B2838,
                        Color.WHITE,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                dlg.dismiss();
                            }
                        }));
        outer.addView(hdr);

        View divider = new View(activity);
        LinearLayout.LayoutParams dlp =
                new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(activity, 1));
        dlp.topMargin = dp(activity, 10);
        dlp.bottomMargin = dp(activity, 10);
        divider.setLayoutParams(dlp);
        divider.setBackgroundColor(0x22FFFFFF);
        outer.addView(divider);

        ScrollView scroll = new ScrollView(activity);
        LinearLayout body = new LinearLayout(activity);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setTag("v6_sheet_body");
        scroll.addView(body);
        outer.addView(
                scroll,
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        dlg.setContentView(outer);
        if (dlg.getWindow() != null) {
            dlg.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            dlg.getWindow()
                    .setLayout(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT);
            dlg.getWindow().setGravity(Gravity.BOTTOM);
        }
        return dlg;
    }

    private static LinearLayout getBody(Dialog dlg) {
        return (LinearLayout) dlg.getWindow().getDecorView().findViewWithTag("v6_sheet_body");
    }

    private static LinearLayout makeCard(Context ctx) {
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(ctx, 14), dp(ctx, 12), dp(ctx, 14), dp(ctx, 12));
        card.setBackground(roundedBg(CARD_SURFACE, 0x26FFFFFF, dp(ctx, 1), dp(ctx, 16)));
        LinearLayout.LayoutParams lp =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(ctx, 10);
        card.setLayoutParams(lp);
        return card;
    }

    private static TextView makeText(Context ctx, String text, float sp, int color, boolean bold) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextColor(color);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        if (bold) {
            tv.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        }
        return tv;
    }

    private static void saveAndSharePng(
            Activity activity, Bitmap bmp, String prefix, String shareTitle) {
        if (bmp == null) return;
        String stamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
        ContentResolver resolver = activity.getContentResolver();
        ContentValues values = new ContentValues();
        values.put(MediaStore.Images.Media.DISPLAY_NAME, prefix + "_" + stamp + ".png");
        values.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
        if (Build.VERSION.SDK_INT >= 29) {
            values.put(
                    MediaStore.Images.Media.RELATIVE_PATH,
                    Environment.DIRECTORY_PICTURES + "/SidelineFamily");
            values.put(MediaStore.Images.Media.IS_PENDING, 1);
        }
        try {
            Uri uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
            if (uri == null) return;
            OutputStream out = resolver.openOutputStream(uri);
            if (out != null) {
                try {
                    bmp.compress(Bitmap.CompressFormat.PNG, 95, out);
                } finally {
                    out.close();
                }
            }
            if (Build.VERSION.SDK_INT >= 29) {
                ContentValues done = new ContentValues();
                done.put(MediaStore.Images.Media.IS_PENDING, 0);
                resolver.update(uri, done, null, null);
            }
            Intent share = new Intent(Intent.ACTION_SEND);
            share.setType("image/png");
            share.putExtra(Intent.EXTRA_STREAM, uri);
            share.putExtra(Intent.EXTRA_TEXT, shareTitle);
            share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            activity.startActivity(Intent.createChooser(share, shareTitle));
        } catch (Exception e) {
            Toast.makeText(activity, "Saved PNG to Pictures/SidelineFamily", Toast.LENGTH_SHORT)
                    .show();
        }
    }

    private static String httpGetString(String urlStr) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
        conn.setConnectTimeout(6500);
        conn.setReadTimeout(7500);
        conn.setRequestMethod("GET");
        conn.setRequestProperty("Accept", "application/json");
        conn.setRequestProperty("User-Agent", "SidelineFamilyPixel/6.0.0");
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
        if (code < 200 || code >= 300) {
            throw new Exception("HTTP " + code);
        }
        return sb.toString();
    }

    private static String httpPostJsonRaw(String urlStr, String jsonBody) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
        conn.setConnectTimeout(6500);
        conn.setReadTimeout(7500);
        conn.setRequestMethod("POST");
        conn.setDoOutput(true);
        conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
        conn.setRequestProperty("Accept", "application/json");
        conn.setRequestProperty("User-Agent", "SidelineFamilyPixel/6.0.0");
        byte[] payload = jsonBody.getBytes(StandardCharsets.UTF_8);
        OutputStream os = conn.getOutputStream();
        os.write(payload);
        os.flush();
        os.close();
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
        if (code < 200 || code >= 300) {
            throw new Exception("HTTP " + code);
        }
        return sb.toString();
    }

    // =========================================================================
    // 11. STADIUM DEAD-ZONE OFFLINE SYNC QUEUE & AUTO-REPLAY ENGINE
    // =========================================================================
    public static int getDeadZoneQueueCount(Context ctx) {
        try {
            String raw =
                    ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                            .getString(KEY_DEADZONE_QUEUE, "[]");
            return new JSONArray(raw).length();
        } catch (Exception e) {
            return 0;
        }
    }

    private static synchronized void enqueueDeadZonePost(
            Context ctx, String url, String bodyJson, String label) {
        try {
            SharedPreferences sp = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            JSONArray arr = new JSONArray(sp.getString(KEY_DEADZONE_QUEUE, "[]"));
            JSONArray trimmed = new JSONArray();
            int start = Math.max(0, arr.length() - 59);
            for (int i = start; i < arr.length(); i++) {
                trimmed.put(arr.getJSONObject(i));
            }
            JSONObject item = new JSONObject();
            item.put("url", url);
            item.put("body", bodyJson);
            item.put("label", label == null ? "Sideline Cloud Sync" : label);
            item.put(
                    "queuedAt",
                    new SimpleDateFormat("HH:mm:ss", Locale.US).format(new Date()));
            trimmed.put(item);
            sp.edit().putString(KEY_DEADZONE_QUEUE, trimmed.toString()).apply();
        } catch (Exception ignored) {
        }
    }

    public interface PostResultCallback {
        void onComplete(boolean deliveredNow, boolean queuedOffline, String responseOrError);
    }

    public static void postJsonWithDeadZoneQueue(
            final Context ctx,
            final String url,
            final JSONObject body,
            final String label,
            final PostResultCallback cb) {
        final String bodyStr = body.toString();
        IO_POOL.execute(
                new Runnable() {
                    @Override
                    public void run() {
                        try {
                            final String resp = httpPostJsonRaw(url, bodyStr);
                            MAIN_HANDLER.post(
                                    new Runnable() {
                                        @Override
                                        public void run() {
                                            if (cb != null) cb.onComplete(true, false, resp);
                                        }
                                    });
                        } catch (final Exception e) {
                            enqueueDeadZonePost(ctx, url, bodyStr, label);
                            MAIN_HANDLER.post(
                                    new Runnable() {
                                        @Override
                                        public void run() {
                                            if (cb != null) {
                                                cb.onComplete(
                                                        false,
                                                        true,
                                                        e.getMessage() == null
                                                                ? "Dead-zone queued"
                                                                : e.getMessage());
                                            }
                                        }
                                    });
                        }
                    }
                });
    }

    public static void flushDeadZoneQueueAsync(final Context ctx, final Runnable onUiUpdated) {
        if (getDeadZoneQueueCount(ctx) == 0) return;
        IO_POOL.execute(
                new Runnable() {
                    @Override
                    public void run() {
                        SharedPreferences sp =
                                ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
                        JSONArray arr;
                        try {
                            arr = new JSONArray(sp.getString(KEY_DEADZONE_QUEUE, "[]"));
                        } catch (Exception e) {
                            return;
                        }
                        if (arr.length() == 0) return;
                        JSONArray remaining = new JSONArray();
                        int sent = 0;
                        for (int i = 0; i < arr.length(); i++) {
                            JSONObject item = arr.optJSONObject(i);
                            if (item == null) continue;
                            try {
                                httpPostJsonRaw(
                                        item.optString("url", ""), item.optString("body", "{}"));
                                sent++;
                            } catch (Exception e) {
                                remaining.put(item);
                            }
                        }
                        sp.edit().putString(KEY_DEADZONE_QUEUE, remaining.toString()).apply();
                        final int finalSent = sent;
                        MAIN_HANDLER.post(
                                new Runnable() {
                                    @Override
                                    public void run() {
                                        if (finalSent > 0) {
                                            Toast.makeText(
                                                            ctx,
                                                            "Stadium Dead-Zone Queue synced ("
                                                                    + finalSent
                                                                    + " packet"
                                                                    + (finalSent == 1 ? "" : "s")
                                                                    + ")",
                                                            Toast.LENGTH_SHORT)
                                                    .show();
                                        }
                                        if (onUiUpdated != null) onUiUpdated.run();
                                    }
                                });
                    }
                });
    }

    public static void showDeadZoneQueueSheet(
            final Activity activity, final UiTheme theme, final Runnable onChanged) {
        final Dialog dlg =
                createV6BottomSheet(
                        activity,
                        theme,
                        "STADIUM DEAD-ZONE SYNC QUEUE",
                        "Offline bleacher packet buffer & automatic cloud replay");
        final LinearLayout body = getBody(dlg);

        final Runnable render =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        SharedPreferences sp =
                                activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
                        JSONArray arr;
                        try {
                            arr = new JSONArray(sp.getString(KEY_DEADZONE_QUEUE, "[]"));
                        } catch (Exception e) {
                            arr = new JSONArray();
                        }

                        LinearLayout hero = makeCard(activity);
                        int count = arr.length();
                        hero.addView(
                                makeText(
                                        activity,
                                        count == 0
                                                ? "QUEUE SYNCED — 0 PENDING PACKETS"
                                                : (count + " OFFLINE PACKET(S) WAITING FOR SIGNAL"),
                                        15f,
                                        count == 0 ? EMERALD : GOLD,
                                        true));
                        hero.addView(
                                makeText(
                                        activity,
                                        "When cell reception drops inside concrete or metal stadium bleachers, cloud POST updates (Vault, League Standings, Ref Crew Sync) queue locally on your Pixel and replay without losing a single snap.",
                                        12f,
                                        0xFFB8C7D9,
                                        false));

                        LinearLayout row = new LinearLayout(activity);
                        row.setOrientation(LinearLayout.HORIZONTAL);
                        row.setPadding(0, dp(activity, 10), 0, 0);
                        final Runnable self = this;
                        row.addView(
                                makePillBtn(
                                        activity,
                                        "Replay Queue Now",
                                        GOLD,
                                        GOLD_DARK_FG,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                flushDeadZoneQueueAsync(
                                                        activity,
                                                        new Runnable() {
                                                            @Override
                                                            public void run() {
                                                                self.run();
                                                                if (onChanged != null) onChanged.run();
                                                            }
                                                        });
                                            }
                                        }));
                        View spc = new View(activity);
                        spc.setLayoutParams(new LinearLayout.LayoutParams(dp(activity, 8), 1));
                        row.addView(spc);
                        row.addView(
                                makePillBtn(
                                        activity,
                                        "Clear Queue",
                                        0xFF271820,
                                        CRIMSON,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                activity.getSharedPreferences(
                                                                PREFS_NAME, Context.MODE_PRIVATE)
                                                        .edit()
                                                        .putString(KEY_DEADZONE_QUEUE, "[]")
                                                        .apply();
                                                self.run();
                                                if (onChanged != null) onChanged.run();
                                            }
                                        }));
                        hero.addView(row);
                        body.addView(hero);

                        for (int i = arr.length() - 1; i >= 0; i--) {
                            JSONObject item = arr.optJSONObject(i);
                            if (item == null) continue;
                            LinearLayout itemCard = makeCard(activity);
                            itemCard.addView(
                                    makeText(
                                            activity,
                                            item.optString("label", "Cloud Update")
                                                    + " • "
                                                    + item.optString("queuedAt", ""),
                                            13.5f,
                                            Color.WHITE,
                                            true));
                            itemCard.addView(
                                    makeText(
                                            activity,
                                            item.optString("url", ""),
                                            11.5f,
                                            0xFF94A3B8,
                                            false));
                            body.addView(itemCard);
                        }
                    }
                };
        render.run();
        dlg.show();
    }

    // =========================================================================
    // 1. ROLE-ADAPTIVE PERSONA WORKSPACE BAR (SCOREBOARD TOP DOCK)
    // =========================================================================
    public static View buildPersonaWorkspaceDockView(
            final Activity activity,
            final UiTheme theme,
            final GameState game,
            final SidelineDatabaseHelper dbHelper,
            final SoundHapticsEngine soundEngine,
            final PersonaCallbacks callbacks) {
        flushDeadZoneQueueAsync(activity, null);

        final SharedPreferences sp =
                activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        final String mode = sp.getString(KEY_PERSONA, "all_pro");

        LinearLayout wrap = new LinearLayout(activity);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setPadding(dp(activity, 12), dp(activity, 10), dp(activity, 12), dp(activity, 10));
        wrap.setBackground(roundedBg(0xE60B121C, 0x2EFCC934, dp(activity, 1), dp(activity, 18)));

        // Top row: Persona Mode Pills + Offline Queue indicator
        HorizontalScrollView modeScroll = new HorizontalScrollView(activity);
        modeScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout modeRow = new LinearLayout(activity);
        modeRow.setOrientation(LinearLayout.HORIZONTAL);
        modeRow.setGravity(Gravity.CENTER_VERTICAL);

        final String[][] modes = {
            {"all_pro", "V8.3 All-Pro"},
            {"family", "Family Fan"},
            {"coach", "Head Coach"},
            {"referee", "Referee"}
        };

        for (int i = 0; i < modes.length; i++) {
            final String key = modes[i][0];
            final String label = modes[i][1];
            boolean active = key.equals(mode);
            TextView chip =
                    makePillBtn(
                            activity,
                            label,
                            active ? GOLD : 0xFF152030,
                            active ? GOLD_DARK_FG : 0xFFD6E2F0,
                            new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    sp.edit().putString(KEY_PERSONA, key).apply();
                                    if (soundEngine != null) soundEngine.triggerTick();
                                    if (callbacks != null) callbacks.onRefreshUi();
                                }
                            });
            chip.setPadding(dp(activity, 11), dp(activity, 6), dp(activity, 11), dp(activity, 6));
            chip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
            LinearLayout.LayoutParams lp =
                    new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = dp(activity, 6);
            chip.setLayoutParams(lp);
            modeRow.addView(chip);
        }

        int qCount = getDeadZoneQueueCount(activity);
        TextView qBadge =
                makePillBtn(
                        activity,
                        qCount > 0 ? ("Offline Queue (" + qCount + ")") : "Cloud Ready",
                        qCount > 0 ? 0xFF33260C : 0xFF10261D,
                        qCount > 0 ? GOLD : EMERALD,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                showDeadZoneQueueSheet(
                                        activity,
                                        theme,
                                        new Runnable() {
                                            @Override
                                            public void run() {
                                                if (callbacks != null) callbacks.onRefreshUi();
                                            }
                                        });
                            }
                        });
        qBadge.setPadding(dp(activity, 10), dp(activity, 6), dp(activity, 10), dp(activity, 6));
        qBadge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
        modeRow.addView(qBadge);
        modeScroll.addView(modeRow);
        wrap.addView(modeScroll);

        // Second row: Role-specific quick launch actions
        HorizontalScrollView actScroll = new HorizontalScrollView(activity);
        actScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout actRow = new LinearLayout(activity);
        actRow.setOrientation(LinearLayout.HORIZONTAL);
        actRow.setPadding(0, dp(activity, 8), 0, 0);

        final Runnable refreshCallbackRunnable =
                new Runnable() {
                    @Override
                    public void run() {
                        if (dbHelper != null) dbHelper.saveActiveDraft(game);
                        if (callbacks != null) callbacks.onRefreshUi();
                    }
                };

        if ("family".equals(mode)) {
            addDockChip(
                    activity,
                    actRow,
                    "★ Team Red-Zone Buzz",
                    0xFF1A293B,
                    GOLD,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Wave21Watch4SuperpowersSuite.showFavoriteTeamHapticsSheet(
                                    activity, theme, soundEngine);
                        }
                    });
            addDockChip(
                    activity,
                    actRow,
                    "⚡ Marathon OLED",
                    0xFF142B22,
                    EMERALD,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Wave21Watch4SuperpowersSuite.showMarathonTurfBatterySaverSheet(
                                    activity, theme, refreshCallbackRunnable);
                        }
                    });
            addDockChip(
                    activity,
                    actRow,
                    "Parent Carpool",
                    0xFF1A293B,
                    SKY,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Wave20TeamOpsAndParentCommsSuite.showParentCarpoolSheet(
                                    activity, theme, game);
                        }
                    });
            addDockChip(
                    activity,
                    actRow,
                    "Friday Bulletin",
                    0xFF1A293B,
                    GOLD,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Wave20TeamOpsAndParentCommsSuite.showFridayParentBulletinSheet(
                                    activity, theme, game);
                        }
                    });
            addDockChip(
                    activity,
                    actRow,
                    "Booster Budget",
                    0xFF1A293B,
                    EMERALD,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Wave20TeamOpsAndParentCommsSuite.showBoosterBudgetLedgerSheet(
                                    activity, theme, game);
                        }
                    });
            addDockChip(
                    activity,
                    actRow,
                    "Position-Group MVP",
                    0xFF1A293B,
                    GOLD,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Wave19PositionRecognitionSuite.showPositionGroupMvpStudioSheet(
                                    activity, theme, game);
                        }
                    });
            addDockChip(
                    activity,
                    actRow,
                    "Hands & YAC",
                    0xFF1A293B,
                    EMERALD,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Wave19PositionRecognitionSuite.showReceiverHandsAndYacSheet(
                                    activity, theme, dbHelper);
                        }
                    });
            addDockChip(
                    activity,
                    actRow,
                    "Road-Trip & Cleats",
                    0xFF1A293B,
                    GOLD,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Wave18V8MajorSuite.showRoadTripLogisticsSheet(activity, theme, game);
                        }
                    });
            addDockChip(
                    activity,
                    actRow,
                    "AED & 911 Card",
                    0xFF2B161C,
                    CRIMSON,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Wave18V8MajorSuite.showStadiumAedEmergencyCardSheet(
                                    activity, theme, game);
                        }
                    });
            addDockChip(
                    activity,
                    actRow,
                    "⚡ 30m Delay",
                    0xFF2B161C,
                    CRIMSON,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Wave17FieldSafetyAndCoachingSuite.showLightningDelayTimerSheet(
                                    activity, theme, game, null);
                        }
                    });
            addDockChip(
                    activity,
                    actRow,
                    "Tailgate Potluck",
                    0xFF1A293B,
                    GOLD,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Wave17FieldSafetyAndCoachingSuite.showTailgatePotluckBoardSheet(
                                    activity, theme, game);
                        }
                    });
            addDockChip(
                    activity,
                    actRow,
                    "Scorebug Video",
                    0xFF1A293B,
                    SKY,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            showLiveScorebugBroadcastStudioSheet(activity, theme, game, callbacks);
                        }
                    });
            addDockChip(
                    activity,
                    actRow,
                    "Live Standings",
                    0xFF1A293B,
                    EMERALD,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Wave15V7MajorSuite.showLiveStandingsCenterSheet(activity, theme);
                        }
                    });
        } else if ("coach".equals(mode)) {
            addDockChip(
                    activity,
                    actRow,
                    "Sub Rotation Buzzer",
                    0xFF142B22,
                    EMERALD,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Wave21Watch4SuperpowersSuite.showWristSubRotationBuzzerSheet(
                                    activity, theme, soundEngine);
                        }
                    });
            addDockChip(
                    activity,
                    actRow,
                    "Glove Rush/Pass",
                    0xFF1A293B,
                    SKY,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Wave21Watch4SuperpowersSuite.showGloveTapRushPassCounterSheet(
                                    activity, theme, game, soundEngine);
                        }
                    });
            addDockChip(
                    activity,
                    actRow,
                    "60s/30s Timeout",
                    0xFF1A293B,
                    GOLD,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Wave21Watch4SuperpowersSuite.showTimeoutHuddleCountdownSheet(
                                    activity, theme, game, soundEngine, refreshCallbackRunnable);
                        }
                    });
            addDockChip(
                    activity,
                    actRow,
                    "Practice Roll Call",
                    0xFF1A293B,
                    EMERALD,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Wave20TeamOpsAndParentCommsSuite.showPracticeAttendanceSheet(
                                    activity, theme, game, dbHelper);
                        }
                    });
            addDockChip(
                    activity,
                    actRow,
                    "Medical RTP Holds",
                    0xFF2B161C,
                    CRIMSON,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Wave20TeamOpsAndParentCommsSuite.showReturnToPlayMedicalSheet(
                                    activity, theme, dbHelper);
                        }
                    });
            addDockChip(
                    activity,
                    actRow,
                    "Jersey & Repair",
                    0xFF1A293B,
                    GOLD,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Wave20TeamOpsAndParentCommsSuite.showJerseyAndEquipmentWashSheet(
                                    activity, theme, dbHelper);
                        }
                    });
            addDockChip(
                    activity,
                    actRow,
                    "Friday Bulletin",
                    0xFF1A293B,
                    SKY,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Wave20TeamOpsAndParentCommsSuite.showFridayParentBulletinSheet(
                                    activity, theme, game);
                        }
                    });
            addDockChip(
                    activity,
                    actRow,
                    "O-Line Trench",
                    0xFF1A293B,
                    GOLD,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Wave19PositionRecognitionSuite.showOLineTrenchWarfareSheet(
                                    activity, theme, game, dbHelper);
                        }
                    });
            addDockChip(
                    activity,
                    actRow,
                    "Kicker Hash Map",
                    0xFF1A293B,
                    EMERALD,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Wave19PositionRecognitionSuite.showKickerHashRangeMapSheet(
                                    activity, theme, game);
                        }
                    });
            addDockChip(
                    activity,
                    actRow,
                    "DB No-Fly Zone",
                    0xFF1A293B,
                    SKY,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Wave19PositionRecognitionSuite.showDbNoFlyZoneSheet(activity, theme);
                        }
                    });
            addDockChip(
                    activity,
                    actRow,
                    "Warmup Countdown",
                    0xFF1A293B,
                    EMERALD,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Wave18V8MajorSuite.showPreGameWarmupCountdownSheet(
                                    activity, theme, soundEngine);
                        }
                    });
            addDockChip(
                    activity,
                    actRow,
                    "Pre-Game Sign-Off",
                    0xFF1A293B,
                    GOLD,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Wave18V8MajorSuite.showPreGameCertificationSheet(
                                    activity, theme, game);
                        }
                    });
            addDockChip(
                    activity,
                    actRow,
                    "AED & 911 Card",
                    0xFF2B161C,
                    CRIMSON,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Wave18V8MajorSuite.showStadiumAedEmergencyCardSheet(
                                    activity, theme, game);
                        }
                    });
            addDockChip(
                    activity,
                    actRow,
                    "Def Front & Blitz",
                    0xFF1A293B,
                    SKY,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Wave17FieldSafetyAndCoachingSuite.showDefensiveBlitzDesignerSheet(
                                    activity, theme, game);
                        }
                    });
            addDockChip(
                    activity,
                    actRow,
                    "Animated Playbook",
                    0xFF1A293B,
                    EMERALD,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Wave15V7MajorSuite.showAnimatedPlaybookSheet(activity, theme, game);
                        }
                    });
            addDockChip(
                    activity,
                    actRow,
                    "Watch 4 Play-Call",
                    0xFF1A293B,
                    GOLD,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Wave15V7MajorSuite.showSilentWristPlayCallerSheet(
                                    activity, theme, game, "", "", "");
                        }
                    });
        } else if ("referee".equals(mode)) {
            addDockChip(
                    activity,
                    actRow,
                    "Giant 1•2•3•4 Down-Box",
                    0xFF142B22,
                    EMERALD,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Wave21Watch4SuperpowersSuite.showGiantDownBoxModeSheet(
                                    activity, theme, game, refreshCallbackRunnable);
                        }
                    });
            addDockChip(
                    activity,
                    actRow,
                    "Penalty Spot Calc",
                    0xFF1A293B,
                    GOLD,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Wave21Watch4SuperpowersSuite.showCrownPenaltySpotCalculatorSheet(
                                    activity, theme, game, refreshCallbackRunnable);
                        }
                    });
            addDockChip(
                    activity,
                    actRow,
                    "60s/30s Timeout",
                    0xFF1A293B,
                    SKY,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Wave21Watch4SuperpowersSuite.showTimeoutHuddleCountdownSheet(
                                    activity, theme, game, soundEngine, refreshCallbackRunnable);
                        }
                    });
            addDockChip(
                    activity,
                    actRow,
                    "Pre-Game Sign-Off",
                    0xFF1A293B,
                    EMERALD,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Wave18V8MajorSuite.showPreGameCertificationSheet(
                                    activity, theme, game);
                        }
                    });
            addDockChip(
                    activity,
                    actRow,
                    "Mercy Clock",
                    0xFF1A293B,
                    GOLD,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Wave18V8MajorSuite.showMercyAndRunningClockSheet(
                                    activity, theme, game, null);
                        }
                    });
            addDockChip(
                    activity,
                    actRow,
                    "⚡ 30m Delay",
                    0xFF2B161C,
                    CRIMSON,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Wave17FieldSafetyAndCoachingSuite.showLightningDelayTimerSheet(
                                    activity, theme, game, null);
                        }
                    });
            addDockChip(
                    activity,
                    actRow,
                    "Coin-Toss Log",
                    0xFF1A293B,
                    SKY,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Wave17FieldSafetyAndCoachingSuite.showCoinTossCeremonySheet(
                                    activity, theme, game, null);
                        }
                    });
            addDockChip(
                    activity,
                    actRow,
                    "Referee Signals",
                    0xFF1A293B,
                    GOLD,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Wave16SeasonAndSidelineOpsSuite.showRefereeHandSignalDecoderSheet(
                                    activity, theme, game);
                        }
                    });
            addDockChip(
                    activity,
                    actRow,
                    "Ref Crew Sync",
                    0xFF1A293B,
                    GOLD,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            showRefereeCrewSyncSheet(
                                    activity, theme, game, soundEngine, callbacks);
                        }
                    });
        } else {
            // V8.3 All-Pro Default
            addDockChip(
                    activity,
                    actRow,
                    "Giant 1•2•3•4 Down-Box",
                    0xFF142B22,
                    EMERALD,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Wave21Watch4SuperpowersSuite.showGiantDownBoxModeSheet(
                                    activity, theme, game, refreshCallbackRunnable);
                        }
                    });
            addDockChip(
                    activity,
                    actRow,
                    "Sub Rotation Buzzer",
                    0xFF1A293B,
                    GOLD,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Wave21Watch4SuperpowersSuite.showWristSubRotationBuzzerSheet(
                                    activity, theme, soundEngine);
                        }
                    });
            addDockChip(
                    activity,
                    actRow,
                    "Penalty Spot Calc",
                    0xFF1A293B,
                    SKY,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Wave21Watch4SuperpowersSuite.showCrownPenaltySpotCalculatorSheet(
                                    activity, theme, game, refreshCallbackRunnable);
                        }
                    });
            addDockChip(
                    activity,
                    actRow,
                    "⚡ Marathon OLED",
                    0xFF142B22,
                    EMERALD,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Wave21Watch4SuperpowersSuite.showMarathonTurfBatterySaverSheet(
                                    activity, theme, refreshCallbackRunnable);
                        }
                    });
            addDockChip(
                    activity,
                    actRow,
                    "Practice Roll Call",
                    0xFF1A293B,
                    EMERALD,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Wave20TeamOpsAndParentCommsSuite.showPracticeAttendanceSheet(
                                    activity, theme, game, dbHelper);
                        }
                    });
            addDockChip(
                    activity,
                    actRow,
                    "Medical RTP Holds",
                    0xFF2B161C,
                    CRIMSON,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Wave20TeamOpsAndParentCommsSuite.showReturnToPlayMedicalSheet(
                                    activity, theme, dbHelper);
                        }
                    });
            addDockChip(
                    activity,
                    actRow,
                    "Friday Bulletin",
                    0xFF1A293B,
                    GOLD,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Wave20TeamOpsAndParentCommsSuite.showFridayParentBulletinSheet(
                                    activity, theme, game);
                        }
                    });
            addDockChip(
                    activity,
                    actRow,
                    "O-Line Trench",
                    0xFF1A293B,
                    GOLD,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Wave19PositionRecognitionSuite.showOLineTrenchWarfareSheet(
                                    activity, theme, game, dbHelper);
                        }
                    });
            addDockChip(
                    activity,
                    actRow,
                    "Kicker Hash Map",
                    0xFF1A293B,
                    EMERALD,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Wave19PositionRecognitionSuite.showKickerHashRangeMapSheet(
                                    activity, theme, game);
                        }
                    });
            addDockChip(
                    activity,
                    actRow,
                    "DB No-Fly Zone",
                    0xFF1A293B,
                    SKY,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Wave19PositionRecognitionSuite.showDbNoFlyZoneSheet(activity, theme);
                        }
                    });
            addDockChip(
                    activity,
                    actRow,
                    "Position-Group MVP",
                    0xFF1A293B,
                    GOLD,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Wave19PositionRecognitionSuite.showPositionGroupMvpStudioSheet(
                                    activity, theme, game);
                        }
                    });
            addDockChip(
                    activity,
                    actRow,
                    "AED & 911 Card",
                    0xFF2B161C,
                    CRIMSON,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Wave18V8MajorSuite.showStadiumAedEmergencyCardSheet(
                                    activity, theme, game);
                        }
                    });
            addDockChip(
                    activity,
                    actRow,
                    "Mercy Clock",
                    0xFF1A293B,
                    GOLD,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Wave18V8MajorSuite.showMercyAndRunningClockSheet(
                                    activity, theme, game, null);
                        }
                    });
            addDockChip(
                    activity,
                    actRow,
                    "⚡ 30m Delay",
                    0xFF2B161C,
                    CRIMSON,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Wave17FieldSafetyAndCoachingSuite.showLightningDelayTimerSheet(
                                    activity, theme, game, null);
                        }
                    });
            addDockChip(
                    activity,
                    actRow,
                    "Def Front & Blitz",
                    0xFF1A293B,
                    SKY,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Wave17FieldSafetyAndCoachingSuite.showDefensiveBlitzDesignerSheet(
                                    activity, theme, game);
                        }
                    });
            addDockChip(
                    activity,
                    actRow,
                    "Animated Playbook",
                    0xFF1A293B,
                    EMERALD,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Wave15V7MajorSuite.showAnimatedPlaybookSheet(activity, theme, game);
                        }
                    });
            addDockChip(
                    activity,
                    actRow,
                    "Watch 4 Play-Call",
                    0xFF1A293B,
                    GOLD,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Wave15V7MajorSuite.showSilentWristPlayCallerSheet(
                                    activity, theme, game, "", "", "");
                        }
                    });
            addDockChip(
                    activity,
                    actRow,
                    "Drive & QBR",
                    0xFF1A293B,
                    SKY,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Wave15V7MajorSuite.showDriveLedgerAndPasserRatingSheet(
                                    activity, theme, game);
                        }
                    });
            addDockChip(
                    activity,
                    actRow,
                    "Live Standings",
                    0xFF1A293B,
                    Color.WHITE,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Wave15V7MajorSuite.showLiveStandingsCenterSheet(activity, theme);
                        }
                    });
            addDockChip(
                    activity,
                    actRow,
                    "Scorebug Video",
                    0xFF1A293B,
                    Color.WHITE,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            showLiveScorebugBroadcastStudioSheet(activity, theme, game, callbacks);
                        }
                    });
            addDockChip(
                    activity,
                    actRow,
                    "Career Vault",
                    0xFF1A293B,
                    Color.WHITE,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            showAthleteCareerVaultSheet(activity, theme, game, dbHelper);
                        }
                    });
            addDockChip(
                    activity,
                    actRow,
                    "CDC & Heat",
                    0xFF281922,
                    CRIMSON,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            showConcussionAndHeatSheet(activity, theme);
                        }
                    });
        }

        actScroll.addView(actRow);
        wrap.addView(actScroll);
        return wrap;
    }

    private static void addDockChip(
            Context ctx,
            LinearLayout parent,
            String text,
            int bg,
            int fg,
            View.OnClickListener onClick) {
        TextView btn = makePillBtn(ctx, text, bg, fg, onClick);
        btn.setPadding(dp(ctx, 11), dp(ctx, 6), dp(ctx, 11), dp(ctx, 6));
        btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        LinearLayout.LayoutParams lp =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.rightMargin = dp(ctx, 6);
        btn.setLayoutParams(lp);
        parent.addView(btn);
    }

    // =========================================================================
    // 2. MULTI-SEASON ATHLETE CAREER & RECRUITING PORTFOLIO VAULT
    // =========================================================================
    private static final class VaultCareerTotals {
        int gamesAppeared = 0;
        int playsLogged = 0;
        int touchdowns = 0;
        int totalPoints = 0;
        int totalSnaps = 0;
        final Set<String> divisionsPlayed = new LinkedHashSet<>();
    }

    private static VaultCareerTotals computeRealAthleteVaultTotals(
            GameState activeGame,
            SidelineDatabaseHelper dbHelper,
            GameState.RosterPlayer athlete) {
        VaultCareerTotals out = new VaultCareerTotals();
        if (athlete == null || athlete.name.isEmpty()) return out;

        List<GameState> gamesToScan = new ArrayList<>();
        if (activeGame != null) {
            gamesToScan.add(activeGame);
        }
        if (dbHelper != null) {
            List<SidelineDatabaseHelper.SavedGameSummary> saved = dbHelper.listSavedGames();
            for (int i = 0; i < saved.size(); i++) {
                SidelineDatabaseHelper.SavedGameSummary sg = saved.get(i);
                if (activeGame != null && activeGame.sqliteId > 0 && sg.id == activeGame.sqliteId) {
                    continue;
                }
                GameState parsed = GameState.fromJsonString(sg.stateJson);
                if (parsed != null) {
                    gamesToScan.add(parsed);
                }
            }
        }

        String normName = athlete.name.trim().toLowerCase(Locale.US);
        String tagLower = athlete.displayTag().trim().toLowerCase(Locale.US);

        for (int gIdx = 0; gIdx < gamesToScan.size(); gIdx++) {
            GameState g = gamesToScan.get(gIdx);
            boolean appeared = false;

            Integer snapsA = g.playerSnaps.get(athlete.displayTag());
            Integer snapsB = g.playerSnaps.get(athlete.name);
            int gSnaps = (snapsA != null ? snapsA : 0) + (snapsB != null && snapsA == null ? snapsB : 0);
            if (gSnaps > 0) {
                out.totalSnaps += gSnaps;
                appeared = true;
            }

            for (int pIdx = 0; pIdx < g.plays.size(); pIdx++) {
                GameState.PlayEntry pe = g.plays.get(pIdx);
                if (pe.player == null || pe.player.trim().isEmpty()) continue;
                String pl = pe.player.trim().toLowerCase(Locale.US);
                if (pl.equals(normName)
                        || pl.equals(tagLower)
                        || pl.contains(normName)) {
                    appeared = true;
                    out.playsLogged++;
                    if (pe.points > 0) {
                        out.totalPoints += pe.points;
                    }
                    if (pe.points >= 6
                            || (pe.label != null
                                    && pe.label.toLowerCase(Locale.US).contains("touchdown"))) {
                        out.touchdowns++;
                    }
                }
            }

            if (appeared) {
                out.gamesAppeared++;
                FootballRulesEngine.LevelSpec spec = FootballRulesEngine.getLevelById(g.levelId);
                if (spec != null) {
                    out.divisionsPlayed.add(spec.shortName);
                }
            }
        }
        return out;
    }

    public static void showAthleteCareerVaultSheet(
            final Activity activity,
            final UiTheme theme,
            final GameState game,
            final SidelineDatabaseHelper dbHelper) {
        final Dialog dlg =
                createV6BottomSheet(
                        activity,
                        theme,
                        "ATHLETE CAREER & RECRUITING VAULT",
                        "100% real saved-game career totals, Combine PRs, Recruiting QR & Dossier PNG");
        final LinearLayout body = getBody(dlg);
        final List<GameState.RosterPlayer> roster =
                dbHelper != null
                        ? dbHelper.listFamilyPlayers()
                        : new ArrayList<GameState.RosterPlayer>();
        final int[] selectedIdx = {0};

        final Runnable render =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        if (roster.isEmpty()) {
                            LinearLayout emptyCard = makeCard(activity);
                            emptyCard.addView(
                                    makeText(
                                            activity,
                                            "NO FAMILY ROSTER ATHLETES ADDED YET",
                                            14.5f,
                                            GOLD,
                                            true));
                            emptyCard.addView(
                                    makeText(
                                            activity,
                                            "Add an athlete on the Roster tab first. Career Vault strictly aggregates real logged plays and verified Combine PRs — zero synthetic numbers.",
                                            12.5f,
                                            0xFFB8C7D9,
                                            false));
                            body.addView(emptyCard);
                            return;
                        }

                        HorizontalScrollView pickerScroll = new HorizontalScrollView(activity);
                        pickerScroll.setHorizontalScrollBarEnabled(false);
                        LinearLayout pickerRow = new LinearLayout(activity);
                        pickerRow.setOrientation(LinearLayout.HORIZONTAL);
                        pickerRow.setPadding(0, 0, 0, dp(activity, 8));
                        final Runnable self = this;
                        for (int i = 0; i < roster.size(); i++) {
                            final int idx = i;
                            GameState.RosterPlayer rp = roster.get(i);
                            boolean sel = idx == selectedIdx[0];
                            TextView chip =
                                    makePillBtn(
                                            activity,
                                            rp.chipLabel(),
                                            sel ? GOLD : 0xFF172232,
                                            sel ? GOLD_DARK_FG : Color.WHITE,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    selectedIdx[0] = idx;
                                                    self.run();
                                                }
                                            });
                            LinearLayout.LayoutParams lp =
                                    new LinearLayout.LayoutParams(
                                            ViewGroup.LayoutParams.WRAP_CONTENT,
                                            ViewGroup.LayoutParams.WRAP_CONTENT);
                            lp.rightMargin = dp(activity, 6);
                            chip.setLayoutParams(lp);
                            pickerRow.addView(chip);
                        }
                        pickerScroll.addView(pickerRow);
                        body.addView(pickerScroll);

                        final GameState.RosterPlayer athlete = roster.get(selectedIdx[0]);
                        final VaultCareerTotals totals =
                                computeRealAthleteVaultTotals(game, dbHelper, athlete);
                        Wave6ProSuite.CombineRecord cr =
                                Wave6ProSuite.loadCombineRecord(activity, athlete.displayTag());
                        if (cr.fortyYdSec <= 0f) {
                            cr = Wave6ProSuite.loadCombineRecord(activity, athlete.name);
                        }
                        final Wave6ProSuite.CombineRecord combine = cr;

                        final SharedPreferences sp =
                                activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
                        JSONObject allBios;
                        try {
                            allBios = new JSONObject(sp.getString(KEY_VAULT_BIOS, "{}"));
                        } catch (Exception e) {
                            allBios = new JSONObject();
                        }
                        JSONObject bio = allBios.optJSONObject(athlete.displayTag());
                        if (bio == null) bio = new JSONObject();
                        final String savedVaultId = bio.optString("vaultId", "");

                        LinearLayout statsCard = makeCard(activity);
                        statsCard.addView(
                                makeText(
                                        activity,
                                        athlete.displayTag()
                                                + " • "
                                                + athlete.position
                                                + " ("
                                                + athlete.unit
                                                + ")",
                                        16f,
                                        GOLD,
                                        true));
                        statsCard.addView(
                                makeText(
                                        activity,
                                        "Games Logged: "
                                                + totals.gamesAppeared
                                                + "   •   Plays: "
                                                + totals.playsLogged
                                                + "   •   TDs: "
                                                + totals.touchdowns
                                                + "   •   Points: "
                                                + totals.totalPoints
                                                + "   •   Snaps: "
                                                + totals.totalSnaps,
                                        13f,
                                        Color.WHITE,
                                        false));
                        String combineLine =
                                "40-Yd PR: "
                                        + (combine.fortyYdSec > 0f
                                                ? String.format(
                                                        Locale.US, "%.2fs", combine.fortyYdSec)
                                                : "—")
                                        + "   •   Shuttle: "
                                        + (combine.shuttleSec > 0f
                                                ? String.format(
                                                        Locale.US, "%.2fs", combine.shuttleSec)
                                                : "—")
                                        + "   •   Broad Jump: "
                                        + (combine.broadJumpIn > 0
                                                ? (combine.broadJumpIn + "\"")
                                                : "—");
                        statsCard.addView(makeText(activity, combineLine, 12.5f, SKY, false));
                        if (!totals.divisionsPlayed.isEmpty()) {
                            statsCard.addView(
                                    makeText(
                                            activity,
                                            "Divisions Logged: " + totals.divisionsPlayed.toString(),
                                            11.5f,
                                            0xFF94A3B8,
                                            false));
                        }
                        body.addView(statsCard);

                        // Recruiting Profile Inputs
                        LinearLayout formCard = makeCard(activity);
                        formCard.addView(
                                makeText(
                                        activity,
                                        "RECRUITING & PORTFOLIO BIO (OPTIONAL)",
                                        13.5f,
                                        EMERALD,
                                        true));
                        final EditText etSchool =
                                makeInput(
                                        activity,
                                        "School / Youth Club (e.g. Bel Air Terps)",
                                        bio.optString("school", ""),
                                        InputType.TYPE_CLASS_TEXT);
                        final EditText etGrad =
                                makeInput(
                                        activity,
                                        "Class / Grad Year (e.g. 2029) & Ht/Wt",
                                        bio.optString("gradHtWt", ""),
                                        InputType.TYPE_CLASS_TEXT);
                        final EditText etFilm =
                                makeInput(
                                        activity,
                                        "Highlight Film Link or Academic GPA Note",
                                        bio.optString("filmNote", ""),
                                        InputType.TYPE_CLASS_TEXT);
                        {
                            LinearLayout.LayoutParams m1 =
                                    new LinearLayout.LayoutParams(
                                            ViewGroup.LayoutParams.MATCH_PARENT,
                                            ViewGroup.LayoutParams.WRAP_CONTENT);
                            m1.topMargin = dp(activity, 6);
                            etSchool.setLayoutParams(m1);
                            LinearLayout.LayoutParams m2 =
                                    new LinearLayout.LayoutParams(
                                            ViewGroup.LayoutParams.MATCH_PARENT,
                                            ViewGroup.LayoutParams.WRAP_CONTENT);
                            m2.topMargin = dp(activity, 6);
                            etGrad.setLayoutParams(m2);
                            LinearLayout.LayoutParams m3 =
                                    new LinearLayout.LayoutParams(
                                            ViewGroup.LayoutParams.MATCH_PARENT,
                                            ViewGroup.LayoutParams.WRAP_CONTENT);
                            m3.topMargin = dp(activity, 6);
                            etFilm.setLayoutParams(m3);
                        }
                        formCard.addView(etSchool);
                        formCard.addView(etGrad);
                        formCard.addView(etFilm);

                        LinearLayout btnRow = new LinearLayout(activity);
                        btnRow.setOrientation(LinearLayout.HORIZONTAL);
                        btnRow.setPadding(0, dp(activity, 10), 0, 0);

                        btnRow.addView(
                                makePillBtn(
                                        activity,
                                        "Publish Cloud Vault & QR",
                                        GOLD,
                                        GOLD_DARK_FG,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                String vid =
                                                        savedVaultId.isEmpty()
                                                                ? randomAlphaNum(6)
                                                                : savedVaultId;
                                                saveLocalVaultBio(
                                                        sp,
                                                        athlete.displayTag(),
                                                        vid,
                                                        etSchool.getText().toString().trim(),
                                                        etGrad.getText().toString().trim(),
                                                        etFilm.getText().toString().trim());
                                                try {
                                                    JSONObject req = new JSONObject();
                                                    req.put("vaultId", vid);
                                                    JSONObject prof = new JSONObject();
                                                    prof.put("athleteName", athlete.name);
                                                    prof.put("jersey", athlete.jersey);
                                                    prof.put("position", athlete.position);
                                                    prof.put(
                                                            "school",
                                                            etSchool.getText().toString().trim());
                                                    prof.put(
                                                            "gradYear",
                                                            etGrad.getText().toString().trim());
                                                    prof.put(
                                                            "bioNote",
                                                            etFilm.getText().toString().trim());
                                                    prof.put("gamesLogged", totals.gamesAppeared);
                                                    prof.put("playsLogged", totals.playsLogged);
                                                    prof.put("touchdowns", totals.touchdowns);
                                                    prof.put("totalPoints", totals.totalPoints);
                                                    prof.put(
                                                            "fortyYdPr",
                                                            combine.fortyYdSec > 0f
                                                                    ? String.format(
                                                                            Locale.US,
                                                                            "%.2fs",
                                                                            combine.fortyYdSec)
                                                                    : "");
                                                    req.put("profile", prof);
                                                    postJsonWithDeadZoneQueue(
                                                            activity,
                                                            API_ATHLETE_VAULT,
                                                            req,
                                                            "Athlete Vault " + athlete.displayTag(),
                                                            new PostResultCallback() {
                                                                @Override
                                                                public void onComplete(
                                                                        boolean deliveredNow,
                                                                        boolean queuedOffline,
                                                                        String responseOrError) {
                                                                    Toast.makeText(
                                                                                    activity,
                                                                                    deliveredNow
                                                                                            ? "Career Vault published!"
                                                                                            : "Offline: queued in Dead-Zone Sync Queue",
                                                                                    Toast.LENGTH_SHORT)
                                                                            .show();
                                                                    self.run();
                                                                }
                                                            });
                                                } catch (Exception ignored) {
                                                }
                                            }
                                        }));

                        View gap = new View(activity);
                        gap.setLayoutParams(new LinearLayout.LayoutParams(dp(activity, 8), 1));
                        btnRow.addView(gap);

                        btnRow.addView(
                                makePillBtn(
                                        activity,
                                        "Export 1080×1350 Dossier PNG",
                                        0xFF1A2C42,
                                        SKY,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                Bitmap bmp =
                                                        renderVaultDossierBitmap(
                                                                athlete,
                                                                totals,
                                                                combine,
                                                                etSchool.getText().toString().trim(),
                                                                etGrad.getText().toString().trim(),
                                                                etFilm.getText().toString().trim(),
                                                                savedVaultId);
                                                saveAndSharePng(
                                                        activity,
                                                        bmp,
                                                        "CareerVault_"
                                                                + athlete.name.replaceAll(
                                                                        "[^A-Za-z0-9]", ""),
                                                        athlete.displayTag()
                                                                + " Career Vault Dossier");
                                            }
                                        }));
                        formCard.addView(btnRow);
                        body.addView(formCard);

                        if (!savedVaultId.isEmpty()) {
                            String shareUrl = CLOUD_ORIGIN + "/?athlete=" + savedVaultId;
                            LinearLayout qrCard = makeCard(activity);
                            qrCard.setGravity(Gravity.CENTER_HORIZONTAL);
                            qrCard.addView(
                                    makeText(
                                            activity,
                                            "RECRUITING PORTFOLIO QR • CODE " + savedVaultId,
                                            13.5f,
                                            GOLD,
                                            true));
                            ImageView iv = new ImageView(activity);
                            Bitmap qrBmp =
                                    QrCodeGenerator.renderQrBitmap(
                                            shareUrl, dp(activity, 175), 0xFF070B10, Color.WHITE);
                            iv.setImageBitmap(qrBmp);
                            LinearLayout.LayoutParams qlp =
                                    new LinearLayout.LayoutParams(
                                            dp(activity, 175), dp(activity, 175));
                            qlp.topMargin = dp(activity, 8);
                            qlp.bottomMargin = dp(activity, 8);
                            iv.setLayoutParams(qlp);
                            qrCard.addView(iv);
                            qrCard.addView(makeText(activity, shareUrl, 11.5f, SKY, false));
                            body.addView(qrCard);
                        }
                    }
                };
        render.run();
        dlg.show();
    }

    private static void saveLocalVaultBio(
            SharedPreferences sp,
            String key,
            String vaultId,
            String school,
            String gradHtWt,
            String filmNote) {
        try {
            JSONObject all = new JSONObject(sp.getString(KEY_VAULT_BIOS, "{}"));
            JSONObject b = new JSONObject();
            b.put("vaultId", vaultId);
            b.put("school", school);
            b.put("gradHtWt", gradHtWt);
            b.put("filmNote", filmNote);
            all.put(key, b);
            sp.edit().putString(KEY_VAULT_BIOS, all.toString()).apply();
        } catch (Exception ignored) {
        }
    }

    private static Bitmap renderVaultDossierBitmap(
            GameState.RosterPlayer athlete,
            VaultCareerTotals totals,
            Wave6ProSuite.CombineRecord combine,
            String school,
            String gradHtWt,
            String filmNote,
            String vaultId) {
        int W = 1080;
        int H = 1350;
        Bitmap bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        c.drawColor(0xFF070B10);
        p.setColor(0xFF101926);
        c.drawRoundRect(new RectF(44, 44, W - 44, H - 44), 38, 38, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(4f);
        p.setColor(GOLD);
        c.drawRoundRect(new RectF(44, 44, W - 44, H - 44), 38, 38, p);
        p.setStyle(Paint.Style.FILL);

        p.setColor(GOLD);
        p.setTextSize(30f);
        p.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        c.drawText("SIDELINE FAMILY V6.0 • VERIFIED ATHLETE CAREER VAULT", 88, 122, p);

        p.setColor(Color.WHITE);
        p.setTextSize(68f);
        c.drawText(athlete.displayTag().toUpperCase(Locale.US), 88, 214, p);

        p.setColor(SKY);
        p.setTextSize(34f);
        String meta =
                athlete.position
                        + " • "
                        + athlete.unit
                        + (school.isEmpty() ? "" : (" • " + school))
                        + (gradHtWt.isEmpty() ? "" : (" • " + gradHtWt));
        c.drawText(meta, 88, 266, p);

        String[][] boxes = {
            {"GAMES LOGGED", String.valueOf(totals.gamesAppeared)},
            {"VERIFIED PLAYS", String.valueOf(totals.playsLogged)},
            {"TOUCHDOWNS", String.valueOf(totals.touchdowns)},
            {"TOTAL POINTS", String.valueOf(totals.totalPoints)},
            {
                "40-YD DASH PR",
                combine.fortyYdSec > 0f
                        ? String.format(Locale.US, "%.2fs", combine.fortyYdSec)
                        : "—"
            },
            {
                "SHUTTLE / JUMP",
                (combine.shuttleSec > 0f
                                ? String.format(Locale.US, "%.2fs", combine.shuttleSec)
                                : "—")
                        + " / "
                        + (combine.broadJumpIn > 0 ? (combine.broadJumpIn + "\"") : "—")
            }
        };

        for (int i = 0; i < boxes.length; i++) {
            int col = i % 2;
            int row = i / 2;
            float left = 88 + col * 462;
            float top = 330 + row * 210;
            p.setColor(0xFF162234);
            c.drawRoundRect(new RectF(left, top, left + 440, top + 184), 24, 24, p);
            p.setColor(0xFF94A3B8);
            p.setTextSize(25f);
            c.drawText(boxes[i][0], left + 28, top + 54, p);
            p.setColor(i >= 4 ? EMERALD : Color.WHITE);
            p.setTextSize(56f);
            c.drawText(boxes[i][1], left + 28, top + 138, p);
        }

        if (!filmNote.isEmpty()) {
            p.setColor(0xFFD6E2F0);
            p.setTextSize(28f);
            c.drawText("NOTES / FILM: " + filmNote, 88, 1020, p);
        }

        if (vaultId != null && !vaultId.isEmpty()) {
            String url = CLOUD_ORIGIN + "/?athlete=" + vaultId;
            Bitmap qr = QrCodeGenerator.renderQrBitmap(url, 210, 0xFF070B10, Color.WHITE);
            c.drawBitmap(qr, W - 300, H - 300, null);
            p.setColor(GOLD);
            p.setTextSize(26f);
            c.drawText("SCAN LIVE PORTFOLIO:", 88, H - 175, p);
            p.setColor(SKY);
            p.setTextSize(25f);
            c.drawText(url, 88, H - 135, p);
        }
        return bmp;
    }

    // =========================================================================
    // 3. LIVE SIDELINE VIDEO SCOREBUG BROADCAST STUDIO
    // =========================================================================
    public static void showLiveScorebugBroadcastStudioSheet(
            final Activity activity,
            final UiTheme theme,
            final GameState game,
            final PersonaCallbacks callbacks) {
        final Dialog dlg =
                createV6BottomSheet(
                        activity,
                        theme,
                        "LIVE VIDEO SCOREBUG BROADCAST STUDIO",
                        "Burned-in ESPN Scorebug on live Pixel Camera MP4 clips & 1280×720 HD Broadcast frames");
        final LinearLayout body = getBody(dlg);

        LinearLayout camCard = makeCard(activity);
        camCard.addView(
                makeText(
                        activity,
                        "1. LIVE PIXEL CAMERA MP4 SCOREBUG & TELESTRATOR",
                        14.5f,
                        GOLD,
                        true));
        camCard.addView(
                makeText(
                        activity,
                        "Record live 720p/1080p sideline video with your live Away/Home team colors, score, game clock, and down-and-distance burned directly onto the MP4.",
                        12.5f,
                        0xFFB8C7D9,
                        false));
        LinearLayout camBtnRow = new LinearLayout(activity);
        camBtnRow.setPadding(0, dp(activity, 10), 0, 0);
        camBtnRow.addView(
                makePillBtn(
                        activity,
                        "Launch Live Camera Scorebug Recorder",
                        GOLD,
                        GOLD_DARK_FG,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                dlg.dismiss();
                                if (callbacks != null) {
                                    callbacks.onOpenLiveScorebugCam();
                                }
                            }
                        }));
        camCard.addView(camBtnRow);
        body.addView(camCard);

        // 2. 1280x720 HD Broadcast Scorebug Lower-Third Frame Composer
        LinearLayout stillCard = makeCard(activity);
        stillCard.addView(
                makeText(
                        activity,
                        "2. INSTANT 1280×720 ESPN LOWER-THIRD BROADCAST GRAPHIC",
                        14.5f,
                        SKY,
                        true));
        final String[] bannerTag = {"LIVE SIDELINE BROADCAST"};
        final ImageView previewIv = new ImageView(activity);
        previewIv.setAdjustViewBounds(true);
        LinearLayout.LayoutParams ivLp =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ivLp.topMargin = dp(activity, 8);
        ivLp.bottomMargin = dp(activity, 8);
        previewIv.setLayoutParams(ivLp);

        final Runnable refreshPreview =
                new Runnable() {
                    @Override
                    public void run() {
                        previewIv.setImageBitmap(renderBroadcastScorebugFrame(game, bannerTag[0]));
                    }
                };

        HorizontalScrollView tagScroll = new HorizontalScrollView(activity);
        LinearLayout tagRow = new LinearLayout(activity);
        tagRow.setOrientation(LinearLayout.HORIZONTAL);
        final String[] presets = {
            "LIVE SIDELINE BROADCAST", "TOUCHDOWN ALERT!", "HALFTIME REPORT", "FINAL SCORE"
        };
        for (int i = 0; i < presets.length; i++) {
            final String pTag = presets[i];
            TextView chip =
                    makePillBtn(
                            activity,
                            pTag,
                            0xFF172436,
                            Color.WHITE,
                            new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    bannerTag[0] = pTag;
                                    refreshPreview.run();
                                }
                            });
            LinearLayout.LayoutParams clp =
                    new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT);
            clp.rightMargin = dp(activity, 6);
            chip.setLayoutParams(clp);
            tagRow.addView(chip);
        }
        tagScroll.addView(tagRow);
        stillCard.addView(tagScroll);
        stillCard.addView(previewIv);
        refreshPreview.run();

        stillCard.addView(
                makePillBtn(
                        activity,
                        "Export & Share 1280×720 Scorebug PNG",
                        EMERALD,
                        GOLD_DARK_FG,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                saveAndSharePng(
                                        activity,
                                        renderBroadcastScorebugFrame(game, bannerTag[0]),
                                        "Scorebug_HD",
                                        game.awayName + " vs " + game.homeName + " Broadcast Bug");
                            }
                        }));
        body.addView(stillCard);
        dlg.show();
    }

    private static Bitmap renderBroadcastScorebugFrame(GameState g, String callout) {
        int W = 1280;
        int H = 720;
        Bitmap bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        // Dark stadium turf backdrop with floodlight glow
        c.drawColor(0xFF070D14);
        p.setColor(0xFF0D2118);
        c.drawRect(0, H * 0.42f, W, H, p);
        p.setColor(0x22FFFFFF);
        for (int y = 340; y < H; y += 58) {
            c.drawLine(0, y, W, y, p);
        }

        // Top callout badge
        p.setColor(GOLD);
        c.drawRoundRect(new RectF(76, 56, 470, 106), 14, 14, p);
        p.setColor(GOLD_DARK_FG);
        p.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        p.setTextSize(26f);
        c.drawText(callout, 98, 90, p);

        // Lower-third ESPN Broadcast Scorebug Bar
        float top = 510f;
        p.setColor(0xF20B111A);
        c.drawRoundRect(new RectF(64, top, W - 64, 668), 24, 24, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(3f);
        p.setColor(0x55FCC934);
        c.drawRoundRect(new RectF(64, top, W - 64, 668), 24, 24, p);
        p.setStyle(Paint.Style.FILL);

        // Away block
        p.setColor(g.parseAwayColor());
        c.drawRoundRect(new RectF(82, top + 18, 450, 650), 18, 18, p);
        p.setColor(Color.WHITE);
        p.setTextSize(36f);
        String awayLabel =
                ("away".equals(g.possession) ? "● " : "") + g.awayName.toUpperCase(Locale.US);
        c.drawText(awayLabel, 104, top + 76, p);
        p.setTextSize(64f);
        c.drawText(String.valueOf(g.awayScore), 362, top + 98, p);

        // Home block
        p.setColor(g.parseHomeColor());
        c.drawRoundRect(new RectF(468, top + 18, 836, 650), 18, 18, p);
        p.setColor(Color.WHITE);
        p.setTextSize(36f);
        String homeLabel =
                ("home".equals(g.possession) ? "● " : "") + g.homeName.toUpperCase(Locale.US);
        c.drawText(homeLabel, 490, top + 76, p);
        p.setTextSize(64f);
        c.drawText(String.valueOf(g.homeScore), 748, top + 98, p);

        // Clock + Down & Distance right pill
        p.setColor(0xFF152234);
        c.drawRoundRect(new RectF(854, top + 18, W - 82, 650), 18, 18, p);
        p.setColor(GOLD);
        p.setTextSize(34f);
        c.drawText(
                g.getPeriodShortLabel(g.period) + "  " + GameState.formatClock(g.clockSeconds),
                878,
                top + 66,
                p);
        p.setColor(Color.WHITE);
        p.setTextSize(30f);
        String dd =
                g.down
                        + (g.down == 1 ? "ST" : g.down == 2 ? "ND" : g.down == 3 ? "RD" : "TH")
                        + " & "
                        + g.yardsToGo
                        + "  •  BALL ON "
                        + g.ballOn;
        c.drawText(dd, 878, top + 114, p);
        return bmp;
    }

    // =========================================================================
    // 4. DUAL-WRIST PIXEL WATCH 4 & PHONE REFEREE OFFICIATING CREW SYNC
    // =========================================================================
    public static void showRefereeCrewSyncSheet(
            final Activity activity,
            final UiTheme theme,
            final GameState game,
            final SoundHapticsEngine soundEngine,
            final PersonaCallbacks callbacks) {
        final Dialog dlg =
                createV6BottomSheet(
                        activity,
                        theme,
                        "DUAL-WRIST WATCH 4 & PHONE REF CREW SYNC",
                        "6-digit PIN linking Head Ref, Back Judge & Pixel Watch 4 clocks, chains & flag buzz");
        final LinearLayout body = getBody(dlg);
        final SharedPreferences sp =
                activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String savedPin = sp.getString(KEY_REF_PIN, "");
        if (savedPin.length() != 6) {
            savedPin = String.format(Locale.US, "%06d", 100000 + new Random().nextInt(900000));
            sp.edit().putString(KEY_REF_PIN, savedPin).apply();
        }
        final int[] playClockSec = {40};
        final int[] lastSeenSeq = {-1};
        final boolean[] alive = {true};

        LinearLayout pinCard = makeCard(activity);
        pinCard.addView(
                makeText(
                        activity,
                        "6-DIGIT CREW PIN (ENTER ON PIXEL WATCH 4 OR 2ND REF PHONE)",
                        13f,
                        GOLD,
                        true));
        final EditText etPin =
                makeInput(activity, "6-Digit Ref PIN", savedPin, InputType.TYPE_CLASS_NUMBER);
        final EditText etRole =
                makeInput(
                        activity,
                        "Official Role (Head Referee / Back Judge / Line Judge)",
                        sp.getString(KEY_REF_ROLE, "Head Referee"),
                        InputType.TYPE_CLASS_TEXT);
        LinearLayout.LayoutParams rlp =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rlp.topMargin = dp(activity, 6);
        etRole.setLayoutParams(rlp);
        pinCard.addView(etPin);
        pinCard.addView(etRole);
        body.addView(pinCard);

        final LinearLayout statusCard = makeCard(activity);
        final TextView tvCrewLive =
                makeText(
                        activity,
                        "Tap Push State or any Crew Signal to synchronize clocks & wrist haptics.",
                        13f,
                        EMERALD,
                        true);
        final TextView tvPlayClock =
                makeText(
                        activity,
                        "Play Clock: 40s   •   Game Clock: "
                                + GameState.formatClock(game.clockSeconds),
                        14f,
                        Color.WHITE,
                        true);
        statusCard.addView(tvCrewLive);
        statusCard.addView(tvPlayClock);
        body.addView(statusCard);

        final Runnable pushStateNow =
                new Runnable() {
                    @Override
                    public void run() {
                        sendRefCrewPacket(
                                activity,
                                sp,
                                etPin.getText().toString().trim(),
                                etRole.getText().toString().trim(),
                                game,
                                playClockSec[0],
                                "",
                                tvCrewLive);
                    }
                };

        LinearLayout pcCard = makeCard(activity);
        pcCard.addView(
                makeText(activity, "PLAY CLOCK & CHAIN CREW PUSH", 13.5f, SKY, true));
        LinearLayout pcRow = new LinearLayout(activity);
        pcRow.setOrientation(LinearLayout.HORIZONTAL);
        pcRow.setPadding(0, dp(activity, 8), 0, 0);
        pcRow.addView(
                makePillBtn(
                        activity,
                        "40s Play Clock",
                        GOLD,
                        GOLD_DARK_FG,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                playClockSec[0] = 40;
                                tvPlayClock.setText(
                                        "Play Clock: 40s   •   Game Clock: "
                                                + GameState.formatClock(game.clockSeconds));
                                pushStateNow.run();
                            }
                        }));
        View g1 = new View(activity);
        g1.setLayoutParams(new LinearLayout.LayoutParams(dp(activity, 8), 1));
        pcRow.addView(g1);
        pcRow.addView(
                makePillBtn(
                        activity,
                        "25s Ready",
                        0xFF1A2D42,
                        SKY,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                playClockSec[0] = 25;
                                tvPlayClock.setText(
                                        "Play Clock: 25s   •   Game Clock: "
                                                + GameState.formatClock(game.clockSeconds));
                                pushStateNow.run();
                            }
                        }));
        View g2 = new View(activity);
        g2.setLayoutParams(new LinearLayout.LayoutParams(dp(activity, 8), 1));
        pcRow.addView(g2);
        pcRow.addView(
                makePillBtn(
                        activity,
                        "Sync Chains",
                        0xFF162A22,
                        EMERALD,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                pushStateNow.run();
                            }
                        }));
        pcCard.addView(pcRow);
        body.addView(pcCard);

        // Instant Crew Haptic Signals
        LinearLayout sigCard = makeCard(activity);
        sigCard.addView(
                makeText(
                        activity,
                        "INSTANT CREW WRIST HAPTIC SIGNALS",
                        13.5f,
                        CRIMSON,
                        true));
        LinearLayout sigRow1 = new LinearLayout(activity);
        sigRow1.setOrientation(LinearLayout.HORIZONTAL);
        sigRow1.setPadding(0, dp(activity, 8), 0, 0);
        final String[][] signals = {
            {"FLAG THROWN", "flag"},
            {"DEAD-BALL WHISTLE", "whistle"},
            {"2:00 WARNING", "horn"},
            {"READY FOR SNAP", "tick"}
        };
        for (int i = 0; i < 2; i++) {
            final String sLabel = signals[i][0];
            final String sSound = signals[i][1];
            sigRow1.addView(
                    makePillBtn(
                            activity,
                            sLabel,
                            i == 0 ? CRIMSON : 0xFF1D2B3D,
                            i == 0 ? GOLD_DARK_FG : Color.WHITE,
                            new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    if (soundEngine != null) soundEngine.playEvent(sSound);
                                    sendRefCrewPacket(
                                            activity,
                                            sp,
                                            etPin.getText().toString().trim(),
                                            etRole.getText().toString().trim(),
                                            game,
                                            playClockSec[0],
                                            sLabel,
                                            tvCrewLive);
                                }
                            }));
            if (i == 0) {
                View spc = new View(activity);
                spc.setLayoutParams(new LinearLayout.LayoutParams(dp(activity, 8), 1));
                sigRow1.addView(spc);
            }
        }
        sigCard.addView(sigRow1);

        LinearLayout sigRow2 = new LinearLayout(activity);
        sigRow2.setOrientation(LinearLayout.HORIZONTAL);
        sigRow2.setPadding(0, dp(activity, 8), 0, 0);
        for (int i = 2; i < 4; i++) {
            final String sLabel = signals[i][0];
            final String sSound = signals[i][1];
            sigRow2.addView(
                    makePillBtn(
                            activity,
                            sLabel,
                            0xFF1D2B3D,
                            GOLD,
                            new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    if (soundEngine != null) {
                                        if ("tick".equals(sSound)) soundEngine.triggerTick();
                                        else soundEngine.playEvent(sSound);
                                    }
                                    sendRefCrewPacket(
                                            activity,
                                            sp,
                                            etPin.getText().toString().trim(),
                                            etRole.getText().toString().trim(),
                                            game,
                                            playClockSec[0],
                                            sLabel,
                                            tvCrewLive);
                                }
                            }));
            if (i == 2) {
                View spc = new View(activity);
                spc.setLayoutParams(new LinearLayout.LayoutParams(dp(activity, 8), 1));
                sigRow2.addView(spc);
            }
        }
        sigCard.addView(sigRow2);
        body.addView(sigCard);

        // Live 4-second poll while sheet is open
        final Runnable pollTask =
                new Runnable() {
                    @Override
                    public void run() {
                        if (!alive[0]) return;
                        final String pin = etPin.getText().toString().trim();
                        if (pin.length() == 6) {
                            IO_POOL.execute(
                                    new Runnable() {
                                        @Override
                                        public void run() {
                                            try {
                                                String raw =
                                                        httpGetString(
                                                                API_REF_CREW + "?pin=" + pin);
                                                JSONObject resp = new JSONObject(raw);
                                                final JSONObject room = resp.optJSONObject("room");
                                                if (room != null) {
                                                    MAIN_HANDLER.post(
                                                            new Runnable() {
                                                                @Override
                                                                public void run() {
                                                                    if (!alive[0]) return;
                                                                    int seq =
                                                                            room.optInt(
                                                                                    "signalSeq", 0);
                                                                    String sig =
                                                                            room.optString(
                                                                                    "lastSignal",
                                                                                    "");
                                                                    String by =
                                                                            room.optString(
                                                                                    "lastSignalBy",
                                                                                    "Crew");
                                                                    playClockSec[0] =
                                                                            room.optInt(
                                                                                    "playClockSeconds",
                                                                                    playClockSec[0]);
                                                                    tvPlayClock.setText(
                                                                            "Play Clock: "
                                                                                    + playClockSec[0]
                                                                                    + "s   •   Game Clock: "
                                                                                    + GameState
                                                                                            .formatClock(
                                                                                                    room.optInt(
                                                                                                            "clockSeconds",
                                                                                                            game.clockSeconds)));
                                                                    if (lastSeenSeq[0] >= 0
                                                                            && seq > lastSeenSeq[0]
                                                                            && !sig.isEmpty()) {
                                                                        if (soundEngine != null) {
                                                                            soundEngine.playEvent(
                                                                                    sig.contains(
                                                                                                    "FLAG")
                                                                                            ? "flag"
                                                                                            : "whistle");
                                                                        }
                                                                    }
                                                                    lastSeenSeq[0] = seq;
                                                                    tvCrewLive.setText(
                                                                            sig.isEmpty()
                                                                                    ? ("Crew PIN "
                                                                                            + pin
                                                                                            + " connected")
                                                                                    : ("LIVE SIGNAL: "
                                                                                            + sig
                                                                                            + " ("
                                                                                            + by
                                                                                            + ")"));
                                                                }
                                                            });
                                                }
                                            } catch (Exception ignored) {
                                            }
                                        }
                                    });
                        }
                        MAIN_HANDLER.postDelayed(this, 4000);
                    }
                };

        dlg.setOnDismissListener(
                new DialogInterface.OnDismissListener() {
                    @Override
                    public void onDismiss(DialogInterface dialog) {
                        alive[0] = false;
                    }
                });
        dlg.show();
        MAIN_HANDLER.postDelayed(pollTask, 600);
    }

    private static void sendRefCrewPacket(
            Activity activity,
            SharedPreferences sp,
            final String pin,
            final String role,
            GameState game,
            int playClockSeconds,
            final String signal,
            final TextView tvCrewLive) {
        if (pin.length() != 6) {
            Toast.makeText(activity, "Enter a 6-digit numeric Ref Crew PIN", Toast.LENGTH_SHORT)
                    .show();
            return;
        }
        sp.edit().putString(KEY_REF_PIN, pin).putString(KEY_REF_ROLE, role).apply();
        try {
            JSONObject body = new JSONObject();
            body.put("pin", pin);
            body.put("officialRole", role.isEmpty() ? "Head Referee" : role);
            body.put("awayName", game.awayName);
            body.put("homeName", game.homeName);
            body.put("awayScore", game.awayScore);
            body.put("homeScore", game.homeScore);
            body.put("period", game.period);
            body.put("clockSeconds", game.clockSeconds);
            body.put("playClockSeconds", playClockSeconds);
            body.put("down", game.down);
            body.put("yardsToGo", game.yardsToGo);
            body.put("ballOn", game.ballOn);
            body.put("possession", game.possession);
            if (signal != null && !signal.isEmpty()) {
                body.put("signal", signal);
            }
            postJsonWithDeadZoneQueue(
                    activity,
                    API_REF_CREW,
                    body,
                    "Ref Crew PIN " + pin,
                    new PostResultCallback() {
                        @Override
                        public void onComplete(
                                boolean deliveredNow,
                                boolean queuedOffline,
                                String responseOrError) {
                            tvCrewLive.setText(
                                    deliveredNow
                                            ? ("Synced to Crew PIN "
                                                    + pin
                                                    + (signal.isEmpty() ? "" : (" • " + signal)))
                                            : "Offline: Ref packet queued in Dead-Zone Sync");
                        }
                    });
        } catch (Exception ignored) {
        }
    }

    // =========================================================================
    // 5. CLUB / LEAGUE COMMISSIONER PORTAL (?league_hub=XXXXXX)
    // =========================================================================
    public static void showLeagueCommissionerPortalSheet(
            final Activity activity, final UiTheme theme, final GameState game) {
        final Dialog dlg =
                createV6BottomSheet(
                        activity,
                        theme,
                        "CLUB / LEAGUE COMMISSIONER PORTAL",
                        "Multi-team verified final box scores, live division standings & MVP leaderboard");
        final LinearLayout body = getBody(dlg);
        final SharedPreferences sp =
                activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);

        LinearLayout setupCard = makeCard(activity);
        setupCard.addView(
                makeText(
                        activity,
                        "LEAGUE HUB CODE (STARTS 100% EMPTY — ZERO FAKE TEAMS)",
                        13f,
                        GOLD,
                        true));
        String initCode = sp.getString(KEY_LEAGUE_ID, "");
        if (initCode.isEmpty()) {
            initCode = randomAlphaNum(6);
            sp.edit().putString(KEY_LEAGUE_ID, initCode).apply();
        }
        final EditText etHubCode =
                makeInput(activity, "6-Char League Hub Code", initCode, InputType.TYPE_CLASS_TEXT);
        final EditText etLeagueTitle =
                makeInput(
                        activity,
                        "League / Club Name (e.g. BAYFL 2026 9U)",
                        game.title,
                        InputType.TYPE_CLASS_TEXT);
        final EditText etMvp =
                makeInput(
                        activity,
                        "Optional Game MVP Name (for League MVP Board)",
                        "",
                        InputType.TYPE_CLASS_TEXT);
        final EditText etPin =
                makeInput(
                        activity,
                        "Optional Commissioner PIN",
                        sp.getString(KEY_LEAGUE_PIN, ""),
                        InputType.TYPE_CLASS_TEXT);
        for (EditText et : new EditText[] {etLeagueTitle, etMvp, etPin}) {
            LinearLayout.LayoutParams lp =
                    new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.topMargin = dp(activity, 6);
            et.setLayoutParams(lp);
        }
        setupCard.addView(etHubCode);
        setupCard.addView(etLeagueTitle);
        setupCard.addView(etMvp);
        setupCard.addView(etPin);

        final LinearLayout standingsHost = new LinearLayout(activity);
        standingsHost.setOrientation(LinearLayout.VERTICAL);

        final Runnable fetchHub =
                new Runnable() {
                    @Override
                    public void run() {
                        final String code =
                                etHubCode
                                        .getText()
                                        .toString()
                                        .trim()
                                        .toUpperCase(Locale.US)
                                        .replaceAll("[^A-Z0-9]", "");
                        if (code.length() < 4) return;
                        sp.edit().putString(KEY_LEAGUE_ID, code).apply();
                        IO_POOL.execute(
                                new Runnable() {
                                    @Override
                                    public void run() {
                                        try {
                                            String raw =
                                                    httpGetString(
                                                            API_LEAGUE_PORTAL + "?id=" + code);
                                            final JSONObject hub =
                                                    new JSONObject(raw).optJSONObject("hub");
                                            MAIN_HANDLER.post(
                                                    new Runnable() {
                                                        @Override
                                                        public void run() {
                                                            renderLeagueHubStandings(
                                                                    activity,
                                                                    standingsHost,
                                                                    code,
                                                                    hub);
                                                        }
                                                    });
                                        } catch (Exception e) {
                                            MAIN_HANDLER.post(
                                                    new Runnable() {
                                                        @Override
                                                        public void run() {
                                                            renderLeagueHubStandings(
                                                                    activity,
                                                                    standingsHost,
                                                                    code,
                                                                    null);
                                                        }
                                                    });
                                        }
                                    }
                                });
                    }
                };

        LinearLayout btnRow = new LinearLayout(activity);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);
        btnRow.setPadding(0, dp(activity, 10), 0, 0);
        btnRow.addView(
                makePillBtn(
                        activity,
                        "Submit Verified Game Score",
                        GOLD,
                        GOLD_DARK_FG,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                final String code =
                                        etHubCode
                                                .getText()
                                                .toString()
                                                .trim()
                                                .toUpperCase(Locale.US)
                                                .replaceAll("[^A-Z0-9]", "");
                                if (code.length() < 4) return;
                                sp.edit()
                                        .putString(KEY_LEAGUE_ID, code)
                                        .putString(
                                                KEY_LEAGUE_PIN, etPin.getText().toString().trim())
                                        .apply();
                                try {
                                    FootballRulesEngine.LevelSpec lvl =
                                            FootballRulesEngine.getLevelById(game.levelId);
                                    JSONObject req = new JSONObject();
                                    req.put("action", "submit_game");
                                    req.put("hubId", code);
                                    req.put(
                                            "commissionerPin",
                                            etPin.getText().toString().trim());
                                    req.put(
                                            "title",
                                            etLeagueTitle.getText().toString().trim());
                                    req.put(
                                            "divisionLabel",
                                            lvl != null ? lvl.shortName : game.levelId);
                                    JSONObject gm = new JSONObject();
                                    gm.put(
                                            "gameKey",
                                            game.awayName
                                                    + "_"
                                                    + game.homeName
                                                    + "_"
                                                    + new SimpleDateFormat(
                                                                    "yyyyMMdd", Locale.US)
                                                            .format(new Date()));
                                    gm.put("awayName", game.awayName);
                                    gm.put("homeName", game.homeName);
                                    gm.put("awayScore", game.awayScore);
                                    gm.put("homeScore", game.homeScore);
                                    gm.put("status", game.status);
                                    gm.put("mvpPlayer", etMvp.getText().toString().trim());
                                    req.put("game", gm);

                                    postJsonWithDeadZoneQueue(
                                            activity,
                                            API_LEAGUE_PORTAL,
                                            req,
                                            "League Hub " + code,
                                            new PostResultCallback() {
                                                @Override
                                                public void onComplete(
                                                        boolean deliveredNow,
                                                        boolean queuedOffline,
                                                        String responseOrError) {
                                                    Toast.makeText(
                                                                    activity,
                                                                    deliveredNow
                                                                            ? "Box score submitted to League Standings!"
                                                                            : "Offline: queued in Dead-Zone Sync",
                                                                    Toast.LENGTH_SHORT)
                                                            .show();
                                                    fetchHub.run();
                                                }
                                            });
                                } catch (Exception ignored) {
                                }
                            }
                        }));
        View spc = new View(activity);
        spc.setLayoutParams(new LinearLayout.LayoutParams(dp(activity, 8), 1));
        btnRow.addView(spc);
        btnRow.addView(
                makePillBtn(
                        activity,
                        "Refresh Hub",
                        0xFF1A2B3E,
                        SKY,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                fetchHub.run();
                            }
                        }));
        setupCard.addView(btnRow);
        body.addView(setupCard);
        body.addView(standingsHost);

        fetchHub.run();
        dlg.show();
    }

    private static void renderLeagueHubStandings(
            Activity activity, LinearLayout host, String code, JSONObject hub) {
        host.removeAllViews();
        String shareUrl = CLOUD_ORIGIN + "/?league_hub=" + code;

        LinearLayout qrCard = makeCard(activity);
        qrCard.setGravity(Gravity.CENTER_HORIZONTAL);
        qrCard.addView(
                makeText(
                        activity,
                        (hub != null ? hub.optString("title", "LEAGUE HUB") : "NEW LEAGUE HUB")
                                + " • CODE "
                                + code,
                        14f,
                        GOLD,
                        true));
        ImageView iv = new ImageView(activity);
        iv.setImageBitmap(
                QrCodeGenerator.renderQrBitmap(shareUrl, dp(activity, 160), 0xFF070B10, Color.WHITE));
        LinearLayout.LayoutParams qlp =
                new LinearLayout.LayoutParams(dp(activity, 160), dp(activity, 160));
        qlp.topMargin = dp(activity, 6);
        qlp.bottomMargin = dp(activity, 6);
        iv.setLayoutParams(qlp);
        qrCard.addView(iv);
        qrCard.addView(makeText(activity, shareUrl, 11.5f, SKY, false));
        host.addView(qrCard);

        LinearLayout stCard = makeCard(activity);
        stCard.addView(makeText(activity, "OFFICIAL VERIFIED STANDINGS", 14f, EMERALD, true));
        JSONArray standings = hub != null ? hub.optJSONArray("standings") : null;
        if (standings == null || standings.length() == 0) {
            stCard.addView(
                    makeText(
                            activity,
                            "0 verified games submitted to Hub "
                                    + code
                                    + " yet. Tap 'Submit Verified Game Score' above to post the first official box score.",
                            12.5f,
                            0xFFB8C7D9,
                            false));
        } else {
            for (int i = 0; i < standings.length(); i++) {
                JSONObject row = standings.optJSONObject(i);
                if (row == null) continue;
                int diff = row.optInt("diff", 0);
                String line =
                        (i + 1)
                                + ". "
                                + row.optString("team", "Team")
                                + "   "
                                + row.optInt("w", 0)
                                + "-"
                                + row.optInt("l", 0)
                                + "-"
                                + row.optInt("t", 0)
                                + "   (PF "
                                + row.optInt("pf", 0)
                                + " / PA "
                                + row.optInt("pa", 0)
                                + " / "
                                + (diff >= 0 ? "+" : "")
                                + diff
                                + ")";
                stCard.addView(makeText(activity, line, 13f, Color.WHITE, i == 0));
            }
        }
        host.addView(stCard);
    }

    // =========================================================================
    // 6. SMART HALFTIME LOCKER-ROOM ADJUSTMENT ASSISTANT (1ST-HALF SELF-SCOUT)
    // =========================================================================
    public static void showHalftimeAdjustmentSheet(
            final Activity activity,
            final UiTheme theme,
            final GameState game,
            final SidelineDatabaseHelper dbHelper) {
        final Dialog dlg =
                createV6BottomSheet(
                        activity,
                        theme,
                        "HALFTIME LOCKER-ROOM SELF-SCOUT",
                        "Real 1st-half tendencies, 2nd-half coin-toss possession & youth MPR / TD cap audit");
        final LinearLayout body = getBody(dlg);

        // 1. 2nd-Half Opening Possession Reminder
        String recvSide = game.getSecondHalfReceiver();
        String recvTeam = "away".equals(recvSide) ? game.awayName : game.homeName;
        LinearLayout possCard = makeCard(activity);
        possCard.addView(
                makeText(activity, "2ND-HALF OPENING KICKOFF / POSSESSION", 13.5f, GOLD, true));
        possCard.addView(
                makeText(
                        activity,
                        recvTeam.toUpperCase(Locale.US)
                                + " receives the 2nd-half opening possession (based on 1st-half opening receiver: "
                                + ("away".equals(game.openingReceiver)
                                        ? game.awayName
                                        : game.homeName)
                                + ").",
                        13f,
                        Color.WHITE,
                        false));
        body.addView(possCard);

        // 2. Real Logged Play & Penalty Breakdown
        int awayPlays = 0;
        int homePlays = 0;
        int penalties = 0;
        Map<String, Integer> playerTds = new LinkedHashMap<>();
        for (int i = 0; i < game.plays.size(); i++) {
            GameState.PlayEntry pe = game.plays.get(i);
            if ("away".equals(pe.side)) awayPlays++;
            else homePlays++;
            String lbl = pe.label == null ? "" : pe.label.toLowerCase(Locale.US);
            if (lbl.contains("penalty") || lbl.contains("flag")) {
                penalties++;
            }
            if (pe.points >= 6 && pe.player != null && !pe.player.trim().isEmpty()) {
                Integer prev = playerTds.get(pe.player.trim());
                playerTds.put(pe.player.trim(), (prev == null ? 0 : prev) + 1);
            }
        }

        LinearLayout scoutCard = makeCard(activity);
        scoutCard.addView(makeText(activity, "LOGGED SCORING & DISCIPLINE SPLIT", 13.5f, SKY, true));
        scoutCard.addView(
                makeText(
                        activity,
                        game.awayName
                                + ": "
                                + game.awayScore
                                + " pts ("
                                + awayPlays
                                + " logged events)   •   "
                                + game.homeName
                                + ": "
                                + game.homeScore
                                + " pts ("
                                + homePlays
                                + " logged events)",
                        13f,
                        Color.WHITE,
                        false));
        scoutCard.addView(
                makeText(
                        activity,
                        "Logged Penalties / Flags: "
                                + penalties
                                + "   •   Timeouts Remaining: "
                                + game.awayName
                                + " ("
                                + game.awayTimeouts
                                + ") / "
                                + game.homeName
                                + " ("
                                + game.homeTimeouts
                                + ")",
                        12.5f,
                        0xFFB8C7D9,
                        false));
        body.addView(scoutCard);

        // 3. Charted 2D Pass Spray & 7-Gap Run Efficiency (from Wave 12 prefs)
        LinearLayout ngsCard = makeCard(activity);
        ngsCard.addView(
                makeText(activity, "2D PASS ZONE & 7-GAP RUN EFFICIENCY", 13.5f, EMERALD, true));
        try {
            String rawNgs =
                    activity.getSharedPreferences(
                                    "sideline_wave12_flagship_v1", Context.MODE_PRIVATE)
                            .getString("ngs_spray_events_json", "[]");
            JSONArray ngsArr = new JSONArray(rawNgs);
            if (ngsArr.length() == 0) {
                ngsCard.addView(
                        makeText(
                                activity,
                                "0 pass zones or run gaps charted so far. Open '2D Spray & Run Gaps' in Command Center to chart live tendencies.",
                                12.5f,
                                0xFFB8C7D9,
                                false));
            } else {
                Map<String, Integer> laneYards = new LinkedHashMap<>();
                Map<String, Integer> laneTries = new LinkedHashMap<>();
                for (int i = 0; i < ngsArr.length(); i++) {
                    JSONObject ev = ngsArr.optJSONObject(i);
                    if (ev == null) continue;
                    String zone =
                            ev.optString("kind", "run")
                                    + ":"
                                    + ev.optString("zone", ev.optString("gap", "lane"));
                    int yds = ev.optInt("yards", 0);
                    laneYards.put(zone, (laneYards.containsKey(zone) ? laneYards.get(zone) : 0) + yds);
                    laneTries.put(zone, (laneTries.containsKey(zone) ? laneTries.get(zone) : 0) + 1);
                }
                String bestLane = "";
                double bestAvg = -999;
                for (Map.Entry<String, Integer> e : laneYards.entrySet()) {
                    int tries = laneTries.get(e.getKey());
                    double avg = e.getValue() / (double) Math.max(1, tries);
                    if (avg > bestAvg) {
                        bestAvg = avg;
                        bestLane = e.getKey() + " (" + String.format(Locale.US, "%.1f yd/play", avg) + ")";
                    }
                }
                ngsCard.addView(
                        makeText(
                                activity,
                                "Charted Snaps: "
                                        + ngsArr.length()
                                        + "   •   Highest-Yield Concept: "
                                        + bestLane,
                                13f,
                                Color.WHITE,
                                false));
            }
        } catch (Exception ignored) {
        }
        body.addView(ngsCard);

        // 4. Youth 6-Play MPR & BAYFL Flag 2-TD Cap Check
        LinearLayout mprCard = makeCard(activity);
        mprCard.addView(
                makeText(
                        activity,
                        "YOUTH 6-PLAY MPR & BAYFL TD CAP COMPLIANCE",
                        13.5f,
                        CRIMSON,
                        true));
        List<GameState.RosterPlayer> roster =
                dbHelper != null
                        ? dbHelper.listFamilyPlayers()
                        : new ArrayList<GameState.RosterPlayer>();
        int underSix = 0;
        StringBuilder underNames = new StringBuilder();
        for (int i = 0; i < roster.size(); i++) {
            GameState.RosterPlayer rp = roster.get(i);
            Integer sn = game.playerSnaps.get(rp.displayTag());
            int count = sn == null ? 0 : sn;
            if (count < 6) {
                underSix++;
                if (underNames.length() < 120) {
                    if (underNames.length() > 0) underNames.append(", ");
                    underNames.append(rp.displayTag()).append(" (").append(count).append("/6)");
                }
            }
        }
        if (roster.isEmpty()) {
            mprCard.addView(
                    makeText(
                            activity,
                            "No roster athletes loaded for MPR snap tracking.",
                            12.5f,
                            0xFFB8C7D9,
                            false));
        } else if (underSix == 0) {
            mprCard.addView(
                    makeText(
                            activity,
                            "All " + roster.size() + " roster athletes have met the 6-play MPR!",
                            12.5f,
                            EMERALD,
                            true));
        } else {
            mprCard.addView(
                    makeText(
                            activity,
                            underSix + " athlete(s) still need 2nd-half snaps: " + underNames,
                            12.5f,
                            GOLD,
                            false));
        }
        if ("bayfl_flag_5_7".equals(game.levelId) && !playerTds.isEmpty()) {
            mprCard.addView(
                    makeText(
                            activity,
                            "BAYFL 5-7U Flag 2-TD/Half Cap Tracker: " + playerTds.toString(),
                            12f,
                            SKY,
                            false));
        }
        body.addView(mprCard);
        dlg.show();
    }

    // =========================================================================
    // 7. FULL-SCREEN SIDELINE SIGNAL FLASH-CARD & WRISTBAND CODE-WORD ENCODER
    // =========================================================================
    public static void showSignalFlashEncoderSheet(
            final Activity activity, final UiTheme theme, final GameState game) {
        final Dialog dlg =
                createV6BottomSheet(
                        activity,
                        theme,
                        "SIDELINE SIGNAL FLASH & WRISTBAND ENCODER",
                        "3-digit wristband codes, 4-color college flash boards & QB legend PNG");
        final LinearLayout body = getBody(dlg);
        final SharedPreferences sp =
                activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);

        final Runnable render =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        JSONArray cards;
                        try {
                            cards = new JSONArray(sp.getString(KEY_SIGNAL_CARDS, "[]"));
                        } catch (Exception e) {
                            cards = new JSONArray();
                        }
                        if (cards.length() == 0) {
                            cards = defaultSignalCards();
                            sp.edit().putString(KEY_SIGNAL_CARDS, cards.toString()).apply();
                        }
                        final JSONArray activeCards = cards;
                        final Runnable self = this;

                        LinearLayout addCard = makeCard(activity);
                        addCard.addView(
                                makeText(
                                        activity,
                                        "ADD NO-HUDDLE WRISTBAND CODE",
                                        13.5f,
                                        GOLD,
                                        true));
                        final EditText etCode =
                                makeInput(
                                        activity,
                                        "3-Digit Code (e.g. 214)",
                                        String.valueOf(101 + activeCards.length() * 17),
                                        InputType.TYPE_CLASS_NUMBER);
                        final EditText etWord =
                                makeInput(
                                        activity,
                                        "Code Word (e.g. FALCON / NITRO)",
                                        "",
                                        InputType.TYPE_CLASS_TEXT);
                        final EditText etPlay =
                                makeInput(
                                        activity,
                                        "Play Concept (e.g. Trips Right Mesh Rail)",
                                        "",
                                        InputType.TYPE_CLASS_TEXT);
                        for (EditText et : new EditText[] {etWord, etPlay}) {
                            LinearLayout.LayoutParams lp =
                                    new LinearLayout.LayoutParams(
                                            ViewGroup.LayoutParams.MATCH_PARENT,
                                            ViewGroup.LayoutParams.WRAP_CONTENT);
                            lp.topMargin = dp(activity, 6);
                            et.setLayoutParams(lp);
                        }
                        addCard.addView(etCode);
                        addCard.addView(etWord);
                        addCard.addView(etPlay);

                        final String[] chosenColor = {"GOLD"};
                        LinearLayout colorRow = new LinearLayout(activity);
                        colorRow.setOrientation(LinearLayout.HORIZONTAL);
                        colorRow.setPadding(0, dp(activity, 8), 0, dp(activity, 8));
                        final String[][] colors = {
                            {"GOLD", "#FCC934"},
                            {"SKY", "#38BDF8"},
                            {"TURF", "#50E39A"},
                            {"CRIMSON", "#FF5C6C"}
                        };
                        for (int i = 0; i < colors.length; i++) {
                            final String cName = colors[i][0];
                            final int cInt = Color.parseColor(colors[i][1]);
                            TextView cBtn =
                                    makePillBtn(
                                            activity,
                                            cName,
                                            cInt,
                                            GOLD_DARK_FG,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    chosenColor[0] = cName;
                                                    Toast.makeText(
                                                                    activity,
                                                                    "Card color: " + cName,
                                                                    Toast.LENGTH_SHORT)
                                                            .show();
                                                }
                                            });
                            LinearLayout.LayoutParams clp =
                                    new LinearLayout.LayoutParams(
                                            ViewGroup.LayoutParams.WRAP_CONTENT,
                                            ViewGroup.LayoutParams.WRAP_CONTENT);
                            clp.rightMargin = dp(activity, 6);
                            cBtn.setLayoutParams(clp);
                            colorRow.addView(cBtn);
                        }
                        addCard.addView(colorRow);

                        LinearLayout actRow = new LinearLayout(activity);
                        actRow.setOrientation(LinearLayout.HORIZONTAL);
                        actRow.addView(
                                makePillBtn(
                                        activity,
                                        "Add Signal Card",
                                        GOLD,
                                        GOLD_DARK_FG,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                String play = etPlay.getText().toString().trim();
                                                if (play.isEmpty()) {
                                                    Toast.makeText(
                                                                    activity,
                                                                    "Enter a play concept name",
                                                                    Toast.LENGTH_SHORT)
                                                            .show();
                                                    return;
                                                }
                                                try {
                                                    JSONObject o = new JSONObject();
                                                    o.put(
                                                            "code",
                                                            etCode.getText().toString().trim());
                                                    o.put(
                                                            "word",
                                                            etWord.getText()
                                                                    .toString()
                                                                    .trim()
                                                                    .toUpperCase(Locale.US));
                                                    o.put("play", play);
                                                    o.put("color", chosenColor[0]);
                                                    activeCards.put(o);
                                                    sp.edit()
                                                            .putString(
                                                                    KEY_SIGNAL_CARDS,
                                                                    activeCards.toString())
                                                            .apply();
                                                    self.run();
                                                } catch (Exception ignored) {
                                                }
                                            }
                                        }));
                        View spc = new View(activity);
                        spc.setLayoutParams(new LinearLayout.LayoutParams(dp(activity, 8), 1));
                        actRow.addView(spc);
                        actRow.addView(
                                makePillBtn(
                                        activity,
                                        "Export QB Legend PNG",
                                        0xFF192B40,
                                        SKY,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                saveAndSharePng(
                                                        activity,
                                                        renderWristbandLegendBitmap(
                                                                game, activeCards),
                                                        "QB_Wristband_Legend",
                                                        "Sideline Signal Wristband Legend");
                                            }
                                        }));
                        addCard.addView(actRow);
                        body.addView(addCard);

                        for (int i = 0; i < activeCards.length(); i++) {
                            final JSONObject cardObj = activeCards.optJSONObject(i);
                            if (cardObj == null) continue;
                            final int cBg = resolveSignalColor(cardObj.optString("color", "GOLD"));
                            LinearLayout row = makeCard(activity);
                            row.setOrientation(LinearLayout.HORIZONTAL);
                            row.setGravity(Gravity.CENTER_VERTICAL);

                            LinearLayout left = new LinearLayout(activity);
                            left.setOrientation(LinearLayout.VERTICAL);
                            left.setLayoutParams(
                                    new LinearLayout.LayoutParams(
                                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                            left.addView(
                                    makeText(
                                            activity,
                                            "#"
                                                    + cardObj.optString("code", "101")
                                                    + " • "
                                                    + cardObj.optString("word", "SIGNAL")
                                                    + " ["
                                                    + cardObj.optString("color", "GOLD")
                                                    + "]",
                                            14.5f,
                                            cBg,
                                            true));
                            left.addView(
                                    makeText(
                                            activity,
                                            cardObj.optString("play", ""),
                                            12.5f,
                                            Color.WHITE,
                                            false));
                            row.addView(left);

                            row.addView(
                                    makePillBtn(
                                            activity,
                                            "FLASH BOARD",
                                            cBg,
                                            GOLD_DARK_FG,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    openFullScreenSignalFlashDialog(
                                                            activity, cardObj);
                                                }
                                            }));
                            body.addView(row);
                        }
                    }
                };
        render.run();
        dlg.show();
    }

    private static JSONArray defaultSignalCards() {
        JSONArray arr = new JSONArray();
        try {
            String[][] seeds = {
                {"118", "FALCON", "Trips Right Mesh Rail", "GOLD"},
                {"242", "NITRO", "Jet Sweep Left / Orbit RPO", "SKY"},
                {"375", "TITAN", "Bunch Flood Corner", "TURF"},
                {"490", "BLITZ", "Cover-3 Buzz Press", "CRIMSON"}
            };
            for (int i = 0; i < seeds.length; i++) {
                JSONObject o = new JSONObject();
                o.put("code", seeds[i][0]);
                o.put("word", seeds[i][1]);
                o.put("play", seeds[i][2]);
                o.put("color", seeds[i][3]);
                arr.put(o);
            }
        } catch (Exception ignored) {
        }
        return arr;
    }

    private static int resolveSignalColor(String name) {
        if ("SKY".equalsIgnoreCase(name)) return SKY;
        if ("TURF".equalsIgnoreCase(name)) return EMERALD;
        if ("CRIMSON".equalsIgnoreCase(name)) return CRIMSON;
        return GOLD;
    }

    private static void openFullScreenSignalFlashDialog(Activity activity, JSONObject cardObj) {
        final Dialog flash =
                new Dialog(activity, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        int bg = resolveSignalColor(cardObj.optString("color", "GOLD"));
        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setBackgroundColor(bg);
        root.setPadding(dp(activity, 20), dp(activity, 24), dp(activity, 20), dp(activity, 24));

        TextView tvWord = new TextView(activity);
        tvWord.setText(cardObj.optString("word", "SIGNAL"));
        tvWord.setTextColor(0xFF070B10);
        tvWord.setTextSize(TypedValue.COMPLEX_UNIT_SP, 44f);
        tvWord.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        tvWord.setGravity(Gravity.CENTER);
        root.addView(tvWord);

        TextView tvCode = new TextView(activity);
        tvCode.setText(cardObj.optString("code", "101"));
        tvCode.setTextColor(0xFF070B10);
        tvCode.setTextSize(TypedValue.COMPLEX_UNIT_SP, 128f);
        tvCode.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        tvCode.setGravity(Gravity.CENTER);
        root.addView(tvCode);

        TextView tvHint = new TextView(activity);
        tvHint.setText("TAP ANYWHERE TO CLOSE FLASH BOARD");
        tvHint.setTextColor(0xCC070B10);
        tvHint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        tvHint.setTypeface(Typeface.DEFAULT_BOLD);
        tvHint.setGravity(Gravity.CENTER);
        root.addView(tvHint);

        root.setOnClickListener(
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        flash.dismiss();
                    }
                });
        flash.setContentView(root);
        if (flash.getWindow() != null) {
            WindowManager.LayoutParams lp = flash.getWindow().getAttributes();
            lp.screenBrightness = 1.0f;
            flash.getWindow().setAttributes(lp);
        }
        flash.show();
    }

    private static Bitmap renderWristbandLegendBitmap(GameState game, JSONArray cards) {
        int W = 1080;
        int H = 1350;
        Bitmap bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        c.drawColor(0xFF070B10);
        p.setColor(GOLD);
        p.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        p.setTextSize(42f);
        c.drawText("QB NO-HUDDLE WRISTBAND LEGEND • " + game.title.toUpperCase(Locale.US), 64, 96, p);

        int max = Math.min(cards.length(), 12);
        for (int i = 0; i < max; i++) {
            JSONObject o = cards.optJSONObject(i);
            if (o == null) continue;
            float top = 140 + i * 96;
            int col = resolveSignalColor(o.optString("color", "GOLD"));
            p.setColor(0xFF131E2E);
            c.drawRoundRect(new RectF(64, top, W - 64, top + 82), 16, 16, p);
            p.setColor(col);
            c.drawRoundRect(new RectF(64, top, 250, top + 82), 16, 16, p);
            p.setColor(0xFF070B10);
            p.setTextSize(34f);
            c.drawText("#" + o.optString("code", "101"), 88, top + 54, p);
            p.setColor(col);
            p.setTextSize(28f);
            c.drawText(o.optString("word", ""), 276, top + 52, p);
            p.setColor(Color.WHITE);
            c.drawText(o.optString("play", ""), 470, top + 52, p);
        }
        return bmp;
    }

    // =========================================================================
    // 8. "TALE OF THE TAPE" HEAD-TO-HEAD PLAYER COMPARISON LAB
    // =========================================================================
    public static void showTaleOfTheTapeSheet(
            final Activity activity,
            final UiTheme theme,
            final GameState game,
            final SidelineDatabaseHelper dbHelper) {
        final Dialog dlg =
                createV6BottomSheet(
                        activity,
                        theme,
                        "\"TALE OF THE TAPE\" HEAD-TO-HEAD LAB",
                        "Compare Family Roster athletes (real Vault stats) or live ESPN NFL / NCAA players");
        final LinearLayout body = getBody(dlg);
        final List<GameState.RosterPlayer> roster =
                dbHelper != null
                        ? dbHelper.listFamilyPlayers()
                        : new ArrayList<GameState.RosterPlayer>();
        final int[] idxA = {0};
        final int[] idxB = {roster.size() > 1 ? 1 : 0};

        // Family Roster Comparison Card
        final LinearLayout familyHost = new LinearLayout(activity);
        familyHost.setOrientation(LinearLayout.VERTICAL);

        final Runnable renderFamily =
                new Runnable() {
                    @Override
                    public void run() {
                        familyHost.removeAllViews();
                        LinearLayout card = makeCard(activity);
                        card.addView(
                                makeText(
                                        activity,
                                        "1. FAMILY ROSTER HEAD-TO-HEAD (100% REAL SAVED STATS)",
                                        13.5f,
                                        GOLD,
                                        true));
                        if (roster.size() < 2) {
                            card.addView(
                                    makeText(
                                            activity,
                                            "Add at least 2 Family Roster athletes on the Roster tab to compare local career totals, or use Live ESPN Pro/College Search below.",
                                            12.5f,
                                            0xFFB8C7D9,
                                            false));
                            familyHost.addView(card);
                            return;
                        }
                        final GameState.RosterPlayer pA = roster.get(idxA[0]);
                        final GameState.RosterPlayer pB = roster.get(idxB[0]);
                        final Runnable self = this;

                        LinearLayout pickRow = new LinearLayout(activity);
                        pickRow.setOrientation(LinearLayout.HORIZONTAL);
                        pickRow.setPadding(0, dp(activity, 8), 0, dp(activity, 8));
                        pickRow.addView(
                                makePillBtn(
                                        activity,
                                        "A: " + pA.displayTag(),
                                        0xFF1A293C,
                                        SKY,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                idxA[0] = (idxA[0] + 1) % roster.size();
                                                self.run();
                                            }
                                        }));
                        View spc = new View(activity);
                        spc.setLayoutParams(new LinearLayout.LayoutParams(dp(activity, 8), 1));
                        pickRow.addView(spc);
                        pickRow.addView(
                                makePillBtn(
                                        activity,
                                        "B: " + pB.displayTag(),
                                        0xFF1A293C,
                                        EMERALD,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                idxB[0] = (idxB[0] + 1) % roster.size();
                                                self.run();
                                            }
                                        }));
                        card.addView(pickRow);

                        VaultCareerTotals tA = computeRealAthleteVaultTotals(game, dbHelper, pA);
                        VaultCareerTotals tB = computeRealAthleteVaultTotals(game, dbHelper, pB);
                        Wave6ProSuite.CombineRecord cA =
                                Wave6ProSuite.loadCombineRecord(activity, pA.displayTag());
                        Wave6ProSuite.CombineRecord cB =
                                Wave6ProSuite.loadCombineRecord(activity, pB.displayTag());

                        String[][] rows = {
                            {"Position", pA.position, pB.position},
                            {
                                "Games Logged",
                                String.valueOf(tA.gamesAppeared),
                                String.valueOf(tB.gamesAppeared)
                            },
                            {
                                "Plays Logged",
                                String.valueOf(tA.playsLogged),
                                String.valueOf(tB.playsLogged)
                            },
                            {
                                "Touchdowns",
                                String.valueOf(tA.touchdowns),
                                String.valueOf(tB.touchdowns)
                            },
                            {
                                "Total Points",
                                String.valueOf(tA.totalPoints),
                                String.valueOf(tB.totalPoints)
                            },
                            {
                                "40-Yd PR",
                                cA.fortyYdSec > 0f
                                        ? String.format(Locale.US, "%.2fs", cA.fortyYdSec)
                                        : "—",
                                cB.fortyYdSec > 0f
                                        ? String.format(Locale.US, "%.2fs", cB.fortyYdSec)
                                        : "—"
                            }
                        };
                        for (int i = 0; i < rows.length; i++) {
                            card.addView(
                                    makeText(
                                            activity,
                                            rows[i][1]
                                                    + "   ◀  "
                                                    + rows[i][0].toUpperCase(Locale.US)
                                                    + "  ▶   "
                                                    + rows[i][2],
                                            13f,
                                            Color.WHITE,
                                            i == 3 || i == 4));
                        }
                        familyHost.addView(card);
                    }
                };
        renderFamily.run();
        body.addView(familyHost);

        // Live ESPN NFL / NCAA D1-D3 Search Matchup
        LinearLayout espnCard = makeCard(activity);
        espnCard.addView(
                makeText(
                        activity,
                        "2. LIVE ESPN NFL & NCAA PLAYER MATCHUP SEARCH",
                        13.5f,
                        SKY,
                        true));
        final EditText etQ1 =
                makeInput(activity, "Athlete A (e.g. Lamar Jackson)", "", InputType.TYPE_CLASS_TEXT);
        final EditText etQ2 =
                makeInput(activity, "Athlete B (e.g. Josh Allen)", "", InputType.TYPE_CLASS_TEXT);
        LinearLayout.LayoutParams q2lp =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        q2lp.topMargin = dp(activity, 6);
        etQ2.setLayoutParams(q2lp);
        espnCard.addView(etQ1);
        espnCard.addView(etQ2);

        final TextView tvEspnResult =
                makeText(
                        activity,
                        "Enter any two NFL or College athletes and tap Compare Live.",
                        12.5f,
                        0xFFB8C7D9,
                        false);
        tvEspnResult.setPadding(0, dp(activity, 8), 0, dp(activity, 8));
        espnCard.addView(tvEspnResult);

        espnCard.addView(
                makePillBtn(
                        activity,
                        "Compare Live ESPN Athletes",
                        SKY,
                        GOLD_DARK_FG,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                final String a = etQ1.getText().toString().trim();
                                final String b = etQ2.getText().toString().trim();
                                if (a.isEmpty() || b.isEmpty()) return;
                                tvEspnResult.setText("Searching live ESPN athlete directory...");
                                IO_POOL.execute(
                                        new Runnable() {
                                            @Override
                                            public void run() {
                                                final String resA = searchEspnPlayerSummary(a);
                                                final String resB = searchEspnPlayerSummary(b);
                                                MAIN_HANDLER.post(
                                                        new Runnable() {
                                                            @Override
                                                            public void run() {
                                                                tvEspnResult.setText(
                                                                        "ATHLETE A: "
                                                                                + resA
                                                                                + "\n\nATHLETE B: "
                                                                                + resB);
                                                            }
                                                        });
                                            }
                                        });
                            }
                        }));
        body.addView(espnCard);
        dlg.show();
    }

    private static String searchEspnPlayerSummary(String query) {
        try {
            String url =
                    "https://site.web.api.espn.com/apis/common/v3/search?query="
                            + URLEncoder.encode(query, "UTF-8")
                            + "&limit=5&type=player";
            JSONObject root = new JSONObject(httpGetString(url));
            JSONArray items = root.optJSONArray("items");
            if (items == null || items.length() == 0) {
                return query + " (No live match found)";
            }
            for (int i = 0; i < items.length(); i++) {
                JSONObject it = items.optJSONObject(i);
                if (it == null) continue;
                if ("football".equalsIgnoreCase(it.optString("sport", "football"))) {
                    return it.optString("displayName", query)
                            + " • "
                            + it.optString("league", "").toUpperCase(Locale.US)
                            + " "
                            + it.optString("subtitle", "");
                }
            }
            JSONObject first = items.optJSONObject(0);
            return first.optString("displayName", query) + " • " + first.optString("subtitle", "");
        } catch (Exception e) {
            return query + " (Offline / unavailable)";
        }
    }

    // =========================================================================
    // 9. CDC HEADS UP CONCUSSION SCREENER & LIVE HEAT-INDEX HYDRATION ADVISOR
    // =========================================================================
    public static void showConcussionAndHeatSheet(final Activity activity, final UiTheme theme) {
        final Dialog dlg =
                createV6BottomSheet(
                        activity,
                        theme,
                        "CDC HEADS UP & HEAT-INDEX ADVISOR",
                        "9-point CDC concussion red-flag screener & NOAA Rothfusz hydration break guide");
        final LinearLayout body = getBody(dlg);

        // 1. CDC HEADS UP Screener
        LinearLayout cdcCard = makeCard(activity);
        cdcCard.addView(
                makeText(
                        activity,
                        "1. CDC HEADS UP SIDELINE CONCUSSION SCREENER",
                        14f,
                        CRIMSON,
                        true));
        final TextView tvCdcVerdict =
                makeText(
                        activity,
                        "0 signs checked — Check any observed symptom after a collision or fall.",
                        13f,
                        EMERALD,
                        true);
        tvCdcVerdict.setPadding(0, dp(activity, 6), 0, dp(activity, 6));
        cdcCard.addView(tvCdcVerdict);

        final String[] redFlags = {
            "RED FLAG (911): Loss of consciousness or unresponsiveness",
            "RED FLAG (911): One pupil larger than the other / convulsions",
            "RED FLAG (911): Neck/spine pain, numbness, tingling, or repeated vomiting",
            "RED FLAG (911): Worsening severe headache or slurred speech"
        };
        final String[] observableSigns = {
            "Appears dazed, stunned, or clumsy / balance problems",
            "Forgets play assignment, score, opponent, or events before/after hit",
            "Answers questions slowly or shows mood/behavior change",
            "Reports headache, 'pressure in head', nausea, or dizziness",
            "Reports blurry/double vision or sensitivity to stadium lights/noise"
        };

        final List<CheckBox> redBoxes = new ArrayList<>();
        final List<CheckBox> signBoxes = new ArrayList<>();

        View.OnClickListener evaluateCdc =
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        int reds = 0;
                        int signs = 0;
                        for (int i = 0; i < redBoxes.size(); i++) {
                            if (redBoxes.get(i).isChecked()) reds++;
                        }
                        for (int i = 0; i < signBoxes.size(); i++) {
                            if (signBoxes.get(i).isChecked()) signs++;
                        }
                        if (reds > 0) {
                            tvCdcVerdict.setTextColor(CRIMSON);
                            tvCdcVerdict.setText(
                                    "EMERGENCY 911 RED FLAG ("
                                            + reds
                                            + "): CALL EMS 911 IMMEDIATELY. Do NOT move athlete if neck/spine injury is suspected; keep helmet & pads on unless airway rescue requires.");
                        } else if (signs > 0) {
                            tvCdcVerdict.setTextColor(GOLD);
                            tvCdcVerdict.setText(
                                    "MANDATORY REMOVAL ("
                                            + signs
                                            + " sign"
                                            + (signs == 1 ? "" : "s")
                                            + "): REMOVE FROM PLAY IMMEDIATELY. No same-day return to play under CDC HEADS UP & state youth concussion laws without written medical clearance.");
                        } else {
                            tvCdcVerdict.setTextColor(EMERALD);
                            tvCdcVerdict.setText(
                                    "0 signs checked — Remember: 'When in doubt, sit them out.'");
                        }
                    }
                };

        for (int i = 0; i < redFlags.length; i++) {
            CheckBox cb = new CheckBox(activity);
            cb.setText(redFlags[i]);
            cb.setTextColor(0xFFFFB4BE);
            cb.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
            cb.setOnClickListener(evaluateCdc);
            redBoxes.add(cb);
            cdcCard.addView(cb);
        }
        for (int i = 0; i < observableSigns.length; i++) {
            CheckBox cb = new CheckBox(activity);
            cb.setText(observableSigns[i]);
            cb.setTextColor(Color.WHITE);
            cb.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
            cb.setOnClickListener(evaluateCdc);
            signBoxes.add(cb);
            cdcCard.addView(cb);
        }
        body.addView(cdcCard);

        // 2. NOAA Rothfusz Heat-Index & Hydration Break Calculator
        LinearLayout heatCard = makeCard(activity);
        heatCard.addView(
                makeText(
                        activity,
                        "2. NOAA HEAT-INDEX & HYDRATION WATER-BREAK ADVISOR",
                        14f,
                        GOLD,
                        true));
        final EditText etTemp =
                makeInput(activity, "Air Temp °F (e.g. 88)", "", InputType.TYPE_CLASS_NUMBER);
        final EditText etHum =
                makeInput(activity, "Relative Humidity % (e.g. 65)", "", InputType.TYPE_CLASS_NUMBER);
        LinearLayout.LayoutParams hlp =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hlp.topMargin = dp(activity, 6);
        etHum.setLayoutParams(hlp);
        heatCard.addView(etTemp);
        heatCard.addView(etHum);

        final TextView tvHeatResult =
                makeText(
                        activity,
                        "Enter sideline Temp °F & Humidity % (or fetch live stadium weather) to compute NOAA Heat Index.",
                        12.5f,
                        0xFFB8C7D9,
                        false);
        tvHeatResult.setPadding(0, dp(activity, 8), 0, dp(activity, 8));
        heatCard.addView(tvHeatResult);

        LinearLayout hBtns = new LinearLayout(activity);
        hBtns.setOrientation(LinearLayout.HORIZONTAL);
        hBtns.addView(
                makePillBtn(
                        activity,
                        "Compute Heat Index",
                        GOLD,
                        GOLD_DARK_FG,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                try {
                                    double t =
                                            Double.parseDouble(etTemp.getText().toString().trim());
                                    double rh =
                                            Double.parseDouble(etHum.getText().toString().trim());
                                    double hi = computeNoaaHeatIndexF(t, rh);
                                    tvHeatResult.setText(formatHeatGuidance(hi));
                                    tvHeatResult.setTextColor(
                                            hi >= 103 ? CRIMSON : hi >= 91 ? GOLD : EMERALD);
                                } catch (Exception e) {
                                    Toast.makeText(
                                                    activity,
                                                    "Enter numeric Temp °F and Humidity %",
                                                    Toast.LENGTH_SHORT)
                                            .show();
                                }
                            }
                        }));
        View spc = new View(activity);
        spc.setLayoutParams(new LinearLayout.LayoutParams(dp(activity, 8), 1));
        hBtns.addView(spc);
        hBtns.addView(
                makePillBtn(
                        activity,
                        "Fetch Live Weather (Bel Air MD / US)",
                        0xFF1A2B3F,
                        SKY,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                tvHeatResult.setText("Querying live NOAA/Open-Meteo sideline feed...");
                                IO_POOL.execute(
                                        new Runnable() {
                                            @Override
                                            public void run() {
                                                try {
                                                    String raw =
                                                            httpGetString(
                                                                    API_WEATHER
                                                                            + "?lat=39.5359&lon=-76.3483");
                                                    JSONObject w = new JSONObject(raw);
                                                    final int tf =
                                                            (int)
                                                                    Math.round(
                                                                            w.optDouble(
                                                                                    "temperatureF",
                                                                                    72));
                                                    final int rh =
                                                            (int)
                                                                    Math.round(
                                                                            w.optDouble(
                                                                                    "humidity",
                                                                                    50));
                                                    final double hi = computeNoaaHeatIndexF(tf, rh);
                                                    MAIN_HANDLER.post(
                                                            new Runnable() {
                                                                @Override
                                                                public void run() {
                                                                    etTemp.setText(
                                                                            String.valueOf(tf));
                                                                    etHum.setText(
                                                                            String.valueOf(rh));
                                                                    tvHeatResult.setText(
                                                                            formatHeatGuidance(hi));
                                                                    tvHeatResult.setTextColor(
                                                                            hi >= 103
                                                                                    ? CRIMSON
                                                                                    : hi >= 91
                                                                                            ? GOLD
                                                                                            : EMERALD);
                                                                }
                                                            });
                                                } catch (Exception e) {
                                                    MAIN_HANDLER.post(
                                                            new Runnable() {
                                                                @Override
                                                                public void run() {
                                                                    tvHeatResult.setText(
                                                                            "Live weather feed unreachable — use offline Temp °F & Humidity % inputs above.");
                                                                }
                                                            });
                                                }
                                            }
                                        });
                            }
                        }));
        heatCard.addView(hBtns);
        body.addView(heatCard);
        dlg.show();
    }

    private static double computeNoaaHeatIndexF(double t, double rh) {
        if (t < 80.0) return t;
        double hi =
                -42.379
                        + 2.04901523 * t
                        + 10.14333127 * rh
                        - 0.22475541 * t * rh
                        - 0.00683783 * t * t
                        - 0.05481717 * rh * rh
                        + 0.00122874 * t * t * rh
                        + 0.00085282 * t * rh * rh
                        - 0.00000199 * t * t * rh * rh;
        return Math.round(hi * 10.0) / 10.0;
    }

    private static String formatHeatGuidance(double hi) {
        if (hi >= 104.0) {
            return String.format(Locale.US, "HEAT INDEX %.1f°F — EXTREME DANGER: ", hi)
                    + "Suspend or postpone full-pad tackle competition; helmets/shoulder pads OFF, ice towels & cold-water immersion ready.";
        }
        if (hi >= 95.0) {
            return String.format(Locale.US, "HEAT INDEX %.1f°F — HIGH ALERT: ", hi)
                    + "Mandatory official hydration timeout every 10-12 minutes (mid-quarter); helmets OFF on sideline; unlimited water access.";
        }
        if (hi >= 85.0) {
            return String.format(Locale.US, "HEAT INDEX %.1f°F — CAUTION: ", hi)
                    + "Schedule mandatory hydration break every 15-20 minutes; monitor linemen & two-way athletes closely.";
        }
        return String.format(Locale.US, "HEAT INDEX %.1f°F — NORMAL SIDELINE CONDITIONS: ", hi)
                + "Standard quarter/half water breaks and unrestricted sideline hydration.";
    }

    // =========================================================================
    // 10. INDIVIDUAL ATHLETE POSTGAME "RIDE-HOME" STAT & LINEMAN RECOGNITION SLIP
    // =========================================================================
    public static void showRideHomePlayerSlipSheet(
            final Activity activity,
            final UiTheme theme,
            final GameState game,
            final SidelineDatabaseHelper dbHelper) {
        final Dialog dlg =
                createV6BottomSheet(
                        activity,
                        theme,
                        "POSTGAME \"RIDE-HOME\" ATHLETE & LINEMAN SLIP",
                        "Personalized 1080×1350 PNG & parent text slip for skill players, O-Line & defenders");
        final LinearLayout body = getBody(dlg);
        final List<GameState.RosterPlayer> roster =
                dbHelper != null
                        ? dbHelper.listFamilyPlayers()
                        : new ArrayList<GameState.RosterPlayer>();
        final int[] selIdx = {0};
        final String[] badge = {"TRENCH WARRIOR"};

        final Runnable render =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        LinearLayout card = makeCard(activity);
                        String defaultName = "";
                        String defaultPos = "OL / DL";
                        if (!roster.isEmpty()) {
                            GameState.RosterPlayer rp = roster.get(selIdx[0]);
                            defaultName = rp.displayTag();
                            defaultPos = rp.position;

                            HorizontalScrollView pScroll = new HorizontalScrollView(activity);
                            LinearLayout pRow = new LinearLayout(activity);
                            pRow.setOrientation(LinearLayout.HORIZONTAL);
                            pRow.setPadding(0, 0, 0, dp(activity, 8));
                            final Runnable self = this;
                            for (int i = 0; i < roster.size(); i++) {
                                final int idx = i;
                                boolean active = idx == selIdx[0];
                                TextView chip =
                                        makePillBtn(
                                                activity,
                                                roster.get(i).displayTag(),
                                                active ? GOLD : 0xFF172436,
                                                active ? GOLD_DARK_FG : Color.WHITE,
                                                new View.OnClickListener() {
                                                    @Override
                                                    public void onClick(View v) {
                                                        selIdx[0] = idx;
                                                        self.run();
                                                    }
                                                });
                                LinearLayout.LayoutParams lp =
                                        new LinearLayout.LayoutParams(
                                                ViewGroup.LayoutParams.WRAP_CONTENT,
                                                ViewGroup.LayoutParams.WRAP_CONTENT);
                                lp.rightMargin = dp(activity, 6);
                                chip.setLayoutParams(lp);
                                pRow.addView(chip);
                            }
                            pScroll.addView(pRow);
                            card.addView(pScroll);
                        }

                        // Compute real logged active-game plays/points/snaps for selected athlete
                        int gPlays = 0;
                        int gPts = 0;
                        int gTds = 0;
                        if (!defaultName.isEmpty()) {
                            String rawName =
                                    roster.get(selIdx[0]).name.trim().toLowerCase(Locale.US);
                            for (int i = 0; i < game.plays.size(); i++) {
                                GameState.PlayEntry pe = game.plays.get(i);
                                if (pe.player != null
                                        && pe.player.toLowerCase(Locale.US).contains(rawName)) {
                                    gPlays++;
                                    gPts += Math.max(0, pe.points);
                                    if (pe.points >= 6) gTds++;
                                }
                            }
                        }
                        Integer snapObj = game.playerSnaps.get(defaultName);
                        final int realSnaps = snapObj == null ? 0 : snapObj;
                        final int finalPlays = gPlays;
                        final int finalPts = gPts;
                        final int finalTds = gTds;

                        final EditText etName =
                                makeInput(
                                        activity,
                                        "Athlete Name & Jersey (e.g. Mason #72)",
                                        defaultName,
                                        InputType.TYPE_CLASS_TEXT);
                        final EditText etPos =
                                makeInput(
                                        activity,
                                        "Position (e.g. LT / NG / WR)",
                                        defaultPos,
                                        InputType.TYPE_CLASS_TEXT);
                        final EditText etBlocks =
                                makeInput(
                                        activity,
                                        "Verified Pancake Blocks / Key Stops / Flag Pulls (optional)",
                                        "",
                                        InputType.TYPE_CLASS_NUMBER);
                        final EditText etNote =
                                makeInput(
                                        activity,
                                        "Coach Ride-Home Shoutout Note",
                                        "",
                                        InputType.TYPE_CLASS_TEXT);
                        for (EditText et : new EditText[] {etPos, etBlocks, etNote}) {
                            LinearLayout.LayoutParams lp =
                                    new LinearLayout.LayoutParams(
                                            ViewGroup.LayoutParams.MATCH_PARENT,
                                            ViewGroup.LayoutParams.WRAP_CONTENT);
                            lp.topMargin = dp(activity, 6);
                            et.setLayoutParams(lp);
                        }
                        card.addView(etName);
                        card.addView(etPos);
                        card.addView(etBlocks);
                        card.addView(etNote);

                        card.addView(
                                makeText(
                                        activity,
                                        "Real Logged Game Totals: "
                                                + finalPlays
                                                + " plays • "
                                                + finalTds
                                                + " TDs • "
                                                + finalPts
                                                + " pts • "
                                                + realSnaps
                                                + " snaps",
                                        12.5f,
                                        EMERALD,
                                        false));

                        HorizontalScrollView bScroll = new HorizontalScrollView(activity);
                        LinearLayout bRow = new LinearLayout(activity);
                        bRow.setOrientation(LinearLayout.HORIZONTAL);
                        bRow.setPadding(0, dp(activity, 8), 0, dp(activity, 8));
                        final String[] badges = {
                            "TRENCH WARRIOR",
                            "LOCKDOWN DEFENDER",
                            "CLUTCH PLAYMAKER",
                            "6-PLAY IRONMAN",
                            "TEAM CAPTAIN"
                        };
                        for (int i = 0; i < badges.length; i++) {
                            final String bName = badges[i];
                            TextView chip =
                                    makePillBtn(
                                            activity,
                                            bName,
                                            bName.equals(badge[0]) ? GOLD : 0xFF1A283A,
                                            bName.equals(badge[0]) ? GOLD_DARK_FG : Color.WHITE,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    badge[0] = bName;
                                                    Toast.makeText(
                                                                    activity,
                                                                    "Badge: " + bName,
                                                                    Toast.LENGTH_SHORT)
                                                            .show();
                                                }
                                            });
                            LinearLayout.LayoutParams lp =
                                    new LinearLayout.LayoutParams(
                                            ViewGroup.LayoutParams.WRAP_CONTENT,
                                            ViewGroup.LayoutParams.WRAP_CONTENT);
                            lp.rightMargin = dp(activity, 6);
                            chip.setLayoutParams(lp);
                            bRow.addView(chip);
                        }
                        bScroll.addView(bRow);
                        card.addView(bScroll);

                        LinearLayout actions = new LinearLayout(activity);
                        actions.setOrientation(LinearLayout.HORIZONTAL);
                        actions.addView(
                                makePillBtn(
                                        activity,
                                        "Export 1080×1350 PNG",
                                        GOLD,
                                        GOLD_DARK_FG,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                String nm = etName.getText().toString().trim();
                                                if (nm.isEmpty()) nm = "Sideline Athlete";
                                                Bitmap bmp =
                                                        renderRideHomeSlipBitmap(
                                                                game,
                                                                nm,
                                                                etPos.getText().toString().trim(),
                                                                badge[0],
                                                                finalPlays,
                                                                finalTds,
                                                                finalPts,
                                                                realSnaps,
                                                                etBlocks.getText()
                                                                        .toString()
                                                                        .trim(),
                                                                etNote.getText().toString().trim());
                                                saveAndSharePng(
                                                        activity,
                                                        bmp,
                                                        "RideHomeSlip",
                                                        nm + " Ride-Home Game Slip");
                                            }
                                        }));
                        View spc = new View(activity);
                        spc.setLayoutParams(new LinearLayout.LayoutParams(dp(activity, 8), 1));
                        actions.addView(spc);
                        actions.addView(
                                makePillBtn(
                                        activity,
                                        "Text Parent Slip",
                                        0xFF1A2C40,
                                        SKY,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                String nm = etName.getText().toString().trim();
                                                if (nm.isEmpty()) nm = "Athlete";
                                                String blk = etBlocks.getText().toString().trim();
                                                String msg =
                                                        "SIDELINE FAMILY RIDE-HOME SLIP\n"
                                                                + nm
                                                                + " ("
                                                                + etPos.getText().toString().trim()
                                                                + ") • "
                                                                + badge[0]
                                                                + "\nGame: "
                                                                + game.awayName
                                                                + " "
                                                                + game.awayScore
                                                                + " - "
                                                                + game.homeName
                                                                + " "
                                                                + game.homeScore
                                                                + "\nLogged Plays: "
                                                                + finalPlays
                                                                + " | TDs: "
                                                                + finalTds
                                                                + " | Pts: "
                                                                + finalPts
                                                                + " | Snaps: "
                                                                + realSnaps
                                                                + (blk.isEmpty()
                                                                        ? ""
                                                                        : (" | Key Blocks/Stops: "
                                                                                + blk))
                                                                + (etNote.getText()
                                                                                .toString()
                                                                                .trim()
                                                                                .isEmpty()
                                                                        ? ""
                                                                        : ("\nCoach Note: "
                                                                                + etNote.getText()
                                                                                        .toString()
                                                                                        .trim()));
                                                Intent send = new Intent(Intent.ACTION_SEND);
                                                send.setType("text/plain");
                                                send.putExtra(Intent.EXTRA_TEXT, msg);
                                                activity.startActivity(
                                                        Intent.createChooser(
                                                                send, "Text Ride-Home Slip"));
                                            }
                                        }));
                        card.addView(actions);
                        body.addView(card);
                    }
                };
        render.run();
        dlg.show();
    }

    private static Bitmap renderRideHomeSlipBitmap(
            GameState g,
            String athleteName,
            String pos,
            String badge,
            int plays,
            int tds,
            int pts,
            int snaps,
            String blocksOrStops,
            String coachNote) {
        int W = 1080;
        int H = 1350;
        Bitmap bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        c.drawColor(0xFF070B10);
        p.setColor(0xFF101926);
        c.drawRoundRect(new RectF(48, 48, W - 48, H - 48), 38, 38, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(5f);
        p.setColor(EMERALD);
        c.drawRoundRect(new RectF(48, 48, W - 48, H - 48), 38, 38, p);
        p.setStyle(Paint.Style.FILL);

        p.setColor(GOLD);
        p.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        c.drawRoundRect(new RectF(88, 96, 520, 154), 16, 16, p);
        p.setColor(GOLD_DARK_FG);
        p.setTextSize(30f);
        c.drawText(badge, 112, 136, p);

        p.setColor(Color.WHITE);
        p.setTextSize(68f);
        c.drawText(athleteName.toUpperCase(Locale.US), 88, 246, p);
        p.setColor(SKY);
        p.setTextSize(34f);
        c.drawText(
                pos
                        + "  •  "
                        + g.awayName.toUpperCase(Locale.US)
                        + " "
                        + g.awayScore
                        + " - "
                        + g.homeName.toUpperCase(Locale.US)
                        + " "
                        + g.homeScore,
                88,
                302,
                p);

        String[][] metrics = {
            {"SNAPS PLAYED", String.valueOf(snaps)},
            {"KEY BLOCKS / STOPS", blocksOrStops.isEmpty() ? "—" : blocksOrStops},
            {"HIGHLIGHT PLAYS", String.valueOf(plays)},
            {"TDS / POINTS", tds + " TD / " + pts + " PTS"}
        };
        for (int i = 0; i < metrics.length; i++) {
            int col = i % 2;
            int row = i / 2;
            float left = 88 + col * 462;
            float top = 370 + row * 225;
            p.setColor(0xFF162336);
            c.drawRoundRect(new RectF(left, top, left + 440, top + 195), 24, 24, p);
            p.setColor(0xFF94A3B8);
            p.setTextSize(25f);
            c.drawText(metrics[i][0], left + 28, top + 56, p);
            p.setColor(Color.WHITE);
            p.setTextSize(54f);
            c.drawText(metrics[i][1], left + 28, top + 142, p);
        }

        if (!coachNote.isEmpty()) {
            p.setColor(GOLD);
            p.setTextSize(28f);
            c.drawText("COACH SHOUTOUT:", 88, 915, p);
            p.setColor(Color.WHITE);
            p.setTextSize(34f);
            c.drawText("\"" + coachNote + "\"", 88, 970, p);
        }

        p.setColor(0xFF64748B);
        p.setTextSize(25f);
        c.drawText("SIDELINE FAMILY V6.0 • POSTGAME RIDE-HOME RECOGNITION SLIP", 88, H - 100, p);
        return bmp;
    }

    private static String randomAlphaNum(int len) {
        String chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
        Random rnd = new Random();
        StringBuilder sb = new StringBuilder(len);
        for (int i = 0; i < len; i++) {
            sb.append(chars.charAt(rnd.nextInt(chars.length())));
        }
        return sb.toString();
    }
}
