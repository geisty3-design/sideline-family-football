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
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.ViewGroup;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import org.json.JSONObject;

/**
 * Sideline Family — Waves 13 & 14 of 100 on Android 18 Beta • Google Pixel 10 Pro XL:
 * Wave 13 (Offensive Line Slide Protection & Run-Blocking Lab):
 *  1. Pass-Protection Slide Call Board (Half-Slide, Full-Slide, Big-on-Big, Play-Action Max)
 *  2. Run-Scheme Blocking Assignment Canvas (Inside Zone, Outside Zone, Power, Counter GT, Pin-Pull)
 *  3. Blitz Pickup ID Trainer (Mike Declaration & Hot-Route Sight-Adjust Visualizer)
 *  4. Center-QB Cadence & Silent-Count Snap Discipline Timer (crowd-noise road prep)
 *  5. Unit Sacks-Allowed, Stuffed-Run & 2nd-Level Climb Efficiency Ledger (starts at 0 + .CSV)
 *
 * Wave 14 (Running Back Vision, Ball Security & Tight End Hybrid Lab):
 *  6. RB Track & Cutback Read Diagrammer (Frontside A/B -> Bang, Bend, or Bounce)
 *  7. 5-Points-of-Pressure Ball-Security & Fumble-Free Snap Counter (starts at 0 + .CSV)
 *  8. RB Pass-Pro Scan Sequence Trainer (Inside-Out: A-Gap -> B-Gap -> Edge Peel)
 *  9. Tight End Y / H / F Alignment Dictionary (In-Line, Wing, Sniffer, Slot, Nub)
 * 10. Yards-After-Contact & Broken-Tackle Effort Ledger (starts at 0 + .CSV)
 */
public final class Wave34OlineAndRbTeLabSuite {

    private static final String PREFS = "sideline_w34_ol_rb_te_v1";
    private static final String KEY_CADENCE_JSON = "ol_cadence_json";
    private static final String KEY_OL_LEDGER_JSON = "ol_trench_ledger_json";
    private static final String KEY_BALLSEC_JSON = "rb_ballsec_json";
    private static final String KEY_YACONTACT_JSON = "rb_yacontact_json";

    private static final int GOLD = 0xFFFCC934;
    private static final int DARK_FG = 0xFF09111C;
    private static final int EMERALD = 0xFF50E39A;
    private static final int SKY = 0xFF38BDF8;
    private static final int CORAL = 0xFFF87171;
    private static final int PURPLE = 0xFFC084FC;

    private Wave34OlineAndRbTeLabSuite() {}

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
        p.setColor(0x1EFFFFFF);
        p.setStrokeWidth(2f);
        for (int y = 26; y < h; y += 44) c.drawLine(12, y, w - 12, y, p);
        dashP.setColor(SKY);
        c.drawLine(16, losY, w - 16, losY, dashP);
    }

    private static void drawDot(
            Canvas c, float x, float y, String lbl, int bg, float r, Paint p, Paint tp) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(bg);
        c.drawCircle(x, y, r, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2f);
        p.setColor(0x77FFFFFF);
        c.drawCircle(x, y, r, p);
        tp.setColor(DARK_FG);
        c.drawText(lbl, x, y + tp.getTextSize() * 0.34f, tp);
    }

    private static void drawArrow(
            Canvas c, float x1, float y1, float x2, float y2, int col, float sw, Paint p) {
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(sw);
        p.setColor(col);
        c.drawLine(x1, y1, x2, y2, p);
        double ang = Math.atan2(y2 - y1, x2 - x1);
        float head = sw * 3.1f;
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
    // W13.1 — PASS-PROTECTION SLIDE CALL BOARD
    // =========================================================================
    private static final String[] PP_NAMES = {
        "Half-Slide Left (6-Man)",
        "Full-Slide Jet Left",
        "5-0 Big-on-Big (BOB)",
        "7-Man Play-Action Max"
    };
    private static final String[] PP_RULES = {
        "LT-LG-C Zone-Slide Left Gaps (A/B/C) • RG-RT Locked Man on 3T & DE • RB Scans Mike -> Edge Right.",
        "All 5 OL Slide Left One Full Gap • RB Steps Up Aggressively to Seal Backside Right C-Gap End!",
        "4 Down Linemen Locked Man by Guards/Tackles • Center + RB Dual-Read Mike & Will Inside-Out.",
        "Attached In-Line TE + Play-Fake RB Stay In -> 7-Hat Wall vs Heavy Edge & Safety Pressure."
    };

    private static final class PassProCanvasView extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint dashP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG);
        int mode = 0;

        PassProCanvasView(Context ctx) {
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
            float sw = dp(getContext(), 3f);

            float[] dlX = {0.25f, 0.43f, 0.61f, 0.75f};
            String[] dlL = {"DE", "1T", "3T", "DE"};
            for (int i = 0; i < 4; i++) drawDot(c, w * dlX[i], h * 0.43f, dlL[i], CORAL, r, p, tp);
            drawDot(c, w * 0.37f, h * 0.26f, "W", 0xFFFB923C, r, p, tp);
            drawDot(c, w * 0.56f, h * 0.26f, "M", 0xFFFB923C, r, p, tp);

            float[] olX = {0.30f, 0.40f, 0.50f, 0.60f, 0.70f};
            String[] olL = {"LT", "LG", "C", "RG", "RT"};
            for (int i = 0; i < 5; i++)
                drawDot(c, w * olX[i], los + dp(getContext(), 15), olL[i], SKY, r, p, tp);
            drawDot(c, w * 0.50f, los + dp(getContext(), 52), "QB", GOLD, r, p, tp);
            drawDot(c, w * 0.59f, los + dp(getContext(), 50), "RB", EMERALD, r, p, tp);
            if (mode == 3) drawDot(c, w * 0.80f, los + dp(getContext(), 16), "TE", SKY, r, p, tp);

            if (mode == 0) {
                for (int i = 0; i < 3; i++)
                    drawArrow(
                            c,
                            w * olX[i],
                            los + dp(getContext(), 4),
                            w * (olX[i] - 0.05f),
                            los - dp(getContext(), 16),
                            GOLD,
                            sw,
                            p);
                drawArrow(c, w * 0.60f, los + 8, w * 0.61f, h * 0.46f, SKY, sw, p);
                drawArrow(c, w * 0.70f, los + 8, w * 0.75f, h * 0.46f, SKY, sw, p);
                drawArrow(c, w * 0.59f, los + dp(getContext(), 40), w * 0.56f, h * 0.31f, EMERALD, sw, p);
            } else if (mode == 1) {
                for (int i = 0; i < 5; i++)
                    drawArrow(
                            c,
                            w * olX[i],
                            los + dp(getContext(), 4),
                            w * (olX[i] - 0.06f),
                            los - dp(getContext(), 16),
                            GOLD,
                            sw,
                            p);
                drawArrow(c, w * 0.59f, los + dp(getContext(), 40), w * 0.75f, h * 0.47f, EMERALD, sw, p);
            } else if (mode == 2) {
                drawArrow(c, w * 0.30f, los + 8, w * 0.25f, h * 0.46f, SKY, sw, p);
                drawArrow(c, w * 0.40f, los + 8, w * 0.43f, h * 0.46f, SKY, sw, p);
                drawArrow(c, w * 0.60f, los + 8, w * 0.61f, h * 0.46f, SKY, sw, p);
                drawArrow(c, w * 0.70f, los + 8, w * 0.75f, h * 0.46f, SKY, sw, p);
                drawArrow(c, w * 0.50f, los + 8, w * 0.37f, h * 0.31f, GOLD, sw, p);
                drawArrow(c, w * 0.59f, los + dp(getContext(), 40), w * 0.56f, h * 0.31f, EMERALD, sw, p);
            } else {
                for (int i = 0; i < 4; i++)
                    drawArrow(
                            c,
                            w * olX[i],
                            los + dp(getContext(), 4),
                            w * (olX[i] - 0.05f),
                            los - dp(getContext(), 16),
                            GOLD,
                            sw,
                            p);
                drawArrow(c, w * 0.70f, los + 8, w * 0.61f, h * 0.46f, SKY, sw, p);
                drawArrow(c, w * 0.80f, los + 8, w * 0.75f, h * 0.46f, SKY, sw, p);
                drawArrow(c, w * 0.59f, los + dp(getContext(), 40), w * 0.86f, los - dp(getContext(), 12), EMERALD, sw, p);
            }
        }
    }

    public static void showOlPassProSlideDialog(final Activity activity) {
        LinearLayout body = new LinearLayout(activity);
        body.setOrientation(LinearLayout.VERTICAL);
        Dialog dlg =
                ProStudioUi.createPixel10Android18Sheet(
                        activity,
                        resolveTheme(activity),
                        "HALF-SLIDE • FULL-SLIDE • BIG-ON-BIG • MAX PROTECT",
                        "O-Line Pass-Protection Slide Board",
                        body);

        final PassProCanvasView cv = new PassProCanvasView(activity);
        final TextView tvRule = makeLabel(activity, PP_RULES[0], 12.2f, Color.WHITE, false);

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
                        for (int i = 0; i < PP_NAMES.length; i++) {
                            final int pick = i;
                            boolean sel = cv.mode == i;
                            row.addView(
                                    makePillBtn(
                                            activity,
                                            PP_NAMES[i],
                                            sel ? GOLD : 0xFF162232,
                                            sel ? DARK_FG : Color.WHITE,
                                            11f,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    cv.mode = pick;
                                                    cv.invalidate();
                                                    tvRule.setText(PP_RULES[pick]);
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
                        ViewGroup.LayoutParams.MATCH_PARENT, dp(activity, 205)));
        body.addView(spaceV(activity, 8));
        LinearLayout card = makeCard(activity);
        card.addView(makeLabel(activity, "TRENCH PROTECTION ASSIGNMENT", 10.5f, GOLD, true));
        card.addView(spaceV(activity, 4));
        card.addView(tvRule);
        body.addView(card);
        dlg.show();
    }

    // =========================================================================
    // W13.2 — RUN-SCHEME BLOCKING ASSIGNMENT CANVAS
    // =========================================================================
    private static final String[] RS_NAMES = {
        "Inside Zone", "Outside Zone", "Power (G-Wrap)", "Counter GT", "Pin-Pull Sweep"
    };
    private static final String[] RS_CUES = {
        "Covered/Uncovered Combo Climbs (Ace & Deuce) to Mike/Will; QB Reads Backside EMOL.",
        "Reach Step Aiming Outside Armpit; Force Horizontal Stretch & Cut Vertical Crease.",
        "Frontside Down-Blocks + H-Back Kickout on EMOL + Backside Guard Pull-and-Wrap for Playside LB!",
        "Backside Guard Pulls Flat to Kick Out Frontside EMOL; Backside Tackle Wraps Tight Inside to LB!",
        "TE/Tackle Pin Down Inside Defenders; Center & Playside Guard Pull Outside to Seal Alley."
    };

    private static final class RunSchemeCanvasView extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint dashP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG);
        int idx = 3; // Counter GT showcase

        RunSchemeCanvasView(Context ctx) {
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
            float sw = dp(getContext(), 3f);

            drawDot(c, w * 0.24f, h * 0.43f, "DE", CORAL, r, p, tp);
            drawDot(c, w * 0.44f, h * 0.43f, "1T", CORAL, r, p, tp);
            drawDot(c, w * 0.63f, h * 0.43f, "3T", CORAL, r, p, tp);
            drawDot(c, w * 0.78f, h * 0.43f, "EML", CORAL, r, p, tp);
            drawDot(c, w * 0.42f, h * 0.25f, "W", 0xFFFB923C, r, p, tp);
            drawDot(c, w * 0.61f, h * 0.25f, "M", 0xFFFB923C, r, p, tp);

            float[] olX = {0.28f, 0.39f, 0.50f, 0.61f, 0.72f};
            String[] olL = {"LT", "LG", "C", "RG", "RT"};
            for (int i = 0; i < 5; i++)
                drawDot(c, w * olX[i], los + dp(getContext(), 15), olL[i], SKY, r, p, tp);
            drawDot(c, w * 0.50f, los + dp(getContext(), 52), "QB", GOLD, r, p, tp);
            drawDot(c, w * 0.42f, los + dp(getContext(), 52), "RB", EMERALD, r, p, tp);

            if (idx == 0 || idx == 1) {
                float dx = idx == 1 ? 0.08f : 0.03f;
                for (float x : olX) drawArrow(c, w * x, los + 6, w * (x + dx), h * 0.37f, SKY, sw, p);
                drawArrow(
                        c,
                        w * 0.42f,
                        los + dp(getContext(), 42),
                        w * (idx == 1 ? 0.84f : 0.57f),
                        h * 0.20f,
                        EMERALD,
                        sw,
                        p);
            } else if (idx == 2) {
                drawDot(c, w * 0.68f, los + dp(getContext(), 34), "H", SKY, r, p, tp);
                drawArrow(c, w * 0.68f, los + dp(getContext(), 24), w * 0.78f, h * 0.45f, GOLD, sw, p);
                drawArrow(c, w * 0.39f, los + dp(getContext(), 24), w * 0.61f, h * 0.28f, GOLD, sw, p);
                drawArrow(c, w * 0.42f, los + dp(getContext(), 42), w * 0.68f, h * 0.18f, EMERALD, sw, p);
            } else if (idx == 3) {
                drawArrow(c, w * 0.72f, los + 6, w * 0.63f, h * 0.45f, SKY, sw, p);
                drawArrow(c, w * 0.61f, los + 6, w * 0.44f, h * 0.45f, SKY, sw, p);
                drawArrow(c, w * 0.39f, los + dp(getContext(), 24), w * 0.78f, h * 0.45f, GOLD, sw, p);
                drawArrow(c, w * 0.28f, los + dp(getContext(), 28), w * 0.61f, h * 0.28f, GOLD, sw, p);
                drawArrow(c, w * 0.42f, los + dp(getContext(), 42), w * 0.69f, h * 0.18f, EMERALD, sw, p);
            } else {
                drawDot(c, w * 0.82f, los + dp(getContext(), 15), "TE", SKY, r, p, tp);
                drawArrow(c, w * 0.82f, los + 6, w * 0.78f, h * 0.45f, SKY, sw, p);
                drawArrow(c, w * 0.72f, los + 6, w * 0.63f, h * 0.45f, SKY, sw, p);
                drawArrow(c, w * 0.61f, los + dp(getContext(), 24), w * 0.88f, h * 0.32f, GOLD, sw, p);
                drawArrow(c, w * 0.50f, los + dp(getContext(), 24), w * 0.76f, h * 0.26f, GOLD, sw, p);
                drawArrow(c, w * 0.42f, los + dp(getContext(), 42), w * 0.90f, h * 0.20f, EMERALD, sw, p);
            }
        }
    }

    public static void showOlRunSchemeDialog(final Activity activity) {
        LinearLayout body = new LinearLayout(activity);
        body.setOrientation(LinearLayout.VERTICAL);
        Dialog dlg =
                ProStudioUi.createPixel10Android18Sheet(
                        activity,
                        resolveTheme(activity),
                        "INSIDE/WIDE ZONE • POWER • COUNTER GT • PIN-PULL",
                        "Run-Scheme Blocking Assignment Canvas",
                        body);

        final RunSchemeCanvasView cv = new RunSchemeCanvasView(activity);
        final TextView tvCue = makeLabel(activity, RS_CUES[3], 12.2f, EMERALD, true);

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
                        for (int i = 0; i < RS_NAMES.length; i++) {
                            final int pick = i;
                            boolean sel = cv.idx == i;
                            row.addView(
                                    makePillBtn(
                                            activity,
                                            RS_NAMES[i],
                                            sel ? GOLD : 0xFF162232,
                                            sel ? DARK_FG : Color.WHITE,
                                            11f,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    cv.idx = pick;
                                                    cv.invalidate();
                                                    tvCue.setText(RS_CUES[pick]);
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
                        ViewGroup.LayoutParams.MATCH_PARENT, dp(activity, 205)));
        body.addView(spaceV(activity, 8));
        LinearLayout card = makeCard(activity);
        card.addView(tvCue);
        body.addView(card);
        dlg.show();
    }

    // =========================================================================
    // W13.3 — BLITZ PICKUP ID TRAINER (MIKE DECLARATION & HOT SIGHT-ADJUST)
    // =========================================================================
    private static final String[] BP_FRONTS = {
        "Over Front + Weak Nickel Cat Blitz (6/7 Threat)",
        "Double A-Gap Sugar Mug Walk-Up",
        "3-4 Odd Bear + Strong Sam/SS Overload"
    };
    private static final String[][] BP_OPTS = {
        {"ID #54 Strong Mike LB", "ID #23 Nickel CB", "ID #41 Weak Will LB (Slide Weak)"},
        {"ID #55 Right Mug LB (RB Step-Up)", "ID #90 Left DE", "ID #22 Post Safety"},
        {"ID #50 Nose Tackle", "ID #44 Sam OLB (Slide Strong)", "ID #31 Weak Corner"}
    };
    private static final int[] BP_ANS = {2, 0, 1};
    private static final String[] BP_EXP = {
        "✓ Pointing #41 Will sets 3-man OL slide weak while RG/RT lock frontside & RB takes #54 Mike — if #23 Nickel comes as 7th rusher, QB throws HOT Slant behind #23!",
        "✓ Declaring #55 sets Center-LG-LT sliding to Left A/B/Edge while RG-RT fan right & RB steps straight into #55 Right A-gap!",
        "✓ Sliding strong toward #44 Sam absorbs the 2-man overload while QB holds backside HOT slant/hitch off weak LB!"
    };

    public static void showBlitzPickupTrainerDialog(final Activity activity) {
        final int[] pIdx = {0};
        final int[] picked = {-1};

        final LinearLayout body = new LinearLayout(activity);
        body.setOrientation(LinearLayout.VERTICAL);
        final Dialog dlg =
                ProStudioUi.createPixel10Android18Sheet(
                        activity,
                        resolveTheme(activity),
                        "DECLARE MIKE POINT & HOT SIGHT-ADJUST",
                        "O-Line & QB Blitz Pickup Trainer",
                        body);

        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        LinearLayout tabs = new LinearLayout(activity);
                        tabs.setOrientation(LinearLayout.HORIZONTAL);
                        for (int i = 0; i < 3; i++) {
                            final int pick = i;
                            boolean sel = pIdx[0] == i;
                            tabs.addView(
                                    makePillBtn(
                                            activity,
                                            "Blitz #" + (i + 1),
                                            sel ? GOLD : 0xFF162232,
                                            sel ? DARK_FG : Color.WHITE,
                                            11.5f,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    pIdx[0] = pick;
                                                    picked[0] = -1;
                                                    rebuild[0].run();
                                                }
                                            }),
                                    new LinearLayout.LayoutParams(
                                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                            if (i < 2) tabs.addView(spaceH(activity, 6));
                        }
                        body.addView(tabs);
                        body.addView(spaceV(activity, 10));

                        LinearLayout card = makeCard(activity);
                        card.addView(
                                makeLabel(
                                        activity,
                                        BP_FRONTS[pIdx[0]],
                                        14f,
                                        Color.WHITE,
                                        true));
                        card.addView(spaceV(activity, 8));
                        for (int i = 0; i < 3; i++) {
                            final int oi = i;
                            boolean isSel = picked[0] == i;
                            boolean right = i == BP_ANS[pIdx[0]];
                            int bg =
                                    !isSel
                                            ? 0xFF121D2D
                                            : (right ? 0xFF153628 : 0xFF3A1620);
                            int fg = !isSel ? Color.WHITE : (right ? EMERALD : CORAL);
                            TextView btn =
                                    makePillBtn(
                                            activity,
                                            BP_OPTS[pIdx[0]][i],
                                            bg,
                                            fg,
                                            12f,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    picked[0] = oi;
                                                    rebuild[0].run();
                                                }
                                            });
                            card.addView(btn);
                            card.addView(spaceV(activity, 6));
                        }
                        if (picked[0] >= 0) {
                            card.addView(spaceV(activity, 4));
                            card.addView(
                                    makeLabel(
                                            activity,
                                            BP_EXP[pIdx[0]],
                                            12f,
                                            picked[0] == BP_ANS[pIdx[0]] ? EMERALD : GOLD,
                                            true));
                        }
                        body.addView(card);
                    }
                };
        rebuild[0].run();
        dlg.show();
    }

    // =========================================================================
    // W13.4 — CENTER-QB CADENCE & SILENT-COUNT SNAP DISCIPLINE TIMER
    // =========================================================================
    public static void showSilentCountCadenceDialog(final Activity activity) {
        final SharedPreferences sp = activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        JSONObject tmp;
        try {
            tmp = new JSONObject(sp.getString(KEY_CADENCE_JSON, "{}"));
        } catch (Exception e) {
            tmp = new JSONObject();
        }
        final JSONObject store = tmp;
        final Handler handler = new Handler(Looper.getMainLooper());
        final String[] phaseText = {"SET — TAP TO START SILENT-COUNT SEQUENCE"};
        final int[] strobeBg = {0xFF132032};

        final LinearLayout body = new LinearLayout(activity);
        body.setOrientation(LinearLayout.VERTICAL);
        final Dialog dlg =
                ProStudioUi.createPixel10Android18Sheet(
                        activity,
                        resolveTheme(activity),
                        "ROAD CROWD-NOISE PREP • VISUAL SNAP STROBE (0 BASELINE)",
                        "Center-QB Silent-Count Timer",
                        body);

        dlg.setOnDismissListener(
                new DialogInterface.OnDismissListener() {
                    @Override
                    public void onDismiss(DialogInterface dialog) {
                        handler.removeCallbacksAndMessages(null);
                    }
                });

        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        LinearLayout strobe = new LinearLayout(activity);
                        strobe.setOrientation(LinearLayout.VERTICAL);
                        strobe.setGravity(Gravity.CENTER);
                        strobe.setPadding(
                                dp(activity, 16),
                                dp(activity, 24),
                                dp(activity, 16),
                                dp(activity, 24));
                        strobe.setBackground(
                                rounded(strobeBg[0], 0x55FFFFFF, dp(activity, 2), dp(activity, 24)));
                        TextView tv = makeLabel(activity, phaseText[0], 15f, Color.WHITE, true);
                        tv.setGravity(Gravity.CENTER);
                        strobe.addView(tv);
                        body.addView(strobe);
                        body.addView(spaceV(activity, 10));

                        LinearLayout btns = new LinearLayout(activity);
                        btns.setOrientation(LinearLayout.HORIZONTAL);
                        btns.addView(
                                makePillBtn(
                                        activity,
                                        "Run Silent Count",
                                        GOLD,
                                        DARK_FG,
                                        12.5f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(final View v) {
                                                handler.removeCallbacksAndMessages(null);
                                                phaseText[0] = "1. GUARD TAP — CENTER HEAD UP!";
                                                strobeBg[0] = 0xFF1D4ED8;
                                                v.performHapticFeedback(
                                                        HapticFeedbackConstants.CLOCK_TICK);
                                                rebuild[0].run();
                                                handler.postDelayed(
                                                        new Runnable() {
                                                            @Override
                                                            public void run() {
                                                                phaseText[0] =
                                                                        "2. SET PAUSE (HOLD WATER...)";
                                                                strobeBg[0] = 0xFF92400E;
                                                                rebuild[0].run();
                                                            }
                                                        },
                                                        650L);
                                                handler.postDelayed(
                                                        new Runnable() {
                                                            @Override
                                                            public void run() {
                                                                phaseText[0] =
                                                                        "3. SNAP BALL NOW! (EXPLODE!)";
                                                                strobeBg[0] = 0xFF065F46;
                                                                v.performHapticFeedback(
                                                                        HapticFeedbackConstants
                                                                                .LONG_PRESS);
                                                                rebuild[0].run();
                                                            }
                                                        },
                                                        1550L);
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.3f));
                        btns.addView(spaceH(activity, 8));
                        btns.addView(
                                makePillBtn(
                                        activity,
                                        "Hard-Count FREEZE!",
                                        0xFF3B1219,
                                        CORAL,
                                        12f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                handler.removeCallbacksAndMessages(null);
                                                phaseText[0] =
                                                        "DUMMY HARD-COUNT — DO NOT FLINCH!";
                                                strobeBg[0] = 0xFF7F1D1D;
                                                rebuild[0].run();
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        body.addView(btns);
                        body.addView(spaceV(activity, 10));

                        final int clean = store.optInt("clean", 0);
                        final int fs = store.optInt("fs", 0);
                        LinearLayout log = makeCard(activity);
                        log.addView(
                                makeLabel(
                                        activity,
                                        "CLEAN SNAPS: "
                                                + clean
                                                + "   •   FALSE STARTS: "
                                                + fs,
                                        12.5f,
                                        EMERALD,
                                        true));
                        log.addView(spaceV(activity, 8));
                        LinearLayout r = new LinearLayout(activity);
                        r.setOrientation(LinearLayout.HORIZONTAL);
                        r.addView(
                                makePillBtn(
                                        activity,
                                        "+ Clean Rep",
                                        EMERALD,
                                        DARK_FG,
                                        11.5f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                try {
                                                    store.put("clean", clean + 1);
                                                    sp.edit()
                                                            .putString(
                                                                    KEY_CADENCE_JSON,
                                                                    store.toString())
                                                            .apply();
                                                    rebuild[0].run();
                                                } catch (Exception ignored) {
                                                }
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        r.addView(spaceH(activity, 6));
                        r.addView(
                                makePillBtn(
                                        activity,
                                        "+ False Start",
                                        CORAL,
                                        DARK_FG,
                                        11.5f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                try {
                                                    store.put("fs", fs + 1);
                                                    sp.edit()
                                                            .putString(
                                                                    KEY_CADENCE_JSON,
                                                                    store.toString())
                                                            .apply();
                                                    rebuild[0].run();
                                                } catch (Exception ignored) {
                                                }
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        log.addView(r);
                        body.addView(log);
                    }
                };
        rebuild[0].run();
        dlg.show();
    }

    // =========================================================================
    // W13.5 — UNIT SACKS-ALLOWED, STUFFED-RUN & 2ND-LEVEL CLIMB LEDGER
    // =========================================================================
    public static void showOlUnitEfficiencyDialog(final Activity activity) {
        final SharedPreferences sp = activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        JSONObject tmp;
        try {
            tmp = new JSONObject(sp.getString(KEY_OL_LEDGER_JSON, "{}"));
        } catch (Exception e) {
            tmp = new JSONObject();
        }
        final JSONObject st = tmp;
        final String[] keys = {"clean", "climb", "hurry", "sack", "stuffed"};
        final String[] names = {
            "Clean Pass Pockets",
            "2nd-Level LB Climbs / Pancakes",
            "QB Hurries Allowed",
            "Sacks Allowed",
            "Stuffed Runs (≤ 0 Yd)"
        };
        final int[] cols = {EMERALD, GOLD, 0xFFFB923C, CORAL, CORAL};

        final LinearLayout body = new LinearLayout(activity);
        body.setOrientation(LinearLayout.VERTICAL);
        final Dialog dlg =
                ProStudioUi.createPixel10Android18Sheet(
                        activity,
                        resolveTheme(activity),
                        "CLEAN POCKETS • SACKS • 2ND-LEVEL CLIMBS (0 BASELINE)",
                        "O-Line Unit Trench Efficiency",
                        body);

        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        int drops =
                                st.optInt("clean", 0)
                                        + st.optInt("hurry", 0)
                                        + st.optInt("sack", 0);
                        final String pct =
                                drops > 0
                                        ? String.format(
                                                Locale.US,
                                                "%.1f%%",
                                                (st.optInt("clean", 0) * 100f) / drops)
                                        : "0.0%";

                        LinearLayout top = makeCard(activity);
                        top.addView(
                                makeLabel(
                                        activity,
                                        "CLEAN-POCKET RATE ("
                                                + drops
                                                + " PASS SNAPS): "
                                                + pct,
                                        13f,
                                        EMERALD,
                                        true));
                        body.addView(top);
                        body.addView(spaceV(activity, 8));

                        for (int i = 0; i < keys.length; i++) {
                            final String k = keys[i];
                            final int cur = st.optInt(k, 0);
                            LinearLayout card = makeCard(activity);
                            LinearLayout row = new LinearLayout(activity);
                            row.setOrientation(LinearLayout.HORIZONTAL);
                            row.setGravity(Gravity.CENTER_VERTICAL);
                            row.addView(
                                    makeLabel(activity, names[i], 12.5f, cols[i], true),
                                    new LinearLayout.LayoutParams(
                                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                            row.addView(
                                    makePillBtn(
                                            activity,
                                            "−",
                                            0xFF172234,
                                            Color.WHITE,
                                            12f,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    try {
                                                        st.put(k, Math.max(0, cur - 1));
                                                        sp.edit()
                                                                .putString(
                                                                        KEY_OL_LEDGER_JSON,
                                                                        st.toString())
                                                                .apply();
                                                        rebuild[0].run();
                                                    } catch (Exception ignored) {
                                                    }
                                                }
                                            }));
                            row.addView(spaceH(activity, 8));
                            row.addView(
                                    makeLabel(
                                            activity, String.valueOf(cur), 14f, Color.WHITE, true));
                            row.addView(spaceH(activity, 8));
                            row.addView(
                                    makePillBtn(
                                            activity,
                                            "+1",
                                            cols[i],
                                            DARK_FG,
                                            12f,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    try {
                                                        st.put(k, cur + 1);
                                                        sp.edit()
                                                                .putString(
                                                                        KEY_OL_LEDGER_JSON,
                                                                        st.toString())
                                                                .apply();
                                                        rebuild[0].run();
                                                    } catch (Exception ignored) {
                                                    }
                                                }
                                            }));
                            card.addView(row);
                            body.addView(card);
                            body.addView(spaceV(activity, 6));
                        }

                        body.addView(
                                makePillBtn(
                                        activity,
                                        "Share Trench Efficiency .CSV",
                                        GOLD,
                                        DARK_FG,
                                        12.5f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                String csv =
                                                        "CleanPockets,2ndLevelClimbs,Hurries,SacksAllowed,StuffedRuns,CleanPocketPct\n"
                                                                + st.optInt("clean", 0)
                                                                + ","
                                                                + st.optInt("climb", 0)
                                                                + ","
                                                                + st.optInt("hurry", 0)
                                                                + ","
                                                                + st.optInt("sack", 0)
                                                                + ","
                                                                + st.optInt("stuffed", 0)
                                                                + ","
                                                                + pct
                                                                + "\n";
                                                shareCsv(
                                                        activity,
                                                        "O-Line Trench Efficiency CSV",
                                                        csv);
                                            }
                                        }));
                    }
                };
        rebuild[0].run();
        dlg.show();
    }

    // =========================================================================
    // W14.1 — RB TRACK & CUTBACK READ DIAGRAMMER (BANG, BEND, BOUNCE)
    // =========================================================================
    private static final String[] RB_TITLES = {"BANG (Frontside)", "BEND (Cutback)", "BOUNCE (Alley)"};
    private static final String[] RB_NOTES = {
        "BANG: 3-Tech widens & Mike stays backside -> One-cut vertical north-south through frontside A/B crease!",
        "BEND: Playside 3-Tech & Mike wash hard across center -> Jump-cut behind Center hip into backside B-gap!",
        "BOUNCE: ONLY bounce outside when Frontside EMOL crashes inside RT’s hip leaving C/D perimeter uncapped!"
    };

    private static final class RbVisionCanvasView extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint dashP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG);
        int idx = 0;

        RbVisionCanvasView(Context ctx) {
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
            float los = h * 0.58f;
            drawTurf(c, w, h, los, p, dashP);
            float r = dp(getContext(), 11.5f);
            float sw = dp(getContext(), 3.4f);

            float[] olX = {0.30f, 0.40f, 0.50f, 0.60f, 0.70f};
            for (int i = 0; i < 5; i++)
                drawDot(c, w * olX[i], los + dp(getContext(), 14), i == 2 ? "C" : "OL", SKY, r, p, tp);
            drawDot(c, w * 0.50f, los + dp(getContext(), 50), "QB", GOLD, r, p, tp);
            drawDot(c, w * 0.41f, los + dp(getContext(), 50), "RB", EMERALD, r, p, tp);

            if (idx == 0) {
                drawDot(c, w * 0.66f, h * 0.43f, "3T", CORAL, r, p, tp);
                drawDot(c, w * 0.45f, h * 0.27f, "M", 0xFFFB923C, r, p, tp);
                drawArrow(c, w * 0.41f, los + dp(getContext(), 40), w * 0.56f, h * 0.16f, EMERALD, sw, p);
            } else if (idx == 1) {
                drawDot(c, w * 0.55f, h * 0.43f, "3T", CORAL, r, p, tp);
                drawDot(c, w * 0.62f, h * 0.29f, "M", 0xFFFB923C, r, p, tp);
                drawArrow(c, w * 0.41f, los + dp(getContext(), 40), w * 0.53f, los + dp(getContext(), 14), EMERALD, sw, p);
                drawArrow(c, w * 0.53f, los + dp(getContext(), 14), w * 0.34f, h * 0.16f, GOLD, sw, p);
            } else {
                drawDot(c, w * 0.66f, h * 0.46f, "DE", CORAL, r, p, tp);
                drawArrow(c, w * 0.41f, los + dp(getContext(), 40), w * 0.58f, los + dp(getContext(), 20), EMERALD, sw, p);
                drawArrow(c, w * 0.58f, los + dp(getContext(), 20), w * 0.88f, h * 0.18f, SKY, sw, p);
            }
        }
    }

    public static void showRbBangBendBounceDialog(final Activity activity) {
        LinearLayout body = new LinearLayout(activity);
        body.setOrientation(LinearLayout.VERTICAL);
        Dialog dlg =
                ProStudioUi.createPixel10Android18Sheet(
                        activity,
                        resolveTheme(activity),
                        "PRESS AIMING POINT • READ 1ST DOWN-LINEMAN HAT",
                        "RB Track & Cutback Lab (Bang/Bend/Bounce)",
                        body);

        final RbVisionCanvasView cv = new RbVisionCanvasView(activity);
        final TextView tvNote = makeLabel(activity, RB_NOTES[0], 12.2f, EMERALD, true);

        LinearLayout tabs = new LinearLayout(activity);
        tabs.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < 3; i++) {
            final int pick = i;
            tabs.addView(
                    makePillBtn(
                            activity,
                            RB_TITLES[i],
                            i == 0 ? EMERALD : 0xFF162232,
                            i == 0 ? DARK_FG : Color.WHITE,
                            11f,
                            new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    cv.idx = pick;
                                    cv.invalidate();
                                    tvNote.setText(RB_NOTES[pick]);
                                }
                            }),
                    new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            if (i < 2) tabs.addView(spaceH(activity, 6));
        }
        body.addView(tabs);
        body.addView(spaceV(activity, 8));
        body.addView(
                cv,
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, dp(activity, 195)));
        body.addView(spaceV(activity, 8));
        LinearLayout card = makeCard(activity);
        card.addView(tvNote);
        body.addView(card);
        dlg.show();
    }

    // =========================================================================
    // W14.2 — 5-POINTS-OF-PRESSURE BALL-SECURITY & FUMBLE-FREE COUNTER
    // =========================================================================
    private static final String[] FIVE_PTS = {
        "1. Eagle-Claw Fingertips Split Over Front Nose Tip",
        "2. Palm Cupped & Wrist Above Elbow",
        "3. Forearm Sealed Along Outer Panel",
        "4. Bicep Clamped Tight to Upper Panel",
        "5. High-and-Tight to Ribcage (2 Hands in Traffic!)"
    };

    public static void showBallSecurityCounterDialog(
            final Activity activity, final List<GameState.RosterPlayer> roster) {
        final SharedPreferences sp = activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        JSONObject tmp;
        try {
            tmp = new JSONObject(sp.getString(KEY_BALLSEC_JSON, "{}"));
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
                        "5-POINTS CHECKOFF & CLEAN TOUCHES STREAK (0 BASELINE)",
                        "RB Ball-Security & Fumble-Free Counter",
                        body);

        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        LinearLayout chkCard = makeCard(activity);
                        chkCard.addView(
                                makeLabel(
                                        activity,
                                        "5-POINTS-OF-PRESSURE TECHNIQUE",
                                        10.5f,
                                        GOLD,
                                        true));
                        chkCard.addView(spaceV(activity, 6));
                        for (int i = 0; i < FIVE_PTS.length; i++) {
                            final String ck = "pt_" + i;
                            final boolean on = store.optBoolean(ck, false);
                            TextView btn =
                                    makePillBtn(
                                            activity,
                                            (on ? "✓ " : "○ ") + FIVE_PTS[i],
                                            on ? 0xFF153126 : 0xFF121C2B,
                                            on ? EMERALD : 0xFFE2E8F0,
                                            11.5f,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    try {
                                                        store.put(ck, !on);
                                                        sp.edit()
                                                                .putString(
                                                                        KEY_BALLSEC_JSON,
                                                                        store.toString())
                                                                .apply();
                                                        rebuild[0].run();
                                                    } catch (Exception ignored) {
                                                    }
                                                }
                                            });
                            btn.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
                            chkCard.addView(btn);
                            chkCard.addView(spaceV(activity, 5));
                        }
                        body.addView(chkCard);
                        body.addView(spaceV(activity, 8));

                        LinearLayout list = makeCard(activity);
                        list.addView(
                                makeLabel(
                                        activity,
                                        "BALLCARRIER FUMBLE-FREE STREAK",
                                        10.5f,
                                        SKY,
                                        true));
                        list.addView(spaceV(activity, 6));
                        if (safeRoster.isEmpty()) {
                            list.addView(
                                    makeLabel(
                                            activity,
                                            "0 ballcarriers loaded — streaks initialize at 0.",
                                            12f,
                                            0xFF94A3B8,
                                            false));
                        } else {
                            int lim = Math.min(10, safeRoster.size());
                            for (int i = 0; i < lim; i++) {
                                final GameState.RosterPlayer p = safeRoster.get(i);
                                final String tk = "t_" + p.displayTag();
                                final int cur = store.optInt(tk, 0);
                                LinearLayout r = new LinearLayout(activity);
                                r.setOrientation(LinearLayout.HORIZONTAL);
                                r.setGravity(Gravity.CENTER_VERTICAL);
                                r.addView(
                                        makeLabel(
                                                activity,
                                                p.displayTag() + " (" + cur + " Clean)",
                                                12.2f,
                                                Color.WHITE,
                                                true),
                                        new LinearLayout.LayoutParams(
                                                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                                r.addView(
                                        makePillBtn(
                                                activity,
                                                "+1 Clean",
                                                EMERALD,
                                                DARK_FG,
                                                11f,
                                                new View.OnClickListener() {
                                                    @Override
                                                    public void onClick(View v) {
                                                        try {
                                                            store.put(tk, cur + 1);
                                                            sp.edit()
                                                                    .putString(
                                                                            KEY_BALLSEC_JSON,
                                                                            store.toString())
                                                                    .apply();
                                                            rebuild[0].run();
                                                        } catch (Exception ignored) {
                                                        }
                                                    }
                                                }));
                                r.addView(spaceH(activity, 5));
                                r.addView(
                                        makePillBtn(
                                                activity,
                                                "Fum (0)",
                                                CORAL,
                                                DARK_FG,
                                                11f,
                                                new View.OnClickListener() {
                                                    @Override
                                                    public void onClick(View v) {
                                                        try {
                                                            store.put(tk, 0);
                                                            sp.edit()
                                                                    .putString(
                                                                            KEY_BALLSEC_JSON,
                                                                            store.toString())
                                                                    .apply();
                                                            rebuild[0].run();
                                                        } catch (Exception ignored) {
                                                        }
                                                    }
                                                }));
                                list.addView(r);
                                list.addView(spaceV(activity, 5));
                            }
                        }
                        body.addView(list);
                    }
                };
        rebuild[0].run();
        dlg.show();
    }

    // =========================================================================
    // W14.3 — RB PASS-PRO SCAN SEQUENCE TRAINER (INSIDE-OUT)
    // =========================================================================
    public static void showRbPassProScanDialog(final Activity activity) {
        LinearLayout body = new LinearLayout(activity);
        body.setOrientation(LinearLayout.VERTICAL);
        Dialog dlg =
                ProStudioUi.createPixel10Android18Sheet(
                        activity,
                        resolveTheme(activity),
                        "INSIDE-OUT RULE: 1) A-GAP -> 2) B-GAP -> 3) EDGE -> 4) FLARE",
                        "RB Pass-Pro Inside-Out Scan Trainer",
                        body);

        View cv =
                new View(activity) {
                    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
                    private final Paint dashP = new Paint(Paint.ANTI_ALIAS_FLAG);
                    private final Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG);

                    {
                        dashP.setStyle(Paint.Style.STROKE);
                        dashP.setStrokeWidth(dp(activity, 2));
                        dashP.setPathEffect(new DashPathEffect(new float[] {14f, 10f}, 0f));
                        tp.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
                        tp.setTextAlign(Paint.Align.CENTER);
                        tp.setTextSize(dp(activity, 9.5f));
                    }

                    @Override
                    protected void onDraw(Canvas c) {
                        int w = getWidth();
                        int h = getHeight();
                        float los = h * 0.54f;
                        drawTurf(c, w, h, los, p, dashP);
                        float r = dp(activity, 11.5f);
                        float[] ol = {0.32f, 0.41f, 0.50f, 0.59f, 0.68f};
                        for (int i = 0; i < 5; i++)
                            drawDot(c, w * ol[i], los + dp(activity, 14), i == 2 ? "C" : "OL", SKY, r, p, tp);
                        drawDot(c, w * 0.50f, los + dp(activity, 52), "QB", GOLD, r, p, tp);
                        drawDot(c, w * 0.58f, los + dp(activity, 48), "RB", EMERALD, r, p, tp);
                        drawDot(c, w * 0.54f, h * 0.26f, "1:A", CORAL, r, p, tp);
                        drawDot(c, w * 0.66f, h * 0.28f, "2:B", GOLD, r, p, tp);
                        drawDot(c, w * 0.84f, h * 0.34f, "3:C", SKY, r, p, tp);
                        drawArrow(c, w * 0.58f, los + dp(activity, 36), w * 0.55f, h * 0.34f, CORAL, dp(activity, 3.2f), p);
                        drawArrow(c, w * 0.58f, los + dp(activity, 36), w * 0.65f, h * 0.36f, GOLD, dp(activity, 2.8f), p);
                        drawArrow(c, w * 0.58f, los + dp(activity, 36), w * 0.80f, h * 0.41f, SKY, dp(activity, 2.5f), p);
                    }
                };
        body.addView(
                cv,
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, dp(activity, 190)));
        body.addView(spaceV(activity, 8));

        LinearLayout card = makeCard(activity);
        card.addView(
                makeLabel(
                        activity,
                        "1st Look — A-Gap Plug: Shortest path to QB! Step up to Guard depth & meet LB square.",
                        12f,
                        CORAL,
                        true));
        card.addView(spaceV(activity, 5));
        card.addView(
                makeLabel(
                        activity,
                        "2nd Look — B-Gap Insert/Twist: Scan eyes outside to Will LB or T-E stunt.",
                        12f,
                        GOLD,
                        true));
        card.addView(spaceV(activity, 5));
        card.addView(
                makeLabel(
                        activity,
                        "3rd Look — Edge Blitz -> Check-Release: Attack inside hip of DB blitzer; if clean, leak into Flat!",
                        12f,
                        SKY,
                        true));
        body.addView(card);
        dlg.show();
    }

    // =========================================================================
    // W14.4 — TIGHT END Y / H / F ALIGNMENT DICTIONARY
    // =========================================================================
    private static final String[] TE_NAMES = {
        "In-Line Y (On-LOS)",
        "Wing (1×1 Off-Ball)",
        "Backfield Sniffer (H)",
        "Detached Flex Slot (F)",
        "Backside Nub Y-Iso"
    };
    private static final float[][] TE_POS = {
        {0.76f, 14f}, {0.78f, 28f}, {0.62f, 36f}, {0.84f, 24f}, {0.24f, 14f}
    };
    private static final String[] TE_NOTES = {
        "Attached On-LOS outside Tackle: Builds extra C/D-gap run surface; eligible unless covered by outside WR on LOS.",
        "1 yd off LOS & 1 yd outside RT: Motion-eligible for Jet/Orbit & ideal angle for Counter/Power arc blocks.",
        "Tucked behind Guard/Tackle hip in backfield: Premier hybrid spot for Split-Zone slice, Wham & Play-Action Flat leak!",
        "Detached in wide slot: Forces defense to tip Man vs Zone pre-snap & creates elite Seam/Fade mismatches.",
        "Attached alone on boundary side with 3 WRs opposite: Isolates TE 1-on-1 vs Corner or Safety."
    };

    public static void showTeAlignmentDictionaryDialog(final Activity activity) {
        final int[] idx = {0};
        LinearLayout body = new LinearLayout(activity);
        body.setOrientation(LinearLayout.VERTICAL);
        Dialog dlg =
                ProStudioUi.createPixel10Android18Sheet(
                        activity,
                        resolveTheme(activity),
                        "IN-LINE Y • WING • SNIFFER H-BACK • FLEX SLOT • NUB",
                        "Tight End Y / H / F Alignment Atlas",
                        body);

        final TextView tvNote = makeLabel(activity, TE_NOTES[0], 12.2f, Color.WHITE, false);
        final View cv =
                new View(activity) {
                    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
                    private final Paint dashP = new Paint(Paint.ANTI_ALIAS_FLAG);
                    private final Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG);

                    {
                        dashP.setStyle(Paint.Style.STROKE);
                        dashP.setStrokeWidth(dp(activity, 2));
                        dashP.setPathEffect(new DashPathEffect(new float[] {14f, 10f}, 0f));
                        tp.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
                        tp.setTextAlign(Paint.Align.CENTER);
                        tp.setTextSize(dp(activity, 9.5f));
                    }

                    @Override
                    protected void onDraw(Canvas c) {
                        int w = getWidth();
                        int h = getHeight();
                        float los = h * 0.46f;
                        drawTurf(c, w, h, los, p, dashP);
                        float r = dp(activity, 11.5f);
                        float[] ol = {0.34f, 0.42f, 0.50f, 0.58f, 0.66f};
                        for (int i = 0; i < 5; i++)
                            drawDot(c, w * ol[i], los + dp(activity, 14), i == 2 ? "C" : "OL", SKY, r, p, tp);
                        drawDot(c, w * 0.50f, los + dp(activity, 52), "QB", 0xFF94A3B8, r, p, tp);
                        drawDot(c, w * 0.42f, los + dp(activity, 52), "RB", EMERALD, r, p, tp);
                        drawDot(c, w * 0.12f, los + dp(activity, 14), "X", SKY, r, p, tp);
                        drawDot(
                                c,
                                w * 0.92f,
                                los + dp(activity, idx[0] == 0 ? 26 : 14),
                                "Z",
                                SKY,
                                r,
                                p,
                                tp);
                        drawDot(
                                c,
                                w * TE_POS[idx[0]][0],
                                los + dp(activity, TE_POS[idx[0]][1]),
                                "TE",
                                GOLD,
                                dp(activity, 13.5f),
                                p,
                                tp);
                    }
                };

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
                        for (int i = 0; i < TE_NAMES.length; i++) {
                            final int pick = i;
                            boolean sel = idx[0] == i;
                            row.addView(
                                    makePillBtn(
                                            activity,
                                            TE_NAMES[i],
                                            sel ? GOLD : 0xFF162232,
                                            sel ? DARK_FG : Color.WHITE,
                                            11f,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    idx[0] = pick;
                                                    cv.invalidate();
                                                    tvNote.setText(TE_NOTES[pick]);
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
                        ViewGroup.LayoutParams.MATCH_PARENT, dp(activity, 185)));
        body.addView(spaceV(activity, 8));
        LinearLayout card = makeCard(activity);
        card.addView(makeLabel(activity, "ELIGIBILITY & TACTICAL ADVANTAGE", 10.5f, GOLD, true));
        card.addView(spaceV(activity, 4));
        card.addView(tvNote);
        body.addView(card);
        dlg.show();
    }

    // =========================================================================
    // W14.5 — YARDS-AFTER-CONTACT & BROKEN-TACKLE EFFORT LEDGER
    // =========================================================================
    public static void showYardsAfterContactDialog(
            final Activity activity, final List<GameState.RosterPlayer> roster) {
        final SharedPreferences sp = activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        JSONObject tmp;
        try {
            tmp = new JSONObject(sp.getString(KEY_YACONTACT_JSON, "{}"));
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
                        "TOUCHES • YACONTACT • BROKEN TACKLES • 10+ YD (0 BASELINE)",
                        "Yards-After-Contact & Effort Ledger",
                        body);

        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        if (safeRoster.isEmpty()) {
                            LinearLayout empty = makeCard(activity);
                            empty.addView(
                                    makeLabel(
                                            activity,
                                            "0 players loaded. Add RBs/TEs in Rosters to track Yards After Contact & Broken Tackles (starts at 0).",
                                            12.5f,
                                            0xFF94A3B8,
                                            false));
                            body.addView(empty);
                        } else {
                            int lim = Math.min(12, safeRoster.size());
                            for (int i = 0; i < lim; i++) {
                                final GameState.RosterPlayer p = safeRoster.get(i);
                                final String k = p.displayTag();
                                JSONObject cur = store.optJSONObject(k);
                                if (cur == null) cur = new JSONObject();
                                final JSONObject st = cur;
                                final int tch = st.optInt("tch", 0);
                                final int yac = st.optInt("yac", 0);
                                final int bt = st.optInt("bt", 0);
                                final int exp = st.optInt("exp", 0);

                                LinearLayout card = makeCard(activity);
                                card.addView(
                                        makeLabel(
                                                activity,
                                                p.chipLabel()
                                                        + "  •  "
                                                        + yac
                                                        + " YAContact • "
                                                        + bt
                                                        + " BT",
                                                12.5f,
                                                Color.WHITE,
                                                true));
                                card.addView(spaceV(activity, 6));
                                LinearLayout r = new LinearLayout(activity);
                                r.setOrientation(LinearLayout.HORIZONTAL);
                                r.addView(
                                        makePillBtn(
                                                activity,
                                                "+ Touch (" + tch + ")",
                                                SKY,
                                                DARK_FG,
                                                11f,
                                                new View.OnClickListener() {
                                                    @Override
                                                    public void onClick(View v) {
                                                        bumpRb(sp, store, k, st, "tch", 1);
                                                        rebuild[0].run();
                                                    }
                                                }),
                                        new LinearLayout.LayoutParams(
                                                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                                r.addView(spaceH(activity, 5));
                                r.addView(
                                        makePillBtn(
                                                activity,
                                                "+3 YAC",
                                                EMERALD,
                                                DARK_FG,
                                                11f,
                                                new View.OnClickListener() {
                                                    @Override
                                                    public void onClick(View v) {
                                                        bumpRb(sp, store, k, st, "yac", 3);
                                                        rebuild[0].run();
                                                    }
                                                }),
                                        new LinearLayout.LayoutParams(
                                                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                                r.addView(spaceH(activity, 5));
                                r.addView(
                                        makePillBtn(
                                                activity,
                                                "+ BT",
                                                GOLD,
                                                DARK_FG,
                                                11f,
                                                new View.OnClickListener() {
                                                    @Override
                                                    public void onClick(View v) {
                                                        bumpRb(sp, store, k, st, "bt", 1);
                                                        rebuild[0].run();
                                                    }
                                                }),
                                        new LinearLayout.LayoutParams(
                                                0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.8f));
                                r.addView(spaceH(activity, 5));
                                r.addView(
                                        makePillBtn(
                                                activity,
                                                "10+ (" + exp + ")",
                                                PURPLE,
                                                DARK_FG,
                                                11f,
                                                new View.OnClickListener() {
                                                    @Override
                                                    public void onClick(View v) {
                                                        bumpRb(sp, store, k, st, "exp", 1);
                                                        rebuild[0].run();
                                                    }
                                                }),
                                        new LinearLayout.LayoutParams(
                                                0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.9f));
                                card.addView(r);
                                body.addView(card);
                                body.addView(spaceV(activity, 8));
                            }
                        }

                        body.addView(
                                makePillBtn(
                                        activity,
                                        "Share YAContact & Effort .CSV",
                                        GOLD,
                                        DARK_FG,
                                        12.5f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                StringBuilder sb =
                                                        new StringBuilder(
                                                                "Player,Pos,Touches,YardsAfterContact,BrokenTackles,Explosive10Plus\n");
                                                for (GameState.RosterPlayer p : safeRoster) {
                                                    JSONObject o =
                                                            store.optJSONObject(p.displayTag());
                                                    sb.append(p.displayTag().replace(",", " "))
                                                            .append(",")
                                                            .append(p.position)
                                                            .append(",")
                                                            .append(o != null ? o.optInt("tch", 0) : 0)
                                                            .append(",")
                                                            .append(o != null ? o.optInt("yac", 0) : 0)
                                                            .append(",")
                                                            .append(o != null ? o.optInt("bt", 0) : 0)
                                                            .append(",")
                                                            .append(o != null ? o.optInt("exp", 0) : 0)
                                                            .append("\n");
                                                }
                                                shareCsv(
                                                        activity,
                                                        "Yards After Contact CSV",
                                                        sb.toString());
                                            }
                                        }));
                    }
                };
        rebuild[0].run();
        dlg.show();
    }

    private static void bumpRb(
            SharedPreferences sp, JSONObject store, String k, JSONObject st, String field, int d) {
        try {
            st.put(field, st.optInt(field, 0) + d);
            store.put(k, st);
            sp.edit().putString(KEY_YACONTACT_JSON, store.toString()).apply();
        } catch (Exception ignored) {
        }
    }
}
