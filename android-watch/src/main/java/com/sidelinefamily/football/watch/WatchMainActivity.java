package com.sidelinefamily.football.watch;

import android.Manifest;
import android.app.Activity;
import android.app.Dialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.GestureDetector;
import android.view.Gravity;
import android.view.InputDevice;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import com.sidelinefamily.football.BayflLeagueManager;
import com.sidelinefamily.football.EspnRosterClient;
import com.sidelinefamily.football.FootballRulesEngine;
import com.sidelinefamily.football.GameState;
import com.sidelinefamily.football.ProStudioUi;
import com.sidelinefamily.football.UiTheme;
import java.text.SimpleDateFormat;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Date;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TimeZone;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Standalone Native Wear OS Activity for Google Pixel Watch 4 (41mm & 45mm Actua AMOLED).
 *
 * Features:
 * - True-black #000000 OLED circular chronograph UI with 360-degree dual-clock arcs
 * - Burn-In-Safe Wireframe Ambient Always-On Display (AOD) with <2% lit pixels & 60s pixel orbit
 * - Watch-Face Live Ongoing Score Pill & Complication Indicator (Wear OS 4/5/6)
 * - Broadcast Team Shield Crests + cached NFL/NCAA logos & 2dp geometric vector icons
 * - Dynamic Highlighted-Team Coloring (120Hz ValueAnimator morphing on tap)
 * - Pixel Watch 4 Rotating Crown support (cycles faces on Face 1, dials ±1 yd on Chains, or scrolls)
 * - Eyes-free Referee Haptic Countdowns (10s, 5s..1s, 0s horn, 2:00 Warning, Touchdown chime)
 * - Live Two-Way 6-Digit PIN Sync with Pixel Phone & Cloud Run + 100% Offline Watch Storage
 * - All 19 Official Rulebooks + Face 6 Live NFL & NCAA Wrist Score Ticker
 */
public final class WatchMainActivity extends Activity {

    private static final int PAGE_SCOREBUG = 0;
    private static final int PAGE_SCORE = 1;
    private static final int PAGE_CHAINS = 2;
    private static final int PAGE_SUBS_MPR = 3;
    private static final int PAGE_SYNC = 4;
    private static final int PAGE_LIVE_SCORES = 5;
    private static final int TOTAL_PAGES = 6;
    private static final int REQ_WATCH_NOTIF = 501;

    private static final long AOD_INACTIVITY_MS = 22000L;
    private static final int GOLD_BG = 0xFFF5B324;
    private static final int GOLD_FG = 0xFF141E18;

    private WatchSyncAndStorage store;
    private WatchSoundAndHaptics haptics;
    private GameState game;
    private UiTheme theme;

    private final EspnRosterClient watchEspnClient = new EspnRosterClient();
    private final List<EspnRosterClient.LiveScoreboardGame> watchLiveGames = new ArrayList<>();
    private String watchLiveLeagueFilter = "all";
    private boolean watchLiveLoading = false;

    private String highlightedSide = "away";
    private int activePage = PAGE_SCOREBUG;
    private String watchToolsCategory = "ref";

    private boolean gameClockRunning = false;
    private boolean playClockRunning = false;
    private int playClockTenths = 70;
    private int playClockMaxTenths = 70;
    private boolean playClockShowTenths = true;
    private String playClockLabel = "PASS";
    private int lastPlayBuzzSecond = -1;
    private boolean twoMinuteBuzzFiredThisHalf = false;
    private boolean applyingRemoteSync = false;
    private String syncStatusBadge = "";
    private String latestReleaseNote = "";
    private boolean watchOtaDownloading = false;
    private int watchOtaProgressPct = 0;
    private java.io.File pendingWatchOtaApk = null;
    private float crownAccumulator = 0f;

    // Wave 10: Wrist Practice Multi-Period Airhorn Chain
    private static final String[] PRACTICE_BLOCK_NAMES = {
        "WARMUP", "INDY DRILLS", "WATER BREAK", "INSIDE RUN", "7v7 SKELLY", "REDZONE"
    };
    private static final int[] PRACTICE_BLOCK_MINS = {10, 15, 5, 15, 20, 10};
    private boolean watchPracticeRunning = false;
    private int watchPracticeIdx = 0;
    private int watchPracticeSeconds = 10 * 60;
    private TextView tvLivePracticeChainPill;

    // Wave 5 Pillar 3: Wrist Sub-Rotation / Hydration Break Timer & 6-Play MPR Checkoff
    private boolean subTimerRunning = false;
    private int subTimerSeconds = 180;
    private int subTimerPresetSeconds = 180;
    private String subTimerLabel = "SUB";
    private TextView tvLiveSubTimer;

    // Burn-In-Safe Wireframe Ambient Always-On Display (AOD) state
    private boolean ambientAodActive = false;
    private int aodOrbitStep = 0;
    private TextView tvAodScoreLine;
    private TextView tvAodClock;
    private TextView tvAodSituation;
    private TextView activeWatchToastPill;

    private final Deque<String> undoStack = new ArrayDeque<>();
    private final Handler clockHandler = new Handler(Looper.getMainLooper());

    private FrameLayout rootFrame;
    private WatchRingOverlayView ringView;
    private FrameLayout pageHost;
    private ScrollView activeScrollView;
    private TextView tvLiveGameClock;
    private TextView tvLivePlayClock;
    private GestureDetector swipeDetector;

    private final Runnable watchPracticeChainTick = new Runnable() {
        @Override
        public void run() {
            if (!watchPracticeRunning || isFinishing()) return;
            if (watchPracticeSeconds > 1) {
                watchPracticeSeconds--;
                if (tvLivePracticeChainPill != null && activePage == PAGE_SUBS_MPR) {
                    tvLivePracticeChainPill.setText(
                            "⏸ " + PRACTICE_BLOCK_NAMES[watchPracticeIdx] + " "
                                    + GameState.formatClock(watchPracticeSeconds));
                }
                clockHandler.postDelayed(this, 1000L);
            } else {
                if (ambientAodActive) {
                    wakeFromWireframeAmbientAod();
                }
                haptics.expiredHorn();
                if (watchPracticeIdx + 1 < PRACTICE_BLOCK_NAMES.length) {
                    watchPracticeIdx++;
                    watchPracticeSeconds = PRACTICE_BLOCK_MINS[watchPracticeIdx] * 60;
                    toast("HORN • " + PRACTICE_BLOCK_NAMES[watchPracticeIdx] + " ("
                            + PRACTICE_BLOCK_MINS[watchPracticeIdx] + "m)");
                    if (activePage == PAGE_SUBS_MPR) {
                        renderCurrentFace();
                    }
                    clockHandler.postDelayed(this, 1000L);
                } else {
                    watchPracticeRunning = false;
                    watchPracticeIdx = 0;
                    watchPracticeSeconds = PRACTICE_BLOCK_MINS[0] * 60;
                    toast("PRACTICE COMPLETE!");
                    if (activePage == PAGE_SUBS_MPR) {
                        renderCurrentFace();
                    }
                }
            }
        }
    };

    private final Runnable subTimerTick = new Runnable() {
        @Override
        public void run() {
            if (!subTimerRunning || isFinishing()) return;
            if (subTimerSeconds > 0) {
                subTimerSeconds--;
                if (tvLiveSubTimer != null) {
                    tvLiveSubTimer.setText(subTimerLabel + " " + GameState.formatClock(subTimerSeconds));
                }
                if (subTimerSeconds == 0) {
                    subTimerRunning = false;
                    if (ambientAodActive) {
                        wakeFromWireframeAmbientAod();
                    }
                    haptics.twoMinuteWarningAlert();
                    toast("🔄 " + subTimerLabel + " ROTATION NOW!");
                    if (activePage == PAGE_SUBS_MPR) {
                        renderCurrentFace();
                    }
                    return;
                }
                clockHandler.postDelayed(this, 1000L);
            } else {
                subTimerRunning = false;
            }
        }
    };

    // Wave 6: Wrist 40-Yd Combine Laser Stopwatch
    private int watchCombineState = 0; // 0=idle, 1=set, 2=running
    private long watchCombineWhistleMs = 0L;
    private float watchCombineLastSec = 0f;
    private TextView tvLiveCombinePill;

    private final Runnable watchCombineTickRunnable = new Runnable() {
        @Override
        public void run() {
            if (watchCombineState != 2 || isFinishing()) return;
            if (tvLiveCombinePill != null && activePage == PAGE_SUBS_MPR) {
                float el = (System.currentTimeMillis() - watchCombineWhistleMs) / 1000f;
                tvLiveCombinePill.setText(String.format(Locale.US, "SPRINT %.2fs • TAP FINISH", el));
            }
            clockHandler.postDelayed(this, 60L);
        }
    };

    private final Runnable watchCombineWhistleRunnable = new Runnable() {
        @Override
        public void run() {
            if (watchCombineState != 1 || isFinishing()) return;
            watchCombineState = 2;
            watchCombineWhistleMs = System.currentTimeMillis();
            haptics.refereeWhistle();
            if (activePage == PAGE_SUBS_MPR) {
                renderCurrentFace();
            }
            clockHandler.postDelayed(watchCombineTickRunnable, 60L);
        }
    };

    private final Runnable enterAmbientAodTick = new Runnable() {
        @Override
        public void run() {
            if (isFinishing() || store == null || !store.isAutoAodEnabled()) return;
            enterWireframeAmbientAod();
        }
    };

    private final Runnable aodOrbitShiftTick = new Runnable() {
        @Override
        public void run() {
            if (!ambientAodActive || isFinishing()) return;
            aodOrbitStep = (aodOrbitStep + 1) % 12;
            applyAodBurnInOrbitOffset();
            clockHandler.postDelayed(this, 60000L);
        }
    };

    private final Runnable gameClockTick = new Runnable() {
        @Override
        public void run() {
            if (!gameClockRunning) return;
            if (game.clockSeconds > 0) {
                game.clockSeconds--;

                // 2-Minute Warning wrist buzz in Q2 / Q4 / H1 / H2
                boolean endOfHalf = (game.totalPeriods == 4 && (game.period == 2 || game.period == 4))
                        || (game.totalPeriods == 2 && (game.period == 1 || game.period == 2));
                if (endOfHalf && game.clockSeconds == 120 && !twoMinuteBuzzFiredThisHalf) {
                    twoMinuteBuzzFiredThisHalf = true;
                    gameClockRunning = false;
                    playClockRunning = false;
                    haptics.twoMinuteWarningAlert();
                    toast("⏱ 2:00 Warning!");
                    persistAndSync();
                    renderCurrentFace();
                    return;
                }

                updateLiveClocksAndRingOnly();
                if (game.clockSeconds == 0) {
                    gameClockRunning = false;
                    playClockRunning = false;
                    haptics.expiredHorn();
                    advanceQuarterOrHalfAutomatically();
                    return;
                }
                clockHandler.postDelayed(this, 1000L);
            } else {
                gameClockRunning = false;
                updateLiveClocksAndRingOnly();
            }
        }
    };

    private final Runnable playClockTick = new Runnable() {
        @Override
        public void run() {
            if (!playClockRunning) return;
            if (playClockTenths > 0) {
                playClockTenths--;

                if (playClockTenths % 10 == 0) {
                    int secLeft = playClockTenths / 10;
                    if ((secLeft == 10 || (secLeft <= 5 && secLeft >= 1))
                            && secLeft != lastPlayBuzzSecond) {
                        lastPlayBuzzSecond = secLeft;
                        haptics.countdownSecondPulse(secLeft);
                    }
                }

                updateLiveClocksAndRingOnly();
                if (playClockTenths == 0) {
                    playClockRunning = false;
                    haptics.expiredHorn();
                    updateLiveClocksAndRingOnly();
                    return;
                }
                clockHandler.postDelayed(this, 100L);
            } else {
                playClockRunning = false;
                updateLiveClocksAndRingOnly();
            }
        }
    };

    private final Runnable remotePollTick = new Runnable() {
        @Override
        public void run() {
            if (isFinishing() || store == null || !store.isSyncEnabled()) return;
            store.pollFromPhoneOrWebAsync();
            clockHandler.postDelayed(this, isWatchMarathonEcoSync() ? 6500L : 2200L);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);

        store = new WatchSyncAndStorage(this);
        haptics = new WatchSoundAndHaptics(this);
        game = store.loadSavedGameOrFresh();
        highlightedSide = game.possession;
        resetPlayClockForLevel(FootballRulesEngine.getLevelById(game.levelId));

        applyKeepAwakeFlag();
        refreshHighlightedTheme();

        store.setRemoteSyncListener(new WatchSyncAndStorage.RemoteSyncListener() {
            @Override
            public void onRemoteGameArrived(
                    GameState remoteGame, boolean remoteClockRunning, String source, int seq) {
                if (remoteGame == null || isFinishing()) return;
                int prevAway = game.awayScore;
                int prevHome = game.homeScore;
                applyingRemoteSync = true;
                try {
                    game = remoteGame;
                    highlightedSide = game.possession;
                    if (remoteClockRunning && !gameClockRunning && game.clockSeconds > 0
                            && !"final".equals(game.status)) {
                        gameClockRunning = true;
                        clockHandler.removeCallbacks(gameClockTick);
                        clockHandler.postDelayed(gameClockTick, 1000L);
                    } else if (!remoteClockRunning && gameClockRunning) {
                        gameClockRunning = false;
                        clockHandler.removeCallbacks(gameClockTick);
                    }
                    store.saveGameLocally(game);
                    refreshWatchFaceOngoingPillIfEnabled();
                    boolean tdArrived = (game.awayScore - prevAway >= 6) || (game.homeScore - prevHome >= 6);
                    if (game.awayScore > prevAway || game.homeScore > prevHome) {
                        haptics.touchdownCelebration();
                        if (ambientAodActive) {
                            wakeFromWireframeAmbientAod();
                        }
                    }
                    renderCurrentFace();
                    if (tdArrived && !ambientAodActive) {
                        boolean homeTd = (game.homeScore - prevHome) >= 6;
                        ProStudioUi.showTouchdownSlashBanner(
                                rootFrame,
                                homeTd ? game.homeName : game.awayName,
                                homeTd ? game.parseHomeColor() : game.parseAwayColor(),
                                homeTd ? game.homeLogoUrl : game.awayLogoUrl,
                                true);
                    }
                } finally {
                    applyingRemoteSync = false;
                }
            }

            @Override
            public void onSyncStatusChanged(boolean online, String badgeText) {
                syncStatusBadge = badgeText;
                if (!ambientAodActive && (activePage == PAGE_SCOREBUG || activePage == PAGE_SYNC)) {
                    renderCurrentFace();
                }
            }
        });

        swipeDetector = new GestureDetector(this, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onFling(MotionEvent e1, MotionEvent e2, float velocityX, float velocityY) {
                if (e1 == null || e2 == null || ambientAodActive) return false;
                float dx = e2.getX() - e1.getX();
                float dy = e2.getY() - e1.getY();
                if (Math.abs(dx) > Math.abs(dy) * 1.35f && Math.abs(dx) > dp(42)
                        && Math.abs(velocityX) > 220f) {
                    if (dx < 0) {
                        switchToPage((activePage + 1) % TOTAL_PAGES);
                    } else {
                        switchToPage((activePage + TOTAL_PAGES - 1) % TOTAL_PAGES);
                    }
                    return true;
                }
                return false;
            }
        });

        buildWatchScaffold();
        handleWatchQuickActionIntent(getIntent());
        renderCurrentFace();
        scheduleAmbientAodTimer();
        refreshWatchFaceOngoingPillIfEnabled();

        if (store.isSyncEnabled()) {
            syncStatusBadge = "● SYNC " + store.formatPin();
            clockHandler.postDelayed(remotePollTick, 1200L);
        }
        clockHandler.postDelayed(watchLiveAlertTick, 4500L);
        if (isWatchRefCrewEnabled()) {
            clockHandler.postDelayed(watchRefCrewPollTick, 2500L);
        }
        if (isWatchHuddlePlaycallEnabled()) {
            clockHandler.postDelayed(watchHuddlePlaycallPollTick, 2200L);
        }

        // Silent background OTA check on Watch launch so new releases light up automatically
        store.checkLatestWatchReleaseAsync(
                getWatchVersionName(),
                new WatchSyncAndStorage.ReleaseCheckListener() {
                    @Override
                    public void onReleaseResult(String latestTag, boolean isNewer, String message) {
                        if (isNewer) {
                            latestReleaseNote = message;
                            if (!isFinishing() && activePage == PAGE_SYNC) {
                                renderCurrentFace();
                            }
                        }
                    }
                });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (pendingWatchOtaApk != null
                && pendingWatchOtaApk.isFile()
                && Build.VERSION.SDK_INT >= 26
                && getPackageManager().canRequestPackageInstalls()) {
            java.io.File toInstall = pendingWatchOtaApk;
            pendingWatchOtaApk = null;
            WatchSyncAndStorage.promptInstallWatchApk(this, toInstall);
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (ambientAodActive) {
            wakeFromWireframeAmbientAod();
        }
        handleWatchQuickActionIntent(intent);
        renderCurrentFace();
    }

    @Override
    public void onRequestPermissionsResult(
            int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_WATCH_NOTIF) {
            if (grantResults != null && grantResults.length > 0
                    && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                store.setWatchFaceOngoingEnabled(true);
                refreshWatchFaceOngoingPillIfEnabled();
                toast("Watch-Face Live Pill ON!");
                renderCurrentFace();
            } else {
                toast("Allow Notifications in Watch Settings");
            }
        }
    }

    private void handleWatchQuickActionIntent(Intent intent) {
        if (intent == null) return;
        String qa = intent.getStringExtra(WatchOngoingComplicationHelper.EXTRA_WATCH_QUICK_ACTION);
        if (qa == null || qa.isEmpty()) return;
        intent.removeExtra(WatchOngoingComplicationHelper.EXTRA_WATCH_QUICK_ACTION);
        activePage = PAGE_SCOREBUG;
        if (WatchOngoingComplicationHelper.ACTION_AWAY_TD.equals(qa)) {
            highlightedSide = "away";
            recordWatchScore("away", 6, "Touchdown", true);
        } else if (WatchOngoingComplicationHelper.ACTION_HOME_TD.equals(qa)) {
            highlightedSide = "home";
            recordWatchScore("home", 6, "Touchdown", true);
        } else if (WatchOngoingComplicationHelper.ACTION_NEXT_DOWN.equals(qa)) {
            advanceNextDown();
        }
    }

    private void toggleWatchFaceOngoingPill() {
        if (store.isWatchFaceOngoingEnabled()) {
            store.setWatchFaceOngoingEnabled(false);
            WatchOngoingComplicationHelper.cancel(this);
            haptics.buttonClick();
            toast("Watch-Face Live Pill OFF");
            renderCurrentFace();
            return;
        }
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                        != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[] {Manifest.permission.POST_NOTIFICATIONS}, REQ_WATCH_NOTIF);
            return;
        }
        store.setWatchFaceOngoingEnabled(true);
        refreshWatchFaceOngoingPillIfEnabled();
        haptics.buttonClick();
        toast("Watch-Face Live Pill ON!");
        renderCurrentFace();
    }

    private void refreshWatchFaceOngoingPillIfEnabled() {
        if (store != null && game != null && store.isWatchFaceOngoingEnabled()) {
            WatchOngoingComplicationHelper.publishOrUpdate(this, game, gameClockRunning);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (store != null && game != null) {
            store.saveGameLocally(game);
            refreshWatchFaceOngoingPillIfEnabled();
        }
    }

    @Override
    protected void onDestroy() {
        clockHandler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent ev) {
        if (ambientAodActive) {
            if (ev.getActionMasked() == MotionEvent.ACTION_DOWN) {
                haptics.crownTick();
                wakeFromWireframeAmbientAod();
            }
            return true;
        }
        scheduleAmbientAodTimer();
        if (swipeDetector != null && swipeDetector.onTouchEvent(ev)) {
            return true;
        }
        return super.dispatchTouchEvent(ev);
    }

    // Pixel Watch 4 Rotating Crown Handler
    @Override
    public boolean onGenericMotionEvent(MotionEvent event) {
        if (event.getAction() == MotionEvent.ACTION_SCROLL
                && event.isFromSource(InputDevice.SOURCE_ROTARY_ENCODER)) {
            if (ambientAodActive) {
                haptics.crownTick();
                wakeFromWireframeAmbientAod();
                return true;
            }
            scheduleAmbientAodTimer();
            float delta = -event.getAxisValue(MotionEvent.AXIS_SCROLL);
            if (activePage == PAGE_SCOREBUG) {
                crownAccumulator += delta;
                if (Math.abs(crownAccumulator) >= 0.65f) {
                    int step = crownAccumulator > 0 ? 1 : -1;
                    crownAccumulator = 0f;
                    switchToPage((activePage + step + TOTAL_PAGES) % TOTAL_PAGES);
                }
                return true;
            } else if (activePage == PAGE_CHAINS && store.getCrownFieldMode() != 2) {
                crownAccumulator += delta;
                if (Math.abs(crownAccumulator) >= 0.42f) {
                    int ydStep = crownAccumulator > 0 ? 1 : -1;
                    crownAccumulator = 0f;
                    haptics.crownTick();
                    if (store.getCrownFieldMode() == 0) {
                        spotWatchLineOfScrimmageByCrown(ydStep);
                    } else {
                        applyYardageDelta(ydStep);
                    }
                }
                return true;
            } else if (activeScrollView != null) {
                int scrollPx = Math.round(delta * dp(38));
                activeScrollView.smoothScrollBy(0, scrollPx);
                haptics.crownTick();
                return true;
            }
        }
        return super.onGenericMotionEvent(event);
    }

    private void scheduleAmbientAodTimer() {
        clockHandler.removeCallbacks(enterAmbientAodTick);
        if (store != null && store.isAutoAodEnabled() && !ambientAodActive) {
            clockHandler.postDelayed(enterAmbientAodTick, AOD_INACTIVITY_MS);
        }
    }

    private void enterWireframeAmbientAod() {
        if (ambientAodActive || isFinishing()) return;
        ambientAodActive = true;
        clockHandler.removeCallbacks(enterAmbientAodTick);
        clockHandler.removeCallbacks(aodOrbitShiftTick);
        renderCurrentFace();
        pageHost.setAlpha(0.35f);
        pageHost.animate().alpha(1f).setDuration(220L).start();
        clockHandler.postDelayed(aodOrbitShiftTick, 60000L);
    }

    private void wakeFromWireframeAmbientAod() {
        if (!ambientAodActive) return;
        ambientAodActive = false;
        clockHandler.removeCallbacks(aodOrbitShiftTick);
        ringView.setAmbientMode(false, 0f, 0f);
        pageHost.setTranslationX(0f);
        pageHost.setTranslationY(0f);
        renderCurrentFace();
        pageHost.setAlpha(0.35f);
        pageHost.setScaleX(0.95f);
        pageHost.setScaleY(0.95f);
        pageHost.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(190L).start();
        scheduleAmbientAodTimer();
    }

    private void applyAodBurnInOrbitOffset() {
        if (!ambientAodActive) return;
        double rad = Math.toRadians(aodOrbitStep * 30.0);
        float maxShift = dp(2.2f);
        float dx = (float) Math.cos(rad) * maxShift;
        float dy = (float) Math.sin(rad) * maxShift;
        ringView.setAmbientMode(true, dx, dy);
        pageHost.setTranslationX(dx);
        pageHost.setTranslationY(dy);
    }

    private void switchToPage(int next) {
        if (next == activePage) return;
        activePage = next;
        haptics.crownTick();
        renderCurrentFace();
    }

    private void applyKeepAwakeFlag() {
        if (store.isKeepAwakeEnabled()) {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        } else {
            getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        }
    }

    private int getHighlightedTeamColor() {
        return "home".equals(highlightedSide) ? game.parseHomeColor() : game.parseAwayColor();
    }

    private void refreshHighlightedTheme() {
        theme = new UiTheme(true, getHighlightedTeamColor());
    }

    private void buildWatchScaffold() {
        rootFrame = new FrameLayout(this);
        rootFrame.setBackgroundColor(Color.BLACK);
        rootFrame.setFocusable(true);
        rootFrame.setFocusableInTouchMode(true);

        ringView = new WatchRingOverlayView(this);
        rootFrame.addView(ringView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));

        pageHost = new FrameLayout(this);
        rootFrame.addView(pageHost, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));

        setContentView(rootFrame);
        rootFrame.requestFocus();
    }

    private int computeCircularSafePad() {
        DisplayMetrics dm = getResources().getDisplayMetrics();
        int minPx = Math.min(dm.widthPixels, dm.heightPixels);
        return Math.max(dp(17), Math.round(minPx * 0.12f));
    }

    private void renderCurrentFace() {
        refreshHighlightedTheme();
        tvLiveGameClock = null;
        tvLivePlayClock = null;
        tvLiveSubTimer = null;
        tvAodScoreLine = null;
        tvAodClock = null;
        tvAodSituation = null;
        activeScrollView = null;
        pageHost.removeAllViews();

        if (ambientAodActive) {
            pageHost.addView(buildWireframeAmbientFace());
            applyAodBurnInOrbitOffset();
        } else {
            ringView.setAmbientMode(false, 0f, 0f);
            pageHost.setTranslationX(0f);
            pageHost.setTranslationY(0f);
            if (activePage == PAGE_SCORE) {
                pageHost.addView(buildScoringFace());
            } else if (activePage == PAGE_CHAINS) {
                pageHost.addView(buildChainsAndCrownFace());
            } else if (activePage == PAGE_SUBS_MPR) {
                pageHost.addView(buildSubsAndMprFace());
            } else if (activePage == PAGE_SYNC) {
                pageHost.addView(buildSyncAndRulesFace());
            } else if (activePage == PAGE_LIVE_SCORES) {
                pageHost.addView(buildLiveNflNcaaTickerFace());
            } else {
                pageHost.addView(buildMainScorebugFace());
            }
        }

        updateLiveClocksAndRingOnly();
        rootFrame.requestFocus();
    }

    /**
     * Burn-In-Safe Wireframe Ambient Always-On Display (AOD) Scorebug (<2% lit OLED pixels).
     */
    private View buildWireframeAmbientFace() {
        int safePad = computeCircularSafePad();
        LinearLayout face = new LinearLayout(this);
        face.setOrientation(LinearLayout.VERTICAL);
        face.setGravity(Gravity.CENTER);
        face.setPadding(safePad + dp(6), safePad + dp(6), safePad + dp(6), safePad + dp(6));

        TextView aodTag = makeWatchText("AOD • TAP OR CROWN", 8.5f, 0x728E9CA8, false);
        ProStudioUi.applyMicroLabel(aodTag);
        aodTag.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        aodTag.setGravity(Gravity.CENTER);
        face.addView(aodTag);
        face.addView(spaceV(4));

        tvAodScoreLine = makeWatchText(
                abbreviateTeam(game.awayName) + " " + game.awayScore
                        + "  –  " + game.homeScore + " " + abbreviateTeam(game.homeName),
                17f,
                0xCCB8C4CE,
                false);
        tvAodScoreLine.setTypeface(Typeface.create("sans-serif-condensed", Typeface.NORMAL));
        tvAodScoreLine.setFontFeatureSettings("tnum");
        tvAodScoreLine.setGravity(Gravity.CENTER);
        face.addView(tvAodScoreLine);

        face.addView(spaceV(2));

        tvAodClock = makeWatchText(
                GameState.formatClock(game.clockSeconds),
                29f,
                0xD6C8D4DE,
                false);
        tvAodClock.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        tvAodClock.setFontFeatureSettings("tnum");
        tvAodClock.setLetterSpacing(0.04f);
        tvAodClock.setGravity(Gravity.CENTER);
        face.addView(tvAodClock);

        face.addView(spaceV(3));

        tvAodSituation = makeWatchText(
                game.getPeriodShortLabel(game.period) + "  •  " + shortDownAndSpot(),
                10.5f,
                0x8C9BA8B4,
                false);
        tvAodSituation.setTypeface(Typeface.create("sans-serif-condensed", Typeface.NORMAL));
        tvAodSituation.setFontFeatureSettings("tnum");
        tvAodSituation.setGravity(Gravity.CENTER);
        face.addView(tvAodSituation);

        return face;
    }

    // =========================================================================
    // FACE 1: CIRCULAR CHRONOGRAPH SCOREBUG & DUAL REF TIMERS
    // =========================================================================
    private View buildMainScorebugFace() {
        int safePad = computeCircularSafePad();
        LinearLayout face = new LinearLayout(this);
        face.setOrientation(LinearLayout.VERTICAL);
        face.setGravity(Gravity.CENTER);
        face.setPadding(safePad, safePad + dp(3), safePad, safePad);

        // Top FOX/ESPN Broadcast Gold Situation Pill (or Live Sync badge)
        String sitText = (game.getPeriodShortLabel(game.period) + " • " + shortDownAndSpot())
                .toUpperCase(Locale.US);
        String topBadge = store.isSyncEnabled()
                ? (syncStatusBadge.isEmpty() ? ("● SYNC " + store.formatPin()) : syncStatusBadge)
                : sitText;
        TextView topPill = makeWatchText(
                topBadge,
                10.5f,
                store.isSyncEnabled() ? 0xFF4ADE80 : 0xFF090C11,
                true);
        ProStudioUi.applyTabularDisplay(topPill, 0.04f);
        topPill.setSingleLine(true);
        topPill.setEllipsize(TextUtils.TruncateAt.END);
        topPill.setGravity(Gravity.CENTER);
        topPill.setPadding(dp(9), dp(2), dp(9), dp(2));
        topPill.setBackground(UiTheme.roundedShape(
                this,
                store.isSyncEnabled() ? 0x2614532D : GOLD_BG,
                6f,
                store.isSyncEnabled() ? 0x554ADE80 : 0,
                store.isSyncEnabled() ? 1f : 0f));
        topPill.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                switchToPage(store.isSyncEnabled() ? PAGE_SYNC : PAGE_CHAINS);
            }
        });
        face.addView(topPill);

        if (store.isSyncEnabled()) {
            face.addView(spaceV(2));
            TextView subSit = makeWatchText(sitText, 9.8f, GOLD_BG, true);
            ProStudioUi.applyTabularDisplay(subSit, 0.03f);
            subSit.setGravity(Gravity.CENTER);
            subSit.setSingleLine(true);
            face.addView(subSit);
        }

        face.addView(spaceV(4));

        // Center 3-column circular broadcast row: [Away Wing] [Dual Clocks] [Home Wing]
        LinearLayout midRow = new LinearLayout(this);
        midRow.setOrientation(LinearLayout.HORIZONTAL);
        midRow.setGravity(Gravity.CENTER_VERTICAL);

        midRow.addView(buildWatchTeamOrb("away", game.awayName, game.awayScore, game.parseAwayColor(), game.awayLogoUrl),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.94f));
        midRow.addView(spaceH(4));
        midRow.addView(buildCenterDualClockColumn(),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.12f));
        midRow.addView(spaceH(4));
        midRow.addView(buildWatchTeamOrb("home", game.homeName, game.homeScore, game.parseHomeColor(), game.homeLogoUrl),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.94f));

        face.addView(midRow, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        face.addView(spaceV(4));

        // Bottom Chin-Safe Broadcast Action Dock
        if (game.pendingPatSide != null) {
            face.addView(buildInlinePatDock());
        } else {
            LinearLayout dock = new LinearLayout(this);
            dock.setOrientation(LinearLayout.HORIZONTAL);
            dock.setGravity(Gravity.CENTER);

            TextView scoreBtn = makeWatchPill(
                    "+ SCORE",
                    theme.primary,
                    theme.onPrimary,
                    11.5f,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            switchToPage(PAGE_SCORE);
                        }
                    });
            dock.addView(scoreBtn, new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            dock.addView(spaceH(5));

            TextView downBtn = makeWatchPill(
                    ordinalDown(game.down) + " ›",
                    0xEE141B26,
                    0xFFF8FAFC,
                    11.5f,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            advanceNextDown();
                        }
                    });
            downBtn.setOnLongClickListener(new View.OnLongClickListener() {
                @Override
                public boolean onLongClick(View v) {
                    awardFirstDown();
                    return true;
                }
            });
            dock.addView(downBtn, new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            face.addView(dock, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }

        return face;
    }

    private View buildWatchTeamOrb(
            final String side, String rawName, int score, int rawColor, String logoUrl) {
        boolean isHighlighted = side.equals(highlightedSide);
        boolean hasBall = side.equals(game.possession);

        LinearLayout orb = new LinearLayout(this);
        orb.setOrientation(LinearLayout.VERTICAL);
        orb.setGravity(Gravity.CENTER);
        orb.setPadding(dp(4), dp(5), dp(4), dp(5));
        orb.setBackground(UiTheme.roundedShape(
                this,
                UiTheme.withAlpha(rawColor, isHighlighted ? 128 : 64),
                12f,
                isHighlighted ? GOLD_BG : 0x26FFFFFF,
                isHighlighted ? 1.8f : 1f));

        ProStudioUi.TeamCrestView crest = new ProStudioUi.TeamCrestView(this);
        crest.bindTeam(rawName, rawColor, logoUrl, isHighlighted);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(dp(20), dp(20));
        clp.bottomMargin = dp(2);
        orb.addView(crest, clp);

        String shortCode = abbreviateTeam(rawName);
        TextView lbl = makeWatchText(
                hasBall ? ("● " + shortCode) : shortCode,
                9.5f,
                hasBall ? GOLD_BG : 0xFFF8FAFC,
                true);
        ProStudioUi.applyMicroLabel(lbl);
        lbl.setSingleLine(true);
        orb.addView(lbl);

        TextView num = makeWatchText(String.valueOf(score), 25f, Color.WHITE, true);
        ProStudioUi.applyTabularDisplay(num, -0.02f);
        orb.addView(num);

        // Tap highlights team & re-colors entire Pixel Watch 4; Long-press scores instant +6 TD!
        orb.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                highlightedSide = side;
                haptics.buttonClick();
                renderCurrentFace();
            }
        });
        orb.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                highlightedSide = side;
                recordWatchScore(side, 6, "Touchdown", true);
                return true;
            }
        });
        UiTheme.attachSpringPress(orb);
        return orb;
    }

    private View buildCenterDualClockColumn() {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER);

        tvLiveGameClock = makeWatchText(
                GameState.formatClock(game.clockSeconds),
                22f,
                gameClockRunning ? 0xFF5CE085 : GOLD_BG,
                true);
        ProStudioUi.applyTabularDisplay(tvLiveGameClock, 0.02f);
        tvLiveGameClock.setGravity(Gravity.CENTER);
        tvLiveGameClock.setPadding(dp(6), dp(5), dp(6), dp(5));
        tvLiveGameClock.setBackground(UiTheme.roundedShape(
                this,
                0xCC121A22,
                14f,
                gameClockRunning ? 0x995CE085 : 0x44FFFFFF,
                1.2f));
        tvLiveGameClock.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                toggleWatchGameClock();
            }
        });
        UiTheme.attachSpringPress(tvLiveGameClock);
        col.addView(tvLiveGameClock, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        col.addView(spaceV(4));

        tvLivePlayClock = makeWatchText(
                formatWatchPlayClockButton(),
                11f,
                playClockRunning ? 0xFF5CE085 : 0xFFFFB77C,
                true);
        ProStudioUi.applyTabularDisplay(tvLivePlayClock, 0.02f);
        tvLivePlayClock.setGravity(Gravity.CENTER);
        tvLivePlayClock.setPadding(dp(5), dp(4), dp(5), dp(4));
        tvLivePlayClock.setBackground(UiTheme.roundedShape(
                this, 0xCC182028, 999f, 0x36FCC934, 1f));
        tvLivePlayClock.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                toggleOrResetWatchPlayClock();
            }
        });
        tvLivePlayClock.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                resetPlayClockForLevel(FootballRulesEngine.getLevelById(game.levelId));
                haptics.crownTick();
                updateLiveClocksAndRingOnly();
                return true;
            }
        });
        UiTheme.attachSpringPress(tvLivePlayClock);
        col.addView(tvLivePlayClock, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        return col;
    }

    private View buildInlinePatDock() {
        final String patSide = game.pendingPatSide;
        FootballRulesEngine.LevelSpec lvl = FootballRulesEngine.getLevelById(game.levelId);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);

        int shown = 0;
        for (final FootballRulesEngine.PatChoice ch : lvl.patChoices) {
            if (ch.disallowFrom2OT && game.getOtNumber() >= 2) continue;
            if (ch.points == 0 && shown >= 2) continue;
            String shortLbl = ch.points == 0 ? "✕ No" : ("+" + ch.points + " PAT");
            TextView btn = makeWatchPill(
                    shortLbl,
                    ch.points > 0 ? GOLD_BG : 0xCC222C36,
                    ch.points > 0 ? GOLD_FG : Color.WHITE,
                    11f,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            applyWatchPatChoice(patSide, ch);
                        }
                    });
            if (shown > 0) row.addView(spaceH(4));
            row.addView(btn, new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            shown++;
            if (shown >= 3) break;
        }
        return row;
    }

    // =========================================================================
    // FACE 2: HIGHLIGHTED-TEAM WRIST SCORING, TIMEOUT & UNDO
    // =========================================================================
    private View buildScoringFace() {
        FootballRulesEngine.LevelSpec lvl = FootballRulesEngine.getLevelById(game.levelId);
        LinearLayout col = makeCircularScrollColumn();

        // Back to Scorebug + Segmented Away | Home Team Highlight Switch
        col.addView(buildFaceNavHeader(
                ProStudioUi.ICON_FOOTBALL,
                "Score • " + ("home".equals(highlightedSide) ? game.homeName : game.awayName)));
        col.addView(spaceV(5));

        LinearLayout seg = new LinearLayout(this);
        seg.setOrientation(LinearLayout.HORIZONTAL);
        seg.setPadding(dp(3), dp(3), dp(3), dp(3));
        seg.setBackground(UiTheme.roundedShape(this, 0xCC161F28, 999f, theme.glassRimStroke, 1f));
        seg.addView(makeTeamSegmentPill("away", abbreviateTeam(game.awayName) + " " + game.awayScore),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        seg.addView(spaceH(4));
        seg.addView(makeTeamSegmentPill("home", abbreviateTeam(game.homeName) + " " + game.homeScore),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        col.addView(seg);
        col.addView(spaceV(6));

        if (game.pendingPatSide != null) {
            col.addView(buildInlinePatDock());
            col.addView(spaceV(6));
        }

        // 2-column glove-friendly scoring grid
        List<FootballRulesEngine.ScorePlay> plays = lvl.scoringPlays;
        for (int i = 0; i < plays.size(); i += 2) {
            LinearLayout r = new LinearLayout(this);
            r.setOrientation(LinearLayout.HORIZONTAL);
            r.addView(makeWatchScoreTile(plays.get(i)),
                    new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            if (i + 1 < plays.size()) {
                r.addView(spaceH(5));
                r.addView(makeWatchScoreTile(plays.get(i + 1)),
                        new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            }
            col.addView(r);
            col.addView(spaceV(5));
        }

        // Timeout & Undo Row
        LinearLayout utilRow = new LinearLayout(this);
        utilRow.setOrientation(LinearLayout.HORIZONTAL);
        int curTo = "home".equals(highlightedSide) ? game.homeTimeouts : game.awayTimeouts;
        final int maxTo = lvl.timeoutsPerHalf;
        TextView toBtn = makeWatchPill(
                "TO (" + curTo + ")",
                0xCC1D2732,
                GOLD_BG,
                11f,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        pushWatchUndo();
                        gameClockRunning = false;
                        playClockRunning = false;
                        if ("home".equals(highlightedSide)) {
                            game.homeTimeouts = game.homeTimeouts > 0 ? game.homeTimeouts - 1 : maxTo;
                        } else {
                            game.awayTimeouts = game.awayTimeouts > 0 ? game.awayTimeouts - 1 : maxTo;
                        }
                        haptics.refereeWhistle();
                        persistAndSync();
                        renderCurrentFace();
                    }
                });
        ProStudioUi.attachStartIcon(this, toBtn, ProStudioUi.ICON_CLOCK, GOLD_BG, 12.5f, 4f);
        utilRow.addView(toBtn, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        utilRow.addView(spaceH(5));

        TextView undoBtn = makeWatchPill(
                "Undo",
                0xCC24181C,
                0xFFFFD9DC,
                11f,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        undoWatchPlay();
                    }
                });
        ProStudioUi.attachStartIcon(this, undoBtn, ProStudioUi.ICON_UNDO, 0xFFFFD9DC, 12.5f, 4f);
        undoBtn.setEnabled(!undoStack.isEmpty());
        undoBtn.setAlpha(undoStack.isEmpty() ? 0.4f : 1f);
        utilRow.addView(undoBtn, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        col.addView(utilRow);

        return wrapInCircularScroll(col);
    }

    private View makeTeamSegmentPill(final String side, String label) {
        boolean active = side.equals(highlightedSide);
        return makeWatchPill(
                label,
                active ? theme.primary : Color.TRANSPARENT,
                active ? theme.onPrimary : 0xFFAAB6C2,
                11f,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        highlightedSide = side;
                        haptics.buttonClick();
                        renderCurrentFace();
                    }
                });
    }

    private View makeWatchScoreTile(final FootballRulesEngine.ScorePlay play) {
        LinearLayout tile = new LinearLayout(this);
        tile.setOrientation(LinearLayout.VERTICAL);
        tile.setGravity(Gravity.CENTER);
        tile.setPadding(dp(6), dp(8), dp(6), dp(8));
        int bg = play.isTD ? theme.primary : theme.glassTileBg;
        int fg = play.isTD ? theme.onPrimary : Color.WHITE;
        tile.setBackground(UiTheme.roundedShape(this, bg, 16f, theme.glassRimStroke, 1f));
        TextView ptsTv = makeWatchText("+" + play.points, 18f, fg, true);
        ProStudioUi.applyTabularDisplay(ptsTv, 0f);
        tile.addView(ptsTv);
        TextView nm = makeWatchText(play.label, 10.5f, fg, true);
        nm.setSingleLine(true);
        nm.setEllipsize(TextUtils.TruncateAt.END);
        tile.addView(nm);
        tile.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                activePage = PAGE_SCOREBUG;
                recordWatchScore(highlightedSide, play.points, play.label, play.isTD);
            }
        });
        UiTheme.attachSpringPress(tile);
        return tile;
    }

    // =========================================================================
    // FACE 3: CHAINS, ROTATING CROWN YARDAGE DIAL & QUARTERS
    // =========================================================================
    private View buildChainsAndCrownFace() {
        LinearLayout col = makeCircularScrollColumn();
        col.addView(buildFaceNavHeader(ProStudioUi.ICON_TOOLS, "Chains & Crown Dial"));
        col.addView(spaceV(4));

        TextView sit = makeWatchText(game.formatDownAndDistance(), 12.5f, GOLD_BG, true);
        ProStudioUi.applyTabularDisplay(sit, 0.02f);
        sit.setGravity(Gravity.CENTER);
        col.addView(sit);

        TextView losPill =
                makeWatchText(
                        "LOS: "
                                + formatWatchFootballSpot(
                                        game.fieldLength, game.ballOn, game.possession),
                        10.2f,
                        0xFF7DD3FC,
                        true);
        ProStudioUi.applyTabularDisplay(losPill, 0.02f);
        losPill.setGravity(Gravity.CENTER);
        col.addView(losPill);

        if (game.isInFlagNoRunZone()) {
            TextView nrz = makeWatchText("FLAG NO-RUN ZONE", 10f, 0xFFFFE29A, true);
            ProStudioUi.applyMicroLabel(nrz);
            nrz.setGravity(Gravity.CENTER);
            col.addView(nrz);
        }

        int crownMode = store.getCrownFieldMode();
        boolean crownYd = crownMode != 2;
        String crownLbl =
                crownMode == 0
                        ? "Crown: Spot LOS (±1y)"
                        : (crownMode == 1 ? "Crown: Play Gain (±1y)" : "Crown: Scroll Page");
        col.addView(spaceV(4));
        TextView crownBtn = makeWatchPill(
                crownLbl,
                crownYd ? theme.primaryContainer : 0xCC1A222A,
                crownYd ? theme.onPrimaryContainer : 0xFFAAB6C2,
                10.2f,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        int nextMode = store.cycleCrownFieldMode();
                        haptics.crownTick();
                        toast(
                                nextMode == 0
                                        ? "Crown scrubs LOS yard-by-yard"
                                        : (nextMode == 1
                                                ? "Crown dials play gain ±1y"
                                                : "Crown scrolls page"));
                        renderCurrentFace();
                    }
                });
        ProStudioUi.attachStartIcon(
                this,
                crownBtn,
                ProStudioUi.ICON_AOD,
                crownYd ? theme.onPrimaryContainer : 0xFFAAB6C2,
                12f,
                4f);
        col.addView(crownBtn);
        col.addView(spaceV(6));

        // Quick Yardage Row: -5 | +5 | +10
        LinearLayout ydRow = new LinearLayout(this);
        ydRow.setOrientation(LinearLayout.HORIZONTAL);
        int[] yds = {-5, 5, 10};
        for (int i = 0; i < yds.length; i++) {
            final int d = yds[i];
            if (i > 0) ydRow.addView(spaceH(4));
            ydRow.addView(makeWatchPill(
                    (d > 0 ? "+" : "") + d + "y",
                    d >= 10 ? theme.secondaryContainer : 0xCC1D2630,
                    d >= 10 ? theme.onSecondaryContainer : Color.WHITE,
                    11f,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            haptics.buttonClick();
                            applyYardageDelta(d);
                        }
                    }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        }
        col.addView(ydRow);
        col.addView(spaceV(5));

        // 1st Down & Flip Ball
        LinearLayout chainRow = new LinearLayout(this);
        chainRow.setOrientation(LinearLayout.HORIZONTAL);
        chainRow.addView(makeWatchPill("1st Down!", theme.primary, theme.onPrimary, 11f,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        awardFirstDown();
                    }
                }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        chainRow.addView(spaceH(5));
        chainRow.addView(makeWatchPill("Flip Ball ⇄", 0xCC1D2630, Color.WHITE, 11f,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        flipPossession();
                    }
                }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        col.addView(chainRow);
        col.addView(spaceV(5));

        // Next Quarter / Final Row
        LinearLayout qtrRow = new LinearLayout(this);
        qtrRow.setOrientation(LinearLayout.HORIZONTAL);
        qtrRow.addView(makeWatchPill("Next " + game.getPeriodShortLabel(game.period + 1) + " ›",
                0xCC1D2630, GOLD_BG, 11f,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        advanceQuarterOrHalfAutomatically();
                    }
                }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        qtrRow.addView(spaceH(5));
        qtrRow.addView(makeWatchPill(
                "final".equals(game.status) ? "Resume" : "Final",
                "final".equals(game.status) ? theme.primary : 0xCC3B1820,
                Color.WHITE,
                11f,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        pushWatchUndo();
                        gameClockRunning = false;
                        playClockRunning = false;
                        game.status = "final".equals(game.status) ? "live" : "final";
                        if ("final".equals(game.status)) haptics.expiredHorn();
                        persistAndSync();
                        renderCurrentFace();
                    }
                }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        col.addView(qtrRow);
        col.addView(spaceV(6));

        // 4-Category Wrist Studio Filter Row (Ref • Safety • Coach • Watch)
        TextView catHeader = makeWatchText("WRIST TOOLS BY ROLE", 9.5f, 0xFF9FB0C2, true);
        catHeader.setGravity(Gravity.CENTER);
        col.addView(catHeader);
        col.addView(spaceV(4));

        final String[][] catDefs = new String[][] {
            {"ref", "Ref"},
            {"safety", "Safety"},
            {"coach", "Coach"},
            {"watch", "Watch"}
        };
        LinearLayout catRow = new LinearLayout(this);
        catRow.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < catDefs.length; i++) {
            final String catId = catDefs[i][0];
            final String catLabel = catDefs[i][1];
            boolean active = catId.equals(watchToolsCategory);
            if (i > 0) {
                catRow.addView(spaceH(3));
            }
            TextView tabPill = makeWatchPill(
                    catLabel,
                    active ? GOLD_BG : 0xCC16202B,
                    active ? GOLD_FG : 0xFFD4DEE8,
                    10f,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            haptics.buttonClick();
                            watchToolsCategory = catId;
                            renderCurrentFace();
                        }
                    });
            catRow.addView(tabPill, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        }
        col.addView(catRow);
        col.addView(spaceV(6));

        if ("ref".equals(watchToolsCategory)) {
            col.addView(makeWatchPill(
                    "Giant 1•2•3•4 Down-Box Mode",
                    0xCC122D22,
                    0xFF50E39A,
                    10.5f,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            haptics.buttonClick();
                            showWatchGiantDownBoxDialog();
                        }
                    }));
            col.addView(spaceV(5));

            col.addView(makeWatchPill(
                    "Crown Penalty Spot & Half-Dist",
                    0xCC262010,
                    GOLD_BG,
                    10.5f,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            haptics.buttonClick();
                            showWatchCrownPenaltySpotCalcDialog();
                        }
                    }));
            col.addView(spaceV(5));

            col.addView(makeWatchPill(
                    "Flag / Penalty Yardage Lookup",
                    GOLD_BG,
                    GOLD_FG,
                    10.5f,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            haptics.buttonClick();
                            showWatchPenaltyCheatSheetDialog();
                        }
                    }));
            col.addView(spaceV(5));

            col.addView(makeWatchPill(
                    "60s / 30s Timeout Huddle Clock",
                    0xCC162536,
                    0xFF38BDF8,
                    10.5f,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            haptics.buttonClick();
                            showWatchTimeoutHuddleDialog();
                        }
                    }));
            col.addView(spaceV(5));

            col.addView(makeWatchPill(
                    "Mercy Clock & -10s Runoff",
                    0xCC241F10,
                    GOLD_BG,
                    10.5f,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            haptics.buttonClick();
                            showWatchMercyAndRunoffDialog();
                        }
                    }));
            col.addView(spaceV(5));

            col.addView(makeWatchPill(
                    "Chain-Gang Clip & Stake Helper",
                    0xCC132B21,
                    0xFF50E39A,
                    10.5f,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            haptics.buttonClick();
                            showWatchChainGangClipDialog();
                        }
                    }));
            col.addView(spaceV(5));

            col.addView(makeWatchPill(
                    "Protest & Bylaw Citation Card",
                    0xCC282010,
                    GOLD_BG,
                    10.5f,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            haptics.buttonClick();
                            showWatchProtestCitationDialog();
                        }
                    }));
            col.addView(spaceV(5));

            col.addView(makeWatchPill(
                    "Dual-Foul, UNS & OT Wizard",
                    0xCC162738,
                    0xFF38BDF8,
                    10.5f,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            haptics.buttonClick();
                            showWatchProOfficiatingWizardDialog();
                        }
                    }));
            col.addView(spaceV(5));

            col.addView(makeWatchPill(
                    "7v7 4.0s Sack & Flag 7s",
                    0xCC152B22,
                    0xFF50E39A,
                    10.5f,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            haptics.buttonClick();
                            showWatch7v7AndFlagClockDialog();
                        }
                    }));
            col.addView(spaceV(5));

            col.addView(makeWatchPill(
                    "Drive-Start & Qtr Transition",
                    0xCC241E10,
                    GOLD_BG,
                    10.5f,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            haptics.buttonClick();
                            showWatchDriveSpotAndTransitionDialog();
                        }
                    }));
        } else if ("safety".equals(watchToolsCategory)) {
            col.addView(makeWatchPill(
                    "AED & 911 Gate Emergency",
                    0xCC3B141C,
                    0xFFFF5C6C,
                    10.5f,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            haptics.buttonClick();
                            showWatchEmergencyAedCardDialog();
                        }
                    }));
            col.addView(spaceV(5));

            col.addView(makeWatchPill(
                    "⚡ 30-Min Lightning Delay",
                    0xCC3B161E,
                    0xFFFF5C6C,
                    10.5f,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            haptics.buttonClick();
                            showWatchLightningDelayDialog();
                        }
                    }));
        } else if ("coach".equals(watchToolsCategory)) {
            col.addView(makeWatchPill(
                    "Silent Huddle Play-Caller",
                    GOLD_BG,
                    GOLD_FG,
                    10.5f,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            haptics.buttonClick();
                            showWatchSilentPlayCallerDialog();
                        }
                    }));
            col.addView(spaceV(5));

            col.addView(makeWatchPill(
                    "OC Opening-12 & 2-Pt Chart",
                    0xCC262010,
                    GOLD_BG,
                    10.5f,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            haptics.buttonClick();
                            showWatchOcCallAndTwoPtDialog();
                        }
                    }));
            col.addView(spaceV(5));

            col.addView(makeWatchPill(
                    "DC Formation & 3rd-Down Stop",
                    0xCC142B22,
                    0xFF50E39A,
                    10.5f,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            haptics.buttonClick();
                            showWatchDcWarRoomDialog();
                        }
                    }));
            col.addView(spaceV(5));

            col.addView(makeWatchPill(
                    "ST Snap-Hold-Kick & Walk-Off",
                    0xCC1F1A0D,
                    GOLD_BG,
                    10.5f,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            haptics.buttonClick();
                            showWatchSpecialTeamsStopwatchDialog();
                        }
                    }));
            col.addView(spaceV(5));

            col.addView(makeWatchPill(
                    "Wrist Sub Rotation Auto-Buzzer",
                    0xCC152B23,
                    0xFF50E39A,
                    10.5f,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            haptics.buttonClick();
                            showWatchSubRotationAutoBuzzerDialog();
                        }
                    }));
            col.addView(spaceV(5));

            col.addView(makeWatchPill(
                    "MPR, Striper & Tweener Guard",
                    0xCC241E10,
                    GOLD_BG,
                    10.5f,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            haptics.buttonClick();
                            showWatchYouthComplianceGuardDialog();
                        }
                    }));
            col.addView(spaceV(5));

            col.addView(makeWatchPill(
                    "Glove-Tap Rush / Pass Counter",
                    0xCC152736,
                    0xFF38BDF8,
                    10.5f,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            haptics.buttonClick();
                            showWatchGloveRushPassDialog();
                        }
                    }));
            col.addView(spaceV(5));

            col.addView(makeWatchPill(
                    "4th-Down Coach Call (Go / FG / Punt)",
                    0xCC132B21,
                    0xFF50E39A,
                    10.5f,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            haptics.buttonClick();
                            showWatchFourthDownCoachDialog();
                        }
                    }));
            col.addView(spaceV(5));

            col.addView(makeWatchPill(
                    "Kneel-Down & 2-Min Clock Math",
                    0xCC182536,
                    0xFF38BDF8,
                    10.5f,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            haptics.buttonClick();
                            showWatchKneelAndTwoMinDialog();
                        }
                    }));
            col.addView(spaceV(5));

            col.addView(makeWatchPill(
                    "QB Pocket Stopwatch (0.01s)",
                    0xCC142536,
                    0xFF38BDF8,
                    10.5f,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            haptics.buttonClick();
                            showWatchQbPocketStopwatchDialog();
                        }
                    }));
            col.addView(spaceV(5));

            col.addView(makeWatchPill(
                    "Practice Roll-Call & RTP Holds",
                    0xCC162B24,
                    0xFF50E39A,
                    10.5f,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            haptics.buttonClick();
                            showWatchTeamOpsAndMedicalDialog();
                        }
                    }));
            col.addView(spaceV(5));

            col.addView(makeWatchPill(
                    "Position Unit Logger (OL/DL/K)",
                    0xCC152736,
                    0xFF38BDF8,
                    10.5f,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            haptics.buttonClick();
                            showWatchPositionUnitQuickLogDialog();
                        }
                    }));
            col.addView(spaceV(5));

            col.addView(makeWatchPill(
                    "Captain & Striper Lookup",
                    0xCC241E0E,
                    GOLD_BG,
                    10.5f,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            haptics.buttonClick();
                            showWatchCaptainAndStriperDialog();
                        }
                    }));
            col.addView(spaceV(5));

            col.addView(makeWatchPill(
                    "QB Dropback Metronome (1.25/1.80s)",
                    0xCC142938,
                    0xFF38BDF8,
                    10.5f,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            haptics.buttonClick();
                            showWatchQbDropbackMetronomeDialog();
                        }
                    }));
            col.addView(spaceV(5));

            col.addView(makeWatchPill(
                    "0–9 WR Route Tree & Concepts",
                    0xCC132B21,
                    0xFF50E39A,
                    10.5f,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            haptics.buttonClick();
                            showWatchWrRouteConceptCardDialog();
                        }
                    }));
            col.addView(spaceV(5));

            col.addView(makeWatchPill(
                    "Silent-Count Flash & Snap Pulse",
                    0xCC261D10,
                    GOLD_BG,
                    10.5f,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            haptics.buttonClick();
                            showWatchSilentCountPulseDialog();
                        }
                    }));
            col.addView(spaceV(5));

            col.addView(makeWatchPill(
                    "Youth RB Touches & Pitch-Count",
                    0xCC152836,
                    0xFF38BDF8,
                    10.5f,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            haptics.buttonClick();
                            showWatchRbWorkloadMonitorDialog();
                        }
                    }));
        } else {
            col.addView(makeWatchPill(
                    "V10 Mesh & Dead-Zone Queue (" + store.getV10DeadZoneQueueCount() + ")",
                    0xCC132B24,
                    0xFF50E39A,
                    10.5f,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            haptics.buttonClick();
                            showWatchV10MeshAndQueueDialog();
                        }
                    }));
            col.addView(spaceV(5));

            col.addView(makeWatchPill(
                    "Gameday Quick-Tile Card",
                    0xCC1B281E,
                    0xFF50E39A,
                    10.5f,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            haptics.buttonClick();
                            showWatchGamedayQuickTileDialog();
                        }
                    }));
            col.addView(spaceV(5));

            col.addView(makeWatchPill(
                    "★ GoPro Film Highlight Tap",
                    GOLD_BG,
                    GOLD_FG,
                    10.5f,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            haptics.buttonClick();
                            showWatchHighlightBookmarkDialog();
                        }
                    }));
            col.addView(spaceV(5));

            col.addView(makeWatchPill(
                    "★ Team Score & Red-Zone Buzz",
                    0xCC262010,
                    GOLD_BG,
                    10.5f,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            haptics.buttonClick();
                            showWatchFavoriteTeamHapticsDialog();
                        }
                    }));
            col.addView(spaceV(5));

            col.addView(makeWatchPill(
                    "⚡ 4-Qtr Marathon Battery Saver",
                    0xCC11281E,
                    0xFF50E39A,
                    10.5f,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            haptics.buttonClick();
                            showWatchMarathonBatterySaverDialog();
                        }
                    }));
            col.addView(spaceV(5));

            boolean dvrWatchOn = isWatchDvrShieldEnabled();
            col.addView(makeWatchPill(
                    dvrWatchOn ? "DVR Spoiler Shield: ON (••-••)" : "Zero-Spoiler DVR Mode: OFF",
                    dvrWatchOn ? GOLD_BG : 0xCC162536,
                    dvrWatchOn ? GOLD_FG : 0xFF38BDF8,
                    10.5f,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            haptics.buttonClick();
                            boolean nowOn = toggleWatchDvrShield();
                            toast(nowOn ? "DVR Spoiler Shield ON" : "DVR Spoiler Shield OFF");
                            renderCurrentFace();
                        }
                    }));
        }

        return wrapInCircularScroll(col);
    }

    // =========================================================================
    // FACE 4: TWO-WAY PIXEL PHONE SYNC, WIREFRAME AOD, 19 RULEBOOKS & SETTINGS
    // =========================================================================
    private View buildSyncAndRulesFace() {
        FootballRulesEngine.LevelSpec lvl = FootballRulesEngine.getLevelById(game.levelId);
        LinearLayout col = makeCircularScrollColumn();
        col.addView(buildFaceNavHeader(ProStudioUi.ICON_WATCH, "Sync, AOD & Rules"));
        col.addView(spaceV(5));

        boolean syncOn = store.isSyncEnabled();
        TextView pinTitle = makeWatchText("Phone Sync PIN: " + store.formatPin(), 12.5f, GOLD_BG, true);
        ProStudioUi.applyTabularDisplay(pinTitle, 0.03f);
        pinTitle.setGravity(Gravity.CENTER);
        col.addView(pinTitle);
        col.addView(spaceV(4));

        TextView syncBtn = makeWatchPill(
                syncOn ? "Two-Way Phone Sync: ON" : "Enable Two-Way Phone Sync",
                syncOn ? 0xFF1F6E43 : theme.primary,
                syncOn ? Color.WHITE : theme.onPrimary,
                11f,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        boolean next = !store.isSyncEnabled();
                        store.setSyncEnabled(next);
                        haptics.buttonClick();
                        clockHandler.removeCallbacks(remotePollTick);
                        if (next) {
                            syncStatusBadge = "● SYNC " + store.formatPin();
                            store.pushStateFromWatchAsync(game, gameClockRunning);
                            clockHandler.postDelayed(remotePollTick, 1200L);
                            toast("Sync ON • PIN " + store.formatPin());
                        } else {
                            syncStatusBadge = "";
                        }
                        renderCurrentFace();
                    }
                });
        ProStudioUi.attachStartIcon(
                this,
                syncBtn,
                syncOn ? ProStudioUi.ICON_CHECK : ProStudioUi.ICON_SYNC,
                syncOn ? Color.WHITE : theme.onPrimary,
                12.5f,
                4f);
        col.addView(syncBtn);
        col.addView(spaceV(5));

        col.addView(makeWatchPill(
                "Enter Phone 6-Digit PIN",
                GOLD_BG,
                GOLD_FG,
                11f,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        showCircularPinPadDialog();
                    }
                }));
        col.addView(spaceV(5));

        boolean hudOn = isWatchHuddlePlaycallEnabled();
        col.addView(makeWatchPill(
                hudOn
                        ? ("Huddle Play-Caller ON (" + getWatchHuddlePin() + ")")
                        : "Silent Huddle Play-Caller",
                hudOn ? 0xFF1E563B : 0xCC241E10,
                hudOn ? 0xFF50E39A : GOLD_BG,
                10.5f,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        haptics.buttonClick();
                        showWatchSilentPlayCallerDialog();
                    }
                }));
        col.addView(spaceV(5));

        boolean refOn = isWatchRefCrewEnabled();
        col.addView(makeWatchPill(
                refOn
                        ? ("Ref Crew Wrist Sync ON (" + getWatchRefCrewPin() + ")")
                        : "Dual-Wrist Referee Crew Sync",
                refOn ? 0xFF1E563B : 0xCC1A283A,
                refOn ? 0xFF50E39A : GOLD_BG,
                10.5f,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        haptics.buttonClick();
                        showWatchRefereeCrewSyncDialog();
                    }
                }));
        col.addView(spaceV(5));

        col.addView(makeWatchPill(
                "Gameday Quick-Tile Card",
                0xCC182636,
                0xFF38BDF8,
                10.5f,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        haptics.buttonClick();
                        showWatchGamedayQuickTileDialog();
                    }
                }));
        col.addView(spaceV(5));

        // Burn-In-Safe Wireframe Ambient Always-On Display (AOD) Controls
        LinearLayout aodRow = new LinearLayout(this);
        aodRow.setOrientation(LinearLayout.HORIZONTAL);
        boolean autoAod = store.isAutoAodEnabled();
        TextView autoAodBtn = makeWatchPill(
                autoAod ? "AOD: Auto" : "AOD: Off",
                autoAod ? theme.secondaryContainer : 0xCC1A222A,
                autoAod ? theme.onSecondaryContainer : 0xFFAAB6C2,
                10.5f,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        boolean next = !store.isAutoAodEnabled();
                        store.setAutoAodEnabled(next);
                        haptics.buttonClick();
                        scheduleAmbientAodTimer();
                        renderCurrentFace();
                    }
                });
        ProStudioUi.attachStartIcon(
                this,
                autoAodBtn,
                ProStudioUi.ICON_AOD,
                autoAod ? theme.onSecondaryContainer : 0xFFAAB6C2,
                11.5f,
                3.5f);
        aodRow.addView(autoAodBtn, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        aodRow.addView(spaceH(4));
        aodRow.addView(makeWatchPill(
                "Preview AOD",
                0xCC1D2630,
                0xFFD6E0E8,
                10.5f,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        haptics.crownTick();
                        enterWireframeAmbientAod();
                    }
                }), new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        col.addView(aodRow);
        col.addView(spaceV(5));

        boolean wfPill = store.isWatchFaceOngoingEnabled();
        TextView wfBtn = makeWatchPill(
                wfPill ? "Watch-Face Live Pill: ON" : "Watch-Face Live Pill: OFF",
                wfPill ? theme.secondary : 0xCC1A222A,
                wfPill ? theme.onSecondary : 0xFFD6E0E8,
                10.5f,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        toggleWatchFaceOngoingPill();
                    }
                });
        ProStudioUi.attachStartIcon(
                this,
                wfBtn,
                ProStudioUi.ICON_WATCH,
                wfPill ? theme.onSecondary : GOLD_BG,
                12f,
                4f);
        col.addView(wfBtn);
        col.addView(spaceV(5));

        // 19 Rulebooks + 12 BAYFL Clubs Matchup Picker
        TextView ruleBtn = makeWatchPill(
                lvl.shortName + " ▾",
                theme.primaryContainer,
                theme.onPrimaryContainer,
                11f,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        showWatchRulebookDialog();
                    }
                });
        ProStudioUi.attachStartIcon(
                this, ruleBtn, ProStudioUi.ICON_RULES, theme.onPrimaryContainer, 12.5f, 4f);
        col.addView(ruleBtn);
        col.addView(spaceV(5));

        col.addView(makeWatchPill(
                "Penalty Yardage Cheat-Sheet",
                0x33FCC934,
                GOLD_BG,
                11f,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        haptics.buttonClick();
                        showWatchPenaltyCheatSheetDialog();
                    }
                }));
        col.addView(spaceV(5));

        TextView clubBtn = makeWatchPill(
                "Set BAYFL Club Teams",
                0xCC1D2630,
                Color.WHITE,
                11f,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        showWatchBayflClubPickerDialog();
                    }
                });
        ProStudioUi.attachStartIcon(this, clubBtn, ProStudioUi.ICON_SHIELD, Color.WHITE, 12.5f, 4f);
        col.addView(clubBtn);
        col.addView(spaceV(5));

        // Watch Hardware Toggles: Wake Lock, Speaker Whistle
        LinearLayout hwRow = new LinearLayout(this);
        hwRow.setOrientation(LinearLayout.HORIZONTAL);
        boolean awake = store.isKeepAwakeEnabled();
        TextView awakeBtn = makeWatchPill(
                awake ? "Awake" : "Auto",
                awake ? theme.secondaryContainer : 0xCC1A222A,
                awake ? theme.onSecondaryContainer : 0xFFAAB6C2,
                10.5f,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        store.setKeepAwakeEnabled(!store.isKeepAwakeEnabled());
                        applyKeepAwakeFlag();
                        haptics.buttonClick();
                        renderCurrentFace();
                    }
                });
        ProStudioUi.attachStartIcon(
                this,
                awakeBtn,
                ProStudioUi.ICON_BRIGHTNESS,
                awake ? theme.onSecondaryContainer : 0xFFAAB6C2,
                11.5f,
                3.5f);
        hwRow.addView(awakeBtn, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        hwRow.addView(spaceH(4));

        boolean spk = haptics.isSpeakerEnabled();
        TextView spkBtn = makeWatchPill(
                spk ? "Sound" : "Mute",
                spk ? theme.secondaryContainer : 0xCC1A222A,
                spk ? theme.onSecondaryContainer : 0xFFAAB6C2,
                10.5f,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        haptics.setSpeakerEnabled(!haptics.isSpeakerEnabled());
                        haptics.buttonClick();
                        renderCurrentFace();
                    }
                });
        ProStudioUi.attachStartIcon(
                this,
                spkBtn,
                spk ? ProStudioUi.ICON_SPEAKER_ON : ProStudioUi.ICON_SPEAKER_OFF,
                spk ? theme.onSecondaryContainer : 0xFFAAB6C2,
                11.5f,
                3.5f);
        hwRow.addView(spkBtn, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        col.addView(hwRow);
        col.addView(spaceV(5));

        // New Game & Exit
        LinearLayout resetRow = new LinearLayout(this);
        resetRow.setOrientation(LinearLayout.HORIZONTAL);
        TextView rstBtn = makeWatchPill("Reset", 0xCC3B1820, 0xFFFFD9DC, 10.5f,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        pushWatchUndo();
                        gameClockRunning = false;
                        playClockRunning = false;
                        twoMinuteBuzzFiredThisHalf = false;
                        game = GameState.createFresh(game.levelId);
                        highlightedSide = game.possession;
                        resetPlayClockForLevel(FootballRulesEngine.getLevelById(game.levelId));
                        haptics.refereeWhistle();
                        persistAndSync();
                        activePage = PAGE_SCOREBUG;
                        renderCurrentFace();
                    }
                });
        ProStudioUi.attachStartIcon(this, rstBtn, ProStudioUi.ICON_RESET, 0xFFFFD9DC, 11.5f, 3.5f);
        resetRow.addView(rstBtn, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        resetRow.addView(spaceH(4));

        TextView exitBtn = makeWatchPill("Exit", 0xCC1A222A, 0xFFAAB6C2, 10.5f,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        finish();
                    }
                });
        ProStudioUi.attachStartIcon(this, exitBtn, ProStudioUi.ICON_EXIT, 0xFFAAB6C2, 11f, 3.5f);
        resetRow.addView(exitBtn, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        col.addView(resetRow);
        col.addView(spaceV(5));

        final String watchApkUrl = store.getLatestWatchApkUrl();
        final boolean hasReadyUpdate = watchApkUrl != null && !watchApkUrl.isEmpty();
        String verTxt;
        if (watchOtaDownloading) {
            verTxt = "Downloading OTA... " + watchOtaProgressPct + "%";
        } else if (pendingWatchOtaApk != null && pendingWatchOtaApk.isFile()) {
            verTxt = "⬇ Tap to Finish Watch OTA Install";
        } else if (!latestReleaseNote.isEmpty()) {
            verTxt = latestReleaseNote;
        } else {
            verTxt = "v" + getWatchVersionName() + " • Check Wi-Fi OTA Update";
        }

        TextView verPill = makeWatchPill(
                verTxt,
                (hasReadyUpdate || pendingWatchOtaApk != null) ? GOLD_BG : 0xCC1A222A,
                (hasReadyUpdate || pendingWatchOtaApk != null) ? GOLD_FG : 0xFFD6E0E8,
                10f,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if (watchOtaDownloading) return;
                        haptics.buttonClick();

                        if (pendingWatchOtaApk != null && pendingWatchOtaApk.isFile()) {
                            boolean started = WatchSyncAndStorage.promptInstallWatchApk(
                                    WatchMainActivity.this, pendingWatchOtaApk);
                            if (started) {
                                pendingWatchOtaApk = null;
                            } else {
                                toast("Allow Install Unknown Apps, then return");
                            }
                            renderCurrentFace();
                            return;
                        }

                        if (hasReadyUpdate) {
                            watchOtaDownloading = true;
                            watchOtaProgressPct = 0;
                            renderCurrentFace();
                            store.downloadWatchApkAsync(
                                    WatchMainActivity.this,
                                    watchApkUrl,
                                    new WatchSyncAndStorage.WatchOtaDownloadListener() {
                                        @Override
                                        public void onProgress(int percent) {
                                            watchOtaProgressPct = percent;
                                            if (!isFinishing() && activePage == PAGE_SYNC) {
                                                renderCurrentFace();
                                            }
                                        }

                                        @Override
                                        public void onDownloaded(java.io.File apkFile) {
                                            watchOtaDownloading = false;
                                            watchOtaProgressPct = 100;
                                            boolean started = WatchSyncAndStorage.promptInstallWatchApk(
                                                    WatchMainActivity.this, apkFile);
                                            if (!started) {
                                                pendingWatchOtaApk = apkFile;
                                                latestReleaseNote = "Allow Install Unknown Apps, then tap";
                                                toast("Enable Install Unknown Apps");
                                            } else {
                                                latestReleaseNote = "Launching Wear OS Installer...";
                                            }
                                            if (!isFinishing() && activePage == PAGE_SYNC) {
                                                renderCurrentFace();
                                            }
                                        }

                                        @Override
                                        public void onError(String message) {
                                            watchOtaDownloading = false;
                                            latestReleaseNote = message;
                                            if (!isFinishing() && activePage == PAGE_SYNC) {
                                                renderCurrentFace();
                                            }
                                        }
                                    });
                            return;
                        }

                        latestReleaseNote = "Checking GitHub Releases...";
                        renderCurrentFace();
                        store.checkLatestWatchReleaseAsync(
                                getWatchVersionName(),
                                new WatchSyncAndStorage.ReleaseCheckListener() {
                                    @Override
                                    public void onReleaseResult(
                                            String latestTag, boolean isNewer, String message) {
                                        latestReleaseNote = message;
                                        if (!isFinishing() && activePage == PAGE_SYNC) {
                                            renderCurrentFace();
                                        }
                                    }
                                });
                    }
                });
        col.addView(verPill);

        return wrapInCircularScroll(col);
    }

    // =========================================================================
    // CIRCULAR 6-DIGIT WRIST PIN PAD, 19-RULEBOOK PICKER & BAYFL CLUB LOADER
    // =========================================================================
    private void showCircularPinPadDialog() {
        final Dialog dlg = new Dialog(this, android.R.style.Theme_DeviceDefault_NoActionBar);
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);
        int pad = computeCircularSafePad();

        final LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setPadding(pad, pad, pad, pad);

        final StringBuilder entered = new StringBuilder();
        final TextView readout = makeWatchText("_ _ _ - _ _ _", 16f, GOLD_BG, true);
        ProStudioUi.applyTabularDisplay(readout, 0.04f);
        readout.setGravity(Gravity.CENTER);
        box.addView(readout);
        box.addView(spaceV(5));

        final Runnable updateReadout = new Runnable() {
            @Override
            public void run() {
                StringBuilder disp = new StringBuilder();
                for (int i = 0; i < 6; i++) {
                    if (i == 3) disp.append("-");
                    disp.append(i < entered.length() ? entered.charAt(i) : '_');
                }
                readout.setText(disp.toString());
            }
        };

        String[][] rows = {
            {"1", "2", "3"},
            {"4", "5", "6"},
            {"7", "8", "9"},
            {"⌫", "0", "✓"}
        };
        for (int r = 0; r < rows.length; r++) {
            LinearLayout line = new LinearLayout(this);
            line.setOrientation(LinearLayout.HORIZONTAL);
            line.setGravity(Gravity.CENTER);
            for (int c = 0; c < 3; c++) {
                final String key = rows[r][c];
                if (c > 0) line.addView(spaceH(4));
                int bg = "✓".equals(key) ? 0xFF1F6E43 : ("⌫".equals(key) ? 0xCC3B1820 : 0xCC1E2730);
                TextView kBtn = makeWatchPill(key, bg, Color.WHITE, 13f, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        haptics.buttonClick();
                        if ("⌫".equals(key)) {
                            if (entered.length() > 0) {
                                entered.deleteCharAt(entered.length() - 1);
                                updateReadout.run();
                            } else {
                                dlg.dismiss();
                            }
                        } else if ("✓".equals(key)) {
                            if (entered.length() == 6 && store.setSyncPin(entered.toString())) {
                                store.setSyncEnabled(true);
                                syncStatusBadge = "● SYNC " + store.formatPin();
                                clockHandler.removeCallbacks(remotePollTick);
                                clockHandler.post(remotePollTick);
                                dlg.dismiss();
                                toast("Paired PIN " + store.formatPin());
                                activePage = PAGE_SCOREBUG;
                                renderCurrentFace();
                            } else {
                                toast("Enter 6 digits");
                            }
                        } else if (entered.length() < 6) {
                            entered.append(key);
                            updateReadout.run();
                            if (entered.length() == 6 && store.setSyncPin(entered.toString())) {
                                store.setSyncEnabled(true);
                                syncStatusBadge = "● SYNC " + store.formatPin();
                                clockHandler.removeCallbacks(remotePollTick);
                                clockHandler.post(remotePollTick);
                                dlg.dismiss();
                                toast("Paired PIN " + store.formatPin());
                                activePage = PAGE_SCOREBUG;
                                renderCurrentFace();
                            }
                        }
                    }
                });
                line.addView(kBtn, new LinearLayout.LayoutParams(
                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            }
            box.addView(line);
            if (r < rows.length - 1) box.addView(spaceV(3));
        }

        root.addView(box, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        dlg.setContentView(root);
        dlg.show();
    }

    private void showWatchRulebookDialog() {
        final Dialog dlg = new Dialog(this, android.R.style.Theme_DeviceDefault_NoActionBar);
        LinearLayout col = makeCircularScrollColumn();
        col.addView(makeWatchPill("‹ Back", 0xCC1E2730, Color.WHITE, 11f, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dlg.dismiss();
            }
        }));
        col.addView(spaceV(5));

        for (final FootballRulesEngine.OrganizationGroup grp :
                FootballRulesEngine.getOrganizationGroups()) {
            LinearLayout orgBox = new LinearLayout(this);
            orgBox.setOrientation(LinearLayout.VERTICAL);
            orgBox.setPadding(dp(8), dp(7), dp(8), dp(7));
            orgBox.setBackground(
                    UiTheme.roundedShape(this, 0xCC0F1722, 16f, grp.accentColor, 1.3f));

            TextView orgHdr =
                    makeWatchText(
                            grp.shortLabel.toUpperCase(Locale.US)
                                    + " ("
                                    + grp.levels.size()
                                    + ")",
                            10f,
                            grp.accentColor,
                            true);
            orgHdr.setGravity(Gravity.CENTER);
            orgBox.addView(orgHdr);
            orgBox.addView(spaceV(4));

            for (int i = 0; i < grp.levels.size(); i++) {
                final FootballRulesEngine.LevelSpec spec = grp.levels.get(i);
                boolean sel = spec.id.equals(game.levelId);
                orgBox.addView(
                        makeWatchPill(
                                (sel ? "✓ " : "") + spec.shortName,
                                sel ? theme.primary : 0xCC19212A,
                                sel ? theme.onPrimary : Color.WHITE,
                                10.5f,
                                new View.OnClickListener() {
                                    @Override
                                    public void onClick(View v) {
                                        pushWatchUndo();
                                        gameClockRunning = false;
                                        playClockRunning = false;
                                        game.levelId = spec.id;
                                        game.totalPeriods = spec.totalPeriods;
                                        game.periodMinutes = spec.periodMinutes;
                                        game.clockSeconds = spec.periodMinutes * 60;
                                        game.fieldLength = spec.fieldLength;
                                        game.awayTimeouts = spec.timeoutsPerHalf;
                                        game.homeTimeouts = spec.timeoutsPerHalf;
                                        game.spotNewDrive(game.possession);
                                        resetPlayClockForLevel(spec);
                                        haptics.buttonClick();
                                        persistAndSync();
                                        dlg.dismiss();
                                        renderCurrentFace();
                                    }
                                }));
                if (i < grp.levels.size() - 1) orgBox.addView(spaceV(4));
            }
            col.addView(orgBox);
            col.addView(spaceV(7));
        }

        ScrollView sv = wrapInCircularScroll(col);
        sv.setBackgroundColor(Color.BLACK);
        dlg.setContentView(sv);
        dlg.show();
    }

    private void showWatchBayflClubPickerDialog() {
        final Dialog dlg = new Dialog(this, android.R.style.Theme_DeviceDefault_NoActionBar);
        LinearLayout col = makeCircularScrollColumn();
        final boolean[] pickHome = {false};

        final TextView modeBtn = makeWatchPill(
                "Picking: AWAY Team (Tap to switch)",
                theme.primary,
                theme.onPrimary,
                10.5f,
                null);
        modeBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pickHome[0] = !pickHome[0];
                modeBtn.setText(pickHome[0]
                        ? "Picking: HOME Team (Tap to switch)"
                        : "Picking: AWAY Team (Tap to switch)");
                haptics.buttonClick();
            }
        });
        col.addView(modeBtn);
        col.addView(spaceV(6));

        List<BayflLeagueManager.BayflClub> allClubs = BayflLeagueManager.loadClubs(this);
        for (int tier = 0; tier < 2; tier++) {
            final boolean wantCharter = tier == 0;
            TextView tierHdr =
                    makeWatchText(
                            wantCharter
                                    ? "★ CHARTER ORGANIZATIONS"
                                    : "SCHOOL-DISTRICT ORGANIZATIONS",
                            9.5f,
                            wantCharter ? GOLD_BG : 0xFF38BDF8,
                            true);
            tierHdr.setGravity(Gravity.CENTER);
            col.addView(tierHdr);
            col.addView(spaceV(4));

            for (final BayflLeagueManager.BayflClub club : allClubs) {
                if (!club.active || club.charterMember != wantCharter) continue;
                int cColor = GameState.safeParseColor(club.primaryHex, 0xFF1B5E3A);
                LinearLayout orgSec = new LinearLayout(this);
                orgSec.setOrientation(LinearLayout.VERTICAL);
                orgSec.setPadding(dp(7), dp(5), dp(7), dp(5));
                orgSec.setBackground(UiTheme.roundedShape(this, 0xCC111924, 14f, cColor, 1.3f));

                TextView orgSub = makeWatchText(club.organization.toUpperCase(Locale.US), 8.8f, 0xFFB8C7D9, true);
                orgSub.setGravity(Gravity.CENTER);
                orgSec.addView(orgSub);
                orgSec.addView(spaceV(2));

                orgSec.addView(makeWatchPill(
                        club.organization + " " + club.mascot,
                        UiTheme.withAlpha(cColor, 185),
                        Color.WHITE,
                        10.5f,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                pushWatchUndo();
                                if (pickHome[0]) {
                                    game.homeName = club.mascot.isEmpty() ? club.organization : club.mascot;
                                    game.homeColorHex = club.primaryHex;
                                    game.homeLogoUrl = "";
                                    highlightedSide = "home";
                                    dlg.dismiss();
                                } else {
                                    game.awayName = club.mascot.isEmpty() ? club.organization : club.mascot;
                                    game.awayColorHex = club.primaryHex;
                                    game.awayLogoUrl = "";
                                    pickHome[0] = true;
                                    modeBtn.setText("Now Pick: HOME Team");
                                }
                                haptics.buttonClick();
                                persistAndSync();
                                renderCurrentFace();
                            }
                        }));
                col.addView(orgSec);
                col.addView(spaceV(5));
            }
            col.addView(spaceV(3));
        }

        col.addView(makeWatchPill("Done", 0xCC1E2730, Color.WHITE, 11f, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dlg.dismiss();
            }
        }));

        ScrollView sv = wrapInCircularScroll(col);
        sv.setBackgroundColor(Color.BLACK);
        dlg.setContentView(sv);
        dlg.show();
    }

    // =========================================================================
    // GAMEDAY ENGINE: CLOCKS, SCORING, PAT, CHAINS, UNDO & LIVE TWO-WAY SYNC
    // =========================================================================
    private void toggleWatchGameClock() {
        if ("final".equals(game.status)) return;
        gameClockRunning = !gameClockRunning;
        haptics.refereeWhistle();
        clockHandler.removeCallbacks(gameClockTick);
        if (gameClockRunning) {
            if (game.clockSeconds <= 0) {
                game.clockSeconds = game.periodMinutes * 60;
            }
            clockHandler.postDelayed(gameClockTick, 1000L);
        } else {
            playClockRunning = false;
            clockHandler.removeCallbacks(playClockTick);
        }
        persistAndSync();
        updateLiveClocksAndRingOnly();
    }

    private void toggleOrResetWatchPlayClock() {
        FootballRulesEngine.LevelSpec lvl = FootballRulesEngine.getLevelById(game.levelId);
        if (playClockRunning) {
            resetPlayClockForLevel(lvl);
            playClockRunning = true;
            lastPlayBuzzSecond = -1;
            haptics.buttonClick();
            clockHandler.removeCallbacks(playClockTick);
            clockHandler.postDelayed(playClockTick, 100L);
        } else {
            if (playClockTenths <= 0) {
                resetPlayClockForLevel(lvl);
            }
            playClockRunning = true;
            lastPlayBuzzSecond = -1;
            haptics.buttonClick();
            clockHandler.removeCallbacks(playClockTick);
            clockHandler.postDelayed(playClockTick, 100L);
        }
        updateLiveClocksAndRingOnly();
    }

    private void resetPlayClockForLevel(FootballRulesEngine.LevelSpec lvl) {
        playClockRunning = false;
        clockHandler.removeCallbacks(playClockTick);
        lastPlayBuzzSecond = -1;
        if (lvl != null && !lvl.clockPresets.isEmpty()) {
            FootballRulesEngine.ClockPreset p = lvl.clockPresets.get(0);
            playClockTenths = p.seconds * 10;
            playClockMaxTenths = Math.max(10, playClockTenths);
            playClockShowTenths = p.tenths;
            playClockLabel = p.label.split(" ")[0].toUpperCase(Locale.US);
        } else {
            playClockTenths = 250;
            playClockMaxTenths = 250;
            playClockShowTenths = false;
            playClockLabel = "PLAY";
        }
    }

    private void recordWatchScore(String side, int pts, String label, boolean isTd) {
        pushWatchUndo();
        FootballRulesEngine.LevelSpec lvl = FootballRulesEngine.getLevelById(game.levelId);
        int pIdx = Math.max(0, game.period - 1);
        game.ensurePeriodIndex(pIdx);

        if ("home".equals(side)) {
            game.homeScore += pts;
            game.homePeriodScores.set(pIdx, game.homePeriodScores.get(pIdx) + pts);
        } else {
            game.awayScore += pts;
            game.awayPeriodScores.set(pIdx, game.awayPeriodScores.get(pIdx) + pts);
        }

        String teamName = "home".equals(side) ? game.homeName : game.awayName;
        game.plays.add(0, new GameState.PlayEntry(
                game.getPeriodShortLabel(game.period),
                GameState.formatClock(game.clockSeconds),
                side,
                teamName,
                pts,
                label + " (Watch)",
                "",
                game.awayScore,
                game.homeScore));

        gameClockRunning = false;
        playClockRunning = false;
        clockHandler.removeCallbacks(gameClockTick);
        clockHandler.removeCallbacks(playClockTick);

        if (isTd && !lvl.patChoices.isEmpty()) {
            game.pendingPatSide = side;
        } else {
            game.pendingPatSide = null;
            String receiver = "away".equals(side) ? "home" : "away";
            game.spotNewDrive(receiver);
            highlightedSide = receiver;
        }

        resetPlayClockForLevel(lvl);
        if (isTd) {
            haptics.touchdownCelebration();
        } else {
            haptics.refereeWhistle();
        }
        persistAndSync();
        renderCurrentFace();

        if (isTd && !ambientAodActive) {
            int tdColor = "home".equals(side) ? game.parseHomeColor() : game.parseAwayColor();
            String tdLogo = "home".equals(side) ? game.homeLogoUrl : game.awayLogoUrl;
            ProStudioUi.showTouchdownSlashBanner(rootFrame, teamName, tdColor, tdLogo, true);
        }
    }

    private void applyWatchPatChoice(String side, FootballRulesEngine.PatChoice choice) {
        pushWatchUndo();
        FootballRulesEngine.LevelSpec lvl = FootballRulesEngine.getLevelById(game.levelId);
        int pIdx = Math.max(0, game.period - 1);
        game.ensurePeriodIndex(pIdx);

        if (choice.points > 0) {
            if ("home".equals(side)) {
                game.homeScore += choice.points;
                game.homePeriodScores.set(pIdx, game.homePeriodScores.get(pIdx) + choice.points);
            } else {
                game.awayScore += choice.points;
                game.awayPeriodScores.set(pIdx, game.awayPeriodScores.get(pIdx) + choice.points);
            }
        }
        String teamName = "home".equals(side) ? game.homeName : game.awayName;
        game.plays.add(0, new GameState.PlayEntry(
                game.getPeriodShortLabel(game.period),
                GameState.formatClock(game.clockSeconds),
                side,
                teamName,
                choice.points,
                choice.label + " (Watch)",
                "",
                game.awayScore,
                game.homeScore));

        game.pendingPatSide = null;
        String nextReceiver = "away".equals(side) ? "home" : "away";
        game.spotNewDrive(nextReceiver);
        highlightedSide = nextReceiver;
        resetPlayClockForLevel(lvl);
        haptics.buttonClick();
        persistAndSync();
        renderCurrentFace();
    }

    private void advanceNextDown() {
        pushWatchUndo();
        FootballRulesEngine.LevelSpec lvl = FootballRulesEngine.getLevelById(game.levelId);
        if (game.down < 4) {
            game.down++;
            haptics.buttonClick();
        } else {
            game.possession = "away".equals(game.possession) ? "home" : "away";
            highlightedSide = game.possession;
            game.down = 1;
            game.prevBallOn = -1;
            game.yardsToGo = GameState.computeDefaultYardsToGo(lvl, game.ballOn, game.possession);
            haptics.refereeWhistle();
            toast("Turnover on Downs!");
        }
        resetPlayClockForLevel(lvl);
        persistAndSync();
        renderCurrentFace();
    }

    private void awardFirstDown() {
        pushWatchUndo();
        FootballRulesEngine.LevelSpec lvl = FootballRulesEngine.getLevelById(game.levelId);
        game.down = 1;
        game.yardsToGo = GameState.computeDefaultYardsToGo(lvl, game.ballOn, game.possession);
        resetPlayClockForLevel(lvl);
        haptics.refereeWhistle();
        persistAndSync();
        renderCurrentFace();
    }

    private void flipPossession() {
        pushWatchUndo();
        FootballRulesEngine.LevelSpec lvl = FootballRulesEngine.getLevelById(game.levelId);
        game.possession = "away".equals(game.possession) ? "home" : "away";
        highlightedSide = game.possession;
        game.down = 1;
        game.prevBallOn = -1;
        game.yardsToGo = GameState.computeDefaultYardsToGo(lvl, game.ballOn, game.possession);
        resetPlayClockForLevel(lvl);
        haptics.refereeWhistle();
        persistAndSync();
        renderCurrentFace();
    }

    private void applyYardageDelta(int deltaYards) {
        pushWatchUndo();
        FootballRulesEngine.LevelSpec lvl = FootballRulesEngine.getLevelById(game.levelId);
        int dir = "away".equals(game.possession) ? 1 : -1;
        int nextSpot = game.ballOn + (dir * deltaYards);

        // Endzone Touchdown check!
        if (("away".equals(game.possession) && nextSpot >= game.fieldLength)
                || ("home".equals(game.possession) && nextSpot <= 0)) {
            activePage = PAGE_SCOREBUG;
            recordWatchScore(game.possession, 6, "Touchdown (" + (deltaYards > 0 ? "+" : "") + deltaYards + "y)", true);
            return;
        }
        // Own-Endzone Safety check!
        if (("away".equals(game.possession) && nextSpot <= 0)
                || ("home".equals(game.possession) && nextSpot >= game.fieldLength)) {
            String defSide = "away".equals(game.possession) ? "home" : "away";
            activePage = PAGE_SCOREBUG;
            recordWatchScore(defSide, 2, "Safety", false);
            return;
        }

        game.prevBallOn = game.ballOn;
        game.lastPlayWasPass = false;
        game.ballOn = Math.max(1, Math.min(game.fieldLength - 1, nextSpot));
        if (deltaYards >= game.yardsToGo) {
            game.down = 1;
            game.yardsToGo = GameState.computeDefaultYardsToGo(lvl, game.ballOn, game.possession);
            haptics.refereeWhistle();
        } else {
            game.yardsToGo = Math.max(1, game.yardsToGo - deltaYards);
            if (Math.abs(deltaYards) >= 3) {
                if (game.down < 4) {
                    game.down++;
                } else {
                    game.possession = "away".equals(game.possession) ? "home" : "away";
                    highlightedSide = game.possession;
                    game.down = 1;
                    game.yardsToGo = GameState.computeDefaultYardsToGo(lvl, game.ballOn, game.possession);
                }
            }
        }
        persistAndSync();
        renderCurrentFace();
    }

    private void advanceQuarterOrHalfAutomatically() {
        pushWatchUndo();
        FootballRulesEngine.LevelSpec lvl = FootballRulesEngine.getLevelById(game.levelId);
        gameClockRunning = false;
        playClockRunning = false;
        twoMinuteBuzzFiredThisHalf = false;

        if (game.period < game.totalPeriods) {
            game.period++;
            game.ensurePeriodIndex(game.period - 1);
            game.clockSeconds = game.periodMinutes * 60;
            boolean startSecondHalf = (game.totalPeriods == 4 && game.period == 3)
                    || (game.totalPeriods == 2 && game.period == 2);
            if (startSecondHalf) {
                game.awayTimeouts = lvl.timeoutsPerHalf;
                game.homeTimeouts = lvl.timeoutsPerHalf;
                String rec2H = game.getSecondHalfReceiver();
                game.spotNewDrive(rec2H);
                highlightedSide = rec2H;
            }
            toast("Start of " + game.getPeriodFullLabel());
        } else if (game.awayScore == game.homeScore) {
            game.period++;
            game.ensurePeriodIndex(game.period - 1);
            game.clockSeconds = 0;
            toast("Overtime!");
        } else {
            game.status = "final";
            toast("FINAL: " + game.awayName + " " + game.awayScore + " - " + game.homeScore + " " + game.homeName);
        }
        resetPlayClockForLevel(lvl);
        persistAndSync();
        renderCurrentFace();
    }

    private void pushWatchUndo() {
        if (undoStack.size() >= 18) {
            undoStack.removeLast();
        }
        undoStack.addFirst(game.toJsonString());
    }

    private void undoWatchPlay() {
        if (undoStack.isEmpty()) return;
        gameClockRunning = false;
        playClockRunning = false;
        game = GameState.fromJsonString(undoStack.removeFirst());
        haptics.buttonClick();
        persistAndSync();
        renderCurrentFace();
        toast("Undid last play");
    }

    private void persistAndSync() {
        store.saveGameLocally(game);
        refreshWatchFaceOngoingPillIfEnabled();
        if (!applyingRemoteSync && store.isSyncEnabled()) {
            store.pushStateFromWatchAsync(game, gameClockRunning);
        }
    }

    private void updateLiveClocksAndRingOnly() {
        if (tvLiveGameClock != null) {
            tvLiveGameClock.setText(GameState.formatClock(game.clockSeconds));
            tvLiveGameClock.setTextColor(gameClockRunning ? 0xFF5CE085 : GOLD_BG);
        }
        if (tvLivePlayClock != null) {
            tvLivePlayClock.setText(formatWatchPlayClockButton());
            tvLivePlayClock.setTextColor(playClockRunning ? 0xFF5CE085 : 0xFFFFB77C);
        }
        if (tvAodClock != null) {
            tvAodClock.setText(GameState.formatClock(game.clockSeconds));
        }
        if (tvAodScoreLine != null) {
            tvAodScoreLine.setText(
                    abbreviateTeam(game.awayName) + " " + game.awayScore
                            + "  –  " + game.homeScore + " " + abbreviateTeam(game.homeName));
        }
        if (tvAodSituation != null) {
            tvAodSituation.setText(game.getPeriodShortLabel(game.period) + "  •  " + shortDownAndSpot());
        }
        if (ringView != null) {
            int maxGameSec = Math.max(60, game.periodMinutes * 60);
            float gameFrac = "final".equals(game.status)
                    ? 1f
                    : (game.clockSeconds / (float) maxGameSec);
            float playFrac = playClockTenths / (float) Math.max(10, playClockMaxTenths);
            boolean twoMin = game.clockSeconds > 0 && game.clockSeconds <= 120;
            boolean playUrgent = playClockRunning && playClockTenths <= 50;
            ringView.updateWatchState(
                    getHighlightedTeamColor(),
                    gameFrac,
                    gameClockRunning,
                    twoMin,
                    playFrac,
                    playClockRunning,
                    playUrgent,
                    activePage);
        }
    }

    // =========================================================================
    // CIRCULAR WATCH UI HELPERS
    // =========================================================================
    private LinearLayout makeCircularScrollColumn() {
        int safePad = computeCircularSafePad();
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        col.setPadding(safePad + dp(4), safePad + dp(8), safePad + dp(4), safePad + dp(24));
        return col;
    }

    private ScrollView wrapInCircularScroll(LinearLayout col) {
        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        sv.setClipToPadding(false);
        sv.addView(col, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        activeScrollView = sv;
        return sv;
    }

    private View buildFaceNavHeader(int iconId, String title) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);
        TextView back = makeWatchText("‹ Bug", 10.5f, GOLD_BG, true);
        back.setPadding(dp(7), dp(3), dp(7), dp(3));
        back.setBackground(UiTheme.roundedShape(this, 0x33FFFFFF, 999f, 0, 0f));
        back.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                switchToPage(PAGE_SCOREBUG);
            }
        });
        row.addView(back);
        row.addView(spaceH(5));
        TextView tv = makeWatchText(title, 11f, Color.WHITE, true);
        ProStudioUi.attachStartIcon(this, tv, iconId, GOLD_BG, 12f, 4f);
        tv.setSingleLine(true);
        tv.setEllipsize(TextUtils.TruncateAt.END);
        row.addView(tv);
        return row;
    }

    private TextView makeWatchPill(
            String text, int bg, int fg, float sp, View.OnClickListener onClick) {
        TextView tv = makeWatchText(text, sp, fg, true);
        tv.setGravity(Gravity.CENTER);
        tv.setSingleLine(true);
        tv.setEllipsize(TextUtils.TruncateAt.END);
        tv.setMinHeight(dp(34));
        tv.setPadding(dp(8), dp(6), dp(8), dp(6));
        tv.setBackground(UiTheme.roundedShape(this, bg, 999f, 0x28FFFFFF, 1f));
        if (onClick != null) {
            tv.setOnClickListener(onClick);
        }
        UiTheme.attachSpringPress(tv);
        return tv;
    }

    private TextView makeWatchText(String text, float sp, int color, boolean bold) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(color);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        if (bold) {
            tv.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
            tv.setFontFeatureSettings("tnum");
        }
        return tv;
    }

    private String formatWatchPlayClockButton() {
        String val = playClockShowTenths
                ? String.format(Locale.US, "%.1fs", Math.max(0, playClockTenths) / 10.0)
                : ((int) Math.ceil(Math.max(0, playClockTenths) / 10.0) + "s");
        return (playClockRunning ? "↺ " : "▶ ") + val;
    }

    private String shortDownAndSpot() {
        if ("final".equals(game.status)) return "FINAL";
        if ("halftime".equals(game.status)) return "HALF";
        String d = ordinalDown(game.down);
        int distToGoal = "away".equals(game.possession)
                ? (game.fieldLength - game.ballOn)
                : game.ballOn;
        String toGo = game.yardsToGo >= distToGoal ? "G" : String.valueOf(game.yardsToGo);
        int mid = game.fieldLength / 2;
        int dispYd = game.ballOn <= mid ? game.ballOn : (game.fieldLength - game.ballOn);
        return d + "&" + toGo + " • " + dispYd + "y";
    }

    private static String ordinalDown(int d) {
        return d == 1 ? "1st" : d == 2 ? "2nd" : d == 3 ? "3rd" : "4th";
    }

    private static String abbreviateTeam(String name) {
        if (name == null) return "TEAM";
        String clean = name.trim().toUpperCase(Locale.US);
        if (clean.isEmpty()) return "TEAM";
        String[] parts = clean.split("\\s+");
        String last = parts[parts.length - 1];
        return last.length() <= 4 ? last : last.substring(0, 4);
    }

    private String getWatchVersionName() {
        try {
            PackageInfo pi = getPackageManager().getPackageInfo(getPackageName(), 0);
            return pi.versionName != null ? pi.versionName : "3.8.0";
        } catch (Exception e) {
            return "3.8.0";
        }
    }

    private void toast(String msg) {
        if (msg == null || msg.trim().isEmpty()) return;
        if (rootFrame == null || isFinishing()) {
            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
            return;
        }
        if (activeWatchToastPill != null && activeWatchToastPill.getParent() == rootFrame) {
            rootFrame.removeView(activeWatchToastPill);
            activeWatchToastPill = null;
        }
        final TextView pill = makeWatchText(msg, 10.5f, 0xFFF5F8F4, true);
        pill.setGravity(Gravity.CENTER);
        pill.setMaxLines(2);
        pill.setEllipsize(TextUtils.TruncateAt.END);
        pill.setPadding(dp(11), dp(6), dp(11), dp(6));
        pill.setBackground(UiTheme.roundedShape(this, 0xEE101820, 999f, GOLD_BG, 1.2f));
        pill.setElevation(dp(14));

        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        int safePad = computeCircularSafePad();
        lp.setMargins(safePad, 0, safePad, safePad + dp(6));
        rootFrame.addView(pill, lp);
        activeWatchToastPill = pill;

        pill.setAlpha(0f);
        pill.setTranslationY(dp(10));
        pill.animate().alpha(1f).translationY(0f).setDuration(170L).start();
        pill.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (activeWatchToastPill == pill && pill.getParent() == rootFrame) {
                    pill.animate()
                            .alpha(0f)
                            .translationY(dp(8))
                            .setDuration(160L)
                            .withEndAction(new Runnable() {
                                @Override
                                public void run() {
                                    if (pill.getParent() == rootFrame) {
                                        rootFrame.removeView(pill);
                                    }
                                    if (activeWatchToastPill == pill) {
                                        activeWatchToastPill = null;
                                    }
                                }
                            })
                            .start();
                }
            }
        }, 2100L);
    }

    // =========================================================================
    // FACE 4 (v4.0.0): WRIST SUB-ROTATION / HYDRATION TIMER & 6-PLAY MPR CHECKOFF
    // =========================================================================
    private View buildSubsAndMprFace() {
        LinearLayout col = makeCircularScrollColumn();

        TextView hdr = makeWatchText("SUBS & 6-PLAY MPR", 10.5f, GOLD_BG, true);
        ProStudioUi.applyMicroLabel(hdr);
        hdr.setGravity(Gravity.CENTER);
        col.addView(hdr);
        col.addView(spaceV(4));

        // 1. Live Sub-Rotation / Hydration Countdown Pill
        tvLiveSubTimer = makeWatchPill(
                (subTimerRunning ? "⏸ " : "▶ ") + subTimerLabel + " " + GameState.formatClock(subTimerSeconds),
                subTimerRunning ? 0xFF1F6E43 : theme.primary,
                subTimerRunning ? Color.WHITE : theme.onPrimary,
                13.5f,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        subTimerRunning = !subTimerRunning;
                        clockHandler.removeCallbacks(subTimerTick);
                        if (subTimerRunning) {
                            if (subTimerSeconds <= 0) {
                                subTimerSeconds = subTimerPresetSeconds;
                            }
                            clockHandler.postDelayed(subTimerTick, 1000L);
                        }
                        haptics.buttonClick();
                        renderCurrentFace();
                    }
                });
        ProStudioUi.applyTabularDisplay(tvLiveSubTimer, 0.02f);
        col.addView(tvLiveSubTimer);
        col.addView(spaceV(4));

        // Preset Row: 3:00 Sub | 4:00 Water | 5:00 Rot
        LinearLayout presetRow = new LinearLayout(this);
        presetRow.setOrientation(LinearLayout.HORIZONTAL);
        final int[] pSecs = {180, 240, 300};
        final String[] pNames = {"3m Sub", "4m H2O", "5m Rot"};
        final String[] pTags = {"SUB", "WATER", "ROTATE"};
        for (int i = 0; i < 3; i++) {
            final int sec = pSecs[i];
            final String tag = pTags[i];
            boolean sel = (subTimerPresetSeconds == sec);
            if (i > 0) presetRow.addView(spaceH(4));
            TextView pBtn = makeWatchPill(
                    pNames[i],
                    sel ? theme.secondaryContainer : 0xCC1A222A,
                    sel ? theme.onSecondaryContainer : 0xFFD6E0E8,
                    9.5f,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            subTimerRunning = false;
                            clockHandler.removeCallbacks(subTimerTick);
                            subTimerPresetSeconds = sec;
                            subTimerSeconds = sec;
                            subTimerLabel = tag;
                            haptics.crownTick();
                            renderCurrentFace();
                        }
                    });
            presetRow.addView(pBtn, new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        }
        col.addView(presetRow);
        col.addView(spaceV(5));

        // 2. Wrist 40-Yard Combine Laser Stopwatch (Set -> Whistle -> Split)
        String combineText;
        int combineBg;
        if (watchCombineState == 1) {
            combineText = "40-YD: HOLD FOR WHISTLE...";
            combineBg = 0xCC5C3A0D;
        } else if (watchCombineState == 2) {
            float el = (System.currentTimeMillis() - watchCombineWhistleMs) / 1000f;
            combineText = String.format(Locale.US, "SPRINT %.2fs • TAP FINISH", el);
            combineBg = 0xFF1F6E43;
        } else if (watchCombineLastSec > 0f) {
            combineText = String.format(Locale.US, "40-YD: %.2fs  (TAP NEW)", watchCombineLastSec);
            combineBg = 0xCC162432;
        } else {
            combineText = "40-YD COMBINE STOPWATCH";
            combineBg = 0xCC1A222A;
        }
        final TextView tvWatchCombine = makeWatchPill(
                combineText,
                combineBg,
                watchCombineState == 2 ? Color.WHITE : GOLD_BG,
                10.5f,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if (watchCombineState == 0) {
                            watchCombineState = 1;
                            haptics.buttonClick();
                            renderCurrentFace();
                            clockHandler.postDelayed(watchCombineWhistleRunnable, 1300L);
                        } else if (watchCombineState == 1) {
                            clockHandler.removeCallbacks(watchCombineWhistleRunnable);
                            watchCombineState = 0;
                            haptics.buttonClick();
                            toast("False start — tap again");
                            renderCurrentFace();
                        } else if (watchCombineState == 2) {
                            clockHandler.removeCallbacks(watchCombineTickRunnable);
                            watchCombineLastSec =
                                    (System.currentTimeMillis() - watchCombineWhistleMs) / 1000f;
                            watchCombineState = 0;
                            haptics.touchdownCelebration();
                            toast(String.format(Locale.US, "40-Yd: %.2fs!", watchCombineLastSec));
                            renderCurrentFace();
                        }
                    }
                });
        ProStudioUi.applyTabularDisplay(tvWatchCombine, 0.02f);
        tvLiveCombinePill = tvWatchCombine;
        col.addView(tvWatchCombine);
        col.addView(spaceV(5));

        // 2b. Wave 10: Wrist Practice Multi-Period Airhorn Chain (Warmup -> Indy -> Water -> Run -> 7v7 -> RedZone)
        LinearLayout pracRow = new LinearLayout(this);
        pracRow.setOrientation(LinearLayout.HORIZONTAL);
        String pracTxt = (watchPracticeRunning ? "⏸ " : "▶ ")
                + PRACTICE_BLOCK_NAMES[watchPracticeIdx] + " "
                + GameState.formatClock(watchPracticeSeconds);
        TextView tvPrac = makeWatchPill(
                pracTxt,
                watchPracticeRunning ? 0xFF1F6E43 : 0xCC1D2630,
                watchPracticeRunning ? Color.WHITE : GOLD_BG,
                10f,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        watchPracticeRunning = !watchPracticeRunning;
                        clockHandler.removeCallbacks(watchPracticeChainTick);
                        if (watchPracticeRunning) {
                            haptics.refereeWhistle();
                            clockHandler.postDelayed(watchPracticeChainTick, 1000L);
                        } else {
                            haptics.buttonClick();
                        }
                        renderCurrentFace();
                    }
                });
        ProStudioUi.applyTabularDisplay(tvPrac, 0.02f);
        tvLivePracticeChainPill = tvPrac;
        pracRow.addView(tvPrac, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        pracRow.addView(spaceH(4));
        pracRow.addView(makeWatchPill(
                "Next ▶",
                0xCC1A222A,
                Color.WHITE,
                9.8f,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        watchPracticeIdx = (watchPracticeIdx + 1) % PRACTICE_BLOCK_NAMES.length;
                        watchPracticeSeconds = PRACTICE_BLOCK_MINS[watchPracticeIdx] * 60;
                        haptics.expiredHorn();
                        toast(PRACTICE_BLOCK_NAMES[watchPracticeIdx] + " ("
                                + PRACTICE_BLOCK_MINS[watchPracticeIdx] + "m)");
                        renderCurrentFace();
                    }
                }));
        col.addView(pracRow);
        col.addView(spaceV(6));

        // 3. BAYFL 6-Play Minimum-Play (MPR) Wrist Snap Checkoff
        int totalTracked = game.playerSnaps.size();
        int clearedCount = 0;
        for (Integer sn : game.playerSnaps.values()) {
            if (sn != null && sn >= 6) clearedCount++;
        }

        String mprSummary = totalTracked == 0
                ? "6-PLAY MPR • ADD KIDS BELOW"
                : ("6-PLAY MPR: " + clearedCount + "/" + totalTracked + " CLEARED");
        TextView mprLbl = makeWatchText(
                mprSummary,
                10f,
                (totalTracked > 0 && clearedCount == totalTracked) ? 0xFF5CE085 : 0xFFD6E0E8,
                true);
        ProStudioUi.applyTabularDisplay(mprLbl, 0.02f);
        mprLbl.setGravity(Gravity.CENTER);
        col.addView(mprLbl);
        col.addView(spaceV(4));

        // Top Actions: [+ Kid #] and [+1 All Active]
        LinearLayout addRow = new LinearLayout(this);
        addRow.setOrientation(LinearLayout.HORIZONTAL);
        addRow.addView(makeWatchPill(
                "+ Kid #",
                GOLD_BG,
                GOLD_FG,
                10.5f,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        haptics.buttonClick();
                        showCircularAddKidJerseyDialog();
                    }
                }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        if (totalTracked > 0) {
            addRow.addView(spaceH(4));
            addRow.addView(makeWatchPill(
                    "Reset 0",
                    0xCC2A1A20,
                    0xFFFFD9DC,
                    10.5f,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            pushWatchUndo();
                            for (String k : new java.util.ArrayList<>(game.playerSnaps.keySet())) {
                                game.playerSnaps.put(k, 0);
                            }
                            haptics.buttonClick();
                            persistAndSync();
                            renderCurrentFace();
                        }
                    }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.85f));
        }
        col.addView(addRow);
        col.addView(spaceV(5));

        if (totalTracked == 0) {
            TextView hint = makeWatchText(
                    "Tap '+ Kid #' to track youth jersey numbers right on your wrist (tap = +1 snap, hold = -1).",
                    9.5f,
                    0xFF9FB0BF,
                    false);
            hint.setGravity(Gravity.CENTER);
            col.addView(hint);
        } else {
            for (final String kidKey : new java.util.ArrayList<>(game.playerSnaps.keySet())) {
                Integer rawVal = game.playerSnaps.get(kidKey);
                final int snaps = rawVal != null ? rawVal : 0;
                boolean cleared = snaps >= 6;
                String prefix = cleared ? "✓ " : "⚠ ";
                TextView kidPill = makeWatchPill(
                        prefix + kidKey + "  •  " + snaps + "/6",
                        cleared ? 0xCC164A2E : 0xCC262214,
                        cleared ? 0xFF86F7AA : GOLD_BG,
                        11f,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                pushWatchUndo();
                                int next = snaps + 1;
                                game.playerSnaps.put(kidKey, next);
                                if (next == 6) {
                                    haptics.touchdownCelebration();
                                    toast("✓ " + kidKey + " reached 6 plays!");
                                } else {
                                    haptics.crownTick();
                                }
                                persistAndSync();
                                renderCurrentFace();
                            }
                        });
                kidPill.setOnLongClickListener(new View.OnLongClickListener() {
                    @Override
                    public boolean onLongClick(View v) {
                        pushWatchUndo();
                        if (snaps > 0) {
                            game.playerSnaps.put(kidKey, snaps - 1);
                        } else {
                            game.playerSnaps.remove(kidKey);
                        }
                        haptics.buttonClick();
                        persistAndSync();
                        renderCurrentFace();
                        return true;
                    }
                });
                ProStudioUi.applyTabularDisplay(kidPill, 0.01f);
                col.addView(kidPill);
                col.addView(spaceV(4));
            }
        }

        return wrapInCircularScroll(col);
    }

    private void showCircularAddKidJerseyDialog() {
        final Dialog dlg = new Dialog(this, android.R.style.Theme_DeviceDefault_NoActionBar);
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);
        int pad = computeCircularSafePad();

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setPadding(pad, pad, pad, pad);

        final StringBuilder digits = new StringBuilder();
        final TextView readout = makeWatchText("JERSEY #__", 15f, GOLD_BG, true);
        ProStudioUi.applyTabularDisplay(readout, 0.03f);
        readout.setGravity(Gravity.CENTER);
        box.addView(readout);
        box.addView(spaceV(4));

        String[][] rows = {
            {"1", "2", "3"},
            {"4", "5", "6"},
            {"7", "8", "9"},
            {"⌫", "0", "+ Add"}
        };
        for (int r = 0; r < rows.length; r++) {
            LinearLayout line = new LinearLayout(this);
            line.setOrientation(LinearLayout.HORIZONTAL);
            line.setGravity(Gravity.CENTER);
            for (int c = 0; c < 3; c++) {
                final String key = rows[r][c];
                if (c > 0) line.addView(spaceH(4));
                int bg = "+ Add".equals(key) ? 0xFF1F6E43 : ("⌫".equals(key) ? 0xCC3B1820 : 0xCC1E2730);
                TextView kBtn = makeWatchPill(key, bg, Color.WHITE, 12f, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        haptics.buttonClick();
                        if ("⌫".equals(key)) {
                            if (digits.length() > 0) {
                                digits.deleteCharAt(digits.length() - 1);
                                readout.setText("JERSEY #" + (digits.length() == 0 ? "__" : digits.toString()));
                            } else {
                                dlg.dismiss();
                            }
                        } else if ("+ Add".equals(key)) {
                            if (digits.length() > 0) {
                                pushWatchUndo();
                                String teamShort = abbreviateTeam(
                                        "home".equals(highlightedSide) ? game.homeName : game.awayName);
                                String tag = teamShort + " #" + digits.toString();
                                if (!game.playerSnaps.containsKey(tag)) {
                                    game.playerSnaps.put(tag, 1);
                                }
                                persistAndSync();
                                dlg.dismiss();
                                renderCurrentFace();
                            } else {
                                toast("Tap jersey digits first");
                            }
                        } else if (digits.length() < 2) {
                            digits.append(key);
                            readout.setText("JERSEY #" + digits.toString());
                        }
                    }
                });
                line.addView(kBtn, new LinearLayout.LayoutParams(
                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            }
            box.addView(line);
            if (r < rows.length - 1) box.addView(spaceV(3));
        }

        root.addView(box, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        dlg.setContentView(root);
        dlg.show();
    }

    // =========================================================================
    // WRIST PENALTY YARDAGE CHEAT-SHEET + 1-TAP ENFORCEMENT (ALL 19 DIVISIONS)
    // =========================================================================
    private void showWatchPenaltyCheatSheetDialog() {
        final Dialog dlg = new Dialog(this, android.R.style.Theme_DeviceDefault_NoActionBar);
        final FootballRulesEngine.LevelSpec spec = FootballRulesEngine.getLevelById(game.levelId);
        LinearLayout col = makeCircularScrollColumn();

        col.addView(makeWatchPill("‹ Back", 0xCC1E2730, Color.WHITE, 10.5f, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dlg.dismiss();
            }
        }));
        col.addView(spaceV(4));

        TextView title = makeWatchText(spec.shortName.toUpperCase(Locale.US) + " PENALTIES", 11f, GOLD_BG, true);
        title.setGravity(Gravity.CENTER);
        col.addView(title);
        col.addView(makeWatchText("Tap any foul to enforce on chains", 9f, 0xFFAAB6C2, false));
        col.addView(spaceV(5));

        for (final FootballRulesEngine.PenaltyRule p : spec.penalties) {
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(dp(9), dp(7), dp(9), dp(7));
            boolean isOff = "offense".equalsIgnoreCase(p.against);
            card.setBackground(UiTheme.roundedShape(
                    this,
                    0xCC131B24,
                    14f,
                    isOff ? 0x66FCC934 : 0x6650E39A,
                    1f));

            String ydTag = p.isSpotFoul ? "SPOT" : (p.yards + " YD");
            String tags = (isOff ? "OFF" : "DEF")
                    + " • " + ydTag
                    + (p.lossOfDown ? " • LOSS DOWN" : "")
                    + (p.autoFirstDown ? " • AUTO 1ST" : "");
            card.addView(makeWatchText(tags, 9f, isOff ? GOLD_BG : 0xFF50E39A, true));
            card.addView(makeWatchText(p.name, 11.5f, Color.WHITE, true));
            if (p.ruleNote != null && !p.ruleNote.isEmpty()) {
                card.addView(makeWatchText(p.ruleNote, 9f, 0xFFB0BEC5, false));
            }

            card.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    pushWatchUndo();
                    boolean awayHasBall = "away".equals(game.possession);
                    int step = p.yards > 0 ? p.yards : 5;
                    if ("offense".equalsIgnoreCase(p.against)) {
                        int distOwnGoal = awayHasBall ? game.ballOn : (game.fieldLength - game.ballOn);
                        int applied = Math.min(step, Math.max(1, distOwnGoal / 2));
                        game.ballOn = awayHasBall
                                ? Math.max(1, game.ballOn - applied)
                                : Math.min(game.fieldLength - 1, game.ballOn + applied);
                        game.yardsToGo += applied;
                        if (p.lossOfDown) {
                            if (game.down >= 4) {
                                game.possession = awayHasBall ? "home" : "away";
                                game.down = 1;
                                game.yardsToGo = GameState.computeDefaultYardsToGo(spec, game.ballOn, game.possession);
                            } else {
                                game.down++;
                            }
                        }
                    } else {
                        int distOppGoal = awayHasBall ? (game.fieldLength - game.ballOn) : game.ballOn;
                        int applied = Math.min(step, Math.max(1, distOppGoal / 2));
                        game.ballOn = awayHasBall
                                ? Math.min(game.fieldLength - 1, game.ballOn + applied)
                                : Math.max(1, game.ballOn - applied);
                        if (p.autoFirstDown || applied >= game.yardsToGo) {
                            game.down = 1;
                            game.yardsToGo = GameState.computeDefaultYardsToGo(spec, game.ballOn, game.possession);
                        } else {
                            game.yardsToGo = Math.max(1, game.yardsToGo - applied);
                        }
                    }
                    haptics.refereeWhistle();
                    persistAndSync();
                    dlg.dismiss();
                    toast("Flag: " + p.name);
                    renderCurrentFace();
                }
            });

            col.addView(card, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            col.addView(spaceV(4));
        }

        ScrollView sv = wrapInCircularScroll(col);
        sv.setBackgroundColor(Color.BLACK);
        dlg.setContentView(sv);
        dlg.show();
    }

    // =========================================================================
    // WRIST 19-DIVISION 4TH-DOWN COACH CALL (GO FOR IT vs FG vs PUNT)
    // =========================================================================
    private void showWatchFourthDownCoachDialog() {
        final Dialog dlg = new Dialog(this, android.R.style.Theme_DeviceDefault_NoActionBar);
        final FootballRulesEngine.LevelSpec spec = FootballRulesEngine.getLevelById(game.levelId);
        LinearLayout col = makeCircularScrollColumn();

        col.addView(makeWatchPill("‹ Back", 0xCC1E2730, Color.WHITE, 10.5f, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dlg.dismiss();
            }
        }));
        col.addView(spaceV(4));

        boolean offHome = "home".equals(game.possession);
        int scoreDiff = offHome ? (game.homeScore - game.awayScore) : (game.awayScore - game.homeScore);
        int distToGoal = "away".equals(game.possession)
                ? Math.max(1, game.fieldLength - game.ballOn)
                : Math.max(1, game.ballOn);
        int scaledYfog = game.fieldLength == 100
                ? distToGoal
                : Math.max(1, Math.min(99, (distToGoal * 100) / Math.max(1, game.fieldLength)));
        int remSec = Math.max(30,
                Math.max(0, game.totalPeriods - game.period) * game.periodMinutes * 60 + game.clockSeconds);

        FootballRulesEngine.FourthDownDecision d = FootballRulesEngine.evaluateFourthDownDecision(
                game.levelId,
                scoreDiff,
                remSec,
                Math.max(1, game.yardsToGo),
                scaledYfog,
                0);

        TextView title = makeWatchText(spec.shortName.toUpperCase(Locale.US) + " 4TH-DOWN AI", 10.5f, GOLD_BG, true);
        title.setGravity(Gravity.CENTER);
        col.addView(title);
        col.addView(spaceV(4));

        LinearLayout recCard = new LinearLayout(this);
        recCard.setOrientation(LinearLayout.VERTICAL);
        recCard.setPadding(dp(10), dp(8), dp(10), dp(8));
        recCard.setBackground(UiTheme.roundedShape(this, 0xCC10241D, 14f, 0xFF50E39A, 1.4f));

        TextView recCall = makeWatchText("CALL: " + d.recommendedAction, 13f, 0xFF50E39A, true);
        recCall.setGravity(Gravity.CENTER);
        recCard.addView(recCall);

        TextView recWp = makeWatchText(
                String.format(Locale.US, "%.1f%% Expected Win Prob", d.recommendedWp * 100.0),
                10.5f,
                Color.WHITE,
                true);
        recWp.setGravity(Gravity.CENTER);
        recCard.addView(recWp);

        String sit = (offHome ? game.homeName : game.awayName)
                + " • 4th & " + Math.max(1, game.yardsToGo)
                + " (" + scaledYfog + "y to EZ)";
        TextView tvSit = makeWatchText(sit, 9.5f, 0xFFB0BEC5, false);
        tvSit.setGravity(Gravity.CENTER);
        recCard.addView(tvSit);

        if (d.breakEvenPct != null) {
            TextView tvBe = makeWatchText(
                    "Break-Even Conversion: " + d.breakEvenPct + "%",
                    9.5f,
                    GOLD_BG,
                    true);
            tvBe.setGravity(Gravity.CENTER);
            recCard.addView(tvBe);
        }
        col.addView(recCard);
        col.addView(spaceV(5));

        // All options summary
        String[][] rows = {
            {
                "GO FOR IT",
                String.format(Locale.US, "%.1f%% WP (%d%% conv)", d.goWp * 100.0, d.convProbPct)
            },
            {
                "FIELD GOAL",
                d.fgWp != null
                        ? String.format(Locale.US, "%.1f%% WP (%dy • %d%%)", d.fgWp * 100.0, d.fgDistance, d.fgMakeProbPct)
                        : "Out of Range / N/A"
            },
            {
                d.puntLabel,
                d.puntWp != null
                        ? String.format(Locale.US, "%.1f%% WP (~%dy net)", d.puntWp * 100.0, d.avgNetPuntYds)
                        : "No Punt in Flag"
            }
        };
        for (String[] item : rows) {
            LinearLayout opt = new LinearLayout(this);
            opt.setOrientation(LinearLayout.VERTICAL);
            opt.setPadding(dp(9), dp(6), dp(9), dp(6));
            opt.setBackground(UiTheme.roundedShape(this, 0xCC131B24, 12f, 0x33FFFFFF, 1f));
            opt.addView(makeWatchText(item[0], 9.5f, GOLD_BG, true));
            opt.addView(makeWatchText(item[1], 10.5f, Color.WHITE, false));
            col.addView(opt);
            col.addView(spaceV(4));
        }

        ScrollView sv = wrapInCircularScroll(col);
        sv.setBackgroundColor(Color.BLACK);
        dlg.setContentView(sv);
        dlg.show();
    }

    // =========================================================================
    // WRIST 19-DIVISION VICTORY KNEEL-DOWN & 2-MINUTE CLOCK CHECK (V5.0)
    // =========================================================================
    private void showWatchKneelAndTwoMinDialog() {
        final Dialog dlg = new Dialog(this, android.R.style.Theme_DeviceDefault_NoActionBar);
        LinearLayout col = makeCircularScrollColumn();

        col.addView(makeWatchPill("‹ Back", 0xCC1E2730, Color.WHITE, 10.5f, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dlg.dismiss();
            }
        }));
        col.addView(spaceV(4));

        boolean offHome = "home".equals(game.possession);
        int scoreDiff = offHome ? (game.homeScore - game.awayScore) : (game.awayScore - game.homeScore);
        int oppTo = offHome ? game.awayTimeouts : game.homeTimeouts;
        int ownTo = offHome ? game.homeTimeouts : game.awayTimeouts;
        int distToGoal = "away".equals(game.possession)
                ? Math.max(1, game.fieldLength - game.ballOn)
                : Math.max(1, game.ballOn);
        int scaledYfog = game.fieldLength == 100
                ? distToGoal
                : Math.max(1, Math.min(99, (distToGoal * 100) / Math.max(1, game.fieldLength)));

        FootballRulesEngine.VictoryKneelEvaluation ev =
                FootballRulesEngine.evaluateVictoryKneelAndTwoMin(
                        game.levelId,
                        game.clockSeconds,
                        game.down,
                        oppTo,
                        ownTo,
                        scoreDiff,
                        scaledYfog);

        TextView title = makeWatchText(ev.levelName.toUpperCase(Locale.US) + " CLOCK AI", 10.5f, GOLD_BG, true);
        title.setGravity(Gravity.CENTER);
        col.addView(title);
        col.addView(spaceV(4));

        LinearLayout hero = new LinearLayout(this);
        hero.setOrientation(LinearLayout.VERTICAL);
        hero.setPadding(dp(10), dp(8), dp(10), dp(8));
        hero.setBackground(UiTheme.roundedShape(
                this,
                ev.canKneelOut ? 0xCC10281E : 0xCC1E1A10,
                14f,
                ev.canKneelOut ? 0xFF50E39A : GOLD_BG,
                1.4f));

        String headline = scoreDiff > 0
                ? (ev.canKneelOut
                        ? "VICTORY KNEEL CLINCHED"
                        : ("NEED 1ST DOWN (" + (ev.clockAfterSeriesSec / 60) + ":"
                                + String.format(Locale.US, "%02d", ev.clockAfterSeriesSec % 60) + " LEFT)"))
                : ("~" + ev.estHurrySnaps + " HURRY-UP SNAPS");
        TextView tvHead = makeWatchText(headline, 12f, ev.canKneelOut ? 0xFF50E39A : GOLD_BG, true);
        tvHead.setGravity(Gravity.CENTER);
        hero.addView(tvHead);

        String sub = scoreDiff > 0
                ? ("Play Clock " + ev.playClockSec + "s • Opp " + oppTo + " TO")
                : ("Need " + ev.ydsPerSnapForFg + "y/snap FG • " + ev.ydsPerSnapForTd + "y/snap TD");
        TextView tvSub = makeWatchText(sub, 9.5f, Color.WHITE, false);
        tvSub.setGravity(Gravity.CENTER);
        hero.addView(tvSub);
        col.addView(hero);
        col.addView(spaceV(5));

        for (String step : ev.snapSteps) {
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(dp(9), dp(6), dp(9), dp(6));
            card.setBackground(UiTheme.roundedShape(this, 0xCC131B24, 11f, 0x33FFFFFF, 1f));
            card.addView(makeWatchText(step, 9.5f, 0xFFE5EEF8, false));
            col.addView(card);
            col.addView(spaceV(3));
        }

        col.addView(makeWatchText(ev.defensiveTriggerNote, 9f, GOLD_BG, true));

        ScrollView sv = wrapInCircularScroll(col);
        sv.setBackgroundColor(Color.BLACK);
        dlg.setContentView(sv);
        dlg.show();
    }

    // =========================================================================
    // FACE 6: LIVE NFL & NCAA WRIST SCORE TICKER + "★ MY TEAMS" NEXT KICKOFF
    // =========================================================================
    private static final String WATCH_LIVE_PREFS = "sideline_watch_live_v44";
    private static final String KEY_WATCH_FAVS = "watch_fav_teams_csv";
    private static final String KEY_WATCH_ALERTS = "watch_alerts_enabled";
    private final Map<String, int[]> watchSeenScores = new HashMap<>(); // [away, home, rz(1/0)]
    private final List<String> watchNextKickoffLines = new ArrayList<>();
    private long lastWatchNextKickoffFetchMs = 0L;
    private boolean fetchingWatchNextKickoffs = false;
    private String latestWatchAlertBanner = "";

    private final Runnable watchLiveAlertTick = new Runnable() {
        @Override
        public void run() {
            if (isFinishing()) return;
            if (isWatchAlertsEnabled() && (!loadWatchFavs().isEmpty() || activePage == PAGE_LIVE_SCORES)) {
                refreshWatchLiveScores();
            }
            clockHandler.postDelayed(this, 35000L);
        }
    };

    private Set<String> loadWatchFavs() {
        Set<String> out = new HashSet<>();
        SharedPreferences sp = getSharedPreferences(WATCH_LIVE_PREFS, MODE_PRIVATE);
        String csv = sp.getString(KEY_WATCH_FAVS, "");
        if (csv != null && !csv.isEmpty()) {
            for (String p : csv.split(",")) {
                String c = p.trim();
                if (!c.isEmpty()) out.add(c);
            }
        }
        return out;
    }

    private boolean isWatchFavTeam(String league, String abbrev) {
        return loadWatchFavs().contains(league + ":" + abbrev.toUpperCase(Locale.US));
    }

    private boolean toggleWatchFavTeam(String league, String abbrev) {
        String key = league + ":" + abbrev.toUpperCase(Locale.US);
        Set<String> set = loadWatchFavs();
        boolean added;
        if (set.contains(key)) {
            set.remove(key);
            added = false;
        } else {
            set.add(key);
            added = true;
        }
        getSharedPreferences(WATCH_LIVE_PREFS, MODE_PRIVATE)
                .edit()
                .putString(KEY_WATCH_FAVS, TextUtils.join(",", set))
                .apply();
        lastWatchNextKickoffFetchMs = 0L;
        return added;
    }

    private boolean isWatchAlertsEnabled() {
        return getSharedPreferences(WATCH_LIVE_PREFS, MODE_PRIVATE)
                .getBoolean(KEY_WATCH_ALERTS, true);
    }

    private boolean toggleWatchAlertsEnabled() {
        boolean next = !isWatchAlertsEnabled();
        getSharedPreferences(WATCH_LIVE_PREFS, MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_WATCH_ALERTS, next)
                .apply();
        return next;
    }

    private void refreshWatchMyTeamsNextKickoffsAsync() {
        final Set<String> favs = loadWatchFavs();
        if (favs.isEmpty()) {
            watchNextKickoffLines.clear();
            return;
        }
        if (fetchingWatchNextKickoffs
                || (System.currentTimeMillis() - lastWatchNextKickoffFetchMs < 180000L
                        && !watchNextKickoffLines.isEmpty())) {
            return;
        }
        fetchingWatchNextKickoffs = true;
        new Thread(new Runnable() {
            @Override
            public void run() {
                final List<String> lines = new ArrayList<>();
                int count = 0;
                for (String key : favs) {
                    if (count >= 4) break;
                    String[] parts = key.split(":");
                    if (parts.length != 2) continue;
                    String lg = parts[0];
                    String abbr = parts[1];
                    count++;
                    try {
                        JSONObject json = null;
                        try {
                            json = EspnRosterClient.getJson(
                                    "https://sideline-family.cloud.run/api/football-hub/team-schedule?league="
                                            + lg + "&abbrev=" + abbr);
                        } catch (Exception ignored) {
                        }
                        if (json != null && json.optBoolean("ok", false)) {
                            JSONArray games = json.optJSONArray("games");
                            if (games != null) {
                                for (int i = 0; i < games.length(); i++) {
                                    JSONObject g = games.optJSONObject(i);
                                    if (g != null && !g.optBoolean("completed", false)) {
                                        String dt = formatWatchKickoffIso(g.optString("dateIso", ""));
                                        String bc = g.optString("broadcast", "");
                                        String opp = g.optString("opponentAbbrev", g.optString("opponentName", ""));
                                        lines.add("★ " + abbr + " " + g.optString("atVs", "vs") + " " + opp
                                                + (dt.isEmpty() ? "" : (" • " + dt))
                                                + (bc.isEmpty() ? "" : (" • " + bc)));
                                        break;
                                    }
                                }
                            }
                        } else {
                            JSONObject raw = EspnRosterClient.getJson(
                                    "https://site.api.espn.com/apis/site/v2/sports/football/"
                                            + lg + "/teams/" + abbr.toLowerCase(Locale.US) + "/schedule");
                            JSONArray evs = raw.optJSONArray("events");
                            if (evs != null) {
                                for (int i = 0; i < evs.length(); i++) {
                                    JSONObject ev = evs.optJSONObject(i);
                                    if (ev == null) continue;
                                    JSONArray comps = ev.optJSONArray("competitions");
                                    JSONObject c0 = (comps != null && comps.length() > 0) ? comps.optJSONObject(0) : null;
                                    JSONObject st = c0 != null ? c0.optJSONObject("status") : null;
                                    JSONObject stType = st != null ? st.optJSONObject("type") : null;
                                    if (stType != null && stType.optBoolean("completed", false)) continue;
                                    String dt = formatWatchKickoffIso(ev.optString("date", ""));
                                    lines.add("★ " + ev.optString("shortName", abbr)
                                            + (dt.isEmpty() ? "" : (" • " + dt)));
                                    break;
                                }
                            }
                        }
                    } catch (Exception ignored) {
                    }
                }
                clockHandler.post(new Runnable() {
                    @Override
                    public void run() {
                        fetchingWatchNextKickoffs = false;
                        lastWatchNextKickoffFetchMs = System.currentTimeMillis();
                        watchNextKickoffLines.clear();
                        watchNextKickoffLines.addAll(lines);
                        if (activePage == PAGE_LIVE_SCORES && !isFinishing()) {
                            renderCurrentFace();
                        }
                    }
                });
            }
        }).start();
    }

    private static String formatWatchKickoffIso(String iso) {
        if (iso == null || iso.isEmpty()) return "";
        String[] pats = {"yyyy-MM-dd'T'HH:mm'Z'", "yyyy-MM-dd'T'HH:mm:ss'Z'"};
        for (String p : pats) {
            try {
                SimpleDateFormat sdf = new SimpleDateFormat(p, Locale.US);
                sdf.setTimeZone(TimeZone.getTimeZone("UTC"));
                Date d = sdf.parse(iso);
                if (d != null) {
                    return new SimpleDateFormat("EEE h:mm a", Locale.US).format(d);
                }
            } catch (Exception ignored) {
            }
        }
        return "";
    }

    private void evaluateWatchMyTeamsBuzz(List<EspnRosterClient.LiveScoreboardGame> games) {
        if (!isWatchAlertsEnabled() || games == null) return;
        Set<String> favs = loadWatchFavs();
        if (favs.isEmpty()) return;

        for (EspnRosterClient.LiveScoreboardGame g : games) {
            String k = g.league + ":" + g.eventId;
            boolean watched = favs.contains(g.league + ":" + g.awayAbbrev.toUpperCase(Locale.US))
                    || favs.contains(g.league + ":" + g.homeAbbrev.toUpperCase(Locale.US));
            int[] prev = watchSeenScores.get(k);
            watchSeenScores.put(k, new int[] {g.awayScore, g.homeScore, g.isRedZone ? 1 : 0});

            if (!watched || prev == null) continue;
            int aDiff = g.awayScore - prev[0];
            int hDiff = g.homeScore - prev[1];
            if (aDiff > 0 || hDiff > 0) {
                int pts = Math.max(aDiff, hDiff);
                String tag = pts >= 6 ? "TD!" : (pts == 3 ? "FG!" : "SCORE!");
                String team = aDiff > 0 ? g.awayAbbrev : g.homeAbbrev;
                latestWatchAlertBanner = tag + " " + team + " • "
                        + g.awayAbbrev + " " + g.awayScore + "-" + g.homeScore + " " + g.homeAbbrev;
                if (ambientAodActive) wakeFromWireframeAmbientAod();
                haptics.touchdownCelebration();
                toast(latestWatchAlertBanner);
            } else if (g.isRedZone && prev[2] == 0) {
                String off = "home".equals(g.possessionSide) ? g.homeAbbrev : g.awayAbbrev;
                latestWatchAlertBanner = "RED ZONE • " + off + " (" + g.awayAbbrev + " "
                        + g.awayScore + "-" + g.homeScore + " " + g.homeAbbrev + ")";
                if (ambientAodActive) wakeFromWireframeAmbientAod();
                haptics.countdownSecondPulse(2);
                toast(latestWatchAlertBanner);
            }
        }
    }

    private void refreshWatchLiveScores() {
        if (watchLiveLoading) return;
        watchLiveLoading = true;
        refreshWatchMyTeamsNextKickoffsAsync();
        watchEspnClient.fetchLiveScoreboard("all", new EspnRosterClient.LiveScoreboardCallback() {
            @Override
            public void onSuccess(List<EspnRosterClient.LiveScoreboardGame> games) {
                watchLiveLoading = false;
                watchLiveGames.clear();
                if (games != null) {
                    watchLiveGames.addAll(games);
                    evaluateWatchMyTeamsBuzz(games);
                }
                if (activePage == PAGE_LIVE_SCORES && !isFinishing()) {
                    renderCurrentFace();
                }
            }

            @Override
            public void onError(String message) {
                watchLiveLoading = false;
                if (activePage == PAGE_LIVE_SCORES && !isFinishing()) {
                    renderCurrentFace();
                }
            }
        });
    }

    private View buildLiveNflNcaaTickerFace() {
        if (watchLiveGames.isEmpty() && !watchLiveLoading) {
            refreshWatchLiveScores();
        } else if (!loadWatchFavs().isEmpty() && watchNextKickoffLines.isEmpty() && !fetchingWatchNextKickoffs) {
            refreshWatchMyTeamsNextKickoffsAsync();
        }

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL);

        LinearLayout topHdr = new LinearLayout(this);
        topHdr.setOrientation(LinearLayout.HORIZONTAL);
        topHdr.setGravity(Gravity.CENTER);
        TextView hdr = makeWatchText("LIVE", 10f, GOLD_BG, true);
        ProStudioUi.applyMicroLabel(hdr);
        topHdr.addView(hdr);
        topHdr.addView(spaceH(4));
        boolean buzzOn = isWatchAlertsEnabled();
        topHdr.addView(makeWatchPill(
                buzzOn ? "BUZZ" : "MUTE",
                buzzOn ? 0x3350E39A : 0xCC1B2430,
                buzzOn ? 0xFF50E39A : 0xFFB0BEC5,
                8.6f,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        haptics.buttonClick();
                        boolean on = toggleWatchAlertsEnabled();
                        toast(on ? "★ My Teams RedZone Buzz ON" : "★ My Teams Buzz Muted");
                        renderCurrentFace();
                    }
                }));
        topHdr.addView(spaceH(4));
        final boolean dvrOn = isWatchDvrShieldEnabled();
        topHdr.addView(makeWatchPill(
                dvrOn ? "DVR ON" : "DVR",
                dvrOn ? GOLD_BG : 0xCC1B2430,
                dvrOn ? GOLD_FG : 0xFFB0BEC5,
                8.6f,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        haptics.buttonClick();
                        boolean nowOn = toggleWatchDvrShield();
                        toast(nowOn ? "DVR Spoiler Shield ON (••-••)" : "DVR Shield OFF");
                        renderCurrentFace();
                    }
                }));
        col.addView(topHdr);
        col.addView(spaceV(4));

        if (!latestWatchAlertBanner.isEmpty() && !dvrOn) {
            TextView alertTv = makeWatchText(latestWatchAlertBanner, 9.5f, Color.WHITE, true);
            alertTv.setGravity(Gravity.CENTER);
            alertTv.setPadding(dp(8), dp(4), dp(8), dp(4));
            alertTv.setBackground(UiTheme.roundedShape(this, 0xCCFF3B4E, 999f, 0xFFFF8A96, 1f));
            col.addView(alertTv);
            col.addView(spaceV(4));
        }

        if (!watchNextKickoffLines.isEmpty()) {
            LinearLayout nkBox = new LinearLayout(this);
            nkBox.setOrientation(LinearLayout.VERTICAL);
            nkBox.setGravity(Gravity.CENTER_HORIZONTAL);
            nkBox.setPadding(dp(8), dp(5), dp(8), dp(5));
            nkBox.setBackground(UiTheme.roundedShape(this, 0x26FCC934, 14f, 0x66FCC934, 1f));
            nkBox.addView(makeWatchText("MY TEAMS NEXT KICKOFF", 8.5f, GOLD_BG, true));
            for (String ln : watchNextKickoffLines) {
                TextView tvLn = makeWatchText(ln, 9.5f, Color.WHITE, true);
                tvLn.setGravity(Gravity.CENTER);
                nkBox.addView(tvLn);
            }
            col.addView(nkBox, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            col.addView(spaceV(5));
        }

        LinearLayout filterRow = new LinearLayout(this);
        filterRow.setOrientation(LinearLayout.HORIZONTAL);
        filterRow.setGravity(Gravity.CENTER);

        String[][] filters = {
            {"all", "ALL"},
            {"favs", "★"},
            {"rz", "RZ"},
            {"nfl", "NFL"},
            {"college-football", "NCAA"}
        };
        for (int i = 0; i < filters.length; i++) {
            final String fKey = filters[i][0];
            boolean sel = fKey.equals(watchLiveLeagueFilter);
            if (i > 0) filterRow.addView(spaceH(2));
            filterRow.addView(makeWatchPill(
                    filters[i][1],
                    sel ? GOLD_BG : 0xCC1B2430,
                    sel ? GOLD_FG : Color.WHITE,
                    8.8f,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            haptics.buttonClick();
                            watchLiveLeagueFilter = fKey;
                            renderCurrentFace();
                        }
                    }));
        }
        filterRow.addView(spaceH(2));
        filterRow.addView(makeWatchPill("↻", 0xCC1B2430, GOLD_BG, 9.2f, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                haptics.buttonClick();
                lastWatchNextKickoffFetchMs = 0L;
                refreshWatchLiveScores();
                renderCurrentFace();
            }
        }));
        col.addView(filterRow);
        col.addView(spaceV(6));

        List<EspnRosterClient.LiveScoreboardGame> matching = new ArrayList<>();
        for (EspnRosterClient.LiveScoreboardGame g : watchLiveGames) {
            boolean fav = isWatchFavTeam(g.league, g.awayAbbrev)
                    || isWatchFavTeam(g.league, g.homeAbbrev);
            boolean isThriller = "in".equals(g.state)
                    && (g.isRedZone || (g.period >= 4 && Math.abs(g.awayScore - g.homeScore) <= 8));
            if ("favs".equals(watchLiveLeagueFilter) && !fav) continue;
            if ("rz".equals(watchLiveLeagueFilter) && !isThriller) continue;
            if (!"all".equals(watchLiveLeagueFilter)
                    && !"favs".equals(watchLiveLeagueFilter)
                    && !"rz".equals(watchLiveLeagueFilter)
                    && !watchLiveLeagueFilter.equals(g.league)) {
                continue;
            }
            matching.add(g);
        }

        if (matching.isEmpty()) {
            col.addView(makeWatchText(
                    watchLiveLoading
                            ? "Loading live scores..."
                            : ("favs".equals(watchLiveLeagueFilter)
                                    ? "Tap ★ on any game to track Next Kickoff & RedZone buzz"
                                    : ("rz".equals(watchLiveLeagueFilter)
                                            ? "No active Red-Zone or 4Q 1-Score games right now"
                                            : "No live games in filter")),
                    10.2f, 0xFFB0BEC5, false));
            return wrapInCircularScroll(col);
        }

        java.util.Collections.sort(
                matching,
                new java.util.Comparator<EspnRosterClient.LiveScoreboardGame>() {
                    @Override
                    public int compare(
                            EspnRosterClient.LiveScoreboardGame a,
                            EspnRosterClient.LiveScoreboardGame b) {
                        int la = "nfl".equals(a.league) ? 0 : 1;
                        int lb = "nfl".equals(b.league) ? 0 : 1;
                        return la - lb;
                    }
                });

        int limit = Math.min(24, matching.size());
        String lastWatchLg = "";
        for (int i = 0; i < limit; i++) {
            final EspnRosterClient.LiveScoreboardGame g = matching.get(i);
            if (!g.league.equals(lastWatchLg)) {
                lastWatchLg = g.league;
                if (i > 0) col.addView(spaceV(4));
                TextView lgHdr =
                        makeWatchText(
                                "nfl".equals(lastWatchLg)
                                        ? "NFL — PRO FOOTBALL"
                                        : "NCAA — COLLEGE FOOTBALL",
                                9.5f,
                                "nfl".equals(lastWatchLg) ? 0xFFC084FC : 0xFF60A5FA,
                                true);
                lgHdr.setGravity(Gravity.CENTER);
                col.addView(lgHdr);
                col.addView(spaceV(3));
            }
            final boolean fav = isWatchFavTeam(g.league, g.awayAbbrev)
                    || isWatchFavTeam(g.league, g.homeAbbrev);
            final boolean revealed = isWatchGameScoreRevealed(g.eventId);
            final boolean is4qClose =
                    "in".equals(g.state) && g.period >= 4 && Math.abs(g.awayScore - g.homeScore) <= 8;

            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setGravity(Gravity.CENTER_HORIZONTAL);
            card.setPadding(dp(9), dp(6), dp(9), dp(6));
            card.setBackground(UiTheme.roundedShape(
                    this,
                    (g.isRedZone || is4qClose) ? 0x38FF3B4E : 0xCC121A24,
                    16f,
                    (g.isRedZone || is4qClose) ? 0xCCFF3B4E : (fav ? GOLD_BG : 0x33FFFFFF),
                    1f));

            LinearLayout topRow = new LinearLayout(this);
            topRow.setOrientation(LinearLayout.HORIZONTAL);
            topRow.setGravity(Gravity.CENTER_VERTICAL);

            String topTag = (g.isRedZone ? "RED ZONE • " : (is4qClose ? "4Q THRILLER • " : ""))
                    + (g.statusDetail.isEmpty() ? g.league.toUpperCase(Locale.US) : g.statusDetail)
                    + (g.broadcast.isEmpty() ? "" : (" • " + g.broadcast));
            TextView stTv = makeWatchText(topTag, 9f, (g.isRedZone || is4qClose) ? 0xFFFF6E7F : GOLD_BG, true);
            ProStudioUi.applyMicroLabel(stTv);
            topRow.addView(stTv);
            topRow.addView(spaceH(5));

            TextView starBtn = makeWatchText("★", 12.5f, fav ? GOLD_BG : 0x55FFFFFF, true);
            starBtn.setPadding(dp(4), 0, dp(4), 0);
            starBtn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    haptics.buttonClick();
                    boolean nowFav = !fav;
                    if (nowFav) {
                        if (!isWatchFavTeam(g.league, g.awayAbbrev)) toggleWatchFavTeam(g.league, g.awayAbbrev);
                        if (!isWatchFavTeam(g.league, g.homeAbbrev)) toggleWatchFavTeam(g.league, g.homeAbbrev);
                        toast("★ Tracking " + g.awayAbbrev + "/" + g.homeAbbrev + " Next Kickoff & Buzz");
                    } else {
                        if (isWatchFavTeam(g.league, g.awayAbbrev)) toggleWatchFavTeam(g.league, g.awayAbbrev);
                        if (isWatchFavTeam(g.league, g.homeAbbrev)) toggleWatchFavTeam(g.league, g.homeAbbrev);
                        toast("Unpinned " + g.awayAbbrev + "/" + g.homeAbbrev);
                    }
                    refreshWatchMyTeamsNextKickoffsAsync();
                    renderCurrentFace();
                }
            });
            topRow.addView(starBtn);
            card.addView(topRow);
            card.addView(spaceV(3));

            LinearLayout scRow = new LinearLayout(this);
            scRow.setOrientation(LinearLayout.HORIZONTAL);
            scRow.setGravity(Gravity.CENTER_VERTICAL);

            ProStudioUi.TeamCrestView cAway = new ProStudioUi.TeamCrestView(this);
            cAway.bindTeam(g.awayAbbrev, parseWatchHex(g.awayColorHex, 0xFFD50A0A), g.awayLogoUrl, false);
            LinearLayout.LayoutParams aLp = new LinearLayout.LayoutParams(dp(20), dp(20));
            aLp.rightMargin = dp(5);
            scRow.addView(cAway, aLp);

            String lineTxt = "pre".equals(g.state)
                    ? (g.awayAbbrev + " @ " + g.homeAbbrev)
                    : (revealed
                            ? (g.awayAbbrev + " " + g.awayScore + " – " + g.homeScore + " " + g.homeAbbrev)
                            : (g.awayAbbrev + " •• – •• " + g.homeAbbrev));
            TextView scTv = makeWatchText(lineTxt, 14f, Color.WHITE, true);
            ProStudioUi.applyTabularDisplay(scTv, 0.02f);
            scRow.addView(scTv);

            ProStudioUi.TeamCrestView cHome = new ProStudioUi.TeamCrestView(this);
            cHome.bindTeam(g.homeAbbrev, parseWatchHex(g.homeColorHex, 0xFF0B4F9F), g.homeLogoUrl, false);
            LinearLayout.LayoutParams hLp = new LinearLayout.LayoutParams(dp(20), dp(20));
            hLp.leftMargin = dp(5);
            scRow.addView(cHome, hLp);

            card.addView(scRow);

            card.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    haptics.buttonClick();
                    showWatchLiveMatchupActionDialog(g);
                }
            });

            col.addView(card, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            col.addView(spaceV(5));
        }

        return wrapInCircularScroll(col);
    }

    private final java.util.Set<String> watchDvrRevealedIds = new java.util.HashSet<>();

    private boolean isWatchDvrShieldEnabled() {
        return getSharedPreferences("sideline_watch_v85_live", MODE_PRIVATE)
                .getBoolean("dvr_shield_on", false);
    }

    private boolean toggleWatchDvrShield() {
        SharedPreferences sp = getSharedPreferences("sideline_watch_v85_live", MODE_PRIVATE);
        boolean next = !sp.getBoolean("dvr_shield_on", false);
        sp.edit().putBoolean("dvr_shield_on", next).apply();
        if (!next) watchDvrRevealedIds.clear();
        return next;
    }

    private boolean isWatchGameScoreRevealed(String eventId) {
        if (!isWatchDvrShieldEnabled()) return true;
        return eventId != null && watchDvrRevealedIds.contains(eventId);
    }

    private void showWatchLiveMatchupActionDialog(final EspnRosterClient.LiveScoreboardGame g) {
        final Dialog dlg = new Dialog(this, android.R.style.Theme_DeviceDefault_NoActionBar);
        final LinearLayout col = makeCircularScrollColumn();
        final ScrollView sv = wrapInCircularScroll(col);

        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] = new Runnable() {
            @Override
            public void run() {
                col.removeAllViews();
                col.addView(makeWatchPill("‹ Back", 0xCC1E2730, Color.WHITE, 10f, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        dlg.dismiss();
                    }
                }));
                col.addView(spaceV(4));

                boolean rev = isWatchGameScoreRevealed(g.eventId);
                String title = "pre".equals(g.state)
                        ? (g.awayAbbrev + " @ " + g.homeAbbrev)
                        : (rev
                                ? (g.awayAbbrev + " " + g.awayScore + " - " + g.homeScore + " " + g.homeAbbrev)
                                : (g.awayAbbrev + " •• - •• " + g.homeAbbrev));
                TextView tvT = makeWatchText(title, 12.2f, GOLD_BG, true);
                tvT.setGravity(Gravity.CENTER);
                col.addView(tvT);

                String meta = g.statusDetail
                        + (g.broadcast.isEmpty() ? "" : (" • " + g.broadcast))
                        + (g.venueName.isEmpty() ? "" : ("\n" + g.venueName));
                TextView tvM = makeWatchText(meta, 9.2f, 0xFFCBD5E1, false);
                tvM.setGravity(Gravity.CENTER);
                col.addView(tvM);
                col.addView(spaceV(4));

                if (rev && !"pre".equals(g.state) && g.awayLinescores != null && !g.awayLinescores.isEmpty()) {
                    StringBuilder ls = new StringBuilder();
                    ls.append(g.awayAbbrev).append(": ");
                    for (int q = 0; q < g.awayLinescores.size(); q++) {
                        if (q > 0) ls.append(" | ");
                        ls.append(g.awayLinescores.get(q));
                    }
                    ls.append("\n").append(g.homeAbbrev).append(": ");
                    for (int q = 0; q < g.homeLinescores.size(); q++) {
                        if (q > 0) ls.append(" | ");
                        ls.append(g.homeLinescores.get(q));
                    }
                    TextView tvLs = makeWatchText(ls.toString(), 9.4f, 0xFF50E39A, true);
                    tvLs.setGravity(Gravity.CENTER);
                    col.addView(tvLs);
                    col.addView(spaceV(4));
                }

                if (isWatchDvrShieldEnabled() && !"pre".equals(g.state)) {
                    col.addView(makeWatchPill(
                            rev ? "Hide Score (••-••)" : "Reveal Score & Linescore",
                            0xCC241F10,
                            GOLD_BG,
                            9.8f,
                            new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    if (watchDvrRevealedIds.contains(g.eventId)) {
                                        watchDvrRevealedIds.remove(g.eventId);
                                    } else {
                                        watchDvrRevealedIds.add(g.eventId);
                                    }
                                    haptics.buttonClick();
                                    renderCurrentFace();
                                    rebuild[0].run();
                                }
                            }));
                    col.addView(spaceV(4));
                }

                col.addView(makeWatchPill(
                        "Load 0–0 Kickoff to Scorekeeper",
                        0xCC162838,
                        0xFF38BDF8,
                        9.8f,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                dlg.dismiss();
                                applyWatchEspnMatchup(g, false);
                            }
                        }));
                col.addView(spaceV(4));

                col.addView(makeWatchPill(
                        "Mirror Live Score to Scorekeeper",
                        GOLD_BG,
                        GOLD_FG,
                        9.8f,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                dlg.dismiss();
                                applyWatchEspnMatchup(g, true);
                            }
                        }));
            }
        };
        rebuild[0].run();
        dlg.setContentView(sv);
        dlg.show();
    }

    private void applyWatchEspnMatchup(EspnRosterClient.LiveScoreboardGame g, boolean mirrorLive) {
        pushWatchUndo();
        gameClockRunning = false;
        playClockRunning = false;
        clockHandler.removeCallbacks(gameClockTick);
        clockHandler.removeCallbacks(playClockTick);
        game.levelId = g.ruleLevelId;
        resetPlayClockForLevel(FootballRulesEngine.getLevelById(game.levelId));
        game.title = g.shortTitle;
        game.awayName = g.awayName;
        game.awayColorHex = g.awayColorHex;
        game.awayLogoUrl = g.awayLogoUrl;
        game.homeName = g.homeName;
        game.homeColorHex = g.homeColorHex;
        game.homeLogoUrl = g.homeLogoUrl;
        if (mirrorLive) {
            game.awayScore = g.awayScore;
            game.homeScore = g.homeScore;
            game.period = Math.max(1, g.period);
            game.clockSeconds = g.clockSeconds > 0 ? g.clockSeconds : 900;
            game.possession = g.possessionSide;
            game.down = g.down;
            game.yardsToGo = g.yardsToGo;
            game.ballOn = g.ballOn100;
            highlightedSide = g.possessionSide;
        } else {
            game.awayScore = 0;
            game.homeScore = 0;
            game.period = 1;
            game.clockSeconds = 900;
            game.down = 1;
            game.yardsToGo = 10;
            game.ballOn = 25;
        }
        persistAndSync();
        haptics.touchdownCelebration();
        activePage = PAGE_SCOREBUG;
        toast((mirrorLive ? "Mirrored " : "Loaded 0-0 ") + g.awayAbbrev + " @ " + g.homeAbbrev);
        renderCurrentFace();
    }

    private static int parseWatchHex(String raw, int fallback) {
        if (raw == null) return fallback;
        String c = raw.replace("#", "").trim();
        if (c.length() == 6) {
            try {
                return Color.parseColor("#" + c);
            } catch (Exception ignored) {
            }
        }
        return fallback;
    }

    private View spaceV(int dpVal) {
        View v = new View(this);
        v.setLayoutParams(new LinearLayout.LayoutParams(1, dp(dpVal)));
        return v;
    }

    private View spaceH(int dpVal) {
        View v = new View(this);
        v.setLayoutParams(new LinearLayout.LayoutParams(dp(dpVal), 1));
        return v;
    }

    private int dp(float val) {
        return UiTheme.dp(this, val);
    }

    // =========================================================================
    // V6.0 GLANCEABLE GAMEDAY TILE CARD & DUAL-WRIST REFEREE CREW SYNC
    // =========================================================================
    private static final String WATCH_V6_PREFS = "sideline_watch_v6_crew";
    private static final String KEY_W_REF_PIN = "watch_ref_crew_pin";
    private static final String KEY_W_REF_ON = "watch_ref_crew_enabled";
    private static final String KEY_W_REF_ROLE = "watch_ref_crew_role";
    private static final String WATCH_REF_API =
            "https://sideline-family.cloud.run/api/ref-crew-sync";
    private int lastWatchRefSignalSeq = -1;
    private String lastWatchRefBanner = "Crew Idle";

    private boolean isWatchRefCrewEnabled() {
        return getSharedPreferences(WATCH_V6_PREFS, MODE_PRIVATE)
                .getBoolean(KEY_W_REF_ON, false);
    }

    private String getWatchRefCrewPin() {
        SharedPreferences sp = getSharedPreferences(WATCH_V6_PREFS, MODE_PRIVATE);
        String p = sp.getString(KEY_W_REF_PIN, "");
        if (p == null || p.length() != 6) {
            p = String.format(Locale.US, "%06d", 100000 + new java.util.Random().nextInt(900000));
            sp.edit().putString(KEY_W_REF_PIN, p).apply();
        }
        return p;
    }

    private String getWatchRefCrewRole() {
        return getSharedPreferences(WATCH_V6_PREFS, MODE_PRIVATE)
                .getString(KEY_W_REF_ROLE, "Head Ref");
    }

    private final Runnable watchRefCrewPollTick =
            new Runnable() {
                @Override
                public void run() {
                    if (isFinishing() || !isWatchRefCrewEnabled()) return;
                    final String pin = getWatchRefCrewPin();
                    new Thread(
                                    new Runnable() {
                                        @Override
                                        public void run() {
                                            try {
                                                java.net.HttpURLConnection conn =
                                                        (java.net.HttpURLConnection)
                                                                new java.net.URL(
                                                                                WATCH_REF_API
                                                                                        + "?pin="
                                                                                        + pin)
                                                                        .openConnection();
                                                conn.setConnectTimeout(5000);
                                                conn.setReadTimeout(5500);
                                                conn.setRequestMethod("GET");
                                                int code = conn.getResponseCode();
                                                if (code >= 200 && code < 300) {
                                                    java.io.BufferedReader br =
                                                            new java.io.BufferedReader(
                                                                    new java.io.InputStreamReader(
                                                                            conn.getInputStream(),
                                                                            java.nio.charset
                                                                                    .StandardCharsets
                                                                                    .UTF_8));
                                                    StringBuilder sb = new StringBuilder();
                                                    String line;
                                                    while ((line = br.readLine()) != null) {
                                                        sb.append(line);
                                                    }
                                                    br.close();
                                                    JSONObject root =
                                                            new JSONObject(sb.toString());
                                                    final JSONObject room =
                                                            root.optJSONObject("room");
                                                    if (room != null) {
                                                        clockHandler.post(
                                                                new Runnable() {
                                                                    @Override
                                                                    public void run() {
                                                                        applyIncomingWatchRefRoom(
                                                                                room);
                                                                    }
                                                                });
                                                    }
                                                }
                                            } catch (Exception ignored) {
                                            }
                                        }
                                    },
                                    "watch4-ref-crew-poll")
                            .start();
                    clockHandler.postDelayed(this, 4000L);
                }
            };

    private void applyIncomingWatchRefRoom(JSONObject room) {
        int seq = room.optInt("signalSeq", 0);
        String sig = room.optString("lastSignal", "");
        String by = room.optString("lastSignalBy", "Crew");
        if (lastWatchRefSignalSeq >= 0 && seq > lastWatchRefSignalSeq && !sig.isEmpty()) {
            if (sig.contains("2:00")) {
                haptics.twoMinuteWarningAlert();
            } else if (sig.contains("FLAG")) {
                haptics.expiredHorn();
            } else {
                haptics.refereeWhistle();
            }
            lastWatchRefBanner = sig + " (" + by + ")";
            toast("🚨 " + lastWatchRefBanner);
        }
        lastWatchRefSignalSeq = seq;
    }

    private void pushWatchRefCrewSignalAsync(final String signal, final int playClockSec) {
        final String pin = getWatchRefCrewPin();
        final String role = getWatchRefCrewRole();
        new Thread(
                        new Runnable() {
                            @Override
                            public void run() {
                                try {
                                    JSONObject body = new JSONObject();
                                    body.put("pin", pin);
                                    body.put("officialRole", role + " (Watch 4)");
                                    body.put("awayName", game.awayName);
                                    body.put("homeName", game.homeName);
                                    body.put("awayScore", game.awayScore);
                                    body.put("homeScore", game.homeScore);
                                    body.put("period", game.period);
                                    body.put("clockSeconds", game.clockSeconds);
                                    if (playClockSec > 0) {
                                        body.put("playClockSeconds", playClockSec);
                                    }
                                    body.put("down", game.down);
                                    body.put("yardsToGo", game.yardsToGo);
                                    body.put("ballOn", game.ballOn);
                                    body.put("possession", game.possession);
                                    if (signal != null && !signal.isEmpty()) {
                                        body.put("signal", signal);
                                    }

                                    java.net.HttpURLConnection conn =
                                            (java.net.HttpURLConnection)
                                                    new java.net.URL(WATCH_REF_API)
                                                            .openConnection();
                                    conn.setConnectTimeout(5500);
                                    conn.setReadTimeout(6000);
                                    conn.setRequestMethod("POST");
                                    conn.setDoOutput(true);
                                    conn.setRequestProperty(
                                            "Content-Type", "application/json; charset=UTF-8");
                                    byte[] payload =
                                            body.toString()
                                                    .getBytes(
                                                            java.nio.charset.StandardCharsets
                                                                    .UTF_8);
                                    java.io.OutputStream os = conn.getOutputStream();
                                    os.write(payload);
                                    os.flush();
                                    os.close();
                                    final int code = conn.getResponseCode();
                                    clockHandler.post(
                                            new Runnable() {
                                                @Override
                                                public void run() {
                                                    if (code >= 200 && code < 300) {
                                                        toast(
                                                                signal != null && !signal.isEmpty()
                                                                        ? ("Sent: " + signal)
                                                                        : ("Crew PIN "
                                                                                + pin
                                                                                + " synced"));
                                                    } else {
                                                        toast("Offline — check Watch Wi-Fi/LTE");
                                                    }
                                                }
                                            });
                                } catch (Exception e) {
                                    clockHandler.post(
                                            new Runnable() {
                                                @Override
                                                public void run() {
                                                    toast("Crew offline — retry on Wi-Fi/LTE");
                                                }
                                            });
                                }
                            }
                        },
                        "watch4-ref-crew-push")
                .start();
    }

    private void showWatchGamedayQuickTileDialog() {
        final Dialog dlg = new Dialog(this, android.R.style.Theme_DeviceDefault_NoActionBar);
        LinearLayout col = makeCircularScrollColumn();

        col.addView(
                makeWatchPill(
                        "‹ Close Quick-Tile",
                        0xCC1E2730,
                        Color.WHITE,
                        10f,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                dlg.dismiss();
                            }
                        }));
        col.addView(spaceV(4));

        TextView hdr = makeWatchText("GAMEDAY GLANCE TILE", 10.5f, GOLD_BG, true);
        hdr.setGravity(Gravity.CENTER);
        col.addView(hdr);
        col.addView(spaceV(3));

        LinearLayout tile = new LinearLayout(this);
        tile.setOrientation(LinearLayout.VERTICAL);
        tile.setGravity(Gravity.CENTER_HORIZONTAL);
        tile.setPadding(dp(10), dp(8), dp(10), dp(8));
        tile.setBackground(UiTheme.roundedShape(this, 0xE6101822, 15f, GOLD_BG, 1.3f));

        TextView scoreTv =
                makeWatchText(
                        game.awayName.toUpperCase(Locale.US)
                                + " "
                                + game.awayScore
                                + "  —  "
                                + game.homeScore
                                + " "
                                + game.homeName.toUpperCase(Locale.US),
                        12.5f,
                        Color.WHITE,
                        true);
        ProStudioUi.applyTabularDisplay(scoreTv, 0.02f);
        scoreTv.setGravity(Gravity.CENTER);
        tile.addView(scoreTv);

        String dd =
                game.getPeriodShortLabel(game.period)
                        + " "
                        + GameState.formatClock(game.clockSeconds)
                        + "  •  "
                        + game.down
                        + (game.down == 1
                                ? "st"
                                : game.down == 2 ? "nd" : game.down == 3 ? "rd" : "th")
                        + " & "
                        + game.yardsToGo;
        TextView sitTv = makeWatchText(dd, 10.5f, 0xFF50E39A, true);
        sitTv.setGravity(Gravity.CENTER);
        tile.addView(sitTv);

        String h2Team =
                "away".equals(game.getSecondHalfReceiver()) ? game.awayName : game.homeName;
        TextView metaTv =
                makeWatchText(
                        "TOs: "
                                + game.awayTimeouts
                                + "-"
                                + game.homeTimeouts
                                + "  •  2H Ball: "
                                + h2Team,
                        9.5f,
                        0xFFB8C7D9,
                        false);
        metaTv.setGravity(Gravity.CENTER);
        tile.addView(metaTv);
        col.addView(tile);
        col.addView(spaceV(5));

        col.addView(
                makeWatchPill(
                        "Giant 1•2•3•4 Down-Box Mode",
                        0xCC122D22,
                        0xFF50E39A,
                        10.5f,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                dlg.dismiss();
                                showWatchGiantDownBoxDialog();
                            }
                        }));
        col.addView(spaceV(4));

        col.addView(
                makeWatchPill(
                        "Crown Penalty Spot & Half-Dist",
                        0xCC262010,
                        GOLD_BG,
                        10.5f,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                dlg.dismiss();
                                showWatchCrownPenaltySpotCalcDialog();
                            }
                        }));
        col.addView(spaceV(4));

        col.addView(
                makeWatchPill(
                        "⚡ 4-Qtr Marathon Battery Saver",
                        0xCC11281E,
                        0xFF50E39A,
                        10.5f,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                dlg.dismiss();
                                showWatchMarathonBatterySaverDialog();
                            }
                        }));
        col.addView(spaceV(4));

        col.addView(
                makeWatchPill(
                        "Practice Roll-Call & RTP Holds",
                        0xCC162B24,
                        0xFF50E39A,
                        10.5f,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                dlg.dismiss();
                                showWatchTeamOpsAndMedicalDialog();
                            }
                        }));
        col.addView(spaceV(4));

        col.addView(
                makeWatchPill(
                        "Position Unit Logger (OL/DL/K)",
                        0xCC152736,
                        0xFF38BDF8,
                        10.5f,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                dlg.dismiss();
                                showWatchPositionUnitQuickLogDialog();
                            }
                        }));
        col.addView(spaceV(4));

        col.addView(
                makeWatchPill(
                        "Dual-Wrist Ref Crew Sync",
                        GOLD_BG,
                        GOLD_FG,
                        10.5f,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                dlg.dismiss();
                                showWatchRefereeCrewSyncDialog();
                            }
                        }));
        col.addView(spaceV(4));

        col.addView(
                makeWatchPill(
                        "4th-Down Coach Call",
                        0xCC182636,
                        0xFF38BDF8,
                        10.5f,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                dlg.dismiss();
                                showWatchFourthDownCoachDialog();
                            }
                        }));
        col.addView(spaceV(4));

        col.addView(
                makeWatchPill(
                        "Kneel & 2-Min Math",
                        0xCC182622,
                        0xFF50E39A,
                        10.5f,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                dlg.dismiss();
                                showWatchKneelAndTwoMinDialog();
                            }
                        }));
        col.addView(spaceV(4));

        col.addView(
                makeWatchPill(
                        "Chain-Gang Clip Helper",
                        0xCC221E10,
                        GOLD_BG,
                        10.5f,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                dlg.dismiss();
                                showWatchChainGangClipDialog();
                            }
                        }));
        col.addView(spaceV(4));

        col.addView(
                makeWatchPill(
                        "⚡ 30-Min Lightning Delay",
                        0xCC3B161E,
                        0xFFFF5C6C,
                        10.5f,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                dlg.dismiss();
                                showWatchLightningDelayDialog();
                            }
                        }));
        col.addView(spaceV(4));

        col.addView(
                makeWatchPill(
                        "QB Pocket Stopwatch",
                        0xCC142536,
                        0xFF38BDF8,
                        10.5f,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                dlg.dismiss();
                                showWatchQbPocketStopwatchDialog();
                            }
                        }));
        col.addView(spaceV(4));

        col.addView(
                makeWatchPill(
                        "Mercy Clock & -10s Runoff",
                        0xCC241F10,
                        GOLD_BG,
                        10.5f,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                dlg.dismiss();
                                showWatchMercyAndRunoffDialog();
                            }
                        }));
        col.addView(spaceV(4));

        col.addView(
                makeWatchPill(
                        "AED & 911 Gate Card",
                        0xCC3B141C,
                        0xFFFF5C6C,
                        10.5f,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                dlg.dismiss();
                                showWatchEmergencyAedCardDialog();
                            }
                        }));

        ScrollView sv = wrapInCircularScroll(col);
        sv.setBackgroundColor(Color.BLACK);
        dlg.setContentView(sv);
        dlg.show();
    }

    private void showWatchRefereeCrewSyncDialog() {
        final Dialog dlg = new Dialog(this, android.R.style.Theme_DeviceDefault_NoActionBar);
        final LinearLayout col = makeCircularScrollColumn();
        final ScrollView sv = wrapInCircularScroll(col);
        sv.setBackgroundColor(Color.BLACK);

        final Runnable rebuild =
                new Runnable() {
                    @Override
                    public void run() {
                        col.removeAllViews();
                        col.addView(
                                makeWatchPill(
                                        "‹ Back",
                                        0xCC1E2730,
                                        Color.WHITE,
                                        10f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                dlg.dismiss();
                                                renderCurrentFace();
                                            }
                                        }));
                        col.addView(spaceV(4));

                        final String pin = getWatchRefCrewPin();
                        final boolean on = isWatchRefCrewEnabled();
                        final String role = getWatchRefCrewRole();

                        TextView tvPin =
                                makeWatchText("REF CREW PIN: " + pin, 12f, GOLD_BG, true);
                        ProStudioUi.applyTabularDisplay(tvPin, 0.03f);
                        tvPin.setGravity(Gravity.CENTER);
                        col.addView(tvPin);

                        TextView tvRole =
                                makeWatchText(
                                        "Role: " + role + " • " + lastWatchRefBanner,
                                        9.5f,
                                        0xFFB8C7D9,
                                        false);
                        tvRole.setGravity(Gravity.CENTER);
                        col.addView(tvRole);
                        col.addView(spaceV(4));

                        final Runnable self = this;
                        col.addView(
                                makeWatchPill(
                                        on ? "Crew Live Poll: ON" : "Enable Crew Live Poll",
                                        on ? 0xFF1F6E43 : GOLD_BG,
                                        on ? Color.WHITE : GOLD_FG,
                                        10.5f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                boolean next = !isWatchRefCrewEnabled();
                                                getSharedPreferences(WATCH_V6_PREFS, MODE_PRIVATE)
                                                        .edit()
                                                        .putBoolean(KEY_W_REF_ON, next)
                                                        .apply();
                                                haptics.buttonClick();
                                                clockHandler.removeCallbacks(watchRefCrewPollTick);
                                                if (next) {
                                                    pushWatchRefCrewSignalAsync("", 40);
                                                    clockHandler.postDelayed(
                                                            watchRefCrewPollTick, 1200L);
                                                }
                                                self.run();
                                            }
                                        }));
                        col.addView(spaceV(4));

                        col.addView(
                                makeWatchPill(
                                        "Enter 6-Digit Crew PIN",
                                        0xCC1B2838,
                                        0xFF38BDF8,
                                        10.5f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                showWatchRefCrewPinPad(self);
                                            }
                                        }));
                        col.addView(spaceV(4));

                        final String[] roles = {"Head Ref", "Back Judge", "Line Judge", "Umpire"};
                        col.addView(
                                makeWatchPill(
                                        "Cycle Official Role (" + role + ")",
                                        0xCC18222E,
                                        Color.WHITE,
                                        10f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                int nextIdx = 0;
                                                for (int i = 0; i < roles.length; i++) {
                                                    if (roles[i].equals(role)) {
                                                        nextIdx = (i + 1) % roles.length;
                                                        break;
                                                    }
                                                }
                                                getSharedPreferences(WATCH_V6_PREFS, MODE_PRIVATE)
                                                        .edit()
                                                        .putString(KEY_W_REF_ROLE, roles[nextIdx])
                                                        .apply();
                                                haptics.buttonClick();
                                                self.run();
                                            }
                                        }));
                        col.addView(spaceV(5));

                        // Instant Wrist Crew Haptic Signal Buttons
                        col.addView(
                                makeWatchPill(
                                        "🚨 BUZZ CREW: FLAG THROWN",
                                        0xFFD93848,
                                        Color.WHITE,
                                        10.5f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                haptics.expiredHorn();
                                                pushWatchRefCrewSignalAsync("FLAG THROWN", 0);
                                            }
                                        }));
                        col.addView(spaceV(4));

                        col.addView(
                                makeWatchPill(
                                        "DEAD-BALL WHISTLE",
                                        0xCC1F2D3D,
                                        GOLD_BG,
                                        10.5f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                haptics.refereeWhistle();
                                                pushWatchRefCrewSignalAsync(
                                                        "DEAD-BALL WHISTLE", 0);
                                            }
                                        }));
                        col.addView(spaceV(4));

                        LinearLayout pcRow = new LinearLayout(WatchMainActivity.this);
                        pcRow.setOrientation(LinearLayout.HORIZONTAL);
                        TextView b40 =
                                makeWatchPill(
                                        "40s Ready",
                                        0xCC162B22,
                                        0xFF50E39A,
                                        10f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                haptics.buttonClick();
                                                pushWatchRefCrewSignalAsync("40S PLAY CLOCK", 40);
                                            }
                                        });
                        b40.setLayoutParams(
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        TextView b25 =
                                makeWatchPill(
                                        "25s Ready",
                                        0xCC182636,
                                        0xFF38BDF8,
                                        10f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                haptics.buttonClick();
                                                pushWatchRefCrewSignalAsync("25S READY", 25);
                                            }
                                        });
                        b25.setLayoutParams(
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        pcRow.addView(b40);
                        pcRow.addView(spaceH(4));
                        pcRow.addView(b25);
                        col.addView(pcRow);
                    }
                };
        rebuild.run();
        dlg.setContentView(sv);
        dlg.show();
    }

    private void showWatchRefCrewPinPad(final Runnable onSaved) {
        final Dialog padDlg = new Dialog(this, android.R.style.Theme_DeviceDefault_NoActionBar);
        LinearLayout col = makeCircularScrollColumn();
        final StringBuilder buf = new StringBuilder();
        final TextView tvDigits = makeWatchText("_ _ _ _ _ _", 15f, GOLD_BG, true);
        tvDigits.setGravity(Gravity.CENTER);
        col.addView(makeWatchText("ENTER 6-DIGIT REF PIN", 10f, 0xFFB8C7D9, true));
        col.addView(spaceV(3));
        col.addView(tvDigits);
        col.addView(spaceV(4));

        for (int r = 0; r < 3; r++) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            for (int c = 1; c <= 3; c++) {
                final String d = String.valueOf(r * 3 + c);
                TextView btn =
                        makeWatchPill(
                                d,
                                0xCC1A2430,
                                Color.WHITE,
                                12f,
                                new View.OnClickListener() {
                                    @Override
                                    public void onClick(View v) {
                                        if (buf.length() < 6) {
                                            buf.append(d);
                                            haptics.buttonClick();
                                            tvDigits.setText(buf.toString());
                                        }
                                    }
                                });
                btn.setLayoutParams(
                        new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                row.addView(btn);
                if (c < 3) row.addView(spaceH(3));
            }
            col.addView(row);
            col.addView(spaceV(3));
        }

        LinearLayout bot = new LinearLayout(this);
        bot.setOrientation(LinearLayout.HORIZONTAL);
        TextView clr =
                makeWatchPill(
                        "CLR",
                        0xCC2A1A20,
                        0xFFFF5C6C,
                        10.5f,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                buf.setLength(0);
                                tvDigits.setText("_ _ _ _ _ _");
                            }
                        });
        clr.setLayoutParams(
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView zero =
                makeWatchPill(
                        "0",
                        0xCC1A2430,
                        Color.WHITE,
                        12f,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                if (buf.length() < 6) {
                                    buf.append("0");
                                    haptics.buttonClick();
                                    tvDigits.setText(buf.toString());
                                }
                            }
                        });
        zero.setLayoutParams(
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView ok =
                makeWatchPill(
                        "LINK",
                        GOLD_BG,
                        GOLD_FG,
                        10.5f,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                if (buf.length() == 6) {
                                    getSharedPreferences(WATCH_V6_PREFS, MODE_PRIVATE)
                                            .edit()
                                            .putString(KEY_W_REF_PIN, buf.toString())
                                            .putBoolean(KEY_W_REF_ON, true)
                                            .apply();
                                    clockHandler.removeCallbacks(watchRefCrewPollTick);
                                    clockHandler.postDelayed(watchRefCrewPollTick, 800L);
                                    padDlg.dismiss();
                                    if (onSaved != null) onSaved.run();
                                } else {
                                    toast("Enter 6 digits");
                                }
                            }
                        });
        ok.setLayoutParams(
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        bot.addView(clr);
        bot.addView(spaceH(3));
        bot.addView(zero);
        bot.addView(spaceH(3));
        bot.addView(ok);
        col.addView(bot);

        ScrollView sv = wrapInCircularScroll(col);
        sv.setBackgroundColor(Color.BLACK);
        padDlg.setContentView(sv);
        padDlg.show();
    }

    // =========================================================================
    // V7.0 PIXEL WATCH 4 SILENT HUDDLE PLAY-CALLER RECEIVER (/api/wrist-playcall)
    // =========================================================================
    private static final String KEY_W_HUD_PIN = "watch_huddle_playcall_pin";
    private static final String KEY_W_HUD_ON = "watch_huddle_playcall_on";
    private static final String WATCH_HUDDLE_API =
            "https://sideline-family.cloud.run/api/wrist-playcall";
    private int lastWatchHuddleSeq = -1;
    private String lastHuddleCode = "—";
    private String lastHuddleWord = "WAITING FOR COACH";
    private String lastHuddleColor = "GOLD";
    private String lastHuddlePlay = "Enter 6-digit Huddle PIN from Coach Phone";
    private String lastHuddleForm = "";

    private boolean isWatchHuddlePlaycallEnabled() {
        return getSharedPreferences(WATCH_V6_PREFS, MODE_PRIVATE)
                .getBoolean(KEY_W_HUD_ON, false);
    }

    private String getWatchHuddlePin() {
        SharedPreferences sp = getSharedPreferences(WATCH_V6_PREFS, MODE_PRIVATE);
        String p = sp.getString(KEY_W_HUD_PIN, "");
        if (p == null || p.length() != 6) {
            p = String.format(Locale.US, "%06d", 100000 + new java.util.Random().nextInt(900000));
            sp.edit().putString(KEY_W_HUD_PIN, p).apply();
        }
        return p;
    }

    private int resolveHuddleAccent(String colorName) {
        if ("SKY".equalsIgnoreCase(colorName)) return 0xFF38BDF8;
        if ("TURF".equalsIgnoreCase(colorName)) return 0xFF50E39A;
        if ("CRIMSON".equalsIgnoreCase(colorName)) return 0xFFFF5C6C;
        return GOLD_BG;
    }

    private final Runnable watchHuddlePlaycallPollTick =
            new Runnable() {
                @Override
                public void run() {
                    if (isFinishing() || !isWatchHuddlePlaycallEnabled()) return;
                    final String pin = getWatchHuddlePin();
                    new Thread(
                                    new Runnable() {
                                        @Override
                                        public void run() {
                                            try {
                                                java.net.HttpURLConnection conn =
                                                        (java.net.HttpURLConnection)
                                                                new java.net.URL(
                                                                                WATCH_HUDDLE_API
                                                                                        + "?pin="
                                                                                        + pin)
                                                                        .openConnection();
                                                conn.setConnectTimeout(5000);
                                                conn.setReadTimeout(5500);
                                                conn.setRequestMethod("GET");
                                                if (conn.getResponseCode() == 200) {
                                                    java.io.BufferedReader br =
                                                            new java.io.BufferedReader(
                                                                    new java.io.InputStreamReader(
                                                                            conn.getInputStream(),
                                                                            java.nio.charset
                                                                                    .StandardCharsets
                                                                                    .UTF_8));
                                                    StringBuilder sb = new StringBuilder();
                                                    String line;
                                                    while ((line = br.readLine()) != null) {
                                                        sb.append(line);
                                                    }
                                                    br.close();
                                                    JSONObject root =
                                                            new JSONObject(sb.toString());
                                                    final JSONObject room =
                                                            root.optJSONObject("room");
                                                    if (room != null) {
                                                        clockHandler.post(
                                                                new Runnable() {
                                                                    @Override
                                                                    public void run() {
                                                                        applyIncomingHuddleCall(
                                                                                room);
                                                                    }
                                                                });
                                                    }
                                                }
                                            } catch (Exception ignored) {
                                            }
                                        }
                                    },
                                    "watch4-huddle-playcall-poll")
                            .start();
                    clockHandler.postDelayed(this, 3500L);
                }
            };

    private void applyIncomingHuddleCall(JSONObject room) {
        int seq = room.optInt("seq", 0);
        JSONObject call = room.optJSONObject("currentCall");
        if (call == null) return;

        lastHuddleCode = call.optString("code", "101");
        lastHuddleWord = call.optString("word", "HUDDLE");
        lastHuddleColor = call.optString("color", "GOLD");
        lastHuddlePlay = call.optString("playName", "Play Call");
        lastHuddleForm = call.optString("formation", "");

        if (lastWatchHuddleSeq >= 0 && seq > lastWatchHuddleSeq) {
            // Discreet silent wrist double-pulse (zero audible whistle!)
            haptics.buttonClick();
            clockHandler.postDelayed(
                    new Runnable() {
                        @Override
                        public void run() {
                            haptics.buttonClick();
                        }
                    },
                    150L);
            toast("📋 #" + lastHuddleCode + " " + lastHuddleWord + " • " + lastHuddlePlay);
        }
        lastWatchHuddleSeq = seq;
    }

    private void showWatchSilentPlayCallerDialog() {
        final Dialog dlg = new Dialog(this, android.R.style.Theme_DeviceDefault_NoActionBar);
        final LinearLayout col = makeCircularScrollColumn();
        final ScrollView sv = wrapInCircularScroll(col);
        sv.setBackgroundColor(Color.BLACK);

        final Runnable rebuild =
                new Runnable() {
                    @Override
                    public void run() {
                        col.removeAllViews();
                        col.addView(
                                makeWatchPill(
                                        "‹ Back",
                                        0xCC1E2730,
                                        Color.WHITE,
                                        10f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                dlg.dismiss();
                                                renderCurrentFace();
                                            }
                                        }));
                        col.addView(spaceV(4));

                        String pin = getWatchHuddlePin();
                        boolean on = isWatchHuddlePlaycallEnabled();
                        int accent = resolveHuddleAccent(lastHuddleColor);

                        TextView tvPin =
                                makeWatchText("HUDDLE PIN: " + pin, 11.5f, GOLD_BG, true);
                        ProStudioUi.applyTabularDisplay(tvPin, 0.03f);
                        tvPin.setGravity(Gravity.CENTER);
                        col.addView(tvPin);
                        col.addView(spaceV(3));

                        // Circular Actua AMOLED Wristband Play Card
                        LinearLayout card = new LinearLayout(WatchMainActivity.this);
                        card.setOrientation(LinearLayout.VERTICAL);
                        card.setGravity(Gravity.CENTER);
                        card.setPadding(dp(10), dp(9), dp(10), dp(9));
                        card.setBackground(
                                UiTheme.roundedShape(
                                        WatchMainActivity.this, 0xE60E1620, 16f, accent, 1.8f));

                        TextView tvCode =
                                makeWatchText(
                                        "#" + lastHuddleCode + " • " + lastHuddleWord,
                                        14f,
                                        accent,
                                        true);
                        tvCode.setGravity(Gravity.CENTER);
                        card.addView(tvCode);

                        if (!lastHuddleForm.isEmpty()) {
                            TextView tvFm =
                                    makeWatchText(lastHuddleForm, 9.5f, 0xFFB8C7D9, true);
                            tvFm.setGravity(Gravity.CENTER);
                            card.addView(tvFm);
                        }

                        TextView tvPl = makeWatchText(lastHuddlePlay, 11f, Color.WHITE, true);
                        tvPl.setGravity(Gravity.CENTER);
                        card.addView(tvPl);
                        col.addView(card);
                        col.addView(spaceV(5));

                        final Runnable self = this;
                        col.addView(
                                makeWatchPill(
                                        on ? "Silent Receiver: ON" : "Enable Silent Receiver",
                                        on ? 0xFF1F6E43 : GOLD_BG,
                                        on ? Color.WHITE : GOLD_FG,
                                        10.5f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                boolean next = !isWatchHuddlePlaycallEnabled();
                                                getSharedPreferences(WATCH_V6_PREFS, MODE_PRIVATE)
                                                        .edit()
                                                        .putBoolean(KEY_W_HUD_ON, next)
                                                        .apply();
                                                haptics.buttonClick();
                                                clockHandler.removeCallbacks(
                                                        watchHuddlePlaycallPollTick);
                                                if (next) {
                                                    clockHandler.postDelayed(
                                                            watchHuddlePlaycallPollTick, 500L);
                                                }
                                                self.run();
                                            }
                                        }));
                        col.addView(spaceV(4));

                        col.addView(
                                makeWatchPill(
                                        "Enter Coach 6-Digit PIN",
                                        0xCC1B2838,
                                        0xFF38BDF8,
                                        10.5f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                showWatchHuddlePinPad(self);
                                            }
                                        }));
                    }
                };
        rebuild.run();
        dlg.setContentView(sv);
        dlg.show();
    }

    private void showWatchHuddlePinPad(final Runnable onSaved) {
        final Dialog padDlg = new Dialog(this, android.R.style.Theme_DeviceDefault_NoActionBar);
        LinearLayout col = makeCircularScrollColumn();
        final StringBuilder buf = new StringBuilder();
        final TextView tvDigits = makeWatchText("_ _ _ _ _ _", 15f, GOLD_BG, true);
        tvDigits.setGravity(Gravity.CENTER);
        col.addView(makeWatchText("ENTER 6-DIGIT HUDDLE PIN", 10f, 0xFFB8C7D9, true));
        col.addView(spaceV(3));
        col.addView(tvDigits);
        col.addView(spaceV(4));

        for (int r = 0; r < 3; r++) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            for (int c = 1; c <= 3; c++) {
                final String d = String.valueOf(r * 3 + c);
                TextView btn =
                        makeWatchPill(
                                d,
                                0xCC1A2430,
                                Color.WHITE,
                                12f,
                                new View.OnClickListener() {
                                    @Override
                                    public void onClick(View v) {
                                        if (buf.length() < 6) {
                                            buf.append(d);
                                            haptics.buttonClick();
                                            tvDigits.setText(buf.toString());
                                        }
                                    }
                                });
                btn.setLayoutParams(
                        new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                row.addView(btn);
                if (c < 3) row.addView(spaceH(3));
            }
            col.addView(row);
            col.addView(spaceV(3));
        }

        LinearLayout bot = new LinearLayout(this);
        bot.setOrientation(LinearLayout.HORIZONTAL);
        TextView clr =
                makeWatchPill(
                        "CLR",
                        0xCC2A1A20,
                        0xFFFF5C6C,
                        10.5f,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                buf.setLength(0);
                                tvDigits.setText("_ _ _ _ _ _");
                            }
                        });
        clr.setLayoutParams(
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView zero =
                makeWatchPill(
                        "0",
                        0xCC1A2430,
                        Color.WHITE,
                        12f,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                if (buf.length() < 6) {
                                    buf.append("0");
                                    haptics.buttonClick();
                                    tvDigits.setText(buf.toString());
                                }
                            }
                        });
        zero.setLayoutParams(
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView ok =
                makeWatchPill(
                        "LINK",
                        GOLD_BG,
                        GOLD_FG,
                        10.5f,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                if (buf.length() == 6) {
                                    getSharedPreferences(WATCH_V6_PREFS, MODE_PRIVATE)
                                            .edit()
                                            .putString(KEY_W_HUD_PIN, buf.toString())
                                            .putBoolean(KEY_W_HUD_ON, true)
                                            .apply();
                                    clockHandler.removeCallbacks(watchHuddlePlaycallPollTick);
                                    clockHandler.postDelayed(watchHuddlePlaycallPollTick, 500L);
                                    padDlg.dismiss();
                                    if (onSaved != null) onSaved.run();
                                } else {
                                    toast("Enter 6 digits");
                                }
                            }
                        });
        ok.setLayoutParams(
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        bot.addView(clr);
        bot.addView(spaceH(3));
        bot.addView(zero);
        bot.addView(spaceH(3));
        bot.addView(ok);
        col.addView(bot);

        ScrollView sv = wrapInCircularScroll(col);
        sv.setBackgroundColor(Color.BLACK);
        padDlg.setContentView(sv);
        padDlg.show();
    }

    // =========================================================================
    // V7.2 PIXEL WATCH 4 CHAIN-GANG CLIP & LINE-TO-GAIN HELPER (ROTATING CROWN)
    // =========================================================================
    private void showWatchChainGangClipDialog() {
        final Dialog dlg = new Dialog(this, android.R.style.Theme_DeviceDefault_NoActionBar);
        final LinearLayout col = makeCircularScrollColumn();
        final ScrollView sv = wrapInCircularScroll(col);
        sv.setBackgroundColor(Color.BLACK);

        final int fieldLen = Math.max(40, game.fieldLength);
        final int curDir = "home".equals(game.possession) ? -1 : 1;
        final android.content.SharedPreferences sp =
                getSharedPreferences(WATCH_V6_PREFS, MODE_PRIVATE);

        int initClip = Math.max(1, Math.min(fieldLen - 1, sp.getInt("v72_cg_clip", game.ballOn)));
        int initLtg =
                sp.getInt(
                        "v72_cg_ltg",
                        Math.max(0, Math.min(fieldLen, initClip + curDir * game.yardsToGo)));
        int initSpot = Math.max(1, Math.min(fieldLen - 1, sp.getInt("v72_cg_spot", game.ballOn)));
        final int[] st = {initClip, initLtg, initSpot}; // [clipYard, lineToGain, ballSpot]
        final float[] crownAcc = {0f};

        final Runnable saveSt =
                new Runnable() {
                    @Override
                    public void run() {
                        sp.edit()
                                .putInt("v72_cg_clip", st[0])
                                .putInt("v72_cg_ltg", st[1])
                                .putInt("v72_cg_spot", st[2])
                                .apply();
                    }
                };

        final Runnable[] rebuildRef = new Runnable[1];
        rebuildRef[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        col.removeAllViews();
                        final int dir = "home".equals(game.possession) ? -1 : 1;
                        final int distRem = dir == 1 ? (st[1] - st[2]) : (st[2] - st[1]);
                        final boolean isFirst = distRem <= 0;
                        final boolean isGoal = st[1] <= 0 || st[1] >= fieldLen;

                        col.addView(
                                makeWatchPill(
                                        "‹ Back to Chains",
                                        0xCC1E2730,
                                        Color.WHITE,
                                        10f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                dlg.dismiss();
                                                renderCurrentFace();
                                            }
                                        }));
                        col.addView(spaceV(4));

                        LinearLayout badge = new LinearLayout(WatchMainActivity.this);
                        badge.setOrientation(LinearLayout.VERTICAL);
                        badge.setGravity(Gravity.CENTER_HORIZONTAL);
                        badge.setPadding(dp(8), dp(7), dp(8), dp(7));
                        badge.setBackground(
                                UiTheme.roundedShape(
                                        WatchMainActivity.this,
                                        isFirst ? 0xE60E2A1E : 0xE6101822,
                                        15f,
                                        isFirst ? 0xFF50E39A : GOLD_BG,
                                        1.4f));

                        TextView tvMeta =
                                makeWatchText(
                                        "CLIP " + st[0] + " → GAIN " + st[1] + " (" + fieldLen + "Y)",
                                        9.2f,
                                        0xFFB8C7D9,
                                        true);
                        tvMeta.setGravity(Gravity.CENTER);
                        badge.addView(tvMeta);

                        TextView tvVerdict =
                                makeWatchText(
                                        isFirst
                                                ? ("FIRST DOWN! (+" + Math.abs(distRem) + "Y)")
                                                : ("SHORT "
                                                        + distRem
                                                        + "Y ("
                                                        + (isGoal ? "GOAL" : ("NEED " + st[1]))
                                                        + ")"),
                                        13f,
                                        isFirst ? 0xFF50E39A : GOLD_BG,
                                        true);
                        ProStudioUi.applyTabularDisplay(tvVerdict, 0.02f);
                        tvVerdict.setGravity(Gravity.CENTER);
                        badge.addView(tvVerdict);

                        TextView tvSpot =
                                makeWatchText(
                                        "SPOT: " + st[2] + "-YD  (Turn Crown ±1Y)",
                                        10.2f,
                                        0xFF38BDF8,
                                        true);
                        tvSpot.setGravity(Gravity.CENTER);
                        badge.addView(tvSpot);
                        col.addView(badge);
                        col.addView(spaceV(5));

                        LinearLayout stepRow = new LinearLayout(WatchMainActivity.this);
                        stepRow.setOrientation(LinearLayout.HORIZONTAL);
                        final int[] steps = {-5, -1, 1, 5};
                        for (int i = 0; i < steps.length; i++) {
                            final int d = steps[i];
                            if (i > 0) stepRow.addView(spaceH(3));
                            stepRow.addView(
                                    makeWatchPill(
                                            (d > 0 ? "+" : "") + d,
                                            0xCC1D2630,
                                            Color.WHITE,
                                            10.5f,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    boolean wasFirst =
                                                            (dir == 1
                                                                            ? (st[1] - st[2])
                                                                            : (st[2] - st[1]))
                                                                    <= 0;
                                                    st[2] =
                                                            Math.max(
                                                                    1,
                                                                    Math.min(
                                                                            fieldLen - 1,
                                                                            st[2] + d));
                                                    boolean nowFirst =
                                                            (dir == 1
                                                                            ? (st[1] - st[2])
                                                                            : (st[2] - st[1]))
                                                                    <= 0;
                                                    if (!wasFirst && nowFirst) {
                                                        haptics.refereeWhistle();
                                                    } else {
                                                        haptics.crownTick();
                                                    }
                                                    saveSt.run();
                                                    rebuildRef[0].run();
                                                }
                                            }),
                                    new LinearLayout.LayoutParams(
                                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        }
                        col.addView(stepRow);
                        col.addView(spaceV(5));

                        col.addView(
                                makeWatchPill(
                                        "Reset 1st-Down Clip (" + st[2] + ")",
                                        GOLD_BG,
                                        GOLD_FG,
                                        10.5f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                int stepYds =
                                                        game.levelId.contains("flag") ? 20 : 10;
                                                st[0] = st[2];
                                                st[1] =
                                                        Math.max(
                                                                0,
                                                                Math.min(
                                                                        fieldLen,
                                                                        st[2] + dir * stepYds));
                                                haptics.buttonClick();
                                                saveSt.run();
                                                rebuildRef[0].run();
                                            }
                                        }));
                        col.addView(spaceV(4));

                        col.addView(
                                makeWatchPill(
                                        "Apply Spot to Chains",
                                        0xFF1E563B,
                                        0xFF50E39A,
                                        10.5f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                pushWatchUndo();
                                                if (isFirst) {
                                                    game.down = 1;
                                                    game.yardsToGo = 10;
                                                    st[0] = st[2];
                                                    st[1] =
                                                            Math.max(
                                                                    0,
                                                                    Math.min(
                                                                            fieldLen,
                                                                            st[2] + dir * 10));
                                                    saveSt.run();
                                                } else {
                                                    game.down = Math.min(4, (game.down % 4) + 1);
                                                    game.yardsToGo = Math.max(1, distRem);
                                                }
                                                game.ballOn = st[2];
                                                haptics.refereeWhistle();
                                                persistAndSync();
                                                toast(
                                                        game.down
                                                                + " & "
                                                                + game.yardsToGo
                                                                + " @ "
                                                                + st[2]);
                                                rebuildRef[0].run();
                                            }
                                        }));
                    }
                };

        rebuildRef[0].run();

        sv.setFocusable(true);
        sv.setFocusableInTouchMode(true);
        sv.setOnGenericMotionListener(
                new View.OnGenericMotionListener() {
                    @Override
                    public boolean onGenericMotion(View v, MotionEvent event) {
                        if (event.getAction() == MotionEvent.ACTION_SCROLL
                                && event.isFromSource(InputDevice.SOURCE_ROTARY_ENCODER)) {
                            float delta = -event.getAxisValue(MotionEvent.AXIS_SCROLL);
                            crownAcc[0] += delta;
                            if (Math.abs(crownAcc[0]) >= 0.45f) {
                                int step = crownAcc[0] > 0 ? 1 : -1;
                                crownAcc[0] = 0f;
                                int dir = "home".equals(game.possession) ? -1 : 1;
                                boolean wasFirst =
                                        (dir == 1 ? (st[1] - st[2]) : (st[2] - st[1])) <= 0;
                                st[2] = Math.max(1, Math.min(fieldLen - 1, st[2] + step));
                                boolean nowFirst =
                                        (dir == 1 ? (st[1] - st[2]) : (st[2] - st[1])) <= 0;
                                if (!wasFirst && nowFirst) {
                                    haptics.refereeWhistle();
                                } else {
                                    haptics.crownTick();
                                }
                                saveSt.run();
                                rebuildRef[0].run();
                            }
                            return true;
                        }
                        return false;
                    }
                });

        dlg.setContentView(sv);
        dlg.show();
        sv.requestFocus();
    }

    // =========================================================================
    // V7.3 PIXEL WATCH 4 LIGHTNING 30-MIN DELAY & QB POCKET STOPWATCH
    // =========================================================================
    private void showWatchLightningDelayDialog() {
        final Dialog dlg = new Dialog(this, android.R.style.Theme_DeviceDefault_NoActionBar);
        final LinearLayout col = makeCircularScrollColumn();
        final ScrollView sv = wrapInCircularScroll(col);
        sv.setBackgroundColor(Color.BLACK);

        final android.content.SharedPreferences sp =
                getSharedPreferences(WATCH_V6_PREFS, MODE_PRIVATE);
        final Runnable[] tickRef = new Runnable[1];
        dlg.setOnDismissListener(
                new android.content.DialogInterface.OnDismissListener() {
                    @Override
                    public void onDismiss(android.content.DialogInterface dialog) {
                        if (tickRef[0] != null) clockHandler.removeCallbacks(tickRef[0]);
                    }
                });

        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        if (tickRef[0] != null) clockHandler.removeCallbacks(tickRef[0]);
                        col.removeAllViews();

                        final long endMs = sp.getLong("v73_ltg_end_ms", 0L);
                        final int strikes = sp.getInt("v73_ltg_strikes", 0);
                        long now = System.currentTimeMillis();
                        long remMs = endMs > now ? (endMs - now) : 0L;
                        boolean active = endMs > now;
                        boolean cleared = endMs > 0L && remMs == 0L;

                        col.addView(
                                makeWatchPill(
                                        "‹ Back",
                                        0xCC1E2730,
                                        Color.WHITE,
                                        10f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                dlg.dismiss();
                                                renderCurrentFace();
                                            }
                                        }));
                        col.addView(spaceV(4));

                        LinearLayout box = new LinearLayout(WatchMainActivity.this);
                        box.setOrientation(LinearLayout.VERTICAL);
                        box.setGravity(Gravity.CENTER_HORIZONTAL);
                        box.setPadding(dp(8), dp(7), dp(8), dp(7));
                        box.setBackground(
                                UiTheme.roundedShape(
                                        WatchMainActivity.this,
                                        active ? 0xE62C1219 : 0xE6101822,
                                        15f,
                                        active ? 0xFFFF5C6C : (cleared ? 0xFF50E39A : GOLD_BG),
                                        1.4f));

                        TextView tvK =
                                makeWatchText("30-MIN LIGHTNING RULE", 8.8f, GOLD_BG, true);
                        tvK.setGravity(Gravity.CENTER);
                        box.addView(tvK);

                        long sec = Math.max(0L, (remMs + 999L) / 1000L);
                        final TextView tvClk =
                                makeWatchText(
                                        active
                                                ? String.format(
                                                        Locale.US,
                                                        "%02d:%02d",
                                                        sec / 60L,
                                                        sec % 60L)
                                                : (cleared ? "ALL CLEAR!" : "30:00 READY"),
                                        17f,
                                        active ? 0xFFFF5C6C : (cleared ? 0xFF50E39A : Color.WHITE),
                                        true);
                        ProStudioUi.applyTabularDisplay(tvClk, 0.02f);
                        tvClk.setGravity(Gravity.CENTER);
                        box.addView(tvClk);

                        String clearTime =
                                endMs > 0L
                                        ? new java.text.SimpleDateFormat("h:mm a", Locale.US)
                                                .format(new java.util.Date(endMs))
                                        : "—";
                        TextView tvMeta =
                                makeWatchText(
                                        "Strikes: " + strikes + " • Clear: " + clearTime,
                                        9.2f,
                                        0xFFB8C7D9,
                                        false);
                        tvMeta.setGravity(Gravity.CENTER);
                        box.addView(tvMeta);
                        col.addView(box);
                        col.addView(spaceV(5));

                        col.addView(
                                makeWatchPill(
                                        "⚡ Strike Spotted (Reset 30:00)",
                                        0xFFD9384A,
                                        Color.WHITE,
                                        10.5f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                gameClockRunning = false;
                                                playClockRunning = false;
                                                clockHandler.removeCallbacks(gameClockTick);
                                                clockHandler.removeCallbacks(playClockTick);
                                                sp.edit()
                                                        .putLong(
                                                                "v73_ltg_end_ms",
                                                                System.currentTimeMillis()
                                                                        + 30L * 60L * 1000L)
                                                        .putInt("v73_ltg_strikes", strikes + 1)
                                                        .apply();
                                                haptics.expiredHorn();
                                                persistAndSync();
                                                rebuild[0].run();
                                            }
                                        }));
                        col.addView(spaceV(4));

                        col.addView(
                                makeWatchPill(
                                        "Clear Weather Delay",
                                        0xCC1D2630,
                                        0xFF50E39A,
                                        10f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                sp.edit()
                                                        .remove("v73_ltg_end_ms")
                                                        .remove("v73_ltg_strikes")
                                                        .apply();
                                                haptics.buttonClick();
                                                rebuild[0].run();
                                            }
                                        }));

                        if (active) {
                            tickRef[0] =
                                    new Runnable() {
                                        @Override
                                        public void run() {
                                            long left = endMs - System.currentTimeMillis();
                                            if (left <= 0L) {
                                                haptics.refereeWhistle();
                                                rebuild[0].run();
                                            } else {
                                                long s = (left + 999L) / 1000L;
                                                tvClk.setText(
                                                        String.format(
                                                                Locale.US,
                                                                "%02d:%02d",
                                                                s / 60L,
                                                                s % 60L));
                                                clockHandler.postDelayed(this, 1000L);
                                            }
                                        }
                                    };
                            clockHandler.postDelayed(tickRef[0], 1000L);
                        }
                    }
                };
        rebuild[0].run();
        dlg.setContentView(sv);
        dlg.show();
    }

    private void showWatchQbPocketStopwatchDialog() {
        final Dialog dlg = new Dialog(this, android.R.style.Theme_DeviceDefault_NoActionBar);
        final LinearLayout col = makeCircularScrollColumn();
        final ScrollView sv = wrapInCircularScroll(col);
        sv.setBackgroundColor(Color.BLACK);

        final android.content.SharedPreferences sp =
                getSharedPreferences(WATCH_V6_PREFS, MODE_PRIVATE);
        final boolean isFlag = game.levelId != null && game.levelId.contains("flag");
        final long[] snapMs = {0L};
        final double[] lastSec = {0.0};
        final Runnable[] liveTick = new Runnable[1];

        dlg.setOnDismissListener(
                new android.content.DialogInterface.OnDismissListener() {
                    @Override
                    public void onDismiss(android.content.DialogInterface dialog) {
                        if (liveTick[0] != null) clockHandler.removeCallbacks(liveTick[0]);
                    }
                });

        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        if (liveTick[0] != null) clockHandler.removeCallbacks(liveTick[0]);
                        col.removeAllViews();

                        final int count = sp.getInt("v73_qb_cnt", 0);
                        final float totalSec = sp.getFloat("v73_qb_sum", 0f);
                        String avgTxt =
                                count == 0
                                        ? "—"
                                        : String.format(Locale.US, "%.2fs", totalSec / count);

                        col.addView(
                                makeWatchPill(
                                        "‹ Back",
                                        0xCC1E2730,
                                        Color.WHITE,
                                        10f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                dlg.dismiss();
                                            }
                                        }));
                        col.addView(spaceV(4));

                        LinearLayout box = new LinearLayout(WatchMainActivity.this);
                        box.setOrientation(LinearLayout.VERTICAL);
                        box.setGravity(Gravity.CENTER_HORIZONTAL);
                        box.setPadding(dp(8), dp(7), dp(8), dp(7));
                        box.setBackground(
                                UiTheme.roundedShape(
                                        WatchMainActivity.this,
                                        0xE6101822,
                                        15f,
                                        0xFF38BDF8,
                                        1.4f));

                        TextView tvK =
                                makeWatchText(
                                        isFlag ? "QB POCKET • 7.0S FLAG" : "QB POCKET RELEASE",
                                        8.8f,
                                        GOLD_BG,
                                        true);
                        tvK.setGravity(Gravity.CENTER);
                        box.addView(tvK);

                        final TextView tvTime =
                                makeWatchText(
                                        String.format(Locale.US, "%.2fs", lastSec[0]),
                                        18f,
                                        Color.WHITE,
                                        true);
                        ProStudioUi.applyTabularDisplay(tvTime, 0.02f);
                        tvTime.setGravity(Gravity.CENTER);
                        box.addView(tvTime);

                        TextView tvAvg =
                                makeWatchText(
                                        "Reps: " + count + " • Avg: " + avgTxt,
                                        9.4f,
                                        0xFF50E39A,
                                        true);
                        tvAvg.setGravity(Gravity.CENTER);
                        box.addView(tvAvg);
                        col.addView(box);
                        col.addView(spaceV(5));

                        col.addView(
                                makeWatchPill(
                                        "1. BALL SNAPPED",
                                        0xFF1E563B,
                                        0xFF50E39A,
                                        11f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                if (liveTick[0] != null) {
                                                    clockHandler.removeCallbacks(liveTick[0]);
                                                }
                                                snapMs[0] =
                                                        android.os.SystemClock.elapsedRealtime();
                                                haptics.buttonClick();
                                                liveTick[0] =
                                                        new Runnable() {
                                                            @Override
                                                            public void run() {
                                                                if (snapMs[0] <= 0L) return;
                                                                double s =
                                                                        (android.os.SystemClock
                                                                                                .elapsedRealtime()
                                                                                        - snapMs[0])
                                                                                / 1000.0;
                                                                lastSec[0] = s;
                                                                tvTime.setText(
                                                                        String.format(
                                                                                Locale.US,
                                                                                "%.2fs",
                                                                                s));
                                                                tvTime.setTextColor(
                                                                        (isFlag && s >= 6.0)
                                                                                ? 0xFFFF5C6C
                                                                                : 0xFF50E39A);
                                                                clockHandler.postDelayed(
                                                                        this, 45L);
                                                            }
                                                        };
                                                clockHandler.post(liveTick[0]);
                                            }
                                        }));
                        col.addView(spaceV(4));

                        col.addView(
                                makeWatchPill(
                                        "2. THROW / RELEASE",
                                        GOLD_BG,
                                        GOLD_FG,
                                        11f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                if (snapMs[0] <= 0L) return;
                                                double s =
                                                        Math.max(
                                                                0.10,
                                                                (android.os.SystemClock
                                                                                        .elapsedRealtime()
                                                                                - snapMs[0])
                                                                        / 1000.0);
                                                snapMs[0] = 0L;
                                                lastSec[0] = s;
                                                sp.edit()
                                                        .putInt("v73_qb_cnt", count + 1)
                                                        .putFloat(
                                                                "v73_qb_sum",
                                                                totalSec + (float) s)
                                                        .apply();
                                                haptics.refereeWhistle();
                                                rebuild[0].run();
                                            }
                                        }));
                        col.addView(spaceV(4));

                        if (count > 0) {
                            col.addView(
                                    makeWatchPill(
                                            "Reset Reps",
                                            0xCC28181E,
                                            0xFFFF5C6C,
                                            9.8f,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    snapMs[0] = 0L;
                                                    lastSec[0] = 0.0;
                                                    sp.edit()
                                                            .remove("v73_qb_cnt")
                                                            .remove("v73_qb_sum")
                                                            .apply();
                                                    haptics.buttonClick();
                                                    rebuild[0].run();
                                                }
                                            }));
                        }
                    }
                };
        rebuild[0].run();
        dlg.setContentView(sv);
        dlg.show();
    }

    // =========================================================================
    // V8.0 PIXEL WATCH 4 MERCY RUNNING-CLOCK / 10S RUNOFF & WRIST AED 911 CARD
    // =========================================================================
    private void showWatchMercyAndRunoffDialog() {
        final Dialog dlg = new Dialog(this, android.R.style.Theme_DeviceDefault_NoActionBar);
        final LinearLayout col = makeCircularScrollColumn();
        final ScrollView sv = wrapInCircularScroll(col);
        sv.setBackgroundColor(Color.BLACK);

        final android.content.SharedPreferences sp =
                getSharedPreferences(WATCH_V6_PREFS, MODE_PRIVATE);

        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        col.removeAllViews();
                        FootballRulesEngine.LevelSpec lvl =
                                FootballRulesEngine.getLevelById(game.levelId);
                        String lid = lvl.id;
                        int threshold = lvl.mercyDiff;
                        if (threshold <= 0) {
                            if ("bayfl_flag".equals(lid)) threshold = 28;
                            else if (lid.startsWith("bayfl_")) threshold = 22;
                            else if (lid.contains("flag")
                                    || "passing_7v7".equals(lid)
                                    || "backyard".equals(lid)) threshold = 28;
                            else if ("youth_tackle".equals(lid) || "middle_school".equals(lid))
                                threshold = 28;
                            else if ("six_man".equals(lid)) threshold = 45;
                            else if ("high_school".equals(lid) || "eight_man".equals(lid))
                                threshold = 35;
                        }
                        int diff = Math.abs(game.awayScore - game.homeScore);
                        boolean in2H =
                                game.totalPeriods == 2 ? game.period >= 2 : game.period >= 3;
                        boolean triggered = threshold > 0 && in2H && diff >= threshold;
                        final boolean manual = sp.getBoolean("v80_mercy_manual", false);
                        boolean active = triggered || manual;

                        col.addView(
                                makeWatchPill(
                                        "‹ Back",
                                        0xCC1E2730,
                                        Color.WHITE,
                                        10f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                dlg.dismiss();
                                                renderCurrentFace();
                                            }
                                        }));
                        col.addView(spaceV(4));

                        LinearLayout box = new LinearLayout(WatchMainActivity.this);
                        box.setOrientation(LinearLayout.VERTICAL);
                        box.setGravity(Gravity.CENTER_HORIZONTAL);
                        box.setPadding(dp(8), dp(7), dp(8), dp(7));
                        box.setBackground(
                                UiTheme.roundedShape(
                                        WatchMainActivity.this,
                                        active ? 0xE629200C : 0xE6101822,
                                        15f,
                                        active ? GOLD_BG : 0xFF50E39A,
                                        1.4f));

                        TextView tvL =
                                makeWatchText(
                                        lvl.shortName.toUpperCase(Locale.US)
                                                + " • DIFF +"
                                                + diff,
                                        8.8f,
                                        0xFFB8C7D9,
                                        true);
                        tvL.setGravity(Gravity.CENTER);
                        box.addView(tvL);

                        TextView tvV =
                                makeWatchText(
                                        triggered
                                                ? ("RUNNING CLOCK (" + threshold + "+)")
                                                : (manual
                                                        ? "MANUAL RUNNING CLOCK"
                                                        : (threshold > 0
                                                                ? ("CAP: " + threshold + "+ IN 2H")
                                                                : "NO MERCY CAP")),
                                        13.2f,
                                        active ? GOLD_BG : 0xFF50E39A,
                                        true);
                        ProStudioUi.applyTabularDisplay(tvV, 0.02f);
                        tvV.setGravity(Gravity.CENTER);
                        box.addView(tvV);

                        TextView tvSub =
                                makeWatchText(
                                        "0:00 Def Foul = 1 Untimed Down",
                                        9f,
                                        0xFF38BDF8,
                                        true);
                        tvSub.setGravity(Gravity.CENTER);
                        box.addView(tvSub);
                        col.addView(box);
                        col.addView(spaceV(5));

                        col.addView(
                                makeWatchPill(
                                        manual
                                                ? "Running Clock Override: ON"
                                                : "Enable Running Clock",
                                        manual ? GOLD_BG : 0xCC1D2630,
                                        manual ? GOLD_FG : Color.WHITE,
                                        10.5f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                sp.edit()
                                                        .putBoolean("v80_mercy_manual", !manual)
                                                        .apply();
                                                haptics.buttonClick();
                                                rebuild[0].run();
                                            }
                                        }));
                        col.addView(spaceV(4));

                        col.addView(
                                makeWatchPill(
                                        "Apply -10s Clock Runoff ("
                                                + GameState.formatClock(game.clockSeconds)
                                                + ")",
                                        0xCC3B161E,
                                        0xFFFF5C6C,
                                        10.2f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                pushWatchUndo();
                                                game.clockSeconds =
                                                        Math.max(0, game.clockSeconds - 10);
                                                haptics.refereeWhistle();
                                                persistAndSync();
                                                rebuild[0].run();
                                            }
                                        }));
                    }
                };
        rebuild[0].run();
        dlg.setContentView(sv);
        dlg.show();
    }

    private void showWatchEmergencyAedCardDialog() {
        final Dialog dlg = new Dialog(this, android.R.style.Theme_DeviceDefault_NoActionBar);
        final LinearLayout col = makeCircularScrollColumn();
        final ScrollView sv = wrapInCircularScroll(col);
        sv.setBackgroundColor(Color.BLACK);

        final android.content.SharedPreferences sp =
                getSharedPreferences(WATCH_V6_PREFS, MODE_PRIVATE);
        final String[] aedPresets = {
            "Concession Stand Wall",
            "Athletic Trainer Tent / Cart",
            "Press-Box / Ticket Gate Entrance",
            "Home Team Fieldhouse Door",
            "Coaching Staff Sideline Med Kit"
        };
        final String[] gatePresets = {
            "Main Stadium South Ambulance Gate",
            "North Endzone Turf Service Gate",
            "Visitor Parking Lot Emergency Lane",
            "School Bus Loop Track Gate"
        };

        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        col.removeAllViews();
                        final int aedIdx = sp.getInt("v80_aed_idx", 0) % aedPresets.length;
                        final int gateIdx = sp.getInt("v80_gate_idx", 0) % gatePresets.length;

                        col.addView(
                                makeWatchPill(
                                        "‹ Back",
                                        0xCC1E2730,
                                        Color.WHITE,
                                        10f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                dlg.dismiss();
                                            }
                                        }));
                        col.addView(spaceV(4));

                        LinearLayout box = new LinearLayout(WatchMainActivity.this);
                        box.setOrientation(LinearLayout.VERTICAL);
                        box.setGravity(Gravity.CENTER_HORIZONTAL);
                        box.setPadding(dp(8), dp(7), dp(8), dp(7));
                        box.setBackground(
                                UiTheme.roundedShape(
                                        WatchMainActivity.this,
                                        0xE62B1218,
                                        15f,
                                        0xFFFF5C6C,
                                        1.5f));

                        TextView tvH =
                                makeWatchText("SIDELINE AED & 911 EAP", 9.2f, GOLD_BG, true);
                        tvH.setGravity(Gravity.CENTER);
                        box.addView(tvH);

                        TextView tvA =
                                makeWatchText(
                                        "AED: " + aedPresets[aedIdx],
                                        10.8f,
                                        0xFF50E39A,
                                        true);
                        tvA.setGravity(Gravity.CENTER);
                        box.addView(tvA);

                        TextView tvG =
                                makeWatchText(
                                        "EMS: " + gatePresets[gateIdx],
                                        9.8f,
                                        Color.WHITE,
                                        false);
                        tvG.setGravity(Gravity.CENTER);
                        box.addView(tvG);
                        col.addView(box);
                        col.addView(spaceV(5));

                        col.addView(
                                makeWatchPill(
                                        "DIAL 911 ON WATCH",
                                        0xFFD9384A,
                                        Color.WHITE,
                                        11f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                try {
                                                    android.content.Intent dial =
                                                            new android.content.Intent(
                                                                    android.content.Intent
                                                                            .ACTION_DIAL,
                                                                    android.net.Uri.parse(
                                                                            "tel:911"));
                                                    startActivity(dial);
                                                } catch (Exception e) {
                                                    toast("Dial 911 on paired phone");
                                                }
                                            }
                                        }));
                        col.addView(spaceV(4));

                        col.addView(
                                makeWatchPill(
                                        "Cycle AED Spot ↻",
                                        0xCC182622,
                                        0xFF50E39A,
                                        10f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                sp.edit()
                                                        .putInt("v80_aed_idx", aedIdx + 1)
                                                        .apply();
                                                haptics.buttonClick();
                                                rebuild[0].run();
                                            }
                                        }));
                        col.addView(spaceV(4));

                        col.addView(
                                makeWatchPill(
                                        "Cycle EMS Gate ↻",
                                        0xCC182434,
                                        0xFF38BDF8,
                                        10f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                sp.edit()
                                                        .putInt("v80_gate_idx", gateIdx + 1)
                                                        .apply();
                                                haptics.buttonClick();
                                                rebuild[0].run();
                                            }
                                        }));
                    }
                };
        rebuild[0].run();
        dlg.setContentView(sv);
        dlg.show();
    }

    // =========================================================================
    // V8.1 (WAVE 19): WRIST TRENCH, DEFENSE & KICKER UNIT QUICK-LOGGER
    // =========================================================================
    private void showWatchPositionUnitQuickLogDialog() {
        final Dialog dlg = new Dialog(this, android.R.style.Theme_DeviceDefault_NoActionBar);
        final LinearLayout col = makeCircularScrollColumn();
        final ScrollView sv = wrapInCircularScroll(col);
        final android.content.SharedPreferences sp =
                getSharedPreferences("sideline_watch_v81_units", MODE_PRIVATE);

        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        col.removeAllViews();
                        final int olPancakes = sp.getInt("v81_ol_pancakes", 0);
                        final int dlTflHurries = sp.getInt("v81_dl_tfl_hurries", 0);
                        final int dbPbuInts = sp.getInt("v81_db_pbu_ints", 0);
                        final int kMakes = sp.getInt("v81_k_fg_pat_makes", 0);
                        final int stStops = sp.getInt("v81_st_lane_stops", 0);

                        col.addView(
                                makeWatchPill(
                                        "‹ Back",
                                        0xCC1E2730,
                                        Color.WHITE,
                                        10f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                dlg.dismiss();
                                            }
                                        }));
                        col.addView(spaceV(4));

                        LinearLayout box = new LinearLayout(WatchMainActivity.this);
                        box.setOrientation(LinearLayout.VERTICAL);
                        box.setGravity(Gravity.CENTER_HORIZONTAL);
                        box.setPadding(dp(9), dp(7), dp(9), dp(7));
                        box.setBackground(
                                UiTheme.roundedShape(
                                        WatchMainActivity.this,
                                        0xE60E1824,
                                        15f,
                                        0xFF38BDF8,
                                        1.4f));

                        TextView tvH =
                                makeWatchText(
                                        "V8.1 UNIT RECOGNITION",
                                        9.5f,
                                        GOLD_BG,
                                        true);
                        tvH.setGravity(Gravity.CENTER);
                        box.addView(tvH);

                        TextView tvSum =
                                makeWatchText(
                                        "OL "
                                                + olPancakes
                                                + " • DL "
                                                + dlTflHurries
                                                + " • DB "
                                                + dbPbuInts
                                                + " • K "
                                                + kMakes,
                                        11f,
                                        Color.WHITE,
                                        true);
                        ProStudioUi.applyTabularDisplay(tvSum, 0.02f);
                        tvSum.setGravity(Gravity.CENTER);
                        box.addView(tvSum);

                        TextView tvSub =
                                makeWatchText(
                                        "Tap = +1 unit rep • Hold = -1",
                                        9f,
                                        0xFF9FB0BF,
                                        false);
                        tvSub.setGravity(Gravity.CENTER);
                        box.addView(tvSub);
                        col.addView(box);
                        col.addView(spaceV(5));

                        final String[][] units = {
                            {"v81_ol_pancakes", "+1 O-Line Pancake (" + olPancakes + ")"},
                            {"v81_dl_tfl_hurries", "+1 D-Line TFL / Hurry (" + dlTflHurries + ")"},
                            {"v81_db_pbu_ints", "+1 DB Pass Breakup (" + dbPbuInts + ")"},
                            {"v81_k_fg_pat_makes", "+1 FG / PAT Made (" + kMakes + ")"},
                            {"v81_st_lane_stops", "+1 Kickoff Lane Stop (" + stStops + ")"}
                        };
                        final int[] bgs = {
                            0xCC241F10, 0xCC162638, 0xCC142B22, 0xCC1F2516, 0xCC221830
                        };
                        final int[] fgs = {
                            GOLD_BG, 0xFF38BDF8, 0xFF50E39A, 0xFFA3E635, 0xFFD8B4FE
                        };

                        for (int i = 0; i < units.length; i++) {
                            final String prefKey = units[i][0];
                            final int curVal = sp.getInt(prefKey, 0);
                            TextView btn =
                                    makeWatchPill(
                                            units[i][1],
                                            bgs[i],
                                            fgs[i],
                                            10.2f,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    sp.edit()
                                                            .putInt(prefKey, curVal + 1)
                                                            .apply();
                                                    haptics.crownTick();
                                                    rebuild[0].run();
                                                }
                                            });
                            btn.setOnLongClickListener(
                                    new View.OnLongClickListener() {
                                        @Override
                                        public boolean onLongClick(View v) {
                                            sp.edit()
                                                    .putInt(prefKey, Math.max(0, curVal - 1))
                                                    .apply();
                                            haptics.buttonClick();
                                            rebuild[0].run();
                                            return true;
                                        }
                                    });
                            ProStudioUi.applyTabularDisplay(btn, 0.01f);
                            col.addView(btn);
                            col.addView(spaceV(4));
                        }

                        col.addView(
                                makeWatchPill(
                                        "Reset Unit Counters (0)",
                                        0xCC2B161E,
                                        0xFFFF5C6C,
                                        9.8f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                sp.edit()
                                                        .putInt("v81_ol_pancakes", 0)
                                                        .putInt("v81_dl_tfl_hurries", 0)
                                                        .putInt("v81_db_pbu_ints", 0)
                                                        .putInt("v81_k_fg_pat_makes", 0)
                                                        .putInt("v81_st_lane_stops", 0)
                                                        .apply();
                                                haptics.buttonClick();
                                                toast("Unit counters reset to 0");
                                                rebuild[0].run();
                                            }
                                        }));
                    }
                };
        rebuild[0].run();
        dlg.setContentView(sv);
        dlg.show();
    }

    // =========================================================================
    // V8.2 (WAVE 20): WRIST PRACTICE ROLL-CALL & MEDICAL RTP HOLD QUICK-TRACKER
    // =========================================================================
    private void showWatchTeamOpsAndMedicalDialog() {
        final Dialog dlg = new Dialog(this, android.R.style.Theme_DeviceDefault_NoActionBar);
        final LinearLayout col = makeCircularScrollColumn();
        final ScrollView sv = wrapInCircularScroll(col);
        final android.content.SharedPreferences sp =
                getSharedPreferences("sideline_watch_v82_teamops", MODE_PRIVATE);

        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        col.removeAllViews();
                        final int present = sp.getInt("v82_prac_present", 0);
                        final int excused = sp.getInt("v82_prac_excused", 0);
                        final int rtpHolds = sp.getInt("v82_rtp_holds", 0);
                        final int gearAlerts = sp.getInt("v82_gear_repairs", 0);

                        col.addView(
                                makeWatchPill(
                                        "‹ Back",
                                        0xCC1E2730,
                                        Color.WHITE,
                                        10f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                dlg.dismiss();
                                            }
                                        }));
                        col.addView(spaceV(4));

                        LinearLayout box = new LinearLayout(WatchMainActivity.this);
                        box.setOrientation(LinearLayout.VERTICAL);
                        box.setGravity(Gravity.CENTER_HORIZONTAL);
                        box.setPadding(dp(9), dp(7), dp(9), dp(7));
                        box.setBackground(
                                UiTheme.roundedShape(
                                        WatchMainActivity.this,
                                        rtpHolds > 0 ? 0xE6281219 : 0xE60E1B18,
                                        15f,
                                        rtpHolds > 0 ? 0xFFFF5C6C : 0xFF50E39A,
                                        1.4f));

                        TextView tvH =
                                makeWatchText(
                                        "V8.2 TEAM OPS & RTP GUARD",
                                        9.3f,
                                        GOLD_BG,
                                        true);
                        tvH.setGravity(Gravity.CENTER);
                        box.addView(tvH);

                        TextView tvSum =
                                makeWatchText(
                                        rtpHolds > 0
                                                ? ("⚠ "
                                                        + rtpHolds
                                                        + " MEDICAL HOLD"
                                                        + (rtpHolds == 1 ? "" : "S")
                                                        + " • NO SNAPS")
                                                : ("IN: "
                                                        + present
                                                        + " • EXC: "
                                                        + excused
                                                        + " • 0 HOLDS"),
                                        10.8f,
                                        rtpHolds > 0 ? 0xFFFF5C6C : 0xFF50E39A,
                                        true);
                        ProStudioUi.applyTabularDisplay(tvSum, 0.02f);
                        tvSum.setGravity(Gravity.CENTER);
                        box.addView(tvSum);

                        TextView tvSub =
                                makeWatchText(
                                        "Tap = +1 headcount • Hold = -1",
                                        9f,
                                        0xFF9FB0BF,
                                        false);
                        tvSub.setGravity(Gravity.CENTER);
                        box.addView(tvSub);
                        col.addView(box);
                        col.addView(spaceV(5));

                        final String[][] rows = {
                            {"v82_prac_present", "+1 Practice Present (" + present + ")"},
                            {"v82_prac_excused", "+1 Excused Absence (" + excused + ")"},
                            {"v82_rtp_holds", "+1 Medical RTP Hold (" + rtpHolds + ")"},
                            {"v82_gear_repairs", "+1 Jersey / Snap Repair (" + gearAlerts + ")"}
                        };
                        final int[] bgs = {0xCC142B22, 0xCC241F10, 0xCC2E141C, 0xCC152736};
                        final int[] fgs = {0xFF50E39A, GOLD_BG, 0xFFFF5C6C, 0xFF38BDF8};

                        for (int i = 0; i < rows.length; i++) {
                            final String key = rows[i][0];
                            final int curVal = sp.getInt(key, 0);
                            TextView btn =
                                    makeWatchPill(
                                            rows[i][1],
                                            bgs[i],
                                            fgs[i],
                                            10.2f,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    sp.edit().putInt(key, curVal + 1).apply();
                                                    haptics.crownTick();
                                                    rebuild[0].run();
                                                }
                                            });
                            btn.setOnLongClickListener(
                                    new View.OnLongClickListener() {
                                        @Override
                                        public boolean onLongClick(View v) {
                                            sp.edit()
                                                    .putInt(key, Math.max(0, curVal - 1))
                                                    .apply();
                                            haptics.buttonClick();
                                            rebuild[0].run();
                                            return true;
                                        }
                                    });
                            ProStudioUi.applyTabularDisplay(btn, 0.01f);
                            col.addView(btn);
                            col.addView(spaceV(4));
                        }

                        col.addView(
                                makeWatchPill(
                                        "Reset Roll-Call & Holds (0)",
                                        0xCC2B161E,
                                        0xFFFF5C6C,
                                        9.8f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                sp.edit()
                                                        .putInt("v82_prac_present", 0)
                                                        .putInt("v82_prac_excused", 0)
                                                        .putInt("v82_rtp_holds", 0)
                                                        .putInt("v82_gear_repairs", 0)
                                                        .apply();
                                                haptics.buttonClick();
                                                toast("Team Ops counters reset to 0");
                                                rebuild[0].run();
                                            }
                                        }));
                    }
                };
        rebuild[0].run();
        dlg.setContentView(sv);
        dlg.show();
    }

    // =========================================================================
    // V8.3 (WAVE 21): PIXEL WATCH 4 STANDALONE SIDELINE SUPERPOWERS
    // =========================================================================
    private boolean isWatchMarathonEcoSync() {
        return getSharedPreferences("sideline_watch_v83_superpowers", MODE_PRIVATE)
                .getBoolean("v83_eco_sync", false);
    }

    private void applyWatchMarathonRingProfile() {
        boolean dim =
                getSharedPreferences("sideline_watch_v83_superpowers", MODE_PRIVATE)
                        .getBoolean("v83_oled_dim_ring", false);
        if (ringView != null) {
            ringView.setAlpha(dim ? 0.46f : 1.0f);
        }
    }

    // 1. WRIST SUBSTITUTION ROTATION TIMER & AUTO-BUZZER
    private void showWatchSubRotationAutoBuzzerDialog() {
        final Dialog dlg = new Dialog(this, android.R.style.Theme_DeviceDefault_NoActionBar);
        final LinearLayout col = makeCircularScrollColumn();
        final ScrollView sv = wrapInCircularScroll(col);
        final SharedPreferences sp =
                getSharedPreferences("sideline_watch_v83_superpowers", MODE_PRIVATE);
        final String[] platoons = {"PLATOON A", "PLATOON B", "PLATOON C"};
        final int[] presetSec = {sp.getInt("v83_sub_preset", 180)};
        final int[] remSec = {presetSec[0]};
        final boolean[] autoLoop = {sp.getBoolean("v83_sub_autoloop", true)};
        final int[] platIdx = {sp.getInt("v83_sub_plat_idx", 0)};
        final int[] completed = {sp.getInt("v83_sub_completed", 0)};
        final boolean[] running = {false};
        final TextView[] clockTvRef = new TextView[1];
        final Runnable[] rebuild = new Runnable[1];

        final Runnable tick =
                new Runnable() {
                    @Override
                    public void run() {
                        if (!running[0] || !dlg.isShowing() || isFinishing()) return;
                        if (remSec[0] > 0) {
                            remSec[0]--;
                            if (clockTvRef[0] != null) {
                                clockTvRef[0].setText(GameState.formatClock(remSec[0]));
                            }
                        }
                        if (remSec[0] <= 0) {
                            completed[0]++;
                            platIdx[0] = (platIdx[0] + 1) % platoons.length;
                            sp.edit()
                                    .putInt("v83_sub_plat_idx", platIdx[0])
                                    .putInt("v83_sub_completed", completed[0])
                                    .apply();
                            haptics.twoMinuteWarningAlert();
                            toast("🔄 SEND IN " + platoons[platIdx[0]]);
                            remSec[0] = presetSec[0];
                            if (autoLoop[0]) {
                                rebuild[0].run();
                                clockHandler.postDelayed(this, 1000L);
                            } else {
                                running[0] = false;
                                rebuild[0].run();
                            }
                            return;
                        }
                        clockHandler.postDelayed(this, 1000L);
                    }
                };

        dlg.setOnDismissListener(
                new android.content.DialogInterface.OnDismissListener() {
                    @Override
                    public void onDismiss(android.content.DialogInterface d) {
                        running[0] = false;
                        clockHandler.removeCallbacks(tick);
                    }
                });

        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        col.removeAllViews();
                        col.addView(
                                makeWatchPill(
                                        "‹ Back",
                                        0xCC1E2730,
                                        Color.WHITE,
                                        10f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                dlg.dismiss();
                                            }
                                        }));
                        col.addView(spaceV(4));

                        LinearLayout card = new LinearLayout(WatchMainActivity.this);
                        card.setOrientation(LinearLayout.VERTICAL);
                        card.setGravity(Gravity.CENTER);
                        card.setPadding(dp(9), dp(7), dp(9), dp(7));
                        card.setBackground(
                                UiTheme.roundedShape(
                                        WatchMainActivity.this,
                                        0xE60D1A16,
                                        16f,
                                        0xFF50E39A,
                                        1.4f));

                        TextView tvPlat =
                                makeWatchText(
                                        "ON FIELD: " + platoons[platIdx[0] % platoons.length],
                                        10f,
                                        GOLD_BG,
                                        true);
                        tvPlat.setGravity(Gravity.CENTER);
                        card.addView(tvPlat);

                        TextView tvClk =
                                makeWatchText(
                                        GameState.formatClock(remSec[0]),
                                        26f,
                                        running[0] ? 0xFF50E39A : Color.WHITE,
                                        true);
                        ProStudioUi.applyTabularDisplay(tvClk, 0.02f);
                        tvClk.setGravity(Gravity.CENTER);
                        clockTvRef[0] = tvClk;
                        card.addView(tvClk);

                        TextView tvRot =
                                makeWatchText(
                                        "Rotations: " + completed[0],
                                        9.2f,
                                        0xFFB8C7D9,
                                        false);
                        tvRot.setGravity(Gravity.CENTER);
                        card.addView(tvRot);
                        col.addView(card);
                        col.addView(spaceV(5));

                        LinearLayout pRow = new LinearLayout(WatchMainActivity.this);
                        pRow.setOrientation(LinearLayout.HORIZONTAL);
                        final int[] secs = {120, 180, 240};
                        for (int i = 0; i < secs.length; i++) {
                            final int sVal = secs[i];
                            if (i > 0) pRow.addView(spaceH(4));
                            boolean sel = presetSec[0] == sVal;
                            pRow.addView(
                                    makeWatchPill(
                                            (sVal / 60) + "m",
                                            sel ? GOLD_BG : 0xCC1A222A,
                                            sel ? GOLD_FG : Color.WHITE,
                                            9.8f,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    running[0] = false;
                                                    clockHandler.removeCallbacks(tick);
                                                    presetSec[0] = sVal;
                                                    remSec[0] = sVal;
                                                    sp.edit().putInt("v83_sub_preset", sVal).apply();
                                                    haptics.crownTick();
                                                    rebuild[0].run();
                                                }
                                            }),
                                    new LinearLayout.LayoutParams(
                                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        }
                        col.addView(pRow);
                        col.addView(spaceV(4));

                        col.addView(
                                makeWatchPill(
                                        running[0] ? "⏸ Pause Buzzer" : "▶ Start Auto-Buzzer",
                                        0xFF1F6E43,
                                        Color.WHITE,
                                        10.6f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                running[0] = !running[0];
                                                clockHandler.removeCallbacks(tick);
                                                if (running[0]) {
                                                    clockHandler.postDelayed(tick, 1000L);
                                                }
                                                haptics.buttonClick();
                                                rebuild[0].run();
                                            }
                                        }));
                        col.addView(spaceV(4));

                        col.addView(
                                makeWatchPill(
                                        "Auto-Loop Platoons: " + (autoLoop[0] ? "ON ✓" : "OFF"),
                                        autoLoop[0] ? 0xCC142B22 : 0xCC1E2730,
                                        autoLoop[0] ? 0xFF50E39A : Color.WHITE,
                                        9.8f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                autoLoop[0] = !autoLoop[0];
                                                sp.edit()
                                                        .putBoolean("v83_sub_autoloop", autoLoop[0])
                                                        .apply();
                                                haptics.buttonClick();
                                                rebuild[0].run();
                                            }
                                        }));
                        col.addView(spaceV(4));

                        col.addView(
                                makeWatchPill(
                                        "Reset Rotations (0)",
                                        0xCC2B161E,
                                        0xFFFF5C6C,
                                        9.5f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                running[0] = false;
                                                clockHandler.removeCallbacks(tick);
                                                completed[0] = 0;
                                                platIdx[0] = 0;
                                                remSec[0] = presetSec[0];
                                                sp.edit()
                                                        .putInt("v83_sub_plat_idx", 0)
                                                        .putInt("v83_sub_completed", 0)
                                                        .apply();
                                                haptics.buttonClick();
                                                rebuild[0].run();
                                            }
                                        }));
                    }
                };
        rebuild[0].run();
        dlg.setContentView(sv);
        dlg.show();
    }

    // 2. WATCH 4 GIANT FULL-SCREEN 1 • 2 • 3 • 4 DOWN-BOX MODE (TAP + ROTATING CROWN)
    private void showWatchGiantDownBoxDialog() {
        final Dialog dlg = new Dialog(this, android.R.style.Theme_DeviceDefault_NoActionBar);
        final FootballRulesEngine.LevelSpec lvl = FootballRulesEngine.getLevelById(game.levelId);
        final FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);
        root.setFocusable(true);
        root.setFocusableInTouchMode(true);
        final float[] crownAcc = {0f};
        final Runnable[] rebuild = new Runnable[1];

        root.setOnGenericMotionListener(
                new View.OnGenericMotionListener() {
                    @Override
                    public boolean onGenericMotion(View v, MotionEvent event) {
                        if (event.getAction() == MotionEvent.ACTION_SCROLL
                                && event.isFromSource(InputDevice.SOURCE_ROTARY_ENCODER)) {
                            float delta = -event.getAxisValue(MotionEvent.AXIS_SCROLL);
                            crownAcc[0] += delta;
                            if (Math.abs(crownAcc[0]) >= 0.45f) {
                                int step = crownAcc[0] > 0 ? 1 : -1;
                                crownAcc[0] = 0f;
                                pushWatchUndo();
                                int nextD = game.down + step;
                                if (nextD > 4) nextD = 1;
                                if (nextD < 1) nextD = 4;
                                game.down = nextD;
                                haptics.crownTick();
                                persistAndSync();
                                renderCurrentFace();
                                rebuild[0].run();
                            }
                            return true;
                        }
                        return false;
                    }
                });

        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        root.removeAllViews();
                        int pad = computeCircularSafePad();
                        int d = Math.max(1, Math.min(4, game.down));
                        int colAcc = d == 4 ? 0xFFFF5C6C : (d == 3 ? GOLD_BG : 0xFF50E39A);

                        LinearLayout box = new LinearLayout(WatchMainActivity.this);
                        box.setOrientation(LinearLayout.VERTICAL);
                        box.setGravity(Gravity.CENTER);
                        box.setPadding(pad, pad, pad, pad);
                        box.setBackground(
                                UiTheme.roundedShape(
                                        WatchMainActivity.this,
                                        Color.BLACK,
                                        999f,
                                        colAcc,
                                        2.8f));

                        String poss =
                                abbreviateTeam(
                                        "away".equals(game.possession)
                                                ? game.awayName
                                                : game.homeName);
                        TextView tvTop =
                                makeWatchText(
                                        poss + "  •  " + shortDownAndSpot(),
                                        10.2f,
                                        GOLD_BG,
                                        true);
                        tvTop.setGravity(Gravity.CENTER);
                        box.addView(tvTop);

                        TextView tvGiant =
                                makeWatchText(String.valueOf(d), 76f, colAcc, true);
                        ProStudioUi.applyTabularDisplay(tvGiant, 0.0f);
                        tvGiant.setIncludeFontPadding(false);
                        tvGiant.setGravity(Gravity.CENTER);
                        tvGiant.setOnClickListener(
                                new View.OnClickListener() {
                                    @Override
                                    public void onClick(View v) {
                                        advanceNextDown();
                                        rebuild[0].run();
                                    }
                                });
                        box.addView(tvGiant);

                        LinearLayout btnRow = new LinearLayout(WatchMainActivity.this);
                        btnRow.setOrientation(LinearLayout.HORIZONTAL);
                        btnRow.setGravity(Gravity.CENTER);
                        btnRow.addView(
                                makeWatchPill(
                                        "1ST",
                                        0xFF1F6E43,
                                        Color.WHITE,
                                        9.5f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                awardFirstDown();
                                                rebuild[0].run();
                                            }
                                        }));
                        btnRow.addView(spaceH(4));
                        btnRow.addView(
                                makeWatchPill(
                                        "⇄ FLIP",
                                        0xCC182636,
                                        0xFF38BDF8,
                                        9.5f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                flipPossession();
                                                rebuild[0].run();
                                            }
                                        }));
                        btnRow.addView(spaceH(4));
                        btnRow.addView(
                                makeWatchPill(
                                        "✕",
                                        0xCC2A1A20,
                                        Color.WHITE,
                                        9.5f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                dlg.dismiss();
                                            }
                                        }));
                        box.addView(btnRow);

                        root.addView(
                                box,
                                new FrameLayout.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.MATCH_PARENT));
                        root.requestFocus();
                    }
                };
        rebuild[0].run();
        dlg.setContentView(root);
        dlg.show();
    }

    // 3. ROTATING-CROWN PENALTY ENFORCEMENT SPOT & HALF-DISTANCE CALCULATOR
    private void showWatchCrownPenaltySpotCalcDialog() {
        final Dialog dlg = new Dialog(this, android.R.style.Theme_DeviceDefault_NoActionBar);
        final LinearLayout col = makeCircularScrollColumn();
        final ScrollView sv = wrapInCircularScroll(col);
        final boolean[] againstOff = {true};
        final int[] penYds = {5};
        final int[] spotDelta = {0};
        final boolean[] autoFirst = {false};
        final boolean[] lossDown = {false};
        final float[] crownAcc = {0f};
        final Runnable[] rebuild = new Runnable[1];

        sv.setFocusable(true);
        sv.setFocusableInTouchMode(true);
        sv.setOnGenericMotionListener(
                new View.OnGenericMotionListener() {
                    @Override
                    public boolean onGenericMotion(View v, MotionEvent event) {
                        if (event.getAction() == MotionEvent.ACTION_SCROLL
                                && event.isFromSource(InputDevice.SOURCE_ROTARY_ENCODER)) {
                            float delta = -event.getAxisValue(MotionEvent.AXIS_SCROLL);
                            crownAcc[0] += delta;
                            if (Math.abs(crownAcc[0]) >= 0.45f) {
                                spotDelta[0] += (crownAcc[0] > 0 ? 1 : -1);
                                crownAcc[0] = 0f;
                                haptics.crownTick();
                                rebuild[0].run();
                            }
                            return true;
                        }
                        return false;
                    }
                });

        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        col.removeAllViews();
                        int fLen = Math.max(40, game.fieldLength);
                        boolean awayHas = "away".equals(game.possession);
                        int los = Math.max(1, Math.min(fLen - 1, game.ballOn));
                        int enfSpot =
                                Math.max(
                                        1,
                                        Math.min(
                                                fLen - 1,
                                                awayHas
                                                        ? (los + spotDelta[0])
                                                        : (los - spotDelta[0])));

                        int distGoal =
                                againstOff[0]
                                        ? (awayHas ? enfSpot : (fLen - enfSpot))
                                        : (awayHas ? (fLen - enfSpot) : enfSpot);
                        boolean movePos = againstOff[0] ? !awayHas : awayHas;
                        final boolean halfDist = (penYds[0] * 2) >= distGoal;
                        final int applied = halfDist ? Math.max(1, distGoal / 2) : penYds[0];
                        final int nextSpot =
                                Math.max(
                                        1,
                                        Math.min(
                                                fLen - 1,
                                                enfSpot + (movePos ? applied : -applied)));

                        int netGain = awayHas ? (nextSpot - los) : (los - nextSpot);
                        int cDown = Math.max(1, Math.min(4, game.down));
                        int cYtg = Math.max(1, game.yardsToGo - netGain);
                        boolean tod = false;
                        if (!againstOff[0] && (autoFirst[0] || netGain >= game.yardsToGo)) {
                            cDown = 1;
                            int rg = awayHas ? (fLen - nextSpot) : nextSpot;
                            cYtg = Math.min(10, rg);
                        } else if (againstOff[0] && lossDown[0]) {
                            if (cDown >= 4) {
                                tod = true;
                                cDown = 1;
                                cYtg = 10;
                            } else {
                                cDown++;
                            }
                        }
                        final int fDown = cDown;
                        final int fYtg = cYtg;
                        final boolean fTod = tod;

                        col.addView(
                                makeWatchPill(
                                        "‹ Back",
                                        0xCC1E2730,
                                        Color.WHITE,
                                        10f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                dlg.dismiss();
                                            }
                                        }));
                        col.addView(spaceV(4));

                        LinearLayout box = new LinearLayout(WatchMainActivity.this);
                        box.setOrientation(LinearLayout.VERTICAL);
                        box.setGravity(Gravity.CENTER);
                        box.setPadding(dp(8), dp(7), dp(8), dp(7));
                        box.setBackground(
                                UiTheme.roundedShape(
                                        WatchMainActivity.this,
                                        0xE6141B24,
                                        15f,
                                        GOLD_BG,
                                        1.4f));

                        box.addView(
                                makeWatchText(
                                        los
                                                + "y ➔ "
                                                + nextSpot
                                                + "y ("
                                                + (againstOff[0] ? "-" : "+")
                                                + applied
                                                + "y)",
                                        12.2f,
                                        0xFF50E39A,
                                        true));
                        box.addView(
                                makeWatchText(
                                        (halfDist ? "HALF-DISTANCE • " : "")
                                                + (fTod
                                                        ? "TURNOVER"
                                                        : ("Down " + fDown + " & " + fYtg)),
                                        9.4f,
                                        GOLD_BG,
                                        true));
                        box.addView(
                                makeWatchText(
                                        "Crown = Foul Spot ("
                                                + (spotDelta[0] >= 0
                                                        ? "+" + spotDelta[0]
                                                        : spotDelta[0])
                                                + "y)",
                                        9f,
                                        0xFFB8C7D9,
                                        false));
                        col.addView(box);
                        col.addView(spaceV(4));

                        LinearLayout sRow = new LinearLayout(WatchMainActivity.this);
                        sRow.setOrientation(LinearLayout.HORIZONTAL);
                        sRow.addView(
                                makeWatchPill(
                                        "OFF",
                                        againstOff[0] ? GOLD_BG : 0xCC1A222A,
                                        againstOff[0] ? GOLD_FG : Color.WHITE,
                                        10f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                againstOff[0] = true;
                                                haptics.buttonClick();
                                                rebuild[0].run();
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        sRow.addView(spaceH(4));
                        sRow.addView(
                                makeWatchPill(
                                        "DEF",
                                        !againstOff[0] ? 0xFF1F6E43 : 0xCC1A222A,
                                        Color.WHITE,
                                        10f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                againstOff[0] = false;
                                                haptics.buttonClick();
                                                rebuild[0].run();
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        col.addView(sRow);
                        col.addView(spaceV(4));

                        LinearLayout yRow = new LinearLayout(WatchMainActivity.this);
                        yRow.setOrientation(LinearLayout.HORIZONTAL);
                        final int[] yds = {5, 10, 15};
                        for (int i = 0; i < yds.length; i++) {
                            final int yv = yds[i];
                            if (i > 0) yRow.addView(spaceH(4));
                            boolean sel = penYds[0] == yv;
                            yRow.addView(
                                    makeWatchPill(
                                            yv + "y",
                                            sel ? 0xFF38BDF8 : 0xCC1A222A,
                                            sel ? GOLD_FG : Color.WHITE,
                                            10f,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    penYds[0] = yv;
                                                    haptics.crownTick();
                                                    rebuild[0].run();
                                                }
                                            }),
                                    new LinearLayout.LayoutParams(
                                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        }
                        col.addView(yRow);
                        col.addView(spaceV(4));

                        LinearLayout fRow = new LinearLayout(WatchMainActivity.this);
                        fRow.setOrientation(LinearLayout.HORIZONTAL);
                        fRow.addView(
                                makeWatchPill(
                                        lossDown[0] ? "LossDn ✓" : "LossDn",
                                        lossDown[0] ? 0xCC3B161E : 0xCC1A222A,
                                        Color.WHITE,
                                        9.3f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                lossDown[0] = !lossDown[0];
                                                rebuild[0].run();
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        fRow.addView(spaceH(4));
                        fRow.addView(
                                makeWatchPill(
                                        autoFirst[0] ? "Auto1st ✓" : "Auto1st",
                                        autoFirst[0] ? 0xFF1F6E43 : 0xCC1A222A,
                                        Color.WHITE,
                                        9.3f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                autoFirst[0] = !autoFirst[0];
                                                rebuild[0].run();
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        col.addView(fRow);
                        col.addView(spaceV(5));

                        col.addView(
                                makeWatchPill(
                                        "Enforce on Chains (" + nextSpot + "y)",
                                        0xFF1F6E43,
                                        Color.WHITE,
                                        10.5f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                pushWatchUndo();
                                                game.ballOn = nextSpot;
                                                if (fTod) {
                                                    game.possession =
                                                            "away".equals(game.possession)
                                                                    ? "home"
                                                                    : "away";
                                                    highlightedSide = game.possession;
                                                }
                                                game.down = fDown;
                                                game.yardsToGo = fYtg;
                                                haptics.refereeWhistle();
                                                persistAndSync();
                                                renderCurrentFace();
                                                dlg.dismiss();
                                                toast("Enforced -> " + nextSpot + "y");
                                            }
                                        }));
                    }
                };
        rebuild[0].run();
        dlg.setContentView(sv);
        dlg.show();
    }

    // 4. WRIST 60s / 30s TIMEOUT HUDDLE COUNTDOWN
    private void showWatchTimeoutHuddleDialog() {
        final Dialog dlg = new Dialog(this, android.R.style.Theme_DeviceDefault_NoActionBar);
        final LinearLayout col = makeCircularScrollColumn();
        final ScrollView sv = wrapInCircularScroll(col);
        final int[] preset = {60};
        final int[] rem = {60};
        final boolean[] running = {false};
        final boolean[] warned15 = {false};
        final TextView[] tvRef = new TextView[1];
        final Runnable[] rebuild = new Runnable[1];

        final Runnable tick =
                new Runnable() {
                    @Override
                    public void run() {
                        if (!running[0] || !dlg.isShowing() || isFinishing()) return;
                        if (rem[0] > 0) {
                            rem[0]--;
                            if (tvRef[0] != null) {
                                tvRef[0].setText(GameState.formatClock(rem[0]));
                            }
                            if (rem[0] == 15 && !warned15[0]) {
                                warned15[0] = true;
                                haptics.refereeWhistle();
                                toast("0:15 BREAK HUDDLE!");
                                rebuild[0].run();
                            }
                        }
                        if (rem[0] <= 0) {
                            running[0] = false;
                            haptics.expiredHorn();
                            toast("0:00 READY FOR PLAY!");
                            rebuild[0].run();
                            return;
                        }
                        clockHandler.postDelayed(this, 1000L);
                    }
                };

        dlg.setOnDismissListener(
                new android.content.DialogInterface.OnDismissListener() {
                    @Override
                    public void onDismiss(android.content.DialogInterface d) {
                        running[0] = false;
                        clockHandler.removeCallbacks(tick);
                    }
                });

        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        col.removeAllViews();
                        col.addView(
                                makeWatchPill(
                                        "‹ Back",
                                        0xCC1E2730,
                                        Color.WHITE,
                                        10f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                dlg.dismiss();
                                            }
                                        }));
                        col.addView(spaceV(4));

                        boolean urgent = rem[0] <= 15 && rem[0] > 0;
                        TextView tvClk =
                                makeWatchText(
                                        GameState.formatClock(rem[0]),
                                        32f,
                                        urgent ? 0xFFFF5C6C : 0xFF50E39A,
                                        true);
                        ProStudioUi.applyTabularDisplay(tvClk, 0.02f);
                        tvClk.setGravity(Gravity.CENTER);
                        tvRef[0] = tvClk;
                        col.addView(tvClk);

                        TextView tvNote =
                                makeWatchText(
                                        urgent ? "⚠ 15s FIRST WHISTLE" : "0:15 Whistle • 0:00 Horn",
                                        9.3f,
                                        GOLD_BG,
                                        true);
                        tvNote.setGravity(Gravity.CENTER);
                        col.addView(tvNote);
                        col.addView(spaceV(5));

                        LinearLayout pRow = new LinearLayout(WatchMainActivity.this);
                        pRow.setOrientation(LinearLayout.HORIZONTAL);
                        pRow.addView(
                                makeWatchPill(
                                        "60s Full",
                                        preset[0] == 60 ? GOLD_BG : 0xCC1A222A,
                                        preset[0] == 60 ? GOLD_FG : Color.WHITE,
                                        10f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                running[0] = false;
                                                clockHandler.removeCallbacks(tick);
                                                preset[0] = 60;
                                                rem[0] = 60;
                                                warned15[0] = false;
                                                rebuild[0].run();
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        pRow.addView(spaceH(4));
                        pRow.addView(
                                makeWatchPill(
                                        "30s Quick",
                                        preset[0] == 30 ? GOLD_BG : 0xCC1A222A,
                                        preset[0] == 30 ? GOLD_FG : Color.WHITE,
                                        10f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                running[0] = false;
                                                clockHandler.removeCallbacks(tick);
                                                preset[0] = 30;
                                                rem[0] = 30;
                                                warned15[0] = false;
                                                rebuild[0].run();
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        col.addView(pRow);
                        col.addView(spaceV(4));

                        col.addView(
                                makeWatchPill(
                                        running[0] ? "⏸ Pause Timeout" : "▶ Start Timeout",
                                        0xFF1F6E43,
                                        Color.WHITE,
                                        10.8f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                running[0] = !running[0];
                                                clockHandler.removeCallbacks(tick);
                                                if (running[0]) {
                                                    clockHandler.postDelayed(tick, 1000L);
                                                }
                                                haptics.buttonClick();
                                                rebuild[0].run();
                                            }
                                        }));
                        col.addView(spaceV(4));

                        LinearLayout toRow = new LinearLayout(WatchMainActivity.this);
                        toRow.setOrientation(LinearLayout.HORIZONTAL);
                        toRow.addView(
                                makeWatchPill(
                                        abbreviateTeam(game.awayName)
                                                + " TO ("
                                                + game.awayTimeouts
                                                + ")",
                                        0xCC182636,
                                        0xFF38BDF8,
                                        9.5f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                if (game.awayTimeouts > 0) {
                                                    pushWatchUndo();
                                                    game.awayTimeouts--;
                                                    haptics.buttonClick();
                                                    persistAndSync();
                                                    renderCurrentFace();
                                                    rebuild[0].run();
                                                }
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        toRow.addView(spaceH(4));
                        toRow.addView(
                                makeWatchPill(
                                        abbreviateTeam(game.homeName)
                                                + " TO ("
                                                + game.homeTimeouts
                                                + ")",
                                        0xCC241F10,
                                        GOLD_BG,
                                        9.5f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                if (game.homeTimeouts > 0) {
                                                    pushWatchUndo();
                                                    game.homeTimeouts--;
                                                    haptics.buttonClick();
                                                    persistAndSync();
                                                    renderCurrentFace();
                                                    rebuild[0].run();
                                                }
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        col.addView(toRow);
                    }
                };
        rebuild[0].run();
        dlg.setContentView(sv);
        dlg.show();
    }

    // 5. WATCH 4 ★ FAVORITE TEAM LIVE SCORE & RED-ZONE HAPTICS
    private void showWatchFavoriteTeamHapticsDialog() {
        final Dialog dlg = new Dialog(this, android.R.style.Theme_DeviceDefault_NoActionBar);
        final LinearLayout col = makeCircularScrollColumn();
        final ScrollView sv = wrapInCircularScroll(col);
        final SharedPreferences sp =
                getSharedPreferences("sideline_watch_v83_superpowers", MODE_PRIVATE);

        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        col.removeAllViews();
                        final boolean tdBuzz = sp.getBoolean("v83_fav_td", true);
                        final boolean rzBuzz = sp.getBoolean("v83_fav_rz", true);
                        final boolean q4Buzz = sp.getBoolean("v83_fav_4q", true);
                        final boolean starHome = sp.getBoolean("v83_star_active_home", false);
                        final boolean starAway = sp.getBoolean("v83_star_active_away", false);

                        col.addView(
                                makeWatchPill(
                                        "‹ Back",
                                        0xCC1E2730,
                                        Color.WHITE,
                                        10f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                dlg.dismiss();
                                            }
                                        }));
                        col.addView(spaceV(4));

                        TextView hdr =
                                makeWatchText("★ TEAM SCORE & RED-ZONE BUZZ", 9.8f, GOLD_BG, true);
                        hdr.setGravity(Gravity.CENTER);
                        col.addView(hdr);
                        col.addView(spaceV(4));

                        col.addView(
                                makeWatchPill(
                                        (starAway ? "★ " : "☆ ")
                                                + abbreviateTeam(game.awayName)
                                                + " Watchlist",
                                        starAway ? GOLD_BG : 0xCC1A222A,
                                        starAway ? GOLD_FG : Color.WHITE,
                                        10f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                sp.edit()
                                                        .putBoolean(
                                                                "v83_star_active_away", !starAway)
                                                        .apply();
                                                haptics.buttonClick();
                                                rebuild[0].run();
                                            }
                                        }));
                        col.addView(spaceV(4));

                        col.addView(
                                makeWatchPill(
                                        (starHome ? "★ " : "☆ ")
                                                + abbreviateTeam(game.homeName)
                                                + " Watchlist",
                                        starHome ? GOLD_BG : 0xCC1A222A,
                                        starHome ? GOLD_FG : Color.WHITE,
                                        10f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                sp.edit()
                                                        .putBoolean(
                                                                "v83_star_active_home", !starHome)
                                                        .apply();
                                                haptics.buttonClick();
                                                rebuild[0].run();
                                            }
                                        }));
                        col.addView(spaceV(4));

                        col.addView(
                                makeWatchPill(
                                        "TD Triple-Pulse: " + (tdBuzz ? "ON ✓" : "OFF"),
                                        tdBuzz ? 0xCC142B22 : 0xCC1E2730,
                                        tdBuzz ? 0xFF50E39A : Color.WHITE,
                                        9.8f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                sp.edit()
                                                        .putBoolean("v83_fav_td", !tdBuzz)
                                                        .apply();
                                                haptics.buttonClick();
                                                rebuild[0].run();
                                            }
                                        }));
                        col.addView(spaceV(4));

                        col.addView(
                                makeWatchPill(
                                        "Red-Zone Alert: " + (rzBuzz ? "ON ✓" : "OFF"),
                                        rzBuzz ? 0xCC142B22 : 0xCC1E2730,
                                        rzBuzz ? 0xFF50E39A : Color.WHITE,
                                        9.8f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                sp.edit()
                                                        .putBoolean("v83_fav_rz", !rzBuzz)
                                                        .apply();
                                                haptics.buttonClick();
                                                rebuild[0].run();
                                            }
                                        }));
                        col.addView(spaceV(4));

                        col.addView(
                                makeWatchPill(
                                        "4Q One-Score Buzz: " + (q4Buzz ? "ON ✓" : "OFF"),
                                        q4Buzz ? 0xCC142B22 : 0xCC1E2730,
                                        q4Buzz ? 0xFF50E39A : Color.WHITE,
                                        9.8f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                sp.edit()
                                                        .putBoolean("v83_fav_4q", !q4Buzz)
                                                        .apply();
                                                haptics.buttonClick();
                                                rebuild[0].run();
                                            }
                                        }));
                        col.addView(spaceV(5));

                        col.addView(
                                makeWatchPill(
                                        "Test Red-Zone & TD Wrist Buzz",
                                        0xCC182636,
                                        0xFF38BDF8,
                                        10f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                haptics.touchdownCelebration();
                                                toast("★ Wrist Alert Pattern Fired!");
                                            }
                                        }));
                    }
                };
        rebuild[0].run();
        dlg.setContentView(sv);
        dlg.show();
    }

    // 6. GLOVE-TAP QUICK RUSH / PASS SNAP TENDENCY COUNTER
    private void showWatchGloveRushPassDialog() {
        final Dialog dlg = new Dialog(this, android.R.style.Theme_DeviceDefault_NoActionBar);
        final LinearLayout col = makeCircularScrollColumn();
        final ScrollView sv = wrapInCircularScroll(col);
        final SharedPreferences sp =
                getSharedPreferences("sideline_watch_v83_superpowers", MODE_PRIVATE);

        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        col.removeAllViews();
                        final int rush = sp.getInt("v83_glove_rush", 0);
                        final int pass = sp.getInt("v83_glove_pass", 0);
                        int tot = rush + pass;
                        String pct =
                                tot == 0
                                        ? "0 / 0 SNAPS (—)"
                                        : (Math.round((rush * 100f) / tot)
                                                + "% RUN • "
                                                + (100 - Math.round((rush * 100f) / tot))
                                                + "% PASS");

                        col.addView(
                                makeWatchPill(
                                        "‹ Back",
                                        0xCC1E2730,
                                        Color.WHITE,
                                        10f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                dlg.dismiss();
                                            }
                                        }));
                        col.addView(spaceV(4));

                        TextView hdr = makeWatchText(pct, 11.2f, GOLD_BG, true);
                        ProStudioUi.applyTabularDisplay(hdr, 0.02f);
                        hdr.setGravity(Gravity.CENTER);
                        col.addView(hdr);
                        col.addView(spaceV(5));

                        LinearLayout big = new LinearLayout(WatchMainActivity.this);
                        big.setOrientation(LinearLayout.HORIZONTAL);
                        TextView bRush =
                                makeWatchPill(
                                        "RUSH\n" + rush,
                                        0xFF17452F,
                                        0xFF50E39A,
                                        13f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                sp.edit()
                                                        .putInt("v83_glove_rush", rush + 1)
                                                        .apply();
                                                haptics.crownTick();
                                                rebuild[0].run();
                                            }
                                        });
                        bRush.setSingleLine(false);
                        bRush.setMinHeight(dp(64));
                        big.addView(
                                bRush,
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        big.addView(spaceH(5));

                        TextView bPass =
                                makeWatchPill(
                                        "PASS\n" + pass,
                                        0xFF16324A,
                                        0xFF38BDF8,
                                        13f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                sp.edit()
                                                        .putInt("v83_glove_pass", pass + 1)
                                                        .apply();
                                                haptics.crownTick();
                                                rebuild[0].run();
                                            }
                                        });
                        bPass.setSingleLine(false);
                        bPass.setMinHeight(dp(64));
                        big.addView(
                                bPass,
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        col.addView(big);
                        col.addView(spaceV(5));

                        col.addView(
                                makeWatchPill(
                                        "Reset Rush / Pass (0)",
                                        0xCC2B161E,
                                        0xFFFF5C6C,
                                        9.8f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                sp.edit()
                                                        .putInt("v83_glove_rush", 0)
                                                        .putInt("v83_glove_pass", 0)
                                                        .apply();
                                                haptics.buttonClick();
                                                rebuild[0].run();
                                            }
                                        }));
                    }
                };
        rebuild[0].run();
        dlg.setContentView(sv);
        dlg.show();
    }

    // 7. 4-QUARTER MARATHON TURF OLED BATTERY-SAVER MODE
    private void showWatchMarathonBatterySaverDialog() {
        final Dialog dlg = new Dialog(this, android.R.style.Theme_DeviceDefault_NoActionBar);
        final LinearLayout col = makeCircularScrollColumn();
        final ScrollView sv = wrapInCircularScroll(col);
        final SharedPreferences sp =
                getSharedPreferences("sideline_watch_v83_superpowers", MODE_PRIVATE);

        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        col.removeAllViews();
                        final boolean dimRing = sp.getBoolean("v83_oled_dim_ring", false);
                        final boolean ecoSync = sp.getBoolean("v83_eco_sync", false);

                        col.addView(
                                makeWatchPill(
                                        "‹ Back",
                                        0xCC1E2730,
                                        Color.WHITE,
                                        10f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                dlg.dismiss();
                                            }
                                        }));
                        col.addView(spaceV(4));

                        TextView hdr =
                                makeWatchText(
                                        (dimRing || ecoSync)
                                                ? "⚡ MARATHON SAVER ACTIVE"
                                                : "4-QTR MARATHON OLED SAVER",
                                        10.2f,
                                        (dimRing || ecoSync) ? 0xFF50E39A : GOLD_BG,
                                        true);
                        hdr.setGravity(Gravity.CENTER);
                        col.addView(hdr);
                        col.addView(spaceV(4));

                        col.addView(
                                makeWatchPill(
                                        "True-Black Ring Dimmer: " + (dimRing ? "ON ✓" : "OFF"),
                                        dimRing ? 0xCC142B22 : 0xCC1E2730,
                                        dimRing ? 0xFF50E39A : Color.WHITE,
                                        9.8f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                sp.edit()
                                                        .putBoolean("v83_oled_dim_ring", !dimRing)
                                                        .apply();
                                                applyWatchMarathonRingProfile();
                                                haptics.buttonClick();
                                                rebuild[0].run();
                                            }
                                        }));
                        col.addView(spaceV(4));

                        col.addView(
                                makeWatchPill(
                                        "Eco Sync (6.5s Poll): " + (ecoSync ? "ON ✓" : "OFF"),
                                        ecoSync ? 0xCC142B22 : 0xCC1E2730,
                                        ecoSync ? 0xFF50E39A : Color.WHITE,
                                        9.8f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                sp.edit()
                                                        .putBoolean("v83_eco_sync", !ecoSync)
                                                        .apply();
                                                haptics.buttonClick();
                                                rebuild[0].run();
                                            }
                                        }));
                        col.addView(spaceV(4));

                        col.addView(
                                makeWatchPill(
                                        "Enable Full 4-Game Saver",
                                        0xFF1F6E43,
                                        Color.WHITE,
                                        10.2f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                sp.edit()
                                                        .putBoolean("v83_oled_dim_ring", true)
                                                        .putBoolean("v83_eco_sync", true)
                                                        .apply();
                                                store.setAutoAodEnabled(true);
                                                applyWatchMarathonRingProfile();
                                                haptics.buttonClick();
                                                toast("⚡ 4-Game Marathon Mode ON");
                                                rebuild[0].run();
                                            }
                                        }));
                    }
                };
        rebuild[0].run();
        dlg.setContentView(sv);
        dlg.show();
    }

    // =========================================================================
    // STANDALONE WRIST PROTEST & BYLAW CITATION CARD (Ref Tab)
    // =========================================================================
    private void showWatchProtestCitationDialog() {
        final Dialog dlg = new Dialog(this, android.R.style.Theme_DeviceDefault_NoActionBar);
        final LinearLayout col = makeCircularScrollColumn();
        final ScrollView sv = wrapInCircularScroll(col);
        final SharedPreferences sp =
                getSharedPreferences("sideline_watch_v84_compliance", MODE_PRIVATE);

        final String[][] rules = {
            {
                "BAYFL Art. XIV • 24h Protest",
                "Rule misapplication must be filed within 24 hrs ($100 fee; $250 appeal). Judgment calls not protestable."
            },
            {
                "BAYFL Mighty/JV Mites • No Blitz",
                "Max 6 on LOS; LBs/DBs stationary until snap/handoff. Illegal blitz = 15-yd foul."
            },
            {
                "BAYFL JV • 20-Yd Walk-Off Punt",
                "Mighty Mites JV & Mites JV may declare protected 20-yd Walk-Off Punt (half-dist inside opp 40)."
            },
            {
                "BAYFL Mercy (22 Opt / 35 PIAA)",
                "Running clock option at 22+ pts in 2H; mandatory PIAA running clock at 35+ pts."
            },
            {
                "BAYFL PAT (+2 Kick / +2 5-Yd)",
                "TD=6; Std Run/Pass=+1; 5-Yd Run/Pass=+2; Kicked PAT=+2; FG=+3."
            },
            {
                "NFHS 3-4 & 10-4 • Untimed/Half",
                "Period extends on accepted live-ball foul; penalty never exceeds half-distance to goal."
            }
        };
        final int[] ruleIdx = {0};

        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        col.removeAllViews();
                        col.addView(
                                makeWatchPill(
                                        "‹ Back",
                                        0xCC1E2730,
                                        Color.WHITE,
                                        10f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                dlg.dismiss();
                                            }
                                        }));
                        col.addView(spaceV(4));

                        final String snap =
                                game.getPeriodShortLabel(game.period)
                                        + " "
                                        + GameState.formatClock(game.clockSeconds)
                                        + " • "
                                        + game.awayScore
                                        + "-"
                                        + game.homeScore
                                        + " • "
                                        + game.down
                                        + "&"
                                        + game.yardsToGo
                                        + " @"
                                        + game.ballOn;
                        TextView tvSnap = makeWatchText(snap, 9.6f, 0xFF50E39A, true);
                        tvSnap.setGravity(Gravity.CENTER);
                        col.addView(tvSnap);
                        col.addView(spaceV(4));

                        final String[] cur = rules[ruleIdx[0] % rules.length];
                        TextView tvCode = makeWatchText(cur[0], 10.2f, GOLD_BG, true);
                        tvCode.setGravity(Gravity.CENTER);
                        col.addView(tvCode);
                        col.addView(spaceV(3));

                        TextView tvBody = makeWatchText(cur[1], 9.3f, 0xFFE2E8F0, false);
                        tvBody.setGravity(Gravity.CENTER);
                        col.addView(tvBody);
                        col.addView(spaceV(5));

                        col.addView(
                                makeWatchPill(
                                        "Next Rule (" + (ruleIdx[0] + 1) + "/" + rules.length + ") ›",
                                        0xCC1A2534,
                                        0xFF38BDF8,
                                        9.8f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                ruleIdx[0] = (ruleIdx[0] + 1) % rules.length;
                                                haptics.buttonClick();
                                                rebuild[0].run();
                                            }
                                        }));
                        col.addView(spaceV(4));

                        col.addView(
                                makeWatchPill(
                                        "Bookmark Protest Snapshot",
                                        GOLD_BG,
                                        GOLD_FG,
                                        9.8f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                sp.edit()
                                                        .putString(
                                                                "last_protest_bookmark",
                                                                snap + " — " + cur[0])
                                                        .apply();
                                                haptics.buttonClick();
                                                toast("Saved Protest Snapshot");
                                                rebuild[0].run();
                                            }
                                        }));

                        String saved = sp.getString("last_protest_bookmark", "");
                        if (saved != null && !saved.isEmpty()) {
                            col.addView(spaceV(4));
                            TextView tvLast =
                                    makeWatchText("Saved: " + saved, 8.8f, 0xFF9FB0C2, false);
                            tvLast.setGravity(Gravity.CENTER);
                            col.addView(tvLast);
                        }
                    }
                };
        rebuild[0].run();
        dlg.setContentView(sv);
        dlg.show();
    }

    // =========================================================================
    // STANDALONE WRIST MPR, STRIPER & BAYFL TWEENER GUARD (Coach Tab)
    // =========================================================================
    private void showWatchYouthComplianceGuardDialog() {
        final Dialog dlg = new Dialog(this, android.R.style.Theme_DeviceDefault_NoActionBar);
        final LinearLayout col = makeCircularScrollColumn();
        final ScrollView sv = wrapInCircularScroll(col);
        final SharedPreferences sp =
                getSharedPreferences("sideline_watch_v84_compliance", MODE_PRIVATE);
        final String[] mode = {"mpr"}; // "mpr" | "striper" | "tweener"
        final int[] activeSlot = {0};

        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        col.removeAllViews();
                        col.addView(
                                makeWatchPill(
                                        "‹ Back",
                                        0xCC1E2730,
                                        Color.WHITE,
                                        10f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                dlg.dismiss();
                                            }
                                        }));
                        col.addView(spaceV(4));

                        LinearLayout tabs = new LinearLayout(WatchMainActivity.this);
                        tabs.setOrientation(LinearLayout.HORIZONTAL);
                        final String[][] defs = {
                            {"mpr", "MPR"}, {"striper", "Striper"}, {"tweener", "Tweener"}
                        };
                        for (int i = 0; i < defs.length; i++) {
                            final String id = defs[i][0];
                            boolean on = id.equals(mode[0]);
                            if (i > 0) tabs.addView(spaceH(3));
                            tabs.addView(
                                    makeWatchPill(
                                            defs[i][1],
                                            on ? GOLD_BG : 0xCC16202B,
                                            on ? GOLD_FG : Color.WHITE,
                                            9.4f,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    mode[0] = id;
                                                    haptics.buttonClick();
                                                    rebuild[0].run();
                                                }
                                            }),
                                    new LinearLayout.LayoutParams(
                                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        }
                        col.addView(tabs);
                        col.addView(spaceV(5));

                        if ("mpr".equals(mode[0])) {
                            final int target = game.levelId != null && game.levelId.contains("flag") ? 8 : 6;
                            int cleared = 0;
                            for (int s = 0; s < 6; s++) {
                                if (sp.getInt("mpr_slot_snaps_" + s, 0) >= target) cleared++;
                            }
                            TextView hdr =
                                    makeWatchText(
                                            "WRIST MPR (" + cleared + "/6 MET • " + target + "-PLAY MIN)",
                                            9.6f,
                                            cleared == 6 ? 0xFF50E39A : GOLD_BG,
                                            true);
                            hdr.setGravity(Gravity.CENTER);
                            col.addView(hdr);
                            col.addView(spaceV(4));

                            for (int s = 0; s < 6; s++) {
                                final int slot = s;
                                final int jersey = sp.getInt("mpr_slot_j_" + slot, (slot + 1) * 10);
                                final int snaps = sp.getInt("mpr_slot_snaps_" + slot, 0);
                                boolean met = snaps >= target;
                                LinearLayout row = new LinearLayout(WatchMainActivity.this);
                                row.setOrientation(LinearLayout.HORIZONTAL);
                                row.addView(
                                        makeWatchPill(
                                                "#" + jersey,
                                                0xCC182230,
                                                GOLD_BG,
                                                9.5f,
                                                new View.OnClickListener() {
                                                    @Override
                                                    public void onClick(View v) {
                                                        int nextJ = (jersey % 99) + 1;
                                                        sp.edit()
                                                                .putInt("mpr_slot_j_" + slot, nextJ)
                                                                .apply();
                                                        haptics.crownTick();
                                                        rebuild[0].run();
                                                    }
                                                }),
                                        new LinearLayout.LayoutParams(
                                                0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.8f));
                                row.addView(spaceH(4));
                                row.addView(
                                        makeWatchPill(
                                                (met ? "✓ " : "+1 • ") + snaps + "/" + target,
                                                met ? 0xCC143225 : 0xCC1E2836,
                                                met ? 0xFF50E39A : Color.WHITE,
                                                9.5f,
                                                new View.OnClickListener() {
                                                    @Override
                                                    public void onClick(View v) {
                                                        sp.edit()
                                                                .putInt(
                                                                        "mpr_slot_snaps_" + slot,
                                                                        snaps + 1)
                                                                .apply();
                                                        haptics.buttonClick();
                                                        rebuild[0].run();
                                                    }
                                                }),
                                        new LinearLayout.LayoutParams(
                                                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.4f));
                                col.addView(row);
                                col.addView(spaceV(3));
                            }
                            col.addView(
                                    makeWatchPill(
                                            "Reset Snaps to 0",
                                            0xCC35161E,
                                            0xFFFF5C6C,
                                            9.4f,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    SharedPreferences.Editor ed = sp.edit();
                                                    for (int s = 0; s < 6; s++) {
                                                        ed.putInt("mpr_slot_snaps_" + s, 0);
                                                    }
                                                    ed.apply();
                                                    haptics.buttonClick();
                                                    rebuild[0].run();
                                                }
                                            }));
                        } else if ("striper".equals(mode[0])) {
                            final int slot = activeSlot[0] % 4;
                            final int jersey = sp.getInt("str_j_" + slot, 50 + slot * 5);
                            final boolean isStr = sp.getBoolean("str_on_" + slot, false);
                            final int halfTds = sp.getInt("str_tds_" + slot, 0);

                            TextView tvStatus =
                                    makeWatchText(
                                            isStr
                                                    ? ("#" + jersey + " • STRIPER (LINE ONLY)")
                                                    : (halfTds >= 2
                                                            ? ("#" + jersey + " • 2-TD HALF CAP MET")
                                                            : ("#" + jersey + " • ELIGIBLE CARRIER")),
                                            9.8f,
                                            (isStr || halfTds >= 2) ? 0xFFFF5C6C : 0xFF50E39A,
                                            true);
                            tvStatus.setGravity(Gravity.CENTER);
                            col.addView(tvStatus);
                            col.addView(spaceV(4));

                            col.addView(
                                    makeWatchPill(
                                            "Slot " + (slot + 1) + "/4 • Jersey #" + jersey + " (+1)",
                                            0xCC1A2432,
                                            Color.WHITE,
                                            9.6f,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    sp.edit()
                                                            .putInt(
                                                                    "str_j_" + slot,
                                                                    (jersey % 99) + 1)
                                                            .apply();
                                                    haptics.crownTick();
                                                    rebuild[0].run();
                                                }
                                            }));
                            col.addView(spaceV(4));

                            col.addView(
                                    makeWatchPill(
                                            isStr ? "Helmet Striper: ON" : "Set Helmet Striper",
                                            isStr ? GOLD_BG : 0xCC1D2632,
                                            isStr ? GOLD_FG : Color.WHITE,
                                            9.6f,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    sp.edit()
                                                            .putBoolean("str_on_" + slot, !isStr)
                                                            .apply();
                                                    haptics.buttonClick();
                                                    rebuild[0].run();
                                                }
                                            }));
                            col.addView(spaceV(4));

                            col.addView(
                                    makeWatchPill(
                                            "Flag Half TDs: " + halfTds + "/2 (+1)",
                                            halfTds >= 2 ? 0xCC3B151E : 0xCC142938,
                                            halfTds >= 2 ? 0xFFFF5C6C : 0xFF38BDF8,
                                            9.6f,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    sp.edit()
                                                            .putInt(
                                                                    "str_tds_" + slot,
                                                                    (halfTds + 1) % 4)
                                                            .apply();
                                                    haptics.buttonClick();
                                                    rebuild[0].run();
                                                }
                                            }));
                            col.addView(spaceV(4));

                            col.addView(
                                    makeWatchPill(
                                            "Switch Checked Slot ›",
                                            0xCC18222E,
                                            0xFF9FB0C2,
                                            9.4f,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    activeSlot[0] = (activeSlot[0] + 1) % 4;
                                                    haptics.buttonClick();
                                                    rebuild[0].run();
                                                }
                                            }));
                        } else {
                            final int vq = sp.getInt("tw_var_qtrs", 0);
                            final int jq = sp.getInt("tw_jv_qtrs", 0);
                            final boolean ej = sp.getBoolean("tw_ej_hold", false);
                            String status =
                                    ej
                                            ? "⚠ 7-DAY ART. XV HOLD"
                                            : (vq >= 3
                                                    ? "⚠ >50% VARSITY (3+ QTRS)"
                                                    : "✓ TWEENER ELIGIBLE");
                            TextView tvTw =
                                    makeWatchText(
                                            status,
                                            9.8f,
                                            ej ? 0xFFFF5C6C : (vq >= 3 ? GOLD_BG : 0xFF50E39A),
                                            true);
                            tvTw.setGravity(Gravity.CENTER);
                            col.addView(tvTw);
                            col.addView(spaceV(4));

                            col.addView(
                                    makeWatchPill(
                                            "Sun Varsity Qtrs: " + vq + "/4 (+)",
                                            0xCC142E22,
                                            0xFF50E39A,
                                            9.6f,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    sp.edit()
                                                            .putInt("tw_var_qtrs", (vq + 1) % 5)
                                                            .apply();
                                                    haptics.buttonClick();
                                                    rebuild[0].run();
                                                }
                                            }));
                            col.addView(spaceV(4));

                            col.addView(
                                    makeWatchPill(
                                            "Sat JV Qtrs: " + jq + "/4 (+)",
                                            0xCC152738,
                                            0xFF38BDF8,
                                            9.6f,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    sp.edit()
                                                            .putInt("tw_jv_qtrs", (jq + 1) % 5)
                                                            .apply();
                                                    haptics.buttonClick();
                                                    rebuild[0].run();
                                                }
                                            }));
                            col.addView(spaceV(4));

                            col.addView(
                                    makeWatchPill(
                                            ej ? "7-Day Ejection Hold: ON" : "Sat JV Ejection Hold: OFF",
                                            ej ? 0xCC3B151E : 0xCC1A222E,
                                            ej ? 0xFFFF5C6C : Color.WHITE,
                                            9.5f,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    sp.edit()
                                                            .putBoolean("tw_ej_hold", !ej)
                                                            .apply();
                                                    haptics.buttonClick();
                                                    rebuild[0].run();
                                                }
                                            }));
                        }
                    }
                };
        rebuild[0].run();
        dlg.setContentView(sv);
        dlg.show();
    }

    // =========================================================================
    // STANDALONE WRIST OC OPENING-12 SEQUENCER & DYNAMIC 2-PT CHART (Coach Tab)
    // =========================================================================
    private void showWatchOcCallAndTwoPtDialog() {
        final Dialog dlg = new Dialog(this, android.R.style.Theme_DeviceDefault_NoActionBar);
        final LinearLayout col = makeCircularScrollColumn();
        final ScrollView sv = wrapInCircularScroll(col);
        final SharedPreferences sp =
                getSharedPreferences("sideline_watch_v86_oc_intel", MODE_PRIVATE);

        final int[] tab = {0}; // 0 = Opening-12, 1 = Dynamic 2-Pt, 2 = Efficiency
        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        col.removeAllViews();
                        col.addView(
                                makeWatchPill(
                                        "‹ Back",
                                        0xCC1E2730,
                                        Color.WHITE,
                                        10f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                dlg.dismiss();
                                            }
                                        }));
                        col.addView(spaceV(4));

                        String[] tabNames = {"Opening-12", "2-Pt Chart", "Efficiency"};
                        col.addView(
                                makeWatchPill(
                                        "Mode: " + tabNames[tab[0]] + " (Tap ›)",
                                        0xCC162638,
                                        0xFF38BDF8,
                                        9.8f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                tab[0] = (tab[0] + 1) % 3;
                                                haptics.buttonClick();
                                                rebuild[0].run();
                                            }
                                        }));
                        col.addView(spaceV(4));

                        if (tab[0] == 0) {
                            final int executed = sp.getInt("op12_exec_count", 0);
                            TextView tvOp =
                                    makeWatchText(
                                            "OPENING-12 SCRIPT: " + executed + " / 12",
                                            10.2f,
                                            executed >= 12 ? 0xFF50E39A : GOLD_BG,
                                            true);
                            tvOp.setGravity(Gravity.CENTER);
                            col.addView(tvOp);
                            col.addView(spaceV(3));

                            String sit =
                                    game.down
                                            + " & "
                                            + game.yardsToGo
                                            + " @"
                                            + game.ballOn
                                            + " ("
                                            + game.getPeriodShortLabel(game.period)
                                            + ")";
                            TextView tvSit = makeWatchText(sit, 9.4f, 0xFF50E39A, true);
                            tvSit.setGravity(Gravity.CENTER);
                            col.addView(tvSit);
                            col.addView(spaceV(4));

                            col.addView(
                                    makeWatchPill(
                                            executed < 12
                                                    ? ("✓ Mark Opener #" + (executed + 1) + " Run")
                                                    : "✓ All 12 Openers Complete",
                                            GOLD_BG,
                                            GOLD_FG,
                                            9.8f,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    if (executed < 12) {
                                                        sp.edit()
                                                                .putInt(
                                                                        "op12_exec_count",
                                                                        executed + 1)
                                                                .apply();
                                                        haptics.buttonClick();
                                                        rebuild[0].run();
                                                    }
                                                }
                                            }));
                            col.addView(spaceV(4));

                            col.addView(
                                    makeWatchPill(
                                            "Reset Script (0/12)",
                                            0xCC1E2730,
                                            Color.WHITE,
                                            9.4f,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    sp.edit().putInt("op12_exec_count", 0).apply();
                                                    haptics.buttonClick();
                                                    rebuild[0].run();
                                                }
                                            }));
                        } else if (tab[0] == 1) {
                            FootballRulesEngine.LevelSpec lvl =
                                    FootballRulesEngine.getLevelById(game.levelId);
                            boolean youthKickTwo =
                                    game.levelId != null
                                            && (game.levelId.startsWith("bayfl_")
                                                    || game.levelId.contains("pop_warner")
                                                    || game.levelId.contains("ayf"));
                            final boolean homePersp = sp.getBoolean("oc_home_persp", true);
                            int diff =
                                    homePersp
                                            ? (game.homeScore - game.awayScore)
                                            : (game.awayScore - game.homeScore);
                            String team = homePersp ? game.homeName : game.awayName;

                            String rec;
                            if (youthKickTwo) {
                                rec =
                                        (diff == -1 || diff == 2 || diff == 5)
                                                ? "TAKE +1 STD 3-YD TRY"
                                                : "GO +2 (KICK PAT or 5-YD)";
                            } else {
                                rec =
                                        (diff == -18
                                                        || diff == -15
                                                        || diff == -10
                                                        || diff == -9
                                                        || diff == -8
                                                        || diff == -5
                                                        || diff == -2
                                                        || diff == 1
                                                        || diff == 5
                                                        || diff == 12)
                                                ? "GO FOR 2 (+2 TRY)"
                                                : "KICK +1 PAT";
                            }

                            TextView tvLvl =
                                    makeWatchText(
                                            team
                                                    + " ("
                                                    + (diff >= 0 ? "+" + diff : diff)
                                                    + ") • "
                                                    + lvl.shortName,
                                            9.4f,
                                            0xFF9FB0C2,
                                            true);
                            tvLvl.setGravity(Gravity.CENTER);
                            col.addView(tvLvl);
                            col.addView(spaceV(4));

                            TextView tvRec = makeWatchText(rec, 10.4f, 0xFF50E39A, true);
                            tvRec.setGravity(Gravity.CENTER);
                            col.addView(tvRec);
                            col.addView(spaceV(5));

                            col.addView(
                                    makeWatchPill(
                                            "Flip Team Perspective",
                                            0xCC172838,
                                            0xFF38BDF8,
                                            9.5f,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    sp.edit()
                                                            .putBoolean(
                                                                    "oc_home_persp", !homePersp)
                                                            .apply();
                                                    haptics.buttonClick();
                                                    rebuild[0].run();
                                                }
                                            }));
                        } else {
                            final int tot = sp.getInt("eff_tot", 0);
                            final int ok = sp.getInt("eff_ok", 0);
                            int pct = tot > 0 ? Math.round((ok * 100f) / tot) : 0;
                            String grade =
                                    tot == 0
                                            ? "—"
                                            : (pct >= 58
                                                    ? "A"
                                                    : (pct >= 48 ? "B" : (pct >= 38 ? "C" : "D")));

                            TextView tvG =
                                    makeWatchText(
                                            "GRADE "
                                                    + grade
                                                    + " • "
                                                    + (tot == 0
                                                            ? "0 Snaps"
                                                            : (pct + "% (" + ok + "/" + tot + ")")),
                                            10.2f,
                                            GOLD_BG,
                                            true);
                            tvG.setGravity(Gravity.CENTER);
                            col.addView(tvG);
                            col.addView(spaceV(4));

                            col.addView(
                                    makeWatchPill(
                                            "+ Efficient Snap (40/60/100%)",
                                            0xCC142E22,
                                            0xFF50E39A,
                                            9.5f,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    sp.edit()
                                                            .putInt("eff_tot", tot + 1)
                                                            .putInt("eff_ok", ok + 1)
                                                            .apply();
                                                    haptics.buttonClick();
                                                    rebuild[0].run();
                                                }
                                            }));
                            col.addView(spaceV(4));

                            col.addView(
                                    makeWatchPill(
                                            "+ Behind-Chains Snap",
                                            0xCC351720,
                                            0xFFFF5C6C,
                                            9.5f,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    sp.edit().putInt("eff_tot", tot + 1).apply();
                                                    haptics.buttonClick();
                                                    rebuild[0].run();
                                                }
                                            }));
                            col.addView(spaceV(4));

                            col.addView(
                                    makeWatchPill(
                                            "Reset Efficiency (0)",
                                            0xCC1E2730,
                                            Color.WHITE,
                                            9.2f,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    sp.edit()
                                                            .putInt("eff_tot", 0)
                                                            .putInt("eff_ok", 0)
                                                            .apply();
                                                    haptics.buttonClick();
                                                    rebuild[0].run();
                                                }
                                            }));
                        }
                    }
                };
        rebuild[0].run();
        dlg.setContentView(sv);
        dlg.show();
    }

    // =========================================================================
    // STANDALONE WRIST GOPRO / CAMERA HIGHLIGHT BOOKMARK TAP (Watch Tab)
    // =========================================================================
    private void showWatchHighlightBookmarkDialog() {
        final Dialog dlg = new Dialog(this, android.R.style.Theme_DeviceDefault_NoActionBar);
        final LinearLayout col = makeCircularScrollColumn();
        final ScrollView sv = wrapInCircularScroll(col);
        final SharedPreferences sp =
                getSharedPreferences("sideline_watch_v87_highlights", MODE_PRIVATE);

        final String[] tags = {"TD", "Big Run", "Deep Catch", "Pancake", "Sack/TFL", "INT/PBU"};
        final int[] tagIdx = {0};

        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        col.removeAllViews();
                        final boolean rolling = sp.getBoolean("cam_rolling", false);
                        final long startMs = sp.getLong("cam_start_ms", 0L);
                        final long accum = sp.getLong("cam_accum_sec", 0L);
                        final long elapsed =
                                rolling && startMs > 0L
                                        ? (accum
                                                + Math.max(
                                                        0L,
                                                        (System.currentTimeMillis() - startMs)
                                                                / 1000L))
                                        : accum;
                        final int count = sp.getInt("bm_count", 0);
                        final String lastBm = sp.getString("bm_last", "");

                        col.addView(
                                makeWatchPill(
                                        "‹ Back",
                                        0xCC1E2730,
                                        Color.WHITE,
                                        10f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                dlg.dismiss();
                                            }
                                        }));
                        col.addView(spaceV(4));

                        String camFmt =
                                String.format(
                                        Locale.US,
                                        "%02d:%02d:%02d",
                                        elapsed / 3600L,
                                        (elapsed % 3600L) / 60L,
                                        elapsed % 60L);
                        TextView tvCam =
                                makeWatchText(
                                        "CAM " + camFmt + " • Clips: " + count,
                                        10.2f,
                                        rolling ? 0xFF50E39A : GOLD_BG,
                                        true);
                        tvCam.setGravity(Gravity.CENTER);
                        col.addView(tvCam);
                        col.addView(spaceV(4));

                        col.addView(
                                makeWatchPill(
                                        rolling ? "Pause Cam Timer" : "▶ Start GoPro Sync",
                                        rolling ? 0xCC3B161E : 0xCC142E22,
                                        rolling ? 0xFFFF5C6C : 0xFF50E39A,
                                        9.6f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                if (rolling) {
                                                    sp.edit()
                                                            .putLong("cam_accum_sec", elapsed)
                                                            .putBoolean("cam_rolling", false)
                                                            .putLong("cam_start_ms", 0L)
                                                            .apply();
                                                } else {
                                                    sp.edit()
                                                            .putBoolean("cam_rolling", true)
                                                            .putLong(
                                                                    "cam_start_ms",
                                                                    System.currentTimeMillis())
                                                            .apply();
                                                }
                                                haptics.buttonClick();
                                                rebuild[0].run();
                                            }
                                        }));
                        col.addView(spaceV(4));

                        col.addView(
                                makeWatchPill(
                                        "Tag: " + tags[tagIdx[0]] + " (Tap ›)",
                                        0xCC162638,
                                        0xFF38BDF8,
                                        9.6f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                tagIdx[0] = (tagIdx[0] + 1) % tags.length;
                                                haptics.buttonClick();
                                                rebuild[0].run();
                                            }
                                        }));
                        col.addView(spaceV(4));

                        final String finalCamFmt = camFmt;
                        col.addView(
                                makeWatchPill(
                                        "★ Bookmark " + tags[tagIdx[0]] + " Now",
                                        GOLD_BG,
                                        GOLD_FG,
                                        10.0f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                String summary =
                                                        "["
                                                                + finalCamFmt
                                                                + "] "
                                                                + tags[tagIdx[0]]
                                                                + " ("
                                                                + game.getPeriodShortLabel(
                                                                        game.period)
                                                                + " "
                                                                + GameState.formatClock(
                                                                        game.clockSeconds)
                                                                + ")";
                                                sp.edit()
                                                        .putInt("bm_count", count + 1)
                                                        .putString("bm_last", summary)
                                                        .apply();
                                                haptics.buttonClick();
                                                toast("Saved " + summary);
                                                rebuild[0].run();
                                            }
                                        }));
                        col.addView(spaceV(4));

                        col.addView(
                                makeWatchPill(
                                        "Reset Cam & Clips (0)",
                                        0xCC1E2730,
                                        Color.WHITE,
                                        9.2f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                sp.edit().clear().apply();
                                                haptics.buttonClick();
                                                rebuild[0].run();
                                            }
                                        }));

                        if (lastBm != null && !lastBm.isEmpty()) {
                            col.addView(spaceV(4));
                            TextView tvLast =
                                    makeWatchText("Last: " + lastBm, 8.8f, 0xFF9FB0C2, false);
                            tvLast.setGravity(Gravity.CENTER);
                            col.addView(tvLast);
                        }
                    }
                };
        rebuild[0].run();
        dlg.setContentView(sv);
        dlg.show();
    }

    // =========================================================================
    // STANDALONE WRIST DUAL-FOUL, 2-UNS & OVERTIME WIZARD (Ref Tab)
    // =========================================================================
    private void showWatchProOfficiatingWizardDialog() {
        final Dialog dlg = new Dialog(this, android.R.style.Theme_DeviceDefault_NoActionBar);
        final LinearLayout col = makeCircularScrollColumn();
        final ScrollView sv = wrapInCircularScroll(col);
        final SharedPreferences sp =
                getSharedPreferences("sideline_watch_v88_pro_ref", MODE_PRIVATE);

        final int[] tab = {0}; // 0 = Dual-Foul, 1 = Sideline/2-UNS, 2 = OT Spotter
        final int[] caseIdx = {0};
        final int[] otMode = {0}; // 0 = NFHS/BAYFL 10-Yd, 1 = NCAA 25-Yd, 2 = NCAA 3OT 2-Pt (3-Yd), 3 = Flag 5-Yd

        final String[][] dualCases = {
            {"Both Live-Ball (No Turnover)", "OFFSET -> Replay Down at Prev Spot"},
            {"Change of Poss ('Clean Hands')", "Team B declines A foul -> Keep Ball"},
            {"Live Foul + Dead-Ball UNS", "DO NOT OFFSET -> Enforce Both!"},
            {"Double Dead-Ball 15-Yd UNS", "Yards Cancel -> Charge Both 1 UNS!"}
        };
        final String[] otNames = {
            "NFHS/BAYFL 10-Yd", "NCAA 1OT/2OT 25-Yd", "NCAA 3OT+ 3-Yd 2Pt", "Flag 5-Yd Shootout"
        };
        final int[] otSpots = {10, 25, 3, 5};

        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        col.removeAllViews();
                        col.addView(
                                makeWatchPill(
                                        "‹ Back",
                                        0xCC1E2730,
                                        Color.WHITE,
                                        10f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                dlg.dismiss();
                                            }
                                        }));
                        col.addView(spaceV(4));

                        String[] tabs = {"Dual-Foul", "Warn & 2-UNS", "OT Wizard"};
                        col.addView(
                                makeWatchPill(
                                        "Ref Tool: " + tabs[tab[0]] + " ›",
                                        0xCC162638,
                                        0xFF38BDF8,
                                        9.8f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                tab[0] = (tab[0] + 1) % 3;
                                                haptics.buttonClick();
                                                rebuild[0].run();
                                            }
                                        }));
                        col.addView(spaceV(4));

                        if (tab[0] == 0) {
                            String[] cur = dualCases[caseIdx[0]];
                            TextView tvT = makeWatchText(cur[0], 9.8f, GOLD_BG, true);
                            tvT.setGravity(Gravity.CENTER);
                            col.addView(tvT);
                            col.addView(spaceV(4));

                            TextView tvR = makeWatchText(cur[1], 10.2f, 0xFF50E39A, true);
                            tvR.setGravity(Gravity.CENTER);
                            col.addView(tvR);
                            col.addView(spaceV(5));

                            col.addView(
                                    makeWatchPill(
                                            "Next Dual-Foul Case ("
                                                    + (caseIdx[0] + 1)
                                                    + "/4) ›",
                                            GOLD_BG,
                                            GOLD_FG,
                                            9.6f,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    caseIdx[0] = (caseIdx[0] + 1) % 4;
                                                    haptics.buttonClick();
                                                    rebuild[0].run();
                                                }
                                            }));
                        } else if (tab[0] == 1) {
                            final int aw = sp.getInt("aw_warn", 0);
                            final int hw = sp.getInt("hm_warn", 0);
                            final int aUns = sp.getInt("aw_uns_top", 0);
                            final int hUns = sp.getInt("hm_uns_top", 0);

                            TextView tvS =
                                    makeWatchText(
                                            (aUns >= 2 || hUns >= 2)
                                                    ? "🚨 2ND UNS = EJECTION!"
                                                    : ("Warns " + aw + "-" + hw + " • Max UNS " + Math.max(aUns, hUns) + "/2"),
                                            9.8f,
                                            (aUns >= 2 || hUns >= 2) ? 0xFFFF5C6C : GOLD_BG,
                                            true);
                            tvS.setGravity(Gravity.CENTER);
                            col.addView(tvS);
                            col.addView(spaceV(4));

                            col.addView(
                                    makeWatchPill(
                                            abbreviateTeam(game.awayName)
                                                    + " Warn: "
                                                    + aw
                                                    + " (+)",
                                            0xCC162738,
                                            0xFF38BDF8,
                                            9.5f,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    sp.edit().putInt("aw_warn", aw + 1).apply();
                                                    haptics.buttonClick();
                                                    rebuild[0].run();
                                                }
                                            }));
                            col.addView(spaceV(3));

                            col.addView(
                                    makeWatchPill(
                                            abbreviateTeam(game.homeName)
                                                    + " Warn: "
                                                    + hw
                                                    + " (+)",
                                            0xCC142E22,
                                            0xFF50E39A,
                                            9.5f,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    sp.edit().putInt("hm_warn", hw + 1).apply();
                                                    haptics.buttonClick();
                                                    rebuild[0].run();
                                                }
                                            }));
                            col.addView(spaceV(3));

                            col.addView(
                                    makeWatchPill(
                                            abbreviateTeam(game.awayName)
                                                    + " Player UNS: "
                                                    + aUns
                                                    + "/2 (+)",
                                            aUns >= 2 ? 0xCC3B151E : 0xCC282010,
                                            aUns >= 2 ? 0xFFFF5C6C : GOLD_BG,
                                            9.5f,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    sp.edit()
                                                            .putInt("aw_uns_top", (aUns + 1) % 3)
                                                            .apply();
                                                    haptics.buttonClick();
                                                    rebuild[0].run();
                                                }
                                            }));
                            col.addView(spaceV(3));

                            col.addView(
                                    makeWatchPill(
                                            abbreviateTeam(game.homeName)
                                                    + " Player UNS: "
                                                    + hUns
                                                    + "/2 (+)",
                                            hUns >= 2 ? 0xCC3B151E : 0xCC282010,
                                            hUns >= 2 ? 0xFFFF5C6C : GOLD_BG,
                                            9.5f,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    sp.edit()
                                                            .putInt("hm_uns_top", (hUns + 1) % 3)
                                                            .apply();
                                                    haptics.buttonClick();
                                                    rebuild[0].run();
                                                }
                                            }));
                            col.addView(spaceV(3));

                            col.addView(
                                    makeWatchPill(
                                            "Reset Warnings & UNS (0)",
                                            0xCC1E2730,
                                            Color.WHITE,
                                            9.2f,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    sp.edit().clear().apply();
                                                    haptics.buttonClick();
                                                    rebuild[0].run();
                                                }
                                            }));
                        } else {
                            final int yd = otSpots[otMode[0]];
                            TextView tvOt =
                                    makeWatchText(
                                            otNames[otMode[0]] + " (@" + yd + "-Yd)",
                                            9.8f,
                                            GOLD_BG,
                                            true);
                            tvOt.setGravity(Gravity.CENTER);
                            col.addView(tvOt);
                            col.addView(spaceV(4));

                            col.addView(
                                    makeWatchPill(
                                            "Switch OT Format ›",
                                            0xCC162638,
                                            0xFF38BDF8,
                                            9.5f,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    otMode[0] = (otMode[0] + 1) % otNames.length;
                                                    haptics.buttonClick();
                                                    rebuild[0].run();
                                                }
                                            }));
                            col.addView(spaceV(4));

                            col.addView(
                                    makeWatchPill(
                                            "✓ Spot Live Watch Board @" + yd,
                                            0xFF1F6E43,
                                            Color.WHITE,
                                            9.8f,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    pushWatchUndo();
                                                    int fLen = Math.max(40, game.fieldLength);
                                                    game.ballOn =
                                                            "home".equals(game.possession)
                                                                    ? yd
                                                                    : Math.max(1, fLen - yd);
                                                    game.down = 1;
                                                    game.yardsToGo = Math.min(10, yd);
                                                    if (game.period <= game.totalPeriods) {
                                                        game.period = game.totalPeriods + 1;
                                                        game.ensurePeriodIndex(game.period - 1);
                                                    }
                                                    haptics.buttonClick();
                                                    persistAndSync();
                                                    renderCurrentFace();
                                                    toast("Spotted OT @" + yd + "-yd");
                                                    dlg.dismiss();
                                                }
                                            }));
                        }
                    }
                };
        rebuild[0].run();
        dlg.setContentView(sv);
        dlg.show();
    }

    // =========================================================================
    // STANDALONE WRIST 7v7 4.0s SACK CLOCK & YOUTH FLAG 7.0s PASS CLOCK (Ref Tab)
    // =========================================================================
    private void showWatch7v7AndFlagClockDialog() {
        final Dialog dlg = new Dialog(this, android.R.style.Theme_DeviceDefault_NoActionBar);
        final LinearLayout col = makeCircularScrollColumn();
        final ScrollView sv = wrapInCircularScroll(col);

        final Handler timerHandler = new Handler(Looper.getMainLooper());
        // 0 = 4.0s 7v7 Sack, 1 = 3.5s Elite 7v7, 2 = 7.0s Youth Flag Pass
        final int[] modeIdx = {0};
        final int[] modeDecis = {40, 35, 70};
        final String[] modeLabels = {"7v7 4.0s Sack", "7v7 3.5s Elite", "Flag 7.0s Pass"};
        final int[] remDecis = {40};
        final boolean[] running = {false};
        final String[] scoreSide = {"home".equals(game.possession) ? "away" : "home"}; // Defense default

        final TextView tvClock = makeWatchText("4.0s", 26f, GOLD_BG, true);
        ProStudioUi.applyTabularDisplay(tvClock, 0.01f);
        tvClock.setGravity(Gravity.CENTER);

        final Runnable[] tickTask = new Runnable[1];
        tickTask[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        if (!running[0]) return;
                        remDecis[0] = Math.max(0, remDecis[0] - 1);
                        tvClock.setText(
                                String.format(java.util.Locale.US, "%.1fs", remDecis[0] / 10.0f));
                        if (remDecis[0] == 0) {
                            running[0] = false;
                            tvClock.setTextColor(0xFFFF5C6C);
                            haptics.expiredHorn();
                            toast(
                                    modeIdx[0] == 2
                                            ? "7.0s Flag Pass Expired!"
                                            : "0.0s Coverage Sack!");
                            return;
                        }
                        tvClock.setTextColor(remDecis[0] <= 12 ? 0xFFFF5C6C : 0xFF50E39A);
                        timerHandler.postDelayed(tickTask[0], 100L);
                    }
                };

        dlg.setOnDismissListener(
                new android.content.DialogInterface.OnDismissListener() {
                    @Override
                    public void onDismiss(android.content.DialogInterface d) {
                        running[0] = false;
                        timerHandler.removeCallbacksAndMessages(null);
                    }
                });

        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        col.removeAllViews();
                        col.addView(
                                makeWatchPill(
                                        "‹ Back",
                                        0xCC1E2730,
                                        Color.WHITE,
                                        10f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                dlg.dismiss();
                                            }
                                        }));
                        col.addView(spaceV(4));

                        TextView hdr = makeWatchText(modeLabels[modeIdx[0]], 11f, GOLD_BG, true);
                        hdr.setGravity(Gravity.CENTER);
                        col.addView(hdr);

                        if (tvClock.getParent() != null) {
                            ((ViewGroup) tvClock.getParent()).removeView(tvClock);
                        }
                        col.addView(tvClock);

                        int fLen = Math.max(40, game.fieldLength);
                        int mid = fLen / 2;
                        int los = Math.max(1, Math.min(fLen - 1, game.ballOn));
                        boolean goingRight = !"home".equals(game.possession);
                        int distGoal = goingRight ? (fLen - los) : los;
                        int distMid = goingRight ? (mid - los) : (los - mid);
                        boolean noRun =
                                (distGoal > 0 && distGoal <= 5) || (distMid > 0 && distMid <= 5);
                        int coneYd = goingRight ? Math.min(fLen, los + 7) : Math.max(0, los - 7);

                        TextView tvZone =
                                makeWatchText(
                                        (noRun ? "⚠ NO-RUN ZONE • " : "✓ Run/Pass • ")
                                                + "7-Yd Cone @"
                                                + coneYd,
                                        8.8f,
                                        noRun ? 0xFFFF5C6C : 0xFF9FB0C2,
                                        true);
                        tvZone.setGravity(Gravity.CENTER);
                        col.addView(tvZone);
                        col.addView(spaceV(4));

                        col.addView(
                                makeWatchPill(
                                        running[0] ? "Pause Clock" : "▶ Snap / Start",
                                        running[0] ? 0xCC3B151E : 0xFF1F6E43,
                                        Color.WHITE,
                                        10.2f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                if (running[0]) {
                                                    running[0] = false;
                                                    timerHandler.removeCallbacksAndMessages(null);
                                                    haptics.buttonClick();
                                                } else {
                                                    if (remDecis[0] <= 0) {
                                                        remDecis[0] = modeDecis[modeIdx[0]];
                                                    }
                                                    running[0] = true;
                                                    haptics.refereeWhistle();
                                                    timerHandler.postDelayed(tickTask[0], 100L);
                                                }
                                                rebuild[0].run();
                                            }
                                        }));
                        col.addView(spaceV(3));

                        col.addView(
                                makeWatchPill(
                                        "Mode: " + modeLabels[modeIdx[0]] + " ›",
                                        0xCC162638,
                                        0xFF38BDF8,
                                        9.4f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                running[0] = false;
                                                timerHandler.removeCallbacksAndMessages(null);
                                                modeIdx[0] = (modeIdx[0] + 1) % modeDecis.length;
                                                remDecis[0] = modeDecis[modeIdx[0]];
                                                tvClock.setText(
                                                        String.format(
                                                                java.util.Locale.US,
                                                                "%.1fs",
                                                                remDecis[0] / 10.0f));
                                                tvClock.setTextColor(GOLD_BG);
                                                haptics.crownTick();
                                                rebuild[0].run();
                                            }
                                        }));
                        col.addView(spaceV(4));

                        String teamAbbr =
                                "away".equals(scoreSide[0])
                                        ? abbreviateTeam(game.awayName)
                                        : abbreviateTeam(game.homeName);
                        col.addView(
                                makeWatchPill(
                                        "Credit Team: " + teamAbbr + " (Swap)",
                                        0xCC241E10,
                                        GOLD_BG,
                                        9.2f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                scoreSide[0] =
                                                        "away".equals(scoreSide[0])
                                                                ? "home"
                                                                : "away";
                                                haptics.buttonClick();
                                                rebuild[0].run();
                                            }
                                        }));
                        col.addView(spaceV(3));

                        col.addView(
                                makeWatchPill(
                                        "+2 7v7 Def Stop (" + teamAbbr + ")",
                                        0xCC152B22,
                                        0xFF50E39A,
                                        9.4f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                recordWatchScore(
                                                        scoreSide[0],
                                                        2,
                                                        "7v7 Def Stop (+2)",
                                                        false);
                                                toast("+2 Def Stop -> " + teamAbbr);
                                                rebuild[0].run();
                                            }
                                        }));
                        col.addView(spaceV(3));

                        col.addView(
                                makeWatchPill(
                                        "+3 7v7 INT (" + teamAbbr + ")",
                                        0xCC162738,
                                        0xFF38BDF8,
                                        9.4f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                recordWatchScore(
                                                        scoreSide[0],
                                                        3,
                                                        "7v7 Interception (+3)",
                                                        false);
                                                toast("+3 INT -> " + teamAbbr);
                                                rebuild[0].run();
                                            }
                                        }));
                        col.addView(spaceV(3));

                        col.addView(
                                makeWatchPill(
                                        "+2 4.0s Sack (" + teamAbbr + ")",
                                        0xCC282010,
                                        GOLD_BG,
                                        9.4f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                recordWatchScore(
                                                        scoreSide[0],
                                                        2,
                                                        "7v7 Coverage Sack (+2)",
                                                        false);
                                                toast("+2 Sack -> " + teamAbbr);
                                                rebuild[0].run();
                                            }
                                        }));
                    }
                };
        rebuild[0].run();
        dlg.setContentView(sv);
        dlg.show();
    }

    // =========================================================================
    // WAVE 1 (v9.1.0) — CROWN YARD-LINE SCRUBBING & WRIST DRIVE / QTR TRANSITION
    // =========================================================================
    private static String formatWatchFootballSpot(int fieldLength, int ballOn, String possession) {
        int fl = Math.max(40, fieldLength);
        int mid = fl / 2;
        int ball = Math.min(fl - 1, Math.max(1, ballOn));
        if (ball == mid) return mid + " MID";
        boolean awayBall = !"home".equals(possession);
        if (awayBall) {
            return ball < mid ? ("OWN " + ball) : ("OPP " + (fl - ball));
        }
        return ball > mid ? ("OWN " + (fl - ball)) : ("OPP " + ball);
    }

    private void spotWatchLineOfScrimmageByCrown(int ydStep) {
        FootballRulesEngine.LevelSpec lvl = FootballRulesEngine.getLevelById(game.levelId);
        int fl = Math.max(40, game.fieldLength);
        int dir = "home".equals(game.possession) ? -1 : 1;
        int nextYd = Math.min(fl - 1, Math.max(1, game.ballOn + ydStep * dir));
        if (nextYd == game.ballOn) return;
        game.prevBallOn = -1;
        game.ballOn = nextYd;
        game.yardsToGo = GameState.computeDefaultYardsToGo(lvl, game.ballOn, game.possession);
        persistAndSync();
        renderCurrentFace();
    }

    private void showWatchDriveSpotAndTransitionDialog() {
        final Dialog dlg = new Dialog(this, android.R.style.Theme_DeviceDefault_NoActionBar);
        final LinearLayout col = makeCircularScrollColumn();
        final ScrollView sv = wrapInCircularScroll(col);

        final int fl = Math.max(40, game.fieldLength);
        final boolean shortField = fl <= 60;
        final String curSide = "home".equals(game.possession) ? "home" : "away";
        final String nextSide = "away".equals(curSide) ? "home" : "away";
        final String nextAbbr =
                "home".equals(nextSide)
                        ? abbreviateTeam(game.homeName)
                        : abbreviateTeam(game.awayName);
        final int[] crownYard = {Math.min(fl - 1, Math.max(1, game.ballOn))};
        final float[] dialogCrownAcc = {0f};

        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        col.removeAllViews();
                        col.addView(
                                makeWatchPill(
                                        "‹ Back",
                                        0xCC1E2730,
                                        Color.WHITE,
                                        10f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                dlg.dismiss();
                                            }
                                        }));
                        col.addView(spaceV(4));

                        TextView tvTitle =
                                makeWatchText("CROWN SPOTTER & DRIVE ⇄", 10.2f, GOLD_BG, true);
                        tvTitle.setGravity(Gravity.CENTER);
                        col.addView(tvTitle);

                        String spotTxt = formatWatchFootballSpot(fl, crownYard[0], game.possession);
                        TextView tvSpot = makeWatchText(spotTxt, 18f, 0xFF7DD3FC, true);
                        ProStudioUi.applyTabularDisplay(tvSpot, 0.01f);
                        tvSpot.setGravity(Gravity.CENTER);
                        col.addView(tvSpot);
                        col.addView(spaceV(3));

                        LinearLayout stepRow = new LinearLayout(WatchMainActivity.this);
                        stepRow.setOrientation(LinearLayout.HORIZONTAL);
                        final int[] steps = {-5, -1, 1, 5};
                        for (int i = 0; i < steps.length; i++) {
                            final int st = steps[i];
                            if (i > 0) stepRow.addView(spaceH(3));
                            stepRow.addView(
                                    makeWatchPill(
                                            (st > 0 ? "+" : "") + st,
                                            0xCC162432,
                                            Color.WHITE,
                                            9.5f,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    int dir =
                                                            "home".equals(game.possession) ? -1 : 1;
                                                    crownYard[0] =
                                                            Math.min(
                                                                    fl - 1,
                                                                    Math.max(
                                                                            1,
                                                                            crownYard[0]
                                                                                    + st * dir));
                                                    haptics.crownTick();
                                                    rebuild[0].run();
                                                }
                                            }),
                                    new LinearLayout.LayoutParams(
                                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        }
                        col.addView(stepRow);
                        col.addView(spaceV(4));

                        col.addView(
                                makeWatchPill(
                                        "✓ Spot 1st Down @" + spotTxt,
                                        0xFF1F6E43,
                                        Color.WHITE,
                                        9.8f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                pushWatchUndo();
                                                FootballRulesEngine.LevelSpec lvl =
                                                        FootballRulesEngine.getLevelById(
                                                                game.levelId);
                                                game.prevBallOn = -1;
                                                game.ballOn = crownYard[0];
                                                game.down = 1;
                                                game.yardsToGo =
                                                        GameState.computeDefaultYardsToGo(
                                                                lvl, game.ballOn, game.possession);
                                                resetPlayClockForLevel(lvl);
                                                haptics.buttonClick();
                                                persistAndSync();
                                                renderCurrentFace();
                                                toast("Spotted " + spotTxt);
                                                dlg.dismiss();
                                            }
                                        }));
                        col.addView(spaceV(4));

                        final int tbOwn = shortField ? 5 : 20;
                        final int tbSpot = "away".equals(nextSide) ? tbOwn : (fl - tbOwn);
                        col.addView(
                                makeWatchPill(
                                        "Touchback -> " + nextAbbr + " Own " + tbOwn,
                                        0xCC152B22,
                                        0xFF50E39A,
                                        9.5f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                applyWatchTurnoverSpot(
                                                        nextSide, tbSpot, "Touchback");
                                                dlg.dismiss();
                                            }
                                        }));
                        col.addView(spaceV(3));

                        final int puntNet = shortField ? 20 : 35;
                        int dir = "away".equals(curSide) ? 1 : -1;
                        int rawP = game.ballOn + dir * puntNet;
                        final int puntSpot =
                                (rawP <= 0 || rawP >= fl)
                                        ? tbSpot
                                        : Math.min(fl - 1, Math.max(1, rawP));
                        col.addView(
                                makeWatchPill(
                                        "Punt +" + puntNet + "y -> " + nextAbbr + " ⇄",
                                        0xCC162738,
                                        0xFF38BDF8,
                                        9.5f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                applyWatchTurnoverSpot(
                                                        nextSide,
                                                        puntSpot,
                                                        "Punt (+" + puntNet + "y)");
                                                dlg.dismiss();
                                            }
                                        }));
                        col.addView(spaceV(3));

                        col.addView(
                                makeWatchPill(
                                        "Downs Here -> " + nextAbbr + " ⇄",
                                        0xCC3B151E,
                                        0xFFFF5C6C,
                                        9.5f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                applyWatchTurnoverSpot(
                                                        nextSide,
                                                        game.ballOn,
                                                        "Turnover on Downs");
                                                dlg.dismiss();
                                            }
                                        }));
                        col.addView(spaceV(4));

                        int totalP = Math.max(2, game.totalPeriods);
                        boolean isHalf = game.period == (totalP / 2);
                        if (game.period < totalP) {
                            col.addView(
                                    makeWatchPill(
                                            isHalf
                                                    ? "✓ Halftime -> 2H (Reset TOs)"
                                                    : ("✓ Advance -> P" + (game.period + 1)),
                                            GOLD_BG,
                                            GOLD_FG,
                                            9.6f,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    advanceQuarterOrHalfAutomatically();
                                                    dlg.dismiss();
                                                }
                                            }));
                        }
                    }
                };

        sv.setFocusable(true);
        sv.setFocusableInTouchMode(true);
        sv.setOnGenericMotionListener(
                new View.OnGenericMotionListener() {
                    @Override
                    public boolean onGenericMotion(View v, MotionEvent event) {
                        if (event.getAction() == MotionEvent.ACTION_SCROLL
                                && event.isFromSource(InputDevice.SOURCE_ROTARY_ENCODER)) {
                            float delta = -event.getAxisValue(MotionEvent.AXIS_SCROLL);
                            dialogCrownAcc[0] += delta;
                            if (Math.abs(dialogCrownAcc[0]) >= 0.42f) {
                                int step = dialogCrownAcc[0] > 0 ? 1 : -1;
                                dialogCrownAcc[0] = 0f;
                                int dir = "home".equals(game.possession) ? -1 : 1;
                                crownYard[0] =
                                        Math.min(fl - 1, Math.max(1, crownYard[0] + step * dir));
                                haptics.crownTick();
                                rebuild[0].run();
                            }
                            return true;
                        }
                        return false;
                    }
                });

        rebuild[0].run();
        dlg.setContentView(sv);
        dlg.show();
        sv.requestFocus();
    }

    private void applyWatchTurnoverSpot(String nextSide, int nextBallOn, String label) {
        pushWatchUndo();
        FootballRulesEngine.LevelSpec lvl = FootballRulesEngine.getLevelById(game.levelId);
        game.possession = nextSide;
        highlightedSide = nextSide;
        game.prevBallOn = -1;
        game.ballOn = Math.min(game.fieldLength - 1, Math.max(1, nextBallOn));
        game.down = 1;
        game.yardsToGo = GameState.computeDefaultYardsToGo(lvl, game.ballOn, nextSide);
        resetPlayClockForLevel(lvl);
        haptics.refereeWhistle();
        persistAndSync();
        renderCurrentFace();
        toast(label + " -> " + formatWatchFootballSpot(game.fieldLength, game.ballOn, nextSide));
    }

    // =========================================================================
    // WAVE 2 (v9.2.0) — STANDALONE WRIST DC FORMATION TENDENCY & 3RD-DOWN STOP GRADE
    // =========================================================================
    private void showWatchDcWarRoomDialog() {
        final Dialog dlg = new Dialog(this, android.R.style.Theme_DeviceDefault_NoActionBar);
        final LinearLayout col = makeCircularScrollColumn();
        final ScrollView sv = wrapInCircularScroll(col);
        final SharedPreferences sp =
                getSharedPreferences("sideline_watch_v92_dc_warroom", MODE_PRIVATE);

        final String[] forms = {"Trips 3x1", "Doubles 2x2", "Empty 3x2", "I-Form", "Wing-T", "Heavy"};
        final int[] fIdx = {0};

        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        col.removeAllViews();
                        col.addView(
                                makeWatchPill(
                                        "‹ Back",
                                        0xCC1E2730,
                                        Color.WHITE,
                                        10f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                dlg.dismiss();
                                            }
                                        }));
                        col.addView(spaceV(4));

                        TextView hdr =
                                makeWatchText("DC TENDENCY & 3RD DOWN", 10.2f, GOLD_BG, true);
                        hdr.setGravity(Gravity.CENTER);
                        col.addView(hdr);
                        col.addView(spaceV(3));

                        final String keyRun = "fm_" + fIdx[0] + "_r";
                        final String keyPass = "fm_" + fIdx[0] + "_p";
                        final int runs = sp.getInt(keyRun, 0);
                        final int passes = sp.getInt(keyPass, 0);
                        int tot = runs + passes;
                        String tendTxt =
                                tot == 0
                                        ? "0 snaps logged"
                                        : ("Run "
                                                + Math.round((runs * 100f) / tot)
                                                + "% ("
                                                + runs
                                                + ") • Pass "
                                                + (100 - Math.round((runs * 100f) / tot))
                                                + "% ("
                                                + passes
                                                + ")");

                        col.addView(
                                makeWatchPill(
                                        "Set: " + forms[fIdx[0]] + " ›",
                                        0xCC162638,
                                        0xFF38BDF8,
                                        9.8f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                fIdx[0] = (fIdx[0] + 1) % forms.length;
                                                haptics.crownTick();
                                                rebuild[0].run();
                                            }
                                        }));
                        col.addView(spaceV(2));

                        TextView tvTend = makeWatchText(tendTxt, 9.4f, Color.WHITE, true);
                        tvTend.setGravity(Gravity.CENTER);
                        col.addView(tvTend);
                        col.addView(spaceV(4));

                        LinearLayout rpRow = new LinearLayout(WatchMainActivity.this);
                        rpRow.setOrientation(LinearLayout.HORIZONTAL);
                        rpRow.addView(
                                makeWatchPill(
                                        "+ RUN",
                                        0xFF1F6E43,
                                        Color.WHITE,
                                        9.8f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                sp.edit().putInt(keyRun, runs + 1).apply();
                                                haptics.buttonClick();
                                                rebuild[0].run();
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        rpRow.addView(spaceH(4));
                        rpRow.addView(
                                makeWatchPill(
                                        "+ PASS",
                                        0xFF174F78,
                                        Color.WHITE,
                                        9.8f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                sp.edit().putInt(keyPass, passes + 1).apply();
                                                haptics.buttonClick();
                                                rebuild[0].run();
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        col.addView(rpRow);
                        col.addView(spaceV(5));

                        final int stops = sp.getInt("dc_3d_stops", 0);
                        final int conv = sp.getInt("dc_3d_conv", 0);
                        int mTot = stops + conv;
                        String grade = "—";
                        int gCol = 0xFF9FB0C2;
                        if (mTot > 0) {
                            int pct = Math.round((stops * 100f) / mTot);
                            if (pct >= 70) {
                                grade = "A+ (" + pct + "%)";
                                gCol = 0xFF50E39A;
                            } else if (pct >= 62) {
                                grade = "A (" + pct + "%)";
                                gCol = 0xFF50E39A;
                            } else if (pct >= 54) {
                                grade = "B (" + pct + "%)";
                                gCol = GOLD_BG;
                            } else if (pct >= 45) {
                                grade = "C (" + pct + "%)";
                                gCol = 0xFF38BDF8;
                            } else {
                                grade = "D (" + pct + "%)";
                                gCol = 0xFFFF5C6C;
                            }
                        }

                        TextView tv3d =
                                makeWatchText(
                                        "3rd Down: " + stops + "/" + mTot + " • " + grade,
                                        9.8f,
                                        gCol,
                                        true);
                        tv3d.setGravity(Gravity.CENTER);
                        col.addView(tv3d);
                        col.addView(spaceV(3));

                        LinearLayout stRow = new LinearLayout(WatchMainActivity.this);
                        stRow.setOrientation(LinearLayout.HORIZONTAL);
                        stRow.addView(
                                makeWatchPill(
                                        "+ Stop!",
                                        0xCC142E22,
                                        0xFF50E39A,
                                        9.5f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                sp.edit().putInt("dc_3d_stops", stops + 1).apply();
                                                haptics.buttonClick();
                                                rebuild[0].run();
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        stRow.addView(spaceH(4));
                        stRow.addView(
                                makeWatchPill(
                                        "+ Allowed",
                                        0xCC3B151E,
                                        0xFFFF5C6C,
                                        9.5f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                sp.edit().putInt("dc_3d_conv", conv + 1).apply();
                                                haptics.buttonClick();
                                                rebuild[0].run();
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        col.addView(stRow);
                        col.addView(spaceV(4));

                        col.addView(
                                makeWatchPill(
                                        "Reset DC Log (0)",
                                        0xCC1E2730,
                                        Color.WHITE,
                                        9.2f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                sp.edit().clear().apply();
                                                haptics.buttonClick();
                                                rebuild[0].run();
                                            }
                                        }));
                    }
                };

        rebuild[0].run();
        dlg.setContentView(sv);
        dlg.show();
    }

    // =========================================================================
    // WAVE 3 (v9.3.0) — WRIST SPECIAL TEAMS SNAP-HOLD-KICK 1.30s & PUNT WALK-OFF
    // =========================================================================
    private void showWatchSpecialTeamsStopwatchDialog() {
        final Dialog dlg = new Dialog(this, android.R.style.Theme_DeviceDefault_NoActionBar);
        final LinearLayout col = makeCircularScrollColumn();
        final ScrollView sv = wrapInCircularScroll(col);
        final SharedPreferences sp =
                getSharedPreferences("sideline_watch_v93_special_teams", MODE_PRIVATE);

        final Handler stHandler = new Handler(Looper.getMainLooper());
        // mode: 0 = FG/PAT (1.30s), 1 = Punt (2.00s)
        final int[] mode = {0};
        // phase: 0 = idle, 1 = snapped (waiting hold/catch), 2 = held (waiting kick), 3 = done
        final int[] phase = {0};
        final long[] tSnap = {0L};
        final long[] tHold = {0L};
        final long[] tKick = {0L};

        final TextView tvClock = makeWatchText("0.00s", 19.5f, GOLD_BG, true);
        tvClock.setGravity(Gravity.CENTER);
        final TextView tvSplits =
                makeWatchText("Snap: — • Hold/Kick: —", 9.0f, 0xFFB8C6D6, false);
        tvSplits.setGravity(Gravity.CENTER);

        final Runnable tickRunnable =
                new Runnable() {
                    @Override
                    public void run() {
                        if (phase[0] == 1 || phase[0] == 2) {
                            long elapsedMs = android.os.SystemClock.elapsedRealtime() - tSnap[0];
                            float sec = elapsedMs / 1000f;
                            float goal = mode[0] == 0 ? 1.30f : 2.00f;
                            tvClock.setText(String.format(Locale.US, "%.2fs", sec));
                            tvClock.setTextColor(sec <= goal ? 0xFF50E39A : 0xFFFF5C6C);
                            stHandler.postDelayed(this, 25);
                        }
                    }
                };

        dlg.setOnDismissListener(
                new android.content.DialogInterface.OnDismissListener() {
                    @Override
                    public void onDismiss(android.content.DialogInterface d) {
                        stHandler.removeCallbacksAndMessages(null);
                    }
                });

        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        col.removeAllViews();

                        TextView title =
                                makeWatchText("ST SNAP•HOLD•KICK", 10.6f, GOLD_BG, true);
                        title.setGravity(Gravity.CENTER);
                        col.addView(title);
                        col.addView(spaceV(3));

                        LinearLayout modeRow = new LinearLayout(WatchMainActivity.this);
                        modeRow.setOrientation(LinearLayout.HORIZONTAL);
                        modeRow.addView(
                                makeWatchPill(
                                        "FG 1.30s",
                                        mode[0] == 0 ? GOLD_BG : 0xCC1B2430,
                                        mode[0] == 0 ? GOLD_FG : Color.WHITE,
                                        9.2f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                stHandler.removeCallbacksAndMessages(null);
                                                mode[0] = 0;
                                                phase[0] = 0;
                                                tvClock.setText("0.00s");
                                                tvClock.setTextColor(GOLD_BG);
                                                tvSplits.setText("Snap: — • Hold/Kick: —");
                                                haptics.buttonClick();
                                                rebuild[0].run();
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        modeRow.addView(spaceH(4));
                        modeRow.addView(
                                makeWatchPill(
                                        "Punt 2.00s",
                                        mode[0] == 1 ? GOLD_BG : 0xCC1B2430,
                                        mode[0] == 1 ? GOLD_FG : Color.WHITE,
                                        9.2f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                stHandler.removeCallbacksAndMessages(null);
                                                mode[0] = 1;
                                                phase[0] = 0;
                                                tvClock.setText("0.00s");
                                                tvClock.setTextColor(GOLD_BG);
                                                tvSplits.setText("Snap: — • Catch/Kick: —");
                                                haptics.buttonClick();
                                                rebuild[0].run();
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        col.addView(modeRow);
                        col.addView(spaceV(4));

                        if (tvClock.getParent() != null) {
                            ((ViewGroup) tvClock.getParent()).removeView(tvClock);
                        }
                        if (tvSplits.getParent() != null) {
                            ((ViewGroup) tvSplits.getParent()).removeView(tvSplits);
                        }
                        col.addView(tvClock);
                        col.addView(tvSplits);
                        col.addView(spaceV(4));

                        String actionLabel;
                        int actionBg;
                        int actionFg;
                        if (phase[0] == 0 || phase[0] == 3) {
                            actionLabel = phase[0] == 3 ? "NEW REP: 1. SNAP!" : "1. SNAP! (START)";
                            actionBg = 0xFF14532D;
                            actionFg = 0xFF50E39A;
                        } else if (phase[0] == 1) {
                            actionLabel = mode[0] == 0 ? "2. HOLD DOWN!" : "2. CATCH!";
                            actionBg = GOLD_BG;
                            actionFg = GOLD_FG;
                        } else {
                            actionLabel = "3. KICK IMPACT!";
                            actionBg = 0xFF7F1D1D;
                            actionFg = Color.WHITE;
                        }

                        col.addView(
                                makeWatchPill(
                                        actionLabel,
                                        actionBg,
                                        actionFg,
                                        10.4f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                long now = android.os.SystemClock.elapsedRealtime();
                                                if (phase[0] == 0 || phase[0] == 3) {
                                                    tSnap[0] = now;
                                                    tHold[0] = 0L;
                                                    tKick[0] = 0L;
                                                    phase[0] = 1;
                                                    haptics.buttonClick();
                                                    stHandler.removeCallbacksAndMessages(null);
                                                    stHandler.post(tickRunnable);
                                                    rebuild[0].run();
                                                } else if (phase[0] == 1) {
                                                    tHold[0] = now;
                                                    phase[0] = 2;
                                                    float s1 = (tHold[0] - tSnap[0]) / 1000f;
                                                    tvSplits.setText(
                                                            String.format(
                                                                    Locale.US,
                                                                    "Snap: %.2fs • Kick: ...",
                                                                    s1));
                                                    haptics.crownTick();
                                                    rebuild[0].run();
                                                } else if (phase[0] == 2) {
                                                    tKick[0] = now;
                                                    phase[0] = 3;
                                                    stHandler.removeCallbacksAndMessages(null);
                                                    float s1 = (tHold[0] - tSnap[0]) / 1000f;
                                                    float s2 = (tKick[0] - tHold[0]) / 1000f;
                                                    float tot = (tKick[0] - tSnap[0]) / 1000f;
                                                    float goal = mode[0] == 0 ? 1.30f : 2.00f;
                                                    boolean ok = tot <= goal;
                                                    tvClock.setText(
                                                            String.format(
                                                                    Locale.US,
                                                                    "%.2fs %s",
                                                                    tot,
                                                                    ok ? "✓" : "▲"));
                                                    tvClock.setTextColor(
                                                            ok ? 0xFF50E39A : 0xFFFF5C6C);
                                                    tvSplits.setText(
                                                            String.format(
                                                                    Locale.US,
                                                                    "Snap %.2fs + Op %.2fs",
                                                                    s1,
                                                                    s2));
                                                    int reps = sp.getInt("st_reps", 0) + 1;
                                                    int hits =
                                                            sp.getInt("st_hits", 0) + (ok ? 1 : 0);
                                                    sp.edit()
                                                            .putInt("st_reps", reps)
                                                            .putInt("st_hits", hits)
                                                            .apply();
                                                    if (ok) {
                                                        haptics.buttonClick();
                                                    } else {
                                                        haptics.expiredHorn();
                                                    }
                                                    rebuild[0].run();
                                                }
                                            }
                                        }));
                        col.addView(spaceV(4));

                        int reps = sp.getInt("st_reps", 0);
                        int hits = sp.getInt("st_hits", 0);
                        TextView tvRepSummary =
                                makeWatchText(
                                        "On-Target Reps: " + hits + "/" + reps,
                                        9.3f,
                                        reps > 0 ? 0xFF50E39A : 0xFF9FB0C2,
                                        true);
                        tvRepSummary.setGravity(Gravity.CENTER);
                        col.addView(tvRepSummary);
                        col.addView(spaceV(5));

                        // Declared Youth Punt Walk-Off (+20 / +25 / +30 yds)
                        TextView tvWalkHdr =
                                makeWatchText(
                                        "YOUTH PUNT WALK-OFF ⇄",
                                        9.5f,
                                        GOLD_BG,
                                        true);
                        tvWalkHdr.setGravity(Gravity.CENTER);
                        col.addView(tvWalkHdr);
                        col.addView(spaceV(3));

                        final int fl = Math.max(40, game.fieldLength);
                        final String nextSide =
                                "away".equals(game.possession) ? "home" : "away";
                        final int dir = "away".equals(game.possession) ? 1 : -1;
                        final int minPin = fl <= 60 ? 5 : 10;

                        LinearLayout wkRow = new LinearLayout(WatchMainActivity.this);
                        wkRow.setOrientation(LinearLayout.HORIZONTAL);
                        int[] walkYds = {20, 25, 30};
                        for (int idx = 0; idx < walkYds.length; idx++) {
                            final int wy = walkYds[idx];
                            int raw = game.ballOn + dir * wy;
                            final int clamped =
                                    dir > 0
                                            ? Math.min(fl - minPin, Math.max(1, raw))
                                            : Math.max(minPin, Math.min(fl - 1, raw));
                            wkRow.addView(
                                    makeWatchPill(
                                            "+" + wy + "y",
                                            0xCC162536,
                                            0xFF38BDF8,
                                            9.4f,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    dlg.dismiss();
                                                    applyWatchTurnoverSpot(
                                                            nextSide,
                                                            clamped,
                                                            "Declared Punt +" + wy + "y");
                                                }
                                            }),
                                    new LinearLayout.LayoutParams(
                                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                            if (idx < walkYds.length - 1) wkRow.addView(spaceH(3));
                        }
                        col.addView(wkRow);
                        col.addView(spaceV(5));

                        col.addView(
                                makeWatchPill(
                                        "Reset ST Reps (0)",
                                        0xCC1E2730,
                                        Color.WHITE,
                                        9.0f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                sp.edit().clear().apply();
                                                haptics.buttonClick();
                                                rebuild[0].run();
                                            }
                                        }));
                    }
                };

        rebuild[0].run();
        dlg.setContentView(sv);
        dlg.show();
    }

    // =========================================================================
    // WAVE 5 (v10.0.0 MAJOR) — WATCH 4 V10 DUAL-PATH MESH & DEAD-ZONE QUEUE ENGINE
    // =========================================================================
    private void showWatchV10MeshAndQueueDialog() {
        final Dialog dlg = new Dialog(this, android.R.style.Theme_DeviceDefault_NoActionBar);
        final LinearLayout col = makeCircularScrollColumn();
        final ScrollView sv = wrapInCircularScroll(col);

        final String[] statusLine = {
            store.isSyncEnabled()
                    ? (store.isLastPushOnline()
                            ? "Dual-Path Online (/v10-mesh + /watch-sync)"
                            : "Dead-Zone Buffering Active")
                    : "Sync Paused — Enable below to join Mesh"
        };

        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        col.removeAllViews();

                        TextView hdr =
                                makeWatchText("V10 MESH & QUEUE", 10.6f, GOLD_BG, true);
                        hdr.setGravity(Gravity.CENTER);
                        col.addView(hdr);
                        col.addView(spaceV(3));

                        TextView pinTv =
                                makeWatchText(
                                        "PIN: " + store.formatPin(),
                                        15.5f,
                                        0xFF50E39A,
                                        true);
                        pinTv.setGravity(Gravity.CENTER);
                        col.addView(pinTv);

                        int qCount = store.getV10DeadZoneQueueCount();
                        TextView qTv =
                                makeWatchText(
                                        "Dead-Zone Outbox: " + qCount + " delta(s)",
                                        9.4f,
                                        qCount == 0 ? 0xFF9FB0C2 : GOLD_BG,
                                        true);
                        qTv.setGravity(Gravity.CENTER);
                        col.addView(qTv);

                        TextView stTv =
                                makeWatchText(statusLine[0], 8.8f, 0xFFCBD5E1, false);
                        stTv.setGravity(Gravity.CENTER);
                        col.addView(stTv);
                        col.addView(spaceV(5));

                        boolean syncOn = store.isSyncEnabled();
                        col.addView(
                                makeWatchPill(
                                        syncOn
                                                ? "● V10 Dual-Sync: ACTIVE"
                                                : "Enable V10 Dual-Sync",
                                        syncOn ? 0xFF14532D : GOLD_BG,
                                        syncOn ? 0xFF50E39A : GOLD_FG,
                                        9.8f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                boolean next = !store.isSyncEnabled();
                                                store.setSyncEnabled(next);
                                                haptics.buttonClick();
                                                if (next) {
                                                    statusLine[0] = "Connecting V10 Mesh...";
                                                    store.forceFlushV10DualSyncNow(
                                                            game,
                                                            gameClockRunning,
                                                            new Runnable() {
                                                                @Override
                                                                public void run() {
                                                                    statusLine[0] =
                                                                            store.isLastPushOnline()
                                                                                    ? "Synced to V10 Mesh!"
                                                                                    : "Offline — queued safely.";
                                                                    rebuild[0].run();
                                                                }
                                                            });
                                                } else {
                                                    statusLine[0] = "V10 Dual-Sync paused.";
                                                }
                                                renderCurrentFace();
                                                rebuild[0].run();
                                            }
                                        }));
                        col.addView(spaceV(4));

                        col.addView(
                                makeWatchPill(
                                        "Flush & Catch Up Now",
                                        0xCC163047,
                                        0xFF38BDF8,
                                        9.6f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                haptics.buttonClick();
                                                statusLine[0] = "Flushing Dual-Path Queue...";
                                                rebuild[0].run();
                                                store.forceFlushV10DualSyncNow(
                                                        game,
                                                        gameClockRunning,
                                                        new Runnable() {
                                                            @Override
                                                            public void run() {
                                                                statusLine[0] =
                                                                        store.isLastPushOnline()
                                                                                ? "Queue Flushed (0 pending)!"
                                                                                : "Still in Dead-Zone — saved.";
                                                                renderCurrentFace();
                                                                rebuild[0].run();
                                                            }
                                                        });
                                            }
                                        }));
                        col.addView(spaceV(4));

                        LinearLayout row = new LinearLayout(WatchMainActivity.this);
                        row.setOrientation(LinearLayout.HORIZONTAL);
                        row.addView(
                                makeWatchPill(
                                        "New PIN",
                                        0xCC1E2835,
                                        Color.WHITE,
                                        9.0f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                store.generateNewPin();
                                                haptics.buttonClick();
                                                statusLine[0] = "Minted new 6-digit PIN.";
                                                renderCurrentFace();
                                                rebuild[0].run();
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        row.addView(spaceH(4));
                        row.addView(
                                makeWatchPill(
                                        "Clear (0)",
                                        0xCC2A1B22,
                                        0xFFFF8A98,
                                        9.0f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                store.clearV10DeadZoneQueue();
                                                haptics.buttonClick();
                                                statusLine[0] = "Cleared Dead-Zone Outbox.";
                                                rebuild[0].run();
                                            }
                                        }),
                                new LinearLayout.LayoutParams(
                                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        col.addView(row);
                    }
                };

        rebuild[0].run();
        dlg.setContentView(sv);
        dlg.show();
    }

    // =========================================================================
    // WAVE 4 & WAVES 11–14 — PIXEL WATCH 4 STANDALONE WRIST COACH LABS
    // =========================================================================
    private void showWatchCaptainAndStriperDialog() {
        final android.content.SharedPreferences sp =
                getSharedPreferences("sideline_pw4_w32_34_v1", MODE_PRIVATE);
        final Dialog dlg = new Dialog(this, android.R.style.Theme_DeviceDefault_NoActionBar);
        final LinearLayout col = makeCircularScrollColumn();
        final ScrollView sv = wrapInCircularScroll(col);

        final String[] slots = {"Captain Slot A", "Captain Slot B", "Captain Slot C", "Captain Slot D"};
        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        col.removeAllViews();
                        TextView hdr =
                                makeWatchText("CAPTAIN & STRIPER", 10.6f, GOLD_BG, true);
                        hdr.setGravity(Gravity.CENTER);
                        col.addView(hdr);

                        FootballRulesEngine.LevelSpec lvl =
                                FootballRulesEngine.getLevelById(game.levelId);
                        TextView sub =
                                makeWatchText(
                                        lvl.shortName + " • Fair Toss Rotation",
                                        8.8f,
                                        0xFF38BDF8,
                                        true);
                        sub.setGravity(Gravity.CENTER);
                        col.addView(sub);
                        col.addView(spaceV(5));

                        for (int i = 0; i < slots.length; i++) {
                            final String key = "cap_slot_" + i;
                            final int cnt = sp.getInt(key, 0);
                            col.addView(
                                    makeWatchPill(
                                            slots[i] + ": " + cnt + "x (+1)",
                                            0xCC162638,
                                            cnt > 0 ? 0xFF50E39A : Color.WHITE,
                                            9.4f,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    haptics.buttonClick();
                                                    sp.edit().putInt(key, cnt + 1).apply();
                                                    rebuild[0].run();
                                                }
                                            }));
                            col.addView(spaceV(4));
                        }

                        TextView note =
                                makeWatchText(
                                        "Striper Reminder: X-Man / Striper linemen align interior tackle-to-tackle (no ball-carry advance).",
                                        8.4f,
                                        0xFFCBD5E1,
                                        false);
                        note.setGravity(Gravity.CENTER);
                        col.addView(note);
                        col.addView(spaceV(4));

                        col.addView(
                                makeWatchPill(
                                        "Reset Turns (0)",
                                        0xCC2A1A20,
                                        0xFFFF8A98,
                                        9.0f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                haptics.buttonClick();
                                                android.content.SharedPreferences.Editor ed =
                                                        sp.edit();
                                                for (int i = 0; i < slots.length; i++) {
                                                    ed.remove("cap_slot_" + i);
                                                }
                                                ed.apply();
                                                rebuild[0].run();
                                            }
                                        }));
                    }
                };
        rebuild[0].run();
        dlg.setContentView(sv);
        dlg.show();
    }

    private void showWatchQbDropbackMetronomeDialog() {
        final Dialog dlg = new Dialog(this, android.R.style.Theme_DeviceDefault_NoActionBar);
        final LinearLayout col = makeCircularScrollColumn();
        final ScrollView sv = wrapInCircularScroll(col);
        final Handler h = new Handler(Looper.getMainLooper());

        final String[] names = {"1-Step 0.90s", "3-Step 1.25s", "5-Step 1.80s", "PA 2.30s"};
        final float[] targets = {0.90f, 1.25f, 1.80f, 2.30f};
        final float[] hitches = {0.65f, 0.95f, 1.45f, 1.85f};
        final int[] sel = {1};
        final boolean[] running = {false};
        final long[] startMs = {0L};
        final boolean[] hitchDone = {false};
        final boolean[] relDone = {false};

        final TextView tvTime = makeWatchText("0.00s", 22f, Color.WHITE, true);
        ProStudioUi.applyTabularDisplay(tvTime, 0.02f);
        tvTime.setGravity(Gravity.CENTER);

        final TextView tvCue = makeWatchText("Tap SNAP on center snap", 9.0f, 0xFF9FB0C2, true);
        tvCue.setGravity(Gravity.CENTER);

        final Runnable tick =
                new Runnable() {
                    @Override
                    public void run() {
                        if (!running[0]) return;
                        float sec =
                                (android.os.SystemClock.elapsedRealtime() - startMs[0]) / 1000f;
                        tvTime.setText(String.format(Locale.US, "%.2fs", sec));
                        if (!hitchDone[0] && sec >= hitches[sel[0]]) {
                            hitchDone[0] = true;
                            haptics.crownTick();
                            tvCue.setTextColor(GOLD_BG);
                            tvCue.setText("PLANT / HITCH!");
                        }
                        if (!relDone[0] && sec >= targets[sel[0]]) {
                            relDone[0] = true;
                            haptics.refereeWhistle();
                            tvCue.setTextColor(0xFF50E39A);
                            tvCue.setText("BALL OUT WINDOW!");
                        }
                        h.postDelayed(this, 30L);
                    }
                };

        dlg.setOnDismissListener(
                new android.content.DialogInterface.OnDismissListener() {
                    @Override
                    public void onDismiss(android.content.DialogInterface d) {
                        running[0] = false;
                        h.removeCallbacks(tick);
                    }
                });

        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        col.removeAllViews();
                        TextView hdr =
                                makeWatchText("QB RHYTHM METRONOME", 10.4f, GOLD_BG, true);
                        hdr.setGravity(Gravity.CENTER);
                        col.addView(hdr);
                        col.addView(spaceV(3));

                        col.addView(
                                makeWatchPill(
                                        names[sel[0]] + " (Tap Preset)",
                                        0xCC16283B,
                                        0xFF38BDF8,
                                        9.4f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                running[0] = false;
                                                h.removeCallbacks(tick);
                                                sel[0] = (sel[0] + 1) % names.length;
                                                tvTime.setText("0.00s");
                                                tvCue.setText("Target " + names[sel[0]]);
                                                haptics.crownTick();
                                                rebuild[0].run();
                                            }
                                        }));
                        col.addView(spaceV(5));
                        if (tvTime.getParent() != null)
                            ((ViewGroup) tvTime.getParent()).removeView(tvTime);
                        if (tvCue.getParent() != null)
                            ((ViewGroup) tvCue.getParent()).removeView(tvCue);
                        col.addView(tvTime);
                        col.addView(tvCue);
                        col.addView(spaceV(5));

                        col.addView(
                                makeWatchPill(
                                        running[0] ? "BALL OUT! (Stop)" : "SNAP! (Start)",
                                        running[0] ? 0xFF15803D : GOLD_BG,
                                        running[0] ? Color.WHITE : GOLD_FG,
                                        10.2f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                if (!running[0]) {
                                                    running[0] = true;
                                                    hitchDone[0] = false;
                                                    relDone[0] = false;
                                                    startMs[0] =
                                                            android.os.SystemClock
                                                                    .elapsedRealtime();
                                                    haptics.buttonClick();
                                                    rebuild[0].run();
                                                    h.post(tick);
                                                } else {
                                                    running[0] = false;
                                                    h.removeCallbacks(tick);
                                                    haptics.buttonClick();
                                                    rebuild[0].run();
                                                }
                                            }
                                        }));
                    }
                };
        rebuild[0].run();
        dlg.setContentView(sv);
        dlg.show();
    }

    private void showWatchWrRouteConceptCardDialog() {
        final Dialog dlg = new Dialog(this, android.R.style.Theme_DeviceDefault_NoActionBar);
        final LinearLayout col = makeCircularScrollColumn();
        final ScrollView sv = wrapInCircularScroll(col);

        final String[][] cards = {
            {"0–9 ROUTE TREE (EVEN=IN / ODD=OUT)", "0 Hitch(5y) • 1 Flat • 2 Slant • 3 Comeback • 4 Curl • 5 Out • 6 Dig • 7 Corner • 8 Post • 9 Go"},
            {"MESH (2×2 MAN/ZONE BEATER)", "1) RB Wheel Alert -> 2) Shallow Rub Crossers at 5-6y -> 3) OTB Sit"},
            {"SAIL / 3-LEVEL FLOOD (3×1)", "1) 9-Go Clear -> 2) 12-Yd Intermediate Speed Out -> 3) Quick Flat"},
            {"FOUR VERTICALS + BENDER", "Outside 9s outside numbers; backside seam bends vs MOFC 1-High"},
            {"AIR RAID Y-CROSS", "1) Go Alert -> 2) Y-Cross climbing 18-22y -> 3) Backside Dig / Flat"},
            {"SCRAMBLE PLASTER RULES", "Near WR comes DOWN • Slot climbs DEEP OVER • RB mirrors wide Flat"}
        };
        final int[] idx = {0};

        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        col.removeAllViews();
                        TextView hdr =
                                makeWatchText("WR ROUTES & CONCEPTS", 10.2f, GOLD_BG, true);
                        hdr.setGravity(Gravity.CENTER);
                        col.addView(hdr);
                        col.addView(spaceV(4));

                        TextView t =
                                makeWatchText(cards[idx[0]][0], 9.8f, 0xFF50E39A, true);
                        t.setGravity(Gravity.CENTER);
                        col.addView(t);
                        col.addView(spaceV(4));

                        TextView b =
                                makeWatchText(cards[idx[0]][1], 9.2f, Color.WHITE, false);
                        b.setGravity(Gravity.CENTER);
                        col.addView(b);
                        col.addView(spaceV(6));

                        col.addView(
                                makeWatchPill(
                                        "Next Concept (" + (idx[0] + 1) + "/" + cards.length + ") →",
                                        GOLD_BG,
                                        GOLD_FG,
                                        9.8f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                haptics.crownTick();
                                                idx[0] = (idx[0] + 1) % cards.length;
                                                rebuild[0].run();
                                            }
                                        }));
                    }
                };
        rebuild[0].run();
        dlg.setContentView(sv);
        dlg.show();
    }

    private void showWatchSilentCountPulseDialog() {
        final Dialog dlg = new Dialog(this, android.R.style.Theme_DeviceDefault_NoActionBar);
        final LinearLayout col = makeCircularScrollColumn();
        final ScrollView sv = wrapInCircularScroll(col);
        final Handler h = new Handler(Looper.getMainLooper());
        final String[] state = {"READY FOR SILENT COUNT"};
        final int[] color = {0xFF16283B};

        dlg.setOnDismissListener(
                new android.content.DialogInterface.OnDismissListener() {
                    @Override
                    public void onDismiss(android.content.DialogInterface d) {
                        h.removeCallbacksAndMessages(null);
                    }
                });

        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        col.removeAllViews();
                        TextView hdr =
                                makeWatchText("SILENT-COUNT STROBE", 10.2f, GOLD_BG, true);
                        hdr.setGravity(Gravity.CENTER);
                        col.addView(hdr);
                        col.addView(spaceV(5));

                        col.addView(
                                makeWatchPill(
                                        state[0],
                                        color[0],
                                        Color.WHITE,
                                        10.4f,
                                        null));
                        col.addView(spaceV(6));

                        col.addView(
                                makeWatchPill(
                                        "Trigger Guard-Tap → Snap",
                                        GOLD_BG,
                                        GOLD_FG,
                                        9.8f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                h.removeCallbacksAndMessages(null);
                                                state[0] = "1. GUARD TAP — HEAD UP!";
                                                color[0] = 0xFF1D4ED8;
                                                haptics.crownTick();
                                                rebuild[0].run();
                                                h.postDelayed(
                                                        new Runnable() {
                                                            @Override
                                                            public void run() {
                                                                state[0] = "2. SET PAUSE...";
                                                                color[0] = 0xFFB45309;
                                                                haptics.crownTick();
                                                                rebuild[0].run();
                                                            }
                                                        },
                                                        650L);
                                                h.postDelayed(
                                                        new Runnable() {
                                                            @Override
                                                            public void run() {
                                                                state[0] = "3. SNAP BALL NOW!";
                                                                color[0] = 0xFF15803D;
                                                                haptics.refereeWhistle();
                                                                rebuild[0].run();
                                                            }
                                                        },
                                                        1550L);
                                            }
                                        }));
                        col.addView(spaceV(4));
                        col.addView(
                                makeWatchPill(
                                        "Hard-Count FREEZE!",
                                        0xFF7F1D1D,
                                        Color.WHITE,
                                        9.4f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                h.removeCallbacksAndMessages(null);
                                                state[0] = "FREEZE — DO NOT FLINCH!";
                                                color[0] = 0xFF991B1B;
                                                haptics.expiredHorn();
                                                rebuild[0].run();
                                            }
                                        }));
                    }
                };
        rebuild[0].run();
        dlg.setContentView(sv);
        dlg.show();
    }

    private void showWatchRbWorkloadMonitorDialog() {
        final android.content.SharedPreferences sp =
                getSharedPreferences("sideline_pw4_w32_34_v1", MODE_PRIVATE);
        final Dialog dlg = new Dialog(this, android.R.style.Theme_DeviceDefault_NoActionBar);
        final LinearLayout col = makeCircularScrollColumn();
        final ScrollView sv = wrapInCircularScroll(col);
        final String[] backs = {"RB1 Primary", "RB2 Spell", "RB3 / Jet WR"};

        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        col.removeAllViews();
                        TextView hdr =
                                makeWatchText("YOUTH RB PITCH-COUNT", 10.2f, GOLD_BG, true);
                        hdr.setGravity(Gravity.CENTER);
                        col.addView(hdr);
                        col.addView(spaceV(4));

                        for (int i = 0; i < backs.length; i++) {
                            final String key = "rb_touches_" + i;
                            final int cnt = sp.getInt(key, 0);
                            boolean high = cnt >= 15;
                            col.addView(
                                    makeWatchPill(
                                            backs[i]
                                                    + ": "
                                                    + cnt
                                                    + (high ? " (ROTATE!)" : " Touches"),
                                            high ? 0xFF7F1D1D : 0xCC152838,
                                            high ? GOLD_BG : 0xFF50E39A,
                                            9.4f,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    haptics.buttonClick();
                                                    sp.edit().putInt(key, cnt + 1).apply();
                                                    rebuild[0].run();
                                                }
                                            }));
                            col.addView(spaceV(4));
                        }

                        col.addView(
                                makeWatchPill(
                                        "Reset Touches (0)",
                                        0xCC2A1B22,
                                        0xFFFF8A98,
                                        9.0f,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                haptics.buttonClick();
                                                sp.edit()
                                                        .remove("rb_touches_0")
                                                        .remove("rb_touches_1")
                                                        .remove("rb_touches_2")
                                                        .apply();
                                                rebuild[0].run();
                                            }
                                        }));
                    }
                };
        rebuild[0].run();
        dlg.setContentView(sv);
        dlg.show();
    }
}
