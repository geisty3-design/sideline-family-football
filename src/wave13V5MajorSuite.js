// V5.0 Major Release (Wave 13): Pro Sideline Coordinator, Special Teams, Coverage Board & Press-Box Stat Crew
// 1. 19-Division 2-Minute Drill & Victory-Formation Kneel-Down Calculator
// 2. Special Teams Lab: Multi-Split Snap-to-Boot & Hang-Time Stopwatch + 2D Directional Kick Chart
// 3. Visual Defensive Shell & QB Hot-Read Coverage Board (11v11, 7v7 & 5v5 Flag) + Scout Book Pin
// 4. Multi-Parent "Press-Box Stat Crew" Split Mode (Offense Logger + Defense Tackle/Flag-Pull Logger via /api/press-box-crew)
// 5. Laminated Coordinator Call Sheet & Two-Team Numerical Spotter Card Generator (1-Page Print + PNG)
// 6. Live Hub Quarter-by-Quarter Momentum Sparklines & Bowl / Postseason Matchup TV Center
// Strictly zero artificial/pre-filled fallback stats or automatic Google Calendar writes.

import { getLevelById } from './presets.js';
import { loadWebWristbandPlaybook, renderQrSvgMarkup } from './overachieverSuite.js';

const SPECIAL_TEAMS_KEY = 'sideline_v5_special_teams_v1';
const PRESS_BOX_LOCAL_KEY = 'sideline_v5_pressbox_cfg_v1';
const CALL_SHEET_KEY = 'sideline_v5_call_sheet_v1';
const SCOUT_NOTES_KEY = 'sideline_opponent_scout_v1';

function esc(val) {
  return String(val ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;');
}

function clamp(v, lo, hi) {
  return Math.max(lo, Math.min(hi, v));
}

function fmtClock(sec) {
  const s = Math.max(0, Math.round(Number(sec) || 0));
  const m = Math.floor(s / 60);
  const r = s % 60;
  return `${m}:${String(r).padStart(2, '0')}`;
}

function downloadCanvasPng(canvas, filename, onDone) {
  canvas.toBlob((blob) => {
    if (!blob) return;
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = filename;
    document.body.appendChild(a);
    a.click();
    a.remove();
    setTimeout(() => URL.revokeObjectURL(url), 1800);
    if (typeof onDone === 'function') onDone();
  }, 'image/png');
}

// ============================================================================
// V5.0 COMMAND CENTER INSTANT SEARCH & CATEGORY FILTER
// ============================================================================

export function initV5CommandCenterFilter() {
  const searchInput = document.getElementById('inp-v5-toolbox-search');
  const filterBtns = document.querySelectorAll('[data-v5-toolbox-filter]');
  const modal = document.getElementById('modal-toolbox');
  if (!modal || (!searchInput && filterBtns.length === 0)) return;

  let activeCat = 'all';

  const applyFilter = () => {
    const q = (searchInput?.value || '').trim().toLowerCase();
    const sections = modal.querySelectorAll('.pro-command-section');
    sections.forEach((sec, idx) => {
      const secCat =
        sec.getAttribute('data-hub-cat') ||
        (idx === 0 ? 'officiating' : idx === 1 ? 'safety' : 'leagues');
      const catMatch = activeCat === 'all' || activeCat === secCat;
      let visibleTiles = 0;
      sec.querySelectorAll('.pro-command-tile').forEach((tile) => {
        const text = (tile.textContent || '').toLowerCase();
        const show = catMatch && (!q || text.includes(q));
        tile.style.display = show ? '' : 'none';
        if (show) visibleTiles += 1;
      });
      sec.style.display = visibleTiles > 0 ? '' : 'none';
      if (sec.tagName === 'DETAILS' && visibleTiles > 0) {
        if (q || activeCat !== 'all') {
          sec.open = true;
        } else {
          sec.open = secCat === 'officiating' || secCat === 'safety';
        }
      }
    });
  };

  searchInput?.addEventListener('input', applyFilter);
  filterBtns.forEach((btn) => {
    btn.addEventListener('click', () => {
      activeCat = btn.getAttribute('data-v5-toolbox-filter') || 'all';
      filterBtns.forEach((b) => {
        const isSel = (b.getAttribute('data-v5-toolbox-filter') || 'all') === activeCat;
        b.className = isSel ? 'primary-btn' : 'secondary-btn';
      });
      applyFilter();
    });
  });
}

// ============================================================================
// 1. 19-DIVISION 2-MINUTE DRILL & VICTORY-FORMATION KNEEL-DOWN CALCULATOR
// ============================================================================

function resolveDivisionClockProfile(levelId = '') {
  const lvl = getLevelById(levelId);
  const id = String(levelId || '').toLowerCase();
  let playClockSec = 40;
  if (Array.isArray(lvl?.clockPresets) && lvl.clockPresets.length > 0) {
    const nonTenths = lvl.clockPresets.find((c) => !c.tenths && c.seconds >= 20);
    if (nonTenths) playClockSec = Number(nonTenths.seconds);
  } else if (id.includes('flag')) {
    playClockSec = 25;
  } else if (id.startsWith('bayfl_')) {
    playClockSec = 45;
  }

  const hasTwoMinuteWarning =
    id === 'pro_nfl' || id.includes('ncaa') || id.includes('college') || id === 'olympic_flag';
  const clockStopsOnFirstDownInTwoMin =
    id.includes('nfhs') || id.includes('hs') || id.includes('ncaa') || id.includes('college');
  const mercyDiff = Number(lvl?.mercyRuleDiff || 0);

  return {
    levelName: lvl?.name || 'Active Division',
    playClockSec,
    snapBurnSec: 4,
    hasTwoMinuteWarning,
    clockStopsOnFirstDownInTwoMin,
    mercyDiff,
  };
}

export function evaluateVictoryKneelAndTwoMin({
  levelId = 'pro_nfl',
  clockSeconds = 115,
  currentDown = 1,
  oppTimeouts = 1,
  ownTimeouts = 2,
  scoreDiff = 3,
  yardsFromOppGoal = 68,
}) {
  const prof = resolveDivisionClockProfile(levelId);
  const down = clamp(Number(currentDown) || 1, 1, 4);
  const defTo = clamp(Number(oppTimeouts) || 0, 0, 3);
  const offTo = clamp(Number(ownTimeouts) || 0, 0, 3);
  const secLeft = Math.max(0, Math.round(Number(clockSeconds) || 0));

  // Kneel-down simulation: how many kneels can offense take on current set of downs (downs 1..3, or 4th-down run-out)
  const totalDownsToUse = Math.max(1, 4 - down + 1);
  let simClock = secLeft;
  let remDefTo = defTo;
  const steps = [];

  for (let i = 0; i < totalDownsToUse; i++) {
    if (simClock <= 0) break;
    const dNum = down + i;
    const prevClock = simClock;
    // Snap duration (~4s)
    let afterSnap = Math.max(0, simClock - prof.snapBurnSec);
    let twoMinTriggered = false;
    if (prof.hasTwoMinuteWarning && prevClock > 120 && afterSnap <= 120) {
      afterSnap = 120;
      twoMinTriggered = true;
    }

    if (afterSnap <= 0) {
      steps.push(`Down ${dNum}: Kneel runs out final ${prevClock}s -> 0:00!`);
      simClock = 0;
      break;
    }

    if (twoMinTriggered) {
      steps.push(`Down ${dNum}: Snap reaches 2:00 Warning automatic clock stop (${fmtClock(afterSnap)} left).`);
      simClock = afterSnap;
    } else if (remDefTo > 0 && dNum < 4) {
      remDefTo -= 1;
      steps.push(`Down ${dNum}: Kneel (-${prof.snapBurnSec}s) -> Defense burns Timeout (${remDefTo} TO left, ${fmtClock(afterSnap)} on clock).`);
      simClock = afterSnap;
    } else if (dNum < 4) {
      const runoff = prof.playClockSec;
      const nextClk = Math.max(0, afterSnap - runoff);
      steps.push(`Down ${dNum}: Kneel + ${runoff}s play-clock runoff -> ${fmtClock(nextClk)} remaining.`);
      simClock = nextClk;
    } else {
      // 4th down final play (~5s max safe scramble/throwaway)
      const fourthBurn = 5;
      const nextClk = Math.max(0, simClock - fourthBurn);
      steps.push(`4th Down: Final 5s throwaway/punt burn -> ${fmtClock(nextClk)} remaining.`);
      simClock = nextClk;
    }
  }

  const canKneelOut = scoreDiff > 0 && simClock === 0;

  // 2-Minute Hurry-Up Drive Math (when trailing or tied)
  const avgSecPerHurrySnap = offTo >= 2 ? 14 : offTo === 1 ? 18 : 22;
  const estSnapsAvailable = Math.max(1, Math.floor((secLeft + offTo * 20) / avgSecPerHurrySnap));
  const yfog = clamp(Number(yardsFromOppGoal) || 65, 1, 99);
  const ydsToFgRange = Math.max(0, yfog - 28); // ~45-yd FG spot
  const ydsToTd = yfog;

  return {
    profile: prof,
    canKneelOut,
    clockAfterSeries: simClock,
    steps,
    estSnapsAvailable,
    ydsPerSnapForFg: estSnapsAvailable > 0 ? (ydsToFgRange / estSnapsAvailable).toFixed(1) : '0.0',
    ydsPerSnapForTd: estSnapsAvailable > 0 ? (ydsToTd / estSnapsAvailable).toFixed(1) : '0.0',
    defAdvice:
      remDefTo < defTo
        ? `Defense MUST call timeout immediately after 1st/2nd down tackle to preserve ${fmtClock(simClock)}.`
        : defTo === 0
          ? 'Defense has 0 timeouts remaining — keep ball inbounds before every snap!'
          : 'Defense holds timeouts until clock would otherwise run below play-clock threshold.',
  };
}

export function openTwoMinuteAndKneelCalculatorModal(game, openModal) {
  const offIsHome = game?.possession !== 'away';
  let stClockSec = clamp(Number(game?.clockSeconds ?? 115), 5, 600);
  let stDown = clamp(Number(game?.down || 1), 1, 4);
  let stOppTo = clamp(Number(offIsHome ? game?.awayTimeouts ?? 1 : game?.homeTimeouts ?? 1), 0, 3);
  let stOwnTo = clamp(Number(offIsHome ? game?.homeTimeouts ?? 2 : game?.awayTimeouts ?? 2), 0, 3);
  let stDiff = offIsHome
    ? Number(game?.homeScore || 0) - Number(game?.awayScore || 0)
    : Number(game?.awayScore || 0) - Number(game?.homeScore || 0);
  let stYfog = clamp(100 - Number(game?.ballOn || 35), 1, 99);

  const renderModal = () => {
    const res = evaluateVictoryKneelAndTwoMin({
      levelId: game?.levelId || 'pro_nfl',
      clockSeconds: stClockSec,
      currentDown: stDown,
      oppTimeouts: stOppTo,
      ownTimeouts: stOwnTo,
      scoreDiff: stDiff,
      yardsFromOppGoal: stYfog,
    });

    const offTeam = offIsHome ? game?.homeName || 'Home' : game?.awayName || 'Away';

    const html = `
      <div class="oa-modal-section" style="display:flex;flex-direction:column;gap:12px;">
        <div style="padding:14px;border-radius:14px;background:${
          res.canKneelOut ? 'rgba(22,72,48,0.48)' : 'rgba(252,201,52,0.13)'
        };border:1px solid ${res.canKneelOut ? '#50e39a' : 'rgba(252,201,52,0.45)'};">
          <div style="font-size:0.73rem;font-weight:800;letter-spacing:0.1em;color:#fcc934;text-transform:uppercase;">
            ${esc(res.profile.levelName)} &bull; ${res.profile.playClockSec}S PLAY CLOCK ${
              res.profile.hasTwoMinuteWarning ? '&bull; 2:00 AUTO-STOP' : '&bull; NO 2MW'
            }
          </div>
          <div style="font-size:1.38rem;font-weight:900;color:${res.canKneelOut ? '#50e39a' : '#fff'};margin-top:6px;">
            ${
              stDiff > 0
                ? res.canKneelOut
                  ? 'VICTORY FORMATION CLINCHED — KNEEL OUT CLOCK'
                  : `CANNOT KNEEL OUT YET — ${fmtClock(res.clockAfterSeries)} LEFT AFTER SERIES`
                : `2-MINUTE HURRY-UP PACE — ~${res.estSnapsAvailable} SNAPS AVAILABLE`
            }
          </div>
          <div style="font-size:0.83rem;color:#d0dceb;margin-top:4px;">
            ${
              stDiff > 0
                ? `${esc(offTeam)} leads by +${stDiff} at ${fmtClock(stClockSec)} (${stDown}${
                    stDown === 1 ? 'st' : stDown === 2 ? 'nd' : stDown === 3 ? 'rd' : 'th'
                  } down, Opponent has ${stOppTo} TO).`
                : `${esc(offTeam)} (${stDiff === 0 ? 'Tied' : stDiff}) needs ${res.ydsPerSnapForFg} yds/snap for FG range or ${res.ydsPerSnapForTd} yds/snap for TD (${stOwnTo} TO left).`
            }
          </div>
        </div>

        <!-- Interactive Scenario Sliders -->
        <div style="background:rgba(15,23,34,0.9);border:1px solid rgba(255,255,255,0.09);border-radius:12px;padding:12px;display:grid;grid-template-columns:repeat(auto-fit,minmax(185px,1fr));gap:10px;">
          <label style="display:flex;flex-direction:column;gap:4px;font-size:0.78rem;font-weight:700;">
            <span>Game Clock: <strong style="color:#fcc934;">${fmtClock(stClockSec)}</strong></span>
            <input id="inp-v5-2m-clk" type="range" min="5" max="300" step="1" value="${clamp(stClockSec, 5, 300)}" />
          </label>
          <label style="display:flex;flex-direction:column;gap:4px;font-size:0.78rem;font-weight:700;">
            <span>Current Down: <strong style="color:#fcc934;">${stDown}</strong></span>
            <input id="inp-v5-2m-down" type="range" min="1" max="4" step="1" value="${stDown}" />
          </label>
          <label style="display:flex;flex-direction:column;gap:4px;font-size:0.78rem;font-weight:700;">
            <span>Defense Timeouts: <strong style="color:#fcc934;">${stOppTo} TO</strong></span>
            <input id="inp-v5-2m-oppto" type="range" min="0" max="3" step="1" value="${stOppTo}" />
          </label>
          <label style="display:flex;flex-direction:column;gap:4px;font-size:0.78rem;font-weight:700;">
            <span>Offense Timeouts: <strong style="color:#fcc934;">${stOwnTo} TO</strong></span>
            <input id="inp-v5-2m-ownto" type="range" min="0" max="3" step="1" value="${stOwnTo}" />
          </label>
          <label style="display:flex;flex-direction:column;gap:4px;font-size:0.78rem;font-weight:700;">
            <span>Offense Margin: <strong style="color:#fcc934;">${stDiff >= 0 ? `+${stDiff}` : stDiff}</strong></span>
            <input id="inp-v5-2m-diff" type="range" min="-21" max="21" step="1" value="${clamp(stDiff, -21, 21)}" />
          </label>
          <label style="display:flex;flex-direction:column;gap:4px;font-size:0.78rem;font-weight:700;">
            <span>Yards to End Zone: <strong style="color:#fcc934;">${stYfog} yds</strong></span>
            <input id="inp-v5-2m-yfog" type="range" min="5" max="95" step="1" value="${stYfog}" />
          </label>
        </div>

        <!-- Snap-by-Snap Clock Burn Breakdown -->
        <div style="background:rgba(15,23,34,0.9);border:1px solid rgba(255,255,255,0.09);border-radius:12px;padding:12px;">
          <div style="font-size:0.75rem;font-weight:800;color:#50e39a;text-transform:uppercase;margin-bottom:6px;">
            SNAP-BY-SNAP VICTORY KNEEL &amp; TIMEOUT SEQUENCE
          </div>
          ${res.steps
            .map(
              (line) =>
                `<div style="font-size:0.82rem;color:#e5eef8;padding:5px 0;border-bottom:1px solid rgba(255,255,255,0.05);">&bull; ${esc(line)}</div>`
            )
            .join('')}
          <div style="font-size:0.8rem;color:#fcc934;margin-top:8px;font-weight:700;">
            Defensive Coaching Trigger: ${esc(res.defAdvice)}
          </div>
        </div>
      </div>
    `;

    openModal('2-Minute Drill & Kneel-Down Calculator', `${res.profile.levelName} Clock Advisor`, html);

    document.getElementById('inp-v5-2m-clk')?.addEventListener('change', (e) => {
      stClockSec = Number(e.target.value || 115);
      renderModal();
    });
    document.getElementById('inp-v5-2m-down')?.addEventListener('change', (e) => {
      stDown = Number(e.target.value || 1);
      renderModal();
    });
    document.getElementById('inp-v5-2m-oppto')?.addEventListener('change', (e) => {
      stOppTo = Number(e.target.value || 0);
      renderModal();
    });
    document.getElementById('inp-v5-2m-ownto')?.addEventListener('change', (e) => {
      stOwnTo = Number(e.target.value || 0);
      renderModal();
    });
    document.getElementById('inp-v5-2m-diff')?.addEventListener('change', (e) => {
      stDiff = Number(e.target.value || 0);
      renderModal();
    });
    document.getElementById('inp-v5-2m-yfog')?.addEventListener('change', (e) => {
      stYfog = Number(e.target.value || 65);
      renderModal();
    });
  };

  renderModal();
}

// ============================================================================
// 2. SPECIAL TEAMS LAB: SNAP-TO-BOOT & HANG-TIME STOPWATCH + 2D KICK CHART
// ============================================================================

function loadSpecialTeamsLogs() {
  try {
    const arr = JSON.parse(localStorage.getItem(SPECIAL_TEAMS_KEY) || '[]');
    return Array.isArray(arr) ? arr : [];
  } catch {
    return [];
  }
}

function saveSpecialTeamsLogs(arr) {
  try {
    localStorage.setItem(SPECIAL_TEAMS_KEY, JSON.stringify((arr || []).slice(-120)));
  } catch {
    // ignore
  }
}

function drawSpecialTeamsChartCanvas(canvas, logs) {
  if (!canvas) return;
  const ctx = canvas.getContext('2d');
  const W = canvas.width;
  const H = canvas.height;
  ctx.fillStyle = '#07131C';
  ctx.fillRect(0, 0, W, H);

  // Header
  ctx.fillStyle = '#0D1B28';
  ctx.fillRect(0, 0, W, 62);
  ctx.fillStyle = '#FCC934';
  ctx.fillRect(0, 0, 10, 62);

  const opSamples = logs.filter((l) => l.opSec > 0);
  const hangSamples = logs.filter((l) => l.hangSec > 0);
  const avgOp =
    opSamples.length > 0
      ? `${(opSamples.reduce((s, x) => s + x.opSec, 0) / opSamples.length).toFixed(2)}s`
      : '—';
  const avgHang =
    hangSamples.length > 0
      ? `${(hangSamples.reduce((s, x) => s + x.hangSec, 0) / hangSamples.length).toFixed(2)}s`
      : '—';
  const avgNet =
    logs.length > 0
      ? `${(logs.reduce((s, x) => s + (x.grossYds - x.retYds), 0) / logs.length).toFixed(1)}y`
      : '—';

  ctx.font = '800 20px system-ui, sans-serif';
  ctx.fillStyle = '#FFFFFF';
  ctx.fillText('SPECIAL TEAMS LAB  •  DIRECTIONAL KICK & COFFIN-CORNER MAP', 24, 27);
  ctx.font = '700 14px system-ui, sans-serif';
  ctx.fillStyle = '#93A5B8';
  ctx.fillText(
    `AVG SNAP-TO-BOOT: ${avgOp}   |   AVG HANG TIME: ${avgHang}   |   AVG NET: ${avgNet}   (${logs.length} kicks)`,
    24,
    49
  );

  // 2D Field Lanes (Left Coffin | Middle | Right Coffin)
  const fx = 30;
  const fy = 78;
  const fw = W - 60;
  const fh = H - 102;
  ctx.fillStyle = '#0E281D';
  ctx.fillRect(fx, fy, fw, fh);
  ctx.strokeStyle = 'rgba(255,255,255,0.2)';
  ctx.lineWidth = 2;
  ctx.strokeRect(fx, fy, fw, fh);

  const laneW = fw / 3;
  ['LEFT COFFIN LANE', 'MIDDLE RETURN LANE', 'RIGHT COFFIN LANE'].forEach((lbl, idx) => {
    const lx = fx + idx * laneW;
    if (idx > 0) {
      ctx.beginPath();
      ctx.setLineDash([6, 6]);
      ctx.moveTo(lx, fy);
      ctx.lineTo(lx, fy + fh);
      ctx.stroke();
      ctx.setLineDash([]);
    }
    ctx.font = '800 12px system-ui, sans-serif';
    ctx.fillStyle = 'rgba(255,255,255,0.45)';
    ctx.textAlign = 'center';
    ctx.fillText(lbl, lx + laneW / 2, fy + 22);
  });
  ctx.textAlign = 'left';

  if (logs.length === 0) {
    ctx.font = '700 16px system-ui, sans-serif';
    ctx.fillStyle = 'rgba(255,255,255,0.45)';
    ctx.textAlign = 'center';
    ctx.fillText('0 kicks logged — use SNAP -> BOOT -> LAND stopwatch below to plot real kicks', W / 2, fy + fh / 2);
    ctx.textAlign = 'left';
    return;
  }

  logs.slice(-24).forEach((k, idx) => {
    const laneIdx = k.lane === 'L' ? 0 : k.lane === 'R' ? 2 : 1;
    const jitter = ((idx % 5) - 2) * 18;
    const px = fx + laneIdx * laneW + laneW / 2 + jitter;
    const depthFrac = clamp(k.grossYds / 70, 0.1, 0.92);
    const py = fy + fh - depthFrac * (fh - 36);

    ctx.fillStyle = k.type === 'Punt' ? '#FCC934' : k.type === 'Kickoff' ? '#4FC3F7' : '#50E39A';
    ctx.beginPath();
    ctx.arc(px, py, 9, 0, Math.PI * 2);
    ctx.fill();

    ctx.font = '800 11px monospace';
    ctx.fillStyle = '#FFFFFF';
    ctx.fillText(`${k.grossYds - k.retYds}y (${k.hangSec > 0 ? `${k.hangSec.toFixed(1)}s` : k.type})`, px + 12, py + 4);
  });
}

export function openSpecialTeamsLabModal(game, openModal, callbacks = {}) {
  let phase = 'idle'; // 'idle' | 'snapped' | 'booted'
  let snapTs = 0;
  let bootTs = 0;
  let lastOpSec = 0;
  let lastHangSec = 0;
  let liveRaf = null;
  let selectedType = 'Punt';
  let selectedLane = 'L';

  const stopRaf = () => {
    if (liveRaf) {
      cancelAnimationFrame(liveRaf);
      liveRaf = null;
    }
  };

  const renderModal = () => {
    stopRaf();
    const logs = loadSpecialTeamsLogs();

    const html = `
      <div class="oa-modal-section" style="display:flex;flex-direction:column;gap:12px;">
        <canvas id="v5-st-canvas" width="880" height="330" style="width:100%;height:auto;border-radius:14px;border:1px solid rgba(255,255,255,0.14);"></canvas>

        <!-- Multi-Split Snap -> Boot -> Land Stopwatch -->
        <div style="background:rgba(15,23,34,0.92);border:1px solid rgba(252,201,52,0.34);border-radius:14px;padding:12px;display:flex;flex-direction:column;gap:10px;">
          <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:8px;">
            <div>
              <div style="font-size:0.74rem;font-weight:800;color:#fcc934;text-transform:uppercase;">MULTI-SPLIT OPERATION &amp; HANG-TIME STOPWATCH</div>
              <div id="v5-st-readout" style="font-family:monospace;font-size:1.35rem;font-weight:900;color:#fff;margin-top:2px;">
                OP: ${lastOpSec > 0 ? `${lastOpSec.toFixed(2)}s` : '—'}  &bull;  HANG: ${lastHangSec > 0 ? `${lastHangSec.toFixed(2)}s` : '—'}
              </div>
            </div>
            <div style="display:flex;gap:8px;flex-wrap:wrap;">
              <button id="btn-v5-st-split" type="button" class="primary-btn" style="padding:10px 16px;font-size:0.92rem;">
                ${
                  phase === 'idle'
                    ? '1. TAP AT SNAP'
                    : phase === 'snapped'
                      ? '2. TAP AT BOOT / KICK'
                      : '3. TAP AT CATCH / LAND'
                }
              </button>
              <button id="btn-v5-st-reset-timer" type="button" class="secondary-btn">Reset Timer</button>
            </div>
          </div>

          <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(130px,1fr));gap:8px;align-items:end;">
            <label style="display:flex;flex-direction:column;gap:4px;font-size:0.76rem;font-weight:700;">
              <span>Kick Type</span>
              <select id="sel-v5-st-type" style="padding:7px;border-radius:8px;background:#09111a;color:#fff;border:1px solid rgba(255,255,255,0.18);">
                ${['Punt', 'Kickoff', 'FG / PAT']
                  .map((t) => `<option value="${t}" ${selectedType === t ? 'selected' : ''}>${t}</option>`)
                  .join('')}
              </select>
            </label>
            <label style="display:flex;flex-direction:column;gap:4px;font-size:0.76rem;font-weight:700;">
              <span>Directional Lane</span>
              <select id="sel-v5-st-lane" style="padding:7px;border-radius:8px;background:#09111a;color:#fff;border:1px solid rgba(255,255,255,0.18);">
                <option value="L" ${selectedLane === 'L' ? 'selected' : ''}>Left Coffin</option>
                <option value="M" ${selectedLane === 'M' ? 'selected' : ''}>Middle</option>
                <option value="R" ${selectedLane === 'R' ? 'selected' : ''}>Right Coffin</option>
              </select>
            </label>
            <label style="display:flex;flex-direction:column;gap:4px;font-size:0.76rem;font-weight:700;">
              <span>Gross Kick Yards</span>
              <input id="inp-v5-st-gross" type="number" min="0" max="99" value="42" style="padding:7px;border-radius:8px;background:#09111a;color:#fff;border:1px solid rgba(255,255,255,0.18);" />
            </label>
            <label style="display:flex;flex-direction:column;gap:4px;font-size:0.76rem;font-weight:700;">
              <span>Return Yards</span>
              <input id="inp-v5-st-ret" type="number" min="0" max="99" value="0" style="padding:7px;border-radius:8px;background:#09111a;color:#fff;border:1px solid rgba(255,255,255,0.18);" />
            </label>
            <button id="btn-v5-st-save" type="button" class="primary-btn" style="padding:8px 12px;">+ Log Kick</button>
          </div>
        </div>

        <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;flex-wrap:wrap;">
          <span style="font-size:0.76rem;font-weight:800;color:#50e39a;">LOGGED KICKS (${logs.length})</span>
          <div style="display:flex;gap:6px;">
            <button id="btn-v5-st-export" type="button" class="primary-btn" style="padding:5px 10px;font-size:0.76rem;">Export Chart .PNG</button>
            <button id="btn-v5-st-clear" type="button" class="secondary-btn" style="padding:5px 10px;font-size:0.76rem;">Clear Log</button>
          </div>
        </div>
      </div>
    `;

    openModal('Special Teams Lab & Hang-Time Stopwatch', `${game?.awayName || 'Away'} vs ${game?.homeName || 'Home'}`, html);
    drawSpecialTeamsChartCanvas(document.getElementById('v5-st-canvas'), logs);

    const tickLive = () => {
      const el = document.getElementById('v5-st-readout');
      if (!el) return;
      const now = performance.now();
      if (phase === 'snapped') {
        el.textContent = `OP: ${((now - snapTs) / 1000).toFixed(2)}s (running...)  •  HANG: —`;
        liveRaf = requestAnimationFrame(tickLive);
      } else if (phase === 'booted') {
        el.textContent = `OP: ${lastOpSec.toFixed(2)}s  •  HANG: ${((now - bootTs) / 1000).toFixed(2)}s (in flight...)`;
        liveRaf = requestAnimationFrame(tickLive);
      }
    };
    if (phase !== 'idle') tickLive();

    document.getElementById('btn-v5-st-split')?.addEventListener('click', () => {
      const now = performance.now();
      if (phase === 'idle') {
        snapTs = now;
        lastOpSec = 0;
        lastHangSec = 0;
        phase = 'snapped';
      } else if (phase === 'snapped') {
        bootTs = now;
        lastOpSec = Math.max(0.05, (bootTs - snapTs) / 1000);
        phase = 'booted';
      } else {
        lastHangSec = Math.max(0.1, (now - bootTs) / 1000);
        phase = 'idle';
      }
      renderModal();
    });

    document.getElementById('btn-v5-st-reset-timer')?.addEventListener('click', () => {
      phase = 'idle';
      lastOpSec = 0;
      lastHangSec = 0;
      renderModal();
    });

    document.getElementById('sel-v5-st-type')?.addEventListener('change', (e) => {
      selectedType = e.target.value;
    });
    document.getElementById('sel-v5-st-lane')?.addEventListener('change', (e) => {
      selectedLane = e.target.value;
    });

    document.getElementById('btn-v5-st-save')?.addEventListener('click', () => {
      selectedType = document.getElementById('sel-v5-st-type')?.value || 'Punt';
      selectedLane = document.getElementById('sel-v5-st-lane')?.value || 'M';
      const grossYds = clamp(Number(document.getElementById('inp-v5-st-gross')?.value || 0), 0, 105);
      const retYds = clamp(Number(document.getElementById('inp-v5-st-ret')?.value || 0), 0, 105);
      const next = [
        ...loadSpecialTeamsLogs(),
        {
          id: Date.now(),
          type: selectedType,
          lane: selectedLane,
          opSec: Math.round(lastOpSec * 100) / 100,
          hangSec: Math.round(lastHangSec * 100) / 100,
          grossYds,
          retYds,
        },
      ];
      saveSpecialTeamsLogs(next);
      phase = 'idle';
      renderModal();
    });

    document.getElementById('btn-v5-st-clear')?.addEventListener('click', () => {
      saveSpecialTeamsLogs([]);
      renderModal();
    });

    document.getElementById('btn-v5-st-export')?.addEventListener('click', () => {
      const c = document.getElementById('v5-st-canvas');
      if (c) {
        downloadCanvasPng(c, `SidelineFamily-SpecialTeams-${Date.now()}.png`, () => {
          callbacks.onNotify?.('Exported Special Teams Directional Kick Chart PNG!');
        });
      }
    });
  };

  renderModal();
}

// ============================================================================
// 3. VISUAL DEFENSIVE SHELL & QB HOT-READ COVERAGE BOARD (11v11 / 7v7 / FLAG)
// ============================================================================

const DEFENSIVE_SHELLS = [
  {
    id: 'cov1',
    name: 'Cover 1 Man Free',
    format: '11v11',
    beater: 'Mesh Crossers, Rub/Pick Slants, Slot Fade vs No-Help Outside Leverage',
    conflict: 'Single High Free Safety (FS) — look him off opposite your deep shot',
    defenders: [
      { tag: 'CB', x: 0.14, y: 0.62 },
      { tag: 'CB', x: 0.86, y: 0.62 },
      { tag: 'FS', x: 0.5, y: 0.2, conflict: true },
      { tag: 'SS', x: 0.63, y: 0.58 },
      { tag: 'SAM', x: 0.32, y: 0.58 },
      { tag: 'MIKE', x: 0.48, y: 0.56 },
      { tag: 'WILL', x: 0.57, y: 0.58 },
      { tag: 'DE', x: 0.37, y: 0.72 },
      { tag: 'DT', x: 0.45, y: 0.72 },
      { tag: 'DT', x: 0.54, y: 0.72 },
      { tag: 'DE', x: 0.62, y: 0.72 },
    ],
    hotZones: [
      { label: 'DEEP SIDELINE FADE', x: 0.16, y: 0.27, rx: 0.11, ry: 0.1 },
      { label: 'SHALLOW CROSSER RUN-AWAY', x: 0.5, y: 0.65, rx: 0.18, ry: 0.06 },
      { label: 'DEEP SIDELINE FADE', x: 0.84, y: 0.27, rx: 0.11, ry: 0.1 },
    ],
  },
  {
    id: 'cov2',
    name: 'Cover 2 Zone (2-High)',
    format: '11v11',
    beater: 'Smash Concept (Hitch + Corner Hole Shot), Middle Seam Read, 4-Verts Bender',
    conflict: 'Squat Flat Cornerbacks (CB) — high-low between 5y Hitch & 18y Sideline Hole',
    defenders: [
      { tag: 'CB', x: 0.14, y: 0.58, conflict: true },
      { tag: 'CB', x: 0.86, y: 0.58, conflict: true },
      { tag: 'FS', x: 0.32, y: 0.22 },
      { tag: 'SS', x: 0.68, y: 0.22 },
      { tag: 'SAM', x: 0.3, y: 0.52 },
      { tag: 'MIKE', x: 0.5, y: 0.46 },
      { tag: 'WILL', x: 0.7, y: 0.52 },
      { tag: 'DE', x: 0.37, y: 0.72 },
      { tag: 'DT', x: 0.45, y: 0.72 },
      { tag: 'DT', x: 0.54, y: 0.72 },
      { tag: 'DE', x: 0.62, y: 0.72 },
    ],
    hotZones: [
      { label: 'HONEY-HOLE CORNER (18Y)', x: 0.13, y: 0.36, rx: 0.1, ry: 0.09 },
      { label: 'DEEP MIDDLE POST/SEAM', x: 0.5, y: 0.22, rx: 0.11, ry: 0.09 },
      { label: 'HONEY-HOLE CORNER (18Y)', x: 0.87, y: 0.36, rx: 0.1, ry: 0.09 },
    ],
  },
  {
    id: 'cov3',
    name: 'Cover 3 Sky (1-High 3-Deep)',
    format: '11v11',
    beater: '4 Verticals (2 Seams vs Single FS), Curl-Flat Stretch, Flood (3-Level Sail)',
    conflict: 'Curl-Flat Apex Defender (SS / WILL) — stretch horizontally with Out + Flat',
    defenders: [
      { tag: 'CB', x: 0.15, y: 0.28 },
      { tag: 'FS', x: 0.5, y: 0.2, conflict: true },
      { tag: 'CB', x: 0.85, y: 0.28 },
      { tag: 'SS', x: 0.73, y: 0.54, conflict: true },
      { tag: 'SAM', x: 0.27, y: 0.54, conflict: true },
      { tag: 'MIKE', x: 0.44, y: 0.54 },
      { tag: 'WILL', x: 0.56, y: 0.54 },
      { tag: 'DE', x: 0.37, y: 0.72 },
      { tag: 'DT', x: 0.45, y: 0.72 },
      { tag: 'DT', x: 0.54, y: 0.72 },
      { tag: 'DE', x: 0.62, y: 0.72 },
    ],
    hotZones: [
      { label: 'LEFT SEAM (18-22Y)', x: 0.33, y: 0.3, rx: 0.09, ry: 0.09 },
      { label: 'RIGHT SEAM (18-22Y)', x: 0.67, y: 0.3, rx: 0.09, ry: 0.09 },
      { label: 'QUICK FLAT (5Y)', x: 0.87, y: 0.63, rx: 0.09, ry: 0.06 },
    ],
  },
  {
    id: 'cov4',
    name: 'Cover 4 Quarters (4-Deep)',
    format: '11v11 / 7v7',
    beater: 'Mills (Post-Dig High-Low on Safety), Play-Action Crossers, RB Checkdown & Draw',
    conflict: 'Quarters Safety biting on 12-yd Dig — opens Post over top, or take underneath grass',
    defenders: [
      { tag: 'CB', x: 0.14, y: 0.3 },
      { tag: 'FS', x: 0.38, y: 0.26, conflict: true },
      { tag: 'SS', x: 0.62, y: 0.26, conflict: true },
      { tag: 'CB', x: 0.86, y: 0.3 },
      { tag: 'SAM', x: 0.3, y: 0.56 },
      { tag: 'MIKE', x: 0.5, y: 0.56 },
      { tag: 'WILL', x: 0.7, y: 0.56 },
      { tag: 'DE', x: 0.38, y: 0.72 },
      { tag: 'DT', x: 0.46, y: 0.72 },
      { tag: 'DT', x: 0.54, y: 0.72 },
      { tag: 'DE', x: 0.62, y: 0.72 },
    ],
    hotZones: [
      { label: 'UNDERNEATH FLAT', x: 0.18, y: 0.62, rx: 0.11, ry: 0.07 },
      { label: '12Y DIG / HOOK WINDOW', x: 0.5, y: 0.46, rx: 0.13, ry: 0.07 },
      { label: 'UNDERNEATH FLAT', x: 0.82, y: 0.62, rx: 0.11, ry: 0.07 },
    ],
  },
  {
    id: 'zero_blitz',
    name: 'Cover 0 All-Out Blitz (6 Rushers)',
    format: '11v11',
    beater: 'Immediate Hot Slant, Pop Seam Into Vacated LB Grass, RB Slip Screen',
    conflict: 'Blitzing Inside Linebackers — ball MUST come out in <2.1s to vacated middle!',
    defenders: [
      { tag: 'CB', x: 0.14, y: 0.64 },
      { tag: 'CB', x: 0.86, y: 0.64 },
      { tag: 'SS', x: 0.3, y: 0.62 },
      { tag: 'FS', x: 0.7, y: 0.62 },
      { tag: 'NICK', x: 0.24, y: 0.7, conflict: true },
      { tag: 'MIKE', x: 0.46, y: 0.69, conflict: true },
      { tag: 'WILL', x: 0.55, y: 0.69, conflict: true },
      { tag: 'DE', x: 0.36, y: 0.72 },
      { tag: 'DT', x: 0.42, y: 0.72 },
      { tag: 'DT', x: 0.59, y: 0.72 },
      { tag: 'DE', x: 0.66, y: 0.72 },
    ],
    hotZones: [
      { label: 'VACATED HOT SLANT / POP (8Y)', x: 0.5, y: 0.52, rx: 0.22, ry: 0.09 },
    ],
  },
  {
    id: 'flag_131',
    name: '5v5 Flag 1-3-1 Zone (7-Yd Rush Line)',
    format: '5v5 Flag',
    beater: 'Center Drag + Corner Flood, RB Swing vs 7-Yd Rusher, Double-Post Split on Single Safety',
    conflict: '7-Yard Blitzer (RUSH) & Single High Safety — quick pitch/drag beats rush!',
    defenders: [
      { tag: 'CB-L', x: 0.2, y: 0.52 },
      { tag: 'MID', x: 0.5, y: 0.5 },
      { tag: 'CB-R', x: 0.8, y: 0.52 },
      { tag: 'RUSH-7Y', x: 0.54, y: 0.6, conflict: true },
      { tag: 'FREE-S', x: 0.5, y: 0.22, conflict: true },
    ],
    hotZones: [
      { label: 'DEEP CORNER BEHIND CB', x: 0.17, y: 0.28, rx: 0.12, ry: 0.09 },
      { label: 'QUICK CENTER DRAG (4Y)', x: 0.34, y: 0.66, rx: 0.12, ry: 0.06 },
      { label: 'DEEP CORNER BEHIND CB', x: 0.83, y: 0.28, rx: 0.12, ry: 0.09 },
    ],
  },
];

function drawDefensiveShellCanvas(canvas, shell) {
  if (!canvas || !shell) return;
  const ctx = canvas.getContext('2d');
  const W = canvas.width;
  const H = canvas.height;

  // Turf backdrop
  ctx.fillStyle = '#0A2218';
  ctx.fillRect(0, 0, W, H);

  // Yard lines
  ctx.strokeStyle = 'rgba(255,255,255,0.14)';
  ctx.lineWidth = 1.5;
  for (let y = 60; y < H; y += 64) {
    ctx.beginPath();
    ctx.moveTo(24, y);
    ctx.lineTo(W - 24, y);
    ctx.stroke();
  }

  // Line of Scrimmage at y = 0.78 * H
  const losY = H * 0.78;
  ctx.strokeStyle = '#4FC3F7';
  ctx.lineWidth = 3.5;
  ctx.beginPath();
  ctx.moveTo(24, losY);
  ctx.lineTo(W - 24, losY);
  ctx.stroke();
  ctx.font = '800 12px system-ui, sans-serif';
  ctx.fillStyle = '#4FC3F7';
  ctx.fillText('LINE OF SCRIMMAGE', 32, losY - 8);

  if (shell.format === '5v5 Flag') {
    const rushY = H * 0.6;
    ctx.strokeStyle = 'rgba(252,201,52,0.55)';
    ctx.setLineDash([7, 6]);
    ctx.beginPath();
    ctx.moveTo(24, rushY);
    ctx.lineTo(W - 24, rushY);
    ctx.stroke();
    ctx.setLineDash([]);
    ctx.fillStyle = '#FCC934';
    ctx.fillText('7-YARD BLITZ RUSH LINE', W - 196, rushY - 7);
  }

  // Offense 5 O-Line / Center + QB reference markers
  const offPts =
    shell.format === '5v5 Flag'
      ? [0.2, 0.5, 0.8]
      : [0.42, 0.46, 0.5, 0.54, 0.58];
  offPts.forEach((ox) => {
    ctx.fillStyle = 'rgba(255,255,255,0.28)';
    ctx.fillRect(ox * W - 9, losY + 8, 18, 12);
  });
  ctx.fillStyle = '#50E39A';
  ctx.beginPath();
  ctx.arc(W * 0.5, losY + 42, 11, 0, Math.PI * 2);
  ctx.fill();
  ctx.font = '800 10px system-ui, sans-serif';
  ctx.fillStyle = '#07111A';
  ctx.textAlign = 'center';
  ctx.fillText('QB', W * 0.5, losY + 46);

  // Soft-Grass Hot-Read Windows
  for (const hz of shell.hotZones) {
    const cx = hz.x * W;
    const cy = hz.y * H;
    const rx = hz.rx * W;
    const ry = hz.ry * H;
    ctx.fillStyle = 'rgba(252, 201, 52, 0.24)';
    ctx.strokeStyle = '#FCC934';
    ctx.lineWidth = 2.5;
    ctx.beginPath();
    ctx.ellipse(cx, cy, rx, ry, 0, 0, Math.PI * 2);
    ctx.fill();
    ctx.stroke();

    ctx.font = '800 11px system-ui, sans-serif';
    ctx.fillStyle = '#FFF3C4';
    ctx.fillText(hz.label, cx, cy + 4);
  }

  // Defenders
  for (const d of shell.defenders) {
    const dx = d.x * W;
    const dy = d.y * H;
    if (d.conflict) {
      ctx.strokeStyle = '#FF5C6C';
      ctx.lineWidth = 3;
      ctx.beginPath();
      ctx.arc(dx, dy, 22, 0, Math.PI * 2);
      ctx.stroke();
    }
    ctx.fillStyle = d.conflict ? '#FF3B4E' : '#132235';
    ctx.strokeStyle = '#FFFFFF';
    ctx.lineWidth = 2;
    ctx.beginPath();
    ctx.arc(dx, dy, 16, 0, Math.PI * 2);
    ctx.fill();
    ctx.stroke();

    ctx.font = '800 10px system-ui, sans-serif';
    ctx.fillStyle = '#FFFFFF';
    ctx.fillText(d.tag, dx, dy + 3.5);
  }
  ctx.textAlign = 'left';

  // Top title bar
  ctx.fillStyle = 'rgba(7, 11, 16, 0.85)';
  ctx.fillRect(0, 0, W, 42);
  ctx.font = '800 16px system-ui, sans-serif';
  ctx.fillStyle = '#FCC934';
  ctx.fillText(`${shell.name.toUpperCase()} (${shell.format})  •  GOLD = OPEN HOT GRASS  •  RED = CONFLICT READ`, 18, 26);
}

export function openDefensiveCoverageBoardModal(game, openModal, callbacks = {}) {
  let selectedId = String(game?.levelId || '').includes('flag') ? 'flag_131' : 'cov3';

  const renderModal = () => {
    const shell = DEFENSIVE_SHELLS.find((s) => s.id === selectedId) || DEFENSIVE_SHELLS[0];

    const html = `
      <div class="oa-modal-section" style="display:flex;flex-direction:column;gap:10px;">
        <div style="display:flex;gap:6px;flex-wrap:wrap;">
          ${DEFENSIVE_SHELLS.map(
            (s) => `
              <button type="button" class="${s.id === shell.id ? 'primary-btn' : 'secondary-btn'}" style="padding:6px 10px;font-size:0.77rem;" data-v5-shell="${s.id}">
                ${esc(s.name)}
              </button>
            `
          ).join('')}
        </div>

        <canvas id="v5-cov-canvas" width="880" height="450" style="width:100%;height:auto;border-radius:14px;border:1px solid rgba(255,255,255,0.15);"></canvas>

        <div style="background:rgba(15,23,34,0.92);border:1px solid rgba(255,255,255,0.1);border-radius:12px;padding:12px;display:flex;flex-direction:column;gap:6px;">
          <div style="font-size:0.82rem;color:#50e39a;"><strong>Best Route Beaters:</strong> ${esc(shell.beater)}</div>
          <div style="font-size:0.82rem;color:#ff8a96;"><strong>QB Conflict Read:</strong> ${esc(shell.conflict)}</div>
          <div style="display:flex;gap:8px;flex-wrap:wrap;margin-top:6px;">
            <button id="btn-v5-cov-pin-scout" type="button" class="primary-btn">Pin Base Coverage to ${esc(game?.awayName || 'Opponent')} Scout Book</button>
            <button id="btn-v5-cov-png" type="button" class="secondary-btn">Export Coverage Card .PNG</button>
          </div>
        </div>
      </div>
    `;

    openModal('Defensive Shell & QB Hot-Read Board', '11v11, 7v7 & 5v5 Flag Coverage Visualizer', html);
    drawDefensiveShellCanvas(document.getElementById('v5-cov-canvas'), shell);

    document.querySelectorAll('[data-v5-shell]').forEach((btn) => {
      btn.addEventListener('click', () => {
        selectedId = btn.getAttribute('data-v5-shell') || 'cov3';
        renderModal();
      });
    });

    document.getElementById('btn-v5-cov-pin-scout')?.addEventListener('click', () => {
      try {
        const opp = game?.awayName || 'Opponent';
        const list = JSON.parse(localStorage.getItem(SCOUT_NOTES_KEY) || '[]');
        const safe = Array.isArray(list) ? list : [];
        const line = `Base Shell: ${shell.name} — Attack with ${shell.beater}`;
        const existing = safe.find((x) => String(x?.opponent || '').toLowerCase() === opp.toLowerCase());
        if (existing) {
          existing.defenseTendency = existing.defenseTendency ? `${existing.defenseTendency} | ${line}` : line;
          existing.updatedAt = new Date().toISOString();
        } else {
          safe.unshift({
            id: `scout_${Date.now()}`,
            opponent: opp,
            offenseTendency: '',
            defenseTendency: line,
            keyPlayers: '',
            counters: shell.beater,
            updatedAt: new Date().toISOString(),
          });
        }
        localStorage.setItem(SCOUT_NOTES_KEY, JSON.stringify(safe));
        callbacks.onScoutUpdated?.();
        callbacks.onNotify?.(`Pinned ${shell.name} to ${opp} Scout Book!`);
      } catch {
        // ignore
      }
    });

    document.getElementById('btn-v5-cov-png')?.addEventListener('click', () => {
      const c = document.getElementById('v5-cov-canvas');
      if (c) {
        downloadCanvasPng(c, `SidelineFamily-Coverage-${shell.id}.png`, () => {
          callbacks.onNotify?.('Exported Defensive Coverage Hot-Read PNG!');
        });
      }
    });
  };

  renderModal();
}

// ============================================================================
// 4. MULTI-PARENT "PRESS-BOX STAT CREW" SPLIT MODE (/api/press-box-crew)
// ============================================================================

function randomRoomCode(len = 6) {
  const chars = 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789';
  let out = '';
  for (let i = 0; i < len; i++) out += chars[Math.floor(Math.random() * chars.length)];
  return out;
}

function loadPressBoxConfig() {
  try {
    const p = JSON.parse(localStorage.getItem(PRESS_BOX_LOCAL_KEY) || '{}');
    return {
      roomCode: p.roomCode || randomRoomCode(6),
      spotterName: p.spotterName || 'Parent Spotter',
      role: p.role || 'defense',
      side: p.side || 'home',
    };
  } catch {
    return { roomCode: randomRoomCode(6), spotterName: 'Parent Spotter', role: 'defense', side: 'home' };
  }
}

function savePressBoxConfig(cfg) {
  try {
    localStorage.setItem(PRESS_BOX_LOCAL_KEY, JSON.stringify(cfg));
  } catch {
    // ignore
  }
}

let pressBoxTimer = null;

export function openPressBoxStatCrewModal(game, familyRoster, openModal, callbacks = {}) {
  if (pressBoxTimer) {
    clearInterval(pressBoxTimer);
    pressBoxTimer = null;
  }

  let cfg = loadPressBoxConfig();
  let selectedAthlete = '';
  let roomSnapshot = { spotters: [], events: [], rosterTotals: [] };
  let showQr = false;

  const fetchRoom = async () => {
    try {
      const r = await fetch(`/api/press-box-crew?room=${encodeURIComponent(cfg.roomCode)}`);
      if (r.ok) {
        roomSnapshot = await r.json();
      }
    } catch {
      // offline
    }
  };

  const postAction = async (action, eventObj = null) => {
    try {
      const r = await fetch('/api/press-box-crew', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          roomCode: cfg.roomCode,
          spotterName: cfg.spotterName,
          role: cfg.role,
          matchupLabel: `${game?.awayName || 'Away'} vs ${game?.homeName || 'Home'}`,
          action,
          event: eventObj,
        }),
      });
      if (r.ok) {
        roomSnapshot = await r.json();
      }
    } catch {
      callbacks.onNotify?.('Network unavailable — check connection for live Press-Box Crew sync.');
    }
    renderModal();
  };

  const renderModal = () => {
    const modalBackdrop = document.getElementById('modal-overachiever');
    if (modalBackdrop?.classList.contains('hidden')) {
      if (pressBoxTimer) clearInterval(pressBoxTimer);
      return;
    }

    const rosterForSide = (Array.isArray(familyRoster) ? familyRoster : []).filter(
      (p) => (p.side || 'home') === cfg.side
    );
    const shareUrl = `${window.location.origin}/?pressbox=${encodeURIComponent(cfg.roomCode)}`;
    const totals = Array.isArray(roomSnapshot.rosterTotals) ? roomSnapshot.rosterTotals : [];

    const html = `
      <div class="oa-modal-section" style="display:flex;flex-direction:column;gap:12px;">
        <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(145px,1fr));gap:8px;background:rgba(15,23,34,0.92);border:1px solid rgba(255,255,255,0.1);border-radius:12px;padding:12px;">
          <label style="display:flex;flex-direction:column;gap:3px;font-size:0.74rem;font-weight:800;color:#fcc934;">
            <span>PRESS-BOX ROOM CODE</span>
            <input id="inp-v5-pb-room" type="text" maxlength="10" value="${esc(cfg.roomCode)}" style="padding:7px 9px;border-radius:8px;background:#09111a;color:#fff;border:1px solid rgba(255,255,255,0.2);text-transform:uppercase;font-weight:900;" />
          </label>
          <label style="display:flex;flex-direction:column;gap:3px;font-size:0.74rem;font-weight:800;color:#93a5b8;">
            <span>YOUR SPOTTER NAME</span>
            <input id="inp-v5-pb-name" type="text" maxlength="26" value="${esc(cfg.spotterName)}" style="padding:7px 9px;border-radius:8px;background:#09111a;color:#fff;border:1px solid rgba(255,255,255,0.2);" />
          </label>
          <div style="display:flex;align-items:end;gap:6px;">
            <button id="btn-v5-pb-join" type="button" class="primary-btn" style="flex:1;padding:8px;">Sync Room</button>
            <button id="btn-v5-pb-qr" type="button" class="secondary-btn" style="padding:8px;">${showQr ? 'Hide QR' : 'QR'}</button>
          </div>
        </div>

        ${
          showQr
            ? `<div style="display:flex;flex-direction:column;align-items:center;padding:12px;border-radius:12px;background:rgba(15,23,34,0.92);">
                <div style="background:#fff;padding:10px;border-radius:10px;">${renderQrSvgMarkup(shareUrl, 148)}</div>
                <div style="font-size:0.78rem;color:#b6c4d4;margin-top:6px;">Have 2nd parent enter room code <strong>${esc(cfg.roomCode)}</strong> in Press-Box Stat Crew</div>
              </div>`
            : ''
        }

        <!-- Role & Team Switcher -->
        <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:8px;">
          <div style="display:flex;gap:6px;flex-wrap:wrap;">
            <button type="button" class="${cfg.role === 'defense' ? 'primary-btn' : 'secondary-btn'}" data-v5-pb-role="defense">Defense Logger (Tackles / Flags / Sacks)</button>
            <button type="button" class="${cfg.role === 'offense' ? 'primary-btn' : 'secondary-btn'}" data-v5-pb-role="offense">Offense Logger (Rush / Rec / TD)</button>
          </div>
          <div style="display:flex;gap:6px;">
            <button type="button" class="${cfg.side === 'away' ? 'primary-btn' : 'secondary-btn'}" data-v5-pb-side="away">${esc(game?.awayName || 'Away')}</button>
            <button type="button" class="${cfg.side === 'home' ? 'primary-btn' : 'secondary-btn'}" data-v5-pb-side="home">${esc(game?.homeName || 'Home')}</button>
          </div>
        </div>

        <!-- Athlete Selector + 1-Tap Stat Buttons -->
        <div style="background:rgba(15,23,34,0.92);border:1px solid rgba(255,255,255,0.1);border-radius:12px;padding:12px;display:flex;flex-direction:column;gap:8px;">
          <div style="display:flex;gap:8px;flex-wrap:wrap;align-items:center;">
            <input id="inp-v5-pb-athlete" type="text" maxlength="44" value="${esc(selectedAthlete)}" placeholder="Tap athlete below or type #Jersey / Name..." style="flex:1;min-width:170px;padding:8px 10px;border-radius:8px;background:#09111a;color:#fff;border:1px solid rgba(255,255,255,0.2);" />
            ${
              cfg.role === 'offense'
                ? `<input id="inp-v5-pb-yds" type="number" min="-30" max="105" value="6" style="width:76px;padding:8px;border-radius:8px;background:#09111a;color:#fff;border:1px solid rgba(255,255,255,0.2);" aria-label="Yards" />`
                : ''
            }
          </div>

          ${
            rosterForSide.length > 0
              ? `<div style="display:flex;gap:5px;flex-wrap:wrap;">
                  ${rosterForSide
                    .slice(0, 18)
                    .map((p) => {
                      const tag = p.jersey ? `#${p.jersey} ${p.name}` : p.name;
                      return `<button type="button" class="${selectedAthlete === tag ? 'primary-btn' : 'secondary-btn'}" style="padding:4px 9px;font-size:0.75rem;" data-v5-pb-pick="${esc(tag)}">${esc(tag)}</button>`;
                    })
                    .join('')}
                </div>`
              : ''
          }

          <div style="display:flex;gap:6px;flex-wrap:wrap;margin-top:4px;">
            ${
              cfg.role === 'defense'
                ? [
                    ['tackle', '+1 Solo Tackle'],
                    ['flag_pull', '+1 Flag Pull'],
                    ['tfl', '+1 TFL'],
                    ['sack', '+1 QB Sack'],
                    ['pbu', '+1 Pass Breakup'],
                    ['int', '+1 Interception'],
                    ['ff', '+1 Forced Fumble'],
                  ]
                    .map(
                      ([k, lbl]) =>
                        `<button type="button" class="primary-btn" style="padding:8px 11px;font-size:0.79rem;" data-v5-pb-stat="${k}">${esc(lbl)}</button>`
                    )
                    .join('')
                : [
                    ['rush', '+ Log Rush Carry'],
                    ['rec', '+ Log Reception'],
                    ['td', '+ Log Touchdown'],
                  ]
                    .map(
                      ([k, lbl]) =>
                        `<button type="button" class="primary-btn" style="padding:8px 11px;font-size:0.79rem;" data-v5-pb-stat="${k}">${esc(lbl)}</button>`
                    )
                    .join('')
            }
            <button id="btn-v5-pb-undo" type="button" class="secondary-btn">Undo My Last</button>
          </div>
        </div>

        <!-- Unified Official Merged Box Score -->
        <div style="background:rgba(15,23,34,0.92);border:1px solid rgba(255,255,255,0.1);border-radius:12px;padding:12px;overflow-x:auto;">
          <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:6px;flex-wrap:wrap;gap:8px;">
            <span style="font-size:0.75rem;font-weight:800;color:#50e39a;text-transform:uppercase;">
              MERGED PRESS-BOX INDIVIDUAL BOX SCORE (${totals.length} ATHLETES)
            </span>
            <div style="display:flex;gap:6px;">
              <button id="btn-v5-pb-csv" type="button" class="secondary-btn" style="padding:4px 9px;font-size:0.74rem;">Export .CSV</button>
              <button id="btn-v5-pb-clear" type="button" class="secondary-btn" style="padding:4px 9px;font-size:0.74rem;">Clear Room</button>
            </div>
          </div>
          ${
            totals.length === 0
              ? `<div style="font-size:0.81rem;color:var(--text-muted);">0 plays logged in room ${esc(cfg.roomCode)} — starts 100% blank until Offense or Defense spotters tap plays.</div>`
              : `<table style="width:100%;border-collapse:collapse;font-size:0.78rem;">
                  <thead>
                    <tr style="color:#93a5b8;text-align:left;border-bottom:1px solid rgba(255,255,255,0.1);">
                      <th style="padding:5px;">Athlete</th>
                      <th style="padding:5px;">Rush</th>
                      <th style="padding:5px;">Rec</th>
                      <th style="padding:5px;">TD</th>
                      <th style="padding:5px;">TKL / FLG</th>
                      <th style="padding:5px;">TFL / SCK</th>
                      <th style="padding:5px;">PBU / INT</th>
                    </tr>
                  </thead>
                  <tbody>
                    ${totals
                      .map(
                        (r) => `
                        <tr style="border-bottom:1px solid rgba(255,255,255,0.05);">
                          <td style="padding:5px;font-weight:800;color:#fff;">${esc(r.athlete)}</td>
                          <td style="padding:5px;">${r.rushCar ? `${r.rushCar}-${r.rushYds}y` : '—'}</td>
                          <td style="padding:5px;">${r.rec ? `${r.rec}-${r.recYds}y` : '—'}</td>
                          <td style="padding:5px;color:#fcc934;">${r.tds || '—'}</td>
                          <td style="padding:5px;">${r.tackles || r.flagPulls ? `${r.tackles}T / ${r.flagPulls}F` : '—'}</td>
                          <td style="padding:5px;">${r.tfl || r.sacks ? `${r.tfl} TFL / ${r.sacks} SK` : '—'}</td>
                          <td style="padding:5px;">${r.pbu || r.ints ? `${r.pbu} PBU / ${r.ints} INT` : '—'}</td>
                        </tr>
                      `
                      )
                      .join('')}
                  </tbody>
                </table>`
          }
        </div>
      </div>
    `;

    openModal('Multi-Parent Press-Box Stat Crew', `Room ${cfg.roomCode} • Live Offense + Defense Merger`, html);

    const syncHeaderInputs = () => {
      const rm = (document.getElementById('inp-v5-pb-room')?.value || '').trim().toUpperCase();
      const nm = (document.getElementById('inp-v5-pb-name')?.value || '').trim();
      if (rm) cfg.roomCode = rm;
      if (nm) cfg.spotterName = nm;
      savePressBoxConfig(cfg);
    };

    document.getElementById('btn-v5-pb-join')?.addEventListener('click', async () => {
      syncHeaderInputs();
      await fetchRoom();
      renderModal();
    });

    document.getElementById('btn-v5-pb-qr')?.addEventListener('click', () => {
      syncHeaderInputs();
      showQr = !showQr;
      renderModal();
    });

    document.querySelectorAll('[data-v5-pb-role]').forEach((b) => {
      b.addEventListener('click', () => {
        syncHeaderInputs();
        cfg.role = b.getAttribute('data-v5-pb-role') || 'defense';
        savePressBoxConfig(cfg);
        renderModal();
      });
    });

    document.querySelectorAll('[data-v5-pb-side]').forEach((b) => {
      b.addEventListener('click', () => {
        syncHeaderInputs();
        cfg.side = b.getAttribute('data-v5-pb-side') || 'home';
        savePressBoxConfig(cfg);
        renderModal();
      });
    });

    document.querySelectorAll('[data-v5-pb-pick]').forEach((b) => {
      b.addEventListener('click', () => {
        selectedAthlete = b.getAttribute('data-v5-pb-pick') || '';
        renderModal();
      });
    });

    document.querySelectorAll('[data-v5-pb-stat]').forEach((b) => {
      b.addEventListener('click', () => {
        syncHeaderInputs();
        const ath = (document.getElementById('inp-v5-pb-athlete')?.value || '').trim();
        if (!ath) {
          callbacks.onNotify?.('Select or type an athlete #Jersey / Name first.');
          return;
        }
        selectedAthlete = ath;
        const statType = b.getAttribute('data-v5-pb-stat') || 'tackle';
        const yds = Number(document.getElementById('inp-v5-pb-yds')?.value || 0);
        postAction('append', {
          id: `pb_${Date.now()}_${Math.random().toString(36).slice(2, 6)}`,
          side: cfg.side,
          athlete: ath,
          statType,
          yards: cfg.role === 'offense' ? yds : 0,
        });
      });
    });

    document.getElementById('btn-v5-pb-undo')?.addEventListener('click', () => {
      syncHeaderInputs();
      postAction('undo');
    });

    document.getElementById('btn-v5-pb-clear')?.addEventListener('click', () => {
      syncHeaderInputs();
      postAction('clear');
    });

    document.getElementById('btn-v5-pb-csv')?.addEventListener('click', () => {
      const header = 'Side,Athlete,RushCar,RushYds,Rec,RecYds,TD,Tackles,FlagPulls,TFL,Sacks,PBU,INT,ForcedFumbles';
      const rows = totals.map((r) =>
        [
          r.side,
          `"${String(r.athlete).replace(/"/g, '""')}"`,
          r.rushCar,
          r.rushYds,
          r.rec,
          r.recYds,
          r.tds,
          r.tackles,
          r.flagPulls,
          r.tfl,
          r.sacks,
          r.pbu,
          r.ints,
          r.forcedFumbles,
        ].join(',')
      );
      const blob = new Blob([[header, ...rows].join('\n')], { type: 'text/csv;charset=utf-8' });
      const url = URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = `SidelineFamily-PressBox-${cfg.roomCode}.csv`;
      document.body.appendChild(a);
      a.click();
      a.remove();
      setTimeout(() => URL.revokeObjectURL(url), 1500);
    });
  };

  renderModal();
  fetchRoom().then(() => renderModal());
  pressBoxTimer = setInterval(async () => {
    const modalBackdrop = document.getElementById('modal-overachiever');
    const titleText = document.getElementById('overachiever-modal-title')?.textContent || '';
    if (!modalBackdrop || modalBackdrop.classList.contains('hidden') || !titleText.includes('Press-Box Stat Crew')) {
      clearInterval(pressBoxTimer);
      pressBoxTimer = null;
      return;
    }
    await fetchRoom();
    renderModal();
  }, 6000);
}

// ============================================================================
// 5. LAMINATED COORDINATOR CALL SHEET & TWO-TEAM NUMERICAL SPOTTER CARD
// ============================================================================

const SITUATION_BUCKETS = [
  { id: 'openers', title: '1ST & 10 / SCRIPTED OPENERS', color: '#4FC3F7' },
  { id: 'third_short', title: '3RD & SHORT (1-3 YDS)', color: '#50E39A' },
  { id: 'third_long', title: '3RD & MEDIUM / LONG (7+ YDS)', color: '#FCC934' },
  { id: 'redzone', title: 'RED ZONE / NO-RUN ZONE', color: '#FF5C6C' },
  { id: 'two_pt', title: '2-POINT & GOAL-LINE PLAYS', color: '#C084FC' },
  { id: 'two_min', title: '2-MINUTE HURRY-UP CALLS', color: '#FB923C' },
];

function loadCallSheetMap(defaultFromWristband) {
  try {
    const raw = localStorage.getItem(CALL_SHEET_KEY);
    if (raw) {
      const parsed = JSON.parse(raw);
      if (parsed && typeof parsed === 'object') return parsed;
    }
  } catch {
    // ignore
  }
  return defaultFromWristband;
}

function saveCallSheetMap(map) {
  try {
    localStorage.setItem(CALL_SHEET_KEY, JSON.stringify(map));
  } catch {
    // ignore
  }
}

export function openCoordinatorCallSheetModal(game, familyRoster, openModal, callbacks = {}) {
  const wb = loadWebWristbandPlaybook();
  const wbNames = Array.isArray(wb) ? wb.map((p) => p?.title || p?.name || '').filter(Boolean) : [];
  const defaultSheet = {
    openers: wbNames.slice(0, 2).join('\n'),
    third_short: wbNames.slice(2, 3).join('\n'),
    third_long: wbNames.slice(3, 4).join('\n'),
    redzone: wbNames.slice(4, 5).join('\n'),
    two_pt: wbNames.slice(5, 6).join('\n'),
    two_min: '',
  };
  let sheet = loadCallSheetMap(defaultSheet);

  const sortNumerical = (side) =>
    (Array.isArray(familyRoster) ? familyRoster : [])
      .filter((p) => (p.side || 'home') === side)
      .slice()
      .sort((a, b) => (parseInt(a.jersey || '999', 10) || 999) - (parseInt(b.jersey || '999', 10) || 999));

  const renderModal = () => {
    const awayPlayers = sortNumerical('away');
    const homePlayers = sortNumerical('home');

    const html = `
      <div class="oa-modal-section" style="display:flex;flex-direction:column;gap:12px;">
        <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:8px;">
          <div style="font-size:0.8rem;color:var(--text-muted);">
            Organize real plays by down/distance &amp; export a 1-page Laminated Call Sheet + Numerical Jersey Spotter Card.
          </div>
          <div style="display:flex;gap:8px;flex-wrap:wrap;">
            <button id="btn-v5-cs-png" type="button" class="primary-btn">Export Laminated .PNG</button>
            <button id="btn-v5-cs-print" type="button" class="secondary-btn">Print 1-Page Sheet</button>
          </div>
        </div>

        <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(230px,1fr));gap:8px;">
          ${SITUATION_BUCKETS.map(
            (b) => `
              <div style="background:rgba(15,23,34,0.92);border:1px solid rgba(255,255,255,0.1);border-top:3px solid ${b.color};border-radius:10px;padding:10px;display:flex;flex-direction:column;gap:6px;">
                <div style="font-size:0.73rem;font-weight:900;color:${b.color};">${esc(b.title)}</div>
                <textarea rows="3" data-v5-cs-bucket="${b.id}" placeholder="Enter real play calls (one per line)..." style="width:100%;padding:7px;border-radius:7px;background:#081018;color:#fff;border:1px solid rgba(255,255,255,0.14);font-size:0.8rem;">${esc(sheet[b.id] || '')}</textarea>
              </div>
            `
          ).join('')}
        </div>

        <!-- Two-Team Numerical Roster Spotter Preview -->
        <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(240px,1fr));gap:10px;background:rgba(15,23,34,0.92);border:1px solid rgba(255,255,255,0.1);border-radius:12px;padding:12px;">
          <div>
            <div style="font-size:0.75rem;font-weight:800;color:#fcc934;margin-bottom:4px;">${esc(game?.awayName || 'AWAY')} NUMERICAL SPOTTER (${awayPlayers.length})</div>
            ${
              awayPlayers.length === 0
                ? `<div style="font-size:0.78rem;color:var(--text-muted);">No Away players in roster yet.</div>`
                : awayPlayers
                    .slice(0, 24)
                    .map(
                      (p) =>
                        `<div style="font-size:0.79rem;color:#e5eef8;padding:2px 0;"><strong style="color:#fcc934;display:inline-block;width:36px;">#${esc(p.jersey || '—')}</strong> ${esc(p.name)} <span style="color:#93a5b8;">(${esc(p.position || 'ATH')})</span></div>`
                    )
                    .join('')
            }
          </div>
          <div>
            <div style="font-size:0.75rem;font-weight:800;color:#50e39a;margin-bottom:4px;">${esc(game?.homeName || 'HOME')} NUMERICAL SPOTTER (${homePlayers.length})</div>
            ${
              homePlayers.length === 0
                ? `<div style="font-size:0.78rem;color:var(--text-muted);">No Home players in roster yet.</div>`
                : homePlayers
                    .slice(0, 24)
                    .map(
                      (p) =>
                        `<div style="font-size:0.79rem;color:#e5eef8;padding:2px 0;"><strong style="color:#50e39a;display:inline-block;width:36px;">#${esc(p.jersey || '—')}</strong> ${esc(p.name)} <span style="color:#93a5b8;">(${esc(p.position || 'ATH')})</span></div>`
                    )
                    .join('')
            }
          </div>
        </div>
      </div>
    `;

    openModal('Laminated Coordinator Call Sheet & Spotter', `${game?.awayName || 'Away'} vs ${game?.homeName || 'Home'}`, html);

    const syncBuckets = () => {
      document.querySelectorAll('[data-v5-cs-bucket]').forEach((ta) => {
        const k = ta.getAttribute('data-v5-cs-bucket');
        sheet[k] = ta.value;
      });
      saveCallSheetMap(sheet);
    };
    document.querySelectorAll('[data-v5-cs-bucket]').forEach((ta) => {
      ta.addEventListener('change', syncBuckets);
    });

    document.getElementById('btn-v5-cs-png')?.addEventListener('click', () => {
      syncBuckets();
      const out = document.createElement('canvas');
      out.width = 1400;
      out.height = 1000;
      const ctx = out.getContext('2d');
      ctx.fillStyle = '#070C12';
      ctx.fillRect(0, 0, out.width, out.height);

      ctx.fillStyle = '#101B29';
      ctx.fillRect(0, 0, out.width, 74);
      ctx.fillStyle = '#FCC934';
      ctx.fillRect(0, 0, 12, 74);
      ctx.font = '900 26px system-ui, sans-serif';
      ctx.fillText(
        `SIDELINE COORDINATOR CALL SHEET & SPOTTER  •  ${(game?.awayName || 'AWAY').toUpperCase()} VS ${(game?.homeName || 'HOME').toUpperCase()}`,
        30,
        46
      );

      // 6 Situational boxes (3x2)
      const bw = 430;
      const bh = 230;
      SITUATION_BUCKETS.forEach((b, idx) => {
        const col = idx % 3;
        const row = Math.floor(idx / 3);
        const x = 30 + col * (bw + 25);
        const y = 96 + row * (bh + 20);
        ctx.fillStyle = '#0E1723';
        ctx.fillRect(x, y, bw, bh);
        ctx.fillStyle = b.color;
        ctx.fillRect(x, y, bw, 6);
        ctx.font = '800 16px system-ui, sans-serif';
        ctx.fillText(b.title, x + 14, y + 30);

        const lines = String(sheet[b.id] || '')
          .split(/\r?\n/)
          .map((s) => s.trim())
          .filter(Boolean);
        ctx.font = '700 16px system-ui, sans-serif';
        ctx.fillStyle = lines.length ? '#FFFFFF' : 'rgba(255,255,255,0.3)';
        if (lines.length === 0) {
          ctx.fillText('—', x + 14, y + 64);
        } else {
          lines.slice(0, 6).forEach((ln, li) => {
            ctx.fillText(`${li + 1}. ${ln.slice(0, 40)}`, x + 14, y + 62 + li * 27);
          });
        }
      });

      // Bottom numerical spotter strip
      const sy = 606;
      ctx.fillStyle = '#0E1723';
      ctx.fillRect(30, sy, out.width - 60, 366);
      ctx.font = '800 17px system-ui, sans-serif';
      ctx.fillStyle = '#FCC934';
      ctx.fillText(`${(game?.awayName || 'AWAY').toUpperCase()} NUMERICAL ROSTER`, 50, sy + 32);
      ctx.fillStyle = '#50E39A';
      ctx.fillText(`${(game?.homeName || 'HOME').toUpperCase()} NUMERICAL ROSTER`, 720, sy + 32);

      ctx.font = '700 15px monospace';
      ctx.fillStyle = '#E5EEF8';
      awayPlayers.slice(0, 18).forEach((p, i) => {
        const colOffset = i >= 9 ? 320 : 0;
        const rowIdx = i % 9;
        ctx.fillText(`#${String(p.jersey || '-').padEnd(3)} ${String(p.name).slice(0, 18)} (${p.position || 'ATH'})`, 50 + colOffset, sy + 64 + rowIdx * 31);
      });
      homePlayers.slice(0, 18).forEach((p, i) => {
        const colOffset = i >= 9 ? 320 : 0;
        const rowIdx = i % 9;
        ctx.fillText(`#${String(p.jersey || '-').padEnd(3)} ${String(p.name).slice(0, 18)} (${p.position || 'ATH'})`, 720 + colOffset, sy + 64 + rowIdx * 31);
      });

      downloadCanvasPng(out, `SidelineFamily-CallSheet-${Date.now()}.png`, () => {
        callbacks.onNotify?.('Exported Laminated Coordinator Call Sheet & Spotter PNG!');
      });
    });

    document.getElementById('btn-v5-cs-print')?.addEventListener('click', () => {
      syncBuckets();
      const w = window.open('', '_blank', 'width=980,height=760');
      if (!w) return;
      w.document.write(`<!DOCTYPE html><html><head><title>Sideline Call Sheet</title>
        <style>
          body{font-family:system-ui,sans-serif;margin:18px;color:#111;}
          h1{font-size:18px;margin:0 0 10px;border-bottom:2px solid #111;padding-bottom:6px;}
          .grid{display:grid;grid-template-columns:repeat(3,1fr);gap:10px;margin-bottom:14px;}
          .box{border:1.5px solid #222;border-radius:6px;padding:8px;min-height:110px;}
          .box h3{margin:0 0 6px;font-size:12px;text-transform:uppercase;}
          .spot{display:grid;grid-template-columns:1fr 1fr;gap:14px;border-top:2px solid #111;padding-top:10px;font-size:12px;}
        </style></head><body>
        <h1>${esc(game?.awayName || 'Away')} vs ${esc(game?.homeName || 'Home')} — Coordinator Call Sheet &amp; Spotter</h1>
        <div class="grid">
          ${SITUATION_BUCKETS.map(
            (b) => `<div class="box"><h3>${esc(b.title)}</h3><div style="white-space:pre-wrap;font-size:12px;">${esc(sheet[b.id] || '—')}</div></div>`
          ).join('')}
        </div>
        <div class="spot">
          <div><strong>${esc(game?.awayName || 'Away')} Spotter</strong><br/>${
            awayPlayers.map((p) => `#${esc(p.jersey || '—')} ${esc(p.name)} (${esc(p.position)})`).join('<br/>') || '—'
          }</div>
          <div><strong>${esc(game?.homeName || 'Home')} Spotter</strong><br/>${
            homePlayers.map((p) => `#${esc(p.jersey || '—')} ${esc(p.name)} (${esc(p.position)})`).join('<br/>') || '—'
          }</div>
        </div>
        <script>window.onload=()=>window.print();</script>
      </body></html>`);
      w.document.close();
    });
  };

  renderModal();
}

// ============================================================================
// 6. LIVE HUB MOMENTUM SPARKLINES & POSTSEASON / BOWL MATCHUP TV CENTER
// ============================================================================

export function renderGameMomentumSparklineSvg(gameItem, scoringPlays = []) {
  const plays = Array.isArray(scoringPlays) ? scoringPlays : [];
  const pts = [{ diff: 0, label: '0-0' }];
  for (const sp of plays) {
    const as = Number(sp?.awayScore ?? 0);
    const hs = Number(sp?.homeScore ?? 0);
    pts.push({ diff: hs - as, label: `${as}-${hs}` });
  }
  if (pts.length === 1 && gameItem && gameItem.state !== 'pre') {
    pts.push({
      diff: Number(gameItem.homeScore || 0) - Number(gameItem.awayScore || 0),
      label: `${gameItem.awayScore || 0}-${gameItem.homeScore || 0}`,
    });
  }

  const maxAbs = Math.max(7, ...pts.map((p) => Math.abs(p.diff)));
  const W = 520;
  const H = 96;
  const midY = H / 2;
  const padX = 16;
  const spanW = W - padX * 2;

  const coords = pts.map((p, idx) => {
    const x = padX + (pts.length === 1 ? 0 : (idx / (pts.length - 1)) * spanW);
    const y = midY - (p.diff / maxAbs) * (H * 0.38);
    return `${x.toFixed(1)},${y.toFixed(1)}`;
  });
  if (coords.length === 1) {
    coords.push(`${(W - padX).toFixed(1)},${midY.toFixed(1)}`);
  }

  const homeHex = /^#[0-9A-Fa-f]{6}$/.test(gameItem?.homeColorHex || '') ? gameItem.homeColorHex : '#50E39A';
  const awayHex = /^#[0-9A-Fa-f]{6}$/.test(gameItem?.awayColorHex || '') ? gameItem.awayColorHex : '#FCC934';
  const latestDiff = pts[pts.length - 1].diff;
  const strokeHex = latestDiff >= 0 ? homeHex : awayHex;

  return `
    <div class="gc-section-box" style="margin-bottom:10px;">
      <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:4px;">
        <span class="pro-command-kicker" style="margin:0;">REAL-TIME SCORING MOMENTUM SWINGS</span>
        <span style="font-size:0.74rem;font-weight:800;color:#fcc934;">
          ${
            plays.length === 0 && gameItem?.state === 'pre'
              ? 'Kickoff Baseline (0-0)'
              : latestDiff === 0
                ? 'Even Momentum (Tied)'
                : `${esc(latestDiff > 0 ? gameItem?.homeAbbrev || 'HOME' : gameItem?.awayAbbrev || 'AWAY')} +${Math.abs(latestDiff)} Swing`
          }
        </span>
      </div>
      <svg viewBox="0 0 ${W} ${H}" width="100%" height="84" style="background:rgba(7,15,24,0.88);border-radius:10px;border:1px solid rgba(255,255,255,0.08);">
        <line x1="${padX}" y1="${midY}" x2="${W - padX}" y2="${midY}" stroke="rgba(255,255,255,0.18)" stroke-dasharray="4 4" stroke-width="1.2" />
        <text x="6" y="15" fill="${esc(homeHex)}" font-size="10" font-weight="800">${esc(gameItem?.homeAbbrev || 'HOM')}</text>
        <text x="6" y="${H - 7}" fill="${esc(awayHex)}" font-size="10" font-weight="800">${esc(gameItem?.awayAbbrev || 'AWY')}</text>
        <polyline fill="none" stroke="${esc(strokeHex)}" stroke-width="3" stroke-linecap="round" stroke-linejoin="round" points="${coords.join(' ')}" />
      </svg>
    </div>
  `;
}

export async function openPostseasonBowlCenterModal(openModal, callbacks = {}) {
  let activeMode = 'bowls'; // 'bowls' | 'nfl_post'
  let games = [];
  let loading = true;

  const loadFeed = async () => {
    loading = true;
    render();
    try {
      const qs =
        activeMode === 'bowls'
          ? 'league=college-football&mode=bowls'
          : 'league=nfl&seasontype=3&week=1';
      const r = await fetch(`/api/live-scoreboard?${qs}`);
      const d = r.ok ? await r.json() : { games: [] };
      games = Array.isArray(d?.games) ? d.games : [];
    } catch {
      games = [];
    }
    loading = false;
    render();
  };

  const render = () => {
    const html = `
      <div class="oa-modal-section" style="display:flex;flex-direction:column;gap:10px;">
        <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:8px;">
          <div style="display:flex;gap:6px;">
            <button type="button" class="${activeMode === 'bowls' ? 'primary-btn' : 'secondary-btn'}" data-v5-bowl-tab="bowls">NCAA Bowls &amp; CFP</button>
            <button type="button" class="${activeMode === 'nfl_post' ? 'primary-btn' : 'secondary-btn'}" data-v5-bowl-tab="nfl_post">NFL Postseason</button>
          </div>
          <span style="font-size:0.76rem;color:#93a5b8;font-weight:700;">${loading ? 'Fetching live slate...' : `${games.length} real postseason matchups`}</span>
        </div>

        <div style="display:flex;flex-direction:column;gap:8px;max-height:52vh;overflow-y:auto;">
          ${
            loading
              ? `<div style="padding:18px;text-align:center;color:var(--text-muted);">Loading live ESPN postseason &amp; bowl pairings...</div>`
              : games.length === 0
                ? `<div style="padding:18px;text-align:center;color:var(--text-muted);">No published games returned on this postseason window right now.</div>`
                : games
                    .map(
                      (g) => `
                      <div style="padding:11px 12px;border-radius:12px;background:rgba(15,23,34,0.92);border:1px solid rgba(255,255,255,0.1);display:flex;justify-content:space-between;align-items:center;gap:10px;flex-wrap:wrap;">
                        <div style="min-width:190px;flex:1;">
                          <div style="font-size:0.71rem;font-weight:800;color:#fcc934;text-transform:uppercase;">
                            ${esc(g.eventHeadline || (g.league === 'nfl' ? 'NFL POSTSEASON' : 'COLLEGE BOWL / CFP'))}
                            ${g.broadcast ? ` &bull; TV: ${esc(g.broadcast)}` : ''}
                          </div>
                          <div style="font-size:0.92rem;font-weight:800;color:#fff;margin-top:3px;">
                            ${g.awayRank ? `#${g.awayRank} ` : ''}${esc(g.awayName)} ${g.awayRecord ? `(${esc(g.awayRecord)})` : ''}
                            <span style="color:#93a5b8;">vs</span>
                            ${g.homeRank ? `#${g.homeRank} ` : ''}${esc(g.homeName)} ${g.homeRecord ? `(${esc(g.homeRecord)})` : ''}
                          </div>
                          <div style="font-size:0.75rem;color:#93a5b8;margin-top:2px;">${esc(g.statusDetail || '')}</div>
                        </div>
                        <div style="text-align:right;">
                          <div style="font-family:monospace;font-size:1.15rem;font-weight:900;color:#50e39a;">
                            ${g.state === 'pre' ? 'UPCOMING' : `${g.awayScore} - ${g.homeScore}`}
                          </div>
                        </div>
                      </div>
                    `
                    )
                    .join('')
          }
        </div>
      </div>
    `;

    openModal('Postseason & Bowl Matchup TV Center', '100% Live ESPN Postseason Pairings & TV Windows', html);

    document.querySelectorAll('[data-v5-bowl-tab]').forEach((b) => {
      b.addEventListener('click', () => {
        activeMode = b.getAttribute('data-v5-bowl-tab') || 'bowls';
        loadFeed();
      });
    });
  };

  loadFeed();
  if (typeof callbacks.onOpened === 'function') callbacks.onOpened();
}
