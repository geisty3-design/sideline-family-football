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
import java.util.Date;
import java.util.List;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Sideline Family V8.0 Major Release (Wave 18 — Priority #1: Live Gameday Rule Automation & Emergency Readiness):
 * 1. Automatic Mercy-Rule & Running-Clock Engine (Separated by Organization + Coaches' Agreement Override)
 * 2. One-Tap Stadium AED, Ambulance Gate & 911 Emergency Card (2-Sec Dispatcher Readout + Dial 911 + PNG)
 * 3. End-of-Half / 4th-Quarter 10-Second Clock Runoff & Untimed-Down Referee Advisor (+1-Tap -10s Runoff)
 * 4. Away-Game Road-Trip & Cleat/Jersey Logistics Card (Parent SMS + 1080x1350 PNG, 0 Calendar Spam)
 * 5. Multi-Kid "My Athletes" Family Quick-Switcher (1-Tap Switch Division Rulebook, Team Name & Highlight Color)
 * 6. Pre-Game Warmup Choreography & Kickoff Countdown (5-Block Turf Sequence + Live Countdown)
 * 7. Referee & Head-Coach Pre-Game Certification Checklist (Equipment, Stripers, MPR, AED & Captains Sign-Off)
 * Strictly zero artificial/pre-populated numbers or automatic Google Calendar writes.
 */
public final class Wave18V8MajorSuite {

    public interface ClockRunoffCallback {
        void onApplyTenSecondRunoff();
    }

    public interface MultiKidSwitchCallback {
        void onSwitchToAthletePreset(
                String athleteName,
                String jersey,
                String teamName,
                String levelId,
                String teamColorHex);
    }

    public interface MercyToggleCallback {
        void onMercyRunningClockChanged();
    }

    private static final String PREFS_NAME = "sideline_v80_major_suite_v1";
    private static final String KEY_RUNNING_CLOCK_LOCK = "manual_running_clock_lock";
    private static final String KEY_AED_CARD = "aed_emergency_card_json";
    private static final String KEY_ROAD_TRIP = "road_trip_logistics_json";
    private static final String KEY_MULTI_KID = "multi_kid_profiles_json";
    private static final String KEY_WARMUP = "pregame_warmup_json";
    private static final String KEY_PREGAME_CERT = "pregame_certification_json";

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

    private Wave18V8MajorSuite() {}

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

    private static Dialog createV80Sheet(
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

    // =========================================================================
    // 1. AUTOMATIC MERCY-RULE & RUNNING-CLOCK ENGINE (BY ORGANIZATION)
    // =========================================================================
    public static int resolveMercyThreshold(GameState game) {
        if (game == null) return 0;
        FootballRulesEngine.LevelSpec lvl = FootballRulesEngine.getLevelById(game.levelId);
        if (lvl.mercyDiff > 0) return lvl.mercyDiff;
        String lid = lvl.id;
        if ("bayfl_flag".equals(lid)) return 28;
        if (lid.startsWith("bayfl_")) return 22;
        if (lid.contains("flag") || "passing_7v7".equals(lid) || "backyard".equals(lid)) return 28;
        if ("youth_tackle".equals(lid) || "middle_school".equals(lid)) return 28;
        if ("six_man".equals(lid)) return 45;
        if ("high_school".equals(lid) || "eight_man".equals(lid)) return 35;
        return 0;
    }

    public static boolean isManualRunningClockOverride(Context ctx) {
        if (ctx == null) return false;
        return ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getBoolean(KEY_RUNNING_CLOCK_LOCK, false);
    }

    public static boolean isEffectiveRunningClockActive(Context ctx, GameState game) {
        if (isManualRunningClockOverride(ctx)) return true;
        if (game == null) return false;
        int threshold = resolveMercyThreshold(game);
        if (threshold <= 0) return false;
        boolean inSecondHalf = game.totalPeriods == 2 ? game.period >= 2 : game.period >= 3;
        int diff = Math.abs(game.awayScore - game.homeScore);
        return inSecondHalf && diff >= threshold;
    }

    public static void showMercyAndRunningClockSheet(
            final Activity activity,
            final UiTheme theme,
            final GameState game,
            final MercyToggleCallback callback) {
        final SharedPreferences prefs = activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        final LinearLayout body = new LinearLayout(activity);
        final Dialog dlg =
                createV80Sheet(
                        activity,
                        "Mercy-Rule & Running-Clock Engine",
                        "Live Differential Trigger • Separated by Governing Organization",
                        body);

        final Runnable render =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        final Runnable self = this;

                        FootballRulesEngine.LevelSpec lvl =
                                FootballRulesEngine.getLevelById(
                                        game != null ? game.levelId : "youth_flag");
                        int diff =
                                game != null ? Math.abs(game.awayScore - game.homeScore) : 0;
                        int threshold = resolveMercyThreshold(game);
                        boolean inSecondHalf =
                                game != null
                                        && (game.totalPeriods == 2
                                                ? game.period >= 2
                                                : game.period >= 3);
                        boolean triggered = threshold > 0 && inSecondHalf && diff >= threshold;
                        final boolean manual = prefs.getBoolean(KEY_RUNNING_CLOCK_LOCK, false);
                        boolean effective = triggered || manual;

                        String spreadTxt =
                                (game == null || game.awayScore == game.homeScore)
                                        ? "Tied 0 pt spread"
                                        : ((game.awayScore > game.homeScore
                                                        ? game.awayName
                                                        : game.homeName)
                                                + " +"
                                                + diff);

                        LinearLayout statusCard = new LinearLayout(activity);
                        statusCard.setOrientation(LinearLayout.VERTICAL);
                        statusCard.setGravity(Gravity.CENTER_HORIZONTAL);
                        statusCard.setPadding(
                                dp(activity, 14), dp(activity, 14), dp(activity, 14), dp(activity, 14));
                        statusCard.setBackground(
                                roundedBg(
                                        effective ? 0xFF28200D : CARD_SURFACE,
                                        effective ? GOLD : EMERALD,
                                        dp(activity, 2),
                                        dp(activity, 16)));

                        TextView tvK = new TextView(activity);
                        tvK.setText(lvl.fullName.toUpperCase(Locale.US) + "  •  " + spreadTxt);
                        tvK.setTextColor(0xFFCBD5E1);
                        tvK.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.2f);
                        tvK.setTypeface(Typeface.DEFAULT_BOLD);
                        tvK.setGravity(Gravity.CENTER);
                        statusCard.addView(tvK);

                        TextView tvV = new TextView(activity);
                        if (triggered) {
                            tvV.setText(
                                    "RUNNING CLOCK ACTIVE ("
                                            + diff
                                            + " >= "
                                            + threshold
                                            + " PT 2H CAP)");
                        } else if (manual) {
                            tvV.setText("MANUAL RUNNING-CLOCK OVERRIDE ACTIVE");
                        } else if (threshold > 0) {
                            tvV.setText(
                                    "STANDARD CLOCK ("
                                            + Math.max(0, threshold - diff)
                                            + " PTS BELOW 2H MERCY CAP)");
                        } else {
                            tvV.setText("STANDARD STOP-CLOCK RULEBOOK");
                        }
                        tvV.setTextColor(effective ? GOLD : EMERALD);
                        tvV.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f);
                        tvV.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
                        tvV.setGravity(Gravity.CENTER);
                        tvV.setPadding(0, dp(activity, 5), 0, 0);
                        statusCard.addView(tvV);
                        body.addView(statusCard);

                        TextView btnToggle =
                                makePillBtn(
                                        activity,
                                        manual
                                                ? "Manual Running Clock: ON (Tap for Standard)"
                                                : "Enable Manual Running Clock (Coaches Agreement)",
                                        manual ? GOLD : 0xFF172233,
                                        manual ? GOLD_DARK_FG : Color.WHITE,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                prefs.edit()
                                                        .putBoolean(
                                                                KEY_RUNNING_CLOCK_LOCK, !manual)
                                                        .apply();
                                                if (callback != null) {
                                                    callback.onMercyRunningClockChanged();
                                                }
                                                self.run();
                                            }
                                        });
                        LinearLayout.LayoutParams tLp =
                                new LinearLayout.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.WRAP_CONTENT);
                        tLp.topMargin = dp(activity, 10);
                        tLp.bottomMargin = dp(activity, 12);
                        body.addView(btnToggle, tLp);

                        String[][] orgRules = {
                            {
                                "BAYFL Youth (7 Divisions)",
                                "22+ pts (BAYFL Tackle Sportsmanship) / 35+ PIAA Mercy in 2nd Half → Continuous clock & lopsided-score management.",
                                String.valueOf(GOLD)
                            },
                            {
                                "Flag & 7v7 Organizations",
                                "28+ pts in 2nd Half → Continuous running clock (or mercy final inside 2:00 warning in NFL FLAG).",
                                String.valueOf(SKY)
                            },
                            {
                                "Youth & Middle School Tackle",
                                "28+ pts in 2nd Half → Continuous running clock except timeouts, injuries, scores, and quarter breaks.",
                                String.valueOf(EMERALD)
                            },
                            {
                                "High School (NFHS / 8-Man / 6-Man)",
                                "35+ pts in 2nd Half (11v11/8-Man) or 45+ pts (6-Man) → Official state association running clock.",
                                String.valueOf(ORANGE)
                            },
                            {
                                "College (NCAA D1–D3)",
                                "NCAA Rule 3-2-2: No automatic point cap; periods may be shortened by mutual coach & referee agreement.",
                                String.valueOf(0xFF60A5FA)
                            },
                            {
                                "Pro (NFL & Arena)",
                                "Professional Rulebook: No point-differential mercy or running clock at any score margin.",
                                String.valueOf(PURPLE)
                            }
                        };

                        for (int i = 0; i < orgRules.length; i++) {
                            int accent = Integer.parseInt(orgRules[i][2]);
                            LinearLayout card = new LinearLayout(activity);
                            card.setOrientation(LinearLayout.VERTICAL);
                            card.setPadding(
                                    dp(activity, 12),
                                    dp(activity, 9),
                                    dp(activity, 12),
                                    dp(activity, 9));
                            card.setBackground(
                                    roundedBg(CARD_SURFACE, accent, dp(activity, 2), dp(activity, 13)));
                            LinearLayout.LayoutParams cLp =
                                    new LinearLayout.LayoutParams(
                                            ViewGroup.LayoutParams.MATCH_PARENT,
                                            ViewGroup.LayoutParams.WRAP_CONTENT);
                            cLp.bottomMargin = dp(activity, 8);

                            TextView tvT = new TextView(activity);
                            tvT.setText(orgRules[i][0]);
                            tvT.setTextColor(accent);
                            tvT.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
                            tvT.setTypeface(Typeface.DEFAULT_BOLD);
                            card.addView(tvT);

                            TextView tvD = new TextView(activity);
                            tvD.setText(orgRules[i][1]);
                            tvD.setTextColor(0xFFCBD5E1);
                            tvD.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.4f);
                            card.addView(tvD);
                            body.addView(card, cLp);
                        }
                    }
                };
        render.run();
        dlg.show();
    }

    // =========================================================================
    // 2. ONE-TAP STADIUM AED, AMBULANCE GATE & 911 EMERGENCY CARD
    // =========================================================================
    public static void showStadiumAedEmergencyCardSheet(
            final Activity activity, final UiTheme theme, final GameState game) {
        final SharedPreferences prefs = activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        JSONObject parsed;
        try {
            parsed = new JSONObject(prefs.getString(KEY_AED_CARD, "{}"));
        } catch (Exception e) {
            parsed = new JSONObject();
        }
        final JSONObject st = parsed;

        final LinearLayout body = new LinearLayout(activity);
        final Dialog dlg =
                createV80Sheet(
                        activity,
                        "Stadium AED, Ambulance Gate & 911 Card",
                        "2-Second Sideline Emergency Dispatcher Readout & Venue Medical Plan",
                        body);

        final Runnable render =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        final Runnable self = this;

                        String venue = st.optString("venueName", "");
                        String addr = st.optString("streetAddress", "");
                        String gate = st.optString("emsGateAccess", "");
                        String aed = st.optString("aedLocation", "");
                        String trn = st.optString("trainerContact", "");

                        LinearLayout redCard = new LinearLayout(activity);
                        redCard.setOrientation(LinearLayout.VERTICAL);
                        redCard.setPadding(
                                dp(activity, 13), dp(activity, 12), dp(activity, 13), dp(activity, 12));
                        redCard.setBackground(
                                roundedBg(0xFF2B1218, CRIMSON, dp(activity, 2), dp(activity, 16)));

                        LinearLayout topRow = new LinearLayout(activity);
                        topRow.setOrientation(LinearLayout.HORIZONTAL);
                        topRow.setGravity(Gravity.CENTER_VERTICAL);

                        TextView tvRead = new TextView(activity);
                        tvRead.setText(
                                "READ TO 911 DISPATCHER:\n"
                                        + (venue.isEmpty() ? "Set Stadium Venue Below" : venue));
                        tvRead.setTextColor(Color.WHITE);
                        tvRead.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
                        tvRead.setTypeface(Typeface.DEFAULT_BOLD);
                        topRow.addView(
                                tvRead,
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                        topRow.addView(
                                makePillBtn(
                                        activity,
                                        "DIAL 911",
                                        CRIMSON,
                                        Color.WHITE,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                Intent dial =
                                                        new Intent(
                                                                Intent.ACTION_DIAL,
                                                                Uri.parse("tel:911"));
                                                activity.startActivity(dial);
                                            }
                                        }));
                        redCard.addView(topRow);

                        TextView tvFacts = new TextView(activity);
                        tvFacts.setText(
                                "• Address: "
                                        + (addr.isEmpty() ? "—" : addr)
                                        + "\n• EMS Gate: "
                                        + (gate.isEmpty() ? "—" : gate)
                                        + "\n• Nearest AED: "
                                        + (aed.isEmpty() ? "—" : aed)
                                        + "\n• Medical Lead: "
                                        + (trn.isEmpty() ? "—" : trn));
                        tvFacts.setTextColor(0xFFF8FAFC);
                        tvFacts.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
                        tvFacts.setPadding(0, dp(activity, 8), 0, 0);
                        redCard.addView(tvFacts);
                        body.addView(redCard);

                        final EditText etVenue =
                                makeInput(
                                        activity,
                                        "Stadium / Complex & Field #",
                                        venue,
                                        InputType.TYPE_CLASS_TEXT);
                        final EditText etAddr =
                                makeInput(
                                        activity,
                                        "Exact Street Address / Cross-Street",
                                        addr,
                                        InputType.TYPE_CLASS_TEXT);
                        final EditText etGate =
                                makeInput(
                                        activity,
                                        "EMS Ambulance Gate / Padlock Note",
                                        gate,
                                        InputType.TYPE_CLASS_TEXT);
                        final EditText etAed =
                                makeInput(
                                        activity,
                                        "Nearest AED Location (e.g. Concession Wall)",
                                        aed,
                                        InputType.TYPE_CLASS_TEXT);
                        final EditText etTrn =
                                makeInput(
                                        activity,
                                        "Athletic Trainer / Medical Contact",
                                        trn,
                                        InputType.TYPE_CLASS_TEXT);

                        EditText[] fields = {etVenue, etAddr, etGate, etAed, etTrn};
                        for (int i = 0; i < fields.length; i++) {
                            LinearLayout.LayoutParams lp =
                                    new LinearLayout.LayoutParams(
                                            ViewGroup.LayoutParams.MATCH_PARENT,
                                            ViewGroup.LayoutParams.WRAP_CONTENT);
                            lp.topMargin = dp(activity, 8);
                            body.addView(fields[i], lp);
                        }

                        final Runnable persist =
                                new Runnable() {
                                    @Override
                                    public void run() {
                                        try {
                                            st.put(
                                                    "venueName",
                                                    etVenue.getText().toString().trim());
                                            st.put(
                                                    "streetAddress",
                                                    etAddr.getText().toString().trim());
                                            st.put(
                                                    "emsGateAccess",
                                                    etGate.getText().toString().trim());
                                            st.put(
                                                    "aedLocation",
                                                    etAed.getText().toString().trim());
                                            st.put(
                                                    "trainerContact",
                                                    etTrn.getText().toString().trim());
                                            prefs.edit()
                                                    .putString(KEY_AED_CARD, st.toString())
                                                    .apply();
                                        } catch (Exception ignored) {
                                        }
                                    }
                                };

                        LinearLayout actRow = new LinearLayout(activity);
                        actRow.setOrientation(LinearLayout.HORIZONTAL);
                        actRow.setPadding(0, dp(activity, 10), 0, 0);

                        TextView btnSave =
                                makePillBtn(
                                        activity,
                                        "Save Card",
                                        EMERALD,
                                        GOLD_DARK_FG,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                persist.run();
                                                Toast.makeText(
                                                                activity,
                                                                "Saved Stadium AED Card!",
                                                                Toast.LENGTH_SHORT)
                                                        .show();
                                                self.run();
                                            }
                                        });
                        TextView btnShare =
                                makePillBtn(
                                        activity,
                                        "Share Text",
                                        0xFF172233,
                                        Color.WHITE,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                persist.run();
                                                String msg =
                                                        "SIDELINE EAP & AED CARD — "
                                                                + st.optString("venueName", "Venue")
                                                                + "\n• Address: "
                                                                + st.optString("streetAddress", "—")
                                                                + "\n• EMS Gate: "
                                                                + st.optString("emsGateAccess", "—")
                                                                + "\n• Nearest AED: "
                                                                + st.optString("aedLocation", "—")
                                                                + "\n• Medical Lead: "
                                                                + st.optString("trainerContact", "—");
                                                Intent send = new Intent(Intent.ACTION_SEND);
                                                send.setType("text/plain");
                                                send.putExtra(Intent.EXTRA_TEXT, msg);
                                                activity.startActivity(
                                                        Intent.createChooser(
                                                                send, "Share Sideline AED Card"));
                                            }
                                        });
                        TextView btnPng =
                                makePillBtn(
                                        activity,
                                        "Export PNG",
                                        GOLD,
                                        GOLD_DARK_FG,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                persist.run();
                                                exportAedCardPng(activity, st);
                                            }
                                        });

                        LinearLayout.LayoutParams a1 =
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                        a1.rightMargin = dp(activity, 6);
                        LinearLayout.LayoutParams a2 =
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                        a2.rightMargin = dp(activity, 6);
                        actRow.addView(btnSave, a1);
                        actRow.addView(btnShare, a2);
                        actRow.addView(
                                btnPng,
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        body.addView(actRow);
                    }
                };
        render.run();
        dlg.show();
    }

    private static void exportAedCardPng(Activity activity, JSONObject st) {
        Bitmap bmp = Bitmap.createBitmap(1080, 1350, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        c.drawColor(DEEP_SURFACE);

        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(CRIMSON);
        c.drawRect(0f, 0f, 1080f, 150f, p);

        p.setColor(Color.WHITE);
        p.setTextSize(42f);
        p.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        c.drawText("SIDELINE EMERGENCY & AED ACTION CARD", 56f, 94f, p);

        String[][] rows = {
            {"VENUE / FIELD", st.optString("venueName", "—"), String.valueOf(GOLD)},
            {"911 STREET ADDRESS", st.optString("streetAddress", "—"), String.valueOf(Color.WHITE)},
            {"EMS AMBULANCE GATE", st.optString("emsGateAccess", "—"), String.valueOf(SKY)},
            {"NEAREST AED DEFIBRILLATOR", st.optString("aedLocation", "—"), String.valueOf(EMERALD)},
            {"ATHLETIC TRAINER / MEDICAL", st.optString("trainerContact", "—"), String.valueOf(GOLD)}
        };
        for (int i = 0; i < rows.length; i++) {
            float top = 205f + i * 210f;
            int col = Integer.parseInt(rows[i][2]);
            p.setColor(0xFF111C2B);
            c.drawRoundRect(new RectF(56f, top, 1024f, top + 178f), 16f, 16f, p);
            p.setColor(col);
            c.drawRect(56f, top, 68f, top + 178f, p);
            p.setTextSize(24f);
            c.drawText(rows[i][0], 92f, top + 52f, p);
            p.setColor(Color.WHITE);
            p.setTextSize(29f);
            String val = rows[i][1].isEmpty() ? "—" : rows[i][1];
            if (val.length() > 46) val = val.substring(0, 46);
            c.drawText(val, 92f, top + 118f, p);
        }
        saveAndShareBitmapPng(
                activity, bmp, "Sideline_AED_Emergency_Card", "Share Sideline AED & 911 Card");
    }

    // =========================================================================
    // 3. END-OF-HALF 10-SECOND CLOCK RUNOFF & UNTIMED-DOWN REFEREE ADVISOR
    // =========================================================================
    public static void showEndOfHalfRunoffAdvisorSheet(
            final Activity activity,
            final UiTheme theme,
            final GameState game,
            final ClockRunoffCallback callback) {
        final boolean[] offenseFoul = {true};
        final boolean[] clockRunning = {true};

        final LinearLayout body = new LinearLayout(activity);
        final Dialog dlg =
                createV80Sheet(
                        activity,
                        "10-Second Runoff & Untimed-Down Advisor",
                        "End-of-Half Clock Administration by Active Rulebook",
                        body);

        final Runnable render =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        final Runnable self = this;

                        String lid = game != null ? game.levelId : "youth_flag";
                        FootballRulesEngine.LevelSpec lvl = FootballRulesEngine.getLevelById(lid);
                        int secLeft = game != null ? game.clockSeconds : 45;
                        int period = game != null ? game.period : 2;
                        boolean isNfl = "pro_nfl".equals(lid) || "arena_indoor".equals(lid);
                        boolean isNcaa = "college".equals(lid);
                        boolean isFlag = lid.contains("flag");
                        boolean isHsOrYouth = !isNfl && !isNcaa && !isFlag;

                        boolean inWindow =
                                isNfl
                                        ? (secLeft <= 120 && (period == 2 || period >= 4))
                                        : ((isNcaa || isFlag) && secLeft < 60);
                        boolean triggers = inWindow && clockRunning[0] && offenseFoul[0];

                        String verdict;
                        if (isHsOrYouth) {
                            verdict =
                                    lvl.shortName
                                            + " follows NFHS / Youth timing: NO 10-second runoff rule exists. Start clock on ready-for-play or snap per foul status.";
                        } else if (!inWindow) {
                            verdict =
                                    "Outside end-of-half runoff window ("
                                            + GameState.formatClock(secLeft)
                                            + " remaining) — NO 10-second runoff.";
                        } else if (!clockRunning[0]) {
                            verdict =
                                    "Clock was ALREADY STOPPED prior to the foul — NO 10-second runoff.";
                        } else if (triggers) {
                            verdict =
                                    secLeft <= 10
                                            ? "10-SECOND RUNOFF TRIGGERED (<=10s left) → HALF/GAME ENDS unless offense spends 1 Timeout!"
                                            : ("10-SECOND RUNOFF TRIGGERED → Subtract 10s (new clock "
                                                    + GameState.formatClock(secLeft - 10)
                                                    + ") OR charge 1 Timeout to avoid runoff.");
                        } else {
                            verdict =
                                    "Defensive foul does NOT trigger an offensive 10-second runoff.";
                        }

                        String untimed =
                                !offenseFoul[0]
                                        ? "0:00 Rule: Accepted DEFENSIVE live-ball foul awards 1 MANDATORY UNTIMED DOWN (period cannot end on accepted defensive foul)."
                                        : "0:00 Rule: Accepted OFFENSIVE live-ball foul at 0:00 ENDS THE HALF/GAME (no untimed down).";

                        LinearLayout box = new LinearLayout(activity);
                        box.setOrientation(LinearLayout.VERTICAL);
                        box.setPadding(
                                dp(activity, 14), dp(activity, 12), dp(activity, 14), dp(activity, 12));
                        box.setBackground(
                                roundedBg(
                                        CARD_SURFACE,
                                        triggers ? CRIMSON : GOLD,
                                        dp(activity, 2),
                                        dp(activity, 16)));

                        TextView tvR = new TextView(activity);
                        tvR.setText(verdict);
                        tvR.setTextColor(Color.WHITE);
                        tvR.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.4f);
                        tvR.setTypeface(Typeface.DEFAULT_BOLD);
                        box.addView(tvR);

                        TextView tvU = new TextView(activity);
                        tvU.setText(untimed);
                        tvU.setTextColor(EMERALD);
                        tvU.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
                        tvU.setTypeface(Typeface.DEFAULT_BOLD);
                        tvU.setPadding(0, dp(activity, 8), 0, 0);
                        box.addView(tvU);
                        body.addView(box);

                        LinearLayout toggles = new LinearLayout(activity);
                        toggles.setOrientation(LinearLayout.HORIZONTAL);
                        toggles.setPadding(0, dp(activity, 10), 0, dp(activity, 10));

                        LinearLayout.LayoutParams lp1 =
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                        lp1.rightMargin = dp(activity, 8);
                        toggles.addView(
                                makePillBtn(
                                        activity,
                                        "Foul: " + (offenseFoul[0] ? "OFFENSE" : "DEFENSE"),
                                        0xFF172233,
                                        GOLD,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                offenseFoul[0] = !offenseFoul[0];
                                                self.run();
                                            }
                                        }),
                                lp1);

                        toggles.addView(
                                makePillBtn(
                                        activity,
                                        "Prior Clock: " + (clockRunning[0] ? "RUNNING" : "STOPPED"),
                                        0xFF172233,
                                        SKY,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                clockRunning[0] = !clockRunning[0];
                                                self.run();
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        body.addView(toggles);

                        body.addView(
                                makePillBtn(
                                        activity,
                                        "Apply -10s Clock Runoff to Scoreboard",
                                        CRIMSON,
                                        Color.WHITE,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                if (callback != null) {
                                                    callback.onApplyTenSecondRunoff();
                                                }
                                                self.run();
                                            }
                                        }));
                    }
                };
        render.run();
        dlg.show();
    }

    // =========================================================================
    // 4. AWAY-GAME ROAD-TRIP & CLEAT/JERSEY LOGISTICS CARD (0 CALENDAR SPAM)
    // =========================================================================
    public static void showRoadTripLogisticsSheet(
            final Activity activity, final UiTheme theme, final GameState game) {
        final SharedPreferences prefs = activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        JSONObject parsed;
        try {
            parsed = new JSONObject(prefs.getString(KEY_ROAD_TRIP, "{}"));
        } catch (Exception e) {
            parsed = new JSONObject();
        }
        final JSONObject st = parsed;

        final String[] cleats = {
            "Artificial Turf — Molded Rubber Cleats Only",
            "Natural Grass — Molded / All-Purpose Cleats",
            "Wet Grass / Mud — Long Molded + Extra Socks",
            "Indoor Fieldhouse — Turf Flats / Court Shoes"
        };
        final String[] jerseys = {
            "White Away Jerseys & Game Pants",
            "Dark Home Jerseys & Game Pants",
            "Alternate / Special Event Jerseys",
            "Reversible Flag Jersey — Light Side Out",
            "Reversible Flag Jersey — Dark Side Out"
        };

        final int[] cleatIdx = {Math.max(0, Math.min(cleats.length - 1, st.optInt("cleatIdx", 0)))};
        final int[] jerseyIdx = {
            Math.max(0, Math.min(jerseys.length - 1, st.optInt("jerseyIdx", 0)))
        };

        final LinearLayout body = new LinearLayout(activity);
        final Dialog dlg =
                createV80Sheet(
                        activity,
                        "Away-Game Road-Trip & Cleat/Jersey Card",
                        "Turf/Cleats, Uniform Color, Arrival & Parking • Zero Calendar Writes",
                        body);

        final TextView btnCleat =
                makePillBtn(activity, "Cleats: " + cleats[cleatIdx[0]], 0xFF152435, EMERALD, null);
        btnCleat.setOnClickListener(
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        cleatIdx[0] = (cleatIdx[0] + 1) % cleats.length;
                        btnCleat.setText("Cleats: " + cleats[cleatIdx[0]]);
                    }
                });
        body.addView(btnCleat);

        final TextView btnJersey =
                makePillBtn(activity, "Uniform: " + jerseys[jerseyIdx[0]], 0xFF152435, GOLD, null);
        btnJersey.setOnClickListener(
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        jerseyIdx[0] = (jerseyIdx[0] + 1) % jerseys.length;
                        btnJersey.setText("Uniform: " + jerseys[jerseyIdx[0]]);
                    }
                });
        LinearLayout.LayoutParams jLp =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        jLp.topMargin = dp(activity, 8);
        body.addView(btnJersey, jLp);

        final EditText etArr =
                makeInput(
                        activity,
                        "Warmup Arrival Time (e.g. 9:15 AM)",
                        st.optString("arrivalTime", ""),
                        InputType.TYPE_CLASS_TEXT);
        final EditText etKo =
                makeInput(
                        activity,
                        "Scheduled Kickoff Time (e.g. 10:00 AM)",
                        st.optString("kickoffTime", ""),
                        InputType.TYPE_CLASS_TEXT);
        final EditText etAddr =
                makeInput(
                        activity,
                        "Stadium / Complex Street Address",
                        st.optString("fieldAddress", ""),
                        InputType.TYPE_CLASS_TEXT);
        final EditText etPark =
                makeInput(
                        activity,
                        "Parking Gate & Visitor Bleacher Side",
                        st.optString("parkingAndBleachers", ""),
                        InputType.TYPE_CLASS_TEXT);

        EditText[] inputs = {etArr, etKo, etAddr, etPark};
        for (int i = 0; i < inputs.length; i++) {
            LinearLayout.LayoutParams lp =
                    new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.topMargin = dp(activity, 8);
            body.addView(inputs[i], lp);
        }

        final Runnable persist =
                new Runnable() {
                    @Override
                    public void run() {
                        try {
                            st.put("cleatIdx", cleatIdx[0]);
                            st.put("jerseyIdx", jerseyIdx[0]);
                            st.put("arrivalTime", etArr.getText().toString().trim());
                            st.put("kickoffTime", etKo.getText().toString().trim());
                            st.put("fieldAddress", etAddr.getText().toString().trim());
                            st.put("parkingAndBleachers", etPark.getText().toString().trim());
                            prefs.edit().putString(KEY_ROAD_TRIP, st.toString()).apply();
                        } catch (Exception ignored) {
                        }
                    }
                };

        LinearLayout row = new LinearLayout(activity);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, dp(activity, 12), 0, 0);

        LinearLayout.LayoutParams sLp =
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        sLp.rightMargin = dp(activity, 8);
        row.addView(
                makePillBtn(
                        activity,
                        "Share Parent SMS",
                        0xFF172233,
                        Color.WHITE,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                persist.run();
                                String matchup =
                                        game != null
                                                ? (game.awayName + " @ " + game.homeName)
                                                : "Road Game";
                                String msg =
                                        "GAMEDAY LOGISTICS — "
                                                + matchup
                                                + "\n• Uniform: "
                                                + jerseys[jerseyIdx[0]]
                                                + "\n• Cleats: "
                                                + cleats[cleatIdx[0]]
                                                + "\n• Arrive: "
                                                + st.optString("arrivalTime", "TBD")
                                                + " (Kickoff "
                                                + st.optString("kickoffTime", "TBD")
                                                + ")\n• Address: "
                                                + st.optString("fieldAddress", "TBD")
                                                + "\n• Parking/Bleachers: "
                                                + st.optString("parkingAndBleachers", "TBD");
                                Intent send = new Intent(Intent.ACTION_SEND);
                                send.setType("text/plain");
                                send.putExtra(Intent.EXTRA_TEXT, msg);
                                activity.startActivity(
                                        Intent.createChooser(send, "Share Road-Trip Logistics"));
                            }
                        }),
                sLp);

        row.addView(
                makePillBtn(
                        activity,
                        "Export Poster PNG",
                        GOLD,
                        GOLD_DARK_FG,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                persist.run();
                                exportRoadTripPng(
                                        activity,
                                        game,
                                        jerseys[jerseyIdx[0]],
                                        cleats[cleatIdx[0]],
                                        st);
                            }
                        }),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        body.addView(row);

        dlg.show();
    }

    private static void exportRoadTripPng(
            Activity activity, GameState game, String jersey, String cleat, JSONObject st) {
        Bitmap bmp = Bitmap.createBitmap(1080, 1350, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        c.drawColor(DEEP_SURFACE);

        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(GOLD);
        p.setTextSize(38f);
        p.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        c.drawText("GAMEDAY ROAD-TRIP & UNIFORM LOGISTICS", 56f, 88f, p);
        p.setColor(SKY);
        p.setTextSize(26f);
        c.drawText(
                game != null ? (game.awayName + " @ " + game.homeName) : "Road Matchup",
                56f,
                132f,
                p);

        String[][] rows = {
            {"JERSEY & UNIFORM", jersey, String.valueOf(GOLD)},
            {"SURFACE & CLEAT RULE", cleat, String.valueOf(EMERALD)},
            {
                "WARMUP ARRIVAL & KICKOFF",
                "Arrive: "
                        + st.optString("arrivalTime", "TBD")
                        + "  |  Kickoff: "
                        + st.optString("kickoffTime", "TBD"),
                String.valueOf(SKY)
            },
            {"FIELD ADDRESS", st.optString("fieldAddress", "—"), String.valueOf(PURPLE)},
            {
                "PARKING & VISITOR BLEACHERS",
                st.optString("parkingAndBleachers", "—"),
                String.valueOf(ORANGE)
            }
        };

        for (int i = 0; i < rows.length; i++) {
            float top = 190f + i * 210f;
            int col = Integer.parseInt(rows[i][2]);
            p.setColor(0xFF111C2B);
            c.drawRoundRect(new RectF(56f, top, 1024f, top + 178f), 16f, 16f, p);
            p.setColor(col);
            c.drawRect(56f, top, 68f, top + 178f, p);
            p.setTextSize(24f);
            c.drawText(rows[i][0], 90f, top + 52f, p);
            p.setColor(Color.WHITE);
            p.setTextSize(26f);
            String val = rows[i][1].isEmpty() ? "—" : rows[i][1];
            if (val.length() > 52) val = val.substring(0, 52);
            c.drawText(val, 90f, top + 118f, p);
        }
        saveAndShareBitmapPng(
                activity, bmp, "Sideline_RoadTrip_Logistics", "Share Road-Trip Logistics Poster");
    }

    // =========================================================================
    // 5. MULTI-KID "MY ATHLETES" FAMILY QUICK-SWITCHER
    // =========================================================================
    public static void showMultiKidFamilySwitcherSheet(
            final Activity activity,
            final UiTheme theme,
            final GameState game,
            final MultiKidSwitchCallback callback) {
        final SharedPreferences prefs = activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        JSONArray parsed;
        try {
            parsed = new JSONArray(prefs.getString(KEY_MULTI_KID, "[]"));
        } catch (Exception e) {
            parsed = new JSONArray();
        }
        final List<JSONObject> kids = new ArrayList<>();
        for (int i = 0; i < parsed.length(); i++) {
            JSONObject o = parsed.optJSONObject(i);
            if (o != null) kids.add(o);
        }

        final List<FootballRulesEngine.LevelSpec> allLevels = FootballRulesEngine.getAllLevels();
        final int[] levelIdx = {0};
        if (game != null) {
            for (int i = 0; i < allLevels.size(); i++) {
                if (allLevels.get(i).id.equals(game.levelId)) {
                    levelIdx[0] = i;
                    break;
                }
            }
        }
        final String[][] palette = {
            {"#1B5E3A", "Forest"},
            {"#1E40AF", "Royal"},
            {"#B91C1C", "Crimson"},
            {"#D97706", "Gold"},
            {"#6D28D9", "Purple"},
            {"#0F766E", "Teal"}
        };
        final int[] colorIdx = {0};

        final LinearLayout body = new LinearLayout(activity);
        final Dialog dlg =
                createV80Sheet(
                        activity,
                        "Multi-Kid \"My Athletes\" Quick-Switcher",
                        "1-Tap Switch Between Kids Across BAYFL, Flag, Youth & High School",
                        body);

        final Runnable persist =
                new Runnable() {
                    @Override
                    public void run() {
                        JSONArray arr = new JSONArray();
                        for (int i = 0; i < kids.size(); i++) arr.put(kids.get(i));
                        prefs.edit().putString(KEY_MULTI_KID, arr.toString()).apply();
                    }
                };

        final Runnable render =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        final Runnable self = this;

                        if (kids.isEmpty()) {
                            TextView tvE = new TextView(activity);
                            tvE.setText(
                                    "0 athlete profiles saved yet. Save each kid's team & division below to switch rulebooks, team names, and highlight colors in 1 tap.");
                            tvE.setTextColor(0xFFCBD5E1);
                            tvE.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.2f);
                            tvE.setPadding(0, 0, 0, dp(activity, 10));
                            body.addView(tvE);
                        } else {
                            for (int i = 0; i < kids.size(); i++) {
                                final int idx = i;
                                final JSONObject k = kids.get(i);
                                final String aName = k.optString("athleteName", "Athlete");
                                final String jer = k.optString("jersey", "");
                                final String tName = k.optString("teamName", "Team");
                                final String lid = k.optString("levelId", "youth_flag");
                                final String hex = k.optString("teamColorHex", "#1B5E3A");
                                FootballRulesEngine.LevelSpec lSpec =
                                        FootballRulesEngine.getLevelById(lid);
                                int col = GameState.safeParseColor(hex, GOLD);

                                LinearLayout card = new LinearLayout(activity);
                                card.setOrientation(LinearLayout.HORIZONTAL);
                                card.setGravity(Gravity.CENTER_VERTICAL);
                                card.setPadding(
                                        dp(activity, 12),
                                        dp(activity, 10),
                                        dp(activity, 12),
                                        dp(activity, 10));
                                card.setBackground(
                                        roundedBg(CARD_SURFACE, col, dp(activity, 2), dp(activity, 14)));
                                LinearLayout.LayoutParams cLp =
                                        new LinearLayout.LayoutParams(
                                                ViewGroup.LayoutParams.MATCH_PARENT,
                                                ViewGroup.LayoutParams.WRAP_CONTENT);
                                cLp.bottomMargin = dp(activity, 8);

                                LinearLayout info = new LinearLayout(activity);
                                info.setOrientation(LinearLayout.VERTICAL);
                                TextView tv1 = new TextView(activity);
                                tv1.setText(
                                        aName
                                                + (jer.isEmpty() ? "" : (" #" + jer))
                                                + "  •  "
                                                + tName);
                                tv1.setTextColor(Color.WHITE);
                                tv1.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
                                tv1.setTypeface(Typeface.DEFAULT_BOLD);
                                info.addView(tv1);

                                TextView tv2 = new TextView(activity);
                                tv2.setText(lSpec.fullName);
                                tv2.setTextColor(0xFF94A3B8);
                                tv2.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.4f);
                                info.addView(tv2);
                                card.addView(
                                        info,
                                        new LinearLayout.LayoutParams(
                                                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                                TextView btnGo =
                                        makePillBtn(
                                                activity,
                                                "Switch",
                                                GOLD,
                                                GOLD_DARK_FG,
                                                new View.OnClickListener() {
                                                    @Override
                                                    public void onClick(View v) {
                                                        if (callback != null) {
                                                            callback.onSwitchToAthletePreset(
                                                                    aName, jer, tName, lid, hex);
                                                        }
                                                        dlg.dismiss();
                                                    }
                                                });
                                LinearLayout.LayoutParams gLp =
                                        new LinearLayout.LayoutParams(
                                                ViewGroup.LayoutParams.WRAP_CONTENT,
                                                ViewGroup.LayoutParams.WRAP_CONTENT);
                                gLp.rightMargin = dp(activity, 6);
                                card.addView(btnGo, gLp);

                                card.addView(
                                        makePillBtn(
                                                activity,
                                                "✕",
                                                0xFF2B161C,
                                                CRIMSON,
                                                new View.OnClickListener() {
                                                    @Override
                                                    public void onClick(View v) {
                                                        kids.remove(idx);
                                                        persist.run();
                                                        self.run();
                                                    }
                                                }));
                                body.addView(card, cLp);
                            }
                        }

                        final EditText etAth =
                                makeInput(
                                        activity,
                                        "Athlete Name (e.g. Leo)",
                                        "",
                                        InputType.TYPE_CLASS_TEXT);
                        final EditText etJer =
                                makeInput(
                                        activity,
                                        "Jersey #",
                                        "",
                                        InputType.TYPE_CLASS_NUMBER);
                        final EditText etTeam =
                                makeInput(
                                        activity,
                                        "Team Name (e.g. Eagles)",
                                        game != null ? game.homeName : "",
                                        InputType.TYPE_CLASS_TEXT);

                        LinearLayout.LayoutParams inLp =
                                new LinearLayout.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.WRAP_CONTENT);
                        inLp.topMargin = dp(activity, 6);
                        body.addView(etAth, inLp);
                        body.addView(etJer, inLp);
                        body.addView(etTeam, inLp);

                        final TextView btnLvl =
                                makePillBtn(
                                        activity,
                                        "Division: " + allLevels.get(levelIdx[0]).fullName + " (Tap)",
                                        0xFF172233,
                                        SKY,
                                        null);
                        btnLvl.setOnClickListener(
                                new View.OnClickListener() {
                                    @Override
                                    public void onClick(View v) {
                                        levelIdx[0] = (levelIdx[0] + 1) % allLevels.size();
                                        btnLvl.setText(
                                                "Division: "
                                                        + allLevels.get(levelIdx[0]).fullName
                                                        + " (Tap)");
                                    }
                                });
                        body.addView(btnLvl, inLp);

                        final TextView btnCol =
                                makePillBtn(
                                        activity,
                                        "Team Color: " + palette[colorIdx[0]][1] + " (Tap)",
                                        GameState.safeParseColor(palette[colorIdx[0]][0], GOLD),
                                        Color.WHITE,
                                        null);
                        btnCol.setOnClickListener(
                                new View.OnClickListener() {
                                    @Override
                                    public void onClick(View v) {
                                        colorIdx[0] = (colorIdx[0] + 1) % palette.length;
                                        btnCol.setText(
                                                "Team Color: "
                                                        + palette[colorIdx[0]][1]
                                                        + " (Tap)");
                                        btnCol.setBackground(
                                                roundedBg(
                                                        GameState.safeParseColor(
                                                                palette[colorIdx[0]][0], GOLD),
                                                        0x33FFFFFF,
                                                        dp(activity, 1),
                                                        dp(activity, 18)));
                                    }
                                });
                        body.addView(btnCol, inLp);

                        TextView btnAdd =
                                makePillBtn(
                                        activity,
                                        "+ Save Athlete Quick-Switch Profile",
                                        EMERALD,
                                        GOLD_DARK_FG,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                String a = etAth.getText().toString().trim();
                                                String t = etTeam.getText().toString().trim();
                                                if (a.isEmpty() || t.isEmpty()) {
                                                    Toast.makeText(
                                                                    activity,
                                                                    "Enter athlete & team name",
                                                                    Toast.LENGTH_SHORT)
                                                            .show();
                                                    return;
                                                }
                                                try {
                                                    JSONObject o = new JSONObject();
                                                    o.put("athleteName", a);
                                                    o.put(
                                                            "jersey",
                                                            etJer.getText().toString().trim());
                                                    o.put("teamName", t);
                                                    o.put(
                                                            "levelId",
                                                            allLevels.get(levelIdx[0]).id);
                                                    o.put(
                                                            "teamColorHex",
                                                            palette[colorIdx[0]][0]);
                                                    kids.add(o);
                                                    persist.run();
                                                    self.run();
                                                } catch (Exception ignored) {
                                                }
                                            }
                                        });
                        LinearLayout.LayoutParams addLp =
                                new LinearLayout.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.WRAP_CONTENT);
                        addLp.topMargin = dp(activity, 10);
                        body.addView(btnAdd, addLp);
                    }
                };
        render.run();
        dlg.show();
    }

    // =========================================================================
    // 6. PRE-GAME WARMUP CHOREOGRAPHY & KICKOFF COUNTDOWN
    // =========================================================================
    private static final String[][] WARMUP_BLOCKS = {
        {"stretch", "1. Dynamic Turf Stretch & Agilities (8m)", "8"},
        {"indy", "2. Indy Position Footwork & Tackling/Flag (10m)", "10"},
        {"group", "3. Inside Run / 7-on-7 Skelly Timing (10m)", "10"},
        {"special", "4. Special Teams PAT / Punt / Lanes (7m)", "7"},
        {"captains", "5. Sideline Huddle & Captains to Midfield (5m)", "5"}
    };

    public static void showPreGameWarmupCountdownSheet(
            final Activity activity,
            final UiTheme theme,
            final SoundHapticsEngine soundEngine) {
        final SharedPreferences prefs = activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        JSONObject parsed;
        try {
            parsed = new JSONObject(prefs.getString(KEY_WARMUP, "{}"));
        } catch (Exception e) {
            parsed = new JSONObject();
        }
        final JSONObject st = parsed;

        final LinearLayout body = new LinearLayout(activity);
        final Dialog dlg =
                createV80Sheet(
                        activity,
                        "Pre-Game Warmup & Kickoff Countdown",
                        "5-Block 40-Minute Turf Sequence • Hit Kickoff Right on the Minute",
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

                        final long endMs = st.optLong("endMs", 0L);
                        long remMs = endMs > System.currentTimeMillis() ? (endMs - System.currentTimeMillis()) : 0L;

                        LinearLayout hero = new LinearLayout(activity);
                        hero.setOrientation(LinearLayout.VERTICAL);
                        hero.setGravity(Gravity.CENTER_HORIZONTAL);
                        hero.setPadding(
                                dp(activity, 14), dp(activity, 12), dp(activity, 14), dp(activity, 12));
                        hero.setBackground(
                                roundedBg(CARD_SURFACE, EMERALD, dp(activity, 2), dp(activity, 16)));

                        long sec = (remMs + 999L) / 1000L;
                        final TextView tvClock = new TextView(activity);
                        tvClock.setText(
                                remMs > 0L
                                        ? String.format(Locale.US, "%02d:%02d", sec / 60L, sec % 60L)
                                        : "40:00 READY");
                        tvClock.setTextColor(EMERALD);
                        tvClock.setTextSize(TypedValue.COMPLEX_UNIT_SP, 32f);
                        tvClock.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
                        hero.addView(tvClock);

                        LinearLayout btns = new LinearLayout(activity);
                        btns.setOrientation(LinearLayout.HORIZONTAL);
                        btns.setPadding(0, dp(activity, 6), 0, 0);
                        LinearLayout.LayoutParams b1 =
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                        b1.rightMargin = dp(activity, 8);
                        btns.addView(
                                makePillBtn(
                                        activity,
                                        "Start 40m Warmup",
                                        GOLD,
                                        GOLD_DARK_FG,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                try {
                                                    st.put(
                                                            "endMs",
                                                            System.currentTimeMillis()
                                                                    + 40L * 60L * 1000L);
                                                    prefs.edit()
                                                            .putString(KEY_WARMUP, st.toString())
                                                            .apply();
                                                    if (soundEngine != null) {
                                                        soundEngine.playEvent("horn");
                                                    }
                                                    self.run();
                                                } catch (Exception ignored) {
                                                }
                                            }
                                        }),
                                b1);
                        btns.addView(
                                makePillBtn(
                                        activity,
                                        "Reset",
                                        0xFF172233,
                                        Color.WHITE,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                prefs.edit().remove(KEY_WARMUP).apply();
                                                try {
                                                    st.put("endMs", 0L);
                                                    for (int i = 0; i < WARMUP_BLOCKS.length; i++) {
                                                        st.put(WARMUP_BLOCKS[i][0], false);
                                                    }
                                                } catch (Exception ignored) {
                                                }
                                                self.run();
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.7f));
                        hero.addView(btns);
                        body.addView(hero);

                        for (int i = 0; i < WARMUP_BLOCKS.length; i++) {
                            final String k = WARMUP_BLOCKS[i][0];
                            CheckBox cb = new CheckBox(activity);
                            cb.setText(WARMUP_BLOCKS[i][1]);
                            cb.setTextColor(Color.WHITE);
                            cb.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.6f);
                            cb.setChecked(st.optBoolean(k, false));
                            cb.setPadding(
                                    dp(activity, 10),
                                    dp(activity, 10),
                                    dp(activity, 10),
                                    dp(activity, 10));
                            cb.setBackground(
                                    roundedBg(
                                            CARD_SURFACE,
                                            st.optBoolean(k, false) ? EMERALD : 0x24FFFFFF,
                                            dp(activity, 1),
                                            dp(activity, 12)));
                            cb.setOnCheckedChangeListener(
                                    new CompoundButton.OnCheckedChangeListener() {
                                        @Override
                                        public void onCheckedChanged(
                                                CompoundButton buttonView, boolean isChecked) {
                                            try {
                                                st.put(k, isChecked);
                                                prefs.edit()
                                                        .putString(KEY_WARMUP, st.toString())
                                                        .apply();
                                            } catch (Exception ignored) {
                                            }
                                        }
                                    });
                            LinearLayout.LayoutParams cLp =
                                    new LinearLayout.LayoutParams(
                                            ViewGroup.LayoutParams.MATCH_PARENT,
                                            ViewGroup.LayoutParams.WRAP_CONTENT);
                            cLp.topMargin = dp(activity, 8);
                            body.addView(cb, cLp);
                        }

                        if (remMs > 0L) {
                            tickRef[0] =
                                    new Runnable() {
                                        @Override
                                        public void run() {
                                            long left = endMs - System.currentTimeMillis();
                                            if (left <= 0L) {
                                                if (soundEngine != null) {
                                                    soundEngine.playEvent("horn");
                                                }
                                                self.run();
                                            } else {
                                                long s = (left + 999L) / 1000L;
                                                tvClock.setText(
                                                        String.format(
                                                                Locale.US,
                                                                "%02d:%02d",
                                                                s / 60L,
                                                                s % 60L));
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
    // 7. REFEREE & HEAD-COACH PRE-GAME CERTIFICATION CHECKLIST
    // =========================================================================
    private static final String[][] CERT_CHECKS = {
        {"nocsae", "All Athletes Legally Equipped (NOCSAE Helmets, Mouthguards, Pads / Flag Belts)"},
        {"stripers", "Ball-Carrier Weights, Stripers & Jersey Numbers Verified (Youth / BAYFL)"},
        {"mpr", "Minimum Play Rule (MPR), Blitz Restrictions & Mercy Clock Reviewed"},
        {"aed", "Stadium AED Defibrillator, EMS Gate & Medical Lead Confirmed"},
        {"sportsmanship", "Coaches Box, Sideline Restraining Line & Sportsmanship Affirmed"}
    };

    public static void showPreGameCertificationSheet(
            final Activity activity, final UiTheme theme, final GameState game) {
        final SharedPreferences prefs = activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        JSONObject parsed;
        try {
            parsed = new JSONObject(prefs.getString(KEY_PREGAME_CERT, "{}"));
        } catch (Exception e) {
            parsed = new JSONObject();
        }
        final JSONObject st = parsed;

        final LinearLayout body = new LinearLayout(activity);
        final Dialog dlg =
                createV80Sheet(
                        activity,
                        "Pre-Game Coach & Referee Certification",
                        "30-Second Equipment, Striper, MPR, AED & Captains Sign-Off",
                        body);

        final Runnable render =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        final Runnable self = this;

                        int done = 0;
                        for (int i = 0; i < CERT_CHECKS.length; i++) {
                            if (st.optBoolean(CERT_CHECKS[i][0], false)) done++;
                        }
                        boolean allDone = done == CERT_CHECKS.length;
                        String stamp = st.optString("certifiedAt", "");

                        LinearLayout badge = new LinearLayout(activity);
                        badge.setOrientation(LinearLayout.HORIZONTAL);
                        badge.setGravity(Gravity.CENTER_VERTICAL);
                        badge.setPadding(
                                dp(activity, 12), dp(activity, 10), dp(activity, 12), dp(activity, 10));
                        badge.setBackground(
                                roundedBg(
                                        allDone ? 0xFF0E291F : CARD_SURFACE,
                                        allDone ? EMERALD : GOLD,
                                        dp(activity, 2),
                                        dp(activity, 14)));

                        TextView tvSum = new TextView(activity);
                        tvSum.setText(
                                done
                                        + " / "
                                        + CERT_CHECKS.length
                                        + " Verified"
                                        + (stamp.isEmpty() ? "" : ("  •  Signed " + stamp)));
                        tvSum.setTextColor(Color.WHITE);
                        tvSum.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
                        tvSum.setTypeface(Typeface.DEFAULT_BOLD);
                        badge.addView(
                                tvSum,
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                        badge.addView(
                                makePillBtn(
                                        activity,
                                        "Certify All",
                                        EMERALD,
                                        GOLD_DARK_FG,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                try {
                                                    for (int i = 0; i < CERT_CHECKS.length; i++) {
                                                        st.put(CERT_CHECKS[i][0], true);
                                                    }
                                                    st.put(
                                                            "certifiedAt",
                                                            new SimpleDateFormat(
                                                                            "h:mm a", Locale.US)
                                                                    .format(new Date()));
                                                    prefs.edit()
                                                            .putString(
                                                                    KEY_PREGAME_CERT, st.toString())
                                                            .apply();
                                                    self.run();
                                                } catch (Exception ignored) {
                                                }
                                            }
                                        }));
                        body.addView(badge);

                        for (int i = 0; i < CERT_CHECKS.length; i++) {
                            final String cid = CERT_CHECKS[i][0];
                            CheckBox cb = new CheckBox(activity);
                            cb.setText(CERT_CHECKS[i][1]);
                            cb.setTextColor(Color.WHITE);
                            cb.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.2f);
                            cb.setChecked(st.optBoolean(cid, false));
                            cb.setPadding(
                                    dp(activity, 10),
                                    dp(activity, 9),
                                    dp(activity, 10),
                                    dp(activity, 9));
                            cb.setBackground(
                                    roundedBg(CARD_SURFACE, 0x22FFFFFF, dp(activity, 1), dp(activity, 11)));
                            cb.setOnCheckedChangeListener(
                                    new CompoundButton.OnCheckedChangeListener() {
                                        @Override
                                        public void onCheckedChanged(
                                                CompoundButton buttonView, boolean isChecked) {
                                            try {
                                                st.put(cid, isChecked);
                                                prefs.edit()
                                                        .putString(
                                                                KEY_PREGAME_CERT, st.toString())
                                                        .apply();
                                                self.run();
                                            } catch (Exception ignored) {
                                            }
                                        }
                                    });
                            LinearLayout.LayoutParams lp =
                                    new LinearLayout.LayoutParams(
                                            ViewGroup.LayoutParams.MATCH_PARENT,
                                            ViewGroup.LayoutParams.WRAP_CONTENT);
                            lp.topMargin = dp(activity, 7);
                            body.addView(cb, lp);
                        }

                        final EditText etAc =
                                makeInput(
                                        activity,
                                        (game != null ? game.awayName : "Away") + " Captain #s",
                                        st.optString("awayCaptains", ""),
                                        InputType.TYPE_CLASS_TEXT);
                        final EditText etHc =
                                makeInput(
                                        activity,
                                        (game != null ? game.homeName : "Home") + " Captain #s",
                                        st.optString("homeCaptains", ""),
                                        InputType.TYPE_CLASS_TEXT);
                        final EditText etRef =
                                makeInput(
                                        activity,
                                        "White-Hat Referee / Crew Lead",
                                        st.optString("refName", ""),
                                        InputType.TYPE_CLASS_TEXT);

                        LinearLayout.LayoutParams inLp =
                                new LinearLayout.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.WRAP_CONTENT);
                        inLp.topMargin = dp(activity, 8);
                        body.addView(etAc, inLp);
                        body.addView(etHc, inLp);
                        body.addView(etRef, inLp);

                        final int finalDone = done;
                        TextView btnShare =
                                makePillBtn(
                                        activity,
                                        "Share Certified Pre-Game Log",
                                        GOLD,
                                        GOLD_DARK_FG,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                try {
                                                    st.put(
                                                            "awayCaptains",
                                                            etAc.getText().toString().trim());
                                                    st.put(
                                                            "homeCaptains",
                                                            etHc.getText().toString().trim());
                                                    st.put(
                                                            "refName",
                                                            etRef.getText().toString().trim());
                                                    prefs.edit()
                                                            .putString(
                                                                    KEY_PREGAME_CERT, st.toString())
                                                            .apply();
                                                } catch (Exception ignored) {
                                                }
                                                String msg =
                                                        "PRE-GAME CERTIFICATION ("
                                                                + (game != null
                                                                        ? (game.awayName
                                                                                + " @ "
                                                                                + game.homeName)
                                                                        : "Gameday")
                                                                + ")\n• Verified: "
                                                                + finalDone
                                                                + "/"
                                                                + CERT_CHECKS.length
                                                                + " ("
                                                                + st.optString(
                                                                        "certifiedAt",
                                                                        "In Progress")
                                                                + ")\n• Captains: Away ["
                                                                + st.optString("awayCaptains", "—")
                                                                + "] | Home ["
                                                                + st.optString("homeCaptains", "—")
                                                                + "]\n• Referee: "
                                                                + st.optString("refName", "—");
                                                Intent send = new Intent(Intent.ACTION_SEND);
                                                send.setType("text/plain");
                                                send.putExtra(Intent.EXTRA_TEXT, msg);
                                                activity.startActivity(
                                                        Intent.createChooser(
                                                                send,
                                                                "Share Pre-Game Certification"));
                                            }
                                        });
                        LinearLayout.LayoutParams shLp =
                                new LinearLayout.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.WRAP_CONTENT);
                        shLp.topMargin = dp(activity, 10);
                        body.addView(btnShare, shLp);
                    }
                };
        render.run();
        dlg.show();
    }
}
