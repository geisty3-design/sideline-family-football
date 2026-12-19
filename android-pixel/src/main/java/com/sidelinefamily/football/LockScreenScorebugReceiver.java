package com.sidelinefamily.football;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

/**
 * Android 18 Ongoing Live-Activity Lock-Screen & Always-On-Display Scorebug Notification.
 * Allows parents and coaches to read live score, clock, down & distance, and tap
 * [Start/Pause Clock], [+6 Away TD], or [+6 Home TD] directly from the Pixel lock screen
 * with gloves or wet hands without unlocking the phone.
 */
public final class LockScreenScorebugReceiver extends BroadcastReceiver {

    public static final String CHANNEL_ID = "sideline_live_scorebug_v1";
    public static final String WEAR_HAPTIC_CHANNEL_ID = "sideline_wear_ref_haptics_v1";
    public static final int NOTIFICATION_ID = 1804;
    public static final int WEAR_ALERT_NOTIFICATION_ID = 1805;

    public static final String ACTION_TOGGLE_CLOCK =
            "com.sidelinefamily.football.ACTION_LOCK_TOGGLE_CLOCK";
    public static final String ACTION_NEXT_DOWN =
            "com.sidelinefamily.football.ACTION_LOCK_NEXT_DOWN";
    public static final String ACTION_AWAY_TD =
            "com.sidelinefamily.football.ACTION_LOCK_AWAY_TD";
    public static final String ACTION_HOME_TD =
            "com.sidelinefamily.football.ACTION_LOCK_HOME_TD";
    public static final String ACTION_STOP_LOCKBUG =
            "com.sidelinefamily.football.ACTION_LOCK_STOP";

    public interface LiveActionListener {
        void onLockScreenAction(String action);
    }

    private static volatile LiveActionListener liveListener;

    public static void setLiveActionListener(LiveActionListener listener) {
        liveListener = listener;
    }

    public static LiveActionListener getLiveActionListener() {
        return liveListener;
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        if (context == null || intent == null) return;
        String action = intent.getAction();
        if (action == null) return;

        LiveActionListener active = liveListener;
        if (active != null) {
            active.onLockScreenAction(action);
            return;
        }

        // Background fallback if Activity was reclaimed by OS
        if (ACTION_STOP_LOCKBUG.equals(action)) {
            cancel(context);
            return;
        }

        SidelineDatabaseHelper db = new SidelineDatabaseHelper(context);
        GameState g = db.loadActiveDraftOrNull();
        if (g == null) return;

        if (ACTION_NEXT_DOWN.equals(action)) {
            FootballRulesEngine.LevelSpec lvl = FootballRulesEngine.getLevelById(g.levelId);
            if (g.down < 4) {
                g.down += 1;
            } else {
                g.possession = "away".equals(g.possession) ? "home" : "away";
                g.down = 1;
                g.yardsToGo = GameState.computeDefaultYardsToGo(lvl, g.ballOn, g.possession);
            }
            db.saveActiveDraft(g);
            publishOrUpdate(context, g, false, "");
            SidelineHomeWidgetProvider.refreshAllWidgets(context, g);
            return;
        }

        if (ACTION_AWAY_TD.equals(action) || ACTION_HOME_TD.equals(action)) {
            String side = ACTION_AWAY_TD.equals(action) ? "away" : "home";
            FootballRulesEngine.LevelSpec lvl = FootballRulesEngine.getLevelById(g.levelId);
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
                    "Touchdown (Wrist / Lock-Screen Quick Score)",
                    "",
                    g.awayScore,
                    g.homeScore));
            db.saveActiveDraft(g);
            publishOrUpdate(context, g, false, "");
            SidelineHomeWidgetProvider.refreshAllWidgets(context, g);
        }
    }

    public static void ensureChannel(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager nm =
                    (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return;
            NotificationChannel ch = new NotificationChannel(
                    CHANNEL_ID,
                    "Live Lock-Screen & Pixel Watch Scorebug",
                    NotificationManager.IMPORTANCE_LOW);
            ch.setDescription("Live score, game clock & 1-tap controls on Lock Screen & Pixel Watch");
            ch.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
            ch.setShowBadge(false);
            nm.createNotificationChannel(ch);

            NotificationChannel wearCh = new NotificationChannel(
                    WEAR_HAPTIC_CHANNEL_ID,
                    "Pixel Watch Haptic Referee Alerts",
                    NotificationManager.IMPORTANCE_HIGH);
            wearCh.setDescription("Wrist vibration warnings for 10s Play Clock, 3s Pass Clock & 2-Min Warning");
            wearCh.enableVibration(true);
            wearCh.setVibrationPattern(new long[] {0, 95, 70, 95});
            wearCh.setSound(null, null);
            wearCh.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
            wearCh.setShowBadge(false);
            nm.createNotificationChannel(wearCh);
        }
    }

    @SuppressWarnings("deprecation")
    public static void publishOrUpdate(
            Context context,
            GameState g,
            boolean clockRunning,
            String extraStatusNote) {
        if (context == null || g == null) return;
        try {
            ensureChannel(context);
            NotificationManager nm =
                    (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return;

            String awayPoss = "away".equals(g.possession) ? "🏈 " : "";
            String homePoss = "home".equals(g.possession) ? " 🏈" : "";
            String title = awayPoss + g.awayName + " " + g.awayScore
                    + "  —  " + g.homeScore + " " + g.homeName + homePoss;

            String subLine = g.getPeriodShortLabel(g.period)
                    + " • " + GameState.formatClock(g.clockSeconds)
                    + (clockRunning ? " (LIVE)" : " (PAUSED)")
                    + " • " + g.formatDownAndDistance();
            if (extraStatusNote != null && !extraStatusNote.isEmpty()) {
                subLine = extraStatusNote + " • " + subLine;
            }

            Intent openIntent = new Intent(context, MainActivity.class);
            openIntent.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            int piFlags = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;
            PendingIntent contentPi = PendingIntent.getActivity(context, 100, openIntent, piFlags);

            Notification.Builder b = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                    ? new Notification.Builder(context, CHANNEL_ID)
                    : new Notification.Builder(context);

            int accentColor = "away".equals(g.possession) ? g.parseAwayColor() : g.parseHomeColor();

            Notification.Action actClock = buildAction(
                    context,
                    101,
                    ACTION_TOGGLE_CLOCK,
                    clockRunning ? "⏸ Pause" : "▶ Start");
            Notification.Action actDown = buildAction(
                    context,
                    104,
                    ACTION_NEXT_DOWN,
                    "⏭ Down " + (g.down < 4 ? (g.down + 1) : 1));
            Notification.Action actAwayTd = buildAction(
                    context,
                    102,
                    ACTION_AWAY_TD,
                    "+6 " + trimWord(g.awayName, 8));
            Notification.Action actHomeTd = buildAction(
                    context,
                    103,
                    ACTION_HOME_TD,
                    "+6 " + trimWord(g.homeName, 8));

            b.setSmallIcon(R.mipmap.ic_launcher)
                    .setContentTitle(title)
                    .setContentText(subLine)
                    .setContentIntent(contentPi)
                    .setOngoing(true)
                    .setOnlyAlertOnce(true)
                    .setVisibility(Notification.VISIBILITY_PUBLIC)
                    .setColor(accentColor)
                    .setCategory(Notification.CATEGORY_STATUS);

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                b.setColorized(true);
            }

            // Phone lock-screen shows top 3 compact actions; paired Pixel Watch / Wear OS gets all 4!
            b.addAction(actClock);
            b.addAction(actAwayTd);
            b.addAction(actHomeTd);

            Notification.WearableExtender wearExt = new Notification.WearableExtender()
                    .addAction(actClock)
                    .addAction(actDown)
                    .addAction(actAwayTd)
                    .addAction(actHomeTd);
            b.extend(wearExt);

            nm.notify(NOTIFICATION_ID, b.build());
        } catch (SecurityException ignored) {
            // POST_NOTIFICATIONS not yet granted on Android 13+
        } catch (Exception ignored) {
        }
    }

    @SuppressWarnings("deprecation")
    public static void publishWristTimerHapticAlert(
            final Context context,
            GameState g,
            String alertTitle,
            String alertDetail) {
        if (context == null) return;
        try {
            ensureChannel(context);
            final NotificationManager nm =
                    (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return;

            Notification.Builder b = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                    ? new Notification.Builder(context, WEAR_HAPTIC_CHANNEL_ID)
                    : new Notification.Builder(context);

            int accent = g != null
                    ? ("away".equals(g.possession) ? g.parseAwayColor() : g.parseHomeColor())
                    : 0xFFF5B324;

            b.setSmallIcon(R.mipmap.ic_launcher)
                    .setContentTitle(alertTitle)
                    .setContentText(alertDetail)
                    .setAutoCancel(true)
                    .setVisibility(Notification.VISIBILITY_PUBLIC)
                    .setColor(accent)
                    .setCategory(Notification.CATEGORY_ALARM);

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                b.setTimeoutAfter(4500L);
            }

            if (g != null) {
                Notification.WearableExtender wearExt = new Notification.WearableExtender()
                        .addAction(buildAction(context, 101, ACTION_TOGGLE_CLOCK, "⏸/▶ Clock"))
                        .addAction(buildAction(context, 104, ACTION_NEXT_DOWN, "⏭ Next Down"));
                b.extend(wearExt);
            }

            nm.notify(WEAR_ALERT_NOTIFICATION_ID, b.build());
        } catch (Throwable ignored) {
        }
    }

    public static void cancel(Context context) {
        try {
            NotificationManager nm =
                    (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) {
                nm.cancel(NOTIFICATION_ID);
                nm.cancel(WEAR_ALERT_NOTIFICATION_ID);
            }
        } catch (Exception ignored) {
        }
    }

    private static Notification.Action buildAction(
            Context ctx, int reqCode, String actionStr, String label) {
        Intent i = new Intent(ctx, LockScreenScorebugReceiver.class);
        i.setAction(actionStr);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;
        PendingIntent pi = PendingIntent.getBroadcast(ctx, reqCode, i, flags);
        return new Notification.Action.Builder(0, label, pi).build();
    }

    private static String trimWord(String s, int max) {
        if (s == null || s.trim().isEmpty()) return "Team";
        String clean = s.trim();
        String[] parts = clean.split("\\s+");
        String last = parts[parts.length - 1];
        if (last.length() <= max) return last;
        return last.substring(0, max);
    }
}
