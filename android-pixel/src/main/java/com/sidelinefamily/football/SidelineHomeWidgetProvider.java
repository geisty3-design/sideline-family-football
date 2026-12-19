package com.sidelinefamily.football;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.os.Build;
import android.widget.RemoteViews;
import java.util.Locale;

/**
 * Android 18 Pixel Launcher Live Scorebug Home-Screen Widget (4x2 resizable).
 * Renders a crisp broadcast scorebug Canvas bitmap (beveled team shields, cached NFL/NCAA logos,
 * tabular scores, possession dot, period/clock gold capsule, and down & distance) plus
 * 1-tap [+6 AWAY], [DOWN ›], and [+6 HOME] RemoteViews actions directly from the Pixel home screen.
 */
public final class SidelineHomeWidgetProvider extends AppWidgetProvider {

    public static final String ACTION_WIDGET_AWAY_TD =
            "com.sidelinefamily.football.ACTION_WIDGET_AWAY_TD";
    public static final String ACTION_WIDGET_HOME_TD =
            "com.sidelinefamily.football.ACTION_WIDGET_HOME_TD";
    public static final String ACTION_WIDGET_NEXT_DOWN =
            "com.sidelinefamily.football.ACTION_WIDGET_NEXT_DOWN";
    public static final String ACTION_WIDGET_REFRESH =
            "com.sidelinefamily.football.ACTION_WIDGET_REFRESH";

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        if (context == null || appWidgetManager == null || appWidgetIds == null) return;
        GameState g = loadOrFallbackGame(context);
        updateWidgetIds(context, appWidgetManager, appWidgetIds, g);
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        if (context == null || intent == null) return;
        String action = intent.getAction();
        if (action == null) return;

        if (ACTION_WIDGET_REFRESH.equals(action)) {
            refreshAllWidgets(context, null);
            return;
        }

        if (ACTION_WIDGET_AWAY_TD.equals(action)
                || ACTION_WIDGET_HOME_TD.equals(action)
                || ACTION_WIDGET_NEXT_DOWN.equals(action)) {
            String mappedLockAction;
            if (ACTION_WIDGET_AWAY_TD.equals(action)) {
                mappedLockAction = LockScreenScorebugReceiver.ACTION_AWAY_TD;
            } else if (ACTION_WIDGET_HOME_TD.equals(action)) {
                mappedLockAction = LockScreenScorebugReceiver.ACTION_HOME_TD;
            } else {
                mappedLockAction = LockScreenScorebugReceiver.ACTION_NEXT_DOWN;
            }

            LockScreenScorebugReceiver.LiveActionListener live =
                    LockScreenScorebugReceiver.getLiveActionListener();
            if (live != null) {
                live.onLockScreenAction(mappedLockAction);
                return;
            }

            // Background SQLite update when MainActivity is not open
            SidelineDatabaseHelper db = new SidelineDatabaseHelper(context);
            GameState g = db.loadActiveDraftOrNull();
            if (g == null) g = GameState.createFresh("youth_flag");
            FootballRulesEngine.LevelSpec lvl = FootballRulesEngine.getLevelById(g.levelId);

            if (ACTION_WIDGET_NEXT_DOWN.equals(action)) {
                if (g.down < 4) {
                    g.down += 1;
                } else {
                    g.possession = "away".equals(g.possession) ? "home" : "away";
                    g.down = 1;
                    g.yardsToGo = GameState.computeDefaultYardsToGo(lvl, g.ballOn, g.possession);
                }
            } else {
                String side = ACTION_WIDGET_AWAY_TD.equals(action) ? "away" : "home";
                int tdPts = 6;
                for (FootballRulesEngine.ScorePlay sp : lvl.scoringPlays) {
                    if (sp.isTD) {
                        tdPts = sp.points;
                        break;
                    }
                }
                int pIdx = Math.max(0, g.period - 1);
                g.ensurePeriodIndex(pIdx);
                if ("away".equals(side)) {
                    g.awayScore += tdPts;
                    g.awayPeriodScores.set(pIdx, g.awayPeriodScores.get(pIdx) + tdPts);
                } else {
                    g.homeScore += tdPts;
                    g.homePeriodScores.set(pIdx, g.homePeriodScores.get(pIdx) + tdPts);
                }
                g.pendingPatSide = side;
                String teamName = "away".equals(side) ? g.awayName : g.homeName;
                g.plays.add(0, new GameState.PlayEntry(
                        g.getPeriodShortLabel(g.period),
                        GameState.formatClock(g.clockSeconds),
                        side,
                        teamName,
                        tdPts,
                        "Touchdown (Home-Screen Widget)",
                        "",
                        g.awayScore,
                        g.homeScore));
            }
            db.saveActiveDraft(g);
            refreshAllWidgets(context, g);
        }
    }

    public static void refreshAllWidgets(Context context, GameState explicitState) {
        if (context == null) return;
        try {
            AppWidgetManager mgr = AppWidgetManager.getInstance(context);
            if (mgr == null) return;
            ComponentName cn = new ComponentName(context, SidelineHomeWidgetProvider.class);
            int[] ids = mgr.getAppWidgetIds(cn);
            if (ids == null || ids.length == 0) return;
            GameState g = explicitState != null ? explicitState : loadOrFallbackGame(context);
            updateWidgetIds(context, mgr, ids, g);
        } catch (Throwable ignored) {
        }
    }

    public static boolean isPinWidgetSupported(Context context) {
        if (context == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false;
        AppWidgetManager mgr = AppWidgetManager.getInstance(context);
        return mgr != null && mgr.isRequestPinAppWidgetSupported();
    }

    public static boolean requestPinToHomeScreen(Context context) {
        if (context == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false;
        try {
            AppWidgetManager mgr = AppWidgetManager.getInstance(context);
            if (mgr == null || !mgr.isRequestPinAppWidgetSupported()) return false;
            ComponentName cn = new ComponentName(context, SidelineHomeWidgetProvider.class);
            Intent cb = new Intent(context, SidelineHomeWidgetProvider.class);
            cb.setAction(ACTION_WIDGET_REFRESH);
            PendingIntent successPi = PendingIntent.getBroadcast(
                    context,
                    2900,
                    cb,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            return mgr.requestPinAppWidget(cn, null, successPi);
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static GameState loadOrFallbackGame(Context context) {
        try {
            SidelineDatabaseHelper db = new SidelineDatabaseHelper(context.getApplicationContext());
            GameState g = db.loadActiveDraftOrNull();
            if (g != null) return g;
        } catch (Throwable ignored) {
        }
        return GameState.createFresh("youth_flag");
    }

    private static void updateWidgetIds(
            Context context, AppWidgetManager mgr, int[] ids, GameState g) {
        Bitmap bugBmp = renderWidgetScorebugBitmap(g);
        String awShort = shortTeamLabel(g.awayName);
        String hmShort = shortTeamLabel(g.homeName);
        String ordDown = g.down == 1 ? "1ST" : g.down == 2 ? "2ND" : g.down == 3 ? "3RD" : "4TH";

        int piFlags = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;

        Intent openIntent = new Intent(context, MainActivity.class);
        openIntent.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent openPi = PendingIntent.getActivity(context, 2901, openIntent, piFlags);

        PendingIntent awayTdPi = buildBroadcastPi(context, ACTION_WIDGET_AWAY_TD, 2902, piFlags);
        PendingIntent nextDownPi = buildBroadcastPi(context, ACTION_WIDGET_NEXT_DOWN, 2903, piFlags);
        PendingIntent homeTdPi = buildBroadcastPi(context, ACTION_WIDGET_HOME_TD, 2904, piFlags);

        for (int widgetId : ids) {
            RemoteViews rv = new RemoteViews(context.getPackageName(), R.layout.widget_sideline_scorebug);
            rv.setImageViewBitmap(R.id.widget_scorebug_canvas, bugBmp);
            rv.setTextViewText(R.id.widget_btn_away_td, "+6 " + awShort);
            rv.setTextViewText(R.id.widget_btn_next_down, ordDown + " DOWN ›");
            rv.setTextViewText(R.id.widget_btn_home_td, "+6 " + hmShort);

            rv.setOnClickPendingIntent(R.id.widget_scorebug_canvas, openPi);
            rv.setOnClickPendingIntent(R.id.widget_btn_away_td, awayTdPi);
            rv.setOnClickPendingIntent(R.id.widget_btn_next_down, nextDownPi);
            rv.setOnClickPendingIntent(R.id.widget_btn_home_td, homeTdPi);

            mgr.updateAppWidget(widgetId, rv);
        }
    }

    private static PendingIntent buildBroadcastPi(
            Context context, String action, int reqCode, int flags) {
        Intent i = new Intent(context, SidelineHomeWidgetProvider.class);
        i.setAction(action);
        return PendingIntent.getBroadcast(context, reqCode, i, flags);
    }

    private static String shortTeamLabel(String raw) {
        if (raw == null || raw.trim().isEmpty()) return "TEAM";
        String clean = raw.trim().toUpperCase(Locale.US);
        return clean.length() <= 7 ? clean : clean.substring(0, 7);
    }

    private static Bitmap renderWidgetScorebugBitmap(GameState g) {
        int w = 880;
        int h = 230;
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);

        int awayColor = 0xFF000000 | (g.parseAwayColor() & 0x00FFFFFF);
        int homeColor = 0xFF000000 | (g.parseHomeColor() & 0x00FFFFFF);

        Paint bgP = new Paint(Paint.ANTI_ALIAS_FLAG);
        bgP.setShader(new LinearGradient(
                0f, 0f, w, 0f,
                new int[] {
                    UiTheme.blendColors(awayColor, 0xFF0B121A, 0.56f),
                    0xFF101923,
                    UiTheme.blendColors(homeColor, 0xFF0B121A, 0.56f)
                },
                new float[] {0f, 0.5f, 1f},
                Shader.TileMode.CLAMP));
        c.drawRoundRect(new RectF(2f, 2f, w - 2f, h - 2f), 32f, 32f, bgP);

        // Top subtle glass highlight
        Paint gloss = new Paint(Paint.ANTI_ALIAS_FLAG);
        gloss.setColor(0x16FFFFFF);
        c.drawRoundRect(new RectF(6f, 6f, w - 6f, h * 0.44f), 26f, 26f, gloss);

        Typeface condBold = Typeface.create("sans-serif-condensed", Typeface.BOLD);
        Typeface sansBold = Typeface.create("sans-serif", Typeface.BOLD);

        // Left: Away Shield + Team Name + Score
        boolean awayPoss = "away".equals(g.possession);
        ProStudioUi.drawShieldCrestDirect(
                c, 22f, 24f, 112f, g.awayName, awayColor, g.awayLogoUrl, awayPoss);

        Paint nameP = new Paint(Paint.ANTI_ALIAS_FLAG);
        nameP.setTypeface(condBold);
        nameP.setTextSize(30f);
        nameP.setColor(0xFFF3F6F9);
        String awTitle = (awayPoss ? "● " : "") + shortTeamLabel(g.awayName);
        c.drawText(awTitle, 148f, 64f, nameP);

        Paint scoreP = new Paint(Paint.ANTI_ALIAS_FLAG);
        scoreP.setTypeface(condBold);
        scoreP.setFontFeatureSettings("tnum");
        scoreP.setTextSize(74f);
        scoreP.setColor(Color.WHITE);
        c.drawText(String.valueOf(g.awayScore), 148f, 134f, scoreP);

        // Right: Home Shield + Team Name + Score
        boolean homePoss = "home".equals(g.possession);
        ProStudioUi.drawShieldCrestDirect(
                c, w - 134f, 24f, 112f, g.homeName, homeColor, g.homeLogoUrl, homePoss);

        nameP.setTextAlign(Paint.Align.RIGHT);
        String hmTitle = shortTeamLabel(g.homeName) + (homePoss ? " ●" : "");
        c.drawText(hmTitle, w - 148f, 64f, nameP);

        scoreP.setTextAlign(Paint.Align.RIGHT);
        c.drawText(String.valueOf(g.homeScore), w - 148f, 134f, scoreP);

        // Center Clock & Period Capsule
        float cx = w * 0.5f;
        Paint centerBox = new Paint(Paint.ANTI_ALIAS_FLAG);
        centerBox.setColor(0xD80A1017);
        RectF clockRect = new RectF(cx - 116f, 22f, cx + 116f, 138f);
        c.drawRoundRect(clockRect, 24f, 24f, centerBox);
        Paint centerRim = new Paint(Paint.ANTI_ALIAS_FLAG);
        centerRim.setStyle(Paint.Style.STROKE);
        centerRim.setStrokeWidth(2f);
        centerRim.setColor(0x55FCC934);
        c.drawRoundRect(clockRect, 24f, 24f, centerRim);

        Paint perP = new Paint(Paint.ANTI_ALIAS_FLAG);
        perP.setTypeface(sansBold);
        perP.setTextAlign(Paint.Align.CENTER);
        perP.setTextSize(22f);
        perP.setColor(0xFFFCC934);
        String perText = "final".equals(g.status)
                ? "FINAL"
                : ("halftime".equals(g.status) ? "HALFTIME" : g.getPeriodShortLabel(g.period));
        c.drawText(perText, cx, 54f, perP);

        Paint clkP = new Paint(Paint.ANTI_ALIAS_FLAG);
        clkP.setTypeface(condBold);
        clkP.setFontFeatureSettings("tnum");
        clkP.setTextAlign(Paint.Align.CENTER);
        clkP.setTextSize(54f);
        clkP.setColor(0xFF5CE085);
        c.drawText(GameState.formatClock(g.clockSeconds), cx, 118f, clkP);

        // Bottom Situation / Down & Distance Strip
        Paint barP = new Paint(Paint.ANTI_ALIAS_FLAG);
        barP.setColor(0xCC091016);
        RectF sitRect = new RectF(20f, 156f, w - 20f, h - 14f);
        c.drawRoundRect(sitRect, 18f, 18f, barP);

        FootballRulesEngine.LevelSpec lvl = FootballRulesEngine.getLevelById(g.levelId);
        Paint sitTxt = new Paint(Paint.ANTI_ALIAS_FLAG);
        sitTxt.setTypeface(sansBold);
        sitTxt.setFontFeatureSettings("tnum");
        sitTxt.setTextAlign(Paint.Align.CENTER);
        sitTxt.setTextSize(24f);
        sitTxt.setColor(0xFFE6EEF6);
        String bottomLine = g.formatDownAndDistance() + "   •   " + lvl.shortName.toUpperCase(Locale.US);
        if (bottomLine.length() > 48) {
            bottomLine = bottomLine.substring(0, 47) + "…";
        }
        c.drawText(bottomLine, cx, 198f, sitTxt);

        return bmp;
    }
}
