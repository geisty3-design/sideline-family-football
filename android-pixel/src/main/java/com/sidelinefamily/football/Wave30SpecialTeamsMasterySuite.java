package com.sidelinefamily.football;

import android.app.Activity;
import android.app.Dialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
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
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Sideline Family — Wave 3 of 10 (v9.3.0):
 * Special Teams Coordinator & Hidden-Yardage Mastery Suite for Android 18 Google Pixel.
 *
 * Slotted cleanly across Sideline Studio Hub 1 (officiating), Hub 3 (coaching) & Hub 4 (positions):
 * 1. Snap-Hold-Kick Operation Stopwatch (1.30s FG / 2.00s Punt 0.01s dual-split + 0 baseline + .CSV) [Hub 4]
 * 2. Wind & Hash Field-Goal Target Advisor (Custom Upright Aim-Point Canvas + Effective FG Range) [Hub 4]
 * 3. Kickoff & Punt Return Blocking Scheme Canvas (Middle Wedge, Left Wall, Right Wall, Hands Box) [Hub 3]
 * 4. Youth Declared-Punt & Free-Kick Walk-Off Helper (BAYFL/Youth walk-off + 1-tap Live Apply) [Hub 1]
 * 5. Net Punt & Starting Field-Position Ledger (Gross, Return, Net Avg, In-20, TB — 0 baseline + .CSV) [Hub 4]
 * 6. Onside Kick & Hands-Team Situational Checklist (NFHS/NCAA/NFL/Youth alignment & touch rules) [Hub 3]
 */
public final class Wave30SpecialTeamsMasterySuite {

    private static final String PREFS_NAME = "sideline_v93_wave30_special_teams_v1";
    private static final String KEY_OP_REPS_JSON = "st_op_reps_json";
    private static final String KEY_PUNT_LEDGER_JSON = "st_punt_ledger_json";
    private static final String KEY_HANDS_CHECKS_JSON = "st_hands_checks_json";

    private static final int GOLD = 0xFFFCC934;
    private static final int GOLD_DARK_FG = 0xFF10161E;
    private static final int EMERALD = 0xFF50E39A;
    private static final int CRIMSON = 0xFFFF5C6C;
    private static final int SKY = 0xFF38BDF8;
    private static final int DEEP_SURFACE = 0xFF070B10;

    public interface WalkOffApplyCallback {
        void onApplyWalkOff(String nextPossessionSide, int newBallOn, String playLabel);
    }

    private Wave30SpecialTeamsMasterySuite() {}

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
        tv.setPadding(dp(ctx, 11), dp(ctx, 8), dp(ctx, 11), dp(ctx, 8));
        tv.setBackground(roundedBg(bg, 0x33FFFFFF, dp(ctx, 1), dp(ctx, 16)));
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
        et.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        et.setInputType(inputType);
        et.setPadding(dp(ctx, 10), dp(ctx, 8), dp(ctx, 10), dp(ctx, 8));
        et.setBackground(roundedBg(0xFF131F2F, 0x38FFFFFF, dp(ctx, 1), dp(ctx, 10)));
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
            int width = (int) (activity.getResources().getDisplayMetrics().widthPixels * 0.95f);
            dlg.getWindow().setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
        return dlg;
    }

    private static String csvEscape(String raw) {
        if (raw == null) return "";
        String s = raw.replace("\"", "\"\"");
        if (s.contains(",") || s.contains("\"") || s.contains("\n")) {
            return "\"" + s + "\"";
        }
        return s;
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

    // =========================================================================
    // 1. SNAP-HOLD-KICK OPERATION STOPWATCH (1.30s FG / 2.00s PUNT GOAL)
    // =========================================================================
    public static void showSnapHoldKickStopwatchSheet(
            final Activity activity, final UiTheme theme, final SoundHapticsEngine soundEngine) {
        final SharedPreferences sp =
                activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        LinearLayout body = new LinearLayout(activity);
        body.setOrientation(LinearLayout.VERTICAL);
        final Dialog dlg =
                createSheetDialog(
                        activity,
                        "4. POSITION UNITS, STATS, FILM & COMBINE",
                        "Snap-Hold-Kick 1.30s Stopwatch",
                        body);

        final Handler timerHandler = new Handler(Looper.getMainLooper());
        final boolean[] isPuntMode = {false}; // false = FG 1.30s, true = Punt 2.00s
        final int[] phase = {0}; // 0=idle, 1=snapped, 2=held, 3=done
        final long[] startElapsed = {0L};
        final float[] holdSplit = {0f};
        final float[] totalOp = {0f};

        final TextView tvClock = makeLabel(activity, "0.00s", 38f, Color.WHITE, true);
        tvClock.setGravity(Gravity.CENTER);

        final Runnable[] tickTask = new Runnable[1];
        tickTask[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        if (phase[0] != 1 && phase[0] != 2) return;
                        totalOp[0] = (SystemClock.elapsedRealtime() - startElapsed[0]) / 1000f;
                        tvClock.setText(String.format(Locale.US, "%.2fs", totalOp[0]));
                        timerHandler.postDelayed(tickTask[0], 25L);
                    }
                };

        dlg.setOnDismissListener(
                new DialogInterface.OnDismissListener() {
                    @Override
                    public void onDismiss(DialogInterface d) {
                        phase[0] = 0;
                        timerHandler.removeCallbacksAndMessages(null);
                    }
                });

        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();

                        JSONArray arr;
                        try {
                            arr = new JSONArray(sp.getString(KEY_OP_REPS_JSON, "[]"));
                        } catch (Exception e) {
                            arr = new JSONArray();
                        }
                        final JSONArray finalArr = arr;

                        LinearLayout modeRow = new LinearLayout(activity);
                        modeRow.setOrientation(LinearLayout.HORIZONTAL);
                        modeRow.addView(
                                makePillBtn(
                                        activity,
                                        "FG / PAT (1.30s Goal)",
                                        !isPuntMode[0] ? GOLD : 0xFF162232,
                                        !isPuntMode[0] ? GOLD_DARK_FG : Color.WHITE,
                                        11.5f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                timerHandler.removeCallbacksAndMessages(null);
                                                isPuntMode[0] = false;
                                                phase[0] = 0;
                                                holdSplit[0] = 0f;
                                                totalOp[0] = 0f;
                                                tvClock.setText("0.00s");
                                                rebuild[0].run();
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        modeRow.addView(spaceH(activity, 8));
                        modeRow.addView(
                                makePillBtn(
                                        activity,
                                        "Punt Op (2.00s Goal)",
                                        isPuntMode[0] ? SKY : 0xFF162232,
                                        isPuntMode[0] ? GOLD_DARK_FG : Color.WHITE,
                                        11.5f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                timerHandler.removeCallbacksAndMessages(null);
                                                isPuntMode[0] = true;
                                                phase[0] = 0;
                                                holdSplit[0] = 0f;
                                                totalOp[0] = 0f;
                                                tvClock.setText("0.00s");
                                                rebuild[0].run();
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        body.addView(modeRow);
                        body.addView(spaceV(activity, 10));

                        float target = isPuntMode[0] ? 2.00f : 1.30f;
                        float warn = isPuntMode[0] ? 2.18f : 1.42f;
                        int gCol =
                                totalOp[0] <= 0f
                                        ? 0xFF9FB2C8
                                        : (totalOp[0] <= target
                                                ? EMERALD
                                                : (totalOp[0] <= warn ? GOLD : CRIMSON));
                        String gTxt =
                                totalOp[0] <= 0f
                                        ? String.format(
                                                Locale.US, "TARGET <= %.2fs OPERATION", target)
                                        : (totalOp[0] <= target
                                                ? "✓ ELITE OPERATION SPEED!"
                                                : (totalOp[0] <= warn
                                                        ? "PLAYABLE — TIGHTEN HOLD/STEPS"
                                                        : "⚠ BLOCK RISK — OVER THRESHOLD"));

                        LinearLayout hero = makeCard(activity, 0xFF0E1B28, gCol);
                        TextView tvG = makeLabel(activity, gTxt, 11.0f, gCol, true);
                        tvG.setGravity(Gravity.CENTER);
                        hero.addView(tvG);

                        if (tvClock.getParent() != null) {
                            ((ViewGroup) tvClock.getParent()).removeView(tvClock);
                        }
                        hero.addView(tvClock);

                        String splitLine =
                                "Snap->"
                                        + (isPuntMode[0] ? "Catch: " : "Hold: ")
                                        + (holdSplit[0] > 0f
                                                ? String.format(Locale.US, "%.2fs", holdSplit[0])
                                                : "—")
                                        + "   •   Handling->Kick: "
                                        + (phase[0] == 3 && holdSplit[0] > 0f
                                                ? String.format(
                                                        Locale.US,
                                                        "%.2fs",
                                                        Math.max(0f, totalOp[0] - holdSplit[0]))
                                                : "—");
                        TextView tvSp = makeLabel(activity, splitLine, 11.5f, 0xFFD5E1EF, false);
                        tvSp.setGravity(Gravity.CENTER);
                        hero.addView(tvSp);
                        hero.addView(spaceV(activity, 10));

                        String trigLbl =
                                (phase[0] == 0 || phase[0] == 3)
                                        ? "1. TAP ON SNAP ▶"
                                        : (phase[0] == 1
                                                ? (isPuntMode[0]
                                                        ? "2. TAP ON PUNTER CATCH ⏱"
                                                        : "2. TAP ON HOLD SPOT ⏱")
                                                : "3. TAP ON FOOT-TO-BALL ■");
                        int trigBg =
                                (phase[0] == 0 || phase[0] == 3)
                                        ? EMERALD
                                        : (phase[0] == 1 ? GOLD : CRIMSON);

                        LinearLayout ctrlRow = new LinearLayout(activity);
                        ctrlRow.setOrientation(LinearLayout.HORIZONTAL);
                        ctrlRow.addView(
                                makePillBtn(
                                        activity,
                                        trigLbl,
                                        trigBg,
                                        GOLD_DARK_FG,
                                        12.2f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                if (phase[0] == 0 || phase[0] == 3) {
                                                    startElapsed[0] = SystemClock.elapsedRealtime();
                                                    holdSplit[0] = 0f;
                                                    totalOp[0] = 0f;
                                                    phase[0] = 1;
                                                    if (soundEngine != null)
                                                        soundEngine.triggerTick();
                                                    rebuild[0].run();
                                                    timerHandler.postDelayed(tickTask[0], 25L);
                                                } else if (phase[0] == 1) {
                                                    holdSplit[0] =
                                                            (SystemClock.elapsedRealtime()
                                                                            - startElapsed[0])
                                                                    / 1000f;
                                                    phase[0] = 2;
                                                    if (soundEngine != null)
                                                        soundEngine.triggerTick();
                                                    rebuild[0].run();
                                                    timerHandler.postDelayed(tickTask[0], 25L);
                                                } else if (phase[0] == 2) {
                                                    timerHandler.removeCallbacksAndMessages(null);
                                                    totalOp[0] =
                                                            (SystemClock.elapsedRealtime()
                                                                            - startElapsed[0])
                                                                    / 1000f;
                                                    phase[0] = 3;
                                                    tvClock.setText(
                                                            String.format(
                                                                    Locale.US,
                                                                    "%.2fs",
                                                                    totalOp[0]));
                                                    if (soundEngine != null)
                                                        soundEngine.playEvent("whistle");
                                                    try {
                                                        JSONObject o = new JSONObject();
                                                        o.put(
                                                                "unit",
                                                                isPuntMode[0] ? "Punt" : "FG/PAT");
                                                        o.put(
                                                                "snap",
                                                                String.format(
                                                                        Locale.US,
                                                                        "%.2f",
                                                                        holdSplit[0]));
                                                        o.put(
                                                                "kick",
                                                                String.format(
                                                                        Locale.US,
                                                                        "%.2f",
                                                                        Math.max(
                                                                                0f,
                                                                                totalOp[0]
                                                                                        - holdSplit[
                                                                                                0])));
                                                        o.put(
                                                                "total",
                                                                String.format(
                                                                        Locale.US,
                                                                        "%.2f",
                                                                        totalOp[0]));
                                                        finalArr.put(o);
                                                        sp.edit()
                                                                .putString(
                                                                        KEY_OP_REPS_JSON,
                                                                        finalArr.toString())
                                                                .apply();
                                                    } catch (Exception ignored) {
                                                    }
                                                    rebuild[0].run();
                                                }
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.6f));
                        ctrlRow.addView(spaceH(activity, 8));
                        ctrlRow.addView(
                                makePillBtn(
                                        activity,
                                        "Reset",
                                        0xFF1A2535,
                                        Color.WHITE,
                                        11.5f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                timerHandler.removeCallbacksAndMessages(null);
                                                phase[0] = 0;
                                                holdSplit[0] = 0f;
                                                totalOp[0] = 0f;
                                                tvClock.setText("0.00s");
                                                rebuild[0].run();
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.7f));
                        hero.addView(ctrlRow);
                        body.addView(hero);
                        body.addView(spaceV(activity, 10));

                        LinearLayout repCard = makeCard(activity, 0xFF0E1722, 0x33FFFFFF);
                        repCard.addView(
                                makeLabel(
                                        activity,
                                        "VERIFIED OPERATION REPS (" + finalArr.length() + " SAVED)",
                                        10.5f,
                                        GOLD,
                                        true));
                        repCard.addView(spaceV(activity, 5));

                        if (finalArr.length() == 0) {
                            repCard.addView(
                                    makeLabel(
                                            activity,
                                            "0 reps logged yet — tap Snap -> Hold -> Kick above to record real splits.",
                                            11.8f,
                                            0xFF9FB2C8,
                                            false));
                        } else {
                            for (int i = finalArr.length() - 1;
                                    i >= Math.max(0, finalArr.length() - 8);
                                    i--) {
                                JSONObject o = finalArr.optJSONObject(i);
                                if (o == null) continue;
                                repCard.addView(
                                        makeLabel(
                                                activity,
                                                "#"
                                                        + (i + 1)
                                                        + " "
                                                        + o.optString("unit")
                                                        + " — Total "
                                                        + o.optString("total")
                                                        + "s  (Snap "
                                                        + o.optString("snap")
                                                        + "s • Kick "
                                                        + o.optString("kick")
                                                        + "s)",
                                                12.0f,
                                                Color.WHITE,
                                                true));
                                repCard.addView(spaceV(activity, 4));
                            }
                            repCard.addView(spaceV(activity, 6));
                            LinearLayout actRow = new LinearLayout(activity);
                            actRow.setOrientation(LinearLayout.HORIZONTAL);
                            actRow.addView(
                                    makePillBtn(
                                            activity,
                                            "Export Reps .CSV",
                                            0xFF172838,
                                            SKY,
                                            11.5f,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    StringBuilder sb = new StringBuilder();
                                                    sb.append(
                                                            "Rep,Unit,SnapToHoldSec,HoldToKickSec,TotalOpSec\n");
                                                    for (int i = 0; i < finalArr.length(); i++) {
                                                        JSONObject o = finalArr.optJSONObject(i);
                                                        if (o == null) continue;
                                                        sb.append(i + 1)
                                                                .append(",")
                                                                .append(
                                                                        csvEscape(
                                                                                o.optString(
                                                                                        "unit")))
                                                                .append(",")
                                                                .append(o.optString("snap"))
                                                                .append(",")
                                                                .append(o.optString("kick"))
                                                                .append(",")
                                                                .append(o.optString("total"))
                                                                .append("\n");
                                                    }
                                                    shareOrCopyCsv(
                                                            activity,
                                                            "Special Teams Op Times",
                                                            sb.toString());
                                                }
                                            }),
                                    new LinearLayout.LayoutParams(
                                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.3f));
                            actRow.addView(spaceH(activity, 8));
                            actRow.addView(
                                    makePillBtn(
                                            activity,
                                            "Clear (0)",
                                            0xFF2E151C,
                                            CRIMSON,
                                            11.5f,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    sp.edit()
                                                            .putString(KEY_OP_REPS_JSON, "[]")
                                                            .apply();
                                                    rebuild[0].run();
                                                }
                                            }),
                                    new LinearLayout.LayoutParams(
                                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.8f));
                            repCard.addView(actRow);
                        }
                        body.addView(repCard);
                    }
                };

        rebuild[0].run();
        dlg.show();
    }

    // =========================================================================
    // 2. WIND & HASH FIELD-GOAL TARGET ADVISOR (CUSTOM UPRIGHTS CANVAS)
    // =========================================================================
    private static final class FgUprightCanvasView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private float aimOffset = 0f;
        private boolean inRange = true;

        FgUprightCanvasView(Context ctx) {
            super(ctx);
        }

        void bind(float offset, boolean rangeOk) {
            this.aimOffset = offset;
            this.inRange = rangeOk;
            invalidate();
        }

        @Override
        protected void onMeasure(int wSpec, int hSpec) {
            int w = MeasureSpec.getSize(wSpec);
            if (w <= 0) w = dp(getContext(), 320);
            setMeasuredDimension(w, resolveSize(dp(getContext(), 165), hSpec));
        }

        @Override
        protected void onDraw(Canvas canvas) {
            int w = getWidth();
            int h = getHeight();
            canvas.drawColor(0xFF091420);

            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xFF154728);
            canvas.drawRect(0, h * 0.78f, w, h, paint);

            float leftX = w * 0.34f;
            float rightX = w * 0.66f;
            float crossY = h * 0.62f;
            float topY = h * 0.14f;

            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeWidth(dp(getContext(), 4.5f));
            paint.setColor(GOLD);
            canvas.drawLine(w * 0.5f, h * 0.85f, w * 0.5f, crossY, paint);
            canvas.drawLine(leftX, crossY, rightX, crossY, paint);
            canvas.drawLine(leftX, crossY, leftX, topY, paint);
            canvas.drawLine(rightX, crossY, rightX, topY, paint);

            float aimX = w * 0.5f + aimOffset * ((rightX - leftX) * 0.44f);
            float aimY = h * 0.38f;
            float r = dp(getContext(), 11f);
            paint.setStrokeWidth(dp(getContext(), 2.2f));
            paint.setColor(inRange ? EMERALD : CRIMSON);
            canvas.drawCircle(aimX, aimY, r, paint);
            canvas.drawLine(aimX - r * 1.4f, aimY, aimX + r * 1.4f, aimY, paint);
            canvas.drawLine(aimX, aimY - r * 1.4f, aimX, aimY + r * 1.4f, paint);
        }
    }

    public static void showWindAndHashFgAdvisorSheet(
            final Activity activity, final UiTheme theme, final GameState game) {
        LinearLayout body = new LinearLayout(activity);
        body.setOrientation(LinearLayout.VERTICAL);
        final Dialog dlg =
                createSheetDialog(
                        activity,
                        "4. POSITION UNITS, STATS, FILM & COMBINE",
                        "Wind & Hash FG Target Advisor",
                        body);

        final int fl = Math.max(40, game.fieldLength);
        final int distGoal =
                "home".equals(game.possession)
                        ? Math.max(1, game.ballOn)
                        : Math.max(1, fl - game.ballOn);

        final int[] kickerMax = {42};
        final int[] windMph = {10};
        final String[] hash = {"M"};
        final String[] windDir = {"L2R"}; // CALM, L2R, R2L, HEAD, TAIL
        final FgUprightCanvasView canvasView = new FgUprightCanvasView(activity);

        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();

                        int rawFg = distGoal + 17;
                        int effFg = rawFg;
                        if ("HEAD".equals(windDir[0])) effFg += Math.round(windMph[0] * 0.45f);
                        if ("TAIL".equals(windDir[0])) effFg -= Math.round(windMph[0] * 0.35f);
                        if (!"M".equals(hash[0])) effFg += 1;

                        float aim = 0f;
                        if ("L2R".equals(windDir[0])) aim -= Math.min(0.95f, windMph[0] / 18f);
                        if ("R2L".equals(windDir[0])) aim += Math.min(0.95f, windMph[0] / 18f);
                        if ("L".equals(hash[0])) aim += 0.14f;
                        if ("R".equals(hash[0])) aim -= 0.14f;
                        aim = Math.max(-1f, Math.min(1f, aim));

                        String aimTxt = "AIM DEAD CENTER PIPES";
                        if (aim <= -0.65f) aimTxt = "AIM INSIDE LEFT UPRIGHT";
                        else if (aim <= -0.22f) aimTxt = "AIM LEFT-CENTER THIRD";
                        else if (aim >= 0.65f) aimTxt = "AIM INSIDE RIGHT UPRIGHT";
                        else if (aim >= 0.22f) aimTxt = "AIM RIGHT-CENTER THIRD";

                        boolean ok = effFg <= kickerMax[0];
                        canvasView.bind(aim, ok);

                        LinearLayout banner =
                                makeCard(
                                        activity,
                                        ok ? 0xFF10281E : 0xFF33141D,
                                        ok ? EMERALD : CRIMSON);
                        banner.addView(
                                makeLabel(
                                        activity,
                                        "RAW FG: "
                                                + rawFg
                                                + " YDS  •  WIND-ADJUSTED: "
                                                + effFg
                                                + " YDS ("
                                                + (ok ? "IN RANGE" : "OUT OF RANGE")
                                                + ")",
                                        10.8f,
                                        GOLD,
                                        true));
                        banner.addView(makeLabel(activity, aimTxt, 15.0f, Color.WHITE, true));
                        body.addView(banner);
                        body.addView(spaceV(activity, 8));

                        if (canvasView.getParent() != null) {
                            ((ViewGroup) canvasView.getParent()).removeView(canvasView);
                        }
                        body.addView(canvasView);
                        body.addView(spaceV(activity, 8));

                        LinearLayout hRow = new LinearLayout(activity);
                        hRow.setOrientation(LinearLayout.HORIZONTAL);
                        final String[][] hashes = {
                            {"L", "Left Hash"}, {"M", "Middle"}, {"R", "Right Hash"}
                        };
                        for (int i = 0; i < hashes.length; i++) {
                            final String hId = hashes[i][0];
                            boolean sel = hId.equals(hash[0]);
                            hRow.addView(
                                    makePillBtn(
                                            activity,
                                            hashes[i][1],
                                            sel ? GOLD : 0xFF162232,
                                            sel ? GOLD_DARK_FG : Color.WHITE,
                                            11.2f,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    hash[0] = hId;
                                                    rebuild[0].run();
                                                }
                                            }),
                                    new LinearLayout.LayoutParams(
                                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                            if (i < 2) hRow.addView(spaceH(activity, 6));
                        }
                        body.addView(hRow);
                        body.addView(spaceV(activity, 7));

                        HorizontalScrollView wScroll = new HorizontalScrollView(activity);
                        wScroll.setHorizontalScrollBarEnabled(false);
                        LinearLayout wRow = new LinearLayout(activity);
                        wRow.setOrientation(LinearLayout.HORIZONTAL);
                        final String[][] wDirs = {
                            {"CALM", "Calm"},
                            {"L2R", "Wind L->R"},
                            {"R2L", "Wind R->L"},
                            {"HEAD", "Headwind"},
                            {"TAIL", "Tailwind"}
                        };
                        for (int i = 0; i < wDirs.length; i++) {
                            final String wId = wDirs[i][0];
                            boolean sel = wId.equals(windDir[0]);
                            wRow.addView(
                                    makePillBtn(
                                            activity,
                                            wDirs[i][1],
                                            sel ? SKY : 0xFF162232,
                                            sel ? GOLD_DARK_FG : Color.WHITE,
                                            11.0f,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    windDir[0] = wId;
                                                    rebuild[0].run();
                                                }
                                            }));
                            if (i < wDirs.length - 1) wRow.addView(spaceH(activity, 5));
                        }
                        wScroll.addView(wRow);
                        body.addView(wScroll);
                        body.addView(spaceV(activity, 8));

                        LinearLayout sliders = makeCard(activity, 0xFF101926, 0x33FFFFFF);
                        final TextView tvKm =
                                makeLabel(
                                        activity,
                                        "Kicker Max Range: " + kickerMax[0] + " yds",
                                        12.0f,
                                        GOLD,
                                        true);
                        SeekBar sbKm = new SeekBar(activity);
                        sbKm.setMax(42); // 20..62
                        sbKm.setProgress(kickerMax[0] - 20);
                        sbKm.setOnSeekBarChangeListener(
                                new SeekBar.OnSeekBarChangeListener() {
                                    @Override
                                    public void onProgressChanged(
                                            SeekBar s, int p, boolean fromUser) {
                                        kickerMax[0] = 20 + p;
                                        tvKm.setText("Kicker Max Range: " + kickerMax[0] + " yds");
                                    }

                                    @Override
                                    public void onStartTrackingTouch(SeekBar s) {}

                                    @Override
                                    public void onStopTrackingTouch(SeekBar s) {
                                        rebuild[0].run();
                                    }
                                });
                        sliders.addView(tvKm);
                        sliders.addView(sbKm);
                        sliders.addView(spaceV(activity, 6));

                        final TextView tvWm =
                                makeLabel(
                                        activity,
                                        "Wind Speed: " + windMph[0] + " mph",
                                        12.0f,
                                        SKY,
                                        true);
                        SeekBar sbWm = new SeekBar(activity);
                        sbWm.setMax(30);
                        sbWm.setProgress(windMph[0]);
                        sbWm.setOnSeekBarChangeListener(
                                new SeekBar.OnSeekBarChangeListener() {
                                    @Override
                                    public void onProgressChanged(
                                            SeekBar s, int p, boolean fromUser) {
                                        windMph[0] = p;
                                        tvWm.setText("Wind Speed: " + windMph[0] + " mph");
                                    }

                                    @Override
                                    public void onStartTrackingTouch(SeekBar s) {}

                                    @Override
                                    public void onStopTrackingTouch(SeekBar s) {
                                        rebuild[0].run();
                                    }
                                });
                        sliders.addView(tvWm);
                        sliders.addView(sbWm);
                        body.addView(sliders);
                    }
                };

        rebuild[0].run();
        dlg.show();
    }

    // =========================================================================
    // 3. KICKOFF & PUNT RETURN BLOCKING SCHEME CANVAS
    // =========================================================================
    private static final String[] RET_NAMES = {
        "Middle Wedge Kick Return",
        "Left Wall Punt Return",
        "Right Bounce Return",
        "Hands-Team Onside Box"
    };
    private static final String[] RET_CUES = {
        "Front-5 drop to 25-yd line and pin R3/L3 outward; FB & TE form 2-man alley wedge between hashes.",
        "Vice jammers force left gunner wide; 4 interior linemen sprint to left numbers to build vertical wall.",
        "Fake middle 2 steps to freeze interior coverage, then bounce outside right numbers behind 3-man wall.",
        "6-4-1 Hands setup: Front-6 block kicking defenders at 11 yds while 2nd-wave WRs high-point the hop."
    };

    private static final float[][][] RET_LANES = {
        {{0.50f, 0.88f}, {0.50f, 0.56f}, {0.50f, 0.16f}},
        {{0.50f, 0.88f}, {0.30f, 0.68f}, {0.18f, 0.16f}},
        {{0.50f, 0.88f}, {0.50f, 0.74f}, {0.74f, 0.58f}, {0.82f, 0.16f}},
        {{0.50f, 0.54f}, {0.50f, 0.46f}}
    };

    private static final float[][][] RET_BLOCKS = {
        {
            {0.22f, 0.48f, 0.16f, 0.44f}, {0.36f, 0.48f, 0.30f, 0.44f},
            {0.64f, 0.48f, 0.70f, 0.44f}, {0.78f, 0.48f, 0.84f, 0.44f},
            {0.45f, 0.64f, 0.45f, 0.50f}, {0.55f, 0.64f, 0.55f, 0.50f}
        },
        {
            {0.16f, 0.38f, 0.11f, 0.38f}, {0.28f, 0.46f, 0.34f, 0.46f},
            {0.28f, 0.58f, 0.34f, 0.58f}, {0.28f, 0.70f, 0.34f, 0.70f},
            {0.82f, 0.38f, 0.86f, 0.42f}
        },
        {
            {0.84f, 0.38f, 0.90f, 0.38f}, {0.72f, 0.46f, 0.66f, 0.46f},
            {0.72f, 0.58f, 0.66f, 0.58f}, {0.72f, 0.70f, 0.66f, 0.70f},
            {0.20f, 0.38f, 0.15f, 0.42f}
        },
        {
            {0.16f, 0.42f, 0.16f, 0.35f}, {0.30f, 0.42f, 0.30f, 0.35f},
            {0.44f, 0.42f, 0.44f, 0.35f}, {0.56f, 0.42f, 0.56f, 0.35f},
            {0.70f, 0.42f, 0.70f, 0.35f}, {0.84f, 0.42f, 0.84f, 0.35f}
        }
    };

    private static final class ReturnSchemeCanvasView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private int idx = 0;

        ReturnSchemeCanvasView(Context ctx) {
            super(ctx);
        }

        void setScheme(int i) {
            this.idx = i;
            invalidate();
        }

        @Override
        protected void onMeasure(int wSpec, int hSpec) {
            int w = MeasureSpec.getSize(wSpec);
            if (w <= 0) w = dp(getContext(), 320);
            setMeasuredDimension(w, resolveSize(dp(getContext(), 185), hSpec));
        }

        @Override
        protected void onDraw(Canvas canvas) {
            int w = getWidth();
            int h = getHeight();
            canvas.drawColor(0xFF134227);

            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(dp(getContext(), 1.1f));
            paint.setColor(0x38FFFFFF);
            for (int y = 1; y <= 4; y++) {
                float py = (y / 5f) * h;
                canvas.drawLine(dp(getContext(), 10), py, w - dp(getContext(), 10), py, paint);
            }

            float[][] lane = RET_LANES[idx];
            path.reset();
            for (int i = 0; i < lane.length; i++) {
                if (i == 0) path.moveTo(lane[i][0] * w, lane[i][1] * h);
                else path.lineTo(lane[i][0] * w, lane[i][1] * h);
            }
            paint.setStrokeWidth(dp(getContext(), 3.2f));
            paint.setColor(GOLD);
            canvas.drawPath(path, paint);

            paint.setStyle(Paint.Style.FILL);
            canvas.drawCircle(lane[0][0] * w, lane[0][1] * h, dp(getContext(), 9.5f), paint);

            float[][] blocks = RET_BLOCKS[idx];
            for (float[] b : blocks) {
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(dp(getContext(), 2.4f));
                paint.setColor(EMERALD);
                canvas.drawLine(b[0] * w, b[1] * h, b[2] * w, b[3] * h, paint);
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(0xFF0B1623);
                canvas.drawCircle(b[0] * w, b[1] * h, dp(getContext(), 8.5f), paint);
                paint.setStyle(Paint.Style.STROKE);
                paint.setColor(EMERALD);
                canvas.drawCircle(b[0] * w, b[1] * h, dp(getContext(), 8.5f), paint);
            }
        }
    }

    public static void showReturnSchemeCanvasSheet(
            final Activity activity, final UiTheme theme) {
        LinearLayout body = new LinearLayout(activity);
        body.setOrientation(LinearLayout.VERTICAL);
        final Dialog dlg =
                createSheetDialog(
                        activity,
                        "3. COACHING, PLAYBOOK & SUBSTITUTIONS",
                        "Kickoff & Punt Return Scheme Board",
                        body);

        final int[] activeIdx = {0};
        final ReturnSchemeCanvasView canvasView = new ReturnSchemeCanvasView(activity);

        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        HorizontalScrollView hsv = new HorizontalScrollView(activity);
                        hsv.setHorizontalScrollBarEnabled(false);
                        LinearLayout row = new LinearLayout(activity);
                        row.setOrientation(LinearLayout.HORIZONTAL);
                        for (int i = 0; i < RET_NAMES.length; i++) {
                            final int pick = i;
                            boolean sel = activeIdx[0] == i;
                            row.addView(
                                    makePillBtn(
                                            activity,
                                            RET_NAMES[i],
                                            sel ? GOLD : 0xFF162232,
                                            sel ? GOLD_DARK_FG : Color.WHITE,
                                            11.2f,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    activeIdx[0] = pick;
                                                    canvasView.setScheme(pick);
                                                    rebuild[0].run();
                                                }
                                            }));
                            if (i < RET_NAMES.length - 1) row.addView(spaceH(activity, 6));
                        }
                        hsv.addView(row);
                        body.addView(hsv);
                        body.addView(spaceV(activity, 8));

                        if (canvasView.getParent() != null) {
                            ((ViewGroup) canvasView.getParent()).removeView(canvasView);
                        }
                        body.addView(canvasView);
                        body.addView(spaceV(activity, 8));

                        LinearLayout note = makeCard(activity, 0xFF101926, 0x33FFFFFF);
                        note.addView(
                                makeLabel(
                                        activity,
                                        "UNIT BLOCKING ASSIGNMENT",
                                        10.5f,
                                        GOLD,
                                        true));
                        note.addView(spaceV(activity, 3));
                        note.addView(
                                makeLabel(
                                        activity,
                                        RET_CUES[activeIdx[0]],
                                        12.0f,
                                        0xFFD5E1EF,
                                        false));
                        body.addView(note);
                    }
                };

        rebuild[0].run();
        dlg.show();
    }

    // =========================================================================
    // 4. YOUTH DECLARED-PUNT & FREE-KICK WALK-OFF HELPER (1-TAP LIVE APPLY)
    // =========================================================================
    public static void showYouthSpecialTeamsWalkOffSheet(
            final Activity activity,
            final UiTheme theme,
            final GameState game,
            final WalkOffApplyCallback cb) {
        LinearLayout body = new LinearLayout(activity);
        body.setOrientation(LinearLayout.VERTICAL);
        final Dialog dlg =
                createSheetDialog(
                        activity,
                        "1. GAME CONTROL, CLOCKS & OFFICIATING",
                        "Youth Declared-Punt Walk-Off Helper",
                        body);

        final int fl = Math.max(40, game.fieldLength);
        final boolean shortField = fl <= 60;
        final String curSide = "home".equals(game.possession) ? "home" : "away";
        final String nextSide = "away".equals(curSide) ? "home" : "away";
        final String nextTeam = "home".equals(nextSide) ? game.homeName : game.awayName;
        final int[] walkYds = {shortField ? 20 : 25};

        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();

                        int dir = "away".equals(curSide) ? 1 : -1;
                        int floor = shortField ? 5 : 20;
                        int raw = game.ballOn + dir * walkYds[0];
                        final int spot =
                                "home".equals(nextSide)
                                        ? Math.min(fl - floor, Math.max(1, raw))
                                        : Math.max(floor, Math.min(fl - 1, raw));
                        String spotReadout =
                                Wave28FastBreakErgonomicsSuite.formatFootballYardSpotFor(
                                        fl, spot, nextSide);

                        LinearLayout hero = makeCard(activity, 0xFF1A180D, GOLD);
                        hero.addView(
                                makeLabel(
                                        activity,
                                        "DECLARED NO-RUSH PUNT WALK-OFF PREVIEW",
                                        10.5f,
                                        GOLD,
                                        true));
                        hero.addView(spaceV(activity, 4));
                        hero.addView(
                                makeLabel(
                                        activity,
                                        "+"
                                                + walkYds[0]
                                                + " Yd Walk-Off -> "
                                                + nextTeam
                                                + " 1st & 10 at "
                                                + spotReadout,
                                        14.5f,
                                        Color.WHITE,
                                        true));
                        hero.addView(spaceV(activity, 3));
                        hero.addView(
                                makeLabel(
                                        activity,
                                        "Protects youth snappers/punters under BAYFL Rookie, Peewee & Flag declared-punt rules.",
                                        11.5f,
                                        0xFFD5E1EF,
                                        false));
                        body.addView(hero);
                        body.addView(spaceV(activity, 10));

                        final int[] opts = {15, 20, 25, 30};
                        final String[] lbls = {
                            "+15y Short Field",
                            "+20y Rookie Walk-Off",
                            "+25y Peewee Walk-Off",
                            "+30y BAYFL Flag Punt"
                        };
                        for (int i = 0; i < opts.length; i += 2) {
                            LinearLayout r = new LinearLayout(activity);
                            r.setOrientation(LinearLayout.HORIZONTAL);
                            for (int j = 0; j < 2; j++) {
                                final int pick = opts[i + j];
                                boolean sel = walkYds[0] == pick;
                                r.addView(
                                        makePillBtn(
                                                activity,
                                                lbls[i + j],
                                                sel ? GOLD : 0xFF162232,
                                                sel ? GOLD_DARK_FG : Color.WHITE,
                                                11.2f,
                                                new View.OnClickListener() {
                                                    @Override
                                                    public void onClick(View v) {
                                                        walkYds[0] = pick;
                                                        rebuild[0].run();
                                                    }
                                                }),
                                        new LinearLayout.LayoutParams(
                                                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                                if (j == 0) r.addView(spaceH(activity, 8));
                            }
                            body.addView(r);
                            body.addView(spaceV(activity, 7));
                        }

                        body.addView(spaceV(activity, 4));
                        body.addView(
                                makePillBtn(
                                        activity,
                                        "✓ Walk Off +"
                                                + walkYds[0]
                                                + " Yds & Flip Ball to "
                                                + nextTeam,
                                        EMERALD,
                                        GOLD_DARK_FG,
                                        12.8f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                if (cb != null) {
                                                    cb.onApplyWalkOff(
                                                            nextSide,
                                                            spot,
                                                            "Declared Punt Walk-Off (+"
                                                                    + walkYds[0]
                                                                    + " yds)");
                                                }
                                                dlg.dismiss();
                                            }
                                        }));
                    }
                };

        rebuild[0].run();
        dlg.show();
    }

    // =========================================================================
    // 5. NET PUNT & STARTING FIELD-POSITION LEDGER (STARTS AT 0 + .CSV)
    // =========================================================================
    public static void showNetPuntFieldPosLedgerSheet(
            final Activity activity, final UiTheme theme, final GameState game) {
        final SharedPreferences sp =
                activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        LinearLayout body = new LinearLayout(activity);
        body.setOrientation(LinearLayout.VERTICAL);
        final Dialog dlg =
                createSheetDialog(
                        activity,
                        "4. POSITION UNITS, STATS, FILM & COMBINE",
                        "Net Punt & Field-Position Ledger",
                        body);

        final String[] outcomes = {"Return / Fair Catch", "Inside-20 Pin", "Touchback"};
        final int[] outIdx = {0};

        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();

                        JSONArray arr;
                        try {
                            arr = new JSONArray(sp.getString(KEY_PUNT_LEDGER_JSON, "[]"));
                        } catch (Exception e) {
                            arr = new JSONArray();
                        }
                        final JSONArray finalArr = arr;

                        int sumGross = 0;
                        int sumNet = 0;
                        int in20 = 0;
                        int tbs = 0;
                        for (int i = 0; i < finalArr.length(); i++) {
                            JSONObject o = finalArr.optJSONObject(i);
                            if (o == null) continue;
                            sumGross += o.optInt("gross", 0);
                            sumNet += o.optInt("net", 0);
                            String oc = o.optString("outcome");
                            if ("Inside-20 Pin".equals(oc)) in20++;
                            if ("Touchback".equals(oc)) tbs++;
                        }
                        String gAvg =
                                finalArr.length() > 0
                                        ? String.format(
                                                Locale.US,
                                                "%.1f",
                                                sumGross / (float) finalArr.length())
                                        : "0.0";
                        String nAvg =
                                finalArr.length() > 0
                                        ? String.format(
                                                Locale.US,
                                                "%.1f",
                                                sumNet / (float) finalArr.length())
                                        : "0.0";

                        LinearLayout summary = makeCard(activity, 0xFF0E1D28, EMERALD);
                        summary.addView(
                                makeLabel(
                                        activity,
                                        "PUNTS: "
                                                + finalArr.length()
                                                + "  •  GROSS AVG: "
                                                + gAvg
                                                + "y  •  NET AVG: "
                                                + nAvg
                                                + "y  •  IN-20 / TB: "
                                                + in20
                                                + "/"
                                                + tbs,
                                        11.8f,
                                        Color.WHITE,
                                        true));
                        body.addView(summary);
                        body.addView(spaceV(activity, 10));

                        LinearLayout form = makeCard(activity, 0xFF101926, 0x38FCC934);
                        final EditText etGross =
                                makeInput(
                                        activity,
                                        "Gross Punt Yds (e.g. 41)",
                                        "",
                                        InputType.TYPE_CLASS_NUMBER);
                        final EditText etRet =
                                makeInput(
                                        activity,
                                        "Return Yds (0 if Fair Catch)",
                                        "",
                                        InputType.TYPE_CLASS_NUMBER
                                                | InputType.TYPE_NUMBER_FLAG_SIGNED);
                        form.addView(etGross);
                        form.addView(spaceV(activity, 6));
                        form.addView(etRet);
                        form.addView(spaceV(activity, 6));

                        LinearLayout oRow = new LinearLayout(activity);
                        oRow.setOrientation(LinearLayout.HORIZONTAL);
                        for (int i = 0; i < outcomes.length; i++) {
                            final int pick = i;
                            boolean sel = outIdx[0] == i;
                            oRow.addView(
                                    makePillBtn(
                                            activity,
                                            outcomes[i],
                                            sel ? GOLD : 0xFF162232,
                                            sel ? GOLD_DARK_FG : Color.WHITE,
                                            10.5f,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    outIdx[0] = pick;
                                                    rebuild[0].run();
                                                }
                                            }),
                                    new LinearLayout.LayoutParams(
                                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                            if (i < outcomes.length - 1) oRow.addView(spaceH(activity, 5));
                        }
                        form.addView(oRow);
                        form.addView(spaceV(activity, 8));

                        form.addView(
                                makePillBtn(
                                        activity,
                                        "+ Log Punt / Field-Position Play",
                                        EMERALD,
                                        GOLD_DARK_FG,
                                        12.2f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                String gRaw = etGross.getText().toString().trim();
                                                if (gRaw.isEmpty()) {
                                                    Toast.makeText(
                                                                    activity,
                                                                    "Enter gross punt yards first",
                                                                    Toast.LENGTH_SHORT)
                                                            .show();
                                                    return;
                                                }
                                                try {
                                                    int gr = Integer.parseInt(gRaw);
                                                    String rRaw = etRet.getText().toString().trim();
                                                    int ret =
                                                            outIdx[0] == 2
                                                                    ? 20
                                                                    : (rRaw.isEmpty()
                                                                            ? 0
                                                                            : Integer.parseInt(
                                                                                    rRaw));
                                                    JSONObject o = new JSONObject();
                                                    o.put("period", game.period);
                                                    o.put("gross", gr);
                                                    o.put("ret", ret);
                                                    o.put("net", gr - ret);
                                                    o.put("outcome", outcomes[outIdx[0]]);
                                                    finalArr.put(o);
                                                    sp.edit()
                                                            .putString(
                                                                    KEY_PUNT_LEDGER_JSON,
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
                                            "0 punts logged yet — starts cleanly at 0.0 yds.",
                                            11.8f,
                                            0xFF9FB2C8,
                                            false));
                        } else {
                            for (int i = finalArr.length() - 1; i >= 0; i--) {
                                JSONObject o = finalArr.optJSONObject(i);
                                if (o == null) continue;
                                listCard.addView(
                                        makeLabel(
                                                activity,
                                                "#"
                                                        + (i + 1)
                                                        + " (P"
                                                        + o.optInt("period", 1)
                                                        + ") • "
                                                        + o.optString("outcome")
                                                        + " — Gross "
                                                        + o.optInt("gross")
                                                        + "y / Net "
                                                        + o.optInt("net")
                                                        + "y",
                                                12.0f,
                                                Color.WHITE,
                                                true));
                                if (i > 0) listCard.addView(spaceV(activity, 5));
                            }
                            listCard.addView(spaceV(activity, 8));
                            LinearLayout actRow = new LinearLayout(activity);
                            actRow.setOrientation(LinearLayout.HORIZONTAL);
                            actRow.addView(
                                    makePillBtn(
                                            activity,
                                            "Export Ledger .CSV",
                                            0xFF172838,
                                            SKY,
                                            11.5f,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    StringBuilder sb = new StringBuilder();
                                                    sb.append(
                                                            "PuntNum,Period,GrossYds,ReturnOrTbYds,NetYds,Outcome\n");
                                                    for (int i = 0; i < finalArr.length(); i++) {
                                                        JSONObject o = finalArr.optJSONObject(i);
                                                        if (o == null) continue;
                                                        sb.append(i + 1)
                                                                .append(",")
                                                                .append(o.optInt("period", 1))
                                                                .append(",")
                                                                .append(o.optInt("gross", 0))
                                                                .append(",")
                                                                .append(o.optInt("ret", 0))
                                                                .append(",")
                                                                .append(o.optInt("net", 0))
                                                                .append(",")
                                                                .append(
                                                                        csvEscape(
                                                                                o.optString(
                                                                                        "outcome")))
                                                                .append("\n");
                                                    }
                                                    shareOrCopyCsv(
                                                            activity,
                                                            "Special Teams Net Punt Ledger",
                                                            sb.toString());
                                                }
                                            }),
                                    new LinearLayout.LayoutParams(
                                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.3f));
                            actRow.addView(spaceH(activity, 8));
                            actRow.addView(
                                    makePillBtn(
                                            activity,
                                            "Clear (0)",
                                            0xFF2E151C,
                                            CRIMSON,
                                            11.5f,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    sp.edit()
                                                            .putString(KEY_PUNT_LEDGER_JSON, "[]")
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
    // 6. ONSIDE KICK & HANDS-TEAM SITUATIONAL CHECKLIST
    // =========================================================================
    private static final String[][] ONSIDE_CHECKS = {
        {
            "sym_4x4",
            "Kicking Alignment Symmetry (Min 4 Per Side)",
            "NFHS / NCAA / NFL: At least 4 kicking-team players on each side of kicker; <=5 yds running start."
        },
        {
            "no_popup",
            "No High-Bounce Pop-Up Kick Into Contact",
            "NFHS & NCAA: Driving ball straight into turf for high pop-up grants receiving team protection."
        },
        {
            "ten_yd_zone",
            "10-Yard Restraining Zone Touch Rule",
            "Kicking team CANNOT touch or block inside 10-yd zone until ball travels 10 yds OR receiver touches it."
        },
        {
            "hands_641",
            "Hands-Team 6-4-1 Personnel Deployed",
            "Best 6 blockers on front line to seal rushers; best 4 WRs/TEs at +13 yds to high-point hop."
        },
        {
            "oob_penalty",
            "Sideline Out-of-Bounds Safeguard",
            "Untouched free kick OOB spots receiving offense 25-30 yds from kick line (or +5 yd re-kick)."
        }
    };

    public static void showOnsideHandsChecklistSheet(
            final Activity activity, final UiTheme theme) {
        final SharedPreferences sp =
                activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        LinearLayout body = new LinearLayout(activity);
        body.setOrientation(LinearLayout.VERTICAL);
        final Dialog dlg =
                createSheetDialog(
                        activity,
                        "3. COACHING, PLAYBOOK & SUBSTITUTIONS",
                        "Onside Kick & Hands-Team Checklist",
                        body);

        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();

                        JSONObject state;
                        try {
                            state = new JSONObject(sp.getString(KEY_HANDS_CHECKS_JSON, "{}"));
                        } catch (Exception e) {
                            state = new JSONObject();
                        }
                        final JSONObject finalState = state;

                        int done = 0;
                        for (String[] row : ONSIDE_CHECKS) {
                            if (finalState.optBoolean(row[0], false)) done++;
                        }

                        LinearLayout top = makeCard(activity, 0xFF10241B, EMERALD);
                        LinearLayout tRow = new LinearLayout(activity);
                        tRow.setOrientation(LinearLayout.HORIZONTAL);
                        tRow.setGravity(Gravity.CENTER_VERTICAL);
                        tRow.addView(
                                makeLabel(
                                        activity,
                                        "HANDS / ONSIDE READINESS: "
                                                + done
                                                + "/"
                                                + ONSIDE_CHECKS.length,
                                        12.5f,
                                        EMERALD,
                                        true),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        tRow.addView(
                                makePillBtn(
                                        activity,
                                        "Reset",
                                        0xFF182536,
                                        Color.WHITE,
                                        11.0f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                sp.edit()
                                                        .putString(KEY_HANDS_CHECKS_JSON, "{}")
                                                        .apply();
                                                rebuild[0].run();
                                            }
                                        }));
                        top.addView(tRow);
                        body.addView(top);
                        body.addView(spaceV(activity, 8));

                        for (final String[] row : ONSIDE_CHECKS) {
                            final boolean checked = finalState.optBoolean(row[0], false);
                            LinearLayout card =
                                    makeCard(
                                            activity,
                                            checked ? 0xFF122C22 : 0xFF0F1824,
                                            checked ? EMERALD : 0x33FFFFFF);
                            card.addView(
                                    makeLabel(
                                            activity,
                                            (checked ? "✓ " : "○ ") + row[1],
                                            13.0f,
                                            checked ? EMERALD : GOLD,
                                            true));
                            card.addView(spaceV(activity, 3));
                            card.addView(makeLabel(activity, row[2], 11.8f, 0xFFD5E1EF, false));
                            card.setOnClickListener(
                                    new View.OnClickListener() {
                                        @Override
                                        public void onClick(View v) {
                                            try {
                                                finalState.put(row[0], !checked);
                                                sp.edit()
                                                        .putString(
                                                                KEY_HANDS_CHECKS_JSON,
                                                                finalState.toString())
                                                        .apply();
                                                rebuild[0].run();
                                            } catch (Exception ignored) {
                                            }
                                        }
                                    });
                            body.addView(card);
                            body.addView(spaceV(activity, 7));
                        }
                    }
                };

        rebuild[0].run();
        dlg.show();
    }
}
