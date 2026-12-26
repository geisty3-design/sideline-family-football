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
import android.graphics.RectF;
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
import java.util.Date;
import java.util.List;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Sideline Family V8.2 (Wave 20 — Priority #3: Weekly Team Operations, Practice Attendance & Parent Comms):
 * 1. Practice Attendance & Excused Roll Call (Saved Roster Sync, Present/Excused/Limited/Unexcused, MPR Alert & CSV)
 * 2. Return-to-Play Medical Clearance Hold Tracker (5-Stage NFHS/Youth RTP Stepper + MD/ATC Clearance Guard)
 * 3. Parent Sideline Carpool & Seat-Count Coordinator (Drivers, Open Belt Seats, Rider Claims & SMS Share)
 * 4. Jersey & Practice-Pinnie Wash/Repair Log (Game-Ready, Needs Wash, Needs Repair, Missing Item Tracker)
 * 5. Weekly Coach's Friday Parent Bulletin Generator (1-Tap SMS Share + 1080x1350 Broadcast PNG Poster)
 * 6. Booster Fundraising & Team Budget Ledger ($0.00 Clean Start, Deposits/Expenses & CSV Treasury Audit)
 * Strictly zero artificial/pre-populated numbers or automatic Google Calendar writes.
 */
public final class Wave20TeamOpsAndParentCommsSuite {

    private static final String PREFS_NAME = "sideline_v82_wave20_suite_v1";
    private static final String KEY_ATTENDANCE = "practice_attendance_sessions_json";
    private static final String KEY_MEDICAL_RTP = "medical_rtp_holds_json";
    private static final String KEY_CARPOOL = "parent_carpool_vehicles_json";
    private static final String KEY_JERSEY_LOG = "jersey_pinnie_wash_repair_json";
    private static final String KEY_FRIDAY_BULLETIN = "friday_parent_bulletin_json";
    private static final String KEY_BOOSTER_BUDGET = "booster_budget_ledger_json";

    private static final int GOLD = 0xFFFCC934;
    private static final int GOLD_DARK_FG = 0xFF10161E;
    private static final int EMERALD = 0xFF50E39A;
    private static final int CRIMSON = 0xFFFF5C6C;
    private static final int SKY = 0xFF38BDF8;
    private static final int DEEP_SURFACE = 0xFF070B10;
    private static final int CARD_SURFACE = 0xFF0F1722;

    private static final String[] RTP_STAGE_LABELS = {
        "Stage 0 • Full Sideline Hold (Rest Only)",
        "Stage 1 • Light Aerobic Walk / Bike",
        "Stage 2 • Sport-Specific Non-Contact Footwork",
        "Stage 3 • Non-Contact Football Drills",
        "Stage 4 • Full-Contact Practice (MD/ATC Sign-Off)",
        "Stage 5 • Cleared for Live Game Competition ✓"
    };

    private static final String[] HOLD_TYPES = {
        "Concussion / Head Protocol",
        "Lower-Body Joint / Sprain",
        "Upper-Body / Shoulder",
        "Heat / Hydration Hold",
        "Physician Note Pending"
    };

    private static final String[] BUDGET_CATEGORIES = {
        "Sponsorship / Banner",
        "Spirit Wear / Merch",
        "Snack Bar / Concessions",
        "Referee & Field Fees",
        "Uniforms & Safety Gear",
        "Banquet, Trophies & Decals",
        "Team Hydration & Meals"
    };

    private Wave20TeamOpsAndParentCommsSuite() {}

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

    private static Dialog createV82Sheet(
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
    // 1. PRACTICE ATTENDANCE & EXCUSED ROLL CALL
    // =========================================================================
    public static void showPracticeAttendanceSheet(
            final Activity activity,
            final UiTheme theme,
            final GameState game,
            final SidelineDatabaseHelper dbHelper) {
        final SharedPreferences prefs =
                activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        final List<GameState.RosterPlayer> roster =
                dbHelper != null
                        ? dbHelper.listFamilyPlayers()
                        : new ArrayList<GameState.RosterPlayer>();

        JSONArray parsed;
        try {
            parsed = new JSONArray(prefs.getString(KEY_ATTENDANCE, "[]"));
        } catch (Exception e) {
            parsed = new JSONArray();
        }
        final List<JSONObject> sessions = new ArrayList<>();
        for (int i = 0; i < parsed.length(); i++) {
            JSONObject obj = parsed.optJSONObject(i);
            if (obj != null) sessions.add(obj);
        }
        final int[] activeIdx = {0};

        final LinearLayout body = new LinearLayout(activity);
        final Dialog dlg =
                createV82Sheet(
                        activity,
                        "PRACTICE ATTENDANCE & ROLL CALL",
                        "V8.2 TEAM OPS  •  REAL ROSTER ROLL-CALL, MPR NOTE & CSV",
                        body);

        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        if (activeIdx[0] >= sessions.size()) activeIdx[0] = 0;
                        final JSONObject cur =
                                sessions.isEmpty() ? null : sessions.get(activeIdx[0]);

                        int present = 0;
                        int excused = 0;
                        int limited = 0;
                        int unexcused = 0;
                        JSONArray entries =
                                cur != null ? cur.optJSONArray("entries") : new JSONArray();
                        if (entries == null) entries = new JSONArray();
                        for (int i = 0; i < entries.length(); i++) {
                            JSONObject row = entries.optJSONObject(i);
                            String st = row != null ? row.optString("status", "present") : "present";
                            if ("excused".equals(st)) excused++;
                            else if ("limited".equals(st)) limited++;
                            else if ("unexcused".equals(st)) unexcused++;
                            else present++;
                        }
                        int tot = entries.length();
                        String pctStr =
                                tot > 0
                                        ? (Math.round(((present + limited) * 100f) / tot) + "%")
                                        : "—";

                        LinearLayout hero = new LinearLayout(activity);
                        hero.setOrientation(LinearLayout.VERTICAL);
                        hero.setPadding(
                                dp(activity, 14),
                                dp(activity, 12),
                                dp(activity, 14),
                                dp(activity, 12));
                        hero.setBackground(
                                roundedBg(CARD_SURFACE, EMERALD, dp(activity, 2), dp(activity, 16)));
                        hero.addView(
                                makeLabel(
                                        activity,
                                        cur != null
                                                ? (cur.optString("date")
                                                        + "  •  "
                                                        + cur.optString("focus")
                                                        + "  •  ACTIVE: "
                                                        + pctStr)
                                                : "0 PRACTICE SESSIONS LOGGED YET",
                                        14.5f,
                                        Color.WHITE,
                                        true));
                        hero.addView(
                                makeLabel(
                                        activity,
                                        cur != null
                                                ? ("Present "
                                                        + present
                                                        + "  •  Excused "
                                                        + excused
                                                        + "  •  Limited "
                                                        + limited
                                                        + "  •  Unexcused "
                                                        + unexcused)
                                                : ("Zero pre-filled stats • "
                                                        + roster.size()
                                                        + " saved Family Roster players ready"),
                                        11.5f,
                                        0xFFB8C7D9,
                                        false));
                        body.addView(hero);
                        body.addView(spaceV(activity, 10));

                        final EditText etFocus =
                                makeInput(
                                        activity,
                                        "Session Focus (e.g. Tuesday Pads / Red-Zone)",
                                        "",
                                        InputType.TYPE_CLASS_TEXT);
                        body.addView(etFocus);
                        body.addView(spaceV(activity, 6));

                        body.addView(
                                makePillBtn(
                                        activity,
                                        "+ Start Today's Practice Roll Call (" + todayIso() + ")",
                                        EMERALD,
                                        GOLD_DARK_FG,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                try {
                                                    JSONObject sess = new JSONObject();
                                                    sess.put("date", todayIso());
                                                    String fc = etFocus.getText().toString().trim();
                                                    sess.put(
                                                            "focus",
                                                            fc.isEmpty() ? "Team Practice" : fc);
                                                    JSONArray arr = new JSONArray();
                                                    for (int r = 0; r < roster.size(); r++) {
                                                        GameState.RosterPlayer p = roster.get(r);
                                                        JSONObject item = new JSONObject();
                                                        item.put(
                                                                "jersey",
                                                                p.jersey == null ? "" : p.jersey);
                                                        item.put(
                                                                "name",
                                                                p.name == null ? "Athlete" : p.name);
                                                        item.put("status", "present");
                                                        arr.put(item);
                                                    }
                                                    sess.put("entries", arr);
                                                    sessions.add(0, sess);
                                                    activeIdx[0] = 0;
                                                    saveSessions(prefs, KEY_ATTENDANCE, sessions);
                                                    rebuild[0].run();
                                                } catch (Exception ignored) {
                                                }
                                            }
                                        }));
                        body.addView(spaceV(activity, 10));

                        if (sessions.size() > 1) {
                            HorizontalScrollView hsv = new HorizontalScrollView(activity);
                            hsv.setHorizontalScrollBarEnabled(false);
                            LinearLayout chipRow = new LinearLayout(activity);
                            chipRow.setOrientation(LinearLayout.HORIZONTAL);
                            for (int s = 0; s < sessions.size(); s++) {
                                final int sIdx = s;
                                JSONObject sObj = sessions.get(s);
                                TextView chip =
                                        makePillBtn(
                                                activity,
                                                sObj.optString("date"),
                                                sIdx == activeIdx[0] ? GOLD : 0xFF162232,
                                                sIdx == activeIdx[0] ? GOLD_DARK_FG : Color.WHITE,
                                                new View.OnClickListener() {
                                                    @Override
                                                    public void onClick(View v) {
                                                        activeIdx[0] = sIdx;
                                                        rebuild[0].run();
                                                    }
                                                });
                                chipRow.addView(chip);
                                chipRow.addView(spaceH(activity, 6));
                            }
                            hsv.addView(chipRow);
                            body.addView(hsv);
                            body.addView(spaceV(activity, 10));
                        }

                        if (cur != null) {
                            LinearLayout addAthRow = new LinearLayout(activity);
                            addAthRow.setOrientation(LinearLayout.HORIZONTAL);
                            final EditText etNum =
                                    makeInput(
                                            activity,
                                            "#",
                                            "",
                                            InputType.TYPE_CLASS_NUMBER);
                            addAthRow.addView(
                                    etNum,
                                    new LinearLayout.LayoutParams(
                                            dp(activity, 64),
                                            ViewGroup.LayoutParams.WRAP_CONTENT));
                            addAthRow.addView(spaceH(activity, 6));
                            final EditText etAth =
                                    makeInput(
                                            activity,
                                            "Add Athlete Name...",
                                            "",
                                            InputType.TYPE_CLASS_TEXT);
                            addAthRow.addView(
                                    etAth,
                                    new LinearLayout.LayoutParams(
                                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                            addAthRow.addView(spaceH(activity, 6));
                            final JSONArray finalEntries = entries;
                            addAthRow.addView(
                                    makePillBtn(
                                            activity,
                                            "+ Add",
                                            GOLD,
                                            GOLD_DARK_FG,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    String nm = etAth.getText().toString().trim();
                                                    if (nm.isEmpty()) return;
                                                    try {
                                                        JSONObject row = new JSONObject();
                                                        row.put(
                                                                "jersey",
                                                                etNum.getText().toString().trim());
                                                        row.put("name", nm);
                                                        row.put("status", "present");
                                                        finalEntries.put(row);
                                                        cur.put("entries", finalEntries);
                                                        saveSessions(
                                                                prefs, KEY_ATTENDANCE, sessions);
                                                        rebuild[0].run();
                                                    } catch (Exception ignored) {
                                                    }
                                                }
                                            }));
                            body.addView(addAthRow);
                            body.addView(spaceV(activity, 10));

                            final String[][] stDefs = {
                                {"present", "Present"},
                                {"excused", "Excused"},
                                {"limited", "Limited"},
                                {"unexcused", "Unexcused"}
                            };
                            final int[] stColors = {EMERALD, GOLD, SKY, CRIMSON};

                            for (int i = 0; i < entries.length(); i++) {
                                final int rowIdx = i;
                                final JSONObject row = entries.optJSONObject(i);
                                if (row == null) continue;
                                final String curSt = row.optString("status", "present");

                                LinearLayout card = new LinearLayout(activity);
                                card.setOrientation(LinearLayout.VERTICAL);
                                card.setPadding(
                                        dp(activity, 11),
                                        dp(activity, 9),
                                        dp(activity, 11),
                                        dp(activity, 9));
                                card.setBackground(
                                        roundedBg(
                                                0xFF101926,
                                                0x28FFFFFF,
                                                dp(activity, 1),
                                                dp(activity, 13)));

                                String j = row.optString("jersey", "");
                                String titleLine =
                                        (!j.isEmpty() ? "#" + j + " " : "")
                                                + row.optString("name", "Athlete")
                                                + ("unexcused".equals(curSt)
                                                        ? "  •  ⚠ MPR REVIEW"
                                                        : "");
                                card.addView(
                                        makeLabel(
                                                activity,
                                                titleLine,
                                                13.5f,
                                                "unexcused".equals(curSt) ? CRIMSON : Color.WHITE,
                                                true));
                                card.addView(spaceV(activity, 6));

                                LinearLayout pills = new LinearLayout(activity);
                                pills.setOrientation(LinearLayout.HORIZONTAL);
                                for (int k = 0; k < stDefs.length; k++) {
                                    final String stKey = stDefs[k][0];
                                    boolean active = stKey.equals(curSt);
                                    TextView p =
                                            makePillBtn(
                                                    activity,
                                                    stDefs[k][1],
                                                    active ? stColors[k] : 0xFF172334,
                                                    active ? GOLD_DARK_FG : 0xFFD0DCEB,
                                                    new View.OnClickListener() {
                                                        @Override
                                                        public void onClick(View v) {
                                                            try {
                                                                row.put("status", stKey);
                                                                saveSessions(
                                                                        prefs,
                                                                        KEY_ATTENDANCE,
                                                                        sessions);
                                                                rebuild[0].run();
                                                            } catch (Exception ignored) {
                                                            }
                                                        }
                                                    });
                                    p.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.8f);
                                    p.setPadding(
                                            dp(activity, 8),
                                            dp(activity, 6),
                                            dp(activity, 8),
                                            dp(activity, 6));
                                    pills.addView(
                                            p,
                                            new LinearLayout.LayoutParams(
                                                    0,
                                                    ViewGroup.LayoutParams.WRAP_CONTENT,
                                                    1f));
                                    if (k < stDefs.length - 1) pills.addView(spaceH(activity, 4));
                                }
                                card.addView(pills);
                                body.addView(card);
                                body.addView(spaceV(activity, 7));
                            }

                            final int fPresent = present;
                            final int fExcused = excused;
                            final int fLimited = limited;
                            final int fUnexcused = unexcused;
                            LinearLayout actRow = new LinearLayout(activity);
                            actRow.setOrientation(LinearLayout.HORIZONTAL);
                            actRow.addView(
                                    makePillBtn(
                                            activity,
                                            "Share Roll-Call & CSV",
                                            SKY,
                                            GOLD_DARK_FG,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    StringBuilder sb = new StringBuilder();
                                                    sb.append("PRACTICE ROLL CALL — ")
                                                            .append(cur.optString("date"))
                                                            .append(" (")
                                                            .append(cur.optString("focus"))
                                                            .append(")\n");
                                                    sb.append("Present: ")
                                                            .append(fPresent)
                                                            .append(" | Excused: ")
                                                            .append(fExcused)
                                                            .append(" | Limited: ")
                                                            .append(fLimited)
                                                            .append(" | Unexcused: ")
                                                            .append(fUnexcused)
                                                            .append("\n\nDate,Focus,Jersey,Athlete,Status\n");
                                                    for (int m = 0;
                                                            m < finalEntries.length();
                                                            m++) {
                                                        JSONObject e =
                                                                finalEntries.optJSONObject(m);
                                                        if (e == null) continue;
                                                        sb.append(cur.optString("date"))
                                                                .append(",")
                                                                .append(cur.optString("focus"))
                                                                .append(",")
                                                                .append(e.optString("jersey"))
                                                                .append(",")
                                                                .append(e.optString("name"))
                                                                .append(",")
                                                                .append(
                                                                        e.optString(
                                                                                        "status",
                                                                                        "present")
                                                                                .toUpperCase(
                                                                                        Locale.US))
                                                                .append("\n");
                                                    }
                                                    copyAndShareText(
                                                            activity,
                                                            "Practice Roll Call",
                                                            sb.toString(),
                                                            "Share Practice Attendance CSV");
                                                }
                                            }),
                                    new LinearLayout.LayoutParams(
                                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                            actRow.addView(spaceH(activity, 8));
                            actRow.addView(
                                    makePillBtn(
                                            activity,
                                            "Delete Session",
                                            0xFF2B151D,
                                            CRIMSON,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    sessions.remove(activeIdx[0]);
                                                    activeIdx[0] = 0;
                                                    saveSessions(prefs, KEY_ATTENDANCE, sessions);
                                                    rebuild[0].run();
                                                }
                                            }));
                            body.addView(actRow);
                        }
                    }
                };
        rebuild[0].run();
        dlg.show();
    }

    // =========================================================================
    // 2. RETURN-TO-PLAY MEDICAL CLEARANCE HOLD TRACKER (5-STAGE NFHS / YOUTH RTP)
    // =========================================================================
    public static void showReturnToPlayMedicalSheet(
            final Activity activity,
            final UiTheme theme,
            final SidelineDatabaseHelper dbHelper) {
        final SharedPreferences prefs =
                activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        JSONArray parsed;
        try {
            parsed = new JSONArray(prefs.getString(KEY_MEDICAL_RTP, "[]"));
        } catch (Exception e) {
            parsed = new JSONArray();
        }
        final List<JSONObject> holds = new ArrayList<>();
        for (int i = 0; i < parsed.length(); i++) {
            JSONObject obj = parsed.optJSONObject(i);
            if (obj != null) holds.add(obj);
        }
        final int[] typeIdx = {0};

        final LinearLayout body = new LinearLayout(activity);
        final Dialog dlg =
                createV82Sheet(
                        activity,
                        "RETURN-TO-PLAY MEDICAL CLEARANCE",
                        "5-STAGE NFHS / YOUTH PROTOCOL  •  LIVE SNAP CLEARANCE GUARD",
                        body);

        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        int activeHolds = 0;
                        int clearedCount = 0;
                        for (int i = 0; i < holds.size(); i++) {
                            if (holds.get(i).optInt("stage", 0) < 5) activeHolds++;
                            else clearedCount++;
                        }

                        LinearLayout hero = new LinearLayout(activity);
                        hero.setOrientation(LinearLayout.VERTICAL);
                        hero.setPadding(
                                dp(activity, 14),
                                dp(activity, 12),
                                dp(activity, 14),
                                dp(activity, 12));
                        hero.setBackground(
                                roundedBg(
                                        CARD_SURFACE,
                                        activeHolds > 0 ? CRIMSON : EMERALD,
                                        dp(activity, 2),
                                        dp(activity, 16)));
                        hero.addView(
                                makeLabel(
                                        activity,
                                        activeHolds > 0
                                                ? ("⚠ "
                                                        + activeHolds
                                                        + " ACTIVE HOLD"
                                                        + (activeHolds == 1 ? "" : "S")
                                                        + " — NO LIVE GAME SNAPS")
                                                : "0 ACTIVE MEDICAL HOLDS  •  ALL ATHLETES CLEARED",
                                        14.5f,
                                        activeHolds > 0 ? CRIMSON : EMERALD,
                                        true));
                        hero.addView(
                                makeLabel(
                                        activity,
                                        "Step-by-step Stages 0-5 Return-to-Play ("
                                                + clearedCount
                                                + " completed clearances)",
                                        11.5f,
                                        0xFFB8C7D9,
                                        false));
                        body.addView(hero);
                        body.addView(spaceV(activity, 10));

                        final EditText etAth =
                                makeInput(
                                        activity,
                                        "Athlete (#Jersey & Name)",
                                        "",
                                        InputType.TYPE_CLASS_TEXT);
                        body.addView(etAth);
                        body.addView(spaceV(activity, 6));

                        body.addView(
                                makePillBtn(
                                        activity,
                                        "Protocol: "
                                                + HOLD_TYPES[typeIdx[0] % HOLD_TYPES.length]
                                                + "  (Tap to Cycle ↻)",
                                        0xFF172536,
                                        GOLD,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                typeIdx[0] = (typeIdx[0] + 1) % HOLD_TYPES.length;
                                                rebuild[0].run();
                                            }
                                        }));
                        body.addView(spaceV(activity, 6));

                        final EditText etMd =
                                makeInput(
                                        activity,
                                        "MD / Athletic Trainer Sign-Off Note (optional)",
                                        "",
                                        InputType.TYPE_CLASS_TEXT);
                        body.addView(etMd);
                        body.addView(spaceV(activity, 7));

                        body.addView(
                                makePillBtn(
                                        activity,
                                        "+ Log Medical Return-to-Play Hold",
                                        CRIMSON,
                                        Color.WHITE,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                String ath = etAth.getText().toString().trim();
                                                if (ath.isEmpty()) return;
                                                try {
                                                    JSONObject h = new JSONObject();
                                                    h.put("athlete", ath);
                                                    h.put(
                                                            "holdType",
                                                            HOLD_TYPES[
                                                                    typeIdx[0]
                                                                            % HOLD_TYPES.length]);
                                                    h.put(
                                                            "mdNote",
                                                            etMd.getText().toString().trim());
                                                    h.put("stage", 0);
                                                    h.put("loggedDate", todayIso());
                                                    holds.add(0, h);
                                                    saveSessions(prefs, KEY_MEDICAL_RTP, holds);
                                                    rebuild[0].run();
                                                } catch (Exception ignored) {
                                                }
                                            }
                                        }));
                        body.addView(spaceV(activity, 10));

                        for (int i = 0; i < holds.size(); i++) {
                            final int idx = i;
                            final JSONObject h = holds.get(i);
                            final int stg = Math.max(0, Math.min(5, h.optInt("stage", 0)));
                            boolean cleared = stg >= 5;

                            LinearLayout card = new LinearLayout(activity);
                            card.setOrientation(LinearLayout.VERTICAL);
                            card.setPadding(
                                    dp(activity, 12),
                                    dp(activity, 10),
                                    dp(activity, 12),
                                    dp(activity, 10));
                            card.setBackground(
                                    roundedBg(
                                            0xFF101926,
                                            cleared ? EMERALD : CRIMSON,
                                            dp(activity, 2),
                                            dp(activity, 14)));

                            card.addView(
                                    makeLabel(
                                            activity,
                                            h.optString("athlete")
                                                    + "  •  "
                                                    + (cleared
                                                            ? "CLEARED FOR GAME ✓"
                                                            : "HOLD — NO LIVE SNAPS"),
                                            14f,
                                            cleared ? EMERALD : CRIMSON,
                                            true));
                            card.addView(
                                    makeLabel(
                                            activity,
                                            h.optString("holdType")
                                                    + "  •  Logged "
                                                    + h.optString("loggedDate"),
                                            11.5f,
                                            GOLD,
                                            false));
                            card.addView(
                                    makeLabel(
                                            activity,
                                            RTP_STAGE_LABELS[stg],
                                            12.2f,
                                            SKY,
                                            true));
                            String md = h.optString("mdNote", "");
                            if (!md.isEmpty()) {
                                card.addView(
                                        makeLabel(
                                                activity,
                                                "MD/ATC Sign-Off: " + md,
                                                11.2f,
                                                0xFFCBD5E1,
                                                false));
                            }
                            card.addView(spaceV(activity, 7));

                            LinearLayout btns = new LinearLayout(activity);
                            btns.setOrientation(LinearLayout.HORIZONTAL);
                            btns.addView(
                                    makePillBtn(
                                            activity,
                                            "◀ Prev",
                                            0xFF182434,
                                            Color.WHITE,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    try {
                                                        h.put("stage", Math.max(0, stg - 1));
                                                        saveSessions(prefs, KEY_MEDICAL_RTP, holds);
                                                        rebuild[0].run();
                                                    } catch (Exception ignored) {
                                                    }
                                                }
                                            }),
                                    new LinearLayout.LayoutParams(
                                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                            btns.addView(spaceH(activity, 6));
                            btns.addView(
                                    makePillBtn(
                                            activity,
                                            "Advance Stage ▶",
                                            EMERALD,
                                            GOLD_DARK_FG,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    try {
                                                        h.put("stage", Math.min(5, stg + 1));
                                                        saveSessions(prefs, KEY_MEDICAL_RTP, holds);
                                                        rebuild[0].run();
                                                    } catch (Exception ignored) {
                                                    }
                                                }
                                            }),
                                    new LinearLayout.LayoutParams(
                                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.3f));
                            btns.addView(spaceH(activity, 6));
                            btns.addView(
                                    makePillBtn(
                                            activity,
                                            "✕",
                                            0xFF2B151D,
                                            CRIMSON,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    holds.remove(idx);
                                                    saveSessions(prefs, KEY_MEDICAL_RTP, holds);
                                                    rebuild[0].run();
                                                }
                                            }));
                            card.addView(btns);
                            body.addView(card);
                            body.addView(spaceV(activity, 8));
                        }
                    }
                };
        rebuild[0].run();
        dlg.show();
    }

    // =========================================================================
    // 3. PARENT SIDELINE CARPOOL & SEAT-COUNT COORDINATOR
    // =========================================================================
    public static void showParentCarpoolSheet(
            final Activity activity, final UiTheme theme, final GameState game) {
        final SharedPreferences prefs =
                activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        JSONArray parsed;
        try {
            parsed = new JSONArray(prefs.getString(KEY_CARPOOL, "[]"));
        } catch (Exception e) {
            parsed = new JSONArray();
        }
        final List<JSONObject> cars = new ArrayList<>();
        for (int i = 0; i < parsed.length(); i++) {
            JSONObject obj = parsed.optJSONObject(i);
            if (obj != null) cars.add(obj);
        }

        final LinearLayout body = new LinearLayout(activity);
        final Dialog dlg =
                createV82Sheet(
                        activity,
                        "PARENT SIDELINE CARPOOL COORDINATOR",
                        "DRIVERS, OPEN BELT SEATS & 1-TAP GROUP SMS SHEET",
                        body);

        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        int totalSeats = 0;
                        int usedSeats = 0;
                        for (int i = 0; i < cars.size(); i++) {
                            JSONObject c = cars.get(i);
                            totalSeats += Math.max(1, c.optInt("seats", 3));
                            JSONArray r = c.optJSONArray("riders");
                            if (r != null) usedSeats += r.length();
                        }
                        final int openSeats = Math.max(0, totalSeats - usedSeats);

                        LinearLayout hero = new LinearLayout(activity);
                        hero.setOrientation(LinearLayout.VERTICAL);
                        hero.setPadding(
                                dp(activity, 14),
                                dp(activity, 12),
                                dp(activity, 14),
                                dp(activity, 12));
                        hero.setBackground(
                                roundedBg(CARD_SURFACE, SKY, dp(activity, 2), dp(activity, 16)));
                        hero.addView(
                                makeLabel(
                                        activity,
                                        cars.size()
                                                + " VEHICLES  •  "
                                                + usedSeats
                                                + "/"
                                                + totalSeats
                                                + " SEATS FILLED  •  "
                                                + openSeats
                                                + " OPEN",
                                        14.5f,
                                        Color.WHITE,
                                        true));
                        hero.addView(
                                makeLabel(
                                        activity,
                                        game.awayName + " @ " + game.homeName,
                                        11.5f,
                                        GOLD,
                                        false));
                        body.addView(hero);
                        body.addView(spaceV(activity, 10));

                        final EditText etDriver =
                                makeInput(
                                        activity,
                                        "Parent Driver & Vehicle (e.g. Coach Mike SUV)",
                                        "",
                                        InputType.TYPE_CLASS_TEXT);
                        body.addView(etDriver);
                        body.addView(spaceV(activity, 6));

                        LinearLayout row2 = new LinearLayout(activity);
                        row2.setOrientation(LinearLayout.HORIZONTAL);
                        final EditText etMeet =
                                makeInput(
                                        activity,
                                        "Meetup Spot & Depart Time",
                                        "",
                                        InputType.TYPE_CLASS_TEXT);
                        row2.addView(
                                etMeet,
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        row2.addView(spaceH(activity, 6));
                        final EditText etSeats =
                                makeInput(
                                        activity,
                                        "Seats",
                                        "",
                                        InputType.TYPE_CLASS_NUMBER);
                        row2.addView(
                                etSeats,
                                new LinearLayout.LayoutParams(
                                        dp(activity, 74), ViewGroup.LayoutParams.WRAP_CONTENT));
                        body.addView(row2);
                        body.addView(spaceV(activity, 7));

                        body.addView(
                                makePillBtn(
                                        activity,
                                        "+ Post Carpool Vehicle",
                                        SKY,
                                        GOLD_DARK_FG,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                String drv = etDriver.getText().toString().trim();
                                                if (drv.isEmpty()) return;
                                                int seats = 3;
                                                try {
                                                    seats =
                                                            Math.max(
                                                                    1,
                                                                    Math.min(
                                                                            15,
                                                                            Integer.parseInt(
                                                                                    etSeats.getText()
                                                                                            .toString()
                                                                                            .trim())));
                                                } catch (Exception ignored) {
                                                }
                                                try {
                                                    JSONObject c = new JSONObject();
                                                    c.put("driver", drv);
                                                    String mt = etMeet.getText().toString().trim();
                                                    c.put(
                                                            "meetup",
                                                            mt.isEmpty() ? "Team Lot" : mt);
                                                    c.put("seats", seats);
                                                    c.put("riders", new JSONArray());
                                                    cars.add(c);
                                                    saveSessions(prefs, KEY_CARPOOL, cars);
                                                    rebuild[0].run();
                                                } catch (Exception ignored) {
                                                }
                                            }
                                        }));
                        body.addView(spaceV(activity, 10));

                        for (int i = 0; i < cars.size(); i++) {
                            final int idx = i;
                            final JSONObject c = cars.get(i);
                            final int cap = Math.max(1, c.optInt("seats", 3));
                            JSONArray tmpR = c.optJSONArray("riders");
                            if (tmpR == null) tmpR = new JSONArray();
                            final JSONArray riders = tmpR;
                            int rem = Math.max(0, cap - riders.length());

                            LinearLayout card = new LinearLayout(activity);
                            card.setOrientation(LinearLayout.VERTICAL);
                            card.setPadding(
                                    dp(activity, 12),
                                    dp(activity, 10),
                                    dp(activity, 12),
                                    dp(activity, 10));
                            card.setBackground(
                                    roundedBg(
                                            0xFF101926,
                                            0x2AFFFFFF,
                                            dp(activity, 1),
                                            dp(activity, 13)));
                            card.addView(
                                    makeLabel(
                                            activity,
                                            c.optString("driver")
                                                    + "  •  "
                                                    + riders.length()
                                                    + "/"
                                                    + cap
                                                    + " SEATS ("
                                                    + rem
                                                    + " OPEN)",
                                            13.8f,
                                            rem > 0 ? EMERALD : GOLD,
                                            true));
                            card.addView(
                                    makeLabel(
                                            activity,
                                            "Meetup: " + c.optString("meetup", "Team Lot"),
                                            11.5f,
                                            0xFFCBD5E1,
                                            false));

                            StringBuilder rList = new StringBuilder();
                            for (int r = 0; r < riders.length(); r++) {
                                if (r > 0) rList.append(", ");
                                rList.append(riders.optString(r));
                            }
                            card.addView(
                                    makeLabel(
                                            activity,
                                            riders.length() == 0
                                                    ? "Riders: None claimed yet"
                                                    : ("Riders: " + rList.toString()),
                                            11.8f,
                                            Color.WHITE,
                                            false));
                            card.addView(spaceV(activity, 6));

                            LinearLayout rAct = new LinearLayout(activity);
                            rAct.setOrientation(LinearLayout.HORIZONTAL);
                            if (rem > 0) {
                                final EditText etRider =
                                        makeInput(
                                                activity,
                                                "Claim Seat (Athlete Name)",
                                                "",
                                                InputType.TYPE_CLASS_TEXT);
                                rAct.addView(
                                        etRider,
                                        new LinearLayout.LayoutParams(
                                                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                                rAct.addView(spaceH(activity, 6));
                                rAct.addView(
                                        makePillBtn(
                                                activity,
                                                "+ Seat",
                                                EMERALD,
                                                GOLD_DARK_FG,
                                                new View.OnClickListener() {
                                                    @Override
                                                    public void onClick(View v) {
                                                        String rn =
                                                                etRider.getText().toString().trim();
                                                        if (rn.isEmpty()) return;
                                                        try {
                                                            riders.put(rn);
                                                            c.put("riders", riders);
                                                            saveSessions(prefs, KEY_CARPOOL, cars);
                                                            rebuild[0].run();
                                                        } catch (Exception ignored) {
                                                        }
                                                    }
                                                }));
                                rAct.addView(spaceH(activity, 6));
                            }
                            rAct.addView(
                                    makePillBtn(
                                            activity,
                                            "Remove",
                                            0xFF2B151D,
                                            CRIMSON,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    cars.remove(idx);
                                                    saveSessions(prefs, KEY_CARPOOL, cars);
                                                    rebuild[0].run();
                                                }
                                            }));
                            card.addView(rAct);
                            body.addView(card);
                            body.addView(spaceV(activity, 7));
                        }

                        if (!cars.isEmpty()) {
                            body.addView(
                                    makePillBtn(
                                            activity,
                                            "Share Family Carpool SMS Sheet",
                                            GOLD,
                                            GOLD_DARK_FG,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    StringBuilder sb = new StringBuilder();
                                                    sb.append("SIDELINE CARPOOL SHEET — ")
                                                            .append(game.awayName)
                                                            .append(" @ ")
                                                            .append(game.homeName)
                                                            .append("\nOpen Belt Seats: ")
                                                            .append(openSeats)
                                                            .append("\n");
                                                    for (int k = 0; k < cars.size(); k++) {
                                                        JSONObject car = cars.get(k);
                                                        JSONArray r = car.optJSONArray("riders");
                                                        int rLen = r == null ? 0 : r.length();
                                                        sb.append("• ")
                                                                .append(car.optString("driver"))
                                                                .append(" (")
                                                                .append(car.optString("meetup"))
                                                                .append(") — ")
                                                                .append(rLen)
                                                                .append("/")
                                                                .append(car.optInt("seats", 3))
                                                                .append(" seats\n");
                                                    }
                                                    copyAndShareText(
                                                            activity,
                                                            "Family Carpool Sheet",
                                                            sb.toString(),
                                                            "Share Carpool Sheet");
                                                }
                                            }));
                        }
                    }
                };
        rebuild[0].run();
        dlg.show();
    }

    // =========================================================================
    // 4. JERSEY & PRACTICE-PINNIE WASH / REPAIR LOG
    // =========================================================================
    public static void showJerseyAndEquipmentWashSheet(
            final Activity activity,
            final UiTheme theme,
            final SidelineDatabaseHelper dbHelper) {
        final SharedPreferences prefs =
                activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        final List<GameState.RosterPlayer> roster =
                dbHelper != null
                        ? dbHelper.listFamilyPlayers()
                        : new ArrayList<GameState.RosterPlayer>();
        JSONArray parsed;
        try {
            parsed = new JSONArray(prefs.getString(KEY_JERSEY_LOG, "[]"));
        } catch (Exception e) {
            parsed = new JSONArray();
        }
        final List<JSONObject> items = new ArrayList<>();
        for (int i = 0; i < parsed.length(); i++) {
            JSONObject obj = parsed.optJSONObject(i);
            if (obj != null) items.add(obj);
        }

        final LinearLayout body = new LinearLayout(activity);
        final Dialog dlg =
                createV82Sheet(
                        activity,
                        "JERSEY & PINNIE WASH / REPAIR LOG",
                        "GAME-READY, WASH, CHINSTRAP / SNAP REPAIRS & MISSING KITS",
                        body);

        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        int ready = 0;
                        int alerts = 0;
                        for (int i = 0; i < items.size(); i++) {
                            String st = items.get(i).optString("state", "ready");
                            if ("ready".equals(st)) ready++;
                            if ("repair".equals(st) || "missing".equals(st)) alerts++;
                        }

                        LinearLayout hero = new LinearLayout(activity);
                        hero.setOrientation(LinearLayout.VERTICAL);
                        hero.setPadding(
                                dp(activity, 14),
                                dp(activity, 12),
                                dp(activity, 14),
                                dp(activity, 12));
                        hero.setBackground(
                                roundedBg(CARD_SURFACE, GOLD, dp(activity, 2), dp(activity, 16)));
                        hero.addView(
                                makeLabel(
                                        activity,
                                        ready + "/" + items.size() + " KITS GAME-READY",
                                        14.5f,
                                        Color.WHITE,
                                        true));
                        hero.addView(
                                makeLabel(
                                        activity,
                                        alerts > 0
                                                ? ("⚠ "
                                                        + alerts
                                                        + " kit(s) flagged for repair or missing gear")
                                                : "Zero damaged/missing uniform alerts",
                                        11.5f,
                                        alerts > 0 ? CRIMSON : EMERALD,
                                        false));
                        body.addView(hero);
                        body.addView(spaceV(activity, 9));

                        if (!roster.isEmpty()) {
                            body.addView(
                                    makePillBtn(
                                            activity,
                                            "Import Saved Family Roster (" + roster.size() + ")",
                                            0xFF182536,
                                            SKY,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    try {
                                                        for (int r = 0; r < roster.size(); r++) {
                                                            GameState.RosterPlayer p =
                                                                    roster.get(r);
                                                            if (p.name == null
                                                                    || p.name.trim().isEmpty())
                                                                continue;
                                                            boolean exists = false;
                                                            for (int e = 0;
                                                                    e < items.size();
                                                                    e++) {
                                                                if (p.name
                                                                        .trim()
                                                                        .equalsIgnoreCase(
                                                                                items.get(e)
                                                                                        .optString(
                                                                                                "athlete"))) {
                                                                    exists = true;
                                                                    break;
                                                                }
                                                            }
                                                            if (!exists) {
                                                                JSONObject obj = new JSONObject();
                                                                obj.put(
                                                                        "jersey",
                                                                        p.jersey == null
                                                                                ? ""
                                                                                : p.jersey);
                                                                obj.put("athlete", p.name.trim());
                                                                obj.put(
                                                                        "note",
                                                                        "Home/Away Jersey & Practice Pinnie");
                                                                obj.put("state", "ready");
                                                                items.add(obj);
                                                            }
                                                        }
                                                        saveSessions(prefs, KEY_JERSEY_LOG, items);
                                                        rebuild[0].run();
                                                    } catch (Exception ignored) {
                                                    }
                                                }
                                            }));
                            body.addView(spaceV(activity, 7));
                        }

                        LinearLayout addRow = new LinearLayout(activity);
                        addRow.setOrientation(LinearLayout.HORIZONTAL);
                        final EditText etNum =
                                makeInput(activity, "#", "", InputType.TYPE_CLASS_NUMBER);
                        addRow.addView(
                                etNum,
                                new LinearLayout.LayoutParams(
                                        dp(activity, 60), ViewGroup.LayoutParams.WRAP_CONTENT));
                        addRow.addView(spaceH(activity, 5));
                        final EditText etAth =
                                makeInput(
                                        activity,
                                        "Athlete / Kit",
                                        "",
                                        InputType.TYPE_CLASS_TEXT);
                        addRow.addView(
                                etAth,
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        addRow.addView(spaceH(activity, 5));
                        final EditText etNote =
                                makeInput(
                                        activity,
                                        "Jersey / Snap Note",
                                        "",
                                        InputType.TYPE_CLASS_TEXT);
                        addRow.addView(
                                etNote,
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        addRow.addView(spaceH(activity, 5));
                        addRow.addView(
                                makePillBtn(
                                        activity,
                                        "+",
                                        GOLD,
                                        GOLD_DARK_FG,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                String ath = etAth.getText().toString().trim();
                                                String j = etNum.getText().toString().trim();
                                                if (ath.isEmpty() && j.isEmpty()) return;
                                                try {
                                                    JSONObject obj = new JSONObject();
                                                    obj.put("jersey", j);
                                                    obj.put(
                                                            "athlete",
                                                            ath.isEmpty() ? "Team Kit" : ath);
                                                    String nt = etNote.getText().toString().trim();
                                                    obj.put(
                                                            "note",
                                                            nt.isEmpty()
                                                                    ? "Home/Away Jersey & Pinnie"
                                                                    : nt);
                                                    obj.put("state", "ready");
                                                    items.add(0, obj);
                                                    saveSessions(prefs, KEY_JERSEY_LOG, items);
                                                    rebuild[0].run();
                                                } catch (Exception ignored) {
                                                }
                                            }
                                        }));
                        body.addView(addRow);
                        body.addView(spaceV(activity, 10));

                        final String[][] stDefs = {
                            {"ready", "Ready ✓"},
                            {"wash", "Wash"},
                            {"repair", "Repair ⚠"},
                            {"missing", "Missing"}
                        };
                        final int[] stCols = {EMERALD, SKY, GOLD, CRIMSON};

                        for (int i = 0; i < items.size(); i++) {
                            final int idx = i;
                            final JSONObject it = items.get(i);
                            final String curSt = it.optString("state", "ready");

                            LinearLayout card = new LinearLayout(activity);
                            card.setOrientation(LinearLayout.VERTICAL);
                            card.setPadding(
                                    dp(activity, 11),
                                    dp(activity, 9),
                                    dp(activity, 11),
                                    dp(activity, 9));
                            card.setBackground(
                                    roundedBg(
                                            0xFF101926,
                                            0x28FFFFFF,
                                            dp(activity, 1),
                                            dp(activity, 13)));

                            String j = it.optString("jersey", "");
                            card.addView(
                                    makeLabel(
                                            activity,
                                            (!j.isEmpty() ? "#" + j + " " : "")
                                                    + it.optString("athlete")
                                                    + "  •  "
                                                    + it.optString("note"),
                                            13.0f,
                                            Color.WHITE,
                                            true));
                            card.addView(spaceV(activity, 6));

                            LinearLayout rowBtns = new LinearLayout(activity);
                            rowBtns.setOrientation(LinearLayout.HORIZONTAL);
                            for (int k = 0; k < stDefs.length; k++) {
                                final String stKey = stDefs[k][0];
                                boolean sel = stKey.equals(curSt);
                                TextView b =
                                        makePillBtn(
                                                activity,
                                                stDefs[k][1],
                                                sel ? stCols[k] : 0xFF172334,
                                                sel ? GOLD_DARK_FG : 0xFFD0DCEB,
                                                new View.OnClickListener() {
                                                    @Override
                                                    public void onClick(View v) {
                                                        try {
                                                            it.put("state", stKey);
                                                            saveSessions(
                                                                    prefs, KEY_JERSEY_LOG, items);
                                                            rebuild[0].run();
                                                        } catch (Exception ignored) {
                                                        }
                                                    }
                                                });
                                b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.6f);
                                b.setPadding(
                                        dp(activity, 7),
                                        dp(activity, 6),
                                        dp(activity, 7),
                                        dp(activity, 6));
                                rowBtns.addView(
                                        b,
                                        new LinearLayout.LayoutParams(
                                                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                                rowBtns.addView(spaceH(activity, 4));
                            }
                            rowBtns.addView(
                                    makePillBtn(
                                            activity,
                                            "✕",
                                            0xFF2B151D,
                                            CRIMSON,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    items.remove(idx);
                                                    saveSessions(prefs, KEY_JERSEY_LOG, items);
                                                    rebuild[0].run();
                                                }
                                            }));
                            card.addView(rowBtns);
                            body.addView(card);
                            body.addView(spaceV(activity, 7));
                        }
                    }
                };
        rebuild[0].run();
        dlg.show();
    }

    // =========================================================================
    // 5. WEEKLY COACH'S FRIDAY PARENT BULLETIN GENERATOR (SMS + 1080x1350 PNG)
    // =========================================================================
    public static void showFridayParentBulletinSheet(
            final Activity activity, final UiTheme theme, final GameState game) {
        final SharedPreferences prefs =
                activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        JSONObject saved;
        try {
            saved = new JSONObject(prefs.getString(KEY_FRIDAY_BULLETIN, "{}"));
        } catch (Exception e) {
            saved = new JSONObject();
        }
        final FootballRulesEngine.LevelSpec lvl = FootballRulesEngine.getLevelById(game.levelId);

        LinearLayout body = new LinearLayout(activity);
        final Dialog dlg =
                createV82Sheet(
                        activity,
                        "COACH'S FRIDAY PARENT BULLETIN",
                        "1-TAP SMS SHARE + 1080x1350 POSTER PNG  •  ZERO CALENDAR SPAM",
                        body);

        final EditText etWhen =
                makeInput(
                        activity,
                        "Kickoff Day & Time (e.g. Saturday 10:30 AM)",
                        saved.optString("when", ""),
                        InputType.TYPE_CLASS_TEXT);
        final EditText etVenue =
                makeInput(
                        activity,
                        "Stadium / Turf Field # & Parking Gate",
                        saved.optString("venue", ""),
                        InputType.TYPE_CLASS_TEXT);
        final EditText etArrive =
                makeInput(
                        activity,
                        "Player Arrival & Weigh-In / Warmup Time",
                        saved.optString("arrive", ""),
                        InputType.TYPE_CLASS_TEXT);
        final EditText etUni =
                makeInput(
                        activity,
                        "Uniform Combo (Jersey, Pants, Socks & Mouthpiece)",
                        saved.optString("uni", ""),
                        InputType.TYPE_CLASS_TEXT);
        final EditText etSnack =
                makeInput(
                        activity,
                        "Halftime Hydration / Oranges Volunteer Family",
                        saved.optString("snack", ""),
                        InputType.TYPE_CLASS_TEXT);
        final EditText etFocus =
                makeInput(
                        activity,
                        "Coach's Friday Focus Reminder",
                        saved.optString("focus", ""),
                        InputType.TYPE_CLASS_TEXT);

        body.addView(etWhen);
        body.addView(spaceV(activity, 7));
        body.addView(etVenue);
        body.addView(spaceV(activity, 7));
        body.addView(etArrive);
        body.addView(spaceV(activity, 7));
        body.addView(etUni);
        body.addView(spaceV(activity, 7));
        body.addView(etSnack);
        body.addView(spaceV(activity, 7));
        body.addView(etFocus);
        body.addView(spaceV(activity, 11));

        body.addView(
                makePillBtn(
                        activity,
                        "Copy & Share Parent SMS / Email Bulletin",
                        EMERALD,
                        GOLD_DARK_FG,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                JSONObject cur =
                                        persistBulletinInputs(
                                                prefs,
                                                etWhen,
                                                etVenue,
                                                etArrive,
                                                etUni,
                                                etSnack,
                                                etFocus);
                                String txt =
                                        "🏈 FRIDAY PARENT GAMEDAY BULLETIN\n"
                                                + "Matchup: "
                                                + game.awayName
                                                + " vs. "
                                                + game.homeName
                                                + " ("
                                                + lvl.shortName
                                                + ")\n"
                                                + "Kickoff: "
                                                + fallbackStr(cur.optString("when"), "TBD")
                                                + "\n"
                                                + "Field & Gate: "
                                                + fallbackStr(cur.optString("venue"), "TBD")
                                                + "\n"
                                                + "Player Arrival: "
                                                + fallbackStr(
                                                        cur.optString("arrive"),
                                                        "45 mins prior to kickoff")
                                                + "\n"
                                                + "Uniform Combo: "
                                                + fallbackStr(
                                                        cur.optString("uni"),
                                                        "Game jersey, mouthpiece, cleats & water")
                                                + "\n"
                                                + "Hydration / Snack Family: "
                                                + fallbackStr(
                                                        cur.optString("snack"), "Open family slot")
                                                + "\n"
                                                + (cur.optString("focus").isEmpty()
                                                        ? ""
                                                        : ("Coach's Note: "
                                                                + cur.optString("focus")));
                                copyAndShareText(
                                        activity,
                                        "Friday Parent Bulletin",
                                        txt,
                                        "Share Friday Parent Bulletin");
                            }
                        }));
        body.addView(spaceV(activity, 8));

        body.addView(
                makePillBtn(
                        activity,
                        "Export 1080×1350 Friday Bulletin .PNG Poster",
                        GOLD,
                        GOLD_DARK_FG,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                JSONObject cur =
                                        persistBulletinInputs(
                                                prefs,
                                                etWhen,
                                                etVenue,
                                                etArrive,
                                                etUni,
                                                etSnack,
                                                etFocus);
                                Bitmap bmp = renderFridayBulletinBitmap(game, lvl, cur);
                                saveAndShareBitmapPng(
                                        activity,
                                        bmp,
                                        "Sideline_Friday_Bulletin_V82",
                                        "Share Friday Parent Bulletin PNG");
                            }
                        }));

        dlg.show();
    }

    private static JSONObject persistBulletinInputs(
            SharedPreferences prefs,
            EditText etWhen,
            EditText etVenue,
            EditText etArrive,
            EditText etUni,
            EditText etSnack,
            EditText etFocus) {
        JSONObject obj = new JSONObject();
        try {
            obj.put("when", etWhen.getText().toString().trim());
            obj.put("venue", etVenue.getText().toString().trim());
            obj.put("arrive", etArrive.getText().toString().trim());
            obj.put("uni", etUni.getText().toString().trim());
            obj.put("snack", etSnack.getText().toString().trim());
            obj.put("focus", etFocus.getText().toString().trim());
            prefs.edit().putString(KEY_FRIDAY_BULLETIN, obj.toString()).apply();
        } catch (Exception ignored) {
        }
        return obj;
    }

    private static Bitmap renderFridayBulletinBitmap(
            GameState game, FootballRulesEngine.LevelSpec lvl, JSONObject cur) {
        Bitmap bmp = Bitmap.createBitmap(1080, 1350, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setShader(
                new LinearGradient(
                        0, 0, 0, 1350, 0xFF070B10, 0xFF101D2E, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, 1080, 1350, p);
        p.setShader(null);

        p.setStyle(Paint.Style.STROKE);
        p.setColor(GOLD);
        p.setStrokeWidth(6f);
        c.drawRoundRect(new RectF(36, 36, 1044, 1314), 28f, 28f, p);
        p.setStyle(Paint.Style.FILL);

        p.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        p.setColor(GOLD);
        p.setTextSize(28f);
        c.drawText("SIDELINE FAMILY V8.2  •  FRIDAY PARENT BULLETIN", 78, 114, p);

        p.setColor(Color.WHITE);
        p.setTextSize(52f);
        String matchup = (game.awayName + " vs. " + game.homeName);
        if (matchup.length() > 30) matchup = matchup.substring(0, 30);
        c.drawText(matchup, 78, 188, p);

        p.setColor(EMERALD);
        p.setTextSize(30f);
        c.drawText(lvl.shortName, 78, 236, p);

        String[][] rows = {
            {"KICKOFF DATE & TIME", fallbackStr(cur.optString("when"), "TBD — Check Team Thread")},
            {"STADIUM / TURF FIELD & GATE", fallbackStr(cur.optString("venue"), "TBD Field")},
            {
                "PLAYER ARRIVAL & WARMUP CHECK-IN",
                fallbackStr(cur.optString("arrive"), "45 Minutes Before Kickoff")
            },
            {
                "UNIFORM & GEAR CHECKLIST",
                fallbackStr(cur.optString("uni"), "Game Jersey, Mouthpiece, Cleats & Water")
            },
            {
                "HALFTIME HYDRATION / SNACK FAMILY",
                fallbackStr(cur.optString("snack"), "Open Volunteer Slot")
            },
            {
                "COACH FRIDAY FOCUS",
                fallbackStr(
                        cur.optString("focus"), "Fast huddle breaks & positive sideline energy!")
            }
        };

        float y = 292f;
        for (int i = 0; i < rows.length; i++) {
            RectF box = new RectF(74, y, 1006, y + 142f);
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xEE0F1926);
            c.drawRoundRect(box, 18f, 18f, p);
            p.setStyle(Paint.Style.STROKE);
            p.setColor(0x66FCC934);
            p.setStrokeWidth(2f);
            c.drawRoundRect(box, 18f, 18f, p);
            p.setStyle(Paint.Style.FILL);

            p.setColor(GOLD);
            p.setTextSize(23f);
            c.drawText(rows[i][0], 106, y + 48f, p);

            p.setColor(0xFFF8FAFC);
            p.setTextSize(31f);
            String val = rows[i][1];
            if (val.length() > 46) val = val.substring(0, 46);
            c.drawText(val, 106, y + 102f, p);
            y += 162f;
        }

        p.setColor(0xFF94A3B8);
        p.setTextSize(22f);
        c.drawText("Official Team Sideline Bulletin  •  Zero auto-calendar writes", 78, 1288, p);
        return bmp;
    }

    private static String fallbackStr(String val, String fb) {
        return (val == null || val.trim().isEmpty()) ? fb : val.trim();
    }

    // =========================================================================
    // 6. BOOSTER FUNDRAISING & TEAM BUDGET LEDGER ($0.00 CLEAN START + CSV)
    // =========================================================================
    public static void showBoosterBudgetLedgerSheet(
            final Activity activity, final UiTheme theme, final GameState game) {
        final SharedPreferences prefs =
                activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        JSONArray parsed;
        try {
            parsed = new JSONArray(prefs.getString(KEY_BOOSTER_BUDGET, "[]"));
        } catch (Exception e) {
            parsed = new JSONArray();
        }
        final List<JSONObject> txns = new ArrayList<>();
        for (int i = 0; i < parsed.length(); i++) {
            JSONObject obj = parsed.optJSONObject(i);
            if (obj != null) txns.add(obj);
        }
        final boolean[] isDeposit = {true};
        final int[] catIdx = {0};

        final LinearLayout body = new LinearLayout(activity);
        final Dialog dlg =
                createV82Sheet(
                        activity,
                        "BOOSTER FUNDRAISING & BUDGET LEDGER",
                        "CLEAN $0.00 START  •  DEPOSITS, EXPENSES & CSV AUDIT",
                        body);

        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        long raisedCents = 0;
                        long spentCents = 0;
                        for (int i = 0; i < txns.size(); i++) {
                            JSONObject t = txns.get(i);
                            long c = Math.max(0L, t.optLong("cents", 0L));
                            if ("expense".equals(t.optString("kind"))) spentCents += c;
                            else raisedCents += c;
                        }
                        long balCents = raisedCents - spentCents;

                        LinearLayout hero = new LinearLayout(activity);
                        hero.setOrientation(LinearLayout.VERTICAL);
                        hero.setPadding(
                                dp(activity, 14),
                                dp(activity, 12),
                                dp(activity, 14),
                                dp(activity, 12));
                        hero.setBackground(
                                roundedBg(
                                        CARD_SURFACE,
                                        balCents >= 0 ? EMERALD : CRIMSON,
                                        dp(activity, 2),
                                        dp(activity, 16)));
                        hero.addView(
                                makeLabel(
                                        activity,
                                        "NET BALANCE: " + formatUsd(balCents),
                                        16.5f,
                                        balCents >= 0 ? EMERALD : CRIMSON,
                                        true));
                        hero.addView(
                                makeLabel(
                                        activity,
                                        "Raised "
                                                + formatUsd(raisedCents)
                                                + "  •  Spent "
                                                + formatUsd(spentCents)
                                                + "  •  "
                                                + txns.size()
                                                + " entries",
                                        11.5f,
                                        0xFFB8C7D9,
                                        false));
                        body.addView(hero);
                        body.addView(spaceV(activity, 10));

                        LinearLayout kindRow = new LinearLayout(activity);
                        kindRow.setOrientation(LinearLayout.HORIZONTAL);
                        kindRow.addView(
                                makePillBtn(
                                        activity,
                                        "+ Deposit / Raised",
                                        isDeposit[0] ? EMERALD : 0xFF172334,
                                        isDeposit[0] ? GOLD_DARK_FG : Color.WHITE,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                isDeposit[0] = true;
                                                rebuild[0].run();
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        kindRow.addView(spaceH(activity, 6));
                        kindRow.addView(
                                makePillBtn(
                                        activity,
                                        "- Expense / Paid",
                                        !isDeposit[0] ? CRIMSON : 0xFF172334,
                                        Color.WHITE,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                isDeposit[0] = false;
                                                rebuild[0].run();
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        body.addView(kindRow);
                        body.addView(spaceV(activity, 6));

                        body.addView(
                                makePillBtn(
                                        activity,
                                        "Category: "
                                                + BUDGET_CATEGORIES[
                                                        catIdx[0] % BUDGET_CATEGORIES.length]
                                                + "  (Cycle ↻)",
                                        0xFF172536,
                                        GOLD,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                catIdx[0] =
                                                        (catIdx[0] + 1)
                                                                % BUDGET_CATEGORIES.length;
                                                rebuild[0].run();
                                            }
                                        }));
                        body.addView(spaceV(activity, 6));

                        LinearLayout inpRow = new LinearLayout(activity);
                        inpRow.setOrientation(LinearLayout.HORIZONTAL);
                        final EditText etMemo =
                                makeInput(
                                        activity,
                                        "Memo / Sponsor / Vendor",
                                        "",
                                        InputType.TYPE_CLASS_TEXT);
                        inpRow.addView(
                                etMemo,
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        inpRow.addView(spaceH(activity, 6));
                        final EditText etAmt =
                                makeInput(
                                        activity,
                                        "$0.00",
                                        "",
                                        InputType.TYPE_CLASS_NUMBER
                                                | InputType.TYPE_NUMBER_FLAG_DECIMAL);
                        inpRow.addView(
                                etAmt,
                                new LinearLayout.LayoutParams(
                                        dp(activity, 94), ViewGroup.LayoutParams.WRAP_CONTENT));
                        body.addView(inpRow);
                        body.addView(spaceV(activity, 7));

                        body.addView(
                                makePillBtn(
                                        activity,
                                        "+ Post Treasury Entry",
                                        GOLD,
                                        GOLD_DARK_FG,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                double amt;
                                                try {
                                                    amt =
                                                            Double.parseDouble(
                                                                    etAmt.getText()
                                                                            .toString()
                                                                            .trim());
                                                } catch (Exception e) {
                                                    return;
                                                }
                                                if (amt <= 0.0) return;
                                                String cat =
                                                        BUDGET_CATEGORIES[
                                                                catIdx[0]
                                                                        % BUDGET_CATEGORIES.length];
                                                String memo = etMemo.getText().toString().trim();
                                                try {
                                                    JSONObject t = new JSONObject();
                                                    t.put("date", todayIso());
                                                    t.put(
                                                            "kind",
                                                            isDeposit[0] ? "deposit" : "expense");
                                                    t.put("category", cat);
                                                    t.put("memo", memo.isEmpty() ? cat : memo);
                                                    t.put("cents", Math.round(amt * 100.0));
                                                    txns.add(0, t);
                                                    saveSessions(prefs, KEY_BOOSTER_BUDGET, txns);
                                                    rebuild[0].run();
                                                } catch (Exception ignored) {
                                                }
                                            }
                                        }));
                        body.addView(spaceV(activity, 10));

                        for (int i = 0; i < txns.size(); i++) {
                            final int idx = i;
                            JSONObject t = txns.get(i);
                            boolean exp = "expense".equals(t.optString("kind"));
                            LinearLayout row = new LinearLayout(activity);
                            row.setOrientation(LinearLayout.HORIZONTAL);
                            row.setGravity(Gravity.CENTER_VERTICAL);
                            row.setPadding(
                                    dp(activity, 11),
                                    dp(activity, 9),
                                    dp(activity, 11),
                                    dp(activity, 9));
                            row.setBackground(
                                    roundedBg(
                                            0xFF101926,
                                            0x26FFFFFF,
                                            dp(activity, 1),
                                            dp(activity, 12)));

                            LinearLayout left = new LinearLayout(activity);
                            left.setOrientation(LinearLayout.VERTICAL);
                            left.addView(
                                    makeLabel(
                                            activity,
                                            t.optString("date")
                                                    + "  •  "
                                                    + t.optString("category"),
                                            10.8f,
                                            GOLD,
                                            true));
                            left.addView(
                                    makeLabel(
                                            activity,
                                            t.optString("memo"),
                                            13.0f,
                                            Color.WHITE,
                                            false));
                            row.addView(
                                    left,
                                    new LinearLayout.LayoutParams(
                                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                            row.addView(
                                    makeLabel(
                                            activity,
                                            (exp ? "-" : "+")
                                                    + formatUsd(t.optLong("cents", 0L)),
                                            13.8f,
                                            exp ? CRIMSON : EMERALD,
                                            true));
                            row.addView(spaceH(activity, 8));
                            row.addView(
                                    makePillBtn(
                                            activity,
                                            "✕",
                                            0xFF2B151D,
                                            CRIMSON,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    txns.remove(idx);
                                                    saveSessions(prefs, KEY_BOOSTER_BUDGET, txns);
                                                    rebuild[0].run();
                                                }
                                            }));
                            body.addView(row);
                            body.addView(spaceV(activity, 6));
                        }

                        if (!txns.isEmpty()) {
                            body.addView(
                                    makePillBtn(
                                            activity,
                                            "Export Booster Treasury Audit .CSV",
                                            SKY,
                                            GOLD_DARK_FG,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    StringBuilder sb = new StringBuilder();
                                                    sb.append("Date,Type,Category,Memo,Amount_USD\n");
                                                    for (int k = 0; k < txns.size(); k++) {
                                                        JSONObject t = txns.get(k);
                                                        boolean exp =
                                                                "expense".equals(
                                                                        t.optString("kind"));
                                                        double usd =
                                                                (exp ? -1.0 : 1.0)
                                                                        * (t.optLong("cents", 0L)
                                                                                / 100.0);
                                                        sb.append(t.optString("date"))
                                                                .append(",")
                                                                .append(exp ? "EXPENSE" : "DEPOSIT")
                                                                .append(",\"")
                                                                .append(
                                                                        t.optString("category")
                                                                                .replace(
                                                                                        "\"",
                                                                                        "\"\""))
                                                                .append("\",\"")
                                                                .append(
                                                                        t.optString("memo")
                                                                                .replace(
                                                                                        "\"",
                                                                                        "\"\""))
                                                                .append("\",")
                                                                .append(
                                                                        String.format(
                                                                                Locale.US,
                                                                                "%.2f",
                                                                                usd))
                                                                .append("\n");
                                                    }
                                                    copyAndShareText(
                                                            activity,
                                                            "Booster Budget CSV",
                                                            sb.toString(),
                                                            "Share Booster Treasury CSV");
                                                }
                                            }));
                        }
                    }
                };
        rebuild[0].run();
        dlg.show();
    }

    private static String formatUsd(long cents) {
        String sign = cents < 0 ? "-" : "";
        double abs = Math.abs(cents) / 100.0;
        return String.format(Locale.US, "%s$%.2f", sign, abs);
    }

    private static void saveSessions(
            SharedPreferences prefs, String key, List<JSONObject> objects) {
        JSONArray arr = new JSONArray();
        for (int i = 0; i < objects.size(); i++) {
            arr.put(objects.get(i));
        }
        prefs.edit().putString(key, arr.toString()).apply();
    }
}
