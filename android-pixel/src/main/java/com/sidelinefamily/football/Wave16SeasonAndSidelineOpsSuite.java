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
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;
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
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Sideline Family V7.2 (Wave 16) — Native Android 18 Suite for Google Pixel:
 * 1. On-Device Team Season Dashboard & Record Book (Grouped into separate sections by Organization)
 * 2. Visual Referee Hand-Signal Decoder (Custom Canvas Geometric Referee Mechanics + Active Rulebook Enforcement)
 * 3. Two-Way "Ironman" Load & 3-Platoon Matrix (OFFENSE • DEFENSE • SPECIAL TEAMS Fatigue Monitor + 1080x1350 PNG)
 * 4. Chain-Gang Clip & Line-to-Gain Helper (50/80/100-Yd Clip Lock, Instant FIRST DOWN / SHORT Math & Scoreboard Apply)
 * 5. "Hidden Yardage" & Turnover Margin Scout Card (Real Avg Start Field Position, Walk-Off Punt Swing & TO Margin)
 * 6. Home-Game Concession, Gate, Announcer & Field-Crew Shift Board (Separated by Station + Share Text + 1080x1350 PNG, 0 Calendar Spam)
 * 7. 3rd-Down Stadium Bell & Bluetooth PA Soundboard Deck (16-bit PCM Synthesized Stingers + Player Walk-Up PA Intro)
 * Strictly zero artificial/pre-populated numbers or automatic Google Calendar writes.
 */
public final class Wave16SeasonAndSidelineOpsSuite {

    public interface ChainSpotCallback {
        void onApplyChainSpot(int down, int yardsToGo, int ballOn);
    }

    private static final String PREFS_NAME = "sideline_v72_wave16_suite_v1";
    private static final String KEY_IRONMAN = "ironman_platoon_matrix_json";
    private static final String KEY_CHAIN_CLIP = "chaingang_clip_state_json";
    private static final String KEY_HIDDEN_YDS = "hidden_yardage_card_json";
    private static final String KEY_VOLUNTEER_SHIFTS = "volunteer_concession_shifts_json";

    private static final int GOLD = 0xFFFCC934;
    private static final int GOLD_DARK_FG = 0xFF10161E;
    private static final int EMERALD = 0xFF50E39A;
    private static final int CRIMSON = 0xFFFF5C6C;
    private static final int SKY = 0xFF38BDF8;
    private static final int PURPLE = 0xFFC084FC;
    private static final int ORANGE = 0xFFFB923C;
    private static final int DEEP_SURFACE = 0xFF070B10;
    private static final int CARD_SURFACE = 0xFF0F1722;

    private static final int SAMPLE_RATE = 22050;
    private static final ExecutorService AUDIO_POOL = Executors.newSingleThreadExecutor();

    private Wave16SeasonAndSidelineOpsSuite() {}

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
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.2f);
        tv.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(dp(ctx, 13), dp(ctx, 9), dp(ctx, 13), dp(ctx, 9));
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
        et.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        et.setInputType(inputType);
        et.setPadding(dp(ctx, 12), dp(ctx, 10), dp(ctx, 12), dp(ctx, 10));
        et.setBackground(roundedBg(0xFF131D2B, 0x38FFFFFF, dp(ctx, 1), dp(ctx, 12)));
        return et;
    }

    private static Dialog createV72Sheet(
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

        TextView btnClose =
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
                        });
        hdr.addView(btnClose);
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
    // 1. ON-DEVICE TEAM SEASON DASHBOARD & RECORD BOOK (SEPARATED BY ORGANIZATION)
    // =========================================================================
    private static final class TeamRecordRow {
        final String team;
        int w;
        int l;
        int t;
        int pf;
        int pa;
        int homeW;
        int homeL;
        int awayW;
        int awayL;

        TeamRecordRow(String team) {
            this.team = team;
        }

        int gamesPlayed() {
            return w + l + t;
        }

        int diff() {
            return pf - pa;
        }
    }

    private static List<TeamRecordRow> computeTeamRecords(
            List<SidelineDatabaseHelper.SavedGameSummary> subset) {
        Map<String, TeamRecordRow> map = new LinkedHashMap<>();
        for (int i = 0; i < subset.size(); i++) {
            SidelineDatabaseHelper.SavedGameSummary g = subset.get(i);
            if (g == null) continue;
            String aKey = g.awayName == null || g.awayName.trim().isEmpty() ? "Away" : g.awayName.trim();
            String hKey = g.homeName == null || g.homeName.trim().isEmpty() ? "Home" : g.homeName.trim();
            TeamRecordRow a = map.get(aKey);
            if (a == null) {
                a = new TeamRecordRow(aKey);
                map.put(aKey, a);
            }
            TeamRecordRow h = map.get(hKey);
            if (h == null) {
                h = new TeamRecordRow(hKey);
                map.put(hKey, h);
            }
            a.pf += g.awayScore;
            a.pa += g.homeScore;
            h.pf += g.homeScore;
            h.pa += g.awayScore;
            if (g.awayScore > g.homeScore) {
                a.w++;
                a.awayW++;
                h.l++;
                h.homeL++;
            } else if (g.homeScore > g.awayScore) {
                h.w++;
                h.homeW++;
                a.l++;
                a.awayL++;
            } else {
                a.t++;
                h.t++;
            }
        }
        List<TeamRecordRow> rows = new ArrayList<>(map.values());
        Collections.sort(
                rows,
                new Comparator<TeamRecordRow>() {
                    @Override
                    public int compare(TeamRecordRow o1, TeamRecordRow o2) {
                        if (o2.w != o1.w) return o2.w - o1.w;
                        return o2.diff() - o1.diff();
                    }
                });
        return rows;
    }

    public static void showOrgSeasonDashboardSheet(
            final Activity activity,
            final UiTheme theme,
            final GameState game,
            final SidelineDatabaseHelper dbHelper) {
        final List<SidelineDatabaseHelper.SavedGameSummary> saved =
                dbHelper != null
                        ? dbHelper.listSavedGames()
                        : new ArrayList<SidelineDatabaseHelper.SavedGameSummary>();
        final List<FootballRulesEngine.OrganizationGroup> orgGroups =
                FootballRulesEngine.getOrganizationGroups();
        final String[] activeFilter = {"all"};

        final LinearLayout body = new LinearLayout(activity);
        final Dialog dlg =
                createV72Sheet(
                        activity,
                        "Season Dashboard & Record Book",
                        "Real W-L-T, PPG & Home/Away Splits • Separated by Organization",
                        body);

        final Runnable render =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();

                        HorizontalScrollView chipScroll = new HorizontalScrollView(activity);
                        chipScroll.setHorizontalScrollBarEnabled(false);
                        LinearLayout chipRow = new LinearLayout(activity);
                        chipRow.setOrientation(LinearLayout.HORIZONTAL);

                        boolean allSel = "all".equals(activeFilter[0]);
                        final Runnable self = this;
                        TextView allChip =
                                makePillBtn(
                                        activity,
                                        "All Orgs (" + saved.size() + ")",
                                        allSel ? GOLD : 0xFF162130,
                                        allSel ? GOLD_DARK_FG : Color.WHITE,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                activeFilter[0] = "all";
                                                self.run();
                                            }
                                        });
                        LinearLayout.LayoutParams cLp =
                                new LinearLayout.LayoutParams(
                                        ViewGroup.LayoutParams.WRAP_CONTENT,
                                        ViewGroup.LayoutParams.WRAP_CONTENT);
                        cLp.rightMargin = dp(activity, 8);
                        chipRow.addView(allChip, cLp);

                        for (int i = 0; i < orgGroups.size(); i++) {
                            final FootballRulesEngine.OrganizationGroup grp = orgGroups.get(i);
                            Set<String> idSet = new HashSet<>();
                            for (int j = 0; j < grp.levels.size(); j++) {
                                idSet.add(grp.levels.get(j).id);
                            }
                            int cnt = 0;
                            for (int k = 0; k < saved.size(); k++) {
                                if (idSet.contains(saved.get(k).levelId)) cnt++;
                            }
                            if (cnt == 0) continue;
                            boolean sel = grp.id.equals(activeFilter[0]);
                            TextView chip =
                                    makePillBtn(
                                            activity,
                                            grp.shortLabel + " (" + cnt + ")",
                                            sel ? grp.accentColor : 0xFF162130,
                                            sel ? GOLD_DARK_FG : Color.WHITE,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    activeFilter[0] = grp.id;
                                                    self.run();
                                                }
                                            });
                            LinearLayout.LayoutParams lp =
                                    new LinearLayout.LayoutParams(
                                            ViewGroup.LayoutParams.WRAP_CONTENT,
                                            ViewGroup.LayoutParams.WRAP_CONTENT);
                            lp.rightMargin = dp(activity, 8);
                            chipRow.addView(chip, lp);
                        }
                        chipScroll.addView(chipRow);
                        body.addView(chipScroll);

                        if (saved.isEmpty()) {
                            LinearLayout emptyCard = new LinearLayout(activity);
                            emptyCard.setOrientation(LinearLayout.VERTICAL);
                            emptyCard.setPadding(
                                    dp(activity, 14),
                                    dp(activity, 14),
                                    dp(activity, 14),
                                    dp(activity, 14));
                            emptyCard.setBackground(
                                    roundedBg(CARD_SURFACE, GOLD, dp(activity, 1), dp(activity, 16)));
                            LinearLayout.LayoutParams eLp =
                                    new LinearLayout.LayoutParams(
                                            ViewGroup.LayoutParams.MATCH_PARENT,
                                            ViewGroup.LayoutParams.WRAP_CONTENT);
                            eLp.topMargin = dp(activity, 12);

                            TextView tvH = new TextView(activity);
                            tvH.setText("0 SAVED GAMES YET — CLEAN 0-0-0 RECORD BOOK");
                            tvH.setTextColor(GOLD);
                            tvH.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
                            tvH.setTypeface(Typeface.DEFAULT_BOLD);
                            emptyCard.addView(tvH);

                            TextView tvP = new TextView(activity);
                            tvP.setText(
                                    "Save any game on the Saved Games tab and this Season Dashboard automatically groups W-L-T standings, PPG averages, Home/Away splits, and score margins into separate Organization sections (zero artificial numbers).");
                            tvP.setTextColor(0xFFCBD5E1);
                            tvP.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.2f);
                            tvP.setPadding(0, dp(activity, 6), 0, 0);
                            emptyCard.addView(tvP);
                            body.addView(emptyCard, eLp);
                            return;
                        }

                        for (int i = 0; i < orgGroups.size(); i++) {
                            FootballRulesEngine.OrganizationGroup grp = orgGroups.get(i);
                            if (!"all".equals(activeFilter[0]) && !grp.id.equals(activeFilter[0])) {
                                continue;
                            }
                            Set<String> idSet = new HashSet<>();
                            for (int j = 0; j < grp.levels.size(); j++) {
                                idSet.add(grp.levels.get(j).id);
                            }
                            List<SidelineDatabaseHelper.SavedGameSummary> gList = new ArrayList<>();
                            for (int k = 0; k < saved.size(); k++) {
                                if (idSet.contains(saved.get(k).levelId)) {
                                    gList.add(saved.get(k));
                                }
                            }
                            if (gList.isEmpty()) continue;

                            LinearLayout secCard = new LinearLayout(activity);
                            secCard.setOrientation(LinearLayout.VERTICAL);
                            secCard.setPadding(
                                    dp(activity, 14),
                                    dp(activity, 12),
                                    dp(activity, 14),
                                    dp(activity, 12));
                            secCard.setBackground(
                                    roundedBg(
                                            CARD_SURFACE,
                                            grp.accentColor,
                                            dp(activity, 2),
                                            dp(activity, 16)));
                            LinearLayout.LayoutParams sLp =
                                    new LinearLayout.LayoutParams(
                                            ViewGroup.LayoutParams.MATCH_PARENT,
                                            ViewGroup.LayoutParams.WRAP_CONTENT);
                            sLp.topMargin = dp(activity, 12);

                            TextView tvOrg = new TextView(activity);
                            tvOrg.setText(
                                    grp.title.toUpperCase(Locale.US)
                                            + "  •  "
                                            + gList.size()
                                            + (gList.size() == 1 ? " GAME" : " GAMES"));
                            tvOrg.setTextColor(grp.accentColor);
                            tvOrg.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.2f);
                            tvOrg.setTypeface(Typeface.DEFAULT_BOLD);
                            secCard.addView(tvOrg);

                            List<TeamRecordRow> records = computeTeamRecords(gList);
                            for (int rIdx = 0; rIdx < records.size(); rIdx++) {
                                TeamRecordRow rec = records.get(rIdx);
                                int gp = Math.max(1, rec.gamesPlayed());
                                String ppgFor = String.format(Locale.US, "%.1f", rec.pf / (double) gp);
                                String ppgAg = String.format(Locale.US, "%.1f", rec.pa / (double) gp);
                                String diffTxt = rec.diff() > 0 ? ("+" + rec.diff()) : String.valueOf(rec.diff());

                                LinearLayout row = new LinearLayout(activity);
                                row.setOrientation(LinearLayout.VERTICAL);
                                row.setPadding(
                                        dp(activity, 10),
                                        dp(activity, 8),
                                        dp(activity, 10),
                                        dp(activity, 8));
                                row.setBackground(
                                        roundedBg(0xFF141F2E, 0x22FFFFFF, dp(activity, 1), dp(activity, 11)));
                                LinearLayout.LayoutParams rLp =
                                        new LinearLayout.LayoutParams(
                                                ViewGroup.LayoutParams.MATCH_PARENT,
                                                ViewGroup.LayoutParams.WRAP_CONTENT);
                                rLp.topMargin = dp(activity, 8);

                                TextView line1 = new TextView(activity);
                                line1.setText(
                                        rec.team
                                                + "   •   "
                                                + rec.w
                                                + "-"
                                                + rec.l
                                                + (rec.t > 0 ? ("-" + rec.t) : "")
                                                + "   (Diff "
                                                + diffTxt
                                                + ")");
                                line1.setTextColor(Color.WHITE);
                                line1.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
                                line1.setTypeface(Typeface.DEFAULT_BOLD);
                                row.addView(line1);

                                TextView line2 = new TextView(activity);
                                line2.setText(
                                        "PPG: "
                                                + ppgFor
                                                + " Scored / "
                                                + ppgAg
                                                + " Allowed   •   Home "
                                                + rec.homeW
                                                + "-"
                                                + rec.homeL
                                                + "  |  Away "
                                                + rec.awayW
                                                + "-"
                                                + rec.awayL);
                                line2.setTextColor(0xFF94A3B8);
                                line2.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
                                row.addView(line2);

                                secCard.addView(row, rLp);
                            }

                            body.addView(secCard, sLp);
                        }
                    }
                };
        render.run();
        dlg.show();
    }

    // =========================================================================
    // 2. VISUAL REFEREE HAND-SIGNAL DECODER (GEOMETRIC CANVAS + RULEBOOK)
    // =========================================================================
    private static final class RefSignalDiagramView extends View {
        private final String signalId;
        private final Paint pHead = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint pBody = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint pDash = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF box = new RectF();

        RefSignalDiagramView(Context ctx, String signalId, int accent) {
            super(ctx);
            this.signalId = signalId;
            pHead.setStyle(Paint.Style.STROKE);
            pHead.setStrokeWidth(dp(ctx, 2.4f));
            pHead.setColor(GOLD);

            pBody.setStyle(Paint.Style.STROKE);
            pBody.setStrokeWidth(dp(ctx, 2.8f));
            pBody.setStrokeCap(Paint.Cap.ROUND);
            pBody.setStrokeJoin(Paint.Join.ROUND);
            pBody.setColor(accent);

            pDash.setStyle(Paint.Style.STROKE);
            pDash.setStrokeWidth(dp(ctx, 2.3f));
            pDash.setColor(GOLD);
            pDash.setPathEffect(new DashPathEffect(new float[] {dp(ctx, 4), dp(ctx, 3)}, 0));
        }

        @Override
        protected void onDraw(Canvas c) {
            super.onDraw(c);
            float w = getWidth();
            float h = getHeight();
            box.set(2, 2, w - 2, h - 2);
            Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
            bg.setColor(0xFF081019);
            c.drawRoundRect(box, dp(getContext(), 10), dp(getContext(), 10), bg);

            float cx = w * 0.5f;
            float headY = h * 0.34f;
            float headR = Math.min(w, h) * 0.11f;
            c.drawCircle(cx, headY, headR, pHead);
            // Torso
            c.drawLine(cx, headY + headR, cx, h * 0.84f, pBody);

            float shY = headY + headR + h * 0.08f;
            if ("touchdown".equals(signalId)) {
                c.drawLine(cx - w * 0.12f, shY, cx - w * 0.18f, h * 0.12f, pBody);
                c.drawLine(cx + w * 0.12f, shY, cx + w * 0.18f, h * 0.12f, pBody);
                c.drawLine(cx - w * 0.12f, shY, cx + w * 0.12f, shY, pBody);
            } else if ("holding".equals(signalId)) {
                c.drawLine(cx - w * 0.18f, shY, cx, shY + h * 0.13f, pBody);
                c.drawLine(cx + w * 0.18f, shY, cx + w * 0.03f, shY + h * 0.08f, pBody);
            } else if ("false_start".equals(signalId)) {
                c.drawCircle(cx, shY + h * 0.1f, Math.min(w, h) * 0.16f, pDash);
            } else if ("dpi".equals(signalId)) {
                c.drawLine(cx, shY, cx + w * 0.27f, shY - h * 0.04f, pBody);
                c.drawLine(cx, shY + h * 0.08f, cx + w * 0.27f, shY + h * 0.06f, pBody);
                c.drawLine(cx + w * 0.29f, shY - h * 0.11f, cx + w * 0.29f, shY + h * 0.14f, pHead);
            } else if ("flag_guard".equals(signalId)) {
                c.drawLine(cx, shY, cx - w * 0.20f, shY + h * 0.22f, pBody);
                c.drawLine(cx, shY, cx + w * 0.18f, shY + h * 0.30f, pBody);
            } else if ("illegal_blitz".equals(signalId)) {
                Path arm = new Path();
                arm.moveTo(cx, shY);
                arm.lineTo(cx - w * 0.18f, headY - headR * 0.6f);
                arm.lineTo(cx - w * 0.03f, headY - headR * 1.2f);
                c.drawPath(arm, pBody);
                c.drawLine(cx, shY + h * 0.03f, cx + w * 0.28f, shY + h * 0.03f, pBody);
            } else if ("safety".equals(signalId)) {
                c.drawLine(cx - w * 0.15f, shY, cx, h * 0.10f, pBody);
                c.drawLine(cx + w * 0.15f, shY, cx, h * 0.10f, pBody);
            } else {
                // Unsportsmanlike / Personal Foul
                c.drawLine(cx - w * 0.32f, shY, cx + w * 0.32f, shY, pBody);
            }
        }
    }

    public static void showRefereeHandSignalDecoderSheet(
            final Activity activity, final UiTheme theme, final GameState game) {
        final FootballRulesEngine.LevelSpec lvl =
                FootballRulesEngine.getLevelById(game != null ? game.levelId : "youth_flag");
        LinearLayout body = new LinearLayout(activity);
        Dialog dlg =
                createV72Sheet(
                        activity,
                        "Visual Referee Hand-Signal Decoder",
                        "Official Mechanics + " + lvl.shortName + " Enforcement",
                        body);

        TextView banner = new TextView(activity);
        banner.setText("Active Rulebook Enforcement: " + lvl.fullName);
        banner.setTextColor(GOLD);
        banner.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.2f);
        banner.setTypeface(Typeface.DEFAULT_BOLD);
        banner.setPadding(dp(activity, 12), dp(activity, 10), dp(activity, 12), dp(activity, 10));
        banner.setBackground(roundedBg(0xFF15202E, 0x55FCC934, dp(activity, 1), dp(activity, 12)));
        body.addView(banner);

        String lid = lvl.id;
        String[][] sigs = {
            {
                "touchdown",
                "Touchdown / Field Goal Good",
                "Both arms extended straight vertically above the head, palms facing inward.",
                "Awards +6 Touchdown (or +3 Field Goal) under " + lvl.shortName + ".",
                String.valueOf(EMERALD)
            },
            {
                "holding",
                "Offensive / Defensive Holding",
                "Grasping one wrist with the opposite hand in front of the chest.",
                lid.contains("flag")
                        ? (lvl.shortName + ": Defensive holding/tackling is +10 yds & Automatic 1st Down.")
                        : (lvl.shortName + ": Offense Holding = -10 yds (replay down); Defense Holding = +5/+10 yds & Auto 1st."),
                String.valueOf(SKY)
            },
            {
                "false_start",
                "False Start / Encroachment",
                "Two fists rotating around each other horizontally in front of chest after dead-ball whistle.",
                lvl.shortName + ": Dead-ball foul, 5 yards from succeeding spot, replay current down.",
                String.valueOf(GOLD)
            },
            {
                "dpi",
                "Pass Interference (OPI / DPI)",
                "Both hands pushed forward from shoulders with palms vertical.",
                "pro_nfl".equals(lid)
                        ? "NFL Rulebook: DPI is a Spot Foul + Automatic 1st Down (1-yd line if in endzone)."
                        : (lvl.shortName + ": 15-yard penalty (10 yds in Youth Flag) + Automatic 1st Down on DPI."),
                String.valueOf(CRIMSON)
            },
            {
                "flag_guard",
                "Flag Guarding / Diving (Flag)",
                "One arm held across waist while opposite hand chops downward past hip flag.",
                "bayfl_flag".equals(lid)
                        ? "BAYFL 8v8 Flag: Spot foul (-5 yds) + Loss of Down when shielding flags."
                        : "Youth / Adult Flag: -5 yards from spot of foul + Loss of Down.",
                String.valueOf(GOLD)
            },
            {
                "illegal_blitz",
                "Illegal Blitz / Rush Violation (BAYFL & Flag)",
                "Hand tapping top of head followed by pointing toward defensive backfield.",
                lid.startsWith("bayfl_mighty")
                        ? "BAYFL Mighty Mites Bylaw: NO BLITZING ALLOWED — 15-yard penalty + Head Coach Warning!"
                        : (lid.contains("flag")
                                ? "Flag Rulebook: Rusher must start 7+ yards behind LOS (+5 yds & Auto 1st)."
                                : (lvl.shortName + ": Standard blitzing permitted unless restricted by local youth age rule.")),
                String.valueOf(CRIMSON)
            },
            {
                "safety",
                "Safety (+2 Defense)",
                "Palms pressed together overhead forming a triangle peak above the referee's head.",
                lvl.shortName + ": +2 points to Defense + free-kick / turnover of possession.",
                String.valueOf(GOLD)
            },
            {
                "unsportsmanlike",
                "Unsportsmanlike / Personal Foul",
                "Arms extended horizontally out to both sides (or wrist chop overhead).",
                lvl.shortName + ": 15-yard penalty; 2 unsportsmanlike fouls = automatic disqualification.",
                String.valueOf(CRIMSON)
            }
        };

        for (int i = 0; i < sigs.length; i++) {
            String[] s = sigs[i];
            int accent = Integer.parseInt(s[4]);

            LinearLayout card = new LinearLayout(activity);
            card.setOrientation(LinearLayout.HORIZONTAL);
            card.setGravity(Gravity.CENTER_VERTICAL);
            card.setPadding(dp(activity, 12), dp(activity, 10), dp(activity, 12), dp(activity, 10));
            card.setBackground(roundedBg(CARD_SURFACE, 0x26FFFFFF, dp(activity, 1), dp(activity, 14)));
            LinearLayout.LayoutParams cLp =
                    new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT);
            cLp.topMargin = dp(activity, 9);

            RefSignalDiagramView diagram = new RefSignalDiagramView(activity, s[0], accent);
            LinearLayout.LayoutParams dLp =
                    new LinearLayout.LayoutParams(dp(activity, 66), dp(activity, 58));
            dLp.rightMargin = dp(activity, 12);
            card.addView(diagram, dLp);

            LinearLayout copy = new LinearLayout(activity);
            copy.setOrientation(LinearLayout.VERTICAL);

            TextView tvT = new TextView(activity);
            tvT.setText(s[1]);
            tvT.setTextColor(Color.WHITE);
            tvT.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
            tvT.setTypeface(Typeface.DEFAULT_BOLD);
            copy.addView(tvT);

            TextView tvM = new TextView(activity);
            tvM.setText(s[2]);
            tvM.setTextColor(0xFF94A3B8);
            tvM.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.4f);
            copy.addView(tvM);

            TextView tvR = new TextView(activity);
            tvR.setText(s[3]);
            tvR.setTextColor(EMERALD);
            tvR.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.6f);
            tvR.setTypeface(Typeface.DEFAULT_BOLD);
            tvR.setPadding(0, dp(activity, 3), 0, 0);
            copy.addView(tvR);

            card.addView(copy, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            body.addView(card, cLp);
        }

        dlg.show();
    }

    // =========================================================================
    // 3. TWO-WAY "IRONMAN" LOAD & 3-PLATOON MATRIX (OFFENSE • DEFENSE • ST)
    // =========================================================================
    public static void showTwoWayIronmanMatrixSheet(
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
            parsed = new JSONObject(prefs.getString(KEY_IRONMAN, "{}"));
        } catch (Exception e) {
            parsed = new JSONObject();
        }
        final JSONObject platoonMap = parsed;

        final LinearLayout body = new LinearLayout(activity);
        final Dialog dlg =
                createV72Sheet(
                        activity,
                        "Two-Way \"Ironman\" & 3-Platoon Matrix",
                        "Offense • Defense • Special Teams Load & Breather Rotation",
                        body);

        final Runnable render =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        final Runnable self = this;

                        int ironmanCount = 0;
                        for (int i = 0; i < roster.size(); i++) {
                            GameState.RosterPlayer p = roster.get(i);
                            String k = p.name + "_" + p.jersey;
                            JSONObject r = platoonMap.optJSONObject(k);
                            boolean off = r != null ? r.optBoolean("off") : "Offense".equalsIgnoreCase(p.unit);
                            boolean def = r != null ? r.optBoolean("def") : "Defense".equalsIgnoreCase(p.unit);
                            boolean st = r != null ? r.optBoolean("st") : "Special".equalsIgnoreCase(p.unit);
                            int ways = (off ? 1 : 0) + (def ? 1 : 0) + (st ? 1 : 0);
                            if (ways >= 2) ironmanCount++;
                        }

                        LinearLayout topBar = new LinearLayout(activity);
                        topBar.setOrientation(LinearLayout.HORIZONTAL);
                        topBar.setGravity(Gravity.CENTER_VERTICAL);
                        topBar.setPadding(
                                dp(activity, 12), dp(activity, 10), dp(activity, 12), dp(activity, 10));
                        topBar.setBackground(
                                roundedBg(CARD_SURFACE, 0x33FCC934, dp(activity, 1), dp(activity, 14)));

                        TextView tvSum = new TextView(activity);
                        tvSum.setText(
                                ironmanCount
                                        + " Two-Way / Ironman athlete(s) assigned to multiple platoons");
                        tvSum.setTextColor(Color.WHITE);
                        tvSum.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.6f);
                        tvSum.setTypeface(Typeface.DEFAULT_BOLD);
                        topBar.addView(
                                tvSum,
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                        TextView btnPng =
                                makePillBtn(
                                        activity,
                                        "Export PNG",
                                        GOLD,
                                        GOLD_DARK_FG,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                exportIronmanMatrixPng(activity, roster, platoonMap);
                                            }
                                        });
                        topBar.addView(btnPng);
                        body.addView(topBar);

                        if (roster.isEmpty()) {
                            TextView tvEmpty = new TextView(activity);
                            tvEmpty.setText(
                                    "Add athletes on the Players tab to assign Offense / Defense / Special Teams platoons and track Two-Way Ironman fatigue.");
                            tvEmpty.setTextColor(0xFFCBD5E1);
                            tvEmpty.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
                            tvEmpty.setPadding(dp(activity, 4), dp(activity, 14), dp(activity, 4), dp(activity, 6));
                            body.addView(tvEmpty);
                            return;
                        }

                        for (int i = 0; i < roster.size(); i++) {
                            final GameState.RosterPlayer p = roster.get(i);
                            final String k = p.name + "_" + p.jersey;
                            JSONObject r = platoonMap.optJSONObject(k);
                            final boolean off =
                                    r != null ? r.optBoolean("off") : "Offense".equalsIgnoreCase(p.unit);
                            final boolean def =
                                    r != null ? r.optBoolean("def") : "Defense".equalsIgnoreCase(p.unit);
                            final boolean st =
                                    r != null ? r.optBoolean("st") : "Special".equalsIgnoreCase(p.unit);
                            int ways = (off ? 1 : 0) + (def ? 1 : 0) + (st ? 1 : 0);

                            int snaps = 0;
                            if (game != null && game.playerSnaps != null) {
                                Integer s1 = game.playerSnaps.get(p.displayTag());
                                Integer s2 = game.playerSnaps.get(p.name);
                                snaps = s1 != null ? s1 : (s2 != null ? s2 : 0);
                            }

                            String badge;
                            int badgeCol;
                            if (ways == 3) {
                                badge = "3-WAY IRONMAN • ROTATE BREATHER";
                                badgeCol = CRIMSON;
                            } else if (ways == 2) {
                                badge = "2-WAY STARTER";
                                badgeCol = GOLD;
                            } else if (ways == 1) {
                                badge = "1-PLATOON FRESH";
                                badgeCol = EMERALD;
                            } else {
                                badge = "READY SUB";
                                badgeCol = SKY;
                            }

                            LinearLayout row = new LinearLayout(activity);
                            row.setOrientation(LinearLayout.VERTICAL);
                            row.setPadding(
                                    dp(activity, 12), dp(activity, 10), dp(activity, 12), dp(activity, 10));
                            row.setBackground(
                                    roundedBg(CARD_SURFACE, badgeCol, dp(activity, 1), dp(activity, 13)));
                            LinearLayout.LayoutParams rLp =
                                    new LinearLayout.LayoutParams(
                                            ViewGroup.LayoutParams.MATCH_PARENT,
                                            ViewGroup.LayoutParams.WRAP_CONTENT);
                            rLp.topMargin = dp(activity, 8);

                            TextView tvName = new TextView(activity);
                            tvName.setText(
                                    (p.jersey.isEmpty() ? "" : ("#" + p.jersey + " "))
                                            + p.name
                                            + " ("
                                            + p.position
                                            + ")  •  "
                                            + snaps
                                            + " snaps");
                            tvName.setTextColor(Color.WHITE);
                            tvName.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.4f);
                            tvName.setTypeface(Typeface.DEFAULT_BOLD);
                            row.addView(tvName);

                            TextView tvBadge = new TextView(activity);
                            tvBadge.setText(badge);
                            tvBadge.setTextColor(badgeCol);
                            tvBadge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
                            tvBadge.setTypeface(Typeface.DEFAULT_BOLD);
                            row.addView(tvBadge);

                            LinearLayout toggles = new LinearLayout(activity);
                            toggles.setOrientation(LinearLayout.HORIZONTAL);
                            toggles.setPadding(0, dp(activity, 7), 0, 0);

                            final String[][] units = {
                                {"off", "OFFENSE"},
                                {"def", "DEFENSE"},
                                {"st", "SPEC TEAMS"}
                            };
                            final boolean[] flags = {off, def, st};
                            for (int u = 0; u < units.length; u++) {
                                final int uIdx = u;
                                boolean active = flags[u];
                                TextView uBtn =
                                        makePillBtn(
                                                activity,
                                                units[u][1],
                                                active ? GOLD : 0xFF172232,
                                                active ? GOLD_DARK_FG : 0xFFDCE6F2,
                                                new View.OnClickListener() {
                                                    @Override
                                                    public void onClick(View v) {
                                                        try {
                                                            JSONObject next = new JSONObject();
                                                            next.put("off", uIdx == 0 ? !off : off);
                                                            next.put("def", uIdx == 1 ? !def : def);
                                                            next.put("st", uIdx == 2 ? !st : st);
                                                            platoonMap.put(k, next);
                                                            prefs.edit()
                                                                    .putString(
                                                                            KEY_IRONMAN,
                                                                            platoonMap.toString())
                                                                    .apply();
                                                            self.run();
                                                        } catch (Exception ignored) {
                                                        }
                                                    }
                                                });
                                LinearLayout.LayoutParams uLp =
                                        new LinearLayout.LayoutParams(
                                                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                                if (u < 2) uLp.rightMargin = dp(activity, 6);
                                toggles.addView(uBtn, uLp);
                            }
                            row.addView(toggles);
                            body.addView(row, rLp);
                        }
                    }
                };
        render.run();
        dlg.show();
    }

    private static void exportIronmanMatrixPng(
            Activity activity, List<GameState.RosterPlayer> roster, JSONObject platoonMap) {
        Bitmap bmp = Bitmap.createBitmap(1080, 1350, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        c.drawColor(DEEP_SURFACE);

        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(GOLD);
        p.setTextSize(38f);
        p.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        c.drawText("3-PLATOON LINEUP & TWO-WAY IRONMAN MATRIX", 56f, 88f, p);

        int lim = Math.min(18, roster.size());
        for (int i = 0; i < lim; i++) {
            GameState.RosterPlayer pl = roster.get(i);
            String k = pl.name + "_" + pl.jersey;
            JSONObject r = platoonMap.optJSONObject(k);
            boolean off = r != null ? r.optBoolean("off") : "Offense".equalsIgnoreCase(pl.unit);
            boolean def = r != null ? r.optBoolean("def") : "Defense".equalsIgnoreCase(pl.unit);
            boolean st = r != null ? r.optBoolean("st") : "Special".equalsIgnoreCase(pl.unit);
            int ways = (off ? 1 : 0) + (def ? 1 : 0) + (st ? 1 : 0);

            float top = 132f + i * 62f;
            p.setColor(0xFF111B28);
            c.drawRoundRect(new RectF(56f, top, 1024f, top + 50f), 12f, 12f, p);

            p.setColor(Color.WHITE);
            p.setTextSize(24f);
            String label =
                    (pl.jersey.isEmpty() ? "" : ("#" + pl.jersey + " "))
                            + pl.name
                            + " ("
                            + pl.position
                            + ")";
            c.drawText(label, 76f, top + 34f, p);

            p.setColor(ways == 3 ? CRIMSON : (ways == 2 ? GOLD : EMERALD));
            String units =
                    (off ? "[OFF] " : "")
                            + (def ? "[DEF] " : "")
                            + (st ? "[ST] " : "")
                            + (ways >= 2 ? "• IRONMAN" : "");
            c.drawText(units, 560f, top + 34f, p);
        }
        saveAndShareBitmapPng(
                activity, bmp, "Sideline_3Platoon_Ironman", "Share 3-Platoon Ironman Matrix");
    }

    // =========================================================================
    // 4. CHAIN-GANG CLIP & LINE-TO-GAIN HELPER (50 / 80 / 100-YD TURF)
    // =========================================================================
    public static void showChainGangClipHelperSheet(
            final Activity activity,
            final UiTheme theme,
            final GameState game,
            final ChainSpotCallback callback) {
        final SharedPreferences prefs = activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        final int fieldLen = game != null ? Math.max(40, game.fieldLength) : 100;
        final int dir = (game != null && "home".equals(game.possession)) ? -1 : 1;

        int initClip = game != null ? game.ballOn : 25;
        int initLtg =
                Math.max(
                        0,
                        Math.min(
                                fieldLen,
                                initClip + dir * (game != null ? game.yardsToGo : 10)));
        int initSpot = initClip;
        try {
            String raw = prefs.getString(KEY_CHAIN_CLIP, "");
            if (raw != null && !raw.isEmpty()) {
                JSONObject o = new JSONObject(raw);
                initClip = Math.max(1, Math.min(fieldLen - 1, o.optInt("clipYard", initClip)));
                initLtg = Math.max(0, Math.min(fieldLen, o.optInt("lineToGain", initLtg)));
                initSpot = Math.max(1, Math.min(fieldLen - 1, o.optInt("ballSpot", initSpot)));
            }
        } catch (Exception ignored) {
        }

        final int[] state = {initClip, initLtg, initSpot}; // [clipYard, lineToGain, ballSpot]
        final Runnable saveState =
                new Runnable() {
                    @Override
                    public void run() {
                        try {
                            JSONObject o = new JSONObject();
                            o.put("clipYard", state[0]);
                            o.put("lineToGain", state[1]);
                            o.put("ballSpot", state[2]);
                            prefs.edit().putString(KEY_CHAIN_CLIP, o.toString()).apply();
                        } catch (Exception ignored) {
                        }
                    }
                };

        final LinearLayout body = new LinearLayout(activity);
        final Dialog dlg =
                createV72Sheet(
                        activity,
                        "Chain-Gang Clip & Line-to-Gain Helper",
                        "Zero-Math Sideline Stake & Measurement Assistant (" + fieldLen + "-Yd Turf)",
                        body);

        final Runnable render =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        final Runnable self = this;

                        final int curDir = (game != null && "home".equals(game.possession)) ? -1 : 1;
                        final int distRem =
                                curDir == 1 ? (state[1] - state[2]) : (state[2] - state[1]);
                        final boolean isFirstDown = distRem <= 0;
                        final boolean isGoal = state[1] <= 0 || state[1] >= fieldLen;

                        LinearLayout statusBox = new LinearLayout(activity);
                        statusBox.setOrientation(LinearLayout.VERTICAL);
                        statusBox.setGravity(Gravity.CENTER_HORIZONTAL);
                        statusBox.setPadding(
                                dp(activity, 14), dp(activity, 14), dp(activity, 14), dp(activity, 14));
                        statusBox.setBackground(
                                roundedBg(
                                        isFirstDown ? 0xFF0E291F : CARD_SURFACE,
                                        isFirstDown ? EMERALD : GOLD,
                                        dp(activity, 2),
                                        dp(activity, 16)));

                        String offTeam =
                                game != null
                                        ? ("home".equals(game.possession)
                                                ? game.homeName
                                                : game.awayName)
                                        : "Offense";
                        TextView tvMeta = new TextView(activity);
                        tvMeta.setText(
                                offTeam.toUpperCase(Locale.US)
                                        + " BALL  •  BACK CLIP AT "
                                        + state[0]
                                        + "  →  LINE-TO-GAIN "
                                        + state[1]);
                        tvMeta.setTextColor(0xFF94A3B8);
                        tvMeta.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.4f);
                        tvMeta.setTypeface(Typeface.DEFAULT_BOLD);
                        tvMeta.setGravity(Gravity.CENTER);
                        statusBox.addView(tvMeta);

                        TextView tvVerdict = new TextView(activity);
                        tvVerdict.setText(
                                isFirstDown
                                        ? ("FIRST DOWN! (+" + Math.abs(distRem) + " YD PAST STAKES)")
                                        : ("SHORT BY "
                                                + distRem
                                                + (distRem == 1 ? " YD (" : " YDS (")
                                                + (isGoal ? "GOAL" : ("NEED " + state[1] + "-YD LINE"))
                                                + ")"));
                        tvVerdict.setTextColor(isFirstDown ? EMERALD : GOLD);
                        tvVerdict.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f);
                        tvVerdict.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
                        tvVerdict.setGravity(Gravity.CENTER);
                        tvVerdict.setPadding(0, dp(activity, 4), 0, 0);
                        statusBox.addView(tvVerdict);
                        body.addView(statusBox);

                        TextView tvSpot = new TextView(activity);
                        tvSpot.setText("LIVE BALL SPOT: " + state[2] + "-Yard Line");
                        tvSpot.setTextColor(SKY);
                        tvSpot.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
                        tvSpot.setTypeface(Typeface.DEFAULT_BOLD);
                        tvSpot.setPadding(0, dp(activity, 14), 0, dp(activity, 6));
                        body.addView(tvSpot);

                        SeekBar seek = new SeekBar(activity);
                        seek.setMax(Math.max(1, fieldLen - 2));
                        seek.setProgress(Math.max(0, state[2] - 1));
                        seek.setOnSeekBarChangeListener(
                                new SeekBar.OnSeekBarChangeListener() {
                                    @Override
                                    public void onProgressChanged(
                                            SeekBar seekBar, int progress, boolean fromUser) {
                                        if (fromUser) {
                                            state[2] = progress + 1;
                                            tvSpot.setText(
                                                    "LIVE BALL SPOT: " + state[2] + "-Yard Line");
                                        }
                                    }

                                    @Override
                                    public void onStartTrackingTouch(SeekBar seekBar) {}

                                    @Override
                                    public void onStopTrackingTouch(SeekBar seekBar) {
                                        saveState.run();
                                        self.run();
                                    }
                                });
                        body.addView(seek);

                        LinearLayout stepRow = new LinearLayout(activity);
                        stepRow.setOrientation(LinearLayout.HORIZONTAL);
                        stepRow.setPadding(0, dp(activity, 10), 0, dp(activity, 12));
                        final int[] steps = {-5, -1, 1, 5};
                        for (int i = 0; i < steps.length; i++) {
                            final int stp = steps[i];
                            TextView b =
                                    makePillBtn(
                                            activity,
                                            (stp > 0 ? "+" : "") + stp + " Yd",
                                            0xFF172233,
                                            Color.WHITE,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    state[2] =
                                                            Math.max(
                                                                    1,
                                                                    Math.min(
                                                                            fieldLen - 1,
                                                                            state[2] + stp));
                                                    saveState.run();
                                                    self.run();
                                                }
                                            });
                            LinearLayout.LayoutParams lp =
                                    new LinearLayout.LayoutParams(
                                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                            if (i < 3) lp.rightMargin = dp(activity, 6);
                            stepRow.addView(b, lp);
                        }
                        body.addView(stepRow);

                        LinearLayout actRow = new LinearLayout(activity);
                        actRow.setOrientation(LinearLayout.HORIZONTAL);

                        TextView btnLock =
                                makePillBtn(
                                        activity,
                                        "Reset 1st-Down Clip (" + state[2] + ")",
                                        GOLD,
                                        GOLD_DARK_FG,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                int stepYds =
                                                        (game != null && game.levelId.contains("flag"))
                                                                ? 20
                                                                : 10;
                                                state[0] = state[2];
                                                state[1] =
                                                        Math.max(
                                                                0,
                                                                Math.min(
                                                                        fieldLen,
                                                                        state[2] + curDir * stepYds));
                                                saveState.run();
                                                self.run();
                                            }
                                        });
                        LinearLayout.LayoutParams aLp1 =
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                        aLp1.rightMargin = dp(activity, 8);
                        actRow.addView(btnLock, aLp1);

                        TextView btnSync =
                                makePillBtn(
                                        activity,
                                        "Apply to Scoreboard",
                                        0xFF102A20,
                                        EMERALD,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                int curDown = game != null ? game.down : 1;
                                                int nextDown =
                                                        isFirstDown
                                                                ? 1
                                                                : Math.min(4, (curDown % 4) + 1);
                                                int nextYtg =
                                                        isFirstDown ? 10 : Math.max(1, distRem);
                                                if (isFirstDown) {
                                                    state[0] = state[2];
                                                    state[1] =
                                                            Math.max(
                                                                    0,
                                                                    Math.min(
                                                                            fieldLen,
                                                                            state[2] + curDir * 10));
                                                    saveState.run();
                                                }
                                                if (callback != null) {
                                                    callback.onApplyChainSpot(
                                                            nextDown, nextYtg, state[2]);
                                                }
                                                Toast.makeText(
                                                                activity,
                                                                "Applied "
                                                                        + nextDown
                                                                        + " & "
                                                                        + nextYtg
                                                                        + " at "
                                                                        + state[2]
                                                                        + "-yd line",
                                                                Toast.LENGTH_SHORT)
                                                        .show();
                                                self.run();
                                            }
                                        });
                        actRow.addView(
                                btnSync,
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        body.addView(actRow);
                    }
                };
        render.run();
        dlg.show();
    }

    // =========================================================================
    // 5. "HIDDEN YARDAGE" & TURNOVER MARGIN SCOUT CARD
    // =========================================================================
    public static void showHiddenYardageAndTurnoverSheet(
            final Activity activity, final UiTheme theme, final GameState game) {
        final SharedPreferences prefs = activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        JSONObject parsed;
        try {
            parsed = new JSONObject(prefs.getString(KEY_HIDDEN_YDS, "{}"));
        } catch (Exception e) {
            parsed = new JSONObject();
        }
        final JSONObject st = parsed;

        final LinearLayout body = new LinearLayout(activity);
        final Dialog dlg =
                createV72Sheet(
                        activity,
                        "\"Hidden Yardage\" & Turnover Margin",
                        "Real Field-Position Edge, Walk-Off Punts & Takeaway Differential",
                        body);

        final Runnable render =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        final Runnable self = this;

                        JSONArray aStarts = st.optJSONArray("awayStarts");
                        if (aStarts == null) aStarts = new JSONArray();
                        JSONArray hStarts = st.optJSONArray("homeStarts");
                        if (hStarts == null) hStarts = new JSONArray();

                        String aAvg = avgYardLabel(aStarts);
                        String hAvg = avgYardLabel(hStarts);
                        int aTo = st.optInt("awayTakeaways", 0);
                        int hTo = st.optInt("homeTakeaways", 0);
                        int aMargin = aTo - hTo;
                        int hMargin = -aMargin;
                        int aPts = st.optInt("awayPtsOffTo", 0);
                        int hPts = st.optInt("homePtsOffTo", 0);
                        int aPunt = st.optInt("awayNetPuntYds", 0);
                        int hPunt = st.optInt("homeNetPuntYds", 0);

                        String awayName = game != null ? game.awayName : "Away";
                        String homeName = game != null ? game.homeName : "Home";

                        LinearLayout cards = new LinearLayout(activity);
                        cards.setOrientation(LinearLayout.HORIZONTAL);
                        cards.addView(
                                buildHiddenTeamCard(
                                        activity, awayName, GOLD, aAvg, aMargin, aPts, aPunt),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        View gap = new View(activity);
                        cards.addView(gap, new LinearLayout.LayoutParams(dp(activity, 8), 1));
                        cards.addView(
                                buildHiddenTeamCard(
                                        activity, homeName, SKY, hAvg, hMargin, hPts, hPunt),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        body.addView(cards);

                        final EditText etYd =
                                makeInput(
                                        activity,
                                        "Drive Start Own Yd (1-99)",
                                        "",
                                        InputType.TYPE_CLASS_NUMBER);
                        LinearLayout.LayoutParams inLp =
                                new LinearLayout.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.WRAP_CONTENT);
                        inLp.topMargin = dp(activity, 12);
                        body.addView(etYd, inLp);

                        LinearLayout row1 = new LinearLayout(activity);
                        row1.setOrientation(LinearLayout.HORIZONTAL);
                        row1.setPadding(0, dp(activity, 8), 0, 0);

                        final JSONArray fAStarts = aStarts;
                        final JSONArray fHStarts = hStarts;

                        row1.addView(
                                makePillBtn(
                                        activity,
                                        "+ " + awayName + " Start",
                                        0xFF172233,
                                        GOLD,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                int y = parseClampedYard(etYd.getText().toString());
                                                if (y > 0) {
                                                    fAStarts.put(y);
                                                    putJson(prefs, st, "awayStarts", fAStarts);
                                                    self.run();
                                                }
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        row1.addView(
                                new View(activity),
                                new LinearLayout.LayoutParams(dp(activity, 8), 1));
                        row1.addView(
                                makePillBtn(
                                        activity,
                                        "+ " + homeName + " Start",
                                        0xFF172233,
                                        SKY,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                int y = parseClampedYard(etYd.getText().toString());
                                                if (y > 0) {
                                                    fHStarts.put(y);
                                                    putJson(prefs, st, "homeStarts", fHStarts);
                                                    self.run();
                                                }
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        body.addView(row1);

                        LinearLayout row2 = new LinearLayout(activity);
                        row2.setOrientation(LinearLayout.HORIZONTAL);
                        row2.setPadding(0, dp(activity, 8), 0, 0);
                        row2.addView(
                                makePillBtn(
                                        activity,
                                        awayName + " Takeaway +1",
                                        0xFF142820,
                                        EMERALD,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                putInt(prefs, st, "awayTakeaways", st.optInt("awayTakeaways", 0) + 1);
                                                self.run();
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        row2.addView(
                                new View(activity),
                                new LinearLayout.LayoutParams(dp(activity, 8), 1));
                        row2.addView(
                                makePillBtn(
                                        activity,
                                        homeName + " Takeaway +1",
                                        0xFF142820,
                                        EMERALD,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                putInt(prefs, st, "homeTakeaways", st.optInt("homeTakeaways", 0) + 1);
                                                self.run();
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        body.addView(row2);

                        LinearLayout row3 = new LinearLayout(activity);
                        row3.setOrientation(LinearLayout.HORIZONTAL);
                        row3.setPadding(0, dp(activity, 8), 0, 0);
                        row3.addView(
                                makePillBtn(
                                        activity,
                                        awayName + " +20 Punt",
                                        0xFF172233,
                                        Color.WHITE,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                putInt(prefs, st, "awayNetPuntYds", st.optInt("awayNetPuntYds", 0) + 20);
                                                self.run();
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        row3.addView(
                                new View(activity),
                                new LinearLayout.LayoutParams(dp(activity, 6), 1));
                        row3.addView(
                                makePillBtn(
                                        activity,
                                        homeName + " +20 Punt",
                                        0xFF172233,
                                        Color.WHITE,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                putInt(prefs, st, "homeNetPuntYds", st.optInt("homeNetPuntYds", 0) + 20);
                                                self.run();
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        row3.addView(
                                new View(activity),
                                new LinearLayout.LayoutParams(dp(activity, 6), 1));
                        row3.addView(
                                makePillBtn(
                                        activity,
                                        "Reset",
                                        0xFF2B161C,
                                        CRIMSON,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                prefs.edit().remove(KEY_HIDDEN_YDS).apply();
                                                dlg.dismiss();
                                                showHiddenYardageAndTurnoverSheet(
                                                        activity, theme, game);
                                            }
                                        }));
                        body.addView(row3);
                    }
                };
        render.run();
        dlg.show();
    }

    private static String avgYardLabel(JSONArray arr) {
        if (arr == null || arr.length() == 0) return "—";
        int sum = 0;
        for (int i = 0; i < arr.length(); i++) sum += arr.optInt(i, 0);
        return "Own " + Math.round(sum / (float) arr.length());
    }

    private static int parseClampedYard(String raw) {
        try {
            int v = Integer.parseInt(raw.trim());
            return Math.max(1, Math.min(99, v));
        } catch (Exception e) {
            return 0;
        }
    }

    private static void putInt(SharedPreferences prefs, JSONObject o, String k, int v) {
        try {
            o.put(k, v);
            prefs.edit().putString(KEY_HIDDEN_YDS, o.toString()).apply();
        } catch (Exception ignored) {
        }
    }

    private static void putJson(SharedPreferences prefs, JSONObject o, String k, Object v) {
        try {
            o.put(k, v);
            prefs.edit().putString(KEY_HIDDEN_YDS, o.toString()).apply();
        } catch (Exception ignored) {
        }
    }

    private static LinearLayout buildHiddenTeamCard(
            Context ctx,
            String teamName,
            int accent,
            String avgStart,
            int toMargin,
            int ptsOffTo,
            int puntYds) {
        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(ctx, 12), dp(ctx, 10), dp(ctx, 12), dp(ctx, 10));
        box.setBackground(roundedBg(CARD_SURFACE, accent, dp(ctx, 1), dp(ctx, 14)));

        TextView tvK = new TextView(ctx);
        tvK.setText(teamName.toUpperCase(Locale.US));
        tvK.setTextColor(accent);
        tvK.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.2f);
        tvK.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(tvK);

        TextView tvAvg = new TextView(ctx);
        tvAvg.setText("Avg Start: " + avgStart);
        tvAvg.setTextColor(Color.WHITE);
        tvAvg.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f);
        tvAvg.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(tvAvg);

        TextView tvM = new TextView(ctx);
        tvM.setText(
                "TO Margin: "
                        + (toMargin > 0 ? ("+" + toMargin) : String.valueOf(toMargin))
                        + "  •  Pts: "
                        + ptsOffTo);
        tvM.setTextColor(EMERALD);
        tvM.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        box.addView(tvM);

        TextView tvP = new TextView(ctx);
        tvP.setText("Hidden Punt Yds: " + puntYds);
        tvP.setTextColor(0xFF94A3B8);
        tvP.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.2f);
        box.addView(tvP);
        return box;
    }

    // =========================================================================
    // 6. HOME-GAME CONCESSION, GATE & FIELD-CREW SHIFT BOARD (0 CALENDAR SPAM)
    // =========================================================================
    private static final String[][] STATIONS = {
        {"concessions", "Concession Stand & Grill", String.valueOf(GOLD)},
        {"gate_5050", "50/50 Raffle & Gate Table", String.valueOf(EMERALD)},
        {"chains_spotter", "Chain-Gang & Down Box", String.valueOf(SKY)},
        {"pa_pressbox", "PA Announcer & Clock Booth", String.valueOf(PURPLE)},
        {"cleanup", "Postgame Bleacher & Turf Sweep", String.valueOf(ORANGE)}
    };

    public static void showVolunteerConcessionShiftSheet(
            final Activity activity, final UiTheme theme, final GameState game) {
        final SharedPreferences prefs = activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        JSONObject parsed;
        try {
            parsed = new JSONObject(prefs.getString(KEY_VOLUNTEER_SHIFTS, "{}"));
        } catch (Exception e) {
            parsed = new JSONObject();
        }
        final JSONObject shifts = parsed;

        LinearLayout body = new LinearLayout(activity);
        Dialog dlg =
                createV72Sheet(
                        activity,
                        "Concession, Gate & Field-Crew Shifts",
                        "Separated by Gameday Station • Zero Automatic Google Calendar Writes",
                        body);

        final List<EditText[]> inputs = new ArrayList<>();
        for (int i = 0; i < STATIONS.length; i++) {
            String[] st = STATIONS[i];
            int accent = Integer.parseInt(st[2]);
            JSONObject rec = shifts.optJSONObject(st[0]);

            LinearLayout card = new LinearLayout(activity);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(dp(activity, 12), dp(activity, 10), dp(activity, 12), dp(activity, 10));
            card.setBackground(roundedBg(CARD_SURFACE, accent, dp(activity, 2), dp(activity, 14)));
            LinearLayout.LayoutParams cLp =
                    new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT);
            cLp.bottomMargin = dp(activity, 10);

            TextView tvLbl = new TextView(activity);
            tvLbl.setText(st[1]);
            tvLbl.setTextColor(accent);
            tvLbl.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.8f);
            tvLbl.setTypeface(Typeface.DEFAULT_BOLD);
            card.addView(tvLbl);

            LinearLayout pair = new LinearLayout(activity);
            pair.setOrientation(LinearLayout.HORIZONTAL);
            pair.setPadding(0, dp(activity, 6), 0, 0);

            EditText et1 =
                    makeInput(
                            activity,
                            "1st Half / Pre-Game",
                            rec != null ? rec.optString("h1", "") : "",
                            InputType.TYPE_CLASS_TEXT);
            EditText et2 =
                    makeInput(
                            activity,
                            "2nd Half / Closeout",
                            rec != null ? rec.optString("h2", "") : "",
                            InputType.TYPE_CLASS_TEXT);
            inputs.add(new EditText[] {et1, et2});

            LinearLayout.LayoutParams p1 =
                    new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            p1.rightMargin = dp(activity, 6);
            pair.addView(et1, p1);
            pair.addView(
                    et2, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            card.addView(pair);
            body.addView(card, cLp);
        }

        final Runnable persistInputs =
                new Runnable() {
                    @Override
                    public void run() {
                        try {
                            for (int i = 0; i < STATIONS.length; i++) {
                                JSONObject rec = new JSONObject();
                                rec.put("h1", inputs.get(i)[0].getText().toString().trim());
                                rec.put("h2", inputs.get(i)[1].getText().toString().trim());
                                shifts.put(STATIONS[i][0], rec);
                            }
                            prefs.edit().putString(KEY_VOLUNTEER_SHIFTS, shifts.toString()).apply();
                        } catch (Exception ignored) {
                        }
                    }
                };

        LinearLayout actions = new LinearLayout(activity);
        actions.setOrientation(LinearLayout.HORIZONTAL);

        TextView btnSaveShare =
                makePillBtn(
                        activity,
                        "Share Group-Chat Text",
                        0xFF172233,
                        Color.WHITE,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                persistInputs.run();
                                String matchup =
                                        game != null
                                                ? (game.awayName + " @ " + game.homeName)
                                                : "Home Game";
                                StringBuilder sb = new StringBuilder();
                                sb.append("GAMEDAY VOLUNTEER SHIFTS — ").append(matchup).append("\n");
                                for (int i = 0; i < STATIONS.length; i++) {
                                    JSONObject r = shifts.optJSONObject(STATIONS[i][0]);
                                    String h1 =
                                            (r != null && !r.optString("h1").isEmpty())
                                                    ? r.optString("h1")
                                                    : "Open";
                                    String h2 =
                                            (r != null && !r.optString("h2").isEmpty())
                                                    ? r.optString("h2")
                                                    : "Open";
                                    sb.append("• ")
                                            .append(STATIONS[i][1])
                                            .append(": 1H [")
                                            .append(h1)
                                            .append("] | 2H [")
                                            .append(h2)
                                            .append("]\n");
                                }
                                Intent send = new Intent(Intent.ACTION_SEND);
                                send.setType("text/plain");
                                send.putExtra(Intent.EXTRA_TEXT, sb.toString());
                                activity.startActivity(
                                        Intent.createChooser(send, "Share Volunteer Shift Board"));
                            }
                        });
        LinearLayout.LayoutParams sLp =
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        sLp.rightMargin = dp(activity, 8);
        actions.addView(btnSaveShare, sLp);

        TextView btnPoster =
                makePillBtn(
                        activity,
                        "Export Shift Poster PNG",
                        GOLD,
                        GOLD_DARK_FG,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                persistInputs.run();
                                exportShiftPosterPng(activity, game, shifts);
                            }
                        });
        actions.addView(
                btnPoster, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        body.addView(actions);

        dlg.show();
    }

    private static void exportShiftPosterPng(Activity activity, GameState game, JSONObject shifts) {
        Bitmap bmp = Bitmap.createBitmap(1080, 1350, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        c.drawColor(DEEP_SURFACE);

        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(GOLD);
        p.setTextSize(38f);
        p.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        c.drawText("GAMEDAY VOLUNTEER & CONCESSION SHIFTS", 56f, 88f, p);

        p.setColor(SKY);
        p.setTextSize(26f);
        String matchup = game != null ? (game.awayName + " @ " + game.homeName) : "Home Gameday";
        c.drawText(matchup, 56f, 132f, p);

        for (int i = 0; i < STATIONS.length; i++) {
            int accent = Integer.parseInt(STATIONS[i][2]);
            JSONObject r = shifts.optJSONObject(STATIONS[i][0]);
            String h1 = (r != null && !r.optString("h1").isEmpty()) ? r.optString("h1") : "OPEN SLOT";
            String h2 = (r != null && !r.optString("h2").isEmpty()) ? r.optString("h2") : "OPEN SLOT";

            float top = 185f + i * 212f;
            p.setColor(0xFF111C2B);
            c.drawRoundRect(new RectF(56f, top, 1024f, top + 180f), 16f, 16f, p);

            p.setColor(accent);
            c.drawRect(56f, top, 68f, top + 180f, p);
            p.setTextSize(28f);
            c.drawText(STATIONS[i][1].toUpperCase(Locale.US), 90f, top + 48f, p);

            p.setColor(Color.WHITE);
            p.setTextSize(24f);
            c.drawText("1st Half / Pre-Game:   " + h1, 90f, top + 102f, p);
            c.drawText("2nd Half / Closeout:   " + h2, 90f, top + 148f, p);
        }

        saveAndShareBitmapPng(
                activity, bmp, "Sideline_Volunteer_Shifts", "Share Volunteer Shift Poster");
    }

    // =========================================================================
    // 7. 3RD-DOWN STADIUM BELL & BLUETOOTH PA SOUNDBOARD DECK
    // =========================================================================
    private static void playPcmStadiumStinger(final String kind) {
        AUDIO_POOL.execute(
                new Runnable() {
                    @Override
                    public void run() {
                        short[] pcm;
                        if ("third_down_bell".equals(kind)) {
                            int len = (int) (SAMPLE_RATE * 1.75);
                            pcm = new short[len];
                            double[] freqs = {220.0, 440.0, 659.25, 912.0};
                            for (int i = 0; i < len; i++) {
                                double t = i / (double) SAMPLE_RATE;
                                double env = Math.exp(-2.6 * t);
                                double v = 0.0;
                                for (int k = 0; k < freqs.length; k++) {
                                    v += (0.38 / (k + 1)) * Math.sin(2.0 * Math.PI * freqs[k] * t);
                                }
                                pcm[i] = (short) (Math.max(-1.0, Math.min(1.0, v * env)) * 28000);
                            }
                        } else {
                            double[][] seq =
                                    "chains_first_down".equals(kind)
                                            ? new double[][] {
                                                {523.25, 0.14}, {659.25, 0.14}, {783.99, 0.34}
                                            }
                                            : ("redzone_siren".equals(kind)
                                                    ? new double[][] {
                                                        {580.0, 0.22},
                                                        {860.0, 0.24},
                                                        {580.0, 0.22},
                                                        {860.0, 0.28}
                                                    }
                                                    : new double[][] {
                                                        {392.0, 0.15},
                                                        {523.25, 0.15},
                                                        {659.25, 0.15},
                                                        {783.99, 0.45}
                                                    });
                            int total = 0;
                            for (int n = 0; n < seq.length; n++) {
                                total += (int) (SAMPLE_RATE * seq[n][1]);
                            }
                            pcm = new short[total];
                            int pos = 0;
                            for (int n = 0; n < seq.length; n++) {
                                double f = seq[n][0];
                                int seg = (int) (SAMPLE_RATE * seq[n][1]);
                                for (int i = 0; i < seg && (pos + i) < pcm.length; i++) {
                                    double t = i / (double) SAMPLE_RATE;
                                    double env = Math.exp(-3.2 * t);
                                    double wave =
                                            0.62 * Math.sin(2.0 * Math.PI * f * t)
                                                    + 0.28 * Math.sin(2.0 * Math.PI * (2.0 * f) * t);
                                    pcm[pos + i] = (short) (wave * env * 24000);
                                }
                                pos += seg;
                            }
                        }

                        AudioTrack track = null;
                        try {
                            int byteCount = pcm.length * 2;
                            if (Build.VERSION.SDK_INT >= 23) {
                                track =
                                        new AudioTrack.Builder()
                                                .setAudioAttributes(
                                                        new AudioAttributes.Builder()
                                                                .setUsage(AudioAttributes.USAGE_MEDIA)
                                                                .setContentType(
                                                                        AudioAttributes
                                                                                .CONTENT_TYPE_SONIFICATION)
                                                                .build())
                                                .setAudioFormat(
                                                        new AudioFormat.Builder()
                                                                .setEncoding(
                                                                        AudioFormat.ENCODING_PCM_16BIT)
                                                                .setSampleRate(SAMPLE_RATE)
                                                                .setChannelMask(
                                                                        AudioFormat.CHANNEL_OUT_MONO)
                                                                .build())
                                                .setTransferMode(AudioTrack.MODE_STATIC)
                                                .setBufferSizeInBytes(byteCount)
                                                .build();
                            } else {
                                track =
                                        new AudioTrack(
                                                AudioManager.STREAM_MUSIC,
                                                SAMPLE_RATE,
                                                AudioFormat.CHANNEL_OUT_MONO,
                                                AudioFormat.ENCODING_PCM_16BIT,
                                                byteCount,
                                                AudioTrack.MODE_STATIC);
                            }
                            track.write(pcm, 0, pcm.length);
                            track.play();
                            Thread.sleep((long) ((pcm.length * 1000L) / SAMPLE_RATE) + 120L);
                        } catch (Throwable ignored) {
                        } finally {
                            if (track != null) {
                                try {
                                    track.stop();
                                    track.release();
                                } catch (Throwable ignored) {
                                }
                            }
                        }
                    }
                });
    }

    public static void showStadiumBellAndPaSoundboardSheet(
            final Activity activity,
            final UiTheme theme,
            final GameState game,
            final SidelineDatabaseHelper dbHelper,
            final StadiumPaAnnouncer paAnnouncer) {
        final List<GameState.RosterPlayer> roster =
                dbHelper != null
                        ? dbHelper.listFamilyPlayers()
                        : new ArrayList<GameState.RosterPlayer>();

        LinearLayout body = new LinearLayout(activity);
        Dialog dlg =
                createV72Sheet(
                        activity,
                        "3rd-Down Stadium Bell & PA Soundboard",
                        "Zero-File Bluetooth Speaker Stingers & Player Walk-Up Intros",
                        body);

        String[][] pads = {
            {"third_down_bell", "3RD-DOWN STADIUM BELL", String.valueOf(GOLD), String.valueOf(GOLD_DARK_FG)},
            {"chains_first_down", "1ST-DOWN CHAINS CHIME", String.valueOf(0xFF102A20), String.valueOf(EMERALD)},
            {"redzone_siren", "RED-ZONE ALERT PULSE", String.valueOf(0xFF2B161C), String.valueOf(CRIMSON)},
            {"td_brass", "TOUCHDOWN BRASS FANFARE", String.valueOf(0xFF122334), String.valueOf(SKY)}
        };

        for (int i = 0; i < pads.length; i += 2) {
            LinearLayout row = new LinearLayout(activity);
            row.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams rLp =
                    new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT);
            rLp.bottomMargin = dp(activity, 8);

            for (int j = 0; j < 2; j++) {
                final String[] pad = pads[i + j];
                TextView btn =
                        makePillBtn(
                                activity,
                                pad[1],
                                Integer.parseInt(pad[2]),
                                Integer.parseInt(pad[3]),
                                new View.OnClickListener() {
                                    @Override
                                    public void onClick(View v) {
                                        playPcmStadiumStinger(pad[0]);
                                    }
                                });
                btn.setPadding(dp(activity, 12), dp(activity, 16), dp(activity, 12), dp(activity, 16));
                LinearLayout.LayoutParams lp =
                        new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                if (j == 0) lp.rightMargin = dp(activity, 8);
                row.addView(btn, lp);
            }
            body.addView(row, rLp);
        }

        LinearLayout paCard = new LinearLayout(activity);
        paCard.setOrientation(LinearLayout.VERTICAL);
        paCard.setPadding(dp(activity, 12), dp(activity, 12), dp(activity, 12), dp(activity, 12));
        paCard.setBackground(roundedBg(CARD_SURFACE, 0x33FCC934, dp(activity, 1), dp(activity, 14)));
        LinearLayout.LayoutParams pLp =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        pLp.topMargin = dp(activity, 6);

        TextView tvK = new TextView(activity);
        tvK.setText("BLUETOOTH SPEAKER PLAYER WALK-UP PA INTRO");
        tvK.setTextColor(GOLD);
        tvK.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.4f);
        tvK.setTypeface(Typeface.DEFAULT_BOLD);
        paCard.addView(tvK);

        final EditText etWho =
                makeInput(
                        activity,
                        "Athlete Name & # (e.g. Number 12, Leo, Quarterback)",
                        "",
                        InputType.TYPE_CLASS_TEXT);
        LinearLayout.LayoutParams eLp =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        eLp.topMargin = dp(activity, 8);
        eLp.bottomMargin = dp(activity, 8);
        paCard.addView(etWho, eLp);

        if (!roster.isEmpty()) {
            HorizontalScrollView chipScroll = new HorizontalScrollView(activity);
            chipScroll.setHorizontalScrollBarEnabled(false);
            LinearLayout chipRow = new LinearLayout(activity);
            chipRow.setOrientation(LinearLayout.HORIZONTAL);
            for (int i = 0; i < Math.min(16, roster.size()); i++) {
                final GameState.RosterPlayer rp = roster.get(i);
                final String spoken =
                        (rp.jersey.isEmpty() ? "" : ("Number " + rp.jersey + ", "))
                                + rp.name
                                + ", "
                                + rp.position;
                TextView chip =
                        makePillBtn(
                                activity,
                                rp.chipLabel(),
                                0xFF172233,
                                Color.WHITE,
                                new View.OnClickListener() {
                                    @Override
                                    public void onClick(View v) {
                                        etWho.setText(spoken);
                                    }
                                });
                LinearLayout.LayoutParams cLp =
                        new LinearLayout.LayoutParams(
                                ViewGroup.LayoutParams.WRAP_CONTENT,
                                ViewGroup.LayoutParams.WRAP_CONTENT);
                cLp.rightMargin = dp(activity, 6);
                chipRow.addView(chip, cLp);
            }
            chipScroll.addView(chipRow);
            LinearLayout.LayoutParams csLp =
                    new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT);
            csLp.bottomMargin = dp(activity, 10);
            paCard.addView(chipScroll, csLp);
        }

        TextView btnSpeak =
                makePillBtn(
                        activity,
                        "Announce Player Walk-Up Over PA",
                        GOLD,
                        GOLD_DARK_FG,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                String who = etWho.getText().toString().trim();
                                if (who.isEmpty()) who = "your starting lineup";
                                String team =
                                        game != null
                                                ? ("home".equals(game.possession)
                                                        ? game.homeName
                                                        : game.awayName)
                                                : "your team";
                                playPcmStadiumStinger("chains_first_down");
                                if (paAnnouncer != null) {
                                    paAnnouncer.speakDirect(
                                            "Now taking the field for " + team + " — " + who + "!");
                                }
                            }
                        });
        paCard.addView(btnSpeak);
        body.addView(paCard, pLp);

        dlg.show();
    }
}
