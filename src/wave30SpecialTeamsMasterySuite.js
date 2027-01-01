/**
 * Sideline Family — Wave 3 of 10 (v9.3.0):
 * Special Teams Coordinator & Hidden-Yardage Mastery Suite
 *
 * Slotted cleanly across Sideline Studio Hub 1 (Officiating), Hub 3 (Coaching) & Hub 4 (Positions):
 * 1. Snap-Hold-Kick Operation Stopwatch (1.30s FG / 2.00s Punt dual-split timer + 0-rep baseline + .CSV) [Hub 4]
 * 2. Wind & Hash Field-Goal Target Advisor (Upright Aim-Point Canvas + Effective Range Calculator) [Hub 4]
 * 3. Kickoff & Punt Return Blocking Scheme Canvas (Middle Return, Left Wall, Right Wall, Hands Team) [Hub 3]
 * 4. Youth Declared-Punt & Free-Kick Walk-Off Helper (BAYFL/Youth walk-off + 1-tap Live Apply) [Hub 1]
 * 5. Net Punt & Starting Field-Position Ledger (Gross, Return, Net Avg, In-20, TB — starts at 0 + .CSV) [Hub 4]
 * 6. Onside Kick & Hands-Team Situational Checklist (NFHS/NCAA/NFL/Youth alignment & touch rules) [Hub 3]
 */

const STORAGE_KEY_ST_OPS = 'sideline_v93_st_op_reps_v1';
const STORAGE_KEY_ST_PUNTS = 'sideline_v93_st_punt_ledger_v1';
const STORAGE_KEY_ST_HANDS_CHECKS = 'sideline_v93_st_hands_checks_v1';

function esc(str) {
  return String(str ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
}

function loadJson(key, fallback) {
  try {
    const raw = localStorage.getItem(key);
    return raw ? JSON.parse(raw) : fallback;
  } catch (_e) {
    return fallback;
  }
}

function saveJson(key, val) {
  try {
    localStorage.setItem(key, JSON.stringify(val));
  } catch (_e) {
    // ignore storage errors
  }
}

function csvEscape(raw) {
  const s = String(raw ?? '').replace(/"/g, '""');
  return /[",\n]/.test(s) ? `"${s}"` : s;
}

function downloadCsv(filename, content) {
  const blob = new Blob([content], { type: 'text/csv' });
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = filename;
  document.body.appendChild(a);
  a.click();
  document.body.removeChild(a);
  setTimeout(() => URL.revokeObjectURL(url), 1500);
}

// ============================================================================
// 1. SNAP-HOLD-KICK OPERATION STOPWATCH (1.30s FG / 2.00s PUNT GOAL)
// ============================================================================
let stOpInterval = null;

export function openSnapHoldKickStopwatchModal(openModal, opts = {}) {
  const body = openModal(
    'Snap-Hold-Kick Operation Stopwatch',
    'Dual-split 0.01s timer for 1.30s FG/PAT operation & 2.00s Punt release (starts at 0 reps)'
  );
  if (!body) return;

  if (stOpInterval) {
    clearInterval(stOpInterval);
    stOpInterval = null;
  }

  let mode = 'fg'; // 'fg' (1.30s goal, Snap -> Hold -> Kick) | 'punt' (2.00s goal, Snap -> Catch -> Kick)
  let phase = 'idle'; // 'idle' | 'snapped' | 'held' | 'done'
  let startMs = 0;
  let holdSplitSec = 0;
  let totalSec = 0;

  function stopLoop() {
    if (stOpInterval) {
      clearInterval(stOpInterval);
      stOpInterval = null;
    }
  }

  function gradeOp(sec) {
    const target = mode === 'fg' ? 1.3 : 2.0;
    const warn = mode === 'fg' ? 1.42 : 2.18;
    if (sec <= 0) return { label: `Target ≤ ${target.toFixed(2)}s`, color: '#94a3b8' };
    if (sec <= target) return { label: `ELITE OP (≤ ${target.toFixed(2)}s)`, color: '#50e39a' };
    if (sec <= warn) return { label: 'PLAYABLE — TIGHTEN HOLD/STEPS', color: '#fcc934' };
    return { label: 'BLOCK RISK — TOO SLOW', color: '#ff5c6c' };
  }

  function render() {
    const reps = loadJson(STORAGE_KEY_ST_OPS, []);
    const g = gradeOp(totalSec);
    const btnText =
      phase === 'idle' || phase === 'done'
        ? '1. TAP ON SNAP ▶'
        : phase === 'snapped'
          ? mode === 'fg'
            ? '2. TAP ON HOLD SPOT ⏱'
            : '2. TAP ON PUNTER CATCH ⏱'
          : '3. TAP ON FOOT-TO-BALL ■';
    const btnBg =
      phase === 'idle' || phase === 'done'
        ? '#50e39a'
        : phase === 'snapped'
          ? '#fcc934'
          : '#ff5c6c';

    body.innerHTML = `
      <div style="display:flex;flex-direction:column;gap:11px;">
        <div style="display:grid;grid-template-columns:1fr 1fr;gap:8px;">
          <button type="button" id="st-mode-fg" class="secondary-btn" style="border-color:${mode === 'fg' ? '#fcc934' : 'rgba(255,255,255,0.14)'};color:${mode === 'fg' ? '#fcc934' : '#f8fafc'};font-weight:800;">FG / PAT (1.30s Goal)</button>
          <button type="button" id="st-mode-punt" class="secondary-btn" style="border-color:${mode === 'punt' ? '#38bdf8' : 'rgba(255,255,255,0.14)'};color:${mode === 'punt' ? '#7dd3fc' : '#f8fafc'};font-weight:800;">Punt Op (2.00s Goal)</button>
        </div>

        <div style="padding:16px;border-radius:14px;background:linear-gradient(135deg,#0f1f2c,#09111a);border:2px solid ${g.color};text-align:center;">
          <div style="font-size:0.73rem;font-weight:900;color:${g.color};letter-spacing:0.08em;">${esc(g.label)}</div>
          <div id="st-op-live-clock" style="font-size:2.7rem;font-weight:900;color:#ffffff;font-variant-numeric:tabular-nums;margin:4px 0;">${totalSec.toFixed(2)}s</div>
          <div style="font-size:0.8rem;color:#cbd5e1;">
            Snap→${mode === 'fg' ? 'Hold' : 'Catch'}: <strong style="color:#fcc934;">${holdSplitSec > 0 ? `${holdSplitSec.toFixed(2)}s` : '—'}</strong>
            • ${mode === 'fg' ? 'Hold→Kick' : 'Catch→Drop'}: <strong style="color:#38bdf8;">${phase === 'done' && holdSplitSec > 0 ? `${Math.max(0, totalSec - holdSplitSec).toFixed(2)}s` : '—'}</strong>
          </div>
          <div style="display:flex;gap:8px;justify-content:center;margin-top:12px;">
            <button type="button" id="st-op-trigger" style="flex:1.5;padding:12px;border-radius:999px;border:none;background:${btnBg};color:#09131c;font-weight:900;font-size:0.88rem;cursor:pointer;">${esc(btnText)}</button>
            <button type="button" id="st-op-reset" class="secondary-btn" style="padding:12px 14px;">Reset 0.00</button>
          </div>
        </div>

        <div style="padding:12px;border-radius:13px;background:#0c1420;border:1px solid rgba(255,255,255,0.1);">
          <strong style="font-size:0.8rem;color:#fcc934;">VERIFIED OPERATION REPS (${reps.length} LOGGED)</strong>
          ${
            reps.length === 0
              ? `<div style="font-size:0.81rem;color:#94a3b8;margin-top:6px;">0 operation reps logged yet — tap through Snap → Hold → Kick above to log real splits.</div>`
              : `<div style="display:flex;flex-direction:column;gap:5px;margin-top:8px;">
                  ${reps
                    .slice(-8)
                    .reverse()
                    .map(
                      (r) =>
                        `<div style="padding:7px 10px;border-radius:9px;background:#131d2b;font-size:0.79rem;color:#f8fafc;display:flex;justify-content:space-between;">
                          <span><strong>${esc(r.type)}</strong> (Snap: ${r.snapSec}s • Handling: ${r.kickSec}s)</span>
                          <strong style="color:${Number(r.totalSec) <= (r.type === 'FG/PAT' ? 1.3 : 2.0) ? '#50e39a' : '#fcc934'};">${r.totalSec}s</strong>
                        </div>`
                    )
                    .join('')}
                </div>
                <div style="display:flex;gap:8px;margin-top:10px;">
                  <button type="button" id="st-op-csv" class="secondary-btn" style="flex:1;color:#7dd3fc;">Export Reps .CSV</button>
                  <button type="button" id="st-op-clear" class="secondary-btn" style="color:#ff5c6c;">Clear (0)</button>
                </div>`
          }
        </div>
      </div>
    `;

    body.querySelector('#st-mode-fg')?.addEventListener('click', () => {
      stopLoop();
      mode = 'fg';
      phase = 'idle';
      holdSplitSec = 0;
      totalSec = 0;
      render();
    });
    body.querySelector('#st-mode-punt')?.addEventListener('click', () => {
      stopLoop();
      mode = 'punt';
      phase = 'idle';
      holdSplitSec = 0;
      totalSec = 0;
      render();
    });
    body.querySelector('#st-op-reset')?.addEventListener('click', () => {
      stopLoop();
      phase = 'idle';
      holdSplitSec = 0;
      totalSec = 0;
      render();
    });
    body.querySelector('#st-op-trigger')?.addEventListener('click', () => {
      if (phase === 'idle' || phase === 'done') {
        startMs = performance.now();
        holdSplitSec = 0;
        totalSec = 0;
        phase = 'snapped';
        render();
        stOpInterval = setInterval(() => {
          const el = body.querySelector('#st-op-live-clock');
          if (!el || !document.body.contains(el)) {
            stopLoop();
            return;
          }
          totalSec = (performance.now() - startMs) / 1000;
          el.textContent = `${totalSec.toFixed(2)}s`;
        }, 25);
      } else if (phase === 'snapped') {
        holdSplitSec = (performance.now() - startMs) / 1000;
        phase = 'held';
        render();
        stOpInterval = setInterval(() => {
          const el = body.querySelector('#st-op-live-clock');
          if (!el || !document.body.contains(el)) {
            stopLoop();
            return;
          }
          totalSec = (performance.now() - startMs) / 1000;
          el.textContent = `${totalSec.toFixed(2)}s`;
        }, 25);
      } else if (phase === 'held') {
        stopLoop();
        totalSec = (performance.now() - startMs) / 1000;
        phase = 'done';
        const kickSplit = Math.max(0, totalSec - holdSplitSec);
        const next = [
          ...loadJson(STORAGE_KEY_ST_OPS, []),
          {
            type: mode === 'fg' ? 'FG/PAT' : 'Punt',
            snapSec: holdSplitSec.toFixed(2),
            kickSec: kickSplit.toFixed(2),
            totalSec: totalSec.toFixed(2),
          },
        ];
        saveJson(STORAGE_KEY_ST_OPS, next);
        opts.onNotify?.(`Logged ${mode === 'fg' ? 'FG/PAT' : 'Punt'} Operation: ${totalSec.toFixed(2)}s`);
        render();
      }
    });
    body.querySelector('#st-op-csv')?.addEventListener('click', () => {
      const rows = ['Rep,Unit,SnapToHoldSec,HoldToKickSec,TotalOpSec'];
      reps.forEach((r, i) => {
        rows.push(`${i + 1},${r.type},${r.snapSec},${r.kickSec},${r.totalSec}`);
      });
      downloadCsv('special-teams-op-times.csv', rows.join('\n'));
    });
    body.querySelector('#st-op-clear')?.addEventListener('click', () => {
      saveJson(STORAGE_KEY_ST_OPS, []);
      render();
    });
  }

  render();
}

// ============================================================================
// 2. WIND & HASH FIELD-GOAL TARGET ADVISOR (UPRIGHT CANVAS)
// ============================================================================
export function openWindAndHashFgAdvisorModal(game, openModal) {
  const body = openModal(
    'Wind & Hash FG Target Advisor',
    'Calculates effective FG distance (+17 yds) and exact upright aim point for wind & hash angle'
  );
  if (!body) return;

  const fl = Math.max(40, Number(game?.fieldLength) || 100);
  const ball = Math.min(fl - 1, Math.max(1, Number(game?.ballOn) || Math.floor(fl / 2)));
  const distToOppGoal = game?.possession === 'home' ? ball : fl - ball;

  let kickerMax = 42;
  let hash = 'M'; // 'L' | 'M' | 'R'
  let windMph = 10;
  let windDir = 'L2R'; // 'CALM' | 'L2R' | 'R2L' | 'HEAD' | 'TAIL'

  function computeAdvice() {
    const rawFgDist = distToOppGoal + 17;
    let effDist = rawFgDist;
    if (windDir === 'HEAD') effDist += Math.round(windMph * 0.45);
    if (windDir === 'TAIL') effDist -= Math.round(windMph * 0.35);
    if (hash !== 'M') effDist += 1;

    // Aim offset: -1.0 = Left Upright, 0.0 = Center, +1.0 = Right Upright
    let aimOffset = 0;
    if (windDir === 'L2R') aimOffset -= Math.min(0.95, windMph / 18);
    if (windDir === 'R2L') aimOffset += Math.min(0.95, windMph / 18);
    if (hash === 'L') aimOffset += 0.14;
    if (hash === 'R') aimOffset -= 0.14;
    aimOffset = Math.max(-1, Math.min(1, aimOffset));

    let aimText = 'AIM DEAD CENTER PIPES';
    if (aimOffset <= -0.65) aimText = 'AIM INSIDE LEFT UPRIGHT';
    else if (aimOffset <= -0.22) aimText = 'AIM LEFT-CENTER THIRD';
    else if (aimOffset >= 0.65) aimText = 'AIM INSIDE RIGHT UPRIGHT';
    else if (aimOffset >= 0.22) aimText = 'AIM RIGHT-CENTER THIRD';

    const inRange = effDist <= kickerMax;
    return { rawFgDist, effDist, aimOffset, aimText, inRange };
  }

  function drawUprights(canvas, adv) {
    if (!canvas) return;
    const ctx = canvas.getContext('2d');
    const w = canvas.width;
    const h = canvas.height;
    ctx.fillStyle = '#091420';
    ctx.fillRect(0, 0, w, h);

    // Stadium turf strip
    ctx.fillStyle = '#154728';
    ctx.fillRect(0, h * 0.78, w, h * 0.22);

    // Yellow Uprights
    const leftX = w * 0.34;
    const rightX = w * 0.66;
    const crossY = h * 0.62;
    const topY = h * 0.14;
    ctx.strokeStyle = '#fcc934';
    ctx.lineWidth = 7;
    ctx.lineCap = 'round';
    ctx.beginPath();
    ctx.moveTo(w * 0.5, h * 0.84);
    ctx.lineTo(w * 0.5, crossY);
    ctx.moveTo(leftX, crossY);
    ctx.lineTo(rightX, crossY);
    ctx.moveTo(leftX, crossY);
    ctx.lineTo(leftX, topY);
    ctx.moveTo(rightX, crossY);
    ctx.lineTo(rightX, topY);
    ctx.stroke();

    // Target Reticle
    const aimX = w * 0.5 + adv.aimOffset * ((rightX - leftX) * 0.44);
    const aimY = h * 0.38;
    ctx.strokeStyle = adv.inRange ? '#50e39a' : '#ff5c6c';
    ctx.lineWidth = 3;
    ctx.beginPath();
    ctx.arc(aimX, aimY, 16, 0, Math.PI * 2);
    ctx.moveTo(aimX - 23, aimY);
    ctx.lineTo(aimX + 23, aimY);
    ctx.moveTo(aimX, aimY - 23);
    ctx.lineTo(aimX, aimY + 23);
    ctx.stroke();
  }

  function render() {
    const adv = computeAdvice();
    body.innerHTML = `
      <div style="display:flex;flex-direction:column;gap:10px;">
        <div style="padding:12px;border-radius:13px;background:${adv.inRange ? 'rgba(18,48,36,0.92)' : 'rgba(54,19,28,0.92)'};border:1px solid ${adv.inRange ? '#50e39a' : '#ff5c6c'};display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:8px;">
          <div>
            <div style="font-size:0.73rem;font-weight:900;color:#fcc934;">RAW FG: ${adv.rawFgDist} YDS  •  WIND-ADJUSTED: ${adv.effDist} YDS</div>
            <div style="font-size:1.05rem;font-weight:900;color:#ffffff;margin-top:2px;">${esc(adv.aimText)}</div>
          </div>
          <span style="padding:5px 11px;border-radius:999px;background:${adv.inRange ? '#50e39a' : '#ff5c6c'};color:#09131c;font-size:0.75rem;font-weight:900;">
            ${adv.inRange ? 'GREEN LIGHT (IN RANGE)' : 'OUTSIDE MAX RANGE'}
          </span>
        </div>

        <canvas id="st-fg-canvas" width="540" height="230" style="width:100%;border-radius:14px;border:1px solid rgba(255,255,255,0.16);"></canvas>

        <div style="display:grid;grid-template-columns:repeat(3,1fr);gap:6px;">
          ${[
            ['L', 'Left Hash'],
            ['M', 'Middle'],
            ['R', 'Right Hash'],
          ]
            .map(
              ([id, lbl]) =>
                `<button type="button" data-fg-hash="${id}" class="secondary-btn" style="border-color:${hash === id ? '#fcc934' : 'rgba(255,255,255,0.14)'};color:${hash === id ? '#fcc934' : '#fff'};">${lbl}</button>`
            )
            .join('')}
        </div>

        <div style="display:flex;flex-wrap:wrap;gap:6px;">
          ${[
            ['CALM', 'Calm'],
            ['L2R', 'Wind L→R'],
            ['R2L', 'Wind R→L'],
            ['HEAD', 'Headwind'],
            ['TAIL', 'Tailwind'],
          ]
            .map(
              ([id, lbl]) =>
                `<button type="button" data-fg-wdir="${id}" class="secondary-btn" style="flex:1 1 95px;border-color:${windDir === id ? '#38bdf8' : 'rgba(255,255,255,0.14)'};color:${windDir === id ? '#7dd3fc' : '#fff'};">${lbl}</button>`
            )
            .join('')}
        </div>

        <div style="display:grid;grid-template-columns:1fr 1fr;gap:10px;padding:10px;border-radius:12px;background:#0f1824;">
          <label style="font-size:0.78rem;color:#cbd5e1;">Kicker Max Range: <strong id="lbl-kmax" style="color:#fcc934;">${kickerMax} yds</strong>
            <input id="inp-fg-kmax" type="range" min="20" max="62" value="${kickerMax}" style="width:100%;margin-top:5px;accent-color:#fcc934;" />
          </label>
          <label style="font-size:0.78rem;color:#cbd5e1;">Wind Speed: <strong id="lbl-wmph" style="color:#38bdf8;">${windMph} mph</strong>
            <input id="inp-fg-wmph" type="range" min="0" max="30" value="${windMph}" style="width:100%;margin-top:5px;accent-color:#38bdf8;" />
          </label>
        </div>
      </div>
    `;

    drawUprights(body.querySelector('#st-fg-canvas'), adv);
    body.querySelectorAll('[data-fg-hash]').forEach((b) => {
      b.addEventListener('click', () => {
        hash = b.getAttribute('data-fg-hash');
        render();
      });
    });
    body.querySelectorAll('[data-fg-wdir]').forEach((b) => {
      b.addEventListener('click', () => {
        windDir = b.getAttribute('data-fg-wdir');
        render();
      });
    });
    body.querySelector('#inp-fg-kmax')?.addEventListener('input', (e) => {
      kickerMax = Number(e.target.value);
      render();
    });
    body.querySelector('#inp-fg-wmph')?.addEventListener('input', (e) => {
      windMph = Number(e.target.value);
      render();
    });
  }

  render();
}

// ============================================================================
// 3. KICKOFF & PUNT RETURN BLOCKING SCHEME CANVAS
// ============================================================================
const RETURN_SCHEMES = [
  {
    name: 'Middle Wedge / Trap Kick Return',
    cue: 'Front-5 drop to 25-yd line and pin R3/L3 outward; Fullback & Tight End form 2-man alley wedge at hashes.',
    lane: [
      [0.50, 0.88],
      [0.50, 0.56],
      [0.50, 0.16],
    ],
    blocks: [
      [0.22, 0.48, 0.16, 0.44],
      [0.36, 0.48, 0.30, 0.44],
      [0.64, 0.48, 0.70, 0.44],
      [0.78, 0.48, 0.84, 0.44],
      [0.45, 0.64, 0.45, 0.50],
      [0.55, 0.64, 0.55, 0.50],
    ],
  },
  {
    name: 'Left Sideline Wall Punt Return',
    cue: 'Vice jammers force left gunner wide & out; 4 interior linemen sprint to left numbers to build a vertical wall.',
    lane: [
      [0.50, 0.88],
      [0.30, 0.68],
      [0.18, 0.16],
    ],
    blocks: [
      [0.16, 0.38, 0.11, 0.38],
      [0.28, 0.46, 0.34, 0.46],
      [0.28, 0.58, 0.34, 0.58],
      [0.28, 0.70, 0.34, 0.70],
      [0.82, 0.38, 0.86, 0.42],
    ],
  },
  {
    name: 'Right Wall Bounce Return',
    cue: 'Fake middle 2 steps to freeze interior coverage, then bounce outside right numbers behind 3-man shield wall.',
    lane: [
      [0.50, 0.88],
      [0.50, 0.74],
      [0.74, 0.58],
      [0.82, 0.16],
    ],
    blocks: [
      [0.84, 0.38, 0.90, 0.38],
      [0.72, 0.46, 0.66, 0.46],
      [0.72, 0.58, 0.66, 0.58],
      [0.72, 0.70, 0.66, 0.70],
      [0.20, 0.38, 0.15, 0.42],
    ],
  },
  {
    name: 'Hands-Team Onside Recovery Box',
    cue: '6-4-1 Hands setup: Front-6 block kicking defenders at 11 yds while 2nd-wave WRs/TEs high-point the hop cleanly.',
    lane: [
      [0.50, 0.54],
      [0.50, 0.46],
    ],
    blocks: [
      [0.16, 0.42, 0.16, 0.35],
      [0.30, 0.42, 0.30, 0.35],
      [0.44, 0.42, 0.44, 0.35],
      [0.56, 0.42, 0.56, 0.35],
      [0.70, 0.42, 0.70, 0.35],
      [0.84, 0.42, 0.84, 0.35],
    ],
  },
];

export function openReturnSchemeCanvasModal(openModal) {
  const body = openModal(
    'Kickoff & Punt Return Scheme Board',
    'Visual blocking wall assignments & returner alley lanes across 4 special-teams calls'
  );
  if (!body) return;

  let idx = 0;

  function draw(canvas) {
    if (!canvas) return;
    const ctx = canvas.getContext('2d');
    const w = canvas.width;
    const h = canvas.height;
    ctx.fillStyle = '#134227';
    ctx.fillRect(0, 0, w, h);

    for (let y = 1; y <= 4; y++) {
      const py = (y / 5) * h;
      ctx.strokeStyle = 'rgba(255,255,255,0.22)';
      ctx.lineWidth = 1.5;
      ctx.beginPath();
      ctx.moveTo(14, py);
      ctx.lineTo(w - 14, py);
      ctx.stroke();
    }

    const sc = RETURN_SCHEMES[idx];

    // Returner gold path
    ctx.strokeStyle = '#fcc934';
    ctx.lineWidth = 4;
    ctx.beginPath();
    sc.lane.forEach(([lx, ly], i) => {
      if (i === 0) ctx.moveTo(lx * w, ly * h);
      else ctx.lineTo(lx * w, ly * h);
    });
    ctx.stroke();

    const [rx, ry] = sc.lane[0];
    ctx.fillStyle = '#fcc934';
    ctx.beginPath();
    ctx.arc(rx * w, ry * h, 13, 0, Math.PI * 2);
    ctx.fill();
    ctx.fillStyle = '#09131c';
    ctx.font = 'bold 10px sans-serif';
    ctx.textAlign = 'center';
    ctx.fillText('RET', rx * w, ry * h + 3.5);

    // Wall blockers
    sc.blocks.forEach(([x0, y0, x1, y1]) => {
      ctx.strokeStyle = '#50e39a';
      ctx.lineWidth = 3;
      ctx.beginPath();
      ctx.moveTo(x0 * w, y0 * h);
      ctx.lineTo(x1 * w, y1 * h);
      ctx.stroke();

      ctx.fillStyle = '#0b1623';
      ctx.beginPath();
      ctx.arc(x0 * w, y0 * h, 11, 0, Math.PI * 2);
      ctx.fill();
      ctx.strokeStyle = '#50e39a';
      ctx.lineWidth = 2;
      ctx.stroke();
    });
  }

  function render() {
    const sc = RETURN_SCHEMES[idx];
    body.innerHTML = `
      <div style="display:flex;flex-direction:column;gap:10px;">
        <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(175px,1fr));gap:6px;">
          ${RETURN_SCHEMES.map(
            (s, i) =>
              `<button type="button" data-ret-idx="${i}" class="secondary-btn" style="border-color:${idx === i ? '#fcc934' : 'rgba(255,255,255,0.14)'};color:${idx === i ? '#fcc934' : '#fff'};font-weight:800;">${esc(s.name)}</button>`
          ).join('')}
        </div>
        <canvas id="st-return-canvas" width="560" height="280" style="width:100%;border-radius:14px;border:1px solid rgba(255,255,255,0.18);"></canvas>
        <div style="padding:11px;border-radius:12px;background:#0f1824;border:1px solid rgba(255,255,255,0.1);font-size:0.82rem;color:#cbd5e1;">
          <strong style="color:#fcc934;">Unit Assignment:</strong> ${esc(sc.cue)}
        </div>
      </div>
    `;
    draw(body.querySelector('#st-return-canvas'));
    body.querySelectorAll('[data-ret-idx]').forEach((b) => {
      b.addEventListener('click', () => {
        idx = Number(b.getAttribute('data-ret-idx'));
        render();
      });
    });
  }

  render();
}

// ============================================================================
// 4. YOUTH DECLARED-PUNT & FREE-KICK WALK-OFF HELPER (1-TAP LIVE APPLY)
// ============================================================================
export function openYouthSpecialTeamsWalkOffModal(game, openModal, callbacks = {}) {
  const body = openModal(
    'Youth Declared-Punt & Free-Kick Walk-Off',
    'Enforce BAYFL / Youth no-rush declared punt walk-offs & flip possession in 1 tap'
  );
  if (!body) return;

  const fl = Math.max(40, Number(game?.fieldLength) || 100);
  const shortField = fl <= 60;
  const curSide = game?.possession === 'home' ? 'home' : 'away';
  const nextSide = curSide === 'away' ? 'home' : 'away';
  const nextTeam = nextSide === 'home' ? game?.homeName || 'Home' : game?.awayName || 'Away';

  let walkYds = shortField ? 20 : 25;

  function computeResultSpot(yds) {
    const dir = curSide === 'away' ? 1 : -1;
    const minGoalFloor = shortField ? 5 : 20;
    const raw = Number(game?.ballOn || Math.floor(fl / 2)) + dir * yds;
    if (nextSide === 'home') {
      // away punting toward fl: clamp so home never starts deeper than own minGoalFloor (fl - minGoalFloor) or 10-yd floor
      return Math.min(fl - minGoalFloor, Math.max(1, raw));
    }
    return Math.max(minGoalFloor, Math.min(fl - 1, raw));
  }

  function render() {
    const spot = computeResultSpot(walkYds);
    const ownYd = nextSide === 'away' ? spot : fl - spot;

    body.innerHTML = `
      <div style="display:flex;flex-direction:column;gap:11px;">
        <div style="padding:13px;border-radius:14px;background:linear-gradient(135deg,rgba(252,201,52,0.16),#0c1624);border:1px solid rgba(252,201,52,0.45);">
          <div style="font-size:0.73rem;font-weight:900;color:#fcc934;">DECLARED NO-RUSH PUNT WALK-OFF PREVIEW</div>
          <div style="font-size:1.25rem;font-weight:900;color:#ffffff;margin-top:4px;">
            +${walkYds} Yd Walk-Off → ${esc(nextTeam)} 1st &amp; 10 at ${ownYd <= Math.floor(fl / 2) ? `Own ${ownYd}` : `Opp ${fl - ownYd}`}
          </div>
          <div style="font-size:0.79rem;color:#cbd5e1;margin-top:3px;">
            Protects youth snappers/punters under Rookie, Peewee &amp; Flag declared-punt bylaws (clamped cleanly outside goal-line touchback floor).
          </div>
        </div>

        <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(130px,1fr));gap:8px;">
          ${[
            [15, '15-Yd Short Field'],
            [20, '20-Yd Rookie Walk-Off'],
            [25, '25-Yd Peewee Walk-Off'],
            [30, '30-Yd BAYFL Flag Punt'],
          ]
            .map(
              ([y, lbl]) =>
                `<button type="button" data-wo-yds="${y}" class="secondary-btn" style="border-color:${walkYds === y ? '#fcc934' : 'rgba(255,255,255,0.14)'};color:${walkYds === y ? '#fcc934' : '#fff'};font-weight:800;">+${y}y • ${esc(lbl)}</button>`
            )
            .join('')}
        </div>

        <button type="button" id="btn-apply-walkoff" class="primary-btn" style="padding:12px;font-weight:900;">
          ✓ Walk Off +${walkYds} Yds &amp; Flip Ball to ${esc(nextTeam)}
        </button>
      </div>
    `;

    body.querySelectorAll('[data-wo-yds]').forEach((b) => {
      b.addEventListener('click', () => {
        walkYds = Number(b.getAttribute('data-wo-yds'));
        render();
      });
    });
    body.querySelector('#btn-apply-walkoff')?.addEventListener('click', () => {
      callbacks.onApplyWalkOff?.(nextSide, spot, `Declared Punt Walk-Off (+${walkYds} yds)`);
    });
  }

  render();
}

// ============================================================================
// 5. NET PUNT & STARTING FIELD-POSITION LEDGER (STARTS AT 0)
// ============================================================================
export function openNetPuntFieldPosLedgerModal(game, openModal, opts = {}) {
  const body = openModal(
    'Net Punt & Field-Position Ledger',
    'Track gross punt, return yards, net average, Inside-20 pins & touchbacks (starts cleanly at 0)'
  );
  if (!body) return;

  let outcome = 'Return / Fair Catch';

  function render() {
    const entries = loadJson(STORAGE_KEY_ST_PUNTS, []);
    let sumGross = 0;
    let sumNet = 0;
    let in20 = 0;
    let tbs = 0;
    entries.forEach((e) => {
      sumGross += Number(e.gross || 0);
      sumNet += Number(e.net || 0);
      if (e.outcome === 'Inside-20 Pin') in20 += 1;
      if (e.outcome === 'Touchback') tbs += 1;
    });
    const avgNet = entries.length > 0 ? (sumNet / entries.length).toFixed(1) : '0.0';
    const avgGross = entries.length > 0 ? (sumGross / entries.length).toFixed(1) : '0.0';

    body.innerHTML = `
      <div style="display:flex;flex-direction:column;gap:11px;">
        <div style="display:grid;grid-template-columns:repeat(4,1fr);gap:6px;text-align:center;">
          <div style="padding:10px 6px;border-radius:11px;background:#0f1926;border:1px solid rgba(255,255,255,0.1);">
            <div style="font-size:0.68rem;color:#94a3b8;font-weight:800;">PUNTS</div>
            <div style="font-size:1.25rem;color:#ffffff;font-weight:900;">${entries.length}</div>
          </div>
          <div style="padding:10px 6px;border-radius:11px;background:#0f1926;border:1px solid rgba(255,255,255,0.1);">
            <div style="font-size:0.68rem;color:#94a3b8;font-weight:800;">GROSS AVG</div>
            <div style="font-size:1.25rem;color:#fcc934;font-weight:900;">${avgGross}</div>
          </div>
          <div style="padding:10px 6px;border-radius:11px;background:#0f1926;border:1px solid rgba(255,255,255,0.1);">
            <div style="font-size:0.68rem;color:#94a3b8;font-weight:800;">NET AVG</div>
            <div style="font-size:1.25rem;color:#50e39a;font-weight:900;">${avgNet}</div>
          </div>
          <div style="padding:10px 6px;border-radius:11px;background:#0f1926;border:1px solid rgba(255,255,255,0.1);">
            <div style="font-size:0.68rem;color:#94a3b8;font-weight:800;">IN-20 / TB</div>
            <div style="font-size:1.25rem;color:#38bdf8;font-weight:900;">${in20} / ${tbs}</div>
          </div>
        </div>

        <div style="padding:12px;border-radius:13px;background:#0f1926;border:1px solid rgba(252,201,52,0.32);">
          <div style="display:grid;grid-template-columns:1fr 1fr;gap:8px;">
            <input id="inp-pt-gross" type="number" min="0" max="99" placeholder="Gross Punt Yds (e.g. 41)" style="padding:8px 10px;border-radius:10px;background:#131f2f;color:#fff;border:1px solid rgba(255,255,255,0.18);" />
            <input id="inp-pt-ret" type="number" min="-20" max="99" placeholder="Return Yds (0 if FC)" style="padding:8px 10px;border-radius:10px;background:#131f2f;color:#fff;border:1px solid rgba(255,255,255,0.18);" />
          </div>
          <div style="display:flex;gap:6px;flex-wrap:wrap;margin-top:8px;">
            ${['Return / Fair Catch', 'Inside-20 Pin', 'Touchback']
              .map(
                (o) =>
                  `<button type="button" data-pt-out="${esc(o)}" class="secondary-btn" style="flex:1;border-color:${outcome === o ? '#50e39a' : 'rgba(255,255,255,0.14)'};color:${outcome === o ? '#50e39a' : '#fff'};font-size:0.76rem;">${esc(o)}</button>`
              )
              .join('')}
          </div>
          <button type="button" id="btn-pt-add" class="primary-btn" style="width:100%;margin-top:9px;font-weight:900;">+ Log Punt / Field-Pos Play</button>
        </div>

        <div style="padding:12px;border-radius:13px;background:#0c1420;border:1px solid rgba(255,255,255,0.1);">
          ${
            entries.length === 0
              ? `<div style="font-size:0.81rem;color:#94a3b8;">0 punts logged yet — starts cleanly at 0.0 yds.</div>`
              : `<div style="display:flex;flex-direction:column;gap:5px;">
                  ${entries
                    .slice()
                    .reverse()
                    .map(
                      (e, idx) =>
                        `<div style="padding:7px 10px;border-radius:9px;background:#131d2b;font-size:0.79rem;color:#f8fafc;display:flex;justify-content:space-between;">
                          <span><strong>#${entries.length - idx} (P${e.period})</strong> • ${esc(e.outcome)}</span>
                          <span>Gross ${e.gross}y − Ret ${e.ret}y = <strong style="color:#50e39a;">Net ${e.net}y</strong></span>
                        </div>`
                    )
                    .join('')}
                </div>
                <div style="display:flex;gap:8px;margin-top:10px;">
                  <button type="button" id="btn-pt-csv" class="secondary-btn" style="flex:1;color:#7dd3fc;">Export Ledger .CSV</button>
                  <button type="button" id="btn-pt-clear" class="secondary-btn" style="color:#ff5c6c;">Clear (0)</button>
                </div>`
          }
        </div>
      </div>
    `;

    body.querySelectorAll('[data-pt-out]').forEach((b) => {
      b.addEventListener('click', () => {
        outcome = b.getAttribute('data-pt-out');
        render();
      });
    });
    body.querySelector('#btn-pt-add')?.addEventListener('click', () => {
      const gross = Number(body.querySelector('#inp-pt-gross')?.value || 0);
      if (gross <= 0) {
        opts.onNotify?.('Enter gross punt yards first');
        return;
      }
      const ret = outcome === 'Touchback' ? 20 : Number(body.querySelector('#inp-pt-ret')?.value || 0);
      const net = gross - ret;
      const next = [
        ...loadJson(STORAGE_KEY_ST_PUNTS, []),
        { period: game?.period || 1, gross, ret, net, outcome },
      ];
      saveJson(STORAGE_KEY_ST_PUNTS, next);
      opts.onNotify?.(`Logged Punt: Gross ${gross}y / Net ${net}y`);
      render();
    });
    body.querySelector('#btn-pt-csv')?.addEventListener('click', () => {
      const rows = ['PuntNum,Period,GrossYds,ReturnOrTbYds,NetYds,Outcome'];
      entries.forEach((e, i) => {
        rows.push(`${i + 1},${e.period},${e.gross},${e.ret},${e.net},${csvEscape(e.outcome)}`);
      });
      downloadCsv('special-teams-net-punt-ledger.csv', rows.join('\n'));
    });
    body.querySelector('#btn-pt-clear')?.addEventListener('click', () => {
      saveJson(STORAGE_KEY_ST_PUNTS, []);
      render();
    });
  }

  render();
}

// ============================================================================
// 6. ONSIDE KICK & HANDS-TEAM SITUATIONAL CHECKLIST
// ============================================================================
const ONSIDE_ITEMS = [
  {
    id: 'sym_4x4',
    title: 'Kicking Alignment Symmetry (Min 4 Per Side)',
    detail: 'NFHS / NCAA / NFL: At least 4 kicking-team players on each side of the kicker; no more than 5 yds running start.',
  },
  {
    id: 'no_popup',
    title: 'No High-Bounce Pop-Up Kick Into Contact',
    detail: 'NFHS & NCAA: Kicking ball directly into ground so it pops high in air gives receiving team fair-catch protection.',
  },
  {
    id: 'ten_yd_zone',
    title: '10-Yard Restraining Zone Touch Rule',
    detail: 'Kicking team CANNOT touch or block inside the 10-yd zone until the ball travels 10 yds OR receiving team touches it first.',
  },
  {
    id: 'hands_641',
    title: 'Hands-Team 6-4-1 Personnel Deployed',
    detail: 'Best 6 blockers on front restraining line to seal rushers; best 4 WRs/TEs at +13 yds to attack the hop with 1 safety.',
  },
  {
    id: 'oob_penalty',
    title: 'Sideline Out-of-Bounds Safeguard',
    detail: 'Un-touched free kick out of bounds awards receiving team ball 25–30 yds from kick spot (or +5 yd re-kick).',
  },
];

export function openOnsideHandsChecklistModal(openModal) {
  const body = openModal(
    'Onside Kick & Hands-Team Checklist',
    'Pre-kick alignment & touch-zone legality guard for kicking or hands-recovery situations'
  );
  if (!body) return;

  function render() {
    const checked = loadJson(STORAGE_KEY_ST_HANDS_CHECKS, {});
    const doneCount = ONSIDE_ITEMS.filter((it) => checked[it.id]).length;

    body.innerHTML = `
      <div style="display:flex;flex-direction:column;gap:9px;">
        <div style="padding:11px 13px;border-radius:12px;background:#10221b;border:1px solid rgba(80,227,154,0.4);display:flex;justify-content:space-between;align-items:center;">
          <strong style="font-size:0.84rem;color:#50e39a;">HANDS-TEAM / ONSIDE READINESS: ${doneCount}/${ONSIDE_ITEMS.length}</strong>
          <button type="button" id="btn-onside-reset" class="secondary-btn" style="padding:4px 10px;font-size:0.74rem;">Reset</button>
        </div>
        ${ONSIDE_ITEMS.map((it) => {
          const on = Boolean(checked[it.id]);
          return `
            <button type="button" data-ons-id="${it.id}" style="text-align:left;padding:11px 12px;border-radius:12px;background:${on ? 'rgba(18,45,35,0.9)' : '#0f1824'};border:1px solid ${on ? '#50e39a' : 'rgba(255,255,255,0.12)'};color:#fff;cursor:pointer;">
              <div style="font-size:0.84rem;font-weight:900;color:${on ? '#50e39a' : '#fcc934'};">${on ? '✓ ' : '○ '}${esc(it.title)}</div>
              <div style="font-size:0.77rem;color:#cbd5e1;margin-top:3px;">${esc(it.detail)}</div>
            </button>
          `;
        }).join('')}
      </div>
    `;

    body.querySelectorAll('[data-ons-id]').forEach((b) => {
      b.addEventListener('click', () => {
        const id = b.getAttribute('data-ons-id');
        const next = { ...loadJson(STORAGE_KEY_ST_HANDS_CHECKS, {}) };
        next[id] = !next[id];
        saveJson(STORAGE_KEY_ST_HANDS_CHECKS, next);
        render();
      });
    });
    body.querySelector('#btn-onside-reset')?.addEventListener('click', () => {
      saveJson(STORAGE_KEY_ST_HANDS_CHECKS, {});
      render();
    });
  }

  render();
}
