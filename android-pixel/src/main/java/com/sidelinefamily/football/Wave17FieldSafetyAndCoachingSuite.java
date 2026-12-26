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
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.MediaStore;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Sideline Family V7.3 (Wave 17) — Native Android 18 Suite for Google Pixel:
 * 1. Live Lightning & 30-Minute Delay Countdown Timer (NFHS / NCAA / BAYFL 30-Min Reset Rule + Parent Alert)
 * 2. Quarterback Progression & Pocket-Time Stopwatch (0.01s Snap-to-Throw Timer + Flag 7.00s Buffer)
 * 3. Interactive Coin-Toss Ceremony, Deferral & Goal-Direction Referee Log (Locks 1H & 2H Possession)
 * 4. Defensive Front & Blitz Pressure Designer (4-3, 3-4, Nickel, 46 Bear, Flag 7-Yd Rush + BAYFL Blitz Guard + PNG)
 * 5. Postgame Coach's Helmet-Sticker / Pride-Decal Tracker (Real Earned Decals + 1080x1350 Leaderboard PNG)
 * 6. Multi-Game Tiebreaker & Point-Differential Cap Calculator (Separated into Sections by Organization)
 * 7. Tailgate & Team-Meal Potluck Sign-Up Board (5 Separated Stations + Allergy-Safe Tags + PNG, 0 Calendar Spam)
 * Strictly zero artificial/pre-populated numbers or automatic Google Calendar writes.
 */
public final class Wave17FieldSafetyAndCoachingSuite {

    public interface WeatherDelayCallback {
        void onPauseGameClockForWeather();
    }

    public interface CoinTossApplyCallback {
        void onApplyCoinToss(
                String winnerSide, boolean deferred, String openingReceiver, String defendGoal);
    }

    private static final String PREFS_NAME = "sideline_v73_wave17_suite_v1";
    private static final String KEY_LIGHTNING = "lightning_delay_json";
    private static final String KEY_QB_REPS = "qb_pocket_reps_json";
    private static final String KEY_COIN_TOSS = "coin_toss_ceremony_json";
    private static final String KEY_DEF_CALLS = "def_blitz_playbook_json";
    private static final String KEY_HELMET_DECALS = "helmet_pride_decals_json";
    private static final String KEY_TIEBREAKER_CAP = "tiebreaker_point_cap";
    private static final String KEY_POTLUCK = "tailgate_potluck_json";

    private static final int GOLD = 0xFFFCC934;
    private static final int GOLD_DARK_FG = 0xFF10161E;
    private static final int EMERALD = 0xFF50E39A;
    private static final int CRIMSON = 0xFFFF5C6C;
    private static final int SKY = 0xFF38BDF8;
    private static final int PURPLE = 0xFFC084FC;
    private static final int ORANGE = 0xFFFB923C;
    private static final int DEEP_SURFACE = 0xFF070B10;
    private static final int CARD_SURFACE = 0xFF0F1722;

    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());

    private Wave17FieldSafetyAndCoachingSuite() {}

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
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.2f);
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

    private static Dialog createV73Sheet(
            Activity activity, String title, String subtitle, LinearLayout bodyOut) {
        final Dialog dlg = new Dialog(activity);
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);

        LinearLayout outer = new LinearLayout(activity);
        outer.setOrientation(LinearLayout.VERTICAL);
        outer.setPadding(dp(activity, 18), dp(activity, 16), dp(activity, 18), dp(activity, 20));
        outer.setBackground(roundedBg(DEEP_SURFACE, 0x35FCC934, dp(activity, 1), dp(activity, 24)));

        LinearLayout hdr = new LinearLayout(activity);
        hdr.setOrientation(LinearLayout.HORIZONTAL);
        hdr.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout titles = new LinearLayout(activity);
        titles.setOrientation(LinearLayout.VERTICAL);
        TextView tvTitle = new TextView(activity);
        tvTitle.setText(title);
        tvTitle.setTextColor(Color.WHITE);
        tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17.5f);
        tvTitle.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        titles.addView(tvTitle);

        TextView tvSub = new TextView(activity);
        tvSub.setText(subtitle);
        tvSub.setTextColor(GOLD);
        tvSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.2f);
        tvSub.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        titles.addView(tvSub);
        hdr.addView(titles, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        hdr.addView(
                makePillBtn(
                        activity,
                        "Done",
                        0xFF1A2535,
                        Color.WHITE,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                dlg.dismiss();
                            }
                        }));
        outer.addView(hdr);

        View divider = new View(activity);
        divider.setBackgroundColor(0x22FFFFFF);
        LinearLayout.LayoutParams divLp =
                new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(activity, 1));
        divLp.topMargin = dp(activity, 12);
        divLp.bottomMargin = dp(activity, 12);
        outer.addView(divider, divLp);

        ScrollView sv = new ScrollView(activity);
        sv.setVerticalScrollBarEnabled(false);
        bodyOut.setOrientation(LinearLayout.VERTICAL);
        sv.addView(bodyOut);
        outer.addView(
                sv,
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        dlg.setContentView(outer);
        if (dlg.getWindow() != null) {
            dlg.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            int width = (int) (activity.getResources().getDisplayMetrics().widthPixels * 0.95f);
            dlg.getWindow().setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
        return dlg;
    }

    private static void saveAndShareBitmapPng(
            Activity activity, Bitmap bmp, String filePrefix, String shareTitle) {
        try {
            ContentResolver resolver = activity.getContentResolver();
            ContentValues cv = new ContentValues();
            String filename = filePrefix + "_" + System.currentTimeMillis() + ".png";
            cv.put(MediaStore.Images.Media.DISPLAY_NAME, filename);
            cv.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
            if (Build.VERSION.SDK_INT >= 29) {
                cv.put(
                        MediaStore.Images.Media.RELATIVE_PATH,
                        Environment.DIRECTORY_PICTURES + "/SidelineFamily");
            }
            Uri uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, cv);
            if (uri != null) {
                OutputStream os = resolver.openOutputStream(uri);
                if (os != null) {
                    bmp.compress(Bitmap.CompressFormat.PNG, 100, os);
                    os.flush();
                    os.close();
                }
                Toast.makeText(activity, "Saved PNG to Pictures/SidelineFamily!", Toast.LENGTH_SHORT)
                        .show();
                Intent share = new Intent(Intent.ACTION_SEND);
                share.setType("image/png");
                share.putExtra(Intent.EXTRA_STREAM, uri);
                share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                activity.startActivity(Intent.createChooser(share, shareTitle));
            }
        } catch (Exception e) {
            Toast.makeText(activity, "PNG export error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private static String fmtMmSs(long remMs) {
        long sec = Math.max(0L, (remMs + 999L) / 1000L);
        long m = sec / 60L;
        long s = sec % 60L;
        return String.format(Locale.US, "%02d:%02d", m, s);
    }

    // =========================================================================
    // 1. LIVE LIGHTNING & 30-MINUTE DELAY COUNTDOWN TIMER (NFHS / NCAA / BAYFL)
    // =========================================================================
    public static void showLightningDelayTimerSheet(
            final Activity activity,
            final UiTheme theme,
            final GameState game,
            final WeatherDelayCallback callback) {
        final SharedPreferences prefs = activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        JSONObject parsed;
        try {
            parsed = new JSONObject(prefs.getString(KEY_LIGHTNING, "{}"));
        } catch (Exception e) {
            parsed = new JSONObject();
        }
        final JSONObject st = parsed;

        final LinearLayout body = new LinearLayout(activity);
        final Dialog dlg =
                createV73Sheet(
                        activity,
                        "Lightning & 30-Minute Delay Timer",
                        "Mandatory NFHS / NCAA / BAYFL 30:00 Safety Reset & Parent Alert",
                        body);

        final Runnable[] tickRef = new Runnable[1];
        dlg.setOnDismissListener(
                new DialogInterface.OnDismissListener() {
                    @Override
                    public void onDismiss(DialogInterface dialog) {
                        if (tickRef[0] != null) MAIN_HANDLER.removeCallbacks(tickRef[0]);
                    }
                });

        final Runnable render =
                new Runnable() {
                    @Override
                    public void run() {
                        if (tickRef[0] != null) MAIN_HANDLER.removeCallbacks(tickRef[0]);
                        body.removeAllViews();
                        final Runnable self = this;

                        final long endMs = st.optLong("endEpochMs", 0L);
                        final int strikes = st.optInt("strikeCount", 0);
                        final String lastStamp = st.optString("lastStrikeLabel", "None");
                        final String note =
                                st.optString(
                                        "shelterNote",
                                        "Bleachers & turf cleared — families waiting in vehicles");

                        long now = System.currentTimeMillis();
                        long remMs = endMs > now ? (endMs - now) : 0L;
                        boolean active = endMs > now;
                        boolean cleared = endMs > 0L && remMs == 0L;
                        final String allClearClock =
                                endMs > 0L
                                        ? new SimpleDateFormat("h:mm a", Locale.US)
                                                .format(new Date(endMs))
                                        : "—";

                        LinearLayout hero = new LinearLayout(activity);
                        hero.setOrientation(LinearLayout.VERTICAL);
                        hero.setGravity(Gravity.CENTER_HORIZONTAL);
                        hero.setPadding(
                                dp(activity, 14), dp(activity, 14), dp(activity, 14), dp(activity, 14));
                        hero.setBackground(
                                roundedBg(
                                        active ? 0xFF2B1319 : (cleared ? 0xFF0E291F : CARD_SURFACE),
                                        active ? CRIMSON : (cleared ? EMERALD : GOLD),
                                        dp(activity, 2),
                                        dp(activity, 16)));

                        TextView tvK = new TextView(activity);
                        tvK.setText("MANDATORY 30-MINUTE LIGHTNING & THUNDER RESET");
                        tvK.setTextColor(GOLD);
                        tvK.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
                        tvK.setTypeface(Typeface.DEFAULT_BOLD);
                        tvK.setGravity(Gravity.CENTER);
                        hero.addView(tvK);

                        final TextView tvClock = new TextView(activity);
                        tvClock.setText(
                                active
                                        ? fmtMmSs(remMs)
                                        : (cleared ? "00:00 • ALL CLEAR" : "30:00 READY"));
                        tvClock.setTextColor(active ? CRIMSON : (cleared ? EMERALD : Color.WHITE));
                        tvClock.setTextSize(TypedValue.COMPLEX_UNIT_SP, 34f);
                        tvClock.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
                        tvClock.setGravity(Gravity.CENTER);
                        hero.addView(tvClock);

                        TextView tvMeta = new TextView(activity);
                        tvMeta.setText(
                                "Flashes Logged: "
                                        + strikes
                                        + "  •  Last: "
                                        + lastStamp
                                        + "  •  Est. Clear: "
                                        + allClearClock);
                        tvMeta.setTextColor(0xFFCBD5E1);
                        tvMeta.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.6f);
                        tvMeta.setGravity(Gravity.CENTER);
                        hero.addView(tvMeta);
                        body.addView(hero);

                        final EditText etNote =
                                makeInput(
                                        activity,
                                        "Shelter location / parent instructions",
                                        note,
                                        InputType.TYPE_CLASS_TEXT);
                        LinearLayout.LayoutParams nLp =
                                new LinearLayout.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.WRAP_CONTENT);
                        nLp.topMargin = dp(activity, 12);
                        nLp.bottomMargin = dp(activity, 10);
                        body.addView(etNote, nLp);

                        LinearLayout btnRow = new LinearLayout(activity);
                        btnRow.setOrientation(LinearLayout.HORIZONTAL);

                        TextView btnStrike =
                                makePillBtn(
                                        activity,
                                        "⚡ Lightning / Thunder (+Reset 30:00)",
                                        CRIMSON,
                                        Color.WHITE,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                try {
                                                    String stamp =
                                                            new SimpleDateFormat(
                                                                            "h:mm a", Locale.US)
                                                                    .format(new Date());
                                                    st.put(
                                                            "endEpochMs",
                                                            System.currentTimeMillis()
                                                                    + 30L * 60L * 1000L);
                                                    st.put(
                                                            "strikeCount",
                                                            st.optInt("strikeCount", 0) + 1);
                                                    st.put("lastStrikeLabel", stamp);
                                                    st.put(
                                                            "shelterNote",
                                                            etNote.getText().toString().trim());
                                                    prefs.edit()
                                                            .putString(
                                                                    KEY_LIGHTNING, st.toString())
                                                            .apply();
                                                    if (callback != null) {
                                                        callback.onPauseGameClockForWeather();
                                                    }
                                                    self.run();
                                                } catch (Exception ignored) {
                                                }
                                            }
                                        });
                        LinearLayout.LayoutParams sLp =
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.8f);
                        sLp.rightMargin = dp(activity, 8);
                        btnRow.addView(btnStrike, sLp);

                        TextView btnClear =
                                makePillBtn(
                                        activity,
                                        "Clear",
                                        0xFF1A2535,
                                        Color.WHITE,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                prefs.edit().remove(KEY_LIGHTNING).apply();
                                                try {
                                                    st.put("endEpochMs", 0L);
                                                    st.put("strikeCount", 0);
                                                    st.put("lastStrikeLabel", "None");
                                                } catch (Exception ignored) {
                                                }
                                                self.run();
                                            }
                                        });
                        btnRow.addView(
                                btnClear,
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.8f));
                        body.addView(btnRow);

                        TextView btnSms =
                                makePillBtn(
                                        activity,
                                        "Share Parent Weather-Delay Update",
                                        0xFF142435,
                                        SKY,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                String shelter =
                                                        etNote.getText().toString().trim();
                                                try {
                                                    st.put("shelterNote", shelter);
                                                    prefs.edit()
                                                            .putString(
                                                                    KEY_LIGHTNING, st.toString())
                                                            .apply();
                                                } catch (Exception ignored) {
                                                }
                                                long left =
                                                        st.optLong("endEpochMs", 0L)
                                                                - System.currentTimeMillis();
                                                String remTxt =
                                                        left > 0
                                                                ? (fmtMmSs(left) + " remaining")
                                                                : "All Clear";
                                                String msg =
                                                        "WEATHER DELAY UPDATE ("
                                                                + (game != null
                                                                        ? (game.awayName
                                                                                + " @ "
                                                                                + game.homeName)
                                                                        : "Gameday")
                                                                + "): 30-Min Lightning Protocol ("
                                                                + remTxt
                                                                + ", Est. All-Clear "
                                                                + allClearClock
                                                                + "). Score: "
                                                                + (game != null
                                                                        ? (game.awayName
                                                                                + " "
                                                                                + game.awayScore
                                                                                + " - "
                                                                                + game.homeScore
                                                                                + " "
                                                                                + game.homeName)
                                                                        : "0-0")
                                                                + ". "
                                                                + shelter;
                                                Intent send = new Intent(Intent.ACTION_SEND);
                                                send.setType("text/plain");
                                                send.putExtra(Intent.EXTRA_TEXT, msg);
                                                activity.startActivity(
                                                        Intent.createChooser(
                                                                send,
                                                                "Share Parent Weather-Delay Alert"));
                                            }
                                        });
                        LinearLayout.LayoutParams shLp =
                                new LinearLayout.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.WRAP_CONTENT);
                        shLp.topMargin = dp(activity, 10);
                        body.addView(btnSms, shLp);

                        if (active) {
                            tickRef[0] =
                                    new Runnable() {
                                        @Override
                                        public void run() {
                                            long left = endMs - System.currentTimeMillis();
                                            if (left <= 0L) {
                                                self.run();
                                            } else {
                                                tvClock.setText(fmtMmSs(left));
                                                MAIN_HANDLER.postDelayed(this, 1000L);
                                            }
                                        }
                                    };
                            MAIN_HANDLER.postDelayed(tickRef[0], 1000L);
                        }
                    }
                };
        render.run();
        dlg.show();
    }

    // =========================================================================
    // 2. QUARTERBACK PROGRESSION & POCKET-TIME STOPWATCH (SNAP-TO-THROW)
    // =========================================================================
    public static void showQbPocketStopwatchSheet(
            final Activity activity, final UiTheme theme, final GameState game) {
        final SharedPreferences prefs = activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        final boolean isFlag = game != null && game.levelId != null && game.levelId.contains("flag");

        JSONArray parsed;
        try {
            parsed = new JSONArray(prefs.getString(KEY_QB_REPS, "[]"));
        } catch (Exception e) {
            parsed = new JSONArray();
        }
        final List<JSONObject> reps = new ArrayList<>();
        for (int i = 0; i < parsed.length(); i++) {
            JSONObject o = parsed.optJSONObject(i);
            if (o != null) reps.add(o);
        }

        final long[] snapStartMs = {0L};
        final double[] lastDisplaySec = {0.0};
        final Runnable[] liveTick = new Runnable[1];

        final LinearLayout body = new LinearLayout(activity);
        final Dialog dlg =
                createV73Sheet(
                        activity,
                        "QB Progression & Pocket Stopwatch",
                        isFlag
                                ? "0.01s Snap-to-Throw Timer • 7.00s Flag Pass-Clock Buffer"
                                : "0.01s Snap-to-Throw Timer • Pro 2.50s Quick-Release Target",
                        body);

        dlg.setOnDismissListener(
                new DialogInterface.OnDismissListener() {
                    @Override
                    public void onDismiss(DialogInterface dialog) {
                        if (liveTick[0] != null) MAIN_HANDLER.removeCallbacks(liveTick[0]);
                    }
                });

        final Runnable persistReps =
                new Runnable() {
                    @Override
                    public void run() {
                        JSONArray arr = new JSONArray();
                        for (int i = 0; i < Math.min(60, reps.size()); i++) {
                            arr.put(reps.get(i));
                        }
                        prefs.edit().putString(KEY_QB_REPS, arr.toString()).apply();
                    }
                };

        final Runnable render =
                new Runnable() {
                    @Override
                    public void run() {
                        if (liveTick[0] != null) MAIN_HANDLER.removeCallbacks(liveTick[0]);
                        body.removeAllViews();
                        final Runnable self = this;

                        double sum = 0.0;
                        int quickCnt = 0;
                        for (int i = 0; i < reps.size(); i++) {
                            double s = reps.get(i).optDouble("sec", 0.0);
                            sum += s;
                            if (s <= 2.50) quickCnt++;
                        }
                        String avgLbl =
                                reps.isEmpty()
                                        ? "—"
                                        : String.format(Locale.US, "%.2fs", sum / reps.size());
                        String quickLbl =
                                reps.isEmpty()
                                        ? "—"
                                        : (Math.round((quickCnt * 100f) / reps.size()) + "%");

                        LinearLayout disp = new LinearLayout(activity);
                        disp.setOrientation(LinearLayout.VERTICAL);
                        disp.setGravity(Gravity.CENTER_HORIZONTAL);
                        disp.setPadding(
                                dp(activity, 14), dp(activity, 14), dp(activity, 14), dp(activity, 14));
                        disp.setBackground(
                                roundedBg(CARD_SURFACE, SKY, dp(activity, 2), dp(activity, 16)));

                        final TextView tvReadout = new TextView(activity);
                        tvReadout.setText(String.format(Locale.US, "%.2fs", lastDisplaySec[0]));
                        tvReadout.setTextColor(Color.WHITE);
                        tvReadout.setTextSize(TypedValue.COMPLEX_UNIT_SP, 34f);
                        tvReadout.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
                        disp.addView(tvReadout);

                        TextView tvAvg = new TextView(activity);
                        tvAvg.setText(
                                "Reps: "
                                        + reps.size()
                                        + "  •  Avg Release: "
                                        + avgLbl
                                        + "  •  ≤2.50s Quick: "
                                        + quickLbl);
                        tvAvg.setTextColor(0xFF94A3B8);
                        tvAvg.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.8f);
                        disp.addView(tvAvg);
                        body.addView(disp);

                        LinearLayout row1 = new LinearLayout(activity);
                        row1.setOrientation(LinearLayout.HORIZONTAL);
                        row1.setPadding(0, dp(activity, 10), 0, dp(activity, 8));

                        TextView btnSnap =
                                makePillBtn(
                                        activity,
                                        "1. BALL SNAPPED",
                                        EMERALD,
                                        GOLD_DARK_FG,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                if (liveTick[0] != null) {
                                                    MAIN_HANDLER.removeCallbacks(liveTick[0]);
                                                }
                                                snapStartMs[0] = SystemClock.elapsedRealtime();
                                                liveTick[0] =
                                                        new Runnable() {
                                                            @Override
                                                            public void run() {
                                                                if (snapStartMs[0] <= 0L) return;
                                                                double sec =
                                                                        (SystemClock
                                                                                                .elapsedRealtime()
                                                                                        - snapStartMs[
                                                                                                0])
                                                                                / 1000.0;
                                                                lastDisplaySec[0] = sec;
                                                                tvReadout.setText(
                                                                        String.format(
                                                                                Locale.US,
                                                                                "%.2fs",
                                                                                sec));
                                                                tvReadout.setTextColor(
                                                                        (isFlag && sec >= 6.0)
                                                                                ? CRIMSON
                                                                                : EMERALD);
                                                                MAIN_HANDLER.postDelayed(this, 35L);
                                                            }
                                                        };
                                                MAIN_HANDLER.post(liveTick[0]);
                                            }
                                        });
                        btnSnap.setPadding(
                                dp(activity, 12), dp(activity, 14), dp(activity, 12), dp(activity, 14));
                        LinearLayout.LayoutParams b1 =
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                        b1.rightMargin = dp(activity, 8);
                        row1.addView(btnSnap, b1);

                        TextView btnQuick =
                                makePillBtn(
                                        activity,
                                        "2. THROW (1ST READ)",
                                        GOLD,
                                        GOLD_DARK_FG,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                recordStop(
                                                        snapStartMs,
                                                        lastDisplaySec,
                                                        "1st Read Quick",
                                                        reps,
                                                        persistReps,
                                                        self);
                                            }
                                        });
                        btnQuick.setPadding(
                                dp(activity, 12), dp(activity, 14), dp(activity, 12), dp(activity, 14));
                        row1.addView(
                                btnQuick,
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        body.addView(row1);

                        LinearLayout row2 = new LinearLayout(activity);
                        row2.setOrientation(LinearLayout.HORIZONTAL);
                        row2.setPadding(0, 0, 0, dp(activity, 10));

                        TextView btnProg =
                                makePillBtn(
                                        activity,
                                        "THROW (2ND/3RD)",
                                        0xFF142435,
                                        SKY,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                recordStop(
                                                        snapStartMs,
                                                        lastDisplaySec,
                                                        "2nd/3rd Progression",
                                                        reps,
                                                        persistReps,
                                                        self);
                                            }
                                        });
                        LinearLayout.LayoutParams pLp =
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                        pLp.rightMargin = dp(activity, 8);
                        row2.addView(btnProg, pLp);

                        TextView btnScram =
                                makePillBtn(
                                        activity,
                                        "SCRAMBLE / SACK",
                                        0xFF2B161C,
                                        CRIMSON,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                recordStop(
                                                        snapStartMs,
                                                        lastDisplaySec,
                                                        "Scramble / Sack",
                                                        reps,
                                                        persistReps,
                                                        self);
                                            }
                                        });
                        row2.addView(
                                btnScram,
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        body.addView(row2);

                        if (reps.isEmpty()) {
                            TextView tvEmpty = new TextView(activity);
                            tvEmpty.setText(
                                    "0 dropbacks timed yet. Tap BALL SNAPPED when the center snaps the ball and tap a release button on the throw.");
                            tvEmpty.setTextColor(0xFF94A3B8);
                            tvEmpty.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
                            body.addView(tvEmpty);
                        } else {
                            for (int i = 0; i < Math.min(10, reps.size()); i++) {
                                JSONObject r = reps.get(i);
                                double sec = r.optDouble("sec", 0.0);
                                String tag = r.optString("tag", "Release");
                                TextView line = new TextView(activity);
                                String extra =
                                        isFlag
                                                ? String.format(
                                                        Locale.US,
                                                        "  (7s buffer: %.2fs)",
                                                        7.0 - sec)
                                                : "";
                                line.setText(
                                        "Rep #"
                                                + (reps.size() - i)
                                                + "  •  "
                                                + tag
                                                + "  —  "
                                                + String.format(Locale.US, "%.2fs", sec)
                                                + extra);
                                line.setTextColor(sec <= 2.6 ? EMERALD : GOLD);
                                line.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.2f);
                                line.setTypeface(Typeface.DEFAULT_BOLD);
                                line.setPadding(
                                        dp(activity, 10),
                                        dp(activity, 7),
                                        dp(activity, 10),
                                        dp(activity, 7));
                                line.setBackground(
                                        roundedBg(
                                                CARD_SURFACE,
                                                0x22FFFFFF,
                                                dp(activity, 1),
                                                dp(activity, 10)));
                                LinearLayout.LayoutParams lLp =
                                        new LinearLayout.LayoutParams(
                                                ViewGroup.LayoutParams.MATCH_PARENT,
                                                ViewGroup.LayoutParams.WRAP_CONTENT);
                                lLp.bottomMargin = dp(activity, 6);
                                body.addView(line, lLp);
                            }

                            body.addView(
                                    makePillBtn(
                                            activity,
                                            "Clear Timed Reps",
                                            0xFF2B161C,
                                            CRIMSON,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    reps.clear();
                                                    lastDisplaySec[0] = 0.0;
                                                    snapStartMs[0] = 0L;
                                                    prefs.edit().remove(KEY_QB_REPS).apply();
                                                    self.run();
                                                }
                                            }));
                        }
                    }
                };
        render.run();
        dlg.show();
    }

    private static void recordStop(
            long[] snapStartMs,
            double[] lastDisplaySec,
            String tag,
            List<JSONObject> reps,
            Runnable persistReps,
            Runnable rerender) {
        if (snapStartMs[0] <= 0L) return;
        double elapsed = Math.max(0.10, (SystemClock.elapsedRealtime() - snapStartMs[0]) / 1000.0);
        snapStartMs[0] = 0L;
        lastDisplaySec[0] = elapsed;
        try {
            JSONObject o = new JSONObject();
            o.put("sec", Math.round(elapsed * 100.0) / 100.0);
            o.put("tag", tag);
            reps.add(0, o);
            persistReps.run();
        } catch (Exception ignored) {
        }
        rerender.run();
    }

    // =========================================================================
    // 3. INTERACTIVE COIN-TOSS CEREMONY, DEFERRAL & GOAL-DIRECTION REFEREE LOG
    // =========================================================================
    public static void showCoinTossCeremonySheet(
            final Activity activity,
            final UiTheme theme,
            final GameState game,
            final CoinTossApplyCallback callback) {
        final SharedPreferences prefs = activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        final String away = game != null ? game.awayName : "Away";
        final String home = game != null ? game.homeName : "Home";

        JSONObject parsed;
        try {
            parsed = new JSONObject(prefs.getString(KEY_COIN_TOSS, "{}"));
        } catch (Exception e) {
            parsed = new JSONObject();
        }
        final JSONObject st = parsed;
        final String[] goals = {
            "North Endzone", "South Endzone", "East Endzone", "West Endzone", "Scoreboard End"
        };
        final Random rng = new Random();

        final LinearLayout body = new LinearLayout(activity);
        final Dialog dlg =
                createV73Sheet(
                        activity,
                        "Coin-Toss Ceremony & Deferral Log",
                        "Midfield Coin Flip, Goal Direction & Automatic 2nd-Half Kickoff Lock",
                        body);

        final Runnable save =
                new Runnable() {
                    @Override
                    public void run() {
                        prefs.edit().putString(KEY_COIN_TOSS, st.toString()).apply();
                    }
                };

        final Runnable render =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        final Runnable self = this;

                        final String called = st.optString("calledFace", "HEADS");
                        final String landed = st.optString("landedFace", "");
                        final String winnerSide =
                                st.optString(
                                        "winnerSide",
                                        (game != null && "home".equals(game.coinTossWinner))
                                                ? "home"
                                                : "away");
                        final boolean deferred = st.optBoolean("deferred", true);
                        final int goalIdx = Math.max(0, Math.min(goals.length - 1, st.optInt("goalIdx", 0)));

                        final String winName = "home".equals(winnerSide) ? home : away;
                        final String loseSide = "home".equals(winnerSide) ? "away" : "home";
                        final String openingRec = deferred ? loseSide : winnerSide;
                        final String h2Rec = "away".equals(openingRec) ? "home" : "away";
                        final String h1Team = "home".equals(openingRec) ? home : away;
                        final String h2Team = "home".equals(h2Rec) ? home : away;

                        LinearLayout banner = new LinearLayout(activity);
                        banner.setOrientation(LinearLayout.VERTICAL);
                        banner.setGravity(Gravity.CENTER_HORIZONTAL);
                        banner.setPadding(
                                dp(activity, 14), dp(activity, 14), dp(activity, 14), dp(activity, 14));
                        banner.setBackground(
                                roundedBg(CARD_SURFACE, GOLD, dp(activity, 2), dp(activity, 16)));

                        TextView tvCall = new TextView(activity);
                        tvCall.setText("VISITING CAPTAIN (" + away + ") CALL: " + called);
                        tvCall.setTextColor(0xFF94A3B8);
                        tvCall.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.2f);
                        tvCall.setTypeface(Typeface.DEFAULT_BOLD);
                        banner.addView(tvCall);

                        TextView tvRes = new TextView(activity);
                        tvRes.setText(
                                landed.isEmpty()
                                        ? "READY FOR MIDFIELD COIN TOSS"
                                        : ("COIN: " + landed + "  •  " + winName + " WINS TOSS"));
                        tvRes.setTextColor(GOLD);
                        tvRes.setTextSize(TypedValue.COMPLEX_UNIT_SP, 19f);
                        tvRes.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
                        tvRes.setGravity(Gravity.CENTER);
                        tvRes.setPadding(0, dp(activity, 4), 0, dp(activity, 4));
                        banner.addView(tvRes);

                        TextView tvHalf = new TextView(activity);
                        tvHalf.setText(
                                "1st Half Ball: "
                                        + h1Team
                                        + "  •  2nd Half Auto-Queue: "
                                        + h2Team
                                        + "  •  "
                                        + goals[goalIdx]);
                        tvHalf.setTextColor(EMERALD);
                        tvHalf.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.8f);
                        tvHalf.setTypeface(Typeface.DEFAULT_BOLD);
                        tvHalf.setGravity(Gravity.CENTER);
                        banner.addView(tvHalf);
                        body.addView(banner);

                        LinearLayout callRow = new LinearLayout(activity);
                        callRow.setOrientation(LinearLayout.HORIZONTAL);
                        callRow.setPadding(0, dp(activity, 10), 0, dp(activity, 8));

                        TextView bHeads =
                                makePillBtn(
                                        activity,
                                        "Call HEADS",
                                        "HEADS".equals(called) ? GOLD : 0xFF172233,
                                        "HEADS".equals(called) ? GOLD_DARK_FG : Color.WHITE,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                try {
                                                    st.put("calledFace", "HEADS");
                                                    save.run();
                                                    self.run();
                                                } catch (Exception ignored) {
                                                }
                                            }
                                        });
                        TextView bTails =
                                makePillBtn(
                                        activity,
                                        "Call TAILS",
                                        "TAILS".equals(called) ? GOLD : 0xFF172233,
                                        "TAILS".equals(called) ? GOLD_DARK_FG : Color.WHITE,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                try {
                                                    st.put("calledFace", "TAILS");
                                                    save.run();
                                                    self.run();
                                                } catch (Exception ignored) {
                                                }
                                            }
                                        });
                        TextView bFlip =
                                makePillBtn(
                                        activity,
                                        "FLIP COIN",
                                        EMERALD,
                                        GOLD_DARK_FG,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                try {
                                                    String land = rng.nextBoolean() ? "HEADS" : "TAILS";
                                                    st.put("landedFace", land);
                                                    st.put(
                                                            "winnerSide",
                                                            land.equals(called) ? "away" : "home");
                                                    save.run();
                                                    self.run();
                                                } catch (Exception ignored) {
                                                }
                                            }
                                        });

                        LinearLayout.LayoutParams c1 =
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                        c1.rightMargin = dp(activity, 6);
                        LinearLayout.LayoutParams c2 =
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                        c2.rightMargin = dp(activity, 6);
                        callRow.addView(bHeads, c1);
                        callRow.addView(bTails, c2);
                        callRow.addView(
                                bFlip,
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.1f));
                        body.addView(callRow);

                        LinearLayout optRow = new LinearLayout(activity);
                        optRow.setOrientation(LinearLayout.HORIZONTAL);
                        optRow.setPadding(0, 0, 0, dp(activity, 10));

                        optRow.addView(
                                makePillBtn(
                                        activity,
                                        "Winner: " + winName,
                                        0xFF172233,
                                        SKY,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                try {
                                                    st.put(
                                                            "winnerSide",
                                                            "home".equals(winnerSide)
                                                                    ? "away"
                                                                    : "home");
                                                    save.run();
                                                    self.run();
                                                } catch (Exception ignored) {
                                                }
                                            }
                                        }),
                                c1);

                        optRow.addView(
                                makePillBtn(
                                        activity,
                                        deferred ? "Choice: Defer 2H" : "Choice: Receive 1H",
                                        0xFF172233,
                                        GOLD,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                try {
                                                    st.put("deferred", !deferred);
                                                    save.run();
                                                    self.run();
                                                } catch (Exception ignored) {
                                                }
                                            }
                                        }),
                                c2);

                        optRow.addView(
                                makePillBtn(
                                        activity,
                                        goals[goalIdx],
                                        0xFF172233,
                                        Color.WHITE,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                try {
                                                    st.put("goalIdx", (goalIdx + 1) % goals.length);
                                                    save.run();
                                                    self.run();
                                                } catch (Exception ignored) {
                                                }
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.1f));
                        body.addView(optRow);

                        body.addView(
                                makePillBtn(
                                        activity,
                                        "Lock Coin-Toss Into Scoreboard (1H "
                                                + h1Team
                                                + " • 2H "
                                                + h2Team
                                                + ")",
                                        GOLD,
                                        GOLD_DARK_FG,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                if (callback != null) {
                                                    callback.onApplyCoinToss(
                                                            winnerSide,
                                                            deferred,
                                                            openingRec,
                                                            goals[goalIdx]);
                                                }
                                                Toast.makeText(
                                                                activity,
                                                                "Locked Coin Toss: 1H "
                                                                        + h1Team
                                                                        + " • 2H "
                                                                        + h2Team,
                                                                Toast.LENGTH_SHORT)
                                                        .show();
                                                dlg.dismiss();
                                            }
                                        }));
                    }
                };
        render.run();
        dlg.show();
    }

    // =========================================================================
    // 4. DEFENSIVE FRONT & BLITZ PRESSURE DESIGNER (4-3, 3-4, NICKEL, 46, FLAG)
    // =========================================================================
    private static final class DefToken {
        String role;
        float x;
        float y;
        boolean blitz;
        float tx;
        float ty;

        DefToken(String role, float x, float y, boolean blitz, float tx, float ty) {
            this.role = role;
            this.x = x;
            this.y = y;
            this.blitz = blitz;
            this.tx = tx;
            this.ty = ty;
        }
    }

    private static List<DefToken> buildPresetFront(String frontKey) {
        List<DefToken> out = new ArrayList<>();
        if ("Flag 7-Yd Rush".equals(frontKey)) {
            out.add(new DefToken("CB", 0.20f, 0.48f, false, 0.20f, 0.28f));
            out.add(new DefToken("LB", 0.42f, 0.45f, false, 0.38f, 0.31f));
            out.add(new DefToken("RUSH", 0.56f, 0.36f, true, 0.50f, 0.68f));
            out.add(new DefToken("CB", 0.80f, 0.48f, false, 0.80f, 0.28f));
            out.add(new DefToken("FS", 0.50f, 0.20f, false, 0.50f, 0.12f));
        } else if ("3-4 Odd".equals(frontKey)) {
            out.add(new DefToken("DE", 0.35f, 0.56f, true, 0.42f, 0.66f));
            out.add(new DefToken("NT", 0.50f, 0.56f, true, 0.50f, 0.66f));
            out.add(new DefToken("DE", 0.65f, 0.56f, true, 0.58f, 0.66f));
            out.add(new DefToken("OLB", 0.24f, 0.52f, true, 0.38f, 0.69f));
            out.add(new DefToken("ILB", 0.43f, 0.43f, false, 0.40f, 0.31f));
            out.add(new DefToken("ILB", 0.57f, 0.43f, true, 0.55f, 0.65f));
            out.add(new DefToken("OLB", 0.76f, 0.52f, false, 0.78f, 0.34f));
            out.add(new DefToken("CB", 0.13f, 0.46f, false, 0.13f, 0.24f));
            out.add(new DefToken("CB", 0.87f, 0.46f, false, 0.87f, 0.24f));
            out.add(new DefToken("SS", 0.64f, 0.25f, false, 0.64f, 0.16f));
            out.add(new DefToken("FS", 0.36f, 0.22f, false, 0.36f, 0.16f));
        } else if ("4-2-5 Nickel".equals(frontKey)) {
            out.add(new DefToken("DE", 0.30f, 0.56f, true, 0.42f, 0.68f));
            out.add(new DefToken("DT", 0.44f, 0.56f, true, 0.46f, 0.66f));
            out.add(new DefToken("DT", 0.56f, 0.56f, true, 0.54f, 0.66f));
            out.add(new DefToken("DE", 0.70f, 0.56f, true, 0.58f, 0.68f));
            out.add(new DefToken("MIKE", 0.44f, 0.43f, false, 0.44f, 0.31f));
            out.add(new DefToken("WILL", 0.57f, 0.43f, false, 0.58f, 0.31f));
            out.add(new DefToken("NCB", 0.26f, 0.45f, true, 0.41f, 0.69f));
            out.add(new DefToken("CB", 0.12f, 0.46f, false, 0.12f, 0.22f));
            out.add(new DefToken("CB", 0.88f, 0.46f, false, 0.88f, 0.22f));
            out.add(new DefToken("SS", 0.67f, 0.24f, false, 0.72f, 0.15f));
            out.add(new DefToken("FS", 0.35f, 0.22f, false, 0.30f, 0.15f));
        } else if ("46 Bear".equals(frontKey)) {
            out.add(new DefToken("DE", 0.27f, 0.56f, true, 0.40f, 0.68f));
            out.add(new DefToken("DT", 0.41f, 0.56f, true, 0.45f, 0.67f));
            out.add(new DefToken("NT", 0.50f, 0.56f, true, 0.50f, 0.67f));
            out.add(new DefToken("DT", 0.59f, 0.56f, true, 0.55f, 0.67f));
            out.add(new DefToken("OLB", 0.71f, 0.55f, true, 0.61f, 0.68f));
            out.add(new DefToken("MIKE", 0.50f, 0.43f, false, 0.50f, 0.31f));
            out.add(new DefToken("SS", 0.34f, 0.44f, true, 0.42f, 0.66f));
            out.add(new DefToken("WILL", 0.66f, 0.44f, false, 0.68f, 0.33f));
            out.add(new DefToken("CB", 0.14f, 0.45f, false, 0.14f, 0.22f));
            out.add(new DefToken("CB", 0.86f, 0.45f, false, 0.86f, 0.22f));
            out.add(new DefToken("FS", 0.50f, 0.20f, false, 0.50f, 0.12f));
        } else {
            out.add(new DefToken("DE", 0.28f, 0.56f, true, 0.42f, 0.68f));
            out.add(new DefToken("DT", 0.43f, 0.56f, true, 0.46f, 0.66f));
            out.add(new DefToken("NT", 0.55f, 0.56f, true, 0.53f, 0.66f));
            out.add(new DefToken("DE", 0.71f, 0.56f, true, 0.58f, 0.68f));
            out.add(new DefToken("WILL", 0.34f, 0.44f, false, 0.28f, 0.34f));
            out.add(new DefToken("MIKE", 0.50f, 0.43f, true, 0.50f, 0.64f));
            out.add(new DefToken("SAM", 0.66f, 0.44f, false, 0.72f, 0.34f));
            out.add(new DefToken("CB", 0.14f, 0.46f, false, 0.14f, 0.26f));
            out.add(new DefToken("CB", 0.86f, 0.46f, false, 0.86f, 0.26f));
            out.add(new DefToken("SS", 0.62f, 0.25f, false, 0.66f, 0.18f));
            out.add(new DefToken("FS", 0.38f, 0.22f, false, 0.50f, 0.14f));
        }
        return out;
    }

    private static final class DefensiveBlitzBoardView extends View {
        List<DefToken> defenders;
        int selectedIdx = 0;
        Runnable onSelectionChanged;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final DashPathEffect zoneDash;

        DefensiveBlitzBoardView(Context ctx, List<DefToken> defenders, Runnable onSelectionChanged) {
            super(ctx);
            this.defenders = defenders;
            this.onSelectionChanged = onSelectionChanged;
            this.zoneDash = new DashPathEffect(new float[] {dp(ctx, 5), dp(ctx, 4)}, 0);
        }

        @Override
        protected void onDraw(Canvas c) {
            super.onDraw(c);
            drawToCanvas(c, getWidth(), getHeight());
        }

        void drawToCanvas(Canvas c, float w, float h) {
            paint.setPathEffect(null);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xFF0B2418);
            c.drawRoundRect(new RectF(0, 0, w, h), dp(getContext(), 14), dp(getContext(), 14), paint);

            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(dp(getContext(), 1.2f));
            paint.setColor(0x28FFFFFF);
            for (int i = 1; i < 6; i++) {
                float y = (h / 6f) * i;
                c.drawLine(dp(getContext(), 12), y, w - dp(getContext(), 12), y, paint);
            }

            float losY = h * 0.60f;
            paint.setColor(SKY);
            paint.setStrokeWidth(dp(getContext(), 2.5f));
            c.drawLine(dp(getContext(), 12), losY, w - dp(getContext(), 12), losY, paint);

            // Offense O-line & QB markers
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0x48FFFFFF);
            float[] oxs = {0.40f, 0.45f, 0.50f, 0.55f, 0.60f};
            for (int i = 0; i < oxs.length; i++) {
                float cx = oxs[i] * w;
                c.drawRect(
                        cx - dp(getContext(), 7),
                        losY + dp(getContext(), 8),
                        cx + dp(getContext(), 7),
                        losY + dp(getContext(), 19),
                        paint);
            }
            c.drawCircle(w * 0.50f, h * 0.73f, dp(getContext(), 8), paint);

            for (int i = 0; i < defenders.size(); i++) {
                DefToken d = defenders.get(i);
                float x1 = d.x * w;
                float y1 = d.y * h;
                float x2 = d.tx * w;
                float y2 = d.ty * h;

                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(dp(getContext(), i == selectedIdx ? 3.2f : 2.2f));
                paint.setColor(d.blitz ? CRIMSON : GOLD);
                paint.setPathEffect(d.blitz ? null : zoneDash);
                c.drawLine(x1, y1, x2, y2, paint);
                paint.setPathEffect(null);

                double ang = Math.atan2(y2 - y1, x2 - x1);
                float ah = dp(getContext(), 9);
                Path head = new Path();
                head.moveTo(x2, y2);
                head.lineTo(
                        (float) (x2 - ah * Math.cos(ang - 0.45)),
                        (float) (y2 - ah * Math.sin(ang - 0.45)));
                head.lineTo(
                        (float) (x2 - ah * Math.cos(ang + 0.45)),
                        (float) (y2 - ah * Math.sin(ang + 0.45)));
                head.close();
                paint.setStyle(Paint.Style.FILL);
                c.drawPath(head, paint);

                float r = dp(getContext(), 13);
                paint.setColor(i == selectedIdx ? SKY : (d.blitz ? CRIMSON : CARD_SURFACE));
                c.drawCircle(x1, y1, r, paint);
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(dp(getContext(), 1.8f));
                paint.setColor(Color.WHITE);
                c.drawCircle(x1, y1, r, paint);

                paint.setStyle(Paint.Style.FILL);
                paint.setTextSize(dp(getContext(), 9.2f));
                paint.setTypeface(Typeface.DEFAULT_BOLD);
                paint.setTextAlign(Paint.Align.CENTER);
                c.drawText(d.role, x1, y1 + dp(getContext(), 3.2f), paint);
            }
            paint.setTextAlign(Paint.Align.LEFT);
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                float nx = event.getX() / Math.max(1f, getWidth());
                float ny = event.getY() / Math.max(1f, getHeight());
                int hit = -1;
                for (int i = 0; i < defenders.size(); i++) {
                    DefToken d = defenders.get(i);
                    float dist = (float) Math.hypot(d.x - nx, d.y - ny);
                    if (dist < 0.065f) {
                        hit = i;
                        break;
                    }
                }
                if (hit >= 0) {
                    selectedIdx = hit;
                    invalidate();
                    if (onSelectionChanged != null) onSelectionChanged.run();
                } else if (selectedIdx >= 0 && selectedIdx < defenders.size()) {
                    DefToken sel = defenders.get(selectedIdx);
                    sel.tx = Math.max(0.05f, Math.min(0.95f, nx));
                    sel.ty = Math.max(0.06f, Math.min(0.88f, ny));
                    invalidate();
                }
                return true;
            }
            return super.onTouchEvent(event);
        }
    }

    public static void showDefensiveBlitzDesignerSheet(
            final Activity activity, final UiTheme theme, final GameState game) {
        final String[] frontKey = {
            (game != null && game.levelId.contains("flag")) ? "Flag 7-Yd Rush" : "4-3 Over"
        };
        final List<DefToken> defenders = buildPresetFront(frontKey[0]);
        final boolean isMightyNoBlitz =
                game != null && game.levelId != null && game.levelId.startsWith("bayfl_mighty");

        final LinearLayout body = new LinearLayout(activity);
        final Dialog dlg =
                createV73Sheet(
                        activity,
                        "Defensive Front & Blitz Designer",
                        "4-3 • 3-4 • Nickel • 46 Bear • Flag 7-Yd Rush Stunts & Zone Drops",
                        body);

        final String[] fronts = {"4-3 Over", "3-4 Odd", "4-2-5 Nickel", "46 Bear", "Flag 7-Yd Rush"};
        final EditText etCall =
                makeInput(
                        activity,
                        "Defensive call name",
                        frontKey[0] + " Fire Zone",
                        InputType.TYPE_CLASS_TEXT);

        final Runnable render =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        final Runnable self = this;

                        if (isMightyNoBlitz) {
                            TextView warn = new TextView(activity);
                            warn.setText(
                                    "BAYFL MIGHTY MITES RULE GUARD: Blitzing is prohibited in Mighty Mites JV/Varsity (15-yd penalty + Coach Warning). Keep LBs/DBs in gold zone drops!");
                            warn.setTextColor(CRIMSON);
                            warn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
                            warn.setTypeface(Typeface.DEFAULT_BOLD);
                            warn.setPadding(
                                    dp(activity, 12),
                                    dp(activity, 9),
                                    dp(activity, 12),
                                    dp(activity, 9));
                            warn.setBackground(
                                    roundedBg(0xFF2B141B, CRIMSON, dp(activity, 1), dp(activity, 12)));
                            LinearLayout.LayoutParams wLp =
                                    new LinearLayout.LayoutParams(
                                            ViewGroup.LayoutParams.MATCH_PARENT,
                                            ViewGroup.LayoutParams.WRAP_CONTENT);
                            wLp.bottomMargin = dp(activity, 8);
                            body.addView(warn, wLp);
                        }

                        HorizontalScrollView frontScroll = new HorizontalScrollView(activity);
                        frontScroll.setHorizontalScrollBarEnabled(false);
                        LinearLayout frontRow = new LinearLayout(activity);
                        frontRow.setOrientation(LinearLayout.HORIZONTAL);
                        for (int i = 0; i < fronts.length; i++) {
                            final String fk = fronts[i];
                            boolean sel = fk.equals(frontKey[0]);
                            TextView chip =
                                    makePillBtn(
                                            activity,
                                            fk,
                                            sel ? GOLD : 0xFF172233,
                                            sel ? GOLD_DARK_FG : Color.WHITE,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    frontKey[0] = fk;
                                                    defenders.clear();
                                                    defenders.addAll(buildPresetFront(fk));
                                                    etCall.setText(fk + " Pressure");
                                                    self.run();
                                                }
                                            });
                            LinearLayout.LayoutParams cLp =
                                    new LinearLayout.LayoutParams(
                                            ViewGroup.LayoutParams.WRAP_CONTENT,
                                            ViewGroup.LayoutParams.WRAP_CONTENT);
                            cLp.rightMargin = dp(activity, 6);
                            frontRow.addView(chip, cLp);
                        }
                        frontScroll.addView(frontRow);
                        body.addView(frontScroll);

                        final TextView btnRoleMode =
                                makePillBtn(activity, "", 0xFF172233, Color.WHITE, null);
                        final DefensiveBlitzBoardView boardView =
                                new DefensiveBlitzBoardView(
                                        activity,
                                        defenders,
                                        new Runnable() {
                                            @Override
                                            public void run() {
                                                updateBlitzToggleLabel(btnRoleMode, defenders, 0);
                                            }
                                        });
                        boardView.onSelectionChanged =
                                new Runnable() {
                                    @Override
                                    public void run() {
                                        updateBlitzToggleLabel(
                                                btnRoleMode, defenders, boardView.selectedIdx);
                                    }
                                };
                        updateBlitzToggleLabel(btnRoleMode, defenders, boardView.selectedIdx);

                        LinearLayout.LayoutParams bvLp =
                                new LinearLayout.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT, dp(activity, 230));
                        bvLp.topMargin = dp(activity, 10);
                        bvLp.bottomMargin = dp(activity, 8);
                        body.addView(boardView, bvLp);

                        btnRoleMode.setOnClickListener(
                                new View.OnClickListener() {
                                    @Override
                                    public void onClick(View v) {
                                        int idx = boardView.selectedIdx;
                                        if (idx >= 0 && idx < defenders.size()) {
                                            defenders.get(idx).blitz = !defenders.get(idx).blitz;
                                            updateBlitzToggleLabel(btnRoleMode, defenders, idx);
                                            boardView.invalidate();
                                        }
                                    }
                                });
                        body.addView(btnRoleMode);

                        if (etCall.getParent() != null) {
                            ((ViewGroup) etCall.getParent()).removeView(etCall);
                        }
                        LinearLayout.LayoutParams eLp =
                                new LinearLayout.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.WRAP_CONTENT);
                        eLp.topMargin = dp(activity, 8);
                        eLp.bottomMargin = dp(activity, 8);
                        body.addView(etCall, eLp);

                        body.addView(
                                makePillBtn(
                                        activity,
                                        "Export Defensive Call Card PNG",
                                        GOLD,
                                        GOLD_DARK_FG,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                Bitmap bmp =
                                                        Bitmap.createBitmap(
                                                                1080,
                                                                1350,
                                                                Bitmap.Config.ARGB_8888);
                                                Canvas c = new Canvas(bmp);
                                                c.drawColor(DEEP_SURFACE);
                                                Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
                                                p.setColor(GOLD);
                                                p.setTextSize(40f);
                                                p.setTypeface(
                                                        Typeface.create(
                                                                "sans-serif-condensed",
                                                                Typeface.BOLD));
                                                String title =
                                                        etCall.getText().toString().trim().isEmpty()
                                                                ? frontKey[0]
                                                                : etCall.getText()
                                                                        .toString()
                                                                        .trim();
                                                c.drawText(
                                                        "DEFENSIVE CALL: "
                                                                + title.toUpperCase(Locale.US),
                                                        56f,
                                                        88f,
                                                        p);

                                                c.save();
                                                c.translate(56f, 140f);
                                                boardView.drawToCanvas(c, 968f, 560f);
                                                c.restore();

                                                p.setTextSize(24f);
                                                for (int i = 0; i < defenders.size(); i++) {
                                                    DefToken d = defenders.get(i);
                                                    p.setColor(d.blitz ? CRIMSON : EMERALD);
                                                    c.drawText(
                                                            d.role
                                                                    + ": "
                                                                    + (d.blitz
                                                                            ? "BLITZ / PRESSURE GAP"
                                                                            : "COVERAGE ZONE DROP"),
                                                            72f,
                                                            765f + i * 46f,
                                                            p);
                                                }
                                                saveAndShareBitmapPng(
                                                        activity,
                                                        bmp,
                                                        "Sideline_Defensive_CallCard",
                                                        "Share Defensive Call Card");
                                            }
                                        }));
                    }
                };
        render.run();
        dlg.show();
    }

    private static void updateBlitzToggleLabel(
            TextView btn, List<DefToken> defenders, int selectedIdx) {
        if (selectedIdx < 0 || selectedIdx >= defenders.size()) return;
        DefToken d = defenders.get(selectedIdx);
        btn.setText(
                "Selected ("
                        + d.role
                        + "): "
                        + (d.blitz
                                ? "RED BLITZ RUSH (Tap to switch Zone)"
                                : "GOLD ZONE DROP (Tap to switch Blitz)"));
        btn.setTextColor(d.blitz ? CRIMSON : GOLD);
    }

    // =========================================================================
    // 5. POSTGAME COACH'S HELMET-STICKER / PRIDE-DECAL TRACKER
    // =========================================================================
    private static final String[][] DECALS = {
        {"pancake", "Pancake Block", String.valueOf(GOLD)},
        {"takeaway", "Takeaway / Pull", String.valueOf(EMERALD)},
        {"effort", "6-Play Effort", String.valueOf(SKY)},
        {"discipline", "0 Penalties", String.valueOf(PURPLE)},
        {"clutch", "4th-Down Clutch", String.valueOf(ORANGE)}
    };

    public static void showHelmetStickerTrackerSheet(
            final Activity activity,
            final UiTheme theme,
            final SidelineDatabaseHelper dbHelper) {
        final SharedPreferences prefs = activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        final List<GameState.RosterPlayer> roster =
                dbHelper != null
                        ? dbHelper.listFamilyPlayers()
                        : new ArrayList<GameState.RosterPlayer>();

        JSONObject parsed;
        try {
            parsed = new JSONObject(prefs.getString(KEY_HELMET_DECALS, "{}"));
        } catch (Exception e) {
            parsed = new JSONObject();
        }
        final JSONObject ledger = parsed;

        final LinearLayout body = new LinearLayout(activity);
        final Dialog dlg =
                createV73Sheet(
                        activity,
                        "Coach's Helmet-Sticker & Pride-Decal Board",
                        "Real Game-Earned Effort, Pancake, Takeaway & Discipline Decals",
                        body);

        final Runnable render =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        final Runnable self = this;

                        body.addView(
                                makePillBtn(
                                        activity,
                                        "Export Locker-Room Decal Leaderboard PNG",
                                        GOLD,
                                        GOLD_DARK_FG,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                exportHelmetDecalsPng(activity, roster, ledger);
                                            }
                                        }));

                        if (roster.isEmpty()) {
                            TextView tvEmpty = new TextView(activity);
                            tvEmpty.setText(
                                    "Add athletes on the Players tab to award postgame helmet pride decals.");
                            tvEmpty.setTextColor(0xFFCBD5E1);
                            tvEmpty.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.4f);
                            tvEmpty.setPadding(0, dp(activity, 14), 0, 0);
                            body.addView(tvEmpty);
                            return;
                        }

                        for (int i = 0; i < roster.size(); i++) {
                            final GameState.RosterPlayer p = roster.get(i);
                            final String k = p.name + "_" + p.jersey;
                            JSONObject rec = ledger.optJSONObject(k);
                            int total = totalDecalsFor(rec);

                            LinearLayout card = new LinearLayout(activity);
                            card.setOrientation(LinearLayout.VERTICAL);
                            card.setPadding(
                                    dp(activity, 12), dp(activity, 10), dp(activity, 12), dp(activity, 10));
                            card.setBackground(
                                    roundedBg(CARD_SURFACE, 0x35FCC934, dp(activity, 1), dp(activity, 14)));
                            LinearLayout.LayoutParams cLp =
                                    new LinearLayout.LayoutParams(
                                            ViewGroup.LayoutParams.MATCH_PARENT,
                                            ViewGroup.LayoutParams.WRAP_CONTENT);
                            cLp.topMargin = dp(activity, 9);

                            TextView hdr = new TextView(activity);
                            hdr.setText(
                                    p.chipLabel()
                                            + "   •   ★ "
                                            + total
                                            + (total == 1 ? " Decal" : " Decals"));
                            hdr.setTextColor(Color.WHITE);
                            hdr.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.4f);
                            hdr.setTypeface(Typeface.DEFAULT_BOLD);
                            card.addView(hdr);

                            HorizontalScrollView hs = new HorizontalScrollView(activity);
                            hs.setHorizontalScrollBarEnabled(false);
                            LinearLayout row = new LinearLayout(activity);
                            row.setOrientation(LinearLayout.HORIZONTAL);
                            row.setPadding(0, dp(activity, 7), 0, 0);

                            for (int d = 0; d < DECALS.length; d++) {
                                final String dId = DECALS[d][0];
                                final String dLbl = DECALS[d][1];
                                final int dCol = Integer.parseInt(DECALS[d][2]);
                                final int cur = rec != null ? rec.optInt(dId, 0) : 0;

                                TextView chip =
                                        makePillBtn(
                                                activity,
                                                "+ " + dLbl + " (" + cur + ")",
                                                0xFF162131,
                                                dCol,
                                                new View.OnClickListener() {
                                                    @Override
                                                    public void onClick(View v) {
                                                        try {
                                                            JSONObject r = ledger.optJSONObject(k);
                                                            if (r == null) r = new JSONObject();
                                                            r.put(dId, r.optInt(dId, 0) + 1);
                                                            ledger.put(k, r);
                                                            prefs.edit()
                                                                    .putString(
                                                                            KEY_HELMET_DECALS,
                                                                            ledger.toString())
                                                                    .apply();
                                                            self.run();
                                                        } catch (Exception ignored) {
                                                        }
                                                    }
                                                });
                                LinearLayout.LayoutParams lp =
                                        new LinearLayout.LayoutParams(
                                                ViewGroup.LayoutParams.WRAP_CONTENT,
                                                ViewGroup.LayoutParams.WRAP_CONTENT);
                                lp.rightMargin = dp(activity, 6);
                                row.addView(chip, lp);
                            }
                            hs.addView(row);
                            card.addView(hs);
                            body.addView(card, cLp);
                        }
                    }
                };
        render.run();
        dlg.show();
    }

    private static int totalDecalsFor(JSONObject rec) {
        if (rec == null) return 0;
        int sum = 0;
        for (int i = 0; i < DECALS.length; i++) sum += rec.optInt(DECALS[i][0], 0);
        return sum;
    }

    private static void exportHelmetDecalsPng(
            Activity activity, List<GameState.RosterPlayer> roster, final JSONObject ledger) {
        Bitmap bmp = Bitmap.createBitmap(1080, 1350, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        c.drawColor(DEEP_SURFACE);

        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(GOLD);
        p.setTextSize(38f);
        p.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        c.drawText("LOCKER-ROOM HELMET PRIDE DECAL LEADERBOARD", 56f, 88f, p);

        List<GameState.RosterPlayer> sorted = new ArrayList<>(roster);
        Collections.sort(
                sorted,
                new Comparator<GameState.RosterPlayer>() {
                    @Override
                    public int compare(GameState.RosterPlayer a, GameState.RosterPlayer b) {
                        int ta = totalDecalsFor(ledger.optJSONObject(a.name + "_" + a.jersey));
                        int tb = totalDecalsFor(ledger.optJSONObject(b.name + "_" + b.jersey));
                        return tb - ta;
                    }
                });

        for (int i = 0; i < Math.min(16, sorted.size()); i++) {
            GameState.RosterPlayer pl = sorted.get(i);
            int tot = totalDecalsFor(ledger.optJSONObject(pl.name + "_" + pl.jersey));
            float top = 138f + i * 68f;
            p.setColor(0xFF111C2A);
            c.drawRoundRect(new RectF(56f, top, 1024f, top + 54f), 12f, 12f, p);
            p.setColor(Color.WHITE);
            p.setTextSize(25f);
            c.drawText(pl.chipLabel(), 78f, top + 36f, p);
            p.setColor(GOLD);
            c.drawText("★ " + tot + " DECALS", 815f, top + 36f, p);
        }
        saveAndShareBitmapPng(
                activity, bmp, "Sideline_Helmet_Decals", "Share Helmet Pride-Decal Leaderboard");
    }

    // =========================================================================
    // 6. MULTI-GAME TIEBREAKER & POINT-DIFFERENTIAL CAP CALCULATOR (BY ORG)
    // =========================================================================
    private static final class TieRow {
        final String team;
        int w;
        int l;
        int t;
        int cappedDiff;
        int pa;
        final Set<String> h2hWins = new HashSet<>();

        TieRow(String team) {
            this.team = team;
        }
    }

    private static List<TieRow> computeCappedStandings(
            List<SidelineDatabaseHelper.SavedGameSummary> sub, int cap) {
        Map<String, TieRow> map = new LinkedHashMap<>();
        for (int i = 0; i < sub.size(); i++) {
            SidelineDatabaseHelper.SavedGameSummary g = sub.get(i);
            if (g == null) continue;
            String ak = g.awayName == null || g.awayName.trim().isEmpty() ? "Away" : g.awayName.trim();
            String hk = g.homeName == null || g.homeName.trim().isEmpty() ? "Home" : g.homeName.trim();
            TieRow a = map.get(ak);
            if (a == null) {
                a = new TieRow(ak);
                map.put(ak, a);
            }
            TieRow h = map.get(hk);
            if (h == null) {
                h = new TieRow(hk);
                map.put(hk, h);
            }
            int raw = Math.abs(g.awayScore - g.homeScore);
            int capped = cap > 0 ? Math.min(cap, raw) : raw;
            a.pa += g.homeScore;
            h.pa += g.awayScore;
            if (g.awayScore > g.homeScore) {
                a.w++;
                h.l++;
                a.cappedDiff += capped;
                h.cappedDiff -= capped;
                a.h2hWins.add(h.team);
            } else if (g.homeScore > g.awayScore) {
                h.w++;
                a.l++;
                h.cappedDiff += capped;
                a.cappedDiff -= capped;
                h.h2hWins.add(a.team);
            } else {
                a.t++;
                h.t++;
            }
        }
        List<TieRow> out = new ArrayList<>(map.values());
        Collections.sort(
                out,
                new Comparator<TieRow>() {
                    @Override
                    public int compare(TieRow x, TieRow y) {
                        if (y.w != x.w) return y.w - x.w;
                        if (x.h2hWins.contains(y.team) && !y.h2hWins.contains(x.team)) return -1;
                        if (y.h2hWins.contains(x.team) && !x.h2hWins.contains(y.team)) return 1;
                        if (y.cappedDiff != x.cappedDiff) return y.cappedDiff - x.cappedDiff;
                        return x.pa - y.pa;
                    }
                });
        return out;
    }

    public static void showOrgTiebreakerCalculatorSheet(
            final Activity activity,
            final UiTheme theme,
            final SidelineDatabaseHelper dbHelper) {
        final SharedPreferences prefs = activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        final List<SidelineDatabaseHelper.SavedGameSummary> saved =
                dbHelper != null
                        ? dbHelper.listSavedGames()
                        : new ArrayList<SidelineDatabaseHelper.SavedGameSummary>();
        final List<FootballRulesEngine.OrganizationGroup> orgGroups =
                FootballRulesEngine.getOrganizationGroups();
        final int[] activeCap = {prefs.getInt(KEY_TIEBREAKER_CAP, 14)};

        final LinearLayout body = new LinearLayout(activity);
        final Dialog dlg =
                createV73Sheet(
                        activity,
                        "Multi-Game Tiebreaker & Point-Cap Engine",
                        "Separated by Organization • 1. W-L → 2. H2H → 3. Capped Diff → 4. PA",
                        body);

        final int[] caps = {13, 14, 21, 28, 0};
        final Runnable render =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        final Runnable self = this;

                        HorizontalScrollView capScroll = new HorizontalScrollView(activity);
                        capScroll.setHorizontalScrollBarEnabled(false);
                        LinearLayout capRow = new LinearLayout(activity);
                        capRow.setOrientation(LinearLayout.HORIZONTAL);
                        for (int i = 0; i < caps.length; i++) {
                            final int cVal = caps[i];
                            boolean sel = activeCap[0] == cVal;
                            TextView chip =
                                    makePillBtn(
                                            activity,
                                            cVal == 0 ? "Uncapped" : ("±" + cVal + " Pt Cap"),
                                            sel ? GOLD : 0xFF172233,
                                            sel ? GOLD_DARK_FG : Color.WHITE,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    activeCap[0] = cVal;
                                                    prefs.edit()
                                                            .putInt(KEY_TIEBREAKER_CAP, cVal)
                                                            .apply();
                                                    self.run();
                                                }
                                            });
                            LinearLayout.LayoutParams lp =
                                    new LinearLayout.LayoutParams(
                                            ViewGroup.LayoutParams.WRAP_CONTENT,
                                            ViewGroup.LayoutParams.WRAP_CONTENT);
                            lp.rightMargin = dp(activity, 6);
                            capRow.addView(chip, lp);
                        }
                        capScroll.addView(capRow);
                        body.addView(capScroll);

                        if (saved.isEmpty()) {
                            TextView tvEmpty = new TextView(activity);
                            tvEmpty.setText(
                                    "0 saved games yet (zero artificial standings). Save games on the Saved Games tab to compute Head-to-Head + Capped Point-Differential tiebreakers inside each Organization section.");
                            tvEmpty.setTextColor(0xFFCBD5E1);
                            tvEmpty.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.2f);
                            tvEmpty.setPadding(0, dp(activity, 14), 0, 0);
                            body.addView(tvEmpty);
                            return;
                        }

                        for (int i = 0; i < orgGroups.size(); i++) {
                            FootballRulesEngine.OrganizationGroup grp = orgGroups.get(i);
                            Set<String> ids = new HashSet<>();
                            for (int j = 0; j < grp.levels.size(); j++) {
                                ids.add(grp.levels.get(j).id);
                            }
                            List<SidelineDatabaseHelper.SavedGameSummary> sub = new ArrayList<>();
                            for (int k = 0; k < saved.size(); k++) {
                                if (ids.contains(saved.get(k).levelId)) sub.add(saved.get(k));
                            }
                            if (sub.isEmpty()) continue;

                            LinearLayout sec = new LinearLayout(activity);
                            sec.setOrientation(LinearLayout.VERTICAL);
                            sec.setPadding(
                                    dp(activity, 13), dp(activity, 11), dp(activity, 13), dp(activity, 11));
                            sec.setBackground(
                                    roundedBg(
                                            CARD_SURFACE,
                                            grp.accentColor,
                                            dp(activity, 2),
                                            dp(activity, 15)));
                            LinearLayout.LayoutParams sLp =
                                    new LinearLayout.LayoutParams(
                                            ViewGroup.LayoutParams.MATCH_PARENT,
                                            ViewGroup.LayoutParams.WRAP_CONTENT);
                            sLp.topMargin = dp(activity, 11);

                            TextView tvH = new TextView(activity);
                            tvH.setText(grp.title.toUpperCase(Locale.US));
                            tvH.setTextColor(grp.accentColor);
                            tvH.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
                            tvH.setTypeface(Typeface.DEFAULT_BOLD);
                            sec.addView(tvH);

                            List<TieRow> rows = computeCappedStandings(sub, activeCap[0]);
                            for (int r = 0; r < rows.size(); r++) {
                                TieRow tr = rows.get(r);
                                TextView line = new TextView(activity);
                                String diff =
                                        tr.cappedDiff > 0
                                                ? ("+" + tr.cappedDiff)
                                                : String.valueOf(tr.cappedDiff);
                                line.setText(
                                        "#"
                                                + (r + 1)
                                                + " "
                                                + tr.team
                                                + " ("
                                                + tr.w
                                                + "-"
                                                + tr.l
                                                + (tr.t > 0 ? ("-" + tr.t) : "")
                                                + ")  •  Capped Diff: "
                                                + diff
                                                + "  •  PA: "
                                                + tr.pa);
                                line.setTextColor(Color.WHITE);
                                line.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
                                line.setTypeface(Typeface.DEFAULT_BOLD);
                                line.setPadding(0, dp(activity, 6), 0, 0);
                                sec.addView(line);
                            }
                            body.addView(sec, sLp);
                        }
                    }
                };
        render.run();
        dlg.show();
    }

    // =========================================================================
    // 7. TAILGATE & TEAM-MEAL POTLUCK SIGN-UP BOARD (ZERO CALENDAR SPAM)
    // =========================================================================
    private static final String[][] POTLUCK_STATIONS = {
        {"main_subs", "Main Dish / Postgame Subs & Wraps", String.valueOf(GOLD)},
        {"hydration", "Hydration, Sports Drinks & Water Jugs", String.valueOf(SKY)},
        {"halftime_fruit", "Halftime Orange Slices, Bananas & Fruit", String.valueOf(EMERALD)},
        {"plates_ice", "Plates, Napkins, Cups & Ice Bags", String.valueOf(PURPLE)},
        {"canopy_tent", "Sideline Shade Canopy & Folding Tables", String.valueOf(ORANGE)}
    };

    public static void showTailgatePotluckBoardSheet(
            final Activity activity, final UiTheme theme, final GameState game) {
        final SharedPreferences prefs = activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        JSONObject parsed;
        try {
            parsed = new JSONObject(prefs.getString(KEY_POTLUCK, "{}"));
        } catch (Exception e) {
            parsed = new JSONObject();
        }
        final JSONObject board = parsed;

        LinearLayout body = new LinearLayout(activity);
        Dialog dlg =
                createV73Sheet(
                        activity,
                        "Tailgate & Team-Meal Potluck Board",
                        "Separated Hospitality Stations • Allergy-Safe Tags • 0 Calendar Writes",
                        body);

        final List<EditText[]> textPairs = new ArrayList<>();
        final List<CheckBox> nutChecks = new ArrayList<>();

        for (int i = 0; i < POTLUCK_STATIONS.length; i++) {
            String[] st = POTLUCK_STATIONS[i];
            int accent = Integer.parseInt(st[2]);
            JSONObject rec = board.optJSONObject(st[0]);

            LinearLayout card = new LinearLayout(activity);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(dp(activity, 12), dp(activity, 10), dp(activity, 12), dp(activity, 10));
            card.setBackground(roundedBg(CARD_SURFACE, accent, dp(activity, 2), dp(activity, 14)));
            LinearLayout.LayoutParams cLp =
                    new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT);
            cLp.bottomMargin = dp(activity, 10);

            TextView tvT = new TextView(activity);
            tvT.setText(st[1]);
            tvT.setTextColor(accent);
            tvT.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.6f);
            tvT.setTypeface(Typeface.DEFAULT_BOLD);
            card.addView(tvT);

            CheckBox cb = new CheckBox(activity);
            cb.setText("Nut-Free / Allergy-Safe");
            cb.setTextColor(EMERALD);
            cb.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.4f);
            cb.setChecked(rec == null || rec.optBoolean("nutFree", true));
            nutChecks.add(cb);
            card.addView(cb);

            LinearLayout row = new LinearLayout(activity);
            row.setOrientation(LinearLayout.HORIZONTAL);
            EditText etFam =
                    makeInput(
                            activity,
                            "Family Name",
                            rec != null ? rec.optString("family", "") : "",
                            InputType.TYPE_CLASS_TEXT);
            EditText etItem =
                    makeInput(
                            activity,
                            "Item / Qty",
                            rec != null ? rec.optString("item", "") : "",
                            InputType.TYPE_CLASS_TEXT);
            textPairs.add(new EditText[] {etFam, etItem});

            LinearLayout.LayoutParams p1 =
                    new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            p1.rightMargin = dp(activity, 6);
            row.addView(etFam, p1);
            row.addView(
                    etItem,
                    new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.2f));
            card.addView(row);
            body.addView(card, cLp);
        }

        final Runnable persist =
                new Runnable() {
                    @Override
                    public void run() {
                        try {
                            for (int i = 0; i < POTLUCK_STATIONS.length; i++) {
                                JSONObject r = new JSONObject();
                                r.put("family", textPairs.get(i)[0].getText().toString().trim());
                                r.put("item", textPairs.get(i)[1].getText().toString().trim());
                                r.put("nutFree", nutChecks.get(i).isChecked());
                                board.put(POTLUCK_STATIONS[i][0], r);
                            }
                            prefs.edit().putString(KEY_POTLUCK, board.toString()).apply();
                        } catch (Exception ignored) {
                        }
                    }
                };

        for (int i = 0; i < nutChecks.size(); i++) {
            nutChecks
                    .get(i)
                    .setOnCheckedChangeListener(
                            new CompoundButton.OnCheckedChangeListener() {
                                @Override
                                public void onCheckedChanged(
                                        CompoundButton buttonView, boolean isChecked) {
                                    persist.run();
                                }
                            });
        }

        LinearLayout act = new LinearLayout(activity);
        act.setOrientation(LinearLayout.HORIZONTAL);

        TextView btnShare =
                makePillBtn(
                        activity,
                        "Share Group-Chat List",
                        0xFF172233,
                        Color.WHITE,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                persist.run();
                                String matchup =
                                        game != null
                                                ? (game.awayName + " @ " + game.homeName)
                                                : "Gameday";
                                StringBuilder sb = new StringBuilder();
                                sb.append("TEAM POTLUCK & HALFTIME SNACKS — ")
                                        .append(matchup)
                                        .append("\n");
                                for (int i = 0; i < POTLUCK_STATIONS.length; i++) {
                                    JSONObject r = board.optJSONObject(POTLUCK_STATIONS[i][0]);
                                    String fam = r != null ? r.optString("family") : "";
                                    String item = r != null ? r.optString("item") : "";
                                    boolean nf = r == null || r.optBoolean("nutFree", true);
                                    sb.append("• ")
                                            .append(POTLUCK_STATIONS[i][1])
                                            .append(": ")
                                            .append(
                                                    fam.isEmpty()
                                                            ? "OPEN"
                                                            : (fam
                                                                    + (item.isEmpty()
                                                                            ? ""
                                                                            : (" (" + item + ")"))))
                                            .append(nf ? " [Nut-Free]\n" : "\n");
                                }
                                Intent send = new Intent(Intent.ACTION_SEND);
                                send.setType("text/plain");
                                send.putExtra(Intent.EXTRA_TEXT, sb.toString());
                                activity.startActivity(
                                        Intent.createChooser(send, "Share Team Potluck Sheet"));
                            }
                        });
        LinearLayout.LayoutParams sLp =
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        sLp.rightMargin = dp(activity, 8);
        act.addView(btnShare, sLp);

        act.addView(
                makePillBtn(
                        activity,
                        "Export Potluck PNG",
                        GOLD,
                        GOLD_DARK_FG,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                persist.run();
                                exportPotluckPng(activity, game, board);
                            }
                        }),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        body.addView(act);

        dlg.show();
    }

    private static void exportPotluckPng(Activity activity, GameState game, JSONObject board) {
        Bitmap bmp = Bitmap.createBitmap(1080, 1350, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        c.drawColor(DEEP_SURFACE);

        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(GOLD);
        p.setTextSize(38f);
        p.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        c.drawText("TAILGATE & TEAM-MEAL POTLUCK SIGN-UP BOARD", 56f, 88f, p);

        p.setColor(SKY);
        p.setTextSize(26f);
        c.drawText(
                game != null ? (game.awayName + " @ " + game.homeName) : "Gameday Potluck",
                56f,
                132f,
                p);

        for (int i = 0; i < POTLUCK_STATIONS.length; i++) {
            int accent = Integer.parseInt(POTLUCK_STATIONS[i][2]);
            JSONObject r = board.optJSONObject(POTLUCK_STATIONS[i][0]);
            String fam =
                    (r != null && !r.optString("family").isEmpty())
                            ? r.optString("family")
                            : "OPEN SLOT";
            String item = (r != null && !r.optString("item").isEmpty()) ? r.optString("item") : "—";
            boolean nf = r == null || r.optBoolean("nutFree", true);

            float top = 185f + i * 212f;
            p.setColor(0xFF111C2B);
            c.drawRoundRect(new RectF(56f, top, 1024f, top + 180f), 16f, 16f, p);

            p.setColor(accent);
            c.drawRect(56f, top, 68f, top + 180f, p);
            p.setTextSize(27f);
            c.drawText(POTLUCK_STATIONS[i][1].toUpperCase(Locale.US), 90f, top + 48f, p);

            p.setColor(Color.WHITE);
            p.setTextSize(24f);
            c.drawText("Family: " + fam + "   •   Item: " + item, 90f, top + 102f, p);

            p.setColor(nf ? EMERALD : GOLD);
            p.setTextSize(21f);
            c.drawText(
                    nf ? "✓ NUT-FREE / ALLERGY-SAFE" : "ALLERGY NOTE: CHECK INGREDIENTS",
                    90f,
                    top + 148f,
                    p);
        }
        saveAndShareBitmapPng(
                activity, bmp, "Sideline_Team_Potluck", "Share Team Potluck Poster");
    }
}
