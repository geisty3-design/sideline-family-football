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
import android.graphics.Path;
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
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Sideline Family — QB & Offensive Coordinator Intelligence Suite (Hub 3: Coach & Playbook):
 * 1. Scripted Opening-12 Plays Sequencer (starts at 0/12 executed + .CSV export)
 * 2. 6-Box Situational Call-Sheet Matrix (live down/distance auto-highlight + 1080x1350 .PNG export)
 * 3. Youth/HS RPO & Read-Option Conflict-Defender Trainer (starts at 0/0 reps)
 * 4. Interactive Canvas Pass-Protection Slide Board (Half-Slide, Full-Slide, Big-on-Big, Sprint-Out)
 * 5. Pre-Snap Motion & Shift Timing Choreographer (Jet, Orbit, Trade, Forward Waggle + Division Rule Check)
 * 6. Division-Smart Dynamic 2-Point Conversion Chart (BAYFL/Youth +2 Kick / +2 5-Yd vs NFHS/NCAA/NFL)
 * 7. Down-and-Distance Efficiency Grade (A-D) & Self-Scout Logger (40%/60%/100% Success Rate + .CSV)
 * Strictly zero synthetic pre-populated numbers and zero automatic Google Calendar writes.
 */
public final class Wave24OcIntelligenceSuite {

    private static final String PREFS_NAME = "sideline_v86_wave24_oc_intel_v1";
    private static final String KEY_OPENING_12 = "opening_12_script_json";
    private static final String KEY_SIX_BOX = "six_box_matrix_json";
    private static final String KEY_RPO_OK = "rpo_reps_correct";
    private static final String KEY_RPO_TOTAL = "rpo_reps_total";
    private static final String KEY_SELF_SCOUT = "self_scout_snaps_json";

    private static final int GOLD = 0xFFFCC934;
    private static final int GOLD_DARK_FG = 0xFF10161E;
    private static final int EMERALD = 0xFF50E39A;
    private static final int CRIMSON = 0xFFFF5C6C;
    private static final int SKY = 0xFF38BDF8;
    private static final int DEEP_SURFACE = 0xFF070B10;

    private Wave24OcIntelligenceSuite() {}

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
    // 1. SCRIPTED OPENING-12 PLAYS SEQUENCER
    // =========================================================================
    private static JSONArray loadOpening12Array(SharedPreferences prefs) {
        try {
            String raw = prefs.getString(KEY_OPENING_12, "");
            if (raw != null && !raw.isEmpty()) {
                JSONArray parsed = new JSONArray(raw);
                if (parsed.length() == 12) return parsed;
            }
        } catch (Exception ignored) {
        }
        JSONArray blank = new JSONArray();
        for (int i = 0; i < 12; i++) {
            try {
                JSONObject o = new JSONObject();
                o.put("slot", i + 1);
                o.put("hash", i % 3 == 0 ? "L" : (i % 3 == 1 ? "M" : "R"));
                o.put("personnel", "11");
                o.put("playCall", "");
                o.put("executed", false);
                o.put("yards", "");
                blank.put(o);
            } catch (Exception ignored) {
            }
        }
        return blank;
    }

    public static void showScriptedOpening12Sheet(
            final Activity activity, final UiTheme theme, final GameState game) {
        final SharedPreferences prefs =
                activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        final LinearLayout body = new LinearLayout(activity);
        final Dialog dlg =
                createSheet(
                        activity,
                        "Scripted Opening-12 Sequencer",
                        "1st-quarter opener script • Starts cleanly at 0/12 executed",
                        body);

        final int[] editSlot = {0};
        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        final JSONArray arr = loadOpening12Array(prefs);

                        int executedCount = 0;
                        int scriptedCount = 0;
                        int nextUpIndex = -1;
                        for (int i = 0; i < arr.length(); i++) {
                            JSONObject o = arr.optJSONObject(i);
                            if (o == null) continue;
                            boolean ex = o.optBoolean("executed", false);
                            String call = o.optString("playCall", "").trim();
                            if (!call.isEmpty()) scriptedCount++;
                            if (ex) executedCount++;
                            else if (nextUpIndex == -1 && !call.isEmpty()) nextUpIndex = i;
                        }

                        LinearLayout summaryCard = new LinearLayout(activity);
                        summaryCard.setOrientation(LinearLayout.VERTICAL);
                        summaryCard.setPadding(
                                dp(activity, 14),
                                dp(activity, 12),
                                dp(activity, 14),
                                dp(activity, 12));
                        summaryCard.setBackground(
                                roundedBg(0xFF101926, 0x44FCC934, dp(activity, 1), dp(activity, 14)));
                        summaryCard.addView(
                                makeLabel(
                                        activity,
                                        "EXECUTED: "
                                                + executedCount
                                                + " / 12  •  SCRIPTED: "
                                                + scriptedCount
                                                + " / 12",
                                        14.0f,
                                        executedCount > 0 ? EMERALD : GOLD,
                                        true));
                        if (nextUpIndex >= 0) {
                            JSONObject nxt = arr.optJSONObject(nextUpIndex);
                            summaryCard.addView(spaceV(activity, 4));
                            summaryCard.addView(
                                    makeLabel(
                                            activity,
                                            "NEXT OPENER #"
                                                    + (nextUpIndex + 1)
                                                    + " ("
                                                    + nxt.optString("personnel", "11")
                                                    + " • Hash "
                                                    + nxt.optString("hash", "M")
                                                    + "): "
                                                    + nxt.optString("playCall", ""),
                                            13.0f,
                                            Color.WHITE,
                                            true));
                        } else {
                            summaryCard.addView(spaceV(activity, 4));
                            summaryCard.addView(
                                    makeLabel(
                                            activity,
                                            "Tap any slot #1–#12 below to script your opening plays.",
                                            12.0f,
                                            0xFF94A3B8,
                                            false));
                        }
                        body.addView(summaryCard);
                        body.addView(spaceV(activity, 10));

                        // Editor card for selected slot
                        final JSONObject sel = arr.optJSONObject(editSlot[0]);
                        LinearLayout editor = new LinearLayout(activity);
                        editor.setOrientation(LinearLayout.VERTICAL);
                        editor.setPadding(
                                dp(activity, 12),
                                dp(activity, 11),
                                dp(activity, 12),
                                dp(activity, 11));
                        editor.setBackground(
                                roundedBg(0xFF111B29, 0x3338BDF8, dp(activity, 1), dp(activity, 13)));
                        editor.addView(
                                makeLabel(
                                        activity,
                                        "EDITING OPENER SLOT #" + (editSlot[0] + 1),
                                        12.5f,
                                        SKY,
                                        true));
                        editor.addView(spaceV(activity, 6));

                        final EditText etCall =
                                makeInput(
                                        activity,
                                        "Play call (e.g. Trips Rt Inside Zone Bubble RPO)",
                                        sel != null ? sel.optString("playCall", "") : "",
                                        InputType.TYPE_CLASS_TEXT);
                        editor.addView(etCall);
                        editor.addView(spaceV(activity, 6));

                        LinearLayout metaRow = new LinearLayout(activity);
                        metaRow.setOrientation(LinearLayout.HORIZONTAL);
                        final EditText etPers =
                                makeInput(
                                        activity,
                                        "Pers (11/12/21)",
                                        sel != null ? sel.optString("personnel", "11") : "11",
                                        InputType.TYPE_CLASS_TEXT);
                        final EditText etHash =
                                makeInput(
                                        activity,
                                        "Hash (L/M/R)",
                                        sel != null ? sel.optString("hash", "M") : "M",
                                        InputType.TYPE_CLASS_TEXT);
                        final EditText etYds =
                                makeInput(
                                        activity,
                                        "Yds Result",
                                        sel != null ? sel.optString("yards", "") : "",
                                        InputType.TYPE_CLASS_NUMBER
                                                | InputType.TYPE_NUMBER_FLAG_SIGNED);
                        metaRow.addView(
                                etPers,
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        metaRow.addView(spaceH(activity, 6));
                        metaRow.addView(
                                etHash,
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        metaRow.addView(spaceH(activity, 6));
                        metaRow.addView(
                                etYds,
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        editor.addView(metaRow);
                        editor.addView(spaceV(activity, 8));

                        LinearLayout saveRow = new LinearLayout(activity);
                        saveRow.setOrientation(LinearLayout.HORIZONTAL);
                        saveRow.addView(
                                makePillBtn(
                                        activity,
                                        "Save Slot #" + (editSlot[0] + 1),
                                        GOLD,
                                        GOLD_DARK_FG,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                try {
                                                    JSONObject o = arr.getJSONObject(editSlot[0]);
                                                    o.put(
                                                            "playCall",
                                                            etCall.getText().toString().trim());
                                                    o.put(
                                                            "personnel",
                                                            etPers.getText().toString().trim());
                                                    o.put(
                                                            "hash",
                                                            etHash.getText()
                                                                    .toString()
                                                                    .trim()
                                                                    .toUpperCase(Locale.US));
                                                    o.put(
                                                            "yards",
                                                            etYds.getText().toString().trim());
                                                    prefs.edit()
                                                            .putString(
                                                                    KEY_OPENING_12, arr.toString())
                                                            .apply();
                                                    if (editSlot[0] < 11) editSlot[0]++;
                                                    rebuild[0].run();
                                                } catch (Exception ignored) {
                                                }
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.2f));
                        saveRow.addView(spaceH(activity, 8));
                        saveRow.addView(
                                makePillBtn(
                                        activity,
                                        "Reset Checks (0/12)",
                                        0xFF1A2535,
                                        Color.WHITE,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                for (int i = 0; i < arr.length(); i++) {
                                                    JSONObject o = arr.optJSONObject(i);
                                                    if (o != null) {
                                                        try {
                                                            o.put("executed", false);
                                                            o.put("yards", "");
                                                        } catch (Exception ignored) {
                                                        }
                                                    }
                                                }
                                                prefs.edit()
                                                        .putString(KEY_OPENING_12, arr.toString())
                                                        .apply();
                                                rebuild[0].run();
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        editor.addView(saveRow);
                        body.addView(editor);
                        body.addView(spaceV(activity, 10));

                        // 12 rows
                        for (int i = 0; i < arr.length(); i++) {
                            final int idx = i;
                            final JSONObject rowObj = arr.optJSONObject(i);
                            if (rowObj == null) continue;
                            final boolean ex = rowObj.optBoolean("executed", false);
                            final String call = rowObj.optString("playCall", "").trim();
                            final String yds = rowObj.optString("yards", "").trim();

                            LinearLayout row = new LinearLayout(activity);
                            row.setOrientation(LinearLayout.HORIZONTAL);
                            row.setGravity(Gravity.CENTER_VERTICAL);
                            row.setPadding(
                                    dp(activity, 10),
                                    dp(activity, 9),
                                    dp(activity, 10),
                                    dp(activity, 9));
                            int strokeCol =
                                    idx == editSlot[0]
                                            ? SKY
                                            : (ex ? 0x6650E39A : 0x26FFFFFF);
                            row.setBackground(
                                    roundedBg(
                                            ex ? 0xFF0E231B : 0xFF101824,
                                            strokeCol,
                                            dp(activity, 1),
                                            dp(activity, 11)));

                            TextView tvSlot =
                                    makeLabel(
                                            activity,
                                            String.format(Locale.US, "#%02d", idx + 1),
                                            13.0f,
                                            ex ? EMERALD : GOLD,
                                            true);
                            tvSlot.setPadding(0, 0, dp(activity, 8), 0);
                            row.addView(tvSlot);

                            LinearLayout mid = new LinearLayout(activity);
                            mid.setOrientation(LinearLayout.VERTICAL);
                            mid.addView(
                                    makeLabel(
                                            activity,
                                            call.isEmpty() ? "(Tap to script opener)" : call,
                                            13.0f,
                                            call.isEmpty() ? 0xFF64748B : Color.WHITE,
                                            !call.isEmpty()));
                            mid.addView(
                                    makeLabel(
                                            activity,
                                            "Pers "
                                                    + rowObj.optString("personnel", "11")
                                                    + " • Hash "
                                                    + rowObj.optString("hash", "M")
                                                    + (yds.isEmpty()
                                                            ? ""
                                                            : (" • Result: " + yds + " yds")),
                                            11.0f,
                                            0xFF94A3B8,
                                            false));
                            mid.setOnClickListener(
                                    new View.OnClickListener() {
                                        @Override
                                        public void onClick(View v) {
                                            editSlot[0] = idx;
                                            rebuild[0].run();
                                        }
                                    });
                            row.addView(
                                    mid,
                                    new LinearLayout.LayoutParams(
                                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                            row.addView(
                                    makePillBtn(
                                            activity,
                                            ex ? "✓ Run" : "Mark Run",
                                            ex ? 0xFF164C35 : 0xFF1B2738,
                                            ex ? EMERALD : Color.WHITE,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    try {
                                                        rowObj.put("executed", !ex);
                                                        prefs.edit()
                                                                .putString(
                                                                        KEY_OPENING_12,
                                                                        arr.toString())
                                                                .apply();
                                                        rebuild[0].run();
                                                    } catch (Exception ignored) {
                                                    }
                                                }
                                            }));
                            body.addView(row);
                            body.addView(spaceV(activity, 6));
                        }

                        body.addView(spaceV(activity, 6));
                        body.addView(
                                makePillBtn(
                                        activity,
                                        "Export Opening-12 Script (.CSV)",
                                        0xFF182A3E,
                                        SKY,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                StringBuilder csv =
                                                        new StringBuilder(
                                                                "Slot,Personnel,Hash,Play_Call,Executed,Result_Yards\n");
                                                for (int i = 0; i < arr.length(); i++) {
                                                    JSONObject o = arr.optJSONObject(i);
                                                    if (o == null) continue;
                                                    csv.append(i + 1)
                                                            .append(",")
                                                            .append(o.optString("personnel", "11"))
                                                            .append(",")
                                                            .append(o.optString("hash", "M"))
                                                            .append(",\"")
                                                            .append(
                                                                    o.optString("playCall", "")
                                                                            .replace("\"", "'"))
                                                            .append("\",")
                                                            .append(
                                                                    o.optBoolean("executed", false)
                                                                            ? "YES"
                                                                            : "NO")
                                                            .append(",")
                                                            .append(o.optString("yards", ""))
                                                            .append("\n");
                                                }
                                                copyAndShareText(
                                                        activity,
                                                        "Opening-12 Script CSV",
                                                        csv.toString(),
                                                        "Export Opening-12 Script CSV");
                                            }
                                        }));
                    }
                };
        rebuild[0].run();
        dlg.show();
    }

    // =========================================================================
    // 2. 6-BOX SITUATIONAL CALL-SHEET MATRIX (+ 1080x1350 .PNG)
    // =========================================================================
    private static final String[][] SIX_BOX_META = {
        {"openers", "1. 1ST & 10 / BASE OPENERS", "Standard field & tempo starters"},
        {"third_short", "2. 3RD / 4TH & SHORT (1–3 YDS)", "High-percentage chain movers"},
        {"third_med", "3. 3RD & MEDIUM (4–7 YDS)", "Spacing, RPOs & man-beaters"},
        {"third_long", "4. 3RD & LONG (8+ YDS)", "Screens, flood & sticks"},
        {"red_zone", "5. RED ZONE & GOAL LINE (≤20)", "Compressed field & fade/power"},
        {"two_min", "6. 2-MINUTE HURRY-UP & 2-PT", "Boundary outs & must-have 2-pt"}
    };

    private static String detectActiveBoxKey(GameState game) {
        if (game == null) return "openers";
        int distToGoal =
                "away".equals(game.possession)
                        ? Math.max(1, game.fieldLength - game.ballOn)
                        : Math.max(1, game.ballOn);
        boolean twoMin =
                (game.period == 2 || game.period == game.totalPeriods)
                        && game.clockSeconds > 0
                        && game.clockSeconds <= 120;
        if (twoMin) return "two_min";
        if (distToGoal <= 20) return "red_zone";
        if (game.down >= 3) {
            if (game.yardsToGo <= 3) return "third_short";
            if (game.yardsToGo <= 7) return "third_med";
            return "third_long";
        }
        return "openers";
    }

    private static JSONObject loadSixBoxJson(SharedPreferences prefs) {
        try {
            String raw = prefs.getString(KEY_SIX_BOX, "");
            if (raw != null && !raw.isEmpty()) {
                return new JSONObject(raw);
            }
        } catch (Exception ignored) {
        }
        return new JSONObject();
    }

    public static void showSituational6BoxMatrixSheet(
            final Activity activity, final UiTheme theme, final GameState game) {
        final SharedPreferences prefs =
                activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        final LinearLayout body = new LinearLayout(activity);
        final Dialog dlg =
                createSheet(
                        activity,
                        "6-Box Situational Call-Sheet",
                        "Auto-highlights active game situation • 1080×1350 .PNG sheet",
                        body);

        final String liveKey = detectActiveBoxKey(game);
        final EditText[][] boxInputs = new EditText[SIX_BOX_META.length][3];

        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        final JSONObject store = loadSixBoxJson(prefs);
                        FootballRulesEngine.LevelSpec lvl =
                                FootballRulesEngine.getLevelById(game.levelId);

                        LinearLayout liveBanner = new LinearLayout(activity);
                        liveBanner.setOrientation(LinearLayout.VERTICAL);
                        liveBanner.setPadding(
                                dp(activity, 12),
                                dp(activity, 10),
                                dp(activity, 12),
                                dp(activity, 10));
                        liveBanner.setBackground(
                                roundedBg(0xFF0E231B, 0x6650E39A, dp(activity, 1), dp(activity, 13)));
                        liveBanner.addView(
                                makeLabel(
                                        activity,
                                        "LIVE SCOREBOARD SITUATION: "
                                                + game.down
                                                + " & "
                                                + game.yardsToGo
                                                + " @ "
                                                + game.ballOn
                                                + " ("
                                                + game.getPeriodShortLabel(game.period)
                                                + " "
                                                + GameState.formatClock(game.clockSeconds)
                                                + ")",
                                        12.8f,
                                        EMERALD,
                                        true));
                        body.addView(liveBanner);
                        body.addView(spaceV(activity, 10));

                        for (int b = 0; b < SIX_BOX_META.length; b++) {
                            String key = SIX_BOX_META[b][0];
                            String title = SIX_BOX_META[b][1];
                            String sub = SIX_BOX_META[b][2];
                            boolean isLive = key.equals(liveKey);
                            JSONArray calls = store.optJSONArray(key);

                            LinearLayout box = new LinearLayout(activity);
                            box.setOrientation(LinearLayout.VERTICAL);
                            box.setPadding(
                                    dp(activity, 12),
                                    dp(activity, 10),
                                    dp(activity, 12),
                                    dp(activity, 10));
                            box.setBackground(
                                    roundedBg(
                                            isLive ? 0xFF15251E : 0xFF101824,
                                            isLive ? GOLD : 0x28FFFFFF,
                                            dp(activity, isLive ? 2 : 1),
                                            dp(activity, 13)));

                            box.addView(
                                    makeLabel(
                                            activity,
                                            title + (isLive ? "  ★ ACTIVE NOW" : ""),
                                            13.0f,
                                            isLive ? GOLD : Color.WHITE,
                                            true));
                            box.addView(makeLabel(activity, sub, 11.0f, 0xFF94A3B8, false));
                            box.addView(spaceV(activity, 6));

                            for (int c = 0; c < 3; c++) {
                                String curVal =
                                        (calls != null && c < calls.length())
                                                ? calls.optString(c, "")
                                                : "";
                                EditText et =
                                        makeInput(
                                                activity,
                                                "Call #" + (c + 1),
                                                curVal,
                                                InputType.TYPE_CLASS_TEXT);
                                boxInputs[b][c] = et;
                                box.addView(et);
                                if (c < 2) box.addView(spaceV(activity, 5));
                            }
                            body.addView(box);
                            body.addView(spaceV(activity, 8));
                        }

                        LinearLayout actions = new LinearLayout(activity);
                        actions.setOrientation(LinearLayout.HORIZONTAL);
                        actions.addView(
                                makePillBtn(
                                        activity,
                                        "Save All 6 Boxes",
                                        0xFF1B2B40,
                                        SKY,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                saveSixBoxesFromInputs(prefs, boxInputs);
                                                Toast.makeText(
                                                                activity,
                                                                "Saved 6-Box Call-Sheet!",
                                                                Toast.LENGTH_SHORT)
                                                        .show();
                                                rebuild[0].run();
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        actions.addView(spaceH(activity, 8));
                        actions.addView(
                                makePillBtn(
                                        activity,
                                        "Export 1080×1350 .PNG",
                                        GOLD,
                                        GOLD_DARK_FG,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                JSONObject updated =
                                                        saveSixBoxesFromInputs(prefs, boxInputs);
                                                FootballRulesEngine.LevelSpec l =
                                                        FootballRulesEngine.getLevelById(
                                                                game.levelId);
                                                Bitmap bmp =
                                                        renderSixBoxBitmap(
                                                                updated,
                                                                game.homeName,
                                                                game.awayName,
                                                                l.shortName);
                                                saveAndShareBitmapPng(
                                                        activity,
                                                        bmp,
                                                        "Sideline_6Box_CallSheet",
                                                        "Share 6-Box Laminated Call-Sheet PNG");
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.15f));
                        body.addView(actions);
                    }
                };
        rebuild[0].run();
        dlg.show();
    }

    private static JSONObject saveSixBoxesFromInputs(
            SharedPreferences prefs, EditText[][] boxInputs) {
        JSONObject out = new JSONObject();
        for (int b = 0; b < SIX_BOX_META.length; b++) {
            JSONArray arr = new JSONArray();
            for (int c = 0; c < 3; c++) {
                String val =
                        boxInputs[b][c] != null
                                ? boxInputs[b][c].getText().toString().trim()
                                : "";
                arr.put(val);
            }
            try {
                out.put(SIX_BOX_META[b][0], arr);
            } catch (Exception ignored) {
            }
        }
        prefs.edit().putString(KEY_SIX_BOX, out.toString()).apply();
        return out;
    }

    private static Bitmap renderSixBoxBitmap(
            JSONObject store, String homeName, String awayName, String divisionShortName) {
        Bitmap bmp = Bitmap.createBitmap(1080, 1350, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);

        Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
        bg.setShader(
                new LinearGradient(
                        0, 0, 1080, 1350, 0xFF07111C, 0xFF0D1D31, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, 1080, 1350, bg);

        Paint bar = new Paint(Paint.ANTI_ALIAS_FLAG);
        bar.setColor(GOLD);
        c.drawRect(0, 0, 1080, 14, bar);

        Paint pKick = new Paint(Paint.ANTI_ALIAS_FLAG);
        pKick.setColor(GOLD);
        pKick.setTextSize(23f);
        pKick.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        c.drawText("OFFENSIVE COORDINATOR 6-BOX SITUATIONAL CALL-SHEET", 52f, 66f, pKick);

        Paint pTitle = new Paint(Paint.ANTI_ALIAS_FLAG);
        pTitle.setColor(Color.WHITE);
        pTitle.setTextSize(42f);
        pTitle.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        c.drawText((homeName + " vs " + awayName).toUpperCase(Locale.US), 52f, 118f, pTitle);

        Paint pSub = new Paint(Paint.ANTI_ALIAS_FLAG);
        pSub.setColor(0xFF94A3B8);
        pSub.setTextSize(20f);
        c.drawText(divisionShortName + "  •  " + todayIso(), 52f, 152f, pSub);

        Paint cardFill = new Paint(Paint.ANTI_ALIAS_FLAG);
        cardFill.setColor(0xFF101C2C);
        Paint cardStroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        cardStroke.setStyle(Paint.Style.STROKE);
        cardStroke.setStrokeWidth(2.5f);
        cardStroke.setColor(0x44FCC934);

        for (int i = 0; i < SIX_BOX_META.length; i++) {
            int col = i % 2;
            int row = i / 2;
            float left = col == 0 ? 48f : 554f;
            float top = 186f + row * 365f;
            RectF rect = new RectF(left, top, left + 478f, top + 340f);
            c.drawRoundRect(rect, 22f, 22f, cardFill);
            c.drawRoundRect(rect, 22f, 22f, cardStroke);

            pKick.setColor(GOLD);
            pKick.setTextSize(22f);
            c.drawText(SIX_BOX_META[i][1], left + 22f, top + 42f, pKick);

            pSub.setColor(0xFF94A3B8);
            pSub.setTextSize(17f);
            c.drawText(SIX_BOX_META[i][2], left + 22f, top + 70f, pSub);

            JSONArray arr = store.optJSONArray(SIX_BOX_META[i][0]);
            for (int k = 0; k < 3; k++) {
                String call =
                        (arr != null && k < arr.length()) ? arr.optString(k, "").trim() : "";
                float cy = top + 132f + k * 72f;
                pKick.setColor(EMERALD);
                pKick.setTextSize(21f);
                c.drawText("#" + (k + 1), left + 22f, cy, pKick);

                pSub.setColor(call.isEmpty() ? 0xFF475569 : Color.WHITE);
                pSub.setTextSize(22f);
                String trimmed =
                        call.isEmpty()
                                ? "________________________"
                                : (call.length() > 30 ? call.substring(0, 30) : call);
                c.drawText(trimmed, left + 66f, cy, pSub);
            }
        }

        pSub.setColor(0xFF64748B);
        pSub.setTextSize(18f);
        c.drawText(
                "Sideline Family OC Intelligence • Print & Laminate for Sideline / Press Box",
                52f,
                1314f,
                pSub);
        return bmp;
    }

    // =========================================================================
    // 3. RPO & READ-OPTION CONFLICT-DEFENDER TRAINER (Starts 0/0)
    // =========================================================================
    private static final String[][] RPO_CONCEPTS = {
        {
            "Inside Zone Read (Unblocked EMOL)",
            "Read Backside DE (C-Gap EMOL)",
            "DE crashes down flat down the line toward RB belly",
            "DE sits wide / squeezes QB keep lane on LOS",
            "PULL & KEEP",
            "GIVE TO RB"
        },
        {
            "Zone Bubble RPO (Apex OLB / Nickel)",
            "Read Playside Apex OLB overhanging #2 slot",
            "Apex OLB triggers inside box on RB zone step",
            "Apex OLB widens immediately to leverage #2 bubble",
            "THROW BUBBLE NOW",
            "GIVE TO RB"
        },
        {
            "Glance / Slant RPO (3rd-Level Safety)",
            "Read Playside Box Safety at 7-8 yds",
            "Safety fills alley aggressively on run action",
            "Safety stays flat-footed in slant window",
            "THROW GLANCE SLANT",
            "GIVE TO RB"
        },
        {
            "Power Read / Inverted Veer (Playside DE)",
            "Read Playside Unblocked DE",
            "Playside DE widens upfield with Jet/RB sweep",
            "Playside DE squeezes inside B-gap behind puller",
            "QB FOLLOW GUARD INSIDE",
            "GIVE JET / SWEEP OUTSIDE"
        }
    };

    public static void showRpoReadOptionTrainerSheet(
            final Activity activity, final UiTheme theme, final GameState game) {
        final SharedPreferences prefs =
                activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        final LinearLayout body = new LinearLayout(activity);
        final Dialog dlg =
                createSheet(
                        activity,
                        "RPO & Read-Option Conflict Trainer",
                        "QB conflict-defender decision drill • Starts cleanly at 0/0 reps",
                        body);

        final int[] conceptIdx = {0};
        final int[] reactionIdx = {0}; // 0 = trigger A, 1 = trigger B
        final String[] lastFeedback = {""};

        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        int ok = prefs.getInt(KEY_RPO_OK, 0);
                        int total = prefs.getInt(KEY_RPO_TOTAL, 0);
                        int pct = total > 0 ? Math.round((ok * 100f) / total) : 0;

                        final String[] cur = RPO_CONCEPTS[conceptIdx[0]];
                        final String defLook = reactionIdx[0] == 0 ? cur[2] : cur[3];
                        final String correctCall = reactionIdx[0] == 0 ? cur[4] : cur[5];

                        LinearLayout scoreBox = new LinearLayout(activity);
                        scoreBox.setOrientation(LinearLayout.HORIZONTAL);
                        scoreBox.setGravity(Gravity.CENTER_VERTICAL);
                        scoreBox.setPadding(
                                dp(activity, 12),
                                dp(activity, 10),
                                dp(activity, 12),
                                dp(activity, 10));
                        scoreBox.setBackground(
                                roundedBg(0xFF101926, 0x38FCC934, dp(activity, 1), dp(activity, 13)));
                        scoreBox.addView(
                                makeLabel(
                                        activity,
                                        "SESSION REPS: "
                                                + ok
                                                + " / "
                                                + total
                                                + (total > 0 ? (" (" + pct + "% QB Read)") : ""),
                                        13.5f,
                                        GOLD,
                                        true),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        scoreBox.addView(
                                makePillBtn(
                                        activity,
                                        "Reset 0/0",
                                        0xFF1C2736,
                                        Color.WHITE,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                prefs.edit()
                                                        .putInt(KEY_RPO_OK, 0)
                                                        .putInt(KEY_RPO_TOTAL, 0)
                                                        .apply();
                                                lastFeedback[0] = "";
                                                rebuild[0].run();
                                            }
                                        }));
                        body.addView(scoreBox);
                        body.addView(spaceV(activity, 10));

                        body.addView(
                                makePillBtn(
                                        activity,
                                        "Concept: " + cur[0] + " (Tap to Switch ›)",
                                        0xFF16273B,
                                        SKY,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                conceptIdx[0] =
                                                        (conceptIdx[0] + 1) % RPO_CONCEPTS.length;
                                                reactionIdx[0] = (reactionIdx[0] + 1) % 2;
                                                lastFeedback[0] = "";
                                                rebuild[0].run();
                                            }
                                        }));
                        body.addView(spaceV(activity, 10));

                        LinearLayout readCard = new LinearLayout(activity);
                        readCard.setOrientation(LinearLayout.VERTICAL);
                        readCard.setPadding(
                                dp(activity, 14),
                                dp(activity, 12),
                                dp(activity, 14),
                                dp(activity, 12));
                        readCard.setBackground(
                                roundedBg(0xFF0F1B29, 0x4438BDF8, dp(activity, 1), dp(activity, 14)));
                        readCard.addView(
                                makeLabel(activity, "KEY READ: " + cur[1], 12.5f, SKY, true));
                        readCard.addView(spaceV(activity, 6));
                        readCard.addView(
                                makeLabel(
                                        activity,
                                        "POST-SNAP DEFENDER REACTION:",
                                        11.2f,
                                        0xFF94A3B8,
                                        true));
                        readCard.addView(spaceV(activity, 3));
                        readCard.addView(makeLabel(activity, defLook, 15.0f, Color.WHITE, true));
                        body.addView(readCard);
                        body.addView(spaceV(activity, 10));

                        String[] choices = {cur[4], cur[5]};
                        for (int i = 0; i < choices.length; i++) {
                            final String pick = choices[i];
                            body.addView(
                                    makePillBtn(
                                            activity,
                                            "QB Decision: " + pick,
                                            i == 0 ? GOLD : 0xFF17362A,
                                            i == 0 ? GOLD_DARK_FG : EMERALD,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    boolean right = pick.equals(correctCall);
                                                    int nTotal = prefs.getInt(KEY_RPO_TOTAL, 0) + 1;
                                                    int nOk =
                                                            prefs.getInt(KEY_RPO_OK, 0)
                                                                    + (right ? 1 : 0);
                                                    prefs.edit()
                                                            .putInt(KEY_RPO_TOTAL, nTotal)
                                                            .putInt(KEY_RPO_OK, nOk)
                                                            .apply();
                                                    lastFeedback[0] =
                                                            right
                                                                    ? ("✓ CORRECT READ! "
                                                                            + correctCall
                                                                            + " punishes the conflict defender.")
                                                                    : ("✕ WRONG READ — Correct decision was: "
                                                                            + correctCall);
                                                    reactionIdx[0] = (nTotal % 2);
                                                    rebuild[0].run();
                                                }
                                            }));
                            body.addView(spaceV(activity, 7));
                        }

                        if (!lastFeedback[0].isEmpty()) {
                            boolean okMsg = lastFeedback[0].startsWith("✓");
                            TextView fb =
                                    makeLabel(
                                            activity,
                                            lastFeedback[0],
                                            13.0f,
                                            okMsg ? EMERALD : CRIMSON,
                                            true);
                            fb.setPadding(
                                    dp(activity, 10),
                                    dp(activity, 8),
                                    dp(activity, 10),
                                    dp(activity, 8));
                            fb.setBackground(
                                    roundedBg(
                                            okMsg ? 0xFF0E261C : 0xFF2B1219,
                                            okMsg ? EMERALD : CRIMSON,
                                            dp(activity, 1),
                                            dp(activity, 11)));
                            body.addView(fb);
                        }
                    }
                };
        rebuild[0].run();
        dlg.show();
    }

    // =========================================================================
    // 4. INTERACTIVE CANVAS PASS-PROTECTION SLIDE BOARD
    // =========================================================================
    private static final String[][] PASS_PRO_SCHEMES = {
        {
            "Half-Slide Left (50 Jet)",
            "LT-LG-C Zone Slide Left (A/B/C Gaps)",
            "RG-RT Big-on-Big Man Right (#1 & #2)",
            "RB Dual-Check Right: MIKE (#3) -> WILL (#4); Hot off Left Corner"
        },
        {
            "Half-Slide Right (51 Jet)",
            "C-RG-RT Zone Slide Right (A/B/C Gaps)",
            "LT-LG Big-on-Big Man Left (#1 & #2)",
            "RB Dual-Check Left: MIKE (#3) -> SAM (#4); Hot off Right Nickel"
        },
        {
            "Full-Slide 6-Man Left (200 Jet)",
            "All 5 OL Slide Left Gap-Down",
            "RB Seals Playside C-Gap End Right",
            "QB Accountable for 7th Rusher / Edge Hot Throw"
        },
        {
            "Big-on-Big Play-Action (6-Man Solid)",
            "5 OL Locked Man-for-Man on 4 Down + MIKE",
            "TE/H-Back Chips & Checks SAM",
            "RB Play-Fake -> Scans Inside-Out MIKE to WILL"
        },
        {
            "Sprint-Out Roll Right (88 Dash)",
            "RG-RT Reach & Hinge Edge Contain Right",
            "LT-LG-C Cut/Wash Pursuit Flat",
            "RB Leads Outside Right DE — Log or Hook Edge"
        }
    };

    private static final String[] FRONT_LOOKS = {
        "4-3 Over Front", "3-4 Odd Okie", "Nickel Double-A Mug", "46 Bear Zero Blitz"
    };

    public static void showPassProtectionSlideBoardSheet(
            final Activity activity, final UiTheme theme, final GameState game) {
        final LinearLayout body = new LinearLayout(activity);
        final Dialog dlg =
                createSheet(
                        activity,
                        "Pass-Protection Slide Board",
                        "OL slide zone, Big-on-Big man side, MIKE ID & RB dual-read",
                        body);

        final int[] schemeIdx = {0};
        final int[] frontIdx = {0};

        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        final String[] cur = PASS_PRO_SCHEMES[schemeIdx[0]];

                        LinearLayout topBtns = new LinearLayout(activity);
                        topBtns.setOrientation(LinearLayout.HORIZONTAL);
                        topBtns.addView(
                                makePillBtn(
                                        activity,
                                        cur[0] + " ›",
                                        GOLD,
                                        GOLD_DARK_FG,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                schemeIdx[0] =
                                                        (schemeIdx[0] + 1)
                                                                % PASS_PRO_SCHEMES.length;
                                                rebuild[0].run();
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.15f));
                        topBtns.addView(spaceH(activity, 7));
                        topBtns.addView(
                                makePillBtn(
                                        activity,
                                        FRONT_LOOKS[frontIdx[0]] + " ›",
                                        0xFF17283B,
                                        SKY,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                frontIdx[0] =
                                                        (frontIdx[0] + 1) % FRONT_LOOKS.length;
                                                rebuild[0].run();
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        body.addView(topBtns);
                        body.addView(spaceV(activity, 10));

                        PassProCanvasView diagram =
                                new PassProCanvasView(activity, schemeIdx[0], frontIdx[0]);
                        body.addView(
                                diagram,
                                new LinearLayout.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT, dp(activity, 215)));
                        body.addView(spaceV(activity, 10));

                        LinearLayout rulesBox = new LinearLayout(activity);
                        rulesBox.setOrientation(LinearLayout.VERTICAL);
                        rulesBox.setPadding(
                                dp(activity, 12),
                                dp(activity, 10),
                                dp(activity, 12),
                                dp(activity, 10));
                        rulesBox.setBackground(
                                roundedBg(0xFF101926, 0x33FFFFFF, dp(activity, 1), dp(activity, 13)));
                        rulesBox.addView(
                                makeLabel(activity, "SLIDE ZONE: " + cur[1], 12.6f, SKY, true));
                        rulesBox.addView(spaceV(activity, 4));
                        rulesBox.addView(
                                makeLabel(activity, "MAN / EDGE: " + cur[2], 12.6f, GOLD, true));
                        rulesBox.addView(spaceV(activity, 4));
                        rulesBox.addView(
                                makeLabel(
                                        activity,
                                        "RB CHECK & HOT: " + cur[3],
                                        12.6f,
                                        EMERALD,
                                        true));
                        body.addView(rulesBox);
                    }
                };
        rebuild[0].run();
        dlg.show();
    }

    private static final class PassProCanvasView extends View {
        private final int scheme;
        private final int front;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        PassProCanvasView(Context ctx, int scheme, int front) {
            super(ctx);
            this.scheme = scheme;
            this.front = front;
        }

        @Override
        protected void onDraw(Canvas c) {
            super.onDraw(c);
            int w = getWidth();
            int h = getHeight();
            if (w <= 0 || h <= 0) return;

            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xFF0A1D16);
            c.drawRoundRect(new RectF(0, 0, w, h), 24f, 24f, paint);

            // LOS line
            float losY = h * 0.54f;
            paint.setColor(0x55FCC934);
            paint.setStrokeWidth(3f);
            c.drawLine(24f, losY, w - 24f, losY, paint);

            // Defenders based on front
            float[][] defOffsets = {
                {-0.30f, -0.13f, 0.08f, 0.28f, -0.02f, 0.20f}, // 4-3 Over
                {-0.26f, 0.0f, 0.26f, -0.35f, -0.10f, 0.14f}, // 3-4 Odd
                {-0.30f, 0.30f, -0.07f, 0.07f, -0.22f, 0.22f}, // Double-A Mug
                {-0.34f, -0.17f, 0.0f, 0.17f, 0.34f, 0.0f} // 46 Bear
            };
            String[] defLabels = {"DE", "DT", "NT", "EDGE", "MIKE", "WILL"};
            float cx = w * 0.5f;

            paint.setTextAlign(Paint.Align.CENTER);
            paint.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));

            for (int i = 0; i < 6; i++) {
                float dx = cx + defOffsets[front][i] * w;
                float dy = (i < 4 || front == 2 || front == 3) ? (losY - h * 0.17f) : (losY - h * 0.33f);
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(i == 4 ? CRIMSON : 0xFF1F2D3D);
                c.drawCircle(dx, dy, 21f, paint);
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(2.5f);
                paint.setColor(i == 4 ? GOLD : CRIMSON);
                c.drawCircle(dx, dy, 21f, paint);

                paint.setStyle(Paint.Style.FILL);
                paint.setColor(Color.WHITE);
                paint.setTextSize(16f);
                c.drawText(defLabels[i], dx, dy + 5f, paint);
            }

            // 5 Offensive Linemen
            String[] ol = {"LT", "LG", "C", "RG", "RT"};
            float[] olOff = {-0.26f, -0.13f, 0f, 0.13f, 0.26f};
            float olY = losY + h * 0.11f;
            for (int i = 0; i < 5; i++) {
                float ox = cx + olOff[i] * w;
                boolean isSlide =
                        (scheme == 0 && i <= 2)
                                || (scheme == 1 && i >= 2)
                                || (scheme == 2)
                                || (scheme == 4 && i >= 3);
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(isSlide ? 0xFF12364D : 0xFF2E2410);
                c.drawRoundRect(new RectF(ox - 24f, olY - 18f, ox + 24f, olY + 18f), 10f, 10f, paint);
                paint.setStyle(Paint.Style.STROKE);
                paint.setColor(isSlide ? SKY : GOLD);
                paint.setStrokeWidth(2.5f);
                c.drawRoundRect(new RectF(ox - 24f, olY - 18f, ox + 24f, olY + 18f), 10f, 10f, paint);

                // Slide arrow
                float dir =
                        (scheme == 0 || scheme == 2)
                                ? -22f
                                : ((scheme == 1 || scheme == 4) ? 22f : 0f);
                if (!isSlide) dir = 0f;
                Path arrow = new Path();
                arrow.moveTo(ox, olY - 18f);
                arrow.lineTo(ox + dir, olY - 46f);
                paint.setColor(isSlide ? SKY : GOLD);
                c.drawPath(arrow, paint);

                paint.setStyle(Paint.Style.FILL);
                paint.setColor(Color.WHITE);
                paint.setTextSize(17f);
                c.drawText(ol[i], ox, olY + 6f, paint);
            }

            // QB & RB
            float qbY = losY + h * 0.33f;
            float rbX = (scheme == 0 || scheme == 2 || scheme == 4) ? (cx + w * 0.16f) : (cx - w * 0.16f);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(GOLD);
            c.drawCircle(cx, qbY, 20f, paint);
            paint.setColor(GOLD_DARK_FG);
            c.drawText("QB", cx, qbY + 6f, paint);

            paint.setColor(0xFF133A2A);
            c.drawCircle(rbX, qbY, 20f, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setColor(EMERALD);
            c.drawCircle(rbX, qbY, 20f, paint);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(EMERALD);
            c.drawText("RB", rbX, qbY + 6f, paint);
        }
    }

    // =========================================================================
    // 5. PRE-SNAP MOTION & SHIFT TIMING CHOREOGRAPHER
    // =========================================================================
    private static final String[][] MOTION_PATTERNS = {
        {
            "Jet Sweep Full-Speed Timing",
            "Send slot on 'SET' — hits playside A-gap at full speed on 'GO' (1.4s lead)",
            "STANDARD_LATERAL"
        },
        {
            "Orbit Motion Behind QB",
            "Send #1/#2 behind QB depth (1.8s arc) for swing/screen leverage",
            "STANDARD_LATERAL"
        },
        {
            "TE Trade / Formation Shift (1.0s Set)",
            "All 11 players MUST come to a complete 1-second stop before snap",
            "SHIFT_ONE_SEC"
        },
        {
            "Short Yo-Yo Return Motion",
            "Fake across formation, plant & reverse out to bubble on cadence beat 2",
            "STANDARD_LATERAL"
        },
        {
            "Forward Running Waggle (CFL / Indoor Only)",
            "Slot builds vertical runway toward LOS prior to snap",
            "FORWARD_ONLY_INDOOR"
        }
    };

    public static void showMotionShiftChoreographerSheet(
            final Activity activity, final UiTheme theme, final GameState game) {
        final LinearLayout body = new LinearLayout(activity);
        final Dialog dlg =
                createSheet(
                        activity,
                        "Motion & Shift Timing Choreographer",
                        "Cadence beat simulator + division motion legality check",
                        body);

        final int[] patIdx = {0};
        final String[] beatState = {"READY — Tap Run Cadence Check"};
        final Handler handler = new Handler(Looper.getMainLooper());

        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        FootballRulesEngine.LevelSpec lvl =
                                FootballRulesEngine.getLevelById(game.levelId);
                        final String[] cur = MOTION_PATTERNS[patIdx[0]];
                        boolean isIndoorOrCfl =
                                game.levelId != null
                                        && (game.levelId.contains("cfl")
                                                || game.levelId.contains("indoor")
                                                || game.levelId.contains("arena"));
                        boolean legal =
                                !"FORWARD_ONLY_INDOOR".equals(cur[2]) || isIndoorOrCfl;

                        body.addView(
                                makePillBtn(
                                        activity,
                                        "Motion: " + cur[0] + " ›",
                                        GOLD,
                                        GOLD_DARK_FG,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                patIdx[0] =
                                                        (patIdx[0] + 1) % MOTION_PATTERNS.length;
                                                beatState[0] = "READY — Tap Run Cadence Check";
                                                rebuild[0].run();
                                            }
                                        }));
                        body.addView(spaceV(activity, 10));

                        LinearLayout legCard = new LinearLayout(activity);
                        legCard.setOrientation(LinearLayout.VERTICAL);
                        legCard.setPadding(
                                dp(activity, 13),
                                dp(activity, 11),
                                dp(activity, 13),
                                dp(activity, 11));
                        legCard.setBackground(
                                roundedBg(
                                        legal ? 0xFF0E241C : 0xFF2B1219,
                                        legal ? EMERALD : CRIMSON,
                                        dp(activity, 1),
                                        dp(activity, 13)));
                        legCard.addView(
                                makeLabel(
                                        activity,
                                        (legal ? "✓ LEGAL IN " : "⚠ ILLEGAL FORWARD MOTION IN ")
                                                + lvl.shortName.toUpperCase(Locale.US),
                                        13.2f,
                                        legal ? EMERALD : CRIMSON,
                                        true));
                        legCard.addView(spaceV(activity, 4));
                        legCard.addView(
                                makeLabel(
                                        activity,
                                        legal
                                                ? cur[1]
                                                : "Illegal Motion (5-yd foul): Player in motion must run parallel or backward at the snap in Youth, NFHS, NCAA & NFL.",
                                        12.2f,
                                        Color.WHITE,
                                        false));
                        body.addView(legCard);
                        body.addView(spaceV(activity, 10));

                        TextView tvBeat =
                                makeLabel(activity, beatState[0], 15.5f, SKY, true);
                        tvBeat.setGravity(Gravity.CENTER);
                        tvBeat.setPadding(
                                dp(activity, 14),
                                dp(activity, 14),
                                dp(activity, 14),
                                dp(activity, 14));
                        tvBeat.setBackground(
                                roundedBg(0xFF101926, 0x4438BDF8, dp(activity, 1), dp(activity, 13)));
                        body.addView(tvBeat);
                        body.addView(spaceV(activity, 10));

                        body.addView(
                                makePillBtn(
                                        activity,
                                        "▶ Run Live Cadence Beat Timing",
                                        0xFF17362A,
                                        EMERALD,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                beatState[0] = "1. 'DOWN — SET!' (OL Locked)";
                                                rebuild[0].run();
                                                handler.postDelayed(
                                                        new Runnable() {
                                                            @Override
                                                            public void run() {
                                                                beatState[0] =
                                                                        "SHIFT_ONE_SEC"
                                                                                        .equals(
                                                                                                cur[2])
                                                                                ? "2. SHIFT COMPLETE — HOLD 1.0s..."
                                                                                : "2. SEND MOTION LANDMARK...";
                                                                if (dlg.isShowing())
                                                                    rebuild[0].run();
                                                            }
                                                        },
                                                        700);
                                                handler.postDelayed(
                                                        new Runnable() {
                                                            @Override
                                                            public void run() {
                                                                beatState[0] =
                                                                        "3. ★ SNAP BALL NOW! (Timed Hit)";
                                                                if (dlg.isShowing())
                                                                    rebuild[0].run();
                                                            }
                                                        },
                                                        1900);
                                            }
                                        }));
                    }
                };
        rebuild[0].run();
        dlg.show();
    }

    // =========================================================================
    // 6. DIVISION-SMART DYNAMIC 2-POINT CONVERSION CHART
    // =========================================================================
    public static void showDynamicTwoPointChartSheet(
            final Activity activity, final UiTheme theme, final GameState game) {
        final LinearLayout body = new LinearLayout(activity);
        final Dialog dlg =
                createSheet(
                        activity,
                        "Division-Smart Dynamic 2-Pt Chart",
                        "Live post-TD margin math • BAYFL/Youth +2 Kick vs NFHS/NCAA/NFL",
                        body);

        final boolean[] perspectiveHome = {true};
        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        FootballRulesEngine.LevelSpec lvl =
                                FootballRulesEngine.getLevelById(game.levelId);
                        boolean youthKickTwo =
                                game.levelId != null
                                        && (game.levelId.startsWith("bayfl_")
                                                || game.levelId.contains("pop_warner")
                                                || game.levelId.contains("ayf"));

                        int myScore = perspectiveHome[0] ? game.homeScore : game.awayScore;
                        int oppScore = perspectiveHome[0] ? game.awayScore : game.homeScore;
                        String myTeam = perspectiveHome[0] ? game.homeName : game.awayName;
                        int diff = myScore - oppScore;

                        body.addView(
                                makePillBtn(
                                        activity,
                                        "Perspective: "
                                                + myTeam
                                                + " ("
                                                + myScore
                                                + " - "
                                                + oppScore
                                                + ") • Tap to Flip",
                                        0xFF17273A,
                                        SKY,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                perspectiveHome[0] = !perspectiveHome[0];
                                                rebuild[0].run();
                                            }
                                        }));
                        body.addView(spaceV(activity, 10));

                        String liveCall = computeTwoPtRecommendation(diff, youthKickTwo);
                        LinearLayout hero = new LinearLayout(activity);
                        hero.setOrientation(LinearLayout.VERTICAL);
                        hero.setPadding(
                                dp(activity, 14),
                                dp(activity, 12),
                                dp(activity, 14),
                                dp(activity, 12));
                        hero.setBackground(
                                roundedBg(0xFF12231B, GOLD, dp(activity, 2), dp(activity, 14)));
                        hero.addView(
                                makeLabel(
                                        activity,
                                        "CURRENT MARGIN ("
                                                + (diff >= 0 ? "+" + diff : String.valueOf(diff))
                                                + ") • "
                                                + lvl.shortName.toUpperCase(Locale.US),
                                        12.0f,
                                        GOLD,
                                        true));
                        hero.addView(spaceV(activity, 4));
                        hero.addView(makeLabel(activity, liveCall, 15.5f, EMERALD, true));
                        if (youthKickTwo) {
                            hero.addView(spaceV(activity, 4));
                            hero.addView(
                                    makeLabel(
                                            activity,
                                            "Youth Rule Active: Kicked PAT = +2 pts • 5-Yd Run/Pass = +2 pts • 3-Yd Std Run/Pass = +1 pt.",
                                            11.5f,
                                            0xFFCBD5E1,
                                            false));
                        }
                        body.addView(hero);
                        body.addView(spaceV(activity, 10));

                        int[] tableMargins = {-18, -15, -11, -10, -9, -8, -5, -4, -2, -1, 1, 4, 5, 12};
                        for (int m : tableMargins) {
                            LinearLayout row = new LinearLayout(activity);
                            row.setOrientation(LinearLayout.HORIZONTAL);
                            row.setPadding(
                                    dp(activity, 11),
                                    dp(activity, 8),
                                    dp(activity, 11),
                                    dp(activity, 8));
                            boolean match = (m == diff);
                            row.setBackground(
                                    roundedBg(
                                            match ? 0xFF1B2B1E : 0xFF101824,
                                            match ? GOLD : 0x22FFFFFF,
                                            dp(activity, 1),
                                            dp(activity, 10)));
                            row.addView(
                                    makeLabel(
                                            activity,
                                            "Margin " + (m > 0 ? "+" + m : m),
                                            12.5f,
                                            match ? GOLD : Color.WHITE,
                                            true),
                                    new LinearLayout.LayoutParams(
                                            dp(activity, 96), ViewGroup.LayoutParams.WRAP_CONTENT));
                            String rec = computeTwoPtRecommendation(m, youthKickTwo);
                            row.addView(
                                    makeLabel(
                                            activity,
                                            rec,
                                            12.2f,
                                            rec.startsWith("GO FOR 2") ? EMERALD : SKY,
                                            true),
                                    new LinearLayout.LayoutParams(
                                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                            body.addView(row);
                            body.addView(spaceV(activity, 5));
                        }
                    }
                };
        rebuild[0].run();
        dlg.show();
    }

    public static String computeTwoPtRecommendation(int marginAfterTd, boolean youthKickIsTwo) {
        if (youthKickIsTwo) {
            if (marginAfterTd == -1 || marginAfterTd == 2 || marginAfterTd == 5) {
                return "TAKE +1 STD 3-YD TRY (Protects exact tie/3/6)";
            }
            return "GO FOR +2 (Kick PAT +2 or 5-Yd Try +2)";
        }
        if (marginAfterTd == -18
                || marginAfterTd == -15
                || marginAfterTd == -10
                || marginAfterTd == -9
                || marginAfterTd == -8
                || marginAfterTd == -5
                || marginAfterTd == -2
                || marginAfterTd == 1
                || marginAfterTd == 5
                || marginAfterTd == 12) {
            return "GO FOR 2 (+2 Conversion)";
        }
        return "KICK +1 PAT (Take Assured Point)";
    }

    // =========================================================================
    // 7. DOWN-AND-DISTANCE EFFICIENCY GRADE (A-D) & SELF-SCOUT LOGGER
    // =========================================================================
    private static JSONArray loadSelfScoutSnaps(SharedPreferences prefs) {
        try {
            String raw = prefs.getString(KEY_SELF_SCOUT, "");
            if (raw != null && !raw.isEmpty()) {
                return new JSONArray(raw);
            }
        } catch (Exception ignored) {
        }
        return new JSONArray();
    }

    private static boolean isEfficientSnap(int down, int toGo, int gained) {
        int needed = Math.max(1, toGo);
        if (down == 1) return gained >= Math.ceil(needed * 0.40);
        if (down == 2) return gained >= Math.ceil(needed * 0.60);
        return gained >= needed;
    }

    private static String letterGrade(int pct, int count) {
        if (count == 0) return "—";
        if (pct >= 58) return "A";
        if (pct >= 48) return "B";
        if (pct >= 38) return "C";
        return "D";
    }

    public static void showSelfScoutEfficiencyGradeSheet(
            final Activity activity, final UiTheme theme, final GameState game) {
        final SharedPreferences prefs =
                activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        final LinearLayout body = new LinearLayout(activity);
        final Dialog dlg =
                createSheet(
                        activity,
                        "Down & Distance Efficiency Grade",
                        "40% / 60% / 100% success rate • Starts cleanly at 0 snaps",
                        body);

        final String[] playType = {"RUN"};
        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        final JSONArray snaps = loadSelfScoutSnaps(prefs);

                        int total = snaps.length();
                        int succ = 0;
                        int runTot = 0, runSucc = 0;
                        int passTot = 0, passSucc = 0;
                        int firstDownTot = 0, firstDownRun = 0;

                        for (int i = 0; i < total; i++) {
                            JSONObject s = snaps.optJSONObject(i);
                            if (s == null) continue;
                            boolean ok = s.optBoolean("efficient", false);
                            String pt = s.optString("type", "RUN");
                            int dn = s.optInt("down", 1);
                            if (ok) succ++;
                            if ("RUN".equals(pt)) {
                                runTot++;
                                if (ok) runSucc++;
                                if (dn == 1) firstDownRun++;
                            } else {
                                passTot++;
                                if (ok) passSucc++;
                            }
                            if (dn == 1) firstDownTot++;
                        }

                        int allPct = total > 0 ? Math.round((succ * 100f) / total) : 0;
                        int runPct = runTot > 0 ? Math.round((runSucc * 100f) / runTot) : 0;
                        int passPct = passTot > 0 ? Math.round((passSucc * 100f) / passTot) : 0;
                        String grade = letterGrade(allPct, total);

                        LinearLayout gradeCard = new LinearLayout(activity);
                        gradeCard.setOrientation(LinearLayout.VERTICAL);
                        gradeCard.setPadding(
                                dp(activity, 14),
                                dp(activity, 12),
                                dp(activity, 14),
                                dp(activity, 12));
                        gradeCard.setBackground(
                                roundedBg(0xFF101A28, 0x44FCC934, dp(activity, 1), dp(activity, 14)));
                        gradeCard.addView(
                                makeLabel(
                                        activity,
                                        "EFFICIENCY GRADE: "
                                                + grade
                                                + "  •  SUCCESS RATE: "
                                                + (total == 0 ? "0 Snaps Logged" : (allPct + "% (" + succ + "/" + total + ")")),
                                        15.0f,
                                        GOLD,
                                        true));
                        gradeCard.addView(spaceV(activity, 4));
                        gradeCard.addView(
                                makeLabel(
                                        activity,
                                        "RUN: "
                                                + (runTot == 0 ? "0/0" : (runPct + "% (" + runSucc + "/" + runTot + ")"))
                                                + "   •   PASS: "
                                                + (passTot == 0 ? "0/0" : (passPct + "% (" + passSucc + "/" + passTot + ")")),
                                        12.5f,
                                        EMERALD,
                                        true));

                        if (firstDownTot >= 4) {
                            int rShare = Math.round((firstDownRun * 100f) / firstDownTot);
                            if (rShare >= 75 || rShare <= 25) {
                                gradeCard.addView(spaceV(activity, 5));
                                gradeCard.addView(
                                        makeLabel(
                                                activity,
                                                "⚠ SELF-SCOUT TENDENCY ALERT: 1st Down is "
                                                        + (rShare >= 75
                                                                ? (rShare + "% RUN — call Play-Action!")
                                                                : ((100 - rShare)
                                                                        + "% PASS — mix Draw/Zone!")),
                                                12.0f,
                                                CRIMSON,
                                                true));
                            }
                        }
                        body.addView(gradeCard);
                        body.addView(spaceV(activity, 10));

                        // Log new snap from live game down & yardsToGo
                        LinearLayout logCard = new LinearLayout(activity);
                        logCard.setOrientation(LinearLayout.VERTICAL);
                        logCard.setPadding(
                                dp(activity, 12),
                                dp(activity, 10),
                                dp(activity, 12),
                                dp(activity, 10));
                        logCard.setBackground(
                                roundedBg(0xFF101824, 0x3338BDF8, dp(activity, 1), dp(activity, 13)));
                        logCard.addView(
                                makeLabel(
                                        activity,
                                        "LOG SNAP ("
                                                + game.down
                                                + " & "
                                                + game.yardsToGo
                                                + " Live Situation)",
                                        12.5f,
                                        SKY,
                                        true));
                        logCard.addView(spaceV(activity, 6));

                        LinearLayout typeRow = new LinearLayout(activity);
                        typeRow.setOrientation(LinearLayout.HORIZONTAL);
                        typeRow.addView(
                                makePillBtn(
                                        activity,
                                        "RUN " + ("RUN".equals(playType[0]) ? "✓" : ""),
                                        "RUN".equals(playType[0]) ? GOLD : 0xFF1A2535,
                                        "RUN".equals(playType[0]) ? GOLD_DARK_FG : Color.WHITE,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                playType[0] = "RUN";
                                                rebuild[0].run();
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        typeRow.addView(spaceH(activity, 8));
                        typeRow.addView(
                                makePillBtn(
                                        activity,
                                        "PASS " + ("PASS".equals(playType[0]) ? "✓" : ""),
                                        "PASS".equals(playType[0]) ? GOLD : 0xFF1A2535,
                                        "PASS".equals(playType[0]) ? GOLD_DARK_FG : Color.WHITE,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                playType[0] = "PASS";
                                                rebuild[0].run();
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        logCard.addView(typeRow);
                        logCard.addView(spaceV(activity, 6));

                        final EditText etGained =
                                makeInput(
                                        activity,
                                        "Yards Gained (e.g. 5 or -2)",
                                        "",
                                        InputType.TYPE_CLASS_NUMBER
                                                | InputType.TYPE_NUMBER_FLAG_SIGNED);
                        logCard.addView(etGained);
                        logCard.addView(spaceV(activity, 8));

                        logCard.addView(
                                makePillBtn(
                                        activity,
                                        "+ Log Snap Efficiency",
                                        0xFF163B2B,
                                        EMERALD,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                int gained = 0;
                                                try {
                                                    gained =
                                                            Integer.parseInt(
                                                                    etGained.getText()
                                                                            .toString()
                                                                            .trim());
                                                } catch (Exception e) {
                                                    Toast.makeText(
                                                                    activity,
                                                                    "Enter yards gained",
                                                                    Toast.LENGTH_SHORT)
                                                            .show();
                                                    return;
                                                }
                                                boolean eff =
                                                        isEfficientSnap(
                                                                game.down, game.yardsToGo, gained);
                                                try {
                                                    JSONObject s = new JSONObject();
                                                    s.put("down", game.down);
                                                    s.put("toGo", game.yardsToGo);
                                                    s.put("type", playType[0]);
                                                    s.put("gained", gained);
                                                    s.put("efficient", eff);
                                                    snaps.put(s);
                                                    prefs.edit()
                                                            .putString(
                                                                    KEY_SELF_SCOUT,
                                                                    snaps.toString())
                                                            .apply();
                                                    rebuild[0].run();
                                                } catch (Exception ignored) {
                                                }
                                            }
                                        }));
                        body.addView(logCard);
                        body.addView(spaceV(activity, 10));

                        LinearLayout footer = new LinearLayout(activity);
                        footer.setOrientation(LinearLayout.HORIZONTAL);
                        footer.addView(
                                makePillBtn(
                                        activity,
                                        "Export Self-Scout (.CSV)",
                                        0xFF182A3E,
                                        SKY,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                StringBuilder csv =
                                                        new StringBuilder(
                                                                "Snap,Down,Yards_To_Go,Type,Yards_Gained,Success\n");
                                                for (int i = 0; i < snaps.length(); i++) {
                                                    JSONObject o = snaps.optJSONObject(i);
                                                    if (o == null) continue;
                                                    csv.append(i + 1)
                                                            .append(",")
                                                            .append(o.optInt("down", 1))
                                                            .append(",")
                                                            .append(o.optInt("toGo", 10))
                                                            .append(",")
                                                            .append(o.optString("type", "RUN"))
                                                            .append(",")
                                                            .append(o.optInt("gained", 0))
                                                            .append(",")
                                                            .append(
                                                                    o.optBoolean("efficient", false)
                                                                            ? "YES"
                                                                            : "NO")
                                                            .append("\n");
                                                }
                                                copyAndShareText(
                                                        activity,
                                                        "Self-Scout Efficiency CSV",
                                                        csv.toString(),
                                                        "Export Self-Scout CSV");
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
                                                prefs.edit().remove(KEY_SELF_SCOUT).apply();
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
}
