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
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Sideline Family V5.0 Major Release (Wave 13) — Native Android 18 Suite for Google Pixel:
 * 1. 19-Division 2-Minute Drill & Victory-Formation Kneel-Down Calculator
 * 2. Special Teams Lab: Multi-Split Snap-to-Boot & Hang-Time Stopwatch + 2D Directional Kick Turf Map
 * 3. Visual Defensive Shell & QB Hot-Read Coverage Board (11v11, 7v7 & 5v5 Flag) + Scout Book Pin
 * 4. Multi-Parent "Press-Box Stat Crew" Split Mode (Offense Logger + Defense Tackle/Flag-Pull Logger via /api/press-box-crew)
 * 5. Laminated Coordinator Call Sheet & Two-Team Numerical Jersey Spotter PNG Generator
 * 6. Live Hub Quarter-by-Quarter Momentum Sparklines & Postseason / Bowl Matchup TV Center
 * Strictly zero artificial/pre-populated numbers or automatic Google Calendar writes.
 */
public final class Wave13V5MajorSuite {

    private static final String PREFS_NAME = "sideline_v5_major_suite_v1";
    private static final String KEY_ST_LOGS = "special_teams_logs_json";
    private static final String KEY_PB_ROOM = "pressbox_room_code";
    private static final String KEY_PB_NAME = "pressbox_spotter_name";
    private static final String KEY_PB_ROLE = "pressbox_role";
    private static final String KEY_CALL_SHEET = "coordinator_call_sheet_json";
    private static final String CLOUD_PRESSBOX_API =
            "https://sideline-family.cloud.run/api/press-box-crew";

    private static final String WAVE9_PREFS = "sideline_wave9_utility";
    private static final String WAVE9_SCOUT_KEY = "opponent_scout_notes_v1";

    private static final int GOLD = 0xFFFCC934;
    private static final int GOLD_DARK_FG = 0xFF10161E;
    private static final int EMERALD = 0xFF50E39A;
    private static final int CRIMSON = 0xFFFF5C6C;
    private static final int SKY = 0xFF38BDF8;
    private static final int DEEP_SURFACE = 0xFF070B10;
    private static final int CARD_SURFACE = 0xFF0F1722;

    private static final ExecutorService IO_POOL = Executors.newSingleThreadExecutor();
    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());

    private Wave13V5MajorSuite() {}

    private static int dp(Context ctx, float val) {
        return Math.round(
                TypedValue.applyDimension(
                        TypedValue.COMPLEX_UNIT_DIP, val, ctx.getResources().getDisplayMetrics()));
    }

    private static GradientDrawable roundedBg(
            int fill, int strokeColor, float radiusDp, Context ctx) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(fill);
        gd.setCornerRadius(dp(ctx, radiusDp));
        if (strokeColor != 0) {
            gd.setStroke(dp(ctx, 1f), strokeColor);
        }
        return gd;
    }

    private static TextView makePillBtn(
            Context ctx, String text, int bg, int fg, View.OnClickListener click) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextColor(fg);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(dp(ctx, 12), dp(ctx, 8), dp(ctx, 12), dp(ctx, 8));
        tv.setBackground(roundedBg(bg, 0x33FFFFFF, 999f, ctx));
        if (click != null) tv.setOnClickListener(click);
        return tv;
    }

    private static Dialog createBottomSheetDialog(
            Activity activity, String title, String subtitle) {
        final Dialog dlg = new Dialog(activity);
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout outer = new LinearLayout(activity);
        outer.setOrientation(LinearLayout.VERTICAL);
        outer.setBackground(roundedBg(DEEP_SURFACE, 0x33FFFFFF, 22f, activity));
        outer.setPadding(dp(activity, 16), dp(activity, 14), dp(activity, 16), dp(activity, 16));

        LinearLayout hdr = new LinearLayout(activity);
        hdr.setOrientation(LinearLayout.HORIZONTAL);
        hdr.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout titleCol = new LinearLayout(activity);
        titleCol.setOrientation(LinearLayout.VERTICAL);
        titleCol.setLayoutParams(
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView tvTitle = new TextView(activity);
        tvTitle.setText(title);
        tvTitle.setTextColor(Color.WHITE);
        tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17.5f);
        ProStudioUi.applyTabularDisplay(tvTitle, 0.02f);
        titleCol.addView(tvTitle);

        if (subtitle != null && !subtitle.isEmpty()) {
            TextView tvSub = new TextView(activity);
            tvSub.setText(subtitle);
            tvSub.setTextColor(0xFF93A5B8);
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
        body.setTag("v5_sheet_body");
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
        return (LinearLayout) dlg.getWindow().getDecorView().findViewWithTag("v5_sheet_body");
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

    private static String fmtClock(int sec) {
        int s = Math.max(0, sec);
        return String.format(Locale.US, "%d:%02d", s / 60, s % 60);
    }

    // =========================================================================
    // 1. 19-DIVISION 2-MINUTE DRILL & VICTORY-FORMATION KNEEL-DOWN CALCULATOR
    // =========================================================================

    private interface IntSliderCb {
        void onChanged(int val);
    }

    private static void addSliderRow(
            Context ctx,
            LinearLayout host,
            final String label,
            final int min,
            int max,
            int cur,
            final boolean asClock,
            final String suffix,
            final IntSliderCb cb) {
        final TextView tv = new TextView(ctx);
        tv.setText(label + ": " + (asClock ? fmtClock(cur) : (cur + suffix)));
        tv.setTextColor(Color.WHITE);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        host.addView(tv);

        SeekBar sb = new SeekBar(ctx);
        sb.setMax(max - min);
        sb.setProgress(Math.max(0, Math.min(max - min, cur - min)));
        sb.setOnSeekBarChangeListener(
                new SeekBar.OnSeekBarChangeListener() {
                    @Override
                    public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                        int v = min + progress;
                        tv.setText(label + ": " + (asClock ? fmtClock(v) : (v + suffix)));
                        if (fromUser) cb.onChanged(v);
                    }

                    @Override
                    public void onStartTrackingTouch(SeekBar seekBar) {}

                    @Override
                    public void onStopTrackingTouch(SeekBar seekBar) {}
                });
        host.addView(sb);
    }

    public static void showTwoMinuteAndKneelSheet(
            final Activity activity, final UiTheme theme, final GameState game) {
        final FootballRulesEngine.LevelSpec lvl = FootballRulesEngine.getLevelById(game.levelId);
        final Dialog dlg =
                createBottomSheetDialog(
                        activity,
                        "2-MINUTE DRILL & KNEEL-DOWN MATH",
                        lvl.shortName + " • End-of-Half / Victory Formation Clock Engine");
        final LinearLayout body = getBody(dlg);

        final boolean offHome = "home".equals(game.possession);
        final int[] stClock = new int[] {Math.max(5, Math.min(300, game.clockSeconds))};
        final int[] stDown = new int[] {Math.max(1, Math.min(4, game.down))};
        final int[] stOppTo =
                new int[] {Math.max(0, Math.min(3, offHome ? game.awayTimeouts : game.homeTimeouts))};
        final int[] stOwnTo =
                new int[] {Math.max(0, Math.min(3, offHome ? game.homeTimeouts : game.awayTimeouts))};
        final int[] stDiff =
                new int[] {
                    Math.max(
                            -21,
                            Math.min(
                                    21,
                                    offHome
                                            ? (game.homeScore - game.awayScore)
                                            : (game.awayScore - game.homeScore)))
                };
        int distToGoal =
                "away".equals(game.possession)
                        ? Math.max(1, game.fieldLength - game.ballOn)
                        : Math.max(1, game.ballOn);
        final int[] stYfog =
                new int[] {
                    Math.max(
                            5,
                            Math.min(
                                    95,
                                    game.fieldLength == 100
                                            ? distToGoal
                                            : (distToGoal * 100) / Math.max(1, game.fieldLength)))
                };

        final LinearLayout summaryHost = new LinearLayout(activity);
        summaryHost.setOrientation(LinearLayout.VERTICAL);
        body.addView(summaryHost);

        final LinearLayout stepsHost = new LinearLayout(activity);
        stepsHost.setOrientation(LinearLayout.VERTICAL);

        final Runnable refresh =
                new Runnable() {
                    @Override
                    public void run() {
                        summaryHost.removeAllViews();
                        stepsHost.removeAllViews();
                        FootballRulesEngine.VictoryKneelEvaluation ev =
                                FootballRulesEngine.evaluateVictoryKneelAndTwoMin(
                                        game.levelId,
                                        stClock[0],
                                        stDown[0],
                                        stOppTo[0],
                                        stOwnTo[0],
                                        stDiff[0],
                                        stYfog[0]);

                        LinearLayout hero = new LinearLayout(activity);
                        hero.setOrientation(LinearLayout.VERTICAL);
                        hero.setBackground(
                                roundedBg(
                                        ev.canKneelOut ? 0xFF10281E : 0xFF1F1C10,
                                        ev.canKneelOut ? EMERALD : GOLD,
                                        14f,
                                        activity));
                        hero.setPadding(
                                dp(activity, 14),
                                dp(activity, 12),
                                dp(activity, 14),
                                dp(activity, 12));

                        TextView kicker = new TextView(activity);
                        kicker.setText(
                                ev.levelName.toUpperCase(Locale.US)
                                        + " • "
                                        + ev.playClockSec
                                        + "S PLAY CLOCK"
                                        + (ev.hasTwoMinWarning ? " • 2:00 AUTO-STOP" : " • NO 2MW"));
                        kicker.setTextColor(GOLD);
                        kicker.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
                        ProStudioUi.applyMicroLabel(kicker);
                        hero.addView(kicker);

                        TextView mainCall = new TextView(activity);
                        if (stDiff[0] > 0) {
                            mainCall.setText(
                                    ev.canKneelOut
                                            ? "VICTORY FORMATION CLINCHED — KNEEL OUT"
                                            : ("NEED 1ST DOWN — "
                                                    + fmtClock(ev.clockAfterSeriesSec)
                                                    + " LEFT AFTER KNEELS"));
                        } else {
                            mainCall.setText(
                                    "2-MIN HURRY-UP — ~" + ev.estHurrySnaps + " SNAPS AVAILABLE");
                        }
                        mainCall.setTextColor(ev.canKneelOut ? EMERALD : Color.WHITE);
                        mainCall.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f);
                        ProStudioUi.applyTabularDisplay(mainCall, 0.02f);
                        hero.addView(mainCall);

                        TextView sub = new TextView(activity);
                        String team = offHome ? game.homeName : game.awayName;
                        if (stDiff[0] > 0) {
                            sub.setText(
                                    team
                                            + " +"
                                            + stDiff[0]
                                            + " at "
                                            + fmtClock(stClock[0])
                                            + " • Down "
                                            + stDown[0]
                                            + " • Defense has "
                                            + stOppTo[0]
                                            + " TO");
                        } else {
                            sub.setText(
                                    team
                                            + " needs "
                                            + ev.ydsPerSnapForFg
                                            + " yds/snap for FG range or "
                                            + ev.ydsPerSnapForTd
                                            + " yds/snap for TD ("
                                            + stOwnTo[0]
                                            + " TO left)");
                        }
                        sub.setTextColor(0xFFDCE6F2);
                        sub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
                        hero.addView(sub);
                        summaryHost.addView(hero);

                        TextView stepHdr = new TextView(activity);
                        stepHdr.setText("SNAP-BY-SNAP KNEEL & TIMEOUT SEQUENCE");
                        stepHdr.setTextColor(EMERALD);
                        stepHdr.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
                        ProStudioUi.applyMicroLabel(stepHdr);
                        stepsHost.addView(stepHdr);

                        for (String line : ev.snapSteps) {
                            TextView row = new TextView(activity);
                            row.setText("• " + line);
                            row.setTextColor(0xFFE5EEF8);
                            row.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
                            row.setPadding(0, dp(activity, 4), 0, 0);
                            stepsHost.addView(row);
                        }

                        TextView defNote = new TextView(activity);
                        defNote.setText("Defensive Trigger: " + ev.defensiveTriggerNote);
                        defNote.setTextColor(GOLD);
                        defNote.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
                        defNote.setTypeface(Typeface.DEFAULT_BOLD);
                        defNote.setPadding(0, dp(activity, 8), 0, 0);
                        stepsHost.addView(defNote);
                    }
                };

        LinearLayout sliders = new LinearLayout(activity);
        sliders.setOrientation(LinearLayout.VERTICAL);
        sliders.setBackground(roundedBg(CARD_SURFACE, 0x22FFFFFF, 12f, activity));
        sliders.setPadding(dp(activity, 12), dp(activity, 10), dp(activity, 12), dp(activity, 10));
        LinearLayout.LayoutParams slLp =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slLp.topMargin = dp(activity, 10);

        addSliderRow(
                activity,
                sliders,
                "Game Clock",
                5,
                300,
                stClock[0],
                true,
                "",
                new IntSliderCb() {
                    @Override
                    public void onChanged(int val) {
                        stClock[0] = val;
                        refresh.run();
                    }
                });
        addSliderRow(
                activity,
                sliders,
                "Current Down",
                1,
                4,
                stDown[0],
                false,
                "",
                new IntSliderCb() {
                    @Override
                    public void onChanged(int val) {
                        stDown[0] = val;
                        refresh.run();
                    }
                });
        addSliderRow(
                activity,
                sliders,
                "Defense Timeouts",
                0,
                3,
                stOppTo[0],
                false,
                " TO",
                new IntSliderCb() {
                    @Override
                    public void onChanged(int val) {
                        stOppTo[0] = val;
                        refresh.run();
                    }
                });
        addSliderRow(
                activity,
                sliders,
                "Offense Timeouts",
                0,
                3,
                stOwnTo[0],
                false,
                " TO",
                new IntSliderCb() {
                    @Override
                    public void onChanged(int val) {
                        stOwnTo[0] = val;
                        refresh.run();
                    }
                });
        addSliderRow(
                activity,
                sliders,
                "Offense Score Margin",
                -21,
                21,
                stDiff[0],
                false,
                " pts",
                new IntSliderCb() {
                    @Override
                    public void onChanged(int val) {
                        stDiff[0] = val;
                        refresh.run();
                    }
                });
        body.addView(sliders, slLp);

        stepsHost.setBackground(roundedBg(CARD_SURFACE, 0x22FFFFFF, 12f, activity));
        stepsHost.setPadding(
                dp(activity, 12), dp(activity, 10), dp(activity, 12), dp(activity, 10));
        body.addView(stepsHost, slLp);

        refresh.run();
        dlg.show();
    }

    // =========================================================================
    // 2. SPECIAL TEAMS LAB: SNAP-TO-BOOT & HANG-TIME STOPWATCH + 2D KICK MAP
    // =========================================================================

    private static Bitmap renderSpecialTeamsBitmap(JSONArray logs) {
        int W = 960;
        int H = 400;
        Bitmap bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        c.drawColor(0xFF07131C);

        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(0xFF0D1B28);
        c.drawRect(0, 0, W, 72, p);
        p.setColor(GOLD);
        c.drawRect(0, 0, 12, 72, p);

        int opCnt = 0;
        double opSum = 0;
        int hgCnt = 0;
        double hgSum = 0;
        double netSum = 0;
        for (int i = 0; i < logs.length(); i++) {
            JSONObject o = logs.optJSONObject(i);
            if (o == null) continue;
            double op = o.optDouble("opSec", 0);
            double hg = o.optDouble("hangSec", 0);
            if (op > 0) {
                opCnt++;
                opSum += op;
            }
            if (hg > 0) {
                hgCnt++;
                hgSum += hg;
            }
            netSum += (o.optInt("grossYds", 0) - o.optInt("retYds", 0));
        }

        p.setColor(Color.WHITE);
        p.setTypeface(Typeface.DEFAULT_BOLD);
        p.setTextSize(22f);
        c.drawText("SPECIAL TEAMS LAB  •  DIRECTIONAL KICK & COFFIN-CORNER MAP", 28f, 32f, p);

        p.setColor(0xFF93A5B8);
        p.setTextSize(16f);
        String sOp = opCnt > 0 ? String.format(Locale.US, "%.2fs", opSum / opCnt) : "—";
        String sHg = hgCnt > 0 ? String.format(Locale.US, "%.2fs", hgSum / hgCnt) : "—";
        String sNt =
                logs.length() > 0
                        ? String.format(Locale.US, "%.1fy", netSum / logs.length())
                        : "—";
        c.drawText(
                "AVG SNAP-TO-BOOT: "
                        + sOp
                        + "   |   AVG HANG: "
                        + sHg
                        + "   |   AVG NET: "
                        + sNt
                        + " ("
                        + logs.length()
                        + " kicks)",
                28f,
                58f,
                p);

        float fx = 28f;
        float fy = 88f;
        float fw = W - 56f;
        float fh = H - 108f;
        p.setColor(0xFF0E281D);
        c.drawRoundRect(new RectF(fx, fy, fx + fw, fy + fh), 12f, 12f, p);
        p.setStyle(Paint.Style.STROKE);
        p.setColor(0x33FFFFFF);
        p.setStrokeWidth(2f);
        c.drawRoundRect(new RectF(fx, fy, fx + fw, fy + fh), 12f, 12f, p);

        float laneW = fw / 3f;
        p.setPathEffect(new DashPathEffect(new float[] {8f, 8f}, 0f));
        c.drawLine(fx + laneW, fy, fx + laneW, fy + fh, p);
        c.drawLine(fx + laneW * 2f, fy, fx + laneW * 2f, fy + fh, p);
        p.setPathEffect(null);

        p.setStyle(Paint.Style.FILL);
        p.setColor(0x77FFFFFF);
        p.setTextSize(14f);
        p.setTextAlign(Paint.Align.CENTER);
        c.drawText("LEFT COFFIN", fx + laneW * 0.5f, fy + 24f, p);
        c.drawText("MIDDLE LANE", fx + laneW * 1.5f, fy + 24f, p);
        c.drawText("RIGHT COFFIN", fx + laneW * 2.5f, fy + 24f, p);

        if (logs.length() == 0) {
            p.setTextSize(17f);
            c.drawText(
                    "0 kicks logged — tap SNAP -> BOOT -> LAND below to plot real kicks",
                    W / 2f,
                    fy + fh / 2f,
                    p);
            p.setTextAlign(Paint.Align.LEFT);
            return bmp;
        }

        p.setTextAlign(Paint.Align.LEFT);
        int start = Math.max(0, logs.length() - 20);
        for (int i = start; i < logs.length(); i++) {
            JSONObject k = logs.optJSONObject(i);
            if (k == null) continue;
            String ln = k.optString("lane", "M");
            int lIdx = "L".equals(ln) ? 0 : ("R".equals(ln) ? 2 : 1);
            float jitter = ((i % 5) - 2) * 22f;
            float px = fx + lIdx * laneW + laneW / 2f + jitter;
            float depthFrac = Math.max(0.12f, Math.min(0.9f, k.optInt("grossYds", 40) / 70f));
            float py = fy + fh - depthFrac * (fh - 42f);

            p.setColor(GOLD);
            c.drawCircle(px, py, 10f, p);
            p.setColor(Color.WHITE);
            p.setTextSize(13f);
            int net = k.optInt("grossYds", 0) - k.optInt("retYds", 0);
            double hg = k.optDouble("hangSec", 0);
            c.drawText(
                    net + "y" + (hg > 0 ? String.format(Locale.US, " (%.1fs)", hg) : ""),
                    px + 13f,
                    py + 4f,
                    p);
        }
        return bmp;
    }

    public static void showSpecialTeamsLabSheet(
            final Activity activity, final UiTheme theme, final GameState game) {
        final Dialog dlg =
                createBottomSheetDialog(
                        activity,
                        "SPECIAL TEAMS LAB & HANG-TIME",
                        "Snap-to-Boot Operation + Hang-Time Stopwatch & 2D Coffin Map");
        final LinearLayout body = getBody(dlg);
        final SharedPreferences prefs =
                activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);

        final int[] phase = new int[] {0}; // 0=idle, 1=snapped, 2=booted
        final long[] snapMs = new long[] {0L};
        final long[] bootMs = new long[] {0L};
        final double[] lastOp = new double[] {0.0};
        final double[] lastHang = new double[] {0.0};
        final String[] lane = new String[] {"L"};
        final Bitmap[] latestBmp = new Bitmap[] {null};

        final Runnable[] render = new Runnable[1];
        render[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        JSONArray logs;
                        try {
                            logs = new JSONArray(prefs.getString(KEY_ST_LOGS, "[]"));
                        } catch (Exception e) {
                            logs = new JSONArray();
                        }

                        latestBmp[0] = renderSpecialTeamsBitmap(logs);
                        ImageView iv = new ImageView(activity);
                        iv.setAdjustViewBounds(true);
                        iv.setImageBitmap(latestBmp[0]);
                        body.addView(iv);

                        LinearLayout timerCard = new LinearLayout(activity);
                        timerCard.setOrientation(LinearLayout.VERTICAL);
                        timerCard.setBackground(roundedBg(CARD_SURFACE, GOLD, 12f, activity));
                        timerCard.setPadding(
                                dp(activity, 12),
                                dp(activity, 10),
                                dp(activity, 12),
                                dp(activity, 10));
                        LinearLayout.LayoutParams tcLp =
                                new LinearLayout.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.WRAP_CONTENT);
                        tcLp.topMargin = dp(activity, 10);

                        final TextView tvReadout = new TextView(activity);
                        tvReadout.setText(
                                String.format(
                                        Locale.US,
                                        "OPERATION: %s   •   HANG TIME: %s",
                                        lastOp[0] > 0
                                                ? String.format(Locale.US, "%.2fs", lastOp[0])
                                                : "—",
                                        lastHang[0] > 0
                                                ? String.format(Locale.US, "%.2fs", lastHang[0])
                                                : "—"));
                        tvReadout.setTextColor(Color.WHITE);
                        tvReadout.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
                        ProStudioUi.applyTabularDisplay(tvReadout, 0.02f);
                        timerCard.addView(tvReadout);

                        String btnLabel =
                                phase[0] == 0
                                        ? "1. TAP AT SNAP"
                                        : (phase[0] == 1
                                                ? "2. TAP AT BOOT / KICK"
                                                : "3. TAP AT CATCH / LAND");
                        TextView btnSplit =
                                makePillBtn(
                                        activity,
                                        btnLabel,
                                        GOLD,
                                        GOLD_DARK_FG,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                long now = SystemClock.elapsedRealtime();
                                                if (phase[0] == 0) {
                                                    snapMs[0] = now;
                                                    lastOp[0] = 0;
                                                    lastHang[0] = 0;
                                                    phase[0] = 1;
                                                } else if (phase[0] == 1) {
                                                    bootMs[0] = now;
                                                    lastOp[0] =
                                                            Math.max(
                                                                    0.05,
                                                                    (bootMs[0] - snapMs[0])
                                                                            / 1000.0);
                                                    phase[0] = 2;
                                                } else {
                                                    lastHang[0] =
                                                            Math.max(
                                                                    0.10,
                                                                    (now - bootMs[0]) / 1000.0);
                                                    phase[0] = 0;
                                                }
                                                render[0].run();
                                            }
                                        });
                        LinearLayout.LayoutParams spLp =
                                new LinearLayout.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.WRAP_CONTENT);
                        spLp.topMargin = dp(activity, 8);
                        timerCard.addView(btnSplit, spLp);

                        // Lane + Yards + Save Row
                        LinearLayout formRow = new LinearLayout(activity);
                        formRow.setOrientation(LinearLayout.HORIZONTAL);
                        formRow.setGravity(Gravity.CENTER_VERTICAL);
                        formRow.setPadding(0, dp(activity, 8), 0, 0);

                        final String[] lanes = {"L", "M", "R"};
                        final String[] laneNames = {"Left", "Mid", "Right"};
                        for (int i = 0; i < 3; i++) {
                            final String lid = lanes[i];
                            boolean sel = lid.equals(lane[0]);
                            TextView lb =
                                    makePillBtn(
                                            activity,
                                            laneNames[i],
                                            sel ? 0xFF1E3A5F : 0xFF1B2838,
                                            sel ? SKY : Color.WHITE,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    lane[0] = lid;
                                                    render[0].run();
                                                }
                                            });
                            LinearLayout.LayoutParams lp =
                                    new LinearLayout.LayoutParams(
                                            ViewGroup.LayoutParams.WRAP_CONTENT,
                                            ViewGroup.LayoutParams.WRAP_CONTENT);
                            lp.rightMargin = dp(activity, 4);
                            formRow.addView(lb, lp);
                        }

                        final EditText etGross = new EditText(activity);
                        etGross.setInputType(InputType.TYPE_CLASS_NUMBER);
                        etGross.setText("42");
                        etGross.setTextColor(Color.WHITE);
                        etGross.setGravity(Gravity.CENTER);
                        etGross.setBackground(roundedBg(0xFF09111A, 0x33FFFFFF, 8f, activity));
                        formRow.addView(
                                etGross,
                                new LinearLayout.LayoutParams(dp(activity, 52), dp(activity, 36)));

                        final JSONArray finalLogs = logs;
                        TextView btnLogKick =
                                makePillBtn(
                                        activity,
                                        "+ Log Kick",
                                        0xFF17362A,
                                        EMERALD,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                try {
                                                    int gy =
                                                            Integer.parseInt(
                                                                    etGross.getText()
                                                                            .toString()
                                                                            .trim());
                                                    JSONObject entry = new JSONObject();
                                                    entry.put("lane", lane[0]);
                                                    entry.put("opSec", lastOp[0]);
                                                    entry.put("hangSec", lastHang[0]);
                                                    entry.put("grossYds", gy);
                                                    entry.put("retYds", 0);
                                                    finalLogs.put(entry);
                                                    prefs.edit()
                                                            .putString(
                                                                    KEY_ST_LOGS,
                                                                    finalLogs.toString())
                                                            .apply();
                                                    phase[0] = 0;
                                                    render[0].run();
                                                } catch (Exception ignored) {
                                                }
                                            }
                                        });
                        LinearLayout.LayoutParams lkLp =
                                new LinearLayout.LayoutParams(
                                        ViewGroup.LayoutParams.WRAP_CONTENT,
                                        ViewGroup.LayoutParams.WRAP_CONTENT);
                        lkLp.leftMargin = dp(activity, 6);
                        formRow.addView(btnLogKick, lkLp);
                        timerCard.addView(formRow);
                        body.addView(timerCard, tcLp);

                        LinearLayout actRow = new LinearLayout(activity);
                        actRow.setOrientation(LinearLayout.HORIZONTAL);
                        actRow.setPadding(0, dp(activity, 8), 0, 0);
                        actRow.addView(
                                makePillBtn(
                                        activity,
                                        "Export Chart .PNG",
                                        GOLD,
                                        GOLD_DARK_FG,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                saveAndSharePng(
                                                        activity,
                                                        latestBmp[0],
                                                        "SidelineSpecialTeams",
                                                        "Special Teams Hang-Time & Coffin Map");
                                            }
                                        }));
                        TextView btnClr =
                                makePillBtn(
                                        activity,
                                        "Clear Log",
                                        0xFF331820,
                                        0xFFFFB4AB,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                prefs.edit().putString(KEY_ST_LOGS, "[]").apply();
                                                render[0].run();
                                            }
                                        });
                        btnClr.setLayoutParams(lkLp);
                        actRow.addView(btnClr);
                        body.addView(actRow);
                    }
                };
        render[0].run();
        dlg.show();
    }

    // =========================================================================
    // 3. VISUAL DEFENSIVE SHELL & QB HOT-READ COVERAGE BOARD (11v11 / 7v7 / FLAG)
    // =========================================================================

    private static Bitmap renderDefensiveShellBitmap(int shellIdx) {
        int W = 960;
        int H = 500;
        Bitmap bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        c.drawColor(0xFF0A2218);

        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.STROKE);
        p.setColor(0x24FFFFFF);
        p.setStrokeWidth(2f);
        for (int y = 70; y < H; y += 70) {
            c.drawLine(24, y, W - 24, y, p);
        }

        float losY = H * 0.78f;
        p.setColor(SKY);
        p.setStrokeWidth(4f);
        c.drawLine(24, losY, W - 24, losY, p);

        if (shellIdx == 5) {
            float rushY = H * 0.60f;
            p.setColor(GOLD);
            p.setPathEffect(new DashPathEffect(new float[] {10f, 8f}, 0f));
            c.drawLine(24, rushY, W - 24, rushY, p);
            p.setPathEffect(null);
        }

        // QB dot
        p.setStyle(Paint.Style.FILL);
        p.setColor(EMERALD);
        c.drawCircle(W * 0.5f, losY + 46f, 14f, p);

        float[][][] hotZonesByShell = {
            {{0.16f, 0.28f, 110f, 46f}, {0.50f, 0.65f, 165f, 32f}, {0.84f, 0.28f, 110f, 46f}},
            {{0.14f, 0.36f, 100f, 45f}, {0.50f, 0.22f, 110f, 45f}, {0.86f, 0.36f, 100f, 45f}},
            {{0.33f, 0.30f, 92f, 44f}, {0.67f, 0.30f, 92f, 44f}, {0.86f, 0.63f, 90f, 32f}},
            {{0.18f, 0.62f, 105f, 34f}, {0.50f, 0.46f, 130f, 36f}, {0.82f, 0.62f, 105f, 34f}},
            {{0.50f, 0.52f, 210f, 46f}},
            {{0.18f, 0.28f, 110f, 45f}, {0.35f, 0.66f, 115f, 32f}, {0.82f, 0.28f, 110f, 45f}}
        };

        for (float[] hz : hotZonesByShell[shellIdx]) {
            RectF oval =
                    new RectF(
                            hz[0] * W - hz[2],
                            hz[1] * H - hz[3],
                            hz[0] * W + hz[2],
                            hz[1] * H + hz[3]);
            p.setStyle(Paint.Style.FILL);
            p.setColor(0x40FCC934);
            c.drawOval(oval, p);
            p.setStyle(Paint.Style.STROKE);
            p.setColor(GOLD);
            p.setStrokeWidth(3f);
            c.drawOval(oval, p);
        }

        float[][][] defCoords = {
            {
                {0.14f, 0.62f, 0}, {0.86f, 0.62f, 0}, {0.50f, 0.20f, 1}, {0.63f, 0.58f, 0},
                {0.32f, 0.58f, 0}, {0.48f, 0.56f, 0}, {0.57f, 0.58f, 0}
            },
            {
                {0.14f, 0.58f, 1}, {0.86f, 0.58f, 1}, {0.32f, 0.22f, 0}, {0.68f, 0.22f, 0},
                {0.30f, 0.52f, 0}, {0.50f, 0.46f, 0}, {0.70f, 0.52f, 0}
            },
            {
                {0.15f, 0.28f, 0}, {0.50f, 0.20f, 1}, {0.85f, 0.28f, 0}, {0.27f, 0.54f, 1},
                {0.44f, 0.54f, 0}, {0.56f, 0.54f, 0}, {0.73f, 0.54f, 1}
            },
            {
                {0.14f, 0.30f, 0}, {0.38f, 0.26f, 1}, {0.62f, 0.26f, 1}, {0.86f, 0.30f, 0},
                {0.30f, 0.56f, 0}, {0.50f, 0.56f, 0}, {0.70f, 0.56f, 0}
            },
            {
                {0.14f, 0.64f, 0}, {0.86f, 0.64f, 0}, {0.30f, 0.62f, 0}, {0.70f, 0.62f, 0},
                {0.44f, 0.69f, 1}, {0.56f, 0.69f, 1}
            },
            {
                {0.20f, 0.52f, 0}, {0.50f, 0.50f, 0}, {0.80f, 0.52f, 0},
                {0.54f, 0.60f, 1}, {0.50f, 0.22f, 1}
            }
        };

        for (float[] d : defCoords[shellIdx]) {
            float dx = d[0] * W;
            float dy = d[1] * H;
            boolean conflict = d[2] > 0.5f;
            p.setStyle(Paint.Style.FILL);
            p.setColor(conflict ? CRIMSON : 0xFF132235);
            c.drawCircle(dx, dy, 18f, p);
            p.setStyle(Paint.Style.STROKE);
            p.setColor(Color.WHITE);
            p.setStrokeWidth(2.2f);
            c.drawCircle(dx, dy, 18f, p);
        }

        String[] names = {
            "COVER 1 MAN FREE",
            "COVER 2 ZONE (2-HIGH)",
            "COVER 3 SKY (1-HIGH)",
            "COVER 4 QUARTERS",
            "COVER 0 ALL-OUT BLITZ",
            "5V5 FLAG 1-3-1 (7-YD RUSH)"
        };
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xDD070B10);
        c.drawRect(0, 0, W, 46, p);
        p.setColor(GOLD);
        p.setTypeface(Typeface.DEFAULT_BOLD);
        p.setTextSize(17f);
        c.drawText(names[shellIdx] + "  •  GOLD = OPEN HOT GRASS  •  RED = CONFLICT READ", 20f, 30f, p);
        return bmp;
    }

    public static void showDefensiveCoverageBoardSheet(
            final Activity activity, final UiTheme theme, final GameState game) {
        final Dialog dlg =
                createBottomSheetDialog(
                        activity,
                        "DEFENSIVE SHELL & QB HOT-READ BOARD",
                        "11v11, 7v7 & 5v5 Flag Coverage Visualizer + Scout Book Pin");
        final LinearLayout body = getBody(dlg);

        final String[] shellTitles = {
            "Cover 1 Man",
            "Cover 2 Zone",
            "Cover 3 Sky",
            "Cover 4 Quarters",
            "Zero Blitz",
            "5v5 Flag 1-3-1"
        };
        final String[] beaters = {
            "Mesh Crossers, Rub Slants, Outside Slot Fade vs No Safety Help",
            "Smash (5y Hitch + 18y Sideline Hole Shot), Deep Middle Seam Read",
            "4 Verticals (Dual Seams vs Single High FS), Curl-Flat & 3-Level Flood",
            "Post-Dig (Mills) High-Low on Safety, Underneath Flat & Checkdowns",
            "Immediate Hot Slant / Pop Into Vacated Middle Grass (<2.1s release!)",
            "Center Quick Drag + Deep Corner Flood, RB Swing Away From 7-Yd Rusher"
        };
        final int[] activeIdx =
                new int[] {
                    (game.levelId != null && game.levelId.contains("flag")) ? 5 : 2
                };
        final Bitmap[] latestBmp = new Bitmap[] {null};

        final Runnable[] render = new Runnable[1];
        render[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        HorizontalScrollView hs = new HorizontalScrollView(activity);
                        hs.setHorizontalScrollBarEnabled(false);
                        LinearLayout row = new LinearLayout(activity);
                        row.setOrientation(LinearLayout.HORIZONTAL);
                        for (int i = 0; i < shellTitles.length; i++) {
                            final int idx = i;
                            boolean sel = idx == activeIdx[0];
                            TextView chip =
                                    makePillBtn(
                                            activity,
                                            shellTitles[i],
                                            sel ? GOLD : 0xFF1B2838,
                                            sel ? GOLD_DARK_FG : Color.WHITE,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    activeIdx[0] = idx;
                                                    render[0].run();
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
                        body.addView(hs);

                        latestBmp[0] = renderDefensiveShellBitmap(activeIdx[0]);
                        ImageView iv = new ImageView(activity);
                        iv.setAdjustViewBounds(true);
                        iv.setImageBitmap(latestBmp[0]);
                        LinearLayout.LayoutParams ivLp =
                                new LinearLayout.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.WRAP_CONTENT);
                        ivLp.topMargin = dp(activity, 8);
                        ivLp.bottomMargin = dp(activity, 8);
                        body.addView(iv, ivLp);

                        LinearLayout info = new LinearLayout(activity);
                        info.setOrientation(LinearLayout.VERTICAL);
                        info.setBackground(roundedBg(CARD_SURFACE, 0x24FFFFFF, 12f, activity));
                        info.setPadding(
                                dp(activity, 12),
                                dp(activity, 10),
                                dp(activity, 12),
                                dp(activity, 10));

                        TextView tvBeat = new TextView(activity);
                        tvBeat.setText("Best Route Beaters: " + beaters[activeIdx[0]]);
                        tvBeat.setTextColor(EMERALD);
                        tvBeat.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
                        tvBeat.setTypeface(Typeface.DEFAULT_BOLD);
                        info.addView(tvBeat);

                        LinearLayout btns = new LinearLayout(activity);
                        btns.setOrientation(LinearLayout.HORIZONTAL);
                        btns.setPadding(0, dp(activity, 8), 0, 0);

                        btns.addView(
                                makePillBtn(
                                        activity,
                                        "Pin to " + game.awayName + " Scout Book",
                                        GOLD,
                                        GOLD_DARK_FG,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                pinCoverageToScoutPrefs(
                                                        activity,
                                                        game.awayName,
                                                        shellTitles[activeIdx[0]],
                                                        beaters[activeIdx[0]]);
                                                Toast.makeText(
                                                                activity,
                                                                "Pinned "
                                                                        + shellTitles[activeIdx[0]]
                                                                        + " to "
                                                                        + game.awayName
                                                                        + " Scout Book!",
                                                                Toast.LENGTH_SHORT)
                                                        .show();
                                            }
                                        }));

                        TextView bPng =
                                makePillBtn(
                                        activity,
                                        "Export .PNG",
                                        0xFF17362A,
                                        EMERALD,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                saveAndSharePng(
                                                        activity,
                                                        latestBmp[0],
                                                        "SidelineCoverage",
                                                        shellTitles[activeIdx[0]]
                                                                + " Hot-Read Board");
                                            }
                                        });
                        LinearLayout.LayoutParams pLp =
                                new LinearLayout.LayoutParams(
                                        ViewGroup.LayoutParams.WRAP_CONTENT,
                                        ViewGroup.LayoutParams.WRAP_CONTENT);
                        pLp.leftMargin = dp(activity, 6);
                        btns.addView(bPng, pLp);
                        info.addView(btns);
                        body.addView(info);
                    }
                };
        render[0].run();
        dlg.show();
    }

    private static void pinCoverageToScoutPrefs(
            Context ctx, String opponent, String shellName, String beaters) {
        try {
            SharedPreferences sp = ctx.getSharedPreferences(WAVE9_PREFS, Context.MODE_PRIVATE);
            JSONArray arr = new JSONArray(sp.getString(WAVE9_SCOUT_KEY, "[]"));
            JSONObject entry = new JSONObject();
            entry.put("opponent", opponent);
            entry.put("defense", "Base Coverage: " + shellName);
            entry.put("counters", beaters);
            arr.put(entry);
            sp.edit().putString(WAVE9_SCOUT_KEY, arr.toString()).apply();
        } catch (Exception ignored) {
        }
    }

    // =========================================================================
    // 4. MULTI-PARENT "PRESS-BOX STAT CREW" SPLIT MODE (/api/press-box-crew)
    // =========================================================================

    private static String randomCode6() {
        String chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
        Random r = new Random();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 6; i++) sb.append(chars.charAt(r.nextInt(chars.length())));
        return sb.toString();
    }

    public static void showPressBoxStatCrewSheet(
            final Activity activity,
            final UiTheme theme,
            final GameState game,
            final List<GameState.RosterPlayer> familyRoster) {
        final Dialog dlg =
                createBottomSheetDialog(
                        activity,
                        "MULTI-PARENT PRESS-BOX STAT CREW",
                        "Split Offense Logger + Defense Tackle/Flag-Pull Logger");
        final LinearLayout body = getBody(dlg);
        final SharedPreferences prefs =
                activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);

        String savedRoom = prefs.getString(KEY_PB_ROOM, "");
        if (savedRoom == null || savedRoom.isEmpty()) {
            savedRoom = randomCode6();
            prefs.edit().putString(KEY_PB_ROOM, savedRoom).apply();
        }
        final String[] roomCode = new String[] {savedRoom};
        final String[] spotterName =
                new String[] {prefs.getString(KEY_PB_NAME, "Parent Spotter")};
        final String[] role = new String[] {prefs.getString(KEY_PB_ROLE, "defense")};
        final String[] activeSide = new String[] {"home"};
        final String[] pickedAthlete = new String[] {""};
        final boolean[] showQr = new boolean[] {false};
        final JSONArray[] latestTotals = new JSONArray[] {new JSONArray()};

        final Runnable[] render = new Runnable[1];

        final Runnable fetchLiveRoom =
                new Runnable() {
                    @Override
                    public void run() {
                        IO_POOL.execute(
                                new Runnable() {
                                    @Override
                                    public void run() {
                                        try {
                                            URL u =
                                                    new URL(
                                                            CLOUD_PRESSBOX_API
                                                                    + "?room="
                                                                    + Uri.encode(roomCode[0]));
                                            HttpURLConnection conn =
                                                    (HttpURLConnection) u.openConnection();
                                            conn.setConnectTimeout(7000);
                                            conn.setReadTimeout(7000);
                                            if (conn.getResponseCode() == 200) {
                                                BufferedReader br =
                                                        new BufferedReader(
                                                                new InputStreamReader(
                                                                        conn.getInputStream(),
                                                                        StandardCharsets.UTF_8));
                                                StringBuilder sb = new StringBuilder();
                                                String ln;
                                                while ((ln = br.readLine()) != null) sb.append(ln);
                                                br.close();
                                                final JSONObject resp =
                                                        new JSONObject(sb.toString());
                                                MAIN_HANDLER.post(
                                                        new Runnable() {
                                                            @Override
                                                            public void run() {
                                                                JSONArray rt =
                                                                        resp.optJSONArray(
                                                                                "rosterTotals");
                                                                latestTotals[0] =
                                                                        rt != null
                                                                                ? rt
                                                                                : new JSONArray();
                                                                if (dlg.isShowing()) {
                                                                    render[0].run();
                                                                }
                                                            }
                                                        });
                                            }
                                        } catch (Exception ignored) {
                                        }
                                    }
                                });
                    }
                };

        render[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();

                        // Room code + QR row
                        LinearLayout topRow = new LinearLayout(activity);
                        topRow.setOrientation(LinearLayout.HORIZONTAL);
                        topRow.setGravity(Gravity.CENTER_VERTICAL);

                        final EditText etRoom = new EditText(activity);
                        etRoom.setText(roomCode[0]);
                        etRoom.setTextColor(GOLD);
                        etRoom.setTypeface(Typeface.DEFAULT_BOLD);
                        etRoom.setBackground(roundedBg(0xFF09111A, 0x33FFFFFF, 8f, activity));
                        etRoom.setPadding(
                                dp(activity, 10), dp(activity, 6), dp(activity, 10), dp(activity, 6));
                        topRow.addView(
                                etRoom,
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                        LinearLayout.LayoutParams mLp =
                                new LinearLayout.LayoutParams(
                                        ViewGroup.LayoutParams.WRAP_CONTENT,
                                        ViewGroup.LayoutParams.WRAP_CONTENT);
                        mLp.leftMargin = dp(activity, 6);

                        topRow.addView(
                                makePillBtn(
                                        activity,
                                        "Join / Sync",
                                        GOLD,
                                        GOLD_DARK_FG,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                String c =
                                                        etRoom.getText()
                                                                .toString()
                                                                .trim()
                                                                .toUpperCase(Locale.US);
                                                if (!c.isEmpty()) {
                                                    roomCode[0] = c;
                                                    prefs.edit().putString(KEY_PB_ROOM, c).apply();
                                                    fetchLiveRoom.run();
                                                }
                                            }
                                        }),
                                mLp);

                        topRow.addView(
                                makePillBtn(
                                        activity,
                                        showQr[0] ? "Hide QR" : "QR",
                                        0xFF1B2838,
                                        Color.WHITE,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                showQr[0] = !showQr[0];
                                                render[0].run();
                                            }
                                        }),
                                mLp);
                        body.addView(topRow);

                        if (showQr[0]) {
                            String shareUrl =
                                    "https://sideline-family.cloud.run/?pressbox=" + roomCode[0];
                            ImageView qrIv = new ImageView(activity);
                            qrIv.setImageBitmap(
                                    QrCodeGenerator.renderQrBitmap(
                                            shareUrl, dp(activity, 165), Color.BLACK, Color.WHITE));
                            LinearLayout.LayoutParams qLp =
                                    new LinearLayout.LayoutParams(
                                            dp(activity, 165), dp(activity, 165));
                            qLp.gravity = Gravity.CENTER_HORIZONTAL;
                            qLp.topMargin = dp(activity, 8);
                            body.addView(qrIv, qLp);
                        }

                        // Role & Team toggles
                        HorizontalScrollView roleScroll = new HorizontalScrollView(activity);
                        roleScroll.setHorizontalScrollBarEnabled(false);
                        LinearLayout roleRow = new LinearLayout(activity);
                        roleRow.setOrientation(LinearLayout.HORIZONTAL);
                        roleRow.setPadding(0, dp(activity, 8), 0, dp(activity, 8));

                        LinearLayout.LayoutParams rLp =
                                new LinearLayout.LayoutParams(
                                        ViewGroup.LayoutParams.WRAP_CONTENT,
                                        ViewGroup.LayoutParams.WRAP_CONTENT);
                        rLp.rightMargin = dp(activity, 6);

                        roleRow.addView(
                                makePillBtn(
                                        activity,
                                        "Defense Logger",
                                        "defense".equals(role[0]) ? GOLD : 0xFF1B2838,
                                        "defense".equals(role[0]) ? GOLD_DARK_FG : Color.WHITE,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                role[0] = "defense";
                                                prefs.edit().putString(KEY_PB_ROLE, "defense").apply();
                                                render[0].run();
                                            }
                                        }),
                                rLp);
                        roleRow.addView(
                                makePillBtn(
                                        activity,
                                        "Offense Logger",
                                        "offense".equals(role[0]) ? GOLD : 0xFF1B2838,
                                        "offense".equals(role[0]) ? GOLD_DARK_FG : Color.WHITE,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                role[0] = "offense";
                                                prefs.edit().putString(KEY_PB_ROLE, "offense").apply();
                                                render[0].run();
                                            }
                                        }),
                                rLp);
                        roleRow.addView(
                                makePillBtn(
                                        activity,
                                        game.awayName,
                                        "away".equals(activeSide[0]) ? 0xFF1E3A5F : 0xFF1B2838,
                                        "away".equals(activeSide[0]) ? SKY : Color.WHITE,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                activeSide[0] = "away";
                                                render[0].run();
                                            }
                                        }),
                                rLp);
                        roleRow.addView(
                                makePillBtn(
                                        activity,
                                        game.homeName,
                                        "home".equals(activeSide[0]) ? 0xFF1E3A5F : 0xFF1B2838,
                                        "home".equals(activeSide[0]) ? SKY : Color.WHITE,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                activeSide[0] = "home";
                                                render[0].run();
                                            }
                                        }));
                        roleScroll.addView(roleRow);
                        body.addView(roleScroll);

                        // Athlete input + quick roster chips
                        LinearLayout tapCard = new LinearLayout(activity);
                        tapCard.setOrientation(LinearLayout.VERTICAL);
                        tapCard.setBackground(roundedBg(CARD_SURFACE, 0x22FFFFFF, 12f, activity));
                        tapCard.setPadding(
                                dp(activity, 10),
                                dp(activity, 10),
                                dp(activity, 10),
                                dp(activity, 10));

                        final EditText etAth = new EditText(activity);
                        etAth.setHint("Type #Jersey / Athlete or tap chip below...");
                        etAth.setHintTextColor(0xFF6E8196);
                        etAth.setText(pickedAthlete[0]);
                        etAth.setTextColor(Color.WHITE);
                        etAth.setBackground(roundedBg(0xFF09111A, 0x33FFFFFF, 8f, activity));
                        etAth.setPadding(
                                dp(activity, 10), dp(activity, 7), dp(activity, 10), dp(activity, 7));
                        tapCard.addView(etAth);

                        if (familyRoster != null && !familyRoster.isEmpty()) {
                            HorizontalScrollView pScroll = new HorizontalScrollView(activity);
                            pScroll.setHorizontalScrollBarEnabled(false);
                            LinearLayout pRow = new LinearLayout(activity);
                            pRow.setOrientation(LinearLayout.HORIZONTAL);
                            pRow.setPadding(0, dp(activity, 6), 0, 0);
                            for (GameState.RosterPlayer rp : familyRoster) {
                                if (!activeSide[0].equals(rp.side)) continue;
                                final String tag =
                                        rp.jersey.isEmpty()
                                                ? rp.name
                                                : ("#" + rp.jersey + " " + rp.name);
                                pRow.addView(
                                        makePillBtn(
                                                activity,
                                                tag,
                                                tag.equals(pickedAthlete[0]) ? GOLD : 0xFF141E2B,
                                                tag.equals(pickedAthlete[0])
                                                        ? GOLD_DARK_FG
                                                        : Color.WHITE,
                                                new View.OnClickListener() {
                                                    @Override
                                                    public void onClick(View v) {
                                                        pickedAthlete[0] = tag;
                                                        render[0].run();
                                                    }
                                                }),
                                        rLp);
                            }
                            pScroll.addView(pRow);
                            tapCard.addView(pScroll);
                        }

                        HorizontalScrollView actScroll = new HorizontalScrollView(activity);
                        actScroll.setHorizontalScrollBarEnabled(false);
                        LinearLayout actRow = new LinearLayout(activity);
                        actRow.setOrientation(LinearLayout.HORIZONTAL);
                        actRow.setPadding(0, dp(activity, 8), 0, 0);

                        String[][] statDefs =
                                "defense".equals(role[0])
                                        ? new String[][] {
                                            {"tackle", "+1 Tackle"},
                                            {"flag_pull", "+1 Flag Pull"},
                                            {"tfl", "+1 TFL"},
                                            {"sack", "+1 Sack"},
                                            {"pbu", "+1 PBU"},
                                            {"int", "+1 INT"}
                                        }
                                        : new String[][] {
                                            {"rush", "+5y Rush"},
                                            {"rec", "+8y Rec"},
                                            {"td", "+1 TD"}
                                        };

                        for (final String[] sd : statDefs) {
                            actRow.addView(
                                    makePillBtn(
                                            activity,
                                            sd[1],
                                            0xFF17362A,
                                            EMERALD,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    String ath =
                                                            etAth.getText().toString().trim();
                                                    if (ath.isEmpty()) {
                                                        Toast.makeText(
                                                                        activity,
                                                                        "Select or enter an athlete first.",
                                                                        Toast.LENGTH_SHORT)
                                                                .show();
                                                        return;
                                                    }
                                                    pickedAthlete[0] = ath;
                                                    int yds =
                                                            "rush".equals(sd[0])
                                                                    ? 5
                                                                    : ("rec".equals(sd[0]) ? 8 : 0);
                                                    postPressBoxEvent(
                                                            roomCode[0],
                                                            spotterName[0],
                                                            role[0],
                                                            activeSide[0],
                                                            ath,
                                                            sd[0],
                                                            yds,
                                                            latestTotals,
                                                            render[0]);
                                                }
                                            }),
                                    rLp);
                        }
                        actScroll.addView(actRow);
                        tapCard.addView(actScroll);
                        body.addView(tapCard);

                        // Merged Totals Card
                        LinearLayout boxCard = new LinearLayout(activity);
                        boxCard.setOrientation(LinearLayout.VERTICAL);
                        boxCard.setBackground(roundedBg(CARD_SURFACE, 0x22FFFFFF, 12f, activity));
                        boxCard.setPadding(
                                dp(activity, 12),
                                dp(activity, 10),
                                dp(activity, 12),
                                dp(activity, 10));
                        LinearLayout.LayoutParams bLp =
                                new LinearLayout.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.WRAP_CONTENT);
                        bLp.topMargin = dp(activity, 10);

                        TextView bHdr = new TextView(activity);
                        bHdr.setText(
                                "LIVE MERGED PRESS-BOX STATS ("
                                        + latestTotals[0].length()
                                        + " ATHLETES)");
                        bHdr.setTextColor(EMERALD);
                        bHdr.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
                        ProStudioUi.applyMicroLabel(bHdr);
                        boxCard.addView(bHdr);

                        if (latestTotals[0].length() == 0) {
                            TextView emp = new TextView(activity);
                            emp.setText(
                                    "0 plays logged in room "
                                            + roomCode[0]
                                            + " — starts 100% blank until Crew taps stats.");
                            emp.setTextColor(0xFF93A5B8);
                            emp.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
                            emp.setPadding(0, dp(activity, 4), 0, 0);
                            boxCard.addView(emp);
                        } else {
                            for (int i = 0; i < latestTotals[0].length(); i++) {
                                JSONObject r = latestTotals[0].optJSONObject(i);
                                if (r == null) continue;
                                TextView line = new TextView(activity);
                                line.setText(
                                        r.optString("athlete")
                                                + "  •  Rush "
                                                + r.optInt("rushCar")
                                                + "-"
                                                + r.optInt("rushYds")
                                                + "y | Rec "
                                                + r.optInt("rec")
                                                + "-"
                                                + r.optInt("recYds")
                                                + "y | TKL "
                                                + r.optInt("tackles")
                                                + " | FLG "
                                                + r.optInt("flagPulls")
                                                + " | SCK "
                                                + r.optInt("sacks"));
                                line.setTextColor(Color.WHITE);
                                line.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
                                line.setPadding(0, dp(activity, 4), 0, 0);
                                boxCard.addView(line);
                            }
                        }
                        body.addView(boxCard, bLp);
                    }
                };

        final Runnable pollLoop =
                new Runnable() {
                    @Override
                    public void run() {
                        if (!dlg.isShowing()) return;
                        fetchLiveRoom.run();
                        MAIN_HANDLER.postDelayed(this, 6000L);
                    }
                };

        render[0].run();
        dlg.show();
        MAIN_HANDLER.post(pollLoop);
    }

    private static void postPressBoxEvent(
            final String room,
            final String spotter,
            final String role,
            final String side,
            final String athlete,
            final String statType,
            final int yards,
            final JSONArray[] totalsSlot,
            final Runnable rerender) {
        IO_POOL.execute(
                new Runnable() {
                    @Override
                    public void run() {
                        try {
                            URL u = new URL(CLOUD_PRESSBOX_API);
                            HttpURLConnection conn = (HttpURLConnection) u.openConnection();
                            conn.setRequestMethod("POST");
                            conn.setConnectTimeout(8000);
                            conn.setReadTimeout(8000);
                            conn.setDoOutput(true);
                            conn.setRequestProperty(
                                    "Content-Type", "application/json; charset=utf-8");

                            JSONObject ev = new JSONObject();
                            ev.put("id", "pb_" + System.currentTimeMillis());
                            ev.put("side", side);
                            ev.put("athlete", athlete);
                            ev.put("statType", statType);
                            ev.put("yards", yards);

                            JSONObject body = new JSONObject();
                            body.put("roomCode", room);
                            body.put("spotterName", spotter);
                            body.put("role", role);
                            body.put("action", "append");
                            body.put("event", ev);

                            OutputStream os = conn.getOutputStream();
                            os.write(body.toString().getBytes(StandardCharsets.UTF_8));
                            os.close();

                            if (conn.getResponseCode() == 200) {
                                BufferedReader br =
                                        new BufferedReader(
                                                new InputStreamReader(
                                                        conn.getInputStream(),
                                                        StandardCharsets.UTF_8));
                                StringBuilder sb = new StringBuilder();
                                String ln;
                                while ((ln = br.readLine()) != null) sb.append(ln);
                                br.close();
                                final JSONObject resp = new JSONObject(sb.toString());
                                MAIN_HANDLER.post(
                                        new Runnable() {
                                            @Override
                                            public void run() {
                                                JSONArray rt = resp.optJSONArray("rosterTotals");
                                                if (rt != null) totalsSlot[0] = rt;
                                                rerender.run();
                                            }
                                        });
                            }
                        } catch (Exception ignored) {
                        }
                    }
                });
    }

    // =========================================================================
    // 5. LAMINATED COORDINATOR CALL SHEET & NUMERICAL JERSEY SPOTTER PNG
    // =========================================================================

    private static final String[] BUCKET_KEYS = {
        "openers", "third_short", "third_long", "redzone", "two_pt", "two_min"
    };
    private static final String[] BUCKET_TITLES = {
        "1ST & 10 OPENERS",
        "3RD & SHORT (1-3Y)",
        "3RD & LONG (7+Y)",
        "RED ZONE / NO-RUN",
        "2-POINT PLAYS",
        "2-MINUTE HURRY-UP"
    };
    private static final int[] BUCKET_COLORS = {
        SKY, EMERALD, GOLD, CRIMSON, 0xFFC084FC, 0xFFFB923C
    };

    public static void showCoordinatorCallSheetDialog(
            final Activity activity,
            final UiTheme theme,
            final GameState game,
            final List<GameState.RosterPlayer> familyRoster) {
        final Dialog dlg =
                createBottomSheetDialog(
                        activity,
                        "COORDINATOR CALL SHEET & SPOTTER",
                        "Situational Play Matrix + Numerical Two-Team Jersey Spotter");
        final LinearLayout body = getBody(dlg);
        final SharedPreferences prefs =
                activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);

        JSONObject initMap;
        try {
            initMap = new JSONObject(prefs.getString(KEY_CALL_SHEET, "{}"));
        } catch (Exception e) {
            initMap = new JSONObject();
        }
        final JSONObject sheet = initMap;
        final EditText[] bucketInputs = new EditText[BUCKET_KEYS.length];

        for (int i = 0; i < BUCKET_KEYS.length; i++) {
            LinearLayout box = new LinearLayout(activity);
            box.setOrientation(LinearLayout.VERTICAL);
            box.setBackground(roundedBg(CARD_SURFACE, BUCKET_COLORS[i], 10f, activity));
            box.setPadding(dp(activity, 10), dp(activity, 8), dp(activity, 10), dp(activity, 8));
            LinearLayout.LayoutParams lp =
                    new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = dp(activity, 8);

            TextView th = new TextView(activity);
            th.setText(BUCKET_TITLES[i]);
            th.setTextColor(BUCKET_COLORS[i]);
            th.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
            ProStudioUi.applyMicroLabel(th);
            box.addView(th);

            EditText et = new EditText(activity);
            et.setHint("Enter real play calls (one per line)...");
            et.setHintTextColor(0xFF6E8196);
            et.setText(sheet.optString(BUCKET_KEYS[i], ""));
            et.setTextColor(Color.WHITE);
            et.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
            et.setMinLines(2);
            et.setBackground(roundedBg(0xFF081018, 0x22FFFFFF, 6f, activity));
            et.setPadding(dp(activity, 8), dp(activity, 6), dp(activity, 8), dp(activity, 6));
            bucketInputs[i] = et;
            box.addView(et);
            body.addView(box, lp);
        }

        TextView btnExport =
                makePillBtn(
                        activity,
                        "Save & Export Laminated Call Sheet + Spotter .PNG",
                        GOLD,
                        GOLD_DARK_FG,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                try {
                                    for (int i = 0; i < BUCKET_KEYS.length; i++) {
                                        sheet.put(
                                                BUCKET_KEYS[i],
                                                bucketInputs[i].getText().toString().trim());
                                    }
                                    prefs.edit()
                                            .putString(KEY_CALL_SHEET, sheet.toString())
                                            .apply();
                                } catch (Exception ignored) {
                                }
                                Bitmap bmp =
                                        renderLaminatedCallSheetBitmap(
                                                game, sheet, familyRoster);
                                saveAndSharePng(
                                        activity,
                                        bmp,
                                        "SidelineCallSheet",
                                        game.awayName
                                                + " vs "
                                                + game.homeName
                                                + " Coordinator Call Sheet");
                            }
                        });
        body.addView(btnExport);
        dlg.show();
    }

    private static Bitmap renderLaminatedCallSheetBitmap(
            GameState game, JSONObject sheet, List<GameState.RosterPlayer> roster) {
        int W = 1400;
        int H = 1000;
        Bitmap bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        c.drawColor(0xFF070C12);

        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(0xFF101B29);
        c.drawRect(0, 0, W, 76, p);
        p.setColor(GOLD);
        c.drawRect(0, 0, 14, 76, p);
        p.setTypeface(Typeface.DEFAULT_BOLD);
        p.setTextSize(26f);
        c.drawText(
                "SIDELINE COORDINATOR CALL SHEET & SPOTTER  •  "
                        + game.awayName.toUpperCase(Locale.US)
                        + " VS "
                        + game.homeName.toUpperCase(Locale.US),
                32f,
                48f,
                p);

        float bw = 430f;
        float bh = 230f;
        for (int i = 0; i < BUCKET_KEYS.length; i++) {
            int col = i % 3;
            int row = i / 3;
            float x = 30f + col * (bw + 25f);
            float y = 96f + row * (bh + 20f);
            p.setColor(0xFF0E1723);
            c.drawRoundRect(new RectF(x, y, x + bw, y + bh), 10f, 10f, p);
            p.setColor(BUCKET_COLORS[i]);
            c.drawRect(x, y, x + bw, y + 6f, p);
            p.setTextSize(16f);
            c.drawText(BUCKET_TITLES[i], x + 14f, y + 30f, p);

            String raw = sheet.optString(BUCKET_KEYS[i], "").trim();
            if (raw.isEmpty()) {
                p.setColor(0x55FFFFFF);
                c.drawText("—", x + 14f, y + 64f, p);
            } else {
                p.setColor(Color.WHITE);
                String[] lines = raw.split("\\r?\\n");
                int maxL = Math.min(6, lines.length);
                for (int li = 0; li < maxL; li++) {
                    String ln = lines[li].trim();
                    if (ln.length() > 38) ln = ln.substring(0, 38);
                    c.drawText((li + 1) + ". " + ln, x + 14f, y + 62f + li * 27f, p);
                }
            }
        }

        float sy = 606f;
        p.setColor(0xFF0E1723);
        c.drawRoundRect(new RectF(30f, sy, W - 30f, H - 24f), 10f, 10f, p);

        List<GameState.RosterPlayer> away = new ArrayList<>();
        List<GameState.RosterPlayer> home = new ArrayList<>();
        if (roster != null) {
            for (GameState.RosterPlayer rp : roster) {
                if ("away".equals(rp.side)) away.add(rp);
                else home.add(rp);
            }
        }
        Comparator<GameState.RosterPlayer> numSort =
                new Comparator<GameState.RosterPlayer>() {
                    @Override
                    public int compare(GameState.RosterPlayer a, GameState.RosterPlayer b) {
                        int ja = 999;
                        int jb = 999;
                        try {
                            ja = Integer.parseInt(a.jersey.replaceAll("[^0-9]", ""));
                        } catch (Exception ignored) {
                        }
                        try {
                            jb = Integer.parseInt(b.jersey.replaceAll("[^0-9]", ""));
                        } catch (Exception ignored) {
                        }
                        return ja - jb;
                    }
                };
        Collections.sort(away, numSort);
        Collections.sort(home, numSort);

        p.setColor(GOLD);
        p.setTextSize(18f);
        c.drawText(game.awayName.toUpperCase(Locale.US) + " NUMERICAL SPOTTER", 50f, sy + 32f, p);
        p.setColor(EMERALD);
        c.drawText(game.homeName.toUpperCase(Locale.US) + " NUMERICAL SPOTTER", 720f, sy + 32f, p);

        p.setColor(0xFFE5EEF8);
        p.setTextSize(15f);
        for (int i = 0; i < Math.min(18, away.size()); i++) {
            GameState.RosterPlayer rp = away.get(i);
            float cx = 50f + (i >= 9 ? 320f : 0f);
            float cy = sy + 64f + (i % 9) * 31f;
            c.drawText("#" + rp.jersey + " " + rp.name + " (" + rp.position + ")", cx, cy, p);
        }
        for (int i = 0; i < Math.min(18, home.size()); i++) {
            GameState.RosterPlayer rp = home.get(i);
            float cx = 720f + (i >= 9 ? 320f : 0f);
            float cy = sy + 64f + (i % 9) * 31f;
            c.drawText("#" + rp.jersey + " " + rp.name + " (" + rp.position + ")", cx, cy, p);
        }
        return bmp;
    }

    // =========================================================================
    // 6. LIVE HUB MOMENTUM SPARKLINE VIEW & BOWL / POSTSEASON TV CENTER
    // =========================================================================

    public static View buildMomentumSparklineView(
            Context ctx,
            final EspnRosterClient.LiveScoreboardGame gameItem,
            final JSONArray scoringPlays) {
        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(ctx, 10), dp(ctx, 8), dp(ctx, 10), dp(ctx, 8));
        box.setBackground(roundedBg(0xFF0B1420, 0x24FFFFFF, 12f, ctx));

        final List<Integer> diffs = new ArrayList<>();
        diffs.add(0);
        if (scoringPlays != null) {
            for (int i = 0; i < scoringPlays.length(); i++) {
                JSONObject sp = scoringPlays.optJSONObject(i);
                if (sp != null) {
                    diffs.add(sp.optInt("homeScore", 0) - sp.optInt("awayScore", 0));
                }
            }
        }
        if (diffs.size() == 1 && !"pre".equals(gameItem.state)) {
            diffs.add(gameItem.homeScore - gameItem.awayScore);
        }
        int lastDiff = diffs.get(diffs.size() - 1);

        TextView hdr = new TextView(ctx);
        String swingNote =
                (diffs.size() <= 1 && "pre".equals(gameItem.state))
                        ? "REAL-TIME SCORING MOMENTUM • KICKOFF BASELINE"
                        : ("REAL-TIME SCORING MOMENTUM • "
                                + (lastDiff == 0
                                        ? "EVEN"
                                        : ((lastDiff > 0
                                                        ? gameItem.homeAbbrev
                                                        : gameItem.awayAbbrev)
                                                + " +"
                                                + Math.abs(lastDiff))));
        hdr.setText(swingNote);
        hdr.setTextColor(GOLD);
        hdr.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f);
        ProStudioUi.applyMicroLabel(hdr);
        box.addView(hdr);

        int W = 680;
        int H = 130;
        Bitmap bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        c.drawColor(0xFF071019);

        int maxAbs = 7;
        for (int d : diffs) maxAbs = Math.max(maxAbs, Math.abs(d));
        float midY = H / 2f;
        float padX = 46f;
        float spanW = W - padX - 18f;

        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(0x28FFFFFF);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2f);
        p.setPathEffect(new DashPathEffect(new float[] {6f, 6f}, 0f));
        c.drawLine(padX, midY, W - 18f, midY, p);
        p.setPathEffect(null);

        int homeCol = EMERALD;
        int awayCol = GOLD;
        try {
            homeCol = Color.parseColor(gameItem.homeColorHex);
        } catch (Exception ignored) {
        }
        try {
            awayCol = Color.parseColor(gameItem.awayColorHex);
        } catch (Exception ignored) {
        }

        p.setStyle(Paint.Style.FILL);
        p.setTextSize(15f);
        p.setTypeface(Typeface.DEFAULT_BOLD);
        p.setColor(homeCol);
        c.drawText(gameItem.homeAbbrev, 6f, 22f, p);
        p.setColor(awayCol);
        c.drawText(gameItem.awayAbbrev, 6f, H - 10f, p);

        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(4.5f);
        p.setColor(lastDiff >= 0 ? homeCol : awayCol);
        Path path = new Path();
        for (int i = 0; i < diffs.size(); i++) {
            float x =
                    padX
                            + (diffs.size() == 1
                                    ? 0f
                                    : (i / (float) (diffs.size() - 1)) * spanW);
            float y = midY - (diffs.get(i) / (float) maxAbs) * (H * 0.38f);
            if (i == 0) path.moveTo(x, y);
            else path.lineTo(x, y);
        }
        if (diffs.size() == 1) path.lineTo(W - 18f, midY);
        c.drawPath(path, p);

        ImageView iv = new ImageView(ctx);
        iv.setAdjustViewBounds(true);
        iv.setImageBitmap(bmp);
        LinearLayout.LayoutParams lp =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(ctx, 4);
        box.addView(iv, lp);
        return box;
    }

    public static void showPostseasonBowlCenterSheet(
            final Activity activity, final UiTheme theme, final EspnRosterClient espnClient) {
        final Dialog dlg =
                createBottomSheetDialog(
                        activity,
                        "BOWLS & POSTSEASON MATCHUP CENTER",
                        "100% Live ESPN NCAA Bowl / CFP & NFL Postseason Pairings");
        final LinearLayout body = getBody(dlg);

        final String[] mode = new String[] {"bowls"}; // bowls | nfl_post
        final List<EspnRosterClient.LiveScoreboardGame> games = new ArrayList<>();
        final boolean[] loading = new boolean[] {true};

        final Runnable[] render = new Runnable[1];
        final Runnable fetch =
                new Runnable() {
                    @Override
                    public void run() {
                        loading[0] = true;
                        render[0].run();
                        String lg = "bowls".equals(mode[0]) ? "college-football" : "nfl";
                        String extra =
                                "bowls".equals(mode[0])
                                        ? "&seasontype=3&groups=80"
                                        : "&seasontype=3&week=1";
                        espnClient.fetchLiveScoreboardWithQuery(
                                lg,
                                extra,
                                new EspnRosterClient.LiveScoreboardCallback() {
                                    @Override
                                    public void onSuccess(
                                            List<EspnRosterClient.LiveScoreboardGame> list) {
                                        games.clear();
                                        if (list != null) games.addAll(list);
                                        loading[0] = false;
                                        if (dlg.isShowing()) render[0].run();
                                    }

                                    @Override
                                    public void onError(String message) {
                                        games.clear();
                                        loading[0] = false;
                                        if (dlg.isShowing()) render[0].run();
                                    }
                                });
                    }
                };

        render[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        LinearLayout tabs = new LinearLayout(activity);
                        tabs.setOrientation(LinearLayout.HORIZONTAL);

                        tabs.addView(
                                makePillBtn(
                                        activity,
                                        "NCAA Bowls & CFP",
                                        "bowls".equals(mode[0]) ? GOLD : 0xFF1B2838,
                                        "bowls".equals(mode[0]) ? GOLD_DARK_FG : Color.WHITE,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                mode[0] = "bowls";
                                                fetch.run();
                                            }
                                        }));
                        TextView bNfl =
                                makePillBtn(
                                        activity,
                                        "NFL Postseason",
                                        "nfl_post".equals(mode[0]) ? GOLD : 0xFF1B2838,
                                        "nfl_post".equals(mode[0]) ? GOLD_DARK_FG : Color.WHITE,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                mode[0] = "nfl_post";
                                                fetch.run();
                                            }
                                        });
                        LinearLayout.LayoutParams lp =
                                new LinearLayout.LayoutParams(
                                        ViewGroup.LayoutParams.WRAP_CONTENT,
                                        ViewGroup.LayoutParams.WRAP_CONTENT);
                        lp.leftMargin = dp(activity, 6);
                        tabs.addView(bNfl, lp);
                        body.addView(tabs);

                        if (loading[0]) {
                            TextView ld = new TextView(activity);
                            ld.setText("Loading live ESPN postseason pairings & TV windows...");
                            ld.setTextColor(0xFF93A5B8);
                            ld.setPadding(0, dp(activity, 16), 0, dp(activity, 16));
                            body.addView(ld);
                            return;
                        }

                        if (games.isEmpty()) {
                            TextView emp = new TextView(activity);
                            emp.setText(
                                    "No published games returned on this postseason window right now.");
                            emp.setTextColor(0xFF93A5B8);
                            emp.setPadding(0, dp(activity, 16), 0, dp(activity, 16));
                            body.addView(emp);
                            return;
                        }

                        for (EspnRosterClient.LiveScoreboardGame g : games) {
                            LinearLayout card = new LinearLayout(activity);
                            card.setOrientation(LinearLayout.VERTICAL);
                            card.setBackground(roundedBg(CARD_SURFACE, 0x24FFFFFF, 12f, activity));
                            card.setPadding(
                                    dp(activity, 12),
                                    dp(activity, 10),
                                    dp(activity, 12),
                                    dp(activity, 10));
                            LinearLayout.LayoutParams cLp =
                                    new LinearLayout.LayoutParams(
                                            ViewGroup.LayoutParams.MATCH_PARENT,
                                            ViewGroup.LayoutParams.WRAP_CONTENT);
                            cLp.topMargin = dp(activity, 8);

                            String headline =
                                    (g.eventHeadline != null && !g.eventHeadline.isEmpty())
                                            ? g.eventHeadline
                                            : ("nfl".equals(g.league)
                                                    ? "NFL POSTSEASON"
                                                    : "COLLEGE BOWL / CFP");
                            if (g.broadcast != null && !g.broadcast.isEmpty()) {
                                headline += "  •  TV: " + g.broadcast;
                            }
                            TextView tvH = new TextView(activity);
                            tvH.setText(headline);
                            tvH.setTextColor(GOLD);
                            tvH.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
                            tvH.setTypeface(Typeface.DEFAULT_BOLD);
                            card.addView(tvH);

                            TextView tvM = new TextView(activity);
                            String scorePart =
                                    "pre".equals(g.state)
                                            ? ("  (" + g.statusDetail + ")")
                                            : ("  •  "
                                                    + g.awayScore
                                                    + " - "
                                                    + g.homeScore
                                                    + " ("
                                                    + g.statusDetail
                                                    + ")");
                            tvM.setText(g.awayName + " vs " + g.homeName + scorePart);
                            tvM.setTextColor(Color.WHITE);
                            tvM.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
                            tvM.setTypeface(Typeface.DEFAULT_BOLD);
                            card.addView(tvM);
                            body.addView(card, cLp);
                        }
                    }
                };

        dlg.show();
        fetch.run();
    }
}
