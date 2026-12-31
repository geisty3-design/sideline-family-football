package com.sidelinefamily.football;

import android.app.Activity;
import android.app.Dialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Sideline Family — Wave 6 of 10 (Wave 23 / v8.5.0):
 * Ultimate Live NFL & College Gameday Replacement for ESPN (Android 18 Pixel Phone)
 * 1. Live Red-Zone & 4Q One-Score Thriller Alert Strip & Radar Sheet
 * 2. Full Live Game Box-Score & Scoring-Summary Drawer (Real ESPN summary?event= telemetry)
 * 3. Separated NCAA Conference Filter Tabs (Big Ten, SEC, ACC, Big 12, G5, FCS, D2, D3)
 * 4. NFL Playoff Clinching & Magic-Number Tracker (Live AFC & NFC Seeds 1–7 + Wild Card Cutline)
 * 5. Head-to-Head Matchup Preview Card (Records, Broadcast TV, Stadium/Dome, Leader & Share)
 * 6. Zero-Spoiler DVR Late-Watch Toggle (Masks live & final scores as •• - •• with per-game Reveal)
 * 7. 1-Tap Load Live Pro / College Matchup Into Scorekeeper (0-0 Kickoff or Live Mirror)
 */
public final class Wave23LiveGamedayProSuite {

    private static final String PREFS_NAME = "sideline_v85_live_gameday_pro_v1";
    private static final String KEY_DVR_SHIELD = "dvr_spoiler_shield_on";
    private static final Set<String> sessionRevealedEventIds = new HashSet<>();
    private static final ExecutorService netPool = Executors.newFixedThreadPool(2);
    private static final Handler uiHandler = new Handler(Looper.getMainLooper());

    private static final int GOLD = 0xFFFCC934;
    private static final int GOLD_DARK_FG = 0xFF10161E;
    private static final int EMERALD = 0xFF50E39A;
    private static final int CRIMSON = 0xFFFF5C6C;
    private static final int SKY = 0xFF38BDF8;
    private static final int DEEP_SURFACE = 0xFF070B10;

    private static final String[][] NCAA_CONFERENCES = {
        {"Big Ten", "5", "Big Ten Conference (FBS)"},
        {"SEC", "8", "Southeastern Conference (FBS)"},
        {"ACC", "1", "Atlantic Coast Conference (FBS)"},
        {"Big 12", "4", "Big 12 Conference (FBS)"},
        {"G5 / AAC", "15", "American / Group of 5 (FBS)"},
        {"FCS", "81", "NCAA Division I FCS"},
        {"NCAA D2", "35", "NCAA Division II Football"},
        {"NCAA D3", "57", "NCAA Division III Football"}
    };

    public interface LoadMatchupCallback {
        void onLoadMatchupIntoScorekeeper(
                EspnRosterClient.LiveScoreboardGame match, boolean mirrorLive);

        void onDvrShieldChanged();
    }

    private Wave23LiveGamedayProSuite() {}

    public static boolean isDvrSpoilerShieldEnabled(Context ctx) {
        SharedPreferences sp = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return sp.getBoolean(KEY_DVR_SHIELD, false);
    }

    public static boolean toggleDvrSpoilerShield(Context ctx) {
        SharedPreferences sp = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        boolean next = !sp.getBoolean(KEY_DVR_SHIELD, false);
        sp.edit().putBoolean(KEY_DVR_SHIELD, next).apply();
        if (!next) {
            sessionRevealedEventIds.clear();
        }
        return next;
    }

    public static boolean isGameScoreRevealed(Context ctx, String eventId) {
        if (!isDvrSpoilerShieldEnabled(ctx)) return true;
        if (eventId == null || eventId.isEmpty()) return false;
        return sessionRevealedEventIds.contains(eventId);
    }

    public static void toggleGameScoreRevealed(String eventId) {
        if (eventId == null || eventId.isEmpty()) return;
        if (sessionRevealedEventIds.contains(eventId)) {
            sessionRevealedEventIds.remove(eventId);
        } else {
            sessionRevealedEventIds.add(eventId);
        }
    }

    public static boolean isFourthQuarterOneScoreThriller(EspnRosterClient.LiveScoreboardGame g) {
        if (g == null || !"in".equals(g.state)) return false;
        return g.period >= 4 && Math.abs(g.awayScore - g.homeScore) <= 8;
    }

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
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.8f);
        tv.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(dp(ctx, 11), dp(ctx, 7), dp(ctx, 11), dp(ctx, 7));
        tv.setBackground(roundedBg(bg, 0x33FFFFFF, dp(ctx, 1), dp(ctx, 18)));
        if (listener != null) {
            tv.setOnClickListener(listener);
        }
        return tv;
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
        tvSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.0f);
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
        divLp.topMargin = dp(activity, 11);
        divLp.bottomMargin = dp(activity, 11);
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

    // =========================================================================
    // INLINE LIVE HUB ALERT STRIP (Red-Zone & 4Q Thrillers + DVR + Conf Tabs)
    // =========================================================================
    public static View buildInlineLiveAlertAndDvrBanner(
            final Activity activity,
            final UiTheme theme,
            final EspnRosterClient rosterClient,
            final List<EspnRosterClient.LiveScoreboardGame> liveGames,
            final LoadMatchupCallback cb) {
        final boolean dvrOn = isDvrSpoilerShieldEnabled(activity);
        List<EspnRosterClient.LiveScoreboardGame> hot = new ArrayList<>();
        int rzCount = 0;
        int thrillerCount = 0;
        if (liveGames != null) {
            for (int i = 0; i < liveGames.size(); i++) {
                EspnRosterClient.LiveScoreboardGame g = liveGames.get(i);
                if (g == null || !"in".equals(g.state)) continue;
                boolean rz = g.isRedZone;
                boolean th = isFourthQuarterOneScoreThriller(g);
                if (rz) rzCount++;
                if (th) thrillerCount++;
                if (rz || th) hot.add(g);
            }
        }

        LinearLayout box = new LinearLayout(activity);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(activity, 12), dp(activity, 10), dp(activity, 12), dp(activity, 10));
        box.setBackground(
                roundedBg(
                        0xEB130D17,
                        hot.isEmpty() ? 0x33FFFFFF : CRIMSON,
                        dp(activity, 1),
                        dp(activity, 16)));

        TextView kicker =
                makeLabel(
                        activity,
                        hot.isEmpty()
                                ? "RED-ZONE & 4Q ONE-SCORE THRILLER RADAR"
                                : ("LIVE ALERT • "
                                        + rzCount
                                        + " RED ZONE • "
                                        + thrillerCount
                                        + " 4Q 1-SCORE"),
                        11.2f,
                        hot.isEmpty() ? GOLD : CRIMSON,
                        true);
        box.addView(kicker);
        box.addView(spaceV(activity, 6));

        HorizontalScrollView actionScroll = new HorizontalScrollView(activity);
        actionScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout actionRow = new LinearLayout(activity);
        actionRow.setOrientation(LinearLayout.HORIZONTAL);

        actionRow.addView(
                makePillBtn(
                        activity,
                        dvrOn ? "DVR Shield: ON (••-••)" : "DVR Shield: OFF",
                        dvrOn ? GOLD : 0xFF172230,
                        dvrOn ? GOLD_DARK_FG : Color.WHITE,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                boolean nowOn = toggleDvrSpoilerShield(activity);
                                Toast.makeText(
                                                activity,
                                                nowOn
                                                        ? "DVR Spoiler Shield ON"
                                                        : "DVR Spoiler Shield OFF",
                                                Toast.LENGTH_SHORT)
                                        .show();
                                if (cb != null) cb.onDvrShieldChanged();
                            }
                        }));
        actionRow.addView(spaceH(activity, 6));
        actionRow.addView(
                makePillBtn(
                        activity,
                        "NCAA Conferences",
                        0xFF152538,
                        SKY,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                showNcaaConferenceScoreboardSheet(
                                        activity, theme, rosterClient, cb);
                            }
                        }));
        actionRow.addView(spaceH(activity, 6));
        actionRow.addView(
                makePillBtn(
                        activity,
                        "NFL Clinch & Seeds",
                        0xFF1D2215,
                        GOLD,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                showNflClinchingTrackerSheet(activity, theme);
                            }
                        }));
        actionRow.addView(spaceH(activity, 6));
        actionRow.addView(
                makePillBtn(
                        activity,
                        "Box-Score Drawer",
                        0xFF152B23,
                        EMERALD,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                showLiveBoxScoreDrawerSheet(
                                        activity, theme, rosterClient, null, liveGames, cb);
                            }
                        }));
        actionScroll.addView(actionRow);
        box.addView(actionScroll);

        if (!hot.isEmpty()) {
            box.addView(spaceV(activity, 7));
            HorizontalScrollView hotScroll = new HorizontalScrollView(activity);
            hotScroll.setHorizontalScrollBarEnabled(false);
            LinearLayout hotRow = new LinearLayout(activity);
            hotRow.setOrientation(LinearLayout.HORIZONTAL);
            for (int i = 0; i < hot.size(); i++) {
                final EspnRosterClient.LiveScoreboardGame g = hot.get(i);
                boolean rev = isGameScoreRevealed(activity, g.eventId);
                String sc = rev ? (g.awayScore + "-" + g.homeScore) : "••-••";
                String tag = g.isRedZone ? "RZ" : "4Q";
                hotRow.addView(
                        makePillBtn(
                                activity,
                                "[" + tag + "] " + g.awayAbbrev + " " + sc + " " + g.homeAbbrev,
                                0xFF38131D,
                                Color.WHITE,
                                new View.OnClickListener() {
                                    @Override
                                    public void onClick(View v) {
                                        showLiveBoxScoreDrawerSheet(
                                                activity, theme, rosterClient, g, liveGames, cb);
                                    }
                                }));
                if (i < hot.size() - 1) hotRow.addView(spaceH(activity, 6));
            }
            hotScroll.addView(hotRow);
            box.addView(hotScroll);
        }

        return box;
    }

    // =========================================================================
    // 1. LIVE RED-ZONE & 4Q ONE-SCORE THRILLER ALERT RADAR SHEET
    // =========================================================================
    public static void showRedZoneAndThrillerCenterSheet(
            final Activity activity,
            final UiTheme theme,
            final EspnRosterClient rosterClient,
            final LoadMatchupCallback cb) {
        final LinearLayout body = new LinearLayout(activity);
        final Dialog dlg =
                createSheet(
                        activity,
                        "Red-Zone & 4Q Thriller Radar",
                        "LIVE INSIDE-20 DRIVES & ONE-SCORE 4TH QUARTERS",
                        body);
        body.addView(
                makeLabel(
                        activity,
                        "Scanning live NFL & NCAA games...",
                        12.5f,
                        0xFF94A3B8,
                        false));
        dlg.show();

        rosterClient.fetchLiveScoreboard(
                "all",
                new EspnRosterClient.LiveScoreboardCallback() {
                    @Override
                    public void onSuccess(final List<EspnRosterClient.LiveScoreboardGame> games) {
                        body.removeAllViews();
                        List<EspnRosterClient.LiveScoreboardGame> hot = new ArrayList<>();
                        int liveIn = 0;
                        for (int i = 0; i < games.size(); i++) {
                            EspnRosterClient.LiveScoreboardGame g = games.get(i);
                            if ("in".equals(g.state)) liveIn++;
                            if (("in".equals(g.state) && g.isRedZone)
                                    || isFourthQuarterOneScoreThriller(g)) {
                                hot.add(g);
                            }
                        }
                        body.addView(
                                makeLabel(
                                        activity,
                                        hot.size()
                                                + " High-Leverage Alerts  •  "
                                                + liveIn
                                                + " Games Currently In Play",
                                        13.0f,
                                        hot.isEmpty() ? GOLD : CRIMSON,
                                        true));
                        body.addView(spaceV(activity, 8));

                        if (hot.isEmpty()) {
                            body.addView(
                                    makeLabel(
                                            activity,
                                            "No active games are inside the 20-yard Red Zone or in a 1-score 4th Quarter right this moment ("
                                                    + games.size()
                                                    + " games on active slate).",
                                            12.2f,
                                            0xFFCBD5E1,
                                            false));
                            return;
                        }

                        for (int i = 0; i < hot.size(); i++) {
                            final EspnRosterClient.LiveScoreboardGame g = hot.get(i);
                            boolean rev = isGameScoreRevealed(activity, g.eventId);
                            String sc = rev ? (g.awayScore + " - " + g.homeScore) : "•• - ••";
                            LinearLayout card = new LinearLayout(activity);
                            card.setOrientation(LinearLayout.VERTICAL);
                            card.setPadding(
                                    dp(activity, 11),
                                    dp(activity, 9),
                                    dp(activity, 11),
                                    dp(activity, 9));
                            card.setBackground(
                                    roundedBg(0xFF121A26, CRIMSON, dp(activity, 1), dp(activity, 12)));
                            card.addView(
                                    makeLabel(
                                            activity,
                                            (g.isRedZone ? "RED ZONE" : "4Q ONE-SCORE")
                                                    + " • "
                                                    + g.league.toUpperCase(Locale.US)
                                                    + " • "
                                                    + g.statusDetail,
                                            11.0f,
                                            CRIMSON,
                                            true));
                            card.addView(
                                    makeLabel(
                                            activity,
                                            g.awayName + "  " + sc + "  " + g.homeName,
                                            14.0f,
                                            Color.WHITE,
                                            true));
                            card.addView(spaceV(activity, 6));
                            LinearLayout btns = new LinearLayout(activity);
                            btns.setOrientation(LinearLayout.HORIZONTAL);
                            btns.addView(
                                    makePillBtn(
                                            activity,
                                            "Box Score",
                                            0xFF172536,
                                            SKY,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    dlg.dismiss();
                                                    showLiveBoxScoreDrawerSheet(
                                                            activity,
                                                            theme,
                                                            rosterClient,
                                                            g,
                                                            games,
                                                            cb);
                                                }
                                            }),
                                    new LinearLayout.LayoutParams(
                                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                            btns.addView(spaceH(activity, 6));
                            btns.addView(
                                    makePillBtn(
                                            activity,
                                            "Load Scorekeeper",
                                            GOLD,
                                            GOLD_DARK_FG,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    dlg.dismiss();
                                                    if (cb != null)
                                                        cb.onLoadMatchupIntoScorekeeper(g, true);
                                                }
                                            }),
                                    new LinearLayout.LayoutParams(
                                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                            card.addView(btns);
                            body.addView(card);
                            body.addView(spaceV(activity, 7));
                        }
                    }

                    @Override
                    public void onError(String message) {
                        body.removeAllViews();
                        body.addView(makeLabel(activity, message, 12.2f, CRIMSON, false));
                    }
                });
    }

    // =========================================================================
    // 2. FULL LIVE GAME BOX-SCORE & SCORING-SUMMARY DRAWER
    // =========================================================================
    public static void showLiveBoxScoreDrawerSheet(
            final Activity activity,
            final UiTheme theme,
            final EspnRosterClient rosterClient,
            final EspnRosterClient.LiveScoreboardGame initialGame,
            final List<EspnRosterClient.LiveScoreboardGame> existingGames,
            final LoadMatchupCallback cb) {
        final LinearLayout body = new LinearLayout(activity);
        final Dialog dlg =
                createSheet(
                        activity,
                        "Live Box Score & Scoring Summary",
                        "QUARTER LINESCORE, SCORING DRIVES & TEAM BOX STATS",
                        body);
        dlg.show();

        if (existingGames != null && !existingGames.isEmpty()) {
            renderBoxScoreWithGames(activity, body, dlg, initialGame, existingGames, cb);
        } else {
            body.addView(
                    makeLabel(activity, "Loading live slate...", 12.5f, 0xFF94A3B8, false));
            rosterClient.fetchLiveScoreboard(
                    "all",
                    new EspnRosterClient.LiveScoreboardCallback() {
                        @Override
                        public void onSuccess(List<EspnRosterClient.LiveScoreboardGame> games) {
                            renderBoxScoreWithGames(
                                    activity, body, dlg, initialGame, games, cb);
                        }

                        @Override
                        public void onError(String message) {
                            body.removeAllViews();
                            body.addView(makeLabel(activity, message, 12.2f, CRIMSON, false));
                        }
                    });
        }
    }

    private static void renderBoxScoreWithGames(
            final Activity activity,
            final LinearLayout body,
            final Dialog dlg,
            final EspnRosterClient.LiveScoreboardGame initial,
            final List<EspnRosterClient.LiveScoreboardGame> games,
            final LoadMatchupCallback cb) {
        if (games == null || games.isEmpty()) {
            body.removeAllViews();
            body.addView(
                    makeLabel(
                            activity,
                            "No active games on the current scoreboard slate.",
                            12.5f,
                            0xFF94A3B8,
                            false));
            return;
        }

        int startIdx = 0;
        if (initial != null) {
            for (int i = 0; i < games.size(); i++) {
                if (initial.eventId.equals(games.get(i).eventId)) {
                    startIdx = i;
                    break;
                }
            }
        }
        final int[] selIdx = {startIdx};

        final Runnable[] loadSummary = new Runnable[1];
        loadSummary[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        final EspnRosterClient.LiveScoreboardGame g =
                                games.get(selIdx[0] % games.size());

                        LinearLayout navRow = new LinearLayout(activity);
                        navRow.setOrientation(LinearLayout.HORIZONTAL);
                        navRow.addView(
                                makePillBtn(
                                        activity,
                                        "Next Game ("
                                                + (selIdx[0] + 1)
                                                + "/"
                                                + Math.min(games.size(), 40)
                                                + ") ›",
                                        0xFF162231,
                                        GOLD,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                selIdx[0] =
                                                        (selIdx[0] + 1)
                                                                % Math.min(games.size(), 40);
                                                loadSummary[0].run();
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        navRow.addView(spaceH(activity, 6));
                        navRow.addView(
                                makePillBtn(
                                        activity,
                                        "Load Scorekeeper",
                                        GOLD,
                                        GOLD_DARK_FG,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                dlg.dismiss();
                                                if (cb != null)
                                                    cb.onLoadMatchupIntoScorekeeper(g, true);
                                            }
                                        }));
                        body.addView(navRow);
                        body.addView(spaceV(activity, 8));

                        final boolean revealed = isGameScoreRevealed(activity, g.eventId);
                        if (!revealed) {
                            LinearLayout maskCard = new LinearLayout(activity);
                            maskCard.setOrientation(LinearLayout.VERTICAL);
                            maskCard.setPadding(
                                    dp(activity, 14),
                                    dp(activity, 14),
                                    dp(activity, 14),
                                    dp(activity, 14));
                            maskCard.setBackground(
                                    roundedBg(0xFF111A27, GOLD, dp(activity, 1), dp(activity, 14)));
                            maskCard.addView(
                                    makeLabel(
                                            activity,
                                            g.awayName + " @ " + g.homeName + " (•• - ••)",
                                            14.5f,
                                            GOLD,
                                            true));
                            maskCard.addView(
                                    makeLabel(
                                            activity,
                                            "DVR Spoiler Shield is masking linescores and scoring plays.",
                                            11.8f,
                                            0xFFCBD5E1,
                                            false));
                            maskCard.addView(spaceV(activity, 8));
                            maskCard.addView(
                                    makePillBtn(
                                            activity,
                                            "Reveal This Game's Box Score",
                                            GOLD,
                                            GOLD_DARK_FG,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    toggleGameScoreRevealed(g.eventId);
                                                    if (cb != null) cb.onDvrShieldChanged();
                                                    loadSummary[0].run();
                                                }
                                            }));
                            body.addView(maskCard);
                            return;
                        }

                        // Linescore Card
                        LinearLayout lineCard = new LinearLayout(activity);
                        lineCard.setOrientation(LinearLayout.VERTICAL);
                        lineCard.setPadding(
                                dp(activity, 12),
                                dp(activity, 10),
                                dp(activity, 12),
                                dp(activity, 10));
                        lineCard.setBackground(
                                roundedBg(0xFF0E1724, 0x33FFFFFF, dp(activity, 1), dp(activity, 12)));
                        lineCard.addView(
                                makeLabel(
                                        activity,
                                        g.league.toUpperCase(Locale.US)
                                                + " • "
                                                + g.statusDetail
                                                + (g.broadcast.isEmpty()
                                                        ? ""
                                                        : (" • TV: " + g.broadcast)),
                                        11.0f,
                                        GOLD,
                                        true));
                        lineCard.addView(
                                makeLabel(
                                        activity,
                                        formatLinescoreLine(
                                                g.awayAbbrev,
                                                g.awayLinescores,
                                                g.awayScore,
                                                g.state),
                                        13.2f,
                                        Color.WHITE,
                                        true));
                        lineCard.addView(
                                makeLabel(
                                        activity,
                                        formatLinescoreLine(
                                                g.homeAbbrev,
                                                g.homeLinescores,
                                                g.homeScore,
                                                g.state),
                                        13.2f,
                                        Color.WHITE,
                                        true));
                        body.addView(lineCard);
                        body.addView(spaceV(activity, 8));

                        final LinearLayout asyncHost = new LinearLayout(activity);
                        asyncHost.setOrientation(LinearLayout.VERTICAL);
                        asyncHost.addView(
                                makeLabel(
                                        activity,
                                        "Fetching ESPN box stats & scoring summary...",
                                        11.8f,
                                        0xFF94A3B8,
                                        false));
                        body.addView(asyncHost);

                        netPool.execute(
                                new Runnable() {
                                    @Override
                                    public void run() {
                                        try {
                                            final JSONObject sum =
                                                    EspnRosterClient.getJson(
                                                            "https://site.api.espn.com/apis/site/v2/sports/football/"
                                                                    + g.league
                                                                    + "/summary?event="
                                                                    + g.eventId);
                                            uiHandler.post(
                                                    new Runnable() {
                                                        @Override
                                                        public void run() {
                                                            populateSummaryViews(
                                                                    activity, asyncHost, sum, g);
                                                        }
                                                    });
                                        } catch (final Exception e) {
                                            uiHandler.post(
                                                    new Runnable() {
                                                        @Override
                                                        public void run() {
                                                            asyncHost.removeAllViews();
                                                            asyncHost.addView(
                                                                    makeLabel(
                                                                            activity,
                                                                            "Detailed box summary unavailable pre-kickoff.",
                                                                            11.8f,
                                                                            0xFF94A3B8,
                                                                            false));
                                                        }
                                                    });
                                        }
                                    }
                                });
                    }
                };
        loadSummary[0].run();
    }

    private static String formatLinescoreLine(
            String abbr, List<Integer> lines, int total, String state) {
        StringBuilder sb = new StringBuilder();
        sb.append(String.format(Locale.US, "%-5s ", abbr));
        int maxQ = Math.max(4, lines != null ? lines.size() : 0);
        for (int i = 0; i < maxQ; i++) {
            String val =
                    (lines != null && i < lines.size()) ? String.valueOf(lines.get(i)) : "—";
            sb.append("Q").append(i + 1).append(":").append(val).append("  ");
        }
        sb.append(" | TOT: ").append("pre".equals(state) ? "—" : String.valueOf(total));
        return sb.toString();
    }

    private static void populateSummaryViews(
            Activity activity,
            LinearLayout host,
            JSONObject sum,
            EspnRosterClient.LiveScoreboardGame g) {
        host.removeAllViews();
        if (sum == null) return;

        // 1. Scoring Plays
        JSONArray scoring = sum.optJSONArray("scoringPlays");
        LinearLayout scBox = new LinearLayout(activity);
        scBox.setOrientation(LinearLayout.VERTICAL);
        scBox.setPadding(dp(activity, 11), dp(activity, 9), dp(activity, 11), dp(activity, 9));
        scBox.setBackground(roundedBg(0xFF0E1622, 0x28FFFFFF, dp(activity, 1), dp(activity, 12)));
        scBox.addView(
                makeLabel(
                        activity,
                        "SCORING SUMMARY (" + (scoring != null ? scoring.length() : 0) + ")",
                        11.4f,
                        EMERALD,
                        true));
        if (scoring == null || scoring.length() == 0) {
            scBox.addView(
                    makeLabel(activity, "No scoring plays recorded yet.", 11.5f, 0xFF94A3B8, false));
        } else {
            for (int i = 0; i < Math.min(scoring.length(), 18); i++) {
                JSONObject sp = scoring.optJSONObject(i);
                if (sp == null) continue;
                JSONObject per = sp.optJSONObject("period");
                JSONObject clk = sp.optJSONObject("clock");
                JSONObject tm = sp.optJSONObject("team");
                int q = per != null ? per.optInt("number", 1) : 1;
                String clock = clk != null ? clk.optString("displayValue", "") : "";
                String tAbbr = tm != null ? tm.optString("abbreviation", "") : "";
                String scoreTag =
                        sp.optInt("awayScore", 0) + "-" + sp.optInt("homeScore", 0);
                scBox.addView(spaceV(activity, 4));
                scBox.addView(
                        makeLabel(
                                activity,
                                tAbbr + " • Q" + q + " " + clock + "  (" + scoreTag + ")",
                                11.0f,
                                GOLD,
                                true));
                scBox.addView(
                        makeLabel(activity, sp.optString("text", ""), 11.5f, Color.WHITE, false));
            }
        }
        host.addView(scBox);
        host.addView(spaceV(activity, 8));

        // 2. Team Box Stats Comparison
        JSONObject boxscore = sum.optJSONObject("boxscore");
        JSONArray teams = boxscore != null ? boxscore.optJSONArray("teams") : null;
        if (teams != null && teams.length() >= 2) {
            JSONObject t0 = teams.optJSONObject(0);
            JSONObject t1 = teams.optJSONObject(1);
            JSONArray s0 = t0 != null ? t0.optJSONArray("statistics") : null;
            JSONArray s1 = t1 != null ? t1.optJSONArray("statistics") : null;
            if (s0 != null && s1 != null && s0.length() > 0) {
                LinearLayout stBox = new LinearLayout(activity);
                stBox.setOrientation(LinearLayout.VERTICAL);
                stBox.setPadding(
                        dp(activity, 11), dp(activity, 9), dp(activity, 11), dp(activity, 9));
                stBox.setBackground(
                        roundedBg(0xFF0E1622, 0x28FFFFFF, dp(activity, 1), dp(activity, 12)));
                stBox.addView(
                        makeLabel(
                                activity,
                                "TEAM BOX STATS (" + g.awayAbbrev + " vs " + g.homeAbbrev + ")",
                                11.4f,
                                SKY,
                                true));
                int maxSt = Math.min(10, Math.min(s0.length(), s1.length()));
                for (int i = 0; i < maxSt; i++) {
                    JSONObject aStat = s0.optJSONObject(i);
                    JSONObject hStat = s1.optJSONObject(i);
                    if (aStat == null || hStat == null) continue;
                    String lbl = aStat.optString("label", aStat.optString("name", ""));
                    String av = aStat.optString("displayValue", "—");
                    String hv = hStat.optString("displayValue", "—");
                    LinearLayout r = new LinearLayout(activity);
                    r.setOrientation(LinearLayout.HORIZONTAL);
                    r.addView(makeLabel(activity, av, 11.8f, Color.WHITE, true));
                    TextView mid = makeLabel(activity, lbl, 11.2f, 0xFF94A3B8, false);
                    mid.setGravity(Gravity.CENTER);
                    r.addView(
                            mid,
                            new LinearLayout.LayoutParams(
                                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                    r.addView(makeLabel(activity, hv, 11.8f, Color.WHITE, true));
                    stBox.addView(spaceV(activity, 4));
                    stBox.addView(r);
                }
                host.addView(stBox);
            }
        }
    }

    // =========================================================================
    // 3. SEPARATED NCAA CONFERENCE FILTER TABS (Big Ten, SEC, ACC, Big 12, FCS, D2/D3)
    // =========================================================================
    public static void showNcaaConferenceScoreboardSheet(
            final Activity activity,
            final UiTheme theme,
            final EspnRosterClient rosterClient,
            final LoadMatchupCallback cb) {
        final int[] confIdx = {0};
        final LinearLayout body = new LinearLayout(activity);
        final Dialog dlg =
                createSheet(
                        activity,
                        "NCAA Conference Scoreboards",
                        "SEPARATED BIG TEN, SEC, ACC, BIG 12, FCS, D2 & D3 SLATES",
                        body);

        final Runnable[] fetchAndRender = new Runnable[1];
        fetchAndRender[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        HorizontalScrollView tabScroll = new HorizontalScrollView(activity);
                        tabScroll.setHorizontalScrollBarEnabled(false);
                        LinearLayout tabRow = new LinearLayout(activity);
                        tabRow.setOrientation(LinearLayout.HORIZONTAL);
                        for (int i = 0; i < NCAA_CONFERENCES.length; i++) {
                            final int idx = i;
                            boolean on = idx == confIdx[0];
                            tabRow.addView(
                                    makePillBtn(
                                            activity,
                                            NCAA_CONFERENCES[i][0],
                                            on ? GOLD : 0xFF15202E,
                                            on ? GOLD_DARK_FG : Color.WHITE,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    confIdx[0] = idx;
                                                    fetchAndRender[0].run();
                                                }
                                            }));
                            if (i < NCAA_CONFERENCES.length - 1)
                                tabRow.addView(spaceH(activity, 6));
                        }
                        tabScroll.addView(tabRow);
                        body.addView(tabScroll);
                        body.addView(spaceV(activity, 8));

                        final String[] conf = NCAA_CONFERENCES[confIdx[0]];
                        body.addView(makeLabel(activity, conf[2], 12.8f, SKY, true));
                        body.addView(spaceV(activity, 6));

                        final LinearLayout listHost = new LinearLayout(activity);
                        listHost.setOrientation(LinearLayout.VERTICAL);
                        listHost.addView(
                                makeLabel(
                                        activity,
                                        "Loading " + conf[0] + " scoreboard...",
                                        12.0f,
                                        0xFF94A3B8,
                                        false));
                        body.addView(listHost);

                        rosterClient.fetchLiveScoreboardWithQuery(
                                "college-football",
                                "&groups=" + conf[1],
                                new EspnRosterClient.LiveScoreboardCallback() {
                                    @Override
                                    public void onSuccess(
                                            final List<EspnRosterClient.LiveScoreboardGame> games) {
                                        listHost.removeAllViews();
                                        if (games == null || games.isEmpty()) {
                                            listHost.addView(
                                                    makeLabel(
                                                            activity,
                                                            "No "
                                                                    + conf[0]
                                                                    + " games scheduled on the current active week window.",
                                                            12.0f,
                                                            0xFF94A3B8,
                                                            false));
                                            return;
                                        }
                                        for (int i = 0; i < Math.min(games.size(), 35); i++) {
                                            final EspnRosterClient.LiveScoreboardGame g =
                                                    games.get(i);
                                            boolean rev = isGameScoreRevealed(activity, g.eventId);
                                            String sc =
                                                    "pre".equals(g.state)
                                                            ? "vs"
                                                            : (rev
                                                                    ? (g.awayScore
                                                                            + " - "
                                                                            + g.homeScore)
                                                                    : "•• - ••");
                                            LinearLayout row = new LinearLayout(activity);
                                            row.setOrientation(LinearLayout.VERTICAL);
                                            row.setPadding(
                                                    dp(activity, 10),
                                                    dp(activity, 8),
                                                    dp(activity, 10),
                                                    dp(activity, 8));
                                            row.setBackground(
                                                    roundedBg(
                                                            0xFF0E1723,
                                                            0x26FFFFFF,
                                                            dp(activity, 1),
                                                            dp(activity, 11)));
                                            row.addView(
                                                    makeLabel(
                                                            activity,
                                                            g.statusDetail
                                                                    + (g.broadcast.isEmpty()
                                                                            ? ""
                                                                            : (" • "
                                                                                    + g.broadcast)),
                                                            10.8f,
                                                            SKY,
                                                            true));
                                            row.addView(
                                                    makeLabel(
                                                            activity,
                                                            (g.awayRank > 0
                                                                            ? ("#" + g.awayRank + " ")
                                                                            : "")
                                                                    + g.awayName
                                                                    + "  "
                                                                    + sc
                                                                    + "  "
                                                                    + (g.homeRank > 0
                                                                            ? ("#" + g.homeRank + " ")
                                                                            : "")
                                                                    + g.homeName,
                                                            13.2f,
                                                            Color.WHITE,
                                                            true));
                                            row.addView(spaceV(activity, 6));
                                            LinearLayout acts = new LinearLayout(activity);
                                            acts.setOrientation(LinearLayout.HORIZONTAL);
                                            acts.addView(
                                                    makePillBtn(
                                                            activity,
                                                            "Box Score",
                                                            0xFF172636,
                                                            Color.WHITE,
                                                            new View.OnClickListener() {
                                                                @Override
                                                                public void onClick(View v) {
                                                                    dlg.dismiss();
                                                                    showLiveBoxScoreDrawerSheet(
                                                                            activity,
                                                                            theme,
                                                                            rosterClient,
                                                                            g,
                                                                            games,
                                                                            cb);
                                                                }
                                                            }),
                                                    new LinearLayout.LayoutParams(
                                                            0,
                                                            ViewGroup.LayoutParams.WRAP_CONTENT,
                                                            1f));
                                            acts.addView(spaceH(activity, 6));
                                            acts.addView(
                                                    makePillBtn(
                                                            activity,
                                                            "Load Scorekeeper",
                                                            GOLD,
                                                            GOLD_DARK_FG,
                                                            new View.OnClickListener() {
                                                                @Override
                                                                public void onClick(View v) {
                                                                    dlg.dismiss();
                                                                    if (cb != null)
                                                                        cb
                                                                                .onLoadMatchupIntoScorekeeper(
                                                                                        g, false);
                                                                }
                                                            }),
                                                    new LinearLayout.LayoutParams(
                                                            0,
                                                            ViewGroup.LayoutParams.WRAP_CONTENT,
                                                            1f));
                                            row.addView(acts);
                                            listHost.addView(row);
                                            listHost.addView(spaceV(activity, 6));
                                        }
                                    }

                                    @Override
                                    public void onError(String message) {
                                        listHost.removeAllViews();
                                        listHost.addView(
                                                makeLabel(activity, message, 12.0f, CRIMSON, false));
                                    }
                                });
                    }
                };
        fetchAndRender[0].run();
        dlg.show();
    }

    // =========================================================================
    // 4. NFL PLAYOFF CLINCHING & MAGIC-NUMBER TRACKER
    // =========================================================================
    public static void showNflClinchingTrackerSheet(final Activity activity, final UiTheme theme) {
        final LinearLayout body = new LinearLayout(activity);
        final Dialog dlg =
                createSheet(
                        activity,
                        "NFL Playoff Clinching & Seeds",
                        "LIVE AFC & NFC SEEDS 1–7, WILD CARD CUTLINE & MAGIC #",
                        body);
        body.addView(
                makeLabel(
                        activity,
                        "Loading live AFC & NFC standings...",
                        12.2f,
                        0xFF94A3B8,
                        false));
        dlg.show();

        netPool.execute(
                new Runnable() {
                    @Override
                    public void run() {
                        try {
                            final JSONObject json =
                                    EspnRosterClient.getJson(
                                            "https://site.api.espn.com/apis/v2/sports/football/nfl/standings");
                            uiHandler.post(
                                    new Runnable() {
                                        @Override
                                        public void run() {
                                            renderNflClinchingUi(activity, body, json);
                                        }
                                    });
                        } catch (final Exception e) {
                            uiHandler.post(
                                    new Runnable() {
                                        @Override
                                        public void run() {
                                            body.removeAllViews();
                                            body.addView(
                                                    makeLabel(
                                                            activity,
                                                            "Unable to load live NFL standings: "
                                                                    + e.getMessage(),
                                                            12.2f,
                                                            CRIMSON,
                                                            false));
                                        }
                                    });
                        }
                    }
                });
    }

    private static void renderNflClinchingUi(
            final Activity activity, final LinearLayout body, final JSONObject root) {
        final String[] activeConf = {"AFC"};
        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        LinearLayout tabs = new LinearLayout(activity);
                        tabs.setOrientation(LinearLayout.HORIZONTAL);
                        for (final String c : new String[] {"AFC", "NFC"}) {
                            boolean on = c.equals(activeConf[0]);
                            tabs.addView(
                                    makePillBtn(
                                            activity,
                                            c + " Playoff Picture",
                                            on ? GOLD : 0xFF15202E,
                                            on ? GOLD_DARK_FG : Color.WHITE,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    activeConf[0] = c;
                                                    rebuild[0].run();
                                                }
                                            }),
                                    new LinearLayout.LayoutParams(
                                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                            if ("AFC".equals(c)) tabs.addView(spaceH(activity, 8));
                        }
                        body.addView(tabs);
                        body.addView(spaceV(activity, 8));

                        List<JSONObject> entries = extractConferenceEntries(root, activeConf[0]);
                        Collections.sort(
                                entries,
                                new Comparator<JSONObject>() {
                                    @Override
                                    public int compare(JSONObject a, JSONObject b) {
                                        int sa = extractStatInt(a, "playoffSeed", 99);
                                        int sb = extractStatInt(b, "playoffSeed", 99);
                                        if (sa <= 0) sa = 99;
                                        if (sb <= 0) sb = 99;
                                        if (sa != sb) return sa - sb;
                                        return extractStatInt(b, "wins", 0)
                                                - extractStatInt(a, "wins", 0);
                                    }
                                });

                        double seed7Wins = 0.0;
                        if (entries.size() >= 7) {
                            JSONObject s7 = entries.get(6);
                            seed7Wins =
                                    extractStatInt(s7, "wins", 0)
                                            + 0.5 * extractStatInt(s7, "ties", 0);
                        }

                        for (int i = 0; i < entries.size(); i++) {
                            if (i == 7) {
                                TextView cut =
                                        makeLabel(
                                                activity,
                                                "▲ SEEDS 1–7 IN PLAYOFFS  •  ▼ BUBBLE / IN THE HUNT",
                                                10.8f,
                                                CRIMSON,
                                                true);
                                cut.setGravity(Gravity.CENTER);
                                body.addView(cut);
                                body.addView(spaceV(activity, 6));
                            }
                            JSONObject e = entries.get(i);
                            JSONObject tm = e.optJSONObject("team");
                            String name =
                                    tm != null
                                            ? tm.optString(
                                                    "shortDisplayName",
                                                    tm.optString("displayName", "NFL"))
                                            : "NFL";
                            int w = extractStatInt(e, "wins", 0);
                            int l = extractStatInt(e, "losses", 0);
                            int t = extractStatInt(e, "ties", 0);
                            String clincher = extractStatDisplay(e, "clincher");
                            int rem = Math.max(0, 17 - (w + l + t));
                            double effW = w + 0.5 * t;

                            String statusTxt;
                            int stColor;
                            if (clincher.contains("*") || clincher.contains("z")) {
                                statusTxt = "CLINCHED #1 BYE";
                                stColor = EMERALD;
                            } else if (clincher.contains("y")) {
                                statusTxt = "CLINCHED DIVISION";
                                stColor = EMERALD;
                            } else if (clincher.contains("x")) {
                                statusTxt = "CLINCHED PLAYOFF BERTH";
                                stColor = EMERALD;
                            } else if (clincher.contains("e")) {
                                statusTxt = "ELIMINATED";
                                stColor = CRIMSON;
                            } else if (i < 7) {
                                statusTxt =
                                        String.format(
                                                Locale.US,
                                                "IN FIELD (+%.1fG vs #7 • %dG left)",
                                                Math.max(0.0, effW - seed7Wins),
                                                rem);
                                stColor = SKY;
                            } else {
                                statusTxt =
                                        String.format(
                                                Locale.US,
                                                "IN THE HUNT (%.1fG back of #7 • %dG left)",
                                                Math.max(0.0, seed7Wins - effW),
                                                rem);
                                stColor = GOLD;
                            }

                            LinearLayout row = new LinearLayout(activity);
                            row.setOrientation(LinearLayout.HORIZONTAL);
                            row.setGravity(Gravity.CENTER_VERTICAL);
                            row.setPadding(
                                    dp(activity, 10),
                                    dp(activity, 7),
                                    dp(activity, 10),
                                    dp(activity, 7));
                            row.setBackground(
                                    roundedBg(
                                            0xFF0E1723,
                                            i < 7 ? 0x4450E39A : 0x1FFFFFFF,
                                            dp(activity, 1),
                                            dp(activity, 10)));

                            LinearLayout left = new LinearLayout(activity);
                            left.setOrientation(LinearLayout.VERTICAL);
                            left.addView(
                                    makeLabel(
                                            activity,
                                            "#"
                                                    + (i + 1)
                                                    + "  "
                                                    + name
                                                    + " ("
                                                    + w
                                                    + "-"
                                                    + l
                                                    + (t > 0 ? ("-" + t) : "")
                                                    + ")",
                                            13.0f,
                                            Color.WHITE,
                                            true));
                            left.addView(makeLabel(activity, statusTxt, 10.8f, stColor, true));
                            row.addView(
                                    left,
                                    new LinearLayout.LayoutParams(
                                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                            body.addView(row);
                            body.addView(spaceV(activity, 5));
                        }
                    }
                };
        rebuild[0].run();
    }

    private static List<JSONObject> extractConferenceEntries(JSONObject root, String confAbbr) {
        List<JSONObject> out = new ArrayList<>();
        if (root == null) return out;
        JSONArray children = root.optJSONArray("children");
        if (children == null) return out;
        for (int i = 0; i < children.length(); i++) {
            JSONObject ch = children.optJSONObject(i);
            if (ch == null) continue;
            String abbr = ch.optString("abbreviation", ch.optString("name", "")).toUpperCase(Locale.US);
            if (!abbr.contains(confAbbr)) continue;
            JSONObject st = ch.optJSONObject("standings");
            JSONArray entries = st != null ? st.optJSONArray("entries") : null;
            if (entries != null) {
                for (int k = 0; k < entries.length(); k++) {
                    JSONObject e = entries.optJSONObject(k);
                    if (e != null) out.add(e);
                }
            }
            JSONArray divs = ch.optJSONArray("children");
            if (divs != null) {
                for (int d = 0; d < divs.length(); d++) {
                    JSONObject dv = divs.optJSONObject(d);
                    JSONObject dst = dv != null ? dv.optJSONObject("standings") : null;
                    JSONArray dent = dst != null ? dst.optJSONArray("entries") : null;
                    if (dent != null) {
                        for (int k = 0; k < dent.length(); k++) {
                            JSONObject e = dent.optJSONObject(k);
                            if (e != null) out.add(e);
                        }
                    }
                }
            }
        }
        return out;
    }

    private static int extractStatInt(JSONObject entry, String statName, int fallback) {
        JSONArray stats = entry.optJSONArray("stats");
        if (stats == null) return fallback;
        for (int i = 0; i < stats.length(); i++) {
            JSONObject s = stats.optJSONObject(i);
            if (s != null && statName.equals(s.optString("name"))) {
                return (int) Math.round(s.optDouble("value", fallback));
            }
        }
        return fallback;
    }

    private static String extractStatDisplay(JSONObject entry, String statName) {
        JSONArray stats = entry.optJSONArray("stats");
        if (stats == null) return "";
        for (int i = 0; i < stats.length(); i++) {
            JSONObject s = stats.optJSONObject(i);
            if (s != null && statName.equals(s.optString("name"))) {
                return s.optString("displayValue", "");
            }
        }
        return "";
    }

    // =========================================================================
    // 5. HEAD-TO-HEAD MATCHUP PREVIEW CARD
    // =========================================================================
    public static void showHeadToHeadMatchupPreviewSheet(
            final Activity activity,
            final UiTheme theme,
            final EspnRosterClient rosterClient,
            final LoadMatchupCallback cb) {
        final LinearLayout body = new LinearLayout(activity);
        final Dialog dlg =
                createSheet(
                        activity,
                        "Head-to-Head Matchup Preview",
                        "RECORDS, TV NETWORK, STADIUM / DOME & KEY LEADERS",
                        body);
        body.addView(
                makeLabel(activity, "Loading live slate matchups...", 12.2f, 0xFF94A3B8, false));
        dlg.show();

        rosterClient.fetchLiveScoreboard(
                "all",
                new EspnRosterClient.LiveScoreboardCallback() {
                    @Override
                    public void onSuccess(final List<EspnRosterClient.LiveScoreboardGame> games) {
                        if (games == null || games.isEmpty()) {
                            body.removeAllViews();
                            body.addView(
                                    makeLabel(
                                            activity,
                                            "No scheduled matchups available right now.",
                                            12.2f,
                                            0xFF94A3B8,
                                            false));
                            return;
                        }
                        final int[] idx = {0};
                        final Runnable[] render = new Runnable[1];
                        render[0] =
                                new Runnable() {
                                    @Override
                                    public void run() {
                                        body.removeAllViews();
                                        final EspnRosterClient.LiveScoreboardGame g =
                                                games.get(idx[0] % games.size());
                                        body.addView(
                                                makePillBtn(
                                                        activity,
                                                        "Switch Matchup ("
                                                                + (idx[0] + 1)
                                                                + "/"
                                                                + Math.min(games.size(), 45)
                                                                + "): "
                                                                + g.awayAbbrev
                                                                + " @ "
                                                                + g.homeAbbrev
                                                                + " ›",
                                                        0xFF162231,
                                                        GOLD,
                                                        new View.OnClickListener() {
                                                            @Override
                                                            public void onClick(View v) {
                                                                idx[0] =
                                                                        (idx[0] + 1)
                                                                                % Math.min(
                                                                                        games.size(),
                                                                                        45);
                                                                render[0].run();
                                                            }
                                                        }));
                                        body.addView(spaceV(activity, 8));

                                        boolean rev = isGameScoreRevealed(activity, g.eventId);
                                        LinearLayout card = new LinearLayout(activity);
                                        card.setOrientation(LinearLayout.VERTICAL);
                                        card.setPadding(
                                                dp(activity, 13),
                                                dp(activity, 11),
                                                dp(activity, 13),
                                                dp(activity, 11));
                                        card.setBackground(
                                                roundedBg(
                                                        0xFF0F1825,
                                                        0x55FCC934,
                                                        dp(activity, 1),
                                                        dp(activity, 14)));

                                        card.addView(
                                                makeLabel(
                                                        activity,
                                                        g.eventHeadline.isEmpty()
                                                                ? (g.league.toUpperCase(Locale.US)
                                                                        + " MATCHUP PREVIEW")
                                                                : g.eventHeadline,
                                                        11.2f,
                                                        GOLD,
                                                        true));
                                        card.addView(
                                                makeLabel(
                                                        activity,
                                                        (g.awayRank > 0
                                                                        ? ("#" + g.awayRank + " ")
                                                                        : "")
                                                                + g.awayName
                                                                + " ("
                                                                + (g.awayRecord.isEmpty()
                                                                        ? "—"
                                                                        : g.awayRecord)
                                                                + ")  @  "
                                                                + (g.homeRank > 0
                                                                        ? ("#" + g.homeRank + " ")
                                                                        : "")
                                                                + g.homeName
                                                                + " ("
                                                                + (g.homeRecord.isEmpty()
                                                                        ? "—"
                                                                        : g.homeRecord)
                                                                + ")",
                                                        15.0f,
                                                        Color.WHITE,
                                                        true));
                                        card.addView(spaceV(activity, 6));
                                        card.addView(
                                                makeLabel(
                                                        activity,
                                                        "Status: "
                                                                + g.statusDetail
                                                                + ("pre".equals(g.state)
                                                                        ? ""
                                                                        : (" • Score: "
                                                                                + (rev
                                                                                        ? (g.awayScore
                                                                                                + "-"
                                                                                                + g.homeScore)
                                                                                        : "••-••"))),
                                                        12.0f,
                                                        EMERALD,
                                                        true));
                                        card.addView(
                                                makeLabel(
                                                        activity,
                                                        "Broadcast TV: "
                                                                + (g.broadcast.isEmpty()
                                                                        ? "Check Local Listings"
                                                                        : g.broadcast),
                                                        11.8f,
                                                        SKY,
                                                        false));
                                        card.addView(
                                                makeLabel(
                                                        activity,
                                                        "Stadium: "
                                                                + (g.venueName.isEmpty()
                                                                        ? "TBD"
                                                                        : g.venueName)
                                                                + (g.venueCity.isEmpty()
                                                                        ? ""
                                                                        : (" ("
                                                                                + g.venueCity
                                                                                + ")"))
                                                                + (g.venueIndoor
                                                                        ? " • Indoor Dome"
                                                                        : " • Outdoor Turf"),
                                                        11.8f,
                                                        0xFFCBD5E1,
                                                        false));
                                        if (!g.topLeaderName.isEmpty()) {
                                            card.addView(
                                                    makeLabel(
                                                            activity,
                                                            "Featured Leader: "
                                                                    + g.topLeaderName
                                                                    + " ("
                                                                    + g.topLeaderStat
                                                                    + ")",
                                                            11.8f,
                                                            GOLD,
                                                            true));
                                        }
                                        body.addView(card);
                                        body.addView(spaceV(activity, 10));

                                        LinearLayout acts = new LinearLayout(activity);
                                        acts.setOrientation(LinearLayout.HORIZONTAL);
                                        acts.addView(
                                                makePillBtn(
                                                        activity,
                                                        "Share Preview",
                                                        0xFF172536,
                                                        Color.WHITE,
                                                        new View.OnClickListener() {
                                                            @Override
                                                            public void onClick(View v) {
                                                                String txt =
                                                                        g.awayName
                                                                                + " ("
                                                                                + g.awayRecord
                                                                                + ") @ "
                                                                                + g.homeName
                                                                                + " ("
                                                                                + g.homeRecord
                                                                                + ") • "
                                                                                + g.statusDetail
                                                                                + (g.broadcast.isEmpty()
                                                                                        ? ""
                                                                                        : (" • TV: "
                                                                                                + g.broadcast))
                                                                                + (g.venueName.isEmpty()
                                                                                        ? ""
                                                                                        : (" • "
                                                                                                + g.venueName));
                                                                ClipboardManager cm =
                                                                        (ClipboardManager)
                                                                                activity
                                                                                        .getSystemService(
                                                                                                Context
                                                                                                        .CLIPBOARD_SERVICE);
                                                                if (cm != null) {
                                                                    cm.setPrimaryClip(
                                                                            ClipData.newPlainText(
                                                                                    "Matchup Preview",
                                                                                    txt));
                                                                }
                                                                Intent send =
                                                                        new Intent(
                                                                                Intent.ACTION_SEND);
                                                                send.setType("text/plain");
                                                                send.putExtra(
                                                                        Intent.EXTRA_TEXT, txt);
                                                                activity.startActivity(
                                                                        Intent.createChooser(
                                                                                send,
                                                                                "Share Matchup Preview"));
                                                            }
                                                        }),
                                                new LinearLayout.LayoutParams(
                                                        0,
                                                        ViewGroup.LayoutParams.WRAP_CONTENT,
                                                        1f));
                                        acts.addView(spaceH(activity, 8));
                                        acts.addView(
                                                makePillBtn(
                                                        activity,
                                                        "Load Into Scorekeeper",
                                                        GOLD,
                                                        GOLD_DARK_FG,
                                                        new View.OnClickListener() {
                                                            @Override
                                                            public void onClick(View v) {
                                                                dlg.dismiss();
                                                                if (cb != null)
                                                                    cb.onLoadMatchupIntoScorekeeper(
                                                                            g, false);
                                                            }
                                                        }),
                                                new LinearLayout.LayoutParams(
                                                        0,
                                                        ViewGroup.LayoutParams.WRAP_CONTENT,
                                                        1.2f));
                                        body.addView(acts);
                                    }
                                };
                        render[0].run();
                    }

                    @Override
                    public void onError(String message) {
                        body.removeAllViews();
                        body.addView(makeLabel(activity, message, 12.2f, CRIMSON, false));
                    }
                });
    }

    // =========================================================================
    // 6. ZERO-SPOILER DVR LATE-WATCH TOGGLE SHEET
    // =========================================================================
    public static void showDvrSpoilerShieldSheet(
            final Activity activity, final UiTheme theme, final LoadMatchupCallback cb) {
        final LinearLayout body = new LinearLayout(activity);
        final Dialog dlg =
                createSheet(
                        activity,
                        "Zero-Spoiler DVR Late-Watch Mode",
                        "MASK LIVE & FINAL SCORES (•• - ••) UNTIL YOU TAP REVEAL",
                        body);

        final Runnable[] render = new Runnable[1];
        render[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        body.removeAllViews();
                        boolean on = isDvrSpoilerShieldEnabled(activity);
                        body.addView(
                                makeLabel(
                                        activity,
                                        on
                                                ? "✓ DVR SPOILER SHIELD IS ON (SCORES MASKED •• - ••)"
                                                : "DVR SPOILER SHIELD IS OFF (SCORES VISIBLE)",
                                        14.0f,
                                        on ? EMERALD : GOLD,
                                        true));
                        body.addView(spaceV(activity, 6));
                        body.addView(
                                makeLabel(
                                        activity,
                                        "Recording an NFL or NCAA game while coaching or watching your kid's youth football game? Turn DVR Spoiler Shield ON so live and final scores are masked across the Live Hub, Red-Zone Ticker, and Box-Score Drawer until you explicitly reveal an individual game.",
                                        12.0f,
                                        0xFFCBD5E1,
                                        false));
                        body.addView(spaceV(activity, 12));
                        body.addView(
                                makePillBtn(
                                        activity,
                                        on
                                                ? "Turn DVR Spoiler Shield OFF (Show All Scores)"
                                                : "Turn DVR Spoiler Shield ON (Mask All Scores)",
                                        GOLD,
                                        GOLD_DARK_FG,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                toggleDvrSpoilerShield(activity);
                                                if (cb != null) cb.onDvrShieldChanged();
                                                render[0].run();
                                            }
                                        }));
                    }
                };
        render[0].run();
        dlg.show();
    }

    // =========================================================================
    // 7. 1-TAP LOAD LIVE PRO / COLLEGE MATCHUP INTO SCOREKEEPER
    // =========================================================================
    public static void showLoadLiveMatchupToScorekeeperSheet(
            final Activity activity,
            final UiTheme theme,
            final EspnRosterClient rosterClient,
            final LoadMatchupCallback cb) {
        final LinearLayout body = new LinearLayout(activity);
        final Dialog dlg =
                createSheet(
                        activity,
                        "Load Pro / NCAA Into Scorekeeper",
                        "1-TAP 0–0 KICKOFF SETUP OR LIVE SCORE MIRROR",
                        body);
        body.addView(
                makeLabel(
                        activity,
                        "Loading live NFL & NCAA matchups...",
                        12.2f,
                        0xFF94A3B8,
                        false));
        dlg.show();

        rosterClient.fetchLiveScoreboard(
                "all",
                new EspnRosterClient.LiveScoreboardCallback() {
                    @Override
                    public void onSuccess(final List<EspnRosterClient.LiveScoreboardGame> games) {
                        body.removeAllViews();
                        if (games == null || games.isEmpty()) {
                            body.addView(
                                    makeLabel(
                                            activity,
                                            "No live or scheduled matchups found right now.",
                                            12.2f,
                                            0xFF94A3B8,
                                            false));
                            return;
                        }
                        for (int i = 0; i < Math.min(games.size(), 45); i++) {
                            final EspnRosterClient.LiveScoreboardGame g = games.get(i);
                            boolean rev = isGameScoreRevealed(activity, g.eventId);
                            String status =
                                    "pre".equals(g.state)
                                            ? g.statusDetail
                                            : ((rev
                                                            ? (g.awayScore + "-" + g.homeScore)
                                                            : "••-••")
                                                    + " • "
                                                    + g.statusDetail);
                            LinearLayout row = new LinearLayout(activity);
                            row.setOrientation(LinearLayout.VERTICAL);
                            row.setPadding(
                                    dp(activity, 10),
                                    dp(activity, 8),
                                    dp(activity, 10),
                                    dp(activity, 8));
                            row.setBackground(
                                    roundedBg(0xFF0E1723, 0x26FFFFFF, dp(activity, 1), dp(activity, 11)));
                            row.addView(
                                    makeLabel(
                                            activity,
                                            g.league.toUpperCase(Locale.US) + " • " + status,
                                            10.8f,
                                            GOLD,
                                            true));
                            row.addView(
                                    makeLabel(
                                            activity,
                                            g.awayName + " @ " + g.homeName,
                                            13.5f,
                                            Color.WHITE,
                                            true));
                            row.addView(spaceV(activity, 6));

                            LinearLayout btns = new LinearLayout(activity);
                            btns.setOrientation(LinearLayout.HORIZONTAL);
                            btns.addView(
                                    makePillBtn(
                                            activity,
                                            "0–0 Kickoff",
                                            0xFF172636,
                                            Color.WHITE,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    dlg.dismiss();
                                                    if (cb != null)
                                                        cb.onLoadMatchupIntoScorekeeper(g, false);
                                                }
                                            }),
                                    new LinearLayout.LayoutParams(
                                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                            btns.addView(spaceH(activity, 6));
                            btns.addView(
                                    makePillBtn(
                                            activity,
                                            "Mirror Live",
                                            GOLD,
                                            GOLD_DARK_FG,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    dlg.dismiss();
                                                    if (cb != null)
                                                        cb.onLoadMatchupIntoScorekeeper(g, true);
                                                }
                                            }),
                                    new LinearLayout.LayoutParams(
                                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                            row.addView(btns);
                            body.addView(row);
                            body.addView(spaceV(activity, 6));
                        }
                    }

                    @Override
                    public void onError(String message) {
                        body.removeAllViews();
                        body.addView(makeLabel(activity, message, 12.2f, CRIMSON, false));
                    }
                });
    }
}
