// Sideline Family V8.3 (Wave 21 — Priority #4: Pixel Watch 4 Standalone Sideline Superpowers + Phone/Web Companion):
// 1. Wrist Substitution Rotation Timer & Auto-Buzzer (2m/3m/4m/5m Auto-Loop Platoon A/B/C Haptic Buzzer)
// 2. Watch 4 Giant Full-Screen 1•2•3•4 Down-Box Mode (Sunlight-Proof Referee & Chain-Gang Down Indicator)
// 3. Rotating-Crown Penalty Enforcement Spot Calculator (5/10/15-Yd + Automatic Half-the-Distance Math & Live Apply)
// 4. Wrist 60s/30s Timeout Huddle Countdown (Automatic 0:15 Huddle-Break Warning Whistle + Team TO Deduction)
// 5. Watch 4 Live Score & Red-Zone Haptics for ★ Favorite Teams (Live Scoreboard Scan + Haptic Pattern Tester)
// 6. Glove-Tap Quick Rush/Pass Snap Counter (Cold-Weather Giant Tap Targets + Per-Down Run/Pass % Tendency)
// 7. 4-Quarter Marathon Turf Battery-Saver Mode (Pure #000000 True-Black OLED + Eco Sync Throttle)
// Strictly zero artificial/pre-populated numbers or automatic Google Calendar writes.

import { getLevelById } from './presets.js';

const V83_SUB_BUZZER_KEY = 'sideline_v83_sub_rotation_buzzer_v1';
const V83_FAV_HAPTICS_KEY = 'sideline_v83_fav_team_haptics_v1';
const V83_RUSH_PASS_KEY = 'sideline_v83_glove_rush_pass_v1';
const V83_BATTERY_SAVER_KEY = 'sideline_v83_marathon_battery_v1';

let activeSubIntervalId = null;
let activeTimeoutIntervalId = null;

function esc(val) {
  return String(val ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;');
}

function loadJson(key, fallback) {
  try {
    const v = JSON.parse(localStorage.getItem(key) || 'null');
    return v ?? fallback;
  } catch {
    return fallback;
  }
}

function saveJson(key, val) {
  try {
    localStorage.setItem(key, JSON.stringify(val));
  } catch {
    // ignore storage quota errors
  }
}

function fmtClock(sec) {
  const s = Math.max(0, Math.floor(Number(sec) || 0));
  const m = Math.floor(s / 60);
  const r = s % 60;
  return `${m}:${String(r).padStart(2, '0')}`;
}

function buzzPattern(pattern) {
  if (typeof navigator !== 'undefined' && typeof navigator.vibrate === 'function') {
    try {
      navigator.vibrate(pattern);
    } catch {
      // ignore unsupported
    }
  }
}

export function applySavedMarathonBatteryMode() {
  const st = loadJson(V83_BATTERY_SAVER_KEY, {
    oledTrueBlack: false,
    ecoSync: false,
    reducedGlow: false,
  });
  let styleEl = document.getElementById('sideline-v83-marathon-oled-style');
  if (st.oledTrueBlack || st.reducedGlow) {
    if (!styleEl) {
      styleEl = document.createElement('style');
      styleEl.id = 'sideline-v83-marathon-oled-style';
      document.head.appendChild(styleEl);
    }
    styleEl.textContent = `
      ${
        st.oledTrueBlack
          ? `body, .app-shell, .modal-card, .scorebug-card, .panel-card { background: #000000 !important; }`
          : ''
      }
      ${
        st.reducedGlow
          ? `* { box-shadow: none !important; text-shadow: none !important; }`
          : ''
      }
    `;
  } else if (styleEl) {
    styleEl.remove();
  }
  return st;
}

// ============================================================================
// 1. WRIST SUBSTITUTION ROTATION TIMER & AUTO-BUZZER
// ============================================================================

const PLATOON_NAMES = ['Platoon A (Starters)', 'Platoon B (Rotation)', 'Platoon C (Ironman / MPR)'];

export function openWristSubRotationBuzzerModal(openModal, opts = {}) {
  if (activeSubIntervalId) {
    clearInterval(activeSubIntervalId);
    activeSubIntervalId = null;
  }

  const st = loadJson(V83_SUB_BUZZER_KEY, {
    presetSec: 180,
    remainingSec: 180,
    autoLoop: true,
    platoonIdx: 0,
    completedRotations: 0,
  });
  let running = false;

  const render = () => {
    const curPlatoon = PLATOON_NAMES[st.platoonIdx % PLATOON_NAMES.length];
    const nextPlatoon = PLATOON_NAMES[(st.platoonIdx + 1) % PLATOON_NAMES.length];

    const html = `
      <div class="oa-modal-section" style="display:flex;flex-direction:column;gap:11px;">
        <div style="padding:14px;border-radius:16px;background:rgba(12,20,30,0.96);border:2px solid #50e39a;display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:10px;">
          <div>
            <div style="font-size:0.72rem;font-weight:900;color:#50e39a;letter-spacing:0.08em;">WATCH 4 WRIST SUBSTITUTION ROTATION AUTO-BUZZER</div>
            <div style="font-size:1.1rem;font-weight:900;color:#fff;">On Field: ${esc(curPlatoon)}</div>
            <div style="font-size:0.78rem;color:#fcc934;">On Deck Next: ${esc(nextPlatoon)} • Completed Rotations: ${st.completedRotations}</div>
          </div>
          <div id="v83-sub-clock-readout" style="font-size:2.35rem;font-weight:900;color:${
            running ? '#50e39a' : '#fcc934'
          };font-variant-numeric:tabular-nums;">${fmtClock(st.remainingSec)}</div>
        </div>

        <div style="display:flex;gap:7px;flex-wrap:wrap;">
          ${[120, 180, 240, 300]
            .map(
              (sec) => `
            <button type="button" data-v83-sub-preset="${sec}" class="${
                st.presetSec === sec ? 'primary-btn' : 'secondary-btn'
              }" style="flex:1;min-width:70px;padding:8px 10px;font-weight:800;">${sec / 60}:00 Sub</button>`
            )
            .join('')}
        </div>

        <div style="display:flex;gap:8px;flex-wrap:wrap;">
          <button id="v83-btn-sub-toggle" type="button" class="primary-btn" style="flex:1.4;padding:11px 14px;font-weight:900;">${
            running ? '⏸ Pause Rotation Timer' : '▶ Start Auto-Buzzer'
          }</button>
          <button id="v83-btn-sub-rotate-now" type="button" class="secondary-btn" style="flex:1;padding:11px 12px;font-weight:800;border-color:#fcc934;color:#fcc934;">🔄 Rotate Platoon Now</button>
          <button id="v83-btn-sub-reset" type="button" class="secondary-btn" style="padding:11px 12px;">Reset</button>
        </div>

        <label style="display:flex;align-items:center;gap:8px;padding:10px 12px;border-radius:12px;background:rgba(255,255,255,0.04);color:#e2e8f0;font-size:0.83rem;cursor:pointer;">
          <input id="v83-chk-sub-autoloop" type="checkbox" ${st.autoLoop ? 'checked' : ''} />
          <span><strong>Auto-Loop Next Platoon at 0:00</strong> — Fires double wrist buzz &amp; immediately restarts countdown for next group</span>
        </label>
      </div>
    `;

    openModal('Wrist Substitution Rotation Auto-Buzzer', html);

    document.querySelectorAll('[data-v83-sub-preset]').forEach((b) => {
      b.addEventListener('click', () => {
        running = false;
        if (activeSubIntervalId) {
          clearInterval(activeSubIntervalId);
          activeSubIntervalId = null;
        }
        const sec = Number(b.getAttribute('data-v83-sub-preset') || 180);
        st.presetSec = sec;
        st.remainingSec = sec;
        saveJson(V83_SUB_BUZZER_KEY, st);
        render();
      });
    });

    document.getElementById('v83-chk-sub-autoloop')?.addEventListener('change', (e) => {
      st.autoLoop = Boolean(e.target.checked);
      saveJson(V83_SUB_BUZZER_KEY, st);
    });

    document.getElementById('v83-btn-sub-rotate-now')?.addEventListener('click', () => {
      st.platoonIdx = (st.platoonIdx + 1) % PLATOON_NAMES.length;
      st.completedRotations += 1;
      st.remainingSec = st.presetSec;
      saveJson(V83_SUB_BUZZER_KEY, st);
      buzzPattern([80, 60, 120]);
      if (typeof opts.onPlayHorn === 'function') opts.onPlayHorn();
      if (typeof opts.onNotify === 'function') {
        opts.onNotify(`Rotated to ${PLATOON_NAMES[st.platoonIdx]}`);
      }
      render();
    });

    document.getElementById('v83-btn-sub-reset')?.addEventListener('click', () => {
      running = false;
      if (activeSubIntervalId) {
        clearInterval(activeSubIntervalId);
        activeSubIntervalId = null;
      }
      st.remainingSec = st.presetSec;
      st.completedRotations = 0;
      st.platoonIdx = 0;
      saveJson(V83_SUB_BUZZER_KEY, st);
      render();
    });

    document.getElementById('v83-btn-sub-toggle')?.addEventListener('click', () => {
      running = !running;
      if (activeSubIntervalId) {
        clearInterval(activeSubIntervalId);
        activeSubIntervalId = null;
      }
      if (running) {
        activeSubIntervalId = setInterval(() => {
          const el = document.getElementById('v83-sub-clock-readout');
          if (!el) {
            clearInterval(activeSubIntervalId);
            activeSubIntervalId = null;
            return;
          }
          if (st.remainingSec > 0) {
            st.remainingSec -= 1;
            el.textContent = fmtClock(st.remainingSec);
          }
          if (st.remainingSec <= 0) {
            st.completedRotations += 1;
            st.platoonIdx = (st.platoonIdx + 1) % PLATOON_NAMES.length;
            buzzPattern([110, 70, 110, 70, 180]);
            if (typeof opts.onPlayHorn === 'function') opts.onPlayHorn();
            if (typeof opts.onNotify === 'function') {
              opts.onNotify(`🔄 SUB ROTATION BUZZER: Send in ${PLATOON_NAMES[st.platoonIdx]}!`);
            }
            if (st.autoLoop) {
              st.remainingSec = st.presetSec;
              saveJson(V83_SUB_BUZZER_KEY, st);
              render();
            } else {
              running = false;
              clearInterval(activeSubIntervalId);
              activeSubIntervalId = null;
              st.remainingSec = st.presetSec;
              saveJson(V83_SUB_BUZZER_KEY, st);
              render();
            }
          }
        }, 1000);
      }
      render();
    });
  };

  render();
}

// ============================================================================
// 2. GIANT FULL-SCREEN 1 • 2 • 3 • 4 DOWN-BOX MODE
// ============================================================================

export function openGiantDownBoxModeModal(game, openModal, opts = {}) {
  const lvl = getLevelById(game?.levelId);

  const render = () => {
    const down = Math.max(1, Math.min(4, Number(game?.down || 1)));
    const ytg = Math.max(1, Number(game?.yardsToGo || 10));
    const possName =
      game?.possession === 'away' ? game?.awayName || 'AWAY' : game?.homeName || 'HOME';
    const downColor = down === 4 ? '#ff5c6c' : down === 3 ? '#fcc934' : '#50e39a';

    const html = `
      <div class="oa-modal-section" style="display:flex;flex-direction:column;gap:12px;">
        <div id="v83-giant-downbox-tap" style="padding:20px 16px;border-radius:22px;background:#000000;border:4px solid ${downColor};text-align:center;cursor:pointer;user-select:none;">
          <div style="font-size:0.78rem;font-weight:900;letter-spacing:0.14em;color:#94a3b8;">SUNLIGHT DOWN-BOX  •  TAP GIANT NUMBER FOR NEXT DOWN</div>
          <div style="font-size:8.4rem;line-height:0.95;font-weight:900;color:${downColor};font-variant-numeric:tabular-nums;margin:8px 0;">${down}</div>
          <div style="font-size:1.35rem;font-weight:900;color:#ffffff;">${
            down === 1 ? '1ST' : down === 2 ? '2ND' : down === 3 ? '3RD' : '4TH'
          } &amp; ${ytg}  •  BALL ON ${Number(game?.ballOn || 25)}</div>
          <div style="font-size:0.86rem;font-weight:800;color:#fcc934;margin-top:4px;">POSSESSION: ${esc(possName)}</div>
        </div>

        <div style="display:grid;grid-template-columns:repeat(4,1fr);gap:8px;">
          ${[1, 2, 3, 4]
            .map(
              (d) => `
            <button type="button" data-v83-set-down="${d}" class="${
                down === d ? 'primary-btn' : 'secondary-btn'
              }" style="padding:12px 0;font-size:1.25rem;font-weight:900;">${d}</button>`
            )
            .join('')}
        </div>

        <div style="display:flex;gap:8px;flex-wrap:wrap;">
          <button id="v83-btn-down-first" type="button" class="primary-btn" style="flex:1;padding:11px 12px;font-weight:900;">1ST DOWN RESET</button>
          <button id="v83-btn-down-flip" type="button" class="secondary-btn" style="flex:1;padding:11px 12px;font-weight:800;">⇄ Flip Possession</button>
        </div>
      </div>
    `;

    openModal('Watch 4 Giant 1•2•3•4 Down-Box Mode', html);

    const commit = () => {
      if (typeof opts.onApplyState === 'function') opts.onApplyState();
      buzzPattern([25]);
      render();
    };

    document.getElementById('v83-giant-downbox-tap')?.addEventListener('click', () => {
      if (game.down < 4) {
        game.down += 1;
      } else {
        game.possession = game.possession === 'away' ? 'home' : 'away';
        game.down = 1;
        game.yardsToGo = lvl?.firstDownYards || 10;
      }
      commit();
    });

    document.querySelectorAll('[data-v83-set-down]').forEach((b) => {
      b.addEventListener('click', () => {
        game.down = Number(b.getAttribute('data-v83-set-down') || 1);
        commit();
      });
    });

    document.getElementById('v83-btn-down-first')?.addEventListener('click', () => {
      game.down = 1;
      game.yardsToGo = lvl?.firstDownYards || 10;
      commit();
    });

    document.getElementById('v83-btn-down-flip')?.addEventListener('click', () => {
      game.possession = game.possession === 'away' ? 'home' : 'away';
      game.down = 1;
      game.yardsToGo = lvl?.firstDownYards || 10;
      commit();
    });
  };

  render();
}

// ============================================================================
// 3. ROTATING-CROWN PENALTY ENFORCEMENT SPOT CALCULATOR (WITH HALF-DISTANCE)
// ============================================================================

export function openCrownPenaltySpotCalculatorModal(game, openModal, opts = {}) {
  const fieldLen = Math.max(40, Number(game?.fieldLength || 100));
  const state = {
    against: 'offense',
    yards: 5,
    spotDeltaFromLos: 0,
    lossOfDown: false,
    autoFirstDown: false,
  };

  const computeOutcome = () => {
    const awayBall = game?.possession === 'away';
    const los = Math.max(1, Math.min(fieldLen - 1, Number(game?.ballOn || 25)));
    const enfSpot = Math.max(
      1,
      Math.min(fieldLen - 1, awayBall ? los + state.spotDeltaFromLos : los - state.spotDeltaFromLos)
    );

    // Distance toward the penalized goal line
    let distToTargetGoal;
    let movePositiveDir;
    if (state.against === 'offense') {
      // Moves backward toward offense's own goal line
      distToTargetGoal = awayBall ? enfSpot : fieldLen - enfSpot;
      movePositiveDir = !awayBall;
    } else {
      // Moves forward toward defense's goal line
      distToTargetGoal = awayBall ? fieldLen - enfSpot : enfSpot;
      movePositiveDir = awayBall;
    }

    const halfDistanceTriggered = state.yards * 2 >= distToTargetGoal;
    const appliedYards = halfDistanceTriggered
      ? Math.max(1, Math.floor(distToTargetGoal / 2))
      : state.yards;

    const nextSpot = Math.max(
      1,
      Math.min(fieldLen - 1, enfSpot + (movePositiveDir ? appliedYards : -appliedYards))
    );

    const netGainForOffense = awayBall ? nextSpot - los : los - nextSpot;
    let nextDown = Math.max(1, Math.min(4, Number(game?.down || 1)));
    let nextYtg = Math.max(1, Number(game?.yardsToGo || 10) - netGainForOffense);
    let turnoverOnDowns = false;

    if (state.against === 'defense' && (state.autoFirstDown || netGainForOffense >= Number(game?.yardsToGo || 10))) {
      nextDown = 1;
      const distGoal = awayBall ? fieldLen - nextSpot : nextSpot;
      nextYtg = Math.min(10, distGoal);
    } else if (state.against === 'offense' && state.lossOfDown) {
      if (nextDown >= 4) {
        turnoverOnDowns = true;
        nextDown = 1;
        nextYtg = 10;
      } else {
        nextDown += 1;
      }
    }

    return {
      los,
      enfSpot,
      halfDistanceTriggered,
      appliedYards,
      nextSpot,
      nextDown,
      nextYtg,
      turnoverOnDowns,
    };
  };

  const render = () => {
    const out = computeOutcome();

    const html = `
      <div class="oa-modal-section" style="display:flex;flex-direction:column;gap:11px;">
        <div style="padding:13px;border-radius:15px;background:rgba(15,23,34,0.96);border:2px solid #fcc934;">
          <div style="font-size:0.72rem;font-weight:900;color:#fcc934;letter-spacing:0.08em;">CROWN PENALTY ENFORCEMENT &amp; HALF-DISTANCE CALCULATOR</div>
          <div style="font-size:1.18rem;font-weight:900;color:#fff;margin-top:2px;">
            Spot ${out.los} yd ➔ <span style="color:#50e39a;">${out.nextSpot} yd</span> (${
      state.against === 'offense' ? '-' : '+'
    }${out.appliedYards} yds${out.halfDistanceTriggered ? ' • HALF-THE-DISTANCE' : ''})
          </div>
          <div style="font-size:0.8rem;color:#cbd5e1;margin-top:2px;">
            Result: ${
              out.turnoverOnDowns
                ? 'Turnover on Downs (1st & 10)'
                : `Down ${out.nextDown} & ${out.nextYtg}`
            } • Enforcement Basis Spot: ${out.enfSpot} yd
          </div>
        </div>

        <div style="display:flex;gap:8px;">
          <button type="button" data-v83-pen-side="offense" class="${
            state.against === 'offense' ? 'primary-btn' : 'secondary-btn'
          }" style="flex:1;padding:9px;font-weight:800;">Against Offense</button>
          <button type="button" data-v83-pen-side="defense" class="${
            state.against === 'defense' ? 'primary-btn' : 'secondary-btn'
          }" style="flex:1;padding:9px;font-weight:800;">Against Defense</button>
        </div>

        <div style="display:flex;gap:8px;">
          ${[5, 10, 15]
            .map(
              (yd) => `
            <button type="button" data-v83-pen-yds="${yd}" class="${
                state.yards === yd ? 'primary-btn' : 'secondary-btn'
              }" style="flex:1;padding:9px;font-weight:900;">${yd} Yards</button>`
            )
            .join('')}
        </div>

        <div style="display:flex;align-items:center;justify-content:space-between;gap:8px;padding:10px 12px;border-radius:12px;background:rgba(13,21,32,0.9);border:1px solid rgba(255,255,255,0.1);">
          <span style="font-size:0.82rem;color:#e2e8f0;font-weight:700;">Spot of Foul Offset from LOS: <strong>${
            state.spotDeltaFromLos >= 0 ? `+${state.spotDeltaFromLos}` : state.spotDeltaFromLos
          } yds</strong></span>
          <div style="display:flex;gap:6px;">
            <button id="v83-pen-spot-minus" type="button" class="secondary-btn" style="padding:5px 10px;">-1 yd</button>
            <button id="v83-pen-spot-zero" type="button" class="secondary-btn" style="padding:5px 10px;">LOS (0)</button>
            <button id="v83-pen-spot-plus" type="button" class="secondary-btn" style="padding:5px 10px;">+1 yd</button>
          </div>
        </div>

        <div style="display:flex;gap:8px;flex-wrap:wrap;">
          <label style="flex:1;min-width:160px;display:flex;align-items:center;gap:7px;padding:9px 11px;border-radius:11px;background:rgba(255,255,255,0.04);color:#e2e8f0;font-size:0.8rem;">
            <input id="v83-chk-loss-down" type="checkbox" ${state.lossOfDown ? 'checked' : ''} />
            <span>Loss of Down (Grounding / Illegal Pass)</span>
          </label>
          <label style="flex:1;min-width:160px;display:flex;align-items:center;gap:7px;padding:9px 11px;border-radius:11px;background:rgba(255,255,255,0.04);color:#e2e8f0;font-size:0.8rem;">
            <input id="v83-chk-auto-first" type="checkbox" ${state.autoFirstDown ? 'checked' : ''} />
            <span>Automatic 1st Down (Roughing / DPI)</span>
          </label>
        </div>

        <button id="v83-btn-apply-pen-calc" type="button" class="primary-btn" style="padding:11px 14px;font-weight:900;">Enforce Penalty on Live Chains (${out.nextSpot} Yd Line)</button>
      </div>
    `;

    openModal('Penalty Enforcement Spot Calculator', html);

    document.querySelectorAll('[data-v83-pen-side]').forEach((b) => {
      b.addEventListener('click', () => {
        state.against = b.getAttribute('data-v83-pen-side') || 'offense';
        render();
      });
    });

    document.querySelectorAll('[data-v83-pen-yds]').forEach((b) => {
      b.addEventListener('click', () => {
        state.yards = Number(b.getAttribute('data-v83-pen-yds') || 5);
        render();
      });
    });

    document.getElementById('v83-pen-spot-minus')?.addEventListener('click', () => {
      state.spotDeltaFromLos -= 1;
      render();
    });
    document.getElementById('v83-pen-spot-zero')?.addEventListener('click', () => {
      state.spotDeltaFromLos = 0;
      render();
    });
    document.getElementById('v83-pen-spot-plus')?.addEventListener('click', () => {
      state.spotDeltaFromLos += 1;
      render();
    });
    document.getElementById('v83-chk-loss-down')?.addEventListener('change', (e) => {
      state.lossOfDown = Boolean(e.target.checked);
      render();
    });
    document.getElementById('v83-chk-auto-first')?.addEventListener('change', (e) => {
      state.autoFirstDown = Boolean(e.target.checked);
      render();
    });

    document.getElementById('v83-btn-apply-pen-calc')?.addEventListener('click', () => {
      game.ballOn = out.nextSpot;
      if (out.turnoverOnDowns) {
        game.possession = game.possession === 'away' ? 'home' : 'away';
      }
      game.down = out.nextDown;
      game.yardsToGo = out.nextYtg;
      if (typeof opts.onApplyState === 'function') opts.onApplyState();
      if (typeof opts.onNotify === 'function') {
        opts.onNotify(
          `Enforced ${out.appliedYards}-yd ${state.against} penalty${
            out.halfDistanceTriggered ? ' (Half-the-Distance)' : ''
          } -> Ball on ${out.nextSpot}`
        );
      }
      render();
    });
  };

  render();
}

// ============================================================================
// 4. WRIST 60s / 30s TIMEOUT HUDDLE COUNTDOWN
// ============================================================================

export function openWristTimeoutHuddleCountdownModal(game, openModal, opts = {}) {
  if (activeTimeoutIntervalId) {
    clearInterval(activeTimeoutIntervalId);
    activeTimeoutIntervalId = null;
  }

  let presetSec = 60;
  let remSec = 60;
  let running = false;
  let warningFired = false;

  const render = () => {
    const html = `
      <div class="oa-modal-section" style="display:flex;flex-direction:column;gap:11px;">
        <div style="padding:16px;border-radius:16px;background:rgba(13,21,32,0.96);border:2px solid ${
          remSec <= 15 && remSec > 0 ? '#ff5c6c' : '#fcc934'
        };text-align:center;">
          <div style="font-size:0.73rem;font-weight:900;color:#fcc934;letter-spacing:0.08em;">WRIST 60s / 30s TIMEOUT HUDDLE COUNTDOWN</div>
          <div id="v83-to-clock-readout" style="font-size:3.6rem;font-weight:900;color:${
            remSec <= 15 && remSec > 0 ? '#ff5c6c' : '#50e39a'
          };font-variant-numeric:tabular-nums;margin:4px 0;">${fmtClock(remSec)}</div>
          <div style="font-size:0.8rem;color:#cbd5e1;">Automatic 0:15 First-Whistle Warning &amp; 0:00 Play-Ready Horn</div>
        </div>

        <div style="display:flex;gap:8px;">
          <button id="v83-to-60" type="button" class="${
            presetSec === 60 ? 'primary-btn' : 'secondary-btn'
          }" style="flex:1;padding:10px;font-weight:900;">60s Full Timeout</button>
          <button id="v83-to-30" type="button" class="${
            presetSec === 30 ? 'primary-btn' : 'secondary-btn'
          }" style="flex:1;padding:10px;font-weight:900;">30s Quick / Youth TO</button>
        </div>

        <div style="display:flex;gap:8px;">
          <button id="v83-to-start" type="button" class="primary-btn" style="flex:1.4;padding:11px;font-weight:900;">${
            running ? '⏸ Pause Huddle Timer' : '▶ Start Timeout Clock'
          }</button>
          <button id="v83-to-reset" type="button" class="secondary-btn" style="flex:0.7;padding:11px;">Reset</button>
        </div>

        <div style="display:flex;gap:8px;flex-wrap:wrap;">
          <button id="v83-charge-away-to" type="button" class="secondary-btn" style="flex:1;padding:9px 10px;font-size:0.79rem;">Charge ${esc(
            game?.awayName || 'Away'
          )} TO (${Number(game?.awayTimeouts ?? 3)} left)</button>
          <button id="v83-charge-home-to" type="button" class="secondary-btn" style="flex:1;padding:9px 10px;font-size:0.79rem;">Charge ${esc(
            game?.homeName || 'Home'
          )} TO (${Number(game?.homeTimeouts ?? 3)} left)</button>
        </div>
      </div>
    `;

    openModal('Wrist 60s / 30s Timeout Huddle Countdown', html);

    document.getElementById('v83-to-60')?.addEventListener('click', () => {
      running = false;
      clearInterval(activeTimeoutIntervalId);
      presetSec = 60;
      remSec = 60;
      warningFired = false;
      render();
    });

    document.getElementById('v83-to-30')?.addEventListener('click', () => {
      running = false;
      clearInterval(activeTimeoutIntervalId);
      presetSec = 30;
      remSec = 30;
      warningFired = false;
      render();
    });

    document.getElementById('v83-to-reset')?.addEventListener('click', () => {
      running = false;
      clearInterval(activeTimeoutIntervalId);
      remSec = presetSec;
      warningFired = false;
      render();
    });

    document.getElementById('v83-charge-away-to')?.addEventListener('click', () => {
      if (Number(game?.awayTimeouts || 0) > 0) {
        game.awayTimeouts -= 1;
        if (typeof opts.onApplyState === 'function') opts.onApplyState();
      }
      render();
    });

    document.getElementById('v83-charge-home-to')?.addEventListener('click', () => {
      if (Number(game?.homeTimeouts || 0) > 0) {
        game.homeTimeouts -= 1;
        if (typeof opts.onApplyState === 'function') opts.onApplyState();
      }
      render();
    });

    document.getElementById('v83-to-start')?.addEventListener('click', () => {
      running = !running;
      clearInterval(activeTimeoutIntervalId);
      if (running) {
        activeTimeoutIntervalId = setInterval(() => {
          const el = document.getElementById('v83-to-clock-readout');
          if (!el) {
            clearInterval(activeTimeoutIntervalId);
            activeTimeoutIntervalId = null;
            return;
          }
          if (remSec > 0) {
            remSec -= 1;
            el.textContent = fmtClock(remSec);
            if (remSec === 15 && !warningFired) {
              warningFired = true;
              buzzPattern([80, 50, 120]);
              if (typeof opts.onNotify === 'function') {
                opts.onNotify('0:15 FIRST WHISTLE — Break Huddle to Line of Scrimmage!');
              }
            }
          }
          if (remSec <= 0) {
            running = false;
            clearInterval(activeTimeoutIntervalId);
            activeTimeoutIntervalId = null;
            buzzPattern([160, 70, 160, 70, 240]);
            if (typeof opts.onPlayHorn === 'function') opts.onPlayHorn();
            if (typeof opts.onNotify === 'function') {
              opts.onNotify('0:00 TIMEOUT OVER — Ready for Play Whistle!');
            }
            render();
          }
        }, 1000);
      }
      render();
    });
  };

  render();
}

// ============================================================================
// 5. WATCH 4 LIVE SCORE & RED-ZONE HAPTICS FOR ★ FAVORITE TEAMS
// ============================================================================

export function openWatchFavoriteTeamHapticsModal(openModal, opts = {}) {
  const st = loadJson(V83_FAV_HAPTICS_KEY, {
    teams: [],
    tdPulse: true,
    redZonePulse: true,
    fourthQtrDrama: true,
    lastMatches: [],
  });

  const render = () => {
    const html = `
      <div class="oa-modal-section" style="display:flex;flex-direction:column;gap:11px;">
        <div style="padding:13px;border-radius:15px;background:rgba(15,23,34,0.96);border:2px solid #fcc934;">
          <div style="font-size:0.73rem;font-weight:900;color:#fcc934;letter-spacing:0.08em;">WATCH 4 ★ FAVORITE TEAM SCORE &amp; RED-ZONE HAPTICS</div>
          <div style="font-size:1.08rem;font-weight:900;color:#fff;">${st.teams.length} ★ Watchlist Team${
      st.teams.length === 1 ? '' : 's'
    } Active</div>
          <div style="font-size:0.76rem;color:#9fb2c8;">Zero pre-selected teams • Vibrates wrist/phone when your ★ teams enter the Red Zone or score</div>
        </div>

        <div style="display:flex;gap:7px;flex-wrap:wrap;">
          <input id="v83-fav-inp" type="text" placeholder="Add ★ Team Name (e.g. Lions, Michigan, Ravens)..." style="flex:1;min-width:170px;padding:9px 11px;border-radius:10px;background:#09111a;color:#fff;border:1px solid rgba(255,255,255,0.18);" />
          <button id="v83-btn-add-fav" type="button" class="primary-btn" style="padding:9px 13px;font-weight:800;">+ Add ★ Team</button>
        </div>

        <div style="display:flex;gap:6px;flex-wrap:wrap;">
          ${
            st.teams.length === 0
              ? `<span style="font-size:0.8rem;color:#94a3b8;">No ★ favorite teams added yet.</span>`
              : st.teams
                  .map(
                    (t, idx) => `
                <span style="padding:5px 10px;border-radius:999px;background:rgba(252,201,52,0.16);border:1px solid #fcc934;color:#fcc934;font-size:0.79rem;font-weight:800;display:inline-flex;align-items:center;gap:6px;">
                  ★ ${esc(t)}
                  <button type="button" data-v83-fav-del="${idx}" style="background:none;border:none;color:#ff5c6c;cursor:pointer;font-weight:900;">×</button>
                </span>`
                  )
                  .join('')
          }
        </div>

        <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(170px,1fr));gap:8px;">
          <label style="display:flex;align-items:center;gap:7px;padding:9px 10px;border-radius:11px;background:rgba(255,255,255,0.04);color:#e2e8f0;font-size:0.79rem;">
            <input id="v83-chk-td" type="checkbox" ${st.tdPulse ? 'checked' : ''} />
            <span>Touchdown Triple-Pulse</span>
          </label>
          <label style="display:flex;align-items:center;gap:7px;padding:9px 10px;border-radius:11px;background:rgba(255,255,255,0.04);color:#e2e8f0;font-size:0.79rem;">
            <input id="v83-chk-rz" type="checkbox" ${st.redZonePulse ? 'checked' : ''} />
            <span>Red-Zone Entry Alert</span>
          </label>
          <label style="display:flex;align-items:center;gap:7px;padding:9px 10px;border-radius:11px;background:rgba(255,255,255,0.04);color:#e2e8f0;font-size:0.79rem;">
            <input id="v83-chk-4q" type="checkbox" ${st.fourthQtrDrama ? 'checked' : ''} />
            <span>4Q One-Score Drama</span>
          </label>
        </div>

        <div style="display:flex;gap:8px;flex-wrap:wrap;">
          <button id="v83-btn-scan-espn" type="button" class="primary-btn" style="padding:9px 13px;font-weight:800;">Scan Live NFL &amp; NCAA Games Now</button>
          <button id="v83-btn-test-rz-buzz" type="button" class="secondary-btn" style="padding:9px 12px;">Test Red-Zone Buzz</button>
          <button id="v83-btn-test-td-buzz" type="button" class="secondary-btn" style="padding:9px 12px;">Test TD Celebration Buzz</button>
        </div>

        ${
          Array.isArray(st.lastMatches) && st.lastMatches.length > 0
            ? `<div style="display:flex;flex-direction:column;gap:6px;">
                ${st.lastMatches
                  .map(
                    (m) => `
                  <div style="padding:9px 11px;border-radius:11px;background:rgba(13,21,32,0.92);border:1px solid rgba(80,227,154,0.35);font-size:0.82rem;color:#f8fafc;">
                    ${esc(m)}
                  </div>`
                  )
                  .join('')}
              </div>`
            : ''
        }
      </div>
    `;

    openModal('Watch 4 ★ Favorite Team Score & Red-Zone Haptics', html);

    document.getElementById('v83-btn-add-fav')?.addEventListener('click', () => {
      const v = document.getElementById('v83-fav-inp')?.value?.trim() || '';
      if (!v) return;
      if (!st.teams.some((x) => x.toLowerCase() === v.toLowerCase())) {
        st.teams.push(v);
        saveJson(V83_FAV_HAPTICS_KEY, st);
      }
      render();
    });

    document.querySelectorAll('[data-v83-fav-del]').forEach((b) => {
      b.addEventListener('click', () => {
        st.teams.splice(Number(b.getAttribute('data-v83-fav-del')), 1);
        saveJson(V83_FAV_HAPTICS_KEY, st);
        render();
      });
    });

    document.getElementById('v83-chk-td')?.addEventListener('change', (e) => {
      st.tdPulse = Boolean(e.target.checked);
      saveJson(V83_FAV_HAPTICS_KEY, st);
    });
    document.getElementById('v83-chk-rz')?.addEventListener('change', (e) => {
      st.redZonePulse = Boolean(e.target.checked);
      saveJson(V83_FAV_HAPTICS_KEY, st);
    });
    document.getElementById('v83-chk-4q')?.addEventListener('change', (e) => {
      st.fourthQtrDrama = Boolean(e.target.checked);
      saveJson(V83_FAV_HAPTICS_KEY, st);
    });

    document.getElementById('v83-btn-test-rz-buzz')?.addEventListener('click', () => {
      buzzPattern([55, 45, 95]);
      if (typeof opts.onNotify === 'function') opts.onNotify('Fired Watch 4 Red-Zone Entry Haptic');
    });

    document.getElementById('v83-btn-test-td-buzz')?.addEventListener('click', () => {
      buzzPattern([90, 55, 90, 55, 160]);
      if (typeof opts.onNotify === 'function') opts.onNotify('Fired Watch 4 Touchdown Triple-Pulse');
    });

    document.getElementById('v83-btn-scan-espn')?.addEventListener('click', async () => {
      try {
        const resp = await fetch('/api/espn/scoreboard?league=all');
        const data = await resp.json();
        const games = Array.isArray(data?.games) ? data.games : [];
        const matched = [];
        games.forEach((g) => {
          const hay = `${g.awayName || ''} ${g.homeName || ''} ${g.shortName || ''}`.toLowerCase();
          const hit =
            st.teams.length === 0 || st.teams.some((fav) => hay.includes(fav.toLowerCase()));
          if (hit) {
            matched.push(
              `★ ${g.awayName || 'Away'} ${g.awayScore ?? 0} - ${g.homeScore ?? 0} ${
                g.homeName || 'Home'
              } (${g.statusDetail || g.state || 'Scheduled'})`
            );
          }
        });
        st.lastMatches =
          matched.length > 0
            ? matched.slice(0, 6)
            : ['No live matchups matched your ★ teams right now.'];
        saveJson(V83_FAV_HAPTICS_KEY, st);
        if (matched.length > 0) buzzPattern([55, 45, 95]);
        render();
      } catch {
        st.lastMatches = ['Live scoreboard check unavailable while offline.'];
        render();
      }
    });
  };

  render();
}

// ============================================================================
// 6. GLOVE-TAP QUICK RUSH / PASS SNAP TENDENCY COUNTER
// ============================================================================

export function openGloveTapRushPassCounterModal(game, openModal) {
  const st = loadJson(V83_RUSH_PASS_KEY, {
    history: [], // [{ type: 'rush' | 'pass', down: 1..4 }]
  });

  const render = () => {
    const hist = Array.isArray(st.history) ? st.history : [];
    const rushTot = hist.filter((h) => h.type === 'rush').length;
    const passTot = hist.filter((h) => h.type === 'pass').length;
    const total = rushTot + passTot;
    const rushPct = total > 0 ? Math.round((rushTot / total) * 100) : null;
    const passPct = total > 0 ? 100 - rushPct : null;

    const firstDownSnaps = hist.filter((h) => h.down === 1);
    const thirdDownSnaps = hist.filter((h) => h.down >= 3);
    const firstRushPct =
      firstDownSnaps.length > 0
        ? `${Math.round(
            (firstDownSnaps.filter((h) => h.type === 'rush').length / firstDownSnaps.length) * 100
          )}% Rush`
        : '—';
    const thirdPassPct =
      thirdDownSnaps.length > 0
        ? `${Math.round(
            (thirdDownSnaps.filter((h) => h.type === 'pass').length / thirdDownSnaps.length) * 100
          )}% Pass`
        : '—';

    const curDown = Math.max(1, Math.min(4, Number(game?.down || 1)));

    const html = `
      <div class="oa-modal-section" style="display:flex;flex-direction:column;gap:12px;">
        <div style="padding:13px;border-radius:15px;background:rgba(15,23,34,0.96);border:2px solid #38bdf8;display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:8px;">
          <div>
            <div style="font-size:0.72rem;font-weight:900;color:#38bdf8;letter-spacing:0.08em;">GLOVE-TAP RUSH / PASS TENDENCY COUNTER</div>
            <div style="font-size:1.1rem;font-weight:900;color:#fff;">${total} Logged Snaps (Current Live Down: ${curDown})</div>
            <div style="font-size:0.77rem;color:#9fb2c8;">1st-Down Tendency: ${firstRushPct} • 3rd/4th-Down Tendency: ${thirdPassPct}</div>
          </div>
          <div style="text-align:right;font-weight:900;font-size:1.25rem;color:#fcc934;font-variant-numeric:tabular-nums;">
            ${total === 0 ? '0 / 0 (—)' : `${rushPct}% RUN • ${passPct}% PASS`}
          </div>
        </div>

        <div style="display:grid;grid-template-columns:1fr 1fr;gap:10px;">
          <button id="v83-glove-rush" type="button" style="padding:26px 12px;border-radius:18px;background:rgba(80,227,154,0.16);border:2.5px solid #50e39a;color:#50e39a;font-size:1.45rem;font-weight:900;cursor:pointer;">
            +1 RUSH<br/><span style="font-size:2.1rem;color:#fff;font-variant-numeric:tabular-nums;">${rushTot}</span>
          </button>
          <button id="v83-glove-pass" type="button" style="padding:26px 12px;border-radius:18px;background:rgba(56,189,248,0.16);border:2.5px solid #38bdf8;color:#38bdf8;font-size:1.45rem;font-weight:900;cursor:pointer;">
            +1 PASS<br/><span style="font-size:2.1rem;color:#fff;font-variant-numeric:tabular-nums;">${passTot}</span>
          </button>
        </div>

        <div style="display:flex;gap:8px;justify-content:space-between;">
          <button id="v83-glove-undo" type="button" class="secondary-btn" style="flex:1;padding:9px;" ${
            hist.length === 0 ? 'disabled' : ''
          }>↶ Undo Last Snap</button>
          <button id="v83-glove-reset" type="button" class="secondary-btn" style="padding:9px 14px;color:#ff5c6c;">Reset to 0</button>
        </div>
      </div>
    `;

    openModal('Glove-Tap Quick Rush / Pass Counter', html);

    document.getElementById('v83-glove-rush')?.addEventListener('click', () => {
      st.history.push({ type: 'rush', down: curDown });
      saveJson(V83_RUSH_PASS_KEY, st);
      buzzPattern([28]);
      render();
    });

    document.getElementById('v83-glove-pass')?.addEventListener('click', () => {
      st.history.push({ type: 'pass', down: curDown });
      saveJson(V83_RUSH_PASS_KEY, st);
      buzzPattern([28]);
      render();
    });

    document.getElementById('v83-glove-undo')?.addEventListener('click', () => {
      st.history.pop();
      saveJson(V83_RUSH_PASS_KEY, st);
      render();
    });

    document.getElementById('v83-glove-reset')?.addEventListener('click', () => {
      st.history = [];
      saveJson(V83_RUSH_PASS_KEY, st);
      render();
    });
  };

  render();
}

// ============================================================================
// 7. 4-QUARTER MARATHON TURF BATTERY-SAVER MODE
// ============================================================================

export function openMarathonTurfBatterySaverModal(openModal, opts = {}) {
  const st = loadJson(V83_BATTERY_SAVER_KEY, {
    oledTrueBlack: false,
    ecoSync: false,
    reducedGlow: false,
  });

  const render = () => {
    const activeCount =
      (st.oledTrueBlack ? 1 : 0) + (st.ecoSync ? 1 : 0) + (st.reducedGlow ? 1 : 0);

    const html = `
      <div class="oa-modal-section" style="display:flex;flex-direction:column;gap:11px;">
        <div style="padding:14px;border-radius:16px;background:#000000;border:2px solid ${
          activeCount > 0 ? '#50e39a' : 'rgba(255,255,255,0.22)'
        };">
          <div style="font-size:0.72rem;font-weight:900;color:#50e39a;letter-spacing:0.08em;">4-QUARTER MARATHON TURF OLED BATTERY-SAVER</div>
          <div style="font-size:1.12rem;font-weight:900;color:#fff;margin-top:2px;">${
            activeCount > 0
              ? `⚡ Marathon Mode Active (${activeCount}/3 Power Optimizations On)`
              : 'Standard Stadium Broadcast Power Profile'
          }</div>
          <div style="font-size:0.78rem;color:#94a3b8;margin-top:2px;">Engineered for 4-game Saturday youth doubleheaders &amp; tournaments on Pixel Watch 4 &amp; Pixel Phone</div>
        </div>

        <label style="display:flex;align-items:center;gap:10px;padding:11px 13px;border-radius:13px;background:rgba(13,21,32,0.92);border:1px solid rgba(255,255,255,0.12);color:#fff;cursor:pointer;">
          <input id="v83-bat-oled" type="checkbox" ${st.oledTrueBlack ? 'checked' : ''} />
          <div>
            <div style="font-weight:800;font-size:0.88rem;">Pure #000000 True-Black Actua AMOLED Pixels-Off</div>
            <div style="font-size:0.75rem;color:#94a3b8;">Turns background OLED pixels completely off between scoreboard numbers</div>
          </div>
        </label>

        <label style="display:flex;align-items:center;gap:10px;padding:11px 13px;border-radius:13px;background:rgba(13,21,32,0.92);border:1px solid rgba(255,255,255,0.12);color:#fff;cursor:pointer;">
          <input id="v83-bat-sync" type="checkbox" ${st.ecoSync ? 'checked' : ''} />
          <div>
            <div style="font-weight:800;font-size:0.88rem;">Eco Radio Sync Cadence (6.5s vs 2.2s)</div>
            <div style="font-size:0.75rem;color:#94a3b8;">Cuts LTE / Wi-Fi radio wakeups by 65% during running-clock quarters</div>
          </div>
        </label>

        <label style="display:flex;align-items:center;gap:10px;padding:11px 13px;border-radius:13px;background:rgba(13,21,32,0.92);border:1px solid rgba(255,255,255,0.12);color:#fff;cursor:pointer;">
          <input id="v83-bat-glow" type="checkbox" ${st.reducedGlow ? 'checked' : ''} />
          <div>
            <div style="font-weight:800;font-size:0.88rem;">Disable GPU Drop-Shadows &amp; Broadcast Glows</div>
            <div style="font-size:0.75rem;color:#94a3b8;">Keeps crisp high-contrast wireframe borders while lowering thermal GPU draw</div>
          </div>
        </label>

        <div style="display:flex;gap:8px;">
          <button id="v83-bat-all-on" type="button" class="primary-btn" style="flex:1;padding:10px;font-weight:900;">Enable Full 4-Game Marathon Saver</button>
          <button id="v83-bat-all-off" type="button" class="secondary-btn" style="padding:10px 14px;">Restore Broadcast UI</button>
        </div>
      </div>
    `;

    openModal('4-Quarter Marathon Turf Battery-Saver', html);

    const syncChanges = () => {
      saveJson(V83_BATTERY_SAVER_KEY, st);
      applySavedMarathonBatteryMode();
      if (typeof opts.onNotify === 'function') {
        opts.onNotify(
          st.oledTrueBlack || st.ecoSync || st.reducedGlow
            ? 'Marathon Turf Battery-Saver profile updated'
            : 'Restored full Stadium Broadcast visual profile'
        );
      }
      render();
    };

    document.getElementById('v83-bat-oled')?.addEventListener('change', (e) => {
      st.oledTrueBlack = Boolean(e.target.checked);
      syncChanges();
    });
    document.getElementById('v83-bat-sync')?.addEventListener('change', (e) => {
      st.ecoSync = Boolean(e.target.checked);
      syncChanges();
    });
    document.getElementById('v83-bat-glow')?.addEventListener('change', (e) => {
      st.reducedGlow = Boolean(e.target.checked);
      syncChanges();
    });
    document.getElementById('v83-bat-all-on')?.addEventListener('click', () => {
      st.oledTrueBlack = true;
      st.ecoSync = true;
      st.reducedGlow = true;
      syncChanges();
    });
    document.getElementById('v83-bat-all-off')?.addEventListener('click', () => {
      st.oledTrueBlack = false;
      st.ecoSync = false;
      st.reducedGlow = false;
      syncChanges();
    });
  };

  render();
}
