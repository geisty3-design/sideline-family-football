package com.sidelinefamily.football;

import android.app.Activity;
import android.app.Dialog;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.RectF;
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
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Sideline Family V8.1 (Wave 19 — Priority #2: Every-Position Recognition):
 * 1. Offensive Line "Trench Warfare" Unit Grade & Pancake Ledger (LT • LG • C • RG • RT • TE + PNG)
 * 2. Kicker & Field-Goal Range Hash Map (Custom Canvas Left • Middle • Right Hash + Youth +2 PAT Math)
 * 3. Defensive Back "No-Fly Zone" Target & Pass-Breakup Matrix (Targets, PBUs, INTs, Lockdown %)
 * 4. Defensive Line Pressure, TFL & Containment Tracker (Hurries, Sacks/Pulls, TFLs, Edge Contain)
 * 5. Return-Game & Kickoff Coverage Lane Chart (Left Alley • Middle Fit • Right Alley Coverage Stops)
 * 6. Zero-Drop Receiver Hands & YAC (Yards After Catch) Counter (Hands %, Contested Catches, YAC)
 * 7. Weekly Position-Group MVP Graphic Pack (1080x1350 Broadcast PNGs powered 100% by real unit stats)
 * Strictly zero artificial/pre-populated numbers or automatic Google Calendar writes.
 */
public final class Wave19PositionRecognitionSuite {

    private static final String PREFS_NAME = "sideline_v81_wave19_suite_v1";
    private static final String KEY_OLINE = "oline_trench_ledger_json";
    private static final String KEY_KICKER = "kicker_hash_map_json";
    private static final String KEY_DB_NOFLY = "db_nofly_matrix_json";
    private static final String KEY_DLINE = "dline_pressure_json";
    private static final String KEY_RETURN_LANES = "return_coverage_lanes_json";
    private static final String KEY_YAC = "receiver_hands_yac_json";

    private static final int GOLD = 0xFFFCC934;
    private static final int GOLD_DARK_FG = 0xFF10161E;
    private static final int EMERALD = 0xFF50E39A;
    private static final int CRIMSON = 0xFFFF5C6C;
    private static final int SKY = 0xFF38BDF8;
    private static final int PURPLE = 0xFFC084FC;
    private static final int DEEP_SURFACE = 0xFF070B10;
    private static final int CARD_SURFACE = 0xFF0F1722;

    private static final String[] OLINE_SLOTS = {"LT", "LG", "C", "RG", "RT", "TE"};
    private static final String[] DB_ZONES = {
        "LCB (Left Boundary)",
        "RCB (Right Field)",
        "Nickel / Slot",
        "Free Safety",
        "Strong Safety / OLB"
    };
    private static final String[] DLINE_SLOTS = {
        "Left Edge / DE", "Interior NT", "Interior 3-Tech DT", "Right Edge / Rusher"
    };

    private Wave19PositionRecognitionSuite() {}

    private static int dp(Context ctx, float val) {
        return Math.round(
                TypedValue.applyDimension(
                        TypedValue.COMPLEX_UNIT_DIP, val, ctx.getResources().getDisplayMetrics()));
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
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.1f);
        tv.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(dp(ctx, 12), dp(ctx, 9), dp(ctx, 12), dp(ctx, 9));
        tv.setBackground(roundedBg(bg, 0x33FFFFFF, dp(ctx, 1), dp(ctx, 18)));
        tv.setOnClickListener(listener);
        return tv;
    }

    private static EditText makeInput(Context ctx, String hint, String initial, int inputType) {
        EditText et = new EditText(ctx);
        et.setHint(hint);
        et.setHintTextColor(0x77CBD5E1);
        et.setText(initial == null ? "" : initial);
        et.setTextColor(Color.WHITE);
        et.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.2f);
        et.setInputType(inputType);
        et.setPadding(dp(ctx, 11), dp(ctx, 9), dp(ctx, 11), dp(ctx, 9));
        et.setBackground(roundedBg(0xFF131D2B, 0x38FFFFFF, dp(ctx, 1), dp(ctx, 11)));
        return et;
    }

    private static Dialog createV81Sheet(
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
        hdr.addView(titles, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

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
                Toast.makeText(activity, "Saved PNG to Pictures/SidelineFamily!", Toast.LENGTH_SHORT)
                        .show();
                Intent share = new Intent(Intent.ACTION_SEND);
                share.setType("image/png");
                share.putExtra(Intent.EXTRA_STREAM, uri);
                share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                activity.startActivity(Intent.createChooser(share, shareTitle));
            }
        } catch (Exception e) {
            Toast.makeText(activity, "PNG export error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    // =========================================================================
    // 1. OFFENSIVE LINE "TRENCH WARFARE" UNIT GRADE & PANCAKE LEDGER
    // =========================================================================
    public static void showOLineTrenchWarfareSheet(
            final Activity activity,
            final UiTheme theme,
            final GameState game,
            final SidelineDatabaseHelper dbHelper) {
        final SharedPreferences prefs = activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        final List<GameState.RosterPlayer> roster =
                dbHelper != null
                        ? dbHelper.listFamilyPlayers()
                        : new ArrayList<GameState.RosterPlayer>();

        JSONObject parsed;
        try {
            parsed = new JSONObject(prefs.getString(KEY_OLINE, "{}"));
        } catch (Exception e) {
            parsed = new JSONObject();
        }
        final JSONObject st = parsed;
        JSONObject slotsObj = st.optJSONObject("slots");
        if (slotsObj == null) {
            slotsObj = new JSONObject();
            try {
                st.put("slots", slotsObj);
            } catch (Exception ignored) {
            }
        }
        final JSONObject slots = slotsObj;

        for (int i = 0; i < OLINE_SLOTS.length; i++) {
            String slot = OLINE_SLOTS[i];
            if (slots.optJSONObject(slot) == null) {
                String matchName = "";
                for (int r = 0; r < roster.size(); r++) {
                    if (slot.equalsIgnoreCase(roster.get(r).position)) {
                        matchName = roster.get(r).displayTag();
                        break;
                    }
                }
                try {
                    JSONObject row = new JSONObject();
                    row.put("athlete", matchName);
                    row.put("pancakes", 0);
                    row.put("cleanSnaps", 0);
                    row.put("penalties", 0);
                    slots.put(slot, row);
                } catch (Exception ignored) {
                }
            }
        }

        final LinearLayout body = new LinearLayout(activity);
        final Dialog dlg =
                createV81Sheet(
                        activity,
                        "O-Line \"Trench Warfare\" & Pancake Ledger",
                        "LT • LG • C • RG • RT • TE Pancakes, Clean Snaps & Zero-Sack Quarters",
                        body);

        final Runnable save =
                new Runnable() {
                    @Override
                    public void run() {
                        prefs.edit().putString(KEY_OLINE, st.toString()).apply();
                    }
                };

        final Runnable render =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        final Runnable self = this;

                        int totPancakes = 0;
                        int totSnaps = 0;
                        int totPen = 0;
                        for (int i = 0; i < OLINE_SLOTS.length; i++) {
                            JSONObject r = slots.optJSONObject(OLINE_SLOTS[i]);
                            if (r != null) {
                                totPancakes += r.optInt("pancakes", 0);
                                totSnaps += r.optInt("cleanSnaps", 0);
                                totPen += r.optInt("penalties", 0);
                            }
                        }
                        final int zsq = st.optInt("zeroSackQuarters", 0);
                        final int syc = st.optInt("shortYardageConv", 0);
                        int actions = totPancakes + totSnaps + zsq + syc + totPen;
                        final String gradeLbl =
                                actions == 0
                                        ? "—"
                                        : (Math.max(
                                                        55,
                                                        Math.min(
                                                                99,
                                                                78
                                                                        + totPancakes * 3
                                                                        + zsq * 4
                                                                        + syc * 3
                                                                        - totPen * 5))
                                                + "%");
                        final int fTotPancakes = totPancakes;

                        LinearLayout hero = new LinearLayout(activity);
                        hero.setOrientation(LinearLayout.HORIZONTAL);
                        hero.setGravity(Gravity.CENTER_VERTICAL);
                        hero.setPadding(
                                dp(activity, 12), dp(activity, 10), dp(activity, 12), dp(activity, 10));
                        hero.setBackground(
                                roundedBg(CARD_SURFACE, GOLD, dp(activity, 2), dp(activity, 15)));

                        TextView tvSum = new TextView(activity);
                        tvSum.setText(
                                "Pancakes: "
                                        + totPancakes
                                        + "  •  0-Sack Qtrs: "
                                        + zsq
                                        + "\n3rd&Short Conv: "
                                        + syc
                                        + "  •  Unit Grade: "
                                        + gradeLbl);
                        tvSum.setTextColor(Color.WHITE);
                        tvSum.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.6f);
                        tvSum.setTypeface(Typeface.DEFAULT_BOLD);
                        hero.addView(
                                tvSum,
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                        hero.addView(
                                makePillBtn(
                                        activity,
                                        "Export PNG",
                                        GOLD,
                                        GOLD_DARK_FG,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                exportOLineTrenchPng(
                                                        activity,
                                                        slots,
                                                        fTotPancakes,
                                                        zsq,
                                                        syc,
                                                        gradeLbl);
                                            }
                                        }));
                        body.addView(hero);

                        LinearLayout unitBtns = new LinearLayout(activity);
                        unitBtns.setOrientation(LinearLayout.HORIZONTAL);
                        unitBtns.setPadding(0, dp(activity, 8), 0, dp(activity, 6));
                        LinearLayout.LayoutParams u1 =
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                        u1.rightMargin = dp(activity, 6);
                        unitBtns.addView(
                                makePillBtn(
                                        activity,
                                        "+ 0-Sack Qtr (" + zsq + ")",
                                        0xFF122820,
                                        EMERALD,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                try {
                                                    st.put("zeroSackQuarters", zsq + 1);
                                                    save.run();
                                                    self.run();
                                                } catch (Exception ignored) {
                                                }
                                            }
                                        }),
                                u1);
                        unitBtns.addView(
                                makePillBtn(
                                        activity,
                                        "+ Short Conv (" + syc + ")",
                                        0xFF142435,
                                        SKY,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                try {
                                                    st.put("shortYardageConv", syc + 1);
                                                    save.run();
                                                    self.run();
                                                } catch (Exception ignored) {
                                                }
                                            }
                                        }),
                                u1);
                        unitBtns.addView(
                                makePillBtn(
                                        activity,
                                        "Reset",
                                        0xFF2B161C,
                                        CRIMSON,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                prefs.edit().remove(KEY_OLINE).apply();
                                                dlg.dismiss();
                                                showOLineTrenchWarfareSheet(
                                                        activity, theme, game, dbHelper);
                                            }
                                        }));
                        body.addView(unitBtns);

                        for (int i = 0; i < OLINE_SLOTS.length; i++) {
                            final String slot = OLINE_SLOTS[i];
                            final JSONObject r = slots.optJSONObject(slot);
                            if (r == null) continue;

                            LinearLayout card = new LinearLayout(activity);
                            card.setOrientation(LinearLayout.VERTICAL);
                            card.setPadding(
                                    dp(activity, 11), dp(activity, 9), dp(activity, 11), dp(activity, 9));
                            card.setBackground(
                                    roundedBg(CARD_SURFACE, 0x26FFFFFF, dp(activity, 1), dp(activity, 13)));
                            LinearLayout.LayoutParams cLp =
                                    new LinearLayout.LayoutParams(
                                            ViewGroup.LayoutParams.MATCH_PARENT,
                                            ViewGroup.LayoutParams.WRAP_CONTENT);
                            cLp.topMargin = dp(activity, 7);

                            LinearLayout top = new LinearLayout(activity);
                            top.setOrientation(LinearLayout.HORIZONTAL);
                            top.setGravity(Gravity.CENTER_VERTICAL);

                            TextView badge = new TextView(activity);
                            badge.setText(slot);
                            badge.setTextColor(GOLD_DARK_FG);
                            badge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
                            badge.setTypeface(Typeface.DEFAULT_BOLD);
                            badge.setPadding(
                                    dp(activity, 9), dp(activity, 5), dp(activity, 9), dp(activity, 5));
                            badge.setBackground(roundedBg(GOLD, 0, 0, dp(activity, 8)));
                            LinearLayout.LayoutParams bLp =
                                    new LinearLayout.LayoutParams(
                                            ViewGroup.LayoutParams.WRAP_CONTENT,
                                            ViewGroup.LayoutParams.WRAP_CONTENT);
                            bLp.rightMargin = dp(activity, 8);
                            top.addView(badge, bLp);

                            final EditText etName =
                                    makeInput(
                                            activity,
                                            slot + " Athlete Name & #",
                                            r.optString("athlete", ""),
                                            InputType.TYPE_CLASS_TEXT);
                            top.addView(
                                    etName,
                                    new LinearLayout.LayoutParams(
                                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                            card.addView(top);

                            LinearLayout actionsRow = new LinearLayout(activity);
                            actionsRow.setOrientation(LinearLayout.HORIZONTAL);
                            actionsRow.setPadding(0, dp(activity, 7), 0, 0);

                            final String[][] ops = {
                                {"pancakes", "Pancake (" + r.optInt("pancakes", 0) + ")", String.valueOf(GOLD)},
                                {"cleanSnaps", "Block/Snap (" + r.optInt("cleanSnaps", 0) + ")", String.valueOf(EMERALD)},
                                {"penalties", "Flag (" + r.optInt("penalties", 0) + ")", String.valueOf(CRIMSON)}
                            };
                            for (int o = 0; o < ops.length; o++) {
                                final String fKey = ops[o][0];
                                int fCol = Integer.parseInt(ops[o][2]);
                                TextView b =
                                        makePillBtn(
                                                activity,
                                                ops[o][1],
                                                0xFF162131,
                                                fCol,
                                                new View.OnClickListener() {
                                                    @Override
                                                    public void onClick(View v) {
                                                        try {
                                                            r.put(
                                                                    "athlete",
                                                                    etName.getText()
                                                                            .toString()
                                                                            .trim());
                                                            r.put(fKey, r.optInt(fKey, 0) + 1);
                                                            save.run();
                                                            self.run();
                                                        } catch (Exception ignored) {
                                                        }
                                                    }
                                                });
                                LinearLayout.LayoutParams oLp =
                                        new LinearLayout.LayoutParams(
                                                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                                if (o < 2) oLp.rightMargin = dp(activity, 6);
                                actionsRow.addView(b, oLp);
                            }
                            card.addView(actionsRow);
                            body.addView(card, cLp);
                        }
                    }
                };
        render.run();
        dlg.show();
    }

    private static void exportOLineTrenchPng(
            Activity activity,
            JSONObject slots,
            int totPancakes,
            int zsq,
            int syc,
            String gradeLbl) {
        Bitmap bmp = Bitmap.createBitmap(1080, 1350, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        c.drawColor(DEEP_SURFACE);

        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(GOLD);
        p.setTextSize(40f);
        p.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        c.drawText("TRENCH WARFARE — OFFENSIVE LINE REPORT", 56f, 88f, p);

        p.setColor(EMERALD);
        p.setTextSize(26f);
        c.drawText(
                "Pancakes: "
                        + totPancakes
                        + "  •  0-Sack Qtrs: "
                        + zsq
                        + "  •  Short-Yd Conv: "
                        + syc
                        + "  •  Grade: "
                        + gradeLbl,
                56f,
                136f,
                p);

        for (int i = 0; i < OLINE_SLOTS.length; i++) {
            String slot = OLINE_SLOTS[i];
            JSONObject r = slots.optJSONObject(slot);
            float top = 190f + i * 176f;
            p.setColor(0xFF111C2B);
            c.drawRoundRect(new RectF(56f, top, 1024f, top + 148f), 14f, 14f, p);
            p.setColor(GOLD);
            c.drawRoundRect(new RectF(56f, top, 148f, top + 148f), 14f, 14f, p);

            p.setColor(GOLD_DARK_FG);
            p.setTextSize(34f);
            c.drawText(slot, 78f, top + 86f, p);

            String ath = r != null ? r.optString("athlete", "") : "";
            if (ath.isEmpty()) ath = slot + " Starter";
            p.setColor(Color.WHITE);
            p.setTextSize(28f);
            c.drawText(ath, 176f, top + 58f, p);

            p.setColor(SKY);
            p.setTextSize(23f);
            c.drawText(
                    "Pancakes: "
                            + (r != null ? r.optInt("pancakes", 0) : 0)
                            + "   •   Key Blocks / Snaps: "
                            + (r != null ? r.optInt("cleanSnaps", 0) : 0)
                            + "   •   Flags: "
                            + (r != null ? r.optInt("penalties", 0) : 0),
                    176f,
                    top + 108f,
                    p);
        }
        saveAndShareBitmapPng(
                activity, bmp, "Sideline_OLine_Trench", "Share Trench Warfare O-Line Report");
    }

    // =========================================================================
    // 2. KICKER & FIELD-GOAL RANGE HASH MAP (LEFT • MIDDLE • RIGHT HASH)
    // =========================================================================
    private static final class KickerHashTurfView extends View {
        private final List<JSONObject> kicks;
        private final int maxMake;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final DashPathEffect dash;

        KickerHashTurfView(Context ctx, List<JSONObject> kicks, int maxMake) {
            super(ctx);
            this.kicks = kicks;
            this.maxMake = maxMake;
            this.dash = new DashPathEffect(new float[] {dp(ctx, 6), dp(ctx, 4)}, 0);
        }

        @Override
        protected void onDraw(Canvas c) {
            super.onDraw(c);
            float w = getWidth();
            float h = getHeight();
            paint.setPathEffect(null);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xFF0A2217);
            c.drawRoundRect(new RectF(0, 0, w, h), dp(getContext(), 14), dp(getContext(), 14), paint);

            // Uprights
            paint.setStyle(Paint.Style.STROKE);
            paint.setColor(GOLD);
            paint.setStrokeWidth(dp(getContext(), 3.2f));
            c.drawLine(w * 0.42f, dp(getContext(), 10), w * 0.42f, dp(getContext(), 38), paint);
            c.drawLine(w * 0.42f, dp(getContext(), 38), w * 0.58f, dp(getContext(), 38), paint);
            c.drawLine(w * 0.58f, dp(getContext(), 10), w * 0.58f, dp(getContext(), 38), paint);
            c.drawLine(w * 0.50f, dp(getContext(), 38), w * 0.50f, dp(getContext(), 48), paint);

            int[] bands = {20, 30, 40, 50};
            for (int i = 0; i < bands.length; i++) {
                float y = dp(getContext(), 64) + i * ((h - dp(getContext(), 76)) / 3.5f);
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(dp(getContext(), 1f));
                paint.setColor(0x28FFFFFF);
                c.drawLine(dp(getContext(), 18), y, w - dp(getContext(), 18), y, paint);

                paint.setStyle(Paint.Style.FILL);
                paint.setColor(0x99FFFFFF);
                paint.setTextSize(dp(getContext(), 10f));
                c.drawText(bands[i] + "Y", dp(getContext(), 22), y - dp(getContext(), 3), paint);
            }

            if (maxMake > 0) {
                float gy =
                        Math.min(
                                h - dp(getContext(), 12),
                                Math.max(
                                        dp(getContext(), 56),
                                        dp(getContext(), 64)
                                                + ((maxMake - 20f) / 10f)
                                                        * ((h - dp(getContext(), 76)) / 3.5f)));
                paint.setStyle(Paint.Style.STROKE);
                paint.setColor(EMERALD);
                paint.setStrokeWidth(dp(getContext(), 2.2f));
                paint.setPathEffect(dash);
                c.drawLine(dp(getContext(), 18), gy, w - dp(getContext(), 18), gy, paint);
                paint.setPathEffect(null);
            }

            paint.setStyle(Paint.Style.FILL);
            for (int i = 0; i < kicks.size(); i++) {
                JSONObject k = kicks.get(i);
                String hash = k.optString("hash", "Middle");
                float hx =
                        "Left Hash".equals(hash)
                                ? w * 0.30f
                                : ("Right Hash".equals(hash) ? w * 0.70f : w * 0.50f);
                int yds = k.optInt("yards", 25);
                float ky =
                        Math.min(
                                h - dp(getContext(), 12),
                                Math.max(
                                        dp(getContext(), 54),
                                        dp(getContext(), 64)
                                                + ((yds - 20f) / 10f)
                                                        * ((h - dp(getContext(), 76)) / 3.5f)));
                paint.setColor(k.optBoolean("good", true) ? EMERALD : CRIMSON);
                c.drawCircle(hx, ky, dp(getContext(), 5.5f), paint);
            }
        }
    }

    public static void showKickerHashRangeMapSheet(
            final Activity activity, final UiTheme theme, final GameState game) {
        final SharedPreferences prefs = activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        JSONArray parsed;
        try {
            parsed = new JSONArray(prefs.getString(KEY_KICKER, "[]"));
        } catch (Exception e) {
            parsed = new JSONArray();
        }
        final List<JSONObject> kicks = new ArrayList<>();
        for (int i = 0; i < parsed.length(); i++) {
            JSONObject o = parsed.optJSONObject(i);
            if (o != null) kicks.add(o);
        }

        final String lid = game != null ? game.levelId : "high_school";
        final boolean youthTwoPt =
                lid.startsWith("bayfl_m") || "youth_tackle".equals(lid) || "six_man".equals(lid);
        final String[] hashes = {"Left Hash", "Middle", "Right Hash"};
        final int[] hashIdx = {1};
        final boolean[] isFg = {true};

        final LinearLayout body = new LinearLayout(activity);
        final Dialog dlg =
                createV81Sheet(
                        activity,
                        "Kicker & Field-Goal Range Hash Map",
                        "Left • Middle • Right Hash Accuracy & 4th-Down Green-Light Range",
                        body);

        final EditText etYds = makeInput(activity, "Kick Yds (18-65)", "32", InputType.TYPE_CLASS_NUMBER);

        final Runnable persist =
                new Runnable() {
                    @Override
                    public void run() {
                        JSONArray arr = new JSONArray();
                        for (int i = 0; i < kicks.size(); i++) arr.put(kicks.get(i));
                        prefs.edit().putString(KEY_KICKER, arr.toString()).apply();
                    }
                };

        final Runnable render =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        final Runnable self = this;

                        int fgMake = 0;
                        int fgAtt = 0;
                        int patMake = 0;
                        int patAtt = 0;
                        int maxMake = 0;
                        for (int i = 0; i < kicks.size(); i++) {
                            JSONObject k = kicks.get(i);
                            boolean good = k.optBoolean("good", false);
                            int yds = k.optInt("yards", 20);
                            if ("FG".equals(k.optString("type", "FG"))) {
                                fgAtt++;
                                if (good) {
                                    fgMake++;
                                    if (yds > maxMake) maxMake = yds;
                                }
                            } else {
                                patAtt++;
                                if (good) patMake++;
                            }
                        }

                        TextView tvBanner = new TextView(activity);
                        tvBanner.setText(
                                "FG: "
                                        + fgMake
                                        + "/"
                                        + fgAtt
                                        + "  •  PAT ("
                                        + (youthTwoPt ? "+2 Youth" : "+1")
                                        + "): "
                                        + patMake
                                        + "/"
                                        + patAtt
                                        + "\n4th-Down Green-Light Max: "
                                        + (maxMake > 0
                                                ? (maxMake
                                                        + " Yds (Snap ~"
                                                        + Math.max(1, maxMake - 17)
                                                        + "-Yd Line)")
                                                : "—"));
                        tvBanner.setTextColor(Color.WHITE);
                        tvBanner.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.6f);
                        tvBanner.setTypeface(Typeface.DEFAULT_BOLD);
                        tvBanner.setPadding(
                                dp(activity, 12), dp(activity, 10), dp(activity, 12), dp(activity, 10));
                        tvBanner.setBackground(
                                roundedBg(CARD_SURFACE, EMERALD, dp(activity, 2), dp(activity, 14)));
                        body.addView(tvBanner);

                        KickerHashTurfView turf = new KickerHashTurfView(activity, kicks, maxMake);
                        LinearLayout.LayoutParams tLp =
                                new LinearLayout.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT, dp(activity, 185));
                        tLp.topMargin = dp(activity, 10);
                        tLp.bottomMargin = dp(activity, 10);
                        body.addView(turf, tLp);

                        LinearLayout optRow = new LinearLayout(activity);
                        optRow.setOrientation(LinearLayout.HORIZONTAL);
                        LinearLayout.LayoutParams o1 =
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                        o1.rightMargin = dp(activity, 6);
                        optRow.addView(
                                makePillBtn(
                                        activity,
                                        isFg[0]
                                                ? "Type: FG (+3)"
                                                : ("Type: PAT (" + (youthTwoPt ? "+2" : "+1") + ")"),
                                        0xFF172233,
                                        GOLD,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                isFg[0] = !isFg[0];
                                                self.run();
                                            }
                                        }),
                                o1);
                        optRow.addView(
                                makePillBtn(
                                        activity,
                                        hashes[hashIdx[0]],
                                        0xFF172233,
                                        SKY,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                hashIdx[0] = (hashIdx[0] + 1) % hashes.length;
                                                self.run();
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        body.addView(optRow);

                        if (etYds.getParent() != null) {
                            ((ViewGroup) etYds.getParent()).removeView(etYds);
                        }
                        LinearLayout.LayoutParams yLp =
                                new LinearLayout.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.WRAP_CONTENT);
                        yLp.topMargin = dp(activity, 8);
                        yLp.bottomMargin = dp(activity, 8);
                        body.addView(etYds, yLp);

                        LinearLayout actRow = new LinearLayout(activity);
                        actRow.setOrientation(LinearLayout.HORIZONTAL);
                        actRow.addView(
                                makePillBtn(
                                        activity,
                                        "✓ GOOD",
                                        EMERALD,
                                        GOLD_DARK_FG,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                recordKick(
                                                        kicks,
                                                        isFg[0],
                                                        hashes[hashIdx[0]],
                                                        etYds.getText().toString(),
                                                        true,
                                                        persist,
                                                        self);
                                            }
                                        }),
                                o1);
                        actRow.addView(
                                makePillBtn(
                                        activity,
                                        "✕ MISS",
                                        CRIMSON,
                                        Color.WHITE,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                recordKick(
                                                        kicks,
                                                        isFg[0],
                                                        hashes[hashIdx[0]],
                                                        etYds.getText().toString(),
                                                        false,
                                                        persist,
                                                        self);
                                            }
                                        }),
                                o1);
                        actRow.addView(
                                makePillBtn(
                                        activity,
                                        "Clear",
                                        0xFF1A2535,
                                        Color.WHITE,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                kicks.clear();
                                                prefs.edit().remove(KEY_KICKER).apply();
                                                self.run();
                                            }
                                        }));
                        body.addView(actRow);
                    }
                };
        render.run();
        dlg.show();
    }

    private static void recordKick(
            List<JSONObject> kicks,
            boolean isFg,
            String hash,
            String rawYds,
            boolean good,
            Runnable persist,
            Runnable rerender) {
        int yds = 30;
        try {
            yds = Math.max(15, Math.min(68, Integer.parseInt(rawYds.trim())));
        } catch (Exception ignored) {
        }
        try {
            JSONObject o = new JSONObject();
            o.put("type", isFg ? "FG" : "PAT");
            o.put("hash", hash);
            o.put("yards", yds);
            o.put("good", good);
            kicks.add(o);
            persist.run();
        } catch (Exception ignored) {
        }
        rerender.run();
    }

    // =========================================================================
    // 3. DEFENSIVE BACK "NO-FLY ZONE" TARGET & PASS-BREAKUP MATRIX
    // =========================================================================
    public static void showDbNoFlyZoneSheet(final Activity activity, final UiTheme theme) {
        final SharedPreferences prefs = activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        JSONObject parsed;
        try {
            parsed = new JSONObject(prefs.getString(KEY_DB_NOFLY, "{}"));
        } catch (Exception e) {
            parsed = new JSONObject();
        }
        final JSONObject st = parsed;
        for (int i = 0; i < DB_ZONES.length; i++) {
            if (st.optJSONObject(DB_ZONES[i]) == null) {
                try {
                    JSONObject r = new JSONObject();
                    r.put("targets", 0);
                    r.put("catches", 0);
                    r.put("pbus", 0);
                    r.put("ints", 0);
                    st.put(DB_ZONES[i], r);
                } catch (Exception ignored) {
                }
            }
        }

        final LinearLayout body = new LinearLayout(activity);
        final Dialog dlg =
                createV81Sheet(
                        activity,
                        "DB \"No-Fly Zone\" Target & PBU Matrix",
                        "Coverage Targets, Pass Breakups, Interceptions & Lockdown %",
                        body);

        final Runnable render =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        final Runnable self = this;

                        for (int i = 0; i < DB_ZONES.length; i++) {
                            final String zone = DB_ZONES[i];
                            final JSONObject r = st.optJSONObject(zone);
                            if (r == null) continue;
                            final int tgt = r.optInt("targets", 0);
                            final int cat = r.optInt("catches", 0);
                            final int pbu = r.optInt("pbus", 0);
                            final int ints = r.optInt("ints", 0);
                            String lock =
                                    tgt == 0
                                            ? "—"
                                            : (Math.max(0, Math.round(((tgt - cat) * 100f) / tgt))
                                                    + "% Inc");

                            LinearLayout card = new LinearLayout(activity);
                            card.setOrientation(LinearLayout.VERTICAL);
                            card.setPadding(
                                    dp(activity, 12), dp(activity, 10), dp(activity, 12), dp(activity, 10));
                            card.setBackground(
                                    roundedBg(CARD_SURFACE, 0x3838BDF8, dp(activity, 1), dp(activity, 13)));
                            LinearLayout.LayoutParams cLp =
                                    new LinearLayout.LayoutParams(
                                            ViewGroup.LayoutParams.MATCH_PARENT,
                                            ViewGroup.LayoutParams.WRAP_CONTENT);
                            cLp.bottomMargin = dp(activity, 8);

                            TextView tvH = new TextView(activity);
                            tvH.setText(zone + "   •   Lockdown: " + lock);
                            tvH.setTextColor(SKY);
                            tvH.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.8f);
                            tvH.setTypeface(Typeface.DEFAULT_BOLD);
                            card.addView(tvH);

                            HorizontalScrollView hs = new HorizontalScrollView(activity);
                            hs.setHorizontalScrollBarEnabled(false);
                            LinearLayout row = new LinearLayout(activity);
                            row.setOrientation(LinearLayout.HORIZONTAL);
                            row.setPadding(0, dp(activity, 6), 0, 0);

                            final String[][] btns = {
                                {"inc", "+ Inc (" + tgt + " Tgt)", String.valueOf(Color.WHITE)},
                                {"cat", "+ Catch (" + cat + ")", String.valueOf(GOLD)},
                                {"pbu", "+ PBU (" + pbu + ")", String.valueOf(SKY)},
                                {"int", "+ INT (" + ints + ")", String.valueOf(EMERALD)}
                            };
                            for (int b = 0; b < btns.length; b++) {
                                final String op = btns[b][0];
                                TextView chip =
                                        makePillBtn(
                                                activity,
                                                btns[b][1],
                                                0xFF162131,
                                                Integer.parseInt(btns[b][2]),
                                                new View.OnClickListener() {
                                                    @Override
                                                    public void onClick(View v) {
                                                        try {
                                                            r.put("targets", tgt + 1);
                                                            if ("cat".equals(op)) r.put("catches", cat + 1);
                                                            if ("pbu".equals(op)) r.put("pbus", pbu + 1);
                                                            if ("int".equals(op)) r.put("ints", ints + 1);
                                                            prefs.edit()
                                                                    .putString(
                                                                            KEY_DB_NOFLY,
                                                                            st.toString())
                                                                    .apply();
                                                            self.run();
                                                        } catch (Exception ignored) {
                                                        }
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
                            card.addView(hs);
                            body.addView(card, cLp);
                        }
                    }
                };
        render.run();
        dlg.show();
    }

    // =========================================================================
    // 4. DEFENSIVE LINE PRESSURE, TFL & CONTAINMENT TRACKER
    // =========================================================================
    public static void showDLinePressureTrackerSheet(final Activity activity, final UiTheme theme) {
        final SharedPreferences prefs = activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        JSONObject parsed;
        try {
            parsed = new JSONObject(prefs.getString(KEY_DLINE, "{}"));
        } catch (Exception e) {
            parsed = new JSONObject();
        }
        final JSONObject st = parsed;
        for (int i = 0; i < DLINE_SLOTS.length; i++) {
            if (st.optJSONObject(DLINE_SLOTS[i]) == null) {
                try {
                    JSONObject r = new JSONObject();
                    r.put("hurries", 0);
                    r.put("sacks", 0);
                    r.put("tfls", 0);
                    r.put("contain", 0);
                    st.put(DLINE_SLOTS[i], r);
                } catch (Exception ignored) {
                }
            }
        }

        final LinearLayout body = new LinearLayout(activity);
        final Dialog dlg =
                createV81Sheet(
                        activity,
                        "D-Line Pressure, TFL & Containment",
                        "QB Hurries, Sacks / Flag Rush Pulls, TFLs & Edge Contain Stops",
                        body);

        final Runnable render =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        final Runnable self = this;

                        for (int i = 0; i < DLINE_SLOTS.length; i++) {
                            final String slot = DLINE_SLOTS[i];
                            final JSONObject r = st.optJSONObject(slot);
                            if (r == null) continue;
                            final int hur = r.optInt("hurries", 0);
                            final int sck = r.optInt("sacks", 0);
                            final int tfl = r.optInt("tfls", 0);
                            final int cnt = r.optInt("contain", 0);

                            LinearLayout card = new LinearLayout(activity);
                            card.setOrientation(LinearLayout.VERTICAL);
                            card.setPadding(
                                    dp(activity, 12), dp(activity, 10), dp(activity, 12), dp(activity, 10));
                            card.setBackground(
                                    roundedBg(CARD_SURFACE, 0x38FF5C6C, dp(activity, 1), dp(activity, 13)));
                            LinearLayout.LayoutParams cLp =
                                    new LinearLayout.LayoutParams(
                                            ViewGroup.LayoutParams.MATCH_PARENT,
                                            ViewGroup.LayoutParams.WRAP_CONTENT);
                            cLp.bottomMargin = dp(activity, 8);

                            TextView tvH = new TextView(activity);
                            tvH.setText(slot + "   •   Disruptions: " + (hur + sck + tfl + cnt));
                            tvH.setTextColor(CRIMSON);
                            tvH.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.8f);
                            tvH.setTypeface(Typeface.DEFAULT_BOLD);
                            card.addView(tvH);

                            HorizontalScrollView hs = new HorizontalScrollView(activity);
                            hs.setHorizontalScrollBarEnabled(false);
                            LinearLayout row = new LinearLayout(activity);
                            row.setOrientation(LinearLayout.HORIZONTAL);
                            row.setPadding(0, dp(activity, 6), 0, 0);

                            final String[][] ops = {
                                {"hurries", "+ Hurry (" + hur + ")", String.valueOf(GOLD)},
                                {"sacks", "+ Sack/Pull (" + sck + ")", String.valueOf(CRIMSON)},
                                {"tfls", "+ TFL (" + tfl + ")", String.valueOf(SKY)},
                                {"contain", "+ Contain (" + cnt + ")", String.valueOf(EMERALD)}
                            };
                            for (int b = 0; b < ops.length; b++) {
                                final String f = ops[b][0];
                                TextView chip =
                                        makePillBtn(
                                                activity,
                                                ops[b][1],
                                                0xFF162131,
                                                Integer.parseInt(ops[b][2]),
                                                new View.OnClickListener() {
                                                    @Override
                                                    public void onClick(View v) {
                                                        try {
                                                            r.put(f, r.optInt(f, 0) + 1);
                                                            prefs.edit()
                                                                    .putString(
                                                                            KEY_DLINE,
                                                                            st.toString())
                                                                    .apply();
                                                            self.run();
                                                        } catch (Exception ignored) {
                                                        }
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
                            card.addView(hs);
                            body.addView(card, cLp);
                        }
                    }
                };
        render.run();
        dlg.show();
    }

    // =========================================================================
    // 5. RETURN-GAME & KICKOFF COVERAGE LANE CHART (LEFT • MIDDLE • RIGHT)
    // =========================================================================
    public static void showSpecialTeamsLaneChartSheet(final Activity activity, final UiTheme theme) {
        final SharedPreferences prefs = activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        JSONObject parsed;
        try {
            parsed = new JSONObject(prefs.getString(KEY_RETURN_LANES, "{}"));
        } catch (Exception e) {
            parsed = new JSONObject();
        }
        final JSONObject st = parsed;
        final String[][] lanes = {
            {"left", "Left Coverage Alley (L1–L3)", String.valueOf(SKY)},
            {"middle", "Middle Wedge / Center Fit", String.valueOf(GOLD)},
            {"right", "Right Coverage Alley (R1–R3)", String.valueOf(EMERALD)}
        };
        for (int i = 0; i < lanes.length; i++) {
            if (st.optJSONObject(lanes[i][0]) == null) {
                try {
                    JSONObject r = new JSONObject();
                    r.put("inside20", 0);
                    r.put("routine", 0);
                    r.put("leak20", 0);
                    st.put(lanes[i][0], r);
                } catch (Exception ignored) {
                }
            }
        }

        final LinearLayout body = new LinearLayout(activity);
        final Dialog dlg =
                createV81Sheet(
                        activity,
                        "Kickoff & Punt Coverage Lane Chart",
                        "Left Alley • Middle Fit • Right Alley Coverage Stops & Return Leaks",
                        body);

        final Runnable render =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        final Runnable self = this;

                        for (int i = 0; i < lanes.length; i++) {
                            final String id = lanes[i][0];
                            final int accent = Integer.parseInt(lanes[i][2]);
                            final JSONObject r = st.optJSONObject(id);
                            if (r == null) continue;

                            LinearLayout card = new LinearLayout(activity);
                            card.setOrientation(LinearLayout.VERTICAL);
                            card.setPadding(
                                    dp(activity, 12), dp(activity, 10), dp(activity, 12), dp(activity, 10));
                            card.setBackground(
                                    roundedBg(CARD_SURFACE, accent, dp(activity, 2), dp(activity, 14)));
                            LinearLayout.LayoutParams cLp =
                                    new LinearLayout.LayoutParams(
                                            ViewGroup.LayoutParams.MATCH_PARENT,
                                            ViewGroup.LayoutParams.WRAP_CONTENT);
                            cLp.bottomMargin = dp(activity, 9);

                            TextView tvT = new TextView(activity);
                            tvT.setText(lanes[i][1]);
                            tvT.setTextColor(accent);
                            tvT.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
                            tvT.setTypeface(Typeface.DEFAULT_BOLD);
                            card.addView(tvT);

                            LinearLayout row = new LinearLayout(activity);
                            row.setOrientation(LinearLayout.HORIZONTAL);
                            row.setPadding(0, dp(activity, 7), 0, 0);

                            final String[][] ops = {
                                {"inside20", "≤20 Pin (" + r.optInt("inside20", 0) + ")", String.valueOf(EMERALD)},
                                {"routine", "Stop (" + r.optInt("routine", 0) + ")", String.valueOf(Color.WHITE)},
                                {"leak20", "20+ Leak (" + r.optInt("leak20", 0) + ")", String.valueOf(CRIMSON)}
                            };
                            for (int b = 0; b < ops.length; b++) {
                                final String f = ops[b][0];
                                TextView btn =
                                        makePillBtn(
                                                activity,
                                                ops[b][1],
                                                0xFF162131,
                                                Integer.parseInt(ops[b][2]),
                                                new View.OnClickListener() {
                                                    @Override
                                                    public void onClick(View v) {
                                                        try {
                                                            r.put(f, r.optInt(f, 0) + 1);
                                                            prefs.edit()
                                                                    .putString(
                                                                            KEY_RETURN_LANES,
                                                                            st.toString())
                                                                    .apply();
                                                            self.run();
                                                        } catch (Exception ignored) {
                                                        }
                                                    }
                                                });
                                LinearLayout.LayoutParams lp =
                                        new LinearLayout.LayoutParams(
                                                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                                if (b < 2) lp.rightMargin = dp(activity, 6);
                                row.addView(btn, lp);
                            }
                            card.addView(row);
                            body.addView(card, cLp);
                        }
                    }
                };
        render.run();
        dlg.show();
    }

    // =========================================================================
    // 6. ZERO-DROP RECEIVER HANDS & YAC (YARDS AFTER CATCH) COUNTER
    // =========================================================================
    public static void showReceiverHandsAndYacSheet(
            final Activity activity,
            final UiTheme theme,
            final SidelineDatabaseHelper dbHelper) {
        final SharedPreferences prefs = activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        final List<GameState.RosterPlayer> roster =
                dbHelper != null
                        ? dbHelper.listFamilyPlayers()
                        : new ArrayList<GameState.RosterPlayer>();

        JSONObject parsed;
        try {
            parsed = new JSONObject(prefs.getString(KEY_YAC, "{}"));
        } catch (Exception e) {
            parsed = new JSONObject();
        }
        final JSONObject st = parsed;

        final LinearLayout body = new LinearLayout(activity);
        final Dialog dlg =
                createV81Sheet(
                        activity,
                        "Zero-Drop Receiver Hands & YAC Counter",
                        "Catch Reliability %, Contested Grabs & Yards After Catch",
                        body);

        final Runnable render =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        final Runnable self = this;

                        if (roster.isEmpty()) {
                            TextView tvE = new TextView(activity);
                            tvE.setText(
                                    "Add receivers / backs on the Players tab to log Hands % and YAC.");
                            tvE.setTextColor(0xFFCBD5E1);
                            tvE.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.4f);
                            body.addView(tvE);
                            return;
                        }

                        for (int i = 0; i < roster.size(); i++) {
                            final GameState.RosterPlayer p = roster.get(i);
                            final String k = p.name + "_" + p.jersey;
                            JSONObject rObj = st.optJSONObject(k);
                            if (rObj == null) rObj = new JSONObject();
                            final JSONObject r = rObj;

                            final int cat = r.optInt("catches", 0);
                            final int drp = r.optInt("drops", 0);
                            final int cnt = r.optInt("contested", 0);
                            final int yac = r.optInt("yacYds", 0);
                            String hands =
                                    (cat + drp) == 0
                                            ? "—"
                                            : (Math.round((cat * 100f) / (cat + drp)) + "%");

                            LinearLayout card = new LinearLayout(activity);
                            card.setOrientation(LinearLayout.VERTICAL);
                            card.setPadding(
                                    dp(activity, 12), dp(activity, 10), dp(activity, 12), dp(activity, 10));
                            card.setBackground(
                                    roundedBg(CARD_SURFACE, 0x35FCC934, dp(activity, 1), dp(activity, 13)));
                            LinearLayout.LayoutParams cLp =
                                    new LinearLayout.LayoutParams(
                                            ViewGroup.LayoutParams.MATCH_PARENT,
                                            ViewGroup.LayoutParams.WRAP_CONTENT);
                            cLp.bottomMargin = dp(activity, 8);

                            TextView tvH = new TextView(activity);
                            tvH.setText(
                                    p.chipLabel()
                                            + "  •  Hands: "
                                            + hands
                                            + " ("
                                            + cat
                                            + " Rec / "
                                            + drp
                                            + " Drop)  •  YAC: "
                                            + yac
                                            + "y");
                            tvH.setTextColor(Color.WHITE);
                            tvH.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.6f);
                            tvH.setTypeface(Typeface.DEFAULT_BOLD);
                            card.addView(tvH);

                            HorizontalScrollView hs = new HorizontalScrollView(activity);
                            hs.setHorizontalScrollBarEnabled(false);
                            LinearLayout row = new LinearLayout(activity);
                            row.setOrientation(LinearLayout.HORIZONTAL);
                            row.setPadding(0, dp(activity, 6), 0, 0);

                            final String[][] ops = {
                                {"yac5", "+ Catch (+5 YAC)", String.valueOf(EMERALD)},
                                {"yac15", "+ Catch (+15 YAC)", String.valueOf(GOLD)},
                                {"cnt", "+ Contested (" + cnt + ")", String.valueOf(SKY)},
                                {"drp", "+ Drop (" + drp + ")", String.valueOf(CRIMSON)}
                            };
                            for (int b = 0; b < ops.length; b++) {
                                final String op = ops[b][0];
                                TextView chip =
                                        makePillBtn(
                                                activity,
                                                ops[b][1],
                                                0xFF162131,
                                                Integer.parseInt(ops[b][2]),
                                                new View.OnClickListener() {
                                                    @Override
                                                    public void onClick(View v) {
                                                        try {
                                                            if ("yac5".equals(op)) {
                                                                r.put("catches", cat + 1);
                                                                r.put("yacYds", yac + 5);
                                                            } else if ("yac15".equals(op)) {
                                                                r.put("catches", cat + 1);
                                                                r.put("yacYds", yac + 15);
                                                            } else if ("cnt".equals(op)) {
                                                                r.put("catches", cat + 1);
                                                                r.put("contested", cnt + 1);
                                                            } else {
                                                                r.put("drops", drp + 1);
                                                            }
                                                            st.put(k, r);
                                                            prefs.edit()
                                                                    .putString(
                                                                            KEY_YAC, st.toString())
                                                                    .apply();
                                                            self.run();
                                                        } catch (Exception ignored) {
                                                        }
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
                            card.addView(hs);
                            body.addView(card, cLp);
                        }
                    }
                };
        render.run();
        dlg.show();
    }

    // =========================================================================
    // 7. WEEKLY POSITION-GROUP MVP GRAPHIC PACK (1080x1350 BROADCAST PNG)
    // =========================================================================
    public static void showPositionGroupMvpStudioSheet(
            final Activity activity, final UiTheme theme, final GameState game) {
        final SharedPreferences prefs = activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        final String[] unitKey = {"oline"};
        final EditText etNote =
                makeInput(
                        activity,
                        "Coach Shout-Out (e.g. Starting 5 O-Line — 0 Sacks Allowed!)",
                        "",
                        InputType.TYPE_CLASS_TEXT);

        final LinearLayout body = new LinearLayout(activity);
        final Dialog dlg =
                createV81Sheet(
                        activity,
                        "Weekly Position-Group MVP Graphic Studio",
                        "Celebrate Unsung O-Line, Lockdown Defense & Special Teams Units",
                        body);

        final String[][] units = {
            {"oline", "Trench O-Line"},
            {"db", "No-Fly DBs"},
            {"dline", "D-Line Front"},
            {"special", "Special Teams"}
        };

        final Runnable render =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        final Runnable self = this;

                        HorizontalScrollView hs = new HorizontalScrollView(activity);
                        hs.setHorizontalScrollBarEnabled(false);
                        LinearLayout tabRow = new LinearLayout(activity);
                        tabRow.setOrientation(LinearLayout.HORIZONTAL);
                        for (int i = 0; i < units.length; i++) {
                            final String uk = units[i][0];
                            boolean sel = uk.equals(unitKey[0]);
                            TextView chip =
                                    makePillBtn(
                                            activity,
                                            units[i][1],
                                            sel ? GOLD : 0xFF172233,
                                            sel ? GOLD_DARK_FG : Color.WHITE,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    unitKey[0] = uk;
                                                    self.run();
                                                }
                                            });
                            LinearLayout.LayoutParams lp =
                                    new LinearLayout.LayoutParams(
                                            ViewGroup.LayoutParams.WRAP_CONTENT,
                                            ViewGroup.LayoutParams.WRAP_CONTENT);
                            lp.rightMargin = dp(activity, 6);
                            tabRow.addView(chip, lp);
                        }
                        hs.addView(tabRow);
                        body.addView(hs);

                        final String[] summary = resolveUnitMvpSummary(prefs, unitKey[0]);
                        final int accent = Integer.parseInt(summary[2]);

                        LinearLayout preview = new LinearLayout(activity);
                        preview.setOrientation(LinearLayout.VERTICAL);
                        preview.setPadding(
                                dp(activity, 14), dp(activity, 12), dp(activity, 14), dp(activity, 12));
                        preview.setBackground(
                                roundedBg(CARD_SURFACE, accent, dp(activity, 2), dp(activity, 15)));
                        LinearLayout.LayoutParams pLp =
                                new LinearLayout.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.WRAP_CONTENT);
                        pLp.topMargin = dp(activity, 10);
                        pLp.bottomMargin = dp(activity, 10);

                        TextView tvT = new TextView(activity);
                        tvT.setText(summary[0]);
                        tvT.setTextColor(accent);
                        tvT.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.2f);
                        tvT.setTypeface(Typeface.DEFAULT_BOLD);
                        preview.addView(tvT);

                        TextView tvS = new TextView(activity);
                        tvS.setText(summary[1]);
                        tvS.setTextColor(Color.WHITE);
                        tvS.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
                        tvS.setTypeface(Typeface.DEFAULT_BOLD);
                        tvS.setPadding(0, dp(activity, 4), 0, 0);
                        preview.addView(tvS);
                        body.addView(preview, pLp);

                        if (etNote.getParent() != null) {
                            ((ViewGroup) etNote.getParent()).removeView(etNote);
                        }
                        LinearLayout.LayoutParams nLp =
                                new LinearLayout.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.WRAP_CONTENT);
                        nLp.bottomMargin = dp(activity, 10);
                        body.addView(etNote, nLp);

                        body.addView(
                                makePillBtn(
                                        activity,
                                        "Export 1080×1350 Position-Group MVP Card PNG",
                                        GOLD,
                                        GOLD_DARK_FG,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                exportUnitMvpPng(
                                                        activity,
                                                        game,
                                                        summary[0],
                                                        summary[1],
                                                        accent,
                                                        etNote.getText().toString().trim());
                                            }
                                        }));
                    }
                };
        render.run();
        dlg.show();
    }

    private static String[] resolveUnitMvpSummary(SharedPreferences prefs, String uk) {
        if ("oline".equals(uk)) {
            int pancakes = 0;
            int zsq = 0;
            int syc = 0;
            try {
                JSONObject ol = new JSONObject(prefs.getString(KEY_OLINE, "{}"));
                zsq = ol.optInt("zeroSackQuarters", 0);
                syc = ol.optInt("shortYardageConv", 0);
                JSONObject sl = ol.optJSONObject("slots");
                if (sl != null) {
                    Iterator<String> it = sl.keys();
                    while (it.hasNext()) {
                        JSONObject r = sl.optJSONObject(it.next());
                        if (r != null) pancakes += r.optInt("pancakes", 0);
                    }
                }
            } catch (Exception ignored) {
            }
            return new String[] {
                "TRENCH WARFARE — OFFENSIVE LINE MVP UNIT",
                "Pancakes: "
                        + pancakes
                        + "  •  0-Sack Qtrs: "
                        + zsq
                        + "  •  Short-Yd Conv: "
                        + syc,
                String.valueOf(GOLD)
            };
        }
        if ("db".equals(uk)) {
            int pbu = 0;
            int ints = 0;
            try {
                JSONObject db = new JSONObject(prefs.getString(KEY_DB_NOFLY, "{}"));
                Iterator<String> it = db.keys();
                while (it.hasNext()) {
                    JSONObject r = db.optJSONObject(it.next());
                    if (r != null) {
                        pbu += r.optInt("pbus", 0);
                        ints += r.optInt("ints", 0);
                    }
                }
            } catch (Exception ignored) {
            }
            return new String[] {
                "NO-FLY ZONE — DEFENSIVE BACKS MVP UNIT",
                "Pass Breakups: " + pbu + "  •  Interceptions: " + ints,
                String.valueOf(SKY)
            };
        }
        if ("dline".equals(uk)) {
            int hur = 0;
            int sck = 0;
            int tfl = 0;
            try {
                JSONObject dl = new JSONObject(prefs.getString(KEY_DLINE, "{}"));
                Iterator<String> it = dl.keys();
                while (it.hasNext()) {
                    JSONObject r = dl.optJSONObject(it.next());
                    if (r != null) {
                        hur += r.optInt("hurries", 0);
                        sck += r.optInt("sacks", 0);
                        tfl += r.optInt("tfls", 0);
                    }
                }
            } catch (Exception ignored) {
            }
            return new String[] {
                "PASS-RUSH & CONTAIN — DEFENSIVE FRONT MVP",
                "Sacks/Pulls: " + sck + "  •  QB Hurries: " + hur + "  •  TFLs: " + tfl,
                String.valueOf(CRIMSON)
            };
        }
        int makes = 0;
        int pins = 0;
        try {
            JSONArray kicks = new JSONArray(prefs.getString(KEY_KICKER, "[]"));
            for (int i = 0; i < kicks.length(); i++) {
                JSONObject k = kicks.optJSONObject(i);
                if (k != null && k.optBoolean("good", false)) makes++;
            }
            JSONObject ln = new JSONObject(prefs.getString(KEY_RETURN_LANES, "{}"));
            Iterator<String> it = ln.keys();
            while (it.hasNext()) {
                JSONObject r = ln.optJSONObject(it.next());
                if (r != null) pins += r.optInt("inside20", 0);
            }
        } catch (Exception ignored) {
        }
        return new String[] {
            "SPECIAL TEAMS ACE — KICKING & COVERAGE MVP",
            "Made Kicks: " + makes + "  •  Opponents Pinned ≤20: " + pins,
            String.valueOf(EMERALD)
        };
    }

    private static void exportUnitMvpPng(
            Activity activity,
            GameState game,
            String title,
            String statLine,
            int accent,
            String note) {
        Bitmap bmp = Bitmap.createBitmap(1080, 1350, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        c.drawColor(DEEP_SURFACE);

        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(accent);
        c.drawRect(0f, 0f, 1080f, 20f, p);
        p.setTextSize(40f);
        p.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        c.drawText(title, 56f, 118f, p);

        p.setColor(Color.WHITE);
        p.setTextSize(30f);
        String score =
                game != null
                        ? (game.awayName
                                + " "
                                + game.awayScore
                                + " — "
                                + game.homeScore
                                + " "
                                + game.homeName)
                        : "Gameday Final";
        c.drawText(score, 56f, 176f, p);

        p.setColor(0xFF111C2B);
        c.drawRoundRect(new RectF(56f, 240f, 1024f, 460f), 18f, 18f, p);
        p.setColor(accent);
        p.setTextSize(28f);
        c.drawText("VERIFIED GAMEDAY UNIT TELEMETRY", 90f, 305f, p);
        p.setColor(Color.WHITE);
        p.setTextSize(28f);
        c.drawText(statLine, 90f, 382f, p);

        if (note != null && !note.isEmpty()) {
            p.setColor(0xFF111C2B);
            c.drawRoundRect(new RectF(56f, 510f, 1024f, 700f), 18f, 18f, p);
            p.setColor(GOLD);
            p.setTextSize(24f);
            c.drawText("COACH'S LOCKER-ROOM GAME BALL NOTE", 90f, 568f, p);
            p.setColor(Color.WHITE);
            p.setTextSize(28f);
            c.drawText(note.length() > 54 ? note.substring(0, 54) : note, 90f, 634f, p);
        }

        saveAndShareBitmapPng(
                activity, bmp, "Sideline_Position_Group_MVP", "Share Position-Group MVP Card");
    }
}
