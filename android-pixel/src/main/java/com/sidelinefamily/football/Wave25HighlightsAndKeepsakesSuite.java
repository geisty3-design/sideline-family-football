package com.sidelinefamily.football;

import android.app.Activity;
import android.app.Dialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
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
import android.widget.EditText;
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
import java.util.List;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Sideline Family — Video Highlight Bookmarking & End-of-Season Keepsakes Suite (v8.7.0):
 * 1. GoPro & Tripod Camera Highlight Bookmarker + .CSV Edit List (Hub 6: Media & Watch 4)
 * 2. End-of-Season Banquet Program & Yearbook 1080x1350 .PNG (Hub 5: Team & Parents)
 * 3. Senior Night & Youth Moving-Up Tribute Poster 1080x1350 .PNG (Hub 6: Media & Watch 4)
 * 4. Athlete Recruiting Cutup Shot-List Exporter .CSV (Hub 4: Positions & Film)
 * 5. Postgame Coach's 30s Sideline Memo Locker (Hub 3: Coach & Playbook)
 * 6. Verified Season Milestone Trophy Case (Hub 4: Positions & Film — strictly real earned stats)
 */
public final class Wave25HighlightsAndKeepsakesSuite {

    private static final String PREFS_NAME = "sideline_v87_wave25_keepsakes_v1";
    private static final String KEY_CAM_RUNNING = "cam_sync_running";
    private static final String KEY_CAM_START_MS = "cam_sync_started_ms";
    private static final String KEY_CAM_ACCUM_SEC = "cam_sync_accum_sec";
    private static final String KEY_GOPRO_BOOKMARKS = "gopro_bookmarks_json";
    private static final String KEY_BANQUET_COACH = "banquet_coach_name";
    private static final String KEY_BANQUET_NOTE = "banquet_coach_note";
    private static final String KEY_RECRUIT_CLIPS = "recruit_cutup_clips_json";
    private static final String KEY_COACH_MEMOS = "postgame_coach_memos_json";

    private static final int GOLD = 0xFFFCC934;
    private static final int GOLD_DARK_FG = 0xFF10161E;
    private static final int EMERALD = 0xFF50E39A;
    private static final int CRIMSON = 0xFFFF5C6C;
    private static final int SKY = 0xFF38BDF8;
    private static final int DEEP_SURFACE = 0xFF070B10;

    private Wave25HighlightsAndKeepsakesSuite() {}

    private static int dp(Context ctx, float val) {
        return Math.round(
                TypedValue.applyDimension(
                        TypedValue.COMPLEX_UNIT_DIP, val, ctx.getResources().getDisplayMetrics()));
    }

    private static String todayIso() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
    }

    private static String formatHhMmSs(long totalSec) {
        long s = Math.max(0L, totalSec);
        long hh = s / 3600L;
        long mm = (s % 3600L) / 60L;
        long ss = s % 60L;
        return String.format(Locale.US, "%02d:%02d:%02d", hh, mm, ss);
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
                Toast.makeText(
                                activity,
                                "Saved PNG to Pictures/SidelineFamily!",
                                Toast.LENGTH_SHORT)
                        .show();
                Intent share = new Intent(Intent.ACTION_SEND);
                share.setType("image/png");
                share.putExtra(Intent.EXTRA_STREAM, uri);
                share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                activity.startActivity(Intent.createChooser(share, shareTitle));
            }
        } catch (Exception e) {
            Toast.makeText(activity, "PNG export error: " + e.getMessage(), Toast.LENGTH_SHORT)
                    .show();
        }
    }

    // =========================================================================
    // 1. LIVE TIMESTAMPED HIGHLIGHT BOOKMARK BUTTON FOR GOPRO / PHONE FILMING
    // =========================================================================
    private static long computeCamElapsedSec(SharedPreferences prefs) {
        long accum = prefs.getLong(KEY_CAM_ACCUM_SEC, 0L);
        boolean running = prefs.getBoolean(KEY_CAM_RUNNING, false);
        long startMs = prefs.getLong(KEY_CAM_START_MS, 0L);
        if (!running || startMs <= 0L) return accum;
        return accum + Math.max(0L, (System.currentTimeMillis() - startMs) / 1000L);
    }

    private static JSONArray loadJsonArray(SharedPreferences prefs, String key) {
        try {
            String raw = prefs.getString(key, "");
            if (raw != null && !raw.isEmpty()) return new JSONArray(raw);
        } catch (Exception ignored) {
        }
        return new JSONArray();
    }

    public static void showHighlightBookmarkSheet(
            final Activity activity,
            final UiTheme theme,
            final GameState game,
            final List<GameState.RosterPlayer> players) {
        final SharedPreferences prefs =
                activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        final LinearLayout body = new LinearLayout(activity);
        final Dialog dlg =
                createSheet(
                        activity,
                        "GoPro & Camera Highlight Tap",
                        "Camera roll timer + -8s pre-roll timecode bookmarks (.CSV)",
                        body);

        final Handler handler = new Handler(Looper.getMainLooper());
        final TextView[] liveClockRef = new TextView[1];
        final Runnable tick =
                new Runnable() {
                    @Override
                    public void run() {
                        if (!dlg.isShowing()) return;
                        if (liveClockRef[0] != null) {
                            liveClockRef[0].setText(formatHhMmSs(computeCamElapsedSec(prefs)));
                        }
                        if (prefs.getBoolean(KEY_CAM_RUNNING, false)) {
                            handler.postDelayed(this, 1000);
                        }
                    }
                };

        final int[] athleteIdx = {-1};
        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        final boolean running = prefs.getBoolean(KEY_CAM_RUNNING, false);
                        final JSONArray bookmarks = loadJsonArray(prefs, KEY_GOPRO_BOOKMARKS);

                        LinearLayout camBox = new LinearLayout(activity);
                        camBox.setOrientation(LinearLayout.VERTICAL);
                        camBox.setPadding(
                                dp(activity, 14),
                                dp(activity, 12),
                                dp(activity, 14),
                                dp(activity, 12));
                        camBox.setBackground(
                                roundedBg(0xFF0F1C2E, 0x4438BDF8, dp(activity, 1), dp(activity, 14)));
                        camBox.addView(
                                makeLabel(
                                        activity,
                                        "GOPRO / TRIPOD CAMERA ROLL CLOCK",
                                        11.5f,
                                        SKY,
                                        true));
                        TextView tvTimer =
                                makeLabel(
                                        activity,
                                        formatHhMmSs(computeCamElapsedSec(prefs)),
                                        26.0f,
                                        Color.WHITE,
                                        true);
                        liveClockRef[0] = tvTimer;
                        camBox.addView(tvTimer);
                        camBox.addView(spaceV(activity, 8));

                        LinearLayout timerBtns = new LinearLayout(activity);
                        timerBtns.setOrientation(LinearLayout.HORIZONTAL);
                        timerBtns.addView(
                                makePillBtn(
                                        activity,
                                        running ? "Pause Cam Clock" : "▶ Start Cam Sync",
                                        running ? CRIMSON : EMERALD,
                                        GOLD_DARK_FG,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                if (running) {
                                                    long cur = computeCamElapsedSec(prefs);
                                                    prefs.edit()
                                                            .putLong(KEY_CAM_ACCUM_SEC, cur)
                                                            .putBoolean(KEY_CAM_RUNNING, false)
                                                            .putLong(KEY_CAM_START_MS, 0L)
                                                            .apply();
                                                } else {
                                                    prefs.edit()
                                                            .putBoolean(KEY_CAM_RUNNING, true)
                                                            .putLong(
                                                                    KEY_CAM_START_MS,
                                                                    System.currentTimeMillis())
                                                            .apply();
                                                }
                                                rebuild[0].run();
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.3f));
                        timerBtns.addView(spaceH(activity, 8));
                        timerBtns.addView(
                                makePillBtn(
                                        activity,
                                        "Reset 00:00:00",
                                        0xFF1A2535,
                                        Color.WHITE,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                prefs.edit()
                                                        .putBoolean(KEY_CAM_RUNNING, false)
                                                        .putLong(KEY_CAM_START_MS, 0L)
                                                        .putLong(KEY_CAM_ACCUM_SEC, 0L)
                                                        .apply();
                                                rebuild[0].run();
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        camBox.addView(timerBtns);
                        body.addView(camBox);
                        body.addView(spaceV(activity, 10));

                        final String selPlayer =
                                (players != null
                                                && athleteIdx[0] >= 0
                                                && athleteIdx[0] < players.size())
                                        ? ("#"
                                                + (players.get(athleteIdx[0]).jersey == null
                                                        ? "-"
                                                        : players.get(athleteIdx[0]).jersey)
                                                + " "
                                                + players.get(athleteIdx[0]).name)
                                        : "";
                        body.addView(
                                makePillBtn(
                                        activity,
                                        "Athlete Tag: "
                                                + (selPlayer.isEmpty()
                                                        ? "Team Play (Tap to cycle ›)"
                                                        : (selPlayer + " ›")),
                                        0xFF152436,
                                        SKY,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                if (players == null || players.isEmpty()) {
                                                    Toast.makeText(
                                                                    activity,
                                                                    "Add players in Roster tab to tag athletes",
                                                                    Toast.LENGTH_SHORT)
                                                            .show();
                                                    return;
                                                }
                                                athleteIdx[0]++;
                                                if (athleteIdx[0] >= players.size())
                                                    athleteIdx[0] = -1;
                                                rebuild[0].run();
                                            }
                                        }));
                        body.addView(spaceV(activity, 8));

                        String[] tags = {
                            "TD",
                            "Big Run",
                            "Deep Catch",
                            "Pancake Block",
                            "Sack / TFL",
                            "INT / PBU"
                        };
                        for (int r = 0; r < 3; r++) {
                            LinearLayout row = new LinearLayout(activity);
                            row.setOrientation(LinearLayout.HORIZONTAL);
                            for (int c = 0; c < 2; c++) {
                                final String tag = tags[r * 2 + c];
                                row.addView(
                                        makePillBtn(
                                                activity,
                                                "★ " + tag,
                                                0xFF282010,
                                                GOLD,
                                                new View.OnClickListener() {
                                                    @Override
                                                    public void onClick(View v) {
                                                        long sec = computeCamElapsedSec(prefs);
                                                        long cutIn = Math.max(0L, sec - 8L);
                                                        try {
                                                            JSONObject b = new JSONObject();
                                                            b.put("camTime", formatHhMmSs(sec));
                                                            b.put("cutIn", formatHhMmSs(cutIn));
                                                            b.put("tag", tag);
                                                            b.put("player", selPlayer);
                                                            b.put(
                                                                    "gameCtx",
                                                                    game.getPeriodShortLabel(
                                                                                    game.period)
                                                                            + " "
                                                                            + GameState.formatClock(
                                                                                    game
                                                                                            .clockSeconds)
                                                                            + " ("
                                                                            + game.awayScore
                                                                            + "-"
                                                                            + game.homeScore
                                                                            + ")");
                                                            bookmarks.put(b);
                                                            prefs.edit()
                                                                    .putString(
                                                                            KEY_GOPRO_BOOKMARKS,
                                                                            bookmarks.toString())
                                                                    .apply();
                                                            Toast.makeText(
                                                                            activity,
                                                                            "Bookmarked "
                                                                                    + tag
                                                                                    + " @ "
                                                                                    + formatHhMmSs(
                                                                                            sec),
                                                                            Toast.LENGTH_SHORT)
                                                                    .show();
                                                            rebuild[0].run();
                                                        } catch (Exception ignored) {
                                                        }
                                                    }
                                                }),
                                        new LinearLayout.LayoutParams(
                                                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                                if (c == 0) row.addView(spaceH(activity, 8));
                            }
                            body.addView(row);
                            body.addView(spaceV(activity, 6));
                        }

                        body.addView(spaceV(activity, 4));
                        body.addView(
                                makeLabel(
                                        activity,
                                        "SAVED HIGHLIGHT TIMECODES (" + bookmarks.length() + ")",
                                        12.5f,
                                        GOLD,
                                        true));
                        body.addView(spaceV(activity, 6));

                        if (bookmarks.length() == 0) {
                            body.addView(
                                    makeLabel(
                                            activity,
                                            "0 highlight bookmarks logged yet.",
                                            12.0f,
                                            0xFF64748B,
                                            false));
                        } else {
                            for (int i = bookmarks.length() - 1; i >= 0; i--) {
                                JSONObject b = bookmarks.optJSONObject(i);
                                if (b == null) continue;
                                TextView item =
                                        makeLabel(
                                                activity,
                                                "["
                                                        + b.optString("camTime")
                                                        + " • Cut-In "
                                                        + b.optString("cutIn")
                                                        + "] "
                                                        + b.optString("tag")
                                                        + (b.optString("player").isEmpty()
                                                                ? ""
                                                                : (" • " + b.optString("player")))
                                                        + " — "
                                                        + b.optString("gameCtx"),
                                                12.0f,
                                                Color.WHITE,
                                                false);
                                item.setPadding(
                                        dp(activity, 10),
                                        dp(activity, 8),
                                        dp(activity, 10),
                                        dp(activity, 8));
                                item.setBackground(
                                        roundedBg(
                                                0xFF101824,
                                                0x24FFFFFF,
                                                dp(activity, 1),
                                                dp(activity, 10)));
                                body.addView(item);
                                body.addView(spaceV(activity, 5));
                            }
                        }

                        body.addView(spaceV(activity, 6));
                        LinearLayout footer = new LinearLayout(activity);
                        footer.setOrientation(LinearLayout.HORIZONTAL);
                        footer.addView(
                                makePillBtn(
                                        activity,
                                        "Export Edit List (.CSV)",
                                        0xFF182A3E,
                                        SKY,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                StringBuilder csv =
                                                        new StringBuilder(
                                                                "Clip,Camera_Time,Suggested_8s_Cut_In,Tag,Athlete,Game_Situation\n");
                                                for (int i = 0; i < bookmarks.length(); i++) {
                                                    JSONObject o = bookmarks.optJSONObject(i);
                                                    if (o == null) continue;
                                                    csv.append(i + 1)
                                                            .append(",")
                                                            .append(o.optString("camTime"))
                                                            .append(",")
                                                            .append(o.optString("cutIn"))
                                                            .append(",\"")
                                                            .append(o.optString("tag"))
                                                            .append("\",\"")
                                                            .append(o.optString("player"))
                                                            .append("\",\"")
                                                            .append(o.optString("gameCtx"))
                                                            .append("\"\n");
                                                }
                                                copyAndShareText(
                                                        activity,
                                                        "GoPro Highlight Edit List CSV",
                                                        csv.toString(),
                                                        "Share GoPro Highlight CSV");
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.2f));
                        footer.addView(spaceH(activity, 8));
                        footer.addView(
                                makePillBtn(
                                        activity,
                                        "Clear (0)",
                                        0xFF28161E,
                                        CRIMSON,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                prefs.edit().remove(KEY_GOPRO_BOOKMARKS).apply();
                                                rebuild[0].run();
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.8f));
                        body.addView(footer);

                        handler.removeCallbacks(tick);
                        if (running) handler.postDelayed(tick, 1000);
                    }
                };
        rebuild[0].run();
        dlg.show();
    }

    // =========================================================================
    // 2. END-OF-SEASON BANQUET PROGRAM & YEARBOOK GENERATOR (1080x1350 .PNG)
    // =========================================================================
    public static void showSeasonBanquetProgramSheet(
            final Activity activity,
            final UiTheme theme,
            final GameState game,
            final List<GameState.RosterPlayer> players,
            final List<SidelineDatabaseHelper.SavedGameSummary> savedGames) {
        final SharedPreferences prefs =
                activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        final LinearLayout body = new LinearLayout(activity);
        final Dialog dlg =
                createSheet(
                        activity,
                        "Banquet Program & Yearbook",
                        "1080×1350 .PNG built strictly from saved games & roster",
                        body);

        int w = 0, l = 0, t = 0, pf = 0, pa = 0;
        final List<SidelineDatabaseHelper.SavedGameSummary> games =
                savedGames != null
                        ? savedGames
                        : new ArrayList<SidelineDatabaseHelper.SavedGameSummary>();
        String focus = (game.homeName == null ? "" : game.homeName.trim().toLowerCase(Locale.US));
        for (SidelineDatabaseHelper.SavedGameSummary g : games) {
            if (g == null) continue;
            int my = g.homeScore;
            int opp = g.awayScore;
            if (!focus.isEmpty()
                    && g.awayName != null
                    && focus.equals(g.awayName.trim().toLowerCase(Locale.US))
                    && (g.homeName == null
                            || !focus.equals(g.homeName.trim().toLowerCase(Locale.US)))) {
                my = g.awayScore;
                opp = g.homeScore;
            }
            pf += my;
            pa += opp;
            if (my > opp) w++;
            else if (my < opp) l++;
            else t++;
        }

        final int fw = w, fl = l, ft = t, fpf = pf, fpa = pa;
        final int rosterCount = players == null ? 0 : players.size();

        LinearLayout hero = new LinearLayout(activity);
        hero.setOrientation(LinearLayout.VERTICAL);
        hero.setPadding(dp(activity, 14), dp(activity, 12), dp(activity, 14), dp(activity, 12));
        hero.setBackground(roundedBg(0xFF131F2F, 0x44FCC934, dp(activity, 1), dp(activity, 14)));
        hero.addView(
                makeLabel(
                        activity,
                        game.homeName
                                + " • RECORD: "
                                + fw
                                + "-"
                                + fl
                                + (ft > 0 ? ("-" + ft) : "")
                                + " ("
                                + games.size()
                                + " Saved Games)",
                        14.0f,
                        GOLD,
                        true));
        hero.addView(spaceV(activity, 4));
        hero.addView(
                makeLabel(
                        activity,
                        "PF "
                                + fpf
                                + " / PA "
                                + fpa
                                + "  •  Honored Roster: "
                                + rosterCount
                                + " Athletes",
                        12.5f,
                        EMERALD,
                        true));
        body.addView(hero);
        body.addView(spaceV(activity, 10));

        final EditText etCoach =
                makeInput(
                        activity,
                        "Head Coach Name",
                        prefs.getString(KEY_BANQUET_COACH, ""),
                        InputType.TYPE_CLASS_TEXT);
        body.addView(etCoach);
        body.addView(spaceV(activity, 8));

        final EditText etNote =
                makeInput(
                        activity,
                        "Coach's Banquet Tribute Note",
                        prefs.getString(
                                KEY_BANQUET_NOTE,
                                "Thank you to every athlete, coach, and family for an unforgettable season of grit and teamwork!"),
                        InputType.TYPE_CLASS_TEXT);
        body.addView(etNote);
        body.addView(spaceV(activity, 12));

        body.addView(
                makePillBtn(
                        activity,
                        "Export 1080×1350 Banquet Program (.PNG)",
                        GOLD,
                        GOLD_DARK_FG,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                String coach = etCoach.getText().toString().trim();
                                String note = etNote.getText().toString().trim();
                                prefs.edit()
                                        .putString(KEY_BANQUET_COACH, coach)
                                        .putString(KEY_BANQUET_NOTE, note)
                                        .apply();
                                FootballRulesEngine.LevelSpec lvl =
                                        FootballRulesEngine.getLevelById(game.levelId);
                                Bitmap bmp =
                                        renderBanquetBitmap(
                                                game.homeName,
                                                lvl.shortName,
                                                fw,
                                                fl,
                                                ft,
                                                fpf,
                                                fpa,
                                                players,
                                                games,
                                                coach,
                                                note);
                                saveAndShareBitmapPng(
                                        activity,
                                        bmp,
                                        "Sideline_Banquet_Program",
                                        "Share Season Banquet Program PNG");
                            }
                        }));
        dlg.show();
    }

    private static Bitmap renderBanquetBitmap(
            String teamName,
            String divisionName,
            int w,
            int l,
            int t,
            int pf,
            int pa,
            List<GameState.RosterPlayer> players,
            List<SidelineDatabaseHelper.SavedGameSummary> games,
            String coach,
            String note) {
        Bitmap bmp = Bitmap.createBitmap(1080, 1350, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);

        Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
        bg.setShader(
                new LinearGradient(
                        0, 0, 1080, 1350, 0xFF070F1A, 0xFF122338, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, 1080, 1350, bg);

        Paint bar = new Paint(Paint.ANTI_ALIAS_FLAG);
        bar.setColor(GOLD);
        c.drawRect(0, 0, 1080, 16, bar);

        Paint pKick = new Paint(Paint.ANTI_ALIAS_FLAG);
        pKick.setColor(GOLD);
        pKick.setTextSize(23f);
        pKick.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        c.drawText("OFFICIAL END-OF-SEASON FOOTBALL BANQUET PROGRAM", 54f, 70f, pKick);

        Paint pTitle = new Paint(Paint.ANTI_ALIAS_FLAG);
        pTitle.setColor(Color.WHITE);
        pTitle.setTextSize(48f);
        pTitle.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        c.drawText(teamName.toUpperCase(Locale.US), 54f, 130f, pTitle);

        Paint pSub = new Paint(Paint.ANTI_ALIAS_FLAG);
        pSub.setColor(EMERALD);
        pSub.setTextSize(24f);
        pSub.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        c.drawText(
                divisionName
                        + "  •  Record: "
                        + w
                        + "-"
                        + l
                        + (t > 0 ? ("-" + t) : "")
                        + "  •  PF "
                        + pf
                        + " / PA "
                        + pa,
                54f,
                172f,
                pSub);

        Paint box = new Paint(Paint.ANTI_ALIAS_FLAG);
        box.setColor(0xFF0E1B2B);
        c.drawRoundRect(new RectF(50f, 205f, 1030f, 815f), 20f, 20f, box);

        pKick.setColor(GOLD);
        pKick.setTextSize(22f);
        int pCount = players == null ? 0 : players.size();
        c.drawText("HONORED SEASON ROSTER (" + pCount + " ATHLETES)", 76f, 245f, pKick);

        Paint pBody = new Paint(Paint.ANTI_ALIAS_FLAG);
        pBody.setTextSize(20f);
        pBody.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        if (pCount == 0) {
            pBody.setColor(0xFF94A3B8);
            c.drawText(
                    "Add players in Roster tab to list honored athletes & jersey numbers.",
                    76f,
                    298f,
                    pBody);
        } else {
            int limit = Math.min(28, pCount);
            for (int i = 0; i < limit; i++) {
                GameState.RosterPlayer p = players.get(i);
                int col = i % 2;
                int row = i / 2;
                float x = col == 0 ? 76f : 548f;
                float y = 290f + row * 36f;
                pKick.setColor(GOLD);
                c.drawText(
                        "#" + (p.jersey == null || p.jersey.isEmpty() ? "-" : p.jersey),
                        x,
                        y,
                        pKick);
                pBody.setColor(Color.WHITE);
                String nm = p.name.length() > 21 ? p.name.substring(0, 21) : p.name;
                c.drawText(
                        nm + " (" + (p.position == null ? "ATH" : p.position) + ")",
                        x + 64f,
                        y,
                        pBody);
            }
        }

        c.drawRoundRect(new RectF(50f, 840f, 1030f, 1115f), 20f, 20f, box);
        pKick.setColor(SKY);
        c.drawText("SEASON RESULTS LEDGER (" + games.size() + " SAVED GAMES)", 76f, 880f, pKick);
        if (games.isEmpty()) {
            pBody.setColor(0xFF94A3B8);
            c.drawText("Save completed games to list season scores here.", 76f, 926f, pBody);
        } else {
            int gLim = Math.min(8, games.size());
            for (int i = 0; i < gLim; i++) {
                SidelineDatabaseHelper.SavedGameSummary g = games.get(i);
                int col = i % 2;
                int row = i / 2;
                float x = col == 0 ? 76f : 548f;
                float y = 926f + row * 42f;
                pBody.setColor(0xFFE2E8F0);
                c.drawText(
                        g.awayName + " " + g.awayScore + " - " + g.homeScore + " " + g.homeName,
                        x,
                        y,
                        pBody);
            }
        }

        pKick.setColor(GOLD);
        c.drawText(
                "COACH'S TRIBUTE" + (coach.isEmpty() ? "" : (" — COACH " + coach.toUpperCase(Locale.US))),
                54f,
                1168f,
                pKick);
        pBody.setColor(Color.WHITE);
        String line1 = note.length() > 88 ? note.substring(0, 88) : note;
        c.drawText(line1, 54f, 1206f, pBody);
        if (note.length() > 88) {
            String line2 = note.length() > 176 ? note.substring(88, 176) : note.substring(88);
            c.drawText(line2, 54f, 1236f, pBody);
        }

        pBody.setColor(0xFF64748B);
        pBody.setTextSize(17f);
        c.drawText(
                "Sideline Family • Official Season Banquet & Yearbook Keepsake • " + todayIso(),
                54f,
                1312f,
                pBody);
        return bmp;
    }

    // =========================================================================
    // 3. SENIOR NIGHT / MOVING-UP TRIBUTE POSTER STUDIO (1080x1350 .PNG)
    // =========================================================================
    public static void showSeniorNightTributePosterSheet(
            final Activity activity,
            final UiTheme theme,
            final GameState game,
            final List<GameState.RosterPlayer> players) {
        final LinearLayout body = new LinearLayout(activity);
        final Dialog dlg =
                createSheet(
                        activity,
                        "Senior Night & Tribute Poster",
                        "1080×1350 stadium-spotlight .PNG ceremony poster",
                        body);

        final String[] ceremonies = {
            "SENIOR NIGHT TRIBUTE",
            "8TH-GRADE MOVING-UP NIGHT",
            "YOUTH GRADUATION SPOTLIGHT",
            "CAPTAIN RECOGNITION NIGHT"
        };
        final int[] cerIdx = {0};

        GameState.RosterPlayer first = (players != null && !players.isEmpty()) ? players.get(0) : null;
        final EditText etName =
                makeInput(
                        activity,
                        "Athlete Full Name",
                        first != null ? first.name : "",
                        InputType.TYPE_CLASS_TEXT);
        final EditText etJersey =
                makeInput(
                        activity,
                        "Jersey # (e.g. 7)",
                        first != null && first.jersey != null ? first.jersey : "",
                        InputType.TYPE_CLASS_TEXT);
        final EditText etPos =
                makeInput(
                        activity,
                        "Position(s) (e.g. QB / FS)",
                        first != null && first.position != null ? first.position : "ATH",
                        InputType.TYPE_CLASS_TEXT);
        final EditText etSeasons =
                makeInput(activity, "Seasons Played (e.g. 4 Seasons)", "4 Seasons", InputType.TYPE_CLASS_TEXT);
        final EditText etEscorts =
                makeInput(activity, "Escorted By (Parents / Family)", "", InputType.TYPE_CLASS_TEXT);
        final EditText etNext =
                makeInput(
                        activity,
                        "Next Chapter / High School / College",
                        "",
                        InputType.TYPE_CLASS_TEXT);

        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        body.addView(
                                makePillBtn(
                                        activity,
                                        "Ceremony: " + ceremonies[cerIdx[0]] + " ›",
                                        0xFF17273B,
                                        GOLD,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                cerIdx[0] = (cerIdx[0] + 1) % ceremonies.length;
                                                rebuild[0].run();
                                            }
                                        }));
                        body.addView(spaceV(activity, 8));
                        if (etName.getParent() != null)
                            ((ViewGroup) etName.getParent()).removeView(etName);
                        if (etJersey.getParent() != null)
                            ((ViewGroup) etJersey.getParent()).removeView(etJersey);
                        if (etPos.getParent() != null)
                            ((ViewGroup) etPos.getParent()).removeView(etPos);
                        if (etSeasons.getParent() != null)
                            ((ViewGroup) etSeasons.getParent()).removeView(etSeasons);
                        if (etEscorts.getParent() != null)
                            ((ViewGroup) etEscorts.getParent()).removeView(etEscorts);
                        if (etNext.getParent() != null)
                            ((ViewGroup) etNext.getParent()).removeView(etNext);

                        body.addView(etName);
                        body.addView(spaceV(activity, 6));
                        body.addView(etJersey);
                        body.addView(spaceV(activity, 6));
                        body.addView(etPos);
                        body.addView(spaceV(activity, 6));
                        body.addView(etSeasons);
                        body.addView(spaceV(activity, 6));
                        body.addView(etEscorts);
                        body.addView(spaceV(activity, 6));
                        body.addView(etNext);
                        body.addView(spaceV(activity, 10));

                        body.addView(
                                makePillBtn(
                                        activity,
                                        "Export 1080×1350 Tribute Poster (.PNG)",
                                        GOLD,
                                        GOLD_DARK_FG,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                String nm = etName.getText().toString().trim();
                                                if (nm.isEmpty()) nm = "Honored Athlete";
                                                String jer = etJersey.getText().toString().trim();
                                                if (jer.isEmpty()) jer = "1";
                                                Bitmap bmp =
                                                        renderSeniorPosterBitmap(
                                                                ceremonies[cerIdx[0]],
                                                                game.homeName,
                                                                nm,
                                                                jer,
                                                                etPos.getText().toString().trim(),
                                                                etSeasons
                                                                        .getText()
                                                                        .toString()
                                                                        .trim(),
                                                                etEscorts
                                                                        .getText()
                                                                        .toString()
                                                                        .trim(),
                                                                etNext.getText().toString().trim());
                                                saveAndShareBitmapPng(
                                                        activity,
                                                        bmp,
                                                        "Sideline_Senior_Tribute",
                                                        "Share Senior Night Tribute Poster PNG");
                                            }
                                        }));
                    }
                };
        rebuild[0].run();
        dlg.show();
    }

    private static Bitmap renderSeniorPosterBitmap(
            String ceremony,
            String teamName,
            String athlete,
            String jersey,
            String pos,
            String seasons,
            String escorts,
            String nextChapter) {
        Bitmap bmp = Bitmap.createBitmap(1080, 1350, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);

        Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
        bg.setShader(
                new LinearGradient(
                        0, 0, 1080, 1350, 0xFF050A12, 0xFF102238, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, 1080, 1350, bg);

        Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG);
        glow.setShader(
                new RadialGradient(
                        540f,
                        460f,
                        480f,
                        0x44FCC934,
                        0x00FCC934,
                        Shader.TileMode.CLAMP));
        c.drawRect(0, 0, 1080, 1350, glow);

        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setTextAlign(Paint.Align.CENTER);
        p.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));

        p.setColor(GOLD);
        p.setTextSize(28f);
        c.drawText(ceremony.toUpperCase(Locale.US), 540f, 110f, p);

        p.setColor(0xFF94A3B8);
        p.setTextSize(24f);
        c.drawText(teamName.toUpperCase(Locale.US), 540f, 154f, p);

        Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
        ring.setColor(0x24FCC934);
        c.drawCircle(540f, 470f, 210f, ring);
        ring.setStyle(Paint.Style.STROKE);
        ring.setStrokeWidth(6f);
        ring.setColor(GOLD);
        c.drawCircle(540f, 470f, 210f, ring);

        p.setColor(GOLD);
        p.setTextSize(172f);
        c.drawText("#" + jersey, 540f, 530f, p);

        p.setColor(Color.WHITE);
        p.setTextSize(62f);
        c.drawText(athlete.toUpperCase(Locale.US), 540f, 790f, p);

        p.setColor(EMERALD);
        p.setTextSize(30f);
        c.drawText(pos + (seasons.isEmpty() ? "" : ("  •  " + seasons)), 540f, 846f, p);

        if (!escorts.isEmpty()) {
            p.setColor(0xFFCBD5E1);
            p.setTextSize(25f);
            c.drawText("Escorted By: " + escorts, 540f, 956f, p);
        }
        if (!nextChapter.isEmpty()) {
            p.setColor(SKY);
            p.setTextSize(26f);
            c.drawText("Next Chapter: " + nextChapter, 540f, 1020f, p);
        }

        p.setColor(0xFF64748B);
        p.setTextSize(19f);
        c.drawText("Sideline Family Tribute Studio  •  " + todayIso(), 540f, 1292f, p);
        return bmp;
    }

    // =========================================================================
    // 4. ATHLETE RECRUITING CUTUP SHOT-LIST EXPORTER (.CSV)
    // =========================================================================
    private static final String[] RECRUIT_BUCKETS = {
        "1. Opening WOW Top-5 Reel (First 45s)",
        "2. 3rd-Down & Red-Zone Clutch",
        "3. Physicality, Finish & Blocking"
    };

    public static void showRecruitingCutupShotListSheet(
            final Activity activity, final UiTheme theme, final GameState game) {
        final SharedPreferences prefs =
                activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        final LinearLayout body = new LinearLayout(activity);
        final Dialog dlg =
                createSheet(
                        activity,
                        "Recruiting Cutup Shot-List",
                        "College coach 45-sec WOW reel ordering + .CSV export",
                        body);

        final int[] bIdx = {0};
        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        final JSONArray clips = loadJsonArray(prefs, KEY_RECRUIT_CLIPS);

                        body.addView(
                                makePillBtn(
                                        activity,
                                        "Bucket: " + RECRUIT_BUCKETS[bIdx[0]] + " ›",
                                        0xFF17273B,
                                        GOLD,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                bIdx[0] = (bIdx[0] + 1) % RECRUIT_BUCKETS.length;
                                                rebuild[0].run();
                                            }
                                        }));
                        body.addView(spaceV(activity, 7));

                        final EditText etTcIn =
                                makeInput(
                                        activity,
                                        "Timecode In (e.g. 00:12:04)",
                                        "",
                                        InputType.TYPE_CLASS_TEXT);
                        final EditText etTcOut =
                                makeInput(
                                        activity,
                                        "Timecode Out (e.g. 00:12:15)",
                                        "",
                                        InputType.TYPE_CLASS_TEXT);
                        final EditText etShadow =
                                makeInput(
                                        activity,
                                        "Pre-Snap Spot Shadow (e.g. Left Slot #7)",
                                        "",
                                        InputType.TYPE_CLASS_TEXT);
                        final EditText etDesc =
                                makeInput(
                                        activity,
                                        "Play Result (e.g. 42-yd seam TD vs Cover 2)",
                                        "",
                                        InputType.TYPE_CLASS_TEXT);

                        LinearLayout tcRow = new LinearLayout(activity);
                        tcRow.setOrientation(LinearLayout.HORIZONTAL);
                        tcRow.addView(
                                etTcIn,
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        tcRow.addView(spaceH(activity, 6));
                        tcRow.addView(
                                etTcOut,
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        body.addView(tcRow);
                        body.addView(spaceV(activity, 6));
                        body.addView(etShadow);
                        body.addView(spaceV(activity, 6));
                        body.addView(etDesc);
                        body.addView(spaceV(activity, 8));

                        body.addView(
                                makePillBtn(
                                        activity,
                                        "+ Add Clip to Recruiting Shot-List",
                                        EMERALD,
                                        GOLD_DARK_FG,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                String desc = etDesc.getText().toString().trim();
                                                if (desc.isEmpty()) {
                                                    Toast.makeText(
                                                                    activity,
                                                                    "Enter play result first",
                                                                    Toast.LENGTH_SHORT)
                                                            .show();
                                                    return;
                                                }
                                                try {
                                                    List<JSONObject> list = new ArrayList<>();
                                                    for (int i = 0; i < clips.length(); i++) {
                                                        JSONObject o = clips.optJSONObject(i);
                                                        if (o != null) list.add(o);
                                                    }
                                                    JSONObject c = new JSONObject();
                                                    c.put("bucket", RECRUIT_BUCKETS[bIdx[0]]);
                                                    c.put(
                                                            "tcIn",
                                                            etTcIn.getText()
                                                                            .toString()
                                                                            .trim()
                                                                            .isEmpty()
                                                                    ? "00:00:00"
                                                                    : etTcIn.getText()
                                                                            .toString()
                                                                            .trim());
                                                    c.put(
                                                            "tcOut",
                                                            etTcOut.getText()
                                                                            .toString()
                                                                            .trim()
                                                                            .isEmpty()
                                                                    ? "00:00:10"
                                                                    : etTcOut.getText()
                                                                            .toString()
                                                                            .trim());
                                                    c.put(
                                                            "shadow",
                                                            etShadow.getText().toString().trim());
                                                    c.put("desc", desc);
                                                    list.add(c);
                                                    Collections.sort(
                                                            list,
                                                            new Comparator<JSONObject>() {
                                                                @Override
                                                                public int compare(
                                                                        JSONObject a,
                                                                        JSONObject b) {
                                                                    return a.optString("bucket")
                                                                            .compareTo(
                                                                                    b.optString(
                                                                                            "bucket"));
                                                                }
                                                            });
                                                    JSONArray sorted = new JSONArray();
                                                    for (JSONObject item : list) sorted.put(item);
                                                    prefs.edit()
                                                            .putString(
                                                                    KEY_RECRUIT_CLIPS,
                                                                    sorted.toString())
                                                            .apply();
                                                    rebuild[0].run();
                                                } catch (Exception ignored) {
                                                }
                                            }
                                        }));
                        body.addView(spaceV(activity, 10));

                        body.addView(
                                makeLabel(
                                        activity,
                                        "ORDERED RECRUITING REEL (" + clips.length() + " CLIPS)",
                                        12.5f,
                                        SKY,
                                        true));
                        body.addView(spaceV(activity, 5));

                        if (clips.length() == 0) {
                            body.addView(
                                    makeLabel(
                                            activity,
                                            "0 recruiting clips added yet.",
                                            12.0f,
                                            0xFF64748B,
                                            false));
                        } else {
                            for (int i = 0; i < clips.length(); i++) {
                                JSONObject c = clips.optJSONObject(i);
                                if (c == null) continue;
                                TextView tv =
                                        makeLabel(
                                                activity,
                                                "#"
                                                        + (i + 1)
                                                        + " • "
                                                        + c.optString("bucket")
                                                        + "\n["
                                                        + c.optString("tcIn")
                                                        + " -> "
                                                        + c.optString("tcOut")
                                                        + "] "
                                                        + c.optString("desc")
                                                        + (c.optString("shadow").isEmpty()
                                                                ? ""
                                                                : (" (Shadow: "
                                                                        + c.optString("shadow")
                                                                        + ")")),
                                                12.0f,
                                                Color.WHITE,
                                                false);
                                tv.setPadding(
                                        dp(activity, 10),
                                        dp(activity, 8),
                                        dp(activity, 10),
                                        dp(activity, 8));
                                tv.setBackground(
                                        roundedBg(
                                                0xFF101824,
                                                0x22FFFFFF,
                                                dp(activity, 1),
                                                dp(activity, 10)));
                                body.addView(tv);
                                body.addView(spaceV(activity, 5));
                            }
                        }

                        body.addView(spaceV(activity, 6));
                        LinearLayout footer = new LinearLayout(activity);
                        footer.setOrientation(LinearLayout.HORIZONTAL);
                        footer.addView(
                                makePillBtn(
                                        activity,
                                        "Export Shot-List (.CSV)",
                                        0xFF182A3E,
                                        SKY,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                StringBuilder csv =
                                                        new StringBuilder(
                                                                "Order,Bucket,TC_In,TC_Out,Spot_Shadow,Play_Result\n");
                                                for (int i = 0; i < clips.length(); i++) {
                                                    JSONObject c = clips.optJSONObject(i);
                                                    if (c == null) continue;
                                                    csv.append(i + 1)
                                                            .append(",\"")
                                                            .append(c.optString("bucket"))
                                                            .append("\",")
                                                            .append(c.optString("tcIn"))
                                                            .append(",")
                                                            .append(c.optString("tcOut"))
                                                            .append(",\"")
                                                            .append(c.optString("shadow"))
                                                            .append("\",\"")
                                                            .append(
                                                                    c.optString("desc")
                                                                            .replace("\"", "'"))
                                                            .append("\"\n");
                                                }
                                                copyAndShareText(
                                                        activity,
                                                        "Recruiting Cutup Shot-List CSV",
                                                        csv.toString(),
                                                        "Export Recruiting Shot-List CSV");
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.2f));
                        footer.addView(spaceH(activity, 8));
                        footer.addView(
                                makePillBtn(
                                        activity,
                                        "Clear (0)",
                                        0xFF28161E,
                                        CRIMSON,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                prefs.edit().remove(KEY_RECRUIT_CLIPS).apply();
                                                rebuild[0].run();
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.8f));
                        body.addView(footer);
                    }
                };
        rebuild[0].run();
        dlg.show();
    }

    // =========================================================================
    // 5. POSTGAME COACH'S 30s SIDELINE MEMO LOCKER (Hub 3: Coach & Playbook)
    // =========================================================================
    public static void showPostgameCoachMemoLockerSheet(
            final Activity activity, final UiTheme theme, final GameState game) {
        final SharedPreferences prefs =
                activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        final LinearLayout body = new LinearLayout(activity);
        final Dialog dlg =
                createSheet(
                        activity,
                        "30s Postgame Coach Memo Locker",
                        "Capture Tuesday film & practice adjustments before leaving turf",
                        body);

        final Handler handler = new Handler(Looper.getMainLooper());
        final int[] timerSec = {0};

        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        final JSONArray memos = loadJsonArray(prefs, KEY_COACH_MEMOS);
                        final String matchupTag =
                                game.awayName
                                        + " "
                                        + game.awayScore
                                        + " - "
                                        + game.homeScore
                                        + " "
                                        + game.homeName;

                        LinearLayout top = new LinearLayout(activity);
                        top.setOrientation(LinearLayout.VERTICAL);
                        top.setPadding(
                                dp(activity, 13),
                                dp(activity, 11),
                                dp(activity, 13),
                                dp(activity, 11));
                        top.setBackground(
                                roundedBg(0xFF0E231B, 0x4450E39A, dp(activity, 1), dp(activity, 13)));
                        top.addView(
                                makeLabel(
                                        activity,
                                        "TAGGED MATCHUP: " + matchupTag,
                                        12.5f,
                                        EMERALD,
                                        true));
                        top.addView(spaceV(activity, 4));
                        top.addView(
                                makeLabel(
                                        activity,
                                        timerSec[0] > 0
                                                ? ("🎙 30s SIDELINE DICTATION CLOCK: "
                                                        + timerSec[0]
                                                        + "s REMAINING")
                                                : "Tap Pixel keyboard voice mic or type your 30-second Tuesday film reminders below.",
                                        12.0f,
                                        timerSec[0] > 0 ? GOLD : 0xFFCBD5E1,
                                        timerSec[0] > 0));
                        body.addView(top);
                        body.addView(spaceV(activity, 8));

                        final EditText etMemo =
                                makeInput(
                                        activity,
                                        "Dictate or type Tuesday film & practice focus...",
                                        "",
                                        InputType.TYPE_CLASS_TEXT);
                        body.addView(etMemo);
                        body.addView(spaceV(activity, 8));

                        LinearLayout btnRow = new LinearLayout(activity);
                        btnRow.setOrientation(LinearLayout.HORIZONTAL);
                        btnRow.addView(
                                makePillBtn(
                                        activity,
                                        "▶ Start 30s Pacing Clock",
                                        0xFF182A3E,
                                        SKY,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                timerSec[0] = 30;
                                                etMemo.requestFocus();
                                                handler.postDelayed(
                                                        new Runnable() {
                                                            @Override
                                                            public void run() {
                                                                if (!dlg.isShowing()
                                                                        || timerSec[0] <= 0) return;
                                                                timerSec[0]--;
                                                                if (timerSec[0] == 0) {
                                                                    Toast.makeText(
                                                                                    activity,
                                                                                    "30s complete — tap Save Memo!",
                                                                                    Toast.LENGTH_SHORT)
                                                                            .show();
                                                                } else {
                                                                    handler.postDelayed(this, 1000);
                                                                }
                                                            }
                                                        },
                                                        1000);
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        btnRow.addView(spaceH(activity, 8));
                        btnRow.addView(
                                makePillBtn(
                                        activity,
                                        "+ Save Memo",
                                        GOLD,
                                        GOLD_DARK_FG,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                String note = etMemo.getText().toString().trim();
                                                if (note.isEmpty()) return;
                                                try {
                                                    JSONObject m = new JSONObject();
                                                    m.put("date", todayIso());
                                                    m.put("matchup", matchupTag);
                                                    m.put("note", note);
                                                    memos.put(m);
                                                    prefs.edit()
                                                            .putString(
                                                                    KEY_COACH_MEMOS,
                                                                    memos.toString())
                                                            .apply();
                                                    timerSec[0] = 0;
                                                    rebuild[0].run();
                                                } catch (Exception ignored) {
                                                }
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        body.addView(btnRow);
                        body.addView(spaceV(activity, 10));

                        body.addView(
                                makeLabel(
                                        activity,
                                        "SAVED POSTGAME MEMOS (" + memos.length() + ")",
                                        12.5f,
                                        GOLD,
                                        true));
                        body.addView(spaceV(activity, 6));

                        if (memos.length() == 0) {
                            body.addView(
                                    makeLabel(
                                            activity,
                                            "0 postgame memos saved yet.",
                                            12.0f,
                                            0xFF64748B,
                                            false));
                        } else {
                            for (int i = memos.length() - 1; i >= 0; i--) {
                                JSONObject m = memos.optJSONObject(i);
                                if (m == null) continue;
                                TextView tv =
                                        makeLabel(
                                                activity,
                                                m.optString("date")
                                                        + " • "
                                                        + m.optString("matchup")
                                                        + "\n"
                                                        + m.optString("note"),
                                                12.2f,
                                                Color.WHITE,
                                                false);
                                tv.setPadding(
                                        dp(activity, 10),
                                        dp(activity, 8),
                                        dp(activity, 10),
                                        dp(activity, 8));
                                tv.setBackground(
                                        roundedBg(
                                                0xFF101824,
                                                0x24FFFFFF,
                                                dp(activity, 1),
                                                dp(activity, 10)));
                                body.addView(tv);
                                body.addView(spaceV(activity, 5));
                            }
                        }
                    }
                };
        rebuild[0].run();
        dlg.show();
    }

    // =========================================================================
    // 6. VERIFIED SEASON MILESTONE TROPHY CASE (Strictly Real Saved Games)
    // =========================================================================
    public static void showSeasonMilestoneTrophyCaseSheet(
            final Activity activity,
            final UiTheme theme,
            final GameState game,
            final List<SidelineDatabaseHelper.SavedGameSummary> savedGames) {
        final LinearLayout body = new LinearLayout(activity);
        final Dialog dlg =
                createSheet(
                        activity,
                        "Verified Season Milestone Case",
                        "Zero fake badges • Strictly earned from saved games & plays",
                        body);

        List<SidelineDatabaseHelper.SavedGameSummary> games =
                savedGames != null
                        ? savedGames
                        : new ArrayList<SidelineDatabaseHelper.SavedGameSummary>();
        int wins = 0, shutouts = 0, high25 = 0, oneScore = 0, maxStreak = 0, curStreak = 0;
        for (SidelineDatabaseHelper.SavedGameSummary g : games) {
            if (g == null) continue;
            int hi = Math.max(g.homeScore, g.awayScore);
            int lo = Math.min(g.homeScore, g.awayScore);
            if (g.homeScore != g.awayScore) {
                wins++;
                curStreak++;
                if (curStreak > maxStreak) maxStreak = curStreak;
                if (lo == 0) shutouts++;
                if (hi - lo <= 8) oneScore++;
            } else {
                curStreak = 0;
            }
            if (hi >= 25) high25++;
        }
        int playCount = game.plays == null ? 0 : game.plays.size();

        String[][] defs = {
            {"Kickoff Premiere", "Save your 1st official game in Sideline Family"},
            {"First Victory Ball", "Record a completed winning matchup"},
            {"Lockdown Zero Shutout", "Hold an opponent to 0 points in a saved game"},
            {"25+ Point Fireworks", "Score 25+ points in a saved matchup"},
            {"One-Score Clutch Finish", "Win a tight one-possession game (≤8 pts)"},
            {"3-Game Roll Streak", "Log 3 consecutive non-tie decisions"},
            {"5-Week Season Campaign", "Archive 5 or more saved games"},
            {"10-Play Drive Historian", "Log 10+ live plays in the active game feed"}
        };
        boolean[] unlocked = {
            games.size() >= 1,
            wins >= 1,
            shutouts >= 1,
            high25 >= 1,
            oneScore >= 1,
            maxStreak >= 3,
            games.size() >= 5,
            playCount >= 10
        };

        int unlockedCount = 0;
        for (boolean u : unlocked) if (u) unlockedCount++;

        LinearLayout hero = new LinearLayout(activity);
        hero.setOrientation(LinearLayout.VERTICAL);
        hero.setPadding(dp(activity, 14), dp(activity, 12), dp(activity, 14), dp(activity, 12));
        hero.setBackground(roundedBg(0xFF161F2D, 0x44FCC934, dp(activity, 1), dp(activity, 14)));
        hero.addView(
                makeLabel(
                        activity,
                        "UNLOCKED TROPHIES: " + unlockedCount + " / " + defs.length,
                        15.0f,
                        GOLD,
                        true));
        hero.addView(spaceV(activity, 4));
        hero.addView(
                makeLabel(
                        activity,
                        "Computed from "
                                + games.size()
                                + " saved games and "
                                + playCount
                                + " active play-by-play entries.",
                        12.0f,
                        0xFF94A3B8,
                        false));
        body.addView(hero);
        body.addView(spaceV(activity, 10));

        for (int i = 0; i < defs.length; i++) {
            LinearLayout card = new LinearLayout(activity);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(dp(activity, 12), dp(activity, 10), dp(activity, 12), dp(activity, 10));
            card.setBackground(
                    roundedBg(
                            unlocked[i] ? 0xFF0E241C : 0xFF101824,
                            unlocked[i] ? EMERALD : 0x22FFFFFF,
                            dp(activity, 1),
                            dp(activity, 12)));
            card.addView(
                    makeLabel(
                            activity,
                            (unlocked[i] ? "🏆 " : "🔒 ") + defs[i][0],
                            13.5f,
                            unlocked[i] ? GOLD : 0xFF94A3B8,
                            true));
            card.addView(spaceV(activity, 2));
            card.addView(makeLabel(activity, defs[i][1], 12.0f, 0xFFCBD5E1, false));
            body.addView(card);
            body.addView(spaceV(activity, 6));
        }

        dlg.show();
    }
}
