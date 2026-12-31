package com.sidelinefamily.football;

import android.app.Activity;
import android.app.Dialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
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
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Sideline Family — Pro Officiating Crew & Rules Mastery Suite (Wave 9 of 10 / v8.8.0):
 * All 6 tools live cleanly inside Hub 1: 1. Game Control, Clocks & Officiating (officiating):
 * 1. All-In-One Basic Spot Penalty Enforcement Calculator (Previous / Foul Spot / End of Run / Half-Dist + Apply)
 * 2. 2-to-7-Man Officiating Crew Position Mechanics Canvas Diagram (2-Man Flag to 7-Man NCAA/NFL)
 * 3. Dual-Foul & Offsetting Penalty Resolver (Live Offsetting, Clean-Hands Change of Possession, Dead-Ball UNS)
 * 4. Sideline Warning & 2-UNS Disqualification Log (Starts at 0 + BAYFL Art. XV Suspension Alert)
 * 5. Step-by-Step Overtime Shootout & Kansas-Plan Wizard (NFHS/BAYFL 10-Yd, NCAA 2-Pt 3OT, Flag, NFL)
 * 6. Postgame White-Hat Official's Game-Report Exporter (Formal Assignor Report + .CSV)
 */
public final class Wave26ProOfficiatingSuite {

    private static final String PREFS_NAME = "sideline_v88_wave26_officiating_v1";
    private static final String KEY_AWAY_WARNS = "away_sideline_warns";
    private static final String KEY_HOME_WARNS = "home_sideline_warns";
    private static final String KEY_UNS_JSON = "uns_entries_json";
    private static final String KEY_REF_NAME = "whitehat_referee_name";
    private static final String KEY_UMP_NAME = "whitehat_umpire_name";
    private static final String KEY_WINGS_NAME = "whitehat_wings_name";
    private static final String KEY_WX_NOTES = "whitehat_wx_notes";
    private static final String KEY_INC_NOTES = "whitehat_incident_notes";

    private static final int GOLD = 0xFFFCC934;
    private static final int GOLD_DARK_FG = 0xFF10161E;
    private static final int EMERALD = 0xFF50E39A;
    private static final int CRIMSON = 0xFFFF5C6C;
    private static final int SKY = 0xFF38BDF8;
    private static final int DEEP_SURFACE = 0xFF070B10;

    public interface ScoreboardSpotCallback {
        void onApplyScoreboardSpot(int nextBallOn, int nextDown, int nextYardsToGo, int nextPeriod);
    }

    private Wave26ProOfficiatingSuite() {}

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
        if (bold) {
            tv.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
            tv.setFontFeatureSettings("tnum");
        }
        return tv;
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

    private static Dialog createSheet(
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

    private static void copyAndShareText(
            Activity activity, String label, String content, String chooserTitle) {
        try {
            ClipboardManager cm =
                    (ClipboardManager) activity.getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) {
                cm.setPrimaryClip(ClipData.newPlainText(label, content));
            }
            Toast.makeText(activity, "Copied " + label + "!", Toast.LENGTH_SHORT).show();
            Intent send = new Intent(Intent.ACTION_SEND);
            send.setType("text/plain");
            send.putExtra(Intent.EXTRA_SUBJECT, label);
            send.putExtra(Intent.EXTRA_TEXT, content);
            activity.startActivity(Intent.createChooser(send, chooserTitle));
        } catch (Exception e) {
            Toast.makeText(activity, "Copied to clipboard", Toast.LENGTH_SHORT).show();
        }
    }

    // =========================================================================
    // 1. ALL-IN-ONE PENALTY ENFORCEMENT SPOT CALCULATOR
    // =========================================================================
    public static void showAllInOneEnforcementSpotSheet(
            final Activity activity,
            final UiTheme theme,
            final GameState game,
            final ScoreboardSpotCallback callback) {
        final LinearLayout body = new LinearLayout(activity);
        final Dialog dlg =
                createSheet(
                        activity,
                        "Basic Spot Penalty Enforcer",
                        "Previous Spot • Spot of Foul • End of Run • Half-Distance",
                        body);

        final boolean[] againstOffense = {true};
        final int[] penaltyYards = {10};
        final int[] basisIdx = {0}; // 0=Prev, 1=Spot of Foul, 2=End of Run
        final int[] effectIdx = {0}; // 0=Replay Down, 1=Loss of Down, 2=Auto 1st
        final int[] customSpot = {game.ballOn};

        final String[] basisLabels = {
            "Previous Spot (" + game.ballOn + ")",
            "Spot of Foul (Behind Basic)",
            "End of Related Run"
        };
        final String[] effectLabels = {
            "Replay Down", "Loss of Down (IG / Illegal Pass)", "Automatic 1st Down"
        };

        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        final int fieldLen = Math.max(40, game.fieldLength);
                        final int prevSpot = Math.max(1, Math.min(fieldLen - 1, game.ballOn));
                        final int baseSpot =
                                basisIdx[0] == 0
                                        ? prevSpot
                                        : Math.max(1, Math.min(fieldLen - 1, customSpot[0]));
                        final int offDir = "home".equals(game.possession) ? -1 : 1;
                        final int moveDir = againstOffense[0] ? -offDir : offDir;
                        final int distToGoal = moveDir > 0 ? (fieldLen - baseSpot) : baseSpot;
                        final boolean halfDist = penaltyYards[0] > (distToGoal / 2);
                        final int actualYds =
                                halfDist ? Math.max(1, distToGoal / 2) : penaltyYards[0];
                        final int nextSpot =
                                Math.max(
                                        1,
                                        Math.min(fieldLen - 1, baseSpot + moveDir * actualYds));

                        int lineToGain = prevSpot + offDir * game.yardsToGo;
                        int nextDown = game.down;
                        int nextToGo = Math.max(1, Math.abs(lineToGain - nextSpot));
                        boolean earnedFirst =
                                effectIdx[0] == 2
                                        || (moveDir == offDir
                                                && (offDir > 0
                                                        ? nextSpot >= lineToGain
                                                        : nextSpot <= lineToGain));
                        if (earnedFirst) {
                            nextDown = 1;
                            int remGoal = offDir > 0 ? (fieldLen - nextSpot) : nextSpot;
                            nextToGo = Math.min(10, Math.max(1, remGoal));
                        } else if (effectIdx[0] == 1) {
                            nextDown = Math.min(4, game.down + 1);
                        }

                        final int fNextSpot = nextSpot;
                        final int fNextDown = nextDown;
                        final int fNextToGo = nextToGo;

                        LinearLayout hero = new LinearLayout(activity);
                        hero.setOrientation(LinearLayout.VERTICAL);
                        hero.setPadding(
                                dp(activity, 14),
                                dp(activity, 12),
                                dp(activity, 14),
                                dp(activity, 12));
                        hero.setBackground(
                                roundedBg(0xFF14211A, GOLD, dp(activity, 2), dp(activity, 14)));
                        hero.addView(
                                makeLabel(
                                        activity,
                                        "ENFORCED SPOT: "
                                                + nextSpot
                                                + "-YD LINE  •  "
                                                + nextDown
                                                + " & "
                                                + nextToGo,
                                        16.0f,
                                        GOLD,
                                        true));
                        hero.addView(spaceV(activity, 4));
                        hero.addView(
                                makeLabel(
                                        activity,
                                        "From "
                                                + baseSpot
                                                + "-yd basic spot -> "
                                                + actualYds
                                                + " yds ("
                                                + (halfDist
                                                        ? "HALF-THE-DISTANCE CEILING ACTIVE"
                                                        : (penaltyYards[0] + "-yd full step-off"))
                                                + ")",
                                        12.2f,
                                        halfDist ? EMERALD : 0xFFCBD5E1,
                                        true));
                        body.addView(hero);
                        body.addView(spaceV(activity, 10));

                        LinearLayout sideRow = new LinearLayout(activity);
                        sideRow.setOrientation(LinearLayout.HORIZONTAL);
                        sideRow.addView(
                                makePillBtn(
                                        activity,
                                        "Foul on Offense" + (againstOffense[0] ? " ✓" : ""),
                                        againstOffense[0] ? GOLD : 0xFF182434,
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
                        sideRow.addView(spaceH(activity, 8));
                        sideRow.addView(
                                makePillBtn(
                                        activity,
                                        "Foul on Defense" + (!againstOffense[0] ? " ✓" : ""),
                                        !againstOffense[0] ? EMERALD : 0xFF182434,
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
                        body.addView(spaceV(activity, 8));

                        LinearLayout ydsRow = new LinearLayout(activity);
                        ydsRow.setOrientation(LinearLayout.HORIZONTAL);
                        final int[] ydChoices = {5, 10, 15};
                        for (int i = 0; i < ydChoices.length; i++) {
                            final int y = ydChoices[i];
                            ydsRow.addView(
                                    makePillBtn(
                                            activity,
                                            y + " Yds",
                                            penaltyYards[0] == y ? SKY : 0xFF182434,
                                            penaltyYards[0] == y ? GOLD_DARK_FG : Color.WHITE,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    penaltyYards[0] = y;
                                                    rebuild[0].run();
                                                }
                                            }),
                                    new LinearLayout.LayoutParams(
                                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                            if (i < 2) ydsRow.addView(spaceH(activity, 6));
                        }
                        body.addView(ydsRow);
                        body.addView(spaceV(activity, 8));

                        body.addView(
                                makePillBtn(
                                        activity,
                                        "Basic Spot: " + basisLabels[basisIdx[0]] + " ›",
                                        0xFF17273B,
                                        SKY,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                basisIdx[0] = (basisIdx[0] + 1) % 3;
                                                rebuild[0].run();
                                            }
                                        }));
                        body.addView(spaceV(activity, 7));

                        if (basisIdx[0] != 0) {
                            LinearLayout spotAdj = new LinearLayout(activity);
                            spotAdj.setOrientation(LinearLayout.HORIZONTAL);
                            spotAdj.setGravity(Gravity.CENTER_VERTICAL);
                            spotAdj.addView(
                                    makePillBtn(
                                            activity,
                                            "-5 Yd",
                                            0xFF1A2535,
                                            Color.WHITE,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    customSpot[0] = Math.max(1, customSpot[0] - 5);
                                                    rebuild[0].run();
                                                }
                                            }));
                            spotAdj.addView(spaceH(activity, 8));
                            TextView tvSp =
                                    makeLabel(
                                            activity,
                                            "Spot @ " + customSpot[0] + "-Yd",
                                            13.5f,
                                            GOLD,
                                            true);
                            tvSp.setGravity(Gravity.CENTER);
                            spotAdj.addView(
                                    tvSp,
                                    new LinearLayout.LayoutParams(
                                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                            spotAdj.addView(spaceH(activity, 8));
                            spotAdj.addView(
                                    makePillBtn(
                                            activity,
                                            "+5 Yd",
                                            0xFF1A2535,
                                            Color.WHITE,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    customSpot[0] =
                                                            Math.min(
                                                                    fieldLen - 1,
                                                                    customSpot[0] + 5);
                                                    rebuild[0].run();
                                                }
                                            }));
                            body.addView(spotAdj);
                            body.addView(spaceV(activity, 7));
                        }

                        body.addView(
                                makePillBtn(
                                        activity,
                                        "Down Effect: " + effectLabels[effectIdx[0]] + " ›",
                                        0xFF17273B,
                                        GOLD,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                effectIdx[0] = (effectIdx[0] + 1) % 3;
                                                rebuild[0].run();
                                            }
                                        }));
                        body.addView(spaceV(activity, 12));

                        body.addView(
                                makePillBtn(
                                        activity,
                                        "✓ Apply Enforced Spot to Live Scoreboard",
                                        GOLD,
                                        GOLD_DARK_FG,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                if (callback != null) {
                                                    callback.onApplyScoreboardSpot(
                                                            fNextSpot,
                                                            fNextDown,
                                                            fNextToGo,
                                                            game.period);
                                                }
                                                Toast.makeText(
                                                                activity,
                                                                "Spotted @ "
                                                                        + fNextSpot
                                                                        + " ("
                                                                        + fNextDown
                                                                        + " & "
                                                                        + fNextToGo
                                                                        + ")",
                                                                Toast.LENGTH_SHORT)
                                                        .show();
                                                dlg.dismiss();
                                            }
                                        }));
                    }
                };
        rebuild[0].run();
        dlg.show();
    }

    // =========================================================================
    // 2. 2-TO-7-MAN OFFICIATING CREW POSITION MECHANICS CANVAS DIAGRAM
    // =========================================================================
    private static final String[][] CREW_CONFIGS = {
        {
            "2-Man Youth Flag Crew (R + LJ)",
            "R (White Hat) owns QB, 7-sec pass clock & 7-yd rusher cone; LJ holds LOS, offside & downfield flag-guarding."
        },
        {
            "3-Man Youth Tackle Crew (R + HL + LJ)",
            "R works 12 yds deep on throwing-arm side; HL runs chain box on press-box side; LJ owns opposite LOS & deep wing."
        },
        {
            "4-Man BAYFL / JV Crew (R + U + HL + LJ)",
            "Umpire (U) locks interior A/B-gap holding & snap infractions at 6 yds; wings split goal-line pylons inside the 10."
        },
        {
            "5-Man NFHS Varsity Crew (R + U + HL + LJ + BJ)",
            "Back Judge (BJ) sits 22 yds deep owning play clock, goal line inside 15, and deep middle/post pass interference."
        },
        {
            "7-Man NCAA / NFL Crew (R + U + DJ + LJ + FJ + SJ + BJ)",
            "Full 7-official triangle: FJ & SJ sit 20 yds deep on sidelines owning #1 widest receivers while DJ & LJ stay on LOS."
        }
    };

    public static void showCrewMechanicsDiagramSheet(
            final Activity activity, final UiTheme theme, final GameState game) {
        final LinearLayout body = new LinearLayout(activity);
        final Dialog dlg =
                createSheet(
                        activity,
                        "2-to-7-Man Crew Mechanics",
                        "Visual pre-snap official alignments & initial keys",
                        body);

        final int[] crewIdx = {3};
        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        body.addView(
                                makePillBtn(
                                        activity,
                                        CREW_CONFIGS[crewIdx[0]][0] + " ›",
                                        GOLD,
                                        GOLD_DARK_FG,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                crewIdx[0] = (crewIdx[0] + 1) % CREW_CONFIGS.length;
                                                rebuild[0].run();
                                            }
                                        }));
                        body.addView(spaceV(activity, 10));

                        CrewCanvasView canvasView = new CrewCanvasView(activity, crewIdx[0]);
                        body.addView(
                                canvasView,
                                new LinearLayout.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT, dp(activity, 215)));
                        body.addView(spaceV(activity, 10));

                        TextView tvNotes =
                                makeLabel(
                                        activity,
                                        CREW_CONFIGS[crewIdx[0]][1],
                                        12.8f,
                                        Color.WHITE,
                                        false);
                        tvNotes.setPadding(
                                dp(activity, 12),
                                dp(activity, 10),
                                dp(activity, 12),
                                dp(activity, 10));
                        tvNotes.setBackground(
                                roundedBg(0xFF101926, 0x3338BDF8, dp(activity, 1), dp(activity, 13)));
                        body.addView(tvNotes);
                    }
                };
        rebuild[0].run();
        dlg.show();
    }

    private static final class CrewCanvasView extends View {
        private final int mode;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        CrewCanvasView(Context ctx, int mode) {
            super(ctx);
            this.mode = mode;
        }

        @Override
        protected void onDraw(Canvas c) {
            super.onDraw(c);
            int w = getWidth();
            int h = getHeight();
            if (w <= 0 || h <= 0) return;

            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xFF0A2419);
            c.drawRoundRect(new RectF(0, 0, w, h), 24f, 24f, paint);

            float losX = w * 0.50f;
            paint.setColor(GOLD);
            paint.setStrokeWidth(3f);
            c.drawLine(losX, 16f, losX, h - 16f, paint);

            // Football at LOS
            paint.setColor(0xFF92400E);
            c.drawCircle(losX - 8f, h * 0.50f, 10f, paint);

            String[][] tagsByMode = {
                {"R", "LJ"},
                {"R", "HL", "LJ"},
                {"R", "U", "HL", "LJ"},
                {"R", "U", "HL", "LJ", "BJ"},
                {"R", "U", "DJ", "LJ", "SJ", "FJ", "BJ"}
            };
            float[][][] coordsByMode = {
                {{0.34f, 0.70f}, {0.50f, 0.14f}},
                {{0.35f, 0.72f}, {0.50f, 0.12f}, {0.50f, 0.88f}},
                {{0.35f, 0.72f}, {0.60f, 0.50f}, {0.50f, 0.12f}, {0.50f, 0.88f}},
                {
                    {0.35f, 0.72f},
                    {0.60f, 0.50f},
                    {0.50f, 0.12f},
                    {0.50f, 0.88f},
                    {0.82f, 0.50f}
                },
                {
                    {0.34f, 0.70f},
                    {0.59f, 0.50f},
                    {0.50f, 0.11f},
                    {0.50f, 0.89f},
                    {0.77f, 0.18f},
                    {0.77f, 0.82f},
                    {0.87f, 0.50f}
                }
            };

            paint.setTextAlign(Paint.Align.CENTER);
            paint.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
            String[] tags = tagsByMode[mode];
            float[][] pts = coordsByMode[mode];
            for (int i = 0; i < tags.length; i++) {
                float ox = pts[i][0] * w;
                float oy = pts[i][1] * h;
                boolean whiteHat = "R".equals(tags[i]);
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(whiteHat ? Color.WHITE : 0xFF101D2E);
                c.drawCircle(ox, oy, 22f, paint);
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(3f);
                paint.setColor(GOLD);
                c.drawCircle(ox, oy, 22f, paint);

                paint.setStyle(Paint.Style.FILL);
                paint.setColor(whiteHat ? GOLD_DARK_FG : GOLD);
                paint.setTextSize(17f);
                c.drawText(tags[i], ox, oy + 6f, paint);
            }
        }
    }

    // =========================================================================
    // 3. DUAL-FOUL & OFFSETTING PENALTY RESOLVER
    // =========================================================================
    private static final String[][] DUAL_CASES = {
        {
            "1. Live-Ball Fouls by Both Teams (No Turnover)",
            "FOULS OFFSET — REPLAY THE DOWN",
            "In Youth, NFHS & NCAA, live-ball fouls by both teams offset at the previous spot and the down is replayed (NFL 5-vs-15 exception applies in NFL only)."
        },
        {
            "2. Change of Possession ('Clean Hands' Rule)",
            "TEAM B MAY DECLINE TEAM A FOUL TO KEEP BALL",
            "If Team A fouls BEFORE an interception/fumble recovery and Team B fouls AFTER gaining possession ('clean hands'), Team B may decline Team A's foul, keep the ball, and enforce Team B's post-change foul."
        },
        {
            "3. Live-Ball Foul + Dead-Ball UNS / Late Hit",
            "DO NOT OFFSET — ENFORCE BOTH SEQUENTIALLY",
            "A live-ball foul NEVER offsets with a dead-ball foul! Enforce/decline the live-ball foul first, then step off the 15-yard dead-ball unsportsmanlike or personal foul."
        },
        {
            "4. Double Dead-Ball UNS Fouls After Whistle",
            "YARDAGE CANCELS — BOTH COUNT TOWARD 2-UNS EJECTION",
            "Equal 15-yard dead-ball fouls by opponents cancel on yardage, leaving chains unchanged — HOWEVER, both individuals are officially charged with a UNS toward mandatory 2-UNS disqualification."
        }
    };

    public static void showDualFoulOffsettingResolverSheet(
            final Activity activity, final UiTheme theme, final GameState game) {
        final LinearLayout body = new LinearLayout(activity);
        final Dialog dlg =
                createSheet(
                        activity,
                        "Dual-Foul & Offsetting Resolver",
                        "Offsetting live fouls • Clean-Hands turnover • Dead-ball UNS",
                        body);

        final int[] active = {0};
        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        for (int i = 0; i < DUAL_CASES.length; i++) {
                            final int idx = i;
                            boolean sel = (i == active[0]);
                            body.addView(
                                    makePillBtn(
                                            activity,
                                            DUAL_CASES[i][0],
                                            sel ? GOLD : 0xFF131E2D,
                                            sel ? GOLD_DARK_FG : Color.WHITE,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    active[0] = idx;
                                                    rebuild[0].run();
                                                }
                                            }));
                            body.addView(spaceV(activity, 6));
                        }

                        body.addView(spaceV(activity, 6));
                        LinearLayout res = new LinearLayout(activity);
                        res.setOrientation(LinearLayout.VERTICAL);
                        res.setPadding(
                                dp(activity, 14),
                                dp(activity, 12),
                                dp(activity, 14),
                                dp(activity, 12));
                        res.setBackground(
                                roundedBg(0xFF0E241C, EMERALD, dp(activity, 2), dp(activity, 14)));
                        res.addView(
                                makeLabel(
                                        activity,
                                        "WHITE-HAT MECHANICS RULING:",
                                        11.5f,
                                        GOLD,
                                        true));
                        res.addView(spaceV(activity, 4));
                        res.addView(
                                makeLabel(
                                        activity, DUAL_CASES[active[0]][1], 15.5f, EMERALD, true));
                        res.addView(spaceV(activity, 6));
                        res.addView(
                                makeLabel(
                                        activity,
                                        DUAL_CASES[active[0]][2],
                                        12.5f,
                                        Color.WHITE,
                                        false));
                        body.addView(res);
                    }
                };
        rebuild[0].run();
        dlg.show();
    }

    // =========================================================================
    // 4. SIDELINE WARNING & 2-UNS DISQUALIFICATION LOG (Starts at 0)
    // =========================================================================
    private static String sidelineWarnDesc(int count) {
        if (count == 0) return "0 Warnings (Clean Sideline)";
        if (count == 1) return "1st Warning Issued (No Yardage)";
        if (count == 2) return "2nd Sideline Foul = 5 Yards";
        return count + "th Sideline Foul = 15 Yards UNS";
    }

    public static void showSidelineWarningAndUnsLogSheet(
            final Activity activity, final UiTheme theme, final GameState game) {
        final SharedPreferences prefs =
                activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        final LinearLayout body = new LinearLayout(activity);
        final Dialog dlg =
                createSheet(
                        activity,
                        "Sideline Warning & 2-UNS Log",
                        "Starts at 0 • 2nd UNS = Mandatory Ejection + BAYFL Art. XV",
                        body);

        final boolean[] chargeHome = {false};
        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        final int awayW = prefs.getInt(KEY_AWAY_WARNS, 0);
                        final int homeW = prefs.getInt(KEY_HOME_WARNS, 0);
                        JSONArray tmp;
                        try {
                            String raw = prefs.getString(KEY_UNS_JSON, "");
                            tmp = (raw == null || raw.isEmpty()) ? new JSONArray() : new JSONArray(raw);
                        } catch (Exception e) {
                            tmp = new JSONArray();
                        }
                        final JSONArray unsArr = tmp;
                        final boolean isBayfl =
                                game.levelId != null && game.levelId.startsWith("bayfl_");

                        LinearLayout warnCard = new LinearLayout(activity);
                        warnCard.setOrientation(LinearLayout.VERTICAL);
                        warnCard.setPadding(
                                dp(activity, 12),
                                dp(activity, 10),
                                dp(activity, 12),
                                dp(activity, 10));
                        warnCard.setBackground(
                                roundedBg(0xFF101926, 0x33FFFFFF, dp(activity, 1), dp(activity, 13)));
                        warnCard.addView(
                                makeLabel(
                                        activity,
                                        game.awayName + ": " + sidelineWarnDesc(awayW),
                                        12.8f,
                                        SKY,
                                        true));
                        warnCard.addView(spaceV(activity, 3));
                        warnCard.addView(
                                makeLabel(
                                        activity,
                                        game.homeName + ": " + sidelineWarnDesc(homeW),
                                        12.8f,
                                        EMERALD,
                                        true));
                        warnCard.addView(spaceV(activity, 8));

                        LinearLayout wBtns = new LinearLayout(activity);
                        wBtns.setOrientation(LinearLayout.HORIZONTAL);
                        wBtns.addView(
                                makePillBtn(
                                        activity,
                                        "+ Warn " + game.awayName,
                                        0xFF17283B,
                                        SKY,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                prefs.edit()
                                                        .putInt(KEY_AWAY_WARNS, awayW + 1)
                                                        .apply();
                                                rebuild[0].run();
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        wBtns.addView(spaceH(activity, 8));
                        wBtns.addView(
                                makePillBtn(
                                        activity,
                                        "+ Warn " + game.homeName,
                                        0xFF153226,
                                        EMERALD,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                prefs.edit()
                                                        .putInt(KEY_HOME_WARNS, homeW + 1)
                                                        .apply();
                                                rebuild[0].run();
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        warnCard.addView(wBtns);
                        body.addView(warnCard);
                        body.addView(spaceV(activity, 10));

                        body.addView(
                                makePillBtn(
                                        activity,
                                        "Charge Team: "
                                                + (chargeHome[0] ? game.homeName : game.awayName)
                                                + " (Tap to Flip)",
                                        0xFF17273B,
                                        GOLD,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                chargeHome[0] = !chargeHome[0];
                                                rebuild[0].run();
                                            }
                                        }));
                        body.addView(spaceV(activity, 6));

                        final EditText etIdent =
                                makeInput(
                                        activity,
                                        "Jersey # or Coach Name (e.g. #55 or HC Smith)",
                                        "",
                                        InputType.TYPE_CLASS_TEXT);
                        body.addView(etIdent);
                        body.addView(spaceV(activity, 7));

                        body.addView(
                                makePillBtn(
                                        activity,
                                        "+ Charge Unsportsmanlike Conduct (15-Yd UNS)",
                                        CRIMSON,
                                        Color.WHITE,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                String ident = etIdent.getText().toString().trim();
                                                if (ident.isEmpty()) {
                                                    Toast.makeText(
                                                                    activity,
                                                                    "Enter #jersey or coach name",
                                                                    Toast.LENGTH_SHORT)
                                                            .show();
                                                    return;
                                                }
                                                String tm =
                                                        chargeHome[0]
                                                                ? game.homeName
                                                                : game.awayName;
                                                try {
                                                    boolean found = false;
                                                    for (int i = 0; i < unsArr.length(); i++) {
                                                        JSONObject o = unsArr.optJSONObject(i);
                                                        if (o != null
                                                                && tm.equals(o.optString("team"))
                                                                && ident.equalsIgnoreCase(
                                                                        o.optString("ident"))) {
                                                            o.put(
                                                                    "count",
                                                                    o.optInt("count", 1) + 1);
                                                            found = true;
                                                            break;
                                                        }
                                                    }
                                                    if (!found) {
                                                        JSONObject o = new JSONObject();
                                                        o.put("team", tm);
                                                        o.put("ident", ident);
                                                        o.put("count", 1);
                                                        unsArr.put(o);
                                                    }
                                                    prefs.edit()
                                                            .putString(
                                                                    KEY_UNS_JSON, unsArr.toString())
                                                            .apply();
                                                    rebuild[0].run();
                                                } catch (Exception ignored) {
                                                }
                                            }
                                        }));
                        body.addView(spaceV(activity, 10));

                        if (unsArr.length() == 0) {
                            body.addView(
                                    makeLabel(
                                            activity,
                                            "0 unsportsmanlike fouls recorded in this matchup.",
                                            12.0f,
                                            0xFF64748B,
                                            false));
                        } else {
                            for (int i = 0; i < unsArr.length(); i++) {
                                JSONObject o = unsArr.optJSONObject(i);
                                if (o == null) continue;
                                int cnt = o.optInt("count", 1);
                                boolean ej = cnt >= 2;
                                LinearLayout card = new LinearLayout(activity);
                                card.setOrientation(LinearLayout.VERTICAL);
                                card.setPadding(
                                        dp(activity, 11),
                                        dp(activity, 9),
                                        dp(activity, 11),
                                        dp(activity, 9));
                                card.setBackground(
                                        roundedBg(
                                                ej ? 0xFF3A121B : 0xFF282010,
                                                ej ? CRIMSON : GOLD,
                                                dp(activity, 1),
                                                dp(activity, 11)));
                                card.addView(
                                        makeLabel(
                                                activity,
                                                o.optString("team")
                                                        + " • "
                                                        + o.optString("ident")
                                                        + " — "
                                                        + (ej
                                                                ? "🚨 2ND UNS: MANDATORY EJECTION"
                                                                : "⚠ 1ST UNS (1 Away From Ejection)"),
                                                13.0f,
                                                ej ? CRIMSON : GOLD,
                                                true));
                                if (ej && isBayfl) {
                                    card.addView(spaceV(activity, 3));
                                    card.addView(
                                            makeLabel(
                                                    activity,
                                                    "BAYFL Bylaws Art. XV: Mandatory minimum next-game suspension & written board report.",
                                                    11.5f,
                                                    Color.WHITE,
                                                    false));
                                }
                                body.addView(card);
                                body.addView(spaceV(activity, 5));
                            }
                        }

                        body.addView(spaceV(activity, 6));
                        body.addView(
                                makePillBtn(
                                        activity,
                                        "Reset Warnings & UNS (0)",
                                        0xFF1A2535,
                                        Color.WHITE,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                prefs.edit()
                                                        .putInt(KEY_AWAY_WARNS, 0)
                                                        .putInt(KEY_HOME_WARNS, 0)
                                                        .remove(KEY_UNS_JSON)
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
    // 5. STEP-BY-STEP OVERTIME SHOOTOUT & KANSAS-PLAN WIZARD
    // =========================================================================
    private static final String[][] OT_FORMATS = {
        {
            "NFHS / PIAA / BAYFL Playoff 10-Yd Kansas Plan",
            "10",
            "Coin-toss winner picks Offense/Defense or End of Field. Each team gets 4 downs from the 10-yd line (1st & Goal). 1 timeout per OT."
        },
        {
            "NCAA College Overtime (25-Yd -> 3OT 2-Pt Shootout)",
            "25",
            "1OT & 2OT start at 25-yd line (must go for 2 starting in 2OT). Starting in 3OT, teams run alternating single 2-point plays from the 3-yd line!"
        },
        {
            "Youth Flag Conversion Shootout (5-Yd / 10-Yd)",
            "5",
            "Alternating single-play conversion shootout: 1-pt from 5-yd line or 2-pt from 10-yd line until tie is broken."
        },
        {
            "NFL Modified Both-Possess Overtime",
            "35",
            "Timed OT period: both teams are guaranteed a possession opportunity unless opening kickoff results in a defensive safety."
        }
    };

    public static void showOvertimeShootoutWizardSheet(
            final Activity activity,
            final UiTheme theme,
            final GameState game,
            final ScoreboardSpotCallback callback) {
        final LinearLayout body = new LinearLayout(activity);
        final Dialog dlg =
                createSheet(
                        activity,
                        "Overtime & Kansas-Plan Wizard",
                        "Division-aware OT ball spotting & 3OT 2-point shootout rules",
                        body);

        int defIdx = 0;
        if (game.levelId != null) {
            if (game.levelId.contains("nfl")) defIdx = 3;
            else if (game.levelId.contains("college") || game.levelId.contains("ncaa")) defIdx = 1;
            else if (game.levelId.contains("flag")) defIdx = 2;
        }
        final int[] fmtIdx = {defIdx};
        final int[] otNum = {1};

        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        final String[] fmt = OT_FORMATS[fmtIdx[0]];
                        int rawSpot = Integer.parseInt(fmt[1]);
                        if (fmtIdx[0] == 1 && otNum[0] >= 3) rawSpot = 3;
                        final int spotYd = rawSpot;

                        body.addView(
                                makePillBtn(
                                        activity,
                                        fmt[0] + " ›",
                                        GOLD,
                                        GOLD_DARK_FG,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                fmtIdx[0] = (fmtIdx[0] + 1) % OT_FORMATS.length;
                                                rebuild[0].run();
                                            }
                                        }));
                        body.addView(spaceV(activity, 10));

                        LinearLayout pRow = new LinearLayout(activity);
                        pRow.setOrientation(LinearLayout.HORIZONTAL);
                        pRow.setGravity(Gravity.CENTER_VERTICAL);
                        pRow.addView(
                                makePillBtn(
                                        activity,
                                        "‹ Prev OT",
                                        0xFF1A2535,
                                        Color.WHITE,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                otNum[0] = Math.max(1, otNum[0] - 1);
                                                rebuild[0].run();
                                            }
                                        }));
                        TextView tvOt =
                                makeLabel(
                                        activity,
                                        "OT PERIOD #" + otNum[0] + " (@ " + spotYd + "-YD)",
                                        14.5f,
                                        EMERALD,
                                        true);
                        tvOt.setGravity(Gravity.CENTER);
                        pRow.addView(
                                tvOt,
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        pRow.addView(
                                makePillBtn(
                                        activity,
                                        "Next OT ›",
                                        0xFF1A2535,
                                        Color.WHITE,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                otNum[0]++;
                                                rebuild[0].run();
                                            }
                                        }));
                        body.addView(pRow);
                        body.addView(spaceV(activity, 10));

                        TextView tvRule = makeLabel(activity, fmt[2], 12.6f, Color.WHITE, false);
                        tvRule.setPadding(
                                dp(activity, 12),
                                dp(activity, 10),
                                dp(activity, 12),
                                dp(activity, 10));
                        tvRule.setBackground(
                                roundedBg(0xFF101926, 0x3338BDF8, dp(activity, 1), dp(activity, 13)));
                        body.addView(tvRule);
                        body.addView(spaceV(activity, 12));

                        body.addView(
                                makePillBtn(
                                        activity,
                                        "✓ Spot Scoreboard for OT #"
                                                + otNum[0]
                                                + " (1st Down @ "
                                                + spotYd
                                                + "-Yd)",
                                        EMERALD,
                                        GOLD_DARK_FG,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                int fLen = Math.max(40, game.fieldLength);
                                                int boardSpot =
                                                        "home".equals(game.possession)
                                                                ? spotYd
                                                                : Math.max(1, fLen - spotYd);
                                                int targetPeriod = game.totalPeriods + otNum[0];
                                                if (callback != null) {
                                                    callback.onApplyScoreboardSpot(
                                                            boardSpot,
                                                            1,
                                                            Math.min(10, spotYd),
                                                            targetPeriod);
                                                }
                                                Toast.makeText(
                                                                activity,
                                                                "Spotted OT #"
                                                                        + otNum[0]
                                                                        + " @ "
                                                                        + spotYd
                                                                        + "-yd line!",
                                                                Toast.LENGTH_SHORT)
                                                        .show();
                                                dlg.dismiss();
                                            }
                                        }));
                    }
                };
        rebuild[0].run();
        dlg.show();
    }

    // =========================================================================
    // 6. POSTGAME WHITE-HAT OFFICIAL'S GAME-REPORT EXPORTER
    // =========================================================================
    public static void showPostgameOfficialReportSheet(
            final Activity activity, final UiTheme theme, final GameState game) {
        final SharedPreferences prefs =
                activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        final LinearLayout body = new LinearLayout(activity);
        final Dialog dlg =
                createSheet(
                        activity,
                        "White-Hat Official Game Report",
                        "Formal assignor & league chapter postgame submission",
                        body);

        final int awayW = prefs.getInt(KEY_AWAY_WARNS, 0);
        final int homeW = prefs.getInt(KEY_HOME_WARNS, 0);
        JSONArray unsArr;
        try {
            String raw = prefs.getString(KEY_UNS_JSON, "");
            unsArr = (raw == null || raw.isEmpty()) ? new JSONArray() : new JSONArray(raw);
        } catch (Exception e) {
            unsArr = new JSONArray();
        }
        final int unsCount = unsArr.length();

        final EditText etRef =
                makeInput(
                        activity,
                        "Referee (White Hat) Name",
                        prefs.getString(KEY_REF_NAME, ""),
                        InputType.TYPE_CLASS_TEXT);
        final EditText etUmp =
                makeInput(
                        activity,
                        "Umpire (U) Name",
                        prefs.getString(KEY_UMP_NAME, ""),
                        InputType.TYPE_CLASS_TEXT);
        final EditText etWings =
                makeInput(
                        activity,
                        "HL / LJ / BJ Crew Names",
                        prefs.getString(KEY_WINGS_NAME, ""),
                        InputType.TYPE_CLASS_TEXT);
        final EditText etWx =
                makeInput(
                        activity,
                        "Weather / Lightning Delay Notes",
                        prefs.getString(KEY_WX_NOTES, "Clear / No weather delays"),
                        InputType.TYPE_CLASS_TEXT);
        final EditText etInc =
                makeInput(
                        activity,
                        "Disqualifications, Injuries or Rule Notes",
                        prefs.getString(KEY_INC_NOTES, "No ejections or protests filed."),
                        InputType.TYPE_CLASS_TEXT);

        body.addView(
                makeLabel(
                        activity,
                        game.awayName
                                + " "
                                + game.awayScore
                                + " — "
                                + game.homeScore
                                + " "
                                + game.homeName
                                + "  •  Warns: "
                                + awayW
                                + "/"
                                + homeW
                                + "  •  UNS: "
                                + unsCount,
                        13.2f,
                        EMERALD,
                        true));
        body.addView(spaceV(activity, 8));
        body.addView(etRef);
        body.addView(spaceV(activity, 6));
        body.addView(etUmp);
        body.addView(spaceV(activity, 6));
        body.addView(etWings);
        body.addView(spaceV(activity, 6));
        body.addView(etWx);
        body.addView(spaceV(activity, 6));
        body.addView(etInc);
        body.addView(spaceV(activity, 10));

        LinearLayout btns = new LinearLayout(activity);
        btns.setOrientation(LinearLayout.HORIZONTAL);
        btns.addView(
                makePillBtn(
                        activity,
                        "Share Formal Report",
                        GOLD,
                        GOLD_DARK_FG,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                String ref = etRef.getText().toString().trim();
                                String ump = etUmp.getText().toString().trim();
                                String wings = etWings.getText().toString().trim();
                                String wx = etWx.getText().toString().trim();
                                String inc = etInc.getText().toString().trim();
                                prefs.edit()
                                        .putString(KEY_REF_NAME, ref)
                                        .putString(KEY_UMP_NAME, ump)
                                        .putString(KEY_WINGS_NAME, wings)
                                        .putString(KEY_WX_NOTES, wx)
                                        .putString(KEY_INC_NOTES, inc)
                                        .apply();
                                FootballRulesEngine.LevelSpec lvl =
                                        FootballRulesEngine.getLevelById(game.levelId);
                                String rep =
                                        "OFFICIAL WHITE-HAT POSTGAME OFFICIATING REPORT\n"
                                                + "Date: "
                                                + todayIso()
                                                + "\nDivision: "
                                                + lvl.shortName
                                                + "\nFinal Score: "
                                                + game.awayName
                                                + " "
                                                + game.awayScore
                                                + " - "
                                                + game.homeScore
                                                + " "
                                                + game.homeName
                                                + "\nReferee (White Hat): "
                                                + (ref.isEmpty() ? "N/A" : ref)
                                                + " | Umpire: "
                                                + (ump.isEmpty() ? "N/A" : ump)
                                                + " | Crew: "
                                                + (wings.isEmpty() ? "N/A" : wings)
                                                + "\nSideline Warnings: "
                                                + game.awayName
                                                + "="
                                                + awayW
                                                + ", "
                                                + game.homeName
                                                + "="
                                                + homeW
                                                + "\nUNS Fouls Logged: "
                                                + unsCount
                                                + "\nWeather Delays: "
                                                + wx
                                                + "\nOfficial Notes: "
                                                + inc;
                                copyAndShareText(
                                        activity,
                                        "White-Hat Game Report",
                                        rep,
                                        "Share Official Game Report");
                            }
                        }),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        btns.addView(spaceH(activity, 8));
        btns.addView(
                makePillBtn(
                        activity,
                        "Export (.CSV)",
                        0xFF182A3E,
                        SKY,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                String csv =
                                        "Date,Away,Away_Score,Home,Home_Score,Referee,Umpire,Crew,Away_Warns,Home_Warns,UNS_Count,Weather,Incidents\n"
                                                + todayIso()
                                                + ",\""
                                                + game.awayName
                                                + "\","
                                                + game.awayScore
                                                + ",\""
                                                + game.homeName
                                                + "\","
                                                + game.homeScore
                                                + ",\""
                                                + etRef.getText().toString().trim()
                                                + "\",\""
                                                + etUmp.getText().toString().trim()
                                                + "\",\""
                                                + etWings.getText().toString().trim()
                                                + "\","
                                                + awayW
                                                + ","
                                                + homeW
                                                + ","
                                                + unsCount
                                                + ",\""
                                                + etWx.getText().toString().trim()
                                                + "\",\""
                                                + etInc.getText().toString().trim()
                                                + "\"\n";
                                copyAndShareText(
                                        activity,
                                        "Official Game Report CSV",
                                        csv,
                                        "Export Official Game Report CSV");
                            }
                        }),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.85f));
        body.addView(btns);
        dlg.show();
    }
}
