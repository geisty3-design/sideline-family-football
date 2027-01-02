/**
 * Sideline Family — Waves 11 & 12 of 100:
 * Wave 11: Quarterback Progression & Read-Key Lab
 *   1. Pre-Snap MOFC / MOFO (1-High vs 2-High) Box-Count Trainer Canvas
 *   2. RPO Conflict-Defender Key Simulator (EMOL / Apex LB -> Give, Pull, or Bubble)
 *   3. QB Release & Dropback Rhythm Metronome (3-Step 1.25s, 5-Step 1.80s, Play-Action 2.30s)
 *   4. Pass Placement 9-Zone Accuracy Chart (High/Mid/Low × Left/Mid/Right — starts at 0)
 *   5. Red-Zone Compressed-Window Decision Checklist (Fade, Smash, Stick, Boot)
 *
 * Wave 12: Wide Receiver Route-Tree & Passing Concept Atlas
 *   6. Interactive 0–9 Individual Route Tree Canvas (stem depth, break angle & cues)
 *   7. 2×2 & 3×1 Core Passing Concept Animator (Mesh, Flood, Four Verts, Y-Cross, Levels, Snag)
 *   8. Press-Release Footwork & Hand-Combat Drill Cards (Split, Speed, Diamond, Slide)
 *   9. WR Target-Share, Separation, Catch-in-Traffic & YAC Ledger (starts at 0 + .CSV)
 *  10. Scramble-Drill Rules Visual Guide (Near down, Deep over, RB flat canvas)
 *
 * Zero pre-filled fake stats: all throws, reps, completions, drops & targets initialize at 0.
 */

const KEY_QB_9ZONE = 'sideline_w33_qb_9zone_v1';
const KEY_QB_RHYTHM_LOG = 'sideline_w33_qb_rhythm_v1';
const KEY_QB_RZ_CHECKS = 'sideline_w33_qb_rz_checks_v1';
const KEY_WR_RELEASE_REPS = 'sideline_w33_wr_release_reps_v1';
const KEY_WR_YAC_LEDGER = 'sideline_w33_wr_yac_ledger_v1';

function esc(s) {
  return String(s ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
}

function loadJson(k, fb) {
  try {
    const raw = localStorage.getItem(k);
    return raw ? JSON.parse(raw) : fb;
  } catch (_e) {
    return fb;
  }
}

function saveJson(k, val) {
  try {
    localStorage.setItem(k, JSON.stringify(val));
  } catch (_e) {
    // ignore
  }
}

function downloadCsv(filename, rows) {
  const csv = rows
    .map((r) =>
      r
        .map((c) => {
          const s = String(c ?? '');
          return /[",\n]/.test(s) ? `"${s.replace(/"/g, '""')}"` : s;
        })
        .join(',')
    )
    .join('\n');
  const blob = new Blob([csv], { type: 'text/csv;charset=utf-8' });
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = filename;
  document.body.appendChild(a);
  a.click();
  document.body.removeChild(a);
  setTimeout(() => URL.revokeObjectURL(url), 1800);
}

function playMetronomeTone(freq = 880, durMs = 95) {
  try {
    const AudioCtx = window.AudioContext || window.webkitAudioContext;
    if (!AudioCtx) return;
    const ac = new AudioCtx();
    const osc = ac.createOscillator();
    const gain = ac.createGain();
    osc.type = 'sine';
    osc.frequency.value = freq;
    gain.gain.value = 0.16;
    osc.connect(gain);
    gain.connect(ac.destination);
    osc.start();
    setTimeout(() => {
      try {
        osc.stop();
        ac.close();
      } catch (_e) {
        // ignore
      }
    }, durMs);
  } catch (_e) {
    // ignore audio block
  }
}

function drawTurfBackdrop(ctx, w, h, losY) {
  ctx.fillStyle = '#091B14';
  ctx.fillRect(0, 0, w, h);
  ctx.strokeStyle = 'rgba(255,255,255,0.12)';
  ctx.lineWidth = 1;
  for (let y = 24; y < h; y += 36) {
    ctx.beginPath();
    ctx.moveTo(0, y);
    ctx.lineTo(w, y);
    ctx.stroke();
  }
  if (losY) {
    ctx.strokeStyle = '#38BDF8';
    ctx.lineWidth = 2.5;
    ctx.setLineDash([8, 6]);
    ctx.beginPath();
    ctx.moveTo(16, losY);
    ctx.lineTo(w - 16, losY);
    ctx.stroke();
    ctx.setLineDash([]);
  }
}

function drawArrow(ctx, x1, y1, x2, y2, color, width = 3) {
  ctx.strokeStyle = color;
  ctx.fillStyle = color;
  ctx.lineWidth = width;
  ctx.beginPath();
  ctx.moveTo(x1, y1);
  ctx.lineTo(x2, y2);
  ctx.stroke();
  const ang = Math.atan2(y2 - y1, x2 - x1);
  const head = 9;
  ctx.beginPath();
  ctx.moveTo(x2, y2);
  ctx.lineTo(x2 - head * Math.cos(ang - Math.PI / 6), y2 - head * Math.sin(ang - Math.PI / 6));
  ctx.lineTo(x2 - head * Math.cos(ang + Math.PI / 6), y2 - head * Math.sin(ang + Math.PI / 6));
  ctx.closePath();
  ctx.fill();
}

function drawPlayerDot(ctx, x, y, label, bg, fg = '#08101A', r = 13) {
  ctx.beginPath();
  ctx.arc(x, y, r, 0, Math.PI * 2);
  ctx.fillStyle = bg;
  ctx.fill();
  ctx.strokeStyle = 'rgba(255,255,255,0.45)';
  ctx.lineWidth = 1.5;
  ctx.stroke();
  ctx.fillStyle = fg;
  ctx.font = 'bold 10.5px sans-serif';
  ctx.textAlign = 'center';
  ctx.textBaseline = 'middle';
  ctx.fillText(label, x, y);
}

// ============================================================================
// W11.1 — PRE-SNAP MOFC / MOFO (1-HIGH VS 2-HIGH) BOX-COUNT TRAINER CANVAS
// ============================================================================
const SHELL_LOOKS = [
  {
    id: 'mofc_c1',
    title: 'MOFC • Cover 1 Man Free (7-Man Box)',
    tag: 'MIDDLE FIELD CLOSED (1-HIGH)',
    boxCount: 7,
    qbAnswer: '7 Defenders vs 5 OL -> Outnumbered in Run Box! Check RPO Slant/Bubble or Man-Beater Rub/Fade outside.',
    safeties: [{ x: 0.5, y: 0.16, lbl: 'FS' }],
    boxDefs: [
      { x: 0.34, y: 0.55, lbl: 'DE' },
      { x: 0.45, y: 0.55, lbl: 'NT' },
      { x: 0.56, y: 0.55, lbl: '3T' },
      { x: 0.67, y: 0.55, lbl: 'DE' },
      { x: 0.41, y: 0.42, lbl: 'W' },
      { x: 0.52, y: 0.41, lbl: 'M' },
      { x: 0.63, y: 0.42, lbl: 'SS' },
    ],
    corners: [
      { x: 0.13, y: 0.5, lbl: 'CB' },
      { x: 0.25, y: 0.48, lbl: 'NI' },
      { x: 0.87, y: 0.5, lbl: 'CB' },
    ],
  },
  {
    id: 'mofc_c3',
    title: 'MOFC • Cover 3 Sky Buzz (7/8-Man Box)',
    tag: 'MIDDLE FIELD CLOSED (1-HIGH)',
    boxCount: 7,
    qbAnswer: 'Single-high post safety closes vertical post. Attack Curl/Flat seams, 4-Verts bender, or Flood outside.',
    safeties: [{ x: 0.5, y: 0.15, lbl: 'FS' }],
    boxDefs: [
      { x: 0.35, y: 0.55, lbl: 'DE' },
      { x: 0.45, y: 0.55, lbl: '1T' },
      { x: 0.56, y: 0.55, lbl: '3T' },
      { x: 0.66, y: 0.55, lbl: 'DE' },
      { x: 0.43, y: 0.42, lbl: 'W' },
      { x: 0.55, y: 0.42, lbl: 'M' },
      { x: 0.72, y: 0.4, lbl: 'BZ' },
    ],
    corners: [
      { x: 0.13, y: 0.34, lbl: 'CB' },
      { x: 0.26, y: 0.46, lbl: 'NI' },
      { x: 0.87, y: 0.34, lbl: 'CB' },
    ],
  },
  {
    id: 'mofo_c2',
    title: 'MOFO • Cover 2 / Tampa-2 (6-Man Light Box)',
    tag: 'MIDDLE FIELD OPEN (2-HIGH)',
    boxCount: 6,
    qbAnswer: 'Light 6-Man Box vs 5 OL + QB Read -> GREEN LIGHT RUN! In pass game, attack deep middle hole or Smash.',
    safeties: [
      { x: 0.32, y: 0.18, lbl: 'FS' },
      { x: 0.68, y: 0.18, lbl: 'SS' },
    ],
    boxDefs: [
      { x: 0.35, y: 0.55, lbl: 'DE' },
      { x: 0.45, y: 0.55, lbl: '1T' },
      { x: 0.56, y: 0.55, lbl: '3T' },
      { x: 0.66, y: 0.55, lbl: 'DE' },
      { x: 0.44, y: 0.42, lbl: 'W' },
      { x: 0.56, y: 0.41, lbl: 'M' },
    ],
    corners: [
      { x: 0.13, y: 0.52, lbl: 'CB' },
      { x: 0.25, y: 0.45, lbl: 'NI' },
      { x: 0.87, y: 0.52, lbl: 'CB' },
    ],
  },
  {
    id: 'mofo_c4',
    title: 'MOFO • Cover 4 Quarters (6-Man Box)',
    tag: 'MIDDLE FIELD OPEN (2-HIGH)',
    boxCount: 6,
    qbAnswer: 'Safeties capped at 10–12 yds reading #2. Run Inside Zone/Duo into 6-box or work underneath Mesh/Levels.',
    safeties: [
      { x: 0.34, y: 0.24, lbl: 'FS' },
      { x: 0.66, y: 0.24, lbl: 'SS' },
    ],
    boxDefs: [
      { x: 0.35, y: 0.55, lbl: 'DE' },
      { x: 0.45, y: 0.55, lbl: 'NT' },
      { x: 0.56, y: 0.55, lbl: '3T' },
      { x: 0.66, y: 0.55, lbl: 'DE' },
      { x: 0.44, y: 0.43, lbl: 'W' },
      { x: 0.56, y: 0.43, lbl: 'M' },
    ],
    corners: [
      { x: 0.13, y: 0.36, lbl: 'CB' },
      { x: 0.25, y: 0.45, lbl: 'NI' },
      { x: 0.87, y: 0.36, lbl: 'CB' },
    ],
  },
  {
    id: 'zero_blitz',
    title: 'NO POST • Cover 0 All-Out Pressure (7+ RushThreat)',
    tag: 'ZERO HIGH • HOT ALERT!',
    boxCount: 7,
    qbAnswer: 'NO FREE SAFETY! Confirm protection slide, know your HOT sight-adjust (Slant / Speed Out / RB Flare) immediately!',
    safeties: [],
    boxDefs: [
      { x: 0.31, y: 0.55, lbl: 'OLB' },
      { x: 0.4, y: 0.55, lbl: 'DE' },
      { x: 0.5, y: 0.55, lbl: 'NT' },
      { x: 0.6, y: 0.55, lbl: 'DE' },
      { x: 0.69, y: 0.55, lbl: 'SS' },
      { x: 0.45, y: 0.48, lbl: 'W' },
      { x: 0.55, y: 0.48, lbl: 'M' },
    ],
    corners: [
      { x: 0.13, y: 0.54, lbl: 'CB' },
      { x: 0.25, y: 0.53, lbl: 'FS' },
      { x: 0.87, y: 0.54, lbl: 'CB' },
    ],
  },
];

function openQbMofcTrainerModal(ctx) {
  const { openModal } = ctx;
  let idx = 0;
  const body = openModal(
    'QB Pre-Snap MOFC / MOFO & Box-Count Lab',
    '1-High vs 2-High Safety Shell ID • Tackle-to-Tackle Box Arithmetic'
  );
  if (!body) return;

  function render() {
    const lk = SHELL_LOOKS[idx];
    body.innerHTML = `
      <div style="display:flex;flex-direction:column;gap:12px;">
        <div style="display:flex;flex-wrap:wrap;gap:6px;">
          ${SHELL_LOOKS.map(
            (s, i) => `
            <button type="button" class="w33-shell-btn" data-i="${i}"
              style="padding:7px 12px;border-radius:999px;border:1px solid rgba(255,255,255,0.16);font-size:11.5px;font-weight:800;cursor:pointer;background:${
                i === idx ? '#FCC934' : '#0F172A'
              };color:${i === idx ? '#09111C' : '#E2E8F0'};">
              ${esc(s.title.split('•')[1]?.trim() || s.title)}
            </button>`
          ).join('')}
        </div>

        <canvas id="w33-mofc-canvas" width="540" height="290" style="width:100%;border-radius:20px;border:1px solid rgba(255,255,255,0.14);"></canvas>

        <div style="background:rgba(15,23,42,0.85);border:1px solid rgba(56,189,248,0.3);border-radius:22px;padding:14px;">
          <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:6px;">
            <span style="font-size:11px;font-weight:900;color:#FCC934;">${esc(lk.tag)}</span>
            <span style="padding:3px 10px;border-radius:999px;background:rgba(80,227,154,0.16);color:#50E39A;font-size:11.5px;font-weight:900;">
              BOX COUNT: ${lk.boxCount} DEFENDERS
            </span>
          </div>
          <div style="font-size:13px;color:#F8FAFC;line-height:1.45;font-weight:600;">${esc(lk.qbAnswer)}</div>
        </div>
      </div>
    `;

    const cv = body.querySelector('#w33-mofc-canvas');
    if (cv) {
      const c = cv.getContext('2d');
      const w = cv.width;
      const h = cv.height;
      const los = h * 0.64;
      drawTurfBackdrop(c, w, h, los);

      // Middle-of-field Post Zone highlight
      c.strokeStyle = lk.safeties.length === 1 ? 'rgba(248,113,113,0.7)' : 'rgba(80,227,154,0.7)';
      c.fillStyle = lk.safeties.length === 1 ? 'rgba(248,113,113,0.14)' : 'rgba(80,227,154,0.14)';
      c.lineWidth = 2;
      c.beginPath();
      c.roundRect(w * 0.4, 14, w * 0.2, 58, 12);
      c.fill();
      c.stroke();
      c.fillStyle = '#F8FAFC';
      c.font = 'bold 10px sans-serif';
      c.textAlign = 'center';
      c.fillText(lk.safeties.length === 1 ? 'MOF CLOSED' : lk.safeties.length === 2 ? 'MOF OPEN' : 'ZERO POST!', w * 0.5, 27);

      // Tackle box highlight
      c.strokeStyle = 'rgba(252,201,52,0.65)';
      c.fillStyle = 'rgba(252,201,52,0.08)';
      c.beginPath();
      c.roundRect(w * 0.29, h * 0.35, w * 0.42, h * 0.26, 12);
      c.fill();
      c.stroke();

      // Offense 11 personnel (3x1)
      [0.42, 0.46, 0.5, 0.54, 0.58].forEach((ox, oi) =>
        drawPlayerDot(c, w * ox, los + 16, oi === 2 ? 'C' : 'OL', '#38BDF8')
      );
      drawPlayerDot(c, w * 0.5, los + 54, 'QB', '#FCC934');
      drawPlayerDot(c, w * 0.43, los + 56, 'RB', '#50E39A');
      drawPlayerDot(c, w * 0.13, los + 16, 'X', '#38BDF8');
      drawPlayerDot(c, w * 0.25, los + 24, 'H', '#38BDF8');
      drawPlayerDot(c, w * 0.64, los + 18, 'Y', '#38BDF8');
      drawPlayerDot(c, w * 0.87, los + 16, 'Z', '#38BDF8');

      lk.safeties.forEach((p) => drawPlayerDot(c, w * p.x, h * p.y, p.lbl, '#C084FC', '#08101A'));
      lk.boxDefs.forEach((p) => drawPlayerDot(c, w * p.x, h * p.y, p.lbl, '#F87171', '#08101A'));
      lk.corners.forEach((p) => drawPlayerDot(c, w * p.x, h * p.y, p.lbl, '#FB923C', '#08101A'));
    }

    body.querySelectorAll('.w33-shell-btn').forEach((b) => {
      b.addEventListener('click', () => {
        idx = Number(b.getAttribute('data-i') || 0);
        render();
      });
    });
  }

  render();
}

// ============================================================================
// W11.2 — RPO CONFLICT-DEFENDER KEY SIMULATOR
// ============================================================================
const RPO_SCENARIOS = [
  {
    title: '1st-Level Read • EMOL Crashes Down Inside',
    decision: 'PULL & ATTACK PERIMETER',
    color: '#FCC934',
    cue: 'Unblocked Backside DE/EMOL closes down the line chasing RB -> QB disconnects smoothly & runs C/D alley!',
    mode: 'pull',
  },
  {
    title: '1st-Level Read • EMOL Squeezes / Stays Home Wide',
    decision: 'GIVE INSIDE ZONE TO RB',
    color: '#50E39A',
    cue: 'EMOL sits flat on QB -> Soft belly ride & clean GIVE to RB hitting frontside A/B double-team crease.',
    mode: 'give',
  },
  {
    title: '2nd-Level RPO • Apex Overhang LB Triggers into Box',
    decision: 'PULL & FIRE NOW BUBBLE / GLANCE!',
    color: '#38BDF8',
    cue: 'Conflict Apex defender steps forward toward run mesh -> QB pulls & snaps quick-release Bubble/Slant into vacated space!',
    mode: 'throw',
  },
  {
    title: '2nd-Level RPO • Apex Overhang LB Widens with #2 Slot',
    decision: 'GIVE RUN — NUMBERS ADVANTAGE IN BOX',
    color: '#50E39A',
    cue: 'Apex defender honors #2 screen/route -> 5 OL block 5 in box, hand the football off cleanly!',
    mode: 'give',
  },
];

function openRpoKeySimulatorModal(ctx) {
  const { openModal } = ctx;
  let idx = 0;
  const body = openModal(
    'RPO Conflict-Defender Read Simulator',
    '1st-Level EMOL Zone-Read & 2nd-Level Apex LB Run-Pass Option Lab'
  );
  if (!body) return;

  function render() {
    const sc = RPO_SCENARIOS[idx];
    body.innerHTML = `
      <div style="display:flex;flex-direction:column;gap:12px;">
        <div style="display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:6px;">
          ${RPO_SCENARIOS.map(
            (s, i) => `
            <button type="button" class="w33-rpo-btn" data-i="${i}"
              style="padding:9px 10px;border-radius:14px;border:1px solid rgba(255,255,255,0.15);font-size:11.5px;font-weight:800;text-align:left;cursor:pointer;background:${
                i === idx ? '#1E3A5F' : '#0F172A'
              };color:${i === idx ? '#FCC934' : '#CBD5E1'};">
              ${esc(s.title)}
            </button>`
          ).join('')}
        </div>

        <canvas id="w33-rpo-canvas" width="540" height="270" style="width:100%;border-radius:20px;border:1px solid rgba(255,255,255,0.14);"></canvas>

        <div style="background:rgba(15,23,42,0.85);border-left:4px solid ${sc.color};border-radius:18px;padding:13px;">
          <div style="font-size:13px;font-weight:900;color:${sc.color};margin-bottom:4px;">DECISION: ${esc(sc.decision)}</div>
          <div style="font-size:12.5px;color:#E2E8F0;line-height:1.45;">${esc(sc.cue)}</div>
        </div>
      </div>
    `;

    const cv = body.querySelector('#w33-rpo-canvas');
    if (cv) {
      const c = cv.getContext('2d');
      const w = cv.width;
      const h = cv.height;
      const los = h * 0.56;
      drawTurfBackdrop(c, w, h, los);

      [0.38, 0.44, 0.5, 0.56, 0.62].forEach((ox, i) =>
        drawPlayerDot(c, w * ox, los + 14, i === 2 ? 'C' : 'OL', '#38BDF8')
      );
      drawPlayerDot(c, w * 0.5, los + 58, 'QB', '#FCC934');
      drawPlayerDot(c, w * 0.42, los + 58, 'RB', '#50E39A');
      drawPlayerDot(c, w * 0.78, los + 22, '#2', '#38BDF8');
      drawPlayerDot(c, w * 0.9, los + 14, '#1', '#38BDF8');

      // Conflict defenders
      drawPlayerDot(c, w * 0.67, los - 14, 'KEY', '#F87171', '#08101A', 15);
      drawPlayerDot(c, w * 0.74, los - 52, 'APX', '#FB923C', '#08101A', 15);

      if (sc.mode === 'give') {
        drawArrow(c, w * 0.42, los + 46, w * 0.49, los - 48, '#50E39A', 4);
      } else if (sc.mode === 'pull') {
        drawArrow(c, w * 0.67, los - 14, w * 0.55, los + 16, '#F87171', 2.5);
        drawArrow(c, w * 0.5, los + 58, w * 0.74, los - 36, '#FCC934', 4);
      } else {
        drawArrow(c, w * 0.74, los - 52, w * 0.61, los - 16, '#F87171', 2.5);
        drawArrow(c, w * 0.78, los + 22, w * 0.88, los + 26, '#38BDF8', 3);
        drawArrow(c, w * 0.5, los + 58, w * 0.86, los + 26, '#38BDF8', 4);
      }
    }

    body.querySelectorAll('.w33-rpo-btn').forEach((b) => {
      b.addEventListener('click', () => {
        idx = Number(b.getAttribute('data-i') || 0);
        render();
      });
    });
  }

  render();
}

// ============================================================================
// W11.3 — QB RELEASE & DROPBACK RHYTHM METRONOME
// ============================================================================
const QB_DROP_PRESETS = [
  { id: 'rpo', label: '1-Step / RPO Now', targetSec: 0.9, hitchSec: 0.65 },
  { id: '3step', label: '3-Step Quick Game', targetSec: 1.25, hitchSec: 0.95 },
  { id: '5step', label: '5-Step Rhythm + Hitch', targetSec: 1.8, hitchSec: 1.45 },
  { id: 'pa', label: 'Play-Action / 7-Step', targetSec: 2.3, hitchSec: 1.85 },
  { id: '7v7', label: '7v7 4.00s Sack Clock', targetSec: 4.0, hitchSec: 2.6 },
];

function openQbDropbackMetronomeModal(ctx) {
  const { openModal } = ctx;
  let presetIdx = 1;
  let running = false;
  let startPerf = 0;
  let rafId = null;
  let hitchFired = false;
  let releaseFired = false;
  const reps = loadJson(KEY_QB_RHYTHM_LOG, []);

  const body = openModal(
    'QB Dropback & Release Rhythm Metronome',
    '0.01s Snap-to-Release Timer • Audio Hitch & Target-Window Cues (Starts at 0 Reps)'
  );
  if (!body) return;

  function stopLoop() {
    running = false;
    if (rafId) cancelAnimationFrame(rafId);
    rafId = null;
  }

  function render(currentElapsed = 0) {
    const pr = QB_DROP_PRESETS[presetIdx];
    body.innerHTML = `
      <div style="display:flex;flex-direction:column;gap:12px;">
        <div style="display:flex;flex-wrap:wrap;gap:6px;">
          ${QB_DROP_PRESETS.map(
            (p, i) => `
            <button type="button" class="w33-qb-pre" data-i="${i}"
              style="padding:7px 12px;border-radius:999px;border:1px solid rgba(255,255,255,0.16);font-size:11.5px;font-weight:800;cursor:pointer;background:${
                i === presetIdx ? '#FCC934' : '#0F172A'
              };color:${i === presetIdx ? '#09111C' : '#E2E8F0'};">
              ${esc(p.label)} (${p.targetSec.toFixed(2)}s)
            </button>`
          ).join('')}
        </div>

        <div style="background:rgba(15,23,42,0.88);border:1px solid rgba(255,255,255,0.14);border-radius:26px;padding:20px;text-align:center;">
          <div style="font-size:11px;font-weight:900;color:#38BDF8;letter-spacing:0.1em;">
            TARGET RELEASE: ${pr.targetSec.toFixed(2)}s  •  PLANT/HITCH CUE: ${pr.hitchSec.toFixed(2)}s
          </div>
          <div id="w33-qb-clock" style="font-size:52px;font-weight:900;font-variant-numeric:tabular-nums;color:#F8FAFC;margin:10px 0;">
            ${currentElapsed.toFixed(2)}s
          </div>
          <div id="w33-qb-phase" style="font-size:13px;font-weight:800;color:#94A3B8;margin-bottom:12px;">
            Tap "SNAP!" on center snap, then tap "BALL OUT!" at release
          </div>
          <div style="display:flex;gap:10px;">
            <button type="button" id="w33-qb-snap" style="flex:1;padding:13px;border-radius:999px;border:none;background:${
              running ? '#50E39A' : '#FCC934'
            };color:#09111C;font-weight:900;font-size:14px;cursor:pointer;">
              ${running ? 'BALL OUT! (Log Release)' : 'SNAP! (Start Drop)'}
            </button>
            <button type="button" id="w33-qb-clear" style="padding:13px 16px;border-radius:999px;border:1px solid rgba(255,255,255,0.18);background:#0F172A;color:#CBD5E1;font-weight:800;cursor:pointer;">
              Clear Log
            </button>
          </div>
        </div>

        <div style="background:rgba(15,23,42,0.76);border:1px solid rgba(255,255,255,0.11);border-radius:22px;padding:14px;">
          <div style="font-size:11px;font-weight:800;color:#FCC934;margin-bottom:6px;">
            RECENT QB RELEASE REPS (${reps.length} LOGGED)
          </div>
          ${
            reps.length === 0
              ? '<div style="font-size:12.5px;color:#64748B;">0 reps logged yet — starts strictly at 0.</div>'
              : reps
                  .slice(-6)
                  .reverse()
                  .map(
                    (r) => `
                    <div style="display:flex;justify-content:space-between;padding:6px 0;border-bottom:1px solid rgba(255,255,255,0.06);font-size:12.5px;">
                      <span style="color:#E2E8F0;font-weight:700;">${esc(r.preset)}</span>
                      <span style="font-weight:900;color:${r.delta <= 0.12 ? '#50E39A' : '#FB923C'};">
                        ${Number(r.sec).toFixed(2)}s (${r.sec <= r.target ? 'On-Time ✓' : `+${(r.sec - r.target).toFixed(2)}s Late`})
                      </span>
                    </div>`
                  )
                  .join('')
          }
        </div>
      </div>
    `;

    body.querySelectorAll('.w33-qb-pre').forEach((b) => {
      b.addEventListener('click', () => {
        stopLoop();
        presetIdx = Number(b.getAttribute('data-i') || 0);
        render(0);
      });
    });

    body.querySelector('#w33-qb-snap')?.addEventListener('click', () => {
      const p = QB_DROP_PRESETS[presetIdx];
      if (!running) {
        running = true;
        hitchFired = false;
        releaseFired = false;
        startPerf = performance.now();
        playMetronomeTone(660, 80);
        render(0);
        const tick = () => {
          if (!running) return;
          const el = (performance.now() - startPerf) / 1000;
          const clk = body.querySelector('#w33-qb-clock');
          const ph = body.querySelector('#w33-qb-phase');
          if (!clk) {
            stopLoop();
            return;
          }
          clk.textContent = `${el.toFixed(2)}s`;
          if (!hitchFired && el >= p.hitchSec) {
            hitchFired = true;
            playMetronomeTone(880, 75);
          }
          if (!releaseFired && el >= p.targetSec) {
            releaseFired = true;
            playMetronomeTone(1180, 130);
          }
          if (ph) {
            if (el < p.hitchSec) {
              ph.style.color = '#38BDF8';
              ph.textContent = 'DROPBACK IN PROGRESS...';
            } else if (el <= p.targetSec + 0.1) {
              ph.style.color = '#50E39A';
              ph.textContent = 'PLANT & RIP IT — TARGET WINDOW!';
            } else {
              ph.style.color = '#F87171';
              ph.textContent = 'PAST RHYTHM WINDOW — HITCH / ESCAPE!';
            }
          }
          rafId = requestAnimationFrame(tick);
        };
        rafId = requestAnimationFrame(tick);
      } else {
        const finalSec = (performance.now() - startPerf) / 1000;
        stopLoop();
        reps.push({
          preset: p.label,
          sec: Number(finalSec.toFixed(2)),
          target: p.targetSec,
          delta: Math.abs(finalSec - p.targetSec),
        });
        saveJson(KEY_QB_RHYTHM_LOG, reps);
        render(finalSec);
      }
    });

    body.querySelector('#w33-qb-clear')?.addEventListener('click', () => {
      stopLoop();
      reps.length = 0;
      saveJson(KEY_QB_RHYTHM_LOG, reps);
      render(0);
    });
  }

  render(0);
}

// ============================================================================
// W11.4 — PASS PLACEMENT 9-ZONE ACCURACY CHART
// ============================================================================
const ZONE_LABELS = [
  'High-Left',
  'High-Mid',
  'High-Right',
  'Mid-Left (Lead)',
  'On-Numbers',
  'Mid-Right (Lead)',
  'Low-Left',
  'Low-Center',
  'Low-Right',
];

function openQbNineZoneChartModal(ctx) {
  const { openModal, showToast } = ctx;
  const store = loadJson(KEY_QB_9ZONE, {});
  let outcome = 'comp'; // comp | inc | drop

  const body = openModal(
    'QB 9-Zone Pass Placement Accuracy Chart',
    'High/Mid/Low × Left/Mid/Right Strike Grid • Completions, Misses & Drops (Starts at 0)'
  );
  if (!body) return;

  function render() {
    let totComp = 0;
    let totInc = 0;
    let totDrop = 0;
    for (let i = 0; i < 9; i += 1) {
      const z = store[i] || { comp: 0, inc: 0, drop: 0 };
      totComp += Number(z.comp || 0);
      totInc += Number(z.inc || 0);
      totDrop += Number(z.drop || 0);
    }
    const totAtt = totComp + totInc + totDrop;
    const compPct = totAtt > 0 ? ((totComp * 100) / totAtt).toFixed(1) : '0.0';
    const adjPct = totAtt > 0 ? (((totComp + totDrop) * 100) / totAtt).toFixed(1) : '0.0';

    body.innerHTML = `
      <div style="display:flex;flex-direction:column;gap:12px;">
        <div style="display:flex;justify-content:space-between;align-items:center;background:rgba(15,23,42,0.85);border:1px solid rgba(255,255,255,0.12);border-radius:20px;padding:13px;">
          <div>
            <div style="font-size:10.5px;color:#94A3B8;font-weight:800;">TOTAL THROWS</div>
            <div style="font-size:20px;font-weight:900;color:#F8FAFC;">${totComp}/${totAtt} (${compPct}%)</div>
          </div>
          <div style="text-align:right;">
            <div style="font-size:10.5px;color:#94A3B8;font-weight:800;">ON-TARGET (INCL. ${totDrop} DROPS)</div>
            <div style="font-size:20px;font-weight:900;color:#50E39A;">${adjPct}%</div>
          </div>
        </div>

        <div style="display:flex;gap:6px;">
          ${[
            { id: 'comp', lbl: '+ Log Completion', col: '#50E39A' },
            { id: 'drop', lbl: '+ Log WR Drop (On-Target)', col: '#FCC934' },
            { id: 'inc', lbl: '+ Log Off-Target Miss', col: '#F87171' },
          ]
            .map(
              (m) => `
            <button type="button" class="w33-zmode" data-m="${m.id}"
              style="flex:1;padding:9px 8px;border-radius:999px;border:1px solid rgba(255,255,255,0.16);font-size:11px;font-weight:900;cursor:pointer;background:${
                outcome === m.id ? m.col : '#0F172A'
              };color:${outcome === m.id ? '#08111C' : '#CBD5E1'};">
              ${esc(m.lbl)}
            </button>`
            )
            .join('')}
        </div>

        <div style="display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:8px;">
          ${ZONE_LABELS.map((lbl, idx) => {
            const z = store[idx] || { comp: 0, inc: 0, drop: 0 };
            const att = Number(z.comp || 0) + Number(z.inc || 0) + Number(z.drop || 0);
            const pct = att > 0 ? Math.round((Number(z.comp || 0) * 100) / att) : 0;
            return `
              <button type="button" class="w33-zcell" data-i="${idx}"
                style="padding:14px 8px;border-radius:18px;border:1px solid rgba(255,255,255,0.15);background:rgba(13,24,38,0.92);color:#fff;cursor:pointer;display:flex;flex-direction:column;align-items:center;gap:4px;">
                <span style="font-size:11px;font-weight:800;color:#38BDF8;">${esc(lbl)}</span>
                <span style="font-size:18px;font-weight:900;color:${att > 0 ? '#50E39A' : '#64748B'};">${z.comp || 0}/${att}</span>
                <span style="font-size:10.5px;color:#94A3B8;">${att > 0 ? `${pct}% • ${z.drop || 0} Drp` : 'Tap to Log'}</span>
              </button>`;
          }).join('')}
        </div>

        <div style="display:flex;gap:8px;">
          <button type="button" id="w33-z-csv" style="flex:1;padding:10px;border-radius:999px;border:none;background:#38BDF8;color:#08111C;font-weight:900;cursor:pointer;">
            Export 9-Zone Chart .CSV
          </button>
          <button type="button" id="w33-z-reset" style="padding:10px 16px;border-radius:999px;border:1px solid rgba(248,113,113,0.4);background:transparent;color:#FCA5A5;font-weight:800;cursor:pointer;">
            Reset 0
          </button>
        </div>
      </div>
    `;

    body.querySelectorAll('.w33-zmode').forEach((b) => {
      b.addEventListener('click', () => {
        outcome = b.getAttribute('data-m') || 'comp';
        render();
      });
    });

    body.querySelectorAll('.w33-zcell').forEach((cell) => {
      cell.addEventListener('click', () => {
        const i = Number(cell.getAttribute('data-i') || 0);
        if (!store[i]) store[i] = { comp: 0, inc: 0, drop: 0 };
        store[i][outcome] = Number(store[i][outcome] || 0) + 1;
        saveJson(KEY_QB_9ZONE, store);
        render();
      });
    });

    body.querySelector('#w33-z-reset')?.addEventListener('click', () => {
      Object.keys(store).forEach((k) => delete store[k]);
      saveJson(KEY_QB_9ZONE, store);
      render();
    });

    body.querySelector('#w33-z-csv')?.addEventListener('click', () => {
      const rows = [['Zone', 'Completions', 'Drops', 'OffTargetMisses', 'TotalAttempts']];
      ZONE_LABELS.forEach((lbl, i) => {
        const z = store[i] || { comp: 0, inc: 0, drop: 0 };
        rows.push([lbl, z.comp || 0, z.drop || 0, z.inc || 0, (z.comp || 0) + (z.drop || 0) + (z.inc || 0)]);
      });
      downloadCsv('qb_9zone_pass_placement.csv', rows);
      showToast?.('Exported QB 9-Zone Pass Placement .CSV!');
    });
  }

  render();
}

// ============================================================================
// W11.5 — RED-ZONE COMPRESSED-WINDOW DECISION CHECKLIST
// ============================================================================
const RZ_FAMILIES = [
  {
    id: 'fade',
    name: 'Goal-Line Fade / Back-Shoulder (+8 & In)',
    rules: [
      'Confirm 1-on-1 outside with no cloud corner trap',
      'Pre-snap check: Press -> High Pylon Fade (4 yds deep); Off/Soft -> Back-Shoulder at 1 yd',
      'Never throw late inside — our guy or nobody out the back corner!',
    ],
  },
  {
    id: 'smash',
    name: 'Red-Zone Smash / Snag High-Low (+18 to +6)',
    rules: [
      'Key flat corner/nickel leverage on snap',
      'Corner sinks with #2 Corner route -> Hit #1 Hitch/Snag right on numbers',
      'Corner squats hard on Hitch -> Layer firm touch ball to back pylon!',
    ],
  },
  {
    id: 'stick',
    name: 'Compressed 3-Way Stick / Flat (+12 to +4)',
    rules: [
      '1st Look: Pre-snap quick Fade alert if isolated weakside',
      '2nd Look: Y-Stick settling at 5–6 yds vs Flat Defender horizontal stretch',
      '3rd Look: RB Shoot-Flat to pylon — zero sacks inside the +10!',
    ],
  },
  {
    id: 'boot',
    name: 'Naked Bootleg Flood (+15 to +2)',
    rules: [
      'Sell hard run-action mesh — turn back fully to defense',
      'Snap eyes immediately to Front Pylon Flat -> Intermediate Crossing Over -> Run/Throw Away',
      'If edge crashes unblocked, throw ball cleanly past end-line pylon (no grounding!).',
    ],
  },
];

function openRedZoneDecisionChecklistModal(ctx) {
  const { openModal } = ctx;
  const checks = loadJson(KEY_QB_RZ_CHECKS, {});
  const body = openModal(
    'Red-Zone Compressed-Window QB Checklist',
    'Fade • Smash • Stick • Bootleg Ball-Security & Progression Discipline'
  );
  if (!body) return;

  function render() {
    body.innerHTML = `
      <div style="display:flex;flex-direction:column;gap:10px;">
        ${RZ_FAMILIES.map(
          (fam) => `
          <div style="background:rgba(15,23,42,0.8);border:1px solid rgba(255,255,255,0.12);border-radius:20px;padding:13px;">
            <div style="font-size:12.5px;font-weight:900;color:#FCC934;margin-bottom:6px;">${esc(fam.name)}</div>
            ${fam.rules
              .map((rl, ri) => {
                const k = `${fam.id}_${ri}`;
                const done = Boolean(checks[k]);
                return `
                  <label style="display:flex;align-items:flex-start;gap:9px;padding:5px 0;cursor:pointer;">
                    <input type="checkbox" class="w33-rz-chk" data-k="${esc(k)}" ${done ? 'checked' : ''} style="margin-top:3px;accent-color:#50E39A;" />
                    <span style="font-size:12.5px;color:${done ? '#50E39A' : '#E2E8F0'};">${esc(rl)}</span>
                  </label>`;
              })
              .join('')}
          </div>`
        ).join('')}
      </div>
    `;
    body.querySelectorAll('.w33-rz-chk').forEach((c) => {
      c.addEventListener('change', () => {
        checks[c.getAttribute('data-k')] = c.checked;
        saveJson(KEY_QB_RZ_CHECKS, checks);
        render();
      });
    });
  }

  render();
}

// ============================================================================
// W12.1 — INTERACTIVE 0–9 INDIVIDUAL WR ROUTE TREE CANVAS
// ============================================================================
const ROUTE_TREE = [
  { num: 0, name: '0 • Hitch / Now', depth: '5 Yds', cue: 'Burst 5 yds, violent 3-step sink & show chest numbers back to QB.', pts: [[0.5, 0.84], [0.5, 0.62], [0.47, 0.67]] },
  { num: 1, name: '1 • Speed Flat', depth: '2–3 Yds', cue: 'Win outside leverage immediately; head snaps around on step 2.', pts: [[0.5, 0.84], [0.5, 0.75], [0.84, 0.72]] },
  { num: 2, name: '2 • Quick Slant', depth: '3 Steps', cue: '3 hard outside-inside steps (outside foot plant at 45°), catch out in front.', pts: [[0.5, 0.84], [0.5, 0.69], [0.22, 0.5]] },
  { num: 3, name: '3 • Comeback', depth: '14->12 Yds', cue: 'Sell vertical Go through 14 yds, snap outside down 45° toward sideline.', pts: [[0.5, 0.84], [0.5, 0.34], [0.76, 0.44]] },
  { num: 4, name: '4 • Curl', depth: '12->10 Yds', cue: 'Push DB heels to 12 yds, drop hips & work back inside to 10 yds.', pts: [[0.5, 0.84], [0.5, 0.4], [0.4, 0.49]] },
  { num: 5, name: '5 • Speed/Square Out', depth: '10–12 Yds', cue: 'Stack inside stem, plant inside foot at 10–12 yds & stay flat (no drift!).', pts: [[0.5, 0.84], [0.5, 0.44], [0.86, 0.44]] },
  { num: 6, name: '6 • Dig / Square In', depth: '12–15 Yds', cue: 'Threaten vertical to 12–15 yds, square 90° break across hashes.', pts: [[0.5, 0.84], [0.5, 0.38], [0.16, 0.38]] },
  { num: 7, name: '7 • Corner / Flag', depth: '12+ Yds', cue: 'Stem inside to move safety, nod & break 45° toward high pylon.', pts: [[0.5, 0.84], [0.47, 0.44], [0.84, 0.16]] },
  { num: 8, name: '8 • Post', depth: '12+ Yds', cue: 'Press outside hip of CB to 12 yds, stick outside foot & aim goal-post.', pts: [[0.5, 0.84], [0.53, 0.44], [0.18, 0.14]] },
  { num: 9, name: '9 • Go / Fade', depth: 'Vertical', cue: 'Win red-line 4 yds from sideline, late hands & stack over top.', pts: [[0.5, 0.84], [0.5, 0.12]] },
];

function openWrRouteTreeModal(ctx) {
  const { openModal } = ctx;
  let activeRoute = 8;
  const body = openModal(
    'Interactive 0–9 Wide Receiver Route Tree',
    'Even Numbers Break Inside • Odd Numbers Break Outside • Tap Any Route 0–9'
  );
  if (!body) return;

  function render() {
    const rt = ROUTE_TREE[activeRoute];
    body.innerHTML = `
      <div style="display:flex;flex-direction:column;gap:11px;">
        <div style="display:grid;grid-template-columns:repeat(5,minmax(0,1fr));gap:6px;">
          ${ROUTE_TREE.map(
            (r, i) => `
            <button type="button" class="w33-rt-btn" data-i="${i}"
              style="padding:8px 4px;border-radius:12px;border:1px solid rgba(255,255,255,0.16);font-size:11.5px;font-weight:900;cursor:pointer;background:${
                i === activeRoute ? '#FCC934' : '#0F172A'
              };color:${i === activeRoute ? '#09111C' : '#E2E8F0'};">
              #${r.num} ${esc(r.name.split('•')[1]?.trim().split(' ')[0] || '')}
            </button>`
          ).join('')}
        </div>

        <canvas id="w33-rt-canvas" width="520" height="300" style="width:100%;border-radius:20px;border:1px solid rgba(255,255,255,0.14);"></canvas>

        <div style="background:rgba(15,23,42,0.85);border:1px solid rgba(252,201,52,0.35);border-radius:20px;padding:13px;">
          <div style="display:flex;justify-content:space-between;margin-bottom:4px;">
            <span style="font-size:14px;font-weight:900;color:#FCC934;">${esc(rt.name)}</span>
            <span style="font-size:12px;font-weight:800;color:#50E39A;">Break Depth: ${esc(rt.depth)}</span>
          </div>
          <div style="font-size:12.5px;color:#E2E8F0;line-height:1.45;">${esc(rt.cue)}</div>
        </div>
      </div>
    `;

    const cv = body.querySelector('#w33-rt-canvas');
    if (cv) {
      const c = cv.getContext('2d');
      const w = cv.width;
      const h = cv.height;
      drawTurfBackdrop(c, w, h, h * 0.84);

      // Ghost all 10 routes
      ROUTE_TREE.forEach((r, idx) => {
        if (idx === activeRoute) return;
        c.strokeStyle = 'rgba(255,255,255,0.18)';
        c.lineWidth = 1.8;
        c.beginPath();
        r.pts.forEach((pt, pi) => {
          if (pi === 0) c.moveTo(w * pt[0], h * pt[1]);
          else c.lineTo(w * pt[0], h * pt[1]);
        });
        c.stroke();
        const end = r.pts[r.pts.length - 1];
        c.fillStyle = 'rgba(255,255,255,0.48)';
        c.font = 'bold 11px sans-serif';
        c.fillText(String(r.num), w * end[0], h * end[1] - 6);
      });

      // Highlight selected route
      c.strokeStyle = '#FCC934';
      c.lineWidth = 4;
      c.beginPath();
      rt.pts.forEach((pt, pi) => {
        if (pi === 0) c.moveTo(w * pt[0], h * pt[1]);
        else c.lineTo(w * pt[0], h * pt[1]);
      });
      c.stroke();
      const prev = rt.pts[rt.pts.length - 2];
      const last = rt.pts[rt.pts.length - 1];
      drawArrow(c, w * prev[0], h * prev[1], w * last[0], h * last[1], '#FCC934', 4);
      drawPlayerDot(c, w * 0.5, h * 0.84, 'WR', '#38BDF8', '#08101A', 15);
    }

    body.querySelectorAll('.w33-rt-btn').forEach((b) => {
      b.addEventListener('click', () => {
        activeRoute = Number(b.getAttribute('data-i') || 0);
        render();
      });
    });
  }

  render();
}

// ============================================================================
// W12.2 — 2×2 & 3×1 CORE PASSING CONCEPT ANIMATOR
// ============================================================================
const PASS_CONCEPTS = [
  {
    name: 'Mesh (2×2 Rub & Wheel)',
    beater: 'Beats Man & Zone • Read: 1) Wheel Alert -> 2) Shallow Mesh Rub -> 3) OTB Sit',
    routes: [
      { lbl: 'X', col: '#FCC934', pts: [[0.14, 0.78], [0.24, 0.62], [0.76, 0.62]] },
      { lbl: 'Z', col: '#50E39A', pts: [[0.86, 0.78], [0.74, 0.65], [0.24, 0.65]] },
      { lbl: 'H', col: '#38BDF8', pts: [[0.28, 0.8], [0.35, 0.44], [0.16, 0.24]] },
      { lbl: 'RB', col: '#C084FC', pts: [[0.44, 0.88], [0.78, 0.8], [0.9, 0.24]] },
    ],
  },
  {
    name: 'Sail / 3-Level Flood (3×1)',
    beater: 'Beats Cover 3 & Cover 4 • 3 Vertical Levels on Sideline (Go + 12-Yd Out + Flat)',
    routes: [
      { lbl: 'Z', col: '#F87171', pts: [[0.88, 0.78], [0.88, 0.14]] },
      { lbl: 'Y', col: '#FCC934', pts: [[0.72, 0.78], [0.72, 0.42], [0.92, 0.42]] },
      { lbl: 'H', col: '#50E39A', pts: [[0.6, 0.8], [0.9, 0.68]] },
      { lbl: 'X', col: '#38BDF8', pts: [[0.14, 0.78], [0.14, 0.46], [0.36, 0.46]] },
    ],
  },
  {
    name: 'Four Verticals + Seam Bender',
    beater: 'Stretches Cover 3 Single-High & Splits Cover 2 Seam',
    routes: [
      { lbl: 'X', col: '#38BDF8', pts: [[0.12, 0.78], [0.12, 0.14]] },
      { lbl: 'H', col: '#FCC934', pts: [[0.32, 0.8], [0.32, 0.16]] },
      { lbl: 'Y', col: '#50E39A', pts: [[0.68, 0.8], [0.68, 0.44], [0.48, 0.16]] },
      { lbl: 'Z', col: '#38BDF8', pts: [[0.88, 0.78], [0.88, 0.14]] },
    ],
  },
  {
    name: 'Y-Cross (Air Raid)',
    beater: '1) Outside Go Alert -> 2) 18-22 Yd Over Crosser -> 3) Backside Dig/Shoot',
    routes: [
      { lbl: 'Z', col: '#38BDF8', pts: [[0.88, 0.78], [0.88, 0.16]] },
      { lbl: 'Y', col: '#FCC934', pts: [[0.68, 0.8], [0.62, 0.56], [0.16, 0.34]] },
      { lbl: 'X', col: '#50E39A', pts: [[0.14, 0.78], [0.14, 0.42], [0.46, 0.42]] },
      { lbl: 'RB', col: '#C084FC', pts: [[0.56, 0.88], [0.86, 0.72]] },
    ],
  },
  {
    name: 'High-Low Levels',
    beater: 'Horizontal + Depth Stretch on Mike LB (12-Yd Dig over 5-Yd In-Routes)',
    routes: [
      { lbl: 'X', col: '#FCC934', pts: [[0.14, 0.78], [0.14, 0.38], [0.58, 0.38]] },
      { lbl: 'H', col: '#50E39A', pts: [[0.3, 0.8], [0.3, 0.62], [0.62, 0.62]] },
      { lbl: 'Z', col: '#38BDF8', pts: [[0.86, 0.78], [0.86, 0.44], [0.76, 0.5]] },
    ],
  },
  {
    name: 'Triangle Snag / Spot',
    beater: 'Corner + Snag Settle + Swing Flat Triangle Read',
    routes: [
      { lbl: 'Z', col: '#FCC934', pts: [[0.86, 0.78], [0.72, 0.62]] },
      { lbl: 'Y', col: '#38BDF8', pts: [[0.68, 0.8], [0.68, 0.48], [0.9, 0.2]] },
      { lbl: 'RB', col: '#50E39A', pts: [[0.54, 0.88], [0.92, 0.7]] },
    ],
  },
];

function samplePolyline(pts, t) {
  if (pts.length < 2) return pts;
  const segs = [];
  let total = 0;
  for (let i = 0; i < pts.length - 1; i += 1) {
    const dx = pts[i + 1][0] - pts[i][0];
    const dy = pts[i + 1][1] - pts[i][1];
    const len = Math.hypot(dx, dy);
    segs.push(len);
    total += len;
  }
  let rem = total * Math.max(0.05, Math.min(1, t));
  const out = [pts[0]];
  for (let i = 0; i < segs.length; i += 1) {
    if (rem >= segs[i]) {
      out.push(pts[i + 1]);
      rem -= segs[i];
    } else {
      const f = segs[i] > 0 ? rem / segs[i] : 0;
      out.push([
        pts[i][0] + (pts[i + 1][0] - pts[i][0]) * f,
        pts[i][1] + (pts[i + 1][1] - pts[i][1]) * f,
      ]);
      break;
    }
  }
  return out;
}

function openPassingConceptAnimatorModal(ctx) {
  const { openModal } = ctx;
  let cIdx = 0;
  let progress = 1.0;
  let animTimer = null;

  const body = openModal(
    '2×2 & 3×1 Core Passing Concept Animator',
    'Mesh • Flood • Four Verts • Y-Cross • Levels • Snag Progression Board'
  );
  if (!body) return;

  function drawConcept() {
    const cv = body.querySelector('#w33-concept-cv');
    if (!cv) return;
    const c = cv.getContext('2d');
    const w = cv.width;
    const h = cv.height;
    drawTurfBackdrop(c, w, h, h * 0.78);
    drawPlayerDot(c, w * 0.5, h * 0.88, 'QB', '#FCC934');

    const cp = PASS_CONCEPTS[cIdx];
    cp.routes.forEach((r) => {
      const sub = samplePolyline(r.pts, progress);
      c.strokeStyle = r.col;
      c.lineWidth = 3.2;
      c.beginPath();
      sub.forEach((p, pi) => {
        if (pi === 0) c.moveTo(w * p[0], h * p[1]);
        else c.lineTo(w * p[0], h * p[1]);
      });
      c.stroke();
      const head = sub[sub.length - 1];
      drawPlayerDot(c, w * head[0], h * head[1], r.lbl, r.col);
    });
  }

  function render() {
    const cp = PASS_CONCEPTS[cIdx];
    body.innerHTML = `
      <div style="display:flex;flex-direction:column;gap:11px;">
        <div style="display:flex;flex-wrap:wrap;gap:6px;">
          ${PASS_CONCEPTS.map(
            (p, i) => `
            <button type="button" class="w33-cp-btn" data-i="${i}"
              style="padding:7px 11px;border-radius:999px;border:1px solid rgba(255,255,255,0.16);font-size:11.5px;font-weight:800;cursor:pointer;background:${
                i === cIdx ? '#FCC934' : '#0F172A'
              };color:${i === cIdx ? '#09111C' : '#E2E8F0'};">
              ${esc(p.name.split('(')[0].trim())}
            </button>`
          ).join('')}
        </div>

        <canvas id="w33-concept-cv" width="540" height="290" style="width:100%;border-radius:20px;border:1px solid rgba(255,255,255,0.14);"></canvas>

        <div style="display:flex;align-items:center;gap:10px;">
          <button type="button" id="w33-cp-play" style="padding:8px 16px;border-radius:999px;border:none;background:#50E39A;color:#08111C;font-weight:900;cursor:pointer;">
            ▶ Animate Snap
          </button>
          <input id="w33-cp-scrub" type="range" min="10" max="100" value="${Math.round(progress * 100)}" style="flex:1;" />
        </div>

        <div style="background:rgba(15,23,42,0.85);border:1px solid rgba(56,189,248,0.3);border-radius:18px;padding:12px;">
          <div style="font-size:13px;font-weight:900;color:#FCC934;">${esc(cp.name)}</div>
          <div style="font-size:12.5px;color:#E2E8F0;margin-top:4px;">${esc(cp.beater)}</div>
        </div>
      </div>
    `;
    drawConcept();

    body.querySelectorAll('.w33-cp-btn').forEach((b) => {
      b.addEventListener('click', () => {
        if (animTimer) clearInterval(animTimer);
        cIdx = Number(b.getAttribute('data-i') || 0);
        progress = 1.0;
        render();
      });
    });

    body.querySelector('#w33-cp-scrub')?.addEventListener('input', (e) => {
      progress = Number(e.target.value) / 100;
      drawConcept();
    });

    body.querySelector('#w33-cp-play')?.addEventListener('click', () => {
      if (animTimer) clearInterval(animTimer);
      progress = 0.08;
      animTimer = setInterval(() => {
        progress += 0.04;
        if (progress >= 1) {
          progress = 1;
          clearInterval(animTimer);
          animTimer = null;
        }
        const sc = body.querySelector('#w33-cp-scrub');
        if (!sc) {
          clearInterval(animTimer);
          return;
        }
        sc.value = String(Math.round(progress * 100));
        drawConcept();
      }, 45);
    });
  }

  render();
}

// ============================================================================
// W12.3 — PRESS-RELEASE FOOTWORK & HAND-COMBAT DRILL CARDS
// ============================================================================
const RELEASE_DRILLS = [
  {
    id: 'split',
    name: 'Split Release + Violent Chop',
    vs: 'Head-Up / Soft Press CB',
    cue: 'Hop to balanced power base, sell quick jab, chop wrist-elbow of jamming hand & restack stem.',
  },
  {
    id: 'speed',
    name: 'Speed Release (Swat & Swim)',
    vs: 'Inside-Shade Press CB (Fade / Out)',
    cue: 'Attack outside edge immediately, swat CB outside wrist & swim over top without drifting to sideline.',
  },
  {
    id: 'diamond',
    name: '3-Step Outside Diamond Release',
    vs: 'Inside-Leverage Press on 2-Slant',
    cue: 'Take 3 hard 45° steps outside to invite CB hip turn, stick outside foot & rip underneath across face!',
  },
  {
    id: 'slide',
    name: 'Patient Lateral Slide & Burst',
    vs: 'Catch-Technique / Mirror Corner',
    cue: 'Lateral basketball slide closing cushion while keeping shoulders square, then explode vertical + hand-wipe.',
  },
];

function openWrPressReleaseModal(ctx) {
  const { openModal } = ctx;
  const reps = loadJson(KEY_WR_RELEASE_REPS, {});
  const body = openModal(
    'WR Press-Release Footwork & Hand-Combat Drills',
    'Split • Speed • Outside Diamond • Lateral Slide (Practice Rep Counter Starts at 0)'
  );
  if (!body) return;

  function render() {
    body.innerHTML = `
      <div style="display:flex;flex-direction:column;gap:10px;">
        ${RELEASE_DRILLS.map((d) => {
          const cnt = Number(reps[d.id] || 0);
          return `
            <div style="background:rgba(15,23,42,0.82);border:1px solid rgba(255,255,255,0.12);border-radius:20px;padding:13px;">
              <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;">
                <div>
                  <div style="font-size:13.5px;font-weight:900;color:#FCC934;">${esc(d.name)}</div>
                  <div style="font-size:11px;font-weight:800;color:#38BDF8;">Best vs: ${esc(d.vs)}</div>
                </div>
                <div style="display:flex;align-items:center;gap:6px;">
                  <button type="button" class="w33-rel-btn" data-id="${d.id}" data-d="-1" style="width:28px;height:28px;border-radius:999px;border:1px solid rgba(255,255,255,0.2);background:#0F172A;color:#fff;cursor:pointer;">−</button>
                  <span style="min-width:44px;text-align:center;font-size:12.5px;font-weight:900;color:#50E39A;">${cnt} Reps</span>
                  <button type="button" class="w33-rel-btn" data-id="${d.id}" data-d="1" style="width:28px;height:28px;border-radius:999px;border:none;background:#50E39A;color:#08111C;font-weight:900;cursor:pointer;">+</button>
                </div>
              </div>
              <div style="font-size:12.5px;color:#CBD5E1;margin-top:7px;line-height:1.45;">${esc(d.cue)}</div>
            </div>`;
        }).join('')}
      </div>
    `;

    body.querySelectorAll('.w33-rel-btn').forEach((b) => {
      b.addEventListener('click', () => {
        const id = b.getAttribute('data-id');
        const d = Number(b.getAttribute('data-d') || 0);
        reps[id] = Math.max(0, Number(reps[id] || 0) + d);
        saveJson(KEY_WR_RELEASE_REPS, reps);
        render();
      });
    });
  }

  render();
}

// ============================================================================
// W12.4 — WR TARGET-SHARE, CATCH-IN-TRAFFIC & YAC LEDGER
// ============================================================================
function openWrTargetYacLedgerModal(ctx) {
  const { openModal, getRoster, showToast } = ctx;
  const roster = (getRoster() || []).filter((p) =>
    ['WR', 'TE', 'RB', 'SLOT', 'ATH', 'SE', 'FL', 'HB'].includes(String(p.position || 'ATH').toUpperCase())
  );
  const list = roster.length > 0 ? roster : getRoster() || [];
  const store = loadJson(KEY_WR_YAC_LEDGER, {});

  const body = openModal(
    'WR Target-Share, Catch-in-Traffic & YAC Ledger',
    'Targets • Receptions • Contested CIT • Drops • Yards After Catch (Starts at 0)'
  );
  if (!body) return;

  function pKey(p) {
    return `${p.side || 'home'}_${p.jersey || ''}_${p.name}`;
  }

  function render() {
    const teamTargets = list.reduce((s, p) => s + Number(store[pKey(p)]?.tgt || 0), 0);

    body.innerHTML = `
      <div style="display:flex;flex-direction:column;gap:11px;">
        ${
          list.length === 0
            ? '<div style="padding:14px;border-radius:20px;background:rgba(15,23,42,0.8);color:#94A3B8;font-size:13px;">0 skill receivers loaded. Add players in Family & Pro Rosters to track targets, CIT & YAC (all stats start at 0).</div>'
            : list
                .map((p) => {
                  const k = pKey(p);
                  const st = store[k] || { tgt: 0, rec: 0, cit: 0, drop: 0, yac: 0 };
                  const share = teamTargets > 0 ? `${Math.round((Number(st.tgt || 0) * 100) / teamTargets)}%` : '0%';
                  const catchPct = st.tgt > 0 ? `${Math.round((Number(st.rec || 0) * 100) / st.tgt)}%` : '0%';
                  return `
                    <div style="background:rgba(15,23,42,0.82);border:1px solid rgba(255,255,255,0.12);border-radius:20px;padding:13px;">
                      <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:8px;">
                        <span style="font-size:13.5px;font-weight:900;color:#F8FAFC;">${esc(
                          p.jersey ? `#${p.jersey} ${p.name}` : p.name
                        )} (${esc(p.position)})</span>
                        <span style="font-size:11.5px;font-weight:800;color:#FCC934;">Share ${share} • Catch ${catchPct} • ${st.yac || 0} YAC</span>
                      </div>
                      <div style="display:flex;flex-wrap:wrap;gap:6px;">
                        <button type="button" class="w33-wr-act" data-k="${esc(k)}" data-act="rec" style="padding:6px 11px;border-radius:999px;border:none;background:#50E39A;color:#08111C;font-weight:900;font-size:11.5px;cursor:pointer;">+ Catch (${st.rec || 0}/${st.tgt || 0})</button>
                        <button type="button" class="w33-wr-act" data-k="${esc(k)}" data-act="cit" style="padding:6px 11px;border-radius:999px;border:none;background:#38BDF8;color:#08111C;font-weight:900;font-size:11.5px;cursor:pointer;">+ CIT (${st.cit || 0})</button>
                        <button type="button" class="w33-wr-act" data-k="${esc(k)}" data-act="inc" style="padding:6px 11px;border-radius:999px;border:1px solid rgba(255,255,255,0.2);background:#0F172A;color:#CBD5E1;font-weight:800;font-size:11.5px;cursor:pointer;">+ Inc</button>
                        <button type="button" class="w33-wr-act" data-k="${esc(k)}" data-act="drop" style="padding:6px 11px;border-radius:999px;border:none;background:#F87171;color:#08111C;font-weight:900;font-size:11.5px;cursor:pointer;">+ Drop (${st.drop || 0})</button>
                        <button type="button" class="w33-wr-act" data-k="${esc(k)}" data-act="yac5" style="padding:6px 11px;border-radius:999px;border:none;background:#FCC934;color:#08111C;font-weight:900;font-size:11.5px;cursor:pointer;">+5 YAC</button>
                      </div>
                    </div>`;
                })
                .join('')
        }
        <div style="display:flex;gap:8px;">
          <button type="button" id="w33-wr-csv" style="flex:1;padding:10px;border-radius:999px;border:none;background:#FCC934;color:#09111C;font-weight:900;cursor:pointer;">
            Export WR Target & YAC .CSV
          </button>
          <button type="button" id="w33-wr-reset" style="padding:10px 16px;border-radius:999px;border:1px solid rgba(248,113,113,0.4);background:transparent;color:#FCA5A5;font-weight:800;cursor:pointer;">
            Reset 0
          </button>
        </div>
      </div>
    `;

    body.querySelectorAll('.w33-wr-act').forEach((b) => {
      b.addEventListener('click', () => {
        const k = b.getAttribute('data-k');
        const act = b.getAttribute('data-act');
        if (!store[k]) store[k] = { tgt: 0, rec: 0, cit: 0, drop: 0, yac: 0 };
        if (act === 'rec') {
          store[k].tgt += 1;
          store[k].rec += 1;
        } else if (act === 'cit') {
          store[k].tgt += 1;
          store[k].rec += 1;
          store[k].cit += 1;
        } else if (act === 'inc') {
          store[k].tgt += 1;
        } else if (act === 'drop') {
          store[k].tgt += 1;
          store[k].drop += 1;
        } else if (act === 'yac5') {
          store[k].yac += 5;
        }
        saveJson(KEY_WR_YAC_LEDGER, store);
        render();
      });
    });

    body.querySelector('#w33-wr-reset')?.addEventListener('click', () => {
      Object.keys(store).forEach((k) => delete store[k]);
      saveJson(KEY_WR_YAC_LEDGER, store);
      render();
    });

    body.querySelector('#w33-wr-csv')?.addEventListener('click', () => {
      const rows = [['Name', 'Jersey', 'Pos', 'Targets', 'Receptions', 'CatchInTraffic', 'Drops', 'YAC']];
      list.forEach((p) => {
        const st = store[pKey(p)] || { tgt: 0, rec: 0, cit: 0, drop: 0, yac: 0 };
        rows.push([p.name, p.jersey, p.position, st.tgt, st.rec, st.cit, st.drop, st.yac]);
      });
      downloadCsv('wr_targets_cit_yac.csv', rows);
      showToast?.('Exported WR Target-Share & YAC .CSV!');
    });
  }

  render();
}

// ============================================================================
// W12.5 — SCRAMBLE-DRILL RULES VISUAL GUIDE
// ============================================================================
function openScrambleDrillGuideModal(ctx) {
  const { openModal } = ctx;
  let dir = 'right'; // right | left
  const body = openModal(
    'WR & QB Scramble-Drill Plaster Rules',
    'Near WR Works DOWN • Intermediate WR Climbs OVER • Backside Crosses • RB Mirrors Flat'
  );
  if (!body) return;

  function render() {
    const goRight = dir === 'right';
    body.innerHTML = `
      <div style="display:flex;flex-direction:column;gap:11px;">
        <div style="display:flex;gap:8px;">
          <button type="button" id="w33-scr-l" style="flex:1;padding:9px;border-radius:999px;border:none;font-weight:900;cursor:pointer;background:${
            !goRight ? '#FCC934' : '#0F172A'
          };color:${!goRight ? '#08111C' : '#E2E8F0'};">← QB Flushes LEFT</button>
          <button type="button" id="w33-scr-r" style="flex:1;padding:9px;border-radius:999px;border:none;font-weight:900;cursor:pointer;background:${
            goRight ? '#FCC934' : '#0F172A'
          };color:${goRight ? '#08111C' : '#E2E8F0'};">QB Flushes RIGHT →</button>
        </div>

        <canvas id="w33-scr-cv" width="540" height="270" style="width:100%;border-radius:20px;border:1px solid rgba(255,255,255,0.14);"></canvas>

        <div style="background:rgba(15,23,42,0.85);border:1px solid rgba(80,227,154,0.3);border-radius:18px;padding:13px;font-size:12.5px;color:#E2E8F0;line-height:1.5;">
          <div><strong style="color:#50E39A;">1. Near Sideline WR:</strong> Come <strong>DOWN</strong> aggressively toward QB to separate from retreating DB.</div>
          <div><strong style="color:#FCC934;">2. Slot / Intermediate WR:</strong> Climb <strong>DEEP OVER</strong> behind coverage into end-zone/pylon void.</div>
          <div><strong style="color:#38BDF8;">3. RB Outlet & Backside WR:</strong> RB mirrors wide flat safety valve; backside WR sprints across field at 15 yds.</div>
        </div>
      </div>
    `;

    const cv = body.querySelector('#w33-scr-cv');
    if (cv) {
      const c = cv.getContext('2d');
      const w = cv.width;
      const h = cv.height;
      drawTurfBackdrop(c, w, h, h * 0.72);
      const m = (x) => (goRight ? x : 1 - x);

      drawPlayerDot(c, w * 0.5, h * 0.84, 'QB', '#FCC934');
      drawArrow(c, w * 0.5, h * 0.84, w * m(0.76), h * 0.82, '#FCC934', 3.5);

      // Near WR works DOWN
      drawPlayerDot(c, w * m(0.88), h * 0.3, 'Z', '#50E39A');
      drawArrow(c, w * m(0.88), h * 0.3, w * m(0.88), h * 0.58, '#50E39A', 3.5);

      // Slot climbs DEEP OVER
      drawPlayerDot(c, w * m(0.68), h * 0.44, 'H', '#FCC934');
      drawArrow(c, w * m(0.68), h * 0.44, w * m(0.88), h * 0.16, '#FCC934', 3.5);

      // Backside crosses
      drawPlayerDot(c, w * m(0.18), h * 0.36, 'X', '#38BDF8');
      drawArrow(c, w * m(0.18), h * 0.36, w * m(0.64), h * 0.36, '#38BDF8', 3);

      // RB flat outlet
      drawPlayerDot(c, w * m(0.56), h * 0.78, 'RB', '#C084FC');
      drawArrow(c, w * m(0.56), h * 0.78, w * m(0.9), h * 0.7, '#C084FC', 3);
    }

    body.querySelector('#w33-scr-l')?.addEventListener('click', () => {
      dir = 'left';
      render();
    });
    body.querySelector('#w33-scr-r')?.addEventListener('click', () => {
      dir = 'right';
      render();
    });
  }

  render();
}

export function initWave33QbAndWrPassingLabSuite(ctx) {
  const bind = (id, fn) => {
    const el = document.getElementById(id);
    if (el) el.addEventListener('click', () => fn(ctx));
  };

  // Wave 11 — QB Lab
  bind('oach-open-qb-mofc', openQbMofcTrainerModal);
  bind('oach-open-rpo-sim', openRpoKeySimulatorModal);
  bind('oach-open-qb-metronome', openQbDropbackMetronomeModal);
  bind('oach-open-qb-9zone', openQbNineZoneChartModal);
  bind('oach-open-qb-redzone', openRedZoneDecisionChecklistModal);

  // Wave 12 — WR Lab
  bind('oach-open-wr-routetree', openWrRouteTreeModal);
  bind('oach-open-wr-concepts', openPassingConceptAnimatorModal);
  bind('oach-open-wr-releases', openWrPressReleaseModal);
  bind('oach-open-wr-yac-ledger', openWrTargetYacLedgerModal);
  bind('oach-open-wr-scramble', openScrambleDrillGuideModal);
}
