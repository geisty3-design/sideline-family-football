package com.sidelinefamily.football;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.Dialog;
import android.content.ClipData;
import android.content.ClipboardManager;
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
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Sideline Family — Wave 2 of 10 (v9.2.0):
 * Defensive Coordinator (DC) & Front-7 War Room Suite for Android 18 Google Pixel.
 *
 * Slotted cleanly across Sideline Studio Hub 3 (coaching) & Hub 4 (positions):
 * 1. Opponent Formation Recognition Tagger (Hub 3: starts cleanly at 0 snaps + .CSV)
 * 2. Defensive Call-Sheet Matrix: 6-Box DC Card (Hub 3: auto-highlights live box + 1080x1350 .PNG)
 * 3. Run-Fit & Gap-Integrity Diagrammer (Hub 3: custom Canvas A/B/C/D gap + Force/Alley diagram)
 * 4. Coverage Disguise & Pre-Snap Rotation Animator (Hub 3: ValueAnimator 2-High -> 1-High shells)
 * 5. Missed-Tackle & Explosive-Play (15+ Yd) Leak Tracker (Hub 4: starts cleanly at 0 + .CSV)
 * 6. Third-Down "Get Off The Field" Stop Tracker & Grade (Hub 4: starts cleanly at 0/0)
 */
public final class Wave29DcWarRoomSuite {

    private static final String PREFS_NAME = "sideline_v92_wave29_dc_warroom_v1";
    private static final String KEY_FORMATIONS_JSON = "dc_formations_json";
    private static final String KEY_DC_6BOX_JSON = "dc_6box_matrix_json";
    private static final String KEY_LEAKS_JSON = "dc_leaks_json";
    private static final String KEY_3RDDOWN_JSON = "dc_3rddown_json";

    private static final int GOLD = 0xFFFCC934;
    private static final int GOLD_DARK_FG = 0xFF10161E;
    private static final int EMERALD = 0xFF50E39A;
    private static final int CRIMSON = 0xFFFF5C6C;
    private static final int SKY = 0xFF38BDF8;
    private static final int DEEP_SURFACE = 0xFF070B10;

    private static final String[] FORMATIONS = {
        "Trips (3x1)",
        "Doubles (2x2)",
        "Empty (3x2)",
        "I-Form / Pro",
        "Wing-T / Double-Wing",
        "Heavy / Goal-Line"
    };

    private static final String[][] DEFAULT_DC_6BOX = {
        {"1st_10", "1ST & 10 BASE", "4-2-5 Over", "Base 4-Man Rush", "Cover 4 Quarters"},
        {"2nd_short", "2ND & SHORT (1-3)", "4-3 Under Pinch", "Will Run-Through", "Cover 3 Sky"},
        {"3rd_long", "3RD & LONG (7+)", "Nickel Mint / Sub", "Sim Creeper / Twist", "2-Man / Tampa 2"},
        {"red_zone", "RED ZONE (INSIDE 20)", "4-2-5 Tight", "Sam Edge Fire", "Cover 1 Robber"},
        {"goal_line", "GOAL LINE (INSIDE 5)", "5-3 Bear / 6-2", "All-Gap Pinch", "Cover 0 Inside"},
        {"two_min", "2-MINUTE HURRY-UP", "Nickel Even", "Contain Spy Rush", "2-High -> Cov 3"}
    };

    private Wave29DcWarRoomSuite() {}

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
    // 1. OPPONENT FORMATION RECOGNITION TAGGER (STARTS AT 0 SNAPS + .CSV)
    // =========================================================================
    public static void showOpponentFormationTaggerSheet(
            final Activity activity, final UiTheme theme, final GameState game) {
        final SharedPreferences sp =
                activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        LinearLayout body = new LinearLayout(activity);
        body.setOrientation(LinearLayout.VERTICAL);
        final Dialog dlg =
                createSheetDialog(
                        activity,
                        "3. COACHING, PLAYBOOK & SUBSTITUTIONS",
                        "Opponent Formation Tagger",
                        body);

        final int[] selForm = {0};
        final int[] selDown = {Math.min(4, Math.max(1, game.down))};

        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();

                        JSONArray arr;
                        try {
                            arr = new JSONArray(sp.getString(KEY_FORMATIONS_JSON, "[]"));
                        } catch (Exception e) {
                            arr = new JSONArray();
                        }
                        final JSONArray finalArr = arr;

                        LinearLayout top = makeCard(activity, 0xFF101926, 0x38FCC934);
                        top.addView(
                                makeLabel(
                                        activity,
                                        "1. PICK OPPONENT FORMATION & LOG RUN / PASS",
                                        10.5f,
                                        GOLD,
                                        true));
                        top.addView(spaceV(activity, 6));

                        for (int i = 0; i < FORMATIONS.length; i += 2) {
                            LinearLayout r = new LinearLayout(activity);
                            r.setOrientation(LinearLayout.HORIZONTAL);
                            for (int j = 0; j < 2; j++) {
                                final int fIdx = i + j;
                                boolean active = selForm[0] == fIdx;
                                r.addView(
                                        makePillBtn(
                                                activity,
                                                FORMATIONS[fIdx],
                                                active ? GOLD : 0xFF162232,
                                                active ? GOLD_DARK_FG : Color.WHITE,
                                                11.2f,
                                                new View.OnClickListener() {
                                                    @Override
                                                    public void onClick(View v) {
                                                        selForm[0] = fIdx;
                                                        rebuild[0].run();
                                                    }
                                                }),
                                        new LinearLayout.LayoutParams(
                                                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                                if (j == 0) r.addView(spaceH(activity, 6));
                            }
                            top.addView(r);
                            if (i + 2 < FORMATIONS.length) top.addView(spaceV(activity, 5));
                        }

                        top.addView(spaceV(activity, 8));
                        LinearLayout dnRow = new LinearLayout(activity);
                        dnRow.setOrientation(LinearLayout.HORIZONTAL);
                        for (int d = 1; d <= 4; d++) {
                            final int pickD = d;
                            boolean sel = selDown[0] == d;
                            dnRow.addView(
                                    makePillBtn(
                                            activity,
                                            "Down " + d,
                                            sel ? SKY : 0xFF162232,
                                            sel ? GOLD_DARK_FG : Color.WHITE,
                                            11.0f,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    selDown[0] = pickD;
                                                    rebuild[0].run();
                                                }
                                            }),
                                    new LinearLayout.LayoutParams(
                                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                            if (d < 4) dnRow.addView(spaceH(activity, 5));
                        }
                        top.addView(dnRow);
                        top.addView(spaceV(activity, 8));

                        LinearLayout logRow = new LinearLayout(activity);
                        logRow.setOrientation(LinearLayout.HORIZONTAL);
                        logRow.addView(
                                makePillBtn(
                                        activity,
                                        "+ Log RUN",
                                        EMERALD,
                                        GOLD_DARK_FG,
                                        12.5f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                try {
                                                    JSONObject o = new JSONObject();
                                                    o.put("formation", FORMATIONS[selForm[0]]);
                                                    o.put("down", selDown[0]);
                                                    o.put("call", "Run");
                                                    o.put("period", game.period);
                                                    finalArr.put(o);
                                                    sp.edit()
                                                            .putString(
                                                                    KEY_FORMATIONS_JSON,
                                                                    finalArr.toString())
                                                            .apply();
                                                    rebuild[0].run();
                                                } catch (Exception ignored) {
                                                }
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        logRow.addView(spaceH(activity, 8));
                        logRow.addView(
                                makePillBtn(
                                        activity,
                                        "+ Log PASS",
                                        SKY,
                                        GOLD_DARK_FG,
                                        12.5f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                try {
                                                    JSONObject o = new JSONObject();
                                                    o.put("formation", FORMATIONS[selForm[0]]);
                                                    o.put("down", selDown[0]);
                                                    o.put("call", "Pass");
                                                    o.put("period", game.period);
                                                    finalArr.put(o);
                                                    sp.edit()
                                                            .putString(
                                                                    KEY_FORMATIONS_JSON,
                                                                    finalArr.toString())
                                                            .apply();
                                                    rebuild[0].run();
                                                } catch (Exception ignored) {
                                                }
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        top.addView(logRow);
                        body.addView(top);
                        body.addView(spaceV(activity, 10));

                        LinearLayout tendCard = makeCard(activity, 0xFF0E1722, 0x33FFFFFF);
                        tendCard.addView(
                                makeLabel(
                                        activity,
                                        "LIVE RUN / PASS TENDENCIES ("
                                                + finalArr.length()
                                                + " SNAPS)",
                                        10.5f,
                                        GOLD,
                                        true));
                        tendCard.addView(spaceV(activity, 6));

                        if (finalArr.length() == 0) {
                            tendCard.addView(
                                    makeLabel(
                                            activity,
                                            "0 opponent snaps logged yet — starts clean with zero artificial numbers.",
                                            11.8f,
                                            0xFF9FB2C8,
                                            false));
                        } else {
                            for (String fm : FORMATIONS) {
                                int runs = 0;
                                int passes = 0;
                                for (int i = 0; i < finalArr.length(); i++) {
                                    JSONObject o = finalArr.optJSONObject(i);
                                    if (o == null || !fm.equals(o.optString("formation"))) continue;
                                    if ("Run".equals(o.optString("call"))) runs++;
                                    else passes++;
                                }
                                int tot = runs + passes;
                                if (tot == 0) continue;
                                int runPct = Math.round((runs * 100f) / tot);
                                int passPct = 100 - runPct;
                                tendCard.addView(
                                        makeLabel(
                                                activity,
                                                fm
                                                        + " ("
                                                        + tot
                                                        + ")  —  Run "
                                                        + runPct
                                                        + "% ("
                                                        + runs
                                                        + ")  •  Pass "
                                                        + passPct
                                                        + "% ("
                                                        + passes
                                                        + ")",
                                                12.0f,
                                                Color.WHITE,
                                                true));
                                tendCard.addView(spaceV(activity, 5));
                            }
                            tendCard.addView(spaceV(activity, 8));
                            LinearLayout actRow = new LinearLayout(activity);
                            actRow.setOrientation(LinearLayout.HORIZONTAL);
                            actRow.addView(
                                    makePillBtn(
                                            activity,
                                            "Export Tendencies .CSV",
                                            0xFF172838,
                                            SKY,
                                            11.5f,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    StringBuilder sb = new StringBuilder();
                                                    sb.append(
                                                            "Snap,Period,Down,Formation,PlayType\n");
                                                    for (int i = 0; i < finalArr.length(); i++) {
                                                        JSONObject o = finalArr.optJSONObject(i);
                                                        if (o == null) continue;
                                                        sb.append(i + 1)
                                                                .append(",")
                                                                .append(o.optInt("period", 1))
                                                                .append(",")
                                                                .append(o.optInt("down", 1))
                                                                .append(",")
                                                                .append(
                                                                        csvEscape(
                                                                                o.optString(
                                                                                        "formation")))
                                                                .append(",")
                                                                .append(
                                                                        csvEscape(
                                                                                o.optString(
                                                                                        "call")))
                                                                .append("\n");
                                                    }
                                                    shareOrCopyCsv(
                                                            activity,
                                                            "DC Formation Tendencies",
                                                            sb.toString());
                                                }
                                            }),
                                    new LinearLayout.LayoutParams(
                                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.3f));
                            actRow.addView(spaceH(activity, 8));
                            actRow.addView(
                                    makePillBtn(
                                            activity,
                                            "Reset (0)",
                                            0xFF2E151C,
                                            CRIMSON,
                                            11.5f,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    sp.edit()
                                                            .putString(KEY_FORMATIONS_JSON, "[]")
                                                            .apply();
                                                    rebuild[0].run();
                                                }
                                            }),
                                    new LinearLayout.LayoutParams(
                                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.8f));
                            tendCard.addView(actRow);
                        }
                        body.addView(tendCard);
                    }
                };

        rebuild[0].run();
        dlg.show();
    }

    // =========================================================================
    // 2. DEFENSIVE CALL-SHEET MATRIX (6-BOX DC CARD + LIVE HIGHLIGHT + .PNG)
    // =========================================================================
    private static String resolveLiveDcBoxId(GameState game) {
        int fl = Math.max(40, game.fieldLength);
        String defSide = "home".equals(game.possession) ? "away" : "home";
        int distToDefGoal = "away".equals(defSide) ? game.ballOn : (fl - game.ballOn);
        int totalP = Math.max(2, game.totalPeriods);
        if (distToDefGoal <= 5) return "goal_line";
        if (distToDefGoal <= (fl <= 60 ? 10 : 20)) return "red_zone";
        if ((game.period == (totalP / 2) || game.period == totalP) && game.clockSeconds <= 120) {
            return "two_min";
        }
        if (game.down >= 3 && game.yardsToGo >= 7) return "3rd_long";
        if (game.down == 2 && game.yardsToGo <= 3) return "2nd_short";
        return "1st_10";
    }

    private static JSONArray loadDc6Boxes(SharedPreferences sp) {
        try {
            JSONArray arr = new JSONArray(sp.getString(KEY_DC_6BOX_JSON, ""));
            if (arr.length() == 6) return arr;
        } catch (Exception ignored) {
        }
        JSONArray out = new JSONArray();
        try {
            for (String[] r : DEFAULT_DC_6BOX) {
                JSONObject o = new JSONObject();
                o.put("id", r[0]);
                o.put("title", r[1]);
                o.put("front", r[2]);
                o.put("blitz", r[3]);
                o.put("shell", r[4]);
                out.put(o);
            }
        } catch (Exception ignored) {
        }
        return out;
    }

    private static Bitmap renderDc6BoxPng(GameState game, JSONArray boxes, String liveId) {
        Bitmap bmp = Bitmap.createBitmap(1080, 1350, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        c.drawColor(0xFF070B10);

        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(0xFF111D2D);
        c.drawRect(40, 40, 1040, 175, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(3f);
        p.setColor(GOLD);
        c.drawRect(40, 40, 1040, 175, p);

        Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG);
        tp.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        tp.setColor(GOLD);
        tp.setTextSize(25f);
        c.drawText("SIDELINE FAMILY • DEFENSIVE COORDINATOR 6-BOX CALL MATRIX", 70, 92, tp);
        tp.setColor(Color.WHITE);
        tp.setTextSize(36f);
        c.drawText(game.awayName + " vs " + game.homeName, 70, 144, tp);

        for (int i = 0; i < boxes.length() && i < 6; i++) {
            JSONObject bx = boxes.optJSONObject(i);
            if (bx == null) continue;
            int col = i % 2;
            int row = i / 2;
            float x = 40 + col * 510;
            float y = 210 + row * 365;
            boolean isLive = liveId.equals(bx.optString("id"));

            p.setStyle(Paint.Style.FILL);
            p.setColor(isLive ? 0xFF132A22 : 0xFF0F1824);
            c.drawRect(x, y, x + 490, y + 340, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(isLive ? 4f : 2f);
            p.setColor(isLive ? EMERALD : 0xFF334155);
            c.drawRect(x, y, x + 490, y + 340, p);

            tp.setColor(isLive ? EMERALD : GOLD);
            tp.setTextSize(24f);
            c.drawText(
                    bx.optString("title") + (isLive ? "  ★ LIVE" : ""), x + 26, y + 48, tp);

            tp.setColor(0xFF94A3B8);
            tp.setTextSize(18f);
            c.drawText("BASE FRONT:", x + 26, y + 105, tp);
            tp.setColor(Color.WHITE);
            tp.setTextSize(28f);
            c.drawText(bx.optString("front"), x + 26, y + 140, tp);

            tp.setColor(0xFF94A3B8);
            tp.setTextSize(18f);
            c.drawText("PRESSURE / STUNT:", x + 26, y + 195, tp);
            tp.setColor(SKY);
            tp.setTextSize(26f);
            c.drawText(bx.optString("blitz"), x + 26, y + 230, tp);

            tp.setColor(0xFF94A3B8);
            tp.setTextSize(18f);
            c.drawText("COVERAGE SHELL:", x + 26, y + 282, tp);
            tp.setColor(EMERALD);
            tp.setTextSize(26f);
            c.drawText(bx.optString("shell"), x + 26, y + 317, tp);
        }
        return bmp;
    }

    public static void showDc6BoxCallMatrixSheet(
            final Activity activity, final UiTheme theme, final GameState game) {
        final SharedPreferences sp =
                activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        LinearLayout body = new LinearLayout(activity);
        body.setOrientation(LinearLayout.VERTICAL);
        final Dialog dlg =
                createSheetDialog(
                        activity,
                        "3. COACHING, PLAYBOOK & SUBSTITUTIONS",
                        "DC 6-Box Defensive Call Matrix",
                        body);

        final JSONArray boxes = loadDc6Boxes(sp);
        final String liveId = resolveLiveDcBoxId(game);
        final EditText[][] inputs = new EditText[6][3];

        for (int i = 0; i < 6; i++) {
            JSONObject bx = boxes.optJSONObject(i);
            if (bx == null) continue;
            boolean isLive = liveId.equals(bx.optString("id"));
            LinearLayout card =
                    makeCard(
                            activity,
                            isLive ? 0xFF132A22 : 0xFF0F1824,
                            isLive ? EMERALD : 0x33FFFFFF);
            card.addView(
                    makeLabel(
                            activity,
                            bx.optString("title") + (isLive ? "  •  ★ LIVE SITUATION" : ""),
                            11.5f,
                            isLive ? EMERALD : GOLD,
                            true));
            card.addView(spaceV(activity, 5));
            inputs[i][0] =
                    makeInput(
                            activity,
                            "Base Front",
                            bx.optString("front"),
                            InputType.TYPE_CLASS_TEXT);
            inputs[i][1] =
                    makeInput(
                            activity,
                            "Pressure / Stunt",
                            bx.optString("blitz"),
                            InputType.TYPE_CLASS_TEXT);
            inputs[i][2] =
                    makeInput(
                            activity,
                            "Coverage Shell",
                            bx.optString("shell"),
                            InputType.TYPE_CLASS_TEXT);
            card.addView(inputs[i][0]);
            card.addView(spaceV(activity, 4));
            card.addView(inputs[i][1]);
            card.addView(spaceV(activity, 4));
            card.addView(inputs[i][2]);
            body.addView(card);
            body.addView(spaceV(activity, 8));
        }

        LinearLayout btnRow = new LinearLayout(activity);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);
        btnRow.addView(
                makePillBtn(
                        activity,
                        "Save Edits",
                        0xFF182536,
                        Color.WHITE,
                        12.0f,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                try {
                                    for (int i = 0; i < 6; i++) {
                                        JSONObject bx = boxes.getJSONObject(i);
                                        bx.put(
                                                "front",
                                                inputs[i][0].getText().toString().trim());
                                        bx.put(
                                                "blitz",
                                                inputs[i][1].getText().toString().trim());
                                        bx.put(
                                                "shell",
                                                inputs[i][2].getText().toString().trim());
                                    }
                                    sp.edit()
                                            .putString(KEY_DC_6BOX_JSON, boxes.toString())
                                            .apply();
                                    Toast.makeText(
                                                    activity,
                                                    "Saved DC 6-Box Call Matrix!",
                                                    Toast.LENGTH_SHORT)
                                            .show();
                                } catch (Exception ignored) {
                                }
                            }
                        }),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        btnRow.addView(spaceH(activity, 8));
        btnRow.addView(
                makePillBtn(
                        activity,
                        "Export 1080×1350 .PNG",
                        GOLD,
                        GOLD_DARK_FG,
                        12.5f,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                try {
                                    for (int i = 0; i < 6; i++) {
                                        JSONObject bx = boxes.getJSONObject(i);
                                        bx.put(
                                                "front",
                                                inputs[i][0].getText().toString().trim());
                                        bx.put(
                                                "blitz",
                                                inputs[i][1].getText().toString().trim());
                                        bx.put(
                                                "shell",
                                                inputs[i][2].getText().toString().trim());
                                    }
                                    sp.edit()
                                            .putString(KEY_DC_6BOX_JSON, boxes.toString())
                                            .apply();
                                    Bitmap bmp = renderDc6BoxPng(game, boxes, liveId);
                                    saveAndShareBitmapPng(
                                            activity,
                                            bmp,
                                            "dc_6box_matrix",
                                            "Share DC 6-Box Call Matrix");
                                } catch (Exception ignored) {
                                }
                            }
                        }),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.4f));
        body.addView(btnRow);
        dlg.show();
    }

    // =========================================================================
    // 3. RUN-FIT & GAP-INTEGRITY DIAGRAMMER (CUSTOM ANDROID CANVAS)
    // =========================================================================
    private static final String[] FRONT_NAMES = {
        "4-2-5 Nickel Over",
        "4-3 Base Under",
        "3-4 Tite (4i-0-4i)",
        "5-3 Youth Bear",
        "3-3-5 Stack Fit"
    };

    private static final String[] FRONT_NOTES = {
        "3-Tech strong B-gap, Nose weak A-gap, Mike strong A, Will weak B, Nickel D-Force, Safeties Alley.",
        "Sam sets strong D-edge, 3-Tech & Nose control A/B, Mike & Will scrape clean inside-out.",
        "Eliminates Inside Zone B-gaps with dual 4i tackles & 0-Nose; OLBs set hard D-gap force edges.",
        "Covers Center & both Guards + Tackles immediately to choke Youth Wing-T / Wedge runs.",
        "Stacked LBs hide A/B/C gap slants until snap; dual overhang safeties trigger fast into D-alley."
    };

    // Each defender: {x, y, gapX, colorType (0=Primary Gap Emerald, 1=Force Crimson, 2=Alley Sky)}
    private static final float[][][] FRONT_COORDS = {
        {
            {0.28f, 0.48f, 0.28f, 0}, {0.44f, 0.48f, 0.46f, 0}, {0.58f, 0.48f, 0.58f, 0},
            {0.70f, 0.48f, 0.66f, 0}, {0.40f, 0.34f, 0.38f, 0}, {0.53f, 0.34f, 0.52f, 0},
            {0.77f, 0.38f, 0.77f, 1}, {0.34f, 0.19f, 0.22f, 2}, {0.68f, 0.19f, 0.82f, 2}
        },
        {
            {0.30f, 0.48f, 0.28f, 0}, {0.42f, 0.48f, 0.40f, 0}, {0.54f, 0.48f, 0.53f, 0},
            {0.66f, 0.48f, 0.64f, 0}, {0.76f, 0.46f, 0.76f, 1}, {0.50f, 0.34f, 0.47f, 0},
            {0.36f, 0.34f, 0.59f, 0}, {0.48f, 0.18f, 0.83f, 2}
        },
        {
            {0.26f, 0.46f, 0.25f, 1}, {0.41f, 0.48f, 0.40f, 0}, {0.50f, 0.48f, 0.50f, 0},
            {0.59f, 0.48f, 0.60f, 0}, {0.74f, 0.46f, 0.75f, 1}, {0.43f, 0.33f, 0.33f, 0},
            {0.57f, 0.33f, 0.67f, 0}
        },
        {
            {0.27f, 0.48f, 0.24f, 1}, {0.41f, 0.48f, 0.40f, 0}, {0.50f, 0.48f, 0.50f, 0},
            {0.59f, 0.48f, 0.60f, 0}, {0.73f, 0.48f, 0.76f, 1}, {0.35f, 0.33f, 0.33f, 0},
            {0.50f, 0.32f, 0.47f, 0}, {0.65f, 0.33f, 0.67f, 0}
        },
        {
            {0.38f, 0.48f, 0.33f, 0}, {0.50f, 0.48f, 0.47f, 0}, {0.62f, 0.48f, 0.67f, 0},
            {0.38f, 0.34f, 0.40f, 0}, {0.50f, 0.34f, 0.53f, 0}, {0.62f, 0.34f, 0.60f, 0},
            {0.77f, 0.37f, 0.78f, 1}, {0.23f, 0.37f, 0.22f, 1}
        }
    };

    private static final String[][] FRONT_LABELS = {
        {"DE", "NT", "3T", "DE", "W", "M", "NI", "FS", "SS"},
        {"DE", "3T", "1T", "DE", "SAM", "M", "W", "FS"},
        {"OLB", "4i", "0N", "4i", "JCK", "W", "M"},
        {"DE", "3T", "0N", "3T", "DE", "W", "M", "S"},
        {"DE", "NT", "DE", "W", "M", "S", "SPR", "BND"}
    };

    private static final class RunFitCanvasView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint dashPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private int schemeIdx = 0;

        RunFitCanvasView(Context ctx) {
            super(ctx);
            dashPaint.setStyle(Paint.Style.STROKE);
            dashPaint.setStrokeWidth(dp(ctx, 1.5f));
            dashPaint.setColor(0x77FFFFFF);
            dashPaint.setPathEffect(new DashPathEffect(new float[] {12f, 8f}, 0f));
            textPaint.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
            textPaint.setTextAlign(Paint.Align.CENTER);
        }

        void setSchemeIdx(int idx) {
            this.schemeIdx = idx;
            invalidate();
        }

        @Override
        protected void onMeasure(int wSpec, int hSpec) {
            int w = MeasureSpec.getSize(wSpec);
            if (w <= 0) w = dp(getContext(), 320);
            int h = dp(getContext(), 195);
            setMeasuredDimension(w, resolveSize(h, hSpec));
        }

        @Override
        protected void onDraw(Canvas canvas) {
            int w = getWidth();
            int h = getHeight();
            canvas.drawColor(0xFF123D24);

            float losY = h * 0.60f;
            canvas.drawLine(dp(getContext(), 12), losY, w - dp(getContext(), 12), losY, dashPaint);

            float[] olX = {0.36f, 0.43f, 0.50f, 0.57f, 0.64f, 0.71f};
            String[] olLbl = {"LT", "LG", "C", "RG", "RT", "TE"};
            float rad = dp(getContext(), 11.5f);
            textPaint.setTextSize(dp(getContext(), 9.5f));

            for (int i = 0; i < olX.length; i++) {
                float cx = olX[i] * w;
                float cy = h * 0.68f;
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(0xFF1E293B);
                canvas.drawCircle(cx, cy, rad, paint);
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(dp(getContext(), 1.6f));
                paint.setColor(0xFFCBD5E1);
                canvas.drawCircle(cx, cy, rad, paint);
                textPaint.setColor(Color.WHITE);
                canvas.drawText(olLbl[i], cx, cy + dp(getContext(), 3.2f), textPaint);
            }

            float[] gapX = {0.25f, 0.33f, 0.40f, 0.465f, 0.535f, 0.60f, 0.675f, 0.76f};
            String[] gapL = {"D", "C", "B", "A", "A", "B", "C", "D"};
            textPaint.setColor(GOLD);
            for (int g = 0; g < gapX.length; g++) {
                canvas.drawText(gapL[g], gapX[g] * w, losY + dp(getContext(), 4f), textPaint);
            }

            float[][] defs = FRONT_COORDS[schemeIdx];
            String[] lbls = FRONT_LABELS[schemeIdx];
            for (int i = 0; i < defs.length; i++) {
                float sx = defs[i][0] * w;
                float sy = defs[i][1] * h;
                float tx = defs[i][2] * w;
                float ty = losY - dp(getContext(), 6f);
                int cType = Math.round(defs[i][3]);
                int col = cType == 1 ? CRIMSON : (cType == 2 ? SKY : EMERALD);

                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(dp(getContext(), 2.2f));
                paint.setColor(col);
                canvas.drawLine(sx, sy + rad, tx, ty, paint);

                paint.setStyle(Paint.Style.FILL);
                paint.setColor(0xFF09131D);
                canvas.drawCircle(sx, sy, rad, paint);
                paint.setStyle(Paint.Style.STROKE);
                paint.setColor(col);
                canvas.drawCircle(sx, sy, rad, paint);

                textPaint.setColor(Color.WHITE);
                canvas.drawText(lbls[i], sx, sy + dp(getContext(), 3.2f), textPaint);
            }
        }
    }

    public static void showRunFitGapDiagrammerSheet(
            final Activity activity, final UiTheme theme, final GameState game) {
        LinearLayout body = new LinearLayout(activity);
        body.setOrientation(LinearLayout.VERTICAL);
        final Dialog dlg =
                createSheetDialog(
                        activity,
                        "3. COACHING, PLAYBOOK & SUBSTITUTIONS",
                        "Run-Fit & Gap-Integrity Diagrammer",
                        body);

        final int[] activeIdx = {0};
        final RunFitCanvasView canvasView = new RunFitCanvasView(activity);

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
                        for (int i = 0; i < FRONT_NAMES.length; i++) {
                            final int pick = i;
                            boolean sel = activeIdx[0] == i;
                            row.addView(
                                    makePillBtn(
                                            activity,
                                            FRONT_NAMES[i],
                                            sel ? GOLD : 0xFF162232,
                                            sel ? GOLD_DARK_FG : Color.WHITE,
                                            11.2f,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    activeIdx[0] = pick;
                                                    canvasView.setSchemeIdx(pick);
                                                    rebuild[0].run();
                                                }
                                            }));
                            if (i < FRONT_NAMES.length - 1) row.addView(spaceH(activity, 6));
                        }
                        hsv.addView(row);
                        body.addView(hsv);
                        body.addView(spaceV(activity, 8));

                        if (canvasView.getParent() != null) {
                            ((ViewGroup) canvasView.getParent()).removeView(canvasView);
                        }
                        body.addView(canvasView);
                        body.addView(spaceV(activity, 8));

                        LinearLayout noteCard = makeCard(activity, 0xFF101926, 0x33FFFFFF);
                        noteCard.addView(
                                makeLabel(
                                        activity,
                                        "COACHING FIT KEY — " + FRONT_NAMES[activeIdx[0]],
                                        11.0f,
                                        EMERALD,
                                        true));
                        noteCard.addView(spaceV(activity, 3));
                        noteCard.addView(
                                makeLabel(
                                        activity,
                                        FRONT_NOTES[activeIdx[0]],
                                        12.0f,
                                        0xFFD5E1EF,
                                        false));
                        noteCard.addView(spaceV(activity, 5));
                        noteCard.addView(
                                makeLabel(
                                        activity,
                                        "Green = Primary A/B/C Gap  •  Red = Box / Force Edge  •  Blue = Alley Fill",
                                        10.8f,
                                        GOLD,
                                        true));
                        body.addView(noteCard);
                    }
                };

        rebuild[0].run();
        dlg.show();
    }

    // =========================================================================
    // 4. COVERAGE DISGUISE & PRE-SNAP ROTATION ANIMATOR (VALUEANIMATOR CANVAS)
    // =========================================================================
    private static final String[] SHELL_NAMES = {
        "2-High -> Cover 3 Sky Buzz",
        "2-High -> Cover 1 Robber",
        "1-High -> Tampa 2 Invert",
        "7v7 / Flag Quarters Match"
    };

    private static final String[] SHELL_NOTES = {
        "Shows symmetrical 2-High pre-snap; at snap SS rotates hard into strong Curl/Flat while FS spins to middle 1/3.",
        "Baits RPO/Slant/Crosser with 2-High look; SS drops into low-hole Robber window at 8 yds to jump in-breakers.",
        "Looks like single-high Cover 1/3 pre-snap; walked-up Nickel bails to Deep Half while Mike runs deep middle pole!",
        "4-across match shell: outside CBs lock #1 vertical; safeties rob #1 under if #2 releases flat."
    };

    // {x0, y0, x1, y1, colorIdx (0=Sky, 1=Gold, 2=Crimson, 3=Emerald)}
    private static final float[][][] SHELL_NODES = {
        {
            {0.14f, 0.56f, 0.12f, 0.24f, 0}, {0.86f, 0.56f, 0.88f, 0.24f, 0},
            {0.36f, 0.24f, 0.50f, 0.18f, 1}, {0.64f, 0.24f, 0.74f, 0.48f, 2},
            {0.38f, 0.54f, 0.28f, 0.48f, 3}, {0.52f, 0.54f, 0.50f, 0.46f, 3},
            {0.72f, 0.55f, 0.62f, 0.46f, 3}
        },
        {
            {0.14f, 0.58f, 0.15f, 0.42f, 0}, {0.86f, 0.58f, 0.85f, 0.42f, 0},
            {0.36f, 0.24f, 0.50f, 0.16f, 1}, {0.64f, 0.24f, 0.52f, 0.44f, 2},
            {0.40f, 0.56f, 0.33f, 0.50f, 3}, {0.54f, 0.56f, 0.66f, 0.48f, 3}
        },
        {
            {0.14f, 0.55f, 0.13f, 0.48f, 3}, {0.86f, 0.55f, 0.87f, 0.48f, 3},
            {0.50f, 0.20f, 0.30f, 0.20f, 1}, {0.70f, 0.50f, 0.72f, 0.20f, 2},
            {0.50f, 0.54f, 0.50f, 0.28f, 0}, {0.38f, 0.54f, 0.35f, 0.48f, 3}
        },
        {
            {0.15f, 0.50f, 0.15f, 0.25f, 0}, {0.85f, 0.50f, 0.85f, 0.25f, 0},
            {0.37f, 0.28f, 0.35f, 0.24f, 1}, {0.63f, 0.28f, 0.65f, 0.24f, 1},
            {0.70f, 0.54f, 0.76f, 0.46f, 3}, {0.50f, 0.54f, 0.48f, 0.46f, 3}
        }
    };

    private static final String[][] SHELL_LABELS = {
        {"CB", "CB", "FS", "SS", "W", "M", "NI"},
        {"CB", "CB", "FS", "SS", "W", "M"},
        {"CB", "CB", "FS", "NI", "M", "W"},
        {"CB", "CB", "FS", "SS", "STR", "M"}
    };

    private static final class DisguiseCanvasView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint dashPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private int shellIdx = 0;
        private float progress = 0f;

        DisguiseCanvasView(Context ctx) {
            super(ctx);
            dashPaint.setStyle(Paint.Style.STROKE);
            dashPaint.setStrokeWidth(dp(ctx, 1.4f));
            dashPaint.setColor(0x55FFFFFF);
            dashPaint.setPathEffect(new DashPathEffect(new float[] {10f, 8f}, 0f));
            textPaint.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
            textPaint.setTextAlign(Paint.Align.CENTER);
        }

        void setShellAndProgress(int idx, float t) {
            this.shellIdx = idx;
            this.progress = t;
            invalidate();
        }

        @Override
        protected void onMeasure(int wSpec, int hSpec) {
            int w = MeasureSpec.getSize(wSpec);
            if (w <= 0) w = dp(getContext(), 320);
            setMeasuredDimension(w, resolveSize(dp(getContext(), 190), hSpec));
        }

        @Override
        protected void onDraw(Canvas canvas) {
            int w = getWidth();
            int h = getHeight();
            canvas.drawColor(0xFF0E2D1D);

            float losY = h * 0.74f;
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(dp(getContext(), 1.8f));
            paint.setColor(0x99FCC934);
            canvas.drawLine(dp(getContext(), 12), losY, w - dp(getContext(), 12), losY, paint);

            float[][] nodes = SHELL_NODES[shellIdx];
            String[] lbls = SHELL_LABELS[shellIdx];
            float rad = dp(getContext(), 11.5f);
            textPaint.setTextSize(dp(getContext(), 9.5f));
            int[] palette = {SKY, GOLD, CRIMSON, EMERALD};

            for (int i = 0; i < nodes.length; i++) {
                float sx = nodes[i][0] * w;
                float sy = nodes[i][1] * h;
                float ex = nodes[i][2] * w;
                float ey = nodes[i][3] * h;
                float cx = sx + (ex - sx) * progress;
                float cy = sy + (ey - sy) * progress;
                int col = palette[Math.round(nodes[i][4]) % palette.length];

                canvas.drawLine(sx, sy, ex, ey, dashPaint);
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(0xFF09131D);
                canvas.drawCircle(cx, cy, rad, paint);
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(dp(getContext(), 2.2f));
                paint.setColor(col);
                canvas.drawCircle(cx, cy, rad, paint);
                textPaint.setColor(Color.WHITE);
                canvas.drawText(lbls[i], cx, cy + dp(getContext(), 3.2f), textPaint);
            }
        }
    }

    public static void showCoverageDisguiseAnimatorSheet(
            final Activity activity, final UiTheme theme) {
        LinearLayout body = new LinearLayout(activity);
        body.setOrientation(LinearLayout.VERTICAL);
        final Dialog dlg =
                createSheetDialog(
                        activity,
                        "3. COACHING, PLAYBOOK & SUBSTITUTIONS",
                        "Coverage Disguise & Rotation Animator",
                        body);

        final int[] activeIdx = {0};
        final DisguiseCanvasView canvasView = new DisguiseCanvasView(activity);
        final ValueAnimator[] runningAnim = {null};

        dlg.setOnDismissListener(
                new DialogInterface.OnDismissListener() {
                    @Override
                    public void onDismiss(DialogInterface d) {
                        if (runningAnim[0] != null) runningAnim[0].cancel();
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
                        LinearLayout row = new LinearLayout(activity);
                        row.setOrientation(LinearLayout.HORIZONTAL);
                        for (int i = 0; i < SHELL_NAMES.length; i++) {
                            final int pick = i;
                            boolean sel = activeIdx[0] == i;
                            row.addView(
                                    makePillBtn(
                                            activity,
                                            SHELL_NAMES[i],
                                            sel ? GOLD : 0xFF162232,
                                            sel ? GOLD_DARK_FG : Color.WHITE,
                                            11.0f,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    if (runningAnim[0] != null)
                                                        runningAnim[0].cancel();
                                                    activeIdx[0] = pick;
                                                    canvasView.setShellAndProgress(pick, 0f);
                                                    rebuild[0].run();
                                                }
                                            }));
                            if (i < SHELL_NAMES.length - 1) row.addView(spaceH(activity, 6));
                        }
                        hsv.addView(row);
                        body.addView(hsv);
                        body.addView(spaceV(activity, 8));

                        if (canvasView.getParent() != null) {
                            ((ViewGroup) canvasView.getParent()).removeView(canvasView);
                        }
                        body.addView(canvasView);
                        body.addView(spaceV(activity, 8));

                        LinearLayout ctrl = new LinearLayout(activity);
                        ctrl.setOrientation(LinearLayout.HORIZONTAL);
                        ctrl.addView(
                                makePillBtn(
                                        activity,
                                        "Pre-Snap Look",
                                        0xFF182536,
                                        Color.WHITE,
                                        11.8f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                if (runningAnim[0] != null)
                                                    runningAnim[0].cancel();
                                                canvasView.setShellAndProgress(activeIdx[0], 0f);
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        ctrl.addView(spaceH(activity, 8));
                        ctrl.addView(
                                makePillBtn(
                                        activity,
                                        "▶ Snap & Rotate Shell",
                                        EMERALD,
                                        GOLD_DARK_FG,
                                        12.2f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                if (runningAnim[0] != null)
                                                    runningAnim[0].cancel();
                                                ValueAnimator va = ValueAnimator.ofFloat(0f, 1f);
                                                va.setDuration(950L);
                                                va.addUpdateListener(
                                                        new ValueAnimator.AnimatorUpdateListener() {
                                                            @Override
                                                            public void onAnimationUpdate(
                                                                    ValueAnimator animation) {
                                                                float f =
                                                                        (Float)
                                                                                animation
                                                                                        .getAnimatedValue();
                                                                float eased =
                                                                        1f
                                                                                - (1f - f)
                                                                                        * (1f - f)
                                                                                        * (1f - f);
                                                                canvasView.setShellAndProgress(
                                                                        activeIdx[0], eased);
                                                            }
                                                        });
                                                runningAnim[0] = va;
                                                va.start();
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.4f));
                        body.addView(ctrl);
                        body.addView(spaceV(activity, 8));

                        LinearLayout noteCard = makeCard(activity, 0xFF101926, 0x33FFFFFF);
                        noteCard.addView(
                                makeLabel(
                                        activity,
                                        "DISGUISE COACHING POINT",
                                        10.5f,
                                        GOLD,
                                        true));
                        noteCard.addView(spaceV(activity, 3));
                        noteCard.addView(
                                makeLabel(
                                        activity,
                                        SHELL_NOTES[activeIdx[0]],
                                        12.0f,
                                        0xFFD5E1EF,
                                        false));
                        body.addView(noteCard);
                    }
                };

        rebuild[0].run();
        dlg.show();
    }

    // =========================================================================
    // 5. MISSED-TACKLE & EXPLOSIVE-PLAY (15+ YD) LEAK TRACKER (STARTS AT 0)
    // =========================================================================
    private static final String[] LEAK_UNITS = {
        "D-Line", "Linebackers", "Defensive Backs", "Special Teams"
    };
    private static final String[] LEAK_CAUSES = {
        "Missed Open-Field Tackle",
        "Lost Outside Force / Contain",
        "Gap Wash / Cutback Seam",
        "Blown Zone / Eye Violation",
        "Missed Flag-Belt Pull"
    };

    public static void showExplosiveLeakTrackerSheet(
            final Activity activity, final UiTheme theme, final GameState game) {
        final SharedPreferences sp =
                activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        LinearLayout body = new LinearLayout(activity);
        body.setOrientation(LinearLayout.VERTICAL);
        final Dialog dlg =
                createSheetDialog(
                        activity,
                        "4. POSITION UNITS, STATS, FILM & COMBINE",
                        "Missed-Tackle & Explosive Leak Tracker",
                        body);

        final int[] unitIdx = {1};
        final int[] causeIdx = {0};

        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();

                        JSONArray arr;
                        try {
                            arr = new JSONArray(sp.getString(KEY_LEAKS_JSON, "[]"));
                        } catch (Exception e) {
                            arr = new JSONArray();
                        }
                        final JSONArray finalArr = arr;

                        LinearLayout form = makeCard(activity, 0xFF101926, 0x44FF5C6C);
                        form.addView(
                                makeLabel(
                                        activity,
                                        "LOG MISSED TACKLE OR 15+ YD EXPLOSIVE LEAK",
                                        10.5f,
                                        CRIMSON,
                                        true));
                        form.addView(spaceV(activity, 6));

                        HorizontalScrollView uScroll = new HorizontalScrollView(activity);
                        uScroll.setHorizontalScrollBarEnabled(false);
                        LinearLayout uRow = new LinearLayout(activity);
                        uRow.setOrientation(LinearLayout.HORIZONTAL);
                        for (int i = 0; i < LEAK_UNITS.length; i++) {
                            final int pick = i;
                            boolean sel = unitIdx[0] == i;
                            uRow.addView(
                                    makePillBtn(
                                            activity,
                                            LEAK_UNITS[i],
                                            sel ? GOLD : 0xFF172332,
                                            sel ? GOLD_DARK_FG : Color.WHITE,
                                            11.2f,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    unitIdx[0] = pick;
                                                    rebuild[0].run();
                                                }
                                            }));
                            if (i < LEAK_UNITS.length - 1) uRow.addView(spaceH(activity, 6));
                        }
                        uScroll.addView(uRow);
                        form.addView(uScroll);
                        form.addView(spaceV(activity, 6));

                        for (int i = 0; i < LEAK_CAUSES.length; i++) {
                            final int cPick = i;
                            boolean sel = causeIdx[0] == i;
                            form.addView(
                                    makePillBtn(
                                            activity,
                                            LEAK_CAUSES[i],
                                            sel ? 0xFF33151E : 0xFF15202E,
                                            sel ? CRIMSON : Color.WHITE,
                                            11.2f,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    causeIdx[0] = cPick;
                                                    rebuild[0].run();
                                                }
                                            }));
                            form.addView(spaceV(activity, 4));
                        }

                        final EditText etYds =
                                makeInput(
                                        activity,
                                        "Yards Allowed (e.g. 18)",
                                        "",
                                        InputType.TYPE_CLASS_NUMBER);
                        form.addView(etYds);
                        form.addView(spaceV(activity, 7));

                        form.addView(
                                makePillBtn(
                                        activity,
                                        "+ Log Defensive Leak",
                                        CRIMSON,
                                        Color.WHITE,
                                        12.2f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                int yds = 15;
                                                try {
                                                    String raw = etYds.getText().toString().trim();
                                                    if (!raw.isEmpty())
                                                        yds = Math.max(1, Integer.parseInt(raw));
                                                    JSONObject o = new JSONObject();
                                                    o.put("period", game.period);
                                                    o.put("unit", LEAK_UNITS[unitIdx[0]]);
                                                    o.put("cause", LEAK_CAUSES[causeIdx[0]]);
                                                    o.put("yards", yds);
                                                    finalArr.put(o);
                                                    sp.edit()
                                                            .putString(
                                                                    KEY_LEAKS_JSON,
                                                                    finalArr.toString())
                                                            .apply();
                                                    rebuild[0].run();
                                                } catch (Exception ignored) {
                                                }
                                            }
                                        }));
                        body.addView(form);
                        body.addView(spaceV(activity, 10));

                        LinearLayout ledger = makeCard(activity, 0xFF0E1722, 0x33FFFFFF);
                        ledger.addView(
                                makeLabel(
                                        activity,
                                        "VERIFIED LEAK LEDGER (" + finalArr.length() + " LOGGED)",
                                        10.5f,
                                        GOLD,
                                        true));
                        ledger.addView(spaceV(activity, 6));

                        if (finalArr.length() == 0) {
                            ledger.addView(
                                    makeLabel(
                                            activity,
                                            "0 missed tackles or explosive leaks logged — zero artificial stats.",
                                            11.8f,
                                            0xFF9FB2C8,
                                            false));
                        } else {
                            for (int i = finalArr.length() - 1; i >= 0; i--) {
                                JSONObject o = finalArr.optJSONObject(i);
                                if (o == null) continue;
                                ledger.addView(
                                        makeLabel(
                                                activity,
                                                "P"
                                                        + o.optInt("period", 1)
                                                        + " • "
                                                        + o.optString("unit")
                                                        + " — "
                                                        + o.optString("cause")
                                                        + " (+"
                                                        + o.optInt("yards", 15)
                                                        + " yds)",
                                                12.0f,
                                                Color.WHITE,
                                                true));
                                if (i > 0) ledger.addView(spaceV(activity, 5));
                            }
                            ledger.addView(spaceV(activity, 8));
                            LinearLayout actRow = new LinearLayout(activity);
                            actRow.setOrientation(LinearLayout.HORIZONTAL);
                            actRow.addView(
                                    makePillBtn(
                                            activity,
                                            "Export Leak Audit .CSV",
                                            0xFF172838,
                                            SKY,
                                            11.5f,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    StringBuilder sb = new StringBuilder();
                                                    sb.append(
                                                            "Entry,Period,Unit,Cause,YardsAllowed\n");
                                                    for (int i = 0; i < finalArr.length(); i++) {
                                                        JSONObject o = finalArr.optJSONObject(i);
                                                        if (o == null) continue;
                                                        sb.append(i + 1)
                                                                .append(",")
                                                                .append(o.optInt("period", 1))
                                                                .append(",")
                                                                .append(
                                                                        csvEscape(
                                                                                o.optString(
                                                                                        "unit")))
                                                                .append(",")
                                                                .append(
                                                                        csvEscape(
                                                                                o.optString(
                                                                                        "cause")))
                                                                .append(",")
                                                                .append(o.optInt("yards", 15))
                                                                .append("\n");
                                                    }
                                                    shareOrCopyCsv(
                                                            activity,
                                                            "DC Explosive Leak Audit",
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
                                                            .putString(KEY_LEAKS_JSON, "[]")
                                                            .apply();
                                                    rebuild[0].run();
                                                }
                                            }),
                                    new LinearLayout.LayoutParams(
                                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.8f));
                            ledger.addView(actRow);
                        }
                        body.addView(ledger);
                    }
                };

        rebuild[0].run();
        dlg.show();
    }

    // =========================================================================
    // 6. THIRD-DOWN "GET OFF THE FIELD" STOP TRACKER & GRADE (STARTS AT 0/0)
    // =========================================================================
    private static final String[][] STOP_BUCKETS = {
        {"short", "3rd & Short (1-2 Yds)"},
        {"med", "3rd & Medium (3-6 Yds)"},
        {"long", "3rd & Long (7+ Yds)"},
        {"fourth", "4th-Down Money Stop"}
    };

    public static void showThirdDownStopGradeSheet(
            final Activity activity, final UiTheme theme) {
        final SharedPreferences sp =
                activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        LinearLayout body = new LinearLayout(activity);
        body.setOrientation(LinearLayout.VERTICAL);
        final Dialog dlg =
                createSheetDialog(
                        activity,
                        "4. POSITION UNITS, STATS, FILM & COMBINE",
                        "3rd-Down Get-Off-The-Field Grade",
                        body);

        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();

                        JSONObject state;
                        try {
                            state = new JSONObject(sp.getString(KEY_3RDDOWN_JSON, "{}"));
                        } catch (Exception e) {
                            state = new JSONObject();
                        }
                        final JSONObject finalState = state;

                        int totStops = 0;
                        int totAtt = 0;
                        for (String[] b : STOP_BUCKETS) {
                            totStops += finalState.optInt(b[0] + "_s", 0);
                            totAtt +=
                                    finalState.optInt(b[0] + "_s", 0)
                                            + finalState.optInt(b[0] + "_c", 0);
                        }

                        String grade = "—";
                        int gCol = 0xFF9FB2C8;
                        String gNote = "0/0 Money Downs logged — starts clean";
                        if (totAtt > 0) {
                            int pct = Math.round((totStops * 100f) / totAtt);
                            if (pct >= 70) {
                                grade = "A+";
                                gCol = EMERALD;
                                gNote = pct + "% Championship Get-Off-The-Field Rate!";
                            } else if (pct >= 62) {
                                grade = "A";
                                gCol = EMERALD;
                                gNote = pct + "% Elite Defensive Stop Rate";
                            } else if (pct >= 54) {
                                grade = "B";
                                gCol = GOLD;
                                gNote = pct + "% Solid Sideline Stop Rate";
                            } else if (pct >= 45) {
                                grade = "C";
                                gCol = SKY;
                                gNote = pct + "% Needs Tighter 3rd-Down Pressure/Shell";
                            } else {
                                grade = "D";
                                gCol = CRIMSON;
                                gNote = pct + "% Opponent Converting Money Downs";
                            }
                        }

                        LinearLayout hero = makeCard(activity, 0xFF0F211B, gCol);
                        hero.addView(
                                makeLabel(
                                        activity,
                                        "DEFENSIVE MONEY-DOWN GRADE",
                                        10.5f,
                                        GOLD,
                                        true));
                        TextView tvG =
                                makeLabel(
                                        activity,
                                        grade + "   (" + totStops + "/" + totAtt + " STOPS)",
                                        25f,
                                        gCol,
                                        true);
                        tvG.setGravity(Gravity.CENTER);
                        hero.addView(tvG);
                        TextView tvN = makeLabel(activity, gNote, 12.0f, 0xFFD5E1EF, false);
                        tvN.setGravity(Gravity.CENTER);
                        hero.addView(tvN);
                        body.addView(hero);
                        body.addView(spaceV(activity, 10));

                        for (final String[] b : STOP_BUCKETS) {
                            final int st = finalState.optInt(b[0] + "_s", 0);
                            final int cv = finalState.optInt(b[0] + "_c", 0);
                            int tot = st + cv;
                            String pctTxt =
                                    tot > 0
                                            ? (Math.round((st * 100f) / tot) + "%")
                                            : "0/0";

                            LinearLayout rowCard = makeCard(activity, 0xFF101926, 0x33FFFFFF);
                            rowCard.addView(makeLabel(activity, b[1], 13.0f, Color.WHITE, true));
                            rowCard.addView(
                                    makeLabel(
                                            activity,
                                            "Stops: "
                                                    + st
                                                    + "  •  Allowed 1st: "
                                                    + cv
                                                    + "  ("
                                                    + pctTxt
                                                    + ")",
                                            11.5f,
                                            0xFF9FB2C8,
                                            false));
                            rowCard.addView(spaceV(activity, 6));

                            LinearLayout btns = new LinearLayout(activity);
                            btns.setOrientation(LinearLayout.HORIZONTAL);
                            btns.addView(
                                    makePillBtn(
                                            activity,
                                            "+ Stop!",
                                            EMERALD,
                                            GOLD_DARK_FG,
                                            11.8f,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    try {
                                                        finalState.put(b[0] + "_s", st + 1);
                                                        sp.edit()
                                                                .putString(
                                                                        KEY_3RDDOWN_JSON,
                                                                        finalState.toString())
                                                                .apply();
                                                        rebuild[0].run();
                                                    } catch (Exception ignored) {
                                                    }
                                                }
                                            }),
                                    new LinearLayout.LayoutParams(
                                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                            btns.addView(spaceH(activity, 8));
                            btns.addView(
                                    makePillBtn(
                                            activity,
                                            "+ Allowed 1st",
                                            0xFF33151E,
                                            CRIMSON,
                                            11.8f,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    try {
                                                        finalState.put(b[0] + "_c", cv + 1);
                                                        sp.edit()
                                                                .putString(
                                                                        KEY_3RDDOWN_JSON,
                                                                        finalState.toString())
                                                                .apply();
                                                        rebuild[0].run();
                                                    } catch (Exception ignored) {
                                                    }
                                                }
                                            }),
                                    new LinearLayout.LayoutParams(
                                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                            rowCard.addView(btns);
                            body.addView(rowCard);
                            body.addView(spaceV(activity, 8));
                        }

                        if (totAtt > 0) {
                            body.addView(
                                    makePillBtn(
                                            activity,
                                            "Reset All Buckets (0/0)",
                                            0xFF2E151C,
                                            CRIMSON,
                                            11.8f,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    sp.edit()
                                                            .putString(KEY_3RDDOWN_JSON, "{}")
                                                            .apply();
                                                    rebuild[0].run();
                                                }
                                            }));
                        }
                    }
                };

        rebuild[0].run();
        dlg.show();
    }
}
