// Sideline Family V7.3 (Wave 17 — Lightning 30-Min Delay, QB Pocket Timer, Coin-Toss Log, Defensive Blitz Designer, Helmet Decals, Tiebreaker Cap & Team Potluck):
// 1. Live Lightning & 30-Minute Delay Countdown Timer (NFHS / NCAA / BAYFL 30-Min Reset Rule + Parent SMS)
// 2. Quarterback Progression & Pocket-Time Stopwatch (Snap-to-Throw 0.01s Timer + Flag 7.0s Pass-Clock Margin)
// 3. Interactive Coin-Toss Ceremony, Deferral & Goal-Direction Referee Log (Auto-Queues 2H Kickoff Possession)
// 4. Defensive Front & Blitz Pressure Designer (4-3, 3-4, Nickel, Bear 46, Flag 7-Yd Rush + BAYFL Blitz Guard + PNG)
// 5. Postgame Coach's Helmet-Sticker / Pride-Decal Tracker (Real Earned Decals + 1080x1350 Leaderboard PNG)
// 6. Multi-Game Tiebreaker & Point-Differential Cap Calculator (Separated into Sections by Organization)
// 7. Tailgate & Team-Meal Potluck Sign-Up Board (5 Separated Stations + Allergy-Safe Badges + PNG, 0 Calendar Spam)
// Strictly zero artificial/pre-populated numbers or automatic Google Calendar writes.

import { getFootballOrganizationGroups, getLevelById } from './presets.js';

const V73_LIGHTNING_KEY = 'sideline_v73_lightning_delay_v1';
const V73_QB_TIMER_KEY = 'sideline_v73_qb_pocket_reps_v1';
const V73_COIN_LOG_KEY = 'sideline_v73_cointoss_log_v1';
const V73_DEF_PLAYBOOK_KEY = 'sideline_v73_def_blitz_book_v1';
const V73_DECALS_KEY = 'sideline_v73_helmet_decals_v1';
const V73_TIEBREAKER_CAP_KEY = 'sideline_v73_tiebreaker_cap_v1';
const V73_POTLUCK_KEY = 'sideline_v73_potluck_board_v1';

function esc(val) {
  return String(val ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;');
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
// 1. LIVE LIGHTNING & 30-MINUTE DELAY COUNTDOWN TIMER (NFHS / NCAA / BAYFL)
// ============================================================================

let lightningTickHandle = null;

export function openLightningDelayTimerModal(game, openModal, opts = {}) {
  if (lightningTickHandle) {
    clearInterval(lightningTickHandle);
    lightningTickHandle = null;
  }

  const load = () => {
    try {
      return (
        JSON.parse(localStorage.getItem(V73_LIGHTNING_KEY) || 'null') || {
          endEpochMs: 0,
          strikeCount: 0,
          lastStrikeLabel: '',
          shelterNote: 'Bleachers & turf cleared — families waiting in vehicles',
        }
      );
    } catch {
      return {
        endEpochMs: 0,
        strikeCount: 0,
        lastStrikeLabel: '',
        shelterNote: 'Bleachers & turf cleared — families waiting in vehicles',
      };
    }
  };

  let st = load();
  const save = () => {
    try {
      localStorage.setItem(V73_LIGHTNING_KEY, JSON.stringify(st));
    } catch {
      // ignore
    }
  };

  const fmtRem = (ms) => {
    const sec = Math.max(0, Math.ceil(ms / 1000));
    const m = Math.floor(sec / 60);
    const s = sec % 60;
    return `${String(m).padStart(2, '0')}:${String(s).padStart(2, '0')}`;
  };

  const render = () => {
    const now = Date.now();
    const remMs = st.endEpochMs > now ? st.endEpochMs - now : 0;
    const isActive = st.endEpochMs > now;
    const isCleared = st.endEpochMs > 0 && remMs === 0;
    const allClearClock =
      st.endEpochMs > 0
        ? new Date(st.endEpochMs).toLocaleTimeString([], { hour: 'numeric', minute: '2-digit' })
        : '—';

    const html = `
      <div class="oa-modal-section" style="display:flex;flex-direction:column;gap:12px;">
        <div style="padding:16px;border-radius:16px;text-align:center;background:${
          isActive
            ? 'rgba(255,92,108,0.14)'
            : isCleared
              ? 'rgba(80,227,154,0.15)'
              : 'rgba(15,23,34,0.94)'
        };border:2px solid ${isActive ? '#ff5c6c' : isCleared ? '#50e39a' : '#fcc934'};">
          <div style="font-size:0.75rem;font-weight:900;letter-spacing:0.08em;color:#fcc934;">
            NFHS / NCAA / BAYFL MANDATORY 30-MINUTE LIGHTNING &amp; THUNDER PROTOCOL
          </div>
          <div id="v73-ltg-clock" style="font-family:var(--font-display);font-size:3rem;font-weight:900;color:${
            isActive ? '#ff5c6c' : isCleared ? '#50e39a' : '#ffffff'
          };margin:6px 0;">
            ${isActive ? fmtRem(remMs) : isCleared ? '00:00 • ALL CLEAR' : '30:00 READY'}
          </div>
          <div style="font-size:0.83rem;color:#cbd5e1;">
            Logged Flashes/Thunder: <strong>${st.strikeCount}</strong>
            &bull; Last Strike: <strong>${esc(st.lastStrikeLabel || 'None')}</strong>
            &bull; Est. All-Clear: <strong style="color:#50e39a;">${esc(allClearClock)}</strong>
          </div>
        </div>

        <div style="display:flex;gap:8px;flex-wrap:wrap;">
          <button id="btn-v73-ltg-strike" type="button" class="primary-btn" style="flex:2;background:#ff5c6c;color:#fff;font-weight:900;padding:13px;">
            ⚡ LIGHTNING / THUNDER SPOTTED (START / RESET 30:00)
          </button>
          <button id="btn-v73-ltg-clear" type="button" class="secondary-btn" style="flex:1;">
            Clear Delay
          </button>
        </div>

        <div style="padding:12px;border-radius:12px;background:rgba(15,23,34,0.9);border:1px solid rgba(255,255,255,0.1);display:flex;flex-direction:column;gap:8px;">
          <label style="font-size:0.75rem;font-weight:800;color:#fcc934;">SHELTER LOCATION / PARENT UPDATE NOTE</label>
          <input id="v73-ltg-note" type="text" value="${esc(st.shelterNote || '')}" class="text-input" />
          <button id="btn-v73-ltg-sms" type="button" class="secondary-btn" style="border-color:#38bdf8;color:#38bdf8;">
            Copy Parent Weather-Delay Group-Chat Alert
          </button>
        </div>
      </div>
    `;

    openModal('Lightning & 30-Minute Weather Delay Timer', 'Mandatory 30:00 Safety Reset & Parent Bleacher Alert', html);

    document.getElementById('btn-v73-ltg-strike')?.addEventListener('click', () => {
      const stamp = new Date().toLocaleTimeString([], { hour: 'numeric', minute: '2-digit' });
      st.endEpochMs = Date.now() + 30 * 60 * 1000;
      st.strikeCount = Number(st.strikeCount || 0) + 1;
      st.lastStrikeLabel = stamp;
      st.shelterNote = document.getElementById('v73-ltg-note')?.value?.trim() || st.shelterNote;
      save();
      opts.onPauseGameClock?.();
      render();
    });

    document.getElementById('btn-v73-ltg-clear')?.addEventListener('click', () => {
      st = {
        endEpochMs: 0,
        strikeCount: 0,
        lastStrikeLabel: '',
        shelterNote: 'Bleachers & turf cleared — families waiting in vehicles',
      };
      save();
      render();
    });

    document.getElementById('v73-ltg-note')?.addEventListener('change', (e) => {
      st.shelterNote = e.target.value.trim();
      save();
    });

    document.getElementById('btn-v73-ltg-sms')?.addEventListener('click', async () => {
      const curRem = st.endEpochMs > Date.now() ? fmtRem(st.endEpochMs - Date.now()) : '00:00 (All Clear)';
      const txt =
        `⚡ WEATHER DELAY UPDATE (${game?.awayName || 'Away'} @ ${game?.homeName || 'Home'}): ` +
        `30-Min Lightning Protocol active (${curRem} remaining, Est. All-Clear ${allClearClock}). ` +
        `Score: ${game?.awayName || 'Away'} ${game?.awayScore ?? 0} - ${game?.homeScore ?? 0} ${game?.homeName || 'Home'}. ` +
        `${st.shelterNote || ''}`;
      try {
        await navigator.clipboard.writeText(txt);
        opts.onNotify?.('Copied Parent Lightning-Delay Alert to clipboard!');
      } catch {
        opts.onNotify?.(txt);
      }
    });

    if (lightningTickHandle) clearInterval(lightningTickHandle);
    if (st.endEpochMs > Date.now()) {
      lightningTickHandle = setInterval(() => {
        const clockEl = document.getElementById('v73-ltg-clock');
        if (!clockEl) {
          clearInterval(lightningTickHandle);
          lightningTickHandle = null;
          return;
        }
        const left = st.endEpochMs - Date.now();
        if (left <= 0) {
          clearInterval(lightningTickHandle);
          lightningTickHandle = null;
          render();
        } else {
          clockEl.textContent = fmtRem(left);
        }
      }, 1000);
    }
  };

  render();
}

// ============================================================================
// 2. QUARTERBACK PROGRESSION & POCKET-TIME STOPWATCH (SNAP-TO-THROW)
// ============================================================================

export function openQbPocketStopwatchModal(game, openModal) {
  let reps;
  try {
    reps = JSON.parse(localStorage.getItem(V73_QB_TIMER_KEY) || '[]');
    if (!Array.isArray(reps)) reps = [];
  } catch {
    reps = [];
  }

  let snapStartMs = 0;
  let liveSec = 0;
  let rafId = null;
  const isFlagRule = String(game?.levelId || '').includes('flag');

  const save = () => {
    try {
      localStorage.setItem(V73_QB_TIMER_KEY, JSON.stringify(reps.slice(0, 60)));
    } catch {
      // ignore
    }
  };

  const stopLive = () => {
    if (rafId) cancelAnimationFrame(rafId);
    rafId = null;
  };

  const render = () => {
    stopLive();
    const avgSec =
      reps.length === 0
        ? null
        : (reps.reduce((acc, r) => acc + Number(r.sec || 0), 0) / reps.length).toFixed(2);
    const quickPct =
      reps.length === 0
        ? '—'
        : `${Math.round((reps.filter((r) => Number(r.sec) <= 2.5).length / reps.length) * 100)}%`;

    const html = `
      <div class="oa-modal-section" style="display:flex;flex-direction:column;gap:12px;">
        <div style="padding:16px;border-radius:16px;background:rgba(15,23,34,0.95);border:2px solid #38bdf8;text-align:center;">
          <div style="font-size:0.74rem;font-weight:900;color:#fcc934;">
            SNAP-TO-RELEASE POCKET STOPWATCH ${isFlagRule ? '• 7.00s FLAG PASS-CLOCK MONITOR' : '• PRO 2.50s QUICK-GAME TARGET'}
          </div>
          <div id="v73-qb-readout" style="font-family:var(--font-display);font-size:3.1rem;font-weight:900;color:#fff;margin:6px 0;">
            ${liveSec.toFixed(2)}s
          </div>
          <div style="font-size:0.82rem;color:#94a3b8;">
            Logged Reps: <strong style="color:#fff;">${reps.length}</strong>
            &bull; Avg Release: <strong style="color:#50e39a;">${avgSec ? `${avgSec}s` : '—'}</strong>
            &bull; &le;2.50s Quick-Release: <strong style="color:#fcc934;">${quickPct}</strong>
          </div>
        </div>

        <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(150px,1fr));gap:8px;">
          <button id="btn-v73-qb-snap" type="button" class="primary-btn" style="padding:15px;font-weight:900;background:#50e39a;color:#08131c;">
            1. BALL SNAPPED
          </button>
          <button type="button" data-v73-qb-stop="1st Read Quick" class="primary-btn" style="padding:15px;font-weight:900;">
            2. THROW (1ST READ)
          </button>
          <button type="button" data-v73-qb-stop="2nd/3rd Progression" class="secondary-btn" style="padding:15px;font-weight:800;border-color:#38bdf8;color:#38bdf8;">
            THROW (2ND/3RD READ)
          </button>
          <button type="button" data-v73-qb-stop="Scramble / Sack" class="secondary-btn" style="padding:15px;font-weight:800;border-color:#ff5c6c;color:#ff5c6c;">
            SCRAMBLE / SACK
          </button>
        </div>

        <div style="display:flex;justify-content:space-between;align-items:center;">
          <strong style="font-size:0.78rem;color:#fcc934;">RECENT TIMED DROPBACKS</strong>
          ${reps.length > 0 ? `<button id="btn-v73-qb-clear" type="button" class="photo-glass-btn" style="color:#ff5c6c;">Clear Reps</button>` : ''}
        </div>

        ${
          reps.length === 0
            ? `<div style="font-size:0.82rem;color:var(--text-muted);">0 dropbacks timed yet. Tap <strong>BALL SNAPPED</strong> on the snap and tap a release button when the ball leaves the QB’s hand.</div>`
            : `<div style="display:flex;flex-direction:column;gap:6px;max-height:210px;overflow-y:auto;">
                ${reps
                  .slice(0, 14)
                  .map((r, idx) => {
                    const flagMargin = (7.0 - Number(r.sec)).toFixed(2);
                    return `
                      <div style="padding:8px 11px;border-radius:10px;background:rgba(255,255,255,0.04);display:flex;justify-content:space-between;align-items:center;">
                        <span style="font-weight:800;color:#fff;">Rep #${reps.length - idx} &bull; ${esc(r.tag)}</span>
                        <span style="font-weight:900;color:${Number(r.sec) <= 2.6 ? '#50e39a' : '#fcc934'};">
                          ${Number(r.sec).toFixed(2)}s ${isFlagRule ? `(7s buffer: ${flagMargin}s)` : ''}
                        </span>
                      </div>`;
                  })
                  .join('')}
              </div>`
        }
      </div>
    `;

    openModal('QB Progression & Pocket-Time Stopwatch', 'Real 0.01s Snap-to-Throw Release & Flag 7s Buffer Tracker', html);

    document.getElementById('btn-v73-qb-snap')?.addEventListener('click', () => {
      stopLive();
      snapStartMs = performance.now();
      const tick = () => {
        const el = document.getElementById('v73-qb-readout');
        if (!el || !snapStartMs) return;
        liveSec = (performance.now() - snapStartMs) / 1000;
        el.textContent = `${liveSec.toFixed(2)}s`;
        el.style.color = isFlagRule && liveSec >= 6.0 ? '#ff5c6c' : '#50e39a';
        rafId = requestAnimationFrame(tick);
      };
      rafId = requestAnimationFrame(tick);
    });

    document.querySelectorAll('[data-v73-qb-stop]').forEach((btn) => {
      btn.addEventListener('click', () => {
        if (!snapStartMs) return;
        const elapsed = Math.max(0.1, (performance.now() - snapStartMs) / 1000);
        snapStartMs = 0;
        liveSec = elapsed;
        stopLive();
        reps.unshift({
          sec: Number(elapsed.toFixed(2)),
          tag: btn.getAttribute('data-v73-qb-stop') || 'Release',
          at: new Date().toLocaleTimeString([], { hour: 'numeric', minute: '2-digit' }),
        });
        save();
        render();
      });
    });

    document.getElementById('btn-v73-qb-clear')?.addEventListener('click', () => {
      reps = [];
      liveSec = 0;
      snapStartMs = 0;
      localStorage.removeItem(V73_QB_TIMER_KEY);
      render();
    });
  };

  render();
}

// ============================================================================
// 3. INTERACTIVE COIN-TOSS CEREMONY, DEFERRAL & GOAL-DIRECTION REFEREE LOG
// ============================================================================

export function openCoinTossCeremonyModal(game, openModal, callbacks = {}) {
  const away = game?.awayName || 'Away';
  const home = game?.homeName || 'Home';
  let st;
  try {
    st = JSON.parse(localStorage.getItem(V73_COIN_LOG_KEY) || 'null');
  } catch {
    st = null;
  }
  if (!st) {
    st = {
      callSide: 'away',
      calledFace: 'HEADS',
      landedFace: '',
      winnerSide: game?.coinTossWinner || 'away',
      choice: game?.coinTossDeferred ? 'defer' : 'receive',
      defendGoal: 'North Endzone',
    };
  }

  const save = () => {
    try {
      localStorage.setItem(V73_COIN_LOG_KEY, JSON.stringify(st));
    } catch {
      // ignore
    }
  };

  const render = () => {
    const winName = st.winnerSide === 'home' ? home : away;
    const loseSide = st.winnerSide === 'home' ? 'away' : 'home';
    const openingReceiver = st.choice === 'receive' ? st.winnerSide : loseSide;
    const secondHalfReceiver = openingReceiver === 'away' ? 'home' : 'away';
    const openName = openingReceiver === 'home' ? home : away;
    const h2Name = secondHalfReceiver === 'home' ? home : away;

    const html = `
      <div class="oa-modal-section" style="display:flex;flex-direction:column;gap:12px;">
        <div style="padding:14px;border-radius:15px;background:rgba(15,23,34,0.95);border:2px solid #fcc934;text-align:center;">
          <div style="font-size:0.74rem;font-weight:900;color:#94a3b8;">
            VISITING CAPTAIN CALL: <strong style="color:#fff;">${esc(away)} called ${esc(st.calledFace)}</strong>
          </div>
          <div style="font-size:1.7rem;font-weight:900;color:#fcc934;margin:6px 0;">
            ${st.landedFace ? `COIN LANDED: ${esc(st.landedFace)} • ${esc(winName)} WINS TOSS` : 'READY FOR MIDFIELD COIN TOSS'}
          </div>
          <div style="font-size:0.83rem;color:#50e39a;font-weight:800;">
            1st Half Ball: ${esc(openName)} &bull; 2nd Half Auto-Queue: ${esc(h2Name)} &bull; Goal: ${esc(st.defendGoal)}
          </div>
        </div>

        <div style="display:flex;gap:8px;flex-wrap:wrap;">
          <button type="button" data-v73-call="HEADS" class="${st.calledFace === 'HEADS' ? 'primary-btn' : 'secondary-btn'}" style="flex:1;">Visitor Calls HEADS</button>
          <button type="button" data-v73-call="TAILS" class="${st.calledFace === 'TAILS' ? 'primary-btn' : 'secondary-btn'}" style="flex:1;">Visitor Calls TAILS</button>
          <button id="btn-v73-flip-coin" type="button" class="primary-btn" style="flex:1.4;background:#fcc934;color:#0b111a;font-weight:900;">
            🪙 FLIP STADIUM COIN
          </button>
        </div>

        <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(190px,1fr));gap:8px;">
          <div style="padding:10px;border-radius:11px;background:rgba(255,255,255,0.04);">
            <label style="font-size:0.72rem;font-weight:800;color:#fcc934;">TOSS WINNER (MANUAL OVERRIDE)</label>
            <select id="v73-ct-winner" class="select-input" style="width:100%;margin-top:4px;">
              <option value="away" ${st.winnerSide === 'away' ? 'selected' : ''}>${esc(away)} (Visitor)</option>
              <option value="home" ${st.winnerSide === 'home' ? 'selected' : ''}>${esc(home)} (Home)</option>
            </select>
          </div>
          <div style="padding:10px;border-radius:11px;background:rgba(255,255,255,0.04);">
            <label style="font-size:0.72rem;font-weight:800;color:#fcc934;">WINNER ELECTION</label>
            <select id="v73-ct-choice" class="select-input" style="width:100%;margin-top:4px;">
              <option value="defer" ${st.choice === 'defer' ? 'selected' : ''}>Defer Choice to 2nd Half</option>
              <option value="receive" ${st.choice === 'receive' ? 'selected' : ''}>Receive 1st-Half Opening Ball</option>
            </select>
          </div>
          <div style="padding:10px;border-radius:11px;background:rgba(255,255,255,0.04);">
            <label style="font-size:0.72rem;font-weight:800;color:#fcc934;">DEFENDING ENDZONE</label>
            <select id="v73-ct-goal" class="select-input" style="width:100%;margin-top:4px;">
              ${['North Endzone', 'South Endzone', 'East Endzone', 'West Endzone', 'Scoreboard End']
                .map((g) => `<option value="${g}" ${st.defendGoal === g ? 'selected' : ''}>${g}</option>`)
                .join('')}
            </select>
          </div>
        </div>

        <button id="btn-v73-ct-apply" type="button" class="primary-btn" style="background:#50e39a;color:#08131c;font-weight:900;">
          Lock Coin-Toss Into Scoreboard (1H: ${esc(openName)} • 2H: ${esc(h2Name)})
        </button>
      </div>
    `;

    openModal('Interactive Coin-Toss Ceremony & Deferral Log', 'Midfield Toss Simulator, Goal Direction & 2nd-Half Possession Lock', html);

    document.querySelectorAll('[data-v73-call]').forEach((b) => {
      b.addEventListener('click', () => {
        st.calledFace = b.getAttribute('data-v73-call') || 'HEADS';
        save();
        render();
      });
    });

    document.getElementById('btn-v73-flip-coin')?.addEventListener('click', () => {
      const arr = new Uint32Array(1);
      if (window.crypto?.getRandomValues) window.crypto.getRandomValues(arr);
      else arr[0] = Math.floor(Math.random() * 1000);
      st.landedFace = arr[0] % 2 === 0 ? 'HEADS' : 'TAILS';
      st.winnerSide = st.landedFace === st.calledFace ? 'away' : 'home';
      save();
      render();
    });

    document.getElementById('v73-ct-winner')?.addEventListener('change', (e) => {
      st.winnerSide = e.target.value;
      save();
      render();
    });
    document.getElementById('v73-ct-choice')?.addEventListener('change', (e) => {
      st.choice = e.target.value;
      save();
      render();
    });
    document.getElementById('v73-ct-goal')?.addEventListener('change', (e) => {
      st.defendGoal = e.target.value;
      save();
      render();
    });

    document.getElementById('btn-v73-ct-apply')?.addEventListener('click', () => {
      callbacks.onApplyCoinToss?.({
        winnerSide: st.winnerSide,
        deferred: st.choice === 'defer',
        openingReceiver,
        defendGoal: st.defendGoal,
      });
    });
  };

  render();
}

// ============================================================================
// 4. DEFENSIVE FRONT & BLITZ PRESSURE DESIGNER (4-3, 3-4, NICKEL, BEAR 46, FLAG)
// ============================================================================

const DEF_FRONT_PRESETS = {
  '4-3 Over': [
    { role: 'DE', x: 0.28, y: 0.56, blitz: true, tx: 0.42, ty: 0.68 },
    { role: 'DT', x: 0.43, y: 0.56, blitz: true, tx: 0.46, ty: 0.66 },
    { role: 'NT', x: 0.55, y: 0.56, blitz: true, tx: 0.53, ty: 0.66 },
    { role: 'DE', x: 0.71, y: 0.56, blitz: true, tx: 0.58, ty: 0.68 },
    { role: 'WILL', x: 0.34, y: 0.44, blitz: false, tx: 0.28, ty: 0.34 },
    { role: 'MIKE', x: 0.5, y: 0.43, blitz: true, tx: 0.5, ty: 0.64 },
    { role: 'SAM', x: 0.66, y: 0.44, blitz: false, tx: 0.72, ty: 0.34 },
    { role: 'CB', x: 0.14, y: 0.46, blitz: false, tx: 0.14, ty: 0.26 },
    { role: 'CB', x: 0.86, y: 0.46, blitz: false, tx: 0.86, ty: 0.26 },
    { role: 'SS', x: 0.62, y: 0.25, blitz: false, tx: 0.66, ty: 0.18 },
    { role: 'FS', x: 0.38, y: 0.22, blitz: false, tx: 0.5, ty: 0.14 },
  ],
  '3-4 Odd': [
    { role: 'DE', x: 0.35, y: 0.56, blitz: true, tx: 0.42, ty: 0.66 },
    { role: 'NT', x: 0.5, y: 0.56, blitz: true, tx: 0.5, ty: 0.66 },
    { role: 'DE', x: 0.65, y: 0.56, blitz: true, tx: 0.58, ty: 0.66 },
    { role: 'OLB', x: 0.24, y: 0.52, blitz: true, tx: 0.38, ty: 0.69 },
    { role: 'ILB', x: 0.43, y: 0.43, blitz: false, tx: 0.4, ty: 0.32 },
    { role: 'ILB', x: 0.57, y: 0.43, blitz: true, tx: 0.55, ty: 0.64 },
    { role: 'OLB', x: 0.76, y: 0.52, blitz: false, tx: 0.78, ty: 0.35 },
    { role: 'CB', x: 0.13, y: 0.46, blitz: false, tx: 0.13, ty: 0.24 },
    { role: 'CB', x: 0.87, y: 0.46, blitz: false, tx: 0.87, ty: 0.24 },
    { role: 'SS', x: 0.64, y: 0.25, blitz: false, tx: 0.64, ty: 0.16 },
    { role: 'FS', x: 0.36, y: 0.22, blitz: false, tx: 0.36, ty: 0.16 },
  ],
  '4-2-5 Nickel': [
    { role: 'DE', x: 0.3, y: 0.56, blitz: true, tx: 0.42, ty: 0.68 },
    { role: 'DT', x: 0.44, y: 0.56, blitz: true, tx: 0.46, ty: 0.66 },
    { role: 'DT', x: 0.56, y: 0.56, blitz: true, tx: 0.54, ty: 0.66 },
    { role: 'DE', x: 0.7, y: 0.56, blitz: true, tx: 0.58, ty: 0.68 },
    { role: 'MIKE', x: 0.44, y: 0.43, blitz: false, tx: 0.44, ty: 0.31 },
    { role: 'WILL', x: 0.57, y: 0.43, blitz: false, tx: 0.58, ty: 0.31 },
    { role: 'NCB', x: 0.26, y: 0.45, blitz: true, tx: 0.41, ty: 0.69 },
    { role: 'CB', x: 0.12, y: 0.46, blitz: false, tx: 0.12, ty: 0.22 },
    { role: 'CB', x: 0.88, y: 0.46, blitz: false, tx: 0.88, ty: 0.22 },
    { role: 'SS', x: 0.67, y: 0.24, blitz: false, tx: 0.72, ty: 0.15 },
    { role: 'FS', x: 0.35, y: 0.22, blitz: false, tx: 0.3, ty: 0.15 },
  ],
  '46 Bear': [
    { role: 'DE', x: 0.27, y: 0.56, blitz: true, tx: 0.4, ty: 0.68 },
    { role: 'DT', x: 0.41, y: 0.56, blitz: true, tx: 0.45, ty: 0.67 },
    { role: 'NT', x: 0.5, y: 0.56, blitz: true, tx: 0.5, ty: 0.67 },
    { role: 'DT', x: 0.59, y: 0.56, blitz: true, tx: 0.55, ty: 0.67 },
    { role: 'OLB', x: 0.71, y: 0.55, blitz: true, tx: 0.61, ty: 0.68 },
    { role: 'MIKE', x: 0.5, y: 0.43, blitz: false, tx: 0.5, ty: 0.31 },
    { role: 'SS', x: 0.34, y: 0.44, blitz: true, tx: 0.42, ty: 0.66 },
    { role: 'WILL', x: 0.66, y: 0.44, blitz: false, tx: 0.68, ty: 0.33 },
    { role: 'CB', x: 0.14, y: 0.45, blitz: false, tx: 0.14, ty: 0.22 },
    { role: 'CB', x: 0.86, y: 0.45, blitz: false, tx: 0.86, ty: 0.22 },
    { role: 'FS', x: 0.5, y: 0.2, blitz: false, tx: 0.5, ty: 0.12 },
  ],
  'Flag 7-Yd Rush': [
    { role: 'CB', x: 0.2, y: 0.48, blitz: false, tx: 0.2, ty: 0.3 },
    { role: 'LB', x: 0.42, y: 0.45, blitz: false, tx: 0.38, ty: 0.32 },
    { role: 'RUSH', x: 0.56, y: 0.36, blitz: true, tx: 0.5, ty: 0.68 },
    { role: 'CB', x: 0.8, y: 0.48, blitz: false, tx: 0.8, ty: 0.3 },
    { role: 'FS', x: 0.5, y: 0.2, blitz: false, tx: 0.5, ty: 0.13 },
  ],
};

export function openDefensiveBlitzDesignerModal(game, openModal, opts = {}) {
  let frontKey = String(game?.levelId || '').includes('flag') ? 'Flag 7-Yd Rush' : '4-3 Over';
  let callName = `${frontKey} Fire Zone`;
  let defenders = JSON.parse(JSON.stringify(DEF_FRONT_PRESETS[frontKey]));
  let selectedIdx = 0;

  let savedCalls;
  try {
    savedCalls = JSON.parse(localStorage.getItem(V73_DEF_PLAYBOOK_KEY) || '[]');
    if (!Array.isArray(savedCalls)) savedCalls = [];
  } catch {
    savedCalls = [];
  }

  const isMightyNoBlitz = String(game?.levelId || '').startsWith('bayfl_mighty');

  const drawBoard = (canvas) => {
    if (!canvas) return;
    const ctx = canvas.getContext('2d');
    const w = canvas.width;
    const h = canvas.height;
    ctx.fillStyle = '#0B2418';
    ctx.fillRect(0, 0, w, h);

    // Yard lines + Line of Scrimmage (y = 0.60 * h)
    ctx.strokeStyle = 'rgba(255,255,255,0.16)';
    ctx.lineWidth = 1.5;
    for (let i = 1; i < 6; i++) {
      const y = (h / 6) * i;
      ctx.beginPath();
      ctx.moveTo(20, y);
      ctx.lineTo(w - 20, y);
      ctx.stroke();
    }
    const losY = h * 0.6;
    ctx.strokeStyle = '#38BDF8';
    ctx.lineWidth = 3;
    ctx.beginPath();
    ctx.moveTo(20, losY);
    ctx.lineTo(w - 20, losY);
    ctx.stroke();

    // Offense O-Line + QB reference markers below LOS
    ctx.fillStyle = 'rgba(255,255,255,0.28)';
    [0.4, 0.45, 0.5, 0.55, 0.6].forEach((ox) => {
      ctx.fillRect(ox * w - 9, losY + 10, 18, 14);
    });
    ctx.beginPath();
    ctx.arc(w * 0.5, h * 0.72, 10, 0, Math.PI * 2);
    ctx.fill();

    // Defenders + Blitz / Zone arrows
    defenders.forEach((d, idx) => {
      const x1 = d.x * w;
      const y1 = d.y * h;
      const x2 = d.tx * w;
      const y2 = d.ty * h;

      ctx.strokeStyle = d.blitz ? '#FF5C6C' : '#FCC934';
      ctx.lineWidth = idx === selectedIdx ? 3.5 : 2.5;
      ctx.setLineDash(d.blitz ? [] : [6, 4]);
      ctx.beginPath();
      ctx.moveTo(x1, y1);
      ctx.lineTo(x2, y2);
      ctx.stroke();
      ctx.setLineDash([]);

      // Arrowhead
      const ang = Math.atan2(y2 - y1, x2 - x1);
      ctx.fillStyle = d.blitz ? '#FF5C6C' : '#FCC934';
      ctx.beginPath();
      ctx.moveTo(x2, y2);
      ctx.lineTo(x2 - 11 * Math.cos(ang - 0.45), y2 - 11 * Math.sin(ang - 0.45));
      ctx.lineTo(x2 - 11 * Math.cos(ang + 0.45), y2 - 11 * Math.sin(ang + 0.45));
      ctx.closePath();
      ctx.fill();

      // Defender token
      ctx.fillStyle = idx === selectedIdx ? '#38BDF8' : d.blitz ? '#FF5C6C' : '#0F1722';
      ctx.strokeStyle = '#FFFFFF';
      ctx.lineWidth = 2;
      ctx.beginPath();
      ctx.arc(x1, y1, 15, 0, Math.PI * 2);
      ctx.fill();
      ctx.stroke();

      ctx.fillStyle = '#FFFFFF';
      ctx.font = 'bold 10px sans-serif';
      ctx.textAlign = 'center';
      ctx.fillText(d.role, x1, y1 + 3.5);
    });
  };

  const render = () => {
    const html = `
      <div class="oa-modal-section" style="display:flex;flex-direction:column;gap:11px;">
        ${
          isMightyNoBlitz
            ? `<div style="padding:10px 12px;border-radius:11px;background:rgba(255,92,108,0.16);border:1px solid #ff5c6c;font-size:0.8rem;color:#fff;">
                <strong style="color:#ff5c6c;">BAYFL MIGHTY MITES RULE GUARD:</strong> Blitzing is illegal in Mighty Mites JV/Varsity (15-yd penalty + Coach Warning). Keep LBs/DBs in yellow zone drops!
              </div>`
            : ''
        }

        <div style="display:flex;gap:6px;flex-wrap:wrap;">
          ${Object.keys(DEF_FRONT_PRESETS)
            .map(
              (k) => `
              <button type="button" data-v73-front="${esc(k)}" class="${
                frontKey === k ? 'primary-btn' : 'secondary-btn'
              }" style="padding:6px 11px;font-size:0.76rem;">${esc(k)}</button>`
            )
            .join('')}
        </div>

        <canvas id="v73-def-canvas" width="660" height="360" style="width:100%;border-radius:14px;border:1px solid rgba(255,255,255,0.16);touch-action:none;cursor:crosshair;"></canvas>
        <div style="font-size:0.76rem;color:#94a3b8;">
          Tap any defender circle to select, then tap anywhere on the turf to aim their <strong style="color:#ff5c6c;">Red Blitz Rush</strong> or <strong style="color:#fcc934;">Gold Zone Drop</strong>.
        </div>

        <div style="display:flex;gap:8px;flex-wrap:wrap;align-items:center;">
          <button id="btn-v73-toggle-blitz" type="button" class="secondary-btn">
            Selected (${esc(defenders[selectedIdx]?.role || 'DEF')}): ${defenders[selectedIdx]?.blitz ? '🔴 BLITZ RUSH' : '🟡 ZONE DROP'}
          </button>
          <input id="v73-def-name" type="text" value="${esc(callName)}" class="text-input" style="flex:1;min-width:170px;" />
          <button id="btn-v73-def-save" type="button" class="secondary-btn">Save Call</button>
          <button id="btn-v73-def-png" type="button" class="primary-btn">Export Call Card PNG</button>
        </div>

        ${
          savedCalls.length > 0
            ? `<div style="display:flex;gap:6px;flex-wrap:wrap;">
                ${savedCalls
                  .map(
                    (sc, i) =>
                      `<button type="button" data-v73-load-def="${i}" class="photo-glass-btn" style="font-size:0.74rem;">${esc(sc.name)}</button>`
                  )
                  .join('')}
              </div>`
            : ''
        }
      </div>
    `;

    openModal('Defensive Front & Blitz Pressure Designer', '4-3 • 3-4 • Nickel • 46 Bear • Flag 7-Yd Rush Stunts & Zone Drops', html);

    const canvas = document.getElementById('v73-def-canvas');
    drawBoard(canvas);

    canvas?.addEventListener('pointerdown', (ev) => {
      const rect = canvas.getBoundingClientRect();
      const nx = (ev.clientX - rect.left) / rect.width;
      const ny = (ev.clientY - rect.top) / rect.height;
      let hit = -1;
      defenders.forEach((d, i) => {
        const dist = Math.hypot(d.x - nx, d.y - ny);
        if (dist < 0.055) hit = i;
      });
      if (hit >= 0) {
        selectedIdx = hit;
        render();
      } else if (defenders[selectedIdx]) {
        defenders[selectedIdx].tx = Math.max(0.05, Math.min(0.95, nx));
        defenders[selectedIdx].ty = Math.max(0.06, Math.min(0.88, ny));
        drawBoard(canvas);
      }
    });

    document.querySelectorAll('[data-v73-front]').forEach((b) => {
      b.addEventListener('click', () => {
        frontKey = b.getAttribute('data-v73-front') || '4-3 Over';
        callName = `${frontKey} Pressure`;
        defenders = JSON.parse(JSON.stringify(DEF_FRONT_PRESETS[frontKey]));
        selectedIdx = 0;
        render();
      });
    });

    document.getElementById('btn-v73-toggle-blitz')?.addEventListener('click', () => {
      if (defenders[selectedIdx]) {
        defenders[selectedIdx].blitz = !defenders[selectedIdx].blitz;
        render();
      }
    });

    document.getElementById('v73-def-name')?.addEventListener('input', (e) => {
      callName = e.target.value;
    });

    document.getElementById('btn-v73-def-save')?.addEventListener('click', () => {
      savedCalls.unshift({ name: callName.trim() || frontKey, frontKey, defenders: JSON.parse(JSON.stringify(defenders)) });
      savedCalls = savedCalls.slice(0, 12);
      localStorage.setItem(V73_DEF_PLAYBOOK_KEY, JSON.stringify(savedCalls));
      opts.onNotify?.(`Saved defensive call "${callName}"!`);
      render();
    });

    document.querySelectorAll('[data-v73-load-def]').forEach((b) => {
      b.addEventListener('click', () => {
        const sc = savedCalls[Number(b.getAttribute('data-v73-load-def'))];
        if (sc) {
          frontKey = sc.frontKey;
          callName = sc.name;
          defenders = JSON.parse(JSON.stringify(sc.defenders));
          selectedIdx = 0;
          render();
        }
      });
    });

    document.getElementById('btn-v73-def-png')?.addEventListener('click', () => {
      const out = document.createElement('canvas');
      out.width = 1080;
      out.height = 1350;
      const octx = out.getContext('2d');
      octx.fillStyle = '#070B10';
      octx.fillRect(0, 0, 1080, 1350);
      octx.fillStyle = '#FCC934';
      octx.font = 'bold 42px sans-serif';
      octx.fillText(`DEFENSIVE CALL CARD: ${(callName || frontKey).toUpperCase()}`, 56, 92);
      octx.fillStyle = '#38BDF8';
      octx.font = 'bold 26px sans-serif';
      octx.fillText(`${frontKey} Front • Red = Blitz / Stunt • Gold = Zone Coverage`, 56, 138);
      if (canvas) {
        octx.drawImage(canvas, 56, 185, 968, 560);
      }
      defenders.forEach((d, idx) => {
        const y = 805 + idx * 44;
        octx.fillStyle = d.blitz ? '#FF5C6C' : '#50E39A';
        octx.font = 'bold 23px sans-serif';
        octx.fillText(`${d.role}: ${d.blitz ? 'BLITZ / PRESSURE GAP' : 'COVERAGE ZONE DROP'}`, 72, y);
      });
      downloadCanvasPng(out, 'Sideline_Defensive_CallCard.png', () =>
        opts.onNotify?.('Exported Defensive Call Card .PNG!')
      );
    });
  };

  render();
}

// ============================================================================
// 5. POSTGAME COACH'S HELMET-STICKER / PRIDE-DECAL TRACKER
// ============================================================================

const DECAL_TYPES = [
  { id: 'pancake', label: 'Pancake / Key Block', color: '#FCC934' },
  { id: 'takeaway', label: 'Takeaway / Flag Pull', color: '#50E39A' },
  { id: 'effort', label: '6-Play Hustle & Effort', color: '#38BDF8' },
  { id: 'discipline', label: 'Zero Penalties / Smart', color: '#C084FC' },
  { id: 'big_stop', label: '4th-Down / Clutch Play', color: '#FB923C' },
];

export function openHelmetStickerTrackerModal(familyRoster, openModal, opts = {}) {
  const roster = Array.isArray(familyRoster) ? familyRoster : [];
  let ledger;
  try {
    ledger = JSON.parse(localStorage.getItem(V73_DECALS_KEY) || '{}') || {};
  } catch {
    ledger = {};
  }

  const save = () => localStorage.setItem(V73_DECALS_KEY, JSON.stringify(ledger));

  const totalFor = (k) => {
    const rec = ledger[k] || {};
    return DECAL_TYPES.reduce((sum, d) => sum + Number(rec[d.id] || 0), 0);
  };

  const render = () => {
    const html = `
      <div class="oa-modal-section" style="display:flex;flex-direction:column;gap:11px;">
        <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:8px;">
          <span style="font-size:0.82rem;color:#cbd5e1;">100% real coach-awarded helmet pride decals (starts at 0)</span>
          <button id="btn-v73-decal-png" type="button" class="primary-btn">Export Decal Leaderboard PNG</button>
        </div>

        ${
          roster.length === 0
            ? `<div style="padding:14px;color:var(--text-muted);font-size:0.84rem;">Add athletes on the Players tab to award postgame helmet pride decals.</div>`
            : roster
                .map((p, idx) => {
                  const k = `${p.name}_${p.jersey || idx}`;
                  const rec = ledger[k] || {};
                  const tot = totalFor(k);
                  return `
                    <div style="padding:11px 12px;border-radius:13px;background:rgba(15,23,34,0.92);border:1px solid rgba(252,201,52,0.28);display:flex;flex-direction:column;gap:7px;">
                      <div style="display:flex;justify-content:space-between;align-items:center;">
                        <strong style="color:#fff;font-size:0.92rem;">#${esc(p.jersey || '—')} ${esc(p.name)} (${esc(p.position || 'ATH')})</strong>
                        <span style="font-weight:900;color:#fcc934;font-size:0.92rem;">★ ${tot} Decal${tot === 1 ? '' : 's'}</span>
                      </div>
                      <div style="display:flex;gap:6px;flex-wrap:wrap;">
                        ${DECAL_TYPES.map(
                          (dt) => `
                            <button type="button" data-decal-k="${esc(k)}" data-decal-t="${dt.id}" class="photo-glass-btn" style="font-size:0.72rem;border-color:${dt.color};color:${dt.color};">
                              + ${esc(dt.label)} (${Number(rec[dt.id] || 0)})
                            </button>`
                        ).join('')}
                      </div>
                    </div>`;
                })
                .join('')
        }
      </div>
    `;

    openModal("Coach's Helmet-Sticker & Pride-Decal Tracker", 'Season Hustle, Pancake Block, Takeaway & Discipline Decals', html);

    document.querySelectorAll('[data-decal-k]').forEach((b) => {
      b.addEventListener('click', () => {
        const k = b.getAttribute('data-decal-k');
        const t = b.getAttribute('data-decal-t');
        if (!ledger[k]) ledger[k] = {};
        ledger[k][t] = Number(ledger[k][t] || 0) + 1;
        save();
        render();
      });
    });

    document.getElementById('btn-v73-decal-png')?.addEventListener('click', () => {
      const c = document.createElement('canvas');
      c.width = 1080;
      c.height = 1350;
      const ctx = c.getContext('2d');
      ctx.fillStyle = '#070B10';
      ctx.fillRect(0, 0, 1080, 1350);
      ctx.fillStyle = '#FCC934';
      ctx.font = 'bold 40px sans-serif';
      ctx.fillText('LOCKER-ROOM HELMET PRIDE DECAL LEADERBOARD', 56, 92);

      const ranked = roster
        .map((p, idx) => ({ p, k: `${p.name}_${p.jersey || idx}`, tot: totalFor(`${p.name}_${p.jersey || idx}`) }))
        .sort((a, b) => b.tot - a.tot)
        .slice(0, 16);

      ranked.forEach((row, i) => {
        const y = 165 + i * 68;
        ctx.fillStyle = '#111C2A';
        ctx.fillRect(56, y - 40, 968, 54);
        ctx.fillStyle = '#FFFFFF';
        ctx.font = 'bold 25px sans-serif';
        ctx.fillText(`#${row.p.jersey || '—'} ${row.p.name} (${row.p.position || 'ATH'})`, 78, y - 5);
        ctx.fillStyle = '#FCC934';
        ctx.fillText(`★ ${row.tot} DECALS`, 820, y - 5);
      });
      downloadCanvasPng(c, 'Sideline_Helmet_Decals.png', () =>
        opts.onNotify?.('Exported Helmet Pride-Decal Leaderboard .PNG!')
      );
    });
  };

  render();
}

// ============================================================================
// 6. MULTI-GAME TIEBREAKER & POINT-DIFFERENTIAL CAP CALCULATOR (BY ORGANIZATION)
// ============================================================================

export function openOrgTiebreakerCalculatorModal(savedGames, openModal) {
  const list = Array.isArray(savedGames) ? savedGames : [];
  const orgGroups = getFootballOrganizationGroups();
  let cap = Number(localStorage.getItem(V73_TIEBREAKER_CAP_KEY) || 14);

  const computeCappedStandings = (gamesSubset, diffCap) => {
    const map = new Map();
    const ensure = (nm) => {
      const k = String(nm || 'Team').trim();
      if (!map.has(k)) map.set(k, { team: k, w: 0, l: 0, t: 0, cappedDiff: 0, pa: 0, h2hWins: new Set() });
      return map.get(k);
    };
    for (const g of gamesSubset) {
      if (!g || !g.awayName || !g.homeName) continue;
      const as = Number(g.awayScore || 0);
      const hs = Number(g.homeScore || 0);
      const rawMargin = Math.abs(as - hs);
      const capped = diffCap > 0 ? Math.min(diffCap, rawMargin) : rawMargin;
      const a = ensure(g.awayName);
      const h = ensure(g.homeName);
      a.pa += hs;
      h.pa += as;
      if (as > hs) {
        a.w += 1;
        h.l += 1;
        a.cappedDiff += capped;
        h.cappedDiff -= capped;
        a.h2hWins.add(h.team);
      } else if (hs > as) {
        h.w += 1;
        a.l += 1;
        h.cappedDiff += capped;
        a.cappedDiff -= capped;
        h.h2hWins.add(a.team);
      } else {
        a.t += 1;
        h.t += 1;
      }
    }
    return [...map.values()].sort((x, y) => {
      if (y.w !== x.w) return y.w - x.w;
      if (x.h2hWins.has(y.team) && !y.h2hWins.has(x.team)) return -1;
      if (y.h2hWins.has(x.team) && !x.h2hWins.has(y.team)) return 1;
      if (y.cappedDiff !== x.cappedDiff) return y.cappedDiff - x.cappedDiff;
      return x.pa - y.pa;
    });
  };

  const render = () => {
    const sections = orgGroups
      .map((grp) => {
        const ids = new Set(grp.levels.map((l) => l.id));
        const sub = list.filter((g) => ids.has(g.levelId));
        return { ...grp, games: sub, rows: computeCappedStandings(sub, cap) };
      })
      .filter((s) => s.games.length > 0);

    const html = `
      <div class="oa-modal-section" style="display:flex;flex-direction:column;gap:12px;">
        <div style="padding:11px 12px;border-radius:12px;background:rgba(15,23,34,0.94);border:1px solid rgba(252,201,52,0.3);display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:8px;">
          <div style="font-size:0.8rem;color:#cbd5e1;">
            Tiebreaker Order: <strong>1. W-L</strong> &rarr; <strong>2. Head-to-Head</strong> &rarr; <strong>3. Capped Pt Diff (${cap > 0 ? `&plusmn;${cap}` : 'Uncapped'})</strong> &rarr; <strong>4. Fewest PA</strong>
          </div>
          <div style="display:flex;gap:6px;">
            ${[13, 14, 21, 28, 0]
              .map(
                (v) => `
                <button type="button" data-v73-cap="${v}" class="${cap === v ? 'primary-btn' : 'secondary-btn'}" style="padding:5px 10px;font-size:0.74rem;">
                  ${v === 0 ? 'Uncapped' : `±${v} Cap`}
                </button>`
              )
              .join('')}
          </div>
        </div>

        ${
          sections.length === 0
            ? `<div class="org-section-card" style="--org-accent:#fcc934;">
                <div style="font-weight:800;color:#fcc934;">0 SAVED GAMES YET — ZERO ARTIFICIAL STANDINGS</div>
                <div style="font-size:0.83rem;color:#cbd5e1;">Save real games on the Scoreboard tab and this Tiebreaker Engine will rank tied teams inside each separated Organization section using Head-to-Head and your chosen youth mercy/point-differential cap.</div>
              </div>`
            : sections
                .map(
                  (sec) => `
                  <section class="org-section-card" style="--org-accent:${sec.accent};">
                    <div class="org-section-header">
                      <span class="org-section-title">${esc(sec.title)}</span>
                      <span class="org-section-badge">${sec.games.length} Saved Game${sec.games.length === 1 ? '' : 's'}</span>
                    </div>
                    <div style="display:flex;flex-direction:column;gap:6px;">
                      ${sec.rows
                        .map(
                          (r, idx) => `
                          <div style="padding:8px 11px;border-radius:10px;background:rgba(255,255,255,0.04);display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:6px;">
                            <strong style="color:#fff;">#${idx + 1} ${esc(r.team)} (${r.w}-${r.l}${r.t ? `-${r.t}` : ''})</strong>
                            <span style="font-size:0.78rem;color:#50e39a;font-weight:800;">
                              Capped Diff: ${r.cappedDiff > 0 ? `+${r.cappedDiff}` : r.cappedDiff} &bull; PA: ${r.pa}
                            </span>
                          </div>`
                        )
                        .join('')}
                    </div>
                  </section>`
                )
                .join('')
        }
      </div>
    `;

    openModal('Multi-Game Tiebreaker & Point-Cap Calculator', 'Separated by Organization • H2H + Youth Blowout Cap Engine', html);

    document.querySelectorAll('[data-v73-cap]').forEach((b) => {
      b.addEventListener('click', () => {
        cap = Number(b.getAttribute('data-v73-cap') || 0);
        localStorage.setItem(V73_TIEBREAKER_CAP_KEY, String(cap));
        render();
      });
    });
  };

  render();
}

// ============================================================================
// 7. TAILGATE & TEAM-MEAL POTLUCK SIGN-UP BOARD (ZERO CALENDAR SPAM)
// ============================================================================

const POTLUCK_STATIONS = [
  { id: 'main_subs', label: 'Main Dish / Postgame Subs & Wraps', accent: '#FCC934' },
  { id: 'hydration', label: 'Hydration, Sports Drinks & Water Jugs', accent: '#38BDF8' },
  { id: 'halftime_fruit', label: 'Halftime Orange Slices, Bananas & Fruit', accent: '#50E39A' },
  { id: 'plates_ice', label: 'Plates, Napkins, Cups & Ice Bags', accent: '#C084FC' },
  { id: 'canopy_tent', label: 'Sideline Shade Canopy & Folding Tables', accent: '#FB923C' },
];

export function openTailgatePotluckBoardModal(game, openModal, opts = {}) {
  let board;
  try {
    board = JSON.parse(localStorage.getItem(V73_POTLUCK_KEY) || '{}') || {};
  } catch {
    board = {};
  }
  const save = () => localStorage.setItem(V73_POTLUCK_KEY, JSON.stringify(board));

  const render = () => {
    const html = `
      <div class="oa-modal-section" style="display:flex;flex-direction:column;gap:11px;">
        <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:8px;">
          <span style="font-size:0.8rem;color:#cbd5e1;">Separated by Hospitality Station &bull; Nut-Free / Allergy Tags &bull; 0 Calendar Writes</span>
          <div style="display:flex;gap:8px;">
            <button id="btn-v73-pot-copy" type="button" class="secondary-btn">Copy Group-Chat List</button>
            <button id="btn-v73-pot-png" type="button" class="primary-btn">Export Potluck PNG</button>
          </div>
        </div>

        ${POTLUCK_STATIONS.map((st) => {
          const rec = board[st.id] || { family: '', item: '', nutFree: true };
          return `
            <section class="org-section-card" style="--org-accent:${st.accent};padding:0.85rem 1rem;">
              <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:6px;">
                <strong style="color:#fff;font-size:0.88rem;">${esc(st.label)}</strong>
                <label style="font-size:0.74rem;color:#50e39a;font-weight:800;display:flex;align-items:center;gap:4px;">
                  <input type="checkbox" data-pot-nf="${st.id}" ${rec.nutFree !== false ? 'checked' : ''} />
                  Nut-Free / Allergy-Safe
                </label>
              </div>
              <div style="display:grid;grid-template-columns:1fr 1.3fr;gap:8px;margin-top:6px;">
                <input type="text" data-pot-st="${st.id}" data-pot-f="family" value="${esc(rec.family || '')}" placeholder="Family Name" class="text-input" />
                <input type="text" data-pot-st="${st.id}" data-pot-f="item" value="${esc(rec.item || '')}" placeholder="Item / Qty (e.g. 24 Turkey Sliders)" class="text-input" />
              </div>
            </section>`;
        }).join('')}
      </div>
    `;

    openModal('Tailgate & Team-Meal Potluck Board', 'Gameday Snack, Halftime Fruit & Canopy Sign-Up Sheet', html);

    document.querySelectorAll('[data-pot-st]').forEach((inp) => {
      inp.addEventListener('change', () => {
        const id = inp.getAttribute('data-pot-st');
        const field = inp.getAttribute('data-pot-f');
        if (!board[id]) board[id] = { family: '', item: '', nutFree: true };
        board[id][field] = inp.value.trim();
        save();
      });
    });

    document.querySelectorAll('[data-pot-nf]').forEach((chk) => {
      chk.addEventListener('change', () => {
        const id = chk.getAttribute('data-pot-nf');
        if (!board[id]) board[id] = { family: '', item: '', nutFree: true };
        board[id].nutFree = chk.checked;
        save();
      });
    });

    document.getElementById('btn-v73-pot-copy')?.addEventListener('click', async () => {
      const lines = [`TEAM POTLUCK & HALFTIME SNACKS — ${game?.awayName || 'Away'} @ ${game?.homeName || 'Home'}`];
      for (const st of POTLUCK_STATIONS) {
        const r = board[st.id] || {};
        lines.push(
          `• ${st.label}: ${r.family ? `${r.family} (${r.item || 'Bringing'})` : 'OPEN'}${
            r.nutFree !== false ? ' [Nut-Free]' : ''
          }`
        );
      }
      try {
        await navigator.clipboard.writeText(lines.join('\n'));
        opts.onNotify?.('Copied Team Potluck Sign-Up Sheet to clipboard!');
      } catch {
        opts.onNotify?.(lines.join('  '));
      }
    });

    document.getElementById('btn-v73-pot-png')?.addEventListener('click', () => {
      const c = document.createElement('canvas');
      c.width = 1080;
      c.height = 1350;
      const ctx = c.getContext('2d');
      ctx.fillStyle = '#070B10';
      ctx.fillRect(0, 0, 1080, 1350);
      ctx.fillStyle = '#FCC934';
      ctx.font = 'bold 38px sans-serif';
      ctx.fillText('TAILGATE & TEAM-MEAL POTLUCK SIGN-UP BOARD', 56, 88);
      ctx.fillStyle = '#38BDF8';
      ctx.font = 'bold 26px sans-serif';
      ctx.fillText(`${game?.awayName || 'Away'} @ ${game?.homeName || 'Home'}`, 56, 132);

      POTLUCK_STATIONS.forEach((st, idx) => {
        const r = board[st.id] || {};
        const top = 190 + idx * 205;
        ctx.fillStyle = '#111C2B';
        ctx.fillRect(56, top, 968, 175);
        ctx.fillStyle = st.accent;
        ctx.fillRect(56, top, 10, 175);
        ctx.font = 'bold 27px sans-serif';
        ctx.fillText(st.label.toUpperCase(), 88, top + 46);
        ctx.fillStyle = '#FFFFFF';
        ctx.font = 'bold 24px sans-serif';
        ctx.fillText(`Family: ${r.family || 'OPEN SLOT'}   •   Item: ${r.item || '—'}`, 88, top + 98);
        ctx.fillStyle = r.nutFree !== false ? '#50E39A' : '#FCC934';
        ctx.font = 'bold 21px sans-serif';
        ctx.fillText(r.nutFree !== false ? '✓ NUT-FREE / ALLERGY-SAFE' : 'ALLERGY NOTE: CHECK INGREDIENTS', 88, top + 142);
      });

      downloadCanvasPng(c, 'Sideline_Team_Potluck.png', () =>
        opts.onNotify?.('Exported Team Potluck Poster .PNG!')
      );
    });
  };

  render();
}
