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
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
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
 * Sideline Family — Youth & BAYFL Compliance & Protest-Proofing Suite (Wave 22 / v8.4.0):
 * 1. Live MPR Auto-Substitution Suggestor (Hub 3: Coach & Playbook)
 * 2. BAYFL Tweener Varsity/JV Quarter & Snap-Cap Monitor (Hub 7: Leagues & Pro Live)
 * 3. DOB & Grade-Cutoff Division Eligibility Verifier by Organization (Hub 7: Leagues & Pro Live)
 * 4. Striper / Ball-Carrier & Flag 2-TD Cap Live Lineup Guard (Hub 3: Coach & Playbook)
 * 5. Official Protest & Rule-Citation Bookmark Card (Hub 1: Game & Referee)
 * 6. Certified Pre-Game Roster Exchange Sheet (.PNG & Share) (Hub 5: Team & Parents)
 * Strictly zero artificial/pre-populated numbers or automatic Google Calendar writes.
 */
public final class Wave22YouthComplianceSuite {

    private static final String PREFS_NAME = "sideline_v84_wave22_compliance_v1";
    private static final String KEY_MPR_SNAPS = "mpr_snaps_json";
    private static final String KEY_MPR_EXCUSED = "mpr_excused_json";
    private static final String KEY_MPR_TARGET = "mpr_target_plays";
    private static final String KEY_MPR_WAVE = "mpr_wave_size";
    private static final String KEY_TWEENERS = "bayfl_tweeners_json";
    private static final String KEY_ELIGIBILITY = "dob_eligibility_json";
    private static final String KEY_STRIPERS = "stripers_map_json";
    private static final String KEY_FLAG_TDS_H1 = "flag_tds_h1_json";
    private static final String KEY_FLAG_TDS_H2 = "flag_tds_h2_json";
    private static final String KEY_PROTESTS = "protest_bookmarks_json";
    private static final String KEY_COACH_NAME = "roster_exchange_head_coach";
    private static final String KEY_FIELD_NAME = "roster_exchange_field_name";

    private static final int GOLD = 0xFFFCC934;
    private static final int GOLD_DARK_FG = 0xFF10161E;
    private static final int EMERALD = 0xFF50E39A;
    private static final int CRIMSON = 0xFFFF5C6C;
    private static final int SKY = 0xFF38BDF8;
    private static final int DEEP_SURFACE = 0xFF070B10;

    private static final String[][] PROTEST_CITATIONS = {
        {
            "BAYFL",
            "BAYFL Bylaws Art. XIV — 24-Hr Written Protest Procedure",
            "Rule-misapplication protest must be filed within 24 hrs ($100 fee; Appeals within 24 hrs w/ $250 refundable fee). Judgment calls are not protestable."
        },
        {
            "BAYFL",
            "BAYFL Mighty Mites & JV Mites — No Blitzing (15-Yd Foul)",
            "Max 6 defenders on LOS; LBs/DBs must remain stationary behind LOS until snap/handoff. Illegal blitz = 15-yd penalty."
        },
        {
            "BAYFL",
            "BAYFL Mighty Mites JV & Mites JV — 20-Yd Walk-Off Punt",
            "Coach may declare a protected 20-yd Walk-Off Punt on 4th down (half-the-distance inside opponent 40)."
        },
        {
            "BAYFL",
            "BAYFL Mercy Clock (22+ Optional / 35+ Mandatory PIAA)",
            "Continuous running clock option at 22+ point differential in 2nd Half; mandatory PIAA running clock at 35+ pts."
        },
        {
            "BAYFL",
            "BAYFL PAT Scoring — Kicked PAT (+2) & 5-Yd Try (+2)",
            "TD = 6 pts; Run/Pass PAT = +1 pt; Run/Pass PAT from 5-yd = +2 pts; Kicked PAT = +2 pts; FG = +3 pts."
        },
        {
            "NFHS",
            "NFHS Rule 3-4 — Untimed Down Extension on Live-Ball Foul",
            "Period extends for an untimed down if an accepted live-ball foul occurs on the last timed down (unless loss-of-down foul)."
        },
        {
            "NFHS",
            "NFHS Rule 10-4 — Half-the-Distance Enforcement Ceiling",
            "No distance penalty may exceed half the distance from the enforcement spot to the offending team's goal line."
        },
        {
            "NFL FLAG",
            "NFL FLAG — 7-Second Pass Clock & 7-Yd Rusher Cushion",
            "QB has 7.0s to release pass; any blitzer must align at least 7 yards off the LOS at the snap."
        }
    };

    private Wave22YouthComplianceSuite() {}

    private static int dp(Context ctx, float val) {
        return Math.round(
                TypedValue.applyDimension(
                        TypedValue.COMPLEX_UNIT_DIP, val, ctx.getResources().getDisplayMetrics()));
    }

    private static String nowTimestamp() {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(new Date());
    }

    private static String todayIso() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
    }

    private static String formatMmSs(int sec) {
        int s = Math.max(0, sec);
        return String.format(Locale.US, "%d:%02d", s / 60, s % 60);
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
            Toast.makeText(activity, "Unable to export PNG: " + e.getMessage(), Toast.LENGTH_SHORT)
                    .show();
        }
    }

    private static JSONObject loadJsonObj(SharedPreferences prefs, String key) {
        try {
            return new JSONObject(prefs.getString(key, "{}"));
        } catch (Exception e) {
            return new JSONObject();
        }
    }

    private static List<JSONObject> loadJsonList(SharedPreferences prefs, String key) {
        List<JSONObject> list = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(prefs.getString(key, "[]"));
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o != null) list.add(o);
            }
        } catch (Exception ignored) {
        }
        return list;
    }

    private static void saveJsonList(
            SharedPreferences prefs, String key, List<JSONObject> objects) {
        JSONArray arr = new JSONArray();
        for (int i = 0; i < objects.size(); i++) {
            arr.put(objects.get(i));
        }
        prefs.edit().putString(key, arr.toString()).apply();
    }

    private static String playerKey(GameState.RosterPlayer p) {
        return (p.side == null ? "home" : p.side)
                + "::"
                + (p.jersey == null ? "" : p.jersey)
                + "::"
                + (p.name == null ? "" : p.name);
    }

    private static List<GameState.RosterPlayer> sortedRoster(
            SidelineDatabaseHelper dbHelper, String sideFilter) {
        List<GameState.RosterPlayer> raw =
                dbHelper != null ? dbHelper.listFamilyPlayers() : new ArrayList<GameState.RosterPlayer>();
        List<GameState.RosterPlayer> out = new ArrayList<>();
        for (int i = 0; i < raw.size(); i++) {
            GameState.RosterPlayer p = raw.get(i);
            if (p == null || p.name == null || p.name.trim().isEmpty()) continue;
            if ("all".equals(sideFilter) || p.side == null || sideFilter.equals(p.side)) {
                out.add(p);
            }
        }
        Collections.sort(
                out,
                new Comparator<GameState.RosterPlayer>() {
                    @Override
                    public int compare(GameState.RosterPlayer a, GameState.RosterPlayer b) {
                        int ja = parseJerseyInt(a.jersey);
                        int jb = parseJerseyInt(b.jersey);
                        if (ja != jb) return ja - jb;
                        return a.name.compareToIgnoreCase(b.name);
                    }
                });
        return out;
    }

    private static int parseJerseyInt(String j) {
        if (j == null) return 9999;
        String digits = j.replaceAll("\\D+", "");
        if (digits.isEmpty()) return 9999;
        try {
            return Integer.parseInt(digits);
        } catch (Exception e) {
            return 9999;
        }
    }

    // =========================================================================
    // 1. LIVE MPR AUTO-SUBSTITUTION SUGGESTOR (Hub 3: Coach & Playbook)
    // =========================================================================
    public static void showLiveMprAutoSubSuggestorSheet(
            final Activity activity,
            final UiTheme theme,
            final GameState game,
            final SidelineDatabaseHelper dbHelper) {
        final SharedPreferences prefs =
                activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        final int defaultTarget =
                (game != null && game.levelId != null && game.levelId.contains("flag")) ? 8 : 6;
        final String[] sideFilter = {"home"};
        final int[] targetPlays = {prefs.getInt(KEY_MPR_TARGET, defaultTarget)};
        final int[] waveSize = {prefs.getInt(KEY_MPR_WAVE, 5)};

        final LinearLayout body = new LinearLayout(activity);
        final Dialog dlg =
                createSheet(
                        activity,
                        "Live MPR Auto-Sub Suggestor",
                        "MINIMUM-PLAY SNAP TRACKER & NEXT-DRIVE SUB GROUP",
                        body);

        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        final JSONObject snapsObj = loadJsonObj(prefs, KEY_MPR_SNAPS);
                        final JSONObject excusedObj = loadJsonObj(prefs, KEY_MPR_EXCUSED);
                        final List<GameState.RosterPlayer> players =
                                sortedRoster(dbHelper, sideFilter[0]);

                        final List<GameState.RosterPlayer> unmet = new ArrayList<>();
                        int activeCount = 0;
                        int totalDeficit = 0;
                        for (int i = 0; i < players.size(); i++) {
                            GameState.RosterPlayer p = players.get(i);
                            String k = playerKey(p);
                            if (excusedObj.optBoolean(k, false)) continue;
                            activeCount++;
                            int s = Math.max(0, snapsObj.optInt(k, 0));
                            if (s < targetPlays[0]) {
                                unmet.add(p);
                                totalDeficit += (targetPlays[0] - s);
                            }
                        }
                        Collections.sort(
                                unmet,
                                new Comparator<GameState.RosterPlayer>() {
                                    @Override
                                    public int compare(
                                            GameState.RosterPlayer a, GameState.RosterPlayer b) {
                                        return snapsObj.optInt(playerKey(a), 0)
                                                - snapsObj.optInt(playerKey(b), 0);
                                    }
                                });

                        int metCount = activeCount - unmet.size();
                        LinearLayout banner = new LinearLayout(activity);
                        banner.setOrientation(LinearLayout.VERTICAL);
                        banner.setPadding(
                                dp(activity, 12), dp(activity, 10), dp(activity, 12), dp(activity, 10));
                        banner.setBackground(
                                roundedBg(
                                        0xFF10231B,
                                        unmet.isEmpty() ? EMERALD : GOLD,
                                        dp(activity, 1),
                                        dp(activity, 14)));
                        banner.addView(
                                makeLabel(
                                        activity,
                                        metCount
                                                + "/"
                                                + activeCount
                                                + " CLEARED ("
                                                + targetPlays[0]
                                                + "-PLAY MINIMUM)",
                                        13.5f,
                                        unmet.isEmpty() ? EMERALD : GOLD,
                                        true));
                        banner.addView(
                                makeLabel(
                                        activity,
                                        "Remaining Deficit: "
                                                + totalDeficit
                                                + " player-snaps across "
                                                + unmet.size()
                                                + " active athletes",
                                        11.5f,
                                        0xFFCBD5E1,
                                        false));
                        body.addView(banner);
                        body.addView(spaceV(activity, 8));

                        // Controls Row
                        LinearLayout ctrlRow = new LinearLayout(activity);
                        ctrlRow.setOrientation(LinearLayout.HORIZONTAL);
                        ctrlRow.addView(
                                makePillBtn(
                                        activity,
                                        "Side: " + sideFilter[0].toUpperCase(Locale.US),
                                        0xFF162231,
                                        Color.WHITE,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                if ("home".equals(sideFilter[0])) sideFilter[0] = "away";
                                                else if ("away".equals(sideFilter[0]))
                                                    sideFilter[0] = "all";
                                                else sideFilter[0] = "home";
                                                rebuild[0].run();
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        ctrlRow.addView(spaceH(activity, 6));
                        ctrlRow.addView(
                                makePillBtn(
                                        activity,
                                        "Min Plays: " + targetPlays[0],
                                        0xFF162231,
                                        GOLD,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                targetPlays[0] =
                                                        targetPlays[0] >= 12 ? 4 : targetPlays[0] + 2;
                                                prefs.edit()
                                                        .putInt(KEY_MPR_TARGET, targetPlays[0])
                                                        .apply();
                                                rebuild[0].run();
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        ctrlRow.addView(spaceH(activity, 6));
                        ctrlRow.addView(
                                makePillBtn(
                                        activity,
                                        "Wave: " + waveSize[0],
                                        0xFF162231,
                                        SKY,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                waveSize[0] = waveSize[0] >= 7 ? 3 : waveSize[0] + 1;
                                                prefs.edit().putInt(KEY_MPR_WAVE, waveSize[0]).apply();
                                                rebuild[0].run();
                                            }
                                        }));
                        body.addView(ctrlRow);
                        body.addView(spaceV(activity, 8));

                        // Recommended Next-Drive Sub Wave Card
                        final List<GameState.RosterPlayer> nextWave =
                                unmet.subList(0, Math.min(waveSize[0], unmet.size()));
                        LinearLayout waveCard = new LinearLayout(activity);
                        waveCard.setOrientation(LinearLayout.VERTICAL);
                        waveCard.setPadding(
                                dp(activity, 12), dp(activity, 10), dp(activity, 12), dp(activity, 10));
                        waveCard.setBackground(
                                roundedBg(0xFF111A27, 0x44FCC934, dp(activity, 1), dp(activity, 12)));
                        waveCard.addView(
                                makeLabel(
                                        activity,
                                        "RECOMMENDED NEXT-DRIVE SUB GROUP",
                                        11.5f,
                                        GOLD,
                                        true));
                        if (players.isEmpty()) {
                            waveCard.addView(
                                    makeLabel(
                                            activity,
                                            "No athletes saved on this side yet. Add your real roster in the Players tab—all snap counts start cleanly at 0.",
                                            12.0f,
                                            0xFF94A3B8,
                                            false));
                        } else if (nextWave.isEmpty()) {
                            waveCard.addView(
                                    makeLabel(
                                            activity,
                                            "✓ Every active athlete has met the "
                                                    + targetPlays[0]
                                                    + "-play minimum!",
                                            12.8f,
                                            EMERALD,
                                            true));
                        } else {
                            StringBuilder sb = new StringBuilder();
                            for (int i = 0; i < nextWave.size(); i++) {
                                GameState.RosterPlayer p = nextWave.get(i);
                                int s = snapsObj.optInt(playerKey(p), 0);
                                if (i > 0) sb.append("  •  ");
                                sb.append("#")
                                        .append(p.jersey == null || p.jersey.isEmpty() ? "-" : p.jersey)
                                        .append(" ")
                                        .append(p.name)
                                        .append(" (")
                                        .append(s)
                                        .append("/")
                                        .append(targetPlays[0])
                                        .append(")");
                            }
                            waveCard.addView(spaceV(activity, 4));
                            waveCard.addView(
                                    makeLabel(activity, sb.toString(), 12.6f, Color.WHITE, true));
                            waveCard.addView(spaceV(activity, 8));
                            waveCard.addView(
                                    makePillBtn(
                                            activity,
                                            "+1 Snap to Recommended " + nextWave.size(),
                                            GOLD,
                                            GOLD_DARK_FG,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    try {
                                                        for (int i = 0; i < nextWave.size(); i++) {
                                                            String k = playerKey(nextWave.get(i));
                                                            snapsObj.put(
                                                                    k, snapsObj.optInt(k, 0) + 1);
                                                        }
                                                        prefs.edit()
                                                                .putString(
                                                                        KEY_MPR_SNAPS,
                                                                        snapsObj.toString())
                                                                .apply();
                                                        rebuild[0].run();
                                                    } catch (Exception ignored) {
                                                    }
                                                }
                                            }));
                        }
                        body.addView(waveCard);
                        body.addView(spaceV(activity, 10));

                        // Roster Rows
                        for (int i = 0; i < players.size(); i++) {
                            final GameState.RosterPlayer p = players.get(i);
                            final String k = playerKey(p);
                            final int snaps = Math.max(0, snapsObj.optInt(k, 0));
                            final boolean excused = excusedObj.optBoolean(k, false);
                            boolean cleared = !excused && snaps >= targetPlays[0];

                            LinearLayout row = new LinearLayout(activity);
                            row.setOrientation(LinearLayout.HORIZONTAL);
                            row.setGravity(Gravity.CENTER_VERTICAL);
                            row.setPadding(
                                    dp(activity, 10),
                                    dp(activity, 8),
                                    dp(activity, 10),
                                    dp(activity, 8));
                            row.setBackground(
                                    roundedBg(
                                            0xFF0E1622,
                                            cleared ? 0x6650E39A : 0x22FFFFFF,
                                            dp(activity, 1),
                                            dp(activity, 11)));

                            LinearLayout info = new LinearLayout(activity);
                            info.setOrientation(LinearLayout.VERTICAL);
                            info.addView(
                                    makeLabel(
                                            activity,
                                            "#"
                                                    + (p.jersey == null || p.jersey.isEmpty()
                                                            ? "-"
                                                            : p.jersey)
                                                    + " "
                                                    + p.name
                                                    + " ("
                                                    + (p.position == null ? "ATH" : p.position)
                                                    + ")",
                                            13.0f,
                                            excused ? 0xFF94A3B8 : Color.WHITE,
                                            true));
                            info.addView(
                                    makeLabel(
                                            activity,
                                            excused
                                                    ? "Excused / DNP"
                                                    : (cleared
                                                            ? ("✓ MPR Met ("
                                                                    + snaps
                                                                    + "/"
                                                                    + targetPlays[0]
                                                                    + ")")
                                                            : ("Needs "
                                                                    + (targetPlays[0] - snaps)
                                                                    + " more ("
                                                                    + snaps
                                                                    + "/"
                                                                    + targetPlays[0]
                                                                    + ")")),
                                            11.0f,
                                            excused ? 0xFF94A3B8 : (cleared ? EMERALD : GOLD),
                                            true));
                            row.addView(
                                    info,
                                    new LinearLayout.LayoutParams(
                                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                            row.addView(
                                    makePillBtn(
                                            activity,
                                            "−",
                                            0xFF1A2535,
                                            Color.WHITE,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    try {
                                                        snapsObj.put(k, Math.max(0, snaps - 1));
                                                        prefs.edit()
                                                                .putString(
                                                                        KEY_MPR_SNAPS,
                                                                        snapsObj.toString())
                                                                .apply();
                                                        rebuild[0].run();
                                                    } catch (Exception ignored) {
                                                    }
                                                }
                                            }));
                            row.addView(spaceH(activity, 5));
                            row.addView(
                                    makePillBtn(
                                            activity,
                                            "+1",
                                            0xFF153827,
                                            EMERALD,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    try {
                                                        snapsObj.put(k, snaps + 1);
                                                        prefs.edit()
                                                                .putString(
                                                                        KEY_MPR_SNAPS,
                                                                        snapsObj.toString())
                                                                .apply();
                                                        rebuild[0].run();
                                                    } catch (Exception ignored) {
                                                    }
                                                }
                                            }));
                            row.addView(spaceH(activity, 5));
                            row.addView(
                                    makePillBtn(
                                            activity,
                                            excused ? "Act" : "DNP",
                                            0xFF1A2230,
                                            0xFF94A3B8,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    try {
                                                        excusedObj.put(k, !excused);
                                                        prefs.edit()
                                                                .putString(
                                                                        KEY_MPR_EXCUSED,
                                                                        excusedObj.toString())
                                                                .apply();
                                                        rebuild[0].run();
                                                    } catch (Exception ignored) {
                                                    }
                                                }
                                            }));
                            body.addView(row);
                            body.addView(spaceV(activity, 6));
                        }

                        LinearLayout foot = new LinearLayout(activity);
                        foot.setOrientation(LinearLayout.HORIZONTAL);
                        foot.addView(
                                makePillBtn(
                                        activity,
                                        "Reset Snaps to 0",
                                        0xFF2B151D,
                                        CRIMSON,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                prefs.edit().putString(KEY_MPR_SNAPS, "{}").apply();
                                                rebuild[0].run();
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        foot.addView(spaceH(activity, 8));
                        foot.addView(
                                makePillBtn(
                                        activity,
                                        "Share MPR Audit .CSV",
                                        SKY,
                                        GOLD_DARK_FG,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                StringBuilder csv = new StringBuilder();
                                                csv.append(
                                                        "Jersey,Athlete,Position,Side,Snaps,Target,Status\n");
                                                for (int i = 0; i < players.size(); i++) {
                                                    GameState.RosterPlayer p = players.get(i);
                                                    String k = playerKey(p);
                                                    int s = snapsObj.optInt(k, 0);
                                                    boolean ex = excusedObj.optBoolean(k, false);
                                                    String st =
                                                            ex
                                                                    ? "EXCUSED_DNP"
                                                                    : (s >= targetPlays[0]
                                                                            ? "CLEARED"
                                                                            : "NEEDS_SNAPS");
                                                    csv.append("\"")
                                                            .append(p.jersey == null ? "" : p.jersey)
                                                            .append("\",\"")
                                                            .append(p.name.replace("\"", "\"\""))
                                                            .append("\",\"")
                                                            .append(
                                                                    p.position == null
                                                                            ? "ATH"
                                                                            : p.position)
                                                            .append("\",")
                                                            .append(p.side == null ? "home" : p.side)
                                                            .append(",")
                                                            .append(s)
                                                            .append(",")
                                                            .append(targetPlays[0])
                                                            .append(",")
                                                            .append(st)
                                                            .append("\n");
                                                }
                                                copyAndShareText(
                                                        activity,
                                                        "MPR Compliance CSV",
                                                        csv.toString(),
                                                        "Share MPR Compliance CSV");
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        body.addView(foot);
                    }
                };
        rebuild[0].run();
        dlg.show();
    }

    // =========================================================================
    // 2. BAYFL TWEENER VARSITY/JV QUARTER & SNAP-CAP MONITOR (Hub 7: Leagues)
    // =========================================================================
    public static void showBayflTweenerMonitorSheet(
            final Activity activity,
            final UiTheme theme,
            final GameState game,
            final SidelineDatabaseHelper dbHelper) {
        final SharedPreferences prefs =
                activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        final List<JSONObject> entries = loadJsonList(prefs, KEY_TWEENERS);
        final String[] divisions = {
            "Midgets (Varsity / JV)", "Mites (Varsity / JV)", "Mighty Mites (Varsity / JV)"
        };
        final int[] divIdx = {0};

        final LinearLayout body = new LinearLayout(activity);
        final Dialog dlg =
                createSheet(
                        activity,
                        "BAYFL Tweener Varsity / JV Monitor",
                        "SUNDAY VARSITY >50% CAP & ARTICLE XV 7-DAY EJECTION GUARD",
                        body);

        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        body.addView(
                                makePillBtn(
                                        activity,
                                        "Division: " + divisions[divIdx[0]] + " ▾",
                                        0xFF1A2535,
                                        GOLD,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                divIdx[0] = (divIdx[0] + 1) % divisions.length;
                                                rebuild[0].run();
                                            }
                                        }));
                        body.addView(spaceV(activity, 8));

                        // Quick Add from Saved Roster chips
                        List<GameState.RosterPlayer> roster = sortedRoster(dbHelper, "all");
                        if (!roster.isEmpty()) {
                            HorizontalScrollView hsv = new HorizontalScrollView(activity);
                            hsv.setHorizontalScrollBarEnabled(false);
                            LinearLayout chipRow = new LinearLayout(activity);
                            chipRow.setOrientation(LinearLayout.HORIZONTAL);
                            for (int i = 0; i < Math.min(roster.size(), 15); i++) {
                                final GameState.RosterPlayer p = roster.get(i);
                                final String tag =
                                        "#"
                                                + (p.jersey == null || p.jersey.isEmpty()
                                                        ? "-"
                                                        : p.jersey)
                                                + " "
                                                + p.name;
                                chipRow.addView(
                                        makePillBtn(
                                                activity,
                                                "+ " + tag,
                                                0xFF142130,
                                                SKY,
                                                new View.OnClickListener() {
                                                    @Override
                                                    public void onClick(View v) {
                                                        try {
                                                            JSONObject o = new JSONObject();
                                                            o.put("label", tag);
                                                            o.put("division", divisions[divIdx[0]]);
                                                            o.put("varQtrs", 0);
                                                            o.put("varSnaps", 0);
                                                            o.put("jvQtrs", 0);
                                                            o.put("jvSnaps", 0);
                                                            o.put("ejected", false);
                                                            entries.add(0, o);
                                                            saveJsonList(prefs, KEY_TWEENERS, entries);
                                                            rebuild[0].run();
                                                        } catch (Exception ignored) {
                                                        }
                                                    }
                                                }));
                                chipRow.addView(spaceH(activity, 6));
                            }
                            hsv.addView(chipRow);
                            body.addView(hsv);
                            body.addView(spaceV(activity, 8));
                        }

                        LinearLayout addRow = new LinearLayout(activity);
                        addRow.setOrientation(LinearLayout.HORIZONTAL);
                        final EditText etName =
                                makeInput(
                                        activity,
                                        "#Jersey & Tweener Athlete Name",
                                        "",
                                        InputType.TYPE_CLASS_TEXT);
                        addRow.addView(
                                etName,
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        addRow.addView(spaceH(activity, 6));
                        addRow.addView(
                                makePillBtn(
                                        activity,
                                        "+ Add",
                                        GOLD,
                                        GOLD_DARK_FG,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                String lbl = etName.getText().toString().trim();
                                                if (lbl.isEmpty()) return;
                                                try {
                                                    JSONObject o = new JSONObject();
                                                    o.put("label", lbl);
                                                    o.put("division", divisions[divIdx[0]]);
                                                    o.put("varQtrs", 0);
                                                    o.put("varSnaps", 0);
                                                    o.put("jvQtrs", 0);
                                                    o.put("jvSnaps", 0);
                                                    o.put("ejected", false);
                                                    entries.add(0, o);
                                                    saveJsonList(prefs, KEY_TWEENERS, entries);
                                                    rebuild[0].run();
                                                } catch (Exception ignored) {
                                                }
                                            }
                                        }));
                        body.addView(addRow);
                        body.addView(spaceV(activity, 10));

                        if (entries.isEmpty()) {
                            body.addView(
                                    makeLabel(
                                            activity,
                                            "No Tweeners logged yet (starts cleanly at 0). Add any dual Varsity/JV athlete above to monitor Sunday Varsity quarters (>50% rule) and Article XV 7-day Saturday-to-Sunday ejection holds.",
                                            12.0f,
                                            0xFF94A3B8,
                                            false));
                        }

                        for (int i = 0; i < entries.size(); i++) {
                            final int idx = i;
                            final JSONObject e = entries.get(i);
                            final int vq = e.optInt("varQtrs", 0);
                            final int vs = e.optInt("varSnaps", 0);
                            final int jq = e.optInt("jvQtrs", 0);
                            final int js = e.optInt("jvSnaps", 0);
                            final boolean ej = e.optBoolean("ejected", false);
                            int border = ej ? CRIMSON : (vq >= 3 ? GOLD : EMERALD);
                            String status =
                                    ej
                                            ? "SUSPENDED 7 FULL DAYS (Art. XV Sat->Sun Hold)"
                                            : (vq >= 3
                                                    ? ">50% VARSITY PLAYER (3+ Varsity Qtrs)"
                                                    : "ELIGIBLE TWEENER (<=50% Varsity Qtrs)");

                            LinearLayout card = new LinearLayout(activity);
                            card.setOrientation(LinearLayout.VERTICAL);
                            card.setPadding(
                                    dp(activity, 11),
                                    dp(activity, 9),
                                    dp(activity, 11),
                                    dp(activity, 9));
                            card.setBackground(
                                    roundedBg(0xFF101925, border, dp(activity, 1), dp(activity, 12)));

                            LinearLayout top = new LinearLayout(activity);
                            top.setOrientation(LinearLayout.HORIZONTAL);
                            top.setGravity(Gravity.CENTER_VERTICAL);
                            LinearLayout titleCol = new LinearLayout(activity);
                            titleCol.setOrientation(LinearLayout.VERTICAL);
                            titleCol.addView(
                                    makeLabel(
                                            activity,
                                            e.optString("label")
                                                    + " • "
                                                    + e.optString("division", divisions[0]),
                                            13.2f,
                                            Color.WHITE,
                                            true));
                            titleCol.addView(makeLabel(activity, status, 11.2f, border, true));
                            top.addView(
                                    titleCol,
                                    new LinearLayout.LayoutParams(
                                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                            top.addView(
                                    makePillBtn(
                                            activity,
                                            "✕",
                                            0xFF2B151D,
                                            CRIMSON,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    entries.remove(idx);
                                                    saveJsonList(prefs, KEY_TWEENERS, entries);
                                                    rebuild[0].run();
                                                }
                                            }));
                            card.addView(top);
                            card.addView(spaceV(activity, 7));

                            LinearLayout stepRow1 = new LinearLayout(activity);
                            stepRow1.setOrientation(LinearLayout.HORIZONTAL);
                            stepRow1.addView(
                                    makePillBtn(
                                            activity,
                                            "Sun Var Qtrs: " + vq + "/4 (+)",
                                            0xFF153827,
                                            EMERALD,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    try {
                                                        e.put("varQtrs", (vq + 1) % 5);
                                                        saveJsonList(prefs, KEY_TWEENERS, entries);
                                                        rebuild[0].run();
                                                    } catch (Exception ignored) {
                                                    }
                                                }
                                            }),
                                    new LinearLayout.LayoutParams(
                                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                            stepRow1.addView(spaceH(activity, 6));
                            stepRow1.addView(
                                    makePillBtn(
                                            activity,
                                            "Var Snaps: " + vs + " (+1)",
                                            0xFF162231,
                                            Color.WHITE,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    try {
                                                        e.put("varSnaps", vs + 1);
                                                        saveJsonList(prefs, KEY_TWEENERS, entries);
                                                        rebuild[0].run();
                                                    } catch (Exception ignored) {
                                                    }
                                                }
                                            }),
                                    new LinearLayout.LayoutParams(
                                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                            card.addView(stepRow1);
                            card.addView(spaceV(activity, 6));

                            LinearLayout stepRow2 = new LinearLayout(activity);
                            stepRow2.setOrientation(LinearLayout.HORIZONTAL);
                            stepRow2.addView(
                                    makePillBtn(
                                            activity,
                                            "Sat JV Qtrs: " + jq + "/4 (+)",
                                            0xFF16293F,
                                            SKY,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    try {
                                                        e.put("jvQtrs", (jq + 1) % 5);
                                                        saveJsonList(prefs, KEY_TWEENERS, entries);
                                                        rebuild[0].run();
                                                    } catch (Exception ignored) {
                                                    }
                                                }
                                            }),
                                    new LinearLayout.LayoutParams(
                                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                            stepRow2.addView(spaceH(activity, 6));
                            stepRow2.addView(
                                    makePillBtn(
                                            activity,
                                            "JV Snaps: " + js + " (+1)",
                                            0xFF162231,
                                            Color.WHITE,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    try {
                                                        e.put("jvSnaps", js + 1);
                                                        saveJsonList(prefs, KEY_TWEENERS, entries);
                                                        rebuild[0].run();
                                                    } catch (Exception ignored) {
                                                    }
                                                }
                                            }),
                                    new LinearLayout.LayoutParams(
                                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                            card.addView(stepRow2);
                            card.addView(spaceV(activity, 6));

                            card.addView(
                                    makePillBtn(
                                            activity,
                                            ej
                                                    ? "⚠ Art. XV Sat JV Ejection Hold: ACTIVE (Tap to Clear)"
                                                    : "Toggle Art. XV Sat JV 7-Day Ejection Hold",
                                            ej ? 0xFF3B151E : 0xFF18222F,
                                            ej ? CRIMSON : 0xFFCBD5E1,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    try {
                                                        e.put("ejected", !ej);
                                                        saveJsonList(prefs, KEY_TWEENERS, entries);
                                                        rebuild[0].run();
                                                    } catch (Exception ignored) {
                                                    }
                                                }
                                            }));

                            body.addView(card);
                            body.addView(spaceV(activity, 8));
                        }

                        if (!entries.isEmpty()) {
                            body.addView(
                                    makePillBtn(
                                            activity,
                                            "Share Weekend Tweener Report",
                                            SKY,
                                            GOLD_DARK_FG,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    StringBuilder sb = new StringBuilder();
                                                    sb.append("BAYFL TWEENER WEEKEND AUDIT\n");
                                                    for (int i = 0; i < entries.size(); i++) {
                                                        JSONObject e = entries.get(i);
                                                        sb.append("- ")
                                                                .append(e.optString("label"))
                                                                .append(": Sun Var ")
                                                                .append(e.optInt("varQtrs"))
                                                                .append("/4 Qtrs (")
                                                                .append(e.optInt("varSnaps"))
                                                                .append(" snaps) | Sat JV ")
                                                                .append(e.optInt("jvQtrs"))
                                                                .append("/4 Qtrs (")
                                                                .append(e.optInt("jvSnaps"))
                                                                .append(" snaps)")
                                                                .append(
                                                                        e.optBoolean("ejected")
                                                                                ? " [7-DAY EJECTION HOLD]"
                                                                                : "")
                                                                .append("\n");
                                                    }
                                                    copyAndShareText(
                                                            activity,
                                                            "BAYFL Tweener Report",
                                                            sb.toString(),
                                                            "Share BAYFL Tweener Report");
                                                }
                                            }));
                        }
                    }
                };
        rebuild[0].run();
        dlg.show();
    }

    // =========================================================================
    // 3. DOB & GRADE-CUTOFF DIVISION ELIGIBILITY VERIFIER (Hub 7: Leagues)
    // =========================================================================
    public static void showDobEligibilityVerifierSheet(
            final Activity activity, final UiTheme theme) {
        final SharedPreferences prefs =
                activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        final List<JSONObject> records = loadJsonList(prefs, KEY_ELIGIBILITY);
        final String[][] orgDefs = {
            {"bayfl", "BAYFL (July 1st Cutoff • No 8th Grade / Dual Jr. High)"},
            {"pop_ayf", "Pop Warner / AYF (July 31st • 6U–14U)"},
            {"nfl_flag", "NFL FLAG / USA Football (Aug 1st • 6U–17U)"},
            {"nfhs_hs", "NFHS High School (19-Yr Age Ceiling • Grades 9–12)"}
        };
        final int[] orgIdx = {0};
        final int[] seasonYear = {2026};
        final int[] grade = {6};
        final boolean[] certVerified = {true};
        final boolean[] dualJrHigh = {false};

        final LinearLayout body = new LinearLayout(activity);
        final Dialog dlg =
                createSheet(
                        activity,
                        "DOB & Grade Eligibility Verifier",
                        "PROTEST-PROOF AGE CUTOFF & GRADE CHECK BY ORGANIZATION",
                        body);

        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        body.addView(
                                makePillBtn(
                                        activity,
                                        "Org: " + orgDefs[orgIdx[0]][1] + " ▾",
                                        0xFF162436,
                                        SKY,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                orgIdx[0] = (orgIdx[0] + 1) % orgDefs.length;
                                                rebuild[0].run();
                                            }
                                        }));
                        body.addView(spaceV(activity, 6));

                        LinearLayout optRow = new LinearLayout(activity);
                        optRow.setOrientation(LinearLayout.HORIZONTAL);
                        optRow.addView(
                                makePillBtn(
                                        activity,
                                        "Season: " + seasonYear[0],
                                        0xFF162231,
                                        GOLD,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                seasonYear[0] = seasonYear[0] == 2026 ? 2027 : 2026;
                                                rebuild[0].run();
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        optRow.addView(spaceH(activity, 6));
                        optRow.addView(
                                makePillBtn(
                                        activity,
                                        "Grade: " + grade[0],
                                        0xFF162231,
                                        Color.WHITE,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                grade[0] = grade[0] >= 12 ? 1 : grade[0] + 1;
                                                rebuild[0].run();
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        body.addView(optRow);
                        body.addView(spaceV(activity, 6));

                        LinearLayout flagsRow = new LinearLayout(activity);
                        flagsRow.setOrientation(LinearLayout.HORIZONTAL);
                        flagsRow.addView(
                                makePillBtn(
                                        activity,
                                        certVerified[0]
                                                ? "✓ Birth Cert Verified"
                                                : "Birth Cert Pending",
                                        certVerified[0] ? 0xFF153827 : 0xFF282210,
                                        certVerified[0] ? EMERALD : GOLD,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                certVerified[0] = !certVerified[0];
                                                rebuild[0].run();
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        flagsRow.addView(spaceH(activity, 6));
                        flagsRow.addView(
                                makePillBtn(
                                        activity,
                                        dualJrHigh[0] ? "⚠ Dual Jr. High: YES" : "Dual Jr. High: NO",
                                        dualJrHigh[0] ? 0xFF3B151E : 0xFF162231,
                                        dualJrHigh[0] ? CRIMSON : 0xFFCBD5E1,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                dualJrHigh[0] = !dualJrHigh[0];
                                                rebuild[0].run();
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        body.addView(flagsRow);
                        body.addView(spaceV(activity, 7));

                        final EditText etName =
                                makeInput(
                                        activity,
                                        "#Jersey & Athlete Name",
                                        "",
                                        InputType.TYPE_CLASS_TEXT);
                        body.addView(etName);
                        body.addView(spaceV(activity, 6));
                        final EditText etDob =
                                makeInput(
                                        activity,
                                        "Date of Birth (YYYY-MM-DD)",
                                        "",
                                        InputType.TYPE_CLASS_DATETIME);
                        body.addView(etDob);
                        body.addView(spaceV(activity, 7));

                        body.addView(
                                makePillBtn(
                                        activity,
                                        "Verify Cutoff Age & Log Athlete",
                                        GOLD,
                                        GOLD_DARK_FG,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                String name = etName.getText().toString().trim();
                                                String dob = etDob.getText().toString().trim();
                                                String[] parts = dob.split("-");
                                                if (name.isEmpty() || parts.length != 3) {
                                                    Toast.makeText(
                                                                    activity,
                                                                    "Enter athlete name and DOB as YYYY-MM-DD",
                                                                    Toast.LENGTH_SHORT)
                                                            .show();
                                                    return;
                                                }
                                                try {
                                                    int by = Integer.parseInt(parts[0]);
                                                    int bm = Integer.parseInt(parts[1]);
                                                    int bd = Integer.parseInt(parts[2]);
                                                    String org = orgDefs[orgIdx[0]][0];
                                                    int age;
                                                    if ("bayfl".equals(org)) {
                                                        age =
                                                                (bm < 7)
                                                                        ? (seasonYear[0] - by)
                                                                        : (seasonYear[0] - by - 1);
                                                    } else {
                                                        int cm =
                                                                "pop_ayf".equals(org)
                                                                        ? 7
                                                                        : ("nfl_flag".equals(org)
                                                                                ? 8
                                                                                : 9);
                                                        int cd = "pop_ayf".equals(org) ? 31 : 1;
                                                        age = seasonYear[0] - by;
                                                        if (bm > cm || (bm == cm && bd > cd)) {
                                                            age -= 1;
                                                        }
                                                    }
                                                    boolean ok = true;
                                                    String div;
                                                    if ("bayfl".equals(org)) {
                                                        if (grade[0] >= 8) {
                                                            ok = false;
                                                            div =
                                                                    "INELIGIBLE (BAYFL Art. VII: 8th Grade)";
                                                        } else if (dualJrHigh[0]) {
                                                            ok = false;
                                                            div =
                                                                    "INELIGIBLE (Dual Jr. High Forfeit Rule)";
                                                        } else if (age < 7) {
                                                            div = "BAYFL Flag (<7 prior to July 1)";
                                                        } else if (age < 9) {
                                                            div =
                                                                    "BAYFL Mighty Mites (<9 prior to July 1)";
                                                        } else if (age < 11) {
                                                            div = "BAYFL Mites (<11 prior to July 1)";
                                                        } else if (age < 13) {
                                                            div =
                                                                    "BAYFL Midgets (<13 & Grade <= 7)";
                                                        } else {
                                                            ok = false;
                                                            div =
                                                                    "INELIGIBLE (Turned 13 prior to July 1)";
                                                        }
                                                    } else if ("pop_ayf".equals(org)) {
                                                        if (age <= 6) div = "6U Tiny-Mite / Flag";
                                                        else if (age <= 8) div = "8U Division";
                                                        else if (age <= 10) div = "10U Division";
                                                        else if (age <= 12) div = "12U Division";
                                                        else if (age <= 14 && grade[0] <= 8)
                                                            div = "14U Division";
                                                        else {
                                                            ok = false;
                                                            div = "Exceeds 14U Youth Ceiling";
                                                        }
                                                    } else if ("nfl_flag".equals(org)) {
                                                        if (age <= 6) div = "NFL FLAG 6U";
                                                        else if (age <= 8) div = "NFL FLAG 8U";
                                                        else if (age <= 10) div = "NFL FLAG 10U";
                                                        else if (age <= 12) div = "NFL FLAG 12U";
                                                        else if (age <= 14) div = "NFL FLAG 14U";
                                                        else if (age <= 17) div = "NFL FLAG HS 17U";
                                                        else {
                                                            ok = false;
                                                            div = "Adult Division Only (18+)";
                                                        }
                                                    } else {
                                                        if (age >= 19) {
                                                            ok = false;
                                                            div = "INELIGIBLE (NFHS 19-Yr Cap)";
                                                        } else {
                                                            div =
                                                                    "NFHS Eligible (Grade "
                                                                            + grade[0]
                                                                            + ")";
                                                        }
                                                    }

                                                    JSONObject rec = new JSONObject();
                                                    rec.put("name", name);
                                                    rec.put("dob", dob);
                                                    rec.put("grade", grade[0]);
                                                    rec.put("season", seasonYear[0]);
                                                    rec.put("age", age);
                                                    rec.put("eligible", ok);
                                                    rec.put("division", div);
                                                    rec.put("cert", certVerified[0]);
                                                    records.add(0, rec);
                                                    saveJsonList(prefs, KEY_ELIGIBILITY, records);
                                                    rebuild[0].run();
                                                } catch (Exception ex) {
                                                    Toast.makeText(
                                                                    activity,
                                                                    "Use YYYY-MM-DD format (e.g. 2015-08-14)",
                                                                    Toast.LENGTH_SHORT)
                                                            .show();
                                                }
                                            }
                                        }));
                        body.addView(spaceV(activity, 10));

                        for (int i = 0; i < records.size(); i++) {
                            final int idx = i;
                            JSONObject r = records.get(i);
                            boolean ok = r.optBoolean("eligible", true);
                            LinearLayout row = new LinearLayout(activity);
                            row.setOrientation(LinearLayout.HORIZONTAL);
                            row.setGravity(Gravity.CENTER_VERTICAL);
                            row.setPadding(
                                    dp(activity, 10),
                                    dp(activity, 8),
                                    dp(activity, 10),
                                    dp(activity, 8));
                            row.setBackground(
                                    roundedBg(
                                            0xFF0F1824,
                                            ok ? 0x6650E39A : CRIMSON,
                                            dp(activity, 1),
                                            dp(activity, 11)));

                            LinearLayout left = new LinearLayout(activity);
                            left.setOrientation(LinearLayout.VERTICAL);
                            left.addView(
                                    makeLabel(
                                            activity,
                                            r.optString("name")
                                                    + " • DOB "
                                                    + r.optString("dob")
                                                    + " (Gr "
                                                    + r.optInt("grade")
                                                    + ")",
                                            12.8f,
                                            Color.WHITE,
                                            true));
                            left.addView(
                                    makeLabel(
                                            activity,
                                            (ok ? "✓ " : "✕ ")
                                                    + r.optString("division")
                                                    + " • Cutoff Age "
                                                    + r.optInt("age")
                                                    + (r.optBoolean("cert", true)
                                                            ? ""
                                                            : " • ⚠ Cert Pending"),
                                            11.2f,
                                            ok ? EMERALD : CRIMSON,
                                            true));
                            row.addView(
                                    left,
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
                                                    records.remove(idx);
                                                    saveJsonList(prefs, KEY_ELIGIBILITY, records);
                                                    rebuild[0].run();
                                                }
                                            }));
                            body.addView(row);
                            body.addView(spaceV(activity, 6));
                        }
                    }
                };
        rebuild[0].run();
        dlg.show();
    }

    // =========================================================================
    // 4. STRIPER / BALL-CARRIER & BAYFL FLAG 2-TD CAP GUARD (Hub 3: Coaching)
    // =========================================================================
    public static void showStriperBallCarrierGuardSheet(
            final Activity activity,
            final UiTheme theme,
            final GameState game,
            final SidelineDatabaseHelper dbHelper) {
        final SharedPreferences prefs =
                activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        final String[] sideFilter = {"home"};

        final LinearLayout body = new LinearLayout(activity);
        final Dialog dlg =
                createSheet(
                        activity,
                        "Striper & 2-TD Lineup Guard",
                        "RESTRICTED BALL-CARRIER & BAYFL FLAG 2-TD HALF CAP",
                        body);

        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        final JSONObject stripers = loadJsonObj(prefs, KEY_STRIPERS);
                        final JSONObject tdH1 = loadJsonObj(prefs, KEY_FLAG_TDS_H1);
                        final JSONObject tdH2 = loadJsonObj(prefs, KEY_FLAG_TDS_H2);
                        final List<GameState.RosterPlayer> players =
                                sortedRoster(dbHelper, sideFilter[0]);

                        LinearLayout topRow = new LinearLayout(activity);
                        topRow.setOrientation(LinearLayout.HORIZONTAL);
                        topRow.addView(
                                makePillBtn(
                                        activity,
                                        "Roster: " + sideFilter[0].toUpperCase(Locale.US) + " ▾",
                                        0xFF162231,
                                        Color.WHITE,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                sideFilter[0] =
                                                        "home".equals(sideFilter[0])
                                                                ? "away"
                                                                : ("away".equals(sideFilter[0])
                                                                        ? "all"
                                                                        : "home");
                                                rebuild[0].run();
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        topRow.addView(spaceH(activity, 6));
                        topRow.addView(
                                makePillBtn(
                                        activity,
                                        "Reset Half TDs",
                                        0xFF2B151D,
                                        CRIMSON,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                prefs.edit()
                                                        .putString(KEY_FLAG_TDS_H1, "{}")
                                                        .putString(KEY_FLAG_TDS_H2, "{}")
                                                        .apply();
                                                rebuild[0].run();
                                            }
                                        }));
                        body.addView(topRow);
                        body.addView(spaceV(activity, 8));

                        if (players.isEmpty()) {
                            body.addView(
                                    makeLabel(
                                            activity,
                                            "No athletes saved on this side yet. Add players in the Players tab—all striper designations & half TD counters start cleanly at 0.",
                                            12.0f,
                                            0xFF94A3B8,
                                            false));
                        }

                        for (int i = 0; i < players.size(); i++) {
                            final GameState.RosterPlayer p = players.get(i);
                            final String k = playerKey(p);
                            final boolean isStr = stripers.optBoolean(k, false);
                            final int h1 = tdH1.optInt(k, 0);
                            final int h2 = tdH2.optInt(k, 0);
                            boolean capped = h1 >= 2 || h2 >= 2;
                            int border = isStr ? GOLD : (capped ? CRIMSON : 0x22FFFFFF);

                            LinearLayout card = new LinearLayout(activity);
                            card.setOrientation(LinearLayout.VERTICAL);
                            card.setPadding(
                                    dp(activity, 10),
                                    dp(activity, 8),
                                    dp(activity, 10),
                                    dp(activity, 8));
                            card.setBackground(
                                    roundedBg(0xFF0E1723, border, dp(activity, 1), dp(activity, 11)));

                            card.addView(
                                    makeLabel(
                                            activity,
                                            "#"
                                                    + (p.jersey == null || p.jersey.isEmpty()
                                                            ? "-"
                                                            : p.jersey)
                                                    + " "
                                                    + p.name
                                                    + " ("
                                                    + (p.position == null ? "ATH" : p.position)
                                                    + ")",
                                            13.0f,
                                            Color.WHITE,
                                            true));
                            card.addView(
                                    makeLabel(
                                            activity,
                                            (isStr
                                                            ? "⚠ HELMET STRIPER (Interior Line Only — Illegal Ball-Carrier)"
                                                            : "✓ Eligible Skill / Ball-Carrier")
                                                    + "  •  1H TDs: "
                                                    + h1
                                                    + "/2  •  2H TDs: "
                                                    + h2
                                                    + "/2",
                                            11.0f,
                                            isStr ? GOLD : (capped ? CRIMSON : EMERALD),
                                            true));
                            card.addView(spaceV(activity, 6));

                            LinearLayout btns = new LinearLayout(activity);
                            btns.setOrientation(LinearLayout.HORIZONTAL);
                            btns.addView(
                                    makePillBtn(
                                            activity,
                                            isStr ? "Striper: ON" : "Set Striper",
                                            isStr ? GOLD : 0xFF162231,
                                            isStr ? GOLD_DARK_FG : Color.WHITE,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    try {
                                                        stripers.put(k, !isStr);
                                                        prefs.edit()
                                                                .putString(
                                                                        KEY_STRIPERS,
                                                                        stripers.toString())
                                                                .apply();
                                                        rebuild[0].run();
                                                    } catch (Exception ignored) {
                                                    }
                                                }
                                            }),
                                    new LinearLayout.LayoutParams(
                                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.1f));
                            btns.addView(spaceH(activity, 6));
                            btns.addView(
                                    makePillBtn(
                                            activity,
                                            "1H TD (" + h1 + ")",
                                            h1 >= 2 ? 0xFF3B151E : 0xFF162536,
                                            h1 >= 2 ? CRIMSON : SKY,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    try {
                                                        tdH1.put(k, (h1 + 1) % 4);
                                                        prefs.edit()
                                                                .putString(
                                                                        KEY_FLAG_TDS_H1,
                                                                        tdH1.toString())
                                                                .apply();
                                                        rebuild[0].run();
                                                    } catch (Exception ignored) {
                                                    }
                                                }
                                            }),
                                    new LinearLayout.LayoutParams(
                                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.95f));
                            btns.addView(spaceH(activity, 6));
                            btns.addView(
                                    makePillBtn(
                                            activity,
                                            "2H TD (" + h2 + ")",
                                            h2 >= 2 ? 0xFF3B151E : 0xFF153226,
                                            h2 >= 2 ? CRIMSON : EMERALD,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    try {
                                                        tdH2.put(k, (h2 + 1) % 4);
                                                        prefs.edit()
                                                                .putString(
                                                                        KEY_FLAG_TDS_H2,
                                                                        tdH2.toString())
                                                                .apply();
                                                        rebuild[0].run();
                                                    } catch (Exception ignored) {
                                                    }
                                                }
                                            }),
                                    new LinearLayout.LayoutParams(
                                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.95f));
                            card.addView(btns);
                            body.addView(card);
                            body.addView(spaceV(activity, 6));
                        }
                    }
                };
        rebuild[0].run();
        dlg.show();
    }

    // =========================================================================
    // 5. OFFICIAL PROTEST & RULE-CITATION BOOKMARK CARD (Hub 1: Officiating)
    // =========================================================================
    public static void showOfficialProtestBookmarkSheet(
            final Activity activity, final UiTheme theme, final GameState game) {
        final SharedPreferences prefs =
                activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        final List<JSONObject> bookmarks = loadJsonList(prefs, KEY_PROTESTS);
        final int[] selectedRuleIdx = {0};

        final LinearLayout body = new LinearLayout(activity);
        final Dialog dlg =
                createSheet(
                        activity,
                        "Official Protest & Rule Citation",
                        "TIMESTAMPED GAME SNAPSHOT & 24-HR BYLAW REFERENCE",
                        body);

        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        FootballRulesEngine.LevelSpec lvl =
                                FootballRulesEngine.getLevelById(
                                        game != null ? game.levelId : "bayfl_midgets_varsity");
                        final String snapshot =
                                game == null
                                        ? "Q1 8:00"
                                        : ("Q"
                                                + game.period
                                                + " "
                                                + formatMmSs(game.clockSeconds)
                                                + " • "
                                                + game.awayName
                                                + " "
                                                + game.awayScore
                                                + " - "
                                                + game.homeName
                                                + " "
                                                + game.homeScore
                                                + " • "
                                                + game.down
                                                + " & "
                                                + game.yardsToGo
                                                + " @ "
                                                + game.ballOn
                                                + "-yd");

                        LinearLayout snapCard = new LinearLayout(activity);
                        snapCard.setOrientation(LinearLayout.VERTICAL);
                        snapCard.setPadding(
                                dp(activity, 11), dp(activity, 9), dp(activity, 11), dp(activity, 9));
                        snapCard.setBackground(
                                roundedBg(0xFF132030, 0x4450E39A, dp(activity, 1), dp(activity, 12)));
                        snapCard.addView(
                                makeLabel(
                                        activity,
                                        "LIVE SCOREKEEPER SNAPSHOT (" + lvl.shortName + ")",
                                        10.8f,
                                        EMERALD,
                                        true));
                        snapCard.addView(makeLabel(activity, snapshot, 12.5f, Color.WHITE, true));
                        body.addView(snapCard);
                        body.addView(spaceV(activity, 8));

                        String[] curRule =
                                PROTEST_CITATIONS[selectedRuleIdx[0] % PROTEST_CITATIONS.length];
                        LinearLayout ruleBox = new LinearLayout(activity);
                        ruleBox.setOrientation(LinearLayout.VERTICAL);
                        ruleBox.setPadding(
                                dp(activity, 11), dp(activity, 9), dp(activity, 11), dp(activity, 9));
                        ruleBox.setBackground(
                                roundedBg(0xFF181410, 0x55FCC934, dp(activity, 1), dp(activity, 12)));
                        ruleBox.addView(makeLabel(activity, curRule[1], 12.6f, GOLD, true));
                        ruleBox.addView(spaceV(activity, 3));
                        ruleBox.addView(makeLabel(activity, curRule[2], 11.4f, 0xFFE2E8F0, false));
                        ruleBox.addView(spaceV(activity, 6));
                        ruleBox.addView(
                                makePillBtn(
                                        activity,
                                        "Next Built-In Rule Citation ("
                                                + (selectedRuleIdx[0] + 1)
                                                + "/"
                                                + PROTEST_CITATIONS.length
                                                + ") ›",
                                        0xFF252015,
                                        GOLD,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                selectedRuleIdx[0] =
                                                        (selectedRuleIdx[0] + 1)
                                                                % PROTEST_CITATIONS.length;
                                                rebuild[0].run();
                                            }
                                        }));
                        body.addView(ruleBox);
                        body.addView(spaceV(activity, 8));

                        final EditText etNote =
                                makeInput(
                                        activity,
                                        "Factual ruling note & White-Hat official name",
                                        "",
                                        InputType.TYPE_CLASS_TEXT);
                        body.addView(etNote);
                        body.addView(spaceV(activity, 7));

                        body.addView(
                                makePillBtn(
                                        activity,
                                        "Bookmark Timestamped Protest Snapshot",
                                        GOLD,
                                        GOLD_DARK_FG,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                try {
                                                    String[] r =
                                                            PROTEST_CITATIONS[
                                                                    selectedRuleIdx[0]
                                                                            % PROTEST_CITATIONS
                                                                                    .length];
                                                    JSONObject b = new JSONObject();
                                                    b.put("time", nowTimestamp());
                                                    b.put("snapshot", snapshot);
                                                    b.put("citation", r[1]);
                                                    String note = etNote.getText().toString().trim();
                                                    b.put(
                                                            "note",
                                                            note.isEmpty()
                                                                    ? r[2]
                                                                    : note);
                                                    bookmarks.add(0, b);
                                                    saveJsonList(prefs, KEY_PROTESTS, bookmarks);
                                                    rebuild[0].run();
                                                } catch (Exception ignored) {
                                                }
                                            }
                                        }));
                        body.addView(spaceV(activity, 10));

                        for (int i = 0; i < bookmarks.size(); i++) {
                            final int idx = i;
                            final JSONObject b = bookmarks.get(i);
                            LinearLayout row = new LinearLayout(activity);
                            row.setOrientation(LinearLayout.VERTICAL);
                            row.setPadding(
                                    dp(activity, 10),
                                    dp(activity, 8),
                                    dp(activity, 10),
                                    dp(activity, 8));
                            row.setBackground(
                                    roundedBg(0xFF0E1622, 0x33FCC934, dp(activity, 1), dp(activity, 11)));
                            row.addView(
                                    makeLabel(
                                            activity,
                                            b.optString("time") + " • " + b.optString("snapshot"),
                                            10.8f,
                                            EMERALD,
                                            true));
                            row.addView(
                                    makeLabel(
                                            activity, b.optString("citation"), 12.4f, GOLD, true));
                            row.addView(
                                    makeLabel(
                                            activity,
                                            b.optString("note"),
                                            11.5f,
                                            Color.WHITE,
                                            false));
                            row.addView(spaceV(activity, 6));

                            LinearLayout actRow = new LinearLayout(activity);
                            actRow.setOrientation(LinearLayout.HORIZONTAL);
                            actRow.addView(
                                    makePillBtn(
                                            activity,
                                            "Share 24-Hr Filing",
                                            0xFF172738,
                                            SKY,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    String txt =
                                                            "OFFICIAL SIDELINE PROTEST BOOKMARK\n"
                                                                    + "Logged: "
                                                                    + b.optString("time")
                                                                    + "\nGame State: "
                                                                    + b.optString("snapshot")
                                                                    + "\nCited Rule: "
                                                                    + b.optString("citation")
                                                                    + "\nDetails: "
                                                                    + b.optString("note");
                                                    copyAndShareText(
                                                            activity,
                                                            "Official Protest Filing",
                                                            txt,
                                                            "Share Official Protest Summary");
                                                }
                                            }),
                                    new LinearLayout.LayoutParams(
                                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                            actRow.addView(spaceH(activity, 6));
                            actRow.addView(
                                    makePillBtn(
                                            activity,
                                            "✕",
                                            0xFF2B151D,
                                            CRIMSON,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    bookmarks.remove(idx);
                                                    saveJsonList(prefs, KEY_PROTESTS, bookmarks);
                                                    rebuild[0].run();
                                                }
                                            }));
                            row.addView(actRow);
                            body.addView(row);
                            body.addView(spaceV(activity, 6));
                        }
                    }
                };
        rebuild[0].run();
        dlg.show();
    }

    // =========================================================================
    // 6. CERTIFIED PRE-GAME ROSTER EXCHANGE SHEET (.PNG & SHARE) (Hub 5)
    // =========================================================================
    public static void showCertifiedRosterExchangeSheet(
            final Activity activity,
            final UiTheme theme,
            final GameState game,
            final SidelineDatabaseHelper dbHelper) {
        final SharedPreferences prefs =
                activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        final String[] sideFilter = {"home"};

        final LinearLayout body = new LinearLayout(activity);
        final Dialog dlg =
                createSheet(
                        activity,
                        "Certified Pre-Game Roster Sheet",
                        "NUMERIC JERSEY EXCHANGE, STRIPER TAGS & 1080×1350 PNG",
                        body);

        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        final JSONObject stripers = loadJsonObj(prefs, KEY_STRIPERS);
                        final List<GameState.RosterPlayer> players =
                                sortedRoster(dbHelper, sideFilter[0]);
                        final String teamName =
                                "away".equals(sideFilter[0])
                                        ? (game != null ? game.awayName : "Away")
                                        : (game != null ? game.homeName : "Home");
                        final String oppName =
                                "away".equals(sideFilter[0])
                                        ? (game != null ? game.homeName : "Home")
                                        : (game != null ? game.awayName : "Away");
                        final FootballRulesEngine.LevelSpec lvl =
                                FootballRulesEngine.getLevelById(
                                        game != null ? game.levelId : "bayfl_midgets_varsity");

                        body.addView(
                                makePillBtn(
                                        activity,
                                        "Team Side: "
                                                + sideFilter[0].toUpperCase(Locale.US)
                                                + " ("
                                                + teamName
                                                + ") ▾",
                                        0xFF162231,
                                        GOLD,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                sideFilter[0] =
                                                        "home".equals(sideFilter[0])
                                                                ? "away"
                                                                : "home";
                                                rebuild[0].run();
                                            }
                                        }));
                        body.addView(spaceV(activity, 7));

                        final EditText etCoach =
                                makeInput(
                                        activity,
                                        "Head Coach Name",
                                        prefs.getString(KEY_COACH_NAME, ""),
                                        InputType.TYPE_CLASS_TEXT);
                        body.addView(etCoach);
                        body.addView(spaceV(activity, 6));
                        final EditText etField =
                                makeInput(
                                        activity,
                                        "Field / Stadium Location",
                                        prefs.getString(KEY_FIELD_NAME, ""),
                                        InputType.TYPE_CLASS_TEXT);
                        body.addView(etField);
                        body.addView(spaceV(activity, 8));

                        LinearLayout listBox = new LinearLayout(activity);
                        listBox.setOrientation(LinearLayout.VERTICAL);
                        listBox.setPadding(
                                dp(activity, 11), dp(activity, 9), dp(activity, 11), dp(activity, 9));
                        listBox.setBackground(
                                roundedBg(0xFF0E1622, 0x28FFFFFF, dp(activity, 1), dp(activity, 12)));
                        listBox.addView(
                                makeLabel(
                                        activity,
                                        teamName.toUpperCase(Locale.US)
                                                + " CERTIFIED ROSTER ("
                                                + players.size()
                                                + " ATHLETES)",
                                        11.8f,
                                        GOLD,
                                        true));
                        listBox.addView(spaceV(activity, 4));
                        if (players.isEmpty()) {
                            listBox.addView(
                                    makeLabel(
                                            activity,
                                            "No saved players for "
                                                    + teamName
                                                    + " yet. Add players in the Players tab.",
                                            11.8f,
                                            0xFF94A3B8,
                                            false));
                        } else {
                            for (int i = 0; i < Math.min(players.size(), 25); i++) {
                                GameState.RosterPlayer p = players.get(i);
                                boolean isStr = stripers.optBoolean(playerKey(p), false);
                                listBox.addView(
                                        makeLabel(
                                                activity,
                                                "#"
                                                        + (p.jersey == null || p.jersey.isEmpty()
                                                                ? "-"
                                                                : p.jersey)
                                                        + "  "
                                                        + p.name
                                                        + "  ("
                                                        + (p.position == null ? "ATH" : p.position)
                                                        + ")"
                                                        + (isStr ? "  •  [STRIPER - LINE]" : ""),
                                                12.0f,
                                                isStr ? GOLD : Color.WHITE,
                                                isStr));
                            }
                        }
                        body.addView(listBox);
                        body.addView(spaceV(activity, 10));

                        LinearLayout exportRow = new LinearLayout(activity);
                        exportRow.setOrientation(LinearLayout.HORIZONTAL);
                        exportRow.addView(
                                makePillBtn(
                                        activity,
                                        "Share Text Sheet",
                                        0xFF172636,
                                        Color.WHITE,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                String coach = etCoach.getText().toString().trim();
                                                String field = etField.getText().toString().trim();
                                                prefs.edit()
                                                        .putString(KEY_COACH_NAME, coach)
                                                        .putString(KEY_FIELD_NAME, field)
                                                        .apply();
                                                StringBuilder sb = new StringBuilder();
                                                sb.append("CERTIFIED PRE-GAME ROSTER EXCHANGE\n")
                                                        .append(teamName)
                                                        .append(" vs ")
                                                        .append(oppName)
                                                        .append(" • ")
                                                        .append(lvl.shortName)
                                                        .append("\n");
                                                if (!coach.isEmpty())
                                                    sb.append("Head Coach: ").append(coach).append("\n");
                                                if (!field.isEmpty())
                                                    sb.append("Location: ").append(field).append("\n");
                                                for (int i = 0; i < players.size(); i++) {
                                                    GameState.RosterPlayer p = players.get(i);
                                                    boolean isStr =
                                                            stripers.optBoolean(playerKey(p), false);
                                                    sb.append("#")
                                                            .append(
                                                                    p.jersey == null
                                                                            ? "-"
                                                                            : p.jersey)
                                                            .append(" ")
                                                            .append(p.name)
                                                            .append(" (")
                                                            .append(
                                                                    p.position == null
                                                                            ? "ATH"
                                                                            : p.position)
                                                            .append(")")
                                                            .append(
                                                                    isStr
                                                                            ? " [STRIPER - LINE ONLY]"
                                                                            : "")
                                                            .append("\n");
                                                }
                                                copyAndShareText(
                                                        activity,
                                                        "Certified Roster Exchange",
                                                        sb.toString(),
                                                        "Share Certified Roster Sheet");
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        exportRow.addView(spaceH(activity, 8));
                        exportRow.addView(
                                makePillBtn(
                                        activity,
                                        "Export 1080×1350 .PNG",
                                        GOLD,
                                        GOLD_DARK_FG,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                String coach = etCoach.getText().toString().trim();
                                                String field = etField.getText().toString().trim();
                                                prefs.edit()
                                                        .putString(KEY_COACH_NAME, coach)
                                                        .putString(KEY_FIELD_NAME, field)
                                                        .apply();
                                                Bitmap bmp =
                                                        renderCertifiedRosterBitmap(
                                                                players,
                                                                stripers,
                                                                teamName,
                                                                oppName,
                                                                lvl.shortName,
                                                                coach,
                                                                field);
                                                saveAndShareBitmapPng(
                                                        activity,
                                                        bmp,
                                                        "Sideline_Certified_Roster",
                                                        "Share Certified Pre-Game Roster PNG");
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.15f));
                        body.addView(exportRow);
                    }
                };
        rebuild[0].run();
        dlg.show();
    }

    private static Bitmap renderCertifiedRosterBitmap(
            List<GameState.RosterPlayer> players,
            JSONObject stripers,
            String teamName,
            String oppName,
            String divisionName,
            String headCoach,
            String fieldName) {
        Bitmap bmp = Bitmap.createBitmap(1080, 1350, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);

        Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
        bg.setShader(
                new LinearGradient(
                        0, 0, 1080, 1350, 0xFF07111D, 0xFF0E1B2C, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, 1080, 1350, bg);

        Paint bar = new Paint(Paint.ANTI_ALIAS_FLAG);
        bar.setColor(GOLD);
        c.drawRect(0, 0, 1080, 14, bar);

        Paint pKicker = new Paint(Paint.ANTI_ALIAS_FLAG);
        pKicker.setColor(GOLD);
        pKicker.setTextSize(24f);
        pKicker.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        c.drawText("OFFICIAL PRE-GAME CERTIFIED ROSTER EXCHANGE", 56f, 68f, pKicker);

        Paint pTitle = new Paint(Paint.ANTI_ALIAS_FLAG);
        pTitle.setColor(Color.WHITE);
        pTitle.setTextSize(44f);
        pTitle.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        c.drawText(
                (teamName + " vs " + oppName).toUpperCase(Locale.US), 56f, 122f, pTitle);

        Paint pSub = new Paint(Paint.ANTI_ALIAS_FLAG);
        pSub.setColor(0xFF94A3B8);
        pSub.setTextSize(21f);
        pSub.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        c.drawText(
                divisionName
                        + "  •  "
                        + todayIso()
                        + (fieldName.isEmpty() ? "" : ("  •  " + fieldName))
                        + "  •  Active: "
                        + players.size(),
                56f,
                160f,
                pSub);

        Paint hdrBg = new Paint(Paint.ANTI_ALIAS_FLAG);
        hdrBg.setColor(0x28FCC934);
        c.drawRect(48f, 188f, 1032f, 236f, hdrBg);

        Paint pCol = new Paint(Paint.ANTI_ALIAS_FLAG);
        pCol.setColor(GOLD);
        pCol.setTextSize(20f);
        pCol.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        c.drawText("JERSEY", 68f, 220f, pCol);
        c.drawText("ATHLETE NAME", 190f, 220f, pCol);
        c.drawText("POS", 615f, 220f, pCol);
        c.drawText("PATCH / STRIPER", 730f, 220f, pCol);
        c.drawText("CHECK", 945f, 220f, pCol);

        Paint rowAlt = new Paint(Paint.ANTI_ALIAS_FLAG);
        rowAlt.setColor(0x0DFFFFFF);
        Paint checkStroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        checkStroke.setStyle(Paint.Style.STROKE);
        checkStroke.setStrokeWidth(2.5f);
        checkStroke.setColor(EMERALD);

        int maxRows = Math.min(players.size(), 24);
        for (int i = 0; i < maxRows; i++) {
            GameState.RosterPlayer p = players.get(i);
            float y = 248f + i * 38f;
            if (i % 2 == 0) {
                c.drawRect(48f, y - 6f, 1032f, y + 30f, rowAlt);
            }
            boolean isStr = stripers.optBoolean(playerKey(p), false);

            pCol.setColor(GOLD);
            c.drawText(
                    "#" + (p.jersey == null || p.jersey.isEmpty() ? "-" : p.jersey),
                    68f,
                    y + 19f,
                    pCol);

            pCol.setColor(Color.WHITE);
            String nm = p.name.length() > 26 ? p.name.substring(0, 26) : p.name;
            c.drawText(nm, 190f, y + 19f, pCol);

            pCol.setColor(0xFFCBD5E1);
            c.drawText(p.position == null ? "ATH" : p.position, 615f, y + 19f, pCol);

            pCol.setColor(isStr ? GOLD : EMERALD);
            c.drawText(isStr ? "STRIPER (LINE)" : "ELIGIBLE", 730f, y + 19f, pCol);

            c.drawRect(958f, y - 1f, 982f, y + 23f, checkStroke);
        }

        Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        linePaint.setColor(0x44FFFFFF);
        linePaint.setStrokeWidth(2f);
        c.drawLine(56f, 1215f, 500f, 1215f, linePaint);
        c.drawLine(560f, 1215f, 1020f, 1215f, linePaint);

        pSub.setColor(0xFFCBD5E1);
        c.drawText(
                "Head Coach: " + (headCoach.isEmpty() ? "____________________" : headCoach),
                56f,
                1250f,
                pSub);
        c.drawText("Official / Opponent Check-In: __________________", 560f, 1250f, pSub);

        pSub.setColor(0xFF64748B);
        pSub.setTextSize(18f);
        c.drawText(
                "Certified via Sideline Family • Pre-Game Weigh-In, MPR & Birth-Cert Exchange",
                56f,
                1310f,
                pSub);
        return bmp;
    }
}
