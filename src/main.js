import { onAuthStateChanged } from 'firebase/auth';
import {
  addDoc,
  collection,
  deleteDoc,
  doc,
  onSnapshot,
  query,
  serverTimestamp,
  updateDoc,
  where,
} from 'firebase/firestore';
import {
  auth,
  db,
  handleFirestoreError,
  OperationType,
  signInWithGooglePopup,
  signOutUser,
} from './firebase.js';
import { FOOTBALL_LEVELS, getFootballOrganizationGroups, getLevelById } from './presets.js';
import {
  BAYFL_BYLAWS_2026_DIGEST,
  BAYFL_DIVISIONS_META,
  DEFAULT_BAYFL_2026_CLUBS,
  isBayflLevel,
  isBayflWalkOff20PuntLevel,
  loadBayflSeasonConfig,
  saveBayflSeasonConfig,
} from './bayfl.js';
import {
  fetchTeamRoster,
  fetchTeamsDirectory,
  parsePastedCollegeRoster,
} from './rostersApi.js';
import {
  WRISTBAND_ROUTE_COLORS,
  WRISTBAND_ROUTE_LABELS,
  buildWebDriveChart,
  computeWebSeasonRollup,
  drawWristbandPanelToCtx,
  exportWebBroadcastScoreCardPng,
  exportWebWristbandSheetPng,
  getWebPlayerHalfTdCount,
  loadWebWristbandPlaybook,
  renderDriveChartSvgMarkup,
  renderQrSvgMarkup,
  saveWebWristbandPlaybook,
} from './overachieverSuite.js';
import {
  WEB_YOUTH_AWARD_PRESETS,
  announceWebPlayIfEnabled,
  buildScoreCalloutSpeech,
  buildWebGazetteStory,
  drawWebAnimatedTurfBackdrop,
  drawWebBurnedScorebug,
  exportWebBracketPng,
  exportWebGazetteFrontPagePng,
  exportWebYouthAwardCertificatePng,
  generateWebPlayoffBracket,
  getActiveWebBracketMatchId,
  loadWebPaMode,
  loadWebPlayoffBracket,
  loadWebWatchHapticsEnabled,
  onWebScoreboardGameFinal,
  playWebCrowdTouchdownRoar,
  playWebStadiumOrganCharge,
  playWebThirdDownBell,
  saveWebPaMode,
  saveWebWatchHapticsEnabled,
  setActiveWebBracketMatchId,
  shareOrDownloadVideoBlob,
  speakWebPaText,
} from './wave2Suite.js';
import {
  TELESTRATOR_COLORS,
  computeWebAthleteCardStats,
  computeWebWinProbSeries,
  drawWebCollectorFoilCard,
  drawWebFilmRoomBadge,
  drawWebTelestratorStrokes,
  evaluateWebFourthDownCoach,
  exportWebTradingCardPng,
  renderWebWinProbSvg,
} from './wave4Suite.js';
import {
  appendWebSprayEvent,
  buildWebGroupChatDutyText,
  clearWebSprayEventsForSide,
  computeWebSpraySummary,
  defaultYardsForWebZone,
  downloadWebCancelSeasonIcs,
  downloadWebSeasonIcs,
  drawWebSprayRadarCanvas,
  drawWebStoryReelFrame,
  exportWebSprayRadarPng,
  loadWebSeasonSchedule,
  recordWebGameStoryVideo,
  saveWebSeasonSchedule,
  zoneTitleWeb,
} from './wave5Suite.js';
import {
  FORMATION_TEMPLATES,
  computeCombineRatings,
  drawWebFormationBoard,
  exportWebFormationPng,
  exportWebSeasonVaultJson,
  launchJumbotronFireworks,
  loadWebCombineRecords,
  loadWebFormations,
  playWalkieTalkieChirp,
  recordThreeSecondPttClip,
  restoreWebSeasonVaultObject,
  saveWebCombineRecord,
  saveWebFormations,
} from './wave6Suite.js';
import {
  buildHeadshotAvatarHtml,
  getYouthPortraitDataUrl,
  initWave7LiveHub,
  openFamilyBleacherPickemModal,
  promptYouthPortraitPicker,
  renderTopPerformersStripHtml,
  resolvePlayerHeadshot,
} from './wave7LiveHub.js';
import {
  openAnimatedPlaybookModal,
  openRecruitingScoutModal,
} from './wave8ProEcosystem.js';
import {
  getMatchingOpponentScoutNotes,
  openCsvStatExporterModal,
  openEquipmentAndPaperworkVaultModal,
  openKickoffWeatherForecastModal,
  openLiveAthleteDossierModal,
  openOpponentScoutNotebookModal,
  openSidelineInjuryAndEmergencyModal,
  openTeamSeasonScheduleModal,
} from './wave9UtilitySuite.js';
import {
  openOffseasonProgressionModal,
  openPracticeScriptTimerModal,
  openRuleOverrideEditorModal,
  openSeasonRolloverWizardModal,
  openVolunteerDutySheetModal,
} from './wave10Season2027Suite.js';
import {
  ingestIncomingWebShareIfPresent,
  openDreambeansBridgeModal,
} from './dreambeansBridge.js';
import {
  checkIncomingTournamentViewerUrl,
  openCarAudioDriveHomeModal,
  openDivisionFourthDownBotModal,
  openFilmRoomTelestratorModal,
  openNextGenSprayAndRunGapModal,
  openRefereeCasebookModal,
  openTournamentDirectorModal,
} from './wave12FlagshipSuite.js';
import {
  initV5CommandCenterFilter,
  openCoordinatorCallSheetModal,
  openDefensiveCoverageBoardModal,
  openPostseasonBowlCenterModal,
  openPressBoxStatCrewModal,
  openSpecialTeamsLabModal,
  openTwoMinuteAndKneelCalculatorModal,
} from './wave13V5MajorSuite.js';
import {
  checkIncomingV6ShareUrls,
  initDeadZoneAutoFlush,
  openAthleteCareerVaultModal,
  openConcussionAndHeatAdvisorModal,
  openDeadZoneQueueModal,
  openHalftimeAdjustmentModal,
  openLeagueCommissionerPortalModal,
  openLiveVideoScorebugStudioModal,
  openRefereeCrewSyncModal,
  openRideHomePlayerSlipModal,
  openSignalFlashEncoderModal,
  openTaleOfTheTapeComparisonModal,
  renderV6PersonaQuickDock,
} from './wave14V6MajorSuite.js';
import {
  openAnimatedPlaybookModal as openV7RouteTreePlaybookModal,
  openDriveLedgerAndPasserRatingModal,
  openEquipmentInventoryVaultModal,
  openLiveStandingsCenterModal,
  openPreGameWeighInInspectorModal,
  openSilentWristPlayCallerModal,
  openWinterGloveVoiceScorekeeperModal,
} from './wave15V7MajorSuite.js';
import {
  openChainGangClipHelperModal,
  openHiddenYardageAndTurnoverModal,
  openOrgSeasonDashboardModal,
  openRefereeHandSignalDecoderModal,
  openStadiumBellAndPaSoundboardModal,
  openTwoWayIronmanMatrixModal,
  openVolunteerConcessionShiftModal,
} from './wave16SeasonAndSidelineOps.js';
import {
  openCoinTossCeremonyModal,
  openDefensiveBlitzDesignerModal,
  openHelmetStickerTrackerModal,
  openLightningDelayTimerModal,
  openOrgTiebreakerCalculatorModal,
  openQbPocketStopwatchModal,
  openTailgatePotluckBoardModal,
} from './wave17FieldSafetyAndCoaching.js';
import {
  evaluateMercyAndRunningClock,
  openEndOfHalfRunoffAdvisorModal,
  openMercyAndRunningClockModal,
  openMultiKidFamilySwitcherModal,
  openPreGameCertificationModal,
  openPreGameWarmupCountdownModal,
  openRoadTripLogisticsModal,
  openStadiumAedEmergencyCardModal,
} from './wave18V8MajorSuite.js';
import {
  openDLinePressureTrackerModal,
  openDbNoFlyZoneModal,
  openKickerHashRangeMapModal,
  openOLineTrenchWarfareModal,
  openPositionGroupMvpStudioModal,
  openReceiverHandsAndYacModal,
  openSpecialTeamsLaneChartModal,
} from './wave19PositionRecognitionSuite.js';
import {
  openBoosterBudgetLedgerModal,
  openFridayParentBulletinModal,
  openJerseyAndEquipmentWashLogModal,
  openParentCarpoolCoordinatorModal,
  openPracticeAttendanceModal,
  openReturnToPlayMedicalTrackerModal,
} from './wave20TeamOpsAndParentCommsSuite.js';
import {
  applySavedMarathonBatteryMode,
  openCrownPenaltySpotCalculatorModal,
  openGiantDownBoxModeModal,
  openGloveTapRushPassCounterModal,
  openMarathonTurfBatterySaverModal,
  openWatchFavoriteTeamHapticsModal,
  openWristSubRotationBuzzerModal,
  openWristTimeoutHuddleCountdownModal,
} from './wave21Watch4SuperpowersSuite.js';
import {
  openBayflTweenerMonitorModal,
  openCertifiedRosterExchangeModal,
  openDobEligibilityVerifierModal,
  openLiveMprAutoSubSuggestorModal,
  openOfficialProtestBookmarkModal,
  openStriperBallCarrierGuardModal,
} from './wave22YouthComplianceSuite.js';
import {
  openDvrSpoilerShieldModal,
  openHeadToHeadMatchupPreviewModal,
  openLiveBoxScoreDrawerModal,
  openLoadLiveMatchupToScorekeeperModal,
  openNcaaConferenceScoreboardModal,
  openNflClinchingTrackerModal,
  openRedZoneAndThrillerCenterModal,
} from './wave23LiveGamedayProSuite.js';
import {
  openDynamicTwoPointChartModal,
  openMotionShiftChoreographerModal,
  openPassProtectionSlideBoardModal,
  openRpoReadOptionTrainerModal,
  openScriptedOpening12Modal,
  openSelfScoutEfficiencyGradeModal,
  openSituational6BoxMatrixModal,
} from './wave24OcIntelligenceSuite.js';
import {
  openHighlightBookmarkModal,
  openPostgameCoachMemoLockerModal,
  openRecruitingCutupShotListModal,
  openSeasonBanquetProgramModal,
  openSeasonMilestoneTrophyCaseModal,
  openSeniorNightTributePosterModal,
} from './wave25HighlightsAndKeepsakesSuite.js';
import {
  openAllInOneEnforcementSpotModal,
  openCrewMechanicsDiagramModal,
  openDualFoulOffsettingResolverModal,
  openOvertimeShootoutWizardModal,
  openPostgameOfficialReportModal,
  openSidelineWarningAndUnsLogModal,
} from './wave26ProOfficiatingSuite.js';
import {
  open7v7TournamentEngineModal,
  openFlagBeltAndRusherClockModal,
  openHeatAcclimatizationTrackerModal,
  openPositionDrillLibraryModal,
  openTop8FavoritesCustomizerModal,
  openTryoutEvaluationScorecardModal,
  openWeightRoomAndSpeedPrModal,
  renderTop8FavoritesBar,
} from './wave27Offseason7v7AndFavoritesSuite.js';
import {
  attachSwipeFieldBallSpotter,
  openDriveStartAndTurnoverModal,
  openFastBreakShortcutsCustomizerModal,
  openQuarterHalftimeTransitionModal,
  openSwipeFieldSpotterModal,
  renderFastBreakScoreboardDeck,
} from './wave28FastBreakErgonomicsSuite.js';
import {
  openCoverageDisguiseAnimatorModal,
  openDc6BoxCallMatrixModal,
  openExplosiveLeakTrackerModal,
  openOpponentFormationTaggerModal,
  openRunFitGapDiagrammerModal,
  openThirdDownStopGradeModal,
} from './wave29DcWarRoomSuite.js';
import {
  openNetPuntFieldPosLedgerModal,
  openOnsideHandsChecklistModal,
  openReturnSchemeCanvasModal,
  openSnapHoldKickStopwatchModal,
  openWindAndHashFgAdvisorModal,
  openYouthSpecialTeamsWalkOffModal,
} from './wave30SpecialTeamsMasterySuite.js';
import {
  applyV10SplitCockpitAttribute,
  checkIncomingV10TickerUrl,
  isV10SplitCockpitEnabled,
  openV10MultiDeviceMeshModal,
  openV10PortableArchiveModal,
  openV10ProfileAndFavoritesSyncModal,
  openV10ReadOnlyFamilyTickerModal,
  openV10TimelineScrubberModal,
  pushPrimaryStateToV10MeshIfActive,
  recordV10TimelineCheckpoint,
  startV10BackgroundMeshLoop,
  toggleV10SplitCockpitMode,
  getV10MeshConfig,
} from './wave31V10MultiDeviceMeshSuite.js';
import { initWave32YouthAthleteDevSuite } from './wave32YouthAthleteDevSuite.js';
import { initWave33QbAndWrPassingLabSuite } from './wave33QbAndWrPassingLabSuite.js';
import { initWave34OlineAndRbTeLabSuite } from './wave34OlineAndRbTeLabSuite.js';

let bleacherLiveAudioEnabled = false;
let lastBleacherCommentarySeq = 0;

// --- Web Audio Sideline Whistle & Horn (zero external asset files) ---
let soundEnabled = true;
let audioCtx = null;

function triggerPixelHaptics(type) {
  if (!soundEnabled || typeof navigator === 'undefined' || typeof navigator.vibrate !== 'function') {
    return;
  }
  try {
    if (type === 'td') navigator.vibrate([35, 45, 70]);
    else if (type === 'flag') navigator.vibrate([28, 30, 28]);
    else if (type === 'horn') navigator.vibrate([85]);
    else navigator.vibrate([20]);
  } catch {
    // Ignore vibration blocks
  }
}

function playToneSequence(type) {
  triggerPixelHaptics(type);
  if (!soundEnabled || typeof window === 'undefined') return;
  const AudioContextClass = window.AudioContext || window.webkitAudioContext;
  if (!AudioContextClass) return;
  try {
    if (!audioCtx) audioCtx = new AudioContextClass();
    if (audioCtx.state === 'suspended') audioCtx.resume();
    const now = audioCtx.currentTime;

    if (type === 'td') {
      [261.63, 329.63, 392.0, 523.25].forEach((freq, idx) => {
        const osc = audioCtx.createOscillator();
        const gain = audioCtx.createGain();
        osc.type = 'triangle';
        osc.frequency.setValueAtTime(freq, now + idx * 0.08);
        gain.gain.setValueAtTime(0.11, now + idx * 0.08);
        gain.gain.exponentialRampToValueAtTime(0.001, now + idx * 0.08 + 0.35);
        osc.connect(gain);
        gain.connect(audioCtx.destination);
        osc.start(now + idx * 0.08);
        osc.stop(now + idx * 0.08 + 0.36);
      });
    } else if (type === 'whistle') {
      const osc = audioCtx.createOscillator();
      const gain = audioCtx.createGain();
      osc.type = 'sine';
      osc.frequency.setValueAtTime(2750, now);
      osc.frequency.exponentialRampToValueAtTime(2480, now + 0.18);
      gain.gain.setValueAtTime(0.07, now);
      gain.gain.exponentialRampToValueAtTime(0.001, now + 0.19);
      osc.connect(gain);
      gain.connect(audioCtx.destination);
      osc.start(now);
      osc.stop(now + 0.2);
    } else if (type === 'flag') {
      // Double referee whistle for penalty flag
      [0, 0.2].forEach((offset) => {
        const osc = audioCtx.createOscillator();
        const gain = audioCtx.createGain();
        osc.type = 'sine';
        osc.frequency.setValueAtTime(2880, now + offset);
        gain.gain.setValueAtTime(0.075, now + offset);
        gain.gain.exponentialRampToValueAtTime(0.001, now + offset + 0.14);
        osc.connect(gain);
        gain.connect(audioCtx.destination);
        osc.start(now + offset);
        osc.stop(now + offset + 0.15);
      });
    } else if (type === 'horn') {
      const osc = audioCtx.createOscillator();
      const gain = audioCtx.createGain();
      osc.type = 'sawtooth';
      osc.frequency.setValueAtTime(145, now);
      gain.gain.setValueAtTime(0.1, now);
      gain.gain.exponentialRampToValueAtTime(0.001, now + 0.55);
      osc.connect(gain);
      gain.connect(audioCtx.destination);
      osc.start(now);
      osc.stop(now + 0.56);
    }
  } catch {
    // Ignore audio context autoplay blocks
  }
}

// --- Application State ---
function createFreshGameState(levelId = 'youth_flag') {
  const lvl = getLevelById(levelId);
  return {
    cloudId: null,
    ownerId: null,
    ownerName: 'Family Scorekeeper',
    title: 'Saturday Family Game',
    levelId: lvl.id,
    levelLabel: lvl.shortName,
    status: 'live',
    isSharedWithFamily: false,
    awayName: 'Tigers',
    awayColor: '#D50A0A',
    awayScore: 0,
    awayTimeouts: lvl.timeoutsPerHalf,
    awayPeriodScores: Array(lvl.totalPeriods).fill(0),
    homeName: 'Eagles',
    homeColor: '#0B4F9F',
    homeScore: 0,
    homeTimeouts: lvl.timeoutsPerHalf,
    homePeriodScores: Array(lvl.totalPeriods).fill(0),
    period: 1,
    totalPeriods: lvl.totalPeriods,
    periodMinutes: lvl.periodMinutes,
    clockSeconds: lvl.periodMinutes * 60,
    possession: 'away',
    down: 1,
    yardsToGo: computeDefaultYardsToGo(lvl, lvl.defaultStartYard, 'away'),
    ballOn: lvl.defaultStartYard,
    fieldLength: lvl.fieldLength,
    coinTossWinner: '',
    coinTossDeferred: false,
    openingReceiver: 'away',
    playerSnaps: {},
    playerVarsitySnaps: {},
    plays: [],
  };
}

function computeDefaultYardsToGo(lvl, ballOn, possession) {
  const distToGoal = possession === 'away' ? lvl.fieldLength - ballOn : ballOn;
  if (lvl.firstDownMode === 'midfield') {
    const mid = Math.floor(lvl.fieldLength / 2);
    if (possession === 'away' && ballOn < mid) return mid - ballOn;
    if (possession === 'home' && ballOn > mid) return ballOn - mid;
    return Math.max(1, distToGoal);
  }
  const step = lvl.firstDownMode === 'yards_15' ? 15 : 10;
  return Math.max(1, Math.min(step, distToGoal));
}

let game = createFreshGameState('youth_flag');
let undoStack = [];
let scoringTargetSide = 'away';
let selectedPlayerTag = '';
let pendingPatSide = null;
let clockInterval = null;

// Secondary Play / QB Pass / 5-Mississippi Clock
let playClockTenths = 70; // stored in tenths of a second (e.g., 7.0s = 70, 40s = 400)
let playClockShowTenths = true;
let playClockLabel = 'PASS';
let playClockInterval = null;

// Overtime possession tracking helper (per active OT round)
let otAwayPossessed = false;
let otHomePossessed = false;

let currentUser = null;
let savedGames = [];
let familyRoster = [];
let unsubGames = null;
let unsubRoster = null;
let unsubSharedGame = null;
let isSpectatorReadOnly = false;
let syncDebounceTimer = null;

// Live Pro (NFL) & NCAA D1-D3 Team & Roster Importer State
let directoryTeams = [];
let directoryLoading = false;
let directoryDivisionFilter = 'nfl';
let directoryTeamQuery = '';
let directorySelectedTeam = null;
let directoryRosterPlayers = [];
let directoryRosterSourceNote = '';
let directoryRosterLoading = false;
let directoryCheckedIds = new Set();
let directoryPlayerQuery = '';

// Active team rosters loaded directly onto Away or Home side of the Live Scoreboard
let loadedGameRosters = {
  away: null, // { teamName, divisionLabel, players: [...] }
  home: null,
};
let activeRosterUnitFilter = 'skill';
let activeRosterSearch = '';

const urlParams = new URLSearchParams(window.location.search);
let requestedSharedGameId = urlParams.get('game');
let requestedCastRoomCode = String(urlParams.get('cast') || '')
  .trim()
  .toUpperCase();

// Overachiever v3.4 Runtime State (Weather/Wind, 30m Lightning Delay, Bleacher QR Cast, QB Wristband)
let activeSidelineWeather = null;
let lightningExpiresAtMs = 0;
let lightningTickTimer = null;
let bleacherSpectatorRoom = '';
let bleacherSpectatorPollTimer = null;
let webCastEnabled = false;
let webCastRoom = '';
let webCastToken = '';
let webCastReactions = { clap: 0, fire: 0, football: 0, cheer: 0, total: 0, recent: [] };
let webCastDebounceTimer = null;
let wristbandPlays = loadWebWristbandPlaybook();
let wristbandActiveIndex = 0;
let wristbandRouteIndex = 0;

const $ = (id) => document.getElementById(id);

function resetPlayClockToDefault(lvl) {
  stopPlayClock();
  const preset =
    lvl.playClockPresets && lvl.playClockPresets[0]
      ? lvl.playClockPresets[0]
      : { label: '40s Play Clock', seconds: 40, tenths: false };
  playClockTenths = preset.seconds * 10;
  playClockShowTenths = Boolean(preset.tenths);
  playClockLabel = preset.label.split(' ')[0].toUpperCase();
}

resetPlayClockToDefault(getLevelById(game.levelId));

function stopPlayClock() {
  if (playClockInterval) {
    clearInterval(playClockInterval);
    playClockInterval = null;
  }
}

function togglePlayClock() {
  if (isSpectatorReadOnly) return;
  if (playClockInterval) {
    stopPlayClock();
    renderPlayClock();
    return;
  }
  if (playClockTenths <= 0) {
    resetPlayClockToDefault(getLevelById(game.levelId));
  }
  playClockInterval = setInterval(() => {
    if (playClockTenths > 0) {
      playClockTenths -= 1;
      if (loadWebWatchHapticsEnabled() && typeof navigator !== 'undefined' && navigator.vibrate) {
        if (!playClockShowTenths && playClockTenths === 100) {
          try {
            navigator.vibrate([85, 65, 85]);
          } catch {
            // Ignored
          }
        } else if (playClockShowTenths && playClockTenths === 30) {
          try {
            navigator.vibrate([55, 45, 55, 45, 55]);
          } catch {
            // Ignored
          }
        }
      }
      if (playClockTenths === 0) {
        playToneSequence('horn');
        stopPlayClock();
      }
      renderPlayClock();
    } else {
      stopPlayClock();
    }
  }, 100);
  renderPlayClock();
}

function setPlayClockPreset(preset) {
  if (isSpectatorReadOnly) return;
  stopPlayClock();
  playClockTenths = preset.seconds * 10;
  playClockShowTenths = Boolean(preset.tenths);
  playClockLabel = preset.label.split(' ')[0].toUpperCase();
  renderPlayClock();
}

let alertAutoHideTimer = null;
let tdSlashHideTimer = null;

function computeTeamMonogram(rawName) {
  const cleaned = String(rawName || 'SF')
    .replace(/\([^)]*\)/g, ' ')
    .replace(/[^A-Za-z0-9 ]/g, ' ')
    .trim()
    .replace(/\s+/g, ' ');
  if (!cleaned) return 'SF';
  const parts = cleaned.split(' ');
  if (parts.length >= 2) {
    const letters = parts
      .slice(0, 3)
      .map((p) => p[0]?.toUpperCase() || '')
      .join('');
    if (letters.length >= 2) return letters;
  }
  return parts[0].toUpperCase().slice(0, 3);
}

function buildTeamCrestHtml(teamName, colorHex, logoUrl = '', sizePx = 38, highlighted = false) {
  const safeColor = sanitizeHexColor(colorHex, '#C44D21');
  const monogram = escapeXml(computeTeamMonogram(teamName));
  const rimStroke = highlighted ? '#FCC934' : 'rgba(255,255,255,0.78)';
  const safeLogo = String(logoUrl || '').trim();
  const hasHttpsLogo = safeLogo.startsWith('https://');
  const innerGraphic = hasHttpsLogo
    ? `<circle cx="24" cy="23.5" r="14.5" fill="rgba(255,255,255,0.22)" />
       <image href="${escapeXml(safeLogo)}" x="11.5" y="11" width="25" height="25" preserveAspectRatio="xMidYMid meet" />`
    : `<text x="24" y="28.5" fill="#FFFFFF" font-family="Barlow Condensed, sans-serif" font-weight="800" font-size="${
        monogram.length >= 3 ? '15.5' : '18'
      }" letter-spacing="0.5" text-anchor="middle">${monogram}</text>`;

  return `<span class="mini-crest-badge" style="width:${sizePx}px;height:${sizePx}px;">
    <svg viewBox="0 0 48 48" width="${sizePx}" height="${sizePx}" aria-hidden="true">
      <path d="M24 3 L43 9.5 L41.2 27.5 Q39 39.5 24 45.5 Q9 39.5 6.8 27.5 L5 9.5 Z" fill="${safeColor}" stroke="${rimStroke}" stroke-width="2.3" />
      <path d="M7 27 L41 11 L41 19 L7 35 Z" fill="rgba(255,255,255,0.14)" />
      ${innerGraphic}
    </svg>
  </span>`;
}

function triggerWebTouchdownSlashBanner(teamName, teamColor, logoUrl, points = 6) {
  const banner = $('td-broadcast-banner');
  if (!banner) return;
  const safeColor = sanitizeHexColor(teamColor, '#C44D21');
  banner.style.setProperty('--td-banner-color', safeColor);
  const activeTag = selectedPlayerTag || $('input-quick-player')?.value?.trim() || '';
  const scorerHeadshot = activeTag ? resolvePlayerHeadshot(activeTag, loadedGameRosters) : '';
  const crestSlot = $('td-banner-crest');
  if (crestSlot) {
    crestSlot.innerHTML = scorerHeadshot
      ? buildHeadshotAvatarHtml(activeTag, scorerHeadshot, '#FCC934', 46)
      : buildTeamCrestHtml(teamName, safeColor, logoUrl, 44, true);
  }
  const sub = $('td-banner-sub');
  if (sub) {
    const who = activeTag ? ` • ${activeTag.toUpperCase()}` : '';
    sub.textContent = `${String(teamName || 'SIDELINE').toUpperCase()}${who}  •  +${points} PTS`;
  }
  banner.classList.remove('hidden');
  if (tdSlashHideTimer) clearTimeout(tdSlashHideTimer);
  tdSlashHideTimer = setTimeout(() => {
    banner.classList.add('hidden');
  }, 1550);
}

function showAlert(message, standaloneUrl = null, offerUndo = false) {
  const banner = $('alert-banner');
  const msgEl = $('alert-message');
  const linkEl = $('open-standalone-link');
  const undoEl = $('btn-alert-undo');
  msgEl.textContent = message;
  if (standaloneUrl) {
    linkEl.href = standaloneUrl;
    linkEl.classList.remove('hidden');
  } else {
    linkEl.classList.add('hidden');
  }
  if (undoEl) {
    if (offerUndo && !isSpectatorReadOnly && undoStack.length > 0) {
      undoEl.classList.remove('hidden');
      undoEl.onclick = () => {
        hideAlert();
        undoLastAction();
      };
    } else {
      undoEl.classList.add('hidden');
    }
  }
  banner.classList.remove('hidden');
  if (alertAutoHideTimer) clearTimeout(alertAutoHideTimer);
  if (!standaloneUrl) {
    alertAutoHideTimer = setTimeout(() => {
      hideAlert();
    }, 3400);
  }
}

function hideAlert() {
  $('alert-banner').classList.add('hidden');
}

function formatClock(seconds) {
  const s = Math.max(0, Math.floor(seconds));
  const mins = Math.floor(s / 60);
  const secs = s % 60;
  return `${String(mins).padStart(2, '0')}:${String(secs).padStart(2, '0')}`;
}

function getPeriodShortLabel(periodNum, totalPeriods) {
  if (periodNum > totalPeriods) {
    const otNum = periodNum - totalPeriods;
    return otNum === 1 ? 'OT' : `${otNum}OT`;
  }
  return totalPeriods === 2 ? `H${periodNum}` : `Q${periodNum}`;
}

function getPeriodFullLabel(periodNum, totalPeriods, status) {
  if (status === 'final') return 'FINAL';
  if (status === 'halftime') return 'HALFTIME';
  if (periodNum > totalPeriods) {
    const otNum = periodNum - totalPeriods;
    return otNum === 1 ? 'OVERTIME' : `${otNum} OVERTIME`;
  }
  const ord = ['1ST', '2ND', '3RD', '4TH'][periodNum - 1] || `${periodNum}TH`;
  return totalPeriods === 2 ? `${ord} HALF` : `${ord} QUARTER`;
}

function formatYardSpot(ballOn, fieldLength, awayName, homeName) {
  const mid = fieldLength / 2;
  if (ballOn === mid) return `Midfield (${mid})`;
  if (ballOn < mid) return `${awayName.slice(0, 3).toUpperCase()} ${ballOn}`;
  return `${homeName.slice(0, 3).toUpperCase()} ${fieldLength - ballOn}`;
}

function formatDownAndDistance() {
  const lvl = getLevelById(game.levelId);
  const ord = ['1st', '2nd', '3rd', '4th'][game.down - 1] || '1st';
  const distToGoal =
    game.possession === 'away' ? game.fieldLength - game.ballOn : game.ballOn;
  let toGoText = `${game.yardsToGo}`;
  if (lvl.firstDownMode === 'midfield' && game.period <= game.totalPeriods) {
    const mid = game.fieldLength / 2;
    const beforeMid =
      (game.possession === 'away' && game.ballOn < mid) ||
      (game.possession === 'home' && game.ballOn > mid);
    toGoText = beforeMid ? 'Midfield' : 'Goal';
  } else if (game.yardsToGo >= distToGoal) {
    toGoText = 'Goal';
  }
  const spot = formatYardSpot(game.ballOn, game.fieldLength, game.awayName, game.homeName);
  return `${ord} & ${toGoText} • ${spot}`;
}

function isInFlagNoRunZone() {
  const lvl = getLevelById(game.levelId);
  if (!lvl.noRunZones) return false;
  const mid = game.fieldLength / 2;
  if (game.possession === 'away') {
    const nearMid = game.fieldLength <= 50 && game.ballOn >= mid - 5 && game.ballOn < mid;
    const nearGoal = game.ballOn >= game.fieldLength - 5 && game.ballOn < game.fieldLength;
    return nearMid || nearGoal;
  }
  const nearMid = game.fieldLength <= 50 && game.ballOn <= mid + 5 && game.ballOn > mid;
  const nearGoal = game.ballOn <= 5 && game.ballOn > 0;
  return nearMid || nearGoal;
}

// --- Snapshot Undo & V10 Timeline Checkpoints ---
function pushUndoSnapshot() {
  const clone = JSON.parse(JSON.stringify(game));
  undoStack.push(clone);
  if (undoStack.length > 35) undoStack.shift();
  recordV10TimelineCheckpoint(game);
}

function undoLastAction() {
  if (isSpectatorReadOnly || undoStack.length === 0) return;
  const prev = undoStack.pop();
  const keepCloudId = game.cloudId;
  game = prev;
  game.cloudId = keepCloudId;
  pendingPatSide = null;
  renderAll();
  scheduleCloudAutoSync();
}

// --- Clock Engine & Smart Sideline Autopilot ---
let sidelineAutopilotEnabled =
  typeof localStorage !== 'undefined'
    ? localStorage.getItem('sideline_autopilot_on') !== 'false'
    : true;
let twoMinWarningFiredKey = '';
let liveEspnEventId = '';
let liveEspnLeague = 'all';
let liveEspnMatchLabel = '';
let lastSyncedEspnPlayId = '';
let liveEspnTimer = null;

function isMercyClockActive(lvl) {
  if (evaluateMercyAndRunningClock(game).effectiveRunningClock) return true;
  const threshold = Number(lvl.mercyDiff || lvl.mercyRuleDiff || 0);
  if (threshold <= 0) return false;
  const diff = Math.abs(game.awayScore - game.homeScore);
  if (isBayflLevel(lvl.id)) {
    return game.period >= 3 && diff >= threshold;
  }
  return diff >= threshold;
}

function pauseDeadBallClocks(lvl) {
  stopPlayClock();
  if (lvl.id === 'bayfl_flag') return; // BAYFL Flag Rule T: running clock on incompletions & OOB
  if (sidelineAutopilotEnabled && !isMercyClockActive(lvl)) {
    stopClock();
  }
}

function resetAndAutoRestartWebPlayClock(lvl) {
  const mainWasRunning = Boolean(clockInterval);
  resetPlayClockToDefault(lvl);
  if (sidelineAutopilotEnabled && mainWasRunning && !pendingPatSide) {
    togglePlayClock();
  }
}

function appendSystemWebPlay(note) {
  const side = game.possession;
  const teamName = side === 'away' ? game.awayName : game.homeName;
  game.plays.unshift({
    id: `${Date.now()}_sys`,
    periodLabel: getPeriodShortLabel(game.period, game.totalPeriods),
    time: formatClock(game.clockSeconds),
    side,
    teamName,
    points: 0,
    label: note,
    player: '',
    awayScore: game.awayScore,
    homeScore: game.homeScore,
  });
}

function handleAutopilotClockZero() {
  const lvl = getLevelById(game.levelId);
  const isHalfEnd =
    (game.totalPeriods === 4 && game.period === 2) ||
    (game.totalPeriods === 2 && game.period === 1);

  if (isHalfEnd) {
    game.period += 1;
    ensurePeriodIndexExists(game.period - 1);
    game.status = 'halftime';
    game.clockSeconds = game.periodMinutes * 60;
    game.awayTimeouts = lvl.timeoutsPerHalf;
    game.homeTimeouts = lvl.timeoutsPerHalf;
    const h2Side = game.openingReceiver === 'home' ? 'away' : 'home';
    const h2Team = h2Side === 'away' ? game.awayName : game.homeName;
    spotNewDrive(h2Side, lvl);
    resetPlayClockToDefault(lvl);
    appendSystemWebPlay(`⏱ Halftime — Timeouts Reset & 2nd Half Spotted (${h2Team} receives)`);
    renderAll();
    scheduleCloudAutoSync();
    return;
  }

  if (game.period < game.totalPeriods) {
    const prevLbl = getPeriodShortLabel(game.period, game.totalPeriods);
    game.period += 1;
    ensurePeriodIndexExists(game.period - 1);
    game.status = 'live';
    game.clockSeconds = game.periodMinutes * 60;
    resetPlayClockToDefault(lvl);
    const nextLbl = getPeriodShortLabel(game.period, game.totalPeriods);
    appendSystemWebPlay(`⏱ End of ${prevLbl} → Auto-advanced to ${nextLbl}`);
    if (game.totalPeriods === 4 && game.period === 4) {
      checkFourthQuarterMprAlert();
    }
    renderAll();
    scheduleCloudAutoSync();
    return;
  }

  if (game.awayScore === game.homeScore && game.period < 8) {
    if (isBayflLevel(game.levelId)) {
      const bayflCfg = loadBayflSeasonConfig();
      if (game.levelId === 'bayfl_flag' || !bayflCfg.playoffMode) {
        stopClock();
        stopPlayClock();
        game.status = 'final';
        pendingPatSide = null;
        appendSystemWebPlay(
          game.levelId === 'bayfl_flag'
            ? '🏆 FINAL — BAYFL Flag Friendly Tie (Rule HH)'
            : '🏆 FINAL — BAYFL Regular-Season Tie (+1 Standings Pt)'
        );
        handleWebBracketFinalAutoAdvance();
        if (loadWebPaMode() > 0) speakWebPaText(`That's the ballgame! ${buildScoreCalloutSpeech(game)}`);
        renderAll();
        saveGameToCloud(false);
        return;
      }
      startOrAdvanceOvertime();
      appendSystemWebPlay('⏱ Tied at 0:00 — Auto-Started BAYFL Playoff PIAA 10-Yd Overtime!');
      renderAll();
      scheduleCloudAutoSync();
      return;
    }
    startOrAdvanceOvertime();
    appendSystemWebPlay('⏱ Tied at 0:00 — Auto-Started Overtime!');
    renderAll();
    scheduleCloudAutoSync();
  } else {
    stopClock();
    stopPlayClock();
    game.status = 'final';
    pendingPatSide = null;
    appendSystemWebPlay('🏆 FINAL — Game Completed');
    handleWebBracketFinalAutoAdvance();
    if (loadWebPaMode() > 0) speakWebPaText(`That's the ballgame! Final score! ${buildScoreCalloutSpeech(game)}`);
    renderAll();
    saveGameToCloud(false);
  }
}

function stopClock() {
  if (clockInterval) {
    clearInterval(clockInterval);
    clockInterval = null;
  }
  renderClockState();
}

function toggleClock() {
  if (isSpectatorReadOnly) return;
  if (clockInterval) {
    stopClock();
    if (sidelineAutopilotEnabled && playClockInterval) {
      stopPlayClock();
      renderPlayClock();
    }
    playToneSequence('whistle');
    scheduleCloudAutoSync();
    return;
  }
  if (game.status === 'final' || game.status === 'halftime') {
    game.status = 'live';
  }
  if (game.clockSeconds <= 0) {
    game.clockSeconds =
      game.period > game.totalPeriods && game.levelId === 'pro_nfl'
        ? 600
        : game.periodMinutes * 60;
  }
  playToneSequence('whistle');
  if (sidelineAutopilotEnabled && !pendingPatSide && !playClockInterval) {
    togglePlayClock();
  }
  clockInterval = setInterval(() => {
    if (game.clockSeconds > 0) {
      game.clockSeconds -= 1;
      const isTwoMinPeriod =
        (game.levelId === 'pro_nfl' || game.levelId === 'college') &&
        ((game.totalPeriods === 4 && (game.period === 2 || game.period === 4)) ||
          (game.totalPeriods === 2 && (game.period === 1 || game.period === 2)));
      const tmKey = `${game.period}:${game.title}`;
      if (
        sidelineAutopilotEnabled &&
        isTwoMinPeriod &&
        game.clockSeconds === 120 &&
        twoMinWarningFiredKey !== tmKey
      ) {
        twoMinWarningFiredKey = tmKey;
        stopClock();
        stopPlayClock();
        playToneSequence('whistle');
        if (loadWebPaMode() > 0) speakWebPaText(`Two-minute warning! ${buildScoreCalloutSpeech(game)}`);
        appendSystemWebPlay('⏱ Official Two-Minute Warning');
        renderAll();
        scheduleCloudAutoSync();
        return;
      }
      if (game.clockSeconds === 0) {
        playToneSequence('horn');
        stopClock();
        stopPlayClock();
        if (sidelineAutopilotEnabled) {
          handleAutopilotClockZero();
          return;
        }
        scheduleCloudAutoSync();
      }
      renderClockState();
    } else {
      stopClock();
    }
  }, 1000);
  renderClockState();
}

// --- Overtime Engine ---
function getOtNumber() {
  return Math.max(0, game.period - game.totalPeriods);
}

function spotOvertimePossession(offenseSide) {
  if (isSpectatorReadOnly) return;
  pushUndoSnapshot();
  const lvl = getLevelById(game.levelId);
  const otNum = Math.max(1, getOtNumber());
  const otCfg = lvl.overtimeRule || { mode: 'kansas_10', spotFromGoal: 10 };

  game.possession = offenseSide;
  scoringTargetSide = offenseSide;
  game.down = 1;

  if (offenseSide === 'away') otAwayPossessed = true;
  if (offenseSide === 'home') otHomePossessed = true;

  let distFromTargetGoal = otCfg.spotFromGoal || 10;
  if (otCfg.mode === 'ncaa' && otNum >= 3) {
    // NCAA 3OT+: Alternating 2-Pt Shootout from 3-yard line!
    distFromTargetGoal = 3;
  } else if (lvl.id === 'olympic_flag' && otNum >= 2) {
    // Olympic Flag 2OT+: mandatory 2-pt try from 10-yd line
    distFromTargetGoal = 10;
  }

  if (otCfg.mode === 'nfl') {
    // NFL kickoff / Dynamic touchback starts at own 30 (70 yards from opponent goal)
    game.ballOn = offenseSide === 'away' ? 30 : 70;
    game.yardsToGo = 10;
  } else {
    distFromTargetGoal = Math.min(game.fieldLength - 1, Math.max(1, distFromTargetGoal));
    game.ballOn =
      offenseSide === 'away'
        ? game.fieldLength - distFromTargetGoal
        : distFromTargetGoal;
    game.yardsToGo =
      otCfg.mode === 'ncaa' && otNum <= 2 ? Math.min(10, distFromTargetGoal) : distFromTargetGoal;
  }

  renderAll();
  scheduleCloudAutoSync();
}

function startOrAdvanceOvertime() {
  if (isSpectatorReadOnly) return;
  stopClock();
  stopPlayClock();
  const lvl = getLevelById(game.levelId);
  pushUndoSnapshot();

  if (game.period <= game.totalPeriods) {
    game.period = game.totalPeriods + 1;
  } else if (game.period < 8) {
    game.period += 1;
  }
  game.status = 'live';
  ensurePeriodIndexExists(game.period - 1);

  otAwayPossessed = false;
  otHomePossessed = false;

  // NFL OT has a 10:00 game clock; all shootout/Kansas/NCAA OTs are untimed possessions (00:00)
  game.clockSeconds = lvl.id === 'pro_nfl' ? 600 : 0;

  // Spot first OT possession for Away by default (user can tap Away or Home OT button anytime)
  const otCfg = lvl.overtimeRule || { mode: 'kansas_10', spotFromGoal: 10 };
  let dist = otCfg.spotFromGoal || 10;
  const otNum = getOtNumber();
  if (otCfg.mode === 'ncaa' && otNum >= 3) dist = 3;
  if (lvl.id === 'olympic_flag' && otNum >= 2) dist = 10;

  game.possession = 'away';
  scoringTargetSide = 'away';
  otAwayPossessed = true;
  game.down = 1;
  if (otCfg.mode === 'nfl') {
    game.ballOn = 30;
    game.yardsToGo = 10;
  } else {
    dist = Math.min(game.fieldLength - 1, Math.max(1, dist));
    game.ballOn = game.fieldLength - dist;
    game.yardsToGo = otCfg.mode === 'ncaa' && otNum <= 2 ? Math.min(10, dist) : dist;
  }

  playToneSequence('whistle');
  renderAll();
  scheduleCloudAutoSync();
}

// --- Official Penalty Rulebook Enforcement Engine ---
function applyOfficialPenalty(penalty, options = {}) {
  if (isSpectatorReadOnly) return;
  const declined = Boolean(options.declined);
  const enforceSafety = Boolean(options.enforceSafety);
  const lvl = getLevelById(game.levelId);

  pushUndoSnapshot();
  stopClock();
  playToneSequence('flag');

  const offSide = game.possession;
  const defSide = offSide === 'away' ? 'home' : 'away';
  const penalizedSide = penalty.against === 'offense' ? offSide : defSide;
  const penalizedTeamName = penalizedSide === 'away' ? game.awayName : game.homeName;

  if (declined) {
    game.plays.unshift({
      id: `${Date.now()}_pendec`,
      periodLabel: getPeriodShortLabel(game.period, game.totalPeriods),
      time: formatClock(game.clockSeconds),
      side: penalizedSide,
      teamName: penalizedTeamName,
      points: 0,
      label: `🚩 Penalty Declined: ${penalty.name}`,
      player: getActivePlayerLabel(),
      awayScore: game.awayScore,
      homeScore: game.homeScore,
    });
    $('modal-penalty').classList.add('hidden');
    renderAll();
    scheduleCloudAutoSync();
    return;
  }

  // Intentional grounding in own endzone -> automatic Safety (+2 to Defense)!
  if (enforceSafety && penalty.canBeEndzoneSafety) {
    const pIdx = Math.max(0, game.period - 1);
    ensurePeriodIndexExists(pIdx);
    if (defSide === 'away') {
      game.awayScore = Math.min(300, game.awayScore + 2);
      game.awayPeriodScores[pIdx] = Math.min(150, game.awayPeriodScores[pIdx] + 2);
    } else {
      game.homeScore = Math.min(300, game.homeScore + 2);
      game.homePeriodScores[pIdx] = Math.min(150, game.homePeriodScores[pIdx] + 2);
    }
    const defTeamName = defSide === 'away' ? game.awayName : game.homeName;
    game.plays.unshift({
      id: `${Date.now()}_pensaf`,
      periodLabel: getPeriodShortLabel(game.period, game.totalPeriods),
      time: formatClock(game.clockSeconds),
      side: defSide,
      teamName: defTeamName,
      points: 2,
      label: `🚩 Safety (+2): ${penalty.name} in Endzone by ${penalizedTeamName}`,
      player: getActivePlayerLabel(),
      awayScore: game.awayScore,
      homeScore: game.homeScore,
    });
    spotNewDrive(defSide, lvl);
    $('modal-penalty').classList.add('hidden');
    renderAll();
    scheduleCloudAutoSync();
    return;
  }

  let rawYards = penalty.isSpotFoul
    ? Math.min(98, Math.max(1, Math.round(Number($('input-spot-yards').value) || 15)))
    : penalty.yards;

  let actualYards = rawYards;
  let halfDistanceApplied = false;

  if (penalty.against === 'offense') {
    // Moves ball backward toward Offense's own goal line (half-distance rule!)
    const distToOwnGoal = offSide === 'away' ? game.ballOn : game.fieldLength - game.ballOn;
    if (rawYards > 0 && rawYards >= Math.ceil(distToOwnGoal / 2) && distToOwnGoal > 1) {
      if (rawYards > Math.floor(distToOwnGoal / 2)) {
        actualYards = Math.max(1, Math.floor(distToOwnGoal / 2));
        if (actualYards < rawYards) halfDistanceApplied = true;
      }
    }
    game.ballOn =
      offSide === 'away'
        ? Math.max(1, game.ballOn - actualYards)
        : Math.min(game.fieldLength - 1, game.ballOn + actualYards);

    const distToTargetGoal = offSide === 'away' ? game.fieldLength - game.ballOn : game.ballOn;
    game.yardsToGo = Math.min(distToTargetGoal, Math.max(1, game.yardsToGo + actualYards));

    if (penalty.lossOfDown) {
      if (game.down < 4) {
        game.down += 1;
      } else {
        // Loss of down on 4th down -> Turnover on downs!
        game.possession = defSide;
        scoringTargetSide = defSide;
        game.down = 1;
        game.yardsToGo = computeDefaultYardsToGo(lvl, game.ballOn, defSide);
      }
    }
  } else {
    // Penalty against Defense: moves ball forward toward Defense's goal line (half-distance rule!)
    const distToDefGoal = offSide === 'away' ? game.fieldLength - game.ballOn : game.ballOn;
    if (penalty.isSpotFoul) {
      // NFL DPI in endzone spots at 1-yard line; otherwise spot yards up to 1-yd line
      actualYards = Math.min(distToDefGoal - 1, rawYards);
    } else if (rawYards > 0 && rawYards > Math.floor(distToDefGoal / 2)) {
      actualYards = Math.max(1, Math.floor(distToDefGoal / 2));
      if (actualYards < rawYards) halfDistanceApplied = true;
    }

    game.ballOn =
      offSide === 'away'
        ? Math.min(game.fieldLength - 1, game.ballOn + actualYards)
        : Math.max(1, game.ballOn - actualYards);

    if (penalty.autoFirstDown || actualYards >= game.yardsToGo) {
      game.down = 1;
      game.yardsToGo = computeDefaultYardsToGo(lvl, game.ballOn, offSide);
    } else {
      game.yardsToGo = Math.max(1, game.yardsToGo - actualYards);
    }
  }

  const yardNote =
    actualYards === 0
      ? 'Spot of Foul'
      : halfDistanceApplied
        ? `${actualYards} yds (Half Distance to Goal)`
        : `${actualYards} yds`;
  const downEffect = penalty.lossOfDown
    ? ' • Loss of Down'
    : penalty.autoFirstDown
      ? ' • Auto 1st Down'
      : '';

  game.plays.unshift({
    id: `${Date.now()}_pen`,
    periodLabel: getPeriodShortLabel(game.period, game.totalPeriods),
    time: formatClock(game.clockSeconds),
    side: penalizedSide,
    teamName: penalizedTeamName,
    points: 0,
    label: `🚩 ${penalty.name} (${yardNote}${downEffect})`,
    player: getActivePlayerLabel(),
    awayScore: game.awayScore,
    homeScore: game.homeScore,
  });

  $('modal-penalty').classList.add('hidden');
  clearPlayerSelection();
  renderAll();
  scheduleCloudAutoSync();
}

// --- Firestore Serialization & Validation ---
function clampString(val, maxLen, fallback = '') {
  const s = String(val ?? '').trim();
  if (!s) return fallback;
  return s.slice(0, maxLen);
}

function sanitizeHexColor(hex, fallback) {
  return /^#[0-9a-fA-F]{6}$/.test(String(hex || '')) ? String(hex) : fallback;
}

function buildValidatedGamePayload(uid, displayName) {
  const validLengths = [40, 50, 80, 100];
  const fieldLength = validLengths.includes(Number(game.fieldLength))
    ? Number(game.fieldLength)
    : 100;
  const totalPeriods = game.totalPeriods === 2 ? 2 : 4;
  const period = Math.min(8, Math.max(1, Math.round(Number(game.period) || 1)));
  const maxSlice = Math.max(totalPeriods, period);

  const awayArr = Array.from({ length: maxSlice }, (_, i) =>
    Math.min(150, Math.max(0, Math.round(Number(game.awayPeriodScores[i]) || 0)))
  );
  const homeArr = Array.from({ length: maxSlice }, (_, i) =>
    Math.min(150, Math.max(0, Math.round(Number(game.homePeriodScores[i]) || 0)))
  );

  let trimmedPlays = Array.isArray(game.plays) ? game.plays.slice(0, 75) : [];
  let playsJson = JSON.stringify(trimmedPlays);
  while (playsJson.length > 17500 && trimmedPlays.length > 1) {
    trimmedPlays = trimmedPlays.slice(0, trimmedPlays.length - 5);
    playsJson = JSON.stringify(trimmedPlays);
  }

  const rawLvl = getLevelById(game.levelId);
  const safeFirestoreLevelId =
    rawLvl.id === 'bayfl_flag'
      ? 'youth_flag'
      : rawLvl.id.startsWith('bayfl_')
        ? 'youth_tackle'
        : rawLvl.id;

  return {
    ownerId: uid,
    ownerName: clampString(displayName, 80, 'Family Scorekeeper'),
    title: clampString(game.title, 100, 'Family Football Game'),
    levelId: safeFirestoreLevelId,
    levelLabel: clampString(rawLvl.shortName, 60, 'Football'),
    status: ['live', 'halftime', 'final'].includes(game.status) ? game.status : 'live',
    isSharedWithFamily: Boolean(game.isSharedWithFamily),
    awayName: clampString(game.awayName, 40, 'Away'),
    awayColor: sanitizeHexColor(game.awayColor, '#C44D21'),
    awayScore: Math.min(300, Math.max(0, Math.round(Number(game.awayScore) || 0))),
    awayTimeouts: Math.min(5, Math.max(0, Math.round(Number(game.awayTimeouts) || 0))),
    awayPeriodScores: awayArr,
    homeName: clampString(game.homeName, 40, 'Home'),
    homeColor: sanitizeHexColor(game.homeColor, '#1B5E3A'),
    homeScore: Math.min(300, Math.max(0, Math.round(Number(game.homeScore) || 0))),
    homeTimeouts: Math.min(5, Math.max(0, Math.round(Number(game.homeTimeouts) || 0))),
    homePeriodScores: homeArr,
    period,
    totalPeriods,
    periodMinutes: Math.min(30, Math.max(1, Math.round(Number(game.periodMinutes) || 15))),
    clockSeconds: Math.min(1800, Math.max(0, Math.round(Number(game.clockSeconds) || 0))),
    possession: game.possession === 'home' ? 'home' : 'away',
    down: Math.min(4, Math.max(1, Math.round(Number(game.down) || 1))),
    yardsToGo: Math.min(100, Math.max(1, Math.round(Number(game.yardsToGo) || 10))),
    ballOn: Math.min(fieldLength - 1, Math.max(1, Math.round(Number(game.ballOn) || 5))),
    fieldLength,
    playsJson,
    updatedAt: serverTimestamp(),
  };
}

async function ensureSignedIn() {
  if (auth.currentUser) return auth.currentUser;
  const user = await signInWithGooglePopup((_code, standaloneUrl) => {
    showAlert(
      'Sign-in popup could not complete inside an embedded preview. Open the app in a full browser tab to sign in with Google.',
      standaloneUrl
    );
  });
  return user;
}

async function saveGameToCloud(explicitPrompt = true) {
  if (isSpectatorReadOnly) return;
  try {
    let user = auth.currentUser;
    if (!user) {
      if (!explicitPrompt) return;
      user = await ensureSignedIn();
      if (!user) return;
    }

    const payload = buildValidatedGamePayload(
      user.uid,
      user.displayName || user.email || 'Family Scorekeeper'
    );

    if (game.cloudId && (!game.ownerId || game.ownerId === user.uid)) {
      try {
        await updateDoc(doc(db, 'games', game.cloudId), payload);
      } catch (err) {
        handleFirestoreError(err, OperationType.UPDATE, `games/${game.cloudId}`);
      }
    } else {
      try {
        const createdRef = await addDoc(collection(db, 'games'), {
          ...payload,
          createdAt: serverTimestamp(),
        });
        game.cloudId = createdRef.id;
        game.ownerId = user.uid;
      } catch (err) {
        handleFirestoreError(err, OperationType.CREATE, 'games');
      }
    }

    renderSyncStatus();
    if (explicitPrompt) {
      showAlert('Game saved! Every new touchdown, penalty, and clock update will now sync automatically.');
    }
  } catch (err) {
    if (err && String(err.code || '').startsWith('auth/')) return;
    showAlert('Could not save game right now. Check your connection or sign-in status.');
  }
}

function scheduleCloudAutoSync() {
  scheduleWebBleacherCastSync();
  if (isSpectatorReadOnly || !game.cloudId || !auth.currentUser) return;
  if (game.ownerId && game.ownerId !== auth.currentUser.uid) return;
  if (syncDebounceTimer) clearTimeout(syncDebounceTimer);
  syncDebounceTimer = setTimeout(() => {
    saveGameToCloud(false);
  }, 650);
}

function hydrateGameFromDoc(docId, data, readOnly = false) {
  stopClock();
  stopPlayClock();
  let parsedPlays = [];
  if (Array.isArray(data.plays)) {
    parsedPlays = data.plays;
  } else {
    try {
      parsedPlays = JSON.parse(data.playsJson || '[]');
      if (!Array.isArray(parsedPlays)) parsedPlays = [];
    } catch {
      parsedPlays = [];
    }
  }

  const matchedByLabel = FOOTBALL_LEVELS.find(
    (l) => l.shortName === data.levelLabel || l.fullName === data.levelLabel
  );
  const resolvedLvl = matchedByLabel || getLevelById(data.levelId);
  const awayPeriodsRaw = data.awayPeriodScores || data.awayPeriods;
  const homePeriodsRaw = data.homePeriodScores || data.homePeriods;

  game = {
    cloudId: docId,
    ownerId: data.ownerId || null,
    ownerName: data.ownerName || 'Family Scorekeeper',
    title: data.title || 'Family Game',
    levelId: resolvedLvl.id,
    levelLabel: data.levelLabel || resolvedLvl.shortName,
    status: data.status || 'live',
    isSharedWithFamily: Boolean(data.isSharedWithFamily),
    awayName: data.awayName || 'Away',
    awayColor: data.awayColor || data.awayColorHex || '#C44D21',
    awayScore: Number(data.awayScore) || 0,
    awayTimeouts: Number(data.awayTimeouts) || 0,
    awayPeriodScores: Array.isArray(awayPeriodsRaw) ? [...awayPeriodsRaw] : [0, 0],
    homeName: data.homeName || 'Home',
    homeColor: data.homeColor || data.homeColorHex || '#1B5E3A',
    homeScore: Number(data.homeScore) || 0,
    homeTimeouts: Number(data.homeTimeouts) || 0,
    homePeriodScores: Array.isArray(homePeriodsRaw) ? [...homePeriodsRaw] : [0, 0],
    period: Number(data.period) || 1,
    totalPeriods: Number(data.totalPeriods) || 2,
    periodMinutes: Number(data.periodMinutes) || 20,
    clockSeconds: Number(data.clockSeconds) || 0,
    possession: data.possession === 'home' ? 'home' : 'away',
    down: Number(data.down) || 1,
    yardsToGo: Number(data.yardsToGo) || 10,
    ballOn: Number(data.ballOn) || 5,
    fieldLength: Number(data.fieldLength) || 50,
    coinTossWinner: data.coinTossWinner || '',
    coinTossDeferred: Boolean(data.coinTossDeferred),
    openingReceiver: data.openingReceiver === 'home' ? 'home' : 'away',
    playerSnaps: data.playerSnaps && typeof data.playerSnaps === 'object' ? { ...data.playerSnaps } : {},
    playerVarsitySnaps:
      data.playerVarsitySnaps && typeof data.playerVarsitySnaps === 'object'
        ? { ...data.playerVarsitySnaps }
        : {},
    plays: parsedPlays,
  };

  resetPlayClockToDefault(resolvedLvl);
  isSpectatorReadOnly = readOnly;
  scoringTargetSide = game.possession;
  pendingPatSide = null;
  undoStack = [];
  renderAll();
}

// --- Scoring & Field Logic ---
function ensurePeriodIndexExists(periodIndex) {
  while (game.awayPeriodScores.length <= periodIndex) game.awayPeriodScores.push(0);
  while (game.homePeriodScores.length <= periodIndex) game.homePeriodScores.push(0);
}

function getActivePlayerLabel() {
  const custom = $('input-quick-player').value.trim();
  return custom || selectedPlayerTag || '';
}

function clearPlayerSelection() {
  selectedPlayerTag = '';
  $('input-quick-player').value = '';
  $('btn-clear-player').classList.add('hidden');
  renderQuickPlayerChips();
}

function checkWebBayflFlagTdCap(side, playerTag) {
  if (game.levelId !== 'bayfl_flag' || !playerTag) return;
  const halfLabel = getPeriodShortLabel(game.period, game.totalPeriods);
  const tdCount = game.plays.filter(
    (pe) =>
      pe &&
      pe.periodLabel === halfLabel &&
      pe.side === side &&
      Number(pe.points) >= 6 &&
      String(pe.player || '').toLowerCase() === playerTag.toLowerCase()
  ).length;
  if (tdCount === 2) {
    const msg = `⚠ BAYFL Rule BB: ${playerTag} reached 2 TDs in ${halfLabel} — cannot carry/catch past LOS until next half!`;
    appendSystemWebPlay(msg);
    showAlert(msg);
  } else if (tdCount > 2) {
    showAlert(
      `🚨 BAYFL Rule BB Cap Exceeded: ${playerTag} already had 2 TDs in ${halfLabel}! Tap Undo if wiped by ref.`
    );
  }
}

function applyWebBayflFlagTurnoverSpot(prevOffSide, nextSide, lvl) {
  const mid = game.fieldLength / 2;
  const shortOfMid =
    (prevOffSide === 'away' && game.ballOn < mid) ||
    (prevOffSide === 'home' && game.ballOn > mid);
  if (lvl.id === 'bayfl_flag' && shortOfMid) {
    spotNewDrive(nextSide, lvl);
  } else {
    game.possession = nextSide;
    scoringTargetSide = nextSide;
    game.down = 1;
    game.yardsToGo = computeDefaultYardsToGo(lvl, game.ballOn, nextSide);
  }
}

function handleWebBayflFlagNoFumble() {
  if (isSpectatorReadOnly) return;
  pushUndoSnapshot();
  const lvl = getLevelById(game.levelId);
  const offSide = game.possession;
  const offTeam = offSide === 'away' ? game.awayName : game.homeName;
  if (game.down >= 4) {
    playToneSequence('whistle');
    const nextSide = offSide === 'away' ? 'home' : 'away';
    game.plays.unshift({
      id: `${Date.now()}_bf4`,
      periodLabel: getPeriodShortLabel(game.period, game.totalPeriods),
      time: formatClock(game.clockSeconds),
      side: offSide,
      teamName: offTeam,
      points: 0,
      label: 'BAYFL Rule J: Fumble on 4th Down (Dead at Spot → Turnover on Downs)',
      player: getActivePlayerLabel(),
      awayScore: game.awayScore,
      homeScore: game.homeScore,
    });
    applyWebBayflFlagTurnoverSpot(offSide, nextSide, lvl);
  } else {
    game.down += 1;
    game.plays.unshift({
      id: `${Date.now()}_bf`,
      periodLabel: getPeriodShortLabel(game.period, game.totalPeriods),
      time: formatClock(game.clockSeconds),
      side: offSide,
      teamName: offTeam,
      points: 0,
      label: 'BAYFL Rule J: No Fumbles (Ball Dead at Spot • Offense Retains, Loss of Down)',
      player: getActivePlayerLabel(),
      awayScore: game.awayScore,
      homeScore: game.homeScore,
    });
    showAlert(`BAYFL Flag Rule J: No fumbles! Offense retains ball (Down ${game.down}).`);
  }
  resetPlayClockToDefault(lvl);
  renderAll();
  scheduleCloudAutoSync();
}

function recordPlay({ side, points, label, isTD = false }) {
  if (isSpectatorReadOnly) return;
  const lowerLbl = String(label || '').toLowerCase();
  if (points === 0 && sidelineAutopilotEnabled) {
    if (lowerLbl.includes('sack')) {
      adjustBallYards(-5, false, label);
      return;
    }
    if (game.levelId === 'bayfl_flag' && lowerLbl.includes('fumble') && !lowerLbl.includes('int')) {
      handleWebBayflFlagNoFumble();
      return;
    }
    if (
      lowerLbl.includes('interception') ||
      lowerLbl.includes('fumble') ||
      lowerLbl.includes('4th down stop') ||
      lowerLbl.includes('turnover')
    ) {
      executeInstantTurnoverWebPlay(label);
      return;
    }
  }

  pushUndoSnapshot();
  const lvl = getLevelById(game.levelId);
  if (points > 0 || isTD) {
    if (lvl.id === 'bayfl_flag') {
      stopClock();
      stopPlayClock();
    } else {
      pauseDeadBallClocks(lvl);
    }
  } else {
    stopPlayClock();
  }

  const pIdx = Math.max(0, game.period - 1);
  ensurePeriodIndexExists(pIdx);

  if (points > 0) {
    if (side === 'away') {
      game.awayScore = Math.min(300, game.awayScore + points);
      game.awayPeriodScores[pIdx] = Math.min(150, game.awayPeriodScores[pIdx] + points);
    } else {
      game.homeScore = Math.min(300, game.homeScore + points);
      game.homePeriodScores[pIdx] = Math.min(150, game.homePeriodScores[pIdx] + points);
    }
  }

  const player = getActivePlayerLabel();
  const teamName = side === 'away' ? game.awayName : game.homeName;

  game.plays.unshift({
    id: `${Date.now()}_${Math.random().toString(36).slice(2, 6)}`,
    periodLabel: getPeriodShortLabel(game.period, game.totalPeriods),
    time: formatClock(game.clockSeconds),
    side,
    teamName,
    points,
    label,
    player,
    awayScore: game.awayScore,
    homeScore: game.homeScore,
  });

  if (player) {
    if (!game.playerSnaps || typeof game.playerSnaps !== 'object') game.playerSnaps = {};
    game.playerSnaps[player] = (Number(game.playerSnaps[player]) || 0) + 1;
  }

  announceWebPlayIfEnabled(game, { side, points, label, player, isTD });

  if (isTD && player) {
    checkWebBayflFlagTdCap(side, player);
  }

  if (points === 0 && sidelineAutopilotEnabled && lowerLbl.includes('1st down')) {
    game.down = 1;
    game.yardsToGo = computeDefaultYardsToGo(lvl, game.ballOn, game.possession);
  }

  const otNum = getOtNumber();
  resetPlayClockToDefault(lvl);

  if (isTD) {
    stopClock();
    playToneSequence('td');
    pendingPatSide = side;
  } else if (points > 0) {
    playToneSequence('whistle');
    pendingPatSide = null;
    const isSafety = lowerLbl.includes('safety');
    const nextOffense = isSafety ? side : side === 'away' ? 'home' : 'away';
    if (otNum > 0) {
      spotOvertimeNextAfterScore(nextOffense, lvl);
    } else {
      spotNewDrive(nextOffense, lvl);
    }
  } else {
    pendingPatSide = null;
  }

  const taggedAthlete = selectedPlayerTag;
  clearPlayerSelection();
  renderAll();
  scheduleCloudAutoSync();

  if (webCastEnabled && !isSpectatorReadOnly) {
    const whoStr = taggedAthlete ? ` by ${taggedAthlete}` : '';
    const scoreStr = `${game.awayName} ${game.awayScore}, ${game.homeName} ${game.homeScore}!`;
    const voiceLine = isTD
      ? `Touchdown ${teamName}${whoStr}! ${scoreStr}`
      : points > 0
        ? `${label} for ${teamName}${whoStr}! ${scoreStr}`
        : `${teamName} highlight: ${label}${whoStr}.`;
    const stinger = isTD ? 'td' : points > 0 ? 'whistle' : '';
    pushWebBleacherCastNow(voiceLine, stinger);
  }

  if (isTD) {
    const tdColor = side === 'home' ? game.homeColor : game.awayColor;
    const tdLogo = side === 'home' ? game.homeLogoUrl || '' : game.awayLogoUrl || '';
    triggerWebTouchdownSlashBanner(teamName, tdColor, tdLogo, points);
    showAlert(`TOUCHDOWN ${teamName.toUpperCase()}! (+${points})`, null, true);
  } else if (points > 0) {
    showAlert(`${teamName} +${points} (${label})`, null, true);
  } else {
    showAlert(`${teamName}: ${label}`, null, true);
  }
}

function spotOvertimeNextAfterScore(nextOffense, lvl) {
  game.possession = nextOffense;
  scoringTargetSide = nextOffense;
  game.down = 1;
  game.prevBallOn = -1;
  game.lastPlayWasPass = false;
  const otCfg = lvl.overtimeRule || { mode: 'kansas_10', spotFromGoal: 10 };
  const otNum = getOtNumber();
  if (otCfg.mode === 'nfl') {
    game.ballOn = nextOffense === 'away' ? 30 : 70;
    game.yardsToGo = 10;
  } else {
    let dist = otCfg.spotFromGoal || 10;
    if (otCfg.mode === 'ncaa' && otNum >= 3) dist = 3;
    if (lvl.id === 'olympic_flag' && otNum >= 2) dist = 10;
    dist = Math.min(game.fieldLength - 1, Math.max(1, dist));
    game.ballOn = nextOffense === 'away' ? game.fieldLength - dist : dist;
    game.yardsToGo = otCfg.mode === 'ncaa' && otNum <= 2 ? Math.min(10, dist) : dist;
  }
}

function spotNewDrive(offenseSide, lvl) {
  game.possession = offenseSide;
  scoringTargetSide = offenseSide;
  game.down = 1;
  game.prevBallOn = -1;
  game.lastPlayWasPass = false;
  if (lvl.id === 'passing_7v7') {
    game.ballOn = offenseSide === 'away' ? 1 : game.fieldLength - 1;
  } else {
    const startOffset = Math.min(game.fieldLength - 5, lvl.defaultStartYard);
    game.ballOn = offenseSide === 'away' ? startOffset : game.fieldLength - startOffset;
  }
  game.yardsToGo = computeDefaultYardsToGo(lvl, game.ballOn, offenseSide);
}

function handlePatSelection(choice) {
  if (!pendingPatSide || isSpectatorReadOnly) return;
  const sideToCredit = choice.toOpponent
    ? pendingPatSide === 'away'
      ? 'home'
      : 'away'
    : pendingPatSide;

  const lvl = getLevelById(game.levelId);
  const otNum = getOtNumber();
  if (choice.points > 0) {
    recordPlay({
      side: sideToCredit,
      points: choice.points,
      label: choice.label,
      isTD: false,
    });
  } else {
    pushUndoSnapshot();
    const teamName = pendingPatSide === 'away' ? game.awayName : game.homeName;
    game.plays.unshift({
      id: `${Date.now()}_pat0`,
      periodLabel: getPeriodShortLabel(game.period, game.totalPeriods),
      time: formatClock(game.clockSeconds),
      side: pendingPatSide,
      teamName,
      points: 0,
      label: 'Conversion No Good',
      player: getActivePlayerLabel(),
      awayScore: game.awayScore,
      homeScore: game.homeScore,
    });
    const nextOffense = pendingPatSide === 'away' ? 'home' : 'away';
    pendingPatSide = null;
    if (otNum > 0) {
      spotOvertimeNextAfterScore(nextOffense, lvl);
    } else {
      spotNewDrive(nextOffense, lvl);
    }
    renderAll();
    scheduleCloudAutoSync();
  }
}

function adjustBallYards(deltaYards, outOfBounds = false, customLabel = '') {
  if (isSpectatorReadOnly) return;
  const lvl = getLevelById(game.levelId);
  const signedDelta = game.possession === 'away' ? deltaYards : -deltaYards;
  const rawSpot = game.ballOn + signedDelta;

  if (sidelineAutopilotEnabled) {
    const crossedGoal =
      (game.possession === 'away' && rawSpot >= game.fieldLength) ||
      (game.possession === 'home' && rawSpot <= 0);
    if (crossedGoal && deltaYards > 0) {
      const tdPlay = lvl.scoringPlays.find((p) => p.isTD) || { points: 6 };
      scoringTargetSide = game.possession;
      recordPlay({
        side: game.possession,
        points: tdPlay.points,
        label: customLabel ? `Touchdown • ${customLabel}` : `Touchdown (+${deltaYards} yd play)`,
        isTD: true,
      });
      return;
    }

    const ownEndzone =
      (game.possession === 'away' && rawSpot <= 0) ||
      (game.possession === 'home' && rawSpot >= game.fieldLength);
    if (ownEndzone && deltaYards < 0 && getOtNumber() === 0) {
      const defSide = game.possession === 'away' ? 'home' : 'away';
      recordPlay({
        side: defSide,
        points: 2,
        label: 'Safety (+2 • Tackled in Endzone)',
        isTD: false,
      });
      return;
    }
  }

  pushUndoSnapshot();
  game.prevBallOn = game.ballOn;
  const lowerCustom = String(customLabel || '').toLowerCase();
  game.lastPlayWasPass =
    lowerCustom.includes('pass') || lowerCustom.includes('catch') || lowerCustom.includes('air');
  game.ballOn = Math.min(game.fieldLength - 1, Math.max(1, rawSpot));
  const offSide = game.possession;

  if (customLabel) {
    const offTeam = offSide === 'away' ? game.awayName : game.homeName;
    game.plays.unshift({
      id: `${Date.now()}_yd`,
      periodLabel: getPeriodShortLabel(game.period, game.totalPeriods),
      time: formatClock(game.clockSeconds),
      side: offSide,
      teamName: offTeam,
      points: 0,
      label: customLabel,
      player: getActivePlayerLabel(),
      awayScore: game.awayScore,
      homeScore: game.homeScore,
    });
  }

  showAlert(
    `${offSide === 'away' ? game.awayName : game.homeName}: ${deltaYards >= 0 ? '+' : ''}${deltaYards} yds`,
    null,
    true
  );

  if (deltaYards >= game.yardsToGo) {
    game.down = 1;
    game.yardsToGo = computeDefaultYardsToGo(lvl, game.ballOn, game.possession);
    if (outOfBounds || (lvl.id === 'college' && game.clockSeconds <= 120)) {
      pauseDeadBallClocks(lvl);
    } else {
      resetAndAutoRestartWebPlayClock(lvl);
    }
  } else if (game.down >= 4 && sidelineAutopilotEnabled) {
    pauseDeadBallClocks(lvl);
    playToneSequence('whistle');
    const offTeam = offSide === 'away' ? game.awayName : game.homeName;
    const nextSide = offSide === 'away' ? 'home' : 'away';
    game.plays.unshift({
      id: `${Date.now()}_tod`,
      periodLabel: getPeriodShortLabel(game.period, game.totalPeriods),
      time: formatClock(game.clockSeconds),
      side: offSide,
      teamName: offTeam,
      points: 0,
      label: 'Turnover on Downs (4th Down Stop)',
      player: getActivePlayerLabel(),
      awayScore: game.awayScore,
      homeScore: game.homeScore,
    });
    applyWebBayflFlagTurnoverSpot(offSide, nextSide, lvl);
    resetPlayClockToDefault(lvl);
  } else {
    const distToGoal =
      game.possession === 'away' ? game.fieldLength - game.ballOn : game.ballOn;
    game.yardsToGo = Math.min(distToGoal, Math.max(1, game.yardsToGo - deltaYards));
    if (game.down < 4) game.down += 1;
    if (outOfBounds) {
      pauseDeadBallClocks(lvl);
    } else {
      resetAndAutoRestartWebPlayClock(lvl);
    }
  }

  renderAll();
  scheduleCloudAutoSync();
}

function executeIncompleteWebPlay() {
  if (isSpectatorReadOnly) return;
  pushUndoSnapshot();
  const lvl = getLevelById(game.levelId);
  pauseDeadBallClocks(lvl);
  const offSide = game.possession;
  const offTeam = offSide === 'away' ? game.awayName : game.homeName;
  if (game.down >= 4 && sidelineAutopilotEnabled) {
    playToneSequence('whistle');
    const nextSide = offSide === 'away' ? 'home' : 'away';
    game.plays.unshift({
      id: `${Date.now()}_inc4`,
      periodLabel: getPeriodShortLabel(game.period, game.totalPeriods),
      time: formatClock(game.clockSeconds),
      side: offSide,
      teamName: offTeam,
      points: 0,
      label: 'Incomplete Pass on 4th Down → Turnover on Downs',
      player: getActivePlayerLabel(),
      awayScore: game.awayScore,
      homeScore: game.homeScore,
    });
    applyWebBayflFlagTurnoverSpot(offSide, nextSide, lvl);
  } else {
    if (game.down < 4) game.down += 1;
    game.plays.unshift({
      id: `${Date.now()}_inc`,
      periodLabel: getPeriodShortLabel(game.period, game.totalPeriods),
      time: formatClock(game.clockSeconds),
      side: offSide,
      teamName: offTeam,
      points: 0,
      label: lvl.id === 'bayfl_flag' ? 'Incomplete Pass (Running Clock)' : 'Incomplete Pass (Clock Stopped)',
      player: getActivePlayerLabel(),
      awayScore: game.awayScore,
      homeScore: game.homeScore,
    });
  }
  resetPlayClockToDefault(lvl);
  renderAll();
  scheduleCloudAutoSync();
}

function executeBayflWalkOff20WebPlay() {
  if (isSpectatorReadOnly) return;
  const distToDefGoal =
    game.possession === 'away' ? game.fieldLength - game.ballOn : game.ballOn;
  if (distToDefGoal < 40) {
    showAlert("⚠ BAYFL Rule Sec. 4: 20-Yd Walk-Off Punt is NOT permitted inside opponent's 40-yard line!");
    return;
  }
  pushUndoSnapshot();
  const lvl = getLevelById(game.levelId);
  pauseDeadBallClocks(lvl);
  playToneSequence('whistle');
  const kickSide = game.possession;
  const kickTeam = kickSide === 'away' ? game.awayName : game.homeName;
  const recSide = kickSide === 'away' ? 'home' : 'away';
  const signed = kickSide === 'away' ? 20 : -20;
  game.ballOn = Math.min(game.fieldLength - 1, Math.max(1, game.ballOn + signed));
  game.possession = recSide;
  scoringTargetSide = recSide;
  game.down = 1;
  game.yardsToGo = computeDefaultYardsToGo(lvl, game.ballOn, recSide);
  resetPlayClockToDefault(lvl);
  game.plays.unshift({
    id: `${Date.now()}_wop20`,
    periodLabel: getPeriodShortLabel(game.period, game.totalPeriods),
    time: formatClock(game.clockSeconds),
    side: kickSide,
    teamName: kickTeam,
    points: 0,
    label: 'BAYFL Walk-Off Punt (+20 yds)',
    player: getActivePlayerLabel(),
    awayScore: game.awayScore,
    homeScore: game.homeScore,
  });
  renderAll();
  scheduleCloudAutoSync();
}

function executePuntWebPlay(puntYards = 35) {
  if (isSpectatorReadOnly) return;
  pushUndoSnapshot();
  const lvl = getLevelById(game.levelId);
  pauseDeadBallClocks(lvl);
  playToneSequence('whistle');
  const kickSide = game.possession;
  const kickTeam = kickSide === 'away' ? game.awayName : game.homeName;
  const recSide = kickSide === 'away' ? 'home' : 'away';

  let effYards = puntYards;
  let customPuntLabel = '';
  if (lvl.id === 'bayfl_flag') {
    const distToDefGoal = kickSide === 'away' ? game.fieldLength - game.ballOn : game.ballOn;
    effYards = distToDefGoal <= 40 ? Math.max(1, Math.floor(distToDefGoal / 2)) : 30;
    customPuntLabel =
      distToDefGoal <= 40
        ? `BAYFL Coach Punt (Half-Distance +${effYards} yds)`
        : 'BAYFL Coach Punt (+30 yds)';
  }

  const signed = kickSide === 'away' ? effYards : -effYards;
  const rawLand = game.ballOn + signed;
  const tb = Math.max(5, Math.min(20, Math.floor(game.fieldLength / 5)));
  const isTb =
    lvl.id !== 'bayfl_flag' &&
    ((kickSide === 'away' && rawLand >= game.fieldLength) ||
      (kickSide === 'home' && rawLand <= 0));
  game.ballOn = isTb
    ? recSide === 'away'
      ? tb
      : game.fieldLength - tb
    : Math.min(game.fieldLength - 1, Math.max(1, rawLand));
  game.possession = recSide;
  scoringTargetSide = recSide;
  game.down = 1;
  game.yardsToGo = computeDefaultYardsToGo(lvl, game.ballOn, recSide);
  resetPlayClockToDefault(lvl);
  game.plays.unshift({
    id: `${Date.now()}_punt`,
    periodLabel: getPeriodShortLabel(game.period, game.totalPeriods),
    time: formatClock(game.clockSeconds),
    side: kickSide,
    teamName: kickTeam,
    points: 0,
    label: customPuntLabel || (isTb ? `Punt (${effYards} yds • Touchback)` : `Punt (${effYards} yds)`),
    player: getActivePlayerLabel(),
    awayScore: game.awayScore,
    homeScore: game.homeScore,
  });
  renderAll();
  scheduleCloudAutoSync();
}

function executeInstantTurnoverWebPlay(label = 'Turnover (INT / Fumble)') {
  if (isSpectatorReadOnly) return;
  const lower = String(label || '').toLowerCase();
  if (game.levelId === 'bayfl_flag' && lower.includes('fumble') && !lower.includes('int')) {
    handleWebBayflFlagNoFumble();
    return;
  }
  pushUndoSnapshot();
  const lvl = getLevelById(game.levelId);
  pauseDeadBallClocks(lvl);
  playToneSequence('whistle');
  const newSide = game.possession === 'away' ? 'home' : 'away';
  const newTeam = newSide === 'away' ? game.awayName : game.homeName;
  game.possession = newSide;
  scoringTargetSide = newSide;
  game.down = 1;
  game.yardsToGo = computeDefaultYardsToGo(lvl, game.ballOn, newSide);
  resetPlayClockToDefault(lvl);
  game.plays.unshift({
    id: `${Date.now()}_to`,
    periodLabel: getPeriodShortLabel(game.period, game.totalPeriods),
    time: formatClock(game.clockSeconds),
    side: newSide,
    teamName: newTeam,
    points: 0,
    label,
    player: getActivePlayerLabel(),
    awayScore: game.awayScore,
    homeScore: game.homeScore,
  });
  renderAll();
  scheduleCloudAutoSync();
}

// --- Next-Gen Stats SVG Gridiron Field Renderer ---
function renderGridironSvg() {
  const svg = $('gridiron-svg');
  const W = 680;
  const H = 210;
  const endzoneW = 58;
  const playW = W - endzoneW * 2;
  const fl = game.fieldLength;
  const lvl = getLevelById(game.levelId);

  const yardToX = (yd) => endzoneW + (yd / fl) * playW;

  const bandStep = fl <= 50 ? 5 : 10;
  let grassBands = '';
  for (let y = 0; y < fl; y += bandStep) {
    const x = yardToX(y);
    const bw = (bandStep / fl) * playW;
    const fill = (y / bandStep) % 2 === 0 ? '#24683a' : '#1e5831';
    grassBands += `<rect x="${x.toFixed(1)}" y="8" width="${bw.toFixed(1)}" height="${H - 16}" fill="${fill}" />`;
  }

  // Red Zone crimson glow inside opponent's 20-yard line (or 10-yd on 50-yd field)
  const rzDepth = fl <= 50 ? 10 : 20;
  const awayInRz = game.possession === 'away' && game.ballOn >= fl - rzDepth;
  const homeInRz = game.possession === 'home' && game.ballOn <= rzDepth;
  const rzW = (rzDepth / fl) * playW;
  const redZoneSvg = `
    <defs>
      <linearGradient id="rz-left-grad" x1="0" y1="0" x2="1" y2="0">
        <stop offset="0%" stop-color="#ff3b30" stop-opacity="${homeInRz ? '0.34' : '0.13'}" />
        <stop offset="100%" stop-color="#ff3b30" stop-opacity="0" />
      </linearGradient>
      <linearGradient id="rz-right-grad" x1="1" y1="0" x2="0" y2="0">
        <stop offset="0%" stop-color="#ff3b30" stop-opacity="${awayInRz ? '0.34' : '0.13'}" />
        <stop offset="100%" stop-color="#ff3b30" stop-opacity="0" />
      </linearGradient>
      <pattern id="ez-slash-pattern" width="16" height="16" patternTransform="rotate(-32)" patternUnits="userSpaceOnUse">
        <rect x="0" y="0" width="7" height="16" fill="rgba(255,255,255,0.10)" />
      </pattern>
    </defs>
    <rect x="${endzoneW}" y="8" width="${rzW.toFixed(1)}" height="${H - 16}" fill="url(#rz-left-grad)" />
    <rect x="${(W - endzoneW - rzW).toFixed(1)}" y="8" width="${rzW.toFixed(1)}" height="${H - 16}" fill="url(#rz-right-grad)" />
  `;

  let noRunSvg = '';
  if (lvl.noRunZones) {
    const zones =
      fl <= 50
        ? [
            [0, 5],
            [fl / 2 - 5, fl / 2],
            [fl / 2, fl / 2 + 5],
            [fl - 5, fl],
          ]
        : [
            [0, 5],
            [fl - 5, fl],
          ];
    for (const [zStart, zEnd] of zones) {
      const zx = yardToX(zStart);
      const zw = yardToX(zEnd) - zx;
      noRunSvg += `<rect x="${zx.toFixed(1)}" y="8" width="${zw.toFixed(1)}" height="${H - 16}" fill="rgba(245, 179, 36, 0.18)" />`;
    }
  }

  // Dual stadium hash marks every yard + directional yard triangles (◂20, 40▸)
  let hashTicksSvg = '';
  const minorStep = fl <= 60 ? 1 : 2;
  for (let y = minorStep; y < fl; y += minorStep) {
    if (y % 5 === 0) continue;
    const hx = yardToX(y).toFixed(1);
    hashTicksSvg += `
      <line x1="${hx}" y1="73" x2="${hx}" y2="79" stroke="#F9F6EE" stroke-opacity="0.34" stroke-width="1" />
      <line x1="${hx}" y1="131" x2="${hx}" y2="137" stroke="#F9F6EE" stroke-opacity="0.34" stroke-width="1" />
      <line x1="${hx}" y1="8" x2="${hx}" y2="12" stroke="#F9F6EE" stroke-opacity="0.3" stroke-width="1" />
      <line x1="${hx}" y1="${H - 12}" x2="${hx}" y2="${H - 8}" stroke="#F9F6EE" stroke-opacity="0.3" stroke-width="1" />
    `;
  }

  let linesSvg = '';
  for (let y = 5; y < fl; y += 5) {
    const x = yardToX(y);
    const isMid = y === fl / 2;
    const isMajor = y % 10 === 0 || isMid;
    const strokeOp = isMid ? '0.92' : isMajor ? '0.70' : '0.32';
    const sw = isMid ? '2.4' : isMajor ? '1.5' : '1';
    linesSvg += `<line x1="${x.toFixed(1)}" y1="8" x2="${x.toFixed(1)}" y2="${H - 8}" stroke="#F9F6EE" stroke-opacity="${strokeOp}" stroke-width="${sw}" />`;

    if (isMajor) {
      const displayNum = y <= fl / 2 ? y : fl - y;
      const lbl = isMid ? `${displayNum}` : y < fl / 2 ? `◂${displayNum}` : `${displayNum}▸`;
      linesSvg += `
        <text x="${x.toFixed(1)}" y="33" fill="#F9F6EE" fill-opacity="0.86" font-family="Barlow Condensed, sans-serif" font-weight="700" font-size="15.5" text-anchor="middle">${lbl}</text>
        <text x="${x.toFixed(1)}" y="${H - 19}" fill="#F9F6EE" fill-opacity="0.86" font-family="Barlow Condensed, sans-serif" font-weight="700" font-size="15.5" text-anchor="middle">${lbl}</text>
      `;
    }
  }

  const midX = yardToX(fl / 2).toFixed(1);
  const midColor = game.possession === 'home' ? game.homeColor : game.awayColor;
  const midfieldMedallionSvg = `
    <circle cx="${midX}" cy="${H / 2}" r="22" fill="${midColor}" fill-opacity="0.28" stroke="#F9F6EE" stroke-opacity="0.42" stroke-width="1.6" />
    <circle cx="${midX}" cy="${H / 2}" r="14.5" fill="none" stroke="#F9F6EE" stroke-opacity="0.32" stroke-width="1.1" />
  `;

  const losX = yardToX(game.ballOn);
  const targetYard =
    game.possession === 'away'
      ? Math.min(fl, game.ballOn + game.yardsToGo)
      : Math.max(0, game.ballOn - game.yardsToGo);
  const fdX = yardToX(targetYard);

  let rusherLineSvg = '';
  if (lvl.noRunZones) {
    const rushDist = Number(lvl.rusherDistanceYards) || 7;
    const rushYard =
      game.possession === 'away'
        ? Math.min(fl, game.ballOn + rushDist)
        : Math.max(0, game.ballOn - rushDist);
    if (rushYard > 0 && rushYard < fl) {
      const rx = yardToX(rushYard);
      rusherLineSvg = `<line x1="${rx.toFixed(1)}" y1="10" x2="${rx.toFixed(1)}" y2="${H - 10}" stroke="#FB923C" stroke-width="1.8" stroke-dasharray="5 4" />`;
    }
  }

  // Last-Play Trajectory Pass Arc or Ground Rush Laser
  let trajectorySvg = '';
  const prevYd = Number(game.prevBallOn);
  if (Number.isFinite(prevYd) && prevYd > 0 && prevYd < fl && prevYd !== game.ballOn) {
    const prevX = yardToX(prevYd);
    const deltaYd = game.possession === 'away' ? game.ballOn - prevYd : prevYd - game.ballOn;
    const midTrajX = (prevX + losX) * 0.5;
    if (game.lastPlayWasPass) {
      const lift = Math.min(68, Math.max(26, Math.abs(losX - prevX) * 0.42));
      const dPath = `M ${prevX.toFixed(1)} 105 Q ${midTrajX.toFixed(1)} ${(105 - lift).toFixed(1)} ${losX.toFixed(1)} 105`;
      trajectorySvg = `
        <line x1="${prevX.toFixed(1)}" y1="105" x2="${losX.toFixed(1)}" y2="105" stroke="rgba(255,255,255,0.42)" stroke-width="1.5" stroke-dasharray="5 4" />
        <path d="${dPath}" fill="none" stroke="rgba(86, 212, 255, 0.42)" stroke-width="7" stroke-linecap="round" />
        <path d="${dPath}" fill="none" stroke="#7CE2FF" stroke-width="2.6" stroke-linecap="round" />
        <circle cx="${prevX.toFixed(1)}" cy="105" r="3.8" fill="#FFFFFF" fill-opacity="0.85" />
      `;
    } else {
      trajectorySvg = `
        <line x1="${prevX.toFixed(1)}" y1="105" x2="${losX.toFixed(1)}" y2="105" stroke="rgba(252, 201, 52, 0.36)" stroke-width="7.5" stroke-linecap="round" />
        <line x1="${prevX.toFixed(1)}" y1="105" x2="${losX.toFixed(1)}" y2="105" stroke="#FCC934" stroke-width="2.8" stroke-linecap="round" />
        <circle cx="${prevX.toFixed(1)}" cy="105" r="3.8" fill="#FFFFFF" fill-opacity="0.85" />
      `;
    }
    if (Math.abs(deltaYd) >= 1) {
      const badgeX = Math.max(endzoneW + 30, Math.min(W - endzoneW - 30, midTrajX));
      const badgeTxt = `${deltaYd > 0 ? '+' : ''}${deltaYd} ${game.lastPlayWasPass ? 'AIR' : 'YD'}`;
      trajectorySvg += `
        <g transform="translate(${(badgeX - 24).toFixed(1)}, 122)">
          <rect x="0" y="0" width="48" height="17" rx="8.5" fill="rgba(12, 20, 28, 0.88)" stroke="rgba(255,255,255,0.2)" stroke-width="1" />
          <text x="24" y="11.8" fill="${game.lastPlayWasPass ? '#7CE2FF' : '#FCC934'}" font-family="Barlow Condensed, sans-serif" font-weight="800" font-size="11" text-anchor="middle">${badgeTxt}</text>
        </g>
      `;
    }
  }

  const dirArrow =
    game.possession === 'away'
      ? `<polygon points="${(losX + 18).toFixed(1)},105 ${(losX + 9).toFixed(1)},99 ${(losX + 9).toFixed(1)},111" fill="#FCD34D" />`
      : `<polygon points="${(losX - 18).toFixed(1)},105 ${(losX - 9).toFixed(1)},99 ${(losX - 9).toFixed(1)},111" fill="#FCD34D" />`;

  const awayLabel = escapeXml(game.awayName.slice(0, 10).toUpperCase());
  const homeLabel = escapeXml(game.homeName.slice(0, 10).toUpperCase());

  const rzBadgeSvg =
    awayInRz || homeInRz
      ? `
      <g transform="translate(${endzoneW + 8}, 14)">
        <rect x="0" y="0" width="76" height="22" rx="11" fill="rgba(153, 27, 27, 0.9)" stroke="rgba(255, 228, 230, 0.45)" stroke-width="1" />
        <text x="38" y="14.5" fill="#FFE4E6" font-family="Barlow Condensed, sans-serif" font-weight="800" font-size="11.5" letter-spacing="1" text-anchor="middle">RED ZONE</text>
      </g>`
      : '';

  let windOverlaySvg = '';
  if (activeSidelineWeather && Number.isFinite(Number(activeSidelineWeather.windMph))) {
    const wMph = Math.round(Number(activeSidelineWeather.windMph) || 0);
    const wCard = escapeXml(activeSidelineWeather.windCardinal || 'N');
    const blowDeg = ((Number(activeSidelineWeather.windDeg) || 0) + 180) % 360;
    const tF = Number.isFinite(Number(activeSidelineWeather.tempF))
      ? `${activeSidelineWeather.tempF}°F • `
      : '';
    windOverlaySvg = `
      <g transform="translate(${W - endzoneW - 154}, 14)">
        <rect x="0" y="0" width="148" height="24" rx="12" fill="rgba(10, 18, 25, 0.82)" stroke="rgba(56, 189, 248, 0.65)" stroke-width="1.2" />
        <g transform="translate(14, 12) rotate(${blowDeg})">
          <line x1="0" y1="5" x2="0" y2="-5" stroke="#38BDF8" stroke-width="2" stroke-linecap="round" />
          <polygon points="0,-7 -3.5,-1.5 3.5,-1.5" fill="#38BDF8" />
        </g>
        <text x="26" y="16" fill="#E8F4FA" font-family="system-ui, sans-serif" font-weight="700" font-size="11">${tF}${wMph} mph ${wCard}</text>
      </g>
    `;
  }

  svg.innerHTML = `
    <rect x="0" y="0" width="${W}" height="${H}" fill="#1a4728" />
    <rect x="6" y="8" width="${endzoneW - 6}" height="${H - 16}" fill="${game.awayColor}" fill-opacity="0.92" />
    <rect x="6" y="8" width="${endzoneW - 6}" height="${H - 16}" fill="url(#ez-slash-pattern)" />
    <text x="${(endzoneW / 2 + 3).toFixed(1)}" y="${H / 2}" fill="#FFFFFF" stroke="rgba(0,0,0,0.45)" stroke-width="2.2" paint-order="stroke" font-family="Barlow Condensed, sans-serif" font-weight="800" font-size="18.5" letter-spacing="2" text-anchor="middle" dominant-baseline="middle" transform="rotate(-90 ${(endzoneW / 2 + 3).toFixed(1)} ${H / 2})">${awayLabel}</text>

    <rect x="${W - endzoneW}" y="8" width="${endzoneW - 6}" height="${H - 16}" fill="${game.homeColor}" fill-opacity="0.92" />
    <rect x="${W - endzoneW}" y="8" width="${endzoneW - 6}" height="${H - 16}" fill="url(#ez-slash-pattern)" />
    <text x="${(W - endzoneW / 2 - 3).toFixed(1)}" y="${H / 2}" fill="#FFFFFF" stroke="rgba(0,0,0,0.45)" stroke-width="2.2" paint-order="stroke" font-family="Barlow Condensed, sans-serif" font-weight="800" font-size="18.5" letter-spacing="2" text-anchor="middle" dominant-baseline="middle" transform="rotate(90 ${(W - endzoneW / 2 - 3).toFixed(1)} ${H / 2})">${homeLabel}</text>

    ${grassBands}
    ${redZoneSvg}
    ${midfieldMedallionSvg}
    ${noRunSvg}
    ${hashTicksSvg}
    ${linesSvg}

    <rect x="6" y="8" width="${W - 12}" height="${H - 16}" fill="none" stroke="#F9F6EE" stroke-width="2.5" />
    <line x1="${endzoneW}" y1="8" x2="${endzoneW}" y2="${H - 8}" stroke="#F9F6EE" stroke-width="2.5" />
    <line x1="${W - endzoneW}" y1="8" x2="${W - endzoneW}" y2="${H - 8}" stroke="#F9F6EE" stroke-width="2.5" />

    ${rusherLineSvg}
    <line x1="${fdX.toFixed(1)}" y1="9" x2="${fdX.toFixed(1)}" y2="${H - 9}" stroke="#F5B324" stroke-width="3.2" />
    <line x1="${losX.toFixed(1)}" y1="9" x2="${losX.toFixed(1)}" y2="${H - 9}" stroke="#38BDF8" stroke-width="2.8" />

    ${trajectorySvg}
    ${dirArrow}
    <g transform="translate(${losX.toFixed(1)}, 105)">
      <ellipse cx="0" cy="0" rx="11" ry="7" fill="#B8441B" stroke="#FFF8EE" stroke-width="1.8" />
      <line x1="-4.5" y1="0" x2="4.5" y2="0" stroke="#FFF8EE" stroke-width="1.4" />
    </g>
    ${rzBadgeSvg}
    ${windOverlaySvg}
  `;
}

function escapeXml(str) {
  return String(str)
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
}

// --- Full UI Renderers ---
let activeLevelDrawerOrgFilter = 'all';
let activeRulesAtlasOrgFilter = 'all';
let activeBayflOrgTierFilter = 'all';

function renderLevelPills() {
  const container = $('level-pills');
  container.innerHTML = '';
  const orgGroups = getFootballOrganizationGroups();

  const filterBar = document.createElement('div');
  filterBar.className = 'org-filter-strip';
  const allChip = document.createElement('button');
  allChip.type = 'button';
  allChip.className = `org-filter-chip ${activeLevelDrawerOrgFilter === 'all' ? 'active' : ''}`;
  allChip.textContent = 'All Organizations';
  allChip.addEventListener('click', () => {
    activeLevelDrawerOrgFilter = 'all';
    renderLevelPills();
  });
  filterBar.appendChild(allChip);

  for (const grp of orgGroups) {
    const chip = document.createElement('button');
    chip.type = 'button';
    chip.className = `org-filter-chip ${activeLevelDrawerOrgFilter === grp.id ? 'active' : ''}`;
    chip.textContent = `${grp.shortLabel} (${grp.levels.length})`;
    chip.addEventListener('click', () => {
      activeLevelDrawerOrgFilter = grp.id;
      renderLevelPills();
    });
    filterBar.appendChild(chip);
  }
  container.appendChild(filterBar);

  for (const grp of orgGroups) {
    if (activeLevelDrawerOrgFilter !== 'all' && activeLevelDrawerOrgFilter !== grp.id) continue;
    const sec = document.createElement('section');
    sec.className = 'org-section-card';
    sec.style.setProperty('--org-accent', grp.accent);
    sec.innerHTML = `
      <div class="org-section-head">
        <div>
          <h3 class="org-section-title">${escapeXml(grp.title)}</h3>
          <p class="org-section-sub">${escapeXml(grp.subtitle)}</p>
        </div>
        <span class="org-section-badge">${grp.levels.length} ${grp.levels.length === 1 ? 'Rulebook' : 'Divisions'}</span>
      </div>
      <div class="org-pill-grid"></div>
    `;
    const gridEl = sec.querySelector('.org-pill-grid');
    for (const lvl of grp.levels) {
      const btn = document.createElement('button');
      btn.type = 'button';
      btn.role = 'tab';
      btn.ariaSelected = String(lvl.id === game.levelId);
      btn.className = `level-pill ${lvl.id === game.levelId ? 'active' : ''}`;
      btn.innerHTML = `
        <span>${escapeXml(lvl.shortName)}</span>
        <span class="level-pill-sub">${escapeXml(lvl.subLabel)}</span>
      `;
      btn.addEventListener('click', () => {
        if (isSpectatorReadOnly) return;
        container.classList.add('is-collapsed');
        const toggleBtn = $('btn-toggle-level-drawer');
        if (toggleBtn) {
          toggleBtn.setAttribute('aria-expanded', 'false');
          const caret = toggleBtn.querySelector('.pro-caret');
          if (caret) caret.textContent = '▾';
        }
        if (lvl.id === game.levelId) return;
        switchFootballLevel(lvl.id);
      });
      gridEl.appendChild(btn);
    }
    container.appendChild(sec);
  }

  const activeLvl = getLevelById(game.levelId);
  if ($('active-level-badge-name')) {
    $('active-level-badge-name').textContent = activeLvl.shortName;
  }
  const fdNote =
    activeLvl.firstDownMode === 'midfield'
      ? 'Midfield 1st Down'
      : activeLvl.firstDownMode === 'yards_15'
        ? '15 Yds for 1st'
        : '10 Yds for 1st';
  $('active-rule-summary').textContent = `${activeLvl.totalPeriods} × ${activeLvl.periodMinutes}m ${activeLvl.periodType}s • ${activeLvl.fieldLength}-yd Field • ${fdNote}`;
}

function switchFootballLevel(newLevelId) {
  pushUndoSnapshot();
  stopClock();
  const lvl = getLevelById(newLevelId);
  resetPlayClockToDefault(lvl);
  game.levelId = lvl.id;
  game.levelLabel = lvl.shortName;
  game.totalPeriods = lvl.totalPeriods;
  game.periodMinutes = lvl.periodMinutes;
  game.fieldLength = lvl.fieldLength;
  if (game.awayScore === 0 && game.homeScore === 0 && game.plays.length === 0) {
    game.period = 1;
    game.clockSeconds = lvl.periodMinutes * 60;
    game.awayTimeouts = lvl.timeoutsPerHalf;
    game.homeTimeouts = lvl.timeoutsPerHalf;
    game.awayPeriodScores = Array(lvl.totalPeriods).fill(0);
    game.homePeriodScores = Array(lvl.totalPeriods).fill(0);
    spotNewDrive(game.possession, lvl);
  } else {
    game.ballOn = Math.min(lvl.fieldLength - 1, Math.max(1, game.ballOn));
    game.yardsToGo = computeDefaultYardsToGo(lvl, game.ballOn, game.possession);
    ensurePeriodIndexExists(lvl.totalPeriods - 1);
  }
  renderAll();
  scheduleCloudAutoSync();
}

let activeViewName = 'scoreboard';
let scorebugOffscreen = false;

function updateAndroid18LivePill() {
  const pill = $('a18-live-pill');
  if (!pill) return;
  const formatted = formatClock(game.clockSeconds);
  const awayShort = clampString(game.awayName, 10, 'AWAY');
  const homeShort = clampString(game.homeName, 10, 'HOME');
  $('a18-live-score').textContent = `${awayShort} ${game.awayScore} – ${game.homeScore} ${homeShort}`;
  $('a18-live-clock').textContent = formatted;
  $('a18-live-dot').classList.toggle('running', Boolean(clockInterval));

  const shouldShow =
    activeViewName !== 'scoreboard' || scorebugOffscreen || Boolean(clockInterval);
  pill.classList.toggle('hidden', !shouldShow);
}

function renderClockState() {
  const clockEl = $('clock-readout');
  clockEl.textContent = formatClock(game.clockSeconds);
  clockEl.classList.toggle('running', Boolean(clockInterval));
  $('btn-clock-toggle').textContent = clockInterval ? 'Pause Clock' : 'Start Clock';
  updateAndroid18LivePill();
}

function renderPlayClock() {
  $('playclock-caption').textContent = playClockLabel;
  const readout = $('playclock-readout');
  if (playClockShowTenths) {
    readout.textContent = `${(Math.max(0, playClockTenths) / 10).toFixed(1)}s`;
  } else {
    readout.textContent = `${Math.ceil(Math.max(0, playClockTenths) / 10)}s`;
  }
  readout.classList.toggle('running', Boolean(playClockInterval));
  readout.classList.toggle('expired', playClockTenths === 0);

  const startBtn = document.getElementById('btn-playclock-run');
  if (startBtn) {
    startBtn.textContent = playClockInterval ? 'Stop Snap Clock' : `▶ ${playClockLabel}`;
  }
}

function renderPlayClockControls() {
  const lvl = getLevelById(game.levelId);
  const row = $('playclock-controls-row');
  row.innerHTML = '';

  const runBtn = document.createElement('button');
  runBtn.id = 'btn-playclock-run';
  runBtn.type = 'button';
  runBtn.disabled = isSpectatorReadOnly;
  runBtn.className = 'playclock-btn start';
  runBtn.textContent = playClockInterval ? 'Stop Snap Clock' : `▶ ${playClockLabel}`;
  runBtn.addEventListener('click', togglePlayClock);
  row.appendChild(runBtn);

  for (const preset of lvl.playClockPresets || []) {
    const pBtn = document.createElement('button');
    pBtn.type = 'button';
    pBtn.disabled = isSpectatorReadOnly;
    pBtn.className = 'playclock-btn';
    pBtn.textContent = `↺ ${preset.label}`;
    pBtn.addEventListener('click', () => setPlayClockPreset(preset));
    row.appendChild(pBtn);
  }
}

function renderOvertimeEngineBanner() {
  const bar = $('ot-engine-bar');
  const otNum = getOtNumber();
  if (otNum <= 0 || game.status === 'final') {
    bar.classList.add('hidden');
    return;
  }

  const lvl = getLevelById(game.levelId);
  const otCfg = lvl.overtimeRule || {
    mode: 'kansas_10',
    spotFromGoal: 10,
    title: 'Overtime Rules',
    summary: 'Equal possessions until a winner is decided.',
  };

  $('ot-round-badge').textContent = otNum === 1 ? '1ST OVERTIME' : `${otNum}OT`;
  $('ot-rule-title').textContent = otCfg.title;
  $('ot-rule-summary').textContent = otCfg.summary;

  let liveNote = '';
  if (otCfg.mode === 'ncaa') {
    if (otNum === 1) {
      liveNote = `NCAA 1OT: Each team starts at the 25-yard line. PAT kick (+1) or 2-Pt Try (+2) allowed.`;
    } else if (otNum === 2) {
      liveNote = `NCAA 2OT: Each team starts at the 25-yard line — 2-Point Conversion REQUIRED after any Touchdown!`;
    } else {
      liveNote = `NCAA ${otNum}OT Shootout: Alternating single 2-Point Conversion plays from the 3-yard line!`;
    }
  } else if (otCfg.mode === 'nfl') {
    if (!otAwayPossessed || !otHomePossessed) {
      const waiting = !otAwayPossessed ? game.awayName : game.homeName;
      liveNote = `NFL Guaranteed Possession Phase: ${waiting} is still guaranteed an offensive drive (even after a TD!).`;
    } else {
      liveNote = `NFL Sudden-Death Phase: Both teams have possessed—NEXT SCORE of any kind wins!`;
    }
  } else {
    const diff = game.awayScore - game.homeScore;
    if (diff === 0) {
      liveNote = `Tied ${game.awayScore}–${game.homeScore} • Spot each team's OT possession below, then advance to ${otNum + 1}OT if still tied.`;
    } else {
      const leader = diff > 0 ? game.awayName : game.homeName;
      liveNote = `${leader} leads by ${Math.abs(diff)} in ${otNum}OT • Once both teams finish their possession, tap Final!`;
    }
  }
  $('ot-live-state').textContent = liveNote;

  const btnAway = $('btn-ot-spot-away');
  const btnHome = $('btn-ot-spot-home');
  btnAway.textContent = `Spot ${game.awayName} OT Drive`;
  btnHome.textContent = `Spot ${game.homeName} OT Drive`;
  btnAway.disabled = isSpectatorReadOnly;
  btnHome.disabled = isSpectatorReadOnly;
  $('btn-ot-next-round').disabled = isSpectatorReadOnly || game.period >= 8;

  bar.classList.remove('hidden');
}

function renderSyncStatus() {
  const chip = $('sync-status-chip');
  const shareBtn = $('btn-share-family');
  if (isSpectatorReadOnly) {
    chip.textContent = 'Live Family Feed';
    chip.className = 'sync-chip synced';
    shareBtn.classList.add('hidden');
    $('readonly-viewer-notice').classList.remove('hidden');
    $('viewer-owner-name').textContent = game.ownerName || 'a family member';
    return;
  }

  $('readonly-viewer-notice').classList.add('hidden');
  if (game.cloudId && currentUser) {
    chip.textContent = game.isSharedWithFamily ? 'Saved & Shared Live' : 'Saved to Account';
    chip.className = 'sync-chip synced';
    shareBtn.classList.remove('hidden');
  } else {
    chip.textContent = 'Unsaved Draft';
    chip.className = 'sync-chip unsaved';
    shareBtn.classList.add('hidden');
  }
}

let lastRenderedAwayScore = 0;
let lastRenderedHomeScore = 0;

function triggerScorePop(el) {
  el.classList.remove('score-pop');
  void el.offsetWidth;
  el.classList.add('score-pop');
}

function parseHexToRgb(hex, fallback = [196, 77, 33]) {
  const clean = String(hex || '').replace('#', '').trim();
  if (!/^[0-9a-fA-F]{6}$/.test(clean)) return fallback;
  return [
    parseInt(clean.slice(0, 2), 16),
    parseInt(clean.slice(2, 4), 16),
    parseInt(clean.slice(4, 6), 16),
  ];
}

function mixRgb(base, overlay, ratio) {
  const inv = 1 - ratio;
  return [
    Math.round(base[0] * inv + overlay[0] * ratio),
    Math.round(base[1] * inv + overlay[1] * ratio),
    Math.round(base[2] * inv + overlay[2] * ratio),
  ];
}

function rgbToCss(rgb, alpha = 1) {
  if (alpha < 1) return `rgba(${rgb[0]}, ${rgb[1]}, ${rgb[2]}, ${alpha})`;
  return `rgb(${rgb[0]}, ${rgb[1]}, ${rgb[2]})`;
}

function relativeLuminanceRgb([r, g, b]) {
  const lin = (v) => {
    const c = v / 255;
    return c <= 0.03928 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4);
  };
  return 0.2126 * lin(r) + 0.7152 * lin(g) + 0.0722 * lin(b);
}

function applyHighlightedTeamPalette() {
  const root = document.documentElement;
  const activeSide = scoringTargetSide === 'home' ? 'home' : 'away';
  const activeHex = activeSide === 'home' ? game.homeColor : game.awayColor;
  const passiveHex = activeSide === 'home' ? game.awayColor : game.homeColor;
  const isNight = root.getAttribute('data-theme') === 'night';

  root.setAttribute('data-active-side', activeSide);
  root.style.setProperty('--away-team-hex', game.awayColor);
  root.style.setProperty('--home-team-hex', game.homeColor);
  root.style.setProperty('--active-team-hex', activeHex);
  root.style.setProperty('--passive-team-hex', passiveHex);

  const teamRgb = parseHexToRgb(activeHex);
  const lum = relativeLuminanceRgb(teamRgb);

  if (isNight) {
    let primaryRgb = teamRgb;
    if (lum < 0.12) {
      primaryRgb = mixRgb(teamRgb, [255, 255, 255], 0.38);
    } else if (lum < 0.28) {
      primaryRgb = mixRgb(teamRgb, [255, 255, 255], 0.22);
    }
    const hoverRgb = mixRgb(primaryRgb, [255, 255, 255], 0.12);
    const onPrimary = relativeLuminanceRgb(primaryRgb) > 0.4 ? '#0c1218' : '#ffffff';
    const containerRgb = mixRgb([20, 28, 36], primaryRgb, 0.44);
    const onContainerRgb = mixRgb([255, 255, 255], primaryRgb, 0.22);

    root.style.setProperty('--m3-primary', rgbToCss(primaryRgb));
    root.style.setProperty('--m3-primary-hover', rgbToCss(hoverRgb));
    root.style.setProperty('--m3-on-primary', onPrimary);
    root.style.setProperty('--m3-primary-container', rgbToCss(containerRgb, 0.88));
    root.style.setProperty('--m3-on-primary-container', rgbToCss(onContainerRgb));
    root.style.setProperty('--m3-secondary', rgbToCss(primaryRgb));
    root.style.setProperty('--m3-on-secondary', onPrimary);
    root.style.setProperty('--m3-secondary-container', rgbToCss(mixRgb([21, 30, 38], primaryRgb, 0.34), 0.86));
    root.style.setProperty('--m3-on-secondary-container', rgbToCss(mixRgb([255, 255, 255], primaryRgb, 0.18)));
  } else {
    let primaryRgb = teamRgb;
    if (lum > 0.72) {
      primaryRgb = mixRgb(teamRgb, [16, 23, 30], 0.28);
    } else if (lum > 0.56) {
      primaryRgb = mixRgb(teamRgb, [16, 23, 30], 0.16);
    }
    const hoverRgb = mixRgb(primaryRgb, [12, 18, 24], 0.14);
    const onPrimary = relativeLuminanceRgb(primaryRgb) > 0.44 ? '#0e151b' : '#ffffff';
    const containerRgb = mixRgb([255, 255, 255], primaryRgb, 0.2);
    const onContainerRgb = mixRgb([15, 23, 30], primaryRgb, 0.44);

    root.style.setProperty('--m3-primary', rgbToCss(primaryRgb));
    root.style.setProperty('--m3-primary-hover', rgbToCss(hoverRgb));
    root.style.setProperty('--m3-on-primary', onPrimary);
    root.style.setProperty('--m3-primary-container', rgbToCss(containerRgb, 0.92));
    root.style.setProperty('--m3-on-primary-container', rgbToCss(onContainerRgb));
    root.style.setProperty('--m3-secondary', rgbToCss(primaryRgb));
    root.style.setProperty('--m3-on-secondary', onPrimary);
    root.style.setProperty('--m3-secondary-container', rgbToCss(mixRgb([255, 255, 255], primaryRgb, 0.16), 0.9));
    root.style.setProperty('--m3-on-secondary-container', rgbToCss(onContainerRgb));
  }

  const awayCard = $('score-card-away');
  const homeCard = $('score-card-home');
  if (awayCard) {
    awayCard.classList.toggle('is-highlighted-team', activeSide === 'away');
    const tag = awayCard.querySelector('.team-role-tag');
    if (tag) tag.textContent = 'AWAY';
  }
  if (homeCard) {
    homeCard.classList.toggle('is-highlighted-team', activeSide === 'home');
    const tag = homeCard.querySelector('.team-role-tag');
    if (tag) tag.textContent = 'HOME';
  }
}

function renderScorebug() {
  const lvl = getLevelById(game.levelId);
  $('input-game-title').value = game.title;
  $('input-game-title').disabled = isSpectatorReadOnly;

  $('away-swatch').style.backgroundColor = game.awayColor;
  $('home-swatch').style.backgroundColor = game.homeColor;
  applyHighlightedTeamPalette();
  $('away-team-name').textContent = game.awayName;
  $('home-team-name').textContent = game.homeName;

  const awayCrestEl = $('away-team-crest');
  if (awayCrestEl) {
    awayCrestEl.innerHTML = buildTeamCrestHtml(
      game.awayName,
      game.awayColor,
      game.awayLogoUrl || '',
      42,
      scoringTargetSide === 'away'
    );
  }
  const homeCrestEl = $('home-team-crest');
  if (homeCrestEl) {
    homeCrestEl.innerHTML = buildTeamCrestHtml(
      game.homeName,
      game.homeColor,
      game.homeLogoUrl || '',
      42,
      scoringTargetSide === 'home'
    );
  }

  const awayEl = $('away-score-display');
  const homeEl = $('home-score-display');
  awayEl.textContent = String(game.awayScore);
  homeEl.textContent = String(game.homeScore);
  if (game.awayScore !== lastRenderedAwayScore) {
    if (game.awayScore > lastRenderedAwayScore) triggerScorePop(awayEl);
    lastRenderedAwayScore = game.awayScore;
  }
  if (game.homeScore !== lastRenderedHomeScore) {
    if (game.homeScore > lastRenderedHomeScore) triggerScorePop(homeEl);
    lastRenderedHomeScore = game.homeScore;
  }

  $('btn-poss-away').classList.toggle('has-ball', game.possession === 'away');
  $('btn-poss-home').classList.toggle('has-ball', game.possession === 'home');

  const maxTo = Math.max(lvl.timeoutsPerHalf, game.awayTimeouts, game.homeTimeouts);
  const renderDots = (el, remaining) => {
    el.innerHTML = '';
    for (let i = 0; i < maxTo; i += 1) {
      const d = document.createElement('span');
      d.className = `to-dot ${i < remaining ? 'available' : ''}`;
      el.appendChild(d);
    }
  };
  renderDots($('away-timeouts-dots'), game.awayTimeouts);
  renderDots($('home-timeouts-dots'), game.homeTimeouts);

  $('game-status-label').textContent = getPeriodFullLabel(
    game.period,
    game.totalPeriods,
    game.status
  );

  const scoreDiff = Math.abs(game.awayScore - game.homeScore);
  const showMercy = isMercyClockActive(lvl);
  const mercyEl = $('mercy-alert-tag');
  mercyEl.classList.toggle('hidden', !showMercy);
  if (showMercy) {
    mercyEl.textContent =
      isBayflLevel(lvl.id) && scoreDiff >= 35
        ? '35+ PIAA MERCY'
        : isBayflLevel(lvl.id)
          ? '22+ MERCY CLOCK'
          : 'RUNNING CLOCK';
  }

  $('btn-qp-walkoff20')?.classList.toggle('hidden', !isBayflWalkOff20PuntLevel(lvl.id));
  if ($('btn-qp-punt')) {
    $('btn-qp-punt').textContent = lvl.id === 'bayfl_flag' ? 'Coach Punt (30y) 🏈' : 'Punt 🏈';
  }
  if ($('btn-qp-turnover')) {
    $('btn-qp-turnover').textContent =
      lvl.id === 'bayfl_flag' ? 'Interception ⇄' : 'INT / Fumble ⇄';
  }
  renderBayflGuidanceBanner();

  renderClockState();
  renderPlayClockControls();
  renderPlayClock();
  $('down-distance-pill').textContent = formatDownAndDistance();
}

function renderPatPrompt() {
  const bar = $('pat-prompt-bar');
  if (!pendingPatSide || isSpectatorReadOnly) {
    bar.classList.add('hidden');
    return;
  }
  const lvl = getLevelById(game.levelId);
  const otNum = getOtNumber();
  $('pat-team-label').textContent =
    pendingPatSide === 'away' ? game.awayName : game.homeName;
  const container = $('pat-buttons-container');
  container.innerHTML = '';
  for (const choice of lvl.patChoices) {
    // Enforce NCAA 2OT+ & Olympic Flag 2OT+ rule where 1-pt kick/try is disallowed!
    if (choice.disallowFrom2OT && otNum >= 2) continue;
    if (lvl.id === 'olympic_flag' && otNum >= 2 && choice.points === 1) continue;

    const btn = document.createElement('button');
    btn.type = 'button';
    btn.className = `pat-choice-btn ${choice.points === 0 ? 'skip' : ''}`;
    btn.textContent = choice.label;
    btn.addEventListener('click', () => handlePatSelection(choice));
    container.appendChild(btn);
  }
  bar.classList.remove('hidden');
}

function renderScoringPad() {
  const lvl = getLevelById(game.levelId);
  $('btn-undo-play').disabled = isSpectatorReadOnly || undoStack.length === 0;
  $('btn-open-penalty').disabled = isSpectatorReadOnly;

  applyHighlightedTeamPalette();

  $('dot-target-away').style.backgroundColor = game.awayColor;
  $('dot-target-home').style.backgroundColor = game.homeColor;
  $('label-target-away').textContent = game.awayName;
  $('label-target-home').textContent = game.homeName;
  $('btn-target-away').classList.toggle('active', scoringTargetSide === 'away');
  $('btn-target-home').classList.toggle('active', scoringTargetSide === 'home');

  renderQuickPlayerChips();
  renderActiveLoadedTeamRoster();

  const grid = $('scoring-buttons-grid');
  grid.innerHTML = '';
  for (let i = 0; i < lvl.scoringPlays.length; i += 1) {
    const play = lvl.scoringPlays[i];
    const lblLow = String(play.label || '').toLowerCase();
    let photoClass = 'photo-leather';
    if (play.isTD) {
      photoClass = 'td-primary';
    } else if (lblLow.includes('field goal') || lblLow.includes('kick') || lblLow.includes('pat') || lblLow.includes('extra')) {
      photoClass = 'photo-kick';
    } else if (lblLow.includes('safety') || lblLow.includes('stop') || i % 2 === 1) {
      photoClass = 'photo-turf';
    }

    const btn = document.createElement('button');
    btn.type = 'button';
    btn.disabled = isSpectatorReadOnly;
    btn.className = `score-action-btn ${photoClass}`;
    btn.innerHTML = `
      <span class="score-pts-badge">+${play.points}</span>
      <span class="score-action-name">${escapeXml(play.label)}</span>
    `;
    btn.addEventListener('click', () => {
      recordPlay({
        side: scoringTargetSide,
        points: play.points,
        label: play.label,
        isTD: Boolean(play.isTD),
      });
    });
    grid.appendChild(btn);
  }

  const hlRow = $('highlight-buttons-row');
  hlRow.innerHTML = '';
  for (const hl of lvl.highlights) {
    const btn = document.createElement('button');
    btn.type = 'button';
    btn.disabled = isSpectatorReadOnly;
    btn.className = 'highlight-chip-btn';
    btn.textContent = hl;
    btn.addEventListener('click', () => {
      recordPlay({
        side: scoringTargetSide,
        points: 0,
        label: hl,
        isTD: false,
      });
    });
    hlRow.appendChild(btn);
  }

  if ($('field-dimension-note')) {
    $('field-dimension-note').textContent = `${game.fieldLength} YDS`;
  }
  $('no-run-zone-badge').classList.toggle('hidden', !isInFlagNoRunZone());
}

function renderPenaltyModal() {
  const lvl = getLevelById(game.levelId);
  const offTeam = game.possession === 'away' ? game.awayName : game.homeName;
  const defTeam = game.possession === 'away' ? game.homeName : game.awayName;

  $('penalty-level-subtitle').textContent = `${lvl.fullName} — Automatic Yardage, Half-Distance to Goal & Down Enforcement`;
  $('penalty-current-offense-label').textContent = `${offTeam} (Defense: ${defTeam})`;

  const hasSpotFoul = (lvl.penalties || []).some((p) => p.isSpotFoul);
  $('spot-foul-input-wrap').classList.toggle('hidden', !hasSpotFoul);

  const list = $('penalty-catalog-list');
  list.innerHTML = '';
  for (const pen of lvl.penalties || []) {
    const againstTeam = pen.against === 'offense' ? offTeam : defTeam;
    const yardBadge = pen.isSpotFoul
      ? 'Spot Foul'
      : pen.yards === 0
        ? 'Spot / 0 Yds'
        : `${pen.against === 'offense' ? '-' : '+'}${pen.yards} Yds`;
    const downBadge = pen.lossOfDown
      ? ' • Loss of Down'
      : pen.autoFirstDown
        ? ' • Auto 1st Down'
        : '';

    const row = document.createElement('div');
    row.className = 'penalty-row-card';
    row.innerHTML = `
      <div class="penalty-row-info">
        <div class="penalty-row-title">
          <span>${escapeXml(pen.name)}</span>
          <span class="penalty-side-tag">Against ${escapeXml(againstTeam)} (${yardBadge}${downBadge})</span>
        </div>
        <p class="penalty-row-desc">${escapeXml(pen.ruleNote)}</p>
      </div>
      <div class="penalty-row-btns">
        <button type="button" class="primary-btn btn-enforce-pen">Enforce</button>
        ${
          pen.canBeEndzoneSafety
            ? `<button type="button" class="secondary-btn btn-enforce-safety">In Endzone (Safety +2)</button>`
            : ''
        }
      </div>
    `;

    row.querySelector('.btn-enforce-pen').addEventListener('click', () => {
      const declined = $('checkbox-decline-penalty').checked;
      applyOfficialPenalty(pen, { declined, enforceSafety: false });
    });

    const safetyBtn = row.querySelector('.btn-enforce-safety');
    if (safetyBtn) {
      safetyBtn.addEventListener('click', () => {
        applyOfficialPenalty(pen, { declined: false, enforceSafety: true });
      });
    }

    list.appendChild(row);
  }
}

function renderQuickPlayerChips() {
  const row = $('quick-player-chips');
  row.innerHTML = '';
  if (familyRoster.length === 0) return;

  for (const p of familyRoster.slice(0, 8)) {
    const label = p.jersey ? `${p.name} #${p.jersey}` : p.name;
    const snaps = Number(game.playerSnaps?.[label]) || 0;
    const mprBadge = snaps >= 6 ? ' ✓6p' : snaps > 0 ? ` [${snaps}/6p]` : '';
    let tdCapBadge = '';
    if (game.levelId === 'bayfl_flag') {
      const halfTds = getWebPlayerHalfTdCount(game, label);
      if (halfTds >= 2) tdCapBadge = ' 🔒2/2 CAP';
      else if (halfTds === 1) tdCapBadge = ' (1/2 TD)';
    }

    const chip = document.createElement('button');
    chip.type = 'button';
    chip.className = `player-chip ${selectedPlayerTag === label ? 'selected' : ''}`;
    chip.textContent = `${label}${tdCapBadge}${mprBadge}`;
    if (tdCapBadge.includes('CAP')) {
      chip.style.borderColor = '#ff5c6c';
    }
    chip.addEventListener('click', () => {
      if (selectedPlayerTag === label) {
        selectedPlayerTag = '';
      } else {
        selectedPlayerTag = label;
        $('input-quick-player').value = '';
        scoringTargetSide = p.defaultSide === 'away' ? 'away' : 'home';
      }
      renderScoringPad();
    });
    row.appendChild(chip);
  }
}

const SKILL_POSITIONS = new Set(['QB', 'RB', 'FB', 'WR', 'TE', 'K', 'PK']);

function renderActiveLoadedTeamRoster() {
  const box = $('active-team-roster-box');
  const activeSideRoster = loadedGameRosters[scoringTargetSide];
  if (!activeSideRoster || !Array.isArray(activeSideRoster.players) || activeSideRoster.players.length === 0) {
    box.classList.add('hidden');
    return;
  }

  box.classList.remove('hidden');
  $('active-roster-title').textContent = `${activeSideRoster.teamName} (${activeSideRoster.divisionLabel}) • ${activeSideRoster.players.length} Players`;

  document.querySelectorAll('[data-roster-unit]').forEach((btn) => {
    btn.classList.toggle('active', btn.dataset.rosterUnit === activeRosterUnitFilter);
  });

  const q = activeRosterSearch.toLowerCase().trim();
  const filtered = activeSideRoster.players.filter((pl) => {
    if (activeRosterUnitFilter === 'skill' && !SKILL_POSITIONS.has(pl.position)) return false;
    if (
      ['Offense', 'Defense', 'Special Teams'].includes(activeRosterUnitFilter) &&
      pl.unit !== activeRosterUnitFilter
    ) {
      return false;
    }
    if (!q) return true;
    return (
      pl.name.toLowerCase().includes(q) ||
      String(pl.jersey).toLowerCase() === q.replace(/^#/, '') ||
      pl.position.toLowerCase().includes(q)
    );
  });

  const chipsWrap = $('active-roster-chips');
  chipsWrap.innerHTML = '';

  if (filtered.length === 0) {
    chipsWrap.innerHTML = `<span class="panel-caption">No matching players—switch filter to "All" or clear search.</span>`;
    return;
  }

  for (const pl of filtered.slice(0, 60)) {
    const tag = pl.jersey ? `${pl.name} #${pl.jersey}` : pl.name;
    const chip = document.createElement('button');
    chip.type = 'button';
    chip.className = `player-chip ${selectedPlayerTag === tag ? 'selected' : ''}`;
    chip.style.display = 'inline-flex';
    chip.style.alignItems = 'center';
    chip.style.gap = '6px';
    const sideHex = scoringTargetSide === 'home' ? game.homeColor : game.awayColor;
    const labelTxt = pl.jersey ? `#${pl.jersey} ${pl.name} (${pl.position})` : `${pl.name} (${pl.position})`;
    chip.innerHTML = pl.headshot
      ? `${buildHeadshotAvatarHtml(pl.name, pl.headshot, sideHex, 22, pl.jersey ? `#${pl.jersey}` : '')}<span>${escapeXml(labelTxt)}</span>`
      : `<span>${escapeXml(labelTxt)}</span>`;
    chip.addEventListener('click', () => {
      if (selectedPlayerTag === tag) {
        selectedPlayerTag = '';
      } else {
        selectedPlayerTag = tag;
        $('input-quick-player').value = '';
      }
      renderScoringPad();
    });
    chipsWrap.appendChild(chip);
  }
}

async function openDirectoryModal() {
  if (isSpectatorReadOnly) return;
  // Default filter intelligently to College D1 or Pro NFL if user is already on that level
  if (directoryTeams.length === 0) {
    if (game.levelId === 'college') directoryDivisionFilter = 'd1_fbs';
    if (game.levelId === 'pro_nfl') directoryDivisionFilter = 'nfl';
  }
  $('modal-directory').classList.remove('hidden');
  renderDirectoryDivisionPills();

  if (directoryTeams.length > 0 || directoryLoading) {
    renderDirectoryTeamsList();
    return;
  }

  directoryLoading = true;
  $('dir-teams-status').textContent = 'Loading 32 NFL & 750+ NCAA D1–D3 football teams...';
  try {
    directoryTeams = await fetchTeamsDirectory();
    renderDirectoryTeamsList();
  } catch {
    $('dir-teams-status').textContent = 'Could not reach live sports directory—check internet connection.';
  } finally {
    directoryLoading = false;
  }
}

function renderDirectoryDivisionPills() {
  document.querySelectorAll('[data-dir-div]').forEach((btn) => {
    btn.classList.toggle('active', btn.dataset.dirDiv === directoryDivisionFilter);
  });
}

function renderDirectoryTeamsList() {
  const listEl = $('dir-teams-list');
  const statusEl = $('dir-teams-status');
  const q = directoryTeamQuery.toLowerCase().trim();

  const matches = directoryTeams.filter((t) => {
    if (directoryDivisionFilter !== 'all' && t.division !== directoryDivisionFilter) return false;
    if (!q) return true;
    return (
      t.displayName.toLowerCase().includes(q) ||
      t.shortName.toLowerCase().includes(q) ||
      t.abbreviation.toLowerCase().includes(q) ||
      t.location.toLowerCase().includes(q)
    );
  });

  statusEl.textContent = `${matches.length} ${matches.length === 1 ? 'program' : 'programs'} found`;
  listEl.innerHTML = '';

  const orgOrder = [
    ['nfl', 'PRO — NATIONAL FOOTBALL LEAGUE (NFL)'],
    ['d1_fbs', 'COLLEGE — NCAA DIVISION I FBS'],
    ['d1_fcs', 'COLLEGE — NCAA DIVISION I FCS'],
    ['d2', 'COLLEGE — NCAA DIVISION II'],
    ['d3', 'COLLEGE — NCAA DIVISION III'],
  ];

  const appendTeamButton = (team) => {
    const btn = document.createElement('button');
    btn.type = 'button';
    const isSel =
      directorySelectedTeam &&
      directorySelectedTeam.id === team.id &&
      directorySelectedTeam.league === team.league;
    btn.className = `dir-team-item ${isSel ? 'selected' : ''}`;
    btn.innerHTML = `
      <div class="dir-team-left">
        ${buildTeamCrestHtml(team.shortName || team.displayName, team.color, team.logo || '', 24)}
        <span class="dir-team-name-txt">${escapeXml(team.displayName)}</span>
      </div>
      <span class="dir-team-div-tag">${escapeXml(team.division === 'nfl' ? 'NFL' : team.division.toUpperCase().replace('_', ' '))}</span>
    `;
    btn.addEventListener('click', () => selectDirectoryTeam(team));
    listEl.appendChild(btn);
  };

  const sliced = matches.slice(0, 260);
  if (directoryDivisionFilter === 'all') {
    for (const [divKey, orgLabel] of orgOrder) {
      const bucket = sliced.filter((t) => t.division === divKey);
      if (bucket.length === 0) continue;
      const hdr = document.createElement('div');
      hdr.className = 'dir-org-group-header';
      hdr.textContent = `${orgLabel} (${bucket.length})`;
      listEl.appendChild(hdr);
      bucket.forEach(appendTeamButton);
    }
  } else {
    const activeOrg = orgOrder.find(([k]) => k === directoryDivisionFilter);
    if (activeOrg && sliced.length > 0) {
      const hdr = document.createElement('div');
      hdr.className = 'dir-org-group-header';
      hdr.textContent = `${activeOrg[1]} (${matches.length})`;
      listEl.appendChild(hdr);
    }
    sliced.forEach(appendTeamButton);
  }
}

async function selectDirectoryTeam(team) {
  directorySelectedTeam = team;
  directoryCheckedIds = new Set();
  directoryPlayerQuery = '';
  $('input-dir-player-search').value = '';
  renderDirectoryTeamsList();

  $('dir-roster-empty').classList.add('hidden');
  $('dir-roster-content').classList.remove('hidden');
  $('dir-selected-swatch').style.backgroundColor = team.color;
  $('dir-selected-team-name').textContent = team.displayName;
  $('dir-selected-team-sub').textContent = `${team.divisionLabel} • Pulling live roster...`;
  $('dir-players-list').innerHTML = `<div class="empty-state">Fetching ${escapeXml(team.displayName)} players...</div>`;
  updateCheckedCountLabel();

  directoryRosterLoading = true;
  try {
    const payload = await fetchTeamRoster(team);
    directoryRosterPlayers = Array.isArray(payload.players) ? payload.players : [];
    directoryRosterSourceNote = payload.sourceNote || 'Active Roster';
    $('dir-selected-team-sub').textContent =
      directoryRosterPlayers.length > 0
        ? `${team.divisionLabel} • ${directoryRosterPlayers.length} players (${directoryRosterSourceNote})`
        : `${team.divisionLabel} • Team colors ready (use paste box below if school roster isn't published yet)`;
    if (directoryRosterPlayers.length === 0) {
      $('dir-paste-details').open = true;
    }
    renderDirectoryPlayersList();
  } catch {
    directoryRosterPlayers = [];
    $('dir-selected-team-sub').textContent = `${team.divisionLabel} • Live roster feed unavailable—paste school table below`;
    $('dir-paste-details').open = true;
    renderDirectoryPlayersList();
  } finally {
    directoryRosterLoading = false;
  }
}

function updateCheckedCountLabel() {
  $('checked-players-count').textContent = String(directoryCheckedIds.size);
}

function renderDirectoryPlayersList() {
  const container = $('dir-players-list');
  container.innerHTML = '';

  if (directoryRosterPlayers.length === 0) {
    container.innerHTML = `<div class="empty-state">No published player list returned for this program yet—you can still load its team name &amp; colors above, or paste lines from the school's athletics roster page below!</div>`;
    return;
  }

  const q = directoryPlayerQuery.toLowerCase().trim();
  const visible = directoryRosterPlayers.filter((pl) => {
    if (!q) return true;
    return (
      pl.name.toLowerCase().includes(q) ||
      String(pl.jersey).toLowerCase() === q.replace(/^#/, '') ||
      pl.position.toLowerCase().includes(q)
    );
  });

  for (const pl of visible) {
    const label = document.createElement('label');
    label.className = 'dir-player-card';
    const checked = directoryCheckedIds.has(pl.id) ? 'checked' : '';
    const hasLiveEspnId = /^[0-9]+$/.test(String(pl.id || ''));
    label.innerHTML = `
      <input type="checkbox" ${checked} />
      <span class="dir-player-num">${pl.jersey ? `#${escapeXml(pl.jersey)}` : '—'}</span>
      <span class="dir-player-name" title="${escapeXml(pl.name)}">${escapeXml(pl.name)}</span>
      <span class="dir-player-pos">${escapeXml(pl.position)}</span>
      ${
        hasLiveEspnId
          ? `<button type="button" class="quad-pin-chip dir-ath-stats-btn" style="padding:2px 7px;font-size:0.65rem;" title="Live ESPN Season Stats &amp; Game Log">Stats</button>`
          : ''
      }
    `;
    const cb = label.querySelector('input');
    cb.addEventListener('change', () => {
      if (cb.checked) directoryCheckedIds.add(pl.id);
      else directoryCheckedIds.delete(pl.id);
      updateCheckedCountLabel();
    });
    label.querySelector('.dir-ath-stats-btn')?.addEventListener('click', (ev) => {
      ev.preventDefault();
      ev.stopPropagation();
      const lg = directorySelectedTeam?.league || 'nfl';
      const abbr = directorySelectedTeam?.abbreviation || '';
      $('modal-directory')?.classList.add('hidden');
      openLiveAthleteDossierModal(
        {
          league: lg,
          athleteId: pl.id,
          name: pl.name,
          teamAbbrev: abbr,
        },
        openOverachieverModal
      );
    });
    container.appendChild(label);
  }
}

function applyDirectoryTeamToGame(side) {
  if (!directorySelectedTeam || isSpectatorReadOnly) return;
  pushUndoSnapshot();
  const t = directorySelectedTeam;
  const cleanName = clampString(t.shortName || t.displayName, 40, side === 'away' ? 'Away' : 'Home');

  if (side === 'away') {
    game.awayName = cleanName;
    game.awayColor = sanitizeHexColor(t.color, '#C44D21');
    game.awayLogoUrl = t.logo || '';
  } else {
    game.homeName = cleanName;
    game.homeColor = sanitizeHexColor(t.color, '#1B5E3A');
    game.homeLogoUrl = t.logo || '';
  }

  // Switch active rulebook automatically to Pro (NFL) or College (NCAA) if game hasn't started scoring yet
  if (game.awayScore === 0 && game.homeScore === 0 && game.plays.length === 0) {
    const targetLevel = t.ruleLevelId === 'pro_nfl' ? 'pro_nfl' : 'college';
    if (game.levelId !== targetLevel) {
      const lvl = getLevelById(targetLevel);
      resetPlayClockToDefault(lvl);
      game.levelId = lvl.id;
      game.levelLabel = lvl.shortName;
      game.totalPeriods = lvl.totalPeriods;
      game.periodMinutes = lvl.periodMinutes;
      game.fieldLength = lvl.fieldLength;
      game.period = 1;
      game.clockSeconds = lvl.periodMinutes * 60;
      game.awayTimeouts = lvl.timeoutsPerHalf;
      game.homeTimeouts = lvl.timeoutsPerHalf;
      game.awayPeriodScores = Array(lvl.totalPeriods).fill(0);
      game.homePeriodScores = Array(lvl.totalPeriods).fill(0);
      spotNewDrive(game.possession, lvl);
    }
  }

  if (game.awayName && game.homeName) {
    game.title = clampString(`${game.awayName} vs ${game.homeName}`, 100, game.title);
  }

  loadedGameRosters[side] = {
    teamName: t.displayName,
    divisionLabel: t.divisionLabel,
    players: [...directoryRosterPlayers],
  };

  scoringTargetSide = side;
  activeRosterUnitFilter = directoryRosterPlayers.some((p) => SKILL_POSITIONS.has(p.position))
    ? 'skill'
    : 'all';
  activeRosterSearch = '';
  $('input-active-roster-filter').value = '';

  $('modal-directory').classList.add('hidden');
  switchActiveView('scoreboard');
  renderAll();
  scheduleCloudAutoSync();
  showAlert(
    `Loaded ${t.displayName} (${directoryRosterPlayers.length} players) onto ${side.toUpperCase()}!`
  );
}

async function saveCheckedDirectoryPlayersToCloud() {
  if (!directorySelectedTeam || directoryRosterLoading) return;
  const chosen = directoryRosterPlayers.filter((p) => directoryCheckedIds.has(p.id));
  if (chosen.length === 0) {
    showAlert('Check at least one player (or tap "Check Skill Players") before saving to your Family Cloud.');
    return;
  }

  try {
    const user = await ensureSignedIn();
    if (!user) return;

    const toSave = chosen.slice(0, 25); // Prevent accidental huge quota burst on Starter Tier
    const teamTag = directorySelectedTeam.abbreviation || directorySelectedTeam.shortName.slice(0, 12);
    const levelId = directorySelectedTeam.ruleLevelId === 'pro_nfl' ? 'pro_nfl' : 'college';

    for (const pl of toSave) {
      const posWithTeam = clampString(`${pl.position} • ${teamTag}`, 30, pl.position || 'ATH');
      try {
        await addDoc(collection(db, 'rosters'), {
          ownerId: user.uid,
          name: clampString(pl.name, 50, 'Player'),
          jersey: clampString(pl.jersey, 6, ''),
          position: posWithTeam,
          defaultSide: scoringTargetSide === 'away' ? 'away' : 'home',
          levelId,
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp(),
        });
      } catch (err) {
        handleFirestoreError(err, OperationType.CREATE, 'rosters');
      }
    }

    directoryCheckedIds.clear();
    updateCheckedCountLabel();
    renderDirectoryPlayersList();
    showAlert(
      `Saved ${toSave.length} ${directorySelectedTeam.shortName} ${toSave.length === 1 ? 'player' : 'players'} to your Family Players list!`
    );
  } catch (err) {
    if (err && String(err.code || '').startsWith('auth/')) return;
    showAlert('Could not save selected players right now.');
  }
}

function renderBoxScoreAndFeed() {
  const lvl = getLevelById(game.levelId);
  // Wave 4 Pillar 3: Live Win-Probability SVG Curve & Division-Aware 4th-Down Analytics Coach
  const wpWrap = $('win-prob-svg-wrap');
  const advBox = $('fourth-down-advice-box');
  const wpCard = $('win-prob-card');
  const wpTitle = $('win-prob-card-title');
  if (wpWrap && advBox) {
    const isFourth = game.down === 4 && game.status !== 'final';
    if (wpCard) {
      wpCard.style.borderColor = isFourth ? '#FCC934' : '';
      wpCard.style.boxShadow = isFourth ? '0 0 0 1.5px rgba(252,201,52,0.55)' : '';
    }
    if (wpTitle) {
      wpTitle.textContent = isFourth
        ? '🧠 4TH-DOWN ANALYTICS COACH & WIN PROB'
        : '📈 Live Win Prob & 4th-Down Coach';
    }
    const wpSeries = computeWebWinProbSeries(game);
    wpWrap.innerHTML = renderWebWinProbSvg(game, wpSeries);
    const windMph = Number(activeSidelineWeather?.windMph || 0);
    const inNrz = !($('no-run-zone-badge')?.classList.contains('hidden'));
    const adv = evaluateWebFourthDownCoach(game, lvl, windMph, inNrz);
    advBox.innerHTML = `
      <div style="padding:8px 11px;border-radius:14px;background:${isFourth ? 'rgba(252,201,52,0.13)' : 'rgba(255,255,255,0.04)'};border:1px solid ${isFourth ? '#FCC934' : 'rgba(255,255,255,0.08)'};font-size:0.81rem;">
        <div style="font-weight:800;color:${isFourth ? '#FCC934' : 'inherit'};">
          ${isFourth ? '★ 4TH DOWN CALL: ' : 'Situational Model: '}${escapeXml(adv.recommendedAction)} (+${adv.edgePct.toFixed(1)}% WP)
        </div>
        <div style="opacity:0.82;margin-top:2px;">${escapeXml(adv.rationale)}</div>
        <div style="font-family:var(--font-mono);font-size:0.75rem;margin-top:4px;opacity:0.9;">
          Go: ${adv.goWinProbPct.toFixed(1)}% WP (${adv.goConversionPct.toFixed(0)}%) • ${escapeXml(adv.puntLabel)}: ${adv.puntWinProbPct.toFixed(1)}% WP${adv.fgAllowed ? ` • FG: ${adv.fgWinProbPct.toFixed(1)}% WP` : ''}
        </div>
      </div>
    `;
  }

  const drives = buildWebDriveChart(game, lvl.defaultStartYard || 20);
  if ($('drive-count-label')) {
    $('drive-count-label').textContent = String(drives.length);
  }
  const dcSvgWrap = $('drive-chart-svg-wrap');
  const dcList = $('drive-chart-list');
  if (dcSvgWrap && dcList) {
    if (drives.length === 0) {
      dcSvgWrap.innerHTML = `<div class="panel-caption">No drives recorded yet.</div>`;
      dcList.innerHTML = '';
    } else {
      dcSvgWrap.innerHTML = renderDriveChartSvgMarkup(game, drives);
      dcList.innerHTML = drives
        .slice(-6)
        .reverse()
        .map(
          (d) => `
          <div style="display:flex;justify-content:space-between;align-items:center;font-size:0.8rem;gap:8px;padding:6px 10px;border-radius:10px;background:rgba(255,255,255,0.05);">
            <span><span style="display:inline-block;width:8px;height:8px;border-radius:99px;background:${escapeXml(d.color)};margin-right:6px;"></span><strong>#${d.driveNumber} ${escapeXml(d.teamName)}</strong> <span style="opacity:0.7;">(${escapeXml(d.startPeriod)} ${escapeXml(d.startTime)})</span></span>
            <span>${d.plays}p • ${d.netYards >= 0 ? `+${d.netYards}` : d.netYards}y • <strong>${escapeXml(d.outcome)}</strong></span>
          </div>`
        )
        .join('');
    }
  }

  const colCount = Math.max(
    game.totalPeriods,
    game.period,
    game.awayPeriodScores.length,
    game.homePeriodScores.length
  );

  let ths = '<th>TEAM</th>';
  for (let i = 0; i < colCount; i += 1) {
    ths += `<th>${getPeriodShortLabel(i + 1, game.totalPeriods)}</th>`;
  }
  ths += '<th>TOT</th>';
  $('boxscore-thead').innerHTML = `<tr>${ths}</tr>`;

  const makeRow = (name, color, logoUrl, scores, total) => {
    const crest = buildTeamCrestHtml(name, color, logoUrl, 22);
    let tds = `<td style="display:flex;align-items:center;gap:7px;">${crest}<span>${escapeXml(name)}</span></td>`;
    for (let i = 0; i < colCount; i += 1) {
      tds += `<td>${scores[i] ?? 0}</td>`;
    }
    tds += `<td class="boxscore-total">${total}</td>`;
    return `<tr>${tds}</tr>`;
  };

  $('boxscore-tbody').innerHTML =
    makeRow(game.awayName, game.awayColor, game.awayLogoUrl || '', game.awayPeriodScores, game.awayScore) +
    makeRow(game.homeName, game.homeColor, game.homeLogoUrl || '', game.homePeriodScores, game.homeScore);

  const perfHost = $('top-performers-strip-host');
  if (perfHost) {
    perfHost.innerHTML = renderTopPerformersStripHtml(game, loadedGameRosters);
  }

  $('play-count-label').textContent = String(game.plays.length);

  const list = $('play-log-list');
  if (game.plays.length === 0) {
    list.innerHTML = `<li class="empty-state">Awaiting opening snap.</li>`;
    return;
  }

  list.innerHTML = '';
  for (const p of game.plays) {
    const li = document.createElement('li');
    li.className = 'play-item';
    const ptsText = p.points > 0 ? ` (+${p.points})` : '';
    const pAccent = p.side === 'home' ? game.homeColor : game.awayColor;
    const pHeadshot = p.player ? resolvePlayerHeadshot(p.player, loadedGameRosters) : '';
    const avatarHtml = p.player
      ? buildHeadshotAvatarHtml(p.player, pHeadshot, pAccent, 28)
      : '';
    const playerHtml = p.player
      ? `<span class="play-player-badge">${escapeXml(p.player)}</span>`
      : '';
    li.innerHTML = `
      <div class="play-item-left" style="display:flex;align-items:center;gap:9px;">
        ${avatarHtml}
        <div style="display:flex;flex-direction:column;">
          <span class="play-meta">${escapeXml(p.periodLabel || '')} • ${escapeXml(p.time || '')}</span>
          <span class="play-headline">${escapeXml(p.teamName || '')}: ${escapeXml(p.label || '')}${ptsText}${playerHtml}</span>
        </div>
      </div>
      <span class="play-running-score">${p.awayScore} – ${p.homeScore}</span>
    `;
    list.appendChild(li);
  }
}

function renderRosterView() {
  $('roster-count-badge').textContent = String(familyRoster.length);
  const container = $('roster-list-container');

  if (!currentUser || familyRoster.length === 0) {
    container.innerHTML = `<div class="empty-state">Tap <strong>+ Add Athlete to Roster</strong> or import any <strong>NFL &amp; NCAA</strong> team above.</div>`;
    return;
  }

  container.innerHTML = '';
  for (const player of familyRoster) {
    const tagLabel = player.jersey ? `${player.name} #${player.jersey}` : player.name;
    const activePts = game.plays
      .filter((pl) => pl.player === tagLabel)
      .reduce((sum, pl) => sum + (Number(pl.points) || 0), 0);
    const activeHighlights = game.plays.filter((pl) => pl.player === tagLabel).length;
    const portraitUrl = getYouthPortraitDataUrl(tagLabel);
    const sideAccent = player.defaultSide === 'away' ? game.awayColor : game.homeColor;

    const card = document.createElement('div');
    card.className = 'photo-athlete-card';
    card.innerHTML = `
      <div style="display:flex;justify-content:space-between;align-items:center;gap:10px;">
        <div style="display:flex;align-items:center;gap:10px;min-width:0;">
          ${buildHeadshotAvatarHtml(player.name, portraitUrl, sideAccent, 46, player.jersey ? `#${player.jersey}` : '')}
          <div style="min-width:0;">
            <span class="photo-hero-kicker">${escapeXml(player.position)} • ${player.defaultSide === 'away' ? 'AWAY' : 'HOME'}</span>
            <h3 style="margin:0;font-family:var(--font-display);font-size:1.45rem;text-transform:uppercase;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">${escapeXml(player.name)}</h3>
          </div>
        </div>
        <span class="photo-jersey-num">${player.jersey ? `#${escapeXml(player.jersey)}` : 'ATH'}</span>
      </div>
      <div style="font-family:var(--font-mono);font-size:0.74rem;opacity:0.86;">${activePts} PTS • ${activeHighlights} PLAYS</div>
      <div style="display:flex;gap:6px;flex-wrap:wrap;">
        <button type="button" class="photo-glass-btn photo-glass-btn--gold btn-open-foil-card">Foil Card</button>
        <button type="button" class="photo-glass-btn btn-open-scout-card">Scout Card</button>
        <button type="button" class="photo-glass-btn btn-set-portrait">Portrait</button>
        <button type="button" class="photo-glass-btn btn-tag-now">Tag</button>
        <button type="button" class="photo-glass-btn btn-remove-player" style="margin-left:auto;">✕</button>
      </div>
    `;

    card.querySelector('.btn-open-foil-card').addEventListener('click', () => {
      openWebTradingCardModal({
        name: player.name,
        jersey: player.jersey,
        position: player.position,
        side: player.defaultSide === 'away' ? 'away' : 'home',
      });
    });

    card.querySelector('.btn-open-scout-card').addEventListener('click', () => {
      openRecruitingScoutModal(
        {
          name: player.name,
          jersey: player.jersey,
          position: player.position,
          side: player.defaultSide === 'away' ? 'away' : 'home',
          headshot: portraitUrl,
        },
        game,
        openOverachieverModal
      );
    });

    card.querySelector('.btn-set-portrait').addEventListener('click', () => {
      promptYouthPortraitPicker(tagLabel, () => renderAll());
    });

    card.querySelector('.btn-tag-now').addEventListener('click', () => {
      selectedPlayerTag = tagLabel;
      scoringTargetSide = player.defaultSide === 'away' ? 'away' : 'home';
      switchActiveView('scoreboard');
      renderScoringPad();
    });

    card.querySelector('.btn-remove-player').addEventListener('click', async () => {
      try {
        await deleteDoc(doc(db, 'rosters', player.id));
      } catch (err) {
        handleFirestoreError(err, OperationType.DELETE, `rosters/${player.id}`);
      }
    });

    container.appendChild(card);
  }
}

function renderSeasonHubCard() {
  const hubEl = $('season-hub-container');
  if (!hubEl) return;
  const { teamStandings, athleteLeaders } = computeWebSeasonRollup(savedGames, game);
  if (teamStandings.length === 0 && athleteLeaders.length === 0) {
    hubEl.innerHTML = '';
    return;
  }

  const standingsRows = teamStandings
    .slice(0, 8)
    .map((t) => {
      const bayflPts = t.wins * 2 + t.ties;
      const diff = t.pf - t.pa;
      return `
        <div style="display:flex;justify-content:space-between;align-items:center;font-size:0.84rem;padding:7px 11px;border-radius:12px;background:rgba(255,255,255,0.05);">
          <strong>${escapeXml(t.teamName)}</strong>
          <span style="font-family:var(--font-mono);font-size:0.78rem;"><strong>${t.wins}-${t.losses}${t.ties ? `-${t.ties}` : ''}</strong> • ${bayflPts} PTS (${diff >= 0 ? `+${diff}` : diff})</span>
        </div>`;
    })
    .join('');

  const leaderRows = athleteLeaders
    .slice(0, 8)
    .map(
      (a) => `
      <div style="display:flex;justify-content:space-between;align-items:center;font-size:0.84rem;padding:7px 11px;border-radius:12px;background:rgba(255,255,255,0.05);">
        <strong>${escapeXml(a.playerTag)}</strong>
        <span style="font-family:var(--font-mono);font-size:0.78rem;"><strong>${a.tds} TD</strong> • ${a.pts} PTS${a.snaps ? ` • ${a.snaps} SNAPS` : ''}</span>
      </div>`
    )
    .join('');

  hubEl.innerHTML = `
    <div class="saved-item-card">
      <div class="saved-card-top">
        <span class="pro-command-kicker" style="margin:0;">STANDINGS • W-L-T &amp; PTS</span>
        <button type="button" id="btn-season-share-active-png" class="inline-action-btn">Score Card PNG</button>
      </div>
      <div style="display:flex;flex-direction:column;gap:6px;margin-top:8px;">${standingsRows}</div>
      ${
        leaderRows
          ? `<div class="pro-command-kicker" style="margin-top:14px;">STAT LEADERS</div>
             <div style="display:flex;flex-direction:column;gap:6px;margin-top:6px;">${leaderRows}</div>`
          : ''
      }
    </div>
  `;
  hubEl.querySelector('#btn-season-share-active-png')?.addEventListener('click', () => {
    exportWebBroadcastScoreCardPng(game, getLevelById(game.levelId));
  });
}

function renderSavedGamesView() {
  $('games-count-badge').textContent = String(savedGames.length);
  renderSeasonHubCard();
  const container = $('saved-games-container');

  if (!currentUser || savedGames.length === 0) {
    container.innerHTML = `<div class="empty-state">Tap <strong>Save</strong> on the Scoreboard to archive matchups.</div>`;
    return;
  }

  container.innerHTML = '';
  for (const g of savedGames) {
    const statusText =
      g.status === 'final' ? 'FINAL' : g.status === 'halftime' ? 'HALFTIME' : `P${g.period} LIVE`;
    const card = document.createElement('div');
    card.className = 'photo-matchup-card';
    card.innerHTML = `
      <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;">
        <span class="photo-hero-kicker" style="margin:0;">${escapeXml(g.levelLabel || '')}</span>
        <span class="sync-chip ${g.status === 'final' ? 'unsaved' : 'synced'}">${statusText}</span>
      </div>
      <div style="font-family:var(--font-display);font-size:1.75rem;font-weight:800;letter-spacing:0.02em;text-transform:uppercase;">
        ${escapeXml(g.awayName)} ${g.awayScore} <span style="opacity:0.55;">—</span> ${g.homeScore} ${escapeXml(g.homeName)}
      </div>
      <div style="display:flex;gap:6px;flex-wrap:wrap;">
        <button type="button" class="photo-glass-btn photo-glass-btn--gold btn-open-game">Open</button>
        <button type="button" class="photo-glass-btn btn-export-saved-png">PNG Card</button>
        <button type="button" class="photo-glass-btn btn-delete-game" style="margin-left:auto;">✕</button>
      </div>
    `;

    card.querySelector('.btn-open-game').addEventListener('click', () => {
      if (unsubSharedGame) {
        unsubSharedGame();
        unsubSharedGame = null;
      }
      hydrateGameFromDoc(g.id, g, false);
      switchActiveView('scoreboard');
    });

    card.querySelector('.btn-export-saved-png').addEventListener('click', () => {
      let parsedPlays = [];
      try {
        parsedPlays = Array.isArray(g.plays) ? g.plays : JSON.parse(g.playsJson || '[]');
      } catch {
        parsedPlays = [];
      }
      exportWebBroadcastScoreCardPng(
        { ...g, plays: parsedPlays },
        { shortName: g.levelLabel || getLevelById(g.levelId).shortName }
      );
    });

    card.querySelector('.btn-delete-game').addEventListener('click', async () => {
      try {
        await deleteDoc(doc(db, 'games', g.id));
        if (game.cloudId === g.id) {
          game.cloudId = null;
          renderSyncStatus();
        }
      } catch (err) {
        handleFirestoreError(err, OperationType.DELETE, `games/${g.id}`);
      }
    });

    container.appendChild(card);
  }
}

function renderRulesGuide() {
  const grid = $('rules-guide-grid');
  grid.innerHTML = '';
  grid.classList.add('is-sectioned');
  const rulePhotos = [
    '/images/td-pylon.jpg',
    '/images/helmet-turf.jpg',
    '/images/fg-uprights.jpg',
    '/images/football-macro.jpg',
    '/images/stadium-aerial.jpg',
    '/images/stadium-hero.jpg',
  ];

  const orgGroups = getFootballOrganizationGroups();
  const filterStrip = document.createElement('div');
  filterStrip.className = 'org-filter-strip';
  const allBtn = document.createElement('button');
  allBtn.type = 'button';
  allBtn.className = `org-filter-chip ${activeRulesAtlasOrgFilter === 'all' ? 'active' : ''}`;
  allBtn.textContent = `All Organizations (${FOOTBALL_LEVELS.length})`;
  allBtn.addEventListener('click', () => {
    activeRulesAtlasOrgFilter = 'all';
    renderRulesGuide();
  });
  filterStrip.appendChild(allBtn);

  for (const grp of orgGroups) {
    const chip = document.createElement('button');
    chip.type = 'button';
    chip.className = `org-filter-chip ${activeRulesAtlasOrgFilter === grp.id ? 'active' : ''}`;
    chip.textContent = `${grp.shortLabel} (${grp.levels.length})`;
    chip.addEventListener('click', () => {
      activeRulesAtlasOrgFilter = grp.id;
      renderRulesGuide();
    });
    filterStrip.appendChild(chip);
  }
  grid.appendChild(filterStrip);

  let photoIdx = 0;
  for (const grp of orgGroups) {
    if (activeRulesAtlasOrgFilter !== 'all' && activeRulesAtlasOrgFilter !== grp.id) continue;
    const sec = document.createElement('section');
    sec.className = 'org-section-card';
    sec.style.setProperty('--org-accent', grp.accent);
    sec.innerHTML = `
      <div class="org-section-head">
        <div>
          <h3 class="org-section-title">${escapeXml(grp.title)}</h3>
          <p class="org-section-sub">${escapeXml(grp.subtitle)}</p>
        </div>
        <span class="org-section-badge">${grp.levels.length} ${grp.levels.length === 1 ? 'Rulebook' : 'Divisions'}</span>
      </div>
      <div class="org-rules-inner-grid"></div>
    `;
    const innerGrid = sec.querySelector('.org-rules-inner-grid');

    for (const rawLvl of grp.levels) {
      const lvl = getLevelById(rawLvl.id);
      const isActive = lvl.id === game.levelId;
      const photoUrl = lvl.id.includes('flag')
        ? '/images/td-pylon.jpg'
        : lvl.id.startsWith('bayfl_')
          ? '/images/helmet-turf.jpg'
          : lvl.id === 'pro_nfl' || lvl.id === 'college'
            ? '/images/stadium-hero.jpg'
            : rulePhotos[photoIdx % rulePhotos.length];
      photoIdx += 1;

      const card = document.createElement('article');
      card.className = `rule-guide-card ${isActive ? 'highlighted' : ''}`;
      const pcLabel = lvl.playClockPresets?.[0]?.label || '40s';
      const tags = (lvl.familyNotes || [])
        .slice(0, 2)
        .map((n) => `<span class="rule-tag-pill">${escapeXml(n.split('—')[0].split('.')[0].slice(0, 38))}</span>`)
        .join('');
      card.innerHTML = `
        <div class="rule-photo-banner" style="background-image:url('${photoUrl}');">
          <h3 class="rule-guide-title" style="margin:0;color:#fff;font-family:var(--font-display);font-size:1.35rem;text-transform:uppercase;">${escapeXml(lvl.fullName)}</h3>
          ${
            isActive
              ? `<span class="sync-chip synced">ACTIVE</span>`
              : `<button type="button" class="photo-glass-btn photo-glass-btn--gold btn-activate-rulebook" style="padding:0.3rem 0.75rem;font-size:0.74rem;">Activate</button>`
          }
        </div>
        <div class="rule-spec-metrics">
          <div class="rule-metric-box">
            <span class="rule-metric-val">${lvl.totalPeriods}×${lvl.periodMinutes}m</span>
            <span class="rule-metric-lbl">${escapeXml(lvl.periodType)}s</span>
          </div>
          <div class="rule-metric-box">
            <span class="rule-metric-val">${lvl.fieldLength}y</span>
            <span class="rule-metric-lbl">TURF</span>
          </div>
          <div class="rule-metric-box">
            <span class="rule-metric-val">${escapeXml(pcLabel.split(' ')[0])}</span>
            <span class="rule-metric-lbl">CLOCK</span>
          </div>
          <div class="rule-metric-box">
            <span class="rule-metric-val">${(lvl.penalties || []).length}</span>
            <span class="rule-metric-lbl">FOULS</span>
          </div>
        </div>
        <div class="rule-tag-pills">${tags}</div>
      `;
      card.querySelector('.btn-activate-rulebook')?.addEventListener('click', () => {
        if (!isSpectatorReadOnly) {
          applyLevelRuleset(lvl.id);
          switchActiveView('scoreboard');
        }
      });
      innerGrid.appendChild(card);
    }
    grid.appendChild(sec);
  }
}

function renderAuthArea() {
  const area = $('auth-area');
  if (!currentUser) {
    area.innerHTML = `<button id="btn-google-signin" type="button" class="signin-btn">Sign in with Google</button>`;
    $('btn-google-signin').addEventListener('click', async () => {
      try {
        await ensureSignedIn();
      } catch {
        // Fallback handled in signInWithGooglePopup
      }
    });
    return;
  }

  const label = currentUser.displayName || currentUser.email || 'Signed In';
  area.innerHTML = `
    <div class="user-chip">
      <span>${escapeXml(label.split(' ')[0])}</span>
      <button id="btn-signout" type="button" class="signout-link">Sign out</button>
    </div>
  `;
  $('btn-signout').addEventListener('click', async () => {
    await signOutUser();
  });
}

function renderOpponentScoutBanner() {
  const banner = $('opponent-scout-banner');
  if (!banner) return;
  const hits = getMatchingOpponentScoutNotes(game.awayName, game.homeName);
  if (hits.length === 0) {
    banner.classList.add('hidden');
    return;
  }
  banner.classList.remove('hidden');
  const first = hits[0];
  const titleEl = $('opponent-scout-banner-title');
  const subEl = $('opponent-scout-banner-sub');
  if (titleEl) {
    titleEl.textContent = `SCOUTING ALERT (${hits.length} ${hits.length === 1 ? 'NOTE' : 'NOTES'}):`;
  }
  if (subEl) {
    subEl.textContent = `${first.opponent}${first.situation ? ` [${first.situation}]` : ''} — ${first.note}`;
  }
}

function openWave28SwipeSpotter() {
  if (isSpectatorReadOnly) return;
  openSwipeFieldSpotterModal(game, openOverachieverModal, {
    onApplyBallSpot: (yard, resetFirst) => {
      pushUndoSnapshot();
      const lvl = getLevelById(game.levelId);
      game.ballOn = yard;
      if (resetFirst) {
        game.down = 1;
        game.yardsToGo = computeDefaultYardsToGo(lvl, game.ballOn, game.possession);
      }
      resetPlayClockToDefault(lvl);
      closeOverachieverModal();
      saveLocalState();
      renderAll();
      scheduleCloudAutoSync();
      showAlert('Ball spot updated!');
    },
  });
}

function openWave28DriveSpotter() {
  if (isSpectatorReadOnly) return;
  openDriveStartAndTurnoverModal(game, openOverachieverModal, {
    onApplyDriveTurnover: (nextSide, newBallOn, playLabel) => {
      pushUndoSnapshot();
      const lvl = getLevelById(game.levelId);
      game.possession = nextSide;
      scoringTargetSide = nextSide;
      game.ballOn = Math.min(game.fieldLength - 1, Math.max(1, newBallOn));
      game.down = 1;
      game.yardsToGo = computeDefaultYardsToGo(lvl, game.ballOn, nextSide);
      resetPlayClockToDefault(lvl);
      recordPlay({
        side: nextSide,
        points: 0,
        label: playLabel,
        isTD: false,
      });
      closeOverachieverModal();
      saveLocalState();
      renderAll();
      scheduleCloudAutoSync();
    },
  });
}

function openWave28TransitionChecklist() {
  if (isSpectatorReadOnly) return;
  const lvl = getLevelById(game.levelId);
  openQuarterHalftimeTransitionModal(game, lvl, familyRoster, openOverachieverModal, {
    onApplyPeriodTransition: ({ nextPeriod, isHalftime, secondHalfRec, resetTimeoutsTo }) => {
      pushUndoSnapshot();
      stopClock();
      stopPlayClock();
      game.period = nextPeriod;
      while (game.awayPeriodScores.length < nextPeriod) game.awayPeriodScores.push(0);
      while (game.homePeriodScores.length < nextPeriod) game.homePeriodScores.push(0);
      game.clockSeconds = (Number(game.periodMinutes) || lvl.periodMinutes || 12) * 60;
      if (isHalftime) {
        game.awayTimeouts = resetTimeoutsTo;
        game.homeTimeouts = resetTimeoutsTo;
        game.possession = secondHalfRec;
        scoringTargetSide = secondHalfRec;
        const startOwn = game.fieldLength <= 60 ? 5 : 25;
        game.ballOn = secondHalfRec === 'away' ? startOwn : game.fieldLength - startOwn;
        game.down = 1;
        game.yardsToGo = computeDefaultYardsToGo(lvl, game.ballOn, secondHalfRec);
      } else {
        // Swap defended goals across quarter change while keeping relative yard position
        game.ballOn = Math.min(game.fieldLength - 1, Math.max(1, game.fieldLength - game.ballOn));
      }
      resetPlayClockToDefault(lvl);
      playToneSequence('whistle');
      closeOverachieverModal();
      saveLocalState();
      renderAll();
      scheduleCloudAutoSync();
      showAlert(
        isHalftime
          ? `2nd Half ready — Timeouts reset to ${resetTimeoutsTo}!`
          : `Advanced to Period ${nextPeriod}!`
      );
    },
  });
}

function openWave28ShortcutsCustomizer() {
  openFastBreakShortcutsCustomizerModal(game, openOverachieverModal, {
    onSaved: (shouldClose) => {
      renderWave28FastBreakDeck();
      if (shouldClose) {
        closeOverachieverModal();
        showAlert('Saved Fast-Break Shortcuts!');
      }
    },
  });
}

function triggerWave28Shortcut(shortcutId) {
  if (isSpectatorReadOnly) return;
  const lvl = getLevelById(game.levelId);
  const defSide = game.possession === 'away' ? 'home' : 'away';
  switch (shortcutId) {
    case 'first_down':
      pushUndoSnapshot();
      game.down = 1;
      game.yardsToGo = computeDefaultYardsToGo(lvl, game.ballOn, game.possession);
      resetPlayClockToDefault(lvl);
      saveLocalState();
      renderAll();
      scheduleCloudAutoSync();
      break;
    case 'sack_5':
      adjustBallYards(-5, false, 'Sack (−5 yds)');
      break;
    case 'inc_pass':
      $('btn-qp-incomplete')?.click();
      break;
    case 'turnover_here':
      pushUndoSnapshot();
      game.possession = defSide;
      scoringTargetSide = defSide;
      game.down = 1;
      game.yardsToGo = computeDefaultYardsToGo(lvl, game.ballOn, defSide);
      resetPlayClockToDefault(lvl);
      saveLocalState();
      renderAll();
      scheduleCloudAutoSync();
      break;
    case 'timeout_poss':
      pushUndoSnapshot();
      stopClock();
      if (game.possession === 'away' && game.awayTimeouts > 0) game.awayTimeouts -= 1;
      else if (game.possession === 'home' && game.homeTimeouts > 0) game.homeTimeouts -= 1;
      recordPlay({
        side: game.possession,
        points: 0,
        label: 'Charged Timeout',
        isTD: false,
      });
      break;
    case 'flag_pull':
      adjustBallYards(3, false, 'Flag Pull (+3 yds)');
      break;
    case 'flag_7s_sack':
      adjustBallYards(0, false, '7.0s Flag Pass Clock Expired');
      break;
    case 'seven_stop_2':
      recordPlay({ side: defSide, points: 2, label: '7v7 Defensive Stop (+2)', isTD: false });
      break;
    case 'seven_int_3':
      recordPlay({ side: defSide, points: 3, label: '7v7 Interception (+3)', isTD: false });
      break;
    case 'seven_sack_2':
      recordPlay({ side: defSide, points: 2, label: '7v7 4.0s Coverage Sack (+2)', isTD: false });
      break;
    case 'drive_spotter':
      openWave28DriveSpotter();
      break;
    case 'qtr_check':
      openWave28TransitionChecklist();
      break;
    default:
      break;
  }
}

function handleWave28QuickFix(act) {
  if (isSpectatorReadOnly) return;
  const lvl = getLevelById(game.levelId);
  if (act === 'qtr_check') {
    openWave28TransitionChecklist();
    return;
  }
  pushUndoSnapshot();
  const dir = game.possession === 'home' ? -1 : 1;
  const pIdx = Math.max(0, (Number(game.period) || 1) - 1);
  while (game.awayPeriodScores.length <= pIdx) game.awayPeriodScores.push(0);
  while (game.homePeriodScores.length <= pIdx) game.homePeriodScores.push(0);

  if (act === 'yd_minus1') {
    game.ballOn = Math.min(game.fieldLength - 1, Math.max(1, game.ballOn - dir));
    game.yardsToGo = Math.min(game.fieldLength, Math.max(1, game.yardsToGo + 1));
  } else if (act === 'yd_plus1') {
    game.ballOn = Math.min(game.fieldLength - 1, Math.max(1, game.ballOn + dir));
    game.yardsToGo = Math.max(1, game.yardsToGo - 1);
  } else if (act === 'flip_poss') {
    game.possession = game.possession === 'away' ? 'home' : 'away';
    scoringTargetSide = game.possession;
    game.down = 1;
    game.yardsToGo = computeDefaultYardsToGo(lvl, game.ballOn, game.possession);
  } else if (act === 'clk_minus15') {
    game.clockSeconds = Math.max(0, (Number(game.clockSeconds) || 0) - 15);
  } else if (act === 'clk_plus15') {
    game.clockSeconds = Math.min(3600, (Number(game.clockSeconds) || 0) + 15);
  } else if (act === 'away_minus1' && game.awayScore > 0) {
    game.awayScore -= 1;
    game.awayPeriodScores[pIdx] = Math.max(0, (game.awayPeriodScores[pIdx] || 0) - 1);
  } else if (act === 'away_plus1') {
    game.awayScore += 1;
    game.awayPeriodScores[pIdx] = (game.awayPeriodScores[pIdx] || 0) + 1;
  } else if (act === 'home_minus1' && game.homeScore > 0) {
    game.homeScore -= 1;
    game.homePeriodScores[pIdx] = Math.max(0, (game.homePeriodScores[pIdx] || 0) - 1);
  } else if (act === 'home_plus1') {
    game.homeScore += 1;
    game.homePeriodScores[pIdx] = (game.homePeriodScores[pIdx] || 0) + 1;
  }
  saveLocalState();
  renderAll();
  scheduleCloudAutoSync();
}

function renderWave28FastBreakDeck() {
  renderFastBreakScoreboardDeck(
    $('fastbreak-scoreboard-deck-host'),
    $('turf-spot-controls-host'),
    game,
    getLevelById(game.levelId),
    {
      onRerender: () => renderWave28FastBreakDeck(),
      onNotify: (msg) => showAlert(msg),
      onOpenDriveSpotter: openWave28DriveSpotter,
      onOpenTransitionChecklist: openWave28TransitionChecklist,
      onOpenShortcutsCustomizer: openWave28ShortcutsCustomizer,
      onTriggerShortcut: triggerWave28Shortcut,
      onQuickFixAction: handleWave28QuickFix,
    }
  );
}

function renderAll() {
  renderLevelPills();
  renderSyncStatus();
  renderScorebug();
  renderWave28FastBreakDeck();
  renderOpponentScoutBanner();
  renderOvertimeEngineBanner();
  renderPatPrompt();
  renderScoringPad();
  renderGridironSvg();
  renderBoxScoreAndFeed();
  renderRosterView();
  renderSavedGamesView();
  renderRulesGuide();
  syncWebJumbotronOverlay();
  scheduleWebWatchSyncPush();
  scheduleWebCrewCoOpPush();
}

// --- View Switching ---
function switchActiveView(viewName) {
  activeViewName = viewName;
  for (const name of ['scoreboard', 'live', 'roster', 'games', 'rules']) {
    $(`view-${name}`)?.classList.toggle('hidden', name !== viewName);
    $(`tab-btn-${name}`)?.classList.toggle('active', name === viewName);
  }
  updateAndroid18LivePill();
}

// --- Copy Family Box Score Text ---
async function copyFamilyBoxScoreText() {
  const statusStr = getPeriodFullLabel(game.period, game.totalPeriods, game.status);
  const lines = [
    `🏈 ${game.title} (${getLevelById(game.levelId).shortName} — ${statusStr})`,
    `${game.awayName}: ${game.awayScore}  |  ${game.homeName}: ${game.homeScore}`,
    `${game.awayName} by Period: ${game.awayPeriodScores.join('-')}`,
    `${game.homeName} by Period: ${game.homePeriodScores.join('-')}`,
  ];
  if (game.plays.length > 0) {
    lines.push(
      ...game.plays.slice(0, 8).map((pl) => {
        const who = pl.player ? ` (${pl.player})` : '';
        const pts = pl.points > 0 ? ` +${pl.points}` : '';
        return `• ${pl.periodLabel} ${pl.time} — ${pl.teamName}: ${pl.label}${pts}${who} (${pl.awayScore}-${pl.homeScore})`;
      })
    );
  }
  const text = lines.join('\n');

  try {
    await navigator.clipboard.writeText(text);
    showAlert('Copied family box-score recap to clipboard—ready to paste into your family group chat!');
  } catch {
    showAlert(text);
  }
}

// --- Attach Shared Game Live Listener ---
function subscribeToSharedFamilyGame(gameId, user) {
  if (unsubSharedGame) {
    unsubSharedGame();
    unsubSharedGame = null;
  }
  unsubSharedGame = onSnapshot(
    doc(db, 'games', gameId),
    (snap) => {
      if (!snap.exists()) {
        showAlert('That shared game link was not found or was removed by the scorekeeper.');
        return;
      }
      const data = snap.data();
      const readOnly = data.ownerId !== user.uid;
      hydrateGameFromDoc(snap.id, data, readOnly);
    },
    (err) => {
      showAlert('You do not have permission to view that game—ask the scorekeeper to enable Family Live Sharing.');
      try {
        handleFirestoreError(err, OperationType.GET, `games/${gameId}`);
      } catch {
        // Logged structured FirestoreErrorInfo
      }
    }
  );
}

// --- Event Listeners Wiring ---
function initEventListeners() {
  const rosterLvlSelect = $('roster-level');
  rosterLvlSelect.innerHTML = '';
  for (const grp of getFootballOrganizationGroups()) {
    const og = document.createElement('optgroup');
    og.label = grp.title;
    for (const lvl of grp.levels) {
      const opt = document.createElement('option');
      opt.value = lvl.id;
      opt.textContent = lvl.shortName;
      og.appendChild(opt);
    }
    rosterLvlSelect.appendChild(og);
  }

  document.querySelectorAll('.view-tab').forEach((btn) => {
    btn.addEventListener('click', () => switchActiveView(btn.dataset.view));
  });

  const SOUND_ON_SVG = `<svg class="m3-icon" viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><polygon points="11 5 6 9 2 9 2 15 6 15 11 19 11 5" /><path d="M15.54 8.46a5 5 0 0 1 0 7.07M19.07 4.93a10 10 0 0 1 0 14.14" /></svg>`;
  const SOUND_OFF_SVG = `<svg class="m3-icon" viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><polygon points="11 5 6 9 2 9 2 15 6 15 11 19 11 5" /><line x1="23" y1="9" x2="17" y2="15" /><line x1="17" y1="9" x2="23" y2="15" /></svg>`;

  $('btn-sound-toggle').addEventListener('click', () => {
    soundEnabled = !soundEnabled;
    $('btn-sound-toggle').setAttribute('aria-pressed', String(soundEnabled));
    $('btn-sound-toggle').classList.toggle('is-active', soundEnabled);
    $('sound-icon').innerHTML = soundEnabled ? SOUND_ON_SVG : SOUND_OFF_SVG;
  });

  const applyThemeState = (mode) => {
    const isNight = mode !== 'daylight';
    document.documentElement.setAttribute('data-theme', isNight ? 'night' : 'daylight');
    if ($('theme-label')) {
      $('theme-label').textContent = isNight ? 'Daylight' : 'Night';
    }
    $('btn-theme-toggle').classList.toggle('is-active', isNight);
    const metaTheme = document.getElementById('meta-theme-color');
    if (metaTheme) {
      metaTheme.setAttribute('content', isNight ? '#0A0E14' : '#F5F8F3');
    }
    applyHighlightedTeamPalette();
  };

  try {
    const savedTheme = localStorage.getItem('sideline_pro_theme_v42');
    if (savedTheme === 'daylight' || savedTheme === 'night') {
      applyThemeState(savedTheme);
    } else {
      applyThemeState('night');
    }
  } catch {
    applyThemeState('night');
  }

  $('btn-theme-toggle').addEventListener('click', () => {
    const isNight = document.documentElement.getAttribute('data-theme') === 'night';
    const next = isNight ? 'daylight' : 'night';
    applyThemeState(next);
    try {
      localStorage.setItem('sideline_pro_theme_v42', next);
    } catch {
      // Ignore storage restriction
    }
  });

  // Collapsible 19-Rulebook Picker Drawer
  $('btn-toggle-level-drawer')?.addEventListener('click', () => {
    const pills = $('level-pills');
    const toggleBtn = $('btn-toggle-level-drawer');
    if (!pills || !toggleBtn) return;
    const isCollapsed = pills.classList.toggle('is-collapsed');
    toggleBtn.setAttribute('aria-expanded', String(!isCollapsed));
    const caret = toggleBtn.querySelector('.pro-caret');
    if (caret) caret.textContent = isCollapsed ? '▾' : '▴';
  });

  // 4-Tab Broadcast Telemetry Switcher (Box Score | Plays | Win AI | Drives)
  document.querySelectorAll('.telemetry-tab-btn').forEach((tabBtn) => {
    tabBtn.addEventListener('click', () => {
      const target = tabBtn.getAttribute('data-telemetry-tab') || 'box';
      document.querySelectorAll('.telemetry-tab-btn').forEach((b) => {
        b.classList.toggle('active', b === tabBtn);
      });
      $('telemetry-pane-box')?.classList.toggle('hidden', target !== 'box');
      $('telemetry-pane-plays')?.classList.toggle('hidden', target !== 'plays');
      $('win-prob-card')?.classList.toggle('hidden', target !== 'win');
      $('drive-chart-card')?.classList.toggle('hidden', target !== 'drives');
    });
  });

  $('btn-games-open-bracket-card')?.addEventListener('click', () => {
    $('btn-open-bracket')?.click();
  });

  // Categorized Sideline Toolbox Bottom Sheet
  $('btn-open-toolbox')?.addEventListener('click', () => {
    $('modal-toolbox')?.classList.remove('hidden');
  });
  $('btn-close-toolbox')?.addEventListener('click', () => {
    $('modal-toolbox')?.classList.add('hidden');
  });
  $('modal-toolbox')?.addEventListener('click', (e) => {
    const actionBtn = e.target.closest('.pro-command-grid button, .toolbox-actions-grid button, #btn-toolbox-jumbotron');
    if (actionBtn && actionBtn.id !== 'btn-autopilot-toggle') {
      $('modal-toolbox')?.classList.add('hidden');
    }
  });

  document.addEventListener('click', (e) => {
    document.querySelectorAll('details.broadcast-more-menu[open]').forEach((menuEl) => {
      if (!menuEl.contains(e.target)) {
        menuEl.removeAttribute('open');
      } else if (e.target.closest('button') && !e.target.closest('#btn-sound-toggle, #btn-wakelock-toggle, #btn-theme-toggle, #btn-v10-split-toggle')) {
        menuEl.removeAttribute('open');
      }
    });
  });

  // Android 18 Live Updates Status Capsule (tap to return to top of Live Scoreboard)
  $('a18-live-pill')?.addEventListener('click', () => {
    switchActiveView('scoreboard');
    window.scrollTo({ top: 0, behavior: 'smooth' });
  });

  const scorebugEl = document.querySelector('.scorebug');
  if (scorebugEl && 'IntersectionObserver' in window) {
    const bugObserver = new IntersectionObserver(
      (entries) => {
        for (const entry of entries) {
          scorebugOffscreen = !entry.isIntersecting;
          updateAndroid18LivePill();
        }
      },
      { threshold: 0.15 }
    );
    bugObserver.observe(scorebugEl);
  }

  // Android 18 Frosted Bottom-Sheet Scrim Tap, Escape & Thumb Swipe-to-Dismiss
  document.querySelectorAll('.modal-backdrop').forEach((backdrop) => {
    backdrop.addEventListener('click', (e) => {
      if (e.target === backdrop) {
        backdrop.classList.add('hidden');
      }
    });

    const card = backdrop.querySelector('.modal-card');
    const handle = backdrop.querySelector('.sheet-handle');
    if (card && handle) {
      let dragStartY = null;
      let dragDeltaY = 0;

      handle.addEventListener('pointerdown', (e) => {
        dragStartY = e.clientY;
        dragDeltaY = 0;
        card.style.transition = 'none';
        try {
          handle.setPointerCapture(e.pointerId);
        } catch {
          // Ignore pointer capture unsupported
        }
      });

      handle.addEventListener('pointermove', (e) => {
        if (dragStartY === null) return;
        dragDeltaY = Math.max(0, e.clientY - dragStartY);
        card.style.transform = `translateY(${dragDeltaY}px)`;
      });

      const finishSheetDrag = () => {
        if (dragStartY === null) return;
        dragStartY = null;
        card.style.transition = 'transform 0.28s cubic-bezier(0.34, 1.56, 0.64, 1)';
        if (dragDeltaY > 88) {
          backdrop.classList.add('hidden');
        }
        card.style.transform = '';
        setTimeout(() => {
          card.style.transition = '';
        }, 300);
      };

      handle.addEventListener('pointerup', finishSheetDrag);
      handle.addEventListener('pointercancel', finishSheetDrag);
    }
  });

  document.addEventListener('keydown', (e) => {
    if (e.key === 'Escape') {
      document.querySelectorAll('.modal-backdrop:not(.hidden)').forEach((backdrop) => {
        backdrop.classList.add('hidden');
      });
    }
  });

  $('btn-dismiss-alert').addEventListener('click', hideAlert);

  $('input-game-title').addEventListener('change', (e) => {
    if (isSpectatorReadOnly) return;
    game.title = clampString(e.target.value, 100, 'Family Football Game');
    scheduleCloudAutoSync();
  });

  $('btn-save-cloud').addEventListener('click', () => saveGameToCloud(true));
  $('btn-copy-recap').addEventListener('click', copyFamilyBoxScoreText);

  $('btn-new-game').addEventListener('click', () => {
    if (unsubSharedGame) {
      unsubSharedGame();
      unsubSharedGame = null;
    }
    stopClock();
    stopPlayClock();
    isSpectatorReadOnly = false;
    game = createFreshGameState(game.levelId);
    resetPlayClockToDefault(getLevelById(game.levelId));
    otAwayPossessed = false;
    otHomePossessed = false;
    loadedGameRosters = { away: null, home: null };
    undoStack = [];
    pendingPatSide = null;
    if (window.location.search.includes('game=')) {
      window.history.replaceState({}, '', '/');
    }
    renderAll();
  });

  $('btn-exit-spectator').addEventListener('click', () => {
    $('btn-new-game').click();
  });

  $('btn-poss-away').addEventListener('click', () => {
    if (isSpectatorReadOnly) return;
    pushUndoSnapshot();
    game.possession = 'away';
    scoringTargetSide = 'away';
    game.down = 1;
    game.yardsToGo = computeDefaultYardsToGo(getLevelById(game.levelId), game.ballOn, 'away');
    renderAll();
    scheduleCloudAutoSync();
  });

  $('btn-poss-home').addEventListener('click', () => {
    if (isSpectatorReadOnly) return;
    pushUndoSnapshot();
    game.possession = 'home';
    scoringTargetSide = 'home';
    game.down = 1;
    game.yardsToGo = computeDefaultYardsToGo(getLevelById(game.levelId), game.ballOn, 'home');
    renderAll();
    scheduleCloudAutoSync();
  });

  $('btn-use-to-away').addEventListener('click', () => {
    if (isSpectatorReadOnly) return;
    pushUndoSnapshot();
    const maxTo = getLevelById(game.levelId).timeoutsPerHalf;
    game.awayTimeouts = game.awayTimeouts > 0 ? game.awayTimeouts - 1 : maxTo;
    stopClock();
    stopPlayClock();
    playToneSequence('whistle');
    renderAll();
    scheduleCloudAutoSync();
  });

  $('btn-use-to-home').addEventListener('click', () => {
    if (isSpectatorReadOnly) return;
    pushUndoSnapshot();
    const maxTo = getLevelById(game.levelId).timeoutsPerHalf;
    game.homeTimeouts = game.homeTimeouts > 0 ? game.homeTimeouts - 1 : maxTo;
    stopClock();
    stopPlayClock();
    playToneSequence('whistle');
    renderAll();
    scheduleCloudAutoSync();
  });

  $('btn-clock-toggle').addEventListener('click', toggleClock);

  $('btn-clock-minus').addEventListener('click', () => {
    if (isSpectatorReadOnly) return;
    game.clockSeconds = Math.max(0, game.clockSeconds - 15);
    renderClockState();
    scheduleCloudAutoSync();
  });

  $('btn-clock-plus').addEventListener('click', () => {
    if (isSpectatorReadOnly) return;
    game.clockSeconds = Math.min(1800, game.clockSeconds + 15);
    renderClockState();
    scheduleCloudAutoSync();
  });

  $('btn-prev-period').addEventListener('click', () => {
    if (isSpectatorReadOnly || game.period <= 1) return;
    pushUndoSnapshot();
    stopClock();
    game.period -= 1;
    game.status = 'live';
    renderAll();
    scheduleCloudAutoSync();
  });

  $('btn-next-period').addEventListener('click', () => {
    if (isSpectatorReadOnly || game.period >= 8) return;
    const lvl = getLevelById(game.levelId);
    // If regulation just ended, route directly into the official Overtime Engine!
    if (game.period >= game.totalPeriods) {
      startOrAdvanceOvertime();
      return;
    }
    pushUndoSnapshot();
    stopClock();
    game.period += 1;
    game.status = 'live';
    ensurePeriodIndexExists(game.period - 1);
    game.clockSeconds = game.periodMinutes * 60;
    if (
      (game.totalPeriods === 4 && game.period === 3) ||
      (game.totalPeriods === 2 && game.period === 2)
    ) {
      game.awayTimeouts = lvl.timeoutsPerHalf;
      game.homeTimeouts = lvl.timeoutsPerHalf;
    }
    playToneSequence('whistle');
    renderAll();
    scheduleCloudAutoSync();
  });

  $('btn-start-ot').addEventListener('click', startOrAdvanceOvertime);
  $('btn-ot-spot-away').addEventListener('click', () => spotOvertimePossession('away'));
  $('btn-ot-spot-home').addEventListener('click', () => spotOvertimePossession('home'));
  $('btn-ot-next-round').addEventListener('click', startOrAdvanceOvertime);

  $('btn-toggle-halftime').addEventListener('click', () => {
    if (isSpectatorReadOnly) return;
    pushUndoSnapshot();
    stopClock();
    game.status = game.status === 'halftime' ? 'live' : 'halftime';
    renderAll();
    scheduleCloudAutoSync();
  });

  $('btn-mark-final').addEventListener('click', () => {
    if (isSpectatorReadOnly) return;
    pushUndoSnapshot();
    stopClock();
    stopPlayClock();
    game.status = game.status === 'final' ? 'live' : 'final';
    if (game.status === 'final') {
      playToneSequence('horn');
      handleWebBracketFinalAutoAdvance();
      if (loadWebPaMode() > 0) {
        speakWebPaText(`That's the ballgame! Final score! ${buildScoreCalloutSpeech(game)}`);
      }
    }
    renderAll();
    scheduleCloudAutoSync();
  });

  // Penalty Modal Open & Close
  const openPenaltyModal = () => {
    if (isSpectatorReadOnly) return;
    $('checkbox-decline-penalty').checked = false;
    renderPenaltyModal();
    $('modal-penalty').classList.remove('hidden');
  };
  $('btn-open-penalty').addEventListener('click', openPenaltyModal);
  $('btn-quick-flag').addEventListener('click', openPenaltyModal);
  $('btn-close-penalty').addEventListener('click', () => $('modal-penalty').classList.add('hidden'));

  // Scoring target switcher, Scorebug team-column highlight tap & undo
  const highlightTeamSide = (side) => {
    scoringTargetSide = side === 'home' ? 'home' : 'away';
    renderScoringPad();
  };

  $('btn-target-away').addEventListener('click', () => highlightTeamSide('away'));
  $('btn-target-home').addEventListener('click', () => highlightTeamSide('home'));

  $('score-card-away')?.addEventListener('click', (e) => {
    if (e.target.closest('button')) return;
    highlightTeamSide('away');
  });

  $('score-card-home')?.addEventListener('click', (e) => {
    if (e.target.closest('button')) return;
    highlightTeamSide('home');
  });

  $('btn-undo-play').addEventListener('click', undoLastAction);

  $('input-quick-player').addEventListener('input', (e) => {
    const val = e.target.value;
    if (val) selectedPlayerTag = '';
    $('btn-clear-player').classList.toggle('hidden', !val);
    renderQuickPlayerChips();
  });

  $('btn-clear-player').addEventListener('click', clearPlayerSelection);

  attachSwipeFieldBallSpotter($('gridiron-svg'), () => ({
    isReadOnly: () => isSpectatorReadOnly,
    game,
    pushUndo: () => pushUndoSnapshot(),
    previewSpot: (clampedYard) => {
      game.ballOn = clampedYard;
      renderGridironSvg();
      renderWave28FastBreakDeck();
    },
    commitSpot: (startYard, endYard, dragMode) => {
      const lvl = getLevelById(game.levelId);
      if (dragMode === 'play' && startYard !== null && startYard !== endYard) {
        // Measure signed gain/loss from startYard -> endYard along possession direction
        game.ballOn = startYard;
        const dir = game.possession === 'home' ? -1 : 1;
        const signedGain = (endYard - startYard) * dir;
        adjustBallYards(signedGain, false, `Turf Swipe (${signedGain >= 0 ? `+${signedGain}` : signedGain} yds)`);
      } else {
        game.ballOn = endYard;
        game.yardsToGo = computeDefaultYardsToGo(lvl, game.ballOn, game.possession);
        saveLocalState();
        renderAll();
        scheduleCloudAutoSync();
      }
    },
  }));

  document.querySelectorAll('[data-yard-delta]').forEach((btn) => {
    btn.addEventListener('click', () => {
      adjustBallYards(Number(btn.dataset.yardDelta));
    });
  });

  $('btn-advance-down').addEventListener('click', () => {
    if (isSpectatorReadOnly) return;
    pushUndoSnapshot();
    if (game.down < 4) {
      game.down += 1;
    } else {
      game.possession = game.possession === 'away' ? 'home' : 'away';
      scoringTargetSide = game.possession;
      game.down = 1;
      game.yardsToGo = computeDefaultYardsToGo(
        getLevelById(game.levelId),
        game.ballOn,
        game.possession
      );
    }
    resetPlayClockToDefault(getLevelById(game.levelId));
    renderAll();
    scheduleCloudAutoSync();
  });

  $('btn-first-down').addEventListener('click', () => {
    if (isSpectatorReadOnly) return;
    pushUndoSnapshot();
    game.down = 1;
    game.yardsToGo = computeDefaultYardsToGo(
      getLevelById(game.levelId),
      game.ballOn,
      game.possession
    );
    resetPlayClockToDefault(getLevelById(game.levelId));
    renderAll();
    scheduleCloudAutoSync();
  });

  $('btn-turnover').addEventListener('click', () => {
    if (isSpectatorReadOnly) return;
    pushUndoSnapshot();
    game.possession = game.possession === 'away' ? 'home' : 'away';
    scoringTargetSide = game.possession;
    game.down = 1;
    game.yardsToGo = computeDefaultYardsToGo(
      getLevelById(game.levelId),
      game.ballOn,
      game.possession
    );
    resetPlayClockToDefault(getLevelById(game.levelId));
    renderAll();
    scheduleCloudAutoSync();
  });

  // Team & Clock Setup Modal
  const openSetupModal = () => {
    if (isSpectatorReadOnly) return;
    $('setup-away-name').value = game.awayName;
    $('setup-away-color').value = game.awayColor;
    $('setup-home-name').value = game.homeName;
    $('setup-home-color').value = game.homeColor;
    $('setup-periods').value = String(game.totalPeriods);
    $('setup-minutes').value = String(game.periodMinutes);
    $('setup-field-length').value = String(game.fieldLength);
    $('modal-setup').classList.remove('hidden');
  };

  $('btn-setup-teams').addEventListener('click', openSetupModal);
  $('btn-close-setup').addEventListener('click', () => $('modal-setup').classList.add('hidden'));
  $('btn-cancel-setup').addEventListener('click', () => $('modal-setup').classList.add('hidden'));

  $('form-game-setup').addEventListener('submit', (e) => {
    e.preventDefault();
    pushUndoSnapshot();
    stopClock();
    const nextAway = clampString($('setup-away-name').value, 40, 'Away');
    if (nextAway.toLowerCase() !== String(game.awayName || '').toLowerCase()) game.awayLogoUrl = '';
    game.awayName = nextAway;
    game.awayColor = sanitizeHexColor($('setup-away-color').value, '#C44D21');
    const nextHome = clampString($('setup-home-name').value, 40, 'Home');
    if (nextHome.toLowerCase() !== String(game.homeName || '').toLowerCase()) game.homeLogoUrl = '';
    game.homeName = nextHome;
    game.homeColor = sanitizeHexColor($('setup-home-color').value, '#1B5E3A');
    const newPeriods = Number($('setup-periods').value) === 2 ? 2 : 4;
    const newMinutes = Math.min(30, Math.max(1, Math.round(Number($('setup-minutes').value) || 15)));
    const newFl = [40, 50, 80, 100].includes(Number($('setup-field-length').value))
      ? Number($('setup-field-length').value)
      : 100;

    if (newMinutes !== game.periodMinutes && game.plays.length === 0) {
      game.clockSeconds = newMinutes * 60;
    }
    game.totalPeriods = newPeriods;
    game.periodMinutes = newMinutes;
    game.fieldLength = newFl;
    game.ballOn = Math.min(newFl - 1, Math.max(1, game.ballOn));
    ensurePeriodIndexExists(newPeriods - 1);
    $('modal-setup').classList.add('hidden');
    renderAll();
    scheduleCloudAutoSync();
  });

  // Share Modal
  $('btn-share-family').addEventListener('click', () => {
    if (!game.cloudId) return;
    $('toggle-family-shared').checked = Boolean(game.isSharedWithFamily);
    const shareUrl = `${window.location.origin}/?game=${encodeURIComponent(game.cloudId)}`;
    $('input-share-url').value = shareUrl;
    $('modal-share').classList.remove('hidden');
  });

  $('btn-close-share').addEventListener('click', () => $('modal-share').classList.add('hidden'));

  $('toggle-family-shared').addEventListener('change', async (e) => {
    game.isSharedWithFamily = Boolean(e.target.checked);
    await saveGameToCloud(false);
    renderSyncStatus();
  });

  $('btn-copy-share-url').addEventListener('click', async () => {
    if (!game.isSharedWithFamily) {
      game.isSharedWithFamily = true;
      $('toggle-family-shared').checked = true;
      await saveGameToCloud(false);
    }
    const url = $('input-share-url').value;
    try {
      await navigator.clipboard.writeText(url);
      showAlert('Copied live family scoreboard link! Send it to any family member to watch live.');
    } catch {
      // Input remains selectable
    }
  });

  $('form-add-player').addEventListener('submit', async (e) => {
    e.preventDefault();
    try {
      const user = await ensureSignedIn();
      if (!user) return;

      const name = clampString($('roster-name').value, 50, '');
      const jersey = clampString($('roster-jersey').value, 6, '');
      const position = clampString($('roster-position').value, 30, 'Athlete');
      const defaultSide = $('roster-side').value === 'away' ? 'away' : 'home';
      const rawLevelId = getLevelById($('roster-level').value).id;
      const levelId =
        rawLevelId === 'bayfl_flag'
          ? 'youth_flag'
          : rawLevelId.startsWith('bayfl_')
            ? 'youth_tackle'
            : rawLevelId;

      if (!name) return;

      try {
        await addDoc(collection(db, 'rosters'), {
          ownerId: user.uid,
          name,
          jersey,
          position,
          defaultSide,
          levelId,
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp(),
        });
      } catch (err) {
        handleFirestoreError(err, OperationType.CREATE, 'rosters');
      }

      $('roster-name').value = '';
      $('roster-jersey').value = '';
      $('roster-position').value = '';
    } catch (err) {
      if (err && String(err.code || '').startsWith('auth/')) return;
      showAlert('Unable to save family player right now.');
    }
  });

  // Pro (NFL) & NCAA D1–D3 Roster Importer Listeners
  $('btn-open-directory').addEventListener('click', openDirectoryModal);
  $('btn-roster-tab-pull').addEventListener('click', openDirectoryModal);
  $('btn-close-directory').addEventListener('click', () =>
    $('modal-directory').classList.add('hidden')
  );

  document.querySelectorAll('[data-dir-div]').forEach((btn) => {
    btn.addEventListener('click', () => {
      directoryDivisionFilter = btn.dataset.dirDiv;
      renderDirectoryDivisionPills();
      renderDirectoryTeamsList();
    });
  });

  $('input-dir-team-search').addEventListener('input', (e) => {
    directoryTeamQuery = e.target.value;
    const q = directoryTeamQuery.toLowerCase().trim();
    if (q && directoryDivisionFilter !== 'all') {
      const hasInTab = directoryTeams.some(
        (t) =>
          t.division === directoryDivisionFilter &&
          (t.displayName.toLowerCase().includes(q) ||
            t.shortName.toLowerCase().includes(q) ||
            t.abbreviation.toLowerCase().includes(q) ||
            t.location.toLowerCase().includes(q))
      );
      if (!hasInTab) {
        directoryDivisionFilter = 'all';
        renderDirectoryDivisionPills();
      }
    }
    renderDirectoryTeamsList();
  });

  $('input-dir-player-search').addEventListener('input', (e) => {
    directoryPlayerQuery = e.target.value;
    renderDirectoryPlayersList();
  });

  $('btn-load-team-away').addEventListener('click', () => applyDirectoryTeamToGame('away'));
  $('btn-load-team-home').addEventListener('click', () => applyDirectoryTeamToGame('home'));

  $('btn-select-skill-starters').addEventListener('click', () => {
    let added = 0;
    for (const pl of directoryRosterPlayers) {
      if (SKILL_POSITIONS.has(pl.position) && added < 18) {
        directoryCheckedIds.add(pl.id);
        added += 1;
      }
    }
    if (added === 0) {
      for (const pl of directoryRosterPlayers.slice(0, 12)) {
        directoryCheckedIds.add(pl.id);
      }
    }
    updateCheckedCountLabel();
    renderDirectoryPlayersList();
  });

  $('btn-save-checked-players').addEventListener('click', saveCheckedDirectoryPlayersToCloud);

  $('btn-parse-pasted-roster').addEventListener('click', () => {
    const raw = $('textarea-paste-roster').value;
    const parsed = parsePastedCollegeRoster(raw);
    if (parsed.length === 0) {
      showAlert('Could not detect player lines—paste lines like "12 Leo Martinez QB" or "#7 Ethan Cole WR".');
      return;
    }
    directoryRosterPlayers = [...parsed, ...directoryRosterPlayers];
    $('textarea-paste-roster').value = '';
    if (directorySelectedTeam) {
      $('dir-selected-team-sub').textContent = `${directorySelectedTeam.divisionLabel} • ${directoryRosterPlayers.length} players (Includes Pasted Roster)`;
    }
    renderDirectoryPlayersList();
    showAlert(`Parsed ${parsed.length} players into the team roster!`);
  });

  // Active Loaded Scoreboard Roster Unit & Search Filters
  document.querySelectorAll('[data-roster-unit]').forEach((btn) => {
    btn.addEventListener('click', () => {
      activeRosterUnitFilter = btn.dataset.rosterUnit;
      renderActiveLoadedTeamRoster();
    });
  });

  $('input-active-roster-filter').addEventListener('input', (e) => {
    activeRosterSearch = e.target.value;
    renderActiveLoadedTeamRoster();
  });
}

// --- Auth & Scoped Firestore Listeners Lifecycle ---
function initAuthAndFirestore() {
  onAuthStateChanged(auth, (user) => {
    currentUser = user;
    if (unsubGames) {
      unsubGames();
      unsubGames = null;
    }
    if (unsubRoster) {
      unsubRoster();
      unsubRoster = null;
    }
    if (unsubSharedGame && !user) {
      unsubSharedGame();
      unsubSharedGame = null;
    }

    savedGames = [];
    familyRoster = [];
    renderAuthArea();

    if (!user) {
      if (requestedSharedGameId) {
        showAlert(
          'Sign in with Google above to watch this shared live family football game in real time.'
        );
      }
      renderAll();
      return;
    }

    const gamesQuery = query(collection(db, 'games'), where('ownerId', '==', user.uid));
    unsubGames = onSnapshot(
      gamesQuery,
      (snap) => {
        const items = [];
        snap.forEach((d) => items.push({ id: d.id, ...d.data() }));
        items.sort((a, b) => {
          const ta = a.updatedAt && a.updatedAt.seconds ? a.updatedAt.seconds : 0;
          const tb = b.updatedAt && b.updatedAt.seconds ? b.updatedAt.seconds : 0;
          return tb - ta;
        });
        savedGames = items;
        renderSavedGamesView();
      },
      (err) => handleFirestoreError(err, OperationType.LIST, 'games')
    );

    const rosterQuery = query(collection(db, 'rosters'), where('ownerId', '==', user.uid));
    unsubRoster = onSnapshot(
      rosterQuery,
      (snap) => {
        const items = [];
        snap.forEach((d) => items.push({ id: d.id, ...d.data() }));
        items.sort((a, b) => String(a.name).localeCompare(String(b.name)));
        familyRoster = items;
        renderRosterView();
        renderQuickPlayerChips();
      },
      (err) => handleFirestoreError(err, OperationType.LIST, 'rosters')
    );

    if (requestedSharedGameId) {
      subscribeToSharedFamilyGame(requestedSharedGameId, user);
      requestedSharedGameId = null;
    }
  });
}

// --- Google Pixel App Installer, Screen Wake Lock, App Shortcuts & Service Worker ---
let deferredInstallPrompt = null;
let screenWakeLock = null;
let wakeLockWanted = false;

async function acquireWakeLock() {
  if (!wakeLockWanted || typeof navigator === 'undefined' || !('wakeLock' in navigator)) {
    return;
  }
  try {
    screenWakeLock = await navigator.wakeLock.request('screen');
    screenWakeLock.addEventListener('release', () => {
      screenWakeLock = null;
      updateWakeLockButtonUi();
    });
    updateWakeLockButtonUi();
  } catch {
    wakeLockWanted = false;
    updateWakeLockButtonUi();
    showAlert('Screen Wake Lock is not supported or was blocked by battery saver on this device.');
  }
}

function updateWakeLockButtonUi() {
  const btn = $('btn-wakelock-toggle');
  if (!btn) return;
  const active = Boolean(screenWakeLock);
  btn.setAttribute('aria-pressed', String(active));
  btn.classList.toggle('awake-on', active);
  $('wakelock-label').textContent = active ? 'Awake On' : 'Keep Awake';
}

function initPixelFeaturesAndShortcuts() {
  // Register offline-resilient Service Worker with automatic background update checks
  if (typeof navigator !== 'undefined' && 'serviceWorker' in navigator) {
    let refreshingSw = false;
    navigator.serviceWorker.addEventListener('controllerchange', () => {
      if (refreshingSw) return;
      refreshingSw = true;
      if (!clockRunning && !playClockRunning) {
        window.location.reload();
      }
    });
    window.addEventListener('load', () => {
      navigator.serviceWorker
        .register('/sw.js')
        .then((reg) => {
          document.addEventListener('visibilitychange', () => {
            if (document.visibilityState === 'visible') {
              reg.update().catch(() => {});
            }
          });
        })
        .catch(() => {});
    });
  }

  // Hide "Pixel App" install pill when already running inside standalone Pixel TWA / WebAPK
  const isStandalone =
    window.matchMedia?.('(display-mode: standalone)')?.matches ||
    urlParams.get('source') === 'pixel_app' ||
    urlParams.get('source') === 'pixel_pwa';
  if (isStandalone) {
    $('btn-open-pixel-app')?.classList.add('hidden');
  }

  $('btn-open-pixel-app')?.addEventListener('click', () => {
    $('modal-pixel').classList.remove('hidden');
  });
  $('btn-close-pixel')?.addEventListener('click', () => {
    $('modal-pixel').classList.add('hidden');
  });

  // Capture Chrome on Pixel native WebAPK install prompt
  window.addEventListener('beforeinstallprompt', (e) => {
    e.preventDefault();
    deferredInstallPrompt = e;
    $('btn-pwa-direct-install')?.classList.remove('hidden');
  });

  $('btn-pwa-direct-install')?.addEventListener('click', async () => {
    if (!deferredInstallPrompt) return;
    deferredInstallPrompt.prompt();
    try {
      await deferredInstallPrompt.userChoice;
    } catch {
      // Ignored
    }
    deferredInstallPrompt = null;
    $('btn-pwa-direct-install')?.classList.add('hidden');
  });

  // Sideline Screen Wake Lock toggle (keeps Pixel screen awake between downs)
  $('btn-wakelock-toggle')?.addEventListener('click', async () => {
    if (screenWakeLock) {
      wakeLockWanted = false;
      try {
        await screenWakeLock.release();
      } catch {
        // Ignored
      }
      screenWakeLock = null;
      updateWakeLockButtonUi();
    } else {
      wakeLockWanted = true;
      await acquireWakeLock();
    }
  });

  document.addEventListener('visibilitychange', () => {
    if (wakeLockWanted && document.visibilityState === 'visible' && !screenWakeLock) {
      acquireWakeLock();
    }
  });

  // Handle Pixel Launcher long-press shortcuts & QR deep-link (?view=, ?action=directory, ?install=pixel)
  const shortcutView = urlParams.get('view');
  if (shortcutView && ['scoreboard', 'roster', 'games', 'rules'].includes(shortcutView)) {
    switchActiveView(shortcutView);
  }
  if (urlParams.get('action') === 'directory') {
    openDirectoryModal();
  }
  if (urlParams.get('install') === 'pixel') {
    $('modal-pixel').classList.remove('hidden');
  }
}

function updateAutopilotBtnUi() {
  const btn = $('btn-autopilot-toggle');
  if (!btn) return;
  const titleSpan = btn.querySelector('.pro-tile-title');
  if (titleSpan) {
    titleSpan.textContent = sidelineAutopilotEnabled ? 'Autopilot: ON' : 'Autopilot: OFF';
  } else {
    btn.textContent = sidelineAutopilotEnabled ? 'Autopilot: ON' : 'Autopilot: OFF';
  }
  btn.setAttribute('aria-pressed', String(sidelineAutopilotEnabled));
}

function executeWebVoiceTranscript(raw) {
  if (!raw || !raw.trim() || isSpectatorReadOnly) return;
  const wordMap = {
    one: '1', two: '2', three: '3', four: '4', five: '5', six: '6',
    seven: '7', eight: '8', nine: '9', ten: '10', twelve: '12', fifteen: '15',
    twenty: '20', thirty: '30', forty: '40', fifty: '50',
  };
  let norm = raw.toLowerCase().trim();
  for (const [w, d] of Object.entries(wordMap)) {
    norm = norm.replace(new RegExp(`\\b${w}\\b`, 'g'), d);
  }

  const lvl = getLevelById(game.levelId);
  const jerseyMatch = norm.match(/(?:number|#|jersey)\s*(\d{1,2})\b/);
  if (jerseyMatch) {
    $('input-quick-player').value = `#${jerseyMatch[1]}`;
  }

  if (norm === 'undo' || norm.includes('undo last')) {
    undoLastAction();
    return;
  }
  if (norm.includes('start clock') || norm.includes('resume clock')) {
    if (!clockInterval) toggleClock();
    return;
  }
  if (norm.includes('stop clock') || norm.includes('pause clock')) {
    if (clockInterval) toggleClock();
    return;
  }
  if (norm.includes('pick 6') || (norm.includes('interception') && norm.includes('touchdown'))) {
    const defSide = game.possession === 'away' ? 'home' : 'away';
    const td = lvl.scoringPlays.find((p) => p.isTD) || { points: 6 };
    recordPlay({ side: defSide, points: td.points, label: 'Pick-Six Interception TD!', isTD: true });
    return;
  }
  if (norm.includes('interception') || norm.includes('fumble')) {
    executeInstantTurnoverWebPlay(norm.includes('interception') ? 'Interception ⇄' : 'Fumble Recovery ⇄');
    return;
  }
  if (norm.includes('punt')) {
    const m = norm.replace(/(?:number|#)\s*\d+/g, '').match(/(\d{1,2})/);
    executePuntWebPlay(m ? Math.max(10, Number(m[1])) : 35);
    return;
  }
  if (norm.includes('touchdown') || norm === 'td') {
    const side = norm.includes(game.homeName.toLowerCase())
      ? 'home'
      : norm.includes(game.awayName.toLowerCase())
        ? 'away'
        : game.possession;
    const td = lvl.scoringPlays.find((p) => p.isTD) || { points: 6 };
    recordPlay({ side, points: td.points, label: 'Touchdown', isTD: true });
    return;
  }
  if (norm.includes('field goal')) {
    const fg = lvl.scoringPlays.find((p) => !p.isTD && p.label.toLowerCase().includes('field goal')) || { points: 3 };
    recordPlay({ side: game.possession, points: fg.points, label: 'Field Goal', isTD: false });
    return;
  }
  if (norm.includes('safety')) {
    const defSide = game.possession === 'away' ? 'home' : 'away';
    recordPlay({ side: defSide, points: 2, label: 'Safety (+2)', isTD: false });
    return;
  }
  if (norm.includes('incomplete') || norm.includes('spike')) {
    executeIncompleteWebPlay();
    return;
  }
  const oob = norm.includes('out of bounds') || norm.includes('sideline');
  const neg = norm.includes('loss') || norm.includes('sack') || norm.includes('minus');
  const numMatch = norm.replace(/(?:number|#)\s*\d+/g, '').match(/(-?\d{1,2})/);
  if (numMatch || neg || oob) {
    const yds = numMatch ? Math.abs(Number(numMatch[1])) : neg ? 5 : 4;
    const signed = neg ? -yds : yds;
    adjustBallYards(signed, oob, `${signed >= 0 ? '+' : ''}${signed} yd play${oob ? ' (OOB)' : ''}`);
  }
}

function launchWebVoicePlayCaller() {
  const SpeechRec = window.SpeechRecognition || window.webkitSpeechRecognition;
  if (!SpeechRec) {
    const typed = window.prompt(
      '🎙 Call a play (e.g. "Gain of 8", "Incomplete pass", "Touchdown #12", "Punt"):'
    );
    if (typed) executeWebVoiceTranscript(typed);
    return;
  }
  try {
    const rec = new SpeechRec();
    rec.lang = 'en-US';
    rec.interimResults = false;
    rec.maxAlternatives = 1;
    const btn = $('btn-voice-play');
    if (btn) btn.textContent = '🎙 Listening...';
    rec.onresult = (ev) => {
      const spoken = ev.results?.[0]?.[0]?.transcript || '';
      if (btn) btn.textContent = '🎙 Voice Play';
      executeWebVoiceTranscript(spoken);
    };
    rec.onerror = () => {
      if (btn) btn.textContent = '🎙 Voice Play';
    };
    rec.onend = () => {
      if (btn) btn.textContent = '🎙 Voice Play';
    };
    rec.start();
  } catch {
    const typed = window.prompt('🎙 Call a play (e.g. "Gain of 8", "Touchdown #12"):');
    if (typed) executeWebVoiceTranscript(typed);
  }
}

function applyLiveEspnWebSnapshot(eg) {
  game.awayName = eg.awayName;
  game.homeName = eg.homeName;
  game.awayColor = eg.awayColorHex;
  game.homeColor = eg.homeColorHex;
  game.awayLogoUrl = eg.awayLogo || '';
  game.homeLogoUrl = eg.homeLogo || '';
  game.title = `${eg.awayName} vs ${eg.homeName}`;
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
  const nextSpot = Math.max(1, Math.min(game.fieldLength - 1, eg.ballOn100));
  if (game.ballOn !== nextSpot) {
    game.prevBallOn = game.ballOn;
    const lp = String(eg.lastPlayText || '').toLowerCase();
    game.lastPlayWasPass = lp.includes('pass') || lp.includes('complete');
  }
  game.ballOn = nextSpot;
  game.status = eg.isHalftime ? 'halftime' : eg.state === 'post' ? 'final' : 'live';

  const cols = Math.max(
    game.totalPeriods,
    eg.period,
    eg.awayLinescores.length,
    eg.homeLinescores.length
  );
  ensurePeriodIndexExists(cols - 1);
  eg.awayLinescores.forEach((v, idx) => {
    game.awayPeriodScores[idx] = v;
  });
  eg.homeLinescores.forEach((v, idx) => {
    game.homePeriodScores[idx] = v;
  });

  if (eg.lastPlayText && eg.lastPlayId !== lastSyncedEspnPlayId) {
    lastSyncedEspnPlayId = eg.lastPlayId;
    game.plays.unshift({
      id: `espn_${eg.lastPlayId || Date.now()}`,
      periodLabel: getPeriodShortLabel(game.period, game.totalPeriods),
      time: formatClock(game.clockSeconds),
      side: eg.possessionSide,
      teamName: eg.possessionSide === 'away' ? eg.awayName : eg.homeName,
      points: 0,
      label: `📡 ${eg.lastPlayText}`,
      player: '',
      awayScore: game.awayScore,
      homeScore: game.homeScore,
    });
  }

  renderAll();
  scheduleCloudAutoSync();
}

async function syncLiveEspnWebOnce() {
  if (!liveEspnEventId) return;
  try {
    const resp = await fetch(`/api/live-scoreboard?league=${encodeURIComponent(liveEspnLeague)}`);
    if (!resp.ok) return;
    const data = await resp.json();
    const match = (data.games || []).find((g) => g.eventId === liveEspnEventId);
    if (match) {
      applyLiveEspnWebSnapshot(match);
      if (match.state === 'post') {
        stopLiveEspnWebSync();
      }
    }
  } catch {
    // Ignore transient network drops
  }
}

function stopLiveEspnWebSync() {
  liveEspnEventId = '';
  if (liveEspnTimer) {
    clearInterval(liveEspnTimer);
    liveEspnTimer = null;
  }
  $('live-espn-banner')?.classList.add('hidden');
  const openBtn = $('btn-open-live-espn');
  if (openBtn) openBtn.textContent = '📡 Live ESPN Sync';
}

function attachLiveEspnWebGame(eg) {
  stopClock();
  stopPlayClock();
  if (game.levelId !== eg.ruleLevelId) {
    switchFootballLevel(eg.ruleLevelId);
  }
  liveEspnEventId = eg.eventId;
  liveEspnLeague = eg.league;
  liveEspnMatchLabel = `${eg.awayAbbrev} @ ${eg.homeAbbrev}`;
  lastSyncedEspnPlayId = '';
  if (eg.awayLogo) game.awayLogoUrl = eg.awayLogo;
  if (eg.homeLogo) game.homeLogoUrl = eg.homeLogo;
  applyLiveEspnWebSnapshot(eg);

  if (eg.awayTeamId) {
    fetchTeamRoster({ league: eg.league, id: eg.awayTeamId, displayName: eg.awayName })
      .then((res) => {
        if (res?.players?.length) {
          loadedGameRosters.away = {
            teamName: eg.awayName,
            divisionLabel: eg.league === 'nfl' ? 'Pro (NFL)' : 'College (NCAA)',
            players: res.players,
          };
          renderAll();
        }
      })
      .catch(() => {});
  }
  if (eg.homeTeamId) {
    fetchTeamRoster({ league: eg.league, id: eg.homeTeamId, displayName: eg.homeName })
      .then((res) => {
        if (res?.players?.length) {
          loadedGameRosters.home = {
            teamName: eg.homeName,
            divisionLabel: eg.league === 'nfl' ? 'Pro (NFL)' : 'College (NCAA)',
            players: res.players,
          };
          renderAll();
        }
      })
      .catch(() => {});
  }

  $('live-espn-banner-label').textContent = `${liveEspnMatchLabel} • ${eg.statusDetail || 'Live'}`;
  $('live-espn-banner')?.classList.remove('hidden');
  const openBtn = $('btn-open-live-espn');
  if (openBtn) openBtn.textContent = '📡 Live ESPN: ON';

  if (liveEspnTimer) clearInterval(liveEspnTimer);
  liveEspnTimer = setInterval(syncLiveEspnWebOnce, 20000);
  $('modal-live-espn')?.classList.add('hidden');
}

async function loadLiveEspnGamesList(league = 'all') {
  const statusEl = $('live-espn-modal-status');
  const listEl = $('live-espn-games-list');
  if (!statusEl || !listEl) return;
  statusEl.textContent = 'Loading live ESPN NFL & NCAA scoreboards...';
  listEl.innerHTML = '';
  try {
    const resp = await fetch(`/api/live-scoreboard?league=${encodeURIComponent(league)}`);
    if (!resp.ok) throw new Error(`HTTP ${resp.status}`);
    const data = await resp.json();
    const games = data.games || [];
    if (games.length === 0) {
      statusEl.textContent = 'No active scoreboard games listed right now on ESPN.';
      return;
    }
    statusEl.textContent = `Tap any matchup to attach 20-second Live Auto-Sync (${games.length} games):`;
    games.slice(0, 45).forEach((eg) => {
      const btn = document.createElement('button');
      btn.type = 'button';
      btn.className = 'secondary-btn';
      btn.style.textAlign = 'left';
      btn.style.padding = '12px 14px';
      btn.style.display = 'flex';
      btn.style.flexDirection = 'column';
      btn.style.gap = '4px';
      const badge =
        eg.state === 'in'
          ? `🔴 LIVE • ${eg.statusDetail}`
          : eg.state === 'post'
            ? `FINAL • ${eg.statusDetail}`
            : eg.statusDetail;
      const top = document.createElement('span');
      top.style.fontSize = '0.76rem';
      top.style.opacity = '0.8';
      top.textContent = `${eg.league === 'nfl' ? 'NFL' : 'NCAA'} • ${badge}`;
      const mid = document.createElement('strong');
      mid.style.fontSize = '0.96rem';
      mid.textContent = `${eg.awayName} ${eg.awayScore}  @  ${eg.homeName} ${eg.homeScore}`;
      btn.appendChild(top);
      btn.appendChild(mid);
      if (eg.lastPlayText) {
        const sub = document.createElement('span');
        sub.style.fontSize = '0.76rem';
        sub.style.opacity = '0.78';
        sub.textContent = eg.lastPlayText;
        btn.appendChild(sub);
      }
      btn.addEventListener('click', () => attachLiveEspnWebGame(eg));
      listEl.appendChild(btn);
    });
  } catch (err) {
    statusEl.textContent = `Unable to fetch ESPN scoreboard: ${err.message || err}`;
  }
}

let activeBayflModalTab = 'divisions';

function renderBayflGuidanceBanner() {
  const banner = $('bayfl-guidance-banner');
  if (!banner) return;
  if (!isBayflLevel(game.levelId)) {
    banner.classList.add('hidden');
    return;
  }
  banner.classList.remove('hidden');
  const cfg = loadBayflSeasonConfig();
  const meta = BAYFL_DIVISIONS_META.find((m) => m.levelId === game.levelId);
  if ($('bayfl-banner-title')) {
    $('bayfl-banner-title').textContent = `🏈 ${cfg.seasonYear} BAYFL • ${meta ? meta.badge : game.levelLabel}: `;
  }
  if ($('bayfl-banner-sub')) {
    $('bayfl-banner-sub').textContent = meta
      ? `${meta.coachesAndBlitz} • ${meta.ballAndPunt}`
      : 'Official BAYFL rules active.';
  }
  const otBtn = $('btn-bayfl-playoff-toggle');
  if (otBtn) {
    otBtn.classList.toggle('hidden', game.levelId === 'bayfl_flag');
    otBtn.textContent = cfg.playoffMode ? '🏆 Playoff OT: ON' : 'Reg Season (Ties)';
  }
  if ($('btn-bayfl-open-hub-inline')) {
    $('btn-bayfl-open-hub-inline').textContent = `Clubs & ${cfg.seasonYear}`;
  }
}

function openBayflModal(tab = 'divisions') {
  activeBayflModalTab = tab;
  $('modal-bayfl')?.classList.remove('hidden');
  renderBayflHubModal();
}

function renderBayflHubModal() {
  const body = $('bayfl-hub-body');
  if (!body) return;
  const cfg = loadBayflSeasonConfig();
  if ($('modal-bayfl-title')) {
    $('modal-bayfl-title').textContent = `🏈 BAYFL Youth Hub (${cfg.seasonYear} Season & 2027 Editor)`;
  }

  document.querySelectorAll('[data-bayfl-tab]').forEach((btn) => {
    const isSel = btn.getAttribute('data-bayfl-tab') === activeBayflModalTab;
    btn.className = isSel ? 'primary-btn' : 'secondary-btn';
  });

  body.innerHTML = '';

  if (activeBayflModalTab === 'divisions') {
    const otCard = document.createElement('div');
    otCard.className = 'saved-item-card';
    otCard.innerHTML = `
      <div>
        <strong>Regular Season vs Playoff Overtime Rule</strong>
        <p class="panel-caption">BAYFL Rules Sec. 11: Regular-season ties stand (+1 standings pt). PIAA 10-Yd Overtime is used ONLY in Playoffs &amp; Championships.</p>
      </div>
      <div>
        <button type="button" id="btn-modal-bayfl-ot" class="${cfg.playoffMode ? 'primary-btn' : 'secondary-btn'}">
          ${cfg.playoffMode ? '🏆 Playoffs / Championship Mode (PIAA OT ON)' : '📅 Regular Season Mode (Ties Stand)'}
        </button>
      </div>
    `;
    otCard.querySelector('#btn-modal-bayfl-ot').addEventListener('click', () => {
      saveBayflSeasonConfig({ playoffMode: !cfg.playoffMode });
      renderBayflGuidanceBanner();
      renderBayflHubModal();
    });
    body.appendChild(otCard);

    const divHeading = document.createElement('h3');
    divHeading.className = 'panel-title';
    divHeading.textContent = '1. Select Official BAYFL Division (7 Levels)';
    body.appendChild(divHeading);

    BAYFL_DIVISIONS_META.forEach((div) => {
      const isAct = game.levelId === div.levelId;
      const card = document.createElement('div');
      card.className = 'saved-item-card';
      card.style.borderColor = isAct ? 'var(--away-team-hex, #1b5e3a)' : '';
      card.innerHTML = `
        <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;flex-wrap:wrap;">
          <strong>${escapeXml(div.title)} <span style="opacity:0.75;font-size:0.82rem;">[${escapeXml(div.badge)}]</span></strong>
          <button type="button" class="${isAct ? 'primary-btn' : 'secondary-btn'} btn-use-bayfl-div">
            ${isAct ? '✓ Active Division' : 'Use Division'}
          </button>
        </div>
        <div class="panel-caption">• ${escapeXml(div.ageCutoff)}</div>
        <div class="panel-caption">• ${escapeXml(div.scheduleSlot)}</div>
        <div class="panel-caption">• ${escapeXml(div.coachesAndBlitz)}</div>
        <div class="panel-caption">• ${escapeXml(div.ballAndPunt)}</div>
      `;
      card.querySelector('.btn-use-bayfl-div').addEventListener('click', () => {
        if (isSpectatorReadOnly) return;
        switchFootballLevel(div.levelId);
        renderBayflHubModal();
      });
      body.appendChild(card);
    });

    const jumpWrap = document.createElement('div');
    jumpWrap.style.cssText = 'display:flex;justify-content:flex-end;padding-top:4px;';
    jumpWrap.innerHTML = `<button type="button" class="secondary-btn">Browse All 12 Member Organizations &rarr;</button>`;
    jumpWrap.querySelector('button').addEventListener('click', () => {
      activeBayflModalTab = 'organizations';
      renderBayflHubModal();
    });
    body.appendChild(jumpWrap);
    return;
  }

  if (activeBayflModalTab === 'organizations') {
    const activeClubs = cfg.clubs.filter((c) => c.active !== false);
    const filterBar = document.createElement('div');
    filterBar.className = 'org-filter-strip';
    const filterOptions = [
      ['all', `All Organizations (${activeClubs.length})`],
      ['charter', `★ Charter Orgs (${activeClubs.filter((c) => c.charterMember).length})`],
      ['member', `School-District Orgs (${activeClubs.filter((c) => !c.charterMember).length})`],
      ...activeClubs.map((c) => [`org:${c.id}`, c.organization]),
    ];
    for (const [fKey, fLbl] of filterOptions) {
      const chip = document.createElement('button');
      chip.type = 'button';
      chip.className = `org-filter-chip ${activeBayflOrgTierFilter === fKey ? 'active' : ''}`;
      chip.textContent = fLbl;
      chip.addEventListener('click', () => {
        activeBayflOrgTierFilter = fKey;
        renderBayflHubModal();
      });
      filterBar.appendChild(chip);
    }
    body.appendChild(filterBar);

    activeClubs
      .filter((club) => {
        if (activeBayflOrgTierFilter === 'charter') return Boolean(club.charterMember);
        if (activeBayflOrgTierFilter === 'member') return !club.charterMember;
        if (activeBayflOrgTierFilter.startsWith('org:')) {
          return `org:${club.id}` === activeBayflOrgTierFilter;
        }
        return true;
      })
      .forEach((club) => {
        const fullName = club.mascot ? `${club.organization} ${club.mascot}` : club.organization;
        const accentHex = sanitizeHexColor(club.primaryHex, '#1B5E3A');
        const sec = document.createElement('section');
        sec.className = 'org-section-card';
        sec.style.setProperty('--org-accent', accentHex);
        sec.innerHTML = `
          <div class="org-section-head">
            <div style="display:flex;align-items:center;gap:10px;flex-wrap:wrap;">
              <span style="width:18px;height:18px;border-radius:999px;background:${escapeXml(accentHex)};display:inline-block;border:2px solid rgba(255,255,255,0.65);"></span>
              <div>
                <h3 class="org-section-title">${escapeXml(club.organization)} &bull; ${escapeXml(club.mascot || '')}</h3>
                <p class="org-section-sub">${escapeXml(club.territory || 'Member School District')}</p>
              </div>
            </div>
            <span class="org-section-badge">${club.charterMember ? '★ Charter Org (2× Vote)' : `${cfg.seasonYear} Member Org`}</span>
          </div>
          <div style="display:flex;justify-content:space-between;align-items:center;gap:10px;flex-wrap:wrap;">
            <span class="panel-caption" style="margin:0;">Uniforms: <strong>${escapeXml(club.uniformSpec || 'Official Club Colors')}</strong></span>
            <div style="display:flex;gap:8px;flex-wrap:wrap;">
              <button type="button" class="${game.awayName === fullName ? 'primary-btn' : 'secondary-btn'} btn-bayfl-away">
                ${game.awayName === fullName ? '✓ Away Team' : 'Set Away'}
              </button>
              <button type="button" class="${game.homeName === fullName ? 'primary-btn' : 'secondary-btn'} btn-bayfl-home">
                ${game.homeName === fullName ? '✓ Home Team' : 'Set Home'}
              </button>
            </div>
          </div>
        `;
        const applyClubSide = (side) => {
          if (isSpectatorReadOnly) return;
          pushUndoSnapshot();
          if (!isBayflLevel(game.levelId)) {
            switchFootballLevel('bayfl_mighty_varsity');
          }
          if (side === 'away') {
            game.awayName = fullName;
            game.awayColor = sanitizeHexColor(club.primaryHex, '#C8102E');
            game.awayLogoUrl = '';
          } else {
            game.homeName = fullName;
            game.homeColor = sanitizeHexColor(club.primaryHex, '#1B5E3A');
            game.homeLogoUrl = '';
          }
          game.title = `${game.awayName} @ ${game.homeName} (${cfg.seasonYear} BAYFL)`;
          renderAll();
          scheduleCloudAutoSync();
          renderBayflHubModal();
        };
        sec.querySelector('.btn-bayfl-away').addEventListener('click', () => applyClubSide('away'));
        sec.querySelector('.btn-bayfl-home').addEventListener('click', () => applyClubSide('home'));
        body.appendChild(sec);
      });
    return;
  }

  if (activeBayflModalTab === 'bylaws') {
    if (cfg.seasonNotes) {
      const customCard = document.createElement('div');
      customCard.className = 'saved-item-card';
      customCard.innerHTML = `
        <strong>📌 Custom ${escapeXml(cfg.seasonYear)} BAYFL Season Amendments</strong>
        <p class="panel-caption" style="white-space:pre-wrap;">${escapeXml(cfg.seasonNotes)}</p>
      `;
      body.appendChild(customCard);
    }
    BAYFL_BYLAWS_2026_DIGEST.forEach((bullet) => {
      const c = document.createElement('div');
      c.className = 'saved-item-card';
      c.innerHTML = `<div style="font-size:0.9rem;line-height:1.45;">• ${escapeXml(bullet)}</div>`;
      body.appendChild(c);
    });
    return;
  }

  // --- TAB 3: 2026 -> 2027 SEASON & MEMBER CLUB EDITOR ---
  const editorCard = document.createElement('div');
  editorCard.className = 'saved-item-card';
  editorCard.innerHTML = `
    <strong>Season Year &amp; 2027 Bylaws Amendment Notes</strong>
    <p class="panel-caption">Loaded with official 2026 BAYFL Bylaws. When 2027 bylaws are released, switch to 2027 and save any rule or member updates right here.</p>
    <div style="display:flex;gap:8px;flex-wrap:wrap;margin:6px 0;">
      <button type="button" class="${cfg.seasonYear === '2026' ? 'primary-btn' : 'secondary-btn'}" id="btn-yr-2026">2026 Official</button>
      <button type="button" class="${cfg.seasonYear === '2027' ? 'primary-btn' : 'secondary-btn'}" id="btn-yr-2027">Switch to 2027</button>
      <input id="inp-bayfl-year" type="text" maxlength="8" value="${escapeXml(cfg.seasonYear)}" style="width:96px;padding:7px 10px;border-radius:12px;" />
    </div>
    <textarea id="inp-bayfl-notes" rows="3" placeholder="2027 Bylaws updates / rule changes (e.g. age cutoff, new club, clock rule)..." style="width:100%;padding:8px 10px;border-radius:12px;">${escapeXml(cfg.seasonNotes)}</textarea>
    <div style="margin-top:8px;">
      <button type="button" class="primary-btn" id="btn-save-bayfl-yr">Save Season Year &amp; Notes</button>
    </div>
  `;
  editorCard.querySelector('#btn-yr-2026').addEventListener('click', () => {
    editorCard.querySelector('#inp-bayfl-year').value = '2026';
  });
  editorCard.querySelector('#btn-yr-2027').addEventListener('click', () => {
    editorCard.querySelector('#inp-bayfl-year').value = '2027';
  });
  editorCard.querySelector('#btn-save-bayfl-yr').addEventListener('click', () => {
    const newYr = editorCard.querySelector('#inp-bayfl-year').value.trim() || '2027';
    const newNotes = editorCard.querySelector('#inp-bayfl-notes').value.trim();
    saveBayflSeasonConfig({ seasonYear: newYr, seasonNotes: newNotes });
    showAlert(`Saved BAYFL Season ${newYr} configuration!`);
    renderBayflGuidanceBanner();
    renderBayflHubModal();
  });
  body.appendChild(editorCard);

  const addCard = document.createElement('div');
  addCard.className = 'saved-item-card';
  addCard.innerHTML = `
    <strong>Add New BAYFL Organization (2027+)</strong>
    <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(170px,1fr));gap:8px;margin-top:6px;">
      <input id="inp-new-bayfl-org" type="text" placeholder="Organization / Town" style="padding:7px 10px;border-radius:10px;" />
      <input id="inp-new-bayfl-mascot" type="text" placeholder="Mascot (e.g. Eagles)" style="padding:7px 10px;border-radius:10px;" />
      <input id="inp-new-bayfl-terr" type="text" placeholder="School District / Territory" style="padding:7px 10px;border-radius:10px;" />
      <input id="inp-new-bayfl-unif" type="text" placeholder="Uniform Colors" style="padding:7px 10px;border-radius:10px;" />
      <div style="display:flex;align-items:center;gap:8px;">
        <input id="inp-new-bayfl-color" type="color" value="#1D4ED8" />
        <label style="font-size:0.85rem;"><input id="inp-new-bayfl-charter" type="checkbox" /> Charter</label>
      </div>
    </div>
    <div style="margin-top:8px;">
      <button type="button" class="secondary-btn" id="btn-add-bayfl-org">+ Add Organization to BAYFL</button>
    </div>
  `;
  addCard.querySelector('#btn-add-bayfl-org').addEventListener('click', () => {
    const org = addCard.querySelector('#inp-new-bayfl-org').value.trim();
    if (!org) {
      showAlert('Enter an organization name first.');
      return;
    }
    const mascot = addCard.querySelector('#inp-new-bayfl-mascot').value.trim();
    const territory =
      addCard.querySelector('#inp-new-bayfl-terr').value.trim() || `${org} School District`;
    const uniformSpec =
      addCard.querySelector('#inp-new-bayfl-unif').value.trim() || 'Official Club Colors';
    const primaryHex = addCard.querySelector('#inp-new-bayfl-color').value || '#1D4ED8';
    const charterMember = addCard.querySelector('#inp-new-bayfl-charter').checked;
    const updated = [
      ...cfg.clubs,
      {
        id: `custom_${Date.now()}`,
        organization: org,
        mascot,
        territory,
        uniformSpec,
        primaryHex,
        charterMember,
        active: true,
      },
    ];
    saveBayflSeasonConfig({ clubs: updated });
    showAlert(`Added ${org}${mascot ? ` ${mascot}` : ''} to BAYFL!`);
    renderBayflHubModal();
  });
  body.appendChild(addCard);

  cfg.clubs.forEach((club, idx) => {
    const fullName = club.mascot ? `${club.organization} ${club.mascot}` : club.organization;
    const isAct = club.active !== false;
    const row = document.createElement('div');
    row.className = 'saved-item-card';
    row.style.display = 'flex';
    row.style.justifyContent = 'space-between';
    row.style.alignItems = 'center';
    row.style.flexDirection = 'row';
    row.innerHTML = `
      <span style="opacity:${isAct ? '1' : '0.55'};">${isAct ? '✓' : '○'} <strong>${escapeXml(fullName)}</strong> <span class="panel-caption">(${escapeXml(club.territory || '')})</span></span>
      <button type="button" class="secondary-btn btn-toggle-bayfl-club">${isAct ? 'Active' : 'Inactive'}</button>
    `;
    row.querySelector('.btn-toggle-bayfl-club').addEventListener('click', () => {
      const updated = cfg.clubs.map((c, i) => (i === idx ? { ...c, active: !isAct } : c));
      saveBayflSeasonConfig({ clubs: updated });
      renderBayflHubModal();
    });
    body.appendChild(row);
  });

  const resetBtn = document.createElement('button');
  resetBtn.type = 'button';
  resetBtn.className = 'danger-text-btn';
  resetBtn.textContent = 'Reset to Official 2026 BAYFL Bylaws & 12 Member Clubs';
  resetBtn.addEventListener('click', () => {
    saveBayflSeasonConfig({
      seasonYear: '2026',
      seasonNotes: '',
      playoffMode: false,
      clubs: DEFAULT_BAYFL_2026_CLUBS,
    });
    showAlert('Restored official 2026 BAYFL Bylaws & 12 Member Clubs.');
    renderBayflGuidanceBanner();
    renderBayflHubModal();
  });
  body.appendChild(resetBtn);
}

function initAutomationAndLiveSync() {
  updateAutopilotBtnUi();
  $('btn-autopilot-toggle')?.addEventListener('click', () => {
    sidelineAutopilotEnabled = !sidelineAutopilotEnabled;
    try {
      localStorage.setItem('sideline_autopilot_on', String(sidelineAutopilotEnabled));
    } catch {
      // Ignored
    }
    updateAutopilotBtnUi();
  });

  $('btn-voice-play')?.addEventListener('click', launchWebVoicePlayCaller);
  $('btn-qp-incomplete')?.addEventListener('click', executeIncompleteWebPlay);
  $('btn-qp-oob')?.addEventListener('click', () =>
    adjustBallYards(4, true, 'Out of Bounds (+4 yds)')
  );
  $('btn-qp-sack')?.addEventListener('click', () => adjustBallYards(-5, false, 'Sack (-5 yds)'));
  $('btn-qp-punt')?.addEventListener('click', () => executePuntWebPlay(35));
  $('btn-qp-walkoff20')?.addEventListener('click', executeBayflWalkOff20WebPlay);
  $('btn-qp-turnover')?.addEventListener('click', () =>
    executeInstantTurnoverWebPlay(
      game.levelId === 'bayfl_flag' ? 'Interception ⇄' : 'Turnover (INT / Fumble)'
    )
  );

  $('btn-open-bayfl')?.addEventListener('click', () => openBayflModal('divisions'));
  $('btn-roster-tab-bayfl')?.addEventListener('click', () => openBayflModal('divisions'));
  $('btn-bayfl-open-hub-inline')?.addEventListener('click', () => openBayflModal('divisions'));
  $('btn-close-bayfl')?.addEventListener('click', () => {
    $('modal-bayfl')?.classList.add('hidden');
  });
  $('btn-bayfl-playoff-toggle')?.addEventListener('click', () => {
    const cfg = loadBayflSeasonConfig();
    const next = !cfg.playoffMode;
    saveBayflSeasonConfig({ playoffMode: next });
    showAlert(
      next
        ? 'BAYFL Playoffs / Championship Mode: PIAA 10-Yd Overtime enabled!'
        : 'BAYFL Regular Season Mode: Ties stand (+1 Standings Pt).'
    );
    renderBayflGuidanceBanner();
  });
  document.querySelectorAll('[data-bayfl-tab]').forEach((btn) => {
    btn.addEventListener('click', () => {
      activeBayflModalTab = btn.getAttribute('data-bayfl-tab') || 'divisions';
      renderBayflHubModal();
    });
  });

  $('btn-open-live-espn')?.addEventListener('click', () => {
    $('modal-live-espn')?.classList.remove('hidden');
    loadLiveEspnGamesList('all');
  });
  $('btn-close-live-espn')?.addEventListener('click', () => {
    $('modal-live-espn')?.classList.add('hidden');
  });
  $('btn-live-espn-now')?.addEventListener('click', syncLiveEspnWebOnce);
  $('btn-live-espn-stop')?.addEventListener('click', stopLiveEspnWebSync);

  document.querySelectorAll('[data-espn-league]').forEach((el) => {
    el.addEventListener('click', () => {
      loadLiveEspnGamesList(el.getAttribute('data-espn-league') || 'all');
    });
  });
}

// ============================================================================
// OVERACHIEVER v3.4.0 COMPANION WEB CONTROLLERS (ALL 6 PILLARS)
// ============================================================================
function openOverachieverModal(title, subtitle = '') {
  if ($('overachiever-modal-title')) $('overachiever-modal-title').textContent = title;
  if ($('overachiever-modal-sub')) $('overachiever-modal-sub').textContent = subtitle;
  const body = $('overachiever-modal-body');
  if (body) body.innerHTML = '';
  $('modal-overachiever')?.classList.remove('hidden');
  return body;
}

function closeOverachieverModal() {
  $('modal-overachiever')?.classList.add('hidden');
}

// --- Pillar 1: 30-Minute PIAA / NFHS Lightning Delay & Live Stadium Weather / Wind ---
function renderLightningBanner() {
  const banner = $('lightning-delay-banner');
  const txt = $('lightning-banner-text');
  if (!banner || !txt) return;
  const remSec = Math.max(0, Math.ceil((lightningExpiresAtMs - Date.now()) / 1000));
  if (remSec <= 0) {
    banner.classList.add('hidden');
    if (lightningTickTimer) {
      clearInterval(lightningTickTimer);
      lightningTickTimer = null;
    }
    return;
  }
  banner.classList.remove('hidden');
  const resumeClock = new Date(lightningExpiresAtMs).toLocaleTimeString([], {
    hour: 'numeric',
    minute: '2-digit',
  });
  txt.textContent = `⚡ PIAA / NFHS 30-MIN LIGHTNING DELAY: ${formatClock(remSec)} remaining (Safe resume ≥ ${resumeClock})`;
}

function startOrResetWebLightningDelay(logToFeed = true) {
  stopClock();
  stopPlayClock();
  playToneSequence('horn');
  lightningExpiresAtMs = Date.now() + 30 * 60 * 1000;
  try {
    localStorage.setItem('sideline_lightning_expires_ms', String(lightningExpiresAtMs));
  } catch {
    // Ignored
  }
  if (logToFeed && !isSpectatorReadOnly) {
    appendSystemWebPlay('⚡ 30-Min PIAA / NFHS Lightning Delay Started — Clocks Paused');
    renderBoxScoreAndFeed();
    scheduleCloudAutoSync();
  }
  renderLightningBanner();
  if (!lightningTickTimer) {
    lightningTickTimer = setInterval(() => {
      if (Date.now() >= lightningExpiresAtMs && lightningExpiresAtMs > 0) {
        lightningExpiresAtMs = 0;
        try {
          localStorage.removeItem('sideline_lightning_expires_ms');
        } catch {
          // Ignored
        }
        playToneSequence('whistle');
        showAlert('✓ 30-Minute Lightning Delay Completed — Field Safe to Resume!');
      }
      renderLightningBanner();
    }, 1000);
  }
}

function clearWebLightningDelay() {
  lightningExpiresAtMs = 0;
  try {
    localStorage.removeItem('sideline_lightning_expires_ms');
  } catch {
    // Ignored
  }
  renderLightningBanner();
  showAlert('Cleared Lightning Delay banner.');
}

async function fetchWebSidelineWeather(queryOrCoords = '') {
  let url = '/api/sideline-weather';
  if (typeof queryOrCoords === 'string' && queryOrCoords.trim()) {
    url += `?q=${encodeURIComponent(queryOrCoords.trim())}`;
  } else if (queryOrCoords && typeof queryOrCoords === 'object' && Number.isFinite(queryOrCoords.lat)) {
    url += `?lat=${queryOrCoords.lat.toFixed(4)}&lon=${queryOrCoords.lon.toFixed(4)}`;
  }
  const resp = await fetch(url);
  if (!resp.ok) throw new Error(`HTTP ${resp.status}`);
  const wx = await resp.json();
  activeSidelineWeather = wx;
  try {
    localStorage.setItem('sideline_last_weather_q', typeof queryOrCoords === 'string' ? queryOrCoords : '');
  } catch {
    // Ignored
  }
  const wxBtn = $('btn-open-weather-lightning');
  if (wxBtn && Number.isFinite(Number(wx.tempF))) {
    wxBtn.textContent = `⚡ ${wx.tempF}°F • 💨${wx.windMph}mph ${wx.windCardinal}`;
  }
  renderGridironSvg();
  return wx;
}

function openWeatherAndLightningModal() {
  const body = openOverachieverModal(
    '⚡ Sideline Weather, Turf Wind & 30m Lightning Delay',
    'Live Open-Meteo stadium weather, rotated SVG wind compass on the turf field, PIAA heat-index tiers & mandatory 30-minute lightning timer'
  );
  if (!body) return;

  const savedCity =
    (typeof localStorage !== 'undefined' && localStorage.getItem('sideline_last_weather_q')) ||
    'Reading, PA';
  const remSec = Math.max(0, Math.ceil((lightningExpiresAtMs - Date.now()) / 1000));

  const lightCard = document.createElement('div');
  lightCard.className = 'saved-item-card';
  lightCard.innerHTML = `
    <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;flex-wrap:wrap;">
      <div>
        <strong>⚡ Mandatory 30-Minute PIAA / NFHS Lightning Delay</strong>
        <p class="panel-caption">Auto-pauses Game &amp; Play Clocks immediately and resets to 30:00 on every new flash or thunderclap.</p>
      </div>
      <span class="sync-chip ${remSec > 0 ? 'unsaved' : 'synced'}">${remSec > 0 ? `ACTIVE • ${formatClock(remSec)}` : 'CLEAR'}</span>
    </div>
    <div style="display:flex;gap:8px;flex-wrap:wrap;margin-top:6px;">
      <button type="button" id="btn-modal-start-lightning" class="primary-btn">
        ${remSec > 0 ? '⚡ New Thunder / Flash (Reset 30:00)' : '⚡ Start 30:00 Lightning Delay'}
      </button>
      ${remSec > 0 ? `<button type="button" id="btn-modal-clear-lightning" class="secondary-btn">✓ All Clear</button>` : ''}
    </div>
  `;
  lightCard.querySelector('#btn-modal-start-lightning').addEventListener('click', () => {
    startOrResetWebLightningDelay(true);
    openWeatherAndLightningModal();
  });
  lightCard.querySelector('#btn-modal-clear-lightning')?.addEventListener('click', () => {
    clearWebLightningDelay();
    openWeatherAndLightningModal();
  });
  body.appendChild(lightCard);

  const wxCard = document.createElement('div');
  wxCard.className = 'saved-item-card';
  const wx = activeSidelineWeather;
  wxCard.innerHTML = `
    <strong>💨 Live Stadium Weather &amp; Turf Wind Vector</strong>
    <div style="display:flex;gap:8px;flex-wrap:wrap;margin-top:6px;">
      <input id="inp-wx-city" type="text" value="${escapeXml(wx?.locationLabel || savedCity)}" placeholder="City or Stadium (e.g. Reading, PA or Exeter, PA)" style="flex:1;min-width:200px;padding:8px 12px;border-radius:12px;" />
      <button type="button" id="btn-wx-fetch" class="primary-btn">Load Weather &amp; Wind</button>
      <button type="button" id="btn-wx-gps" class="secondary-btn">📍 Use Field GPS</button>
    </div>
    <div id="wx-modal-readout" style="margin-top:10px;">
      ${
        wx
          ? `
        <div style="padding:10px 12px;border-radius:14px;background:rgba(255,255,255,0.05);display:flex;flex-direction:column;gap:4px;">
          <div><strong>${escapeXml(wx.locationLabel)}</strong> • ${escapeXml(wx.weatherText || '')}</div>
          <div style="font-size:1.15rem;font-weight:800;">${wx.tempF}°F <span style="font-size:0.88rem;font-weight:600;opacity:0.82;">(Feels like ${wx.feelsLikeF}°F • Humidity ${wx.humidity}%)</span></div>
          <div>💨 Wind: <strong>${wx.windMph} mph ${escapeXml(wx.windCardinal)}</strong> (Gusts ${wx.windGustMph ?? wx.windMph} mph • ${wx.windDeg}°) — <em>Rendered live on turf field!</em></div>
          <div style="margin-top:4px;font-weight:700;color:${wx.heatTier === 'normal' ? '#4ADE80' : '#F5B324'};">${escapeXml(wx.heatBadge || '')}</div>
        </div>`
          : `<p class="panel-caption">Tap <strong>Load Weather &amp; Wind</strong> to plot live wind speed &amp; direction directly on the football field.</p>`
      }
    </div>
  `;
  wxCard.querySelector('#btn-wx-fetch').addEventListener('click', async () => {
    const q = wxCard.querySelector('#inp-wx-city').value.trim() || 'Reading, PA';
    wxCard.querySelector('#wx-modal-readout').innerHTML = `<p class="panel-caption">Fetching live stadium weather for ${escapeXml(q)}...</p>`;
    try {
      await fetchWebSidelineWeather(q);
      openWeatherAndLightningModal();
    } catch (err) {
      wxCard.querySelector('#wx-modal-readout').innerHTML = `<p class="panel-caption">Weather lookup unavailable: ${escapeXml(err.message || err)}</p>`;
    }
  });
  wxCard.querySelector('#btn-wx-gps').addEventListener('click', () => {
    if (!navigator.geolocation) {
      showAlert('Browser GPS unavailable — enter your town or stadium name instead.');
      return;
    }
    wxCard.querySelector('#wx-modal-readout').innerHTML = `<p class="panel-caption">Reading stadium GPS coordinates...</p>`;
    navigator.geolocation.getCurrentPosition(
      async (pos) => {
        try {
          await fetchWebSidelineWeather({ lat: pos.coords.latitude, lon: pos.coords.longitude });
          openWeatherAndLightningModal();
        } catch {
          wxCard.querySelector('#wx-modal-readout').innerHTML = `<p class="panel-caption">Could not fetch GPS weather.</p>`;
        }
      },
      () => {
        wxCard.querySelector('#wx-modal-readout').innerHTML = `<p class="panel-caption">Location permission denied — type any city or town above.</p>`;
      },
      { timeout: 6000 }
    );
  });
  body.appendChild(wxCard);
}

// --- Pillar 2: Youth & BAYFL 6-Play Minimum-Play (MPR) & Tweener (>50% Varsity) Tracker ---
function getTrackedMprAthletes() {
  const names = new Set();
  for (const p of familyRoster) {
    const label = p.jersey ? `${p.name} #${p.jersey}` : p.name;
    if (label) names.add(label);
  }
  for (const k of Object.keys(game.playerSnaps || {})) {
    if (k) names.add(k);
  }
  for (const k of Object.keys(game.playerVarsitySnaps || {})) {
    if (k) names.add(k);
  }
  return [...names];
}

function checkFourthQuarterMprAlert() {
  const athletes = getTrackedMprAthletes();
  if (athletes.length === 0) return;
  const underSix = athletes.filter((a) => (Number(game.playerSnaps?.[a]) || 0) < 6);
  if (underSix.length > 0) {
    showAlert(
      `⚠ 4th Quarter Minimum-Play Alert: ${underSix.length} tracked ${underSix.length === 1 ? 'athlete is' : 'athletes are'} still under 6 plays (${underSix.slice(0, 3).join(', ')})! Tap ✓ 6-Play MPR.`
    );
  }
}

function openMinimumPlayModal() {
  const body = openOverachieverModal(
    '✓ 6-Play Minimum-Play (BAYFL MPR) & Tweener Tracker',
    'Track mandatory 6-play youth participation, BAYFL Flag 2-TD/half caps, and BAYFL Tweener (>50% Varsity snaps = JV ineligible)'
  );
  if (!body) return;

  if (!game.playerSnaps || typeof game.playerSnaps !== 'object') game.playerSnaps = {};
  if (!game.playerVarsitySnaps || typeof game.playerVarsitySnaps !== 'object') {
    game.playerVarsitySnaps = {};
  }

  const totalScrimmagePlays = Math.max(
    1,
    game.plays.filter((p) => p && !String(p.label || '').startsWith('⏱')).length
  );
  const athletes = getTrackedMprAthletes();
  const metCount = athletes.filter((a) => (Number(game.playerSnaps[a]) || 0) >= 6).length;

  const summaryCard = document.createElement('div');
  summaryCard.className = 'saved-item-card';
  summaryCard.innerHTML = `
    <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;flex-wrap:wrap;">
      <strong>Compliance Progress: ${metCount} / ${athletes.length} Athletes at 6+ Plays</strong>
      <button type="button" id="btn-mpr-all-plus1" class="secondary-btn">+1 Snap to All Listed</button>
    </div>
    <div style="display:flex;gap:8px;flex-wrap:wrap;margin-top:8px;">
      <input id="inp-mpr-add-athlete" type="text" maxlength="44" placeholder="Quick-add player (e.g. Mason #24)..." style="flex:1;min-width:190px;padding:7px 11px;border-radius:10px;" />
      <button type="button" id="btn-mpr-add-athlete" class="primary-btn">+ Track Player</button>
    </div>
  `;
  summaryCard.querySelector('#btn-mpr-all-plus1').addEventListener('click', () => {
    if (isSpectatorReadOnly) return;
    athletes.forEach((a) => {
      game.playerSnaps[a] = (Number(game.playerSnaps[a]) || 0) + 1;
    });
    renderQuickPlayerChips();
    openMinimumPlayModal();
  });
  summaryCard.querySelector('#btn-mpr-add-athlete').addEventListener('click', () => {
    if (isSpectatorReadOnly) return;
    const val = summaryCard.querySelector('#inp-mpr-add-athlete').value.trim();
    if (!val) return;
    if (game.playerSnaps[val] == null) game.playerSnaps[val] = 1;
    renderQuickPlayerChips();
    openMinimumPlayModal();
  });
  body.appendChild(summaryCard);

  if (athletes.length === 0) {
    const empty = document.createElement('div');
    empty.className = 'empty-state';
    empty.textContent =
      'Add players above (or in the Players tab) to track their 6-play minimum participation and BAYFL Tweener varsity snap percentage.';
    body.appendChild(empty);
    return;
  }

  athletes.forEach((tag) => {
    const snaps = Number(game.playerSnaps[tag]) || 0;
    const vSnaps = Number(game.playerVarsitySnaps[tag]) || 0;
    const vPct = Math.min(100, Math.round((vSnaps / Math.max(1, totalScrimmagePlays, vSnaps)) * 100));
    const overTweener = vSnaps > 0 && vSnaps * 2 > Math.max(totalScrimmagePlays, vSnaps);
    const halfTds = game.levelId === 'bayfl_flag' ? getWebPlayerHalfTdCount(game, tag) : 0;

    const row = document.createElement('div');
    row.className = 'saved-item-card';
    row.innerHTML = `
      <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;flex-wrap:wrap;">
        <div>
          <strong>${escapeXml(tag)}</strong>
          ${
            game.levelId === 'bayfl_flag'
              ? `<span class="pixel-badge" style="margin-left:6px;">${halfTds >= 2 ? '🔒 2/2 Half TD Cap' : `${halfTds}/2 Half TDs`}</span>`
              : ''
          }
        </div>
        <span class="sync-chip ${snaps >= 6 ? 'synced' : 'unsaved'}">
          ${snaps >= 6 ? `✓ ${snaps}/6 PLAYS MET` : `⚠ ${snaps}/6 (Needs ${6 - snaps})`}
        </span>
      </div>
      ${
        vSnaps > 0
          ? `<div class="panel-caption" style="color:${overTweener ? '#ff5c6c' : '#F5B324'};font-weight:700;">
              BAYFL Tweener Varsity Snaps: ${vSnaps} (~${vPct}% of ${Math.max(totalScrimmagePlays, vSnaps)} plays) ${overTweener ? '• 🚨 >50% VARSITY — INELIGIBLE FOR JV GAME' : '• ✓ Eligible for JV (≤50%)'}
            </div>`
          : ''
      }
      <div style="display:flex;gap:6px;flex-wrap:wrap;margin-top:4px;">
        <button type="button" class="primary-btn btn-snap-plus">+1 Snap</button>
        <button type="button" class="secondary-btn btn-snap-minus">−1</button>
        <button type="button" class="secondary-btn btn-vsnap-plus">+1 Tweener Varsity Snap</button>
      </div>
    `;
    row.querySelector('.btn-snap-plus').addEventListener('click', () => {
      if (isSpectatorReadOnly) return;
      game.playerSnaps[tag] = snaps + 1;
      renderQuickPlayerChips();
      openMinimumPlayModal();
    });
    row.querySelector('.btn-snap-minus').addEventListener('click', () => {
      if (isSpectatorReadOnly) return;
      game.playerSnaps[tag] = Math.max(0, snaps - 1);
      renderQuickPlayerChips();
      openMinimumPlayModal();
    });
    row.querySelector('.btn-vsnap-plus').addEventListener('click', () => {
      if (isSpectatorReadOnly) return;
      game.playerSnaps[tag] = Math.max(snaps + 1, vSnaps + 1);
      game.playerVarsitySnaps[tag] = vSnaps + 1;
      renderQuickPlayerChips();
      openMinimumPlayModal();
    });
    body.appendChild(row);
  });
}

// --- Pillar 3: Guided Pregame Coin Toss & Automatic 2nd-Half Defer Memory ---
function openCoinTossModal() {
  if (isSpectatorReadOnly) return;
  const body = openOverachieverModal(
    '🪙 Official Pregame Coin Toss & 2nd-Half Auto-Defer',
    'Flip a virtual coin, record Receive vs Defer, and let Sideline Autopilot automatically spot the 2nd-half kickoff receiver at Halftime'
  );
  if (!body) return;

  let winnerSide = game.coinTossWinner === 'home' ? 'home' : 'away';
  let deferred = game.coinTossWinner ? Boolean(game.coinTossDeferred) : true;
  let lastFlipText = 'Tap Flip Coin below for a random Heads / Tails call!';

  const renderTossUi = () => {
    const winnerName = winnerSide === 'away' ? game.awayName : game.homeName;
    const otherSide = winnerSide === 'away' ? 'home' : 'away';
    const h1Side = deferred ? otherSide : winnerSide;
    const h2Side = h1Side === 'away' ? 'home' : 'away';
    const h1Name = h1Side === 'away' ? game.awayName : game.homeName;
    const h2Name = h2Side === 'away' ? game.awayName : game.homeName;

    body.innerHTML = `
      <div class="saved-item-card" style="text-align:center;">
        <div id="coin-flip-display" style="font-size:1.35rem;font-weight:900;color:#F5B324;margin-bottom:8px;">${escapeXml(lastFlipText)}</div>
        <div>
          <button type="button" id="btn-flip-coin-now" class="primary-btn">🪙 Flip Official Coin</button>
        </div>
      </div>

      <div class="saved-item-card">
        <strong>1. Coin Toss Winner</strong>
        <div style="display:flex;gap:8px;flex-wrap:wrap;margin-top:6px;">
          <button type="button" id="btn-toss-win-away" class="${winnerSide === 'away' ? 'primary-btn' : 'secondary-btn'}">${escapeXml(game.awayName)} (Away)</button>
          <button type="button" id="btn-toss-win-home" class="${winnerSide === 'home' ? 'primary-btn' : 'secondary-btn'}">${escapeXml(game.homeName)} (Home)</button>
        </div>

        <strong style="margin-top:10px;display:block;">2. ${escapeXml(winnerName)}'s Election</strong>
        <div style="display:flex;gap:8px;flex-wrap:wrap;margin-top:6px;">
          <button type="button" id="btn-toss-defer" class="${deferred ? 'primary-btn' : 'secondary-btn'}">Defer Choice to 2nd Half</button>
          <button type="button" id="btn-toss-receive" class="${!deferred ? 'primary-btn' : 'secondary-btn'}">Receive Opening Kickoff</button>
        </div>

        <div class="panel-caption" style="margin-top:10px;padding:8px 10px;border-radius:10px;background:rgba(255,255,255,0.05);">
          • <strong>1st Half Offense:</strong> ${escapeXml(h1Name)}<br/>
          • <strong>2nd Half Offense (Auto-Spotted at Halftime):</strong> ${escapeXml(h2Name)}
        </div>

        <div style="margin-top:10px;">
          <button type="button" id="btn-apply-coin-toss" class="primary-btn">✓ Apply Coin Toss &amp; Spot 1st-Half Ball</button>
        </div>
      </div>
    `;

    body.querySelector('#btn-flip-coin-now').addEventListener('click', () => {
      playToneSequence('whistle');
      const isHeads = Math.random() < 0.5;
      lastFlipText = isHeads ? '🪙 HEADS!' : '🪙 TAILS!';
      renderTossUi();
    });
    body.querySelector('#btn-toss-win-away').addEventListener('click', () => {
      winnerSide = 'away';
      renderTossUi();
    });
    body.querySelector('#btn-toss-win-home').addEventListener('click', () => {
      winnerSide = 'home';
      renderTossUi();
    });
    body.querySelector('#btn-toss-defer').addEventListener('click', () => {
      deferred = true;
      renderTossUi();
    });
    body.querySelector('#btn-toss-receive').addEventListener('click', () => {
      deferred = false;
      renderTossUi();
    });
    body.querySelector('#btn-apply-coin-toss').addEventListener('click', () => {
      pushUndoSnapshot();
      const lvl = getLevelById(game.levelId);
      game.coinTossWinner = winnerSide;
      game.coinTossDeferred = deferred;
      game.openingReceiver = h1Side;
      spotNewDrive(h1Side, lvl);
      appendSystemWebPlay(
        `🪙 Coin Toss: ${winnerName} won & ${deferred ? 'DEFERRED' : 'chose to RECEIVE'} (${h1Name} 1H • ${h2Name} 2H)`
      );
      closeOverachieverModal();
      renderAll();
      scheduleCloudAutoSync();
      showAlert(`Coin Toss saved! ${h1Name} spotted for 1st Half; ${h2Name} will auto-receive 2nd Half.`);
    });
  };

  renderTossUi();
}

// --- Pillar 5: Live Family Bleacher QR Cast (Broadcaster + ?cast=XXXXXX Spectator) ---
function ensureWebCastCredentials() {
  if (webCastRoom && webCastToken) return;
  const alphabet = 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789';
  const randStr = (len) =>
    Array.from({ length: len }, () => alphabet[Math.floor(Math.random() * alphabet.length)]).join('');
  try {
    webCastRoom = localStorage.getItem('sideline_web_cast_room') || '';
    webCastToken = localStorage.getItem('sideline_web_cast_token') || '';
    if (webCastRoom.length < 4 || webCastToken.length < 8) {
      webCastRoom = randStr(6);
      webCastToken = randStr(16);
      localStorage.setItem('sideline_web_cast_room', webCastRoom);
      localStorage.setItem('sideline_web_cast_token', webCastToken);
    }
  } catch {
    webCastRoom = webCastRoom || randStr(6);
    webCastToken = webCastToken || randStr(16);
  }
}

async function pushWebBleacherCastNow(commentaryText = '', stingerType = '') {
  if (!webCastEnabled || isSpectatorReadOnly) return;
  ensureWebCastCredentials();
  try {
    const payload = {
      roomCode: webCastRoom,
      writeToken: webCastToken,
      gameState: game,
    };
    if (commentaryText) payload.commentaryText = String(commentaryText).trim().slice(0, 240);
    if (stingerType) payload.stingerType = String(stingerType).trim();
    const resp = await fetch('/api/bleacher-cast', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(payload),
    });
    if (resp.ok) {
      const data = await resp.json();
      if (data.reactions) {
        webCastReactions = data.reactions;
      }
      const castBtn = $('btn-open-bleacher-cast');
      if (castBtn) {
        const cheers = webCastReactions.total ? ` • 🎉${webCastReactions.total}` : '';
        castBtn.textContent = `📺 Casting: ${webCastRoom}${cheers}`;
      }
    }
  } catch {
    // Offline tolerant — next play will push latest snapshot
  }
}

function scheduleWebBleacherCastSync() {
  if (!webCastEnabled || isSpectatorReadOnly) return;
  if (webCastDebounceTimer) clearTimeout(webCastDebounceTimer);
  webCastDebounceTimer = setTimeout(() => {
    pushWebBleacherCastNow();
  }, 350);
}

function openBleacherCastModal() {
  ensureWebCastCredentials();
  const body = openOverachieverModal(
    '📺 Live Family Bleacher QR Cast & Booth Audio',
    'Parents & grandparents scan this QR code for a zero-login live scoreboard, tap 👏 🔥 🏈 📣 cheers, and hear live booth commentary!'
  );
  if (!body) return;

  const shareUrl = `${window.location.origin}/?cast=${encodeURIComponent(webCastRoom)}`;
  const qrSvg = renderQrSvgMarkup(shareUrl, 196);
  const recentCheers = (webCastReactions.recent || [])
    .slice(0, 5)
    .map((r) => `${r.emoji} ${escapeXml(r.sender || 'Fan')}`)
    .join('  •  ');

  const card = document.createElement('div');
  card.className = 'saved-item-card';
  card.innerHTML = `
    <div style="display:flex;gap:18px;align-items:center;flex-wrap:wrap;">
      <div style="flex:0 0 auto;">${qrSvg}</div>
      <div style="flex:1;min-width:220px;display:flex;flex-direction:column;gap:8px;">
        <div>
          <span class="pixel-badge">${webCastEnabled ? `🔴 LIVE ROOM: ${escapeXml(webCastRoom)}` : `ROOM READY: ${escapeXml(webCastRoom)}`}</span>
        </div>
        <div style="font-size:0.9rem;">Scan with any iPhone or Android camera — <strong>no login or app install needed</strong> in the bleachers!</div>
        <input type="text" readonly value="${escapeXml(shareUrl)}" style="width:100%;padding:8px 10px;border-radius:10px;font-size:0.84rem;" />
        <div style="display:flex;gap:8px;flex-wrap:wrap;">
          <button type="button" id="btn-toggle-web-cast" class="${webCastEnabled ? 'secondary-btn' : 'primary-btn'}">
            ${webCastEnabled ? 'Stop Broadcasting' : 'Start Live Bleacher Cast'}
          </button>
          <button type="button" id="btn-open-cast-pickem" class="photo-glass-btn photo-glass-btn--gold">Family Pick'em Board</button>
          <button type="button" id="btn-copy-web-cast" class="secondary-btn">Copy Link</button>
          <button type="button" id="btn-new-web-cast-code" class="ghost-dark-btn">New Room Code</button>
        </div>
        <div class="panel-caption">
          Bleacher Cheers: Clap ${webCastReactions.clap || 0} • Fire ${webCastReactions.fire || 0} • TD ${webCastReactions.football || 0} • Cheer ${webCastReactions.cheer || 0}
          ${recentCheers ? `<br/>Latest: ${recentCheers}` : ''}
        </div>
      </div>
    </div>

    <div style="margin-top:12px;padding-top:12px;border-top:1px solid rgba(255,255,255,0.1);">
      <strong style="color:#FCC934;">Live Sportscaster Audio to Bleacher Phones</strong>
      <p class="panel-caption">Spectators who toggle <strong>Audio: ON</strong> hear touchdowns, organ stingers &amp; your live booth voice callouts.</p>
      <div style="display:flex;gap:8px;flex-wrap:wrap;margin-top:6px;">
        <input id="inp-cast-booth-callout" type="text" maxlength="200" placeholder="Custom booth callout (e.g. Great TD grab by Leo #12!)" style="flex:1;min-width:210px;padding:7px 10px;border-radius:10px;" />
        <button type="button" id="btn-send-booth-callout" class="primary-btn">Broadcast to Stands</button>
      </div>
      <div style="display:flex;gap:6px;flex-wrap:wrap;margin-top:8px;">
        <button type="button" id="btn-cast-stinger-charge" class="secondary-btn">Organ CHARGE!</button>
        <button type="button" id="btn-cast-stinger-td" class="secondary-btn">TD Roar</button>
        <button type="button" id="btn-cast-stinger-bell" class="secondary-btn">3rd-Down Bell</button>
      </div>
    </div>
  `;
  card.querySelector('#btn-open-cast-pickem')?.addEventListener('click', async () => {
    if (!webCastEnabled) {
      webCastEnabled = true;
      await pushWebBleacherCastNow();
    }
    const candidates = familyRoster.map((p) => (p.jersey ? `${p.name} #${p.jersey}` : p.name));
    openFamilyBleacherPickemModal(webCastRoom, game, openOverachieverModal, candidates);
  });
  card.querySelector('#btn-toggle-web-cast').addEventListener('click', async () => {
    webCastEnabled = !webCastEnabled;
    const castBtn = $('btn-open-bleacher-cast');
    if (webCastEnabled) {
      await pushWebBleacherCastNow();
      showAlert(`Live Bleacher Cast ON (Room ${webCastRoom})! Have family scan the QR code.`);
    } else if (castBtn) {
      castBtn.textContent = 'Bleacher QR Cast';
    }
    openBleacherCastModal();
  });
  card.querySelector('#btn-copy-web-cast').addEventListener('click', async () => {
    if (!webCastEnabled) {
      webCastEnabled = true;
      await pushWebBleacherCastNow();
    }
    try {
      await navigator.clipboard.writeText(shareUrl);
      showAlert('Copied Live Bleacher Cast URL to clipboard!');
    } catch {
      // Input remains selectable
    }
    openBleacherCastModal();
  });
  card.querySelector('#btn-new-web-cast-code').addEventListener('click', async () => {
    try {
      localStorage.removeItem('sideline_web_cast_room');
      localStorage.removeItem('sideline_web_cast_token');
    } catch {
      // Ignored
    }
    webCastRoom = '';
    webCastToken = '';
    webCastReactions = { clap: 0, fire: 0, football: 0, cheer: 0, total: 0, recent: [] };
    ensureWebCastCredentials();
    if (webCastEnabled) await pushWebBleacherCastNow();
    openBleacherCastModal();
  });
  const sendBoothAudio = async (txt, stinger) => {
    if (!webCastEnabled) webCastEnabled = true;
    await pushWebBleacherCastNow(txt, stinger);
    if (stinger === 'charge') playWebStadiumOrganCharge();
    else if (stinger === 'td') playWebCrowdTouchdownRoar();
    else if (stinger === 'bell') playWebThirdDownBell();
    if (txt) speakWebPaText(txt);
    showAlert('🎙 Broadcasted live sportscaster audio to Bleacher QR spectators!');
  };
  card.querySelector('#btn-send-booth-callout').addEventListener('click', () => {
    const inp = card.querySelector('#inp-cast-booth-callout');
    const txt =
      inp.value.trim() ||
      `${game.awayName} ${game.awayScore}, ${game.homeName} ${game.homeScore}! ${formatDownAndDistance()}.`;
    inp.value = '';
    sendBoothAudio(txt, 'whistle');
  });
  card.querySelector('#btn-cast-stinger-charge').addEventListener('click', () =>
    sendBoothAudio("Let's hear it from the bleachers! Charge!", 'charge')
  );
  card.querySelector('#btn-cast-stinger-td').addEventListener('click', () =>
    sendBoothAudio(`Touchdown! ${buildScoreCalloutSpeech(game)}`, 'td')
  );
  card.querySelector('#btn-cast-stinger-bell').addEventListener('click', () => {
    const off = game.possession === 'away' ? game.awayName : game.homeName;
    sendBoothAudio(`Big third down coming up for ${off}!`, 'bell');
  });
  body.appendChild(card);
}

function playReceivedBleacherCommentary(comm) {
  if (!bleacherLiveAudioEnabled || !comm) return;
  if (comm.stinger === 'charge') playWebStadiumOrganCharge();
  else if (comm.stinger === 'td') playWebCrowdTouchdownRoar();
  else if (comm.stinger === 'bell') playWebThirdDownBell();
  else if (comm.stinger === 'whistle') playToneSequence('whistle');
  if (comm.text) {
    setTimeout(() => speakWebPaText(comm.text), comm.stinger ? 380 : 40);
  }
}

async function pollBleacherSpectatorOnce() {
  if (!bleacherSpectatorRoom) return;
  try {
    const resp = await fetch(`/api/bleacher-cast?room=${encodeURIComponent(bleacherSpectatorRoom)}`);
    if (!resp.ok) {
      if (resp.status === 404 && $('bleacher-spectator-sub')) {
        $('bleacher-spectator-sub').textContent = `Waiting for Room ${bleacherSpectatorRoom} broadcast from sideline...`;
      }
      return;
    }
    const data = await resp.json();
    if (data && data.gameState) {
      const prevAway = game.awayScore;
      const prevHome = game.homeScore;
      const wasHydrated = lastBleacherCommentarySeq > 0;
      hydrateGameFromDoc(null, data.gameState, true);

      if (data.commentary && Number(data.commentary.seq) > lastBleacherCommentarySeq) {
        const shouldPlay = lastBleacherCommentarySeq > 0 || Date.now() - Number(data.commentary.at || 0) < 12000;
        lastBleacherCommentarySeq = Number(data.commentary.seq);
        if (shouldPlay) {
          playReceivedBleacherCommentary(data.commentary);
        }
      } else if (wasHydrated && bleacherLiveAudioEnabled && (game.awayScore > prevAway || game.homeScore > prevHome)) {
        const awayScored = game.awayScore > prevAway;
        const delta = awayScored ? game.awayScore - prevAway : game.homeScore - prevHome;
        playWebCrowdTouchdownRoar();
        speakWebPaText(
          `${delta >= 6 ? 'Touchdown' : 'Score'} ${awayScored ? game.awayName : game.homeName}! ${buildScoreCalloutSpeech(game)}`
        );
      }

      if ($('bleacher-spectator-title')) {
        $('bleacher-spectator-title').textContent = `📺 Live Bleacher Cast (${bleacherSpectatorRoom}):`;
      }
      if ($('bleacher-spectator-sub')) {
        const tot = data.reactions?.total || 0;
        const boothNote = data.commentary?.text ? ` • 🎙 "${data.commentary.text}"` : '';
        $('bleacher-spectator-sub').textContent = `Live from sideline${tot ? ` • ${tot} cheers` : ''}${boothNote}`;
      }
    }
  } catch {
    // Keep retrying quietly every 3s
  }
}

function startBleacherSpectatorMode(roomCode) {
  bleacherSpectatorRoom = String(roomCode || '')
    .trim()
    .toUpperCase();
  if (!bleacherSpectatorRoom) return;
  isSpectatorReadOnly = true;
  $('bleacher-spectator-banner')?.classList.remove('hidden');
  pollBleacherSpectatorOnce();
  if (bleacherSpectatorPollTimer) clearInterval(bleacherSpectatorPollTimer);
  bleacherSpectatorPollTimer = setInterval(pollBleacherSpectatorOnce, 3000);
}

function stopBleacherSpectatorMode() {
  bleacherSpectatorRoom = '';
  if (bleacherSpectatorPollTimer) {
    clearInterval(bleacherSpectatorPollTimer);
    bleacherSpectatorPollTimer = null;
  }
  isSpectatorReadOnly = false;
  $('bleacher-spectator-banner')?.classList.add('hidden');
  try {
    const cleanUrl = new URL(window.location.href);
    cleanUrl.searchParams.delete('cast');
    window.history.replaceState({}, '', cleanUrl.toString());
  } catch {
    // Ignored
  }
  renderAll();
}

async function sendBleacherSpectatorReaction(kind) {
  const targetRoom = bleacherSpectatorRoom || (webCastEnabled ? webCastRoom : '');
  if (!targetRoom) return;
  triggerPixelHaptics('whistle');
  try {
    const sender = currentUser?.displayName?.split(' ')[0] || 'Bleachers';
    const resp = await fetch('/api/bleacher-cast/react', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ roomCode: targetRoom, kind, sender }),
    });
    if (resp.ok) {
      const data = await resp.json();
      if ($('bleacher-spectator-sub') && data.reactions) {
        $('bleacher-spectator-sub').textContent = `Cheer sent to sideline! (${data.reactions.total} total cheers)`;
      }
    }
  } catch {
    // Ignored
  }
}

// --- Pillar 6: Color-Coded 6-Play QB Wristband Play Designer ---
function openWristbandDesignerModal() {
  const body = openOverachieverModal(
    '📋 6-Play Color-Coded QB Wristband Designer',
    'Draw color-coded routes on the half-field turf and export a printable 1400×980 6-panel QB Wristband Card PNG'
  );
  if (!body) return;

  const renderDesigner = () => {
    const activePlay = wristbandPlays[wristbandActiveIndex] || wristbandPlays[0];
    while (activePlay.routes.length < 5) activePlay.routes.push([]);

    body.innerHTML = `
      <div style="display:flex;gap:6px;flex-wrap:wrap;">
        ${wristbandPlays
          .map(
            (p, idx) => `
          <button type="button" class="${idx === wristbandActiveIndex ? 'primary-btn' : 'secondary-btn'} btn-wb-slot" data-wb-slot="${idx}">
            ${escapeXml(p.name || `Play ${idx + 1}`)}
          </button>`
          )
          .join('')}
      </div>

      <div class="saved-item-card">
        <div style="display:flex;gap:8px;flex-wrap:wrap;">
          <input id="inp-wb-name" type="text" maxlength="24" value="${escapeXml(activePlay.name)}" placeholder="Play Name" style="flex:1;min-width:160px;padding:7px 10px;border-radius:10px;" />
          <select id="sel-wb-formation" style="padding:7px 10px;border-radius:10px;">
            ${['8v8 BAYFL Flag', '5v5 Flag', '7v7 Passing', '11v11 Tackle']
              .map(
                (f) =>
                  `<option value="${escapeXml(f)}" ${activePlay.formation === f ? 'selected' : ''}>${escapeXml(f)}</option>`
              )
              .join('')}
          </select>
        </div>

        <div style="display:flex;gap:6px;flex-wrap:wrap;margin-top:8px;align-items:center;">
          <span class="panel-caption">Route Pen:</span>
          ${WRISTBAND_ROUTE_LABELS.map(
            (lbl, idx) => `
            <button type="button" class="${idx === wristbandRouteIndex ? 'primary-btn' : 'secondary-btn'} btn-wb-pen" data-wb-pen="${idx}" style="border-left:5px solid ${WRISTBAND_ROUTE_COLORS[idx]};">
              ${escapeXml(lbl)}
            </button>`
          ).join('')}
          <button type="button" id="btn-wb-clear-route" class="ghost-dark-btn">Clear Pen</button>
          <button type="button" id="btn-wb-clear-all" class="danger-text-btn">Clear Play</button>
        </div>

        <div style="margin-top:8px;">
          <canvas id="wb-designer-canvas" width="560" height="320" style="width:100%;max-width:560px;height:auto;border-radius:16px;touch-action:none;cursor:crosshair;display:block;margin:0 auto;"></canvas>
        </div>

        <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;flex-wrap:wrap;margin-top:10px;">
          <span class="panel-caption">Auto-saved locally across all 6 wristband slots.</span>
          <button type="button" id="btn-wb-export-png" class="primary-btn">🖼 Export 6-Play Wristband PNG</button>
        </div>
      </div>
    `;

    const canvas = body.querySelector('#wb-designer-canvas');
    const ctx = canvas.getContext('2d');
    const redraw = () => {
      ctx.clearRect(0, 0, canvas.width, canvas.height);
      drawWristbandPanelToCtx(ctx, activePlay, 0, 0, canvas.width, canvas.height, true);
    };
    redraw();

    let drawing = false;
    const toNorm = (ev) => {
      const rect = canvas.getBoundingClientRect();
      const nx = Math.min(0.96, Math.max(0.04, (ev.clientX - rect.left) / rect.width));
      const ny = Math.min(0.95, Math.max(0.05, (ev.clientY - rect.top) / rect.height));
      return [Number(nx.toFixed(3)), Number(ny.toFixed(3))];
    };

    canvas.addEventListener('pointerdown', (ev) => {
      drawing = true;
      canvas.setPointerCapture?.(ev.pointerId);
      activePlay.routes[wristbandRouteIndex] = [toNorm(ev)];
      redraw();
    });
    canvas.addEventListener('pointermove', (ev) => {
      if (!drawing) return;
      const pts = activePlay.routes[wristbandRouteIndex];
      const next = toNorm(ev);
      const last = pts[pts.length - 1];
      if (!last || Math.hypot(next[0] - last[0], next[1] - last[1]) >= 0.035) {
        pts.push(next);
        redraw();
      }
    });
    const finishStroke = () => {
      if (!drawing) return;
      drawing = false;
      saveWebWristbandPlaybook(wristbandPlays);
    };
    canvas.addEventListener('pointerup', finishStroke);
    canvas.addEventListener('pointercancel', finishStroke);

    body.querySelectorAll('[data-wb-slot]').forEach((b) => {
      b.addEventListener('click', () => {
        wristbandActiveIndex = Number(b.getAttribute('data-wb-slot')) || 0;
        renderDesigner();
      });
    });
    body.querySelectorAll('[data-wb-pen]').forEach((b) => {
      b.addEventListener('click', () => {
        wristbandRouteIndex = Number(b.getAttribute('data-wb-pen')) || 0;
        renderDesigner();
      });
    });
    body.querySelector('#inp-wb-name').addEventListener('input', (ev) => {
      activePlay.name = ev.target.value;
      saveWebWristbandPlaybook(wristbandPlays);
    });
    body.querySelector('#sel-wb-formation').addEventListener('change', (ev) => {
      activePlay.formation = ev.target.value;
      saveWebWristbandPlaybook(wristbandPlays);
    });
    body.querySelector('#btn-wb-clear-route').addEventListener('click', () => {
      activePlay.routes[wristbandRouteIndex] = [];
      saveWebWristbandPlaybook(wristbandPlays);
      redraw();
    });
    body.querySelector('#btn-wb-clear-all').addEventListener('click', () => {
      activePlay.routes = [[], [], [], [], []];
      saveWebWristbandPlaybook(wristbandPlays);
      redraw();
    });
    body.querySelector('#btn-wb-export-png').addEventListener('click', () => {
      const teamLabel = scoringTargetSide === 'away' ? game.awayName : game.homeName;
      exportWebWristbandSheetPng(wristbandPlays, teamLabel);
    });
  };

  renderDesigner();
}

function initOverachieverSuite() {
  $('btn-close-overachiever')?.addEventListener('click', closeOverachieverModal);
  $('modal-overachiever')?.addEventListener('click', (ev) => {
    if (ev.target === $('modal-overachiever')) closeOverachieverModal();
  });

  $('btn-open-cointoss')?.addEventListener('click', openCoinTossModal);
  $('btn-open-bleacher-cast')?.addEventListener('click', openBleacherCastModal);
  $('btn-open-weather-lightning')?.addEventListener('click', openWeatherAndLightningModal);
  $('btn-open-mpr')?.addEventListener('click', openMinimumPlayModal);
  $('btn-share-png-card')?.addEventListener('click', () => {
    exportWebBroadcastScoreCardPng(game, getLevelById(game.levelId));
  });
  $('btn-open-wristband')?.addEventListener('click', openWristbandDesignerModal);

  $('btn-lightning-new-strike')?.addEventListener('click', () => startOrResetWebLightningDelay(true));
  $('btn-lightning-clear')?.addEventListener('click', clearWebLightningDelay);

  $('btn-exit-bleacher-cast')?.addEventListener('click', stopBleacherSpectatorMode);
  document.querySelectorAll('[data-bleacher-react]').forEach((btn) => {
    btn.addEventListener('click', () => {
      sendBleacherSpectatorReaction(btn.getAttribute('data-bleacher-react') || 'football');
    });
  });

  // Restore active 30-Minute PIAA Lightning Delay across page refreshes
  try {
    const savedExp = Number(localStorage.getItem('sideline_lightning_expires_ms') || 0);
    if (savedExp > Date.now()) {
      lightningExpiresAtMs = savedExp;
      renderLightningBanner();
      lightningTickTimer = setInterval(renderLightningBanner, 1000);
    }
  } catch {
    // Ignored
  }

  // Quietly load default Sideline Weather & Turf Wind Vector on startup
  const defaultCity =
    (typeof localStorage !== 'undefined' && localStorage.getItem('sideline_last_weather_q')) || '';
  fetchWebSidelineWeather(defaultCity).catch(() => {});

  // Keep Web Bleacher Cast room refreshed every 5s when live clock is running or cheers arrive
  setInterval(() => {
    if (webCastEnabled && !isSpectatorReadOnly) {
      pushWebBleacherCastNow();
    }
  }, 5000);

  // Auto-join ?cast=XXXXXX Bleacher Spectator mode when scanned from Native Pixel or Web QR code!
  if (requestedCastRoomCode) {
    startBleacherSpectatorMode(requestedCastRoomCode);
  }
}

// ============================================================================
// WAVE 2 OVERACHIEVER SUITE (v3.5.0 — PILLARS 1 THROUGH 5 WEB CONTROLLERS)
// ============================================================================
let activeWebHighlightCleanup = null;

function cleanupActiveWebHighlightSession() {
  if (typeof activeWebHighlightCleanup === 'function') {
    activeWebHighlightCleanup();
    activeWebHighlightCleanup = null;
  }
}

function handleWebBracketFinalAutoAdvance() {
  try {
    const note = onWebScoreboardGameFinal(game, savedGames);
    if (note) {
      appendSystemWebPlay(note);
      showAlert(note);
      updateWave2HeaderBadges();
    }
  } catch {
    // Ignored
  }
}

function updateWave2HeaderBadges() {
  const paBtn = $('btn-open-pa-watch');
  if (paBtn) {
    const m = loadWebPaMode();
    const lbl = m === 2 ? '📢 PA: Full' : m === 1 ? '📢 PA: TDs' : '📢 PA';
    paBtn.textContent = `${lbl} & ⌚ Watch`;
  }
  const brBtn = $('btn-open-bracket');
  if (brBtn) {
    const actId = getActiveWebBracketMatchId();
    brBtn.textContent = actId ? `🏆 Bracket: ${actId}` : '🏆 Playoff Bracket';
  }
}

// --- Pillar 1 + Wave 4 Pillar 2: Broadcast Highlight Cam & Madden/Romo Telestrator + 0.5x Slow-Mo ---
function openWebHighlightCamModal() {
  cleanupActiveWebHighlightSession();
  const body = openOverachieverModal(
    '🎥 Highlight Cam & Madden Telestrator (0.5× Slow-Mo)',
    'Draw route arrows or spotlight circles right on the viewfinder! Your telestrator chalk & live ESPN scorebug burn directly onto 1.0× or 0.5× Slow-Mo video!'
  );
  if (!body) return;

  let activeTool = 'arrow'; // 'arrow' | 'circle' | 'freehand' | 'off'
  let activeColor = TELESTRATOR_COLORS[0].hex;
  let slowMoHalfSpeed = false;
  const telestratorStrokes = [];
  let inProgressStroke = null;
  let frozenSlowMoFrameCanvas = null;

  body.innerHTML = `
    <div class="saved-item-card" style="align-items:center;">
      <div id="web-tele-toolbar" style="display:flex;flex-direction:column;gap:6px;width:100%;margin-bottom:8px;"></div>
      <video id="web-hl-video" playsinline muted style="display:none;"></video>
      <canvas id="web-hl-canvas" width="540" height="720" style="width:100%;max-width:340px;height:auto;border-radius:18px;background:#0D1A14;display:block;margin:0 auto;touch-action:none;cursor:crosshair;"></canvas>
      <div id="web-hl-status" class="panel-caption" style="text-align:center;color:#F5B324;font-weight:700;margin-top:6px;">
        Draw telestrator routes on the viewfinder &amp; tap Record 10s or 15s!
      </div>
      <div style="display:flex;gap:8px;flex-wrap:wrap;justify-content:center;margin-top:8px;">
        <button type="button" id="btn-web-hl-cam" class="secondary-btn">📷 Rear Cam</button>
        <button type="button" id="btn-web-hl-rec10" class="primary-btn">🔴 Record 10s</button>
        <button type="button" id="btn-web-hl-rec15" class="primary-btn">🔴 Record 15s</button>
        <button type="button" id="btn-web-hl-png" class="secondary-btn">🖼 Save Still PNG</button>
        <button type="button" id="btn-web-hl-stop" class="ghost-dark-btn hidden">⏹ Stop</button>
      </div>
      <div id="web-hl-share-wrap" class="hidden" style="margin-top:8px;text-align:center;">
        <button type="button" id="btn-web-hl-share" class="primary-btn">📤 Share / Download Highlight Video</button>
      </div>
    </div>
  `;

  const teleBar = body.querySelector('#web-tele-toolbar');
  const renderTeleToolbar = () => {
    const tools = [
      ['arrow', '↗ Route Arrow'],
      ['circle', '◯ Spotlight'],
      ['freehand', '✎ Freehand'],
      ['off', '✋ Off'],
    ];
    teleBar.innerHTML = `
      <div style="display:flex;gap:6px;flex-wrap:wrap;justify-content:center;">
        ${tools
          .map(
            ([id, lbl]) =>
              `<button type="button" data-tele-tool="${id}" class="${activeTool === id ? 'primary-btn' : 'secondary-btn'}" style="padding:5px 10px;font-size:0.78rem;">${lbl}</button>`
          )
          .join('')}
        <button type="button" id="btn-tele-slowmo" class="${slowMoHalfSpeed ? 'primary-btn' : 'secondary-btn'}" style="padding:5px 10px;font-size:0.78rem;">
          ${slowMoHalfSpeed ? '🐢 0.5× Slow-Mo: ON' : '▶ 1.0× Speed (Tap 0.5×)'}
        </button>
      </div>
      <div style="display:flex;gap:6px;flex-wrap:wrap;justify-content:center;">
        ${TELESTRATOR_COLORS.map(
          (c) =>
            `<button type="button" data-tele-col="${c.hex}" class="${activeColor === c.hex ? 'primary-btn' : 'secondary-btn'}" style="padding:5px 10px;font-size:0.78rem;border-left:5px solid ${c.hex};">${c.label}</button>`
        ).join('')}
        <button type="button" id="btn-tele-undo" class="ghost-dark-btn" style="padding:5px 10px;font-size:0.78rem;">↶ Undo</button>
        <button type="button" id="btn-tele-clear" class="danger-text-btn" style="padding:5px 10px;font-size:0.78rem;">✕ Clear</button>
      </div>
    `;
    teleBar.querySelectorAll('[data-tele-tool]').forEach((b) => {
      b.addEventListener('click', () => {
        activeTool = b.getAttribute('data-tele-tool') || 'arrow';
        renderTeleToolbar();
      });
    });
    teleBar.querySelectorAll('[data-tele-col]').forEach((b) => {
      b.addEventListener('click', () => {
        activeColor = b.getAttribute('data-tele-col') || '#FCC934';
        if (activeTool === 'off') activeTool = 'arrow';
        renderTeleToolbar();
      });
    });
    teleBar.querySelector('#btn-tele-slowmo').addEventListener('click', () => {
      slowMoHalfSpeed = !slowMoHalfSpeed;
      renderTeleToolbar();
    });
    teleBar.querySelector('#btn-tele-undo').addEventListener('click', () => {
      telestratorStrokes.pop();
    });
    teleBar.querySelector('#btn-tele-clear').addEventListener('click', () => {
      telestratorStrokes.length = 0;
      inProgressStroke = null;
    });
  };
  renderTeleToolbar();

  const video = body.querySelector('#web-hl-video');
  const canvas = body.querySelector('#web-hl-canvas');
  const ctx = canvas.getContext('2d');
  const statusEl = body.querySelector('#web-hl-status');
  const stopBtn = body.querySelector('#web-hl-stop');
  const shareWrap = body.querySelector('#web-hl-share-wrap');

  const toNorm = (ev) => {
    const r = canvas.getBoundingClientRect();
    return [
      Math.max(0.01, Math.min(0.99, (ev.clientX - r.left) / r.width)),
      Math.max(0.01, Math.min(0.99, (ev.clientY - r.top) / r.height)),
    ];
  };
  canvas.addEventListener('pointerdown', (ev) => {
    if (activeTool === 'off') return;
    canvas.setPointerCapture?.(ev.pointerId);
    inProgressStroke = { tool: activeTool, color: activeColor, points: [toNorm(ev)] };
  });
  canvas.addEventListener('pointermove', (ev) => {
    if (!inProgressStroke) return;
    const pt = toNorm(ev);
    if (inProgressStroke.tool === 'circle') {
      inProgressStroke.points[1] = pt;
    } else {
      const last = inProgressStroke.points[inProgressStroke.points.length - 1];
      if (!last || Math.hypot(pt[0] - last[0], pt[1] - last[1]) >= 0.012) {
        inProgressStroke.points.push(pt);
      }
    }
  });
  const endPointer = () => {
    if (inProgressStroke && inProgressStroke.points.length >= 2) {
      telestratorStrokes.push(inProgressStroke);
    }
    inProgressStroke = null;
  };
  canvas.addEventListener('pointerup', endPointer);
  canvas.addEventListener('pointercancel', endPointer);

  let mediaStream = null;
  let cameraReady = false;
  let rafId = null;
  let frameTick = 0;
  let mediaRecorder = null;
  let isRec = false;
  let recStopTimer = null;
  let lastVideoBlob = null;
  let lastVideoExt = 'webm';

  const startCamera = async () => {
    if (!navigator.mediaDevices?.getUserMedia) {
      statusEl.textContent = '🏟 Turf Replay + Madden Telestrator ready — draw routes & tap Record!';
      return;
    }
    try {
      if (mediaStream) {
        mediaStream.getTracks().forEach((t) => t.stop());
      }
      mediaStream = await navigator.mediaDevices.getUserMedia({
        video: { facingMode: { ideal: 'environment' }, width: { ideal: 720 }, height: { ideal: 960 } },
        audio: true,
      });
      video.srcObject = mediaStream;
      await video.play();
      cameraReady = true;
      statusEl.textContent = '📷 Live Camera + Madden Telestrator Ready — Draw routes & tap Record!';
    } catch {
      cameraReady = false;
      statusEl.textContent = '🏟 Turf Replay + Telestrator ready (camera permission declined or unavailable).';
    }
  };

  const renderLoop = () => {
    frameTick += slowMoHalfSpeed ? 0.5 : 1;
    if (cameraReady && video.readyState >= 2) {
      if (!slowMoHalfSpeed || Math.floor(frameTick * 2) % 2 === 0 || !frozenSlowMoFrameCanvas) {
        if (!frozenSlowMoFrameCanvas) {
          frozenSlowMoFrameCanvas = document.createElement('canvas');
          frozenSlowMoFrameCanvas.width = canvas.width;
          frozenSlowMoFrameCanvas.height = canvas.height;
        }
        const fctx = frozenSlowMoFrameCanvas.getContext('2d');
        const vw = video.videoWidth || 540;
        const vh = video.videoHeight || 720;
        const scale = Math.max(canvas.width / vw, canvas.height / vh);
        const dw = vw * scale;
        const dh = vh * scale;
        fctx.drawImage(video, (canvas.width - dw) / 2, (canvas.height - dh) / 2, dw, dh);
      }
      ctx.drawImage(frozenSlowMoFrameCanvas, 0, 0);
    } else {
      drawWebAnimatedTurfBackdrop(ctx, canvas.width, canvas.height, frameTick);
    }

    const allStrokes = inProgressStroke
      ? [...telestratorStrokes, inProgressStroke]
      : telestratorStrokes;
    drawWebTelestratorStrokes(ctx, canvas.width, canvas.height, allStrokes);

    drawWebBurnedScorebug(
      ctx,
      canvas.width,
      canvas.height,
      game,
      formatDownAndDistance(),
      formatClock(game.clockSeconds),
      getPeriodShortLabel(game.period, game.totalPeriods),
      isRec
    );
    drawWebFilmRoomBadge(ctx, canvas.width, slowMoHalfSpeed, allStrokes.length > 0);
    rafId = requestAnimationFrame(renderLoop);
  };
  rafId = requestAnimationFrame(renderLoop);
  startCamera();

  const beginRecording = (durationSec) => {
    if (isRec || typeof MediaRecorder === 'undefined') {
      if (typeof MediaRecorder === 'undefined') {
        statusEl.textContent = 'MediaRecorder not supported in this browser.';
      }
      return;
    }
    shareWrap.classList.add('hidden');
    const canvasStream = canvas.captureStream(24);
    if (mediaStream && !slowMoHalfSpeed) {
      mediaStream.getAudioTracks().forEach((at) => canvasStream.addTrack(at));
    }
    const mp4Supported = MediaRecorder.isTypeSupported?.('video/mp4');
    const mimeType = mp4Supported
      ? 'video/mp4'
      : MediaRecorder.isTypeSupported?.('video/webm;codecs=vp9')
        ? 'video/webm;codecs=vp9'
        : 'video/webm';
    lastVideoExt = mp4Supported ? 'mp4' : 'webm';

    const chunks = [];
    mediaRecorder = new MediaRecorder(canvasStream, { mimeType });
    mediaRecorder.ondataavailable = (ev) => {
      if (ev.data && ev.data.size > 0) chunks.push(ev.data);
    };
    mediaRecorder.onstop = () => {
      isRec = false;
      stopBtn.classList.add('hidden');
      lastVideoBlob = new Blob(chunks, { type: mimeType });
      playToneSequence('whistle');
      const modeTag = slowMoHalfSpeed ? '0.5× Slow-Mo Clip' : 'Highlight Clip';
      statusEl.textContent = `✓ ${modeTag} Ready (${Math.round(lastVideoBlob.size / 1024)} KB) — Tap Share / Download below!`;
      shareWrap.classList.remove('hidden');
    };
    isRec = true;
    stopBtn.classList.remove('hidden');
    mediaRecorder.start(250);
    let elapsed = 0;
    const modeLbl = slowMoHalfSpeed ? '0.5× SLOW-MO' : 'HD';
    statusEl.textContent = `🔴 RECORDING ${modeLbl} (0s / ${durationSec}s) — Telestrator + Scorebug Active!`;
    recStopTimer = setInterval(() => {
      elapsed += 1;
      if (elapsed >= durationSec) {
        clearInterval(recStopTimer);
        recStopTimer = null;
        if (mediaRecorder && mediaRecorder.state !== 'inactive') mediaRecorder.stop();
      } else {
        statusEl.textContent = `🔴 RECORDING ${modeLbl} (${elapsed}s / ${durationSec}s) — Telestrator + Scorebug Active!`;
      }
    }, 1000);
  };

  body.querySelector('#btn-web-hl-cam').addEventListener('click', startCamera);
  body.querySelector('#btn-web-hl-rec10').addEventListener('click', () => beginRecording(10));
  body.querySelector('#btn-web-hl-rec15').addEventListener('click', () => beginRecording(15));
  body.querySelector('#btn-web-hl-png').addEventListener('click', () => {
    canvas.toBlob((blob) => {
      if (!blob) return;
      const url = URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = 'SidelineFamily-Telestrator.png';
      document.body.appendChild(a);
      a.click();
      a.remove();
      setTimeout(() => URL.revokeObjectURL(url), 4000);
    }, 'image/png');
  });
  stopBtn.addEventListener('click', () => {
    if (recStopTimer) {
      clearInterval(recStopTimer);
      recStopTimer = null;
    }
    if (mediaRecorder && mediaRecorder.state !== 'inactive') mediaRecorder.stop();
  });
  body.querySelector('#btn-web-hl-share').addEventListener('click', () => {
    if (lastVideoBlob) {
      shareOrDownloadVideoBlob(
        lastVideoBlob,
        lastVideoExt,
        `🏈 ${game.awayName} ${game.awayScore} – ${game.homeScore} ${game.homeName} Highlight`
      );
    }
  });

  activeWebHighlightCleanup = () => {
    if (recStopTimer) clearInterval(recStopTimer);
    if (rafId) cancelAnimationFrame(rafId);
    if (mediaRecorder && mediaRecorder.state !== 'inactive') {
      try {
        mediaRecorder.stop();
      } catch {
        // Ignored
      }
    }
    if (mediaStream) {
      mediaStream.getTracks().forEach((t) => t.stop());
      mediaStream = null;
    }
  };
}

// --- Two-Way Standalone Google Pixel Watch 4 Live Sync (6-Digit PIN) ---
let webWatchSyncEnabled = false;
let webWatchSyncPin = (() => {
  try {
    const saved = localStorage.getItem('sideline_watch4_pin');
    if (saved && /^[0-9]{6}$/.test(saved)) return saved;
  } catch {
    // Ignored
  }
  return String(Math.floor(100000 + Math.random() * 900000));
})();
let webWatchLastSeq = 0;
let webWatchApplyingRemote = false;
let webWatchPollTimer = null;
let webWatchPushTimer = null;

function formatWebWatchPin(pin) {
  const d = String(pin || '000000').replace(/[^0-9]/g, '').padEnd(6, '0').slice(0, 6);
  return `${d.slice(0, 3)}-${d.slice(3)}`;
}

function scheduleWebWatchSyncPush() {
  if (!webWatchSyncEnabled || webWatchApplyingRemote || isSpectatorReadOnly) return;
  if (webWatchPushTimer) clearTimeout(webWatchPushTimer);
  webWatchPushTimer = setTimeout(async () => {
    try {
      const resp = await fetch('/api/watch-sync', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          pin: webWatchSyncPin,
          source: 'web',
          clockRunning: Boolean(clockInterval),
          gameState: game,
        }),
      });
      if (resp.ok) {
        const data = await resp.json();
        if (data.seq > webWatchLastSeq) webWatchLastSeq = data.seq;
      }
    } catch {
      // Ignored offline
    }
  }, 180);
}

function setWebWatchSyncState(enabled, customPin = null) {
  if (customPin && /^[0-9]{6}$/.test(customPin)) {
    webWatchSyncPin = customPin;
    webWatchLastSeq = 0;
    try {
      localStorage.setItem('sideline_watch4_pin', webWatchSyncPin);
    } catch {
      // Ignored
    }
  }
  webWatchSyncEnabled = Boolean(enabled);
  if (webWatchPollTimer) {
    clearInterval(webWatchPollTimer);
    webWatchPollTimer = null;
  }
  if (webWatchSyncEnabled) {
    scheduleWebWatchSyncPush();
    webWatchPollTimer = setInterval(async () => {
      try {
        const resp = await fetch(`/api/watch-sync?pin=${encodeURIComponent(webWatchSyncPin)}`);
        if (!resp.ok) return;
        const data = await resp.json();
        if (data.seq > webWatchLastSeq) {
          webWatchLastSeq = data.seq;
          if (data.source !== 'web' && data.gameState) {
            const prevAway = game.awayScore;
            const prevHome = game.homeScore;
            webWatchApplyingRemote = true;
            try {
              const g = data.gameState;
              game.title = clampString(g.title || game.title, 100, game.title);
              game.levelId = getLevelById(g.levelId || game.levelId).id;
              game.status = g.status || 'live';
              game.awayName = clampString(g.awayName || game.awayName, 40, 'Away');
              game.awayColor = sanitizeHexColor(g.awayColor || g.awayColorHex, game.awayColor);
              game.awayScore = Number(g.awayScore ?? game.awayScore);
              game.awayTimeouts = Number(g.awayTimeouts ?? game.awayTimeouts);
              game.homeName = clampString(g.homeName || game.homeName, 40, 'Home');
              game.homeColor = sanitizeHexColor(g.homeColor || g.homeColorHex, game.homeColor);
              game.homeScore = Number(g.homeScore ?? game.homeScore);
              game.homeTimeouts = Number(g.homeTimeouts ?? game.homeTimeouts);
              game.period = Number(g.period ?? game.period);
              game.totalPeriods = Number(g.totalPeriods ?? game.totalPeriods);
              game.periodMinutes = Number(g.periodMinutes ?? game.periodMinutes);
              game.clockSeconds = Number(g.clockSeconds ?? game.clockSeconds);
              game.possession = g.possession === 'home' ? 'home' : 'away';
              scoringTargetSide = game.possession;
              game.down = Number(g.down ?? game.down);
              game.yardsToGo = Number(g.yardsToGo ?? game.yardsToGo);
              game.ballOn = Number(g.ballOn ?? game.ballOn);
              game.fieldLength = Number(g.fieldLength ?? game.fieldLength);
              if (Array.isArray(g.awayPeriodScores || g.awayPeriods)) {
                game.awayPeriodScores = [...(g.awayPeriodScores || g.awayPeriods)];
              }
              if (Array.isArray(g.homePeriodScores || g.homePeriods)) {
                game.homePeriodScores = [...(g.homePeriodScores || g.homePeriods)];
              }
              if (Array.isArray(g.plays)) {
                game.plays = g.plays;
              }
              if (data.clockRunning && !clockInterval && game.clockSeconds > 0 && game.status !== 'final') {
                toggleClock();
              } else if (!data.clockRunning && clockInterval) {
                stopClock();
              }
              if (game.awayScore > prevAway || game.homeScore > prevHome) {
                const awayScored = game.awayScore > prevAway;
                const delta = awayScored ? game.awayScore - prevAway : game.homeScore - prevHome;
                if (loadWebPaMode() > 0) {
                  playWebCrowdTouchdownRoar();
                  speakWebPaText(
                    `${delta >= 6 ? 'Touchdown' : 'Score'} ${awayScored ? game.awayName : game.homeName}! ${buildScoreCalloutSpeech(game)}`
                  );
                }
              }
              renderAll();
              scheduleCloudAutoSync();
            } finally {
              webWatchApplyingRemote = false;
            }
          }
        }
      } catch {
        // Ignored
      }
    }, 2200);
  }
}

// --- Pillars 2 & 3: Bluetooth Speaker PA Stadium Announcer + Pixel Watch 4 Live Sync & Wrist Ref ---
function openWebPaAndWatchModal() {
  cleanupActiveWebHighlightSession();
  const body = openOverachieverModal(
    '📢 Tailgate PA Announcer & ⌚ Pixel Watch 4 Sync',
    'Pair your standalone Google Pixel Watch 4 app via 6-digit PIN, connect a Bluetooth tailgate PA speaker, or open Circular OLED Wrist Ref Mode!'
  );
  if (!body) return;

  const curMode = loadWebPaMode();
  const watchHaptics = loadWebWatchHapticsEnabled();

  body.innerHTML = `
    <div class="saved-item-card">
      <strong>⌚ Standalone Google Pixel Watch 4 App — Two-Way Live Sync</strong>
      <p class="panel-caption">Enter this 6-digit PIN on your <strong>Pixel Watch 4</strong> so touchdowns, clocks &amp; downs tapped on your wrist update this scoreboard &amp; PA speaker live!</p>
      <div style="font-family:var(--font-mono);font-size:1.55rem;font-weight:800;color:#F5B324;background:#101720;padding:0.55rem 1rem;border-radius:16px;text-align:center;margin:0.4rem 0;">
        PIN: ${escapeXml(formatWebWatchPin(webWatchSyncPin))}
      </div>
      <div style="display:flex;gap:8px;flex-wrap:wrap;margin-top:6px;">
        <button type="button" id="btn-toggle-watch4-sync" class="${webWatchSyncEnabled ? 'primary-btn' : 'secondary-btn'}">
          ${webWatchSyncEnabled ? '✓ Watch 4 Live Sync: ON' : 'Enable Watch 4 Live Sync'}
        </button>
        <button type="button" id="btn-new-watch4-pin" class="secondary-btn">New PIN</button>
        <a href="/downloads/SidelineFamily-PixelWatch4.apk?v=4.1" download="SidelineFamily-PixelWatch4.apk" class="primary-btn" style="text-decoration:none;">
          Download Watch 4 APK (v4.1)
        </a>
      </div>
      <div style="display:flex;gap:8px;flex-wrap:wrap;margin-top:8px;align-items:center;">
        <input type="text" id="input-join-watch4-pin" inputmode="numeric" maxlength="7" placeholder="Or enter 6-digit PIN shown on Watch 4" class="quick-player-input" style="max-width:260px;" />
        <button type="button" id="btn-join-watch4-pin" class="secondary-btn">Pair Watch PIN</button>
      </div>
    </div>

    <div class="saved-item-card">
      <strong>📢 Bluetooth Tailgate PA Stadium Announcer</strong>
      <p class="panel-caption">Automatically announces touchdowns, scorers, turnovers &amp; live score leads over your speaker!</p>
      <div style="display:flex;gap:8px;flex-wrap:wrap;margin-top:6px;">
        <button type="button" data-pa-mode="0" class="${curMode === 0 ? 'primary-btn' : 'secondary-btn'}">🔇 PA Off</button>
        <button type="button" data-pa-mode="1" class="${curMode === 1 ? 'primary-btn' : 'secondary-btn'}">🏈 TDs &amp; Turnovers</button>
        <button type="button" data-pa-mode="2" class="${curMode === 2 ? 'primary-btn' : 'secondary-btn'}">🎙 Full Play-by-Play PA</button>
      </div>
      <strong style="margin-top:10px;display:block;">Live Stadium Soundboard:</strong>
      <div style="display:flex;gap:8px;flex-wrap:wrap;margin-top:6px;">
        <button type="button" id="btn-pa-organ" class="primary-btn">🎺 Organ CHARGE!</button>
        <button type="button" id="btn-pa-roar" class="secondary-btn">📣 Crowd TD Roar</button>
        <button type="button" id="btn-pa-bell" class="secondary-btn">🔔 3rd-Down Bell</button>
        <button type="button" id="btn-pa-call-now" class="secondary-btn">🎙 Call Score Now</button>
      </div>
    </div>

    <div class="saved-item-card">
      <strong>⌚ Browser Circular OLED Wrist Ref Mode &amp; Haptic Timer</strong>
      <p class="panel-caption">Vibrates at 10s Play Clock, 3.0s Flag Pass Clock &amp; 2:00 Warning — or open Circular OLED Wrist Ref Mode in-browser (<code>?watch=1</code>)!</p>
      <div style="display:flex;gap:8px;flex-wrap:wrap;margin-top:6px;">
        <button type="button" id="btn-toggle-watch-haptics" class="${watchHaptics ? 'primary-btn' : 'secondary-btn'}">
          ${watchHaptics ? '✓ Wrist Haptic Ref Alerts: ON' : 'Wrist Haptic Ref Alerts: OFF'}
        </button>
        <button type="button" id="btn-open-circular-wrist" class="secondary-btn">⌚ Open OLED Circular Wrist Preview</button>
      </div>
    </div>
  `;

  body.querySelector('#btn-toggle-watch4-sync').addEventListener('click', () => {
    setWebWatchSyncState(!webWatchSyncEnabled);
    openWebPaAndWatchModal();
  });
  body.querySelector('#btn-new-watch4-pin').addEventListener('click', () => {
    const nextPin = String(Math.floor(100000 + Math.random() * 900000));
    setWebWatchSyncState(webWatchSyncEnabled, nextPin);
    openWebPaAndWatchModal();
  });
  body.querySelector('#btn-join-watch4-pin').addEventListener('click', () => {
    const digits = String(body.querySelector('#input-join-watch4-pin').value || '').replace(/[^0-9]/g, '');
    if (digits.length === 6) {
      setWebWatchSyncState(true, digits);
      openWebPaAndWatchModal();
    } else {
      showAlert('Enter all 6 digits from your Google Pixel Watch 4.');
    }
  });

  body.querySelectorAll('[data-pa-mode]').forEach((btn) => {
    btn.addEventListener('click', () => {
      const m = Number(btn.getAttribute('data-pa-mode')) || 0;
      saveWebPaMode(m);
      updateWave2HeaderBadges();
      if (m > 0) speakWebPaText('Sideline Family Stadium P A Announcer active!');
      openWebPaAndWatchModal();
    });
  });
  body.querySelector('#btn-pa-organ').addEventListener('click', playWebStadiumOrganCharge);
  body.querySelector('#btn-pa-roar').addEventListener('click', playWebCrowdTouchdownRoar);
  body.querySelector('#btn-pa-bell').addEventListener('click', playWebThirdDownBell);
  body.querySelector('#btn-pa-call-now').addEventListener('click', () => {
    const ord = ['First', 'Second', 'Third', 'Fourth'][game.down - 1] || 'First';
    const off = game.possession === 'away' ? game.awayName : game.homeName;
    speakWebPaText(
      `Welcome to ${game.title}! ${buildScoreCalloutSpeech(game)} ${ord} down and ${game.yardsToGo} for ${off}.`
    );
  });
  body.querySelector('#btn-toggle-watch-haptics').addEventListener('click', () => {
    const next = !loadWebWatchHapticsEnabled();
    saveWebWatchHapticsEnabled(next);
    if (next && navigator.vibrate) navigator.vibrate([85, 65, 85]);
    openWebPaAndWatchModal();
  });
  body.querySelector('#btn-open-circular-wrist').addEventListener('click', openCircularWristRefModal);
}

function openCircularWristRefModal() {
  cleanupActiveWebHighlightSession();
  const body = openOverachieverModal(
    '⌚ Circular OLED Wrist Referee Mode',
    'High-contrast 1-handed / smartwatch tile for game clock, snap timer, downs & +6 touchdowns'
  );
  if (!body) return;

  const renderWrist = () => {
    const pcTxt = playClockShowTenths
      ? `${(Math.max(0, playClockTenths) / 10).toFixed(1)}s`
      : `${Math.ceil(Math.max(0, playClockTenths) / 10)}s`;

    body.innerHTML = `
      <div style="width:316px;height:316px;border-radius:999px;background:#05080C;border:3px solid #F5B324;margin:0 auto;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:6px;padding:18px;text-align:center;">
        <span style="font-size:0.72rem;font-weight:800;color:#F5B324;letter-spacing:1.5px;">⌚ WRIST REF</span>
        <div style="font-size:1.05rem;font-weight:800;color:#FFFFFF;">
          ${escapeXml(game.awayName.slice(0, 9).toUpperCase())} ${game.awayScore} — ${game.homeScore} ${escapeXml(game.homeName.slice(0, 9).toUpperCase())}
        </div>
        <div style="font-size:1.35rem;font-weight:900;color:#4ADE80;">
          ${escapeXml(getPeriodShortLabel(game.period, game.totalPeriods))} ${formatClock(game.clockSeconds)} | ${escapeXml(playClockLabel)} ${pcTxt}
        </div>
        <div style="font-size:0.78rem;color:#BAE6FD;font-weight:700;">${escapeXml(formatDownAndDistance())}</div>
        <div style="display:flex;gap:6px;flex-wrap:wrap;justify-content:center;margin-top:4px;">
          <button type="button" id="btn-wrist-clock" class="primary-btn" style="padding:6px 11px;font-size:0.8rem;">${clockInterval ? '⏸ Pause' : '▶ Clock'}</button>
          <button type="button" id="btn-wrist-snap" class="secondary-btn" style="padding:6px 11px;font-size:0.8rem;">${playClockInterval ? '⏹ Snap' : `▶ ${escapeXml(playClockLabel)}`}</button>
          <button type="button" id="btn-wrist-down" class="secondary-btn" style="padding:6px 11px;font-size:0.8rem;">⏭ Down</button>
        </div>
        <div style="display:flex;gap:8px;justify-content:center;margin-top:2px;">
          <button type="button" id="btn-wrist-aw-td" class="primary-btn" style="background:${escapeXml(game.awayColor)};padding:6px 12px;font-size:0.8rem;">+6 Away</button>
          <button type="button" id="btn-wrist-hm-td" class="primary-btn" style="background:${escapeXml(game.homeColor)};padding:6px 12px;font-size:0.8rem;">+6 Home</button>
        </div>
      </div>
    `;

    body.querySelector('#btn-wrist-clock')?.addEventListener('click', () => {
      toggleClock();
      renderWrist();
    });
    body.querySelector('#btn-wrist-snap')?.addEventListener('click', () => {
      togglePlayClock();
      renderWrist();
    });
    body.querySelector('#btn-wrist-down')?.addEventListener('click', () => {
      if (!isSpectatorReadOnly) {
        $('btn-advance-down')?.click();
        if (game.down === 3 && loadWebPaMode() > 0) playWebThirdDownBell();
        renderWrist();
      }
    });
    body.querySelector('#btn-wrist-aw-td')?.addEventListener('click', () => {
      if (!isSpectatorReadOnly) {
        const lvl = getLevelById(game.levelId);
        const td = lvl.scoringPlays.find((p) => p.isTD) || { points: 6, label: 'Touchdown' };
        recordPlay({ side: 'away', points: td.points, label: td.label, isTD: true });
        renderWrist();
      }
    });
    body.querySelector('#btn-wrist-hm-td')?.addEventListener('click', () => {
      if (!isSpectatorReadOnly) {
        const lvl = getLevelById(game.levelId);
        const td = lvl.scoringPlays.find((p) => p.isTD) || { points: 6, label: 'Touchdown' };
        recordPlay({ side: 'home', points: td.points, label: td.label, isTD: true });
        renderWrist();
      }
    });
  };

  renderWrist();
  const wristInterval = setInterval(() => {
    if ($('modal-overachiever')?.classList.contains('hidden')) {
      clearInterval(wristInterval);
      return;
    }
    if (clockInterval || playClockInterval) renderWrist();
  }, 500);
  activeWebHighlightCleanup = () => clearInterval(wristInterval);
}

// --- Pillar 4: Saturday Jamboree & BAYFL Playoff Bracket / Tiebreaker Engine ---
function openWebPlayoffBracketModal() {
  cleanupActiveWebHighlightSession();
  const body = openOverachieverModal(
    '🏆 BAYFL Playoff Bracket, Tiebreakers & Saturday Jamboree',
    'Auto-seeds using official BAYFL Tiebreakers (Standings Pts → Head-to-Head → Fewest Points Allowed) & auto-advances winners on FINAL!'
  );
  if (!body) return;

  let bracket = loadWebPlayoffBracket(savedGames, game);
  const renderBracketUi = () => {
    const activeId = getActiveWebBracketMatchId();
    const formats = [
      ['bayfl_6', 'BAYFL 6-Team (Top-2 Byes)'],
      ['bracket_4', '4-Team Semis'],
      ['bracket_8', '8-Team Quarters'],
      ['jamboree_6', 'Saturday 3-Field Jamboree'],
    ];

    body.innerHTML = `
      <div style="display:flex;gap:6px;flex-wrap:wrap;">
        ${formats
          .map(
            ([id, lbl]) => `
          <button type="button" data-br-fmt="${id}" class="${bracket.format === id ? 'primary-btn' : 'secondary-btn'}">
            ${escapeXml(lbl)}
          </button>`
          )
          .join('')}
      </div>
      <div style="display:flex;gap:8px;flex-wrap:wrap;">
        <button type="button" id="btn-br-reseed" class="secondary-btn">🔄 Re-Seed from Standings</button>
        <button type="button" id="btn-br-png" class="primary-btn">🖼 Share Printable Bracket PNG</button>
      </div>
      <div id="br-matches-list" style="display:flex;flex-direction:column;gap:8px;"></div>
    `;

    const listEl = body.querySelector('#br-matches-list');
    bracket.matches.forEach((m) => {
      const isCur = m.id === activeId;
      const card = document.createElement('div');
      card.className = 'saved-item-card';
      if (isCur) card.style.borderColor = '#F5B324';
      const awStr = `${m.awayName}${m.awayScore >= 0 ? ` [${m.awayScore}]` : ''}`;
      const hmStr = `${m.homeName}${m.homeScore >= 0 ? ` [${m.homeScore}]` : ''}`;
      card.innerHTML = `
        <div class="panel-caption"><strong>${escapeXml(m.roundLabel)}</strong> • ${escapeXml(m.fieldSlot)}</div>
        <div style="font-size:1rem;font-weight:800;">${escapeXml(awStr)}   vs   ${escapeXml(hmStr)}</div>
        <div>
          <button type="button" class="${isCur ? 'secondary-btn' : 'primary-btn'} btn-load-br-match">
            ${isCur ? '✓ Scoring Live on Scoreboard' : '▶ Score Matchup on Scoreboard'}
          </button>
        </div>
      `;
      card.querySelector('.btn-load-br-match').addEventListener('click', () => {
        if (isSpectatorReadOnly) return;
        pushUndoSnapshot();
        stopClock();
        stopPlayClock();
        setActiveWebBracketMatchId(m.id);
        saveBayflSeasonConfig({ playoffMode: true });
        const curLevel = game.levelId;
        game = createFreshGameState(curLevel);
        game.awayName = String(m.awayName).replace(/^#\d+\s+/, '');
        game.awayColor = sanitizeHexColor(m.awayColor, '#C44D21');
        game.homeName = String(m.homeName).replace(/^#\d+\s+/, '');
        game.homeColor = sanitizeHexColor(m.homeColor, '#1B5E3A');
        game.title = `${m.roundLabel}: ${game.awayName} vs ${game.homeName}`;
        updateWave2HeaderBadges();
        closeOverachieverModal();
        switchActiveView('scoreboard');
        renderAll();
        showAlert(`Loaded ${m.roundLabel} — marking FINAL will automatically advance the winner!`);
      });
      listEl.appendChild(card);
    });

    body.querySelectorAll('[data-br-fmt]').forEach((b) => {
      b.addEventListener('click', () => {
        bracket = generateWebPlayoffBracket(b.getAttribute('data-br-fmt'), savedGames, game);
        renderBracketUi();
      });
    });
    body.querySelector('#btn-br-reseed').addEventListener('click', () => {
      bracket = generateWebPlayoffBracket(bracket.format, savedGames, game);
      showAlert('Re-seeded bracket using official BAYFL tiebreakers!');
      renderBracketUi();
    });
    body.querySelector('#btn-br-png').addEventListener('click', () => {
      exportWebBracketPng(bracket);
    });
  };

  renderBracketUi();
}

// --- Pillar 5: Hometown Sports Gazette Story & Printable Youth Player Award Certificates ---
function openWebGazetteAndAwardsModal() {
  cleanupActiveWebHighlightSession();
  const body = openOverachieverModal(
    '📰 Hometown Sports Gazette & 🏅 Youth Player Award Certificates',
    'Instant postgame sports-page article + newspaper PNG & printable gold-foil youth player award certificates'
  );
  if (!body) return;

  let activeTab = 'gazette';
  let selectedAwardIdx = 0;
  let selectedSide = game.awayScore >= game.homeScore ? 'away' : 'home';
  let athleteInput =
    selectedPlayerTag ||
    (familyRoster[0]
      ? familyRoster[0].jersey
        ? `${familyRoster[0].name} #${familyRoster[0].jersey}`
        : familyRoster[0].name
      : Object.keys(game.playerSnaps || {})[0] || 'Leo #12');

  const wxNote = activeSidelineWeather
    ? `${activeSidelineWeather.tempF}°F, ${activeSidelineWeather.windMph} mph ${activeSidelineWeather.windCardinal} wind in ${activeSidelineWeather.locationLabel}`
    : '';

  const renderUi = () => {
    const lvl = getLevelById(game.levelId);
    if (activeTab === 'gazette') {
      const st = buildWebGazetteStory(game, lvl, wxNote);
      body.innerHTML = `
        <div style="display:flex;gap:8px;flex-wrap:wrap;">
          <button type="button" id="tab-gz-story" class="primary-btn">📰 Hometown Gazette Story</button>
          <button type="button" id="tab-gz-awards" class="secondary-btn">🏅 Player Award Certificates</button>
        </div>
        <div class="saved-item-card" style="background:rgba(246,241,227,0.08);">
          <div style="font-size:0.76rem;font-weight:800;color:#F5B324;letter-spacing:1.2px;">${escapeXml(st.dateline)}</div>
          <h3 style="margin:4px 0;font-family:Georgia,serif;font-size:1.2rem;">${escapeXml(st.headline)}</h3>
          <div class="panel-caption" style="font-style:italic;">${escapeXml(st.subhead)}</div>
          <p style="white-space:pre-wrap;font-size:0.88rem;line-height:1.5;margin-top:8px;">${escapeXml(st.bodyText)}</p>
        </div>
        <div style="display:flex;gap:8px;flex-wrap:wrap;">
          <button type="button" id="btn-copy-gazette" class="secondary-btn">📋 Copy Story Text</button>
          <button type="button" id="btn-png-gazette" class="primary-btn">🖼 Share Newspaper Front-Page PNG</button>
        </div>
      `;
      body.querySelector('#tab-gz-awards').addEventListener('click', () => {
        activeTab = 'awards';
        renderUi();
      });
      body.querySelector('#btn-copy-gazette').addEventListener('click', async () => {
        try {
          await navigator.clipboard.writeText(`${st.headline}\n${st.subhead}\n\n${st.bodyText}`);
          showAlert('Copied Sideline Gazette sports article to clipboard!');
        } catch {
          // Ignored
        }
      });
      body.querySelector('#btn-png-gazette').addEventListener('click', () => {
        exportWebGazetteFrontPagePng(game, lvl, wxNote);
      });
      return;
    }

    const rosterChips = familyRoster
      .slice(0, 10)
      .map((p) => {
        const tag = p.jersey ? `${p.name} #${p.jersey}` : p.name;
        return `<button type="button" class="secondary-btn btn-pick-cert-ath" data-ath="${escapeXml(tag)}" data-side="${p.defaultSide === 'away' ? 'away' : 'home'}">${escapeXml(tag)}</button>`;
      })
      .join('');

    body.innerHTML = `
      <div style="display:flex;gap:8px;flex-wrap:wrap;">
        <button type="button" id="tab-gz-story" class="secondary-btn">📰 Hometown Gazette Story</button>
        <button type="button" id="tab-gz-awards" class="primary-btn">🏅 Player Award Certificates</button>
      </div>
      <div class="saved-item-card">
        <strong>1. Select or Type Youth Athlete</strong>
        <input id="inp-cert-athlete" type="text" maxlength="40" value="${escapeXml(athleteInput)}" placeholder="Athlete Name &amp; Jersey # (e.g. Leo #12)" style="padding:8px 12px;border-radius:10px;margin-top:6px;" />
        ${rosterChips ? `<div style="display:flex;gap:6px;flex-wrap:wrap;margin-top:6px;">${rosterChips}</div>` : ''}
        <div style="display:flex;gap:8px;flex-wrap:wrap;margin-top:8px;">
          <button type="button" id="btn-cert-away" class="${selectedSide === 'away' ? 'primary-btn' : 'secondary-btn'}">Team: ${escapeXml(game.awayName)}</button>
          <button type="button" id="btn-cert-home" class="${selectedSide === 'home' ? 'primary-btn' : 'secondary-btn'}">Team: ${escapeXml(game.homeName)}</button>
        </div>
      </div>
      <div style="display:flex;flex-direction:column;gap:6px;">
        ${WEB_YOUTH_AWARD_PRESETS.map(
          ([title, sub], idx) => `
          <button type="button" data-award-idx="${idx}" class="${selectedAwardIdx === idx ? 'primary-btn' : 'secondary-btn'}" style="text-align:left;padding:10px 12px;display:flex;flex-direction:column;gap:2px;">
            <strong>${selectedAwardIdx === idx ? '✓ ' : ''}${escapeXml(title)}</strong>
            <span style="font-size:0.76rem;opacity:0.84;">${escapeXml(sub)}</span>
          </button>`
        ).join('')}
      </div>
      <div>
        <button type="button" id="btn-export-award-png" class="primary-btn">🏅 Generate &amp; Share Gold-Foil Award Certificate PNG</button>
      </div>
    `;

    body.querySelector('#tab-gz-story').addEventListener('click', () => {
      athleteInput = body.querySelector('#inp-cert-athlete').value;
      activeTab = 'gazette';
      renderUi();
    });
    body.querySelectorAll('.btn-pick-cert-ath').forEach((b) => {
      b.addEventListener('click', () => {
        athleteInput = b.getAttribute('data-ath') || athleteInput;
        selectedSide = b.getAttribute('data-side') === 'away' ? 'away' : 'home';
        renderUi();
      });
    });
    body.querySelector('#btn-cert-away').addEventListener('click', () => {
      athleteInput = body.querySelector('#inp-cert-athlete').value;
      selectedSide = 'away';
      renderUi();
    });
    body.querySelector('#btn-cert-home').addEventListener('click', () => {
      athleteInput = body.querySelector('#inp-cert-athlete').value;
      selectedSide = 'home';
      renderUi();
    });
    body.querySelectorAll('[data-award-idx]').forEach((b) => {
      b.addEventListener('click', () => {
        athleteInput = body.querySelector('#inp-cert-athlete').value;
        selectedAwardIdx = Number(b.getAttribute('data-award-idx')) || 0;
        renderUi();
      });
    });
    body.querySelector('#btn-export-award-png').addEventListener('click', () => {
      const who = body.querySelector('#inp-cert-athlete').value.trim() || 'Star Athlete';
      athleteInput = who;
      const [title, sub] = WEB_YOUTH_AWARD_PRESETS[selectedAwardIdx];
      playToneSequence('td');
      exportWebYouthAwardCertificatePng(game, lvl, who, selectedSide, title, sub);
    });
  };

  renderUi();
}

function initWave2OverachieverSuite() {
  $('btn-close-overachiever')?.addEventListener('click', cleanupActiveWebHighlightSession);
  $('modal-overachiever')?.addEventListener('click', (ev) => {
    if (ev.target === $('modal-overachiever')) cleanupActiveWebHighlightSession();
  });

  $('btn-open-highlight-cam')?.addEventListener('click', openWebHighlightCamModal);
  $('btn-open-pa-watch')?.addEventListener('click', openWebPaAndWatchModal);
  $('btn-open-bracket')?.addEventListener('click', openWebPlayoffBracketModal);
  $('btn-open-gazette-awards')?.addEventListener('click', openWebGazetteAndAwardsModal);

  updateWave2HeaderBadges();

  // Auto-open Circular OLED Wrist Ref Mode when opened with ?watch=1 on a smartwatch or forearm sleeve!
  if (urlParams.get('watch') === '1') {
    openCircularWristRefModal();
  }
}

// ============================================================================
// WAVE 4 PRO FLAGSHIP SUITE (v3.9.0 — WIN-PROB COACH, FOIL CARDS & LIVE CAST AUDIO)
// ============================================================================
function openWebWinProbCoachModal() {
  cleanupActiveWebHighlightSession();
  $('modal-toolbox')?.classList.add('hidden');
  const lvl = getLevelById(game.levelId);
  const body = openOverachieverModal(
    '📈 Live Win-Probability & 4th-Down Analytics Coach',
    `Calibrated for ${lvl.shortName} (${game.fieldLength}-Yd Field${lvl.noRunZones ? ' • 5-Yd Flag No-Run Zones' : ''}${isBayflWalkOff20PuntLevel(lvl.id) ? ' • BAYFL +20 Walk-Off Punt' : ''})`
  );
  if (!body) return;

  const series = computeWebWinProbSeries(game);
  const svgMarkup = renderWebWinProbSvg(game, series);
  const windMph = Number(activeSidelineWeather?.windMph || 0);
  const inNrz = !($('no-run-zone-badge')?.classList.contains('hidden'));
  const adv = evaluateWebFourthDownCoach(game, lvl, windMph, inNrz);

  const mkRow = (title, wpPct, isRec) => `
    <div style="display:flex;justify-content:space-between;align-items:center;padding:10px 12px;border-radius:14px;background:${isRec ? 'rgba(252,201,52,0.16)' : 'rgba(255,255,255,0.04)'};border:1.5px solid ${isRec ? '#FCC934' : 'rgba(255,255,255,0.1)'};">
      <strong>${isRec ? '✓ ' : ''}${escapeXml(title)}</strong>
      <span style="font-family:var(--font-mono);font-weight:800;color:${isRec ? '#FCC934' : '#56D4FF'};">${wpPct.toFixed(1)}% WP</span>
    </div>
  `;

  body.innerHTML = `
    <div class="saved-item-card">
      ${svgMarkup}
    </div>
    <div class="saved-item-card">
      <div style="font-size:1.05rem;font-weight:900;color:#FCC934;">
        ★ OPTIMAL CALL: ${escapeXml(adv.recommendedAction)} (+${adv.edgePct.toFixed(1)}% Win Prob)
      </div>
      <div class="panel-caption" style="margin-top:4px;">${escapeXml(adv.rationale)}</div>
      <div style="display:flex;flex-direction:column;gap:8px;margin-top:10px;">
        ${mkRow(`1. GO FOR IT (${adv.goConversionPct.toFixed(0)}% conversion odds)`, adv.goWinProbPct, adv.recommendedAction.startsWith('GO'))}
        ${mkRow(`2. ${adv.puntLabel}`, adv.puntWinProbPct, adv.recommendedAction.includes('PUNT'))}
        ${
          adv.fgAllowed
            ? mkRow(`3. ${adv.fgLabel} (${adv.fgMakePct.toFixed(0)}% make odds)`, adv.fgWinProbPct, adv.recommendedAction.startsWith('FIELD GOAL'))
            : `<div class="panel-caption">3. ${escapeXml(adv.fgLabel)} — Field goal kicks are disabled in ${escapeXml(lvl.shortName)}.</div>`
        }
      </div>
    </div>
  `;
}

function openWebTradingCardModal(initialPlayer = null) {
  cleanupActiveWebHighlightSession();
  $('modal-toolbox')?.classList.add('hidden');
  const body = openOverachieverModal(
    '✨ 3D Holographic Foil Athlete Trading Cards',
    'Drag or move across the card to tilt the holographic prism foil, flip Front ↔ Back for official scouting stats, add a photo, or export a 1080×1520 Collector PNG!'
  );
  if (!body) return;

  const rosterFallback = familyRoster[0]
    ? {
        name: familyRoster[0].name,
        jersey: familyRoster[0].jersey || '1',
        position: familyRoster[0].position || 'ATH',
        side: familyRoster[0].defaultSide === 'away' ? 'away' : 'home',
      }
    : { name: 'Family MVP', jersey: '12', position: 'QB / WR', side: scoringTargetSide };

  let current = initialPlayer ? { ...initialPlayer } : { ...rosterFallback };
  let isBack = false;
  let tiltX = 0.2;
  let tiltY = -0.15;
  let loadedPhotoImg = null;

  const renderCardStudio = () => {
    const lvl = getLevelById(game.levelId);
    const cardStats = computeWebAthleteCardStats(game, savedGames, current, lvl.shortName);

    const chipsHtml = familyRoster
      .map(
        (pl, idx) =>
          `<button type="button" data-card-ridx="${idx}" class="${
            pl.name === current.name && String(pl.jersey || '') === String(current.jersey || '')
              ? 'primary-btn'
              : 'secondary-btn'
          }" style="padding:5px 10px;font-size:0.8rem;">${escapeXml(pl.jersey ? `${pl.name} #${pl.jersey}` : pl.name)}</button>`
      )
      .join('');

    body.innerHTML = `
      ${chipsHtml ? `<div style="display:flex;gap:6px;flex-wrap:wrap;">${chipsHtml}</div>` : ''}
      <div class="saved-item-card">
        <div style="display:flex;gap:6px;flex-wrap:wrap;align-items:center;">
          <input id="inp-fc-name" type="text" maxlength="28" value="${escapeXml(current.name)}" placeholder="Athlete Name" style="flex:1;min-width:130px;padding:7px 10px;border-radius:10px;" />
          <input id="inp-fc-num" type="text" maxlength="4" value="${escapeXml(current.jersey)}" placeholder="#" style="width:62px;padding:7px 10px;border-radius:10px;" />
          <input id="inp-fc-pos" type="text" maxlength="16" value="${escapeXml(current.position)}" placeholder="Pos" style="width:95px;padding:7px 10px;border-radius:10px;" />
          <button type="button" id="btn-fc-side" class="secondary-btn">${current.side === 'away' ? escapeXml(game.awayName) : escapeXml(game.homeName)}</button>
          <button type="button" id="btn-fc-apply" class="secondary-btn">↻ Apply</button>
        </div>

        <div style="perspective:900px;margin:12px auto 6px;display:flex;justify-content:center;">
          <canvas id="web-foil-card-canvas" width="540" height="760" style="width:270px;height:380px;border-radius:20px;touch-action:none;cursor:grab;transition:transform 0.14s ease-out;box-shadow:0 18px 40px rgba(0,0,0,0.45);"></canvas>
        </div>

        <div style="display:flex;gap:8px;flex-wrap:wrap;justify-content:center;margin-top:8px;">
          <button type="button" id="btn-fc-flip" class="secondary-btn">🔄 Flip ${isBack ? 'to Front' : 'to Back Stats'}</button>
          <label class="secondary-btn" style="cursor:pointer;">
            📷 Add Athlete Photo
            <input id="inp-fc-photo" type="file" accept="image/*" style="display:none;" />
          </label>
          <button type="button" id="btn-fc-export" class="primary-btn">📤 Share 1080×1520 Foil PNG</button>
        </div>
      </div>
    `;

    const cv = body.querySelector('#web-foil-card-canvas');
    const cctx = cv.getContext('2d');
    const paintCard = () => {
      drawWebCollectorFoilCard(cctx, cv.width, cv.height, cardStats, loadedPhotoImg, isBack, tiltX, tiltY);
      cv.style.transform = `rotateY(${(tiltX * 10).toFixed(1)}deg) rotateX(${(-tiltY * 8).toFixed(1)}deg)`;
    };
    paintCard();

    cv.addEventListener('pointermove', (ev) => {
      const r = cv.getBoundingClientRect();
      tiltX = Math.max(-1, Math.min(1, ((ev.clientX - r.left) / r.width - 0.5) * 2));
      tiltY = Math.max(-1, Math.min(1, ((ev.clientY - r.top) / r.height - 0.5) * 2));
      paintCard();
    });
    cv.addEventListener('pointerleave', () => {
      tiltX = 0.2;
      tiltY = -0.15;
      cv.style.transform = 'rotateY(0deg) rotateX(0deg)';
      drawWebCollectorFoilCard(cctx, cv.width, cv.height, cardStats, loadedPhotoImg, isBack, tiltX, tiltY);
    });

    body.querySelectorAll('[data-card-ridx]').forEach((b) => {
      b.addEventListener('click', () => {
        const pl = familyRoster[Number(b.getAttribute('data-card-ridx'))];
        if (pl) {
          current = {
            name: pl.name,
            jersey: pl.jersey || '1',
            position: pl.position || 'ATH',
            side: pl.defaultSide === 'away' ? 'away' : 'home',
          };
          renderCardStudio();
        }
      });
    });

    const syncInputs = () => {
      current.name = body.querySelector('#inp-fc-name').value.trim() || 'Family MVP';
      current.jersey = body.querySelector('#inp-fc-num').value.trim() || '1';
      current.position = body.querySelector('#inp-fc-pos').value.trim() || 'ATH';
    };
    body.querySelector('#btn-fc-side').addEventListener('click', () => {
      syncInputs();
      current.side = current.side === 'away' ? 'home' : 'away';
      renderCardStudio();
    });
    body.querySelector('#btn-fc-apply').addEventListener('click', () => {
      syncInputs();
      renderCardStudio();
    });
    body.querySelector('#btn-fc-flip').addEventListener('click', () => {
      syncInputs();
      isBack = !isBack;
      renderCardStudio();
    });
    body.querySelector('#inp-fc-photo').addEventListener('change', (ev) => {
      const file = ev.target.files?.[0];
      if (!file) return;
      const reader = new FileReader();
      reader.onload = () => {
        const img = new Image();
        img.onload = () => {
          loadedPhotoImg = img;
          renderCardStudio();
        };
        img.src = String(reader.result);
      };
      reader.readAsDataURL(file);
    });
    body.querySelector('#btn-fc-export').addEventListener('click', () => {
      syncInputs();
      const latestStats = computeWebAthleteCardStats(game, savedGames, current, lvl.shortName);
      playToneSequence('td');
      exportWebTradingCardPng(latestStats, loadedPhotoImg, isBack);
    });
  };

  renderCardStudio();
}

function initWave4ProSuite() {
  $('btn-open-winprob-coach')?.addEventListener('click', openWebWinProbCoachModal);
  $('btn-toolbox-winprob')?.addEventListener('click', openWebWinProbCoachModal);
  $('btn-roster-tab-foil-cards')?.addEventListener('click', () => openWebTradingCardModal());
  $('btn-toolbox-foil-cards')?.addEventListener('click', () => openWebTradingCardModal());
  $('btn-toolbox-telestrator')?.addEventListener('click', () => {
    $('modal-toolbox')?.classList.add('hidden');
    openWebHighlightCamModal();
  });

  const liveAudioBtn = $('btn-bleacher-live-audio');
  if (liveAudioBtn) {
    liveAudioBtn.addEventListener('click', () => {
      bleacherLiveAudioEnabled = !bleacherLiveAudioEnabled;
      liveAudioBtn.setAttribute('aria-pressed', String(bleacherLiveAudioEnabled));
      liveAudioBtn.textContent = bleacherLiveAudioEnabled ? '🔊 Live Audio: ON' : '🔇 Live Audio: OFF';
      if (bleacherLiveAudioEnabled) {
        playWebStadiumOrganCharge();
        speakWebPaText(`Live stadium audio connected! ${buildScoreCalloutSpeech(game)}`);
      }
    });
  }
}

// ============================================================================
// WAVE 5 ESPN BROADCAST TRUCK & LEAGUE COMMISSIONER SUITE (v4.0.0)
// 1. Multi-Phone "2-Parent Sideline Crew" Co-Op Sync (/api/crew-sync)
// 2. Interactive 9-Zone Pass & Rush Tendency Spray Radar + 1200×900 Scouting PNG
// 3. Vertical 9:16 "60-Second Game Story" Auto-Recap Video Generator
// 4. Multi-Week Season Schedule, Snack & Chain-Gang Roster + .ics Calendar Export
// ============================================================================

let webCrewEnabled = false;
let webCrewCode = (() => {
  try {
    const saved = localStorage.getItem('sideline_crew_code');
    if (saved && /^[A-Z0-9]{4,10}$/.test(saved)) return saved;
  } catch {
    // Ignored
  }
  const alphabet = 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789';
  let out = '';
  for (let i = 0; i < 6; i++) out += alphabet[Math.floor(Math.random() * alphabet.length)];
  return out;
})();
let webCrewRole = (() => {
  try {
    const r = localStorage.getItem('sideline_crew_role');
    if (r === 'spotter' || r === 'clock' || r === 'all') return r;
  } catch {
    // Ignored
  }
  return 'spotter';
})();
let webCrewName = (() => {
  try {
    return localStorage.getItem('sideline_crew_name') || 'Parent 1';
  } catch {
    return 'Parent 1';
  }
})();
const webCrewClientId = (() => {
  try {
    let cid = localStorage.getItem('sideline_crew_cid');
    if (!cid || cid.length < 8) {
      cid = `wb_${Math.floor(100000 + Math.random() * 900000)}`;
      localStorage.setItem('sideline_crew_cid', cid);
    }
    return cid;
  } catch {
    return `wb_${Math.floor(100000 + Math.random() * 900000)}`;
  }
})();
let webCrewLastSeq = 0;
let webCrewLastPttSeq = 0;
let webCrewApplyingRemote = false;
let webCrewPollTimer = null;
let webCrewPushTimer = null;
let webCrewMembersSummary = '';
let stopActiveStoryReel = null;

function formatCrewMembersList(members) {
  if (!Array.isArray(members) || members.length === 0) return '';
  return members
    .map((m) => {
      const r = m.role === 'clock' ? 'Clocks' : m.role === 'spotter' ? 'Spotter' : 'Co-Op';
      return `${m.name || 'Parent'} (${r})`;
    })
    .join(' • ');
}

function scheduleWebCrewCoOpPush() {
  if (!webCrewEnabled || webCrewApplyingRemote || isSpectatorReadOnly) return;
  if (webCrewPushTimer) clearTimeout(webCrewPushTimer);
  webCrewPushTimer = setTimeout(async () => {
    try {
      const resp = await fetch('/api/crew-sync', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          code: webCrewCode,
          clientId: webCrewClientId,
          memberName: webCrewName,
          role: webCrewRole,
          clockRunning: Boolean(clockInterval),
          gameState: game,
        }),
      });
      if (resp.ok) {
        const data = await resp.json();
        if (data.seq > webCrewLastSeq) webCrewLastSeq = data.seq;
        webCrewMembersSummary = formatCrewMembersList(data.members);
      }
    } catch {
      // Ignored offline
    }
  }, 200);
}

function setWebCrewCoOpState(enabled, customCode = null) {
  if (customCode) {
    const clean = String(customCode).trim().toUpperCase().replace(/[^A-Z0-9]/g, '');
    if (clean.length >= 4 && clean.length <= 10) {
      webCrewCode = clean;
      webCrewLastSeq = 0;
      try {
        localStorage.setItem('sideline_crew_code', webCrewCode);
      } catch {
        // Ignored
      }
    }
  }
  webCrewEnabled = Boolean(enabled);
  if (webCrewPollTimer) {
    clearInterval(webCrewPollTimer);
    webCrewPollTimer = null;
  }
  if (webCrewEnabled) {
    scheduleWebCrewCoOpPush();
    webCrewPollTimer = setInterval(async () => {
      try {
        const qs = new URLSearchParams({
          code: webCrewCode,
          clientId: webCrewClientId,
          memberName: webCrewName,
          role: webCrewRole,
        });
        const resp = await fetch(`/api/crew-sync?${qs.toString()}`);
        if (!resp.ok) return;
        const data = await resp.json();
        webCrewMembersSummary = formatCrewMembersList(data.members);

        // Incoming Sideline Push-to-Talk Coach Headset Burst
        if (data.ptt && data.ptt.seq > webCrewLastPttSeq) {
          webCrewLastPttSeq = data.ptt.seq;
          if (data.ptt.senderId !== webCrewClientId) {
            if (!audioCtx && typeof AudioContext !== 'undefined') {
              audioCtx = new AudioContext();
            }
            playWalkieTalkieChirp(audioCtx);
            if (data.ptt.audioBase64) {
              try {
                const audio = new Audio(`data:${data.ptt.audioMime || 'audio/webm'};base64,${data.ptt.audioBase64}`);
                audio.play().catch(() => {});
              } catch {
                // Ignored
              }
            } else if (data.ptt.quickCall) {
              speakWebPaText(`${data.ptt.senderName}: ${data.ptt.quickCall}`);
            }
            showAlert(`Headset [${data.ptt.senderName}]: ${data.ptt.quickCall || 'Voice Transmission'}`);
          }
        }

        if (data.seq > webCrewLastSeq && data.gameState) {
          webCrewLastSeq = data.seq;
          if (data.lastClientId !== webCrewClientId) {
            const prevAway = game.awayScore;
            const prevHome = game.homeScore;
            webCrewApplyingRemote = true;
            try {
              const g = data.gameState;
              game.title = clampString(g.title || game.title, 100, game.title);
              game.levelId = getLevelById(g.levelId || game.levelId).id;
              game.status = g.status || 'live';
              game.awayName = clampString(g.awayName || game.awayName, 40, 'Away');
              game.awayColor = sanitizeHexColor(g.awayColor || g.awayColorHex, game.awayColor);
              game.awayScore = Number(g.awayScore ?? game.awayScore);
              game.awayTimeouts = Number(g.awayTimeouts ?? game.awayTimeouts);
              game.homeName = clampString(g.homeName || game.homeName, 40, 'Home');
              game.homeColor = sanitizeHexColor(g.homeColor || g.homeColorHex, game.homeColor);
              game.homeScore = Number(g.homeScore ?? game.homeScore);
              game.homeTimeouts = Number(g.homeTimeouts ?? game.homeTimeouts);
              game.period = Number(g.period ?? game.period);
              game.totalPeriods = Number(g.totalPeriods ?? game.totalPeriods);
              game.periodMinutes = Number(g.periodMinutes ?? game.periodMinutes);
              if (!(webCrewRole === 'clock' && data.lastRole === 'spotter' && clockInterval)) {
                game.clockSeconds = Number(g.clockSeconds ?? game.clockSeconds);
              }
              game.possession = g.possession === 'home' ? 'home' : 'away';
              scoringTargetSide = game.possession;
              game.down = Number(g.down ?? game.down);
              game.yardsToGo = Number(g.yardsToGo ?? game.yardsToGo);
              game.ballOn = Number(g.ballOn ?? game.ballOn);
              game.fieldLength = Number(g.fieldLength ?? game.fieldLength);
              if (Array.isArray(g.awayPeriodScores || g.awayPeriods)) {
                game.awayPeriodScores = [...(g.awayPeriodScores || g.awayPeriods)];
              }
              if (Array.isArray(g.homePeriodScores || g.homePeriods)) {
                game.homePeriodScores = [...(g.homePeriodScores || g.homePeriods)];
              }
              if (Array.isArray(g.plays)) game.plays = g.plays;
              if (g.playerSnaps && typeof g.playerSnaps === 'object') {
                game.playerSnaps = { ...g.playerSnaps };
              }

              if (data.lastRole !== 'spotter') {
                if (data.clockRunning && !clockInterval && game.clockSeconds > 0 && game.status !== 'final') {
                  toggleClock();
                } else if (!data.clockRunning && clockInterval) {
                  stopClock();
                }
              }
              if (game.awayScore > prevAway || game.homeScore > prevHome) {
                playToneSequence('td');
              }
              renderAll();
              scheduleCloudAutoSync();
            } finally {
              webCrewApplyingRemote = false;
            }
          }
        }
      } catch {
        // Ignored
      }
    }, 2200);
  }
}

async function sendWebCrewPttBurst({ audioBase64 = '', audioMime = '', quickCall = '' }) {
  if (!webCrewEnabled) setWebCrewCoOpState(true);
  if (!audioCtx && typeof AudioContext !== 'undefined') audioCtx = new AudioContext();
  playWalkieTalkieChirp(audioCtx);
  const resp = await fetch('/api/crew-sync/ptt', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({
      code: webCrewCode,
      clientId: webCrewClientId,
      memberName: webCrewName,
      audioBase64,
      audioMime,
      quickCall,
    }),
  });
  if (resp.ok) {
    const j = await resp.json();
    if (j.pttSeq > webCrewLastPttSeq) webCrewLastPttSeq = j.pttSeq;
  }
}

function openWebCrewCoOpModal() {
  $('modal-toolbox')?.classList.add('hidden');
  cleanupActiveWebHighlightSession();
  const body = openOverachieverModal(
    'Crew Co-Op & Coach Headset',
    'Role-split dual-phone scoring + instant Push-to-Talk sideline headset'
  );
  if (!body) return;

  const renderCrewUi = () => {
    const statusText = webCrewEnabled
      ? webCrewMembersSummary
        ? `LIVE • ${webCrewMembersSummary}`
        : `LIVE AS ${webCrewName.toUpperCase()} • WAITING FOR PARTNER`
      : 'OFFLINE • SELECT ROLE & ENABLE';

    body.innerHTML = `
      <div class="photo-hero-card photo-hero-card--aerial" style="min-height:118px;margin-bottom:6px;">
        <div class="photo-hero-inner">
          <div>
            <span class="photo-hero-kicker">${escapeXml(statusText)}</span>
            <h3 class="photo-hero-title">CODE: ${escapeXml(webCrewCode)}</h3>
          </div>
          <div class="photo-hero-actions">
            <button type="button" id="btn-crew-toggle" class="photo-glass-btn ${webCrewEnabled ? 'photo-glass-btn--gold' : ''}">
              ${webCrewEnabled ? 'Co-Op Active' : 'Enable Co-Op'}
            </button>
            <button type="button" id="btn-crew-copy-invite" class="photo-glass-btn">Copy Invite</button>
            <button type="button" id="btn-crew-new-code" class="photo-glass-btn">New Code</button>
          </div>
        </div>
      </div>

      <div class="saved-item-card">
        <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;flex-wrap:wrap;">
          <strong style="letter-spacing:0.06em;font-size:0.78rem;text-transform:uppercase;">Push-to-Talk Coach Headset</strong>
          <span id="ptt-live-status" class="sync-chip synced">READY</span>
        </div>
        <div style="display:flex;gap:8px;flex-wrap:wrap;margin-top:8px;">
          <button type="button" id="btn-ptt-record-voice" class="primary-btn">Transmit 3s Voice Burst</button>
          ${['Sub Rotation Next Whistle', 'Clock Stop on 1st Down', 'Watch Sweep Left', 'Red Zone Alert']
            .map(
              (call) =>
                `<button type="button" data-ptt-quick="${escapeXml(call)}" class="secondary-btn" style="font-size:0.78rem;">${escapeXml(call)}</button>`
            )
            .join('')}
        </div>
      </div>

      <div class="saved-item-card">
        <strong style="letter-spacing:0.06em;font-size:0.78rem;text-transform:uppercase;">Role Assignment</strong>
        <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(175px,1fr));gap:8px;margin-top:8px;">
          ${[
            ['spotter', 'Play & Score Spotter', 'Scores, Yards, Downs & Snaps'],
            ['clock', 'Clock Operator', 'Game Clock, Periods & Timeouts'],
            ['all', 'Co-Captain', 'Full Plays + Clocks'],
          ]
            .map(
              ([id, title, desc]) => `
              <button type="button" data-crew-role="${id}" class="${webCrewRole === id ? 'primary-btn' : 'secondary-btn'}" style="text-align:left;justify-content:flex-start;flex-direction:column;align-items:flex-start;padding:10px 14px;">
                <strong>${webCrewRole === id ? '● ' : ''}${escapeXml(title)}</strong>
                <span style="font-size:0.74rem;opacity:0.84;">${escapeXml(desc)}</span>
              </button>`
            )
            .join('')}
        </div>

        <div style="display:flex;gap:8px;flex-wrap:wrap;margin-top:10px;align-items:center;">
          <input id="inp-crew-member-name" type="text" maxlength="22" value="${escapeXml(webCrewName)}" placeholder="Callsign (Dad, Mom, Booth)" class="quick-player-input" style="flex:1;min-width:150px;" />
          <button type="button" id="btn-crew-save-name" class="secondary-btn">Save</button>
          <input id="inp-crew-join-code" type="text" maxlength="10" placeholder="Join Partner Code" class="quick-player-input" style="flex:1;min-width:140px;text-transform:uppercase;" />
          <button type="button" id="btn-crew-join" class="primary-btn">Join</button>
        </div>
      </div>
    `;

    body.querySelector('#btn-ptt-record-voice')?.addEventListener('click', async () => {
      const st = body.querySelector('#ptt-live-status');
      const btn = body.querySelector('#btn-ptt-record-voice');
      try {
        if (btn) btn.disabled = true;
        if (st) st.textContent = 'ON AIR (3s)...';
        const clip = await recordThreeSecondPttClip();
        if (st) st.textContent = 'TRANSMITTING...';
        await sendWebCrewPttBurst(clip);
        if (st) st.textContent = 'SENT ✓';
      } catch {
        if (st) st.textContent = 'MIC BLOCKED — USE QUICK CALLS';
      } finally {
        if (btn) btn.disabled = false;
      }
    });
    body.querySelectorAll('[data-ptt-quick]').forEach((b) => {
      b.addEventListener('click', async () => {
        const call = b.getAttribute('data-ptt-quick') || '';
        const st = body.querySelector('#ptt-live-status');
        if (st) st.textContent = 'SENT ✓';
        await sendWebCrewPttBurst({ quickCall: call });
      });
    });

    body.querySelector('#btn-crew-toggle')?.addEventListener('click', () => {
      setWebCrewCoOpState(!webCrewEnabled);
      renderCrewUi();
    });
    body.querySelector('#btn-crew-new-code')?.addEventListener('click', () => {
      const alphabet = 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789';
      let next = '';
      for (let i = 0; i < 6; i++) next += alphabet[Math.floor(Math.random() * alphabet.length)];
      setWebCrewCoOpState(webCrewEnabled, next);
      renderCrewUi();
    });
    body.querySelector('#btn-crew-copy-invite')?.addEventListener('click', async () => {
      const txt = `Sideline Crew Code: ${webCrewCode} (${game.awayName} vs ${game.homeName}) — Join in Command Center -> Crew Co-Op & PTT`;
      try {
        await navigator.clipboard.writeText(txt);
        showAlert(`Copied Crew Code ${webCrewCode}!`);
      } catch {
        showAlert(txt);
      }
    });
    body.querySelectorAll('[data-crew-role]').forEach((b) => {
      b.addEventListener('click', () => {
        webCrewRole = b.getAttribute('data-crew-role') || 'spotter';
        try {
          localStorage.setItem('sideline_crew_role', webCrewRole);
        } catch {
          // Ignored
        }
        if (webCrewEnabled) scheduleWebCrewCoOpPush();
        renderCrewUi();
      });
    });
    body.querySelector('#btn-crew-save-name')?.addEventListener('click', () => {
      webCrewName = body.querySelector('#inp-crew-member-name').value.trim() || 'Parent 1';
      try {
        localStorage.setItem('sideline_crew_name', webCrewName);
      } catch {
        // Ignored
      }
      if (webCrewEnabled) scheduleWebCrewCoOpPush();
      renderCrewUi();
    });
    body.querySelector('#btn-crew-join')?.addEventListener('click', () => {
      const raw = body.querySelector('#inp-crew-join-code').value.trim().toUpperCase().replace(/[^A-Z0-9]/g, '');
      if (raw.length < 4) {
        showAlert('Enter a valid 4–10 character Crew Code.');
        return;
      }
      setWebCrewCoOpState(true, raw);
      showAlert(`Joined Sideline Crew ${webCrewCode}!`);
      renderCrewUi();
    });
  };

  renderCrewUi();
}

function openWebSprayRadarModal() {
  $('modal-toolbox')?.classList.add('hidden');
  cleanupActiveWebHighlightSession();
  const body = openOverachieverModal(
    '🎯 Pass & Rush Tendency Spray Radar',
    'Tap any of the 9 Next-Gen turf zones to chart pass completions, incompletions, runs & TDs — or download a 1200×900 Halftime Scouting PNG!'
  );
  if (!body) return;

  let side = scoringTargetSide;
  let filterMode = 'all';
  let tapKind = 'pass_comp';
  let alsoLogScoreboard = false;

  const renderRadarUi = () => {
    const teamName = side === 'home' ? game.homeName : game.awayName;
    const summary = computeWebSpraySummary(game, side, filterMode);

    body.innerHTML = `
      <div style="display:flex;gap:6px;flex-wrap:wrap;align-items:center;">
        <button type="button" id="btn-sr-away" class="${side === 'away' ? 'primary-btn' : 'secondary-btn'}">${escapeXml(game.awayName)}</button>
        <button type="button" id="btn-sr-home" class="${side === 'home' ? 'primary-btn' : 'secondary-btn'}">${escapeXml(game.homeName)}</button>
        <span style="opacity:0.4;">|</span>
        ${[
          ['all', 'All Plays'],
          ['pass', 'Pass Only'],
          ['rush', 'Rush Only'],
        ]
          .map(
            ([fId, fLbl]) =>
              `<button type="button" data-sr-filter="${fId}" class="${filterMode === fId ? 'primary-btn' : 'secondary-btn'}" style="padding:5px 10px;font-size:0.8rem;">${fLbl}</button>`
          )
          .join('')}
      </div>

      <div style="display:flex;gap:6px;flex-wrap:wrap;margin-top:4px;">
        ${[
          ['pass_comp', '✓ Pass Comp'],
          ['rush', '🏃 Rush Gain'],
          ['pass_inc', '✕ Incomplete'],
          ['pass_td', '🏈 Pass TD'],
          ['rush_td', '🏈 Rush TD'],
        ]
          .map(
            ([kId, kLbl]) =>
              `<button type="button" data-sr-kind="${kId}" class="${tapKind === kId ? 'primary-btn' : 'secondary-btn'}" style="padding:5px 10px;font-size:0.8rem;">${kLbl}</button>`
          )
          .join('')}
      </div>

      <label style="display:flex;align-items:center;gap:8px;font-size:0.82rem;margin-top:4px;cursor:pointer;">
        <input id="chk-sr-sync-board" type="checkbox" ${alsoLogScoreboard ? 'checked' : ''} />
        <span>Also log tapped zone play to live Scoreboard &amp; Field</span>
      </label>

      <div class="saved-item-card" style="padding:10px;">
        <canvas id="web-spray-radar-canvas" width="760" height="520" style="width:100%;max-width:680px;height:auto;border-radius:18px;cursor:pointer;display:block;margin:0 auto;"></canvas>
      </div>

      <div class="saved-item-card">
        <strong>${escapeXml(summary.scoutingInsight)}</strong>
        <div style="display:flex;gap:8px;flex-wrap:wrap;margin-top:10px;">
          <button type="button" id="btn-sr-export-png" class="primary-btn">🖼 Download 1200×900 Scouting Radar PNG</button>
          <button type="button" id="btn-sr-clear" class="secondary-btn">Clear Chart</button>
        </div>
      </div>
    `;

    const cv = body.querySelector('#web-spray-radar-canvas');
    drawWebSprayRadarCanvas(cv.getContext('2d'), cv.width, cv.height, summary, teamName);

    cv.addEventListener('click', (ev) => {
      const r = cv.getBoundingClientRect();
      const x = ((ev.clientX - r.left) / r.width) * cv.width;
      const y = ((ev.clientY - r.top) / r.height) * cv.height;
      const padX = cv.width * 0.045;
      const top = cv.height * 0.12;
      const bot = cv.height * 0.86;
      if (x < padX || x > cv.width - padX || y < top || y > bot) return;
      const col = Math.min(2, Math.max(0, Math.floor(((x - padX) / (cv.width - 2 * padX)) * 3)));
      const row = Math.min(2, Math.max(0, Math.floor(((y - top) / (bot - top)) * 3)));
      const zIdx = row * 3 + col;
      const yds = defaultYardsForWebZone(zIdx, tapKind);
      appendWebSprayEvent({ side, zoneIndex: zIdx, kind: tapKind, yards: yds });
      const zName = zoneTitleWeb(zIdx);

      if (alsoLogScoreboard && !isSpectatorReadOnly) {
        scoringTargetSide = side;
        if (tapKind === 'pass_td' || tapKind === 'rush_td') {
          recordPlay({
            side,
            points: 6,
            label: `${tapKind === 'pass_td' ? 'Pass' : 'Rush'} TD (${zName})`,
            isTD: true,
          });
        } else if (tapKind === 'pass_inc') {
          recordPlay({ side, points: 0, label: `Incomplete Pass (${zName})`, isTD: false });
        } else {
          game.possession = side;
          adjustBallYards(yds, false, `${tapKind === 'rush' ? 'Run' : 'Pass'} +${yds}y (${zName})`);
        }
      } else {
        triggerPixelHaptics('tap');
      }
      renderRadarUi();
    });

    body.querySelector('#btn-sr-away')?.addEventListener('click', () => {
      side = 'away';
      renderRadarUi();
    });
    body.querySelector('#btn-sr-home')?.addEventListener('click', () => {
      side = 'home';
      renderRadarUi();
    });
    body.querySelectorAll('[data-sr-filter]').forEach((b) => {
      b.addEventListener('click', () => {
        filterMode = b.getAttribute('data-sr-filter') || 'all';
        renderRadarUi();
      });
    });
    body.querySelectorAll('[data-sr-kind]').forEach((b) => {
      b.addEventListener('click', () => {
        tapKind = b.getAttribute('data-sr-kind') || 'pass_comp';
        renderRadarUi();
      });
    });
    body.querySelector('#chk-sr-sync-board')?.addEventListener('change', (e) => {
      alsoLogScoreboard = Boolean(e.target.checked);
    });
    body.querySelector('#btn-sr-export-png')?.addEventListener('click', () => {
      exportWebSprayRadarPng(summary, teamName);
    });
    body.querySelector('#btn-sr-clear')?.addEventListener('click', () => {
      clearWebSprayEventsForSide(side);
      renderRadarUi();
    });
  };

  renderRadarUi();
}

function openWebGameStoryReelModal() {
  $('modal-toolbox')?.classList.add('hidden');
  cleanupActiveWebHighlightSession();
  if (stopActiveStoryReel) {
    stopActiveStoryReel();
    stopActiveStoryReel = null;
  }
  const body = openOverachieverModal(
    '🎬 9:16 Game Story Auto-Recap Video',
    'Renders an 8-second vertical 9:16 broadcast video stitching your Matchup Score Count-Up, Win-Probability Curve & Top Drives, and Shimmering Foil MVP Card!'
  );
  if (!body) return;

  const lvl = getLevelById(game.levelId);
  const wpSeries = computeWebWinProbSeries(game);
  const fallbackMvp = familyRoster[0]
    ? {
        name: familyRoster[0].name,
        jersey: familyRoster[0].jersey || '1',
        position: familyRoster[0].position || 'MVP',
        side: familyRoster[0].defaultSide === 'away' ? 'away' : 'home',
      }
    : { name: `${game.homeName} MVP`, jersey: '1', position: 'CAPTAIN', side: 'home' };
  const previewCard = computeWebAthleteCardStats(game, savedGames, fallbackMvp, lvl.shortName);

  body.innerHTML = `
    <div class="saved-item-card" style="text-align:center;">
      <canvas id="web-story-reel-canvas" width="540" height="960" style="width:234px;height:416px;border-radius:20px;box-shadow:0 16px 38px rgba(0,0,0,0.45);margin:0 auto;display:block;"></canvas>
      <p id="web-story-status" class="panel-caption" style="margin-top:10px;">
        3-Act Storyboard: Scene 1 Score Count-Up → Scene 2 Win-Prob &amp; Top Drives → Scene 3 Foil MVP Trading Card
      </p>
      <div style="display:flex;gap:8px;flex-wrap:wrap;justify-content:center;margin-top:8px;">
        <button type="button" id="btn-story-generate" class="primary-btn">🎬 Generate &amp; Download 9:16 Game Story Video</button>
      </div>
    </div>
  `;

  const cv = body.querySelector('#web-story-reel-canvas');
  drawWebStoryReelFrame(
    cv.getContext('2d'),
    cv.width,
    cv.height,
    46,
    160,
    game,
    lvl.shortName,
    wpSeries,
    previewCard,
    formatDownAndDistance(),
    formatClock(game.clockSeconds),
    getPeriodShortLabel(game.period, game.totalPeriods)
  );

  const statusEl = body.querySelector('#web-story-status');
  const btnGen = body.querySelector('#btn-story-generate');
  btnGen?.addEventListener('click', () => {
    btnGen.disabled = true;
    statusEl.textContent = '⏳ Rendering 9:16 Game Story Video... 0%';
    stopActiveStoryReel = recordWebGameStoryVideo({
      canvas: cv,
      game,
      savedGames,
      familyRoster,
      levelName: lvl.shortName,
      downDistStr: formatDownAndDistance(),
      clockStr: formatClock(game.clockSeconds),
      periodShortStr: getPeriodShortLabel(game.period, game.totalPeriods),
      onProgress: (pct) => {
        statusEl.textContent = `⏳ Rendering 9:16 Game Story Video... ${pct}%`;
      },
      onComplete: (blob, ext) => {
        stopActiveStoryReel = null;
        btnGen.disabled = false;
        statusEl.textContent = `✅ 9:16 Game Story Ready (${Math.round(blob.size / 1024)} KB)!`;
        playToneSequence('td');
        shareOrDownloadVideoBlob(
          blob,
          `SidelineFamily-GameStory-9x16.${ext}`,
          `${game.awayName} ${game.awayScore} - ${game.homeScore} ${game.homeName}`
        );
      },
    });
  });
}

function openWebSeasonScheduleModal() {
  $('modal-toolbox')?.classList.add('hidden');
  cleanupActiveWebHighlightSession();
  const body = openOverachieverModal(
    '📅 Season Schedule, Snack & Chain-Gang Roster (.ics)',
    'Manage weekly opponents, kickoff times, 🍊 Halftime Snack Families & ⛓ Chain-Gang Volunteers — load any week onto the Scoreboard or export an official .ics to Google Calendar!'
  );
  if (!body) return;

  let schedule = loadWebSeasonSchedule(game);
  const bayflCfg = loadBayflSeasonConfig();
  const clubs = bayflCfg?.clubs || DEFAULT_BAYFL_2026_CLUBS;
  let showAdd = false;

  const renderSchedUi = () => {
    const myTeam = game.homeName || 'Home Team';
    const lvl = getLevelById(game.levelId);

    const clubChips = clubs
      .map(
        (c) =>
          `<button type="button" data-sched-club="${escapeXml(`${c.organization} ${c.mascot}`.trim())}" data-sched-hex="${escapeXml(c.primaryHex || '#0E4D92')}" class="secondary-btn" style="padding:4px 9px;font-size:0.76rem;">${escapeXml(`${c.organization} ${c.mascot}`.trim())}</button>`
      )
      .join('');

    const rowsHtml = schedule
      .map(
        (wk, idx) => `
        <div class="saved-item-card">
          <div style="display:flex;justify-content:space-between;align-items:center;">
            <strong style="color:#FCC934;font-size:0.82rem;">WEEK ${wk.weekNumber} • ${escapeXml(wk.dateIso)} @ ${escapeXml(wk.kickoffTime)}</strong>
            <button type="button" data-sched-del="${idx}" class="danger-text-btn">✕ Remove</button>
          </div>
          <h3 class="saved-card-title" style="margin-top:4px;">${escapeXml(myTeam)} ${wk.isHome ? 'vs' : '@'} ${escapeXml(wk.opponentName)}</h3>
          <p class="panel-caption">📍 ${escapeXml(wk.fieldLocation)}</p>
          ${wk.snackFamily ? `<div style="font-size:0.84rem;margin-top:4px;">🍊 <strong>Halftime Snacks:</strong> ${escapeXml(wk.snackFamily)}</div>` : ''}
          ${wk.chainGangCrew ? `<div style="font-size:0.84rem;">⛓ <strong>Chain Gang:</strong> ${escapeXml(wk.chainGangCrew)}</div>` : ''}
          ${wk.carpoolNote ? `<div style="font-size:0.84rem;">🚗 <strong>Note:</strong> ${escapeXml(wk.carpoolNote)}</div>` : ''}
          <div style="margin-top:8px;">
            <button type="button" data-sched-load="${idx}" class="primary-btn">▶ Load Week ${wk.weekNumber} Onto Live Scoreboard</button>
          </div>
        </div>`
      )
      .join('');

    const todayIso = new Date().toISOString().slice(0, 10);
    const emptyHtml =
      schedule.length === 0
        ? `<div class="empty-state">No games scheduled yet. Tap <strong>+ Add Game Week</strong> above to add your games manually.</div>`
        : '';

    body.innerHTML = `
      <div style="display:flex;gap:8px;flex-wrap:wrap;">
        <button type="button" id="btn-sched-toggle-add" class="primary-btn">${showAdd ? '▴ Hide Add Week' : '+ Add Game Week'}</button>
        ${schedule.length > 0 ? `<button type="button" id="btn-sched-export-ics" class="secondary-btn">Export .ics to Google Calendar</button>` : ''}
        ${schedule.length > 0 ? `<button type="button" id="btn-sched-copy-text" class="secondary-btn">Copy Duty Text</button>` : ''}
        <button type="button" id="btn-sched-cancel-ics" class="secondary-btn" style="border-color:rgba(255,92,108,0.55);color:#ffb4ab;">Remove App Events From Google Calendar (.ics Cancel)</button>
        ${schedule.length > 0 ? `<button type="button" id="btn-sched-clear-all" class="danger-text-btn">Clear All Weeks</button>` : ''}
      </div>

      ${
        showAdd
          ? `
        <div class="saved-item-card">
          <strong>Add Scheduled Matchup &amp; Sideline Volunteers</strong>
          <div style="display:flex;gap:5px;flex-wrap:wrap;margin:8px 0;">${clubChips}</div>
          <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(170px,1fr));gap:8px;">
            <input id="inp-sw-opp" type="text" placeholder="Opponent Team Name" class="quick-player-input" />
            <input id="inp-sw-date" type="date" value="${todayIso}" class="quick-player-input" />
            <input id="inp-sw-time" type="time" value="10:00" class="quick-player-input" />
            <select id="inp-sw-ha" class="quick-player-input">
              <option value="home">Home Game (vs)</option>
              <option value="away">Away Game (@)</option>
            </select>
            <input id="inp-sw-field" type="text" placeholder="Field / Stadium Location" class="quick-player-input" />
            <input id="inp-sw-snacks" type="text" placeholder="Halftime Snack Family (optional)" class="quick-player-input" />
            <input id="inp-sw-chains" type="text" placeholder="Chain-Gang Crew (optional)" class="quick-player-input" />
            <input id="inp-sw-note" type="text" placeholder="Arrival / Jersey Note (optional)" class="quick-player-input" />
          </div>
          <input id="inp-sw-hex" type="hidden" value="#0E4D92" />
          <div style="margin-top:10px;">
            <button type="button" id="btn-sw-save" class="primary-btn">Save Week to Schedule</button>
          </div>
        </div>`
          : ''
      }

      ${emptyHtml}
      <div style="display:flex;flex-direction:column;gap:8px;">${rowsHtml}</div>
    `;

    body.querySelector('#btn-sched-export-ics')?.addEventListener('click', () => {
      if (schedule.length === 0) {
        showAlert('Add at least one game week first before exporting to Google Calendar.');
        return;
      }
      downloadWebSeasonIcs(myTeam, lvl.fullName, schedule);
    });
    body.querySelector('#btn-sched-cancel-ics')?.addEventListener('click', () => {
      downloadWebCancelSeasonIcs(myTeam, schedule);
      showAlert('Downloaded SidelineFamily-RemoveCalendarEvents.ics — open/import it in Google Calendar to cancel previously imported Sideline Family events.');
    });
    body.querySelector('#btn-sched-clear-all')?.addEventListener('click', () => {
      schedule = [];
      saveWebSeasonSchedule(schedule);
      renderSchedUi();
    });
    body.querySelector('#btn-sched-copy-text')?.addEventListener('click', async () => {
      const txt = buildWebGroupChatDutyText(myTeam, schedule);
      try {
        await navigator.clipboard.writeText(txt);
        showAlert('Copied Season Schedule & Family Sideline Duty Roster to clipboard!');
      } catch {
        showAlert(txt);
      }
    });
    body.querySelector('#btn-sched-toggle-add')?.addEventListener('click', () => {
      showAdd = !showAdd;
      renderSchedUi();
    });
    body.querySelectorAll('[data-sched-club]').forEach((b) => {
      b.addEventListener('click', () => {
        const oppEl = body.querySelector('#inp-sw-opp');
        const hexEl = body.querySelector('#inp-sw-hex');
        if (oppEl) oppEl.value = b.getAttribute('data-sched-club') || '';
        if (hexEl) hexEl.value = b.getAttribute('data-sched-hex') || '#0E4D92';
      });
    });
    body.querySelector('#btn-sw-save')?.addEventListener('click', () => {
      const opp = body.querySelector('#inp-sw-opp').value.trim();
      if (!opp) {
        showAlert('Enter an opponent team name first.');
        return;
      }
      schedule.push({
        weekNumber: schedule.length + 1,
        dateIso: body.querySelector('#inp-sw-date').value || todayIso,
        kickoffTime: body.querySelector('#inp-sw-time').value || '10:00',
        opponentName: opp,
        opponentColorHex: body.querySelector('#inp-sw-hex').value || '#0E4D92',
        isHome: body.querySelector('#inp-sw-ha').value !== 'away',
        fieldLocation: body.querySelector('#inp-sw-field').value.trim(),
        snackFamily: body.querySelector('#inp-sw-snacks').value.trim(),
        chainGangCrew: body.querySelector('#inp-sw-chains').value.trim(),
        carpoolNote: body.querySelector('#inp-sw-note').value.trim(),
      });
      saveWebSeasonSchedule(schedule);
      showAdd = false;
      renderSchedUi();
    });
    body.querySelectorAll('[data-sched-del]').forEach((b) => {
      b.addEventListener('click', () => {
        const idx = Number(b.getAttribute('data-sched-del'));
        schedule.splice(idx, 1);
        schedule = schedule.map((w, i) => ({ ...w, weekNumber: i + 1 }));
        saveWebSeasonSchedule(schedule);
        renderSchedUi();
      });
    });
    body.querySelectorAll('[data-sched-load]').forEach((b) => {
      b.addEventListener('click', () => {
        if (isSpectatorReadOnly) return;
        const wk = schedule[Number(b.getAttribute('data-sched-load'))];
        if (!wk) return;
        pushUndoSnapshot();
        stopClock();
        const keepTeam = myTeam;
        const keepColor = game.homeColor;
        if (wk.isHome) {
          game.homeName = keepTeam;
          game.homeColor = keepColor;
          game.awayName = wk.opponentName;
          game.awayColor = sanitizeHexColor(wk.opponentColorHex, '#8B2635');
        } else {
          game.awayName = keepTeam;
          game.awayColor = keepColor;
          game.homeName = wk.opponentName;
          game.homeColor = sanitizeHexColor(wk.opponentColorHex, '#0E4D92');
        }
        game.title = `Week ${wk.weekNumber} • ${wk.fieldLocation}`;
        $('modal-overachiever')?.classList.add('hidden');
        switchActiveView('scoreboard');
        renderAll();
        scheduleCloudAutoSync();
      });
    });
  };

  renderSchedUi();
}

function initWave5BroadcastSuite() {
  $('btn-toolbox-crew-coop')?.addEventListener('click', openWebCrewCoOpModal);
  $('btn-toolbox-spray-radar')?.addEventListener('click', openWebSprayRadarModal);
  $('btn-open-spray-radar')?.addEventListener('click', openWebSprayRadarModal);
  $('btn-toolbox-story-mp4')?.addEventListener('click', openWebGameStoryReelModal);
  $('btn-games-open-story')?.addEventListener('click', openWebGameStoryReelModal);
  $('btn-toolbox-schedule-ics')?.addEventListener('click', openWebSeasonScheduleModal);
  $('btn-games-open-schedule')?.addEventListener('click', openWebSeasonScheduleModal);
}

// ============================================================================
// WAVE 6 FLAGSHIP PRO-SPORTS SUITE (v4.1.0)
// 1. Full-Screen Landscape Tailgate Tablet / TV Jumbotron Arena + Fireworks
// 2. Youth Athlete Combine & 40-Yd Reaction Stopwatch Lab
// 3. Interactive Visual Offensive & Defensive Depth Chart Turf Board + PNG
// 4. Full Season Backup Vault (.sideline.json Export & Restore)
// ============================================================================

let jumboLastTotalScore = -1;
let stopJumboFireworks = null;

function syncWebJumbotronOverlay() {
  const overlay = $('jumbotron-overlay');
  if (!overlay || overlay.classList.contains('hidden')) return;
  const lvl = getLevelById(game.levelId);

  $('jumbo-level-kicker').textContent = `${lvl.fullName.toUpperCase()} • ARENA DISPLAY`;
  $('jumbo-match-title').textContent = (game.title || 'GAMEDAY').toUpperCase();
  $('jumbo-name-away').textContent = game.awayName;
  $('jumbo-name-home').textContent = game.homeName;
  $('jumbo-score-away').textContent = String(game.awayScore);
  $('jumbo-score-home').textContent = String(game.homeScore);
  $('jumbo-to-away').textContent = `${game.awayTimeouts} TO`;
  $('jumbo-to-home').textContent = `${game.homeTimeouts} TO`;

  const crestAway = $('jumbo-crest-away');
  const crestHome = $('jumbo-crest-home');
  if (crestAway) {
    crestAway.innerHTML = buildTeamCrestHtml(
      game.awayName,
      game.awayColor,
      game.awayLogoUrl || '',
      76,
      game.possession === 'away'
    );
  }
  if (crestHome) {
    crestHome.innerHTML = buildTeamCrestHtml(
      game.homeName,
      game.homeColor,
      game.homeLogoUrl || '',
      76,
      game.possession === 'home'
    );
  }

  $('jumbo-period-label').textContent = getPeriodFullLabel(game.period, game.totalPeriods, game.status).toUpperCase();
  const clockEl = $('jumbo-clock-readout');
  clockEl.textContent = formatClock(game.clockSeconds);
  clockEl.classList.toggle('is-running', Boolean(clockInterval));
  $('jumbo-clock-readout').setAttribute('aria-label', `Game Clock ${formatClock(game.clockSeconds)}`);

  const pcText = $('playclock-readout')?.textContent || '40s';
  $('jumbo-playclock-readout').textContent = `${$('playclock-caption')?.textContent || 'PLAY'} ${pcText}`;
  $('jumbo-down-dist').textContent = formatDownAndDistance().toUpperCase();
  $('btn-jumbo-clock-toggle').textContent = clockInterval ? 'Pause Clock' : 'Start Clock';

  const topPlay = game.plays?.[0];
  $('jumbo-last-play').textContent = topPlay
    ? `${topPlay.periodLabel} ${topPlay.time} • ${topPlay.teamName}: ${topPlay.label}${topPlay.player ? ` (${topPlay.player})` : ''}`
    : 'Ready for Kickoff';

  const totalScore = (game.awayScore || 0) + (game.homeScore || 0);
  if (jumboLastTotalScore >= 0 && totalScore >= jumboLastTotalScore + 6) {
    if (stopJumboFireworks) stopJumboFireworks();
    stopJumboFireworks = launchJumbotronFireworks(
      $('jumbotron-fireworks-canvas'),
      game.awayColor,
      game.homeColor
    );
  }
  jumboLastTotalScore = totalScore;
}

function openWebJumbotronOverlay() {
  $('modal-toolbox')?.classList.add('hidden');
  const overlay = $('jumbotron-overlay');
  if (!overlay) return;
  jumboLastTotalScore = (game.awayScore || 0) + (game.homeScore || 0);
  overlay.classList.remove('hidden');
  syncWebJumbotronOverlay();
}

function openWebCombineLabModal() {
  $('modal-toolbox')?.classList.add('hidden');
  cleanupActiveWebHighlightSession();
  const body = openOverachieverModal(
    '40-Yd Combine & Speed Lab',
    'Reaction-timed 40-Yard Dash stopwatch + Pro Agility, Broad Jump & Arm metrics'
  );
  if (!body) return;

  const athletes = familyRoster.length > 0
    ? familyRoster.map((p) => ({
        key: p.jersey ? `${p.name} #${p.jersey}` : p.name,
        name: p.name,
        jersey: p.jersey || '1',
        pos: p.position || 'ATH',
      }))
    : [{ key: 'Leo #12', name: 'Leo', jersey: '12', pos: 'QB' }];

  let selectedIdx = 0;
  let dashState = 'idle'; // 'idle' | 'set' | 'running'
  let whistleAt = 0;
  let sprintStartedAt = 0;
  let reactionMs = 0;
  let liveElapsedSec = 0;
  let rafId = 0;
  let setTimer = 0;

  const renderCombine = () => {
    cancelAnimationFrame(rafId);
    clearTimeout(setTimer);
    dashState = 'idle';

    const cur = athletes[selectedIdx] || athletes[0];
    const records = loadWebCombineRecords();
    const rec = records[cur.key] || { fortyYdSec: 0, shuttleSec: 0, broadJumpIn: 0, throwDistYd: 0, reactionMs: 0 };
    const ratings = computeCombineRatings(rec);

    const chips = athletes
      .map(
        (a, idx) =>
          `<button type="button" data-comb-idx="${idx}" class="${idx === selectedIdx ? 'primary-btn' : 'secondary-btn'}" style="padding:5px 11px;font-size:0.8rem;">${escapeXml(a.key)}</button>`
      )
      .join('');

    const gaugeBar = (lbl, val, metricText) => `
      <div style="background:rgba(255,255,255,0.04);padding:10px 12px;border-radius:14px;">
        <div style="display:flex;justify-content:space-between;font-size:0.78rem;font-weight:800;">
          <span>${lbl}</span>
          <span style="color:#FCC934;">${val > 0 ? `${val} OVR • ${metricText}` : 'Not Recorded'}</span>
        </div>
        <div style="height:7px;border-radius:999px;background:rgba(255,255,255,0.1);margin-top:6px;overflow:hidden;">
          <div style="height:100%;width:${val > 0 ? val : 0}%;background:linear-gradient(90deg,#38BDF8,#FCC934);border-radius:999px;"></div>
        </div>
      </div>`;

    body.innerHTML = `
      <div class="photo-hero-card photo-hero-card--football" style="min-height:118px;margin-bottom:4px;">
        <div class="photo-hero-inner">
          <div>
            <span class="photo-hero-kicker">COMBINE RATING • ${ratings.ovr > 0 ? `${ratings.ovr} OVR` : 'NO DRILLS LOGGED YET'}</span>
            <h3 class="photo-hero-title">${escapeXml(cur.key)} (${escapeXml(cur.pos)})</h3>
          </div>
        </div>
      </div>

      <div style="display:flex;gap:6px;flex-wrap:wrap;">${chips}</div>

      <div class="saved-item-card" style="text-align:center;">
        <span style="font-size:0.7rem;font-weight:800;letter-spacing:0.12em;text-transform:uppercase;opacity:0.7;">40-YARD LASER STOPWATCH</span>
        <div id="comb-stopwatch-readout" style="font-family:var(--font-display);font-size:3.8rem;font-weight:800;font-variant-numeric:tabular-nums;line-height:1;margin:6px 0;color:#FCC934;">
          ${rec.fortyYdSec > 0 ? `${rec.fortyYdSec.toFixed(2)}s` : '0.00s'}
        </div>
        <div id="comb-reaction-sub" style="font-size:0.78rem;font-weight:700;opacity:0.8;margin-bottom:10px;">
          ${rec.reactionMs > 0 ? `Best Reaction: ${rec.reactionMs} ms` : 'Tap Set -> Wait for Whistle -> Tap First Step -> Tap Finish'}
        </div>
        <div style="display:flex;gap:8px;justify-content:center;flex-wrap:wrap;">
          <button type="button" id="btn-comb-gate" class="primary-btn" style="min-width:190px;">On Your Marks (Set)</button>
        </div>
      </div>

      <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(190px,1fr));gap:8px;">
        ${gaugeBar('SPEED (40-YD)', ratings.spd, rec.fortyYdSec ? `${rec.fortyYdSec}s` : '—')}
        ${gaugeBar('AGILITY (5-10-5)', ratings.agi, rec.shuttleSec ? `${rec.shuttleSec}s` : '—')}
        ${gaugeBar('EXPLOSION (BROAD)', ratings.pwr, rec.broadJumpIn ? `${rec.broadJumpIn}"` : '—')}
        ${gaugeBar('ARM (THROW YDS)', ratings.arm, rec.throwDistYd ? `${rec.throwDistYd}y` : '—')}
      </div>

      <div class="saved-item-card">
        <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(130px,1fr));gap:8px;">
          <input id="inp-cb-40" type="number" step="0.01" value="${rec.fortyYdSec || ''}" placeholder="40-Yd (s)" class="quick-player-input" />
          <input id="inp-cb-shuttle" type="number" step="0.01" value="${rec.shuttleSec || ''}" placeholder="5-10-5 Shuttle (s)" class="quick-player-input" />
          <input id="inp-cb-broad" type="number" step="1" value="${rec.broadJumpIn || ''}" placeholder="Broad Jump (in)" class="quick-player-input" />
          <input id="inp-cb-throw" type="number" step="1" value="${rec.throwDistYd || ''}" placeholder="Throw Dist (yd)" class="quick-player-input" />
        </div>
        <div style="margin-top:10px;">
          <button type="button" id="btn-cb-save" class="primary-btn">Save Combine Metrics</button>
        </div>
      </div>
    `;

    body.querySelectorAll('[data-comb-idx]').forEach((b) => {
      b.addEventListener('click', () => {
        selectedIdx = Number(b.getAttribute('data-comb-idx')) || 0;
        renderCombine();
      });
    });

    const readoutEl = body.querySelector('#comb-stopwatch-readout');
    const subEl = body.querySelector('#comb-reaction-sub');
    const gateBtn = body.querySelector('#btn-comb-gate');

    const updateTimerLoop = () => {
      if (dashState !== 'running') return;
      liveElapsedSec = (performance.now() - whistleAt) / 1000;
      readoutEl.textContent = `${liveElapsedSec.toFixed(2)}s`;
      rafId = requestAnimationFrame(updateTimerLoop);
    };

    gateBtn?.addEventListener('click', () => {
      if (dashState === 'idle') {
        dashState = 'set';
        readoutEl.textContent = 'SET...';
        subEl.textContent = 'Hold steady for whistle...';
        gateBtn.textContent = 'Wait for Whistle...';
        setTimer = setTimeout(() => {
          whistleAt = performance.now();
          sprintStartedAt = 0;
          dashState = 'running';
          playToneSequence('whistle');
          gateBtn.textContent = 'Tap First Step (Reaction)';
          subEl.textContent = 'WHISTLE! Tap First Step or Finish!';
          updateTimerLoop();
        }, 1200 + Math.random() * 1400);
      } else if (dashState === 'running' && sprintStartedAt === 0) {
        sprintStartedAt = performance.now();
        reactionMs = Math.round(sprintStartedAt - whistleAt);
        gateBtn.textContent = 'CROSS 40-YD FINISH!';
        subEl.textContent = `Reaction: ${reactionMs} ms • Sprint in progress...`;
      } else if (dashState === 'running') {
        cancelAnimationFrame(rafId);
        dashState = 'idle';
        const finalSec = Number(((performance.now() - whistleAt) / 1000).toFixed(2));
        saveWebCombineRecord(cur.key, {
          fortyYdSec: finalSec,
          reactionMs: reactionMs || 185,
        });
        playToneSequence('td');
        renderCombine();
      }
    });

    body.querySelector('#btn-cb-save')?.addEventListener('click', () => {
      saveWebCombineRecord(cur.key, {
        fortyYdSec: Number(body.querySelector('#inp-cb-40').value) || rec.fortyYdSec,
        shuttleSec: Number(body.querySelector('#inp-cb-shuttle').value) || rec.shuttleSec,
        broadJumpIn: Number(body.querySelector('#inp-cb-broad').value) || rec.broadJumpIn,
        throwDistYd: Number(body.querySelector('#inp-cb-throw').value) || rec.throwDistYd,
        reactionMs: rec.reactionMs,
      });
      triggerPixelHaptics('tap');
      renderCombine();
    });
  };

  renderCombine();
}

function openWebDepthChartModal() {
  $('modal-toolbox')?.classList.add('hidden');
  cleanupActiveWebHighlightSession();
  const body = openOverachieverModal(
    'Formation & Depth Chart Board',
    'Tap any turf position puck to assign an athlete • Green halo = 6+ BAYFL MPR snaps met'
  );
  if (!body) return;

  let tplKey = game.levelId === 'bayfl_flag'
    ? 'bayfl_8v8'
    : game.levelId.includes('flag')
      ? 'flag_5v5'
      : 'tackle_11_off';
  const allSaved = loadWebFormations();
  let selectedSlot = '';

  const renderDepth = () => {
    const tpl = FORMATION_TEMPLATES[tplKey] || FORMATION_TEMPLATES.bayfl_8v8;
    const assign = allSaved[tplKey] || {};
    if (!selectedSlot && tpl.slots[0]) selectedSlot = tpl.slots[0].id;

    const tplBtns = Object.entries(FORMATION_TEMPLATES)
      .map(
        ([k, v]) =>
          `<button type="button" data-dc-tpl="${k}" class="${k === tplKey ? 'primary-btn' : 'secondary-btn'}" style="padding:5px 10px;font-size:0.78rem;">${escapeXml(v.label)}</button>`
      )
      .join('');

    const candidates = [
      ...familyRoster.map((p) => (p.jersey ? `${p.name} #${p.jersey}` : p.name)),
      ...((loadedGameRosters[game.possession]?.players || [])
        .slice(0, 18)
        .map((p) => (p.jersey ? `${p.name} #${p.jersey}` : p.name))),
    ];
    const uniqueTags = [...new Set(candidates)];

    const rosterChips = uniqueTags.length > 0
      ? uniqueTags
          .map(
            (tag) =>
              `<button type="button" data-dc-assign="${escapeXml(tag)}" class="secondary-btn" style="padding:5px 10px;font-size:0.78rem;">${escapeXml(tag)}</button>`
          )
          .join('')
      : `<span class="panel-caption">Add athletes on the Players tab or enter below:</span>`;

    body.innerHTML = `
      <div style="display:flex;gap:6px;flex-wrap:wrap;">${tplBtns}</div>

      <div class="saved-item-card" style="padding:10px;">
        <canvas id="web-depth-chart-canvas" width="800" height="520" style="width:100%;max-width:720px;height:auto;border-radius:18px;display:block;margin:0 auto;cursor:pointer;"></canvas>
      </div>

      <div class="saved-item-card">
        <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;flex-wrap:wrap;">
          <strong>Assign Slot: <span style="color:#FCC934;">${escapeXml(selectedSlot)}</span></strong>
          <div style="display:flex;gap:6px;">
            <button type="button" id="btn-dc-clear-slot" class="secondary-btn" style="padding:4px 10px;font-size:0.78rem;">Clear Slot</button>
            <button type="button" id="btn-dc-export-png" class="primary-btn" style="padding:4px 12px;font-size:0.78rem;">Export Lineup PNG</button>
          </div>
        </div>
        <div style="display:flex;gap:6px;flex-wrap:wrap;margin-top:8px;">${rosterChips}</div>
        <div style="display:flex;gap:8px;margin-top:8px;">
          <input id="inp-dc-custom" type="text" maxlength="26" placeholder="Custom Player (e.g. Sam #7)" class="quick-player-input" style="flex:1;" />
          <button type="button" id="btn-dc-set-custom" class="primary-btn">Assign</button>
        </div>
      </div>
    `;

    const cv = body.querySelector('#web-depth-chart-canvas');
    drawWebFormationBoard(cv.getContext('2d'), cv.width, cv.height, tplKey, assign, game, selectedSlot);

    cv.addEventListener('click', (ev) => {
      const r = cv.getBoundingClientRect();
      const x = ((ev.clientX - r.left) / r.width) * cv.width;
      const y = ((ev.clientY - r.top) / r.height) * cv.height;
      let best = null;
      let bestDist = 99999;
      for (const s of tpl.slots) {
        const dx = s.x * cv.width - x;
        const dy = s.y * cv.height - y;
        const d = Math.hypot(dx, dy);
        if (d < bestDist && d < 75) {
          bestDist = d;
          best = s.id;
        }
      }
      if (best) {
        selectedSlot = best;
        renderDepth();
      }
    });

    const setSlotTag = (tag) => {
      if (!selectedSlot) return;
      if (!allSaved[tplKey]) allSaved[tplKey] = {};
      if (tag) allSaved[tplKey][selectedSlot] = tag;
      else delete allSaved[tplKey][selectedSlot];
      saveWebFormations(allSaved);
      // Advance to next unassigned slot automatically for rapid lineup entry
      const nextEmpty = tpl.slots.find((s) => !allSaved[tplKey][s.id]);
      if (nextEmpty) selectedSlot = nextEmpty.id;
      triggerPixelHaptics('tap');
      renderDepth();
    };

    body.querySelectorAll('[data-dc-tpl]').forEach((b) => {
      b.addEventListener('click', () => {
        tplKey = b.getAttribute('data-dc-tpl') || 'bayfl_8v8';
        selectedSlot = '';
        renderDepth();
      });
    });
    body.querySelectorAll('[data-dc-assign]').forEach((b) => {
      b.addEventListener('click', () => setSlotTag(b.getAttribute('data-dc-assign') || ''));
    });
    body.querySelector('#btn-dc-clear-slot')?.addEventListener('click', () => setSlotTag(''));
    body.querySelector('#btn-dc-set-custom')?.addEventListener('click', () => {
      const v = body.querySelector('#inp-dc-custom').value.trim();
      if (v) setSlotTag(v);
    });
    body.querySelector('#btn-dc-export-png')?.addEventListener('click', () => {
      exportWebFormationPng(tplKey, assign, game);
    });
  };

  renderDepth();
}

function openWebBackupVaultModal() {
  $('modal-toolbox')?.classList.add('hidden');
  cleanupActiveWebHighlightSession();
  const body = openOverachieverModal(
    'Season Backup Vault',
    'Portable .sideline.json archive of games, rosters, combine metrics, lineups & schedules'
  );
  if (!body) return;

  const scheduleCount = loadWebSeasonSchedule(game).length;
  const combineCount = Object.keys(loadWebCombineRecords()).length;

  body.innerHTML = `
    <div class="photo-hero-card photo-hero-card--aerial" style="min-height:118px;margin-bottom:6px;">
      <div class="photo-hero-inner">
        <div>
          <span class="photo-hero-kicker">PORTABLE SEASON ARCHIVE</span>
          <h3 class="photo-hero-title">Vault Snapshot</h3>
        </div>
      </div>
    </div>

    <div class="rule-spec-metrics">
      <div class="rule-metric-box">
        <span class="rule-metric-val">${savedGames.length + 1}</span>
        <span class="rule-metric-lbl">GAMES</span>
      </div>
      <div class="rule-metric-box">
        <span class="rule-metric-val">${familyRoster.length}</span>
        <span class="rule-metric-lbl">ATHLETES</span>
      </div>
      <div class="rule-metric-box">
        <span class="rule-metric-val">${combineCount}</span>
        <span class="rule-metric-lbl">COMBINE</span>
      </div>
      <div class="rule-metric-box">
        <span class="rule-metric-val">${scheduleCount}</span>
        <span class="rule-metric-lbl">WEEKS</span>
      </div>
    </div>

    <div class="saved-item-card" style="display:flex;gap:10px;flex-wrap:wrap;align-items:center;">
      <button type="button" id="btn-vault-export" class="primary-btn">Export .sideline.json Vault</button>
      <label class="secondary-btn" style="cursor:pointer;">
        Restore from .sideline.json
        <input id="inp-vault-import" type="file" accept=".json,application/json" style="display:none;" />
      </label>
    </div>
  `;

  body.querySelector('#btn-vault-export')?.addEventListener('click', () => {
    exportWebSeasonVaultJson(game, savedGames, familyRoster);
    showAlert('Exported portable .sideline.json Season Vault!');
  });
  body.querySelector('#inp-vault-import')?.addEventListener('change', (ev) => {
    const file = ev.target.files?.[0];
    if (!file) return;
    const reader = new FileReader();
    reader.onload = () => {
      try {
        const parsed = restoreWebSeasonVaultObject(JSON.parse(String(reader.result || '{}')));
        if (parsed.activeGame && !isSpectatorReadOnly) {
          const g = parsed.activeGame;
          game.title = clampString(g.title || game.title, 100, game.title);
          game.levelId = getLevelById(g.levelId || game.levelId).id;
          game.awayName = clampString(g.awayName || game.awayName, 40, 'Away');
          game.awayColor = sanitizeHexColor(g.awayColor || g.awayColorHex, game.awayColor);
          game.awayScore = Number(g.awayScore ?? 0);
          game.homeName = clampString(g.homeName || game.homeName, 40, 'Home');
          game.homeColor = sanitizeHexColor(g.homeColor || g.homeColorHex, game.homeColor);
          game.homeScore = Number(g.homeScore ?? 0);
          if (Array.isArray(g.plays)) game.plays = g.plays;
        }
        $('modal-overachiever')?.classList.add('hidden');
        renderAll();
        showAlert('Season Vault restored!');
      } catch (err) {
        showAlert(err instanceof Error ? err.message : 'Could not parse backup file.');
      }
    };
    reader.readAsText(file);
  });
}

function initWave6ProSuite() {
  $('btn-open-jumbotron')?.addEventListener('click', openWebJumbotronOverlay);
  $('btn-toolbox-jumbotron')?.addEventListener('click', openWebJumbotronOverlay);
  $('btn-jumbo-close')?.addEventListener('click', () => {
    $('jumbotron-overlay')?.classList.add('hidden');
    if (document.fullscreenElement) {
      document.exitFullscreen?.().catch(() => {});
    }
  });
  $('btn-jumbo-fullscreen')?.addEventListener('click', () => {
    const el = $('jumbotron-overlay');
    if (!document.fullscreenElement) {
      el?.requestFullscreen?.().catch(() => {});
    } else {
      document.exitFullscreen?.().catch(() => {});
    }
  });
  $('btn-jumbo-fireworks')?.addEventListener('click', () => {
    if (stopJumboFireworks) stopJumboFireworks();
    stopJumboFireworks = launchJumbotronFireworks(
      $('jumbotron-fireworks-canvas'),
      game.awayColor,
      game.homeColor
    );
    playWebCrowdTouchdownRoar();
  });
  $('btn-jumbo-clock-toggle')?.addEventListener('click', () => {
    if (!isSpectatorReadOnly) toggleClock();
  });
  $('btn-jumbo-next-down')?.addEventListener('click', () => {
    if (!isSpectatorReadOnly) {
      game.down = game.down >= 4 ? 1 : game.down + 1;
      renderAll();
    }
  });
  $('btn-jumbo-td-away')?.addEventListener('click', () => {
    if (!isSpectatorReadOnly) {
      recordPlay({ side: 'away', points: 6, label: 'Touchdown', isTD: true });
    }
  });
  $('btn-jumbo-td-home')?.addEventListener('click', () => {
    if (!isSpectatorReadOnly) {
      recordPlay({ side: 'home', points: 6, label: 'Touchdown', isTD: true });
    }
  });

  $('btn-toolbox-combine')?.addEventListener('click', openWebCombineLabModal);
  $('btn-roster-open-combine')?.addEventListener('click', openWebCombineLabModal);
  $('btn-toolbox-depth')?.addEventListener('click', openWebDepthChartModal);
  $('btn-roster-open-depth')?.addEventListener('click', openWebDepthChartModal);
  $('btn-open-depth-inline')?.addEventListener('click', openWebDepthChartModal);
  $('btn-toolbox-vault')?.addEventListener('click', openWebBackupVaultModal);
  $('btn-games-open-vault')?.addEventListener('click', openWebBackupVaultModal);
}

function initWave7GoToFootballHub() {
  $('btn-bleacher-pickem')?.addEventListener('click', () => {
    const room = bleacherSpectatorRoom || webCastRoom;
    const candidates = familyRoster.map((p) => (p.jersey ? `${p.name} #${p.jersey}` : p.name));
    openFamilyBleacherPickemModal(room, game, openOverachieverModal, candidates);
  });

  $('btn-roster-open-playbook')?.addEventListener('click', () => {
    openAnimatedPlaybookModal(openOverachieverModal);
  });

  $('btn-toolbox-motion-playbook')?.addEventListener('click', () => {
    $('modal-toolbox')?.classList.add('hidden');
    openAnimatedPlaybookModal(openOverachieverModal);
  });

  initWave7LiveHub({
    openModal: openOverachieverModal,
    onSwitchView: (v) => switchActiveView(v),
    onMirrorLiveGame: (match) => {
      attachLiveEspnWebGame(match);
      closeOverachieverModal?.();
      $('modal-overachiever')?.classList.add('hidden');
      switchActiveView('scoreboard');
    },
  });
}

function initWave9UtilitySuite() {
  const closeToolbox = () => $('modal-toolbox')?.classList.add('hidden');

  $('btn-dir-team-schedule')?.addEventListener('click', () => {
    if (!directorySelectedTeam) return;
    $('modal-directory')?.classList.add('hidden');
    openTeamSeasonScheduleModal(
      {
        league: directorySelectedTeam.league || 'nfl',
        teamId: directorySelectedTeam.id || '',
        abbrev: directorySelectedTeam.abbreviation || '',
        teamName: directorySelectedTeam.displayName || directorySelectedTeam.shortName || '',
      },
      openOverachieverModal
    );
  });

  const openScout = () => {
    closeToolbox();
    openOpponentScoutNotebookModal(game, openOverachieverModal, () => renderOpponentScoutBanner());
  };
  $('btn-toolbox-scout-book')?.addEventListener('click', openScout);
  $('btn-open-scout-banner')?.addEventListener('click', openScout);

  const openSafety = () => {
    closeToolbox();
    openSidelineInjuryAndEmergencyModal(game, familyRoster, openOverachieverModal, (msg) => showAlert(msg));
  };
  $('btn-toolbox-safety-log')?.addEventListener('click', openSafety);
  $('btn-roster-open-safety')?.addEventListener('click', openSafety);

  const openGear = () => {
    closeToolbox();
    openEquipmentAndPaperworkVaultModal(familyRoster, openOverachieverModal, (msg) => showAlert(msg));
  };
  $('btn-toolbox-gear-vault')?.addEventListener('click', openGear);
  $('btn-roster-open-gear')?.addEventListener('click', openGear);

  $('btn-toolbox-kickoff-wx')?.addEventListener('click', () => {
    closeToolbox();
    openKickoffWeatherForecastModal({}, openOverachieverModal);
  });

  const openCsv = () => {
    closeToolbox();
    openCsvStatExporterModal(game, savedGames, openOverachieverModal);
  };
  $('btn-toolbox-export-csv')?.addEventListener('click', openCsv);
  $('btn-games-export-csv')?.addEventListener('click', openCsv);
}

function initWave10Season2027Suite() {
  const closeToolbox = () => $('modal-toolbox')?.classList.add('hidden');

  const openRulesEditor = () => {
    closeToolbox();
    openRuleOverrideEditorModal(
      game.levelId,
      FOOTBALL_LEVELS,
      openOverachieverModal,
      (updatedLevelId) => {
        if (game.levelId === updatedLevelId) {
          const lvl = getLevelById(updatedLevelId);
          if (!clockRunning && game.plays.length === 0) {
            game.clockSeconds = (lvl.periodMinutes || 8) * 60;
          }
        }
        saveLocalState();
        renderAll();
        showAlert('2027 division rule override saved & active.');
      }
    );
  };
  $('btn-toolbox-rule-overrides')?.addEventListener('click', openRulesEditor);
  $('btn-rules-open-overrides')?.addEventListener('click', openRulesEditor);

  const openRollover = () => {
    closeToolbox();
    openSeasonRolloverWizardModal(
      savedGames,
      familyRoster,
      game.levelId,
      openOverachieverModal,
      {
        onSeasonRollover: ({ targetYear, nextLevelId, ageUpRoster, resetScoreboard }) => {
          if (ageUpRoster && Array.isArray(familyRoster)) {
            for (const pl of familyRoster) {
              if (pl && pl.levelId === game.levelId) {
                pl.levelId = nextLevelId;
              }
            }
          }
          if (resetScoreboard) {
            const keepAway = game.awayName;
            const keepHome = game.homeName;
            const keepAwayCol = game.awayColor;
            const keepHomeCol = game.homeColor;
            game = createFreshGameState(nextLevelId);
            game.awayName = keepAway;
            game.homeName = keepHome;
            game.awayColor = keepAwayCol;
            game.homeColor = keepHomeCol;
          } else if (ageUpRoster) {
            game.levelId = nextLevelId;
          }
          if (!currentUser) {
            savedGames = [];
            try {
              localStorage.setItem('sideline_local_games_v1', '[]');
            } catch {
              // ignore
            }
          }
          saveLocalState();
          renderAll();
          showAlert(`Archived season vault & rolled over to ${targetYear}!`);
        },
      }
    );
  };
  $('btn-toolbox-season-rollover')?.addEventListener('click', openRollover);
  $('btn-games-open-rollover')?.addEventListener('click', openRollover);

  const openOffseason = () => {
    closeToolbox();
    openOffseasonProgressionModal(
      familyRoster,
      () => (typeof combineElapsedMs === 'number' && combineElapsedMs > 0 ? combineElapsedMs / 1000 : 0),
      openOverachieverModal
    );
  };
  $('btn-toolbox-offseason-log')?.addEventListener('click', openOffseason);
  $('btn-roster-open-progression')?.addEventListener('click', openOffseason);

  const openPractice = () => {
    closeToolbox();
    openPracticeScriptTimerModal(openOverachieverModal, {
      playAirhorn: () => playToneSequence('horn'),
    });
  };
  $('btn-toolbox-practice-horn')?.addEventListener('click', openPractice);
  $('btn-roster-open-practice')?.addEventListener('click', openPractice);

  const openVolunteers = () => {
    closeToolbox();
    openVolunteerDutySheetModal(game, openOverachieverModal, (msg) => showAlert(msg));
  };
  $('btn-toolbox-volunteer-sheet')?.addEventListener('click', openVolunteers);
  $('btn-games-open-volunteers')?.addEventListener('click', openVolunteers);
}

function initDreambeansBridge() {
  const closeToolbox = () => $('modal-toolbox')?.classList.add('hidden');
  const launchDreambeansModal = (preferLockerTab = false) => {
    closeToolbox();
    openDreambeansBridgeModal(game, savedGames, familyRoster, openOverachieverModal, {
      preferLockerTab,
      onNotify: (msg) => showAlert(msg),
      onScoutUpdated: () => renderOpponentScoutBanner(),
      onPinToGameTitle: (beanTitle) => {
        game.title = beanTitle;
        saveLocalState();
        renderAll();
        showAlert(`Pinned "${beanTitle}" to active game note!`);
      },
    });
  };

  $('btn-toolbox-dreambeans')?.addEventListener('click', () => launchDreambeansModal(false));
  $('btn-games-open-dreambeans')?.addEventListener('click', () => launchDreambeansModal(false));

  const incoming = ingestIncomingWebShareIfPresent();
  if (incoming.openedViaShortcut) {
    setTimeout(() => {
      launchDreambeansModal(true);
      if (incoming.capturedBean) {
        showAlert('Saved shared story into your Sideline Dreambeans Locker!');
      }
    }, 260);
  }
}

function initWave12FlagshipSuite() {
  const closeToolbox = () => $('modal-toolbox')?.classList.add('hidden');

  const openFilmRoom = () => {
    closeToolbox();
    openFilmRoomTelestratorModal(game, openOverachieverModal, {
      onNotify: (msg) => showAlert(msg),
    });
  };
  $('btn-ribbon-film-room')?.addEventListener('click', openFilmRoom);
  $('btn-roster-open-film-room')?.addEventListener('click', openFilmRoom);
  $('btn-toolbox-film-room')?.addEventListener('click', openFilmRoom);

  const openNgsSpray = () => {
    closeToolbox();
    openNextGenSprayAndRunGapModal(game, openOverachieverModal, {
      onNotify: (msg) => showAlert(msg),
    });
  };
  $('btn-roster-open-ngs-spray')?.addEventListener('click', openNgsSpray);
  $('btn-toolbox-ngs-spray')?.addEventListener('click', openNgsSpray);

  const openFourthBot = () => {
    closeToolbox();
    openDivisionFourthDownBotModal(game, openOverachieverModal);
  };
  $('btn-rules-open-4thbot')?.addEventListener('click', openFourthBot);
  $('btn-toolbox-4th-bot')?.addEventListener('click', openFourthBot);

  const openCasebook = () => {
    closeToolbox();
    openRefereeCasebookModal(game, openOverachieverModal);
  };
  $('btn-rules-open-casebook')?.addEventListener('click', openCasebook);
  $('btn-toolbox-ref-casebook')?.addEventListener('click', openCasebook);

  const openTourney = () => {
    closeToolbox();
    openTournamentDirectorModal(game, openOverachieverModal, {
      onNotify: (msg) => showAlert(msg),
      onLoadMatchupToScoreboard: ({ title, awayName, homeName, awayScore, homeScore }) => {
        $('modal-overachiever')?.classList.add('hidden');
        game.title = title;
        game.awayName = awayName || game.awayName;
        game.homeName = homeName || game.homeName;
        game.awayScore = Number(awayScore || 0);
        game.homeScore = Number(homeScore || 0);
        saveLocalState();
        renderAll();
        document.getElementById('tab-btn-scoreboard')?.click();
        showAlert(`Loaded tournament matchup: ${game.awayName} vs ${game.homeName}`);
      },
    });
  };
  $('btn-games-open-tourney')?.addEventListener('click', openTourney);
  $('btn-toolbox-tourney-dir')?.addEventListener('click', openTourney);

  const openCarAudio = () => {
    closeToolbox();
    openCarAudioDriveHomeModal(openOverachieverModal, {
      onNotify: (msg) => showAlert(msg),
    });
  };
  $('btn-live-open-car-audio')?.addEventListener('click', openCarAudio);
  $('btn-toolbox-car-audio')?.addEventListener('click', openCarAudio);

  setTimeout(() => {
    checkIncomingTournamentViewerUrl(openOverachieverModal, (msg) => showAlert(msg));
  }, 320);
}

function initWave13V5MajorSuite() {
  initV5CommandCenterFilter();
  const closeToolbox = () => $('modal-toolbox')?.classList.add('hidden');

  const openTwoMin = () => {
    closeToolbox();
    openTwoMinuteAndKneelCalculatorModal(game, openOverachieverModal);
  };
  $('btn-rules-open-2min')?.addEventListener('click', openTwoMin);
  $('btn-toolbox-2min-kneel')?.addEventListener('click', openTwoMin);

  const openSpecialTeams = () => {
    closeToolbox();
    openSpecialTeamsLabModal(game, openOverachieverModal, {
      onNotify: (msg) => showAlert(msg),
    });
  };
  $('btn-roster-open-special-teams')?.addEventListener('click', openSpecialTeams);
  $('btn-toolbox-special-teams')?.addEventListener('click', openSpecialTeams);

  const openCoverage = () => {
    closeToolbox();
    openDefensiveCoverageBoardModal(game, openOverachieverModal, {
      onNotify: (msg) => showAlert(msg),
      onScoutUpdated: () => renderOpponentScoutBanner(),
    });
  };
  $('btn-roster-open-coverage')?.addEventListener('click', openCoverage);
  $('btn-toolbox-coverage-board')?.addEventListener('click', openCoverage);

  const openPressBox = () => {
    closeToolbox();
    openPressBoxStatCrewModal(game, familyRoster, openOverachieverModal, {
      onNotify: (msg) => showAlert(msg),
    });
  };
  $('btn-games-open-pressbox')?.addEventListener('click', openPressBox);
  $('btn-toolbox-pressbox-crew')?.addEventListener('click', openPressBox);

  const openCallSheet = () => {
    closeToolbox();
    openCoordinatorCallSheetModal(game, familyRoster, openOverachieverModal, {
      onNotify: (msg) => showAlert(msg),
    });
  };
  $('btn-roster-open-callsheet')?.addEventListener('click', openCallSheet);
  $('btn-toolbox-call-sheet')?.addEventListener('click', openCallSheet);

  const openBowls = () => {
    closeToolbox();
    openPostseasonBowlCenterModal(openOverachieverModal);
  };
  $('btn-live-open-bowls')?.addEventListener('click', openBowls);
  $('btn-toolbox-bowl-center')?.addEventListener('click', openBowls);

  try {
    const params = new URLSearchParams(window.location.search);
    const pbCode = (params.get('pressbox') || '').trim().toUpperCase();
    if (/^[A-Z0-9]{4,10}$/.test(pbCode)) {
      localStorage.setItem(
        'sideline_v5_pressbox_cfg_v1',
        JSON.stringify({ roomCode: pbCode, spotterName: 'Parent Spotter', role: 'defense', side: 'home' })
      );
      setTimeout(() => openPressBox(), 360);
    }
  } catch {
    // ignore
  }
}

function initWave14V6MajorSuite() {
  const closeToolbox = () => $('modal-toolbox')?.classList.add('hidden');
  const notify = (msg) => showAlert(msg);

  initDeadZoneAutoFlush(notify);

  const handlers = {
    athlete_vault: () => {
      closeToolbox();
      openAthleteCareerVaultModal(game, savedGames, familyRoster, openOverachieverModal, { onNotify: notify });
    },
    video_bug: () => {
      closeToolbox();
      openLiveVideoScorebugStudioModal(game, openOverachieverModal, { onNotify: notify });
    },
    ref_sync: () => {
      closeToolbox();
      openRefereeCrewSyncModal(game, openOverachieverModal, { onNotify: notify });
    },
    league_portal: () => {
      closeToolbox();
      openLeagueCommissionerPortalModal(game, openOverachieverModal, { onNotify: notify });
    },
    halftime: () => {
      closeToolbox();
      openHalftimeAdjustmentModal(game, familyRoster, openOverachieverModal);
    },
    signal_flash: () => {
      closeToolbox();
      openSignalFlashEncoderModal(game, openOverachieverModal, { onNotify: notify });
    },
    tale_tape: () => {
      closeToolbox();
      openTaleOfTheTapeComparisonModal(game, savedGames, familyRoster, openOverachieverModal, { onNotify: notify });
    },
    concussion_heat: () => {
      closeToolbox();
      openConcussionAndHeatAdvisorModal(openOverachieverModal, { onNotify: notify });
    },
    ride_home: () => {
      closeToolbox();
      openRideHomePlayerSlipModal(game, familyRoster, openOverachieverModal, { onNotify: notify });
    },
    deadzone: () => {
      closeToolbox();
      openDeadZoneQueueModal(openOverachieverModal, notify);
    },
    call_sheet: () => {
      closeToolbox();
      openCoordinatorCallSheetModal(game, familyRoster, openOverachieverModal, { onNotify: notify });
    },
    fourth_bot: () => {
      closeToolbox();
      openDivisionFourthDownBotModal(game, openOverachieverModal);
    },
    casebook: () => {
      closeToolbox();
      openRefereeCasebookModal(game, openOverachieverModal);
    },
    two_min: () => {
      closeToolbox();
      openTwoMinuteAndKneelCalculatorModal(game, openOverachieverModal);
    },
    anim_playbook: () => {
      closeToolbox();
      openV7RouteTreePlaybookModal(game, openOverachieverModal, { onNotify: notify });
    },
    weigh_in: () => {
      closeToolbox();
      openPreGameWeighInInspectorModal(game, familyRoster, openOverachieverModal, { onNotify: notify });
    },
    drive_qbr: () => {
      closeToolbox();
      openDriveLedgerAndPasserRatingModal(game, openOverachieverModal, { onNotify: notify });
    },
    wrist_playcall: () => {
      closeToolbox();
      openSilentWristPlayCallerModal(game, openOverachieverModal, { onNotify: notify });
    },
    live_standings: () => {
      closeToolbox();
      openLiveStandingsCenterModal(openOverachieverModal);
    },
    voice_glove: () => {
      closeToolbox();
      openWinterGloveVoiceScorekeeperModal(game, openOverachieverModal, {
        onNotify: notify,
        onApplyVoiceAction: (act) => {
          if (!act || isSpectatorReadOnly) return;
          pushUndoSnapshot();
          const pIdx = Math.max(0, game.period - 1);
          ensurePeriodIndexExists(pIdx);
          if (act.kind === 'score') {
            if (act.side === 'away') {
              game.awayScore = Math.min(300, game.awayScore + act.points);
              game.awayPeriodScores[pIdx] = Math.min(150, (game.awayPeriodScores[pIdx] || 0) + act.points);
            } else {
              game.homeScore = Math.min(300, game.homeScore + act.points);
              game.homePeriodScores[pIdx] = Math.min(150, (game.homePeriodScores[pIdx] || 0) + act.points);
            }
            game.plays.unshift({
              id: `${Date.now()}_v7vc`,
              periodLabel: getPeriodShortLabel(game.period, game.totalPeriods),
              time: formatClock(game.clockSeconds),
              side: act.side,
              teamName: act.side === 'away' ? game.awayName : game.homeName,
              points: act.points,
              label: `🎙 ${act.label}`,
              player: act.playerTag || '',
              awayScore: game.awayScore,
              homeScore: game.homeScore,
            });
            playToneSequence('td');
          } else if (act.kind === 'timeout') {
            stopClock();
            if (act.side === 'away' && game.awayTimeouts > 0) game.awayTimeouts -= 1;
            if (act.side === 'home' && game.homeTimeouts > 0) game.homeTimeouts -= 1;
            playToneSequence('whistle');
          } else if (act.kind === 'clock') {
            if (act.running) startClock();
            else stopClock();
          } else if (act.kind === 'chains') {
            game.down = act.down || 1;
            game.yardsToGo = act.yardsToGo || 10;
            game.ballOn = act.ballOn || game.ballOn;
          } else if (act.kind === 'gain') {
            const dir = game.possession === 'away' ? 1 : -1;
            game.ballOn = Math.max(1, Math.min(game.fieldLength - 1, game.ballOn + dir * act.yards));
            game.yardsToGo = Math.max(1, game.yardsToGo - act.yards);
          }
          renderAll();
          scheduleCloudAutoSync();
        },
      });
    },
    gear_vault: () => {
      closeToolbox();
      openEquipmentInventoryVaultModal(familyRoster, openOverachieverModal, { onNotify: notify });
    },
    season_book: () => {
      closeToolbox();
      openOrgSeasonDashboardModal(game, savedGames, openOverachieverModal, { onNotify: notify });
    },
    ref_signals: () => {
      closeToolbox();
      openRefereeHandSignalDecoderModal(game, openOverachieverModal);
    },
    ironman: () => {
      closeToolbox();
      openTwoWayIronmanMatrixModal(game, familyRoster, openOverachieverModal, { onNotify: notify });
    },
    chain_clip: () => {
      closeToolbox();
      openChainGangClipHelperModal(game, openOverachieverModal, {
        onApplyChainSpot: (down, ytg, spot) => {
          if (isSpectatorReadOnly) return;
          pushUndoSnapshot();
          game.down = down;
          game.yardsToGo = ytg;
          game.ballOn = spot;
          saveLocalState();
          renderAll();
          scheduleCloudAutoSync();
          notify(`Applied Chain-Gang spot: ${down} & ${ytg} at ${spot}-yd line`);
        },
      });
    },
    hidden_yds: () => {
      closeToolbox();
      openHiddenYardageAndTurnoverModal(game, openOverachieverModal);
    },
    concession_shifts: () => {
      closeToolbox();
      openVolunteerConcessionShiftModal(game, openOverachieverModal, { onNotify: notify });
    },
    stadium_bell: () => {
      closeToolbox();
      openStadiumBellAndPaSoundboardModal(game, familyRoster, openOverachieverModal, { onNotify: notify });
    },
    lightning_delay: () => {
      closeToolbox();
      openLightningDelayTimerModal(game, openOverachieverModal, {
        onNotify: notify,
        onPauseGameClock: () => {
          stopClock();
          playToneSequence('horn');
          renderAll();
        },
      });
    },
    qb_stopwatch: () => {
      closeToolbox();
      openQbPocketStopwatchModal(game, openOverachieverModal);
    },
    coin_ceremony: () => {
      closeToolbox();
      openCoinTossCeremonyModal(game, openOverachieverModal, {
        onApplyCoinToss: ({ winnerSide, deferred, openingReceiver, defendGoal }) => {
          if (isSpectatorReadOnly) return;
          pushUndoSnapshot();
          game.coinTossWinner = winnerSide === 'home' ? 'home' : 'away';
          game.coinTossDeferred = Boolean(deferred);
          game.openingReceiver = openingReceiver === 'home' ? 'home' : 'away';
          if (game.period === 1 && game.plays.length === 0) {
            game.possession = game.openingReceiver;
          }
          playToneSequence('whistle');
          saveLocalState();
          renderAll();
          scheduleCloudAutoSync();
          const h1Team = game.openingReceiver === 'home' ? game.homeName : game.awayName;
          const h2Team = game.openingReceiver === 'home' ? game.awayName : game.homeName;
          notify(`Locked Coin Toss (${defendGoal}): 1H ${h1Team} • 2H ${h2Team}`);
        },
      });
    },
    def_blitz: () => {
      closeToolbox();
      openDefensiveBlitzDesignerModal(game, openOverachieverModal, { onNotify: notify });
    },
    helmet_decals: () => {
      closeToolbox();
      openHelmetStickerTrackerModal(familyRoster, openOverachieverModal, { onNotify: notify });
    },
    tiebreaker_cap: () => {
      closeToolbox();
      openOrgTiebreakerCalculatorModal(savedGames, openOverachieverModal);
    },
    potluck_board: () => {
      closeToolbox();
      openTailgatePotluckBoardModal(game, openOverachieverModal, { onNotify: notify });
    },
    mercy_clock: () => {
      closeToolbox();
      openMercyAndRunningClockModal(game, openOverachieverModal, { onNotify: notify });
    },
    aed_card: () => {
      closeToolbox();
      openStadiumAedEmergencyCardModal(game, openOverachieverModal, { onNotify: notify });
    },
    runoff_advisor: () => {
      closeToolbox();
      openEndOfHalfRunoffAdvisorModal(game, openOverachieverModal, {
        onApplyTenSecRunoff: () => {
          if (isSpectatorReadOnly) return;
          pushUndoSnapshot();
          game.clockSeconds = Math.max(0, Number(game.clockSeconds || 0) - 10);
          playToneSequence('whistle');
          saveLocalState();
          renderAll();
          scheduleCloudAutoSync();
          notify(`Applied -10s clock runoff (${formatClock(game.clockSeconds)} remaining)`);
        },
      });
    },
    road_trip: () => {
      closeToolbox();
      openRoadTripLogisticsModal(game, openOverachieverModal, { onNotify: notify });
    },
    multi_kid: () => {
      closeToolbox();
      openMultiKidFamilySwitcherModal(game, openOverachieverModal, {
        onSwitchToAthletePreset: (preset) => {
          if (isSpectatorReadOnly || !preset) return;
          pushUndoSnapshot();
          const lvl = getLevelById(preset.levelId);
          game.levelId = lvl.id;
          game.totalPeriods = lvl.periods;
          game.periodMinutes = lvl.minutesPerPeriod;
          game.fieldLength = lvl.fieldLength;
          if (game.plays.length === 0) {
            game.clockSeconds = lvl.minutesPerPeriod * 60;
            game.awayTimeouts = lvl.timeoutsPerHalf;
            game.homeTimeouts = lvl.timeoutsPerHalf;
          }
          game.homeName = preset.teamName;
          game.homeColor = preset.teamColor || game.homeColor;
          game.title = `${preset.athleteName}'s Game — ${lvl.shortName}`;
          saveLocalState();
          renderAll();
          scheduleCloudAutoSync();
          $('modal-overachiever')?.classList.add('hidden');
          notify(`Switched scoreboard to ${preset.athleteName} (${preset.teamName} • ${lvl.shortName})`);
        },
      });
    },
    pregame_warmup: () => {
      closeToolbox();
      openPreGameWarmupCountdownModal(openOverachieverModal, {
        onPlayHorn: () => playToneSequence('horn'),
      });
    },
    pregame_cert: () => {
      closeToolbox();
      openPreGameCertificationModal(game, openOverachieverModal, { onNotify: notify });
    },
    oline_trench: () => {
      closeToolbox();
      openOLineTrenchWarfareModal(game, familyRoster, openOverachieverModal, { onNotify: notify });
    },
    kicker_hashmap: () => {
      closeToolbox();
      openKickerHashRangeMapModal(game, openOverachieverModal);
    },
    db_nofly: () => {
      closeToolbox();
      openDbNoFlyZoneModal(familyRoster, openOverachieverModal);
    },
    dline_pressure: () => {
      closeToolbox();
      openDLinePressureTrackerModal(openOverachieverModal);
    },
    return_lanes: () => {
      closeToolbox();
      openSpecialTeamsLaneChartModal(openOverachieverModal);
    },
    receiver_yac: () => {
      closeToolbox();
      openReceiverHandsAndYacModal(familyRoster, openOverachieverModal);
    },
    unit_mvp: () => {
      closeToolbox();
      openPositionGroupMvpStudioModal(game, openOverachieverModal, { onNotify: notify });
    },
    practice_attendance: () => {
      closeToolbox();
      openPracticeAttendanceModal(game, familyRoster, openOverachieverModal, { onNotify: notify });
    },
    medical_rtp: () => {
      closeToolbox();
      openReturnToPlayMedicalTrackerModal(familyRoster, openOverachieverModal, { onNotify: notify });
    },
    parent_carpool: () => {
      closeToolbox();
      openParentCarpoolCoordinatorModal(game, openOverachieverModal, { onNotify: notify });
    },
    jersey_wash_log: () => {
      closeToolbox();
      openJerseyAndEquipmentWashLogModal(familyRoster, openOverachieverModal);
    },
    friday_bulletin: () => {
      closeToolbox();
      openFridayParentBulletinModal(game, openOverachieverModal, { onNotify: notify });
    },
    booster_budget: () => {
      closeToolbox();
      openBoosterBudgetLedgerModal(game, openOverachieverModal);
    },
    sub_buzzer: () => {
      closeToolbox();
      openWristSubRotationBuzzerModal(openOverachieverModal, {
        onNotify: notify,
        onPlayHorn: () => playToneSequence('horn'),
      });
    },
    giant_downbox: () => {
      closeToolbox();
      openGiantDownBoxModeModal(game, openOverachieverModal, {
        onApplyState: () => {
          saveLocalState();
          renderAll();
          scheduleCloudAutoSync();
        },
      });
    },
    penalty_spot_calc: () => {
      closeToolbox();
      openCrownPenaltySpotCalculatorModal(game, openOverachieverModal, {
        onNotify: notify,
        onApplyState: () => {
          saveLocalState();
          renderAll();
          scheduleCloudAutoSync();
        },
      });
    },
    timeout_huddle: () => {
      closeToolbox();
      openWristTimeoutHuddleCountdownModal(game, openOverachieverModal, {
        onNotify: notify,
        onPlayHorn: () => playToneSequence('horn'),
        onApplyState: () => {
          saveLocalState();
          renderAll();
          scheduleCloudAutoSync();
        },
      });
    },
    fav_team_haptics: () => {
      closeToolbox();
      openWatchFavoriteTeamHapticsModal(openOverachieverModal, { onNotify: notify });
    },
    glove_rush_pass: () => {
      closeToolbox();
      openGloveTapRushPassCounterModal(game, openOverachieverModal);
    },
    marathon_battery: () => {
      closeToolbox();
      openMarathonTurfBatterySaverModal(openOverachieverModal, { onNotify: notify });
    },
    mpr_autosub: () => {
      closeToolbox();
      openLiveMprAutoSubSuggestorModal(game, familyRoster, openOverachieverModal, { onNotify: notify });
    },
    bayfl_tweener: () => {
      closeToolbox();
      openBayflTweenerMonitorModal(game, familyRoster, openOverachieverModal, { onNotify: notify });
    },
    dob_verifier: () => {
      closeToolbox();
      openDobEligibilityVerifierModal(openOverachieverModal, { onNotify: notify });
    },
    striper_guard: () => {
      closeToolbox();
      openStriperBallCarrierGuardModal(game, familyRoster, openOverachieverModal, { onNotify: notify });
    },
    protest_card: () => {
      closeToolbox();
      openOfficialProtestBookmarkModal(game, openOverachieverModal, { onNotify: notify });
    },
    roster_exchange: () => {
      closeToolbox();
      openCertifiedRosterExchangeModal(game, familyRoster, openOverachieverModal, { onNotify: notify });
    },
    rz_thriller: () => {
      closeToolbox();
      openRedZoneAndThrillerCenterModal(openOverachieverModal, {
        onNotify: notify,
        onDvrChanged: () => renderAll(),
        onLoadMatchup: (match, mirrorLive) => {
          loadEspnMatchupIntoScorekeeper(match, mirrorLive);
        },
      });
    },
    live_boxscore: () => {
      closeToolbox();
      openLiveBoxScoreDrawerModal(null, null, openOverachieverModal, {
        onNotify: notify,
        onDvrChanged: () => renderAll(),
        onLoadMatchup: (match, mirrorLive) => {
          loadEspnMatchupIntoScorekeeper(match, mirrorLive);
        },
      });
    },
    ncaa_confs: () => {
      closeToolbox();
      openNcaaConferenceScoreboardModal(openOverachieverModal, {
        onNotify: notify,
        onDvrChanged: () => renderAll(),
        onLoadMatchup: (match, mirrorLive) => {
          loadEspnMatchupIntoScorekeeper(match, mirrorLive);
        },
      });
    },
    nfl_clinch: () => {
      closeToolbox();
      openNflClinchingTrackerModal(openOverachieverModal);
    },
    matchup_preview: () => {
      closeToolbox();
      openHeadToHeadMatchupPreviewModal(openOverachieverModal, {
        onNotify: notify,
        onDvrChanged: () => renderAll(),
        onLoadMatchup: (match, mirrorLive) => {
          loadEspnMatchupIntoScorekeeper(match, mirrorLive);
        },
      });
    },
    dvr_shield: () => {
      closeToolbox();
      openDvrSpoilerShieldModal(openOverachieverModal, {
        onNotify: notify,
        onDvrChanged: () => renderAll(),
      });
    },
    load_live_sk: () => {
      closeToolbox();
      openLoadLiveMatchupToScorekeeperModal(openOverachieverModal, {
        onNotify: notify,
        onLoadMatchup: (match, mirrorLive) => {
          loadEspnMatchupIntoScorekeeper(match, mirrorLive);
        },
      });
    },
    opening_12: () => {
      closeToolbox();
      openScriptedOpening12Modal(game, openOverachieverModal, { onNotify: notify });
    },
    six_box_matrix: () => {
      closeToolbox();
      openSituational6BoxMatrixModal(game, openOverachieverModal, { onNotify: notify });
    },
    rpo_trainer: () => {
      closeToolbox();
      openRpoReadOptionTrainerModal(openOverachieverModal);
    },
    pass_slide: () => {
      closeToolbox();
      openPassProtectionSlideBoardModal(openOverachieverModal);
    },
    motion_timing: () => {
      closeToolbox();
      openMotionShiftChoreographerModal(game, openOverachieverModal);
    },
    two_pt_chart: () => {
      closeToolbox();
      openDynamicTwoPointChartModal(game, openOverachieverModal);
    },
    self_scout: () => {
      closeToolbox();
      openSelfScoutEfficiencyGradeModal(game, openOverachieverModal);
    },
    gopro_bookmark: () => {
      closeToolbox();
      openHighlightBookmarkModal(game, familyRoster, openOverachieverModal, { onNotify: notify });
    },
    banquet_program: () => {
      closeToolbox();
      openSeasonBanquetProgramModal(game, familyRoster, savedGames, openOverachieverModal, { onNotify: notify });
    },
    senior_poster: () => {
      closeToolbox();
      openSeniorNightTributePosterModal(game, familyRoster, openOverachieverModal, { onNotify: notify });
    },
    recruit_shotlist: () => {
      closeToolbox();
      openRecruitingCutupShotListModal(game, familyRoster, openOverachieverModal, { onNotify: notify });
    },
    coach_memo: () => {
      closeToolbox();
      openPostgameCoachMemoLockerModal(game, openOverachieverModal, { onNotify: notify });
    },
    milestone_trophies: () => {
      closeToolbox();
      openSeasonMilestoneTrophyCaseModal(game, savedGames, openOverachieverModal);
    },
    enf_spot_all: () => {
      closeToolbox();
      openAllInOneEnforcementSpotModal(game, openOverachieverModal, {
        onNotify: notify,
        onApplyEnforcement: (nextSpot, nextDown, nextToGo) => {
          game.ballOn = nextSpot;
          game.down = nextDown;
          game.yardsToGo = nextToGo;
          saveLocalState();
          renderAll();
          scheduleCloudAutoSync();
        },
      });
    },
    crew_mechanics: () => {
      closeToolbox();
      openCrewMechanicsDiagramModal(game, openOverachieverModal);
    },
    dual_foul: () => {
      closeToolbox();
      openDualFoulOffsettingResolverModal(game, openOverachieverModal);
    },
    uns_log: () => {
      closeToolbox();
      openSidelineWarningAndUnsLogModal(game, openOverachieverModal, { onNotify: notify });
    },
    ot_wizard: () => {
      closeToolbox();
      openOvertimeShootoutWizardModal(game, openOverachieverModal, {
        onNotify: notify,
        onSpotOvertime: (spot, otNum, toGo) => {
          game.ballOn = spot;
          game.down = 1;
          game.yardsToGo = toGo;
          game.period = Math.max(Number(game.totalPeriods || 4) + 1, Number(game.totalPeriods || 4) + otNum);
          saveLocalState();
          renderAll();
          scheduleCloudAutoSync();
        },
      });
    },
    whitehat_report: () => {
      closeToolbox();
      openPostgameOfficialReportModal(game, openOverachieverModal, { onNotify: notify });
    },
    seven_v_seven: () => {
      closeToolbox();
      open7v7TournamentEngineModal(game, openOverachieverModal, {
        onNotify: notify,
        onPlayHorn: () => playToneSequence('horn'),
        onAwardPoints: (side, pts, label) => {
          recordPlay({ side, points: pts, label, isTD: pts >= 6 });
        },
      });
    },
    flag_rusher: () => {
      closeToolbox();
      openFlagBeltAndRusherClockModal(game, openOverachieverModal, {
        onNotify: notify,
        onPlayHorn: () => playToneSequence('horn'),
      });
    },
    heat_acclim: () => {
      closeToolbox();
      openHeatAcclimatizationTrackerModal(familyRoster, openOverachieverModal);
    },
    drill_library: () => {
      closeToolbox();
      openPositionDrillLibraryModal(openOverachieverModal);
    },
    weight_prs: () => {
      closeToolbox();
      openWeightRoomAndSpeedPrModal(familyRoster, openOverachieverModal, { onNotify: notify });
    },
    tryout_eval: () => {
      closeToolbox();
      openTryoutEvaluationScorecardModal(openOverachieverModal, { onNotify: notify });
    },
    top8_pins: () => {
      closeToolbox();
      openTop8FavoritesCustomizerModal(openOverachieverModal, { onNotify: notify });
    },
    swipe_spotter: () => {
      closeToolbox();
      openWave28SwipeSpotter();
    },
    drive_spotter: () => {
      closeToolbox();
      openWave28DriveSpotter();
    },
    qtr_transition: () => {
      closeToolbox();
      openWave28TransitionChecklist();
    },
    fastbreak_cfg: () => {
      closeToolbox();
      openWave28ShortcutsCustomizer();
    },
    dc_formations: () => {
      closeToolbox();
      openOpponentFormationTaggerModal(game, openOverachieverModal, { onNotify: notify });
    },
    dc_6box: () => {
      closeToolbox();
      openDc6BoxCallMatrixModal(game, openOverachieverModal, { onNotify: notify });
    },
    dc_runfit: () => {
      closeToolbox();
      openRunFitGapDiagrammerModal(game, openOverachieverModal);
    },
    dc_disguise: () => {
      closeToolbox();
      openCoverageDisguiseAnimatorModal(openOverachieverModal);
    },
    dc_leaks: () => {
      closeToolbox();
      openExplosiveLeakTrackerModal(game, openOverachieverModal, { onNotify: notify });
    },
    dc_3rddown: () => {
      closeToolbox();
      openThirdDownStopGradeModal(game, openOverachieverModal);
    },
    st_stopwatch: () => {
      closeToolbox();
      openSnapHoldKickStopwatchModal(openOverachieverModal, { onNotify: notify });
    },
    st_fgwind: () => {
      closeToolbox();
      openWindAndHashFgAdvisorModal(game, openOverachieverModal);
    },
    st_returns: () => {
      closeToolbox();
      openReturnSchemeCanvasModal(openOverachieverModal);
    },
    st_walkoff: () => {
      closeToolbox();
      openYouthSpecialTeamsWalkOffModal(game, openOverachieverModal, {
        onApplyWalkOff: (nextSide, newBallOn, playLabel) => {
          pushUndoSnapshot();
          const lvl = getLevelById(game.levelId);
          game.possession = nextSide;
          scoringTargetSide = nextSide;
          game.ballOn = Math.min(game.fieldLength - 1, Math.max(1, newBallOn));
          game.down = 1;
          game.yardsToGo = computeDefaultYardsToGo(lvl, game.ballOn, nextSide);
          resetPlayClockToDefault(lvl);
          recordPlay({ side: nextSide, points: 0, label: playLabel, isTD: false });
          closeOverachieverModal();
          saveLocalState();
          renderAll();
          scheduleCloudAutoSync();
        },
      });
    },
    st_puntledger: () => {
      closeToolbox();
      openNetPuntFieldPosLedgerModal(game, openOverachieverModal, { onNotify: notify });
    },
    st_onside: () => {
      closeToolbox();
      openOnsideHandsChecklistModal(openOverachieverModal);
    },
    v10_mesh: () => {
      closeToolbox();
      openV10MultiDeviceMeshModal(game, familyRoster, openOverachieverModal, {
        onNotify: notify,
        isClockRunning: () => Boolean(clockInterval),
        onPullRemoteGame: (remoteState) => {
          if (!remoteState || typeof remoteState !== 'object') return;
          const keepCloudId = game.cloudId;
          game = { ...game, ...remoteState, cloudId: keepCloudId };
          saveLocalState();
          renderAll();
        },
        onMergeMprSnaps: (mprMap) => {
          if (!mprMap || typeof mprMap !== 'object') return;
          if (!game.playerSnaps || typeof game.playerSnaps !== 'object') game.playerSnaps = {};
          let changed = false;
          for (const [k, v] of Object.entries(mprMap)) {
            const num = Number(v || 0);
            if (num > Number(game.playerSnaps[k] || 0)) {
              game.playerSnaps[k] = num;
              changed = true;
            }
          }
          if (changed) {
            saveLocalState();
            renderAll();
          }
        },
      });
    },
    v10_ticker: () => {
      closeToolbox();
      const cfg = getV10MeshConfig();
      if (cfg.tickerId) {
        openV10ReadOnlyFamilyTickerModal(cfg.tickerId, openOverachieverModal, { onNotify: notify });
      } else {
        handlers.v10_mesh();
      }
    },
    v10_profile_sync: () => {
      closeToolbox();
      openV10ProfileAndFavoritesSyncModal(game, openOverachieverModal, {
        onNotify: notify,
        onApplySyncedProfile: (prof) => {
          if (prof.levelId && prof.levelId !== game.levelId) {
            switchFootballLevel(prof.levelId);
          }
          if (prof.awayName) game.awayName = prof.awayName;
          if (prof.homeName) game.homeName = prof.homeName;
          if (prof.awayColor) game.awayColor = prof.awayColor;
          if (prof.homeColor) game.homeColor = prof.homeColor;
          renderTop8FavoritesBar(openOverachieverModal, { onNotify: notify });
          saveLocalState();
          renderAll();
        },
      });
    },
    v10_timeline: () => {
      closeToolbox();
      openV10TimelineScrubberModal(game, openOverachieverModal, {
        onNotify: notify,
        onRestoreGameSnapshot: (restoredState) => {
          if (!restoredState) return;
          const keepCloudId = game.cloudId;
          game = { ...restoredState, cloudId: keepCloudId };
          saveLocalState();
          renderAll();
          scheduleCloudAutoSync();
        },
      });
    },
    v10_archive: () => {
      closeToolbox();
      openV10PortableArchiveModal(game, savedGames, familyRoster, openOverachieverModal, {
        onNotify: notify,
        onApplyArchiveRestore: (bundle) => {
          if (bundle.activeGame && typeof bundle.activeGame === 'object') {
            const keepCloudId = game.cloudId;
            game = { ...game, ...bundle.activeGame, cloudId: keepCloudId };
          }
          if (Array.isArray(bundle.savedGames)) {
            savedGames = bundle.savedGames;
          }
          if (Array.isArray(bundle.familyRoster)) {
            familyRoster = bundle.familyRoster;
          }
          renderTop8FavoritesBar(openOverachieverModal, { onNotify: notify });
          saveLocalState();
          renderAll();
          notify('Restored V10 Portable Season Archive cleanly!');
        },
      });
    },
  };

  function loadEspnMatchupIntoScorekeeper(match, mirrorLive) {
    if (!match) return;
    if (mirrorLive) {
      attachLiveEspnWebGame(match);
    } else {
      stopClock();
      stopPlayClock();
      const targetLvl = match.ruleLevelId || (match.league === 'nfl' ? 'pro_nfl' : 'college');
      if (game.levelId !== targetLvl) {
        switchFootballLevel(targetLvl);
      }
      game.title = `${match.awayName} @ ${match.homeName}`;
      game.awayName = match.awayName || 'Away';
      game.homeName = match.homeName || 'Home';
      if (match.awayColorHex) game.awayColor = match.awayColorHex;
      if (match.homeColorHex) game.homeColor = match.homeColorHex;
      if (match.awayLogo) game.awayLogoUrl = match.awayLogo;
      if (match.homeLogo) game.homeLogoUrl = match.homeLogo;
      game.awayScore = 0;
      game.homeScore = 0;
      game.period = 1;
      game.status = 'live';
      saveLocalState();
      renderAll();
      scheduleCloudAutoSync();
      notify(`Loaded ${game.awayName} @ ${game.homeName} at 0–0 Kickoff`);
    }
    $('modal-overachiever')?.classList.add('hidden');
    switchActiveView('scoreboard');
  }

  renderV6PersonaQuickDock(handlers);

  $('btn-toolbox-athlete-vault')?.addEventListener('click', handlers.athlete_vault);
  $('btn-toolbox-video-scorebug')?.addEventListener('click', handlers.video_bug);
  $('btn-toolbox-ref-crew-sync')?.addEventListener('click', handlers.ref_sync);
  $('btn-toolbox-league-portal')?.addEventListener('click', handlers.league_portal);
  $('btn-toolbox-halftime-brief')?.addEventListener('click', handlers.halftime);
  $('btn-toolbox-signal-flash')?.addEventListener('click', handlers.signal_flash);
  $('btn-toolbox-tale-tape')?.addEventListener('click', handlers.tale_tape);
  $('btn-toolbox-cdc-heat')?.addEventListener('click', handlers.concussion_heat);
  $('btn-toolbox-ride-home')?.addEventListener('click', handlers.ride_home);
  $('btn-toolbox-deadzone-queue')?.addEventListener('click', handlers.deadzone);

  $('btn-toolbox-anim-playbook')?.addEventListener('click', handlers.anim_playbook);
  $('btn-toolbox-weighin')?.addEventListener('click', handlers.weigh_in);
  $('btn-toolbox-drive-qbr')?.addEventListener('click', handlers.drive_qbr);
  $('btn-toolbox-wrist-playcall')?.addEventListener('click', handlers.wrist_playcall);
  $('btn-toolbox-live-standings')?.addEventListener('click', handlers.live_standings);
  $('btn-toolbox-voice-glove')?.addEventListener('click', handlers.voice_glove);
  $('btn-toolbox-helmet-vault')?.addEventListener('click', handlers.gear_vault);

  $('btn-toolbox-season-book')?.addEventListener('click', handlers.season_book);
  $('btn-toolbox-ref-signals')?.addEventListener('click', handlers.ref_signals);
  $('btn-toolbox-ironman-matrix')?.addEventListener('click', handlers.ironman);
  $('btn-toolbox-chain-clip')?.addEventListener('click', handlers.chain_clip);
  $('btn-toolbox-hidden-yds')?.addEventListener('click', handlers.hidden_yds);
  $('btn-toolbox-concession-shifts')?.addEventListener('click', handlers.concession_shifts);
  $('btn-toolbox-stadium-bell')?.addEventListener('click', handlers.stadium_bell);

  $('btn-toolbox-lightning-delay')?.addEventListener('click', handlers.lightning_delay);
  $('btn-toolbox-qb-stopwatch')?.addEventListener('click', handlers.qb_stopwatch);
  $('btn-toolbox-coin-ceremony')?.addEventListener('click', handlers.coin_ceremony);
  $('btn-toolbox-def-blitz')?.addEventListener('click', handlers.def_blitz);
  $('btn-toolbox-helmet-decals')?.addEventListener('click', handlers.helmet_decals);
  $('btn-toolbox-tiebreaker-cap')?.addEventListener('click', handlers.tiebreaker_cap);
  $('btn-toolbox-potluck-board')?.addEventListener('click', handlers.potluck_board);

  $('btn-toolbox-mercy-clock')?.addEventListener('click', handlers.mercy_clock);
  $('btn-toolbox-aed-card')?.addEventListener('click', handlers.aed_card);
  $('btn-toolbox-runoff-advisor')?.addEventListener('click', handlers.runoff_advisor);
  $('btn-toolbox-road-trip')?.addEventListener('click', handlers.road_trip);
  $('btn-toolbox-multi-kid')?.addEventListener('click', handlers.multi_kid);
  $('btn-toolbox-pregame-warmup')?.addEventListener('click', handlers.pregame_warmup);
  $('btn-toolbox-pregame-cert')?.addEventListener('click', handlers.pregame_cert);

  $('btn-toolbox-oline-trench')?.addEventListener('click', handlers.oline_trench);
  $('btn-toolbox-kicker-hashmap')?.addEventListener('click', handlers.kicker_hashmap);
  $('btn-toolbox-db-nofly')?.addEventListener('click', handlers.db_nofly);
  $('btn-toolbox-dline-pressure')?.addEventListener('click', handlers.dline_pressure);
  $('btn-toolbox-return-lanes')?.addEventListener('click', handlers.return_lanes);
  $('btn-toolbox-receiver-yac')?.addEventListener('click', handlers.receiver_yac);
  $('btn-toolbox-unit-mvp')?.addEventListener('click', handlers.unit_mvp);

  $('btn-toolbox-practice-attendance')?.addEventListener('click', handlers.practice_attendance);
  $('btn-toolbox-medical-rtp')?.addEventListener('click', handlers.medical_rtp);
  $('btn-toolbox-parent-carpool')?.addEventListener('click', handlers.parent_carpool);
  $('btn-toolbox-jersey-wash')?.addEventListener('click', handlers.jersey_wash_log);
  $('btn-toolbox-friday-bulletin')?.addEventListener('click', handlers.friday_bulletin);
  $('btn-toolbox-booster-budget')?.addEventListener('click', handlers.booster_budget);

  $('btn-toolbox-giant-downbox')?.addEventListener('click', handlers.giant_downbox);
  $('btn-toolbox-sub-buzzer')?.addEventListener('click', handlers.sub_buzzer);
  $('btn-toolbox-penalty-spot-calc')?.addEventListener('click', handlers.penalty_spot_calc);
  $('btn-toolbox-timeout-huddle')?.addEventListener('click', handlers.timeout_huddle);
  $('btn-toolbox-fav-haptics')?.addEventListener('click', handlers.fav_team_haptics);
  $('btn-toolbox-glove-rushpass')?.addEventListener('click', handlers.glove_rush_pass);
  $('btn-toolbox-marathon-battery')?.addEventListener('click', handlers.marathon_battery);

  $('btn-toolbox-mpr-autosub')?.addEventListener('click', handlers.mpr_autosub);
  $('btn-toolbox-bayfl-tweener')?.addEventListener('click', handlers.bayfl_tweener);
  $('btn-toolbox-dob-verifier')?.addEventListener('click', handlers.dob_verifier);
  $('btn-toolbox-striper-guard')?.addEventListener('click', handlers.striper_guard);
  $('btn-toolbox-protest-card')?.addEventListener('click', handlers.protest_card);
  $('btn-toolbox-roster-exchange')?.addEventListener('click', handlers.roster_exchange);

  $('btn-toolbox-rz-thriller')?.addEventListener('click', handlers.rz_thriller);
  $('btn-toolbox-live-boxscore')?.addEventListener('click', handlers.live_boxscore);
  $('btn-toolbox-ncaa-confs')?.addEventListener('click', handlers.ncaa_confs);
  $('btn-toolbox-nfl-clinch')?.addEventListener('click', handlers.nfl_clinch);
  $('btn-toolbox-matchup-preview')?.addEventListener('click', handlers.matchup_preview);
  $('btn-toolbox-dvr-shield')?.addEventListener('click', handlers.dvr_shield);
  $('btn-toolbox-load-live-sk')?.addEventListener('click', handlers.load_live_sk);

  $('btn-toolbox-opening-12')?.addEventListener('click', handlers.opening_12);
  $('btn-toolbox-6box-matrix')?.addEventListener('click', handlers.six_box_matrix);
  $('btn-toolbox-rpo-trainer')?.addEventListener('click', handlers.rpo_trainer);
  $('btn-toolbox-pass-slide')?.addEventListener('click', handlers.pass_slide);
  $('btn-toolbox-motion-timing')?.addEventListener('click', handlers.motion_timing);
  $('btn-toolbox-2pt-chart')?.addEventListener('click', handlers.two_pt_chart);
  $('btn-toolbox-self-scout')?.addEventListener('click', handlers.self_scout);

  $('btn-toolbox-gopro-bookmark')?.addEventListener('click', handlers.gopro_bookmark);
  $('btn-toolbox-banquet-program')?.addEventListener('click', handlers.banquet_program);
  $('btn-toolbox-senior-poster')?.addEventListener('click', handlers.senior_poster);
  $('btn-toolbox-recruit-shotlist')?.addEventListener('click', handlers.recruit_shotlist);
  $('btn-toolbox-coach-memo')?.addEventListener('click', handlers.coach_memo);
  $('btn-toolbox-milestone-trophies')?.addEventListener('click', handlers.milestone_trophies);

  $('btn-toolbox-enf-spot-all')?.addEventListener('click', handlers.enf_spot_all);
  $('btn-toolbox-crew-mechanics')?.addEventListener('click', handlers.crew_mechanics);
  $('btn-toolbox-dual-foul')?.addEventListener('click', handlers.dual_foul);
  $('btn-toolbox-uns-log')?.addEventListener('click', handlers.uns_log);
  $('btn-toolbox-ot-wizard')?.addEventListener('click', handlers.ot_wizard);
  $('btn-toolbox-whitehat-report')?.addEventListener('click', handlers.whitehat_report);

  $('btn-toolbox-7v7-engine')?.addEventListener('click', handlers.seven_v_seven);
  $('btn-toolbox-flag-rusher')?.addEventListener('click', handlers.flag_rusher);
  $('btn-toolbox-heat-acclim')?.addEventListener('click', handlers.heat_acclim);
  $('btn-toolbox-drill-library')?.addEventListener('click', handlers.drill_library);
  $('btn-toolbox-weight-prs')?.addEventListener('click', handlers.weight_prs);
  $('btn-toolbox-tryout-eval')?.addEventListener('click', handlers.tryout_eval);
  $('btn-toolbox-top8-pins')?.addEventListener('click', handlers.top8_pins);

  $('btn-toolbox-swipe-spotter')?.addEventListener('click', handlers.swipe_spotter);
  $('btn-toolbox-drive-spotter')?.addEventListener('click', handlers.drive_spotter);
  $('btn-toolbox-qtr-transition')?.addEventListener('click', handlers.qtr_transition);
  $('btn-toolbox-fastbreak-cfg')?.addEventListener('click', handlers.fastbreak_cfg);

  $('btn-toolbox-dc-formations')?.addEventListener('click', handlers.dc_formations);
  $('btn-toolbox-dc-6box')?.addEventListener('click', handlers.dc_6box);
  $('btn-toolbox-dc-runfit')?.addEventListener('click', handlers.dc_runfit);
  $('btn-toolbox-dc-disguise')?.addEventListener('click', handlers.dc_disguise);
  $('btn-toolbox-dc-leaks')?.addEventListener('click', handlers.dc_leaks);
  $('btn-toolbox-dc-3rddown')?.addEventListener('click', handlers.dc_3rddown);

  $('btn-toolbox-st-stopwatch')?.addEventListener('click', handlers.st_stopwatch);
  $('btn-toolbox-st-fgwind')?.addEventListener('click', handlers.st_fgwind);
  $('btn-toolbox-st-returns')?.addEventListener('click', handlers.st_returns);
  $('btn-toolbox-st-walkoff')?.addEventListener('click', handlers.st_walkoff);
  $('btn-toolbox-st-puntledger')?.addEventListener('click', handlers.st_puntledger);
  $('btn-toolbox-st-onside')?.addEventListener('click', handlers.st_onside);

  $('btn-toolbox-v10-mesh')?.addEventListener('click', handlers.v10_mesh);
  $('btn-toolbox-v10-ticker')?.addEventListener('click', handlers.v10_ticker);
  $('btn-toolbox-v10-profile-sync')?.addEventListener('click', handlers.v10_profile_sync);
  $('btn-toolbox-v10-timeline')?.addEventListener('click', handlers.v10_timeline);
  $('btn-toolbox-v10-archive')?.addEventListener('click', handlers.v10_archive);

  // V10 Global Studio Search Button + Cmd+K / Ctrl+K Spotlight Shortcut
  const launchGlobalStudioSearch = () => {
    $('modal-toolbox')?.classList.remove('hidden');
    setTimeout(() => {
      const inp = $('inp-v5-toolbox-search');
      if (inp) {
        inp.focus();
        inp.select();
      }
    }, 60);
  };
  $('btn-global-studio-search')?.addEventListener('click', launchGlobalStudioSearch);
  document.addEventListener('keydown', (ev) => {
    if ((ev.metaKey || ev.ctrlKey) && String(ev.key).toLowerCase() === 'k') {
      ev.preventDefault();
      launchGlobalStudioSearch();
    }
  });

  // V10 Adaptive Split-Pane Cockpit Toggle
  const syncSplitBtnUi = () => {
    const on = applyV10SplitCockpitAttribute();
    const b = $('btn-v10-split-toggle');
    if (b) {
      b.classList.toggle('is-active', on);
      b.setAttribute('aria-pressed', on ? 'true' : 'false');
    }
  };
  syncSplitBtnUi();
  $('btn-v10-split-toggle')?.addEventListener('click', () => {
    toggleV10SplitCockpitMode(notify);
    syncSplitBtnUi();
  });

  startV10BackgroundMeshLoop(
    () => game,
    () => Boolean(clockInterval),
    (mprMap) => {
      if (!mprMap || typeof mprMap !== 'object') return;
      if (!game.playerSnaps || typeof game.playerSnaps !== 'object') game.playerSnaps = {};
      let changed = false;
      for (const [k, v] of Object.entries(mprMap)) {
        const num = Number(v || 0);
        if (num > Number(game.playerSnaps[k] || 0)) {
          game.playerSnaps[k] = num;
          changed = true;
        }
      }
      if (changed) {
        saveLocalState();
        renderAll();
      }
    }
  );

  const wave32To34Ctx = {
    openModal: openOverachieverModal,
    getGame: () => game,
    getRoster: () => familyRoster,
    showToast: notify,
  };
  initWave32YouthAthleteDevSuite(wave32To34Ctx);
  initWave33QbAndWrPassingLabSuite(wave32To34Ctx);
  initWave34OlineAndRbTeLabSuite(wave32To34Ctx);

  renderTop8FavoritesBar(openOverachieverModal, { onNotify: notify });

  setTimeout(() => {
    checkIncomingV6ShareUrls(openOverachieverModal, notify);
    checkIncomingV10TickerUrl(openOverachieverModal, { onNotify: notify });
  }, 420);
}

initEventListeners();
initAutomationAndLiveSync();
initOverachieverSuite();
initWave2OverachieverSuite();
initWave4ProSuite();
initWave5BroadcastSuite();
initWave6ProSuite();
initWave7GoToFootballHub();
initWave9UtilitySuite();
initWave10Season2027Suite();
initDreambeansBridge();
initWave12FlagshipSuite();
initWave13V5MajorSuite();
initWave14V6MajorSuite();
applySavedMarathonBatteryMode();
renderAll();
initAuthAndFirestore();
initPixelFeaturesAndShortcuts();




