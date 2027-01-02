package com.sidelinefamily.football;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.ViewGroup;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Sideline Family — Waves 11 & 12 of 100 on Android 18 Beta • Google Pixel 10 Pro XL:
 * Wave 11 (Quarterback Progression & Read-Key Lab):
 *  1. Pre-Snap MOFC / MOFO (1-High vs 2-High) Box-Count Trainer Canvas
 *  2. RPO Conflict-Defender Key Simulator (EMOL / Apex LB -> Give, Pull, or Bubble)
 *  3. QB Release & Dropback Rhythm Metronome (1-Step 0.90s, 3-Step 1.25s, 5-Step 1.80s, PA 2.30s)
 *  4. Pass Placement 9-Zone Accuracy Chart (High/Mid/Low x Left/Mid/Right — starts at 0)
 *  5. Red-Zone Compressed-Window Decision Checklist (Fade, Smash, Stick, Boot)
 *
 * Wave 12 (Wide Receiver Route-Tree & Passing Concept Atlas):
 *  6. Interactive 0-9 Individual Route Tree Canvas (stem depth, break angle & cues)
 *  7. 2x2 & 3x1 Core Passing Concept Animator (Mesh, Flood, Four Verts, Y-Cross, Levels, Snag)
 *  8. Press-Release Footwork & Hand-Combat Drill Cards (Split, Speed, Diamond, Slide)
 *  9. WR Target-Share, Catch-in-Traffic & YAC Ledger (starts at 0 + .CSV)
 * 10. Scramble-Drill Rules Visual Guide (Near down, Deep over, RB flat canvas)
 */
public final class Wave33QbAndWrPassingLabSuite {

    private static final String PREFS = "sideline_w33_qb_wr_lab_v1";
    private static final String KEY_9ZONE_JSON = "qb_9zone_json";
    private static final String KEY_RHYTHM_JSON = "qb_rhythm_reps_json";
    private static final String KEY_RZ_JSON = "qb_rz_checks_json";
    private static final String KEY_RELEASE_JSON = "wr_release_reps_json";
    private static final String KEY_WR_LEDGER_JSON = "wr_yac_ledger_json";

    private static final int GOLD = 0xFFFCC934;
    private static final int DARK_FG = 0xFF09111C;
    private static final int EMERALD = 0xFF50E39A;
    private static final int SKY = 0xFF38BDF8;
    private static final int CORAL = 0xFFF87171;
    private static final int PURPLE = 0xFFC084FC;

    private Wave33QbAndWrPassingLabSuite() {}

    private static int dp(Context ctx, float v) {
        return UiTheme.dp(ctx, v);
    }

    private static UiTheme resolveTheme(Activity act) {
        if (act instanceof MainActivity) return ((MainActivity) act).getActiveUiTheme();
        return new UiTheme(true);
    }

    private static GradientDrawable rounded(int fill, int stroke, int strokePx, int radiusPx) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(fill);
        gd.setCornerRadius(radiusPx);
        if (strokePx > 0) gd.setStroke(strokePx, stroke);
        return gd;
    }

    private static LinearLayout makeCard(Context ctx) {
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(ctx, 14), dp(ctx, 12), dp(ctx, 14), dp(ctx, 12));
        card.setBackground(rounded(0xFF0E1724, 0x26FFFFFF, dp(ctx, 1), dp(ctx, 22)));
        return card;
    }

    private static TextView makeLabel(Context ctx, String txt, float sp, int color, boolean bold) {
        TextView tv = new TextView(ctx);
        tv.setText(txt);
        tv.setTextColor(color);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        tv.setTypeface(
                Typeface.create(
                        bold ? "sans-serif-medium" : "sans-serif",
                        bold ? Typeface.BOLD : Typeface.NORMAL));
        return tv;
    }

    private static TextView makePillBtn(
            Context ctx, String text, int bg, int fg, float sp, View.OnClickListener l) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextColor(fg);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        tv.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        tv.setGravity(Gravity.CENTER);
        tv.setMinimumHeight(dp(ctx, 38));
        tv.setPadding(dp(ctx, 12), dp(ctx, 8), dp(ctx, 12), dp(ctx, 8));
        tv.setBackground(rounded(bg, 0x2EFFFFFF, dp(ctx, 1), dp(ctx, 999)));
        if (l != null) {
            tv.setOnClickListener(l);
            UiTheme.attachSpringPress(tv);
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

    private static void shareCsv(Activity act, String title, String csv) {
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_SUBJECT, title);
        send.putExtra(Intent.EXTRA_TEXT, csv);
        act.startActivity(Intent.createChooser(send, title));
    }

    private static void drawTurf(Canvas c, int w, int h, float losY, Paint p, Paint dashP) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFF091B14);
        c.drawRoundRect(new RectF(0, 0, w, h), 28f, 28f, p);
        p.setColor(0x1FFFFFFF);
        p.setStrokeWidth(2f);
        for (int y = 28; y < h; y += 46) {
            c.drawLine(12, y, w - 12, y, p);
        }
        if (losY > 0) {
            dashP.setColor(SKY);
            c.drawLine(16, losY, w - 16, losY, dashP);
        }
    }

    private static void drawDot(
            Canvas c, float x, float y, String lbl, int bg, float r, Paint p, Paint tp) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(bg);
        c.drawCircle(x, y, r, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2.2f);
        p.setColor(0x77FFFFFF);
        c.drawCircle(x, y, r, p);
        tp.setColor(DARK_FG);
        c.drawText(lbl, x, y + tp.getTextSize() * 0.34f, tp);
    }

    private static void drawArrowLine(
            Canvas c, float x1, float y1, float x2, float y2, int col, float strokeW, Paint p) {
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(strokeW);
        p.setColor(col);
        c.drawLine(x1, y1, x2, y2, p);
        double ang = Math.atan2(y2 - y1, x2 - x1);
        float head = strokeW * 3.2f;
        Path path = new Path();
        path.moveTo(x2, y2);
        path.lineTo(
                (float) (x2 - head * Math.cos(ang - Math.PI / 6)),
                (float) (y2 - head * Math.sin(ang - Math.PI / 6)));
        path.lineTo(
                (float) (x2 - head * Math.cos(ang + Math.PI / 6)),
                (float) (y2 - head * Math.sin(ang + Math.PI / 6)));
        path.close();
        p.setStyle(Paint.Style.FILL);
        c.drawPath(path, p);
    }

    // =========================================================================
    // W11.1 — PRE-SNAP MOFC / MOFO (1-HIGH VS 2-HIGH) BOX-COUNT TRAINER CANVAS
    // =========================================================================
    private static final String[] SHELL_TITLES = {
        "Cover 1 Man (MOFC • 7-Box)",
        "Cover 3 Buzz (MOFC • 7-Box)",
        "Cover 2 Tampa (MOFO • 6-Box)",
        "Cover 4 Quarters (MOFO • 6-Box)",
        "Cover 0 Blitz (No Post • Hot!)"
    };
    private static final String[] SHELL_NOTES = {
        "MOFC (1-High Post Closed) • 7 Defenders in Box vs 5 OL -> Outnumbered in Run Box! Work RPO Slant/Bubble or Man-Beater Rubs.",
        "MOFC (1-High Post Closed) • Buzz safety drops into hook/curl -> Attack Seam-Bender, Curl-Flat, or 3-Level Flood.",
        "MOFO (2-High Middle Open) • Light 6-Man Box -> GREEN LIGHT Inside Zone/Duo! Pass game attacks deep middle hole or Smash.",
        "MOFO (2-High Middle Open) • Safeties read #2 vertical at 10-12 yds -> Run into 6-box or work underneath Mesh/Levels.",
        "NO POST SAFETY! Cover 0 All-Out Pressure -> Confirm protection slide & trigger immediate HOT Sight-Adjust!"
    };

    private static final class MofcCanvasView extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint dashP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG);
        int idx = 0;

        MofcCanvasView(Context ctx) {
            super(ctx);
            dashP.setStyle(Paint.Style.STROKE);
            dashP.setStrokeWidth(dp(ctx, 2));
            dashP.setPathEffect(new DashPathEffect(new float[] {14f, 10f}, 0f));
            tp.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
            tp.setTextAlign(Paint.Align.CENTER);
            tp.setTextSize(dp(ctx, 9.5f));
        }

        @Override
        protected void onDraw(Canvas c) {
            int w = getWidth();
            int h = getHeight();
            if (w <= 0 || h <= 0) return;
            float los = h * 0.64f;
            drawTurf(c, w, h, los, p, dashP);

            // Middle-of-field post box
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(dp(getContext(), 1.6f));
            p.setColor(idx <= 1 ? CORAL : idx <= 3 ? EMERALD : GOLD);
            c.drawRoundRect(new RectF(w * 0.38f, dp(getContext(), 10), w * 0.62f, h * 0.27f), 18f, 18f, p);

            // Tackle box highlight
            p.setColor(GOLD);
            c.drawRoundRect(new RectF(w * 0.28f, h * 0.35f, w * 0.72f, h * 0.61f), 18f, 18f, p);

            float r = dp(getContext(), 11);
            float[] olX = {0.42f, 0.46f, 0.50f, 0.54f, 0.58f};
            for (int i = 0; i < 5; i++) {
                drawDot(c, w * olX[i], los + dp(getContext(), 14), i == 2 ? "C" : "OL", SKY, r, p, tp);
            }
            drawDot(c, w * 0.50f, los + dp(getContext(), 44), "QB", GOLD, r, p, tp);
            drawDot(c, w * 0.42f, los + dp(getContext(), 46), "RB", EMERALD, r, p, tp);
            drawDot(c, w * 0.12f, los + dp(getContext(), 14), "X", SKY, r, p, tp);
            drawDot(c, w * 0.25f, los + dp(getContext(), 22), "H", SKY, r, p, tp);
            drawDot(c, w * 0.88f, los + dp(getContext(), 14), "Z", SKY, r, p, tp);

            // Safeties
            if (idx == 0 || idx == 1) {
                drawDot(c, w * 0.50f, h * 0.17f, "FS", PURPLE, r, p, tp);
            } else if (idx == 2 || idx == 3) {
                drawDot(c, w * 0.33f, h * 0.20f, "FS", PURPLE, r, p, tp);
                drawDot(c, w * 0.67f, h * 0.20f, "SS", PURPLE, r, p, tp);
            }

            // Box defenders
            float[][] box =
                    (idx == 2 || idx == 3)
                            ? new float[][] {
                                {0.35f, 0.55f}, {0.45f, 0.55f}, {0.55f, 0.55f}, {0.65f, 0.55f},
                                {0.44f, 0.43f}, {0.56f, 0.43f}
                            }
                            : new float[][] {
                                {0.33f, 0.55f}, {0.44f, 0.55f}, {0.55f, 0.55f}, {0.66f, 0.55f},
                                {0.40f, 0.43f}, {0.52f, 0.43f}, {0.64f, 0.43f}
                            };
            for (int i = 0; i < box.length; i++) {
                drawDot(c, w * box[i][0], h * box[i][1], i < 4 ? "DL" : "LB", CORAL, r, p, tp);
            }
            drawDot(c, w * 0.12f, h * 0.46f, "CB", 0xFFFB923C, r, p, tp);
            drawDot(c, w * 0.88f, h * 0.46f, "CB", 0xFFFB923C, r, p, tp);
        }
    }

    public static void showQbMofcTrainerDialog(final Activity activity) {
        LinearLayout body = new LinearLayout(activity);
        body.setOrientation(LinearLayout.VERTICAL);
        Dialog dlg =
                ProStudioUi.createPixel10Android18Sheet(
                        activity,
                        resolveTheme(activity),
                        "1-HIGH VS 2-HIGH • TACKLE-BOX ARITHMETIC",
                        "QB Pre-Snap MOFC / MOFO Lab",
                        body);

        final MofcCanvasView cv = new MofcCanvasView(activity);
        final TextView tvNote = makeLabel(activity, SHELL_NOTES[0], 12.5f, Color.WHITE, false);

        HorizontalScrollView hsv = new HorizontalScrollView(activity);
        hsv.setHorizontalScrollBarEnabled(false);
        final LinearLayout chips = new LinearLayout(activity);
        chips.setOrientation(LinearLayout.HORIZONTAL);
        final Runnable[] refreshChips = new Runnable[1];
        refreshChips[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        chips.removeAllViews();
                        for (int i = 0; i < SHELL_TITLES.length; i++) {
                            final int pick = i;
                            boolean sel = cv.idx == i;
                            chips.addView(
                                    makePillBtn(
                                            activity,
                                            SHELL_TITLES[i],
                                            sel ? GOLD : 0xFF162232,
                                            sel ? DARK_FG : Color.WHITE,
                                            11f,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    cv.idx = pick;
                                                    cv.invalidate();
                                                    tvNote.setText(SHELL_NOTES[pick]);
                                                    refreshChips[0].run();
                                                }
                                            }));
                            chips.addView(spaceH(activity, 6));
                        }
                    }
                };
        refreshChips[0].run();
        hsv.addView(chips);
        body.addView(hsv);
        body.addView(spaceV(activity, 8));
        body.addView(
                cv,
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, dp(activity, 215)));
        body.addView(spaceV(activity, 8));

        LinearLayout noteCard = makeCard(activity);
        noteCard.addView(makeLabel(activity, "QB PRE-SNAP PROGRESSION RULE", 10.5f, GOLD, true));
        noteCard.addView(spaceV(activity, 4));
        noteCard.addView(tvNote);
        body.addView(noteCard);
        dlg.show();
    }

    // =========================================================================
    // W11.2 — RPO CONFLICT-DEFENDER KEY SIMULATOR
    // =========================================================================
    private static final String[] RPO_MODES = {
        "EMOL Crashes -> PULL",
        "EMOL Sits -> GIVE",
        "Apex LB Triggers -> THROW RPO",
        "Apex Widens -> GIVE RUN"
    };
    private static final String[] RPO_CUES = {
        "DECISION: PULL & RUN C/D ALLEY — Unblocked backside DE/EMOL chases RB down the line; QB disconnects cleanly!",
        "DECISION: GIVE INSIDE ZONE — EMOL squeezes/sits flat on QB; ride soft belly & let RB hit frontside A/B crease.",
        "DECISION: PULL & FIRE NOW BUBBLE/GLANCE — Conflict Apex LB steps into run fit; snap quick throw into vacated grass!",
        "DECISION: GIVE RUN — Conflict Apex LB widens with #2 slot; 5 OL block 5 in the box with clean numbers!"
    };

    private static final class RpoCanvasView extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint dashP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG);
        int mode = 0;

        RpoCanvasView(Context ctx) {
            super(ctx);
            dashP.setStyle(Paint.Style.STROKE);
            dashP.setStrokeWidth(dp(ctx, 2));
            dashP.setPathEffect(new DashPathEffect(new float[] {14f, 10f}, 0f));
            tp.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
            tp.setTextAlign(Paint.Align.CENTER);
            tp.setTextSize(dp(ctx, 9.5f));
        }

        @Override
        protected void onDraw(Canvas c) {
            int w = getWidth();
            int h = getHeight();
            float los = h * 0.56f;
            drawTurf(c, w, h, los, p, dashP);
            float r = dp(getContext(), 11.5f);
            float[] ol = {0.38f, 0.44f, 0.50f, 0.56f, 0.62f};
            for (int i = 0; i < 5; i++) {
                drawDot(c, w * ol[i], los + dp(getContext(), 14), i == 2 ? "C" : "OL", SKY, r, p, tp);
            }
            drawDot(c, w * 0.50f, los + dp(getContext(), 48), "QB", GOLD, r, p, tp);
            drawDot(c, w * 0.42f, los + dp(getContext(), 48), "RB", EMERALD, r, p, tp);
            drawDot(c, w * 0.78f, los + dp(getContext(), 20), "#2", SKY, r, p, tp);
            drawDot(c, w * 0.90f, los + dp(getContext(), 14), "#1", SKY, r, p, tp);

            drawDot(c, w * 0.67f, los - dp(getContext(), 14), "KEY", CORAL, r, p, tp);
            drawDot(c, w * 0.75f, los - dp(getContext(), 48), "APX", 0xFFFB923C, r, p, tp);

            float sw = dp(getContext(), 3f);
            if (mode == 0) {
                drawArrowLine(c, w * 0.67f, los - dp(getContext(), 14), w * 0.55f, los + dp(getContext(), 14), CORAL, sw, p);
                drawArrowLine(c, w * 0.50f, los + dp(getContext(), 48), w * 0.74f, los - dp(getContext(), 34), GOLD, sw, p);
            } else if (mode == 1 || mode == 3) {
                drawArrowLine(c, w * 0.42f, los + dp(getContext(), 40), w * 0.49f, los - dp(getContext(), 44), EMERALD, sw, p);
            } else {
                drawArrowLine(c, w * 0.75f, los - dp(getContext(), 48), w * 0.62f, los - dp(getContext(), 16), CORAL, sw, p);
                drawArrowLine(c, w * 0.50f, los + dp(getContext(), 48), w * 0.86f, los + dp(getContext(), 22), SKY, sw, p);
            }
        }
    }

    public static void showRpoKeySimulatorDialog(final Activity activity) {
        LinearLayout body = new LinearLayout(activity);
        body.setOrientation(LinearLayout.VERTICAL);
        Dialog dlg =
                ProStudioUi.createPixel10Android18Sheet(
                        activity,
                        resolveTheme(activity),
                        "1ST-LEVEL EMOL & 2ND-LEVEL APEX CONFLICT KEY",
                        "RPO Conflict-Defender Simulator",
                        body);

        final RpoCanvasView cv = new RpoCanvasView(activity);
        final TextView tvCue = makeLabel(activity, RPO_CUES[0], 12.5f, EMERALD, true);

        HorizontalScrollView hsv = new HorizontalScrollView(activity);
        hsv.setHorizontalScrollBarEnabled(false);
        final LinearLayout row = new LinearLayout(activity);
        row.setOrientation(LinearLayout.HORIZONTAL);
        final Runnable[] refresh = new Runnable[1];
        refresh[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        row.removeAllViews();
                        for (int i = 0; i < RPO_MODES.length; i++) {
                            final int pick = i;
                            boolean sel = cv.mode == i;
                            row.addView(
                                    makePillBtn(
                                            activity,
                                            RPO_MODES[i],
                                            sel ? GOLD : 0xFF162232,
                                            sel ? DARK_FG : Color.WHITE,
                                            11f,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    cv.mode = pick;
                                                    cv.invalidate();
                                                    tvCue.setText(RPO_CUES[pick]);
                                                    refresh[0].run();
                                                }
                                            }));
                            row.addView(spaceH(activity, 6));
                        }
                    }
                };
        refresh[0].run();
        hsv.addView(row);
        body.addView(hsv);
        body.addView(spaceV(activity, 8));
        body.addView(
                cv,
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, dp(activity, 200)));
        body.addView(spaceV(activity, 8));
        LinearLayout card = makeCard(activity);
        card.addView(tvCue);
        body.addView(card);
        dlg.show();
    }

    // =========================================================================
    // W11.3 — QB RELEASE & DROPBACK RHYTHM METRONOME
    // =========================================================================
    private static final String[] DROP_NAMES = {
        "1-Step / RPO (0.90s)",
        "3-Step Quick (1.25s)",
        "5-Step Rhythm (1.80s)",
        "Play-Action (2.30s)",
        "7v7 4.00s Sack"
    };
    private static final float[] DROP_TARGETS = {0.90f, 1.25f, 1.80f, 2.30f, 4.00f};
    private static final float[] DROP_HITCH = {0.65f, 0.95f, 1.45f, 1.85f, 2.60f};

    public static void showQbDropbackMetronomeDialog(final Activity activity) {
        final SharedPreferences sp = activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        JSONArray tmp;
        try {
            tmp = new JSONArray(sp.getString(KEY_RHYTHM_JSON, "[]"));
        } catch (Exception e) {
            tmp = new JSONArray();
        }
        final JSONArray reps = tmp;

        final Handler handler = new Handler(Looper.getMainLooper());
        final int[] presetIdx = {1};
        final boolean[] running = {false};
        final long[] startMs = {0L};
        final boolean[] hitchBeeped = {false};
        final boolean[] targetBeeped = {false};

        final LinearLayout body = new LinearLayout(activity);
        body.setOrientation(LinearLayout.VERTICAL);
        final Dialog dlg =
                ProStudioUi.createPixel10Android18Sheet(
                        activity,
                        resolveTheme(activity),
                        "0.01S AUDIO & HAPTIC DROPBACK TIMER",
                        "QB Dropback Rhythm Metronome",
                        body);

        final TextView tvClock = makeLabel(activity, "0.00s", 42f, Color.WHITE, true);
        ProStudioUi.applyTabularDisplay(tvClock, 0.02f);
        tvClock.setGravity(Gravity.CENTER);

        final TextView tvPhase =
                makeLabel(
                        activity,
                        "Tap SNAP on ball snap, then BALL OUT on release",
                        12.5f,
                        0xFF94A3B8,
                        true);
        tvPhase.setGravity(Gravity.CENTER);

        final Runnable tickRunnable =
                new Runnable() {
                    @Override
                    public void run() {
                        if (!running[0]) return;
                        float sec = (SystemClock.elapsedRealtime() - startMs[0]) / 1000f;
                        tvClock.setText(String.format(Locale.US, "%.2fs", sec));
                        float hitch = DROP_HITCH[presetIdx[0]];
                        float tgt = DROP_TARGETS[presetIdx[0]];
                        if (!hitchBeeped[0] && sec >= hitch) {
                            hitchBeeped[0] = true;
                            tvClock.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
                            beepSafe(ToneGenerator.TONE_PROP_BEEP, 70);
                        }
                        if (!targetBeeped[0] && sec >= tgt) {
                            targetBeeped[0] = true;
                            tvClock.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                            beepSafe(ToneGenerator.TONE_PROP_ACK, 120);
                        }
                        if (sec < hitch) {
                            tvPhase.setTextColor(SKY);
                            tvPhase.setText("DROPBACK IN PROGRESS...");
                        } else if (sec <= tgt + 0.12f) {
                            tvPhase.setTextColor(EMERALD);
                            tvPhase.setText("PLANT & RIP IT — TARGET WINDOW!");
                        } else {
                            tvPhase.setTextColor(CORAL);
                            tvPhase.setText("PAST RHYTHM WINDOW — HITCH / ESCAPE!");
                        }
                        handler.postDelayed(this, 25L);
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

        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        HorizontalScrollView hsv = new HorizontalScrollView(activity);
                        hsv.setHorizontalScrollBarEnabled(false);
                        LinearLayout chips = new LinearLayout(activity);
                        chips.setOrientation(LinearLayout.HORIZONTAL);
                        for (int i = 0; i < DROP_NAMES.length; i++) {
                            final int pick = i;
                            boolean sel = presetIdx[0] == i;
                            chips.addView(
                                    makePillBtn(
                                            activity,
                                            DROP_NAMES[i],
                                            sel ? GOLD : 0xFF162232,
                                            sel ? DARK_FG : Color.WHITE,
                                            11f,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    running[0] = false;
                                                    handler.removeCallbacks(tickRunnable);
                                                    presetIdx[0] = pick;
                                                    tvClock.setText("0.00s");
                                                    rebuild[0].run();
                                                }
                                            }));
                            chips.addView(spaceH(activity, 6));
                        }
                        hsv.addView(chips);
                        body.addView(hsv);
                        body.addView(spaceV(activity, 10));

                        LinearLayout clockCard = makeCard(activity);
                        clockCard.setGravity(Gravity.CENTER_HORIZONTAL);
                        if (tvClock.getParent() != null)
                            ((ViewGroup) tvClock.getParent()).removeView(tvClock);
                        if (tvPhase.getParent() != null)
                            ((ViewGroup) tvPhase.getParent()).removeView(tvPhase);
                        clockCard.addView(
                                makeLabel(
                                        activity,
                                        "TARGET: "
                                                + String.format(
                                                        Locale.US,
                                                        "%.2fs",
                                                        DROP_TARGETS[presetIdx[0]])
                                                + "  •  PLANT CUE: "
                                                + String.format(
                                                        Locale.US,
                                                        "%.2fs",
                                                        DROP_HITCH[presetIdx[0]]),
                                        10.5f,
                                        SKY,
                                        true));
                        clockCard.addView(spaceV(activity, 6));
                        clockCard.addView(tvClock);
                        clockCard.addView(spaceV(activity, 4));
                        clockCard.addView(tvPhase);
                        clockCard.addView(spaceV(activity, 10));

                        clockCard.addView(
                                makePillBtn(
                                        activity,
                                        running[0]
                                                ? "BALL OUT! (Log Release Time)"
                                                : "SNAP! (Start Dropback)",
                                        running[0] ? EMERALD : GOLD,
                                        DARK_FG,
                                        13f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                if (!running[0]) {
                                                    running[0] = true;
                                                    hitchBeeped[0] = false;
                                                    targetBeeped[0] = false;
                                                    startMs[0] = SystemClock.elapsedRealtime();
                                                    beepSafe(ToneGenerator.TONE_PROP_BEEP, 60);
                                                    rebuild[0].run();
                                                    handler.post(tickRunnable);
                                                } else {
                                                    float sec =
                                                            (SystemClock.elapsedRealtime()
                                                                            - startMs[0])
                                                                    / 1000f;
                                                    running[0] = false;
                                                    handler.removeCallbacks(tickRunnable);
                                                    tvClock.setText(
                                                            String.format(Locale.US, "%.2fs", sec));
                                                    try {
                                                        JSONObject o = new JSONObject();
                                                        o.put("preset", DROP_NAMES[presetIdx[0]]);
                                                        o.put(
                                                                "sec",
                                                                String.format(
                                                                        Locale.US, "%.2f", sec));
                                                        o.put(
                                                                "onTime",
                                                                sec
                                                                        <= DROP_TARGETS[
                                                                                        presetIdx[
                                                                                                0]]
                                                                                + 0.08f);
                                                        reps.put(o);
                                                        sp.edit()
                                                                .putString(
                                                                        KEY_RHYTHM_JSON,
                                                                        reps.toString())
                                                                .apply();
                                                    } catch (Exception ignored) {
                                                    }
                                                    rebuild[0].run();
                                                }
                                            }
                                        }));
                        body.addView(clockCard);
                        body.addView(spaceV(activity, 8));

                        LinearLayout logCard = makeCard(activity);
                        logCard.addView(
                                makeLabel(
                                        activity,
                                        "RECENT RELEASE REPS (" + reps.length() + " LOGGED)",
                                        10.5f,
                                        GOLD,
                                        true));
                        logCard.addView(spaceV(activity, 6));
                        if (reps.length() == 0) {
                            logCard.addView(
                                    makeLabel(
                                            activity,
                                            "0 reps logged yet — starts strictly at 0.",
                                            12f,
                                            0xFF64748B,
                                            false));
                        } else {
                            int start = Math.max(0, reps.length() - 5);
                            for (int i = reps.length() - 1; i >= start; i--) {
                                JSONObject r = reps.optJSONObject(i);
                                if (r == null) continue;
                                boolean ok = r.optBoolean("onTime", false);
                                logCard.addView(
                                        makeLabel(
                                                activity,
                                                r.optString("preset")
                                                        + "  →  "
                                                        + r.optString("sec")
                                                        + "s ("
                                                        + (ok ? "On-Time ✓" : "Late")
                                                        + ")",
                                                12f,
                                                ok ? EMERALD : CORAL,
                                                true));
                            }
                        }
                        body.addView(logCard);
                    }
                };
        rebuild[0].run();
        dlg.show();
    }

    private static void beepSafe(int tone, int durMs) {
        try {
            final ToneGenerator tg = new ToneGenerator(AudioManager.STREAM_MUSIC, 75);
            tg.startTone(tone, durMs);
            new Handler(Looper.getMainLooper())
                    .postDelayed(
                            new Runnable() {
                                @Override
                                public void run() {
                                    try {
                                        tg.release();
                                    } catch (Exception ignored) {
                                    }
                                }
                            },
                            durMs + 60L);
        } catch (Exception ignored) {
        }
    }

    // =========================================================================
    // W11.4 — PASS PLACEMENT 9-ZONE ACCURACY CHART
    // =========================================================================
    private static final String[] ZONES_9 = {
        "High-Left", "High-Mid", "High-Right",
        "Lead-Left", "Numbers", "Lead-Right",
        "Low-Left", "Low-Mid", "Low-Right"
    };

    public static void showQbNineZoneChartDialog(final Activity activity) {
        final SharedPreferences sp = activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        JSONObject tmp;
        try {
            tmp = new JSONObject(sp.getString(KEY_9ZONE_JSON, "{}"));
        } catch (Exception e) {
            tmp = new JSONObject();
        }
        final JSONObject store = tmp;
        final int[] mode = {0}; // 0=comp, 1=drop, 2=inc

        final LinearLayout body = new LinearLayout(activity);
        body.setOrientation(LinearLayout.VERTICAL);
        final Dialog dlg =
                ProStudioUi.createPixel10Android18Sheet(
                        activity,
                        resolveTheme(activity),
                        "3×3 STRIKE GRID • COMPLETIONS, DROPS & MISSES (0 BASELINE)",
                        "QB 9-Zone Pass Placement Chart",
                        body);

        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        int tComp = 0, tDrop = 0, tInc = 0;
                        for (int i = 0; i < 9; i++) {
                            JSONObject z = store.optJSONObject("z" + i);
                            if (z != null) {
                                tComp += z.optInt("comp", 0);
                                tDrop += z.optInt("drop", 0);
                                tInc += z.optInt("inc", 0);
                            }
                        }
                        int tAtt = tComp + tDrop + tInc;
                        String pct =
                                tAtt > 0
                                        ? String.format(Locale.US, "%.1f%%", (tComp * 100f) / tAtt)
                                        : "0.0%";
                        String adj =
                                tAtt > 0
                                        ? String.format(
                                                Locale.US,
                                                "%.1f%%",
                                                ((tComp + tDrop) * 100f) / tAtt)
                                        : "0.0%";

                        LinearLayout sum = makeCard(activity);
                        sum.addView(
                                makeLabel(
                                        activity,
                                        "COMPLETIONS: "
                                                + tComp
                                                + "/"
                                                + tAtt
                                                + " ("
                                                + pct
                                                + ")  •  ON-TARGET: "
                                                + adj,
                                        12.5f,
                                        EMERALD,
                                        true));
                        body.addView(sum);
                        body.addView(spaceV(activity, 8));

                        LinearLayout mRow = new LinearLayout(activity);
                        mRow.setOrientation(LinearLayout.HORIZONTAL);
                        String[] mLbl = {"+ Comp", "+ WR Drop", "+ Miss"};
                        int[] mCol = {EMERALD, GOLD, CORAL};
                        for (int m = 0; m < 3; m++) {
                            final int pick = m;
                            boolean sel = mode[0] == m;
                            mRow.addView(
                                    makePillBtn(
                                            activity,
                                            mLbl[m],
                                            sel ? mCol[m] : 0xFF162232,
                                            sel ? DARK_FG : Color.WHITE,
                                            11.5f,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    mode[0] = pick;
                                                    rebuild[0].run();
                                                }
                                            }),
                                    new LinearLayout.LayoutParams(
                                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                            if (m < 2) mRow.addView(spaceH(activity, 6));
                        }
                        body.addView(mRow);
                        body.addView(spaceV(activity, 8));

                        for (int r = 0; r < 3; r++) {
                            LinearLayout row = new LinearLayout(activity);
                            row.setOrientation(LinearLayout.HORIZONTAL);
                            for (int col = 0; col < 3; col++) {
                                final int idx = r * 3 + col;
                                JSONObject z = store.optJSONObject("z" + idx);
                                int cVal = z != null ? z.optInt("comp", 0) : 0;
                                int dVal = z != null ? z.optInt("drop", 0) : 0;
                                int iVal = z != null ? z.optInt("inc", 0) : 0;
                                int att = cVal + dVal + iVal;
                                TextView cell =
                                        makePillBtn(
                                                activity,
                                                ZONES_9[idx]
                                                        + "\n"
                                                        + cVal
                                                        + "/"
                                                        + att
                                                        + (dVal > 0 ? " (" + dVal + "D)" : ""),
                                                0xFF132032,
                                                att > 0 ? EMERALD : 0xFFCBD5E1,
                                                11f,
                                                new View.OnClickListener() {
                                                    @Override
                                                    public void onClick(View v) {
                                                        try {
                                                            JSONObject zObj =
                                                                    store.optJSONObject("z" + idx);
                                                            if (zObj == null)
                                                                zObj = new JSONObject();
                                                            String k =
                                                                    mode[0] == 0
                                                                            ? "comp"
                                                                            : mode[0] == 1
                                                                                    ? "drop"
                                                                                    : "inc";
                                                            zObj.put(k, zObj.optInt(k, 0) + 1);
                                                            store.put("z" + idx, zObj);
                                                            sp.edit()
                                                                    .putString(
                                                                            KEY_9ZONE_JSON,
                                                                            store.toString())
                                                                    .apply();
                                                            rebuild[0].run();
                                                        } catch (Exception ignored) {
                                                        }
                                                    }
                                                });
                                cell.setMinimumHeight(dp(activity, 58));
                                row.addView(
                                        cell,
                                        new LinearLayout.LayoutParams(
                                                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                                if (col < 2) row.addView(spaceH(activity, 6));
                            }
                            body.addView(row);
                            if (r < 2) body.addView(spaceV(activity, 6));
                        }
                        body.addView(spaceV(activity, 10));

                        LinearLayout btm = new LinearLayout(activity);
                        btm.setOrientation(LinearLayout.HORIZONTAL);
                        btm.addView(
                                makePillBtn(
                                        activity,
                                        "Share 9-Zone .CSV",
                                        SKY,
                                        DARK_FG,
                                        12f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                StringBuilder sb =
                                                        new StringBuilder(
                                                                "Zone,Completions,Drops,Misses,Total\n");
                                                for (int i = 0; i < 9; i++) {
                                                    JSONObject z = store.optJSONObject("z" + i);
                                                    int c1 = z != null ? z.optInt("comp", 0) : 0;
                                                    int d1 = z != null ? z.optInt("drop", 0) : 0;
                                                    int i1 = z != null ? z.optInt("inc", 0) : 0;
                                                    sb.append(ZONES_9[i])
                                                            .append(",")
                                                            .append(c1)
                                                            .append(",")
                                                            .append(d1)
                                                            .append(",")
                                                            .append(i1)
                                                            .append(",")
                                                            .append(c1 + d1 + i1)
                                                            .append("\n");
                                                }
                                                shareCsv(
                                                        activity,
                                                        "QB 9-Zone Accuracy CSV",
                                                        sb.toString());
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        btm.addView(spaceH(activity, 8));
                        btm.addView(
                                makePillBtn(
                                        activity,
                                        "Reset 0",
                                        0xFF2B161E,
                                        CORAL,
                                        12f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                for (int i = 0; i < 9; i++) store.remove("z" + i);
                                                sp.edit().remove(KEY_9ZONE_JSON).apply();
                                                rebuild[0].run();
                                            }
                                        }));
                        body.addView(btm);
                    }
                };
        rebuild[0].run();
        dlg.show();
    }

    // =========================================================================
    // W11.5 — RED-ZONE COMPRESSED-WINDOW DECISION CHECKLIST
    // =========================================================================
    private static final String[][] RZ_ITEMS = {
        {"rz0", "Fade / Back-Shoulder (+8 & In): Confirm 1-on-1 outside; our guy or nobody out back pylon."},
        {"rz1", "Smash High-Low (+18 to +6): Read flat CB sink vs squat -> Hitch on numbers or layered Corner."},
        {"rz2", "3-Way Stick (+12 to +4): Pre-snap Fade alert -> Y-Stick at 5 yds -> RB Shoot-Flat (0 sacks!)."},
        {"rz3", "Naked Bootleg Flood: Hard run sell -> Front Pylon Flat -> Over Crosser -> Safe throw past pylon."}
    };

    public static void showRedZoneChecklistDialog(final Activity activity) {
        final SharedPreferences sp = activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        JSONObject tmp;
        try {
            tmp = new JSONObject(sp.getString(KEY_RZ_JSON, "{}"));
        } catch (Exception e) {
            tmp = new JSONObject();
        }
        final JSONObject store = tmp;

        final LinearLayout body = new LinearLayout(activity);
        body.setOrientation(LinearLayout.VERTICAL);
        final Dialog dlg =
                ProStudioUi.createPixel10Android18Sheet(
                        activity,
                        resolveTheme(activity),
                        "FADE • SMASH • STICK • BOOTLEG BALL SECURITY",
                        "Red-Zone Compressed-Window Checklist",
                        body);

        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        LinearLayout card = makeCard(activity);
                        for (final String[] item : RZ_ITEMS) {
                            final boolean chk = store.optBoolean(item[0], false);
                            TextView btn =
                                    makePillBtn(
                                            activity,
                                            (chk ? "✓ " : "○ ") + item[1],
                                            chk ? 0xFF153126 : 0xFF121C2B,
                                            chk ? EMERALD : 0xFFE2E8F0,
                                            11.8f,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    try {
                                                        store.put(item[0], !chk);
                                                        sp.edit()
                                                                .putString(
                                                                        KEY_RZ_JSON,
                                                                        store.toString())
                                                                .apply();
                                                        rebuild[0].run();
                                                    } catch (Exception ignored) {
                                                    }
                                                }
                                            });
                            btn.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
                            card.addView(btn);
                            card.addView(spaceV(activity, 7));
                        }
                        body.addView(card);
                    }
                };
        rebuild[0].run();
        dlg.show();
    }

    // =========================================================================
    // W12.1 — INTERACTIVE 0-9 INDIVIDUAL WR ROUTE TREE CANVAS
    // =========================================================================
    private static final String[] ROUTE_TITLES = {
        "0 • Hitch (5 Yd)",
        "1 • Speed Flat (3 Yd)",
        "2 • Slant (3-Step 45°)",
        "3 • Comeback (14→12 Yd)",
        "4 • Curl (12→10 Yd)",
        "5 • Out (10-12 Yd)",
        "6 • Dig / In (12-15 Yd)",
        "7 • Corner (12+ Yd)",
        "8 • Post (12+ Yd)",
        "9 • Go / Fade (Vertical)"
    };
    private static final String[] ROUTE_CUES = {
        "Burst 5 yds off ball, violent 3-step hip sink, show chest numbers back to QB.",
        "Win outside leverage off snap, snap eyes around on step 2 toward flat.",
        "3 hard steps pushing vertical stem, stick outside foot at 45° & catch hands-first.",
        "Push vertical Go stem to 14 yds, snap down 45° outside toward sideline.",
        "Drive CB heels to 12 yds, drop hips & work back inside to 10 yds.",
        "Stack vertical stem, plant inside foot squarely at 10-12 yds & stay flat.",
        "Sell vertical 9-stem to 12-15 yds, square 90° break across hashes.",
        "Press inside stem to hold safety, nod & break 45° toward high pylon.",
        "Attack CB outside hip to 12 yds, stick outside foot & aim middle goal-post.",
        "Win 4-yd red-line corridor, stack defender & flash late hands."
    };
    private static final float[][][] ROUTE_PTS = {
        {{0.50f, 0.84f}, {0.50f, 0.62f}, {0.46f, 0.68f}},
        {{0.50f, 0.84f}, {0.50f, 0.74f}, {0.84f, 0.71f}},
        {{0.50f, 0.84f}, {0.50f, 0.68f}, {0.22f, 0.50f}},
        {{0.50f, 0.84f}, {0.50f, 0.34f}, {0.78f, 0.44f}},
        {{0.50f, 0.84f}, {0.50f, 0.40f}, {0.39f, 0.49f}},
        {{0.50f, 0.84f}, {0.50f, 0.44f}, {0.86f, 0.44f}},
        {{0.50f, 0.84f}, {0.50f, 0.38f}, {0.16f, 0.38f}},
        {{0.50f, 0.84f}, {0.47f, 0.44f}, {0.84f, 0.16f}},
        {{0.50f, 0.84f}, {0.53f, 0.44f}, {0.18f, 0.15f}},
        {{0.50f, 0.84f}, {0.50f, 0.13f}}
    };

    private static final class RouteTreeCanvasView extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint dashP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG);
        int routeIdx = 8;

        RouteTreeCanvasView(Context ctx) {
            super(ctx);
            dashP.setStyle(Paint.Style.STROKE);
            dashP.setStrokeWidth(dp(ctx, 2));
            dashP.setPathEffect(new DashPathEffect(new float[] {14f, 10f}, 0f));
            tp.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
            tp.setTextAlign(Paint.Align.CENTER);
            tp.setTextSize(dp(ctx, 10f));
        }

        @Override
        protected void onDraw(Canvas c) {
            int w = getWidth();
            int h = getHeight();
            drawTurf(c, w, h, h * 0.84f, p, dashP);

            for (int i = 0; i < ROUTE_PTS.length; i++) {
                if (i == routeIdx) continue;
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(dp(getContext(), 1.5f));
                p.setColor(0x36FFFFFF);
                float[][] pts = ROUTE_PTS[i];
                for (int k = 0; k < pts.length - 1; k++) {
                    c.drawLine(w * pts[k][0], h * pts[k][1], w * pts[k + 1][0], h * pts[k + 1][1], p);
                }
                float[] last = pts[pts.length - 1];
                tp.setColor(0x88FFFFFF);
                c.drawText(String.valueOf(i), w * last[0], h * last[1] - 6f, tp);
            }

            float[][] sel = ROUTE_PTS[routeIdx];
            for (int k = 0; k < sel.length - 1; k++) {
                if (k == sel.length - 2) {
                    drawArrowLine(
                            c,
                            w * sel[k][0],
                            h * sel[k][1],
                            w * sel[k + 1][0],
                            h * sel[k + 1][1],
                            GOLD,
                            dp(getContext(), 3.4f),
                            p);
                } else {
                    p.setStyle(Paint.Style.STROKE);
                    p.setStrokeWidth(dp(getContext(), 3.4f));
                    p.setColor(GOLD);
                    c.drawLine(w * sel[k][0], h * sel[k][1], w * sel[k + 1][0], h * sel[k + 1][1], p);
                }
            }
            drawDot(c, w * 0.50f, h * 0.84f, "WR", SKY, dp(getContext(), 12f), p, tp);
        }
    }

    public static void showWrRouteTreeDialog(final Activity activity) {
        LinearLayout body = new LinearLayout(activity);
        body.setOrientation(LinearLayout.VERTICAL);
        Dialog dlg =
                ProStudioUi.createPixel10Android18Sheet(
                        activity,
                        resolveTheme(activity),
                        "EVEN NUMBERS INSIDE • ODD NUMBERS OUTSIDE",
                        "Interactive 0–9 WR Route Tree",
                        body);

        final RouteTreeCanvasView cv = new RouteTreeCanvasView(activity);
        final TextView tvTitle = makeLabel(activity, ROUTE_TITLES[8], 14f, GOLD, true);
        final TextView tvCue = makeLabel(activity, ROUTE_CUES[8], 12.2f, Color.WHITE, false);

        HorizontalScrollView hsv = new HorizontalScrollView(activity);
        hsv.setHorizontalScrollBarEnabled(false);
        final LinearLayout row = new LinearLayout(activity);
        row.setOrientation(LinearLayout.HORIZONTAL);
        final Runnable[] refresh = new Runnable[1];
        refresh[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        row.removeAllViews();
                        for (int i = 0; i < 10; i++) {
                            final int pick = i;
                            boolean sel = cv.routeIdx == i;
                            row.addView(
                                    makePillBtn(
                                            activity,
                                            ROUTE_TITLES[i],
                                            sel ? GOLD : 0xFF162232,
                                            sel ? DARK_FG : Color.WHITE,
                                            11f,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    cv.routeIdx = pick;
                                                    cv.invalidate();
                                                    tvTitle.setText(ROUTE_TITLES[pick]);
                                                    tvCue.setText(ROUTE_CUES[pick]);
                                                    refresh[0].run();
                                                }
                                            }));
                            row.addView(spaceH(activity, 6));
                        }
                    }
                };
        refresh[0].run();
        hsv.addView(row);
        body.addView(hsv);
        body.addView(spaceV(activity, 8));
        body.addView(
                cv,
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, dp(activity, 220)));
        body.addView(spaceV(activity, 8));

        LinearLayout card = makeCard(activity);
        card.addView(tvTitle);
        card.addView(spaceV(activity, 4));
        card.addView(tvCue);
        body.addView(card);
        dlg.show();
    }

    // =========================================================================
    // W12.2 — 2x2 & 3x1 CORE PASSING CONCEPT ANIMATOR
    // =========================================================================
    private static final String[] CONCEPT_NAMES = {
        "Mesh (Rub + Wheel)",
        "Sail / 3-Level Flood",
        "Four Verts + Bender",
        "Air Raid Y-Cross",
        "High-Low Levels",
        "Triangle Snag / Spot"
    };
    private static final String[] CONCEPT_NOTES = {
        "1) RB Wheel Alert -> 2) Shallow Mesh Rub Crossers -> 3) Over-the-Ball Sit.",
        "3 Vertical Levels on Sideline (9-Go Clear + 12-Yd Intermediate Out + Quick Flat).",
        "Stretches Cover 3 single-high safety horizontally & splits Cover 2 middle hole.",
        "1) Outside Go Alert -> 2) Y-Cross climbing 18-22 yds across field -> 3) Backside Dig/Flat.",
        "Puts Mike LB in depth conflict: 12-Yd Dig stacked directly behind 5-Yd In-routes.",
        "Triangle stretch: Z-Snag settles on inside hip, Y runs 7-Corner, RB widens to Flat."
    };

    private static final float[][][][] CONCEPT_PATHS = {
        {
            {{0.14f, 0.78f}, {0.26f, 0.63f}, {0.76f, 0.63f}},
            {{0.86f, 0.78f}, {0.74f, 0.66f}, {0.24f, 0.66f}},
            {{0.28f, 0.80f}, {0.34f, 0.44f}, {0.16f, 0.22f}},
            {{0.44f, 0.88f}, {0.80f, 0.80f}, {0.90f, 0.24f}}
        },
        {
            {{0.88f, 0.78f}, {0.88f, 0.14f}},
            {{0.72f, 0.78f}, {0.72f, 0.42f}, {0.92f, 0.42f}},
            {{0.60f, 0.80f}, {0.90f, 0.68f}},
            {{0.14f, 0.78f}, {0.14f, 0.46f}, {0.38f, 0.46f}}
        },
        {
            {{0.12f, 0.78f}, {0.12f, 0.14f}},
            {{0.32f, 0.80f}, {0.32f, 0.16f}},
            {{0.68f, 0.80f}, {0.68f, 0.44f}, {0.48f, 0.16f}},
            {{0.88f, 0.78f}, {0.88f, 0.14f}}
        },
        {
            {{0.88f, 0.78f}, {0.88f, 0.16f}},
            {{0.68f, 0.80f}, {0.62f, 0.56f}, {0.16f, 0.34f}},
            {{0.14f, 0.78f}, {0.14f, 0.42f}, {0.46f, 0.42f}},
            {{0.56f, 0.88f}, {0.86f, 0.72f}}
        },
        {
            {{0.14f, 0.78f}, {0.14f, 0.38f}, {0.58f, 0.38f}},
            {{0.30f, 0.80f}, {0.30f, 0.62f}, {0.62f, 0.62f}},
            {{0.86f, 0.78f}, {0.86f, 0.44f}, {0.76f, 0.50f}}
        },
        {
            {{0.86f, 0.78f}, {0.72f, 0.62f}},
            {{0.68f, 0.80f}, {0.68f, 0.48f}, {0.90f, 0.20f}},
            {{0.54f, 0.88f}, {0.92f, 0.70f}}
        }
    };

    private static final class ConceptCanvasView extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint dashP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG);
        int conceptIdx = 0;
        float progress = 1f;

        ConceptCanvasView(Context ctx) {
            super(ctx);
            dashP.setStyle(Paint.Style.STROKE);
            dashP.setStrokeWidth(dp(ctx, 2));
            dashP.setPathEffect(new DashPathEffect(new float[] {14f, 10f}, 0f));
            tp.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
            tp.setTextAlign(Paint.Align.CENTER);
            tp.setTextSize(dp(ctx, 9.5f));
        }

        @Override
        protected void onDraw(Canvas c) {
            int w = getWidth();
            int h = getHeight();
            drawTurf(c, w, h, h * 0.78f, p, dashP);
            drawDot(c, w * 0.50f, h * 0.88f, "QB", GOLD, dp(getContext(), 11.5f), p, tp);

            int[] cols = {GOLD, EMERALD, SKY, PURPLE};
            String[] lbls = {"1", "2", "3", "4"};
            float[][][] routes = CONCEPT_PATHS[conceptIdx];
            for (int r = 0; r < routes.length; r++) {
                float[][] pts = routes[r];
                float total = 0f;
                for (int i = 0; i < pts.length - 1; i++) {
                    total +=
                            (float)
                                    Math.hypot(
                                            pts[i + 1][0] - pts[i][0],
                                            pts[i + 1][1] - pts[i][1]);
                }
                float rem = total * Math.max(0.08f, progress);
                float hx = pts[0][0], hy = pts[0][1];
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(dp(getContext(), 3f));
                p.setColor(cols[r % cols.length]);
                for (int i = 0; i < pts.length - 1; i++) {
                    float seg =
                            (float)
                                    Math.hypot(
                                            pts[i + 1][0] - pts[i][0],
                                            pts[i + 1][1] - pts[i][1]);
                    if (rem >= seg) {
                        c.drawLine(
                                w * pts[i][0],
                                h * pts[i][1],
                                w * pts[i + 1][0],
                                h * pts[i + 1][1],
                                p);
                        hx = pts[i + 1][0];
                        hy = pts[i + 1][1];
                        rem -= seg;
                    } else {
                        float f = seg > 0 ? rem / seg : 0f;
                        hx = pts[i][0] + (pts[i + 1][0] - pts[i][0]) * f;
                        hy = pts[i][1] + (pts[i + 1][1] - pts[i][1]) * f;
                        c.drawLine(w * pts[i][0], h * pts[i][1], w * hx, h * hy, p);
                        break;
                    }
                }
                drawDot(
                        c,
                        w * hx,
                        h * hy,
                        lbls[r % lbls.length],
                        cols[r % cols.length],
                        dp(getContext(), 11f),
                        p,
                        tp);
            }
        }
    }

    public static void showPassingConceptAnimatorDialog(final Activity activity) {
        final Handler handler = new Handler(Looper.getMainLooper());
        final LinearLayout body = new LinearLayout(activity);
        body.setOrientation(LinearLayout.VERTICAL);
        final Dialog dlg =
                ProStudioUi.createPixel10Android18Sheet(
                        activity,
                        resolveTheme(activity),
                        "MESH • FLOOD • FOUR VERTS • Y-CROSS • LEVELS • SNAG",
                        "Core Passing Concept Animator",
                        body);

        final ConceptCanvasView cv = new ConceptCanvasView(activity);
        final TextView tvNote = makeLabel(activity, CONCEPT_NOTES[0], 12.2f, Color.WHITE, false);
        final SeekBar scrub = new SeekBar(activity);
        scrub.setMax(100);
        scrub.setProgress(100);

        final Runnable animTick =
                new Runnable() {
                    @Override
                    public void run() {
                        cv.progress += 0.04f;
                        if (cv.progress >= 1f) {
                            cv.progress = 1f;
                            scrub.setProgress(100);
                            cv.invalidate();
                            return;
                        }
                        scrub.setProgress(Math.round(cv.progress * 100f));
                        cv.invalidate();
                        handler.postDelayed(this, 40L);
                    }
                };

        dlg.setOnDismissListener(
                new DialogInterface.OnDismissListener() {
                    @Override
                    public void onDismiss(DialogInterface dialog) {
                        handler.removeCallbacks(animTick);
                    }
                });

        scrub.setOnSeekBarChangeListener(
                new SeekBar.OnSeekBarChangeListener() {
                    @Override
                    public void onProgressChanged(SeekBar seekBar, int p, boolean fromUser) {
                        if (fromUser) {
                            cv.progress = Math.max(0.08f, p / 100f);
                            cv.invalidate();
                        }
                    }

                    @Override
                    public void onStartTrackingTouch(SeekBar seekBar) {}

                    @Override
                    public void onStopTrackingTouch(SeekBar seekBar) {}
                });

        HorizontalScrollView hsv = new HorizontalScrollView(activity);
        hsv.setHorizontalScrollBarEnabled(false);
        final LinearLayout chips = new LinearLayout(activity);
        chips.setOrientation(LinearLayout.HORIZONTAL);
        final Runnable[] refresh = new Runnable[1];
        refresh[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        chips.removeAllViews();
                        for (int i = 0; i < CONCEPT_NAMES.length; i++) {
                            final int pick = i;
                            boolean sel = cv.conceptIdx == i;
                            chips.addView(
                                    makePillBtn(
                                            activity,
                                            CONCEPT_NAMES[i],
                                            sel ? GOLD : 0xFF162232,
                                            sel ? DARK_FG : Color.WHITE,
                                            11f,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    handler.removeCallbacks(animTick);
                                                    cv.conceptIdx = pick;
                                                    cv.progress = 1f;
                                                    scrub.setProgress(100);
                                                    cv.invalidate();
                                                    tvNote.setText(CONCEPT_NOTES[pick]);
                                                    refresh[0].run();
                                                }
                                            }));
                            chips.addView(spaceH(activity, 6));
                        }
                    }
                };
        refresh[0].run();
        hsv.addView(chips);
        body.addView(hsv);
        body.addView(spaceV(activity, 8));
        body.addView(
                cv,
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, dp(activity, 210)));
        body.addView(spaceV(activity, 8));

        LinearLayout ctrl = new LinearLayout(activity);
        ctrl.setOrientation(LinearLayout.HORIZONTAL);
        ctrl.setGravity(Gravity.CENTER_VERTICAL);
        ctrl.addView(
                makePillBtn(
                        activity,
                        "▶ Animate Snap",
                        EMERALD,
                        DARK_FG,
                        12f,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                handler.removeCallbacks(animTick);
                                cv.progress = 0.08f;
                                handler.post(animTick);
                            }
                        }));
        ctrl.addView(spaceH(activity, 8));
        ctrl.addView(
                scrub,
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        body.addView(ctrl);
        body.addView(spaceV(activity, 8));

        LinearLayout noteCard = makeCard(activity);
        noteCard.addView(makeLabel(activity, "QB PROGRESSION & COVERAGE READ", 10.5f, GOLD, true));
        noteCard.addView(spaceV(activity, 4));
        noteCard.addView(tvNote);
        body.addView(noteCard);
        dlg.show();
    }

    // =========================================================================
    // W12.3 — PRESS-RELEASE FOOTWORK & HAND-COMBAT DRILL CARDS
    // =========================================================================
    private static final String[][] RELEASE_DRILLS = {
        {
            "split",
            "Split Release + Wrist Chop",
            "Head-Up / Soft Press: Hop to power base, quick jab, chop jamming elbow & restack vertical stem."
        },
        {
            "speed",
            "Speed Release (Swat & Swim)",
            "Inside-Shade Press: Threaten outside edge immediately, swat CB outside wrist & swim clean over top."
        },
        {
            "diamond",
            "3-Step Outside Diamond (2-Slant)",
            "Inside Press on Slant: 3 hard 45° outside steps to open CB hips, plant outside foot & rip across face."
        },
        {
            "slide",
            "Patient Lateral Slide & Burst",
            "Catch-Technique CB: Lateral slide closing cushion square, then explode vertical + hand-wipe."
        }
    };

    public static void showWrPressReleaseDialog(final Activity activity) {
        final SharedPreferences sp = activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        JSONObject tmp;
        try {
            tmp = new JSONObject(sp.getString(KEY_RELEASE_JSON, "{}"));
        } catch (Exception e) {
            tmp = new JSONObject();
        }
        final JSONObject reps = tmp;

        final LinearLayout body = new LinearLayout(activity);
        body.setOrientation(LinearLayout.VERTICAL);
        final Dialog dlg =
                ProStudioUi.createPixel10Android18Sheet(
                        activity,
                        resolveTheme(activity),
                        "SPLIT • SPEED • DIAMOND • SLIDE (0 REPS BASELINE)",
                        "WR Press-Release & Hand-Combat Drills",
                        body);

        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        for (final String[] d : RELEASE_DRILLS) {
                            final int cnt = reps.optInt(d[0], 0);
                            LinearLayout card = makeCard(activity);
                            LinearLayout hdr = new LinearLayout(activity);
                            hdr.setOrientation(LinearLayout.HORIZONTAL);
                            hdr.setGravity(Gravity.CENTER_VERTICAL);
                            hdr.addView(
                                    makeLabel(activity, d[1], 13f, GOLD, true),
                                    new LinearLayout.LayoutParams(
                                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                            hdr.addView(
                                    makePillBtn(
                                            activity,
                                            "+1 (" + cnt + " Reps)",
                                            EMERALD,
                                            DARK_FG,
                                            11.5f,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    try {
                                                        reps.put(d[0], cnt + 1);
                                                        sp.edit()
                                                                .putString(
                                                                        KEY_RELEASE_JSON,
                                                                        reps.toString())
                                                                .apply();
                                                        rebuild[0].run();
                                                    } catch (Exception ignored) {
                                                    }
                                                }
                                            }));
                            card.addView(hdr);
                            card.addView(spaceV(activity, 5));
                            card.addView(makeLabel(activity, d[2], 12f, 0xFFCBD5E1, false));
                            body.addView(card);
                            body.addView(spaceV(activity, 8));
                        }
                    }
                };
        rebuild[0].run();
        dlg.show();
    }

    // =========================================================================
    // W12.4 — WR TARGET-SHARE, CATCH-IN-TRAFFIC & YAC LEDGER
    // =========================================================================
    public static void showWrTargetYacLedgerDialog(
            final Activity activity, final List<GameState.RosterPlayer> roster) {
        final SharedPreferences sp = activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        JSONObject tmp;
        try {
            tmp = new JSONObject(sp.getString(KEY_WR_LEDGER_JSON, "{}"));
        } catch (Exception e) {
            tmp = new JSONObject();
        }
        final JSONObject store = tmp;
        final List<GameState.RosterPlayer> safeRoster =
                roster != null ? roster : Collections.<GameState.RosterPlayer>emptyList();

        final LinearLayout body = new LinearLayout(activity);
        body.setOrientation(LinearLayout.VERTICAL);
        final Dialog dlg =
                ProStudioUi.createPixel10Android18Sheet(
                        activity,
                        resolveTheme(activity),
                        "TARGETS • CONTESTED CIT • DROPS • YAC (0 BASELINE)",
                        "WR Target-Share & YAC Ledger",
                        body);

        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        int teamTgt = 0;
                        for (GameState.RosterPlayer p : safeRoster) {
                            JSONObject o = store.optJSONObject(p.displayTag());
                            if (o != null) teamTgt += o.optInt("tgt", 0);
                        }

                        if (safeRoster.isEmpty()) {
                            LinearLayout empty = makeCard(activity);
                            empty.addView(
                                    makeLabel(
                                            activity,
                                            "0 receivers loaded. Add players in Rosters to track targets, CIT & YAC (all stats start at 0).",
                                            12.5f,
                                            0xFF94A3B8,
                                            false));
                            body.addView(empty);
                        } else {
                            for (final GameState.RosterPlayer p : safeRoster) {
                                final String k = p.displayTag();
                                JSONObject cur = store.optJSONObject(k);
                                if (cur == null) cur = new JSONObject();
                                final JSONObject st = cur;
                                int tgt = st.optInt("tgt", 0);
                                int rec = st.optInt("rec", 0);
                                int cit = st.optInt("cit", 0);
                                int drp = st.optInt("drop", 0);
                                int yac = st.optInt("yac", 0);
                                int share = teamTgt > 0 ? Math.round((tgt * 100f) / teamTgt) : 0;

                                LinearLayout card = makeCard(activity);
                                card.addView(
                                        makeLabel(
                                                activity,
                                                p.chipLabel()
                                                        + "  •  "
                                                        + rec
                                                        + "/"
                                                        + tgt
                                                        + " ("
                                                        + share
                                                        + "% Share • "
                                                        + yac
                                                        + " YAC)",
                                                12.5f,
                                                Color.WHITE,
                                                true));
                                card.addView(spaceV(activity, 6));
                                LinearLayout r1 = new LinearLayout(activity);
                                r1.setOrientation(LinearLayout.HORIZONTAL);
                                r1.addView(
                                        makePillBtn(
                                                activity,
                                                "+ Catch",
                                                EMERALD,
                                                DARK_FG,
                                                11f,
                                                new View.OnClickListener() {
                                                    @Override
                                                    public void onClick(View v) {
                                                        bumpWrStat(sp, store, k, st, "rec");
                                                        rebuild[0].run();
                                                    }
                                                }),
                                        new LinearLayout.LayoutParams(
                                                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                                r1.addView(spaceH(activity, 5));
                                r1.addView(
                                        makePillBtn(
                                                activity,
                                                "+ CIT (" + cit + ")",
                                                SKY,
                                                DARK_FG,
                                                11f,
                                                new View.OnClickListener() {
                                                    @Override
                                                    public void onClick(View v) {
                                                        bumpWrStat(sp, store, k, st, "cit");
                                                        rebuild[0].run();
                                                    }
                                                }),
                                        new LinearLayout.LayoutParams(
                                                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                                r1.addView(spaceH(activity, 5));
                                r1.addView(
                                        makePillBtn(
                                                activity,
                                                "+ Drop (" + drp + ")",
                                                CORAL,
                                                DARK_FG,
                                                11f,
                                                new View.OnClickListener() {
                                                    @Override
                                                    public void onClick(View v) {
                                                        bumpWrStat(sp, store, k, st, "drop");
                                                        rebuild[0].run();
                                                    }
                                                }),
                                        new LinearLayout.LayoutParams(
                                                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                                r1.addView(spaceH(activity, 5));
                                r1.addView(
                                        makePillBtn(
                                                activity,
                                                "+5 YAC",
                                                GOLD,
                                                DARK_FG,
                                                11f,
                                                new View.OnClickListener() {
                                                    @Override
                                                    public void onClick(View v) {
                                                        bumpWrStat(sp, store, k, st, "yac5");
                                                        rebuild[0].run();
                                                    }
                                                }),
                                        new LinearLayout.LayoutParams(
                                                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                                card.addView(r1);
                                body.addView(card);
                                body.addView(spaceV(activity, 8));
                            }
                        }

                        body.addView(
                                makePillBtn(
                                        activity,
                                        "Share WR Target & YAC .CSV",
                                        GOLD,
                                        DARK_FG,
                                        12.5f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                StringBuilder sb =
                                                        new StringBuilder(
                                                                "Player,Pos,Targets,Catches,CIT,Drops,YAC\n");
                                                for (GameState.RosterPlayer p : safeRoster) {
                                                    JSONObject o =
                                                            store.optJSONObject(p.displayTag());
                                                    sb.append(p.displayTag().replace(",", " "))
                                                            .append(",")
                                                            .append(p.position)
                                                            .append(",")
                                                            .append(o != null ? o.optInt("tgt", 0) : 0)
                                                            .append(",")
                                                            .append(o != null ? o.optInt("rec", 0) : 0)
                                                            .append(",")
                                                            .append(o != null ? o.optInt("cit", 0) : 0)
                                                            .append(",")
                                                            .append(o != null ? o.optInt("drop", 0) : 0)
                                                            .append(",")
                                                            .append(o != null ? o.optInt("yac", 0) : 0)
                                                            .append("\n");
                                                }
                                                shareCsv(
                                                        activity,
                                                        "WR Target & YAC CSV",
                                                        sb.toString());
                                            }
                                        }));
                    }
                };
        rebuild[0].run();
        dlg.show();
    }

    private static void bumpWrStat(
            SharedPreferences sp, JSONObject store, String key, JSONObject st, String act) {
        try {
            if ("rec".equals(act)) {
                st.put("tgt", st.optInt("tgt", 0) + 1);
                st.put("rec", st.optInt("rec", 0) + 1);
            } else if ("cit".equals(act)) {
                st.put("tgt", st.optInt("tgt", 0) + 1);
                st.put("rec", st.optInt("rec", 0) + 1);
                st.put("cit", st.optInt("cit", 0) + 1);
            } else if ("drop".equals(act)) {
                st.put("tgt", st.optInt("tgt", 0) + 1);
                st.put("drop", st.optInt("drop", 0) + 1);
            } else if ("yac5".equals(act)) {
                st.put("yac", st.optInt("yac", 0) + 5);
            }
            store.put(key, st);
            sp.edit().putString(KEY_WR_LEDGER_JSON, store.toString()).apply();
        } catch (Exception ignored) {
        }
    }

    // =========================================================================
    // W12.5 — SCRAMBLE-DRILL RULES VISUAL GUIDE
    // =========================================================================
    private static final class ScrambleCanvasView extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint dashP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG);
        boolean right = true;

        ScrambleCanvasView(Context ctx) {
            super(ctx);
            dashP.setStyle(Paint.Style.STROKE);
            dashP.setStrokeWidth(dp(ctx, 2));
            dashP.setPathEffect(new DashPathEffect(new float[] {14f, 10f}, 0f));
            tp.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
            tp.setTextAlign(Paint.Align.CENTER);
            tp.setTextSize(dp(ctx, 9.5f));
        }

        private float mx(float x) {
            return right ? x : (1f - x);
        }

        @Override
        protected void onDraw(Canvas c) {
            int w = getWidth();
            int h = getHeight();
            drawTurf(c, w, h, h * 0.72f, p, dashP);
            float r = dp(getContext(), 11.5f);
            float sw = dp(getContext(), 3f);

            drawDot(c, w * 0.50f, h * 0.84f, "QB", GOLD, r, p, tp);
            drawArrowLine(c, w * 0.50f, h * 0.84f, w * mx(0.78f), h * 0.82f, GOLD, sw, p);

            drawDot(c, w * mx(0.88f), h * 0.30f, "Z", EMERALD, r, p, tp);
            drawArrowLine(c, w * mx(0.88f), h * 0.30f, w * mx(0.88f), h * 0.58f, EMERALD, sw, p);

            drawDot(c, w * mx(0.68f), h * 0.44f, "H", GOLD, r, p, tp);
            drawArrowLine(c, w * mx(0.68f), h * 0.44f, w * mx(0.88f), h * 0.16f, GOLD, sw, p);

            drawDot(c, w * mx(0.18f), h * 0.36f, "X", SKY, r, p, tp);
            drawArrowLine(c, w * mx(0.18f), h * 0.36f, w * mx(0.62f), h * 0.36f, SKY, sw, p);

            drawDot(c, w * mx(0.56f), h * 0.78f, "RB", PURPLE, r, p, tp);
            drawArrowLine(c, w * mx(0.56f), h * 0.78f, w * mx(0.90f), h * 0.70f, PURPLE, sw, p);
        }
    }

    public static void showScrambleDrillGuideDialog(final Activity activity) {
        LinearLayout body = new LinearLayout(activity);
        body.setOrientation(LinearLayout.VERTICAL);
        Dialog dlg =
                ProStudioUi.createPixel10Android18Sheet(
                        activity,
                        resolveTheme(activity),
                        "NEAR DOWN • DEEP OVER • BACKSIDE ACROSS • RB FLAT",
                        "Scramble-Drill Rules Visual Guide",
                        body);

        final ScrambleCanvasView cv = new ScrambleCanvasView(activity);
        LinearLayout top = new LinearLayout(activity);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.addView(
                makePillBtn(
                        activity,
                        "← QB Flushes LEFT",
                        0xFF162232,
                        Color.WHITE,
                        12f,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                cv.right = false;
                                cv.invalidate();
                            }
                        }),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        top.addView(spaceH(activity, 8));
        top.addView(
                makePillBtn(
                        activity,
                        "QB Flushes RIGHT →",
                        GOLD,
                        DARK_FG,
                        12f,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                cv.right = true;
                                cv.invalidate();
                            }
                        }),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        body.addView(top);
        body.addView(spaceV(activity, 8));
        body.addView(
                cv,
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, dp(activity, 205)));
        body.addView(spaceV(activity, 8));

        LinearLayout rules = makeCard(activity);
        rules.addView(
                makeLabel(
                        activity,
                        "• Near Sideline WR (Green): Work DOWN straight back toward QB.",
                        12f,
                        EMERALD,
                        true));
        rules.addView(spaceV(activity, 4));
        rules.addView(
                makeLabel(
                        activity,
                        "• Slot / Intermediate WR (Gold): Climb DEEP OVER into pylon void.",
                        12f,
                        GOLD,
                        true));
        rules.addView(spaceV(activity, 4));
        rules.addView(
                makeLabel(
                        activity,
                        "• Backside X & RB: X crosses hashes at 15 yds; RB mirrors wide flat.",
                        12f,
                        SKY,
                        true));
        body.addView(rules);
        dlg.show();
    }
}
