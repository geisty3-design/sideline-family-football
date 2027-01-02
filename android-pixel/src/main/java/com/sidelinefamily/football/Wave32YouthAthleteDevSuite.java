package com.sidelinefamily.football;

import android.app.Activity;
import android.app.Dialog;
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
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;
import java.io.FileOutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.json.JSONObject;

/**
 * Sideline Family — Wave 4 of 100:
 * Youth Athlete Development, Report Cards & Family Keepsakes on Android 18 Beta • Pixel 10 Pro XL:
 * 1. Coach-to-Parent Player Progress Card (1080x1350 .PNG export & share)
 * 2. Two-Way Youth Position Mastery Passport (Offense / Defense / Special Teams fundamentals)
 * 3. Game-Captain & Coin-Toss Rotation Fairness Tracker (ensures every kid captains)
 * 4. Jersey Number Duplicate & Eligible-Receiver Number Conflict Auditor (50-79 lockouts)
 * 5. Parent Division Rules One-Pager 1080x1350 .PNG Generator
 * 6. Practice Effort & Sportsmanship Helmet-Sticker Board
 *
 * Uses ProStudioUi.createPixel10Android18Sheet (36dp bezel-concentric glass sheets + GPU blur).
 * Zero pre-filled fake stats: all ratings, captain counts, checkoffs & stickers start at 0.
 */
public final class Wave32YouthAthleteDevSuite {

    private static final String PREFS = "sideline_w32_youth_dev_v1";
    private static final String KEY_PROGRESS_JSON = "progress_cards_json";
    private static final String KEY_PASSPORT_JSON = "mastery_passport_json";
    private static final String KEY_CAPTAINS_JSON = "captain_rotation_json";
    private static final String KEY_STICKERS_JSON = "helmet_stickers_json";

    private static final int GOLD = 0xFFFCC934;
    private static final int DARK_FG = 0xFF0A111A;
    private static final int EMERALD = 0xFF50E39A;
    private static final int SKY = 0xFF38BDF8;
    private static final int CORAL = 0xFFF87171;

    private static final String[] SKILL_IDS = {
        "footwork", "hands", "assignment", "effort", "sportsmanship"
    };
    private static final String[] SKILL_LABELS = {
        "Stance, Footwork & Pad Level",
        "Ball Security / Hands & Tracking",
        "Alignment & Play Assignment",
        "Practice Hustle & 100% Motor",
        "Coachability & Teammate Respect"
    };

    private static final String[] EFFORT_BADGES = {
        "Coachable Leader",
        "100% Practice Motor",
        "Two-Way Ironman",
        "Most Improved Week",
        "Sideline Teammate Award"
    };

    private static final String[][] PASSPORT_SKILLS = {
        {"off_stance", "Offense", "Balanced Stance & Snap Count Discipline"},
        {"off_ballsec", "Offense", "5-Points-of-Pressure Ball Security Tuck"},
        {"off_landmark", "Offense", "Route Depth / Blocking Landmark Accuracy"},
        {"off_finish", "Offense", "Whistle-Clean Block Without Holding"},
        {"def_keys", "Defense", "Pre-Snap Alignment & Read-Key Eye Discipline"},
        {"def_leverage", "Defense", "Near-Foot Breakdown & Inside-Out Leverage"},
        {"def_pursuit", "Defense", "Backside Pursuit Angle & Flag/Tackle Focus"},
        {"def_comms", "Defense", "Motion / Formation Communication Callouts"},
        {"st_lanes", "Special Teams", "Coverage Lane Spacing & Integrity"},
        {"st_calls", "Special Teams", "Fair-Catch & Bounce-Away Situational Awareness"},
        {"st_getoff", "Special Teams", "On-Time Snap/Kick Get-Off Without Offsides"},
        {"st_effort", "Special Teams", "Field-Position Hustle Through Whistle"}
    };

    private static final String[] STICKER_KEYS = {
        "effort", "teamwork", "sportsmanship", "execution"
    };
    private static final String[] STICKER_NAMES = {
        "Practice Effort", "Teamwork", "Sportsmanship", "Smart Execution"
    };
    private static final int[] STICKER_COLORS = {GOLD, SKY, EMERALD, 0xFFC084FC};

    private Wave32YouthAthleteDevSuite() {}

    private static int dp(Context ctx, float v) {
        return UiTheme.dp(ctx, v);
    }

    private static UiTheme resolveTheme(Activity act) {
        if (act instanceof MainActivity) {
            return ((MainActivity) act).getActiveUiTheme();
        }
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
        tv.setPadding(dp(ctx, 13), dp(ctx, 8), dp(ctx, 13), dp(ctx, 8));
        tv.setBackground(rounded(bg, 0x2EFFFFFF, dp(ctx, 1), dp(ctx, 999)));
        if (l != null) {
            tv.setOnClickListener(l);
            UiTheme.attachSpringPress(tv);
        }
        return tv;
    }

    private static EditText makeInput(Context ctx, String hint, String val) {
        EditText et = new EditText(ctx);
        et.setHint(hint);
        et.setHintTextColor(0xFF64748B);
        et.setText(val != null ? val : "");
        et.setTextColor(Color.WHITE);
        et.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        et.setPadding(dp(ctx, 12), dp(ctx, 9), dp(ctx, 12), dp(ctx, 9));
        et.setBackground(rounded(0xFF09111C, 0x33FFFFFF, dp(ctx, 1), dp(ctx, 14)));
        return et;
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

    private static String playerKey(GameState.RosterPlayer p) {
        return (p.side != null ? p.side : "home")
                + "_"
                + (p.jersey != null ? p.jersey : "")
                + "_"
                + p.name;
    }

    private static void shareCsvText(Activity act, String title, String csv) {
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_SUBJECT, title);
        send.putExtra(Intent.EXTRA_TEXT, csv);
        act.startActivity(Intent.createChooser(send, title));
    }

    private static void saveAndSharePng(Activity act, Bitmap bmp, String prefix, String chooser) {
        try {
            File dir = new File(act.getCacheDir(), "shares");
            if (!dir.exists()) dir.mkdirs();
            File f = new File(dir, prefix + "_" + System.currentTimeMillis() + ".png");
            try (FileOutputStream fos = new FileOutputStream(f)) {
                bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
            }
            Uri uri = ApkFileProvider.getUriForSharedPng(act, f);
            Intent share = new Intent(Intent.ACTION_SEND);
            share.setType("image/png");
            share.putExtra(Intent.EXTRA_STREAM, uri);
            share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            act.startActivity(Intent.createChooser(share, chooser));
        } catch (Exception e) {
            Toast.makeText(act, "PNG export error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private static int safeParseColor(String hex, int fallback) {
        try {
            if (hex != null && !hex.isEmpty()) return Color.parseColor(hex);
        } catch (Exception ignored) {
        }
        return fallback;
    }

    private static int drawWrappedText(
            Canvas c,
            Paint p,
            String text,
            float x,
            float startY,
            float maxWidth,
            float lineHeight,
            int maxLines) {
        if (text == null || text.trim().isEmpty()) return (int) startY;
        String[] words = text.trim().split("\\s+");
        StringBuilder line = new StringBuilder();
        float y = startY;
        int lines = 0;
        for (String w : words) {
            String test = line.length() == 0 ? w : line + " " + w;
            if (p.measureText(test) > maxWidth && line.length() > 0) {
                lines++;
                if (lines >= maxLines) {
                    c.drawText(line.toString() + "…", x, y, p);
                    return (int) (y + lineHeight);
                }
                c.drawText(line.toString(), x, y, p);
                line.setLength(0);
                line.append(w);
                y += lineHeight;
            } else {
                line.setLength(0);
                line.append(test);
            }
        }
        if (line.length() > 0) {
            c.drawText(line.toString(), x, y, p);
            y += lineHeight;
        }
        return (int) y;
    }

    // =========================================================================
    // 1. COACH-TO-PARENT PLAYER PROGRESS CARD (1080x1350 .PNG)
    // =========================================================================
    public static void showCoachProgressCardDialog(
            final Activity activity,
            final GameState game,
            final List<GameState.RosterPlayer> roster) {
        final SharedPreferences sp = activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        JSONObject tmp;
        try {
            tmp = new JSONObject(sp.getString(KEY_PROGRESS_JSON, "{}"));
        } catch (Exception e) {
            tmp = new JSONObject();
        }
        final JSONObject store = tmp;

        final List<GameState.RosterPlayer> safeRoster =
                roster != null ? roster : Collections.<GameState.RosterPlayer>emptyList();
        final int[] selIdx = {0};
        final int[] badgeIdx = {0};
        final int[] ratings = {0, 0, 0, 0, 0};

        final LinearLayout body = new LinearLayout(activity);
        body.setOrientation(LinearLayout.VERTICAL);
        final Dialog dlg =
                ProStudioUi.createPixel10Android18Sheet(
                        activity,
                        resolveTheme(activity),
                        "YOUTH ATHLETE DEVELOPMENT • 1080×1350 PNG",
                        "Coach-to-Parent Progress Card",
                        body);

        final EditText etName = makeInput(activity, "Athlete Name", "");
        final EditText etJersey = makeInput(activity, "#Jersey", "");
        etJersey.setInputType(InputType.TYPE_CLASS_NUMBER);
        final EditText etPos = makeInput(activity, "Pos (ATH/QB/WR)", "ATH");
        final EditText etNote =
                makeInput(activity, "Positive praise & constructive coaching note...", "");
        final EditText etFocus =
                makeInput(activity, "Next-week practice focus (e.g. Pad level & eyes up)", "");

        final Runnable loadSelected =
                new Runnable() {
                    @Override
                    public void run() {
                        String key = "custom";
                        if (!safeRoster.isEmpty() && selIdx[0] < safeRoster.size()) {
                            GameState.RosterPlayer p = safeRoster.get(selIdx[0]);
                            key = playerKey(p);
                            etName.setText(p.name);
                            etJersey.setText(p.jersey);
                            etPos.setText(p.position);
                        }
                        JSONObject saved = store.optJSONObject(key);
                        for (int i = 0; i < 5; i++) {
                            ratings[i] =
                                    saved != null
                                            ? saved.optInt("r_" + SKILL_IDS[i], 0)
                                            : 0;
                        }
                        badgeIdx[0] = saved != null ? saved.optInt("badgeIdx", 0) : 0;
                        if (saved != null) {
                            if (saved.has("name")) etName.setText(saved.optString("name"));
                            if (saved.has("jersey")) etJersey.setText(saved.optString("jersey"));
                            if (saved.has("pos")) etPos.setText(saved.optString("pos"));
                            etNote.setText(saved.optString("note", ""));
                            etFocus.setText(saved.optString("focus", ""));
                        } else {
                            etNote.setText("");
                            etFocus.setText("");
                        }
                    }
                };
        loadSelected.run();

        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();

                        if (!safeRoster.isEmpty()) {
                            HorizontalScrollView hsv = new HorizontalScrollView(activity);
                            hsv.setHorizontalScrollBarEnabled(false);
                            LinearLayout row = new LinearLayout(activity);
                            row.setOrientation(LinearLayout.HORIZONTAL);
                            for (int i = 0; i < safeRoster.size(); i++) {
                                final int idx = i;
                                GameState.RosterPlayer p = safeRoster.get(i);
                                boolean sel = selIdx[0] == i;
                                row.addView(
                                        makePillBtn(
                                                activity,
                                                p.displayTag(),
                                                sel ? GOLD : 0xFF162232,
                                                sel ? DARK_FG : Color.WHITE,
                                                11.5f,
                                                new View.OnClickListener() {
                                                    @Override
                                                    public void onClick(View v) {
                                                        selIdx[0] = idx;
                                                        loadSelected.run();
                                                        rebuild[0].run();
                                                    }
                                                }));
                                row.addView(spaceH(activity, 6));
                            }
                            hsv.addView(row);
                            body.addView(hsv);
                            body.addView(spaceV(activity, 8));
                        }

                        LinearLayout idCard = makeCard(activity);
                        idCard.addView(
                                makeLabel(activity, "ATHLETE DETAILS", 10.5f, GOLD, true));
                        idCard.addView(spaceV(activity, 6));
                        if (etName.getParent() != null)
                            ((ViewGroup) etName.getParent()).removeView(etName);
                        if (etJersey.getParent() != null)
                            ((ViewGroup) etJersey.getParent()).removeView(etJersey);
                        if (etPos.getParent() != null)
                            ((ViewGroup) etPos.getParent()).removeView(etPos);
                        idCard.addView(etName);
                        idCard.addView(spaceV(activity, 6));
                        LinearLayout jrRow = new LinearLayout(activity);
                        jrRow.setOrientation(LinearLayout.HORIZONTAL);
                        jrRow.addView(
                                etJersey,
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        jrRow.addView(spaceH(activity, 8));
                        jrRow.addView(
                                etPos,
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        idCard.addView(jrRow);
                        body.addView(idCard);
                        body.addView(spaceV(activity, 8));

                        LinearLayout skCard = makeCard(activity);
                        skCard.addView(
                                makeLabel(
                                        activity,
                                        "5 SKILL MILESTONES (STARTS AT 0 — TAP 1 TO 5)",
                                        10.5f,
                                        SKY,
                                        true));
                        skCard.addView(spaceV(activity, 6));
                        for (int s = 0; s < 5; s++) {
                            final int sIdx = s;
                            skCard.addView(
                                    makeLabel(
                                            activity,
                                            SKILL_LABELS[s],
                                            12f,
                                            0xFFE2E8F0,
                                            true));
                            skCard.addView(spaceV(activity, 4));
                            LinearLayout bRow = new LinearLayout(activity);
                            bRow.setOrientation(LinearLayout.HORIZONTAL);
                            for (int n = 0; n <= 5; n++) {
                                final int val = n;
                                boolean active = ratings[sIdx] == n;
                                bRow.addView(
                                        makePillBtn(
                                                activity,
                                                n == 0 ? "—" : String.valueOf(n),
                                                active
                                                        ? (n == 0 ? 0xFF334155 : EMERALD)
                                                        : 0xFF131E2E,
                                                active && n > 0 ? DARK_FG : Color.WHITE,
                                                11.5f,
                                                new View.OnClickListener() {
                                                    @Override
                                                    public void onClick(View v) {
                                                        ratings[sIdx] = val;
                                                        rebuild[0].run();
                                                    }
                                                }),
                                        new LinearLayout.LayoutParams(
                                                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                                if (n < 5) bRow.addView(spaceH(activity, 4));
                            }
                            skCard.addView(bRow);
                            if (s < 4) skCard.addView(spaceV(activity, 8));
                        }
                        body.addView(skCard);
                        body.addView(spaceV(activity, 8));

                        LinearLayout noteCard = makeCard(activity);
                        noteCard.addView(
                                makeLabel(
                                        activity,
                                        "EFFORT BADGE & CONSTRUCTIVE NOTE",
                                        10.5f,
                                        EMERALD,
                                        true));
                        noteCard.addView(spaceV(activity, 6));
                        noteCard.addView(
                                makePillBtn(
                                        activity,
                                        "★ Badge: "
                                                + EFFORT_BADGES[
                                                        badgeIdx[0] % EFFORT_BADGES.length]
                                                + " (Tap to Cycle)",
                                        0xFF17263A,
                                        GOLD,
                                        11.5f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                badgeIdx[0] =
                                                        (badgeIdx[0] + 1)
                                                                % EFFORT_BADGES.length;
                                                rebuild[0].run();
                                            }
                                        }));
                        noteCard.addView(spaceV(activity, 6));
                        if (etNote.getParent() != null)
                            ((ViewGroup) etNote.getParent()).removeView(etNote);
                        if (etFocus.getParent() != null)
                            ((ViewGroup) etFocus.getParent()).removeView(etFocus);
                        noteCard.addView(etNote);
                        noteCard.addView(spaceV(activity, 6));
                        noteCard.addView(etFocus);
                        body.addView(noteCard);
                        body.addView(spaceV(activity, 10));

                        LinearLayout actions = new LinearLayout(activity);
                        actions.setOrientation(LinearLayout.HORIZONTAL);
                        final Runnable persistNow =
                                new Runnable() {
                                    @Override
                                    public void run() {
                                        try {
                                            String key =
                                                    (!safeRoster.isEmpty()
                                                                    && selIdx[0]
                                                                            < safeRoster.size())
                                                            ? playerKey(
                                                                    safeRoster.get(selIdx[0]))
                                                            : "custom";
                                            JSONObject o = new JSONObject();
                                            o.put("name", etName.getText().toString().trim());
                                            o.put("jersey", etJersey.getText().toString().trim());
                                            o.put("pos", etPos.getText().toString().trim());
                                            o.put("badgeIdx", badgeIdx[0]);
                                            o.put("note", etNote.getText().toString().trim());
                                            o.put("focus", etFocus.getText().toString().trim());
                                            for (int i = 0; i < 5; i++) {
                                                o.put("r_" + SKILL_IDS[i], ratings[i]);
                                            }
                                            store.put(key, o);
                                            sp.edit()
                                                    .putString(
                                                            KEY_PROGRESS_JSON, store.toString())
                                                    .apply();
                                        } catch (Exception ignored) {
                                        }
                                    }
                                };
                        actions.addView(
                                makePillBtn(
                                        activity,
                                        "Save",
                                        0xFF1E293B,
                                        Color.WHITE,
                                        12.5f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                persistNow.run();
                                                Toast.makeText(
                                                                activity,
                                                                "Saved athlete progress card.",
                                                                Toast.LENGTH_SHORT)
                                                        .show();
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.8f));
                        actions.addView(spaceH(activity, 8));
                        actions.addView(
                                makePillBtn(
                                        activity,
                                        "Share 1080×1350 .PNG",
                                        GOLD,
                                        DARK_FG,
                                        12.5f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                persistNow.run();
                                                Bitmap bmp =
                                                        renderProgressCardBitmap(
                                                                game,
                                                                etName.getText()
                                                                        .toString()
                                                                        .trim(),
                                                                etJersey.getText()
                                                                        .toString()
                                                                        .trim(),
                                                                etPos.getText()
                                                                        .toString()
                                                                        .trim(),
                                                                EFFORT_BADGES[
                                                                        badgeIdx[0]
                                                                                % EFFORT_BADGES
                                                                                        .length],
                                                                ratings,
                                                                etNote.getText()
                                                                        .toString()
                                                                        .trim(),
                                                                etFocus.getText()
                                                                        .toString()
                                                                        .trim());
                                                saveAndSharePng(
                                                        activity,
                                                        bmp,
                                                        "player_progress_card",
                                                        "Share Coach-to-Parent Progress Card");
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.4f));
                        body.addView(actions);
                    }
                };
        rebuild[0].run();
        dlg.show();
    }

    private static Bitmap renderProgressCardBitmap(
            GameState game,
            String rawName,
            String jersey,
            String pos,
            String badge,
            int[] ratings,
            String note,
            String focus) {
        Bitmap bmp = Bitmap.createBitmap(1080, 1350, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        p.setShader(
                new LinearGradient(
                        0,
                        0,
                        1080,
                        1350,
                        new int[] {0xFF070C14, 0xFF101D30, 0xFF080F1A},
                        null,
                        Shader.TileMode.CLAMP));
        c.drawRect(0, 0, 1080, 1350, p);
        p.setShader(null);

        int accent = safeParseColor(game != null ? game.homeColorHex : null, SKY);
        FootballRulesEngine.LevelSpec spec =
                FootballRulesEngine.getLevelById(game != null ? game.levelId : "youth_flag");

        p.setColor(accent);
        c.drawRoundRect(new RectF(56, 52, 1024, 64), 6, 6, p);

        p.setColor(0xEE132032);
        c.drawRoundRect(new RectF(56, 84, 1024, 304), 36, 36, p);

        Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG);
        tp.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        tp.setColor(GOLD);
        tp.setTextSize(24f);
        c.drawText("COACH-TO-PARENT ATHLETE PROGRESS REPORT", 90, 134, tp);

        tp.setColor(Color.WHITE);
        tp.setTextSize(54f);
        String name = (rawName == null || rawName.isEmpty()) ? "Youth Athlete" : rawName;
        String header = (jersey == null || jersey.isEmpty()) ? name : ("#" + jersey + " " + name);
        c.drawText(header.length() > 26 ? header.substring(0, 26) : header, 90, 200, tp);

        tp.setColor(0xFF94A3B8);
        tp.setTextSize(26f);
        String team = (game != null && game.homeName != null) ? game.homeName : "Sideline Family";
        c.drawText(
                team + " • " + (pos.isEmpty() ? "ATH" : pos) + " • " + spec.shortName,
                90,
                246,
                tp);

        tp.setColor(GOLD);
        tp.setTextSize(22f);
        c.drawText("★ " + badge, 90, 284, tp);

        float y = 334f;
        for (int i = 0; i < 5; i++) {
            p.setColor(0xEB0F1926);
            c.drawRoundRect(new RectF(56, y, 1024, y + 112), 26, 26, p);

            tp.setColor(0xFFE2E8F0);
            tp.setTextSize(26f);
            c.drawText(SKILL_LABELS[i], 90, y + 46, tp);

            int sc = ratings[i];
            tp.setColor(sc > 0 ? EMERALD : 0xFF64748B);
            String scStr = sc > 0 ? (sc + " / 5") : "Not Rated";
            c.drawText(scStr, 990 - tp.measureText(scStr), y + 46, tp);

            for (int s = 1; s <= 5; s++) {
                float bx = 90 + (s - 1) * 182f;
                p.setColor(s <= sc ? accent : 0x1AFFFFFF);
                c.drawRoundRect(new RectF(bx, y + 66, bx + 168f, y + 88f), 11, 11, p);
            }
            y += 126f;
        }

        p.setColor(0xF0121E2E);
        c.drawRoundRect(new RectF(56, 978, 1024, 1260), 32, 32, p);
        tp.setColor(GOLD);
        tp.setTextSize(22f);
        c.drawText("COACH PRAISE & CONSTRUCTIVE SIDELINE NOTE", 90, 1024, tp);

        Paint bodyP = new Paint(Paint.ANTI_ALIAS_FLAG);
        bodyP.setColor(Color.WHITE);
        bodyP.setTextSize(25f);
        String msg =
                (note == null || note.isEmpty())
                        ? "Great effort, focus, and sportsmanship at practice this week!"
                        : note;
        int nextY = drawWrappedText(c, bodyP, msg, 90, 1068, 900, 36f, 3);

        tp.setColor(SKY);
        tp.setTextSize(22f);
        String foc =
                "NEXT-WEEK FOCUS: "
                        + ((focus == null || focus.isEmpty())
                                ? "Eyes up, balanced footwork & crisp communication"
                                : focus);
        c.drawText(
                foc.length() > 64 ? foc.substring(0, 64) : foc,
                90,
                Math.max(1224, nextY + 26),
                tp);

        tp.setColor(0xFF64748B);
        tp.setTextSize(20f);
        String dt = new SimpleDateFormat("MMM d, yyyy", Locale.US).format(new Date());
        c.drawText("Sideline Family • Youth Athlete Progress Card • " + dt, 56, 1310, tp);
        return bmp;
    }

    // =========================================================================
    // 2. TWO-WAY YOUTH POSITION MASTERY PASSPORT
    // =========================================================================
    public static void showPositionMasteryPassportDialog(
            final Activity activity, final List<GameState.RosterPlayer> roster) {
        final SharedPreferences sp = activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        JSONObject tmp;
        try {
            tmp = new JSONObject(sp.getString(KEY_PASSPORT_JSON, "{}"));
        } catch (Exception e) {
            tmp = new JSONObject();
        }
        final JSONObject store = tmp;
        final List<GameState.RosterPlayer> safeRoster =
                roster != null ? roster : Collections.<GameState.RosterPlayer>emptyList();
        final int[] selIdx = {0};

        final LinearLayout body = new LinearLayout(activity);
        body.setOrientation(LinearLayout.VERTICAL);
        final Dialog dlg =
                ProStudioUi.createPixel10Android18Sheet(
                        activity,
                        resolveTheme(activity),
                        "OFFENSE • DEFENSE • SPECIAL TEAMS (0/12 BASELINE)",
                        "Two-Way Position Mastery Passport",
                        body);

        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        final String key =
                                (!safeRoster.isEmpty() && selIdx[0] < safeRoster.size())
                                        ? playerKey(safeRoster.get(selIdx[0]))
                                        : "team_passport";
                        JSONObject pObj = store.optJSONObject(key);
                        if (pObj == null) pObj = new JSONObject();
                        final JSONObject checks = pObj;

                        if (!safeRoster.isEmpty()) {
                            HorizontalScrollView hsv = new HorizontalScrollView(activity);
                            hsv.setHorizontalScrollBarEnabled(false);
                            LinearLayout row = new LinearLayout(activity);
                            row.setOrientation(LinearLayout.HORIZONTAL);
                            for (int i = 0; i < safeRoster.size(); i++) {
                                final int idx = i;
                                boolean sel = selIdx[0] == i;
                                row.addView(
                                        makePillBtn(
                                                activity,
                                                safeRoster.get(i).displayTag(),
                                                sel ? SKY : 0xFF162232,
                                                sel ? DARK_FG : Color.WHITE,
                                                11.5f,
                                                new View.OnClickListener() {
                                                    @Override
                                                    public void onClick(View v) {
                                                        selIdx[0] = idx;
                                                        rebuild[0].run();
                                                    }
                                                }));
                                row.addView(spaceH(activity, 6));
                            }
                            hsv.addView(row);
                            body.addView(hsv);
                            body.addView(spaceV(activity, 8));
                        }

                        int count = 0;
                        for (String[] sk : PASSPORT_SKILLS) {
                            if (checks.optBoolean(sk[0], false)) count++;
                        }
                        String tier =
                                count >= 12
                                        ? "All-Division Two-Way Master (12/12)"
                                        : count >= 8
                                                ? "Two-Way Varsity Captain (" + count + "/12)"
                                                : count >= 4
                                                        ? "Fundamental Starter (" + count + "/12)"
                                                        : "Developing Rookie (" + count + "/12)";

                        LinearLayout sum = makeCard(activity);
                        sum.addView(
                                makeLabel(
                                        activity,
                                        "MASTERY TIER: " + tier,
                                        13f,
                                        count >= 8 ? EMERALD : GOLD,
                                        true));
                        body.addView(sum);
                        body.addView(spaceV(activity, 8));

                        String lastUnit = "";
                        LinearLayout unitCard = null;
                        for (final String[] sk : PASSPORT_SKILLS) {
                            if (!sk[1].equals(lastUnit)) {
                                lastUnit = sk[1];
                                if (unitCard != null) {
                                    body.addView(unitCard);
                                    body.addView(spaceV(activity, 8));
                                }
                                unitCard = makeCard(activity);
                                int uColor =
                                        "Offense".equals(lastUnit)
                                                ? SKY
                                                : "Defense".equals(lastUnit) ? CORAL : GOLD;
                                unitCard.addView(
                                        makeLabel(
                                                activity,
                                                lastUnit.toUpperCase(Locale.US) + " FUNDAMENTALS",
                                                10.5f,
                                                uColor,
                                                true));
                                unitCard.addView(spaceV(activity, 6));
                            }
                            final boolean checked = checks.optBoolean(sk[0], false);
                            TextView rowBtn =
                                    makePillBtn(
                                            activity,
                                            (checked ? "✓ " : "○ ") + sk[2],
                                            checked ? 0xFF153126 : 0xFF121C2B,
                                            checked ? EMERALD : 0xFFCBD5E1,
                                            11.5f,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    try {
                                                        checks.put(sk[0], !checked);
                                                        store.put(key, checks);
                                                        sp.edit()
                                                                .putString(
                                                                        KEY_PASSPORT_JSON,
                                                                        store.toString())
                                                                .apply();
                                                        rebuild[0].run();
                                                    } catch (Exception ignored) {
                                                    }
                                                }
                                            });
                            rowBtn.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
                            if (unitCard != null) {
                                unitCard.addView(rowBtn);
                                unitCard.addView(spaceV(activity, 5));
                            }
                        }
                        if (unitCard != null) body.addView(unitCard);
                        body.addView(spaceV(activity, 8));

                        body.addView(
                                makePillBtn(
                                        activity,
                                        "Share Roster Mastery .CSV",
                                        SKY,
                                        DARK_FG,
                                        12.5f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                StringBuilder sb =
                                                        new StringBuilder(
                                                                "Player,Jersey,Pos,MasteredOf12\n");
                                                for (GameState.RosterPlayer p : safeRoster) {
                                                    JSONObject c =
                                                            store.optJSONObject(playerKey(p));
                                                    int cnt = 0;
                                                    if (c != null) {
                                                        for (String[] sk : PASSPORT_SKILLS) {
                                                            if (c.optBoolean(sk[0], false)) cnt++;
                                                        }
                                                    }
                                                    sb.append(p.name.replace(",", " "))
                                                            .append(",")
                                                            .append(p.jersey)
                                                            .append(",")
                                                            .append(p.position)
                                                            .append(",")
                                                            .append(cnt)
                                                            .append("\n");
                                                }
                                                shareCsvText(
                                                        activity,
                                                        "Youth Position Mastery Passport CSV",
                                                        sb.toString());
                                            }
                                        }));
                    }
                };
        rebuild[0].run();
        dlg.show();
    }

    // =========================================================================
    // 3. GAME-CAPTAIN & COIN-TOSS ROTATION FAIRNESS TRACKER
    // =========================================================================
    public static void showCaptainFairnessDialog(
            final Activity activity,
            final GameState game,
            final List<GameState.RosterPlayer> roster) {
        final SharedPreferences sp = activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        JSONObject tmp;
        try {
            tmp = new JSONObject(sp.getString(KEY_CAPTAINS_JSON, "{}"));
        } catch (Exception e) {
            tmp = new JSONObject();
        }
        final JSONObject counts = tmp;
        final List<GameState.RosterPlayer> safeRoster =
                roster != null
                        ? new ArrayList<>(roster)
                        : new ArrayList<GameState.RosterPlayer>();

        final LinearLayout body = new LinearLayout(activity);
        body.setOrientation(LinearLayout.VERTICAL);
        final Dialog dlg =
                ProStudioUi.createPixel10Android18Sheet(
                        activity,
                        resolveTheme(activity),
                        "COIN-TOSS ROTATION • EVERY KID GETS A TURN",
                        "Game-Captain Fairness Tracker",
                        body);

        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        Collections.sort(
                                safeRoster,
                                new Comparator<GameState.RosterPlayer>() {
                                    @Override
                                    public int compare(
                                            GameState.RosterPlayer a, GameState.RosterPlayer b) {
                                        int ca = counts.optInt(playerKey(a), 0);
                                        int cb = counts.optInt(playerKey(b), 0);
                                        if (ca != cb) return ca - cb;
                                        return a.name.compareToIgnoreCase(b.name);
                                    }
                                });

                        LinearLayout recCard = makeCard(activity);
                        recCard.addView(
                                makeLabel(
                                        activity,
                                        "RECOMMENDED NEXT COIN-TOSS CAPTAINS (FEWEST TURNS)",
                                        10.5f,
                                        GOLD,
                                        true));
                        recCard.addView(spaceV(activity, 6));
                        if (safeRoster.isEmpty()) {
                            recCard.addView(
                                    makeLabel(
                                            activity,
                                            "0 roster players loaded. Add players in Rosters to track fair midfield coin-toss turns (all counts start at 0).",
                                            12f,
                                            0xFF94A3B8,
                                            false));
                        } else {
                            final int pickCount = Math.min(4, safeRoster.size());
                            StringBuilder names = new StringBuilder();
                            for (int i = 0; i < pickCount; i++) {
                                GameState.RosterPlayer p = safeRoster.get(i);
                                if (i > 0) names.append("  •  ");
                                names.append(p.displayTag())
                                        .append(" (")
                                        .append(counts.optInt(playerKey(p), 0))
                                        .append("x)");
                            }
                            recCard.addView(
                                    makeLabel(activity, names.toString(), 12.5f, EMERALD, true));
                            recCard.addView(spaceV(activity, 8));
                            recCard.addView(
                                    makePillBtn(
                                            activity,
                                            "Assign Recommended "
                                                    + pickCount
                                                    + " Captains for Today",
                                            GOLD,
                                            DARK_FG,
                                            12f,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    try {
                                                        for (int i = 0; i < pickCount; i++) {
                                                            String k =
                                                                    playerKey(safeRoster.get(i));
                                                            counts.put(k, counts.optInt(k, 0) + 1);
                                                        }
                                                        sp.edit()
                                                                .putString(
                                                                        KEY_CAPTAINS_JSON,
                                                                        counts.toString())
                                                                .apply();
                                                        rebuild[0].run();
                                                    } catch (Exception ignored) {
                                                    }
                                                }
                                            }));
                        }
                        body.addView(recCard);
                        body.addView(spaceV(activity, 8));

                        LinearLayout listCard = makeCard(activity);
                        listCard.addView(
                                makeLabel(
                                        activity,
                                        "ROSTER CAPTAIN TURN LEDGER",
                                        10.5f,
                                        SKY,
                                        true));
                        listCard.addView(spaceV(activity, 6));
                        for (final GameState.RosterPlayer p : safeRoster) {
                            final String k = playerKey(p);
                            final int cnt = counts.optInt(k, 0);
                            LinearLayout row = new LinearLayout(activity);
                            row.setOrientation(LinearLayout.HORIZONTAL);
                            row.setGravity(Gravity.CENTER_VERTICAL);
                            TextView tv =
                                    makeLabel(
                                            activity,
                                            p.chipLabel(),
                                            12.5f,
                                            Color.WHITE,
                                            true);
                            row.addView(
                                    tv,
                                    new LinearLayout.LayoutParams(
                                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                            row.addView(
                                    makePillBtn(
                                            activity,
                                            "−",
                                            0xFF172234,
                                            Color.WHITE,
                                            13f,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    try {
                                                        counts.put(k, Math.max(0, cnt - 1));
                                                        sp.edit()
                                                                .putString(
                                                                        KEY_CAPTAINS_JSON,
                                                                        counts.toString())
                                                                .apply();
                                                        rebuild[0].run();
                                                    } catch (Exception ignored) {
                                                    }
                                                }
                                            }));
                            row.addView(spaceH(activity, 6));
                            TextView cntTv =
                                    makeLabel(
                                            activity,
                                            cnt + "x",
                                            13f,
                                            cnt > 0 ? EMERALD : 0xFF94A3B8,
                                            true);
                            row.addView(cntTv);
                            row.addView(spaceH(activity, 6));
                            row.addView(
                                    makePillBtn(
                                            activity,
                                            "+1",
                                            EMERALD,
                                            DARK_FG,
                                            12f,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    try {
                                                        counts.put(k, cnt + 1);
                                                        sp.edit()
                                                                .putString(
                                                                        KEY_CAPTAINS_JSON,
                                                                        counts.toString())
                                                                .apply();
                                                        rebuild[0].run();
                                                    } catch (Exception ignored) {
                                                    }
                                                }
                                            }));
                            listCard.addView(row);
                            listCard.addView(spaceV(activity, 6));
                        }
                        body.addView(listCard);
                        body.addView(spaceV(activity, 8));

                        LinearLayout btm = new LinearLayout(activity);
                        btm.setOrientation(LinearLayout.HORIZONTAL);
                        btm.addView(
                                makePillBtn(
                                        activity,
                                        "Share .CSV",
                                        SKY,
                                        DARK_FG,
                                        12f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                StringBuilder sb =
                                                        new StringBuilder(
                                                                "Name,Jersey,Position,CaptainTurns\n");
                                                for (GameState.RosterPlayer p : safeRoster) {
                                                    sb.append(p.name.replace(",", " "))
                                                            .append(",")
                                                            .append(p.jersey)
                                                            .append(",")
                                                            .append(p.position)
                                                            .append(",")
                                                            .append(counts.optInt(playerKey(p), 0))
                                                            .append("\n");
                                                }
                                                shareCsvText(
                                                        activity,
                                                        "Captain Fairness CSV",
                                                        sb.toString());
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        btm.addView(spaceH(activity, 8));
                        btm.addView(
                                makePillBtn(
                                        activity,
                                        "Reset All 0",
                                        0xFF2B161E,
                                        CORAL,
                                        12f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                for (GameState.RosterPlayer p : safeRoster) {
                                                    counts.remove(playerKey(p));
                                                }
                                                sp.edit().remove(KEY_CAPTAINS_JSON).apply();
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
    // 4. JERSEY DUPLICATE & ELIGIBLE-RECEIVER (50-79) CONFLICT AUDITOR
    // =========================================================================
    private static final Set<String> SKILL_POS_SET = new HashSet<>();

    static {
        Collections.addAll(
                SKILL_POS_SET,
                "QB",
                "RB",
                "FB",
                "HB",
                "TB",
                "WR",
                "TE",
                "SLOT",
                "SE",
                "FL",
                "ATH");
    }

    private static String auditNumberMessage(String levelId, String jersey, String pos) {
        if (jersey == null || jersey.trim().isEmpty()) {
            return "WARN: Missing jersey # (required for official scorebook & MPR).";
        }
        int num;
        try {
            num = Integer.parseInt(jersey.trim());
        } catch (Exception e) {
            return "CONFLICT: Non-numeric jersey '" + jersey + "' (must be 0-99).";
        }
        if (num < 0 || num > 99) {
            return "CONFLICT: #" + num + " out of 0-99 legal range.";
        }
        boolean flagMode =
                "youth_flag".equals(levelId)
                        || "olympic_flag".equals(levelId)
                        || "passing_7v7".equals(levelId)
                        || "bayfl_flag".equals(levelId)
                        || "backyard".equals(levelId);
        if (flagMode) return null;
        String cleanPos = pos == null ? "ATH" : pos.trim().toUpperCase(Locale.US);
        if (num >= 50 && num <= 79 && SKILL_POS_SET.contains(cleanPos)) {
            if ("pro_nfl".equals(levelId)) {
                return "NFL REPORT REQUIRED: #"
                        + num
                        + " ("
                        + cleanPos
                        + ") wears 50-79 — must report Eligible to Referee before snap!";
            }
            return "50-79 INELIGIBLE LOCKOUT: #"
                    + num
                    + " at "
                    + cleanPos
                    + " is ineligible by number under NFHS/NCAA/Youth Tackle!";
        }
        return null;
    }

    public static void showJerseyConflictAuditorDialog(
            final Activity activity,
            final GameState game,
            final List<GameState.RosterPlayer> roster) {
        final List<GameState.RosterPlayer> safeRoster =
                roster != null ? roster : Collections.<GameState.RosterPlayer>emptyList();
        FootballRulesEngine.LevelSpec spec =
                FootballRulesEngine.getLevelById(game != null ? game.levelId : "youth_tackle");

        LinearLayout body = new LinearLayout(activity);
        body.setOrientation(LinearLayout.VERTICAL);
        Dialog dlg =
                ProStudioUi.createPixel10Android18Sheet(
                        activity,
                        resolveTheme(activity),
                        "DUPLICATES & 50–79 ELIGIBLE RECEIVER LOCKOUTS",
                        "Jersey Number Conflict Auditor",
                        body);

        Map<String, List<String>> seen = new HashMap<>();
        List<String> alerts = new ArrayList<>();
        for (GameState.RosterPlayer p : safeRoster) {
            if (p.jersey != null && !p.jersey.trim().isEmpty()) {
                String k = p.side + "_" + p.jersey.trim();
                if (!seen.containsKey(k)) seen.put(k, new ArrayList<String>());
                seen.get(k).add(p.name);
            }
            String err =
                    auditNumberMessage(
                            game != null ? game.levelId : "youth_tackle", p.jersey, p.position);
            if (err != null) {
                alerts.add(p.displayTag() + " (" + p.position + "): " + err);
            }
        }
        for (Map.Entry<String, List<String>> e : seen.entrySet()) {
            if (e.getValue().size() > 1) {
                String[] parts = e.getKey().split("_", 2);
                String team =
                        "away".equals(parts[0])
                                ? (game != null ? game.awayName : "Away")
                                : (game != null ? game.homeName : "Home");
                alerts.add(
                        0,
                        "DUPLICATE #"
                                + parts[1]
                                + " on "
                                + team
                                + ": "
                                + e.getValue().toString());
            }
        }

        LinearLayout scanCard = makeCard(activity);
        scanCard.addView(
                makeLabel(
                        activity,
                        "RULEBOOK: "
                                + spec.shortName.toUpperCase(Locale.US)
                                + " • "
                                + safeRoster.size()
                                + " PLAYERS SCANNED",
                        10.5f,
                        GOLD,
                        true));
        scanCard.addView(spaceV(activity, 6));
        if (safeRoster.isEmpty()) {
            scanCard.addView(
                    makeLabel(
                            activity,
                            "0 roster players loaded. Load a roster or test any #Jersey + Position below.",
                            12.5f,
                            0xFF94A3B8,
                            false));
        } else if (alerts.isEmpty()) {
            scanCard.addView(
                    makeLabel(
                            activity,
                            "✓ 0 Conflicts Found — Every loaded jersey is unique and eligible for its listed position!",
                            13f,
                            EMERALD,
                            true));
        } else {
            for (String a : alerts) {
                scanCard.addView(makeLabel(activity, "• " + a, 12.2f, CORAL, true));
                scanCard.addView(spaceV(activity, 5));
            }
        }
        body.addView(scanCard);
        body.addView(spaceV(activity, 10));

        LinearLayout testCard = makeCard(activity);
        testCard.addView(
                makeLabel(
                        activity,
                        "INSTANT #JERSEY + POSITION ELIGIBILITY CHECKER",
                        10.5f,
                        SKY,
                        true));
        testCard.addView(spaceV(activity, 6));
        final EditText etNum = makeInput(activity, "Jersey # (0-99)", "");
        etNum.setInputType(InputType.TYPE_CLASS_NUMBER);
        final EditText etPos = makeInput(activity, "Pos (WR / TE / RB / OL)", "WR");
        LinearLayout r = new LinearLayout(activity);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.addView(
                etNum,
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        r.addView(spaceH(activity, 8));
        r.addView(
                etPos,
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        testCard.addView(r);
        testCard.addView(spaceV(activity, 8));
        final TextView tvOut =
                makeLabel(
                        activity,
                        "Numbers 50–79 are ineligible receivers by number in NFHS, NCAA & Youth Tackle.",
                        12f,
                        0xFF94A3B8,
                        false);
        testCard.addView(
                makePillBtn(
                        activity,
                        "Check Jersey Legality",
                        GOLD,
                        DARK_FG,
                        12.5f,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                String msg =
                                        auditNumberMessage(
                                                game != null ? game.levelId : "youth_tackle",
                                                etNum.getText().toString(),
                                                etPos.getText().toString());
                                if (msg == null) {
                                    tvOut.setTextColor(EMERALD);
                                    tvOut.setText(
                                            "✓ Legal & Eligible Receiver Number in this division.");
                                } else {
                                    tvOut.setTextColor(CORAL);
                                    tvOut.setText(msg);
                                }
                            }
                        }));
        testCard.addView(spaceV(activity, 6));
        testCard.addView(tvOut);
        body.addView(testCard);
        dlg.show();
    }

    // =========================================================================
    // 5. PARENT DIVISION RULES ONE-PAGER .PNG GENERATOR (1080x1350)
    // =========================================================================
    public static void showParentDivisionOnePagerDialog(
            final Activity activity, final GameState game) {
        final List<FootballRulesEngine.LevelSpec> all = FootballRulesEngine.getAllLevels();
        int initIdx = 0;
        if (game != null && game.levelId != null) {
            for (int i = 0; i < all.size(); i++) {
                if (all.get(i).id.equals(game.levelId)) {
                    initIdx = i;
                    break;
                }
            }
        }
        final int[] selIdx = {initIdx};

        final LinearLayout body = new LinearLayout(activity);
        body.setOrientation(LinearLayout.VERTICAL);
        final Dialog dlg =
                ProStudioUi.createPixel10Android18Sheet(
                        activity,
                        resolveTheme(activity),
                        "19 DIVISIONS • 1080×1350 PARENT CHEAT-SHEET",
                        "Parent Division Rules One-Pager",
                        body);

        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        final FootballRulesEngine.LevelSpec spec = all.get(selIdx[0]);

                        HorizontalScrollView hsv = new HorizontalScrollView(activity);
                        hsv.setHorizontalScrollBarEnabled(false);
                        LinearLayout chips = new LinearLayout(activity);
                        chips.setOrientation(LinearLayout.HORIZONTAL);
                        for (int i = 0; i < all.size(); i++) {
                            final int idx = i;
                            boolean active = selIdx[0] == i;
                            chips.addView(
                                    makePillBtn(
                                            activity,
                                            all.get(i).shortName,
                                            active ? GOLD : 0xFF162232,
                                            active ? DARK_FG : Color.WHITE,
                                            11f,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    selIdx[0] = idx;
                                                    rebuild[0].run();
                                                }
                                            }));
                            chips.addView(spaceH(activity, 6));
                        }
                        hsv.addView(chips);
                        body.addView(hsv);
                        body.addView(spaceV(activity, 10));

                        LinearLayout card = makeCard(activity);
                        card.addView(makeLabel(activity, spec.fullName, 15.5f, Color.WHITE, true));
                        card.addView(spaceV(activity, 3));
                        card.addView(makeLabel(activity, spec.subLabel, 12f, SKY, true));
                        card.addView(spaceV(activity, 8));
                        card.addView(
                                makeLabel(
                                        activity,
                                        "• Clock: "
                                                + spec.totalPeriods
                                                + " × "
                                                + spec.periodMinutes
                                                + "m "
                                                + spec.periodType
                                                + "s  |  Field: "
                                                + spec.fieldLength
                                                + " Yds",
                                        12.5f,
                                        EMERALD,
                                        true));
                        card.addView(
                                makeLabel(
                                        activity,
                                        "• Timeouts: "
                                                + spec.timeoutsPerHalf
                                                + "/Half  |  Mercy Clock: "
                                                + (spec.mercyDiff > 0
                                                        ? spec.mercyDiff + "+ Pts"
                                                        : "Standard"),
                                        12.5f,
                                        GOLD,
                                        true));
                        card.addView(spaceV(activity, 6));
                        card.addView(
                                makeLabel(
                                        activity,
                                        "Overtime (" + spec.otTitle + "): " + spec.otSummary,
                                        12f,
                                        0xFFE2E8F0,
                                        false));
                        card.addView(spaceV(activity, 6));
                        int lim = Math.min(4, spec.familyNotes.size());
                        for (int i = 0; i < lim; i++) {
                            card.addView(
                                    makeLabel(
                                            activity,
                                            "• " + spec.familyNotes.get(i),
                                            11.8f,
                                            0xFFCBD5E1,
                                            false));
                            card.addView(spaceV(activity, 4));
                        }
                        body.addView(card);
                        body.addView(spaceV(activity, 10));

                        body.addView(
                                makePillBtn(
                                        activity,
                                        "Share 1080×1350 Parent Rules .PNG",
                                        GOLD,
                                        DARK_FG,
                                        13f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                Bitmap bmp =
                                                        renderParentOnePagerBitmap(
                                                                spec,
                                                                safeParseColor(
                                                                        game != null
                                                                                ? game.homeColorHex
                                                                                : null,
                                                                        GOLD));
                                                saveAndSharePng(
                                                        activity,
                                                        bmp,
                                                        "parent_rules_" + spec.id,
                                                        "Share Parent Division Rules One-Pager");
                                            }
                                        }));
                    }
                };
        rebuild[0].run();
        dlg.show();
    }

    private static Bitmap renderParentOnePagerBitmap(
            FootballRulesEngine.LevelSpec spec, int accent) {
        Bitmap bmp = Bitmap.createBitmap(1080, 1350, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setShader(
                new LinearGradient(
                        0,
                        0,
                        1080,
                        1350,
                        new int[] {0xFF070C14, 0xFF101D30, 0xFF080F1A},
                        null,
                        Shader.TileMode.CLAMP));
        c.drawRect(0, 0, 1080, 1350, p);
        p.setShader(null);

        p.setColor(accent);
        c.drawRoundRect(new RectF(56, 52, 1024, 64), 6, 6, p);

        p.setColor(0xEE132032);
        c.drawRoundRect(new RectF(56, 84, 1024, 280), 34, 34, p);

        Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG);
        tp.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        tp.setColor(GOLD);
        tp.setTextSize(23f);
        c.drawText("FAMILY & PARENT GAMEDAY DIVISION CHEAT-SHEET", 88, 132, tp);

        tp.setColor(Color.WHITE);
        tp.setTextSize(46f);
        String fn = spec.fullName.length() > 34 ? spec.fullName.substring(0, 34) : spec.fullName;
        c.drawText(fn, 88, 194, tp);

        tp.setColor(SKY);
        tp.setTextSize(24f);
        String sub = spec.subLabel.length() > 54 ? spec.subLabel.substring(0, 54) : spec.subLabel;
        c.drawText(sub, 88, 242, tp);

        String[][] boxes = {
            {
                "GAME CLOCK & PERIODS",
                spec.totalPeriods + " × " + spec.periodMinutes + " Min " + spec.periodType + "s"
            },
            {
                "FIELD & FIRST DOWNS",
                spec.fieldLength
                        + "-Yd Field • "
                        + ("midfield".equals(spec.firstDownMode) ? "Midfield 1st" : "10-Yd Chains")
            },
            {"TIMEOUTS PER HALF", spec.timeoutsPerHalf + " Timeouts / Half"},
            {
                "MERCY RUNNING CLOCK",
                spec.mercyDiff > 0 ? (spec.mercyDiff + "+ Pt Lead Running Clock") : "Standard Clock"
            }
        };

        for (int i = 0; i < 4; i++) {
            float x = 56 + (i % 2) * 494f;
            float y = 306 + (i / 2) * 142f;
            p.setColor(0xEB0F1927);
            c.drawRoundRect(new RectF(x, y, x + 474f, y + 124f), 26, 26, p);
            tp.setColor(0xFF94A3B8);
            tp.setTextSize(20f);
            c.drawText(boxes[i][0], x + 28, y + 44, tp);
            tp.setColor(EMERALD);
            tp.setTextSize(26f);
            c.drawText(boxes[i][1], x + 28, y + 88, tp);
        }

        p.setColor(0xEE121D2C);
        c.drawRoundRect(new RectF(56, 604, 1024, 774), 28, 28, p);
        tp.setColor(SKY);
        tp.setTextSize(22f);
        c.drawText("SCORING & EXTRA-POINT (PAT) VALUES", 88, 648, tp);

        StringBuilder patSb = new StringBuilder("Touchdown = 6 Pts");
        for (int i = 0; i < Math.min(3, spec.patChoices.size()); i++) {
            FootballRulesEngine.PatChoice pc = spec.patChoices.get(i);
            if (pc.points > 0) patSb.append("  •  ").append(pc.label);
        }
        Paint bodyP = new Paint(Paint.ANTI_ALIAS_FLAG);
        bodyP.setColor(Color.WHITE);
        bodyP.setTextSize(24f);
        drawWrappedText(c, bodyP, patSb.toString(), 88, 694, 900, 35f, 2);

        p.setColor(0xF0101A28);
        c.drawRoundRect(new RectF(56, 798, 1024, 1260), 32, 32, p);
        tp.setColor(GOLD);
        tp.setTextSize(22f);
        c.drawText("OVERTIME & FAMILY RULEBOOK HIGHLIGHTS", 88, 844, tp);

        int curY =
                drawWrappedText(
                        c,
                        bodyP,
                        spec.otTitle + ": " + spec.otSummary,
                        88,
                        886,
                        900,
                        34f,
                        2);
        curY += 16;
        for (int i = 0; i < Math.min(4, spec.familyNotes.size()); i++) {
            curY =
                    drawWrappedText(
                                    c,
                                    bodyP,
                                    "• " + spec.familyNotes.get(i),
                                    88,
                                    curY,
                                    900,
                                    33f,
                                    2)
                            + 12;
        }

        tp.setColor(0xFF64748B);
        tp.setTextSize(20f);
        c.drawText("Sideline Family • Official Parent Division Cheat-Sheet", 56, 1310, tp);
        return bmp;
    }

    // =========================================================================
    // 6. PRACTICE EFFORT & SPORTSMANSHIP HELMET-STICKER BOARD
    // =========================================================================
    public static void showHelmetStickerBoardDialog(
            final Activity activity, final List<GameState.RosterPlayer> roster) {
        final SharedPreferences sp = activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        JSONObject tmp;
        try {
            tmp = new JSONObject(sp.getString(KEY_STICKERS_JSON, "{}"));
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
                        "EFFORT • TEAMWORK • SPORTSMANSHIP (0 BASELINE)",
                        "Helmet-Sticker Effort Board",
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
                                            "0 roster players loaded. Add youth athletes in Rosters to award practice effort & sportsmanship helmet stickers.",
                                            12.5f,
                                            0xFF94A3B8,
                                            false));
                            body.addView(empty);
                        } else {
                            for (final GameState.RosterPlayer p : safeRoster) {
                                final String k = playerKey(p);
                                JSONObject rec = store.optJSONObject(k);
                                if (rec == null) rec = new JSONObject();
                                final JSONObject pRec = rec;
                                int tot = 0;
                                for (String sk : STICKER_KEYS) tot += pRec.optInt(sk, 0);

                                LinearLayout card = makeCard(activity);
                                LinearLayout hdr = new LinearLayout(activity);
                                hdr.setOrientation(LinearLayout.HORIZONTAL);
                                hdr.addView(
                                        makeLabel(
                                                activity,
                                                p.chipLabel(),
                                                13f,
                                                Color.WHITE,
                                                true),
                                        new LinearLayout.LayoutParams(
                                                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                                hdr.addView(
                                        makeLabel(
                                                activity,
                                                "★ " + tot + " Decals",
                                                12.5f,
                                                GOLD,
                                                true));
                                card.addView(hdr);
                                card.addView(spaceV(activity, 6));

                                for (int i = 0; i < STICKER_KEYS.length; i++) {
                                    final String sk = STICKER_KEYS[i];
                                    final int cur = pRec.optInt(sk, 0);
                                    LinearLayout row = new LinearLayout(activity);
                                    row.setOrientation(LinearLayout.HORIZONTAL);
                                    row.setGravity(Gravity.CENTER_VERTICAL);
                                    row.addView(
                                            makeLabel(
                                                    activity,
                                                    STICKER_NAMES[i],
                                                    11.8f,
                                                    STICKER_COLORS[i],
                                                    true),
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
                                                                pRec.put(sk, Math.max(0, cur - 1));
                                                                store.put(k, pRec);
                                                                sp.edit()
                                                                        .putString(
                                                                                KEY_STICKERS_JSON,
                                                                                store.toString())
                                                                        .apply();
                                                                rebuild[0].run();
                                                            } catch (Exception ignored) {
                                                            }
                                                        }
                                                    }));
                                    row.addView(spaceH(activity, 6));
                                    row.addView(
                                            makeLabel(
                                                    activity,
                                                    String.valueOf(cur),
                                                    12.5f,
                                                    Color.WHITE,
                                                    true));
                                    row.addView(spaceH(activity, 6));
                                    row.addView(
                                            makePillBtn(
                                                    activity,
                                                    "+1",
                                                    STICKER_COLORS[i],
                                                    DARK_FG,
                                                    11.5f,
                                                    new View.OnClickListener() {
                                                        @Override
                                                        public void onClick(View v) {
                                                            try {
                                                                pRec.put(sk, cur + 1);
                                                                store.put(k, pRec);
                                                                sp.edit()
                                                                        .putString(
                                                                                KEY_STICKERS_JSON,
                                                                                store.toString())
                                                                        .apply();
                                                                rebuild[0].run();
                                                            } catch (Exception ignored) {
                                                            }
                                                        }
                                                    }));
                                    card.addView(row);
                                    if (i < STICKER_KEYS.length - 1)
                                        card.addView(spaceV(activity, 4));
                                }
                                body.addView(card);
                                body.addView(spaceV(activity, 8));
                            }
                        }

                        body.addView(
                                makePillBtn(
                                        activity,
                                        "Share Helmet-Sticker Board .CSV",
                                        GOLD,
                                        DARK_FG,
                                        12.5f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                StringBuilder sb =
                                                        new StringBuilder(
                                                                "Player,Jersey,Effort,Teamwork,Sportsmanship,Execution,Total\n");
                                                for (GameState.RosterPlayer p : safeRoster) {
                                                    JSONObject r =
                                                            store.optJSONObject(playerKey(p));
                                                    int e = r != null ? r.optInt("effort", 0) : 0;
                                                    int t = r != null ? r.optInt("teamwork", 0) : 0;
                                                    int s =
                                                            r != null
                                                                    ? r.optInt("sportsmanship", 0)
                                                                    : 0;
                                                    int x =
                                                            r != null
                                                                    ? r.optInt("execution", 0)
                                                                    : 0;
                                                    sb.append(p.name.replace(",", " "))
                                                            .append(",")
                                                            .append(p.jersey)
                                                            .append(",")
                                                            .append(e)
                                                            .append(",")
                                                            .append(t)
                                                            .append(",")
                                                            .append(s)
                                                            .append(",")
                                                            .append(x)
                                                            .append(",")
                                                            .append(e + t + s + x)
                                                            .append("\n");
                                                }
                                                shareCsvText(
                                                        activity,
                                                        "Helmet-Sticker Board CSV",
                                                        sb.toString());
                                            }
                                        }));
                    }
                };
        rebuild[0].run();
        dlg.show();
    }
}
