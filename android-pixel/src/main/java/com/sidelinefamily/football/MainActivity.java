package com.sidelinefamily.football;

import android.Manifest;
import android.app.Activity;
import android.app.Dialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.RecognizerIntent;
import android.text.Editable;
import android.text.InputType;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 100% Standalone Native Android 18 Pixel Scorekeeper Activity.
 * Zero WebView, zero Chrome dependency, offline-first SQLite storage, custom Canvas Gridiron field,
 * dynamic team-reactive multi-stop mesh shaders, PCM referee whistle + Pixel haptics,
 * live HTTPS NFL & NCAA (D1-D3) roster importer, Smart Sideline Autopilot, Voice Play Caller,
 * Live ESPN Scoreboard Auto-Sync, Official BAYFL Youth Hub, Lock-Screen Scorebug,
 * 30m PIAA Lightning Timer, Bleacher QR Cast, Drive Chart, Season Hub, Broadcast PNG Share Card,
 * Color-Coded QB Wristband Designer, and GitHub Releases OTA Auto-Updater.
 */
public class MainActivity extends Activity {

    private static final String PREFS_NAME = "sideline_native_prefs";
    private static final String KEY_THEME_MODE = "theme_mode"; // "auto" | "day" | "night"
    private static final String KEY_UPDATE_REPO = "updateRepoSlug";
    private static final String KEY_AUTOPILOT = "sideline_autopilot_on";
    private static final int REQ_VOICE_PLAY = 418;
    private static final int REQ_POST_NOTIF = 419;
    private static final int REQ_CAMERA_HIGHLIGHT = 420;
    private static final int REQ_PICK_CARD_PHOTO = 421;
    private static final int REQ_MIC_PTT = 422;
    private static final int REQ_IMPORT_VAULT = 423;

    private static final int GOLD_BANNER_BG = 0xFFF5B324;
    private static final int GOLD_BANNER_FG = 0xFF14221B;

    private static final String[] TEAM_COLOR_PALETTE = {
        "#C44D21", "#1B5E3A", "#0E4D92", "#B31B1B", "#D97706",
        "#0F766E", "#1E293B", "#8B2635", "#2563EB", "#4D7C0F"
    };

    private SidelineDatabaseHelper dbHelper;
    private SoundHapticsEngine soundEngine;
    private EspnRosterClient rosterClient;
    private AppUpdater appUpdater;
    private SidelineSafetyAndCastManager safetyCastMgr;
    private StadiumPaAnnouncer paAnnouncer;
    private BroadcastHighlightRecorder activeHighlightRecorder;
    private Wave7LiveHubSuite.LiveHubController liveHubCtrl;
    private SharedPreferences prefs;

    // v3.4.0+ to v4.2.0 Pro Broadcast Studio UI & Wave 6 state
    private boolean driveChartExpanded = false;
    private boolean winProbExpanded = true;
    private boolean scorebugClockDrawerExpanded = false;
    private boolean fieldMoreExpanded = false;
    private boolean rosterAddExpanded = false;
    private String activeTelemetryTab = "box"; // "box" | "plays" | "win" | "drives"
    private String rulesAtlasOrgFilter = "all";
    private String pendingCardPhotoPlayerKey = "";
    private Runnable activeCardPhotoLoadedCallback = null;
    private TextView tvLightningBannerCountdown;
    private int lastBleacherReactionTotal = 0;
    private Dialog activeJumbotronDialog = null;
    private Runnable activeJumbotronSyncRunnable = null;
    private Wave6ProSuite.JumbotronFireworksView activeJumbotronFireworks = null;
    private Runnable pendingPttAfterMicGrant = null;
    private boolean jumbotronDismissedInLandscape = false;

    // GitHub Releases OTA Auto-Updater state (matching Geist Command Center)
    private boolean otaChecking = false;
    private boolean otaDownloading = false;
    private int otaDownloadProgress = 0;
    private String otaStatusMessage = "";
    private AppUpdater.ReleaseUpdateInfo latestUpdateInfo = null;
    private File pendingInstallApkFile = null;
    private Runnable activeOtaSheetRefresher = null;

    // Smart Sideline Autopilot & Live ESPN Game Auto-Sync state
    private boolean sidelineAutopilotEnabled = true;
    private String twoMinWarningFiredKey = "";
    private String liveEspnEventId = "";
    private String liveEspnLeague = "";
    private String liveEspnMatchLabel = "";
    private String lastSyncedEspnPlayId = "";
    private boolean liveEspnSyncActive = false;

    private UiTheme theme;
    private GameState game;
    private final List<String> undoStack = new ArrayList<>();

    private String activeTab = "scoreboard"; // "scoreboard" | "roster" | "games" | "rules"
    private String scoringTargetSide = "away";
    private String selectedPlayerTag = "";
    private boolean keepScreenAwake = false;

    // Active imported NFL / College rosters in memory for Away and Home
    private final Map<String, List<GameState.RosterPlayer>> loadedMatchupRosters = new HashMap<>();
    private final Map<String, String> loadedMatchupLabels = new HashMap<>();
    private String activeRosterUnitFilter = "skill";

    // Timers
    private final Handler clockHandler = new Handler(Looper.getMainLooper());
    private boolean gameClockRunning = false;
    private boolean playClockRunning = false;
    private int playClockTenths = 70;
    private boolean playClockShowTenths = true;
    private String playClockLabel = "PASS";

    private int lastRenderedAwayScore = 0;
    private int lastRenderedHomeScore = 0;

    private boolean scoreboardShortcutsExpanded = false;
    private boolean scoreboardHighlightsExpanded = false;
    private boolean rosterToolsExpanded = false;
    private boolean seasonToolsExpanded = false;

    // Root views rebuilt cleanly on theme switch
    private FrameLayout rootFrame;
    private AmbientMeshView ambientMeshView;
    private LinearLayout topBarContainer;
    private TextView liveUpdatesPill;
    private ScrollView mainScrollView;
    private LinearLayout contentColumn;
    private LinearLayout bottomDock;
    private LinearLayout activeSnackbarView;
    private String lastRenderedTab = "scoreboard";

    // Scoreboard live references for fast 10Hz timer ticks without rebuilding layout
    private TextView tvClockReadout;
    private TextView tvPlayClockCaption;
    private TextView tvPlayClockReadout;
    private TextView btnClockToggle;
    private TextView btnPlayClockToggle;
    private GridironFieldView gridironFieldView;

    private final Runnable lightningUiTick = new Runnable() {
        @Override
        public void run() {
            if (safetyCastMgr == null || !safetyCastMgr.isLightningDelayActive()) {
                if (tvLightningBannerCountdown != null) {
                    tvLightningBannerCountdown = null;
                    renderCurrentTab();
                }
                return;
            }
            int rem = safetyCastMgr.getLightningRemainingSeconds();
            if (tvLightningBannerCountdown != null) {
                tvLightningBannerCountdown.setText(
                        "⚡ PIAA / NFHS 30-MIN LIGHTNING DELAY: " + GameState.formatClock(rem)
                                + " left (Safe Resume ≥ " + safetyCastMgr.formatEarliestSafeResumeTime() + ")");
            }
            clockHandler.postDelayed(this, 1000L);
        }
    };

    private final Runnable liveEspnPollTick = new Runnable() {
        @Override
        public void run() {
            if (!liveEspnSyncActive || liveEspnEventId.isEmpty()) return;
            syncAttachedLiveEspnGameOnce(true);
            clockHandler.postDelayed(this, 20000L);
        }
    };

    private final Runnable gameClockTick = new Runnable() {
        @Override
        public void run() {
            if (!gameClockRunning) return;
            if (game.clockSeconds > 0) {
                game.clockSeconds--;

                // Autopilot Official Two-Minute Warning (NFL & NCAA end of half)
                if (sidelineAutopilotEnabled && shouldTriggerTwoMinuteWarning()) {
                    twoMinWarningFiredKey = game.period + ":" + game.title;
                    stopClocks();
                    soundEngine.playEvent("whistle");
                    if (paAnnouncer != null) {
                        paAnnouncer.triggerWristMilestoneBuzz(
                                game, "⌚ Two-Minute Warning", game.formatDownAndDistance());
                        paAnnouncer.announceMilestone(game, "Two-minute warning!");
                    }
                    appendSystemLogEntry("⏱ Official Two-Minute Warning");
                    dbHelper.saveActiveDraft(game);
                    toast("⏱ Official Two-Minute Warning!");
                    renderAllChromeAndContent();
                    return;
                }

                updateLiveClockViewsOnly();
                if (game.clockSeconds % 5 == 0) {
                    syncLockScreenAndBleacherCast();
                }
                if (game.clockSeconds == 0) {
                    stopClocks();
                    soundEngine.playEvent("horn");
                    if (paAnnouncer != null) {
                        paAnnouncer.triggerWristMilestoneBuzz(
                                game,
                                "⌚ End of " + game.getPeriodShortLabel(game.period),
                                game.awayName + " " + game.awayScore + " – " + game.homeScore + " " + game.homeName);
                    }
                    if (sidelineAutopilotEnabled) {
                        handleAutopilotPeriodExpired();
                    } else {
                        dbHelper.saveActiveDraft(game);
                        renderCurrentTab();
                    }
                    return;
                }
                clockHandler.postDelayed(this, 1000L);
            } else {
                gameClockRunning = false;
                updateLiveClockViewsOnly();
            }
        }
    };

    private final Runnable playClockTick = new Runnable() {
        @Override
        public void run() {
            if (!playClockRunning) return;
            if (playClockTenths > 0) {
                playClockTenths--;
                if (paAnnouncer != null) {
                    paAnnouncer.checkPlayClockWristHaptics(
                            game, playClockTenths, playClockShowTenths, playClockLabel);
                }
                updateLiveClockViewsOnly();
                if (playClockTenths == 0) {
                    playClockRunning = false;
                    soundEngine.playEvent("horn");
                    updateLiveClockViewsOnly();
                    return;
                }
                clockHandler.postDelayed(this, 100L);
            } else {
                playClockRunning = false;
                updateLiveClockViewsOnly();
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        configureEdgeToEdgeWindow();

        prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        sidelineAutopilotEnabled = prefs.getBoolean(KEY_AUTOPILOT, true);
        Wave10Season2027Suite.syncSavedRuleOverridesIntoEngine(this);
        dbHelper = new SidelineDatabaseHelper(this);
        soundEngine = new SoundHapticsEngine(this);
        rosterClient = new EspnRosterClient();
        appUpdater = new AppUpdater();
        safetyCastMgr = new SidelineSafetyAndCastManager(this);
        paAnnouncer = new StadiumPaAnnouncer(this);
        safetyCastMgr.setCastSyncListener(new SidelineSafetyAndCastManager.CastSyncListener() {
            @Override
            public void onCastStatusChanged(
                    boolean queuedOffline, int totalReactions, String latestReactionSummary) {
                if (totalReactions > lastBleacherReactionTotal && !latestReactionSummary.isEmpty()) {
                    lastBleacherReactionTotal = totalReactions;
                    toast("Bleacher Cheer: " + latestReactionSummary + " (" + totalReactions + ")");
                }
            }
        });
        safetyCastMgr.setCrewPttListener(new SidelineSafetyAndCastManager.CrewPttListener() {
            @Override
            public void onIncomingCrewPtt(
                    String senderName, String audioBase64, String audioMime, String quickCall) {
                String who = (senderName == null || senderName.isEmpty()) ? "Sideline Crew" : senderName;
                if (audioBase64 != null && !audioBase64.isEmpty()) {
                    Wave6ProSuite.playIncomingPttAudioClip(MainActivity.this, audioBase64, audioMime);
                    toast("Headset • " + who + " (Voice Burst)");
                } else if (quickCall != null && !quickCall.isEmpty()) {
                    Wave6ProSuite.playWalkieTalkieChirp();
                    if (paAnnouncer != null) {
                        paAnnouncer.speakDirect(who + ": " + quickCall);
                    }
                    toast("Headset • " + who + ": " + quickCall);
                }
            }
        });

        LockScreenScorebugReceiver.setLiveActionListener(
                new LockScreenScorebugReceiver.LiveActionListener() {
                    @Override
                    public void onLockScreenAction(final String action) {
                        runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                handleLockScreenNotificationAction(action);
                            }
                        });
                    }
                });

        theme = new UiTheme(resolveIsNightMode());

        GameState restored = dbHelper.loadActiveDraftOrNull();
        game = (restored != null) ? restored : GameState.createFresh("youth_flag");
        lastRenderedAwayScore = game.awayScore;
        lastRenderedHomeScore = game.homeScore;
        scoringTargetSide = game.possession;
        resetPlayClockToLevelDefault(FootballRulesEngine.getLevelById(game.levelId));

        liveHubCtrl = new Wave7LiveHubSuite.LiveHubController(
                this,
                rosterClient,
                new Wave7LiveHubSuite.HubCallbacks() {
                    @Override
                    public void onRequestReRender() {
                        renderFloatingBottomDock();
                        if ("live".equals(activeTab) || "scoreboard".equals(activeTab)) {
                            renderCurrentTab();
                        }
                    }

                    @Override
                    public void onSwitchToTab(String tabName) {
                        activeTab = tabName;
                        renderAllChromeAndContent();
                    }

                    @Override
                    public void onMirrorLiveGame(EspnRosterClient.LiveScoreboardGame gameItem) {
                        attachLiveEspnGame(gameItem);
                        activeTab = "scoreboard";
                        renderAllChromeAndContent();
                    }
                });

        buildRootScaffold();
        handleShortcutIntent(getIntent());
        renderAllChromeAndContent();
        liveHubCtrl.refreshAllAsync(true);

        if (safetyCastMgr.isLightningDelayActive()) {
            clockHandler.post(lightningUiTick);
        }
        if (safetyCastMgr.isWatchSyncEnabled()) {
            clockHandler.postDelayed(watch4SyncPollTick, 1500L);
        }
        if (safetyCastMgr.isCrewCoOpEnabled()) {
            clockHandler.postDelayed(crewCoOpPollTick, 1800L);
        }
        safetyCastMgr.fetchWeatherAsync(null, new SidelineSafetyAndCastManager.WeatherCallback() {
            @Override
            public void onWeatherLoaded(
                    SidelineSafetyAndCastManager.WeatherSnapshot snapshot, String error) {
                if (snapshot != null && gridironFieldView != null) {
                    gridironFieldView.setWindOverlay(
                            snapshot.windMph, snapshot.windDeg, snapshot.windCardinal);
                }
            }
        });

        // Auto-check GitHub Releases silently on launch (just like Geist Command Center)
        String savedRepo = getSavedUpdateRepoSlug();
        if (savedRepo.contains("/")) {
            checkForAppUpdate(savedRepo, true);
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (Wave12FlagshipSuite.handleActivityResult(requestCode, resultCode, data)) {
            return;
        }
        if (requestCode == REQ_VOICE_PLAY && resultCode == RESULT_OK && data != null) {
            ArrayList<String> results = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if (results != null && !results.isEmpty()) {
                executeVoiceTranscript(results.get(0));
            }
        } else if (requestCode == REQ_PICK_CARD_PHOTO && resultCode == RESULT_OK && data != null) {
            Uri picked = data.getData();
            if (picked != null) {
                File saved = Wave4ProSuite.saveCustomCardPhotoFromUri(
                        this, pendingCardPhotoPlayerKey, picked);
                if (saved != null) {
                    soundEngine.triggerTick();
                    toast("Athlete portrait added to Holographic Foil Card!");
                    if (activeCardPhotoLoadedCallback != null) {
                        activeCardPhotoLoadedCallback.run();
                    }
                } else {
                    toast("Could not load selected photo.");
                }
            }
        } else if (requestCode == REQ_IMPORT_VAULT && resultCode == RESULT_OK && data != null) {
            Uri picked = data.getData();
            if (picked != null) {
                try {
                    stopClocks();
                    GameState restored = Wave6ProSuite.restoreSeasonVaultFromUri(this, dbHelper, picked);
                    if (restored != null) {
                        game = restored;
                        lastRenderedAwayScore = game.awayScore;
                        lastRenderedHomeScore = game.homeScore;
                        scoringTargetSide = game.possession;
                        resetPlayClockToLevelDefault(FootballRulesEngine.getLevelById(game.levelId));
                    }
                    soundEngine.playEvent("whistle");
                    toast("Season Backup Vault restored");
                    renderAllChromeAndContent();
                } catch (Exception e) {
                    toast("Vault restore failed: " + e.getMessage());
                }
            }
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_POST_NOTIF) {
            if (grantResults != null && grantResults.length > 0
                    && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                safetyCastMgr.setLockScreenScorebugEnabled(true);
                syncLockScreenAndBleacherCast();
                toast("Lock-Screen & Watch Scorebug active");
                renderCurrentTab();
            } else {
                toast("Notification permission declined — enable in Android Settings to use Lock-Screen Scorebug.");
            }
        } else if (requestCode == REQ_CAMERA_HIGHLIGHT) {
            if (grantResults != null && grantResults.length > 0
                    && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                if (activeHighlightRecorder != null) {
                    activeHighlightRecorder.refreshCameraIfPermitted();
                }
                toast("Pixel Camera connected with live Scorebug overlay");
            } else {
                toast("Camera declined — Turf Replay Highlight MP4 mode remains ready.");
            }
        } else if (requestCode == REQ_MIC_PTT) {
            Runnable pending = pendingPttAfterMicGrant;
            pendingPttAfterMicGrant = null;
            if (grantResults != null && grantResults.length > 0
                    && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                if (pending != null) pending.run();
            } else {
                toast("Microphone permission needed for 3s Push-to-Talk voice bursts.");
            }
        }
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        if (newConfig.orientation == Configuration.ORIENTATION_LANDSCAPE) {
            if (!jumbotronDismissedInLandscape
                    && (activeJumbotronDialog == null || !activeJumbotronDialog.isShowing())
                    && "scoreboard".equals(activeTab)) {
                showJumbotronArenaDialog();
            }
        } else if (newConfig.orientation == Configuration.ORIENTATION_PORTRAIT) {
            jumbotronDismissedInLandscape = false;
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (pendingInstallApkFile != null
                && pendingInstallApkFile.isFile()
                && (Build.VERSION.SDK_INT < 26 || getPackageManager().canRequestPackageInstalls())) {
            File apk = pendingInstallApkFile;
            pendingInstallApkFile = null;
            otaStatusMessage = "Opening Android installer...";
            notifyOtaUiChanged();
            AppUpdater.promptInstallApk(this, apk);
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleShortcutIntent(intent);
        renderAllChromeAndContent();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (dbHelper != null && game != null) {
            dbHelper.saveActiveDraft(game);
            syncLockScreenAndBleacherCast();
        }
    }

    @Override
    protected void onDestroy() {
        LockScreenScorebugReceiver.setLiveActionListener(null);
        clockHandler.removeCallbacksAndMessages(null);
        if (activeJumbotronDialog != null && activeJumbotronDialog.isShowing()) {
            try {
                activeJumbotronDialog.dismiss();
            } catch (Throwable ignored) {
            }
        }
        activeJumbotronDialog = null;
        activeJumbotronSyncRunnable = null;
        activeJumbotronFireworks = null;
        if (activeHighlightRecorder != null) {
            activeHighlightRecorder.release();
            activeHighlightRecorder = null;
        }
        if (paAnnouncer != null) {
            paAnnouncer.shutdown();
            paAnnouncer = null;
        }
        super.onDestroy();
    }

    @SuppressWarnings("deprecation")
    private void configureEdgeToEdgeWindow() {
        try {
            Window w = getWindow();
            w.setStatusBarColor(Color.TRANSPARENT);
            w.setNavigationBarColor(Color.TRANSPARENT);
            if (Build.VERSION.SDK_INT >= 29) {
                w.setStatusBarContrastEnforced(false);
                w.setNavigationBarContrastEnforced(false);
            }
            if (Build.VERSION.SDK_INT >= 30) {
                w.setDecorFitsSystemWindows(false);
                WindowManager.LayoutParams lp = w.getAttributes();
                lp.layoutInDisplayCutoutMode =
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS;
                w.setAttributes(lp);
            } else {
                if (Build.VERSION.SDK_INT >= 28) {
                    WindowManager.LayoutParams lp = w.getAttributes();
                    lp.layoutInDisplayCutoutMode =
                            WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
                    w.setAttributes(lp);
                }
                w.getDecorView().setSystemUiVisibility(
                        View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
            }
        } catch (Throwable ignored) {
        }
    }

    @SuppressWarnings("deprecation")
    private void updateStatusBarIconContrast() {
        try {
            Window w = getWindow();
            if (Build.VERSION.SDK_INT >= 30 && w.getInsetsController() != null) {
                int mask =
                        android.view.WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                                | android.view.WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
                w.getInsetsController().setSystemBarsAppearance(!theme.isNight ? mask : 0, mask);
            } else if (Build.VERSION.SDK_INT >= 23) {
                int vis = w.getDecorView().getSystemUiVisibility();
                if (!theme.isNight) {
                    vis |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
                } else {
                    vis &= ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
                }
                w.getDecorView().setSystemUiVisibility(vis);
            }
        } catch (Throwable ignored) {
        }
    }

    public UiTheme getActiveUiTheme() {
        return theme != null ? theme : new UiTheme(true);
    }

    private boolean resolveIsNightMode() {
        String pref = prefs.getString(KEY_THEME_MODE, "auto");
        if ("day".equals(pref)) return false;
        return true;
    }

    private int getHighlightedTeamColor() {
        if (game == null) return 0xFFC44D21;
        return "home".equals(scoringTargetSide) ? game.parseHomeColor() : game.parseAwayColor();
    }

    private void refreshThemeForHighlightedTeam() {
        theme = new UiTheme(resolveIsNightMode(), getHighlightedTeamColor());
    }

    private void toggleDayNightTheme() {
        boolean nextNight = !theme.isNight;
        prefs.edit().putString(KEY_THEME_MODE, nextNight ? "night" : "day").apply();
        theme = new UiTheme(nextNight, getHighlightedTeamColor());
        updateStatusBarIconContrast();
        renderAllChromeAndContent();
    }

    private void openDreambeansBridgeSheet(final boolean startOnLockerTab) {
        DreambeansBridgeSuite.showDreambeansBridgeSheet(
                this,
                theme,
                game,
                dbHelper,
                R.drawable.bg_stadium_hero,
                startOnLockerTab,
                new DreambeansBridgeSuite.BridgeCallbacks() {
                    @Override
                    public void onPinBeanToGameNote(String noteTitle) {
                        if (game != null && noteTitle != null) {
                            game.title = noteTitle;
                            dbHelper.saveActiveDraft(game);
                            renderAllChromeAndContent();
                        }
                    }

                    @Override
                    public void onScoutBookUpdated() {
                        renderAllChromeAndContent();
                    }
                });
    }

    private void handleShortcutIntent(Intent intent) {
        if (intent == null) return;
        if (Intent.ACTION_SEND.equals(intent.getAction())) {
            final boolean captured = DreambeansBridgeSuite.ingestIncomingAndroidShare(this, intent);
            if (captured) {
                clockHandler.postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        if (!isFinishing()) {
                            toast("Saved shared story to Dreambeans Locker!");
                            openDreambeansBridgeSheet(true);
                        }
                    }
                }, 240L);
            }
            return;
        }
        Uri data = intent.getData();
        if (data == null) return;
        String viewParam = data.getQueryParameter("view");
        if ("scoreboard".equals(viewParam) || "roster".equals(viewParam)
                || "games".equals(viewParam) || "rules".equals(viewParam)) {
            activeTab = viewParam;
        }
        String actParam = data.getQueryParameter("action");
        if ("directory".equals(actParam)) {
            clockHandler.postDelayed(new Runnable() {
                @Override
                public void run() {
                    if (!isFinishing()) showRosterDirectorySheet();
                }
            }, 220L);
        } else if ("dreambeans".equals(actParam)) {
            clockHandler.postDelayed(new Runnable() {
                @Override
                public void run() {
                    if (!isFinishing()) openDreambeansBridgeSheet(false);
                }
            }, 220L);
        }
    }

    private void buildRootScaffold() {
        rootFrame = new FrameLayout(this);

        ambientMeshView = new AmbientMeshView(this);
        rootFrame.addView(ambientMeshView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout verticalLayer = new LinearLayout(this);
        verticalLayer.setOrientation(LinearLayout.VERTICAL);

        topBarContainer = new LinearLayout(this);
        topBarContainer.setOrientation(LinearLayout.VERTICAL);
        topBarContainer.setPadding(dp(18), dp(12), dp(18), dp(10));
        verticalLayer.addView(topBarContainer, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));

        mainScrollView = new ScrollView(this);
        mainScrollView.setFillViewport(true);
        mainScrollView.setClipToPadding(false);
        mainScrollView.setPadding(dp(18), dp(6), dp(18), dp(124));

        contentColumn = new LinearLayout(this);
        contentColumn.setOrientation(LinearLayout.VERTICAL);
        mainScrollView.addView(contentColumn, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));

        verticalLayer.addView(mainScrollView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        rootFrame.addView(verticalLayer, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));

        // Android 18 Floating Frosted Capsule Bottom Navigation Dock
        bottomDock = new LinearLayout(this);
        bottomDock.setOrientation(LinearLayout.HORIZONTAL);
        bottomDock.setGravity(Gravity.CENTER);
        bottomDock.setPadding(dp(10), dp(7), dp(10), dp(7));
        if (Build.VERSION.SDK_INT >= 21) {
            bottomDock.setElevation(dp(10));
        }

        FrameLayout.LayoutParams dockLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        dockLp.setMargins(dp(18), 0, dp(18), dp(16));
        rootFrame.addView(bottomDock, dockLp);

        if (Build.VERSION.SDK_INT >= 20) {
            rootFrame.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
                @Override
                @SuppressWarnings("deprecation")
                public WindowInsets onApplyWindowInsets(View v, WindowInsets insets) {
                    int top = insets.getSystemWindowInsetTop();
                    int bottom = insets.getSystemWindowInsetBottom();
                    topBarContainer.setPadding(dp(18), Math.max(dp(12), top + dp(8)), dp(18), dp(10));
                    FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) bottomDock.getLayoutParams();
                    lp.bottomMargin = Math.max(dp(16), bottom + dp(12));
                    bottomDock.setLayoutParams(lp);
                    mainScrollView.setPadding(dp(18), dp(6), dp(18), bottom + dp(118));
                    return insets;
                }
            });
        }

        setContentView(rootFrame);
        updateStatusBarIconContrast();
    }

    private void renderAllChromeAndContent() {
        refreshThemeForHighlightedTeam();
        boolean awayActive = !"home".equals(scoringTargetSide);
        ambientMeshView.updateColors(
                theme.surfaceBg,
                game.parseAwayColor(),
                game.parseHomeColor(),
                awayActive,
                theme.isNight);
        renderTopAppBar();
        renderFloatingBottomDock();
        renderCurrentTab();
    }

    // =========================================================================
    // ESPN / FOX SPORTS BROADCAST NETWORK HEADER, QUICK MENU & 5-TAB DOCK
    // =========================================================================
    private void renderTopAppBar() {
        topBarContainer.removeAllViews();
        final FootballRulesEngine.LevelSpec lvl = FootballRulesEngine.getLevelById(game.levelId);

        LinearLayout row1 = new LinearLayout(this);
        row1.setOrientation(LinearLayout.HORIZONTAL);
        row1.setGravity(Gravity.CENTER_VERTICAL);
        row1.setPadding(dp(10), dp(8), dp(10), dp(8));
        row1.setBackground(UiTheme.roundedShape(
                this, theme.glassDockBg, 16f, theme.glassRimStroke, 1f));
        if (Build.VERSION.SDK_INT >= 21) {
            row1.setElevation(dp(8));
        }

        // Bold Red Broadcast Network Emblem ("SF")
        TextView netMark = makeText("SF", 14.5f, Color.WHITE, true);
        ProStudioUi.applyTabularDisplay(netMark, 0.04f);
        netMark.setGravity(Gravity.CENTER);
        netMark.setBackground(UiTheme.roundedShape(this, 0xFFD50A0A, 8f, 0x38FFFFFF, 1f));
        LinearLayout.LayoutParams markLp = new LinearLayout.LayoutParams(dp(32), dp(32));
        markLp.rightMargin = dp(8);
        row1.addView(netMark, markLp);

        // Inline Tappable Division Selector Pill (Replaces stacked ruleBar + crushed title)
        TextView divPill = makeText(lvl.shortName + " ▾", 12.5f, theme.textPrimary, true);
        divPill.setSingleLine(true);
        divPill.setEllipsize(TextUtils.TruncateAt.END);
        divPill.setGravity(Gravity.CENTER_VERTICAL);
        divPill.setMinHeight(dp(34));
        divPill.setPadding(dp(10), dp(6), dp(10), dp(6));
        divPill.setBackground(UiTheme.roundedShape(this, theme.glassTileBg, 10f, theme.glassRimStroke, 1f));
        divPill.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                soundEngine.triggerTick();
                showRulebookPickerSheet();
            }
        });
        UiTheme.attachSpringPress(divPill);
        LinearLayout.LayoutParams divLp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        divLp.rightMargin = dp(8);
        row1.addView(divPill, divLp);

        // 3 Clean Primary Broadcast Controls + 1 Menu Button
        TextView matchupChip = makeBroadcastNavChip(
                "Matchup",
                theme.glassTileBg,
                theme.textPrimary,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        soundEngine.triggerTick();
                        showSetupSheet();
                    }
                });
        row1.addView(matchupChip);
        row1.addView(spaceH(5));

        TextView toolsChip = makeBroadcastNavChip(
                "Tools",
                GOLD_BANNER_BG,
                GOLD_BANNER_FG,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        soundEngine.triggerTick();
                        showSidelineToolboxSheet();
                    }
                });
        row1.addView(toolsChip);
        row1.addView(spaceH(5));

        TextView saveChip = makeBroadcastNavChip(
                game.sqliteId > 0 ? "Saved" : "Save",
                theme.primary,
                theme.onPrimary,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        game.sqliteId = dbHelper.upsertSavedGame(game);
                        soundEngine.triggerTick();
                        toast("Saved '" + game.title + "'");
                        renderTopAppBar();
                        renderFloatingBottomDock();
                    }
                });
        row1.addView(saveChip);
        row1.addView(spaceH(5));

        boolean hasNewerOta = latestUpdateInfo != null && latestUpdateInfo.isNewer;
        TextView menuBtn = makeBroadcastNavChip(
                hasNewerOta ? "≡ •" : "≡",
                hasNewerOta ? GOLD_BANNER_BG : theme.glassTileBg,
                hasNewerOta ? GOLD_BANNER_FG : theme.textPrimary,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        soundEngine.triggerTick();
                        showBroadcastQuickMenuSheet();
                    }
                });
        menuBtn.setMinimumWidth(dp(36));
        row1.addView(menuBtn);

        topBarContainer.addView(row1);

        // Gold Update Banner when GitHub Release is newer
        if (hasNewerOta) {
            LinearLayout banner = new LinearLayout(this);
            banner.setOrientation(LinearLayout.HORIZONTAL);
            banner.setGravity(Gravity.CENTER_VERTICAL);
            banner.setPadding(dp(14), dp(8), dp(14), dp(8));
            banner.setBackground(UiTheme.roundedShape(
                    this, GOLD_BANNER_BG, 12f, 0x3314221B, 1f));

            TextView leftTxt = makeText(
                    "Update " + latestUpdateInfo.tagName + " ready to install",
                    12.5f, GOLD_BANNER_FG, true);
            ProStudioUi.attachStartIcon(
                    this, leftTxt, ProStudioUi.ICON_DOWNLOAD, GOLD_BANNER_FG, 15f, 6f);
            banner.addView(leftTxt, new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            TextView rightTxt = makeText("Install →", 12.5f, GOLD_BANNER_FG, true);
            banner.addView(rightTxt);

            banner.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    showOtaUpdateSheet();
                }
            });
            UiTheme.attachSpringPress(banner);

            LinearLayout.LayoutParams bannerLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            bannerLp.topMargin = dp(6);
            topBarContainer.addView(banner, bannerLp);
        }

        // Live Score Pill (shown only when clock is running on another tab)
        liveUpdatesPill = makeText("", 12f, theme.bugText, true);
        ProStudioUi.applyTabularSans(liveUpdatesPill, 0.01f);
        liveUpdatesPill.setGravity(Gravity.CENTER);
        liveUpdatesPill.setPadding(dp(14), dp(6), dp(14), dp(6));
        liveUpdatesPill.setBackground(UiTheme.roundedShape(
                this, theme.bugChassisBg, 999f, 0x24FFFFFF, 1f));
        LinearLayout.LayoutParams pillLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        pillLp.gravity = Gravity.CENTER_HORIZONTAL;
        pillLp.topMargin = dp(6);
        liveUpdatesPill.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                activeTab = "scoreboard";
                renderAllChromeAndContent();
                mainScrollView.smoothScrollTo(0, 0);
            }
        });
        UiTheme.attachSpringPress(liveUpdatesPill);
        topBarContainer.addView(liveUpdatesPill, pillLp);
        refreshLiveUpdatesPill();
    }

    private TextView makeBroadcastNavChip(
            String label, int bg, int fg, View.OnClickListener onClick) {
        TextView tv = makeText(label, 12f, fg, true);
        tv.setGravity(Gravity.CENTER);
        tv.setMinHeight(dp(34));
        tv.setPadding(dp(10), dp(5), dp(10), dp(5));
        tv.setBackground(UiTheme.roundedShape(this, bg, 10f, theme.glassRimStroke, 1f));
        tv.setOnClickListener(onClick);
        UiTheme.attachSpringPress(tv);
        return tv;
    }

    private void showBroadcastQuickMenuSheet() {
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        final Dialog dlg = createAndroid18BottomSheet(body);

        TextView hdr = makeText("GAMEDAY BOOTH & SETTINGS", 17f, theme.textPrimary, true);
        ProStudioUi.applyTabularDisplay(hdr, 0.04f);
        body.addView(hdr);
        body.addView(makeText(
                "Sideline Family Broadcast Edition • v" + getInstalledVersionName(),
                11.5f, theme.textSecondary, false));
        body.addView(spaceV(12));

        // 2-Column Clean Broadcast Booth Grid
        LinearLayout r1 = new LinearLayout(this);
        r1.setOrientation(LinearLayout.HORIZONTAL);
        r1.addView(makePillButton("Search Tools", theme.primaryContainer, theme.onPrimaryContainer,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        dlg.dismiss();
                        openGlobalStudioSearchNow = true;
                        showSidelineToolboxSheet();
                    }
                }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        r1.addView(spaceH(8));
        r1.addView(makePillButton("Voice Play Caller", GOLD_BANNER_BG, GOLD_BANNER_FG,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        dlg.dismiss();
                        launchVoicePlayCaller();
                    }
                }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        body.addView(r1);
        body.addView(spaceV(8));

        LinearLayout r2 = new LinearLayout(this);
        r2.setOrientation(LinearLayout.HORIZONTAL);
        r2.addView(makePillButton("Film Room", theme.glassTileBg, theme.textPrimary,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        dlg.dismiss();
                        Wave12FlagshipSuite.showFilmRoomTelestratorSheet(
                                MainActivity.this, theme, game);
                    }
                }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        r2.addView(spaceH(8));
        r2.addView(makePillButton("Highlight Cam", theme.glassTileBg, theme.textPrimary,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        dlg.dismiss();
                        showBroadcastHighlightCamSheet();
                    }
                }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        body.addView(r2);
        body.addView(spaceV(8));

        LinearLayout r3 = new LinearLayout(this);
        r3.setOrientation(LinearLayout.HORIZONTAL);
        r3.addView(makePillButton("Jumbotron TV", theme.glassTileBg, theme.textPrimary,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        dlg.dismiss();
                        showJumbotronArenaDialog();
                    }
                }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        r3.addView(spaceH(8));
        r3.addView(makePillButton("Share Recap", theme.glassTileBg, theme.textPrimary,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        dlg.dismiss();
                        shareGameRecapNative();
                    }
                }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        body.addView(r3);
        body.addView(spaceV(8));

        boolean hasNewerOta = latestUpdateInfo != null && latestUpdateInfo.isNewer;
        body.addView(makePillButton(
                hasNewerOta
                        ? ("Install App Update (" + latestUpdateInfo.tagName + ")")
                        : ("Check App Updates (v" + getInstalledVersionName() + ")"),
                hasNewerOta ? GOLD_BANNER_BG : theme.glassTileBg,
                hasNewerOta ? GOLD_BANNER_FG : theme.textPrimary,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        dlg.dismiss();
                        showOtaUpdateSheet();
                    }
                }));
        body.addView(spaceV(14));

        body.addView(makeSectionMicroKicker("QUICK PREFERENCES"));
        body.addView(spaceV(8));

        LinearLayout prefsRow = new LinearLayout(this);
        prefsRow.setOrientation(LinearLayout.HORIZONTAL);
        boolean snd = soundEngine.isEnabled();
        prefsRow.addView(makePillButton(
                snd ? "Sound: ON" : "Sound: OFF",
                snd ? theme.secondaryContainer : theme.glassTileBg,
                snd ? theme.onSecondaryContainer : theme.textSecondary,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        soundEngine.setEnabled(!soundEngine.isEnabled());
                        if (soundEngine.isEnabled()) soundEngine.triggerTick();
                        dlg.dismiss();
                        renderTopAppBar();
                    }
                }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        prefsRow.addView(spaceH(6));
        prefsRow.addView(makePillButton(
                keepScreenAwake ? "Awake: ON" : "Awake: OFF",
                keepScreenAwake ? theme.secondaryContainer : theme.glassTileBg,
                keepScreenAwake ? theme.onSecondaryContainer : theme.textSecondary,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        keepScreenAwake = !keepScreenAwake;
                        if (keepScreenAwake) {
                            getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
                            toast("Screen Wake Lock enabled");
                        } else {
                            getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
                            toast("Screen Wake Lock off");
                        }
                        dlg.dismiss();
                        renderTopAppBar();
                    }
                }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        prefsRow.addView(spaceH(6));
        prefsRow.addView(makePillButton(
                theme.isNight ? "Daylight" : "Night",
                theme.glassTileBg,
                theme.textPrimary,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        dlg.dismiss();
                        toggleDayNightTheme();
                    }
                }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.9f));
        body.addView(prefsRow);

        dlg.show();
    }

    private View makeTopIconChip(
            int iconId, int bg, int fg, String contentDesc, View.OnClickListener onClick) {
        FrameLayout box = new FrameLayout(this);
        box.setMinimumHeight(dp(36));
        box.setMinimumWidth(dp(36));
        box.setPadding(dp(8), dp(6), dp(8), dp(6));
        box.setBackground(UiTheme.roundedShape(this, bg, 10f, theme.glassRimStroke, 1f));
        box.setContentDescription(contentDesc);
        ImageView iv = ProStudioUi.makeIconView(this, iconId, fg, 16f);
        box.addView(iv, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER));
        box.setOnClickListener(onClick);
        UiTheme.attachSpringPress(box);
        return box;
    }

    private TextView makeTopChip(String label, int bg, int fg, View.OnClickListener onClick) {
        TextView tv = makeText(label, 12.2f, fg, true);
        tv.setGravity(Gravity.CENTER);
        tv.setMinHeight(dp(36));
        tv.setMinimumWidth(dp(36));
        tv.setPadding(dp(11), dp(5), dp(11), dp(5));
        tv.setBackground(UiTheme.roundedShape(this, bg, 10f, theme.glassRimStroke, 1f));
        tv.setOnClickListener(onClick);
        UiTheme.attachSpringPress(tv);
        return tv;
    }

    private void refreshLiveUpdatesPill() {
        if (liveUpdatesPill == null) return;
        boolean show = !"scoreboard".equals(activeTab);
        liveUpdatesPill.setVisibility(show ? View.VISIBLE : View.GONE);
        if (show) {
            String dot = gameClockRunning ? "● LIVE  " : "";
            liveUpdatesPill.setText(dot + game.awayName + " " + game.awayScore
                    + " – " + game.homeScore + " " + game.homeName
                    + "  •  " + GameState.formatClock(game.clockSeconds));
        }
    }

    // =========================================================================
    // 5-TAB BROADCAST BOTTOM NAVIGATION BAR (GAME • LIVE • ROSTERS • SEASON • RULES)
    // =========================================================================
    private void renderFloatingBottomDock() {
        bottomDock.removeAllViews();
        bottomDock.setBackground(UiTheme.roundedShape(
                this, theme.glassDockBg, 18f, theme.glassRimStroke, 1f));
        if (Build.VERSION.SDK_INT >= 21) {
            bottomDock.setElevation(dp(14));
        }

        int playerCount = dbHelper.listFamilyPlayers().size();
        int gamesCount = dbHelper.listSavedGames().size();
        int liveCount = liveHubCtrl != null ? liveHubCtrl.getInProgressCount() : 0;

        addDockItem("scoreboard", "Game", ProStudioUi.ICON_FOOTBALL, 0);
        addDockItem("live", "Live", ProStudioUi.ICON_LIVE_SIGNAL, liveCount);
        addDockItem("roster", "Rosters", ProStudioUi.ICON_PLAYERS, playerCount);
        addDockItem("games", "Season", ProStudioUi.ICON_TROPHY, gamesCount);
        addDockItem("rules", "Rules", ProStudioUi.ICON_RULES, 0);
    }

    private void addDockItem(final String tabId, String label, int iconId, int count) {
        boolean active = tabId.equals(activeTab);
        LinearLayout item = new LinearLayout(this);
        item.setOrientation(LinearLayout.VERTICAL);
        item.setGravity(Gravity.CENTER);
        item.setPadding(dp(2), dp(5), dp(2), dp(5));

        int iconTint = active ? GOLD_BANNER_FG : theme.textSecondary;
        LinearLayout pill = new LinearLayout(this);
        pill.setOrientation(LinearLayout.HORIZONTAL);
        pill.setGravity(Gravity.CENTER);
        pill.setMinimumWidth(dp(50));
        pill.setMinimumHeight(dp(28));
        pill.setPadding(dp(9), dp(4), dp(9), dp(4));
        if (active) {
            pill.setBackground(UiTheme.roundedShape(
                    this, GOLD_BANNER_BG, 10f, 0, 0f));
        }
        pill.addView(ProStudioUi.makeIconView(this, iconId, iconTint, 16f));
        if (count > 0) {
            TextView countTv = makeText(String.valueOf(count), 10.5f, iconTint, true);
            ProStudioUi.applyTabularSans(countTv, 0f);
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            clp.leftMargin = dp(4);
            pill.addView(countTv, clp);
        }

        TextView lbl = makeText(
                label,
                10.6f,
                active ? theme.textPrimary : theme.textSecondary,
                active);
        lbl.setGravity(Gravity.CENTER);

        item.addView(pill);
        item.addView(lbl);
        item.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!tabId.equals(activeTab)) {
                    soundEngine.triggerTick();
                    activeTab = tabId;
                    renderAllChromeAndContent();
                }
            }
        });
        UiTheme.attachSpringPress(item);
        bottomDock.addView(item, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
    }

    private void renderCurrentTab() {
        final int savedScrollY = mainScrollView != null ? mainScrollView.getScrollY() : 0;
        final boolean tabChanged = !activeTab.equals(lastRenderedTab);
        lastRenderedTab = activeTab;

        refreshThemeForHighlightedTeam();
        boolean awayActive = !"home".equals(scoringTargetSide);
        ambientMeshView.updateColors(
                theme.surfaceBg,
                game.parseAwayColor(),
                game.parseHomeColor(),
                awayActive,
                theme.isNight);
        refreshLiveUpdatesPill();
        tvLightningBannerCountdown = null;
        contentColumn.removeAllViews();

        if ("live".equals(activeTab)) {
            if (liveHubCtrl != null) {
                liveHubCtrl.buildFullLiveHubTab(theme, contentColumn, R.drawable.bg_stadium_hero);
            }
        } else if ("roster".equals(activeTab)) {
            buildRosterTab();
        } else if ("games".equals(activeTab)) {
            buildSavedGamesTab();
        } else if ("rules".equals(activeTab)) {
            buildRulesGuideTab();
        } else {
            buildScoreboardTab();
        }

        if (mainScrollView != null) {
            if (tabChanged) {
                mainScrollView.scrollTo(0, 0);
                contentColumn.setAlpha(0.18f);
                contentColumn.setTranslationY(dp(10));
                contentColumn.animate()
                        .alpha(1f)
                        .translationY(0f)
                        .setDuration(180L)
                        .start();
            } else if (savedScrollY > 0) {
                mainScrollView.scrollTo(0, savedScrollY);
                mainScrollView.post(new Runnable() {
                    @Override
                    public void run() {
                        if (mainScrollView != null) {
                            mainScrollView.scrollTo(0, savedScrollY);
                        }
                    }
                });
            }
        }
        syncLockScreenAndBleacherCast();
        if (activeJumbotronSyncRunnable != null) {
            activeJumbotronSyncRunnable.run();
        }
    }

    // =========================================================================
    // TAB 1: ESPN / FOX SPORTS GAMECAST SCOREBOARD, LIVE FIELD & 1-THUMB SCORING
    // =========================================================================
    private void buildScoreboardTab() {
        final FootballRulesEngine.LevelSpec lvl = FootballRulesEngine.getLevelById(game.levelId);
        boolean castOn = safetyCastMgr != null && safetyCastMgr.isBleacherCastEnabled();
        boolean ltgActive = safetyCastMgr != null && safetyCastMgr.isLightningDelayActive();

        // Compact BAYFL Division Status Bar (only shown when a BAYFL division is active)
        if (BayflLeagueManager.isBayflLevel(game.levelId)) {
            LinearLayout bayflBar = new LinearLayout(this);
            bayflBar.setOrientation(LinearLayout.HORIZONTAL);
            bayflBar.setGravity(Gravity.CENTER_VERTICAL);
            bayflBar.setPadding(dp(12), dp(8), dp(12), dp(8));
            bayflBar.setBackground(UiTheme.roundedShape(
                    this, theme.glassCardBg, 14f, theme.glassRimStroke, 1f));

            TextView bLbl = makeText("2026 BAYFL • " + lvl.shortName.toUpperCase(Locale.US),
                    11.5f, theme.textPrimary, true);
            ProStudioUi.applyTabularDisplay(bLbl, 0.03f);
            bayflBar.addView(bLbl, new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            if (!"bayfl_flag".equals(game.levelId)) {
                boolean playoffOt = BayflLeagueManager.isPlayoffOvertimeEnabled(this);
                bayflBar.addView(makeTopChip(
                        playoffOt ? "Playoff OT" : "Reg Ties",
                        playoffOt ? GOLD_BANNER_BG : theme.glassTileBg,
                        playoffOt ? GOLD_BANNER_FG : theme.textSecondary,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                boolean next = !BayflLeagueManager.isPlayoffOvertimeEnabled(MainActivity.this);
                                BayflLeagueManager.setPlayoffOvertimeEnabled(MainActivity.this, next);
                                soundEngine.triggerTick();
                                toast(next
                                        ? "BAYFL Playoffs Mode: PIAA 10-Yd Overtime enabled"
                                        : "BAYFL Regular Season Mode: Ties stand (+1 Pt)");
                                renderCurrentTab();
                            }
                        }));
                bayflBar.addView(spaceH(6));
            }
            bayflBar.addView(makeTopChip("Clubs", theme.glassTileBg, theme.textPrimary,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            showBayflYouthHubSheet();
                        }
                    }));
            contentColumn.addView(bayflBar);
            contentColumn.addView(spaceV(10));
        }

        // Active 30-Minute PIAA / NFHS Lightning Delay Safety Banner
        if (ltgActive) {
            LinearLayout ltgBar = new LinearLayout(this);
            ltgBar.setOrientation(LinearLayout.VERTICAL);
            ltgBar.setPadding(dp(14), dp(11), dp(14), dp(11));
            ltgBar.setBackground(UiTheme.roundedShape(
                    this, theme.errorContainer, 16f, 0x66FF5C6C, 1.5f));

            int rem = safetyCastMgr.getLightningRemainingSeconds();
            tvLightningBannerCountdown = makeText(
                    "PIAA / NFHS 30-MIN LIGHTNING DELAY: " + GameState.formatClock(rem)
                            + " left (Safe Resume >= " + safetyCastMgr.formatEarliestSafeResumeTime() + ")",
                    12.5f, theme.onErrorContainer, true);
            ltgBar.addView(tvLightningBannerCountdown);
            ltgBar.addView(spaceV(8));

            LinearLayout ltgActs = new LinearLayout(this);
            ltgActs.setOrientation(LinearLayout.HORIZONTAL);
            ltgActs.addView(makeTopChip("New Flash (Reset 30:00)", GOLD_BANNER_BG, GOLD_BANNER_FG,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            triggerLightningStrikeAlert();
                        }
                    }));
            ltgActs.addView(spaceH(8));
            ltgActs.addView(makeTopChip("All Clear", theme.glassCardBg, theme.textPrimary,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            safetyCastMgr.clearLightningDelay();
                            soundEngine.triggerTick();
                            toast("Lightning Delay cleared — safe to resume play.");
                            renderCurrentTab();
                        }
                    }));
            ltgBar.addView(ltgActs);
            contentColumn.addView(ltgBar);
            contentColumn.addView(spaceV(10));
        }

        // Active Live Bleacher QR Cast Strip
        if (castOn) {
            LinearLayout castBar = new LinearLayout(this);
            castBar.setOrientation(LinearLayout.HORIZONTAL);
            castBar.setGravity(Gravity.CENTER_VERTICAL);
            castBar.setPadding(dp(14), dp(9), dp(14), dp(9));
            castBar.setBackground(UiTheme.roundedShape(
                    this, theme.secondaryContainer, 14f, theme.glassRimStroke, 1f));

            String queueNote = safetyCastMgr.isOfflineQueued()
                    ? " (Offline Queued)"
                    : (" • " + safetyCastMgr.getTotalReactions() + " Cheers");
            castBar.addView(makeText(
                    "LIVE CAST [" + safetyCastMgr.getCastRoomCode() + "]" + queueNote,
                    12f, theme.onSecondaryContainer, true),
                    new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            castBar.addView(makeTopChip("Show QR", theme.primary, theme.onPrimary, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    showBleacherCastSheet();
                }
            }));
            contentColumn.addView(castBar);
            contentColumn.addView(spaceV(10));
        }

        if (liveEspnSyncActive && !liveEspnEventId.isEmpty()) {
            LinearLayout syncBar = new LinearLayout(this);
            syncBar.setOrientation(LinearLayout.HORIZONTAL);
            syncBar.setGravity(Gravity.CENTER_VERTICAL);
            syncBar.setPadding(dp(14), dp(9), dp(14), dp(9));
            syncBar.setBackground(UiTheme.roundedShape(
                    this, theme.secondaryContainer, 14f, theme.glassRimStroke, 1f));

            TextView syncTxt = makeText(
                    "ESPN AUTO-SYNC • " + liveEspnMatchLabel,
                    12f, theme.onSecondaryContainer, true);
            syncBar.addView(syncTxt, new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            syncBar.addView(makeTopChip("Sync", theme.primary, theme.onPrimary, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    syncAttachedLiveEspnGameOnce(false);
                }
            }));
            syncBar.addView(spaceH(6));
            syncBar.addView(makeTopChip("Stop", theme.errorContainer, theme.onErrorContainer, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    stopLiveEspnAutoSync(true);
                }
            }));

            contentColumn.addView(syncBar);
            contentColumn.addView(spaceV(10));
        }

        // 1. Live NFL & NCAA Score Ticker Crawl (when active)
        if (liveHubCtrl != null) {
            View rzTicker = liveHubCtrl.buildScoreboardRedZoneTicker(theme);
            if (rzTicker != null) {
                contentColumn.addView(rzTicker);
                contentColumn.addView(spaceV(10));
            }
        }

        View scoutBanner = Wave9UtilitySuite.buildScoreboardScoutBannerOrNull(
                this,
                theme,
                game,
                new Runnable() {
                    @Override
                    public void run() {
                        renderCurrentTab();
                    }
                });
        if (scoutBanner != null) {
            contentColumn.addView(scoutBanner);
            contentColumn.addView(spaceV(10));
        }

        // 2. ESPN / FOX Sports Horizontal Network Scorebug
        contentColumn.addView(buildScorebugCard(lvl));
        contentColumn.addView(spaceV(12));

        // Overtime & Post-TD Conversion Prompts (only when active)
        if (game.getOtNumber() > 0 && !"final".equals(game.status)) {
            contentColumn.addView(buildOvertimeCard(lvl));
            contentColumn.addView(spaceV(12));
        }

        if (game.pendingPatSide != null) {
            contentColumn.addView(buildPatConversionCard(lvl));
            contentColumn.addView(spaceV(12));
        }

        // 3. Interactive Canvas Broadcast Field & Drive Snap Bar (Directly beneath Scorebug like ESPN Gamecast)
        contentColumn.addView(buildFieldTrackerCard(lvl));
        contentColumn.addView(spaceV(12));

        // 4. Effortless 1-Thumb Broadcast Scoring Pad
        contentColumn.addView(buildScoringPadCard(lvl));
        contentColumn.addView(spaceV(12));

        // 5. Tucked Quick-Fix Score & Role Presets Drawer (Zero permanent main-screen clutter)
        LinearLayout shortcutsCard = makeGlassCard(theme.glassCardBg);
        shortcutsCard.setPadding(dp(14), dp(10), dp(14), dp(10));
        LinearLayout scHdr = new LinearLayout(this);
        scHdr.setOrientation(LinearLayout.HORIZONTAL);
        scHdr.setGravity(Gravity.CENTER_VERTICAL);
        scHdr.addView(makeText("Quick-Fix Score & Role Presets", 12.5f, theme.textSecondary, true),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        scHdr.addView(makeText(scoreboardShortcutsExpanded ? "▴" : "▾", 14f, theme.textSecondary, true));
        scHdr.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                scoreboardShortcutsExpanded = !scoreboardShortcutsExpanded;
                soundEngine.triggerTick();
                renderCurrentTab();
            }
        });
        shortcutsCard.addView(scHdr);
        if (scoreboardShortcutsExpanded) {
            shortcutsCard.addView(spaceV(10));
            shortcutsCard.addView(
                    Wave28FastBreakErgonomicsSuite.buildFastBreakScoreboardDeckView(
                            this, theme, game, lvl, soundEngine, buildWave28FastBreakCallbacks()));
            shortcutsCard.addView(spaceV(10));
            shortcutsCard.addView(
                    Wave14V6MajorSuite.buildPersonaWorkspaceDockView(
                            this, theme, game, dbHelper, soundEngine, buildV6PersonaCallbacks()));
        }
        contentColumn.addView(shortcutsCard);
        contentColumn.addView(spaceV(12));

        // 6. Clean ESPN Box Score, Play-by-Play, Win Prob & Drive Chart Card
        contentColumn.addView(buildTelemetryDockCard(lvl));
    }

    private void showRulebookPickerSheet() {
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        final Dialog dlg = createAndroid18BottomSheet(body);

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.addView(makeText("Choose Football Rulebook (19)", 17.5f, theme.textPrimary, true),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        top.addView(makeTopChip("Close", theme.glassTileBg, theme.textSecondary, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dlg.dismiss();
            }
        }));
        body.addView(top);
        body.addView(spaceV(10));

        final String[] orgFilter = {"all"};
        final List<FootballRulesEngine.OrganizationGroup> orgGroups =
                FootballRulesEngine.getOrganizationGroups();

        HorizontalScrollView fltScroll = new HorizontalScrollView(this);
        fltScroll.setHorizontalScrollBarEnabled(false);
        final LinearLayout fltRow = new LinearLayout(this);
        fltRow.setOrientation(LinearLayout.HORIZONTAL);
        fltScroll.addView(fltRow);
        body.addView(fltScroll);
        body.addView(spaceV(12));

        final LinearLayout sectionsCol = new LinearLayout(this);
        sectionsCol.setOrientation(LinearLayout.VERTICAL);
        body.addView(sectionsCol);

        final Runnable[] renderPicker = new Runnable[1];
        renderPicker[0] =
                new Runnable() {
                    @Override
                    public void run() {
                        fltRow.removeAllViews();
                        sectionsCol.removeAllViews();

                        boolean allSel = "all".equals(orgFilter[0]);
                        fltRow.addView(
                                makeTopChip(
                                        "All Orgs (19)",
                                        allSel ? GOLD_BANNER_BG : theme.glassTileBg,
                                        allSel ? GOLD_BANNER_FG : theme.textPrimary,
                                        new View.OnClickListener() {
                                            @Override
                                            public void onClick(View v) {
                                                orgFilter[0] = "all";
                                                soundEngine.triggerTick();
                                                renderPicker[0].run();
                                            }
                                        }));
                        fltRow.addView(spaceH(6));

                        for (final FootballRulesEngine.OrganizationGroup grp : orgGroups) {
                            boolean sel = grp.id.equals(orgFilter[0]);
                            fltRow.addView(
                                    makeTopChip(
                                            grp.shortLabel + " (" + grp.levels.size() + ")",
                                            sel ? GOLD_BANNER_BG : theme.glassTileBg,
                                            sel ? GOLD_BANNER_FG : theme.textPrimary,
                                            new View.OnClickListener() {
                                                @Override
                                                public void onClick(View v) {
                                                    orgFilter[0] = grp.id;
                                                    soundEngine.triggerTick();
                                                    renderPicker[0].run();
                                                }
                                            }));
                            fltRow.addView(spaceH(6));
                        }

                        for (final FootballRulesEngine.OrganizationGroup grp : orgGroups) {
                            if (!"all".equals(orgFilter[0]) && !grp.id.equals(orgFilter[0])) {
                                continue;
                            }
                            LinearLayout orgCard = new LinearLayout(MainActivity.this);
                            orgCard.setOrientation(LinearLayout.VERTICAL);
                            orgCard.setPadding(dp(14), dp(14), dp(14), dp(14));
                            orgCard.setBackground(
                                    UiTheme.roundedShape(
                                            MainActivity.this,
                                            theme.glassCardBg,
                                            22f,
                                            grp.accentColor,
                                            1.4f));

                            orgCard.addView(makeText(grp.title, 13.5f, grp.accentColor, true));
                            orgCard.addView(spaceV(2));
                            orgCard.addView(makeText(grp.subtitle, 11f, theme.textSecondary, false));
                            orgCard.addView(spaceV(10));

                            for (int i = 0; i < grp.levels.size(); i++) {
                                orgCard.addView(buildRulebookPickerRow(grp.levels.get(i), dlg));
                                if (i < grp.levels.size() - 1) orgCard.addView(spaceV(8));
                            }
                            sectionsCol.addView(orgCard);
                            sectionsCol.addView(spaceV(14));
                        }
                    }
                };
        renderPicker[0].run();

        dlg.show();
    }

    private View buildRulebookPickerRow(final FootballRulesEngine.LevelSpec spec, final Dialog dlg) {
        boolean isSel = spec.id.equals(game.levelId);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(16), dp(12), dp(16), dp(12));
        row.setBackground(UiTheme.roundedShape(
                this,
                isSel ? theme.primaryContainer : theme.glassTileBg,
                20f,
                isSel ? theme.primary : theme.glassRimStroke,
                isSel ? 1.8f : 1f));

        LinearLayout info = new LinearLayout(this);
        info.setOrientation(LinearLayout.VERTICAL);
        info.addView(makeText(
                spec.shortName,
                14f,
                isSel ? theme.onPrimaryContainer : theme.textPrimary,
                true));
        info.addView(makeText(
                spec.subLabel + " • " + spec.totalPeriods + "×" + spec.periodMinutes + "m • "
                        + spec.fieldLength + "-Yd Field",
                11.5f,
                isSel ? theme.onPrimaryContainer : theme.textSecondary,
                false));
        row.addView(info, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        if (isSel) {
            row.addView(makeText("✓ Active", 12.5f, theme.primary, true));
        }
        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dlg.dismiss();
                if (!spec.id.equals(game.levelId)) {
                    switchFootballLevel(spec.id);
                }
            }
        });
        UiTheme.attachSpringPress(row);
        return row;
    }

    private static final class StudioTileSpec {
        final String hubKey;
        final int iconId;
        final String title;
        final String subtitle;
        final int bg;
        final int fg;
        final View.OnClickListener onClick;

        StudioTileSpec(
                String hubKey,
                int iconId,
                String title,
                String subtitle,
                int bg,
                int fg,
                View.OnClickListener onClick) {
            this.hubKey = hubKey;
            this.iconId = iconId;
            this.title = title;
            this.subtitle = subtitle;
            this.bg = bg;
            this.fg = fg;
            this.onClick = onClick;
        }
    }

    private String activeStudioHubFilter = "all";
    private final Map<String, Boolean> studioHubExpanded = new HashMap<>();
    private boolean openGlobalStudioSearchNow = false;

    private void showSidelineToolboxSheet() {
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        final Dialog dlg = createAndroid18BottomSheet(body);

        LinearLayout heroStrip = new LinearLayout(this);
        heroStrip.setOrientation(LinearLayout.HORIZONTAL);
        heroStrip.setGravity(Gravity.CENTER_VERTICAL);

        TextView btnLaunchJumbo = makePillButton(
                "Jumbotron Arena",
                GOLD_BANNER_BG,
                GOLD_BANNER_FG,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        dlg.dismiss();
                        showJumbotronArenaDialog();
                    }
                });
        ProStudioUi.attachStartIcon(
                this, btnLaunchJumbo, ProStudioUi.ICON_JUMBOTRON, GOLD_BANNER_FG, 15.5f, 6f);
        heroStrip.addView(btnLaunchJumbo, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        heroStrip.addView(spaceH(6));
        heroStrip.addView(makeTopChip("Motion Play", 0xD8111B27, GOLD_BANNER_BG, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dlg.dismiss();
                Wave15V7MajorSuite.showAnimatedPlaybookSheet(MainActivity.this, theme, game);
            }
        }));
        heroStrip.addView(spaceH(6));
        heroStrip.addView(makeTopChip("Close", 0x55081018, Color.WHITE, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dlg.dismiss();
            }
        }));

        body.addView(ProStudioUi.buildPhotographicHeroCard(
                this,
                R.drawable.bg_stadium_aerial,
                theme.primary,
                "ORGANIZED BY DEPARTMENT  •  GAMEPLAY, SAFETY, COACHING, STATS, PARENTS, MEDIA & LEAGUES",
                "SIDELINE STUDIO",
                heroStrip));
        body.addView(spaceV(10));

        // Live Instant Search Box
        final EditText etSearch = new EditText(this);
        etSearch.setHint("Search any tool (Mesh, Timeline, Down-Box, AED, Playbook, O-Line, BAYFL, Watch 4)...");
        etSearch.setHintTextColor(0x88CBD5E1);
        etSearch.setTextColor(Color.WHITE);
        etSearch.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        etSearch.setSingleLine(true);
        etSearch.setInputType(InputType.TYPE_CLASS_TEXT);
        etSearch.setPadding(dp(13), dp(10), dp(13), dp(10));
        etSearch.setBackground(UiTheme.roundedShape(this, 0xFF0B131E, 16f, 0x33FFFFFF, 1f));
        body.addView(etSearch);
        body.addView(spaceV(8));
        if (openGlobalStudioSearchNow) {
            openGlobalStudioSearchNow = false;
            etSearch.postDelayed(
                    new Runnable() {
                        @Override
                        public void run() {
                            etSearch.requestFocus();
                        }
                    },
                    80L);
        }

        // 7 Clean Department Hubs
        final String[][] hubDefs = {
            {"all", "All 7 Hubs", ""},
            {"officiating", "1. Game & Referee", "Down-box, timeline scrubber, chains, penalty spotter & clocks"},
            {"safety", "2. Safety & Medical", "AED/911 gate card, 30m lightning timer, medical holds & weather"},
            {"coaching", "3. Coach & Playbook", "Routes, wristbands, defensive fronts, sub buzzer, MPR & 4th-down AI"},
            {"positions", "4. Positions & Film", "O-Line, Kickers, DBs, D-Line, spray charts, Film Room & CSV/SMS"},
            {"teamops", "5. Team & Parents", "Profile sync, portable archive, My Athletes, roll call, bulletin & gear"},
            {"broadcast", "6. Media & Watch 4", "V10 Sideline Mesh, Family Ticker, PA speaker, Watch 4 sync & QR cast"},
            {"leagues", "7. Leagues & Pro Live", "BAYFL bylaws, standings, brackets, 800+ NFL/NCAA rosters & live scores"}
        };

        if (studioHubExpanded.isEmpty()) {
            studioHubExpanded.put("officiating", Boolean.TRUE);
            studioHubExpanded.put("safety", Boolean.TRUE);
        }

        HorizontalScrollView filterScroll = new HorizontalScrollView(this);
        filterScroll.setHorizontalScrollBarEnabled(false);
        final LinearLayout filterRow = new LinearLayout(this);
        filterRow.setOrientation(LinearLayout.HORIZONTAL);
        filterScroll.addView(filterRow);
        body.addView(filterScroll);
        body.addView(spaceV(10));

        final LinearLayout hubsHost = new LinearLayout(this);
        hubsHost.setOrientation(LinearLayout.VERTICAL);
        body.addView(hubsHost);

        final Runnable persistAndRenderState = new Runnable() {
            @Override
            public void run() {
                soundEngine.triggerTick();
                dbHelper.saveActiveDraft(game);
                renderAllChromeAndContent();
            }
        };

        boolean paActive = paAnnouncer != null && paAnnouncer.getPaMode() != StadiumPaAnnouncer.MODE_OFF;
        boolean castOn = safetyCastMgr != null && safetyCastMgr.isBleacherCastEnabled();
        boolean lockBugOn = safetyCastMgr != null && safetyCastMgr.isLockScreenScorebugEnabled();
        boolean crewOn = safetyCastMgr != null && safetyCastMgr.isCrewCoOpEnabled();
        boolean ltgActive = safetyCastMgr != null && safetyCastMgr.isLightningDelayActive();
        SidelineSafetyAndCastManager.WeatherSnapshot cachedWx =
                safetyCastMgr != null ? safetyCastMgr.getCachedWeather() : null;
        String wxSub = ltgActive
                ? "30m Delay Active"
                : (cachedWx != null ? (cachedWx.tempF + "°F • " + cachedWx.windMph + " mph") : "Wind & 30m PIAA");
        String activeMatchId = PlayoffGazetteAndAwards.getActiveBracketMatchId(this);
        int dzQueued = Wave14V6MajorSuite.getDeadZoneQueueCount(this);

        final List<StudioTileSpec> tiles = new ArrayList<>();
        final Runnable[] renderDirectory = new Runnable[1];

        // --- HUB 1: GAME CONTROL, CLOCKS & OFFICIATING ---
        tiles.add(new StudioTileSpec("officiating", ProStudioUi.ICON_JUMBOTRON, "Giant 1•2•3•4 Down-Box", "Sunlight full-screen box",
                theme.primaryContainer, theme.onPrimaryContainer, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave21Watch4SuperpowersSuite.showGiantDownBoxModeSheet(MainActivity.this, theme, game, persistAndRenderState);
            }
        }));
        tiles.add(new StudioTileSpec("officiating", ProStudioUi.ICON_CLOCK, "Play Timeline Scrubber", "Full-game Undo / Redo",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave31V10MultiDeviceMeshSuite.showV10TimelineScrubberSheet(
                        MainActivity.this,
                        theme,
                        game,
                        new Wave31V10MultiDeviceMeshSuite.TimelineRestoreCallback() {
                            @Override
                            public void onRestoreTimelineState(GameState restoredState) {
                                stopClocks();
                                long keepId = game.sqliteId;
                                game = restoredState;
                                game.sqliteId = keepId;
                                lastRenderedAwayScore = game.awayScore;
                                lastRenderedHomeScore = game.homeScore;
                                dbHelper.saveActiveDraft(game);
                                renderAllChromeAndContent();
                            }
                        });
            }
        }));
        tiles.add(new StudioTileSpec("officiating", ProStudioUi.ICON_FOOTBALL, "Swipe Field Spotter", "Drag turf & hash spot",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                openWave28SwipeFieldSpotterSheet();
            }
        }));
        tiles.add(new StudioTileSpec("officiating", ProStudioUi.ICON_SYNC, "Drive & Punt Spotter", "Touchback, punt & downs",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                openWave28DriveStartTurnoverSheet();
            }
        }));
        tiles.add(new StudioTileSpec("officiating", ProStudioUi.ICON_FOOTBALL, "Youth Punt Walk-Off", "+15/+20/+25/+30y declared",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave30SpecialTeamsMasterySuite.showYouthSpecialTeamsWalkOffSheet(
                        MainActivity.this,
                        theme,
                        game,
                        new Wave30SpecialTeamsMasterySuite.WalkOffApplyCallback() {
                            @Override
                            public void onApplyWalkOff(
                                    String nextPossessionSide, int newBallOn, String playLabel) {
                                pushUndo();
                                FootballRulesEngine.LevelSpec lvl =
                                        FootballRulesEngine.getLevelById(game.levelId);
                                game.possession = nextPossessionSide;
                                scoringTargetSide = nextPossessionSide;
                                game.prevBallOn = -1;
                                game.ballOn =
                                        Math.min(game.fieldLength - 1, Math.max(1, newBallOn));
                                game.down = 1;
                                game.yardsToGo =
                                        GameState.computeDefaultYardsToGo(
                                                lvl, game.ballOn, nextPossessionSide);
                                resetPlayClockToLevelDefault(lvl);
                                recordScoringOrHighlightPlay(
                                        nextPossessionSide, 0, playLabel, false);
                                dbHelper.saveActiveDraft(game);
                                renderAllChromeAndContent();
                            }
                        });
            }
        }));
        tiles.add(new StudioTileSpec("officiating", ProStudioUi.ICON_CLOCK, "Qtr & Halftime Check", "2H defer, TOs & MPR",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                openWave28QuarterHalftimeChecklistSheet();
            }
        }));
        tiles.add(new StudioTileSpec("officiating", ProStudioUi.ICON_BOLT, "Fast-Break Shortcuts", "4-button Tackle/Flag/7v7",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                openWave28FastBreakShortcutsSheet();
            }
        }));
        tiles.add(new StudioTileSpec("officiating", ProStudioUi.ICON_STOPWATCH, "Chain-Gang Helper", "Stake clip & line-to-gain",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave16SeasonAndSidelineOpsSuite.showChainGangClipHelperSheet(MainActivity.this, theme, game,
                        new Wave16SeasonAndSidelineOpsSuite.ChainSpotCallback() {
                            @Override public void onApplyChainSpot(int down, int yardsToGo, int ballOn) {
                                pushUndo();
                                game.down = down;
                                game.yardsToGo = yardsToGo;
                                game.ballOn = ballOn;
                                soundEngine.playEvent("whistle");
                                dbHelper.saveActiveDraft(game);
                                renderAllChromeAndContent();
                            }
                        });
            }
        }));
        tiles.add(new StudioTileSpec("officiating", ProStudioUi.ICON_FLAG, "Penalty Spot Calculator", "Crown + Half-Distance",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave21Watch4SuperpowersSuite.showCrownPenaltySpotCalculatorSheet(MainActivity.this, theme, game, persistAndRenderState);
            }
        }));
        tiles.add(new StudioTileSpec("officiating", ProStudioUi.ICON_CLOCK, "60s/30s Timeout Clock", "0:15 first-whistle buzz",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave21Watch4SuperpowersSuite.showTimeoutHuddleCountdownSheet(MainActivity.this, theme, game, soundEngine, persistAndRenderState);
            }
        }));
        tiles.add(new StudioTileSpec("officiating", ProStudioUi.ICON_CLOCK, "Mercy & Running Clock", "By Organization auto",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave18V8MajorSuite.showMercyAndRunningClockSheet(MainActivity.this, theme, game,
                        new Wave18V8MajorSuite.MercyToggleCallback() {
                            @Override public void onMercyRunningClockChanged() {
                                renderAllChromeAndContent();
                            }
                        });
            }
        }));
        tiles.add(new StudioTileSpec("officiating", ProStudioUi.ICON_STOPWATCH, "10s Runoff & 0:00", "Untimed down referee",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave18V8MajorSuite.showEndOfHalfRunoffAdvisorSheet(MainActivity.this, theme, game,
                        new Wave18V8MajorSuite.ClockRunoffCallback() {
                            @Override public void onApplyTenSecondRunoff() {
                                pushUndo();
                                game.clockSeconds = Math.max(0, game.clockSeconds - 10);
                                soundEngine.playEvent("whistle");
                                dbHelper.saveActiveDraft(game);
                                renderAllChromeAndContent();
                            }
                        });
            }
        }));
        tiles.add(new StudioTileSpec("officiating", ProStudioUi.ICON_SHIELD, "Coin-Toss Ceremony", "Deferral & 2H ball lock",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave17FieldSafetyAndCoachingSuite.showCoinTossCeremonySheet(MainActivity.this, theme, game,
                        new Wave17FieldSafetyAndCoachingSuite.CoinTossApplyCallback() {
                            @Override public void onApplyCoinToss(String winnerSide, boolean deferred, String openingReceiver, String defendGoal) {
                                pushUndo();
                                game.coinTossWinner = "home".equals(winnerSide) ? "home" : "away";
                                game.coinTossDeferred = deferred;
                                game.openingReceiver = "home".equals(openingReceiver) ? "home" : "away";
                                if (game.period == 1 && game.plays.isEmpty()) {
                                    game.possession = game.openingReceiver;
                                }
                                soundEngine.playEvent("whistle");
                                dbHelper.saveActiveDraft(game);
                                renderAllChromeAndContent();
                            }
                        });
            }
        }));
        tiles.add(new StudioTileSpec("officiating", ProStudioUi.ICON_CHECK, "Pre-Game Sign-Off", "Equip, MPR & captains",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave18V8MajorSuite.showPreGameCertificationSheet(MainActivity.this, theme, game);
            }
        }));
        tiles.add(new StudioTileSpec("officiating", ProStudioUi.ICON_FLAG, "Referee Signals", "Visual foul decoder",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave16SeasonAndSidelineOpsSuite.showRefereeHandSignalDecoderSheet(MainActivity.this, theme, game);
            }
        }));
        tiles.add(new StudioTileSpec("officiating", ProStudioUi.ICON_RULES, "What's the Ruling?", "19-division ref casebook",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave12FlagshipSuite.showRefereeCasebookSheet(MainActivity.this, theme, game);
            }
        }));
        tiles.add(new StudioTileSpec("officiating", ProStudioUi.ICON_SAVE, "Protest & Rule Cite", "24-hr bylaw snapshot",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave22YouthComplianceSuite.showOfficialProtestBookmarkSheet(MainActivity.this, theme, game);
            }
        }));
        final Wave26ProOfficiatingSuite.ScoreboardSpotCallback wave26SpotCb =
                new Wave26ProOfficiatingSuite.ScoreboardSpotCallback() {
                    @Override
                    public void onApplyScoreboardSpot(int nextBallOn, int nextDown, int nextYardsToGo, int nextPeriod) {
                        pushUndo();
                        game.ballOn = nextBallOn;
                        game.down = nextDown;
                        game.yardsToGo = nextYardsToGo;
                        if (nextPeriod > game.period) {
                            game.period = nextPeriod;
                            game.ensurePeriodIndex(game.period - 1);
                        }
                        soundEngine.triggerTick();
                        dbHelper.saveActiveDraft(game);
                        renderAllChromeAndContent();
                    }
                };
        tiles.add(new StudioTileSpec("officiating", ProStudioUi.ICON_FLAG, "Basic Spot Enforcer", "Prev/Foul/Run + Apply",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave26ProOfficiatingSuite.showAllInOneEnforcementSpotSheet(MainActivity.this, theme, game, wave26SpotCb);
            }
        }));
        tiles.add(new StudioTileSpec("officiating", ProStudioUi.ICON_FORMATION, "2-to-7-Man Mechanics", "R / U / HL / LJ / BJ keys",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave26ProOfficiatingSuite.showCrewMechanicsDiagramSheet(MainActivity.this, theme, game);
            }
        }));
        tiles.add(new StudioTileSpec("officiating", ProStudioUi.ICON_RULES, "Dual-Foul Resolver", "Offset & Clean-Hands",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave26ProOfficiatingSuite.showDualFoulOffsettingResolverSheet(MainActivity.this, theme, game);
            }
        }));
        tiles.add(new StudioTileSpec("officiating", ProStudioUi.ICON_SHIELD, "Sideline & 2-UNS Log", "Warnings & ejection guard",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave26ProOfficiatingSuite.showSidelineWarningAndUnsLogSheet(MainActivity.this, theme, game);
            }
        }));
        tiles.add(new StudioTileSpec("officiating", ProStudioUi.ICON_BOLT, "Overtime Wizard", "Kansas 10-yd & NCAA 2-pt",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave26ProOfficiatingSuite.showOvertimeShootoutWizardSheet(MainActivity.this, theme, game, wave26SpotCb);
            }
        }));
        tiles.add(new StudioTileSpec("officiating", ProStudioUi.ICON_CARD, "Official Game Report", "White-Hat log & .CSV",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave26ProOfficiatingSuite.showPostgameOfficialReportSheet(MainActivity.this, theme, game);
            }
        }));
        tiles.add(new StudioTileSpec("officiating", ProStudioUi.ICON_STOPWATCH, "7v7 Stop & 4s Sack", "+2 Stop/+3 INT & 4.0s horn",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave27Offseason7v7AndFavoritesSuite.show7v7TournamentEngineSheet(
                        MainActivity.this, theme, game, soundEngine,
                        new Wave27Offseason7v7AndFavoritesSuite.SevenVsSevenScoreCallback() {
                            @Override
                            public void onRecord7v7Score(String side, int points, String label, boolean isTouchdown) {
                                recordScoringOrHighlightPlay(side, points, label, isTouchdown);
                            }
                        });
            }
        }));
        tiles.add(new StudioTileSpec("officiating", ProStudioUi.ICON_FLAG, "Flag 7s & 7-Yd Cone", "7.0s clock & No-Run Zone",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave27Offseason7v7AndFavoritesSuite.showFlagBeltAndRusherClockSheet(
                        MainActivity.this, theme, game, soundEngine);
            }
        }));
        tiles.add(new StudioTileSpec("officiating", ProStudioUi.ICON_WATCH, "2-Watch Ref Crew Sync", "Dual-wrist Watch 4 PIN",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave14V6MajorSuite.showRefereeCrewSyncSheet(MainActivity.this, theme, game, soundEngine, buildV6PersonaCallbacks());
            }
        }));
        tiles.add(new StudioTileSpec("officiating", ProStudioUi.ICON_SHIELD, "Jersey & 50-79 Auditor", "Duplicates & eligible #s",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave32YouthAthleteDevSuite.showJerseyConflictAuditorDialog(
                        MainActivity.this, game, dbHelper.listFamilyPlayers());
            }
        }));
        tiles.add(new StudioTileSpec("officiating", ProStudioUi.ICON_RULES, "Rulebook Atlas", "6 Org sections • 19 rules",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                activeTab = "rules";
                renderAllChromeAndContent();
            }
        }));
        tiles.add(new StudioTileSpec("officiating", ProStudioUi.ICON_TOOLS, "Teams & Clocks Setup", "Colors, quarters & toss",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                showSetupSheet();
            }
        }));
        tiles.add(new StudioTileSpec("officiating", ProStudioUi.ICON_BOLT,
                sidelineAutopilotEnabled ? "Autopilot: ON" : "Autopilot: OFF", "Auto-chains downs/clocks",
                sidelineAutopilotEnabled ? theme.secondary : theme.glassCardBg,
                sidelineAutopilotEnabled ? theme.onSecondary : theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                sidelineAutopilotEnabled = !sidelineAutopilotEnabled;
                prefs.edit().putBoolean(KEY_AUTOPILOT, sidelineAutopilotEnabled).apply();
                soundEngine.triggerTick();
                toast(sidelineAutopilotEnabled ? "Sideline Autopilot ON" : "Sideline Autopilot OFF");
                dlg.dismiss();
                renderAllChromeAndContent();
            }
        }));
        tiles.add(new StudioTileSpec("officiating", ProStudioUi.ICON_RESET, "Reset Matchup", "Fresh kickoff slate",
                theme.errorContainer, theme.onErrorContainer, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                stopLiveEspnAutoSync(false);
                startFreshGame();
            }
        }));

        // --- HUB 2: EMERGENCY, WEATHER & MEDICAL SAFETY ---
        tiles.add(new StudioTileSpec("safety", ProStudioUi.ICON_SHIELD, "AED & 911 Gate Card", "2-sec dispatcher read",
                theme.errorContainer, theme.onErrorContainer, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave18V8MajorSuite.showStadiumAedEmergencyCardSheet(MainActivity.this, theme, game);
            }
        }));
        tiles.add(new StudioTileSpec("safety", ProStudioUi.ICON_BOLT, "Lightning 30m Timer", "Mandatory delay & SMS",
                theme.primaryContainer, theme.onPrimaryContainer, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave17FieldSafetyAndCoachingSuite.showLightningDelayTimerSheet(MainActivity.this, theme, game,
                        new Wave17FieldSafetyAndCoachingSuite.WeatherDelayCallback() {
                            @Override public void onPauseGameClockForWeather() {
                                gameClockRunning = false;
                                soundEngine.playEvent("horn");
                                renderAllChromeAndContent();
                            }
                        });
            }
        }));
        tiles.add(new StudioTileSpec("safety", ProStudioUi.ICON_CHECK, "Medical RTP Holds", "5-Stage clearance guard",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave20TeamOpsAndParentCommsSuite.showReturnToPlayMedicalSheet(MainActivity.this, theme, dbHelper);
            }
        }));
        tiles.add(new StudioTileSpec("safety", ProStudioUi.ICON_SUN, "Turf Weather", wxSub,
                ltgActive ? theme.errorContainer : theme.glassCardBg,
                ltgActive ? theme.onErrorContainer : theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                showSafetyAndWeatherSheet();
            }
        }));
        tiles.add(new StudioTileSpec("safety", ProStudioUi.ICON_SUN, "Kickoff Forecast", "Hourly wind, rain & FG",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave9UtilitySuite.showKickoffWeatherForecastSheet(MainActivity.this, theme, "", "", "", false, "");
            }
        }));
        tiles.add(new StudioTileSpec("safety", ProStudioUi.ICON_SHIELD, "CDC & Heat Safety", "Concussion & NOAA index",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave14V6MajorSuite.showConcussionAndHeatSheet(MainActivity.this, theme);
            }
        }));
        tiles.add(new StudioTileSpec("safety", ProStudioUi.ICON_SUN, "Days 1-5 Heat Acclim", "Helmets/Shells/Pads gate",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave27Offseason7v7AndFavoritesSuite.showHeatAcclimatizationTrackerSheet(
                        MainActivity.this, theme, dbHelper.listFamilyPlayers());
            }
        }));
        tiles.add(new StudioTileSpec("safety", ProStudioUi.ICON_SHIELD, "Safety & Hit Log", "Incident & emergency",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave9UtilitySuite.showSidelineInjuryAndEmergencySheet(MainActivity.this, theme, game, dbHelper.listFamilyPlayers());
            }
        }));

        // --- HUB 3: COACHING, PLAYBOOK & SUBSTITUTIONS ---
        tiles.add(new StudioTileSpec("coaching", ProStudioUi.ICON_FORMATION, "Animated Playbook", "Route motion & PNG",
                theme.primaryContainer, theme.onPrimaryContainer, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave15V7MajorSuite.showAnimatedPlaybookSheet(MainActivity.this, theme, game);
            }
        }));
        tiles.add(new StudioTileSpec("coaching", ProStudioUi.ICON_RULES, "QB Wristband", "Color-coded 6-play PNG",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                showWristbandPlayDesignerSheet();
            }
        }));
        tiles.add(new StudioTileSpec("coaching", ProStudioUi.ICON_WATCH, "Watch 4 Play-Caller", "Silent wristband beam",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave15V7MajorSuite.showSilentWristPlayCallerSheet(MainActivity.this, theme, game, "", "", "");
            }
        }));
        tiles.add(new StudioTileSpec("coaching", ProStudioUi.ICON_BOLT, "Signal Flash Cards", "No-huddle code board",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave14V6MajorSuite.showSignalFlashEncoderSheet(MainActivity.this, theme, game);
            }
        }));
        tiles.add(new StudioTileSpec("coaching", ProStudioUi.ICON_CARD, "Call Sheet & Spotter", "Situations + jersey #s",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave13V5MajorSuite.showCoordinatorCallSheetDialog(MainActivity.this, theme, game, dbHelper.listFamilyPlayers());
            }
        }));
        tiles.add(new StudioTileSpec("coaching", ProStudioUi.ICON_FORMATION, "Depth Chart", "Turf formations & MPR",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                showDepthChartBoardSheet();
            }
        }));
        tiles.add(new StudioTileSpec("coaching", ProStudioUi.ICON_SHIELD, "Def Front & Blitz", "4-3 / 3-4 / Nickel / Flag",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave17FieldSafetyAndCoachingSuite.showDefensiveBlitzDesignerSheet(MainActivity.this, theme, game);
            }
        }));
        tiles.add(new StudioTileSpec("coaching", ProStudioUi.ICON_SHIELD, "Coverage Board", "Shells & QB hot-reads",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave13V5MajorSuite.showDefensiveCoverageBoardSheet(MainActivity.this, theme, game);
            }
        }));
        tiles.add(new StudioTileSpec("coaching", ProStudioUi.ICON_STOPWATCH, "Sub Rotation Buzzer", "Auto-loop Platoon A/B/C",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave21Watch4SuperpowersSuite.showWristSubRotationBuzzerSheet(MainActivity.this, theme, soundEngine);
            }
        }));
        tiles.add(new StudioTileSpec("coaching", ProStudioUi.ICON_CHECK, "6-Play MPR", "Minimum snap tracker",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                showMinimumPlayComplianceSheet();
            }
        }));
        tiles.add(new StudioTileSpec("coaching", ProStudioUi.ICON_PLAYERS, "MPR Auto-Sub Suggestor", "Next-drive min plays",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave22YouthComplianceSuite.showLiveMprAutoSubSuggestorSheet(MainActivity.this, theme, game, dbHelper);
            }
        }));
        tiles.add(new StudioTileSpec("coaching", ProStudioUi.ICON_SHIELD, "Striper & 2-TD Guard", "Lineup & Flag TD cap",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave22YouthComplianceSuite.showStriperBallCarrierGuardSheet(MainActivity.this, theme, game, dbHelper);
            }
        }));
        tiles.add(new StudioTileSpec("coaching", ProStudioUi.ICON_PLAYERS, "Ironman 3-Platoon", "OFF / DEF / ST fatigue",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave16SeasonAndSidelineOpsSuite.showTwoWayIronmanMatrixSheet(MainActivity.this, theme, game, dbHelper);
            }
        }));
        tiles.add(new StudioTileSpec("coaching", ProStudioUi.ICON_BOLT, "Warmup Countdown", "5-block turf script",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave18V8MajorSuite.showPreGameWarmupCountdownSheet(MainActivity.this, theme, soundEngine);
            }
        }));
        tiles.add(new StudioTileSpec("coaching", ProStudioUi.ICON_CLOCK, "Practice Horn", "Multi-period PA timer",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave10Season2027Suite.showPracticeScriptTimerSheet(MainActivity.this, theme, soundEngine);
            }
        }));
        tiles.add(new StudioTileSpec("coaching", ProStudioUi.ICON_FORMATION, "Halftime Self-Scout", "1st-half tendencies & MPR",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave14V6MajorSuite.showHalftimeAdjustmentSheet(MainActivity.this, theme, game, dbHelper);
            }
        }));
        tiles.add(new StudioTileSpec("coaching", ProStudioUi.ICON_FOOTBALL, "Glove Rush / Pass", "Run/Pass % by down",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave21Watch4SuperpowersSuite.showGloveTapRushPassCounterSheet(MainActivity.this, theme, game, soundEngine);
            }
        }));
        tiles.add(new StudioTileSpec("coaching", ProStudioUi.ICON_RADAR, "Scout Book", "Opponent counter sheet",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave9UtilitySuite.showOpponentScoutNotebookSheet(MainActivity.this, theme, game, new Runnable() {
                    @Override public void run() { renderCurrentTab(); }
                });
            }
        }));
        tiles.add(new StudioTileSpec("coaching", ProStudioUi.ICON_BOLT, "Win-Prob & 4th AI", "WP% curve & Go/FG",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                showWinProbAndAnalyticsCoachSheet();
            }
        }));
        tiles.add(new StudioTileSpec("coaching", ProStudioUi.ICON_BOLT, "Division 4th Bot", "19-league Go / FG / Punt",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave12FlagshipSuite.showDivisionFourthDownBotSheet(MainActivity.this, theme, game);
            }
        }));
        tiles.add(new StudioTileSpec("coaching", ProStudioUi.ICON_CLOCK, "2-Min & Kneel Math", "Victory clinch & TOs",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave13V5MajorSuite.showTwoMinuteAndKneelSheet(MainActivity.this, theme, game);
            }
        }));
        tiles.add(new StudioTileSpec("coaching", ProStudioUi.ICON_STOPWATCH, "QB Pocket Timer", "Snap-to-throw & 7s flag",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave17FieldSafetyAndCoachingSuite.showQbPocketStopwatchSheet(MainActivity.this, theme, game);
            }
        }));
        tiles.add(new StudioTileSpec("coaching", ProStudioUi.ICON_CARD, "Opening-12 Script", "0/12 opener sequencer",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave24OcIntelligenceSuite.showScriptedOpening12Sheet(MainActivity.this, theme, game);
            }
        }));
        tiles.add(new StudioTileSpec("coaching", ProStudioUi.ICON_FORMATION, "6-Box Call Matrix", "Auto-highlight & PNG",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave24OcIntelligenceSuite.showSituational6BoxMatrixSheet(MainActivity.this, theme, game);
            }
        }));
        tiles.add(new StudioTileSpec("coaching", ProStudioUi.ICON_BOLT, "RPO Read Trainer", "Conflict-defender drill",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave24OcIntelligenceSuite.showRpoReadOptionTrainerSheet(MainActivity.this, theme, game);
            }
        }));
        tiles.add(new StudioTileSpec("coaching", ProStudioUi.ICON_SHIELD, "Pass-Pro Slide Board", "Half/Full slide & MIKE ID",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave24OcIntelligenceSuite.showPassProtectionSlideBoardSheet(MainActivity.this, theme, game);
            }
        }));
        tiles.add(new StudioTileSpec("coaching", ProStudioUi.ICON_CLOCK, "Motion & Shift Beat", "Jet/Orbit & rule check",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave24OcIntelligenceSuite.showMotionShiftChoreographerSheet(MainActivity.this, theme, game);
            }
        }));
        tiles.add(new StudioTileSpec("coaching", ProStudioUi.ICON_FOOTBALL, "Dynamic 2-Pt Chart", "BAYFL +2 Kick & live diff",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave24OcIntelligenceSuite.showDynamicTwoPointChartSheet(MainActivity.this, theme, game);
            }
        }));
        tiles.add(new StudioTileSpec("coaching", ProStudioUi.ICON_RADAR, "Efficiency Grade A-D", "40/60/100% self-scout",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave24OcIntelligenceSuite.showSelfScoutEfficiencyGradeSheet(MainActivity.this, theme, game);
            }
        }));
        tiles.add(new StudioTileSpec("coaching", ProStudioUi.ICON_MIC, "30s Coach Memo", "Postgame film locker",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave25HighlightsAndKeepsakesSuite.showPostgameCoachMemoLockerSheet(MainActivity.this, theme, game);
            }
        }));
        tiles.add(new StudioTileSpec("coaching", ProStudioUi.ICON_FORMATION, "28 Position Drills", "7 units • cues & timers",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave27Offseason7v7AndFavoritesSuite.showPositionDrillLibrarySheet(MainActivity.this, theme);
            }
        }));
        tiles.add(new StudioTileSpec("coaching", ProStudioUi.ICON_FORMATION, "Formation Tagger", "Run/Pass % by set",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave29DcWarRoomSuite.showOpponentFormationTaggerSheet(MainActivity.this, theme, game);
            }
        }));
        tiles.add(new StudioTileSpec("coaching", ProStudioUi.ICON_CARD, "DC 6-Box Call Matrix", "Live front/shell & PNG",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave29DcWarRoomSuite.showDc6BoxCallMatrixSheet(MainActivity.this, theme, game);
            }
        }));
        tiles.add(new StudioTileSpec("coaching", ProStudioUi.ICON_SHIELD, "Run-Fit & Gap Board", "A/B/C/D & Force canvas",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave29DcWarRoomSuite.showRunFitGapDiagrammerSheet(MainActivity.this, theme, game);
            }
        }));
        tiles.add(new StudioTileSpec("coaching", ProStudioUi.ICON_RADAR, "Shell Disguise Anim", "2-High -> Buzz/Robber",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave29DcWarRoomSuite.showCoverageDisguiseAnimatorSheet(MainActivity.this, theme);
            }
        }));
        tiles.add(new StudioTileSpec("coaching", ProStudioUi.ICON_FORMATION, "Return Wall Schemes", "Wedge, L/R wall & Hands",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave30SpecialTeamsMasterySuite.showReturnSchemeCanvasSheet(MainActivity.this, theme);
            }
        }));
        tiles.add(new StudioTileSpec("coaching", ProStudioUi.ICON_CARD, "Onside & Hands Check", "4×4, 10-yd & hands box",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave30SpecialTeamsMasterySuite.showOnsideHandsChecklistSheet(MainActivity.this, theme);
            }
        }));
        tiles.add(new StudioTileSpec("coaching", ProStudioUi.ICON_FORMATION, "QB MOFC / MOFO Lab", "1-High vs 2-High & Box",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave33QbAndWrPassingLabSuite.showQbMofcTrainerDialog(MainActivity.this);
            }
        }));
        tiles.add(new StudioTileSpec("coaching", ProStudioUi.ICON_BOLT, "RPO Conflict-Key Sim", "Give / Pull / Bubble",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave33QbAndWrPassingLabSuite.showRpoKeySimulatorDialog(MainActivity.this);
            }
        }));
        tiles.add(new StudioTileSpec("coaching", ProStudioUi.ICON_CHECK, "Red-Zone QB Checklist", "Fade, Smash, Stick, Boot",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave33QbAndWrPassingLabSuite.showRedZoneChecklistDialog(MainActivity.this);
            }
        }));
        tiles.add(new StudioTileSpec("coaching", ProStudioUi.ICON_FORMATION, "Passing Concept Anim", "Mesh, Flood, 4-Verts, Snag",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave33QbAndWrPassingLabSuite.showPassingConceptAnimatorDialog(MainActivity.this);
            }
        }));
        tiles.add(new StudioTileSpec("coaching", ProStudioUi.ICON_RADAR, "Scramble-Drill Guide", "Near down • Deep over",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave33QbAndWrPassingLabSuite.showScrambleDrillGuideDialog(MainActivity.this);
            }
        }));
        tiles.add(new StudioTileSpec("coaching", ProStudioUi.ICON_SHIELD, "O-Line Slide Board", "Half/Full/BOB/Max Pro",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave34OlineAndRbTeLabSuite.showOlPassProSlideDialog(MainActivity.this);
            }
        }));
        tiles.add(new StudioTileSpec("coaching", ProStudioUi.ICON_FORMATION, "Run-Scheme Canvas", "IZ/OZ, Power, Counter GT",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave34OlineAndRbTeLabSuite.showOlRunSchemeDialog(MainActivity.this);
            }
        }));
        tiles.add(new StudioTileSpec("coaching", ProStudioUi.ICON_BOLT, "Blitz Pickup Mike-ID", "Declare point & Hot read",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave34OlineAndRbTeLabSuite.showBlitzPickupTrainerDialog(MainActivity.this);
            }
        }));
        tiles.add(new StudioTileSpec("coaching", ProStudioUi.ICON_SHIELD, "RB Pass-Pro Scan Lab", "Inside-out A->B->Edge",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave34OlineAndRbTeLabSuite.showRbPassProScanDialog(MainActivity.this);
            }
        }));
        tiles.add(new StudioTileSpec("coaching", ProStudioUi.ICON_FORMATION, "Tight End Y/H/F Atlas", "In-Line, Wing, Sniffer, Nub",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave34OlineAndRbTeLabSuite.showTeAlignmentDictionaryDialog(MainActivity.this);
            }
        }));
        tiles.add(new StudioTileSpec("coaching", ProStudioUi.ICON_TROPHY, "★ Pin Top-8 Tools", "Customize quick-launch",
                GOLD_BANNER_BG, GOLD_BANNER_FG, new View.OnClickListener() {
            @Override public void onClick(View v) {
                List<String> allTitles = new ArrayList<>();
                for (int i = 0; i < tiles.size(); i++) {
                    allTitles.add(tiles.get(i).title);
                }
                Wave27Offseason7v7AndFavoritesSuite.showTop8FavoritesManagerSheet(
                        MainActivity.this, theme, allTitles, renderDirectory[0]);
            }
        }));

        // --- HUB 4: POSITION UNITS, STATS, FILM & COMBINE ---
        tiles.add(new StudioTileSpec("positions", ProStudioUi.ICON_SHIELD, "O-Line Trench Ledger", "LT-TE grades & pancakes",
                theme.primaryContainer, theme.onPrimaryContainer, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave19PositionRecognitionSuite.showOLineTrenchWarfareSheet(MainActivity.this, theme, game, dbHelper);
            }
        }));
        tiles.add(new StudioTileSpec("positions", ProStudioUi.ICON_CHECK, "Position Mastery Passport", "Two-way OFF/DEF/ST 0/12",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave32YouthAthleteDevSuite.showPositionMasteryPassportDialog(
                        MainActivity.this, dbHelper.listFamilyPlayers());
            }
        }));
        tiles.add(new StudioTileSpec("positions", ProStudioUi.ICON_STOPWATCH, "QB Dropback Metronome", "1.25s / 1.80s / 2.30s",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave33QbAndWrPassingLabSuite.showQbDropbackMetronomeDialog(MainActivity.this);
            }
        }));
        tiles.add(new StudioTileSpec("positions", ProStudioUi.ICON_RADAR, "QB 9-Zone Strike Chart", "High/Mid/Low accuracy",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave33QbAndWrPassingLabSuite.showQbNineZoneChartDialog(MainActivity.this);
            }
        }));
        tiles.add(new StudioTileSpec("positions", ProStudioUi.ICON_FORMATION, "0-9 WR Route Tree", "Stem depth & break angle",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave33QbAndWrPassingLabSuite.showWrRouteTreeDialog(MainActivity.this);
            }
        }));
        tiles.add(new StudioTileSpec("positions", ProStudioUi.ICON_BOLT, "WR Press-Release Drills", "Split, Speed, Diamond",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave33QbAndWrPassingLabSuite.showWrPressReleaseDialog(MainActivity.this);
            }
        }));
        tiles.add(new StudioTileSpec("positions", ProStudioUi.ICON_FOOTBALL, "WR Target & YAC Ledger", "Share %, CIT, drops & CSV",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave33QbAndWrPassingLabSuite.showWrTargetYacLedgerDialog(
                        MainActivity.this, dbHelper.listFamilyPlayers());
            }
        }));
        tiles.add(new StudioTileSpec("positions", ProStudioUi.ICON_CLOCK, "Silent-Count Snap Timer", "Visual strobe & cadence",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave34OlineAndRbTeLabSuite.showSilentCountCadenceDialog(MainActivity.this);
            }
        }));
        tiles.add(new StudioTileSpec("positions", ProStudioUi.ICON_SHIELD, "O-Line Trench Efficiency", "Clean pocket %, climbs & CSV",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave34OlineAndRbTeLabSuite.showOlUnitEfficiencyDialog(MainActivity.this);
            }
        }));
        tiles.add(new StudioTileSpec("positions", ProStudioUi.ICON_FORMATION, "RB Bang/Bend/Bounce", "Cutback vision canvas",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave34OlineAndRbTeLabSuite.showRbBangBendBounceDialog(MainActivity.this);
            }
        }));
        tiles.add(new StudioTileSpec("positions", ProStudioUi.ICON_FOOTBALL, "5-Point Ball-Security", "Fumble-free streak log",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave34OlineAndRbTeLabSuite.showBallSecurityCounterDialog(
                        MainActivity.this, dbHelper.listFamilyPlayers());
            }
        }));
        tiles.add(new StudioTileSpec("positions", ProStudioUi.ICON_TROPHY, "YAContact & Effort Log", "After-contact & broken tkls",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave34OlineAndRbTeLabSuite.showYardsAfterContactDialog(
                        MainActivity.this, dbHelper.listFamilyPlayers());
            }
        }));
        tiles.add(new StudioTileSpec("positions", ProStudioUi.ICON_BOLT, "Explosive & Miss Leak", "15+ yd & tackle audit",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave29DcWarRoomSuite.showExplosiveLeakTrackerSheet(MainActivity.this, theme, game);
            }
        }));
        tiles.add(new StudioTileSpec("positions", ProStudioUi.ICON_SHIELD, "3rd-Down Stop Grade", "Money-down A+..D",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave29DcWarRoomSuite.showThirdDownStopGradeSheet(MainActivity.this, theme);
            }
        }));
        tiles.add(new StudioTileSpec("positions", ProStudioUi.ICON_STOPWATCH, "Snap-Hold-Kick 1.30s", "0.01s FG & 2.00s Punt",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave30SpecialTeamsMasterySuite.showSnapHoldKickStopwatchSheet(
                        MainActivity.this, theme, soundEngine);
            }
        }));
        tiles.add(new StudioTileSpec("positions", ProStudioUi.ICON_FOOTBALL, "Wind & Hash FG Aim", "Upright reticle & range",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave30SpecialTeamsMasterySuite.showWindAndHashFgAdvisorSheet(
                        MainActivity.this, theme, game);
            }
        }));
        tiles.add(new StudioTileSpec("positions", ProStudioUi.ICON_CARD, "Net Punt & Field Pos", "Gross/Net, In-20 & CSV",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave30SpecialTeamsMasterySuite.showNetPuntFieldPosLedgerSheet(
                        MainActivity.this, theme, game);
            }
        }));
        tiles.add(new StudioTileSpec("positions", ProStudioUi.ICON_FOOTBALL, "Kicker FG Hash Map", "L/M/R uprights + green line",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave19PositionRecognitionSuite.showKickerHashRangeMapSheet(MainActivity.this, theme, game);
            }
        }));
        tiles.add(new StudioTileSpec("positions", ProStudioUi.ICON_RADAR, "DB No-Fly Zone Matrix", "Targets, PBUs, INTs & %",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave19PositionRecognitionSuite.showDbNoFlyZoneSheet(MainActivity.this, theme);
            }
        }));
        tiles.add(new StudioTileSpec("positions", ProStudioUi.ICON_BOLT, "D-Line Pressure & TFL", "Hurries, sacks & contain",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave19PositionRecognitionSuite.showDLinePressureTrackerSheet(MainActivity.this, theme);
            }
        }));
        tiles.add(new StudioTileSpec("positions", ProStudioUi.ICON_FORMATION, "Return & Kickoff Lanes", "L/M/R coverage stops",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave19PositionRecognitionSuite.showSpecialTeamsLaneChartSheet(MainActivity.this, theme);
            }
        }));
        tiles.add(new StudioTileSpec("positions", ProStudioUi.ICON_PLAYERS, "Zero-Drop Hands & YAC", "Hands %, contested & YAC",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave19PositionRecognitionSuite.showReceiverHandsAndYacSheet(MainActivity.this, theme, dbHelper);
            }
        }));
        tiles.add(new StudioTileSpec("positions", ProStudioUi.ICON_STOPWATCH, "Special Teams Lab", "Hang-time & coffin map",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave13V5MajorSuite.showSpecialTeamsLabSheet(MainActivity.this, theme, game);
            }
        }));
        tiles.add(new StudioTileSpec("positions", ProStudioUi.ICON_TROPHY, "Position-Group MVP", "1080x1350 unit PNG pack",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave19PositionRecognitionSuite.showPositionGroupMvpStudioSheet(MainActivity.this, theme, game);
            }
        }));
        tiles.add(new StudioTileSpec("positions", ProStudioUi.ICON_RADAR, "Drive & Passer Rtg", "NFL 158.3 & Red-Zone",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave15V7MajorSuite.showDriveLedgerAndPasserRatingSheet(MainActivity.this, theme, game);
            }
        }));
        tiles.add(new StudioTileSpec("positions", ProStudioUi.ICON_RADAR, "Hidden Yardage", "Field pos & TO margin",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave16SeasonAndSidelineOpsSuite.showHiddenYardageAndTurnoverSheet(MainActivity.this, theme, game);
            }
        }));
        tiles.add(new StudioTileSpec("positions", ProStudioUi.ICON_RADAR, "Tendency Radar", "9-zone pass/rush heat",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                showSprayTendencyRadarSheet();
            }
        }));
        tiles.add(new StudioTileSpec("positions", ProStudioUi.ICON_RADAR, "2D Spray & Gaps", "12 pass zones + O-Line",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave12FlagshipSuite.showNextGenSprayAndRunGapSheet(MainActivity.this, theme, game);
            }
        }));
        tiles.add(new StudioTileSpec("positions", ProStudioUi.ICON_PLAYERS, "Press-Box Crew", "Split offense + tackles",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave13V5MajorSuite.showPressBoxStatCrewSheet(MainActivity.this, theme, game, dbHelper.listFamilyPlayers());
            }
        }));
        tiles.add(new StudioTileSpec("positions", ProStudioUi.ICON_FILM, "Film Room", "Slow-mo & telestrator",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave12FlagshipSuite.showFilmRoomTelestratorSheet(MainActivity.this, theme, game);
            }
        }));
        tiles.add(new StudioTileSpec("positions", ProStudioUi.ICON_FILM, "Recruiting Shot-List", "45s WOW cutup .CSV",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave25HighlightsAndKeepsakesSuite.showRecruitingCutupShotListSheet(MainActivity.this, theme, game);
            }
        }));
        tiles.add(new StudioTileSpec("positions", ProStudioUi.ICON_TROPHY, "Milestone Trophies", "Verified earned case",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave25HighlightsAndKeepsakesSuite.showSeasonMilestoneTrophyCaseSheet(MainActivity.this, theme, game, dbHelper.listSavedGames());
            }
        }));
        tiles.add(new StudioTileSpec("positions", ProStudioUi.ICON_STOPWATCH, "40-Yd Combine", "Laser reaction & OVR",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                showCombineLabSheet();
            }
        }));
        tiles.add(new StudioTileSpec("positions", ProStudioUi.ICON_BOLT, "Weight & Speed PRs", "Lifts, 40-yd & .CSV",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave27Offseason7v7AndFavoritesSuite.showWeightRoomAndSpeedPrSheet(
                        MainActivity.this, theme, dbHelper.listFamilyPlayers());
            }
        }));
        tiles.add(new StudioTileSpec("positions", ProStudioUi.ICON_STOPWATCH, "Offseason Log", "Real camp progression",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave10Season2027Suite.showOffseasonProgressionSheet(MainActivity.this, theme, dbHelper.listFamilyPlayers(), 0.0);
            }
        }));
        tiles.add(new StudioTileSpec("positions", ProStudioUi.ICON_VAULT, "Career Vault", "Multi-season PRs & QR",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave14V6MajorSuite.showAthleteCareerVaultSheet(MainActivity.this, theme, game, dbHelper);
            }
        }));
        tiles.add(new StudioTileSpec("positions", ProStudioUi.ICON_SHARE, "SMS Box Recap", "Plain-text score log",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                shareGameRecapNative();
            }
        }));
        tiles.add(new StudioTileSpec("positions", ProStudioUi.ICON_SHARE, "Export .CSV", "Sheets & MaxPreps stats",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave9UtilitySuite.showCsvExporterSheet(MainActivity.this, theme, game, dbHelper.listSavedGames());
            }
        }));

        // --- HUB 5: TEAM OPERATIONS, PARENTS & EQUIPMENT ---
        tiles.add(new StudioTileSpec("teamops", ProStudioUi.ICON_CARD, "Player Progress Card", "1080x1350 parent PNG",
                theme.primaryContainer, theme.onPrimaryContainer, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave32YouthAthleteDevSuite.showCoachProgressCardDialog(
                        MainActivity.this, game, dbHelper.listFamilyPlayers());
            }
        }));
        tiles.add(new StudioTileSpec("teamops", ProStudioUi.ICON_TROPHY, "Captain Fairness Log", "Equal coin-toss turns",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave32YouthAthleteDevSuite.showCaptainFairnessDialog(
                        MainActivity.this, game, dbHelper.listFamilyPlayers());
            }
        }));
        tiles.add(new StudioTileSpec("teamops", ProStudioUi.ICON_TROPHY, "Effort Sticker Board", "Practice decals & .CSV",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave32YouthAthleteDevSuite.showHelmetStickerBoardDialog(
                        MainActivity.this, dbHelper.listFamilyPlayers());
            }
        }));
        tiles.add(new StudioTileSpec("teamops", ProStudioUi.ICON_SYNC, "Profile & Top-8 Sync", "Cross-device PIN bridge",
                theme.primaryContainer, theme.onPrimaryContainer, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave31V10MultiDeviceMeshSuite.showV10ProfileAndFavoritesSyncSheet(
                        MainActivity.this,
                        theme,
                        game,
                        new Runnable() {
                            @Override
                            public void run() {
                                dbHelper.saveActiveDraft(game);
                                renderAllChromeAndContent();
                            }
                        });
            }
        }));
        tiles.add(new StudioTileSpec("teamops", ProStudioUi.ICON_VAULT, "Portable Season Archive", "V10 .JSON & .CSV backup",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave31V10MultiDeviceMeshSuite.showV10PortableArchiveSheet(
                        MainActivity.this,
                        theme,
                        game,
                        dbHelper,
                        new Wave31V10MultiDeviceMeshSuite.TimelineRestoreCallback() {
                            @Override
                            public void onRestoreTimelineState(GameState restoredState) {
                                stopClocks();
                                long keepId = game.sqliteId;
                                game = restoredState;
                                game.sqliteId = keepId;
                                lastRenderedAwayScore = game.awayScore;
                                lastRenderedHomeScore = game.homeScore;
                                dbHelper.saveActiveDraft(game);
                                renderAllChromeAndContent();
                            }
                        });
            }
        }));
        tiles.add(new StudioTileSpec("teamops", ProStudioUi.ICON_PLAYERS, "My Athletes Switcher", "Multi-kid 1-tap swap",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave18V8MajorSuite.showMultiKidFamilySwitcherSheet(MainActivity.this, theme, game,
                        new Wave18V8MajorSuite.MultiKidSwitchCallback() {
                            @Override public void onSwitchToAthletePreset(String athleteName, String jersey, String teamName, String levelId, String teamColorHex) {
                                pushUndo();
                                FootballRulesEngine.LevelSpec nextLvl = FootballRulesEngine.getLevelById(levelId);
                                game.levelId = nextLvl.id;
                                game.totalPeriods = nextLvl.totalPeriods;
                                game.periodMinutes = nextLvl.periodMinutes;
                                game.fieldLength = nextLvl.fieldLength;
                                if (game.plays.isEmpty()) {
                                    game.clockSeconds = nextLvl.periodMinutes * 60;
                                    game.awayTimeouts = nextLvl.timeoutsPerHalf;
                                    game.homeTimeouts = nextLvl.timeoutsPerHalf;
                                }
                                game.homeName = teamName;
                                game.homeColorHex = teamColorHex;
                                game.title = athleteName + "'s Game — " + nextLvl.shortName;
                                soundEngine.triggerTick();
                                dbHelper.saveActiveDraft(game);
                                renderAllChromeAndContent();
                            }
                        });
            }
        }));
        tiles.add(new StudioTileSpec("teamops", ProStudioUi.ICON_CHECK, "Practice Roll Call", "Attendance, MPR & CSV",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave20TeamOpsAndParentCommsSuite.showPracticeAttendanceSheet(MainActivity.this, theme, game, dbHelper);
            }
        }));
        tiles.add(new StudioTileSpec("teamops", ProStudioUi.ICON_TROPHY, "Tryout Scorecard", "20-pt camp rank & .CSV",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave27Offseason7v7AndFavoritesSuite.showTryoutEvaluationScorecardSheet(MainActivity.this, theme);
            }
        }));
        tiles.add(new StudioTileSpec("teamops", ProStudioUi.ICON_SHARE, "Friday Parent Bulletin", "SMS text + 1080x1350 PNG",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave20TeamOpsAndParentCommsSuite.showFridayParentBulletinSheet(MainActivity.this, theme, game);
            }
        }));
        tiles.add(new StudioTileSpec("teamops", ProStudioUi.ICON_PLAYERS, "Parent Carpool", "Drivers & open belt seats",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave20TeamOpsAndParentCommsSuite.showParentCarpoolSheet(MainActivity.this, theme, game);
            }
        }));
        tiles.add(new StudioTileSpec("teamops", ProStudioUi.ICON_CARD, "Road-Trip & Cleats", "Jersey, turf & SMS",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave18V8MajorSuite.showRoadTripLogisticsSheet(MainActivity.this, theme, game);
            }
        }));
        tiles.add(new StudioTileSpec("teamops", ProStudioUi.ICON_CALENDAR, "Schedule & .ics", "Weekly slate & duties",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                showSeasonScheduleAndDutiesSheet();
            }
        }));
        tiles.add(new StudioTileSpec("teamops", ProStudioUi.ICON_CARD, "Tailgate Potluck", "Snacks & allergy PNG",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave17FieldSafetyAndCoachingSuite.showTailgatePotluckBoardSheet(MainActivity.this, theme, game);
            }
        }));
        tiles.add(new StudioTileSpec("teamops", ProStudioUi.ICON_PLAYERS, "Volunteer Crew", "Chain gang & SMS sheet",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave10Season2027Suite.showVolunteerDutySheet(MainActivity.this, theme, game);
            }
        }));
        tiles.add(new StudioTileSpec("teamops", ProStudioUi.ICON_CARD, "Concession Shifts", "Volunteer & gate PNG",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave16SeasonAndSidelineOpsSuite.showVolunteerConcessionShiftSheet(MainActivity.this, theme, game);
            }
        }));
        tiles.add(new StudioTileSpec("teamops", ProStudioUi.ICON_CARD, "Booster Budget Ledger", "$0.00 treasury & CSV",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave20TeamOpsAndParentCommsSuite.showBoosterBudgetLedgerSheet(MainActivity.this, theme, game);
            }
        }));
        tiles.add(new StudioTileSpec("teamops", ProStudioUi.ICON_CHECK, "Weigh-In Inspector", "Striper & jersey check",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave15V7MajorSuite.showPreGameWeighInInspectorSheet(MainActivity.this, theme, game, dbHelper);
            }
        }));
        tiles.add(new StudioTileSpec("teamops", ProStudioUi.ICON_CARD, "Roster Exchange Sheet", "Certified PNG & share",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave22YouthComplianceSuite.showCertifiedRosterExchangeSheet(MainActivity.this, theme, game, dbHelper);
            }
        }));
        tiles.add(new StudioTileSpec("teamops", ProStudioUi.ICON_TROPHY, "Banquet Yearbook", "1080x1350 season PNG",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave25HighlightsAndKeepsakesSuite.showSeasonBanquetProgramSheet(MainActivity.this, theme, game, dbHelper.listFamilyPlayers(), dbHelper.listSavedGames());
            }
        }));
        tiles.add(new StudioTileSpec("teamops", ProStudioUi.ICON_VAULT, "Jersey & Repair Log", "Wash, pinnie & snaps",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave20TeamOpsAndParentCommsSuite.showJerseyAndEquipmentWashSheet(MainActivity.this, theme, dbHelper);
            }
        }));
        tiles.add(new StudioTileSpec("teamops", ProStudioUi.ICON_SHIELD, "Helmet & Gear Vault", "NOCSAE & return CSV",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave15V7MajorSuite.showEquipmentInventoryVaultSheet(MainActivity.this, theme, dbHelper);
            }
        }));
        tiles.add(new StudioTileSpec("teamops", ProStudioUi.ICON_CHECK, "Gear & Forms", "Jerseys & physicals",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave9UtilitySuite.showEquipmentAndPaperworkVaultSheet(MainActivity.this, theme, dbHelper.listFamilyPlayers());
            }
        }));

        // --- HUB 6: BROADCAST MEDIA, CARDS & WATCH 4 ---
        tiles.add(new StudioTileSpec("broadcast", ProStudioUi.ICON_LIVE_SIGNAL, "Multi-Device Sideline Mesh", "Score + Spotter + MPR + Ticker",
                theme.primaryContainer, theme.onPrimaryContainer, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave31V10MultiDeviceMeshSuite.showV10MultiDeviceMeshSheet(
                        MainActivity.this,
                        theme,
                        game,
                        dbHelper,
                        gameClockRunning,
                        new Wave31V10MultiDeviceMeshSuite.MeshCallbacks() {
                            @Override
                            public void onPullRemoteGameState(GameState remoteState) {
                                if (remoteState == null) return;
                                long keepId = game.sqliteId;
                                game = remoteState;
                                game.sqliteId = keepId;
                                dbHelper.saveActiveDraft(game);
                                renderAllChromeAndContent();
                            }

                            @Override
                            public void onMergeMprSnaps(org.json.JSONObject mprSnaps) {
                                if (mprSnaps == null) return;
                                boolean changed = false;
                                java.util.Iterator<String> keys = mprSnaps.keys();
                                while (keys.hasNext()) {
                                    String k = keys.next();
                                    int val = mprSnaps.optInt(k, 0);
                                    int cur = game.playerSnaps.containsKey(k) ? game.playerSnaps.get(k) : 0;
                                    if (val > cur) {
                                        game.playerSnaps.put(k, val);
                                        changed = true;
                                    }
                                }
                                if (changed) {
                                    dbHelper.saveActiveDraft(game);
                                    renderAllChromeAndContent();
                                }
                            }
                        });
            }
        }));
        tiles.add(new StudioTileSpec("broadcast", ProStudioUi.ICON_WATCH, "PA & Watch 4 Sync",
                paActive ? "Speaker & wrist live" : "Voice PA & Watch PIN",
                paActive ? theme.secondary : theme.primaryContainer,
                paActive ? theme.onSecondary : theme.onPrimaryContainer, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                showPaAnnouncerAndWatchSheet();
            }
        }));
        tiles.add(new StudioTileSpec("broadcast", ProStudioUi.ICON_SPEAKER_ON, "3rd-Down Bell & PA", "Speaker stingers & intros",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave16SeasonAndSidelineOpsSuite.showStadiumBellAndPaSoundboardSheet(MainActivity.this, theme, game, dbHelper, paAnnouncer);
            }
        }));
        tiles.add(new StudioTileSpec("broadcast", ProStudioUi.ICON_QR,
                castOn ? ("Cast " + safetyCastMgr.getCastRoomCode()) : "Bleacher QR Cast", "Live stands scoreboard",
                castOn ? theme.secondary : theme.glassCardBg,
                castOn ? theme.onSecondary : theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                showBleacherCastSheet();
            }
        }));
        tiles.add(new StudioTileSpec("broadcast", ProStudioUi.ICON_HEADSET,
                crewOn ? ("Crew " + safetyCastMgr.getCrewCode()) : "Crew & Headset", "2-Phone Co-Op & PTT",
                crewOn ? theme.primary : theme.glassCardBg,
                crewOn ? theme.onPrimary : theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                showTwoParentCrewCoOpSheet();
            }
        }));
        tiles.add(new StudioTileSpec("broadcast", ProStudioUi.ICON_CAM, "Video Scorebug", "Live MP4 & 720p bug",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave14V6MajorSuite.showLiveScorebugBroadcastStudioSheet(MainActivity.this, theme, game, buildV6PersonaCallbacks());
            }
        }));
        tiles.add(new StudioTileSpec("broadcast", ProStudioUi.ICON_CAM, "GoPro Highlight Tap", "Cam sync & edit .CSV",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave25HighlightsAndKeepsakesSuite.showHighlightBookmarkSheet(MainActivity.this, theme, game, dbHelper.listFamilyPlayers());
            }
        }));
        tiles.add(new StudioTileSpec("broadcast", ProStudioUi.ICON_CAM, "Telestrator Cam", "0.5× slow-mo & routes",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                showBroadcastHighlightCamSheet();
            }
        }));
        tiles.add(new StudioTileSpec("broadcast", ProStudioUi.ICON_FILM, "9:16 Game Story", "8s HD vertical MP4",
                GOLD_BANNER_BG, GOLD_BANNER_FG, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                showGameStoryReelGeneratorSheet();
            }
        }));
        tiles.add(new StudioTileSpec("broadcast", ProStudioUi.ICON_SHARE, "Score Card PNG", "Broadcast graphic",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                try {
                    soundEngine.triggerTick();
                    ProSidelineAnalyticsAndCards.renderAndShareScoreCardPng(MainActivity.this, game);
                } catch (Exception e) {
                    toast("Could not generate score card: " + e.getMessage());
                }
            }
        }));
        tiles.add(new StudioTileSpec("broadcast", ProStudioUi.ICON_CARD, "Foil Cards", "3D tilt athlete PNG",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                showHolographicTradingCardSheet(null);
            }
        }));
        tiles.add(new StudioTileSpec("broadcast", ProStudioUi.ICON_TROPHY, "Senior Night Poster", "1080x1350 tribute PNG",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave25HighlightsAndKeepsakesSuite.showSeniorNightTributePosterSheet(MainActivity.this, theme, game, dbHelper.listFamilyPlayers());
            }
        }));
        tiles.add(new StudioTileSpec("broadcast", ProStudioUi.ICON_CARD, "Ride-Home Slip", "Athlete & O-Line PNG",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave14V6MajorSuite.showRideHomePlayerSlipSheet(MainActivity.this, theme, game, dbHelper);
            }
        }));
        tiles.add(new StudioTileSpec("broadcast", ProStudioUi.ICON_TROPHY, "Helmet Pride Decals", "Coach sticker board PNG",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave17FieldSafetyAndCoachingSuite.showHelmetStickerTrackerSheet(MainActivity.this, theme, dbHelper);
            }
        }));
        tiles.add(new StudioTileSpec("broadcast", ProStudioUi.ICON_SAVE, "Gazette & Awards", "Press recap & awards",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                showGazetteAndAwardsSheet();
            }
        }));
        tiles.add(new StudioTileSpec("broadcast", ProStudioUi.ICON_SHARE, "Google Dreambeans", "2-way story & Photos bridge",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                openDreambeansBridgeSheet(false);
            }
        }));
        tiles.add(new StudioTileSpec("broadcast", ProStudioUi.ICON_MIC, "Glove Voice Mic", "Hands-free scorekeeper",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave15V7MajorSuite.showWinterGloveVoiceScorekeeperSheet(MainActivity.this, theme, game, buildV7VoiceGloveCallbacks());
            }
        }));
        tiles.add(new StudioTileSpec("broadcast", ProStudioUi.ICON_AOD, "Marathon Turf OLED", "4-game battery saver",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave21Watch4SuperpowersSuite.showMarathonTurfBatterySaverSheet(MainActivity.this, theme, new Runnable() {
                    @Override public void run() { renderAllChromeAndContent(); }
                });
            }
        }));
        tiles.add(new StudioTileSpec("broadcast", ProStudioUi.ICON_SHIELD, "Home Widget", "Pin live Pixel scorebug",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                SidelineHomeWidgetProvider.refreshAllWidgets(MainActivity.this, game);
                boolean ok = SidelineHomeWidgetProvider.requestPinToHomeScreen(MainActivity.this);
                soundEngine.triggerTick();
                toast(ok ? "Confirm widget pin on Pixel prompt" : "Long-press Pixel Home Screen -> Widgets -> Sideline Family");
            }
        }));
        tiles.add(new StudioTileSpec("broadcast", ProStudioUi.ICON_AOD,
                lockBugOn ? "Lock-Screen ON" : "Lock-Screen Bug", "1-tap lock & Watch TD",
                lockBugOn ? theme.secondary : theme.glassCardBg,
                lockBugOn ? theme.onSecondary : theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                toggleLockScreenScorebug();
            }
        }));
        tiles.add(new StudioTileSpec("broadcast", ProStudioUi.ICON_SYNC,
                dzQueued > 0 ? ("Dead-Zone (" + dzQueued + ")") : "Dead-Zone Sync", "Offline stadium queue",
                dzQueued > 0 ? theme.primaryContainer : theme.glassCardBg,
                dzQueued > 0 ? theme.onPrimaryContainer : theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave14V6MajorSuite.showDeadZoneQueueSheet(MainActivity.this, theme, new Runnable() {
                    @Override public void run() { renderCurrentTab(); }
                });
            }
        }));

        // --- HUB 7: LEAGUES, BAYFL & LIVE NFL / COLLEGE ---
        tiles.add(new StudioTileSpec("leagues", ProStudioUi.ICON_FOOTBALL, "BAYFL League Hub", "7 divisions & 12 clubs",
                theme.primaryContainer, theme.onPrimaryContainer, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                showBayflYouthHubSheet();
            }
        }));
        tiles.add(new StudioTileSpec("leagues", ProStudioUi.ICON_CARD, "Parent Rules One-Pager", "1080x1350 division PNG",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave32YouthAthleteDevSuite.showParentDivisionOnePagerDialog(MainActivity.this, game);
            }
        }));
        tiles.add(new StudioTileSpec("leagues", ProStudioUi.ICON_PLAYERS, "BAYFL Tweener Monitor", "Varsity/JV cap & 7-day",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave22YouthComplianceSuite.showBayflTweenerMonitorSheet(MainActivity.this, theme, game, dbHelper);
            }
        }));
        tiles.add(new StudioTileSpec("leagues", ProStudioUi.ICON_CALENDAR, "DOB & Grade Verifier", "Cutoff age by Org",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave22YouthComplianceSuite.showDobEligibilityVerifierSheet(MainActivity.this, theme);
            }
        }));
        tiles.add(new StudioTileSpec("leagues", ProStudioUi.ICON_RULES, "2027 Rule Editor", "BAYFL & bylaw overrides",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                openWave10RuleOverrideEditor();
            }
        }));
        tiles.add(new StudioTileSpec("leagues", ProStudioUi.ICON_SYNC, "2027 Rollover", "Season Vault & age-up",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                openWave10SeasonRolloverWizard();
            }
        }));
        tiles.add(new StudioTileSpec("leagues", ProStudioUi.ICON_TROPHY, "Season Record Book", "By Organization W-L-T",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave16SeasonAndSidelineOpsSuite.showOrgSeasonDashboardSheet(MainActivity.this, theme, game, dbHelper);
            }
        }));
        tiles.add(new StudioTileSpec("leagues", ProStudioUi.ICON_RADAR, "Tiebreaker & Cap", "By Organization H2H",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave17FieldSafetyAndCoachingSuite.showOrgTiebreakerCalculatorSheet(MainActivity.this, theme, dbHelper);
            }
        }));
        tiles.add(new StudioTileSpec("leagues", ProStudioUi.ICON_TROPHY, "League Portal", "Verified club standings",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave14V6MajorSuite.showLeagueCommissionerPortalSheet(MainActivity.this, theme, game);
            }
        }));
        tiles.add(new StudioTileSpec("leagues", ProStudioUi.ICON_TROPHY,
                activeMatchId.isEmpty() ? "Playoff Bracket" : ("Bracket " + activeMatchId), "Standings & Jamboree",
                activeMatchId.isEmpty() ? theme.glassCardBg : theme.primaryContainer,
                activeMatchId.isEmpty() ? theme.textPrimary : theme.onPrimaryContainer, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                showPlayoffBracketSheet();
            }
        }));
        tiles.add(new StudioTileSpec("leagues", ProStudioUi.ICON_QR, "Tourney Director", "Multi-field & live QR",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                openWave12TournamentDirector();
            }
        }));
        tiles.add(new StudioTileSpec("leagues", ProStudioUi.ICON_PLAYERS, "NFL & NCAA Rosters", "32 NFL & 750+ colleges",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                showRosterDirectorySheet();
            }
        }));
        tiles.add(new StudioTileSpec("leagues", ProStudioUi.ICON_LIVE_SIGNAL, "Red-Zone & 4Q Alerts", "1-score thriller radar",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave23LiveGamedayProSuite.showRedZoneAndThrillerCenterSheet(
                        MainActivity.this, theme, rosterClient, buildWave23LoadMatchupCallback());
            }
        }));
        tiles.add(new StudioTileSpec("leagues", ProStudioUi.ICON_CARD, "Live Box-Score Drawer", "Linescore & scoring",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave23LiveGamedayProSuite.showLiveBoxScoreDrawerSheet(
                        MainActivity.this, theme, rosterClient, null, null, buildWave23LoadMatchupCallback());
            }
        }));
        tiles.add(new StudioTileSpec("leagues", ProStudioUi.ICON_FORMATION, "NCAA Conference Tabs", "Big Ten, SEC, ACC, FCS, D2/D3",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave23LiveGamedayProSuite.showNcaaConferenceScoreboardSheet(
                        MainActivity.this, theme, rosterClient, buildWave23LoadMatchupCallback());
            }
        }));
        tiles.add(new StudioTileSpec("leagues", ProStudioUi.ICON_TROPHY, "NFL Clinch & Seeds", "Playoff cutline & magic #",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave23LiveGamedayProSuite.showNflClinchingTrackerSheet(MainActivity.this, theme);
            }
        }));
        tiles.add(new StudioTileSpec("leagues", ProStudioUi.ICON_CARD, "Matchup Preview Card", "TV, venue, dome & record",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave23LiveGamedayProSuite.showHeadToHeadMatchupPreviewSheet(
                        MainActivity.this, theme, rosterClient, buildWave23LoadMatchupCallback());
            }
        }));
        final boolean dvrShieldActive = Wave23LiveGamedayProSuite.isDvrSpoilerShieldEnabled(this);
        tiles.add(new StudioTileSpec("leagues", ProStudioUi.ICON_AOD,
                dvrShieldActive ? "DVR Shield: ON" : "Zero-Spoiler DVR Mode", "Mask live scores ••-••",
                dvrShieldActive ? theme.secondary : theme.glassCardBg,
                dvrShieldActive ? theme.onSecondary : theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave23LiveGamedayProSuite.showDvrSpoilerShieldSheet(
                        MainActivity.this, theme, buildWave23LoadMatchupCallback());
            }
        }));
        tiles.add(new StudioTileSpec("leagues", ProStudioUi.ICON_SYNC, "Load Pro/NCAA Matchup", "1-tap into Scorekeeper",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave23LiveGamedayProSuite.showLoadLiveMatchupToScorekeeperSheet(
                        MainActivity.this, theme, rosterClient, buildWave23LoadMatchupCallback());
            }
        }));
        tiles.add(new StudioTileSpec("leagues", ProStudioUi.ICON_PLAYERS, "Players & Family Roster", "Saved athletes & numbers",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                activeTab = "roster";
                renderAllChromeAndContent();
            }
        }));
        tiles.add(new StudioTileSpec("leagues", ProStudioUi.ICON_TROPHY, "Live Standings Hub", "NFL seeds & NCAA conf",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave15V7MajorSuite.showLiveStandingsCenterSheet(MainActivity.this, theme);
            }
        }));
        tiles.add(new StudioTileSpec("leagues", ProStudioUi.ICON_SYNC,
                liveEspnSyncActive ? "ESPN Sync ON" : "ESPN Live Sync", "20s live NFL/NCAA feed",
                liveEspnSyncActive ? theme.secondary : theme.glassCardBg,
                liveEspnSyncActive ? theme.onSecondary : theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                showLiveEspnSyncSheet();
            }
        }));
        tiles.add(new StudioTileSpec("leagues", ProStudioUi.ICON_LIVE_SIGNAL, "★ Team Red-Zone Buzz", "Live score & RZ haptics",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave21Watch4SuperpowersSuite.showFavoriteTeamHapticsSheet(MainActivity.this, theme, soundEngine);
            }
        }));
        tiles.add(new StudioTileSpec("leagues", ProStudioUi.ICON_TROPHY, "Bowls & Playoffs", "Live TV & pairings",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave13V5MajorSuite.showPostseasonBowlCenterSheet(MainActivity.this, theme, rosterClient);
            }
        }));
        tiles.add(new StudioTileSpec("leagues", ProStudioUi.ICON_BOLT, "Injury & Tx Wire", "Live NFL & NCAA wire",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave10Season2027Suite.showLiveInjuryAndTransactionsSheet(MainActivity.this, theme);
            }
        }));
        tiles.add(new StudioTileSpec("leagues", ProStudioUi.ICON_PLAYERS, "Tale of the Tape", "Roster & ESPN vs lab",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                Wave14V6MajorSuite.showTaleOfTheTapeSheet(MainActivity.this, theme, game, dbHelper);
            }
        }));
        tiles.add(new StudioTileSpec("leagues", ProStudioUi.ICON_SPEAKER_ON, "Car Audio Mode", "Drive home ★ My Teams",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                openCarAudioMode();
            }
        }));
        tiles.add(new StudioTileSpec("leagues", ProStudioUi.ICON_VAULT, "Backup Vault", "Export .sideline.json",
                theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                showSeasonBackupVaultSheet();
            }
        }));

        renderDirectory[0] = new Runnable() {
            @Override
            public void run() {
                String q = etSearch.getText() == null ? "" : etSearch.getText().toString().trim().toLowerCase(Locale.US);

                filterRow.removeAllViews();
                for (int i = 0; i < hubDefs.length; i++) {
                    final String hKey = hubDefs[i][0];
                    String hLabel = hubDefs[i][1];
                    boolean active = hKey.equals(activeStudioHubFilter);
                    TextView chip = makePillButton(
                            hLabel,
                            active ? GOLD_BANNER_BG : 0xFF141F2E,
                            active ? GOLD_BANNER_FG : 0xFFDCE6F2,
                            new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    activeStudioHubFilter = hKey;
                                    soundEngine.triggerTick();
                                    renderDirectory[0].run();
                                }
                            });
                    chip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
                    chip.setPadding(dp(11), dp(6), dp(11), dp(6));
                    filterRow.addView(chip);
                    if (i < hubDefs.length - 1) {
                        filterRow.addView(spaceH(6));
                    }
                }

                hubsHost.removeAllViews();

                if (q.isEmpty() && "all".equals(activeStudioHubFilter)) {
                    List<String> pinnedNames =
                            Wave27Offseason7v7AndFavoritesSuite.getPinnedTop8Titles(MainActivity.this);
                    List<StudioTileSpec> pinnedSpecs = new ArrayList<>();
                    for (int p = 0; p < pinnedNames.size(); p++) {
                        String want = pinnedNames.get(p);
                        for (int t = 0; t < tiles.size(); t++) {
                            StudioTileSpec cand = tiles.get(t);
                            if (want.equals(cand.title)) {
                                pinnedSpecs.add(cand);
                                break;
                            }
                        }
                    }

                    LinearLayout favCard = makeGlassCard(theme.glassTileBg);
                    LinearLayout favHdr = new LinearLayout(MainActivity.this);
                    favHdr.setOrientation(LinearLayout.HORIZONTAL);
                    favHdr.setGravity(Gravity.CENTER_VERTICAL);
                    favHdr.setPadding(dp(2), dp(2), dp(2), dp(4));

                    LinearLayout favCopy = new LinearLayout(MainActivity.this);
                    favCopy.setOrientation(LinearLayout.VERTICAL);
                    TextView favKicker = makeSectionMicroKicker("★ MY TOP-8 PINNED TOOLS");
                    favKicker.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
                    favCopy.addView(favKicker);
                    TextView favDesc =
                            makeText(
                                    pinnedSpecs.isEmpty()
                                            ? "Tap ★ Pin Top-8 to pin your most-used tools here"
                                            : "1-tap quick-launch across all 7 departments",
                                    11f,
                                    0xFF9FB2C8,
                                    false);
                    favDesc.setPadding(dp(4), dp(1), dp(4), 0);
                    favCopy.addView(favDesc);
                    favHdr.addView(
                            favCopy,
                            new LinearLayout.LayoutParams(
                                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                    TextView editPinsBtn =
                            makePillButton(
                                    "★ Pin Top-8",
                                    GOLD_BANNER_BG,
                                    GOLD_BANNER_FG,
                                    new View.OnClickListener() {
                                        @Override
                                        public void onClick(View v) {
                                            soundEngine.triggerTick();
                                            List<String> allTitles = new ArrayList<>();
                                            for (int i = 0; i < tiles.size(); i++) {
                                                allTitles.add(tiles.get(i).title);
                                            }
                                            Wave27Offseason7v7AndFavoritesSuite
                                                    .showTop8FavoritesManagerSheet(
                                                            MainActivity.this,
                                                            theme,
                                                            allTitles,
                                                            renderDirectory[0]);
                                        }
                                    });
                    editPinsBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.0f);
                    editPinsBtn.setPadding(dp(10), dp(5), dp(10), dp(5));
                    favHdr.addView(editPinsBtn);
                    favCard.addView(favHdr);

                    if (!pinnedSpecs.isEmpty()) {
                        favCard.addView(spaceV(8));
                        for (int m = 0; m < pinnedSpecs.size(); m += 2) {
                            StudioTileSpec a = pinnedSpecs.get(m);
                            if (m + 1 < pinnedSpecs.size()) {
                                StudioTileSpec b = pinnedSpecs.get(m + 1);
                                addVectorCommandPair(
                                        favCard,
                                        a.iconId, a.title, a.subtitle, a.bg, a.fg, a.onClick,
                                        b.iconId, b.title, b.subtitle, b.bg, b.fg, b.onClick);
                            } else {
                                LinearLayout singleRow = new LinearLayout(MainActivity.this);
                                singleRow.setOrientation(LinearLayout.HORIZONTAL);
                                singleRow.addView(
                                        buildVectorCommandTile(
                                                a.iconId, a.title, a.subtitle, a.bg, a.fg, a.onClick),
                                        new LinearLayout.LayoutParams(
                                                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                                singleRow.addView(spaceH(9));
                                View spacer = new View(MainActivity.this);
                                singleRow.addView(spacer, new LinearLayout.LayoutParams(0, 1, 1f));
                                favCard.addView(singleRow);
                            }
                            if (m + 2 < pinnedSpecs.size()) {
                                favCard.addView(spaceV(9));
                            }
                        }
                    }

                    hubsHost.addView(favCard);
                    hubsHost.addView(spaceV(10));
                }

                for (int h = 1; h < hubDefs.length; h++) {
                    final String hKey = hubDefs[h][0];
                    String hTitle = hubDefs[h][1];
                    String hSub = hubDefs[h][2];
                    if (!"all".equals(activeStudioHubFilter) && !hKey.equals(activeStudioHubFilter)) {
                        continue;
                    }

                    List<StudioTileSpec> matched = new ArrayList<>();
                    for (int t = 0; t < tiles.size(); t++) {
                        StudioTileSpec spec = tiles.get(t);
                        if (!hKey.equals(spec.hubKey)) continue;
                        if (!q.isEmpty()) {
                            String hay = (spec.title + " " + spec.subtitle).toLowerCase(Locale.US);
                            if (!hay.contains(q)) continue;
                        }
                        matched.add(spec);
                    }
                    if (matched.isEmpty()) continue;

                    final boolean isOpen = !q.isEmpty()
                            || !"all".equals(activeStudioHubFilter)
                            || Boolean.TRUE.equals(studioHubExpanded.get(hKey));

                    LinearLayout secCard = makeGlassCard(theme.glassTileBg);

                    // Tap-to-Expand / Collapse Department Header
                    LinearLayout secHdr = new LinearLayout(MainActivity.this);
                    secHdr.setOrientation(LinearLayout.HORIZONTAL);
                    secHdr.setGravity(Gravity.CENTER_VERTICAL);
                    secHdr.setPadding(dp(2), dp(2), dp(2), dp(4));

                    LinearLayout hdrCopy = new LinearLayout(MainActivity.this);
                    hdrCopy.setOrientation(LinearLayout.VERTICAL);
                    TextView tvKicker = makeSectionMicroKicker(hTitle.toUpperCase(Locale.US));
                    tvKicker.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
                    hdrCopy.addView(tvKicker);
                    TextView tvDesc = makeText(hSub, 11f, 0xFF9FB2C8, false);
                    tvDesc.setPadding(dp(4), dp(1), dp(4), 0);
                    hdrCopy.addView(tvDesc);
                    secHdr.addView(hdrCopy, new LinearLayout.LayoutParams(
                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                    TextView badge = makeText(
                            matched.size() + (isOpen ? " ▴" : " ▾"),
                            11f,
                            GOLD_BANNER_BG,
                            true);
                    badge.setPadding(dp(10), dp(4), dp(10), dp(4));
                    badge.setBackground(UiTheme.roundedShape(MainActivity.this, 0x26FCC934, 999f, 0x55FCC934, 1f));
                    secHdr.addView(badge);

                    secHdr.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            studioHubExpanded.put(hKey, !isOpen);
                            soundEngine.triggerTick();
                            renderDirectory[0].run();
                        }
                    });
                    secCard.addView(secHdr);

                    if (isOpen) {
                        secCard.addView(spaceV(8));
                        for (int m = 0; m < matched.size(); m += 2) {
                            StudioTileSpec a = matched.get(m);
                            if (m + 1 < matched.size()) {
                                StudioTileSpec b = matched.get(m + 1);
                                addVectorCommandPair(
                                        secCard,
                                        a.iconId, a.title, a.subtitle, a.bg, a.fg, a.onClick,
                                        b.iconId, b.title, b.subtitle, b.bg, b.fg, b.onClick);
                            } else {
                                LinearLayout singleRow = new LinearLayout(MainActivity.this);
                                singleRow.setOrientation(LinearLayout.HORIZONTAL);
                                singleRow.addView(
                                        buildVectorCommandTile(a.iconId, a.title, a.subtitle, a.bg, a.fg, a.onClick),
                                        new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                                singleRow.addView(spaceH(9));
                                View spacer = new View(MainActivity.this);
                                singleRow.addView(spacer, new LinearLayout.LayoutParams(0, 1, 1f));
                                secCard.addView(singleRow);
                            }
                            if (m + 2 < matched.size()) {
                                secCard.addView(spaceV(9));
                            }
                        }
                    }

                    hubsHost.addView(secCard);
                    hubsHost.addView(spaceV(10));
                }
            }
        };

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                renderDirectory[0].run();
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        renderDirectory[0].run();
        dlg.show();
    }
    private TextView makeSectionMicroKicker(String text) {
        TextView tv = makeText(text, 10.5f, GOLD_BANNER_BG, true);
        ProStudioUi.applyMicroLabel(tv);
        tv.setPadding(dp(4), 0, dp(4), 0);
        return tv;
    }

    private void addVectorCommandPair(
            LinearLayout parent,
            int icon1,
            String title1,
            String sub1,
            int bg1,
            int fg1,
            View.OnClickListener click1,
            int icon2,
            String title2,
            String sub2,
            int bg2,
            int fg2,
            View.OnClickListener click2) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.addView(buildVectorCommandTile(icon1, title1, sub1, bg1, fg1, click1),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(spaceH(9));
        row.addView(buildVectorCommandTile(icon2, title2, sub2, bg2, fg2, click2),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        parent.addView(row);
    }

    private View buildVectorCommandTile(
            int iconId, String title, String subtitle, int bg, int fg, View.OnClickListener onClick) {
        LinearLayout tile = new LinearLayout(this);
        tile.setOrientation(LinearLayout.HORIZONTAL);
        tile.setGravity(Gravity.CENTER_VERTICAL);
        tile.setMinimumHeight(dp(64));
        tile.setPadding(dp(11), dp(10), dp(11), dp(10));
        tile.setBackground(UiTheme.roundedShape(this, bg, 18f, theme.glassRimStroke, 1f));

        FrameLayout iconBox = new FrameLayout(this);
        iconBox.setBackground(UiTheme.roundedShape(
                this, UiTheme.withAlpha(fg, 28), 12f, UiTheme.withAlpha(fg, 48), 1f));
        ImageView iv = ProStudioUi.makeIconView(this, iconId, fg, 17f);
        iconBox.addView(iv, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
                Gravity.CENTER));
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(dp(34), dp(34));
        ilp.rightMargin = dp(9);
        tile.addView(iconBox, ilp);

        LinearLayout textCol = new LinearLayout(this);
        textCol.setOrientation(LinearLayout.VERTICAL);
        TextView tvT = makeText(title, 12.5f, fg, true);
        tvT.setSingleLine(true);
        tvT.setEllipsize(TextUtils.TruncateAt.END);
        TextView tvS = makeText(subtitle, 10.2f, UiTheme.withAlpha(fg, 190), false);
        tvS.setSingleLine(true);
        tvS.setEllipsize(TextUtils.TruncateAt.END);
        textCol.addView(tvT);
        textCol.addView(tvS);
        tile.addView(textCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        tile.setOnClickListener(onClick);
        UiTheme.attachSpringPress(tile);
        return tile;
    }

    private View buildScorebugCard(final FootballRulesEngine.LevelSpec lvl) {
        LinearLayout bug = new LinearLayout(this);
        bug.setOrientation(LinearLayout.VERTICAL);
        bug.setPadding(dp(2), dp(2), dp(2), dp(2));
        bug.setBackground(ProStudioUi.createPhotographicCardDrawable(
                this,
                R.drawable.bg_stadium_hero,
                game.parseAwayColor(),
                game.parseHomeColor(),
                18f,
                156));

        // 1. Horizontal ESPN / FOX Broadcast Matchup Wings: [AWAY WING | Divider | HOME WING]
        LinearLayout teamsRow = new LinearLayout(this);
        teamsRow.setOrientation(LinearLayout.HORIZONTAL);
        teamsRow.setGravity(Gravity.CENTER_VERTICAL);

        teamsRow.addView(
                buildTeamBugColumn("away", game.awayName, game.awayScore, game.awayTimeouts,
                        game.parseAwayColor(), game.awayLogoUrl, lvl.timeoutsPerHalf, false),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        View midDivider = new View(this);
        midDivider.setBackgroundColor(0x22FFFFFF);
        teamsRow.addView(midDivider, new LinearLayout.LayoutParams(
                dp(1), ViewGroup.LayoutParams.MATCH_PARENT));

        teamsRow.addView(
                buildTeamBugColumn("home", game.homeName, game.homeScore, game.homeTimeouts,
                        game.parseHomeColor(), game.homeLogoUrl, lvl.timeoutsPerHalf, true),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        bug.addView(teamsRow);

        // 2. Docked Broadcast Lower-Third Clock & FOX/ESPN Gold Situation Strip
        LinearLayout lowerThird = new LinearLayout(this);
        lowerThird.setOrientation(LinearLayout.VERTICAL);
        lowerThird.setPadding(dp(12), dp(9), dp(12), dp(10));
        lowerThird.setBackground(UiTheme.roundedShape(this, 0xE6070A10, 15f, 0x1AFFFFFF, 1f));

        LinearLayout clockSitRow = new LinearLayout(this);
        clockSitRow.setOrientation(LinearLayout.HORIZONTAL);
        clockSitRow.setGravity(Gravity.CENTER_VERTICAL);

        // Period + Game Clock + Play Clock on Left
        LinearLayout leftClockGroup = new LinearLayout(this);
        leftClockGroup.setOrientation(LinearLayout.HORIZONTAL);
        leftClockGroup.setGravity(Gravity.CENTER_VERTICAL);

        TextView periodShortTv = makeText(game.getPeriodFullLabel(), 11f, 0xFFCBD5E1, true);
        ProStudioUi.applyTabularDisplay(periodShortTv, 0.06f);
        leftClockGroup.addView(periodShortTv);
        leftClockGroup.addView(spaceH(8));

        tvClockReadout = makeText(
                GameState.formatClock(game.clockSeconds),
                24f,
                gameClockRunning ? theme.bugRunningGreen : Color.WHITE,
                true);
        ProStudioUi.applyTabularDisplay(tvClockReadout, 0.02f);
        leftClockGroup.addView(tvClockReadout);
        leftClockGroup.addView(spaceH(8));

        LinearLayout pcBox = new LinearLayout(this);
        pcBox.setOrientation(LinearLayout.HORIZONTAL);
        pcBox.setGravity(Gravity.CENTER_VERTICAL);
        pcBox.setPadding(dp(7), dp(3), dp(7), dp(3));
        pcBox.setBackground(UiTheme.roundedShape(this, 0x22FFFFFF, 6f, 0, 0f));
        tvPlayClockCaption = makeText(playClockLabel, 9f, theme.bugMuted, true);
        ProStudioUi.applyMicroLabel(tvPlayClockCaption);
        pcBox.addView(tvPlayClockCaption);
        pcBox.addView(spaceH(4));
        tvPlayClockReadout = makeText(formatPlayClock(), 12.5f, 0xFFFF945C, true);
        ProStudioUi.applyTabularDisplay(tvPlayClockReadout, 0.02f);
        pcBox.addView(tvPlayClockReadout);
        leftClockGroup.addView(pcBox);

        clockSitRow.addView(leftClockGroup, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        // FOX / ESPN Gold Down & Distance Pill on Right
        TextView downPill = makeText(
                game.formatDownAndDistance().toUpperCase(Locale.US),
                12f,
                0xFF090C11,
                true);
        ProStudioUi.applyTabularDisplay(downPill, 0.04f);
        downPill.setSingleLine(true);
        downPill.setEllipsize(TextUtils.TruncateAt.END);
        downPill.setPadding(dp(10), dp(4), dp(10), dp(4));
        downPill.setBackground(UiTheme.roundedShape(this, GOLD_BANNER_BG, 6f, 0, 0f));
        clockSitRow.addView(downPill);

        lowerThird.addView(clockSitRow);

        int diff = Math.abs(game.awayScore - game.homeScore);
        if (isMercyRunningClockActive(lvl)) {
            lowerThird.addView(spaceV(5));
            String mercyTxt = (BayflLeagueManager.isBayflLevel(lvl.id) && diff >= 35)
                    ? "35+ PIAA RUNNING MERCY CLOCK ACTIVE"
                    : (BayflLeagueManager.isBayflLevel(lvl.id) ? "22+ BAYFL MERCY CLOCK ACTIVE" : "RUNNING MERCY CLOCK ACTIVE");
            TextView mercy = makeText(mercyTxt, 10f, theme.bugLedGold, true);
            ProStudioUi.applyMicroLabel(mercy);
            lowerThird.addView(mercy);
        }

        lowerThird.addView(spaceV(8));

        // Single Clean Clock Control Bar: Start/Pause | ▶ Play Clock | Clock ▾
        LinearLayout primaryClockRow = new LinearLayout(this);
        primaryClockRow.setOrientation(LinearLayout.HORIZONTAL);
        primaryClockRow.setGravity(Gravity.CENTER_VERTICAL);

        btnClockToggle = makeBugChip(
                gameClockRunning ? "Pause Clock" : "Start Clock",
                theme.primary,
                theme.onPrimary,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        toggleMainClock();
                    }
                });
        primaryClockRow.addView(btnClockToggle, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.15f));
        primaryClockRow.addView(spaceH(6));

        btnPlayClockToggle = makeBugChip(
                playClockRunning ? "Stop Timer" : ("▶ " + playClockLabel),
                0x2EFCC934,
                theme.bugLedGold,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        toggleSecondaryPlayClock();
                    }
                });
        primaryClockRow.addView(btnPlayClockToggle, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.95f));
        primaryClockRow.addView(spaceH(6));

        primaryClockRow.addView(makeBugChip(
                scorebugClockDrawerExpanded ? "Clock ▴" : "Clock ▾",
                scorebugClockDrawerExpanded ? 0x38FFFFFF : theme.bugPillBg,
                theme.bugText,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        scorebugClockDrawerExpanded = !scorebugClockDrawerExpanded;
                        soundEngine.triggerTick();
                        renderCurrentTab();
                    }
                }), new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.85f));
        lowerThird.addView(primaryClockRow);

        // Progressive Clock & Period Admin Drawer
        if (scorebugClockDrawerExpanded) {
            lowerThird.addView(spaceV(8));

            HorizontalScrollView pcScroll = new HorizontalScrollView(this);
            pcScroll.setHorizontalScrollBarEnabled(false);
            LinearLayout pcRow = new LinearLayout(this);
            pcRow.setOrientation(LinearLayout.HORIZONTAL);
            pcRow.addView(makeBugChip("−15s", theme.bugPillBg, theme.bugText, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    game.clockSeconds = Math.max(0, game.clockSeconds - 15);
                    updateLiveClockViewsOnly();
                    dbHelper.saveActiveDraft(game);
                }
            }));
            pcRow.addView(spaceH(6));
            pcRow.addView(makeBugChip("+15s", theme.bugPillBg, theme.bugText, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    game.clockSeconds = Math.min(1800, game.clockSeconds + 15);
                    updateLiveClockViewsOnly();
                    dbHelper.saveActiveDraft(game);
                }
            }));
            for (final FootballRulesEngine.ClockPreset preset : lvl.clockPresets) {
                pcRow.addView(spaceH(6));
                pcRow.addView(makeBugChip("↺ " + preset.label, theme.bugPillBg, theme.bugText, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        playClockRunning = false;
                        playClockTenths = preset.seconds * 10;
                        playClockShowTenths = preset.tenths;
                        playClockLabel = preset.label.split(" ")[0].toUpperCase(Locale.US);
                        updateLiveClockViewsOnly();
                    }
                }));
            }
            pcScroll.addView(pcRow);
            lowerThird.addView(pcScroll);
            lowerThird.addView(spaceV(6));

            HorizontalScrollView perScroll = new HorizontalScrollView(this);
            perScroll.setHorizontalScrollBarEnabled(false);
            LinearLayout perRow = new LinearLayout(this);
            perRow.setOrientation(LinearLayout.HORIZONTAL);
            perRow.addView(makeBugChip("‹ Prev", theme.bugPillBg, theme.bugText, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (game.period > 1) {
                        pushUndo();
                        stopClocks();
                        game.period--;
                        game.status = "live";
                        dbHelper.saveActiveDraft(game);
                        renderCurrentTab();
                    }
                }
            }));
            perRow.addView(spaceH(6));
            perRow.addView(makeBugChip("Next Period ›", theme.bugPillBg, theme.bugText, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    advancePeriodOrOvertime();
                }
            }));
            perRow.addView(spaceH(6));
            perRow.addView(makeBugChip("Overtime", 0x2EFCC934, theme.bugLedGold, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    startOrAdvanceOvertime();
                }
            }));
            perRow.addView(spaceH(6));
            perRow.addView(makeBugChip("Halftime", theme.bugPillBg, theme.bugText, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    pushUndo();
                    stopClocks();
                    game.status = "halftime".equals(game.status) ? "live" : "halftime";
                    dbHelper.saveActiveDraft(game);
                    renderCurrentTab();
                }
            }));
            perRow.addView(spaceH(6));
            perRow.addView(makeBugChip("Final", theme.bugPillBg, theme.bugText, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    pushUndo();
                    stopClocks();
                    game.status = "final".equals(game.status) ? "live" : "final";
                    if ("final".equals(game.status)) {
                        soundEngine.playEvent("horn");
                        game.sqliteId = dbHelper.upsertSavedGame(game);
                        handleBracketAutoAdvanceOnFinal();
                        if (paAnnouncer != null) {
                            paAnnouncer.announceMilestone(game, "That's the ballgame! Final score!");
                        }
                    }
                    dbHelper.saveActiveDraft(game);
                    renderCurrentTab();
                }
            }));
            perScroll.addView(perRow);
            lowerThird.addView(perScroll);
        }

        bug.addView(lowerThird);
        return bug;
    }

    private View buildTeamBugColumn(
            final String side,
            String teamName,
            int score,
            int timeouts,
            int teamColor,
            String logoUrl,
            final int maxTimeouts,
            boolean alignRight) {
        boolean isHighlighted = side.equals(scoringTargetSide);
        boolean hasBall = side.equals(game.possession);

        LinearLayout outer = new LinearLayout(this);
        outer.setOrientation(LinearLayout.VERTICAL);
        outer.setBackgroundColor(UiTheme.withAlpha(teamColor, isHighlighted ? 78 : 42));

        LinearLayout wingRow = new LinearLayout(this);
        wingRow.setOrientation(LinearLayout.HORIZONTAL);
        wingRow.setGravity(Gravity.CENTER_VERTICAL);

        // Bold 6dp Pure Team-Color Vertical Broadcast Edge Bar
        View edgeBar = new View(this);
        edgeBar.setBackgroundColor(0xFF000000 | (teamColor & 0x00FFFFFF));
        LinearLayout.LayoutParams edgeLp = new LinearLayout.LayoutParams(
                dp(6), ViewGroup.LayoutParams.MATCH_PARENT);

        // Inner horizontal content: [Team Meta | Giant Tabular Score] (mirrored for Home)
        LinearLayout contentRow = new LinearLayout(this);
        contentRow.setOrientation(LinearLayout.HORIZONTAL);
        contentRow.setGravity(Gravity.CENTER_VERTICAL);
        contentRow.setPadding(dp(10), dp(10), dp(10), dp(10));

        LinearLayout metaCol = new LinearLayout(this);
        metaCol.setOrientation(LinearLayout.VERTICAL);
        metaCol.setGravity(alignRight ? Gravity.END : Gravity.START);

        LinearLayout topIdentity = new LinearLayout(this);
        topIdentity.setOrientation(LinearLayout.HORIZONTAL);
        topIdentity.setGravity(Gravity.CENTER_VERTICAL);

        ProStudioUi.TeamCrestView crest = new ProStudioUi.TeamCrestView(this);
        crest.bindTeam(teamName, teamColor, logoUrl, isHighlighted);
        LinearLayout.LayoutParams crestLp = new LinearLayout.LayoutParams(dp(34), dp(34));

        LinearLayout nameStack = new LinearLayout(this);
        nameStack.setOrientation(LinearLayout.VERTICAL);
        nameStack.setGravity(alignRight ? Gravity.END : Gravity.START);

        TextView rolePossTv = makeText(
                hasBall ? (side.toUpperCase(Locale.US) + " • BALL") : side.toUpperCase(Locale.US),
                9.2f,
                hasBall ? GOLD_BANNER_BG : 0xFFCBD5E1,
                true);
        ProStudioUi.applyMicroLabel(rolePossTv);
        rolePossTv.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pushUndo();
                game.possession = side;
                scoringTargetSide = side;
                game.down = 1;
                game.yardsToGo = GameState.computeDefaultYardsToGo(
                        FootballRulesEngine.getLevelById(game.levelId), game.ballOn, side);
                soundEngine.triggerTick();
                dbHelper.saveActiveDraft(game);
                renderAllChromeAndContent();
            }
        });
        nameStack.addView(rolePossTv);

        TextView nameTv = makeText(teamName.toUpperCase(Locale.US), 15.5f, Color.WHITE, true);
        ProStudioUi.applyTabularDisplay(nameTv, 0.02f);
        nameTv.setSingleLine(true);
        nameTv.setEllipsize(TextUtils.TruncateAt.END);
        nameStack.addView(nameTv);

        if (alignRight) {
            topIdentity.addView(nameStack, new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            crestLp.leftMargin = dp(7);
            topIdentity.addView(crest, crestLp);
        } else {
            crestLp.rightMargin = dp(7);
            topIdentity.addView(crest, crestLp);
            topIdentity.addView(nameStack, new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        }
        metaCol.addView(topIdentity);
        metaCol.addView(spaceV(5));

        // Compact Broadcast Timeout Dash Strip
        StringBuilder dots = new StringBuilder("TO ");
        int totalDots = Math.max(maxTimeouts, timeouts);
        for (int i = 0; i < totalDots; i++) {
            dots.append(i < timeouts ? "▬" : "▭");
        }
        TextView toBtn = makeText(dots.toString(), 9.8f, theme.bugLedGold, true);
        ProStudioUi.applyTabularSans(toBtn, 0.04f);
        toBtn.setPadding(dp(7), dp(2), dp(7), dp(2));
        toBtn.setBackground(UiTheme.roundedShape(this, 0x6605080D, 6f, 0x22FFFFFF, 1f));
        toBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pushUndo();
                stopClocks();
                if ("away".equals(side)) {
                    game.awayTimeouts = game.awayTimeouts > 0 ? game.awayTimeouts - 1 : maxTimeouts;
                } else {
                    game.homeTimeouts = game.homeTimeouts > 0 ? game.homeTimeouts - 1 : maxTimeouts;
                }
                soundEngine.playEvent("whistle");
                dbHelper.saveActiveDraft(game);
                renderCurrentTab();
            }
        });
        metaCol.addView(toBtn);

        TextView scoreTv = makeText(String.valueOf(score), 42f, Color.WHITE, true);
        ProStudioUi.applyTabularDisplay(scoreTv, -0.02f);

        if ("away".equals(side) && score != lastRenderedAwayScore) {
            if (score > lastRenderedAwayScore) UiTheme.pulseScoreView(scoreTv);
            lastRenderedAwayScore = score;
        } else if ("home".equals(side) && score != lastRenderedHomeScore) {
            if (score > lastRenderedHomeScore) UiTheme.pulseScoreView(scoreTv);
            lastRenderedHomeScore = score;
        }

        if (alignRight) {
            contentRow.addView(scoreTv);
            contentRow.addView(spaceH(8));
            contentRow.addView(metaCol, new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            wingRow.addView(contentRow, new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            wingRow.addView(edgeBar, edgeLp);
        } else {
            wingRow.addView(edgeBar, edgeLp);
            contentRow.addView(metaCol, new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            contentRow.addView(spaceH(8));
            contentRow.addView(scoreTv);
            wingRow.addView(contentRow, new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        }

        outer.addView(wingRow);

        // Clean 3dp Gold Broadcast Active Indicator Bar on Highlighted Team
        View activeBar = new View(this);
        activeBar.setBackgroundColor(isHighlighted ? GOLD_BANNER_BG : Color.TRANSPARENT);
        outer.addView(activeBar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(3)));

        outer.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!side.equals(scoringTargetSide)) {
                    scoringTargetSide = side;
                    soundEngine.triggerTick();
                    renderAllChromeAndContent();
                }
            }
        });
        UiTheme.attachSpringPress(outer);
        return outer;
    }

    private View buildOvertimeCard(FootballRulesEngine.LevelSpec lvl) {
        int otNum = game.getOtNumber();
        LinearLayout card = makeGlassCard(theme.primaryContainer);
        card.addView(makeText(
                (otNum == 1 ? "1ST OVERTIME" : (otNum + "OT")) + " • " + lvl.otTitle,
                14f, theme.onPrimaryContainer, true));
        card.addView(spaceV(3));
        card.addView(makeText(lvl.otSummary, 12f, theme.onPrimaryContainer, false));

        String liveGuidance;
        if ("ncaa".equals(lvl.otMode)) {
            liveGuidance = otNum == 1
                    ? "NCAA 1OT: Start at 25-yd line (+1 Kick or +2 Try allowed)."
                    : otNum == 2
                            ? "NCAA 2OT: Start at 25-yd line — 2-Point Conversion REQUIRED after TD!"
                            : ("NCAA " + otNum + "OT Shootout: Alternating single 2-Pt plays from the 3-yard line!");
        } else if ("nfl".equals(lvl.otMode)) {
            if (!game.otAwayPossessed || !game.otHomePossessed) {
                String waiting = !game.otAwayPossessed ? game.awayName : game.homeName;
                liveGuidance = "NFL Guaranteed Possession: " + waiting + " is still guaranteed a drive!";
            } else {
                liveGuidance = "NFL Sudden Death: Both teams possessed — NEXT SCORE WINS!";
            }
        } else {
            liveGuidance = "Spot each team's OT possession below, then advance to " + (otNum + 1) + "OT if still tied.";
        }
        card.addView(spaceV(4));
        card.addView(makeText(liveGuidance, 12.5f, theme.onPrimaryContainer, true));
        card.addView(spaceV(8));

        HorizontalScrollView actScroll = new HorizontalScrollView(this);
        actScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.addView(makePillButton(
                "Spot " + game.awayName + " OT",
                theme.glassCardBg,
                theme.textPrimary,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        spotOvertimeDrive("away");
                    }
                }));
        row.addView(spaceH(6));
        row.addView(makePillButton(
                "Spot " + game.homeName + " OT",
                theme.glassCardBg,
                theme.textPrimary,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        spotOvertimeDrive("home");
                    }
                }));
        row.addView(spaceH(6));
        row.addView(makePillButton(
                "Next OT Round ›",
                theme.primary,
                theme.onPrimary,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        startOrAdvanceOvertime();
                    }
                }));
        actScroll.addView(row);
        card.addView(actScroll);
        return card;
    }

    private View buildPatConversionCard(FootballRulesEngine.LevelSpec lvl) {
        final String patSide = game.pendingPatSide;
        String teamName = "away".equals(patSide) ? game.awayName : game.homeName;
        int otNum = game.getOtNumber();

        LinearLayout card = makeGlassCard(theme.tertiaryContainer);
        card.addView(makeText(
                "Touchdown " + teamName + "! Choose conversion result:",
                13.5f, theme.onTertiaryContainer, true));
        card.addView(spaceV(8));

        HorizontalScrollView scroll = new HorizontalScrollView(this);
        scroll.setHorizontalScrollBarEnabled(false);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);

        for (final FootballRulesEngine.PatChoice choice : lvl.patChoices) {
            if (choice.disallowFrom2OT && otNum >= 2) continue;
            row.addView(makePillButton(
                    choice.label,
                    choice.points == 0 ? theme.glassCardBg : theme.onTertiaryContainer,
                    choice.points == 0 ? theme.textPrimary : theme.tertiaryContainer,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            applyPatChoice(patSide, choice);
                        }
                    }));
            row.addView(spaceH(6));
        }
        scroll.addView(row);
        card.addView(scroll);
        return card;
    }

    private View buildScoringPadCard(final FootballRulesEngine.LevelSpec lvl) {
        LinearLayout card = makeGlassCard(theme.glassCardBg);

        // Single Unified Control Row: Segmented Team Switch + Flag + Undo (no explanatory text clutter)
        LinearLayout topCtrl = new LinearLayout(this);
        topCtrl.setOrientation(LinearLayout.HORIZONTAL);
        topCtrl.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout seg = new LinearLayout(this);
        seg.setOrientation(LinearLayout.HORIZONTAL);
        seg.setPadding(dp(4), dp(4), dp(4), dp(4));
        seg.setBackground(UiTheme.roundedShape(this, theme.glassTileBg, 999f, theme.glassRimStroke, 1f));
        seg.addView(makeSegmentBtn("away", game.awayName, game.parseAwayColor(), game.awayLogoUrl),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        seg.addView(spaceH(4));
        seg.addView(makeSegmentBtn("home", game.homeName, game.parseHomeColor(), game.homeLogoUrl),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        topCtrl.addView(seg, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        topCtrl.addView(spaceH(8));

        TextView flagBtn = makeTopChip(
                "Flag",
                theme.tertiaryContainer,
                theme.onTertiaryContainer,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        showPenaltyEnforcerSheet();
                    }
                });
        ProStudioUi.attachStartIcon(
                this, flagBtn, ProStudioUi.ICON_FLAG, theme.onTertiaryContainer, 14f, 4f);
        topCtrl.addView(flagBtn);

        topCtrl.addView(spaceH(6));

        TextView undoBtn = makeTopChip(
                "Undo",
                theme.glassTileBg,
                theme.textPrimary,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        undoLastPlay();
                    }
                });
        ProStudioUi.attachStartIcon(
                this, undoBtn, ProStudioUi.ICON_UNDO, theme.textPrimary, 14f, 4f);
        undoBtn.setEnabled(!undoStack.isEmpty());
        undoBtn.setAlpha(undoStack.isEmpty() ? 0.42f : 1f);
        topCtrl.addView(undoBtn);

        card.addView(topCtrl);
        card.addView(spaceV(14));

        // Quick Player Attribution Strip (Family Athletes + Loaded NFL/College Team Roster)
        List<GameState.RosterPlayer> familyPlayers = dbHelper.listFamilyPlayers();
        List<GameState.RosterPlayer> loadedSideRoster = loadedMatchupRosters.get(scoringTargetSide);

        if (!familyPlayers.isEmpty() || (loadedSideRoster != null && !loadedSideRoster.isEmpty())) {
            if (loadedSideRoster != null && !loadedSideRoster.isEmpty()) {
                HorizontalScrollView unitScroll = new HorizontalScrollView(this);
                unitScroll.setHorizontalScrollBarEnabled(false);
                LinearLayout unitRow = new LinearLayout(this);
                unitRow.setOrientation(LinearLayout.HORIZONTAL);
                String[][] units = {
                    {"skill", "Skill"}, {"Offense", "Offense"},
                    {"Defense", "Defense"}, {"Special Teams", "K/ST"}, {"all", "All"}
                };
                for (final String[] u : units) {
                    boolean uActive = u[0].equals(activeRosterUnitFilter);
                    TextView ub = makeTopChip(
                            u[1],
                            uActive ? theme.primary : theme.glassTileBg,
                            uActive ? theme.onPrimary : theme.textSecondary,
                            new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    activeRosterUnitFilter = u[0];
                                    renderCurrentTab();
                                }
                            });
                    unitRow.addView(ub);
                    unitRow.addView(spaceH(6));
                }
                unitScroll.addView(unitRow);
                card.addView(unitScroll);
                card.addView(spaceV(8));
            }

            HorizontalScrollView pScroll = new HorizontalScrollView(this);
            pScroll.setHorizontalScrollBarEnabled(false);
            LinearLayout pRow = new LinearLayout(this);
            pRow.setOrientation(LinearLayout.HORIZONTAL);

            if (!selectedPlayerTag.isEmpty()) {
                pRow.addView(makeTopChip("+1 Snap (" + selectedPlayerTag + ")",
                        theme.secondaryContainer, theme.onSecondaryContainer,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                int cur = game.playerSnaps.containsKey(selectedPlayerTag)
                                        ? game.playerSnaps.get(selectedPlayerTag) : 0;
                                game.playerSnaps.put(selectedPlayerTag, cur + 1);
                                soundEngine.triggerTick();
                                dbHelper.saveActiveDraft(game);
                                toast(selectedPlayerTag + ": " + (cur + 1) + "/6 Plays");
                                renderCurrentTab();
                            }
                        }));
                pRow.addView(spaceH(6));
                pRow.addView(makeTopChip("✕ Clear",
                        theme.errorContainer, theme.onErrorContainer,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                selectedPlayerTag = "";
                                renderCurrentTab();
                            }
                        }));
                pRow.addView(spaceH(8));
            }

            for (final GameState.RosterPlayer fp : familyPlayers) {
                final String tag = fp.displayTag();
                boolean sel = tag.equals(selectedPlayerTag);
                int halfTds = "bayfl_flag".equals(game.levelId)
                        ? ProSidelineAnalyticsAndCards.getPlayerHalfTdCount(game, null, tag)
                        : 0;
                int snaps = game.playerSnaps.containsKey(tag) ? game.playerSnaps.get(tag) : 0;
                String suffix = "";
                if ("bayfl_flag".equals(game.levelId) && halfTds > 0) {
                    suffix += (halfTds >= 2) ? " 2/2 CAP" : (" (" + halfTds + "/2 TD)");
                }
                if (snaps > 0) {
                    suffix += (snaps >= 6) ? (" ✓" + snaps + "p") : (" [" + snaps + "/6p]");
                }
                int chipBg = sel
                        ? theme.primary
                        : (halfTds >= 2 ? theme.errorContainer : theme.glassTileBg);
                int chipFg = sel
                        ? theme.onPrimary
                        : (halfTds >= 2 ? theme.onErrorContainer : theme.textPrimary);
                pRow.addView(makeTopChip(
                        tag + suffix,
                        chipBg,
                        chipFg,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                selectedPlayerTag = tag.equals(selectedPlayerTag) ? "" : tag;
                                renderCurrentTab();
                            }
                        }));
                pRow.addView(spaceH(6));
            }

            if (loadedSideRoster != null) {
                int shown = 0;
                for (final GameState.RosterPlayer rp : loadedSideRoster) {
                    if ("skill".equals(activeRosterUnitFilter)
                            && !EspnRosterClient.SKILL_POSITIONS.contains(rp.position)) {
                        continue;
                    }
                    if (("Offense".equals(activeRosterUnitFilter)
                            || "Defense".equals(activeRosterUnitFilter)
                            || "Special Teams".equals(activeRosterUnitFilter))
                            && !activeRosterUnitFilter.equals(rp.unit)) {
                        continue;
                    }
                    final String tag = rp.displayTag();
                    boolean sel = tag.equals(selectedPlayerTag);
                    int halfTds = "bayfl_flag".equals(game.levelId)
                            ? ProSidelineAnalyticsAndCards.getPlayerHalfTdCount(game, scoringTargetSide, tag)
                            : 0;
                    String capTag = ("bayfl_flag".equals(game.levelId) && halfTds > 0)
                            ? (halfTds >= 2 ? " 2/2" : " (1/2)")
                            : "";
                    pRow.addView(makeTopChip(
                            rp.chipLabel() + capTag,
                            sel ? theme.primary : (halfTds >= 2 ? theme.errorContainer : theme.glassTileBg),
                            sel ? theme.onPrimary : (halfTds >= 2 ? theme.onErrorContainer : theme.textPrimary),
                            new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    selectedPlayerTag = tag.equals(selectedPlayerTag) ? "" : tag;
                                    renderCurrentTab();
                                }
                            }));
                    pRow.addView(spaceH(6));
                    shown++;
                    if (shown >= 55) break;
                }
            }

            pScroll.addView(pRow);
            card.addView(pScroll);
            card.addView(spaceV(12));
        }

        // Photographic Broadcast Scoring Grid:
        // - +6 TOUCHDOWN renders as a FULL-WIDTH endzone-pylon hero card
        // - Remaining scoring plays render in 2-column photographic stadium/turf/leather cards
        List<FootballRulesEngine.ScorePlay> secondaryPlays = new ArrayList<>();
        for (FootballRulesEngine.ScorePlay play : lvl.scoringPlays) {
            if (play.isTD) {
                card.addView(makeScoreTile(play));
                card.addView(spaceV(10));
            } else {
                secondaryPlays.add(play);
            }
        }

        for (int i = 0; i < secondaryPlays.size(); i += 2) {
            LinearLayout gridRow = new LinearLayout(this);
            gridRow.setOrientation(LinearLayout.HORIZONTAL);
            gridRow.addView(makeScoreTile(secondaryPlays.get(i)),
                    new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            if (i + 1 < secondaryPlays.size()) {
                gridRow.addView(spaceH(10));
                gridRow.addView(makeScoreTile(secondaryPlays.get(i + 1)),
                        new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            }
            card.addView(gridRow);
            card.addView(spaceV(10));
        }

        // Collapsible 0-Pt Big Play Highlight Strip (Sack, INT, TFL)
        LinearLayout hlToggleRow = new LinearLayout(this);
        hlToggleRow.setOrientation(LinearLayout.HORIZONTAL);
        hlToggleRow.setGravity(Gravity.CENTER_VERTICAL);
        hlToggleRow.setPadding(dp(10), dp(7), dp(10), dp(7));
        hlToggleRow.setBackground(UiTheme.roundedShape(this, theme.glassTileBg, 10f, theme.glassRimStroke, 1f));
        hlToggleRow.addView(makeText("Log Big Play Highlight (Sack, INT, TFL)", 11.8f, theme.textSecondary, true),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        hlToggleRow.addView(makeText(scoreboardHighlightsExpanded ? "▴" : "▾", 13f, theme.textSecondary, true));
        hlToggleRow.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                scoreboardHighlightsExpanded = !scoreboardHighlightsExpanded;
                soundEngine.triggerTick();
                renderCurrentTab();
            }
        });
        card.addView(hlToggleRow);

        if (scoreboardHighlightsExpanded) {
            card.addView(spaceV(8));
            HorizontalScrollView hlScroll = new HorizontalScrollView(this);
            hlScroll.setHorizontalScrollBarEnabled(false);
            LinearLayout hlRow = new LinearLayout(this);
            hlRow.setOrientation(LinearLayout.HORIZONTAL);
            for (final String hl : lvl.highlights) {
                hlRow.addView(makeTopChip(hl, theme.glassTileBg, theme.textPrimary, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        recordScoringOrHighlightPlay(scoringTargetSide, 0, hl, false);
                    }
                }));
                hlRow.addView(spaceH(7));
            }
            hlScroll.addView(hlRow);
            card.addView(hlScroll);
        }

        return card;
    }

    private View makeSegmentBtn(final String side, String label, int teamColor, String logoUrl) {
        boolean active = side.equals(scoringTargetSide);
        LinearLayout btn = new LinearLayout(this);
        btn.setOrientation(LinearLayout.HORIZONTAL);
        btn.setGravity(Gravity.CENTER);
        btn.setMinimumHeight(dp(38));
        btn.setPadding(dp(10), dp(5), dp(10), dp(5));
        if (active) {
            btn.setBackground(UiTheme.roundedShape(this, theme.primary, 10f, theme.glassRimStroke, 1f));
        }

        ProStudioUi.TeamCrestView crest = new ProStudioUi.TeamCrestView(this);
        crest.bindTeam(label, teamColor, logoUrl, active);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(dp(20), dp(20));
        clp.rightMargin = dp(6);
        btn.addView(crest, clp);

        TextView tv = makeText(label, 12.8f, active ? theme.onPrimary : theme.textSecondary, true);
        tv.setMaxLines(1);
        tv.setEllipsize(TextUtils.TruncateAt.END);
        btn.addView(tv);

        btn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                scoringTargetSide = side;
                soundEngine.triggerTick();
                renderAllChromeAndContent();
            }
        });
        UiTheme.attachSpringPress(btn);
        return btn;
    }

    private View makeScoreTile(final FootballRulesEngine.ScorePlay play) {
        String lower = play.label.toLowerCase(Locale.US);
        int photoRes;
        if (play.isTD) {
            photoRes = R.drawable.bg_td_pylon;
        } else if (lower.contains("field goal") || lower.contains("kick")
                || lower.contains("pat") || lower.contains("extra")) {
            photoRes = R.drawable.bg_fg_uprights;
        } else if (lower.contains("safety") || lower.contains("defense") || lower.contains("stop")) {
            photoRes = R.drawable.bg_helmet_turf;
        } else {
            photoRes = R.drawable.bg_football_macro;
        }

        LinearLayout tile = new LinearLayout(this);
        tile.setOrientation(LinearLayout.HORIZONTAL);
        tile.setGravity(Gravity.CENTER_VERTICAL);
        if (play.isTD) {
            tile.setMinimumHeight(dp(66));
            tile.setPadding(dp(14), dp(10), dp(14), dp(10));
            tile.setBackground(ProStudioUi.createPhotographicCardDrawable(
                    this,
                    photoRes,
                    getHighlightedTeamColor(),
                    0xFF071019,
                    14f,
                    134));

            TextView ptsTv = makeText("+" + play.points, 24f, 0xFF090C11, true);
            ProStudioUi.applyTabularDisplay(ptsTv, -0.01f);
            ptsTv.setGravity(Gravity.CENTER);
            ptsTv.setPadding(dp(10), dp(3), dp(10), dp(3));
            ptsTv.setBackground(UiTheme.roundedShape(this, GOLD_BANNER_BG, 8f, 0, 0f));
            tile.addView(ptsTv);
            tile.addView(spaceH(12));

            TextView tvLbl = makeText(play.label.toUpperCase(Locale.US), 19f, Color.WHITE, true);
            ProStudioUi.applyTabularDisplay(tvLbl, 0.04f);
            tile.addView(tvLbl, new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        } else {
            tile.setMinimumHeight(dp(54));
            tile.setPadding(dp(11), dp(8), dp(11), dp(8));
            tile.setBackground(ProStudioUi.createPhotographicCardDrawable(
                    this,
                    photoRes,
                    getHighlightedTeamColor(),
                    0xFF060E18,
                    12f,
                    148));

            TextView ptsTv = makeText("+" + play.points, 19f, GOLD_BANNER_BG, true);
            ProStudioUi.applyTabularDisplay(ptsTv, -0.01f);
            ptsTv.setGravity(Gravity.CENTER);
            ptsTv.setPadding(dp(8), dp(2), dp(8), dp(2));
            ptsTv.setBackground(UiTheme.roundedShape(this, 0x66000000, 6f, 0x22FFFFFF, 1f));
            tile.addView(ptsTv);
            tile.addView(spaceH(9));

            TextView tvLbl = makeText(play.label.toUpperCase(Locale.US), 13.5f, Color.WHITE, true);
            ProStudioUi.applyTabularDisplay(tvLbl, 0.03f);
            tvLbl.setMaxLines(1);
            tvLbl.setEllipsize(TextUtils.TruncateAt.END);
            tile.addView(tvLbl, new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        }

        tile.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                recordScoringOrHighlightPlay(scoringTargetSide, play.points, play.label, play.isTD);
            }
        });
        UiTheme.attachSpringPress(tile);
        return tile;
    }

    private View buildFieldTrackerCard(final FootballRulesEngine.LevelSpec lvl) {
        LinearLayout card = makeGlassCard(theme.glassCardBg);

        LinearLayout hdr = new LinearLayout(this);
        hdr.setOrientation(LinearLayout.HORIZONTAL);
        hdr.setGravity(Gravity.CENTER_VERTICAL);
        hdr.addView(makeSectionMicroKicker("LIVE TURF  •  " + game.fieldLength + " YD"),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        final TextView tvLiveSpotPill =
                makeText(
                        Wave28FastBreakErgonomicsSuite.formatFootballYardSpot(game),
                        10.5f,
                        0xFF7DD3FC,
                        true);
        ProStudioUi.applyMicroLabel(tvLiveSpotPill);
        tvLiveSpotPill.setPadding(dp(9), dp(4), dp(9), dp(4));
        tvLiveSpotPill.setBackground(
                UiTheme.roundedShape(this, 0x2638BDF8, 999f, 0x6638BDF8, 1f));
        tvLiveSpotPill.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                soundEngine.triggerTick();
                openWave28SwipeFieldSpotterSheet();
            }
        });
        hdr.addView(tvLiveSpotPill);
        hdr.addView(spaceH(6));

        final boolean playDrag = Wave28FastBreakErgonomicsSuite.isPlayGainDragMode(this);
        TextView tvDragMode =
                makeText(
                        playDrag ? "Drag: Play" : "Drag: 1st",
                        10.5f,
                        GOLD_BANNER_BG,
                        true);
        ProStudioUi.applyMicroLabel(tvDragMode);
        tvDragMode.setPadding(dp(9), dp(4), dp(9), dp(4));
        tvDragMode.setBackground(
                UiTheme.roundedShape(this, 0x26FCC934, 999f, 0x66FCC934, 1f));
        tvDragMode.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                boolean nowPlay =
                        Wave28FastBreakErgonomicsSuite.toggleFieldDragMode(MainActivity.this);
                soundEngine.triggerTick();
                toast(
                        nowPlay
                                ? "Field Swipe: Measure Play Gain / Chains"
                                : "Field Swipe: Spot Fresh 1st Down");
                renderCurrentTab();
            }
        });
        hdr.addView(tvDragMode);

        if (game.isInFlagNoRunZone()) {
            hdr.addView(spaceH(6));
            TextView nrz = makeText("NO-RUN ZONE", 10.5f, theme.onTertiaryContainer, true);
            ProStudioUi.applyMicroLabel(nrz);
            nrz.setPadding(dp(10), dp(4), dp(10), dp(4));
            nrz.setBackground(UiTheme.roundedShape(this, theme.tertiaryContainer, 999f, 0, 0f));
            hdr.addView(nrz);
        }
        card.addView(hdr);
        card.addView(spaceV(10));

        gridironFieldView = new GridironFieldView(this);
        gridironFieldView.bindState(game, lvl);
        if (safetyCastMgr != null) {
            SidelineSafetyAndCastManager.WeatherSnapshot wx = safetyCastMgr.getCachedWeather();
            if (wx != null) {
                gridironFieldView.setWindOverlay(wx.windMph, wx.windDeg, wx.windCardinal);
            }
        }
        gridironFieldView.setOnBallSwipeCommitListener(
                new GridironFieldView.OnBallSwipeCommitListener() {
                    @Override
                    public void onSwipePreview(int previewYardLine) {
                        tvLiveSpotPill.setText(
                                Wave28FastBreakErgonomicsSuite.formatFootballYardSpotFor(
                                        game.fieldLength, previewYardLine, game.possession));
                    }

                    @Override
                    public void onSwipeCommitted(int startYardLine, int finalYardLine) {
                        if (Wave28FastBreakErgonomicsSuite.isPlayGainDragMode(MainActivity.this)
                                && startYardLine != finalYardLine) {
                            game.ballOn = startYardLine;
                            int dir = "home".equals(game.possession) ? -1 : 1;
                            int signedGain = (finalYardLine - startYardLine) * dir;
                            adjustBallYards(
                                    signedGain,
                                    false,
                                    "Turf Swipe ("
                                            + (signedGain >= 0 ? ("+" + signedGain) : signedGain)
                                            + " yds)");
                        } else {
                            pushUndo();
                            game.prevBallOn = -1;
                            game.ballOn = finalYardLine;
                            game.yardsToGo =
                                    GameState.computeDefaultYardsToGo(
                                            lvl, game.ballOn, game.possession);
                            soundEngine.triggerTick();
                            dbHelper.saveActiveDraft(game);
                            renderCurrentTab();
                        }
                    }
                });
        card.addView(gridironFieldView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        card.addView(spaceV(12));

        // 1 Primary Horizontal Snap Row (Flag, -5, +3, +5, +10, Inc, 1st Down, Flip, More ▾)
        HorizontalScrollView primaryScroll = new HorizontalScrollView(this);
        primaryScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout snapRow = new LinearLayout(this);
        snapRow.setOrientation(LinearLayout.HORIZONTAL);

        TextView fieldFlagChip = makeTopChip("Flag", theme.errorContainer, theme.onErrorContainer, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showPenaltyEnforcerSheet();
            }
        });
        ProStudioUi.attachStartIcon(
                this, fieldFlagChip, ProStudioUi.ICON_FLAG, theme.onErrorContainer, 13.5f, 4f);
        snapRow.addView(fieldFlagChip);

        int[] coreDeltas = {-5, 3, 5, 10};
        for (final int d : coreDeltas) {
            snapRow.addView(spaceH(6));
            String txt = (d > 0 ? ("+" + d) : String.valueOf(d));
            int chipBg = d >= 10 ? theme.secondaryContainer : theme.glassTileBg;
            int chipFg = d >= 10 ? theme.onSecondaryContainer : theme.textPrimary;
            snapRow.addView(makeTopChip(txt, chipBg, chipFg, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    adjustBallYards(d, false, "");
                }
            }));
        }

        snapRow.addView(spaceH(6));
        snapRow.addView(makeTopChip("Inc", theme.glassTileBg, theme.textPrimary, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                executeIncompletePassPlay();
            }
        }));

        snapRow.addView(spaceH(6));
        snapRow.addView(makeTopChip("1st Down", theme.primary, theme.onPrimary, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pushUndo();
                game.down = 1;
                game.yardsToGo = GameState.computeDefaultYardsToGo(lvl, game.ballOn, game.possession);
                resetPlayClockToLevelDefault(lvl);
                soundEngine.triggerTick();
                dbHelper.saveActiveDraft(game);
                renderCurrentTab();
            }
        }));

        snapRow.addView(spaceH(6));
        snapRow.addView(makeTopChip("Flip ⇄", theme.glassTileBg, theme.textPrimary, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pushUndo();
                game.possession = "away".equals(game.possession) ? "home" : "away";
                scoringTargetSide = game.possession;
                game.down = 1;
                game.prevBallOn = -1;
                game.yardsToGo = GameState.computeDefaultYardsToGo(lvl, game.ballOn, game.possession);
                resetPlayClockToLevelDefault(lvl);
                soundEngine.triggerTick();
                dbHelper.saveActiveDraft(game);
                renderAllChromeAndContent();
            }
        }));

        snapRow.addView(spaceH(6));
        snapRow.addView(makeTopChip(
                fieldMoreExpanded ? "Less ▴" : "More ▾",
                fieldMoreExpanded ? theme.primaryContainer : theme.glassTileBg,
                fieldMoreExpanded ? theme.onPrimaryContainer : theme.textSecondary,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        fieldMoreExpanded = !fieldMoreExpanded;
                        soundEngine.triggerTick();
                        renderCurrentTab();
                    }
                }));

        primaryScroll.addView(snapRow);
        card.addView(primaryScroll);

        // Progressive Drawer: Situational & Special Teams Controls
        if (fieldMoreExpanded) {
            card.addView(spaceV(10));
            HorizontalScrollView moreScroll = new HorizontalScrollView(this);
            moreScroll.setHorizontalScrollBarEnabled(false);
            LinearLayout qpRow = new LinearLayout(this);
            qpRow.setOrientation(LinearLayout.HORIZONTAL);

            int[] extraDeltas = {-1, 15, 25};
            for (final int d : extraDeltas) {
                String txt = (d > 0 ? ("+" + d) : String.valueOf(d)) + " yd";
                qpRow.addView(makeTopChip(txt, theme.glassTileBg, theme.textPrimary, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        adjustBallYards(d, false, "");
                    }
                }));
                qpRow.addView(spaceH(6));
            }

            qpRow.addView(makeTopChip("Pass +12", theme.primaryContainer, theme.onPrimaryContainer, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    adjustBallYards(12, false, "Completed Pass (+12 yds)");
                }
            }));
            qpRow.addView(spaceH(6));
            qpRow.addView(makeTopChip("Out (+4)", theme.glassTileBg, theme.textPrimary, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    adjustBallYards(4, true, "Out of Bounds (+4 yds)");
                }
            }));
            qpRow.addView(spaceH(6));
            qpRow.addView(makeTopChip("Sack (−5)", theme.glassTileBg, theme.textPrimary, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    adjustBallYards(-5, false, "Sack (-5 yds)");
                }
            }));
            qpRow.addView(spaceH(6));
            qpRow.addView(makeTopChip(
                    "bayfl_flag".equals(game.levelId) ? "Coach Punt (30y)" : "Punt",
                    theme.secondaryContainer, theme.onSecondaryContainer, new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            executePuntTurnoverPlay(35);
                        }
                    }));
            qpRow.addView(spaceH(6));
            if (BayflLeagueManager.isBayflWalkOff20PuntLevel(game.levelId)) {
                qpRow.addView(makeTopChip("Walk-Off (+20)", GOLD_BANNER_BG, GOLD_BANNER_FG,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                executeBayflWalkOff20Punt();
                            }
                        }));
                qpRow.addView(spaceH(6));
            }
            qpRow.addView(makeTopChip(
                    "bayfl_flag".equals(game.levelId) ? "Interception ⇄" : "INT / Fumble ⇄",
                    theme.tertiaryContainer, theme.onTertiaryContainer, new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            executeInstantTurnoverPlay(
                                    "bayfl_flag".equals(game.levelId) ? "Interception" : "Turnover (INT / Fumble)");
                        }
                    }));
            qpRow.addView(spaceH(6));
            qpRow.addView(makeTopChip("Next Down", theme.glassTileBg, theme.textPrimary, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    pushUndo();
                    boolean flipped = false;
                    if (game.down < 4) {
                        game.down++;
                    } else {
                        game.possession = "away".equals(game.possession) ? "home" : "away";
                        scoringTargetSide = game.possession;
                        game.down = 1;
                        game.prevBallOn = -1;
                        game.yardsToGo = GameState.computeDefaultYardsToGo(lvl, game.ballOn, game.possession);
                        flipped = true;
                    }
                    resetPlayClockToLevelDefault(lvl);
                    soundEngine.triggerTick();
                    dbHelper.saveActiveDraft(game);
                    if (flipped) {
                        renderAllChromeAndContent();
                    } else {
                        renderCurrentTab();
                    }
                }
            }));

            moreScroll.addView(qpRow);
            card.addView(moreScroll);
        }

        return card;
    }

    private void openWave28SwipeFieldSpotterSheet() {
        Wave28FastBreakErgonomicsSuite.showSwipeFieldSpotterSheet(
                this,
                theme,
                game,
                new Wave28FastBreakErgonomicsSuite.BallSpotApplyCallback() {
                    @Override
                    public void onApplyBallSpot(
                            int yardLine, boolean resetFirstDown, String hashMark) {
                        pushUndo();
                        FootballRulesEngine.LevelSpec lvl =
                                FootballRulesEngine.getLevelById(game.levelId);
                        game.prevBallOn = -1;
                        game.ballOn = yardLine;
                        if (resetFirstDown) {
                            game.down = 1;
                            game.yardsToGo =
                                    GameState.computeDefaultYardsToGo(
                                            lvl, game.ballOn, game.possession);
                        }
                        resetPlayClockToLevelDefault(lvl);
                        soundEngine.triggerTick();
                        dbHelper.saveActiveDraft(game);
                        renderAllChromeAndContent();
                        toast(
                                "Spotted ball at "
                                        + Wave28FastBreakErgonomicsSuite.formatFootballYardSpot(
                                                game));
                    }
                });
    }

    private void openWave28DriveStartTurnoverSheet() {
        Wave28FastBreakErgonomicsSuite.showDriveStartAndTurnoverSheet(
                this,
                theme,
                game,
                new Wave28FastBreakErgonomicsSuite.DriveTurnoverApplyCallback() {
                    @Override
                    public void onApplyDriveTurnover(
                            String nextPossessionSide, int newBallOn, String playLabel) {
                        pushUndo();
                        FootballRulesEngine.LevelSpec lvl =
                                FootballRulesEngine.getLevelById(game.levelId);
                        game.possession = nextPossessionSide;
                        scoringTargetSide = nextPossessionSide;
                        game.prevBallOn = -1;
                        game.ballOn =
                                Math.min(game.fieldLength - 1, Math.max(1, newBallOn));
                        game.down = 1;
                        game.yardsToGo =
                                GameState.computeDefaultYardsToGo(
                                        lvl, game.ballOn, nextPossessionSide);
                        resetPlayClockToLevelDefault(lvl);
                        recordScoringOrHighlightPlay(nextPossessionSide, 0, playLabel, false);
                        dbHelper.saveActiveDraft(game);
                        renderAllChromeAndContent();
                    }
                });
    }

    private void openWave28QuarterHalftimeChecklistSheet() {
        final FootballRulesEngine.LevelSpec lvl =
                FootballRulesEngine.getLevelById(game.levelId);
        Wave28FastBreakErgonomicsSuite.showQuarterHalftimeTransitionSheet(
                this,
                theme,
                game,
                lvl,
                dbHelper.listFamilyPlayers(),
                new Wave28FastBreakErgonomicsSuite.PeriodTransitionApplyCallback() {
                    @Override
                    public void onApplyPeriodTransition(
                            int nextPeriod,
                            boolean isHalftime,
                            String secondHalfReceiver,
                            int resetTimeoutsTo) {
                        pushUndo();
                        stopClocks();
                        game.period = nextPeriod;
                        game.ensurePeriodIndex(nextPeriod - 1);
                        game.clockSeconds = Math.max(1, game.periodMinutes) * 60;
                        if (isHalftime) {
                            game.awayTimeouts = resetTimeoutsTo;
                            game.homeTimeouts = resetTimeoutsTo;
                            game.possession = secondHalfReceiver;
                            scoringTargetSide = secondHalfReceiver;
                            int startOwn = game.fieldLength <= 60 ? 5 : 25;
                            game.ballOn =
                                    "away".equals(secondHalfReceiver)
                                            ? startOwn
                                            : (game.fieldLength - startOwn);
                            game.down = 1;
                            game.prevBallOn = -1;
                            game.yardsToGo =
                                    GameState.computeDefaultYardsToGo(
                                            lvl, game.ballOn, secondHalfReceiver);
                        } else {
                            game.ballOn =
                                    Math.min(
                                            game.fieldLength - 1,
                                            Math.max(1, game.fieldLength - game.ballOn));
                            game.prevBallOn = -1;
                        }
                        resetPlayClockToLevelDefault(lvl);
                        soundEngine.playEvent("whistle");
                        dbHelper.saveActiveDraft(game);
                        renderAllChromeAndContent();
                        toast(
                                isHalftime
                                        ? ("2nd Half ready — Timeouts reset to "
                                                + resetTimeoutsTo
                                                + "!")
                                        : ("Advanced to Period " + nextPeriod + "!"));
                    }
                });
    }

    private void openWave28FastBreakShortcutsSheet() {
        Wave28FastBreakErgonomicsSuite.showFastBreakShortcutsCustomizerSheet(
                this,
                theme,
                game,
                new Runnable() {
                    @Override
                    public void run() {
                        renderCurrentTab();
                    }
                });
    }

    private Wave28FastBreakErgonomicsSuite.FastBreakDeckCallbacks buildWave28FastBreakCallbacks() {
        return new Wave28FastBreakErgonomicsSuite.FastBreakDeckCallbacks() {
            @Override
            public void onRerenderTab() {
                renderCurrentTab();
            }

            @Override
            public void onOpenDriveSpotter() {
                openWave28DriveStartTurnoverSheet();
            }

            @Override
            public void onOpenTransitionChecklist() {
                openWave28QuarterHalftimeChecklistSheet();
            }

            @Override
            public void onOpenShortcutsCustomizer() {
                openWave28FastBreakShortcutsSheet();
            }

            @Override
            public void onTriggerShortcut(String shortcutId) {
                FootballRulesEngine.LevelSpec lvl =
                        FootballRulesEngine.getLevelById(game.levelId);
                String defSide = "away".equals(game.possession) ? "home" : "away";
                if ("first_down".equals(shortcutId)) {
                    pushUndo();
                    game.down = 1;
                    game.yardsToGo =
                            GameState.computeDefaultYardsToGo(
                                    lvl, game.ballOn, game.possession);
                    resetPlayClockToLevelDefault(lvl);
                    soundEngine.triggerTick();
                    dbHelper.saveActiveDraft(game);
                    renderCurrentTab();
                } else if ("sack_5".equals(shortcutId)) {
                    adjustBallYards(-5, false, "Sack (-5 yds)");
                } else if ("inc_pass".equals(shortcutId)) {
                    executeIncompletePassPlay();
                } else if ("turnover_here".equals(shortcutId)) {
                    pushUndo();
                    game.possession = defSide;
                    scoringTargetSide = defSide;
                    game.down = 1;
                    game.prevBallOn = -1;
                    game.yardsToGo =
                            GameState.computeDefaultYardsToGo(lvl, game.ballOn, defSide);
                    resetPlayClockToLevelDefault(lvl);
                    soundEngine.triggerTick();
                    dbHelper.saveActiveDraft(game);
                    renderAllChromeAndContent();
                } else if ("timeout_poss".equals(shortcutId)) {
                    pushUndo();
                    stopClocks();
                    if ("away".equals(game.possession) && game.awayTimeouts > 0) {
                        game.awayTimeouts--;
                    } else if ("home".equals(game.possession) && game.homeTimeouts > 0) {
                        game.homeTimeouts--;
                    }
                    recordScoringOrHighlightPlay(
                            game.possession, 0, "Charged Timeout", false);
                } else if ("flag_pull".equals(shortcutId)) {
                    adjustBallYards(3, false, "Flag Pull (+3 yds)");
                } else if ("flag_7s_sack".equals(shortcutId)) {
                    adjustBallYards(0, false, "7.0s Flag Pass Clock Expired");
                } else if ("seven_stop_2".equals(shortcutId)) {
                    recordScoringOrHighlightPlay(
                            defSide, 2, "7v7 Defensive Stop (+2)", false);
                } else if ("seven_int_3".equals(shortcutId)) {
                    recordScoringOrHighlightPlay(
                            defSide, 3, "7v7 Interception (+3)", false);
                } else if ("seven_sack_2".equals(shortcutId)) {
                    recordScoringOrHighlightPlay(
                            defSide, 2, "7v7 Coverage Sack (+2)", false);
                } else if ("drive_spotter".equals(shortcutId)) {
                    openWave28DriveStartTurnoverSheet();
                } else if ("qtr_check".equals(shortcutId)) {
                    openWave28QuarterHalftimeChecklistSheet();
                }
            }

            @Override
            public void onQuickFixAction(String act) {
                if ("qtr_check".equals(act)) {
                    openWave28QuarterHalftimeChecklistSheet();
                    return;
                }
                pushUndo();
                FootballRulesEngine.LevelSpec lvl =
                        FootballRulesEngine.getLevelById(game.levelId);
                int dir = "home".equals(game.possession) ? -1 : 1;
                int pIdx = Math.max(0, game.period - 1);
                game.ensurePeriodIndex(pIdx);

                if ("yd_minus1".equals(act)) {
                    game.ballOn =
                            Math.min(
                                    game.fieldLength - 1,
                                    Math.max(1, game.ballOn - dir));
                    game.yardsToGo =
                            Math.min(game.fieldLength, Math.max(1, game.yardsToGo + 1));
                } else if ("yd_plus1".equals(act)) {
                    game.ballOn =
                            Math.min(
                                    game.fieldLength - 1,
                                    Math.max(1, game.ballOn + dir));
                    game.yardsToGo = Math.max(1, game.yardsToGo - 1);
                } else if ("flip_poss".equals(act)) {
                    game.possession = "away".equals(game.possession) ? "home" : "away";
                    scoringTargetSide = game.possession;
                    game.down = 1;
                    game.prevBallOn = -1;
                    game.yardsToGo =
                            GameState.computeDefaultYardsToGo(
                                    lvl, game.ballOn, game.possession);
                } else if ("clk_minus15".equals(act)) {
                    game.clockSeconds = Math.max(0, game.clockSeconds - 15);
                } else if ("clk_plus15".equals(act)) {
                    game.clockSeconds = Math.min(3600, game.clockSeconds + 15);
                } else if ("away_minus1".equals(act) && game.awayScore > 0) {
                    game.awayScore--;
                    game.awayPeriodScores.set(
                            pIdx, Math.max(0, game.awayPeriodScores.get(pIdx) - 1));
                } else if ("away_plus1".equals(act)) {
                    game.awayScore++;
                    game.awayPeriodScores.set(pIdx, game.awayPeriodScores.get(pIdx) + 1);
                } else if ("home_minus1".equals(act) && game.homeScore > 0) {
                    game.homeScore--;
                    game.homePeriodScores.set(
                            pIdx, Math.max(0, game.homePeriodScores.get(pIdx) - 1));
                } else if ("home_plus1".equals(act)) {
                    game.homeScore++;
                    game.homePeriodScores.set(pIdx, game.homePeriodScores.get(pIdx) + 1);
                }
                soundEngine.triggerTick();
                dbHelper.saveActiveDraft(game);
                renderAllChromeAndContent();
            }
        };
    }

    private View buildBoxScoreCard() {
        LinearLayout card = makeGlassCard(theme.glassCardBg);
        card.addView(makeText("Box Score by Period", 15f, theme.textPrimary, true));
        card.addView(spaceV(8));

        int cols = Math.max(game.totalPeriods,
                Math.max(game.period, Math.max(game.awayPeriodScores.size(), game.homePeriodScores.size())));

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        TextView tmHdr = makeText("TEAM", 10.5f, theme.textSecondary, true);
        ProStudioUi.applyMicroLabel(tmHdr);
        header.addView(tmHdr, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 2.35f));
        for (int i = 0; i < cols; i++) {
            TextView th = makeText(game.getPeriodShortLabel(i + 1), 10.5f, theme.textSecondary, true);
            ProStudioUi.applyMicroLabel(th);
            th.setGravity(Gravity.CENTER);
            header.addView(th, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        }
        TextView totH = makeText("TOT", 10.5f, theme.textSecondary, true);
        ProStudioUi.applyMicroLabel(totH);
        totH.setGravity(Gravity.END);
        header.addView(totH, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.1f));
        card.addView(header);
        card.addView(spaceV(6));

        card.addView(makeBoxScoreRow(
                game.awayName, game.parseAwayColor(), game.awayLogoUrl, game.awayPeriodScores, game.awayScore, cols));
        card.addView(spaceV(5));
        card.addView(makeBoxScoreRow(
                game.homeName, game.parseHomeColor(), game.homeLogoUrl, game.homePeriodScores, game.homeScore, cols));
        return card;
    }

    private View makeBoxScoreRow(
            String team, int teamColor, String logoUrl, List<Integer> scores, int total, int cols) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(9), dp(8), dp(10), dp(8));
        row.setBackground(UiTheme.roundedShape(this, theme.glassTileBg, 14f, theme.glassRimStroke, 1f));

        LinearLayout teamCell = new LinearLayout(this);
        teamCell.setOrientation(LinearLayout.HORIZONTAL);
        teamCell.setGravity(Gravity.CENTER_VERTICAL);

        ProStudioUi.TeamCrestView crest = new ProStudioUi.TeamCrestView(this);
        crest.bindTeam(team, teamColor, logoUrl, false);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(dp(22), dp(22));
        clp.rightMargin = dp(7);
        teamCell.addView(crest, clp);

        TextView tm = makeText(team, 13f, theme.textPrimary, true);
        tm.setMaxLines(1);
        tm.setEllipsize(TextUtils.TruncateAt.END);
        teamCell.addView(tm);
        row.addView(teamCell, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 2.35f));

        for (int i = 0; i < cols; i++) {
            int val = i < scores.size() ? scores.get(i) : 0;
            TextView cell = makeText(String.valueOf(val), 13.5f, theme.textPrimary, false);
            ProStudioUi.applyTabularDisplay(cell, 0f);
            cell.setGravity(Gravity.CENTER);
            row.addView(cell, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        }

        TextView tot = makeText(String.valueOf(total), 16f, theme.primary, true);
        ProStudioUi.applyTabularDisplay(tot, 0f);
        tot.setGravity(Gravity.END);
        row.addView(tot, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.1f));
        return row;
    }

    private View buildPlayFeedCard() {
        LinearLayout card = makeGlassCard(theme.glassCardBg);
        card.addView(makeText(
                "Play-by-Play & Penalty Log (" + game.plays.size() + ")",
                15f, theme.textPrimary, true));
        card.addView(spaceV(8));

        if (game.plays.isEmpty()) {
            card.addView(makeText(
                    "No plays logged yet — tap Touchdown, Flag, or any highlight above!",
                    12.5f, theme.textSecondary, false));
            return card;
        }

        int max = Math.min(game.plays.size(), 30);
        for (int i = 0; i < max; i++) {
            GameState.PlayEntry p = game.plays.get(i);
            boolean isHomeEntry = "home".equals(p.side);
            int entryColor = isHomeEntry ? game.parseHomeColor() : game.parseAwayColor();
            String entryLogo = isHomeEntry ? game.homeLogoUrl : game.awayLogoUrl;

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(11), dp(9), dp(12), dp(9));
            row.setBackground(UiTheme.roundedShape(this, theme.glassTileBg, 16f, theme.glassRimStroke, 1f));

            ProStudioUi.TeamCrestView crest = new ProStudioUi.TeamCrestView(this);
            crest.bindTeam(p.teamName, entryColor, entryLogo, p.points >= 6);
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(dp(26), dp(26));
            clp.rightMargin = dp(10);
            row.addView(crest, clp);

            LinearLayout left = new LinearLayout(this);
            left.setOrientation(LinearLayout.VERTICAL);
            TextView metaTv = makeText(p.periodLabel + " • " + p.time, 10.5f, theme.textSecondary, true);
            ProStudioUi.applyTabularSans(metaTv, 0.03f);
            left.addView(metaTv);
            String pts = p.points > 0 ? (" (+" + p.points + ")") : "";
            String who = p.player.isEmpty() ? "" : (" • " + p.player);
            left.addView(makeText(p.teamName + ": " + p.label + pts + who, 13f, theme.textPrimary, true));

            row.addView(left, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            row.addView(spaceH(8));
            TextView scorePill = makeText(p.awayScore + " – " + p.homeScore, 14.5f, theme.primary, true);
            ProStudioUi.applyTabularDisplay(scorePill, 0.01f);
            row.addView(scorePill);

            card.addView(row);
            if (i < max - 1) card.addView(spaceV(6));
        }
        return card;
    }

    // =========================================================================
    // UNIFIED 4-TAB BROADCAST TELEMETRY DOCK + PHOTOGRAPHIC MINI LAUNCHERS (v4.2.0)
    // =========================================================================
    private View buildTelemetryDockCard(final FootballRulesEngine.LevelSpec lvl) {
        LinearLayout wrapper = new LinearLayout(this);
        wrapper.setOrientation(LinearLayout.VERTICAL);

        // 4-Tab Segmented Switcher: BOX | PLAYS | WIN AI | DRIVES
        LinearLayout tabBar = new LinearLayout(this);
        tabBar.setOrientation(LinearLayout.HORIZONTAL);
        tabBar.setPadding(dp(5), dp(5), dp(5), dp(5));
        tabBar.setBackground(UiTheme.roundedShape(this, theme.glassCardBg, 999f, theme.glassRimStroke, 1f));

        String[][] tabs = {
            {"box", "BOX"},
            {"plays", "PLAYS (" + game.plays.size() + ")"},
            {"win", game.down == 4 ? "4TH AI •" : "WIN AI"},
            {"drives", "DRIVES"}
        };
        for (int i = 0; i < tabs.length; i++) {
            final String tabKey = tabs[i][0];
            String tabLabel = tabs[i][1];
            boolean sel = tabKey.equals(activeTelemetryTab);

            TextView btn = makeText(
                    tabLabel,
                    11.5f,
                    sel ? theme.onPrimary : ("win".equals(tabKey) && game.down == 4 ? GOLD_BANNER_BG : theme.textSecondary),
                    true);
            ProStudioUi.applyMicroLabel(btn);
            btn.setGravity(Gravity.CENTER);
            btn.setMinimumHeight(dp(38));
            btn.setPadding(dp(8), dp(8), dp(8), dp(8));
            if (sel) {
                btn.setBackground(UiTheme.roundedShape(this, theme.primary, 999f, 0, 0f));
            }
            btn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (!tabKey.equals(activeTelemetryTab)) {
                        activeTelemetryTab = tabKey;
                        soundEngine.triggerTick();
                        renderCurrentTab();
                    }
                }
            });
            UiTheme.attachSpringPress(btn);
            tabBar.addView(btn, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            if (i < tabs.length - 1) {
                tabBar.addView(spaceH(4));
            }
        }
        wrapper.addView(tabBar);
        wrapper.addView(spaceV(12));

        if ("plays".equals(activeTelemetryTab)) {
            wrapper.addView(buildPlayFeedCard());
        } else if ("win".equals(activeTelemetryTab)) {
            wrapper.addView(buildWinProbabilityAndFourthDownCard(lvl));
        } else if ("drives".equals(activeTelemetryTab)) {
            wrapper.addView(buildDriveChartCard());
        } else {
            View perfStrip = Wave7LiveHubSuite.buildTopPerformersStrip(
                    this, theme, game, loadedMatchupRosters);
            if (perfStrip != null) {
                wrapper.addView(perfStrip);
                wrapper.addView(spaceV(12));
            }
            wrapper.addView(buildBoxScoreCard());
            wrapper.addView(spaceV(12));

            // 3 Photographic Broadcast Quick-Launch Mini Cards: LINEUP | RADAR | 4TH AI
            LinearLayout miniRow = new LinearLayout(this);
            miniRow.setOrientation(LinearLayout.HORIZONTAL);
            miniRow.addView(
                    makePhotoQuickLaunchMiniCard(
                            R.drawable.bg_helmet_turf,
                            "TURF",
                            "LINEUP",
                            new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    showDepthChartBoardSheet();
                                }
                            }),
                    new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            miniRow.addView(spaceH(8));
            miniRow.addView(
                    makePhotoQuickLaunchMiniCard(
                            R.drawable.bg_stadium_aerial,
                            "SPRAY",
                            "RADAR",
                            new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    showSprayTendencyRadarSheet();
                                }
                            }),
                    new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            miniRow.addView(spaceH(8));
            miniRow.addView(
                    makePhotoQuickLaunchMiniCard(
                            R.drawable.bg_fg_uprights,
                            "COACH",
                            "4TH AI",
                            new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    showWinProbAndAnalyticsCoachSheet();
                                }
                            }),
                    new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            wrapper.addView(miniRow);
        }

        return wrapper;
    }

    private View makePhotoQuickLaunchMiniCard(
            int photoResId, String kicker, String title, View.OnClickListener onClick) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.BOTTOM);
        box.setMinimumHeight(dp(78));
        box.setPadding(dp(12), dp(10), dp(12), dp(10));
        box.setBackground(ProStudioUi.createPhotographicCardDrawable(
                this,
                photoResId,
                getHighlightedTeamColor(),
                0xFF071019,
                20f,
                134));

        TextView tvK = makeText(kicker, 9.2f, GOLD_BANNER_BG, true);
        ProStudioUi.applyMicroLabel(tvK);
        box.addView(tvK);

        TextView tvT = makeText(title, 14f, Color.WHITE, true);
        ProStudioUi.applyTabularDisplay(tvT, 0.03f);
        box.addView(tvT);

        box.setOnClickListener(onClick);
        UiTheme.attachSpringPress(box);
        return box;
    }

    // =========================================================================
    // TAB 2: FAMILY PLAYERS & ROSTERS (PHOTOGRAPHIC ATHLETE CARDS + PROGRESSIVE DRAWER)
    // =========================================================================
    private void buildRosterTab() {
        HorizontalScrollView heroScroll = new HorizontalScrollView(this);
        heroScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout heroChips = new LinearLayout(this);
        heroChips.setOrientation(LinearLayout.HORIZONTAL);

        heroChips.addView(makeTopChip("NFL & NCAA Rosters", GOLD_BANNER_BG, GOLD_BANNER_FG,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        showRosterDirectorySheet();
                    }
                }));
        heroChips.addView(spaceH(6));

        heroChips.addView(makeTopChip("BAYFL Youth Clubs", 0xD8111B27, Color.WHITE,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        showBayflYouthHubSheet();
                    }
                }));
        heroChips.addView(spaceH(6));

        TextView btnDepth = makeTopChip("Depth Chart", 0xD8111B27, Color.WHITE,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        showDepthChartBoardSheet();
                    }
                });
        ProStudioUi.attachStartIcon(this, btnDepth, ProStudioUi.ICON_FORMATION, GOLD_BANNER_BG, 14f, 5f);
        heroChips.addView(btnDepth);
        heroScroll.addView(heroChips);

        contentColumn.addView(ProStudioUi.buildPhotographicHeroCard(
                this,
                R.drawable.bg_helmet_turf,
                theme.primary,
                "TEAM ROSTERS  •  NFL & NCAA  •  YOUTH CLUBS",
                "ROSTERS & LINEUPS",
                heroScroll));
        contentColumn.addView(spaceV(10));

        // Progressive Drawer: 12 Coaching, Film & Combine Tools
        LinearLayout subtoolsCard = makeGlassCard(theme.glassCardBg);
        subtoolsCard.setPadding(dp(14), dp(10), dp(14), dp(10));
        LinearLayout stHdr = new LinearLayout(this);
        stHdr.setOrientation(LinearLayout.HORIZONTAL);
        stHdr.setGravity(Gravity.CENTER_VERTICAL);
        stHdr.addView(makeText("Coaching, Film & Combine Tools (12)", 12.5f, theme.textSecondary, true),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        stHdr.addView(makeText(rosterToolsExpanded ? "▴" : "▾", 14f, theme.textSecondary, true));
        stHdr.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                rosterToolsExpanded = !rosterToolsExpanded;
                soundEngine.triggerTick();
                renderCurrentTab();
            }
        });
        subtoolsCard.addView(stHdr);

        if (rosterToolsExpanded) {
            subtoolsCard.addView(spaceV(10));
            HorizontalScrollView tScroll1 = new HorizontalScrollView(this);
            tScroll1.setHorizontalScrollBarEnabled(false);
            LinearLayout r1 = new LinearLayout(this);
            r1.setOrientation(LinearLayout.HORIZONTAL);
            r1.addView(makeTopChip("Film Room", theme.glassTileBg, theme.textPrimary, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Wave12FlagshipSuite.showFilmRoomTelestratorSheet(MainActivity.this, theme, game);
                }
            }));
            r1.addView(spaceH(6));
            r1.addView(makeTopChip("2D Spray & Gaps", theme.glassTileBg, theme.textPrimary, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Wave12FlagshipSuite.showNextGenSprayAndRunGapSheet(MainActivity.this, theme, game);
                }
            }));
            r1.addView(spaceH(6));
            r1.addView(makeTopChip("Coverage Board", theme.glassTileBg, theme.textPrimary, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Wave13V5MajorSuite.showDefensiveCoverageBoardSheet(MainActivity.this, theme, game);
                }
            }));
            r1.addView(spaceH(6));
            r1.addView(makeTopChip("Call Sheet", theme.glassTileBg, theme.textPrimary, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Wave13V5MajorSuite.showCoordinatorCallSheetDialog(
                            MainActivity.this, theme, game, dbHelper.listFamilyPlayers());
                }
            }));
            r1.addView(spaceH(6));
            r1.addView(makeTopChip("Motion Playbook", theme.glassTileBg, theme.textPrimary, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Wave8ProEcosystemSuite.showAnimatedPlaybookSheet(MainActivity.this, theme);
                }
            }));
            r1.addView(spaceH(6));
            r1.addView(makeTopChip("Special Teams", theme.glassTileBg, theme.textPrimary, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Wave13V5MajorSuite.showSpecialTeamsLabSheet(MainActivity.this, theme, game);
                }
            }));
            tScroll1.addView(r1);
            subtoolsCard.addView(tScroll1);
            subtoolsCard.addView(spaceV(6));

            HorizontalScrollView tScroll2 = new HorizontalScrollView(this);
            tScroll2.setHorizontalScrollBarEnabled(false);
            LinearLayout r2 = new LinearLayout(this);
            r2.setOrientation(LinearLayout.HORIZONTAL);
            r2.addView(makeTopChip("40-Yd Combine", theme.glassTileBg, theme.textPrimary, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    showCombineLabSheet();
                }
            }));
            r2.addView(spaceH(6));
            r2.addView(makeTopChip("Offseason Log", theme.glassTileBg, theme.textPrimary, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Wave10Season2027Suite.showOffseasonProgressionSheet(
                            MainActivity.this, theme, dbHelper.listFamilyPlayers(), 0.0);
                }
            }));
            r2.addView(spaceH(6));
            r2.addView(makeTopChip("Practice Horn", theme.glassTileBg, theme.textPrimary, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Wave10Season2027Suite.showPracticeScriptTimerSheet(MainActivity.this, theme, soundEngine);
                }
            }));
            r2.addView(spaceH(6));
            r2.addView(makeTopChip("Gear & Forms", theme.glassTileBg, theme.textPrimary, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Wave9UtilitySuite.showEquipmentAndPaperworkVaultSheet(
                            MainActivity.this, theme, dbHelper.listFamilyPlayers());
                }
            }));
            r2.addView(spaceH(6));
            r2.addView(makeTopChip("Safety Log", theme.glassTileBg, theme.textPrimary, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Wave9UtilitySuite.showSidelineInjuryAndEmergencySheet(
                            MainActivity.this, theme, game, dbHelper.listFamilyPlayers());
                }
            }));
            r2.addView(spaceH(6));
            r2.addView(makeTopChip("Player Cards", theme.glassTileBg, theme.textPrimary, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    showHolographicTradingCardSheet(null);
                }
            }));
            tScroll2.addView(r2);
            subtoolsCard.addView(tScroll2);
        }
        contentColumn.addView(subtoolsCard);
        contentColumn.addView(spaceV(12));

        List<GameState.RosterPlayer> players = dbHelper.listFamilyPlayers();

        // Roster Header Bar + Progressive "+ Add Athlete" Drawer Trigger
        LinearLayout rosterHdr = new LinearLayout(this);
        rosterHdr.setOrientation(LinearLayout.HORIZONTAL);
        rosterHdr.setGravity(Gravity.CENTER_VERTICAL);
        TextView tvCount = makeText("ATHLETES (" + players.size() + ")", 12.5f, GOLD_BANNER_BG, true);
        ProStudioUi.applyMicroLabel(tvCount);
        rosterHdr.addView(tvCount, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        rosterHdr.addView(makeTopChip(
                rosterAddExpanded ? "Close ▴" : "+ Add Athlete",
                rosterAddExpanded ? theme.glassTileBg : theme.primary,
                rosterAddExpanded ? theme.textSecondary : theme.onPrimary,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        rosterAddExpanded = !rosterAddExpanded;
                        soundEngine.triggerTick();
                        renderCurrentTab();
                    }
                }));
        contentColumn.addView(rosterHdr);
        contentColumn.addView(spaceV(10));

        if (rosterAddExpanded || players.isEmpty()) {
            LinearLayout card = makeGlassCard(theme.glassCardBg);
            card.addView(makeSectionMicroKicker("NEW ATHLETE"));
            card.addView(spaceV(6));

            final EditText etName = makeInput("Athlete name");
            final EditText etJersey = makeInput("Jersey #");
            etJersey.setInputType(InputType.TYPE_CLASS_NUMBER);
            final EditText etPos = makeInput("Position (QB / WR / CB)");

            card.addView(etName);
            card.addView(spaceV(6));
            LinearLayout twoCol = new LinearLayout(this);
            twoCol.setOrientation(LinearLayout.HORIZONTAL);
            twoCol.addView(etJersey, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.8f));
            twoCol.addView(spaceH(8));
            twoCol.addView(etPos, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.4f));
            card.addView(twoCol);
            card.addView(spaceV(8));

            LinearLayout addBtns = new LinearLayout(this);
            addBtns.setOrientation(LinearLayout.HORIZONTAL);
            addBtns.addView(makePillButton("+ Home Roster", theme.primary, theme.onPrimary, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    rosterAddExpanded = false;
                    addFamilyAthleteFromInputs(etName, etJersey, etPos, "home");
                }
            }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            addBtns.addView(spaceH(8));
            addBtns.addView(makePillButton("+ Away Roster", theme.glassTileBg, theme.textPrimary, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    rosterAddExpanded = false;
                    addFamilyAthleteFromInputs(etName, etJersey, etPos, "away");
                }
            }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            card.addView(addBtns);
            contentColumn.addView(card);
            contentColumn.addView(spaceV(10));
        }

        // Photographic Athlete Cards
        for (final GameState.RosterPlayer pl : players) {
            Wave6ProSuite.CombineRecord cr = Wave6ProSuite.loadCombineRecord(this, pl.displayTag());
            int sideAccent = "home".equals(pl.side) ? game.parseHomeColor() : game.parseAwayColor();

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setMinimumHeight(dp(74));
            row.setPadding(dp(14), dp(11), dp(12), dp(11));
            row.setBackground(ProStudioUi.createPhotographicCardDrawable(
                    this,
                    R.drawable.bg_helmet_turf,
                    sideAccent,
                    0xFF071019,
                    20f,
                    142));

            ProStudioUi.HeadshotAvatarView avatar = new ProStudioUi.HeadshotAvatarView(this);
            avatar.bindAvatar(
                    pl.name,
                    pl.jersey,
                    pl.headshotUrl,
                    Wave7LiveHubSuite.loadYouthCustomPortrait(this, pl.displayTag()),
                    sideAccent);
            LinearLayout.LayoutParams avLp = new LinearLayout.LayoutParams(dp(44), dp(44));
            avLp.rightMargin = dp(11);
            row.addView(avatar, avLp);

            LinearLayout info = new LinearLayout(this);
            info.setOrientation(LinearLayout.VERTICAL);
            TextView tvName = makeText(pl.name.toUpperCase(Locale.US), 14.5f, Color.WHITE, true);
            ProStudioUi.applyTabularDisplay(tvName, 0.02f);
            info.addView(tvName);
            String combineBadge = cr.fortyYdSec > 0f
                    ? String.format(Locale.US, " • %.2fs 40 • %d OVR", cr.fortyYdSec, cr.overallRating())
                    : "";
            TextView tvMeta = makeText(
                    pl.position + " • " + pl.side.toUpperCase(Locale.US) + combineBadge,
                    11f, 0xCCFFFFFF, true);
            ProStudioUi.applyTabularSans(tvMeta, 0.02f);
            info.addView(tvMeta);
            row.addView(info, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            row.addView(makeTopChip("40y", 0xCC111B27, Color.WHITE,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            showCombineLabSheet(pl.displayTag());
                        }
                    }));
            row.addView(spaceH(4));
            row.addView(makeTopChip("Scout", 0xCC111B27, GOLD_BANNER_BG,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Wave8ProEcosystemSuite.showRecruitingScoutSheet(
                                    MainActivity.this, theme, pl, game, R.drawable.bg_stadium_hero);
                        }
                    }));
            row.addView(spaceH(4));
            row.addView(makeTopChip("Card", GOLD_BANNER_BG, GOLD_BANNER_FG, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    showHolographicTradingCardSheet(pl);
                }
            }));
            row.addView(spaceH(4));
            row.addView(makeTopChip("Tag", theme.primary, theme.onPrimary, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    selectedPlayerTag = pl.displayTag();
                    scoringTargetSide = pl.side;
                    activeTab = "scoreboard";
                    renderAllChromeAndContent();
                }
            }));
            row.addView(spaceH(4));
            row.addView(makeTopChip("✕", 0x993B1219, 0xFFFFB4AB, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    dbHelper.deleteFamilyPlayer(pl.dbId);
                    renderAllChromeAndContent();
                }
            }));
            contentColumn.addView(row);
            contentColumn.addView(spaceV(8));
        }
    }

    private void addFamilyAthleteFromInputs(EditText etName, EditText etJersey, EditText etPos, String side) {
        String name = etName.getText().toString().trim();
        if (name.isEmpty()) {
            toast("Enter a player name first");
            return;
        }
        String jersey = etJersey.getText().toString().trim();
        String pos = etPos.getText().toString().trim();
        if (pos.isEmpty()) pos = "ATH";
        dbHelper.insertFamilyPlayer(new GameState.RosterPlayer(
                -1, name, jersey, pos, EspnRosterClient.classifyUnit(pos), side, game.levelId));
        soundEngine.triggerTick();
        renderAllChromeAndContent();
    }

    // =========================================================================
    // TAB 3: SEASON HUB, STANDINGS & BACKUP VAULT (PHOTOGRAPHIC SHOWCASE)
    // =========================================================================
    private void buildSavedGamesTab() {
        List<SidelineDatabaseHelper.SavedGameSummary> saved = dbHelper.listSavedGames();
        ProSidelineAnalyticsAndCards.SeasonRollup rollup =
                ProSidelineAnalyticsAndCards.computeSeasonRollup(saved, game);

        HorizontalScrollView heroScroll = new HorizontalScrollView(this);
        heroScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout heroChips = new LinearLayout(this);
        heroChips.setOrientation(LinearLayout.HORIZONTAL);

        heroChips.addView(makeTopChip("Schedule", GOLD_BANNER_BG, GOLD_BANNER_FG,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        showSeasonScheduleAndDutiesSheet();
                    }
                }));
        heroChips.addView(spaceH(6));

        heroChips.addView(makeTopChip("Playoff Bracket", 0xD8111B27, Color.WHITE,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        showPlayoffBracketSheet();
                    }
                }));
        heroChips.addView(spaceH(6));

        heroChips.addView(makeTopChip("Export .CSV", 0xD8111B27, Color.WHITE,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Wave9UtilitySuite.showCsvExporterSheet(
                                MainActivity.this, theme, game, dbHelper.listSavedGames());
                    }
                }));
        heroScroll.addView(heroChips);

        contentColumn.addView(ProStudioUi.buildPhotographicHeroCard(
                this,
                R.drawable.bg_stadium_aerial,
                theme.primary,
                "SAVED GAMES  •  SCHEDULE  •  BRACKETS",
                "SEASON & STANDINGS",
                heroScroll));
        contentColumn.addView(spaceV(10));

        // Progressive Drawer: Season, Media & League Tools
        LinearLayout seasonToolsCard = makeGlassCard(theme.glassCardBg);
        seasonToolsCard.setPadding(dp(14), dp(10), dp(14), dp(10));
        LinearLayout stHdr = new LinearLayout(this);
        stHdr.setOrientation(LinearLayout.HORIZONTAL);
        stHdr.setGravity(Gravity.CENTER_VERTICAL);
        stHdr.addView(makeText("More Season, Media & League Tools", 12.5f, theme.textSecondary, true),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        stHdr.addView(makeText(seasonToolsExpanded ? "▴" : "▾", 14f, theme.textSecondary, true));
        stHdr.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                seasonToolsExpanded = !seasonToolsExpanded;
                soundEngine.triggerTick();
                renderCurrentTab();
            }
        });
        seasonToolsCard.addView(stHdr);

        if (seasonToolsExpanded) {
            seasonToolsCard.addView(spaceV(10));
            HorizontalScrollView sScroll = new HorizontalScrollView(this);
            sScroll.setHorizontalScrollBarEnabled(false);
            LinearLayout sRow = new LinearLayout(this);
            sRow.setOrientation(LinearLayout.HORIZONTAL);

            sRow.addView(makeTopChip("9:16 Game Story", theme.glassTileBg, theme.textPrimary, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    showGameStoryReelGeneratorSheet();
                }
            }));
            sRow.addView(spaceH(6));
            sRow.addView(makeTopChip("Press-Box Stats", theme.glassTileBg, theme.textPrimary, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Wave13V5MajorSuite.showPressBoxStatCrewSheet(
                            MainActivity.this, theme, game, dbHelper.listFamilyPlayers());
                }
            }));
            sRow.addView(spaceH(6));
            sRow.addView(makeTopChip("Tourney Director", theme.glassTileBg, theme.textPrimary, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    openWave12TournamentDirector();
                }
            }));
            sRow.addView(spaceH(6));
            sRow.addView(makeTopChip("Google Dreambeans", theme.glassTileBg, theme.textPrimary, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    openDreambeansBridgeSheet(false);
                }
            }));
            sRow.addView(spaceH(6));
            sRow.addView(makeTopChip("2027 Rollover", theme.glassTileBg, theme.textPrimary, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    openWave10SeasonRolloverWizard();
                }
            }));
            sRow.addView(spaceH(6));
            sRow.addView(makeTopChip("Volunteer Crew", theme.glassTileBg, theme.textPrimary, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Wave10Season2027Suite.showVolunteerDutySheet(MainActivity.this, theme, game);
                }
            }));
            sRow.addView(spaceH(6));
            sRow.addView(makeTopChip("Gazette", theme.glassTileBg, theme.textPrimary, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    showGazetteAndAwardsSheet();
                }
            }));
            sRow.addView(spaceH(6));
            sRow.addView(makeTopChip("Backup Vault", theme.glassTileBg, theme.textPrimary, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    showSeasonBackupVaultSheet();
                }
            }));
            sScroll.addView(sRow);
            seasonToolsCard.addView(sScroll);
        }
        contentColumn.addView(seasonToolsCard);
        contentColumn.addView(spaceV(12));

        if (!rollup.teamStandings.isEmpty() || !rollup.athleteLeaders.isEmpty()) {
            LinearLayout seasonCard = makeGlassCard(theme.glassCardBg);
            if (!rollup.teamStandings.isEmpty()) {
                seasonCard.addView(makeSectionMicroKicker("STANDINGS  •  W-L-T & PTS"));
                seasonCard.addView(spaceV(6));
                int tShown = 0;
                for (ProSidelineAnalyticsAndCards.TeamSeasonRecord rec : rollup.teamStandings) {
                    LinearLayout tr = new LinearLayout(this);
                    tr.setOrientation(LinearLayout.HORIZONTAL);
                    tr.setGravity(Gravity.CENTER_VERTICAL);
                    tr.setPadding(dp(10), dp(7), dp(10), dp(7));
                    tr.setBackground(UiTheme.roundedShape(this, theme.glassTileBg, 14f, theme.glassRimStroke, 1f));
                    tr.addView(makeText(rec.teamName, 13f, theme.textPrimary, true),
                            new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.3f));
                    int diff = rec.pointsFor - rec.pointsAgainst;
                    String diffStr = (diff >= 0 ? "+" : "") + diff;
                    TextView stTv = makeText(
                            rec.wins + "-" + rec.losses + "-" + rec.ties
                                    + "  •  " + rec.bayflStandingsPoints() + " PTS  (" + diffStr + ")",
                            12f, theme.textSecondary, true);
                    ProStudioUi.applyTabularSans(stTv, 0.02f);
                    tr.addView(stTv);
                    seasonCard.addView(tr);
                    seasonCard.addView(spaceV(4));
                    if (++tShown >= 8) break;
                }
            }

            if (!rollup.athleteLeaders.isEmpty()) {
                seasonCard.addView(spaceV(8));
                seasonCard.addView(makeSectionMicroKicker("STAT LEADERS"));
                seasonCard.addView(spaceV(6));
                int aShown = 0;
                for (ProSidelineAnalyticsAndCards.AthleteCareerStats ath : rollup.athleteLeaders) {
                    LinearLayout ar = new LinearLayout(this);
                    ar.setOrientation(LinearLayout.HORIZONTAL);
                    ar.setGravity(Gravity.CENTER_VERTICAL);
                    ar.setPadding(dp(10), dp(7), dp(10), dp(7));
                    ar.setBackground(UiTheme.roundedShape(this, theme.glassTileBg, 14f, theme.glassRimStroke, 1f));
                    ar.addView(makeText(ath.playerTag, 13f, theme.textPrimary, true),
                            new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.2f));
                    TextView ldTv = makeText(
                            ath.touchdowns + " TD  •  " + ath.totalPoints + " PTS  •  " + ath.totalSnaps + " SNAPS",
                            11.5f, theme.textSecondary, true);
                    ProStudioUi.applyTabularSans(ldTv, 0.02f);
                    ar.addView(ldTv);
                    seasonCard.addView(ar);
                    seasonCard.addView(spaceV(4));
                    if (++aShown >= 10) break;
                }
            }
            contentColumn.addView(seasonCard);
            contentColumn.addView(spaceV(10));
        }

        contentColumn.addView(makeSectionMicroKicker("GAME ARCHIVE (" + saved.size() + ")"));
        contentColumn.addView(spaceV(8));

        if (saved.isEmpty()) {
            LinearLayout emptyCard = makeGlassCard(theme.glassCardBg);
            emptyCard.addView(makeText(
                    "Tap Save on the Scoreboard tab to archive completed or live matchups.",
                    12.5f, theme.textSecondary, false));
            contentColumn.addView(emptyCard);
        } else {
            for (final SidelineDatabaseHelper.SavedGameSummary item : saved) {
                LinearLayout box = new LinearLayout(this);
                box.setOrientation(LinearLayout.VERTICAL);
                box.setPadding(dp(16), dp(14), dp(16), dp(14));
                box.setBackground(ProStudioUi.createPhotographicCardDrawable(
                        this,
                        R.drawable.bg_stadium_hero,
                        theme.primary,
                        0xFF060D16,
                        22f,
                        138));

                FootballRulesEngine.LevelSpec spec = FootballRulesEngine.getLevelById(item.levelId);
                TextView metaLine = makeText(
                        (spec.shortName + "  •  " + item.status).toUpperCase(Locale.US),
                        10.5f, GOLD_BANNER_BG, true);
                ProStudioUi.applyMicroLabel(metaLine);
                box.addView(metaLine);
                box.addView(spaceV(3));
                TextView scLine = makeText(
                        item.awayName + " " + item.awayScore + "  —  " + item.homeScore + " " + item.homeName,
                        20f, Color.WHITE, true);
                ProStudioUi.applyTabularDisplay(scLine, 0.02f);
                box.addView(scLine);
                box.addView(spaceV(10));

                HorizontalScrollView actScroll = new HorizontalScrollView(this);
                actScroll.setHorizontalScrollBarEnabled(false);
                LinearLayout acts = new LinearLayout(this);
                acts.setOrientation(LinearLayout.HORIZONTAL);
                acts.addView(makePillButton("Open", GOLD_BANNER_BG, GOLD_BANNER_FG, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        stopClocks();
                        game = GameState.fromJsonString(item.stateJson);
                        game.sqliteId = item.id;
                        lastRenderedAwayScore = game.awayScore;
                        lastRenderedHomeScore = game.homeScore;
                        undoStack.clear();
                        dbHelper.saveActiveDraft(game);
                        activeTab = "scoreboard";
                        renderAllChromeAndContent();
                    }
                }));
                acts.addView(spaceH(6));
                acts.addView(makePillButton("PNG Card", 0xD8111B27, Color.WHITE,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                try {
                                    GameState parsed = GameState.fromJsonString(item.stateJson);
                                    ProSidelineAnalyticsAndCards.renderAndShareScoreCardPng(
                                            MainActivity.this, parsed);
                                } catch (Exception e) {
                                    toast("Unable to render PNG card: " + e.getMessage());
                                }
                            }
                        }));
                acts.addView(spaceH(6));
                acts.addView(makePillButton("Recap", 0xD8111B27, Color.WHITE, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        GameState parsed = GameState.fromJsonString(item.stateJson);
                        shareTextViaAndroidSheet(parsed.buildRecapText());
                    }
                }));
                acts.addView(spaceH(6));
                acts.addView(makePillButton("Delete", 0xB83B1219, 0xFFFFB4AB, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        dbHelper.deleteSavedGame(item.id);
                        if (game.sqliteId == item.id) game.sqliteId = -1;
                        renderAllChromeAndContent();
                    }
                }));
                actScroll.addView(acts);
                box.addView(actScroll);
                contentColumn.addView(box);
                contentColumn.addView(spaceV(10));
            }
        }
    }

    private void openWave10RuleOverrideEditor() {
        Wave10Season2027Suite.showRuleOverrideEditorSheet(
                this,
                theme,
                game.levelId,
                new Wave10Season2027Suite.RuleOverrideListener() {
                    @Override
                    public void onOverrideUpdated(String updatedLevelId) {
                        if (game.levelId.equals(updatedLevelId) && !gameClockRunning && game.plays.isEmpty()) {
                            FootballRulesEngine.LevelSpec lvl = FootballRulesEngine.getLevelById(updatedLevelId);
                            game.periodMinutes = lvl.periodMinutes;
                            game.clockSeconds = lvl.periodMinutes * 60;
                            resetPlayClockToLevelDefault(lvl);
                        }
                        dbHelper.saveActiveDraft(game);
                        renderAllChromeAndContent();
                    }
                });
    }

    private void openWave10SeasonRolloverWizard() {
        Wave10Season2027Suite.showSeasonRolloverWizardSheet(
                this,
                theme,
                dbHelper,
                game.levelId,
                new Wave10Season2027Suite.SeasonRolloverListener() {
                    @Override
                    public void onRolloverApplied(
                            String newYear, String nextLevelId, boolean resetScoreboard) {
                        if (resetScoreboard) {
                            String keepAway = game.awayName;
                            String keepHome = game.homeName;
                            String keepAwayCol = game.awayColorHex;
                            String keepHomeCol = game.homeColorHex;
                            gameClockRunning = false;
                            playClockRunning = false;
                            game = GameState.createFresh(nextLevelId);
                            game.awayName = keepAway;
                            game.homeName = keepHome;
                            game.awayColorHex = keepAwayCol;
                            game.homeColorHex = keepHomeCol;
                            resetPlayClockToLevelDefault(FootballRulesEngine.getLevelById(nextLevelId));
                        } else {
                            game.levelId = nextLevelId;
                        }
                        dbHelper.saveActiveDraft(game);
                        renderAllChromeAndContent();
                    }
                });
    }

    private void openWave12TournamentDirector() {
        Wave12FlagshipSuite.showTournamentDirectorSheet(
                this,
                theme,
                game,
                new Wave12FlagshipSuite.TournamentMatchupCallback() {
                    @Override
                    public void onLoadTournamentMatchup(
                            String title,
                            String awayName,
                            String homeName,
                            int awayScore,
                            int homeScore) {
                        game.title = title;
                        if (awayName != null && !awayName.isEmpty()) game.awayName = awayName;
                        if (homeName != null && !homeName.isEmpty()) game.homeName = homeName;
                        game.awayScore = Math.max(0, awayScore);
                        game.homeScore = Math.max(0, homeScore);
                        activeTab = "scoreboard";
                        dbHelper.saveActiveDraft(game);
                        renderAllChromeAndContent();
                        toast("Loaded tournament matchup: " + game.awayName + " vs " + game.homeName);
                    }
                });
    }

    public void openCarAudioMode() {
        Wave12FlagshipSuite.showCarAudioDriveHomeDialog(
                this, theme, rosterClient, paAnnouncer);
    }

    // =========================================================================
    // TAB 4: 19-DIVISION RULEBOOK ATLAS (PHOTOGRAPHIC BANNER + 4-METRIC SPEC CARDS)
    // =========================================================================
    private void buildRulesGuideTab() {
        HorizontalScrollView rulesHeroScroll = new HorizontalScrollView(this);
        rulesHeroScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout rulesHeroChips = new LinearLayout(this);
        rulesHeroChips.setOrientation(LinearLayout.HORIZONTAL);

        rulesHeroChips.addView(makeTopChip(
                "2-Min & Kneel Math",
                GOLD_BANNER_BG,
                GOLD_BANNER_FG,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Wave13V5MajorSuite.showTwoMinuteAndKneelSheet(
                                MainActivity.this, theme, game);
                    }
                }));
        rulesHeroChips.addView(spaceH(6));

        TextView btnCasebook = makeTopChip(
                "What's the Ruling? Casebook",
                GOLD_BANNER_BG,
                GOLD_BANNER_FG,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Wave12FlagshipSuite.showRefereeCasebookSheet(
                                MainActivity.this, theme, game);
                    }
                });
        ProStudioUi.attachStartIcon(this, btnCasebook, ProStudioUi.ICON_RULES, GOLD_BANNER_FG, 14f, 5f);
        rulesHeroChips.addView(btnCasebook);
        rulesHeroChips.addView(spaceH(6));

        rulesHeroChips.addView(makeTopChip(
                "4th-Down Bot",
                0xD8111B27,
                GOLD_BANNER_BG,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Wave12FlagshipSuite.showDivisionFourthDownBotSheet(
                                MainActivity.this, theme, game);
                    }
                }));
        rulesHeroChips.addView(spaceH(6));

        TextView btnOverride = makeTopChip(
                "2027 Bylaws Override Editor",
                0xD8111B27,
                Color.WHITE,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        openWave10RuleOverrideEditor();
                    }
                });
        ProStudioUi.attachStartIcon(this, btnOverride, ProStudioUi.ICON_RULES, GOLD_BANNER_BG, 14f, 5f);
        rulesHeroChips.addView(btnOverride);
        rulesHeroScroll.addView(rulesHeroChips);

        contentColumn.addView(ProStudioUi.buildPhotographicHeroCard(
                this,
                R.drawable.bg_stadium_hero,
                theme.primary,
                "19 OFFICIAL DIVISIONS  •  SEPARATED BY ORGANIZATION",
                "RULEBOOK ATLAS",
                rulesHeroScroll));
        contentColumn.addView(spaceV(12));

        final List<FootballRulesEngine.OrganizationGroup> orgGroups =
                FootballRulesEngine.getOrganizationGroups();

        HorizontalScrollView orgFilterScroll = new HorizontalScrollView(this);
        orgFilterScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout orgFilterRow = new LinearLayout(this);
        orgFilterRow.setOrientation(LinearLayout.HORIZONTAL);

        boolean allActive = "all".equals(rulesAtlasOrgFilter);
        orgFilterRow.addView(
                makeTopChip(
                        "All Organizations (19)",
                        allActive ? GOLD_BANNER_BG : theme.glassTileBg,
                        allActive ? GOLD_BANNER_FG : theme.textPrimary,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                rulesAtlasOrgFilter = "all";
                                soundEngine.triggerTick();
                                renderCurrentTab();
                            }
                        }));
        orgFilterRow.addView(spaceH(6));

        for (final FootballRulesEngine.OrganizationGroup grp : orgGroups) {
            boolean sel = grp.id.equals(rulesAtlasOrgFilter);
            orgFilterRow.addView(
                    makeTopChip(
                            grp.shortLabel + " (" + grp.levels.size() + ")",
                            sel ? GOLD_BANNER_BG : theme.glassTileBg,
                            sel ? GOLD_BANNER_FG : theme.textPrimary,
                            new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    rulesAtlasOrgFilter = grp.id;
                                    soundEngine.triggerTick();
                                    renderCurrentTab();
                                }
                            }));
            orgFilterRow.addView(spaceH(6));
        }
        orgFilterScroll.addView(orgFilterRow);
        contentColumn.addView(orgFilterScroll);
        contentColumn.addView(spaceV(14));

        for (final FootballRulesEngine.OrganizationGroup grp : orgGroups) {
            if (!"all".equals(rulesAtlasOrgFilter) && !grp.id.equals(rulesAtlasOrgFilter)) {
                continue;
            }

            LinearLayout orgSection = new LinearLayout(this);
            orgSection.setOrientation(LinearLayout.VERTICAL);
            orgSection.setPadding(dp(14), dp(14), dp(14), dp(14));
            orgSection.setBackground(
                    UiTheme.roundedShape(this, 0xCC0C1420, 24f, grp.accentColor, 1.5f));

            LinearLayout orgHead = new LinearLayout(this);
            orgHead.setOrientation(LinearLayout.HORIZONTAL);
            orgHead.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout orgTitles = new LinearLayout(this);
            orgTitles.setOrientation(LinearLayout.VERTICAL);
            orgTitles.addView(makeText(grp.title.toUpperCase(Locale.US), 14f, grp.accentColor, true));
            orgTitles.addView(makeText(grp.subtitle, 11.5f, theme.textSecondary, false));
            orgHead.addView(
                    orgTitles,
                    new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            TextView countPill =
                    makeText(
                            grp.levels.size()
                                    + (grp.levels.size() == 1 ? " RULEBOOK" : " DIVISIONS"),
                            10f,
                            grp.accentColor,
                            true);
            ProStudioUi.applyMicroLabel(countPill);
            countPill.setPadding(dp(9), dp(4), dp(9), dp(4));
            countPill.setBackground(
                    UiTheme.roundedShape(
                            this,
                            UiTheme.withAlpha(grp.accentColor, 26),
                            999f,
                            UiTheme.withAlpha(grp.accentColor, 90),
                            1f));
            orgHead.addView(countPill);
            orgSection.addView(orgHead);
            orgSection.addView(spaceV(12));

            for (int lIdx = 0; lIdx < grp.levels.size(); lIdx++) {
                final FootballRulesEngine.LevelSpec baseSpec = grp.levels.get(lIdx);
                final FootballRulesEngine.LevelSpec spec = FootballRulesEngine.getLevelById(baseSpec.id);
                boolean active = spec.id.equals(game.levelId);
                LinearLayout card = makeGlassCard(active ? theme.primaryContainer : theme.glassCardBg);
                int fg = active ? theme.onPrimaryContainer : theme.textPrimary;
                int subFg = active ? theme.onPrimaryContainer : theme.textSecondary;

                int bannerPhotoRes;
                if (spec.id.contains("flag")) {
                    bannerPhotoRes = R.drawable.bg_td_pylon;
                } else if (BayflLeagueManager.isBayflLevel(spec.id) || spec.id.contains("youth")) {
                    bannerPhotoRes = R.drawable.bg_helmet_turf;
                } else if (spec.id.contains("hs") || spec.id.contains("nfhs") || spec.id.contains("ms")) {
                    bannerPhotoRes = R.drawable.bg_fg_uprights;
                } else {
                    bannerPhotoRes = R.drawable.bg_stadium_hero;
                }

                // 76dp Photographic Division Header Banner
                LinearLayout photoBanner = new LinearLayout(this);
                photoBanner.setOrientation(LinearLayout.HORIZONTAL);
                photoBanner.setGravity(Gravity.BOTTOM);
                photoBanner.setMinimumHeight(dp(76));
                photoBanner.setPadding(dp(14), dp(12), dp(14), dp(12));
                photoBanner.setBackground(ProStudioUi.createPhotographicCardDrawable(
                        this,
                        bannerPhotoRes,
                        theme.primary,
                        0xFF060E18,
                        18f,
                        132));

                TextView tvTitle = makeText(spec.fullName.toUpperCase(Locale.US), 15f, Color.WHITE, true);
                ProStudioUi.applyTabularDisplay(tvTitle, 0.02f);
                photoBanner.addView(tvTitle, new LinearLayout.LayoutParams(
                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                if (active) {
                    TextView badge = makeText("ACTIVE", 10f, GOLD_BANNER_FG, true);
                    ProStudioUi.applyMicroLabel(badge);
                    badge.setPadding(dp(9), dp(3), dp(9), dp(3));
                    badge.setBackground(UiTheme.roundedShape(this, GOLD_BANNER_BG, 999f, 0, 0f));
                    photoBanner.addView(badge);
                }
                card.addView(photoBanner);
                card.addView(spaceV(10));

                // 4-Metric Visual Spec Boxes (PERIODS • TURF • CLOCK • FOULS)
                String clockPresetLbl = spec.clockPresets.isEmpty()
                        ? "40s"
                        : (spec.clockPresets.get(0).seconds + "s");
                LinearLayout metricsRow = new LinearLayout(this);
                metricsRow.setOrientation(LinearLayout.HORIZONTAL);
                metricsRow.addView(makeRuleMetricBox(
                        spec.totalPeriods + "×" + spec.periodMinutes + "m", "PERIODS", fg, subFg),
                        new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                metricsRow.addView(spaceH(6));
                metricsRow.addView(makeRuleMetricBox(
                        spec.fieldLength + " YD", "TURF", fg, subFg),
                        new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                metricsRow.addView(spaceH(6));
                metricsRow.addView(makeRuleMetricBox(
                        clockPresetLbl, "PLAY CLK", fg, subFg),
                        new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                metricsRow.addView(spaceH(6));
                metricsRow.addView(makeRuleMetricBox(
                        String.valueOf(spec.penalties.size()), "FOULS", fg, subFg),
                        new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                card.addView(metricsRow);

                // Max 2 concise highlight pills
                if (!spec.familyNotes.isEmpty()) {
                    card.addView(spaceV(8));
                    HorizontalScrollView tagScroll = new HorizontalScrollView(this);
                    tagScroll.setHorizontalScrollBarEnabled(false);
                    LinearLayout tagRow = new LinearLayout(this);
                    tagRow.setOrientation(LinearLayout.HORIZONTAL);
                    int shownTags = 0;
                    for (String note : spec.familyNotes) {
                        TextView pill = makeText(note, 11f, subFg, false);
                        pill.setPadding(dp(10), dp(5), dp(10), dp(5));
                        pill.setBackground(UiTheme.roundedShape(
                                this, UiTheme.withAlpha(fg, 18), 999f, UiTheme.withAlpha(fg, 35), 1f));
                        tagRow.addView(pill);
                        tagRow.addView(spaceH(6));
                        if (++shownTags >= 2) break;
                    }
                    tagScroll.addView(tagRow);
                    card.addView(tagScroll);
                }

                if (!active) {
                    card.addView(spaceV(10));
                    card.addView(makePillButton(
                            "Activate " + spec.shortName,
                            theme.secondaryContainer,
                            theme.onSecondaryContainer,
                            new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    switchFootballLevel(spec.id);
                                    activeTab = "scoreboard";
                                    renderAllChromeAndContent();
                                }
                            }));
                }
                orgSection.addView(card);
                if (lIdx < grp.levels.size() - 1) orgSection.addView(spaceV(10));
            }

            contentColumn.addView(orgSection);
            contentColumn.addView(spaceV(16));
        }
    }

    private View makeRuleMetricBox(String value, String label, int fg, int subFg) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setPadding(dp(6), dp(8), dp(6), dp(8));
        box.setBackground(UiTheme.roundedShape(
                this, UiTheme.withAlpha(fg, 16), 14f, UiTheme.withAlpha(fg, 34), 1f));
        TextView tvVal = makeText(value, 15.5f, fg, true);
        ProStudioUi.applyTabularDisplay(tvVal, 0.02f);
        TextView tvLbl = makeText(label, 9.2f, subFg, true);
        ProStudioUi.applyMicroLabel(tvLbl);
        box.addView(tvVal);
        box.addView(tvLbl);
        return box;
    }

    // =========================================================================
    // NATIVE ANDROID 18 BOTTOM SHEETS (PENALTY ENFORCER, SETUP, NFL/NCAA ROSTERS)
    // =========================================================================
    private Dialog createAndroid18BottomSheet(LinearLayout sheetBodyOut) {
        final Dialog dlg = new Dialog(this);
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);

        LinearLayout wrapper = new LinearLayout(this);
        wrapper.setOrientation(LinearLayout.VERTICAL);
        wrapper.setPadding(dp(18), dp(10), dp(18), dp(20));
        wrapper.setBackground(UiTheme.roundedShape(
                this, theme.glassSheetBg, 36f, theme.glassRimStroke, 1.25f));
        if (Build.VERSION.SDK_INT >= 21) {
            wrapper.setElevation(dp(18));
        }

        // Android 18 Beta Expressive Drag Handle Pill (46dp x 5dp)
        View handle = new View(this);
        handle.setBackground(UiTheme.roundedShape(this, theme.textSecondary, 999f, 0, 0f));
        handle.setAlpha(0.48f);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(dp(46), dp(5));
        hlp.gravity = Gravity.CENTER_HORIZONTAL;
        hlp.bottomMargin = dp(12);
        wrapper.addView(handle, hlp);

        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.addView(sheetBodyOut, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        wrapper.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        FrameLayout marginHost = new FrameLayout(this);
        marginHost.setPadding(dp(8), dp(28), dp(8), dp(10));
        marginHost.addView(wrapper);

        dlg.setContentView(marginHost);
        Window w = dlg.getWindow();
        if (w != null) {
            ProStudioUi.applyAndroid18WindowBlur(w, theme.isNight);
            w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            w.setGravity(Gravity.BOTTOM);
        }
        return dlg;
    }

    private void showPenaltyEnforcerSheet() {
        FootballRulesEngine.LevelSpec lvl = FootballRulesEngine.getLevelById(game.levelId);
        String offTeam = "away".equals(game.possession) ? game.awayName : game.homeName;
        String defTeam = "away".equals(game.possession) ? game.homeName : game.awayName;

        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.addView(makeText("🚩 Official Penalty Enforcer", 18f, theme.textPrimary, true));
        body.addView(makeText(
                lvl.shortName + " • Offense: " + offTeam + " (Defense: " + defTeam + ")",
                12f, theme.textSecondary, false));
        body.addView(spaceV(8));

        final CheckBox cbDecline = new CheckBox(this);
        cbDecline.setText("Penalty Declined (log foul without moving football)");
        cbDecline.setTextColor(theme.textPrimary);
        body.addView(cbDecline);

        final EditText etSpotYards = makeInput("Spot Foul Yards for NFL DPI (default 18)");
        etSpotYards.setInputType(InputType.TYPE_CLASS_NUMBER);
        etSpotYards.setText("18");
        boolean hasSpot = false;
        for (FootballRulesEngine.PenaltyRule pr : lvl.penalties) {
            if (pr.isSpotFoul) hasSpot = true;
        }
        if (hasSpot) {
            body.addView(spaceV(6));
            body.addView(etSpotYards);
        }
        body.addView(spaceV(10));

        final Dialog dlg = createAndroid18BottomSheet(body);

        for (final FootballRulesEngine.PenaltyRule pen : lvl.penalties) {
            LinearLayout pCard = new LinearLayout(this);
            pCard.setOrientation(LinearLayout.VERTICAL);
            pCard.setPadding(dp(12), dp(10), dp(12), dp(10));
            pCard.setBackground(UiTheme.roundedShape(this, theme.glassTileBg, 18f, theme.glassRimStroke, 1f));

            String againstName = "offense".equals(pen.against) ? offTeam : defTeam;
            String ydTxt = pen.isSpotFoul
                    ? "Spot Foul"
                    : (("offense".equals(pen.against) ? "-" : "+") + pen.yards + " Yds");
            pCard.addView(makeText(pen.name + "  [" + againstName + " • " + ydTxt + "]",
                    13.5f, theme.textPrimary, true));
            pCard.addView(spaceV(2));
            pCard.addView(makeText(pen.ruleNote, 11.5f, theme.textSecondary, false));
            pCard.addView(spaceV(8));

            LinearLayout btns = new LinearLayout(this);
            btns.setOrientation(LinearLayout.HORIZONTAL);
            btns.addView(makePillButton("Enforce", theme.primary, theme.onPrimary, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    int spotYds = parseSafeInt(etSpotYards.getText().toString(), 18, 1, 98);
                    enforceOfficialPenalty(pen, cbDecline.isChecked(), false, spotYds);
                    dlg.dismiss();
                }
            }));
            if (pen.canBeEndzoneSafety) {
                btns.addView(spaceH(6));
                btns.addView(makePillButton("Endzone Safety (+2)", theme.tertiaryContainer, theme.onTertiaryContainer, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        enforceOfficialPenalty(pen, false, true, 10);
                        dlg.dismiss();
                    }
                }));
            }
            pCard.addView(btns);
            body.addView(pCard);
            body.addView(spaceV(7));
        }

        dlg.show();
    }

    private void showSetupSheet() {
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.addView(makeText("Teams, Colors & Game Clock", 18f, theme.textPrimary, true));
        body.addView(spaceV(10));

        body.addView(makeText("Game Title", 12f, theme.textSecondary, true));
        final EditText etTitle = makeInput("Game Title");
        etTitle.setText(game.title);
        body.addView(etTitle);
        body.addView(spaceV(8));

        body.addView(makeText("Away Team Name & Color", 12f, theme.textSecondary, true));
        final EditText etAway = makeInput("Away Team");
        etAway.setText(game.awayName);
        body.addView(etAway);
        body.addView(spaceV(5));
        final String[] pickedAwayHex = {game.awayColorHex};
        body.addView(buildColorSwatchPicker(pickedAwayHex));
        body.addView(spaceV(8));

        body.addView(makeText("Home Team Name & Color", 12f, theme.textSecondary, true));
        final EditText etHome = makeInput("Home Team");
        etHome.setText(game.homeName);
        body.addView(etHome);
        body.addView(spaceV(5));
        final String[] pickedHomeHex = {game.homeColorHex};
        body.addView(buildColorSwatchPicker(pickedHomeHex));
        body.addView(spaceV(8));

        body.addView(makeText("Minutes per Period (1–30)", 12f, theme.textSecondary, true));
        final EditText etMins = makeInput("Minutes");
        etMins.setInputType(InputType.TYPE_CLASS_NUMBER);
        etMins.setText(String.valueOf(game.periodMinutes));
        body.addView(etMins);
        body.addView(spaceV(8));

        final int[] pickedPeriods = {game.totalPeriods};
        final int[] pickedFieldLen = {game.fieldLength};

        LinearLayout fmtRow = new LinearLayout(this);
        fmtRow.setOrientation(LinearLayout.HORIZONTAL);
        final TextView btnHalves = makeTopChip("2 Halves",
                pickedPeriods[0] == 2 ? theme.primary : theme.glassTileBg,
                pickedPeriods[0] == 2 ? theme.onPrimary : theme.textPrimary, null);
        final TextView btnQuarters = makeTopChip("4 Quarters",
                pickedPeriods[0] == 4 ? theme.primary : theme.glassTileBg,
                pickedPeriods[0] == 4 ? theme.onPrimary : theme.textPrimary, null);
        btnHalves.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pickedPeriods[0] = 2;
                btnHalves.setBackground(UiTheme.roundedShape(MainActivity.this, theme.primary, 999f, 0, 0f));
                btnHalves.setTextColor(theme.onPrimary);
                btnQuarters.setBackground(UiTheme.roundedShape(MainActivity.this, theme.glassTileBg, 999f, 0, 0f));
                btnQuarters.setTextColor(theme.textPrimary);
            }
        });
        btnQuarters.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pickedPeriods[0] = 4;
                btnQuarters.setBackground(UiTheme.roundedShape(MainActivity.this, theme.primary, 999f, 0, 0f));
                btnQuarters.setTextColor(theme.onPrimary);
                btnHalves.setBackground(UiTheme.roundedShape(MainActivity.this, theme.glassTileBg, 999f, 0, 0f));
                btnHalves.setTextColor(theme.textPrimary);
            }
        });
        fmtRow.addView(btnHalves);
        fmtRow.addView(spaceH(6));
        fmtRow.addView(btnQuarters);
        body.addView(fmtRow);
        body.addView(spaceV(8));

        HorizontalScrollView flScroll = new HorizontalScrollView(this);
        final LinearLayout flRow = new LinearLayout(this);
        flRow.setOrientation(LinearLayout.HORIZONTAL);
        final int[] lengths = {40, 50, 80, 100};
        final List<TextView> lenViews = new ArrayList<>();
        for (final int len : lengths) {
            final TextView chip = makeTopChip(len + "-Yd Field",
                    pickedFieldLen[0] == len ? theme.secondaryContainer : theme.glassTileBg,
                    pickedFieldLen[0] == len ? theme.onSecondaryContainer : theme.textPrimary, null);
            lenViews.add(chip);
            chip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    pickedFieldLen[0] = len;
                    for (int idx = 0; idx < lengths.length; idx++) {
                        boolean sel = lengths[idx] == len;
                        lenViews.get(idx).setBackground(UiTheme.roundedShape(
                                MainActivity.this, sel ? theme.secondaryContainer : theme.glassTileBg, 999f, 0, 0f));
                        lenViews.get(idx).setTextColor(sel ? theme.onSecondaryContainer : theme.textPrimary);
                    }
                }
            });
            flRow.addView(chip);
            flRow.addView(spaceH(6));
        }
        flScroll.addView(flRow);
        body.addView(flScroll);
        body.addView(spaceV(14));

        final Dialog dlg = createAndroid18BottomSheet(body);

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setGravity(Gravity.END);
        actions.addView(makePillButton("Cancel", theme.glassTileBg, theme.textPrimary, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dlg.dismiss();
            }
        }));
        actions.addView(spaceH(8));
        actions.addView(makePillButton("Save Changes", theme.primary, theme.onPrimary, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pushUndo();
                stopClocks();
                String t = etTitle.getText().toString().trim();
                if (!t.isEmpty()) game.title = t;
                String an = etAway.getText().toString().trim();
                if (!an.isEmpty()) {
                    if (!an.equalsIgnoreCase(game.awayName)) game.awayLogoUrl = "";
                    game.awayName = an;
                }
                String hn = etHome.getText().toString().trim();
                if (!hn.isEmpty()) {
                    if (!hn.equalsIgnoreCase(game.homeName)) game.homeLogoUrl = "";
                    game.homeName = hn;
                }
                game.awayColorHex = pickedAwayHex[0];
                game.homeColorHex = pickedHomeHex[0];

                int mins = parseSafeInt(etMins.getText().toString(), game.periodMinutes, 1, 30);
                if (mins != game.periodMinutes && game.plays.isEmpty()) {
                    game.clockSeconds = mins * 60;
                }
                game.periodMinutes = mins;
                game.totalPeriods = pickedPeriods[0];
                game.fieldLength = pickedFieldLen[0];
                game.ballOn = Math.min(game.fieldLength - 1, Math.max(1, game.ballOn));
                game.ensurePeriodIndex(game.totalPeriods - 1);

                dbHelper.saveActiveDraft(game);
                dlg.dismiss();
                renderAllChromeAndContent();
            }
        }));
        body.addView(actions);
        dlg.show();
    }

    private View buildColorSwatchPicker(final String[] selectedHexHolder) {
        HorizontalScrollView scroll = new HorizontalScrollView(this);
        scroll.setHorizontalScrollBarEnabled(false);
        final LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        final List<View> swatches = new ArrayList<>();

        for (final String hex : TEAM_COLOR_PALETTE) {
            final View sw = new View(this);
            boolean sel = hex.equalsIgnoreCase(selectedHexHolder[0]);
            sw.setBackground(UiTheme.roundedShape(
                    this, Color.parseColor(hex), 999f,
                    sel ? theme.textPrimary : 0x33FFFFFF, sel ? 3f : 1f));
            swatches.add(sw);
            sw.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    selectedHexHolder[0] = hex;
                    for (int i = 0; i < TEAM_COLOR_PALETTE.length; i++) {
                        boolean match = TEAM_COLOR_PALETTE[i].equalsIgnoreCase(hex);
                        swatches.get(i).setBackground(UiTheme.roundedShape(
                                MainActivity.this,
                                Color.parseColor(TEAM_COLOR_PALETTE[i]),
                                999f,
                                match ? theme.textPrimary : 0x33FFFFFF,
                                match ? 3f : 1f));
                    }
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(34), dp(34));
            lp.rightMargin = dp(8);
            row.addView(sw, lp);
        }
        scroll.addView(row);
        return scroll;
    }

    private void showRosterDirectorySheet() {
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.addView(makeText("Pro (NFL) & College (D1–D3) Rosters", 18f, theme.textPrimary, true));
        body.addView(makeText(
                "Browse 32 NFL franchises & 750+ NCAA D1 (FBS/FCS), D2, and D3 programs — or paste any school roster table.",
                11.5f, theme.textSecondary, false));
        body.addView(spaceV(8));

        final String[] divFilter = {"pro_nfl".equals(game.levelId) ? "nfl"
                : ("college".equals(game.levelId) ? "d1_fbs" : "nfl")};
        final List<EspnRosterClient.DirectoryTeam> allTeams = new ArrayList<>();
        final EspnRosterClient.DirectoryTeam[] selectedTeam = {null};
        final List<GameState.RosterPlayer> pulledPlayers = new ArrayList<>();

        // Division filter strip
        HorizontalScrollView divScroll = new HorizontalScrollView(this);
        divScroll.setHorizontalScrollBarEnabled(false);
        final LinearLayout divRow = new LinearLayout(this);
        divRow.setOrientation(LinearLayout.HORIZONTAL);
        divScroll.addView(divRow);
        body.addView(divScroll);
        body.addView(spaceV(8));

        final EditText etSearch = makeInput("Search team (Chiefs, Eagles, Ohio State, Ferris State, Mount Union...)");
        body.addView(etSearch);
        body.addView(spaceV(6));

        final TextView tvStatus = makeText("Loading live NFL & NCAA D1–D3 directory...", 11.5f, theme.textSecondary, true);
        body.addView(tvStatus);
        body.addView(spaceV(6));

        final LinearLayout teamsListCol = new LinearLayout(this);
        teamsListCol.setOrientation(LinearLayout.VERTICAL);
        body.addView(teamsListCol);

        final LinearLayout selectedBox = new LinearLayout(this);
        selectedBox.setOrientation(LinearLayout.VERTICAL);
        selectedBox.setVisibility(View.GONE);
        body.addView(spaceV(8));
        body.addView(selectedBox);

        body.addView(spaceV(8));
        body.addView(makePillButton(
                "📋 Paste College Athletics Roster Table",
                theme.glassTileBg,
                theme.textPrimary,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        showPasteCollegeRosterSheet();
                    }
                }));

        final Dialog dlg = createAndroid18BottomSheet(body);

        final Runnable[] renderTeamsRunnable = new Runnable[1];

        final Runnable renderDivPills = new Runnable() {
            @Override
            public void run() {
                divRow.removeAllViews();
                String[][] divs = {
                    {"nfl", "Pro (NFL)"}, {"d1_fbs", "D1 FBS"}, {"d1_fcs", "D1 FCS"},
                    {"d2", "College D2"}, {"d3", "College D3"}, {"all", "All (800+)"}
                };
                for (final String[] d : divs) {
                    boolean sel = d[0].equals(divFilter[0]);
                    divRow.addView(makeTopChip(
                            d[1],
                            sel ? theme.primary : theme.glassTileBg,
                            sel ? theme.onPrimary : theme.textPrimary,
                            new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    divFilter[0] = d[0];
                                    run();
                                    if (renderTeamsRunnable[0] != null) renderTeamsRunnable[0].run();
                                }
                            }));
                    divRow.addView(spaceH(5));
                }
            }
        };

        final Runnable renderSelectedRoster = new Runnable() {
            @Override
            public void run() {
                selectedBox.removeAllViews();
                final EspnRosterClient.DirectoryTeam t = selectedTeam[0];
                if (t == null) {
                    selectedBox.setVisibility(View.GONE);
                    return;
                }
                selectedBox.setVisibility(View.VISIBLE);
                selectedBox.setPadding(dp(12), dp(11), dp(12), dp(11));
                selectedBox.setBackground(UiTheme.roundedShape(
                        MainActivity.this, theme.glassTileBg, 20f, theme.glassRimStroke, 1f));

                selectedBox.addView(makeText(
                        t.displayName + " (" + t.divisionLabel + " • " + pulledPlayers.size() + " players)",
                        14.5f, theme.textPrimary, true));
                selectedBox.addView(spaceV(8));

                HorizontalScrollView actScroll = new HorizontalScrollView(MainActivity.this);
                LinearLayout acts = new LinearLayout(MainActivity.this);
                acts.setOrientation(LinearLayout.HORIZONTAL);
                acts.addView(makePillButton("Schedule & TV", GOLD_BANNER_BG, GOLD_BANNER_FG, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Wave9UtilitySuite.showTeamSeasonScheduleSheet(
                                MainActivity.this,
                                theme,
                                t.league,
                                t.id,
                                t.abbreviation,
                                t.displayName);
                    }
                }));
                acts.addView(spaceH(6));
                acts.addView(makePillButton("Load as Away", theme.primary, theme.onPrimary, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        applyImportedTeamToMatchup("away", t, pulledPlayers);
                        dlg.dismiss();
                    }
                }));
                acts.addView(spaceH(6));
                acts.addView(makePillButton("Load as Home", theme.secondary, theme.onSecondary, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        applyImportedTeamToMatchup("home", t, pulledPlayers);
                        dlg.dismiss();
                    }
                }));
                acts.addView(spaceH(6));
                acts.addView(makePillButton("Save Skill to DB", theme.glassCardBg, theme.textPrimary, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        int savedCount = 0;
                        for (GameState.RosterPlayer pl : pulledPlayers) {
                            if (EspnRosterClient.SKILL_POSITIONS.contains(pl.position) && savedCount < 16) {
                                dbHelper.insertFamilyPlayer(new GameState.RosterPlayer(
                                        -1, pl.name, pl.jersey, pl.position + " • " + t.abbreviation,
                                        pl.unit, scoringTargetSide, t.ruleLevelId));
                                savedCount++;
                            }
                        }
                        toast("Saved " + savedCount + " " + t.shortName + " skill players to your Pixel DB!");
                        renderFloatingBottomDock();
                    }
                }));
                actScroll.addView(acts);
                selectedBox.addView(actScroll);

                if (!pulledPlayers.isEmpty()) {
                    selectedBox.addView(spaceV(8));
                    selectedBox.addView(makeText(
                            "Tap any player below for live ESPN season stats & game log:",
                            10.5f,
                            GOLD_BANNER_BG,
                            true));
                    selectedBox.addView(spaceV(5));
                    HorizontalScrollView pScroll = new HorizontalScrollView(MainActivity.this);
                    pScroll.setHorizontalScrollBarEnabled(false);
                    LinearLayout pRow = new LinearLayout(MainActivity.this);
                    pRow.setOrientation(LinearLayout.HORIZONTAL);
                    int limit = Math.min(pulledPlayers.size(), 24);
                    for (int i = 0; i < limit; i++) {
                        final GameState.RosterPlayer pl = pulledPlayers.get(i);
                        pRow.addView(makeTopChip(
                                pl.chipLabel(),
                                theme.glassCardBg,
                                theme.textPrimary,
                                new View.OnClickListener() {
                                    @Override
                                    public void onClick(View v) {
                                        Wave9UtilitySuite.showLiveAthleteDossierSheet(
                                                MainActivity.this,
                                                theme,
                                                t.league,
                                                pl.espnAthleteId,
                                                pl.name,
                                                t.abbreviation);
                                    }
                                }));
                        pRow.addView(spaceH(5));
                    }
                    pScroll.addView(pRow);
                    selectedBox.addView(pScroll);
                }
            }
        };

        renderTeamsRunnable[0] = new Runnable() {
            @Override
            public void run() {
                teamsListCol.removeAllViews();
                String q = etSearch.getText().toString().trim().toLowerCase(Locale.US);
                List<EspnRosterClient.DirectoryTeam> matches = new ArrayList<>();
                for (EspnRosterClient.DirectoryTeam t : allTeams) {
                    if (!"all".equals(divFilter[0]) && !t.division.equals(divFilter[0])) {
                        // When searching by name, search across all divisions automatically!
                        if (q.isEmpty()) continue;
                    }
                    if (!q.isEmpty()) {
                        boolean hit = t.displayName.toLowerCase(Locale.US).contains(q)
                                || t.shortName.toLowerCase(Locale.US).contains(q)
                                || t.abbreviation.toLowerCase(Locale.US).contains(q);
                        if (!hit) continue;
                    }
                    matches.add(t);
                }

                tvStatus.setText(matches.size() + " programs • Separated by organization:");
                int cap = Math.min(matches.size(), 45);
                String lastOrgDiv = "";
                for (int i = 0; i < cap; i++) {
                    final EspnRosterClient.DirectoryTeam team = matches.get(i);
                    if (!team.division.equals(lastOrgDiv)) {
                        lastOrgDiv = team.division;
                        String orgBanner =
                                "nfl".equals(lastOrgDiv)
                                        ? "PRO — NATIONAL FOOTBALL LEAGUE (NFL)"
                                        : "d1_fbs".equals(lastOrgDiv)
                                                ? "COLLEGE — NCAA DIVISION I FBS"
                                                : "d1_fcs".equals(lastOrgDiv)
                                                        ? "COLLEGE — NCAA DIVISION I FCS"
                                                        : "d2".equals(lastOrgDiv)
                                                                ? "COLLEGE — NCAA DIVISION II"
                                                                : "COLLEGE — NCAA DIVISION III";
                        if (i > 0) teamsListCol.addView(spaceV(8));
                        TextView hdr = makeText(orgBanner, 11f, GOLD_BANNER_BG, true);
                        ProStudioUi.applyMicroLabel(hdr);
                        hdr.setPadding(dp(10), dp(6), dp(10), dp(6));
                        hdr.setBackground(
                                UiTheme.roundedShape(
                                        MainActivity.this,
                                        0x26FCC934,
                                        10f,
                                        0x55FCC934,
                                        1f));
                        teamsListCol.addView(hdr);
                        teamsListCol.addView(spaceV(6));
                    }
                    boolean isSel = selectedTeam[0] != null && selectedTeam[0].id.equals(team.id)
                            && selectedTeam[0].league.equals(team.league);

                    LinearLayout row = new LinearLayout(MainActivity.this);
                    row.setOrientation(LinearLayout.HORIZONTAL);
                    row.setGravity(Gravity.CENTER_VERTICAL);
                    row.setPadding(dp(11), dp(8), dp(11), dp(8));
                    row.setBackground(UiTheme.roundedShape(
                            MainActivity.this,
                            isSel ? theme.primaryContainer : theme.glassCardBg,
                            999f, theme.glassRimStroke, 1f));

                    View dot = new View(MainActivity.this);
                    dot.setBackground(UiTheme.roundedShape(
                            MainActivity.this, GameState.safeParseColor(team.colorHex, 0xFF1E3A5F), 999f, 0, 0f));
                    LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(dp(12), dp(12));
                    dlp.rightMargin = dp(8);
                    row.addView(dot, dlp);

                    TextView nm = makeText(team.displayName, 13f,
                            isSel ? theme.onPrimaryContainer : theme.textPrimary, true);
                    row.addView(nm, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                    row.addView(makeText(team.divisionLabel, 10.5f,
                            isSel ? theme.onPrimaryContainer : theme.textSecondary, false));

                    row.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            selectedTeam[0] = team;
                            pulledPlayers.clear();
                            tvStatus.setText("Pulling live " + team.displayName + " roster...");
                            renderSelectedRoster.run();
                            rosterClient.fetchTeamRoster(team, scoringTargetSide, new EspnRosterClient.RosterCallback() {
                                @Override
                                public void onSuccess(List<GameState.RosterPlayer> players, String sourceNote) {
                                    pulledPlayers.clear();
                                    pulledPlayers.addAll(players);
                                    tvStatus.setText("Loaded " + players.size() + " players for " + team.displayName);
                                    renderSelectedRoster.run();
                                }

                                @Override
                                public void onError(String message) {
                                    tvStatus.setText(message);
                                    renderSelectedRoster.run();
                                }
                            });
                        }
                    });
                    teamsListCol.addView(row);
                    teamsListCol.addView(spaceV(5));
                }
            }
        };

        renderDivPills.run();
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                renderTeamsRunnable[0].run();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        rosterClient.fetchDirectory(new EspnRosterClient.DirectoryCallback() {
            @Override
            public void onSuccess(List<EspnRosterClient.DirectoryTeam> teams) {
                allTeams.clear();
                allTeams.addAll(teams);
                renderTeamsRunnable[0].run();
            }

            @Override
            public void onError(String message) {
                tvStatus.setText(message);
            }
        });

        dlg.show();
    }

    private void showPasteCollegeRosterSheet() {
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.addView(makeText("Paste School Athletics Roster", 17f, theme.textPrimary, true));
        body.addView(makeText(
                "Paste lines from any D1/D2/D3 college roster table (e.g. '12 Noah Garrett QB Jr.').",
                11.5f, theme.textSecondary, false));
        body.addView(spaceV(8));

        final EditText etTeam = makeInput("Team Name (e.g. Mount Union Raiders)");
        body.addView(etTeam);
        body.addView(spaceV(6));

        final EditText etRaw = makeInput("12  Noah Garrett  QB\n7   Ethan Cole    WR\n...");
        etRaw.setSingleLine(false);
        etRaw.setMinLines(5);
        etRaw.setGravity(Gravity.TOP | Gravity.START);
        body.addView(etRaw);
        body.addView(spaceV(10));

        final Dialog dlg = createAndroid18BottomSheet(body);

        LinearLayout btns = new LinearLayout(this);
        btns.setOrientation(LinearLayout.HORIZONTAL);
        btns.addView(makePillButton("Load as Away", theme.primary, theme.onPrimary, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                importPastedRosterSide("away", etTeam.getText().toString(), etRaw.getText().toString(), dlg);
            }
        }));
        btns.addView(spaceH(8));
        btns.addView(makePillButton("Load as Home", theme.secondary, theme.onSecondary, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                importPastedRosterSide("home", etTeam.getText().toString(), etRaw.getText().toString(), dlg);
            }
        }));
        body.addView(btns);
        dlg.show();
    }

    private void importPastedRosterSide(String side, String rawTeam, String rawLines, Dialog dlg) {
        List<GameState.RosterPlayer> parsed = EspnRosterClient.parsePastedRoster(rawLines, side, game.levelId);
        if (parsed.isEmpty()) {
            toast("Could not detect player lines — paste lines like '12 Leo Martinez QB'");
            return;
        }
        String cleanTeam = rawTeam == null || rawTeam.trim().isEmpty()
                ? ("away".equals(side) ? game.awayName : game.homeName)
                : rawTeam.trim();
        if ("away".equals(side)) game.awayName = cleanTeam;
        else game.homeName = cleanTeam;
        loadedMatchupRosters.put(side, parsed);
        loadedMatchupLabels.put(side, cleanTeam + " (" + parsed.size() + " players)");
        scoringTargetSide = side;
        activeRosterUnitFilter = "all";
        dbHelper.saveActiveDraft(game);
        dlg.dismiss();
        activeTab = "scoreboard";
        renderAllChromeAndContent();
        toast("Loaded " + parsed.size() + " players onto " + cleanTeam + "!");
    }

    private void applyImportedTeamToMatchup(
            String side,
            EspnRosterClient.DirectoryTeam t,
            List<GameState.RosterPlayer> players) {
        pushUndo();
        if ("away".equals(side)) {
            game.awayName = t.shortName;
            game.awayColorHex = t.colorHex;
            game.awayLogoUrl = t.logoUrl;
        } else {
            game.homeName = t.shortName;
            game.homeColorHex = t.colorHex;
            game.homeLogoUrl = t.logoUrl;
        }
        if (game.awayScore == 0 && game.homeScore == 0 && game.plays.isEmpty()) {
            if (!game.levelId.equals(t.ruleLevelId)) {
                switchFootballLevel(t.ruleLevelId);
            }
        }
        game.title = game.awayName + " vs " + game.homeName;
        loadedMatchupRosters.put(side, new ArrayList<>(players));
        loadedMatchupLabels.put(side, t.displayName + " (" + players.size() + ")");
        scoringTargetSide = side;
        activeRosterUnitFilter = "skill";
        dbHelper.saveActiveDraft(game);
        activeTab = "scoreboard";
        renderAllChromeAndContent();
        toast("Loaded " + t.displayName + " onto " + side.toUpperCase(Locale.US) + "!");
    }

    // =========================================================================
    // GAMEPLAY, CLOCK, OVERTIME & OFFICIAL PENALTY ENFORCEMENT LOGIC
    // =========================================================================
    private void pushUndo() {
        undoStack.add(0, game.toJsonString());
        if (undoStack.size() > 35) {
            undoStack.remove(undoStack.size() - 1);
        }
        Wave31V10MultiDeviceMeshSuite.recordTimelineCheckpoint(this, game, null);
        Wave31V10MultiDeviceMeshSuite.pushPrimaryStateAsyncIfActive(
                this, game, gameClockRunning, null);
    }

    private void undoLastPlay() {
        if (undoStack.isEmpty()) return;
        stopClocks();
        String prev = undoStack.remove(0);
        long keepId = game.sqliteId;
        game = GameState.fromJsonString(prev);
        game.sqliteId = keepId;
        lastRenderedAwayScore = game.awayScore;
        lastRenderedHomeScore = game.homeScore;
        soundEngine.triggerTick();
        dbHelper.saveActiveDraft(game);
        renderAllChromeAndContent();
    }

    private void startFreshGame() {
        stopClocks();
        game = GameState.createFresh(game.levelId);
        lastRenderedAwayScore = 0;
        lastRenderedHomeScore = 0;
        undoStack.clear();
        loadedMatchupRosters.clear();
        loadedMatchupLabels.clear();
        selectedPlayerTag = "";
        resetPlayClockToLevelDefault(FootballRulesEngine.getLevelById(game.levelId));
        dbHelper.saveActiveDraft(game);
        soundEngine.playEvent("whistle");
        renderAllChromeAndContent();
    }

    private void switchFootballLevel(String newLevelId) {
        pushUndo();
        stopClocks();
        FootballRulesEngine.LevelSpec lvl = FootballRulesEngine.getLevelById(newLevelId);
        resetPlayClockToLevelDefault(lvl);
        game.levelId = lvl.id;
        game.totalPeriods = lvl.totalPeriods;
        game.periodMinutes = lvl.periodMinutes;
        game.fieldLength = lvl.fieldLength;
        if (game.awayScore == 0 && game.homeScore == 0 && game.plays.isEmpty()) {
            game.period = 1;
            game.clockSeconds = lvl.periodMinutes * 60;
            game.awayTimeouts = lvl.timeoutsPerHalf;
            game.homeTimeouts = lvl.timeoutsPerHalf;
            game.awayPeriodScores.clear();
            game.homePeriodScores.clear();
            for (int i = 0; i < lvl.totalPeriods; i++) {
                game.awayPeriodScores.add(0);
                game.homePeriodScores.add(0);
            }
            game.spotNewDrive(game.possession);
        } else {
            game.ballOn = Math.min(lvl.fieldLength - 1, Math.max(1, game.ballOn));
            game.yardsToGo = GameState.computeDefaultYardsToGo(lvl, game.ballOn, game.possession);
            game.ensurePeriodIndex(lvl.totalPeriods - 1);
        }
        soundEngine.triggerTick();
        dbHelper.saveActiveDraft(game);
        renderAllChromeAndContent();
    }

    private void resetPlayClockToLevelDefault(FootballRulesEngine.LevelSpec lvl) {
        playClockRunning = false;
        FootballRulesEngine.ClockPreset p = lvl.clockPresets.isEmpty()
                ? new FootballRulesEngine.ClockPreset("40s Play", 40, false)
                : lvl.clockPresets.get(0);
        playClockTenths = p.seconds * 10;
        playClockShowTenths = p.tenths;
        playClockLabel = p.label.split(" ")[0].toUpperCase(Locale.US);
    }

    private String formatPlayClock() {
        if (playClockShowTenths) {
            return String.format(Locale.US, "%.1fs", Math.max(0, playClockTenths) / 10.0);
        }
        return ((Math.max(0, playClockTenths) + 9) / 10) + "s";
    }

    private void stopClocks() {
        gameClockRunning = false;
        playClockRunning = false;
        clockHandler.removeCallbacks(gameClockTick);
        clockHandler.removeCallbacks(playClockTick);
    }

    private void toggleMainClock() {
        if ("final".equals(game.status)) return;
        FootballRulesEngine.LevelSpec lvl = FootballRulesEngine.getLevelById(game.levelId);
        if (gameClockRunning) {
            gameClockRunning = false;
            clockHandler.removeCallbacks(gameClockTick);
            if (sidelineAutopilotEnabled && playClockRunning) {
                playClockRunning = false;
                clockHandler.removeCallbacks(playClockTick);
            }
            dbHelper.saveActiveDraft(game);
        } else {
            if (game.clockSeconds <= 0) {
                game.clockSeconds = game.periodMinutes * 60;
            }
            game.status = "live";
            gameClockRunning = true;
            soundEngine.playEvent("whistle");
            clockHandler.removeCallbacks(gameClockTick);
            clockHandler.postDelayed(gameClockTick, 1000L);

            // Autopilot: auto-link secondary Play / Pass / 5-Mississippi timer
            if (sidelineAutopilotEnabled && game.pendingPatSide == null && !playClockRunning) {
                if (playClockTenths <= 0) {
                    resetPlayClockToLevelDefault(lvl);
                }
                playClockRunning = true;
                clockHandler.removeCallbacks(playClockTick);
                clockHandler.postDelayed(playClockTick, 100L);
            }
        }
        updateLiveClockViewsOnly();
    }

    private void toggleSecondaryPlayClock() {
        if (playClockRunning) {
            playClockRunning = false;
            clockHandler.removeCallbacks(playClockTick);
        } else {
            if (playClockTenths <= 0) {
                resetPlayClockToLevelDefault(FootballRulesEngine.getLevelById(game.levelId));
            }
            playClockRunning = true;
            soundEngine.triggerTick();
            clockHandler.removeCallbacks(playClockTick);
            clockHandler.postDelayed(playClockTick, 100L);
        }
        updateLiveClockViewsOnly();
    }

    private void updateLiveClockViewsOnly() {
        if (tvClockReadout != null) {
            tvClockReadout.setText(GameState.formatClock(game.clockSeconds));
            tvClockReadout.setTextColor(gameClockRunning ? theme.bugRunningGreen : Color.WHITE);
        }
        if (btnClockToggle != null) {
            btnClockToggle.setText(gameClockRunning ? "Pause Clock" : "Start Clock");
        }
        if (tvPlayClockCaption != null) {
            tvPlayClockCaption.setText(playClockLabel);
        }
        if (tvPlayClockReadout != null) {
            tvPlayClockReadout.setText(formatPlayClock());
            tvPlayClockReadout.setTextColor(playClockTenths == 0
                    ? 0xFFFF5C6C
                    : (playClockRunning ? theme.bugRunningGreen : 0xFFFF945C));
        }
        if (btnPlayClockToggle != null) {
            btnPlayClockToggle.setText(playClockRunning ? "Stop Timer" : ("▶ " + playClockLabel));
        }
        refreshLiveUpdatesPill();
        if (activeJumbotronSyncRunnable != null) {
            activeJumbotronSyncRunnable.run();
        }
    }

    private boolean isMercyRunningClockActive(FootballRulesEngine.LevelSpec lvl) {
        if (Wave18V8MajorSuite.isEffectiveRunningClockActive(this, game)) return true;
        if (lvl.mercyDiff <= 0) return false;
        int diff = Math.abs(game.awayScore - game.homeScore);
        if (BayflLeagueManager.isBayflLevel(lvl.id)) {
            return game.period >= 3 && diff >= lvl.mercyDiff;
        }
        return diff >= lvl.mercyDiff;
    }

    private void pauseClockOnDeadBall(FootballRulesEngine.LevelSpec lvl) {
        playClockRunning = false;
        clockHandler.removeCallbacks(playClockTick);
        if ("bayfl_flag".equals(lvl.id)) {
            return; // BAYFL Flag Rule T: running clock on incompletions & out-of-bounds
        }
        if (sidelineAutopilotEnabled && !isMercyRunningClockActive(lvl)) {
            gameClockRunning = false;
            clockHandler.removeCallbacks(gameClockTick);
        }
    }

    private void resetAndAutoRestartPlayClock(FootballRulesEngine.LevelSpec lvl) {
        resetPlayClockToLevelDefault(lvl);
        if (sidelineAutopilotEnabled && gameClockRunning && game.pendingPatSide == null) {
            playClockRunning = true;
            clockHandler.removeCallbacks(playClockTick);
            clockHandler.postDelayed(playClockTick, 100L);
        }
    }

    private boolean shouldTriggerTwoMinuteWarning() {
        if (!("pro_nfl".equals(game.levelId) || "college".equals(game.levelId))) return false;
        if (game.clockSeconds != 120) return false;
        boolean isHalfEndPeriod = (game.totalPeriods == 4 && (game.period == 2 || game.period == 4))
                || (game.totalPeriods == 2 && (game.period == 1 || game.period == 2));
        if (!isHalfEndPeriod) return false;
        String key = game.period + ":" + game.title;
        return !key.equals(twoMinWarningFiredKey);
    }

    private void appendSystemLogEntry(String note) {
        String side = game.possession;
        String teamName = "away".equals(side) ? game.awayName : game.homeName;
        game.plays.add(0, new GameState.PlayEntry(
                game.getPeriodShortLabel(game.period),
                GameState.formatClock(game.clockSeconds),
                side,
                teamName,
                0,
                note,
                "",
                game.awayScore,
                game.homeScore));
    }

    private void handleAutopilotPeriodExpired() {
        FootballRulesEngine.LevelSpec lvl = FootballRulesEngine.getLevelById(game.levelId);
        boolean isHalftimeBoundary = (game.totalPeriods == 4 && game.period == 2)
                || (game.totalPeriods == 2 && game.period == 1);

        if (isHalftimeBoundary) {
            game.period++;
            game.ensurePeriodIndex(game.period - 1);
            game.status = "halftime";
            game.clockSeconds = game.periodMinutes * 60;
            game.awayTimeouts = lvl.timeoutsPerHalf;
            game.homeTimeouts = lvl.timeoutsPerHalf;
            String h2Side = game.getSecondHalfReceiver();
            String h2Team = "away".equals(h2Side) ? game.awayName : game.homeName;
            game.spotNewDrive(h2Side);
            scoringTargetSide = h2Side;
            resetPlayClockToLevelDefault(lvl);
            appendSystemLogEntry("⏱ Halftime — Timeouts Reset & 2nd Half Spotted for " + h2Team);
            dbHelper.saveActiveDraft(game);
            toast("⏱ Halftime! 2nd Half ball spotted for " + h2Team + ".");
            renderAllChromeAndContent();
            return;
        }

        if (game.period < game.totalPeriods) {
            String prevLabel = game.getPeriodShortLabel(game.period);
            game.period++;
            game.ensurePeriodIndex(game.period - 1);
            game.status = "live";
            game.clockSeconds = game.periodMinutes * 60;
            resetPlayClockToLevelDefault(lvl);
            String nextLabel = game.getPeriodShortLabel(game.period);
            appendSystemLogEntry("⏱ End of " + prevLabel + " → Auto-advanced to " + nextLabel);

            if ("Q4".equals(nextLabel)
                    && (BayflLeagueManager.isBayflLevel(game.levelId)
                            || "youth_tackle".equals(game.levelId)
                            || "youth_flag".equals(game.levelId))) {
                List<String> below6 = ProSidelineAnalyticsAndCards.findPlayersBelowMinimumPlays(
                        game, dbHelper.listFamilyPlayers(), 6);
                if (!below6.isEmpty()) {
                    String mprMsg = "⚠ 4th Quarter MPR Check (<6 plays): "
                            + TextUtils.join(", ", below6);
                    appendSystemLogEntry(mprMsg);
                    toast(mprMsg);
                } else {
                    toast("End of " + prevLabel + " — " + nextLabel + " ready!");
                }
            } else {
                toast("End of " + prevLabel + " — " + nextLabel + " ready!");
            }
            dbHelper.saveActiveDraft(game);
            renderAllChromeAndContent();
            return;
        }

        // End of regulation (or timed NFL OT period)
        if (game.awayScore == game.homeScore && game.period < 8) {
            if (BayflLeagueManager.isBayflLevel(game.levelId)) {
                if ("bayfl_flag".equals(game.levelId)) {
                    finalizeAndAutoArchiveGame("🏆 FINAL — BAYFL Flag Friendly Tie (Rule HH)");
                    return;
                }
                if (!BayflLeagueManager.isPlayoffOvertimeEnabled(this)) {
                    finalizeAndAutoArchiveGame("🏆 FINAL — BAYFL Regular-Season Tie (+1 Standings Pt)");
                    return;
                }
                startOrAdvanceOvertime();
                appendSystemLogEntry("⏱ Tied at 0:00 — Auto-Started BAYFL Playoff PIAA 10-Yd Overtime!");
                dbHelper.saveActiveDraft(game);
                toast("BAYFL Playoff Tie — PIAA 10-Yard Overtime spotted!");
                renderAllChromeAndContent();
                return;
            }
            startOrAdvanceOvertime();
            appendSystemLogEntry("⏱ Tied at 0:00 — Auto-Started Overtime!");
            dbHelper.saveActiveDraft(game);
            toast("Tied at 0:00 — Overtime automatically spotted!");
            renderAllChromeAndContent();
        } else {
            finalizeAndAutoArchiveGame("🏆 FINAL — Game Auto-Saved to Pixel");
        }
    }

    private void finalizeAndAutoArchiveGame(String logMessage) {
        stopClocks();
        game.status = "final";
        game.pendingPatSide = null;
        soundEngine.playEvent("horn");
        appendSystemLogEntry(logMessage);
        game.sqliteId = dbHelper.upsertSavedGame(game);
        handleBracketAutoAdvanceOnFinal();
        if (paAnnouncer != null) {
            paAnnouncer.announceMilestone(game, "That's the ballgame! Final score!");
        }
        dbHelper.saveActiveDraft(game);
        toast("🏆 Final! Game automatically archived to Saved Games.");
        renderAllChromeAndContent();
    }

    private void checkAutopilotOvertimeAfterDriveEnd(FootballRulesEngine.LevelSpec lvl) {
        if (!sidelineAutopilotEnabled || game.getOtNumber() <= 0 || "final".equals(game.status)) {
            return;
        }
        // Sudden-death Backyard OT or NFL sudden-death after both possessed
        if ("backyard".equals(lvl.id) && game.awayScore != game.homeScore) {
            finalizeAndAutoArchiveGame("🏆 Sudden-Death OT Winner — Auto-Saved");
            return;
        }
        if (!game.otAwayPossessed || !game.otHomePossessed) {
            String nextSide = !game.otAwayPossessed ? "away" : "home";
            spotOvertimeDrive(nextSide);
            toast("OT: Auto-spotted " + ("away".equals(nextSide) ? game.awayName : game.homeName) + " possession");
            return;
        }
        // Both teams have possessed in this OT round!
        if (game.awayScore != game.homeScore) {
            finalizeAndAutoArchiveGame("🏆 OVERTIME FINAL — Auto-Saved to Pixel");
        } else if (game.period < 8) {
            startOrAdvanceOvertime();
            toast("Still tied — Auto-advancing to " + game.getOtNumber() + "OT!");
        }
    }

    private void checkBayflFlagPlayerTdCap(String side, String playerTag) {
        if (!"bayfl_flag".equals(game.levelId) || playerTag == null || playerTag.trim().isEmpty()) {
            return;
        }
        String halfLabel = game.getPeriodShortLabel(game.period);
        int tdCount = 0;
        for (GameState.PlayEntry pe : game.plays) {
            if (pe != null
                    && halfLabel.equals(pe.periodLabel)
                    && side.equals(pe.side)
                    && pe.points >= 6
                    && playerTag.equalsIgnoreCase(pe.player)) {
                tdCount++;
            }
        }
        if (tdCount == 2) {
            String alertMsg = "⚠ BAYFL Rule BB: " + playerTag + " reached 2 TDs in " + halfLabel
                    + " — cannot carry/catch past LOS until next half!";
            appendSystemLogEntry(alertMsg);
            toast(alertMsg);
        } else if (tdCount > 2) {
            toast("🚨 BAYFL Rule BB Cap Exceeded: " + playerTag
                    + " already had 2 TDs in " + halfLabel + "! Tap Undo if wiped by ref.");
        }
    }

    private void handleBayflFlagNoFumbleRule() {
        pushUndo();
        FootballRulesEngine.LevelSpec lvl = FootballRulesEngine.getLevelById(game.levelId);
        String offSide = game.possession;
        String offTeam = "away".equals(offSide) ? game.awayName : game.homeName;

        if (game.down >= 4) {
            soundEngine.playEvent("whistle");
            String nextSide = "away".equals(offSide) ? "home" : "away";
            game.plays.add(0, new GameState.PlayEntry(
                    game.getPeriodShortLabel(game.period),
                    GameState.formatClock(game.clockSeconds),
                    offSide, offTeam, 0,
                    "BAYFL Rule J: Fumble on 4th Down (Dead at Spot → Turnover on Downs)",
                    selectedPlayerTag, game.awayScore, game.homeScore));
            applyBayflFlagTurnoverSpot(offSide, nextSide, lvl);
            resetPlayClockToLevelDefault(lvl);
            toast("BAYFL Rule J: 4th-down fumble dead at spot → " + ("away".equals(nextSide) ? game.awayName : game.homeName) + " Ball!");
        } else {
            game.down++;
            soundEngine.triggerTick();
            game.plays.add(0, new GameState.PlayEntry(
                    game.getPeriodShortLabel(game.period),
                    GameState.formatClock(game.clockSeconds),
                    offSide, offTeam, 0,
                    "BAYFL Rule J: No Fumbles (Ball Dead at Spot • Offense Retains, Loss of Down)",
                    selectedPlayerTag, game.awayScore, game.homeScore));
            resetPlayClockToLevelDefault(lvl);
            toast("BAYFL Flag Rule J: No fumbles! Offense keeps ball (Down " + game.down + ").");
        }
        dbHelper.saveActiveDraft(game);
        renderAllChromeAndContent();
    }

    private void applyBayflFlagTurnoverSpot(String prevOffSide, String nextSide, FootballRulesEngine.LevelSpec lvl) {
        int mid = game.fieldLength / 2;
        boolean shortOfMidfield = ("away".equals(prevOffSide) && game.ballOn < mid)
                || ("home".equals(prevOffSide) && game.ballOn > mid);
        if ("bayfl_flag".equals(lvl.id) && shortOfMidfield) {
            game.spotNewDrive(nextSide);
            scoringTargetSide = nextSide;
        } else {
            game.possession = nextSide;
            scoringTargetSide = nextSide;
            game.down = 1;
            game.yardsToGo = GameState.computeDefaultYardsToGo(lvl, game.ballOn, nextSide);
        }
    }

    private void recordScoringOrHighlightPlay(String side, int points, String label, boolean isTD) {
        String lowerLbl = label != null ? label.toLowerCase(Locale.US) : "";
        // Smart Autopilot 0-pt highlight chaining (Sack, 1st Down, Interception, Fumble)
        if (points == 0 && sidelineAutopilotEnabled) {
            if (lowerLbl.contains("sack")) {
                adjustBallYards(-5, false, label);
                return;
            }
            if ("bayfl_flag".equals(game.levelId) && lowerLbl.contains("fumble") && !lowerLbl.contains("int")) {
                handleBayflFlagNoFumbleRule();
                return;
            }
            if (lowerLbl.contains("interception") || lowerLbl.contains("fumble")
                    || lowerLbl.contains("4th down stop") || lowerLbl.contains("turnover")) {
                executeInstantTurnoverPlay(label);
                return;
            }
        }

        pushUndo();
        FootballRulesEngine.LevelSpec lvl = FootballRulesEngine.getLevelById(game.levelId);
        int pIdx = Math.max(0, game.period - 1);
        game.ensurePeriodIndex(pIdx);

        if (points > 0) {
            if ("away".equals(side)) {
                game.awayScore += points;
                game.awayPeriodScores.set(pIdx, game.awayPeriodScores.get(pIdx) + points);
            } else {
                game.homeScore += points;
                game.homePeriodScores.set(pIdx, game.homePeriodScores.get(pIdx) + points);
            }
            soundEngine.playEvent(isTD ? "td" : "whistle");
            if (isTD && activeJumbotronFireworks != null) {
                activeJumbotronFireworks.triggerBurst(game.parseAwayColor(), game.parseHomeColor());
            }
        } else {
            soundEngine.triggerTick();
        }

        String teamName = "away".equals(side) ? game.awayName : game.homeName;
        game.plays.add(0, new GameState.PlayEntry(
                game.getPeriodShortLabel(game.period),
                GameState.formatClock(game.clockSeconds),
                side,
                teamName,
                points,
                label,
                selectedPlayerTag,
                game.awayScore,
                game.homeScore));

        if (selectedPlayerTag != null && !selectedPlayerTag.trim().isEmpty()) {
            int curSnaps = game.playerSnaps.containsKey(selectedPlayerTag)
                    ? game.playerSnaps.get(selectedPlayerTag)
                    : 0;
            game.playerSnaps.put(selectedPlayerTag, curSnaps + 1);
        }

        if (paAnnouncer != null) {
            paAnnouncer.announcePlayEvent(game, side, points, label, selectedPlayerTag, isTD);
        }
        if (safetyCastMgr != null && safetyCastMgr.isBleacherCastEnabled()) {
            String whoCall = (selectedPlayerTag != null && !selectedPlayerTag.trim().isEmpty())
                    ? (" by " + selectedPlayerTag.trim())
                    : "";
            String scoreCall = game.awayName + " " + game.awayScore + ", "
                    + game.homeName + " " + game.homeScore + "!";
            String castVoice = isTD
                    ? ("Touchdown " + teamName + whoCall + "! " + scoreCall)
                    : (points > 0
                            ? (label + " for " + teamName + whoCall + "! " + scoreCall)
                            : (teamName + " highlight: " + label + whoCall + "."));
            String castStinger = isTD ? "td" : (points > 0 ? "whistle" : "");
            safetyCastMgr.pushCastCommentaryCalloutAsync(game, castVoice, castStinger);
        }

        if (isTD) {
            checkBayflFlagPlayerTdCap(side, selectedPlayerTag);
        }

        if (points == 0 && sidelineAutopilotEnabled && lowerLbl.contains("1st down")) {
            game.down = 1;
            game.yardsToGo = GameState.computeDefaultYardsToGo(lvl, game.ballOn, game.possession);
        }

        if (isTD) {
            stopClocks();
            boolean otWalkOffNoPatNeeded = sidelineAutopilotEnabled
                    && game.getOtNumber() > 0
                    && (("backyard".equals(lvl.id))
                            || (game.otAwayPossessed && game.otHomePossessed
                                    && (("away".equals(side) && game.awayScore > game.homeScore)
                                            || ("home".equals(side) && game.homeScore > game.awayScore))));
            if (otWalkOffNoPatNeeded) {
                game.pendingPatSide = null;
                finalizeAndAutoArchiveGame("🏆 Walk-Off Overtime Touchdown — Auto-Saved!");
                return;
            }
            if ("ncaa".equals(lvl.otMode) && game.getOtNumber() >= 3) {
                game.pendingPatSide = null;
                checkAutopilotOvertimeAfterDriveEnd(lvl);
            } else {
                game.pendingPatSide = side;
            }
        } else if (points > 0) {
            if ("bayfl_flag".equals(lvl.id)) {
                stopClocks(); // BAYFL Flag Rule T: clock stops after scores
            } else {
                pauseClockOnDeadBall(lvl);
            }
            game.pendingPatSide = null;
            if (game.getOtNumber() == 0) {
                // After a Safety, the team credited with the +2 Safety receives the free kick / own-10 spot!
                boolean isSafety = lowerLbl.contains("safety");
                String nextOffense = isSafety ? side : ("away".equals(side) ? "home" : "away");
                game.spotNewDrive(nextOffense);
                scoringTargetSide = nextOffense;
            } else {
                checkAutopilotOvertimeAfterDriveEnd(lvl);
            }
        }

        resetPlayClockToLevelDefault(lvl);
        dbHelper.saveActiveDraft(game);
        renderAllChromeAndContent();

        if (isTD) {
            int tdColor = "home".equals(side) ? game.parseHomeColor() : game.parseAwayColor();
            String tdLogo = "home".equals(side) ? game.homeLogoUrl : game.awayLogoUrl;
            ProStudioUi.showTouchdownSlashBanner(rootFrame, teamName, tdColor, tdLogo, false);
            toast("TOUCHDOWN " + teamName.toUpperCase(Locale.US) + "! (+" + points + ")");
        } else if (points > 0) {
            toast(teamName + " +" + points + " (" + label + ")");
        } else {
            toast(teamName + ": " + label);
        }
    }

    private void applyPatChoice(String tdSide, FootballRulesEngine.PatChoice choice) {
        pushUndo();
        FootballRulesEngine.LevelSpec lvl = FootballRulesEngine.getLevelById(game.levelId);
        int pIdx = Math.max(0, game.period - 1);
        game.ensurePeriodIndex(pIdx);

        String creditSide = tdSide;
        int pts = choice.points;
        if (choice.points < 0) {
            // Defensive PAT Return (+2 to defense!)
            creditSide = "away".equals(tdSide) ? "home" : "away";
            pts = Math.abs(choice.points);
        }

        if (pts > 0) {
            if ("away".equals(creditSide)) {
                game.awayScore += pts;
                game.awayPeriodScores.set(pIdx, game.awayPeriodScores.get(pIdx) + pts);
            } else {
                game.homeScore += pts;
                game.homePeriodScores.set(pIdx, game.homePeriodScores.get(pIdx) + pts);
            }
            soundEngine.playEvent("whistle");
        }

        String creditTeam = "away".equals(creditSide) ? game.awayName : game.homeName;
        game.plays.add(0, new GameState.PlayEntry(
                game.getPeriodShortLabel(game.period),
                GameState.formatClock(game.clockSeconds),
                creditSide,
                creditTeam,
                pts,
                choice.label,
                selectedPlayerTag,
                game.awayScore,
                game.homeScore));

        game.pendingPatSide = null;
        if (game.getOtNumber() == 0) {
            String nextReceiver = "away".equals(tdSide) ? "home" : "away";
            game.spotNewDrive(nextReceiver);
            scoringTargetSide = nextReceiver;
        } else {
            checkAutopilotOvertimeAfterDriveEnd(lvl);
        }
        dbHelper.saveActiveDraft(game);
        renderAllChromeAndContent();
        toast(creditTeam + ": " + choice.label);
    }

    private int resolveDivisionTouchdownPoints(FootballRulesEngine.LevelSpec lvl) {
        for (FootballRulesEngine.ScorePlay sp : lvl.scoringPlays) {
            if (sp.isTD) return sp.points;
        }
        return 6;
    }

    private int resolveDivisionFieldGoalPoints(FootballRulesEngine.LevelSpec lvl) {
        for (FootballRulesEngine.ScorePlay sp : lvl.scoringPlays) {
            if (!sp.isTD && sp.label.toLowerCase(Locale.US).contains("field goal")) {
                return sp.points;
            }
        }
        return 3;
    }

    private void adjustBallYards(int delta, boolean outOfBounds, String customLabel) {
        FootballRulesEngine.LevelSpec lvl = FootballRulesEngine.getLevelById(game.levelId);
        int signed = "away".equals(game.possession) ? delta : -delta;
        int rawSpot = game.ballOn + signed;

        // Autopilot: reaching or crossing opponent's goal line automatically scores a Touchdown!
        if (sidelineAutopilotEnabled) {
            boolean crossedOpponentGoal = ("away".equals(game.possession) && rawSpot >= game.fieldLength)
                    || ("home".equals(game.possession) && rawSpot <= 0);
            if (crossedOpponentGoal && delta > 0) {
                int tdPts = resolveDivisionTouchdownPoints(lvl);
                String lbl = (customLabel != null && !customLabel.isEmpty())
                        ? ("Touchdown • " + customLabel)
                        : ("Touchdown (+" + delta + " yd play)");
                scoringTargetSide = game.possession;
                recordScoringOrHighlightPlay(game.possession, tdPts, lbl, true);
                return;
            }

            boolean backedIntoOwnEndzone = ("away".equals(game.possession) && rawSpot <= 0)
                    || ("home".equals(game.possession) && rawSpot >= game.fieldLength);
            if (backedIntoOwnEndzone && delta < 0 && game.getOtNumber() == 0) {
                String defSide = "away".equals(game.possession) ? "home" : "away";
                recordScoringOrHighlightPlay(defSide, 2, "Safety (+2 • Tackled in Endzone)", false);
                return;
            }
        }

        pushUndo();
        game.prevBallOn = game.ballOn;
        String lowerCustom = customLabel == null ? "" : customLabel.toLowerCase(Locale.US);
        game.lastPlayWasPass = lowerCustom.contains("pass")
                || lowerCustom.contains("catch")
                || lowerCustom.contains("air");
        game.ballOn = Math.min(game.fieldLength - 1, Math.max(1, rawSpot));

        String offSide = game.possession;
        String offTeam = "away".equals(offSide) ? game.awayName : game.homeName;
        if (customLabel != null && !customLabel.isEmpty()) {
            game.plays.add(0, new GameState.PlayEntry(
                    game.getPeriodShortLabel(game.period),
                    GameState.formatClock(game.clockSeconds),
                    offSide,
                    offTeam,
                    0,
                    customLabel,
                    selectedPlayerTag,
                    game.awayScore,
                    game.homeScore));
        }

        boolean turnedOverOnDowns = false;
        boolean earnedFirstDown = false;
        if (delta >= game.yardsToGo) {
            earnedFirstDown = true;
            game.down = 1;
            game.yardsToGo = GameState.computeDefaultYardsToGo(lvl, game.ballOn, game.possession);
            boolean chainClockPause = outOfBounds
                    || ("college".equals(lvl.id) && game.clockSeconds <= 120)
                    || "high_school".equals(lvl.id)
                    || "middle_school".equals(lvl.id)
                    || "six_man".equals(lvl.id)
                    || "eight_man".equals(lvl.id);
            if (chainClockPause) {
                pauseClockOnDeadBall(lvl);
                resetPlayClockToLevelDefault(lvl);
            } else {
                resetAndAutoRestartPlayClock(lvl);
            }
            soundEngine.triggerTick();
        } else if (game.down >= 4 && sidelineAutopilotEnabled) {
            // 4th down play short of line to gain -> Auto-Turnover on Downs!
            turnedOverOnDowns = true;
            if (!"bayfl_flag".equals(lvl.id) && !isMercyRunningClockActive(lvl)) {
                stopClocks();
            } else {
                playClockRunning = false;
                clockHandler.removeCallbacks(playClockTick);
            }
            soundEngine.playEvent("whistle");
            String nextSide = "away".equals(offSide) ? "home" : "away";
            game.plays.add(0, new GameState.PlayEntry(
                    game.getPeriodShortLabel(game.period),
                    GameState.formatClock(game.clockSeconds),
                    offSide,
                    offTeam,
                    0,
                    "Turnover on Downs (4th Down Stop)",
                    selectedPlayerTag,
                    game.awayScore,
                    game.homeScore));
            applyBayflFlagTurnoverSpot(offSide, nextSide, lvl);
            resetPlayClockToLevelDefault(lvl);
            toast("Turnover on Downs → " + ("away".equals(nextSide) ? game.awayName : game.homeName) + " Ball!");
            checkAutopilotOvertimeAfterDriveEnd(lvl);
        } else {
            int distToGoal = "away".equals(game.possession) ? (game.fieldLength - game.ballOn) : game.ballOn;
            game.yardsToGo = Math.min(distToGoal, Math.max(1, game.yardsToGo - delta));
            if (game.down < 4) game.down++;
            if (outOfBounds) {
                pauseClockOnDeadBall(lvl);
                resetPlayClockToLevelDefault(lvl);
            } else {
                resetAndAutoRestartPlayClock(lvl);
            }
            soundEngine.triggerTick();
        }

        dbHelper.saveActiveDraft(game);
        renderCurrentTab();
        if (!turnedOverOnDowns) {
            String ydMsg = (delta > 0 ? "+" : "") + delta + " yds";
            toast(offTeam + " " + ydMsg + (earnedFirstDown ? " • 1ST DOWN!" : (" • " + game.formatDownAndDistance())));
        }
    }

    private void executeIncompletePassPlay() {
        pushUndo();
        FootballRulesEngine.LevelSpec lvl = FootballRulesEngine.getLevelById(game.levelId);
        pauseClockOnDeadBall(lvl);
        String offSide = game.possession;
        String offTeam = "away".equals(offSide) ? game.awayName : game.homeName;

        if (game.down >= 4 && sidelineAutopilotEnabled) {
            soundEngine.playEvent("whistle");
            game.plays.add(0, new GameState.PlayEntry(
                    game.getPeriodShortLabel(game.period),
                    GameState.formatClock(game.clockSeconds),
                    offSide, offTeam, 0,
                    "Incomplete Pass on 4th Down → Turnover on Downs",
                    selectedPlayerTag, game.awayScore, game.homeScore));
            String nextSide = "away".equals(offSide) ? "home" : "away";
            applyBayflFlagTurnoverSpot(offSide, nextSide, lvl);
            resetPlayClockToLevelDefault(lvl);
            toast("4th Down Incomplete → " + ("away".equals(nextSide) ? game.awayName : game.homeName) + " Ball!");
            checkAutopilotOvertimeAfterDriveEnd(lvl);
        } else {
            if (game.down < 4) game.down++;
            soundEngine.triggerTick();
            game.plays.add(0, new GameState.PlayEntry(
                    game.getPeriodShortLabel(game.period),
                    GameState.formatClock(game.clockSeconds),
                    offSide, offTeam, 0,
                    "bayfl_flag".equals(lvl.id) ? "Incomplete Pass (Running Clock)" : "Incomplete Pass (Clock Stopped)",
                    selectedPlayerTag, game.awayScore, game.homeScore));
            resetPlayClockToLevelDefault(lvl);
        }
        dbHelper.saveActiveDraft(game);
        renderCurrentTab();
    }

    private void executeBayflWalkOff20Punt() {
        int distToDefGoal = "away".equals(game.possession)
                ? (game.fieldLength - game.ballOn)
                : game.ballOn;
        if (distToDefGoal < 40) {
            soundEngine.triggerTick();
            toast("⚠ BAYFL Rule Sec. 4: 20-Yd Walk-Off Punt is NOT permitted inside opponent's 40-yd line!");
            return;
        }
        pushUndo();
        FootballRulesEngine.LevelSpec lvl = FootballRulesEngine.getLevelById(game.levelId);
        pauseClockOnDeadBall(lvl);
        soundEngine.playEvent("whistle");

        String kickSide = game.possession;
        String kickTeam = "away".equals(kickSide) ? game.awayName : game.homeName;
        String recSide = "away".equals(kickSide) ? "home" : "away";
        int signed = "away".equals(kickSide) ? 20 : -20;
        game.ballOn = Math.min(game.fieldLength - 1, Math.max(1, game.ballOn + signed));
        game.possession = recSide;
        scoringTargetSide = recSide;
        game.down = 1;
        game.yardsToGo = GameState.computeDefaultYardsToGo(lvl, game.ballOn, recSide);
        resetPlayClockToLevelDefault(lvl);

        game.plays.add(0, new GameState.PlayEntry(
                game.getPeriodShortLabel(game.period),
                GameState.formatClock(game.clockSeconds),
                kickSide, kickTeam, 0,
                "BAYFL Walk-Off Punt (+20 yds)",
                selectedPlayerTag, game.awayScore, game.homeScore));

        dbHelper.saveActiveDraft(game);
        toast("🏈 BAYFL +20 Yd Walk-Off Punt → " + ("away".equals(recSide) ? game.awayName : game.homeName) + " Ball!");
        renderAllChromeAndContent();
    }

    private void executePuntTurnoverPlay(int puntYards) {
        pushUndo();
        FootballRulesEngine.LevelSpec lvl = FootballRulesEngine.getLevelById(game.levelId);
        pauseClockOnDeadBall(lvl);
        soundEngine.playEvent("whistle");

        String kickSide = game.possession;
        String kickTeam = "away".equals(kickSide) ? game.awayName : game.homeName;
        String recSide = "away".equals(kickSide) ? "home" : "away";

        int effectiveYards = puntYards;
        String logLabel;
        if ("bayfl_flag".equals(lvl.id)) {
            int distToDefGoal = "away".equals(kickSide) ? (game.fieldLength - game.ballOn) : game.ballOn;
            effectiveYards = (distToDefGoal <= 40) ? Math.max(1, distToDefGoal / 2) : 30;
            logLabel = (distToDefGoal <= 40)
                    ? ("BAYFL Coach Punt (Half-Distance +" + effectiveYards + " yds)")
                    : "BAYFL Coach Punt (+30 yds)";
        } else {
            logLabel = null;
        }

        int signed = "away".equals(kickSide) ? effectiveYards : -effectiveYards;
        int rawLand = game.ballOn + signed;
        int touchbackSpot = Math.max(5, Math.min(20, game.fieldLength / 5));
        boolean isTouchback = !"bayfl_flag".equals(lvl.id)
                && (("away".equals(kickSide) && rawLand >= game.fieldLength)
                        || ("home".equals(kickSide) && rawLand <= 0));
        if (isTouchback) {
            game.ballOn = "away".equals(recSide) ? touchbackSpot : (game.fieldLength - touchbackSpot);
        } else {
            game.ballOn = Math.min(game.fieldLength - 1, Math.max(1, rawLand));
        }

        game.possession = recSide;
        scoringTargetSide = recSide;
        game.down = 1;
        game.yardsToGo = GameState.computeDefaultYardsToGo(lvl, game.ballOn, recSide);
        resetPlayClockToLevelDefault(lvl);

        if (logLabel == null) {
            logLabel = isTouchback
                    ? ("Punt (" + effectiveYards + " yds • Touchback)")
                    : ("Punt (" + effectiveYards + " yds)");
        }

        game.plays.add(0, new GameState.PlayEntry(
                game.getPeriodShortLabel(game.period),
                GameState.formatClock(game.clockSeconds),
                kickSide, kickTeam, 0,
                logLabel,
                selectedPlayerTag, game.awayScore, game.homeScore));

        dbHelper.saveActiveDraft(game);
        renderAllChromeAndContent();
    }

    private void executeInstantTurnoverPlay(String label) {
        String lower = label != null ? label.toLowerCase(Locale.US) : "";
        if ("bayfl_flag".equals(game.levelId) && lower.contains("fumble") && !lower.contains("int")) {
            handleBayflFlagNoFumbleRule();
            return;
        }
        pushUndo();
        FootballRulesEngine.LevelSpec lvl = FootballRulesEngine.getLevelById(game.levelId);
        if (!"bayfl_flag".equals(lvl.id) && !isMercyRunningClockActive(lvl)) {
            stopClocks();
        } else {
            playClockRunning = false;
            clockHandler.removeCallbacks(playClockTick);
        }
        soundEngine.playEvent("whistle");

        String prevSide = game.possession;
        String newSide = "away".equals(prevSide) ? "home" : "away";
        String newTeam = "away".equals(newSide) ? game.awayName : game.homeName;

        game.possession = newSide;
        scoringTargetSide = newSide;
        game.down = 1;
        game.yardsToGo = GameState.computeDefaultYardsToGo(lvl, game.ballOn, newSide);
        resetPlayClockToLevelDefault(lvl);

        game.plays.add(0, new GameState.PlayEntry(
                game.getPeriodShortLabel(game.period),
                GameState.formatClock(game.clockSeconds),
                newSide, newTeam, 0,
                label,
                selectedPlayerTag, game.awayScore, game.homeScore));

        if (game.getOtNumber() > 0) {
            checkAutopilotOvertimeAfterDriveEnd(lvl);
        }
        dbHelper.saveActiveDraft(game);
        toast("⇄ " + newTeam + " Ball!");
        renderAllChromeAndContent();
    }

    // =========================================================================
    // HANDS-FREE VOICE PLAY CALLER (PIXEL ON-DEVICE SPEECH + TEXT FALLBACK)
    // =========================================================================
    private void launchVoicePlayCaller() {
        try {
            Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            intent.putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault());
            intent.putExtra(
                    RecognizerIntent.EXTRA_PROMPT,
                    "Say a play: \"Gain of 8\", \"Incomplete pass\", \"Touchdown #12\", \"Holding on defense\", \"Punt\"");
            startActivityForResult(intent, REQ_VOICE_PLAY);
        } catch (Throwable ignored) {
            showQuickCommandInputSheet();
        }
    }

    private void showQuickCommandInputSheet() {
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        final Dialog dlg = createAndroid18BottomSheet(body);

        body.addView(makeText("🎙 Quick Natural-Language Play Caller", 17.5f, theme.textPrimary, true));
        body.addView(spaceV(4));
        body.addView(makeText(
                "Type or dictate with Gboard mic: e.g. \"Gain of 8\", \"Touchdown Leo\", \"Incomplete pass\", \"Pick six\", \"Holding on defense\"",
                12f, theme.textSecondary, false));
        body.addView(spaceV(10));

        final EditText input = makeInput("e.g. Gain of 12 out of bounds");
        body.addView(input);
        body.addView(spaceV(10));

        body.addView(makePillButton("Run Play Command", GOLD_BANNER_BG, GOLD_BANNER_FG, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String txt = input.getText().toString().trim();
                dlg.dismiss();
                if (!txt.isEmpty()) {
                    executeVoiceTranscript(txt);
                }
            }
        }));
        dlg.show();
    }

    private void executeVoiceTranscript(String transcript) {
        FootballRulesEngine.LevelSpec lvl = FootballRulesEngine.getLevelById(game.levelId);
        List<GameState.RosterPlayer> familyPlayers = dbHelper.listFamilyPlayers();
        VoicePlayParser.ParsedCommand cmd = VoicePlayParser.parse(
                transcript, game, lvl, familyPlayers, loadedMatchupRosters);

        if (!cmd.playerTag.isEmpty()) {
            selectedPlayerTag = cmd.playerTag;
        }

        switch (cmd.type) {
            case UNDO:
                undoLastPlay();
                toast("🎙 Voice: Undid last play");
                return;
            case CLOCK_CONTROL:
                if (cmd.clockStart && !gameClockRunning) toggleMainClock();
                else if (!cmd.clockStart && gameClockRunning) toggleMainClock();
                toast("🎙 Voice: " + (cmd.clockStart ? "Clock started" : "Clock paused"));
                return;
            case NEXT_PERIOD:
                advancePeriodOrOvertime();
                toast("🎙 Voice: Advanced period");
                return;
            case TIMEOUT: {
                pushUndo();
                stopClocks();
                String side = cmd.targetSide.isEmpty() ? game.possession : cmd.targetSide;
                if ("away".equals(side) && game.awayTimeouts > 0) game.awayTimeouts--;
                else if ("home".equals(side) && game.homeTimeouts > 0) game.homeTimeouts--;
                soundEngine.playEvent("whistle");
                String tm = "away".equals(side) ? game.awayName : game.homeName;
                appendSystemLogEntry("Timeout " + tm);
                dbHelper.saveActiveDraft(game);
                renderAllChromeAndContent();
                toast("🎙 Voice: Timeout " + tm);
                return;
            }
            case TOUCHDOWN: {
                String side = cmd.targetSide.isEmpty() ? game.possession : cmd.targetSide;
                scoringTargetSide = side;
                int pts = resolveDivisionTouchdownPoints(lvl);
                recordScoringOrHighlightPlay(side, pts, "Touchdown", true);
                toast("🎙 Voice: Touchdown " + ("away".equals(side) ? game.awayName : game.homeName) + "!");
                return;
            }
            case FIELD_GOAL: {
                String side = cmd.targetSide.isEmpty() ? game.possession : cmd.targetSide;
                scoringTargetSide = side;
                int pts = resolveDivisionFieldGoalPoints(lvl);
                recordScoringOrHighlightPlay(side, pts, "Field Goal", false);
                toast("🎙 Voice: Field Goal (+" + pts + ")!");
                return;
            }
            case SAFETY: {
                String side = cmd.targetSide.isEmpty()
                        ? ("away".equals(game.possession) ? "home" : "away")
                        : cmd.targetSide;
                recordScoringOrHighlightPlay(side, 2, "Safety (+2)", false);
                toast("🎙 Voice: Safety (+2)!");
                return;
            }
            case PAT_CHOICE: {
                String patSide = game.pendingPatSide != null
                        ? game.pendingPatSide
                        : (cmd.targetSide.isEmpty() ? scoringTargetSide : cmd.targetSide);
                FootballRulesEngine.PatChoice best = null;
                for (FootballRulesEngine.PatChoice ch : lvl.patChoices) {
                    if (cmd.patDefReturn && ch.points < 0) {
                        best = ch;
                        break;
                    }
                    if (!cmd.patGood && ch.points == 0) {
                        best = ch;
                        break;
                    }
                    if (cmd.patGood && cmd.patTwoPoint && ch.points >= 2) {
                        best = ch;
                        break;
                    }
                    if (cmd.patGood && !cmd.patTwoPoint && ch.points == 1) {
                        best = ch;
                        break;
                    }
                }
                if (best == null && !lvl.patChoices.isEmpty()) {
                    best = lvl.patChoices.get(0);
                }
                if (best != null) {
                    applyPatChoice(patSide, best);
                    toast("🎙 Voice: " + best.label);
                }
                return;
            }
            case TURNOVER: {
                if (cmd.turnoverPickSix) {
                    String side = cmd.targetSide.isEmpty()
                            ? ("away".equals(game.possession) ? "home" : "away")
                            : cmd.targetSide;
                    scoringTargetSide = side;
                    int pts = resolveDivisionTouchdownPoints(lvl);
                    recordScoringOrHighlightPlay(side, pts, "Pick-Six Interception TD!", true);
                    toast("🎙 Voice: Pick-Six Touchdown!");
                } else if (cmd.turnoverPunt) {
                    executePuntTurnoverPlay(cmd.yardsDelta);
                    toast("🎙 Voice: Punt (" + cmd.yardsDelta + " yds)");
                } else {
                    executeInstantTurnoverPlay(
                            cmd.turnoverInterception ? "Interception ⇄" : "Fumble Recovery ⇄");
                }
                return;
            }
            case PENALTY:
                if (cmd.penaltyRule != null) {
                    enforceOfficialPenalty(cmd.penaltyRule, false, false, 15);
                    toast("🎙 Voice Flag: " + cmd.penaltyRule.name);
                }
                return;
            case INCOMPLETE_PASS:
                executeIncompletePassPlay();
                toast("🎙 Voice: Incomplete Pass (Clock Stopped)");
                return;
            case FIRST_DOWN: {
                pushUndo();
                game.down = 1;
                game.yardsToGo = GameState.computeDefaultYardsToGo(lvl, game.ballOn, game.possession);
                if (cmd.outOfBounds) pauseClockOnDeadBall(lvl);
                else resetAndAutoRestartPlayClock(lvl);
                soundEngine.triggerTick();
                dbHelper.saveActiveDraft(game);
                renderCurrentTab();
                toast("🎙 Voice: First Down!");
                return;
            }
            case YARDAGE_PLAY: {
                String lbl = (cmd.yardsDelta >= 0 ? ("+" + cmd.yardsDelta) : String.valueOf(cmd.yardsDelta))
                        + " yd play" + (cmd.outOfBounds ? " (Out of Bounds)" : "");
                adjustBallYards(cmd.yardsDelta, cmd.outOfBounds, lbl);
                toast("🎙 Voice: " + lbl);
                return;
            }
            default:
                toast("🎙 Heard \"" + transcript + "\" — try \"Gain of 8\", \"Touchdown\", or \"Incomplete\"");
        }
    }

    // =========================================================================
    // LIVE ESPN NFL & NCAA SCOREBOARD AUTO-SYNC (POLLS EVERY 20 SECONDS)
    // =========================================================================
    private void showLiveEspnSyncSheet() {
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        final Dialog dlg = createAndroid18BottomSheet(body);

        body.addView(makeText("📡 Live ESPN Game Auto-Sync", 18.5f, theme.textPrimary, true));
        body.addView(spaceV(4));
        body.addView(makeText(
                "Pick any NFL or NCAA College matchup to automatically pull real-time score, quarter, clock, possession, ball spot, down & distance, timeouts, and rosters every 20 seconds.",
                12f, theme.textSecondary, false));
        body.addView(spaceV(10));

        if (liveEspnSyncActive) {
            body.addView(makePillButton(
                    "✕ Stop Active Auto-Sync (" + liveEspnMatchLabel + ")",
                    theme.errorContainer,
                    theme.onErrorContainer,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            stopLiveEspnAutoSync(true);
                            dlg.dismiss();
                        }
                    }));
            body.addView(spaceV(10));
        }

        final String[] filterLeague = {"all"};
        final LinearLayout listContainer = new LinearLayout(this);
        listContainer.setOrientation(LinearLayout.VERTICAL);

        final TextView statusTv = makeText("Fetching live ESPN NFL & NCAA scoreboards...", 12.5f, theme.textSecondary, true);
        body.addView(statusTv);
        body.addView(spaceV(8));

        LinearLayout filterRow = new LinearLayout(this);
        filterRow.setOrientation(LinearLayout.HORIZONTAL);
        final String[][] tabs = {{"all", "All Games"}, {"nfl", "Pro (NFL)"}, {"college-football", "College (NCAA)"}};
        final Runnable[] loadGamesRef = new Runnable[1];

        for (final String[] tab : tabs) {
            filterRow.addView(makeTopChip(tab[1], theme.glassTileBg, theme.textPrimary, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    filterLeague[0] = tab[0];
                    if (loadGamesRef[0] != null) loadGamesRef[0].run();
                }
            }));
            filterRow.addView(spaceH(6));
        }
        body.addView(filterRow);
        body.addView(spaceV(10));
        body.addView(listContainer);

        loadGamesRef[0] = new Runnable() {
            @Override
            public void run() {
                listContainer.removeAllViews();
                statusTv.setText("Loading live ESPN scoreboard...");
                rosterClient.fetchLiveScoreboard(filterLeague[0], new EspnRosterClient.LiveScoreboardCallback() {
                    @Override
                    public void onSuccess(List<EspnRosterClient.LiveScoreboardGame> games) {
                        listContainer.removeAllViews();
                        if (games.isEmpty()) {
                            statusTv.setText("No active scoreboard games listed right now on ESPN.");
                            return;
                        }
                        statusTv.setText("Tap any game to attach 20-second Live Auto-Sync (" + games.size() + " matchups):");
                        int max = Math.min(games.size(), 45);
                        for (int i = 0; i < max; i++) {
                            final EspnRosterClient.LiveScoreboardGame eg = games.get(i);
                            LinearLayout item = new LinearLayout(MainActivity.this);
                            item.setOrientation(LinearLayout.VERTICAL);
                            item.setPadding(dp(13), dp(11), dp(13), dp(11));
                            int cardBg = "in".equals(eg.state) ? theme.secondaryContainer : theme.glassTileBg;
                            item.setBackground(UiTheme.roundedShape(
                                    MainActivity.this, cardBg, 18f, theme.glassRimStroke, 1f));

                            String badge = "in".equals(eg.state)
                                    ? ("🔴 LIVE • " + eg.statusDetail)
                                    : ("post".equals(eg.state) ? ("FINAL • " + eg.statusDetail) : eg.statusDetail);
                            String lgTag = "nfl".equals(eg.league) ? "NFL" : "NCAA";
                            item.addView(makeText(lgTag + " • " + badge, 11f, theme.textSecondary, true));
                            item.addView(spaceV(3));
                            item.addView(makeText(
                                    eg.awayName + " " + eg.awayScore + "  @  " + eg.homeName + " " + eg.homeScore,
                                    14.5f, theme.textPrimary, true));
                            if (!eg.lastPlayText.isEmpty()) {
                                item.addView(spaceV(2));
                                item.addView(makeText(eg.lastPlayText, 11f, theme.textSecondary, false));
                            }

                            item.setOnClickListener(new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    dlg.dismiss();
                                    attachLiveEspnGame(eg);
                                }
                            });
                            UiTheme.attachSpringPress(item);
                            listContainer.addView(item);
                            listContainer.addView(spaceV(7));
                        }
                    }

                    @Override
                    public void onError(String message) {
                        statusTv.setText(message);
                    }
                });
            }
        };

        loadGamesRef[0].run();
        dlg.show();
    }

    public void loadEspnMatchupIntoScorekeeper(
            final EspnRosterClient.LiveScoreboardGame match, boolean mirrorLive) {
        if (match == null) return;
        if (mirrorLive) {
            attachLiveEspnGame(match);
        } else {
            pushUndo();
            stopClocks();
            stopLiveEspnAutoSync(false);
            String targetLvl =
                    match.ruleLevelId != null && !match.ruleLevelId.isEmpty()
                            ? match.ruleLevelId
                            : ("nfl".equals(match.league) ? "pro_nfl" : "college");
            if (!targetLvl.equals(game.levelId)) {
                switchFootballLevel(targetLvl);
            }
            game.title = match.awayName + " @ " + match.homeName;
            game.awayName = match.awayName;
            game.homeName = match.homeName;
            if (match.awayColorHex != null && !match.awayColorHex.isEmpty()) {
                game.awayColorHex = match.awayColorHex;
            }
            if (match.homeColorHex != null && !match.homeColorHex.isEmpty()) {
                game.homeColorHex = match.homeColorHex;
            }
            if (match.awayLogoUrl != null) game.awayLogoUrl = match.awayLogoUrl;
            if (match.homeLogoUrl != null) game.homeLogoUrl = match.homeLogoUrl;
            game.awayScore = 0;
            game.homeScore = 0;
            game.period = 1;
            game.status = "live";
            dbHelper.saveActiveDraft(game);
            toast("Loaded " + game.awayName + " @ " + game.homeName + " at 0–0 Kickoff");
        }
        activeTab = "scoreboard";
        renderAllChromeAndContent();
    }

    private Wave23LiveGamedayProSuite.LoadMatchupCallback buildWave23LoadMatchupCallback() {
        return new Wave23LiveGamedayProSuite.LoadMatchupCallback() {
            @Override
            public void onLoadMatchupIntoScorekeeper(
                    EspnRosterClient.LiveScoreboardGame match, boolean mirrorLive) {
                loadEspnMatchupIntoScorekeeper(match, mirrorLive);
            }

            @Override
            public void onDvrShieldChanged() {
                renderAllChromeAndContent();
            }
        };
    }

    private void attachLiveEspnGame(final EspnRosterClient.LiveScoreboardGame eg) {
        pushUndo();
        stopClocks();
        liveEspnEventId = eg.eventId;
        liveEspnLeague = eg.league;
        liveEspnMatchLabel = eg.awayAbbrev + " @ " + eg.homeAbbrev;
        lastSyncedEspnPlayId = "";
        liveEspnSyncActive = true;

        if (!game.levelId.equals(eg.ruleLevelId)) {
            switchFootballLevel(eg.ruleLevelId);
        }
        applyLiveEspnSnapshot(eg);

        // Also auto-fetch both teams' live rosters in the background!
        if (!eg.awayTeamId.isEmpty()) {
            rosterClient.fetchTeamRosterById(
                    eg.league, eg.awayTeamId, "away", eg.ruleLevelId,
                    new EspnRosterClient.RosterCallback() {
                        @Override
                        public void onSuccess(List<GameState.RosterPlayer> players, String sourceNote) {
                            if (!players.isEmpty()) {
                                loadedMatchupRosters.put("away", players);
                                loadedMatchupLabels.put("away", eg.awayName + " (" + players.size() + ")");
                                renderCurrentTab();
                            }
                        }

                        @Override
                        public void onError(String message) {}
                    });
        }
        if (!eg.homeTeamId.isEmpty()) {
            rosterClient.fetchTeamRosterById(
                    eg.league, eg.homeTeamId, "home", eg.ruleLevelId,
                    new EspnRosterClient.RosterCallback() {
                        @Override
                        public void onSuccess(List<GameState.RosterPlayer> players, String sourceNote) {
                            if (!players.isEmpty()) {
                                loadedMatchupRosters.put("home", players);
                                loadedMatchupLabels.put("home", eg.homeName + " (" + players.size() + ")");
                                renderCurrentTab();
                            }
                        }

                        @Override
                        public void onError(String message) {}
                    });
        }

        clockHandler.removeCallbacks(liveEspnPollTick);
        clockHandler.postDelayed(liveEspnPollTick, 20000L);
        toast("📡 Live ESPN Auto-Sync ON for " + liveEspnMatchLabel + " (updates every 20s)!");
    }

    private void syncAttachedLiveEspnGameOnce(final boolean silent) {
        if (liveEspnEventId.isEmpty()) return;
        rosterClient.fetchLiveScoreboard(liveEspnLeague, new EspnRosterClient.LiveScoreboardCallback() {
            @Override
            public void onSuccess(List<EspnRosterClient.LiveScoreboardGame> games) {
                for (EspnRosterClient.LiveScoreboardGame eg : games) {
                    if (liveEspnEventId.equals(eg.eventId)) {
                        applyLiveEspnSnapshot(eg);
                        if (!silent) {
                            toast("📡 Synced live ESPN state for " + liveEspnMatchLabel);
                        }
                        if ("post".equals(eg.state)) {
                            game.sqliteId = dbHelper.upsertSavedGame(game);
                            stopLiveEspnAutoSync(false);
                        }
                        return;
                    }
                }
            }

            @Override
            public void onError(String message) {
                if (!silent) toast(message);
            }
        });
    }

    private void applyLiveEspnSnapshot(EspnRosterClient.LiveScoreboardGame eg) {
        game.awayName = eg.awayName;
        game.homeName = eg.homeName;
        game.awayColorHex = eg.awayColorHex;
        game.homeColorHex = eg.homeColorHex;
        game.awayLogoUrl = eg.awayLogoUrl;
        game.homeLogoUrl = eg.homeLogoUrl;
        game.title = eg.awayName + " vs " + eg.homeName;

        game.awayScore = eg.awayScore;
        game.homeScore = eg.homeScore;
        game.period = Math.max(1, eg.period);
        game.clockSeconds = eg.clockSeconds;
        game.awayTimeouts = eg.awayTimeouts;
        game.homeTimeouts = eg.homeTimeouts;
        game.possession = eg.possessionSide;
        scoringTargetSide = eg.possessionSide;
        game.down = eg.down;
        game.yardsToGo = eg.yardsToGo;
        int nextSpot = Math.max(1, Math.min(game.fieldLength - 1, eg.ballOn100));
        if (game.ballOn != nextSpot) {
            game.prevBallOn = game.ballOn;
            String lpLower = eg.lastPlayText.toLowerCase(Locale.US);
            game.lastPlayWasPass = lpLower.contains("pass") || lpLower.contains("complete");
        }
        game.ballOn = nextSpot;

        if (eg.isHalftime) {
            game.status = "halftime";
        } else if ("post".equals(eg.state)) {
            game.status = "final";
        } else {
            game.status = "live";
        }

        int maxPeriods = Math.max(game.totalPeriods,
                Math.max(eg.period, Math.max(eg.awayLinescores.size(), eg.homeLinescores.size())));
        game.ensurePeriodIndex(maxPeriods - 1);
        for (int i = 0; i < eg.awayLinescores.size(); i++) {
            game.awayPeriodScores.set(i, eg.awayLinescores.get(i));
        }
        for (int i = 0; i < eg.homeLinescores.size(); i++) {
            game.homePeriodScores.set(i, eg.homeLinescores.get(i));
        }

        if (!eg.lastPlayText.isEmpty() && !eg.lastPlayId.equals(lastSyncedEspnPlayId)) {
            lastSyncedEspnPlayId = eg.lastPlayId;
            String pTeam = "away".equals(eg.possessionSide) ? eg.awayName : eg.homeName;
            game.plays.add(0, new GameState.PlayEntry(
                    game.getPeriodShortLabel(game.period),
                    GameState.formatClock(game.clockSeconds),
                    eg.possessionSide,
                    pTeam,
                    0,
                    "📡 " + eg.lastPlayText,
                    "",
                    game.awayScore,
                    game.homeScore));
        }

        dbHelper.saveActiveDraft(game);
        renderAllChromeAndContent();
    }

    private void stopLiveEspnAutoSync(boolean showToast) {
        liveEspnSyncActive = false;
        liveEspnEventId = "";
        clockHandler.removeCallbacks(liveEspnPollTick);
        if (showToast) {
            toast("Stopped Live ESPN Auto-Sync");
            renderCurrentTab();
        }
    }

    private void advancePeriodOrOvertime() {
        if (game.period >= game.totalPeriods) {
            startOrAdvanceOvertime();
            return;
        }
        pushUndo();
        stopClocks();
        FootballRulesEngine.LevelSpec lvl = FootballRulesEngine.getLevelById(game.levelId);
        game.period++;
        game.status = "live";
        game.ensurePeriodIndex(game.period - 1);
        game.clockSeconds = game.periodMinutes * 60;
        if ((game.totalPeriods == 4 && game.period == 3)
                || (game.totalPeriods == 2 && game.period == 2)) {
            game.awayTimeouts = lvl.timeoutsPerHalf;
            game.homeTimeouts = lvl.timeoutsPerHalf;
        }
        soundEngine.playEvent("whistle");
        dbHelper.saveActiveDraft(game);
        renderAllChromeAndContent();
    }

    private void startOrAdvanceOvertime() {
        if (game.period >= 8) return;
        pushUndo();
        stopClocks();
        FootballRulesEngine.LevelSpec lvl = FootballRulesEngine.getLevelById(game.levelId);
        if (game.period <= game.totalPeriods) {
            game.period = game.totalPeriods + 1;
        } else {
            game.period++;
        }
        game.status = "live";
        game.ensurePeriodIndex(game.period - 1);
        game.otAwayPossessed = false;
        game.otHomePossessed = false;
        game.clockSeconds = "pro_nfl".equals(lvl.id) ? 600 : 0;
        spotOvertimeDrive("away");
        soundEngine.playEvent("whistle");
    }

    private void spotOvertimeDrive(String side) {
        FootballRulesEngine.LevelSpec lvl = FootballRulesEngine.getLevelById(game.levelId);
        int otNum = Math.max(1, game.getOtNumber());
        game.possession = side;
        scoringTargetSide = side;
        game.down = 1;
        if ("away".equals(side)) game.otAwayPossessed = true;
        else game.otHomePossessed = true;

        if ("nfl".equals(lvl.otMode)) {
            game.ballOn = "away".equals(side) ? 30 : 70;
            game.yardsToGo = 10;
        } else {
            int dist = lvl.otSpotFromGoal;
            if ("ncaa".equals(lvl.otMode) && otNum >= 3) dist = 3;
            else if ("olympic_flag".equals(lvl.id) && otNum >= 2) dist = 10;
            dist = Math.min(game.fieldLength - 1, Math.max(1, dist));
            game.ballOn = "away".equals(side) ? (game.fieldLength - dist) : dist;
            game.yardsToGo = ("ncaa".equals(lvl.otMode) && otNum <= 2) ? Math.min(10, dist) : dist;
        }
        dbHelper.saveActiveDraft(game);
        renderAllChromeAndContent();
    }

    private void enforceOfficialPenalty(
            FootballRulesEngine.PenaltyRule pen,
            boolean declined,
            boolean endzoneSafety,
            int spotYardsInput) {
        pushUndo();
        stopClocks();
        soundEngine.playEvent("flag");

        FootballRulesEngine.LevelSpec lvl = FootballRulesEngine.getLevelById(game.levelId);
        String offSide = game.possession;
        String defSide = "away".equals(offSide) ? "home" : "away";
        String penSide = "offense".equals(pen.against) ? offSide : defSide;
        String penTeam = "away".equals(penSide) ? game.awayName : game.homeName;

        if (declined) {
            game.plays.add(0, new GameState.PlayEntry(
                    game.getPeriodShortLabel(game.period),
                    GameState.formatClock(game.clockSeconds),
                    penSide, penTeam, 0,
                    "🚩 Declined: " + pen.name,
                    selectedPlayerTag, game.awayScore, game.homeScore));
            dbHelper.saveActiveDraft(game);
            renderAllChromeAndContent();
            return;
        }

        if (endzoneSafety && pen.canBeEndzoneSafety) {
            int pIdx = Math.max(0, game.period - 1);
            game.ensurePeriodIndex(pIdx);
            if ("away".equals(defSide)) {
                game.awayScore += 2;
                game.awayPeriodScores.set(pIdx, game.awayPeriodScores.get(pIdx) + 2);
            } else {
                game.homeScore += 2;
                game.homePeriodScores.set(pIdx, game.homePeriodScores.get(pIdx) + 2);
            }
            String defTeam = "away".equals(defSide) ? game.awayName : game.homeName;
            game.plays.add(0, new GameState.PlayEntry(
                    game.getPeriodShortLabel(game.period),
                    GameState.formatClock(game.clockSeconds),
                    defSide, defTeam, 2,
                    "🚩 Safety (+2): " + pen.name + " in Endzone",
                    selectedPlayerTag, game.awayScore, game.homeScore));
            game.spotNewDrive(defSide);
            dbHelper.saveActiveDraft(game);
            renderAllChromeAndContent();
            return;
        }

        int rawYards = pen.isSpotFoul ? spotYardsInput : pen.yards;
        int actualYards = rawYards;
        boolean halfDist = false;

        if ("offense".equals(pen.against)) {
            int distOwnGoal = "away".equals(offSide) ? game.ballOn : (game.fieldLength - game.ballOn);
            if (rawYards > distOwnGoal / 2 && distOwnGoal > 1) {
                actualYards = Math.max(1, distOwnGoal / 2);
                halfDist = actualYards < rawYards;
            }
            game.ballOn = "away".equals(offSide)
                    ? Math.max(1, game.ballOn - actualYards)
                    : Math.min(game.fieldLength - 1, game.ballOn + actualYards);
            int distTarget = "away".equals(offSide) ? (game.fieldLength - game.ballOn) : game.ballOn;
            game.yardsToGo = Math.min(distTarget, Math.max(1, game.yardsToGo + actualYards));

            if (pen.lossOfDown) {
                if (game.down < 4) {
                    game.down++;
                } else {
                    game.possession = defSide;
                    scoringTargetSide = defSide;
                    game.down = 1;
                    game.yardsToGo = GameState.computeDefaultYardsToGo(lvl, game.ballOn, defSide);
                }
            }
        } else {
            int distDefGoal = "away".equals(offSide) ? (game.fieldLength - game.ballOn) : game.ballOn;
            if (pen.isSpotFoul) {
                actualYards = Math.max(1, Math.min(distDefGoal - 1, rawYards));
            } else if (rawYards > distDefGoal / 2 && distDefGoal > 1) {
                actualYards = Math.max(1, distDefGoal / 2);
                halfDist = actualYards < rawYards;
            }
            game.ballOn = "away".equals(offSide)
                    ? Math.min(game.fieldLength - 1, game.ballOn + actualYards)
                    : Math.max(1, game.ballOn - actualYards);

            if (pen.autoFirstDown || actualYards >= game.yardsToGo) {
                game.down = 1;
                game.yardsToGo = GameState.computeDefaultYardsToGo(lvl, game.ballOn, offSide);
            } else {
                game.yardsToGo = Math.max(1, game.yardsToGo - actualYards);
            }
        }

        String note = actualYards + " yds" + (halfDist ? ", Half-Dist" : "")
                + (pen.lossOfDown ? ", Loss of Down" : (pen.autoFirstDown ? ", Auto 1st" : ""));
        game.plays.add(0, new GameState.PlayEntry(
                game.getPeriodShortLabel(game.period),
                GameState.formatClock(game.clockSeconds),
                penSide, penTeam, 0,
                "🚩 " + pen.name + " (" + note + ")",
                selectedPlayerTag, game.awayScore, game.homeScore));

        dbHelper.saveActiveDraft(game);
        renderAllChromeAndContent();
    }

    // =========================================================================
    // NATIVE UI WIDGET HELPERS & SHARE INTENT
    // =========================================================================
    private void shareGameRecapNative() {
        shareTextViaAndroidSheet(game.buildRecapText());
    }

    private void shareTextViaAndroidSheet(String text) {
        try {
            Intent send = new Intent(Intent.ACTION_SEND);
            send.setType("text/plain");
            send.putExtra(Intent.EXTRA_SUBJECT, game.title + " — Sideline Family Recap");
            send.putExtra(Intent.EXTRA_TEXT, text);
            startActivity(Intent.createChooser(send, "Share Family Football Scoreboard"));
        } catch (Throwable e) {
            toast("Unable to open Share sheet");
        }
    }

    private LinearLayout makeGlassCard(int bgColor) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(19), dp(18), dp(19), dp(18));
        card.setBackground(UiTheme.roundedShape(this, bgColor, 28f, theme.glassRimStroke, 1f));
        return card;
    }

    private TextView makePillButton(String text, int bg, int fg, View.OnClickListener onClick) {
        TextView tv = makeText(text, 12.5f, fg, true);
        tv.setGravity(Gravity.CENTER);
        tv.setMinHeight(dp(44));
        tv.setPadding(dp(16), dp(9), dp(16), dp(9));
        tv.setBackground(UiTheme.roundedShape(this, bg, 999f, theme.glassRimStroke, 1f));
        tv.setOnClickListener(onClick);
        UiTheme.attachSpringPress(tv);
        return tv;
    }

    private TextView makeBugChip(String text, int bg, int fg, View.OnClickListener onClick) {
        TextView tv = makeText(text, 11.5f, fg, true);
        tv.setGravity(Gravity.CENTER);
        tv.setMinHeight(dp(34));
        tv.setPadding(dp(12), dp(6), dp(12), dp(6));
        tv.setBackground(UiTheme.roundedShape(this, bg, 999f, 0x22FFFFFF, 1f));
        tv.setOnClickListener(onClick);
        UiTheme.attachSpringPress(tv);
        return tv;
    }

    private EditText makeInput(String hint) {
        EditText et = new EditText(this);
        et.setHint(hint);
        et.setHintTextColor(UiTheme.withAlpha(theme.textSecondary, 165));
        et.setTextColor(theme.textPrimary);
        et.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        et.setSingleLine(true);
        et.setMinHeight(dp(44));
        et.setPadding(dp(14), dp(9), dp(14), dp(9));
        et.setBackground(UiTheme.roundedShape(this, theme.surfaceBg, 16f, theme.glassRimStroke, 1f));
        return et;
    }

    private TextView makeText(String str, float sp, int color, boolean bold) {
        TextView tv = new TextView(this);
        tv.setText(str);
        tv.setTextColor(color);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        if (bold) {
            tv.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        }
        return tv;
    }

    private View spaceV(int dpHeight) {
        View v = new View(this);
        v.setLayoutParams(new LinearLayout.LayoutParams(1, dp(dpHeight)));
        return v;
    }

    private View spaceH(int dpWidth) {
        View v = new View(this);
        v.setLayoutParams(new LinearLayout.LayoutParams(dp(dpWidth), 1));
        return v;
    }

    private int dp(float val) {
        return UiTheme.dp(this, val);
    }

    private static int parseSafeInt(String raw, int fallback, int min, int max) {
        try {
            int v = Integer.parseInt(raw.trim());
            return Math.min(max, Math.max(min, v));
        } catch (Exception e) {
            return fallback;
        }
    }

    private void toast(String msg) {
        showFloatingSnackbar(msg, !undoStack.isEmpty() && msg != null && !msg.contains("Undid"));
    }

    private void showFloatingSnackbar(String msg, boolean offerUndo) {
        if (msg == null || msg.trim().isEmpty()) return;
        if (rootFrame == null || isFinishing()) {
            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
            return;
        }
        if (activeSnackbarView != null && activeSnackbarView.getParent() == rootFrame) {
            rootFrame.removeView(activeSnackbarView);
            activeSnackbarView = null;
        }

        final LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(16), dp(11), dp(12), dp(11));
        int snackBg = UiTheme.withAlpha(
                UiTheme.blendColors(0xFF101720, theme != null ? theme.activeTeamColor : 0xFFC44D21, 0.18f),
                244);
        int snackRim = UiTheme.withAlpha(
                theme != null ? theme.primary : 0xFFFCC934, 150);
        bar.setBackground(UiTheme.roundedShape(this, snackBg, 22f, snackRim, 1.3f));
        if (Build.VERSION.SDK_INT >= 21) {
            bar.setElevation(dp(16));
        }

        TextView tv = makeText(msg, 12.5f, 0xFFF5F8F4, true);
        tv.setMaxLines(2);
        tv.setEllipsize(TextUtils.TruncateAt.END);
        bar.addView(tv, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        if (offerUndo && !undoStack.isEmpty()) {
            TextView undoChip = makeText("UNDO", 11.5f, GOLD_BANNER_FG, true);
            ProStudioUi.applyMicroLabel(undoChip);
            undoChip.setPadding(dp(12), dp(6), dp(12), dp(6));
            undoChip.setBackground(UiTheme.roundedShape(this, GOLD_BANNER_BG, 999f, 0, 0f));
            LinearLayout.LayoutParams ulp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            ulp.leftMargin = dp(10);
            undoChip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (bar.getParent() == rootFrame) {
                        rootFrame.removeView(bar);
                    }
                    if (activeSnackbarView == bar) activeSnackbarView = null;
                    undoLastPlay();
                    showFloatingSnackbar("Undid last play", false);
                }
            });
            UiTheme.attachSpringPress(undoChip);
            bar.addView(undoChip, ulp);
        }

        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        int dockBottomMargin = dp(16);
        if (bottomDock != null && bottomDock.getLayoutParams() instanceof FrameLayout.LayoutParams) {
            dockBottomMargin = ((FrameLayout.LayoutParams) bottomDock.getLayoutParams()).bottomMargin;
        }
        lp.setMargins(dp(18), 0, dp(18), dockBottomMargin + dp(70));
        rootFrame.addView(bar, lp);
        activeSnackbarView = bar;

        bar.setAlpha(0f);
        bar.setTranslationY(dp(20));
        bar.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(210L)
                .start();

        bar.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (activeSnackbarView == bar && bar.getParent() == rootFrame) {
                    bar.animate()
                            .alpha(0f)
                            .translationY(dp(16))
                            .setDuration(190L)
                            .withEndAction(new Runnable() {
                                @Override
                                public void run() {
                                    if (bar.getParent() == rootFrame) {
                                        rootFrame.removeView(bar);
                                    }
                                    if (activeSnackbarView == bar) {
                                        activeSnackbarView = null;
                                    }
                                }
                            })
                            .start();
                }
            }
        }, 2850L);
    }

    // =========================================================================
    // GITHUB RELEASES OTA AUTO-UPDATER (GEIST COMMAND CENTER PARITY)
    // =========================================================================
    private String getSavedUpdateRepoSlug() {
        String raw = (prefs != null) ? prefs.getString(KEY_UPDATE_REPO, "") : "";
        if (raw == null || raw.trim().isEmpty()) {
            return AppUpdater.DEFAULT_REPO;
        }
        return raw.trim();
    }

    private void saveUpdateRepoSlug(String slug) {
        if (prefs == null || slug == null) return;
        String clean = AppUpdater.normalizeRepoSlug(slug);
        if (!clean.isEmpty()) {
            prefs.edit().putString(KEY_UPDATE_REPO, clean).apply();
        }
    }

    private String getInstalledVersionName() {
        try {
            PackageInfo pi = getPackageManager().getPackageInfo(getPackageName(), 0);
            if (pi != null && pi.versionName != null && !pi.versionName.isEmpty()) {
                return pi.versionName;
            }
        } catch (Throwable ignored) {
        }
        return "3.1.0";
    }

    @SuppressWarnings("deprecation")
    private long getInstalledVersionCode() {
        try {
            PackageInfo pi = getPackageManager().getPackageInfo(getPackageName(), 0);
            if (pi != null) {
                if (Build.VERSION.SDK_INT >= 28) {
                    return pi.getLongVersionCode();
                }
                return pi.versionCode;
            }
        } catch (Throwable ignored) {
        }
        return 6L;
    }

    private void notifyOtaUiChanged() {
        if (isFinishing()) return;
        renderTopAppBar();
        if (activeOtaSheetRefresher != null) {
            activeOtaSheetRefresher.run();
        }
    }

    private void checkForAppUpdate(String repoSlug, final boolean silent) {
        if (otaChecking || appUpdater == null) return;
        final String cleanSlug = AppUpdater.normalizeRepoSlug(
                (repoSlug == null || repoSlug.trim().isEmpty())
                        ? getSavedUpdateRepoSlug()
                        : repoSlug);
        if (!cleanSlug.isEmpty()) {
            saveUpdateRepoSlug(cleanSlug);
        }

        otaChecking = true;
        otaStatusMessage = silent ? "" : "Checking GitHub Releases...";
        notifyOtaUiChanged();

        final String currentVer = getInstalledVersionName();
        appUpdater.checkLatestRelease(cleanSlug, currentVer, new AppUpdater.CheckCallback() {
            @Override
            public void onSuccess(AppUpdater.ReleaseUpdateInfo info) {
                otaChecking = false;
                latestUpdateInfo = info;
                String msg = info.isNewer
                        ? ("Update " + info.tagName + " is ready to install!")
                        : ("You're on the latest version (v" + currentVer + ").");
                otaStatusMessage = (silent && !info.isNewer) ? "" : msg;
                notifyOtaUiChanged();
            }

            @Override
            public void onError(String message) {
                otaChecking = false;
                otaStatusMessage = silent ? "" : message;
                notifyOtaUiChanged();
            }
        });
    }

    private void downloadAndInstallUpdate(String downloadUrl) {
        if (otaDownloading || appUpdater == null) return;
        otaDownloading = true;
        otaDownloadProgress = 0;
        otaStatusMessage = "Downloading signed Pixel update APK...";
        notifyOtaUiChanged();

        appUpdater.downloadApkToCache(this, downloadUrl, new AppUpdater.DownloadCallback() {
            @Override
            public void onProgress(int percent) {
                otaDownloadProgress = percent;
                if (activeOtaSheetRefresher != null && !isFinishing()) {
                    activeOtaSheetRefresher.run();
                }
            }

            @Override
            public void onSuccess(File apkFile) {
                otaDownloading = false;
                otaDownloadProgress = 100;
                boolean launched = AppUpdater.promptInstallApk(MainActivity.this, apkFile);
                if (launched) {
                    pendingInstallApkFile = null;
                    otaStatusMessage = "Opening Android installer...";
                } else {
                    pendingInstallApkFile = apkFile;
                    otaStatusMessage =
                            "Enable 'Allow from this source' for Sideline Family, then tap Back to finish installing.";
                }
                notifyOtaUiChanged();
            }

            @Override
            public void onError(String message) {
                otaDownloading = false;
                otaStatusMessage = message;
                notifyOtaUiChanged();
            }
        });
    }

    private void showOtaUpdateSheet() {
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);

        final Dialog dlg = createAndroid18BottomSheet(body);

        body.addView(makeText("OTA Auto-Update", 18.5f, theme.textPrimary, true));
        body.addView(spaceV(8));

        // Monospace installed version capsule (just like Geist Command Center)
        TextView installedBadge = makeText(
                "Installed: v" + getInstalledVersionName() + " (Build " + getInstalledVersionCode() + ")",
                12f, theme.onSecondaryContainer, true);
        installedBadge.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        installedBadge.setPadding(dp(12), dp(6), dp(12), dp(6));
        installedBadge.setBackground(UiTheme.roundedShape(
                this, theme.secondaryContainer, 999f, theme.glassRimStroke, 1f));
        LinearLayout.LayoutParams badgeLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        body.addView(installedBadge, badgeLp);

        body.addView(spaceV(10));
        body.addView(makeText(
                "Checks GitHub Releases automatically on launch and installs signed Pixel updates in-place while preserving your offline SQLite games & family rosters.",
                12.5f, theme.textSecondary, false));
        body.addView(spaceV(12));

        body.addView(makeText("GitHub Repo (owner/repo)", 11.5f, theme.textSecondary, true));
        body.addView(spaceV(4));
        final EditText etRepo = makeInput(AppUpdater.DEFAULT_REPO);
        etRepo.setText(getSavedUpdateRepoSlug());
        body.addView(etRepo);

        body.addView(spaceV(10));

        // Dynamic status container rebuilt cleanly whenever OTA state or progress ticks
        final LinearLayout dynamicBox = new LinearLayout(this);
        dynamicBox.setOrientation(LinearLayout.VERTICAL);
        body.addView(dynamicBox);

        body.addView(spaceV(12));

        // Bottom action buttons: Check Updates + Close
        LinearLayout actionRow = new LinearLayout(this);
        actionRow.setOrientation(LinearLayout.HORIZONTAL);

        final TextView btnCheck = makeText("Check Updates", 13.5f, theme.onPrimary, true);
        btnCheck.setGravity(Gravity.CENTER);
        btnCheck.setMinHeight(dp(44));
        btnCheck.setPadding(dp(16), dp(10), dp(16), dp(10));
        btnCheck.setBackground(UiTheme.roundedShape(this, theme.primary, 999f, 0, 0f));
        btnCheck.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (otaChecking || otaDownloading) return;
                String slug = etRepo.getText().toString().trim();
                saveUpdateRepoSlug(slug);
                checkForAppUpdate(slug, false);
            }
        });
        UiTheme.attachSpringPress(btnCheck);
        actionRow.addView(btnCheck, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        actionRow.addView(spaceH(8));

        TextView btnClose = makeText("Close", 13.5f, theme.textPrimary, true);
        btnClose.setGravity(Gravity.CENTER);
        btnClose.setMinHeight(dp(44));
        btnClose.setPadding(dp(18), dp(10), dp(18), dp(10));
        btnClose.setBackground(UiTheme.roundedShape(
                this, theme.glassTileBg, 999f, theme.glassRimStroke, 1f));
        btnClose.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                saveUpdateRepoSlug(etRepo.getText().toString().trim());
                dlg.dismiss();
            }
        });
        UiTheme.attachSpringPress(btnClose);
        actionRow.addView(btnClose);

        body.addView(actionRow);

        final Runnable refreshSheet = new Runnable() {
            @Override
            public void run() {
                dynamicBox.removeAllViews();
                btnCheck.setText(otaChecking ? "Checking..." : "Check Updates");
                btnCheck.setAlpha((otaChecking || otaDownloading) ? 0.55f : 1.0f);

                if (otaStatusMessage != null && !otaStatusMessage.isEmpty()) {
                    TextView statusCard = makeText(otaStatusMessage, 12.5f, theme.textPrimary, false);
                    statusCard.setPadding(dp(12), dp(10), dp(12), dp(10));
                    statusCard.setBackground(UiTheme.roundedShape(
                            MainActivity.this, theme.glassTileBg, 16f, theme.glassRimStroke, 1f));
                    dynamicBox.addView(statusCard);
                    dynamicBox.addView(spaceV(8));
                }

                if (otaDownloading) {
                    android.widget.ProgressBar bar = new android.widget.ProgressBar(
                            MainActivity.this, null, android.R.attr.progressBarStyleHorizontal);
                    bar.setMax(100);
                    bar.setProgress(otaDownloadProgress);
                    dynamicBox.addView(bar, new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT, dp(12)));
                    dynamicBox.addView(spaceV(4));
                    dynamicBox.addView(makeText(
                            otaDownloadProgress + "% downloaded",
                            11.5f, theme.textSecondary, true));
                    dynamicBox.addView(spaceV(8));
                }

                final AppUpdater.ReleaseUpdateInfo latest = latestUpdateInfo;
                if (latest != null && latest.releaseNotes != null && !latest.releaseNotes.isEmpty()
                        && latest.isNewer) {
                    TextView notesTv = makeText(
                            "Release Notes (" + latest.tagName + "):\n" + latest.releaseNotes,
                            11.5f, theme.textSecondary, false);
                    notesTv.setPadding(dp(12), dp(9), dp(12), dp(9));
                    notesTv.setBackground(UiTheme.roundedShape(
                            MainActivity.this, theme.surfaceBg, 14f, theme.glassRimStroke, 1f));
                    dynamicBox.addView(notesTv);
                    dynamicBox.addView(spaceV(10));
                }

                if (latest != null && latest.isNewer
                        && latest.apkDownloadUrl != null && !latest.apkDownloadUrl.isEmpty()) {
                    TextView btnInstall = makeText(
                            otaDownloading
                                    ? ("Downloading " + latest.tagName + "...")
                                    : ("⬇  Download & Install " + latest.tagName),
                            14f, GOLD_BANNER_FG, true);
                    btnInstall.setGravity(Gravity.CENTER);
                    btnInstall.setMinHeight(dp(46));
                    btnInstall.setPadding(dp(16), dp(11), dp(16), dp(11));
                    btnInstall.setBackground(UiTheme.roundedShape(
                            MainActivity.this, GOLD_BANNER_BG, 999f, 0x3314221B, 1f));
                    btnInstall.setAlpha(otaDownloading ? 0.6f : 1.0f);
                    btnInstall.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            if (!otaDownloading) {
                                downloadAndInstallUpdate(latest.apkDownloadUrl);
                            }
                        }
                    });
                    UiTheme.attachSpringPress(btnInstall);
                    dynamicBox.addView(btnInstall);
                } else if (pendingInstallApkFile != null && pendingInstallApkFile.isFile()) {
                    TextView btnResume = makeText(
                            "Finish Installing Downloaded Update",
                            13.5f, GOLD_BANNER_FG, true);
                    btnResume.setGravity(Gravity.CENTER);
                    btnResume.setMinHeight(dp(44));
                    btnResume.setPadding(dp(16), dp(10), dp(16), dp(10));
                    btnResume.setBackground(UiTheme.roundedShape(
                            MainActivity.this, GOLD_BANNER_BG, 999f, 0x3314221B, 1f));
                    btnResume.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            if (pendingInstallApkFile != null) {
                                AppUpdater.promptInstallApk(MainActivity.this, pendingInstallApkFile);
                            }
                        }
                    });
                    UiTheme.attachSpringPress(btnResume);
                    dynamicBox.addView(btnResume);
                }
            }
        };

        activeOtaSheetRefresher = refreshSheet;
        dlg.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() {
            @Override
            public void onDismiss(android.content.DialogInterface dialog) {
                if (activeOtaSheetRefresher == refreshSheet) {
                    activeOtaSheetRefresher = null;
                }
            }
        });

        refreshSheet.run();
        if (latestUpdateInfo == null && !otaChecking) {
            checkForAppUpdate(etRepo.getText().toString().trim(), false);
        }
        dlg.show();
    }

    // =========================================================================
    // OFFICIAL BERKS AREA YOUTH FOOTBALL LEAGUE (BAYFL) YOUTH HUB & 2027 EDITOR
    // =========================================================================
    private BayflLeagueManager.BayflDivisionMeta findBayflDivisionMeta(String levelId) {
        for (BayflLeagueManager.BayflDivisionMeta m : BayflLeagueManager.DIVISIONS) {
            if (m.levelId.equals(levelId)) return m;
        }
        return null;
    }

    private void showBayflYouthHubSheet() {
        final LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);

        final int[] activeSubTab = {0}; // 0 = 7 Divisions, 1 = 12 Organizations, 2 = Bylaws, 3 = 2027 Editor
        final String[] orgFilter = {"all"};
        final Dialog dlg = createAndroid18BottomSheet(body);

        final Runnable[] renderHub = new Runnable[1];
        renderHub[0] = new Runnable() {
            @Override
            public void run() {
                body.removeAllViews();
                final String seasonYear = BayflLeagueManager.getSeasonYear(MainActivity.this);
                final String customNotes = BayflLeagueManager.getCustomSeasonNotes(MainActivity.this);
                final boolean playoffOt = BayflLeagueManager.isPlayoffOvertimeEnabled(MainActivity.this);
                final List<BayflLeagueManager.BayflClub> allClubs = BayflLeagueManager.loadClubs(MainActivity.this);

                LinearLayout titleRow = new LinearLayout(MainActivity.this);
                titleRow.setOrientation(LinearLayout.HORIZONTAL);
                titleRow.setGravity(Gravity.CENTER_VERTICAL);
                titleRow.addView(makeText("🏈 BAYFL Youth Hub (" + seasonYear + ")", 18f, theme.textPrimary, true),
                        new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                titleRow.addView(makeTopChip("Close", theme.glassTileBg, theme.textSecondary, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        dlg.dismiss();
                    }
                }));
                body.addView(titleRow);
                body.addView(spaceV(4));
                body.addView(makeText(
                        "Berks Area Youth Football League • Separated 7 Official Divisions & 12 Member Organizations",
                        11.5f, theme.textSecondary, false));
                body.addView(spaceV(10));

                // 4-Mode De-Cluttered Sub-Tab Switcher
                HorizontalScrollView tabScroll = new HorizontalScrollView(MainActivity.this);
                tabScroll.setHorizontalScrollBarEnabled(false);
                LinearLayout tabRow = new LinearLayout(MainActivity.this);
                tabRow.setOrientation(LinearLayout.HORIZONTAL);

                final String[] tabLabels = {
                    "7 Divisions",
                    "12 Organizations",
                    "Bylaws (" + seasonYear + ")",
                    "2027 Season Editor"
                };
                for (int idx = 0; idx < tabLabels.length; idx++) {
                    final int tIdx = idx;
                    boolean sel = activeSubTab[0] == tIdx;
                    tabRow.addView(makeTopChip(
                            tabLabels[idx],
                            sel ? theme.primary : theme.glassTileBg,
                            sel ? theme.onPrimary : theme.textPrimary,
                            new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    activeSubTab[0] = tIdx;
                                    soundEngine.triggerTick();
                                    renderHub[0].run();
                                }
                            }));
                    if (idx < tabLabels.length - 1) tabRow.addView(spaceH(6));
                }
                tabScroll.addView(tabRow);
                body.addView(tabScroll);
                body.addView(spaceV(12));

                if (activeSubTab[0] == 0) {
                    // --- TAB 0: 7 OFFICIAL BAYFL DIVISIONS ONLY ---
                    LinearLayout otCard = makeGlassCard(theme.glassTileBg);
                    otCard.addView(makeText("Regular Season vs Playoff Overtime Rule", 13f, theme.textPrimary, true));
                    otCard.addView(spaceV(2));
                    otCard.addView(makeText(
                            "BAYFL Rules Sec. 11: Regular-season ties stand (+1 standings pt). PIAA 10-Yd Overtime is used ONLY in Playoffs & Championships.",
                            11f, theme.textSecondary, false));
                    otCard.addView(spaceV(7));
                    otCard.addView(makePillButton(
                            playoffOt ? "🏆 Playoffs / Championship Mode (PIAA OT ON)" : "📅 Regular Season Mode (Ties Stand)",
                            playoffOt ? GOLD_BANNER_BG : theme.secondaryContainer,
                            playoffOt ? GOLD_BANNER_FG : theme.onSecondaryContainer,
                            new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    BayflLeagueManager.setPlayoffOvertimeEnabled(MainActivity.this, !playoffOt);
                                    soundEngine.triggerTick();
                                    renderHub[0].run();
                                    renderCurrentTab();
                                }
                            }));
                    body.addView(otCard);
                    body.addView(spaceV(12));

                    for (final BayflLeagueManager.BayflDivisionMeta div : BayflLeagueManager.DIVISIONS) {
                        boolean activeDiv = div.levelId.equals(game.levelId);
                        LinearLayout dCard = makeGlassCard(activeDiv ? theme.secondaryContainer : theme.glassTileBg);
                        int titleCol = activeDiv ? theme.onSecondaryContainer : theme.textPrimary;
                        int subCol = activeDiv ? theme.onSecondaryContainer : theme.textSecondary;

                        LinearLayout dTop = new LinearLayout(MainActivity.this);
                        dTop.setOrientation(LinearLayout.HORIZONTAL);
                        dTop.setGravity(Gravity.CENTER_VERTICAL);
                        dTop.addView(makeText(div.title + "  [" + div.badge + "]", 13.5f, titleCol, true),
                                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        dTop.addView(makeTopChip(
                                activeDiv ? "✓ Active" : "Use Division",
                                activeDiv ? theme.primary : theme.primaryContainer,
                                activeDiv ? theme.onPrimary : theme.onPrimaryContainer,
                                new View.OnClickListener() {
                                    @Override
                                    public void onClick(View v) {
                                        switchFootballLevel(div.levelId);
                                        toast("Loaded " + div.title + " rules & clocks!");
                                        renderHub[0].run();
                                    }
                                }));
                        dCard.addView(dTop);
                        dCard.addView(spaceV(4));
                        dCard.addView(makeText("• " + div.ageCutoff, 11f, subCol, false));
                        dCard.addView(makeText("• " + div.scheduleSlot, 11f, subCol, false));
                        dCard.addView(makeText("• " + div.coachesAndBlitz, 11f, subCol, false));
                        dCard.addView(makeText("• " + div.ballAndPunt, 11f, subCol, false));
                        body.addView(dCard);
                        body.addView(spaceV(9));
                    }

                    body.addView(makePillButton(
                            "Browse All 12 Member Organizations →",
                            theme.secondaryContainer,
                            theme.onSecondaryContainer,
                            new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    activeSubTab[0] = 1;
                                    soundEngine.triggerTick();
                                    renderHub[0].run();
                                }
                            }));

                } else if (activeSubTab[0] == 1) {
                    // --- TAB 1: 12 BAYFL MEMBER ORGANIZATIONS (EACH IN ITS OWN SECTION) ---
                    HorizontalScrollView orgFltScroll = new HorizontalScrollView(MainActivity.this);
                    orgFltScroll.setHorizontalScrollBarEnabled(false);
                    LinearLayout orgFltRow = new LinearLayout(MainActivity.this);
                    orgFltRow.setOrientation(LinearLayout.HORIZONTAL);

                    final String[][] tierFilters = {
                        {"all", "All Organizations"},
                        {"charter", "★ Charter Orgs (2× Vote)"},
                        {"member", "School-District Orgs"}
                    };
                    for (final String[] tf : tierFilters) {
                        boolean sel = tf[0].equals(orgFilter[0]);
                        orgFltRow.addView(makeTopChip(
                                tf[1],
                                sel ? GOLD_BANNER_BG : theme.glassTileBg,
                                sel ? GOLD_BANNER_FG : theme.textPrimary,
                                new View.OnClickListener() {
                                    @Override
                                    public void onClick(View v) {
                                        orgFilter[0] = tf[0];
                                        soundEngine.triggerTick();
                                        renderHub[0].run();
                                    }
                                }));
                        orgFltRow.addView(spaceH(6));
                    }
                    for (final BayflLeagueManager.BayflClub cChip : allClubs) {
                        if (!cChip.active) continue;
                        final String cKey = "org:" + cChip.id;
                        boolean sel = cKey.equals(orgFilter[0]);
                        orgFltRow.addView(makeTopChip(
                                cChip.organization,
                                sel ? GOLD_BANNER_BG : theme.glassTileBg,
                                sel ? GOLD_BANNER_FG : theme.textPrimary,
                                new View.OnClickListener() {
                                    @Override
                                    public void onClick(View v) {
                                        orgFilter[0] = cKey;
                                        soundEngine.triggerTick();
                                        renderHub[0].run();
                                    }
                                }));
                        orgFltRow.addView(spaceH(6));
                    }
                    orgFltScroll.addView(orgFltRow);
                    body.addView(orgFltScroll);
                    body.addView(spaceV(12));

                    for (final BayflLeagueManager.BayflClub club : allClubs) {
                        if (!club.active) continue;
                        if ("charter".equals(orgFilter[0]) && !club.charterMember) continue;
                        if ("member".equals(orgFilter[0]) && club.charterMember) continue;
                        if (orgFilter[0].startsWith("org:")
                                && !("org:" + club.id).equals(orgFilter[0])) continue;

                        int clubColor = GameState.safeParseColor(club.primaryHex, 0xFF1B5E3A);
                        LinearLayout cCard = new LinearLayout(MainActivity.this);
                        cCard.setOrientation(LinearLayout.VERTICAL);
                        cCard.setPadding(dp(15), dp(14), dp(15), dp(14));
                        cCard.setBackground(UiTheme.roundedShape(
                                MainActivity.this,
                                theme.glassCardBg,
                                22f,
                                clubColor,
                                1.6f));

                        LinearLayout head = new LinearLayout(MainActivity.this);
                        head.setOrientation(LinearLayout.HORIZONTAL);
                        head.setGravity(Gravity.CENTER_VERTICAL);

                        View swatch = new View(MainActivity.this);
                        swatch.setBackground(UiTheme.roundedShape(
                                MainActivity.this, clubColor, 999f, 0x88FFFFFF, 1.5f));
                        LinearLayout.LayoutParams swLp = new LinearLayout.LayoutParams(dp(20), dp(20));
                        swLp.rightMargin = dp(10);
                        head.addView(swatch, swLp);

                        LinearLayout titleCol = new LinearLayout(MainActivity.this);
                        titleCol.setOrientation(LinearLayout.VERTICAL);
                        titleCol.addView(makeText(
                                club.organization.toUpperCase(Locale.US) + " • " + club.mascot,
                                14.5f,
                                theme.textPrimary,
                                true));
                        titleCol.addView(makeText(
                                club.territory,
                                11.5f,
                                theme.textSecondary,
                                false));
                        head.addView(titleCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                        TextView tierPill = makeText(
                                club.charterMember ? "★ CHARTER" : "MEMBER ORG",
                                9.5f,
                                club.charterMember ? GOLD_BANNER_BG : theme.textSecondary,
                                true);
                        ProStudioUi.applyMicroLabel(tierPill);
                        head.addView(tierPill);
                        cCard.addView(head);
                        cCard.addView(spaceV(8));
                        cCard.addView(makeText("Uniforms: " + club.uniformSpec, 11.5f, theme.textSecondary, false));
                        cCard.addView(spaceV(10));

                        LinearLayout pickRow = new LinearLayout(MainActivity.this);
                        pickRow.setOrientation(LinearLayout.HORIZONTAL);
                        pickRow.addView(makeTopChip(
                                club.displayName().equals(game.awayName) ? "✓ Away Team" : "Set Away",
                                club.displayName().equals(game.awayName) ? theme.primary : theme.secondaryContainer,
                                club.displayName().equals(game.awayName) ? theme.onPrimary : theme.onSecondaryContainer,
                                new View.OnClickListener() {
                                    @Override
                                    public void onClick(View v) {
                                        pushUndo();
                                        game.awayName = club.displayName();
                                        game.awayColorHex = club.primaryHex;
                                        game.awayLogoUrl = "";
                                        if (!BayflLeagueManager.isBayflLevel(game.levelId)) {
                                            switchFootballLevel("bayfl_mighty_varsity");
                                        }
                                        game.title = game.awayName + " @ " + game.homeName + " (" + seasonYear + " BAYFL)";
                                        soundEngine.triggerTick();
                                        dbHelper.saveActiveDraft(game);
                                        toast("Away set to " + club.displayName());
                                        renderAllChromeAndContent();
                                        renderHub[0].run();
                                    }
                                }));
                        pickRow.addView(spaceH(8));
                        pickRow.addView(makeTopChip(
                                club.displayName().equals(game.homeName) ? "✓ Home Team" : "Set Home",
                                club.displayName().equals(game.homeName) ? theme.primary : theme.primaryContainer,
                                club.displayName().equals(game.homeName) ? theme.onPrimary : theme.onPrimaryContainer,
                                new View.OnClickListener() {
                                    @Override
                                    public void onClick(View v) {
                                        pushUndo();
                                        game.homeName = club.displayName();
                                        game.homeColorHex = club.primaryHex;
                                        game.homeLogoUrl = "";
                                        if (!BayflLeagueManager.isBayflLevel(game.levelId)) {
                                            switchFootballLevel("bayfl_mighty_varsity");
                                        }
                                        game.title = game.awayName + " @ " + game.homeName + " (" + seasonYear + " BAYFL)";
                                        soundEngine.triggerTick();
                                        dbHelper.saveActiveDraft(game);
                                        toast("Home set to " + club.displayName());
                                        renderAllChromeAndContent();
                                        renderHub[0].run();
                                    }
                                }));
                        cCard.addView(pickRow);
                        body.addView(cCard);
                        body.addView(spaceV(12));
                    }

                } else if (activeSubTab[0] == 2) {
                    // --- TAB 1: OFFICIAL 2026 BYLAWS & CUSTOM 2027 NOTES ---
                    if (!customNotes.isEmpty()) {
                        LinearLayout customCard = makeGlassCard(theme.secondaryContainer);
                        customCard.addView(makeText(
                                "📌 Custom " + seasonYear + " BAYFL Season Amendments",
                                13.5f, theme.onSecondaryContainer, true));
                        customCard.addView(spaceV(4));
                        customCard.addView(makeText(customNotes, 12f, theme.onSecondaryContainer, false));
                        body.addView(customCard);
                        body.addView(spaceV(8));
                    }

                    body.addView(makeText(
                            "Official 2026 BAYFL Bylaws & Rules Digest (Rev. 7/10/2026)",
                            14f, theme.textPrimary, true));
                    body.addView(spaceV(6));
                    for (String bullet : BayflLeagueManager.BYLAWS_2026_SUMMARY) {
                        LinearLayout bCard = makeGlassCard(theme.glassTileBg);
                        bCard.addView(makeText("• " + bullet, 12f, theme.textPrimary, false));
                        body.addView(bCard);
                        body.addView(spaceV(6));
                    }

                } else {
                    // --- TAB 2: 2026 -> 2027 SEASON & MEMBER CLUB EDITOR ---
                    LinearLayout yrCard = makeGlassCard(theme.glassTileBg);
                    yrCard.addView(makeText("Season Year & 2027 Bylaws Amendment Notes", 14f, theme.textPrimary, true));
                    yrCard.addView(spaceV(3));
                    yrCard.addView(makeText(
                            "Loaded with official 2026 BAYFL Bylaws. When 2027 bylaws are approved, switch to 2027 and record any rule or member updates right here on your Pixel.",
                            11.5f, theme.textSecondary, false));
                    yrCard.addView(spaceV(8));

                    final EditText etYear = makeInput("Season Year (e.g. 2026 or 2027)");
                    etYear.setInputType(InputType.TYPE_CLASS_NUMBER);
                    etYear.setText(seasonYear);

                    LinearLayout yrQuick = new LinearLayout(MainActivity.this);
                    yrQuick.setOrientation(LinearLayout.HORIZONTAL);
                    yrQuick.addView(makeTopChip("2026 Official",
                            "2026".equals(seasonYear) ? theme.primary : theme.secondaryContainer,
                            "2026".equals(seasonYear) ? theme.onPrimary : theme.onSecondaryContainer,
                            new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    etYear.setText("2026");
                                }
                            }));
                    yrQuick.addView(spaceH(6));
                    yrQuick.addView(makeTopChip("Switch to 2027",
                            "2027".equals(seasonYear) ? theme.primary : GOLD_BANNER_BG,
                            "2027".equals(seasonYear) ? theme.onPrimary : GOLD_BANNER_FG,
                            new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    etYear.setText("2027");
                                }
                            }));
                    yrCard.addView(yrQuick);
                    yrCard.addView(spaceV(6));
                    yrCard.addView(etYear);
                    yrCard.addView(spaceV(6));

                    final EditText etNotes = makeInput("2027 Bylaws updates / rule changes (e.g. new age cutoff, new club, clock change)...");
                    etNotes.setSingleLine(false);
                    etNotes.setMinLines(2);
                    etNotes.setText(customNotes);
                    yrCard.addView(etNotes);
                    yrCard.addView(spaceV(8));

                    yrCard.addView(makePillButton("Save Season Year & Notes", theme.primary, theme.onPrimary,
                            new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    String newYr = etYear.getText().toString().trim();
                                    if (newYr.isEmpty()) newYr = "2027";
                                    BayflLeagueManager.setSeasonYear(MainActivity.this, newYr);
                                    BayflLeagueManager.setCustomSeasonNotes(
                                            MainActivity.this, etNotes.getText().toString());
                                    soundEngine.triggerTick();
                                    toast("Saved BAYFL Season " + newYr + " settings!");
                                    renderCurrentTab();
                                    renderHub[0].run();
                                }
                            }));
                    body.addView(yrCard);
                    body.addView(spaceV(10));

                    // Add New BAYFL Club Card
                    LinearLayout addClubCard = makeGlassCard(theme.glassTileBg);
                    addClubCard.addView(makeText("Add New BAYFL Organization (2027+)", 13.5f, theme.textPrimary, true));
                    addClubCard.addView(spaceV(6));
                    final EditText etOrg = makeInput("Organization / Town (e.g. Exeter)");
                    final EditText etMascot = makeInput("Mascot (e.g. Eagles)");
                    final EditText etTerr = makeInput("School District / Territory");
                    final EditText etUnif = makeInput("Uniform Colors (Jersey / Pants / Helmet)");
                    final String[] pickedClubHex = {"#1D4ED8"};
                    final CheckBox cbCharter = new CheckBox(MainActivity.this);
                    cbCharter.setText("Charter Member (2× Board Vote)");
                    cbCharter.setTextColor(theme.textPrimary);

                    addClubCard.addView(etOrg);
                    addClubCard.addView(spaceV(5));
                    addClubCard.addView(etMascot);
                    addClubCard.addView(spaceV(5));
                    addClubCard.addView(etTerr);
                    addClubCard.addView(spaceV(5));
                    addClubCard.addView(etUnif);
                    addClubCard.addView(spaceV(6));
                    addClubCard.addView(buildColorSwatchPicker(pickedClubHex));
                    addClubCard.addView(spaceV(4));
                    addClubCard.addView(cbCharter);
                    addClubCard.addView(spaceV(6));
                    addClubCard.addView(makePillButton("+ Add Organization to BAYFL", theme.secondaryContainer, theme.onSecondaryContainer,
                            new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    String org = etOrg.getText().toString().trim();
                                    if (org.isEmpty()) {
                                        toast("Enter an organization name first.");
                                        return;
                                    }
                                    String masc = etMascot.getText().toString().trim();
                                    String terr = etTerr.getText().toString().trim();
                                    String unif = etUnif.getText().toString().trim();
                                    List<BayflLeagueManager.BayflClub> updated =
                                            new ArrayList<>(BayflLeagueManager.loadClubs(MainActivity.this));
                                    updated.add(new BayflLeagueManager.BayflClub(
                                            "custom_" + System.currentTimeMillis(),
                                            org,
                                            masc,
                                            terr.isEmpty() ? (org + " School District") : terr,
                                            unif.isEmpty() ? "Official Club Colors" : unif,
                                            pickedClubHex[0],
                                            cbCharter.isChecked(),
                                            true));
                                    BayflLeagueManager.saveClubs(MainActivity.this, updated);
                                    soundEngine.triggerTick();
                                    toast("Added " + org + (masc.isEmpty() ? "" : (" " + masc)) + " to BAYFL!");
                                    renderHub[0].run();
                                }
                            }));
                    body.addView(addClubCard);
                    body.addView(spaceV(10));

                    // Toggle Active / Inactive Member Clubs
                    body.addView(makeText("Manage BAYFL Member Lineup (" + allClubs.size() + " Clubs)",
                            13.5f, theme.textPrimary, true));
                    body.addView(spaceV(5));
                    for (int i = 0; i < allClubs.size(); i++) {
                        final int cIdx = i;
                        final BayflLeagueManager.BayflClub club = allClubs.get(i);
                        LinearLayout row = makeGlassCard(theme.glassTileBg);
                        row.setOrientation(LinearLayout.HORIZONTAL);
                        row.setGravity(Gravity.CENTER_VERTICAL);

                        TextView tvName = makeText(
                                (club.active ? "✓ " : "○ ") + club.displayName() + " (" + club.territory + ")",
                                12f, club.active ? theme.textPrimary : theme.textSecondary, club.active);
                        row.addView(tvName, new LinearLayout.LayoutParams(
                                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                        row.addView(makeTopChip(
                                club.active ? "Active" : "Inactive",
                                club.active ? theme.secondaryContainer : theme.errorContainer,
                                club.active ? theme.onSecondaryContainer : theme.onErrorContainer,
                                new View.OnClickListener() {
                                    @Override
                                    public void onClick(View v) {
                                        List<BayflLeagueManager.BayflClub> updated =
                                                new ArrayList<>(BayflLeagueManager.loadClubs(MainActivity.this));
                                        BayflLeagueManager.BayflClub cur = updated.get(cIdx);
                                        updated.set(cIdx, new BayflLeagueManager.BayflClub(
                                                cur.id, cur.organization, cur.mascot, cur.territory,
                                                cur.uniformSpec, cur.primaryHex, cur.charterMember, !cur.active));
                                        BayflLeagueManager.saveClubs(MainActivity.this, updated);
                                        soundEngine.triggerTick();
                                        renderHub[0].run();
                                    }
                                }));
                        body.addView(row);
                        body.addView(spaceV(5));
                    }

                    body.addView(spaceV(6));
                    body.addView(makePillButton(
                            "Reset to Official 2026 BAYFL Bylaws Defaults",
                            theme.errorContainer,
                            theme.onErrorContainer,
                            new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    BayflLeagueManager.resetTo2026Defaults(MainActivity.this);
                                    soundEngine.triggerTick();
                                    toast("Restored official 2026 BAYFL Bylaws & 12 Member Clubs.");
                                    renderCurrentTab();
                                    renderHub[0].run();
                                }
                            }));
                }
            }
        };

        renderHub[0].run();
        dlg.show();
    }

    // =========================================================================
    // v3.4.0 OVERACHIEVER SUITE: LOCK-SCREEN BUG, LIGHTNING/WEATHER, COIN TOSS,
    // BLEACHER QR CAST, 6-PLAY MPR/TWEENER, DRIVE CHART & QB WRISTBAND DESIGNER
    // =========================================================================
    private boolean applyingRemoteWatchState = false;

    private final Runnable watch4SyncPollTick = new Runnable() {
        @Override
        public void run() {
            if (safetyCastMgr == null || !safetyCastMgr.isWatchSyncEnabled() || isFinishing()) {
                return;
            }
            safetyCastMgr.pollWatchSyncOnceAsync(
                    new SidelineSafetyAndCastManager.WatchRemoteUpdateListener() {
                        @Override
                        public void onRemoteWatchState(
                                GameState remoteGame,
                                boolean remoteClockRunning,
                                String remoteSource,
                                int seq) {
                            if (remoteGame == null || isFinishing()) return;
                            int prevAway = game.awayScore;
                            int prevHome = game.homeScore;
                            long keepSqliteId = game.sqliteId;

                            applyingRemoteWatchState = true;
                            try {
                                remoteGame.sqliteId = keepSqliteId;
                                game = remoteGame;
                                scoringTargetSide = game.possession;
                                if (remoteClockRunning && !gameClockRunning && game.clockSeconds > 0
                                        && !"final".equals(game.status)) {
                                    toggleMainClock();
                                } else if (!remoteClockRunning && gameClockRunning) {
                                    toggleMainClock();
                                }
                                dbHelper.saveActiveDraft(game);

                                // If a score was recorded on the Pixel Watch 4, fire Phone PA & Bleacher Cast!
                                if (game.awayScore > prevAway || game.homeScore > prevHome) {
                                    boolean awayScored = game.awayScore > prevAway;
                                    int delta = awayScored
                                            ? (game.awayScore - prevAway)
                                            : (game.homeScore - prevHome);
                                    String team = awayScored ? game.awayName : game.homeName;
                                    soundEngine.playEvent(delta >= 6 ? "touchdown" : "score");
                                    if (paAnnouncer != null
                                            && paAnnouncer.getPaMode() != StadiumPaAnnouncer.MODE_OFF) {
                                        paAnnouncer.announcePlayEvent(
                                                game,
                                                awayScored ? "away" : "home",
                                                delta,
                                                delta >= 6 ? "Touchdown" : ("+" + delta + " Score"),
                                                "",
                                                delta >= 6);
                                    }
                                    toast("⌚ Pixel Watch 4: +" + delta + " " + team + "!");
                                }
                                renderAllChromeAndContent();
                            } finally {
                                applyingRemoteWatchState = false;
                            }
                        }
                    });
            clockHandler.postDelayed(this, 2200L);
        }
    };

    private boolean applyingRemoteCrewState = false;

    private final Runnable crewCoOpPollTick = new Runnable() {
        @Override
        public void run() {
            if (safetyCastMgr == null || !safetyCastMgr.isCrewCoOpEnabled() || isFinishing()) {
                return;
            }
            safetyCastMgr.pollCrewCoOpOnceAsync(
                    new SidelineSafetyAndCastManager.CrewRemoteUpdateListener() {
                        @Override
                        public void onRemoteCrewState(
                                GameState mergedGame,
                                boolean remoteClockRunning,
                                String lastRole,
                                String crewRosterLabel) {
                            if (mergedGame == null || isFinishing()) return;
                            int prevAway = game.awayScore;
                            int prevHome = game.homeScore;
                            long keepSqliteId = game.sqliteId;

                            applyingRemoteCrewState = true;
                            try {
                                mergedGame.sqliteId = keepSqliteId;
                                // If this phone is the dedicated Clock Operator and partner is Spotter,
                                // preserve our sub-second local gameClockSeconds while taking partner's plays/scores
                                String myRole = safetyCastMgr.getCrewRole();
                                if ("clock".equals(myRole) && "spotter".equals(lastRole) && gameClockRunning) {
                                    mergedGame.clockSeconds = game.clockSeconds;
                                }
                                game = mergedGame;
                                scoringTargetSide = game.possession;

                                if (!"spotter".equals(lastRole)) {
                                    if (remoteClockRunning && !gameClockRunning && game.clockSeconds > 0
                                            && !"final".equals(game.status)) {
                                        toggleMainClock();
                                    } else if (!remoteClockRunning && gameClockRunning) {
                                        toggleMainClock();
                                    }
                                }
                                dbHelper.saveActiveDraft(game);

                                if (game.awayScore > prevAway || game.homeScore > prevHome) {
                                    boolean awayScored = game.awayScore > prevAway;
                                    int delta = awayScored
                                            ? (game.awayScore - prevAway)
                                            : (game.homeScore - prevHome);
                                    String team = awayScored ? game.awayName : game.homeName;
                                    soundEngine.playEvent(delta >= 6 ? "td" : "whistle");
                                    toast("👥 Sideline Crew: +" + delta + " " + team + "!");
                                }
                                renderAllChromeAndContent();
                            } finally {
                                applyingRemoteCrewState = false;
                            }
                        }
                    });
            clockHandler.postDelayed(this, 2200L);
        }
    };

    private void syncLockScreenAndBleacherCast() {
        if (safetyCastMgr == null || game == null) return;
        SidelineHomeWidgetProvider.refreshAllWidgets(this, game);
        if (safetyCastMgr.isLockScreenScorebugEnabled()) {
            String extra = safetyCastMgr.isLightningDelayActive()
                    ? ("⚡ LIGHTNING " + GameState.formatClock(safetyCastMgr.getLightningRemainingSeconds()))
                    : "";
            LockScreenScorebugReceiver.publishOrUpdate(this, game, gameClockRunning, extra);
        }
        if (safetyCastMgr.isBleacherCastEnabled()) {
            safetyCastMgr.pushCastSnapshotAsync(game);
        }
        if (!applyingRemoteWatchState && safetyCastMgr.isWatchSyncEnabled()) {
            safetyCastMgr.pushWatchSyncStateAsync(game, gameClockRunning);
        }
        if (!applyingRemoteCrewState && safetyCastMgr.isCrewCoOpEnabled()) {
            safetyCastMgr.pushCrewCoOpStateAsync(game, gameClockRunning);
        }
    }

    private void toggleLockScreenScorebug() {
        if (safetyCastMgr == null) return;
        if (safetyCastMgr.isLockScreenScorebugEnabled()) {
            safetyCastMgr.setLockScreenScorebugEnabled(false);
            LockScreenScorebugReceiver.cancel(this);
            soundEngine.triggerTick();
            toast("Lock-Screen Scorebug turned off.");
            renderCurrentTab();
            return;
        }
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                        != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[] {Manifest.permission.POST_NOTIFICATIONS}, REQ_POST_NOTIF);
            return;
        }
        safetyCastMgr.setLockScreenScorebugEnabled(true);
        syncLockScreenAndBleacherCast();
        soundEngine.triggerTick();
        toast("🔒 Live Lock-Screen Scorebug pinned! Control clock & +6 TD right from your lock screen.");
        renderCurrentTab();
    }

    private void handleLockScreenNotificationAction(String action) {
        if (action == null) return;
        if (LockScreenScorebugReceiver.ACTION_TOGGLE_CLOCK.equals(action)) {
            toggleMainClock();
            syncLockScreenAndBleacherCast();
        } else if (LockScreenScorebugReceiver.ACTION_NEXT_DOWN.equals(action)) {
            pushUndo();
            FootballRulesEngine.LevelSpec lvl = FootballRulesEngine.getLevelById(game.levelId);
            if (game.down < 4) {
                game.down += 1;
                if (game.down == 3 && paAnnouncer != null && paAnnouncer.getPaMode() != StadiumPaAnnouncer.MODE_OFF) {
                    paAnnouncer.playThirdDownBell();
                }
            } else {
                String nextSide = "away".equals(game.possession) ? "home" : "away";
                applyBayflFlagTurnoverSpot(game.possession, nextSide, lvl);
            }
            resetPlayClockToLevelDefault(lvl);
            soundEngine.triggerTick();
            dbHelper.saveActiveDraft(game);
            syncLockScreenAndBleacherCast();
            renderAllChromeAndContent();
        } else if (LockScreenScorebugReceiver.ACTION_AWAY_TD.equals(action)
                || LockScreenScorebugReceiver.ACTION_HOME_TD.equals(action)) {
            String side = LockScreenScorebugReceiver.ACTION_AWAY_TD.equals(action) ? "away" : "home";
            FootballRulesEngine.LevelSpec lvl = FootballRulesEngine.getLevelById(game.levelId);
            int tdPts = resolveDivisionTouchdownPoints(lvl);
            scoringTargetSide = side;
            recordScoringOrHighlightPlay(side, tdPts, "Touchdown (Wrist / Lock-Screen)", true);
        } else if (LockScreenScorebugReceiver.ACTION_STOP_LOCKBUG.equals(action)) {
            safetyCastMgr.setLockScreenScorebugEnabled(false);
            LockScreenScorebugReceiver.cancel(this);
            renderCurrentTab();
        }
    }

    private void triggerLightningStrikeAlert() {
        if (safetyCastMgr == null) return;
        stopClocks();
        soundEngine.playEvent("horn");
        safetyCastMgr.recordLightningOrThunderStrike();
        appendSystemLogEntry(
                "⚡ PIAA/NFHS 30-Minute Lightning Delay Started (Safe Resume ≥ "
                        + safetyCastMgr.formatEarliestSafeResumeTime() + ")");
        dbHelper.saveActiveDraft(game);
        clockHandler.removeCallbacks(lightningUiTick);
        clockHandler.post(lightningUiTick);
        toast("⚡ 30:00 PIAA/NFHS Lightning Delay started! Clocks paused.");
        renderAllChromeAndContent();
    }

    private View buildDriveChartCard() {
        LinearLayout card = makeGlassCard(theme.glassCardBg);
        List<ProSidelineAnalyticsAndCards.DriveSummary> drives =
                ProSidelineAnalyticsAndCards.buildDriveChart(game);

        LinearLayout hdr = new LinearLayout(this);
        hdr.setOrientation(LinearLayout.HORIZONTAL);
        hdr.setGravity(Gravity.CENTER_VERTICAL);
        hdr.addView(makeText("Visual Drive Chart (" + drives.size() + " Drives)",
                15f, theme.textPrimary, true),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        hdr.addView(makeTopChip(
                driveChartExpanded ? "Hide" : "Show Map",
                driveChartExpanded ? theme.primary : theme.secondaryContainer,
                driveChartExpanded ? theme.onPrimary : theme.onSecondaryContainer,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        driveChartExpanded = !driveChartExpanded;
                        soundEngine.triggerTick();
                        renderCurrentTab();
                    }
                }));
        card.addView(hdr);

        if (drives.isEmpty()) {
            card.addView(spaceV(4));
            card.addView(makeText(
                    "Log plays or yardage to automatically plot every team's drive across the field.",
                    11.5f, theme.textSecondary, false));
            return card;
        }

        card.addView(spaceV(8));
        card.addView(new ProSidelineAnalyticsAndCards.DriveChartCanvasView(this, game, drives),
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        if (driveChartExpanded) {
            card.addView(spaceV(8));
            for (int i = drives.size() - 1; i >= Math.max(0, drives.size() - 10); i--) {
                ProSidelineAnalyticsAndCards.DriveSummary d = drives.get(i);
                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(dp(10), dp(7), dp(10), dp(7));
                row.setBackground(UiTheme.roundedShape(
                        this, theme.glassTileBg, 14f, theme.glassRimStroke, 1f));

                TextView left = makeText(
                        "#" + d.driveNumber + " " + d.teamName + " (" + d.startPeriod + " " + d.startClock + ") • "
                                + d.playCount + (d.playCount == 1 ? " play, " : " plays, ")
                                + (d.netYards >= 0 ? "+" : "") + d.netYards + " yds",
                        11.5f, theme.textPrimary, false);
                row.addView(left, new LinearLayout.LayoutParams(
                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                row.addView(makeText(d.outcomeBadge, 11.5f, theme.textPrimary, true));
                card.addView(row);
                card.addView(spaceV(4));
            }
        }
        return card;
    }

    private void showCoinTossSheet() {
        final LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        final Dialog dlg = createAndroid18BottomSheet(body);

        final String[] flippedResult = {"Tap 'Flip Coin' for animated toss!"};
        final String[] winnerSide = {game.coinTossWinner.isEmpty() ? "away" : game.coinTossWinner};
        final boolean[] deferred = {game.coinTossDeferred};

        final Runnable[] renderToss = new Runnable[1];
        renderToss[0] = new Runnable() {
            @Override
            public void run() {
                body.removeAllViews();
                LinearLayout top = new LinearLayout(MainActivity.this);
                top.setOrientation(LinearLayout.HORIZONTAL);
                top.setGravity(Gravity.CENTER_VERTICAL);
                top.addView(makeText("🪙 Pregame Coin Toss & 2nd-Half Defer", 17.5f, theme.textPrimary, true),
                        new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                top.addView(makeTopChip("Close", theme.glassTileBg, theme.textSecondary, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        dlg.dismiss();
                    }
                }));
                body.addView(top);
                body.addView(spaceV(8));

                LinearLayout flipCard = makeGlassCard(theme.glassTileBg);
                flipCard.setGravity(Gravity.CENTER_HORIZONTAL);
                TextView coinBadge = makeText(flippedResult[0], 16f, GOLD_BANNER_BG, true);
                coinBadge.setGravity(Gravity.CENTER);
                flipCard.addView(coinBadge);
                flipCard.addView(spaceV(8));
                flipCard.addView(makePillButton("🪙 Flip Official Game Coin", GOLD_BANNER_BG, GOLD_BANNER_FG,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                boolean heads = Math.random() < 0.5;
                                flippedResult[0] = heads ? "🪙 HEADS!" : "🦅 TAILS!";
                                soundEngine.playEvent("whistle");
                                renderToss[0].run();
                            }
                        }));
                body.addView(flipCard);
                body.addView(spaceV(10));

                body.addView(makeText("1. Who Won the Toss?", 13f, theme.textPrimary, true));
                body.addView(spaceV(5));
                LinearLayout winRow = new LinearLayout(MainActivity.this);
                winRow.setOrientation(LinearLayout.HORIZONTAL);
                winRow.addView(makePillButton(
                        game.awayName + " (Away)",
                        "away".equals(winnerSide[0]) ? theme.primary : theme.glassTileBg,
                        "away".equals(winnerSide[0]) ? theme.onPrimary : theme.textPrimary,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                winnerSide[0] = "away";
                                renderToss[0].run();
                            }
                        }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                winRow.addView(spaceH(8));
                winRow.addView(makePillButton(
                        game.homeName + " (Home)",
                        "home".equals(winnerSide[0]) ? theme.primary : theme.glassTileBg,
                        "home".equals(winnerSide[0]) ? theme.onPrimary : theme.textPrimary,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                winnerSide[0] = "home";
                                renderToss[0].run();
                            }
                        }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                body.addView(winRow);
                body.addView(spaceV(10));

                body.addView(makeText("2. Winner's Election (Sideline Autopilot Remembers Halftime!)",
                        13f, theme.textPrimary, true));
                body.addView(spaceV(5));
                LinearLayout optRow = new LinearLayout(MainActivity.this);
                optRow.setOrientation(LinearLayout.HORIZONTAL);
                optRow.addView(makePillButton(
                        "Receive 1st Half",
                        !deferred[0] ? theme.secondary : theme.glassTileBg,
                        !deferred[0] ? theme.onSecondary : theme.textPrimary,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                deferred[0] = false;
                                renderToss[0].run();
                            }
                        }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                optRow.addView(spaceH(8));
                optRow.addView(makePillButton(
                        "Defer to 2nd Half",
                        deferred[0] ? theme.secondary : theme.glassTileBg,
                        deferred[0] ? theme.onSecondary : theme.textPrimary,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                deferred[0] = true;
                                renderToss[0].run();
                            }
                        }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                body.addView(optRow);
                body.addView(spaceV(10));

                final String firstHalfRec = deferred[0]
                        ? ("away".equals(winnerSide[0]) ? "home" : "away")
                        : winnerSide[0];
                final String secondHalfRec = "away".equals(firstHalfRec) ? "home" : "away";
                String fTeam = "away".equals(firstHalfRec) ? game.awayName : game.homeName;
                String sTeam = "away".equals(secondHalfRec) ? game.awayName : game.homeName;

                body.addView(makeText(
                        "• 1st Half Ball: " + fTeam + "   • 2nd Half Auto-Spot: " + sTeam,
                        12f, theme.textSecondary, true));
                body.addView(spaceV(10));

                body.addView(makePillButton("Apply Toss & Spot Opening Drive", theme.primary, theme.onPrimary,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                pushUndo();
                                game.coinTossWinner = winnerSide[0];
                                game.coinTossDeferred = deferred[0];
                                game.openingReceiver = firstHalfRec;
                                if (game.period == 1 && game.plays.isEmpty()) {
                                    game.spotNewDrive(firstHalfRec);
                                    scoringTargetSide = firstHalfRec;
                                }
                                String winTeam = "away".equals(winnerSide[0]) ? game.awayName : game.homeName;
                                appendSystemLogEntry("🪙 Coin Toss: " + winTeam
                                        + (deferred[0] ? " won & DEFERRED to 2nd Half" : " won & elected to RECEIVE"));
                                dbHelper.saveActiveDraft(game);
                                soundEngine.triggerTick();
                                dlg.dismiss();
                                renderAllChromeAndContent();
                            }
                        }));
            }
        };
        renderToss[0].run();
        dlg.show();
    }

    private void showSafetyAndWeatherSheet() {
        final LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        final Dialog dlg = createAndroid18BottomSheet(body);

        final Runnable[] renderSheet = new Runnable[1];
        renderSheet[0] = new Runnable() {
            @Override
            public void run() {
                body.removeAllViews();
                LinearLayout top = new LinearLayout(MainActivity.this);
                top.setOrientation(LinearLayout.HORIZONTAL);
                top.setGravity(Gravity.CENTER_VERTICAL);
                top.addView(makeText("⚡ Sideline Weather & 30m PIAA Lightning", 17.5f, theme.textPrimary, true),
                        new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                top.addView(makeTopChip("Close", theme.glassTileBg, theme.textSecondary, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        dlg.dismiss();
                    }
                }));
                body.addView(top);
                body.addView(spaceV(10));

                // 1. 30-Minute PIAA / NFHS Lightning Delay Card
                boolean active = safetyCastMgr.isLightningDelayActive();
                LinearLayout ltgCard = makeGlassCard(active ? theme.errorContainer : theme.glassTileBg);
                int fg = active ? theme.onErrorContainer : theme.textPrimary;
                ltgCard.addView(makeText("⚡ Mandatory 30-Minute PIAA / NFHS Lightning Rule", 14f, fg, true));
                ltgCard.addView(spaceV(3));
                if (active) {
                    ltgCard.addView(makeText(
                            "DELAY ACTIVE: " + GameState.formatClock(safetyCastMgr.getLightningRemainingSeconds())
                                    + " remaining • Earliest Safe Resume: "
                                    + safetyCastMgr.formatEarliestSafeResumeTime()
                                    + " (Strikes logged: " + safetyCastMgr.getLightningStrikeCount() + ")",
                            12.5f, fg, true));
                } else {
                    ltgCard.addView(makeText(
                            "Per PIAA & NFHS rules, play must suspend 30 full minutes from the LAST thunder or lightning flash. Tapping below pauses clocks & starts the official 30:00 countdown.",
                            11.5f, theme.textSecondary, false));
                }
                ltgCard.addView(spaceV(8));

                LinearLayout ltgBtns = new LinearLayout(MainActivity.this);
                ltgBtns.setOrientation(LinearLayout.HORIZONTAL);
                ltgBtns.addView(makePillButton(
                        active ? "⚡ New Flash / Thunder (Reset 30:00)" : "⚡ Lightning Spotted (Start 30:00)",
                        GOLD_BANNER_BG, GOLD_BANNER_FG,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                triggerLightningStrikeAlert();
                                renderSheet[0].run();
                            }
                        }));
                if (active) {
                    ltgBtns.addView(spaceH(8));
                    ltgBtns.addView(makePillButton("All Clear", theme.glassCardBg, theme.textPrimary,
                            new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    safetyCastMgr.clearLightningDelay();
                                    renderCurrentTab();
                                    renderSheet[0].run();
                                }
                            }));
                }
                ltgCard.addView(ltgBtns);
                body.addView(ltgCard);
                body.addView(spaceV(10));

                // 2. Live Field Weather, Wind Compass & PIAA Heat-Index Advisory
                LinearLayout wxCard = makeGlassCard(theme.glassTileBg);
                wxCard.addView(makeText("💨 Live Stadium Weather, Wind & PIAA Heat Index",
                        14f, theme.textPrimary, true));
                wxCard.addView(spaceV(6));

                SidelineSafetyAndCastManager.WeatherSnapshot wx = safetyCastMgr.getCachedWeather();
                if (wx != null) {
                    wxCard.addView(makeText("📍 " + wx.locationLabel + " — " + wx.weatherText,
                            13f, theme.textPrimary, true));
                    wxCard.addView(spaceV(3));
                    wxCard.addView(makeText(
                            wx.tempF + "°F (Feels like " + wx.feelsLikeF + "°F) • Humidity "
                                    + wx.humidity + "% • Wind " + wx.windMph + " mph " + wx.windCardinal
                                    + " (plotted live on turf!)",
                            12f, theme.textSecondary, false));
                    wxCard.addView(spaceV(4));
                    wxCard.addView(makeText(wx.heatBadge, 12f, GOLD_BANNER_BG, true));
                    wxCard.addView(spaceV(8));
                }

                final EditText etLoc = makeInput("City or Field Location (e.g. Reading, PA or Fleetwood, PA)");
                etLoc.setText(safetyCastMgr.getWeatherQuery());
                wxCard.addView(etLoc);
                wxCard.addView(spaceV(7));

                wxCard.addView(makePillButton("Refresh Field Weather & Turf Wind Arrow",
                        theme.primary, theme.onPrimary,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                String q = etLoc.getText().toString().trim();
                                toast("Fetching live weather for " + (q.isEmpty() ? "Reading, PA" : q) + "...");
                                safetyCastMgr.fetchWeatherAsync(q,
                                        new SidelineSafetyAndCastManager.WeatherCallback() {
                                            @Override
                                            public void onWeatherLoaded(
                                                    SidelineSafetyAndCastManager.WeatherSnapshot snap,
                                                    String err) {
                                                if (snap != null) {
                                                    toast("Updated: " + snap.tempF + "°F, Wind "
                                                            + snap.windMph + " mph " + snap.windCardinal);
                                                    renderCurrentTab();
                                                    renderSheet[0].run();
                                                } else {
                                                    toast("Weather unavailable offline (" + err + ")");
                                                }
                                            }
                                        });
                            }
                        }));
                body.addView(wxCard);
            }
        };
        renderSheet[0].run();
        dlg.show();
    }

    private void showBleacherCastSheet() {
        final LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        final Dialog dlg = createAndroid18BottomSheet(body);

        final Runnable[] renderCast = new Runnable[1];
        renderCast[0] = new Runnable() {
            @Override
            public void run() {
                body.removeAllViews();
                boolean enabled = safetyCastMgr.isBleacherCastEnabled();
                final String roomCode = safetyCastMgr.getCastRoomCode();
                final String shareUrl = safetyCastMgr.getCastShareUrl();

                LinearLayout top = new LinearLayout(MainActivity.this);
                top.setOrientation(LinearLayout.HORIZONTAL);
                top.setGravity(Gravity.CENTER_VERTICAL);
                top.addView(makeText("📺 Live Bleacher QR Cast", 18f, theme.textPrimary, true),
                        new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                top.addView(makeTopChip("Close", theme.glassTileBg, theme.textSecondary, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        dlg.dismiss();
                    }
                }));
                body.addView(top);
                body.addView(spaceV(4));
                body.addView(makeText(
                        "Broadcast your native Pixel scoreboard live to parents & grandparents in the bleachers or at home — zero login required for spectators, with automatic offline queueing if rural field cell signal drops!",
                        11.5f, theme.textSecondary, false));
                body.addView(spaceV(10));

                body.addView(makePillButton(
                        enabled ? "🔴 Broadcasting LIVE (Tap to Stop)" : "▶ Start Live Bleacher Broadcast",
                        enabled ? theme.secondary : theme.primary,
                        enabled ? theme.onSecondary : theme.onPrimary,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                boolean next = !safetyCastMgr.isBleacherCastEnabled();
                                safetyCastMgr.setBleacherCastEnabled(next, game);
                                soundEngine.triggerTick();
                                toast(next
                                        ? ("📺 Live Bleacher Cast ON! Room: " + safetyCastMgr.getCastRoomCode())
                                        : "Bleacher Cast paused.");
                                renderCurrentTab();
                                renderCast[0].run();
                            }
                        }));
                body.addView(spaceV(8));
                body.addView(makePillButton(
                        "Family Bleacher Pick'em Board",
                        GOLD_BANNER_BG,
                        GOLD_BANNER_FG,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                if (!safetyCastMgr.isBleacherCastEnabled()) {
                                    safetyCastMgr.setBleacherCastEnabled(true, game);
                                }
                                Wave7LiveHubSuite.showFamilyBleacherPickemSheet(
                                        MainActivity.this,
                                        theme,
                                        safetyCastMgr.getCastRoomCode(),
                                        game);
                            }
                        }));
                body.addView(spaceV(10));

                LinearLayout qrCard = makeGlassCard(theme.glassTileBg);
                qrCard.setGravity(Gravity.CENTER_HORIZONTAL);
                qrCard.addView(makeText("ROOM CODE:  " + roomCode, 17f, GOLD_BANNER_BG, true));
                qrCard.addView(spaceV(4));
                qrCard.addView(makeText(shareUrl, 11.5f, theme.textSecondary, false));
                qrCard.addView(spaceV(10));

                Bitmap qrBmp = QrCodeGenerator.renderQrBitmap(shareUrl, dp(200), 0xFF0E161E, 0xFFFDFBF7);
                ImageView ivQr = new ImageView(MainActivity.this);
                ivQr.setImageBitmap(qrBmp);
                LinearLayout.LayoutParams qrLp = new LinearLayout.LayoutParams(dp(200), dp(200));
                qrLp.gravity = Gravity.CENTER_HORIZONTAL;
                qrCard.addView(ivQr, qrLp);
                qrCard.addView(spaceV(8));
                qrCard.addView(makeText(
                        "Point any phone camera here to watch live & send bleacher cheers (👏 🔥 🏈 📣)!",
                        11.5f, theme.textPrimary, false));

                if (safetyCastMgr.getTotalReactions() > 0) {
                    qrCard.addView(spaceV(6));
                    qrCard.addView(makeText(
                            "Live Bleacher Cheers Received: " + safetyCastMgr.getTotalReactions()
                                    + "  (" + safetyCastMgr.getLatestReactionSummary() + ")",
                            12f, GOLD_BANNER_BG, true));
                }
                body.addView(qrCard);
                body.addView(spaceV(10));

                LinearLayout btns = new LinearLayout(MainActivity.this);
                btns.setOrientation(LinearLayout.HORIZONTAL);
                btns.addView(makePillButton("Share Spectator Link", theme.secondaryContainer, theme.onSecondaryContainer,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                if (!safetyCastMgr.isBleacherCastEnabled()) {
                                    safetyCastMgr.setBleacherCastEnabled(true, game);
                                    renderCurrentTab();
                                }
                                shareTextViaAndroidSheet(
                                        "🏈 Watch our live Sideline Family scoreboard (" + game.awayName
                                                + " vs " + game.homeName + "):\n" + shareUrl);
                            }
                        }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.2f));
                btns.addView(spaceH(8));
                btns.addView(makePillButton("New Code", theme.glassTileBg, theme.textSecondary,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                safetyCastMgr.regenerateRoomCode();
                                if (safetyCastMgr.isBleacherCastEnabled()) {
                                    safetyCastMgr.pushCastSnapshotAsync(game);
                                }
                                soundEngine.triggerTick();
                                renderCurrentTab();
                                renderCast[0].run();
                            }
                        }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.8f));
                body.addView(btns);
                body.addView(spaceV(12));

                // Pillar 5: Live Sportscaster Audio Commentary Over Bleacher QR Cast
                LinearLayout boothCard = makeGlassCard(theme.glassTileBg);
                boothCard.addView(makeText("🎙 Live Sportscaster Audio to Bleacher Phones", 14.5f, GOLD_BANNER_BG, true));
                boothCard.addView(spaceV(4));
                boothCard.addView(makeText(
                        "Spectators who tap '🔊 Live Audio: ON' on their phone automatically hear touchdowns, scores, organ stingers & your live booth announcements!",
                        11.5f, theme.textSecondary, false));
                boothCard.addView(spaceV(8));

                final EditText etCallout = makeInput("Custom booth callout (e.g. Great flag pull by Maya #7!)");
                boothCard.addView(etCallout);
                boothCard.addView(spaceV(8));

                boothCard.addView(makePillButton(
                        "🎙 Broadcast Voice Callout to Stands",
                        theme.primary,
                        theme.onPrimary,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                String txt = etCallout.getText().toString().trim();
                                if (txt.isEmpty()) {
                                    txt = game.awayName + " " + game.awayScore + ", "
                                            + game.homeName + " " + game.homeScore + "! "
                                            + game.formatDownAndDistance() + ".";
                                }
                                if (!safetyCastMgr.isBleacherCastEnabled()) {
                                    safetyCastMgr.setBleacherCastEnabled(true, game);
                                }
                                safetyCastMgr.pushCastCommentaryCalloutAsync(game, txt, "whistle");
                                if (paAnnouncer != null) {
                                    paAnnouncer.speakDirect(txt);
                                }
                                soundEngine.triggerTick();
                                etCallout.setText("");
                                toast("🎙 Broadcasted live audio callout to Bleacher QR spectators!");
                            }
                        }));
                boothCard.addView(spaceV(8));

                HorizontalScrollView stingerScroll = new HorizontalScrollView(MainActivity.this);
                stingerScroll.setHorizontalScrollBarEnabled(false);
                LinearLayout stRow = new LinearLayout(MainActivity.this);
                stRow.setOrientation(LinearLayout.HORIZONTAL);
                stRow.addView(makeTopChip("🎺 CHARGE!", GOLD_BANNER_BG, GOLD_BANNER_FG, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if (!safetyCastMgr.isBleacherCastEnabled()) {
                            safetyCastMgr.setBleacherCastEnabled(true, game);
                        }
                        safetyCastMgr.pushCastCommentaryCalloutAsync(
                                game, "Let's hear some noise from the bleachers! Charge!", "charge");
                        if (paAnnouncer != null) paAnnouncer.playStadiumOrganCharge();
                        toast("🎺 Sent Organ CHARGE! to spectator phones!");
                    }
                }));
                stRow.addView(spaceH(6));
                stRow.addView(makeTopChip("📣 TD Roar", theme.secondaryContainer, theme.onSecondaryContainer, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if (!safetyCastMgr.isBleacherCastEnabled()) {
                            safetyCastMgr.setBleacherCastEnabled(true, game);
                        }
                        String scoreStr = game.awayName + " " + game.awayScore + ", "
                                + game.homeName + " " + game.homeScore + "!";
                        safetyCastMgr.pushCastCommentaryCalloutAsync(game, "Touchdown! " + scoreStr, "td");
                        if (paAnnouncer != null) paAnnouncer.playCrowdTouchdownRoar();
                        toast("📣 Sent Touchdown Roar to spectator phones!");
                    }
                }));
                stRow.addView(spaceH(6));
                stRow.addView(makeTopChip("🔔 3rd Down", theme.primaryContainer, theme.onPrimaryContainer, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if (!safetyCastMgr.isBleacherCastEnabled()) {
                            safetyCastMgr.setBleacherCastEnabled(true, game);
                        }
                        String off = "away".equals(game.possession) ? game.awayName : game.homeName;
                        safetyCastMgr.pushCastCommentaryCalloutAsync(
                                game, "Big third down coming up for " + off + "!", "bell");
                        if (paAnnouncer != null) paAnnouncer.playThirdDownBell();
                        toast("🔔 Sent 3rd-Down Bell to spectator phones!");
                    }
                }));
                stingerScroll.addView(stRow);
                boothCard.addView(stingerScroll);
                body.addView(boothCard);
            }
        };
        renderCast[0].run();
        dlg.show();
    }

    private void showMinimumPlayComplianceSheet() {
        final LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        final Dialog dlg = createAndroid18BottomSheet(body);

        final Runnable[] renderMpr = new Runnable[1];
        renderMpr[0] = new Runnable() {
            @Override
            public void run() {
                body.removeAllViews();
                List<GameState.RosterPlayer> roster = dbHelper.listFamilyPlayers();

                LinearLayout top = new LinearLayout(MainActivity.this);
                top.setOrientation(LinearLayout.HORIZONTAL);
                top.setGravity(Gravity.CENTER_VERTICAL);
                top.addView(makeText("✓ 6-Play MPR & BAYFL Tweener Tracker", 17.5f, theme.textPrimary, true),
                        new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                top.addView(makeTopChip("Close", theme.glassTileBg, theme.textSecondary, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        dlg.dismiss();
                    }
                }));
                body.addView(top);
                body.addView(spaceV(4));
                body.addView(makeText(
                        "Tracks mandatory 6-play JV participation (auto-alerts entering Q4 if anyone is <6) & BAYFL Tweener Varsity snap limits (>50% Varsity play makes a Tweener ineligible for next Saturday JV).",
                        11.5f, theme.textSecondary, false));
                body.addView(spaceV(10));

                if (roster.isEmpty()) {
                    LinearLayout empty = makeGlassCard(theme.glassTileBg);
                    empty.addView(makeText(
                            "Add your squad's players on the Players tab first to track their 6-play Minimum Play Rule & Tweener snaps!",
                            12.5f, theme.textPrimary, false));
                    empty.addView(spaceV(8));
                    empty.addView(makePillButton("Go to Players Tab", theme.primary, theme.onPrimary,
                            new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    dlg.dismiss();
                                    activeTab = "roster";
                                    renderAllChromeAndContent();
                                }
                            }));
                    body.addView(empty);
                    return;
                }

                LinearLayout batchRow = new LinearLayout(MainActivity.this);
                batchRow.setOrientation(LinearLayout.HORIZONTAL);
                batchRow.addView(makePillButton("+1 Snap All Athletes", theme.primary, theme.onPrimary,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                for (GameState.RosterPlayer p : dbHelper.listFamilyPlayers()) {
                                    String t = p.displayTag();
                                    int cur = game.playerSnaps.containsKey(t) ? game.playerSnaps.get(t) : 0;
                                    game.playerSnaps.put(t, cur + 1);
                                }
                                soundEngine.triggerTick();
                                dbHelper.saveActiveDraft(game);
                                renderCurrentTab();
                                renderMpr[0].run();
                            }
                        }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.2f));
                batchRow.addView(spaceH(8));
                batchRow.addView(makePillButton("Reset Snaps", theme.errorContainer, theme.onErrorContainer,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                game.playerSnaps.clear();
                                game.playerVarsitySnaps.clear();
                                dbHelper.saveActiveDraft(game);
                                renderCurrentTab();
                                renderMpr[0].run();
                            }
                        }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.8f));
                body.addView(batchRow);
                body.addView(spaceV(10));

                int totalGameOffDefPlays = Math.max(1, game.plays.size());

                for (final GameState.RosterPlayer p : roster) {
                    final String tag = p.displayTag();
                    final int snaps = game.playerSnaps.containsKey(tag) ? game.playerSnaps.get(tag) : 0;
                    final int vSnaps = game.playerVarsitySnaps.containsKey(tag)
                            ? game.playerVarsitySnaps.get(tag) : 0;
                    boolean met6 = snaps >= 6;
                    int varsityPct = Math.min(100, Math.round((vSnaps * 100f) / Math.max(12, totalGameOffDefPlays)));
                    boolean tweenerOver50 = varsityPct > 50;

                    LinearLayout pCard = makeGlassCard(met6 ? theme.secondaryContainer : theme.glassTileBg);
                    int fg = met6 ? theme.onSecondaryContainer : theme.textPrimary;

                    LinearLayout r1 = new LinearLayout(MainActivity.this);
                    r1.setOrientation(LinearLayout.HORIZONTAL);
                    r1.setGravity(Gravity.CENTER_VERTICAL);
                    r1.addView(makeText(
                            (met6 ? "✓ " : "○ ") + tag + "  (" + p.position + ")",
                            13.5f, fg, true),
                            new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                    r1.addView(makeText(snaps + " / 6 Plays", 13f, fg, true));
                    pCard.addView(r1);

                    if ("bayfl_flag".equals(game.levelId)) {
                        int halfTds = ProSidelineAnalyticsAndCards.getPlayerHalfTdCount(game, null, tag);
                        pCard.addView(makeText(
                                "BAYFL Flag Rule BB (" + game.getPeriodShortLabel(game.period) + "): "
                                        + halfTds + "/2 TDs"
                                        + (halfTds >= 2 ? " 🔒 MAXED THIS HALF" : ""),
                                11f, halfTds >= 2 ? GOLD_BANNER_BG : fg, halfTds >= 2));
                    } else if (BayflLeagueManager.isBayflLevel(game.levelId)) {
                        pCard.addView(makeText(
                                "Tweener Varsity Snaps: " + vSnaps + " (~" + varsityPct + "%)"
                                        + (tweenerOver50 ? " ⚠ >50% INELIGIBLE NEXT SAT JV!" : ""),
                                11f, tweenerOver50 ? GOLD_BANNER_BG : fg, tweenerOver50));
                    }

                    pCard.addView(spaceV(6));
                    LinearLayout btns = new LinearLayout(MainActivity.this);
                    btns.setOrientation(LinearLayout.HORIZONTAL);
                    btns.addView(makeTopChip("−1", theme.glassCardBg, theme.textPrimary,
                            new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    game.playerSnaps.put(tag, Math.max(0, snaps - 1));
                                    dbHelper.saveActiveDraft(game);
                                    renderCurrentTab();
                                    renderMpr[0].run();
                                }
                            }));
                    btns.addView(spaceH(6));
                    btns.addView(makeTopChip("+1 Snap", theme.primary, theme.onPrimary,
                            new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    game.playerSnaps.put(tag, snaps + 1);
                                    soundEngine.triggerTick();
                                    dbHelper.saveActiveDraft(game);
                                    renderCurrentTab();
                                    renderMpr[0].run();
                                }
                            }));
                    if (BayflLeagueManager.isBayflLevel(game.levelId) && !"bayfl_flag".equals(game.levelId)) {
                        btns.addView(spaceH(6));
                        btns.addView(makeTopChip("+1 Varsity Tweener", GOLD_BANNER_BG, GOLD_BANNER_FG,
                                new View.OnClickListener() {
                                    @Override
                                    public void onClick(View v) {
                                        game.playerVarsitySnaps.put(tag, vSnaps + 1);
                                        game.playerSnaps.put(tag, snaps + 1);
                                        soundEngine.triggerTick();
                                        dbHelper.saveActiveDraft(game);
                                        renderMpr[0].run();
                                    }
                                }));
                    }
                    pCard.addView(btns);
                    body.addView(pCard);
                    body.addView(spaceV(6));
                }
            }
        };
        renderMpr[0].run();
        dlg.show();
    }

    private void showWristbandPlayDesignerSheet() {
        final LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        final Dialog dlg = createAndroid18BottomSheet(body);

        final List<ProSidelineAnalyticsAndCards.WristbandPlay> playbook =
                ProSidelineAnalyticsAndCards.loadWristbandPlaybook(this);
        final int[] slotIdx = {0};
        final int[] penIdx = {0};

        final Runnable[] renderWb = new Runnable[1];
        renderWb[0] = new Runnable() {
            @Override
            public void run() {
                body.removeAllViews();
                final ProSidelineAnalyticsAndCards.WristbandPlay curPlay = playbook.get(slotIdx[0]);

                LinearLayout top = new LinearLayout(MainActivity.this);
                top.setOrientation(LinearLayout.HORIZONTAL);
                top.setGravity(Gravity.CENTER_VERTICAL);
                top.addView(makeText("📋 Color-Coded QB Wristband Designer", 17.5f, theme.textPrimary, true),
                        new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                top.addView(makeTopChip("Close", theme.glassTileBg, theme.textSecondary, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        ProSidelineAnalyticsAndCards.saveWristbandPlaybook(MainActivity.this, playbook);
                        dlg.dismiss();
                    }
                }));
                body.addView(top);
                body.addView(spaceV(4));
                body.addView(makeText(
                        "Design 6 color-coded plays for 5v5 Flag, 8v8 BAYFL Flag, or 11v11 Tackle — drag your finger on the turf to draw receiver routes & share/print a 6-panel QB Wristband Card PNG!",
                        11.5f, theme.textSecondary, false));
                body.addView(spaceV(8));

                // 1. 6-Play Wristband Slot Picker
                HorizontalScrollView slotScroll = new HorizontalScrollView(MainActivity.this);
                slotScroll.setHorizontalScrollBarEnabled(false);
                LinearLayout slotRow = new LinearLayout(MainActivity.this);
                slotRow.setOrientation(LinearLayout.HORIZONTAL);
                for (int i = 0; i < 6; i++) {
                    final int idx = i;
                    boolean sel = slotIdx[0] == idx;
                    slotRow.addView(makeTopChip(
                            "#" + (i + 1) + " " + playbook.get(i).name.replaceFirst("^\\d+\\.\\s*", ""),
                            sel ? theme.primary : theme.glassTileBg,
                            sel ? theme.onPrimary : theme.textPrimary,
                            new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    ProSidelineAnalyticsAndCards.saveWristbandPlaybook(MainActivity.this, playbook);
                                    slotIdx[0] = idx;
                                    renderWb[0].run();
                                }
                            }));
                    slotRow.addView(spaceH(5));
                }
                slotScroll.addView(slotRow);
                body.addView(slotScroll);
                body.addView(spaceV(8));

                // 2. Play Name & Formation Chips
                final EditText etPlayName = makeInput("Play Name (e.g. 1. Mesh Cross)");
                etPlayName.setText(curPlay.name);
                etPlayName.addTextChangedListener(new TextWatcher() {
                    @Override
                    public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

                    @Override
                    public void onTextChanged(CharSequence s, int start, int before, int count) {
                        curPlay.name = s.toString();
                    }

                    @Override
                    public void afterTextChanged(Editable s) {}
                });
                body.addView(etPlayName);
                body.addView(spaceV(6));

                HorizontalScrollView fmtScroll = new HorizontalScrollView(MainActivity.this);
                fmtScroll.setHorizontalScrollBarEnabled(false);
                LinearLayout fmtRow = new LinearLayout(MainActivity.this);
                fmtRow.setOrientation(LinearLayout.HORIZONTAL);
                final String[] fmts = {"5v5 Flag", "8v8 BAYFL Flag", "11v11 Tackle"};
                for (final String f : fmts) {
                    boolean sel = f.equals(curPlay.formation);
                    fmtRow.addView(makeTopChip(
                            f,
                            sel ? theme.secondaryContainer : theme.glassTileBg,
                            sel ? theme.onSecondaryContainer : theme.textSecondary,
                            new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    curPlay.formation = f;
                                    renderWb[0].run();
                                }
                            }));
                    fmtRow.addView(spaceH(6));
                }
                fmtScroll.addView(fmtRow);
                body.addView(fmtScroll);
                body.addView(spaceV(8));

                // 3. Interactive Route Canvas + 5 Color Route Pens
                final ProSidelineAnalyticsAndCards.WristbandDesignerCanvasView canvasView =
                        new ProSidelineAnalyticsAndCards.WristbandDesignerCanvasView(
                                MainActivity.this, curPlay);
                canvasView.setActiveColorIndex(penIdx[0]);

                HorizontalScrollView penScroll = new HorizontalScrollView(MainActivity.this);
                penScroll.setHorizontalScrollBarEnabled(false);
                LinearLayout penRow = new LinearLayout(MainActivity.this);
                penRow.setOrientation(LinearLayout.HORIZONTAL);
                for (int cIdx = 0; cIdx < 5; cIdx++) {
                    final int ci = cIdx;
                    boolean sel = penIdx[0] == ci;
                    int routeCol = ProSidelineAnalyticsAndCards.ROUTE_COLORS[ci];
                    penRow.addView(makeTopChip(
                            (sel ? "✎ " : "") + ProSidelineAnalyticsAndCards.ROUTE_LABELS[ci],
                            sel ? routeCol : theme.glassTileBg,
                            sel ? 0xFF0E161E : theme.textPrimary,
                            new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    penIdx[0] = ci;
                                    renderWb[0].run();
                                }
                            }));
                    penRow.addView(spaceH(5));
                }
                penRow.addView(makeTopChip("Clear Route", theme.errorContainer, theme.onErrorContainer,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                canvasView.clearActiveRoute();
                            }
                        }));
                penScroll.addView(penRow);
                body.addView(penScroll);
                body.addView(spaceV(8));

                body.addView(canvasView, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
                body.addView(spaceV(10));

                LinearLayout acts = new LinearLayout(MainActivity.this);
                acts.setOrientation(LinearLayout.HORIZONTAL);
                acts.addView(makePillButton("Save Playbook", theme.secondaryContainer, theme.onSecondaryContainer,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                ProSidelineAnalyticsAndCards.saveWristbandPlaybook(
                                        MainActivity.this, playbook);
                                soundEngine.triggerTick();
                                toast("Saved all 6 QB Wristband plays on your Pixel!");
                            }
                        }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.9f));
                acts.addView(spaceH(8));
                acts.addView(makePillButton("🖼 Share 6-Play Wristband PNG", theme.primary, theme.onPrimary,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                try {
                                    ProSidelineAnalyticsAndCards.saveWristbandPlaybook(
                                            MainActivity.this, playbook);
                                    ProSidelineAnalyticsAndCards.renderAndShareWristbandSheetPng(
                                            MainActivity.this, playbook, game.homeName);
                                } catch (Exception e) {
                                    toast("Unable to export wristband PNG: " + e.getMessage());
                                }
                            }
                        }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.3f));
                body.addView(acts);
            }
        };
        renderWb[0].run();
        dlg.show();
    }

    // =========================================================================
    // WAVE 2 OVERACHIEVER SUITE (v3.5.0 — PILLARS 1 THROUGH 5)
    // =========================================================================
    private void shareSharedMediaFile(File file, String mimeType, String shareTitle) {
        if (file == null || !file.isFile()) {
            toast("Media file not ready yet.");
            return;
        }
        try {
            Uri contentUri = ApkFileProvider.getUriForSharedFile(this, file);
            Intent share = new Intent(Intent.ACTION_SEND);
            share.setType(mimeType);
            share.putExtra(Intent.EXTRA_STREAM, contentUri);
            share.putExtra(Intent.EXTRA_TEXT, shareTitle);
            share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(share, shareTitle));
        } catch (Throwable e) {
            toast("Unable to open Android Share Sheet: " + e.getMessage());
        }
    }

    private void handleBracketAutoAdvanceOnFinal() {
        try {
            String note = PlayoffGazetteAndAwards.onScoreboardGameFinal(
                    this, game, dbHelper.listSavedGames());
            if (note != null && !note.isEmpty()) {
                appendSystemLogEntry(note);
                toast(note);
            }
        } catch (Throwable ignored) {
        }
    }

    // --- Pillar 1: Pixel Camera "Broadcast Highlight Clip" Recorder (MP4 + Burned Scorebug) ---
    private void showBroadcastHighlightCamSheet() {
        if (activeHighlightRecorder != null) {
            activeHighlightRecorder.release();
            activeHighlightRecorder = null;
        }
        final BroadcastHighlightRecorder recorder = new BroadcastHighlightRecorder(
                this,
                new BroadcastHighlightRecorder.StateProvider() {
                    @Override
                    public GameState getLatestGameState() {
                        return game;
                    }
                });
        activeHighlightRecorder = recorder;

        final LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        final Dialog dlg = createAndroid18BottomSheet(body);
        dlg.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() {
            @Override
            public void onDismiss(android.content.DialogInterface dialog) {
                recorder.release();
                if (activeHighlightRecorder == recorder) {
                    activeHighlightRecorder = null;
                }
            }
        });

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.addView(makeText("🎥 Highlight Cam & Madden Telestrator", 17.5f, theme.textPrimary, true),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        top.addView(makeTopChip("Close", theme.glassTileBg, theme.textSecondary, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dlg.dismiss();
            }
        }));
        body.addView(top);
        body.addView(spaceV(4));
        body.addView(makeText(
                "Draw route arrows or spotlight circles right on the viewfinder! Your telestrator chalk & live ESPN scorebug burn directly onto 1.0× or 0.5× Slow-Mo MP4 clips.",
                11.5f, theme.textSecondary, false));
        body.addView(spaceV(8));

        if (!recorder.hasCameraPermission() && Build.VERSION.SDK_INT >= 23) {
            body.addView(makePillButton(
                    "📷 Enable Pixel Rear Camera (or record Turf Replay below)",
                    theme.secondaryContainer,
                    theme.onSecondaryContainer,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            requestPermissions(
                                    new String[] {Manifest.permission.CAMERA},
                                    REQ_CAMERA_HIGHLIGHT);
                        }
                    }));
            body.addView(spaceV(8));
        }

        // Madden / Romo Telestrator Toolbar (Tool + Pen Color + 0.5x Slow-Mo + Undo/Clear)
        final LinearLayout teleWrap = new LinearLayout(this);
        teleWrap.setOrientation(LinearLayout.VERTICAL);
        final Runnable[] refreshTeleBar = new Runnable[1];
        refreshTeleBar[0] = new Runnable() {
            @Override
            public void run() {
                teleWrap.removeAllViews();

                HorizontalScrollView toolScroll = new HorizontalScrollView(MainActivity.this);
                toolScroll.setHorizontalScrollBarEnabled(false);
                LinearLayout toolRow = new LinearLayout(MainActivity.this);
                toolRow.setOrientation(LinearLayout.HORIZONTAL);

                final int curTool = recorder.getActiveTool();
                final boolean slowMo = recorder.isSlowMotionHalfSpeed();

                int[][] toolDefs = {
                    {BroadcastHighlightRecorder.TOOL_ARROW, 0},
                    {BroadcastHighlightRecorder.TOOL_CIRCLE, 1},
                    {BroadcastHighlightRecorder.TOOL_FREEHAND, 2},
                    {BroadcastHighlightRecorder.TOOL_OFF, 3}
                };
                String[] toolNames = {"↗ Route Arrow", "◯ Spotlight", "✎ Freehand", "✋ Off"};
                for (int i = 0; i < toolDefs.length; i++) {
                    final int tCode = toolDefs[i][0];
                    boolean active = curTool == tCode;
                    if (i > 0) toolRow.addView(spaceH(6));
                    toolRow.addView(makeTopChip(
                            toolNames[i],
                            active ? GOLD_BANNER_BG : theme.glassTileBg,
                            active ? GOLD_BANNER_FG : theme.textPrimary,
                            new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    recorder.setActiveTool(tCode);
                                    soundEngine.triggerTick();
                                    refreshTeleBar[0].run();
                                }
                            }));
                }

                toolRow.addView(spaceH(8));
                toolRow.addView(makeTopChip(
                        slowMo ? "🐢 0.5× Slow-Mo: ON" : "▶ 1.0× Speed (Tap 0.5×)",
                        slowMo ? theme.secondary : theme.glassTileBg,
                        slowMo ? theme.onSecondary : theme.textPrimary,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                recorder.setSlowMotionHalfSpeed(!recorder.isSlowMotionHalfSpeed());
                                soundEngine.triggerTick();
                                refreshTeleBar[0].run();
                            }
                        }));
                toolScroll.addView(toolRow);
                teleWrap.addView(toolScroll);
                teleWrap.addView(spaceV(6));

                HorizontalScrollView colorScroll = new HorizontalScrollView(MainActivity.this);
                colorScroll.setHorizontalScrollBarEnabled(false);
                LinearLayout colorRow = new LinearLayout(MainActivity.this);
                colorRow.setOrientation(LinearLayout.HORIZONTAL);

                final int curCol = recorder.getActiveColor();
                final int[] penColors = {
                    BroadcastHighlightRecorder.COLOR_MADDEN_YELLOW,
                    BroadcastHighlightRecorder.COLOR_PASS_CYAN,
                    BroadcastHighlightRecorder.COLOR_BLITZ_RED
                };
                final String[] penLabels = {"● Yellow", "● Cyan", "● Red"};
                for (int i = 0; i < penColors.length; i++) {
                    final int pc = penColors[i];
                    boolean sel = curCol == pc;
                    if (i > 0) colorRow.addView(spaceH(6));
                    colorRow.addView(makeTopChip(
                            (sel ? "✓ " : "") + penLabels[i],
                            sel ? pc : theme.glassTileBg,
                            sel ? 0xFF0E151B : pc,
                            new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    recorder.setActiveColor(pc);
                                    if (recorder.getActiveTool() == BroadcastHighlightRecorder.TOOL_OFF) {
                                        recorder.setActiveTool(BroadcastHighlightRecorder.TOOL_ARROW);
                                    }
                                    soundEngine.triggerTick();
                                    refreshTeleBar[0].run();
                                }
                            }));
                }

                colorRow.addView(spaceH(8));
                colorRow.addView(makeTopChip("↶ Undo Chalk", theme.glassTileBg, theme.textPrimary,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                recorder.undoLastTelestratorStroke();
                                soundEngine.triggerTick();
                            }
                        }));
                colorRow.addView(spaceH(6));
                colorRow.addView(makeTopChip("✕ Clear", theme.errorContainer, theme.onErrorContainer,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                recorder.clearTelestratorStrokes();
                                soundEngine.triggerTick();
                            }
                        }));
                colorRow.addView(spaceH(6));
                colorRow.addView(makeTopChip("🖼 Save Still PNG", theme.primaryContainer, theme.onPrimaryContainer,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                try {
                                    File png = recorder.exportTelestratorStillPng();
                                    soundEngine.triggerTick();
                                    shareSharedMediaFile(
                                            png,
                                            "image/png",
                                            "🏈 Coach's Telestrator Breakdown — " + game.awayName + " vs " + game.homeName);
                                } catch (Exception e) {
                                    toast("Could not export Telestrator PNG: " + e.getMessage());
                                }
                            }
                        }));

                colorScroll.addView(colorRow);
                teleWrap.addView(colorScroll);
            }
        };
        refreshTeleBar[0].run();
        body.addView(teleWrap);
        body.addView(spaceV(8));

        View viewfinder = recorder.createViewfinderView(dp(340));
        body.addView(viewfinder);
        body.addView(spaceV(8));

        final TextView tvStatus = makeText(
                "Ready • Draw telestrator routes on the viewfinder & tap Record!",
                12.5f, GOLD_BANNER_BG, true);
        body.addView(tvStatus);
        body.addView(spaceV(8));

        final File[] lastMp4Holder = {null};
        final LinearLayout shareRow = new LinearLayout(this);
        shareRow.setOrientation(LinearLayout.HORIZONTAL);
        shareRow.setVisibility(View.GONE);

        shareRow.addView(makePillButton(
                "📤 Share Highlight MP4 Video",
                GOLD_BANNER_BG,
                GOLD_BANNER_FG,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if (lastMp4Holder[0] != null) {
                            shareSharedMediaFile(
                                    lastMp4Holder[0],
                                    "video/mp4",
                                    "🏈 " + game.awayName + " " + game.awayScore + " – "
                                            + game.homeScore + " " + game.homeName + " Highlight");
                        }
                    }
                }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        final LinearLayout recRow = new LinearLayout(this);
        recRow.setOrientation(LinearLayout.HORIZONTAL);

        final BroadcastHighlightRecorder.RecordCallback recCb =
                new BroadcastHighlightRecorder.RecordCallback() {
                    @Override
                    public void onProgress(int elapsedSec, int targetSec) {
                        String modeLbl = recorder.isSlowMotionHalfSpeed() ? "0.5× SLOW-MO MP4" : "HD MP4";
                        tvStatus.setText("🔴 RECORDING " + modeLbl + " (" + elapsedSec + "s / " + targetSec + "s) — Telestrator + Scorebug Live!");
                    }

                    @Override
                    public void onFinished(File mp4File) {
                        lastMp4Holder[0] = mp4File;
                        soundEngine.playEvent("whistle");
                        String tag = recorder.isSlowMotionHalfSpeed() ? "0.5× Slow-Mo MP4" : "Highlight MP4";
                        tvStatus.setText("✓ " + tag + " Ready (" + (mp4File.length() / 1024) + " KB) — Tap Share below!");
                        shareRow.setVisibility(View.VISIBLE);
                    }

                    @Override
                    public void onError(String message) {
                        tvStatus.setText("⚠ " + message);
                    }
                };

        recRow.addView(makePillButton(
                "🔴 Record 10s",
                theme.primary,
                theme.onPrimary,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if (!recorder.isRecording()) {
                            shareRow.setVisibility(View.GONE);
                            soundEngine.triggerTick();
                            recorder.startRecordingClip(10, recCb);
                        }
                    }
                }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        recRow.addView(spaceH(6));
        recRow.addView(makePillButton(
                "🔴 Record 15s",
                theme.secondary,
                theme.onSecondary,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if (!recorder.isRecording()) {
                            shareRow.setVisibility(View.GONE);
                            soundEngine.triggerTick();
                            recorder.startRecordingClip(15, recCb);
                        }
                    }
                }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        recRow.addView(spaceH(6));
        recRow.addView(makePillButton(
                "⏹ Stop",
                theme.errorContainer,
                theme.onErrorContainer,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        recorder.stopRecordingEarly();
                    }
                }));

        body.addView(recRow);
        body.addView(spaceV(8));
        body.addView(shareRow);

        dlg.show();
    }

    // --- Pillars 2 & 3: Bluetooth Tailgate PA Stadium Announcer + Pixel Watch / Wear OS Wrist Ref ---
    private void showPaAnnouncerAndWatchSheet() {
        final LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        final Dialog dlg = createAndroid18BottomSheet(body);

        final Runnable[] renderSheet = new Runnable[1];
        renderSheet[0] = new Runnable() {
            @Override
            public void run() {
                body.removeAllViews();
                LinearLayout top = new LinearLayout(MainActivity.this);
                top.setOrientation(LinearLayout.HORIZONTAL);
                top.setGravity(Gravity.CENTER_VERTICAL);
                top.addView(makeText("📢 Tailgate PA & ⌚ Pixel Watch Ref", 18f, theme.textPrimary, true),
                        new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                top.addView(makeTopChip("Close", theme.glassTileBg, theme.textSecondary, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        dlg.dismiss();
                    }
                }));
                body.addView(top);
                body.addView(spaceV(8));

                // 1. Bluetooth Speaker PA Announcer Card
                int curMode = paAnnouncer != null ? paAnnouncer.getPaMode() : StadiumPaAnnouncer.MODE_OFF;
                LinearLayout paCard = makeGlassCard(theme.glassTileBg);
                paCard.addView(makeText("📢 Bluetooth Speaker Stadium PA Announcer", 14.5f, theme.textPrimary, true));
                paCard.addView(spaceV(3));
                paCard.addView(makeText(
                        "Pair your Pixel to any Bluetooth tailgate speaker! Calls touchdowns, scorers, turnovers, and scores automatically with stadium crowd roars & organ stingers.",
                        11.5f, theme.textSecondary, false));
                paCard.addView(spaceV(8));

                LinearLayout modeRow = new LinearLayout(MainActivity.this);
                modeRow.setOrientation(LinearLayout.HORIZONTAL);
                final int[] modes = {
                    StadiumPaAnnouncer.MODE_OFF,
                    StadiumPaAnnouncer.MODE_BIG_PLAYS,
                    StadiumPaAnnouncer.MODE_FULL_PA
                };
                final String[] modeLabels = {"🔇 Off", "🏈 TDs & Turnovers", "🎙 Full PA"};
                for (int i = 0; i < modes.length; i++) {
                    final int mVal = modes[i];
                    boolean sel = curMode == mVal;
                    modeRow.addView(makePillButton(
                            modeLabels[i],
                            sel ? theme.primary : theme.glassCardBg,
                            sel ? theme.onPrimary : theme.textPrimary,
                            new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    if (paAnnouncer != null) {
                                        paAnnouncer.setPaMode(mVal);
                                        if (mVal != StadiumPaAnnouncer.MODE_OFF) {
                                            paAnnouncer.speakDirect("Sideline Family Stadium P A Announcer active!");
                                        }
                                    }
                                    renderCurrentTab();
                                    renderSheet[0].run();
                                }
                            }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                    if (i < modes.length - 1) modeRow.addView(spaceH(6));
                }
                paCard.addView(modeRow);
                paCard.addView(spaceV(10));

                paCard.addView(makeText("Live Stadium Soundboard (Instant Bluetooth Stingers):", 12f, theme.textSecondary, true));
                paCard.addView(spaceV(6));
                HorizontalScrollView sbScroll = new HorizontalScrollView(MainActivity.this);
                sbScroll.setHorizontalScrollBarEnabled(false);
                LinearLayout sbRow = new LinearLayout(MainActivity.this);
                sbRow.setOrientation(LinearLayout.HORIZONTAL);

                sbRow.addView(makeTopChip("🎺 Organ CHARGE!", GOLD_BANNER_BG, GOLD_BANNER_FG, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if (paAnnouncer != null) paAnnouncer.playStadiumOrganCharge();
                    }
                }));
                sbRow.addView(spaceH(6));
                sbRow.addView(makeTopChip("📣 Crowd TD Roar", theme.secondaryContainer, theme.onSecondaryContainer, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if (paAnnouncer != null) paAnnouncer.playCrowdTouchdownRoar();
                    }
                }));
                sbRow.addView(spaceH(6));
                sbRow.addView(makeTopChip("🔔 3rd-Down Bell", theme.tertiaryContainer, theme.onTertiaryContainer, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if (paAnnouncer != null) paAnnouncer.playThirdDownBell();
                    }
                }));
                sbRow.addView(spaceH(6));
                sbRow.addView(makeTopChip("🎙 Call Score Now", theme.primaryContainer, theme.onPrimaryContainer, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if (paAnnouncer != null) paAnnouncer.announceCurrentSituationNow(game);
                    }
                }));
                sbScroll.addView(sbRow);
                paCard.addView(sbScroll);
                body.addView(paCard);
                body.addView(spaceV(12));

                // 2. Standalone Google Pixel Watch 4 Native Wear OS App — Two-Way Live Sync Card
                boolean watchSyncOn = safetyCastMgr != null && safetyCastMgr.isWatchSyncEnabled();
                String formattedPin = safetyCastMgr != null ? safetyCastMgr.formatWatchSyncPinDisplay() : "000-000";

                LinearLayout pw4Card = makeGlassCard(watchSyncOn ? theme.primaryContainer : theme.glassTileBg);
                pw4Card.addView(makeText(
                        "⌚ Standalone Pixel Watch 4 App (Two-Way Live Sync)",
                        15f,
                        watchSyncOn ? theme.onPrimaryContainer : theme.textPrimary,
                        true));
                pw4Card.addView(spaceV(4));
                pw4Card.addView(makeText(
                        "Enter this 6-digit PIN in the standalone Sideline Family app on your Pixel Watch 4. Touchdowns, clocks & downs tapped on your wrist update your phone, Bleacher QR Cast & Bluetooth PA Speaker live!",
                        11.5f,
                        watchSyncOn ? theme.onPrimaryContainer : theme.textSecondary,
                        false));
                pw4Card.addView(spaceV(10));

                TextView pinBadge = makeText("PIN:  " + formattedPin, 24f, GOLD_BANNER_BG, true);
                pinBadge.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
                pinBadge.setGravity(Gravity.CENTER);
                pinBadge.setPadding(dp(16), dp(10), dp(16), dp(10));
                pinBadge.setBackground(UiTheme.roundedShape(MainActivity.this, 0xCC101720, 18f, GOLD_BANNER_BG, 1.5f));
                pw4Card.addView(pinBadge);
                pw4Card.addView(spaceV(10));

                LinearLayout syncRow = new LinearLayout(MainActivity.this);
                syncRow.setOrientation(LinearLayout.HORIZONTAL);
                syncRow.addView(makePillButton(
                        watchSyncOn ? "✓ Watch 4 Live Sync: ON" : "Enable Watch 4 Live Sync",
                        watchSyncOn ? theme.primary : GOLD_BANNER_BG,
                        watchSyncOn ? theme.onPrimary : GOLD_BANNER_FG,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                if (safetyCastMgr == null) return;
                                boolean next = !safetyCastMgr.isWatchSyncEnabled();
                                safetyCastMgr.setWatchSyncEnabled(next, game, gameClockRunning);
                                clockHandler.removeCallbacks(watch4SyncPollTick);
                                if (next) {
                                    clockHandler.postDelayed(watch4SyncPollTick, 1200L);
                                    toast("⌚ Pixel Watch 4 Live Sync ON — Enter PIN "
                                            + safetyCastMgr.formatWatchSyncPinDisplay() + " on your watch!");
                                } else {
                                    toast("Pixel Watch 4 Live Sync paused.");
                                }
                                soundEngine.triggerTick();
                                renderCurrentTab();
                                renderSheet[0].run();
                            }
                        }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                syncRow.addView(spaceH(8));
                syncRow.addView(makePillButton(
                        "New PIN",
                        theme.glassCardBg,
                        theme.textPrimary,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                if (safetyCastMgr != null) {
                                    safetyCastMgr.regenerateWatchSyncPin();
                                    if (safetyCastMgr.isWatchSyncEnabled()) {
                                        safetyCastMgr.pushWatchSyncStateAsync(game, gameClockRunning);
                                    }
                                    soundEngine.triggerTick();
                                    renderSheet[0].run();
                                }
                            }
                        }));
                pw4Card.addView(syncRow);
                pw4Card.addView(spaceV(8));

                final EditText etJoinPin = makeInput("Or enter 6-digit PIN shown on Watch 4");
                etJoinPin.setInputType(InputType.TYPE_CLASS_NUMBER);
                LinearLayout joinRow = new LinearLayout(MainActivity.this);
                joinRow.setOrientation(LinearLayout.HORIZONTAL);
                joinRow.addView(etJoinPin, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                joinRow.addView(spaceH(8));
                joinRow.addView(makePillButton("Pair PIN", theme.secondaryContainer, theme.onSecondaryContainer,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                if (safetyCastMgr != null
                                        && safetyCastMgr.setWatchSyncPin(etJoinPin.getText().toString())) {
                                    safetyCastMgr.setWatchSyncEnabled(true, null, gameClockRunning);
                                    clockHandler.removeCallbacks(watch4SyncPollTick);
                                    clockHandler.post(watch4SyncPollTick);
                                    soundEngine.triggerTick();
                                    toast("⌚ Paired to Watch 4 PIN " + safetyCastMgr.formatWatchSyncPinDisplay());
                                    renderSheet[0].run();
                                } else {
                                    toast("Enter all 6 digits from your Pixel Watch 4.");
                                }
                            }
                        }));
                pw4Card.addView(joinRow);
                pw4Card.addView(spaceV(10));

                pw4Card.addView(makePillButton(
                        "⬇ Download SidelineFamily-PixelWatch4.apk (Beam via Wear Installer 2)",
                        theme.glassCardBg,
                        theme.textPrimary,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                try {
                                    Intent browser = new Intent(
                                            Intent.ACTION_VIEW,
                                            Uri.parse(SidelineSafetyAndCastManager.CLOUD_BASE_URL
                                                    + "/downloads/SidelineFamily-PixelWatch4.apk?v=3.7"));
                                    startActivity(browser);
                                } catch (Exception e) {
                                    toast("Visit sideline-family.cloud.run/?install=pixel to download Watch 4 APK.");
                                }
                            }
                        }));
                body.addView(pw4Card);
                body.addView(spaceV(12));

                // 3. Bridged Lock-Screen & Wear OS Notification Card + Circular Phone Ref Mode
                boolean watchHaptics = paAnnouncer != null && paAnnouncer.isWatchHapticsEnabled();
                boolean lockBugOn = safetyCastMgr != null && safetyCastMgr.isLockScreenScorebugEnabled();

                LinearLayout watchCard = makeGlassCard(theme.glassTileBg);
                watchCard.addView(makeText("🔒 Bridged Lock-Screen & Notification Wrist Card", 14.5f, theme.textPrimary, true));
                watchCard.addView(spaceV(3));
                watchCard.addView(makeText(
                        "Also mirrors a 4-button Wear OS notification card (▶/⏸ Clock, ⏭ Next Down, +6 Away, +6 Home) + wrist haptics at 10s Play Clock, 3.0s Flag Pass Clock & 2:00 Warning.",
                        11.5f, theme.textSecondary, false));
                watchCard.addView(spaceV(8));

                watchCard.addView(makePillButton(
                        lockBugOn ? "✓ Bridged Lock-Screen & Wrist Card: ACTIVE" : "Enable Bridged Lock-Screen & Wrist Card",
                        lockBugOn ? theme.secondary : theme.primary,
                        lockBugOn ? theme.onSecondary : theme.onPrimary,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                toggleLockScreenScorebug();
                                renderSheet[0].run();
                            }
                        }));
                watchCard.addView(spaceV(6));
                watchCard.addView(makePillButton(
                        watchHaptics ? "✓ Wrist Haptic Ref Alerts (10s / 3s / 2m): ON" : "Wrist Haptic Ref Alerts: OFF",
                        watchHaptics ? theme.secondaryContainer : theme.glassCardBg,
                        watchHaptics ? theme.onSecondaryContainer : theme.textSecondary,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                if (paAnnouncer != null) {
                                    boolean next = !paAnnouncer.isWatchHapticsEnabled();
                                    paAnnouncer.setWatchHapticsEnabled(next);
                                    if (next) {
                                        paAnnouncer.triggerWristMilestoneBuzz(
                                                game, "⌚ Pixel Watch Ref Ready!", game.formatDownAndDistance());
                                    }
                                }
                                renderSheet[0].run();
                            }
                        }));
                watchCard.addView(spaceV(6));
                watchCard.addView(makePillButton(
                        "⌚ Open OLED Circular Wrist Ref Mode on Phone",
                        GOLD_BANNER_BG,
                        GOLD_BANNER_FG,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                dlg.dismiss();
                                showCircularWristRefDialog();
                            }
                        }));
                body.addView(watchCard);
            }
        };
        renderSheet[0].run();
        dlg.show();
    }

    private void showCircularWristRefDialog() {
        final Dialog dlg = new Dialog(this);
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);

        final FrameLayout host = new FrameLayout(this);
        host.setPadding(dp(16), dp(16), dp(16), dp(16));

        final LinearLayout circle = new LinearLayout(this);
        circle.setOrientation(LinearLayout.VERTICAL);
        circle.setGravity(Gravity.CENTER);
        int size = dp(330);
        circle.setPadding(dp(22), dp(20), dp(22), dp(20));
        circle.setBackground(UiTheme.roundedShape(this, 0xFF05080C, 999f, GOLD_BANNER_BG, 3f));

        final Runnable[] renderWatch = new Runnable[1];
        renderWatch[0] = new Runnable() {
            @Override
            public void run() {
                circle.removeAllViews();
                circle.addView(makeText("⌚ WRIST REF", 11f, GOLD_BANNER_BG, true));
                circle.addView(spaceV(3));
                circle.addView(makeText(
                        game.awayName.toUpperCase(Locale.US) + " " + game.awayScore
                                + "  —  " + game.homeScore + " " + game.homeName.toUpperCase(Locale.US),
                        16.5f, Color.WHITE, true));
                circle.addView(spaceV(2));

                String pcStr = playClockShowTenths
                        ? String.format(Locale.US, "%.1fs", playClockTenths / 10.0)
                        : ((playClockTenths + 9) / 10 + "s");
                circle.addView(makeText(
                        game.getPeriodShortLabel(game.period) + "  " + GameState.formatClock(game.clockSeconds)
                                + "   |   " + playClockLabel + " " + pcStr,
                        21f, 0xFF4ADE80, true));
                circle.addView(spaceV(2));
                circle.addView(makeText(game.formatDownAndDistance(), 12.5f, 0xFFBAE6FD, true));
                circle.addView(spaceV(10));

                LinearLayout r1 = new LinearLayout(MainActivity.this);
                r1.setOrientation(LinearLayout.HORIZONTAL);
                r1.setGravity(Gravity.CENTER);
                r1.addView(makeTopChip(gameClockRunning ? "⏸ Pause" : "▶ Clock",
                        GOLD_BANNER_BG, GOLD_BANNER_FG, new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                toggleMainClock();
                                renderWatch[0].run();
                            }
                        }));
                r1.addView(spaceH(6));
                r1.addView(makeTopChip(playClockRunning ? "⏹ Snap" : ("▶ " + playClockLabel),
                        0xFF0284C7, Color.WHITE, new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                toggleSecondaryPlayClock();
                                renderWatch[0].run();
                            }
                        }));
                r1.addView(spaceH(6));
                r1.addView(makeTopChip("⏭ Down", 0xFF334155, Color.WHITE, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        handleLockScreenNotificationAction(LockScreenScorebugReceiver.ACTION_NEXT_DOWN);
                        renderWatch[0].run();
                    }
                }));
                circle.addView(r1);
                circle.addView(spaceV(8));

                LinearLayout r2 = new LinearLayout(MainActivity.this);
                r2.setOrientation(LinearLayout.HORIZONTAL);
                r2.setGravity(Gravity.CENTER);
                r2.addView(makeTopChip("+6 Away", game.parseAwayColor(), Color.WHITE, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        handleLockScreenNotificationAction(LockScreenScorebugReceiver.ACTION_AWAY_TD);
                        renderWatch[0].run();
                    }
                }));
                r2.addView(spaceH(8));
                r2.addView(makeTopChip("+6 Home", game.parseHomeColor(), Color.WHITE, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        handleLockScreenNotificationAction(LockScreenScorebugReceiver.ACTION_HOME_TD);
                        renderWatch[0].run();
                    }
                }));
                circle.addView(r2);
                circle.addView(spaceV(10));

                circle.addView(makeTopChip("✕ Exit Wrist Mode", 0xFF1E293B, 0xFF94A3B8, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        dlg.dismiss();
                    }
                }));
            }
        };
        renderWatch[0].run();

        host.addView(circle, new FrameLayout.LayoutParams(size, size, Gravity.CENTER));
        dlg.setContentView(host);
        Window w = dlg.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setLayout(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            w.setGravity(Gravity.CENTER);
        }

        final Runnable liveWatchTick = new Runnable() {
            @Override
            public void run() {
                if (!dlg.isShowing()) return;
                if (gameClockRunning || playClockRunning) {
                    renderWatch[0].run();
                }
                clockHandler.postDelayed(this, 500L);
            }
        };
        clockHandler.postDelayed(liveWatchTick, 500L);
        dlg.show();
    }

    // --- Pillar 4: Saturday Multi-Field Jamboree & BAYFL Playoff Bracket / Tiebreaker Engine ---
    private void showPlayoffBracketSheet() {
        final LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        final Dialog dlg = createAndroid18BottomSheet(body);

        final PlayoffGazetteAndAwards.BracketState[] bracketHolder = {
            PlayoffGazetteAndAwards.loadOrCreateBracket(this, dbHelper.listSavedGames())
        };

        final Runnable[] renderBracket = new Runnable[1];
        renderBracket[0] = new Runnable() {
            @Override
            public void run() {
                body.removeAllViews();
                final PlayoffGazetteAndAwards.BracketState b = bracketHolder[0];
                String activeId = PlayoffGazetteAndAwards.getActiveBracketMatchId(MainActivity.this);

                LinearLayout top = new LinearLayout(MainActivity.this);
                top.setOrientation(LinearLayout.HORIZONTAL);
                top.setGravity(Gravity.CENTER_VERTICAL);
                top.addView(makeText("🏆 Playoff Bracket & Jamboree", 18f, theme.textPrimary, true),
                        new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                top.addView(makeTopChip("Close", theme.glassTileBg, theme.textSecondary, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        dlg.dismiss();
                    }
                }));
                body.addView(top);
                body.addView(spaceV(4));
                body.addView(makeText(
                        "Auto-seeds from your saved Season Standings & BAYFL Clubs using official BAYFL Tiebreakers (Pts → Head-to-Head → Fewest Points Allowed). Finishing a loaded matchup on the Scoreboard automatically advances the winner!",
                        11.5f, theme.textSecondary, false));
                body.addView(spaceV(8));

                HorizontalScrollView fmtScroll = new HorizontalScrollView(MainActivity.this);
                fmtScroll.setHorizontalScrollBarEnabled(false);
                LinearLayout fmtRow = new LinearLayout(MainActivity.this);
                fmtRow.setOrientation(LinearLayout.HORIZONTAL);
                final String[][] formats = {
                    {"bayfl_6", "BAYFL 6-Team (Top-2 Byes)"},
                    {"bracket_4", "4-Team Semis"},
                    {"bracket_8", "8-Team Quarters"},
                    {"jamboree_6", "Saturday 3-Field Jamboree"}
                };
                for (final String[] f : formats) {
                    boolean sel = f[0].equals(b.format);
                    fmtRow.addView(makeTopChip(
                            f[1],
                            sel ? theme.primary : theme.glassTileBg,
                            sel ? theme.onPrimary : theme.textPrimary,
                            new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    bracketHolder[0] = PlayoffGazetteAndAwards.generateBracket(
                                            MainActivity.this, f[0], dbHelper.listSavedGames());
                                    soundEngine.triggerTick();
                                    renderBracket[0].run();
                                }
                            }));
                    fmtRow.addView(spaceH(6));
                }
                fmtScroll.addView(fmtRow);
                body.addView(fmtScroll);
                body.addView(spaceV(8));

                LinearLayout utilRow = new LinearLayout(MainActivity.this);
                utilRow.setOrientation(LinearLayout.HORIZONTAL);
                utilRow.addView(makePillButton("🔄 Re-Seed from Standings", theme.secondaryContainer, theme.onSecondaryContainer,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                bracketHolder[0] = PlayoffGazetteAndAwards.generateBracket(
                                        MainActivity.this, b.format, dbHelper.listSavedGames());
                                toast("Re-seeded with official BAYFL tiebreakers!");
                                renderBracket[0].run();
                            }
                        }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                utilRow.addView(spaceH(8));
                utilRow.addView(makePillButton("🖼 Share Bracket PNG", GOLD_BANNER_BG, GOLD_BANNER_FG,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                try {
                                    File png = PlayoffGazetteAndAwards.generateBracketPng(
                                            MainActivity.this, b);
                                    shareSharedMediaFile(png, "image/png", "🏆 " + b.title);
                                } catch (Exception e) {
                                    toast("Bracket PNG error: " + e.getMessage());
                                }
                            }
                        }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                body.addView(utilRow);
                body.addView(spaceV(10));

                for (final PlayoffGazetteAndAwards.BracketMatch m : b.matches) {
                    boolean isCurrent = m.id.equals(activeId);
                    LinearLayout card = makeGlassCard(isCurrent ? theme.primaryContainer : theme.glassTileBg);
                    int fg = isCurrent ? theme.onPrimaryContainer : theme.textPrimary;
                    int sub = isCurrent ? theme.onPrimaryContainer : theme.textSecondary;

                    card.addView(makeText(m.roundLabel + "  •  " + m.fieldSlot, 12f, sub, true));
                    card.addView(spaceV(4));
                    String scoreLine = m.awayName
                            + (m.awayScore >= 0 ? (" [" + m.awayScore + "]") : "")
                            + "   vs   "
                            + m.homeName
                            + (m.homeScore >= 0 ? (" [" + m.homeScore + "]") : "");
                    card.addView(makeText(scoreLine, 14.5f, fg, true));
                    card.addView(spaceV(6));

                    LinearLayout mBtns = new LinearLayout(MainActivity.this);
                    mBtns.setOrientation(LinearLayout.HORIZONTAL);
                    mBtns.addView(makeTopChip(
                            isCurrent ? "✓ Scoring Live on Scoreboard" : "▶ Score Matchup on Scoreboard",
                            isCurrent ? GOLD_BANNER_BG : theme.primary,
                            isCurrent ? GOLD_BANNER_FG : theme.onPrimary,
                            new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    pushUndo();
                                    stopClocks();
                                    PlayoffGazetteAndAwards.setActiveBracketMatchId(MainActivity.this, m.id);
                                    BayflLeagueManager.setPlayoffOvertimeEnabled(MainActivity.this, true);
                                    FootballRulesEngine.LevelSpec lvl = FootballRulesEngine.getLevelById(game.levelId);
                                    game = GameState.createFresh(lvl.id);
                                    game.awayName = m.awayName.replaceFirst("^#[0-9]+\\s+", "");
                                    game.awayColorHex = m.awayColor;
                                    game.homeName = m.homeName.replaceFirst("^#[0-9]+\\s+", "");
                                    game.homeColorHex = m.homeColor;
                                    game.title = m.roundLabel + ": " + game.awayName + " vs " + game.homeName;
                                    dbHelper.saveActiveDraft(game);
                                    activeTab = "scoreboard";
                                    dlg.dismiss();
                                    toast("Loaded " + m.roundLabel + " — winner will auto-advance on FINAL!");
                                    renderAllChromeAndContent();
                                }
                            }));
                    card.addView(mBtns);
                    body.addView(card);
                    body.addView(spaceV(7));
                }
            }
        };
        renderBracket[0].run();
        dlg.show();
    }

    // --- Pillar 5: Postgame Hometown Sports Gazette & Printable Youth Player Award Certificates ---
    private void showGazetteAndAwardsSheet() {
        final LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        final Dialog dlg = createAndroid18BottomSheet(body);

        final int[] subTab = {0}; // 0 = Sports Gazette, 1 = Youth Award Certificates
        final int[] selectedAwardIdx = {0};
        final String[] selectedTeamSide = {game.awayScore >= game.homeScore ? "away" : "home"};
        final String[] customAthleteHolder = {""};

        List<GameState.RosterPlayer> familyPlayers = dbHelper.listFamilyPlayers();
        if (!selectedPlayerTag.isEmpty()) {
            customAthleteHolder[0] = selectedPlayerTag;
        } else if (!familyPlayers.isEmpty()) {
            customAthleteHolder[0] = familyPlayers.get(0).displayTag();
            selectedTeamSide[0] = familyPlayers.get(0).side;
        } else if (!game.playerSnaps.isEmpty()) {
            customAthleteHolder[0] = game.playerSnaps.keySet().iterator().next();
        }

        final Runnable[] renderSheet = new Runnable[1];
        renderSheet[0] = new Runnable() {
            @Override
            public void run() {
                body.removeAllViews();
                LinearLayout top = new LinearLayout(MainActivity.this);
                top.setOrientation(LinearLayout.HORIZONTAL);
                top.setGravity(Gravity.CENTER_VERTICAL);
                top.addView(makeText("📰 Gazette & 🏅 Youth Awards", 18f, theme.textPrimary, true),
                        new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                top.addView(makeTopChip("Close", theme.glassTileBg, theme.textSecondary, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        dlg.dismiss();
                    }
                }));
                body.addView(top);
                body.addView(spaceV(8));

                LinearLayout tabs = new LinearLayout(MainActivity.this);
                tabs.setOrientation(LinearLayout.HORIZONTAL);
                tabs.addView(makePillButton(
                        "📰 Hometown Gazette Story",
                        subTab[0] == 0 ? theme.primary : theme.glassTileBg,
                        subTab[0] == 0 ? theme.onPrimary : theme.textPrimary,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                subTab[0] = 0;
                                renderSheet[0].run();
                            }
                        }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                tabs.addView(spaceH(8));
                tabs.addView(makePillButton(
                        "🏅 Player Award Certificates",
                        subTab[0] == 1 ? theme.primary : theme.glassTileBg,
                        subTab[0] == 1 ? theme.onPrimary : theme.textPrimary,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                subTab[0] = 1;
                                renderSheet[0].run();
                            }
                        }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                body.addView(tabs);
                body.addView(spaceV(10));

                SidelineSafetyAndCastManager.WeatherSnapshot wx =
                        safetyCastMgr != null ? safetyCastMgr.getCachedWeather() : null;
                final String wxNote = wx != null
                        ? (wx.tempF + "°F, " + wx.windMph + " mph " + wx.windCardinal + " wind in " + wx.locationLabel)
                        : "";

                if (subTab[0] == 0) {
                    final PlayoffGazetteAndAwards.GazetteStory story =
                            PlayoffGazetteAndAwards.buildGazetteStory(game, wxNote);

                    LinearLayout paper = makeGlassCard(theme.glassTileBg);
                    paper.addView(makeText("THE SIDELINE GAZETTE", 12f, GOLD_BANNER_BG, true));
                    paper.addView(spaceV(3));
                    paper.addView(makeText(story.headline, 16f, theme.textPrimary, true));
                    paper.addView(spaceV(3));
                    paper.addView(makeText(story.subhead, 12.5f, theme.textSecondary, true));
                    paper.addView(spaceV(8));
                    paper.addView(makeText(story.bodyText, 12.5f, theme.textPrimary, false));
                    body.addView(paper);
                    body.addView(spaceV(10));

                    LinearLayout acts = new LinearLayout(MainActivity.this);
                    acts.setOrientation(LinearLayout.HORIZONTAL);
                    acts.addView(makePillButton("📋 Copy Story Text", theme.secondaryContainer, theme.onSecondaryContainer,
                            new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    String full = story.headline + "\n" + story.subhead + "\n\n" + story.bodyText;
                                    android.content.ClipboardManager cm =
                                            (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                                    if (cm != null) {
                                        cm.setPrimaryClip(android.content.ClipData.newPlainText("Sideline Gazette", full));
                                        toast("Copied Hometown Gazette story to clipboard!");
                                    }
                                }
                            }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                    acts.addView(spaceH(8));
                    acts.addView(makePillButton("🖼 Share Front-Page PNG", GOLD_BANNER_BG, GOLD_BANNER_FG,
                            new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    try {
                                        File png = PlayoffGazetteAndAwards.generateGazetteFrontPagePng(
                                                MainActivity.this, game, wxNote);
                                        shareSharedMediaFile(png, "image/png", "📰 " + story.headline);
                                    } catch (Exception e) {
                                        toast("Gazette PNG error: " + e.getMessage());
                                    }
                                }
                            }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.15f));
                    body.addView(acts);
                    return;
                }

                // --- SUBTAB 1: PRINTABLE YOUTH PLAYER AWARD CERTIFICATES ---
                LinearLayout certCard = makeGlassCard(theme.glassTileBg);
                certCard.addView(makeText("1. Select or Enter Youth Athlete", 13.5f, theme.textPrimary, true));
                certCard.addView(spaceV(6));

                final EditText etAthlete = makeInput("Athlete Name & Jersey # (e.g. Leo #12)");
                etAthlete.setText(customAthleteHolder[0]);
                certCard.addView(etAthlete);

                List<GameState.RosterPlayer> roster = dbHelper.listFamilyPlayers();
                if (!roster.isEmpty()) {
                    certCard.addView(spaceV(6));
                    HorizontalScrollView pScroll = new HorizontalScrollView(MainActivity.this);
                    pScroll.setHorizontalScrollBarEnabled(false);
                    LinearLayout pRow = new LinearLayout(MainActivity.this);
                    pRow.setOrientation(LinearLayout.HORIZONTAL);
                    for (final GameState.RosterPlayer rp : roster) {
                        final String tag = rp.displayTag();
                        pRow.addView(makeTopChip(tag, theme.secondaryContainer, theme.onSecondaryContainer,
                                new View.OnClickListener() {
                                    @Override
                                    public void onClick(View v) {
                                        customAthleteHolder[0] = tag;
                                        selectedTeamSide[0] = rp.side;
                                        renderSheet[0].run();
                                    }
                                }));
                        pRow.addView(spaceH(6));
                    }
                    pScroll.addView(pRow);
                    certCard.addView(pScroll);
                }

                certCard.addView(spaceV(8));
                LinearLayout sideRow = new LinearLayout(MainActivity.this);
                sideRow.setOrientation(LinearLayout.HORIZONTAL);
                sideRow.addView(makeTopChip(
                        "Team: " + game.awayName,
                        "away".equals(selectedTeamSide[0]) ? theme.primary : theme.glassCardBg,
                        "away".equals(selectedTeamSide[0]) ? theme.onPrimary : theme.textPrimary,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                customAthleteHolder[0] = etAthlete.getText().toString();
                                selectedTeamSide[0] = "away";
                                renderSheet[0].run();
                            }
                        }));
                sideRow.addView(spaceH(8));
                sideRow.addView(makeTopChip(
                        "Team: " + game.homeName,
                        "home".equals(selectedTeamSide[0]) ? theme.primary : theme.glassCardBg,
                        "home".equals(selectedTeamSide[0]) ? theme.onPrimary : theme.textPrimary,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                customAthleteHolder[0] = etAthlete.getText().toString();
                                selectedTeamSide[0] = "home";
                                renderSheet[0].run();
                            }
                        }));
                certCard.addView(sideRow);
                body.addView(certCard);
                body.addView(spaceV(8));

                body.addView(makeText("2. Choose Official Postgame Award", 13.5f, theme.textPrimary, true));
                body.addView(spaceV(6));
                for (int i = 0; i < PlayoffGazetteAndAwards.YOUTH_AWARD_PRESETS.length; i++) {
                    final int aIdx = i;
                    String[] preset = PlayoffGazetteAndAwards.YOUTH_AWARD_PRESETS[i];
                    boolean sel = selectedAwardIdx[0] == i;
                    LinearLayout aCard = makeGlassCard(sel ? theme.primaryContainer : theme.glassTileBg);
                    int fg = sel ? theme.onPrimaryContainer : theme.textPrimary;
                    int sub = sel ? theme.onPrimaryContainer : theme.textSecondary;
                    aCard.addView(makeText((sel ? "✓ " : "") + preset[0], 13.5f, fg, true));
                    aCard.addView(spaceV(2));
                    aCard.addView(makeText(preset[1], 11.5f, sub, false));
                    aCard.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            customAthleteHolder[0] = etAthlete.getText().toString();
                            selectedAwardIdx[0] = aIdx;
                            renderSheet[0].run();
                        }
                    });
                    body.addView(aCard);
                    body.addView(spaceV(6));
                }

                body.addView(spaceV(4));
                body.addView(makePillButton(
                        "🏅 Share / Print Gold-Foil Award Certificate PNG",
                        GOLD_BANNER_BG,
                        GOLD_BANNER_FG,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                try {
                                    String who = etAthlete.getText().toString().trim();
                                    if (who.isEmpty()) who = "Star Athlete";
                                    customAthleteHolder[0] = who;
                                    String[] preset = PlayoffGazetteAndAwards.YOUTH_AWARD_PRESETS[selectedAwardIdx[0]];
                                    File certPng = PlayoffGazetteAndAwards.generateYouthAwardCertificatePng(
                                            MainActivity.this,
                                            game,
                                            who,
                                            selectedTeamSide[0],
                                            preset[0],
                                            preset[1]);
                                    soundEngine.playEvent("td");
                                    shareSharedMediaFile(
                                            certPng,
                                            "image/png",
                                            preset[0] + " — " + who);
                                } catch (Exception e) {
                                    toast("Certificate PNG error: " + e.getMessage());
                                }
                            }
                        }));
            }
        };
        renderSheet[0].run();
        dlg.show();
    }

    // =========================================================================
    // WAVE 4 PRO FLAGSHIP SUITE (v3.9.0):
    // - Live Win-Probability Curve & Division-Aware 4th-Down Analytics Coach
    // - Interactive 3D-Tiltable Holographic Foil Athlete Trading Card Studio
    // =========================================================================
    private View buildWinProbabilityAndFourthDownCard(FootballRulesEngine.LevelSpec lvl) {
        boolean isFourthDown = game.down == 4 && !"final".equals(game.status);
        LinearLayout card = makeGlassCard(theme.glassCardBg);
        if (isFourthDown) {
            card.setBackground(UiTheme.roundedShape(
                    this, theme.glassCardBg, 28f, GOLD_BANNER_BG, 2.2f));
        }

        SidelineSafetyAndCastManager.WeatherSnapshot wx =
                safetyCastMgr != null ? safetyCastMgr.getCachedWeather() : null;
        int windMph = wx != null ? wx.windMph : 0;

        List<Wave4ProSuite.WinProbPoint> series = Wave4ProSuite.computeWinProbabilitySeries(game);
        Wave4ProSuite.WinProbPoint latest = series.get(series.size() - 1);

        LinearLayout hdr = new LinearLayout(this);
        hdr.setOrientation(LinearLayout.HORIZONTAL);
        hdr.setGravity(Gravity.CENTER_VERTICAL);

        String titleText = isFourthDown
                ? "4TH-DOWN COACH & WIN PROB"
                : "Win Probability & 4th-Down AI";
        TextView tvTitle = makeText(
                titleText, 15f, isFourthDown ? GOLD_BANNER_BG : theme.textPrimary, true);
        ProStudioUi.attachStartIcon(
                this,
                tvTitle,
                ProStudioUi.ICON_BOLT,
                isFourthDown ? GOLD_BANNER_BG : theme.primary,
                15f,
                6f);
        hdr.addView(tvTitle, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        hdr.addView(makeTopChip("Radar", theme.primaryContainer, theme.onPrimaryContainer,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        showSprayTendencyRadarSheet();
                    }
                }));
        hdr.addView(spaceH(5));
        hdr.addView(makeTopChip("Lineup", theme.glassTileBg, theme.textPrimary,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        showDepthChartBoardSheet();
                    }
                }));
        hdr.addView(spaceH(5));
        hdr.addView(makeTopChip("4th AI", theme.secondaryContainer, theme.onSecondaryContainer,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        showWinProbAndAnalyticsCoachSheet();
                    }
                }));
        hdr.addView(spaceH(5));
        hdr.addView(makeTopChip(
                winProbExpanded ? "Hide ▴" : "Chart ▾",
                theme.glassTileBg,
                theme.textSecondary,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        winProbExpanded = !winProbExpanded;
                        soundEngine.triggerTick();
                        renderCurrentTab();
                    }
                }));
        card.addView(hdr);

        card.addView(spaceV(4));
        String wpSummary = String.format(
                Locale.US,
                "%s %.1f%%   •   %s %.1f%%",
                game.awayName,
                latest.awayWinProb() * 100f,
                game.homeName,
                latest.homeWinProb() * 100f);
        TextView tvNums = makeText(wpSummary, 13f, theme.textSecondary, true);
        ProStudioUi.applyTabularSans(tvNums, 0.02f);
        card.addView(tvNums);

        if (winProbExpanded || isFourthDown) {
            card.addView(spaceV(10));
            Wave4ProSuite.WinProbabilityChartView chart =
                    new Wave4ProSuite.WinProbabilityChartView(this);
            chart.bindGame(game);
            card.addView(chart, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(148)));

            Wave4ProSuite.FourthDownAdvice adv =
                    Wave4ProSuite.evaluateFourthDownCoach(game, lvl, windMph);
            card.addView(spaceV(10));

            LinearLayout recBox = new LinearLayout(this);
            recBox.setOrientation(LinearLayout.VERTICAL);
            recBox.setPadding(dp(14), dp(11), dp(14), dp(11));
            recBox.setBackground(UiTheme.roundedShape(
                    this,
                    isFourthDown ? UiTheme.withAlpha(GOLD_BANNER_BG, 38) : theme.glassTileBg,
                    18f,
                    isFourthDown ? GOLD_BANNER_BG : theme.glassRimStroke,
                    isFourthDown ? 1.8f : 1f));

            TextView recHeadline = makeText(
                    (isFourthDown ? "★ 4TH DOWN CALL: " : "Situational Model: ")
                            + adv.recommendedAction
                            + String.format(Locale.US, "  (+%.1f%% WP)", adv.edgePct),
                    13.5f,
                    isFourthDown ? GOLD_BANNER_BG : theme.textPrimary,
                    true);
            ProStudioUi.applyTabularSans(recHeadline, 0.01f);
            recBox.addView(recHeadline);
            recBox.addView(spaceV(3));
            recBox.addView(makeText(adv.rationale, 11.5f, theme.textSecondary, false));

            String breakdown = String.format(
                    Locale.US,
                    "Go: %.1f%% WP (%.0f%% conv)  •  %s: %.1f%% WP%s",
                    adv.goWinProbPct,
                    adv.goConversionPct,
                    adv.puntLabel,
                    adv.puntWinProbPct,
                    adv.fgAllowed
                            ? String.format(Locale.US, "  •  FG: %.1f%% WP (%.0f%% make)",
                                    adv.fgWinProbPct, adv.fgMakePct)
                            : "");
            recBox.addView(spaceV(4));
            TextView tvBreak = makeText(breakdown, 11f, theme.primary, true);
            ProStudioUi.applyTabularSans(tvBreak, 0f);
            recBox.addView(tvBreak);

            card.addView(recBox);
        }

        return card;
    }

    private void showWinProbAndAnalyticsCoachSheet() {
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        final Dialog dlg = createAndroid18BottomSheet(body);

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.addView(makeText("📈 Win-Prob & 4th-Down Analytics Coach", 17.5f, theme.textPrimary, true),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        top.addView(makeTopChip("Close", theme.glassTileBg, theme.textSecondary, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dlg.dismiss();
            }
        }));
        body.addView(top);
        body.addView(spaceV(4));

        FootballRulesEngine.LevelSpec lvl = FootballRulesEngine.getLevelById(game.levelId);
        SidelineSafetyAndCastManager.WeatherSnapshot wx =
                safetyCastMgr != null ? safetyCastMgr.getCachedWeather() : null;
        int windMph = wx != null ? wx.windMph : 0;

        body.addView(makeText(
                "Calibrated for " + lvl.shortName + " (" + game.fieldLength + "-Yd Field"
                        + (lvl.noRunZones ? " • 5-Yd Flag No-Run Zones" : "")
                        + (BayflLeagueManager.hasTwentyYardWalkOffPunt(lvl.id) ? " • BAYFL +20 Walk-Off Punt" : "")
                        + (windMph > 0 ? (" • Live Wind " + windMph + " mph") : "") + ").",
                11.5f, theme.textSecondary, false));
        body.addView(spaceV(10));

        Wave4ProSuite.WinProbabilityChartView chart =
                new Wave4ProSuite.WinProbabilityChartView(this);
        chart.bindGame(game);
        body.addView(chart, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(186)));
        body.addView(spaceV(12));

        Wave4ProSuite.FourthDownAdvice adv =
                Wave4ProSuite.evaluateFourthDownCoach(game, lvl, windMph);

        LinearLayout recCard = makeGlassCard(theme.glassTileBg);
        recCard.addView(makeText(
                "★ OPTIMAL CALL: " + adv.recommendedAction
                        + String.format(Locale.US, " (+%.1f%% Win Prob)", adv.edgePct),
                15.5f, GOLD_BANNER_BG, true));
        recCard.addView(spaceV(4));
        recCard.addView(makeText(adv.rationale, 12.5f, theme.textPrimary, false));
        recCard.addView(spaceV(10));

        recCard.addView(makeAnalyticsDecisionBar(
                "1. GO FOR IT (" + String.format(Locale.US, "%.0f%% conversion odds", adv.goConversionPct) + ")",
                adv.goWinProbPct,
                adv.recommendedAction.startsWith("GO")));
        recCard.addView(spaceV(8));
        recCard.addView(makeAnalyticsDecisionBar(
                "2. " + adv.puntLabel,
                adv.puntWinProbPct,
                adv.recommendedAction.contains("PUNT")));
        recCard.addView(spaceV(8));
        if (adv.fgAllowed) {
            recCard.addView(makeAnalyticsDecisionBar(
                    "3. " + adv.fgLabel + String.format(Locale.US, " (%.0f%% make odds)", adv.fgMakePct),
                    adv.fgWinProbPct,
                    adv.recommendedAction.startsWith("FIELD GOAL")));
        } else {
            recCard.addView(makeText(
                    "3. " + adv.fgLabel + " — Field goal kicks are disabled in " + lvl.shortName + ".",
                    11.5f, theme.textSecondary, false));
        }

        body.addView(recCard);
        dlg.show();
    }

    private View makeAnalyticsDecisionBar(String title, float wpPct, boolean isRecommended) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(12), dp(10), dp(12), dp(10));
        box.setBackground(UiTheme.roundedShape(
                this,
                isRecommended ? theme.primaryContainer : theme.glassCardBg,
                16f,
                isRecommended ? GOLD_BANNER_BG : theme.glassRimStroke,
                isRecommended ? 1.8f : 1f));

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.addView(makeText(
                (isRecommended ? "✓ " : "") + title,
                12.5f,
                isRecommended ? theme.onPrimaryContainer : theme.textPrimary,
                true),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView pctTv = makeText(
                String.format(Locale.US, "%.1f%% WP", wpPct),
                13.5f,
                isRecommended ? GOLD_BANNER_BG : theme.primary,
                true);
        ProStudioUi.applyTabularSans(pctTv, 0.01f);
        row.addView(pctTv);
        box.addView(row);
        return box;
    }

    private void showHolographicTradingCardSheet(GameState.RosterPlayer initialPlayer) {
        final List<GameState.RosterPlayer> savedPlayers = dbHelper.listFamilyPlayers();
        final List<SidelineDatabaseHelper.SavedGameSummary> savedGames = dbHelper.listSavedGames();

        final GameState.RosterPlayer[] selectedHolder = new GameState.RosterPlayer[1];
        if (initialPlayer != null) {
            selectedHolder[0] = initialPlayer;
        } else if (!savedPlayers.isEmpty()) {
            selectedHolder[0] = savedPlayers.get(0);
        } else {
            selectedHolder[0] = new GameState.RosterPlayer(
                    -1, "Family MVP", "12", "QB / WR", "Offense", scoringTargetSide, game.levelId);
        }

        final LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        final Dialog dlg = createAndroid18BottomSheet(body);
        dlg.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() {
            @Override
            public void onDismiss(android.content.DialogInterface d) {
                activeCardPhotoLoadedCallback = null;
            }
        });

        final Runnable[] renderStudio = new Runnable[1];
        renderStudio[0] = new Runnable() {
            @Override
            public void run() {
                body.removeAllViews();
                final GameState.RosterPlayer curPl = selectedHolder[0];
                final Wave4ProSuite.AthleteCardStats cardStats =
                        Wave4ProSuite.buildAthleteCardStats(game, savedGames, curPl);
                final String photoKey = curPl.name + "_" + curPl.jersey;
                final Bitmap savedPhoto =
                        Wave4ProSuite.loadSavedCardPhotoOrNull(MainActivity.this, photoKey);

                LinearLayout top = new LinearLayout(MainActivity.this);
                top.setOrientation(LinearLayout.HORIZONTAL);
                top.setGravity(Gravity.CENTER_VERTICAL);
                top.addView(makeText("✨ Holographic Foil Trading Cards", 17.5f, theme.textPrimary, true),
                        new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                top.addView(makeTopChip("Close", theme.glassTileBg, theme.textSecondary, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        dlg.dismiss();
                    }
                }));
                body.addView(top);
                body.addView(spaceV(4));
                body.addView(makeText(
                        "Drag your finger across the card to tilt the 3D holographic prism foil, tap Flip for official back-of-card scouting stats, add a Pixel photo, or share a 1080×1520 collector PNG!",
                        11.5f, theme.textSecondary, false));
                body.addView(spaceV(8));

                if (!savedPlayers.isEmpty()) {
                    HorizontalScrollView pScroll = new HorizontalScrollView(MainActivity.this);
                    pScroll.setHorizontalScrollBarEnabled(false);
                    LinearLayout pRow = new LinearLayout(MainActivity.this);
                    pRow.setOrientation(LinearLayout.HORIZONTAL);
                    for (int i = 0; i < savedPlayers.size(); i++) {
                        final GameState.RosterPlayer candidate = savedPlayers.get(i);
                        boolean active = candidate.name.equals(curPl.name)
                                && candidate.jersey.equals(curPl.jersey);
                        if (i > 0) pRow.addView(spaceH(6));
                        pRow.addView(makeTopChip(
                                candidate.displayTag(),
                                active ? GOLD_BANNER_BG : theme.glassTileBg,
                                active ? GOLD_BANNER_FG : theme.textPrimary,
                                new View.OnClickListener() {
                                    @Override
                                    public void onClick(View v) {
                                        selectedHolder[0] = candidate;
                                        soundEngine.triggerTick();
                                        renderStudio[0].run();
                                    }
                                }));
                    }
                    pScroll.addView(pRow);
                    body.addView(pScroll);
                    body.addView(spaceV(8));
                }

                // Quick custom name/jersey/pos override row
                LinearLayout customRow = new LinearLayout(MainActivity.this);
                customRow.setOrientation(LinearLayout.HORIZONTAL);
                final EditText etCName = makeInput("Name");
                etCName.setText(curPl.name);
                final EditText etCJersey = makeInput("#");
                etCJersey.setText(curPl.jersey);
                final EditText etCPos = makeInput("Pos");
                etCPos.setText(curPl.position);
                customRow.addView(etCName, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.3f));
                customRow.addView(spaceH(6));
                customRow.addView(etCJersey, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.55f));
                customRow.addView(spaceH(6));
                customRow.addView(etCPos, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.75f));
                customRow.addView(spaceH(6));
                customRow.addView(makeTopChip(
                        "away".equals(curPl.side) ? game.awayName : game.homeName,
                        theme.secondaryContainer,
                        theme.onSecondaryContainer,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                String nextSide = "away".equals(curPl.side) ? "home" : "away";
                                selectedHolder[0] = new GameState.RosterPlayer(
                                        curPl.dbId,
                                        etCName.getText().toString().trim(),
                                        etCJersey.getText().toString().trim(),
                                        etCPos.getText().toString().trim(),
                                        curPl.unit,
                                        nextSide,
                                        game.levelId);
                                soundEngine.triggerTick();
                                renderStudio[0].run();
                            }
                        }));
                body.addView(customRow);
                body.addView(spaceV(6));

                body.addView(makeTopChip("↻ Apply Name / # / Position to Card", theme.glassTileBg, theme.textPrimary,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                selectedHolder[0] = new GameState.RosterPlayer(
                                        curPl.dbId,
                                        etCName.getText().toString().trim(),
                                        etCJersey.getText().toString().trim(),
                                        etCPos.getText().toString().trim(),
                                        curPl.unit,
                                        curPl.side,
                                        game.levelId);
                                soundEngine.triggerTick();
                                renderStudio[0].run();
                            }
                        }));
                body.addView(spaceV(10));

                // Interactive 3D-Tiltable Holographic Foil Card View
                final Wave4ProSuite.HolographicTradingCardView cardView =
                        new Wave4ProSuite.HolographicTradingCardView(MainActivity.this);
                cardView.bindCard(cardStats, savedPhoto);
                LinearLayout.LayoutParams cvLp =
                        new LinearLayout.LayoutParams(dp(274), dp(386));
                cvLp.gravity = Gravity.CENTER_HORIZONTAL;
                body.addView(cardView, cvLp);
                body.addView(spaceV(10));

                LinearLayout actRow = new LinearLayout(MainActivity.this);
                actRow.setOrientation(LinearLayout.HORIZONTAL);
                actRow.addView(makePillButton(
                        "🔄 Flip Front ↔ Back",
                        theme.secondaryContainer,
                        theme.onSecondaryContainer,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                soundEngine.triggerTick();
                                cardView.flipCardAnimated();
                            }
                        }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                actRow.addView(spaceH(8));
                actRow.addView(makePillButton(
                        "📷 Pick Athlete Photo",
                        theme.glassTileBg,
                        theme.textPrimary,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                pendingCardPhotoPlayerKey = photoKey;
                                activeCardPhotoLoadedCallback = renderStudio[0];
                                try {
                                    Intent pick = new Intent(Intent.ACTION_GET_CONTENT);
                                    pick.setType("image/*");
                                    startActivityForResult(
                                            Intent.createChooser(pick, "Choose Athlete Photo"),
                                            REQ_PICK_CARD_PHOTO);
                                } catch (Exception e) {
                                    toast("Photo picker unavailable on this device.");
                                }
                            }
                        }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                body.addView(actRow);
                body.addView(spaceV(8));

                body.addView(makePillButton(
                        "📤 Share 1080×1520 Foil Trading Card PNG",
                        GOLD_BANNER_BG,
                        GOLD_BANNER_FG,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                try {
                                    soundEngine.playEvent("td");
                                    Wave4ProSuite.exportAndShareTradingCardPng(
                                            MainActivity.this,
                                            cardStats,
                                            savedPhoto,
                                            cardView.isBackSide());
                                } catch (Exception e) {
                                    toast("Could not export Trading Card PNG: " + e.getMessage());
                                }
                            }
                        }));
            }
        };
        renderStudio[0].run();
        dlg.show();
    }

    // =========================================================================
    // WAVE 5 ESPN BROADCAST TRUCK & LEAGUE COMMISSIONER SUITE (v4.0.0):
    // 1. Multi-Phone "2-Parent Sideline Crew" Co-Op Sync
    // 2. Interactive 9-Zone Pass & Rush Heat-Map Spray Chart Radar + 1200x900 PNG
    // 3. Postgame Vertical 9:16 "Game Story" Auto-Recap MP4 Generator
    // 4. Season Schedule, Snack & Chain-Gang Family Duty Roster + .ics Calendar Export
    // =========================================================================

    private void showTwoParentCrewCoOpSheet() {
        final LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        final Dialog dlg = createAndroid18BottomSheet(body);
        final boolean[] pttRecording = {false};
        final String[] pttStatusMsg = {"Ready • 3s Walkie-Talkie burst or 1-tap tactical call"};

        final Runnable[] renderCrew = new Runnable[1];
        renderCrew[0] = new Runnable() {
            @Override
            public void run() {
                body.removeAllViews();
                final boolean enabled = safetyCastMgr != null && safetyCastMgr.isCrewCoOpEnabled();
                final String code = safetyCastMgr != null ? safetyCastMgr.getCrewCode() : "CREW26";
                final String role = safetyCastMgr != null ? safetyCastMgr.getCrewRole() : "spotter";
                final String myName = safetyCastMgr != null ? safetyCastMgr.getCrewMemberName() : "Dad";
                final String rosterSummary = safetyCastMgr != null
                        ? safetyCastMgr.getLatestCrewRosterSummary()
                        : "";

                LinearLayout heroBar = new LinearLayout(MainActivity.this);
                heroBar.setOrientation(LinearLayout.HORIZONTAL);
                heroBar.setGravity(Gravity.END);
                heroBar.addView(makeTopChip("Close", 0x66070D15, Color.WHITE, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        dlg.dismiss();
                    }
                }));
                body.addView(ProStudioUi.buildPhotographicHeroCard(
                        MainActivity.this,
                        R.drawable.bg_stadium_hero,
                        theme.primary,
                        "2-PHONE CO-OP  •  PUSH-TO-TALK",
                        "CREW & COACH HEADSET",
                        heroBar));
                body.addView(spaceV(10));

                LinearLayout codeCard = makeGlassCard(enabled ? theme.primaryContainer : theme.glassTileBg);
                TextView codeBadge = makeText("CREW CODE  •  " + code, 21f, GOLD_BANNER_BG, true);
                codeBadge.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
                codeBadge.setGravity(Gravity.CENTER);
                codeBadge.setPadding(dp(14), dp(10), dp(14), dp(10));
                codeBadge.setBackground(UiTheme.roundedShape(
                        MainActivity.this, 0xCC101720, 16f, GOLD_BANNER_BG, 1.5f));
                codeCard.addView(codeBadge);
                codeCard.addView(spaceV(8));

                String crewStatus = enabled
                        ? (rosterSummary.isEmpty()
                                ? ("LIVE as " + myName + "  •  Partner joins " + code)
                                : ("CONNECTED  •  " + rosterSummary))
                        : "PAUSED  •  Select role & enable Co-Op";
                codeCard.addView(makeText(
                        crewStatus,
                        12f,
                        enabled ? theme.onPrimaryContainer : theme.textSecondary,
                        true));
                codeCard.addView(spaceV(10));

                LinearLayout toggleRow = new LinearLayout(MainActivity.this);
                toggleRow.setOrientation(LinearLayout.HORIZONTAL);
                toggleRow.addView(makePillButton(
                        enabled ? "Crew Co-Op ON" : "Enable Co-Op",
                        enabled ? theme.primary : GOLD_BANNER_BG,
                        enabled ? theme.onPrimary : GOLD_BANNER_FG,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                if (safetyCastMgr == null) return;
                                boolean next = !safetyCastMgr.isCrewCoOpEnabled();
                                safetyCastMgr.setCrewCoOpEnabled(next, game, gameClockRunning);
                                clockHandler.removeCallbacks(crewCoOpPollTick);
                                if (next) {
                                    clockHandler.postDelayed(crewCoOpPollTick, 1200L);
                                    toast("Crew Co-Op ON • Code " + safetyCastMgr.getCrewCode());
                                } else {
                                    toast("Crew Co-Op paused");
                                }
                                soundEngine.triggerTick();
                                renderCurrentTab();
                                renderCrew[0].run();
                            }
                        }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                toggleRow.addView(spaceH(8));
                toggleRow.addView(makePillButton("Invite", theme.secondaryContainer, theme.onSecondaryContainer,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                Intent send = new Intent(Intent.ACTION_SEND);
                                send.setType("text/plain");
                                send.putExtra(
                                        Intent.EXTRA_TEXT,
                                        "Join my Sideline Family Co-Op Crew & Headset!\n"
                                                + "Matchup: " + game.awayName + " vs " + game.homeName + "\n"
                                                + "Crew Code: " + code + "\n"
                                                + "Open Sideline Family → Command Center → Crew & Headset (or https://sideline-family.cloud.run ) and enter "
                                                + code);
                                startActivity(Intent.createChooser(send, "Text Crew Code to Co-Parent"));
                            }
                        }));
                toggleRow.addView(spaceH(6));
                toggleRow.addView(makePillButton("New", theme.glassCardBg, theme.textPrimary,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                if (safetyCastMgr != null) {
                                    safetyCastMgr.regenerateCrewCode();
                                    if (safetyCastMgr.isCrewCoOpEnabled()) {
                                        safetyCastMgr.pushCrewCoOpStateAsync(game, gameClockRunning);
                                    }
                                    soundEngine.triggerTick();
                                    renderCrew[0].run();
                                }
                            }
                        }));
                codeCard.addView(toggleRow);
                body.addView(codeCard);
                body.addView(spaceV(10));

                // Wave 6 Pillar 3: Push-to-Talk Coach Headset Walkie-Talkie Card
                LinearLayout pttCard = makeGlassCard(theme.glassTileBg);
                pttCard.addView(makeSectionMicroKicker("PUSH-TO-TALK COACH HEADSET"));
                pttCard.addView(spaceV(6));
                pttCard.addView(makeText(pttStatusMsg[0], 11.8f, theme.textSecondary, true));
                pttCard.addView(spaceV(8));

                final Runnable startVoiceBurst = new Runnable() {
                    @Override
                    public void run() {
                        if (pttRecording[0] || safetyCastMgr == null) return;
                        if (!safetyCastMgr.isCrewCoOpEnabled()) {
                            safetyCastMgr.setCrewCoOpEnabled(true, game, gameClockRunning);
                            clockHandler.removeCallbacks(crewCoOpPollTick);
                            clockHandler.postDelayed(crewCoOpPollTick, 1200L);
                        }
                        pttRecording[0] = true;
                        pttStatusMsg[0] = "ON AIR  •  Recording 3.0s voice burst...";
                        if (dlg.isShowing()) renderCrew[0].run();

                        Wave6ProSuite.recordThreeSecondWavBase64Async(
                                new Wave6ProSuite.PttRecordCallback() {
                                    @Override
                                    public void onRecorded(String wavBase64) {
                                        pttStatusMsg[0] = "Transmitting headset audio to " + code + "...";
                                        if (dlg.isShowing()) renderCrew[0].run();
                                        safetyCastMgr.sendCrewPttBurstAsync(
                                                wavBase64,
                                                "audio/wav",
                                                "",
                                                new Runnable() {
                                                    @Override
                                                    public void run() {
                                                        pttRecording[0] = false;
                                                        pttStatusMsg[0] = "Sent 3s voice burst to Crew " + code;
                                                        if (dlg.isShowing()) renderCrew[0].run();
                                                    }
                                                });
                                    }

                                    @Override
                                    public void onError(String message) {
                                        pttRecording[0] = false;
                                        pttStatusMsg[0] = "Mic error: " + message;
                                        if (dlg.isShowing()) renderCrew[0].run();
                                    }
                                });
                    }
                };

                TextView btnPttMic = makePillButton(
                        pttRecording[0] ? "ON AIR • RECORDING 3s..." : "Transmit 3s Voice Burst",
                        pttRecording[0] ? theme.errorContainer : GOLD_BANNER_BG,
                        pttRecording[0] ? theme.onErrorContainer : GOLD_BANNER_FG,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                if (pttRecording[0]) return;
                                if (Build.VERSION.SDK_INT >= 23
                                        && checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                                                != PackageManager.PERMISSION_GRANTED) {
                                    pendingPttAfterMicGrant = startVoiceBurst;
                                    requestPermissions(
                                            new String[] {Manifest.permission.RECORD_AUDIO},
                                            REQ_MIC_PTT);
                                    return;
                                }
                                startVoiceBurst.run();
                            }
                        });
                ProStudioUi.attachStartIcon(
                        MainActivity.this,
                        btnPttMic,
                        ProStudioUi.ICON_HEADSET,
                        pttRecording[0] ? theme.onErrorContainer : GOLD_BANNER_FG,
                        16f,
                        6f);
                pttCard.addView(btnPttMic);
                pttCard.addView(spaceV(8));

                final String[] quickCalls = {
                    "Sub Rotation Next Whistle",
                    "Clock Stop on 1st Down",
                    "Watch Sweep Left",
                    "Red Zone Alert"
                };
                for (int q = 0; q < quickCalls.length; q += 2) {
                    LinearLayout qRow = new LinearLayout(MainActivity.this);
                    qRow.setOrientation(LinearLayout.HORIZONTAL);
                    for (int k = 0; k < 2 && (q + k) < quickCalls.length; k++) {
                        if (k > 0) qRow.addView(spaceH(6));
                        final String callTxt = quickCalls[q + k];
                        TextView qcBtn = makeTopChip(
                                callTxt,
                                theme.glassCardBg,
                                theme.textPrimary,
                                new View.OnClickListener() {
                                    @Override
                                    public void onClick(View v) {
                                        if (safetyCastMgr == null) return;
                                        if (!safetyCastMgr.isCrewCoOpEnabled()) {
                                            safetyCastMgr.setCrewCoOpEnabled(true, game, gameClockRunning);
                                            clockHandler.removeCallbacks(crewCoOpPollTick);
                                            clockHandler.postDelayed(crewCoOpPollTick, 1200L);
                                        }
                                        Wave6ProSuite.playWalkieTalkieChirp();
                                        pttStatusMsg[0] = "Sent tactical call: " + callTxt;
                                        safetyCastMgr.sendCrewPttBurstAsync(
                                                "",
                                                "",
                                                callTxt,
                                                new Runnable() {
                                                    @Override
                                                    public void run() {
                                                        if (dlg.isShowing()) renderCrew[0].run();
                                                    }
                                                });
                                    }
                                });
                        qRow.addView(qcBtn, new LinearLayout.LayoutParams(
                                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                    }
                    pttCard.addView(qRow);
                    if (q + 2 < quickCalls.length) pttCard.addView(spaceV(6));
                }
                body.addView(pttCard);
                body.addView(spaceV(10));

                // Role Split Selector Card
                LinearLayout roleCard = makeGlassCard(theme.glassTileBg);
                roleCard.addView(makeSectionMicroKicker("CREW ROLE & CALLSIGN"));
                roleCard.addView(spaceV(6));

                final String[][] roles = {
                    {"spotter", "Play & Score Spotter", "Touchdowns, PATs, Yardage, Downs & Snaps"},
                    {"clock", "Clock & Period Operator", "Game Clock, Quarters/Halves & Timeouts"},
                    {"all", "Full Co-Captain", "Two-way Plays & Clocks"}
                };
                for (final String[] r : roles) {
                    boolean active = r[0].equals(role);
                    LinearLayout rBox = new LinearLayout(MainActivity.this);
                    rBox.setOrientation(LinearLayout.VERTICAL);
                    rBox.setPadding(dp(12), dp(9), dp(12), dp(9));
                    rBox.setBackground(UiTheme.roundedShape(
                            MainActivity.this,
                            active ? theme.secondaryContainer : theme.glassCardBg,
                            16f,
                            active ? GOLD_BANNER_BG : theme.glassRimStroke,
                            active ? 1.8f : 1f));
                    rBox.addView(makeText(
                            (active ? "✓ " : "") + r[1],
                            13.5f,
                            active ? theme.onSecondaryContainer : theme.textPrimary,
                            true));
                    rBox.addView(makeText(
                            r[2],
                            11f,
                            active ? theme.onSecondaryContainer : theme.textSecondary,
                            false));
                    rBox.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            if (safetyCastMgr != null) {
                                safetyCastMgr.setCrewRole(r[0]);
                                if (safetyCastMgr.isCrewCoOpEnabled()) {
                                    safetyCastMgr.pushCrewCoOpStateAsync(game, gameClockRunning);
                                }
                                soundEngine.triggerTick();
                                renderCrew[0].run();
                            }
                        }
                    });
                    roleCard.addView(rBox);
                    roleCard.addView(spaceV(6));
                }

                final EditText etName = makeInput("Callsign (Dad, Mom, Coach Mike)");
                etName.setText(myName);
                LinearLayout nameRow = new LinearLayout(MainActivity.this);
                nameRow.setOrientation(LinearLayout.HORIZONTAL);
                nameRow.addView(etName, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                nameRow.addView(spaceH(8));
                nameRow.addView(makePillButton("Save", theme.primaryContainer, theme.onPrimaryContainer,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                if (safetyCastMgr != null) {
                                    safetyCastMgr.setCrewMemberName(etName.getText().toString());
                                    if (safetyCastMgr.isCrewCoOpEnabled()) {
                                        safetyCastMgr.pushCrewCoOpStateAsync(game, gameClockRunning);
                                    }
                                    soundEngine.triggerTick();
                                    toast("Callsign: " + safetyCastMgr.getCrewMemberName());
                                    renderCrew[0].run();
                                }
                            }
                        }));
                roleCard.addView(spaceV(4));
                roleCard.addView(nameRow);
                roleCard.addView(spaceV(8));

                final EditText etJoin = makeInput("Join Partner's 6-Char Crew Code");
                LinearLayout joinRow = new LinearLayout(MainActivity.this);
                joinRow.setOrientation(LinearLayout.HORIZONTAL);
                joinRow.addView(etJoin, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                joinRow.addView(spaceH(8));
                joinRow.addView(makePillButton("Join", GOLD_BANNER_BG, GOLD_BANNER_FG,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                if (safetyCastMgr != null
                                        && safetyCastMgr.setCrewCode(etJoin.getText().toString())) {
                                    safetyCastMgr.setCrewCoOpEnabled(true, null, gameClockRunning);
                                    clockHandler.removeCallbacks(crewCoOpPollTick);
                                    clockHandler.post(crewCoOpPollTick);
                                    soundEngine.triggerTick();
                                    toast("Joined Crew " + safetyCastMgr.getCrewCode());
                                    renderCurrentTab();
                                    renderCrew[0].run();
                                } else {
                                    toast("Enter a valid 4–10 character Crew Code.");
                                }
                            }
                        }));
                roleCard.addView(joinRow);
                body.addView(roleCard);
            }
        };
        renderCrew[0].run();
        dlg.show();
    }

    private void showSprayTendencyRadarSheet() {
        final LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        final Dialog dlg = createAndroid18BottomSheet(body);

        final String[] targetSide = {scoringTargetSide};
        final String[] filterMode = {"all"}; // "all" | "pass" | "rush"
        final String[] tapKind = {"pass_comp"}; // "pass_comp" | "pass_td" | "pass_inc" | "rush" | "rush_td"
        final boolean[] syncToScoreboard = {false};

        final Runnable[] renderRadar = new Runnable[1];
        renderRadar[0] = new Runnable() {
            @Override
            public void run() {
                body.removeAllViews();
                final String side = targetSide[0];
                final String teamName = "home".equals(side) ? game.homeName : game.awayName;
                final int teamColor = "home".equals(side) ? game.parseHomeColor() : game.parseAwayColor();
                final Wave5BroadcastSuite.ZoneSummary sum =
                        Wave5BroadcastSuite.computeSpraySummary(MainActivity.this, game, side, filterMode[0]);

                LinearLayout top = new LinearLayout(MainActivity.this);
                top.setOrientation(LinearLayout.HORIZONTAL);
                top.setGravity(Gravity.CENTER_VERTICAL);
                top.addView(makeText("🎯 Pass & Rush Tendency Radar", 17.5f, theme.textPrimary, true),
                        new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                top.addView(makeTopChip("Close", theme.glassTileBg, theme.textSecondary, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        dlg.dismiss();
                    }
                }));
                body.addView(top);
                body.addView(spaceV(4));
                body.addView(makeText(
                        "Tap any of the 9 Next-Gen turf zones to chart pass completions, incompletions, runs & TDs — or share a 1200×900 Halftime Scouting PNG!",
                        11.5f, theme.textSecondary, false));
                body.addView(spaceV(8));

                // Team + Filter Row
                HorizontalScrollView filterScroll = new HorizontalScrollView(MainActivity.this);
                filterScroll.setHorizontalScrollBarEnabled(false);
                LinearLayout fRow = new LinearLayout(MainActivity.this);
                fRow.setOrientation(LinearLayout.HORIZONTAL);
                fRow.addView(makeTopChip(
                        game.awayName,
                        "away".equals(side) ? theme.primary : theme.glassTileBg,
                        "away".equals(side) ? theme.onPrimary : theme.textPrimary,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                targetSide[0] = "away";
                                soundEngine.triggerTick();
                                renderRadar[0].run();
                            }
                        }));
                fRow.addView(spaceH(6));
                fRow.addView(makeTopChip(
                        game.homeName,
                        "home".equals(side) ? theme.primary : theme.glassTileBg,
                        "home".equals(side) ? theme.onPrimary : theme.textPrimary,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                targetSide[0] = "home";
                                soundEngine.triggerTick();
                                renderRadar[0].run();
                            }
                        }));
                fRow.addView(spaceH(10));

                final String[][] filters = {{"all", "All Plays"}, {"pass", "Pass Only"}, {"rush", "Rush Only"}};
                for (final String[] fl : filters) {
                    boolean fAct = fl[0].equals(filterMode[0]);
                    fRow.addView(makeTopChip(
                            fl[1],
                            fAct ? theme.secondaryContainer : theme.glassTileBg,
                            fAct ? theme.onSecondaryContainer : theme.textSecondary,
                            new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    filterMode[0] = fl[0];
                                    soundEngine.triggerTick();
                                    renderRadar[0].run();
                                }
                            }));
                    fRow.addView(spaceH(6));
                }
                filterScroll.addView(fRow);
                body.addView(filterScroll);
                body.addView(spaceV(8));

                // Tap-to-Chart Play Type Selector
                HorizontalScrollView kindScroll = new HorizontalScrollView(MainActivity.this);
                kindScroll.setHorizontalScrollBarEnabled(false);
                LinearLayout kRow = new LinearLayout(MainActivity.this);
                kRow.setOrientation(LinearLayout.HORIZONTAL);
                final String[][] kinds = {
                    {"pass_comp", "✓ Pass Comp"},
                    {"rush", "🏃 Rush Gain"},
                    {"pass_inc", "✕ Incomplete"},
                    {"pass_td", "🏈 Pass TD"},
                    {"rush_td", "🏈 Rush TD"}
                };
                for (final String[] kd : kinds) {
                    boolean kAct = kd[0].equals(tapKind[0]);
                    kRow.addView(makeTopChip(
                            kd[1],
                            kAct ? GOLD_BANNER_BG : theme.glassTileBg,
                            kAct ? GOLD_BANNER_FG : theme.textPrimary,
                            new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    tapKind[0] = kd[0];
                                    soundEngine.triggerTick();
                                    renderRadar[0].run();
                                }
                            }));
                    kRow.addView(spaceH(6));
                }
                kindScroll.addView(kRow);
                body.addView(kindScroll);
                body.addView(spaceV(6));

                CheckBox cbSync = new CheckBox(MainActivity.this);
                cbSync.setText("Also log tapped zone play to live Scoreboard & Field");
                cbSync.setTextColor(theme.textSecondary);
                cbSync.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
                cbSync.setChecked(syncToScoreboard[0]);
                cbSync.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        syncToScoreboard[0] = ((CheckBox) v).isChecked();
                    }
                });
                body.addView(cbSync);
                body.addView(spaceV(6));

                // 9-Zone Interactive Turf Radar View
                Wave5BroadcastSuite.SprayRadarTurfView radarView =
                        new Wave5BroadcastSuite.SprayRadarTurfView(MainActivity.this);
                radarView.bindSummary(sum, teamName, teamColor);
                radarView.setOnZoneTappedListener(new Wave5BroadcastSuite.SprayRadarTurfView.OnZoneTappedListener() {
                    @Override
                    public void onZoneTapped(int zoneIndex) {
                        String k = tapKind[0];
                        int yds = Wave5BroadcastSuite.defaultYardsForZone(zoneIndex, k);
                        Wave5BroadcastSuite.appendSprayEvent(
                                MainActivity.this,
                                new Wave5BroadcastSuite.SprayEvent(side, zoneIndex, k, yds));
                        String zTitle = Wave5BroadcastSuite.zoneTitle(zoneIndex);

                        if (syncToScoreboard[0]) {
                            scoringTargetSide = side;
                            if ("pass_td".equals(k)) {
                                recordScoringOrHighlightPlay(side, 6, "Pass TD (" + zTitle + ")", true);
                            } else if ("rush_td".equals(k)) {
                                recordScoringOrHighlightPlay(side, 6, "Rush TD (" + zTitle + ")", true);
                            } else if ("pass_inc".equals(k)) {
                                recordScoringOrHighlightPlay(side, 0, "Incomplete Pass (" + zTitle + ")", false);
                            } else {
                                game.possession = side;
                                String pLbl = ("rush".equals(k) ? "Run +" : "Pass +") + yds + "y (" + zTitle + ")";
                                adjustBallYards(yds, false, pLbl);
                            }
                        } else {
                            soundEngine.triggerTick();
                            toast("Charted " + zTitle + " for " + teamName);
                        }
                        renderRadar[0].run();
                    }
                });
                body.addView(radarView, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, dp(296)));
                body.addView(spaceV(8));

                // Scouting Tip Card
                LinearLayout tipBox = makeGlassCard(theme.glassTileBg);
                tipBox.addView(makeText(sum.scoutingInsight, 12.5f, theme.textPrimary, true));
                body.addView(tipBox);
                body.addView(spaceV(10));

                LinearLayout actRow = new LinearLayout(MainActivity.this);
                actRow.setOrientation(LinearLayout.HORIZONTAL);
                actRow.addView(makePillButton(
                        "🖼 Share 1200×900 Scouting PNG",
                        GOLD_BANNER_BG,
                        GOLD_BANNER_FG,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                try {
                                    soundEngine.triggerTick();
                                    Wave5BroadcastSuite.exportAndShareSprayRadarPng(
                                            MainActivity.this, game, sum, side);
                                } catch (Exception e) {
                                    toast("Could not export Tendency Radar PNG: " + e.getMessage());
                                }
                            }
                        }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                actRow.addView(spaceH(8));
                actRow.addView(makePillButton(
                        "Clear",
                        theme.errorContainer,
                        theme.onErrorContainer,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                Wave5BroadcastSuite.clearSprayEventsForSide(MainActivity.this, side);
                                soundEngine.triggerTick();
                                toast("Cleared manual chart for " + teamName);
                                renderRadar[0].run();
                            }
                        }));
                body.addView(actRow);
            }
        };
        renderRadar[0].run();
        dlg.show();
    }

    private void showGameStoryReelGeneratorSheet() {
        final LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        final Dialog dlg = createAndroid18BottomSheet(body);

        final boolean[] encoding = {false};
        final int[] progressPct = {0};
        final File[] readyMp4 = {null};
        final String[] statusMsg = {
            "Ready to render a 720×1280 vertical 9:16 H.264 MP4 stitching your Matchup Score Count-Up, Animated Win-Probability Curve & Top Drives, and Shimmering Foil MVP Card!"
        };

        final Runnable[] renderStory = new Runnable[1];
        renderStory[0] = new Runnable() {
            @Override
            public void run() {
                body.removeAllViews();

                LinearLayout top = new LinearLayout(MainActivity.this);
                top.setOrientation(LinearLayout.HORIZONTAL);
                top.setGravity(Gravity.CENTER_VERTICAL);
                top.addView(makeText("🎬 9:16 Game Story Auto-Recap MP4", 17.5f, theme.textPrimary, true),
                        new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                top.addView(makeTopChip("Close", theme.glassTileBg, theme.textSecondary, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        dlg.dismiss();
                    }
                }));
                body.addView(top);
                body.addView(spaceV(4));
                body.addView(makeText(
                        "One tap renders an ESPN/SportsCenter-style vertical 9:16 video ready for Family Group Texts, Instagram Reels, YouTube Shorts, or Google Photos!",
                        11.5f, theme.textSecondary, false));
                body.addView(spaceV(10));

                LinearLayout scenesCard = makeGlassCard(theme.glassTileBg);
                scenesCard.addView(makeText("Included 3-Act Broadcast Storyboard (8.0s • 720×1280 HD)", 13f, GOLD_BANNER_BG, true));
                scenesCard.addView(spaceV(6));
                scenesCard.addView(makeText(
                        "• Scene 1 (0–2.6s): Kinetic Team Shield Crests & Animated Score Count-Up ("
                                + game.awayName + " " + game.awayScore + " – " + game.homeScore + " " + game.homeName + ")\n"
                                + "• Scene 2 (2.6–5.3s): Live Animated Win-Probability Curve & Top 3 Scoring Drives\n"
                                + "• Scene 3 (5.3–8.0s): Shimmering 3D Holographic Foil Player-of-the-Game Trading Card\n"
                                + "• Persistent Lower-Third: Official Broadcast Scorebug across all frames",
                        12f, theme.textPrimary, false));
                body.addView(scenesCard);
                body.addView(spaceV(10));

                LinearLayout statusCard = makeGlassCard(readyMp4[0] != null ? theme.primaryContainer : theme.glassCardBg);
                statusCard.addView(makeText(
                        encoding[0]
                                ? ("⏳ Rendering Hardware H.264 9:16 MP4... " + progressPct[0] + "%")
                                : statusMsg[0],
                        12.5f,
                        readyMp4[0] != null ? theme.onPrimaryContainer : theme.textPrimary,
                        true));
                body.addView(statusCard);
                body.addView(spaceV(10));

                TextView btnGen = makePillButton(
                        encoding[0]
                                ? ("Rendering " + progressPct[0] + "%...")
                                : "🎬 Generate 8s Vertical 9:16 Game Story MP4",
                        GOLD_BANNER_BG,
                        GOLD_BANNER_FG,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                if (encoding[0]) return;
                                encoding[0] = true;
                                progressPct[0] = 0;
                                readyMp4[0] = null;
                                soundEngine.triggerTick();
                                renderStory[0].run();

                                final GameState snap = GameState.fromJsonString(game.toJsonString());
                                final List<SidelineDatabaseHelper.SavedGameSummary> saved = dbHelper.listSavedGames();
                                final List<GameState.RosterPlayer> roster = dbHelper.listFamilyPlayers();

                                Wave5BroadcastSuite.encodeGameStoryReelMp4Async(
                                        MainActivity.this,
                                        snap,
                                        saved,
                                        roster,
                                        new Wave5BroadcastSuite.StoryReelCallback() {
                                            @Override
                                            public void onProgress(int percent) {
                                                progressPct[0] = percent;
                                                if (dlg.isShowing()) renderStory[0].run();
                                            }

                                            @Override
                                            public void onFinished(File mp4File) {
                                                encoding[0] = false;
                                                readyMp4[0] = mp4File;
                                                statusMsg[0] = "✅ 9:16 Game Story MP4 Ready ("
                                                        + (mp4File.length() / 1024) + " KB) — tap Share below!";
                                                soundEngine.playEvent("td");
                                                if (dlg.isShowing()) renderStory[0].run();
                                            }

                                            @Override
                                            public void onError(String message) {
                                                encoding[0] = false;
                                                statusMsg[0] = "⚠ " + message;
                                                if (dlg.isShowing()) renderStory[0].run();
                                            }
                                        });
                            }
                        });
                btnGen.setAlpha(encoding[0] ? 0.55f : 1f);
                body.addView(btnGen);

                if (readyMp4[0] != null) {
                    body.addView(spaceV(8));
                    body.addView(makePillButton(
                            "📤 Share Reels / Shorts / Family SMS MP4",
                            theme.primary,
                            theme.onPrimary,
                            new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    shareSharedMediaFile(
                                            readyMp4[0],
                                            "video/mp4",
                                            "🏈 " + game.awayName + " " + game.awayScore + " – "
                                                    + game.homeScore + " " + game.homeName + " (Game Story)");
                                }
                            }));
                }
            }
        };
        renderStory[0].run();
        dlg.show();
    }

    private void showSeasonScheduleAndDutiesSheet() {
        final LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        final Dialog dlg = createAndroid18BottomSheet(body);

        final List<Wave5BroadcastSuite.ScheduleWeekEntry> schedule =
                new ArrayList<>(Wave5BroadcastSuite.loadSeasonSchedule(this, game));
        final List<BayflLeagueManager.BayflClub> bayflClubs = BayflLeagueManager.loadClubs(this);
        final boolean[] showAddForm = {false};
        final boolean[] formIsHome = {true};
        final String[] formColorHex = {"#0E4D92"};

        final Runnable[] renderSched = new Runnable[1];
        renderSched[0] = new Runnable() {
            @Override
            public void run() {
                body.removeAllViews();
                final String myTeam = game.homeName != null && !game.homeName.isEmpty()
                        ? game.homeName
                        : "Home Team";
                final FootballRulesEngine.LevelSpec lvl = FootballRulesEngine.getLevelById(game.levelId);

                LinearLayout top = new LinearLayout(MainActivity.this);
                top.setOrientation(LinearLayout.HORIZONTAL);
                top.setGravity(Gravity.CENTER_VERTICAL);
                top.addView(makeText("📅 Season Schedule & Family Duties", 17.5f, theme.textPrimary, true),
                        new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                top.addView(makeTopChip("Close", theme.glassTileBg, theme.textSecondary, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        dlg.dismiss();
                    }
                }));
                body.addView(top);
                body.addView(spaceV(4));
                body.addView(makeText(
                        "Manage weekly opponents, kickoff times, 🍊 Halftime Snack Families & ⛓ Chain-Gang Volunteers — load any week onto the Scoreboard in 1 tap or export an official .ics to Google Calendar!",
                        11.5f, theme.textSecondary, false));
                body.addView(spaceV(10));

                // Top Action Strip: Export .ics + Remove From Google Calendar (.ics Cancel)
                if (!schedule.isEmpty()) {
                    LinearLayout topActions = new LinearLayout(MainActivity.this);
                    topActions.setOrientation(LinearLayout.HORIZONTAL);
                    topActions.addView(makePillButton(
                            "Export .ics Calendar",
                            GOLD_BANNER_BG,
                            GOLD_BANNER_FG,
                            new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    try {
                                        soundEngine.triggerTick();
                                        Wave5BroadcastSuite.exportSeasonScheduleIcsAndShare(
                                                MainActivity.this, myTeam, lvl.fullName, schedule);
                                    } catch (Exception e) {
                                        toast("Could not export .ics file: " + e.getMessage());
                                    }
                                }
                            }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                    topActions.addView(spaceH(8));
                    topActions.addView(makePillButton(
                            "Share Duty Text",
                            theme.secondaryContainer,
                            theme.onSecondaryContainer,
                            new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    String text = Wave5BroadcastSuite.buildGroupChatDutyRosterText(myTeam, schedule);
                                    Intent send = new Intent(Intent.ACTION_SEND);
                                    send.setType("text/plain");
                                    send.putExtra(Intent.EXTRA_TEXT, text);
                                    startActivity(Intent.createChooser(send, "Share Parent Group-Chat Duty Roster"));
                                }
                            }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                    body.addView(topActions);
                    body.addView(spaceV(8));
                }

                // 1-Tap Google Calendar Cleanup (.ics METHOD:CANCEL) + Clear All
                LinearLayout cleanupRow = new LinearLayout(MainActivity.this);
                cleanupRow.setOrientation(LinearLayout.HORIZONTAL);
                cleanupRow.addView(makePillButton(
                        "Remove App Events From Google Calendar (.ics)",
                        0x663B1219,
                        0xFFFFB4AB,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                try {
                                    soundEngine.triggerTick();
                                    Wave5BroadcastSuite.exportCancelCalendarIcsAndShare(
                                            MainActivity.this, myTeam, schedule);
                                } catch (Exception e) {
                                    toast("Could not create cancel .ics: " + e.getMessage());
                                }
                            }
                        }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                if (!schedule.isEmpty()) {
                    cleanupRow.addView(spaceH(6));
                    cleanupRow.addView(makeTopChip("Clear All", 0x993B1219, 0xFFFFB4AB, new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            schedule.clear();
                            Wave5BroadcastSuite.saveSeasonSchedule(MainActivity.this, schedule);
                            renderSched[0].run();
                        }
                    }));
                }
                body.addView(cleanupRow);
                body.addView(spaceV(8));

                body.addView(makePillButton(
                        showAddForm[0] ? "▴ Hide Add Week Form" : "+ Add Game Week Manually",
                        theme.primaryContainer,
                        theme.onPrimaryContainer,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                showAddForm[0] = !showAddForm[0];
                                soundEngine.triggerTick();
                                renderSched[0].run();
                            }
                        }));
                body.addView(spaceV(10));

                if (schedule.isEmpty() && !showAddForm[0]) {
                    LinearLayout emptyCard = makeGlassCard(theme.glassTileBg);
                    emptyCard.addView(makeText(
                            "No games scheduled yet. Tap + Add Game Week Manually above to enter your own games and dates.",
                            12.5f, theme.textSecondary, false));
                    body.addView(emptyCard);
                    body.addView(spaceV(8));
                }

                if (showAddForm[0]) {
                    LinearLayout addBox = makeGlassCard(theme.glassTileBg);
                    addBox.addView(makeText("Add Scheduled Matchup & Sideline Volunteers", 13.5f, GOLD_BANNER_BG, true));
                    addBox.addView(spaceV(6));

                    final EditText etOpp = makeInput("Opponent Name (or tap a BAYFL Club below)");
                    if (!bayflClubs.isEmpty()) {
                        HorizontalScrollView clubScroll = new HorizontalScrollView(MainActivity.this);
                        clubScroll.setHorizontalScrollBarEnabled(false);
                        LinearLayout clubRow = new LinearLayout(MainActivity.this);
                        clubRow.setOrientation(LinearLayout.HORIZONTAL);
                        for (final BayflLeagueManager.BayflClub club : bayflClubs) {
                            clubRow.addView(makeTopChip(
                                    club.displayName(),
                                    theme.glassCardBg,
                                    theme.textPrimary,
                                    new View.OnClickListener() {
                                        @Override
                                        public void onClick(View v) {
                                            etOpp.setText(club.displayName());
                                            formColorHex[0] = club.primaryHex;
                                            soundEngine.triggerTick();
                                        }
                                    }));
                            clubRow.addView(spaceH(6));
                        }
                        clubScroll.addView(clubRow);
                        addBox.addView(clubScroll);
                        addBox.addView(spaceV(6));
                    }
                    addBox.addView(etOpp);
                    addBox.addView(spaceV(6));

                    final EditText etDate = makeInput("Date YYYY-MM-DD");
                    final EditText etTime = makeInput("Kickoff HH:mm (e.g. 10:00)");
                    LinearLayout dtRow = new LinearLayout(MainActivity.this);
                    dtRow.setOrientation(LinearLayout.HORIZONTAL);
                    dtRow.addView(etDate, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.2f));
                    dtRow.addView(spaceH(8));
                    dtRow.addView(etTime, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.8f));
                    addBox.addView(dtRow);
                    addBox.addView(spaceV(6));

                    LinearLayout haRow = new LinearLayout(MainActivity.this);
                    haRow.setOrientation(LinearLayout.HORIZONTAL);
                    haRow.addView(makeTopChip(
                            formIsHome[0] ? "✓ Home Game (vs)" : "Home Game (vs)",
                            formIsHome[0] ? theme.primary : theme.glassCardBg,
                            formIsHome[0] ? theme.onPrimary : theme.textPrimary,
                            new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    formIsHome[0] = true;
                                    renderSched[0].run();
                                }
                            }));
                    haRow.addView(spaceH(8));
                    haRow.addView(makeTopChip(
                            !formIsHome[0] ? "✓ Away Game (@)" : "Away Game (@)",
                            !formIsHome[0] ? theme.primary : theme.glassCardBg,
                            !formIsHome[0] ? theme.onPrimary : theme.textPrimary,
                            new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    formIsHome[0] = false;
                                    renderSched[0].run();
                                }
                            }));
                    addBox.addView(haRow);
                    addBox.addView(spaceV(6));

                    final EditText etField = makeInput("Stadium / Field Location (optional)");
                    final EditText etSnacks = makeInput("Halftime Snack Family (optional)");
                    final EditText etChains = makeInput("Chain-Gang Crew (optional)");
                    final EditText etNote = makeInput("Arrival / Jersey Note (optional)");

                    addBox.addView(etField);
                    addBox.addView(spaceV(6));
                    addBox.addView(etSnacks);
                    addBox.addView(spaceV(6));
                    addBox.addView(etChains);
                    addBox.addView(spaceV(6));
                    addBox.addView(etNote);
                    addBox.addView(spaceV(8));

                    addBox.addView(makePillButton("Save Week to Season Schedule", GOLD_BANNER_BG, GOLD_BANNER_FG,
                            new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    String opp = etOpp.getText().toString().trim();
                                    if (opp.isEmpty()) {
                                        toast("Enter an opponent team name first.");
                                        return;
                                    }
                                    int nextWk = schedule.size() + 1;
                                    schedule.add(new Wave5BroadcastSuite.ScheduleWeekEntry(
                                            nextWk,
                                            etDate.getText().toString(),
                                            etTime.getText().toString(),
                                            opp,
                                            formColorHex[0],
                                            formIsHome[0],
                                            etField.getText().toString(),
                                            etSnacks.getText().toString(),
                                            etChains.getText().toString(),
                                            etNote.getText().toString()));
                                    Wave5BroadcastSuite.saveSeasonSchedule(MainActivity.this, schedule);
                                    showAddForm[0] = false;
                                    soundEngine.triggerTick();
                                    toast("Added Week " + nextWk + " vs " + opp + "!");
                                    renderSched[0].run();
                                }
                            }));
                    body.addView(addBox);
                    body.addView(spaceV(10));
                }

                // Weekly Cards List
                for (int i = 0; i < schedule.size(); i++) {
                    final int idx = i;
                    final Wave5BroadcastSuite.ScheduleWeekEntry wk = schedule.get(i);
                    LinearLayout wkCard = makeGlassCard(theme.glassTileBg);

                    LinearLayout wkHdr = new LinearLayout(MainActivity.this);
                    wkHdr.setOrientation(LinearLayout.HORIZONTAL);
                    wkHdr.setGravity(Gravity.CENTER_VERTICAL);
                    wkHdr.addView(makeText(
                            "WEEK " + wk.weekNumber + "  •  " + wk.dateIso + " @ " + wk.kickoffTime,
                            12f,
                            GOLD_BANNER_BG,
                            true), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                    wkHdr.addView(makeTopChip("✕", theme.errorContainer, theme.onErrorContainer,
                            new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    schedule.remove(idx);
                                    for (int j = 0; j < schedule.size(); j++) {
                                        schedule.get(j).weekNumber = j + 1;
                                    }
                                    Wave5BroadcastSuite.saveSeasonSchedule(MainActivity.this, schedule);
                                    soundEngine.triggerTick();
                                    renderSched[0].run();
                                }
                            }));
                    wkCard.addView(wkHdr);
                    wkCard.addView(spaceV(3));

                    String matchupTitle = wk.isHome
                            ? (myTeam + " vs " + wk.opponentName)
                            : (myTeam + " @ " + wk.opponentName);
                    wkCard.addView(makeText(matchupTitle, 16f, theme.textPrimary, true));
                    wkCard.addView(makeText("📍 " + wk.fieldLocation, 12f, theme.textSecondary, false));

                    if (!wk.snackFamily.isEmpty() || !wk.chainGangCrew.isEmpty() || !wk.carpoolNote.isEmpty()) {
                        wkCard.addView(spaceV(6));
                        StringBuilder duties = new StringBuilder();
                        if (!wk.snackFamily.isEmpty()) duties.append("🍊 Snacks: ").append(wk.snackFamily);
                        if (!wk.chainGangCrew.isEmpty()) {
                            if (duties.length() > 0) duties.append("\n");
                            duties.append("⛓ Chains: ").append(wk.chainGangCrew);
                        }
                        if (!wk.carpoolNote.isEmpty()) {
                            if (duties.length() > 0) duties.append("\n");
                            duties.append("🚗 Note: ").append(wk.carpoolNote);
                        }
                        wkCard.addView(makeText(duties.toString(), 12f, theme.textPrimary, false));
                    }
                    wkCard.addView(spaceV(8));

                    wkCard.addView(makePillButton(
                            "▶ Load Week " + wk.weekNumber + " Onto Live Scoreboard",
                            theme.primary,
                            theme.onPrimary,
                            new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    pushUndo();
                                    stopClocks();
                                    String keepMyTeam = myTeam;
                                    String keepMyColor = game.homeColorHex;
                                    if (wk.isHome) {
                                        game.homeName = keepMyTeam;
                                        game.homeColorHex = keepMyColor;
                                        game.awayName = wk.opponentName;
                                        game.awayColorHex = wk.opponentColorHex;
                                        game.awayLogoUrl = "";
                                    } else {
                                        game.awayName = keepMyTeam;
                                        game.awayColorHex = keepMyColor;
                                        game.homeName = wk.opponentName;
                                        game.homeColorHex = wk.opponentColorHex;
                                        game.homeLogoUrl = "";
                                    }
                                    game.title = "Week " + wk.weekNumber + " • " + wk.fieldLocation;
                                    dbHelper.saveActiveDraft(game);
                                    syncLockScreenAndBleacherCast();
                                    soundEngine.playEvent("whistle");
                                    dlg.dismiss();
                                    activeTab = "scoreboard";
                                    renderAllChromeAndContent();
                                    toast("Loaded Week " + wk.weekNumber + ": " + game.awayName + " at " + game.homeName + "!");
                                }
                            }));
                    body.addView(wkCard);
                    body.addView(spaceV(8));
                }
            }
        };
        renderSched[0].run();
        dlg.show();
    }

    // =========================================================================
    // WAVE 6 FLAGSHIP PRO-SPORTS SUITE (v4.1.0):
    // 1. Full-Screen Jumbotron Arena Scoreboard + Touchdown Fireworks
    // 2. Youth Athlete Combine & 40-Yd Laser Reaction Stopwatch Lab
    // 3. Interactive Visual Depth Chart / Formation Turf Board + 1200x900 PNG
    // 4. Full Season Backup Vault (.sideline.json Export & Restore)
    // =========================================================================

    private void showJumbotronArenaDialog() {
        if (activeJumbotronDialog != null && activeJumbotronDialog.isShowing()) {
            if (activeJumbotronSyncRunnable != null) activeJumbotronSyncRunnable.run();
            return;
        }
        final Dialog dlg = new Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);

        final FrameLayout root = new FrameLayout(this);
        root.setBackground(ProStudioUi.createPhotographicCardDrawable(
                this,
                R.drawable.bg_stadium_hero,
                game.parseAwayColor(),
                game.parseHomeColor(),
                0f,
                182));

        final Wave6ProSuite.JumbotronFireworksView fireworks =
                new Wave6ProSuite.JumbotronFireworksView(this);

        LinearLayout stage = new LinearLayout(this);
        stage.setOrientation(LinearLayout.VERTICAL);
        stage.setGravity(Gravity.CENTER);
        stage.setPadding(dp(20), dp(18), dp(20), dp(18));

        // Top Bar: Division Kicker + Exit
        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);

        final TextView tvDiv = makeText("", 11.5f, GOLD_BANNER_BG, true);
        ProStudioUi.applyMicroLabel(tvDiv);
        topBar.addView(tvDiv, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView btnExit = makeTopChip("Exit Arena", 0x88081018, Color.WHITE, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (getResources().getConfiguration().orientation
                        == Configuration.ORIENTATION_LANDSCAPE) {
                    jumbotronDismissedInLandscape = true;
                }
                dlg.dismiss();
            }
        });
        ProStudioUi.attachStartIcon(this, btnExit, ProStudioUi.ICON_EXIT, GOLD_BANNER_BG, 14f, 5f);
        topBar.addView(btnExit);
        stage.addView(topBar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        stage.addView(spaceV(10));

        // Main 3-Column Jumbotron Arena Grid (Away | LED Clock Island | Home)
        LinearLayout board = new LinearLayout(this);
        board.setOrientation(LinearLayout.HORIZONTAL);
        board.setGravity(Gravity.CENTER);

        // Away Column
        LinearLayout awayCol = new LinearLayout(this);
        awayCol.setOrientation(LinearLayout.VERTICAL);
        awayCol.setGravity(Gravity.CENTER);
        awayCol.setPadding(dp(12), dp(12), dp(12), dp(12));
        awayCol.setBackground(UiTheme.roundedShape(this, 0x7A070D14, 24f, 0x33FFFFFF, 1f));

        final ProStudioUi.TeamCrestView awayCrest = new ProStudioUi.TeamCrestView(this);
        awayCol.addView(awayCrest, new LinearLayout.LayoutParams(dp(56), dp(56)));
        awayCol.addView(spaceV(6));
        final TextView tvAwayName = makeText("", 15f, Color.WHITE, true);
        tvAwayName.setGravity(Gravity.CENTER);
        tvAwayName.setSingleLine(true);
        tvAwayName.setEllipsize(TextUtils.TruncateAt.END);
        ProStudioUi.applyTabularDisplay(tvAwayName, 0.03f);
        awayCol.addView(tvAwayName);

        final TextView tvAwayScore = makeText("0", 56f, Color.WHITE, true);
        tvAwayScore.setGravity(Gravity.CENTER);
        ProStudioUi.applyTabularDisplay(tvAwayScore, 0.01f);
        awayCol.addView(tvAwayScore);

        final TextView tvAwayTo = makeText("", 10.5f, 0xFFD0DCE8, true);
        ProStudioUi.applyMicroLabel(tvAwayTo);
        awayCol.addView(tvAwayTo);
        awayCol.addView(spaceV(8));

        final TextView btnAwayTd = makeTopChip("+6 TD", GOLD_BANNER_BG, GOLD_BANNER_FG,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        scoringTargetSide = "away";
                        FootballRulesEngine.LevelSpec l = FootballRulesEngine.getLevelById(game.levelId);
                        int tdPts = (!l.scoringPlays.isEmpty()) ? l.scoringPlays.get(0).points : 6;
                        recordScoringOrHighlightPlay("away", tdPts, "Touchdown", true);
                        renderAllChromeAndContent();
                    }
                });
        awayCol.addView(btnAwayTd);

        // Center LED Clock & Situation Column
        LinearLayout centerCol = new LinearLayout(this);
        centerCol.setOrientation(LinearLayout.VERTICAL);
        centerCol.setGravity(Gravity.CENTER);
        centerCol.setPadding(dp(12), dp(12), dp(12), dp(12));

        final TextView tvPeriod = makeText("", 12f, GOLD_BANNER_BG, true);
        ProStudioUi.applyMicroLabel(tvPeriod);
        centerCol.addView(tvPeriod);
        centerCol.addView(spaceV(6));

        final TextView tvBigClock = makeText("12:00", 40f, GOLD_BANNER_BG, true);
        ProStudioUi.applyTabularDisplay(tvBigClock, 0.04f);
        tvBigClock.setPadding(dp(16), dp(6), dp(16), dp(6));
        tvBigClock.setBackground(UiTheme.roundedShape(this, 0xAA04080E, 20f, 0x38FCC934, 1.4f));
        centerCol.addView(tvBigClock);
        centerCol.addView(spaceV(6));

        final TextView tvBigPlayClock = makeText("PLAY 40s", 14f, 0xFFFF945C, true);
        ProStudioUi.applyTabularDisplay(tvBigPlayClock, 0.04f);
        tvBigPlayClock.setPadding(dp(12), dp(4), dp(12), dp(4));
        tvBigPlayClock.setBackground(UiTheme.roundedShape(this, 0x9904080E, 999f, 0x26FFFFFF, 1f));
        centerCol.addView(tvBigPlayClock);
        centerCol.addView(spaceV(10));

        final TextView btnJumboClock = makePillButton(
                "Start Clock",
                theme.primary,
                theme.onPrimary,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        toggleMainClock();
                    }
                });
        centerCol.addView(btnJumboClock);

        // Home Column
        LinearLayout homeCol = new LinearLayout(this);
        homeCol.setOrientation(LinearLayout.VERTICAL);
        homeCol.setGravity(Gravity.CENTER);
        homeCol.setPadding(dp(12), dp(12), dp(12), dp(12));
        homeCol.setBackground(UiTheme.roundedShape(this, 0x7A070D14, 24f, 0x33FFFFFF, 1f));

        final ProStudioUi.TeamCrestView homeCrest = new ProStudioUi.TeamCrestView(this);
        homeCol.addView(homeCrest, new LinearLayout.LayoutParams(dp(56), dp(56)));
        homeCol.addView(spaceV(6));
        final TextView tvHomeName = makeText("", 15f, Color.WHITE, true);
        tvHomeName.setGravity(Gravity.CENTER);
        tvHomeName.setSingleLine(true);
        tvHomeName.setEllipsize(TextUtils.TruncateAt.END);
        ProStudioUi.applyTabularDisplay(tvHomeName, 0.03f);
        homeCol.addView(tvHomeName);

        final TextView tvHomeScore = makeText("0", 56f, Color.WHITE, true);
        tvHomeScore.setGravity(Gravity.CENTER);
        ProStudioUi.applyTabularDisplay(tvHomeScore, 0.01f);
        homeCol.addView(tvHomeScore);

        final TextView tvHomeTo = makeText("", 10.5f, 0xFFD0DCE8, true);
        ProStudioUi.applyMicroLabel(tvHomeTo);
        homeCol.addView(tvHomeTo);
        homeCol.addView(spaceV(8));

        final TextView btnHomeTd = makeTopChip("+6 TD", GOLD_BANNER_BG, GOLD_BANNER_FG,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        scoringTargetSide = "home";
                        FootballRulesEngine.LevelSpec l = FootballRulesEngine.getLevelById(game.levelId);
                        int tdPts = (!l.scoringPlays.isEmpty()) ? l.scoringPlays.get(0).points : 6;
                        recordScoringOrHighlightPlay("home", tdPts, "Touchdown", true);
                        renderAllChromeAndContent();
                    }
                });
        homeCol.addView(btnHomeTd);

        board.addView(awayCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        board.addView(spaceH(10));
        board.addView(centerCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.95f));
        board.addView(spaceH(10));
        board.addView(homeCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        stage.addView(board, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        stage.addView(spaceV(10));

        // Lower Marquee Bar: Down & Distance + Latest Play + Fireworks Trigger
        LinearLayout marquee = new LinearLayout(this);
        marquee.setOrientation(LinearLayout.HORIZONTAL);
        marquee.setGravity(Gravity.CENTER_VERTICAL);
        marquee.setPadding(dp(16), dp(10), dp(16), dp(10));
        marquee.setBackground(UiTheme.roundedShape(this, 0x9E050A10, 20f, 0x30FFFFFF, 1f));

        final TextView tvSituation = makeText("", 14f, Color.WHITE, true);
        ProStudioUi.applyTabularSans(tvSituation, 0.02f);
        marquee.addView(tvSituation, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        marquee.addView(makeTopChip("TD Pyro", 0x33FCC934, GOLD_BANNER_BG, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                soundEngine.triggerTick();
                fireworks.triggerBurst(game.parseAwayColor(), game.parseHomeColor());
            }
        }));
        stage.addView(marquee, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        root.addView(stage, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        root.addView(fireworks, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        dlg.setContentView(root);
        Window w = dlg.getWindow();
        if (w != null) {
            w.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        }

        final Runnable syncUi = new Runnable() {
            @Override
            public void run() {
                if (game == null) return;
                FootballRulesEngine.LevelSpec lvl = FootballRulesEngine.getLevelById(game.levelId);
                tvDiv.setText("JUMBOTRON ARENA  •  " + lvl.shortName.toUpperCase(Locale.US));
                awayCrest.bindTeam(
                        game.awayName,
                        game.parseAwayColor(),
                        game.awayLogoUrl,
                        "away".equals(game.possession));
                homeCrest.bindTeam(
                        game.homeName,
                        game.parseHomeColor(),
                        game.homeLogoUrl,
                        "home".equals(game.possession));
                tvAwayName.setText(("away".equals(game.possession) ? "● " : "")
                        + game.awayName.toUpperCase(Locale.US));
                tvHomeName.setText(("home".equals(game.possession) ? "● " : "")
                        + game.homeName.toUpperCase(Locale.US));
                tvAwayScore.setText(String.valueOf(game.awayScore));
                tvHomeScore.setText(String.valueOf(game.homeScore));
                tvAwayTo.setText("TO: " + game.awayTimeouts);
                tvHomeTo.setText("TO: " + game.homeTimeouts);

                tvPeriod.setText(game.getPeriodFullLabel().toUpperCase(Locale.US));
                tvBigClock.setText(GameState.formatClock(game.clockSeconds));
                tvBigClock.setTextColor(gameClockRunning ? 0xFF4ADE80 : GOLD_BANNER_BG);
                tvBigPlayClock.setText(playClockLabel + "  " + formatPlayClock());
                tvBigPlayClock.setTextColor(playClockRunning ? 0xFF4ADE80 : 0xFFFF945C);
                btnJumboClock.setText(gameClockRunning ? "Pause Clock" : "Start Clock");

                String posTeam = "away".equals(game.possession) ? game.awayName : game.homeName;
                String latestPlay = game.plays.isEmpty()
                        ? "Ready for kickoff"
                        : (game.plays.get(0).teamName + ": " + game.plays.get(0).label);
                tvSituation.setText(posTeam.toUpperCase(Locale.US)
                        + "  •  " + game.formatDownAndDistance()
                        + "  •  " + latestPlay);
            }
        };

        activeJumbotronDialog = dlg;
        activeJumbotronFireworks = fireworks;
        activeJumbotronSyncRunnable = syncUi;
        dlg.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() {
            @Override
            public void onDismiss(android.content.DialogInterface dialog) {
                if (activeJumbotronDialog == dialog) {
                    activeJumbotronDialog = null;
                    activeJumbotronSyncRunnable = null;
                    activeJumbotronFireworks = null;
                }
            }
        });
        syncUi.run();
        dlg.show();
    }

    private void showCombineLabSheet() {
        showCombineLabSheet(null);
    }

    private void showCombineLabSheet(final String initialAthleteTag) {
        final LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        final Dialog dlg = createAndroid18BottomSheet(body);

        final List<GameState.RosterPlayer> family = dbHelper.listFamilyPlayers();
        final List<String> athleteKeys = new ArrayList<>();
        for (GameState.RosterPlayer p : family) {
            athleteKeys.add(p.displayTag());
        }
        if (athleteKeys.isEmpty()) {
            athleteKeys.add("Star Athlete #1");
        }
        String startKey = athleteKeys.get(0);
        if (initialAthleteTag != null && !initialAthleteTag.isEmpty()) {
            if (!athleteKeys.contains(initialAthleteTag)) {
                athleteKeys.add(0, initialAthleteTag);
            }
            startKey = initialAthleteTag;
        } else if (!selectedPlayerTag.isEmpty()) {
            if (!athleteKeys.contains(selectedPlayerTag)) {
                athleteKeys.add(0, selectedPlayerTag);
            }
            startKey = selectedPlayerTag;
        }

        final String[] activeAthlete = {startKey};
        // 0 = idle, 1 = on marks (waiting random whistle), 2 = whistle blown (waiting first step), 3 = sprinting, 4 = finished
        final int[] swState = {0};
        final long[] whistleMs = {0L};
        final int[] reactionMs = {0};
        final float[] liveSec = {0f};
        final TextView[] tvLiveTimerRef = {null};

        final Runnable[] renderCombine = new Runnable[1];

        final Runnable swFrameTick = new Runnable() {
            @Override
            public void run() {
                if ((swState[0] == 2 || swState[0] == 3) && dlg.isShowing()) {
                    liveSec[0] = (System.currentTimeMillis() - whistleMs[0]) / 1000f;
                    if (tvLiveTimerRef[0] != null) {
                        tvLiveTimerRef[0].setText(String.format(Locale.US, "%.2fs", liveSec[0]));
                    }
                    clockHandler.postDelayed(this, 35L);
                }
            }
        };

        final Runnable swWhistleBlast = new Runnable() {
            @Override
            public void run() {
                if (swState[0] != 1 || !dlg.isShowing()) return;
                swState[0] = 2;
                whistleMs[0] = System.currentTimeMillis();
                reactionMs[0] = 0;
                soundEngine.playEvent("whistle");
                renderCombine[0].run();
                clockHandler.post(swFrameTick);
            }
        };

        dlg.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() {
            @Override
            public void onDismiss(android.content.DialogInterface dialog) {
                clockHandler.removeCallbacks(swWhistleBlast);
                clockHandler.removeCallbacks(swFrameTick);
            }
        });

        renderCombine[0] = new Runnable() {
            @Override
            public void run() {
                body.removeAllViews();
                final String ath = activeAthlete[0];
                final Wave6ProSuite.CombineRecord rec =
                        Wave6ProSuite.loadCombineRecord(MainActivity.this, ath);

                LinearLayout heroBar = new LinearLayout(MainActivity.this);
                heroBar.setOrientation(LinearLayout.HORIZONTAL);
                heroBar.setGravity(Gravity.CENTER_VERTICAL);
                TextView ovrBadge = makeText(
                        rec.overallRating() > 0 ? ("OVR " + rec.overallRating()) : "UNTESTED",
                        12f,
                        GOLD_BANNER_FG,
                        true);
                ProStudioUi.applyTabularDisplay(ovrBadge, 0.03f);
                ovrBadge.setPadding(dp(11), dp(5), dp(11), dp(5));
                ovrBadge.setBackground(UiTheme.roundedShape(MainActivity.this, GOLD_BANNER_BG, 999f, 0, 0f));
                heroBar.addView(ovrBadge);
                heroBar.addView(new View(MainActivity.this),
                        new LinearLayout.LayoutParams(0, 1, 1f));
                heroBar.addView(makeTopChip("Close", 0x66070D15, Color.WHITE, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        dlg.dismiss();
                    }
                }));

                body.addView(ProStudioUi.buildPhotographicHeroCard(
                        MainActivity.this,
                        R.drawable.bg_football_macro,
                        theme.primary,
                        "LASER REACTION  •  SPEED & AGILITY",
                        "40-YD COMBINE LAB",
                        heroBar));
                body.addView(spaceV(10));

                // Athlete Selector Chips
                HorizontalScrollView athScroll = new HorizontalScrollView(MainActivity.this);
                athScroll.setHorizontalScrollBarEnabled(false);
                LinearLayout athRow = new LinearLayout(MainActivity.this);
                athRow.setOrientation(LinearLayout.HORIZONTAL);
                for (final String k : athleteKeys) {
                    boolean sel = k.equals(ath);
                    athRow.addView(makeTopChip(
                            k,
                            sel ? theme.primary : theme.glassTileBg,
                            sel ? theme.onPrimary : theme.textPrimary,
                            new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    clockHandler.removeCallbacks(swWhistleBlast);
                                    clockHandler.removeCallbacks(swFrameTick);
                                    swState[0] = 0;
                                    activeAthlete[0] = k;
                                    soundEngine.triggerTick();
                                    renderCombine[0].run();
                                }
                            }));
                    athRow.addView(spaceH(6));
                }
                athScroll.addView(athRow);
                body.addView(athScroll);
                body.addView(spaceV(10));

                // Reaction-Timed 40-Yard Laser Stopwatch Card
                LinearLayout swCard = makeGlassCard(theme.glassTileBg);
                swCard.addView(makeSectionMicroKicker("REACTION-TIMED 40-YD STOPWATCH"));
                swCard.addView(spaceV(6));

                String timerDisplay = (swState[0] == 2 || swState[0] == 3 || swState[0] == 4)
                        ? String.format(Locale.US, "%.2fs", liveSec[0])
                        : (rec.fortyYdSec > 0f
                                ? String.format(Locale.US, "%.2fs", rec.fortyYdSec)
                                : "0.00s");
                TextView tvTimer = makeText(timerDisplay, 38f,
                        swState[0] == 1 ? 0xFFF59E0B : (swState[0] >= 2 ? 0xFF4ADE80 : GOLD_BANNER_BG),
                        true);
                ProStudioUi.applyTabularDisplay(tvTimer, 0.03f);
                tvTimer.setGravity(Gravity.CENTER);
                tvLiveTimerRef[0] = tvTimer;
                swCard.addView(tvTimer);

                int shownReact = swState[0] >= 3 ? reactionMs[0] : rec.reactionMs;
                if (shownReact > 0) {
                    TextView tvRx = makeText("FIRST-STEP REACTION  •  " + shownReact + " ms",
                            11.5f, theme.textSecondary, true);
                    ProStudioUi.applyTabularSans(tvRx, 0.03f);
                    tvRx.setGravity(Gravity.CENTER);
                    swCard.addView(tvRx);
                }
                swCard.addView(spaceV(8));

                String btnLabel;
                int btnBg;
                int btnFg;
                if (swState[0] == 0 || swState[0] == 4) {
                    btnLabel = "1. On Your Marks (Arm Whistle)";
                    btnBg = GOLD_BANNER_BG;
                    btnFg = GOLD_BANNER_FG;
                } else if (swState[0] == 1) {
                    btnLabel = "Hold Set... Waiting for Whistle";
                    btnBg = theme.secondaryContainer;
                    btnFg = theme.onSecondaryContainer;
                } else if (swState[0] == 2) {
                    btnLabel = "2. Tap First Step (Log Reaction ms)";
                    btnBg = theme.primary;
                    btnFg = theme.onPrimary;
                } else {
                    btnLabel = "3. Tap 40-Yd Finish Line!";
                    btnBg = 0xFF16A34A;
                    btnFg = Color.WHITE;
                }

                swCard.addView(makePillButton(btnLabel, btnBg, btnFg, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if (swState[0] == 0 || swState[0] == 4) {
                            swState[0] = 1;
                            liveSec[0] = 0f;
                            reactionMs[0] = 0;
                            soundEngine.triggerTick();
                            renderCombine[0].run();
                            long delay = 1350L + (long) (Math.random() * 1450.0);
                            clockHandler.postDelayed(swWhistleBlast, delay);
                        } else if (swState[0] == 1) {
                            clockHandler.removeCallbacks(swWhistleBlast);
                            swState[0] = 0;
                            toast("False start — re-arm stopwatch");
                            renderCombine[0].run();
                        } else if (swState[0] == 2) {
                            reactionMs[0] = (int) Math.max(80L, System.currentTimeMillis() - whistleMs[0]);
                            swState[0] = 3;
                            soundEngine.triggerTick();
                            renderCombine[0].run();
                        } else if (swState[0] == 3) {
                            clockHandler.removeCallbacks(swFrameTick);
                            float finish = Math.max(3.8f, (System.currentTimeMillis() - whistleMs[0]) / 1000f);
                            liveSec[0] = finish;
                            swState[0] = 4;
                            Wave6ProSuite.CombineRecord updated = new Wave6ProSuite.CombineRecord(
                                    Math.round(finish * 100f) / 100f,
                                    rec.shuttleSec,
                                    rec.broadJumpIn,
                                    rec.throwDistYd,
                                    reactionMs[0]);
                            Wave6ProSuite.saveCombineRecord(MainActivity.this, ath, updated);
                            soundEngine.playEvent("td");
                            toast(String.format(Locale.US, "%s • %.2fs 40-Yd saved!", ath, finish));
                            if ("roster".equals(activeTab)) renderCurrentTab();
                            renderCombine[0].run();
                        }
                    }
                }));
                body.addView(swCard);
                body.addView(spaceV(10));

                // 4 Visual Horizontal Gradient Gauges (SPEED, AGILITY, EXPLOSION, ARM)
                LinearLayout gaugeCard = makeGlassCard(theme.glassTileBg);
                gaugeCard.addView(makeSectionMicroKicker("SCOUTING GAUGES  •  " + ath.toUpperCase(Locale.US)));
                gaugeCard.addView(spaceV(8));

                gaugeCard.addView(new Wave6ProSuite.CombineGaugeBarView(
                        MainActivity.this,
                        "SPEED (40-YD)",
                        rec.speedRating(),
                        rec.fortyYdSec > 0f ? String.format(Locale.US, "%.2fs", rec.fortyYdSec) : "--"),
                        new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(44)));
                gaugeCard.addView(spaceV(6));

                gaugeCard.addView(new Wave6ProSuite.CombineGaugeBarView(
                        MainActivity.this,
                        "AGILITY (5-10-5)",
                        rec.agilityRating(),
                        rec.shuttleSec > 0f ? String.format(Locale.US, "%.2fs", rec.shuttleSec) : "--"),
                        new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(44)));
                gaugeCard.addView(spaceV(6));

                gaugeCard.addView(new Wave6ProSuite.CombineGaugeBarView(
                        MainActivity.this,
                        "EXPLOSION (BROAD JUMP)",
                        rec.powerRating(),
                        rec.broadJumpIn > 0 ? (rec.broadJumpIn + " in") : "--"),
                        new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(44)));
                gaugeCard.addView(spaceV(6));

                gaugeCard.addView(new Wave6ProSuite.CombineGaugeBarView(
                        MainActivity.this,
                        "ARM STRENGTH (THROW)",
                        rec.armRating(),
                        rec.throwDistYd > 0 ? (rec.throwDistYd + " yds") : "--"),
                        new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(44)));
                body.addView(gaugeCard);
                body.addView(spaceV(10));

                // Compact Drill Entry Row (40-Yd, 5-10-5 Shuttle, Broad Jump, Throw Yds)
                LinearLayout editCard = makeGlassCard(theme.glassTileBg);
                editCard.addView(makeSectionMicroKicker("LOG DRILL MARKS"));
                editCard.addView(spaceV(6));

                final EditText et40 = makeInput("40-Yd (s)");
                et40.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
                if (rec.fortyYdSec > 0f) et40.setText(String.format(Locale.US, "%.2f", rec.fortyYdSec));

                final EditText etShuttle = makeInput("5-10-5 (s)");
                etShuttle.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
                if (rec.shuttleSec > 0f) etShuttle.setText(String.format(Locale.US, "%.2f", rec.shuttleSec));

                LinearLayout r1 = new LinearLayout(MainActivity.this);
                r1.setOrientation(LinearLayout.HORIZONTAL);
                r1.addView(et40, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                r1.addView(spaceH(8));
                r1.addView(etShuttle, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                editCard.addView(r1);
                editCard.addView(spaceV(6));

                final EditText etBroad = makeInput("Broad Jump (in)");
                etBroad.setInputType(InputType.TYPE_CLASS_NUMBER);
                if (rec.broadJumpIn > 0) etBroad.setText(String.valueOf(rec.broadJumpIn));

                final EditText etThrow = makeInput("Throw (yds)");
                etThrow.setInputType(InputType.TYPE_CLASS_NUMBER);
                if (rec.throwDistYd > 0) etThrow.setText(String.valueOf(rec.throwDistYd));

                LinearLayout r2 = new LinearLayout(MainActivity.this);
                r2.setOrientation(LinearLayout.HORIZONTAL);
                r2.addView(etBroad, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                r2.addView(spaceH(8));
                r2.addView(etThrow, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                editCard.addView(r2);
                editCard.addView(spaceV(8));

                editCard.addView(makePillButton("Save Combine Marks", theme.primary, theme.onPrimary,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                float f40 = rec.fortyYdSec;
                                float fSh = rec.shuttleSec;
                                try {
                                    String s40 = et40.getText().toString().trim();
                                    if (!s40.isEmpty()) f40 = Float.parseFloat(s40);
                                } catch (Exception ignored) {
                                }
                                try {
                                    String sSh = etShuttle.getText().toString().trim();
                                    if (!sSh.isEmpty()) fSh = Float.parseFloat(sSh);
                                } catch (Exception ignored) {
                                }
                                int bj = parseSafeInt(etBroad.getText().toString(), rec.broadJumpIn, 0, 160);
                                int th = parseSafeInt(etThrow.getText().toString(), rec.throwDistYd, 0, 100);
                                Wave6ProSuite.saveCombineRecord(
                                        MainActivity.this,
                                        ath,
                                        new Wave6ProSuite.CombineRecord(f40, fSh, bj, th, rec.reactionMs));
                                soundEngine.triggerTick();
                                toast("Saved Combine profile for " + ath);
                                if ("roster".equals(activeTab)) renderCurrentTab();
                                renderCombine[0].run();
                            }
                        }));
                body.addView(editCard);
            }
        };
        renderCombine[0].run();
        dlg.show();
    }

    private void showDepthChartBoardSheet() {
        final LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        final Dialog dlg = createAndroid18BottomSheet(body);

        String defaultTpl = "bayfl_flag".equals(game.levelId)
                ? "bayfl_8v8"
                : (game.levelId.contains("flag") ? "flag_5v5" : "tackle_11_off");
        final String[] activeTplKey = {defaultTpl};
        final String[] selectedSlot = {"QB"};

        final List<String> rosterTags = new ArrayList<>();
        for (GameState.RosterPlayer fp : dbHelper.listFamilyPlayers()) {
            rosterTags.add(fp.displayTag());
        }
        List<GameState.RosterPlayer> loadedSide = loadedMatchupRosters.get(game.possession);
        if (loadedSide != null) {
            int count = 0;
            for (GameState.RosterPlayer rp : loadedSide) {
                if (!rosterTags.contains(rp.displayTag())) {
                    rosterTags.add(rp.displayTag());
                    if (++count >= 22) break;
                }
            }
        }

        final Runnable[] renderBoard = new Runnable[1];
        renderBoard[0] = new Runnable() {
            @Override
            public void run() {
                body.removeAllViews();
                final String tplKey = activeTplKey[0];
                String foundLabel = "8v8 BAYFL Flag";
                for (String[] pair : Wave6ProSuite.FORMATION_KEYS) {
                    if (pair[0].equals(tplKey)) {
                        foundLabel = pair[1];
                        break;
                    }
                }
                final String tplLabel = foundLabel;
                final List<Wave6ProSuite.FormationSlot> slots = Wave6ProSuite.getFormationSlots(tplKey);
                boolean validSlot = false;
                for (Wave6ProSuite.FormationSlot s : slots) {
                    if (s.id.equals(selectedSlot[0])) {
                        validSlot = true;
                        break;
                    }
                }
                if (!validSlot && !slots.isEmpty()) {
                    selectedSlot[0] = slots.get(0).id;
                }
                final Map<String, String> assign =
                        Wave6ProSuite.loadFormationAssignments(MainActivity.this, tplKey);

                LinearLayout top = new LinearLayout(MainActivity.this);
                top.setOrientation(LinearLayout.HORIZONTAL);
                top.setGravity(Gravity.CENTER_VERTICAL);
                TextView tvHdr = makeText("Depth Chart & Turf Formations", 17f, theme.textPrimary, true);
                ProStudioUi.attachStartIcon(
                        MainActivity.this, tvHdr, ProStudioUi.ICON_FORMATION, GOLD_BANNER_BG, 16f, 6f);
                top.addView(tvHdr, new LinearLayout.LayoutParams(
                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                top.addView(makeTopChip("Close", theme.glassTileBg, theme.textSecondary, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        dlg.dismiss();
                    }
                }));
                body.addView(top);
                body.addView(spaceV(8));

                // Formation Template Selector Strip
                HorizontalScrollView tplScroll = new HorizontalScrollView(MainActivity.this);
                tplScroll.setHorizontalScrollBarEnabled(false);
                LinearLayout tplRow = new LinearLayout(MainActivity.this);
                tplRow.setOrientation(LinearLayout.HORIZONTAL);
                for (final String[] pair : Wave6ProSuite.FORMATION_KEYS) {
                    boolean act = pair[0].equals(tplKey);
                    tplRow.addView(makeTopChip(
                            pair[1],
                            act ? GOLD_BANNER_BG : theme.glassTileBg,
                            act ? GOLD_BANNER_FG : theme.textPrimary,
                            new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    activeTplKey[0] = pair[0];
                                    soundEngine.triggerTick();
                                    renderBoard[0].run();
                                }
                            }));
                    tplRow.addView(spaceH(6));
                }
                tplScroll.addView(tplRow);
                body.addView(tplScroll);
                body.addView(spaceV(8));

                // Interactive Formation Turf Canvas (with live 6-Play MPR rings)
                Wave6ProSuite.FormationTurfBoardView boardView =
                        new Wave6ProSuite.FormationTurfBoardView(MainActivity.this);
                boardView.bindBoard(tplKey, tplLabel, assign, game, selectedSlot[0]);
                boardView.setOnSlotSelectedListener(
                        new Wave6ProSuite.FormationTurfBoardView.OnSlotSelectedListener() {
                            @Override
                            public void onSlotSelected(String slotId) {
                                selectedSlot[0] = slotId;
                                soundEngine.triggerTick();
                                renderBoard[0].run();
                            }
                        });
                body.addView(boardView, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, dp(286)));
                body.addView(spaceV(8));

                // Rapid Auto-Advancing Athlete Slot Assignment Strip
                String curAssigned = assign.containsKey(selectedSlot[0]) ? assign.get(selectedSlot[0]) : "";
                body.addView(makeSectionMicroKicker(
                        "SLOT " + selectedSlot[0]
                                + (curAssigned == null || curAssigned.isEmpty()
                                        ? "  •  TAP ATHLETE TO ASSIGN"
                                        : ("  •  " + curAssigned))));
                body.addView(spaceV(6));

                HorizontalScrollView pScroll = new HorizontalScrollView(MainActivity.this);
                pScroll.setHorizontalScrollBarEnabled(false);
                LinearLayout pRow = new LinearLayout(MainActivity.this);
                pRow.setOrientation(LinearLayout.HORIZONTAL);

                pRow.addView(makeTopChip("Clear Slot", theme.errorContainer, theme.onErrorContainer,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                assign.remove(selectedSlot[0]);
                                Wave6ProSuite.saveFormationAssignments(MainActivity.this, tplKey, assign);
                                soundEngine.triggerTick();
                                renderBoard[0].run();
                            }
                        }));
                pRow.addView(spaceH(6));

                if (rosterTags.isEmpty()) {
                    pRow.addView(makeTopChip("+ Add Athletes in Roster Tab", theme.primaryContainer, theme.onPrimaryContainer,
                            new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    dlg.dismiss();
                                    activeTab = "roster";
                                    renderAllChromeAndContent();
                                }
                            }));
                } else {
                    for (final String tag : rosterTags) {
                        boolean isCur = tag.equals(curAssigned);
                        int snaps = game.playerSnaps.containsKey(tag) ? game.playerSnaps.get(tag) : 0;
                        pRow.addView(makeTopChip(
                                tag + " (" + snaps + "/6)",
                                isCur ? theme.primary : theme.glassTileBg,
                                isCur ? theme.onPrimary : theme.textPrimary,
                                new View.OnClickListener() {
                                    @Override
                                    public void onClick(View v) {
                                        assign.put(selectedSlot[0], tag);
                                        Wave6ProSuite.saveFormationAssignments(MainActivity.this, tplKey, assign);
                                        // Auto-advance to next open slot
                                        for (int idx = 0; idx < slots.size(); idx++) {
                                            if (slots.get(idx).id.equals(selectedSlot[0])) {
                                                selectedSlot[0] = slots.get((idx + 1) % slots.size()).id;
                                                break;
                                            }
                                        }
                                        soundEngine.triggerTick();
                                        renderBoard[0].run();
                                    }
                                }));
                        pRow.addView(spaceH(6));
                    }
                }
                pScroll.addView(pRow);
                body.addView(pScroll);
                body.addView(spaceV(10));

                TextView btnExport = makePillButton(
                        "Export 1200×900 Lineup Card PNG",
                        GOLD_BANNER_BG,
                        GOLD_BANNER_FG,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                try {
                                    soundEngine.triggerTick();
                                    Wave6ProSuite.exportAndShareFormationPng(
                                            MainActivity.this, tplKey, tplLabel, assign, game);
                                } catch (Exception e) {
                                    toast("Could not export Lineup PNG: " + e.getMessage());
                                }
                            }
                        });
                ProStudioUi.attachStartIcon(
                        MainActivity.this, btnExport, ProStudioUi.ICON_SHARE, GOLD_BANNER_FG, 15.5f, 6f);
                body.addView(btnExport);
            }
        };
        renderBoard[0].run();
        dlg.show();
    }

    private void showSeasonBackupVaultSheet() {
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        final Dialog dlg = createAndroid18BottomSheet(body);

        LinearLayout heroBar = new LinearLayout(this);
        heroBar.setOrientation(LinearLayout.HORIZONTAL);
        heroBar.setGravity(Gravity.END);
        heroBar.addView(makeTopChip("Close", 0x66070D15, Color.WHITE, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dlg.dismiss();
            }
        }));

        body.addView(ProStudioUi.buildPhotographicHeroCard(
                this,
                R.drawable.bg_stadium_aerial,
                theme.primary,
                "PORTABLE SEASON SNAPSHOT  •  .SIDELINE.JSON",
                "SEASON BACKUP VAULT",
                heroBar));
        body.addView(spaceV(12));

        int gamesCount = dbHelper.listSavedGames().size();
        int athletesCount = dbHelper.listFamilyPlayers().size();
        int combineCount = Wave6ProSuite.countCombineRecords(this);
        int weeksCount = Wave5BroadcastSuite.loadSeasonSchedule(this, game).size();

        LinearLayout metricsCard = makeGlassCard(theme.glassTileBg);
        metricsCard.addView(makeSectionMicroKicker("VAULT INVENTORY"));
        metricsCard.addView(spaceV(8));

        LinearLayout mRow = new LinearLayout(this);
        mRow.setOrientation(LinearLayout.HORIZONTAL);
        mRow.addView(makeRuleMetricBox(String.valueOf(gamesCount), "GAMES", theme.textPrimary, theme.textSecondary),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        mRow.addView(spaceH(6));
        mRow.addView(makeRuleMetricBox(String.valueOf(athletesCount), "ATHLETES", theme.textPrimary, theme.textSecondary),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        mRow.addView(spaceH(6));
        mRow.addView(makeRuleMetricBox(String.valueOf(combineCount), "COMBINE", theme.textPrimary, theme.textSecondary),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        mRow.addView(spaceH(6));
        mRow.addView(makeRuleMetricBox(String.valueOf(weeksCount), "WEEKS", theme.textPrimary, theme.textSecondary),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        metricsCard.addView(mRow);
        body.addView(metricsCard);
        body.addView(spaceV(12));

        TextView btnExport = makePillButton(
                "Export Season Vault (.sideline.json)",
                GOLD_BANNER_BG,
                GOLD_BANNER_FG,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        try {
                            soundEngine.triggerTick();
                            Wave6ProSuite.exportAndShareSeasonVaultJson(
                                    MainActivity.this, dbHelper, game);
                        } catch (Exception e) {
                            toast("Vault export failed: " + e.getMessage());
                        }
                    }
                });
        ProStudioUi.attachStartIcon(this, btnExport, ProStudioUi.ICON_VAULT, GOLD_BANNER_FG, 15.5f, 6f);
        body.addView(btnExport);
        body.addView(spaceV(8));

        TextView btnImport = makePillButton(
                "Restore From .sideline.json File",
                theme.primaryContainer,
                theme.onPrimaryContainer,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        dlg.dismiss();
                        try {
                            Intent pick = new Intent(Intent.ACTION_GET_CONTENT);
                            pick.setType("*/*");
                            pick.addCategory(Intent.CATEGORY_OPENABLE);
                            startActivityForResult(
                                    Intent.createChooser(pick, "Select .sideline.json Backup Vault"),
                                    REQ_IMPORT_VAULT);
                        } catch (Exception e) {
                            toast("File picker unavailable: " + e.getMessage());
                        }
                    }
                });
        ProStudioUi.attachStartIcon(
                this, btnImport, ProStudioUi.ICON_DOWNLOAD, theme.onPrimaryContainer, 15.5f, 6f);
        body.addView(btnImport);

        dlg.show();
    }

    private Wave14V6MajorSuite.PersonaCallbacks buildV6PersonaCallbacks() {
        return new Wave14V6MajorSuite.PersonaCallbacks() {
            @Override
            public void onOpenLiveScorebugCam() {
                showBroadcastHighlightCamSheet();
            }

            @Override
            public void onRefreshUi() {
                renderCurrentTab();
            }
        };
    }

    private Wave15V7MajorSuite.VoiceGloveCallbacks buildV7VoiceGloveCallbacks() {
        return new Wave15V7MajorSuite.VoiceGloveCallbacks() {
            @Override
            public void onExecuteVoiceTranscript(String transcript) {
                executeVoiceTranscript(transcript);
            }

            @Override
            public void onSpotChains(int down, int yardsToGo, int ballOn) {
                pushUndo();
                game.down = down;
                game.yardsToGo = yardsToGo;
                game.ballOn = ballOn;
                soundEngine.playEvent("whistle");
                dbHelper.saveActiveDraft(game);
                renderAllChromeAndContent();
            }

            @Override
            public void onRequestAudioPermissionIfNeeded() {
                if (Build.VERSION.SDK_INT >= 23) {
                    requestPermissions(
                            new String[] {android.Manifest.permission.RECORD_AUDIO}, REQ_MIC_PTT);
                }
            }
        };
    }
}



