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
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.speech.tts.TextToSpeech;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;
import java.io.FileOutputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.Iterator;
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
 * Wave 10 (v4.6.0): 2027 Season Prep, Pro & College Gameday Wire/Draft, and Sideline Hardware Suite:
 * 1. 2027 BAYFL Bylaws & 19-Division Live Rule-Override Editor (+ .JSON export/import)
 * 2. 1-Tap 2026 -> 2027 Season Archive Vault & Returning Roster +1 Age/Bracket Wizard
 * 3. Offseason Camp & Combine Progression Log (100% real timed/entered reps + delta badges + .CSV)
 * 4. Live Pre-Kickoff Injury Wire & Official NFL/NCAA Roster Transactions Feed
 * 5. Live 2027 NFL Draft Order (1-32) & Playoff Clinching / Wild Card Bubble Tracker
 * 6. Practice Script & Multi-Period Airhorn Timer (Phone + Bluetooth Speaker PA)
 * 7. Game-Day Volunteer & Chain-Crew Duty Sheet (+ 1-tap SMS reminders & Share Sheet)
 *
 * Strictly zero artificial/pre-filled fallback numbers: 100% live ESPN feeds or user-entered data.
 */
public final class Wave10Season2027Suite {

    private static final String PREFS_NAME = "sideline_wave10_season2027";
    private static final String KEY_RULE_OVERRIDES = "rule_overrides_2027_v1";
    private static final String KEY_SEASON_VAULTS = "season_vaults_2027_v1";
    private static final String KEY_ACTIVE_YEAR = "active_season_year_v1";
    private static final String KEY_OFFSEASON_REPS = "offseason_progression_v1";
    private static final String KEY_PRACTICE_SCRIPT = "practice_script_blocks_v1";
    private static final String KEY_VOLUNTEER_DUTIES = "volunteer_duty_roster_v1";

    private static final String CLOUD_API_BASE = "https://sideline-family.cloud.run";

    private static final int GOLD_BG = 0xFFFCC934;
    private static final int GOLD_FG = 0xFF10161E;
    private static final int EMERALD = 0xFF50E39A;
    private static final int CRIMSON = 0xFFFF5C6C;
    private static final int SKY = 0xFF38BDF8;

    private static final String[] DEFAULT_STATIONS = {
        "Chain Crew — Head Linesman Clip",
        "Chain Crew — Rear Rod",
        "Chain Crew — Down Marker Box",
        "MPR Minimum-Play Spotter",
        "Game Clock / Scorekeeper",
        "Sideline Film / Tripod",
        "Halftime Hydration & Equipment"
    };

    private static final ExecutorService IO_POOL = Executors.newFixedThreadPool(3);
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    // Background Practice Multi-Period Airhorn Timer state
    private static boolean practiceRunning = false;
    private static int practiceActiveIdx = 0;
    private static int practiceRemainingSec = 0;
    private static Runnable practiceUiRefreshHook = null;
    private static SoundHapticsEngine activePracticeSound = null;
    private static TextToSpeech practiceTts = null;
    private static volatile boolean practiceTtsReady = false;

    private static final Runnable PRACTICE_TICK = new Runnable() {
        @Override
        public void run() {
            if (!practiceRunning) return;
            if (practiceRemainingSec > 1) {
                practiceRemainingSec--;
                if (practiceUiRefreshHook != null) practiceUiRefreshHook.run();
                MAIN.postDelayed(this, 1000L);
            } else {
                // Advance period on next tick handled with context inside sheet or stored snapshot
                practiceRemainingSec = 0;
                if (practiceUiRefreshHook != null) practiceUiRefreshHook.run();
            }
        }
    };

    private static List<JSONObject> livePracticeSnapshot = new ArrayList<>();

    public interface SeasonRolloverListener {
        void onRolloverApplied(String newYear, String nextLevelId, boolean resetScoreboard);
    }

    public interface RuleOverrideListener {
        void onOverrideUpdated(String levelId);
    }

    private Wave10Season2027Suite() {}

    public static String getActiveSeasonYear(Context ctx) {
        return ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_ACTIVE_YEAR, "2026");
    }

    public static void setActiveSeasonYear(Context ctx, String year) {
        if (year == null || year.trim().isEmpty()) return;
        ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_ACTIVE_YEAR, year.trim())
                .apply();
    }

    public static String nextAgeUpDivisionId(String levelId) {
        if ("bayfl_flag".equals(levelId)) return "bayfl_mighty_jv";
        if ("bayfl_mighty_jv".equals(levelId)) return "bayfl_mighty_varsity";
        if ("bayfl_mighty_varsity".equals(levelId)) return "bayfl_mites_jv";
        if ("bayfl_mites_jv".equals(levelId)) return "bayfl_mites_varsity";
        if ("bayfl_mites_varsity".equals(levelId)) return "bayfl_midgets_jv";
        if ("bayfl_midgets_jv".equals(levelId)) return "bayfl_midgets_varsity";
        if ("bayfl_midgets_varsity".equals(levelId)) return "youth_14u";
        if ("youth_flag".equals(levelId)) return "youth_8u";
        if ("youth_8u".equals(levelId)) return "youth_10u";
        if ("youth_10u".equals(levelId)) return "youth_12u";
        if ("youth_12u".equals(levelId)) return "youth_14u";
        if ("youth_14u".equals(levelId)) return "hs_nfhs";
        return levelId;
    }

    // ========================================================================
    // 1. 2027 BAYFL BYLAWS & 19-DIVISION LIVE RULE-OVERRIDE EDITOR
    // ========================================================================

    public static JSONObject loadRuleOverridesJson(Context ctx) {
        String raw = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_RULE_OVERRIDES, "{}");
        try {
            return new JSONObject(raw == null ? "{}" : raw);
        } catch (Exception e) {
            return new JSONObject();
        }
    }

    public static int getOverriddenMprOrDefault(Context ctx, String levelId, int defaultMpr) {
        JSONObject map = loadRuleOverridesJson(ctx);
        JSONObject ov = map.optJSONObject(levelId);
        if (ov == null) return defaultMpr;
        int m = ov.optInt("minPlaysPerPlayer", -1);
        return m >= 0 ? m : defaultMpr;
    }

    public static void syncSavedRuleOverridesIntoEngine(Context ctx) {
        FootballRulesEngine.clearAllOverriddenSpecs();
        JSONObject all = loadRuleOverridesJson(ctx);
        Iterator<String> keys = all.keys();
        while (keys.hasNext()) {
            String lid = keys.next();
            JSONObject ov = all.optJSONObject(lid);
            if (ov == null) continue;
            FootballRulesEngine.LevelSpec base = FootballRulesEngine.getBaseLevelById(lid);
            if (base == null || !base.id.equals(lid)) continue;

            int periodMin = ov.optInt("periodMinutes", 0) > 0
                    ? ov.optInt("periodMinutes", base.periodMinutes)
                    : base.periodMinutes;
            int mercy = ov.optInt("mercyDiffPts", -1) >= 0
                    ? ov.optInt("mercyDiffPts", base.mercyDiff)
                    : base.mercyDiff;
            String seasonTag = ov.optString("seasonTag", "").trim();
            String subLbl = seasonTag.isEmpty() ? base.subLabel : (seasonTag + " • " + base.subLabel);

            List<FootballRulesEngine.ClockPreset> clocks = new ArrayList<>(base.clockPresets);
            int customPlayClk = ov.optInt("playClockSec", 0);
            if (customPlayClk > 0) {
                FootballRulesEngine.ClockPreset first =
                        new FootballRulesEngine.ClockPreset(customPlayClk + "s Play", customPlayClk, false);
                if (clocks.isEmpty()) clocks.add(first);
                else clocks.set(0, first);
            }

            List<String> notes = new ArrayList<>();
            String wtNote = ov.optString("weightAndAgeNote", "").trim();
            String ruleNote = ov.optString("customRuleSummary", "").trim();
            if (!wtNote.isEmpty()) {
                notes.add("[" + (seasonTag.isEmpty() ? "2027" : seasonTag) + " Eligibility/Ball] " + wtNote);
            }
            if (!ruleNote.isEmpty()) {
                notes.add("[" + (seasonTag.isEmpty() ? "2027" : seasonTag) + " Override] " + ruleNote);
            }
            int mpr = ov.optInt("minPlaysPerPlayer", -1);
            if (mpr >= 0) {
                notes.add("[" + (seasonTag.isEmpty() ? "2027" : seasonTag) + " MPR] Minimum " + mpr + " plays per player.");
            }
            notes.addAll(base.familyNotes);

            FootballRulesEngine.LevelSpec custom = new FootballRulesEngine.LevelSpec(
                    base.id,
                    base.shortName,
                    subLbl,
                    base.fullName,
                    base.periodType,
                    base.totalPeriods,
                    periodMin,
                    base.fieldLength,
                    base.defaultStartYard,
                    base.noRunZones,
                    base.rushLineYards,
                    base.firstDownMode,
                    base.timeoutsPerHalf,
                    mercy,
                    base.otMode,
                    base.otSpotFromGoal,
                    base.otTitle,
                    base.otSummary,
                    clocks,
                    base.scoringPlays,
                    base.patChoices,
                    base.highlights,
                    base.penalties,
                    notes);
            FootballRulesEngine.setOverriddenSpec(lid, custom);
        }
    }

    public static void showRuleOverrideEditorSheet(
            final Activity activity,
            final UiTheme theme,
            final String initialLevelId,
            final RuleOverrideListener listener) {
        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        final Dialog dlg = createBottomSheet(activity, theme, root);

        root.addView(buildHeaderRow(activity, theme, "2027 Bylaws & Rule-Override Editor", dlg));
        root.addView(spaceV(activity, 8));

        final LinearLayout host = new LinearLayout(activity);
        host.setOrientation(LinearLayout.VERTICAL);
        root.addView(host);

        final String[] selectedId = {
            (initialLevelId != null && !initialLevelId.isEmpty()) ? initialLevelId : "bayfl_mites_varsity"
        };

        final Runnable[] renderRef = new Runnable[1];
        renderRef[0] = new Runnable() {
            @Override
            public void run() {
                host.removeAllViews();
                final JSONObject allOverrides = loadRuleOverridesJson(activity);
                final FootballRulesEngine.LevelSpec base = FootballRulesEngine.getBaseLevelById(selectedId[0]);
                final JSONObject ov = allOverrides.optJSONObject(base.id) != null
                        ? allOverrides.optJSONObject(base.id)
                        : new JSONObject();

                // Top Export / Import JSON row
                LinearLayout topActions = new LinearLayout(activity);
                topActions.setOrientation(LinearLayout.HORIZONTAL);
                TextView btnExport = makeActionPill(activity, "Share .JSON Preset", GOLD_BG, GOLD_FG);
                btnExport.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        try {
                            JSONObject wrapper = new JSONObject();
                            wrapper.put("schema", "sideline-family-rule-overrides-v1");
                            wrapper.put("exportedAt", new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).format(new Date()));
                            wrapper.put("overrides", loadRuleOverridesJson(activity));
                            shareTextAsFile(
                                    activity,
                                    "SidelineFamily-LeagueRules-" + getActiveSeasonYear(activity) + ".json",
                                    "application/json",
                                    wrapper.toString(2),
                                    "Share 2027 League Rules Preset");
                        } catch (Exception ignored) {
                        }
                    }
                });
                topActions.addView(btnExport, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                topActions.addView(spaceH(activity, 8));

                TextView btnImport = makeActionPill(activity, "Paste .JSON Preset", 0x24FFFFFF, Color.WHITE);
                btnImport.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        showImportRulesJsonDialog(activity, theme, new Runnable() {
                            @Override
                            public void run() {
                                syncSavedRuleOverridesIntoEngine(activity);
                                if (listener != null) listener.onOverrideUpdated(selectedId[0]);
                                renderRef[0].run();
                            }
                        });
                    }
                });
                topActions.addView(btnImport, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                host.addView(topActions);
                host.addView(spaceV(activity, 10));

                // Horizontal 19-division selector pills (BAYFL divisions first)
                HorizontalScrollView divScroll = new HorizontalScrollView(activity);
                divScroll.setHorizontalScrollBarEnabled(false);
                LinearLayout divRow = new LinearLayout(activity);
                divRow.setOrientation(LinearLayout.HORIZONTAL);
                List<FootballRulesEngine.LevelSpec> allSpecs = new ArrayList<>(FootballRulesEngine.getAllLevels());
                Collections.sort(allSpecs, new Comparator<FootballRulesEngine.LevelSpec>() {
                    @Override
                    public int compare(FootballRulesEngine.LevelSpec a, FootballRulesEngine.LevelSpec b) {
                        boolean ab = a.id.startsWith("bayfl_");
                        boolean bb = b.id.startsWith("bayfl_");
                        if (ab != bb) return ab ? -1 : 1;
                        return 0;
                    }
                });
                for (final FootballRulesEngine.LevelSpec sp : allSpecs) {
                    boolean sel = sp.id.equals(base.id);
                    boolean hasOv = allOverrides.has(sp.id);
                    String label = sp.shortName + (hasOv ? " ★" : "");
                    TextView chip = makeActionPill(
                            activity,
                            label,
                            sel ? theme.primary : theme.glassCardBg,
                            sel ? theme.onPrimary : theme.textPrimary);
                    chip.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            selectedId[0] = sp.id;
                            renderRef[0].run();
                        }
                    });
                    divRow.addView(chip);
                    divRow.addView(spaceH(activity, 6));
                }
                divScroll.addView(divRow);
                host.addView(divScroll);
                host.addView(spaceV(activity, 10));

                int basePlayClk = base.clockPresets.isEmpty() ? 45 : base.clockPresets.get(0).seconds;
                host.addView(makeLabel(
                        activity,
                        base.fullName + " (Default: " + base.periodMinutes + "m " + base.periodType
                                + " • " + basePlayClk + "s clock)",
                        12f,
                        GOLD_BG,
                        true));
                host.addView(spaceV(activity, 8));

                final EditText etSeason = makeInput(activity, theme, "Season Tag (e.g. 2027 BAYFL)", false);
                etSeason.setText(ov.optString("seasonTag", ""));
                host.addView(etSeason);
                host.addView(spaceV(activity, 7));

                LinearLayout numRow1 = new LinearLayout(activity);
                numRow1.setOrientation(LinearLayout.HORIZONTAL);
                final EditText etMin = makeInput(activity, theme, "Period Mins (" + base.periodMinutes + ")", true);
                if (ov.optInt("periodMinutes", 0) > 0) etMin.setText(String.valueOf(ov.optInt("periodMinutes")));
                numRow1.addView(etMin, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                numRow1.addView(spaceH(activity, 8));

                final EditText etClk = makeInput(activity, theme, "Play Clock Sec (" + basePlayClk + ")", true);
                if (ov.optInt("playClockSec", 0) > 0) etClk.setText(String.valueOf(ov.optInt("playClockSec")));
                numRow1.addView(etClk, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                host.addView(numRow1);
                host.addView(spaceV(activity, 7));

                LinearLayout numRow2 = new LinearLayout(activity);
                numRow2.setOrientation(LinearLayout.HORIZONTAL);
                final EditText etMpr = makeInput(activity, theme, "Min Plays / Player (e.g. 6)", true);
                if (ov.optInt("minPlaysPerPlayer", -1) >= 0) etMpr.setText(String.valueOf(ov.optInt("minPlaysPerPlayer")));
                numRow2.addView(etMpr, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                numRow2.addView(spaceH(activity, 8));

                final EditText etMercy = makeInput(activity, theme, "Mercy Running Clock Pts", true);
                if (ov.optInt("mercyDiffPts", -1) >= 0) etMercy.setText(String.valueOf(ov.optInt("mercyDiffPts")));
                numRow2.addView(etMercy, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                host.addView(numRow2);
                host.addView(spaceV(activity, 7));

                final EditText etWeight = makeInput(
                        activity, theme, "2027 Age Cutoff / Ball-Carrier Weight / Ball Size Note", false);
                etWeight.setText(ov.optString("weightAndAgeNote", ""));
                host.addView(etWeight);
                host.addView(spaceV(activity, 7));

                final EditText etCustom = makeInput(
                        activity, theme, "Custom 2027 Blitzing / Overtime / Tiebreaker Bylaw Notes", false);
                etCustom.setSingleLine(false);
                etCustom.setMinLines(2);
                etCustom.setText(ov.optString("customRuleSummary", ""));
                host.addView(etCustom);
                host.addView(spaceV(activity, 10));

                LinearLayout saveRow = new LinearLayout(activity);
                saveRow.setOrientation(LinearLayout.HORIZONTAL);
                TextView btnSave = makeActionPill(activity, "Save & Activate Override", theme.primary, theme.onPrimary);
                btnSave.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        try {
                            JSONObject map = loadRuleOverridesJson(activity);
                            JSONObject rec = new JSONObject();
                            rec.put("levelId", base.id);
                            rec.put("seasonTag", etSeason.getText().toString().trim());
                            int pm = parseIntSafe(etMin.getText().toString(), 0);
                            if (pm > 0) rec.put("periodMinutes", pm);
                            int pc = parseIntSafe(etClk.getText().toString(), 0);
                            if (pc > 0) rec.put("playClockSec", pc);
                            int mp = parseIntSafe(etMpr.getText().toString(), -1);
                            if (mp >= 0) rec.put("minPlaysPerPlayer", mp);
                            int mc = parseIntSafe(etMercy.getText().toString(), -1);
                            if (mc >= 0) rec.put("mercyDiffPts", mc);
                            rec.put("weightAndAgeNote", etWeight.getText().toString().trim());
                            rec.put("customRuleSummary", etCustom.getText().toString().trim());
                            map.put(base.id, rec);
                            activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                                    .edit()
                                    .putString(KEY_RULE_OVERRIDES, map.toString())
                                    .apply();
                            syncSavedRuleOverridesIntoEngine(activity);
                            if (listener != null) listener.onOverrideUpdated(base.id);
                            Toast.makeText(activity, "Saved 2027 rule override for " + base.shortName, Toast.LENGTH_SHORT).show();
                            renderRef[0].run();
                        } catch (Exception ignored) {
                        }
                    }
                });
                saveRow.addView(btnSave, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                if (allOverrides.has(base.id)) {
                    saveRow.addView(spaceH(activity, 8));
                    TextView btnReset = makeActionPill(activity, "Reset Default", 0x33FF5C6C, CRIMSON);
                    btnReset.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            JSONObject map = loadRuleOverridesJson(activity);
                            map.remove(base.id);
                            activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                                    .edit()
                                    .putString(KEY_RULE_OVERRIDES, map.toString())
                                    .apply();
                            syncSavedRuleOverridesIntoEngine(activity);
                            if (listener != null) listener.onOverrideUpdated(base.id);
                            Toast.makeText(activity, "Restored default rules for " + base.shortName, Toast.LENGTH_SHORT).show();
                            renderRef[0].run();
                        }
                    });
                    saveRow.addView(btnReset);
                }
                host.addView(saveRow);
            }
        };
        renderRef[0].run();
        dlg.show();
    }

    private static void showImportRulesJsonDialog(
            final Activity activity, final UiTheme theme, final Runnable onImported) {
        LinearLayout box = new LinearLayout(activity);
        box.setOrientation(LinearLayout.VERTICAL);
        final Dialog d = createBottomSheet(activity, theme, box);
        box.addView(buildHeaderRow(activity, theme, "Import .JSON League Preset", d));
        box.addView(spaceV(activity, 8));

        final EditText et = makeInput(activity, theme, "Paste exported LeagueRules .json content here...", false);
        et.setSingleLine(false);
        et.setMinLines(5);
        box.addView(et);
        box.addView(spaceV(activity, 10));

        TextView btnApply = makeActionPill(activity, "Import & Merge Rules", GOLD_BG, GOLD_FG);
        btnApply.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                try {
                    JSONObject parsed = new JSONObject(et.getText().toString().trim());
                    JSONObject incoming = parsed.optJSONObject("overrides") != null
                            ? parsed.optJSONObject("overrides")
                            : parsed;
                    JSONObject cur = loadRuleOverridesJson(activity);
                    Iterator<String> keys = incoming.keys();
                    int count = 0;
                    while (keys.hasNext()) {
                        String k = keys.next();
                        JSONObject item = incoming.optJSONObject(k);
                        if (item != null) {
                            cur.put(k, item);
                            count++;
                        }
                    }
                    activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                            .edit()
                            .putString(KEY_RULE_OVERRIDES, cur.toString())
                            .apply();
                    Toast.makeText(activity, "Imported " + count + " division rule overrides!", Toast.LENGTH_SHORT).show();
                    d.dismiss();
                    if (onImported != null) onImported.run();
                } catch (Exception e) {
                    Toast.makeText(activity, "Invalid JSON format", Toast.LENGTH_SHORT).show();
                }
            }
        });
        box.addView(btnApply);
        d.show();
    }

    // ========================================================================
    // 2. 1-TAP 2026 -> 2027 SEASON ARCHIVE VAULT & ROSTER AGE-UP WIZARD
    // ========================================================================

    public static JSONArray loadArchivedSeasonVaults(Context ctx) {
        String raw = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_SEASON_VAULTS, "[]");
        try {
            return new JSONArray(raw == null ? "[]" : raw);
        } catch (Exception e) {
            return new JSONArray();
        }
    }

    public static void showSeasonRolloverWizardSheet(
            final Activity activity,
            final UiTheme theme,
            final SidelineDatabaseHelper dbHelper,
            final String currentLevelId,
            final SeasonRolloverListener listener) {
        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        final Dialog dlg = createBottomSheet(activity, theme, root);

        root.addView(buildHeaderRow(activity, theme, "2026 → 2027 Season Vault & Age-Up", dlg));
        root.addView(spaceV(activity, 8));

        final LinearLayout host = new LinearLayout(activity);
        host.setOrientation(LinearLayout.VERTICAL);
        root.addView(host);

        final Runnable[] renderRef = new Runnable[1];
        renderRef[0] = new Runnable() {
            @Override
            public void run() {
                host.removeAllViews();
                final String curYr = getActiveSeasonYear(activity);
                final int curNum = parseIntSafe(curYr, 2026);
                final String nextYr = String.valueOf(curNum + 1);
                final List<SidelineDatabaseHelper.SavedGameSummary> savedGames = dbHelper.listSavedGames();
                final List<GameState.RosterPlayer> roster = dbHelper.listFamilyPlayers();
                final JSONArray vaults = loadArchivedSeasonVaults(activity);
                final String nextDiv = nextAgeUpDivisionId(currentLevelId);

                LinearLayout statsCard = makeCard(activity, theme);
                statsCard.addView(makeLabel(
                        activity,
                        "ACTIVE SEASON: " + curYr + "  •  " + savedGames.size() + " Saved Games  •  "
                                + roster.size() + " Roster Players",
                        12.5f,
                        GOLD_BG,
                        true));
                statsCard.addView(spaceV(activity, 8));

                final EditText etTitle = makeInput(activity, theme, "Vault Archive Title", false);
                etTitle.setText(curYr + " Season Vault");
                statsCard.addView(etTitle);
                statsCard.addView(spaceV(activity, 7));

                final EditText etNextYr = makeInput(activity, theme, "New Active Season Year", true);
                etNextYr.setText(nextYr);
                statsCard.addView(etNextYr);
                statsCard.addView(spaceV(activity, 8));

                final CheckBox chkAgeUp = new CheckBox(activity);
                chkAgeUp.setChecked(true);
                chkAgeUp.setText("Roll returning youth players +1 Age/Bracket (" + currentLevelId + " → " + nextDiv + ")");
                chkAgeUp.setTextColor(theme.textPrimary);
                chkAgeUp.setTextSize(12f);
                statsCard.addView(chkAgeUp);

                final CheckBox chkReset = new CheckBox(activity);
                chkReset.setChecked(true);
                chkReset.setText("Clear active Season Hub games to 0-0 after locking into Vault");
                chkReset.setTextColor(theme.textPrimary);
                chkReset.setTextSize(12f);
                statsCard.addView(chkReset);
                statsCard.addView(spaceV(activity, 10));

                TextView btnRun = makeActionPill(
                        activity,
                        "Archive " + curYr + " Vault & Launch " + nextYr + " Season",
                        GOLD_BG,
                        GOLD_FG);
                btnRun.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        try {
                            JSONObject snap = new JSONObject();
                            snap.put("id", "vault_" + System.currentTimeMillis());
                            snap.put("title", etTitle.getText().toString().trim().isEmpty()
                                    ? (curYr + " Season Vault")
                                    : etTitle.getText().toString().trim());
                            snap.put("seasonYear", curYr);
                            snap.put("archivedAt", new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date()));
                            JSONArray gArr = new JSONArray();
                            for (SidelineDatabaseHelper.SavedGameSummary sg : savedGames) {
                                JSONObject go = new JSONObject();
                                go.put("title", sg.title);
                                go.put("levelId", sg.levelId);
                                go.put("awayName", sg.awayName);
                                go.put("awayScore", sg.awayScore);
                                go.put("homeName", sg.homeName);
                                go.put("homeScore", sg.homeScore);
                                gArr.put(go);
                            }
                            snap.put("games", gArr);
                            snap.put("rosterCount", roster.size());

                            JSONArray nextVaults = new JSONArray();
                            nextVaults.put(snap);
                            for (int i = 0; i < Math.min(11, vaults.length()); i++) {
                                nextVaults.put(vaults.optJSONObject(i));
                            }
                            activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                                    .edit()
                                    .putString(KEY_SEASON_VAULTS, nextVaults.toString())
                                    .apply();

                            String targetYr = etNextYr.getText().toString().trim();
                            if (targetYr.isEmpty()) targetYr = nextYr;
                            setActiveSeasonYear(activity, targetYr);

                            String appliedLevel = currentLevelId;
                            if (chkAgeUp.isChecked()) {
                                appliedLevel = nextDiv;
                                for (GameState.RosterPlayer rp : roster) {
                                    if (rp.dbId > 0 && currentLevelId.equals(rp.levelId)) {
                                        dbHelper.updateFamilyPlayerLevelId(rp.dbId, nextDiv);
                                    }
                                }
                            }
                            if (chkReset.isChecked()) {
                                dbHelper.clearAllSavedGames();
                            }
                            if (listener != null) {
                                listener.onRolloverApplied(targetYr, appliedLevel, chkReset.isChecked());
                            }
                            Toast.makeText(
                                    activity,
                                    "Locked " + curYr + " Vault & rolled over to " + targetYr + "!",
                                    Toast.LENGTH_SHORT).show();
                            renderRef[0].run();
                        } catch (Exception ignored) {
                        }
                    }
                });
                statsCard.addView(btnRun);
                host.addView(statsCard);
                host.addView(spaceV(activity, 12));

                host.addView(makeLabel(
                        activity,
                        "ARCHIVED READ-ONLY SEASON VAULTS (" + vaults.length() + ")",
                        11.5f,
                        GOLD_BG,
                        true));
                host.addView(spaceV(activity, 6));

                if (vaults.length() == 0) {
                    host.addView(makeLabel(
                            activity,
                            "No archived season vaults yet. Current games stay live until you archive above.",
                            12.5f,
                            theme.textSecondary,
                            false));
                } else {
                    for (int i = 0; i < vaults.length(); i++) {
                        final JSONObject vo = vaults.optJSONObject(i);
                        if (vo == null) continue;
                        LinearLayout vCard = makeCard(activity, theme);
                        JSONArray gList = vo.optJSONArray("games");
                        int gCount = gList == null ? 0 : gList.length();

                        LinearLayout top = new LinearLayout(activity);
                        top.setOrientation(LinearLayout.HORIZONTAL);
                        top.setGravity(Gravity.CENTER_VERTICAL);
                        TextView tvT = makeLabel(
                                activity,
                                vo.optString("title", "Season Vault") + " (" + gCount + " games)",
                                13.5f,
                                Color.WHITE,
                                true);
                        top.addView(tvT, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                        TextView btnShare = makeMicroBadge(activity, "SHARE .JSON", 0x33FCC934, GOLD_BG);
                        btnShare.setOnClickListener(new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                try {
                                    shareTextAsFile(
                                            activity,
                                            vo.optString("title", "SeasonVault").replaceAll("[^A-Za-z0-9_-]", "_") + ".json",
                                            "application/json",
                                            vo.toString(2),
                                            "Share Archived Season Vault");
                                } catch (Exception ignored) {
                                }
                            }
                        });
                        top.addView(btnShare);
                        vCard.addView(top);

                        if (gList != null && gList.length() > 0) {
                            vCard.addView(spaceV(activity, 6));
                            for (int k = 0; k < Math.min(6, gList.length()); k++) {
                                JSONObject gm = gList.optJSONObject(k);
                                if (gm == null) continue;
                                vCard.addView(makeLabel(
                                        activity,
                                        "• " + gm.optString("awayName", "Away") + " " + gm.optInt("awayScore", 0)
                                                + " - " + gm.optInt("homeScore", 0) + " " + gm.optString("homeName", "Home"),
                                        11.5f,
                                        theme.textSecondary,
                                        false));
                            }
                        }
                        host.addView(vCard);
                        host.addView(spaceV(activity, 8));
                    }
                }
            }
        };
        renderRef[0].run();
        dlg.show();
    }

    // ========================================================================
    // 3. OFFSEASON CAMP & COMBINE PROGRESSION LOG (100% REAL LOGGED REPS)
    // ========================================================================

    public static JSONArray loadOffseasonReps(Context ctx) {
        String raw = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_OFFSEASON_REPS, "[]");
        try {
            return new JSONArray(raw == null ? "[]" : raw);
        } catch (Exception e) {
            return new JSONArray();
        }
    }

    public static void showOffseasonProgressionSheet(
            final Activity activity,
            final UiTheme theme,
            final List<GameState.RosterPlayer> roster,
            final double lastCombineStopwatchSec) {
        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        final Dialog dlg = createBottomSheet(activity, theme, root);

        root.addView(buildHeaderRow(activity, theme, "2027 Offseason Progression Log", dlg));
        root.addView(spaceV(activity, 8));

        final LinearLayout host = new LinearLayout(activity);
        host.setOrientation(LinearLayout.VERTICAL);
        root.addView(host);

        final Runnable[] renderRef = new Runnable[1];
        renderRef[0] = new Runnable() {
            @Override
            public void run() {
                host.removeAllViews();
                final JSONArray reps = loadOffseasonReps(activity);
                final String today = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());

                LinearLayout form = makeCard(activity, theme);
                form.addView(makeLabel(
                        activity,
                        "LOG REAL WORKOUT / CAMP BENCHMARK (ZERO SYNTHETIC NUMBERS)",
                        11f,
                        GOLD_BG,
                        true));
                form.addView(spaceV(activity, 6));

                final EditText etAthlete = makeInput(activity, theme, "Athlete Name & Jersey #", false);
                if (roster != null && !roster.isEmpty()) {
                    HorizontalScrollView pScroll = new HorizontalScrollView(activity);
                    pScroll.setHorizontalScrollBarEnabled(false);
                    LinearLayout pRow = new LinearLayout(activity);
                    pRow.setOrientation(LinearLayout.HORIZONTAL);
                    for (int i = 0; i < Math.min(20, roster.size()); i++) {
                        final String tag = roster.get(i).displayTag();
                        TextView chip = makeMicroBadge(activity, tag, 0x22FFFFFF, Color.WHITE);
                        chip.setOnClickListener(new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                etAthlete.setText(tag);
                            }
                        });
                        pRow.addView(chip);
                        pRow.addView(spaceH(activity, 5));
                    }
                    pScroll.addView(pRow);
                    form.addView(pScroll);
                    form.addView(spaceV(activity, 6));
                }
                form.addView(etAthlete);
                form.addView(spaceV(activity, 6));

                LinearLayout row1 = new LinearLayout(activity);
                row1.setOrientation(LinearLayout.HORIZONTAL);
                final EditText etDate = makeInput(activity, theme, "Date (YYYY-MM-DD)", false);
                etDate.setText(today);
                row1.addView(etDate, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                row1.addView(spaceH(activity, 6));

                final EditText et40 = makeDecimalInput(activity, theme, "40-Yd (sec)");
                row1.addView(et40, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                if (lastCombineStopwatchSec > 0.5) {
                    row1.addView(spaceH(activity, 5));
                    final String fmt = String.format(Locale.US, "%.2f", lastCombineStopwatchSec);
                    TextView btnPull = makeActionPill(activity, fmt + "s", 0x3350E39A, EMERALD);
                    btnPull.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            et40.setText(fmt);
                        }
                    });
                    row1.addView(btnPull);
                }
                form.addView(row1);
                form.addView(spaceV(activity, 6));

                LinearLayout row2 = new LinearLayout(activity);
                row2.setOrientation(LinearLayout.HORIZONTAL);
                final EditText etShuttle = makeDecimalInput(activity, theme, "5-10-5 Shuttle (s)");
                row2.addView(etShuttle, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                row2.addView(spaceH(activity, 6));
                final EditText etBroad = makeDecimalInput(activity, theme, "Broad Jump (in)");
                row2.addView(etBroad, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                form.addView(row2);
                form.addView(spaceV(activity, 6));

                LinearLayout row3 = new LinearLayout(activity);
                row3.setOrientation(LinearLayout.HORIZONTAL);
                final EditText etVert = makeDecimalInput(activity, theme, "Vertical (in)");
                row3.addView(etVert, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                row3.addView(spaceH(activity, 6));
                final EditText etWt = makeDecimalInput(activity, theme, "Weight (lbs)");
                row3.addView(etWt, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                row3.addView(spaceH(activity, 6));
                final EditText etHt = makeInput(activity, theme, "Height", false);
                row3.addView(etHt, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.9f));
                form.addView(row3);
                form.addView(spaceV(activity, 8));

                LinearLayout actRow = new LinearLayout(activity);
                actRow.setOrientation(LinearLayout.HORIZONTAL);
                TextView btnAdd = makeActionPill(activity, "+ Log Real Rep", theme.primary, theme.onPrimary);
                btnAdd.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        String ath = etAthlete.getText().toString().trim();
                        if (ath.isEmpty()) {
                            Toast.makeText(activity, "Enter or tap an athlete name first", Toast.LENGTH_SHORT).show();
                            return;
                        }
                        double v40 = parseDoubleSafe(et40.getText().toString(), 0);
                        double vSh = parseDoubleSafe(etShuttle.getText().toString(), 0);
                        double vBr = parseDoubleSafe(etBroad.getText().toString(), 0);
                        double vVt = parseDoubleSafe(etVert.getText().toString(), 0);
                        double vWt = parseDoubleSafe(etWt.getText().toString(), 0);
                        String vHt = etHt.getText().toString().trim();
                        if (v40 <= 0 && vSh <= 0 && vBr <= 0 && vVt <= 0 && vWt <= 0 && vHt.isEmpty()) {
                            Toast.makeText(activity, "Enter at least one real measurement", Toast.LENGTH_SHORT).show();
                            return;
                        }
                        try {
                            JSONObject o = new JSONObject();
                            o.put("id", "rep_" + System.currentTimeMillis());
                            o.put("athlete", ath);
                            o.put("dateIso", etDate.getText().toString().trim().isEmpty() ? today : etDate.getText().toString().trim());
                            if (v40 > 0) o.put("fortySec", v40);
                            if (vSh > 0) o.put("shuttleSec", vSh);
                            if (vBr > 0) o.put("broadIn", vBr);
                            if (vVt > 0) o.put("vertIn", vVt);
                            if (vWt > 0) o.put("weightLbs", vWt);
                            if (!vHt.isEmpty()) o.put("heightStr", vHt);
                            JSONArray arr = loadOffseasonReps(activity);
                            arr.put(o);
                            activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                                    .edit()
                                    .putString(KEY_OFFSEASON_REPS, arr.toString())
                                    .apply();
                            renderRef[0].run();
                        } catch (Exception ignored) {
                        }
                    }
                });
                actRow.addView(btnAdd, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                if (reps.length() > 0) {
                    actRow.addView(spaceH(activity, 8));
                    TextView btnCsv = makeActionPill(activity, "Export .CSV", GOLD_BG, GOLD_FG);
                    btnCsv.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            StringBuilder sb = new StringBuilder("Date,Athlete,40_Yd_Sec,Shuttle_Sec,Broad_In,Vert_In,Weight_Lbs,Height\n");
                            for (int i = 0; i < reps.length(); i++) {
                                JSONObject r = reps.optJSONObject(i);
                                if (r == null) continue;
                                sb.append(r.optString("dateIso", "")).append(',')
                                        .append('"').append(r.optString("athlete", "").replace("\"", "\"\"")).append("\",")
                                        .append(r.optDouble("fortySec", 0) > 0 ? r.optDouble("fortySec") : "").append(',')
                                        .append(r.optDouble("shuttleSec", 0) > 0 ? r.optDouble("shuttleSec") : "").append(',')
                                        .append(r.optDouble("broadIn", 0) > 0 ? r.optDouble("broadIn") : "").append(',')
                                        .append(r.optDouble("vertIn", 0) > 0 ? r.optDouble("vertIn") : "").append(',')
                                        .append(r.optDouble("weightLbs", 0) > 0 ? r.optDouble("weightLbs") : "").append(',')
                                        .append('"').append(r.optString("heightStr", "")).append("\"\n");
                            }
                            shareTextAsFile(
                                    activity,
                                    "SidelineFamily-Offseason-Progression.csv",
                                    "text/csv",
                                    sb.toString(),
                                    "Share Offseason Progression .CSV");
                        }
                    });
                    actRow.addView(btnCsv);
                }
                form.addView(actRow);
                host.addView(form);
                host.addView(spaceV(activity, 10));

                if (reps.length() == 0) {
                    host.addView(makeLabel(
                            activity,
                            "No offseason workouts recorded yet. Time a 40-yd sprint or enter a real camp measurement above.",
                            12.5f,
                            theme.textSecondary,
                            false));
                    return;
                }

                Map<String, List<JSONObject>> byAth = new LinkedHashMap<>();
                for (int i = 0; i < reps.length(); i++) {
                    JSONObject r = reps.optJSONObject(i);
                    if (r == null) continue;
                    String a = r.optString("athlete", "");
                    if (a.isEmpty()) continue;
                    if (!byAth.containsKey(a)) byAth.put(a, new ArrayList<JSONObject>());
                    byAth.get(a).add(r);
                }

                for (Map.Entry<String, List<JSONObject>> entry : byAth.entrySet()) {
                    List<JSONObject> rows = entry.getValue();
                    Collections.sort(rows, new Comparator<JSONObject>() {
                        @Override
                        public int compare(JSONObject a, JSONObject b) {
                            return a.optString("dateIso", "").compareTo(b.optString("dateIso", ""));
                        }
                    });

                    double first40 = firstPositive(rows, "fortySec");
                    double last40 = lastPositive(rows, "fortySec");
                    double firstWt = firstPositive(rows, "weightLbs");
                    double lastWt = lastPositive(rows, "weightLbs");

                    LinearLayout card = makeCard(activity, theme);
                    StringBuilder hdr = new StringBuilder(entry.getKey());
                    if (last40 > 0) {
                        hdr.append("  •  40: ").append(String.format(Locale.US, "%.2fs", last40));
                        if (rows.size() > 1 && first40 > 0 && Math.abs(last40 - first40) >= 0.01) {
                            double d = last40 - first40;
                            hdr.append(String.format(Locale.US, " (%s%.2fs)", d > 0 ? "+" : "", d));
                        }
                    }
                    if (lastWt > 0) {
                        hdr.append("  •  ").append(String.format(Locale.US, "%.1f lbs", lastWt));
                        if (rows.size() > 1 && firstWt > 0 && Math.abs(lastWt - firstWt) >= 0.1) {
                            double d = lastWt - firstWt;
                            hdr.append(String.format(Locale.US, " (%s%.1f)", d > 0 ? "+" : "", d));
                        }
                    }
                    card.addView(makeLabel(activity, hdr.toString(), 13f, GOLD_BG, true));
                    card.addView(spaceV(activity, 5));

                    for (int k = rows.size() - 1; k >= 0; k--) {
                        final JSONObject r = rows.get(k);
                        final String repId = r.optString("id", "");
                        LinearLayout line = new LinearLayout(activity);
                        line.setOrientation(LinearLayout.HORIZONTAL);
                        line.setGravity(Gravity.CENTER_VERTICAL);

                        List<String> parts = new ArrayList<>();
                        if (r.optDouble("fortySec", 0) > 0) parts.add(String.format(Locale.US, "40: %.2fs", r.optDouble("fortySec")));
                        if (r.optDouble("shuttleSec", 0) > 0) parts.add(String.format(Locale.US, "Shuttle: %.2fs", r.optDouble("shuttleSec")));
                        if (r.optDouble("broadIn", 0) > 0) parts.add(String.format(Locale.US, "Broad: %.1f\"", r.optDouble("broadIn")));
                        if (r.optDouble("vertIn", 0) > 0) parts.add(String.format(Locale.US, "Vert: %.1f\"", r.optDouble("vertIn")));
                        if (r.optDouble("weightLbs", 0) > 0) parts.add(String.format(Locale.US, "%.1f lbs", r.optDouble("weightLbs")));
                        if (!r.optString("heightStr", "").isEmpty()) parts.add(r.optString("heightStr"));

                        StringBuilder txt = new StringBuilder(r.optString("dateIso", "")).append("  •  ");
                        for (int p = 0; p < parts.size(); p++) {
                            if (p > 0) txt.append(" • ");
                            txt.append(parts.get(p));
                        }
                        TextView tvL = makeLabel(activity, txt.toString(), 11.8f, theme.textPrimary, false);
                        ProStudioUi.applyTabularSans(tvL, 0.01f);
                        line.addView(tvL, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                        TextView del = makeLabel(activity, "✕", 12f, CRIMSON, true);
                        del.setPadding(dp(activity, 8), dp(activity, 2), dp(activity, 4), dp(activity, 2));
                        del.setOnClickListener(new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                JSONArray next = new JSONArray();
                                for (int m = 0; m < reps.length(); m++) {
                                    JSONObject item = reps.optJSONObject(m);
                                    if (item != null && !repId.equals(item.optString("id", ""))) {
                                        next.put(item);
                                    }
                                }
                                activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                                        .edit()
                                        .putString(KEY_OFFSEASON_REPS, next.toString())
                                        .apply();
                                renderRef[0].run();
                            }
                        });
                        line.addView(del);
                        card.addView(line);
                        card.addView(spaceV(activity, 3));
                    }
                    host.addView(card);
                    host.addView(spaceV(activity, 8));
                }
            }
        };
        renderRef[0].run();
        dlg.show();
    }

    private static double firstPositive(List<JSONObject> rows, String key) {
        for (JSONObject r : rows) {
            double v = r.optDouble(key, 0);
            if (v > 0) return v;
        }
        return 0;
    }

    private static double lastPositive(List<JSONObject> rows, String key) {
        for (int i = rows.size() - 1; i >= 0; i--) {
            double v = rows.get(i).optDouble(key, 0);
            if (v > 0) return v;
        }
        return 0;
    }

    // ========================================================================
    // 4. LIVE PRE-KICKOFF INJURY WIRE & TRANSACTIONS FEED
    // ========================================================================

    public static void showLiveInjuryAndTransactionsSheet(
            final Activity activity, final UiTheme theme) {
        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        final Dialog dlg = createBottomSheet(activity, theme, root);

        root.addView(buildHeaderRow(activity, theme, "Live Injury & Transactions Wire", dlg));
        root.addView(spaceV(activity, 8));

        final LinearLayout host = new LinearLayout(activity);
        host.setOrientation(LinearLayout.VERTICAL);
        host.addView(makeLabel(
                activity,
                "Loading live ESPN pre-kickoff injury designations & official NFL/NCAA transactions...",
                12.5f,
                theme.textSecondary,
                false));
        root.addView(host);
        dlg.show();

        final Set<String> favs = Wave7LiveHubSuite.loadFavorites(activity);
        IO_POOL.execute(new Runnable() {
            @Override
            public void run() {
                JSONObject wirePayload = null;
                try {
                    StringBuilder favCsv = new StringBuilder();
                    int c = 0;
                    for (String f : favs) {
                        if (c >= 8) break;
                        if (favCsv.length() > 0) favCsv.append(',');
                        favCsv.append(f);
                        c++;
                    }
                    String url = CLOUD_API_BASE + "/api/football-hub/team-wire?league=all"
                            + (favCsv.length() > 0
                                    ? ("&teams=" + URLEncoder.encode(favCsv.toString(), "UTF-8"))
                                    : "");
                    wirePayload = EspnRosterClient.getJson(url);
                } catch (Exception e) {
                    // Direct ESPN transactions fallback
                    try {
                        JSONObject directTx = EspnRosterClient.getJson(
                                "https://site.api.espn.com/apis/site/v2/sports/football/nfl/transactions?limit=35");
                        wirePayload = new JSONObject();
                        JSONArray txOut = new JSONArray();
                        JSONArray rawArr = directTx.optJSONArray("transactions");
                        if (rawArr != null) {
                            for (int i = 0; i < rawArr.length(); i++) {
                                JSONObject item = rawArr.optJSONObject(i);
                                if (item == null) continue;
                                JSONObject tm = item.optJSONObject("team");
                                String abbr = tm != null ? tm.optString("abbreviation", "") : "";
                                JSONObject row = new JSONObject();
                                row.put("league", "NFL");
                                row.put("teamAbbrev", abbr);
                                row.put("teamName", tm != null ? tm.optString("displayName", abbr) : "NFL");
                                row.put("dateIso", item.optString("date", ""));
                                row.put("description", item.optString("description", ""));
                                row.put("isFavorite", favs.contains("nfl:" + abbr.toUpperCase(Locale.US)));
                                txOut.put(row);
                            }
                        }
                        wirePayload.put("injuries", new JSONArray());
                        wirePayload.put("transactions", txOut);
                    } catch (Exception ignored) {
                    }
                }

                final JSONObject finalData = wirePayload;
                MAIN.post(new Runnable() {
                    @Override
                    public void run() {
                        if (activity.isFinishing() || !dlg.isShowing()) return;
                        renderInjuryAndTxWireContent(activity, theme, host, finalData, favs);
                    }
                });
            }
        });
    }

    private static void renderInjuryAndTxWireContent(
            final Activity activity,
            final UiTheme theme,
            final LinearLayout host,
            final JSONObject data,
            final Set<String> favs) {
        final String[] tab = {"all"};
        final Runnable[] renderRef = new Runnable[1];
        renderRef[0] = new Runnable() {
            @Override
            public void run() {
                host.removeAllViews();
                if (data == null) {
                    host.addView(makeLabel(
                            activity,
                            "Live Injury & Transactions Wire temporarily unreachable. Check network connection.",
                            12.5f,
                            theme.textSecondary,
                            false));
                    return;
                }
                JSONArray injuries = data.optJSONArray("injuries") != null ? data.optJSONArray("injuries") : new JSONArray();
                JSONArray txs = data.optJSONArray("transactions") != null ? data.optJSONArray("transactions") : new JSONArray();

                HorizontalScrollView tScroll = new HorizontalScrollView(activity);
                tScroll.setHorizontalScrollBarEnabled(false);
                LinearLayout tRow = new LinearLayout(activity);
                tRow.setOrientation(LinearLayout.HORIZONTAL);
                String[][] tabs = {
                    {"all", "All (" + (injuries.length() + txs.length()) + ")"},
                    {"favs", "★ My Teams (" + favs.size() + ")"},
                    {"injuries", "Injury Report (" + injuries.length() + ")"},
                    {"tx", "Transactions (" + txs.length() + ")"}
                };
                for (final String[] tb : tabs) {
                    boolean sel = tb[0].equals(tab[0]);
                    TextView chip = makeActionPill(
                            activity,
                            tb[1],
                            sel ? GOLD_BG : theme.glassCardBg,
                            sel ? GOLD_FG : theme.textPrimary);
                    chip.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            tab[0] = tb[0];
                            renderRef[0].run();
                        }
                    });
                    tRow.addView(chip);
                    tRow.addView(spaceH(activity, 6));
                }
                tScroll.addView(tRow);
                host.addView(tScroll);
                host.addView(spaceV(activity, 10));

                if (!"tx".equals(tab[0])) {
                    host.addView(makeLabel(activity, "PRE-KICKOFF INJURY & ROSTER STATUS", 11f, GOLD_BG, true));
                    host.addView(spaceV(activity, 6));
                    int shownInj = 0;
                    for (int i = 0; i < Math.min(35, injuries.length()); i++) {
                        final JSONObject inj = injuries.optJSONObject(i);
                        if (inj == null) continue;
                        if ("favs".equals(tab[0]) && !inj.optBoolean("isFavorite", false)) continue;
                        shownInj++;

                        LinearLayout card = makeCard(activity, theme);
                        LinearLayout top = new LinearLayout(activity);
                        top.setOrientation(LinearLayout.HORIZONTAL);
                        top.setGravity(Gravity.CENTER_VERTICAL);

                        String nm = inj.optString("name", "Athlete");
                        String jsy = inj.optString("jersey", "");
                        String tmAb = inj.optString("teamAbbrev", "");
                        String pos = inj.optString("position", "");
                        String st = inj.optString("status", "NOTE");

                        TextView tvName = makeLabel(
                                activity,
                                nm + (jsy.isEmpty() ? "" : (" #" + jsy)) + "  •  " + tmAb + " " + pos,
                                13f,
                                Color.WHITE,
                                true);
                        top.addView(tvName, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                        int stBg = ("OUT".equals(st) || "IR".equals(st)) ? 0x33FF5C6C : 0x33FCC934;
                        int stFg = ("OUT".equals(st) || "IR".equals(st)) ? CRIMSON : GOLD_BG;
                        top.addView(makeMicroBadge(activity, st, stBg, stFg));
                        card.addView(top);

                        String det = inj.optString("detail", "");
                        if (!det.isEmpty()) {
                            card.addView(spaceV(activity, 3));
                            card.addView(makeLabel(activity, det, 11.5f, theme.textSecondary, false));
                        }
                        card.setOnClickListener(new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                Wave9UtilitySuite.showLiveAthleteDossierSheet(
                                        activity,
                                        theme,
                                        inj.optString("league", "nfl"),
                                        inj.optString("athleteId", ""),
                                        inj.optString("name", ""),
                                        inj.optString("teamAbbrev", ""));
                            }
                        });
                        host.addView(card);
                        host.addView(spaceV(activity, 6));
                    }
                    if (shownInj == 0) {
                        host.addView(makeLabel(
                                activity,
                                favs.isEmpty()
                                        ? "Star your favorite NFL/NCAA teams (★) on Live Scores to pull full team injury designations."
                                        : "No active injury designations reported for this filter.",
                                12f,
                                theme.textSecondary,
                                false));
                        host.addView(spaceV(activity, 8));
                    }
                }

                if (!"injuries".equals(tab[0])) {
                    host.addView(makeLabel(activity, "OFFICIAL ROSTER TRANSACTIONS WIRE", 11f, EMERALD, true));
                    host.addView(spaceV(activity, 6));
                    int shownTx = 0;
                    for (int i = 0; i < Math.min(35, txs.length()); i++) {
                        JSONObject tx = txs.optJSONObject(i);
                        if (tx == null) continue;
                        if ("favs".equals(tab[0]) && !tx.optBoolean("isFavorite", false)) continue;
                        shownTx++;
                        LinearLayout card = makeCard(activity, theme);
                        String dt = tx.optString("dateIso", "");
                        if (dt.length() >= 10) dt = dt.substring(0, 10);
                        card.addView(makeLabel(
                                activity,
                                tx.optString("teamName", tx.optString("league", "NFL"))
                                        + (dt.isEmpty() ? "" : ("  •  " + dt)),
                                11.5f,
                                GOLD_BG,
                                true));
                        card.addView(spaceV(activity, 3));
                        card.addView(makeLabel(activity, tx.optString("description", ""), 12.2f, Color.WHITE, false));
                        host.addView(card);
                        host.addView(spaceV(activity, 6));
                    }
                    if (shownTx == 0) {
                        host.addView(makeLabel(
                                activity,
                                "No live roster transactions matching this filter right now.",
                                12f,
                                theme.textSecondary,
                                false));
                    }
                }
            }
        };
        renderRef[0].run();
    }

    // ========================================================================
    // 5. LIVE 2027 NFL DRAFT ORDER (1-32) & PLAYOFF CLINCHING / BUBBLE SECTION
    // ========================================================================

    public static void appendDraftOrderAndBubbleRows(
            final Activity activity,
            final UiTheme theme,
            final LinearLayout card,
            final List<Wave7LiveHubSuite.StandingsRow> nflStandings) {
        TextView hdr = makeLabel(
                activity,
                "2027 NFL DRAFT ORDER (1–32) & PLAYOFF BUBBLE • LIVE ESPN W-L-T",
                10.5f,
                GOLD_BG,
                true);
        ProStudioUi.applyMicroLabel(hdr);
        card.addView(hdr);
        card.addView(spaceV(activity, 8));

        if (nflStandings == null || nflStandings.isEmpty()) {
            card.addView(makeLabel(
                    activity,
                    "Waiting for live ESPN NFL standings to compute 1–32 Draft Order & Playoff Bubble...",
                    12.5f,
                    theme.textSecondary,
                    false));
            return;
        }

        List<Wave7LiveHubSuite.StandingsRow> nonPlayoff = new ArrayList<>();
        List<Wave7LiveHubSuite.StandingsRow> playoffBound = new ArrayList<>();
        for (Wave7LiveHubSuite.StandingsRow r : nflStandings) {
            if (r.seed >= 1 && r.seed <= 7) playoffBound.add(r);
            else nonPlayoff.add(r);
        }

        Comparator<Wave7LiveHubSuite.StandingsRow> draftCmp = new Comparator<Wave7LiveHubSuite.StandingsRow>() {
            @Override
            public int compare(Wave7LiveHubSuite.StandingsRow a, Wave7LiveHubSuite.StandingsRow b) {
                int c = Double.compare(a.winPctNum, b.winPctNum);
                if (c != 0) return c;
                return a.diffNum - b.diffNum;
            }
        };
        Collections.sort(nonPlayoff, draftCmp);
        Collections.sort(playoffBound, new Comparator<Wave7LiveHubSuite.StandingsRow>() {
            @Override
            public int compare(Wave7LiveHubSuite.StandingsRow a, Wave7LiveHubSuite.StandingsRow b) {
                if (b.seed != a.seed) return b.seed - a.seed;
                int c = Double.compare(a.winPctNum, b.winPctNum);
                if (c != 0) return c;
                return a.diffNum - b.diffNum;
            }
        });

        List<Wave7LiveHubSuite.StandingsRow> combined = new ArrayList<>(nonPlayoff.size() + playoffBound.size());
        combined.addAll(nonPlayoff);
        combined.addAll(playoffBound);

        for (int idx = 0; idx < combined.size(); idx++) {
            final Wave7LiveHubSuite.StandingsRow t = combined.get(idx);
            int pick = idx + 1;
            boolean topTen = pick <= 10;

            String bubbleLabel;
            int badgeCol;
            String cl = t.clincher == null ? "" : t.clincher.toLowerCase(Locale.US);
            if ("z".equals(cl) || "*".equals(cl)) {
                bubbleLabel = "CLINCHED #1 SEED";
                badgeCol = EMERALD;
            } else if ("y".equals(cl)) {
                bubbleLabel = "CLINCHED DIV";
                badgeCol = EMERALD;
            } else if ("x".equals(cl)) {
                bubbleLabel = "CLINCHED PLAYOFFS";
                badgeCol = EMERALD;
            } else if ("e".equals(cl)) {
                bubbleLabel = "ELIMINATED";
                badgeCol = CRIMSON;
            } else if (t.seed >= 1 && t.seed <= 4) {
                bubbleLabel = "DIV LEADER #" + t.seed;
                badgeCol = SKY;
            } else if (t.seed >= 5 && t.seed <= 7) {
                bubbleLabel = "WILD CARD #" + t.seed;
                badgeCol = SKY;
            } else {
                Wave7LiveHubSuite.StandingsRow seed7 = findConfSeed7(nflStandings, t.conference);
                if (seed7 != null) {
                    double gb = ((seed7.wins - t.wins) + (t.losses - seed7.losses)) / 2.0;
                    if (gb <= 2.5) {
                        bubbleLabel = gb <= 0.0
                                ? "ON BUBBLE (TIEBRK)"
                                : String.format(Locale.US, "IN HUNT (%.1f GB)", gb);
                        badgeCol = GOLD_BG;
                    } else {
                        bubbleLabel = "DRAFT LOTTERY";
                        badgeCol = theme.textSecondary;
                    }
                } else {
                    bubbleLabel = "IN THE HUNT";
                    badgeCol = GOLD_BG;
                }
            }

            LinearLayout row = new LinearLayout(activity);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(activity, 10), dp(activity, 8), dp(activity, 10), dp(activity, 8));
            row.setBackground(UiTheme.roundedShape(
                    activity,
                    topTen ? 0x1AFCC934 : theme.glassTileBg,
                    14f,
                    topTen ? 0x55FCC934 : theme.glassRimStroke,
                    1f));

            TextView pk = makeLabel(activity, "#" + pick, 13.5f, topTen ? GOLD_BG : Color.WHITE, true);
            ProStudioUi.applyTabularDisplay(pk, 0f);
            pk.setWidth(dp(activity, 34));
            row.addView(pk);

            ProStudioUi.TeamCrestView crest = new ProStudioUi.TeamCrestView(activity);
            crest.bindTeam(t.name, t.colorInt, t.logoUrl, false);
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(dp(activity, 26), dp(activity, 26));
            clp.rightMargin = dp(activity, 8);
            row.addView(crest, clp);

            LinearLayout mid = new LinearLayout(activity);
            mid.setOrientation(LinearLayout.VERTICAL);
            mid.addView(makeLabel(activity, t.name + " (" + t.conference + ")", 13f, theme.textPrimary, true));
            mid.addView(makeLabel(activity, bubbleLabel + " • Tap for Schedule & TV", 10f, badgeCol, true));
            row.addView(mid, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            LinearLayout right = new LinearLayout(activity);
            right.setOrientation(LinearLayout.VERTICAL);
            right.setGravity(Gravity.END);
            TextView recTv = makeLabel(activity, t.record, 12.8f, theme.textPrimary, true);
            ProStudioUi.applyTabularSans(recTv, 0.02f);
            right.addView(recTv);
            TextView dfTv = makeLabel(activity, "DIFF " + t.diff, 10f, theme.textSecondary, true);
            ProStudioUi.applyTabularSans(dfTv, 0.02f);
            right.addView(dfTv);
            row.addView(right);

            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Wave9UtilitySuite.showTeamSeasonScheduleSheet(
                            activity, theme, "nfl", t.teamId, t.abbrev, t.name);
                }
            });
            UiTheme.attachSpringPress(row);

            card.addView(row);
            card.addView(spaceV(activity, pick == 18 ? 10 : 5));
        }
    }

    private static Wave7LiveHubSuite.StandingsRow findConfSeed7(
            List<Wave7LiveHubSuite.StandingsRow> list, String conf) {
        for (Wave7LiveHubSuite.StandingsRow r : list) {
            if (r.seed == 7 && r.conference != null && r.conference.equalsIgnoreCase(conf)) {
                return r;
            }
        }
        return null;
    }

    // ========================================================================
    // 6. PRACTICE SCRIPT & MULTI-PERIOD AIRHORN TIMER (PHONE + BLUETOOTH PA)
    // ========================================================================

    public static List<JSONObject> loadPracticeBlocks(Context ctx) {
        List<JSONObject> out = new ArrayList<>();
        String raw = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_PRACTICE_SCRIPT, "[]");
        try {
            JSONArray arr = new JSONArray(raw == null ? "[]" : raw);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o != null) out.add(o);
            }
        } catch (Exception ignored) {
        }
        return out;
    }

    private static void savePracticeBlocks(Context ctx, List<JSONObject> list) {
        JSONArray arr = new JSONArray();
        for (JSONObject o : list) arr.put(o);
        ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_PRACTICE_SCRIPT, arr.toString())
                .apply();
        livePracticeSnapshot = new ArrayList<>(list);
    }

    private static void ensurePracticeTts(Context ctx) {
        if (practiceTts != null) return;
        try {
            practiceTts = new TextToSpeech(ctx.getApplicationContext(), new TextToSpeech.OnInitListener() {
                @Override
                public void onInit(int status) {
                    if (status == TextToSpeech.SUCCESS && practiceTts != null) {
                        practiceTts.setLanguage(Locale.US);
                        practiceTtsReady = true;
                    }
                }
            });
        } catch (Throwable ignored) {
        }
    }

    private static void firePracticeAirhorn(String periodTitle, int mins) {
        if (activePracticeSound != null) {
            activePracticeSound.playEvent("horn");
        }
        if (practiceTtsReady && practiceTts != null && periodTitle != null && !periodTitle.isEmpty()) {
            try {
                practiceTts.speak(
                        "Period change. Starting " + periodTitle + ", " + mins + " minutes.",
                        TextToSpeech.QUEUE_FLUSH,
                        null,
                        "prac_" + System.currentTimeMillis());
            } catch (Throwable ignored) {
            }
        }
    }

    public static void showPracticeScriptTimerSheet(
            final Activity activity,
            final UiTheme theme,
            final SoundHapticsEngine soundEngine) {
        activePracticeSound = soundEngine;
        ensurePracticeTts(activity);
        livePracticeSnapshot = loadPracticeBlocks(activity);

        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        final Dialog dlg = createBottomSheet(activity, theme, root);

        root.addView(buildHeaderRow(activity, theme, "Practice Script & Airhorn Timer", dlg));
        root.addView(spaceV(activity, 8));

        final LinearLayout host = new LinearLayout(activity);
        host.setOrientation(LinearLayout.VERTICAL);
        root.addView(host);

        final TextView[] liveReadoutRef = new TextView[1];
        final Runnable[] renderRef = new Runnable[1];

        practiceUiRefreshHook = new Runnable() {
            @Override
            public void run() {
                if (!dlg.isShowing() || activity.isFinishing()) {
                    if (practiceRunning && practiceRemainingSec == 0) {
                        advancePracticeBlockAuto(activity);
                    }
                    return;
                }
                if (practiceRunning && practiceRemainingSec == 0) {
                    advancePracticeBlockAuto(activity);
                    renderRef[0].run();
                } else if (liveReadoutRef[0] != null) {
                    liveReadoutRef[0].setText(GameState.formatClock(practiceRemainingSec));
                }
            }
        };

        renderRef[0] = new Runnable() {
            @Override
            public void run() {
                host.removeAllViews();
                final List<JSONObject> blocks = loadPracticeBlocks(activity);
                livePracticeSnapshot = new ArrayList<>(blocks);
                if (practiceActiveIdx >= blocks.size()) practiceActiveIdx = 0;

                int totalMins = 0;
                for (JSONObject b : blocks) totalMins += b.optInt("minutes", 10);
                JSONObject activeObj = (!blocks.isEmpty() && practiceActiveIdx < blocks.size())
                        ? blocks.get(practiceActiveIdx)
                        : null;

                LinearLayout hero = makeCard(activity, theme);
                hero.setGravity(Gravity.CENTER_HORIZONTAL);
                hero.addView(makeLabel(
                        activity,
                        activeObj != null
                                ? ("PERIOD " + (practiceActiveIdx + 1) + "/" + blocks.size()
                                        + "  •  " + activeObj.optString("title", "Drill").toUpperCase(Locale.US))
                                : "ADD PRACTICE PERIOD BLOCKS BELOW",
                        11f,
                        GOLD_BG,
                        true));

                int dispSec = practiceRemainingSec > 0
                        ? practiceRemainingSec
                        : (activeObj != null ? activeObj.optInt("minutes", 10) * 60 : 0);
                TextView tvClock = makeLabel(activity, GameState.formatClock(dispSec), 36f, Color.WHITE, true);
                ProStudioUi.applyTabularDisplay(tvClock, 0.03f);
                tvClock.setGravity(Gravity.CENTER);
                liveReadoutRef[0] = tvClock;
                hero.addView(tvClock);

                hero.addView(makeLabel(
                        activity,
                        "Total Script: " + totalMins + " min (" + blocks.size() + " periods) • Auto-Horn & Bluetooth PA",
                        11.2f,
                        theme.textSecondary,
                        false));
                hero.addView(spaceV(activity, 8));

                LinearLayout ctl = new LinearLayout(activity);
                ctl.setOrientation(LinearLayout.HORIZONTAL);
                TextView btnToggle = makeActionPill(
                        activity,
                        practiceRunning ? "Pause Horn" : "Start Practice",
                        practiceRunning ? 0x33FCC934 : EMERALD,
                        practiceRunning ? GOLD_BG : GOLD_FG);
                btnToggle.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if (blocks.isEmpty()) {
                            Toast.makeText(activity, "Add at least one drill block below", Toast.LENGTH_SHORT).show();
                            return;
                        }
                        if (practiceRunning) {
                            practiceRunning = false;
                            MAIN.removeCallbacks(PRACTICE_TICK);
                        } else {
                            if (practiceRemainingSec <= 0) {
                                JSONObject cur = blocks.get(practiceActiveIdx);
                                int m = Math.max(1, cur.optInt("minutes", 10));
                                practiceRemainingSec = m * 60;
                                firePracticeAirhorn(cur.optString("title", "Drill"), m);
                            }
                            practiceRunning = true;
                            MAIN.removeCallbacks(PRACTICE_TICK);
                            MAIN.postDelayed(PRACTICE_TICK, 1000L);
                        }
                        renderRef[0].run();
                    }
                });
                ctl.addView(btnToggle, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.2f));
                ctl.addView(spaceH(activity, 6));

                TextView btnNext = makeActionPill(activity, "Next →", 0x24FFFFFF, Color.WHITE);
                btnNext.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if (blocks.isEmpty()) return;
                        practiceActiveIdx = (practiceActiveIdx + 1) % blocks.size();
                        JSONObject nxt = blocks.get(practiceActiveIdx);
                        int m = Math.max(1, nxt.optInt("minutes", 10));
                        practiceRemainingSec = m * 60;
                        firePracticeAirhorn(nxt.optString("title", "Drill"), m);
                        renderRef[0].run();
                    }
                });
                ctl.addView(btnNext, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.8f));
                ctl.addView(spaceH(activity, 6));

                TextView btnHorn = makeActionPill(activity, "Horn", GOLD_BG, GOLD_FG);
                btnHorn.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if (soundEngine != null) soundEngine.playEvent("horn");
                    }
                });
                ctl.addView(btnHorn);
                hero.addView(ctl);
                host.addView(hero);
                host.addView(spaceV(activity, 10));

                // 1-Tap Quick-Add Drill Pills
                String[][] tpls = {
                    {"Dynamic Warmup", "10"},
                    {"Indy Drills", "15"},
                    {"Hydration Break", "5"},
                    {"Inside Run", "15"},
                    {"7-on-7 Skelly", "20"},
                    {"Team / RedZone", "15"},
                    {"Special Teams", "10"}
                };
                HorizontalScrollView qScroll = new HorizontalScrollView(activity);
                qScroll.setHorizontalScrollBarEnabled(false);
                LinearLayout qRow = new LinearLayout(activity);
                qRow.setOrientation(LinearLayout.HORIZONTAL);
                for (final String[] tp : tpls) {
                    TextView chip = makeMicroBadge(activity, "+ " + tp[0] + " (" + tp[1] + "m)", 0x22FFFFFF, Color.WHITE);
                    chip.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            try {
                                List<JSONObject> cur = loadPracticeBlocks(activity);
                                JSONObject o = new JSONObject();
                                o.put("title", tp[0]);
                                o.put("minutes", Integer.parseInt(tp[1]));
                                cur.add(o);
                                savePracticeBlocks(activity, cur);
                                renderRef[0].run();
                            } catch (Exception ignored) {
                            }
                        }
                    });
                    qRow.addView(chip);
                    qRow.addView(spaceH(activity, 6));
                }
                qScroll.addView(qRow);
                host.addView(qScroll);
                host.addView(spaceV(activity, 8));

                // Custom period adder
                LinearLayout addRow = new LinearLayout(activity);
                addRow.setOrientation(LinearLayout.HORIZONTAL);
                final EditText etTitle = makeInput(activity, theme, "Custom drill title...", false);
                addRow.addView(etTitle, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.5f));
                addRow.addView(spaceH(activity, 6));
                final EditText etMins = makeInput(activity, theme, "Mins", true);
                addRow.addView(etMins, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.6f));
                addRow.addView(spaceH(activity, 6));
                TextView btnAdd = makeActionPill(activity, "+ Add", theme.primary, theme.onPrimary);
                btnAdd.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        String t = etTitle.getText().toString().trim();
                        int m = parseIntSafe(etMins.getText().toString(), 0);
                        if (t.isEmpty() || m <= 0) return;
                        try {
                            List<JSONObject> cur = loadPracticeBlocks(activity);
                            JSONObject o = new JSONObject();
                            o.put("title", t);
                            o.put("minutes", m);
                            cur.add(o);
                            savePracticeBlocks(activity, cur);
                            renderRef[0].run();
                        } catch (Exception ignored) {
                        }
                    }
                });
                addRow.addView(btnAdd);
                host.addView(addRow);
                host.addView(spaceV(activity, 10));

                for (int i = 0; i < blocks.size(); i++) {
                    final int idx = i;
                    JSONObject b = blocks.get(i);
                    boolean active = (i == practiceActiveIdx);
                    LinearLayout row = makeCard(activity, theme);
                    LinearLayout line = new LinearLayout(activity);
                    line.setOrientation(LinearLayout.HORIZONTAL);
                    line.setGravity(Gravity.CENTER_VERTICAL);
                    TextView tv = makeLabel(
                            activity,
                            "#" + (i + 1) + " " + b.optString("title", "Drill") + "  •  " + b.optInt("minutes", 10) + " min",
                            12.8f,
                            active ? GOLD_BG : Color.WHITE,
                            active);
                    tv.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            practiceActiveIdx = idx;
                            practiceRemainingSec = Math.max(1, blocks.get(idx).optInt("minutes", 10)) * 60;
                            renderRef[0].run();
                        }
                    });
                    line.addView(tv, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                    TextView del = makeLabel(activity, "✕", 13f, CRIMSON, true);
                    del.setPadding(dp(activity, 8), dp(activity, 2), dp(activity, 4), dp(activity, 2));
                    del.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            List<JSONObject> cur = loadPracticeBlocks(activity);
                            if (idx < cur.size()) cur.remove(idx);
                            savePracticeBlocks(activity, cur);
                            renderRef[0].run();
                        }
                    });
                    line.addView(del);
                    row.addView(line);
                    host.addView(row);
                    host.addView(spaceV(activity, 5));
                }
            }
        };
        renderRef[0].run();
        dlg.show();
    }

    private static void advancePracticeBlockAuto(Context ctx) {
        if (livePracticeSnapshot.isEmpty()) {
            livePracticeSnapshot = loadPracticeBlocks(ctx);
        }
        int nextIdx = practiceActiveIdx + 1;
        if (nextIdx < livePracticeSnapshot.size()) {
            practiceActiveIdx = nextIdx;
            JSONObject nxt = livePracticeSnapshot.get(nextIdx);
            int mins = Math.max(1, nxt.optInt("minutes", 10));
            practiceRemainingSec = mins * 60;
            firePracticeAirhorn(nxt.optString("title", "Drill"), mins);
            MAIN.removeCallbacks(PRACTICE_TICK);
            MAIN.postDelayed(PRACTICE_TICK, 1000L);
        } else {
            practiceRunning = false;
            practiceRemainingSec = 0;
            if (activePracticeSound != null) activePracticeSound.playEvent("horn");
        }
    }

    // ========================================================================
    // 7. GAME-DAY VOLUNTEER & CHAIN-CREW DUTY SHEET
    // ========================================================================

    public static List<JSONObject> loadVolunteerDuties(Context ctx) {
        List<JSONObject> out = new ArrayList<>();
        String raw = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_VOLUNTEER_DUTIES, "");
        if (raw != null && !raw.isEmpty()) {
            try {
                JSONArray arr = new JSONArray(raw);
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject o = arr.optJSONObject(i);
                    if (o != null) out.add(o);
                }
            } catch (Exception ignored) {
            }
        }
        if (out.isEmpty()) {
            for (String st : DEFAULT_STATIONS) {
                JSONObject o = new JSONObject();
                try {
                    o.put("station", st);
                    o.put("volunteerName", "");
                    o.put("phone", "");
                    o.put("checkedIn", false);
                } catch (Exception ignored) {
                }
                out.add(o);
            }
        }
        return out;
    }

    private static void saveVolunteerDuties(Context ctx, List<JSONObject> list) {
        JSONArray arr = new JSONArray();
        for (JSONObject o : list) arr.put(o);
        ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_VOLUNTEER_DUTIES, arr.toString())
                .apply();
    }

    public static void showVolunteerDutySheet(
            final Activity activity, final UiTheme theme, final GameState game) {
        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        final Dialog dlg = createBottomSheet(activity, theme, root);

        final String matchup = (game != null ? (game.awayName + " vs " + game.homeName) : "Game Day");
        root.addView(buildHeaderRow(activity, theme, "Chain Crew & Volunteer Duty Sheet", dlg));
        root.addView(spaceV(activity, 8));

        final LinearLayout host = new LinearLayout(activity);
        host.setOrientation(LinearLayout.VERTICAL);
        root.addView(host);

        final Runnable[] renderRef = new Runnable[1];
        renderRef[0] = new Runnable() {
            @Override
            public void run() {
                host.removeAllViews();
                final List<JSONObject> duties = loadVolunteerDuties(activity);
                final List<EditText> nameInputs = new ArrayList<>();
                final List<EditText> phoneInputs = new ArrayList<>();
                final List<CheckBox> checkInputs = new ArrayList<>();

                int filled = 0;
                for (JSONObject d : duties) {
                    if (!d.optString("volunteerName", "").trim().isEmpty()) filled++;
                }

                host.addView(makeLabel(
                        activity,
                        matchup + "  •  " + filled + "/" + duties.size() + " Stations Assigned",
                        12f,
                        GOLD_BG,
                        true));
                host.addView(spaceV(activity, 8));

                for (int i = 0; i < duties.size(); i++) {
                    final JSONObject d = duties.get(i);
                    final String station = d.optString("station", "Sideline Role");
                    LinearLayout card = makeCard(activity, theme);

                    LinearLayout hdr = new LinearLayout(activity);
                    hdr.setOrientation(LinearLayout.HORIZONTAL);
                    hdr.setGravity(Gravity.CENTER_VERTICAL);
                    hdr.addView(
                            makeLabel(activity, station, 12.8f, GOLD_BG, true),
                            new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                    final CheckBox chk = new CheckBox(activity);
                    chk.setText("Here");
                    chk.setTextColor(EMERALD);
                    chk.setTextSize(11f);
                    chk.setChecked(d.optBoolean("checkedIn", false));
                    checkInputs.add(chk);
                    hdr.addView(chk);

                    final String curName = d.optString("volunteerName", "");
                    final String curPhone = d.optString("phone", "");
                    if (!curName.isEmpty() && !curPhone.isEmpty()) {
                        hdr.addView(spaceH(activity, 6));
                        TextView smsBtn = makeMicroBadge(activity, "SMS", 0x3338BDF8, SKY);
                        smsBtn.setOnClickListener(new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                try {
                                    Intent sms = new Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + curPhone));
                                    sms.putExtra(
                                            "sms_body",
                                            "Sideline Family (" + matchup + "): Hi " + curName
                                                    + ", reminder that you are scheduled for " + station
                                                    + ". Please check in at the sideline 15 min before kickoff!");
                                    activity.startActivity(sms);
                                } catch (Exception e) {
                                    Toast.makeText(activity, "No SMS app available", Toast.LENGTH_SHORT).show();
                                }
                            }
                        });
                        hdr.addView(smsBtn);
                    }
                    card.addView(hdr);
                    card.addView(spaceV(activity, 5));

                    LinearLayout inputs = new LinearLayout(activity);
                    inputs.setOrientation(LinearLayout.HORIZONTAL);
                    EditText etNm = makeInput(activity, theme, "Parent / Volunteer Name", false);
                    etNm.setText(curName);
                    nameInputs.add(etNm);
                    inputs.addView(etNm, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.2f));
                    inputs.addView(spaceH(activity, 6));

                    EditText etPh = makeInput(activity, theme, "Mobile # (for SMS)", false);
                    etPh.setInputType(InputType.TYPE_CLASS_PHONE);
                    etPh.setText(curPhone);
                    phoneInputs.add(etPh);
                    inputs.addView(etPh, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                    card.addView(inputs);

                    host.addView(card);
                    host.addView(spaceV(activity, 6));
                }

                final Runnable persistCurrentForm = new Runnable() {
                    @Override
                    public void run() {
                        for (int i = 0; i < duties.size(); i++) {
                            try {
                                JSONObject o = duties.get(i);
                                o.put("volunteerName", nameInputs.get(i).getText().toString().trim());
                                o.put("phone", phoneInputs.get(i).getText().toString().trim());
                                o.put("checkedIn", checkInputs.get(i).isChecked());
                            } catch (Exception ignored) {
                            }
                        }
                        saveVolunteerDuties(activity, duties);
                    }
                };

                LinearLayout addRoleRow = new LinearLayout(activity);
                addRoleRow.setOrientation(LinearLayout.HORIZONTAL);
                final EditText etRole = makeInput(activity, theme, "Add custom role (e.g. Concessions)...", false);
                addRoleRow.addView(etRole, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                addRoleRow.addView(spaceH(activity, 6));
                TextView btnAddRole = makeActionPill(activity, "+ Role", 0x24FFFFFF, Color.WHITE);
                btnAddRole.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        persistCurrentForm.run();
                        String r = etRole.getText().toString().trim();
                        if (r.isEmpty()) return;
                        try {
                            JSONObject o = new JSONObject();
                            o.put("station", r);
                            o.put("volunteerName", "");
                            o.put("phone", "");
                            o.put("checkedIn", false);
                            duties.add(o);
                            saveVolunteerDuties(activity, duties);
                            renderRef[0].run();
                        } catch (Exception ignored) {
                        }
                    }
                });
                addRoleRow.addView(btnAddRole);
                host.addView(addRoleRow);
                host.addView(spaceV(activity, 10));

                LinearLayout actRow = new LinearLayout(activity);
                actRow.setOrientation(LinearLayout.HORIZONTAL);
                TextView btnSave = makeActionPill(activity, "Save Assignments", theme.primary, theme.onPrimary);
                btnSave.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        persistCurrentForm.run();
                        Toast.makeText(activity, "Saved Volunteer & Chain-Crew roster!", Toast.LENGTH_SHORT).show();
                        renderRef[0].run();
                    }
                });
                actRow.addView(btnSave, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                actRow.addView(spaceH(activity, 8));

                TextView btnShare = makeActionPill(activity, "Share Roster", GOLD_BG, GOLD_FG);
                btnShare.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        persistCurrentForm.run();
                        StringBuilder sb = new StringBuilder("GAME-DAY SIDELINE & CHAIN-CREW ROSTER (")
                                .append(matchup).append(")\n");
                        for (JSONObject o : duties) {
                            String nm = o.optString("volunteerName", "");
                            sb.append("• ").append(o.optString("station", "Station")).append(": ")
                                    .append(nm.isEmpty() ? "OPEN SLOT" : nm)
                                    .append(o.optBoolean("checkedIn", false) ? " [Checked In]" : "")
                                    .append('\n');
                        }
                        Intent send = new Intent(Intent.ACTION_SEND);
                        send.setType("text/plain");
                        send.putExtra(Intent.EXTRA_SUBJECT, "Sideline Crew Roster — " + matchup);
                        send.putExtra(Intent.EXTRA_TEXT, sb.toString());
                        activity.startActivity(Intent.createChooser(send, "Share Volunteer Duty Roster"));
                    }
                });
                actRow.addView(btnShare, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                host.addView(actRow);
            }
        };
        renderRef[0].run();
        dlg.show();
    }

    // ========================================================================
    // SHARED UI & FILE SHARE HELPERS
    // ========================================================================

    private static void shareTextAsFile(
            Activity activity, String fileName, String mime, String content, String chooserTitle) {
        try {
            File sharesDir = new File(activity.getCacheDir(), "shares");
            if (!sharesDir.exists()) sharesDir.mkdirs();
            File out = new File(sharesDir, fileName);
            try (FileOutputStream fos = new FileOutputStream(out)) {
                fos.write(content.getBytes(StandardCharsets.UTF_8));
            }
            Uri uri = ApkFileProvider.getUriForSharedFile(activity, out);
            Intent send = new Intent(Intent.ACTION_SEND);
            send.setType(mime);
            send.putExtra(Intent.EXTRA_STREAM, uri);
            send.setClipData(ClipData.newRawUri(fileName, uri));
            send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            activity.startActivity(Intent.createChooser(send, chooserTitle));
        } catch (Exception e) {
            ClipboardManager cm = (ClipboardManager) activity.getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) {
                cm.setPrimaryClip(ClipData.newPlainText(fileName, content));
                Toast.makeText(activity, "Copied to clipboard!", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private static Dialog createBottomSheet(Activity activity, UiTheme theme, LinearLayout innerBody) {
        Dialog dlg = new Dialog(activity);
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);
        ScrollView scroll = new ScrollView(activity);
        scroll.setFillViewport(true);
        innerBody.setPadding(dp(activity, 18), dp(activity, 16), dp(activity, 18), dp(activity, 24));
        scroll.setBackground(UiTheme.roundedShape(
                activity, 0xF70A1018, 24f, theme.glassRimStroke, 1.2f));
        scroll.addView(innerBody);
        dlg.setContentView(scroll);
        Window w = dlg.getWindow();
        if (w != null) {
            w.setBackgroundDrawableResource(android.R.color.transparent);
            WindowManager.LayoutParams lp = w.getAttributes();
            lp.width = (int) (activity.getResources().getDisplayMetrics().widthPixels * 0.96f);
            lp.height = WindowManager.LayoutParams.WRAP_CONTENT;
            lp.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
            w.setAttributes(lp);
        }
        return dlg;
    }

    private static LinearLayout buildHeaderRow(
            Activity activity, UiTheme theme, String title, final Dialog dlg) {
        LinearLayout row = new LinearLayout(activity);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        TextView tv = makeLabel(activity, title, 17f, Color.WHITE, true);
        row.addView(tv, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView close = makeActionPill(activity, "Done", 0x22FFFFFF, Color.WHITE);
        close.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dlg.dismiss();
            }
        });
        row.addView(close);
        return row;
    }

    private static LinearLayout makeCard(Context ctx, UiTheme theme) {
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(ctx, 12), dp(ctx, 10), dp(ctx, 12), dp(ctx, 10));
        card.setBackground(UiTheme.roundedShape(ctx, theme.glassCardBg, 16f, theme.glassRimStroke, 1f));
        return card;
    }

    private static TextView makeLabel(Context ctx, String txt, float sp, int color, boolean bold) {
        TextView tv = new TextView(ctx);
        tv.setText(txt);
        tv.setTextSize(sp);
        tv.setTextColor(color);
        tv.setTypeface(Typeface.create("sans-serif", bold ? Typeface.BOLD : Typeface.NORMAL));
        return tv;
    }

    private static TextView makeActionPill(Context ctx, String txt, int bg, int fg) {
        TextView tv = new TextView(ctx);
        tv.setText(txt);
        tv.setTextSize(12.2f);
        tv.setTextColor(fg);
        tv.setGravity(Gravity.CENTER);
        tv.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        tv.setPadding(dp(ctx, 12), dp(ctx, 8), dp(ctx, 12), dp(ctx, 8));
        tv.setBackground(UiTheme.roundedShape(ctx, bg, 999f, 0x33FFFFFF, 1f));
        UiTheme.attachSpringPress(tv);
        return tv;
    }

    private static TextView makeMicroBadge(Context ctx, String txt, int bg, int fg) {
        TextView tv = new TextView(ctx);
        tv.setText(txt);
        tv.setTextSize(10.5f);
        tv.setTextColor(fg);
        tv.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        tv.setPadding(dp(ctx, 9), dp(ctx, 5), dp(ctx, 9), dp(ctx, 5));
        tv.setBackground(UiTheme.roundedShape(ctx, bg, 999f, 0x28FFFFFF, 1f));
        return tv;
    }

    private static EditText makeInput(Context ctx, UiTheme theme, String hint, boolean numeric) {
        EditText et = new EditText(ctx);
        et.setHint(hint);
        et.setHintTextColor(theme.textSecondary);
        et.setTextColor(Color.WHITE);
        et.setTextSize(12.8f);
        et.setSingleLine(true);
        if (numeric) et.setInputType(InputType.TYPE_CLASS_NUMBER);
        et.setPadding(dp(ctx, 12), dp(ctx, 8), dp(ctx, 12), dp(ctx, 8));
        et.setBackground(UiTheme.roundedShape(ctx, 0x22000000, 12f, theme.glassRimStroke, 1f));
        return et;
    }

    private static EditText makeDecimalInput(Context ctx, UiTheme theme, String hint) {
        EditText et = makeInput(ctx, theme, hint, false);
        et.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        return et;
    }

    private static View spaceV(Context ctx, int dpVal) {
        View v = new View(ctx);
        v.setLayoutParams(new LinearLayout.LayoutParams(1, dp(ctx, dpVal)));
        return v;
    }

    private static View spaceH(Context ctx, int dpVal) {
        View v = new View(ctx);
        v.setLayoutParams(new LinearLayout.LayoutParams(dp(ctx, dpVal), 1));
        return v;
    }

    private static int dp(Context ctx, float val) {
        return UiTheme.dp(ctx, val);
    }

    private static int parseIntSafe(String raw, int fallback) {
        try {
            return Integer.parseInt(raw.trim());
        } catch (Exception e) {
            return fallback;
        }
    }

    private static double parseDoubleSafe(String raw, double fallback) {
        try {
            return Double.parseDouble(raw.trim());
        } catch (Exception e) {
            return fallback;
        }
    }
}
