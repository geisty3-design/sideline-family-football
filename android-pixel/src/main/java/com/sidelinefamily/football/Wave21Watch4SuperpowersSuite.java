package com.sidelinefamily.football;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Sideline Family V8.3 (Wave 21 — Priority #4: Pixel Watch 4 Standalone Sideline Superpowers + Phone Companion):
 * 1. Wrist Substitution Rotation Timer & Auto-Buzzer (2m/3m/4m/5m Auto-Loop Platoon A/B/C Haptic Buzzer)
 * 2. Giant Full-Screen 1•2•3•4 Down-Box Mode (Sunlight-Proof Referee & Chain-Gang Down Indicator)
 * 3. Penalty Enforcement Spot & Half-the-Distance Calculator (5/10/15-Yd + Spot Offset + Live Apply)
 * 4. 60s / 30s Timeout Huddle Countdown (Automatic 0:15 First-Whistle Buzz + 0:00 Play-Ready Horn)
 * 5. ★ Favorite Team Live Score & Red-Zone Haptics Configurator & Tester
 * 6. Glove-Tap Quick Rush / Pass Snap Counter (Cold-Weather Giant Tap Targets + Per-Down Run/Pass %)
 * 7. 4-Quarter Marathon Turf OLED Battery-Saver Mode (Pure #000000 True-Black OLED + Eco Sync)
 * Strictly zero artificial/pre-populated numbers or automatic Google Calendar writes.
 */
public final class Wave21Watch4SuperpowersSuite {

    private static final String PREFS_NAME = "sideline_v83_wave21_suite_v1";
    private static final String KEY_SUB_PRESET = "sub_preset_sec";
    private static final String KEY_SUB_AUTOLOOP = "sub_autoloop_on";
    private static final String KEY_SUB_PLATOON = "sub_platoon_idx";
    private static final String KEY_SUB_ROTATIONS = "sub_completed_rotations";
    private static final String KEY_FAV_TEAMS = "fav_haptic_teams_json";
    private static final String KEY_FAV_TD = "fav_td_pulse_on";
    private static final String KEY_FAV_RZ = "fav_rz_pulse_on";
    private static final String KEY_FAV_4Q = "fav_4q_pulse_on";
    private static final String KEY_GLOVE_HISTORY = "glove_rush_pass_history_json";
    private static final String KEY_MARATHON_OLED = "marathon_true_black_oled";
    private static final String KEY_MARATHON_ECO_SYNC = "marathon_eco_sync";

    private static final int GOLD = 0xFFFCC934;
    private static final int GOLD_DARK_FG = 0xFF10161E;
    private static final int EMERALD = 0xFF50E39A;
    private static final int CRIMSON = 0xFFFF5C6C;
    private static final int SKY = 0xFF38BDF8;
    private static final int DEEP_SURFACE = 0xFF070B10;
    private static final int CARD_SURFACE = 0xFF0F1722;

    private static final String[] PLATOON_NAMES = {
        "Platoon A (Starters)", "Platoon B (Rotation)", "Platoon C (Ironman / MPR)"
    };

    private Wave21Watch4SuperpowersSuite() {}

    public static boolean isMarathonTrueBlackOled(Context ctx) {
        return ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getBoolean(KEY_MARATHON_OLED, false);
    }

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
        tv.setPadding(dp(ctx, 12), dp(ctx, 9), dp(ctx, 12), dp(ctx, 9));
        tv.setBackground(roundedBg(bg, 0x33FFFFFF, dp(ctx, 1), dp(ctx, 18)));
        if (listener != null) {
            tv.setOnClickListener(listener);
        }
        return tv;
    }

    private static TextView makeLabel(Context ctx, String text, float sp, int color, boolean bold) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextColor(color);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        if (bold) {
            tv.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
            tv.setFontFeatureSettings("tnum");
        }
        return tv;
    }

    private static EditText makeInput(Context ctx, String hint, String initial, int inputType) {
        EditText et = new EditText(ctx);
        et.setHint(hint);
        et.setHintTextColor(0x77CBD5E1);
        et.setText(initial == null ? "" : initial);
        et.setTextColor(Color.WHITE);
        et.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.0f);
        et.setInputType(inputType);
        et.setPadding(dp(ctx, 11), dp(ctx, 9), dp(ctx, 11), dp(ctx, 9));
        et.setBackground(roundedBg(0xFF131D2B, 0x38FFFFFF, dp(ctx, 1), dp(ctx, 11)));
        return et;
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

    private static Dialog createV83Sheet(
            Activity activity, String title, String subtitle, LinearLayout bodyOut) {
        final Dialog dlg = new Dialog(activity);
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);
        boolean oled = isMarathonTrueBlackOled(activity);

        LinearLayout outer = new LinearLayout(activity);
        outer.setOrientation(LinearLayout.VERTICAL);
        outer.setPadding(dp(activity, 18), dp(activity, 16), dp(activity, 18), dp(activity, 20));
        outer.setBackground(
                roundedBg(
                        oled ? Color.BLACK : DEEP_SURFACE,
                        0x35FCC934,
                        dp(activity, 1),
                        dp(activity, 24)));

        LinearLayout hdr = new LinearLayout(activity);
        hdr.setOrientation(LinearLayout.HORIZONTAL);
        hdr.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout titles = new LinearLayout(activity);
        titles.setOrientation(LinearLayout.VERTICAL);
        titles.addView(makeLabel(activity, title, 17.5f, Color.WHITE, true));
        titles.addView(makeLabel(activity, subtitle, 11.2f, GOLD, true));
        hdr.addView(
                titles, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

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

    // =========================================================================
    // 1. WRIST SUBSTITUTION ROTATION TIMER & AUTO-BUZZER
    // =========================================================================
    public static void showWristSubRotationBuzzerSheet(
            final Activity activity,
            final UiTheme theme,
            final SoundHapticsEngine soundEngine) {
        final SharedPreferences prefs =
                activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        final int[] presetSec = {prefs.getInt(KEY_SUB_PRESET, 180)};
        final int[] remSec = {presetSec[0]};
        final boolean[] autoLoop = {prefs.getBoolean(KEY_SUB_AUTOLOOP, true)};
        final int[] platoonIdx = {prefs.getInt(KEY_SUB_PLATOON, 0)};
        final int[] rotations = {prefs.getInt(KEY_SUB_ROTATIONS, 0)};
        final boolean[] running = {false};
        final Handler handler = new Handler(Looper.getMainLooper());

        final LinearLayout body = new LinearLayout(activity);
        final Dialog dlg =
                createV83Sheet(
                        activity,
                        "SUB ROTATION TIMER & AUTO-BUZZER",
                        "V8.3 WATCH 4 + PHONE  •  AUTO-LOOP PLATOON A / B / C",
                        body);

        final TextView[] clockViewRef = new TextView[1];
        final Runnable[] rebuild = new Runnable[1];

        final Runnable tickRunnable =
                new Runnable() {
                    @Override
                    public void run() {
                        if (!running[0] || !dlg.isShowing()) return;
                        if (remSec[0] > 0) {
                            remSec[0]--;
                            if (clockViewRef[0] != null) {
                                clockViewRef[0].setText(GameState.formatClock(remSec[0]));
                            }
                        }
                        if (remSec[0] <= 0) {
                            rotations[0]++;
                            platoonIdx[0] = (platoonIdx[0] + 1) % PLATOON_NAMES.length;
                            prefs.edit()
                                    .putInt(KEY_SUB_PLATOON, platoonIdx[0])
                                    .putInt(KEY_SUB_ROTATIONS, rotations[0])
                                    .apply();
                            if (soundEngine != null) soundEngine.playEvent("horn");
                            Toast.makeText(
                                            activity,
                                            "🔄 SUB ROTATION: Send in "
                                                    + PLATOON_NAMES[platoonIdx[0]],
                                            Toast.LENGTH_SHORT)
                                    .show();
                            if (autoLoop[0]) {
                                remSec[0] = presetSec[0];
                                rebuild[0].run();
                                handler.postDelayed(this, 1000L);
                            } else {
                                running[0] = false;
                                remSec[0] = presetSec[0];
                                rebuild[0].run();
                            }
                            return;
                        }
                        handler.postDelayed(this, 1000L);
                    }
                };

        dlg.setOnDismissListener(
                new DialogInterface.OnDismissListener() {
                    @Override
                    public void onDismiss(DialogInterface dialog) {
                        running[0] = false;
                        handler.removeCallbacks(tickRunnable);
                    }
                });

        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        String curPlat = PLATOON_NAMES[platoonIdx[0] % PLATOON_NAMES.length];
                        String nextPlat = PLATOON_NAMES[(platoonIdx[0] + 1) % PLATOON_NAMES.length];

                        LinearLayout hero = new LinearLayout(activity);
                        hero.setOrientation(LinearLayout.VERTICAL);
                        hero.setGravity(Gravity.CENTER_HORIZONTAL);
                        hero.setPadding(
                                dp(activity, 14),
                                dp(activity, 14),
                                dp(activity, 14),
                                dp(activity, 14));
                        hero.setBackground(
                                roundedBg(CARD_SURFACE, EMERALD, dp(activity, 2), dp(activity, 18)));

                        hero.addView(
                                makeLabel(
                                        activity,
                                        "ON FIELD: " + curPlat.toUpperCase(Locale.US),
                                        14.0f,
                                        Color.WHITE,
                                        true));
                        hero.addView(
                                makeLabel(
                                        activity,
                                        "On Deck: "
                                                + nextPlat
                                                + "  •  Completed Rotations: "
                                                + rotations[0],
                                        11.5f,
                                        GOLD,
                                        false));

                        TextView tvClock =
                                makeLabel(
                                        activity,
                                        GameState.formatClock(remSec[0]),
                                        44f,
                                        running[0] ? EMERALD : GOLD,
                                        true);
                        tvClock.setGravity(Gravity.CENTER);
                        clockViewRef[0] = tvClock;
                        hero.addView(tvClock);
                        body.addView(hero);
                        body.addView(spaceV(activity, 10));

                        LinearLayout pRow = new LinearLayout(activity);
                        pRow.setOrientation(LinearLayout.HORIZONTAL);
                        final int[] presets = {120, 180, 240, 300};
                        for (int i = 0; i < presets.length; i++) {
                            final int sec = presets[i];
                            boolean sel = presetSec[0] == sec;
                            pRow.addView(
                                    makePillBtn(
                                            activity,
                                            (sec / 60) + ":00",
                                            sel ? GOLD : 0xFF172334,
                                            sel ? GOLD_DARK_FG : Color.WHITE,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    running[0] = false;
                                                    handler.removeCallbacks(tickRunnable);
                                                    presetSec[0] = sec;
                                                    remSec[0] = sec;
                                                    prefs.edit().putInt(KEY_SUB_PRESET, sec).apply();
                                                    rebuild[0].run();
                                                }
                                            }),
                                    new LinearLayout.LayoutParams(
                                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                            if (i < presets.length - 1) pRow.addView(spaceH(activity, 6));
                        }
                        body.addView(pRow);
                        body.addView(spaceV(activity, 9));

                        LinearLayout actRow = new LinearLayout(activity);
                        actRow.setOrientation(LinearLayout.HORIZONTAL);
                        actRow.addView(
                                makePillBtn(
                                        activity,
                                        running[0] ? "⏸ Pause Buzzer" : "▶ Start Auto-Buzzer",
                                        EMERALD,
                                        GOLD_DARK_FG,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                running[0] = !running[0];
                                                handler.removeCallbacks(tickRunnable);
                                                if (running[0]) {
                                                    handler.postDelayed(tickRunnable, 1000L);
                                                }
                                                rebuild[0].run();
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.3f));
                        actRow.addView(spaceH(activity, 6));
                        actRow.addView(
                                makePillBtn(
                                        activity,
                                        "🔄 Rotate Now",
                                        0xFF1A2838,
                                        GOLD,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                rotations[0]++;
                                                platoonIdx[0] =
                                                        (platoonIdx[0] + 1) % PLATOON_NAMES.length;
                                                remSec[0] = presetSec[0];
                                                prefs.edit()
                                                        .putInt(KEY_SUB_PLATOON, platoonIdx[0])
                                                        .putInt(KEY_SUB_ROTATIONS, rotations[0])
                                                        .apply();
                                                if (soundEngine != null)
                                                    soundEngine.playEvent("whistle");
                                                rebuild[0].run();
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        body.addView(actRow);
                        body.addView(spaceV(activity, 8));

                        body.addView(
                                makePillBtn(
                                        activity,
                                        "Auto-Loop Next Platoon at 0:00: "
                                                + (autoLoop[0] ? "ON ✓" : "OFF"),
                                        autoLoop[0] ? 0xFF163226 : 0xFF172334,
                                        autoLoop[0] ? EMERALD : Color.WHITE,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                autoLoop[0] = !autoLoop[0];
                                                prefs.edit()
                                                        .putBoolean(KEY_SUB_AUTOLOOP, autoLoop[0])
                                                        .apply();
                                                rebuild[0].run();
                                            }
                                        }));
                        body.addView(spaceV(activity, 6));

                        body.addView(
                                makePillBtn(
                                        activity,
                                        "Reset Rotation Counter (0)",
                                        0xFF2B151D,
                                        CRIMSON,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                running[0] = false;
                                                handler.removeCallbacks(tickRunnable);
                                                rotations[0] = 0;
                                                platoonIdx[0] = 0;
                                                remSec[0] = presetSec[0];
                                                prefs.edit()
                                                        .putInt(KEY_SUB_PLATOON, 0)
                                                        .putInt(KEY_SUB_ROTATIONS, 0)
                                                        .apply();
                                                rebuild[0].run();
                                            }
                                        }));
                    }
                };
        rebuild[0].run();
        dlg.show();
    }

    // =========================================================================
    // 2. GIANT FULL-SCREEN 1 • 2 • 3 • 4 DOWN-BOX MODE
    // =========================================================================
    public static void showGiantDownBoxModeSheet(
            final Activity activity,
            final UiTheme theme,
            final GameState game,
            final Runnable onStateChanged) {
        final FootballRulesEngine.LevelSpec lvl = FootballRulesEngine.getLevelById(game.levelId);
        final LinearLayout body = new LinearLayout(activity);
        final Dialog dlg =
                createV83Sheet(
                        activity,
                        "GIANT 1 • 2 • 3 • 4 DOWN-BOX MODE",
                        "SUNLIGHT CHAIN-GANG & REFEREE FULL-SCREEN INDICATOR",
                        body);

        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        int d = Math.max(1, Math.min(4, game.down));
                        int downCol = d == 4 ? CRIMSON : (d == 3 ? GOLD : EMERALD);
                        String possTeam =
                                "away".equals(game.possession) ? game.awayName : game.homeName;

                        LinearLayout box = new LinearLayout(activity);
                        box.setOrientation(LinearLayout.VERTICAL);
                        box.setGravity(Gravity.CENTER);
                        box.setPadding(
                                dp(activity, 18),
                                dp(activity, 20),
                                dp(activity, 18),
                                dp(activity, 20));
                        box.setBackground(
                                roundedBg(Color.BLACK, downCol, dp(activity, 4), dp(activity, 24)));

                        box.addView(
                                makeLabel(
                                        activity,
                                        "TAP GIANT NUMBER TO ADVANCE DOWN",
                                        11.0f,
                                        0xFF94A3B8,
                                        true));

                        TextView tvDown =
                                makeLabel(activity, String.valueOf(d), 108f, downCol, true);
                        tvDown.setGravity(Gravity.CENTER);
                        box.addView(tvDown);

                        String ord = d == 1 ? "1ST" : d == 2 ? "2ND" : d == 3 ? "3RD" : "4TH";
                        box.addView(
                                makeLabel(
                                        activity,
                                        ord
                                                + " & "
                                                + game.yardsToGo
                                                + "  •  BALL ON "
                                                + game.ballOn,
                                        18.5f,
                                        Color.WHITE,
                                        true));
                        box.addView(
                                makeLabel(
                                        activity,
                                        "POSSESSION: " + possTeam.toUpperCase(Locale.US),
                                        13.0f,
                                        GOLD,
                                        true));

                        box.setOnClickListener(
                                new View.OnClickListener() {
                                    @Override
                                    public void onClick(View v) {
                                        if (game.down < 4) {
                                            game.down++;
                                        } else {
                                            game.possession =
                                                    "away".equals(game.possession)
                                                            ? "home"
                                                            : "away";
                                            game.down = 1;
                                            game.yardsToGo =
                                                    GameState.computeDefaultYardsToGo(
                                                            lvl, game.ballOn, game.possession);
                                        }
                                        if (onStateChanged != null) onStateChanged.run();
                                        rebuild[0].run();
                                    }
                                });
                        body.addView(box);
                        body.addView(spaceV(activity, 10));

                        LinearLayout numRow = new LinearLayout(activity);
                        numRow.setOrientation(LinearLayout.HORIZONTAL);
                        for (int n = 1; n <= 4; n++) {
                            final int setD = n;
                            boolean active = d == setD;
                            numRow.addView(
                                    makePillBtn(
                                            activity,
                                            String.valueOf(setD),
                                            active ? GOLD : 0xFF172334,
                                            active ? GOLD_DARK_FG : Color.WHITE,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    game.down = setD;
                                                    if (onStateChanged != null)
                                                        onStateChanged.run();
                                                    rebuild[0].run();
                                                }
                                            }),
                                    new LinearLayout.LayoutParams(
                                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                            if (n < 4) numRow.addView(spaceH(activity, 6));
                        }
                        body.addView(numRow);
                        body.addView(spaceV(activity, 8));

                        LinearLayout actRow = new LinearLayout(activity);
                        actRow.setOrientation(LinearLayout.HORIZONTAL);
                        actRow.addView(
                                makePillBtn(
                                        activity,
                                        "1ST DOWN RESET",
                                        EMERALD,
                                        GOLD_DARK_FG,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                game.down = 1;
                                                game.yardsToGo =
                                                        GameState.computeDefaultYardsToGo(
                                                                lvl, game.ballOn, game.possession);
                                                if (onStateChanged != null) onStateChanged.run();
                                                rebuild[0].run();
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        actRow.addView(spaceH(activity, 6));
                        actRow.addView(
                                makePillBtn(
                                        activity,
                                        "⇄ Flip Ball",
                                        0xFF1A2838,
                                        SKY,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                game.possession =
                                                        "away".equals(game.possession)
                                                                ? "home"
                                                                : "away";
                                                game.down = 1;
                                                game.yardsToGo =
                                                        GameState.computeDefaultYardsToGo(
                                                                lvl, game.ballOn, game.possession);
                                                if (onStateChanged != null) onStateChanged.run();
                                                rebuild[0].run();
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        body.addView(actRow);
                    }
                };
        rebuild[0].run();
        dlg.show();
    }

    // =========================================================================
    // 3. PENALTY ENFORCEMENT SPOT & HALF-THE-DISTANCE CALCULATOR
    // =========================================================================
    public static void showCrownPenaltySpotCalculatorSheet(
            final Activity activity,
            final UiTheme theme,
            final GameState game,
            final Runnable onStateChanged) {
        final boolean[] againstOffense = {true};
        final int[] penaltyYards = {5};
        final int[] spotOffsetFromLos = {0};
        final boolean[] lossOfDown = {false};
        final boolean[] autoFirst = {false};

        final LinearLayout body = new LinearLayout(activity);
        final Dialog dlg =
                createV83Sheet(
                        activity,
                        "PENALTY ENFORCEMENT SPOT CALCULATOR",
                        "PREVIOUS SPOT / SPOT OF FOUL + HALF-THE-DISTANCE MATH",
                        body);

        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        int fieldLen = Math.max(40, game.fieldLength);
                        boolean awayBall = "away".equals(game.possession);
                        int los = Math.max(1, Math.min(fieldLen - 1, game.ballOn));
                        int enfSpot =
                                Math.max(
                                        1,
                                        Math.min(
                                                fieldLen - 1,
                                                awayBall
                                                        ? (los + spotOffsetFromLos[0])
                                                        : (los - spotOffsetFromLos[0])));

                        int distGoal;
                        boolean movePos;
                        if (againstOffense[0]) {
                            distGoal = awayBall ? enfSpot : (fieldLen - enfSpot);
                            movePos = !awayBall;
                        } else {
                            distGoal = awayBall ? (fieldLen - enfSpot) : enfSpot;
                            movePos = awayBall;
                        }

                        final boolean halfDist = (penaltyYards[0] * 2) >= distGoal;
                        final int applied =
                                halfDist ? Math.max(1, distGoal / 2) : penaltyYards[0];
                        final int nextSpot =
                                Math.max(
                                        1,
                                        Math.min(
                                                fieldLen - 1,
                                                enfSpot + (movePos ? applied : -applied)));

                        int netOffGain = awayBall ? (nextSpot - los) : (los - nextSpot);
                        int calcDown = Math.max(1, Math.min(4, game.down));
                        int calcYtg = Math.max(1, game.yardsToGo - netOffGain);
                        boolean tod = false;
                        if (!againstOffense[0] && (autoFirst[0] || netOffGain >= game.yardsToGo)) {
                            calcDown = 1;
                            int remG = awayBall ? (fieldLen - nextSpot) : nextSpot;
                            calcYtg = Math.min(10, remG);
                        } else if (againstOffense[0] && lossOfDown[0]) {
                            if (calcDown >= 4) {
                                tod = true;
                                calcDown = 1;
                                calcYtg = 10;
                            } else {
                                calcDown++;
                            }
                        }
                        final int finalDown = calcDown;
                        final int finalYtg = calcYtg;
                        final boolean finalTod = tod;

                        LinearLayout hero = new LinearLayout(activity);
                        hero.setOrientation(LinearLayout.VERTICAL);
                        hero.setPadding(
                                dp(activity, 14),
                                dp(activity, 12),
                                dp(activity, 14),
                                dp(activity, 12));
                        hero.setBackground(
                                roundedBg(CARD_SURFACE, GOLD, dp(activity, 2), dp(activity, 16)));
                        hero.addView(
                                makeLabel(
                                        activity,
                                        "SPOT "
                                                + los
                                                + " YD  ➔  "
                                                + nextSpot
                                                + " YD ("
                                                + (againstOffense[0] ? "-" : "+")
                                                + applied
                                                + " YDS"
                                                + (halfDist ? " • HALF-DISTANCE" : "")
                                                + ")",
                                        15.0f,
                                        EMERALD,
                                        true));
                        hero.addView(
                                makeLabel(
                                        activity,
                                        finalTod
                                                ? "Result: Turnover on Downs (1st & 10)"
                                                : ("Result: Down "
                                                        + finalDown
                                                        + " & "
                                                        + finalYtg
                                                        + "  •  Basis Spot: "
                                                        + enfSpot
                                                        + " yd"),
                                        11.8f,
                                        Color.WHITE,
                                        false));
                        body.addView(hero);
                        body.addView(spaceV(activity, 10));

                        LinearLayout sideRow = new LinearLayout(activity);
                        sideRow.setOrientation(LinearLayout.HORIZONTAL);
                        sideRow.addView(
                                makePillBtn(
                                        activity,
                                        "Against Offense",
                                        againstOffense[0] ? GOLD : 0xFF172334,
                                        againstOffense[0] ? GOLD_DARK_FG : Color.WHITE,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                againstOffense[0] = true;
                                                rebuild[0].run();
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        sideRow.addView(spaceH(activity, 6));
                        sideRow.addView(
                                makePillBtn(
                                        activity,
                                        "Against Defense",
                                        !againstOffense[0] ? EMERALD : 0xFF172334,
                                        !againstOffense[0] ? GOLD_DARK_FG : Color.WHITE,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                againstOffense[0] = false;
                                                rebuild[0].run();
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        body.addView(sideRow);
                        body.addView(spaceV(activity, 7));

                        LinearLayout ydRow = new LinearLayout(activity);
                        ydRow.setOrientation(LinearLayout.HORIZONTAL);
                        final int[] yds = {5, 10, 15};
                        for (int i = 0; i < yds.length; i++) {
                            final int yVal = yds[i];
                            boolean sel = penaltyYards[0] == yVal;
                            ydRow.addView(
                                    makePillBtn(
                                            activity,
                                            yVal + " Yds",
                                            sel ? SKY : 0xFF172334,
                                            sel ? GOLD_DARK_FG : Color.WHITE,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    penaltyYards[0] = yVal;
                                                    rebuild[0].run();
                                                }
                                            }),
                                    new LinearLayout.LayoutParams(
                                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                            if (i < yds.length - 1) ydRow.addView(spaceH(activity, 6));
                        }
                        body.addView(ydRow);
                        body.addView(spaceV(activity, 7));

                        LinearLayout spotRow = new LinearLayout(activity);
                        spotRow.setOrientation(LinearLayout.HORIZONTAL);
                        spotRow.addView(
                                makePillBtn(
                                        activity,
                                        "-1 Yd Foul Spot",
                                        0xFF172334,
                                        Color.WHITE,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                spotOffsetFromLos[0]--;
                                                rebuild[0].run();
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        spotRow.addView(spaceH(activity, 5));
                        spotRow.addView(
                                makePillBtn(
                                        activity,
                                        "LOS ("
                                                + (spotOffsetFromLos[0] >= 0
                                                        ? "+" + spotOffsetFromLos[0]
                                                        : spotOffsetFromLos[0])
                                                + ")",
                                        0xFF1E2D40,
                                        GOLD,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                spotOffsetFromLos[0] = 0;
                                                rebuild[0].run();
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        spotRow.addView(spaceH(activity, 5));
                        spotRow.addView(
                                makePillBtn(
                                        activity,
                                        "+1 Yd Foul Spot",
                                        0xFF172334,
                                        Color.WHITE,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                spotOffsetFromLos[0]++;
                                                rebuild[0].run();
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        body.addView(spotRow);
                        body.addView(spaceV(activity, 7));

                        LinearLayout flagRow = new LinearLayout(activity);
                        flagRow.setOrientation(LinearLayout.HORIZONTAL);
                        flagRow.addView(
                                makePillBtn(
                                        activity,
                                        "Loss of Down: " + (lossOfDown[0] ? "YES" : "NO"),
                                        lossOfDown[0] ? CRIMSON : 0xFF172334,
                                        Color.WHITE,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                lossOfDown[0] = !lossOfDown[0];
                                                rebuild[0].run();
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        flagRow.addView(spaceH(activity, 6));
                        flagRow.addView(
                                makePillBtn(
                                        activity,
                                        "Auto 1st Down: " + (autoFirst[0] ? "YES" : "NO"),
                                        autoFirst[0] ? EMERALD : 0xFF172334,
                                        autoFirst[0] ? GOLD_DARK_FG : Color.WHITE,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                autoFirst[0] = !autoFirst[0];
                                                rebuild[0].run();
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        body.addView(flagRow);
                        body.addView(spaceV(activity, 10));

                        body.addView(
                                makePillBtn(
                                        activity,
                                        "Enforce Penalty on Live Chains (" + nextSpot + " Yd)",
                                        EMERALD,
                                        GOLD_DARK_FG,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                game.ballOn = nextSpot;
                                                if (finalTod) {
                                                    game.possession =
                                                            "away".equals(game.possession)
                                                                    ? "home"
                                                                    : "away";
                                                }
                                                game.down = finalDown;
                                                game.yardsToGo = finalYtg;
                                                if (onStateChanged != null) onStateChanged.run();
                                                Toast.makeText(
                                                                activity,
                                                                "Enforced "
                                                                        + applied
                                                                        + " yds -> Ball on "
                                                                        + nextSpot,
                                                                Toast.LENGTH_SHORT)
                                                        .show();
                                                rebuild[0].run();
                                            }
                                        }));
                    }
                };
        rebuild[0].run();
        dlg.show();
    }

    // =========================================================================
    // 4. 60s / 30s TIMEOUT HUDDLE COUNTDOWN
    // =========================================================================
    public static void showTimeoutHuddleCountdownSheet(
            final Activity activity,
            final UiTheme theme,
            final GameState game,
            final SoundHapticsEngine soundEngine,
            final Runnable onStateChanged) {
        final int[] presetSec = {60};
        final int[] remSec = {60};
        final boolean[] running = {false};
        final boolean[] warned15 = {false};
        final Handler handler = new Handler(Looper.getMainLooper());

        final LinearLayout body = new LinearLayout(activity);
        final Dialog dlg =
                createV83Sheet(
                        activity,
                        "60s / 30s TIMEOUT HUDDLE COUNTDOWN",
                        "0:15 FIRST-WHISTLE WARNING  •  0:00 PLAY-READY HORN",
                        body);

        final TextView[] clockRef = new TextView[1];
        final Runnable[] rebuild = new Runnable[1];

        final Runnable tickRunnable =
                new Runnable() {
                    @Override
                    public void run() {
                        if (!running[0] || !dlg.isShowing()) return;
                        if (remSec[0] > 0) {
                            remSec[0]--;
                            if (clockRef[0] != null) {
                                clockRef[0].setText(GameState.formatClock(remSec[0]));
                            }
                            if (remSec[0] == 15 && !warned15[0]) {
                                warned15[0] = true;
                                if (soundEngine != null) soundEngine.playEvent("whistle");
                                Toast.makeText(
                                                activity,
                                                "0:15 FIRST WHISTLE — Break Huddle!",
                                                Toast.LENGTH_SHORT)
                                        .show();
                                rebuild[0].run();
                            }
                        }
                        if (remSec[0] <= 0) {
                            running[0] = false;
                            if (soundEngine != null) soundEngine.playEvent("horn");
                            Toast.makeText(
                                            activity,
                                            "0:00 TIMEOUT COMPLETE — Ready for Play!",
                                            Toast.LENGTH_SHORT)
                                    .show();
                            rebuild[0].run();
                            return;
                        }
                        handler.postDelayed(this, 1000L);
                    }
                };

        dlg.setOnDismissListener(
                new DialogInterface.OnDismissListener() {
                    @Override
                    public void onDismiss(DialogInterface dialog) {
                        running[0] = false;
                        handler.removeCallbacks(tickRunnable);
                    }
                });

        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        boolean urgent = remSec[0] <= 15 && remSec[0] > 0;

                        LinearLayout hero = new LinearLayout(activity);
                        hero.setOrientation(LinearLayout.VERTICAL);
                        hero.setGravity(Gravity.CENTER);
                        hero.setPadding(
                                dp(activity, 16),
                                dp(activity, 14),
                                dp(activity, 16),
                                dp(activity, 14));
                        hero.setBackground(
                                roundedBg(
                                        CARD_SURFACE,
                                        urgent ? CRIMSON : GOLD,
                                        dp(activity, 2),
                                        dp(activity, 18)));

                        TextView tvClock =
                                makeLabel(
                                        activity,
                                        GameState.formatClock(remSec[0]),
                                        56f,
                                        urgent ? CRIMSON : EMERALD,
                                        true);
                        tvClock.setGravity(Gravity.CENTER);
                        clockRef[0] = tvClock;
                        hero.addView(tvClock);
                        hero.addView(
                                makeLabel(
                                        activity,
                                        urgent
                                                ? "⚠ 15s WARNING — BREAK HUDDLE NOW"
                                                : "Auto-Whistle at 0:15  •  Auto-Horn at 0:00",
                                        11.8f,
                                        urgent ? CRIMSON : 0xFFCBD5E1,
                                        true));
                        body.addView(hero);
                        body.addView(spaceV(activity, 10));

                        LinearLayout pRow = new LinearLayout(activity);
                        pRow.setOrientation(LinearLayout.HORIZONTAL);
                        pRow.addView(
                                makePillBtn(
                                        activity,
                                        "60s Full Timeout",
                                        presetSec[0] == 60 ? GOLD : 0xFF172334,
                                        presetSec[0] == 60 ? GOLD_DARK_FG : Color.WHITE,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                running[0] = false;
                                                handler.removeCallbacks(tickRunnable);
                                                presetSec[0] = 60;
                                                remSec[0] = 60;
                                                warned15[0] = false;
                                                rebuild[0].run();
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        pRow.addView(spaceH(activity, 6));
                        pRow.addView(
                                makePillBtn(
                                        activity,
                                        "30s Quick / Youth TO",
                                        presetSec[0] == 30 ? GOLD : 0xFF172334,
                                        presetSec[0] == 30 ? GOLD_DARK_FG : Color.WHITE,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                running[0] = false;
                                                handler.removeCallbacks(tickRunnable);
                                                presetSec[0] = 30;
                                                remSec[0] = 30;
                                                warned15[0] = false;
                                                rebuild[0].run();
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        body.addView(pRow);
                        body.addView(spaceV(activity, 8));

                        LinearLayout actRow = new LinearLayout(activity);
                        actRow.setOrientation(LinearLayout.HORIZONTAL);
                        actRow.addView(
                                makePillBtn(
                                        activity,
                                        running[0] ? "⏸ Pause Clock" : "▶ Start Timeout Clock",
                                        EMERALD,
                                        GOLD_DARK_FG,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                running[0] = !running[0];
                                                handler.removeCallbacks(tickRunnable);
                                                if (running[0]) {
                                                    handler.postDelayed(tickRunnable, 1000L);
                                                }
                                                rebuild[0].run();
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.4f));
                        actRow.addView(spaceH(activity, 6));
                        actRow.addView(
                                makePillBtn(
                                        activity,
                                        "Reset",
                                        0xFF172334,
                                        Color.WHITE,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                running[0] = false;
                                                handler.removeCallbacks(tickRunnable);
                                                remSec[0] = presetSec[0];
                                                warned15[0] = false;
                                                rebuild[0].run();
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.7f));
                        body.addView(actRow);
                        body.addView(spaceV(activity, 8));

                        LinearLayout toRow = new LinearLayout(activity);
                        toRow.setOrientation(LinearLayout.HORIZONTAL);
                        toRow.addView(
                                makePillBtn(
                                        activity,
                                        "Charge "
                                                + game.awayName
                                                + " ("
                                                + game.awayTimeouts
                                                + " left)",
                                        0xFF1A2838,
                                        SKY,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                if (game.awayTimeouts > 0) {
                                                    game.awayTimeouts--;
                                                    if (onStateChanged != null)
                                                        onStateChanged.run();
                                                    rebuild[0].run();
                                                }
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        toRow.addView(spaceH(activity, 6));
                        toRow.addView(
                                makePillBtn(
                                        activity,
                                        "Charge "
                                                + game.homeName
                                                + " ("
                                                + game.homeTimeouts
                                                + " left)",
                                        0xFF1A2838,
                                        GOLD,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                if (game.homeTimeouts > 0) {
                                                    game.homeTimeouts--;
                                                    if (onStateChanged != null)
                                                        onStateChanged.run();
                                                    rebuild[0].run();
                                                }
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        body.addView(toRow);
                    }
                };
        rebuild[0].run();
        dlg.show();
    }

    // =========================================================================
    // 5. WATCH 4 ★ FAVORITE TEAM LIVE SCORE & RED-ZONE HAPTICS
    // =========================================================================
    public static void showFavoriteTeamHapticsSheet(
            final Activity activity,
            final UiTheme theme,
            final SoundHapticsEngine soundEngine) {
        final SharedPreferences prefs =
                activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        JSONArray parsed;
        try {
            parsed = new JSONArray(prefs.getString(KEY_FAV_TEAMS, "[]"));
        } catch (Exception e) {
            parsed = new JSONArray();
        }
        final List<String> teams = new ArrayList<>();
        for (int i = 0; i < parsed.length(); i++) {
            String t = parsed.optString(i, "").trim();
            if (!t.isEmpty()) teams.add(t);
        }

        final LinearLayout body = new LinearLayout(activity);
        final Dialog dlg =
                createV83Sheet(
                        activity,
                        "★ FAVORITE TEAM SCORE & RED-ZONE HAPTICS",
                        "WATCH 4 & PHONE LIVE ALERT PATTERNS  •  ZERO PRE-SET TEAMS",
                        body);

        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        final boolean tdOn = prefs.getBoolean(KEY_FAV_TD, true);
                        final boolean rzOn = prefs.getBoolean(KEY_FAV_RZ, true);
                        final boolean q4On = prefs.getBoolean(KEY_FAV_4Q, true);

                        LinearLayout hero = new LinearLayout(activity);
                        hero.setOrientation(LinearLayout.VERTICAL);
                        hero.setPadding(
                                dp(activity, 14),
                                dp(activity, 12),
                                dp(activity, 14),
                                dp(activity, 12));
                        hero.setBackground(
                                roundedBg(CARD_SURFACE, GOLD, dp(activity, 2), dp(activity, 16)));
                        hero.addView(
                                makeLabel(
                                        activity,
                                        teams.size() + " ★ WATCHLIST TEAMS ARMED",
                                        15.0f,
                                        Color.WHITE,
                                        true));
                        hero.addView(
                                makeLabel(
                                        activity,
                                        "Fires TD triple-pulse & Red-Zone alert buzz for your ★ teams",
                                        11.5f,
                                        0xFFB8C7D9,
                                        false));
                        body.addView(hero);
                        body.addView(spaceV(activity, 9));

                        LinearLayout addRow = new LinearLayout(activity);
                        addRow.setOrientation(LinearLayout.HORIZONTAL);
                        final EditText etTeam =
                                makeInput(
                                        activity,
                                        "Add ★ Team (e.g. Lions, Michigan, Ravens)",
                                        "",
                                        InputType.TYPE_CLASS_TEXT);
                        addRow.addView(
                                etTeam,
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        addRow.addView(spaceH(activity, 6));
                        addRow.addView(
                                makePillBtn(
                                        activity,
                                        "+ ★ Team",
                                        GOLD,
                                        GOLD_DARK_FG,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                String nm = etTeam.getText().toString().trim();
                                                if (nm.isEmpty()) return;
                                                teams.add(nm);
                                                saveStringList(prefs, KEY_FAV_TEAMS, teams);
                                                rebuild[0].run();
                                            }
                                        }));
                        body.addView(addRow);
                        body.addView(spaceV(activity, 8));

                        for (int i = 0; i < teams.size(); i++) {
                            final int idx = i;
                            LinearLayout row = new LinearLayout(activity);
                            row.setOrientation(LinearLayout.HORIZONTAL);
                            row.setGravity(Gravity.CENTER_VERTICAL);
                            row.setPadding(
                                    dp(activity, 11),
                                    dp(activity, 8),
                                    dp(activity, 11),
                                    dp(activity, 8));
                            row.setBackground(
                                    roundedBg(
                                            0xFF101926,
                                            0x35FCC934,
                                            dp(activity, 1),
                                            dp(activity, 12)));
                            row.addView(
                                    makeLabel(activity, "★ " + teams.get(i), 13.5f, GOLD, true),
                                    new LinearLayout.LayoutParams(
                                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                            row.addView(
                                    makePillBtn(
                                            activity,
                                            "✕",
                                            0xFF2B151D,
                                            CRIMSON,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    teams.remove(idx);
                                                    saveStringList(prefs, KEY_FAV_TEAMS, teams);
                                                    rebuild[0].run();
                                                }
                                            }));
                            body.addView(row);
                            body.addView(spaceV(activity, 5));
                        }

                        body.addView(
                                makePillBtn(
                                        activity,
                                        "Touchdown Triple-Pulse: " + (tdOn ? "ON ✓" : "OFF"),
                                        tdOn ? 0xFF163226 : 0xFF172334,
                                        tdOn ? EMERALD : Color.WHITE,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                prefs.edit().putBoolean(KEY_FAV_TD, !tdOn).apply();
                                                rebuild[0].run();
                                            }
                                        }));
                        body.addView(spaceV(activity, 6));
                        body.addView(
                                makePillBtn(
                                        activity,
                                        "Red-Zone Entry Alert: " + (rzOn ? "ON ✓" : "OFF"),
                                        rzOn ? 0xFF163226 : 0xFF172334,
                                        rzOn ? EMERALD : Color.WHITE,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                prefs.edit().putBoolean(KEY_FAV_RZ, !rzOn).apply();
                                                rebuild[0].run();
                                            }
                                        }));
                        body.addView(spaceV(activity, 6));
                        body.addView(
                                makePillBtn(
                                        activity,
                                        "4Q One-Score Drama Buzz: " + (q4On ? "ON ✓" : "OFF"),
                                        q4On ? 0xFF163226 : 0xFF172334,
                                        q4On ? EMERALD : Color.WHITE,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                prefs.edit().putBoolean(KEY_FAV_4Q, !q4On).apply();
                                                rebuild[0].run();
                                            }
                                        }));
                        body.addView(spaceV(activity, 9));

                        LinearLayout testRow = new LinearLayout(activity);
                        testRow.setOrientation(LinearLayout.HORIZONTAL);
                        testRow.addView(
                                makePillBtn(
                                        activity,
                                        "Test Red-Zone Buzz",
                                        0xFF1A2838,
                                        SKY,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                if (soundEngine != null)
                                                    soundEngine.playEvent("whistle");
                                                Toast.makeText(
                                                                activity,
                                                                "Fired Red-Zone Alert Pattern!",
                                                                Toast.LENGTH_SHORT)
                                                        .show();
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        testRow.addView(spaceH(activity, 6));
                        testRow.addView(
                                makePillBtn(
                                        activity,
                                        "Test TD Pulse",
                                        GOLD,
                                        GOLD_DARK_FG,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                if (soundEngine != null)
                                                    soundEngine.playEvent("td");
                                                Toast.makeText(
                                                                activity,
                                                                "Fired Touchdown Triple-Pulse!",
                                                                Toast.LENGTH_SHORT)
                                                        .show();
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        body.addView(testRow);
                    }
                };
        rebuild[0].run();
        dlg.show();
    }

    // =========================================================================
    // 6. GLOVE-TAP QUICK RUSH / PASS SNAP TENDENCY COUNTER
    // =========================================================================
    public static void showGloveTapRushPassCounterSheet(
            final Activity activity,
            final UiTheme theme,
            final GameState game,
            final SoundHapticsEngine soundEngine) {
        final SharedPreferences prefs =
                activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        JSONArray parsed;
        try {
            parsed = new JSONArray(prefs.getString(KEY_GLOVE_HISTORY, "[]"));
        } catch (Exception e) {
            parsed = new JSONArray();
        }
        final List<JSONObject> hist = new ArrayList<>();
        for (int i = 0; i < parsed.length(); i++) {
            JSONObject o = parsed.optJSONObject(i);
            if (o != null) hist.add(o);
        }

        final LinearLayout body = new LinearLayout(activity);
        final Dialog dlg =
                createV83Sheet(
                        activity,
                        "GLOVE-TAP RUSH / PASS SNAP COUNTER",
                        "COLD-WEATHER OVERSIZED TARGETS  •  RUN / PASS % BY DOWN",
                        body);

        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        int rush = 0;
                        int pass = 0;
                        int d1Tot = 0;
                        int d1Rush = 0;
                        int d3Tot = 0;
                        int d3Pass = 0;
                        for (int i = 0; i < hist.size(); i++) {
                            JSONObject s = hist.get(i);
                            boolean isRush = "rush".equals(s.optString("type"));
                            int dn = s.optInt("down", 1);
                            if (isRush) rush++;
                            else pass++;
                            if (dn == 1) {
                                d1Tot++;
                                if (isRush) d1Rush++;
                            } else if (dn >= 3) {
                                d3Tot++;
                                if (!isRush) d3Pass++;
                            }
                        }
                        int tot = rush + pass;
                        String splitStr =
                                tot == 0
                                        ? "0 / 0 SNAPS (—)"
                                        : (Math.round((rush * 100f) / tot)
                                                + "% RUN  •  "
                                                + (100 - Math.round((rush * 100f) / tot))
                                                + "% PASS");
                        String d1Str =
                                d1Tot == 0
                                        ? "—"
                                        : (Math.round((d1Rush * 100f) / d1Tot) + "% Rush");
                        String d3Str =
                                d3Tot == 0
                                        ? "—"
                                        : (Math.round((d3Pass * 100f) / d3Tot) + "% Pass");

                        LinearLayout hero = new LinearLayout(activity);
                        hero.setOrientation(LinearLayout.VERTICAL);
                        hero.setPadding(
                                dp(activity, 14),
                                dp(activity, 12),
                                dp(activity, 14),
                                dp(activity, 12));
                        hero.setBackground(
                                roundedBg(CARD_SURFACE, SKY, dp(activity, 2), dp(activity, 16)));
                        hero.addView(makeLabel(activity, splitStr, 16.0f, GOLD, true));
                        hero.addView(
                                makeLabel(
                                        activity,
                                        "1st-Down: "
                                                + d1Str
                                                + "  •  3rd/4th-Down: "
                                                + d3Str
                                                + "  •  Live Down: "
                                                + game.down,
                                        11.5f,
                                        0xFFCBD5E1,
                                        false));
                        body.addView(hero);
                        body.addView(spaceV(activity, 10));

                        LinearLayout bigRow = new LinearLayout(activity);
                        bigRow.setOrientation(LinearLayout.HORIZONTAL);

                        TextView btnRush =
                                makePillBtn(
                                        activity,
                                        "+1 RUSH\n" + rush,
                                        0xFF143526,
                                        EMERALD,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                try {
                                                    JSONObject o = new JSONObject();
                                                    o.put("type", "rush");
                                                    o.put("down", Math.max(1, game.down));
                                                    hist.add(o);
                                                    saveJsonList(prefs, KEY_GLOVE_HISTORY, hist);
                                                    if (soundEngine != null)
                                                        soundEngine.triggerTick();
                                                    rebuild[0].run();
                                                } catch (Exception ignored) {
                                                }
                                            }
                                        });
                        btnRush.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f);
                        btnRush.setPadding(
                                dp(activity, 12),
                                dp(activity, 28),
                                dp(activity, 12),
                                dp(activity, 28));
                        bigRow.addView(
                                btnRush,
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                        bigRow.addView(spaceH(activity, 8));

                        TextView btnPass =
                                makePillBtn(
                                        activity,
                                        "+1 PASS\n" + pass,
                                        0xFF14283C,
                                        SKY,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                try {
                                                    JSONObject o = new JSONObject();
                                                    o.put("type", "pass");
                                                    o.put("down", Math.max(1, game.down));
                                                    hist.add(o);
                                                    saveJsonList(prefs, KEY_GLOVE_HISTORY, hist);
                                                    if (soundEngine != null)
                                                        soundEngine.triggerTick();
                                                    rebuild[0].run();
                                                } catch (Exception ignored) {
                                                }
                                            }
                                        });
                        btnPass.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f);
                        btnPass.setPadding(
                                dp(activity, 12),
                                dp(activity, 28),
                                dp(activity, 12),
                                dp(activity, 28));
                        bigRow.addView(
                                btnPass,
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        body.addView(bigRow);
                        body.addView(spaceV(activity, 10));

                        LinearLayout actRow = new LinearLayout(activity);
                        actRow.setOrientation(LinearLayout.HORIZONTAL);
                        actRow.addView(
                                makePillBtn(
                                        activity,
                                        "↶ Undo Last Snap",
                                        0xFF172334,
                                        Color.WHITE,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                if (!hist.isEmpty()) {
                                                    hist.remove(hist.size() - 1);
                                                    saveJsonList(prefs, KEY_GLOVE_HISTORY, hist);
                                                    rebuild[0].run();
                                                }
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        actRow.addView(spaceH(activity, 6));
                        actRow.addView(
                                makePillBtn(
                                        activity,
                                        "Reset to 0",
                                        0xFF2B151D,
                                        CRIMSON,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                hist.clear();
                                                saveJsonList(prefs, KEY_GLOVE_HISTORY, hist);
                                                rebuild[0].run();
                                            }
                                        }));
                        body.addView(actRow);
                    }
                };
        rebuild[0].run();
        dlg.show();
    }

    // =========================================================================
    // 7. 4-QUARTER MARATHON TURF OLED BATTERY-SAVER MODE
    // =========================================================================
    public static void showMarathonTurfBatterySaverSheet(
            final Activity activity,
            final UiTheme theme,
            final Runnable onThemeChanged) {
        final SharedPreferences prefs =
                activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        final LinearLayout body = new LinearLayout(activity);
        final Dialog dlg =
                createV83Sheet(
                        activity,
                        "4-QUARTER MARATHON TURF BATTERY-SAVER",
                        "PURE #000000 ACTUA OLED PIXELS-OFF  •  4-GAME TOURNAMENT MODE",
                        body);

        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        final boolean oled = prefs.getBoolean(KEY_MARATHON_OLED, false);
                        final boolean eco = prefs.getBoolean(KEY_MARATHON_ECO_SYNC, false);

                        LinearLayout hero = new LinearLayout(activity);
                        hero.setOrientation(LinearLayout.VERTICAL);
                        hero.setPadding(
                                dp(activity, 14),
                                dp(activity, 12),
                                dp(activity, 14),
                                dp(activity, 12));
                        hero.setBackground(
                                roundedBg(
                                        Color.BLACK,
                                        (oled || eco) ? EMERALD : 0x44FFFFFF,
                                        dp(activity, 2),
                                        dp(activity, 16)));
                        hero.addView(
                                makeLabel(
                                        activity,
                                        (oled || eco)
                                                ? "⚡ MARATHON TOURNAMENT POWER SAVER ACTIVE"
                                                : "STANDARD STADIUM BROADCAST POWER PROFILE",
                                        14.5f,
                                        (oled || eco) ? EMERALD : Color.WHITE,
                                        true));
                        hero.addView(
                                makeLabel(
                                        activity,
                                        "Engineered for all-day Saturday youth doubleheaders on Pixel Watch 4 & Pixel Phone",
                                        11.5f,
                                        0xFF94A3B8,
                                        false));
                        body.addView(hero);
                        body.addView(spaceV(activity, 10));

                        body.addView(
                                makePillBtn(
                                        activity,
                                        "Pure #000000 True-Black OLED Pixels-Off: "
                                                + (oled ? "ON ✓" : "OFF"),
                                        oled ? 0xFF143526 : 0xFF172334,
                                        oled ? EMERALD : Color.WHITE,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                prefs.edit()
                                                        .putBoolean(KEY_MARATHON_OLED, !oled)
                                                        .apply();
                                                if (onThemeChanged != null) onThemeChanged.run();
                                                rebuild[0].run();
                                            }
                                        }));
                        body.addView(spaceV(activity, 7));

                        body.addView(
                                makePillBtn(
                                        activity,
                                        "Eco Radio Sync Cadence (6.5s Poll): "
                                                + (eco ? "ON ✓" : "OFF"),
                                        eco ? 0xFF143526 : 0xFF172334,
                                        eco ? EMERALD : Color.WHITE,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                prefs.edit()
                                                        .putBoolean(KEY_MARATHON_ECO_SYNC, !eco)
                                                        .apply();
                                                rebuild[0].run();
                                            }
                                        }));
                        body.addView(spaceV(activity, 10));

                        LinearLayout row = new LinearLayout(activity);
                        row.setOrientation(LinearLayout.HORIZONTAL);
                        row.addView(
                                makePillBtn(
                                        activity,
                                        "Enable Full Marathon Saver",
                                        EMERALD,
                                        GOLD_DARK_FG,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                prefs.edit()
                                                        .putBoolean(KEY_MARATHON_OLED, true)
                                                        .putBoolean(KEY_MARATHON_ECO_SYNC, true)
                                                        .apply();
                                                if (onThemeChanged != null) onThemeChanged.run();
                                                rebuild[0].run();
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        row.addView(spaceH(activity, 6));
                        row.addView(
                                makePillBtn(
                                        activity,
                                        "Restore Broadcast UI",
                                        0xFF172334,
                                        Color.WHITE,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                prefs.edit()
                                                        .putBoolean(KEY_MARATHON_OLED, false)
                                                        .putBoolean(KEY_MARATHON_ECO_SYNC, false)
                                                        .apply();
                                                if (onThemeChanged != null) onThemeChanged.run();
                                                rebuild[0].run();
                                            }
                                        }));
                        body.addView(row);
                    }
                };
        rebuild[0].run();
        dlg.show();
    }

    private static void saveStringList(
            SharedPreferences prefs, String key, List<String> items) {
        JSONArray arr = new JSONArray();
        for (int i = 0; i < items.size(); i++) {
            arr.put(items.get(i));
        }
        prefs.edit().putString(key, arr.toString()).apply();
    }

    private static void saveJsonList(
            SharedPreferences prefs, String key, List<JSONObject> items) {
        JSONArray arr = new JSONArray();
        for (int i = 0; i < items.size(); i++) {
            arr.put(items.get(i));
        }
        prefs.edit().putString(key, arr.toString()).apply();
    }
}
