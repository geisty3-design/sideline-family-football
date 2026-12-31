package com.sidelinefamily.football;

import android.app.Activity;
import android.app.Dialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.DialogInterface;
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
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Sideline Family — Spring 7v7, Flag Tournament, Offseason Training & Top-8 Favorites Suite
 * (Wave 10 of 10 / v9.0.0):
 * Slotted cleanly across the 7 Sideline Studio Departments + Pinned Top-8 Bar:
 * 1. 7v7 Passing-Tournament Defensive-Stop & 4.0s Coverage-Sack Engine (Hub 1: officiating)
 * 2. Youth Flag 7.0s Pass Clock, 7-Yd Blitz Cone & 5-Yd No-Run-Zone Guard (Hub 1: officiating)
 * 3. NFHS / Youth Days 1–5 Preseason Heat-Acclimatization Tracker (Hub 2: safety)
 * 4. 28-Drill Position-Specific Coaching Drill Library across 7 Units (Hub 3: coaching)
 * 5. ★ My Top-8 Pinned Sideline Tools Customizer & Bar (Hub 3: coaching + Top of Studio)
 * 6. Offseason Weight-Room & Speed PR Tracker starting at 0 + .CSV (Hub 4: positions)
 * 7. 20-Point Objective Spring Tryout & Camp Evaluation Scorecard + .CSV (Hub 5: teamops)
 */
public final class Wave27Offseason7v7AndFavoritesSuite {

    private static final String PREFS_NAME = "sideline_v90_wave27_offseason_v1";
    private static final String KEY_PINNED_TOP8_JSON = "pinned_top8_titles_json";
    private static final String KEY_FLAG_AWAY_PULLS = "flag_away_pulls";
    private static final String KEY_FLAG_HOME_PULLS = "flag_home_pulls";
    private static final String KEY_FLAG_RUSH_VIOLATIONS = "flag_rush_violations";
    private static final String KEY_HEAT_TEAM_DAY = "heat_team_day";
    private static final String KEY_HEAT_ATHLETES_JSON = "heat_athletes_json";
    private static final String KEY_WEIGHT_PRS_JSON = "weight_speed_prs_json";
    private static final String KEY_TRYOUT_EVALS_JSON = "tryout_evals_json";

    private static final int GOLD = 0xFFFCC934;
    private static final int GOLD_DARK_FG = 0xFF10161E;
    private static final int EMERALD = 0xFF50E39A;
    private static final int CRIMSON = 0xFFFF5C6C;
    private static final int SKY = 0xFF38BDF8;
    private static final int DEEP_SURFACE = 0xFF070B10;

    private static final String[] DEFAULT_TOP8_TITLES = {
        "Giant 1•2•3•4 Down-Box",
        "AED & 911 Gate Card",
        "Animated Playbook",
        "MPR Auto-Sub Suggestor",
        "GoPro Highlight Tap",
        "Red-Zone & 4Q Alerts"
    };

    public interface SevenVsSevenScoreCallback {
        void onRecord7v7Score(String side, int points, String label, boolean isTouchdown);
    }

    private Wave27Offseason7v7AndFavoritesSuite() {}

    private static int dp(Context ctx, float val) {
        return Math.round(
                TypedValue.applyDimension(
                        TypedValue.COMPLEX_UNIT_DIP, val, ctx.getResources().getDisplayMetrics()));
    }

    private static String todayIso() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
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
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.0f);
        tv.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(dp(ctx, 12), dp(ctx, 8), dp(ctx, 12), dp(ctx, 8));
        tv.setBackground(roundedBg(bg, 0x33FFFFFF, dp(ctx, 1), dp(ctx, 18)));
        if (listener != null) {
            tv.setOnClickListener(listener);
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
        card.setPadding(dp(ctx, 14), dp(ctx, 12), dp(ctx, 14), dp(ctx, 12));
        card.setBackground(roundedBg(bg, stroke, dp(ctx, 1), dp(ctx, 16)));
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

    private static Dialog createSheetDialog(
            final Activity activity, String kicker, String title, LinearLayout bodyHost) {
        final Dialog dlg = new Dialog(activity);
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);

        LinearLayout outer = new LinearLayout(activity);
        outer.setOrientation(LinearLayout.VERTICAL);
        outer.setBackground(roundedBg(DEEP_SURFACE, 0x38FCC934, dp(activity, 1), dp(activity, 22)));
        outer.setPadding(dp(activity, 16), dp(activity, 14), dp(activity, 16), dp(activity, 16));

        LinearLayout hdr = new LinearLayout(activity);
        hdr.setOrientation(LinearLayout.HORIZONTAL);
        hdr.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout titleCol = new LinearLayout(activity);
        titleCol.setOrientation(LinearLayout.VERTICAL);
        TextView tvKicker = makeLabel(activity, kicker, 10.5f, GOLD, true);
        tvKicker.setLetterSpacing(0.08f);
        titleCol.addView(tvKicker);
        titleCol.addView(makeLabel(activity, title, 17.5f, Color.WHITE, true));
        hdr.addView(
                titleCol,
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView closeBtn =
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
                        });
        hdr.addView(closeBtn);
        outer.addView(hdr);
        outer.addView(spaceV(activity, 10));

        ScrollView sv = new ScrollView(activity);
        sv.addView(
                bodyHost,
                new ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        outer.addView(
                sv,
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        dlg.setContentView(outer);
        if (dlg.getWindow() != null) {
            dlg.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            int width =
                    (int)
                            (activity.getResources().getDisplayMetrics().widthPixels
                                    * 0.95f);
            dlg.getWindow().setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
        return dlg;
    }

    private static void shareOrCopyCsv(Activity activity, String subject, String csvBody) {
        try {
            ClipboardManager cm =
                    (ClipboardManager) activity.getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) {
                cm.setPrimaryClip(ClipData.newPlainText(subject, csvBody));
            }
            Intent send = new Intent(Intent.ACTION_SEND);
            send.setType("text/csv");
            send.putExtra(Intent.EXTRA_SUBJECT, subject);
            send.putExtra(Intent.EXTRA_TEXT, csvBody);
            activity.startActivity(Intent.createChooser(send, "Export .CSV — " + subject));
        } catch (Exception e) {
            Toast.makeText(activity, "Copied .CSV to clipboard", Toast.LENGTH_SHORT).show();
        }
    }

    private static String csvEscape(String raw) {
        if (raw == null) return "";
        String s = raw.replace("\"", "\"\"");
        if (s.contains(",") || s.contains("\"") || s.contains("\n")) {
            return "\"" + s + "\"";
        }
        return s;
    }

    // =========================================================================
    // 1. 7v7 PASSING-TOURNAMENT DEFENSIVE-STOP & 4.0s COVERAGE-SACK ENGINE
    // =========================================================================
    public static void show7v7TournamentEngineSheet(
            final Activity activity,
            final UiTheme theme,
            final GameState game,
            final SoundHapticsEngine soundEngine,
            final SevenVsSevenScoreCallback scoreCb) {
        LinearLayout body = new LinearLayout(activity);
        body.setOrientation(LinearLayout.VERTICAL);
        final Dialog dlg =
                createSheetDialog(
                        activity,
                        "1. GAME CONTROL, CLOCKS & OFFICIATING",
                        "7v7 Stop Scoring & 4.0s Sack Clock",
                        body);

        final Handler timerHandler = new Handler(Looper.getMainLooper());
        final int[] presetDecis = {40}; // 40 = 4.0s, 35 = 3.5s
        final int[] remDecis = {40};
        final boolean[] running = {false};
        final String[] targetSide = {"home".equals(game.possession) ? "home" : "away"};

        final TextView tvClock = makeLabel(activity, "4.0s", 40f, GOLD, true);
        tvClock.setGravity(Gravity.CENTER);

        final TextView tvClockSub =
                makeLabel(
                        activity,
                        "Tap Start on Snap • Auto-Horn Coverage Sack at 0.0s",
                        11.5f,
                        0xFF9FB2C8,
                        false);
        tvClockSub.setGravity(Gravity.CENTER);

        final Runnable[] tickTask = new Runnable[1];
        tickTask[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        if (!running[0]) return;
                        remDecis[0] = Math.max(0, remDecis[0] - 1);
                        tvClock.setText(
                                String.format(Locale.US, "%.1fs", remDecis[0] / 10.0f));
                        if (remDecis[0] == 0) {
                            running[0] = false;
                            tvClock.setTextColor(CRIMSON);
                            tvClockSub.setText("0.0s COVERAGE SACK! Credit Defense +2 Sack below");
                            if (soundEngine != null) soundEngine.playEvent("horn");
                            return;
                        }
                        tvClock.setTextColor(remDecis[0] <= 10 ? CRIMSON : EMERALD);
                        timerHandler.postDelayed(tickTask[0], 100L);
                    }
                };

        dlg.setOnDismissListener(
                new DialogInterface.OnDismissListener() {
                    @Override
                    public void onDismiss(DialogInterface d) {
                        running[0] = false;
                        timerHandler.removeCallbacksAndMessages(null);
                    }
                });

        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();

                        // Live Scoreboard Banner
                        LinearLayout sb = makeCard(activity, 0xFF101A28, 0x44FCC934);
                        TextView tvSb =
                                makeLabel(
                                        activity,
                                        game.awayName
                                                + " "
                                                + game.awayScore
                                                + "  —  "
                                                + game.homeScore
                                                + " "
                                                + game.homeName,
                                        15.5f,
                                        Color.WHITE,
                                        true);
                        tvSb.setGravity(Gravity.CENTER);
                        sb.addView(tvSb);
                        body.addView(sb);
                        body.addView(spaceV(activity, 10));

                        // 4.0s / 3.5s Coverage-Sack Timer Card
                        LinearLayout timerCard = makeCard(activity, 0xFF0E1722, 0x3838BDF8);
                        LinearLayout modeRow = new LinearLayout(activity);
                        modeRow.setOrientation(LinearLayout.HORIZONTAL);
                        TextView btn40 =
                                makePillBtn(
                                        activity,
                                        "4.0s Standard 7v7",
                                        presetDecis[0] == 40 ? GOLD : 0xFF182434,
                                        presetDecis[0] == 40 ? GOLD_DARK_FG : Color.WHITE,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                running[0] = false;
                                                timerHandler.removeCallbacksAndMessages(null);
                                                presetDecis[0] = 40;
                                                remDecis[0] = 40;
                                                tvClock.setText("4.0s");
                                                tvClock.setTextColor(GOLD);
                                                tvClockSub.setText(
                                                        "Tap Start on Snap • Auto-Horn at 0.0s");
                                                if (soundEngine != null) soundEngine.triggerTick();
                                                rebuild[0].run();
                                            }
                                        });
                        TextView btn35 =
                                makePillBtn(
                                        activity,
                                        "3.5s Elite / HS",
                                        presetDecis[0] == 35 ? GOLD : 0xFF182434,
                                        presetDecis[0] == 35 ? GOLD_DARK_FG : Color.WHITE,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                running[0] = false;
                                                timerHandler.removeCallbacksAndMessages(null);
                                                presetDecis[0] = 35;
                                                remDecis[0] = 35;
                                                tvClock.setText("3.5s");
                                                tvClock.setTextColor(GOLD);
                                                tvClockSub.setText(
                                                        "Tap Start on Snap • Auto-Horn at 0.0s");
                                                if (soundEngine != null) soundEngine.triggerTick();
                                                rebuild[0].run();
                                            }
                                        });
                        modeRow.addView(
                                btn40,
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        modeRow.addView(spaceH(activity, 8));
                        modeRow.addView(
                                btn35,
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        timerCard.addView(modeRow);
                        timerCard.addView(spaceV(activity, 8));
                        if (tvClock.getParent() != null) {
                            ((ViewGroup) tvClock.getParent()).removeView(tvClock);
                        }
                        if (tvClockSub.getParent() != null) {
                            ((ViewGroup) tvClockSub.getParent()).removeView(tvClockSub);
                        }
                        timerCard.addView(tvClock);
                        timerCard.addView(tvClockSub);
                        timerCard.addView(spaceV(activity, 8));

                        LinearLayout ctrlRow = new LinearLayout(activity);
                        ctrlRow.setOrientation(LinearLayout.HORIZONTAL);
                        TextView btnStart =
                                makePillBtn(
                                        activity,
                                        running[0] ? "Pause Sack Clock" : "▶ Snap / Start Clock",
                                        running[0] ? CRIMSON : EMERALD,
                                        GOLD_DARK_FG,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                if (running[0]) {
                                                    running[0] = false;
                                                    timerHandler.removeCallbacksAndMessages(null);
                                                } else {
                                                    if (remDecis[0] <= 0) {
                                                        remDecis[0] = presetDecis[0];
                                                    }
                                                    running[0] = true;
                                                    if (soundEngine != null)
                                                        soundEngine.playEvent("whistle");
                                                    timerHandler.postDelayed(tickTask[0], 100L);
                                                }
                                                rebuild[0].run();
                                            }
                                        });
                        TextView btnReset =
                                makePillBtn(
                                        activity,
                                        "Reset",
                                        0xFF1A2535,
                                        Color.WHITE,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                running[0] = false;
                                                timerHandler.removeCallbacksAndMessages(null);
                                                remDecis[0] = presetDecis[0];
                                                tvClock.setText(
                                                        String.format(
                                                                Locale.US,
                                                                "%.1fs",
                                                                remDecis[0] / 10.0f));
                                                tvClock.setTextColor(GOLD);
                                                tvClockSub.setText(
                                                        "Tap Start on Snap • Auto-Horn at 0.0s");
                                                if (soundEngine != null) soundEngine.triggerTick();
                                                rebuild[0].run();
                                            }
                                        });
                        ctrlRow.addView(
                                btnStart,
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.5f));
                        ctrlRow.addView(spaceH(activity, 8));
                        ctrlRow.addView(
                                btnReset,
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.8f));
                        timerCard.addView(ctrlRow);
                        body.addView(timerCard);
                        body.addView(spaceV(activity, 10));

                        // Team Selector for 7v7 Scoring
                        LinearLayout scoreCard = makeCard(activity, 0xFF101926, 0x33FFFFFF);
                        scoreCard.addView(
                                makeLabel(
                                        activity,
                                        "CREDIT 7v7 TOURNAMENT POINTS TO TEAM",
                                        10.5f,
                                        GOLD,
                                        true));
                        scoreCard.addView(spaceV(activity, 6));

                        LinearLayout sideRow = new LinearLayout(activity);
                        sideRow.setOrientation(LinearLayout.HORIZONTAL);
                        final boolean isAway = "away".equals(targetSide[0]);
                        sideRow.addView(
                                makePillBtn(
                                        activity,
                                        "● " + game.awayName,
                                        isAway ? SKY : 0xFF182230,
                                        isAway ? GOLD_DARK_FG : Color.WHITE,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                targetSide[0] = "away";
                                                if (soundEngine != null) soundEngine.triggerTick();
                                                rebuild[0].run();
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        sideRow.addView(spaceH(activity, 8));
                        sideRow.addView(
                                makePillBtn(
                                        activity,
                                        "● " + game.homeName,
                                        !isAway ? EMERALD : 0xFF182230,
                                        !isAway ? GOLD_DARK_FG : Color.WHITE,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                targetSide[0] = "home";
                                                if (soundEngine != null) soundEngine.triggerTick();
                                                rebuild[0].run();
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        scoreCard.addView(sideRow);
                        scoreCard.addView(spaceV(activity, 10));

                        final String[][] actions = {
                            {"+2 Def Stop (4th Down)", "2", "7v7 Defensive Stop (+2)", "false"},
                            {"+3 Interception (INT)", "3", "7v7 Interception (+3)", "false"},
                            {"+2 Coverage Sack (4.0s)", "2", "7v7 4.0s Coverage Sack (+2)", "false"},
                            {"+6 Passing Touchdown", "6", "7v7 Passing Touchdown", "true"},
                            {"+1 PAT (From 5-Yd)", "1", "7v7 5-Yd Conversion (+1)", "false"},
                            {"+2 PAT (From 10-Yd)", "2", "7v7 10-Yd Conversion (+2)", "false"}
                        };

                        for (int i = 0; i < actions.length; i += 2) {
                            LinearLayout r = new LinearLayout(activity);
                            r.setOrientation(LinearLayout.HORIZONTAL);
                            for (int j = 0; j < 2 && (i + j) < actions.length; j++) {
                                final String[] act = actions[i + j];
                                final int pts = Integer.parseInt(act[1]);
                                final boolean isTd = Boolean.parseBoolean(act[3]);
                                int bg = isTd ? GOLD : (pts == 3 ? 0xFF1E3A5F : 0xFF172B24);
                                int fg = isTd ? GOLD_DARK_FG : Color.WHITE;
                                TextView b =
                                        makePillBtn(
                                                activity,
                                                act[0],
                                                bg,
                                                fg,
                                                new View.OnClickListener() {
                                                    @Override
                                                    public void onClick(View v) {
                                                        if (scoreCb != null) {
                                                            scoreCb.onRecord7v7Score(
                                                                    targetSide[0],
                                                                    pts,
                                                                    act[2],
                                                                    isTd);
                                                        }
                                                        rebuild[0].run();
                                                    }
                                                });
                                r.addView(
                                        b,
                                        new LinearLayout.LayoutParams(
                                                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                                if (j == 0) r.addView(spaceH(activity, 8));
                            }
                            scoreCard.addView(r);
                            if (i + 2 < actions.length) scoreCard.addView(spaceV(activity, 8));
                        }

                        body.addView(scoreCard);
                    }
                };

        rebuild[0].run();
        dlg.show();
    }

    // =========================================================================
    // 2. YOUTH FLAG 7.0s PASS CLOCK, 7-YD BLITZ CONE & 5-YD NO-RUN-ZONE GUARD
    // =========================================================================
    public static void showFlagBeltAndRusherClockSheet(
            final Activity activity,
            final UiTheme theme,
            final GameState game,
            final SoundHapticsEngine soundEngine) {
        final SharedPreferences sp =
                activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        LinearLayout body = new LinearLayout(activity);
        body.setOrientation(LinearLayout.VERTICAL);
        final Dialog dlg =
                createSheetDialog(
                        activity,
                        "1. GAME CONTROL, CLOCKS & OFFICIATING",
                        "Youth Flag 7s Clock & 7-Yd Blitz Cone",
                        body);

        final Handler timerHandler = new Handler(Looper.getMainLooper());
        final int[] remDecis = {70}; // 7.0s NFL FLAG / Youth Flag pass clock
        final boolean[] running = {false};

        final TextView tvClock = makeLabel(activity, "7.0s", 38f, GOLD, true);
        tvClock.setGravity(Gravity.CENTER);

        final Runnable[] tickTask = new Runnable[1];
        tickTask[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        if (!running[0]) return;
                        remDecis[0] = Math.max(0, remDecis[0] - 1);
                        tvClock.setText(
                                String.format(Locale.US, "%.1fs", remDecis[0] / 10.0f));
                        if (remDecis[0] == 0) {
                            running[0] = false;
                            tvClock.setTextColor(CRIMSON);
                            if (soundEngine != null) soundEngine.playEvent("horn");
                            Toast.makeText(
                                            activity,
                                            "7.0s Pass Clock Expired — Loss of Down!",
                                            Toast.LENGTH_SHORT)
                                    .show();
                            return;
                        }
                        tvClock.setTextColor(remDecis[0] <= 20 ? CRIMSON : EMERALD);
                        timerHandler.postDelayed(tickTask[0], 100L);
                    }
                };

        dlg.setOnDismissListener(
                new DialogInterface.OnDismissListener() {
                    @Override
                    public void onDismiss(DialogInterface d) {
                        running[0] = false;
                        timerHandler.removeCallbacksAndMessages(null);
                    }
                });

        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();

                        int fLen = Math.max(40, game.fieldLength);
                        int mid = fLen / 2;
                        int los = Math.max(1, Math.min(fLen - 1, game.ballOn));
                        boolean goingRight = !"home".equals(game.possession);
                        int distToGoal = goingRight ? (fLen - los) : los;
                        int distToMid = goingRight ? (mid - los) : (los - mid);
                        boolean inNoRunGoal = distToGoal > 0 && distToGoal <= 5;
                        boolean inNoRunMid = distToMid > 0 && distToMid <= 5;
                        boolean noRunActive = inNoRunGoal || inNoRunMid;
                        int blitzConeSpot =
                                goingRight
                                        ? Math.min(fLen, los + 7)
                                        : Math.max(0, los - 7);

                        // No-Run-Zone & 7-Yd Blitz Cone Banner
                        LinearLayout zoneCard =
                                makeCard(
                                        activity,
                                        noRunActive ? 0xFF33131B : 0xFF10241D,
                                        noRunActive ? CRIMSON : EMERALD);
                        zoneCard.addView(
                                makeLabel(
                                        activity,
                                        noRunActive
                                                ? "⚠ NO-RUN ZONE ACTIVE (PASS ONLY!)"
                                                : "✓ RUN OR PASS LEGAL AT CURRENT SPOT",
                                        13.0f,
                                        noRunActive ? CRIMSON : EMERALD,
                                        true));
                        zoneCard.addView(spaceV(activity, 4));
                        zoneCard.addView(
                                makeLabel(
                                        activity,
                                        "LOS: "
                                                + los
                                                + "-Yd  •  7-Yd Blitz Rusher Cone: "
                                                + blitzConeSpot
                                                + "-Yd  •  Midfield: "
                                                + mid
                                                + "-Yd",
                                        12.0f,
                                        Color.WHITE,
                                        false));
                        body.addView(zoneCard);
                        body.addView(spaceV(activity, 10));

                        // 7.0s Pass Clock Card
                        LinearLayout clkCard = makeCard(activity, 0xFF0E1722, 0x38FCC934);
                        clkCard.addView(
                                makeLabel(
                                        activity,
                                        "7.0-SECOND FLAG QB PASS CLOCK",
                                        10.5f,
                                        GOLD,
                                        true));
                        if (tvClock.getParent() != null) {
                            ((ViewGroup) tvClock.getParent()).removeView(tvClock);
                        }
                        clkCard.addView(tvClock);
                        clkCard.addView(spaceV(activity, 6));

                        LinearLayout row = new LinearLayout(activity);
                        row.setOrientation(LinearLayout.HORIZONTAL);
                        row.addView(
                                makePillBtn(
                                        activity,
                                        running[0] ? "Pause 7.0s" : "▶ Start 7.0s Pass Clock",
                                        running[0] ? CRIMSON : GOLD,
                                        GOLD_DARK_FG,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                if (running[0]) {
                                                    running[0] = false;
                                                    timerHandler.removeCallbacksAndMessages(null);
                                                } else {
                                                    if (remDecis[0] <= 0) remDecis[0] = 70;
                                                    running[0] = true;
                                                    if (soundEngine != null)
                                                        soundEngine.playEvent("whistle");
                                                    timerHandler.postDelayed(tickTask[0], 100L);
                                                }
                                                rebuild[0].run();
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.5f));
                        row.addView(spaceH(activity, 8));
                        row.addView(
                                makePillBtn(
                                        activity,
                                        "Reset 7.0s",
                                        0xFF1A2535,
                                        Color.WHITE,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                running[0] = false;
                                                timerHandler.removeCallbacksAndMessages(null);
                                                remDecis[0] = 70;
                                                tvClock.setText("7.0s");
                                                tvClock.setTextColor(GOLD);
                                                if (soundEngine != null) soundEngine.triggerTick();
                                                rebuild[0].run();
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.9f));
                        clkCard.addView(row);
                        body.addView(clkCard);
                        body.addView(spaceV(activity, 10));

                        // Flag-Pull & <7-Yd Illegal Rush Ledger (Starts at 0)
                        final int awayPulls = sp.getInt(KEY_FLAG_AWAY_PULLS, 0);
                        final int homePulls = sp.getInt(KEY_FLAG_HOME_PULLS, 0);
                        final int rushViol = sp.getInt(KEY_FLAG_RUSH_VIOLATIONS, 0);

                        LinearLayout pullCard = makeCard(activity, 0xFF101926, 0x33FFFFFF);
                        pullCard.addView(
                                makeLabel(
                                        activity,
                                        "FLAG-BELT PULLS & <7-YD RUSH VIOLATIONS",
                                        10.5f,
                                        SKY,
                                        true));
                        pullCard.addView(spaceV(activity, 8));

                        LinearLayout pRow = new LinearLayout(activity);
                        pRow.setOrientation(LinearLayout.HORIZONTAL);
                        pRow.addView(
                                makePillBtn(
                                        activity,
                                        game.awayName + " Pulls: " + awayPulls + " (+1)",
                                        0xFF172738,
                                        SKY,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                sp.edit()
                                                        .putInt(KEY_FLAG_AWAY_PULLS, awayPulls + 1)
                                                        .apply();
                                                if (soundEngine != null) soundEngine.triggerTick();
                                                rebuild[0].run();
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        pRow.addView(spaceH(activity, 8));
                        pRow.addView(
                                makePillBtn(
                                        activity,
                                        game.homeName + " Pulls: " + homePulls + " (+1)",
                                        0xFF152B22,
                                        EMERALD,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                sp.edit()
                                                        .putInt(KEY_FLAG_HOME_PULLS, homePulls + 1)
                                                        .apply();
                                                if (soundEngine != null) soundEngine.triggerTick();
                                                rebuild[0].run();
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        pullCard.addView(pRow);
                        pullCard.addView(spaceV(activity, 8));

                        LinearLayout vRow = new LinearLayout(activity);
                        vRow.setOrientation(LinearLayout.HORIZONTAL);
                        vRow.addView(
                                makePillBtn(
                                        activity,
                                        "Illegal <7-Yd Rush: " + rushViol + " (+1)",
                                        0xFF33161E,
                                        CRIMSON,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                sp.edit()
                                                        .putInt(
                                                                KEY_FLAG_RUSH_VIOLATIONS,
                                                                rushViol + 1)
                                                        .apply();
                                                if (soundEngine != null)
                                                    soundEngine.playEvent("flag");
                                                rebuild[0].run();
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.4f));
                        vRow.addView(spaceH(activity, 8));
                        vRow.addView(
                                makePillBtn(
                                        activity,
                                        "Reset (0)",
                                        0xFF1A2535,
                                        Color.WHITE,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                sp.edit()
                                                        .putInt(KEY_FLAG_AWAY_PULLS, 0)
                                                        .putInt(KEY_FLAG_HOME_PULLS, 0)
                                                        .putInt(KEY_FLAG_RUSH_VIOLATIONS, 0)
                                                        .apply();
                                                if (soundEngine != null) soundEngine.triggerTick();
                                                rebuild[0].run();
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.8f));
                        pullCard.addView(vRow);
                        body.addView(pullCard);
                    }
                };

        rebuild[0].run();
        dlg.show();
    }

    // =========================================================================
    // 3. NFHS / YOUTH DAYS 1–5 PRESEASON HEAT-ACCLIMATIZATION TRACKER
    // =========================================================================
    private static String describeHeatDayEquipment(int day) {
        if (day <= 0) return "Day 0 — Not Started (0 practices logged)";
        if (day <= 2) return "Day " + day + " — HELMETS ONLY (No shoulder pads, zero live contact)";
        if (day <= 4) return "Day " + day + " — SHELLS ONLY (Helmet + shoulder pads, bags/shields only)";
        if (day == 5) return "Day 5 — FULL PADS UNLOCKED (Thud tempo, 3-hr daily cap)";
        return "Day " + day + "+ — FULL CONTACT CLEARED (5-day acclimatization complete ✓)";
    }

    public static void showHeatAcclimatizationTrackerSheet(
            final Activity activity,
            final UiTheme theme,
            final List<GameState.RosterPlayer> players) {
        final SharedPreferences sp =
                activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        LinearLayout body = new LinearLayout(activity);
        body.setOrientation(LinearLayout.VERTICAL);
        final Dialog dlg =
                createSheetDialog(
                        activity,
                        "2. EMERGENCY, WEATHER & MEDICAL SAFETY",
                        "Days 1–5 Heat-Acclimatization Guard",
                        body);

        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();

                        final int teamDay = sp.getInt(KEY_HEAT_TEAM_DAY, 0);
                        int statusColor =
                                teamDay >= 6 ? EMERALD : (teamDay == 0 ? 0xFF9FB2C8 : GOLD);

                        LinearLayout banner = makeCard(activity, 0xFF101C28, statusColor);
                        banner.addView(
                                makeLabel(
                                        activity,
                                        "NFHS / PIAA / YOUTH 5-DAY EQUIPMENT GATE",
                                        10.5f,
                                        GOLD,
                                        true));
                        banner.addView(spaceV(activity, 4));
                        banner.addView(
                                makeLabel(
                                        activity,
                                        describeHeatDayEquipment(teamDay),
                                        13.5f,
                                        statusColor,
                                        true));
                        banner.addView(spaceV(activity, 8));

                        LinearLayout dayRow = new LinearLayout(activity);
                        dayRow.setOrientation(LinearLayout.HORIZONTAL);
                        for (int d = 0; d <= 6; d++) {
                            final int pick = d;
                            String lbl = d == 6 ? "6+" : ("D" + d);
                            TextView chip =
                                    makePillBtn(
                                            activity,
                                            lbl,
                                            teamDay == pick ? GOLD : 0xFF182434,
                                            teamDay == pick ? GOLD_DARK_FG : Color.WHITE,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    sp.edit()
                                                            .putInt(KEY_HEAT_TEAM_DAY, pick)
                                                            .apply();
                                                    rebuild[0].run();
                                                }
                                            });
                            chip.setPadding(
                                    dp(activity, 6),
                                    dp(activity, 7),
                                    dp(activity, 6),
                                    dp(activity, 7));
                            dayRow.addView(
                                    chip,
                                    new LinearLayout.LayoutParams(
                                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                            if (d < 6) dayRow.addView(spaceH(activity, 4));
                        }
                        banner.addView(dayRow);
                        body.addView(banner);
                        body.addView(spaceV(activity, 10));

                        // Individual Athlete Acclimatization List (starts cleanly at 0)
                        JSONArray arr;
                        try {
                            arr = new JSONArray(sp.getString(KEY_HEAT_ATHLETES_JSON, "[]"));
                        } catch (Exception e) {
                            arr = new JSONArray();
                        }
                        final JSONArray finalArr = arr;

                        LinearLayout addCard = makeCard(activity, 0xFF101926, 0x33FFFFFF);
                        addCard.addView(
                                makeLabel(
                                        activity,
                                        "INDIVIDUAL ATHLETE ACCLIMATIZATION ("
                                                + finalArr.length()
                                                + " LOGGED)",
                                        10.5f,
                                        SKY,
                                        true));
                        addCard.addView(spaceV(activity, 6));

                        final EditText etName =
                                makeInput(
                                        activity,
                                        "Athlete Name & # (e.g. #12 Jordan)",
                                        "",
                                        InputType.TYPE_CLASS_TEXT);
                        addCard.addView(etName);
                        addCard.addView(spaceV(activity, 8));

                        LinearLayout btnRow = new LinearLayout(activity);
                        btnRow.setOrientation(LinearLayout.HORIZONTAL);
                        btnRow.addView(
                                makePillBtn(
                                        activity,
                                        "+ Add Athlete (Day 0)",
                                        GOLD,
                                        GOLD_DARK_FG,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                String nm = etName.getText().toString().trim();
                                                if (nm.isEmpty()) {
                                                    Toast.makeText(
                                                                    activity,
                                                                    "Enter athlete name first",
                                                                    Toast.LENGTH_SHORT)
                                                            .show();
                                                    return;
                                                }
                                                try {
                                                    JSONObject o = new JSONObject();
                                                    o.put("name", nm);
                                                    o.put("days", 0);
                                                    o.put("updated", todayIso());
                                                    finalArr.put(o);
                                                    sp.edit()
                                                            .putString(
                                                                    KEY_HEAT_ATHLETES_JSON,
                                                                    finalArr.toString())
                                                            .apply();
                                                    rebuild[0].run();
                                                } catch (Exception ignored) {
                                                }
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.2f));

                        if (players != null && !players.isEmpty()) {
                            btnRow.addView(spaceH(activity, 8));
                            btnRow.addView(
                                    makePillBtn(
                                            activity,
                                            "Import Roster (Day 0)",
                                            0xFF172A3A,
                                            SKY,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    try {
                                                        for (GameState.RosterPlayer p : players) {
                                                            String tag = p.displayTag();
                                                            boolean exists = false;
                                                            for (int i = 0;
                                                                    i < finalArr.length();
                                                                    i++) {
                                                                if (tag.equalsIgnoreCase(
                                                                        finalArr.getJSONObject(i)
                                                                                .optString(
                                                                                        "name"))) {
                                                                    exists = true;
                                                                    break;
                                                                }
                                                            }
                                                            if (!exists) {
                                                                JSONObject o = new JSONObject();
                                                                o.put("name", tag);
                                                                o.put("days", 0);
                                                                o.put("updated", todayIso());
                                                                finalArr.put(o);
                                                            }
                                                        }
                                                        sp.edit()
                                                                .putString(
                                                                        KEY_HEAT_ATHLETES_JSON,
                                                                        finalArr.toString())
                                                                .apply();
                                                        rebuild[0].run();
                                                    } catch (Exception ignored) {
                                                    }
                                                }
                                            }),
                                    new LinearLayout.LayoutParams(
                                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        }
                        addCard.addView(btnRow);

                        if (finalArr.length() == 0) {
                            addCard.addView(spaceV(activity, 8));
                            addCard.addView(
                                    makeLabel(
                                            activity,
                                            "0 athletes logged yet — late arrivals track their own Days 1–5 independently.",
                                            11.5f,
                                            0xFF9FB2C8,
                                            false));
                        } else {
                            for (int i = 0; i < finalArr.length(); i++) {
                                final int idx = i;
                                final JSONObject rowObj = finalArr.optJSONObject(i);
                                if (rowObj == null) continue;
                                final String nm = rowObj.optString("name", "Athlete");
                                final int dCount = rowObj.optInt("days", 0);
                                addCard.addView(spaceV(activity, 8));

                                LinearLayout r = new LinearLayout(activity);
                                r.setOrientation(LinearLayout.HORIZONTAL);
                                r.setGravity(Gravity.CENTER_VERTICAL);

                                LinearLayout info = new LinearLayout(activity);
                                info.setOrientation(LinearLayout.VERTICAL);
                                info.addView(makeLabel(activity, nm, 13f, Color.WHITE, true));
                                info.addView(
                                        makeLabel(
                                                activity,
                                                describeHeatDayEquipment(dCount),
                                                11f,
                                                dCount >= 5 ? EMERALD : GOLD,
                                                false));
                                r.addView(
                                        info,
                                        new LinearLayout.LayoutParams(
                                                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                                TextView plusBtn =
                                        makePillBtn(
                                                activity,
                                                "+1 Day",
                                                0xFF173126,
                                                EMERALD,
                                                new View.OnClickListener() {
                                                    @Override
                                                    public void onClick(View v) {
                                                        try {
                                                            rowObj.put("days", dCount + 1);
                                                            rowObj.put("updated", todayIso());
                                                            sp.edit()
                                                                    .putString(
                                                                            KEY_HEAT_ATHLETES_JSON,
                                                                            finalArr.toString())
                                                                    .apply();
                                                            rebuild[0].run();
                                                        } catch (Exception ignored) {
                                                        }
                                                    }
                                                });
                                r.addView(plusBtn);
                                addCard.addView(r);
                            }

                            addCard.addView(spaceV(activity, 10));
                            LinearLayout expRow = new LinearLayout(activity);
                            expRow.setOrientation(LinearLayout.HORIZONTAL);
                            expRow.addView(
                                    makePillBtn(
                                            activity,
                                            "Export Compliance .CSV",
                                            0xFF172838,
                                            SKY,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    StringBuilder sb = new StringBuilder();
                                                    sb.append(
                                                            "Athlete,AcclimDays,AllowedEquipment,Updated\n");
                                                    for (int i = 0; i < finalArr.length(); i++) {
                                                        JSONObject o = finalArr.optJSONObject(i);
                                                        if (o == null) continue;
                                                        int d = o.optInt("days", 0);
                                                        sb.append(csvEscape(o.optString("name")))
                                                                .append(",")
                                                                .append(d)
                                                                .append(",")
                                                                .append(
                                                                        csvEscape(
                                                                                describeHeatDayEquipment(
                                                                                        d)))
                                                                .append(",")
                                                                .append(
                                                                        csvEscape(
                                                                                o.optString(
                                                                                        "updated")))
                                                                .append("\n");
                                                    }
                                                    shareOrCopyCsv(
                                                            activity,
                                                            "Heat Acclimatization Log",
                                                            sb.toString());
                                                }
                                            }),
                                    new LinearLayout.LayoutParams(
                                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.3f));
                            expRow.addView(spaceH(activity, 8));
                            expRow.addView(
                                    makePillBtn(
                                            activity,
                                            "Clear All",
                                            0xFF2E151C,
                                            CRIMSON,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    sp.edit()
                                                            .putInt(KEY_HEAT_TEAM_DAY, 0)
                                                            .putString(KEY_HEAT_ATHLETES_JSON, "[]")
                                                            .apply();
                                                    rebuild[0].run();
                                                }
                                            }),
                                    new LinearLayout.LayoutParams(
                                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.8f));
                            addCard.addView(expRow);
                        }

                        body.addView(addCard);
                    }
                };

        rebuild[0].run();
        dlg.show();
    }

    // =========================================================================
    // 4. 28-DRILL POSITION-SPECIFIC COACHING DRILL LIBRARY (7 UNITS × 4 DRILLS)
    // =========================================================================
    private static final String[][] DRILL_CATALOG = {
        {"QB", "3-5-7 Rhythm Drop & Hitch", "8 min", "4 cones + footballs", "Eyes downfield, ball high at chest, front cleat points to target on hitch."},
        {"QB", "Pocket Slide & Climb Ladder", "10 min", "4 bags + 2 rushers", "Two hands on ball in traffic, slide lateral/climb vertical without dropping eyes."},
        {"QB", "RPO Mesh Ride & Conflict Key", "10 min", "RB + slot WR + defender", "Long soft mesh ride; pull & fire slant immediately if conflict LB steps up."},
        {"QB", "Red-Zone Fade & Back-Shoulder", "8 min", "2 pylons + boundary cones", "High-arc corner drop for fade; firm hip-level outside shoulder vs even DB."},

        {"RB & WR", "Gauntlet High-&-Tight Ball Security", "8 min", "4 padded shields", "5 points of pressure, wrist above elbow, zero daylight through gauntlet."},
        {"RB & WR", "Top-of-Route Sink & Friendly Angle", "10 min", "Route cones at 10 yds", "Drop hips on break step, work back toward QB at 45° instead of drifting flat."},
        {"RB & WR", "Diamond Press-Release Footfire", "8 min", "LOS tape + DB mirror", "Quick lateral jab inside, swipe DB wrist, re-stack vertical cylinder."},
        {"RB & WR", "Jump-Cut Vision Through A/B Gap", "10 min", "3 pop-up bags", "Press frontside hip hard, plant outside foot and cut vertical without slowing."},

        {"O-Line", "6-Inch Power Step & Inside Hands", "10 min", "Chute + hand shields", "Flat back, violent thumbs-up punch inside breastplate, short 6-inch second step."},
        {"O-Line", "Zone Combo Climb to Mike LB", "10 min", "2 shields (DT + LB)", "Four eyes on LB! Hip-to-hip overtake while backside tackle climbs vertical."},
        {"O-Line", "Kick-Slide Mirror Dodge", "8 min", "10-yd lane cones", "Inside post foot anchored, shoulders square, punch when rusher enters frame."},
        {"O-Line", "Pull-&-Log Skip Pull Alley", "8 min", "2 trash cans + LB bag", "Open hips or skip-pull tight to double-team, square shoulders through hole."},

        {"D-Line", "Get-Off & Half-Man Rip Escape", "8 min", "Ball-on-stick + bags", "Move on ball movement, attack outer half of blocker, violent upward rip."},
        {"D-Line", "Block-Destruction Push-Pull Shed", "10 min", "Heavy sled / OL partner", "Lock elbows inside frame, feel forward lean, jerk cloth & clear hips."},
        {"D-Line", "Contain Rush & Pass-Lane Hands", "8 min", "QB dummy + hoops", "Never run past QB depth; match throwing hand vertical when QB hitches."},
        {"D-Line", "T-E Twist Stunt Choreography", "10 min", "2 OL bags + QB cone", "Penetrator sticks vertical first; looper scrapes tight hip-to-hip behind."},

        {"Linebackers", "Guard-Key Downhill Scrape & Fill", "10 min", "2 guards + RB", "Read guard hat (pull/pass/down), scrape tight over top, shock with near shoulder."},
        {"Linebackers", "45° Hook/Curl Zone Drop & Break", "8 min", "3 cones + QB", "Crossover run with eyes on QB front shoulder, plant & drive on front-hand separation."},
        {"Linebackers", "Hawk Leverage Profile Tackle (Bags)", "10 min", "Tackle ring / pop-up bag", "Track near hip, cheek-to-cheek, wrap & roll on padded ring — head completely out."},
        {"Linebackers", "A-Gap Green-Dog Timing Blitz", "8 min", "RB + center bag", "Read RB block/release; if RB stays in, attack half-man edge of RB violently."},

        {"Defensive Backs", "W-Drill Pedal, Plant & Drive", "8 min", "5 cones in W pattern", "Low nose-over-toes backpedal, zero false step on 45° forward plant."},
        {"Defensive Backs", "In-Phase Hip-Turn & High-Point", "10 min", "Sideline + deep balls", "Stay on top shoulder, lean & locate through WR hands before looking back."},
        {"Defensive Backs", "Zone Pattern-Match Carry-Deliver", "10 min", "2 WRs + slot LB", "Communicate 'IN/OUT' loud, pass crosser cleanly and squeeze vertical seam."},
        {"Defensive Backs", "Open-Field Vice Leverage Angle", "8 min", "15-yd alley cones", "Force runner to sideline help, shorten stride at 3 yards, near-foot breakdown."},

        {"Special Teams & Flag", "Flag-Belt Near-Hip Dive & Two-Hand Pull", "8 min", "Flag belts + 8-yd box", "Eyes locked on belt buckle (never shoulders), attack both hips with two hands."},
        {"Special Teams & Flag", "7-Yd Blitz Cone Start & Breakdown", "8 min", "LOS + 7-yd cone + QB", "Explode at snap from 7-yd cone, break down at 2 yards so QB can't spin out."},
        {"Special Teams & Flag", "Gunner Release & Coffin-Corner Down", "8 min", "Goal-line + pylons", "Split double-team, locate bounce inside 5-yd line, toss back toward field cleanly."},
        {"Special Teams & Flag", "Kickoff Coverage 5-Yard Lane Integrity", "10 min", "5 lane cones", "Stay in assigned lane, avoid same-color jersey, stagger fold at 15-yd break."}
    };

    public static void showPositionDrillLibrarySheet(
            final Activity activity, final UiTheme theme) {
        LinearLayout body = new LinearLayout(activity);
        body.setOrientation(LinearLayout.VERTICAL);
        final Dialog dlg =
                createSheetDialog(
                        activity,
                        "3. COACHING, PLAYBOOK & SUBSTITUTIONS",
                        "28-Drill Position Coaching Library",
                        body);

        final String[] units = {
            "ALL (28)",
            "QB",
            "RB & WR",
            "O-Line",
            "D-Line",
            "Linebackers",
            "Defensive Backs",
            "Special Teams & Flag"
        };
        final String[] activeUnit = {"ALL (28)"};

        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();

                        HorizontalScrollView hsv = new HorizontalScrollView(activity);
                        hsv.setHorizontalScrollBarEnabled(false);
                        LinearLayout chipRow = new LinearLayout(activity);
                        chipRow.setOrientation(LinearLayout.HORIZONTAL);
                        for (int i = 0; i < units.length; i++) {
                            final String u = units[i];
                            boolean sel = u.equals(activeUnit[0]);
                            TextView chip =
                                    makePillBtn(
                                            activity,
                                            u,
                                            sel ? GOLD : 0xFF162232,
                                            sel ? GOLD_DARK_FG : Color.WHITE,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    activeUnit[0] = u;
                                                    rebuild[0].run();
                                                }
                                            });
                            chipRow.addView(chip);
                            if (i < units.length - 1) chipRow.addView(spaceH(activity, 6));
                        }
                        hsv.addView(chipRow);
                        body.addView(hsv);
                        body.addView(spaceV(activity, 10));

                        for (int i = 0; i < DRILL_CATALOG.length; i++) {
                            final String[] d = DRILL_CATALOG[i];
                            if (!"ALL (28)".equals(activeUnit[0])
                                    && !activeUnit[0].equals(d[0])) {
                                continue;
                            }
                            LinearLayout card = makeCard(activity, 0xFF101926, 0x33FFFFFF);
                            card.addView(
                                    makeLabel(
                                            activity,
                                            d[0].toUpperCase(Locale.US)
                                                    + "  •  "
                                                    + d[2]
                                                    + "  •  "
                                                    + d[3],
                                            10.5f,
                                            GOLD,
                                            true));
                            card.addView(spaceV(activity, 3));
                            card.addView(makeLabel(activity, d[1], 14.0f, Color.WHITE, true));
                            card.addView(spaceV(activity, 4));
                            card.addView(makeLabel(activity, "Coaching Cue: " + d[4], 12.0f, 0xFFD0DCEB, false));
                            card.setOnClickListener(
                                    new View.OnClickListener() {
                                        @Override
                                        public void onClick(View v) {
                                            ClipboardManager cm =
                                                    (ClipboardManager)
                                                            activity.getSystemService(
                                                                    Context.CLIPBOARD_SERVICE);
                                            String txt =
                                                    "["
                                                            + d[0]
                                                            + " — "
                                                            + d[2]
                                                            + "] "
                                                            + d[1]
                                                            + " ("
                                                            + d[3]
                                                            + "): "
                                                            + d[4];
                                            if (cm != null) {
                                                cm.setPrimaryClip(
                                                        ClipData.newPlainText("Drill Script", txt));
                                            }
                                            Toast.makeText(
                                                            activity,
                                                            "Copied drill to clipboard: " + d[1],
                                                            Toast.LENGTH_SHORT)
                                                    .show();
                                        }
                                    });
                            body.addView(card);
                            body.addView(spaceV(activity, 8));
                        }
                    }
                };

        rebuild[0].run();
        dlg.show();
    }

    // =========================================================================
    // 5. OFFSEASON WEIGHT-ROOM & SPEED PR TRACKER (STARTS AT 0 + .CSV)
    // =========================================================================
    public static void showWeightRoomAndSpeedPrSheet(
            final Activity activity,
            final UiTheme theme,
            final List<GameState.RosterPlayer> players) {
        final SharedPreferences sp =
                activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        LinearLayout body = new LinearLayout(activity);
        body.setOrientation(LinearLayout.VERTICAL);
        final Dialog dlg =
                createSheetDialog(
                        activity,
                        "4. POSITION UNITS, STATS, FILM & COMBINE",
                        "Weight-Room & Speed PR Tracker",
                        body);

        final String[] events = {
            "Bench Press (lbs)",
            "Back Squat (lbs)",
            "Power Clean (lbs)",
            "40-Yd Dash (sec)",
            "5-10-5 Shuttle (sec)",
            "Vertical Jump (in)"
        };
        final int[] eventIdx = {0};

        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();

                        JSONArray arr;
                        try {
                            arr = new JSONArray(sp.getString(KEY_WEIGHT_PRS_JSON, "[]"));
                        } catch (Exception e) {
                            arr = new JSONArray();
                        }
                        final JSONArray finalArr = arr;

                        LinearLayout form = makeCard(activity, 0xFF101926, 0x38FCC934);
                        form.addView(
                                makeLabel(
                                        activity,
                                        "LOG VERIFIED LIFT OR SPEED PR ("
                                                + finalArr.length()
                                                + " SAVED)",
                                        10.5f,
                                        GOLD,
                                        true));
                        form.addView(spaceV(activity, 6));

                        String rosterHint =
                                (players != null && !players.isEmpty())
                                        ? ("e.g. " + players.get(0).displayTag())
                                        : "Athlete Name & #";
                        final EditText etAthlete =
                                makeInput(
                                        activity,
                                        "Athlete (" + rosterHint + ")",
                                        "",
                                        InputType.TYPE_CLASS_TEXT);
                        form.addView(etAthlete);
                        form.addView(spaceV(activity, 6));

                        HorizontalScrollView hsv = new HorizontalScrollView(activity);
                        hsv.setHorizontalScrollBarEnabled(false);
                        LinearLayout evRow = new LinearLayout(activity);
                        evRow.setOrientation(LinearLayout.HORIZONTAL);
                        for (int i = 0; i < events.length; i++) {
                            final int idx = i;
                            boolean sel = idx == eventIdx[0];
                            evRow.addView(
                                    makePillBtn(
                                            activity,
                                            events[i],
                                            sel ? SKY : 0xFF172332,
                                            sel ? GOLD_DARK_FG : Color.WHITE,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    eventIdx[0] = idx;
                                                    rebuild[0].run();
                                                }
                                            }));
                            if (i < events.length - 1) evRow.addView(spaceH(activity, 6));
                        }
                        hsv.addView(evRow);
                        form.addView(hsv);
                        form.addView(spaceV(activity, 6));

                        final EditText etMark =
                                makeInput(
                                        activity,
                                        "Verified Mark (" + events[eventIdx[0]] + ")",
                                        "",
                                        InputType.TYPE_CLASS_NUMBER
                                                | InputType.TYPE_NUMBER_FLAG_DECIMAL);
                        form.addView(etMark);
                        form.addView(spaceV(activity, 8));

                        form.addView(
                                makePillBtn(
                                        activity,
                                        "+ Save Verified PR",
                                        GOLD,
                                        GOLD_DARK_FG,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                String ath = etAthlete.getText().toString().trim();
                                                String mk = etMark.getText().toString().trim();
                                                if (ath.isEmpty() || mk.isEmpty()) {
                                                    Toast.makeText(
                                                                    activity,
                                                                    "Enter athlete & verified mark",
                                                                    Toast.LENGTH_SHORT)
                                                            .show();
                                                    return;
                                                }
                                                try {
                                                    JSONObject o = new JSONObject();
                                                    o.put("athlete", ath);
                                                    o.put("event", events[eventIdx[0]]);
                                                    o.put("mark", mk);
                                                    o.put("date", todayIso());
                                                    finalArr.put(o);
                                                    sp.edit()
                                                            .putString(
                                                                    KEY_WEIGHT_PRS_JSON,
                                                                    finalArr.toString())
                                                            .apply();
                                                    rebuild[0].run();
                                                } catch (Exception ignored) {
                                                }
                                            }
                                        }));
                        body.addView(form);
                        body.addView(spaceV(activity, 10));

                        LinearLayout listCard = makeCard(activity, 0xFF0E1722, 0x33FFFFFF);
                        if (finalArr.length() == 0) {
                            listCard.addView(
                                    makeLabel(
                                            activity,
                                            "0 PRs logged yet — starts clean with zero artificial numbers.",
                                            12.0f,
                                            0xFF9FB2C8,
                                            false));
                        } else {
                            for (int i = finalArr.length() - 1; i >= 0; i--) {
                                JSONObject o = finalArr.optJSONObject(i);
                                if (o == null) continue;
                                listCard.addView(
                                        makeLabel(
                                                activity,
                                                o.optString("athlete")
                                                        + "  •  "
                                                        + o.optString("event")
                                                        + ": "
                                                        + o.optString("mark")
                                                        + " ("
                                                        + o.optString("date")
                                                        + ")",
                                                12.5f,
                                                Color.WHITE,
                                                true));
                                if (i > 0) listCard.addView(spaceV(activity, 6));
                            }
                            listCard.addView(spaceV(activity, 10));
                            LinearLayout actRow = new LinearLayout(activity);
                            actRow.setOrientation(LinearLayout.HORIZONTAL);
                            actRow.addView(
                                    makePillBtn(
                                            activity,
                                            "Export PR Board .CSV",
                                            0xFF172838,
                                            SKY,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    StringBuilder sb = new StringBuilder();
                                                    sb.append("Athlete,Event,Mark,Date\n");
                                                    for (int i = 0; i < finalArr.length(); i++) {
                                                        JSONObject o = finalArr.optJSONObject(i);
                                                        if (o == null) continue;
                                                        sb.append(
                                                                        csvEscape(
                                                                                o.optString(
                                                                                        "athlete")))
                                                                .append(",")
                                                                .append(
                                                                        csvEscape(
                                                                                o.optString(
                                                                                        "event")))
                                                                .append(",")
                                                                .append(
                                                                        csvEscape(
                                                                                o.optString(
                                                                                        "mark")))
                                                                .append(",")
                                                                .append(
                                                                        csvEscape(
                                                                                o.optString(
                                                                                        "date")))
                                                                .append("\n");
                                                    }
                                                    shareOrCopyCsv(
                                                            activity,
                                                            "Offseason PR Board",
                                                            sb.toString());
                                                }
                                            }),
                                    new LinearLayout.LayoutParams(
                                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.3f));
                            actRow.addView(spaceH(activity, 8));
                            actRow.addView(
                                    makePillBtn(
                                            activity,
                                            "Clear PRs",
                                            0xFF2E151C,
                                            CRIMSON,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    sp.edit()
                                                            .putString(KEY_WEIGHT_PRS_JSON, "[]")
                                                            .apply();
                                                    rebuild[0].run();
                                                }
                                            }),
                                    new LinearLayout.LayoutParams(
                                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.8f));
                            listCard.addView(actRow);
                        }
                        body.addView(listCard);
                    }
                };

        rebuild[0].run();
        dlg.show();
    }

    // =========================================================================
    // 6. 20-POINT OBJECTIVE SPRING TRYOUT & CAMP EVALUATION SCORECARD
    // =========================================================================
    public static void showTryoutEvaluationScorecardSheet(
            final Activity activity, final UiTheme theme) {
        final SharedPreferences sp =
                activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        LinearLayout body = new LinearLayout(activity);
        body.setOrientation(LinearLayout.VERTICAL);
        final Dialog dlg =
                createSheetDialog(
                        activity,
                        "5. TEAM OPERATIONS, PARENTS & EQUIPMENT",
                        "20-Pt Spring Tryout & Draft Scorecard",
                        body);

        final int[] scores = {3, 3, 3, 3}; // Speed, Ball Skills, Footwork, Coachability (1..5)
        final String[] cats = {"Speed", "Ball Skills", "Footwork", "Coachability"};

        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();

                        JSONArray arr;
                        try {
                            arr = new JSONArray(sp.getString(KEY_TRYOUT_EVALS_JSON, "[]"));
                        } catch (Exception e) {
                            arr = new JSONArray();
                        }
                        final JSONArray finalArr = arr;

                        LinearLayout form = makeCard(activity, 0xFF101926, 0x38FCC934);
                        int liveTotal = scores[0] + scores[1] + scores[2] + scores[3];
                        form.addView(
                                makeLabel(
                                        activity,
                                        "OBJECTIVE CAMP EVALUATION (" + liveTotal + "/20 PTS)",
                                        10.5f,
                                        GOLD,
                                        true));
                        form.addView(spaceV(activity, 6));

                        final EditText etName =
                                makeInput(
                                        activity,
                                        "Tryout Pin # & Athlete Name (e.g. #42 Sam)",
                                        "",
                                        InputType.TYPE_CLASS_TEXT);
                        final EditText etPos =
                                makeInput(
                                        activity,
                                        "Position Group (e.g. WR / DB / OL)",
                                        "",
                                        InputType.TYPE_CLASS_TEXT);
                        form.addView(etName);
                        form.addView(spaceV(activity, 6));
                        form.addView(etPos);
                        form.addView(spaceV(activity, 8));

                        for (int c = 0; c < cats.length; c++) {
                            final int cIdx = c;
                            LinearLayout r = new LinearLayout(activity);
                            r.setOrientation(LinearLayout.HORIZONTAL);
                            r.setGravity(Gravity.CENTER_VERTICAL);
                            r.addView(
                                    makeLabel(
                                            activity,
                                            cats[c] + ": " + scores[c] + "/5",
                                            12.0f,
                                            Color.WHITE,
                                            true),
                                    new LinearLayout.LayoutParams(
                                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.1f));
                            for (int val = 1; val <= 5; val++) {
                                final int vPick = val;
                                TextView b =
                                        makePillBtn(
                                                activity,
                                                String.valueOf(val),
                                                scores[c] == val ? EMERALD : 0xFF182434,
                                                scores[c] == val ? GOLD_DARK_FG : Color.WHITE,
                                                new View.OnClickListener() {
                                                    @Override
                                                    public void onClick(View v) {
                                                        scores[cIdx] = vPick;
                                                        rebuild[0].run();
                                                    }
                                                });
                                b.setPadding(
                                        dp(activity, 8),
                                        dp(activity, 5),
                                        dp(activity, 8),
                                        dp(activity, 5));
                                r.addView(b);
                                if (val < 5) r.addView(spaceH(activity, 4));
                            }
                            form.addView(r);
                            form.addView(spaceV(activity, 5));
                        }

                        form.addView(spaceV(activity, 4));
                        form.addView(
                                makePillBtn(
                                        activity,
                                        "+ Save Evaluation (" + liveTotal + "/20)",
                                        GOLD,
                                        GOLD_DARK_FG,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                String nm = etName.getText().toString().trim();
                                                if (nm.isEmpty()) {
                                                    Toast.makeText(
                                                                    activity,
                                                                    "Enter tryout pin # or athlete name",
                                                                    Toast.LENGTH_SHORT)
                                                            .show();
                                                    return;
                                                }
                                                String pos = etPos.getText().toString().trim();
                                                if (pos.isEmpty()) pos = "ATH";
                                                int tot =
                                                        scores[0]
                                                                + scores[1]
                                                                + scores[2]
                                                                + scores[3];
                                                try {
                                                    JSONObject o = new JSONObject();
                                                    o.put("name", nm);
                                                    o.put("pos", pos);
                                                    o.put("speed", scores[0]);
                                                    o.put("ball", scores[1]);
                                                    o.put("footwork", scores[2]);
                                                    o.put("coach", scores[3]);
                                                    o.put("total", tot);
                                                    finalArr.put(o);
                                                    sp.edit()
                                                            .putString(
                                                                    KEY_TRYOUT_EVALS_JSON,
                                                                    finalArr.toString())
                                                            .apply();
                                                    rebuild[0].run();
                                                } catch (Exception ignored) {
                                                }
                                            }
                                        }));
                        body.addView(form);
                        body.addView(spaceV(activity, 10));

                        // Ranked Draft Board (Starts cleanly at 0)
                        LinearLayout board = makeCard(activity, 0xFF0E1722, 0x33FFFFFF);
                        board.addView(
                                makeLabel(
                                        activity,
                                        "RANKED DRAFT BOARD (" + finalArr.length() + " EVALUATED)",
                                        10.5f,
                                        SKY,
                                        true));
                        board.addView(spaceV(activity, 6));

                        if (finalArr.length() == 0) {
                            board.addView(
                                    makeLabel(
                                            activity,
                                            "0 tryout evaluations logged yet — score athletes above to rank automatically.",
                                            12.0f,
                                            0xFF9FB2C8,
                                            false));
                        } else {
                            List<JSONObject> sorted = new ArrayList<>();
                            for (int i = 0; i < finalArr.length(); i++) {
                                JSONObject o = finalArr.optJSONObject(i);
                                if (o != null) sorted.add(o);
                            }
                            Collections.sort(
                                    sorted,
                                    new Comparator<JSONObject>() {
                                        @Override
                                        public int compare(JSONObject a, JSONObject b) {
                                            return Integer.compare(
                                                    b.optInt("total", 0), a.optInt("total", 0));
                                        }
                                    });
                            for (int i = 0; i < sorted.size(); i++) {
                                JSONObject o = sorted.get(i);
                                board.addView(
                                        makeLabel(
                                                activity,
                                                "#"
                                                        + (i + 1)
                                                        + "  "
                                                        + o.optString("name")
                                                        + " ("
                                                        + o.optString("pos")
                                                        + ")  —  "
                                                        + o.optInt("total")
                                                        + "/20  [Spd "
                                                        + o.optInt("speed")
                                                        + " • Ball "
                                                        + o.optInt("ball")
                                                        + " • Ft "
                                                        + o.optInt("footwork")
                                                        + " • Cch "
                                                        + o.optInt("coach")
                                                        + "]",
                                                12.2f,
                                                i == 0 ? GOLD : Color.WHITE,
                                                true));
                                if (i < sorted.size() - 1) board.addView(spaceV(activity, 6));
                            }
                            board.addView(spaceV(activity, 10));
                            final List<JSONObject> exportList = sorted;
                            LinearLayout actRow = new LinearLayout(activity);
                            actRow.setOrientation(LinearLayout.HORIZONTAL);
                            actRow.addView(
                                    makePillBtn(
                                            activity,
                                            "Export Draft Board .CSV",
                                            0xFF172838,
                                            SKY,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    StringBuilder sb = new StringBuilder();
                                                    sb.append(
                                                            "Rank,Athlete,Pos,Speed,BallSkills,Footwork,Coachability,Total20\n");
                                                    for (int i = 0; i < exportList.size(); i++) {
                                                        JSONObject o = exportList.get(i);
                                                        sb.append(i + 1)
                                                                .append(",")
                                                                .append(
                                                                        csvEscape(
                                                                                o.optString(
                                                                                        "name")))
                                                                .append(",")
                                                                .append(
                                                                        csvEscape(
                                                                                o.optString("pos")))
                                                                .append(",")
                                                                .append(o.optInt("speed"))
                                                                .append(",")
                                                                .append(o.optInt("ball"))
                                                                .append(",")
                                                                .append(o.optInt("footwork"))
                                                                .append(",")
                                                                .append(o.optInt("coach"))
                                                                .append(",")
                                                                .append(o.optInt("total"))
                                                                .append("\n");
                                                    }
                                                    shareOrCopyCsv(
                                                            activity,
                                                            "Spring Tryout Draft Board",
                                                            sb.toString());
                                                }
                                            }),
                                    new LinearLayout.LayoutParams(
                                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.3f));
                            actRow.addView(spaceH(activity, 8));
                            actRow.addView(
                                    makePillBtn(
                                            activity,
                                            "Clear Board",
                                            0xFF2E151C,
                                            CRIMSON,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    sp.edit()
                                                            .putString(KEY_TRYOUT_EVALS_JSON, "[]")
                                                            .apply();
                                                    rebuild[0].run();
                                                }
                                            }),
                                    new LinearLayout.LayoutParams(
                                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.8f));
                            board.addView(actRow);
                        }
                        body.addView(board);
                    }
                };

        rebuild[0].run();
        dlg.show();
    }

    // =========================================================================
    // 7. ★ MY TOP-8 PINNED SIDELINE TOOLS BAR & CUSTOMIZER
    // =========================================================================
    public static List<String> getPinnedTop8Titles(Context ctx) {
        SharedPreferences sp = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String raw = sp.getString(KEY_PINNED_TOP8_JSON, null);
        List<String> out = new ArrayList<>();
        if (raw == null) {
            for (String s : DEFAULT_TOP8_TITLES) out.add(s);
            return out;
        }
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length() && out.size() < 8; i++) {
                String t = arr.optString(i, "").trim();
                if (!t.isEmpty() && !out.contains(t)) {
                    out.add(t);
                }
            }
        } catch (Exception ignored) {
            for (String s : DEFAULT_TOP8_TITLES) out.add(s);
        }
        return out;
    }

    private static void savePinnedTop8Titles(Context ctx, List<String> titles) {
        JSONArray arr = new JSONArray();
        for (int i = 0; i < titles.size() && i < 8; i++) {
            arr.put(titles.get(i));
        }
        ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_PINNED_TOP8_JSON, arr.toString())
                .apply();
    }

    public static void showTop8FavoritesManagerSheet(
            final Activity activity,
            final UiTheme theme,
            final List<String> allTileTitles,
            final Runnable onChanged) {
        LinearLayout body = new LinearLayout(activity);
        body.setOrientation(LinearLayout.VERTICAL);
        final Dialog dlg =
                createSheetDialog(
                        activity,
                        "SIDELINE STUDIO QUICK-LAUNCH",
                        "★ Pin My Top-8 Sideline Tools",
                        body);

        final EditText etFilter =
                makeInput(
                        activity,
                        "Filter tools to pin (e.g. 7v7, Playbook, MPR, Down-Box)...",
                        "",
                        InputType.TYPE_CLASS_TEXT);

        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        final List<String> pinned = getPinnedTop8Titles(activity);

                        LinearLayout topCard = makeCard(activity, 0xFF121C2A, 0x44FCC934);
                        topCard.addView(
                                makeLabel(
                                        activity,
                                        "PINNED AT TOP OF SIDELINE STUDIO ("
                                                + pinned.size()
                                                + "/8)",
                                        10.5f,
                                        GOLD,
                                        true));
                        topCard.addView(spaceV(activity, 4));
                        topCard.addView(
                                makeLabel(
                                        activity,
                                        pinned.isEmpty()
                                                ? "No tools pinned — tap any tool below to pin up to 8 favorites."
                                                : android.text.TextUtils.join("  •  ", pinned),
                                        12.0f,
                                        Color.WHITE,
                                        false));
                        topCard.addView(spaceV(activity, 8));

                        LinearLayout actRow = new LinearLayout(activity);
                        actRow.setOrientation(LinearLayout.HORIZONTAL);
                        actRow.addView(
                                makePillBtn(
                                        activity,
                                        "Reset Default 6",
                                        0xFF182536,
                                        SKY,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                List<String> defs = new ArrayList<>();
                                                for (String s : DEFAULT_TOP8_TITLES) defs.add(s);
                                                savePinnedTop8Titles(activity, defs);
                                                if (onChanged != null) onChanged.run();
                                                rebuild[0].run();
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        actRow.addView(spaceH(activity, 8));
                        actRow.addView(
                                makePillBtn(
                                        activity,
                                        "Unpin All",
                                        0xFF2E151C,
                                        CRIMSON,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                savePinnedTop8Titles(
                                                        activity, new ArrayList<String>());
                                                if (onChanged != null) onChanged.run();
                                                rebuild[0].run();
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.8f));
                        topCard.addView(actRow);
                        body.addView(topCard);
                        body.addView(spaceV(activity, 8));

                        if (etFilter.getParent() != null) {
                            ((ViewGroup) etFilter.getParent()).removeView(etFilter);
                        }
                        body.addView(etFilter);
                        body.addView(spaceV(activity, 8));

                        TextView btnFilter =
                                makePillBtn(
                                        activity,
                                        "Apply Search Filter",
                                        0xFF192738,
                                        Color.WHITE,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                rebuild[0].run();
                                            }
                                        });
                        body.addView(btnFilter);
                        body.addView(spaceV(activity, 8));

                        String q =
                                etFilter.getText() == null
                                        ? ""
                                        : etFilter.getText().toString().trim().toLowerCase(Locale.US);

                        for (int i = 0; i < allTileTitles.size(); i++) {
                            final String title = allTileTitles.get(i);
                            if ("★ Pin Top-8 Tools".equals(title)) continue;
                            if (!q.isEmpty() && !title.toLowerCase(Locale.US).contains(q)) continue;

                            final boolean isPinned = pinned.contains(title);
                            TextView rowBtn =
                                    makePillBtn(
                                            activity,
                                            (isPinned ? "★ PINNED — " : "☆ Pin — ") + title,
                                            isPinned ? 0xFF28210E : 0xFF111B27,
                                            isPinned ? GOLD : Color.WHITE,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    List<String> cur =
                                                            getPinnedTop8Titles(activity);
                                                    if (cur.contains(title)) {
                                                        cur.remove(title);
                                                    } else {
                                                        if (cur.size() >= 8) {
                                                            Toast.makeText(
                                                                            activity,
                                                                            "Max 8 pinned tools — unpin one first",
                                                                            Toast.LENGTH_SHORT)
                                                                    .show();
                                                            return;
                                                        }
                                                        cur.add(title);
                                                    }
                                                    savePinnedTop8Titles(activity, cur);
                                                    if (onChanged != null) onChanged.run();
                                                    rebuild[0].run();
                                                }
                                            });
                            body.addView(rowBtn);
                            body.addView(spaceV(activity, 5));
                        }
                    }
                };

        rebuild[0].run();
        dlg.show();
    }
}
