package com.sidelinefamily.football;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;
import java.util.List;
import java.util.Locale;

/**
 * Sideline Family — Wave 1 of 10 (v9.1.0):
 * Fast-Break Touch UX & Live Scoreboard Ergonomics Suite for Android 18 Google Pixel.
 *
 * 1. Swipe-the-Field Ball Spotter (60fps continuous drag on GridironFieldView + Precision Sheet)
 * 2. One-Thumb Quick-Correction Bar (inline -1 Yd, +1 Yd, Flip Poss, ±15s Clock, ±1 Score drawer)
 * 3. Custom Team Play-Action Shortcuts (4-button strip for Tackle / Youth Flag / 7v7 + Customizer)
 * 4. Drive-Start & Turnover Auto-Spotter (Touchback, Net Punt, Missed FG, Downs, Return SeekBar)
 * 5. Quarter-Break & Halftime Transition Checklist (0:00 banner + 2H deferral, timeouts & MPR audit)
 */
public final class Wave28FastBreakErgonomicsSuite {

    private static final String PREFS_NAME = "sideline_v91_wave28_fastbreak_v1";
    private static final String KEY_QUICK_FIX_OPEN = "quick_fix_open";
    private static final String KEY_DRAG_MODE = "field_drag_mode"; // "spot" | "play"
    private static final String KEY_PROFILE_MODE = "shortcut_profile_mode"; // "auto" | "tackle" | "flag" | "seven" | "custom"
    private static final String KEY_SLOT_PREFIX = "custom_slot_";
    private static final String KEY_LAST_HASH = "last_hash_mark";

    private static final int GOLD = 0xFFFCC934;
    private static final int GOLD_DARK_FG = 0xFF10161E;
    private static final int EMERALD = 0xFF50E39A;
    private static final int CRIMSON = 0xFFFF5C6C;
    private static final int SKY = 0xFF38BDF8;
    private static final int DEEP_SURFACE = 0xFF070B10;

    private static final String[][] SHORTCUT_CATALOG = {
        {"first_down", "1st Down", "1ST", "Award 1st down & reset chains"},
        {"sack_5", "Sack (-5)", "SACK", "Loss of 5 yds & advance down"},
        {"inc_pass", "Incomplete", "INC", "0 yds & advance next down"},
        {"turnover_here", "Downs / Flip", "FLIP", "Flip possession at current spot"},
        {"timeout_poss", "Timeout", "T.O.", "Charge timeout to ball-carrier team"},
        {"flag_pull", "Flag Pull (+3)", "PULL", "Gain of 3 yds & flag pull"},
        {"flag_7s_sack", "7s Pass Loss", "7.0s", "Flag 7s coverage sack / loss of down"},
        {"seven_stop_2", "+2 Def Stop", "+2", "Credit defense +2 pts (7v7 stop)"},
        {"seven_int_3", "+3 Def INT", "+3", "Credit defense +3 pts (7v7 INT)"},
        {"seven_sack_2", "+2 4s Sack", "+2", "Credit defense +2 pts (4.0s sack)"},
        {"drive_spotter", "Punt / Drive", "SPOT", "Open Drive-Start & Turnover Auto-Spotter"},
        {"qtr_check", "Qtr / Half", "QTR", "Open Quarter-Break & Halftime Checklist"}
    };

    private static final String[] PRESET_TACKLE = {
        "first_down", "sack_5", "drive_spotter", "timeout_poss"
    };
    private static final String[] PRESET_FLAG = {
        "flag_pull", "first_down", "flag_7s_sack", "turnover_here"
    };
    private static final String[] PRESET_SEVEN = {
        "seven_stop_2", "seven_int_3", "seven_sack_2", "first_down"
    };

    public interface FastBreakDeckCallbacks {
        void onRerenderTab();
        void onTriggerShortcut(String shortcutId);
        void onQuickFixAction(String actionId);
        void onOpenDriveSpotter();
        void onOpenTransitionChecklist();
        void onOpenShortcutsCustomizer();
    }

    public interface BallSpotApplyCallback {
        void onApplyBallSpot(int yardLine, boolean resetFirstDown, String hashMark);
    }

    public interface DriveTurnoverApplyCallback {
        void onApplyDriveTurnover(String nextPossessionSide, int newBallOn, String playLabel);
    }

    public interface PeriodTransitionApplyCallback {
        void onApplyPeriodTransition(
                int nextPeriod,
                boolean isHalftime,
                String secondHalfReceiver,
                int resetTimeoutsTo);
    }

    private Wave28FastBreakErgonomicsSuite() {}

    private static int dp(Context ctx, float val) {
        return Math.round(
                TypedValue.applyDimension(
                        TypedValue.COMPLEX_UNIT_DIP, val, ctx.getResources().getDisplayMetrics()));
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
        tv.setPadding(dp(ctx, 11), dp(ctx, 7), dp(ctx, 11), dp(ctx, 7));
        tv.setBackground(roundedBg(bg, 0x33FFFFFF, dp(ctx, 1), dp(ctx, 16)));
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
        tv.setTypeface(
                Typeface.create(
                        bold ? "sans-serif-medium" : "sans-serif",
                        bold ? Typeface.BOLD : Typeface.NORMAL));
        return tv;
    }

    private static LinearLayout makeCard(Context ctx, int bg, int stroke) {
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(ctx, 13), dp(ctx, 11), dp(ctx, 13), dp(ctx, 11));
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
        outer.setBackground(
                roundedBg(DEEP_SURFACE, 0x38FCC934, dp(activity, 1), dp(activity, 22)));
        outer.setPadding(dp(activity, 16), dp(activity, 14), dp(activity, 16), dp(activity, 16));

        LinearLayout hdr = new LinearLayout(activity);
        hdr.setOrientation(LinearLayout.HORIZONTAL);
        hdr.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout titleCol = new LinearLayout(activity);
        titleCol.setOrientation(LinearLayout.VERTICAL);
        TextView tvKicker = makeLabel(activity, kicker, 10.5f, GOLD, true);
        tvKicker.setLetterSpacing(0.08f);
        titleCol.addView(tvKicker);
        titleCol.addView(makeLabel(activity, title, 17.0f, Color.WHITE, true));
        hdr.addView(
                titleCol,
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        hdr.addView(
                makePillBtn(
                        activity,
                        "Done",
                        0xFF1A2535,
                        Color.WHITE,
                        12.0f,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                dlg.dismiss();
                            }
                        }));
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
                    (int) (activity.getResources().getDisplayMetrics().widthPixels * 0.95f);
            dlg.getWindow().setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
        return dlg;
    }

    public static String formatFootballYardSpot(GameState game) {
        return formatFootballYardSpotFor(game.fieldLength, game.ballOn, game.possession);
    }

    public static String formatFootballYardSpotFor(int fieldLength, int ballOn, String possession) {
        int fl = Math.max(40, fieldLength);
        int mid = fl / 2;
        int ball = Math.min(fl - 1, Math.max(1, ballOn));
        if (ball == mid) return mid + " MIDFIELD";
        boolean awayHasBall = !"home".equals(possession);
        if (awayHasBall) {
            return ball < mid ? ("OWN " + ball) : ("OPP " + (fl - ball));
        }
        return ball > mid ? ("OWN " + (fl - ball)) : ("OPP " + ball);
    }

    public static boolean isPlayGainDragMode(Context ctx) {
        SharedPreferences sp = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return "play".equals(sp.getString(KEY_DRAG_MODE, "spot"));
    }

    public static boolean toggleFieldDragMode(Context ctx) {
        SharedPreferences sp = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        boolean nextPlay = !isPlayGainDragMode(ctx);
        sp.edit().putString(KEY_DRAG_MODE, nextPlay ? "play" : "spot").apply();
        return nextPlay;
    }

    private static String[] resolveActiveShortcutIds(Context ctx, GameState game) {
        SharedPreferences sp = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String mode = sp.getString(KEY_PROFILE_MODE, "auto");
        if ("custom".equals(mode)) {
            String[] out = new String[4];
            for (int i = 0; i < 4; i++) {
                out[i] = sp.getString(KEY_SLOT_PREFIX + i, PRESET_TACKLE[i]);
            }
            return out;
        }
        if ("tackle".equals(mode)) return PRESET_TACKLE;
        if ("flag".equals(mode)) return PRESET_FLAG;
        if ("seven".equals(mode)) return PRESET_SEVEN;

        String lid = game.levelId == null ? "" : game.levelId.toLowerCase(Locale.US);
        if (lid.contains("7v7")) return PRESET_SEVEN;
        if (lid.contains("flag") || game.fieldLength <= 50) return PRESET_FLAG;
        return PRESET_TACKLE;
    }

    private static String[] lookupShortcutSpec(String id) {
        for (String[] row : SHORTCUT_CATALOG) {
            if (row[0].equals(id)) return row;
        }
        return SHORTCUT_CATALOG[0];
    }

    // =========================================================================
    // INLINE FAST-BREAK SHORTCUTS + QUICK-CORRECTION BAR + 0:00 TRANSITION CARD
    // =========================================================================
    public static View buildFastBreakScoreboardDeckView(
            final Activity activity,
            final UiTheme theme,
            final GameState game,
            final FootballRulesEngine.LevelSpec lvl,
            final SoundHapticsEngine soundEngine,
            final FastBreakDeckCallbacks cb) {
        final SharedPreferences sp =
                activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        final boolean quickOpen = sp.getBoolean(KEY_QUICK_FIX_OPEN, false);
        String[] activeIds = resolveActiveShortcutIds(activity, game);

        LinearLayout wrap = new LinearLayout(activity);
        wrap.setOrientation(LinearLayout.VERTICAL);

        // Automatic 0:00 End-of-Period / Halftime Transition Banner
        if (game.clockSeconds == 0 && !"final".equals(game.status)) {
            int totalP = Math.max(2, game.totalPeriods);
            boolean isHalf = game.period == (totalP / 2);
            LinearLayout zeroCard = makeCard(activity, 0xFF1F1B0E, GOLD);
            LinearLayout zRow = new LinearLayout(activity);
            zRow.setOrientation(LinearLayout.HORIZONTAL);
            zRow.setGravity(Gravity.CENTER_VERTICAL);

            LinearLayout zCopy = new LinearLayout(activity);
            zCopy.setOrientation(LinearLayout.VERTICAL);
            zCopy.addView(
                    makeLabel(
                            activity,
                            isHalf ? "⏱ 0:00 HALFTIME TRANSITION" : "⏱ 0:00 END OF PERIOD",
                            11.0f,
                            GOLD,
                            true));
            zCopy.addView(
                    makeLabel(
                            activity,
                            isHalf
                                    ? "Verify 2H deferred kickoff, timeout reset & MPR snaps"
                                    : "Swap field direction & advance period clock",
                            11.5f,
                            Color.WHITE,
                            false));
            zRow.addView(
                    zCopy,
                    new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            zRow.addView(spaceH(activity, 8));
            zRow.addView(
                    makePillBtn(
                            activity,
                            "Checklist ›",
                            GOLD,
                            GOLD_DARK_FG,
                            11.5f,
                            new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    if (soundEngine != null) soundEngine.triggerTick();
                                    cb.onOpenTransitionChecklist();
                                }
                            }));
            zeroCard.addView(zRow);
            wrap.addView(zeroCard);
            wrap.addView(spaceV(activity, 8));
        }

        LinearLayout deck = makeCard(activity, 0xFF0C1420, 0x26FFFFFF);
        deck.setPadding(dp(activity, 10), dp(activity, 9), dp(activity, 10), dp(activity, 9));

        HorizontalScrollView hsv = new HorizontalScrollView(activity);
        hsv.setHorizontalScrollBarEnabled(false);
        LinearLayout strip = new LinearLayout(activity);
        strip.setOrientation(LinearLayout.HORIZONTAL);
        strip.setGravity(Gravity.CENTER_VERTICAL);

        for (int i = 0; i < activeIds.length; i++) {
            final String[] spec = lookupShortcutSpec(activeIds[i]);
            TextView pill =
                    makePillBtn(
                            activity,
                            spec[2] + " • " + spec[1],
                            0xFF142030,
                            Color.WHITE,
                            11.5f,
                            new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    cb.onTriggerShortcut(spec[0]);
                                }
                            });
            strip.addView(pill);
            strip.addView(spaceH(activity, 6));
        }

        strip.addView(
                makePillBtn(
                        activity,
                        quickOpen ? "Quick Fix ▴" : "Quick Fix ▾",
                        quickOpen ? GOLD : 0xFF221D10,
                        quickOpen ? GOLD_DARK_FG : GOLD,
                        11.5f,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                sp.edit().putBoolean(KEY_QUICK_FIX_OPEN, !quickOpen).apply();
                                if (soundEngine != null) soundEngine.triggerTick();
                                cb.onRerenderTab();
                            }
                        }));
        strip.addView(spaceH(activity, 6));
        strip.addView(
                makePillBtn(
                        activity,
                        "⚙",
                        0xFF182434,
                        0xFFCBD5E1,
                        12.0f,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                if (soundEngine != null) soundEngine.triggerTick();
                                cb.onOpenShortcutsCustomizer();
                            }
                        }));
        hsv.addView(strip);
        deck.addView(hsv);

        if (quickOpen) {
            deck.addView(spaceV(activity, 8));
            HorizontalScrollView qfScroll = new HorizontalScrollView(activity);
            qfScroll.setHorizontalScrollBarEnabled(false);
            LinearLayout qfRow = new LinearLayout(activity);
            qfRow.setOrientation(LinearLayout.HORIZONTAL);

            final String[][] qfActions = {
                {"yd_minus1", "-1 Yd"},
                {"yd_plus1", "+1 Yd"},
                {"flip_poss", "Flip Poss ⇄"},
                {"clk_minus15", "-15s"},
                {"clk_plus15", "+15s"},
                {"away_minus1", game.awayName + " -1"},
                {"away_plus1", game.awayName + " +1"},
                {"home_minus1", game.homeName + " -1"},
                {"home_plus1", game.homeName + " +1"},
                {"qtr_check", "Qtr / Half Check"}
            };

            for (int i = 0; i < qfActions.length; i++) {
                final String actId = qfActions[i][0];
                boolean isGold = "qtr_check".equals(actId);
                qfRow.addView(
                        makePillBtn(
                                activity,
                                qfActions[i][1],
                                isGold ? 0xFF262010 : 0xFF162232,
                                isGold ? GOLD : Color.WHITE,
                                11.0f,
                                new View.OnClickListener() {
                                    @Override
                                    public void onClick(View v) {
                                        cb.onQuickFixAction(actId);
                                    }
                                }));
                if (i < qfActions.length - 1) qfRow.addView(spaceH(activity, 6));
            }
            qfScroll.addView(qfRow);
            deck.addView(qfScroll);
        }

        wrap.addView(deck);
        return wrap;
    }

    // =========================================================================
    // SHEET 1: PRECISION SWIPE-THE-FIELD BALL SPOTTER
    // =========================================================================
    public static void showSwipeFieldSpotterSheet(
            final Activity activity,
            final UiTheme theme,
            final GameState game,
            final BallSpotApplyCallback cb) {
        final SharedPreferences sp =
                activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        LinearLayout body = new LinearLayout(activity);
        body.setOrientation(LinearLayout.VERTICAL);
        final Dialog dlg =
                createSheetDialog(
                        activity,
                        "1. GAME CONTROL, CLOCKS & OFFICIATING",
                        "Swipe-the-Field Ball Spotter",
                        body);

        final int fl = Math.max(40, game.fieldLength);
        final int[] draftYard = {Math.min(fl - 1, Math.max(1, game.ballOn))};
        final boolean[] resetFirst = {true};
        final String[] hash = {sp.getString(KEY_LAST_HASH, "M")};

        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();

                        final String spotTxt =
                                formatFootballYardSpotFor(fl, draftYard[0], game.possession);
                        LinearLayout hero = makeCard(activity, 0xFF0E231B, EMERALD);
                        hero.addView(
                                makeLabel(
                                        activity,
                                        "LIVE BALL SPOT ("
                                                + fl
                                                + "-YD TURF • "
                                                + hash[0]
                                                + " HASH)",
                                        10.5f,
                                        EMERALD,
                                        true));
                        final TextView tvReadout =
                                makeLabel(activity, spotTxt, 26f, Color.WHITE, true);
                        tvReadout.setGravity(Gravity.CENTER);
                        hero.addView(tvReadout);

                        final TextView btnApply =
                                makePillBtn(
                                        activity,
                                        "✓ Spot Ball at " + spotTxt,
                                        GOLD,
                                        GOLD_DARK_FG,
                                        13.0f,
                                        null);

                        SeekBar sb = new SeekBar(activity);
                        sb.setMax(fl - 2);
                        sb.setProgress(draftYard[0] - 1);
                        sb.setOnSeekBarChangeListener(
                                new SeekBar.OnSeekBarChangeListener() {
                                    @Override
                                    public void onProgressChanged(
                                            SeekBar seekBar, int progress, boolean fromUser) {
                                        draftYard[0] = progress + 1;
                                        String st =
                                                formatFootballYardSpotFor(
                                                        fl, draftYard[0], game.possession);
                                        tvReadout.setText(st);
                                        btnApply.setText("✓ Spot Ball at " + st);
                                    }

                                    @Override
                                    public void onStartTrackingTouch(SeekBar seekBar) {}

                                    @Override
                                    public void onStopTrackingTouch(SeekBar seekBar) {}
                                });
                        hero.addView(spaceV(activity, 6));
                        hero.addView(sb);
                        body.addView(hero);
                        body.addView(spaceV(activity, 10));

                        LinearLayout nudgeRow = new LinearLayout(activity);
                        nudgeRow.setOrientation(LinearLayout.HORIZONTAL);
                        final int[] nudges = {-10, -5, -1, 1, 5, 10};
                        for (int i = 0; i < nudges.length; i++) {
                            final int d = nudges[i];
                            TextView nb =
                                    makePillBtn(
                                            activity,
                                            (d > 0 ? "+" : "") + d,
                                            0xFF172332,
                                            Color.WHITE,
                                            11.5f,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    int dir = "home".equals(game.possession) ? -1 : 1;
                                                    draftYard[0] =
                                                            Math.min(
                                                                    fl - 1,
                                                                    Math.max(
                                                                            1,
                                                                            draftYard[0] + d * dir));
                                                    rebuild[0].run();
                                                }
                                            });
                            nudgeRow.addView(
                                    nb,
                                    new LinearLayout.LayoutParams(
                                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                            if (i < nudges.length - 1) nudgeRow.addView(spaceH(activity, 4));
                        }
                        body.addView(nudgeRow);
                        body.addView(spaceV(activity, 8));

                        LinearLayout hashRow = new LinearLayout(activity);
                        hashRow.setOrientation(LinearLayout.HORIZONTAL);
                        final String[][] hashes = {
                            {"L", "Left Hash"}, {"M", "Middle"}, {"R", "Right Hash"}
                        };
                        for (int i = 0; i < hashes.length; i++) {
                            final String hCode = hashes[i][0];
                            boolean sel = hCode.equals(hash[0]);
                            hashRow.addView(
                                    makePillBtn(
                                            activity,
                                            hashes[i][1],
                                            sel ? GOLD : 0xFF162232,
                                            sel ? GOLD_DARK_FG : Color.WHITE,
                                            11.5f,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    hash[0] = hCode;
                                                    sp.edit()
                                                            .putString(KEY_LAST_HASH, hCode)
                                                            .apply();
                                                    rebuild[0].run();
                                                }
                                            }),
                                    new LinearLayout.LayoutParams(
                                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                            if (i < hashes.length - 1) hashRow.addView(spaceH(activity, 6));
                        }
                        body.addView(hashRow);
                        body.addView(spaceV(activity, 8));

                        LinearLayout modeRow = new LinearLayout(activity);
                        modeRow.setOrientation(LinearLayout.HORIZONTAL);
                        modeRow.addView(
                                makePillBtn(
                                        activity,
                                        "Fresh 1st Down",
                                        resetFirst[0] ? EMERALD : 0xFF162232,
                                        resetFirst[0] ? GOLD_DARK_FG : Color.WHITE,
                                        11.5f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                resetFirst[0] = true;
                                                rebuild[0].run();
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        modeRow.addView(spaceH(activity, 8));
                        modeRow.addView(
                                makePillBtn(
                                        activity,
                                        "Keep Down (" + game.down + ")",
                                        !resetFirst[0] ? SKY : 0xFF162232,
                                        !resetFirst[0] ? GOLD_DARK_FG : Color.WHITE,
                                        11.5f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                resetFirst[0] = false;
                                                rebuild[0].run();
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        body.addView(modeRow);
                        body.addView(spaceV(activity, 10));

                        btnApply.setOnClickListener(
                                new View.OnClickListener() {
                                    @Override
                                    public void onClick(View v) {
                                        if (cb != null) {
                                            cb.onApplyBallSpot(
                                                    draftYard[0], resetFirst[0], hash[0]);
                                        }
                                        dlg.dismiss();
                                    }
                                });
                        body.addView(btnApply);
                    }
                };

        rebuild[0].run();
        dlg.show();
    }

    // =========================================================================
    // SHEET 2: DRIVE-START & TURNOVER AUTO-SPOTTER
    // =========================================================================
    public static void showDriveStartAndTurnoverSheet(
            final Activity activity,
            final UiTheme theme,
            final GameState game,
            final DriveTurnoverApplyCallback cb) {
        LinearLayout body = new LinearLayout(activity);
        body.setOrientation(LinearLayout.VERTICAL);
        final Dialog dlg =
                createSheetDialog(
                        activity,
                        "1. GAME CONTROL, CLOCKS & OFFICIATING",
                        "Drive-Start & Turnover Auto-Spotter",
                        body);

        final int fl = Math.max(40, game.fieldLength);
        final boolean shortField = fl <= 60;
        final String curSide = "home".equals(game.possession) ? "home" : "away";
        final String nextSide = "away".equals(curSide) ? "home" : "away";
        final String nextTeam = "home".equals(nextSide) ? game.homeName : game.awayName;
        final int[] netPuntYds = {shortField ? 20 : 35};
        final int[] customOwn = {shortField ? 5 : 25};

        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();

                        int tb20Own = shortField ? 5 : 20;
                        int tb25Own = shortField ? 10 : 25;
                        final int tb20Spot = "away".equals(nextSide) ? tb20Own : (fl - tb20Own);
                        final int tb25Spot = "away".equals(nextSide) ? tb25Own : (fl - tb25Own);

                        int dir = "away".equals(curSide) ? 1 : -1;
                        int rawPunt = game.ballOn + dir * netPuntYds[0];
                        final int puntSpot =
                                (rawPunt <= 0 || rawPunt >= fl)
                                        ? tb20Spot
                                        : Math.min(fl - 1, Math.max(1, rawPunt));
                        final String puntReadout =
                                formatFootballYardSpotFor(fl, puntSpot, nextSide);

                        LinearLayout top = makeCard(activity, 0xFF101A28, 0x44FCC934);
                        top.addView(
                                makeLabel(
                                        activity,
                                        "AUTOMATIC FLIP TO " + nextTeam.toUpperCase(Locale.US),
                                        10.5f,
                                        GOLD,
                                        true));
                        top.addView(spaceV(activity, 8));

                        LinearLayout r1 = new LinearLayout(activity);
                        r1.setOrientation(LinearLayout.HORIZONTAL);
                        r1.addView(
                                makePillBtn(
                                        activity,
                                        "Downs Here ⇄",
                                        0xFF33151E,
                                        CRIMSON,
                                        12.0f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                cb.onApplyDriveTurnover(
                                                        nextSide,
                                                        game.ballOn,
                                                        "Turnover on Downs");
                                                dlg.dismiss();
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        r1.addView(spaceH(activity, 8));
                        r1.addView(
                                makePillBtn(
                                        activity,
                                        "Missed FG ⇄",
                                        0xFF162738,
                                        SKY,
                                        12.0f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                int spot =
                                                        "away".equals(nextSide)
                                                                ? Math.max(tb20Spot, game.ballOn)
                                                                : Math.min(tb20Spot, game.ballOn);
                                                cb.onApplyDriveTurnover(
                                                        nextSide, spot, "Missed FG Takeover");
                                                dlg.dismiss();
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        top.addView(r1);
                        top.addView(spaceV(activity, 8));

                        LinearLayout r2 = new LinearLayout(activity);
                        r2.setOrientation(LinearLayout.HORIZONTAL);
                        r2.addView(
                                makePillBtn(
                                        activity,
                                        "Touchback (Own " + tb20Own + ")",
                                        0xFF142B22,
                                        EMERALD,
                                        11.5f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                cb.onApplyDriveTurnover(
                                                        nextSide, tb20Spot, "Touchback");
                                                dlg.dismiss();
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        r2.addView(spaceH(activity, 8));
                        r2.addView(
                                makePillBtn(
                                        activity,
                                        "KO Touchback (Own " + tb25Own + ")",
                                        0xFF282010,
                                        GOLD,
                                        11.5f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                cb.onApplyDriveTurnover(
                                                        nextSide, tb25Spot, "Kickoff Touchback");
                                                dlg.dismiss();
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        top.addView(r2);
                        body.addView(top);
                        body.addView(spaceV(activity, 10));

                        // Net Punt Card
                        LinearLayout puntCard = makeCard(activity, 0xFF0E1722, 0x33FFFFFF);
                        puntCard.addView(
                                makeLabel(
                                        activity,
                                        "NET PUNT AUTO-SPOTTER (+"
                                                + netPuntYds[0]
                                                + " YDS -> "
                                                + puntReadout
                                                + ")",
                                        10.5f,
                                        EMERALD,
                                        true));
                        puntCard.addView(spaceV(activity, 6));

                        LinearLayout pRow = new LinearLayout(activity);
                        pRow.setOrientation(LinearLayout.HORIZONTAL);
                        final int[] pChoices = {20, 30, 35, 40, 45};
                        for (int i = 0; i < pChoices.length; i++) {
                            final int py = pChoices[i];
                            boolean sel = py == netPuntYds[0];
                            pRow.addView(
                                    makePillBtn(
                                            activity,
                                            "+" + py,
                                            sel ? GOLD : 0xFF172332,
                                            sel ? GOLD_DARK_FG : Color.WHITE,
                                            11.5f,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    netPuntYds[0] = py;
                                                    rebuild[0].run();
                                                }
                                            }),
                                    new LinearLayout.LayoutParams(
                                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                            if (i < pChoices.length - 1) pRow.addView(spaceH(activity, 4));
                        }
                        puntCard.addView(pRow);
                        puntCard.addView(spaceV(activity, 8));
                        puntCard.addView(
                                makePillBtn(
                                        activity,
                                        "✓ Apply Punt & Flip to "
                                                + nextTeam
                                                + " ("
                                                + puntReadout
                                                + ")",
                                        GOLD,
                                        GOLD_DARK_FG,
                                        12.5f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                cb.onApplyDriveTurnover(
                                                        nextSide,
                                                        puntSpot,
                                                        "Punt (+" + netPuntYds[0] + " net yds)");
                                                dlg.dismiss();
                                            }
                                        }));
                        body.addView(puntCard);
                        body.addView(spaceV(activity, 10));

                        // Custom INT / Fumble / Kick Return Exact Yard-Line SeekBar
                        LinearLayout retCard = makeCard(activity, 0xFF101926, 0x33FFFFFF);
                        final TextView btnRet =
                                makePillBtn(
                                        activity,
                                        "✓ Spot "
                                                + nextTeam
                                                + " Return at "
                                                + (customOwn[0] <= fl / 2
                                                        ? ("Own " + customOwn[0])
                                                        : ("Opp " + (fl - customOwn[0]))),
                                        0xFF172A3C,
                                        SKY,
                                        12.0f,
                                        null);
                        SeekBar sb = new SeekBar(activity);
                        sb.setMax(fl - 2);
                        sb.setProgress(customOwn[0] - 1);
                        sb.setOnSeekBarChangeListener(
                                new SeekBar.OnSeekBarChangeListener() {
                                    @Override
                                    public void onProgressChanged(
                                            SeekBar seekBar, int progress, boolean fromUser) {
                                        customOwn[0] = progress + 1;
                                        btnRet.setText(
                                                "✓ Spot "
                                                        + nextTeam
                                                        + " Return at "
                                                        + (customOwn[0] <= fl / 2
                                                                ? ("Own " + customOwn[0])
                                                                : ("Opp "
                                                                        + (fl - customOwn[0]))));
                                    }

                                    @Override
                                    public void onStartTrackingTouch(SeekBar seekBar) {}

                                    @Override
                                    public void onStopTrackingTouch(SeekBar seekBar) {}
                                });
                        retCard.addView(
                                makeLabel(
                                        activity,
                                        "INT / FUMBLE / KICK RETURN EXACT SPOT",
                                        10.5f,
                                        SKY,
                                        true));
                        retCard.addView(spaceV(activity, 4));
                        retCard.addView(sb);
                        retCard.addView(spaceV(activity, 6));
                        btnRet.setOnClickListener(
                                new View.OnClickListener() {
                                    @Override
                                    public void onClick(View v) {
                                        int spot =
                                                "away".equals(nextSide)
                                                        ? customOwn[0]
                                                        : (fl - customOwn[0]);
                                        cb.onApplyDriveTurnover(
                                                nextSide, spot, "Turnover / Return Spot");
                                        dlg.dismiss();
                                    }
                                });
                        retCard.addView(btnRet);
                        body.addView(retCard);
                    }
                };

        rebuild[0].run();
        dlg.show();
    }

    // =========================================================================
    // SHEET 3: QUARTER-BREAK & HALFTIME TRANSITION CHECKLIST
    // =========================================================================
    public static void showQuarterHalftimeTransitionSheet(
            final Activity activity,
            final UiTheme theme,
            final GameState game,
            final FootballRulesEngine.LevelSpec lvl,
            final List<GameState.RosterPlayer> players,
            final PeriodTransitionApplyCallback cb) {
        LinearLayout body = new LinearLayout(activity);
        body.setOrientation(LinearLayout.VERTICAL);
        final Dialog dlg =
                createSheetDialog(
                        activity,
                        "1. GAME CONTROL, CLOCKS & OFFICIATING",
                        "Quarter-Break & Halftime Checklist",
                        body);

        final int totalP = Math.max(2, game.totalPeriods);
        final int curP = Math.max(1, game.period);
        final boolean isHalftime = curP == (totalP / 2);
        final boolean isEndReg = curP >= totalP;
        final int maxTo = Math.max(1, lvl.timeoutsPerHalf);

        String openRec = "home".equals(game.openingReceiver) ? "home" : "away";
        final String secondHalfRec = "away".equals(openRec) ? "home" : "away";
        String secondHalfTeam = "home".equals(secondHalfRec) ? game.homeName : game.awayName;

        int minSnaps = 6;
        int underMpr = 0;
        int totalRoster = players == null ? 0 : players.size();
        if (players != null) {
            for (GameState.RosterPlayer p : players) {
                String tag = p.displayTag();
                Integer s1 = game.playerSnaps.get(tag);
                Integer s2 = game.playerSnaps.get(p.name);
                int cnt = s1 != null ? s1 : (s2 != null ? s2 : 0);
                if (cnt < minSnaps) underMpr++;
            }
        }

        LinearLayout hdr = makeCard(activity, 0xFF1A180D, GOLD);
        hdr.addView(
                makeLabel(
                        activity,
                        isEndReg
                                ? "END OF REGULATION CHECK"
                                : (isHalftime
                                        ? "HALFTIME TRANSITION CHECKLIST"
                                        : ("PERIOD " + curP + " -> PERIOD " + (curP + 1))),
                        10.5f,
                        GOLD,
                        true));
        hdr.addView(spaceV(activity, 4));
        hdr.addView(
                makeLabel(
                        activity,
                        game.awayName
                                + " "
                                + game.awayScore
                                + "  —  "
                                + game.homeScore
                                + " "
                                + game.homeName,
                        15.0f,
                        Color.WHITE,
                        true));
        body.addView(hdr);
        body.addView(spaceV(activity, 8));

        String[][] items = {
            {
                "1. Field Direction & Wind Swap",
                isHalftime
                        ? "Teams select defended endzones for 2nd Half kickoff."
                        : "Swap defended goal lines while preserving relative yard position."
            },
            {
                isHalftime ? "2. 2nd-Half Deferred Kickoff Possession" : "2. Drive Continuation",
                isHalftime
                        ? ("1st Half opened with "
                                + ("home".equals(openRec) ? game.homeName : game.awayName)
                                + " -> "
                                + secondHalfTeam
                                + " receives 2nd-Half kickoff"
                                + (game.coinTossDeferred ? " (Coin-Toss Deferral)" : "")
                                + ".")
                        : (("home".equals(game.possession) ? game.homeName : game.awayName)
                                + " keeps "
                                + game.down
                                + " & "
                                + game.yardsToGo
                                + " at "
                                + formatFootballYardSpot(game)
                                + ".")
            },
            {
                "3. Half Timeouts Status",
                isHalftime
                        ? ("Reset both teams to " + maxTo + " timeouts for the 2nd Half.")
                        : ("Carry over remaining timeouts ("
                                + game.awayName
                                + ": "
                                + game.awayTimeouts
                                + " • "
                                + game.homeName
                                + ": "
                                + game.homeTimeouts
                                + ").")
            },
            {
                "4. Youth Minimum-Play (MPR) Audit",
                totalRoster == 0
                        ? "0 roster athletes loaded — add youth roster players to audit MPR snaps."
                        : (underMpr == 0
                                ? ("✓ All "
                                        + totalRoster
                                        + " roster athletes have "
                                        + minSnaps
                                        + "+ snaps!")
                                : (underMpr
                                        + " of "
                                        + totalRoster
                                        + " roster athletes still need snaps toward "
                                        + minSnaps
                                        + "-play minimum."))
            }
        };

        for (String[] row : items) {
            LinearLayout c = makeCard(activity, 0xFF101926, 0x33FFFFFF);
            c.addView(makeLabel(activity, row[0], 12.5f, GOLD, true));
            c.addView(spaceV(activity, 3));
            c.addView(makeLabel(activity, row[1], 12.0f, 0xFFD5E1EF, false));
            body.addView(c);
            body.addView(spaceV(activity, 7));
        }

        if (!isEndReg) {
            body.addView(
                    makePillBtn(
                            activity,
                            "✓ Advance to Period "
                                    + (curP + 1)
                                    + (isHalftime
                                            ? (" (Reset " + maxTo + " TOs & Spot " + secondHalfTeam + ")")
                                            : " & Swap Ends"),
                            GOLD,
                            GOLD_DARK_FG,
                            13.0f,
                            new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    if (cb != null) {
                                        cb.onApplyPeriodTransition(
                                                curP + 1, isHalftime, secondHalfRec, maxTo);
                                    }
                                    dlg.dismiss();
                                }
                            }));
        }

        dlg.show();
    }

    // =========================================================================
    // SHEET 4: CUSTOM TEAM PLAY-ACTION SHORTCUTS (4-BUTTON FAST-BREAK CONFIG)
    // =========================================================================
    public static void showFastBreakShortcutsCustomizerSheet(
            final Activity activity,
            final UiTheme theme,
            final GameState game,
            final Runnable onChanged) {
        final SharedPreferences sp =
                activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        LinearLayout body = new LinearLayout(activity);
        body.setOrientation(LinearLayout.VERTICAL);
        final Dialog dlg =
                createSheetDialog(
                        activity,
                        "1. GAME CONTROL, CLOCKS & OFFICIATING",
                        "Fast-Break Play-Action Shortcuts",
                        body);

        final int[] activeSlot = {0};

        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        String prof = sp.getString(KEY_PROFILE_MODE, "auto");
                        final String[] curIds = resolveActiveShortcutIds(activity, game);

                        LinearLayout preCard = makeCard(activity, 0xFF101926, 0x38FCC934);
                        preCard.addView(
                                makeLabel(
                                        activity,
                                        "1-TAP GAME-STYLE PRESETS",
                                        10.5f,
                                        GOLD,
                                        true));
                        preCard.addView(spaceV(activity, 6));

                        final String[][] presets = {
                            {"auto", "Auto by Division"},
                            {"tackle", "Tackle Preset"},
                            {"flag", "Youth Flag Preset"},
                            {"seven", "7v7 Passing Preset"}
                        };
                        for (int i = 0; i < presets.length; i += 2) {
                            LinearLayout r = new LinearLayout(activity);
                            r.setOrientation(LinearLayout.HORIZONTAL);
                            for (int j = 0; j < 2; j++) {
                                final String pId = presets[i + j][0];
                                boolean sel = pId.equals(prof);
                                r.addView(
                                        makePillBtn(
                                                activity,
                                                presets[i + j][1],
                                                sel ? GOLD : 0xFF172332,
                                                sel ? GOLD_DARK_FG : Color.WHITE,
                                                11.5f,
                                                new View.OnClickListener() {
                                                    @Override
                                                    public void onClick(View v) {
                                                        sp.edit()
                                                                .putString(KEY_PROFILE_MODE, pId)
                                                                .apply();
                                                        if (onChanged != null) onChanged.run();
                                                        rebuild[0].run();
                                                    }
                                                }),
                                        new LinearLayout.LayoutParams(
                                                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                                if (j == 0) r.addView(spaceH(activity, 8));
                            }
                            preCard.addView(r);
                            if (i == 0) preCard.addView(spaceV(activity, 6));
                        }
                        body.addView(preCard);
                        body.addView(spaceV(activity, 10));

                        LinearLayout slotCard = makeCard(activity, 0xFF0E1722, 0x33FFFFFF);
                        slotCard.addView(
                                makeLabel(
                                        activity,
                                        "OR TAP A SLOT (1-4) & PICK ANY ACTION BELOW",
                                        10.5f,
                                        SKY,
                                        true));
                        slotCard.addView(spaceV(activity, 6));

                        LinearLayout sRow = new LinearLayout(activity);
                        sRow.setOrientation(LinearLayout.HORIZONTAL);
                        for (int s = 0; s < 4; s++) {
                            final int sIdx = s;
                            String[] spec = lookupShortcutSpec(curIds[s]);
                            boolean sel = activeSlot[0] == s;
                            sRow.addView(
                                    makePillBtn(
                                            activity,
                                            "#" + (s + 1) + " " + spec[2],
                                            sel ? SKY : 0xFF172332,
                                            sel ? GOLD_DARK_FG : Color.WHITE,
                                            11.0f,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    activeSlot[0] = sIdx;
                                                    rebuild[0].run();
                                                }
                                            }),
                                    new LinearLayout.LayoutParams(
                                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                            if (s < 3) sRow.addView(spaceH(activity, 5));
                        }
                        slotCard.addView(sRow);
                        slotCard.addView(spaceV(activity, 8));

                        for (int i = 0; i < SHORTCUT_CATALOG.length; i++) {
                            final String[] opt = SHORTCUT_CATALOG[i];
                            boolean isCur = opt[0].equals(curIds[activeSlot[0]]);
                            slotCard.addView(
                                    makePillBtn(
                                            activity,
                                            opt[1] + " — " + opt[3],
                                            isCur ? 0xFF173125 : 0xFF141E2B,
                                            isCur ? EMERALD : Color.WHITE,
                                            11.2f,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    SharedPreferences.Editor ed = sp.edit();
                                                    ed.putString(KEY_PROFILE_MODE, "custom");
                                                    for (int k = 0; k < 4; k++) {
                                                        ed.putString(
                                                                KEY_SLOT_PREFIX + k,
                                                                k == activeSlot[0]
                                                                        ? opt[0]
                                                                        : curIds[k]);
                                                    }
                                                    ed.apply();
                                                    if (onChanged != null) onChanged.run();
                                                    Toast.makeText(
                                                                    activity,
                                                                    "Slot #"
                                                                            + (activeSlot[0] + 1)
                                                                            + " -> "
                                                                            + opt[1],
                                                                    Toast.LENGTH_SHORT)
                                                            .show();
                                                    rebuild[0].run();
                                                }
                                            }));
                            if (i < SHORTCUT_CATALOG.length - 1) {
                                slotCard.addView(spaceV(activity, 5));
                            }
                        }
                        body.addView(slotCard);
                    }
                };

        rebuild[0].run();
        dlg.show();
    }
}
