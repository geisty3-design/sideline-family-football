package com.sidelinefamily.football.watch;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import com.sidelinefamily.football.GameState;
import java.util.Locale;

/**
 * Pixel Watch 4 Watch-Face Live Ongoing Score Indicator & Complication Pill.
 * Uses pure Wear OS / Android SDK ongoing CATEGORY_STOPWATCH notification metadata so
 * Wear OS 4/5/6 displays a live ongoing activity pill right at the bottom of the active watch face
 * (plus 1-tap [+6 Away], [Down ›], and [+6 Home] quick actions in the watch tray).
 */
public final class WatchOngoingComplicationHelper {

    public static final String CHANNEL_ID = "sideline_watch4_ongoing_scorebug_v1";
    public static final int NOTIFICATION_ID = 4401;
    public static final String EXTRA_WATCH_QUICK_ACTION = "sideline_watch_quick_action";
    public static final String ACTION_AWAY_TD = "away_td";
    public static final String ACTION_HOME_TD = "home_td";
    public static final String ACTION_NEXT_DOWN = "next_down";

    private WatchOngoingComplicationHelper() {}

    public static void ensureChannel(Context context) {
        if (context == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return;
        NotificationManager nm =
                (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        NotificationChannel ch = new NotificationChannel(
                CHANNEL_ID,
                "Pixel Watch 4 Watch-Face Live Scorebug",
                NotificationManager.IMPORTANCE_LOW);
        ch.setDescription("Surfaces live football score & game clock pill on your Pixel Watch 4 watch face");
        ch.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
        ch.setShowBadge(false);
        nm.createNotificationChannel(ch);
    }

    @SuppressWarnings("deprecation")
    public static void publishOrUpdate(Context context, GameState g, boolean clockRunning) {
        if (context == null || g == null) return;
        try {
            ensureChannel(context);
            NotificationManager nm =
                    (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return;

            String aw = shortCode(g.awayName);
            String hm = shortCode(g.homeName);
            String scoreCompact = aw + " " + g.awayScore + "–" + g.homeScore + " " + hm;
            String title = scoreCompact + " • " + g.getPeriodShortLabel(g.period)
                    + " " + GameState.formatClock(g.clockSeconds);
            String sit = g.formatDownAndDistance();

            int piFlags = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;

            Intent openIntent = new Intent(context, WatchMainActivity.class);
            openIntent.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            PendingIntent contentPi = PendingIntent.getActivity(context, 4410, openIntent, piFlags);

            PendingIntent awayPi = buildQuickPi(context, ACTION_AWAY_TD, 4411, piFlags);
            PendingIntent downPi = buildQuickPi(context, ACTION_NEXT_DOWN, 4412, piFlags);
            PendingIntent homePi = buildQuickPi(context, ACTION_HOME_TD, 4413, piFlags);

            Notification.Builder b = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                    ? new Notification.Builder(context, CHANNEL_ID)
                    : new Notification.Builder(context);

            b.setSmallIcon(R.mipmap.ic_launcher)
                    .setContentTitle(title)
                    .setContentText(sit)
                    .setSubText(scoreCompact)
                    .setContentIntent(contentPi)
                    .setOngoing(true)
                    .setOnlyAlertOnce(true)
                    .setCategory(Notification.CATEGORY_STOPWATCH)
                    .setVisibility(Notification.VISIBILITY_PUBLIC);

            if (clockRunning && g.clockSeconds > 0 && !"final".equals(g.status)) {
                b.setUsesChronometer(true);
                b.setWhen(System.currentTimeMillis() + (g.clockSeconds * 1000L));
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    b.setChronometerCountDown(true);
                }
            } else {
                b.setUsesChronometer(false);
                b.setShowWhen(false);
            }

            b.addAction(new Notification.Action.Builder(
                    null, "+6 " + aw, awayPi).build());
            b.addAction(new Notification.Action.Builder(
                    null, "Down ›", downPi).build());
            b.addAction(new Notification.Action.Builder(
                    null, "+6 " + hm, homePi).build());

            nm.notify(NOTIFICATION_ID, b.build());
        } catch (Throwable ignored) {
        }
    }

    public static void cancel(Context context) {
        if (context == null) return;
        try {
            NotificationManager nm =
                    (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) {
                nm.cancel(NOTIFICATION_ID);
            }
        } catch (Throwable ignored) {
        }
    }

    private static PendingIntent buildQuickPi(
            Context context, String quickAction, int reqCode, int flags) {
        Intent i = new Intent(context, WatchMainActivity.class);
        i.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        i.putExtra(EXTRA_WATCH_QUICK_ACTION, quickAction);
        return PendingIntent.getActivity(context, reqCode, i, flags);
    }

    private static String shortCode(String raw) {
        if (raw == null || raw.trim().isEmpty()) return "TM";
        String clean = raw.trim().replaceAll("[^A-Za-z0-9]", "").toUpperCase(Locale.US);
        if (clean.isEmpty()) return "TM";
        return clean.length() <= 3 ? clean : clean.substring(0, 3);
    }
}
