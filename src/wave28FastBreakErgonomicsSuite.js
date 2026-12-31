/**
 * Sideline Family — Wave 1 of 10 (v9.1.0):
 * Fast-Break Touch UX & Live Scoreboard Ergonomics Suite
 *
 * Slotted cleanly on the Live Scorekeeper deck + Hub 1 (Game Control, Clocks & Officiating):
 * 1. Swipe-the-Field Ball Spotter (continuous pointer drag across #gridiron-svg + precision modal)
 * 2. One-Thumb Quick-Correction Bar (inline -1 Yd, +1 Yd, Flip Poss, ±15s Clock, ±1 Score micro-drawer)
 * 3. Custom Team Play-Action Shortcuts (4-button strip for Tackle / Youth Flag / 7v7 + Customizer)
 * 4. Drive-Start & Turnover Auto-Spotter (Touchback, Net Punt, Missed FG, Downs, INT/Fumble Return)
 * 5. Quarter-Break & Halftime Transition Checklist (0:00 banner + 2H deferral, timeouts & MPR check)
 */

const STORAGE_KEY_WAVE28 = 'sideline_wave28_fastbreak_v91';

const SHORTCUT_CATALOG = [
  { id: 'first_down', label: '1st Down', badge: '1ST', desc: 'Award 1st down & reset chains' },
  { id: 'sack_5', label: 'Sack (−5)', badge: 'SACK', desc: 'Loss of 5 yds & advance down' },
  { id: 'inc_pass', label: 'Incomplete', badge: 'INC', desc: '0 yds & advance next down' },
  { id: 'turnover_here', label: 'Downs / Flip ⇄', badge: 'FLIP', desc: 'Flip possession at current spot' },
  { id: 'timeout_poss', label: 'Timeout', badge: 'T.O.', desc: 'Charge timeout to ball-carrier team' },
  { id: 'flag_pull', label: 'Flag Pull (+3)', badge: 'PULL', desc: 'Gain of 3 yds & flag pull' },
  { id: 'flag_7s_sack', label: '7s Pass Loss', badge: '7.0s', desc: 'Flag 7s coverage sack / loss of down' },
  { id: 'seven_stop_2', label: '+2 Def Stop', badge: '+2', desc: 'Credit defense +2 pts (7v7 stop)' },
  { id: 'seven_int_3', label: '+3 Def INT', badge: '+3', desc: 'Credit defense +3 pts (7v7 INT)' },
  { id: 'seven_sack_2', label: '+2 4s Sack', badge: '+2', desc: 'Credit defense +2 pts (4.0s sack)' },
  { id: 'drive_spotter', label: 'Punt / Drive ⇄', badge: 'SPOT', desc: 'Open Drive-Start & Turnover Auto-Spotter' },
  { id: 'qtr_check', label: 'Qtr / Half Check', badge: 'QTR', desc: 'Open Quarter-Break & Halftime Checklist' },
];

const PRESET_PROFILES = {
  tackle: ['first_down', 'sack_5', 'drive_spotter', 'timeout_poss'],
  flag: ['flag_pull', 'first_down', 'flag_7s_sack', 'turnover_here'],
  seven: ['seven_stop_2', 'seven_int_3', 'seven_sack_2', 'first_down'],
};

function esc(str) {
  return String(str ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
}

export function loadWave28Prefs() {
  try {
    const raw = localStorage.getItem(STORAGE_KEY_WAVE28);
    const parsed = raw ? JSON.parse(raw) : {};
    return {
      quickFixOpen: parsed.quickFixOpen === true,
      dragMode: parsed.dragMode === 'play' ? 'play' : 'spot', // 'spot' (New 1st) | 'play' (Measure Gain/Loss)
      profileMode: ['auto', 'tackle', 'flag', 'seven', 'custom'].includes(parsed.profileMode)
        ? parsed.profileMode
        : 'auto',
      customIds:
        Array.isArray(parsed.customIds) && parsed.customIds.length === 4
          ? parsed.customIds
          : [...PRESET_PROFILES.tackle],
      lastHash: ['L', 'M', 'R'].includes(parsed.lastHash) ? parsed.lastHash : 'M',
    };
  } catch (_e) {
    return {
      quickFixOpen: false,
      dragMode: 'spot',
      profileMode: 'auto',
      customIds: [...PRESET_PROFILES.tackle],
      lastHash: 'M',
    };
  }
}

export function saveWave28Prefs(patch) {
  const next = { ...loadWave28Prefs(), ...patch };
  try {
    localStorage.setItem(STORAGE_KEY_WAVE28, JSON.stringify(next));
  } catch (_e) {
    // ignore storage quota errors
  }
  return next;
}

export function formatFootballYardSpot(game) {
  const fl = Math.max(40, Number(game?.fieldLength) || 100);
  const mid = Math.floor(fl / 2);
  const ball = Math.min(fl - 1, Math.max(1, Math.round(Number(game?.ballOn) || mid)));
  if (ball === mid) return `${mid} MIDFIELD`;
  const awayHasBall = game?.possession !== 'home';
  if (awayHasBall) {
    return ball < mid ? `OWN ${ball}` : `OPP ${fl - ball}`;
  }
  return ball > mid ? `OWN ${fl - ball}` : `OPP ${ball}`;
}

function resolveActiveShortcutIds(game, prefs) {
  if (prefs.profileMode === 'custom') return prefs.customIds;
  if (prefs.profileMode === 'tackle' || prefs.profileMode === 'flag' || prefs.profileMode === 'seven') {
    return PRESET_PROFILES[prefs.profileMode];
  }
  const lid = String(game?.levelId || '').toLowerCase();
  if (lid.includes('7v7')) return PRESET_PROFILES.seven;
  if (lid.includes('flag') || Number(game?.fieldLength) <= 50) return PRESET_PROFILES.flag;
  return PRESET_PROFILES.tackle;
}

// ============================================================================
// 1. CONTINUOUS SWIPE-THE-FIELD BALL SPOTTER ON #gridiron-svg
// ============================================================================
export function attachSwipeFieldBallSpotter(svgEl, getContext) {
  if (!svgEl || svgEl.dataset.wave28SwipeAttached === '1') return;
  svgEl.dataset.wave28SwipeAttached = '1';
  svgEl.style.touchAction = 'pan-y';
  svgEl.style.cursor = 'ew-resize';

  let dragging = false;
  let startYard = null;
  let previewYard = null;

  function clientXToYard(clientX, fieldLen) {
    const rect = svgEl.getBoundingClientRect();
    if (!rect.width) return 1;
    const relX = ((clientX - rect.left) / rect.width) * 680;
    const endzoneW = 58;
    const playW = 680 - endzoneW * 2;
    const raw = Math.round(((relX - endzoneW) / playW) * fieldLen);
    return Math.min(fieldLen - 1, Math.max(1, raw));
  }

  svgEl.addEventListener('pointerdown', (e) => {
    const ctx = getContext();
    if (!ctx || ctx.isReadOnly()) return;
    if (e.button !== undefined && e.button !== 0) return;
    dragging = true;
    startYard = ctx.game.ballOn;
    previewYard = clientXToYard(e.clientX, Math.max(40, Number(ctx.game.fieldLength) || 100));
    try {
      svgEl.setPointerCapture(e.pointerId);
    } catch (_err) {
      // ignore synthetic events
    }
    ctx.pushUndo();
    ctx.previewSpot(previewYard);
  });

  svgEl.addEventListener('pointermove', (e) => {
    if (!dragging) return;
    const ctx = getContext();
    if (!ctx || ctx.isReadOnly()) return;
    const yd = clientXToYard(e.clientX, Math.max(40, Number(ctx.game.fieldLength) || 100));
    if (yd !== previewYard) {
      previewYard = yd;
      ctx.previewSpot(previewYard);
    }
  });

  function finishDrag(e) {
    if (!dragging) return;
    dragging = false;
    try {
      svgEl.releasePointerCapture(e.pointerId);
    } catch (_err) {
      // ignore
    }
    const ctx = getContext();
    if (!ctx || ctx.isReadOnly() || previewYard === null) return;
    const prefs = loadWave28Prefs();
    ctx.commitSpot(startYard, previewYard, prefs.dragMode);
    startYard = null;
    previewYard = null;
  }

  svgEl.addEventListener('pointerup', finishDrag);
  svgEl.addEventListener('pointercancel', finishDrag);
}

// ============================================================================
// 2 & 3. INLINE FAST-BREAK SHORTCUTS + ONE-THUMB QUICK-CORRECTION BAR + 0:00 BANNER
// ============================================================================
export function renderFastBreakScoreboardDeck(hostEl, turfBadgeEl, game, levelSpec, callbacks) {
  if (turfBadgeEl) {
    const prefs = loadWave28Prefs();
    const spotLabel = formatFootballYardSpot(game);
    const modeText = prefs.dragMode === 'play' ? 'Drag: Play Gain' : 'Drag: Spot 1st';
    turfBadgeEl.innerHTML = `
      <span style="padding:3px 8px;border-radius:999px;background:rgba(56,189,248,0.14);border:1px solid rgba(56,189,248,0.38);color:#7dd3fc;font-size:0.71rem;font-weight:800;">${esc(spotLabel)}</span>
      <button type="button" id="btn-turf-drag-mode" style="padding:3px 8px;border-radius:999px;background:rgba(252,201,52,0.15);border:1px solid rgba(252,201,52,0.4);color:#fcc934;font-size:0.71rem;font-weight:800;cursor:pointer;" title="Switch field swipe behavior between spotting a fresh 1st down vs measuring play gain/loss">${esc(modeText)}</button>
      <button type="button" id="btn-turf-drive-spot" style="padding:3px 8px;border-radius:999px;background:rgba(255,255,255,0.08);border:1px solid rgba(255,255,255,0.18);color:#e2e8f0;font-size:0.71rem;font-weight:700;cursor:pointer;">Drive / Punt ⇄</button>
    `;
    turfBadgeEl.querySelector('#btn-turf-drag-mode')?.addEventListener('click', () => {
      const cur = loadWave28Prefs();
      const nextMode = cur.dragMode === 'play' ? 'spot' : 'play';
      saveWave28Prefs({ dragMode: nextMode });
      callbacks.onRerender();
      callbacks.onNotify?.(
        nextMode === 'play'
          ? 'Field Swipe Mode: Measure Play Gain / Chains'
          : 'Field Swipe Mode: Spot Fresh 1st Down'
      );
    });
    turfBadgeEl.querySelector('#btn-turf-drive-spot')?.addEventListener('click', () => {
      callbacks.onOpenDriveSpotter();
    });
  }

  if (!hostEl) return;
  const prefs = loadWave28Prefs();
  const activeIds = resolveActiveShortcutIds(game, prefs);
  const clockAtZero = Number(game?.clockSeconds) === 0 && game?.status !== 'final';
  const totalP = Math.max(2, Number(game?.totalPeriods) || 4);
  const isHalftime = Number(game?.period) === Math.floor(totalP / 2);

  const shortcutBtnsHtml = activeIds
    .map((id) => {
      const item = SHORTCUT_CATALOG.find((s) => s.id === id) || SHORTCUT_CATALOG[0];
      return `
        <button type="button" data-fb-shortcut="${esc(item.id)}" style="flex:1 1 105px;display:flex;align-items:center;justify-content:center;gap:5px;padding:7px 9px;border-radius:11px;background:rgba(17,27,40,0.92);border:1px solid rgba(255,255,255,0.13);color:#f8fafc;font-size:0.76rem;font-weight:800;cursor:pointer;">
          <span style="padding:1px 5px;border-radius:6px;background:rgba(252,201,52,0.18);color:#fcc934;font-size:0.66rem;">${esc(item.badge)}</span>
          <span>${esc(item.label)}</span>
        </button>
      `;
    })
    .join('');

  hostEl.innerHTML = `
    ${
      clockAtZero
        ? `<div style="margin-bottom:8px;padding:9px 12px;border-radius:13px;background:linear-gradient(135deg,rgba(252,201,52,0.18),rgba(16,28,42,0.95));border:1px solid rgba(252,201,52,0.55);display:flex;flex-wrap:wrap;align-items:center;justify-content:space-between;gap:8px;">
            <div style="font-size:0.8rem;color:#fef3c7;">
              <strong style="color:#fcc934;">⏱ 0:00 ${isHalftime ? 'HALFTIME TRANSITION' : 'END OF PERIOD'}:</strong>
              ${isHalftime ? 'Verify 2H deferred kickoff, timeout reset & MPR snaps.' : 'Swap field direction & advance clock cleanly.'}
            </div>
            <button type="button" id="btn-fb-open-qtr-banner" style="padding:6px 12px;border-radius:999px;background:#fcc934;color:#10161e;border:none;font-size:0.75rem;font-weight:900;cursor:pointer;">Open Transition Checklist ›</button>
          </div>`
        : ''
    }
    <div style="padding:8px 10px;border-radius:14px;background:rgba(10,16,25,0.82);border:1px solid rgba(255,255,255,0.09);margin-bottom:10px;">
      <div style="display:flex;flex-wrap:wrap;align-items:center;gap:6px;">
        ${shortcutBtnsHtml}
        <button type="button" id="btn-fb-toggle-quickfix" aria-expanded="${prefs.quickFixOpen ? 'true' : 'false'}" style="padding:7px 10px;border-radius:11px;background:${prefs.quickFixOpen ? '#fcc934' : 'rgba(252,201,52,0.14)'};color:${prefs.quickFixOpen ? '#10161e' : '#fcc934'};border:1px solid rgba(252,201,52,0.38);font-size:0.74rem;font-weight:800;cursor:pointer;white-space:nowrap;">
          Quick Fix ${prefs.quickFixOpen ? '▴' : '▾'}
        </button>
        <button type="button" id="btn-fb-edit-shortcuts" title="Customize 4 Fast-Break Shortcuts" style="padding:7px 9px;border-radius:11px;background:rgba(255,255,255,0.06);color:#cbd5e1;border:1px solid rgba(255,255,255,0.12);font-size:0.74rem;font-weight:700;cursor:pointer;">⚙</button>
      </div>
      ${
        prefs.quickFixOpen
          ? `<div style="margin-top:8px;padding-top:8px;border-top:1px solid rgba(255,255,255,0.08);display:flex;flex-wrap:wrap;gap:6px;align-items:center;">
              <button type="button" data-qf-act="yd_minus1" class="inline-action-btn">−1 Yd</button>
              <button type="button" data-qf-act="yd_plus1" class="inline-action-btn">+1 Yd</button>
              <button type="button" data-qf-act="flip_poss" class="inline-action-btn">Flip Poss ⇄</button>
              <button type="button" data-qf-act="clk_minus15" class="inline-action-btn">−15s Clock</button>
              <button type="button" data-qf-act="clk_plus15" class="inline-action-btn">+15s Clock</button>
              <button type="button" data-qf-act="away_minus1" class="inline-action-btn">${esc(game.awayName)} −1</button>
              <button type="button" data-qf-act="away_plus1" class="inline-action-btn">${esc(game.awayName)} +1</button>
              <button type="button" data-qf-act="home_minus1" class="inline-action-btn">${esc(game.homeName)} −1</button>
              <button type="button" data-qf-act="home_plus1" class="inline-action-btn">${esc(game.homeName)} +1</button>
              <button type="button" data-qf-act="qtr_check" class="inline-action-btn" style="border-color:rgba(252,201,52,0.45);color:#fcc934;">Qtr / Half Check</button>
            </div>`
          : ''
      }
    </div>
  `;

  hostEl.querySelector('#btn-fb-open-qtr-banner')?.addEventListener('click', () => {
    callbacks.onOpenTransitionChecklist();
  });

  hostEl.querySelector('#btn-fb-toggle-quickfix')?.addEventListener('click', () => {
    saveWave28Prefs({ quickFixOpen: !prefs.quickFixOpen });
    callbacks.onRerender();
  });

  hostEl.querySelector('#btn-fb-edit-shortcuts')?.addEventListener('click', () => {
    callbacks.onOpenShortcutsCustomizer();
  });

  hostEl.querySelectorAll('[data-fb-shortcut]').forEach((btn) => {
    btn.addEventListener('click', () => {
      callbacks.onTriggerShortcut(btn.getAttribute('data-fb-shortcut'));
    });
  });

  hostEl.querySelectorAll('[data-qf-act]').forEach((btn) => {
    btn.addEventListener('click', () => {
      callbacks.onQuickFixAction(btn.getAttribute('data-qf-act'));
    });
  });
}

// ============================================================================
// MODAL 1: PRECISION SWIPE-THE-FIELD BALL SPOTTER
// ============================================================================
export function openSwipeFieldSpotterModal(game, openModal, callbacks) {
  const fl = Math.max(40, Number(game?.fieldLength) || 100);
  const mid = Math.floor(fl / 2);
  let draftYard = Math.min(fl - 1, Math.max(1, Math.round(Number(game?.ballOn) || mid)));
  let draftDown = Math.min(4, Math.max(1, Number(game?.down) || 1));
  let resetFirst = true;
  const prefs = loadWave28Prefs();
  let hash = prefs.lastHash;

  function renderHtml() {
    const tempGame = { ...game, ballOn: draftYard };
    const spotText = formatFootballYardSpot(tempGame);
    return `
      <div style="display:flex;flex-direction:column;gap:12px;">
        <div style="padding:14px;border-radius:14px;background:linear-gradient(135deg,#0f291e,#0b1522);border:1px solid rgba(80,227,154,0.4);text-align:center;">
          <div style="font-size:0.72rem;font-weight:800;color:#50e39a;letter-spacing:0.08em;">LIVE BALL SPOT (${fl}-YD TURF • ${esc(hash)} HASH)</div>
          <div id="w28-spot-readout" style="font-size:1.85rem;font-weight:900;color:#ffffff;margin-top:4px;">${esc(spotText)}</div>
          <div style="font-size:0.8rem;color:#94a3b8;margin-top:2px;">Possession: <strong style="color:#fcc934;">${esc(game.possession === 'home' ? game.homeName : game.awayName)}</strong> • Raw Grid Coordinate: ${draftYard}-Yd</div>
          <input id="w28-spot-slider" type="range" min="1" max="${fl - 1}" value="${draftYard}" style="width:100%;margin-top:12px;accent-color:#fcc934;" />
          <div style="display:flex;justify-content:space-between;font-size:0.72rem;color:#94a3b8;">
            <span>${esc(game.awayName)} Goal (1)</span>
            <span>Midfield (${mid})</span>
            <span>${esc(game.homeName)} Goal (${fl - 1})</span>
          </div>
        </div>

        <div style="display:flex;flex-wrap:wrap;gap:6px;">
          ${[-10, -5, -1, 1, 5, 10]
            .map(
              (d) =>
                `<button type="button" data-spot-nudge="${d}" class="secondary-btn" style="flex:1 1 65px;">${d > 0 ? `+${d}` : d} Yd</button>`
            )
            .join('')}
        </div>

        <div style="display:grid;grid-template-columns:repeat(3,1fr);gap:8px;">
          ${['L', 'M', 'R']
            .map(
              (h) =>
                `<button type="button" data-spot-hash="${h}" class="secondary-btn" style="border-color:${hash === h ? '#fcc934' : 'rgba(255,255,255,0.14)'};color:${hash === h ? '#fcc934' : '#e2e8f0'};">${h === 'L' ? 'Left Hash' : h === 'M' ? 'Middle' : 'Right Hash'}</button>`
            )
            .join('')}
        </div>

        <div style="display:grid;grid-template-columns:1fr 1fr;gap:8px;">
          <button type="button" id="w28-mode-first" class="secondary-btn" style="border-color:${resetFirst ? '#50e39a' : 'rgba(255,255,255,0.14)'};color:${resetFirst ? '#50e39a' : '#e2e8f0'};">Spot Fresh 1st Down</button>
          <button type="button" id="w28-mode-keep" class="secondary-btn" style="border-color:${!resetFirst ? '#38bdf8' : 'rgba(255,255,255,0.14)'};color:${!resetFirst ? '#38bdf8' : '#e2e8f0'};">Keep Current Down (${draftDown})</button>
        </div>

        <button type="button" id="w28-apply-spot" class="primary-btn" style="width:100%;padding:12px;font-weight:900;">✓ Spot Ball at ${esc(spotText)}</button>
      </div>
    `;
  }

  const body = openModal(
    'Swipe-the-Field Ball Spotter',
    'Precision yard-line slider, hash-mark selector & 1st-down control'
  );
  if (!body) return;
  function rebindSpotter() {
    body.innerHTML = renderHtml();
    body.querySelector('#w28-spot-slider')?.addEventListener('input', (e) => {
      draftYard = Number(e.target.value);
      const tempGame = { ...game, ballOn: draftYard };
      const st = formatFootballYardSpot(tempGame);
      const rd = body.querySelector('#w28-spot-readout');
      if (rd) rd.textContent = st;
      const ap = body.querySelector('#w28-apply-spot');
      if (ap) ap.textContent = `✓ Spot Ball at ${st}`;
    });
    body.querySelectorAll('[data-spot-nudge]').forEach((b) => {
      b.addEventListener('click', () => {
        const delta = Number(b.getAttribute('data-spot-nudge'));
        const dir = game.possession === 'home' ? -1 : 1;
        draftYard = Math.min(fl - 1, Math.max(1, draftYard + delta * dir));
        rebindSpotter();
      });
    });
    body.querySelectorAll('[data-spot-hash]').forEach((b) => {
      b.addEventListener('click', () => {
        hash = b.getAttribute('data-spot-hash');
        saveWave28Prefs({ lastHash: hash });
        rebindSpotter();
      });
    });
    body.querySelector('#w28-mode-first')?.addEventListener('click', () => {
      resetFirst = true;
      rebindSpotter();
    });
    body.querySelector('#w28-mode-keep')?.addEventListener('click', () => {
      resetFirst = false;
      rebindSpotter();
    });
    body.querySelector('#w28-apply-spot')?.addEventListener('click', () => {
      callbacks.onApplyBallSpot(draftYard, resetFirst, hash);
    });
  }
  rebindSpotter();
}

// ============================================================================
// MODAL 2: DRIVE-START & TURNOVER AUTO-SPOTTER
// ============================================================================
export function openDriveStartAndTurnoverModal(game, openModal, callbacks) {
  const fl = Math.max(40, Number(game?.fieldLength) || 100);
  const isShortField = fl <= 60;
  const curSide = game?.possession === 'home' ? 'home' : 'away';
  const nextSide = curSide === 'away' ? 'home' : 'away';
  const nextTeamName = nextSide === 'home' ? game.homeName : game.awayName;

  function ownYardForSide(side, ownYd) {
    const clampedOwn = Math.min(fl - 1, Math.max(1, ownYd));
    return side === 'away' ? clampedOwn : fl - clampedOwn;
  }

  let netPuntYds = isShortField ? 20 : 35;

  function computePuntSpot() {
    const dir = curSide === 'away' ? 1 : -1;
    const raw = Number(game.ballOn || Math.floor(fl / 2)) + dir * netPuntYds;
    if (raw <= 0 || raw >= fl) {
      return ownYardForSide(nextSide, isShortField ? 5 : 20);
    }
    return Math.min(fl - 1, Math.max(1, raw));
  }

  let customOwnYd = isShortField ? 5 : 25;

  function renderHtml() {
    const puntSpot = computePuntSpot();
    const puntReadout = formatFootballYardSpot({ ...game, possession: nextSide, ballOn: puntSpot });

    return `
      <div style="display:flex;flex-direction:column;gap:10px;">
        <div style="padding:12px;border-radius:13px;background:rgba(15,24,36,0.92);border:1px solid rgba(252,201,52,0.35);">
          <div style="font-size:0.73rem;font-weight:800;color:#fcc934;">AUTOMATIC POSSESSION FLIP &amp; 1ST DOWN RESET</div>
          <div style="font-size:0.9rem;color:#f8fafc;margin-top:3px;">New Offense: <strong>${esc(nextTeamName)}</strong> (flipping from ${esc(curSide === 'home' ? game.homeName : game.awayName)})</div>
        </div>

        <div style="display:grid;grid-template-columns:1fr 1fr;gap:8px;">
          <button type="button" id="w28-drv-downs" class="secondary-btn" style="padding:11px;text-align:left;">
            <strong style="color:#ff5c6c;display:block;">Turnover on Downs ⇄</strong>
            <span style="font-size:0.75rem;color:#94a3b8;">Flip at current spot (${esc(formatFootballYardSpot({ ...game, possession: nextSide }))})</span>
          </button>
          <button type="button" id="w28-drv-missfg" class="secondary-btn" style="padding:11px;text-align:left;">
            <strong style="color:#38bdf8;display:block;">Missed FG Takeover ⇄</strong>
            <span style="font-size:0.75rem;color:#94a3b8;">Spot at LOS / Own 20 min</span>
          </button>
          <button type="button" id="w28-drv-tb20" class="secondary-btn" style="padding:11px;text-align:left;">
            <strong style="color:#50e39a;display:block;">Touchback (${isShortField ? 'Own 5' : 'Own 20'})</strong>
            <span style="font-size:0.75rem;color:#94a3b8;">Punt / NFHS / Youth touchback</span>
          </button>
          <button type="button" id="w28-drv-tb25" class="secondary-btn" style="padding:11px;text-align:left;">
            <strong style="color:#fcc934;display:block;">Kickoff Touchback (${isShortField ? 'Own 10' : 'Own 25'})</strong>
            <span style="font-size:0.75rem;color:#94a3b8;">NCAA / Free-kick touchback</span>
          </button>
        </div>

        <div style="padding:12px;border-radius:13px;background:rgba(15,24,36,0.85);border:1px solid rgba(255,255,255,0.1);">
          <div style="display:flex;justify-content:space-between;align-items:center;">
            <strong style="font-size:0.84rem;color:#f8fafc;">Net Punt Auto-Spotter (${netPuntYds} net yds)</strong>
            <span style="font-size:0.8rem;color:#50e39a;font-weight:800;">→ ${esc(nextTeamName)} ${esc(puntReadout)}</span>
          </div>
          <div style="display:flex;gap:6px;margin-top:8px;flex-wrap:wrap;">
            ${[20, 30, 35, 40, 45]
              .map(
                (y) =>
                  `<button type="button" data-punt-net="${y}" class="secondary-btn" style="flex:1;border-color:${netPuntYds === y ? '#fcc934' : 'rgba(255,255,255,0.14)'};">+${y}y</button>`
              )
              .join('')}
          </div>
          <button type="button" id="w28-drv-apply-punt" class="primary-btn" style="width:100%;margin-top:8px;">✓ Apply Punt &amp; Flip to ${esc(nextTeamName)} (${esc(puntReadout)})</button>
        </div>

        <div style="padding:12px;border-radius:13px;background:rgba(15,24,36,0.85);border:1px solid rgba(255,255,255,0.1);">
          <strong style="font-size:0.84rem;color:#f8fafc;">INT / Fumble / Kick Return Exact Yard Line (${esc(nextTeamName)} Own ${customOwnYd})</strong>
          <input id="w28-custom-own" type="range" min="1" max="${fl - 1}" value="${customOwnYd}" style="width:100%;margin-top:8px;accent-color:#38bdf8;" />
          <button type="button" id="w28-drv-apply-custom" class="secondary-btn" style="width:100%;margin-top:6px;border-color:#38bdf8;color:#7dd3fc;font-weight:800;">✓ Spot ${esc(nextTeamName)} Drive at ${customOwnYd <= Math.floor(fl / 2) ? `Own ${customOwnYd}` : `Opp ${fl - customOwnYd}`}</button>
        </div>
      </div>
    `;
  }

  const body = openModal(
    'Drive-Start & Turnover Auto-Spotter',
    '1-tap possession flip, touchbacks, net punts & exact return spots'
  );
  if (!body) return;
  function rebindDrive() {
    body.innerHTML = renderHtml();
    const tb20Spot = ownYardForSide(nextSide, isShortField ? 5 : 20);
    const tb25Spot = ownYardForSide(nextSide, isShortField ? 10 : 25);

    body.querySelector('#w28-drv-downs')?.addEventListener('click', () => {
      callbacks.onApplyDriveTurnover(nextSide, game.ballOn, 'Turnover on Downs');
    });
    body.querySelector('#w28-drv-missfg')?.addEventListener('click', () => {
      const minOwn20 = ownYardForSide(nextSide, isShortField ? 5 : 20);
      const spot =
        nextSide === 'away' ? Math.max(minOwn20, game.ballOn) : Math.min(minOwn20, game.ballOn);
      callbacks.onApplyDriveTurnover(nextSide, spot, 'Missed FG Takeover');
    });
    body.querySelector('#w28-drv-tb20')?.addEventListener('click', () => {
      callbacks.onApplyDriveTurnover(
        nextSide,
        tb20Spot,
        `Touchback (${isShortField ? 'Own 5' : 'Own 20'})`
      );
    });
    body.querySelector('#w28-drv-tb25')?.addEventListener('click', () => {
      callbacks.onApplyDriveTurnover(
        nextSide,
        tb25Spot,
        `Kickoff Touchback (${isShortField ? 'Own 10' : 'Own 25'})`
      );
    });
    body.querySelectorAll('[data-punt-net]').forEach((b) => {
      b.addEventListener('click', () => {
        netPuntYds = Number(b.getAttribute('data-punt-net'));
        rebindDrive();
      });
    });
    body.querySelector('#w28-drv-apply-punt')?.addEventListener('click', () => {
      callbacks.onApplyDriveTurnover(nextSide, computePuntSpot(), `Punt (+${netPuntYds} net yds)`);
    });
    body.querySelector('#w28-custom-own')?.addEventListener('input', (e) => {
      customOwnYd = Number(e.target.value);
      const btn = body.querySelector('#w28-drv-apply-custom');
      if (btn) {
        btn.textContent = `✓ Spot ${nextTeamName} Drive at ${
          customOwnYd <= Math.floor(fl / 2) ? `Own ${customOwnYd}` : `Opp ${fl - customOwnYd}`
        }`;
      }
    });
    body.querySelector('#w28-drv-apply-custom')?.addEventListener('click', () => {
      callbacks.onApplyDriveTurnover(
        nextSide,
        ownYardForSide(nextSide, customOwnYd),
        'Turnover / Kick Return Spot'
      );
    });
  }
  rebindDrive();
}

// ============================================================================
// MODAL 3: QUARTER-BREAK & HALFTIME TRANSITION CHECKLIST
// ============================================================================
export function openQuarterHalftimeTransitionModal(
  game,
  levelSpec,
  familyRoster,
  openModal,
  callbacks
) {
  const totalP = Math.max(2, Number(game?.totalPeriods) || 4);
  const curP = Math.max(1, Number(game?.period) || 1);
  const isHalftime = curP === Math.floor(totalP / 2);
  const isEndReg = curP >= totalP;
  const maxTo = Number(levelSpec?.timeoutsPerHalf ?? 3);

  const openingRec = game?.openingReceiver === 'home' ? 'home' : 'away';
  const secondHalfRec = openingRec === 'away' ? 'home' : 'away';
  const secondHalfTeam = secondHalfRec === 'home' ? game.homeName : game.awayName;

  const minPlaysTarget = Number(levelSpec?.minPlays || 6);
  const snapsMap = game?.playerSnaps && typeof game.playerSnaps === 'object' ? game.playerSnaps : {};
  const rosterArr = Array.isArray(familyRoster) ? familyRoster : [];
  const underMpr = rosterArr.filter((p) => {
    const tag = p.jersey ? `#${p.jersey} ${p.name}` : p.name;
    const count = Number(snapsMap[tag] ?? snapsMap[p.name] ?? 0);
    return count < minPlaysTarget;
  });

  const html = `
    <div style="display:flex;flex-direction:column;gap:11px;">
      <div style="padding:13px;border-radius:14px;background:linear-gradient(135deg,rgba(252,201,52,0.16),rgba(15,23,36,0.95));border:1px solid rgba(252,201,52,0.45);">
        <div style="font-size:0.72rem;font-weight:900;color:#fcc934;letter-spacing:0.08em;">
          ${isEndReg ? 'END OF REGULATION CHECK' : isHalftime ? 'HALFTIME TRANSITION CHECKLIST' : `PERIOD ${curP} → PERIOD ${curP + 1} TRANSITION`}
        </div>
        <div style="font-size:1.05rem;font-weight:800;color:#ffffff;margin-top:3px;">
          ${esc(game.awayName)} ${game.awayScore} — ${game.homeScore} ${esc(game.homeName)}
        </div>
      </div>

      <div class="saved-item-card">
        <strong>1. Field Direction &amp; Wind Orientation</strong>
        <div style="font-size:0.82rem;color:#cbd5e1;margin-top:3px;">
          ${isHalftime ? 'Teams choose ends for 2nd Half kickoff.' : 'Teams swap defended goal lines for the new quarter while preserving relative yard line.'}
        </div>
      </div>

      <div class="saved-item-card">
        <strong>2. ${isHalftime ? '2nd-Half Deferred Kickoff Possession' : 'Drive Continuation'}</strong>
        <div style="font-size:0.82rem;color:#cbd5e1;margin-top:3px;">
          ${
            isHalftime
              ? `Opening kickoff went to <strong>${esc(openingRec === 'home' ? game.homeName : game.awayName)}</strong> → <strong>${esc(secondHalfTeam)}</strong> receives the 2nd-Half kickoff${game?.coinTossDeferred ? ' (Coin-Toss Deferral Active)' : ''}.`
              : `<strong>${esc(game.possession === 'home' ? game.homeName : game.awayName)}</strong> keeps ${game.down} &amp; ${game.yardsToGo} at ${esc(formatFootballYardSpot(game))}.`
          }
        </div>
      </div>

      <div class="saved-item-card">
        <strong>3. Half Timeouts Status</strong>
        <div style="font-size:0.82rem;color:#cbd5e1;margin-top:3px;">
          ${
            isHalftime
              ? `Both teams reset to <strong>${maxTo} timeouts</strong> for the 2nd Half.`
              : `Remaining timeouts carry over (${esc(game.awayName)}: ${game.awayTimeouts} • ${esc(game.homeName)}: ${game.homeTimeouts}).`
          }
        </div>
      </div>

      <div class="saved-item-card">
        <strong>4. Youth Minimum-Play (MPR) Audit</strong>
        <div style="font-size:0.82rem;color:${underMpr.length > 0 ? '#fcc934' : '#50e39a'};margin-top:3px;">
          ${
            rosterArr.length === 0
              ? '0 roster athletes loaded — add youth roster players to audit MPR snaps automatically.'
              : underMpr.length === 0
                ? `✓ All ${rosterArr.length} roster athletes have reached ${minPlaysTarget}+ snaps!`
                : `${underMpr.length} of ${rosterArr.length} roster athletes still need snaps to reach ${minPlaysTarget}-play minimum.`
          }
        </div>
      </div>

      ${
        !isEndReg
          ? `<button type="button" id="w28-apply-transition" class="primary-btn" style="width:100%;padding:12px;font-weight:900;">
              ✓ Advance to Period ${curP + 1}${isHalftime ? ` (Reset ${maxTo} TOs & Spot ${esc(secondHalfTeam)})` : ' & Reset Clock'}
            </button>`
          : `<div style="font-size:0.82rem;color:#94a3b8;text-align:center;">Regulation complete — mark Final or launch Overtime Wizard if tied.</div>`
      }
    </div>
  `;

  const body = openModal(
    'Quarter-Break & Halftime Checklist',
    'Field swap, 2nd-half deferral possession, half timeouts & MPR audit'
  );
  if (!body) return;
  body.innerHTML = html;
  body.querySelector('#w28-apply-transition')?.addEventListener('click', () => {
    callbacks.onApplyPeriodTransition({
      nextPeriod: curP + 1,
      isHalftime,
      secondHalfRec,
      resetTimeoutsTo: maxTo,
    });
  });
}

// ============================================================================
// MODAL 4: CUSTOM TEAM PLAY-ACTION SHORTCUTS (4-BUTTON FAST-BREAK CONFIG)
// ============================================================================
export function openFastBreakShortcutsCustomizerModal(game, openModal, callbacks) {
  let prefs = loadWave28Prefs();

  function renderHtml() {
    const activeIds = resolveActiveShortcutIds(game, prefs);
    return `
      <div style="display:flex;flex-direction:column;gap:11px;">
        <div style="font-size:0.82rem;color:#cbd5e1;">
          Choose a game-style preset or pick your own 4 one-thumb shortcuts right below the Live Scoreboard:
        </div>

        <div style="display:grid;grid-template-columns:repeat(2,1fr);gap:8px;">
          ${[
            ['auto', 'Auto by Division'],
            ['tackle', 'Tackle Preset'],
            ['flag', 'Youth Flag Preset'],
            ['seven', '7v7 Passing Preset'],
          ]
            .map(
              ([id, lbl]) =>
                `<button type="button" data-prof-mode="${id}" class="secondary-btn" style="border-color:${prefs.profileMode === id ? '#fcc934' : 'rgba(255,255,255,0.14)'};color:${prefs.profileMode === id ? '#fcc934' : '#f8fafc'};font-weight:800;">${esc(lbl)}</button>`
            )
            .join('')}
        </div>

        <div style="padding:12px;border-radius:13px;background:rgba(15,24,36,0.9);border:1px solid rgba(255,255,255,0.1);">
          <div style="font-size:0.74rem;font-weight:800;color:#fcc934;margin-bottom:8px;">CUSTOMIZE 4 BUTTON SLOTS</div>
          ${[0, 1, 2, 3]
            .map((slot) => {
              const curId = activeIds[slot] || SHORTCUT_CATALOG[slot].id;
              return `
                <div style="display:flex;align-items:center;gap:8px;margin-bottom:7px;">
                  <span style="font-size:0.76rem;font-weight:800;color:#94a3b8;width:54px;">Slot ${slot + 1}</span>
                  <select data-slot-idx="${slot}" style="flex:1;padding:8px 10px;border-radius:10px;background:#131d2b;color:#ffffff;border:1px solid rgba(255,255,255,0.18);">
                    ${SHORTCUT_CATALOG.map(
                      (opt) =>
                        `<option value="${esc(opt.id)}" ${opt.id === curId ? 'selected' : ''}>${esc(opt.label)} — ${esc(opt.desc)}</option>`
                    ).join('')}
                  </select>
                </div>
              `;
            })
            .join('')}
        </div>

        <button type="button" id="w28-save-shortcuts" class="primary-btn" style="width:100%;padding:11px;font-weight:900;">✓ Save Fast-Break Shortcuts</button>
      </div>
    `;
  }

  const body = openModal(
    'Custom Team Play-Action Shortcuts',
    'Configure 4 one-thumb shortcuts for Tackle, Youth Flag, or 7v7'
  );
  if (!body) return;
  function rebindShortcuts() {
    body.innerHTML = renderHtml();
    body.querySelectorAll('[data-prof-mode]').forEach((b) => {
      b.addEventListener('click', () => {
        const mode = b.getAttribute('data-prof-mode');
        prefs = saveWave28Prefs({ profileMode: mode });
        callbacks.onSaved();
        rebindShortcuts();
      });
    });
    body.querySelectorAll('[data-slot-idx]').forEach((sel) => {
      sel.addEventListener('change', () => {
        const nextCustom = [...resolveActiveShortcutIds(game, prefs)];
        nextCustom[Number(sel.getAttribute('data-slot-idx'))] = sel.value;
        prefs = saveWave28Prefs({ profileMode: 'custom', customIds: nextCustom });
      });
    });
    body.querySelector('#w28-save-shortcuts')?.addEventListener('click', () => {
      callbacks.onSaved(true);
    });
  }
  rebindShortcuts();
}
